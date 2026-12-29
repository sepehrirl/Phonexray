import type {
  DevicePriceQuery,
  PriceProvider,
  ProviderOffer,
  ProviderSearchResult
} from "./price-provider";
import {
  isKnownTorobModelCode,
  isTorobProductCandidate,
  isTorobProductCandidateForDetails,
  normalizeTorobText
} from "./iran-market";

const SITE = "https://emalls.ir";
const PHONE_CATEGORY_ID = 39;
const MAX_RESPONSE_CHARS = 1_500_000;
const MAX_CANDIDATES = 3;
const MAX_OFFERS = 12;
const MAX_OFFER_AGE_HOURS = 72;
const USER_AGENT = "PhoneXray-Android/1.3.0";

type JsonObject = Record<string, unknown>;

function object(value: unknown): JsonObject | null {
  return value && typeof value === "object" && !Array.isArray(value) ? value as JsonObject : null;
}

function readText(value: unknown): string {
  return typeof value === "string" ? value.trim() : "";
}

function asciiDigits(value: string): string {
  return value
    .replace(/[۰-۹]/g, digit => String("۰۱۲۳۴۵۶۷۸۹".indexOf(digit)))
    .replace(/[٠-٩]/g, digit => String("٠١٢٣٤٥٦٧٨٩".indexOf(digit)));
}

function parseInteger(value: unknown): number | null {
  const digits = asciiDigits(String(value ?? "")).replace(/[^0-9]/g, "");
  const parsed = Number(digits);
  return Number.isSafeInteger(parsed) && parsed > 0 ? parsed : null;
}

function decodeHtml(value: string): string {
  return value
    .replace(/&amp;/gi, "&")
    .replace(/&quot;/gi, '"')
    .replace(/&#39;|&apos;/gi, "'")
    .replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">")
    .replace(/&nbsp;/gi, " ")
    .replace(/&#x([0-9a-f]+);/gi, (_, hex: string) => {
      const code = Number.parseInt(hex, 16);
      return Number.isSafeInteger(code) && code > 0 && code <= 0x10ffff ? String.fromCodePoint(code) : "";
    })
    .replace(/&#(\d+);/g, (_, digits: string) => {
      const code = Number(digits);
      return Number.isSafeInteger(code) && code > 0 && code <= 0x10ffff ? String.fromCodePoint(code) : "";
    });
}

function hasUsedMarker(title: string): boolean {
  const normalized = normalizeTorobText(title);
  return ["کارکرده", "دست دوم", "دست‌دوم", "استوک", "used", "refurbished", "renewed"]
    .some(marker => normalized.includes(normalizeTorobText(marker)));
}

function productPath(id: number): string {
  return "/مشخصات~id~" + id;
}

function attr(source: string, name: string): string | null {
  const match = source.match(new RegExp("\\b" + name + '="([^"]*)"', "i"));
  return match ? decodeHtml(match[1]) : null;
}

function ageHours(value: string): number | null {
  const text = normalizeTorobText(asciiDigits(value));
  const number = Number(text.match(/\d+(?:\.\d+)?/)?.[0]);
  if (!Number.isFinite(number)) return null;
  if (text.includes("دقیقه")) return number / 60;
  if (text.includes("ساعت")) return number;
  if (text.includes("روز")) return number * 24;
  if (text.includes("هفته")) return number * 24 * 7;
  if (text.includes("ماه")) return number * 24 * 30;
  if (text.includes("لحظه") || text.includes("الان")) return 0;
  return null;
}

function parseOfferAge(block: string): number | null {
  const match = block.match(/بروزشده\s*در\s*<span[^>]*>(.*?)<\/span>/is);
  return match ? ageHours(decodeHtml(match[1].replace(/<[^>]+>/g, " "))) : null;
}

function safeSellerUrl(value: unknown): string | null {
  if (typeof value !== "string" || !value.trim()) return null;
  try {
    const url = new URL(value);
    return url.protocol === "https:" && url.hostname === "click.emalls.ir" && url.pathname === "/click"
      ? url.toString()
      : null;
  } catch {
    return null;
  }
}

function reverseSellerUrl(value: string): string | null {
  const decoded = decodeHtml(value);
  return safeSellerUrl(Array.from(decoded).reverse().join(""));
}

function parseHtmlOffers(html: string, fetchedAt: string): ProviderOffer[] {
  const starts = [...html.matchAll(/<div\s+class="shop-row\b/gi)].map(match => match.index ?? -1).filter(index => index >= 0);
  const offers: ProviderOffer[] = [];
  for (let index = 0; index < starts.length; index += 1) {
    const block = html.slice(starts[index], starts[index + 1] ?? html.length);
    const headEnd = block.indexOf(">");
    if (headEnd < 0) continue;
    const head = block.slice(0, headEnd + 1);
    const isUsed = attr(head, "isused");
    const isRefurbished = attr(head, "refur");
    const isInStock = attr(head, "data-mojod");
    const ended = attr(head, "endlist");
    const inOrg = attr(head, "inorg");
    if (isUsed === "true" || isRefurbished === "true" || isInStock === "0" || ended === "1" || inOrg === "true") continue;

    const rial = parseInteger(attr(head, "data-price"));
    const priceToman = rial ? Math.round(rial / 10) : null;
    if (!priceToman || priceToman < 100_000) continue;

    const updated = parseOfferAge(block);
    if (updated === null || updated > MAX_OFFER_AGE_HOURS) continue;

    const sellerName = attr(head, "data-sname");
    if (!sellerName) continue;
    const shopMatch = block.match(/href="\/Shop\/(\d+)\//i);
    const directLink = block.match(/class="[^"]*shop-button[^"]*"[^>]*data-url="([^"]+)"/i);
    const reverseLink = block.match(/class="[^"]*shop-button[^"]*"[^>]*data-esrever="([^"]+)"/i) ||
      block.match(/data-esrever="([^"]+)"[^>]*class="[^"]*shop-button/i);
    const url = directLink
      ? safeSellerUrl(decodeHtml(directLink[1]))
      : reverseLink
        ? reverseSellerUrl(reverseLink[1])
        : null;
    if (!url) continue;

    const titleMatch = block.match(/<h3[^>]*>(.*?)<\/h3>/is);
    const title = titleMatch ? decodeHtml(titleMatch[1].replace(/<[^>]+>/g, " ")).replace(/\s+/g, " ").trim() : "";
    offers.push({
      shop: sellerName,
      priceToman,
      url,
      title: title || sellerName,
      observedAt: fetchedAt
    });
    if (offers.length >= MAX_OFFERS) break;
  }
  return offers;
}

function parseJsonOffers(value: unknown, fetchedAt: string): ProviderOffer[] {
  if (!Array.isArray(value)) return [];
  const offers: ProviderOffer[] = [];
  for (const raw of value) {
    const row = object(raw);
    if (!row || row.ismojood !== true || row.Islock === true || row.endlist === 1 ||
        row.isused === true || row.refur === true || row.notvalidprice === true) continue;
    const priceToman = parseInteger(row.Price);
    const shop = readText(row.Shoptitle);
    const buyUrl = reverseSellerUrl(readText(row.Buyurl));
    const updated = ageHours(readText(row.lastupdate));
    if (!priceToman || priceToman < 100_000 || !shop || !buyUrl ||
        updated === null || updated > MAX_OFFER_AGE_HOURS) continue;
    offers.push({
      shop,
      priceToman,
      url: buyUrl,
      title: readText(row.Itemtitle) || shop,
      observedAt: fetchedAt
    });
    if (offers.length >= MAX_OFFERS) break;
  }
  return offers;
}

function productTitle(html: string): string {
  const match = html.match(/<h1[^>]*>(.*?)<\/h1>/is);
  return match ? decodeHtml(match[1].replace(/<[^>]+>/g, " ")).replace(/\s+/g, " ").trim() : "";
}

export class EmallsPublicAdapter implements PriceProvider {
  readonly id = "emalls-public";

  constructor(private readonly fetcher: typeof fetch = fetch) {}

  async search(query: DevicePriceQuery): Promise<ProviderSearchResult> {
    const fetchedAt = new Date().toISOString();
    if (!query.brand.trim() || !query.model.trim() ||
        !Number.isSafeInteger(query.storageGb) || (query.storageGb ?? 0) <= 0 ||
        !Number.isSafeInteger(query.ramGb) || (query.ramGb ?? 0) <= 0) {
      return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
    }

    const identity = normalizeTorobText(query.brand + " " + query.model);
    const expectedNetwork = identity.includes("sm a155f") ? "4g" : identity.includes("sm a156b") ? "5g" : null;
    const searchModel = expectedNetwork === "4g"
      ? "Galaxy A15 4G"
      : expectedNetwork === "5g"
        ? "Galaxy A15 5G"
        : query.model;
    const searchText = query.brand + " " + searchModel + " " + query.ramGb + "GB " + query.storageGb + "GB";
    const currentPath = "/" + encodeURIComponent("لیست-قیمت") +
      "~Category~" + PHONE_CATEGORY_ID + "~skey~" + encodeURIComponent(searchText);
    const currentUrl = new URL(currentPath, SITE).toString();
    const form = new URLSearchParams({
      entekhab: "listitemv2",
      currenturl: currentUrl,
      attfilters: "",
      minprice: "0",
      maxprice: "0",
      brandid: "0",
      findstr: "",
      pagenum: "1",
      exist: "1",
      shop: "0",
      sort: "vd"
    });

    const searchResponse = await this.fetcher(new URL("/swservice/site_search", SITE), {
      method: "POST",
      headers: {
        accept: "application/json",
        "content-type": "application/x-www-form-urlencoded; charset=UTF-8",
        "x-requested-with": "XMLHttpRequest",
        origin: SITE,
        referer: currentUrl,
        "user-agent": USER_AGENT
      },
      body: form.toString(),
      redirect: "error",
      signal: AbortSignal.timeout(10_000)
    });
    if (!searchResponse.ok) throw new Error("emalls_http_" + searchResponse.status);
    const searchTextBody = await searchResponse.text();
    if (searchTextBody.length > MAX_RESPONSE_CHARS) throw new Error("emalls_response_too_large");
    const searchBody = object(JSON.parse(searchTextBody));
    const rows = Array.isArray(searchBody?.lstsearchresualt) ? searchBody.lstsearchresualt : [];
    const knownCode = isKnownTorobModelCode(query.brand, query.model);
    const candidates = rows.map(object)
      .filter((row): row is JsonObject => row !== null)
      .map(row => ({
        row,
        id: Number(row.id),
        title: readText(row.title)
      }))
      .filter(candidate =>
        Number.isSafeInteger(candidate.id) && candidate.id > 0 &&
        !hasUsedMarker(candidate.title) &&
        (knownCode
          ? isTorobProductCandidateForDetails(candidate.title, query)
          : isTorobProductCandidate(candidate.title, query))
      )
      .map(candidate => ({
        ...candidate,
        listingPrice: parseInteger(candidate.row.price),
        shopCount: parseInteger(candidate.row.offcount)
      }))
      .filter(candidate => candidate.listingPrice !== null && candidate.shopCount !== null)
      .sort((a, b) => (a.listingPrice ?? Number.POSITIVE_INFINITY) - (b.listingPrice ?? Number.POSITIVE_INFINITY))
      .slice(0, MAX_CANDIDATES);

    for (const candidate of candidates) {
      const pageUrl = new URL(productPath(candidate.id), SITE);
      const html = await this.fetchProductPage(pageUrl);
      const title = productTitle(html) || candidate.title;
      if (hasUsedMarker(title)) continue;
      if (!(knownCode
        ? isTorobProductCandidateForDetails(title, query)
        : isTorobProductCandidate(title, query))) continue;

      if (expectedNetwork) {
        const detailsText = normalizeTorobText(html);
        const verified = expectedNetwork === "4g"
          ? detailsText.includes("a15 4g") && detailsText.includes("helio g99")
          : detailsText.includes("a15 5g") && detailsText.includes("dimensity 6100");
        if (!verified) continue;
      }

      const canonical = this.canonicalProductUrl(html, pageUrl);
      const pageRows = parseHtmlOffers(html, fetchedAt);
      const extraRows = await this.fetchMoreOffers(candidate.id, canonical, pageRows.length, fetchedAt);
      const offers = [...pageRows, ...extraRows]
        .filter((offer, index, all) => all.findIndex(other => other.url === offer.url) === index)
        .sort((a, b) => a.priceToman - b.priceToman)
        .slice(0, MAX_OFFERS);
      if (offers.length === 0) continue;

      return {
        matchedProductTitle: title,
        productUrl: canonical.toString(),
        offers,
        shopCount: offers.length,
        fetchedAt,
        confidence: expectedNetwork ? 0.9 : 0.84
      };
    }

    return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
  }

  private canonicalProductUrl(html: string, fallback: URL): URL {
    const match = html.match(/<link[^>]+rel="canonical"[^>]+href="([^"]+)"/i);
    if (!match) return fallback;
    const url = new URL(decodeHtml(match[1]), SITE);
    if (url.protocol !== "https:" || !["emalls.ir", "www.emalls.ir"].includes(url.hostname)) {
      throw new Error("emalls_canonical_host_not_allowed");
    }
    return url;
  }

  private async fetchProductPage(url: URL): Promise<string> {
    let current = new URL(url.toString());
    const visited = new Set<string>();
    for (let hop = 0; hop < 4; hop += 1) {
      const currentUrl = current.toString();
      if (visited.has(currentUrl)) throw new Error("emalls_product_redirect_loop");
      visited.add(currentUrl);
      const response = await this.fetcher(current, {
        method: "GET",
        headers: {
          accept: "text/html,application/xhtml+xml",
          "accept-language": "fa-IR,fa;q=0.9,en;q=0.5",
          "user-agent": USER_AGENT
        },
        redirect: "manual",
        signal: AbortSignal.timeout(10_000)
      });
      if ([301, 302, 303, 307, 308].includes(response.status)) {
        const location = response.headers.get("location");
        if (!location) throw new Error("emalls_product_redirect_missing_location");
        const next = new URL(location, current);
        if (next.protocol !== "https:" || !["emalls.ir", "www.emalls.ir"].includes(next.hostname)) {
          throw new Error("emalls_product_redirect_host_not_allowed");
        }
        await response.body?.cancel();
        current = next;
        continue;
      }
      if (!response.ok) throw new Error("emalls_product_http_" + response.status);
      const finalUrl = new URL(response.url || current.toString());
      if (finalUrl.protocol !== "https:" || !["emalls.ir", "www.emalls.ir"].includes(finalUrl.hostname)) {
        throw new Error("emalls_product_host_not_allowed");
      }
      const body = await response.text();
      if (body.length > MAX_RESPONSE_CHARS) throw new Error("emalls_product_response_too_large");
      return body;
    }
    throw new Error("emalls_product_too_many_redirects");
  }

  private async fetchMoreOffers(
    productId: number,
    canonical: URL,
    startFrom: number,
    fetchedAt: string
  ): Promise<ProviderOffer[]> {
    const response = await this.fetcher(new URL("/swservice/webshopproduct/WebShopProduct", SITE), {
      method: "POST",
      headers: {
        accept: "application/json",
        "content-type": "application/x-www-form-urlencoded; charset=UTF-8",
        "x-requested-with": "XMLHttpRequest",
        origin: SITE,
        referer: canonical.toString(),
        "user-agent": USER_AGENT
      },
      body: new URLSearchParams({ id: String(productId), startfrom: String(startFrom) }).toString(),
      redirect: "error",
      signal: AbortSignal.timeout(10_000)
    });
    if (!response.ok) throw new Error("emalls_offers_http_" + response.status);
    const body = await response.text();
    if (body.length > MAX_RESPONSE_CHARS) throw new Error("emalls_offers_response_too_large");
    return parseJsonOffers(JSON.parse(body), fetchedAt);
  }
}

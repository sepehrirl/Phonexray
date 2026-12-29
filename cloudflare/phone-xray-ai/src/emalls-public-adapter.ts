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
const USER_AGENT = "PhoneXray-Android/1.3.0";

type JsonObject = Record<string, unknown>;

function object(value: unknown): JsonObject | null {
  return value && typeof value === "object" && !Array.isArray(value) ? value as JsonObject : null;
}

function readText(value: unknown): string {
  return typeof value === "string" ? value.trim() : "";
}

function parsePriceToman(value: unknown): number | null {
  const digits = String(value ?? "")
    .replace(/[۰-۹]/g, digit => String("۰۱۲۳۴۵۶۷۸۹".indexOf(digit)))
    .replace(/[٠-٩]/g, digit => String("٠١٢٣٤٥٦٧٨٩".indexOf(digit)))
    .replace(/[^0-9]/g, "");
  const price = Number(digits);
  return Number.isSafeInteger(price) && price > 0 ? price : null;
}

function hasUsedMarker(title: string): boolean {
  const normalized = normalizeTorobText(title);
  return ["کارکرده", "دست دوم", "دست‌دوم", "استوک", "used", "refurbished"]
    .some(marker => normalized.includes(normalizeTorobText(marker)));
}

function productPath(id: number): string {
  return "/مشخصات~id~" + id;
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
      );

    // Emalls can return several catalog entries for one exact variant; choose the lowest valid Toman price.
    const pricedCandidates = candidates.map(candidate => ({
      ...candidate,
      priceToman: parsePriceToman(candidate.row.price),
      shopCount: Number(candidate.row.offcount)
    })).filter(candidate =>
      candidate.priceToman !== null &&
      Number.isSafeInteger(candidate.shopCount) && candidate.shopCount >= 1
    ).sort((a, b) => (a.priceToman ?? Number.POSITIVE_INFINITY) - (b.priceToman ?? Number.POSITIVE_INFINITY));

    const selected = pricedCandidates[0];
    if (!selected || selected.priceToman === null) {
      return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
    }

    const url = new URL(productPath(selected.id), SITE).toString();
    const priceToman = selected.priceToman;
    const shopCount = selected.shopCount;

    if (expectedNetwork) {
      const details = await this.fetchProductPage(url);
      const detailsText = normalizeTorobText(details);
      const verified = expectedNetwork === "4g"
        ? detailsText.includes("a15 4g") && detailsText.includes("helio g99")
        : detailsText.includes("a15 5g") && detailsText.includes("dimensity 6100");
      if (!verified) {
        return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
      }
    }

    const offer: ProviderOffer = {
      shop: "ایمالز — کمترین قیمت از " + shopCount + " فروشگاه",
      priceToman,
      url,
      title: selected.title,
      observedAt: fetchedAt
    };
    return {
      matchedProductTitle: selected.title,
      productUrl: url,
      offers: [offer],
      shopCount,
      fetchedAt,
      confidence: 0.78
    };
  }

  private async fetchProductPage(url: string): Promise<string> {
    const parsed = new URL(url);
    if (parsed.protocol !== "https:" || !["emalls.ir", "www.emalls.ir"].includes(parsed.hostname)) {
      throw new Error("emalls_product_host_not_allowed");
    }
    const response = await this.fetcher(parsed, {
      method: "GET",
      headers: {
        accept: "text/html,application/xhtml+xml",
        "accept-language": "fa-IR,fa;q=0.9,en;q=0.5",
        "user-agent": USER_AGENT
      },
      redirect: "follow",
      signal: AbortSignal.timeout(10_000)
    });
    if (!response.ok) throw new Error("emalls_product_http_" + response.status);
    const finalUrl = new URL(response.url || parsed.toString());
    if (finalUrl.protocol !== "https:" || !["emalls.ir", "www.emalls.ir"].includes(finalUrl.hostname)) {
      throw new Error("emalls_product_redirect_host_not_allowed");
    }
    const body = await response.text();
    if (body.length > MAX_RESPONSE_CHARS) throw new Error("emalls_product_response_too_large");
    return body;
  }
}

import type {
  DevicePriceQuery,
  PriceProvider,
  ProviderSearchResult,
  ProviderOffer
} from "./price-provider";
import { isKnownTorobModelCode, isTorobProductCandidate, isTorobProductCandidateForDetails, normalizeTorobText } from "./iran-market";

const BROWSER_LIKE_USER_AGENT =
  "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36 PhoneXray/1.3.0";
const USED_MARKERS = ["کارکرده", "دست دوم", "دست‌دوم", "استوک", "refurbished", "used"];

type JsonObject = Record<string, unknown>;

function object(value: unknown): JsonObject | null {
  return value && typeof value === "object" && !Array.isArray(value) ? value as JsonObject : null;
}

function text(value: unknown): string {
  return typeof value === "string" ? value.trim() : "";
}

function positivePrice(value: unknown): number | null {
  const parsed = typeof value === "number" ? value : Number(value);
  return Number.isSafeInteger(parsed) && parsed > 0 ? parsed : null;
}

function isSafeTorobUrl(value: unknown): string | null {
  if (typeof value !== "string") return null;
  try {
    const url = new URL(value);
    return url.protocol === "https:" && (url.hostname === "torob.com" || url.hostname.endsWith(".torob.com"))
      ? url.toString()
      : null;
  } catch {
    return null;
  }
}

function containsUsedMarker(value: string): boolean {
  const normalized = value.toLocaleLowerCase("fa-IR");
  return USED_MARKERS.some(marker => normalized.includes(marker));
}

export class TorobPublicAdapter implements PriceProvider {
  readonly id = "torob-public";
  private readonly baseUrl: string;

  constructor(
    private readonly fetcher: typeof fetch = fetch,
    baseUrl = "https://api.torob.com"
  ) {
    const parsed = new URL(baseUrl);
    if (parsed.protocol !== "https:" || parsed.hostname !== "api.torob.com") {
      throw new Error("torob_host_not_allowed");
    }
    this.baseUrl = parsed.origin;
  }

  async search(query: DevicePriceQuery): Promise<ProviderSearchResult> {
    const fetchedAt = new Date().toISOString();
    if (!query.brand.trim() || !query.model.trim() ||
        !Number.isSafeInteger(query.storageGb) || (query.storageGb ?? 0) <= 0 ||
        !Number.isSafeInteger(query.ramGb) || (query.ramGb ?? 0) <= 0) {
      return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
    }

    const model = normalizeTorobText(query.model);
    const searchModel = model.includes("sm a155f")
      ? "Galaxy A15 4G"
      : model.includes("sm a156b")
        ? "Galaxy A15 5G"
        : query.model;
    const searchUrl = new URL("/v4/base-product/search/", this.baseUrl);
    const searchPages = isKnownTorobModelCode(query.brand, query.model) ? [0, 1, 2, 3, 4] : [0];
    const results: unknown[] = [];
    // Torob challenges bursty clients; keep page reads sequential and bounded.
    for (const page of searchPages) {
      const pageUrl = new URL(searchUrl.toString());
      pageUrl.search = new URLSearchParams({
        q: `${query.brand} ${searchModel}`,
        page: String(page),
        size: "20",
        sort: "-supply",
        source: "torob_search"
      }).toString();
      const response = await this.request(pageUrl);
      const searchBody = object(await response.json());
      if (Array.isArray(searchBody?.results)) results.push(...searchBody.results);
    }
    const matches = results.map(object).filter((item): item is JsonObject => item !== null)
      .map(item => ({
        item,
        title: [text(item.name1), text(item.name2)].filter(Boolean).join(" ").trim()
      }))
      .filter(candidate => isKnownTorobModelCode(query.brand, query.model)
        ? isTorobProductCandidateForDetails(candidate.title, query)
        : isTorobProductCandidate(candidate.title, query));

    // More than one exact variant is ambiguous; never select the first result by ranking.
    if (matches.length !== 1) {
      return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
    }

    const selected = matches[0];
    const productKey = text(selected.item.random_key) || text(selected.item.prk);
    if (!/^[a-zA-Z0-9_-]{8,100}$/.test(productKey)) {
      return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
    }

    if (isKnownTorobModelCode(query.brand, query.model)) {
      const detailsUrl = new URL("/v4/base-product/details/", this.baseUrl);
      detailsUrl.searchParams.set("prk", productKey);
      const detailsResponse = await this.request(detailsUrl);
      const detailsBody = object(await detailsResponse.json());
      const details = object(detailsBody?.data) ?? detailsBody;
      const detailsTitle = [text(details?.name1), text(details?.name2)].filter(Boolean).join(" ");
      if (!details || !isTorobProductCandidateForDetails(detailsTitle, query) ||
          !this.confirmsNetworkGeneration(details, query)) {
        return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
      }
    }

    const productUrl = `https://torob.com/p/${encodeURIComponent(productKey)}/`;
    const sellersUrl = new URL("/v4/base-product/sellers/", this.baseUrl);
    sellersUrl.search = new URLSearchParams({ prk: productKey, page: "0", size: "30", list_type: "products_info" }).toString();
    const sellersResponse = await this.request(sellersUrl);
    const sellersBody = object(await sellersResponse.json());
    const sellers = Array.isArray(sellersBody?.results) ? sellersBody.results : [];

    const offers: ProviderOffer[] = sellers.map(object)
      .filter((seller): seller is JsonObject => seller !== null)
      .filter(seller => seller.availability !== false && seller.is_price_unreliable !== true)
      .map(seller => {
        const priceToman = positivePrice(seller.price);
        const shop = text(seller.shop_name) || text(seller.shop_name2);
        const title = [text(seller.name1), text(seller.name2)].filter(Boolean).join(" ").trim() || selected.title;
        const observed = text(seller.last_price_change_date);
        const observedAt = Number.isFinite(Date.parse(observed)) ? new Date(observed).toISOString() : fetchedAt;
        const url = isSafeTorobUrl(seller.page_url) || productUrl;
        if (!priceToman || !shop || containsUsedMarker(title)) return null;
        return { shop, priceToman, url, title, observedAt };
      })
      .filter((offer): offer is ProviderOffer => offer !== null)
      .slice(0, 30);

    const uniqueShops = new Set(offers.map(offer => offer.shop));
    const confidence = offers.length >= 5 ? 0.96 : offers.length >= 3 ? 0.9 : offers.length >= 2 ? 0.82 : offers.length === 1 ? 0.55 : 0;
    return {
      matchedProductTitle: selected.title,
      productUrl,
      offers,
      fetchedAt,
      confidence: uniqueShops.size > 1 ? confidence : Math.min(confidence, 0.55)
    };
  }

  private confirmsNetworkGeneration(details: JsonObject, query: DevicePriceQuery): boolean {
    const model = normalizeTorobText(query.model);
    const expected = model.includes("sm a155f") ? "4g" : model.includes("sm a156b") ? "5g" : null;
    if (!expected) return true;

    const networkValues: string[] = [];
    const keySpecs = Array.isArray(details.key_specs) ? details.key_specs : [];
    for (const group of keySpecs) {
      const items = Array.isArray(object(group)?.items) ? object(group)!.items as unknown[] : [];
      for (const item of items) {
        const row = object(item);
        const key = normalizeTorobText(text(row?.key));
        if (key.includes("شبکه") || key.includes("network")) {
          const values = Array.isArray(row?.value) ? row.value : [row?.value];
          networkValues.push(...values.map(text));
        }
      }
    }

    const variants = Array.isArray(details.variants) ? details.variants : [];
    for (const variant of variants) {
      const items = Array.isArray(object(variant)?.items) ? object(variant)!.items as unknown[] : [];
      for (const item of items) {
        const network = text(object(object(item)?.attributes)?.network);
        if (network) networkValues.push(network);
      }
    }

    const network = normalizeTorobText(networkValues.join("")).replace(/\s+/g, "");
    return expected === "4g"
      ? network.includes("4g") && !network.includes("5g")
      : network.includes("5g");
  }

  private async request(url: URL): Promise<Response> {
    const response = await this.fetcher(url, {
      method: "GET",
      headers: {
        "accept": "application/json",
        "accept-language": "fa-IR,fa;q=0.9,en;q=0.5",
        "user-agent": BROWSER_LIKE_USER_AGENT
      },
      redirect: "error"
    });
    if (!response.ok) throw new Error(`torob_http_${response.status}`);
    const contentType = response.headers.get("content-type") || "";
    if (!contentType.toLowerCase().includes("application/json")) throw new Error("torob_invalid_content_type");
    return response;
  }
}

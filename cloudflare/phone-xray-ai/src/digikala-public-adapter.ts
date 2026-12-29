import type {
  DevicePriceQuery,
  PriceProvider,
  ProviderOffer,
  ProviderSearchResult
} from "./price-provider";
import { isKnownTorobModelCode, isTorobProductCandidate } from "./iran-market";

const USER_AGENT =
  "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36 PhoneXray/1.3.0";
type JsonObject = Record<string, unknown>;

function object(value: unknown): JsonObject | null {
  return value && typeof value === "object" && !Array.isArray(value) ? value as JsonObject : null;
}

function readText(value: unknown): string {
  return typeof value === "string" ? value.trim() : "";
}

function positiveInteger(value: unknown): number | null {
  const number = typeof value === "number" ? value : Number(value);
  return Number.isSafeInteger(number) && number > 0 ? number : null;
}

function nested(objectValue: unknown, ...keys: string[]): unknown {
  let current: unknown = objectValue;
  for (const key of keys) current = object(current)?.[key];
  return current;
}

function collectProducts(value: unknown, output: JsonObject[] = [], seen = new Set<object>()): JsonObject[] {
  if (!value || typeof value !== "object" || seen.has(value as object)) return output;
  seen.add(value as object);
  if (Array.isArray(value)) {
    for (const item of value) collectProducts(item, output, seen);
    return output;
  }
  const item = value as JsonObject;
  const title = readText(item.title_fa) || readText(item.title);
  if (positiveInteger(item.id) && title &&
      (object(item.default_variant) || object(item.price))) {
    output.push(item);
  }
  for (const child of Object.values(item)) collectProducts(child, output, seen);
  return output;
}

function productTitle(product: JsonObject): string {
  return [readText(product.title_fa), readText(product.title_en), readText(product.title)]
    .filter(Boolean).join(" ").trim();
}

function productPriceRial(product: JsonObject): number | null {
  const candidates = [
    nested(product, "default_variant", "price", "selling_price"),
    nested(product, "default_variant", "price", "selling_price_after_discount"),
    nested(product, "price", "selling_price")
  ];
  for (const candidate of candidates) {
    const price = positiveInteger(candidate);
    if (price) return price;
  }
  return null;
}

function safeProductUrl(id: number): string {
  return `https://www.digikala.com/product/dkp-${id}/`;
}

export class DigikalaPublicAdapter implements PriceProvider {
  readonly id = "digikala-public";
  private readonly baseUrl: string;

  constructor(
    private readonly fetcher: typeof fetch = fetch,
    baseUrl = "https://api.digikala.com"
  ) {
    const parsed = new URL(baseUrl);
    if (parsed.protocol !== "https:" || parsed.hostname !== "api.digikala.com") {
      throw new Error("digikala_host_not_allowed");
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

    const searchUrl = new URL("/discovery/api/v2/search", this.baseUrl);
    const searchModel = query.model.toLocaleLowerCase("en-US").includes("sm-a155f")
      ? "Galaxy A15 4G"
      : query.model.toLocaleLowerCase("en-US").includes("sm-a156b")
        ? "Galaxy A15 5G"
        : query.model;
    searchUrl.search = new URLSearchParams({
      q: `${query.brand} ${searchModel}`,
      columns_per_page: "2"
    }).toString();
    const searchBody = await this.requestJson(searchUrl);
    const listing = Array.isArray(object(searchBody)?.data && object(object(searchBody)?.data)?.widgets)
      ? (object(object(searchBody)?.data)?.widgets as unknown[]).map(object).find(widget => widget?.type === "vertical_product_listing")
      : null;
    const listingProducts = Array.isArray(object(listing?.data)?.widgets)
      ? (object(listing?.data)?.widgets as unknown[]).map(object)
          .filter((widget): widget is JsonObject => widget?.type === "product" && object(widget.data) !== null)
          .map(widget => object(widget.data)!)
      : collectProducts(searchBody);
    const candidates = listingProducts
      .filter(product => readText(product.status) === "marketable" || !product.status)
      .filter(product => isTorobProductCandidate(productTitle(product), query))
      .map(product => ({ product, title: productTitle(product), id: positiveInteger(product.id)! }));

    // Search ranking is not proof of an exact variant. Ambiguous results are never priced.
    if (candidates.length !== 1) {
      return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
    }

    const selected = candidates[0];
    if (isKnownTorobModelCode(query.brand, query.model)) {
      const detailsUrl = new URL(`/product/v1/products/${selected.id}/`, this.baseUrl);
      const details = await this.requestJson(detailsUrl);
      const detailsText = JSON.stringify(details);
      if (!detailsText.toLocaleLowerCase("en-US").includes(query.model.toLocaleLowerCase("en-US"))) {
        return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
      }
    }

    const priceRial = productPriceRial(selected.product);
    if (!priceRial) {
      return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
    }
    // Digikala's public product API reports Rials; PhoneXray's market contract is Toman.
    const priceToman = Math.round(priceRial / 10);
    if (!Number.isSafeInteger(priceToman) || priceToman <= 0) {
      return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
    }

    const seller = readText(nested(selected.product, "default_variant", "seller", "title")) ||
      readText(nested(selected.product, "default_variant", "seller", "name")) ||
      "فروشندهٔ ثبت‌شده در دیجی‌کالا";
    const offer: ProviderOffer = {
      shop: seller,
      priceToman,
      url: safeProductUrl(selected.id),
      title: selected.title,
      observedAt: fetchedAt
    };
    return {
      matchedProductTitle: selected.title,
      productUrl: safeProductUrl(selected.id),
      offers: [offer],
      fetchedAt,
      confidence: 0.72
    };
  }

  private async requestJson(url: URL): Promise<unknown> {
    let current = new URL(url.toString());
    const visited = new Set<string>();
    let response: Response | null = null;
    for (let hop = 0; hop < 4; hop += 1) {
      const currentUrl = current.toString();
      if (visited.has(currentUrl)) throw new Error("digikala_redirect_loop");
      visited.add(currentUrl);
      response = await this.fetcher(current, {
        method: "GET",
        headers: {
          accept: "application/json",
          "accept-language": "fa-IR,fa;q=0.9,en;q=0.5",
          "user-agent": USER_AGENT,
          "x-web-client": "desktop",
          "x-web-optimize-response": "1",
          referer: "https://www.digikala.com/"
        },
        redirect: "manual",
        signal: AbortSignal.timeout(10_000)
      });
      if (![301, 302, 303, 307, 308].includes(response.status)) break;
      const location = response.headers.get("location");
      if (!location) throw new Error("digikala_redirect_missing_location");
      const nextUrl = new URL(location, current);
      if (nextUrl.protocol !== "https:" ||
          !["api.digikala.com", "www.digikala.com", "digikala.com"].includes(nextUrl.hostname)) {
        throw new Error("digikala_redirect_host_not_allowed");
      }
      await response.body?.cancel();
      current = nextUrl;
      response = null;
    }
    if (!response) throw new Error("digikala_too_many_redirects");
    if (!response.ok) throw new Error(`digikala_http_${response.status}`);
    const contentType = response.headers.get("content-type") || "";
    if (!contentType.toLowerCase().includes("application/json")) {
      throw new Error("digikala_invalid_content_type");
    }
    const body = await response.text();
    if (body.length > 2_000_000) throw new Error("digikala_response_too_large");
    return JSON.parse(body);
  }
}

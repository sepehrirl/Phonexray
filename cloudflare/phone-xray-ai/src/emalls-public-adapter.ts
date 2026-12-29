import type {
  DevicePriceQuery,
  PriceProvider,
  ProviderOffer,
  ProviderSearchResult
} from "./price-provider";
import { isKnownTorobModelCode, isTorobProductCandidate, normalizeTorobText } from "./iran-market";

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

    const searchText = query.brand + " " + query.model + " " + query.ramGb + "GB " + query.storageGb + "GB";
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
        isTorobProductCandidate(candidate.title, query)
      );

    // Emalls can return multiple catalog entries for one query; never choose by rank.
    if (candidates.length !== 1) {
      return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
    }

    const selected = candidates[0];
    const url = new URL(productPath(selected.id), SITE).toString();
    if (isKnownTorobModelCode(query.brand, query.model)) {
      const detailsResponse = await this.fetcher(url, {
        method: "GET",
        headers: {
          accept: "text/html,application/xhtml+xml",
          "user-agent": USER_AGENT
        },
        redirect: "error",
        signal: AbortSignal.timeout(10_000)
      });
      if (!detailsResponse.ok) throw new Error("emalls_product_http_" + detailsResponse.status);
      const details = await detailsResponse.text();
      if (details.length > MAX_RESPONSE_CHARS) throw new Error("emalls_product_too_large");
      if (!normalizeTorobText(details).includes(normalizeTorobText(query.model))) {
        return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
      }
    }

    const priceToman = parsePriceToman(selected.row.price);
    const shopCount = Number(selected.row.offcount);
    if (!priceToman || !Number.isSafeInteger(shopCount) || shopCount < 1) {
      return { matchedProductTitle: null, productUrl: null, offers: [], fetchedAt, confidence: 0 };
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
}

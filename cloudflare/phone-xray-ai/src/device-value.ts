import { TorobPublicAdapter } from "./torob-public-adapter";
import { DigikalaPublicAdapter } from "./digikala-public-adapter";
import { EmallsPublicAdapter } from "./emalls-public-adapter";
import type { DevicePriceQuery } from "./price-provider";

const MAX_REQUEST_BYTES = 4_096;
const CACHE_TTL_SECONDS = 1_800;
const DISCLAIMER = "قیمت‌ها از منابع عمومی ترب، دیجی‌کالا یا ایمالز دریافت می‌شوند؛ پیش از تصمیم‌گیری، قیمت و موجودی را در صفحهٔ منبع بررسی کنید.";

interface WorkerCache {
  match(request: Request): Promise<Response | undefined>;
  put(request: Request, response: Response): Promise<void>;
}

function workerCache(): WorkerCache | undefined {
  return (globalThis as unknown as { caches?: { default?: WorkerCache } }).caches?.default;
}

function json(data: unknown, status = 200, cacheSeconds = 0): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": cacheSeconds > 0 ? `public, max-age=${cacheSeconds}` : "no-store",
      "x-content-type-options": "nosniff"
    }
  });
}

async function readBoundedText(request: Request): Promise<string | null> {
  const declaredLength = Number(request.headers.get("content-length") || "0");
  if (declaredLength > MAX_REQUEST_BYTES || !request.body) return null;
  const reader = request.body.getReader();
  const chunks: Uint8Array[] = [];
  let total = 0;
  try {
    while (true) {
      const part = await reader.read();
      if (part.done) break;
      total += part.value.byteLength;
      if (total > MAX_REQUEST_BYTES) {
        await reader.cancel();
        return null;
      }
      chunks.push(part.value);
    }
  } finally {
    reader.releaseLock();
  }
  const bytes = new Uint8Array(total);
  let offset = 0;
  for (const chunk of chunks) {
    bytes.set(chunk, offset);
    offset += chunk.byteLength;
  }
  return new TextDecoder().decode(bytes);
}

function parseQuery(value: unknown): DevicePriceQuery | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const body = value as Record<string, unknown>;
  const brand = typeof body.brand === "string" ? body.brand.trim().slice(0, 60) : "";
  const model = typeof body.model === "string" ? body.model.trim().slice(0, 100) : "";
  const storageGb = Number.isSafeInteger(body.storage_gb) ? body.storage_gb as number : null;
  const ramGb = Number.isSafeInteger(body.ram_gb) ? body.ram_gb as number : null;
  const color = typeof body.color === "string" ? body.color.trim().slice(0, 40) : null;
  if (!brand || !model || !storageGb || !ramGb || storageGb < 1 || ramGb < 1 ||
      storageGb > 4_096 || ramGb > 512) return null;
  return { brand, model, storageGb, ramGb, color };
}

function cacheRequest(query: DevicePriceQuery): Request {
  const url = new URL("https://phonexray-price-cache.internal/v1/iran-market");
  url.search = new URLSearchParams({
    brand: query.brand,
    model: query.model,
    storage: String(query.storageGb),
    ram: String(query.ramGb),
    color: query.color || ""
  }).toString();
  return new Request(url.toString(), { method: "GET" });
}

function summarize(result: Awaited<ReturnType<TorobPublicAdapter["search"]>>, provider: string) {
  const prices = result.offers.map(offer => offer.priceToman).sort((a, b) => a - b);
  if (!result.matchedProductTitle || prices.length === 0) return null;
  const middle = Math.floor(prices.length / 2);
  const median = prices.length % 2 === 0
    ? Math.round((prices[middle - 1] + prices[middle]) / 2)
    : prices[middle];
  return {
    min_toman: prices[0],
    median_toman: median,
    max_toman: prices[prices.length - 1],
    shop_count: result.shopCount ?? new Set(result.offers.map(offer => offer.shop)).size,
    fetched_at: result.fetchedAt,
    sources: result.offers.map(offer => ({
      shop: offer.shop,
      price: offer.priceToman,
      url: offer.url,
      title: offer.title,
      observed_at: offer.observedAt
    })),
    provider,
    confidence: result.confidence
  };
}

export async function handleIranMarketRequest(request: Request): Promise<Response> {
  if (request.method !== "POST") return json({ success: false, error: "method_not_allowed" }, 405);
  const raw = await readBoundedText(request);
  if (raw === null) return json({ success: false, error: "invalid_or_oversized_request" }, 413);
  let parsed: unknown;
  try { parsed = JSON.parse(raw); } catch { return json({ success: false, error: "invalid_json" }, 400); }
  const query = parseQuery(parsed);
  if (!query) return json({ success: false, error: "exact_variant_required", new_price: null, disclaimer: DISCLAIMER }, 400);

  const key = cacheRequest(query);
  const cache = workerCache();
  if (cache) {
    const cached = await cache.match(key);
    if (cached) return cached;
  }

  const providers = [
    { id: "torob-public", adapter: new TorobPublicAdapter() },
    { id: "digikala-public", adapter: new DigikalaPublicAdapter() },
    { id: "emalls-public", adapter: new EmallsPublicAdapter() }
  ] as const;
  const unavailable: string[] = [];
  const providerErrors: Record<string, string> = {};

  for (const candidate of providers) {
    try {
      const result = await candidate.adapter.search(query);
      const newPrice = summarize(result, candidate.id);
      if (!newPrice) continue;
      const payload = {
        success: true,
        query: {
          brand: query.brand,
          model: query.model,
          storage_gb: query.storageGb,
          ram_gb: query.ramGb,
          color: query.color || null,
          market: "IR",
          currency: "TOMAN"
        },
        matched_product: result.matchedProductTitle,
        product_url: result.productUrl,
        new_price: newPrice,
        fetched_at: result.fetchedAt,
        provider: candidate.id,
        match_status: "strong_match",
        disclaimer: DISCLAIMER
      };
      const response = json(payload, 200, CACHE_TTL_SECONDS);
      if (cache) await cache.put(key, response.clone());
      return response;
    } catch (failure) {
      unavailable.push(candidate.id);
      const message = failure instanceof Error ? failure.message : "provider_unknown_error";
      providerErrors[candidate.id] = /^[a-z0-9_]{3,80}$/.test(message) ? message : "provider_request_failed";
    }
  }

  return json({
    success: false,
    query: {
      brand: query.brand,
      model: query.model,
      storage_gb: query.storageGb,
      ram_gb: query.ramGb,
      color: query.color || null,
      market: "IR",
      currency: "TOMAN"
    },
    matched_product: null,
    product_url: null,
    new_price: null,
    provider: null,
    attempted_providers: providers.map(item => item.id),
    unavailable_providers: unavailable,
    provider_errors: providerErrors,
    match_status: "no_strong_match",
    error: unavailable.length === providers.length ? "providers_temporarily_unavailable" : "no_exact_variant_found",
    disclaimer: DISCLAIMER
  }, 200);
}

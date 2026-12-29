import { normalizeIranMarketOffers, type IranMarketCondition, type RawMarketOffer } from "./iran-market";
import { searchWeb, type WebSearchEnvironment } from "./web-search";

export interface IranMarketDataBinding {
  fetch(request: Request): Promise<Response>;
}

export interface IranMarketEnvironment extends WebSearchEnvironment {
  IRAN_MARKET_DATA?: IranMarketDataBinding;
}

const MAX_REQUEST_BYTES = 8_192;
const MAX_PROVIDER_RESPONSE_BYTES = 256_000;

function response(data: unknown, status = 200): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "x-content-type-options": "nosniff"
    }
  });
}

async function readBoundedText(body: ReadableStream<Uint8Array> | null, limit: number): Promise<string | null> {
  if (!body) return null;
  const reader = body.getReader();
  const chunks: Uint8Array[] = [];
  let total = 0;
  try {
    while (true) {
      const part = await reader.read();
      if (part.done) break;
      total += part.value.byteLength;
      if (total > limit) {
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

function isRawOffer(value: unknown): value is RawMarketOffer {
  if (!value || typeof value !== "object") return false;
  const item = value as Record<string, unknown>;
  return typeof item.providerId === "string" &&
    typeof item.providerName === "string" &&
    typeof item.modelKey === "string" &&
    typeof item.title === "string" &&
    typeof item.priceToman === "number" &&
    (item.condition === "new" || item.condition === "used") &&
    typeof item.observedAt === "string" &&
    typeof item.url === "string";
}

function summarize(offers: ReturnType<typeof normalizeIranMarketOffers>, condition: IranMarketCondition) {
  const matching = offers.filter(offer => offer.condition === condition);
  if (matching.length === 0) {
    return {
      status: "unavailable" as const,
      offerCount: 0,
      providerCount: 0,
      lowToman: null,
      medianToman: null,
      highToman: null,
      latestObservedAt: null
    };
  }
  const prices = matching.map(offer => offer.priceToman).sort((a, b) => a - b);
  const middle = Math.floor(prices.length / 2);
  const median = prices.length % 2 === 0
    ? Math.round((prices[middle - 1] + prices[middle]) / 2)
    : prices[middle];
  return {
    status: "available" as const,
    offerCount: matching.length,
    providerCount: new Set(matching.map(offer => offer.providerId)).size,
    lowToman: prices[0],
    medianToman: median,
    highToman: prices[prices.length - 1],
    latestObservedAt: Math.max(...matching.map(offer => offer.observedAtEpochMs))
  };
}

export async function handleIranMarketRequest(
  request: Request,
  env: IranMarketEnvironment
): Promise<Response> {
  if (request.method !== "POST") {
    return response({ status: "unavailable", error: { code: "method_not_allowed" } }, 405);
  }
  let body: Record<string, unknown>;
  try {
    const declaredLength = Number(request.headers.get("content-length") || "0");
    if (declaredLength > MAX_REQUEST_BYTES) return response({ status: "unavailable", error: { code: "request_too_large" } }, 413);
    const raw = await readBoundedText(request.body, MAX_REQUEST_BYTES);
    if (raw === null) return response({ status: "unavailable", error: { code: "request_too_large" } }, 413);
    const parsed: unknown = JSON.parse(raw);
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) throw new Error("invalid");
    body = parsed as Record<string, unknown>;
  } catch {
    return response({ status: "unavailable", error: { code: "invalid_request" } }, 400);
  }

  const modelKey = typeof body.modelKey === "string" ? body.modelKey.trim().toLocaleLowerCase("en-US") : "";
  const modelLabel = typeof body.modelLabel === "string" ? body.modelLabel.trim() : "";
  if (!/^[a-z0-9][a-z0-9._-]{1,119}$/.test(modelKey) || !modelLabel || modelLabel.length > 160) {
    return response({ status: "unavailable", error: { code: "invalid_device_model" } }, 400);
  }

  if (!env.IRAN_MARKET_DATA) {
    const webResearch = await searchWeb(
      env,
      `${modelLabel} ${modelKey} قیمت گوشی ایران تومان فروشگاه بازار`,
      6
    );
    if (webResearch.status === "available") {
      const emptyOffers = normalizeIranMarketOffers([], modelKey);
      return response({
        status: "research_only",
        market: "IR",
        currency: "TOMAN",
        modelKey,
        modelLabel,
        generatedAt: Date.now(),
        new: summarize(emptyOffers, "new"),
        used: summarize(emptyOffers, "used"),
        offers: [],
        webResearch: {
          status: webResearch.status,
          query: webResearch.query,
          provider: webResearch.provider,
          items: webResearch.items
        }
      });
    }
    return response({ status: "unavailable", error: { code: "market_data_unavailable" } }, 503);
  }

  let upstream: Response;
  try {
    upstream = await env.IRAN_MARKET_DATA.fetch(new Request("https://market-data.internal/v1/search", {
      method: "POST",
      headers: { "content-type": "application/json", "accept": "application/json" },
      body: JSON.stringify({ market: "IR", currency: "TOMAN", modelKey, modelLabel })
    }));
  } catch {
    return response({ status: "unavailable", error: { code: "market_data_provider_error" } }, 502);
  }
  if (!upstream.ok) {
    return response({ status: "unavailable", error: { code: "market_data_provider_error" } }, 502);
  }

  let providerBody: unknown;
  try {
    const raw = await readBoundedText(upstream.body, MAX_PROVIDER_RESPONSE_BYTES);
    if (raw === null) throw new Error("provider_response_too_large");
    providerBody = JSON.parse(raw);
  } catch {
    return response({ status: "unavailable", error: { code: "invalid_market_data" } }, 502);
  }

  const rawOffers = providerBody && typeof providerBody === "object" &&
    Array.isArray((providerBody as Record<string, unknown>).offers)
    ? (providerBody as { offers: unknown[] }).offers.filter(isRawOffer).slice(0, 100)
    : [];
  const offers = normalizeIranMarketOffers(rawOffers, modelKey);
  const newPrices = summarize(offers, "new");
  const usedPrices = summarize(offers, "used");
  const hasOffers = newPrices.offerCount + usedPrices.offerCount > 0;

  return response({
    status: hasOffers ? "available" : "unavailable",
    market: "IR",
    currency: "TOMAN",
    modelKey,
    modelLabel,
    generatedAt: Date.now(),
    new: newPrices,
    used: usedPrices,
    offers: offers.map(offer => ({
      providerId: offer.providerId,
      providerName: offer.providerName,
      title: offer.title,
      priceToman: offer.priceToman,
      condition: offer.condition,
      observedAt: offer.observedAtEpochMs,
      url: offer.url
    }))
  });
}

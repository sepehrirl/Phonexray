import { describe, expect, it, vi } from "vitest";
import worker, { type Env } from "../src/index";
import type { RawMarketOffer } from "../src/iran-market";

const offer: RawMarketOffer = {
  providerId: "provider-a",
  providerName: "Iran Market Provider",
  modelKey: "samsung-sm-a155f-128gb",
  title: "Samsung Galaxy A15 4G 128GB",
  priceToman: 8_500_000,
  condition: "new",
  observedAt: "2026-12-29T11:30:00.000Z",
  url: "https://market.example/item/1"
};

function request(body: unknown): Request {
  return new Request("https://worker.test/v1/device-value/market", {
    method: "POST",
    headers: {
      "content-type": "application/json",
      "cf-connecting-ip": "198.51.100.220"
    },
    body: JSON.stringify(body)
  });
}

describe("Iran device market endpoint", () => {
  it("reports market data unavailable instead of inventing prices when no provider is configured", async () => {
    const response = await worker.fetch(request({
      modelKey: "samsung-sm-a155f-128gb",
      modelLabel: "Samsung Galaxy A15 4G 128GB"
    }), { AI: { run: vi.fn() } } as unknown as Env);

    expect(response.status).toBe(503);
    expect(await response.json()).toMatchObject({
      status: "unavailable",
      error: { code: "market_data_unavailable" }
    });
  });

  it("rejects a missing or malformed model key before contacting the provider", async () => {
    const fetch = vi.fn();
    const response = await worker.fetch(request({ modelKey: " " }), {
      AI: { run: vi.fn() },
      IRAN_MARKET_DATA: { fetch }
    } as unknown as Env);

    expect(response.status).toBe(400);
    expect(fetch).not.toHaveBeenCalled();
  });

  it("returns structured Iran-only new and used price ranges from validated provider offers", async () => {
    const fetch = vi.fn(async () => new Response(JSON.stringify({
      offers: [
        offer,
        { ...offer, providerId: "provider-b", providerName: "Second provider", priceToman: 8_900_000, url: "https://market.example/item/2" },
        { ...offer, providerId: "used-provider", condition: "used", priceToman: 6_700_000, url: "https://market.example/item/3" },
        { ...offer, modelKey: "different-model", priceToman: 1_000_000, url: "https://market.example/item/4" }
      ]
    }), { status: 200, headers: { "content-type": "application/json" } }));
    const response = await worker.fetch(request({
      modelKey: "samsung-sm-a155f-128gb",
      modelLabel: "Samsung Galaxy A15 4G 128GB"
    }), {
      AI: { run: vi.fn() },
      IRAN_MARKET_DATA: { fetch }
    } as unknown as Env);

    expect(response.status).toBe(200);
    expect(await response.json()).toMatchObject({
      market: "IR",
      currency: "TOMAN",
      modelKey: "samsung-sm-a155f-128gb",
      new: { offerCount: 2, lowToman: 8_500_000, highToman: 8_900_000 },
      used: { offerCount: 1, lowToman: 6_700_000, highToman: 6_700_000 }
    });
    expect(fetch).toHaveBeenCalledOnce();
  });

  it("returns web research links without inventing a price when no licensed market feed is connected", async () => {
    const websearch = vi.fn(async (_input: { gatewayId: string; query: string; provider: string; limit: number; byokAlias?: string }) => new Response(JSON.stringify({
      items: [{
        title: "Iranian phone listing",
        url: "https://shop.example.ir/galaxy-a15",
        description: "قیمت و مشخصات گوشی در بازار ایران"
      }]
    }), { status: 200, headers: { "content-type": "application/json" } }));
    const response = await worker.fetch(request({
      modelKey: "samsung-sm-a155f-128gb",
      modelLabel: "Samsung Galaxy A15 4G 128GB"
    }), {
      AI: { run: vi.fn(), websearch },
      WEB_SEARCH_GATEWAY_ID: "default",
      WEB_SEARCH_PROVIDER: "exa"
    } as unknown as Env);

    expect(response.status).toBe(200);
    expect(await response.json()).toMatchObject({
      status: "research_only",
      market: "IR",
      currency: "TOMAN",
      new: { status: "unavailable", lowToman: null, medianToman: null, highToman: null },
      used: { status: "unavailable", lowToman: null, medianToman: null, highToman: null },
      webResearch: {
        status: "available",
        items: [{ title: "Iranian phone listing", url: "https://shop.example.ir/galaxy-a15" }]
      }
    });
    expect(websearch).toHaveBeenCalledOnce();
    expect(websearch.mock.calls[0][0].query).toContain("samsung-sm-a155f-128gb");
  });

  it("does not turn a provider failure into a price estimate", async () => {
    const response = await worker.fetch(request({
      modelKey: "samsung-sm-a155f-128gb",
      modelLabel: "Samsung Galaxy A15 4G 128GB"
    }), {
      AI: { run: vi.fn() },
      IRAN_MARKET_DATA: { fetch: vi.fn(async () => new Response("upstream unavailable", { status: 503 })) }
    } as unknown as Env);

    expect(response.status).toBe(502);
    expect(await response.json()).toMatchObject({
      status: "unavailable",
      error: { code: "market_data_provider_error" }
    });
  });
  it("rate limits repeated market lookups from the same client", async () => {
    const env = {
      AI: { run: vi.fn() },
      IRAN_MARKET_DATA: {
        fetch: vi.fn(async () => new Response(JSON.stringify({ offers: [] }), { status: 200 }))
      }
    } as unknown as Env;
    let last: Response | undefined;
    for (let index = 0; index < 9; index += 1) {
      last = await worker.fetch(new Request("https://worker.test/v1/device-value/market", {
        method: "POST",
        headers: { "content-type": "application/json", "cf-connecting-ip": "203.0.113.99" },
        body: JSON.stringify({ modelKey: "samsung-sm-a155f", modelLabel: "Samsung SM-A155F" })
      }), env);
    }
    expect(last?.status).toBe(429);
  });

});

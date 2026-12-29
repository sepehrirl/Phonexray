import { describe, expect, it } from "vitest";
import { normalizeIranMarketOffers, type RawMarketOffer } from "../src/iran-market";

const now = Date.parse("2026-12-29T12:00:00.000Z");
const valid = (overrides: Partial<RawMarketOffer> = {}): RawMarketOffer => ({
  providerId: "licensed-provider",
  providerName: "Iran Market Provider",
  modelKey: "samsung-sm-a155f-128gb",
  title: "Samsung Galaxy A15 4G 128GB",
  priceToman: 8_500_000,
  condition: "new",
  observedAt: "2026-12-29T11:30:00.000Z",
  url: "https://market.example/item/1",
  ...overrides
});

describe("Iran market offer normalization", () => {
  it("keeps only fresh, valid, exact-model offers in Toman", () => {
    const offers = normalizeIranMarketOffers([
      valid(),
      valid({ providerId: "other", priceToman: 8_700_000, url: "https://market.example/item/2" }),
      valid({ modelKey: "samsung-sm-a155f-256gb" }),
      valid({ observedAt: "2026-12-28T00:00:00.000Z" }),
      valid({ observedAt: "2026-12-29T13:00:00.000Z" }),
      valid({ priceToman: 0 }),
      valid({ priceToman: -100 }),
      valid({ url: "http://market.example/item/3" })
    ], "samsung-sm-a155f-128gb", now);

    expect(offers).toHaveLength(2);
    expect(offers.map(offer => offer.priceToman)).toEqual([8_500_000, 8_700_000]);
  });

  it("does not mix new and used listings", () => {
    const offers = normalizeIranMarketOffers([
      valid(),
      valid({ providerId: "used", condition: "used", priceToman: 6_000_000 })
    ], "samsung-sm-a155f-128gb", now);

    expect(offers.filter(offer => offer.condition === "new")).toHaveLength(1);
    expect(offers.filter(offer => offer.condition === "used")).toHaveLength(1);
  });

  it("rejects unknown conditions, invalid dates, and missing source identity", () => {
    const offers = normalizeIranMarketOffers([
      valid({ condition: "refurbished" as RawMarketOffer["condition"] }),
      valid({ observedAt: "not-a-date" }),
      valid({ providerName: "" }),
      valid({ providerId: "" })
    ], "samsung-sm-a155f-128gb", now);

    expect(offers).toHaveLength(0);
  });

  it("returns no estimates when the provider data is stale or mismatched", () => {
    const offers = normalizeIranMarketOffers([
      valid({ observedAt: "2026-12-27T00:00:00.000Z" }),
      valid({ modelKey: "different-phone" })
    ], "samsung-sm-a155f-128gb", now);

    expect(offers).toHaveLength(0);
  });
});

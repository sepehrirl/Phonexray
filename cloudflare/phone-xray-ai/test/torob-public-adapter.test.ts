import { describe, expect, it, vi } from "vitest";
import { TorobPublicAdapter } from "../src/torob-public-adapter";
import type { DevicePriceQuery } from "../src/price-provider";

const query: DevicePriceQuery = {
  brand: "Samsung",
  model: "Galaxy A15 4G",
  storageGb: 128,
  ramGb: 6
};

function json(data: unknown) {
  return new Response(JSON.stringify(data), { status: 200, headers: { "content-type": "application/json" } });
}

describe("TorobPublicAdapter", () => {
  it("only returns seller offers when brand, exact model, RAM and storage all match", async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce(json({ results: [
        { random_key: "product-exact", name1: "گوشی سامسونگ Galaxy A15 4G", name2: "6GB RAM 128GB", price: 8_500_000 },
        { random_key: "product-wrong-storage", name1: "Samsung Galaxy A15 4G", name2: "6GB RAM 256GB", price: 7_000_000 },
        { random_key: "product-wrong-model", name1: "Samsung Galaxy A14", name2: "6GB RAM 128GB", price: 5_000_000 }
      ] }))
      .mockResolvedValueOnce(json({ results: [
        { shop_name: "فروشگاه اول", price: 8_600_000, page_url: "https://torob.com/p/product-exact/", availability: true, is_price_unreliable: false },
        { shop_name: "فروشگاه دوم", price: 8_900_000, page_url: "https://torob.com/p/product-exact/", availability: true, is_price_unreliable: false },
        { shop_name: "نامعتبر", price: 1, page_url: "https://torob.com/p/product-exact/", availability: true, is_price_unreliable: true }
      ] }));
    const adapter = new TorobPublicAdapter(fetcher as typeof fetch, "https://api.torob.com");
    const result = await adapter.search(query);
    expect(result.matchedProductTitle).toContain("Galaxy A15 4G");
    expect(result.offers).toHaveLength(2);
    expect(result.offers.map(item => item.priceToman)).toEqual([8_600_000, 8_900_000]);
    expect(fetcher).toHaveBeenCalledTimes(2);
  });

  it("returns no match when RAM or storage is absent from the candidate title", async () => {
    const fetcher = vi.fn().mockResolvedValue(json({ results: [
      { random_key: "ambiguous", name1: "Samsung Galaxy A15 4G", name2: "", price: 8_500_000 }
    ] }));
    const adapter = new TorobPublicAdapter(fetcher as typeof fetch, "https://api.torob.com");
    const result = await adapter.search(query);
    expect(result.matchedProductTitle).toBeNull();
    expect(result.offers).toEqual([]);
    expect(fetcher).toHaveBeenCalledTimes(1);
  });

  it("does not return a price when multiple exact catalog products remain ambiguous", async () => {
    const fetcher = vi.fn().mockResolvedValue(json({ results: [
      { random_key: "one", name1: "Samsung Galaxy A15 4G", name2: "6GB RAM 128GB" },
      { random_key: "two", name1: "Samsung Galaxy A15 4G", name2: "6GB RAM 128GB" }
    ] }));
    const adapter = new TorobPublicAdapter(fetcher as typeof fetch, "https://api.torob.com");
    const result = await adapter.search(query);
    expect(result.matchedProductTitle).toBeNull();
    expect(fetcher).toHaveBeenCalledTimes(1);
  });

  it("does not call Torob when the requested variant is incomplete", async () => {
    const fetcher = vi.fn();
    const adapter = new TorobPublicAdapter(fetcher as typeof fetch, "https://api.torob.com");
    await expect(adapter.search({ ...query, storageGb: null as unknown as number })).resolves.toMatchObject({
      matchedProductTitle: null,
      offers: []
    });
    expect(fetcher).not.toHaveBeenCalled();
  });

  it("uses only GET requests with a transparent browser-like user agent and no user identifiers", async () => {
    const fetcher = vi.fn().mockResolvedValue(json({ results: [] }));
    const adapter = new TorobPublicAdapter(fetcher as typeof fetch, "https://api.torob.com");
    await adapter.search(query);
    const [url, init] = fetcher.mock.calls[0];
    expect(String(url)).toContain("/v4/base-product/search/");
    expect(init?.method).toBe("GET");
    expect(new Headers(init?.headers).get("user-agent")).toContain("PhoneXray");
    expect(new Headers(init?.headers).has("cookie")).toBe(false);
  });
});

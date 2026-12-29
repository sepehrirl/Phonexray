import { describe, expect, it, vi } from "vitest";
import { EmallsPublicAdapter } from "../src/emalls-public-adapter";
import type { DevicePriceQuery } from "../src/price-provider";

const query: DevicePriceQuery = {
  brand: "Samsung",
  model: "Galaxy A15 4G",
  storageGb: 128,
  ramGb: 6
};

function json(data: unknown) {
  return new Response(JSON.stringify(data), {
    status: 200,
    headers: { "content-type": "application/json" }
  });
}

describe("EmallsPublicAdapter", () => {
  it("returns the lowest Toman listing only for one exact new variant", async () => {
    const fetcher = vi.fn().mockResolvedValue(json({
      lstsearchresualt: [{
        id: 12345,
        title: "گوشی موبایل سامسونگ Galaxy A15 4G رم 6 گیگابایت حافظه 128 گیگابایت",
        price: "۸۹,۰۰۰,۰۰۰",
        offcount: 12
      }]
    }));
    const result = await new EmallsPublicAdapter(fetcher as typeof fetch).search(query);

    expect(result.matchedProductTitle).toContain("Galaxy A15 4G");
    expect(result.offers).toHaveLength(1);
    expect(result.offers[0]).toMatchObject({
      priceToman: 89_000_000,
      url: "https://emalls.ir/%D9%85%D8%B4%D8%AE%D8%B5%D8%A7%D8%AA~id~12345"
    });
    expect(fetcher).toHaveBeenCalledTimes(1);
    const [url, init] = fetcher.mock.calls[0];
    expect(String(url)).toBe("https://emalls.ir/swservice/site_search");
    expect(init?.method).toBe("POST");
    expect(new Headers(init?.headers).get("x-requested-with")).toBe("XMLHttpRequest");
    expect(new Headers(init?.headers).has("cookie")).toBe(false);
  });

  it("rejects wrong RAM or storage and ambiguous results", async () => {
    const fetcher = vi.fn().mockResolvedValue(json({
      lstsearchresualt: [
        { id: 1, title: "Samsung Galaxy A15 4G 6GB RAM 256GB", price: "80,000,000", offcount: 4 },
        { id: 2, title: "Samsung Galaxy A15 4G 8GB RAM 128GB", price: "82,000,000", offcount: 5 }
      ]
    }));
    const result = await new EmallsPublicAdapter(fetcher as typeof fetch).search(query);
    expect(result.matchedProductTitle).toBeNull();
    expect(result.offers).toEqual([]);
  });

  it("verifies known model codes on the product page", async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce(json({
        lstsearchresualt: [{
          id: 12345,
          title: "گوشی موبایل سامسونگ Galaxy A15 4G رم 6 گیگابایت حافظه 128 گیگابایت",
          price: "۸۹,۰۰۰,۰۰۰",
          offcount: 12
        }]
      }))
      .mockResolvedValueOnce(new Response("<html>SM-A155F/DSN Samsung Galaxy A15 4G</html>", {
        status: 200,
        headers: { "content-type": "text/html; charset=utf-8" }
      }));
    const result = await new EmallsPublicAdapter(fetcher as typeof fetch).search({
      ...query,
      model: "SM-A155F"
    });
    expect(result.offers).toHaveLength(1);
    expect(fetcher).toHaveBeenCalledTimes(2);
  });

  it("does not price a model-code result without exact code confirmation", async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce(json({
        lstsearchresualt: [{
          id: 12345,
          title: "گوشی موبایل سامسونگ Galaxy A15 4G رم 6 گیگابایت حافظه 128 گیگابایت",
          price: "۸۹,۰۰۰,۰۰۰",
          offcount: 12
        }]
      }))
      .mockResolvedValueOnce(new Response("<html>Samsung Galaxy A15 4G 6/128GB</html>", {
        status: 200,
        headers: { "content-type": "text/html; charset=utf-8" }
      }));
    const result = await new EmallsPublicAdapter(fetcher as typeof fetch).search({
      ...query,
      model: "SM-A155F"
    });
    expect(result.offers).toEqual([]);
  });

  it("does not request upstream data for incomplete variants", async () => {
    const fetcher = vi.fn();
    const result = await new EmallsPublicAdapter(fetcher as typeof fetch).search({
      ...query,
      ramGb: null
    });
    expect(result.offers).toEqual([]);
    expect(fetcher).not.toHaveBeenCalled();
  });
});

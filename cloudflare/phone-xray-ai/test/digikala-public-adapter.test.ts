import { describe, expect, it, vi } from "vitest";
import { DigikalaPublicAdapter } from "../src/digikala-public-adapter";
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

function discoverySearch(products: Record<string, unknown>[], sponsored: Record<string, unknown>[] = []) {
  return json({ data: { widgets: [
    { type: "vertical_product_listing", data: { widgets: products.map(data => ({ type: "product", data })) } },
    { type: "sponsored_products", data: { widgets: sponsored.map(data => ({ type: "product", data })) } }
  ] } });
}

describe("DigikalaPublicAdapter", () => {
  it("returns a Toman offer only for the exact brand, model, RAM and storage", async () => {
    const fetcher = vi.fn().mockResolvedValue(discoverySearch([
          {
            id: 12345,
            title_fa: "گوشی سامسونگ Galaxy A15 4G رم 6 گیگابایت حافظه 128 گیگابایت",
            default_variant: { price: { selling_price: 89_000_000 } }
          },
          {
            id: 12346,
            title_fa: "گوشی سامسونگ Galaxy A15 4G رم 6 گیگابایت حافظه 256 گیگابایت",
            default_variant: { price: { selling_price: 79_000_000 } }
          }
        ], [
          { id: 99999, title_fa: "Samsung Galaxy A15 4G 6GB RAM 128GB sponsored", default_variant: { price: { selling_price: 1 } } }
        ]));
    const adapter = new DigikalaPublicAdapter(fetcher as typeof fetch);
    const result = await adapter.search(query);

    expect(result.matchedProductTitle).toContain("Galaxy A15 4G");
    expect(result.offers).toHaveLength(1);
    expect(result.offers[0]).toMatchObject({
      shop: "فروشندهٔ ثبت‌شده در دیجی‌کالا",
      priceToman: 8_900_000,
      url: "https://www.digikala.com/product/dkp-12345/"
    });
    expect(fetcher).toHaveBeenCalledTimes(1);
    expect(String(fetcher.mock.calls[0][0])).toContain("/discovery/api/v2/search");
  });

  it("verifies model codes against product details before returning a price", async () => {
    const modelCodeQuery = { ...query, model: "SM-A155F" };
    const fetcher = vi.fn()
      .mockResolvedValueOnce(json({
        data: { widgets: [{ type: "vertical_product_listing", data: { widgets: [{ type: "product", data: {
          id: 12345,
          title_fa: "گوشی سامسونگ Galaxy A15 رم 6 گیگابایت حافظه 128 گیگابایت",
          default_variant: { price: { selling_price: 89_000_000 } }
        } }] } }] }
      }))
      .mockResolvedValueOnce(json({
        data: { product: { title_fa: "Samsung Galaxy A15 SM-A155F/DSN 6/128GB" } }
      }));
    const adapter = new DigikalaPublicAdapter(fetcher as typeof fetch);
    const result = await adapter.search(modelCodeQuery);
    expect(result.offers).toHaveLength(1);
    expect(result.offers[0].priceToman).toBe(8_900_000);
    expect(String(fetcher.mock.calls[1][0])).toContain("/product/v1/products/12345/");
  });

  it("rejects a model-code result if details do not contain the exact code", async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce(json({
        data: { widgets: [{ type: "vertical_product_listing", data: { widgets: [{ type: "product", data: {
          id: 12345,
          title_fa: "گوشی سامسونگ Galaxy A15 رم 6 گیگابایت حافظه 128 گیگابایت",
          default_variant: { price: { selling_price: 89_000_000 } }
        } }] } }] }
      }))
      .mockResolvedValueOnce(json({
        data: { product: { title_fa: "Samsung Galaxy A15 6/128GB" } }
      }));
    const adapter = new DigikalaPublicAdapter(fetcher as typeof fetch);
    const result = await adapter.search({ ...query, model: "SM-A155F" });
    expect(result.matchedProductTitle).toBeNull();
    expect(result.offers).toEqual([]);
  });

  it("returns no price for ambiguous exact variants", async () => {
    const fetcher = vi.fn().mockResolvedValue(discoverySearch([
        { id: 1, title_fa: "Samsung Galaxy A15 4G 6GB RAM 128GB", default_variant: { price: { selling_price: 80_000_000 } } },
        { id: 2, title_fa: "Samsung Galaxy A15 4G 6GB RAM 128GB", default_variant: { price: { selling_price: 82_000_000 } } }
      ]));
    const result = await new DigikalaPublicAdapter(fetcher as typeof fetch).search(query);
    expect(result.offers).toEqual([]);
    expect(fetcher).toHaveBeenCalledTimes(1);
  });

  it("follows a bounded HTTPS redirect on the Digikala host", async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce(new Response(null, { status: 302, headers: { location: "/discovery/api/v2/search?redirected=1" } }))
      .mockResolvedValueOnce(discoverySearch([{
        id: 12345,
        title_fa: "Samsung Galaxy A15 4G 6GB RAM 128GB",
        default_variant: { price: { selling_price: 89_000_000 } }
      }]));
    const result = await new DigikalaPublicAdapter(fetcher as typeof fetch).search(query);
    expect(result.offers).toHaveLength(1);
    expect(fetcher).toHaveBeenCalledTimes(2);
    expect(fetcher.mock.calls[0][1]?.redirect).toBe("manual");
  });

  it("rejects redirects to untrusted hosts", async () => {
    const fetcher = vi.fn().mockResolvedValue(new Response(null, {
      status: 302,
      headers: { location: "https://example.com/redirect" }
    }));
    await expect(new DigikalaPublicAdapter(fetcher as typeof fetch).search(query))
      .rejects.toThrow("digikala_redirect_host_not_allowed");
  });

  it("rejects non-HTTPS and non-Digikala hosts", () => {
    expect(() => new DigikalaPublicAdapter(fetch, "http://api.digikala.com")).toThrow("digikala_host_not_allowed");
    expect(() => new DigikalaPublicAdapter(fetch, "https://example.com")).toThrow("digikala_host_not_allowed");
  });

  it("does not call upstream when RAM or storage is missing", async () => {
    const fetcher = vi.fn();
    await new DigikalaPublicAdapter(fetcher as typeof fetch).search({ ...query, ramGb: null });
    expect(fetcher).not.toHaveBeenCalled();
  });
});

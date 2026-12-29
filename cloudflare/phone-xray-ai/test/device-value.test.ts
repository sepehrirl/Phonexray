import { afterEach, describe, expect, it, vi } from "vitest";
import worker from "../src/index";

const body = {
  brand: "Samsung",
  model: "Galaxy A15 4G",
  storage_gb: 128,
  ram_gb: 6
};

function torobJson(data: unknown) {
  return new Response(JSON.stringify(data), { status: 200, headers: { "content-type": "application/json" } });
}

afterEach(() => vi.unstubAllGlobals());

describe("Iran market device value endpoint", () => {
  it("returns structured Toman prices and source links for one exact new-phone variant", async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce(torobJson({ results: [
        { random_key: "product-exact-123", name1: "Samsung Galaxy A15 4G", name2: "6GB RAM 128GB" }
      ] }))
      .mockResolvedValueOnce(torobJson({ results: [
        { shop_name: "فروشگاه اول", price: 8_600_000, page_url: "https://torob.com/p/product-exact-123/", availability: true },
        { shop_name: "فروشگاه دوم", price: 8_900_000, page_url: "https://torob.com/p/product-exact-123/", availability: true }
      ] }));
    vi.stubGlobal("fetch", fetcher);

    const response = await worker.fetch(new Request("https://worker.test/v1/device-value/market", {
      method: "POST",
      headers: { "content-type": "application/json", "cf-connecting-ip": "198.51.100.11" },
      body: JSON.stringify(body)
    }), {} as never);
    const result = await response.json() as Record<string, any>;

    expect(response.status).toBe(200);
    expect(result).toMatchObject({
      success: true,
      query: { market: "IR", currency: "TOMAN", storage_gb: 128, ram_gb: 6 },
      new_price: {
        min_toman: 8_600_000,
        median_toman: 8_750_000,
        max_toman: 8_900_000,
        shop_count: 2,
        provider: "torob-public"
      },
      disclaimer: expect.stringContaining("ترب")
    });
    expect(result.new_price.sources).toHaveLength(2);
    expect(fetcher).toHaveBeenCalledTimes(2);
  });

  it("returns null instead of a price when no exact RAM/storage match exists across providers", async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce(torobJson({ results: [
        { random_key: "near-match-123", name1: "Samsung Galaxy A15 4G", name2: "6GB RAM 256GB" }
      ] }))
      .mockResolvedValueOnce(torobJson({ data: { widgets: [
        { type: "vertical_product_listing", data: { widgets: [] } }
      ] } }))
      .mockResolvedValueOnce(torobJson({ lstsearchresualt: [
        { id: 2, title: "Samsung Galaxy A15 4G 6GB RAM 256GB", price: "79,000,000", offcount: 10 }
      ] }));
    vi.stubGlobal("fetch", fetcher);
    const response = await worker.fetch(new Request("https://worker.test/v1/device-value/market", {
      method: "POST",
      headers: { "content-type": "application/json", "cf-connecting-ip": "198.51.100.12" },
      body: JSON.stringify(body)
    }), {} as never);
    const result = await response.json() as Record<string, any>;
    expect(result.success).toBe(false);
    expect(result.new_price).toBeNull();
    expect(result.match_status).toBe("no_strong_match");
    expect(fetcher).toHaveBeenCalledTimes(3);
  });

  it("rejects incomplete variant data before any upstream request", async () => {
    const fetcher = vi.fn();
    vi.stubGlobal("fetch", fetcher);
    const response = await worker.fetch(new Request("https://worker.test/v1/device-value/market", {
      method: "POST",
      headers: { "content-type": "application/json", "cf-connecting-ip": "198.51.100.13" },
      body: JSON.stringify({ brand: "Samsung", model: "Galaxy A15", storage_gb: null, ram_gb: 6 })
    }), {} as never);
    expect(response.status).toBe(400);
    expect(fetcher).not.toHaveBeenCalled();
  });

  it("fails gracefully when all public providers reject ordinary requests", async () => {
    const fetcher = vi.fn().mockResolvedValue(new Response("blocked", { status: 490 }));
    vi.stubGlobal("fetch", fetcher);
    const response = await worker.fetch(new Request("https://worker.test/v1/device-value/market", {
      method: "POST",
      headers: { "content-type": "application/json", "cf-connecting-ip": "198.51.100.14" },
      body: JSON.stringify(body)
    }), {} as never);
    const result = await response.json() as Record<string, unknown>;
    expect(response.status).toBe(200);
    expect(result.success).toBe(false);
    expect(result.new_price).toBeNull();
    expect(fetcher).toHaveBeenCalledTimes(3);
  });

  it("falls back to an exact Digikala listing when Torob is blocked", async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce(new Response("blocked", { status: 490 }))
      .mockResolvedValueOnce(torobJson({ data: { products: [{
        id: 12345,
        title_fa: "گوشی سامسونگ Galaxy A15 4G رم 6 گیگابایت حافظه 128 گیگابایت",
        default_variant: { price: { selling_price: 89_000_000 } }
      }] } }));
    vi.stubGlobal("fetch", fetcher);
    const response = await worker.fetch(new Request("https://worker.test/v1/device-value/market", {
      method: "POST",
      headers: { "content-type": "application/json", "cf-connecting-ip": "198.51.100.15" },
      body: JSON.stringify(body)
    }), {} as never);
    const result = await response.json() as Record<string, any>;
    expect(response.status).toBe(200);
    expect(result.success).toBe(true);
    expect(result.provider).toBe("digikala-public");
    expect(result.new_price).toMatchObject({ min_toman: 8_900_000, median_toman: 8_900_000, max_toman: 8_900_000 });
    expect(result.new_price.sources[0].url).toContain("digikala.com/product/dkp-12345");
    expect(fetcher).toHaveBeenCalledTimes(2);
  });

  it("falls back to Emalls when Torob and Digikala are unavailable", async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce(new Response("blocked", { status: 490 }))
      .mockResolvedValueOnce(new Response("blocked", { status: 503 }))
      .mockResolvedValueOnce(torobJson({ lstsearchresualt: [{
        id: 54321,
        title: "گوشی سامسونگ Galaxy A15 4G 6GB RAM 128GB",
        price: "۸۹,۰۰۰,۰۰۰",
        offcount: 12
      }] }))
      .mockResolvedValueOnce(new Response(`<html><head><link rel="canonical" href="https://emalls.ir/مشخصات~id~54321" /></head><body>
        <h1>Samsung Galaxy A15 4G 6GB RAM 128GB</h1>
        <div class="shop-row" isused="false" refur="false" inorg="false" endlist="0" data-mojod="1" data-price="890000000" data-sname="فروشگاه تست">
          <span class="lbl-update">بروزشده در <span>۱ ساعت پیش</span></span>
          <span class="btn shop-button" data-url="https://click.emalls.ir/click?itemid=54321&amp;exid=1">مشاهده فروشنده</span>
        </div>
      </body></html>`, { status: 200, headers: { "content-type": "text/html; charset=utf-8" } }))
      .mockResolvedValueOnce(torobJson([]));
    vi.stubGlobal("fetch", fetcher);
    const response = await worker.fetch(new Request("https://worker.test/v1/device-value/market", {
      method: "POST",
      headers: { "content-type": "application/json", "cf-connecting-ip": "198.51.100.16" },
      body: JSON.stringify(body)
    }), {} as never);
    const result = await response.json() as Record<string, any>;
    expect(result.success).toBe(true);
    expect(result.provider).toBe("emalls-public");
    expect(result.new_price).toMatchObject({
      min_toman: 89_000_000,
      median_toman: 89_000_000,
      max_toman: 89_000_000,
      shop_count: 1
    });
    expect(result.new_price.sources[0].url).toContain("click.emalls.ir/click");
    expect(fetcher).toHaveBeenCalledTimes(3);
  });

  it("accepts a verified Galaxy A15 4G Digikala listing when details omit the internal SM-A155F code", async () => {
    const modelCodeBody = { ...body, model: "SM-A155F" };
    const fetcher = vi.fn()
      .mockResolvedValueOnce(torobJson({ results: [] }))
      .mockResolvedValueOnce(torobJson({ results: [] }))
      .mockResolvedValueOnce(torobJson({ results: [] }))
      .mockResolvedValueOnce(torobJson({ results: [] }))
      .mockResolvedValueOnce(torobJson({ results: [] }))
      .mockResolvedValueOnce(torobJson({ data: { widgets: [
        { type: "vertical_product_listing", data: { widgets: [
          { type: "product", data: {
            id: 155001,
            title_fa: "گوشی سامسونگ Galaxy A15 4G رم 6 گیگابایت حافظه 128 گیگابایت",
            title_en: "Samsung Galaxy A15 4G 128/6 GB",
            status: "marketable",
            default_variant: { price: { selling_price: 890_000_000 } }
          } }
        ] } }
      ] } }));
    vi.stubGlobal("fetch", fetcher);

    const response = await worker.fetch(new Request("https://worker.test/v1/device-value/market", {
      method: "POST",
      headers: { "content-type": "application/json", "cf-connecting-ip": "198.51.100.17" },
      body: JSON.stringify(modelCodeBody)
    }), {} as never);
    const result = await response.json() as Record<string, any>;

    expect(result.success).toBe(true);
    expect(result.provider).toBe("digikala-public");
    expect(result.matched_product).toContain("Galaxy A15 4G");
    expect(result.new_price.min_toman).toBe(89_000_000);
  });
});

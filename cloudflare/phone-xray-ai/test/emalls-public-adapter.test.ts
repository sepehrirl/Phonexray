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

function productPage(body: string) {
  return new Response(body, {
    status: 200,
    headers: { "content-type": "text/html; charset=utf-8" }
  });
}

describe("EmallsPublicAdapter", () => {
  it("chooses the lowest Toman price among exact new variants", async () => {
    const fetcher = vi.fn().mockResolvedValue(json({
      lstsearchresualt: [
        {
          id: 12345,
          title: "گوشی موبایل سامسونگ Galaxy A15 4G رم 6 گیگابایت حافظه 128 گیگابایت",
          price: "۸۹,۰۰۰,۰۰۰",
          offcount: 12
        },
        {
          id: 12346,
          title: "Samsung Galaxy A15 4G 128/6 GB",
          price: "۸۰,۶۰۰,۰۰۰",
          offcount: 1
        }
      ]
    }));
    const result = await new EmallsPublicAdapter(fetcher as typeof fetch).search(query);

    expect(result.matchedProductTitle).toContain("Galaxy A15 4G");
    expect(result.offers).toHaveLength(1);
    expect(result.offers[0]).toMatchObject({
      priceToman: 80_600_000,
      url: "https://emalls.ir/%D9%85%D8%B4%D8%AE%D8%B5%D8%A7%D8%AA~id~12346"
    });
    expect(fetcher).toHaveBeenCalledTimes(1);
    const [url, init] = fetcher.mock.calls[0];
    expect(String(url)).toBe("https://emalls.ir/swservice/site_search");
    expect(init?.method).toBe("POST");
    expect(new Headers(init?.headers).get("x-requested-with")).toBe("XMLHttpRequest");
    expect(new Headers(init?.headers).has("cookie")).toBe(false);
  });

  it("rejects wrong RAM or storage", async () => {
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

  it("verifies the A15 4G product details when the search title omits the network generation", async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce(json({
        lstsearchresualt: [{
          id: 19616381,
          title: "گوشی موبایل سامسونگ Samsung Galaxy A15 با ظرفیت 6/128 گیگابایت",
          price: "۸۰,۶۰۰,۰۰۰",
          offcount: 1
        }]
      }))
      .mockResolvedValueOnce(productPage("<html>Samsung Galaxy A15 4G. Chipset: MediaTek Helio G99. RAM 6GB. Storage 128GB.</html>"));
    const modelCodeQuery = { ...query, model: "SM-A155F" };
    const result = await new EmallsPublicAdapter(fetcher as typeof fetch).search(modelCodeQuery);

    expect(result.matchedProductTitle).toContain("Galaxy A15");
    expect(result.offers).toHaveLength(1);
    expect(result.offers[0].priceToman).toBe(80_600_000);
    expect(fetcher).toHaveBeenCalledTimes(2);
    const [searchUrl, searchInit] = fetcher.mock.calls[0];
    const searchForm = new URLSearchParams(String(searchInit?.body));
    expect(searchForm.get("currenturl")).toContain("Galaxy%20A15%204G");
    expect(String(searchUrl)).toBe("https://emalls.ir/swservice/site_search");
    expect(String(fetcher.mock.calls[1][0])).toContain("/مشخصات~id~19616381");
    expect(fetcher.mock.calls[1][1]?.redirect).toBe("follow");
  });

  it("rejects an A15 5G detail page for the SM-A155F 4G model code", async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce(json({
        lstsearchresualt: [{
          id: 12345,
          title: "Samsung Galaxy A15 128/6 GB",
          price: "۸۹,۰۰۰,۰۰۰",
          offcount: 12
        }]
      }))
      .mockResolvedValueOnce(productPage("<html>Samsung Galaxy A15 5G. MediaTek Dimensity 6100+.</html>"));
    const result = await new EmallsPublicAdapter(fetcher as typeof fetch).search({
      ...query,
      model: "SM-A155F"
    });
    expect(result.matchedProductTitle).toBeNull();
    expect(result.offers).toEqual([]);
    expect(fetcher).toHaveBeenCalledTimes(2);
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

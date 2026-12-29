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

function reverse(value: string) {
  return Array.from(value).reverse().join("");
}

function sellerRow(options: {
  priceRial: number;
  name?: string;
  age?: string;
  isUsed?: boolean;
  inStock?: boolean;
  url?: string;
}) {
  const name = options.name ?? "فروشگاه آزمایشی";
  const url = options.url ?? "https://click.emalls.ir/click?itemid=19616381&exid=12345";
  return `<div class="shop-row" isused="${options.isUsed ? "true" : "false"}" refur="false" inorg="false" endlist="0" data-mojod="${options.inStock === false ? "0" : "1"}" data-price="${options.priceRial}" data-sname="${name}" data-city="تهران-تهران">
    <a href="/Shop/123/"><span>${name}</span></a>
    <span class="lbl-update">بروزشده در <span>${options.age ?? "۱ ساعت پیش"}</span></span>
    <span class="btn shop-button green" data-url="${url}">مشاهده فروشنده</span>
  </div>`;
}

function productPage(rows: string[], title = "گوشی موبایل سامسونگ Galaxy A15 4G ظرفیت 128 گیگابایت رم 6 گیگابایت", extra = "MediaTek Helio G99") {
  return new Response(
    `<html><head><link rel="canonical" href="https://emalls.ir/مشخصات~id~19616381" /></head><body>
      <h1>${title}</h1><div class="specs">${extra}</div>${rows.join("\n")}
    </body></html>`,
    { status: 200, headers: { "content-type": "text/html; charset=utf-8" } }
  );
}

describe("EmallsPublicAdapter", () => {
  it("returns exact-variant seller prices and direct seller click-through links", async () => {
    const buyUrl = "https://click.emalls.ir/click?itemid=19616381&exid=98765";
    const fetcher = vi.fn()
      .mockResolvedValueOnce(json({
        lstsearchresualt: [
          { id: 12345, title: "Samsung Galaxy A15 4G 6GB RAM 128GB", price: "۸۹,۰۰۰,۰۰۰", offcount: 12 },
          { id: 12346, title: "Samsung Galaxy A15 4G 128/6 GB", price: "۸۰,۶۰۰,۰۰۰", offcount: 1 }
        ]
      }))
      .mockResolvedValueOnce(productPage([
        sellerRow({ priceRial: 810_000_000, name: "فروشگاه صفحه محصول" })
      ]))
      .mockResolvedValueOnce(json([
        {
          Shoptitle: "فروشگاه ارزان‌تر",
          Shopid: 456,
          Price: 80_600_000,
          Buyurl: reverse(buyUrl),
          ismojood: true,
          Islock: false,
          endlist: 0,
          isused: false,
          refur: false,
          lastupdate: "۱ ساعت پیش",
          Itemtitle: "Samsung Galaxy A15 4G 6/128"
        },
        {
          Shoptitle: "فروشگاه ناموجود",
          Price: 1,
          Buyurl: reverse(buyUrl),
          ismojood: false,
          Islock: true,
          endlist: 1,
          isused: false,
          refur: false,
          lastupdate: "۱ ساعت پیش"
        }
      ]));
    const result = await new EmallsPublicAdapter(fetcher as typeof fetch).search(query);

    expect(result.matchedProductTitle).toContain("Galaxy A15 4G");
    expect(result.offers).toHaveLength(2);
    expect(result.offers.map(offer => offer.priceToman)).toEqual([80_600_000, 81_000_000]);
    expect(result.offers[0]).toMatchObject({
      shop: "فروشگاه ارزان‌تر",
      url: buyUrl,
      title: "Samsung Galaxy A15 4G 6/128"
    });
    expect(Date.parse(result.offers[0].observedAt)).toBeLessThan(Date.parse(result.fetchedAt));
    expect(result.offers[1].url).toContain("click.emalls.ir/click");
    expect(result.productUrl).toContain("emalls.ir/");
    expect(result.shopCount).toBe(2);
    expect(fetcher).toHaveBeenCalledTimes(3);
    const [searchUrl, searchInit] = fetcher.mock.calls[0];
    expect(String(searchUrl)).toBe("https://emalls.ir/swservice/site_search");
    expect(searchInit?.method).toBe("POST");
    expect(new Headers(searchInit?.headers).get("x-requested-with")).toBe("XMLHttpRequest");
    const [offersUrl, offersInit] = fetcher.mock.calls[2];
    expect(String(offersUrl)).toBe("https://emalls.ir/swservice/webshopproduct/WebShopProduct");
    expect(new URLSearchParams(String(offersInit?.body)).get("id")).toBe("12346");
    expect(new URLSearchParams(String(offersInit?.body)).get("startfrom")).toBe("0");
  });

  it("rejects wrong RAM or storage before opening product pages", async () => {
    const fetcher = vi.fn().mockResolvedValue(json({
      lstsearchresualt: [
        { id: 1, title: "Samsung Galaxy A15 4G 6GB RAM 256GB", price: "80,000,000", offcount: 4 },
        { id: 2, title: "Samsung Galaxy A15 4G 8GB RAM 128GB", price: "82,000,000", offcount: 5 }
      ]
    }));
    const result = await new EmallsPublicAdapter(fetcher as typeof fetch).search(query);
    expect(result.matchedProductTitle).toBeNull();
    expect(result.offers).toEqual([]);
    expect(fetcher).toHaveBeenCalledTimes(1);
  });

  it("verifies the SM-A155F 4G chipset on the product page and returns its seller", async () => {
    const buyUrl = "https://click.emalls.ir/click?itemid=19616381&exid=45678";
    const fetcher = vi.fn()
      .mockResolvedValueOnce(json({
        lstsearchresualt: [{
          id: 19616381,
          title: "گوشی موبایل سامسونگ Samsung Galaxy A15 با ظرفیت 6/128 گیگابایت",
          price: "۸۰,۶۰۰,۰۰۰",
          offcount: 1
        }]
      }))
      .mockResolvedValueOnce(productPage([
        sellerRow({ priceRial: 806_000_000, name: "فروشندهٔ A15", url: buyUrl })
          .replace('class="btn shop-button green" data-url="' + buyUrl + '"',
            'class="location-tag esrever" data-esrever="' + reverse(buyUrl) + '"')
      ], "Samsung Galaxy A15 4G 128/6 GB", "MediaTek Helio G99"))
      .mockResolvedValueOnce(json([]));
    const result = await new EmallsPublicAdapter(fetcher as typeof fetch).search({
      ...query,
      model: "SM-A155F"
    });

    expect(result.matchedProductTitle).toContain("Galaxy A15 4G");
    expect(result.offers).toHaveLength(1);
    expect(result.offers[0]).toMatchObject({ priceToman: 80_600_000, shop: "فروشندهٔ A15" });
    expect(result.offers[0].url).toBe(buyUrl);
    expect(fetcher).toHaveBeenCalledTimes(3);
    const searchForm = new URLSearchParams(String(fetcher.mock.calls[0][1]?.body));
    expect(searchForm.get("currenturl")).toContain("Galaxy%20A15%204G");
  });

  it("rejects an A15 5G product page for the SM-A155F 4G model code", async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce(json({
        lstsearchresualt: [{
          id: 12345,
          title: "Samsung Galaxy A15 128/6 GB",
          price: "۸۹,۰۰۰,۰۰۰",
          offcount: 12
        }]
      }))
      .mockResolvedValueOnce(productPage(
        [sellerRow({ priceRial: 890_000_000 })],
        "Samsung Galaxy A15 5G 128/6 GB",
        "MediaTek Dimensity 6100+"
      ));
    const result = await new EmallsPublicAdapter(fetcher as typeof fetch).search({
      ...query,
      model: "SM-A155F"
    });
    expect(result.matchedProductTitle).toBeNull();
    expect(result.offers).toEqual([]);
    expect(fetcher).toHaveBeenCalledTimes(2);
  });

  it("rejects used, unavailable, stale, and invalid seller offers", async () => {
    const validUrl = "https://click.emalls.ir/click?itemid=19616381&exid=valid";
    const fetcher = vi.fn()
      .mockResolvedValueOnce(json({
        lstsearchresualt: [{
          id: 12345,
          title: "Samsung Galaxy A15 4G 6GB RAM 128GB",
          price: "۸۹,۰۰۰,۰۰۰",
          offcount: 4
        }]
      }))
      .mockResolvedValueOnce(productPage([
        sellerRow({ priceRial: 750_000_000, isUsed: true }),
        sellerRow({ priceRial: 760_000_000, inStock: false }),
        sellerRow({ priceRial: 770_000_000, age: "۴ روز پیش" })
      ]))
      .mockResolvedValueOnce(json([
        {
          Shoptitle: "فروشندهٔ کارکرده",
          Price: 60_000_000,
          Buyurl: reverse(validUrl),
          ismojood: true,
          Islock: false,
          endlist: 0,
          isused: true,
          refur: false,
          lastupdate: "۱ ساعت پیش"
        },
        {
          Shoptitle: "فروشندهٔ قفل‌شده",
          Price: 61_000_000,
          Buyurl: reverse(validUrl),
          ismojood: true,
          Islock: true,
          endlist: 0,
          isused: false,
          refur: false,
          lastupdate: "۱ ساعت پیش"
        },
        {
          Shoptitle: "فروشندهٔ قدیمی",
          Price: 62_000_000,
          Buyurl: reverse(validUrl),
          ismojood: true,
          Islock: false,
          endlist: 0,
          isused: false,
          refur: false,
          lastupdate: "۴ روز پیش"
        },
        {
          Shoptitle: "لینک نامعتبر",
          Price: 63_000_000,
          Buyurl: reverse("https://example.com/click"),
          ismojood: true,
          Islock: false,
          endlist: 0,
          isused: false,
          refur: false,
          lastupdate: "۱ ساعت پیش"
        }
      ]));
    const result = await new EmallsPublicAdapter(fetcher as typeof fetch).search(query);
    expect(result.matchedProductTitle).toBeNull();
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

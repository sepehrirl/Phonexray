import { afterEach, describe, expect, it, vi } from "vitest";
import worker, { type Env } from "../src/index";

function makeRequest(body: unknown, ip = "198.51.100.228"): Request {
  return new Request("https://worker.test/v1/device-value/analyze", {
    method: "POST",
    headers: { "content-type": "application/json", "cf-connecting-ip": ip },
    body: JSON.stringify(body)
  });
}

const payload = {
  modelKey: "samsung-sm-a155f",
  modelLabel: "Samsung SM-A155F",
  deviceFacts: "PHONE XRAY CURRENT DEVICE SNAPSHOT\nDevice: Samsung Galaxy A15\nRAM: 6 GB\nAndroid version: 14"
};

const modelJson = JSON.stringify({
  summary: "گوشی بر اساس اطلاعات ثبت‌شده بررسی شد.",
  hardware: [{ title: "حافظهٔ RAM", assessment: "۶ گیگابایت طبق دادهٔ دستگاه گزارش شده است.", evidenceKeys: ["RAM"] }],
  softwareSupport: { status: "not_verified", note: "وضعیت پشتیبانی سازنده با منبع فعلی تأیید نشده است." },
  limitations: ["زمان پایان پشتیبانی سازنده در داده‌ها موجود نیست."],
  fabricatedPrice: 1
});

afterEach(() => vi.unstubAllGlobals());

describe("Iran device analysis endpoint", () => {

  it("reports device-value service readiness without exposing model configuration", async () => {
    const response = await worker.fetch(new Request("https://worker.test/v1/device-value/status", {
      method: "GET",
      headers: { "cf-connecting-ip": "198.51.100.240" }
    }), {
      AI: { run: vi.fn() },
      MODEL_NAME: "private-model-name"
    } as unknown as Env);

    expect(response.status).toBe(200);
    const body = await response.json() as Record<string, unknown>;
    expect(body).toMatchObject({
      status: "ok",
      market: "IR",
      currency: "TOMAN",
      aiAvailable: true,
      marketDataAvailable: true,
      marketStatus: "live_provider_integration",
      marketProvider: "torob-public+digikala-public+emalls-public",
      marketProviders: ["torob-public", "digikala-public", "emalls-public"]
    });
    expect(body).not.toHaveProperty("model");
    expect(body).not.toHaveProperty("MODEL_NAME");
  });

  it("uses a fresh Torob exact-variant lookup in the Iranian value-for-money report after consent", async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce(new Response(JSON.stringify({ results: [
        { random_key: "product-exact-123", name1: "Samsung Galaxy A15 4G", name2: "6GB RAM 128GB" }
      ] }), { status: 200, headers: { "content-type": "application/json" } }))
      .mockResolvedValueOnce(new Response(JSON.stringify({ results: [
        { shop_name: "فروشگاه اول", price: 8_600_000, page_url: "https://torob.com/p/product-exact-123/", availability: true },
        { shop_name: "فروشگاه دوم", price: 8_900_000, page_url: "https://torob.com/p/product-exact-123/", availability: true }
      ] }), { status: 200, headers: { "content-type": "application/json" } }));
    vi.stubGlobal("fetch", fetcher);

    const response = await worker.fetch(makeRequest({
      ...payload,
      marketLookup: { brand: "Samsung", model: "Galaxy A15 4G", storageGb: 128, ramGb: 6 }
    }, "198.51.100.241"), {
      AI: { run: vi.fn(async () => ({ response: modelJson })) },
      MODEL_NAME: "test-model"
    } as unknown as Env);

    expect(response.status).toBe(200);
    const body = await response.json() as { report: { valueForMoney: { status: string; score: number | null; note: string }; marketData: { medianToman: number; offerCount: number } | null } };
    expect(body.report.valueForMoney.status).toBe("market_data_available");
    expect(body.report.valueForMoney.score).toBeNull();
    expect(body.report.valueForMoney.note).toContain("8,750,000");
    expect(body.report.valueForMoney.note).toContain("Toman");
    expect(body.report.valueForMoney.note).not.toContain("تومان");
    expect(body.report.marketData).toMatchObject({ medianToman: 8_750_000, offerCount: 2 });
    expect(fetcher).toHaveBeenCalledTimes(2);
  });

  it("returns an evidence-grounded structured report and never trusts model-generated prices or competitor data", async () => {
    const run = vi.fn(async () => ({ response: modelJson }));
    const response = await worker.fetch(makeRequest(payload), {
      AI: { run },
      MODEL_NAME: "test-model"
    } as unknown as Env);

    expect(response.status).toBe(200);
    const body = await response.json() as { report: Record<string, unknown> };
    expect(body.report).toMatchObject({
      modelKey: "samsung-sm-a155f",
      modelLabel: "Samsung SM-A155F",
      valueForMoney: { status: "insufficient_market_data", score: null },
      competitors: { status: "unavailable", items: [] }
    });
    expect(body.report).not.toHaveProperty("fabricatedPrice");
    expect((body.report.hardware as Array<{ evidence: string[] }>)[0].evidence).toContain("RAM: 6 GB");
    expect(run).toHaveBeenCalledOnce();
  });



  it("never trusts client-supplied price summaries as verified Iranian market data", async () => {
    const response = await worker.fetch(makeRequest({
      ...payload,
      newMarket: {
        lowToman: 1,
        medianToman: 2,
        highToman: 3,
        offerCount: 100,
        providerCount: 20,
        observedAtEpochMs: Date.now()
      }
    }), {
      AI: { run: vi.fn(async () => ({ response: modelJson })) },
      MODEL_NAME: "test-model"
    } as unknown as Env);
    const body = await response.json() as { report: { valueForMoney: { status: string; score: number | null } } };
    expect(body.report.valueForMoney).toEqual(expect.objectContaining({
      status: "insufficient_market_data",
      score: null
    }));
  });


  it("falls back to exact Android readings when the model omits evidence-backed hardware findings", async () => {
    const noFindings = JSON.stringify({
      summary: "گزارش",
      hardware: [],
      softwareSupport: { status: "not_verified", note: "تأیید نشده" },
      limitations: []
    });
    const response = await worker.fetch(makeRequest(payload), {
      AI: { run: vi.fn(async () => ({ response: noFindings })) },
      MODEL_NAME: "test-model"
    } as unknown as Env);
    const body = await response.json() as { report: { hardware: Array<{ title: string; assessment: string; evidence: string[] }> } };
    expect(body.report.hardware.some(item =>
      item.title === "RAM" && item.assessment.includes("6 GB") && item.evidence.includes("RAM: 6 GB")
    )).toBe(true);
  });

  it("drops hardware claims whose evidence keys are not present in the supplied device snapshot", async () => {
    const unsupportedModelJson = JSON.stringify({
      summary: "گزارش",
      hardware: [
        { title: "RAM", assessment: "۶ گیگابایت", evidenceKeys: ["RAM"] },
        { title: "دوربین", assessment: "دوربین ۱۰۸ مگاپیکسلی", evidenceKeys: ["108MP camera sensor"] }
      ],
      softwareSupport: { status: "verified", note: "پشتیبانی تأیید شده است." },
      limitations: []
    });
    const response = await worker.fetch(makeRequest(payload), {
      AI: { run: vi.fn(async () => ({ response: unsupportedModelJson })) },
      MODEL_NAME: "test-model"
    } as unknown as Env);
    const body = await response.json() as { report: { hardware: Array<{ title: string; evidence: string[] }>; softwareSupport: { status: string } } };
    expect(body.report.hardware.some(item => item.title === "RAM")).toBe(true);
    expect(body.report.hardware.some(item => item.title === "Camera")).toBe(false);
    expect(body.report.hardware.every(item => item.evidence.length > 0)).toBe(true);
    expect(body.report.softwareSupport.status).toBe("not_verified");
  });

  it("does not claim current software support is verified from Android version alone", async () => {
    const response = await worker.fetch(makeRequest(payload), {
      AI: { run: vi.fn(async () => ({ response: modelJson })) },
      MODEL_NAME: "test-model"
    } as unknown as Env);

    const body = await response.json() as { report: { softwareSupport: { currentStatusVerified: boolean } } };
    expect(body.report.softwareSupport.currentStatusVerified).toBe(false);
  });

  it("rejects malformed or oversized device facts before calling AI", async () => {
    const run = vi.fn();
    const env = { AI: { run }, MODEL_NAME: "test-model" } as unknown as Env;
    const malformed = await worker.fetch(makeRequest({ ...payload, modelKey: " " }, "198.51.100.229"), env);
    const oversized = await worker.fetch(makeRequest({ ...payload, deviceFacts: "x".repeat(17_000) }, "198.51.100.230"), env);
    expect(malformed.status).toBe(400);
    expect(oversized.status).toBe(400);
    expect(run).not.toHaveBeenCalled();
  });

  it("validates the structure of user-reported used-device condition", async () => {
    const run = vi.fn();
    const response = await worker.fetch(makeRequest({
      ...payload,
      usedCondition: { battery: "excellent", body: "good", screen: "good", accessories: "complete" }
    }), {
      AI: { run },
      MODEL_NAME: "test-model"
    } as unknown as Env);
    expect(response.status).toBe(400);
    expect(run).not.toHaveBeenCalled();
  });

  it("accepts and preserves detailed owner-reported used-device answers", async () => {
    const response = await worker.fetch(makeRequest({
      ...payload,
      usedCondition: {
        battery: "worn",
        body: "fair",
        screen: "damaged",
        accessories: "partial",
        functionality: "minor_issue",
        repairHistory: "repaired",
        screenUsability: "touch_issue",
        repairComponent: "screen"
      }
    }, "198.51.100.245"), {
      AI: { run: vi.fn(async () => ({ response: modelJson })) },
      MODEL_NAME: "test-model"
    } as unknown as Env);

    expect(response.status).toBe(200);
    const body = await response.json() as { report: { usedDevice: { condition: Record<string, string> } } };
    expect(body.report.usedDevice.condition).toMatchObject({
      battery: "worn",
      body: "fair",
      screen: "damaged",
      accessories: "partial",
      functionality: "minor_issue",
      repairHistory: "repaired",
      screenUsability: "touch_issue",
      repairComponent: "screen"
    });
  });

  it("rejects unsupported functionality and repair-history values", async () => {
    const run = vi.fn();
    const env = { AI: { run }, MODEL_NAME: "test-model" } as unknown as Env;
    const invalidFunctionality = await worker.fetch(makeRequest({
      ...payload,
      usedCondition: {
        battery: "good", body: "good", screen: "good", accessories: "complete",
        functionality: "perfect", repairHistory: "none", screenUsability: "unknown", repairComponent: "unknown"
      }
    }, "198.51.100.246"), env);
    const invalidRepairHistory = await worker.fetch(makeRequest({
      ...payload,
      usedCondition: {
        battery: "good", body: "good", screen: "good", accessories: "complete",
        functionality: "all_work", repairHistory: "secret", screenUsability: "unknown", repairComponent: "unknown"
      }
    }, "198.51.100.247"), env);

    expect(invalidFunctionality.status).toBe(400);
    expect(invalidRepairHistory.status).toBe(400);
    expect(run).not.toHaveBeenCalled();
  });

  it("returns an explicit service error when Workers AI is unavailable", async () => {
    const response = await worker.fetch(makeRequest(payload), {} as Env);
    expect(response.status).toBe(503);
    expect(await response.json()).toMatchObject({ error: { code: "ai_not_configured" } });
  });

  it("uses the configured fallback model if the preferred model fails", async () => {
    const run = vi.fn()
      .mockRejectedValueOnce(new Error("primary unavailable"))
      .mockResolvedValueOnce({ response: modelJson });
    const response = await worker.fetch(makeRequest(payload), {
      AI: { run },
      MODEL_NAME: "primary-model",
      FALLBACK_MODEL_NAME: "fallback-model"
    } as unknown as Env);
    expect(response.status).toBe(200);
    expect(run).toHaveBeenNthCalledWith(2, "fallback-model", expect.any(Object));
  });
});

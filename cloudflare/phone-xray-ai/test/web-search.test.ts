import { describe, expect, it, vi } from "vitest";
import worker, { type Env } from "../src/index";

const modelReport = JSON.stringify({
  summary: "گزارش بر پایه اطلاعات دستگاه",
  hardware: [{ title: "RAM", assessment: "۶ گیگابایت طبق داده دستگاه", evidenceKeys: ["RAM"] }],
  softwareSupport: { status: "not_verified", note: "نیازمند تأیید منبع رسمی" },
  limitations: []
});

function chatRequest(ip: string): Request {
  return new Request("https://worker.test/v1/chat", {
    method: "POST",
    headers: { "content-type": "application/json", "cf-connecting-ip": ip },
    body: JSON.stringify({ messages: [{ role: "user", content: "آخرین وضعیت پشتیبانی گوشی من چیه؟" }] })
  });
}

function analysisRequest(ip: string): Request {
  return new Request("https://worker.test/v1/device-value/analyze", {
    method: "POST",
    headers: { "content-type": "application/json", "cf-connecting-ip": ip },
    body: JSON.stringify({
      modelKey: "samsung-sm-a155f",
      modelLabel: "Samsung Galaxy A15 4G",
      deviceFacts: "PHONE XRAY CURRENT DEVICE SNAPSHOT\nDevice: Samsung Galaxy A15\nRAM: 6 GB",
      language: "fa"
    })
  });
}

const searchResult = {
  items: [
    {
      title: "Samsung security updates",
      url: "https://security.samsungmobile.com/workScope.smsb",
      description: "Official Samsung security update scope."
    },
    {
      title: "Iranian phone market listing",
      url: "https://shop.example.ir/samsung-galaxy-a15",
      description: "قیمت و مشخصات Samsung Galaxy A15 در بازار ایران"
    }
  ],
  metadata: { query: "Samsung Galaxy A15 Iran price support", requestId: "test-request", latencyMs: 120 }
};

describe("Cloudflare Web Search integration", () => {
  it("lets PhoneXray AI decide to search and returns source-attributed answers", async () => {
    const run = vi.fn()
      .mockResolvedValueOnce({
        choices: [{
          message: {
            tool_calls: [{
              type: "function",
              function: {
                name: "web_search",
                arguments: JSON.stringify({ query: "Samsung Galaxy A15 latest support" })
              }
            }]
          }
        }]
      })
      .mockResolvedValueOnce({ response: "طبق منابع پیدا‌شده، وضعیت را با تاریخ منبع بررسی کن." });
    const websearch = vi.fn(async () => new Response(JSON.stringify(searchResult), {
      status: 200,
      headers: { "content-type": "application/json" }
    }));

    const response = await worker.fetch(chatRequest("198.51.100.191"), {
      AI: { run, websearch }
    } as unknown as Env);

    expect(response.status).toBe(200);
    const body = await response.json() as { reply: string };
    expect(websearch).toHaveBeenCalledOnce();
    expect(websearch).toHaveBeenCalledWith(expect.objectContaining({
      gatewayId: "default",
      query: "Samsung Galaxy A15 latest support",
      limit: 5
    }));
    expect(run).toHaveBeenCalledTimes(2);
    expect(body.reply).toContain("https://security.samsungmobile.com/workScope.smsb");
  });

  it("adds Iranian-market web research sources to the Goshim chand report", async () => {
    const run = vi.fn(async () => ({ response: modelReport }));
    const websearch = vi.fn(async () => new Response(JSON.stringify(searchResult), {
      status: 200,
      headers: { "content-type": "application/json" }
    }));

    const response = await worker.fetch(analysisRequest("198.51.100.192"), {
      AI: { run, websearch },
      MODEL_NAME: "test-model"
    } as unknown as Env);

    expect(response.status).toBe(200);
    const body = await response.json() as {
      report: { webSources?: Array<{ title: string; url: string }> };
    };
    expect(websearch).toHaveBeenCalledOnce();
    expect(websearch.mock.calls[0][0]).toMatchObject({
      gatewayId: "default",
      limit: 6
    });
    expect(body.report.webSources).toEqual(expect.arrayContaining([
      expect.objectContaining({ title: "Samsung security updates", url: "https://security.samsungmobile.com/workScope.smsb" }),
      expect.objectContaining({ title: "Iranian phone market listing", url: "https://shop.example.ir/samsung-galaxy-a15" })
    ]));
  });

  it("does not expose unsafe or malformed search result URLs", async () => {
    const run = vi.fn()
      .mockResolvedValueOnce({
        choices: [{
          message: {
            tool_calls: [{
              type: "function",
              function: { name: "web_search", arguments: JSON.stringify({ query: "latest Android phone support" }) }
            }]
          }
        }]
      })
      .mockResolvedValueOnce({ response: "نتیجه." });
    const websearch = vi.fn(async () => new Response(JSON.stringify({
      items: [
        { title: "Safe source", url: "https://example.com/safe", description: "safe" },
        { title: "Unsafe source", url: "javascript:alert(1)", description: "unsafe" },
        { title: "Local source", url: "http://127.0.0.1/admin", description: "local" }
      ]
    }), { status: 200 }));

    const response = await worker.fetch(chatRequest("198.51.100.193"), {
      AI: { run, websearch }
    } as unknown as Env);
    expect(response.status).toBe(200);
    const body = await response.json() as { reply: string };
    expect(body.reply).toContain("https://example.com/safe");
    expect(body.reply).not.toContain("javascript:");
    expect(body.reply).not.toContain("127.0.0.1");
  });
});

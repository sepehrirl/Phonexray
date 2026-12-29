import { describe, expect, it, vi } from "vitest";
import worker, { type Env } from "../src/index";
import { normalizeWebSearchItems } from "../src/web-search";

const modelReport = JSON.stringify({
  summary: "گزارش بر پایه اطلاعات دستگاه",
  hardware: [{ title: "RAM", assessment: "۶ گیگابایت طبق داده دستگاه", evidenceKeys: ["RAM"] }],
  softwareSupport: { status: "not_verified", note: "نیازمند تأیید منبع رسمی" },
  limitations: []
  it("rejects all numeric IPv4 hosts, including private and link-local addresses", () => {
    const items = normalizeWebSearchItems({
      items: [
        { title: "Loopback", url: "https://127.0.0.1/admin" },
        { title: "Private A", url: "https://10.1.2.3/" },
        { title: "Private B", url: "https://192.168.1.1/" },
        { title: "Private C", url: "https://172.16.0.1/" },
        { title: "Link local", url: "https://169.254.1.2/" },
        { title: "Public domain", url: "https://example.com/article" }
      ]
    });
    expect(items.map(item => item.url)).toEqual(["https://example.com/article"]);
  });

  it("rejects IPv6 literals and malformed URLs", () => {
    const items = normalizeWebSearchItems({
      items: [
        { title: "IPv6 loopback", url: "https://[::1]/" },
        { title: "IPv6 local", url: "https://[fe80::1]/" },
        { title: "Bad URL", url: "not-a-url" },
        { title: "Valid", url: "https://example.org/" }
      ]
    });
    expect(items.map(item => item.url)).toEqual(["https://example.org/"]);
  });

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
        tool_calls: [{ id: "call-search-1", type: "function", function: { name: "web_search", arguments: JSON.stringify({ query: "Samsung Galaxy A15 latest support" }) } }]
      })
      .mockResolvedValueOnce({ response: "طبق منابع پیدا‌شده، وضعیت را با تاریخ منبع بررسی کن." });
    const websearch = vi.fn(async (_input: { gatewayId: string; query: string; provider: string; limit: number; byokAlias?: string }) => new Response(JSON.stringify(searchResult), {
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
    const followUpMessages = run.mock.calls[1][1].messages;
    expect(followUpMessages).toEqual(expect.arrayContaining([
      expect.objectContaining({
        role: "assistant",
        tool_calls: [expect.objectContaining({ id: "call-search-1" })]
      }),
      expect.objectContaining({
        role: "tool",
        tool_call_id: "call-search-1",
        name: "web_search"
      })
    ]));
    expect(body.reply).toContain("https://security.samsungmobile.com/workScope.smsb");
  });

  it("adds Iranian-market web research sources to the Goshim chand report", async () => {
    const run = vi.fn(async () => ({ response: modelReport }));
    const websearch = vi.fn(async (_input: { gatewayId: string; query: string; provider: string; limit: number; byokAlias?: string }) => new Response(JSON.stringify(searchResult), {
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
    expect(websearch.mock.calls[0][0].query).toContain("samsung-sm-a155f");
    expect(body.report.webSources).toEqual(expect.arrayContaining([
      expect.objectContaining({ title: "Samsung security updates", url: "https://security.samsungmobile.com/workScope.smsb" }),
      expect.objectContaining({ title: "Iranian phone market listing", url: "https://shop.example.ir/samsung-galaxy-a15" })
    ]));
  });

  it("falls back to the secondary model if the post-search completion fails", async () => {
    const run = vi.fn()
      .mockResolvedValueOnce({
        tool_calls: [{ id: "call-search-2", type: "function", function: { name: "web_search", arguments: JSON.stringify({ query: "Android security update" }) } }]
      })
      .mockRejectedValueOnce(new Error("primary completion failed"))
      .mockResolvedValueOnce({ response: "پاسخ مدل جایگزین." });
    const websearch = vi.fn(async (_input: { gatewayId: string; query: string; provider: string; limit: number; byokAlias?: string }) => new Response(JSON.stringify(searchResult), {
      status: 200,
      headers: { "content-type": "application/json" }
    }));

    const response = await worker.fetch(chatRequest("198.51.100.194"), {
      AI: { run, websearch },
      MODEL_NAME: "primary-model",
      FALLBACK_MODEL_NAME: "fallback-model"
    } as unknown as Env);

    expect(response.status).toBe(200);
    const body = await response.json() as { reply: string; model: string };
    expect(body.reply).toContain("پاسخ مدل جایگزین");
    expect(body.reply).toContain("https://security.samsungmobile.com/workScope.smsb");
    expect(body.model).toBe("fallback-model");
    expect(run).toHaveBeenCalledTimes(3);
  });

  it("does not expose unsafe or malformed search result URLs", async () => {
    const run = vi.fn()
      .mockResolvedValueOnce({
        tool_calls: [{ name: "web_search", arguments: { query: "latest Android phone support" } }]
      })
      .mockResolvedValueOnce({ response: "نتیجه." });
    const websearch = vi.fn(async () => new Response(JSON.stringify({
      items: [
        { title: "Safe source", url: "https://example.com/safe", description: "safe" },
        { title: "Unsafe source", url: "javascript:alert(1)", description: "unsafe" },
        { title: "Local source", url: "https://127.0.0.1/admin", description: "local" }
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

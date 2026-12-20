import { describe, expect, it, vi } from "vitest";
import worker, { type Env } from "../src/index";

let requestSequence = 0;

function makeRequest(path: string, init?: RequestInit): Request {
  const headers = new Headers(init?.headers);
  if (!headers.has("cf-connecting-ip")) {
    requestSequence += 1;
    headers.set("cf-connecting-ip", `198.51.100.${requestSequence}`);
  }
  return new Request("https://example.test" + path, { ...init, headers });
}

function environment() {
  const run = vi.fn(async () => ({ response: "سلام! چطور می‌تونم کمک کنم؟" }));
  return { env: { AI: { run }, MODEL_NAME: "test-model" } as unknown as Env, run };
}

describe("PhoneXray AI Worker", () => {
  it("reports health without calling the model", async () => {
    const { env, run } = environment();
    const response = await worker.fetch(makeRequest("/health"), env);
    expect(response.status).toBe(200);
    expect(await response.json()).toMatchObject({ status: "ok", service: "phone-xray-ai" });
    expect(run).not.toHaveBeenCalled();
  });

  it("rejects unknown paths and unsupported methods", async () => {
    const { env } = environment();
    expect((await worker.fetch(makeRequest("/unknown"), env)).status).toBe(404);
    expect((await worker.fetch(makeRequest("/v1/chat", { method: "GET" }), env)).status).toBe(405);
  });

  it("rejects malformed JSON and invalid message roles", async () => {
    const { env, run } = environment();
    const malformed = await worker.fetch(makeRequest("/v1/chat", { method: "POST", body: "{" }), env);
    const invalid = await worker.fetch(makeRequest("/v1/chat", {
      method: "POST", headers: { "content-type": "application/json" },
      body: JSON.stringify({ messages: [{ role: "system", content: "no" }] })
    }), env);
    expect(malformed.status).toBe(400);
    expect(invalid.status).toBe(400);
    expect(run).not.toHaveBeenCalled();
  });

  it("rejects oversized payloads", async () => {
    const { env } = environment();
    const response = await worker.fetch(makeRequest("/v1/chat", {
      method: "POST", body: JSON.stringify({ messages: [{ role: "user", content: "x".repeat(70_000) }] })
    }), env);
    expect(response.status).toBe(413);
  });

  it("accepts chat-completion shaped model responses", async () => {
    const run = vi.fn(async () => ({
      choices: [{ message: { content: "پاسخ مدل" } }]
    }));
    const env = { AI: { run }, MODEL_NAME: "test-model" } as unknown as Env;
    const response = await worker.fetch(makeRequest("/v1/chat", {
      method: "POST",
      body: JSON.stringify({ messages: [{ role: "user", content: "سلام" }] })
    }), env);
    expect(response.status).toBe(200);
    expect(await response.json()).toMatchObject({ reply: "پاسخ مدل" });
  });

  it("rate limits repeated requests from the same client", async () => {
    const { env } = environment();
    let last: Response | undefined;
    for (let index = 0; index < 21; index += 1) {
      last = await worker.fetch(makeRequest("/v1/chat", {
        method: "POST",
        headers: { "content-type": "application/json", "cf-connecting-ip": "203.0.113.8" },
        body: JSON.stringify({ messages: [{ role: "user", content: "سلام" }] })
      }), env);
    }
    expect(last?.status).toBe(429);
  });

  it("rejects out-of-scope requests before invoking Workers AI", async () => {
    const { env, run } = environment();
    const response = await worker.fetch(makeRequest("/v1/chat", {
      method: "POST",
      body: JSON.stringify({ messages: [{ role: "user", content: "قیمت دلار امروز چنده؟" }] })
    }), env);
    expect(response.status).toBe(422);
    expect(await response.json()).toMatchObject({ error: { code: "out_of_scope" } });
    expect(run).not.toHaveBeenCalled();
  });

  it("does not allow unrelated prompts just because they start with a greeting", async () => {
    const { env, run } = environment();
    const response = await worker.fetch(makeRequest("/v1/chat", {
      method: "POST",
      body: JSON.stringify({ messages: [{ role: "user", content: "سلام، قیمت دلار امروز چنده؟" }] })
    }), env);
    expect(response.status).toBe(422);
    expect(run).not.toHaveBeenCalled();
  });

  it("allows a contextual follow-up while still rejecting unrelated prompts", async () => {
    const { env, run } = environment();
    const response = await worker.fetch(makeRequest("/v1/chat", {
      method: "POST",
      body: JSON.stringify({
        messages: [
          { role: "user", content: "چرا باتری گوشی زود خالی می‌شود؟" },
          { role: "assistant", content: "ممکن است چند برنامه در پس‌زمینه فعال باشند." },
          { role: "user", content: "چطور بررسی کنم؟" }
        ]
      })
    }), env);
    expect(response.status).toBe(200);
    expect(run).toHaveBeenCalledOnce();
  });

  it("provides explicit Persian-language and readable formatting guidance to the model", async () => {
    const { env, run } = environment();
    await worker.fetch(makeRequest("/v1/chat", {
      method: "POST",
      body: JSON.stringify({ messages: [{ role: "user", content: "چرا باتری گوشی داغ می‌کند؟" }] })
    }), env);
    const call = run.mock.calls[0] as unknown as [string, { messages?: Array<{ role: string; content: string }> }];
    const request = call[1];
    const system = request.messages?.find(message => message.role === "system")?.content ?? "";
    expect(system).toContain("Persian written in Persian script");
    expect(system).toContain("Markdown");
    expect(system).toContain("**");
  });

  it("calls Workers AI and returns the model response", async () => {
    const { env, run } = environment();
    const response = await worker.fetch(makeRequest("/v1/chat", {
      method: "POST", headers: { "content-type": "application/json" },
      body: JSON.stringify({ messages: [{ role: "user", content: "سلام" }] })
    }), env);
    expect(response.status).toBe(200);
    expect(await response.json()).toMatchObject({ reply: "سلام! چطور می‌تونم کمک کنم؟", model: "test-model" });
    expect(run).toHaveBeenCalledOnce();
    expect(run).toHaveBeenCalledWith("test-model", expect.objectContaining({
      chat_template_kwargs: { enable_thinking: false }
    }));
  });
});

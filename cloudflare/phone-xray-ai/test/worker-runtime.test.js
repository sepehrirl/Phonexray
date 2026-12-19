import { describe, expect, it, vi } from "vitest";
import worker from "../src/index.js";

function env() {
  const run = vi.fn(async () => ({ response: "پاسخ آزمایشی" }));
  return { AI: { run }, MODEL_NAME: "test-model" };
}

describe("deployed Worker entrypoint", () => {
  it("serves a health response", async () => {
    const response = await worker.fetch(new Request("https://example.test/health"), env());
    expect(response.status).toBe(200);
    expect(await response.json()).toMatchObject({ status: "ok", service: "phone-xray-ai" });
  });

  it("uses the AI binding for a valid Persian chat message", async () => {
    const bindings = env();
    const response = await worker.fetch(new Request("https://example.test/v1/chat", {
      method: "POST",
      headers: { "content-type": "application/json", "cf-connecting-ip": "203.0.113.44" },
      body: JSON.stringify({ messages: [{ role: "user", content: "سلام" }] })
    }), bindings);
    expect(response.status).toBe(200);
    expect(await response.json()).toMatchObject({ reply: "پاسخ آزمایشی", model: "test-model" });
    expect(bindings.AI.run).toHaveBeenCalledOnce();
  });
});

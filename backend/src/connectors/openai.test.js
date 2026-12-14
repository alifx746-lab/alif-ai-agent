import test from "node:test";
import assert from "node:assert/strict";
import { getOpenAIConnectionStatus, verifyOpenAIConnection, generateOpenAIResponse } from "./openai.js";

test("OpenAI connector reports missing configuration without exposing credentials", () => {
  const previous = process.env.OPENAI_API_KEY;
  delete process.env.OPENAI_API_KEY;
  const status = getOpenAIConnectionStatus();
  assert.equal(status.configured, false);
  assert.equal(status.connected, false);
  assert.equal(status.status, "not_configured");
  assert.equal(Object.hasOwn(status, "apiKey"), false);
  if (previous !== undefined) process.env.OPENAI_API_KEY = previous;
});

test("OpenAI verification and Responses API use server-side credentials", async () => {
  const previousKey = process.env.OPENAI_API_KEY;
  const previousModel = process.env.OPENAI_MODEL;
  const previousFetch = globalThis.fetch;
  process.env.OPENAI_API_KEY = "test-only-secret";
  process.env.OPENAI_MODEL = "gpt-4.1-mini";
  let calls = 0;
  globalThis.fetch = async (url, options) => {
    calls += 1;
    assert.match(String(url), /^https:\/\/api\.openai\.com\/v1\//);
    assert.equal(options.headers.Authorization, "Bearer test-only-secret");
    if (String(url).endsWith("/models")) {
      return { ok: true, status: 200, json: async () => ({ data: [] }) };
    }
    return { ok: true, status: 200, json: async () => ({ output_text: "NEXORA test response" }) };
  };

  try {
    const verified = await verifyOpenAIConnection();
    assert.equal(verified.connected, true);
    const generated = await generateOpenAIResponse("test");
    assert.equal(generated.provider, "openai");
    assert.equal(generated.text, "NEXORA test response");
    assert.equal(calls, 2);
  } finally {
    globalThis.fetch = previousFetch;
    if (previousKey === undefined) delete process.env.OPENAI_API_KEY;
    else process.env.OPENAI_API_KEY = previousKey;
    if (previousModel === undefined) delete process.env.OPENAI_MODEL;
    else process.env.OPENAI_MODEL = previousModel;
  }
});

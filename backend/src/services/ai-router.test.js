import test from "node:test";
import assert from "node:assert/strict";
import { routeChat } from "./ai-router.js";

test("router reports missing provider configuration clearly", async () => {
  const keys = ["GEMINI_API_KEY", "OPENAI_API_KEY", "ANTHROPIC_API_KEY"];
  const previous = Object.fromEntries(keys.map(k => [k, process.env[k]]));
  keys.forEach(k => delete process.env[k]);
  await assert.rejects(() => routeChat("hello"), /No AI provider API key configured/);
  keys.forEach(k => previous[k] === undefined ? delete process.env[k] : process.env[k] = previous[k]);
});

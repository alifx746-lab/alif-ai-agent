import test from "node:test";
import assert from "node:assert/strict";
import { routeChat } from "./ai-router.js";

test("router reports missing provider configuration clearly", async () => {
  const keys = ["GEMINI_API_KEY", "GROQ_API_KEY", "OPENROUTER_API_KEY"];
  const previous = Object.fromEntries(keys.map(key => [key, process.env[key]]));
  keys.forEach(key => delete process.env[key]);
  await assert.rejects(() => routeChat("hello"), /No AI provider API key configured/);
  keys.forEach(key => previous[key] === undefined ? delete process.env[key] : process.env[key] = previous[key]);
});

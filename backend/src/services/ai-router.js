const PROVIDERS = {
  gemini: { key: "GEMINI_API_KEY", model: "GEMINI_MODEL", defaultModel: "gemini-2.5-flash" },
  groq: { key: "GROQ_API_KEY", model: "GROQ_MODEL", defaultModel: "llama-3.3-70b-versatile" },
  openrouter: { key: "OPENROUTER_API_KEY", model: "OPENROUTER_MODEL", defaultModel: "meta-llama/llama-3.3-70b-instruct:free" },
};

function extractText(data, provider) {
  if (provider === "gemini") return data.candidates?.[0]?.content?.parts?.map(p => p.text || "").join("").trim() || "";
  return data.choices?.[0]?.message?.content?.trim() || "";
}

async function requestProvider(provider, message, apiKey) {
  const cfg = PROVIDERS[provider];
  const model = process.env[cfg.model] || cfg.defaultModel;
  let url, headers = { "Content-Type": "application/json" }, body;
  if (provider === "gemini") {
    url = "https://generativelanguage.googleapis.com/v1beta/models/" + encodeURIComponent(model) + ":generateContent?key=" + encodeURIComponent(apiKey);
    body = { contents: [{ role: "user", parts: [{ text: message }] }] };
  } else {
    url = provider === "groq" ? "https://api.groq.com/openai/v1/chat/completions" : "https://openrouter.ai/api/v1/chat/completions";
    headers.Authorization = "Bearer " + apiKey;
    if (provider === "openrouter") {
      headers["X-Title"] = "NEXORA AI";
      if (process.env.OPENROUTER_SITE_URL) headers["HTTP-Referer"] = process.env.OPENROUTER_SITE_URL;
    }
    body = { model, messages: [{ role: "user", content: message }], temperature: 0.7 };
  }
  const response = await fetch(url, { method: "POST", headers, body: JSON.stringify(body), signal: AbortSignal.timeout(30000) });
  if (!response.ok) throw new Error(provider + " returned HTTP " + response.status);
  const data = await response.json();
  const text = extractText(data, provider);
  if (!text) throw new Error(provider + " returned an empty response");
  return { provider, model, text };
}

export async function routeChat(message, preferred = "auto") {
  const configured = Object.keys(PROVIDERS).filter(id => process.env[PROVIDERS[id].key]);
  const requested = preferred === "auto" ? [] : [preferred];
  const order = [...new Set([...requested, "gemini", "groq", "openrouter"])].filter(id => Object.hasOwn(PROVIDERS, id));
  const errors = [];
  for (const id of order) {
    const key = process.env[PROVIDERS[id].key];
    if (!key) continue;
    try {
      return { ok: true, ...(await requestProvider(id, message, key)) };
    } catch (error) {
      errors.push(id + ": " + error.message);
    }
  }
  if (!configured.length) throw new Error("No AI provider API key configured. Add Gemini, Groq, or OpenRouter key to backend environment.");
  throw new Error("All configured AI providers failed: " + errors.join("; "));
}

const providers = [
  { id: "gemini", env: "GEMINI_API_KEY", url: (key) => `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${key}` },
  { id: "openai", env: "OPENAI_API_KEY", url: () => "https://api.openai.com/v1/responses" },
  { id: "claude", env: "ANTHROPIC_API_KEY", url: () => "https://api.anthropic.com/v1/messages" }
];

async function askGemini(message, key) {
  const response = await fetch(providers[0].url(key), {
    method: "POST", headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ contents: [{ parts: [{ text: message }] }] })
  });
  if (!response.ok) throw new Error(`Gemini HTTP ${response.status}`);
  const data = await response.json();
  return data.candidates?.[0]?.content?.parts?.map(p => p.text || "").join("") || "No text response";
}

async function askOpenAI(message, key) {
  const response = await fetch(providers[1].url(), {
    method: "POST", headers: { "Content-Type": "application/json", Authorization: `Bearer ${key}` },
    body: JSON.stringify({ model: "gpt-4.1-mini", input: message })
  });
  if (!response.ok) throw new Error(`OpenAI HTTP ${response.status}`);
  const data = await response.json();
  return data.output?.flatMap(x => x.content || []).map(x => x.text || "").join("") || "No text response";
}

async function askClaude(message, key) {
  const response = await fetch(providers[2].url(), {
    method: "POST", headers: { "Content-Type": "application/json", "x-api-key": key, "anthropic-version": "2023-06-01" },
    body: JSON.stringify({ model: "claude-3-5-haiku-latest", max_tokens: 1024, messages: [{ role: "user", content: message }] })
  });
  if (!response.ok) throw new Error(`Claude HTTP ${response.status}`);
  const data = await response.json();
  return data.content?.map(x => x.text || "").join("") || "No text response";
}

export async function routeChat(message, preferred = "auto") {
  const available = providers.filter(p => process.env[p.env]);
  const order = preferred === "auto" ? ["gemini", "openai", "claude"] : [preferred, "gemini", "openai", "claude"];
  const errors = [];
  for (const id of [...new Set(order)]) {
    const provider = available.find(p => p.id === id);
    if (!provider) continue;
    try {
      const text = id === "gemini" ? await askGemini(message, process.env.GEMINI_API_KEY)
        : id === "openai" ? await askOpenAI(message, process.env.OPENAI_API_KEY)
        : await askClaude(message, process.env.ANTHROPIC_API_KEY);
      return { ok: true, provider: id, text };
    } catch (error) { errors.push({ provider: id, error: error.message }); }
  }
  throw new Error(available.length ? JSON.stringify(errors) : "No AI provider API key configured");
}

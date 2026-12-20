import { config } from "../config.js";

export async function generateReply(message, history = []) {
  if (!config.geminiApiKey) {
    const error = new Error("Gemini is not configured on the server.");
    error.status = 503;
    throw error;
  }
  const contents = [
    ...history.slice(-12).filter((item) =>
      item && ["user", "model"].includes(item.role) && typeof item.text === "string"
    ).map((item) => ({ role: item.role, parts: [{ text: item.text.slice(0, 6000) }] })),
    { role: "user", parts: [{ text: message }] }
  ];
  const url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(config.geminiModel)}:generateContent?key=${encodeURIComponent(config.geminiApiKey)}`;
  const response = await fetch(url, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({
      systemInstruction: { parts: [{ text: "You are NEXORA AI Training Agent. Help plan and explain Bengali AI model training. Never claim to have executed Colab actions unless a verified training bridge reports success. Ask owner approval before destructive or costly operations." }] },
      contents,
      generationConfig: { temperature: 0.4, maxOutputTokens: 2048 }
    }),
    signal: AbortSignal.timeout(30000)
  });
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    const error = new Error(data?.error?.message || `Gemini request failed (${response.status})`);
    error.status = response.status >= 500 ? 502 : 400;
    throw error;
  }
  const text = data?.candidates?.[0]?.content?.parts?.map((p) => p.text || "").join("").trim();
  if (!text) throw Object.assign(new Error("Gemini returned an empty response."), { status: 502 });
  return text;
}

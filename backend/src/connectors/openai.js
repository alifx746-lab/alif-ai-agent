const API_BASE = "https://api.openai.com/v1";
let lastVerifiedAt = null;

export function getOpenAIConnectionStatus() {
  const configured = Boolean(process.env.OPENAI_API_KEY);
  return {
    id: "openai",
    name: "ChatGPT",
    provider: "OpenAI",
    configured,
    connected: configured && Boolean(lastVerifiedAt),
    status: !configured ? "not_configured" : lastVerifiedAt ? "connected" : "configured",
    model: process.env.OPENAI_MODEL || "gpt-4.1-mini",
    lastVerifiedAt
  };
}

export async function verifyOpenAIConnection() {
  const apiKey = process.env.OPENAI_API_KEY;
  if (!apiKey) {
    const error = new Error("OpenAI API key is not configured on the backend.");
    error.code = "OPENAI_NOT_CONFIGURED";
    throw error;
  }

  const response = await fetch(API_BASE + "/models", {
    method: "GET",
    headers: { Authorization: "Bearer " + apiKey },
    signal: AbortSignal.timeout(15000)
  });

  if (!response.ok) {
    const error = new Error("OpenAI verification failed with HTTP " + response.status + ".");
    error.code = "OPENAI_AUTH_FAILED";
    throw error;
  }

  lastVerifiedAt = new Date().toISOString();
  return getOpenAIConnectionStatus();
}

export async function generateOpenAIResponse(message) {
  const apiKey = process.env.OPENAI_API_KEY;
  if (!apiKey) {
    const error = new Error("OpenAI API key is not configured on the backend.");
    error.code = "OPENAI_NOT_CONFIGURED";
    throw error;
  }

  const model = process.env.OPENAI_MODEL || "gpt-4.1-mini";
  const response = await fetch(API_BASE + "/responses", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: "Bearer " + apiKey
    },
    body: JSON.stringify({
      model,
      input: message,
      max_output_tokens: 700,
      store: false
    }),
    signal: AbortSignal.timeout(30000)
  });

  if (!response.ok) {
    throw new Error("OpenAI generation failed with HTTP " + response.status + ".");
  }

  const data = await response.json();
  const text = typeof data.output_text === "string"
    ? data.output_text.trim()
    : (data.output || [])
        .flatMap((item) => item.content || [])
        .filter((part) => part.type === "output_text")
        .map((part) => part.text || "")
        .join("")
        .trim();

  if (!text) throw new Error("OpenAI returned an empty response.");
  return { provider: "openai", model, text };
}

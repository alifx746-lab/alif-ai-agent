const MODEL = "gemini-3.5-flash-lite";
const ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/interactions";
const SYSTEM_INSTRUCTION = "You are NEXORA AI, a helpful assistant. Be accurate. Explain in Bangla when the user writes Bangla. Do not claim to have operated external services unless a connected backend confirms it.";

async function createInteraction(key, input) {
  const response = await fetch(ENDPOINT, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "x-goog-api-key": key.trim()
    },
    body: JSON.stringify({
      model: MODEL,
      input,
      system_instruction: SYSTEM_INSTRUCTION,
      generation_config: { temperature: 0.4, max_output_tokens: 1200 },
      store: false
    })
  });

  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    const message = data?.error?.message || data?.message || `Gemini API error HTTP ${response.status}`;
    throw new Error(message);
  }

  const output = data?.output_text
    || data?.steps?.filter(step => step?.type === "text").map(step => step?.text || "").join("")
    || "";
  if (!output.trim()) {
    throw new Error("Gemini API responded, but no text was returned.");
  }
  return output.trim();
}

export async function testGeminiKey(key) {
  if (!key?.trim()) throw new Error("আগে Gemini API Key দিন।");
  return createInteraction(key, "Reply with exactly: NEXORA Gemini connection successful.");
}

export async function askGemini(key, prompt) {
  if (!key?.trim()) throw new Error("Gemini API Key পাওয়া যায়নি। Settings থেকে API Key যোগ করুন।");
  if (!prompt?.trim()) throw new Error("আপনার মেসেজ লিখুন।");
  return createInteraction(key, prompt.trim());
}
const MODEL = "gemini-3.5-flash-lite";
const ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/interactions";
const SYSTEM_INSTRUCTION = "You are NEXORA AI, a helpful assistant. Be accurate. Explain in Bangla when the user writes Bangla. Do not claim to have operated external services unless a connected backend confirms it.";

/**
 * REST Interactions API returns generated text inside
 * steps[type=model_output].content[type=text]. The SDK's output_text
 * helper is not a raw REST response field in every response version.
 */
export function extractInteractionText(data) {
  if (!data || typeof data !== "object") return "";

  if (typeof data.output_text === "string" && data.output_text.trim()) {
    return data.output_text.trim();
  }

  const parts = [];
  for (const step of Array.isArray(data.steps) ? data.steps : []) {
    if (step?.type !== "model_output") continue;
    const content = Array.isArray(step.content) ? step.content : [];
    for (const item of content) {
      if (item?.type === "text" && typeof item.text === "string") {
        parts.push(item.text);
      }
    }
  }

  // Keep compatibility with response variants that expose an output array.
  for (const item of Array.isArray(data.output) ? data.output : []) {
    if (item?.type === "text" && typeof item.text === "string") {
      parts.push(item.text);
    }
  }

  return parts.join("\n").trim();
}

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
      generation_config: {
        temperature: 0.4,
        max_output_tokens: 2048
      },
      store: false
    })
  });

  const raw = await response.text();
  let data = {};
  try {
    data = raw ? JSON.parse(raw) : {};
  } catch {
    throw new Error(`Gemini returned an unreadable response (HTTP ${response.status}).`);
  }

  if (!response.ok) {
    const message = data?.error?.message || data?.message || raw || `Gemini API error HTTP ${response.status}`;
    throw new Error(message);
  }

  const output = extractInteractionText(data);
  if (output) return output;

  const status = data?.status ? ` Status: ${data.status}.` : "";
  const detail = data?.error?.message || data?.message || "";
  throw new Error(
    `Gemini completed the request but returned no text.${status}${detail ? " " + detail : " Check the interaction steps and model output."}`
  );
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

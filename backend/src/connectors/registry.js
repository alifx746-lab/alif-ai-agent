// Provider catalog for the NEXORA Connector Hub.
// A connector is never marked connected until its provider-specific verification succeeds.
const definitions = [
  { id: "openai", name: "ChatGPT", provider: "OpenAI", status: "not_configured", auth: "server-side-provider-auth", capabilities: ["text.generate"], note: "Uses the OpenAI Responses API from the backend. API usage is billed separately from ChatGPT subscriptions." },
  { id: "gemini", name: "Gemini", provider: "Google", status: "not_configured", auth: "server-side-provider-auth", capabilities: ["text.generate", "video.generate"], note: "Uses Google's developer integration. Video generation is through the Gemini API/Veo, not a direct Flow app connector." },
  { id: "flow", name: "Google Flow", provider: "Google", status: "not_configured", auth: "official-integration-required", capabilities: [], note: "No direct public Flow connector has been configured. Veo developer API access is separate from the Flow app." },
  { id: "elevenlabs", name: "ElevenLabs", provider: "ElevenLabs", status: "not_configured", auth: "server-side-provider-auth", capabilities: ["speech.synthesize"], note: "Official API integration; credentials must remain on the backend." },
  { id: "capcut", name: "CapCut", provider: "ByteDance", status: "unsupported", auth: "official-integration-required", capabilities: [], note: "No verified public creator connector endpoint is configured. Do not simulate a successful connection." },
  { id: "claude", name: "Claude AI", provider: "Anthropic", status: "not_configured", auth: "server-side-provider-auth", capabilities: ["text.generate", "tool.use"], note: "Uses the Claude developer API. Video editing requires a separate authorized editing tool; Claude API itself is not a video editor." }
];

export function listConnectors() {
  return definitions.map(({ id, name, provider, status, auth, capabilities, note }) => ({
    id, name, provider, status: id === "openai" && process.env.OPENAI_API_KEY ? "configured" : status,
    auth, capabilities: [...capabilities], note
  }));
}

export function getConnector(id) {
  return definitions.find((item) => item.id === id) ?? null;
}

export function getConnectorStatus(id) {
  const item = getConnector(id);
  if (!item) return null;
  const configuredStatus = item.id === "openai" && process.env.OPENAI_API_KEY ? "configured" : item.status;
  return { id: item.id, name: item.name, provider: item.provider, status: configuredStatus, connected: false, capabilities: [...item.capabilities], note: item.note };
}

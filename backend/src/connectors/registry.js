const definitions = [
  { id: "youtube", name: "YouTube", status: "not_configured", auth: "google-oauth", capabilities: ["channel.read", "videos.list", "videos.upload", "comments.list", "comments.reply"], note: "Requires a Google OAuth client and YouTube Data API project configuration." },
  { id: "openai", name: "OpenAI", status: "not_configured", auth: "provider-authorization", capabilities: ["text.generate"], note: "A server-side OpenAI integration credential is required; a ChatGPT subscription is not an API credential." },
  { id: "gemini", name: "Gemini", status: "not_configured", auth: "provider-authorization", capabilities: ["text.generate"], note: "Requires an authorized Gemini API integration." },
  { id: "capcut", name: "CapCut", status: "unsupported", auth: "official-integration-required", capabilities: [], note: "No supported official creator API/MCP endpoint has been configured. Do not simulate a successful connection." },
  { id: "elevenlabs", name: "ElevenLabs", status: "not_configured", auth: "provider-authorization", capabilities: ["speech.synthesize"], note: "Requires an authorized ElevenLabs API integration." }
];

export function listConnectors() {
  return definitions.map(({ id, name, status, auth, capabilities, note }) => ({
    id, name, status, auth, capabilities: [...capabilities], note
  }));
}

export function getConnector(id) {
  return definitions.find((item) => item.id === id) ?? null;
}

export function getConnectorStatus(id) {
  const item = getConnector(id);
  if (!item) return null;
  return { id: item.id, name: item.name, status: item.status, connected: false, capabilities: [...item.capabilities], note: item.note };
}

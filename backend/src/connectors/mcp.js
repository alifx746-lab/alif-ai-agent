import { listConnectors, getConnectorStatus } from "./registry.js";
import { getOpenAIConnectionStatus } from "./openai.js";
import { getYouTubeConnectionStatus } from "./youtube-oauth.js";
import { getMyYouTubeChannel } from "./youtube-api.js";

const SERVER_INFO = { name: "nexora-connector-hub", version: "0.2.0" };
const TOOLS = [
  {
    name: "nexora_connectors_list",
    description: "List NEXORA's registered external service connectors and their setup states.",
    inputSchema: { type: "object", properties: {}, additionalProperties: false }
  },
  {
    name: "nexora_connector_status",
    description: "Read the connection state and available capabilities for one registered connector.",
    inputSchema: { type: "object", properties: { connector_id: { type: "string", enum: ["openai", "gemini", "flow", "elevenlabs", "capcut", "claude", "youtube"] } }, required: ["connector_id"], additionalProperties: false }
  },
  {
    name: "nexora_youtube_channel_get",
    description: "Read the authenticated YouTube channel profile and public channel statistics.",
    inputSchema: { type: "object", properties: {}, additionalProperties: false }
  }
];

function rpcError(id, code, message) {
  return { jsonrpc: "2.0", id: id ?? null, error: { code, message } };
}

function toolResult(id, value, isError = false) {
  return { jsonrpc: "2.0", id, result: { content: [{ type: "text", text: typeof value === "string" ? value : JSON.stringify(value) }], isError }};
}

export async function handleMcpRequest(body) {
  if (!body || body.jsonrpc !== "2.0" || typeof body.method !== "string") {
    return rpcError(body?.id, -32600, "Invalid JSON-RPC request.");
  }
  const id = body.id;
  if (body.method === "notifications/initialized") return null;
  if (body.method === "initialize") {
    return { jsonrpc: "2.0", id, result: {
      protocolVersion: "2025-03-26",
      capabilities: { tools: { listChanged: false } },
      serverInfo: SERVER_INFO
    }};
  }
  if (body.method === "ping") return { jsonrpc: "2.0", id, result: {} };
  if (body.method === "tools/list") return { jsonrpc: "2.0", id, result: { tools: TOOLS }};
  if (body.method === "tools/call") {
    const name = body.params?.name;
    const args = body.params?.arguments ?? {};
    if (name === "nexora_connectors_list") return toolResult(id, listConnectors());
    if (name === "nexora_connector_status") {
      if (args.connector_id === "youtube") return toolResult(id, await getYouTubeConnectionStatus());
      if (args.connector_id === "openai") return toolResult(id, getOpenAIConnectionStatus());
      const status = getConnectorStatus(args.connector_id);
      if (!status) return toolResult(id, "Unknown connector id.", true);
      return toolResult(id, status);
    }
    if (name === "nexora_youtube_channel_get") {
      try { return toolResult(id, await getMyYouTubeChannel()); }
      catch (error) { return toolResult(id, error.message, true); }
    }
    return rpcError(id, -32602, "Unknown tool.");
  }
  return rpcError(id, -32601, "Method not found.");
}

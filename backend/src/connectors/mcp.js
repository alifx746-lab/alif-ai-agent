import { listConnectors, getConnectorStatus } from "./registry.js";

const SERVER_INFO = { name: "nexora-connector-hub", version: "0.1.0" };
const TOOLS = [
  {
    name: "nexora_connectors_list",
    description: "List NEXORA's registered external service connectors and their honest setup states.",
    inputSchema: { type: "object", properties: {}, additionalProperties: false }
  },
  {
    name: "nexora_connector_status",
    description: "Read the connection state and available capabilities for one registered connector.",
    inputSchema: { type: "object", properties: { connector_id: { type: "string", enum: ["youtube", "openai", "gemini", "capcut", "elevenlabs"] } }, required: ["connector_id"], additionalProperties: false }
  }
];

function rpcError(id, code, message) {
  return { jsonrpc: "2.0", id: id ?? null, error: { code, message } };
}

export function handleMcpRequest(body) {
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
    if (name === "nexora_connectors_list") {
      return { jsonrpc: "2.0", id, result: { content: [{ type: "text", text: JSON.stringify(listConnectors()) }], isError: false }};
    }
    if (name === "nexora_connector_status") {
      const status = getConnectorStatus(args.connector_id);
      if (!status) return { jsonrpc: "2.0", id, result: { content: [{ type: "text", text: "Unknown connector id." }], isError: true }};
      return { jsonrpc: "2.0", id, result: { content: [{ type: "text", text: JSON.stringify(status) }], isError: false }};
    }
    return rpcError(id, -32602, "Unknown tool.");
  }
  return rpcError(id, -32601, "Method not found.");
}

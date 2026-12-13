import test from "node:test";
import assert from "node:assert/strict";
import { listConnectors, getConnectorStatus } from "./registry.js";
import { handleMcpRequest } from "./mcp.js";

test("connector registry exposes the five requested services without false connected states", () => {
  const connectors = listConnectors();
  assert.deepEqual(connectors.map((item) => item.id), ["youtube", "openai", "gemini", "capcut", "elevenlabs"]);
  assert.ok(connectors.every((item) => item.status !== "connected"));
  assert.equal(getConnectorStatus("youtube").connected, false);
});

test("MCP initialize advertises the NEXORA Connector Hub", () => {
  const result = handleMcpRequest({ jsonrpc: "2.0", id: 1, method: "initialize", params: {} });
  assert.equal(result.result.serverInfo.name, "nexora-connector-hub");
});

test("MCP tools/list and tools/call work", () => {
  const tools = handleMcpRequest({ jsonrpc: "2.0", id: 2, method: "tools/list" });
  assert.equal(tools.result.tools.length, 2);
  const call = handleMcpRequest({ jsonrpc: "2.0", id: 3, method: "tools/call", params: { name: "nexora_connectors_list", arguments: {} } });
  assert.equal(call.result.isError, false);
  assert.match(call.result.content[0].text, /youtube/);
});

test("unknown tools are rejected", () => {
  const result = handleMcpRequest({ jsonrpc: "2.0", id: 4, method: "tools/call", params: { name: "not_real", arguments: {} } });
  assert.equal(result.error.code, -32602);
});

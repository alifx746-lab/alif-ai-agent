import test from "node:test";
import assert from "node:assert/strict";
import { listConnectors, getConnectorStatus } from "./registry.js";
import { handleMcpRequest } from "./mcp.js";

test("connector registry exposes the six requested AI/creator services without false connected states", () => {
  const connectors = listConnectors();
  assert.deepEqual(connectors.map((item) => item.id), ["openai", "gemini", "flow", "elevenlabs", "capcut", "claude"]);
  assert.ok(connectors.every((item) => item.status !== "connected"));
  assert.equal(getConnectorStatus("capcut").status, "unsupported");
  assert.equal(getConnectorStatus("claude").connected, false);
});

test("MCP initialize advertises the NEXORA Connector Hub", async () => {
  const result = await handleMcpRequest({ jsonrpc: "2.0", id: 1, method: "initialize", params: {} });
  assert.equal(result.result.serverInfo.name, "nexora-connector-hub");
});

test("MCP tools/list and tools/call work", async () => {
  const tools = await handleMcpRequest({ jsonrpc: "2.0", id: 2, method: "tools/list" });
  assert.equal(tools.result.tools.length, 3);
  assert.ok(tools.result.tools.some((tool) => tool.name === "nexora_youtube_channel_get"));
  const call = await handleMcpRequest({ jsonrpc: "2.0", id: 3, method: "tools/call", params: { name: "nexora_connectors_list", arguments: {} } });
  assert.equal(call.result.isError, false);
  assert.match(call.result.content[0].text, /claude/);
});

test("unknown tools are rejected", async () => {
  const result = await handleMcpRequest({ jsonrpc: "2.0", id: 4, method: "tools/call", params: { name: "not_real", arguments: {} } });
  assert.equal(result.error.code, -32602);
});

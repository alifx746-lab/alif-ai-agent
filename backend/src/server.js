import express from "express";
import cors from "cors";
import dotenv from "dotenv";
import { routeChat } from "./services/ai-router.js";
import { handleMcpRequest } from "./connectors/mcp.js";
import { listConnectors, getConnectorStatus } from "./connectors/registry.js";
import { getOpenAIConnectionStatus, verifyOpenAIConnection } from "./connectors/openai.js";
import {
  createYouTubeAuthorizationUrl, completeYouTubeAuthorization,
  getYouTubeConnectionStatus, disconnectYouTube
} from "./connectors/youtube-oauth.js";
import { getMyYouTubeChannel } from "./connectors/youtube-api.js";

dotenv.config();
const app = express();
app.disable("x-powered-by");
app.use(cors({ origin: process.env.CORS_ORIGIN ? process.env.CORS_ORIGIN.split(",") : false }));
app.use(express.json({ limit: "32kb" }));

function requireConnectorAccess(req, res, next) {
  const expected = process.env.NEXORA_CONNECTOR_ACCESS_TOKEN;
  if (!expected) return res.status(503).json({ error: "Connector access is not configured. Set NEXORA_CONNECTOR_ACCESS_TOKEN on the backend." });
  const supplied = req.get("authorization")?.replace(/^Bearer\\s+/i, "");
  if (!supplied || supplied !== expected) return res.status(401).json({ error: "Connector authorization required." });
  next();
}

// Basic per-process rate limit to protect free provider quotas.
const windows = new Map();
const WINDOW_MS = 60_000;
const MAX_REQUESTS = Number(process.env.MAX_REQUESTS_PER_MINUTE || 20);
app.use("/api/", (req, res, next) => {
  const now = Date.now();
  const ip = req.ip || req.socket.remoteAddress || "unknown";
  let entry = windows.get(ip);
  if (!entry || now - entry.startedAt >= WINDOW_MS) {
    entry = { startedAt: now, count: 0 };
    windows.set(ip, entry);
  }
  entry.count += 1;
  if (entry.count > MAX_REQUESTS) return res.status(429).json({ error: "Too many requests. Please wait and try again." });
  next();
});

app.get("/health", (_req, res) => res.json({ ok: true, service: "NEXORA AI Backend", connectorHub: "available" }));
app.get("/api/status", (_req, res) => res.json({ ok: true, service: "NEXORA AI Backend", connectorHub: "available" }));

// NEXORA-owned connector registry.
app.get("/api/connectors", (_req, res) => res.json({ connectors: listConnectors() }));
app.get("/api/connectors/:id", async (req, res) => {
  if (req.params.id === "youtube") return res.json(await getYouTubeConnectionStatus());
  if (req.params.id === "openai") return res.json(getOpenAIConnectionStatus());
  const status = getConnectorStatus(req.params.id);
  if (!status) return res.status(404).json({ error: "Unknown connector." });
  return res.json(status);
});

// Verify OpenAI credentials without returning the key or generating billable output.
// Read-only verification: checks the models-list endpoint without generating billable output.
app.get("/api/connectors/openai/verify", async (_req, res) => {
  try {
    return res.json(await verifyOpenAIConnection());
  } catch (error) {
    const status = error.code === "OPENAI_NOT_CONFIGURED" ? 503 : 502;
    return res.status(status).json({ error: error.message });
  }
});

app.post("/api/connectors/openai/verify", requireConnectorAccess, async (_req, res) => {
  try {
    return res.json(await verifyOpenAIConnection());
  } catch (error) {
    const status = error.code === "OPENAI_NOT_CONFIGURED" ? 503 : 502;
    return res.status(status).json({ error: error.message });
  }
});

// Create an OAuth URL. The app must call this endpoint with its connector access token.
app.post("/api/connectors/youtube/auth-url", requireConnectorAccess, (_req, res) => {
  try {
    return res.json(createYouTubeAuthorizationUrl());
  } catch (error) {
    return res.status(503).json({ error: error.message });
  }
});

// Google redirects here after the user approves or denies access.
app.get("/api/connectors/youtube/callback", async (req, res) => {
  if (req.query.error) return res.status(400).type("text").send("Google authorization was not completed. Return to NEXORA AI and try Connect again.");
  if (typeof req.query.code !== "string" || typeof req.query.state !== "string") {
    return res.status(400).type("text").send("Missing OAuth response. Return to NEXORA AI.");
  }
  try {
    await completeYouTubeAuthorization({ code: req.query.code, state: req.query.state });
    return res.status(200).type("html").send("<!doctype html><html><meta name='viewport' content='width=device-width,initial-scale=1'><title>NEXORA YouTube connected</title><body style='font-family:system-ui;background:#0b1220;color:#eef;padding:32px'><h2>YouTube authorization complete</h2><p>Return to NEXORA AI and check the connection status.</p></body></html>");
  } catch (error) {
    console.error("YouTube OAuth callback failed:", error.message);
    return res.status(400).type("text").send("YouTube authorization failed. Return to NEXORA AI and try Connect again.");
  }
});

app.get("/api/connectors/youtube/status", requireConnectorAccess, async (_req, res) => {
  return res.json(await getYouTubeConnectionStatus());
});

app.get("/api/connectors/youtube/channel", requireConnectorAccess, async (_req, res) => {
  try {
    return res.json({ channel: await getMyYouTubeChannel() });
  } catch (error) {
    return res.status(502).json({ error: error.message });
  }
});

app.post("/api/connectors/youtube/disconnect", requireConnectorAccess, async (_req, res) => {
  try {
    return res.json(await disconnectYouTube());
  } catch (error) {
    return res.status(502).json({ error: error.message });
  }
});

// Minimal JSON-RPC endpoint for MCP tool discovery and connector status tools.
app.post("/mcp", requireConnectorAccess, async (req, res) => {
  const result = await handleMcpRequest(req.body);
  if (result === null) return res.status(202).end();
  return res.json(result);
});

app.post("/api/chat", async (req, res) => {
  try {
    const { message, provider = "auto" } = req.body ?? {};
    if (typeof message !== "string" || !message.trim()) return res.status(400).json({ error: "A non-empty message is required." });
    if (message.length > 8000) return res.status(413).json({ error: "Message is too long (maximum 8000 characters)." });
    if (provider !== "auto" && !["openai", "gemini", "groq", "openrouter"].includes(provider)) return res.status(400).json({ error: "Unsupported provider." });
    if (provider === "openai" && !process.env.NEXORA_CONNECTOR_ACCESS_TOKEN) {
      return res.status(503).json({ error: "OpenAI requests are disabled until connector access is secured." });
    }
    if (provider === "openai") {
      const supplied = req.get("authorization")?.replace(/^Bearer\\s+/i, "");
      if (!supplied || supplied !== process.env.NEXORA_CONNECTOR_ACCESS_TOKEN) {
        return res.status(401).json({ error: "Connector authorization required." });
      }
    }
    const result = await routeChat(message.trim(), provider);
    return res.json(result);
  } catch (error) {
    console.error("Chat request failed:", error.message);
    return res.status(502).json({ error: "AI providers are unavailable. Check backend API keys and provider limits." });
  }
});

const port = Number(process.env.PORT || 8080);
app.listen(port, "0.0.0.0", () => console.log("NEXORA AI Backend listening on " + port));

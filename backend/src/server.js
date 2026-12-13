import express from "express";
import cors from "cors";
import dotenv from "dotenv";
import { routeChat } from "./services/ai-router.js";
import { handleMcpRequest } from "./connectors/mcp.js";
import { listConnectors, getConnectorStatus } from "./connectors/registry.js";

dotenv.config();
const app = express();
app.disable("x-powered-by");
app.use(cors({ origin: process.env.CORS_ORIGIN ? process.env.CORS_ORIGIN.split(",") : false }));
app.use(express.json({ limit: "32kb" }));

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

// NEXORA-owned connector registry. Entries remain disconnected until real authorization exists.
app.get("/api/connectors", (_req, res) => res.json({ connectors: listConnectors() }));
app.get("/api/connectors/:id", (req, res) => {
  const status = getConnectorStatus(req.params.id);
  if (!status) return res.status(404).json({ error: "Unknown connector." });
  return res.json(status);
});

// Minimal JSON-RPC MCP endpoint for tool discovery and connector status tools.
app.post("/mcp", (req, res) => {
  const result = handleMcpRequest(req.body);
  if (result === null) return res.status(202).end();
  return res.json(result);
});
app.post("/api/chat", async (req, res) => {
  try {
    const { message, provider = "auto" } = req.body ?? {};
    if (typeof message !== "string" || !message.trim()) return res.status(400).json({ error: "A non-empty message is required." });
    if (message.length > 8000) return res.status(413).json({ error: "Message is too long (maximum 8000 characters)." });
    if (provider !== "auto" && !["gemini", "groq", "openrouter"].includes(provider)) return res.status(400).json({ error: "Unsupported provider." });
    const result = await routeChat(message.trim(), provider);
    return res.json(result);
  } catch (error) {
    console.error("Chat request failed:", error.message);
    return res.status(502).json({ error: "AI providers are unavailable. Check backend API keys and provider limits." });
  }
});

const port = Number(process.env.PORT || 8080);
app.listen(port, "0.0.0.0", () => console.log("NEXORA AI Backend listening on " + port));

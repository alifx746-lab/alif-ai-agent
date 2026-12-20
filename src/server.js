import express from "express";
import helmet from "helmet";
import cors from "cors";
import { config } from "./config.js";
import { requireApiToken } from "./middleware/auth.js";
import { generateReply } from "./services/gemini.js";
import { getTrainingStatus } from "./services/training-bridge.js";

const app = express();
app.disable("x-powered-by");
app.use(helmet());
app.use(cors({
  origin(origin, callback) {
    if (!origin || config.allowedOrigins.length === 0 || config.allowedOrigins.includes(origin)) return callback(null, true);
    return callback(new Error("Origin not allowed"));
  }
}));
app.use(express.json({ limit: "32kb" }));

app.get("/health", (_req, res) => res.json({
  ok: true,
  service: "NEXORA AI Training Agent",
  geminiConfigured: Boolean(config.geminiApiKey),
  trainingBridge: "not_configured"
}));

app.use("/api", requireApiToken);

app.post("/api/chat", async (req, res) => {
  const { message, history } = req.body || {};
  if (typeof message !== "string" || !message.trim() || message.length > 6000) {
    return res.status(400).json({ error: "message must be a non-empty string up to 6000 characters" });
  }
  if (history !== undefined && !Array.isArray(history)) return res.status(400).json({ error: "history must be an array" });
  try {
    const reply = await generateReply(message.trim(), Array.isArray(history) ? history : []);
    return res.json({ ok: true, reply, model: config.geminiModel });
  } catch (error) {
    console.error("Gemini request failed:", error.message);
    return res.status(error.status || 502).json({ error: error.message });
  }
});

app.get("/api/training/status", (_req, res) => res.json({ ok: true, ...getTrainingStatus() }));

app.use((err, _req, res, _next) => {
  console.error("Request error:", err.message);
  res.status(400).json({ error: "Request could not be processed." });
});

app.listen(config.port, "0.0.0.0", () => {
  console.log(`NEXORA AI Training Agent listening on port ${config.port}`);
});

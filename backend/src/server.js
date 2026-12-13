import express from "express";
import cors from "cors";
import dotenv from "dotenv";
import { routeChat } from "./services/ai-router.js";

dotenv.config();
const app = express();
app.use(cors());
app.use(express.json({ limit: "2mb" }));

app.get("/health", (_req, res) => res.json({ ok: true, service: "NEXORA AI", version: "1.0.0" }));
app.post("/api/chat", async (req, res) => {
  try {
    const { message, provider = "auto" } = req.body ?? {};
    if (typeof message !== "string" || !message.trim()) return res.status(400).json({ error: "message is required" });
    const result = await routeChat(message.trim(), provider);
    res.json(result);
  } catch (error) {
    res.status(502).json({ error: "AI provider request failed", detail: error.message });
  }
});

const port = Number(process.env.PORT || 8080);
app.listen(port, "0.0.0.0", () => console.log(`NEXORA backend listening on ${port}`));

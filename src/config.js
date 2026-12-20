import "dotenv/config";

export const config = {
  port: Number(process.env.PORT || 8080),
  geminiApiKey: process.env.GEMINI_API_KEY || "",
  geminiModel: process.env.GEMINI_MODEL || "gemini-2.5-flash",
  apiToken: process.env.NEXORA_API_TOKEN || "",
  bridgeToken: process.env.NEXORA_BRIDGE_TOKEN || "",
  allowedOrigins: (process.env.ALLOWED_ORIGINS || "")
    .split(",").map((v) => v.trim()).filter(Boolean)
};

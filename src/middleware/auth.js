import { config } from "../config.js";

export function requireApiToken(req, res, next) {
  const header = req.get("authorization") || "";
  const token = header.startsWith("Bearer ") ? header.slice(7) : "";
  if (!config.apiToken || token.length !== config.apiToken.length) {
    return res.status(401).json({ error: "Unauthorized" });
  }
  let match = 0;
  for (let i = 0; i < token.length; i++) match |= token.charCodeAt(i) ^ config.apiToken.charCodeAt(i);
  if (match !== 0) return res.status(401).json({ error: "Unauthorized" });
  next();
}

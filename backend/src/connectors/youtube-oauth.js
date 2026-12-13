import crypto from "node:crypto";
import fs from "node:fs/promises";
import path from "node:path";

const AUTH_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth";
const TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token";
const REVOKE_ENDPOINT = "https://oauth2.googleapis.com/revoke";
const SCOPES = [
  "https://www.googleapis.com/auth/youtube.readonly",
  "https://www.googleapis.com/auth/youtube.upload",
  "https://www.googleapis.com/auth/youtube.force-ssl"
];
const pendingStates = new Map();

function config() {
  const { YOUTUBE_CLIENT_ID, YOUTUBE_CLIENT_SECRET, YOUTUBE_REDIRECT_URI, YOUTUBE_TOKEN_ENCRYPTION_KEY } = process.env;
  if (!YOUTUBE_CLIENT_ID || !YOUTUBE_CLIENT_SECRET || !YOUTUBE_REDIRECT_URI) {
    throw new Error("YouTube OAuth is not configured. Set YOUTUBE_CLIENT_ID, YOUTUBE_CLIENT_SECRET and YOUTUBE_REDIRECT_URI.");
  }
  if (!/^[a-fA-F0-9]{64}$/.test(YOUTUBE_TOKEN_ENCRYPTION_KEY || "")) {
    throw new Error("YOUTUBE_TOKEN_ENCRYPTION_KEY must be a 32-byte (64-character) hexadecimal value.");
  }
  return { clientId: YOUTUBE_CLIENT_ID, clientSecret: YOUTUBE_CLIENT_SECRET, redirectUri: YOUTUBE_REDIRECT_URI, key: Buffer.from(YOUTUBE_TOKEN_ENCRYPTION_KEY, "hex") };
}

function tokenPath() {
  return path.resolve(process.env.YOUTUBE_TOKEN_FILE || "./data/youtube-token.enc");
}

async function saveTokens(tokens) {
  const { key } = config();
  const iv = crypto.randomBytes(12);
  const cipher = crypto.createCipheriv("aes-256-gcm", key, iv);
  const encrypted = Buffer.concat([cipher.update(JSON.stringify(tokens), "utf8"), cipher.final()]);
  const payload = JSON.stringify({ version: 1, iv: iv.toString("base64"), tag: cipher.getAuthTag().toString("base64"), data: encrypted.toString("base64") });
  const file = tokenPath();
  await fs.mkdir(path.dirname(file), { recursive: true, mode: 0o700 });
  const temp = file + "." + crypto.randomBytes(6).toString("hex") + ".tmp";
  await fs.writeFile(temp, payload, { mode: 0o600 });
  await fs.rename(temp, file);
}

async function loadTokens() {
  const { key } = config();
  try {
    const payload = JSON.parse(await fs.readFile(tokenPath(), "utf8"));
    if (payload.version !== 1) throw new Error("Unsupported encrypted token file version.");
    const decipher = crypto.createDecipheriv("aes-256-gcm", key, Buffer.from(payload.iv, "base64"));
    decipher.setAuthTag(Buffer.from(payload.tag, "base64"));
    const plain = Buffer.concat([decipher.update(Buffer.from(payload.data, "base64")), decipher.final()]).toString("utf8");
    return JSON.parse(plain);
  } catch (error) {
    if (error.code === "ENOENT") return null;
    throw new Error("Stored YouTube authorization could not be decrypted. Check YOUTUBE_TOKEN_ENCRYPTION_KEY and persistent storage.");
  }
}

export function createYouTubeAuthorizationUrl() {
  const { clientId, redirectUri } = config();
  const now = Date.now();
  for (const [state, item] of pendingStates) if (item.expiresAt < now) pendingStates.delete(state);
  const state = crypto.randomBytes(32).toString("base64url");
  pendingStates.set(state, { expiresAt: now + 10 * 60 * 1000 });
  const url = new URL(AUTH_ENDPOINT);
  url.search = new URLSearchParams({
    client_id: clientId,
    redirect_uri: redirectUri,
    response_type: "code",
    scope: SCOPES.join(" "),
    access_type: "offline",
    prompt: "consent",
    include_granted_scopes: "true",
    state
  }).toString();
  return { authorizationUrl: url.toString(), expiresInSeconds: 600 };
}

export async function completeYouTubeAuthorization({ code, state }) {
  const pending = pendingStates.get(state);
  pendingStates.delete(state);
  if (!pending || pending.expiresAt < Date.now()) throw new Error("OAuth state is invalid or expired. Start Connect again.");
  const cfg = config();
  const response = await fetch(TOKEN_ENDPOINT, {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      code, client_id: cfg.clientId, client_secret: cfg.clientSecret,
      redirect_uri: cfg.redirectUri, grant_type: "authorization_code"
    })
  });
  const data = await response.json();
  if (!response.ok) throw new Error(data.error_description || data.error || "Google token exchange failed.");
  if (!data.access_token) throw new Error("Google did not return an access token.");
  const previous = await loadTokens().catch(() => null);
  const tokens = {
    access_token: data.access_token,
    refresh_token: data.refresh_token || previous?.refresh_token || null,
    scope: data.scope || previous?.scope || "",
    token_type: data.token_type || "Bearer",
    expires_at: Date.now() + Number(data.expires_in || 3600) * 1000
  };
  if (!tokens.refresh_token) throw new Error("Google did not return a refresh token. Revoke the app's existing Google access and connect again with consent.");
  await saveTokens(tokens);
  return { connected: true, scope: tokens.scope };
}

async function refreshTokens(tokens) {
  if (!tokens?.refresh_token) throw new Error("YouTube is not connected. Connect your Google account first.");
  const cfg = config();
  const response = await fetch(TOKEN_ENDPOINT, {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ client_id: cfg.clientId, client_secret: cfg.clientSecret, refresh_token: tokens.refresh_token, grant_type: "refresh_token" })
  });
  const data = await response.json();
  if (!response.ok) throw new Error(data.error_description || data.error || "Google token refresh failed.");
  const next = { ...tokens, access_token: data.access_token, expires_at: Date.now() + Number(data.expires_in || 3600) * 1000 };
  await saveTokens(next);
  return next;
}

export async function refreshYouTubeAccessToken() {\n  const tokens = await loadTokens();\n  return (await refreshTokens(tokens)).access_token;\n}\n\nexport async function getYouTubeAccessToken() {
  let tokens = await loadTokens();
  if (!tokens?.refresh_token) throw new Error("YouTube is not connected.");
  if (!tokens.access_token || tokens.expires_at < Date.now() + 60_000) tokens = await refreshTokens(tokens);
  return tokens.access_token;
}

export async function getYouTubeConnectionStatus() {
  try {
    const tokens = await loadTokens();
    return { connected: Boolean(tokens?.refresh_token), provider: "YouTube", scopes: tokens?.scope?.split(" ").filter(Boolean) || [] };
  } catch {
    return { connected: false, provider: "YouTube", error: "Token storage is unavailable or cannot be decrypted." };
  }
}

export async function disconnectYouTube() {
  const tokens = await loadTokens();
  if (tokens?.refresh_token) {
    await fetch(REVOKE_ENDPOINT, { method: "POST", headers: { "content-type": "application/x-www-form-urlencoded" }, body: new URLSearchParams({ token: tokens.refresh_token }) }).catch(() => {});
  }
  await fs.rm(tokenPath(), { force: true });
  return { connected: false, disconnected: true };
}

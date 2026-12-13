import test from "node:test";
import assert from "node:assert/strict";
import crypto from "node:crypto";
import { createYouTubeAuthorizationUrl } from "./youtube-oauth.js";

test("YouTube OAuth URL requests narrow creator scopes and offline access", () => {
  process.env.YOUTUBE_CLIENT_ID = "test-client.apps.googleusercontent.com";
  process.env.YOUTUBE_CLIENT_SECRET = "test-secret";
  process.env.YOUTUBE_REDIRECT_URI = "https://example.test/api/connectors/youtube/callback";
  process.env.YOUTUBE_TOKEN_ENCRYPTION_KEY = crypto.randomBytes(32).toString("hex");
  const result = createYouTubeAuthorizationUrl();
  const url = new URL(result.authorizationUrl);
  assert.equal(url.origin, "https://accounts.google.com");
  assert.equal(url.searchParams.get("access_type"), "offline");
  assert.equal(url.searchParams.get("response_type"), "code");
  assert.ok(url.searchParams.get("state").length >= 40);
  assert.match(url.searchParams.get("scope"), /youtube\.readonly/);
  assert.match(url.searchParams.get("scope"), /youtube\.upload/);
  assert.equal(result.expiresInSeconds, 600);
});

test("YouTube OAuth refuses to start without encryption key", () => {
  delete process.env.YOUTUBE_TOKEN_ENCRYPTION_KEY;
  assert.throws(() => createYouTubeAuthorizationUrl(), /YOUTUBE_TOKEN_ENCRYPTION_KEY/);
});

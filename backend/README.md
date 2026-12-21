# NEXORA Colab Connector Backend

Separate Node.js service intended to run from the `backend/` directory. This is added on the `nexora-connector-hub` feature branch only; it does not change `main` or the existing Render service configuration.

## What this version really does

- Google OAuth 2.0 sign-in with OpenID/email and the narrow `drive.file` scope.
- Stores Google OAuth tokens encrypted with AES-256-GCM in PostgreSQL.
- Creates a starter Jupyter notebook in the connected user's Google Drive.
- Returns a link to open that notebook in Google Colab.
- Reports connection status and supports disconnect.

**Important limitation:** this connects Google identity/Drive and creates a notebook. It does not remotely start, inspect, or execute a standard free Colab runtime. Google documents runtime and notebook execution APIs for Colab Enterprise; that is a separate Google Cloud product with project, billing, API and IAM prerequisites. Do not label standard Colab runtime as remotely controlled.

## Required environment

Copy `.env.example` to `.env` and set:
- `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`: OAuth web application credentials.
- `GOOGLE_REDIRECT_URI`: exact callback URL registered in Google Cloud Console.
- `DATABASE_URL`: PostgreSQL connection string.
- `TOKEN_ENCRYPTION_KEY`: exactly 64 hexadecimal characters (32 random bytes).
- `FRONTEND_ORIGIN`: exact frontend origin(s), comma-separated.
- `PUBLIC_BASE_URL`: public backend URL for deployment documentation.

Never commit `.env`, OAuth secrets, database credentials, or encryption keys. Use Render environment variables.

## Install and run

```bash
cd backend
npm install
npm start
```

Health: `GET /api/health`

## Routes

All user-specific routes require `X-Nexora-User-Id` containing a stable authenticated NEXORA account ID. This header is a placeholder boundary, **not authentication**: before production, replace it with a verified signed session/JWT from the NEXORA identity system. Do not accept arbitrary client-provided IDs in a public deployment.

- `GET /api/connectors/colab/start` — returns Google OAuth URL.
- `GET /api/connectors/colab/callback` — OAuth callback registered in Google Cloud.
- `GET /api/connectors/colab/status` — connection status.
- `DELETE /api/connectors/colab/disconnect` — revoke app-side stored connection.
- `POST /api/connectors/colab/notebooks` — JSON body `{"title":"NEXORA Training Notebook"}`; creates an IPYNB file in Drive and returns its Colab URL.

## Before deployment

1. Add a real NEXORA authentication middleware and derive user ID from the verified identity, never from a free-form header.
2. Add OAuth token revocation to disconnect and audit retention/deletion requirements.
3. Configure Google OAuth consent screen and authorized redirect URI.
4. Provision PostgreSQL and set all environment variables in a **new Render service** with Root Directory `backend`; do not repoint or modify the existing Render service until separately approved.
5. Add automated tests and verify OAuth with a test Google account.
6. Update the Android/web app to call these routes and use the same verified user identity.

This folder is an integration backend scaffold, not yet production-ready. The frontend must not display Connected until the backend status endpoint confirms it.

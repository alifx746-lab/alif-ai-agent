# NEXORA AI — Connector Hub
Mobile-first Bengali-first PWA / Capacitor Android app for connecting Google Colab, GitHub and Google Drive, with an in-app Gemini API key setup.

## Features
- Connector dashboard and permission selection UI.
- OAuth handoff through the existing Render backend.
- Gemini API key entry, optional device-local persistence, connection test and chat.
- Backend URL configuration and health check.
- Activity history and responsive mobile layout.

## Important integration contract
OAuth start endpoints expected by this client:
- POST /api/connectors/colab/start
- POST /api/connectors/github/start
- POST /api/connectors/drive/start
Each endpoint accepts {permissions, return_url} and returns {auth_url}. After OAuth, redirect to the app with ?connected=true&provider=colab|github|drive&account=...
The backend must validate state/PKCE, enforce scopes, securely store refresh tokens and implement disconnect/status routes. Until those backend endpoints are implemented, connector sign-in will report the backend error rather than showing a false connected state.

## Gemini key
The key is entered in the app, tested against Gemini API, and can optionally be stored in this browser's localStorage on the device. Local browser storage is not encrypted; do not save on a shared device. Never commit an API key to GitHub or embed it in an APK.

## Android build
npm install
npm run prepare:web
npm run android:add
npm run android:sync
npm run android:open

Created by Mahmudul Hasan Alif.

# Short Video Agent v1.0

Offline-first, mobile-first short video production management PWA with owner-controlled approvals, team/task management, production workspaces, local reports, memory, audit history and JSON backup/restore.

## Stack
HTML5, CSS3, Vanilla JavaScript ES modules, LocalStorage, Service Worker, Web App Manifest and Capacitor-ready Android configuration.

## Run
Serve this directory over HTTP: `npx serve .`. Open the local URL. On Android use HTTPS hosting and install the PWA, or package with Capacitor.

## Android
Install Node.js LTS, Android Studio and Android SDK. Run `npm install`, `npm run prepare:web`, `npm run android:add`, `npm run android:sync`, then `npm run android:open`. The prepare step copies the web app into Capacitor's configured `www/` directory. Generate the native Android project on first use.

## Owner authority
Plans require approval. Production stage dependencies are enforced. Final approval is explicit. No external publishing connector is implemented in v1.0.

## AI transparency
Planning uses local rules/templates. The AI provider adapter is a boundary only; provider transport is not connected. No API key is bundled and no local role is falsely described as a real AI agent.

## Known limitations
No actual video rendering/editing, Gemini transport, external publishing or analytics API is included yet. LocalStorage is used; export backups regularly. See README_BN.md and tests/test-cases.md.

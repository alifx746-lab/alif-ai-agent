# NEXORA AI

NEXORA AI is a Bengali-first Android AI assistant with a Node.js/Gemini backend.

## Backend (Render)
- Build: `npm install`
- Start: `npm start`
- Set `GEMINI_API_KEY` in Render Environment (never commit it).
- Optional: `GEMINI_MODEL` (default `gemini-3.5-flash-lite`).

## Android APK
GitHub Actions builds a debug APK on pushes to main. Download it from Actions → latest workflow → Artifacts.

The Android app uses native Android speech recognition, text-to-speech and explicit app-launch intents. Availability depends on installed apps and Android services.

# NEXORA AI Training Agent

Gemini-powered control plane for the NEXORA Bengali model-training project.

## Current status
- Backend foundation and health endpoint.
- Gemini chat adapter using a server-side API key.
- Training bridge contract is intentionally **not connected yet**.
- No arbitrary shell/Python execution endpoint.
- Colab, Google Drive, PostgreSQL, and Qdrant integrations require separately configured, least-privilege credentials and approval.

## Requirements
- Node.js 20+
- Gemini API key (Google AI Studio)
- A long random `NEXORA_API_TOKEN`

## Run
1. Copy `.env.example` to `.env`.
2. Set `GEMINI_API_KEY` and `NEXORA_API_TOKEN`.
3. Run `npm install` then `npm start`.

## API
- `GET /health` — service status (no secrets returned)
- `POST /api/chat` — authenticated Gemini chat
- `GET /api/training/status` — reports bridge connection state

All API routes except health require `Authorization: Bearer <NEXORA_API_TOKEN>`.

## Safety
Never commit API keys, OAuth tokens, database passwords, or Colab credentials. Training start/stop, file deletion, and checkpoint replacement must require explicit owner approval in a future bridge implementation.

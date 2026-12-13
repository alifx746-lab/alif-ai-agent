# NEXORA AI — বাংলা নির্দেশিকা

NEXORA AI একটি Android personal AI agent প্রকল্প। Android অ্যাপ Kotlin/Jetpack Compose-এ এবং AI backend Node.js-এ তৈরি হচ্ছে।

## বর্তমান অবস্থা
Android dashboard ও Node.js backend-এর ভিত্তি তৈরি। Backend-এ Gemini, Groq ও OpenRouter-এর provider adapter এবং automatic fallback যুক্ত হয়েছে। Android অ্যাপের সঙ্গে Backend সংযোগ, Voice Recognition, Text-to-Speech, camera, screen control, memory ও device actions এখনো আলাদাভাবে বাস্তবায়ন ও পরীক্ষা করতে হবে।

## Free-first AI
- Gemini: Primary provider
- Groq: প্রথম fallback
- OpenRouter: দ্বিতীয় fallback (Free model নির্বাচনযোগ্য)

Free quota, model availability ও rate limit provider-ভেদে পরিবর্তিত হয়। কোনো provider-এর ব্যবহার সীমাহীন বা স্থায়ীভাবে বিনামূল্যের নিশ্চয়তা নেই। Model নাম environment variable দিয়ে পরিবর্তন করা যায়।

## Backend স্থানীয়ভাবে চালানো
1. Node.js 18 বা নতুন সংস্করণ ইনস্টল করুন।
2. backend ফোল্ডারে প্রবেশ করুন।
3. npm install চালান।
4. .env.example থেকে .env তৈরি করুন।
5. অন্তত একটি API key .env-এ দিন।
6. npm test চালান।
7. npm start চালান।
8. http://localhost:8080/health খুলে health check করুন।

## Hosting
Backend-কে Node.js web service হিসেবে deploy করতে হবে। Hosting dashboard-এর Environment Variables-এ API key যোগ করুন। .env বা API key কখনো GitHub-এ commit করবেন না। Hosting-এর free plan, sleep policy, request limit ও বর্তমান মূল্য আগে যাচাই করুন।

## API
- GET /health
- POST /api/chat body: {"message":"বাংলায় উত্তর দাও","provider":"auto"}
- Provider: auto, gemini, groq, openrouter

## নিরাপত্তা ও সততা
API key শুধু Backend environment-এ থাকবে, Android APK-তে নয়। Backend-এ basic per-IP rate limit আছে; production deployment-এর আগে authentication, persistent rate limiting ও abuse protection যোগ করতে হবে। Android permission ব্যবহারকারীর সম্মতিতে নিতে হবে। অসম্পূর্ণ UI-কে working feature বলা যাবে না।

## YouTube Connector — OAuth সেটআপ (প্রথম ধাপ)

Backend-এ YouTube OAuth ও নিজের Channel তথ্য পড়ার endpoint যোগ হয়েছে। বাস্তব সংযোগ চালু করতে:

1. Google Cloud Console-এ একটি project তৈরি/নির্বাচন করে **YouTube Data API v3** enable করুন।
2. OAuth consent screen configure করুন এবং নিজের Google account-কে test user হিসেবে যোগ করুন (যদি app Testing অবস্থায় থাকে)।
3. OAuth Client ID তৈরি করুন — **Web application** type।
4. Authorized redirect URI হিসেবে Backend-এর সঠিক URL দিন:
   `https://YOUR_BACKEND_HOST/api/connectors/youtube/callback`
5. Hosting-এর Environment Variables-এ `YOUTUBE_CLIENT_ID`, `YOUTUBE_CLIENT_SECRET`, `YOUTUBE_REDIRECT_URI`, `YOUTUBE_TOKEN_ENCRYPTION_KEY` এবং `NEXORA_CONNECTOR_ACCESS_TOKEN` সেট করুন।
6. `YOUTUBE_TOKEN_ENCRYPTION_KEY` হবে ৩২ random bytes-এর ৬৪-character hex string। উদাহরণ তৈরি: `openssl rand -hex 32`। এটি কাউকে পাঠাবেন না এবং GitHub-এ commit করবেন না।
7. Hosting-এ persistent disk mount করে `YOUTUBE_TOKEN_FILE`-কে সেই disk-এর path-এ সেট করুন। Persistent storage না থাকলে redeploy/restart-এর পরে OAuth token হারিয়ে যেতে পারে।
8. Backend deploy হওয়ার পরে NEXORA app থেকে access token সহ `POST /api/connectors/youtube/auth-url` call করে পাওয়া authorization URL browser-এ খুলতে হবে।
9. Google consent শেষ হলে callback token encrypted করে রাখবে। এরপর access token সহ `GET /api/connectors/youtube/status` এবং `GET /api/connectors/youtube/channel` দিয়ে পরীক্ষা করা যাবে।

### Connector endpoints

- `POST /api/connectors/youtube/auth-url` — OAuth URL তৈরি (Bearer access token লাগে)
- `GET /api/connectors/youtube/callback` — Google OAuth callback
- `GET /api/connectors/youtube/status` — সংযোগের অবস্থা
- `GET /api/connectors/youtube/channel` — নিজের channel-এর তথ্য
- `POST /api/connectors/youtube/disconnect` — Google token revoke করে local token মুছে ফেলা

সব private Connector endpoint-এ `Authorization: Bearer NEXORA_CONNECTOR_ACCESS_TOKEN` header প্রয়োজন। OAuth refresh token AES-256-GCM দিয়ে encrypted file-এ রাখা হয়। একাধিক server instance চালালে shared persistent storage/locking strategy প্রয়োজন।

বর্তমান milestone-এ OAuth এবং Channel Read তৈরি হচ্ছে; Video Upload endpoint এখনো চালু নয়। Upload-এর আগে OAuth ও Channel Read সফলভাবে পরীক্ষা করতে হবে।

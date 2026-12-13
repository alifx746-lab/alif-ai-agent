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

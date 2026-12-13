# NEXORA AI — বাংলা নির্দেশিকা

NEXORA AI একটি Android personal AI agent প্রকল্প। Android অ্যাপ Kotlin/Jetpack Compose-এ এবং AI backend Node.js-এ তৈরি হচ্ছে।

## বর্তমান অবস্থা
এটি প্রথম foundation commit। Dashboard skeleton, backend health/chat endpoint, provider adapter-এর প্রাথমিক কাঠামো এবং GitHub Actions APK workflow যুক্ত হয়েছে। Voice, camera, screen control, memory ও Android actions এখনো সম্পূর্ণ বাস্তবায়িত নয়।

## Hybrid AI
Gemini primary; OpenAI ও Anthropic optional fallback provider। API key শুধু backend environment-এ রাখতে হবে। Android APK-তে কখনো provider key রাখা যাবে না।

## Backend চালানো
1. `cd backend`
2. `npm install`
3. `.env.example` কপি করে `.env` তৈরি করুন এবং অন্তত একটি provider key দিন।
4. `npm start`

## Android build
GitHub Actions-এর Android APK workflow manually চালানো যায় অথবা main branch-এ push করলে build শুরু হবে।

## সততা ও নিরাপত্তা
কোনো অসম্পূর্ণ UI-কে working feature বলা হবে না। Android permission ব্যবহারকারীর সম্মতিতে নিতে হবে। প্রতিটি feature বাস্তব ডিভাইসে পরীক্ষা করতে হবে।

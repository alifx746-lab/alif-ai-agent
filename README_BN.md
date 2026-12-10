# Alif AI Agent — Android Termux Starter

এটি Android/Termux-এ চালানোর জন্য একটি personal AI assistant starter project। Gemini API দিয়ে উত্তর তৈরি করে; API key শুধু Node.js backend-এর `.env` ফাইলে থাকে।

## ফিচার
- বাংলা-প্রথম AI chat
- সাম্প্রতিক কথোপকথন একই সেশনে পাঠানো
- ব্যবহারকারী নিজে যোগ/মুছতে পারে এমন local memory
- Backend-এ API key রাখা
- Basic request rate limit ও Helmet security headers
- Mobile-friendly web UI

## প্রয়োজন
- Android + Termux
- Internet
- Google AI Studio API key
- Node.js 20 বা তার পরের LTS সংস্করণ

## Termux-এ ইনস্টল

```bash
pkg update && pkg upgrade -y
pkg install nodejs-lts nano -y
node -v
npm -v
```

ZIP extract করে project folder-এ ঢুকুন। উদাহরণ:

```bash
cd ~/storage/downloads
unzip alif-ai-agent.zip
cd alif-ai-agent
npm install
cp .env.example .env
nano .env
```

`.env` ফাইলে `GEMINI_API_KEY=`-এর পরে নিজের API key বসান। key কাউকে পাঠাবেন না এবং public GitHub repository-তে দেবেন না। Save: `CTRL+O`, Enter; Exit: `CTRL+X`.

## API key তৈরি
1. https://aistudio.google.com/apikey খুলুন।
2. Google account দিয়ে sign in করুন।
3. API key তৈরি করে কপি করুন।
4. `.env` ফাইলে key বসান।

API usage-এর free tier, model access ও limits পরিবর্তন হতে পারে। Google AI Studio-তে বর্তমান Usage/Limits দেখুন।

## চালু করা

```bash
npm start
```

Termux-এ একই ফোনে browser খুলুন:

`http://127.0.0.1:3000`

বন্ধ করতে Termux-এ `CTRL+C` চাপুন।

## সমস্যা হলে
- `API key সেট করা হয়নি`: `.env` ফাইলে key আছে কি না দেখুন।
- `API key invalid`: AI Studio থেকে নতুন key তৈরি করে `.env` আপডেট করুন।
- `model not found`: `.env`-এর `GEMINI_MODEL`-এ আপনার API key-তে উপলভ্য model ID বসান।
- `npm install` error: `node -v` দিয়ে Node version পরীক্ষা করুন; Node 20+ ব্যবহার করুন।
- `EACCES`: shared storage-এর ভিতরে npm install না করে Termux home (`~/`) folder-এ project রাখুন।

## নিরাপত্তা
- `.env` কখনো শেয়ার করবেন না।
- API key chat message, screenshot বা GitHub-এ দেবেন না।
- Free tier-এও rate limit ও usage restriction থাকতে পারে; billing চালু করার আগে অভিভাবকের সঙ্গে আলোচনা করুন।
- এই starter project ফোনের ফাইল, SMS, contacts বা অন্য অ্যাপ নিজে থেকে পড়তে/নিয়ন্ত্রণ করতে পারে না।
- Memory local `data/memory.json` ফাইলে থাকে। এটি sensitive তথ্যের জন্য নয়।

## বর্তমান সীমাবদ্ধতা
এটি API-ভিত্তিক AI Agent starter, নিজস্ব model training নয়। Web search, voice, Android system actions, cloud sync এবং autonomous tool execution এখনো যুক্ত করা হয়নি। পরের সংস্করণে নিরাপদ অনুমতি-ভিত্তিক tools যোগ করা যাবে।

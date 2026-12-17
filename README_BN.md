# Short Video Agent v1.0 — বাংলা নির্দেশিকা

এটি একটি Offline-first Short Video Production Office।

## চালানো
1. ZIP extract করুন।
2. PWA/offline cache-এর জন্য HTTP server চালান: `npx serve .`
3. Browser-এ local URL খুলুন। Android Chrome-এ HTTPS hosting থেকে খুলে Install app ব্যবহার করুন।

## Android APK
Node.js LTS, Android Studio ও Android SDK ইনস্টল করুন। এরপর:
```bash
npm install
npm run prepare:web
npm run android:add
npm run android:sync
npm run android:open
```
Android Studio-তে Gradle sync করে Build > Build APK(s) নির্বাচন করুন। প্রথমবার Capacitor native Android project তৈরি হবে।

## মডিউল
Dashboard, AI Manager, Production workspace, Team, Planner, Approvals, Reports, Memory, History, Settings এবং Backup/Restore।

## Owner authority
Major plan approval ছাড়া শুরু হয় না। Final work approval রাখা হয়েছে। এই সংস্করণে external publishing connector নেই; কোনো public publish action চালানো হয় না।

## AI সীমাবদ্ধতা
Planner স্থানীয় নিয়মভিত্তিক। Gemini বা অন্য AI provider-এর transport এখনো সংযুক্ত নয়। কোনো API key source code-এ নেই এবং local template-কে AI output বলা হয় না।

## ডেটা
LocalStorage-এ ডেটা থাকে। নিয়মিত JSON backup নিন। Sensitive তথ্য সংরক্ষণের আগে অনুমতি নিন।

## Testing
`tests/test-cases.md` অনুসারে manual test করুন।

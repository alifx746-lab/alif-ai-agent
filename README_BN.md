# NEXORA AI — Connector Hub
এটি Google Colab, GitHub ও Google Drive সংযুক্ত করার জন্য মোবাইল-ফ্রেন্ডলি App।

## অন্তর্ভুক্ত
- Connector Dashboard ও Permission Selection
- Existing Render Backend দিয়ে OAuth Sign-in শুরু করার ব্যবস্থা
- App-এর ভিতরে Gemini API Key যোগ ও Test
- Gemini AI Assistant
- Backend URL Settings ও Health Check
- Activity History এবং Android Capacitor build support

## Backend প্রয়োজন
প্রতিটি Connector-এর জন্য POST /api/connectors/{colab|github|drive}/start endpoint প্রয়োজন। Request: {permissions, return_url}; response: {auth_url}। Backend-এ OAuth state/PKCE validation, token encryption, status ও disconnect endpoint তৈরি না হওয়া পর্যন্ত বাস্তব OAuth connection সম্পন্ন হবে না। App ভুয়া Connected status দেখায় না।

## Gemini API Key
Settings থেকে Key লিখে Save API Key চাপুন। এরপর Test Connection দিয়ে পরীক্ষা করুন। চাইলে শুধু নিজের ডিভাইসের app storage-এ save করতে পারবেন। Browser storage encrypted নয়; shared device-এ save করবেন না। API Key GitHub-এ commit করবেন না।

## Android
npm install
npm run prepare:web
npm run android:add
npm run android:sync
npm run android:open

Created by Mahmudul Hasan Alif.

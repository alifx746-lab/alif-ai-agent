# Alif AI Agent — বাংলা AI Assistant

Alif AI Agent হলো একটি বাংলা-প্রথম AI assistant starter। এতে chat, user-managed memory, task list ও AI planner আছে। AI response-এর জন্য Google Gemini API ব্যবহার হয়।

## ফিচার
- বাংলা AI chat এবং সাম্প্রতিক কথোপকথনের context
- Memory note যোগ/মুছে ফেলা
- Task Manager: কাজ যোগ, সম্পন্ন/অসম্পন্ন এবং মুছে ফেলা
- AI Planner: লক্ষ্য থেকে ধাপে ধাপে পরিকল্পনা
- Mobile-friendly web interface
- Android WebView wrapper project
- GitHub Actions Node.js test ও Android APK build workflow

## গুরুত্বপূর্ণ স্থাপত্য
- Node.js/Express backend আলাদাভাবে host করতে হবে।
- Gemini API key শুধু backend-এর .env বা hosting provider-এর secret-এ থাকবে।
- Android APK হলো WebView client; APK একা backend বা AI model চালায় না।
- Android build-এর জন্য GitHub repository-তে Actions enabled থাকতে হবে এবং BACKEND_URL variable/secret-এ deployed backend-এর HTTPS URL দিতে হবে।

## Backend চালানো
Node.js 20+ প্রয়োজন।

```bash
npm install
cp .env.example .env
```

.env ফাইলে GEMINI_API_KEY, GEMINI_MODEL, PORT ও HOST সেট করুন। API key কখনো GitHub-এ commit করবেন না।

```bash
npm start
```

Browser-এ http://localhost:3000 খুলুন। Public hosting-এ deploy করলে HTTPS ব্যবহার করুন। Hosting platform-এ GEMINI_API_KEY environment variable হিসেবে সেট করুন।

## API endpoints
| Method | Endpoint | কাজ |
|---|---|---|
| GET | /api/status | Server ও AI config status |
| POST | /api/chat | AI chat |
| GET/POST | /api/memory | Memory list / add |
| DELETE | /api/memory/:id | Memory delete |
| GET/POST | /api/tasks | Task list / add |
| PATCH | /api/tasks/:id | Task update |
| DELETE | /api/tasks/:id | Task delete |
| POST | /api/plan | AI plan তৈরি |

## Android APK তৈরি
1. Backend HTTPS URL deploy করুন।
2. GitHub repository → Settings → Secrets and variables → Actions খুলুন।
3. Repository variable BACKEND_URL তৈরি করে backend URL দিন।
4. Actions tab → Build Android APK → Run workflow চাপুন।
5. Workflow শেষ হলে Artifacts থেকে alif-ai-agent-debug-apk ডাউনলোড করুন।

BACKEND_URL না দিলে build placeholder URL দিয়ে সফল হতে পারে, কিন্তু APK বাস্তব backend-এ সংযোগ করবে না।

## নিরাপত্তা ও সীমাবদ্ধতা
- API key, password, OTP বা private token frontend/APK-তে রাখবেন না।
- .env এবং data files Git ignore করা আছে।
- Memory ও Task JSON file-এ server disk-এ থাকে; ephemeral hosting-এ restart/deploy হলে data হারাতে পারে। Production-এ persistent storage/database দরকার।
- Planner কেবল পরিকল্পনা তৈরি করে; নিজে থেকে social media-তে পোস্ট বা ফোনের অন্য অ্যাপ নিয়ন্ত্রণ করে না।
- Android wrapper শুধু hosted web app দেখায়; native device automation এখনো যুক্ত নয়।
- Gemini model availability ও quota বদলাতে পারে। API error হলে hosting logs এবং provider-এর বর্তমান model list পরীক্ষা করুন।

## Tests
```bash
npm test
```
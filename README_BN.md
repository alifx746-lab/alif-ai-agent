# NEXORA AI Training Agent

NEXORA-এর নিজস্ব বাংলা AI Model প্রশিক্ষণ পরিচালনার জন্য Gemini-powered backend ভিত্তি।

## বর্তমান অবস্থা
- নিরাপদ backend foundation ও health endpoint
- সার্ভার-সাইড Gemini API adapter
- Colab Training Bridge এখনো সংযুক্ত নয়
- কোনো unrestricted shell/Python execution endpoint নেই
- Colab, Drive, PostgreSQL ও Qdrant যুক্ত করার আগে আলাদা অনুমতি ও credentials লাগবে

## চালু করার নিয়ম
1. `.env.example` কপি করে `.env` তৈরি করো।
2. `GEMINI_API_KEY` এবং শক্তিশালী `NEXORA_API_TOKEN` সেট করো।
3. `npm install` এবং `npm start` চালাও।

## API
- `GET /health`
- `POST /api/chat`
- `GET /api/training/status`

Health ছাড়া বাকি API-তে Bearer token লাগবে। কোনো API key বা password GitHub-এ আপলোড করবে না।

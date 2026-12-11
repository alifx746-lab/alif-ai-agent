import express from "express";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import { GoogleGenAI } from "@google/genai";
const app=express();
app.disable("x-powered-by"); app.use(helmet({contentSecurityPolicy:false})); app.use(express.json({limit:"24kb"}));
app.use("/api",rateLimit({windowMs:60000,limit:25})); app.use(express.static("public"));
const key=process.env.GEMINI_API_KEY; const model=process.env.GEMINI_MODEL||"gemini-3.5-flash-lite";
const ai=key?new GoogleGenAI({apiKey:key}):null;
app.get("/api/status",(_req,res)=>res.json({ok:true,configured:Boolean(ai),app:"NEXORA AI",model}));
app.post("/api/chat",async(req,res)=>{
 const message=typeof req.body?.message==="string"?req.body.message.trim().slice(0,5000):"";
 const history=Array.isArray(req.body?.history)?req.body.history.slice(-8):[];
 if(!message)return res.status(400).json({error:"বার্তা লিখুন।"});
 if(!ai)return res.status(503).json({error:"সার্ভারে Gemini API key সেট করা নেই।"});
 try{const contents=[...history.filter(x=>x&&["user","model"].includes(x.role)&&typeof x.text==="string").map(x=>({role:x.role,parts:[{text:x.text.slice(0,3000)}]})),{role:"user",parts:[{text:message}]}];
 const out=await ai.models.generateContent({model,contents,config:{systemInstruction:"তুমি NEXORA AI, বাংলা-প্রথম ব্যক্তিগত AI সহকারী। সহজ, সংক্ষিপ্ত, বয়স-উপযোগী বাংলায় উত্তর দাও। ফোনে কোনো কাজ করা হয়েছে বলে দাবি করবে না; ফোনের কাজ Android অ্যাপ আলাদাভাবে করবে। পাসওয়ার্ড, OTP বা API key চাইবে না। বিপজ্জনক নির্দেশনা দেবে না।"}});
 res.json({reply:out.text||"উত্তর পাওয়া যায়নি।"});
 }catch(e){console.error("Gemini error",e?.message);res.status(502).json({error:"AI সার্ভার এখন উত্তর দিতে পারছে না। পরে আবার চেষ্টা করো।"});}
});
const port=Number(process.env.PORT||3000);app.listen(port,"0.0.0.0",()=>console.log("NEXORA AI backend listening",port));

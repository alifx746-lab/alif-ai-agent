import express from "express";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import { GoogleGenAI } from "@google/genai";

const app=express();
app.disable("x-powered-by");
app.use(helmet({contentSecurityPolicy:false}));
app.use(express.json({limit:"24kb"}));
app.use("/api",rateLimit({windowMs:60000,limit:25}));
app.use(express.static("public"));

const key=process.env.GEMINI_API_KEY;
const model=process.env.GEMINI_MODEL||"gemini-3.8-flash";
const ai=key?new GoogleGenAI({apiKey:key}):null;
const SYSTEM="তুমি NEXORA AI, বাংলা-প্রথম ব্যক্তিগত AI সহকারী। সহজ, সংক্ষিপ্ত, বয়স-উপযোগী বাংলায় উত্তর দাও। ফোনে কোনো কাজ করা হয়েছে বলে দাবি করবে না; ফোনের কাজ Android অ্যাপ আলাদাভাবে করবে। পাসওয়ার্ড, OTP বা API key চাইবে না। বিপজ্জনক নির্দেশনা দেবে না। বর্তমান তথ্য নিশ্চিত না হলে তা স্পষ্ট বলবে।";

app.get("/api/status",(_req,res)=>res.json({ok:true,configured:Boolean(ai),app:"NEXORA AI",model,features:{chat:true,webSearch:Boolean(ai),weather:Boolean(ai)}}));

function extractSources(response){
 const meta=response.candidates?.[0]?.groundingMetadata||{};
 const sources=(meta.groundingChunks||[]).map(x=>x.web).filter(x=>x?.uri).map(x=>({title:String(x.title||"তথ্যসূত্র").slice(0,180),url:x.uri}));
 const suggestions=(meta.webSearchQueries||[]).slice(0,4).map(q=>String(q).slice(0,120));
 return {sources:[...new Map(sources.map(s=>[s.url,s])).values()].slice(0,6),suggestions};
}
async function groundedAnswer(question,kind="search"){
 if(!ai)throw Object.assign(new Error("সার্ভারে Gemini API key সেট করা নেই।"),{status:503});
 const prompt=kind==="weather"
  ? "বাংলাদেশের উল্লেখ করা এলাকার বর্তমান আবহাওয়া ও পরবর্তী ২৪ ঘণ্টার পূর্বাভাস ওয়েবে খুঁজে বাংলায় সংক্ষেপে জানাও। তাপমাত্রা °C, বৃষ্টির সম্ভাবনা, বাতাস ও বজ্রঝড়ের সতর্কতা থাকলে উল্লেখ করো। তথ্যের সময় ও অনিশ্চয়তা স্পষ্ট করো। এলাকা না থাকলে আগে এলাকা জানতে চাও। ব্যবহারকারীর প্রশ্ন: "+question
  : "ওয়েবে সাম্প্রতিক ও নির্ভরযোগ্য তথ্য খুঁজে বাংলায় সারাংশ দাও। গুরুত্বপূর্ণ তথ্যের পাশে সূত্রের নাম/তারিখ উল্লেখ করো; অনিশ্চিত তথ্যকে নিশ্চিত বলো না। ব্যবহারকারীর প্রশ্ন: "+question;
 const response=await ai.models.generateContent({model,contents:prompt,config:{systemInstruction:SYSTEM,tools:[{googleSearch:{}}]}});
 return {reply:response.text||"বিশ্বস্ত সার্চ ফল পাওয়া যায়নি।",...extractSources(response)};
}

app.post("/api/chat",async(req,res)=>{
 const message=typeof req.body?.message==="string"?req.body.message.trim().slice(0,5000):"";
 const history=Array.isArray(req.body?.history)?req.body.history.slice(-8):[];
 if(!message)return res.status(400).json({error:"বার্তা লিখুন।"});
 if(!ai)return res.status(503).json({error:"সার্ভারে Gemini API key সেট করা নেই।"});
 try{
  const contents=[...history.filter(x=>x&&["user","model"].includes(x.role)&&typeof x.text==="string").map(x=>({role:x.role,parts:[{text:x.text.slice(0,3000)}]})),{role:"user",parts:[{text:message}]}];
  const out=await ai.models.generateContent({model,contents,config:{systemInstruction:SYSTEM}});
  res.json({reply:out.text||"উত্তর পাওয়া যায়নি।"});
 }catch(e){console.error("Gemini chat error",e?.message);res.status(502).json({error:"AI সার্ভার এখন উত্তর দিতে পারছে না। পরে আবার চেষ্টা করো।"});}
});

app.post("/api/search",async(req,res)=>{
 const q=typeof req.body?.query==="string"?req.body.query.trim().slice(0,700):"";
 if(!q)return res.status(400).json({error:"কী খুঁজতে হবে লিখুন।"});
 try{res.json(await groundedAnswer(q,"search"));}
 catch(e){console.error("Grounded search error",e?.message);res.status(e.status||502).json({error:"ইন্টারনেট সার্চ এখন সম্পন্ন করা যায়নি। API key, model access ও সার্ভার লগ পরীক্ষা করুন।"});}
});

app.post("/api/weather",async(req,res)=>{
 const location=typeof req.body?.location==="string"?req.body.location.trim().slice(0,120):"";
 if(!location)return res.status(400).json({error:"আবহাওয়ার জন্য শহর বা এলাকার নাম লিখুন।"});
 try{res.json(await groundedAnswer(location,"weather"));}
 catch(e){console.error("Weather search error",e?.message);res.status(e.status||502).json({error:"বর্তমান আবহাওয়ার তথ্য পাওয়া যায়নি। পরে আবার চেষ্টা করুন।"});}
});

const port=Number(process.env.PORT||3000);
app.listen(port,"0.0.0.0",()=>console.log("NEXORA AI backend listening",port));

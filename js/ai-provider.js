// Google Gemini REST adapter. The key is stored only in this app's local device storage.
const CONFIG_KEY='sva_gemini_config';
// Gemini 2.5 aliases were retired on 2026-12-01; keep their UI choices but route to supported replacements.
const MODEL_ALIASES={
 'gemini-2.5-flash':'gemini-3.5-flash-lite',
 'gemini-2.5-pro':'gemini-3.8-flash'
};
export function resolveGeminiModel(model='gemini-2.5-flash'){const selected=String(model||'gemini-2.5-flash').trim();return MODEL_ALIASES[selected]||selected}
export function getGeminiConfig(){try{return JSON.parse(localStorage.getItem(CONFIG_KEY)||'{}')}catch{return {}}}
export function saveGeminiConfig({apiKey,model='gemini-2.5-flash'}){const value={provider:'google',model:String(model||'gemini-2.5-flash').trim(),apiKey:String(apiKey||'').trim()};if(!value.apiKey)throw new Error('Gemini API Key দিন।');localStorage.setItem(CONFIG_KEY,JSON.stringify(value));return value}
export function clearGeminiConfig(){localStorage.removeItem(CONFIG_KEY)}
export class AIProvider{
 constructor({provider='google',model='gemini-2.5-flash',apiKey=''}={}){this.provider=provider;this.model=model;this.apiKey=apiKey}
 getConfigured(){return this.provider==='google'&&Boolean(this.model&&this.apiKey)}
 async generate(prompt,{systemInstruction=''}={}){
  if(!this.getConfigured())return{ok:false,message:'Settings থেকে Gemini API Key সংরক্ষণ করুন।'};
  const actualModel=resolveGeminiModel(this.model);
  try{
   const body={contents:[{role:'user',parts:[{text:String(prompt)}]}],generationConfig:{temperature:0.7,maxOutputTokens:2048}};
   if(systemInstruction)body.systemInstruction={parts:[{text:systemInstruction}]};
   const response=await fetch('https://generativelanguage.googleapis.com/v1beta/models/'+encodeURIComponent(actualModel)+':generateContent?key='+encodeURIComponent(this.apiKey),{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)});
   const data=await response.json().catch(()=>({}));
   if(!response.ok)return{ok:false,message:data?.error?.message||'Gemini request failed (HTTP '+response.status+')',model:actualModel};
   const output=data?.candidates?.[0]?.content?.parts?.map(p=>p.text||'').join('').trim();
   return output?{ok:true,text:output,usage:data.usageMetadata||null,model:actualModel}:{ok:false,message:'Gemini কোনো text response দেয়নি।',model:actualModel};
  }catch(error){return{ok:false,message:error.message||'Network request failed',model:actualModel}}
 }
 async test(){if(!this.getConfigured())return{ok:false,message:'API Key এবং Model দিন।'};const result=await this.generate('Reply with exactly: GEMINI_CONNECTION_OK');return result.ok?{ok:true,message:'Gemini API connection successful.',reply:result.text,model:result.model}:result}
}

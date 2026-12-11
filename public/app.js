const $=s=>document.querySelector(s),chat=$("#chat"),history=[];
function bubble(t,c){let d=document.createElement("div");d.className="bubble "+c;d.textContent=t;chat.append(d);chat.scrollTop=chat.scrollHeight}
const appAliases={
 youtube:["youtube","you tube","ইউটিউব"],
 facebook:["facebook","ফেসবুক"],
 whatsapp:["whatsapp","হোয়াটসঅ্যাপ","হোয়াটসঅ্যাপ"],
 instagram:["instagram","ইনস্টাগ্রাম"],
 telegram:["telegram","টেলিগ্রাম"],
 tiktok:["tiktok","tik tok","টিকটক"],
 gmail:["gmail","জিমেইল"],
 chrome:["chrome","ক্রোম"]
};
function detectOpenApp(text){
 const s=text.toLowerCase().replace(/[!?.,।]/g," ").replace(/\\s+/g," ").trim();
 const openWords=["open","launch","start","খোলো","খুলে দাও","খুলুন","ওপেন কর","ওপেন করুন","চালু কর","চালু করুন","খুলে দাও"];
 if(!openWords.some(w=>s.includes(w)))return null;
 for(const [app,names] of Object.entries(appAliases)){
  if(names.some(n=>s.includes(n)))return app;
 }
 return "unknown";
}
async function send(text){
 const action=detectOpenApp(text);
 if(action&&window.Nexora){
  if(action==="unknown"){bubble("কোন অ্যাপটি খুলতে বলছো তা বুঝতে পারিনি। YouTube, Facebook, WhatsApp, Instagram, Telegram, TikTok, Gmail বা Chrome বলো।","assistant");return;}
  bubble(text,"user");
  $("#status").textContent="অ্যাপ খোলার চেষ্টা করছি…";
  try{Nexora.openApp(action);$("#status").textContent="অ্যাপ খোলার কমান্ড পাঠানো হয়েছে";}catch(e){$("#status").textContent="অ্যাপ খোলা যায়নি";}
  return;
 }
 bubble(text,"user");history.push({role:"user",text});
 try{let r=await fetch("/api/chat",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({message:text,history:history.slice(-8,-1)})});let d=await r.json();if(!r.ok)throw Error(d.error||"সমস্যা হয়েছে");bubble(d.reply,"assistant");history.push({role:"model",text:d.reply});if(window.Nexora&&d.reply)Nexora.speak(d.reply);}catch(e){bubble(e.message,"assistant error")}
}
$("#form").addEventListener("submit",e=>{e.preventDefault();let t=$("#msg").value.trim();if(t){$("#msg").value="";send(t)}});
$("#mic").onclick=()=>{if(window.Nexora)Nexora.listen();else $("#status").textContent="ভয়েসের জন্য Android অ্যাপ ব্যবহার করো"};
window.nexoraVoiceResult=t=>{$("#msg").value=t;$("#form").requestSubmit()};
document.querySelectorAll("[data-app]").forEach(b=>b.onclick=()=>window.Nexora?Nexora.openApp(b.dataset.app):($("#status").textContent="Android অ্যাপে এই সুবিধা পাওয়া যাবে"));
fetch("/api/status").then(r=>r.json()).then(d=>$("#state").textContent=d.configured?"AI অনলাইন":"API Key প্রয়োজন").catch(()=>$("#state").textContent="সার্ভার অফলাইন");

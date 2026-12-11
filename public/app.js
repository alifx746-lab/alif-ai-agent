const $=s=>document.querySelector(s),chat=$("#chat"),history=[];
function bubble(t,c){let d=document.createElement("div");d.className="bubble "+c;d.textContent=t;chat.append(d);chat.scrollTop=chat.scrollHeight;return d}
function addResearchExtras(data){
 if(data.sources?.length){const wrap=document.createElement("div");wrap.className="source-list";const h=document.createElement("strong");h.textContent="তথ্যসূত্র";wrap.append(h);for(const src of data.sources){const a=document.createElement("a");a.href=src.url;a.target="_blank";a.rel="noopener noreferrer";a.textContent=src.title||"ওয়েবসাইট";wrap.append(a)}chat.append(wrap)}
 if(data.suggestions?.length){const wrap=document.createElement("div");wrap.className="suggestions";for(const q of data.suggestions){const b=document.createElement("button");b.type="button";b.textContent=q;b.onclick=()=>send(q,"search");wrap.append(b)}chat.append(wrap)}
 chat.scrollTop=chat.scrollHeight;
}
function detectDeviceAction(text){
 const s=text.toLowerCase().trim();
 const rules=[
 ["wifi",/(?:open|show)\s+(?:wi-?fi|wireless)\s+settings|(?:ওয়াইফাই|ওয়াইফাই|wifi)\s*(?:সেটিংস)?\s*(?:খোলো|খুলে দাও|দেখাও)|ইন্টারনেট সেটিংস খোলো/i],
 ["bluetooth",/(?:open|show)\s+bluetooth\s+settings|ব্লুটুথ\s*(?:সেটিংস)?\s*(?:খোলো|খুলে দাও|দেখাও)/i],
 ["location",/(?:open|show)\s+location\s+settings|লোকেশন\s*(?:সেটিংস)?\s*(?:খোলো|খুলে দাও|দেখাও)/i],
 ["display",/(?:open|show)\s+display\s+settings|ডিসপ্লে\s*(?:সেটিংস)?\s*(?:খোলো|খুলে দাও|দেখাও)/i],
 ["sound",/(?:open|show)\s+sound\s+settings|সাউন্ড\s*(?:সেটিংস)?\s*(?:খোলো|খুলে দাও|দেখাও)/i],
 ["battery",/(?:open|show)\s+battery\s+settings|ব্যাটারি\s*(?:সেটিংস)?\s*(?:খোলো|খুলে দাও|দেখাও)/i],
 ["apps",/(?:open|show)\s+(?:installed\s+)?apps?\s+settings|অ্যাপস?\s*(?:সেটিংস)?\s*(?:খোলো|খুলে দাও|দেখাও)/i],
 ["settings",/(?:open|show)\s+(?:phone\s+)?settings|সেটিংস\s*(?:খোলো|খুলে দাও|দেখাও)|ফোনের সেটিংস খোলো/i],
 ["camera",/(?:open|launch)\s+camera|ক্যামেরা\s*(?:খোলো|খুলে দাও|চালু করো)/i],
 ["dialer",/(?:open|launch)\s+(?:phone|dialer)|ফোন\s*(?:খোলো|খুলে দাও)|ডায়ালার\s*(?:খোলো|খুলে দাও)/i],
 ["sms",/(?:open|compose)\s+(?:sms|messages?)|মেসেজ\s*(?:লিখতে|খুলতে)?\s*(?:খোলো|খুলে দাও)?|এসএমএস খোলো/i],
 ["alarm",/(?:set|open)\s+alarm|(?:open|show)\s+(?:the\s+)?alarms?(?:\s+settings)?|অ্যালার্ম.*(?:দাও|সেট করো|সেট করার|সেটিংস|খোলো|খুলে দাও|দেখাও|যাও)|ঘড়ির অ্যালার্ম/i],
 ["calendar",/(?:open|create)\s+calendar|ক্যালেন্ডার\s*(?:খোলো|ইভেন্ট তৈরি করো)/i],
 ["maps",/(?:open|navigate|directions)\s+(?:maps|map)|ম্যাপ\s*(?:খোলো|দেখাও)|নেভিগেশন/i],
 ["youtube:",/(?:youtube|ইউটিউব)\s+(?:এ\s*)?(?:ভিডিও|video)\s+(.+?)\s*(?:চালাও|খোলো|দেখাও)?$/i],
 ["maps:",/(?:ম্যাপে|ম্যাপ দিয়ে|navigate to|directions to)\s+(.+?)$/i],
 ["share",/(?:share|broadcast)\s+.*|শেয়ার করো|ভয়েস ব্রডকাস্ট/i]
 ];
 for(const [action,re] of rules){const m=s.match(re);if(m)return (action==="youtube:"||action==="maps:")?action+(m[1]||"").trim():action;}
 return null;
}
function detectLiveQuery(text){
 const s=text.toLowerCase();
 if(/আবহাওয়া|আবহাওয়া|weather|বৃষ্টির পূর্বাভাস|তাপমাত্রা কত/.test(s))return "weather";
 if(/ইন্টারনেটে|ইন্টারনেট থেকে|ওয়েবে|ওয়েবে|সার্চ কর|খুঁজে (?:দাও|বের কর)|latest|সাম্প্রতিক খবর|বর্তমান খবর/.test(s))return "search";
 return null;
}
function detectOpenApp(text){
 let s=text.toLowerCase().trim().replace(/[!?.,।]/g," ");
 const patterns=[/^(?:please\s+)?(?:open|launch|start)\s+(.+?)\s*$/i,/^(.+?)\s+(?:open|launch|start)\s*(?:করো|করুন|খোলো|খুলে দাও)?$/i,/^(?:ওপেন করো|ওপেন করুন|খোলো|খুলে দাও|চালু করো|চালু করুন)\s*(.+?)$/i,/^(.+?)\s*(?:খোলো|খুলে দাও|চালু করো|চালু করুন|ওপেন করো|ওপেন করুন)$/i];
 for(const p of patterns){const m=s.match(p);if(m&&m[1])return m[1].trim()}return null;
}
async function send(text,forced=null){
 const action=detectDeviceAction(text);
 if(action&&window.Nexora){bubble(text,"user");$("#status").textContent="ফোনের প্রয়োজনীয় পেজ খুলছি…";try{Nexora.deviceAction(action);$("#status").textContent="অনুরোধ পাঠানো হয়েছে"}catch(e){$("#status").textContent="কাজটি করা যায়নি"}return}
 const target=detectOpenApp(text);
 if(target&&window.Nexora){bubble(text,"user");$("#status").textContent="‘"+target+"’ অ্যাপ খুঁজছি…";try{Nexora.openApp(target);$("#status").textContent="অ্যাপ খোঁজার অনুরোধ পাঠানো হয়েছে"}catch(e){$("#status").textContent="অ্যাপ খোলা যায়নি"}return}
 const live=forced||detectLiveQuery(text);
 bubble(text,"user");$("#status").textContent=live==="weather"?"বর্তমান আবহাওয়া খুঁজছি…":live==="search"?"ইন্টারনেটে খুঁজছি…":"AI উত্তর তৈরি করছে…";
 try{
  let endpoint=live==="weather"?"/api/weather":live==="search"?"/api/search":"/api/chat";
  let body=live==="weather"?{location:text.replace(/.*(?:আবহাওয়া|আবহাওয়া|weather)(?:\s*(?:জানাও|বলো|কেমন|দেখাও))?/i,"").trim()||"Gazipur, Bangladesh"}:live==="search"?{query:text}:{message:text,history:history.slice(-8)};
  if(!live)history.push({role:"user",text});
  let r=await fetch(endpoint,{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify(body)});
  let d=await r.json();if(!r.ok)throw Error(d.error||"সমস্যা হয়েছে");
  bubble(d.reply,"assistant");if(live)addResearchExtras(d);else history.push({role:"model",text:d.reply});
  if(window.Nexora&&d.reply)Nexora.speak(d.reply);$("#status").textContent="প্রস্তুত";
 }catch(e){bubble(e.message,"assistant error");$("#status").textContent="অনুরোধ সম্পন্ন হয়নি"}
}
$("#form").addEventListener("submit",e=>{e.preventDefault();let t=$("#msg").value.trim();if(t){$("#msg").value="";send(t)}});
$("#mic").onclick=()=>{if(window.Nexora)Nexora.listen();else $("#status").textContent="ভয়েসের জন্য Android অ্যাপ ব্যবহার করো"};
window.nexoraVoiceResult=t=>{$("#msg").value=t;$("#form").requestSubmit()};
document.querySelectorAll("[data-app]").forEach(b=>b.onclick=()=>window.Nexora?Nexora.openApp(b.dataset.app):($("#status").textContent="Android অ্যাপে এই সুবিধা পাওয়া যাবে"));
async function checkBackendStatus(){
 const state=$("#state");
 for(let attempt=1;attempt<=3;attempt++){
  const controller=new AbortController();
  const timeout=setTimeout(()=>controller.abort(),12000);
  try{
   state.textContent=attempt===1?"সার্ভারে সংযোগ করছি…":"সার্ভার জাগানোর চেষ্টা "+attempt+"/3…";
   const response=await fetch("/api/status",{cache:"no-store",signal:controller.signal});
   if(!response.ok)throw new Error("HTTP "+response.status);
   const data=await response.json();
   state.textContent=data.configured?"AI অনলাইন": "API Key প্রয়োজন";
   return;
  }catch(error){
   if(attempt===3){state.textContent="সার্ভারে সংযোগ নেই";state.title="ইন্টারনেট বা Render সার্ভার পরীক্ষা করুন";}
  }finally{clearTimeout(timeout);}
  await new Promise(resolve=>setTimeout(resolve,4000));
 }
}
checkBackendStatus();

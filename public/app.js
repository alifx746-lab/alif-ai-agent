
let wakeEnabled=false;

function getNotificationItems(){
 if(!window.Nexora)return null;
 if(!Nexora.hasNotificationAccess()){bubble("নোটিফিকেশন পড়তে Android-এর Notification Access অনুমতি লাগবে। সেটিংসে NEXORA AI চালু করো।","assistant");Nexora.openNotificationAccess();return null}
 try{return JSON.parse(Nexora.readNotifications()||"[]")}catch(e){return []}
}
async function runSmartBriefing(){
 const items=getNotificationItems();if(!items||!items.length){if(items)bubble("সারাংশ করার মতো নোটিফিকেশন নেই।","assistant");return}
 if(!window.confirm("সাম্প্রতিক নোটিফিকেশনের লেখা AI সারাংশ তৈরির জন্য NEXORA সার্ভারে পাঠানো হবে। এগোবে?"))return;
 try{const r=await fetch("/api/briefing",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({notifications:items.slice(0,8)})});const d=await r.json();if(!r.ok)throw Error(d.error||"সারাংশ তৈরি হয়নি");bubble("Smart Briefing:\n"+d.reply,"assistant");if(window.Nexora)Nexora.speak(d.reply)}catch(e){bubble(e.message,"assistant error")}
}
async function editNexoraImage(file,prompt){
 if(!file||!prompt)return;
 if(!/^image\/(jpeg|png|webp)$/.test(file.type)||file.size>7*1024*1024){bubble("সর্বোচ্চ ৭ MB-এর JPG, PNG বা WebP ছবি বেছে নাও।","assistant error");return}
 const reader=new FileReader();
 reader.onload=async()=>{try{const data=String(reader.result).split(",")[1]||"";const r=await fetch("/api/image-edit",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({mimeType:file.type,imageBase64:data,prompt})});const d=await r.json();if(!r.ok)throw Error(d.error||"ছবি সম্পাদনা হয়নি");const wrap=document.createElement("div");wrap.className="generated-image";const p=document.createElement("p");p.textContent=d.caption||"সম্পাদিত ছবি";const img=document.createElement("img");img.alt="NEXORA AI edited image";img.src="data:"+(d.mimeType||"image/png")+";base64,"+d.imageBase64;wrap.append(p,img);chat.append(wrap);chat.scrollTop=chat.scrollHeight}catch(e){bubble(e.message,"assistant error")}};
 reader.readAsDataURL(file);
}
function setReminderFromText(text){
 const digits=text.replace(/[০-৯]/g,d=>"০১২৩৪৫৬৭৮৯".indexOf(d));
 const tm=digits.match(/(\d{1,2})(?::(\d{2}))?\s*(am|pm|টা|টায়)?/i);
 if(!tm)return false;
 let hour=Number(tm[1]),minute=Number(tm[2]||0);
 if(hour<1||hour>12||minute>59)return false;
 const lower=digits.toLowerCase();
 if(/pm|বিকাল|সন্ধ্যা|রাত/.test(lower)&&hour<12)hour+=12;
 if(/am/.test(lower)&&hour===12)hour=0;
 const label=digits.replace(tm[0],"").replace(/সকাল|দুপুর|বিকাল|সন্ধ্যা|রাত|টায়|টা/g,"").replace(/^[\s:：—-]+|[\s:：—-]+$/g,"").trim()||"NEXORA Reminder";
 if(!window.Nexora){bubble("অ্যালার্ম সেট করতে Android অ্যাপ ব্যবহার করো।","assistant");return true}
 if(!window.confirm("Clock অ্যাপে "+String(hour).padStart(2,"0")+":"+String(minute).padStart(2,"0")+" অ্যালার্ম প্রস্তুত করব? Clock অ্যাপে গিয়ে Save করতে হবে."))return true;
 Nexora.setAlarm(hour,minute,label);
 const items=taskStore();items.push({title:label+" — অ্যালার্ম "+String(hour).padStart(2,"0")+":"+String(minute).padStart(2,"0"),done:false,createdAt:Date.now()});taskSave(items);
 bubble("Clock অ্যাপে অ্যালার্ম প্রস্তুত করা হচ্ছে। সেখানে Save চাপতে হবে।","assistant");return true;
}

function taskStore(){try{return JSON.parse(localStorage.getItem("nexora_tasks")||"[]")}catch(e){return []}}
function taskSave(items){localStorage.setItem("nexora_tasks",JSON.stringify(items))}
function showTasks(){
 const items=taskStore();
 const old=$("#taskPanel");if(old)old.remove();
 const panel=document.createElement("section");panel.id="taskPanel";panel.className="task-panel";
 const head=document.createElement("div");head.className="task-head";
 const title=document.createElement("strong");title.textContent="আমার টাস্ক";
 const add=document.createElement("button");add.type="button";add.textContent="+ নতুন টাস্ক";
 add.onclick=()=>{const value=window.prompt("নতুন টাস্কের নাম লিখো");if(value&&value.trim()){const all=taskStore();all.push({id:Date.now(),title:value.trim().slice(0,180),done:false,createdAt:Date.now()});taskSave(all);showTasks();}};
 head.append(title,add);panel.append(head);
 if(!items.length){const empty=document.createElement("p");empty.className="task-empty";empty.textContent="এখনো কোনো টাস্ক নেই। নতুন টাস্ক যোগ করো।";panel.append(empty);}
 items.forEach((item,index)=>{
  const row=document.createElement("div");row.className="task-row"+(item.done?" is-done":"");
  const done=document.createElement("button");done.type="button";done.className="task-done";done.textContent=item.done?"✓":"○";done.title="সম্পন্ন/অসম্পন্ন";
  done.onclick=()=>{const all=taskStore();if(all[index]){all[index].done=!all[index].done;taskSave(all);showTasks();}};
  const name=document.createElement("span");name.textContent=item.title;name.className="task-name";
  const del=document.createElement("button");del.type="button";del.className="task-delete";del.textContent="মুছুন";
  del.onclick=()=>{const all=taskStore();all.splice(index,1);taskSave(all);showTasks();};
  row.append(done,name,del);panel.append(row);
 });
 chat.append(panel);chat.scrollTop=chat.scrollHeight;
}
function readNexoraNotifications(){
 if(!window.Nexora)return;
 if(!Nexora.hasNotificationAccess()){bubble("নোটিফিকেশন পড়তে Android-এর Notification Access অনুমতি লাগবে। সেটিংসে NEXORA AI চালু করো।","assistant");Nexora.openNotificationAccess();return}
 try{const items=JSON.parse(Nexora.readNotifications()||"[]");if(!items.length){bubble("এখনো কোনো নতুন নোটিফিকেশন সংরক্ষিত নেই।","assistant");return}
  bubble("সাম্প্রতিক নোটিফিকেশন:\n"+items.slice(0,8).map((x,i)=>(i+1)+". "+(x.title||"নোটিফিকেশন")+" — "+(x.text||"")).join("\n"),"assistant");
 }catch(e){bubble("নোটিফিকেশন পড়া যায়নি।","assistant error")}
}
async function analyzeScreenFile(file){
 if(!file)return;
 if(!/^image\/(jpeg|png|webp)$/.test(file.type)||file.size>7*1024*1024){bubble("সর্বোচ্চ ৭ MB-এর JPG, PNG বা WebP স্ক্রিনশট বেছে নাও।","assistant error");return}
 const reader=new FileReader();
 reader.onload=async()=>{try{
  const data=String(reader.result).split(",")[1]||"";
  bubble("স্ক্রিনশট বিশ্লেষণ করছি…","assistant");
  const r=await fetch("/api/vision",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({mimeType:file.type,imageBase64:data,question:"এই স্ক্রিনশটে কী দেখা যাচ্ছে এবং ব্যবহারকারী কী জানতে চাইতে পারে তা বাংলায় বুঝিয়ে বলো।"})});
  const out=await r.json();if(!r.ok)throw Error(out.error||"বিশ্লেষণ ব্যর্থ");
  bubble(out.reply,"assistant");if(window.Nexora)Nexora.speak(out.reply);
 }catch(e){bubble(e.message,"assistant error")}};
 reader.readAsDataURL(file);
}
async function generateNexoraImage(prompt){
 const r=await fetch("/api/image",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({prompt})});
 const out=await r.json();if(!r.ok)throw Error(out.error||"ছবি তৈরি হয়নি");
 const wrap=document.createElement("div");wrap.className="generated-image";
 const caption=document.createElement("p");caption.textContent=out.caption||"তোমার তৈরি ছবি";
 const img=document.createElement("img");img.alt="NEXORA AI generated image";img.src="data:"+(out.mimeType||"image/png")+";base64,"+out.imageBase64;
 wrap.append(caption,img);chat.append(wrap);chat.scrollTop=chat.scrollHeight;
}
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
 const trimmed=text.trim();
 if(/^(?:(?:আমার )?(?:টাস্ক|কাজ)(?:গুলো|গুলি)?|টাস্ক লিস্ট)\s*(?:দেখাও|দেখতে চাই|লিস্ট দেখাও|খোলো)?$/i.test(trimmed)){bubble(text,"user");showTasks();return}

 const completeTask=trimmed.match(/^(?:টাস্ক|কাজ)\s*(\d+)\s*(?:সম্পন্ন|শেষ|done)$/i);
 if(completeTask){const items=taskStore(),n=Number(completeTask[1])-1;if(n>=0&&n<items.length){items[n].done=true;taskSave(items);bubble(text,"user");bubble("টাস্কটি সম্পন্ন হিসেবে চিহ্নিত হয়েছে।","assistant")}else bubble("ওই নম্বরের টাস্ক পাওয়া যায়নি।","assistant");return}
 const reminder=trimmed.match(/^(?:রিমাইন্ডার সেট করো|মনে করিয়ে দাও|অ্যালার্ম সেট করো)\s*[:：—-]?\s*(.+)$/i);
 if(reminder){bubble(text,"user");if(!setReminderFromText(reminder[1]))bubble("সময় বুঝতে পারিনি। উদাহরণ: মনে করিয়ে দাও রাত ৯টায় — পড়তে বসা","assistant error");return}
 const addTask=trimmed.match(/^(?:টাস্ক যোগ করো|টাস্ক যোগ|নতুন টাস্ক|কাজ যোগ করো|নতুন কাজ যোগ করো)\s*[:：—–-]?\s*(.+)$/i);
 if(addTask){const items=taskStore();items.push({id:Date.now(),title:addTask[1].slice(0,180),done:false,createdAt:Date.now()});taskSave(items);bubble(text,"user");bubble("টাস্ক যোগ হয়েছে: "+addTask[1],"assistant");return}
 if(/^(?:নোটিফিকেশন পড়ো|নোটিফিকেশন পড়ো|সাম্প্রতিক নোটিফিকেশন দেখাও)$/i.test(trimmed)){bubble(text,"user");readNexoraNotifications();return}
 const wa=trimmed.match(/^(?:whatsapp|হোয়াটসঅ্যাপ|হোয়াটসঅ্যাপ)(?:-এ| এ)?\s*(?:মেসেজ পাঠাও|message)\s*[:：-]?\s*(.+)$/i);
 if(wa){bubble(text,"user");if(window.confirm("WhatsApp খুলে এই বার্তাটি প্রস্তুত করব? পাঠানোর আগে WhatsApp-এ নিজে প্রাপক বেছে Send চাপতে হবে।")){Nexora.sendWhatsApp(wa[1]);bubble("WhatsApp-এ বার্তাটি প্রস্তুত করা হচ্ছে। প্রাপক বেছে নিয়ে নিজে Send চাপবে।","assistant")}else bubble("বার্তা পাঠানোর কাজ বাতিল হয়েছে।","assistant");return}
 const imagePrompt=trimmed.match(/^(?:ছবি তৈরি করো|একটি ছবি তৈরি করো|generate image)\s*[:：—–-]?\s*(.+)$/i);
 if(imagePrompt){bubble(text,"user");$("#status").textContent="ছবি তৈরি হচ্ছে…";try{await generateNexoraImage(imagePrompt[1]);$("#status").textContent="ছবি তৈরি সম্পন্ন"}catch(e){bubble(e.message,"assistant error");$("#status").textContent="ছবি তৈরি হয়নি"}return}
 if(/^(?:স্বাস্থ্য সহকারী|স্বাস্থ্য বিষয়ে|health)\s*[:：—–-]?/i.test(trimmed)){bubble(text,"user");$("#status").textContent="স্বাস্থ্য-তথ্য প্রস্তুত হচ্ছে…";try{const r=await fetch("/api/health",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({question:trimmed.replace(/^(?:স্বাস্থ্য সহকারী|স্বাস্থ্য বিষয়ে|health)\s*[:：—–-]?/i,"")||trimmed})});const d=await r.json();if(!r.ok)throw Error(d.error||"উত্তর পাওয়া যায়নি");bubble(d.reply,"assistant");if(window.Nexora)Nexora.speak(d.reply);$("#status").textContent="প্রস্তুত"}catch(e){bubble(e.message,"assistant error")}return}
 if(/স্মার্ট হোম|smart home|লাইট অন|লাইট বন্ধ|ফ্যান অন|ফ্যান বন্ধ/i.test(trimmed)){bubble(text,"user");bubble("Smart Home নিয়ন্ত্রণের জন্য এখনো কোনো compatible hub বা device account যুক্ত করা হয়নি। সংযোগ তৈরি না হওয়া পর্যন্ত আমি ডিভাইস নিয়ন্ত্রণের দাবি করব না।","assistant");return}
 if(/wake mode বন্ধ/i.test(trimmed)&&window.Nexora){Nexora.stopWakeMode();wakeEnabled=false;return}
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
$("#mic").onclick=()=>{if(window.Nexora){$("#status").textContent="শুনছি… এখন বাংলায় বলো";Nexora.listen()}else $("#status").textContent="ভয়েসের জন্য Android অ্যাপ ব্যবহার করো"};
window.nexoraVoiceResult=t=>{$("#status").textContent="শোনা হয়েছে: "+t;$("#msg").value=t;$("#form").requestSubmit()};
window.nexoraVoiceStatus=t=>{$("#status").textContent=t||"ভয়েস প্রস্তুত"};
window.nexoraVoiceError=t=>{$("#status").textContent=t||"ভয়েস কাজ করেনি। আবার চেষ্টা করো";if(wakeEnabled){wakeEnabled=false;if(wakeButton)wakeButton.textContent="Wake Mode চালু";if(window.Nexora)Nexora.stopWakeMode();}};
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

const wakeButton=$("#wakeMode");
if(wakeButton)wakeButton.onclick=()=>{if(!window.Nexora)return;if(!wakeEnabled){Nexora.startWakeMode();wakeEnabled=true;wakeButton.textContent="Wake Mode বন্ধ";}else{Nexora.stopWakeMode();wakeEnabled=false;wakeButton.textContent="Wake Mode চালু";}};
window.nexoraWakeModeDenied=()=>{wakeEnabled=false;if(wakeButton)wakeButton.textContent="Wake Mode চালু";};
const notificationButton=$("#readNotifications");
if(notificationButton)notificationButton.onclick=readNexoraNotifications;
const briefingButton=$("#smartBriefing");if(briefingButton)briefingButton.onclick=runSmartBriefing;
const editButton=$("#editImageButton"),editInput=$("#editImageInput");
if(editButton&&editInput){editButton.onclick=()=>editInput.click();editInput.onchange=()=>{const file=editInput.files?.[0];const prompt=window.prompt("ছবিতে কী পরিবর্তন করতে চাও?");if(file&&prompt)editNexoraImage(file,prompt);editInput.value="";};}
const screenButton=$("#screenButton"),screenInput=$("#screenInput");
if(screenButton&&screenInput){screenButton.onclick=()=>screenInput.click();screenInput.onchange=()=>{const file=screenInput.files?.[0];analyzeScreenFile(file);screenInput.value="";};}

const taskButton=$("#showTasks");if(taskButton)taskButton.onclick=showTasks;

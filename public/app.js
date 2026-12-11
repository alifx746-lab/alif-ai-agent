const $=s=>document.querySelector(s),chat=$("#chat"),history=[];
function bubble(t,c){let d=document.createElement("div");d.className="bubble "+c;d.textContent=t;chat.append(d);chat.scrollTop=chat.scrollHeight}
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
  ["sms",/(?:open|compose)\s+(?:sms|messages?)|মেসেজ\s*(?:লিখতে|খুলতে)?\s*(?:খোলো|খুলে দাও)?|এসএমএস খোলো/i]
 ];
 for(const [action,re] of rules)if(re.test(s))return action;
 return null;
}
function detectOpenApp(text){
 let s=text.toLowerCase().trim().replace(/[!?.,।]/g," ");
 const patterns=[
  /^(?:please\s+)?(?:open|launch|start)\s+(.+?)\s*$/i,
  /^(.+?)\s+(?:open|launch|start)\s*(?:করো|করুন|খোলো|খুলে দাও)?$/i,
  /^(?:ওপেন করো|ওপেন করুন|খোলো|খুলে দাও|চালু করো|চালু করুন)\s*(.+?)$/i,
  /^(.+?)\s*(?:খোলো|খুলে দাও|চালু করো|চালু করুন|ওপেন করো|ওপেন করুন)$/i
 ];
 for(const p of patterns){const m=s.match(p);if(m&&m[1])return m[1].trim();}
 return null;
}
async function send(text){
 const action=detectDeviceAction(text);
 if(action&&window.Nexora){bubble(text,"user");$("#status").textContent="ফোনের প্রয়োজনীয় পেজ খুলছি…";try{Nexora.deviceAction(action);$("#status").textContent="ফোনের পেজ খোলার অনুরোধ পাঠানো হয়েছে";}catch(e){$("#status").textContent="কাজটি করা যায়নি";}return;}
 const target=detectOpenApp(text);
 if(target&&window.Nexora){bubble(text,"user");$("#status").textContent="‘"+target+"’ অ্যাপ খুঁজছি…";try{Nexora.openApp(target);$("#status").textContent="অ্যাপ খোঁজার অনুরোধ পাঠানো হয়েছে";}catch(e){$("#status").textContent="অ্যাপ খোলা যায়নি";}return;}
 bubble(text,"user");history.push({role:"user",text});
 try{let r=await fetch("/api/chat",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({message:text,history:history.slice(-8,-1)})});let d=await r.json();if(!r.ok)throw Error(d.error||"সমস্যা হয়েছে");bubble(d.reply,"assistant");history.push({role:"model",text:d.reply});if(window.Nexora&&d.reply)Nexora.speak(d.reply);}catch(e){bubble(e.message,"assistant error")}
}
$("#form").addEventListener("submit",e=>{e.preventDefault();let t=$("#msg").value.trim();if(t){$("#msg").value="";send(t)}});
$("#mic").onclick=()=>{if(window.Nexora)Nexora.listen();else $("#status").textContent="ভয়েসের জন্য Android অ্যাপ ব্যবহার করো"};
window.nexoraVoiceResult=t=>{$("#msg").value=t;$("#form").requestSubmit()};
document.querySelectorAll("[data-app]").forEach(b=>b.onclick=()=>window.Nexora?Nexora.openApp(b.dataset.app):($("#status").textContent="Android অ্যাপে এই সুবিধা পাওয়া যাবে"));
fetch("/api/status").then(r=>r.json()).then(d=>$("#state").textContent=d.configured?"AI অনলাইন":"API Key প্রয়োজন").catch(()=>$("#state").textContent="সার্ভার অফলাইন");

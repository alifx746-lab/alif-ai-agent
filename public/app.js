const $ = selector => document.querySelector(selector);
const history = [];
const chat = $("#chat");
let lastAnswer = "";
function bubble(text, role) {
  const el = document.createElement("div"); el.className = "bubble " + role; el.textContent = text;
  chat.append(el); chat.scrollTop = chat.scrollHeight; return el;
}
async function api(url, options = {}) {
  const response = await fetch(url, { ...options, headers: { "Content-Type": "application/json", ...(options.headers || {}) } });
  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.error || "অনুরোধটি সম্পন্ন হয়নি।");
  return data;
}
function showError(target, error) { target.textContent = error.message || "সমস্যা হয়েছে।"; }
function statusVoice(message) { $("#voiceStatus").textContent = message; }
window.AlifVoice = {
  onStatus: statusVoice,
  onError: message => { statusVoice(message); $("#micButton").classList.remove("listening"); },
  onResult: text => {
    $("#micButton").classList.remove("listening");
    $("#message").value = text;
    statusVoice("শোনা হয়েছে: " + text);
    $("#composer").requestSubmit();
  },
  onActionResult: statusVoice
};
function openApp(app) {
  if (window.AlifAndroid && window.AlifAndroid.openApp) window.AlifAndroid.openApp(app);
  else {
    const urls = { youtube:"https://www.youtube.com", facebook:"https://www.facebook.com", whatsapp:"https://web.whatsapp.com", instagram:"https://www.instagram.com", tiktok:"https://www.tiktok.com", gmail:"https://mail.google.com", chrome:"https://www.google.com" };
    window.open(urls[app], "_blank", "noopener");
    statusVoice("ব্রাউজারে " + app + " খোলার চেষ্টা করা হয়েছে।");
  }
}
function openWebsite(url) {
  if (window.AlifAndroid && window.AlifAndroid.openWebsite) window.AlifAndroid.openWebsite(url);
  else window.open(url, "_blank", "noopener");
}
function handleDeviceCommand(text) {
  const value = text.toLowerCase().trim();
  const aliases = [
    { app:"youtube", keys:["youtube","ইউটিউব"] },
    { app:"facebook", keys:["facebook","ফেসবুক"] },
    { app:"whatsapp", keys:["whatsapp","হোয়াটসঅ্যাপ","হোয়াটসঅ্যাপ"] },
    { app:"instagram", keys:["instagram","ইনস্টাগ্রাম"] },
    { app:"tiktok", keys:["tiktok","টিকটক"] },
    { app:"gmail", keys:["gmail","জিমেইল"] },
    { app:"chrome", keys:["chrome","ক্রোম","google chrome"] }
  ];
  const actionWords = ["open","launch","খোলো","খুলে দাও","চালু করো","ওপেন","খুলুন"];
  if (actionWords.some(word => value.includes(word))) {
    const match = aliases.find(item => item.keys.some(key => value.includes(key)));
    if (match) { openApp(match.app); return true; }
  }
  const searchMatch = text.match(/(?:search google for|google এ সার্চ করো|গুগলে সার্চ করো|সার্চ করো)\s*(.+)/i);
  if (searchMatch && searchMatch[1]) {
    openWebsite("https://www.google.com/search?q=" + encodeURIComponent(searchMatch[1].trim()));
    statusVoice("Google Search খোলা হচ্ছে।"); return true;
  }
  const siteMatch = text.match(/(?:open website|ওয়েবসাইট খোলো|ওয়েবসাইট খোলো)\s+(https?:\/\/\S+)/i);
  if (siteMatch) {
    try { const url = new URL(siteMatch[1]); if (url.protocol === "https:") { openWebsite(url.href); return true; } } catch {}
  }
  return false;
}
document.querySelectorAll(".tab").forEach(button => button.addEventListener("click", () => {
  document.querySelectorAll(".tab").forEach(item => item.classList.toggle("active", item === button));
  document.querySelectorAll(".view").forEach(view => view.classList.toggle("active", view.id === button.dataset.view));
  if (button.dataset.view === "tasksView") loadTasks();
  if (button.dataset.view === "memoryView") loadMemory();
}));
document.querySelectorAll(".suggestion").forEach(button => button.addEventListener("click", () => {
  $("#message").value = button.textContent; $("#message").focus();
}));
$("#micButton").addEventListener("click", () => {
  if (window.AlifAndroid && window.AlifAndroid.requestVoice) {
    $("#micButton").classList.add("listening"); statusVoice("মাইক্রোফোন চালু হচ্ছে…");
    window.AlifAndroid.requestVoice();
  } else if ("webkitSpeechRecognition" in window || "SpeechRecognition" in window) {
    const Recognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    const recognition = new Recognition(); recognition.lang = "bn-BD";
    recognition.onresult = event => { $("#message").value = event.results[0][0].transcript; $("#composer").requestSubmit(); };
    recognition.onerror = () => statusVoice("ভয়েস শনাক্ত করা যায়নি।");
    recognition.start(); statusVoice("শুনছি…");
  } else statusVoice("এই ব্রাউজারে ভয়েস ইনপুট সমর্থিত নয়। Android APK ব্যবহার করো।");
});
$("#speakButton").addEventListener("click", () => {
  if (!lastAnswer) { statusVoice("আগে AI-কে একটি প্রশ্ন করো।"); return; }
  if (window.AlifAndroid && window.AlifAndroid.speak) window.AlifAndroid.speak(lastAnswer);
  else if ("speechSynthesis" in window) {
    const utterance = new SpeechSynthesisUtterance(lastAnswer); utterance.lang = "bn-BD";
    speechSynthesis.cancel(); speechSynthesis.speak(utterance);
  } else statusVoice("এই ডিভাইসে Text-to-Speech পাওয়া যায়নি।");
});
$("#composer").addEventListener("submit", async event => {
  event.preventDefault(); const message = $("#message").value.trim(); if (!message) return;
  bubble(message, "user"); $("#message").value = "";
  if (handleDeviceCommand(message)) { history.push({ role:"user", text:message }); return; }
  const previous = history.slice(-8); history.push({ role: "user", text: message });
  $("#send").disabled = true; const waiting = bubble("ভাবছি…", "assistant");
  try {
    const data = await api("/api/chat", { method: "POST", body: JSON.stringify({ message, history: previous }) });
    waiting.textContent = data.answer; lastAnswer = data.answer; history.push({ role: "assistant", text: data.answer });
  } catch (error) { showError(waiting, error); } finally { $("#send").disabled = false; $("#message").focus(); }
});
async function loadStatus() {
  try { const data = await api("/api/status"); $("#status").textContent = data.configured ? "Online · " + data.model : "API key সেটআপ বাকি"; }
  catch { $("#status").textContent = "সার্ভার সংযোগ পাওয়া যায়নি"; }
}
$("#taskForm").addEventListener("submit", async event => {
  event.preventDefault(); const title = $("#taskTitle").value.trim(); if (!title) return;
  try { await api("/api/tasks", { method: "POST", body: JSON.stringify({ title, description: $("#taskDescription").value }) });
    event.target.reset(); await loadTasks();
  } catch (error) { alert(error.message); }
});
$("#refreshTasks").addEventListener("click", loadTasks);
async function loadTasks() {
  const list = $("#taskList"); list.textContent = "লোড হচ্ছে…";
  try { const data = await api("/api/tasks"); list.replaceChildren();
    if (!data.items.length) { list.textContent = "এখনো কোনো কাজ যোগ করা হয়নি।"; return; }
    data.items.forEach(item => {
      const row = document.createElement("article"); row.className = "task";
      const info = document.createElement("div"); info.className = "task-info";
      const title = document.createElement("strong"); title.textContent = item.title;
      const detail = document.createElement("p"); detail.textContent = item.description || (item.status === "completed" ? "সম্পন্ন" : "চলমান");
      info.append(title, detail); if (item.status === "completed") row.classList.add("done");
      const actions = document.createElement("div"); actions.className = "actions";
      const toggle = document.createElement("button"); toggle.className = "secondary"; toggle.textContent = item.status === "completed" ? "আবার চালু" : "সম্পন্ন";
      toggle.addEventListener("click", async () => { await api("/api/tasks/" + encodeURIComponent(item.id), { method: "PATCH", body: JSON.stringify({ status: item.status === "completed" ? "pending" : "completed" }) }); loadTasks(); });
      const remove = document.createElement("button"); remove.className = "danger"; remove.textContent = "মুছুন";
      remove.addEventListener("click", async () => { if (!confirm("এই কাজটি মুছবে?")) return; await api("/api/tasks/" + encodeURIComponent(item.id), { method: "DELETE" }); loadTasks(); });
      actions.append(toggle, remove); row.append(info, actions); list.append(row);
    });
  } catch (error) { list.textContent = error.message; }
}
$("#planForm").addEventListener("submit", async event => {
  event.preventDefault(); const button = $("#planButton"), output = $("#planResult");
  button.disabled = true; button.textContent = "তৈরি হচ্ছে…"; output.textContent = "AI পরিকল্পনা তৈরি করছে…";
  try { const data = await api("/api/plan", { method: "POST", body: JSON.stringify({ goal: $("#goal").value }) }); output.textContent = data.plan; }
  catch (error) { showError(output, error); } finally { button.disabled = false; button.textContent = "পরিকল্পনা তৈরি করো"; }
});
$("#memoryForm").addEventListener("submit", async event => {
  event.preventDefault(); try { await api("/api/memory", { method: "POST", body: JSON.stringify({ note: $("#memoryInput").value }) }); event.target.reset(); loadMemory(); }
  catch (error) { alert(error.message); }
});
$("#refreshMemory").addEventListener("click", loadMemory);
async function loadMemory() {
  const list = $("#memoryList"); list.textContent = "লোড হচ্ছে…";
  try { const data = await api("/api/memory"); list.replaceChildren();
    if (!data.items.length) { list.textContent = "এখনো কোনো Memory নেই।"; return; }
    data.items.forEach(item => {
      const row = document.createElement("article"); row.className = "task";
      const note = document.createElement("p"); note.className = "memory-note"; note.textContent = item.note;
      const del = document.createElement("button"); del.className = "danger"; del.textContent = "মুছুন";
      del.addEventListener("click", async () => { await api("/api/memory/" + encodeURIComponent(item.id), { method: "DELETE" }); loadMemory(); });
      row.append(note, del); list.append(row);
    });
  } catch (error) { list.textContent = error.message; }
}
loadStatus();
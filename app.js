const chat = document.querySelector("#chat");
const form = document.querySelector("#composer");
const input = document.querySelector("#message");
const send = document.querySelector("#send");
const statusLine = document.querySelector("#status");
const dialog = document.querySelector("#memoryDialog");
const history = [];

function addBubble(text, role) {
  const el = document.createElement("div");
  el.className = `bubble ${role}`;
  el.textContent = text;
  chat.appendChild(el);
  chat.scrollTop = chat.scrollHeight;
  return el;
}
async function checkStatus() {
  try {
    const r = await fetch("/api/status");
    const d = await r.json();
    statusLine.textContent = d.configured ? `Online · ${d.model}` : "API key সেটআপ বাকি";
  } catch { statusLine.textContent = "সার্ভারের সঙ্গে সংযোগ নেই"; }
}
document.querySelectorAll(".suggestion").forEach(b => b.addEventListener("click", () => {
  input.value = b.textContent;
  input.focus();
}));
form.addEventListener("submit", async e => {
  e.preventDefault();
  const message = input.value.trim();
  if (!message) return;
  addBubble(message, "user");
  const previous = [...history];
  history.push({ role: "user", text: message });
  input.value = "";
  send.disabled = true;
  const waiting = addBubble("ভাবছি…", "assistant");
  try {
    const r = await fetch("/api/chat", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ message, history: previous })
    });
    const data = await r.json();
    waiting.textContent = data.answer || data.error || "কোনো উত্তর পাওয়া যায়নি।";
    if (data.answer) history.push({ role: "assistant", text: data.answer });
  } catch {
    waiting.textContent = "সার্ভারের সঙ্গে যোগাযোগ করা যায়নি। Termux সার্ভার চালু আছে কি না দেখুন।";
  } finally { send.disabled = false; input.focus(); }
});

document.querySelector("#memoryBtn").addEventListener("click", async () => {
  await loadMemory();
  dialog.showModal();
});
document.querySelector("#closeMemory").addEventListener("click", () => dialog.close());
async function loadMemory() {
  const list = document.querySelector("#memoryList");
  list.textContent = "লোড হচ্ছে…";
  try {
    const r = await fetch("/api/memory");
    const data = await r.json();
    list.replaceChildren();
    if (!data.items.length) { list.textContent = "এখনো কোনো Memory নেই।"; return; }
    data.items.forEach(item => {
      const row = document.createElement("div");
      row.className = "memory-item";
      const span = document.createElement("span");
      span.textContent = item.note;
      const del = document.createElement("button");
      del.className = "delete"; del.textContent = "মুছুন";
      del.addEventListener("click", async () => {
        await fetch(`/api/memory/${encodeURIComponent(item.id)}`, { method: "DELETE" });
        loadMemory();
      });
      row.append(span, del); list.append(row);
    });
  } catch { list.textContent = "Memory লোড করা যায়নি।"; }
}
document.querySelector("#memoryForm").addEventListener("submit", async e => {
  e.preventDefault();
  const field = document.querySelector("#memoryInput");
  const note = field.value.trim();
  if (!note) return;
  const r = await fetch("/api/memory", {
    method: "POST", headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ note })
  });
  if (r.ok) { field.value = ""; await loadMemory(); }
});
checkStatus();

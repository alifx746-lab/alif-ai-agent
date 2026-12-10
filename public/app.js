const $ = selector => document.querySelector(selector);
const history = [];
const chat = $("#chat");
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
document.querySelectorAll(".tab").forEach(button => button.addEventListener("click", () => {
  document.querySelectorAll(".tab").forEach(item => item.classList.toggle("active", item === button));
  document.querySelectorAll(".view").forEach(view => view.classList.toggle("active", view.id === button.dataset.view));
  if (button.dataset.view === "tasksView") loadTasks();
  if (button.dataset.view === "memoryView") loadMemory();
}));
document.querySelectorAll(".suggestion").forEach(button => button.addEventListener("click", () => {
  $("#message").value = button.textContent; $("#message").focus();
}));
$("#composer").addEventListener("submit", async event => {
  event.preventDefault(); const message = $("#message").value.trim(); if (!message) return;
  bubble(message, "user"); const previous = history.slice(-8); history.push({ role: "user", text: message });
  $("#message").value = ""; $("#send").disabled = true; const waiting = bubble("ভাবছি…", "assistant");
  try { const data = await api("/api/chat", { method: "POST", body: JSON.stringify({ message, history: previous }) });
    waiting.textContent = data.answer; history.push({ role: "assistant", text: data.answer });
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
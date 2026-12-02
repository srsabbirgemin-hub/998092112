const STORAGE_CHAT_KEY = "srs_ai_web_chat_history";
const STORAGE_LANG_KEY = "srs_ai_web_lang";

let currentLang = localStorage.getItem(STORAGE_LANG_KEY) || "en";

const I18N = {
  en: {
    controlsTitle: "Agent Controls",
    agentMaster: "AI Agent ON/OFF",
    autoReply: "Auto Reply ON/OFF",
    voiceCall: "In-App Voice Call ON/OFF",
    threshold: "Confidence Threshold",
    saveControls: "Save Controls",
    chatTitle: "Direct AI Chat (No Login • Browser LocalStorage)",
    sendBtn: "Send",
    evalTitle: "Evaluate Incoming Message",
    evalBtn: "Analyze & Route",
    approvalsTitle: "Pending Approvals & Voice Call Requests",
    memoryTitle: "Long-Term Memory Manager",
    addMemBtn: "Add Memory",
    historyTitle: "Recent Conversations & Delivery Status",
  },
  bn: {
    controlsTitle: "এজেন্ট কন্ট্রোল",
    agentMaster: "AI এজেন্ট চালু/বন্ধ",
    autoReply: "অটো রিপ্লাই চালু/বন্ধ",
    voiceCall: "ইন-অ্যাপ ভয়েস কল চালু/বন্ধ",
    threshold: "কনফিডেন্স সীমা",
    saveControls: "কন্ট্রোল সেভ",
    chatTitle: "সরাসরি AI চ্যাট (লগইন ছাড়াই • LocalStorage)",
    sendBtn: "পাঠান",
    evalTitle: "ইনকামিং মেসেজ যাচাই করুন",
    evalBtn: "AI দিয়ে যাচাই ও রাউট",
    approvalsTitle: "অপেক্ষমাণ অনুমোদন ও ভয়েস কল রিকোয়েস্ট",
    memoryTitle: "দীর্ঘমেয়াদী মেমোরি ম্যানেজার",
    addMemBtn: "মেমোরি যোগ করুন",
    historyTitle: "সাম্প্রতিক কথোপকথন ও ডেলিভারি",
  },
};

function applyLanguage() {
  const dict = I18N[currentLang] || I18N.en;
  document.querySelectorAll("[data-i18n]").forEach((el) => {
    const key = el.getAttribute("data-i18n");
    if (dict[key]) el.textContent = dict[key];
  });
}

function renderLocalChat() {
  const log = document.getElementById("chatLog");
  const items = JSON.parse(localStorage.getItem(STORAGE_CHAT_KEY) || "[]");
  log.innerHTML = items.length
    ? items.map((m) => `<div class="chat-msg ${m.role}">${escapeHtml(m.text)}</div>`).join("")
    : '<div class="muted-note">Start chatting immediately — no login or account required.</div>';
  log.scrollTop = log.scrollHeight;
}

function escapeHtml(text) {
  const div = document.createElement("div");
  div.textContent = text;
  return div.innerHTML;
}

async function refreshState() {
  const res = await fetch("/api/state");
  if (!res.ok) return;
  const data = await res.json();

  document.getElementById("toggleAgent").checked = data.toggles.agent_enabled;
  document.getElementById("toggleAutoReply").checked = data.toggles.auto_reply_enabled;
  document.getElementById("toggleVoiceCall").checked = data.toggles.voice_call_enabled;
  document.getElementById("thresholdInput").value = data.toggles.confidence_threshold;

  const pills = document.getElementById("providerStatusPills");
  pills.innerHTML = Object.entries(data.providers)
    .map(([name, ok]) => `<span class="badge ${ok ? "badge-ok" : "badge-warn"}">${name.toUpperCase()}: ${ok ? "Ready" : "Key not set"}</span>`)
    .join("");

  const approvalsEl = document.getElementById("approvalsList");
  approvalsEl.innerHTML = data.pending_approvals.length
    ? data.pending_approvals.map((a) => `
      <div class="item-box">
        <strong>${escapeHtml(a.sender_name)} (${escapeHtml(a.platform)}) • ${escapeHtml(a.status)}</strong>
        <div>${escapeHtml(a.original_message)}</div>
        <div class="muted-note">${escapeHtml(a.reason_for_help)}</div>
        <input id="draft-${a.id}" value="${escapeHtml(a.proposed_reply)}" placeholder="Edit approved reply..." />
        <div class="item-actions">
          <button class="btn-primary" onclick="approveItem('${a.id}')">Approve</button>
          <button class="btn-secondary" onclick="dismissItem('${a.id}')">Dismiss</button>
        </div>
      </div>`).join("")
    : '<div class="muted-note">No pending approvals.</div>';

  const convEl = document.getElementById("conversationsList");
  convEl.innerHTML = data.conversations.length
    ? data.conversations.map((c) => `
      <div class="item-box">
        <strong>${escapeHtml(c.sender_name)} • ${escapeHtml(c.platform)} (${escapeHtml(c.delivery_status)})</strong>
        <div>In: ${escapeHtml(c.incoming_message)}</div>
        <div class="muted-note">Reply: ${escapeHtml(c.reply_message || "Pending owner guidance")}</div>
      </div>`).join("")
    : '<div class="muted-note">No conversations recorded yet.</div>';

  await refreshMemories();
}

async function refreshMemories() {
  const q = document.getElementById("memSearch").value || "";
  const res = await fetch(`/api/memories?q=${encodeURIComponent(q)}`);
  if (!res.ok) return;
  const list = await res.json();
  const memEl = document.getElementById("memoryList");
  memEl.innerHTML = list.length
    ? list.map((m) => `
      <div class="item-box">
        <strong>${escapeHtml(m.title)}</strong>
        <div>${escapeHtml(m.content)}</div>
        <div class="item-actions">
          <button class="btn-secondary" onclick="deleteMem('${m.id}')">Delete</button>
        </div>
      </div>`).join("")
    : '<div class="muted-note">No memories saved yet.</div>';
}

window.approveItem = async (id) => {
  const input = document.getElementById(`draft-${id}`);
  await fetch(`/api/approvals/${id}/approve`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ reply: input ? input.value : "" }),
  });
  await refreshState();
};

window.dismissItem = async (id) => {
  await fetch(`/api/approvals/${id}/dismiss`, { method: "POST" });
  await refreshState();
};

window.deleteMem = async (id) => {
  await fetch(`/api/memories/${id}`, { method: "DELETE" });
  await refreshMemories();
};

document.getElementById("langToggleBtn").addEventListener("click", () => {
  currentLang = currentLang === "en" ? "bn" : "en";
  localStorage.setItem(STORAGE_LANG_KEY, currentLang);
  applyLanguage();
});

document.getElementById("saveTogglesBtn").addEventListener("click", async () => {
  await fetch("/api/toggles", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      agent_enabled: document.getElementById("toggleAgent").checked,
      auto_reply_enabled: document.getElementById("toggleAutoReply").checked,
      voice_call_enabled: document.getElementById("toggleVoiceCall").checked,
      confidence_threshold: parseFloat(document.getElementById("thresholdInput").value || "0.78"),
    }),
  });
  await refreshState();
});

document.getElementById("sendChatBtn").addEventListener("click", async () => {
  const input = document.getElementById("chatInput");
  const text = input.value.trim();
  if (!text) return;
  input.value = "";
  const history = JSON.parse(localStorage.getItem(STORAGE_CHAT_KEY) || "[]");
  history.push({ role: "user", text });
  localStorage.setItem(STORAGE_CHAT_KEY, JSON.stringify(history));
  renderLocalChat();

  const res = await fetch("/api/chat", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ message: text, language: currentLang }),
  });
  const body = await res.json().catch(() => ({}));
  history.push({ role: "ai", text: res.ok ? (body.reply || "") : `Error: ${body.detail || "Unavailable"}` });
  localStorage.setItem(STORAGE_CHAT_KEY, JSON.stringify(history));
  renderLocalChat();
});

document.getElementById("evalRunBtn").addEventListener("click", async () => {
  const res = await fetch("/api/analyze-message", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      platform: document.getElementById("evalPlatform").value,
      sender_name: document.getElementById("evalSender").value,
      message_text: document.getElementById("evalMessage").value,
    }),
  });
  const data = await res.json().catch(() => ({}));
  document.getElementById("evalOutput").textContent = res.ok
    ? `${data.provider_used} | Confidence ${((data.confidence || 0) * 100).toFixed(0)}% | Approval needed: ${data.approval_required} | ${data.reason_for_help}`
    : `Error: ${data.detail || "Evaluation failed"}`;
  await refreshState();
});

document.getElementById("addMemoryBtn").addEventListener("click", async () => {
  const title = document.getElementById("memTitle").value.trim();
  const content = document.getElementById("memContent").value.trim();
  if (!content) return;
  await fetch("/api/memories", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ title: title || "Owner Note", content }),
  });
  document.getElementById("memTitle").value = "";
  document.getElementById("memContent").value = "";
  await refreshMemories();
});

document.getElementById("memSearch").addEventListener("input", refreshMemories);

function connectWebSocket() {
  const proto = location.protocol === "https:" ? "wss" : "ws";
  const ws = new WebSocket(`${proto}://${location.host}/ws/agent/web-dashboard`);
  const badge = document.getElementById("wsBadge");
  ws.onopen = () => {
    badge.textContent = "WebSocket Live";
    badge.className = "badge badge-ok";
  };
  ws.onmessage = () => refreshState();
  ws.onclose = () => {
    badge.textContent = "WebSocket Offline";
    badge.className = "badge badge-warn";
    setTimeout(connectWebSocket, 3000);
  };
}

applyLanguage();
renderLocalChat();
refreshState();
connectWebSocket();

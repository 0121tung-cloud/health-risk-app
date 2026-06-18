/* ============================================================
   app.js — 前端的「大腦」
   負責：跟後端 API 講話（fetch），把拿到的 JSON 畫成畫面。
   這個檔案完全沒有任何決策樹邏輯 —— 風險判斷永遠是後端算好才送過來的，
   前端只負責「顯示」，這正是題目要求的：Frontend → API → DB 資料流要清晰。
   ============================================================ */

const API_BASE = "/health-logs"; // 跟後端 Controller 的 @RequestMapping 對齊

// 三種風險等級對應的顯示文字、指針角度、CSS class
const RISK_META = {
  LOW:    { label: "低風險", angle: -60, badge: "badge-low",    labelClass: "is-low" },
  MEDIUM: { label: "中風險", angle: 0,   badge: "badge-medium", labelClass: "is-medium" },
  HIGH:   { label: "高風險", angle: 60,  badge: "badge-high",   labelClass: "is-high" },
};

let trendChart = null; // Chart.js 實例，存起來才能在資料更新時銷毀重畫

/* ---------- 工具函式 ---------- */

function todayString() {
  const d = new Date();
  const pad = (n) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

function showMessage(text, isError = false) {
  const el = document.getElementById("formMsg");
  el.textContent = text;
  el.classList.toggle("error", isError);
}

/* ---------- 儀表（目前風險） ---------- */

async function loadCurrentRisk() {
  const res = await fetch(`${API_BASE}/risk`);
  if (res.status === 204) {
    return; // 還沒有任何資料
  }
  const data = await res.json();
  const meta = RISK_META[data.riskLevel] || RISK_META.MEDIUM;

  document.getElementById("riskLabel").textContent = meta.label;
  document.getElementById("riskLabel").className = `risk-label ${meta.labelClass}`;
  document.getElementById("riskDate").textContent = `依 ${data.logDate} 的紀錄計算`;
  document.getElementById("gaugeNeedle").style.transform = `rotate(${meta.angle}deg)`;
}

/* ---------- 歷史紀錄表格 ---------- */

async function loadHistory() {
  const res = await fetch(API_BASE);
  const logs = await res.json(); // 後端已經依日期由舊到新排好，並補上 riskLevel
  renderTable(logs);
  renderChart(logs);
  return logs;
}

function renderTable(logs) {
  const tbody = document.getElementById("historyBody");
  document.getElementById("historyCount").textContent = `共 ${logs.length} 筆`;

  if (logs.length === 0) {
    tbody.innerHTML = `<tr><td colspan="6" class="muted">尚無紀錄，先在左側新增一筆吧</td></tr>`;
    return;
  }

  // 表格畫面想看「最新在最上面」，所以複製一份反過來，不影響原陣列（圖表還要用正序的）
  const rows = [...logs].reverse().map((log) => {
    const meta = RISK_META[log.riskLevel] || RISK_META.MEDIUM;
    return `
      <tr>
        <td>${log.logDate}</td>
        <td>${log.sleepHours}</td>
        <td>${log.steps}</td>
        <td>${log.moodScore}</td>
        <td><span class="badge ${meta.badge}">${meta.label}</span></td>
        <td class="row-actions">
          <button data-action="edit" data-id="${log.id}">編輯</button>
          <button data-action="delete" data-id="${log.id}">刪除</button>
        </td>
      </tr>`;
  }).join("");

  tbody.innerHTML = rows;

  // 用事件代理（event delegation）統一處理編輯/刪除按鈕，不用每個按鈕各綁一次
  tbody.querySelectorAll("button[data-action]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const id = Number(btn.dataset.id);
      const log = logs.find((l) => l.id === id);
      if (btn.dataset.action === "edit") startEdit(log);
      if (btn.dataset.action === "delete") deleteLog(id);
    });
  });
}

/* ---------- 趨勢圖（取最近 30 天） ---------- */

function renderChart(logs) {
  const recent = logs.slice(-30);
  const labels = recent.map((l) => l.logDate.slice(5)); // 只顯示 MM-DD
  const ctx = document.getElementById("trendChart");

  if (trendChart) {
    trendChart.destroy();
  }

  trendChart = new Chart(ctx, {
    type: "line",
    data: {
      labels,
      datasets: [
        {
          label: "睡眠時數",
          data: recent.map((l) => l.sleepHours),
          borderColor: "#2F6F62",
          backgroundColor: "#2F6F62",
          yAxisID: "yLeft",
          tension: 0.3,
        },
        {
          label: "心情分數",
          data: recent.map((l) => l.moodScore),
          borderColor: "#DE9A33",
          backgroundColor: "#DE9A33",
          yAxisID: "yLeft",
          tension: 0.3,
        },
        {
          label: "步數",
          data: recent.map((l) => l.steps),
          borderColor: "#9A8C78",
          backgroundColor: "#9A8C78",
          yAxisID: "yRight",
          tension: 0.3,
        },
      ],
    },
    options: {
      responsive: true,
      interaction: { mode: "index", intersect: false },
      scales: {
        yLeft: { position: "left", title: { display: true, text: "睡眠 / 心情" }, suggestedMin: 0, suggestedMax: 10 },
        yRight: { position: "right", title: { display: true, text: "步數" }, grid: { drawOnChartArea: false } },
      },
    },
  });
}

/* ---------- 表單：新增 / 編輯 ---------- */

function startEdit(log) {
  document.getElementById("editingId").value = log.id;
  document.getElementById("logDate").value = log.logDate;
  document.getElementById("sleepHours").value = log.sleepHours;
  document.getElementById("steps").value = log.steps;
  document.getElementById("moodScore").value = log.moodScore;

  document.getElementById("formTitle").textContent = "編輯這筆紀錄";
  document.getElementById("submitBtn").textContent = "更新紀錄";
  document.getElementById("cancelEditBtn").classList.remove("hidden");
  showMessage("");
  document.getElementById("logForm").scrollIntoView({ behavior: "smooth", block: "center" });
}

function resetForm() {
  document.getElementById("logForm").reset();
  document.getElementById("editingId").value = "";
  document.getElementById("logDate").value = todayString();
  document.getElementById("formTitle").textContent = "記錄今天的數據";
  document.getElementById("submitBtn").textContent = "送出紀錄";
  document.getElementById("cancelEditBtn").classList.add("hidden");
}

async function handleSubmit(event) {
  event.preventDefault();

  const editingId = document.getElementById("editingId").value;
  const payload = {
    logDate: document.getElementById("logDate").value,
    sleepHours: parseFloat(document.getElementById("sleepHours").value),
    steps: parseInt(document.getElementById("steps").value, 10),
    moodScore: parseInt(document.getElementById("moodScore").value, 10),
  };

  const url = editingId ? `${API_BASE}/${editingId}` : API_BASE;
  const method = editingId ? "PUT" : "POST";

  try {
    const res = await fetch(url, {
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    if (!res.ok) throw new Error(`伺服器回應 ${res.status}`);

    showMessage(editingId ? "已更新這筆紀錄！" : "已新增今天的紀錄！");
    resetForm();
    await refreshAll();
  } catch (err) {
    showMessage(`送出失敗：${err.message}`, true);
  }
}

async function deleteLog(id) {
  if (!confirm("確定要刪除這筆紀錄嗎？")) return;
  await fetch(`${API_BASE}/${id}`, { method: "DELETE" });
  await refreshAll();
}

/* ---------- 進階分析：資訊增益 ---------- */

const FEATURE_LABEL = { sleepHours: "睡眠時數", steps: "步數", moodScore: "心情分數" };

async function loadInfoGain() {
  const panel = document.getElementById("infoGainPanel");
  panel.innerHTML = `<p class="muted">計算中...</p>`;
  panel.classList.remove("hidden");

  const res = await fetch(`${API_BASE}/info-gain`);
  if (res.status === 204) {
    panel.innerHTML = `<p class="muted">尚無資料可分析</p>`;
    return;
  }
  const data = await res.json();

  const rows = ["bestSleepHoursSplit", "bestStepsSplit", "bestMoodScoreSplit"].map((key) => {
    const item = data[key];
    return `
      <div class="info-gain-row">
        <span>${FEATURE_LABEL[item.feature]}　建議門檻：<b>${item.threshold}</b></span>
        <span>資訊增益 = <b>${item.informationGain}</b></span>
      </div>`;
  }).join("");

  panel.innerHTML = `
    <p class="muted">
      樣本數 ${data.sampleSize} 筆，整體 entropy = ${data.baseEntropy}。
      目前決策樹使用的門檻：睡眠 ${data.currentThresholds.sleepHours} 小時 /
      步數 ${data.currentThresholds.steps} / 心情 ${data.currentThresholds.moodScore} 分。
      下面是針對每個特徵，掃描多個候選門檻後，「資訊增益最高」的那一個：
    </p>
    ${rows}
  `;
}

function toggleInfoGain() {
  const panel = document.getElementById("infoGainPanel");
  if (panel.classList.contains("hidden") || panel.innerHTML.trim() === "") {
    loadInfoGain();
  } else {
    panel.classList.toggle("hidden");
  }
}

/* ---------- 初始化 ---------- */

async function refreshAll() {
  await Promise.all([loadCurrentRisk(), loadHistory()]);
}

document.addEventListener("DOMContentLoaded", () => {
  document.getElementById("todayLabel").textContent = todayString();
  document.getElementById("logDate").value = todayString();

  document.getElementById("logForm").addEventListener("submit", handleSubmit);
  document.getElementById("cancelEditBtn").addEventListener("click", resetForm);
  document.getElementById("toggleInfoGain").addEventListener("click", toggleInfoGain);

  refreshAll();
});

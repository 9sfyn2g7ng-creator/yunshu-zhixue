/* =========================================================
   管理后台：公共状态与数据看板
   ========================================================= */
window.Admin = window.Admin || {};
Admin.pages = Admin.pages || {};
Admin.after = Admin.after || {};
Admin.state = Admin.state || {};

(function () {
  "use strict";
  const D = window.YS_DATA;
  const U = window.UI;
  const A = window.Admin;

  A.state = Object.assign({
    dashRange: "30",
    dashDirection: "all",
    contentTab: "courses",
    contentPage: 1,
    contentQuery: "",
    contentStatus: "all",
    questionTab: "practice",
    questionPage: 1,
    questionQuery: "",
    questionStatus: "all",
    questionType: "all",
    studentQuery: "",
    studentStatus: "all",
    systemTab: "users"
  }, A.state);

  A.refresh = function () { window.dispatchEvent(new CustomEvent("ys:rerender")); };

  A.statusFor = function (type, id, def) {
    const map = U.store.get("ys_" + type + "_status", {});
    return map[id] || def;
  };
  A.setStatus = function (type, id, value) {
    const key = "ys_" + type + "_status";
    const map = U.store.get(key, {});
    map[id] = value;
    U.store.set(key, map);
  };
  A.statusActions = function (type, id, status) {
    if (status === "草稿") return `<button class="btn btn-ghost btn-sm" data-status-action="submit" data-status-type="${type}" data-status-id="${U.esc(id)}">提交审核</button>`;
    if (status === "待审核") return `<button class="btn btn-primary btn-sm" data-status-action="approve" data-status-type="${type}" data-status-id="${U.esc(id)}">审核通过</button><button class="btn btn-ghost btn-sm" data-status-action="reject" data-status-type="${type}" data-status-id="${U.esc(id)}">驳回</button>`;
    if (status === "已上架") return `<button class="btn btn-ghost btn-sm" data-status-action="offline" data-status-type="${type}" data-status-id="${U.esc(id)}">下架</button>`;
    if (status === "已下架") return `<button class="btn btn-primary btn-sm" data-status-action="online" data-status-type="${type}" data-status-id="${U.esc(id)}">上架</button>`;
    return "";
  };
  A.bindStatusActions = function () {
    document.querySelectorAll("[data-status-action]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const type = btn.getAttribute("data-status-type");
        const id = btn.getAttribute("data-status-id");
        const action = btn.getAttribute("data-status-action");
        const map = { submit: "待审核", approve: "已上架", reject: "草稿", offline: "已下架", online: "已上架" };
        A.setStatus(type, id, map[action]);
        U.toast("状态已更新为「" + map[action] + "」", "success");
        A.refresh();
      });
    });
  };

  function kpiCard(k, factor) {
    const value = k.value;
    return `<div class="card stat-card">
      <div class="stat-label"><span>${U.esc(k.label)}</span><span class="badge badge-gray">近 ${A.state.dashRange === "7" ? "7" : "30"} 天</span></div>
      <div class="stat-value">${U.esc(value)}</div>
      <div class="stat-foot">
        <span class="stat-delta ${k.dir}">${U.icon("trendingUp", 12)} ${U.esc(k.delta)}</span>
        <span class="tiny muted">较上期</span>
      </div>
      <div class="mt-8">${window.YSCharts.sparkline(k.spark.map((v) => Math.max(1, Math.round(v * factor))))}</div>
    </div>`;
  }

  A.pages.dashboard = function () {
    const state = A.state;
    const dirFactor = { all: 1, ai: 0.42, agent: 0.31, java: 0.27 }[state.dashDirection] || 1;
    const rangeFactor = state.dashRange === "7" ? 0.36 : 1;
    const baseTrend = D.dashboard.trend;
    const trend = (state.dashRange === "7" ? baseTrend.slice(-7) : baseTrend).map((d) => ({ label: d.label, value: Math.max(1, Math.round(d.value * dirFactor)) }));

    const rateOffset = state.dashDirection === "ai" ? 3.1 : state.dashDirection === "agent" ? -4.2 : state.dashDirection === "java" ? 2.0 : 0;
    const kpis = [
      { label: "注册学员", value: Math.round(1024 * dirFactor * rangeFactor).toLocaleString(), delta: "+8.2%", dir: "up", spark: D.dashboard.kpis[0].spark },
      { label: "日活跃学员", value: Math.round(186 * dirFactor * rangeFactor).toLocaleString(), delta: "+3.1%", dir: "up", spark: D.dashboard.kpis[1].spark },
      { label: "模考及格率", value: (72.4 + rateOffset).toFixed(1) + "%", delta: "+2.3pp", dir: "up", spark: D.dashboard.kpis[2].spark },
      { label: "面试平均分", value: (78.6 + rateOffset * 0.6).toFixed(1), delta: "+1.4", dir: "up", spark: D.dashboard.kpis[3].spark }
    ];

    const dirRows = state.dashDirection === "all" ? D.dashboard.directionProgress : D.dashboard.directionProgress.filter((r) => {
      return (state.dashDirection === "ai" && r.name.includes("AI")) ||
        (state.dashDirection === "agent" && r.name.includes("Agent")) ||
        (state.dashDirection === "java" && r.name.includes("Java"));
    });

    const content = `
      <div class="filter-row mb-16" aria-label="看板筛选">
        <select class="select input-sm" id="dash-range" style="width:auto">
          <option value="30" ${state.dashRange === "30" ? "selected" : ""}>近 30 天</option>
          <option value="7" ${state.dashRange === "7" ? "selected" : ""}>近 7 天</option>
        </select>
        <select class="select input-sm" id="dash-direction" style="width:auto">
          <option value="all" ${state.dashDirection === "all" ? "selected" : ""}>全部方向</option>
          <option value="ai" ${state.dashDirection === "ai" ? "selected" : ""}>AI 全栈开发</option>
          <option value="agent" ${state.dashDirection === "agent" ? "selected" : ""}>Agent 开发</option>
          <option value="java" ${state.dashDirection === "java" ? "selected" : ""}>Java 开发</option>
        </select>
        <span class="tiny muted">筛选会作用于下方所有图表与指标</span>
      </div>

      <div class="kpi-grid">${kpis.map((k) => kpiCard(k, dirFactor * rangeFactor)).join("")}</div>

      <div class="dash-grid">
        <div class="card chart-card">
          <div class="chart-head">
            <div><div class="chart-title">日活跃学员趋势</div><div class="chart-sub">近 ${state.dashRange === "7" ? "7" : "30"} 天 · ${state.dashDirection === "all" ? "全部方向" : state.dashDirection === "ai" ? "AI 全栈开发" : state.dashDirection === "agent" ? "Agent 开发" : "Java 开发"}</div></div>
            <div class="chart-actions"><button class="btn btn-ghost btn-sm" data-chart-toggle="dash-trend-table" aria-expanded="false">表格</button></div>
          </div>
          <div class="chart-body" id="dash-trend"></div>
          <div class="chart-table hidden" id="dash-trend-table"></div>
        </div>

        <div class="card chart-card">
          <div class="chart-head">
            <div><div class="chart-title">方向学习完成率</div><div class="chart-sub">按已学完必修课 / 已上架必修课计算</div></div>
            <div class="chart-actions"><button class="btn btn-ghost btn-sm" data-chart-toggle="dash-dir-table" aria-expanded="false">表格</button></div>
          </div>
          <div class="bar-list" id="dash-dir"></div>
          <div class="chart-table hidden" id="dash-dir-table"></div>
          <div class="note blue mt-12">${U.icon("info", 13)} 学习进度为学员自报完成，不作为真实观看数据。</div>
        </div>
      </div>

      <div class="dash-grid-2">
        <div class="card chart-card">
          <div class="chart-head">
            <div><div class="chart-title">面试能力分</div><div class="chart-sub">基础知识 / 项目经验 / 表达逻辑 · 满分 100</div></div>
            <div class="chart-actions"><button class="btn btn-ghost btn-sm" data-chart-toggle="dash-ability-table" aria-expanded="false">表格</button></div>
          </div>
          <div class="ability-list" id="dash-ability"></div>
          <div class="chart-table hidden" id="dash-ability-table"></div>
        </div>

        <div class="card chart-card">
          <div class="chart-head">
            <div><div class="chart-title">刷题题型分布</div><div class="chart-sub">练习题库题型配比</div></div>
          </div>
          <div id="dash-seg"></div>
          <div class="note green mt-12">${U.icon("check", 13)} 多选少选得部分分，错选不得分；简答按 3–5 个得分点给分。</div>
        </div>
      </div>

      <div class="card mt-16">
        <div class="card-head"><div><div class="card-title">最近动态</div><div class="card-sub">学员学习、刷题、面试与内容运营操作</div></div><span class="badge badge-gray">实时</span></div>
        <div class="card-body">
          <div class="activity-list">
            ${D.dashboard.recentActivity.map((a) => `<div class="activity-row">
              <span class="activity-dot">${U.icon(a.icon, 15)}</span>
              <div class="activity-main"><strong>${U.esc(a.title)}</strong><span>${U.esc(a.sub)}</span></div>
              <span class="activity-time">${U.esc(a.time)}</span>
            </div>`).join("")}
          </div>
        </div>
      </div>`;

    return U.adminShell("dashboard", "数据看板", `近 ${state.dashRange === "7" ? "7" : "30"} 天 · ${state.dashDirection === "all" ? "全部方向" : "已筛选方向"}`, content,
      `<button class="btn btn-ghost btn-sm" id="dash-export">${U.icon("download", 14)} 导出</button>`);
  };

  A.after.dashboard = function () {
    const state = A.state;
    const dirFactor = { all: 1, ai: 0.42, agent: 0.31, java: 0.27 }[state.dashDirection] || 1;
    const baseTrend = D.dashboard.trend;
    const trend = (state.dashRange === "7" ? baseTrend.slice(-7) : baseTrend).map((d) => ({ label: d.label, value: Math.max(1, Math.round(d.value * dirFactor)) }));
    const dirRows = state.dashDirection === "all" ? D.dashboard.directionProgress : D.dashboard.directionProgress.filter((r) => {
      return (state.dashDirection === "ai" && r.name.includes("AI")) ||
        (state.dashDirection === "agent" && r.name.includes("Agent")) ||
        (state.dashDirection === "java" && r.name.includes("Java"));
    });

    const trendEl = document.getElementById("dash-trend");
    if (trendEl) window.YSCharts.lineChart(trendEl, trend, { height: 240, tableTarget: "dash-trend-table", aria: "日活跃学员趋势" });
    const dirEl = document.getElementById("dash-dir");
    if (dirEl) window.YSCharts.barList(dirEl, dirRows, { tableTarget: "dash-dir-table", valueLabel: "完成率" });
    const abEl = document.getElementById("dash-ability");
    if (abEl) window.YSCharts.meterList(abEl, D.dashboard.interviewAbilities, { tableTarget: "dash-ability-table" });
    const segEl = document.getElementById("dash-seg");
    if (segEl) window.YSCharts.segmented(segEl, D.dashboard.questionDistribution);
    window.YSCharts.initToggles();

    const range = document.getElementById("dash-range");
    if (range) range.addEventListener("change", () => {
      A.state.dashRange = range.value;
      A.refresh();
    });
    const dir = document.getElementById("dash-direction");
    if (dir) dir.addEventListener("change", () => {
      A.state.dashDirection = dir.value;
      A.refresh();
    });
    const exp = document.getElementById("dash-export");
    if (exp) exp.addEventListener("click", () => U.toast("已导出近 30 天看板数据（演示）", "success"));
  };
})();
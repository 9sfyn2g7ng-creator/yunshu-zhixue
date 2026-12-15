/* =========================================================
   管理后台：学员管理、系统管理
   ========================================================= */
(function () {
  "use strict";
  const D = window.YS_DATA;
  const U = window.UI;
  const A = window.Admin;

  /* =========================================================
     学员管理
     ========================================================= */
  A.pages.students = function () {
    const state = A.state;
    let rows = D.students.map((s) => Object.assign({}, s, {
      status: A.statusFor("student", s.id, s.status)
    }));
    if (state.studentQuery.trim()) {
      const q = state.studentQuery.trim().toLowerCase();
      rows = rows.filter((s) => (s.name + " " + s.account + " " + s.direction).toLowerCase().includes(q));
    }
    if (state.studentStatus !== "all") rows = rows.filter((s) => s.status === state.studentStatus);

    const stats = [
      { label: "学员总数", value: D.students.length, tone: "badge-blue" },
      { label: "正常", value: D.students.filter((s) => A.statusFor("student", s.id, s.status) === "正常").length, tone: "badge-green" },
      { label: "已禁用", value: D.students.filter((s) => A.statusFor("student", s.id, s.status) === "禁用").length, tone: "badge-red" },
      { label: "已注销", value: D.students.filter((s) => A.statusFor("student", s.id, s.status) === "已注销").length, tone: "badge-gray" }
    ];

    const tableRows = rows.map((s) => `<tr>
      <td><div class="flex gap-10 center"><span class="avatar sm">${U.esc(U.initials(s.name))}</span><div><div class="strong">${U.esc(s.name)}</div><div class="tiny muted">${U.esc(s.account)}</div></div></div></td>
      <td>${U.esc(s.direction)}</td>
      <td style="min-width:120px"><div class="flex between center" style="gap:8px"><div class="bar-track" style="flex:1;height:6px"><div class="bar-fill" style="width:${s.progress}%"></div></div><span class="tiny muted">${s.progress}%</span></div></td>
      <td class="muted">${U.esc(s.join)}</td>
      <td class="muted">${U.esc(s.active)}</td>
      <td>${U.statusBadge(s.status)}</td>
      <td><div class="table-actions">
        <button class="btn btn-ghost btn-sm" data-student-view="${U.esc(s.id)}">查看</button>
        ${s.status === "已注销" ? "" : `<button class="btn btn-ghost btn-sm" data-student-toggle="${U.esc(s.id)}">${s.status === "正常" ? "禁用" : "启用"}</button>`}
        ${s.status === "已注销" ? "" : `<button class="btn btn-ghost btn-sm" data-student-reset="${U.esc(s.id)}">重置密码</button>`}
      </div></td>
    </tr>`).join("");

    const content = `
      <div class="kpi-grid mb-16">
        ${stats.map((s) => `<div class="card stat-card"><div class="stat-label"><span>${s.label}</span>${U.badge("实时", s.tone)}</div><div class="stat-value">${s.value}</div><div class="stat-foot"><span class="tiny muted">演示数据 · 非真实学员</span></div></div>`).join("")}
      </div>
      <div class="table-toolbar">
        <form class="search-box flex gap-8" id="student-search">
          ${U.icon("search", 16)}
          <input class="input input-sm" id="student-query" placeholder="搜索姓名、账号或方向…" value="${U.esc(state.studentQuery)}">
          <button class="btn btn-ghost btn-sm" type="submit">搜索</button>
        </form>
        <div class="filter-row">
          <select class="select input-sm" id="student-status" style="width:auto">
            ${[["all", "全部状态"], ["正常", "正常"], ["禁用", "禁用"], ["已注销", "已注销"]].map(([v, l]) => `<option value="${v}" ${state.studentStatus === v ? "selected" : ""}>${l}</option>`).join("")}
          </select>
          <button class="btn btn-ghost btn-sm" id="student-export">${U.icon("download", 14)} 导出</button>
        </div>
      </div>
      <div class="table-wrap">
        <table class="table">
          <thead><tr><th>学员</th><th>方向</th><th>学习进度</th><th>注册时间</th><th>最近活跃</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>${tableRows || `<tr><td colspan="7">${U.emptyState("search", "没有匹配的学员", "试试调整搜索词或状态筛选。", "")}</td></tr>`}</tbody>
        </table>
        <div class="pager"><span>共 ${rows.length} 条</span><span class="tiny muted">超管可禁用 / 启用、重置密码；客服仅可查看与重置密码</span></div>
      </div>
      <div class="note blue mt-12">${U.icon("shield", 14)} 当前登录角色：超级管理员。客服角色不可禁用 / 启用学员；注销学员身份信息已匿名化。</div>`;

    return U.adminShell("students", "学员管理", "查看学习 / 刷题 / 面试记录；禁用启用与重置密码", content,
      `<button class="btn btn-ghost btn-sm" id="student-export-top">${U.icon("download", 14)} 导出学员</button>`);
  };

  A.after.students = function () {
    const search = document.getElementById("student-search");
    if (search) search.addEventListener("submit", (e) => {
      e.preventDefault();
      A.state.studentQuery = (document.getElementById("student-query") || {}).value || "";
      A.refresh();
    });
    const status = document.getElementById("student-status");
    if (status) status.addEventListener("change", () => {
      A.state.studentStatus = status.value;
      A.refresh();
    });
    document.querySelectorAll("[data-student-view]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const s = D.students.find((x) => x.id === btn.getAttribute("data-student-view"));
        if (!s) return;
        const st = A.statusFor("student", s.id, s.status);
        U.openModal({
          title: `学员详情 · ${s.name}`,
          sub: `${s.account} · 注册于 ${s.join}`,
          size: "lg",
          body: `<div class="grid grid-2" style="gap:12px">
            <div class="kv"><span>方向</span><strong>${U.esc(s.direction)}</strong></div>
            <div class="kv"><span>状态</span><strong>${st}</strong></div>
            <div class="kv"><span>学习进度</span><strong>${s.progress}%</strong></div>
            <div class="kv"><span>最近活跃</span><strong>${U.esc(s.active)}</strong></div>
          </div>
          <div class="review-block mt-16"><b>学习记录</b>已学完 ${Math.round(s.progress / 8)} 门必修课，阶段进度 ${s.progress}%（演示）</div>
          <div class="review-block"><b>刷题记录</b>最近一次练习 8 / 10（演示）</div>
          <div class="review-block"><b>面试记录</b>最近一次 AI 面试 78 分（演示）</div>`,
          actions: [{ label: "关闭", cls: "btn-ghost" }]
        });
      });
    });
    document.querySelectorAll("[data-student-toggle]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.getAttribute("data-student-toggle");
        const s = D.students.find((x) => x.id === id);
        if (!s) return;
        const cur = A.statusFor("student", id, s.status);
        const next = cur === "正常" ? "禁用" : "正常";
        U.confirmModal(next === "禁用" ? "禁用学员？" : "启用学员？", next === "禁用" ? "禁用后该学员将无法登录，历史记录保留。" : "启用后该学员可重新登录。", () => {
          A.setStatus("student", id, next);
          U.toast("学员状态已更新为「" + next + "」", "success");
          A.refresh();
        }, next);
      });
    });
    document.querySelectorAll("[data-student-reset]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.getAttribute("data-student-reset");
        const s = D.students.find((x) => x.id === id);
        U.confirmModal("重置密码？", `将为学员「${s ? s.name : id}」生成临时密码，需通过手机号 / 邮箱通知（演示）。`, () => {
          U.toast("密码已重置（演示）", "success");
        }, "重置密码");
      });
    });
    ["student-export", "student-export-top"].forEach((id) => {
      const el = document.getElementById(id);
      if (el) el.addEventListener("click", () => U.toast("已导出学员列表（演示）", "success"));
    });
  };

  /* =========================================================
     系统管理
     ========================================================= */
  A.pages.system = function () {
    const state = A.state;
    const tab = state.systemTab;
    const tabs = [["users", "系统用户", "users"], ["roles", "角色权限", "shield"], ["logs", "操作日志", "fileText"], ["settings", "系统设置", "settings"]];

    let body = "";
    if (tab === "users") {
      const rows = D.adminUsers.map((u) => {
        const st = A.statusFor("sysuser", u.id, u.status);
        return `<tr>
          <td><div class="strong">${U.esc(u.name)}</div><div class="tiny muted">${U.esc(u.account)}</div></td>
          <td>${U.badge(u.role, u.role === "超级管理员" ? "badge-blue" : u.role === "内容运营" ? "badge-purple" : "badge-green")}</td>
          <td>${U.statusBadge(st)}</td>
          <td class="muted">${U.esc(u.last)}</td>
          <td><div class="table-actions">
            <button class="btn btn-ghost btn-sm" data-sys-toggle="${U.esc(u.id)}">${st === "正常" ? "停用" : "启用"}</button>
            <button class="btn btn-ghost btn-sm" data-sys-reset="${U.esc(u.id)}">重置密码</button>
          </div></td>
        </tr>`;
      }).join("");
      body = `<div class="table-wrap"><table class="table">
        <thead><tr><th>用户</th><th>角色</th><th>状态</th><th>最近登录</th><th>操作</th></tr></thead>
        <tbody>${rows}</tbody></table>
        <div class="pager"><span>共 ${D.adminUsers.length} 个后台账号</span><span class="tiny muted">系统用户仅超管可创建 / 停用</span></div></div>`;
    }

    if (tab === "roles") {
      body = `<div class="grid grid-3">${D.roles.map((r) => `<div class="card card-pad">
        <div class="flex between center"><span class="dir-icon" style="background:${r.name === "超级管理员" ? "var(--brand)" : r.name === "内容运营" ? "var(--violet)" : "var(--aqua)"}">${U.icon(r.name === "超级管理员" ? "shield" : r.name === "内容运营" ? "layers" : "users", 20)}</span>${U.badge(r.users + " 人", "badge-gray")}</div>
        <h3 style="font-size:16px;font-weight:800;margin-top:12px">${U.esc(r.name)}</h3>
        <p class="small muted mt-4" style="line-height:1.65">${U.esc(r.desc)}</p>
        <div class="mt-12"><button class="btn btn-ghost btn-sm" data-role-view="${U.esc(r.name)}">查看权限</button></div>
      </div>`).join("")}</div>
      <div class="note blue mt-16">${U.icon("info", 14)} 未明确授予的权限默认不可用；一期按最小权限原则执行。</div>`;
    }

    if (tab === "logs") {
      body = `<div class="table-wrap"><table class="table">
        <thead><tr><th>时间</th><th>操作人</th><th>操作</th><th>对象</th><th>IP</th></tr></thead>
        <tbody>${D.operationLogs.map((l) => `<tr><td class="muted nowrap">${U.esc(l.time)}</td><td class="strong">${U.esc(l.user)}</td><td>${U.badge(l.action, "badge-blue")}</td><td>${U.esc(l.target)}</td><td class="mono tiny muted">${U.esc(l.ip)}</td></tr>`).join("")}</tbody>
      </table>
      <div class="pager"><span>共 ${D.operationLogs.length} 条 · 保留 180 天</span><span class="tiny muted">记录登录与增删改</span></div></div>`;
    }

    if (tab === "settings") {
      body = `<div class="grid grid-2">
        <div class="card card-pad">
          <div class="eyebrow">PLATFORM</div>
          <h3 style="font-size:17px;font-weight:800;margin-top:4px">基础设置</h3>
          <div class="form mt-16">
            <div class="field"><label class="field-label">平台名称</label><input class="input" value="云枢智学" disabled></div>
            <div class="field"><label class="field-label">演示验证码</label><input class="input" value="123456" disabled></div>
            <div class="field"><label class="field-label">操作日志保留</label><input class="input" value="180 天" disabled></div>
            <div class="hint">演示环境只读；接入后端后可编辑并保存。</div>
          </div>
        </div>
        <div class="card card-pad">
          <div class="eyebrow">DEMO</div>
          <h3 style="font-size:17px;font-weight:800;margin-top:4px">演示数据</h3>
          <p class="small muted mt-8" style="line-height:1.7">重置学习进度、错题本、刷题历史、面试记录与内容 / 题目审核状态，恢复初始演示数据。登录状态不受影响。</p>
          <div class="mt-16"><button class="btn btn-ghost btn-sm" data-reset-demo>${U.icon("refresh", 14)} 重置演示数据</button></div>
        </div>
      </div>`;
    }

    const content = `
      <div class="tabs mb-16">${tabs.map(([key, label, ic]) => `<button class="tab ${tab === key ? "active" : ""}" data-system-tab="${key}">${U.icon(ic, 15)} ${label}</button>`).join("")}</div>
      ${body}`;

    return U.adminShell("system", "系统管理", "系统用户 / 角色权限 / 操作日志（保留 180 天）/ 系统设置", content, "");
  };

  A.after.system = function () {
    document.querySelectorAll("[data-system-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        A.state.systemTab = btn.getAttribute("data-system-tab");
        A.refresh();
      });
    });
    document.querySelectorAll("[data-sys-toggle]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.getAttribute("data-sys-toggle");
        const u = D.adminUsers.find((x) => x.id === id);
        if (!u) return;
        const cur = A.statusFor("sysuser", id, u.status);
        const next = cur === "正常" ? "停用" : "正常";
        A.setStatus("sysuser", id, next);
        U.toast("系统用户状态已更新为「" + next + "」", "success");
        A.refresh();
      });
    });
    document.querySelectorAll("[data-sys-reset]").forEach((btn) => {
      btn.addEventListener("click", () => {
        U.confirmModal("重置后台账号密码？", "将生成临时密码并通知该用户（演示）。", () => U.toast("密码已重置（演示）", "success"), "重置");
      });
    });
    document.querySelectorAll("[data-reset-demo]").forEach((btn) => {
      btn.addEventListener("click", () => {
        U.confirmModal("重置演示数据？", "将恢复演示进度、错题与记录，不影响当前登录状态。", () => {
          U.resetDemo();
          U.toast("演示数据已重置", "success");
          A.refresh();
        }, "重置");
      });
    });
    document.querySelectorAll("[data-role-view]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const name = btn.getAttribute("data-role-view");
        const role = D.roles.find((r) => r.name === name);
        U.openModal({
          title: `角色权限 · ${name}`,
          body: role ? `<div class="review-block">${U.esc(role.desc)}</div><div class="note blue mt-12">${U.icon("info", 14)} 具体到菜单与操作按钮的权限矩阵，可在原型基础上继续细化。</div>` : "",
          actions: [{ label: "关闭", cls: "btn-ghost" }]
        });
      });
    });
  };
})();
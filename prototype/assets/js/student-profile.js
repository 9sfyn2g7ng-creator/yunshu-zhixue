/* =========================================================
   学员端：个人中心
   ========================================================= */
(function () {
  "use strict";
  const D = window.YS_DATA;
  const U = window.UI;
  const S = window.Student;

  const tabs = [
    ["learning", "学习记录", "book"],
    ["practice", "刷题历史", "clipboard"],
    ["wrong", "错题本", "refresh"],
    ["interviews", "面试记录", "mic"],
    ["settings", "账号设置", "settings"]
  ];

  function statBlock(label, value) {
    return `<div><strong>${U.esc(String(value))}</strong><span>${U.esc(label)}</span></div>`;
  }

  S.pages.profile = function (params) {
    const user = U.getUser() || { name: "林同学", account: "138****2043", joined: "2026-10-12" };
    const tab = (params && params.tab) || S.state.profileTab || "learning";
    S.state.profileTab = tabs.some((t) => t[0] === tab) ? tab : "learning";
    const current = S.state.profileTab;

    const completed = D.requiredCourses.filter((c) => U.isDone(c.id));
    const history = U.store.get("ys_history", []);
    const interviews = U.store.get("ys_interviews", []);
    const wrongIds = U.store.get("ys_wrong", []);
    const wrongQs = wrongIds.map((id) => D.findQuestion(id)).filter(Boolean);

    const tabBar = `<div class="tabs">${tabs.map(([key, label, ic]) => `<a class="tab ${current === key ? "active" : ""}" href="#/profile?tab=${key}">${U.icon(ic, 15)} ${label}</a>`).join("")}</div>`;

    let body = "";
    if (current === "learning") {
      const dirs = D.directions.map((d) => {
        const p = U.directionProgress(d);
        return `<div class="card card-pad">
          <div class="flex between center">
            <div class="flex gap-10 center"><span class="dir-icon theme-${d.theme}" style="background:var(--dir-color);width:36px;height:36px;border-radius:11px">${U.icon(d.icon, 18)}</span><div><div style="font-weight:800">${U.esc(d.name)}</div><div class="tiny muted">${p.done} / ${p.total} 门必修课</div></div></div>
            <strong>${p.pct}%</strong>
          </div>
          <div class="mt-12">${U.progressBar(p.pct)}</div>
          <div class="flex between center mt-12"><span class="small muted">${d.stages.length} 个阶段</span><a class="link small" href="#/direction/${d.id}">继续学习 →</a></div>
        </div>`;
      }).join("");

      const list = completed.length ? completed.slice().reverse().slice(0, 10).map((c) => `<div class="record-row">
        <span class="record-icon">${U.icon("check", 16)}</span>
        <div class="record-main"><div class="record-title">${U.esc(c.name)}</div><div class="record-sub">${U.esc(c.directionName)} · ${U.esc(c.stageName)}</div></div>
        ${U.badge("已学完", "badge-green")}
      </div>`).join("") : U.emptyState("book", "还没有学完的课程", "进入学习路线，看完课程后手动标记「学完」。", `<a class="btn btn-primary btn-sm" href="#/paths">去学习</a>`);

      body = `<div class="grid grid-3 mb-16">${dirs}</div>
        <div class="card card-pad"><div class="flex between center mb-12"><h3 style="font-size:15px;font-weight:800">最近学完</h3><span class="badge badge-gray">${completed.length} 门</span></div>${list}</div>`;
    }

    if (current === "practice") {
      body = history.length ? `<div class="table-wrap"><table class="table">
        <thead><tr><th>类型</th><th>标题</th><th>得分</th><th>用时</th><th>时间</th></tr></thead>
        <tbody>${history.map((h) => `<tr><td>${U.badge(h.type, h.type === "模拟考试" ? "badge-purple" : h.type === "错题重练" ? "badge-amber" : "badge-blue")}</td><td class="strong">${U.esc(h.title)}</td><td>${h.score} / ${h.total}</td><td class="muted">${h.durationMs != null ? U.formatDuration(h.durationMs) : "—"}</td><td class="muted">${U.esc(h.date)}</td></tr>`).join("")}</tbody>
      </table></div>` : U.emptyState("clipboard", "还没有刷题记录", "去刷题频道完成一次练习或模拟考试。", `<a class="btn btn-primary btn-sm" href="#/practice">去刷题</a>`);
    }

    if (current === "wrong") {
      const groups = {};
      wrongQs.forEach((q) => { (groups[q.courseName] = groups[q.courseName] || []).push(q); });
      const groupHtml = Object.keys(groups).length ? Object.keys(groups).map((c) => `<div class="record-row">
        <span class="record-icon">${U.icon("clipboard", 16)}</span>
        <div class="record-main"><div class="record-title">${U.esc(c)}</div><div class="record-sub">${groups[c].length} 道错题待复习</div></div>
        <a class="btn btn-ghost btn-sm" href="#/wrong-book">查看</a>
      </div>`).join("") : U.emptyState("check", "错题本是空的", "答错的题会自动收进来，答对后自动移出。", `<a class="btn btn-primary btn-sm" href="#/practice">去刷题</a>`);
      body = `<div class="card card-pad"><div class="flex between center mb-12"><h3 style="font-size:15px;font-weight:800">按课程聚合</h3><a class="btn btn-primary btn-sm" href="#/wrong-book">进入错题本</a></div>${groupHtml}</div>`;
    }

    if (current === "interviews") {
      body = interviews.length ? interviews.map((i) => `<div class="record-row">
        <span class="record-icon" style="background:var(--violet-50);color:var(--violet)">${U.icon("mic", 16)}</span>
        <div class="record-main"><div class="record-title">${U.esc(i.directionName)} · ${U.esc(i.difficulty)}</div><div class="record-sub">${U.esc(i.date)} · 总分 ${i.total}</div></div>
        <a class="btn btn-ghost btn-sm" href="#/interview/report?id=${encodeURIComponent(i.reportId || "")}">查看报告</a>
      </div>`).join("") : U.emptyState("mic", "还没有面试记录", "完成一次 AI 面试后会生成能力报告。", `<a class="btn btn-primary btn-sm" href="#/interview">去面试</a>`);
    }

    if (current === "settings") {
      body = `<div class="grid grid-2" style="align-items:start">
        <div class="card card-pad">
          <h3 style="font-size:15px;font-weight:800">个人信息</h3>
          <div class="form mt-16">
            <div class="field"><label class="field-label" for="profile-nick">昵称</label><input class="input" id="profile-nick" value="${U.esc(user.name)}" maxlength="20"></div>
            <div class="field"><label class="field-label">手机号 / 邮箱</label><input class="input" value="${U.esc(user.account || "138****2043")}" disabled></div>
            <div class="field"><label class="field-label">注册时间</label><input class="input" value="${U.esc(user.joined || "2026-10-12")}" disabled></div>
            <div class="flex gap-8"><button class="btn btn-primary btn-sm" id="save-profile">保存昵称</button><span class="small muted" style="align-self:center">一期不做手机号 / 邮箱换绑</span></div>
          </div>
        </div>
        <div class="card card-pad">
          <h3 style="font-size:15px;font-weight:800">修改密码</h3>
          <div class="form mt-16">
            <div class="field"><label class="field-label" for="old-pass">当前密码</label><input class="input" id="old-pass" type="password" placeholder="演示环境可留空"></div>
            <div class="field"><label class="field-label" for="new-pass">新密码</label><input class="input" id="new-pass" type="password" placeholder="至少 6 位"></div>
            <button class="btn btn-ghost btn-sm" id="save-pass">更新密码</button>
          </div>
        </div>
      </div>
      <div class="card card-pad mt-16" style="border-color:#f2c9c9">
        <h3 style="font-size:15px;font-weight:800;color:#a92b2b">账号与演示数据</h3>
        <p class="small muted mt-4">注销后账号会匿名化，学习 / 刷题 / 面试记录保留用于统计；演示数据可在本机重置。</p>
        <div class="flex gap-8 wrap mt-12">
          <button class="btn btn-ghost btn-sm" id="reset-demo">${U.icon("refresh", 14)} 重置演示数据</button>
          <button class="btn btn-ghost btn-sm" id="logout-btn">${U.icon("logout", 14)} 退出登录</button>
          <button class="btn btn-danger btn-sm" id="delete-account">注销账号</button>
        </div>
      </div>`;
    }

    return `${U.studentHeader("profile")}
    <main class="page">
      <section class="card profile-hero">
        <span class="avatar lg">${U.esc(U.initials(user.name))}</span>
        <div class="profile-info">
          <div class="profile-name">${U.esc(user.name)}</div>
          <div class="profile-meta">${U.esc(user.account || "138****2043")} · 加入于 ${U.esc(user.joined || "2026-10-12")}</div>
          <div class="profile-stats">
            ${statBlock("已学完必修课", completed.length)}
            ${statBlock("刷题记录", history.length)}
            ${statBlock("待复习错题", wrongQs.length)}
            ${statBlock("AI 面试", interviews.length)}
          </div>
        </div>
        <a class="btn btn-ghost btn-sm" href="#/home">${U.icon("home", 14)} 返回首页</a>
      </section>
      <div class="mt-20">${tabBar}</div>
      <div class="profile-tab-body">${body}</div>
    </main>`;
  };

  S.after.profile = function () {
    const save = document.getElementById("save-profile");
    if (save) save.addEventListener("click", () => {
      const nick = (document.getElementById("profile-nick") || {}).value || "";
      if (!nick.trim()) return U.toast("昵称不能为空", "error");
      const user = U.getUser() || {};
      user.name = nick.trim();
      U.setUser(user);
      U.toast("昵称已更新", "success");
      S.refresh();
    });
    const savePass = document.getElementById("save-pass");
    if (savePass) savePass.addEventListener("click", () => {
      const np = (document.getElementById("new-pass") || {}).value || "";
      if (np.length < 6) return U.toast("新密码至少 6 位", "error");
      U.toast("演示环境：密码修改已模拟成功", "success");
      const el = document.getElementById("new-pass");
      if (el) el.value = "";
    });
    const reset = document.getElementById("reset-demo");
    if (reset) reset.addEventListener("click", () => {
      U.confirmModal("重置演示数据？", "会清空本机的学习进度、刷题记录、错题与面试记录，并恢复初始演示进度。", () => {
        U.resetDemo();
        U.toast("演示数据已重置", "success");
        S.refresh();
      }, "重置");
    });
    const logout = document.getElementById("logout-btn");
    if (logout) logout.addEventListener("click", () => U.logout());
    const del = document.getElementById("delete-account");
    if (del) del.addEventListener("click", () => {
      U.confirmModal("注销账号？", "账号将匿名化，学习 / 刷题 / 面试记录保留用于统计。此操作在演示中会退出登录。", () => {
        U.store.remove("ys_user");
        U.store.remove("ys_admin");
        U.toast("账号已注销（演示）", "info");
        U.go("#/login");
      }, "确认注销");
    });
  };
})();
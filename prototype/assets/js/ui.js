/* =========================================================
   云枢智学 · 共享 UI：图标、状态、组件、弹窗、提示
   ========================================================= */
window.UI = (function () {
  "use strict";

  const DATA = window.YS_DATA;

  /* ---------- Icons ---------- */
  const ICONS = {
    home: '<path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.5V21h14V9.5"/><path d="M9.5 21v-6h5v6"/>',
    route: '<circle cx="5" cy="19" r="2"/><circle cx="19" cy="5" r="2"/><path d="M7 19h5a4 4 0 0 0 0-8H9a4 4 0 0 1 0-8h8"/>',
    book: '<path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2Z"/>',
    clipboard: '<rect x="5" y="4" width="14" height="17" rx="2"/><path d="M9 4.5V3h6v1.5"/><path d="M9 10h6M9 14h6M9 18h4"/>',
    mic: '<rect x="9" y="2" width="6" height="12" rx="3"/><path d="M5 10a7 7 0 0 0 14 0"/><path d="M12 17v5M8 22h8"/>',
    user: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
    chart: '<path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/>',
    settings: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1-1.5 1.7 1.7 0 0 0-1.9.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.9 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1 1.7 1.7 0 0 0-.3-1.9l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.9.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.9-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.9V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1Z"/>',
    search: '<circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/>',
    chevronDown: '<path d="m6 9 6 6 6-6"/>',
    chevronRight: '<path d="m9 6 6 6-6 6"/>',
    chevronLeft: '<path d="m15 6-6 6 6 6"/>',
    check: '<path d="m5 12 4 4L19 6"/>',
    play: '<circle cx="12" cy="12" r="9"/><path d="m10 8 6 4-6 4Z"/>',
    clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
    download: '<path d="M12 3v12"/><path d="m7 10 5 5 5-5"/><path d="M4 21h16"/>',
    arrowRight: '<path d="M4 12h16"/><path d="m14 6 6 6-6 6"/>',
    arrowLeft: '<path d="M20 12H4"/><path d="m10 6-6 6 6 6"/>',
    sparkles: '<path d="m12 3 1.5 4.5L18 9l-4.5 1.5L12 15l-1.5-4.5L6 9l4.5-1.5Z"/><path d="M19 15l.7 2.3L22 18l-2.3.7L19 21l-.7-2.3L16 18l2.3-.7Z"/>',
    bot: '<rect x="4" y="8" width="16" height="12" rx="3"/><path d="M12 4v4"/><circle cx="9" cy="14" r="1"/><circle cx="15" cy="14" r="1"/><path d="M9 18h6"/>',
    coffee: '<path d="M4 8h13v6a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5Z"/><path d="M17 9h2a3 3 0 0 1 0 6h-2"/><path d="M7 3v2M11 3v2M15 3v2"/>',
    code: '<path d="m8 6-6 6 6 6M16 6l6 6-6 6"/>',
    database: '<ellipse cx="12" cy="5" rx="8" ry="3"/><path d="M4 5v6c0 1.7 3.6 3 8 3s8-1.3 8-3V5"/><path d="M4 11v6c0 1.7 3.6 3 8 3s8-1.3 8-3v-6"/>',
    server: '<rect x="3" y="4" width="18" height="7" rx="2"/><rect x="3" y="13" width="18" height="7" rx="2"/><path d="M7 7.5h.01M7 16.5h.01"/>',
    layers: '<path d="m12 3 9 5-9 5-9-5Z"/><path d="m3 12 9 5 9-5"/><path d="m3 16 9 5 9-5"/>',
    users: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 21a6.5 6.5 0 0 1 13 0"/><path d="M16 5a3.5 3.5 0 0 1 0 7"/><path d="M18 15a6 6 0 0 1 3.5 6"/>',
    fileText: '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8Z"/><path d="M14 2v6h6"/><path d="M8 13h8M8 17h6"/>',
    shield: '<path d="M12 3 20 6v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6Z"/><path d="m9 12 2 2 4-4"/>',
    logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5"/><path d="M21 12H9"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    filter: '<path d="M3 5h18l-7 8v6l-4 2v-8Z"/>',
    upload: '<path d="M12 16V4"/><path d="m7 9 5-5 5 5"/><path d="M4 20h16"/>',
    edit: '<path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/>',
    eye: '<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12Z"/><circle cx="12" cy="12" r="3"/>',
    lock: '<rect x="4" y="10" width="16" height="11" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/>',
    mail: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="m3 7 9 6 9-6"/>',
    phone: '<path d="M5 3h4l2 5-2.5 1.5a15 15 0 0 0 6 6L16 13l5 2v4a2 2 0 0 1-2 2A17 17 0 0 1 3 5a2 2 0 0 1 2-2Z"/>',
    refresh: '<path d="M20 11a8 8 0 1 0-2.3 6.7"/><path d="M20 4v7h-7"/>',
    x: '<path d="M6 6l12 12M18 6 6 18"/>',
    alert: '<path d="M12 9v4M12 17h.01"/><path d="M10.3 3.9 2.7 17a2 2 0 0 0 1.7 3h15.2a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0Z"/>',
    info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 8h.01"/>',
    calendar: '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M8 3v4M16 3v4M3 10h18"/>',
    target: '<circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="5"/><circle cx="12" cy="12" r="1"/>',
    award: '<circle cx="12" cy="9" r="6"/><path d="m8 14-2 7 6-3 6 3-2-7"/>',
    trendingUp: '<path d="m3 17 6-6 4 4 8-8"/><path d="M15 7h6v6"/>',
    folder: '<path d="M3 6a2 2 0 0 1 2-2h5l2 2h7a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z"/>',
    list: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
    grid: '<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/>',
    zap: '<path d="M13 2 3 14h8l-1 8 11-14h-8Z"/>',
    brain: '<path d="M9.5 4a3 3 0 0 0-5.4 1.8A3.5 3.5 0 0 0 4 12a3.5 3.5 0 0 0 3 5.9A3 3 0 0 0 12 20V4a3 3 0 0 0-2.5 0Z"/><path d="M14.5 4a3 3 0 0 1 5.4 1.8A3.5 3.5 0 0 1 20 12a3.5 3.5 0 0 1-3 5.9A3 3 0 0 1 12 20"/>',
    terminal: '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="m7 9 3 3-3 3M13 15h4"/>',
    external: '<path d="M14 3h7v7"/><path d="M10 14 21 3"/><path d="M21 14v5a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5"/>',
    send: '<path d="m22 2-7 20-4-9-9-4Z"/><path d="M22 2 11 13"/>'
  };

  function icon(name, size, cls) {
    const path = ICONS[name] || ICONS.info;
    const s = size || 18;
    return `<svg class="ic ${cls || ""}" width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${path}</svg>`;
  }

  /* ---------- Store ---------- */
  const store = {
    get(key, fallback) {
      try {
        const raw = localStorage.getItem(key);
        return raw == null ? fallback : JSON.parse(raw);
      } catch (e) { return fallback; }
    },
    set(key, value) {
      try { localStorage.setItem(key, JSON.stringify(value)); } catch (e) { /* ignore */ }
    },
    remove(key) {
      try { localStorage.removeItem(key); } catch (e) { /* ignore */ }
    }
  };
  const session = {
    get(key, fallback) {
      try {
        const raw = sessionStorage.getItem(key);
        return raw == null ? fallback : JSON.parse(raw);
      } catch (e) { return fallback; }
    },
    set(key, value) {
      try { sessionStorage.setItem(key, JSON.stringify(value)); } catch (e) { /* ignore */ }
    },
    remove(key) {
      try { sessionStorage.removeItem(key); } catch (e) { /* ignore */ }
    }
  };
  // 普通练习存 localStorage（关闭浏览器可恢复）；模考仍存 sessionStorage（退出即作废）
  const quizStore = {
    get() { return store.get("ys_quiz", null) || session.get("ys_quiz", null); },
    set(quiz) {
      if (!quiz) return;
      if (quiz.mode === "exam") {
        store.remove("ys_quiz");
        session.set("ys_quiz", quiz);
      } else {
        session.remove("ys_quiz");
        store.set("ys_quiz", quiz);
      }
    },
    remove() { store.remove("ys_quiz"); session.remove("ys_quiz"); }
  };

  /* ---------- Helpers ---------- */
  const esc = (s) => String(s == null ? "" : s)
    .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;").replace(/'/g, "&#39;");

  function uid(prefix) {
    return (prefix || "id") + "-" + Date.now().toString(36) + "-" + Math.random().toString(36).slice(2, 7);
  }
  function pad(n) { return n < 10 ? "0" + n : "" + n; }
  function formatDate(d, withTime) {
    d = d ? new Date(d) : new Date();
    if (isNaN(d.getTime())) return String(d);
    const s = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
    return withTime === false ? s : `${s} ${pad(d.getHours())}:${pad(d.getMinutes())}`;
  }
  function formatDuration(ms) {
    const total = Math.max(0, Math.floor((ms || 0) / 1000));
    const h = Math.floor(total / 3600);
    const m = Math.floor((total % 3600) / 60);
    const s = total % 60;
    return h ? `${h}:${pad(m)}:${pad(s)}` : `${pad(m)}:${pad(s)}`;
  }
  function clamp(n, min, max) { return Math.max(min, Math.min(max, n)); }
  function pct(a, b) { return b ? Math.round((a / b) * 100) : 0; }
  function initials(name) {
    const clean = String(name || "课程").replace(/[：:·\s/]/g, "");
    return clean.slice(0, 2);
  }
  function shuffle(arr) {
    const a = arr.slice();
    for (let i = a.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [a[i], a[j]] = [a[j], a[i]];
    }
    return a;
  }
  function sample(arr, n) {
    if (!arr.length || n <= 0) return [];
    const out = [];
    let pool = shuffle(arr);
    while (out.length < n) {
      if (!pool.length) pool = shuffle(arr);
      out.push(pool.shift());
    }
    return out;
  }

  /* ---------- Auth / state ---------- */
  function getUser() { return store.get("ys_user", null); }
  function setUser(user) { store.set("ys_user", user); }
  function getAdmin() { return store.get("ys_admin", null); }
  function setAdmin(admin) { store.set("ys_admin", admin); }
  function logout() {
    store.remove("ys_user");
    store.remove("ys_admin");
    quizStore.remove();
    session.remove("ys_result");
    session.remove("ys_interview_session");
    session.remove("ys_interview_report");
    session.remove("ys_interview_generating");
    go("#/login");
  }
  function seed() {
    if (!localStorage.getItem("ys_progress")) {
      const p = {};
      ["ai-s1-c1", "ai-s1-c2", "ai-s1-c3", "ai-s2-c1", "ai-s2-c2", "ai-s3-c1", "agent-s1-c1", "java-s1-c1", "java-s1-c2"].forEach((id) => { p[id] = true; });
      store.set("ys_progress", p);
    }
    if (!localStorage.getItem("ys_recommended")) store.set("ys_recommended", DATA.recommendedIds);
    if (!localStorage.getItem("ys_wrong")) store.set("ys_wrong", []);
    if (!localStorage.getItem("ys_history")) store.set("ys_history", []);
    if (!localStorage.getItem("ys_interviews")) store.set("ys_interviews", []);
    if (!localStorage.getItem("ys_reports")) store.set("ys_reports", []);
    if (!localStorage.getItem("ys_content_status")) store.set("ys_content_status", {});
    if (!localStorage.getItem("ys_question_status")) store.set("ys_question_status", {});
    if (!localStorage.getItem("ys_student_status")) store.set("ys_student_status", {});
  }
  function resetDemo() {
    ["ys_progress", "ys_recommended", "ys_wrong", "ys_history", "ys_interviews", "ys_reports", "ys_content_status", "ys_question_status", "ys_student_status"].forEach((k) => store.remove(k));
    quizStore.remove();
    session.remove("ys_result");
    seed();
  }
  function getProgress() { return store.get("ys_progress", {}); }
  function isDone(courseId) { return !!getProgress()[courseId]; }
  function markDone(courseId, done) {
    const p = getProgress();
    if (done) p[courseId] = true; else delete p[courseId];
    store.set("ys_progress", p);
  }
  function directionProgress(direction) {
    const req = direction.stages.flatMap((s) => s.courses).filter((c) => c.required);
    const done = req.filter((c) => isDone(c.id)).length;
    return { done, total: req.length, pct: pct(done, req.length) };
  }
  function stageProgress(stage) {
    const req = stage.courses.filter((c) => c.required);
    const done = req.filter((c) => isDone(c.id)).length;
    return { done, total: req.length, pct: pct(done, req.length) };
  }
  function continueCourse() {
    const incomplete = DATA.requiredCourses.filter((c) => !isDone(c.id));
    return incomplete[0] || DATA.requiredCourses[0];
  }
  function recommendedCourses() {
    const ids = store.get("ys_recommended", DATA.recommendedIds);
    return ids.map((id) => DATA.findCourse(id)).filter(Boolean);
  }

  /* ---------- UI atoms ---------- */
  function badge(text, cls, dot) {
    return `<span class="badge ${cls || "badge-gray"}${dot ? " badge-dot" : ""}">${esc(text)}</span>`;
  }
  function statusBadge(status) {
    const map = {
      "已上架": "badge-green", "正常": "badge-green",
      "待审核": "badge-amber", "草稿": "badge-gray",
      "已下架": "badge-gray", "禁用": "badge-red", "停用": "badge-red",
      "已注销": "badge-gray", "必修": "badge-blue", "选修": "badge-gray"
    };
    return badge(status, map[status] || "badge-gray", true);
  }
  function difficultyBadge(level) {
    const cls = level === "入门" || level === "基础" ? "badge-blue" : level === "进阶" ? "badge-amber" : "badge-purple";
    return badge(level, cls);
  }
  function typeLabel(type) {
    return { judgment: "判断题", single: "单选题", multiple: "多选题", short: "简答题" }[type] || "题目";
  }
  function progressBar(value, cls, label) {
    const v = clamp(value, 0, 100);
    return `<div class="progress ${cls || ""}" role="progressbar" aria-valuemin="0" aria-valuemax="100" aria-valuenow="${v}" aria-label="${esc(label || "进度")}"><i style="width:${v}%"></i></div>`;
  }
  function emptyState(iconName, title, desc, action) {
    return `<div class="empty"><div class="empty-icon">${icon(iconName, 24)}</div><div style="font-weight:800;color:var(--ink)">${esc(title)}</div><div class="small" style="margin-top:4px">${esc(desc || "")}</div>${action ? `<div class="mt-16">${action}</div>` : ""}</div>`;
  }

  /* ---------- Header ---------- */
  function studentHeader(active) {
    const user = getUser() || { name: "访客", role: "student" };
    const admin = getAdmin();
    const nav = [
      ["home", "#/home", "首页", "home"],
      ["paths", "#/paths", "学习路线", "route"],
      ["practice", "#/practice", "刷题", "clipboard"],
      ["interview", "#/interview", "AI 面试", "mic"],
      ["profile", "#/profile", "我的", "user"]
    ];
    return `<header class="site-header">
      <div class="header-inner">
        <a class="brand" href="#/home" aria-label="云枢智学首页">
          <span class="brand-mark">YS</span>
          <span class="brand-text">云枢智学<span class="brand-sub">YUNSHU ACADEMY</span></span>
        </a>
        <nav class="nav" aria-label="主导航">
          ${nav.map(([key, href, label, ic]) => `<a class="nav-link ${active === key ? "active" : ""}" href="${href}">${icon(ic, 16)}<span>${label}</span></a>`).join("")}
        </nav>
        <div class="header-user">
          ${admin ? `<a class="btn btn-ghost btn-sm admin-back" href="#/admin" title="返回管理后台">${icon("shield", 15)}<span class="admin-back-label">管理后台</span></a>` : ""}
          <button class="user-chip" aria-haspopup="menu" aria-expanded="false">
            <span class="avatar">${esc(initials(user.name))}</span>
            <span class="user-name">${esc(user.name)}</span>
            ${icon("chevronDown", 14)}
          </button>
          <div class="user-menu" role="menu">
            <a href="#/profile">${icon("user", 15)} 个人中心</a>
            <a href="#/profile?tab=learning">${icon("book", 15)} 学习记录</a>
            <a href="#/wrong-book">${icon("clipboard", 15)} 错题本</a>
            <div class="sep"></div>
            <button data-logout>${icon("logout", 15)} 退出登录</button>
          </div>
        </div>
      </div>
    </header>`;
  }

  /* ---------- Admin shell ---------- */
  function adminShell(active, title, sub, content, actions) {
    const admin = getAdmin() || { name: "超级管理员", role: "超级管理员" };
    const nav = [
      ["dashboard", "#/admin", "数据看板", "chart"],
      ["content", "#/admin/content", "内容管理", "layers"],
      ["questions", "#/admin/questions", "题库管理", "clipboard"],
      ["students", "#/admin/students", "学员管理", "users"],
      ["system", "#/admin/system", "系统管理", "settings"]
    ];
    return `<div class="admin-shell">
      <aside class="admin-sidebar">
        <a class="admin-logo" href="#/admin">
          <span class="brand-mark">YS</span>
          <span class="brand-text">云枢智学<span class="brand-sub">ADMIN CONSOLE</span></span>
        </a>
        <nav class="admin-nav" aria-label="后台导航">
          <div class="admin-nav-group">运营</div>
          ${nav.slice(0, 4).map(([key, href, label, ic]) => `<a class="admin-nav-link ${active === key ? "active" : ""}" href="${href}">${icon(ic, 17)}<span>${label}</span></a>`).join("")}
          <div class="admin-nav-group">系统</div>
          ${nav.slice(4).map(([key, href, label, ic]) => `<a class="admin-nav-link ${active === key ? "active" : ""}" href="${href}">${icon(ic, 17)}<span>${label}</span></a>`).join("")}
        </nav>
        <div class="admin-side-foot">
          <div class="admin-user">
            <span class="avatar sm">${esc(initials(admin.name))}</span>
            <div><strong>${esc(admin.name)}</strong><span>${esc(admin.role || "超级管理员")}</span></div>
          </div>
        </div>
      </aside>
      <div class="admin-main">
        <header class="admin-topbar">
          <div class="breadcrumb"><a href="#/admin" class="muted">管理后台</a><span>/</span><strong>${esc(title)}</strong></div>
          <div class="admin-top-actions">
            <a class="btn btn-ghost btn-sm" href="#/home">${icon("external", 14)} 返回学员端</a>
            <button class="btn btn-ghost btn-sm" data-logout>${icon("logout", 14)} 退出登录</button>
            <span class="badge badge-blue">${esc(admin.role || "超级管理员")}</span>
            <span class="avatar sm">${esc(initials(admin.name))}</span>
          </div>
        </header>
        <main class="admin-content">
          <div class="admin-head">
            <div><h1 class="admin-title">${esc(title)}</h1><p class="admin-sub">${esc(sub || "")}</p></div>
            <div class="flex gap-8 wrap">${actions || ""}</div>
          </div>
          ${content}
        </main>
      </div>
    </div>`;
  }

  /* ---------- Course card ---------- */
  function courseCard(course, opts) {
    opts = opts || {};
    const done = isDone(course.id);
    const elective = !course.required;
    const img = course.coverUrl
      ? `<img src="${esc(course.coverUrl)}" alt="${esc(course.name)} B 站课程封面" loading="lazy" referrerpolicy="no-referrer" onerror="this.parentElement.classList.remove('has-img');this.remove()">`
      : "";
    const pCount = course.biliVideos
      ? `<span class="inline-flex center gap-4">${icon("list", 13)} ${course.biliVideos} P</span>`
      : "";
    return `<article class="course-card ${elective ? "elective" : ""}">
      <div class="course-cover ${course.cover} ${course.coverUrl ? "has-img" : ""}">
        ${img}
        <span class="course-cover-initials">${esc(initials(course.name))}</span>
        ${course.duration ? `<span class="course-cover-duration">${esc(course.duration)}</span>` : ""}
      </div>
      <div class="course-body">
        <div class="flex between gap-8" style="align-items:flex-start">
          <h4 class="course-title">${esc(course.name)}</h4>
          ${elective ? badge("选修 · 二期", "badge-gray") : badge("必修", "badge-blue")}
        </div>
        <p class="course-desc">${esc(course.desc)}</p>
        <div class="course-tags">${(course.tags || []).slice(0, 3).map((t) => badge(t, "badge-outline")).join("")}</div>
        <div class="course-meta">
          <span class="inline-flex center gap-4">${icon("clock", 13)} ${esc(course.duration)}</span>
          <span class="inline-flex center gap-4">${icon("user", 13)} ${esc(course.up)}</span>
          ${pCount}
        </div>
        <div class="course-actions">
          <a class="btn btn-ghost btn-sm" href="${course.biliUrl}" target="_blank" rel="noopener noreferrer" data-bili="${course.id}" title="${esc(course.biliTitle || course.name)}">${icon("play", 14)} 去 B 站</a>
          ${elective
            ? `<button class="btn btn-secondary btn-sm" disabled>二期开放</button>`
            : `<button class="btn ${done ? "btn-secondary" : "btn-primary"} btn-sm" data-mark-done="${course.id}">${done ? icon("check", 14) + " 已学完" : "标记学完"}</button>`}
        </div>
      </div>
    </article>`;
  }

  /* ---------- Toast ---------- */
  function toast(message, type) {
    const root = document.getElementById("toast-root");
    if (!root) return;
    const el = document.createElement("div");
    el.className = "toast " + (type || "info");
    el.innerHTML = `${icon(type === "success" ? "check" : type === "error" ? "alert" : "info", 16)}<span>${esc(message)}</span>`;
    root.appendChild(el);
    setTimeout(() => { el.style.opacity = "0"; el.style.transform = "translateY(6px)"; el.style.transition = "all .2s"; }, 2400);
    setTimeout(() => { el.remove(); }, 2700);
  }

  /* ---------- Modal ---------- */
  let modalKeyHandler = null;
  function closeModal() {
    const root = document.getElementById("modal-root");
    if (root) root.innerHTML = "";
    if (modalKeyHandler) { document.removeEventListener("keydown", modalKeyHandler); modalKeyHandler = null; }
  }
  function openModal(opts) {
    opts = opts || {};
    const root = document.getElementById("modal-root");
    if (!root) return;
    const actions = opts.actions || [];
    root.innerHTML = `<div class="modal-overlay" data-modal-overlay>
      <div class="modal ${opts.size || ""}" role="dialog" aria-modal="true" aria-label="${esc(opts.title || "弹窗")}">
        <div class="modal-head">
          <div><div class="modal-title">${esc(opts.title || "")}</div>${opts.sub ? `<div class="modal-sub">${esc(opts.sub)}</div>` : ""}</div>
          <button class="icon-btn sm" data-modal-close aria-label="关闭">${icon("x", 16)}</button>
        </div>
        <div class="modal-body">${opts.body || ""}</div>
        ${actions.length ? `<div class="modal-foot">${actions.map((a, i) => `<button class="btn ${a.cls || "btn-ghost"}" data-modal-btn="${i}">${esc(a.label)}</button>`).join("")}</div>` : ""}
      </div>
    </div>`;
    const overlay = root.querySelector("[data-modal-overlay]");
    overlay.addEventListener("click", (e) => { if (e.target === overlay) closeModal(); });
    root.querySelector("[data-modal-close]").addEventListener("click", closeModal);
    root.querySelectorAll("[data-modal-btn]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const a = actions[Number(btn.getAttribute("data-modal-btn"))];
        if (a && a.onClick) a.onClick();
        if (!a || a.close !== false) closeModal();
      });
    });
    modalKeyHandler = (e) => { if (e.key === "Escape") closeModal(); };
    document.addEventListener("keydown", modalKeyHandler);
  }
  function confirmModal(title, message, onConfirm, confirmLabel) {
    openModal({
      title,
      body: `<p class="muted" style="font-size:13px;line-height:1.7">${esc(message)}</p>`,
      actions: [
        { label: "取消", cls: "btn-ghost" },
        { label: confirmLabel || "确认", cls: "btn-primary", onClick: onConfirm }
      ]
    });
  }

  /* ---------- Navigation ---------- */
  function go(hash) {
    if (location.hash === hash) {
      window.dispatchEvent(new CustomEvent("ys:rerender"));
    } else {
      location.hash = hash;
    }
  }

  /* ---------- Quiz helpers ---------- */
  function gradeQuestion(q, value) {
    if (q.type === "judgment" || q.type === "single") {
      const ok = Number(value) === Number(q.answer);
      return { score: ok ? 1 : 0, max: 1, correct: ok };
    }
    if (q.type === "multiple") {
      const sel = Array.isArray(value) ? value : [];
      if (!sel.length) return { score: 0, max: 1, correct: false };
      const wrong = sel.some((v) => !q.answer.includes(Number(v)));
      if (wrong) return { score: 0, max: 1, correct: false };
      const ratio = sel.length / q.answer.length;
      return { score: Math.min(0.99, ratio), max: 1, correct: ratio === 1, partial: ratio < 1 };
    }
    if (q.type === "short") {
      const text = String(value || "").trim();
      const points = q.scorePoints || [];
      const hits = points.map((p) => text.includes(p));
      const ratio = points.length ? hits.filter(Boolean).length / points.length : 0;
      return { score: ratio, max: 1, correct: ratio === 1, hits };
    }
    return { score: 0, max: 1, correct: false };
  }

  function poolFor(scope, id) {
    if (scope === "wrong") {
      const ids = store.get("ys_wrong", []);
      return ids.map((qid) => DATA.findQuestion(qid)).filter(Boolean);
    }
    if (scope === "course") {
      const course = DATA.findCourse(id);
      if (!course) return DATA.questions.slice();
      let pool = DATA.questions.filter((q) => q.stageId === course.stageId);
      if (pool.length < 5) pool = DATA.questions.filter((q) => q.directionId === course.directionId);
      return pool;
    }
    if (scope === "stage") {
      const stage = DATA.findStage(id);
      if (!stage) return DATA.questions.slice();
      let pool = DATA.questions.filter((q) => q.stageId === id);
      if (pool.length < 5) pool = DATA.questions.filter((q) => q.directionId === stage.directionId);
      return pool;
    }
    return DATA.questions.slice();
  }

  function buildQuiz(opts) {
    const pool = poolFor(opts.scope, opts.id);
    const count = opts.count || 10;
    const order = opts.order === "sequence" ? "sequence" : "random";
    const seqKey = order === "sequence"
      ? `ys_seq_${opts.scope}_${opts.id || "all"}_${count}`
      : null;

    // 顺序刷题：同一范围 + 题量下恢复上次的题目、答案与位置
    if (seqKey) {
      const saved = store.get(seqKey, null);
      if (saved && Array.isArray(saved.questionIds) && saved.questionIds.length) {
        const quiz = Object.assign({}, saved, {
          id: saved.id || uid("quiz"),
          startedAt: saved.startedAt || Date.now(),
          duration: 0,
          elapsedMs: saved.elapsedMs || 0,
          timingSince: null,
          submitted: false,
          seqKey
        });
        quizStore.set(quiz);
        toast(`已恢复到上次第 ${(quiz.index || 0) + 1} 题`, "info");
        go("#/quiz");
        return;
      }
    }

    const questions = order === "sequence"
      ? pool.slice(0, Math.min(count, pool.length))
      : sample(pool, count);
    const quiz = {
      id: uid("quiz"),
      mode: opts.mode || "practice",
      scope: opts.scope,
      scopeId: opts.id || null,
      title: opts.title || "练习",
      order,
      seqKey,
      questionIds: questions.map((q) => q.id),
      index: 0,
      answers: {},
      startedAt: Date.now(),
      duration: opts.mode === "exam" ? 30 * 60 : 0,
      elapsedMs: 0,
      timingSince: null,
      submitted: false
    };
    quizStore.set(quiz);
    go("#/quiz");
  }

  function quizQuestions(quiz) {
    return (quiz.questionIds || []).map((id) => DATA.findQuestion(id)).filter(Boolean);
  }

  function hasAnswer(a) {
    if (!a || a.value == null) return false;
    if (Array.isArray(a.value)) return a.value.length > 0;
    return String(a.value).trim() !== "";
  }

  // 整卷提交：对尚未判分的作答统一判分（未作答按 0 分）
  function gradeQuiz(quiz) {
    const questions = quizQuestions(quiz);
    questions.forEach((q, i) => {
      const a = quiz.answers[i];
      if (a && typeof a.score === "number") return;
      const value = a ? a.value : null;
      if (!hasAnswer(a)) {
        quiz.answers[i] = { value: value == null ? null : value, score: 0, max: 1, correct: false };
      } else {
        quiz.answers[i] = Object.assign({ value }, gradeQuestion(q, value));
      }
    });
    return quiz;
  }

  function finishQuiz(quiz) {
    const questions = quizQuestions(quiz);
    let sum = 0;
    const detail = questions.map((q, i) => {
      const a = quiz.answers[i] || { value: null, score: 0, max: 1 };
      sum += a.score || 0;
      return { questionId: q.id, value: a.value, score: a.score || 0, max: a.max || 1, correct: !!a.correct };
    });
    const isExam = quiz.mode === "exam";
    const durationMs = isExam ? null : Math.max(0, (quiz.elapsedMs || 0) + (quiz.timingSince ? Date.now() - quiz.timingSince : 0));
    if (!isExam) {
      quiz.elapsedMs = durationMs;
      quiz.timingSince = null;
    }
    const totalScore = isExam ? Math.round((sum / Math.max(1, questions.length)) * 100) : detail.filter((d) => d.correct).length;
    const total = isExam ? 100 : questions.length;
    const result = {
      id: uid("result"),
      mode: quiz.mode,
      title: quiz.title,
      questionIds: quiz.questionIds,
      answers: detail,
      score: totalScore,
      total,
      correct: detail.filter((d) => d.correct).length,
      questionCount: questions.length,
      durationMs,
      date: formatDate()
    };
    session.set("ys_result", result);

    // history
    const history = store.get("ys_history", []);
    history.unshift({
      id: result.id,
      type: isExam ? "模拟考试" : quiz.mode === "wrong" ? "错题重练" : "练习",
      title: quiz.title,
      score: result.score,
      total: result.total,
      durationMs,
      date: result.date
    });
    store.set("ys_history", history.slice(0, 40));

    // wrong book
    const wrong = new Set(store.get("ys_wrong", []));
    detail.forEach((d) => {
      if (d.score >= d.max - 0.0001) wrong.delete(d.questionId);
      else wrong.add(d.questionId);
    });
    store.set("ys_wrong", Array.from(wrong));

    if (quiz.seqKey) store.remove(quiz.seqKey);
    quizStore.remove();
    go("#/result");
  }

  /* ---------- Chart init ---------- */
  function initCharts() {
    if (window.YSCharts) window.YSCharts.initToggles();
  }

  /* ---------- Public ---------- */
  return {
    icon, esc, uid, formatDate, formatDuration, clamp, pct, initials, sample, shuffle,
    store, session, getQuiz: quizStore.get, setQuiz: quizStore.set, removeQuiz: quizStore.remove,
    getUser, setUser, getAdmin, setAdmin, logout, seed, resetDemo,
    getProgress, isDone, markDone, directionProgress, stageProgress, continueCourse, recommendedCourses,
    badge, statusBadge, difficultyBadge, typeLabel, progressBar, emptyState,
    studentHeader, adminShell, courseCard,
    toast, openModal, closeModal, confirmModal, go, initCharts,
    gradeQuestion, gradeQuiz, hasAnswer, poolFor, buildQuiz, quizQuestions, finishQuiz
  };
})();
/* =========================================================
   路由与启动
   ========================================================= */
(function () {
  "use strict";
  const U = window.UI;
  const Student = window.Student;
  const Admin = window.Admin;

  const BOOT = window.YS_BOOT || {};
  if (BOOT.state) {
    const st = BOOT.state;
    if (st.authMode) Student.state.authMode = st.authMode;
    if (st.authRole) Student.state.authRole = st.authRole;
    if (st.profileTab) Student.state.profileTab = st.profileTab;
    if (st.contentTab) Admin.state.contentTab = st.contentTab;
    if (st.questionTab) Admin.state.questionTab = st.questionTab;
    if (st.systemTab) Admin.state.systemTab = st.systemTab;
  }

  /* 每个页面 HTML 的入口映射：路由变化时自动落到对应的文件 */
  const PAGE_FILES = {
    "/home": ["index.html"],
    "/login": ["login.html", "register.html", "forgot.html", "admin/login.html"],
    "/paths": ["route.html"],
    "/practice": ["bank.html"],
    "/quiz": ["practice.html"],
    "/result": ["practice.html"],
    "/wrong-book": ["wrong-book.html"],
    "/interview": ["interview-config.html"],
    "/interview/session": ["interview.html"],
    "/interview/report": ["interview-report.html"],
    "/profile": ["profile.html", "interview-record.html"],
    "/admin": ["admin/dashboard.html"],
    "/admin/content": ["admin/subject.html", "admin/course.html", "admin/route-manage.html"],
    "/admin/questions": ["admin/question.html", "admin/interview-q.html"],
    "/admin/students": ["admin/student.html"],
    "/admin/system": ["admin/user.html", "admin/role.html", "admin/log.html", "admin/setting.html"]
  };

  function currentFile() {
    const parts = location.pathname.split("/");
    const file = parts.pop() || "index.html";
    const dir = parts[parts.length - 1] || "";
    return dir === "admin" ? "admin/" + file : file;
  }

  function resolveFile(file) {
    const inAdmin = /\/admin\/[^/]*$/.test(location.pathname);
    if (file.indexOf("admin/") === 0) return inAdmin ? file.slice(6) : file;
    return inAdmin ? "../" + file : file;
  }

  function targetFiles(path) {
    if (/^\/direction\//.test(path)) return ["route.html"];
    return PAGE_FILES[path] || null;
  }

  function redirectToPageFile(path) {
    const files = targetFiles(path);
    if (!files) return false;
    const cur = currentFile();
    if (files.indexOf(cur) >= 0) return false;
    location.replace(resolveFile(files[0]) + (location.hash || ""));
    return true;
  }

  const routes = [
    { path: "/login", page: "login", mod: Student, title: "登录", public: true },
    { path: "/home", page: "home", mod: Student, title: "首页" },
    { path: "/paths", page: "paths", mod: Student, title: "学习路线" },
    { re: /^\/direction\/([\w-]+)$/, keys: ["id"], page: "direction", mod: Student, title: "方向详情" },
    { path: "/practice", page: "practice", mod: Student, title: "刷题" },
    { path: "/quiz", page: "quiz", mod: Student, title: "答题" },
    { path: "/result", page: "result", mod: Student, title: "练习结果" },
    { path: "/wrong-book", page: "wrongBook", mod: Student, title: "错题本" },
    { path: "/interview", page: "interview", mod: Student, title: "AI 面试" },
    { path: "/interview/session", page: "interviewSession", mod: Student, title: "面试进行中" },
    { path: "/interview/report", page: "interviewReport", mod: Student, title: "面试报告" },
    { path: "/profile", page: "profile", mod: Student, title: "个人中心" },
    { path: "/admin", page: "dashboard", mod: Admin, title: "数据看板", admin: true },
    { path: "/admin/content", page: "content", mod: Admin, title: "内容管理", admin: true },
    { path: "/admin/questions", page: "questions", mod: Admin, title: "题库管理", admin: true },
    { path: "/admin/students", page: "students", mod: Admin, title: "学员管理", admin: true },
    { path: "/admin/system", page: "system", mod: Admin, title: "系统管理", admin: true }
  ];

  function parseHash() {
    const raw = (location.hash || "").replace(/^#/, "") || "/home";
    const parts = raw.split("?");
    const path = parts[0] || "/home";
    const params = {};
    const qs = parts[1] || "";
    new URLSearchParams(qs).forEach((v, k) => { params[k] = v; });
    return { path, params };
  }

  function matchRoute(path) {
    for (const r of routes) {
      if (r.re) {
        const m = r.re.exec(path);
        if (m) {
          const params = {};
          (r.keys || []).forEach((k, i) => { params[k] = decodeURIComponent(m[i + 1]); });
          return { route: r, params };
        }
      } else if (r.path === path) {
        return { route: r, params: {} };
      }
    }
    return null;
  }

  function renderRoute() {
    if (Student && Student.pauseQuizTiming) Student.pauseQuizTiming();
    const { path, params } = parseHash();
    if (redirectToPageFile(path)) return;
    const matched = matchRoute(path);
    if (!matched) {
      location.replace("#/home");
      return;
    }
    const route = matched.route;
    const allParams = Object.assign({}, params, matched.params);
    const user = U.getUser();
    const admin = U.getAdmin();

    if (!route.public) {
      if (route.admin && !admin) {
        U.toast("请使用管理员账号登录后台", "error");
        location.replace("#/login");
        return;
      }
      if (!user) {
        location.replace("#/login");
        return;
      }
    }

    const app = document.getElementById("app");
    if (!app) return;
    const pageFn = route.mod.pages[route.page];
    if (!pageFn) {
      app.innerHTML = `<main class="page"><div class="empty"><h2>页面不存在</h2><p class="muted">请返回首页。</p><a class="btn btn-primary btn-sm mt-12" href="#/home">返回首页</a></div></main>`;
      return;
    }
    app.innerHTML = pageFn(allParams) || "";
    document.title = route.title + " · 云枢智学";
    const after = route.mod.after[route.page];
    if (after) {
      try { after(allParams); } catch (e) { console.error(e); }
    }
    if (BOOT.openForgot && !window.__ysForgotOpened) {
      window.__ysForgotOpened = true;
      const btn = document.querySelector("[data-forgot]");
      if (btn) btn.click();
    }
    if (U.initCharts) U.initCharts();

    // restore scroll after in-page actions
    if (Student.state && Student.state.keepScroll) {
      const y = Student.state.keepScroll;
      Student.state.keepScroll = 0;
      requestAnimationFrame(() => window.scrollTo(0, y));
    } else {
      window.scrollTo(0, 0);
    }
  }

  /* global logout */
  document.addEventListener("click", (e) => {
    const btn = e.target.closest("[data-logout]");
    if (btn) {
      e.preventDefault();
      U.logout();
    }
  });

  /* boot */
  U.seed();
  if (!location.hash) {
    location.hash = "#" + (BOOT.path || (U.getUser() ? "/home" : "/login"));
  }
  window.addEventListener("hashchange", renderRoute);
  window.addEventListener("ys:rerender", renderRoute);
  renderRoute();
})();
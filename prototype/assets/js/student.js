/* =========================================================
   学员端：公共状态、登录、首页、学习路线
   ========================================================= */
window.Student = window.Student || {};
Student.pages = Student.pages || {};
Student.after = Student.after || {};
Student.util = Student.util || {};
Student.state = Student.state || {};

(function () {
  "use strict";
  const D = window.YS_DATA;
  const U = window.UI;
  const S = window.Student;

  /* ---------- shared state ---------- */
  S.state = Object.assign({
    authMode: "login",
    authRole: "student",
    loginMethod: "password",
    codeTimer: null,
    practice: Object.assign(
      { mode: "stage", directionId: "ai", stageId: "ai-s1", courseId: "ai-s1-c1", count: 20, order: "sequence" },
      U.store.get("ys_practice_cfg", null) || {}
    ),
    wrongFilter: "all",
    interview: { directionId: "ai", difficulty: "基础" },
    profileTab: "learning",
    openStages: {},
    keepScroll: 0,
    quizTimer: null,
    interviewTimer: null,
    selection: null,
    judging: false
  }, S.state);

  S.refresh = function () {
    window.dispatchEvent(new CustomEvent("ys:rerender"));
  };

  function newCaptcha() {
    const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    let out = "";
    for (let i = 0; i < 4; i++) out += chars[Math.floor(Math.random() * chars.length)];
    return out;
  }

  /* ---------- shared helpers ---------- */
  S.util.pageHead = function (eyebrow, title, sub, actions) {
    return `<div class="page-head">
      <div>
        ${eyebrow ? `<div class="eyebrow">${U.esc(eyebrow)}</div>` : ""}
        <h1 class="page-title">${U.esc(title)}</h1>
        ${sub ? `<p class="page-sub">${U.esc(sub)}</p>` : ""}
      </div>
      ${actions ? `<div class="flex gap-8 wrap">${actions}</div>` : ""}
    </div>`;
  };

  S.util.currentDirection = function () {
    return D.findDirection(S.state.practice.directionId) || D.directions[0];
  };
  S.util.currentStage = function () {
    const d = S.util.currentDirection();
    return d.stages.find((s) => s.id === S.state.practice.stageId) || d.stages[0];
  };
  S.util.currentCourse = function () {
    const s = S.util.currentStage();
    return s.courses.find((c) => c.id === S.state.practice.courseId) || s.courses[0];
  };
  S.util.syncPractice = function () {
    const d = S.util.currentDirection();
    const s = d.stages.find((x) => x.id === S.state.practice.stageId) || d.stages[0];
    S.state.practice.stageId = s.id;
    const c = s.courses.find((x) => x.id === S.state.practice.courseId) || s.courses[0];
    S.state.practice.courseId = c.id;
  };

  S.util.ring = function (pct) {
    const p = U.clamp(pct, 0, 100);
    const r = 74;
    const c = 2 * Math.PI * r;
    const offset = c - (p / 100) * c;
    return `<div class="ring">
      <svg width="168" height="168" viewBox="0 0 168 168" aria-hidden="true">
        <circle class="ring-track" cx="84" cy="84" r="${r}"></circle>
        <circle class="ring-fill" cx="84" cy="84" r="${r}" stroke-dasharray="${c.toFixed(1)}" stroke-dashoffset="${offset.toFixed(1)}"></circle>
      </svg>
      <div class="ring-label"><strong>${p}%</strong><span>阶段进度</span></div>
    </div>`;
  };

  S.util.bindBili = function () {
    document.querySelectorAll("[data-bili]").forEach((a) => {
      a.addEventListener("click", () => {
        U.toast("已在新窗口打开 B 站，看完回来点「标记学完」", "info");
      });
    });
  };

  /* =========================================================
     登录 / 注册
     ========================================================= */
  S.pages.login = function () {
    const isLogin = S.state.authMode === "login";
    const isAdmin = S.state.authRole === "admin";
    const codeLogin = isAdmin ? false : S.state.loginMethod === "code";
    if (isAdmin && isLogin && !S.state.adminCaptcha) S.state.adminCaptcha = newCaptcha();

    const accountField = `<div class="field">
      <label class="field-label" for="auth-account">手机号或邮箱</label>
      <input class="input" id="auth-account" type="text" placeholder="请输入手机号或邮箱" autocomplete="username">
    </div>`;

    const passwordField = `<div class="field">
      <label class="field-label" for="auth-password">密码</label>
      <input class="input" id="auth-password" type="password" placeholder="请输入密码" autocomplete="current-password">
    </div>`;

    const codeField = (id, hint) => `<div class="field">
      <label class="field-label" for="${id}">验证码</label>
      <div class="input-group">
        <input class="input" id="${id}" type="text" inputmode="numeric" maxlength="6" placeholder="6 位验证码">
        <button class="btn btn-ghost" type="button" id="send-code">获取验证码</button>
      </div>
      ${hint ? `<div class="hint">${U.esc(hint)}</div>` : ""}
    </div>`;

    const captchaField = isAdmin ? `<div class="field">
      <label class="field-label" for="auth-captcha">图形验证码</label>
      <div class="captcha-row">
        <input class="input" id="auth-captcha" type="text" maxlength="6" placeholder="输入右侧验证码" autocomplete="off">
        <button class="captcha-box" id="captcha-refresh" type="button" title="点击刷新验证码" aria-label="刷新图形验证码">
          <span>${S.state.adminCaptcha.split("").join(" ")}</span>
        </button>
      </div>
      <div class="hint">演示环境：点击验证码可刷新，输入不区分大小写。</div>
    </div>` : "";

    const loginForm = isLogin ? `
      <form class="form" id="auth-form" novalidate>
        ${accountField}
        ${codeLogin ? codeField("auth-code", "演示环境验证码：123456") : passwordField}
        ${captchaField}
        ${isAdmin ? "" : `<div class="flex between center">
          <button class="btn btn-ghost btn-sm" type="button" data-login-method="${codeLogin ? "password" : "code"}" style="padding:0;border:0;background:transparent;height:auto">
            ${codeLogin ? "使用密码登录" : "使用验证码登录"}
          </button>
          <button class="btn btn-ghost btn-sm" type="button" data-forgot style="padding:0;border:0;background:transparent;height:auto">忘记密码？</button>
        </div>`}
        <div class="error-text hidden" id="auth-error"></div>
        <button class="btn btn-primary btn-lg btn-block" type="submit">${isAdmin ? "登录管理后台" : "登录"}</button>
      </form>` : `
      <form class="form" id="auth-form" novalidate>
        ${accountField}
        ${codeField("auth-code", "演示环境验证码：123456")}
        ${passwordField}
        <div class="field">
          <label class="field-label" for="auth-confirm">确认密码</label>
          <input class="input" id="auth-confirm" type="password" placeholder="请再次输入密码" autocomplete="new-password">
        </div>
        <label class="check">
          <input type="checkbox" id="auth-agree">
          <span>我已阅读并同意《用户协议》和《隐私政策》，了解学习进度由学员自行标记。</span>
        </label>
        <div class="error-text hidden" id="auth-error"></div>
        <button class="btn btn-primary btn-lg btn-block" type="submit">注册并登录</button>
      </form>`;

    return `<div class="auth">
      <section class="auth-brand">
        <div class="brand">
          <span class="brand-mark">YS</span>
          <span class="brand-text">云枢智学<span class="brand-sub">YUNSHU ACADEMY</span></span>
        </div>
        <div>
          <div class="eyebrow" style="color:#8fc1ff">LEARN · PRACTICE · INTERVIEW</div>
          <h1 class="auth-headline">把学习路线、刷题和 <em>AI 面试</em> 放进一个闭环。</h1>
          <p class="auth-desc">从 B 站课程到阶段练习，再到模拟面试与能力报告。云枢智学帮助你把“学过”变成“学会”，把“学会”变成“能讲清楚”。</p>
          <div class="auth-features">
            <div class="auth-feature">${U.icon("route", 20)}<strong>三条学习路线</strong><span>AI 全栈 / Agent / Java</span></div>
            <div class="auth-feature">${U.icon("clipboard", 20)}<strong>阶段化刷题</strong><span>练习、专项与模拟考试</span></div>
            <div class="auth-feature">${U.icon("mic", 20)}<strong>AI 模拟面试</strong><span>5 题 + 追问 + 能力报告</span></div>
            <div class="auth-feature">${U.icon("chart", 20)}<strong>学习数据可见</strong><span>课程进度、错题与面试历史</span></div>
          </div>
        </div>
        <div class="auth-foot">© 2026 云枢智学 · 交互原型（演示数据，不连接服务端）</div>
      </section>
      <section class="auth-panel">
        <div class="auth-card">
          <div class="auth-title">${isLogin ? (isAdmin ? "管理后台登录" : "欢迎回来") : "创建学员账号"}</div>
          <div class="auth-sub">${isLogin ? (isAdmin ? "使用管理员账号进入内容与学员管理" : "登录后继续你的学习路线") : "注册即可开始学习，一期完全免费"}</div>
          ${isAdmin ? "" : `<div class="auth-tabs">
            <button class="auth-tab ${isLogin ? "active" : ""}" data-auth-tab="login">登录</button>
            <button class="auth-tab ${!isLogin ? "active" : ""}" data-auth-tab="register">注册</button>
          </div>`}
          ${loginForm}
          ${isLogin ? `<div class="role-switch">
            <button class="${!isAdmin ? "active" : ""}" data-role="student">${U.icon("user", 14)} 学员</button>
            <button class="${isAdmin ? "active" : ""}" data-role="admin">${U.icon("shield", 14)} 管理员</button>
          </div>` : ""}
          <div class="auth-demo">
            <strong>演示提示</strong><br>
            学员：任意手机号 / 邮箱 + 任意密码，或验证码 <b>123456</b>。管理员请切换到「管理员」后登录，并输入右侧图形验证码。<br>
            数据保存在本机浏览器，可在「我的 → 账号设置」中重置。
          </div>
        </div>
      </section>
    </div>`;
  };

  S.after.login = function () {
    if (S.state.codeTimer) { clearInterval(S.state.codeTimer); S.state.codeTimer = null; }
    const err = document.getElementById("auth-error");
    const showError = (msg) => {
      if (err) { err.textContent = msg; err.classList.remove("hidden"); }
      else U.toast(msg, "error");
    };

    const refreshCaptcha = () => {
      S.state.adminCaptcha = newCaptcha();
      const box = document.querySelector("#captcha-refresh span");
      if (box) box.textContent = S.state.adminCaptcha.split("").join(" ");
      const input = document.getElementById("auth-captcha");
      if (input) input.value = "";
    };
    const capBtn = document.getElementById("captcha-refresh");
    if (capBtn) capBtn.addEventListener("click", refreshCaptcha);

    document.querySelectorAll("[data-auth-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        S.state.authMode = btn.getAttribute("data-auth-tab");
        if (S.state.authMode === "register") S.state.authRole = "student";
        S.refresh();
      });
    });
    document.querySelectorAll("[data-role]").forEach((btn) => {
      btn.addEventListener("click", () => {
        S.state.authRole = btn.getAttribute("data-role");
        S.refresh();
      });
    });
    document.querySelectorAll("[data-login-method]").forEach((btn) => {
      btn.addEventListener("click", () => {
        S.state.loginMethod = btn.getAttribute("data-login-method");
        S.refresh();
      });
    });

    document.querySelectorAll("[data-forgot]").forEach((btn) => {
      btn.addEventListener("click", () => {
        U.openModal({
          title: "重置密码",
          sub: "通过手机号 / 邮箱验证码重置，演示验证码：123456",
          body: `<div class="form">
            <div class="field"><label class="field-label" for="forgot-account">手机号或邮箱</label><input class="input" id="forgot-account" placeholder="请输入注册账号"></div>
            <div class="field"><label class="field-label" for="forgot-code">验证码</label><input class="input" id="forgot-code" inputmode="numeric" maxlength="6" placeholder="6 位验证码"></div>
            <div class="field"><label class="field-label" for="forgot-pass">新密码</label><input class="input" id="forgot-pass" type="password" placeholder="至少 6 位"></div>
            <div class="hint">演示环境不发送真实短信 / 邮件，输入 123456 即可。</div>
          </div>`,
          actions: [
            { label: "取消", cls: "btn-ghost" },
            { label: "重置密码", cls: "btn-primary", close: false, onClick: () => {
              const acc = (document.getElementById("forgot-account") || {}).value || "";
              const code = (document.getElementById("forgot-code") || {}).value || "";
              const pass = (document.getElementById("forgot-pass") || {}).value || "";
              if (!acc.trim()) return U.toast("请输入手机号或邮箱", "error");
              if (!/^\d{6}$/.test(code)) return U.toast("请输入 6 位验证码（演示：123456）", "error");
              if (pass.length < 6) return U.toast("新密码至少 6 位", "error");
              U.toast("密码已重置（演示）", "success");
              U.closeModal();
            } }
          ]
        });
      });
    });

    const send = document.getElementById("send-code");
    if (send) {
      send.addEventListener("click", () => {
        let left = 60;
        send.disabled = true;
        send.textContent = left + "s 后重发";
        U.toast("验证码已发送（演示：123456）", "success");
        S.state.codeTimer = setInterval(() => {
          left -= 1;
          if (left <= 0) {
            clearInterval(S.state.codeTimer);
            S.state.codeTimer = null;
            send.disabled = false;
            send.textContent = "获取验证码";
          } else {
            send.textContent = left + "s 后重发";
          }
        }, 1000);
      });
    }

    const form = document.getElementById("auth-form");
    if (!form) return;
    form.addEventListener("submit", (e) => {
      e.preventDefault();
      const account = (document.getElementById("auth-account") || {}).value || "";
      const password = (document.getElementById("auth-password") || {}).value || "";
      const code = (document.getElementById("auth-code") || {}).value || "";
      const confirm = (document.getElementById("auth-confirm") || {}).value || "";
      const agree = document.getElementById("auth-agree");
      const adminLogin = S.state.authRole === "admin";
      if (!account.trim()) return showError("请输入手机号或邮箱");
      if (adminLogin) {
        const captcha = (document.getElementById("auth-captcha") || {}).value || "";
        if (captcha.trim().toUpperCase() !== S.state.adminCaptcha) {
          refreshCaptcha();
          return showError("图形验证码错误，请重新输入");
        }
      }
      if (S.state.authMode === "register") {
        if (!/^\d{6}$/.test(code)) return showError("请输入 6 位验证码（演示：123456）");
        if (password.length < 6) return showError("密码至少 6 位");
        if (password !== confirm) return showError("两次输入的密码不一致");
        if (agree && !agree.checked) return showError("请先阅读并同意用户协议与隐私政策");
        U.store.remove("ys_admin");
        U.setUser({ name: "林同学", account: account.trim(), role: "student", joined: U.formatDate(new Date(), false) });
        U.toast("注册成功，已为你生成默认昵称", "success");
        U.go("#/home");
        return;
      }
      if (!adminLogin && S.state.loginMethod === "code") {
        if (!/^\d{6}$/.test(code)) return showError("请输入 6 位验证码（演示：123456）");
      } else if (!password) {
        return showError("请输入密码");
      }
      if (adminLogin) {
        const admin = { name: "超级管理员", account: account.trim(), role: "超级管理员" };
        S.state.adminCaptcha = "";
        U.setAdmin(admin);
        U.setUser({ name: admin.name, account: admin.account, role: "admin" });
        U.toast("已进入管理后台", "success");
        U.go("#/admin");
      } else {
        U.store.remove("ys_admin");
        U.setUser({ name: "林同学", account: account.trim(), role: "student", joined: "2026-10-12" });
        U.toast("登录成功", "success");
        U.go("#/home");
      }
    });
  };

  /* =========================================================
     首页
     ========================================================= */
  S.pages.home = function () {
    const user = U.getUser() || { name: "林同学" };
    const cc = U.continueCourse();
    const stage = D.findStage(cc.stageId);
    const sp = U.stageProgress(stage);
    const completed = D.requiredCourses.filter((c) => U.isDone(c.id)).length;
    const history = U.store.get("ys_history", []);
    const interviews = U.store.get("ys_interviews", []);
    const wrong = U.store.get("ys_wrong", []);
    const recs = U.recommendedCourses().slice(0, 4);

    const dirCards = D.directions.map((d) => {
      const p = U.directionProgress(d);
      return `<a class="card card-hover dir-card theme-${d.theme}" href="#/direction/${d.id}">
        <span class="dir-icon">${U.icon(d.icon, 22)}</span>
        <h3 class="dir-title">${U.esc(d.name)}</h3>
        <p class="dir-desc">${U.esc(d.tagline)} · ${U.esc(d.desc.slice(0, 34))}…</p>
        <div class="dir-meta"><span><strong>${d.stages.length}</strong> 阶段</span><span><strong>${d.stages.flatMap((s) => s.courses).filter((c) => c.required).length}</strong> 门必修</span></div>
        <div class="dir-progress">
          <div class="progress-label"><span>学习进度</span><strong>${p.pct}%</strong></div>
          ${U.progressBar(p.pct)}
        </div>
      </a>`;
    }).join("");

    return `${U.studentHeader("home")}
    <main class="page">
      <section class="hero">
        <div class="hero-inner">
          <div>
            <div class="eyebrow">${U.icon("sparkles", 13)} 继续学习</div>
            <h1 class="hero-title">${U.esc(user.name)}，接着上次的进度继续。</h1>
            <p class="hero-sub">${U.esc(cc.name)} · ${U.esc(stage.name)} · 已学完 ${sp.done} / ${sp.total} 门必修课</p>
            <div class="hero-actions">
              <a class="btn btn-white btn-lg" href="#/direction/${cc.directionId}">${U.icon("play", 16)} 继续学习</a>
              <button class="btn btn-ghost btn-lg" style="color:#fff;border-color:rgba(255,255,255,.28)" data-mark-done="${cc.id}">
                ${U.isDone(cc.id) ? U.icon("check", 16) + " 已学完" : "标记学完"}
              </button>
            </div>
            <div class="hero-meta">
              <div><strong>${completed}</strong><span>已学完必修课</span></div>
              <div><strong>${history.length}</strong><span>刷题记录</span></div>
              <div><strong>${wrong.length}</strong><span>待复习错题</span></div>
              <div><strong>${interviews.length}</strong><span>AI 面试</span></div>
            </div>
          </div>
          <div class="hero-art">${S.util.ring(sp.pct)}</div>
        </div>
      </section>

      <div class="section">
        <div class="section-head">
          <div><h2 class="section-title">学习方向</h2><p class="section-sub">三条路线，按阶段推进，不强制学习顺序</p></div>
          <a class="btn btn-ghost btn-sm" href="#/paths">查看全部 ${U.icon("arrowRight", 14)}</a>
        </div>
        <div class="grid grid-3">${dirCards}</div>
      </div>

      <div class="section">
        <div class="section-head">
          <div><h2 class="section-title">推荐课程</h2><p class="section-sub">运营手动指定，适合作为下一步</p></div>
        </div>
        <div class="grid grid-4">${recs.map((c) => U.courseCard(c)).join("")}</div>
      </div>

      <div class="section">
        <div class="grid grid-3">
          <div class="card card-pad">
            <div class="flex between center"><span class="badge badge-blue">${U.icon("clipboard", 12)} 刷题</span><span class="small muted">练习 / 专项 / 模考</span></div>
            <h3 style="font-size:16px;font-weight:800;margin-top:12px">用 20 道题检验一个阶段</h3>
            <p class="small muted mt-4">判断、单选、多选、简答，整卷提交后统一评分。</p>
            <a class="btn btn-secondary btn-sm mt-12" href="#/practice">去刷题 ${U.icon("arrowRight", 13)}</a>
          </div>
          <div class="card card-pad">
            <div class="flex between center"><span class="badge badge-purple">${U.icon("mic", 12)} AI 面试</span><span class="small muted">5 题 + 追问</span></div>
            <h3 style="font-size:16px;font-weight:800;margin-top:12px">把学过的内容讲出来</h3>
            <p class="small muted mt-4">文字作答或录音转文字，结束后生成能力报告。</p>
            <a class="btn btn-secondary btn-sm mt-12" href="#/interview">开始面试 ${U.icon("arrowRight", 13)}</a>
          </div>
          <div class="card card-pad">
            <div class="flex between center"><span class="badge badge-green">${U.icon("target", 12)} 错题本</span><span class="small muted">${wrong.length} 道待复习</span></div>
            <h3 style="font-size:16px;font-weight:800;margin-top:12px">答错的题，自动收进来</h3>
            <p class="small muted mt-4">按课程聚合，支持重练；答对后自动移出。</p>
            <a class="btn btn-secondary btn-sm mt-12" href="#/wrong-book">查看错题 ${U.icon("arrowRight", 13)}</a>
          </div>
        </div>
      </div>
    </main>`;
  };

  S.after.home = function () {
    document.querySelectorAll("[data-mark-done]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.getAttribute("data-mark-done");
        const next = !U.isDone(id);
        U.markDone(id, next);
        U.toast(next ? "已标记学完，阶段进度已更新" : "已取消学完标记", next ? "success" : "info");
        S.state.keepScroll = window.scrollY;
        S.refresh();
      });
    });
    S.util.bindBili();
  };

  /* =========================================================
     学习路线
     ========================================================= */
  S.pages.paths = function () {
    const cards = D.directions.map((d) => {
      const p = U.directionProgress(d);
      const stages = d.stages.map((s) => `<span class="badge badge-outline">${U.esc(s.name)}</span>`).join("");
      return `<article class="card card-hover" style="padding:24px;display:flex;flex-direction:column;gap:14px">
        <div class="flex between center">
          <span class="dir-icon theme-${d.theme}" style="background:var(--dir-color)">${U.icon(d.icon, 22)}</span>
          <span class="badge ${p.pct >= 100 ? "badge-green" : "badge-blue"}">${p.pct}% 已完成</span>
        </div>
        <div>
          <h2 style="font-size:20px;font-weight:800">${U.esc(d.name)}</h2>
          <p class="muted" style="font-size:13px;margin-top:6px">${U.esc(d.desc)}</p>
        </div>
        <div class="flex gap-6 wrap">${stages}</div>
        <div class="flex between center" style="margin-top:auto;padding-top:10px;border-top:1px dashed var(--line)">
          <span class="small muted">${d.stages.length} 个阶段 · ${d.stages.flatMap((s) => s.courses).filter((c) => c.required).length} 门必修</span>
          <a class="btn btn-primary btn-sm" href="#/direction/${d.id}">进入路线 ${U.icon("arrowRight", 13)}</a>
        </div>
      </article>`;
    }).join("");

    return `${U.studentHeader("paths")}
    <main class="page">
      ${S.util.pageHead("LEARNING PATHS", "学习路线", "先选方向，再按阶段推进。课程关联 B 站合集，点击后在新窗口观看。", `<a class="btn btn-ghost btn-sm" href="#/practice">${U.icon("clipboard", 14)} 去刷题</a>`)}
      <div class="note blue mb-16">${U.icon("info", 14)} 一期只上线 34 门必修课；选修课标记为「二期」，学习进度只统计必修课。</div>
      <div class="grid" style="gap:18px">${cards}</div>
      <div class="section">
        <div class="card card-pad">
          <h3 style="font-size:16px;font-weight:800">怎么学？</h3>
          <div class="grid grid-3 mt-16">
            <div><span class="badge badge-blue">01</span><h4 class="mt-8" style="font-size:14px;font-weight:800">选方向与阶段</h4><p class="small muted mt-4">三条路线覆盖 AI 全栈、Agent 与 Java 后端。</p></div>
            <div><span class="badge badge-blue">02</span><h4 class="mt-8" style="font-size:14px;font-weight:800">看课并标记学完</h4><p class="small muted mt-4">课程跳转 B 站，回到平台手动标记「学完」。</p></div>
            <div><span class="badge badge-blue">03</span><h4 class="mt-8" style="font-size:14px;font-weight:800">刷题与模拟面试</h4><p class="small muted mt-4">阶段练习、模拟考试、错题重练与 AI 面试形成闭环。</p></div>
          </div>
        </div>
      </div>
    </main>`;
  };

  /* =========================================================
     方向详情
     ========================================================= */
  S.pages.direction = function (params) {
    const d = D.findDirection(params && params.id) || D.directions[0];
    const p = U.directionProgress(d);
    const firstIncomplete = d.stages.find((s) => U.stageProgress(s).pct < 100) || d.stages[0];
    const openMap = S.state.openStages;

    const stages = d.stages.map((s, idx) => {
      const sp = U.stageProgress(s);
      const open = openMap[s.id] === undefined ? s.id === firstIncomplete.id : openMap[s.id];
      return `<section class="card stage ${open ? "open" : ""}" data-stage="${s.id}" id="${s.id}">
        <div class="stage-head ${sp.pct >= 100 ? "done" : ""}" data-toggle-stage="${s.id}">
          <span class="stage-index">${sp.pct >= 100 ? U.icon("check", 15) : String(idx + 1).padStart(2, "0")}</span>
          <div class="stage-title-wrap">
            <div class="stage-title">${U.esc(s.name)}</div>
            <div class="stage-meta"><span>${s.courses.filter((c) => c.required).length} 门必修</span><span>已学完 ${sp.done} / ${sp.total}</span></div>
          </div>
          <div class="stage-progress">
            <div class="progress-label"><span>进度</span><strong>${sp.pct}%</strong></div>
            ${U.progressBar(sp.pct)}
          </div>
          <span class="stage-chevron">${U.icon("chevronDown", 18)}</span>
        </div>
        <div class="stage-body">
          <div class="stage-courses">${s.courses.map((c) => U.courseCard(c)).join("")}</div>
          <div class="flex gap-8 mt-16">
            <a class="btn btn-ghost btn-sm" href="#/practice" data-practice-stage="${s.id}">${U.icon("clipboard", 14)} 练习本阶段</a>
            <span class="small muted" style="align-self:center">练习从本阶段所有已上架课程抽题</span>
          </div>
        </div>
      </section>`;
    }).join("");

    return `${U.studentHeader("paths")}
    <main class="page">
      <div class="mb-16"><a class="link small" href="#/paths">${U.icon("arrowLeft", 13)} 返回学习路线</a></div>
      <section class="hero dir-hero theme-${d.theme}">
        <div class="dir-hero-main">
          <span class="dir-hero-icon">${U.icon(d.icon, 28)}</span>
          <div>
            <div class="eyebrow" style="color:#9fc7ff">${U.esc(d.tagline)}</div>
            <h1 class="dir-hero-title">${U.esc(d.name)}</h1>
            <p class="dir-hero-desc">${U.esc(d.desc)}</p>
            <div class="dir-hero-stats">
              <div><strong>${d.stages.length}</strong><span>阶段</span></div>
              <div><strong>${d.stages.flatMap((s) => s.courses).filter((c) => c.required).length}</strong><span>必修课</span></div>
              <div><strong>${p.pct}%</strong><span>总进度</span></div>
            </div>
          </div>
        </div>
        <div class="hero-actions" style="margin-top:0;flex-direction:column;align-items:stretch;min-width:150px">
          <a class="btn btn-white btn-block" href="#/practice">${U.icon("clipboard", 15)} 阶段练习</a>
          <a class="btn btn-ghost btn-block" style="color:#fff;border-color:rgba(255,255,255,.28)" href="#/interview">${U.icon("mic", 15)} AI 面试</a>
        </div>
      </section>

      <div class="layout-rail mt-20">
        <div>${stages}</div>
        <aside class="rail">
          <div class="card rail-card">
            <div class="rail-title">总体进度</div>
            <div class="flex between center mb-8"><span class="small muted">已学完必修课</span><strong>${p.done} / ${p.total}</strong></div>
            ${U.progressBar(p.pct)}
            <div class="hint mt-8">阶段进度 = 已学完必修课 / 阶段内已上架必修课</div>
          </div>
          <div class="card rail-card">
            <div class="rail-title">阶段导航</div>
            <div class="rail-nav">
              ${d.stages.map((s, i) => {
                const sp = U.stageProgress(s);
                return `<button class="${sp.pct >= 100 ? "" : ""}" data-scroll-to="${s.id}" style="text-align:left;border:0;background:transparent;width:100%"><span class="num">${i + 1}</span><span class="grow">${U.esc(s.name)}</span><span class="small ${sp.pct >= 100 ? "muted" : ""}" style="color:${sp.pct >= 100 ? "var(--aqua)" : "var(--ink-3)"}">${sp.pct}%</span></button>`;
              }).join("")}
            </div>
          </div>
          <div class="card rail-card">
            <div class="rail-title">学习提示</div>
            <ul class="dot-list small">
              <li>课程在新窗口打开 B 站，看完回来标记学完。</li>
              <li>标记可撤销，阶段进度会同步更新。</li>
              <li>选修课一期暂不开放学习进度。</li>
            </ul>
          </div>
        </aside>
      </div>
    </main>`;
  };

  S.after.direction = function () {
    document.querySelectorAll("[data-toggle-stage]").forEach((head) => {
      head.addEventListener("click", () => {
        const stage = head.closest(".stage");
        if (!stage) return;
        stage.classList.toggle("open");
        const id = head.getAttribute("data-toggle-stage");
        S.state.openStages[id] = stage.classList.contains("open");
      });
    });
    document.querySelectorAll("[data-scroll-to]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.getAttribute("data-scroll-to");
        const stage = document.getElementById(id);
        if (!stage) return;
        stage.classList.add("open");
        S.state.openStages[id] = true;
        stage.scrollIntoView({ behavior: "smooth", block: "start" });
      });
    });
    document.querySelectorAll("[data-mark-done]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.getAttribute("data-mark-done");
        const next = !U.isDone(id);
        U.markDone(id, next);
        U.toast(next ? "已标记学完" : "已取消学完标记", next ? "success" : "info");
        S.state.keepScroll = window.scrollY;
        S.refresh();
      });
    });
    document.querySelectorAll("[data-practice-stage]").forEach((a) => {
      a.addEventListener("click", () => {
        const stageId = a.getAttribute("data-practice-stage");
        const stage = D.findStage(stageId);
        if (stage) {
          S.state.practice.directionId = stage.directionId;
          S.state.practice.stageId = stage.id;
          S.state.practice.courseId = stage.courses[0].id;
          S.state.practice.mode = "stage";
        }
      });
    });
    S.util.bindBili();
  };
})();
/* =========================================================
   学员端：AI 面试入口、面试进行、面试报告
   ========================================================= */
(function () {
  "use strict";
  const D = window.YS_DATA;
  const U = window.UI;
  const S = window.Student;

  function getSession() { return U.session.get("ys_interview_session", null); }
  function getReportById(id) {
    return U.store.get("ys_reports", []).find((r) => r.id === id) || null;
  }
  function currentReport() {
    return U.session.get("ys_interview_report", null);
  }

  function buildInterviewSession(directionId, difficulty) {
    const all = D.interviewQuestions.filter((q) => q.directionId === directionId);
    let picked = all.filter((q) => q.difficulty === difficulty);
    if (picked.length < 5) picked = picked.concat(all.filter((q) => !picked.includes(q)));
    picked = picked.slice(0, 5);
    return {
      id: U.uid("interview"),
      directionId,
      difficulty,
      questionIds: picked.map((q) => q.id),
      index: 0,
      answers: {},
      startedAt: Date.now()
    };
  }

  function scoreOne(text, q) {
    const t = String(text || "").trim();
    if (!t) return 0;
    const points = q.scorePoints || [];
    const hits = points.filter((p) => t.includes(p)).length;
    const lenScore = Math.min(8, t.length / 28);
    return Math.min(20, Math.round(6 + lenScore + hits * 2));
  }

  function buildReport(session) {
    const questions = session.questionIds.map((id) => D.findInterviewQuestion(id)).filter(Boolean);
    const scores = questions.map((q, i) => {
      const a = session.answers[i] || {};
      const mainScore = scoreOne(a.main, q);
      const followScore = a.follow ? scoreOne(a.follow, q) : 0;
      return Math.min(20, Math.round(mainScore + followScore * 0.35));
    });
    const total = scores.reduce((a, b) => a + b, 0);
    const knowledge = U.clamp(Math.round(total * 0.6 + 34), 0, 100);
    const project = U.clamp(Math.round(total * 0.55 + 30), 0, 100);
    const expression = U.clamp(Math.round(total * 0.58 + 33), 0, 100);
    const dir = D.findDirection(session.directionId);

    const comments = questions.map((q, i) => {
      const s = scores[i];
      if (s >= 16) return "回答结构完整，能结合具体实践展开，建议再补充量化结果。";
      if (s >= 12) return "覆盖了主要要点，但细节、取舍和结果还可以更具体。";
      if (s >= 8) return "回答偏简略，建议按“背景—方案—结果”展开，并说明你的个人贡献。";
      return "回答内容较少，建议先搭结构，再补充一个具体案例。";
    });

    return {
      id: U.uid("report"),
      interviewId: session.id,
      directionId: session.directionId,
      directionName: dir ? dir.name : "AI 面试",
      difficulty: session.difficulty,
      date: U.formatDate(),
      questionIds: session.questionIds,
      answers: session.answers,
      scores,
      total,
      abilities: [
        { name: "基础知识", value: knowledge },
        { name: "项目经验", value: project },
        { name: "表达逻辑", value: expression }
      ],
      comments,
      strengths: ["能围绕问题给出结构化回答", "对核心概念理解较清晰", "有项目实践意识"],
      weaknesses: ["部分回答缺少量化结果", "追问时展开不够", "复杂场景的取舍说明不足"],
      suggestions: ["用 STAR 结构组织项目经历", "准备 2–3 个可深挖的项目案例", "练习在 2 分钟内讲清一个技术方案"]
    };
  }

  function finalizeInterview(report) {
    const reports = U.store.get("ys_reports", []);
    reports.unshift(report);
    U.store.set("ys_reports", reports.slice(0, 30));
    const list = U.store.get("ys_interviews", []);
    list.unshift({
      id: report.interviewId,
      reportId: report.id,
      directionName: report.directionName,
      difficulty: report.difficulty,
      total: report.total,
      date: report.date
    });
    U.store.set("ys_interviews", list.slice(0, 30));
    U.session.set("ys_interview_report", report);
    U.session.remove("ys_interview_generating");
    U.session.remove("ys_interview_session");
    U.go("#/interview/report");
  }

  /* =========================================================
     面试入口
     ========================================================= */
  S.pages.interview = function () {
    const state = S.state.interview;
    const dir = D.findDirection(state.directionId) || D.directions[0];
    const pool = D.interviewQuestions.filter((q) => q.directionId === dir.id);
    const difficulty = state.difficulty;

    const dirCards = D.directions.map((d) => {
      const active = d.id === dir.id;
      return `<button class="card card-hover card-pad" data-interview-dir="${d.id}" style="text-align:left;border-color:${active ? "var(--brand)" : "var(--line)"};box-shadow:${active ? "0 0 0 1px var(--brand) inset" : "var(--shadow-xs)"}">
        <div class="flex between center">
          <span class="dir-icon theme-${d.theme}" style="background:var(--dir-color)">${U.icon(d.icon, 19)}</span>
          ${active ? U.badge("已选择", "badge-blue") : ""}
        </div>
        <h3 style="font-size:15px;font-weight:800;margin-top:10px">${U.esc(d.name)}</h3>
        <p class="small muted mt-4">${U.esc(d.tagline)}</p>
      </button>`;
    }).join("");

    return `${U.studentHeader("interview")}
    <main class="page">
      ${S.util.pageHead("AI INTERVIEW", "AI 模拟面试", "固定 5 题、每题最多 1 次追问；文字作答，支持浏览器录音转文字。", `<a class="btn btn-ghost btn-sm" href="#/profile?tab=interviews">${U.icon("clock", 14)} 面试记录</a>`)}
      <section class="hero interview-hero">
        <div>
          <div class="eyebrow">${U.icon("mic", 13)} 面试练习</div>
          <h1 class="hero-title" style="font-size:28px">把“学过”讲成“会做”。</h1>
          <p class="hero-sub">选择方向与难度，完成 5 道主问题与追问。交卷后生成总分、三项能力分与逐题点评。</p>
          <div class="interview-steps mt-16" style="color:#fff">
            <span class="interview-step active" style="background:rgba(255,255,255,.12);color:#cfe4ff"><span class="num">1</span>选择方向</span>
            <span class="interview-step" style="background:rgba(255,255,255,.08);color:rgba(255,255,255,.7)"><span class="num">2</span>录音告知</span>
            <span class="interview-step" style="background:rgba(255,255,255,.08);color:rgba(255,255,255,.7)"><span class="num">3</span>5 题作答</span>
            <span class="interview-step" style="background:rgba(255,255,255,.08);color:rgba(255,255,255,.7)"><span class="num">4</span>生成报告</span>
          </div>
        </div>
        <div class="hero-art" style="justify-content:flex-end">
          <div style="text-align:center">
            <div style="width:150px;height:150px;border-radius:50%;background:rgba(255,255,255,.08);border:1px solid rgba(255,255,255,.16);display:flex;align-items:center;justify-content:center;margin:0 auto">
              ${U.icon("mic", 56)}
            </div>
            <div class="small" style="color:rgba(235,243,255,.55);margin-top:12px">约 20–30 分钟 · 进度保留 24 小时</div>
          </div>
        </div>
      </section>

      <div class="layout-rail mt-20">
        <div>
          <div class="card card-pad mb-16">
            <div class="flex between center mb-12">
              <div><div class="card-title">选择面试方向</div><div class="card-sub">岗位按方向默认，轮次默认初试</div></div>
              <span class="badge badge-outline">${pool.length} 道演示题</span>
            </div>
            <div class="grid grid-3">${dirCards}</div>
          </div>

          <div class="card card-pad mb-16">
            <div class="card-title">选择难度</div>
            <div class="chip-group mt-12">
              ${["基础", "进阶"].map((d) => `<button class="chip ${difficulty === d ? "active" : ""}" data-interview-diff="${d}">${d}</button>`).join("")}
            </div>
            <div class="hint mt-8">基础偏概念与经历，进阶偏方案设计与排查；若某难度题目不足，会自动从同方向补齐。</div>
          </div>

          <div class="card card-pad">
            <div class="card-title">面试规则</div>
            <div class="grid grid-2 mt-12" style="gap:12px">
              <div class="flex gap-10"><span class="record-icon">${U.icon("list", 16)}</span><div><div class="small" style="font-weight:800">固定 5 题</div><div class="tiny muted">每题最多 1 次追问</div></div></div>
              <div class="flex gap-10"><span class="record-icon">${U.icon("mic", 16)}</span><div><div class="small" style="font-weight:800">文字 / 录音转文字</div><div class="tiny muted">录音只用于转写，转写后立即删除</div></div></div>
              <div class="flex gap-10"><span class="record-icon">${U.icon("clock", 16)}</span><div><div class="small" style="font-weight:800">进度保留 24 小时</div><div class="tiny muted">超时作废，可随时退出</div></div></div>
              <div class="flex gap-10"><span class="record-icon">${U.icon("chart", 16)}</span><div><div class="small" style="font-weight:800">能力分权重</div><div class="tiny muted">基础 40 / 项目 35 / 表达 25</div></div></div>
            </div>
            <div class="note green mt-16">${U.icon("shield", 14)} 开始前会弹窗告知录音用途，确认后才能进入面试。</div>
          </div>
        </div>

        <aside class="rail">
          <div class="card rail-card">
            <div class="rail-title">本次面试</div>
            <div class="kv"><span>方向</span><strong>${U.esc(dir.name)}</strong></div>
            <div class="kv"><span>岗位</span><strong>按方向默认</strong></div>
            <div class="kv"><span>难度</span><strong>${U.esc(difficulty)}</strong></div>
            <div class="kv"><span>轮次</span><strong>初试</strong></div>
            <div class="kv"><span>题量</span><strong>5 题 + 追问</strong></div>
            <button class="btn btn-primary btn-block mt-16" id="start-interview">${U.icon("play", 15)} 开始面试</button>
            <p class="tiny muted mt-8" style="text-align:center">第 1 题开始后不可修改已提交答案</p>
          </div>
          <div class="card rail-card">
            <div class="rail-title">历史面试</div>
            ${(U.store.get("ys_interviews", []).slice(0, 3).map((i) => `<div class="flex between center" style="padding:7px 0;border-bottom:1px dashed var(--line)"><div><div class="small" style="font-weight:700">${U.esc(i.directionName)}</div><div class="tiny muted">${U.esc(i.date)}</div></div><strong>${i.total}</strong></div>`).join("")) || `<p class="small muted">还没有面试记录</p>`}
          </div>
        </aside>
      </div>
    </main>`;
  };

  S.after.interview = function () {
    document.querySelectorAll("[data-interview-dir]").forEach((btn) => {
      btn.addEventListener("click", () => {
        S.state.interview.directionId = btn.getAttribute("data-interview-dir");
        S.refresh();
      });
    });
    document.querySelectorAll("[data-interview-diff]").forEach((btn) => {
      btn.addEventListener("click", () => {
        S.state.interview.difficulty = btn.getAttribute("data-interview-diff");
        S.refresh();
      });
    });
    const start = document.getElementById("start-interview");
    if (start) start.addEventListener("click", () => {
      U.openModal({
        title: "录音用途告知",
        sub: "开始前请确认",
        body: `<div class="note blue" style="font-size:12px">
          ${U.icon("shield", 15)} 本次面试支持浏览器录音转文字。录音仅用于实时转写，转写完成后立即删除，平台只保存转写文本。<br><br>
          面试过程中请勿录入与面试无关的敏感个人信息。点击「同意并开始」即表示你已了解并同意上述用途。
        </div>`,
        actions: [
          { label: "取消", cls: "btn-ghost" },
          { label: "同意并开始", cls: "btn-primary", onClick: () => {
            const s = buildInterviewSession(S.state.interview.directionId, S.state.interview.difficulty);
            U.session.set("ys_interview_session", s);
            U.session.remove("ys_interview_generating");
            U.go("#/interview/session");
          } }
        ]
      });
    });
  };

  /* =========================================================
     面试进行页
     ========================================================= */
  S.pages.interviewSession = function () {
    const gen = U.session.get("ys_interview_generating", null);
    if (gen) {
      return `${U.studentHeader("interview")}
      <main class="page">
        <div class="card generating">
          <div class="spinner"></div>
          <h2>正在生成面试报告</h2>
          <p>AI 正在整理逐题点评、能力分与建议，请稍候。</p>
          <div class="generating-steps">
            <div class="generating-step done">${U.icon("check", 14)} 汇总 5 道主问题与追问</div>
            <div class="generating-step done">${U.icon("check", 14)} 计算基础知识 / 项目经验 / 表达逻辑</div>
            <div class="generating-step">${U.icon("refresh", 14)} 生成优势、不足与建议</div>
          </div>
        </div>
      </main>`;
    }
    const session = getSession();
    if (!session) {
      return `${U.studentHeader("interview")}<main class="page">${U.emptyState("mic", "没有进行中的面试", "返回面试入口重新选择方向与难度。", `<a class="btn btn-primary btn-sm" href="#/interview">去面试</a>`)}</main>`;
    }
    const questions = session.questionIds.map((id) => D.findInterviewQuestion(id)).filter(Boolean);
    const idx = U.clamp(session.index || 0, 0, questions.length - 1);
    const q = questions[idx];
    const a = session.answers[idx] || {};
    const hasMain = !!a.main;
    const hasFollow = !!a.follow;
    const dir = D.findDirection(session.directionId);

    const steps = questions.map((_, i) => {
      const done = i < idx || (i === idx && hasFollow);
      const active = i === idx && !done;
      return `<span class="interview-step ${done ? "done" : active ? "active" : ""}"><span class="num">${done ? "✓" : i + 1}</span>第 ${i + 1} 题</span>`;
    }).join("");

    return `${U.studentHeader("interview")}
    <main class="page narrow">
      <div class="page-head">
        <div>
          <div class="eyebrow">AI INTERVIEW · ${U.esc(dir ? dir.name : "AI 面试")} · ${U.esc(session.difficulty)}</div>
          <h1 class="page-title" style="font-size:24px">第 ${idx + 1} / ${questions.length} 题</h1>
          <p class="page-sub">每题提交后不可修改；退出后进度保留 24 小时。</p>
        </div>
        <button class="btn btn-ghost btn-sm" data-exit-interview>${U.icon("logout", 14)} 退出面试</button>
      </div>
      <div class="interview-steps mb-16">${steps}</div>

      <div class="card interview-card">
        <div class="flex between center mb-12">
          <div class="flex gap-6">${U.badge(`第 ${idx + 1} 题`, "badge-blue")}${U.badge(session.difficulty, "badge-amber")}${U.badge("岗位：按方向默认", "badge-outline")}</div>
          <span class="small muted">${hasMain ? "已作答" : "待作答"}</span>
        </div>
        <div class="interview-question">${U.esc(q.question)}</div>
        <div class="interview-question-sub">建议用 2–3 分钟回答，先给结论，再讲背景、方案和结果。</div>

        ${hasMain ? `<div class="review-block mt-16"><b>你的回答</b>${U.esc(a.main)}</div>` : `<div class="field mt-16">
          <label class="field-label" for="interview-main">你的回答</label>
          <textarea class="textarea" id="interview-main" placeholder="输入你的回答，或点击下方「录音转文字」……"></textarea>
          <div class="transcript-actions">
            <button class="btn btn-ghost btn-sm" data-record-main>${U.icon("mic", 14)} 录音转文字</button>
            <span class="small muted" data-record-hint>录音仅用于转写，转写后立即删除</span>
          </div>
        </div>`}

        ${hasMain && !hasFollow ? `<div class="followup">
          <div class="followup-title">${U.icon("sparkles", 15)} AI 追问（本题仅 1 次）</div>
          <p>${U.esc(q.followUp)}</p>
          <div class="field mt-12">
            <textarea class="textarea" id="interview-follow" style="min-height:96px" placeholder="补充你的回答……"></textarea>
          </div>
          <div class="flex between center mt-8">
            <span class="tiny muted">追问不单独计分，但会影响本题评分与点评。</span>
            <button class="btn btn-primary btn-sm" data-submit-follow>提交追问 ${U.icon("arrowRight", 13)}</button>
          </div>
        </div>` : ""}

        ${hasMain && hasFollow ? `<div class="note green mt-16">${U.icon("check", 14)} 本题已完成，继续下一题。</div>` : ""}

        <div class="flex between center mt-20">
          <span class="small muted">${hasMain ? "本题主回答已保存" : "提交主回答后才能看到追问"}</span>
          ${!hasMain ? `<button class="btn btn-primary" data-submit-main>提交回答 ${U.icon("arrowRight", 15)}</button>` : hasFollow ? `<button class="btn btn-primary" data-next-interview>${idx >= questions.length - 1 ? "完成面试" : "下一题"} ${U.icon("arrowRight", 15)}</button>` : ""}
        </div>
      </div>

      <div class="note blue mt-16">${U.icon("info", 14)} 当前进度已自动保存。关闭页面后 24 小时内可继续；超时本轮作废。</div>
    </main>`;
  };

  S.after.interviewSession = function () {
    if (S.state.interviewTimer) { clearTimeout(S.state.interviewTimer); S.state.interviewTimer = null; }
    const gen = U.session.get("ys_interview_generating", null);
    if (gen) {
      S.state.interviewTimer = setTimeout(() => finalizeInterview(gen.report), 1800);
      return;
    }
    const session = getSession();
    if (!session) return;
    const questions = session.questionIds.map((id) => D.findInterviewQuestion(id)).filter(Boolean);
    const idx = U.clamp(session.index || 0, 0, questions.length - 1);
    const q = questions[idx];

    document.querySelectorAll("[data-record-main]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const ta = document.getElementById("interview-main");
        if (!ta) return;
        btn.disabled = true;
        const hint = document.querySelector("[data-record-hint]");
        if (hint) hint.innerHTML = `<span class="recording-dot"></span> 正在录音并转写…`;
        setTimeout(() => {
          const sample = q.reference ? q.reference.replace(/^.*?：/, "").slice(0, 110) : "我会先说明背景，再讲具体方案与结果。";
          ta.value = sample;
          btn.disabled = false;
          if (hint) hint.textContent = "录音仅用于转写，转写后已删除";
          U.toast("转写完成，原始录音已删除", "success");
        }, 1200);
      });
    });

    document.querySelectorAll("[data-submit-main]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const ta = document.getElementById("interview-main");
        const text = ta ? ta.value.trim() : "";
        if (text.length < 8) return U.toast("请至少输入 8 个字，或使用录音转文字", "error");
        session.answers[idx] = Object.assign({}, session.answers[idx], { main: text });
        U.session.set("ys_interview_session", session);
        S.refresh();
      });
    });

    document.querySelectorAll("[data-submit-follow]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const ta = document.getElementById("interview-follow");
        const text = ta ? ta.value.trim() : "";
        if (text.length < 4) return U.toast("请补充追问回答", "error");
        session.answers[idx] = Object.assign({}, session.answers[idx], { follow: text });
        U.session.set("ys_interview_session", session);
        if (idx >= questions.length - 1) {
          finishInterview(session);
        } else {
          session.index = idx + 1;
          U.session.set("ys_interview_session", session);
          S.refresh();
        }
      });
    });

    document.querySelectorAll("[data-next-interview]").forEach((btn) => {
      btn.addEventListener("click", () => {
        if (idx >= questions.length - 1) return finishInterview(session);
        session.index = idx + 1;
        U.session.set("ys_interview_session", session);
        S.refresh();
      });
    });

    document.querySelectorAll("[data-exit-interview]").forEach((btn) => {
      btn.addEventListener("click", () => {
        U.confirmModal("退出面试？", "进度会保留 24 小时，超时后本轮作废。", () => {
          U.toast("面试进度已保存", "info");
          U.go("#/interview");
        }, "退出并保存");
      });
    });
  };

  function finishInterview(session) {
    const report = buildReport(session);
    U.session.set("ys_interview_generating", { report });
    S.refresh();
  }

  /* =========================================================
     面试报告
     ========================================================= */
  S.pages.interviewReport = function (params) {
    let report = currentReport();
    if (params && params.id) report = getReportById(params.id) || report;
    if (!report) {
      return `${U.studentHeader("interview")}<main class="page">${U.emptyState("chart", "没有可查看的面试报告", "完成一次 AI 面试后再来看报告。", `<a class="btn btn-primary btn-sm" href="#/interview">去面试</a>`)}</main>`;
    }
    const questions = report.questionIds.map((id) => D.findInterviewQuestion(id)).filter(Boolean);
    const others = U.store.get("ys_reports", []).filter((r) => r.id !== report.id).slice(0, 3);

    const reviewCards = questions.map((q, i) => {
      const a = report.answers[i] || {};
      return `<div class="review-card">
        <div class="review-card-head">
          <div class="review-card-q">第 ${i + 1} 题 · ${U.esc(q.question)}</div>
          <div class="review-card-score">${report.scores[i]} / 20</div>
        </div>
        <div class="review-card-body">
          <div class="review-block"><b>你的回答</b>${U.esc(a.main || "未作答")}</div>
          ${a.follow ? `<div class="review-block"><b>追问回答</b>${U.esc(a.follow)}</div>` : ""}
          <div class="review-block"><b>AI 点评</b>${U.esc(report.comments[i] || "")}</div>
          <div class="review-block"><b>参考答案</b>${U.esc(q.reference)}</div>
        </div>
      </div>`;
    }).join("");

    const historyRows = others.length ? others.map((r) => `<tr><td>${U.esc(r.date)}</td><td class="strong">${r.total}</td><td>${r.abilities[0].value}</td><td>${r.abilities[1].value}</td><td>${r.abilities[2].value}</td><td><a class="link" href="#/interview/report?id=${encodeURIComponent(r.id)}">查看</a></td></tr>`).join("") : `<tr><td colspan="6" class="muted">暂无其他历史报告</td></tr>`;

    return `${U.studentHeader("interview")}
    <main class="page">
      <div class="page-head no-print">
        <div><div class="eyebrow">INTERVIEW REPORT</div><h1 class="page-title" style="font-size:26px">面试报告</h1><p class="page-sub">${U.esc(report.directionName)} · ${U.esc(report.difficulty)} · ${U.esc(report.date)}</p></div>
        <div class="flex gap-8 wrap report-actions">
          <button class="btn btn-primary btn-sm" data-print>${U.icon("download", 14)} 下载 PDF</button>
          <a class="btn btn-ghost btn-sm" href="#/interview">${U.icon("refresh", 14)} 再面一次</a>
        </div>
      </div>

      <section class="card report-hero">
        <div class="report-score">
          <div class="big">${report.total}<small> / 100</small></div>
          <div class="label">面试总分</div>
          ${U.badge(report.difficulty, "badge-purple")}
        </div>
        <div>
          <div class="eyebrow">ABILITY BREAKDOWN</div>
          <h2 style="font-size:20px;font-weight:800;margin-top:4px">三项能力分</h2>
          <div class="ability-list mt-16" id="report-abilities"></div>
        </div>
      </section>

      <div class="section">
        <div class="section-head"><div><h2 class="section-title">优势 / 不足 / 建议</h2><p class="section-sub">基于 5 道主问题与追问的自动归纳</p></div></div>
        <div class="suggestion-grid">
          <div class="suggestion"><h4 style="color:#0b7a52">${U.icon("check", 14)} 优势</h4><ul>${report.strengths.map((s) => `<li>${U.esc(s)}</li>`).join("")}</ul></div>
          <div class="suggestion"><h4 style="color:#a92b2b">${U.icon("alert", 14)} 不足</h4><ul>${report.weaknesses.map((s) => `<li>${U.esc(s)}</li>`).join("")}</ul></div>
          <div class="suggestion"><h4 style="color:var(--brand-700)">${U.icon("target", 14)} 建议</h4><ul>${report.suggestions.map((s) => `<li>${U.esc(s)}</li>`).join("")}</ul></div>
        </div>
      </div>

      <div class="section">
        <div class="section-head"><div><h2 class="section-title">逐题点评</h2><p class="section-sub">你的回答、AI 点评与参考答案</p></div></div>
        ${reviewCards}
      </div>

      <div class="section">
        <div class="section-head"><div><h2 class="section-title">历史对比</h2><p class="section-sub">与最近几次面试的能力分对比</p></div></div>
        <div class="table-wrap no-print">
          <table class="table">
            <thead><tr><th>日期</th><th>总分</th><th>基础知识</th><th>项目经验</th><th>表达逻辑</th><th></th></tr></thead>
            <tbody>
              <tr style="background:var(--brand-50)"><td>${U.esc(report.date)}（本次）</td><td class="strong">${report.total}</td><td>${report.abilities[0].value}</td><td>${report.abilities[1].value}</td><td>${report.abilities[2].value}</td><td>—</td></tr>
              ${historyRows}
            </tbody>
          </table>
        </div>
      </div>
    </main>`;
  };

  S.after.interviewReport = function () {
    const report = currentReport();
    if (report) {
      const el = document.getElementById("report-abilities");
      if (el) window.YSCharts.meterList(el, report.abilities, { tableTarget: null });
    }
    document.querySelectorAll("[data-print]").forEach((btn) => {
      btn.addEventListener("click", () => window.print());
    });
  };
})();
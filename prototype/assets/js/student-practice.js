/* =========================================================
   学员端：刷题、答题、结果、错题本
   ========================================================= */
(function () {
  "use strict";
  const D = window.YS_DATA;
  const U = window.UI;
  const S = window.Student;

  function startQuizFromIds(ids, title) {
    const quiz = {
      id: U.uid("quiz"),
      mode: "wrong",
      scope: "wrong",
      scopeId: null,
      title,
      questionIds: ids,
      index: 0,
      answers: {},
      startedAt: Date.now(),
      duration: 0,
      elapsedMs: 0,
      timingSince: null,
      submitted: false
    };
    persistQuiz(quiz);
    U.go("#/quiz");
  }

  function saveSeq(quiz) {
    if (!quiz || !quiz.seqKey) return;
    U.store.set(quiz.seqKey, {
      id: quiz.id,
      mode: quiz.mode,
      scope: quiz.scope,
      scopeId: quiz.scopeId,
      title: quiz.title,
      order: quiz.order,
      questionIds: quiz.questionIds,
      index: quiz.index,
      answers: quiz.answers,
      startedAt: quiz.startedAt,
      elapsedMs: quiz.elapsedMs || 0,
      savedAt: Date.now()
    });
  }

  /* ---------- 练习计时：整场净用时，离开自动暂停 ---------- */
  const timing = { quiz: null, tickId: null, persistTick: 0 };

  function elapsedOf(quiz) {
    if (!quiz) return 0;
    return Math.max(0, (quiz.elapsedMs || 0) + (quiz.timingSince ? Date.now() - quiz.timingSince : 0));
  }

  // 写盘时把正在计时的片段结算掉，避免浏览器关闭期间被继续计时
  function persistQuiz(quiz) {
    if (!quiz) return;
    const copy = Object.assign({}, quiz, {
      elapsedMs: elapsedOf(quiz),
      timingSince: null
    });
    U.setQuiz(copy);
    saveSeq(copy);
  }

  function updateQuizTimer() {
    const el = document.getElementById("quiz-timer");
    if (!el || !timing.quiz) return;
    el.innerHTML = U.icon("clock", 15) + " " + U.formatDuration(elapsedOf(timing.quiz));
  }

  function stopQuizTick() {
    if (timing.tickId) {
      clearInterval(timing.tickId);
      timing.tickId = null;
    }
  }

  function startQuizTiming(quiz) {
    stopQuizTick();
    timing.quiz = quiz;
    if (!quiz || quiz.mode === "exam") return;
    if (quiz.timingSince) quiz.elapsedMs = elapsedOf(quiz);
    quiz.timingSince = Date.now();
    timing.persistTick = 0;
    persistQuiz(quiz);
    updateQuizTimer();
    timing.tickId = setInterval(() => {
      updateQuizTimer();
      timing.persistTick += 1;
      if (timing.persistTick >= 5) {
        timing.persistTick = 0;
        persistQuiz(timing.quiz);
      }
    }, 1000);
  }

  function pauseQuizTiming(detach) {
    const quiz = timing.quiz;
    stopQuizTick();
    if (!quiz || quiz.mode === "exam") {
      if (detach !== false) timing.quiz = null;
      return;
    }
    const active = U.getQuiz();
    if (!active || active.id !== quiz.id) {
      if (detach !== false) timing.quiz = null;
      return;
    }
    const pausedMs = elapsedOf(quiz);
    quiz.elapsedMs = pausedMs;
    quiz.timingSince = null;
    if (detach === false) {
      // 同一页面内暂停（切标签 / 最小化）：保留对象，返回时继续
      persistQuiz(quiz);
      return;
    }
    // 路由切换 / 刷新：以存储中的最新答题数据为准，只合并计时，避免覆盖异步判分结果
    const latest = Object.assign({}, active, { elapsedMs: pausedMs, timingSince: null });
    U.setQuiz(latest);
    saveSeq(latest);
    timing.quiz = null;
  }

  document.addEventListener("visibilitychange", () => {
    if (!timing.quiz) return;
    if (document.visibilityState === "hidden") {
      pauseQuizTiming(false);
      return;
    }
    if (timing.quiz && (location.hash || "").split("?")[0] === "#/quiz") {
      startQuizTiming(timing.quiz);
    }
  });
  window.addEventListener("pagehide", () => pauseQuizTiming(true));
  window.addEventListener("beforeunload", () => pauseQuizTiming(true));

  function answerText(q, value) {
    if (value == null) return "未作答";
    if (q.type === "judgment" || q.type === "single") return q.options[Number(value)] || "未作答";
    if (q.type === "multiple") {
      const arr = Array.isArray(value) ? value : [];
      return arr.length ? arr.sort((a, b) => a - b).map((i) => q.options[Number(i)]).join("、") : "未作答";
    }
    return String(value || "未作答");
  }
  function correctText(q) {
    if (q.type === "short") return q.reference;
    if (q.type === "multiple") return q.answer.map((i) => q.options[i]).join("、");
    return q.options[q.answer];
  }

  function feedbackHtml(q, a) {
    const good = a.score >= a.max - 0.0001;
    const partial = !good && a.score > 0;
    const title = good ? "回答正确" : partial ? "部分正确" : "回答错误";
    let body = `<p><strong>正确答案：</strong>${U.esc(correctText(q))}</p>`;
    if (q.type === "short") {
      body = `<p><strong>参考答案：</strong>${U.esc(q.reference)}</p>
        <div class="score-points">${(q.scorePoints || []).map((p, i) => `<div class="score-point ${a.hits && a.hits[i] ? "hit" : ""}"><span class="dot">${a.hits && a.hits[i] ? U.icon("check", 10) : "·"}</span><span>${U.esc(p)}</span></div>`).join("")}</div>`;
    }
    return `<div class="feedback ${good ? "good" : "bad"}">
      <div class="feedback-head">${U.icon(good ? "check" : "info", 15)} ${title} <span class="muted" style="font-weight:600">${Math.round((a.score / a.max) * 100)}% 得分</span></div>
      ${body}
      ${q.explanation ? `<p class="muted">${U.esc(q.explanation)}</p>` : ""}
    </div>`;
  }

  /* =========================================================
     刷题频道
     ========================================================= */
  S.pages.practice = function () {
    const p = S.state.practice;
    S.util.syncPractice();
    const dir = S.util.currentDirection();
    const stage = S.util.currentStage();
    const course = S.util.currentCourse();
    const history = U.store.get("ys_history", []).slice(0, 5);
    const active = U.getQuiz();
    const resumable = active && active.mode !== "exam";
    const resumeMs = resumable ? (S.quizElapsed ? S.quizElapsed(active) : (active.elapsedMs || 0)) : 0;

    const modes = [
      { key: "stage", icon: "layers", title: "阶段自由练习", desc: "从所选阶段的所有课程抽题，默认 20 题，可切换 10 / 20 / 30。" },
      { key: "course", icon: "book", title: "课程专项练习", desc: "只练一门课程，适合刚看完一个 B 站合集后巩固。" },
      { key: "exam", icon: "target", title: "模拟考试", desc: "按阶段组卷，20 题 / 30 分钟 / 60 分及格，交卷后统一反馈。" }
    ];

    const countChips = p.mode === "exam" ? "" : `<div class="field">
      <span class="field-label">题量</span>
      <div class="chip-group">${[10, 20, 30].map((n) => `<button class="chip ${p.count === n ? "active" : ""}" data-count="${n}">${n} 题</button>`).join("")}</div>
    </div>`;

    const orderChips = p.mode === "exam" ? "" : `<div class="field">
      <span class="field-label">刷题顺序</span>
      <div class="chip-group">
        <button class="chip ${p.order === "sequence" ? "active" : ""}" type="button" data-order="sequence">顺序刷题</button>
        <button class="chip ${p.order === "random" ? "active" : ""}" type="button" data-order="random">随机刷题</button>
      </div>
      <div class="hint">${p.order === "sequence" ? "按题库顺序作答，自动记住进度；下次进入同一阶段 / 课程时从上次的题继续。" : "每次开始新一轮都重新随机抽题；未提交的本轮离开后可继续。"}</div>
    </div>`;

    const examRules = p.mode === "exam" ? `<div class="note blue">
      <strong>固定规则</strong><br>
      20 题 / 30 分钟 / 60 分及格 · 判断 5 + 单选 10 + 多选 3 + 简答 2 · 基础 70% + 进阶 30%<br>
      交卷后统一展示解析与得分点，不显示排名。
    </div>` : "";

    const historyHtml = history.length ? history.map((h) => {
      const iconName = h.type === "模拟考试" ? "target" : h.type === "错题重练" ? "refresh" : "clipboard";
      const scoreText = h.type === "模拟考试" ? `${h.score} / ${h.total}` : `${h.score} / ${h.total}`;
      return `<div class="record-row">
        <span class="record-icon">${U.icon(iconName, 17)}</span>
        <div class="record-main"><div class="record-title">${U.esc(h.title)}</div><div class="record-sub">${U.esc(h.type)} · ${U.esc(h.date)}${h.durationMs != null ? ` · 用时 ${U.formatDuration(h.durationMs)}` : ""}</div></div>
        <div class="record-score">${scoreText}</div>
      </div>`;
    }).join("") : U.emptyState("clipboard", "还没有刷题记录", "从上方选择一种模式开始练习。", "");

    return `${U.studentHeader("practice")}
    <main class="page">
      ${S.util.pageHead("PRACTICE", "刷题", "阶段自由练习、课程专项练习、模拟考试。可选顺序或随机，整卷提交后统一评分。", `<a class="btn btn-ghost btn-sm" href="#/wrong-book">${U.icon("refresh", 14)} 错题本</a>`)}
      ${resumable ? `<div class="note blue flex between center mb-16" style="gap:12px;flex-wrap:wrap">
        <div>${U.icon("clock", 14)} 有一轮练习未提交：<strong>${U.esc(active.title)}</strong> · 已暂停 ${U.formatDuration(resumeMs)}</div>
        <a class="btn btn-primary btn-sm" href="#/quiz">继续练习 ${U.icon("arrowRight", 13)}</a>
      </div>` : ""}
      <div class="grid grid-3 mb-16">
        ${modes.map((m) => `<button class="card card-hover card-pad ${p.mode === m.key ? "active" : ""}" data-mode="${m.key}" style="text-align:left;border-color:${p.mode === m.key ? "var(--brand)" : "var(--line)"};box-shadow:${p.mode === m.key ? "0 0 0 1px var(--brand) inset" : "var(--shadow-xs)"}">
          <span class="dir-icon" style="background:${m.key === "exam" ? "var(--violet)" : m.key === "course" ? "var(--accent)" : "var(--brand)"}">${U.icon(m.icon, 21)}</span>
          <h3 style="font-size:16px;font-weight:800;margin-top:12px">${m.title}</h3>
          <p class="small muted" style="margin-top:4px;line-height:1.6">${m.desc}</p>
          <div class="mt-12">${p.mode === m.key ? U.badge("已选择", "badge-blue") : U.badge("选择", "badge-gray")}</div>
        </button>`).join("")}
      </div>

      <div class="layout-rail">
        <div class="card">
          <div class="card-head">
            <div><div class="card-title">${p.mode === "exam" ? "模拟考试配置" : p.mode === "course" ? "课程专项练习" : "阶段自由练习"}</div><div class="card-sub">当前题库约 ${U.poolFor(p.mode === "course" ? "course" : "stage", p.mode === "course" ? course.id : stage.id).length} 道演示题</div></div>
            ${U.badge(p.mode === "exam" ? "20 题 · 30 分钟" : `${p.count} 题`, "badge-blue")}
          </div>
          <div class="card-body">
            <form class="form" id="practice-form">
              <div class="form-row">
                <div class="field">
                  <label class="field-label" for="practice-direction">方向</label>
                  <select class="select" id="practice-direction">
                    ${D.directions.map((d) => `<option value="${d.id}" ${d.id === dir.id ? "selected" : ""}>${U.esc(d.name)}</option>`).join("")}
                  </select>
                </div>
                <div class="field">
                  <label class="field-label" for="practice-stage">阶段</label>
                  <select class="select" id="practice-stage">
                    ${dir.stages.map((s) => `<option value="${s.id}" ${s.id === stage.id ? "selected" : ""}>${U.esc(s.name)}</option>`).join("")}
                  </select>
                </div>
              </div>
              ${p.mode === "course" ? `<div class="field">
                <label class="field-label" for="practice-course">课程</label>
                <select class="select" id="practice-course">
                  ${stage.courses.map((c) => `<option value="${c.id}" ${c.id === course.id ? "selected" : ""}>${U.esc(c.name)}${c.required ? "" : "（选修 · 二期）"}</option>`).join("")}
                </select>
              </div>` : ""}
              ${countChips}
              ${orderChips}
              ${examRules}
              <div class="flex between center gap-12 wrap">
                <span class="hint">${p.mode === "exam" ? "交卷后可在成绩页查看逐题解析。" : "整卷提交后统一评分并展示答案解析。"}</span>
                <button class="btn btn-primary btn-lg" type="submit" id="start-practice">${U.icon(p.mode === "exam" ? "target" : "play", 16)} ${p.mode === "exam" ? "开始模拟考试" : "开始练习"}</button>
              </div>
            </form>
          </div>
        </div>

        <aside class="rail">
          <div class="card rail-card">
            <div class="rail-title">最近记录</div>
            <div class="flex" style="flex-direction:column;gap:10px">${historyHtml}</div>
          </div>
          <div class="card rail-card">
            <div class="rail-title">练习规则</div>
            <ul class="dot-list small">
              <li>判断、单选、多选、简答四种题型。</li>
              <li>多选少选得部分分，错选不得分。</li>
              <li>简答题按 3–5 个得分点给分。</li>
              <li>答错自动进错题本，答对自动移出。</li>
            </ul>
          </div>
        </aside>
      </div>
    </main>`;
  };

  S.after.practice = function () {
    const saveCfg = () => U.store.set("ys_practice_cfg", S.state.practice);
    document.querySelectorAll("[data-mode]").forEach((btn) => {
      btn.addEventListener("click", () => {
        S.state.practice.mode = btn.getAttribute("data-mode");
        saveCfg();
        S.refresh();
      });
    });
    const dirSel = document.getElementById("practice-direction");
    if (dirSel) dirSel.addEventListener("change", () => {
      const d = D.findDirection(dirSel.value);
      S.state.practice.directionId = d.id;
      S.state.practice.stageId = d.stages[0].id;
      S.state.practice.courseId = d.stages[0].courses[0].id;
      saveCfg();
      S.refresh();
    });
    const stageSel = document.getElementById("practice-stage");
    if (stageSel) stageSel.addEventListener("change", () => {
      const s = D.findStage(stageSel.value);
      S.state.practice.stageId = s.id;
      S.state.practice.courseId = s.courses[0].id;
      saveCfg();
      S.refresh();
    });
    const courseSel = document.getElementById("practice-course");
    if (courseSel) courseSel.addEventListener("change", () => {
      S.state.practice.courseId = courseSel.value;
      saveCfg();
      S.refresh();
    });
    document.querySelectorAll("[data-count]").forEach((btn) => {
      btn.addEventListener("click", () => {
        S.state.practice.count = Number(btn.getAttribute("data-count"));
        saveCfg();
        S.refresh();
      });
    });
    document.querySelectorAll("[data-order]").forEach((btn) => {
      btn.addEventListener("click", () => {
        S.state.practice.order = btn.getAttribute("data-order");
        saveCfg();
        S.refresh();
      });
    });
    const form = document.getElementById("practice-form");
    if (form) form.addEventListener("submit", (e) => {
      e.preventDefault();
      const p = S.state.practice;
      const dir = S.util.currentDirection();
      const stage = S.util.currentStage();
      const course = S.util.currentCourse();
      if (p.mode === "exam") {
        U.buildQuiz({ mode: "exam", scope: "stage", id: stage.id, count: 20, title: `模拟考试 · ${stage.name}` });
      } else if (p.mode === "course") {
        U.buildQuiz({ mode: "practice", scope: "course", id: course.id, count: p.count, order: p.order, title: `课程专项练习 · ${course.name}` });
      } else {
        U.buildQuiz({ mode: "practice", scope: "stage", id: stage.id, count: p.count, order: p.order, title: `阶段自由练习 · ${stage.name}` });
      }
    });
  };

  /* =========================================================
     答题页
     ========================================================= */
  S.pages.quiz = function () {
    const quiz = U.getQuiz();
    if (!quiz) {
      return `${U.studentHeader("practice")}<main class="page">${U.emptyState("clipboard", "没有正在进行的练习", "返回刷题频道重新选择模式。", `<a class="btn btn-primary btn-sm" href="#/practice">去刷题</a>`)}</main>`;
    }
    const questions = U.quizQuestions(quiz);
    if (!questions.length) {
      return `${U.studentHeader("practice")}<main class="page">${U.emptyState("alert", "题目加载失败", "请返回刷题频道重新开始。", `<a class="btn btn-primary btn-sm" href="#/practice">去刷题</a>`)}</main>`;
    }
    const idx = U.clamp(quiz.index || 0, 0, questions.length - 1);
    const q = questions[idx];
    const a = quiz.answers[idx] || null;
    const isExam = quiz.mode === "exam";
    const isWrong = quiz.mode === "wrong";
    const revealed = isWrong && !!a && !!a.committed;
    const sel = a ? a.value : (q.type === "multiple" ? [] : null);
    S.state.selection = sel;
    const answeredCount = questions.filter((_, i) => U.hasAnswer(quiz.answers[i])).length;

    const options = q.type === "short" ? "" : `<div class="options" data-question-type="${q.type}">
      ${q.options.map((opt, i) => {
        const selected = q.type === "multiple" ? (Array.isArray(sel) && sel.includes(i)) : Number(sel) === i;
        const isCorrect = revealed && (q.type === "multiple" ? q.answer.includes(i) : q.answer === i);
        const isWrong = revealed && selected && !isCorrect;
        return `<button class="option ${selected ? "selected" : ""} ${isCorrect ? "correct" : ""} ${isWrong ? "wrong" : ""}" data-option="${i}" ${revealed ? "disabled" : ""}>
          <span class="option-key">${String.fromCharCode(65 + i)}</span>
          <span class="option-text">${U.esc(opt)}</span>
        </button>`;
      }).join("")}
    </div>`;

    const short = q.type === "short" ? `<div class="field mt-16">
      <label class="field-label" for="short-answer">你的回答</label>
      <textarea class="textarea answer-input" id="short-answer" placeholder="用 3–5 句话说明你的理解……" ${revealed ? "disabled" : ""}>${U.esc(a && a.value != null ? a.value : "")}</textarea>
      <div class="hint">简答题由 AI 按得分点判分，提交后展示得分点与参考答案。</div>
    </div>` : "";

    const feedback = revealed ? feedbackHtml(q, a) : "";

    const sideMap = `<div class="qmap">
      ${questions.map((_, i) => `<button class="${i === idx ? "current" : ""} ${U.hasAnswer(quiz.answers[i]) ? "answered" : ""}" data-jump="${i}">${i + 1}</button>`).join("")}
    </div>`;

    const primaryAction = revealed
      ? `<button class="btn btn-primary" data-next>${idx >= questions.length - 1 ? "查看结果" : "下一题"} ${U.icon("arrowRight", 15)}</button>`
      : isWrong
        ? `<button class="btn btn-primary" data-submit ${S.state.judging ? "disabled" : ""}>${S.state.judging ? "AI 判分中…" : "提交答案"}</button>`
        : `<button class="btn btn-primary" data-next ${idx >= questions.length - 1 ? "disabled" : ""}>下一题 ${U.icon("arrowRight", 15)}</button>`;
    const navActions = `<div class="quiz-nav">
      <button class="btn btn-ghost" data-prev ${idx === 0 ? "disabled" : ""}>${U.icon("arrowLeft", 15)} 上一题</button>
      ${primaryAction}
    </div>`;
    const submitLabel = isExam ? "交卷" : isWrong ? "结束练习" : "提交本次练习";
    const submitHint = isExam
      ? "交卷后不能修改答案，未作答按 0 分计。"
      : isWrong
        ? "本题仍可单独提交查看解析；结束练习后统一查看结果。"
        : "作答自动保存，全部完成后提交，统一评分并展示答案解析。";

    return `${U.studentHeader("practice")}
    <main class="page">
      <div class="page-head">
        <div>
          <div class="eyebrow">${isExam ? "EXAM" : "PRACTICE"} · ${U.esc(quiz.title)}</div>
          <h1 class="page-title" style="font-size:24px">${isExam ? "模拟考试" : quiz.mode === "wrong" ? "错题重练" : "练习答题"}</h1>
          <p class="page-sub">${isExam ? "选择自动保存，交卷后统一判分；30 分钟到自动交卷。" : isWrong ? "每题提交后立即显示解析，简答题由 AI 判分。" : "作答自动保存；整卷提交后统一评分并展示答案解析。"}</p>
        </div>
        <div class="flex gap-10 center">
          ${isExam
            ? `<span class="timer" id="exam-timer">${U.icon("clock", 15)} 30:00</span>`
            : `<span class="timer" id="quiz-timer" title="本轮净用时">${U.icon("clock", 15)} ${U.formatDuration(quiz.elapsedMs || 0)}</span>
               ${U.badge(`第 ${idx + 1} / ${questions.length} 题`, "badge-blue")}`}
          <button class="btn btn-ghost btn-sm" data-exit-quiz>退出</button>
        </div>
      </div>

      <div class="quiz-layout">
        <div class="quiz-main">
          <div class="card question-card">
            <div class="question-meta">
              <div class="flex gap-6 wrap">
                ${U.badge(U.typeLabel(q.type), "badge-blue")}
                ${U.difficultyBadge(q.difficulty)}
                ${U.badge(q.courseName || "综合", "badge-outline")}
              </div>
              <span class="small muted">第 ${idx + 1} / ${questions.length} 题</span>
            </div>
            <div class="question-stem">${U.esc(q.stem)}</div>
            ${options}
            ${short}
            ${feedback}
            ${navActions}
            <div class="small muted mt-8">${isExam ? "选择自动保存，交卷后统一判分" : isWrong ? "本题提交后立即判分" : "作答自动保存，可在右侧题号间自由跳转"}</div>
          </div>
        </div>

        <aside class="quiz-side">
          <div class="card">
            <div class="quiz-progress-title"><span>答题进度</span><strong id="quiz-answered-count">${answeredCount} / ${questions.length}</strong></div>
            <div id="quiz-progress-wrap">${U.progressBar((answeredCount / questions.length) * 100)}</div>
            ${sideMap}
            <div class="small muted mt-8">灰色未作答，蓝色已作答，当前题高亮。</div>
            <button class="btn btn-primary btn-block mt-12" data-submit-all>${U.icon("send", 15)} ${submitLabel}</button>
            <div class="small muted mt-8">${submitHint}</div>
          </div>
          <div class="card">
            <div class="rail-title">${isExam ? "考试提示" : isWrong ? "错题重练" : "练习提示"}</div>
            <ul class="dot-list small">
              ${isExam ? `<li>交卷后统一展示解析。</li><li>未作答按 0 分计，不显示排名。</li>` : isWrong ? `<li>本题提交后立即反馈。</li><li>答对自动移出错题本。</li><li>提交答案后不可修改。</li>` : `<li>题号可自由跳转，答案自动保存。</li><li>整卷提交后统一评分。</li><li>答错自动进入错题本。</li>`}
            </ul>
          </div>
        </aside>
      </div>
    </main>`;
  };

  S.after.quiz = function () {
    const quiz = U.getQuiz();
    if (!quiz) return;
    const questions = U.quizQuestions(quiz);
    const idx = U.clamp(quiz.index || 0, 0, questions.length - 1);
    const q = questions[idx];
    const a = quiz.answers[idx] || null;
    const isExam = quiz.mode === "exam";
    const isWrong = quiz.mode === "wrong";
    const revealed = isWrong && !!a && !!a.committed;

    const persist = () => {
      persistQuiz(quiz);
    };
    const answeredNow = () => questions.filter((_, i) => U.hasAnswer(quiz.answers[i])).length;
    const refreshSide = () => {
      const count = answeredNow();
      const c = document.getElementById("quiz-answered-count");
      if (c) c.textContent = count + " / " + questions.length;
      const wrap = document.getElementById("quiz-progress-wrap");
      if (wrap) wrap.innerHTML = U.progressBar((count / questions.length) * 100);
      const mapBtn = document.querySelector(`.qmap [data-jump="${idx}"]`);
      if (mapBtn) mapBtn.classList.toggle("answered", U.hasAnswer(quiz.answers[idx]));
    };
    const saveDraft = (value) => {
      const empty = value == null
        || (Array.isArray(value) && !value.length)
        || (typeof value === "string" && !value.trim());
      if (empty) delete quiz.answers[idx];
      else quiz.answers[idx] = { value, committed: false };
      persist();
      refreshSide();
    };

    document.querySelectorAll("[data-option]").forEach((btn) => {
      btn.addEventListener("click", () => {
        if (revealed) return;
        const val = Number(btn.getAttribute("data-option"));
        if (q.type === "multiple") {
          let arr = Array.isArray(S.state.selection) ? S.state.selection.slice() : [];
          arr = arr.includes(val) ? arr.filter((x) => x !== val) : arr.concat(val);
          S.state.selection = arr;
        } else {
          S.state.selection = val;
        }
        document.querySelectorAll("[data-option]").forEach((b) => {
          const v = Number(b.getAttribute("data-option"));
          const on = q.type === "multiple" ? S.state.selection.includes(v) : S.state.selection === v;
          b.classList.toggle("selected", on);
        });
        const value = q.type === "multiple" ? (S.state.selection || []).slice() : S.state.selection;
        saveDraft(value);
      });
    });

    const shortInput = document.getElementById("short-answer");
    if (shortInput) {
      shortInput.addEventListener("input", () => {
        if (revealed) return;
        saveDraft(shortInput.value);
      });
    }

    document.querySelectorAll("[data-submit]").forEach((btn) => {
      btn.addEventListener("click", () => {
        let value;
        if (q.type === "short") {
          const ta = document.getElementById("short-answer");
          value = ta ? ta.value.trim() : "";
        } else if (q.type === "multiple") {
          value = Array.isArray(S.state.selection) ? S.state.selection.slice() : [];
        } else {
          value = S.state.selection;
        }
        if (q.type === "short" && !value) return U.toast("请先输入回答", "error");
        if (q.type !== "short" && (value == null || (Array.isArray(value) && !value.length))) return U.toast("请先选择答案", "error");

        if (q.type === "short") {
          quiz.answers[idx] = { value, committed: false };
          persistQuiz(quiz);
          S.state.judging = true;
          S.refresh();
          setTimeout(() => {
            const g = U.gradeQuestion(q, value);
            quiz.answers[idx] = { value, ...g, committed: true };
            persistQuiz(quiz);
            S.state.judging = false;
            S.refresh();
          }, 700);
          return;
        }
        const g = U.gradeQuestion(q, value);
        quiz.answers[idx] = { value, ...g, committed: true };
        persist();
        S.refresh();
      });
    });

    document.querySelectorAll("[data-next]").forEach((btn) => {
      btn.addEventListener("click", () => {
        if (quiz.index >= questions.length - 1) {
          if (isWrong) {
            pauseQuizTiming();
            U.gradeQuiz(quiz);
            U.finishQuiz(quiz);
          }
          return;
        }
        quiz.index = Math.min(questions.length - 1, quiz.index + 1);
        persist();
        S.refresh();
      });
    });
    document.querySelectorAll("[data-prev]").forEach((btn) => {
      btn.addEventListener("click", () => {
        quiz.index = Math.max(0, quiz.index - 1);
        persist();
        S.refresh();
      });
    });
    document.querySelectorAll("[data-jump]").forEach((btn) => {
      btn.addEventListener("click", () => {
        quiz.index = Number(btn.getAttribute("data-jump"));
        persist();
        S.refresh();
      });
    });

    document.querySelectorAll("[data-submit-all]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const unanswered = questions.length - answeredNow();
        const title = isExam ? "确认交卷？" : isWrong ? "结束本次练习？" : "提交本次练习？";
        const msg = unanswered > 0
          ? `还有 ${unanswered} 道题未作答，未作答按 0 分计。提交后不能修改。`
          : "提交后统一评分，不能再修改答案。";
        U.confirmModal(title, msg, () => {
          quiz.index = idx;
          pauseQuizTiming();
          persist();
          U.gradeQuiz(quiz);
          if (isExam) {
            U.finishQuiz(quiz);
          } else {
            U.toast("正在评分并生成结果…", "info");
            setTimeout(() => U.finishQuiz(quiz), 500);
          }
        }, isExam ? "确认交卷" : "提交");
      });
    });

    document.querySelectorAll("[data-exit-quiz]").forEach((btn) => {
      btn.addEventListener("click", () => {
        if (isExam) {
          U.confirmModal("退出本轮？", "模考退出后本轮进度不会保留。确定退出吗？", () => {
            U.removeQuiz();
            U.go("#/practice");
          }, "退出");
          return;
        }
        U.confirmModal("退出本轮？", "本轮进度和用时已暂停并保留，下次可从刷题频道继续。", () => {
          pauseQuizTiming();
          U.go("#/practice");
        }, "退出");
      });
    });

    // timer
    if (S.state.quizTimer) { clearInterval(S.state.quizTimer); S.state.quizTimer = null; }
    if (isExam) {
      const el = document.getElementById("exam-timer");
      const end = (quiz.startedAt || Date.now()) + (quiz.duration || 1800) * 1000;
      const tick = () => {
        const left = Math.max(0, end - Date.now());
        const m = Math.floor(left / 60000);
        const s = Math.floor((left % 60000) / 1000);
        if (el) {
          el.innerHTML = U.icon("clock", 15) + ` ${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
          el.classList.toggle("warn", left < 5 * 60 * 1000);
        }
        if (left <= 0) {
          clearInterval(S.state.quizTimer);
          S.state.quizTimer = null;
          U.toast("考试时间到，已自动交卷", "info");
          U.gradeQuiz(quiz);
          U.finishQuiz(quiz);
        }
      };
      tick();
      S.state.quizTimer = setInterval(tick, 1000);
    }
    if (!isExam) startQuizTiming(quiz);
  };

  /* 路由切换前由 main.js 调用，暂停并结算本轮用时 */
  S.pauseQuizTiming = pauseQuizTiming;
  S.quizElapsed = elapsedOf;

  /* =========================================================
     结果页
     ========================================================= */
  S.pages.result = function () {
    const result = U.session.get("ys_result", null);
    if (!result) {
      return `${U.studentHeader("practice")}<main class="page">${U.emptyState("chart", "没有可展示的结果", "完成一次练习或模拟考试后再来看。", `<a class="btn btn-primary btn-sm" href="#/practice">去刷题</a>`)}</main>`;
    }
    const questions = (result.questionIds || []).map((id) => D.findQuestion(id)).filter(Boolean);
    const isExam = result.mode === "exam";
    const pass = !isExam || result.score >= 60;
    const wrong = result.answers.filter((a) => a.score < a.max - 0.0001);
    const accuracy = result.questionCount ? Math.round((result.correct / result.questionCount) * 100) : 0;

    const byType = {};
    questions.forEach((q, i) => {
      const a = result.answers[i] || { score: 0, max: 1, correct: false };
      if (!byType[q.type]) byType[q.type] = { total: 0, correct: 0 };
      byType[q.type].total += 1;
      if (a.correct) byType[q.type].correct += 1;
    });
    const typeBars = Object.keys(byType).map((t) => {
      const v = Math.round((byType[t].correct / byType[t].total) * 100);
      return `<div class="bar-row" style="grid-template-columns:72px 1fr 46px"><span class="name">${U.typeLabel(t)}</span><div class="bar-track"><div class="bar-fill" style="width:${v}%"></div></div><span class="val">${v}%</span></div>`;
    }).join("");

    const review = questions.map((q, i) => {
      const a = result.answers[i] || { value: null, score: 0, max: 1, correct: false };
      const ok = a.score >= a.max - 0.0001;
      return `<div class="review-item">
        <div class="review-head">
          <span class="review-index">${i + 1}</span>
          <div class="review-stem">${U.esc(q.stem)}</div>
          ${ok ? U.badge("正确", "badge-green") : U.badge(a.score > 0 ? "部分正确" : "错误", "badge-red")}
        </div>
        <div class="review-body">
          <div class="row"><b>你的答案</b><span>${U.esc(answerText(q, a.value))}</span></div>
          <div class="row"><b>正确答案</b><span>${U.esc(correctText(q))}</span></div>
          ${q.explanation ? `<div class="row"><b>解析</b><span>${U.esc(q.explanation)}</span></div>` : ""}
        </div>
      </div>`;
    }).join("");

    return `${U.studentHeader("practice")}
    <main class="page">
      <div class="mb-16"><a class="link small" href="#/practice">${U.icon("arrowLeft", 13)} 返回刷题</a></div>
      <section class="card result-hero">
        <div class="result-score">
          <div class="big">${isExam ? result.score : accuracy}<small>${isExam ? "分" : "%"}</small></div>
          <div class="label">${isExam ? "总分 100" : "正确率"}</div>
          ${isExam ? (pass ? `<div class="result-pass">${U.icon("check", 13)} 及格</div>` : `<div class="result-fail">${U.icon("alert", 13)} 未及格</div>`) : U.badge(quizLabel(result.mode), "badge-blue")}
        </div>
        <div>
          <div class="eyebrow">RESULT</div>
          <h1 style="font-size:24px;font-weight:800;margin-top:6px">${U.esc(result.title)}</h1>
          <p class="muted mt-4">${U.esc(result.date)} · 共 ${result.questionCount} 题${result.durationMs != null ? ` · 用时 ${U.formatDuration(result.durationMs)}` : ""}</p>
          <div class="result-stats mt-16">
            <div class="mini-stat"><span>答对</span><strong>${result.correct} 题</strong></div>
            <div class="mini-stat"><span>答错 / 部分正确</span><strong>${wrong.length} 题</strong></div>
            <div class="mini-stat"><span>${isExam ? "及格线" : "题型"}</span><strong>${isExam ? "60 分" : Object.keys(byType).length + " 类"}</strong></div>
          </div>
        </div>
      </section>

      <div class="dash-grid-2" style="display:grid;grid-template-columns:1fr 1fr;gap:18px;margin-top:18px">
        <div class="card card-pad">
          <h3 style="font-size:15px;font-weight:800">分题型正确率</h3>
          <div class="bar-list mt-12">${typeBars || `<p class="small muted">暂无数据</p>`}</div>
        </div>
        <div class="card card-pad">
          <h3 style="font-size:15px;font-weight:800">下一步</h3>
          <p class="small muted mt-4">把错题收进错题本，或回到刷题频道再练一组。</p>
          <div class="flex gap-8 wrap mt-12">
            <a class="btn btn-primary btn-sm" href="#/practice">${U.icon("refresh", 14)} 再练一次</a>
            <a class="btn btn-ghost btn-sm" href="#/wrong-book">${U.icon("clipboard", 14)} 错题本</a>
            ${wrong.length ? `<button class="btn btn-secondary btn-sm" data-retry-wrong>${U.icon("target", 14)} 重练本轮错题</button>` : ""}
          </div>
        </div>
      </div>

      <div class="section">
        <div class="section-head"><div><h2 class="section-title">逐题回顾</h2><p class="section-sub">正确答案、你的答案与解析</p></div></div>
        <div class="card card-pad">${review}</div>
      </div>
    </main>`;
  };

  function quizLabel(mode) {
    return mode === "exam" ? "模拟考试" : mode === "wrong" ? "错题重练" : "练习";
  }

  S.after.result = function () {
    document.querySelectorAll("[data-retry-wrong]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const result = U.session.get("ys_result", null);
        if (!result) return;
        const ids = result.answers.filter((a) => a.score < a.max - 0.0001).map((a) => a.questionId);
        if (!ids.length) return U.toast("本轮没有错题", "info");
        startQuizFromIds(ids, "错题重练 · 本轮错题");
      });
    });
  };

  /* =========================================================
     错题本
     ========================================================= */
  S.pages.wrongBook = function () {
    const ids = U.store.get("ys_wrong", []);
    const questions = ids.map((id) => D.findQuestion(id)).filter(Boolean);
    const courses = Array.from(new Set(questions.map((q) => q.courseName)));
    if (S.state.wrongFilter !== "all" && !courses.includes(S.state.wrongFilter)) S.state.wrongFilter = "all";
    const filtered = S.state.wrongFilter === "all" ? questions : questions.filter((q) => q.courseName === S.state.wrongFilter);

    const chips = [`<button class="chip ${S.state.wrongFilter === "all" ? "active" : ""}" data-wrong-filter="all">全部 ${questions.length}</button>`]
      .concat(courses.map((c) => `<button class="chip ${S.state.wrongFilter === c ? "active" : ""}" data-wrong-filter="${U.esc(c)}">${U.esc(c)} ${questions.filter((q) => q.courseName === c).length}</button>`))
      .join("");

    const groups = {};
    filtered.forEach((q) => { (groups[q.courseName] = groups[q.courseName] || []).push(q); });
    const groupHtml = Object.keys(groups).length ? Object.keys(groups).map((course) => {
      const list = groups[course];
      return `<div class="card mb-16">
        <div class="card-head">
          <div><div class="card-title">${U.esc(course)}</div><div class="card-sub">${list.length} 道错题</div></div>
          <button class="btn btn-secondary btn-sm" data-retry-course="${U.esc(course)}">${U.icon("refresh", 14)} 重练本课程</button>
        </div>
        <div class="card-body">
          ${list.map((q, i) => `<div class="review-item" style="padding:12px 0">
            <div class="review-head">
              <span class="review-index">${i + 1}</span>
              <div class="review-stem">${U.esc(q.stem)}</div>
              <div class="flex gap-6">${U.badge(U.typeLabel(q.type), "badge-blue")}${U.difficultyBadge(q.difficulty)}</div>
            </div>
            <details class="review-body" style="margin-left:34px;margin-top:6px">
              <summary class="small link" style="cursor:pointer">查看答案与解析</summary>
              <div class="mt-8">${U.esc(correctText(q))}</div>
              ${q.explanation ? `<div class="small muted mt-4">${U.esc(q.explanation)}</div>` : ""}
            </details>
          </div>`).join("")}
        </div>
      </div>`;
    }).join("") : U.emptyState("check", "错题本是空的", "练习或模考中答错的题会自动收进来；答对后自动移出。", `<a class="btn btn-primary btn-sm" href="#/practice">去刷题</a>`);

    return `${U.studentHeader("practice")}
    <main class="page">
      ${S.util.pageHead("WRONG BOOK", "错题本", "按课程聚合，支持按课程重练；重练会记入刷题历史。", questions.length ? `<button class="btn btn-primary btn-sm" data-retry-all>${U.icon("refresh", 14)} 全部重练</button>` : "")}
      ${questions.length ? `<div class="chip-group mb-16">${chips}</div>` : ""}
      ${groupHtml}
    </main>`;
  };

  S.after.wrongBook = function () {
    document.querySelectorAll("[data-wrong-filter]").forEach((btn) => {
      btn.addEventListener("click", () => {
        S.state.wrongFilter = btn.getAttribute("data-wrong-filter");
        S.refresh();
      });
    });
    document.querySelectorAll("[data-retry-course]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const course = btn.getAttribute("data-retry-course");
        const ids = U.store.get("ys_wrong", []).filter((id) => {
          const q = D.findQuestion(id);
          return q && q.courseName === course;
        });
        if (ids.length) startQuizFromIds(ids, `错题重练 · ${course}`);
      });
    });
    document.querySelectorAll("[data-retry-all]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const ids = U.store.get("ys_wrong", []);
        if (ids.length) startQuizFromIds(ids, "错题重练 · 全部错题");
      });
    });
  };
})();
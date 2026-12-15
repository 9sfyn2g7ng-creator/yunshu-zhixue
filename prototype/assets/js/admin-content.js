/* =========================================================
   管理后台：内容管理、题库管理
   ========================================================= */
(function () {
  "use strict";
  const D = window.YS_DATA;
  const U = window.UI;
  const A = window.Admin;

  /* ---------- shared table helpers ---------- */
  function pager(total, page, per) {
    const pages = Math.max(1, Math.ceil(total / per));
    const p = U.clamp(page, 1, pages);
    const nums = [];
    for (let i = 1; i <= pages; i++) {
      if (pages <= 5 || i === 1 || i === pages || Math.abs(i - p) <= 1) nums.push(i);
    }
    const unique = Array.from(new Set(nums));
    let last = 0;
    const btns = unique.map((n) => {
      const gap = n - last > 1 ? `<span class="small muted" style="align-self:center">…</span>` : "";
      last = n;
      return `${gap}<button class="${n === p ? "active" : ""}" data-admin-page="${n}">${n}</button>`;
    }).join("");
    return `<div class="pager"><span>共 ${total} 条 · 第 ${p} / ${pages} 页</span><div class="pager-btns"><button data-admin-page="${p - 1}" ${p <= 1 ? "disabled" : ""}>‹</button>${btns}<button data-admin-page="${p + 1}" ${p >= pages ? "disabled" : ""}>›</button></div></div>`;
  }

  function courseDefaultStatus(c, i) {
    if (!c.required) return "已下架";
    if (i % 11 === 3) return "待审核";
    if (i % 17 === 7) return "草稿";
    return "已上架";
  }
  function questionDefaultStatus(q, i) {
    if (i % 7 === 2) return "待审核";
    if (i % 13 === 5) return "草稿";
    return "已上架";
  }

  function statusOptions(current) {
    return ["全部状态", "草稿", "待审核", "已上架", "已下架"].map((s) => {
      const v = s === "全部状态" ? "all" : s;
      return `<option value="${v}" ${current === v ? "selected" : ""}>${s}</option>`;
    }).join("");
  }

  function importModal(kind) {
    const isCourse = kind === "course";
    U.openModal({
      title: "Excel 批量导入",
      sub: isCourse ? "课程模板" : kind === "practice" ? "刷题题库模板" : "面试题库模板",
      size: "lg",
      body: `<div class="note blue" style="font-size:12px">${U.icon("info", 14)} 逐行校验：错误行跳过并生成错误报告，正确行正常入库。</div>
        <div class="form mt-16">
          <div class="field"><label class="field-label">上传文件</label><input class="input" type="file" accept=".xlsx,.xls,.csv"></div>
          <div class="card card-pad" style="background:var(--surface-2)">
            <div class="small" style="font-weight:800">模板必填字段</div>
            <div class="small muted mt-4">${isCourse ? "课程：名称、B 站链接、难度" : kind === "practice" ? "刷题：题型、题干、答案、所属课程" : "面试：题目、参考答案、方向、岗位、难度、轮次"}</div>
            <div class="flex gap-8 mt-8"><a class="link small" href="#" onclick="return false">下载模板</a><span class="small muted">·</span><span class="small muted">支持 .xlsx / .csv</span></div>
          </div>
        </div>`,
      actions: [
        { label: "取消", cls: "btn-ghost" },
        { label: "开始导入", cls: "btn-primary", onClick: () => {
          U.toast("导入完成：成功 24 条，失败 3 条（演示）", "success");
        } }
      ]
    });
  }

  function addModal(kind) {
    U.openModal({
      title: kind === "course" ? "新增课程" : kind === "stage" ? "新增阶段" : kind === "direction" ? "新增方向" : "新增题目",
      sub: "演示环境仅展示表单，不会写入真实数据",
      body: `<div class="form">
        <div class="field"><label class="field-label">名称 / 题干</label><input class="input" placeholder="请输入"></div>
        <div class="form-row">
          <div class="field"><label class="field-label">所属上级</label><input class="input" placeholder="选择或输入"></div>
          <div class="field"><label class="field-label">排序</label><input class="input" type="number" value="1"></div>
        </div>
        <div class="field"><label class="field-label">说明 / 解析</label><textarea class="textarea" placeholder="可选"></textarea></div>
      </div>`,
      actions: [
        { label: "取消", cls: "btn-ghost" },
        { label: "保存草稿", cls: "btn-primary", onClick: () => U.toast("已保存为草稿（演示）", "success") }
      ]
    });
  }

  /* =========================================================
     内容管理
     ========================================================= */
  A.pages.content = function () {
    const state = A.state;
    const tab = state.contentTab;
    let rows = [];
    let columns = [];

    if (tab === "directions") {
      rows = D.directions.map((d, i) => ({
        id: d.id, name: d.name, parent: "—", count: d.stages.length + " 个阶段",
        status: A.statusFor("content", d.id, "已上架"), updated: "2026-12-02", sort: i + 1, raw: d
      }));
      columns = ["方向", "阶段数", "状态", "排序", "更新时间", "操作"];
    } else if (tab === "stages") {
      rows = D.allStages.map((s, i) => ({
        id: s.id, name: s.name, parent: D.findDirection(s.directionId).name, count: s.courses.length + " 门课程",
        status: A.statusFor("content", s.id, "已上架"), updated: "2026-12-02", sort: i + 1, raw: s
      }));
      columns = ["阶段", "所属方向", "课程数", "状态", "排序", "更新时间", "操作"];
    } else {
      rows = D.allCourses.map((c, i) => ({
        id: c.id, name: c.name, parent: `${c.directionName} / ${c.stageName}`, type: c.required ? "必修" : "选修",
        difficulty: c.difficulty, status: A.statusFor("content", c.id, courseDefaultStatus(c, i)),
        recommended: U.store.get("ys_recommended", D.recommendedIds).includes(c.id),
        updated: "2026-12-02", sort: i + 1, raw: c
      }));
      columns = ["课程", "所属阶段", "类型", "难度", "状态", "推荐", "更新时间", "操作"];
    }

    const query = state.contentQuery.trim().toLowerCase();
    if (query) rows = rows.filter((r) => (r.name + " " + (r.parent || "")).toLowerCase().includes(query));
    if (state.contentStatus !== "all") rows = rows.filter((r) => r.status === state.contentStatus);
    const per = 10;
    const total = rows.length;
    const page = U.clamp(state.contentPage, 1, Math.max(1, Math.ceil(total / per)));
    state.contentPage = page;
    const pageRows = rows.slice((page - 1) * per, page * per);

    const tabs = [
      ["directions", "方向", D.directions.length],
      ["stages", "阶段", D.allStages.length],
      ["courses", "课程", D.allCourses.length]
    ];

    const tableRows = pageRows.map((r) => {
      if (tab === "directions" || tab === "stages") {
        return `<tr>
          <td class="strong">${U.esc(r.name)}</td>
          ${tab === "stages" ? `<td>${U.esc(r.parent)}</td>` : ""}
          <td>${U.esc(r.count)}</td>
          <td>${U.statusBadge(r.status)}</td>
          <td>${r.sort}</td>
          <td class="muted">${U.esc(r.updated)}</td>
          <td><div class="table-actions">
            <button class="btn btn-ghost btn-sm" data-edit="${U.esc(r.id)}">编辑</button>
            ${A.statusActions("content", r.id, r.status)}
          </div></td>
        </tr>`;
      }
      return `<tr>
        <td><div class="strong">${U.esc(r.name)}</div><div class="tiny muted">${U.esc(r.id)}</div></td>
        <td class="muted">${U.esc(r.parent)}</td>
        <td>${r.type === "必修" ? U.badge("必修", "badge-blue") : U.badge("选修", "badge-gray")}</td>
        <td>${U.difficultyBadge(r.difficulty)}</td>
        <td>${U.statusBadge(r.status)}</td>
        <td><label class="switch"><input type="checkbox" data-rec-id="${U.esc(r.id)}" ${r.recommended ? "checked" : ""}><span></span></label></td>
        <td class="muted">${U.esc(r.updated)}</td>
        <td><div class="table-actions">
          <button class="btn btn-ghost btn-sm" data-edit="${U.esc(r.id)}">编辑</button>
          ${A.statusActions("content", r.id, r.status)}
        </div></td>
      </tr>`;
    }).join("");

    const content = `
      <div class="flex between center wrap gap-12 mb-16">
        <div class="tabs" style="border-bottom:0">
          ${tabs.map(([key, label, count]) => `<button class="tab ${tab === key ? "active" : ""}" data-content-tab="${key}">${label}<span class="tab-count">${count}</span></button>`).join("")}
        </div>
        <div class="flex gap-8 wrap">
          <button class="btn btn-ghost btn-sm" id="content-import">${U.icon("upload", 14)} Excel 导入</button>
          <button class="btn btn-primary btn-sm" id="content-add">${U.icon("plus", 14)} 新增</button>
        </div>
      </div>
      <div class="table-toolbar">
        <form class="search-box flex gap-8" id="content-search">
          ${U.icon("search", 16)}
          <input class="input input-sm" id="content-query" placeholder="搜索名称或所属阶段…" value="${U.esc(state.contentQuery)}">
          <button class="btn btn-ghost btn-sm" type="submit">搜索</button>
        </form>
        <div class="filter-row">
          <select class="select input-sm" id="content-status" style="width:auto">${statusOptions(state.contentStatus)}</select>
        </div>
      </div>
      <div class="table-wrap">
        <table class="table">
          <thead><tr>${columns.map((c) => `<th>${c}</th>`).join("")}</tr></thead>
          <tbody>${tableRows || `<tr><td colspan="${columns.length}">${U.emptyState("search", "没有匹配的内容", "试试调整搜索词或状态筛选。", "")}</td></tr>`}</tbody>
        </table>
        ${pager(total, page, per)}
      </div>
      <div class="note blue mt-12">${U.icon("info", 14)} 内容状态：草稿 → 待审核 → 已上架；上下架只改变学员端可见性，不物理删除历史记录。</div>`;

    return U.adminShell("content", "内容管理", "方向 / 阶段 / 课程 · 四态审核 · Excel 批量导入", content, "");
  };

  A.after.content = function () {
    document.querySelectorAll("[data-content-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        A.state.contentTab = btn.getAttribute("data-content-tab");
        A.state.contentPage = 1;
        A.refresh();
      });
    });
    const search = document.getElementById("content-search");
    if (search) search.addEventListener("submit", (e) => {
      e.preventDefault();
      A.state.contentQuery = (document.getElementById("content-query") || {}).value || "";
      A.state.contentPage = 1;
      A.refresh();
    });
    const status = document.getElementById("content-status");
    if (status) status.addEventListener("change", () => {
      A.state.contentStatus = status.value;
      A.state.contentPage = 1;
      A.refresh();
    });
    document.querySelectorAll("[data-admin-page]").forEach((btn) => {
      btn.addEventListener("click", () => {
        A.state.contentPage = Number(btn.getAttribute("data-admin-page"));
        A.refresh();
      });
    });
    document.querySelectorAll("[data-edit]").forEach((btn) => {
      btn.addEventListener("click", () => U.toast("编辑表单（演示）：" + btn.getAttribute("data-edit"), "info"));
    });
    document.querySelectorAll("[data-rec-id]").forEach((input) => {
      input.addEventListener("change", () => {
        const id = input.getAttribute("data-rec-id");
        const list = U.store.get("ys_recommended", D.recommendedIds).slice();
        const next = input.checked ? Array.from(new Set(list.concat(id))) : list.filter((x) => x !== id);
        U.store.set("ys_recommended", next);
        U.toast(input.checked ? "已加入首页推荐" : "已移出首页推荐", "success");
      });
    });
    const imp = document.getElementById("content-import");
    if (imp) imp.addEventListener("click", () => importModal("course"));
    const add = document.getElementById("content-add");
    if (add) add.addEventListener("click", () => addModal(A.state.contentTab === "courses" ? "course" : A.state.contentTab === "stages" ? "stage" : "direction"));
    A.bindStatusActions();
  };

  /* =========================================================
     题库管理
     ========================================================= */
  A.pages.questions = function () {
    const state = A.state;
    const tab = state.questionTab;
    let rows = [];
    if (tab === "practice") {
      rows = D.questions.map((q, i) => ({
        id: q.id, title: q.stem, type: q.type, direction: D.findDirection(q.directionId).name,
        difficulty: q.difficulty, course: q.courseName,
        status: A.statusFor("question", q.id, questionDefaultStatus(q, i)), raw: q
      }));
    } else {
      rows = D.interviewQuestions.map((q, i) => ({
        id: q.id, title: q.question, type: "面试题", direction: D.findDirection(q.directionId).name,
        difficulty: q.difficulty, course: "—",
        status: A.statusFor("question", q.id, questionDefaultStatus(q, i)), raw: q
      }));
    }
    const query = state.questionQuery.trim().toLowerCase();
    if (query) rows = rows.filter((r) => (r.title + " " + r.course + " " + r.direction).toLowerCase().includes(query));
    if (state.questionStatus !== "all") rows = rows.filter((r) => r.status === state.questionStatus);
    if (tab === "practice" && state.questionType !== "all") rows = rows.filter((r) => r.type === state.questionType);

    const per = 10;
    const total = rows.length;
    const page = U.clamp(state.questionPage, 1, Math.max(1, Math.ceil(total / per)));
    state.questionPage = page;
    const pageRows = rows.slice((page - 1) * per, page * per);

    const tableRows = pageRows.map((r) => `<tr>
      <td><div class="strong" style="max-width:360px;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden">${U.esc(r.title)}</div><div class="tiny muted">${U.esc(r.id)}</div></td>
      <td>${tab === "practice" ? U.badge(U.typeLabel(r.type), "badge-blue") : U.badge(r.direction, "badge-purple")}</td>
      <td class="muted">${U.esc(r.course)}</td>
      <td>${U.difficultyBadge(r.difficulty)}</td>
      <td>${U.statusBadge(r.status)}</td>
      <td><div class="table-actions">
        <button class="btn btn-ghost btn-sm" data-q-view="${U.esc(r.id)}">查看</button>
        <button class="btn btn-ghost btn-sm" data-edit="${U.esc(r.id)}">编辑</button>
        ${A.statusActions("question", r.id, r.status)}
      </div></td>
    </tr>`).join("");

    const content = `
      <div class="flex between center wrap gap-12 mb-16">
        <div class="tabs" style="border-bottom:0">
          <button class="tab ${tab === "practice" ? "active" : ""}" data-question-tab="practice">刷题题库<span class="tab-count">${D.questions.length}</span></button>
          <button class="tab ${tab === "interview" ? "active" : ""}" data-question-tab="interview">面试题库<span class="tab-count">${D.interviewQuestions.length}</span></button>
        </div>
        <div class="flex gap-8 wrap">
          <button class="btn btn-ghost btn-sm" id="question-import">${U.icon("upload", 14)} Excel 导入</button>
          <button class="btn btn-primary btn-sm" id="question-add">${U.icon("plus", 14)} 新增题目</button>
        </div>
      </div>
      <div class="table-toolbar">
        <form class="search-box flex gap-8" id="question-search">
          ${U.icon("search", 16)}
          <input class="input input-sm" id="question-query" placeholder="搜索题干、课程或方向…" value="${U.esc(state.questionQuery)}">
          <button class="btn btn-ghost btn-sm" type="submit">搜索</button>
        </form>
        <div class="filter-row">
          ${tab === "practice" ? `<select class="select input-sm" id="question-type" style="width:auto">
            ${[["all", "全部题型"], ["judgment", "判断题"], ["single", "单选题"], ["multiple", "多选题"], ["short", "简答题"]].map(([v, l]) => `<option value="${v}" ${state.questionType === v ? "selected" : ""}>${l}</option>`).join("")}
          </select>` : ""}
          <select class="select input-sm" id="question-status" style="width:auto">${statusOptions(state.questionStatus)}</select>
        </div>
      </div>
      <div class="table-wrap">
        <table class="table">
          <thead><tr><th>题目</th><th>${tab === "practice" ? "题型" : "方向"}</th><th>所属课程</th><th>难度</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>${tableRows || `<tr><td colspan="6">${U.emptyState("search", "没有匹配的题目", "试试调整搜索词或筛选条件。", "")}</td></tr>`}</tbody>
        </table>
        ${pager(total, page, per)}
      </div>
      <div class="note blue mt-12">${U.icon("info", 14)} 题目同样采用草稿 / 待审核 / 已上架 / 已下架四态；下架不影响历史答题记录。</div>`;

    return U.adminShell("questions", "题库管理", "刷题题库 + 面试题库 · 四态审核 · Excel 导入", content, "");
  };

  A.after.questions = function () {
    document.querySelectorAll("[data-question-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        A.state.questionTab = btn.getAttribute("data-question-tab");
        A.state.questionPage = 1;
        A.refresh();
      });
    });
    const search = document.getElementById("question-search");
    if (search) search.addEventListener("submit", (e) => {
      e.preventDefault();
      A.state.questionQuery = (document.getElementById("question-query") || {}).value || "";
      A.state.questionPage = 1;
      A.refresh();
    });
    const type = document.getElementById("question-type");
    if (type) type.addEventListener("change", () => {
      A.state.questionType = type.value;
      A.state.questionPage = 1;
      A.refresh();
    });
    const status = document.getElementById("question-status");
    if (status) status.addEventListener("change", () => {
      A.state.questionStatus = status.value;
      A.state.questionPage = 1;
      A.refresh();
    });
    document.querySelectorAll("[data-admin-page]").forEach((btn) => {
      btn.addEventListener("click", () => {
        A.state.questionPage = Number(btn.getAttribute("data-admin-page"));
        A.refresh();
      });
    });
    document.querySelectorAll("[data-q-view]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const q = D.findQuestion(btn.getAttribute("data-q-view"));
        if (q) {
          U.openModal({
            title: "题目详情",
            sub: `${U.typeLabel(q.type)} · ${q.courseName}`,
            size: "lg",
            body: `<div class="question-stem" style="font-size:15px">${U.esc(q.stem)}</div>
              ${q.options ? `<div class="options mt-12">${q.options.map((o, i) => `<div class="option ${(q.type === "multiple" ? q.answer.includes(i) : q.answer === i) ? "correct" : ""}"><span class="option-key">${String.fromCharCode(65 + i)}</span><span class="option-text">${U.esc(o)}</span></div>`).join("")}</div>` : ""}
              <div class="review-block mt-16"><b>参考答案</b>${U.esc(q.type === "short" ? q.reference : q.type === "multiple" ? q.answer.map((i) => q.options[i]).join("、") : q.options[q.answer])}</div>
              ${q.scorePoints ? `<div class="review-block"><b>得分点</b>${q.scorePoints.map((p) => `<div>· ${U.esc(p)}</div>`).join("")}</div>` : ""}
              ${q.explanation ? `<div class="review-block"><b>解析</b>${U.esc(q.explanation)}</div>` : ""}`,
            actions: [{ label: "关闭", cls: "btn-ghost" }]
          });
        }
      });
    });
    document.querySelectorAll("[data-i-view]").forEach((btn) => {
      const q = D.findInterviewQuestion(btn.getAttribute("data-i-view"));
      if (!q) return;
      btn.addEventListener("click", () => {
        U.openModal({
          title: "面试题详情",
          sub: `${D.findDirection(q.directionId).name} · ${q.difficulty}`,
          size: "lg",
          body: `<div class="question-stem" style="font-size:15px">${U.esc(q.question)}</div>
            <div class="review-block mt-16"><b>参考答案</b>${U.esc(q.reference)}</div>
            <div class="review-block"><b>追问提示</b>${U.esc(q.followUp)}</div>
            <div class="review-block"><b>评分要点</b>${(q.scorePoints || []).map((p) => `<div>· ${U.esc(p)}</div>`).join("")}</div>`,
          actions: [{ label: "关闭", cls: "btn-ghost" }]
        });
      });
    });
    // Interview rows use data-q-view too; override by checking the bank
    document.querySelectorAll("[data-q-view]").forEach((btn) => {
      const id = btn.getAttribute("data-q-view");
      if (id.indexOf("i-") !== 0) return;
      const q = D.findInterviewQuestion(id);
      if (!q) return;
      btn.addEventListener("click", () => {
        U.openModal({
          title: "面试题详情",
          sub: `${D.findDirection(q.directionId).name} · ${q.difficulty}`,
          size: "lg",
          body: `<div class="question-stem" style="font-size:15px">${U.esc(q.question)}</div>
            <div class="review-block mt-16"><b>参考答案</b>${U.esc(q.reference)}</div>
            <div class="review-block"><b>追问提示</b>${U.esc(q.followUp)}</div>
            <div class="review-block"><b>评分要点</b>${(q.scorePoints || []).map((p) => `<div>· ${U.esc(p)}</div>`).join("")}</div>`,
          actions: [{ label: "关闭", cls: "btn-ghost" }]
        });
      });
    });
    document.querySelectorAll("[data-edit]").forEach((btn) => {
      btn.addEventListener("click", () => U.toast("编辑表单（演示）：" + btn.getAttribute("data-edit"), "info"));
    });
    const imp = document.getElementById("question-import");
    if (imp) imp.addEventListener("click", () => importModal(A.state.questionTab === "practice" ? "practice" : "interview"));
    const add = document.getElementById("question-add");
    if (add) add.addEventListener("click", () => addModal("question"));
    A.bindStatusActions();
  };
})();
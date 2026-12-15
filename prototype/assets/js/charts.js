/* =========================================================
   轻量图表：单序列折线、条形、仪表、分段条、迷你趋势
   全部为纯 SVG / HTML，无外部依赖
   ========================================================= */
window.YSCharts = (function () {
  "use strict";

  const C = {
    surface: "#ffffff",
    ink: "#0b0b0b",
    ink2: "#52514e",
    muted: "#898781",
    grid: "#e1e0d9",
    axis: "#c3c2b7",
    blue: "#2a78d6",
    blueSoft: "#b7d3f6",
    blueTrack: "#edf1f7",
    orange: "#eb6834",
    aqua: "#1baf7a",
    yellow: "#eda100"
  };

  const esc = (s) => String(s == null ? "" : s)
    .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");

  function niceMax(max) {
    if (max <= 10) return 10;
    const step = Math.pow(10, Math.floor(Math.log10(max)));
    const n = Math.ceil(max / step) * step;
    return n;
  }

  /* ---------- Sparkline ---------- */
  function sparkline(values, opts) {
    opts = opts || {};
    const w = opts.width || 92, h = opts.height || 30;
    if (!values || values.length < 2) return "";
    const min = Math.min.apply(null, values);
    const max = Math.max.apply(null, values);
    const span = max - min || 1;
    const pts = values.map((v, i) => {
      const x = (i / (values.length - 1)) * (w - 4) + 2;
      const y = h - 3 - ((v - min) / span) * (h - 8);
      return [x, y];
    });
    const d = pts.map((p, i) => (i === 0 ? "M" : "L") + p[0].toFixed(1) + "," + p[1].toFixed(1)).join(" ");
    const last = pts[pts.length - 1];
    return `<svg class="sparkline" viewBox="0 0 ${w} ${h}" role="img" aria-label="趋势迷你图">
      <path d="${d}" fill="none" stroke="${C.blueSoft}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
      <circle cx="${last[0].toFixed(1)}" cy="${last[1].toFixed(1)}" r="3" fill="${C.blue}" stroke="${C.surface}" stroke-width="1.5"/>
    </svg>`;
  }

  /* ---------- Line chart ---------- */
  function lineChart(container, data, opts) {
    if (!container) return;
    opts = opts || {};
    const render = function () {
      const width = Math.max(container.clientWidth || 640, 320);
      const height = opts.height || 250;
      const pad = { top: 14, right: 14, bottom: 28, left: 38 };
      const plotW = width - pad.left - pad.right;
      const plotH = height - pad.top - pad.bottom;
      const values = data.map((d) => d.value);
      const max = niceMax(Math.max.apply(null, values) * 1.08);
      const x = (i) => pad.left + (data.length === 1 ? plotW / 2 : (i / (data.length - 1)) * plotW);
      const y = (v) => pad.top + plotH - (v / max) * plotH;

      const line = data.map((d, i) => (i === 0 ? "M" : "L") + x(i).toFixed(1) + "," + y(d.value).toFixed(1)).join(" ");
      const area = `${line} L${x(data.length - 1).toFixed(1)},${(pad.top + plotH).toFixed(1)} L${x(0).toFixed(1)},${(pad.top + plotH).toFixed(1)} Z`;

      const ticks = 4;
      let grid = "";
      for (let i = 0; i <= ticks; i++) {
        const v = (max / ticks) * i;
        const yy = y(v);
        grid += `<line x1="${pad.left}" y1="${yy.toFixed(1)}" x2="${width - pad.right}" y2="${yy.toFixed(1)}" stroke="${C.grid}" stroke-width="1"/>`;
        grid += `<text x="${pad.left - 10}" y="${(yy + 3.5).toFixed(1)}" text-anchor="end" font-size="10" fill="${C.muted}" style="font-variant-numeric:tabular-nums">${Math.round(v)}</text>`;
      }

      const labelCount = 5;
      let xLabels = "";
      for (let i = 0; i < labelCount; i++) {
        const idx = Math.round((i / (labelCount - 1)) * (data.length - 1));
        const anchor = i === 0 ? "start" : i === labelCount - 1 ? "end" : "middle";
        xLabels += `<text x="${x(idx).toFixed(1)}" y="${height - 8}" text-anchor="${anchor}" font-size="10" fill="${C.muted}">${esc(data[idx].label)}</text>`;
      }

      const last = data[data.length - 1];
      const svg = `<svg class="chart-svg" viewBox="0 0 ${width} ${height}" height="${height}" role="img" aria-label="${esc(opts.aria || "趋势图")}">
        <defs>
          <linearGradient id="areaGrad" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="${C.blue}" stop-opacity=".16"/>
            <stop offset="100%" stop-color="${C.blue}" stop-opacity="0"/>
          </linearGradient>
        </defs>
        ${grid}
        <path d="${area}" fill="url(#areaGrad)"/>
        <path d="${line}" fill="none" stroke="${C.blue}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
        <circle cx="${x(data.length - 1).toFixed(1)}" cy="${y(last.value).toFixed(1)}" r="4" fill="${C.blue}" stroke="${C.surface}" stroke-width="2"/>
        <line class="crosshair" x1="0" y1="${pad.top}" x2="0" y2="${pad.top + plotH}" stroke="${C.axis}" stroke-width="1" opacity="0"/>
        <circle class="hover-dot" cx="0" cy="0" r="4" fill="${C.blue}" stroke="${C.surface}" stroke-width="2" opacity="0"/>
        ${xLabels}
        <rect class="hit" x="${pad.left}" y="${pad.top}" width="${plotW}" height="${plotH}" fill="transparent" tabindex="0" role="application" aria-label="使用左右方向键查看每日数据"/>
      </svg>
      <div class="chart-tooltip" role="status" aria-live="polite"></div>`;
      container.innerHTML = svg;

      const svgEl = container.querySelector("svg");
      const tip = container.querySelector(".chart-tooltip");
      const cross = container.querySelector(".crosshair");
      const dot = container.querySelector(".hover-dot");
      const hit = container.querySelector(".hit");
      let active = -1;

      function show(i) {
        if (i < 0 || i >= data.length) return;
        active = i;
        const d = data[i];
        const px = x(i), py = y(d.value);
        cross.setAttribute("x1", px); cross.setAttribute("x2", px);
        cross.setAttribute("y1", pad.top); cross.setAttribute("y2", pad.top + plotH);
        cross.setAttribute("opacity", "1");
        dot.setAttribute("cx", px); dot.setAttribute("cy", py); dot.setAttribute("opacity", "1");
        tip.innerHTML = `<div class="tt-value">${esc(d.value)}</div><div class="tt-label">${esc(d.label)} · 日活</div>`;
        const left = Math.min(Math.max(px, 70), width - 70);
        tip.style.left = left + "px";
        tip.style.top = (py - 10) + "px";
        tip.classList.add("show");
      }
      function hide() {
        tip.classList.remove("show");
        cross.setAttribute("opacity", "0");
        dot.setAttribute("opacity", "0");
        active = -1;
      }
      hit.addEventListener("pointermove", function (e) {
        const rect = svgEl.getBoundingClientRect();
        const rel = ((e.clientX - rect.left) / rect.width) * width;
        const t = (rel - pad.left) / plotW;
        const i = Math.max(0, Math.min(data.length - 1, Math.round(t * (data.length - 1))));
        show(i);
      });
      hit.addEventListener("pointerleave", hide);
      hit.addEventListener("focus", function () { show(active >= 0 ? active : data.length - 1); });
      hit.addEventListener("blur", hide);
      hit.addEventListener("keydown", function (e) {
        if (e.key === "ArrowLeft" || e.key === "ArrowRight") {
          e.preventDefault();
          const start = active >= 0 ? active : data.length - 1;
          const next = Math.max(0, Math.min(data.length - 1, start + (e.key === "ArrowRight" ? 1 : -1)));
          show(next);
        }
        if (e.key === "Escape") hide();
      });

      // Table view
      const tableTarget = opts.tableTarget && document.getElementById(opts.tableTarget);
      if (tableTarget) {
        tableTarget.innerHTML = `<table class="table"><thead><tr><th>日期</th><th>日活</th></tr></thead><tbody>${data.map((d) => `<tr><td>${esc(d.label)}</td><td>${esc(d.value)}</td></tr>`).join("")}</tbody></table>`;
      }
    };
    render();
    if (window.ResizeObserver) {
      let raf = 0;
      const ro = new ResizeObserver(function () {
        cancelAnimationFrame(raf);
        raf = requestAnimationFrame(render);
      });
      ro.observe(container);
    }
  }

  /* ---------- Bar list ---------- */
  function barList(container, rows, opts) {
    if (!container) return;
    opts = opts || {};
    const max = opts.max || 100;
    container.innerHTML = rows.map((r) => `
      <div class="bar-row" title="${esc(r.name)}：${esc(r.value)}${esc(opts.unit || "%")}">
        <span class="name">${esc(r.name)}</span>
        <div class="bar-track"><div class="bar-fill" style="width:${Math.max(0, Math.min(100, (r.value / max) * 100)).toFixed(1)}%"></div></div>
        <span class="val">${esc(r.value)}${esc(opts.unit || "%")}</span>
      </div>`).join("");
    const tableTarget = opts.tableTarget && document.getElementById(opts.tableTarget);
    if (tableTarget) {
      tableTarget.innerHTML = `<table class="table"><thead><tr><th>项目</th><th>${esc(opts.valueLabel || "完成度")}</th></tr></thead><tbody>${rows.map((r) => `<tr><td>${esc(r.name)}</td><td>${esc(r.value)}${esc(opts.unit || "%")}</td></tr>`).join("")}</tbody></table>`;
    }
  }

  /* ---------- Meter list ---------- */
  function meterList(container, rows, opts) {
    if (!container) return;
    opts = opts || {};
    container.innerHTML = rows.map((r) => `
      <div class="ability-row" title="${esc(r.name)}：${esc(r.value)} 分">
        <span class="name">${esc(r.name)}</span>
        <div class="bar-track"><div class="bar-fill" style="width:${Math.max(0, Math.min(100, r.value)).toFixed(1)}%"></div></div>
        <span class="val">${esc(r.value)}</span>
      </div>`).join("");
    const tableTarget = opts.tableTarget && document.getElementById(opts.tableTarget);
    if (tableTarget) {
      tableTarget.innerHTML = `<table class="table"><thead><tr><th>能力项</th><th>得分</th></tr></thead><tbody>${rows.map((r) => `<tr><td>${esc(r.name)}</td><td>${esc(r.value)}</td></tr>`).join("")}</tbody></table>`;
    }
  }

  /* ---------- Segmented bar ---------- */
  function segmented(container, parts) {
    if (!container) return;
    const total = parts.reduce((s, p) => s + p.value, 0) || 1;
    const bar = parts.map((p) => {
      const pct = (p.value / total) * 100;
      const label = pct >= 12 ? `${Math.round(pct)}%` : "";
      const dark = String(p.color).indexOf("eda100") !== -1 || String(p.color).indexOf("series-4") !== -1;
      return `<span style="flex:${p.value};background:${p.color};${dark ? "color:#0b0b0b" : ""}" title="${esc(p.name)}：${p.value}%">${label}</span>`;
    }).join("");
    const legend = parts.map((p) => `<span class="legend-item"><i class="legend-swatch" style="background:${p.color}"></i>${esc(p.name)} ${p.value}%</span>`).join("");
    container.innerHTML = `<div class="segmented" role="img" aria-label="题型分布">${bar}</div><div class="legend">${legend}</div>
      <details class="chart-table"><summary class="small muted" style="cursor:pointer;margin-top:8px">查看数据表</summary>
        <table class="table" style="margin-top:8px"><thead><tr><th>题型</th><th>占比</th></tr></thead><tbody>${parts.map((p) => `<tr><td>${esc(p.name)}</td><td>${p.value}%</td></tr>`).join("")}</tbody></table>
      </details>`;
  }

  /* ---------- Toggle helpers ---------- */
  function initToggles() {
    document.querySelectorAll("[data-chart-toggle]").forEach(function (btn) {
      if (btn.dataset.bound) return;
      btn.dataset.bound = "1";
      btn.addEventListener("click", function () {
        const target = document.getElementById(btn.getAttribute("data-chart-toggle"));
        if (!target) return;
        const isHidden = target.classList.toggle("hidden");
        btn.textContent = isHidden ? "表格" : "收起表格";
        btn.setAttribute("aria-expanded", String(!isHidden));
      });
    });
  }

  return { sparkline, lineChart, barList, meterList, segmented, initToggles, colors: C };
})();
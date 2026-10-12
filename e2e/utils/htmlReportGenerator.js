const fs = require("fs");
const path = require("path");

function escapeHtml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

function buildBadge(status) {
  const className = status === "passed" ? "pass" : "fail";
  return `<span class="badge ${className}">${escapeHtml(status.toUpperCase())}</span>`;
}

function generateHtmlReport(results, stats, outputPath) {
  fs.mkdirSync(path.dirname(outputPath), { recursive: true });

  const rows = results
    .map((test, index) => `
      <tr>
        <td>${index + 1}</td>
        <td>${escapeHtml(test.type)}</td>
        <td>${escapeHtml(test.category)}</td>
        <td>${escapeHtml(test.title)}</td>
        <td>${buildBadge(test.status)}</td>
        <td>${escapeHtml(test.durationMs)} ms</td>
        <td><pre>${escapeHtml(test.error || "")}</pre></td>
      </tr>`)
    .join("");

  const chartRows = Object.entries(stats.byType)
    .map(([type, item]) => {
      const total = item.passed + item.failed;
      const passRate = total ? Math.round((item.passed / total) * 100) : 0;
      return `
        <div class="bar-row">
          <div class="bar-label">${escapeHtml(type)}</div>
          <div class="bar-track"><div class="bar-fill" style="width:${passRate}%"></div></div>
          <div class="bar-value">${passRate}%</div>
        </div>`;
    })
    .join("");

  const html = `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>MedAssist Selenium Execution Report</title>
  <style>
    :root { color-scheme: dark; --bg:#0b1020; --panel:#121a2e; --line:#26334f; --text:#e9eefc; --muted:#9ba8c7; --green:#20c997; --red:#ff6b6b; --blue:#6ea8fe; }
    * { box-sizing: border-box; }
    body { margin:0; font-family: Inter, ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; background:var(--bg); color:var(--text); }
    header { padding:32px; border-bottom:1px solid var(--line); background:#0f1730; }
    h1 { margin:0 0 8px; font-size:28px; letter-spacing:0; }
    p { margin:0; color:var(--muted); }
    main { padding:32px; display:grid; gap:24px; }
    .cards { display:grid; grid-template-columns:repeat(auto-fit,minmax(180px,1fr)); gap:16px; }
    .card { background:var(--panel); border:1px solid var(--line); border-radius:8px; padding:18px; }
    .metric { font-size:30px; font-weight:800; }
    .label { color:var(--muted); font-size:13px; margin-top:4px; }
    .bar-row { display:grid; grid-template-columns:150px 1fr 54px; gap:12px; align-items:center; margin:10px 0; }
    .bar-label, .bar-value { color:var(--muted); font-size:13px; }
    .bar-track { height:10px; background:#202b46; border-radius:999px; overflow:hidden; }
    .bar-fill { height:100%; background:linear-gradient(90deg,var(--green),var(--blue)); }
    table { width:100%; border-collapse:collapse; background:var(--panel); border:1px solid var(--line); border-radius:8px; overflow:hidden; }
    th, td { border-bottom:1px solid var(--line); padding:10px; text-align:left; font-size:13px; vertical-align:top; }
    th { color:#c6d3f5; background:#18223a; position:sticky; top:0; }
    pre { margin:0; white-space:pre-wrap; color:#ffb4b4; max-width:520px; }
    .badge { display:inline-flex; border-radius:999px; padding:4px 8px; font-size:11px; font-weight:800; }
    .pass { color:#061b13; background:var(--green); }
    .fail { color:#2a0808; background:var(--red); }
    .table-wrap { max-height:680px; overflow:auto; border-radius:8px; }
  </style>
</head>
<body>
  <header>
    <h1>MedAssist Selenium Execution Report</h1>
    <p>Generated at ${escapeHtml(new Date().toISOString())}</p>
  </header>
  <main>
    <section class="cards">
      <div class="card"><div class="metric">${stats.total}</div><div class="label">Total Assertions</div></div>
      <div class="card"><div class="metric">${stats.passed}</div><div class="label">Passed</div></div>
      <div class="card"><div class="metric">${stats.failed}</div><div class="label">Failed</div></div>
      <div class="card"><div class="metric">${stats.passRate}%</div><div class="label">Pass Rate</div></div>
      <div class="card"><div class="metric">${stats.avgDurationMs} ms</div><div class="label">Average Duration</div></div>
    </section>
    <section class="card">
      <h2>Testing Types Summary</h2>
      ${chartRows}
    </section>
    <section>
      <h2>Detailed Test Cases</h2>
      <div class="table-wrap">
        <table>
          <thead><tr><th>#</th><th>Type</th><th>Category</th><th>Test</th><th>Status</th><th>Duration</th><th>Error</th></tr></thead>
          <tbody>${rows}</tbody>
        </table>
      </div>
    </section>
  </main>
</body>
</html>`;

  fs.writeFileSync(outputPath, html);
}

module.exports = { generateHtmlReport };

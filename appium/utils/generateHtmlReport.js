const fs = require("fs");
const path = require("path");
const { summarize } = require("./xlsxReporter");

function escapeHtml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

function generateHtmlReport(tests, outputPath) {
  fs.mkdirSync(path.dirname(outputPath), { recursive: true });
  const summary = summarize(tests);
  const rows = tests.map((test, index) => `
    <tr>
      <td>${index + 1}</td>
      <td>${escapeHtml(test.category)}</td>
      <td>${escapeHtml(test.title)}</td>
      <td><span class="badge ${test.status === "passed" ? "pass" : "fail"}">${escapeHtml(test.status)}</span></td>
      <td>${escapeHtml(test.durationMs)} ms</td>
      <td><pre>${escapeHtml(test.error || "")}</pre></td>
    </tr>`).join("");

  const html = `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>MedAssist Android Appium Report</title>
  <style>
    :root { color-scheme: dark; --bg:#0b1020; --panel:#121a2e; --line:#26334f; --text:#e9eefc; --muted:#9ba8c7; --green:#20c997; --red:#ff6b6b; }
    body { margin:0; background:var(--bg); color:var(--text); font-family:Inter, ui-sans-serif, system-ui, sans-serif; }
    header { padding:32px; background:#0f1730; border-bottom:1px solid var(--line); }
    h1 { margin:0 0 8px; font-size:28px; letter-spacing:0; }
    main { padding:32px; display:grid; gap:24px; }
    .cards { display:grid; grid-template-columns:repeat(auto-fit,minmax(170px,1fr)); gap:16px; }
    .card { background:var(--panel); border:1px solid var(--line); border-radius:8px; padding:18px; }
    .metric { font-size:30px; font-weight:800; }
    .label { color:var(--muted); font-size:13px; }
    table { width:100%; border-collapse:collapse; background:var(--panel); border:1px solid var(--line); border-radius:8px; overflow:hidden; }
    th, td { padding:10px; border-bottom:1px solid var(--line); text-align:left; vertical-align:top; font-size:13px; }
    th { background:#18223a; }
    pre { margin:0; white-space:pre-wrap; color:#ffb4b4; }
    .badge { border-radius:999px; padding:4px 8px; font-size:11px; font-weight:800; }
    .pass { color:#061b13; background:var(--green); }
    .fail { color:#2a0808; background:var(--red); }
    .table-wrap { max-height:720px; overflow:auto; }
  </style>
</head>
<body>
  <header>
    <h1>MedAssist Android Appium Report</h1>
    <p>Generated at ${escapeHtml(new Date().toISOString())}</p>
  </header>
  <main>
    <section class="cards">
      <div class="card"><div class="metric">${summary.total}</div><div class="label">Total Tests</div></div>
      <div class="card"><div class="metric">${summary.passed}</div><div class="label">Passed</div></div>
      <div class="card"><div class="metric">${summary.failed}</div><div class="label">Failed</div></div>
      <div class="card"><div class="metric">${summary.passRate}%</div><div class="label">Pass Rate</div></div>
    </section>
    <section class="table-wrap">
      <table>
        <thead><tr><th>#</th><th>Category</th><th>Test</th><th>Status</th><th>Duration</th><th>Error</th></tr></thead>
        <tbody>${rows}</tbody>
      </table>
    </section>
  </main>
</body>
</html>`;

  fs.writeFileSync(outputPath, html);
  return summary;
}

module.exports = { generateHtmlReport };

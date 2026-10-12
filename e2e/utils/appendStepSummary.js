const fs = require("fs");
const path = require("path");

const resultsPath = process.argv[2] || path.resolve(process.cwd(), "Test_Results", "selenium-results.json");
const stepSummaryPath = process.env.GITHUB_STEP_SUMMARY;
const pagesBaseUrl = process.env.PAGES_BASE_URL || "";

if (!fs.existsSync(resultsPath)) {
  console.error(`Selenium results not found: ${resultsPath}`);
  process.exit(1);
}

const { stats } = JSON.parse(fs.readFileSync(resultsPath, "utf8"));
const latestReportUrl = pagesBaseUrl ? `${pagesBaseUrl.replace(/\/+$/, "")}/reports/latest/execution-report.html` : "reports/latest/execution-report.html";

const markdown = [
  "## MedAssist Web E2E Summary",
  "",
  "| Metric | Value |",
  "| --- | ---: |",
  `| Total assertions | ${stats.total} |`,
  `| Passed | ${stats.passed} |`,
  `| Failed | ${stats.failed} |`,
  `| Pass rate | ${stats.passRate}% |`,
  `| Average duration | ${stats.avgDurationMs} ms |`,
  "",
  `Latest HTML report: ${latestReportUrl}`,
  "",
].join("\n");

console.log(markdown);

if (stepSummaryPath) {
  fs.appendFileSync(stepSummaryPath, markdown);
}

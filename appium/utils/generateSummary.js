const fs = require("fs");
const path = require("path");
const { loadJsonl, summarize } = require("./xlsxReporter");

const resultsPath = process.argv[2] || path.resolve(process.cwd(), ".wdio-results.jsonl");
const tests = loadJsonl(resultsPath);
const summary = summarize(tests);

const markdown = [
  "## MedAssist Android Appium Summary",
  "",
  "| Metric | Value |",
  "| --- | ---: |",
  `| Total tests | ${summary.total} |`,
  `| Passed | ${summary.passed} |`,
  `| Failed | ${summary.failed} |`,
  `| Pass rate | ${summary.passRate}% |`,
  "",
].join("\n");

console.log(markdown);

if (process.env.GITHUB_STEP_SUMMARY) {
  fs.appendFileSync(process.env.GITHUB_STEP_SUMMARY, markdown);
}

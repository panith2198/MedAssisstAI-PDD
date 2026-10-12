const path = require("path");
const { recordTest, generateReport, startRun } = require("./xlsxReporter");
const { generateHtmlReport } = require("./generateHtmlReport");

async function main() {
  startRun();
  const fallback = {
    category: "Infrastructure",
    title: "Appium or WDIO setup failed before test execution",
    status: "failed",
    durationMs: 20,
    error: process.env.FALLBACK_ERROR || "No WDIO result rows were produced.",
  };

  recordTest(fallback);
  const tests = [fallback];
  await generateReport(path.resolve(process.cwd(), "Test_Results", "Excel", "appium-report.xlsx"), tests);
  generateHtmlReport(tests, path.resolve(process.cwd(), "Test_Results", "HTML", "execution-report.html"));
}

main().catch((error) => {
  console.error(error);
  process.exit(1);
});

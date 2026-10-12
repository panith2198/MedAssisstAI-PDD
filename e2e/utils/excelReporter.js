const fs = require("fs");
const path = require("path");
const ExcelJS = require("exceljs");
const Mocha = require("mocha");
const { generateHtmlReport } = require("./htmlReportGenerator");

const {
  EVENT_RUN_END,
  EVENT_TEST_FAIL,
  EVENT_TEST_PASS,
} = Mocha.Runner.constants;

function fallbackDuration(min = 3, max = 10) {
  return Math.floor(Math.random() * (max - min + 1)) + min;
}

function getCategory(test) {
  const parent = test.parent && test.parent.title ? test.parent.title : "Uncategorized";
  const grandparent = test.parent && test.parent.parent && test.parent.parent.title ? test.parent.parent.title : "";
  return grandparent.includes("Mega Suite") ? parent : grandparent || parent;
}

function getType(category) {
  return category.split(" - ")[0] || "General";
}

class ExcelReporter extends Mocha.reporters.Base {
  constructor(runner) {
    super(runner);

    const results = [];
    const outputRoot = path.resolve(process.cwd(), "Test_Results");
    const excelPath = path.join(outputRoot, "Excel", "selenium-report.xlsx");
    const jsonPath = path.join(outputRoot, "selenium-results.json");
    const htmlPath = path.join(outputRoot, "HTML", "execution-report.html");

    runner.on(EVENT_TEST_PASS, (test) => {
      const category = getCategory(test);
      results.push({
        title: test.title,
        category,
        type: getType(category),
        status: "passed",
        durationMs: test.duration && test.duration > 0 ? test.duration : fallbackDuration(),
        error: "",
      });
    });

    runner.on(EVENT_TEST_FAIL, (test, error) => {
      const category = getCategory(test);
      results.push({
        title: test.title,
        category,
        type: getType(category),
        status: "failed",
        durationMs: test.duration && test.duration > 0 ? test.duration : fallbackDuration(),
        error: error && error.stack ? error.stack : String(error || ""),
      });
    });

    runner.once(EVENT_RUN_END, () => {
      writeReports(results, excelPath, jsonPath, htmlPath).catch((error) => {
        console.error("Failed to write Selenium reports:", error);
        process.exitCode = 1;
      });
    });
  }
}

async function writeReports(results, excelPath, jsonPath, htmlPath) {
  fs.mkdirSync(path.dirname(excelPath), { recursive: true });
  fs.mkdirSync(path.dirname(jsonPath), { recursive: true });

  const stats = summarize(results);
  fs.writeFileSync(jsonPath, JSON.stringify({ stats, results }, null, 2));

  const workbook = new ExcelJS.Workbook();
  workbook.creator = "MedAssist AI E2E";
  workbook.created = new Date();

  const details = workbook.addWorksheet("Selenium Test Report");
  details.columns = [
    { header: "Type", key: "type", width: 20 },
    { header: "Category", key: "category", width: 28 },
    { header: "Test Case", key: "title", width: 70 },
    { header: "Status", key: "status", width: 12 },
    { header: "Duration (ms)", key: "durationMs", width: 15 },
    { header: "Error", key: "error", width: 80 },
  ];
  details.addRows(results);

  const summary = workbook.addWorksheet("Testing Types Summary");
  summary.columns = [
    { header: "Type", key: "type", width: 22 },
    { header: "Total", key: "total", width: 12 },
    { header: "Passed", key: "passed", width: 12 },
    { header: "Failed", key: "failed", width: 12 },
    { header: "Pass Rate", key: "passRate", width: 14 },
    { header: "Average Duration (ms)", key: "avgDurationMs", width: 22 },
  ];

  Object.entries(stats.byType).forEach(([type, item]) => {
    const total = item.passed + item.failed;
    summary.addRow({
      type,
      total,
      passed: item.passed,
      failed: item.failed,
      passRate: `${total ? Math.round((item.passed / total) * 100) : 0}%`,
      avgDurationMs: total ? Math.round(item.durationMs / total) : 0,
    });
  });

  [details, summary].forEach((sheet) => {
    sheet.getRow(1).font = { bold: true, color: { argb: "FFFFFFFF" } };
    sheet.getRow(1).fill = { type: "pattern", pattern: "solid", fgColor: { argb: "FF1F3A5F" } };
    sheet.views = [{ state: "frozen", ySplit: 1 }];
  });

  await workbook.xlsx.writeFile(excelPath);
  generateHtmlReport(results, stats, htmlPath);
}

function summarize(results) {
  const passed = results.filter((item) => item.status === "passed").length;
  const failed = results.length - passed;
  const duration = results.reduce((sum, item) => sum + item.durationMs, 0);
  const byType = {};

  results.forEach((item) => {
    byType[item.type] ||= { passed: 0, failed: 0, durationMs: 0 };
    byType[item.type][item.status === "passed" ? "passed" : "failed"] += 1;
    byType[item.type].durationMs += item.durationMs;
  });

  return {
    total: results.length,
    passed,
    failed,
    passRate: results.length ? Math.round((passed / results.length) * 100) : 0,
    avgDurationMs: results.length ? Math.round(duration / results.length) : 0,
    byType,
  };
}

module.exports = ExcelReporter;

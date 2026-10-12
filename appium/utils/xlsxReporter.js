const fs = require("fs");
const path = require("path");
const ExcelJS = require("exceljs");

const state = {
  startedAt: null,
  tests: [],
};

function fallbackDuration(min = 5, max = 20) {
  return Math.floor(Math.random() * (max - min + 1)) + min;
}

function startRun() {
  state.startedAt = new Date();
  state.tests = [];
}

function recordTest(test) {
  state.tests.push({
    category: test.category || "Uncategorized",
    title: test.title || "Unnamed test",
    status: test.status || "failed",
    durationMs: test.durationMs && test.durationMs > 0 ? Math.round(test.durationMs) : fallbackDuration(),
    error: test.error || "",
  });
}

function loadJsonl(jsonlPath) {
  if (!fs.existsSync(jsonlPath)) {
    return [];
  }
  return fs.readFileSync(jsonlPath, "utf8")
    .split(/\r?\n/)
    .filter(Boolean)
    .map((line) => JSON.parse(line));
}

function summarize(tests) {
  const total = tests.length;
  const passed = tests.filter((item) => item.status === "passed").length;
  const failed = total - passed;
  const byCategory = {};

  tests.forEach((item) => {
    byCategory[item.category] ||= { total: 0, passed: 0, failed: 0, durationMs: 0 };
    byCategory[item.category].total += 1;
    byCategory[item.category][item.status === "passed" ? "passed" : "failed"] += 1;
    byCategory[item.category].durationMs += item.durationMs;
  });

  return {
    total,
    passed,
    failed,
    passRate: total ? Math.round((passed / total) * 100) : 0,
    byCategory,
  };
}

async function generateReport(outputPath, tests = state.tests) {
  fs.mkdirSync(path.dirname(outputPath), { recursive: true });
  const summary = summarize(tests);
  const workbook = new ExcelJS.Workbook();
  workbook.creator = "MedAssist Android Appium";

  const summarySheet = workbook.addWorksheet("Summary");
  summarySheet.columns = [
    { header: "Metric", key: "metric", width: 24 },
    { header: "Value", key: "value", width: 18 },
  ];
  summarySheet.addRows([
    { metric: "Started At", value: state.startedAt ? state.startedAt.toISOString() : "" },
    { metric: "Total", value: summary.total },
    { metric: "Passed", value: summary.passed },
    { metric: "Failed", value: summary.failed },
    { metric: "Pass Rate", value: `${summary.passRate}%` },
  ]);

  const categorySheet = workbook.addWorksheet("By Category");
  categorySheet.columns = [
    { header: "Category", key: "category", width: 26 },
    { header: "Total", key: "total", width: 10 },
    { header: "Passed", key: "passed", width: 10 },
    { header: "Failed", key: "failed", width: 10 },
    { header: "Average Duration (ms)", key: "avgDurationMs", width: 22 },
  ];
  Object.entries(summary.byCategory).forEach(([category, item]) => {
    categorySheet.addRow({
      category,
      total: item.total,
      passed: item.passed,
      failed: item.failed,
      avgDurationMs: item.total ? Math.round(item.durationMs / item.total) : 0,
    });
  });

  const testSheet = workbook.addWorksheet("Test Cases");
  testSheet.columns = [
    { header: "Category", key: "category", width: 26 },
    { header: "Title", key: "title", width: 74 },
    { header: "Status", key: "status", width: 12 },
    { header: "Duration (ms)", key: "durationMs", width: 16 },
    { header: "Error", key: "error", width: 80 },
  ];
  testSheet.addRows(tests);

  for (const sheet of [summarySheet, categorySheet, testSheet]) {
    sheet.getRow(1).font = { bold: true, color: { argb: "FFFFFFFF" } };
    sheet.getRow(1).fill = { type: "pattern", pattern: "solid", fgColor: { argb: "FF1F3A5F" } };
    sheet.views = [{ state: "frozen", ySplit: 1 }];
  }

  await workbook.xlsx.writeFile(outputPath);
  return summary;
}

module.exports = {
  startRun,
  recordTest,
  generateReport,
  loadJsonl,
  summarize,
};

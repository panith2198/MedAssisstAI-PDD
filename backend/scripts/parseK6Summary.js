#!/usr/bin/env node

const fs = require("fs");
const path = require("path");

const summaryPath = process.argv[2] || path.join(process.cwd(), "summary.json");
const summaryOutputPath = process.env.GITHUB_STEP_SUMMARY;

function readSummary(filePath) {
  try {
    return JSON.parse(fs.readFileSync(filePath, "utf8"));
  } catch (error) {
    console.error(`Unable to read k6 summary at ${filePath}: ${error.message}`);
    process.exitCode = 1;
    return null;
  }
}

function getMetricValue(metricObj, key, fallback = 0) {
  if (!metricObj || typeof metricObj !== "object") {
    return fallback;
  }

  const value = metricObj.values && Object.prototype.hasOwnProperty.call(metricObj.values, key)
    ? metricObj.values[key]
    : metricObj[key];

  const numberValue = Number(value);
  return Number.isFinite(numberValue) ? numberValue : fallback;
}

function getCount(summary, metricName) {
  const metric = summary.metrics && summary.metrics[metricName];
  return getMetricValue(metric, "count", getMetricValue(metric, "passes", 0));
}

function formatNumber(value, digits = 2) {
  return Number(value || 0).toLocaleString("en-US", {
    minimumFractionDigits: digits,
    maximumFractionDigits: digits,
  });
}

function formatPercent(value) {
  return `${formatNumber(Number(value || 0) * 100, 2)}%`;
}

function buildMarkdown(summary) {
  const metrics = summary.metrics || {};
  const httpReqs = metrics.http_reqs || {};
  const duration = metrics.http_req_duration || {};
  const failures = metrics.http_req_failed || {};
  const checks = metrics.checks || {};

  const rps = getMetricValue(httpReqs, "rate");
  const totalRequests = getCount(summary, "http_reqs");
  const avgMs = getMetricValue(duration, "avg");
  const minMs = getMetricValue(duration, "min");
  const maxMs = getMetricValue(duration, "max");
  const p95Ms = getMetricValue(duration, "p(95)");
  const failureRate = getMetricValue(failures, "rate");
  const checkRate = getMetricValue(checks, "rate");
  const passedChecks = getMetricValue(checks, "passes");
  const failedChecks = getMetricValue(checks, "fails");

  const status = failureRate < 0.05 && p95Ms < 1500 && checkRate > 0.95 ? "PASS" : "REVIEW";

  return [
    "## MedAssist AI API Load Test Summary",
    "",
    `**Result:** ${status}`,
    "",
    "| Metric | Value |",
    "| --- | ---: |",
    `| Virtual users | ${process.env.LOAD_TEST_VUS || "100"} |`,
    `| Duration | ${process.env.LOAD_TEST_DURATION || "1m"} |`,
    `| Requests per second | ${formatNumber(rps)} req/sec |`,
    `| Total requests | ${Math.round(totalRequests).toLocaleString("en-US")} |`,
    `| Average response time | ${formatNumber(avgMs)} ms |`,
    `| Min response time | ${formatNumber(minMs)} ms |`,
    `| Max response time | ${formatNumber(maxMs)} ms |`,
    `| p95 response time | ${formatNumber(p95Ms)} ms |`,
    `| Request failure rate | ${formatPercent(failureRate)} |`,
    `| Assertion check rate | ${formatPercent(checkRate)} |`,
    `| Passed checks | ${Math.round(passedChecks).toLocaleString("en-US")} |`,
    `| Failed checks | ${Math.round(failedChecks).toLocaleString("en-US")} |`,
    "",
    "Thresholds: request failures under 5%, p95 latency under 1.5 seconds, and checks over 95%.",
    "",
  ].join("\n");
}

const summary = readSummary(summaryPath);
if (summary) {
  const markdown = buildMarkdown(summary);
  console.log(markdown);

  if (summaryOutputPath) {
    fs.appendFileSync(summaryOutputPath, `${markdown}\n`);
  }
}

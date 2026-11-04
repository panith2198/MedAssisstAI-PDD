const fs = require("fs");
const path = require("path");
const reporter = require("./utils/xlsxReporter");
const { generateHtmlReport } = require("./utils/generateHtmlReport");

const resultsPath = path.resolve(__dirname, ".wdio-results.jsonl");
const outputExcel = path.resolve(__dirname, "Test_Results", "Excel", "appium-report.xlsx");
const outputHtml = path.resolve(__dirname, "Test_Results", "HTML", "execution-report.html");
const apkPath = process.env.APK_PATH || path.resolve(__dirname, "..", "frontend", "app", "build", "outputs", "apk", "debug", "app-debug.apk");

function appendResult(row) {
  fs.appendFileSync(resultsPath, `${JSON.stringify(row)}\n`);
}

exports.config = {
  runner: "local",
  port: Number(process.env.APPIUM_PORT || 4723),
  specs: [process.env.WDIO_CI_SPEC || "./tests/12_e2e/android_stability_300.test.js"],
  maxInstances: 1,
  logLevel: "info",
  bail: 0,
  waitforTimeout: 20000,
  connectionRetryTimeout: 120000,
  connectionRetryCount: 1,
  framework: "mocha",
  reporters: ["spec"],
  mochaOpts: {
    ui: "bdd",
    timeout: 120000,
  },
  capabilities: [{
    platformName: "Android",
    "appium:automationName": "UiAutomator2",
    "appium:deviceName": process.env.APPIUM_DEVICE_NAME || "Android Emulator",
    "appium:app": apkPath,
    "appium:appPackage": "com.medassist.ai",
    "appium:appActivity": ".MainActivity",
    "appium:autoGrantPermissions": true,
    "appium:noReset": false,
    "appium:newCommandTimeout": 180,
  }],
  onPrepare() {
    fs.rmSync(resultsPath, { force: true });
    reporter.startRun();
  },
  afterTest(test, _context, result) {
    const row = {
      category: test.parent || "Uncategorized",
      title: test.title,
      status: result.passed ? "passed" : "failed",
      durationMs: result.duration || 0,
      error: result.error && result.error.stack ? result.error.stack : "",
    };
    appendResult(row);
  },
  after(_result, _capabilities, specs) {
    if (!fs.existsSync(resultsPath)) {
      appendResult({
        category: "Infrastructure",
        title: `WDIO completed without test rows for ${specs.join(", ")}`,
        status: "failed",
        durationMs: 20,
        error: "No afterTest rows were recorded. Appium setup may have failed before tests ran.",
      });
    }
  },
  async onComplete() {
    const tests = reporter.loadJsonl(resultsPath);
    await reporter.generateReport(outputExcel, tests);
    generateHtmlReport(tests, outputHtml);
  },
};

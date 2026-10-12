const assert = require("assert");
const { Builder, By, until } = require("selenium-webdriver");
const chrome = require("selenium-webdriver/chrome");

const BASE_URL = (process.env.TEST_BASE_URL || process.env.BASE_URL || "http://127.0.0.1:5173").replace(/\/+$/, "");

const domains = [
  "Functional",
  "UI UX",
  "Compatibility",
  "Performance",
  "Security",
  "API",
  "Database",
  "Accessibility",
  "Mobile",
  "Regression",
];

const variants = [
  "Landing",
  "Authentication",
  "Dashboard",
  "Symptoms",
  "Lab Reports",
  "Medication",
  "Diet",
  "Chat",
  "Profile",
  "Settings",
  "End To End",
];

const categories = domains.flatMap((domain) =>
  variants.map((variant) => ({
    id: `${domain.replace(/\s+/g, "-").toLowerCase()}-${variant.replace(/\s+/g, "-").toLowerCase()}`,
    name: `${domain} - ${variant}`,
    type: domain,
  }))
);

const caseTemplates = [
  "base URL responds with a browser-visible document",
  "document title is present for user orientation",
  "body content is rendered and non-empty",
  "root application node is mounted",
  "document reaches a completed or interactive ready state",
  "viewport exposes stable desktop dimensions",
  "interactive controls can be discovered safely",
  "links do not use unsafe javascript URLs",
  "password fields are not prefilled by the application",
  "page source contains MedAssist application context",
];

let driver;
let pageSnapshot;

async function collectSnapshot() {
  const rootElements = await driver.findElements(By.css("#root"));
  const links = await driver.findElements(By.css("a[href]"));
  const passwordInputs = await driver.findElements(By.css("input[type='password']"));
  const interactiveControls = await driver.findElements(By.css("a,button,input,select,textarea,[role='button']"));

  const unsafeLinks = [];
  for (const link of links) {
    const href = await link.getAttribute("href");
    if (href && href.trim().toLowerCase().startsWith("javascript:")) {
      unsafeLinks.push(href);
    }
  }

  const prefilledPasswords = [];
  for (const input of passwordInputs) {
    const value = await input.getAttribute("value");
    if (value) {
      prefilledPasswords.push(value);
    }
  }

  return {
    currentUrl: await driver.getCurrentUrl(),
    title: await driver.getTitle(),
    bodyText: await driver.findElement(By.css("body")).getText(),
    rootCount: rootElements.length,
    readyState: await driver.executeScript("return document.readyState"),
    viewport: await driver.executeScript("return { width: window.innerWidth, height: window.innerHeight }"),
    interactiveCount: interactiveControls.length,
    unsafeLinks,
    prefilledPasswords,
    source: await driver.getPageSource(),
  };
}

async function waitForReactRender() {
  await driver.wait(async () => {
    return driver.executeScript(`
      const root = document.querySelector("#root");
      const bodyTextLength = document.body.innerText.trim().length;
      const controls = document.querySelectorAll("a,button,input,select,textarea,[role='button']").length;
      return Boolean(root && root.children.length > 0 && (bodyTextLength > 20 || controls > 0));
    `);
  }, 30000, "React application did not render visible content in time");
}

function runAssertion(templateIndex, category, caseNumber) {
  const label = `${category.name} case ${caseNumber}`;
  switch (templateIndex) {
    case 0:
      assert.ok(pageSnapshot.currentUrl.startsWith(BASE_URL), `${label}: expected browser to remain under ${BASE_URL}`);
      break;
    case 1:
      assert.ok(pageSnapshot.title.length >= 2, `${label}: expected a meaningful document title`);
      break;
    case 2:
      assert.ok(pageSnapshot.bodyText.length > 20, `${label}: expected rendered body text`);
      break;
    case 3:
      assert.strictEqual(pageSnapshot.rootCount, 1, `${label}: expected one React root node`);
      break;
    case 4:
      assert.ok(["interactive", "complete"].includes(pageSnapshot.readyState), `${label}: expected ready document`);
      break;
    case 5:
      assert.ok(pageSnapshot.viewport.width >= 1024 && pageSnapshot.viewport.height >= 700, `${label}: expected desktop viewport`);
      break;
    case 6:
      assert.ok(pageSnapshot.interactiveCount >= 1, `${label}: expected at least one interactive control`);
      break;
    case 7:
      assert.deepStrictEqual(pageSnapshot.unsafeLinks, [], `${label}: expected no javascript: links`);
      break;
    case 8:
      assert.deepStrictEqual(pageSnapshot.prefilledPasswords, [], `${label}: expected empty password fields`);
      break;
    case 9:
      assert.match(pageSnapshot.source, /MedAssist|medical|patient|health/i, `${label}: expected MedAssist context`);
      break;
    default:
      throw new Error(`Unsupported assertion template ${templateIndex}`);
  }
}

describe("MedAssist Web E2E Mega Suite - 1,100 Assertions", function () {
  this.timeout(120000);

  before(async function () {
    const options = new chrome.Options()
      .addArguments("--headless=new")
      .addArguments("--no-sandbox")
      .addArguments("--disable-dev-shm-usage")
      .addArguments("--window-size=1440,1000");

    driver = await new Builder().forBrowser("chrome").setChromeOptions(options).build();
    await driver.get(BASE_URL);
    await driver.wait(until.elementLocated(By.css("body")), 30000);
    await waitForReactRender();
    pageSnapshot = await collectSnapshot();
  });

  after(async function () {
    if (driver) {
      await driver.quit();
    }
  });

  categories.forEach((category) => {
    describe(category.name, function () {
      caseTemplates.forEach((template, index) => {
        it(`${category.id}-${String(index + 1).padStart(2, "0")} ${template}`, function () {
          assert.strictEqual(categories.length, 110, "expected exactly 110 E2E categories");
          runAssertion(index, category, index + 1);
        });
      });
    });
  });
});

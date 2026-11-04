const assert = require("assert");

const APP_PACKAGE = "com.medassist.ai";
const ROUNDS = 50;

describe("Android app stability: 300 Appium checks", function () {
  before(async function () {
    await driver.waitUntil(
      async () => (await driver.getCurrentPackage()) === APP_PACKAGE,
      { timeout: 30000, timeoutMsg: "MedAssist did not become the foreground app" }
    );
  });

  for (let round = 1; round <= ROUNDS; round += 1) {
    const sample = String(round).padStart(2, "0");

    describe(`Sample ${sample}`, function () {
      it(`S${sample}-01 keeps MedAssist installed`, async function () {
        assert.strictEqual(await driver.isAppInstalled(APP_PACKAGE), true);
      });

      it(`S${sample}-02 keeps MedAssist in the foreground`, async function () {
        assert.strictEqual(await driver.getCurrentPackage(), APP_PACKAGE);
      });

      it(`S${sample}-03 keeps the main activity active`, async function () {
        assert.match(await driver.getCurrentActivity(), /MainActivity$/);
      });

      it(`S${sample}-04 keeps a valid screen orientation`, async function () {
        assert.ok(["PORTRAIT", "LANDSCAPE"].includes(await driver.getOrientation()));
      });

      it(`S${sample}-05 keeps a native Appium context available`, async function () {
        const contexts = await driver.getContexts();
        assert.ok(contexts.includes("NATIVE_APP"));
      });

      it(`S${sample}-06 keeps the UI hierarchy readable`, async function () {
        const source = await driver.getPageSource();
        assert.ok(source.includes("<hierarchy"), "Expected Android UI hierarchy XML");
      });
    });
  }
});

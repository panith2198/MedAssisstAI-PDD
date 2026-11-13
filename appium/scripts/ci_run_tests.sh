#!/usr/bin/env bash
set -euo pipefail

if [[ -n "${GITHUB_PATH:-}" && -f "${GITHUB_PATH}" ]]; then
  while IFS= read -r path_entry; do
    if [[ -n "${path_entry}" ]]; then
      export PATH="${path_entry}:${PATH}"
    fi
  done < "${GITHUB_PATH}"
fi

if [[ -z "${APK_PATH:-}" || ! -f "${APK_PATH}" ]]; then
  echo "APK_PATH must point to a built debug APK."
  exit 1
fi

APPIUM_BIN="${PWD}/node_modules/.bin/appium"
if [[ ! -x "${APPIUM_BIN}" ]]; then
  echo "Appium is missing. Install dependencies in the appium directory first."
  exit 1
fi

adb wait-for-device
adb install -r "${APK_PATH}"

"${APPIUM_BIN}" driver list --installed > /tmp/appium-drivers.txt 2>&1
tr -d '\033' < /tmp/appium-drivers.txt > /tmp/appium-drivers-normalized.txt
if ! grep -q uiautomator2 /tmp/appium-drivers-normalized.txt; then
  "${APPIUM_BIN}" driver install uiautomator2
fi
"${APPIUM_BIN}" --log-level warn > /tmp/appium.log 2>&1 &
APPIUM_PID=$!

for attempt in {1..40}; do
  if curl --fail --silent http://127.0.0.1:4723/status >/dev/null; then
    break
  fi
  sleep 2
done

if ! curl --fail --silent http://127.0.0.1:4723/status >/dev/null; then
  echo "Appium did not become ready."
  cat /tmp/appium.log || true
  FALLBACK_ERROR="Appium server did not become ready." node utils/generateFallbackReport.js
  kill "${APPIUM_PID}" || true
  exit 1
fi

set +e
node node_modules/@wdio/cli/bin/wdio.js run wdio.conf.js
WDIO_STATUS=$?
set -e

if [[ ! -f "Test_Results/Excel/appium-report.xlsx" ]]; then
  FALLBACK_ERROR="WDIO exited with status ${WDIO_STATUS} before producing an Excel report." node utils/generateFallbackReport.js
fi

node utils/generateSummary.js .wdio-results.jsonl || true
kill "${APPIUM_PID}" || true
exit "${WDIO_STATUS}"

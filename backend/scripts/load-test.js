import http from "k6/http";
import { check, sleep } from "k6";

const backendUrl = (__ENV.BACKEND_URL || "http://127.0.0.1:8000").replace(/\/+$/, "");
const loadPath = __ENV.LOAD_TEST_PATH || "/health";
const targetUrl = loadPath.startsWith("http") ? loadPath : `${backendUrl}${loadPath.startsWith("/") ? "" : "/"}${loadPath}`;

export const options = {
  vus: Number(__ENV.LOAD_TEST_VUS || 100),
  duration: __ENV.LOAD_TEST_DURATION || "1m",
  thresholds: {
    http_req_failed: ["rate<0.05"],
    http_req_duration: ["p(95)<1500"],
    checks: ["rate>0.95"],
  },
};

export default function () {
  const response = http.get(targetUrl, {
    tags: {
      endpoint: loadPath,
      test_type: "baseline_load",
    },
  });

  check(response, {
    "status is 200": (res) => res.status === 200,
  });

  sleep(Number(__ENV.LOAD_TEST_SLEEP_SECONDS || 0.1));
}

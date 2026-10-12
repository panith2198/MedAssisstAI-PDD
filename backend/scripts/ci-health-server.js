#!/usr/bin/env node

const http = require("http");

const port = Number(process.env.PORT || 8000);
const host = process.env.HOST || "127.0.0.1";

const server = http.createServer((request, response) => {
  if (request.url === "/health") {
    const body = JSON.stringify({
      service: "medassist-ci-load-target",
      status: "healthy",
      timestamp: new Date().toISOString(),
    });

    response.writeHead(200, {
      "Content-Type": "application/json",
      "Cache-Control": "no-store",
    });
    response.end(body);
    return;
  }

  response.writeHead(404, { "Content-Type": "application/json" });
  response.end(JSON.stringify({ detail: "Not Found" }));
});

server.listen(port, host, () => {
  console.log(`CI health server listening on http://${host}:${port}`);
});

function shutdown() {
  server.close(() => process.exit(0));
}

process.on("SIGINT", shutdown);
process.on("SIGTERM", shutdown);

import http from "node:http";
import { randomUUID } from "node:crypto";

const PORT = Number(process.env.PORT ?? 8090);
const DEFAULT_DELAY_MS = 3_000;
const MAX_DELAY_MS = 60_000;

const PaymentMode = Object.freeze({
  NORMAL: "NORMAL",
  FAIL: "FAIL",
  DELAY: "DELAY",
  HANG: "HANG",
  UNAVAILABLE: "UNAVAILABLE",
});

let currentMode = PaymentMode.NORMAL;
let delayMs = DEFAULT_DELAY_MS;

const server = http.createServer(async (request, response) => {
  const url = new URL(request.url, `http://${request.headers.host}`);

  if (request.method === "GET" && url.pathname === "/health") {
    return writeJson(response, currentMode === PaymentMode.UNAVAILABLE ? 503 : 200, {
      status: currentMode === PaymentMode.UNAVAILABLE ? "DOWN" : "UP",
      mode: currentMode,
    });
  }

  if (request.method === "GET" && url.pathname === "/admin/mode") {
    return writeJson(response, 200, { mode: currentMode, delayMs });
  }

  if (request.method === "PUT" && url.pathname === "/admin/mode") {
    const body = await readJsonBody(request, response);
    if (body === null) {
      return;
    }

    if (!Object.hasOwn(PaymentMode, body.mode)) {
      return writeJson(response, 400, {
        code: "INVALID_PAYMENT_MODE",
        message: `mode은 ${Object.values(PaymentMode).join(", ")} 중 하나여야 합니다.`,
      });
    }

    if (body.delayMs !== undefined && (!Number.isInteger(body.delayMs) || body.delayMs < 0 || body.delayMs > MAX_DELAY_MS)) {
      return writeJson(response, 400, {
        code: "INVALID_DELAY_MS",
        message: `delayMs는 0 이상 ${MAX_DELAY_MS} 이하의 정수여야 합니다.`,
      });
    }

    currentMode = body.mode;
    delayMs = body.delayMs ?? delayMs;
    log("payment mode changed", { mode: currentMode, delayMs });
    return writeJson(response, 200, { mode: currentMode, delayMs });
  }

  if (request.method === "POST" && url.pathname === "/payments") {
    const body = await readJsonBody(request, response);
    if (body === null) {
      return;
    }

    if (!body.referenceId || !Number.isInteger(body.amount) || body.amount <= 0) {
      return writeJson(response, 400, {
        code: "INVALID_PAYMENT_REQUEST",
        message: "referenceId와 0보다 큰 amount가 필요합니다.",
      });
    }

    const traceparent = request.headers.traceparent ?? "-";
    log("payment requested", {
      referenceId: body.referenceId,
      mode: currentMode,
      traceparent,
    });

    if (currentMode === PaymentMode.HANG) {
      log("payment response intentionally hanging", { referenceId: body.referenceId });
      return;
    }

    if (currentMode === PaymentMode.DELAY) {
      await sleep(delayMs);
    }

    if (currentMode === PaymentMode.FAIL || currentMode === PaymentMode.UNAVAILABLE) {
      return writeJson(response, 503, {
        code: "PAYMENT_PROVIDER_UNAVAILABLE",
        message: "외부 지급 서버가 현재 요청을 처리할 수 없습니다.",
      });
    }

    const paymentId = `pay_${randomUUID()}`;
    log("payment completed", { paymentId, referenceId: body.referenceId });
    return writeJson(response, 201, {
      paymentId,
      referenceId: body.referenceId,
      status: "COMPLETED",
    });
  }

  return writeJson(response, 404, { code: "NOT_FOUND" });
});

server.listen(PORT, () => {
  log("payment provider started", { port: PORT, mode: currentMode });
});

function writeJson(response, statusCode, body) {
  response.writeHead(statusCode, { "Content-Type": "application/json; charset=utf-8" });
  response.end(JSON.stringify(body));
}

function readJsonBody(request, response) {
  return new Promise((resolve) => {
    let rawBody = "";

    request.on("data", (chunk) => {
      rawBody += chunk;
    });

    request.on("end", () => {
      try {
        resolve(rawBody ? JSON.parse(rawBody) : {});
      } catch {
        writeJson(response, 400, {
          code: "INVALID_JSON",
          message: "JSON 형식이 올바르지 않습니다.",
        });
        resolve(null);
      }
    });
  });
}

function sleep(milliseconds) {
  return new Promise((resolve) => setTimeout(resolve, milliseconds));
}

function log(message, fields) {
  console.log(`${new Date().toISOString()} ${message} ${JSON.stringify(fields)}`);
}

import { randomUUID } from "node:crypto";
import http, { type IncomingMessage, type ServerResponse } from "node:http";

const PORT = Number(process.env.PORT ?? 8090);
const DEFAULT_DELAY_MS = 3_000;
const MAX_DELAY_MS = 60_000;

const PaymentMode = {
  NORMAL: "NORMAL",
  FAIL: "FAIL",
  DELAY: "DELAY",
  HANG: "HANG",
  UNAVAILABLE: "UNAVAILABLE",
} as const;

type PaymentMode = (typeof PaymentMode)[keyof typeof PaymentMode];

type PaymentRequest = {
  referenceId?: string;
  amount?: number;
};

type ModeChangeRequest = {
  mode?: string;
  delayMs?: number;
};

let currentMode: PaymentMode = PaymentMode.NORMAL;
let delayMs = DEFAULT_DELAY_MS;

const server = http.createServer(async (request, response) => {
  const url = new URL(request.url ?? "/", `http://${request.headers.host ?? "localhost"}`);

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
    const body = await readJsonBody<ModeChangeRequest>(request, response);
    if (body === null) {
      return;
    }

    if (!isPaymentMode(body.mode)) {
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
    const body = await readJsonBody<PaymentRequest>(request, response);
    if (body === null) {
      return;
    }

    if (!body.referenceId || typeof body.amount !== "number" || !Number.isInteger(body.amount) || body.amount <= 0) {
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

function writeJson(response: ServerResponse, statusCode: number, body: object): void {
  response.writeHead(statusCode, { "Content-Type": "application/json; charset=utf-8" });
  response.end(JSON.stringify(body));
}

function readJsonBody<T>(request: IncomingMessage, response: ServerResponse): Promise<T | null> {
  return new Promise((resolve) => {
    let rawBody = "";

    request.on("data", (chunk: Buffer) => {
      rawBody += chunk.toString();
    });

    request.on("end", () => {
      try {
        resolve(rawBody ? (JSON.parse(rawBody) as T) : ({} as T));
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

function isPaymentMode(mode: string | undefined): mode is PaymentMode {
  return typeof mode === "string" && Object.values(PaymentMode).includes(mode as PaymentMode);
}

function sleep(milliseconds: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, milliseconds));
}

function log(message: string, fields: object): void {
  console.log(`${new Date().toISOString()} ${message} ${JSON.stringify(fields)}`);
}

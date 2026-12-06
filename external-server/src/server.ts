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

  if (request.method === "GET" && url.pathname === "/") {
    return writeHtml(response, adminPage());
  }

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

function writeHtml(response: ServerResponse, body: string): void {
  response.writeHead(200, { "Content-Type": "text/html; charset=utf-8" });
  response.end(body);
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

function adminPage(): string {
  return `<!doctype html>
<html lang="ko">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>가짜 지급 서버 제어</title>
  <style>
    * { box-sizing: border-box; }
    body { margin: 0; min-height: 100vh; display: grid; place-items: center; background: #f4f7fb; color: #172b4d; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; }
    main { width: min(680px, calc(100% - 32px)); background: white; padding: 32px; border: 1px solid #dfe5ef; border-radius: 16px; box-shadow: 0 12px 35px rgba(23, 43, 77, .08); }
    h1 { margin: 0 0 8px; font-size: 24px; }
    p { margin: 0; color: #62748d; line-height: 1.6; }
    .status { display: flex; justify-content: space-between; gap: 16px; margin: 24px 0; padding: 18px; border-radius: 10px; background: #eef4ff; }
    .status strong { color: #1264d8; }
    .modes { display: grid; grid-template-columns: repeat(5, 1fr); gap: 8px; }
    button { border: 1px solid #cdd8e8; border-radius: 8px; background: white; color: #172b4d; padding: 11px 6px; font-weight: 700; cursor: pointer; }
    button:hover { background: #edf4ff; border-color: #1264d8; }
    button.active { background: #1264d8; border-color: #1264d8; color: white; }
    .delay { display: flex; align-items: center; gap: 10px; margin-top: 18px; }
    input { width: 110px; border: 1px solid #cdd8e8; border-radius: 7px; padding: 9px; font: inherit; }
    pre { min-height: 68px; margin: 24px 0 0; padding: 14px; overflow: auto; border-radius: 8px; background: #18263d; color: #d7e4f7; font-size: 12px; line-height: 1.6; }
    @media (max-width: 560px) { .modes { grid-template-columns: repeat(2, 1fr); } }
  </style>
</head>
<body>
  <main>
    <h1>외부 지급 서버 제어</h1>
    <p>장애 실험을 위해 지급 서버의 동작 모드를 전환합니다.</p>
    <section class="status">
      <span>현재 모드 <strong id="mode">조회 중...</strong></span>
      <span>Health <strong id="health">조회 중...</strong></span>
    </section>
    <section class="modes">
      <button data-mode="NORMAL">NORMAL</button>
      <button data-mode="FAIL">FAIL</button>
      <button data-mode="DELAY">DELAY</button>
      <button data-mode="HANG">HANG</button>
      <button data-mode="UNAVAILABLE">UNAVAILABLE</button>
    </section>
    <label class="delay">지연 시간(ms) <input id="delayMs" type="number" min="0" max="60000" value="3000"></label>
    <pre id="result">관리자 API 상태를 조회합니다...</pre>
  </main>
  <script>
    const result = document.querySelector('#result');
    const modeElement = document.querySelector('#mode');
    const healthElement = document.querySelector('#health');
    const delayInput = document.querySelector('#delayMs');

    async function refresh() {
      const [modeResponse, healthResponse] = await Promise.all([
        fetch('/admin/mode'),
        fetch('/health')
      ]);
      const mode = await modeResponse.json();
      const health = await healthResponse.json();
      modeElement.textContent = mode.mode;
      healthElement.textContent = health.status;
      delayInput.value = mode.delayMs;
      document.querySelectorAll('[data-mode]').forEach((button) => {
        button.classList.toggle('active', button.dataset.mode === mode.mode);
      });
      result.textContent = JSON.stringify({ mode, health }, null, 2);
    }

    document.querySelectorAll('[data-mode]').forEach((button) => {
      button.addEventListener('click', async () => {
        const response = await fetch('/admin/mode', {
          method: 'PUT',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            mode: button.dataset.mode,
            delayMs: Number(delayInput.value)
          })
        });
        const body = await response.json();
        result.textContent = JSON.stringify(body, null, 2);
        await refresh();
      });
    });

    refresh().catch((error) => { result.textContent = error.message; });
  </script>
</body>
</html>`;
}

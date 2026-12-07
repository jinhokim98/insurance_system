#!/usr/bin/env node

/**
 * 상품 손해율 조회 API를 고정 RPS 단계로 호출하는 로컬 부하 실험 스크립트.
 *
 * 예시
 * node script/product-loss-ratio-load.mjs
 * node script/product-loss-ratio-load.mjs --rps 5,10,20,40 --stage-seconds 120
 * node script/product-loss-ratio-load.mjs --rps 20 --stage-seconds 60 --from 2026-09-01 --to 2026-12-07
 */

const MIN_RPS = 1;
const MAX_RPS = 80;
const MIN_STAGE_SECONDS = 30;
const MAX_STAGE_SECONDS = 300;
const MAX_STAGE_COUNT = 6;
const MAX_IN_FLIGHT = 100;
const REQUEST_TIMEOUT_MS = 10_000;

const options = parseOptions(process.argv.slice(2));
validateOptions(options);

const endpoint = new URL("/api/reports/product-loss-ratios", options.baseUrl);
endpoint.searchParams.set("from", options.from);
endpoint.searchParams.set("to", options.to);

console.log("상품 손해율 조회 단계형 부하 실험을 시작합니다.");
console.log(`URL: ${endpoint}`);
console.log(`단계별 RPS: ${options.rps.join(", ")}`);
console.log(`단계당 시간: ${options.stageSeconds}초`);
console.log(`최대 동시 요청: ${MAX_IN_FLIGHT}`);
console.log(`요청 타임아웃: ${REQUEST_TIMEOUT_MS / 1000}초`);

for (const rps of options.rps) {
  await runStage({ rps, stageSeconds: options.stageSeconds, endpoint });
}

console.log("\n실험이 끝났습니다.");
console.log("Grafana에서 같은 시간대의 API URI를 선택해 RPS, p95/p99, HikariCP 상태를 확인하세요.");

async function runStage({ rps, stageSeconds, endpoint }) {
  console.log(`\n===== ${rps} RPS / ${stageSeconds}초 단계 시작 =====`);

  const intervalMs = 1000 / rps;
  const plannedRequests = rps * stageSeconds;
  const results = [];
  let inFlight = 0;
  let skippedRequests = 0;
  let scheduledRequests = 0;
  let nextRequestAt = performance.now();
  const stageEndsAt = nextRequestAt + stageSeconds * 1000;

  while (nextRequestAt < stageEndsAt) {
    const waitMs = nextRequestAt - performance.now();
    if (waitMs > 0) {
      await sleep(waitMs);
    }

    scheduledRequests += 1;

    if (inFlight >= MAX_IN_FLIGHT) {
      skippedRequests += 1;
    } else {
      inFlight += 1;
      requestOnce(endpoint)
        .then((result) => results.push(result))
        .finally(() => {
          inFlight -= 1;
        });
    }

    nextRequestAt += intervalMs;
  }

  while (inFlight > 0) {
    await sleep(100);
  }

  printStageResult({ rps, stageSeconds, plannedRequests, scheduledRequests, skippedRequests, results });
}

async function requestOnce(endpoint) {
  const startedAt = performance.now();
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);

  try {
    const response = await fetch(endpoint, {
      method: "GET",
      signal: controller.signal,
      headers: { Accept: "application/json" },
    });

    return {
      status: response.status,
      elapsedMs: performance.now() - startedAt,
    };
  } catch (error) {
    return {
      status: error.name === "AbortError" ? "TIMEOUT" : "NETWORK_ERROR",
      elapsedMs: performance.now() - startedAt,
    };
  } finally {
    clearTimeout(timeout);
  }
}

function printStageResult({ rps, stageSeconds, plannedRequests, scheduledRequests, skippedRequests, results }) {
  const statusCounts = countBy(results, (result) => result.status);
  const elapsedMs = results.map((result) => result.elapsedMs).sort((left, right) => left - right);
  const completedRequests = results.length;

  console.log(`예정 요청 수: ${plannedRequests}`);
  console.log(`스케줄된 요청 수: ${scheduledRequests}`);
  console.log(`완료 요청 수: ${completedRequests}`);
  console.log(`동시 요청 제한으로 건너뜀: ${skippedRequests}`);
  console.log(`클라이언트 기준 완료 RPS: ${(completedRequests / stageSeconds).toFixed(2)}`);
  console.log(`응답 시간 ms: p50=${percentile(elapsedMs, 0.5)} p95=${percentile(elapsedMs, 0.95)} p99=${percentile(elapsedMs, 0.99)} max=${percentile(elapsedMs, 1)}`);
  console.log(`상태 코드: ${formatCounts(statusCounts)}`);
}

function parseOptions(args) {
  const parsed = {
    baseUrl: process.env.BACKEND_URL ?? "http://localhost:8080",
    rps: [5, 10, 20, 40],
    stageSeconds: 120,
    from: "2026-09-01",
    to: "2026-12-07",
  };

  for (let index = 0; index < args.length; index += 2) {
    const option = args[index];
    const value = args[index + 1];

    if (!value || !option.startsWith("--")) {
      printUsageAndExit();
    }

    if (option === "--rps") {
      parsed.rps = value.split(",").map(Number);
    } else if (option === "--stage-seconds") {
      parsed.stageSeconds = Number(value);
    } else if (option === "--from") {
      parsed.from = value;
    } else if (option === "--to") {
      parsed.to = value;
    } else if (option === "--base-url") {
      parsed.baseUrl = value;
    } else {
      printUsageAndExit();
    }
  }

  return parsed;
}

function validateOptions(options) {
  if (options.rps.length === 0 || options.rps.length > MAX_STAGE_COUNT) {
    throw new Error(`RPS 단계는 1개 이상 ${MAX_STAGE_COUNT}개 이하로 입력해야 합니다.`);
  }

  for (const rps of options.rps) {
    if (!Number.isInteger(rps) || rps < MIN_RPS || rps > MAX_RPS) {
      throw new Error(`RPS는 ${MIN_RPS} 이상 ${MAX_RPS} 이하의 정수여야 합니다.`);
    }
  }

  if (!Number.isInteger(options.stageSeconds)
    || options.stageSeconds < MIN_STAGE_SECONDS
    || options.stageSeconds > MAX_STAGE_SECONDS) {
    throw new Error(`stage-seconds는 ${MIN_STAGE_SECONDS} 이상 ${MAX_STAGE_SECONDS} 이하의 정수여야 합니다.`);
  }

  if (!/^\d{4}-\d{2}-\d{2}$/.test(options.from) || !/^\d{4}-\d{2}-\d{2}$/.test(options.to)) {
    throw new Error("from, to는 YYYY-MM-DD 형식이어야 합니다.");
  }

  if (options.from > options.to) {
    throw new Error("from은 to보다 늦을 수 없습니다.");
  }
}

function percentile(sortedValues, ratio) {
  if (sortedValues.length === 0) {
    return "-";
  }

  const index = Math.ceil(sortedValues.length * ratio) - 1;
  return `${sortedValues[Math.max(0, index)].toFixed(1)}ms`;
}

function countBy(values, keySelector) {
  return values.reduce((counts, value) => {
    const key = keySelector(value);
    counts.set(key, (counts.get(key) ?? 0) + 1);
    return counts;
  }, new Map());
}

function formatCounts(counts) {
  return [...counts.entries()]
    .sort(([left], [right]) => String(left).localeCompare(String(right)))
    .map(([status, count]) => `${status}=${count}`)
    .join(", ") || "없음";
}

function sleep(milliseconds) {
  return new Promise((resolve) => setTimeout(resolve, milliseconds));
}

function printUsageAndExit() {
  console.log("사용법: node script/product-loss-ratio-load.mjs [--rps 5,10,20,40] [--stage-seconds 120] [--from 2026-09-01] [--to 2026-12-07] [--base-url http://localhost:8080]");
  process.exit(1);
}

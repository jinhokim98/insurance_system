#!/usr/bin/env bash

set -euo pipefail

if [[ $# -lt 2 || $# -gt 3 ]]; then
  echo "사용법: $0 <manager-id> <receipt-id> [request-count]" >&2
  echo "예시: $0 101 5001 5" >&2
  exit 1
fi

manager_id="$1"
receipt_id="$2"
request_count="${3:-5}"
backend_url="${BACKEND_URL:-http://localhost:8080}"
script_dir="$(cd "$(dirname "$0")" && pwd)"
project_root="$(cd "$script_dir/../.." && pwd)"
infra_dir="$project_root/infra"
env_file="$infra_dir/.env"

if ! [[ "$manager_id" =~ ^[1-9][0-9]*$ ]]; then
  echo "manager-id는 1 이상의 정수여야 합니다." >&2
  exit 1
fi

if ! [[ "$receipt_id" =~ ^[1-9][0-9]*$ ]]; then
  echo "receipt-id는 1 이상의 정수여야 합니다." >&2
  exit 1
fi

if ! [[ "$request_count" =~ ^[1-9][0-9]*$ ]] || (( request_count < 2 || request_count > 100 )); then
  echo "request-count는 2 이상 100 이하의 정수여야 합니다." >&2
  exit 1
fi

request_url="$backend_url/api/managers/$manager_id/receipts/$receipt_id/payout"
result_dir="$(mktemp -d "/tmp/insurance-payout-concurrency.XXXXXX")"
gate="$result_dir/start-gate"

cleanup() {
  rm -f "$gate"
}
trap cleanup EXIT

mkfifo "$gate"

# FIFO를 읽기/쓰기 모드로 열어, 각 요청이 출발 신호를 기다리도록 유지한다.
exec 3<>"$gate"

echo "동시 지급 요청 실험을 시작합니다."
echo "URL: $request_url"
echo "요청 수: $request_count"
echo "결과 저장 위치: $result_dir"

for request_number in $(seq 1 "$request_count"); do
  (
    read -r _ < "$gate"
    curl --silent --show-error --output "$result_dir/response-$request_number.json" --dump-header "$result_dir/headers-$request_number.txt" --write-out "%{http_code} %{time_total}\n" --request POST "$request_url" > "$result_dir/result-$request_number.txt"
  ) &
done

# 모든 백그라운드 요청이 준비된 뒤에 거의 같은 시점에 출발시킨다.
sleep 0.2
for _ in $(seq 1 "$request_count"); do
  printf 'start\n' >&3
done
exec 3>&-

wait

echo
echo "===== 요청 결과 ====="
for request_number in $(seq 1 "$request_count"); do
  result="$(cat "$result_dir/result-$request_number.txt")"
  echo "request=$request_number status_and_elapsed=$result"
done

echo
echo "응답 본문: $result_dir/response-*.json"
echo "응답 헤더: $result_dir/headers-*.txt"

if [[ ! -f "$env_file" ]]; then
  echo
  echo "정합성 검증을 건너뜁니다. Docker 환경 변수 파일을 찾을 수 없습니다: $env_file" >&2
  exit 0
fi

set -a
source "$env_file"
set +a

integrity_query="
SELECT
    r.id AS receipt_id,
    r.receipt_status,
    COUNT(DISTINCT p.id) AS payout_count,
    COUNT(le.id) AS payout_ledger_count,
    COALESCE(SUM(CASE WHEN le.entry_type = 'DEBIT' THEN le.amount END), 0) AS debit_total,
    COALESCE(SUM(CASE WHEN le.entry_type = 'CREDIT' THEN le.amount END), 0) AS credit_total
FROM receipt r
LEFT JOIN payout p
    ON p.receipt_id = r.id
LEFT JOIN ledger_entry le
    ON le.reference_type = 'PAYOUT'
   AND le.reference_id = p.id
WHERE r.id = $receipt_id
GROUP BY r.id, r.receipt_status;
"

echo
echo "===== 지급·원장 정합성 검증 ====="
(
  cd "$infra_dir"
  docker compose exec -T -e MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql \
    mysql --table --default-character-set=utf8mb4 -uroot insurance_system -e "$integrity_query"
)

echo
echo "기대 결과: payout_count=1, payout_ledger_count=2, debit_total=credit_total"

#!/usr/bin/env bash

set -euo pipefail

script_dir="$(cd "$(dirname "$0")" && pwd)"
project_root="$(cd "$script_dir/../.." && pwd)"
infra_dir="$project_root/infra"
env_file="$infra_dir/.env"
fixture_file="$infra_dir/mysql/seed/concurrent-payout-fixture.sql"

if [[ ! -f "$env_file" ]]; then
  echo "Docker 환경 변수 파일을 찾을 수 없습니다: $env_file" >&2
  exit 1
fi

if [[ ! -f "$fixture_file" ]]; then
  echo "fixture SQL 파일을 찾을 수 없습니다: $fixture_file" >&2
  exit 1
fi

set -a
source "$env_file"
set +a

fixture_result="$(cd "$infra_dir"; docker compose exec -T mysql mysql --batch --skip-column-names --default-character-set=utf8mb4 -uroot -p"$MYSQL_ROOT_PASSWORD" insurance_system < "$fixture_file")"

IFS=$'\t' read -r manager_id receipt_id approved_amount <<< "$fixture_result"

if [[ -z "$manager_id" || -z "$receipt_id" ]]; then
  echo "fixture 생성 결과에서 manager_id 또는 receipt_id를 읽지 못했습니다." >&2
  exit 1
fi

echo "지급 동시성 실험 fixture를 생성했습니다."
echo "managerId: $manager_id"
echo "receiptId: $receipt_id"
echo "approvedAmount: $approved_amount"
echo
echo "다음 명령으로 동일 지급 요청을 5건 동시에 실행하세요."
echo "$project_root/server/script/concurrent-payout-request.sh $manager_id $receipt_id 5"

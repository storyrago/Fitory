#!/bin/bash
# 결제를 성공으로 고정해 후기 화면 흐름을 확인한다. 전체 시스템이 떠 있는 상태에서 저장소 최상위 폴더에서 실행한다.
# R2 설정(.env)이 없으면 사진 테스트는 건너뛴다.
set -eu

restart_payment() {
  PAYMENT_FAILURE_RATE=$1 docker compose up -d payment > /dev/null 2>&1
  for _ in $(seq 1 60); do
    docker compose logs payment 2>&1 | grep -q "Started PaymentApplication" && return 0
    sleep 2
  done
  echo "payment가 뜨지 않았습니다"
  exit 1
}

restart_payment 0
(cd e2e && npx playwright test tests/review.spec.ts --grep @review)
docker compose up -d payment > /dev/null 2>&1
echo "모두 통과"

#!/bin/bash
# 결제를 항상 승인하게 두고 취소 화면 흐름과 환불·재고 합계를 확인한다(설계서 12장).
# 전체 시스템이 떠 있는 상태에서 저장소 최상위 폴더에서 실행한다. python3가 필요하다.
set -eu

if [ -f .env ]; then set -a; . ./.env; set +a; fi
: "${ADMIN_EMAIL:?.env에 ADMIN_EMAIL이 필요합니다 (cp .env.example .env)}"
: "${ADMIN_PASSWORD:?.env에 ADMIN_PASSWORD가 필요합니다}"

BASE=http://localhost:8080
USER_JAR=$(mktemp)
ADMIN_JAR=$(mktemp)
fail=0

check() {
  local name=$1 expected=$2 actual=$3
  if [ "$expected" = "$actual" ]; then
    echo "OK   $name"
  else
    echo "FAIL $name (기대 $expected, 실제 $actual)"
    fail=1
  fi
}

restart_payment() {
  PAYMENT_FAILURE_RATE=$1 docker compose up -d payment > /dev/null 2>&1
  for _ in $(seq 1 60); do
    docker compose logs payment 2>&1 | grep -q "Started PaymentApplication" && return 0
    sleep 2
  done
  echo "payment가 뜨지 않았습니다"
  exit 1
}

sql() { docker compose exec -T postgres psql -U postgres -d "$1" -Atc "$2"; }
json() { python3 -c "import json,sys; d=json.load(sys.stdin); print($1)"; }
login() {
  curl -s -o /dev/null -c "$1" -X POST $BASE/api/auth/login -H 'Content-Type: application/json' \
    -d "{\"email\":\"$2\",\"password\":\"$3\"}"
}

restart_payment 0
(cd e2e && ADMIN_EMAIL="$ADMIN_EMAIL" ADMIN_PASSWORD="$ADMIN_PASSWORD" npx playwright test tests/cancel.spec.ts)

echo "== 나눠 취소해도 환불 합계와 재고가 맞는다 =="
login "$USER_JAR" test@fitory.com 'Test1234!'
login "$ADMIN_JAR" "$ADMIN_EMAIL" "$ADMIN_PASSWORD"
VARIANT=$(sql product_db "SELECT s.variant_id FROM stocks s
  JOIN product_variants v ON v.id = s.variant_id JOIN products p ON p.id = v.product_id
  WHERE p.status = 'ON_SALE' AND s.quantity >= 5 ORDER BY s.variant_id LIMIT 1")
stock() { sql product_db "SELECT quantity FROM stocks WHERE variant_id = $VARIANT"; }
ADDR=$(curl -s -b "$USER_JAR" $BASE/api/members/me/addresses | json 'd[0]["id"] if d else ""')
if [ -z "$ADDR" ]; then
  ADDR=$(curl -s -b "$USER_JAR" -X POST $BASE/api/members/me/addresses -H 'Content-Type: application/json' \
    -d '{"label":"집","recipient":"테스트","phone":"01012345678","zipcode":"04524","address1":"서울시 중구 세종대로 110","address2":""}' \
    | json 'd["id"]')
fi
BEFORE=$(stock)
TOTAL=$(curl -s -b "$USER_JAR" -X POST $BASE/api/orders/preview -H 'Content-Type: application/json' \
  -d "{\"items\":[{\"variantId\":$VARIANT,\"quantity\":2}]}" | json 'd["totalAmount"]')
ORDER=$(curl -s -b "$USER_JAR" -X POST $BASE/api/orders -H 'Content-Type: application/json' \
  -d "{\"requestId\":\"$(uuidgen)\",\"items\":[{\"variantId\":$VARIANT,\"quantity\":2}],\"addressId\":$ADDR,\"expectedTotalAmount\":$TOTAL,\"fromCart\":false}" \
  | json 'd["orderId"]')
order_json() { curl -s -b "$USER_JAR" $BASE/api/orders/$ORDER; }
order_status() { order_json | json 'd["status"]'; }
for _ in $(seq 1 60); do [ "$(order_status)" != "PROCESSING" ] && break; sleep 1; done
check "주문이 확정된다" CONFIRMED "$(order_status)"
LINE=$(order_json | json 'd["lines"][0]["orderLineId"]')
cancellation() { order_json | json "next(c[\"$2\"] for c in d[\"cancellations\"] if c[\"id\"] == $1)"; }
refunded() { sql payment_db "SELECT coalesce(sum(amount), 0) FROM refunds WHERE order_id = $ORDER"; }

cancel_one_and_approve() {
  CID=$(curl -s -b "$USER_JAR" -X POST $BASE/api/orders/$ORDER/cancellations -H 'Content-Type: application/json' \
    -d "{\"lines\":[{\"orderLineId\":$LINE,\"quantity\":1}],\"reasonCode\":\"CHANGED_MIND\"}" | json 'd["id"]')
  curl -s -o /dev/null -b "$ADMIN_JAR" -X POST $BASE/api/admin/cancellations/$CID/approve
  for _ in $(seq 1 60); do [ "$(cancellation "$CID" status)" = "COMPLETED" ] && break; sleep 1; done
}

cancel_one_and_approve
FIRST=$(cancellation "$CID" refundAmount)
check "첫 취소가 완료된다" COMPLETED "$(cancellation "$CID" status)"
check "환불 합계가 첫 취소 환불액과 같다" "$FIRST" "$(refunded)"
check "재고가 1개 돌아온다" $((BEFORE - 1)) "$(stock)"
check "일부만 취소된 주문은 확정 상태다" CONFIRMED "$(order_status)"

cancel_one_and_approve
check "두 번째 취소가 완료된다" COMPLETED "$(cancellation "$CID" status)"
check "주문이 취소 완료된다" CANCELLED "$(order_status)"
check "환불 합계가 결제액과 같다" "$TOTAL" "$(refunded)"
check "재고가 주문 전으로 돌아온다" "$BEFORE" "$(stock)"

docker compose up -d payment > /dev/null 2>&1
rm -f "$USER_JAR" "$ADMIN_JAR"
[ $fail -eq 0 ] && echo "모두 통과" || echo "실패한 항목이 있습니다"
exit $fail

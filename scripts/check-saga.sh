#!/bin/bash
# 사가가 장애 상황에서도 돈과 재고를 맞추는지 확인한다(설계서 11.2 E1~E3).
# 전체 시스템이 떠 있는 상태에서 저장소 최상위 폴더에서 실행한다. python3가 필요하다.
set -u

BASE=http://localhost:8080
JAR=$(mktemp)
fail=0

check() {
  local name=$1 expected=$2 actual=$3
  if [ "$expected" = "$actual" ]; then echo "OK   $name"; else echo "FAIL $name (기대 $expected, 실제 $actual)"; fail=1; fi
}
json() { python3 -c "import json,sys; print(json.load(sys.stdin)$1)"; }
sql() { docker compose exec -T postgres psql -U postgres -d "$1" -Atc "$2"; }

wait_until() {
  local seconds=$1; shift
  for _ in $(seq 1 "$seconds"); do
    [ "$("$@")" = "yes" ] && return 0
    sleep 1
  done
  return 1
}

restart_payment() {
  env "$@" docker compose up -d payment > /dev/null 2>&1
  for _ in $(seq 1 60); do
    docker compose logs payment 2>&1 | grep -q "Started PaymentApplication" && return 0
    sleep 2
  done
}

curl -s -c "$JAR" -X POST $BASE/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"test@fitory.com","password":"Test1234!"}' -o /dev/null
ADDR=$(curl -s -b "$JAR" $BASE/api/members/me/addresses | json '[0]["id"]' 2>/dev/null)
if [ -z "$ADDR" ]; then
  ADDR=$(curl -s -b "$JAR" -X POST $BASE/api/members/me/addresses -H 'Content-Type: application/json' \
    -d '{"label":"집","recipient":"테스트","phone":"01012345678","zipcode":"04524","address1":"서울시 중구 세종대로 110","address2":""}' \
    | json '["id"]')
fi
VARIANT=$(sql product_db "SELECT s.variant_id FROM stocks s JOIN product_variants v ON v.id = s.variant_id
  JOIN products p ON p.id = v.product_id WHERE p.status = 'ON_SALE' AND s.quantity >= 20 ORDER BY s.variant_id LIMIT 1")
stock() { sql product_db "SELECT quantity FROM stocks WHERE variant_id = $VARIANT"; }

place_order() {
  local total
  total=$(curl -s -b "$JAR" -X POST $BASE/api/orders/preview -H 'Content-Type: application/json' \
    -d "{\"items\":[{\"variantId\":$VARIANT,\"quantity\":1}]}" | json '["totalAmount"]')
  curl -s -b "$JAR" -X POST $BASE/api/orders -H 'Content-Type: application/json' \
    -d "{\"requestId\":\"$(uuidgen)\",\"items\":[{\"variantId\":$VARIANT,\"quantity\":1}],\"addressId\":$ADDR,\"expectedTotalAmount\":$total,\"fromCart\":false}" \
    | json '["orderId"]'
}
# order를 다시 시작하는 동안에는 JSON이 아닌 응답이 오므로 오류 출력은 버린다
status_of() { curl -s -b "$JAR" $BASE/api/orders/$1 | json '["status"]' 2>/dev/null; }
is_status() { [ "$(status_of "$1")" = "$2" ] && echo yes || echo no; }
payment_of() { sql payment_db "SELECT status FROM payments WHERE order_id = $1"; }
is_cancelled_payment() { case "$(payment_of "$1")" in REFUNDED|CANCELLED_BEFORE_PAY) echo yes ;; *) echo no ;; esac; }
is_stock() { [ "$(stock)" = "$1" ] && echo yes || echo no; }

echo "== E1 결제 지연이 결제 시간 초과(15초)보다 길다 =="
restart_payment PAYMENT_DELAY_MIN=20s PAYMENT_DELAY_MAX=20s PAYMENT_FAILURE_RATE=0
BEFORE=$(stock)
ORDER=$(place_order)
wait_until 40 is_status "$ORDER" FAILED; check "주문이 실패로 끝난다" FAILED "$(status_of "$ORDER")"
wait_until 60 is_cancelled_payment "$ORDER"; check "결제가 취소되었거나 결제 전에 막혔다" yes "$(is_cancelled_payment "$ORDER")"
wait_until 30 is_stock "$BEFORE"; check "재고가 원래대로다" "$BEFORE" "$(stock)"

echo "== E2 처리 중 order를 재시작한다 =="
restart_payment PAYMENT_DELAY_MIN=2s PAYMENT_DELAY_MAX=2s PAYMENT_FAILURE_RATE=0
ORDERS=""
for _ in 1 2 3 4 5; do ORDERS="$ORDERS $(place_order)"; done
docker compose restart order > /dev/null 2>&1
for o in $ORDERS; do
  wait_until 90 is_status "$o" CONFIRMED
  check "재시작 뒤 주문 $o 확정" CONFIRMED "$(status_of "$o")"
done

echo "== E3 payment를 내린 채 주문하고, 시간 초과 뒤 다시 올린다 =="
docker compose stop payment > /dev/null 2>&1
BEFORE=$(stock)
ORDER=$(place_order)
wait_until 40 is_status "$ORDER" FAILED; check "주문이 실패로 끝난다" FAILED "$(status_of "$ORDER")"
check "payment가 꺼져 있는 동안 결제 기록이 없다" "" "$(payment_of "$ORDER")"
restart_payment PAYMENT_FAILURE_RATE=0
wait_until 90 is_cancelled_payment "$ORDER"; check "payment가 올라온 뒤 결제 취소가 처리된다" yes "$(is_cancelled_payment "$ORDER")"
wait_until 60 is_stock "$BEFORE"; check "결제 취소 뒤 재고가 원래대로다" "$BEFORE" "$(stock)"

docker compose up -d payment > /dev/null 2>&1
rm -f "$JAR"
[ $fail -eq 0 ] && echo "모두 통과" || echo "실패한 항목이 있습니다"
exit $fail

#!/bin/bash
# 서비스 하나를 내려도 다른 서비스의 화면이 동작하는지 확인한다.
# 전체 시스템이 떠 있는 상태에서 저장소 최상위 폴더에서 실행한다.
set -u

BASE=http://localhost:8080
JAR=$(mktemp)
fail=0

code() {
  curl -s -o /dev/null -w "%{http_code}" "$@"
}

check() {
  local name=$1 expected=$2 actual=$3
  if [ "$expected" = "$actual" ]; then
    echo "OK   $name"
  else
    echo "FAIL $name (기대 $expected, 실제 $actual)"
    fail=1
  fi
}

# 내려간 서비스로 가는 요청은 nginx가 502(이름을 찾지 못함) 또는 504(연결 시간 초과)로 응답한다.
# nginx가 서비스의 주소를 10초 동안 기억하므로 내린 직후에는 504가 나올 수 있다.
check_down() {
  local name=$1 actual=$2
  if [ "$actual" = "502" ] || [ "$actual" = "504" ]; then
    echo "OK   $name"
  else
    echo "FAIL $name (기대 502 또는 504, 실제 $actual)"
    fail=1
  fi
}

wait_for() {
  local url=$1
  for _ in $(seq 1 60); do
    [ "$(code "$url")" = "200" ] && return 0
    sleep 2
  done
  echo "FAIL $url 이 다시 뜨지 않았습니다"
  fail=1
}

echo "== product를 내린다 =="
docker compose stop product > /dev/null 2>&1
check "로그인 화면이 뜬다" 200 "$(code $BASE/login)"
check "로그인이 된다" 204 "$(code -c "$JAR" -X POST $BASE/api/auth/login \
  -H 'Content-Type: application/json' -d '{"email":"test@fitory.com","password":"Test1234!"}')"
check "마이페이지가 뜬다" 200 "$(code -b "$JAR" $BASE/mypage)"
check "배송지 관리가 뜬다" 200 "$(code -b "$JAR" $BASE/mypage/addresses)"
check_down "상품 API는 응답하지 않는다" "$(code $BASE/api/categories)"
docker compose start product > /dev/null 2>&1
wait_for $BASE/api/categories

echo "== member를 내린다 =="
docker compose stop member > /dev/null 2>&1
check "메인 화면이 뜬다" 200 "$(code $BASE/)"
check "상품 목록이 뜬다" 200 "$(code "$BASE/products?category=TOP&sort=latest&page=1")"
check "상품 상세가 뜬다" 200 "$(code $BASE/products/1)"
check "로그인 쿠키가 있어도 상품 목록이 뜬다" 200 "$(code -b "$JAR" "$BASE/products?category=TOP&sort=latest&page=1")"
check_down "회원 API는 응답하지 않는다" "$(code $BASE/api/members/email-availability?email=a@fitory.com)"
docker compose start member > /dev/null 2>&1
wait_for "$BASE/api/members/email-availability?email=a@fitory.com"

echo "== order를 내린다 =="
docker compose stop order > /dev/null 2>&1
check "상품 목록이 뜬다" 200 "$(code "$BASE/products?category=TOP&sort=latest&page=1")"
check "로그인이 된다" 204 "$(code -c "$JAR" -X POST $BASE/api/auth/login \
  -H 'Content-Type: application/json' -d '{"email":"test@fitory.com","password":"Test1234!"}')"
check "마이페이지가 뜬다" 200 "$(code -b "$JAR" $BASE/mypage)"
check "장바구니 화면이 뜬다(안내 문구)" 200 "$(code -b "$JAR" $BASE/cart)"
check_down "주문 API는 응답하지 않는다" "$(code -b "$JAR" $BASE/api/carts/me)"
docker compose start order > /dev/null 2>&1
for _ in $(seq 1 60); do [ "$(code -b "$JAR" $BASE/api/carts/me)" = "200" ] && break; sleep 2; done

echo "== size를 내린다 =="
docker compose stop size > /dev/null 2>&1
check "상품 목록이 뜬다" 200 "$(code "$BASE/products?category=TOP&sort=latest&page=1")"
check "상품 상세가 뜬다" 200 "$(code $BASE/products/1)"
check "로그인이 된다" 204 "$(code -c "$JAR" -X POST $BASE/api/auth/login \
  -H 'Content-Type: application/json' -d '{"email":"test@fitory.com","password":"Test1234!"}')"
check "장바구니 API가 된다" 200 "$(code -b "$JAR" $BASE/api/carts/me)"
docker compose start size > /dev/null 2>&1
for _ in $(seq 1 60); do [ "$(code http://localhost:8085/api/sizes/profile/options)" = "200" ] && break; sleep 2; done

echo "== Temporal을 내린다 =="
docker compose stop temporal > /dev/null 2>&1
check "상품 목록이 뜬다" 200 "$(code "$BASE/products?category=TOP&sort=latest&page=1")"
check "장바구니 API가 된다" 200 "$(code -b "$JAR" $BASE/api/carts/me)"
VARIANT=$(docker compose exec -T postgres psql -U postgres -d product_db -Atc "SELECT s.variant_id FROM stocks s
  JOIN product_variants v ON v.id = s.variant_id JOIN products p ON p.id = v.product_id
  WHERE p.status = 'ON_SALE' AND s.quantity >= 5 ORDER BY s.variant_id LIMIT 1")
ADDR=$(curl -s -b "$JAR" $BASE/api/members/me/addresses | python3 -c 'import json,sys; a=json.load(sys.stdin); print(a[0]["id"] if a else "")')
if [ -z "$ADDR" ]; then
  ADDR=$(curl -s -b "$JAR" -X POST $BASE/api/members/me/addresses -H 'Content-Type: application/json' \
    -d '{"label":"집","recipient":"테스트","phone":"01012345678","zipcode":"04524","address1":"서울시 중구 세종대로 110","address2":""}' \
    | python3 -c 'import json,sys; print(json.load(sys.stdin)["id"])')
fi
TOTAL=$(curl -s -b "$JAR" -X POST $BASE/api/orders/preview -H 'Content-Type: application/json' \
  -d "{\"items\":[{\"variantId\":$VARIANT,\"quantity\":1}]}" | python3 -c 'import json,sys; print(json.load(sys.stdin)["totalAmount"])')
ORDER=$(curl -s -b "$JAR" -X POST $BASE/api/orders -H 'Content-Type: application/json' \
  -d "{\"requestId\":\"$(uuidgen)\",\"items\":[{\"variantId\":$VARIANT,\"quantity\":1}],\"addressId\":$ADDR,\"expectedTotalAmount\":$TOTAL,\"fromCart\":false}" \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["orderId"])')
order_status() { curl -s -b "$JAR" $BASE/api/orders/$ORDER | python3 -c 'import json,sys; print(json.load(sys.stdin)["status"])'; }
check "Temporal이 꺼져 있어도 주문은 접수된다" PROCESSING "$(order_status)"
docker compose start temporal > /dev/null 2>&1
for _ in $(seq 1 90); do [ "$(order_status)" != "PROCESSING" ] && break; sleep 2; done
case "$(order_status)" in
  CONFIRMED|FAILED) echo "OK   Temporal이 살아나면 접수된 주문이 처리된다" ;;
  *) echo "FAIL Temporal이 살아난 뒤에도 주문이 처리 중이다"; fail=1 ;;
esac

echo "== payment를 내린 채 취소를 승인한다 =="
if [ -f .env ]; then set -a; . ./.env; set +a; fi
ADMIN_JAR=$(mktemp)
curl -s -o /dev/null -c "$ADMIN_JAR" -X POST $BASE/api/auth/login -H 'Content-Type: application/json' \
  -d "{\"email\":\"${ADMIN_EMAIL:-}\",\"password\":\"${ADMIN_PASSWORD:-}\"}"
# 결제 흉내가 무작위로 거절할 수 있으므로 확정될 때까지 주문을 다시 만든다
for _ in 1 2 3 4 5; do
  ORDER=$(curl -s -b "$JAR" -X POST $BASE/api/orders -H 'Content-Type: application/json' \
    -d "{\"requestId\":\"$(uuidgen)\",\"items\":[{\"variantId\":$VARIANT,\"quantity\":1}],\"addressId\":$ADDR,\"expectedTotalAmount\":$TOTAL,\"fromCart\":false}" \
    | python3 -c 'import json,sys; print(json.load(sys.stdin)["orderId"])')
  for _ in $(seq 1 30); do [ "$(order_status)" != "PROCESSING" ] && break; sleep 1; done
  [ "$(order_status)" = "CONFIRMED" ] && break
done
LINE=$(curl -s -b "$JAR" $BASE/api/orders/$ORDER | python3 -c 'import json,sys; print(json.load(sys.stdin)["lines"][0]["orderLineId"])')
CID=$(curl -s -b "$JAR" -X POST $BASE/api/orders/$ORDER/cancellations -H 'Content-Type: application/json' \
  -d "{\"lines\":[{\"orderLineId\":$LINE,\"quantity\":1}],\"reasonCode\":\"CHANGED_MIND\"}" \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["id"])')
cancel_status() {
  curl -s -b "$JAR" $BASE/api/orders/$ORDER \
    | python3 -c "import json,sys; print(next(c['status'] for c in json.load(sys.stdin)['cancellations'] if c['id'] == $CID))"
}
docker compose stop payment > /dev/null 2>&1
check "payment가 꺼져 있어도 승인된다" 200 "$(code -b "$ADMIN_JAR" -X POST $BASE/api/admin/cancellations/$CID/approve)"
sleep 5
check "환불하지 못하는 동안 취소는 처리 중으로 남는다" APPROVED "$(cancel_status)"
docker compose start payment > /dev/null 2>&1
for _ in $(seq 1 90); do [ "$(cancel_status)" = "COMPLETED" ] && break; sleep 2; done
check "payment가 살아나면 취소가 끝난다" COMPLETED "$(cancel_status)"
check "주문이 취소 완료된다" CANCELLED "$(order_status)"
rm -f "$ADMIN_JAR"

echo "== size를 내린다 =="
PRODUCT_ID=$(curl -s "$BASE/api/products?category=TOP&sort=latest&page=1" \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["items"][0]["id"])')
docker compose stop size > /dev/null 2>&1
check "상품 상세가 뜬다" 200 "$(code -b "$JAR" $BASE/products/$PRODUCT_ID)"
check "사이즈 관리 화면이 뜬다" 200 "$(code -b "$JAR" $BASE/mypage/size)"
check "평소 사이즈 입력 화면이 뜬다" 200 "$(code -b "$JAR" "$BASE/onboarding/size?next=%2F")"
check_down "추천 API는 응답하지 않는다" "$(code -b "$JAR" "$BASE/api/sizes/recommendations?productId=$PRODUCT_ID")"
docker compose start size > /dev/null 2>&1
wait_for "$BASE/api/sizes/recommendations?productId=$PRODUCT_ID"

echo "== review를 내린다 =="
docker compose stop review > /dev/null 2>&1
check "상품 상세가 뜬다" 200 "$(code -b "$JAR" $BASE/products/$PRODUCT_ID)"
check "주문내역이 뜬다" 200 "$(code -b "$JAR" $BASE/mypage/orders)"
check "내 후기 화면이 안내와 함께 뜬다" 200 "$(code -b "$JAR" $BASE/mypage/reviews)"
check_down "후기 API는 응답하지 않는다" "$(code "$BASE/api/reviews?productId=$PRODUCT_ID")"
docker compose start review > /dev/null 2>&1
wait_for "$BASE/api/reviews?productId=$PRODUCT_ID"

echo "== review를 내려도 베스트는 마지막 데이터로 응답한다 =="
docker compose stop review > /dev/null 2>&1
check "베스트가 응답한다" 200 "$(code $BASE/api/rankings)"
check "이건 어때요?가 응답한다" 200 "$(code $BASE/api/rankings/picks)"
check "베스트 화면이 뜬다" 200 "$(code $BASE/best)"
docker compose start review > /dev/null 2>&1
wait_for "$BASE/api/reviews?productId=$PRODUCT_ID"

echo "== ranking을 내린다 =="
docker compose stop ranking > /dev/null 2>&1
check "메인 화면이 뜬다" 200 "$(code $BASE/)"
check "상품 목록이 뜬다" 200 "$(code "$BASE/products?category=TOP&sort=sales_desc&page=1")"
check "상품 상세가 뜬다" 200 "$(code -b "$JAR" $BASE/products/$PRODUCT_ID)"
check_down "베스트 API는 응답하지 않는다" "$(code $BASE/api/rankings)"
docker compose start ranking > /dev/null 2>&1
wait_for "$BASE/api/rankings"

rm -f "$JAR"
[ $fail -eq 0 ] && echo "모두 통과" || echo "실패한 항목이 있습니다"
exit $fail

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

rm -f "$JAR"
[ $fail -eq 0 ] && echo "모두 통과" || echo "실패한 항목이 있습니다"
exit $fail

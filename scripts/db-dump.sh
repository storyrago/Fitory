#!/bin/bash
# 서비스 DB 일곱 개를 data/dumps에, 상품 이미지를 data/images에 받는다.
# Temporal DB는 받지 않는다(auto-setup이 만든다). 다시 만드는 방법은 README "데이터" 절.
set -euo pipefail
cd "$(dirname "$0")/.."

DBS="member_db product_db order_db payment_db size_db review_db ranking_db"

# .env의 관리자 비밀번호가 덤프에 들어가지 않게 한다. 관리자는 띄울 때 .env로 만든다
admins=$(docker compose exec -T postgres psql -U postgres -d member_db -Atc "SELECT count(*) FROM members WHERE role = 'ADMIN'")
if [ "$admins" != "0" ]; then
  echo "member_db에 관리자 계정이 있습니다. ADMIN_EMAIL= ADMIN_PASSWORD= 로 새로 띄운 뒤 다시 실행하세요." >&2
  exit 1
fi

mkdir -p data/dumps
for db in $DBS; do
  docker compose exec -T postgres pg_dump -U postgres -Fc --no-owner --no-privileges "$db" > "data/dumps/$db.dump"
  echo "data/dumps/$db.dump $(wc -c < "data/dumps/$db.dump") bytes"
done

rm -rf data/images
mkdir -p data/images
docker compose cp product:/data/images/. data/images/
echo "data/images $(find data/images -type f | wc -l) files"

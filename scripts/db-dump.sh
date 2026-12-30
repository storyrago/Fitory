#!/bin/bash
# 서비스 DB 일곱 개를 data/dumps에 받는다. 상품 이미지(data/images)는 저장소에 있고 nginx가 바로 내보내므로 받지 않는다.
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

# 아직 색인하지 않은 변경 기록은 덤프에 넣지 않는다. 덤프로 띄운 곳은 색인을 처음부터 만든다
docker compose exec -T postgres psql -U postgres -d product_db -v ON_ERROR_STOP=1 -qc "TRUNCATE product_search_outbox"

mkdir -p data/dumps
for db in $DBS; do
  docker compose exec -T postgres pg_dump -U postgres -Fc --no-owner --no-privileges "$db" > "data/dumps/$db.dump"
  echo "data/dumps/$db.dump $(wc -c < "data/dumps/$db.dump") bytes"
done

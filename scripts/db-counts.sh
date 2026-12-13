#!/bin/bash
# 서비스 DB마다 public 스키마 테이블의 행 수를 "db.table count" 줄로 찍는다. 덤프 전후 비교에 쓴다
set -euo pipefail
cd "$(dirname "$0")/.."

DBS="member_db product_db order_db payment_db size_db review_db ranking_db"

for db in $DBS; do
  tables=$(docker compose exec -T postgres psql -U postgres -d "$db" -Atc \
    "SELECT tablename FROM pg_tables WHERE schemaname = 'public' ORDER BY tablename")
  for t in $tables; do
    n=$(docker compose exec -T postgres psql -U postgres -d "$db" -Atc "SELECT count(*) FROM \"$t\"")
    echo "$db.$t $n"
  done
done

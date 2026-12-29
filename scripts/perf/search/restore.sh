#!/usr/bin/env bash
# 측정용 PostgreSQL(fitory-perf)의 product_db를 지우고 덤프에서 다시 만든다.
# 앞 규모의 상품이 남지 않도록, 상품을 만들기 전에 늘 이 스크립트부터 실행한다.
# 기존 환경(5433)에는 붙지 않는다. 측정용 컨테이너 안에서만 명령을 실행한다.
set -euo pipefail

cd "$(dirname "$0")/../../.."

PG=(docker compose -p fitory-perf -f docker-compose.perf.yml exec -T postgres)

"${PG[@]}" dropdb -U postgres --if-exists --force product_db
"${PG[@]}" createdb -U postgres product_db
"${PG[@]}" pg_restore -U postgres -d product_db --no-owner --no-privileges /dumps/product_db.dump
"${PG[@]}" psql -U postgres -d product_db -Atc "SELECT 'products ' || count(*) FROM products"

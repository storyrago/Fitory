#!/bin/bash
# 01이 만든 빈 DB에 data/dumps의 덤프를 넣는다. 빈 볼륨으로 처음 띄울 때만 돈다.
# 덤프에 Flyway 기록(flyway_schema_history)도 들어 있어 서비스가 뜰 때 마이그레이션을 다시 하지 않는다.
# 덤프 파일이 없으면 넘어간다(빈 DB로 뜬다)
set -e

restore() {
  local db=$1 user=$2 file="/dumps/$1.dump"
  if [ ! -f "$file" ]; then
    echo "$file 이 없어 $db 는 빈 채로 둡니다"
    return
  fi
  # 테이블 주인을 서비스 계정으로 만든다. 서비스 계정은 자기 DB에만 접속하므로 슈퍼유저로 넣고 역할만 바꾼다
  pg_restore --username "$POSTGRES_USER" --dbname "$db" --no-owner --no-privileges --role="$user" \
    --exit-on-error "$file"
  echo "$db 에 덤프를 넣었습니다"
}

restore member_db member_user
restore product_db product_user
restore order_db order_user
restore payment_db payment_user
restore size_db size_user
restore review_db review_user
restore ranking_db ranking_user

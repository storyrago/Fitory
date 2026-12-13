#!/bin/bash
# 서비스마다 DB와 계정을 따로 만든다. 계정은 자기 DB에만 접속할 수 있다.
set -e

create_user() {
  local user=$1 password=$2
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<EOSQL
CREATE USER $user WITH PASSWORD '$password';
EOSQL
}

create_db() {
  local db=$1 user=$2
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<EOSQL
CREATE DATABASE $db OWNER $user;
REVOKE CONNECT ON DATABASE $db FROM PUBLIC;
EOSQL
}

create_user member_user "$MEMBER_DB_PASSWORD"
create_db member_db member_user
create_user product_user "$PRODUCT_DB_PASSWORD"
create_db product_db product_user
create_user order_user "$ORDER_DB_PASSWORD"
create_db order_db order_user
create_user payment_user "$PAYMENT_DB_PASSWORD"
create_db payment_db payment_user
create_user size_user "$SIZE_DB_PASSWORD"
create_db size_db size_user
create_user review_user "$REVIEW_DB_PASSWORD"
create_db review_db review_user
create_user ranking_user "$RANKING_DB_PASSWORD"
create_db ranking_db ranking_user

# Temporal 서버의 기록용 DB 두 개. 스키마는 Temporal 컨테이너가 시작할 때 만든다
create_user temporal_user "$TEMPORAL_DB_PASSWORD"
create_db temporal temporal_user
create_db temporal_visibility temporal_user

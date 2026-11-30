#!/bin/bash
# 서비스마다 DB와 계정을 따로 만든다. 계정은 자기 DB에만 접속할 수 있다.
set -e

create_db() {
  local db=$1 user=$2 password=$3
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<EOSQL
CREATE USER $user WITH PASSWORD '$password';
CREATE DATABASE $db OWNER $user;
REVOKE CONNECT ON DATABASE $db FROM PUBLIC;
EOSQL
}

create_db member_db member_user "$MEMBER_DB_PASSWORD"
create_db product_db product_user "$PRODUCT_DB_PASSWORD"

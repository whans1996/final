#!/usr/bin/env bash
# 백업 복구 (docs/specs/WP-2-deploy-base.md AC30, A12·R8). 지금 DB의 vibenote 데이터베이스를 백업 내용으로 바꾼다.
#
# 사용: deploy/restore.sh <db-YYYYMMDD-HHMMSS.sql.gz> [uploads-YYYYMMDD-HHMMSS.tar.gz]
#   mysql·backend 컨테이너가 떠 있어야 한다. 복구하는 동안 backend를 멈췄다가 끝나면 다시 띄운다.
set -euo pipefail
# Windows Git Bash(시연 PC)가 컨테이너 경로(/data)를 C:/Program Files/Git/data로 바꾸지 않게 한다. Linux에서는 영향 없음
export MSYS_NO_PATHCONV=1

cd "$(dirname "$0")"
COMPOSE=(docker compose -f compose.yml)

if [ $# -lt 1 ] || [ ! -f "$1" ]; then
  echo "사용: $0 <db-…sql.gz> [uploads-…tar.gz]" >&2
  exit 2
fi
DB_FILE="$1"
UPLOADS_FILE="${2:-}"

read -r -p "지금 DB를 $(basename "$DB_FILE") 내용으로 바꿉니다. 계속할까요? (y/N) " answer
if [ "$answer" != "y" ]; then
  echo "취소했습니다."
  exit 0
fi

# 업로드는 backend 컨테이너로 풀어야 하므로 먼저 하고, DB를 바꾸는 동안 backend를 멈춘다
if [ -n "$UPLOADS_FILE" ]; then
  gunzip -c "$UPLOADS_FILE" | "${COMPOSE[@]}" exec -T backend tar -C /data -xf -
fi
"${COMPOSE[@]}" stop backend

# DB를 먼저 통째로 지운다: 백업 뒤 새 마이그레이션이 만든 테이블이 남으면 되돌아간 flyway_schema_history 때문에
# backend 기동이 실패한다. 덤프에 CREATE DATABASE·USE가 들어 있다 (backup.sh --databases). vibenote 계정 권한은 DB를 지워도 남는다
"${COMPOSE[@]}" exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot -e "DROP DATABASE IF EXISTS vibenote"'
gunzip -c "$DB_FILE" | "${COMPOSE[@]}" exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot'

"${COMPOSE[@]}" start backend
echo "복구 완료. backend가 healthy가 될 때까지 기다린다: docker compose -f deploy/compose.yml ps"

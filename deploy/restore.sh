#!/usr/bin/env bash
# 백업 복구 (docs/specs/WP-2-deploy-base.md AC30, A12·R8). 지금 DB의 vibenote 데이터베이스를 백업 내용으로 바꾼다.
#
# 사용: deploy/restore.sh <db-YYYYMMDD-HHMMSS.sql.gz> [uploads-YYYYMMDD-HHMMSS.tar.gz]
#   상대 경로는 실행한 폴더 기준이다. 백업 파일을 끝까지 읽어 확인한 뒤에만 DB를 지운다.
#   mysql·backend 컨테이너가 떠 있어야 한다. 복구하는 동안 backend를 멈췄다가 끝나면 다시 띄운다.
set -euo pipefail
# Windows Git Bash(시연 PC)가 컨테이너 경로(/data)를 C:/Program Files/Git/data로 바꾸지 않게 한다. Linux에서는 영향 없음
export MSYS_NO_PATHCONV=1

# 상대 경로는 실행한 폴더 기준이다 (아래 cd 전에 절대 경로로 바꾼다. backup.sh·preflight.sh와 같다)
abs_path() {
  case "$1" in
    /* | [A-Za-z]:*) printf '%s' "$1" ;;
    *) printf '%s' "$PWD/$1" ;;
  esac
}
DB_FILE="${1:+$(abs_path "$1")}"
UPLOADS_FILE="${2:+$(abs_path "$2")}"
cd "$(dirname "$0")"
COMPOSE=(docker compose -f compose.yml)

if [ -z "$DB_FILE" ]; then
  echo "사용: $0 <db-…sql.gz> [uploads-…tar.gz]" >&2
  exit 2
fi
for file in "$DB_FILE" ${UPLOADS_FILE:+"$UPLOADS_FILE"}; do
  if [ ! -f "$file" ]; then
    echo "백업 파일이 없습니다: $file" >&2
    exit 2
  fi
done

# 되돌릴 수 없는 DROP 앞에서 백업을 끝까지 읽어 본다. 여기서 멈추면 지금 DB·backend는 그대로다.
# mysqldump는 덤프를 끝까지 쓴 뒤 마지막 줄에 "-- Dump completed"를 남긴다 (backup.sh 덤프 옵션을 바꾸면 이 검사도 본다).
# 잘린 gz는 pipefail로, uploads 파일을 잘못 넘긴 경우는 이 문구가 없어서 걸린다
if ! gunzip -c "$DB_FILE" | tail -n 1 | grep -aq '^-- Dump completed'; then
  echo "손상됐거나 끝까지 만들어지지 않은 DB 백업입니다. 아무것도 바꾸지 않았습니다: $DB_FILE" >&2
  exit 2
fi
# --databases 없이 만든 덤프는 USE가 없어 DB를 지운 뒤 넣다가 실패한다 (grep -q는 먼저 끝나 gunzip이 SIGPIPE로 죽으므로 끝까지 센다)
uses="$(gunzip -c "$DB_FILE" | grep -ac '^USE `vibenote`;' || true)"
if [ "$uses" = 0 ]; then
  echo "vibenote DB 백업이 아닙니다 (deploy/backup.sh로 만든 db-…sql.gz를 쓰세요). 아무것도 바꾸지 않았습니다: $DB_FILE" >&2
  exit 2
fi
if [ -n "$UPLOADS_FILE" ] && ! gunzip -c "$UPLOADS_FILE" | tar -tf - >/dev/null; then
  echo "손상됐거나 업로드 백업이 아닙니다. 아무것도 바꾸지 않았습니다: $UPLOADS_FILE" >&2
  exit 2
fi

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

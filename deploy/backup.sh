#!/usr/bin/env bash
# DB·업로드 백업 (docs/specs/WP-2-deploy-base.md AC30, A12·R8).
# mysqldump(--single-transaction) 결과와 uploads 볼륨을 날짜 이름 .gz로 백업 폴더에 남기고 최근 7개만 둔다.
# VM 밖 복사(사람 PC·GCS)는 deploy/README.md의 절차대로 한다. VM 디스크가 사라지면 VM 안 백업도 같이 사라진다.
#
# 사용: deploy/backup.sh [백업 폴더]   (기본 ~/vibenote-backups, 상대 경로는 실행한 폴더 기준)
# crontab 예 (VM 시계는 UTC라 KST 04:30 = UTC 19:30): 30 19 * * * /home/<사용자>/final/deploy/backup.sh >> /home/<사용자>/vibenote-backups/backup.log 2>&1
set -euo pipefail
# Windows Git Bash(시연 PC)가 컨테이너 경로(/data)를 C:/Program Files/Git/data로 바꾸지 않게 한다. Linux에서는 영향 없음
export MSYS_NO_PATHCONV=1

DIR="${1:-$HOME/vibenote-backups}"
# 상대 경로는 실행한 폴더 기준이다 (아래 cd 전에 절대 경로로 바꾼다. restore.sh·preflight.sh와 같다)
case "$DIR" in
  /* | [A-Za-z]:*) ;;
  *) DIR="$PWD/$DIR" ;;
esac
cd "$(dirname "$0")"
COMPOSE=(docker compose -f compose.yml)
KEEP=7
STAMP="$(date +%Y%m%d-%H%M%S)"

# 백업 폴더와 파일은 주인만 읽는다 (폴더를 만들기 전에 정한다)
umask 077
mkdir -p "$DIR"

# 중간에 실패하면 잘린 파일이 보관 수에 들어가 정상 백업을 밀어내지 않게 임시 이름(.part)으로 쓰고 끝나면 바꾼다
DB_OUT="$DIR/db-$STAMP.sql.gz"
UPLOADS_OUT="$DIR/uploads-$STAMP.tar.gz"
trap 'rm -f "$DB_OUT.part" "$UPLOADS_OUT.part"' EXIT

# 1) DB: 비밀번호는 컨테이너 환경변수에서 읽어 명령줄에 남기지 않는다.
#    덤프 끝의 "-- Dump completed" 주석을 restore.sh·preflight.sh가 확인하므로 주석을 빼는 옵션은 쓰지 않는다.
#    --add-drop-database: 복구가 DB를 통째로 바꾼다 (백업 뒤 생긴 테이블이 남으면 Flyway 기동이 실패한다)
"${COMPOSE[@]}" exec -T mysql sh -c \
  'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump -uroot --single-transaction --routines --triggers --set-gtid-purged=OFF --add-drop-database --databases vibenote' \
  | gzip > "$DB_OUT.part"
mv "$DB_OUT.part" "$DB_OUT"

# 2) 업로드 폴더 (챌린지 이미지 등). backend 컨테이너의 /data/uploads를 tar로 받는다
"${COMPOSE[@]}" exec -T backend tar -C /data -cf - uploads | gzip > "$UPLOADS_OUT.part"
mv "$UPLOADS_OUT.part" "$UPLOADS_OUT"

# 3) 최근 KEEP개만 남긴다
for prefix in db uploads; do
  ls -1t "$DIR"/"$prefix"-*.gz 2>/dev/null | tail -n +$((KEEP + 1)) | xargs -r rm -f
done

echo "백업 완료: $DB_OUT, $UPLOADS_OUT"

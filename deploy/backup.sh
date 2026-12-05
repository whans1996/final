#!/usr/bin/env bash
# DB·업로드 백업 (docs/specs/WP-2-deploy-base.md AC30, A12·R8).
# mysqldump(--single-transaction) 결과와 uploads 볼륨을 날짜 이름 .gz로 백업 폴더에 남기고 최근 7개만 둔다.
# VM 밖 복사(사람 PC·GCS)는 deploy/README.md의 절차대로 한다. VM 디스크가 사라지면 VM 안 백업도 같이 사라진다.
#
# 사용: deploy/backup.sh [백업 폴더]   (기본 ~/vibenote-backups)
# crontab 예: 30 4 * * * /home/<사용자>/final/deploy/backup.sh >> /home/<사용자>/vibenote-backups/backup.log 2>&1
set -euo pipefail
# Windows Git Bash(시연 PC)가 컨테이너 경로(/data)를 C:/Program Files/Git/data로 바꾸지 않게 한다. Linux에서는 영향 없음
export MSYS_NO_PATHCONV=1

cd "$(dirname "$0")"
COMPOSE=(docker compose -f compose.yml)
DIR="${1:-$HOME/vibenote-backups}"
KEEP=7
STAMP="$(date +%Y%m%d-%H%M%S)"

mkdir -p "$DIR"
umask 077

# 1) DB: 비밀번호는 컨테이너 환경변수에서 읽어 명령줄에 남기지 않는다
"${COMPOSE[@]}" exec -T mysql sh -c \
  'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump -uroot --single-transaction --routines --triggers --set-gtid-purged=OFF --databases vibenote' \
  | gzip > "$DIR/db-$STAMP.sql.gz"

# 2) 업로드 폴더 (챌린지 이미지 등). backend 컨테이너의 /data/uploads를 tar로 받는다
"${COMPOSE[@]}" exec -T backend tar -C /data -cf - uploads | gzip > "$DIR/uploads-$STAMP.tar.gz"

# 3) 최근 KEEP개만 남긴다
for prefix in db uploads; do
  ls -1t "$DIR"/"$prefix"-*.gz 2>/dev/null | tail -n +$((KEEP + 1)) | xargs -r rm -f
done

echo "백업 완료: $DIR/db-$STAMP.sql.gz, $DIR/uploads-$STAMP.tar.gz"

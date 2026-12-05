#!/usr/bin/env bash
# 배포 서버 관리자 승격 (docs/specs/WP-2-deploy-base.md AC15, R17·A10).
# 이메일 문자열은 남이 먼저 가입해 가질 수 있으므로 숫자 회원 ID만 받고, 대상을 보여 준 뒤 확인을 받는다.
# 기동할 때 자동 승격은 없다 (prod는 ADMIN_BOOTSTRAP_EMAIL을 거부한다).
#
# 사용: deploy/admin.sh promote <회원ID>   (VM의 저장소 폴더에서, deploy/.env가 있는 상태)
#       deploy/admin.sh show <회원ID>      (승격 없이 보기만. 한도 면제 ID를 확인할 때)
set -euo pipefail

cd "$(dirname "$0")"
COMPOSE=(docker compose -f compose.yml)

usage() {
  echo "사용: $0 promote <회원ID> | show <회원ID>" >&2
  exit 2
}

[ $# -eq 2 ] || usage
cmd="$1"
id="$2"

# 숫자가 아니면 SQL을 실행하지 않는다 (SQL에 들어가는 값은 이 숫자 하나뿐이다)
if ! [[ "$id" =~ ^[1-9][0-9]{0,18}$ ]]; then
  echo "회원ID는 숫자여야 합니다: $id" >&2
  exit 2
fi

mysql_exec() {
  # 비밀번호는 컨테이너 환경변수에서 읽어 명령줄·셸 기록에 남기지 않는다
  "${COMPOSE[@]}" exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --batch --table vibenote' <<<"$1"
}

show() {
  mysql_exec "SELECT id, nickname, email, role, status FROM users WHERE id = $id;"
}

case "$cmd" in
  show)
    show
    ;;
  promote)
    out="$(show)"
    if [ -z "$out" ]; then
      echo "회원 $id 이(가) 없습니다." >&2
      exit 1
    fi
    echo "$out"
    read -r -p "이 회원을 관리자(ADMIN)로 바꿀까요? (y/N) " answer
    if [ "$answer" != "y" ]; then
      echo "취소했습니다."
      exit 0
    fi
    mysql_exec "UPDATE users SET role = 'ADMIN' WHERE id = $id AND status = 'ACTIVE'; SELECT ROW_COUNT() AS changed;"
    show
    echo "이미 로그인한 세션은 새로고침하면 관리자 메뉴가 보입니다."
    ;;
  *)
    usage
    ;;
esac

#!/usr/bin/env bash
# 배포 서버 관리자 승격 (docs/specs/WP-2-deploy-base.md AC15, R17·A10).
# 이메일 문자열은 남이 먼저 가입해 가질 수 있으므로 숫자 회원 ID만 받고, 대상을 보여 준 뒤 확인을 받는다.
# 기동할 때 자동 승격은 없다 (prod는 ADMIN_BOOTSTRAP_EMAIL을 거부한다).
#
# 사용: deploy/admin.sh promote <회원ID>   (VM의 저장소 폴더에서, deploy/.env가 있는 상태)
#       deploy/admin.sh show <회원ID>      (승격 없이 보기만. 한도 면제 ID를 확인할 때)
#       deploy/admin.sh invite create <이름표> <최대 사용 수> <유효 일수> | invite list | invite revoke <ID>
#                                          (가입 초대 코드, WP-3 AC7. 첫 운영자도 이 코드로 가입한다)
set -euo pipefail

cd "$(dirname "$0")"
COMPOSE=(docker compose -f compose.yml)

usage() {
  echo "사용: $0 promote <회원ID> | show <회원ID>" >&2
  echo "      $0 invite create <이름표> <최대 사용 수 1~500> <유효 일수 1~30> | invite list | invite revoke <초대코드ID>" >&2
  exit 2
}

# ADMIN_SH_DRY_RUN=1이면 SQL을 실행하지 않고 출력만 한다 (scripts/test/deploy.test.mjs가 인자 검사·SQL을 본다)
mysql_exec() {
  if [ "${ADMIN_SH_DRY_RUN:-}" = "1" ]; then
    printf 'SQL: %s\n' "$1"
    return 0
  fi
  # 비밀번호는 컨테이너 환경변수에서 읽어 명령줄·셸 기록에 남기지 않는다
  "${COMPOSE[@]}" exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --batch --table vibenote' <<<"$1"
}

require_number() {
  # $1 이름, $2 값, $3 최소, $4 최대. 숫자가 아니거나 범위 밖이면 SQL을 실행하지 않고 끝낸다
  if ! [[ "$2" =~ ^[1-9][0-9]{0,18}$ ]]; then
    echo "$1: 숫자여야 합니다 ($2)" >&2
    exit 2
  fi
  if [ -n "${3:-}" ] && { [ "${#2}" -gt 4 ] || [ "$2" -lt "$3" ] || [ "$2" -gt "$4" ]; }; then
    echo "$1: $3~$4이어야 합니다 ($2)" >&2
    exit 2
  fi
}

# ── 가입 초대 코드 (docs/specs/WP-3-account-notice.md AC7) ──
# 형식·해시는 백엔드 SignupInviteCodes와 같다: 0·O·1·I·L을 뺀 대문자·숫자 31자에서 12자, 4자마다 -, DB에는 12자의 SHA-256 hex만
INVITE_ALPHABET='ABCDEFGHJKMNPQRSTUVWXYZ23456789'

invite() {
  local sub="${1:-}"
  case "$sub" in
    create)
      [ $# -eq 4 ] || usage
      local label="$2" max_uses="$3" valid_days="$4"
      require_number "최대 사용 수" "$max_uses" 1 500
      require_number "유효 일수" "$valid_days" 1 30
      local label_len
      label_len="$(printf '%s' "$label" | LC_ALL=C.UTF-8 wc -m | tr -d ' ')"
      if [ -z "${label// /}" ] || [ "$label_len" -gt 50 ]; then
        echo "이름표는 1~50자로 입력하세요." >&2
        exit 2
      fi
      local raw code hash label_hex
      # head로 먼저 자르고 tr로 거른다 (tr | head 순서면 pipefail에서 SIGPIPE로 끝난다). 4096바이트면 평균 약 496자가 남는다
      raw="$(head -c 4096 /dev/urandom | LC_ALL=C tr -dc "$INVITE_ALPHABET")"
      raw="${raw:0:12}"
      if [ "${#raw}" -ne 12 ]; then
        echo "코드를 만들지 못했습니다. 다시 실행하세요." >&2
        exit 1
      fi
      code="${raw:0:4}-${raw:4:4}-${raw:8:4}"
      hash="$(printf '%s' "$raw" | sha256sum | cut -d' ' -f1)"
      # 이름표는 SQL 문자열에 넣지 않고 hex로 보낸다 (따옴표·역슬래시가 있어도 SQL이 깨지지 않게)
      label_hex="$(printf '%s' "$label" | od -An -tx1 | tr -d ' \n')"
      mysql_exec "SET time_zone = '+09:00'; INSERT INTO signup_invites (code_hash, label, max_uses, expires_at) VALUES ('$hash', CONVERT(UNHEX('$label_hex') USING utf8mb4), $max_uses, TIMESTAMP(CURDATE() + INTERVAL $valid_days DAY, '23:59:59')); SELECT id, label, max_uses, expires_at FROM signup_invites WHERE code_hash = '$hash';"
      echo
      echo "초대 코드 (지금 한 번만 보입니다. 서버에는 해시만 남습니다): $code"
      ;;
    list)
      [ $# -eq 1 ] || usage
      mysql_exec "SET time_zone = '+09:00'; SELECT id, label, used_count, max_uses, expires_at, revoked_at IS NOT NULL AS revoked, created_at FROM signup_invites ORDER BY created_at DESC, id DESC;"
      ;;
    revoke)
      [ $# -eq 2 ] || usage
      require_number "초대코드ID" "$2"
      mysql_exec "SET time_zone = '+09:00'; UPDATE signup_invites SET revoked_at = NOW() WHERE id = $2 AND revoked_at IS NULL; SELECT id, label, revoked_at FROM signup_invites WHERE id = $2;"
      ;;
    *)
      usage
      ;;
  esac
}

[ $# -ge 1 ] || usage
cmd="$1"

if [ "$cmd" = "invite" ]; then
  shift
  invite "$@"
  exit 0
fi

[ $# -eq 2 ] || usage
id="$2"

# 숫자가 아니면 SQL을 실행하지 않는다 (SQL에 들어가는 값은 이 숫자 하나뿐이다)
if ! [[ "$id" =~ ^[1-9][0-9]{0,18}$ ]]; then
  echo "회원ID는 숫자여야 합니다: $id" >&2
  exit 2
fi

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

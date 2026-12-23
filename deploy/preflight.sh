#!/usr/bin/env bash
# 최종 배포·발표 준비 점검 (docs/specs/O-1b-final-deploy.md AC2, deploy/README.md 9절).
# 읽기 전용이다: docker는 ps와 backend printenv·mysql 조회만 하고, DB에는 읽기 전용 트랜잭션의 SELECT만 보낸다.
# 비밀값(키·비밀번호)은 원문을 출력하지 않는다. 키는 "있음/없음", DEMO_PASSWORD는 공개 값과 다른지만 본다.
# 항목마다 ✅/⚠️ 한 줄, 끝에 ⚠️ 개수를 낸다. ⚠️가 있으면 종료 코드 1.
#
# 사용: deploy/preflight.sh [백업 폴더]   (VM의 저장소 폴더에서, 기본 ~/vibenote-backups)
#       DEMO_EMAIL=… deploy/preflight.sh  (시연 계정을 바꿨을 때. 기본 sprout@example.com)
# 리허설 2회·발표 당일 아침에 같은 점검을 반복한다 (spec 9절 ②).
set -uo pipefail
# Windows Git Bash(시연 PC)가 컨테이너 경로를 바꾸지 않게 한다. Linux에서는 영향 없음
export MSYS_NO_PATHCONV=1

BACKUP_DIR="${1:-$HOME/vibenote-backups}"
# 상대 경로는 실행한 폴더 기준이다 (아래 cd 전에 절대 경로로 바꾼다)
case "$BACKUP_DIR" in
  /* | [A-Za-z]:*) ;;
  *) BACKUP_DIR="$PWD/$BACKUP_DIR" ;;
esac
cd "$(dirname "$0")"
COMPOSE=(docker compose -f compose.yml)
DEMO_EMAIL="${DEMO_EMAIL:-sprout@example.com}"
# 발표 당일 한 IP를 여럿이 쓸 때의 최소값 (UC-1 S4, README 4-1절)
MIN_AUTH_LOGIN=60
MIN_AUTH_SIGNUP=30
MIN_AUTH_REFRESH=300

WARN=0
ok() { printf '✅ %s\n' "$1"; }
warn() {
  printf '⚠️ %s\n' "$1"
  WARN=$((WARN + 1))
}

# backend 컨테이너가 실제로 받은 환경변수 (compose 기본값까지 반영된 값)를 한 번에 읽는다.
# 비밀 키는 컨테이너 안에서 있음/없음만 판단하고, DEMO_PASSWORD는 표준입력으로 받은 공개 값과 컨테이너 안에서 비교한다
# (비밀값은 컨테이너 밖으로 나오지 않는다)
PLAIN_KEYS='LLM_PROVIDER ALLOW_MOCK_LLM LLM_DISABLED AUTH_LOGIN_LIMIT AUTH_SIGNUP_LIMIT AUTH_REFRESH_LIMIT SAMPLE_ANALYSIS_IDS AI_LIMITS_EXEMPT_USER_IDS'
SECRET_PRESENCE_KEYS='OPENAI_API_KEY GEMINI_API_KEY GMS_API_KEY DEMO_PASSWORD'
# shellcheck disable=SC2016 # 컨테이너 안 sh가 펼친다
BACKEND_ENV_SCRIPT='
read -r public_pw
for k in '"$PLAIN_KEYS"'; do printf "%s=%s\n" "$k" "$(printenv "$k")"; done
for k in '"$SECRET_PRESENCE_KEYS"'; do
  if [ -n "$(printenv "$k")" ]; then printf "%s=있음\n" "$k"; else printf "%s=없음\n" "$k"; fi
done
if [ -n "$public_pw" ] && [ "$(printenv DEMO_PASSWORD)" = "$public_pw" ]; then echo DEMO_PASSWORD_PUBLIC=같음; else echo DEMO_PASSWORD_PUBLIC=다름; fi
'
# macOS 기본 bash 3.2(js-home 하네스 테스트)에는 연관 배열이 없어 키마다 BE_<KEY> 변수에 담는다 (Codex 리뷰)
load_backend_env() {
  local key value
  while IFS='=' read -r key value; do
    [[ "$key" =~ ^[A-Z][A-Z0-9_]*$ ]] && printf -v "BE_$key" '%s' "$value"
  done < <("${COMPOSE[@]}" exec -T backend sh -c "$BACKEND_ENV_SCRIPT" <<<"$1" 2>/dev/null | tr -d '\r')
}

# 읽기 전용 조회. 비밀번호는 컨테이너 환경변수에서 읽어 명령줄·셸 기록에 남기지 않는다 (admin.sh와 같다)
sql() {
  "${COMPOSE[@]}" exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --batch --skip-column-names vibenote' \
    <<<"SET SESSION TRANSACTION READ ONLY; $1" 2>/dev/null | tr -d '\r'
}

is_number() { [[ "$1" =~ ^[0-9]+$ ]]; }

# ── 1) 컨테이너 상태·이미지 태그 ──
while read -r service health image; do
  [[ "$service" =~ ^[a-z]+$ ]] || continue
  printf -v "HEALTH_$service" '%s' "$health"
  printf -v "IMAGE_$service" '%s' "$image"
done < <("${COMPOSE[@]}" ps --format '{{.Service}} {{.Health}} {{.Image}}' 2>/dev/null | tr -d '\r')
for service in mysql backend web; do
  name="HEALTH_$service"
  health="${!name:-}"
  if [ "$health" = "healthy" ]; then
    ok "$service: healthy"
  else
    warn "$service: ${health:-떠 있지 않음} (docker compose -f deploy/compose.yml ps·logs $service)"
  fi
done

# 이미지 이름 끝의 :태그 (태그가 없으면 빈 값)
image_tag() {
  local name="IMAGE_$1" image
  image="${!name:-}"
  [[ "$image" == *:* ]] && printf '%s' "${image##*:}"
}
backend_tag="$(image_tag backend)"
web_tag="$(image_tag web)"
if [[ "$backend_tag" =~ ^deploy-[0-9]{4}[a-z]?$ ]] && [ "$backend_tag" = "$web_tag" ]; then
  ok "이미지 태그: $backend_tag (backend·web 같음)"
else
  warn "이미지 태그: backend ${backend_tag:-없음}, web ${web_tag:-없음} → 둘 다 같은 deploy-MMDD로 (deploy/.env IMAGE_TAG, 9절 ①)"
fi

# ── 2) LLM 공급자 ──
public_pw="$(sed -n 's/.*공개 비밀번호 (8명 공통): \*\*`\([^`]*\)`\*\*.*/\1/p' ../data/demo/README.md 2>/dev/null | head -n 1)"
load_backend_env "$public_pw"
provider="${BE_LLM_PROVIDER:-}"
allow_mock="${BE_ALLOW_MOCK_LLM:-}"
disabled="${BE_LLM_DISABLED:-}"
if [ -n "$provider" ] && [ "$provider" != "mock" ] && [ "$allow_mock" = "false" ] && [ "$disabled" != "true" ]; then
  ok "LLM_PROVIDER=$provider, ALLOW_MOCK_LLM=false, LLM_DISABLED=${disabled:-false}"
else
  warn "LLM_PROVIDER=${provider:-없음}, ALLOW_MOCK_LLM=${allow_mock:-없음}, LLM_DISABLED=${disabled:-없음} → openai·false·false로 (3-2절)"
fi

# 키는 있음/없음만 본다
key_present() {
  local name="BE_$1"
  [ "${!name:-}" = "있음" ]
}
if key_present OPENAI_API_KEY; then
  ok "OPENAI_API_KEY 있음"
elif [ "$provider" = "openai" ]; then
  warn "OPENAI_API_KEY 없음 (LLM_PROVIDER=openai인데 키가 없다)"
else
  ok "OPENAI_API_KEY 없음 (LLM_PROVIDER=${provider:-없음})"
fi
if key_present GEMINI_API_KEY; then
  ok "GEMINI_API_KEY 있음 (코드 질문 임베딩)"
else
  warn "GEMINI_API_KEY 없음 (코드 질문이 키워드 순서로만 답한다)"
fi
if key_present GMS_API_KEY; then
  ok "GMS_API_KEY 있음 (OpenAI 장애 때 폴백)"
else
  ok "GMS_API_KEY 없음 (선택 폴백, OpenAI 장애 때 바로 실패)"
fi

# ── 3) 시연 계정 비밀번호: data/demo/README.md의 공개 값과 다른지만 본다 (비교는 컨테이너 안에서) ──
if [ -z "$public_pw" ]; then
  warn "DEMO_PASSWORD: 비교할 공개 비밀번호를 data/demo/README.md에서 찾지 못했다"
elif [ "${BE_DEMO_PASSWORD:-}" != "있음" ]; then
  warn "DEMO_PASSWORD 없음"
elif [ "${BE_DEMO_PASSWORD_PUBLIC:-}" != "다름" ]; then
  warn "DEMO_PASSWORD가 저장소에 공개된 시연 비밀번호와 같다 → 바꾸고 up -d (9절 ⑤)"
else
  ok "DEMO_PASSWORD 있음, 공개 시연 비밀번호와 다름"
fi

# ── 4) 로그인·가입·토큰 갱신 한도 (발표 값 이상) ──
check_min() {
  local key="$1" min="$2" value
  local name="BE_$key"
  value="${!name:-}"
  if is_number "$value" && [ "$value" -ge "$min" ]; then
    ok "$key=$value (발표 값 $min 이상)"
  else
    warn "$key=${value:-없음} → $min 이상으로 (README 4-1절, 9절 ②)"
  fi
}
check_min AUTH_LOGIN_LIMIT "$MIN_AUTH_LOGIN"
check_min AUTH_SIGNUP_LIMIT "$MIN_AUTH_SIGNUP"
check_min AUTH_REFRESH_LIMIT "$MIN_AUTH_REFRESH"

# ── 5) 사전 분석: SAMPLE_ANALYSIS_IDS가 모두 DONE·공개 (SampleMapper showable과 같은 조건) ──
# 9절 ③대로 첫 ID가 사전 분석 ①(demo.mjs --fallback, 장면 5 자소서 기록이 붙는 분석)이다
# 보이는 사전 분석의 "ID:주인 ID" 목록 (공백으로 나눔)
samples_found=""
sample_ids="${BE_SAMPLE_ANALYSIS_IDS:-}"
sample_ids="${sample_ids// /}"
first_sample=""
if [ -z "$sample_ids" ]; then
  warn "SAMPLE_ANALYSIS_IDS 없음 → 사전 분석 ID를 넣고 up -d (9절 ③)"
elif ! [[ "$sample_ids" =~ ^[0-9]+(,[0-9]+)*$ ]]; then
  warn "SAMPLE_ANALYSIS_IDS가 쉼표로 나눈 숫자 목록이 아니다"
else
  # 분석 ID와 주인 ID (주인이 시연 계정인지는 6)에서 본다)
  while read -r sid owner; do
    is_number "$sid" && samples_found="$samples_found $sid:$owner"
  done < <(sql "SELECT a.id, a.user_id FROM analyses a WHERE a.id IN ($sample_ids) AND a.deleted_at IS NULL AND a.is_public = TRUE AND a.status = 'DONE' AND EXISTS (SELECT 1 FROM users u WHERE u.id = a.user_id AND u.status = 'ACTIVE');")
  missing=""
  for id in ${sample_ids//,/ }; do
    [[ "$samples_found " == *" $id:"* ]] || missing="$missing $id"
  done
  first_sample="${sample_ids%%,*}"
  if [ -z "$missing" ]; then
    ok "SAMPLE_ANALYSIS_IDS=$sample_ids 모두 DONE·공개"
  else
    warn "SAMPLE_ANALYSIS_IDS 중 DONE·공개가 아닌 분석:$missing (공개로 바꾸거나 목록에서 뺀다)"
  fi

  # 비회원 체험(/try)과 시연 장면 3은 첫 분석의 흐름 단원을 따라 읽는다. UX-8 전에 만든 분석에는 없어 체험 화면이 빈다 (QA-1 12-22).
  # 비회원에게는 다 만든(DONE) 단원 중 모든 단계가 선정 파일인 것만 보인다 (FlowUnitService.visible)
  units="$(sql "SELECT COUNT(*) FROM analysis_flow_units u WHERE u.analysis_id = $first_sample AND COALESCE(u.status, 'DONE') = 'DONE' AND JSON_LENGTH(u.steps) > 0 AND NOT EXISTS (SELECT 1 FROM JSON_TABLE(u.steps, '\$[*]' COLUMNS (file_id BIGINT PATH '\$.fileId')) s LEFT JOIN analysis_files f ON f.id = s.file_id AND f.selected WHERE f.id IS NULL);" | head -n 1)"
  if is_number "$units" && [ "$units" -ge 1 ]; then
    ok "사전 분석 ①(#$first_sample) 흐름 단원 ${units}개 (/try 체험, 장면 3)"
  else
    warn "사전 분석 ①(#$first_sample)에 따라 읽을 흐름 단원이 없다 → /try가 빈다. 지금 버전으로 새로 분석한다 (9절 ③)"
  fi

  # 장면 7 마무리(--finale = 사전 분석 ②)는 흐름을 만들지 않고 이미 있는 DONE 흐름을 코드 지도에 겹친다 (Codex 리뷰)
  finale="${sample_ids#*,}"
  finale="${finale%%,*}"
  if [ "$finale" = "$sample_ids" ]; then
    warn "SAMPLE_ANALYSIS_IDS에 마무리 사전 분석 ②가 없다 (①,② 순서, 9절 ③)"
  else
    flows="$(sql "SELECT COUNT(*) FROM analysis_flows WHERE analysis_id = $finale AND status = 'DONE' AND JSON_LENGTH(steps) > 0;" | head -n 1)"
    if is_number "$flows" && [ "$flows" -ge 1 ]; then
      ok "마무리 사전 분석 ②(#$finale) DONE 실행 흐름 ${flows}개 (장면 7)"
    else
      warn "마무리 사전 분석 ②(#$finale)에 DONE 실행 흐름이 없다 → 실행 흐름 탭에서 하나 만든다 (장면 7, 9절 ③)"
    fi
  fi
fi

# ── 6) 시연 계정: 있음·한도 면제·팀·자소서 확인 기록 ──
if ! [[ "$DEMO_EMAIL" =~ ^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+$ ]]; then
  warn "DEMO_EMAIL 형식이 이메일이 아니다"
  demo_id=""
else
  demo_id="$(sql "SELECT id FROM users WHERE email = '$DEMO_EMAIL' AND status = 'ACTIVE';" | head -n 1)"
fi
if ! is_number "$demo_id"; then
  warn "시연 계정 $DEMO_EMAIL 없음 (prod,demo 프로필로 떴는지 확인)"
else
  ok "시연 계정 $DEMO_EMAIL = 회원 $demo_id"

  exempt="${BE_AI_LIMITS_EXEMPT_USER_IDS:-}"
  exempt="${exempt// /}"
  if [[ ",$exempt," == *",$demo_id,"* ]]; then
    ok "AI_LIMITS_EXEMPT_USER_IDS에 시연 계정($demo_id) 있음"
  else
    warn "AI_LIMITS_EXEMPT_USER_IDS=${exempt:-없음}에 시연 계정($demo_id)이 없다 (README 5절)"
  fi

  teams="$(sql "SELECT COUNT(*) FROM team_members tm JOIN teams t ON t.id = tm.team_id WHERE tm.user_id = $demo_id;" | head -n 1)"
  if is_number "$teams" && [ "$teams" -ge 1 ]; then
    ok "시연 계정 팀 ${teams}개 (장면 6)"
  else
    warn "시연 계정이 팀에 없다 (장면 6, demo 시드 스터디메이트)"
  fi

  # 사전 분석이 시연 계정 것이어야 장면 2→3~5가 그 분석을 연다 (scenes.mjs "시연 계정의 분석이 아니면 실패")
  others=""
  found=0
  for pair in $samples_found; do
    found=$((found + 1))
    [ "${pair#*:}" = "$demo_id" ] || others="$others ${pair%%:*}"
  done
  if [ "$found" -eq 0 ]; then
    :
  elif [ -z "$others" ]; then
    ok "사전 분석 ${found}개 모두 시연 계정($demo_id) 것"
  else
    warn "시연 계정($demo_id)의 분석이 아닌 사전 분석:$others (시연 계정으로 다시 만든다, 9절 ③)"
  fi

  # 장면 5는 그 분석(사전 분석 ①)의 확인(CHECK) 기록만 연다 (CoverLetterMapper findByAnalysis)
  if is_number "$first_sample"; then
    covers="$(sql "SELECT COUNT(*) FROM cover_letter_checks WHERE user_id = $demo_id AND analysis_id = $first_sample AND mode = 'CHECK' AND status = 'DONE';" | head -n 1)"
    where="사전 분석 ①(#$first_sample)"
  else
    covers="$(sql "SELECT COUNT(*) FROM cover_letter_checks WHERE user_id = $demo_id AND mode = 'CHECK' AND status = 'DONE';" | head -n 1)"
    where="시연 계정 전체(사전 분석 ID 없음)"
  fi
  if is_number "$covers" && [ "$covers" -ge 1 ]; then
    ok "$where 자소서 확인 기록 ${covers}개 (장면 5)"
  else
    warn "$where 자소서 확인 기록 없음 → 사전 분석 ①에서 한 번 확인한다 (장면 5, 9절 ④)"
  fi
fi

# ── 7) 백업: 가장 최근 db 백업이 끝까지 만들어졌고(마지막 줄 "-- Dump completed", restore.sh와 같은 검사) 24시간 안 ──
latest="$(ls -1t "$BACKUP_DIR"/db-*.sql.gz 2>/dev/null | head -n 1)"
if [ -z "$latest" ]; then
  warn "백업 없음: $BACKUP_DIR/db-*.sql.gz (deploy/backup.sh, 9절 ⑥)"
elif ! gunzip -c "$latest" 2>/dev/null | tail -n 1 | grep -aq '^-- Dump completed'; then
  warn "최근 백업 $(basename "$latest")가 비었거나 손상됐다 (deploy/backup.sh를 다시 돌린다)"
elif [ -n "$(find "$latest" -mmin -1440 2>/dev/null)" ]; then
  ok "최근 백업 $(basename "$latest") (24시간 안)"
else
  warn "최근 백업 $(basename "$latest")가 24시간보다 오래됐다 (deploy/backup.sh, crontab 확인)"
fi

if [ "$WARN" -eq 0 ]; then
  echo "점검 끝: ⚠️ 0개"
  exit 0
fi
echo "점검 끝: ⚠️ ${WARN}개"
exit 1

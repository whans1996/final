# 배포 (WP-2·O-1a)

GCP VM 한 대(e2-medium, 4GB)에 이미지 두 개(`vibenote-backend`·`vibenote-web`)와 MySQL을 compose로 띄운다. 시연 PC도 같은 compose로 같은 화면을 띄운다. 정본 요구사항은 `docs/specs/WP-2-deploy-base.md`, 실제로 한 시험 배포(12-10)는 `docs/specs/O-1a-trial-deploy.md` 1.1절, 배포 계획은 `docs/점검/2026-12-04-확장계획.md` 1.5절이다.

지금 서버 (12-10 O-1a): `https://waycode-app.duckdns.org` · VM `waycode` (`asia-northeast3-c`, Ubuntu 24.04, 디스크 30GB) · 이미지 `:deploy-1210` · LLM은 GMS 키를 받기 전까지 **임시 mock** (3-2절). 12-14부터 기본 공급자는 `openai`(O-1c, 3-2절 5번이 1번보다 우선).

```
인터넷 ──80·443──▶ web (Caddy: TLS, 보안 헤더, FE 정적 파일, /api·/uploads → backend)
                    └──▶ backend:8080 (Spring Boot, prod 프로필) ──▶ mysql:3306
```

- 밖으로 열리는 포트는 web의 80·443뿐이다 (R2). backend·mysql은 compose 내부 네트워크에서만 닿는다.
- 비밀값은 `deploy/.env`(gitignore)에만 둔다. 이미지에는 들어가지 않는다 (R26). 값이 빠지거나 안전하지 않으면 backend가 기동하지 않고 키 이름만 로그에 남긴다 (`ProdProfileGuard`).
- 4GB VM에서는 빌드하지 않는다 (R15). 이미지는 GitHub Actions(`.github/workflows/images.yml`)가 만들어 GHCR에 올리고 VM은 pull만 한다.

## 1. 사람이 준비할 것 (한 번)

- [ ] GCP VM e2-medium(Ubuntu 24.04, 디스크 30GB), 고정 외부 IP
- [ ] 방화벽: **TCP 80·443 공개**, SSH 22는 **IAP 범위 `35.235.240.0/20`만** (R2). 기본 rdp·icmp 규칙은 지운다
- [ ] 사람 PC에 gcloud 설치 (Windows: `winget install Google.CloudSDK`) → `gcloud auth login` → `gcloud config set project <프로젝트 ID>`
- [ ] SSH는 IAP 터널로: `gcloud compute ssh waycode --zone asia-northeast3-c --tunnel-through-iap` (콘솔 브라우저 SSH는 앱 내장 브라우저에서 멈췄다)
- [ ] VM에 Docker Engine + compose 플러그인 설치, 저장소 clone 뒤 **`git switch develop`** (기본 브랜치 main에는 제출 때 합치기 전까지 `deploy/`가 없다. 업데이트도 develop에서 `git pull`)
- [ ] DuckDNS 이름을 고정 IP로 지정 (`SITE_ADDRESS`. 12-10은 `waycode`가 남의 것이라 `waycode-app`)
- [ ] GitHub 봇 계정 fine-grained 토큰 (공개 저장소 읽기만, 만료일, R20) → `GITHUB_TOKEN`. 지금 토큰은 봇 `KimDongHwan12`, **만료 2027-01-09** → 그 전에 새로 만들어 바꾸고 `up -d`
- [ ] GHCR 패키지 `vibenote-backend`·`vibenote-web`를 public으로 바꾸거나(12-10 public, `docker login` 불필요), VM에서 `docker login ghcr.io` (read:packages 토큰)
- [ ] `deploy/.env.example`을 `deploy/.env`로 복사하고 값을 채운다 (`chmod 600 deploy/.env`)
- [ ] GCP 예산 알림 (12-10: 월 ₩70,000, 50·90·100%, 크레딧 차감 전 총비용 기준). Gemini 키가 다른 결제 계정이면 그쪽에도 건다

## 2. 개발 PC에서 연습 (AC2·AC6·AC30)

`deploy/.env`에 `SITE_ADDRESS=localhost`, `LLM_PROVIDER=mock`, `ALLOW_MOCK_LLM=true`와 나머지 값(아무 무작위 값, `GITHUB_TOKEN`도 빈칸이 아니면 된다)을 넣고:

```bash
docker compose -f deploy/compose.yml up -d --build   # 이미지를 직접 만든다 (처음 5~10분)
docker compose -f deploy/compose.yml ps               # 세 컨테이너가 healthy인지
```

- `https://localhost`를 연다. Caddy 내부 인증서라 브라우저가 경고하면 그대로 진행한다.
- 헤더 확인: `curl -skI https://localhost/`, `curl -skI https://localhost/api/concepts` → CSP·X-Frame-Options 등이 한 번씩만 있다. `curl -sk -o /dev/null -w '%{http_code}' https://localhost/actuator/health` → 404
- 끝나면 `docker compose -f deploy/compose.yml down` (데이터까지 지우려면 `down -v`)
- 주의: Caddy가 `localhost`에도 HSTS(1년)를 보낸다. 브라우저가 기억하면 `http://localhost:5173`(Vite 개발 서버)도 https로 바뀌어 열리지 않을 수 있다. 연습은 시크릿 창에서 하고, 이미 걸렸으면 Chrome `chrome://net-internals/#hsts`의 "Delete domain security policies"에서 `localhost`를 지운다

## 3. 배포·업데이트 (VM)

```bash
# 개발 PC: develop에 머지된 배포할 커밋에 태그를 달면 Actions가 이미지를 만든다
# (Actions 탭의 수동 실행 버튼은 images.yml이 기본 브랜치에 있어야 보인다. main에 합치는 것은 제출 때라 그 전에는 태그로만 만든다)
git tag deploy-1212 origin/develop && git push origin deploy-1212

# VM (IAP SSH): deploy/.env의 IMAGE_TAG를 그 태그(또는 latest)로 두고
cd ~/final && git switch develop && git pull      # compose·Caddy 설정도 develop 것을 쓴다
docker compose -f deploy/compose.yml pull
docker compose -f deploy/compose.yml up -d
docker compose -f deploy/compose.yml logs -f backend   # "Started VibeNoteApplication" 확인
```

- 프로필은 `prod,demo`다 (시연 장면 6의 데모 회원·팀). `prod`는 compose가 항상 더하므로(`SPRING_PROFILES_INCLUDE`) `.env`에서 빼도 prod 가드가 꺼지지 않는다.
- backend 컨테이너는 `deploy/.env`의 키 중 `compose.yml` backend `environment:`에 적은 것만 받는다 (`MYSQL_ROOT_PASSWORD`는 받지 않는다). 새 환경변수를 쓰려면 그 목록에도 더한다. 데모 회원 비밀번호는 기동할 때마다 `DEMO_PASSWORD`로 다시 설정되고, 데모 회원은 탈퇴할 수 없다 (R16).
- 기동 거부 메시지(`prod 프로필 설정이 안전하지 않아 기동하지 않습니다: …`)가 나오면 그 키를 `deploy/.env`에서 고치고 `up -d`.
- 설정 파일(`application*.yml`)에 새 `${KEY}`를 쓰면 compose backend `environment:`에 넣거나, 넘기지 않는 이유를 `scripts/test/deploy.test.mjs` `NOT_PASSED_TO_BACKEND`에 적는다 (O-1a AC1. 빠지면 하네스 테스트가 실패한다. 12-10 `GEMINI_API_KEY`가 빠져 코드 Q&A가 키워드 순서로만 답했다).

## 3-1. 첫 기동 순서 (12-10 결정, O-1a ①)

**80·443을 처음부터 연 채로** 띄운다. Caddy가 Let's Encrypt 인증서를 받으려면 두 포트가 열려 있어야 하고, 승격은 웹이 아니라 VM에서 회원 ID로만 하므로(5절) 남이 먼저 가입해도 관리자가 되지 않는다(R17).

1. `deploy/.env`를 채우고 `pull` → `up -d` → 세 컨테이너 healthy, `https://<SITE_ADDRESS>` 인증서 확인
2. (초대제를 켠 서버만, 4-2절) 운영자용 초대 코드 **1개(1회용)만** 만든다: `deploy/admin.sh invite create "운영자" 1 1`
3. 그 코드로 웹에서 운영자 계정 가입 → `deploy/admin.sh show <ID>` → `deploy/admin.sh promote <ID>` (5절)
4. 참가자 코드는 그 뒤에 만든다 (웹 `/admin/signup-invites` 또는 `admin.sh invite create`). 12-10: 참가자용 1개 최대 5명·7일(12/17까지)
5. 한도 면제 `AI_LIMITS_EXEMPT_USER_IDS`(데모 1번 + 운영자) → `up -d`

## 3-2. mock으로 먼저 띄웠다가 실제 LLM으로 바꾸기 (O-1a AC4, 12-14부터 OpenAI)

GMS 키가 아직 없으면 `LLM_PROVIDER=mock`·`ALLOW_MOCK_LLM=true`로 먼저 띄워 가입·업로드·새로고침·백업을 확인한다 (분석 결과는 고정 fixture). 키를 받으면:

1. `deploy/.env`: `LLM_PROVIDER=openai`(12-14 O-1c, 그 전에는 `gms`), `ALLOW_MOCK_LLM=false`, `OPENAI_API_KEY=…`, `GMS_API_KEY=…`(선택, 폴백), `GEMINI_API_KEY=…`(코드 Q&A 임베딩, 없으면 키워드 순서로만 답한다)
2. `docker compose -f deploy/compose.yml up -d` → `logs -f backend`에서 기동 거부가 없는지
3. 시연 계정으로 샘플 저장소를 분석해 **공개**로 바꾼 뒤 그 ID를 `SAMPLE_ANALYSIS_IDS`에 넣고 `up -d` (5절)
4. mock 때 만든 분석은 fixture 결과라 시연에 쓰지 않는다 (필요하면 지운다)
5. (O-1c, 12-14) GMS 추가 발급 불가라 **기본 공급자는 `openai`**다: `deploy/.env`에 `LLM_PROVIDER=openai`, `OPENAI_API_KEY=…`(같은 모델 `gpt-4.1-mini`), 남은 GMS 키는 `GMS_API_KEY=…`로 두면 OpenAI 장애 때 GMS가 받는다(없으면 빠진다). 바꾼 뒤 `up -d` → 분석 1번으로 `llm_usage_logs.provider`가 `openai`인지 본다
6. OpenAI·GMS 호출은 기본이 Spring AI(`OPENAI_CLIENT`·`GMS_CLIENT=spring-ai`, WP-15)다. 아래 되돌리기는 기본 자리(OpenAI)는 `OPENAI_CLIENT=rest`, 폴백 자리(GMS)는 `GMS_CLIENT=rest`로 따로 한다. GMS 응답이 이상하거나 기동이 거부되면 `deploy/.env`에 `GMS_CLIENT=rest`를 넣고 `up -d`로 예전 `RestClient` 호출로 되돌린다 (하루 상한·폴백·사용 기록은 같다)

## 4. 비상 스위치·비용 (A7)

- OpenAI가 응답 없이 시간 초과로 실패하면 호출 하나가 최대 120초(OpenAI 60초 + GMS 60초)를 기다리고 하루 상한에도 `openai`·`gms` 두 행이 잡힌다 (429·5xx는 바로 넘어간다, O-1c). 이런 장애가 길면 `LLM_DISABLED=true`로 멈춘다
- **배포에는 간이 분석 폴백이 없다** (#391): VM 4GB에 Ollama(qwen2.5-coder:7b)가 들어가지 않아 넣지 않았다. OpenAI·GMS가 모두 실패하면 분석·AI 요청은 `LLM_503`으로 끝난다. 분석 요청 화면·`/terms` 4절은 "로컬 AI가 있으면 간이 분석, 없으면 실패"라 이 상태와 맞고, 간이 모드 배지는 간이 결과가 없으면 나오지 않는다.
- 비용: VM 월 약 $35 (e2-medium + 디스크 30GB + 고정 IP). OpenAI는 사용량 결제(분석 1번 약 $0.15, 월 한도를 건다), GMS는 팀 키 잔여 크레딧(폴백), Gemini 임베딩은 코드 Q&A 질문마다 조금. 예산 알림은 1절

- LLM을 멈추려면 `deploy/.env`의 `LLM_DISABLED=true` → `docker compose -f deploy/compose.yml up -d` (backend만 다시 뜬다). AI 요청은 503 "AI 기능을 잠시 멈췄어요"가 되고 화면의 요청 버튼이 꺼진다.
- 서비스 전체 하루 유료 토큰 예산 `LLM_DAILY_TOKEN_LIMIT`(입력 + 출력 토큰 합, 기본 20,000,000. AX-1에서 호출 수 상한 `LLM_DAILY_CALL_LIMIT`을 대신함, 결정로그 12-16). 자정(KST)에 다시 열린다. 진행 중인 호출은 끝난 뒤 기록되므로 예산을 조금 넘을 수 있다. 예전 `LLM_DAILY_CALL_LIMIT` 줄은 지워도 되고 남아 있어도 쓰지 않는다.
- 오늘(KST) 호출 수: `docker compose -f deploy/compose.yml exec mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot vibenote -e "SET time_zone = \"+09:00\"; SELECT provider, COUNT(*) FROM llm_usage_logs WHERE created_at >= CURDATE() GROUP BY provider"'` (MySQL 서버 시간대가 UTC라 `time_zone`을 앱과 같은 +09:00으로 맞춘다. 빼면 KST 0~9시에 어제 호출까지 센다)

## 4-1. 로그인·가입 요청 한도 (A4)

같은 IP에서 로그인 10회/분, 가입 5회/10분, 비밀번호 변경 5회/10분(WP-3)을 넘으면 429다. 발표장·교육장처럼 여러 사람이 공인 IP 하나를 같이 쓰면 `deploy/.env`의 `AUTH_LOGIN_LIMIT`·`AUTH_SIGNUP_LIMIT`·`AUTH_PASSWORD_LIMIT`를 올리고 `up -d` 한다 (예: 발표 당일 `AUTH_LOGIN_LIMIT=60`·`AUTH_SIGNUP_LIMIT=30`·`AUTH_REFRESH_LIMIT=300`, UC-1 S4). 토큰 갱신(`AUTH_REFRESH_LIMIT`, 기본 60회/분)은 페이지를 열 때마다 한 번씩 부르므로 30명이 한 IP면 금방 찬다. FE는 갱신 429에서 로그아웃하지 않고 한 번 다시 시도한다.

실행기 스레드 수는 `deploy/.env`에서 바꾸고 `up -d` 한다: `JOBS_EXECUTORS_ANALYSIS_THREADS`(분석, 기본 3)·`JOBS_EXECUTORS_FLOW_THREADS`(실행 흐름·면접 질문, 4)·`JOBS_EXECUTORS_LEVEL_THREADS`(수준 전환, 2)·`JOBS_EXECUTORS_FILE_EXPLAIN_THREADS`(요청한 파일 설명, 2)·`JOBS_EXECUTORS_QUICK_THREADS`(면접 답 피드백·퀴즈 재생성, 2)·`JOBS_EXECUTORS_FULL_RUN_THREADS`(모든 파일 해설, 2). 들어갔는지는 `docker compose -f deploy/compose.yml exec backend printenv JOBS_EXECUTORS_LEVEL_THREADS`처럼 본다. 멈춘 작업 감시는 대기열에서 기다린 시간을 세지 않는다 (UC-1).

## 4-2. 가입 (누구나, 초대 코드는 비상용)

12-23부터 **초대 코드 없이 누구나 가입한다** (`SIGNUP_INVITE_REQUIRED` 기본 `false`). 가입 남용이나 AI 비용이 걱정되면 `deploy/.env`에 `SIGNUP_INVITE_REQUIRED=true`를 넣고 `up -d` 하면 초대 코드가 있어야 가입할 수 있다. 비용은 회원마다 하루 분석 한도와 서버 전체 하루 토큰 예산(`LLM_DAILY_TOKEN_LIMIT`)이 막는다. 가입 속도 제한(4-1절 `AUTH_SIGNUP_LIMIT`)은 그대로라 발표장에서는 30 이상으로 올린다.

아래는 초대제를 켰을 때만 쓴다. 코드는 원문을 만들 때 한 번만 보이고 DB에는 해시만 남는다:

```bash
deploy/admin.sh invite create "운영자" 1 1          # 이름표, 최대 사용 수(1~500), 유효 일수(1~30). 원문 코드를 한 번 출력한다
deploy/admin.sh invite list                         # 이름표·사용 수·만료·취소 여부 (원문 없음)
deploy/admin.sh invite revoke 3                     # 초대 코드 3 취소
```

관리자가 된 뒤에는 웹 **관리자 → 가입 초대**(`/admin/signup-invites`, O-1a AC13~AC15)에서 목록·만들기·취소를 한다. 원문 코드는 만든 직후 한 번만 보이고(복사 버튼) 화면을 떠나면 다시 볼 수 없다. API(`POST·GET /api/admin/signup-invites`, `DELETE /api/admin/signup-invites/{id}`, Swagger 관리자 태그)도 같다. 승격은 웹에 없다 (`admin.sh`만, 결정 ㉘). 시험 배포(O-1a) 참가자·발표 청중처럼 나눠 줄 대상마다 이름표를 달리 붙인다. 코드는 오늘 + 유효 일수 날짜의 23:59:59(KST)까지 쓴다.

## 5. 관리자 승격·한도 면제 (R17·A10)

배포 서버는 이메일로 승격하지 않는다 (`ADMIN_BOOTSTRAP_EMAIL`을 넣으면 기동 거부). 먼저 그 계정으로 가입한 뒤 (첫 운영자는 3-1절 순서):

```bash
deploy/admin.sh show 3       # 회원 3의 id·닉네임·이메일·역할을 본다
deploy/admin.sh promote 3    # 확인(y) 뒤 ACTIVE 회원 3을 ADMIN으로
```

시연 계정 한도 면제는 회원 ID로 준다: `deploy/.env`의 `AI_LIMITS_EXEMPT_USER_IDS=3,7` → `up -d`. 숫자가 아닌 값이 있으면 기동하지 않는다.

비회원 샘플 체험(`/samples`, WP-4)은 시연 계정으로 샘플 저장소를 분석해 **공개**로 바꾼 뒤 그 분석 ID를 넣는다: `deploy/.env`의 `SAMPLE_ANALYSIS_IDS=12,15` → `up -d`. 적은 순서대로 보이고, 공개·완료가 아니거나 지운 분석은 빠진다. 숫자가 아닌 값이 있으면 기동하지 않는다. **원래 공개된 저장소의 분석만 넣는다**: 여기 넣은 분석은 설명한 30개 밖이라도 대표 흐름이 지나는 파일의 코드까지 비회원에게 보인다 (UX-17 AC42).

## 6. 백업·복구 (A12·R8)

```bash
deploy/backup.sh                      # ~/vibenote-backups/db-날짜.sql.gz, uploads-날짜.tar.gz (최근 7개만 둔다)
deploy/restore.sh ~/vibenote-backups/db-20261213-043000.sql.gz ~/vibenote-backups/uploads-20261213-043000.tar.gz
```

- `backup.sh`·`restore.sh`·`preflight.sh`에 넘기는 상대 경로는 모두 **실행한 폴더 기준**이다

- 하루 1회 crontab (`crontab -e`): `30 19 * * * /home/<사용자>/final/deploy/backup.sh >> /home/<사용자>/vibenote-backups/backup.log 2>&1`. **crontab은 VM 시계(UTC) 기준**이라 `30 19 * * *` = KST 다음 날 04:30이다 (`30 4`로 쓰면 KST 13:30에 돈다). 확인: `crontab -l`
- **VM 밖으로 복사한다** (VM 디스크가 사라지면 VM 안 백업도 사라진다). 둘 중 하나:
  - 사람 PC에서: `gcloud compute scp --recurse <VM이름>:~/vibenote-backups ./vibenote-backups --zone <영역>` (시연 전날·발표 전날은 반드시)
  - GCS 버킷: VM 서비스 계정에 버킷 쓰기 권한을 주고 crontab에 `gsutil -m rsync ~/vibenote-backups gs://<버킷>/vibenote-backups`를 더한다
- `restore.sh`는 `vibenote` DB를 **통째로 지우고** 백업으로 바꾼다 (백업 뒤 새 마이그레이션이 만든 테이블이 남으면 Flyway 기동이 실패하기 때문). 지우기 전에 백업을 끝까지 읽어 잘린 파일·빈 파일·`uploads`를 잘못 넘긴 경우는 아무것도 바꾸지 않고 멈춘다. 넣는 도중의 실패(디스크 부족 등)는 막지 못하므로 확인(`y`) 전에 지금 상태를 한 번 더 백업해 둔다. 같은 이미지(또는 더 새 이미지)로 띄운다: 새 이미지는 백업 뒤 마이그레이션을 다시 적용한다
- 복구 연습(AC30): 로컬 compose에서 `backup.sh` → `down -v` → `up -d` → `restore.sh` → 데이터가 돌아오는지 본다. 결과는 PR 본문 "배포 연습"에 적는다.

## 7. 함정 (12-10 시험 배포에서 겪은 것)

- **Windows PowerShell에서 SSH로 여러 줄 명령·stdin을 보내면** 줄바꿈(CRLF)·BOM·잘림이 생긴다. LF로 저장한 스크립트 파일을 `gcloud compute scp <파일> waycode:~ --zone asia-northeast3-c --tunnel-through-iap`로 올려 VM에서 `bash <파일>`로 실행하면 안정적이다
- **GitHub 토큰은 만들 때 한 번만 보인다.** 터미널 글자를 드래그해 복사하면 클립보드를 덮어써서 여러 번 실패했다 → 토큰 화면의 복사 버튼으로 받아 바로 `deploy/.env`에 붙인다
- **crontab은 UTC다** (6절). KST 04:30 = UTC 19:30 (전날)
- clone 기본 브랜치 main에는 제출 때 합치기 전까지 `deploy/`가 없다 → `git switch develop` (1절)

## 8. 남은 일 (사람, 체크리스트)

발표용 최종 배포에서 할 일(mock 해제·사전 분석·`SAMPLE_ANALYSIS_IDS`·실측, `DEMO_PASSWORD` 교체·노출 초대 코드 취소·청중 코드, 봇 토큰 만료 확인, 백업 복사·복구 연습)은 **9절로 옮겼다** (O-1b, 12-17). 여기에는 그 밖의 일만 남긴다.

- [ ] NCS 동기화를 쓸 거면 `DATA_GO_KR_SERVICE_KEY`를 넣고 관리자 동기화 시간·쪽 수를 한 번 잰다 (전체 마감 `ncs.total-timeout` 기본 100초, 넘거나 남은 시간이 한 쪽 상한(연결 5초 + 읽기 30초)보다 짧으면 저장 없이 502 `NCS_002`. 모자라면 실측 × 1.5로 올리고, 100초를 넘기면 FE `NCS_SYNC_TIMEOUT_MS`(120초)도 마감보다 길게 같이 늘린다, #327)
- [ ] Gemini 예산 알림 (GCP 예산과 결제 계정이 다르면). OpenAI 결제 계정에는 월 한도를 건다 (9절 ②)
- [ ] 12월 비용 약 2만 원의 원인 확인 (VM 월 약 $35 예상과 대조, 예산 알림 월 7만 원)

## 9. 최종 배포·발표 준비 (O-1b, 12/18~12/20)

발표(12/24)와 리허설(REL-1, 12/21~)에 쓸 최종 서버를 만드는 순서다. 정본 요구사항은 `docs/specs/O-1b-final-deploy.md`. 모두 사람이 VM(IAP SSH)·GitHub·OpenAI 결제 계정·브라우저에서 한다 (실제 LLM 호출 포함). 한 결과는 PR② 본문 "최종 배포 기록"에 붙이고, **비밀값·초대 코드 원문·비밀번호는 어디에도 적지 않는다**.

일정 (spec 9절 ⑤): 12/18 ①·②·⑤·⑥까지 → AX-1 머지(목표 12/19)를 기다렸다가 ③·④ 한 번 → ⑥ 다시 → ⑦. AX-1이 12/19 안에 안 들어오면 ⑧.

준비가 됐는지는 언제든 VM에서 읽기 전용 점검으로 본다 (배포 직후, 리허설 2회 전, 발표 당일 아침):

```bash
deploy/preflight.sh                  # 항목마다 ✅/⚠️ 한 줄, 끝에 "점검 끝: ⚠️ N개". ⚠️가 있으면 종료 코드 1
deploy/preflight.sh ~/다른-백업-폴더   # 백업 폴더가 기본(~/vibenote-backups)과 다를 때
```

보는 것: 세 컨테이너 healthy, backend·web 이미지가 같은 `deploy-MMDD`, `LLM_PROVIDER`가 mock이 아니고 `ALLOW_MOCK_LLM=false`·`LLM_DISABLED`가 아님, OpenAI·Gemini·GMS 키 있음/없음, `DEMO_PASSWORD`가 `data/demo/README.md`의 공개 시연 비밀번호와 다름, `AUTH_*`가 발표 값 이상, `SAMPLE_ANALYSIS_IDS`가 모두 DONE·공개이고 마무리 ②에 DONE 실행 흐름이 있음, 시연 계정(`sprout@example.com`, 다르면 `DEMO_EMAIL=…`)이 있고 한도 면제·팀·자소서 확인 기록이 있음, 가장 최근 DB 백업이 24시간 안. 값은 backend 컨테이너가 실제로 받은 환경변수로 보고, 비밀 키는 컨테이너 안에서 있음/없음만 판단한다(원문을 내보내지 않는다). DB에는 읽기 전용 트랜잭션의 `SELECT`만 보낸다.

### ⓪ 다시 배포하기 전에 (되돌릴 준비, 12-22 DOC-1)

이미 사용자가 있는 서버에 새 버전을 올릴 때는 ①보다 먼저 한다. 새 버전은 데이터베이스 구조도 바꾸므로, 이미지만 옛것으로 돌리면 안 되고 **배포 직전 백업과 옛 태그가 한 쌍**으로 있어야 한다.

```bash
# VM (IAP SSH), ~/final 에서
grep '^IMAGE_TAG=' deploy/.env        # 지금 태그를 적어 둔다 (되돌릴 때 쓴다)

# 진행 중인 분석이 있는지. 두 줄 모두 0이어야 한다. 서버를 다시 띄우면 진행 중인 분석은 실패로 끝난다
docker compose -f deploy/compose.yml exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot -N vibenote' <<'SQL'
SELECT COUNT(*) FROM analyses WHERE deleted_at IS NULL AND status NOT IN ('DONE', 'FAILED');
SELECT COUNT(*) FROM analysis_full_runs WHERE status IN ('PENDING', 'RUNNING');
SQL

deploy/backup.sh                      # 끝에 나온 db-…sql.gz 이름을 태그와 함께 적어 둔다
```

백업은 ⑥처럼 VM 밖으로도 복사한 뒤 ①로 간다. 배포한 뒤 `deploy/preflight.sh`와 [QA-1 3절](../docs/점검/2026-12-22-QA-1.md) 점검표를 본다.

**되돌리는 기준**: backend가 5분 안에 healthy가 되지 않거나, 로그인·분석 결과·시연 장면 가운데 하나가 안 되고 30분 안에 고칠 수 없을 때.

```bash
# 1) deploy/.env의 IMAGE_TAG를 적어 둔 옛 태그로 고친다.
#    옛 태그가 12-23 전 이미지(deploy-1221b까지)면 SIGNUP_INVITE_REQUIRED=true도 넣는다. 그 이미지는 이 값이 false면 뜨지 않는다
# 2) backend 컨테이너만 옛 이미지로 바꾼다 (아직 정상으로 뜨지 않아도 된다)
docker compose -f deploy/compose.yml pull
docker compose -f deploy/compose.yml up -d --no-deps backend
# 3) 배포 직전 백업으로 DB를 되돌린다 (확인 질문에 y. 끝나면 backend를 다시 띄운다). 업로드 파일은 배포로 바뀌지 않아 넣지 않는다
deploy/restore.sh ~/vibenote-backups/db-<배포 직전>.sql.gz
# 4) 나머지를 띄우고 확인한다
docker compose -f deploy/compose.yml up -d
deploy/preflight.sh
```

- 순서를 바꾸지 않는다. 새 이미지가 떠 있는 채로 DB만 되돌리면 backend가 다시 뜨면서 새 구조로 또 바꾼다
- 배포 뒤에 생긴 가입·분석·답은 사라진다. 되돌리기 전에 `deploy/backup.sh`를 한 번 더 해 두면 나중에 볼 수 있다. backend가 꺼져 있으면 업로드 단계에서 오류로 끝나지만 `db-…sql.gz`는 이미 만들어졌으니 그대로 진행한다
- `git switch`로 옛 `deploy/` 파일까지 돌릴 필요는 없다. `deploy-1221b` 뒤 `compose.yml`에 는 것은 환경변수 값뿐이다. 그 가운데 `SIGNUP_INVITE_REQUIRED`(기본 false)는 옛 이미지가 거부하므로 1)처럼 `true`로 둔다. 새 버전으로 다시 올릴 때 이 줄을 지운다 (지우지 않으면 초대 코드가 있어야 가입된다)
- 이 되돌리기 순서는 실제 서버에서 해 본 적이 없다. 시간이 되면 ⑦ 시연 PC에서 한 번 연습한다

### ① 새 태그로 배포

```bash
# 개발 PC: develop에 머지된 배포할 커밋에 태그 → Actions "배포 이미지"가 backend·web 이미지를 GHCR에 올린다
git fetch origin && git tag deploy-1218 origin/develop && git push origin deploy-1218
gh run list --workflow images.yml --limit 1          # 초록인지 확인

# VM (IAP SSH): deploy/.env의 IMAGE_TAG=deploy-1218 로 고치고
cd ~/final && git switch develop && git pull          # preflight.sh·compose·Caddy 설정도 develop 것을 쓴다
docker compose -f deploy/compose.yml pull
docker compose -f deploy/compose.yml up -d
docker compose -f deploy/compose.yml logs backend | grep -E "Successfully applied|is up to date|Started VibeNoteApplication"
deploy/preflight.sh
```

- 기동 거부(`prod 프로필 설정이 안전하지 않아 …`)가 나오면 그 키를 ②대로 고치고 `up -d` (3절)
- 새 UI 랜딩이 `https://waycode-app.duckdns.org`에 보이는지, Flyway가 최신 버전까지 적용됐는지 본다 (spec AC5)
- `IMAGE_TAG`는 compose가 이미지 이름에 쓰는 키라 아래 표(backend가 받는 키)에는 없다

### ② `deploy/.env` 발표 값

값 원문은 이 표에도 PR에도 적지 않는다. 바꾼 뒤 `docker compose -f deploy/compose.yml up -d` (backend만 다시 뜬다) → `deploy/preflight.sh`.

OpenAI로 바꾼 직후(12/18, 사전 분석 전) 운영자 계정으로 작은 저장소를 한 번 분석해 전환을 확인한다 (spec AC5): 기동 거부 없음, 4절의 오늘 호출 수 조회에서 `provider`가 `openai`, 분석 1회 시간·호출 수, `docker stats --no-stream` 메모리 최대를 적는다. 이 분석은 사전 분석으로 쓰지 않는다.

| 키 | 발표 값 | 이유 |
|---|---|---|
| `LLM_PROVIDER` | `openai` | O-1c (12-14): GMS 추가 발급 불가라 같은 모델(`gpt-4.1-mini`)을 OpenAI로 직접 부른다. O-1a 때는 임시 `mock` |
| `ALLOW_MOCK_LLM` | `false` | 배포에서 mock 결과(고정 fixture)가 시연에 섞이지 않게 |
| `OPENAI_API_KEY` | 있음 (결제 계정에 월 한도) | 기본 공급자. 분석 1번 약 $0.15 (AX-1 전, 4절) |
| `GMS_API_KEY` | 있으면 넣는다 (선택) | 남은 팀 크레딧으로 OpenAI 장애 때 폴백. 시간 초과면 호출 하나가 최대 120초(4절) |
| `GEMINI_API_KEY` | 있음 | 코드 질문(K2) 임베딩 재정렬. 없으면 키워드 순서로만 답한다 (O-1a AC2) |
| `LLM_DAILY_TOKEN_LIMIT` | `20000000` (기본 그대로) | 하루 유료 토큰 예산(입력 + 출력, AX-1에서 호출 수 상한 `LLM_DAILY_CALL_LIMIT`을 대신함). 사전 분석·리허설로는 차지 않는다. 예전 `LLM_DAILY_CALL_LIMIT` 줄은 쓰지 않는다 |
| `AI_LIMITS_EXEMPT_USER_IDS` | 시연 계정 ID + 운영자 ID (12-10: `1,16`) | 시연 중 하루 분석·질문 한도에 걸리지 않게. 1번이 `sprout@example.com`인지 `deploy/admin.sh show 1`로 본다 (preflight도 본다) |
| `SAMPLE_ANALYSIS_IDS` | 사전 분석 ①,② (③에서 정한다) | `/samples` 비회원 체험과 시연 대비 화면 |
| `AUTH_LOGIN_LIMIT` | `60` 이상 | 발표장 공인 IP 하나를 청중이 같이 쓴다 (UC-1 S4, 4-1절) |
| `AUTH_SIGNUP_LIMIT` | `30` 이상 | 같은 이유 (청중 가입) |
| `AUTH_REFRESH_LIMIT` | `300` 이상 | 페이지를 열 때마다 토큰 갱신을 한 번씩 부른다 |
| `DEMO_PASSWORD` | 새 값 (12자 이상, 공개 값 아님) | 데모 8명 비밀번호가 기동마다 이 값으로 바뀐다. 공개 값 `data/demo/README.md`를 쓰면 누구나 시연 계정으로 실제 LLM을 쓴다 (R16). 원문은 저장소 밖(사람 메모)에만 |
| `DEMO_TEAM_REPOS` | 시연 팀 저장소 주소 (쉼표로, 최대 3개. 예: `https://github.com/<계정>/studymate-demo`) | AU-1 AC65: 기동 때 시연 팀 "스터디메이트"의 팀 프로젝트로 등록한다 (`team.DemoTeamSeed`). 팀 화면이 "3/3"이 되려면 3개를 넣는다. 비우면 등록하지 않는다 |

### ③ 사전 분석 두 개 (실제 LLM, AX-1 머지 뒤 한 번)

시연 저장소(`studymate-demo` v1)가 공개 GitHub에 올라가 있어야 한다 (`data/demo/README.md` 2절). 시연 계정(`sprout@example.com`)으로 로그인해서:

1. **① 시연 저장소** 분석: 분석 요청에 `https://github.com/<계정>/studymate-demo` → DONE → 공개로 바꾼다 → ID를 적는다. **재배포한 버전으로 새로 분석한 것**이어야 한다: UX-8 전에 만든 분석에는 흐름 단원이 없어 비회원 체험 `/try`가 빈다 (`preflight.sh`가 본다)
2. AX-1이 들어갔으면 ①의 `llm_usage_logs` 비용을 보고 나서 **② 바이브노트 자신**(이 저장소) 분석 → DONE → 공개 → ID. 1,000파일 이상이면 코드 질문 하나의 응답 시간도 잰다 (O-1a AC12)
3. **②에 실행 흐름 하나**(실제 LLM): ② 화면 **실행 흐름** 탭에서 API 하나(예: 로그인 `POST /api/auth/login`)의 흐름을 요청 → DONE → **구조** 탭 "흐름 겹치기"에서 그 흐름을 고르면 코드 지도에 단계 배지가 보이는지 본다. 장면 7 마무리(`--finale`)는 흐름을 만들지 않고 이미 있는 DONE 흐름을 겹치므로, 없으면 시간 초과로 실패한다 (`deploy/preflight.sh`가 ②의 DONE 흐름을 본다). **①에도 같은 방법으로 하나** 만든다: 원래 대본(`--human --plan classic`) 장면 3이 ①의 흐름을 재생한다 (없으면 코드 지도만 보인다, QA-1). 기본 대본인 학습 루프 8장면(UX-18)은 ①의 **흐름 단원** 가운데 이름에 "로그인"이 든 것(없으면 첫 흐름)을 쓴다
4. **시연 팀 채우기 (AU-1 AC65)**: 팀장 계정(`minjun@example.com`, 비밀번호는 `DEMO_PASSWORD`)으로 로그인해 시연 저장소를 한 번 분석한다 → DONE. 다음 `up -d`(재기동) 때 `team.DemoTeamSeed`가 이 분석을 팀에 공유하고 2주짜리 팀 목표(정답률 80%)를 만든다. 팀 현황 화면에서 팀 프로젝트(`DEMO_TEAM_REPOS`)·공유 분석 1·목표 1이 보이는지 본다
5. `deploy/.env`에 `SAMPLE_ANALYSIS_IDS=<①>,<②>` → `up -d` → `https://waycode-app.duckdns.org/samples`에 두 개가 보이는지
6. 사람 PC에서 시연 6장면이 배포 주소에서 끝까지 도는지 (spec AC7). `--wait 10`(최소값)으로 한 번 더 돌려 장면 2가 사전 분석 ①로 넘어가는지 본다

```bash
DEMO_EMAIL=sprout@example.com DEMO_PASSWORD=… node scripts/demo.mjs --demo \
  --base https://waycode-app.duckdns.org --api https://waycode-app.duckdns.org \
  --url https://github.com/<계정>/studymate-demo --fallback <①> --finale <②>
```

ID 세 곳(`SAMPLE_ANALYSIS_IDS`, `--fallback`, `--finale`)은 PR② "최종 배포 기록"과 발표 메모에 같이 적는다. `SAMPLE_ANALYSIS_IDS`는 **①을 맨 앞에** 둔다: `preflight.sh`가 첫 ID를 사전 분석 ①로 보고 장면 5 자소서 기록을 그 분석에서 찾는다. 두 분석 모두 시연 계정 것이어야 한다 (preflight가 본다).

### ④ 장면 5 자소서 확인 기록 하나

장면 5는 그 분석의 프로젝트 자소서 탭에서 이전 **확인** 기록 맨 위를 연다 (쓸 거리 찾기·실패·확인 중은 빼고). 시연 계정으로 사전 분석 ① → 자소서 탭 → `scripts/lib/demo/cover-letter.txt`(팀이 쓴 시연용 글) 내용을 붙여 "확인" → DONE. `deploy/preflight.sh`의 자소서 항목이 ✅가 된다.

### ⑤ 청중 초대 코드·노출 코드 취소·비밀번호

> 12-23부터 누구나 가입하므로 청중 코드는 만들지 않는다 (초대제를 다시 켰을 때만, 4-2절). 남은 코드 취소와 비밀번호 교체는 그대로 한다.

```bash
deploy/admin.sh invite list                              # 남은 참가자 코드(12/17 만료)·취소 여부
deploy/admin.sh invite revoke <참가자 코드 ID>             # 아직 살아 있거나 원문이 노출된 코드
deploy/admin.sh invite create "발표 청중" 50 <12/24까지 일수>   # 12/18에 만들면 6, 12/17이면 7 (spec 9절 ③: 1개·50명·12/24까지)
```

- 청중 코드 원문은 한 번만 보인다. 발표 자료·사람 메모(저장소 밖)에만 둔다. 리허설에는 쓰지 않고, 발표가 끝나면 `invite revoke`
- `DEMO_PASSWORD`를 새 값으로, `AUTH_*`를 발표 값으로(②) → `up -d` → `deploy/preflight.sh`가 ⚠️ 0
- GitHub 봇 토큰 만료(2027-01-09, 1절)가 발표 뒤인지 확인

### ⑥ 백업 → VM 밖 복사 → 복구 연습

```bash
deploy/backup.sh                                         # VM: ~/vibenote-backups/db-…sql.gz, uploads-…tar.gz
# 사람 PC (PowerShell 가능): 받을 때마다 새 날짜 폴더로 (이미 있는 폴더로 받으면 그 안에 vibenote-backups가 하나 더 생긴다)
gcloud compute scp --recurse waycode:~/vibenote-backups ./vibenote-backups-1218 --zone asia-northeast3-c --tunnel-through-iap
```

복구 연습(WP-2 AC30)은 ⑦의 시연 PC에서 이 실제 백업으로 한다. ③·④가 끝난 뒤(사전 분석이 들어간 상태)에 한 번 더 백업하고 **새 날짜 폴더**(예: `./vibenote-backups-1219`)로 복사한다. 복구할 때는 그 폴더의 가장 최근 `db-…`·`uploads-…`를 쓴다. crontab 매일 KST 04:30 백업이 돌고 있는지 `crontab -l`로 본다 (6절).

### ⑦ 시연 PC compose (대비 화면)

발표장 네트워크나 VM이 죽었을 때 장면 1·3~6을 이어 가는 화면이다. VM 백업을 복구해 사전 분석을 보여 주고, **LLM 키는 넣지 않는다**(현장 분석은 하지 않는다).

1. 시연 PC에 저장소 clone → `git switch develop`. Docker Desktop 실행
2. `deploy/.env`: `SITE_ADDRESS=localhost`, `IMAGE_TAG=<VM과 같은 태그>`, `LLM_PROVIDER=mock`, `ALLOW_MOCK_LLM=true`, `SAMPLE_ANALYSIS_IDS=<①>,<②>`, `AI_LIMITS_EXEMPT_USER_IDS`는 VM과 같게, `DEMO_PASSWORD`는 12자 이상 아무 값(공개 값 아님), 나머지(`DB_PASSWORD`·`MYSQL_ROOT_PASSWORD`·`JWT_SECRET`·`GITHUB_TOKEN`)는 아무 무작위 값 (2절)
3. `docker compose -f deploy/compose.yml pull` → `up -d` → 세 컨테이너 healthy
4. Git Bash에서 `deploy/restore.sh /c/Users/<사용자>/vibenote-backups-1219/db-….sql.gz /c/Users/<사용자>/vibenote-backups-1219/uploads-….tar.gz` (⑥에서 받은 폴더) → 확인(`y`). 끝에 backend를 다시 띄울 때 데모 계정 비밀번호가 이 PC의 `DEMO_PASSWORD`로 다시 설정된다
5. 시크릿 창으로 `https://localhost` → 시연 계정 로그인 → 사전 분석 ①·②, 팀 "스터디메이트", 장면 5 자소서 기록이 보이는지. `deploy/preflight.sh /c/Users/<사용자>/vibenote-backups-1219`를 돌리면 대비 화면이라 LLM(mock), `GEMINI_API_KEY 없음`, `AUTH_*`(기본값 10/5/60이면) 항목의 ⚠️는 정상이고, 나머지(컨테이너·태그·사전 분석·시연 계정·팀·자소서·백업)는 ✅여야 한다

결과는 PR② "최종 배포 기록"의 복구 연습 칸에 적는다.

### ⑧ AX-1이 늦게 들어올 때 (spec AC10)

- **12/19 안에 AX-1 머지**: AX-1이 들어간 develop으로 ①부터 다시 태그(예: `deploy-1219`)를 만들어 올리고 ③~⑦을 한 번에 한다
- **12/19 안에 안 됨**: 지금 develop으로 ③~⑦을 끝낸다. AX-1 머지 뒤(12/21 리허설 전) ① 새 태그로 다시 배포 → ③ 사전 분석 두 개와 ②의 실행 흐름을 **새로 만든다**(AX-1 결과는 새 분석에만 생긴다) → ④ 새 ①에서 자소서 확인 다시 → `SAMPLE_ANALYSIS_IDS`·`--fallback`·`--finale`를 새 ID로 → 옛 사전 분석은 비공개로 돌린다 → ⑥ 백업·복사 다시 → ⑦ 시연 PC 다시 복구 → `deploy/preflight.sh` ⚠️ 0
- AX-1 배포 방식(같이/따로)과 날짜는 PR② 기록과 로드맵에 남긴다

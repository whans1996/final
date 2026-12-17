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
- [ ] VM에 Docker Engine + compose 플러그인 설치, 저장소 clone 뒤 **`git switch develop`** (기본 브랜치 main에는 `deploy/`가 없다. 업데이트도 develop에서 `git pull`)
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
# 개발 PC: develop에 머지된 배포할 커밋에 태그를 달면 Actions가 이미지를 만든다 (또는 Actions 탭에서 "배포 이미지" 수동 실행)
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

**80·443을 처음부터 연 채로** 띄운다. Caddy가 Let's Encrypt 인증서를 받으려면 두 포트가 열려 있어야 하고, 가입은 초대 코드로만 되므로(4-2절) 남이 먼저 가입해 승격되는 일(R17)은 일어나지 않는다.

1. `deploy/.env`를 채우고 `pull` → `up -d` → 세 컨테이너 healthy, `https://<SITE_ADDRESS>` 인증서 확인
2. 운영자용 초대 코드 **1개(1회용)만** 만든다: `deploy/admin.sh invite create "운영자" 1 1`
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

분석·흐름 실행기 스레드는 `JOBS_EXECUTORS_ANALYSIS_THREADS`(기본 3)·`JOBS_EXECUTORS_FLOW_THREADS`(기본 4)로 바꾼다. 멈춘 작업 감시는 대기열에서 기다린 시간을 세지 않는다 (UC-1).

## 4-2. 가입 초대 코드 (WP-3, 7.8절 34)

배포 서버는 초대 코드로만 가입받는다 (`SIGNUP_INVITE_REQUIRED=false`면 기동 거부). 코드는 원문을 만들 때 한 번만 보이고 DB에는 해시만 남는다. 첫 운영자도 회원이 없을 때 가입해야 하므로 VM에서 CLI로 만든다:

```bash
deploy/admin.sh invite create "운영자" 1 1          # 이름표, 최대 사용 수(1~500), 유효 일수(1~30). 원문 코드를 한 번 출력한다
deploy/admin.sh invite list                         # 이름표·사용 수·만료·취소 여부 (원문 없음)
deploy/admin.sh invite revoke 3                     # 초대 코드 3 취소
```

관리자가 된 뒤에는 웹 **관리자 → 가입 초대**(`/admin/signup-invites`, O-1a AC13~AC15)에서 목록·만들기·취소를 한다. 원문 코드는 만든 직후 한 번만 보이고(복사 버튼) 화면을 떠나면 다시 볼 수 없다. API(`POST·GET /api/admin/signup-invites`, `DELETE /api/admin/signup-invites/{id}`, Swagger 관리자 태그)도 같다. 승격은 웹에 없다 (`admin.sh`만, 결정 ㉘). 시험 배포(O-1a) 참가자·발표 청중처럼 나눠 줄 대상마다 이름표를 달리 붙인다. 코드는 오늘 + 유효 일수 날짜의 23:59:59(KST)까지 쓴다.

## 5. 관리자 승격·한도 면제 (R17·A10)

배포 서버는 이메일로 승격하지 않는다 (`ADMIN_BOOTSTRAP_EMAIL`을 넣으면 기동 거부). 먼저 4-2의 초대 코드로 그 계정을 가입한 뒤 (첫 운영자는 3-1절 순서):

```bash
deploy/admin.sh show 3       # 회원 3의 id·닉네임·이메일·역할을 본다
deploy/admin.sh promote 3    # 확인(y) 뒤 ACTIVE 회원 3을 ADMIN으로
```

시연 계정 한도 면제는 회원 ID로 준다: `deploy/.env`의 `AI_LIMITS_EXEMPT_USER_IDS=3,7` → `up -d`. 숫자가 아닌 값이 있으면 기동하지 않는다.

비회원 샘플 체험(`/samples`, WP-4)은 시연 계정으로 샘플 저장소를 분석해 **공개**로 바꾼 뒤 그 분석 ID를 넣는다: `deploy/.env`의 `SAMPLE_ANALYSIS_IDS=12,15` → `up -d`. 적은 순서대로 보이고, 공개·완료가 아니거나 지운 분석은 빠진다. 숫자가 아닌 값이 있으면 기동하지 않는다.

## 6. 백업·복구 (A12·R8)

```bash
deploy/backup.sh                      # ~/vibenote-backups/db-날짜.sql.gz, uploads-날짜.tar.gz (최근 7개만 둔다)
deploy/restore.sh ~/vibenote-backups/db-20261213-043000.sql.gz ~/vibenote-backups/uploads-20261213-043000.tar.gz
```

- 하루 1회 crontab (`crontab -e`): `30 19 * * * /home/<사용자>/final/deploy/backup.sh >> /home/<사용자>/vibenote-backups/backup.log 2>&1`. **crontab은 VM 시계(UTC) 기준**이라 `30 19 * * *` = KST 다음 날 04:30이다 (`30 4`로 쓰면 KST 13:30에 돈다). 확인: `crontab -l`
- **VM 밖으로 복사한다** (VM 디스크가 사라지면 VM 안 백업도 사라진다). 둘 중 하나:
  - 사람 PC에서: `gcloud compute scp --recurse <VM이름>:~/vibenote-backups ./vibenote-backups --zone <영역>` (시연 전날·발표 전날은 반드시)
  - GCS 버킷: VM 서비스 계정에 버킷 쓰기 권한을 주고 crontab에 `gsutil -m rsync ~/vibenote-backups gs://<버킷>/vibenote-backups`를 더한다
- `restore.sh`는 `vibenote` DB를 **통째로 지우고** 백업으로 바꾼다 (백업 뒤 새 마이그레이션이 만든 테이블이 남으면 Flyway 기동이 실패하기 때문). 확인(`y`) 전에 지금 상태를 한 번 더 백업해 두면 안전하다. 같은 이미지(또는 더 새 이미지)로 띄운다: 새 이미지는 백업 뒤 마이그레이션을 다시 적용한다
- 복구 연습(AC30): 로컬 compose에서 `backup.sh` → `down -v` → `up -d` → `restore.sh` → 데이터가 돌아오는지 본다. 결과는 PR 본문 "배포 연습"에 적는다.

## 7. 함정 (12-10 시험 배포에서 겪은 것)

- **Windows PowerShell에서 SSH로 여러 줄 명령·stdin을 보내면** 줄바꿈(CRLF)·BOM·잘림이 생긴다. LF로 저장한 스크립트 파일을 `gcloud compute scp <파일> waycode:~ --zone asia-northeast3-c --tunnel-through-iap`로 올려 VM에서 `bash <파일>`로 실행하면 안정적이다
- **GitHub 토큰은 만들 때 한 번만 보인다.** 터미널 글자를 드래그해 복사하면 클립보드를 덮어써서 여러 번 실패했다 → 토큰 화면의 복사 버튼으로 받아 바로 `deploy/.env`에 붙인다
- **crontab은 UTC다** (6절). KST 04:30 = UTC 19:30 (전날)
- clone 기본 브랜치 main에는 `deploy/`가 없다 → `git switch develop` (1절)

## 8. 남은 일 (사람, 체크리스트)

- [ ] (12-14부터 OpenAI 키로) 3-2절 순서로 mock 해제 → 샘플 분석 → `SAMPLE_ANALYSIS_IDS` (O-1a AC4). 분석 1회 시간·GMS 호출 수·`docker stats` 메모리 최대, 1,000파일 이상 저장소 코드 질문 응답 시간을 잰다 (AC12)
- [ ] NCS 동기화를 쓸 거면 `DATA_GO_KR_SERVICE_KEY`를 넣고 관리자 동기화 시간·쪽 수를 한 번 잰다 (전체 마감 `ncs.total-timeout` 기본 100초, 넘거나 남은 시간이 한 쪽 상한(연결 5초 + 읽기 30초)보다 짧으면 저장 없이 502 `NCS_002`. 모자라면 실측 × 1.5로 올리고, 100초를 넘기면 FE `NCS_SYNC_TIMEOUT_MS`(120초)도 마감보다 길게 같이 늘린다, #327)
- [ ] 발표 전: `DEMO_PASSWORD` 교체, **노출된 초대 코드 취소**(관리자 → 가입 초대), 봇 토큰 만료(2027-01-09) 확인, 발표 청중 코드는 O-1b에서 만든다
- [ ] 시연·발표 전날: 백업을 사람 PC로 복사(6절)하고 복구 연습(WP-2 AC30)
- [ ] Gemini 예산 알림 (GCP 예산과 결제 계정이 다르면)
- [ ] 12월 비용 약 2만 원의 원인 확인 (VM 월 약 $35 예상과 대조, 예산 알림 월 7만 원)

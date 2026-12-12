# WP-2 배포 기반 (운영 항목 뺌)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #384) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-2 (로드맵 트랙 `5 확장`, 12/05~12/05. 계획 12/06에서 하루 당김) |
| 우선순위 | **전부 필수, PR 1개** (12-05 사용자 결정, 1.1절): A9·R23·R2·R15·R26·R20 · R16 · R17(A10) · A4 · A7 · R24 · N3 · N5 · N8(#293) · P3 · A12(R8) |
| 영역 오너 | A 김동환 (공통 파일 `SecurityConfig`·`ProdProfileGuard`·`application*.yml`·`ErrorCode`·`build.gradle`·`R__seed_demo_data.sql`·`data/demo/README.md`, B 영역과 겹치는 `auth`·`user`(`AdminBootstrap`·`UserWithdrawalService`)를 고치므로 PR에서 @JoonseobKim 멘션) |
| 관련 필수 요구사항 | 배포, 보안·권한 |
| 의존 spec | WP-1(prod 프로필·`ProdProfileGuard`), F-00(LlmClient·사용량 로그), F-28a(AI 하루 한도·사용량 API), F-00b(관리자 부트스트랩), DS-09(데모 데이터), P-1b(`content_hash`), F-07·I-1a·I-2(흐름·면접 질문·소개 자료 다시 시도), I-1b·L-1a(답 피드백·퀴즈 재생성 실행기) |
| 관련 이슈 | #358 (WP-2 본 이슈), #293 (N8 파일 원문 해시 공유 저장, WP-5 D5에서 이 spec으로 당김). 구현 PR에 `Closes #358`, `Closes #293` |
| 승인 | 김동환 2026-12-05 |

## 1. 목적

12/12 시험 배포(O-1a, 12-09 12/10로 당김)부터 12/24 발표까지 GCP VM 한 대가 공개 주소(DuckDNS)로 **계속** 열린다 (기획서 7.8절 5·6·34). 배포는 하되 운영은 하지 않으므로(33) 사람이 지켜보지 않아도 다음이 성립해야 한다.

- **띄울 수 있다**: 이미지 하나·compose 하나로 VM과 시연 PC에서 같은 화면을 띄운다 (A9, 결정 17). 4GB VM에서 빌드하지 않는다 (R15).
- **새지 않는다**: 프록시가 업로드·새로고침·큰 ZIP·보안 헤더를 처리하고(R23), 80·443 밖은 열리지 않으며(R2), `.env`가 이미지에 들어가지 않고 필수 값이 빠지면 기동하지 않는다 (R26·R20).
- **뺏기지 않는다**: 공개 비밀번호 데모 계정(R16)과 이메일 문자열 승격·면제(R17)로 관리자·한도 면제 계정을 남이 얻지 못한다. 로그인·가입 무차별 대입을 막는다 (A4).
- **돈이 새지 않는다**: 서비스 전체 하루 LLM 상한과 비상 스위치(A7), 다시 시도 상한(R24), 한도 차감 규칙 표시(P3).
- **멈추지 않는다**: 멈춘 작업을 감시하고(N3), 짧은 작업이 긴 작업 뒤에 막히지 않고(N5), 같은 파일 원문을 한 번만 저장하고(N8), DB를 VM 밖으로 백업·복구한다 (A12·R8).

정본 근거: 기획서 7.8절 결정 5·6·17·24·25·26·28·33·34·35, `docs/점검/2026-12-04-확장계획.md` 1.5절(배포 계획)·1.8절(사람 준비)·1.11절 R2·R8·R10·R15·R16·R17·R20·R23·R24·R26, 2부 A4·A7·A9·A10·A12·N3·N5·N8·P3, 이슈 #358·#293.

### 1.1 12-05 사용자 결정 (`/spec WP-2`)

| # | 주제 | 결정 |
|---|---|---|
| ① | 배포 서버의 데모 계정 (R16) | **prod + demo를 함께 켠다.** 시연 장면 6(팀·대시보드)이 demo 시드를 쓴다. 대신 기동할 때 데모 회원 8명의 비밀번호를 환경변수 `DEMO_PASSWORD`로 다시 설정하고, 값이 없거나 공개 비밀번호면 기동을 거부한다. 데모 계정은 탈퇴할 수 없다 (점검 문서 R16의 "prod와 demo를 함께 켜면 기동 거부" 대신) |
| ② | A7 비상 스위치 | **환경변수 `LLM_DISABLED` + 재시작** (`docker compose up -d`). 관리자 API·화면은 만들지 않는다 |
| ③ | 이미지 빌드 (R15) | **GitHub Actions로 빌드해 GHCR에 올리고 VM·시연 PC는 pull만** 한다. 트리거는 `deploy-*` 태그 push와 수동 실행 |
| ④ | 범위·PR | **전부 필수, PR 1개.** N8(해시 중복 제거, #293)도 이 PR에서 하고 WP-5에서 D5를 뺀다 |
| ⑤ | nginx vs Caddy (7.8절 6에서 미룬 것) | **Caddy 하나로 합친다** (추천안, 질문 없이 정함): Caddy가 FE 빌드 결과를 서빙하고 `/api`·`/uploads`를 BE로 보내며 TLS를 받는다. 컨테이너가 하나 줄고 설정이 한 파일이다 |

### 1.2 일정 위험

로드맵은 12/06 하루다. 항목이 많아 12/07까지 갈 수 있다. 12/06 A→A·B 넘겨주기(배포 프로필·compose·Caddy)는 **PR이 열리고 compose 로컬 기동(AC2)이 확인되면** 이 브랜치 기준으로 B에게 알리고, 머지가 늦어지면 `/pr-review` 완료 표시 커밋에서 로드맵 WP-2 끝 날짜와 넘겨주는 시점, 뒤 항목(WP-4 레인은 독립)을 실제 날짜로 고친다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다. 하네스(배포 파일) 검사는 `scripts/test/deploy.test.mjs`의 `test('AC3 ...')`.

### 2.1 배포 구성 (A9·R23·R2·R15·R26·R20)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 저장소에 | 배포 파일을 보면 | `backend/Dockerfile`(다단계: JDK 21로 `bootJar` → JRE 21 실행, root가 아닌 사용자, `-XX:MaxRAMPercentage`), `frontend/Dockerfile`(Node 24로 `npm ci && npm run build` → `caddy:2` 이미지에 `dist`와 `deploy/Caddyfile`), `deploy/compose.yml`(`mysql:8.4`·`backend`·`web` 3개, 볼륨 `mysql-data`·`uploads`·`caddy-data`), `deploy/.env.example`(키 이름과 설명만, 값 없음), `deploy/README.md`(배포·승격·백업·복구 절차)가 있다 |
| AC2 | 개발 PC에서 `deploy/.env`(사람이 만듦, gitignore)와 `SITE_ADDRESS=localhost`로 | `docker compose -f deploy/compose.yml up -d --build`를 하면 | 세 컨테이너가 healthy가 되고 `https://localhost`(Caddy `tls internal`)에서 랜딩·로그인·분석 상세·`/concepts`를 새로고침해도 화면이 뜬다 (SPA fallback). 콘솔에 CSP 위반이 없다 (ui-verifier, PR에 결과 기록) |
| AC3 | `deploy/compose.yml`을 | 검사하면 | `ports:`가 있는 서비스는 `web` 하나이고 80·443만 연다. `mysql`·`backend`에는 `ports:`가 없다 (R2) |
| AC4 | `deploy/Caddyfile`을 | 검사하면 | `/api/*`·`/uploads/*`를 `backend:8080`으로 보내고, 그 밖의 경로는 `try_files {path} /index.html`로 SPA를 서빙하고, 요청 본문 상한이 13MB 이상이고(ZIP 10MB·요청 12MB, R23), 프록시가 BE 응답을 400초 이상 기다리고(N1 추천 최대 360초가 WP-4에서 줄기 전까지), `/actuator/*`는 밖에서 404다 |
| AC5 | `deploy/Caddyfile`의 보안 헤더를 | 검사하면 | `Content-Security-Policy`(`default-src 'self'`, `script-src 'self' 'sha256-…'`, `object-src 'none'`, `base-uri 'self'`, `frame-ancestors 'none'`, `form-action 'self'`), `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: strict-origin-when-cross-origin`, `Strict-Transport-Security`가 있고, `script-src`의 해시가 **`frontend/index.html` 인라인 테마 스크립트의 실제 sha256과 같다** (스크립트를 고치면 이 테스트가 실패해 해시를 같이 고치게 한다) |
| AC6 | compose로 띄운 서버에 (AC2) | `curl -sI https://localhost/` 와 `/api/concepts`를 보면 | AC5의 헤더가 HTML·API 응답에 **각각 한 번씩만** 있다 (BE Spring Security 헤더와 겹치지 않음). 10MB ZIP 분석 요청이 413 없이 접수된다. `https://localhost/actuator/health`는 404다 (PR에 결과 기록) |
| AC7 | prod 프로필에서 | 프록시가 `X-Forwarded-For: 203.0.113.7`·`X-Forwarded-Proto: https`를 붙여 보낸 요청은 | `server.forward-headers-strategy: native`로 `request.getRemoteAddr()`가 `203.0.113.7`, `isSecure()`가 true다 (내부 프록시 주소에서 온 경우만 믿는다, Tomcat 기본 internal-proxies) |
| AC8 | `backend/.dockerignore`·`frontend/.dockerignore`가 | 검사하면 | `.env`, `**/.env`, `*.env`, `build/`, `uploads/`, `node_modules/`, `dist/`가 들어 있다. backend 이미지 작업 폴더에서 `../.env`·`~/.vibenote/.env`가 없는 경로가 되도록 `WORKDIR`·`HOME`을 정한다 (R26) |
| AC9 | prod 프로필로 기동할 때 | 다음 중 하나라도 맞으면 | `ProdProfileGuard`가 키 이름만 넣은 메시지로 기동을 거부한다 (기존 WP-1 4개에 더함): `DB_PASSWORD` 빔, `GITHUB_TOKEN` 빔 (R20), `llm.provider`가 `mock`인데 `app.deploy.allow-mock-llm`이 true가 아님 (로컬 compose 연습용 예외), `llm.provider=gms`인데 `GMS_API_KEY` 빔, `ADMIN_BOOTSTRAP_EMAIL`이 설정됨 (R17, AC14), `AI_LIMITS_EXEMPT_EMAILS`가 설정됨 (옛 키, AC15) |
| AC10 | 이미지 빌드 워크플로 `.github/workflows/images.yml`이 | `deploy-*` 태그 push나 수동 실행으로 돌면 | backend·web 이미지를 `ghcr.io/<owner>/vibenote-backend:<태그>`·`vibenote-web:<태그>`와 `latest`로 올린다 (권한 `packages: write`, 비밀값 추가 없음). `deploy/compose.yml`은 `image:`로 이 이름을 쓰고 `build:`도 있어 로컬에서는 `--build`로 직접 만든다 (R15). 기존 CI 필수 5개는 바꾸지 않는다 |
| AC11 | backend에 | `spring-boot-starter-actuator`를 더하면 | `health`만 노출되고(`management.endpoints.web.exposure.include: health`, 상세 `never`), compose healthcheck가 컨테이너 안에서 `/actuator/health`를 본다. 다른 actuator 경로는 401·404다. `SecurityConfig`는 `/actuator/health`만 공개한다 |

### 2.2 계정·권한 (R16·R17·A10·A4)

| ID | Given | When | Then |
|---|---|---|---|
| AC12 | prod와 demo를 함께 켜고 | `DEMO_PASSWORD`가 비었거나 12자 미만이거나 공개 비밀번호 `VibeDemo2026!`와 같으면 | 기동을 거부한다 (키 이름만, 값 없음) |
| AC13 | prod·demo와 올바른 `DEMO_PASSWORD`로 기동하면 | Flyway 시드 뒤 | 데모 회원 8명(`app.demo.emails`, `application-demo.yml`)의 `password_hash`가 `DEMO_PASSWORD`의 BCrypt로 바뀐다. 공개 비밀번호로는 로그인되지 않고(`AUTH_001`) `DEMO_PASSWORD`로는 된다. demo만 켠 로컬은 지금처럼 공개 비밀번호를 그대로 둔다 |
| AC14 | demo 프로필이 켜져 있고 | 데모 회원이 `DELETE /api/users/me`를 하면 | 403 `USER_003`("시연 계정은 탈퇴할 수 없습니다.")이고 상태가 바뀌지 않는다. 데모가 아닌 회원은 지금처럼 탈퇴된다 |
| AC15 | 관리자 승격 (R17·A10) | prod 프로필이면 | `AdminBootstrap`이 아무것도 하지 않는다 (AC9로 값도 거부). 승격은 `deploy/admin.sh promote <회원ID>`가 **숫자 ID만** 받아 대상 회원의 id·닉네임·이메일·현재 역할을 먼저 보여 주고 확인(`y`) 뒤 `ACTIVE` 회원 하나만 `ADMIN`으로 바꾼다 (숫자가 아니면 SQL을 실행하지 않음). 기동할 때 자동 승격은 없다. local 프로필의 이메일 부트스트랩은 개발용으로 남는다 |
| AC16 | 한도 면제 (R17) | `AI_LIMITS_EXEMPT_USER_IDS=3,7`이면 | 회원 ID 3·7만 종류별 한도가 `exempt-limit`이다. 같은 이메일 문자열을 가진 다른 회원·이메일 설정은 면제되지 않는다 (`ai-limits.exempt-emails` 삭제). 숫자가 아닌 값이 섞이면 기동 실패 |
| AC17 | 같은 IP에서 (A4) | `POST /api/auth/login`을 1분 안에 11번 보내면 | 11번째는 429 `COMMON_429`와 `Retry-After`(초) 헤더다. 다른 IP는 영향받지 않는다. 한도는 경로별 설정값: login 10/분, signup 5/10분, refresh 60/분, logout 60/분 (`rate-limit.auth.*`). 시간이 지나면(`Clock`) 다시 된다 |
| AC18 | A4 대상 밖 경로는 | 같은 IP에서 많이 보내도 | 제한하지 않는다 (`/api/auth/*`만, 결정 35). 메모리 기반 고정 창이고 오래된 IP 항목은 정리되어 표가 무한히 커지지 않는다 (IP 1만 개 상한) |

### 2.3 LLM 비용 (A7·R24·P3)

| ID | Given | When | Then |
|---|---|---|---|
| AC19 | `LLM_DISABLED=true`로 기동하면 | 어떤 단계든 LLM을 부를 때 | 공급자를 부르지 않고 `LlmUnavailableException`(→ 단계 FAILED `LLM_503`)이 되고 사용량 로그에 남지 않는다. FAILED는 회원 한도에서 빠진다 (지금 규칙) |
| AC20 | 오늘(KST) `llm_usage_logs`의 유료 공급자(`gms`·`gemini`) 행 수가 `llm.budget.daily-calls`(기본 1500, `LLM_DAILY_CALL_LIMIT`) 이상이면 | 다음 LLM 호출은 | 공급자를 부르지 않고 AC19와 같이 실패한다. 자정(KST)이 지나면 다시 된다. 성공·실패 행을 모두 센다 (실패가 빨리 반복되는 경우도 막는다). 동시 호출로 몇 건 넘을 수 있다 (실행기 스레드 수만큼, 문서에 적음) |
| AC21 | AC19·AC20 상태에서 | 회원이 분석·파일 설명·면접 답 피드백을 요청하면 | 접수 단계에서 503 `LLM_001`("AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.")로 거절하고 행을 만들지 않는다 (`AiUsageService.checkAvailable` 앞). WP-2b(#383)에서 실행 흐름·면접 질문·소개 자료의 FAILED 다시 시도에도 넓혔다 (8절) |
| AC22 | `GET /api/users/me/ai-usage`가 | AC19·AC20 상태면 | 응답 `aiAvailable: false`, 아니면 true다 (새 필드) |
| AC23 | 실행 흐름·면접 질문·소개 자료가 FAILED일 때 (R24) | 같은 항목을 다시 시도하면 | 항목마다 FAILED 다시 시도가 3번(`analysis.flow.max-retries`·`interview.max-retries`·`pitch.max-retries`)까지 되고, 4번째는 429 `ANALYSIS_019`·`INTERVIEW_003`·`PITCH_002`다. DONE 다시 만들기 횟수(기존)와 따로 센다 |
| AC24 | 분석 요청 화면, 파일 설명 요청, 수준 전환, 면접 답 피드백에서 (P3) | 한도를 보이는 곳에 | "남은 n회 · 실패하거나 서버 오류면 차감하지 않아요" 한 줄을 같은 문구로 보인다. `aiAvailable=false`면 요청 버튼을 끄고 "AI 기능을 잠시 멈췄어요"를 보인다 |

### 2.4 작업 안정성 (N3·N5·N8·A12)

| ID | Given | When | Then |
|---|---|---|---|
| AC25 | 진행 중인 분석의 `updated_at`이 `jobs.stuck.analysis`(기본 30분)보다 오래되었으면 (N3) | 감시 작업(`jobs.stuck.cron`, 기본 5분마다, `-`면 끔)이 돌면 | 그 분석을 FAILED·`ANALYSIS_500`·"작업이 너무 오래 걸려 중단했습니다. 다시 요청해 주세요."로 바꾼다. 실행 흐름·면접 질문·소개 자료·면접 답 피드백·수준 전환 중 `updated_at`(또는 시작 시각)이 있는 것은 `jobs.stuck.task`(기본 15분)로 같이 정리한다. 기동 때 복구(`AnalysisRecovery`)는 그대로다 |
| AC26 | 감시가 FAILED로 바꾼 뒤 | 그 작업 스레드가 늦게 끝나 결과를 저장하려 하면 | 상태가 아직 진행 중일 때만 쓰는 조건부 갱신이라 0행이 되어 FAILED가 유지된다 (분석·흐름에서 테스트로 확인). (12-12 #386) 그 사이 사용자가 다시 시도해 같은 행이 다시 PENDING이어도, 흐름·면접 질문·소개 자료·답 피드백·파일 설명은 실행 번호(`attempt`·`explain_attempt`, V66)가 시작 때 값과 같을 때만 저장해 옛 스레드의 늦은 결과·실패는 0행이다 (`StuckJobWatchdogTest#이슈386_*`) |
| AC27 | 면접 답 피드백과 퀴즈 재생성은 (N5) | 접수되면 | 새 실행기 `quickExecutor`(core 2, max 2, queue 20)에서 돈다. 흐름 실행기가 긴 작업 2개로 차 있어도 피드백이 기다리지 않는다. 큐가 차면 지금처럼 그 항목만 FAILED |
| AC28 | 분석이 파일을 저장할 때 (N8) | 같은 원문(키 가림 뒤)이 이미 있으면 | 원문은 `file_blobs(hash PK, content)`에 한 번만 있고 `analysis_files`는 `content_hash`로 참조한다 (FK). 기존 행은 V36이 옮기고, 파일 조회·면접 근거·구조 그래프·버전 비교·수준 설명 등 원문을 읽는 응답이 바뀌기 전과 같다 (기존 테스트 통과 + 같은 내용 2개 분석 → blob 1행) |
| AC29 | 분석을 삭제(soft delete)해 | 어떤 `analysis_files`도 참조하지 않는 blob이 생기면 | 같은 트랜잭션에서 그 blob을 지운다. 다른 분석이 참조하는 blob은 남는다 (결정 26 "원문은 분석이 있는 동안 유지") |
| AC30 | VM에서 (A12·R8) | `deploy/backup.sh`를 실행하면 | `mysqldump --single-transaction` 결과와 `uploads` 볼륨을 날짜 이름 `.gz`로 백업 폴더에 남기고 최근 7개만 둔다. `deploy/README.md`에 하루 1회 crontab 줄, VM 밖 복사(사람 PC로 `gcloud compute scp` 또는 GCS 버킷), `deploy/restore.sh <파일>` 복구 절차가 있다. **로컬 compose에서 백업 → `down -v` → `up` → 복구 → 데이터가 돌아옴을 한 번 해 보고 PR에 기록한다** |

> 리뷰 때 바꿈 (12-05 `/pr-review`): ① AC17 요청 한도는 디코딩한 경로(`UrlPathHelper`)로 판정한다 (`/api/auth/%6Cogin` 우회) ② compose는 `SPRING_PROFILES_INCLUDE: prod`로 prod를 늘 켜고, backend에는 `env_file` 대신 쓰는 키만 넘긴다 (`MYSQL_ROOT_PASSWORD` 안 받음) ③ 로그인·가입 한도는 `AUTH_LOGIN_LIMIT`·`AUTH_SIGNUP_LIMIT`로 바꿀 수 있다 (발표장 NAT) ④ 백업은 `--add-drop-database`·임시 이름 뒤 이름 바꾸기, 복구는 DB를 통째로 지우고 넣는다 ⑤ 이미지 `latest`는 `deploy-*` 태그로만 옮긴다 ⑥ 원문 blob은 해시 순으로 넣어 공유 원문의 잠금 순서를 맞춘다.

> 구현 때 바꿈 (AC25): 수준 전환은 진행 시각 열이 없고 요청 시각(`requested_at`)부터 재며, 파일 여러 개를 차례로 만드는 긴 작업이라 `jobs.stuck.task`(15분) 대신 분석과 같은 `jobs.stuck.analysis`(30분)를 쓴다. 감시는 재시작 복구와 같은 SQL에 선택 조건 `before`를 더해 쓴다.

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다. 새 엔드포인트는 없다. Swagger Tag는 기존 그대로.

### `GET /api/users/me/ai-usage` (기존, F-28a) — 필드 추가

- 권한: 로그인 필요
- 응답 `200`

```json
{
  "date": "2026-12-12",
  "resetsAt": "2026-12-13T00:00:00+09:00",
  "aiAvailable": true,
  "items": [
    { "kind": "ANALYSIS", "limit": 5, "used": 1, "remaining": 4 },
    { "kind": "INTERVIEW_FEEDBACK", "limit": 10, "used": 0, "remaining": 10 },
    { "kind": "FILE_EXPLANATION", "limit": 20, "used": 2, "remaining": 18 }
  ]
}
```

### 새·바뀐 에러 코드 (`docs/conventions.md` 표에도 추가)

| 상태 | 코드 | 언제 |
|---|---|---|
| 429 | COMMON_429 | `/api/auth/*` 같은 IP 요청 한도 초과 (AC17). `Retry-After` 헤더 |
| 403 | USER_003 | 데모 계정 탈퇴 (AC14) |
| 503 | LLM_001 | 비상 스위치·서비스 전체 하루 상한으로 AI 접수 거절 (AC21. WP-2b: 흐름·면접 질문·소개 자료 FAILED 다시 시도 포함, #383. 12-11 #458: 새 실행 흐름도 거절) |
| 429 | ANALYSIS_019 | 실행 흐름 FAILED 다시 시도 3회 소진 (AC23) |
| 429 | INTERVIEW_003 | 면접 질문 FAILED 다시 시도 3회 소진 (AC23) |
| 429 | PITCH_002 | 소개 자료 FAILED 다시 시도 3회 소진 (AC23) |

예: `429 {"code":"COMMON_429","message":"요청이 너무 많습니다. 60초 뒤 다시 시도해 주세요.","details":null}`

## 4. DB 변경

- Flyway (구현 때 두 파일로 나눔: 다시 시도 횟수는 AC23과, 원문 공유 저장은 AC28과 함께 커밋해 각 커밋이 초록이게 한다)
  - `V36__job_retry_counts.sql`: 아래 `retry_count` 3개
  - `V37__file_blobs.sql`: 아래 `file_blobs`와 `analysis_files` 변경
  - `file_blobs (hash CHAR(64) PK, content MEDIUMTEXT NOT NULL, created_at DATETIME NOT NULL)`
  - 기존 `analysis_files`의 원문을 `INSERT IGNORE INTO file_blobs SELECT content_hash, content …`로 옮긴다
  - `analysis_files.content_hash`를 생성 열(`SHA2(content,256) STORED`, V20)에서 일반 `CHAR(64) NOT NULL` 열로 바꾸고 `content`를 지운 뒤 `fk_analysis_files_blob → file_blobs(hash)` (RESTRICT)를 단다. 해시는 앱이 키 가림 뒤 원문으로 계산한다 (V20과 같은 SHA-256 hex)
  - `analysis_flows.retry_count`, `analysis_interviews.retry_count`, `analysis_pitches.retry_count` (`INT NOT NULL DEFAULT 0`, AC23)
- 사용 테이블: `analysis_files`, `file_blobs`, `analyses`, `analysis_flows`, `analysis_interviews`, `analysis_pitches`, `interview_answers`(피드백), `analysis_level_runs`, `llm_usage_logs`(`idx_llm_usage_logs_created`), `users`
- 산출물 03 ERD·`Schema.sql`에 `file_blobs`와 바뀐 열을 반영한다

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | 분석 요청 화면, 분석 워크스페이스의 파일 설명 요청·수준 전환, 면접 탭 답 피드백 (기존 화면) |
| 컴포넌트 | 한도 문구 한 줄은 새로 만들지 않고 기존 `components/usage/AiRemainingNote.vue`(F-28a)를 넓힌다 (구현 때 바꿈: 같은 역할의 컴포넌트·store가 이미 있다). 문구는 `utils/aiUsageText.js`(`NO_CHARGE_NOTE`·`PAUSED_NOTE`), 버튼 끄기는 store `isBlocked(kind)`(다 썼거나 `aiAvailable=false`). `FileExplainRequest.vue`·`LevelSwitcher.vue`·`InterviewAnswerBox.vue`·분석 요청·다시 분석이 쓰고, 접수가 503 `LLM_001`이면 사용량을 다시 부른다 |
| store | `stores/aiUsage.js`에 `isPaused()`·`isBlocked(kind)` |
| API 함수 | `src/api/aiUsage.js`의 기존 함수 (응답에 `aiAvailable`) |
| 상태별 UI | 남은 횟수 있음 / 0회(기존 문구) / `aiAvailable=false`(버튼 끔 + 문구) |
| 빌드 | `index.html` 인라인 스크립트를 바꾸면 Caddyfile CSP 해시를 같이 고친다 (AC5 테스트가 알림). `frontend/CLAUDE.md`에 한 줄 |

## 6. LLM (AI 기능만)

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | 전 단계 공통 가드 (단계·프롬프트 변경 없음) |
| 구현 | `LlmConfig`가 만든 클라이언트를 가장 바깥에서 `GuardedLlmClient`(새, `llm`)로 감싼다: `LlmBudget.available()`(① `llm.disabled` ② 오늘 유료 공급자 행 수 < `llm.budget.daily-calls`, 집계는 새 `LlmBudgetMapper`)이 아니면 공급자를 부르지 않고 `BusinessException(LLM_503)`(폴백까지 실패했을 때와 같은 예외라 호출자가 지금처럼 단계를 FAILED·`LLM_503`으로 둔다. 구현 때 `LlmUnavailableException`에서 바꿈: 그 예외는 Fallback 안쪽 계약이다). 사용량 로그는 기존 `UsageLoggingLlmClient`가 남기고 가드가 막은 호출은 남기지 않는다. AC21 접수 거절도 같은 `LlmBudget`을 `AiUsageService.checkAvailable` 맨 앞에서 본다 |
| Mock | mock 공급자 행은 세지 않으므로 테스트·로컬은 상한에 걸리지 않는다. 테스트는 상한을 작게 두고 `gms` 행을 직접 넣어 확인 |
| 설정 | `llm.disabled: ${LLM_DISABLED:false}`, `llm.budget.daily-calls: ${LLM_DAILY_CALL_LIMIT:1500}` (분석 1회 약 10~15호출 → 약 100회분. O-1a에서 실측 뒤 조정) |

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC3·AC4·AC5·AC8·AC10 | `scripts/test/deploy.test.mjs` | node:test (compose·Caddyfile·dockerignore·워크플로 파일 검사, index.html 스크립트 sha256 대조) |
| AC2·AC6·AC30 | 로컬 compose 연습 (사람 확인 + ui-verifier), PR 본문 "배포 연습" 절 | 수동 |
| AC7 | `ForwardedHeadersTest` (`@SpringBootTest(webEnvironment=RANDOM_PORT)`, prod 가드 우회 프로필) | 실제 HTTP 통합 |
| AC9·AC12 | `ProdProfileGuardTest` (기존에 추가) | 단위 |
| AC11 | `ActuatorExposureTest` | MockMvc 통합 |
| AC13·AC14 | `DemoAccountGuardTest`, `UserWithdrawalDemoTest` (`demo` 프로필, `DemoDataTest` 방식) | 통합 |
| AC15 | `AdminBootstrapTest#AC15_prod면_승격하지_않는다`, `deploy.test.mjs`(admin.sh 숫자 검사) | 단위·node:test |
| AC16 | `AiUsageServiceTest#AC16_…` | 통합 |
| AC17·AC18 | `AuthRateLimitFilterTest` | MockMvc 통합 + 단위(Clock) |
| AC19·AC20 | `GuardedLlmClientTest` | 통합 (실제 DB 행 수) |
| AC21·AC22 | `AnalysisControllerTest`·`AiUsageControllerTest`에 AC 메서드 추가 | MockMvc 통합 |
| AC23 | `FlowControllerTest`·`InterviewControllerTest`·`PitchControllerTest` | MockMvc 통합 |
| AC24 | `AiUsageNote.spec.js`, 기존 컴포넌트 spec에 문구·비활성 확인 | Vitest |
| AC25·AC26 | `StuckJobWatchdogTest` (늦은 저장 AC26도 같은 클래스, 구현 때 합침) | 통합 |
| AC27 | `QuickExecutorConfigTest`(실행기 이름·주입 대상) | 통합 |
| AC28·AC29 | `FileBlobMapperTest`, 기존 파일 조회·면접 근거·버전 비교 테스트 | Mapper·통합 |

## 8. 범위 밖

- **VM·네트워크 준비** (사람, 점검 문서 1.8절): GCP 계정·e2-medium·고정 IP·방화벽 80·443만·SSH 키 인증과 IP 제한(R2), DuckDNS 이름, 봇 계정 fine-grained 토큰(R20), GHCR 패키지 공개 설정 또는 VM `docker login`. `deploy/README.md`에 체크리스트로만 적는다. 실제 배포·실측은 **O-1a**(12/12~13)
- 가입 초대 코드(WP-3), Refresh 토큰 재사용 감지(R25, WP-3), 추천 한도·360초(N1·R18, WP-4)
- 운영용 항목 (결정 35): Sentry·업타임 감시, 정리 cron(A13·N10), K6 DB 작업 큐, R19 회원별 동시 상한, 메일, A8 자체 키. A4는 `/api/auth/*`만 (R10의 분석 요청·공개 조회·비밀 링크 제한은 하지 않는다. 분석은 하루 한도가 있고 초대제다)
- 비상 스위치 관리자 API·화면 (결정 ②), GMS 장애 때 Gemini로 넘기는 폴백 (결정 25·35, VM에는 Ollama가 없어 GMS 실패는 바로 `LLM_503`)
- 진행 시각 열이 없는 퀴즈 재생성(`quiz_status`)의 감시: 기동 때 복구만 그대로 둔다 (구현 때 고침: 요청 시 파일 설명은 시작 시각 `explain_requested_at`이 있어 AC25대로 `jobs.stuck.task`로 감시한다)
- #340 `Content-Disposition` 노출 헤더: Caddy로 같은 출처라 필요 없을 것으로 보며 O-1a에서 확인한다
- WP-2 머지 시점(PR #384)에는 비상 스위치·하루 상한 중 실행 흐름·면접 질문·소개 자료의 FAILED 다시 시도(AC23)가 접수되어 횟수가 줄고 곧바로 `LLM_503`이 됐다 (AC21은 분석·파일 설명·면접 답 피드백만 막는다). 12-05 사용자 결정(#383 ①): 이 세 다시 시도 접수에도 503 `LLM_001`(행·횟수 그대로)과 FE 버튼 끄기를 후속 항목 **WP-2b**(12/06, 로드맵)에서 더한다. 그때까지는 알려진 한계였다 (`/pr-review` reviewer 지적). → **WP-2b에서 반영**: `FlowService`·`InterviewService`·`PitchService`의 FAILED 다시 시도 접수가 `LlmBudget`을 보고 503 `LLM_001`(흐름은 다시 시도가 섞인 요청 전체), FE `AnalysisFlowCard`·`InterviewTab`·`PitchTab`의 다시 만들기는 `aiUsage.isPaused()`면 끄고 `PAUSED_NOTE` (#383)

## 9. 결정 필요

- 없음 (12-05 결정 1.1절)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/WP-2-deploy-base`
- [x] Flyway 마이그레이션: `V36__job_retry_counts.sql`, `V37__file_blobs.sql`
- [x] AC별 테스트: AC1·AC3~AC5·AC7~AC29 (AC2·AC6·AC30은 로컬 compose 연습)
- [x] BE 구현 (green): 가드·데모·승격·면제·A4·A7·R24·actuator·forward headers·N3·N5·N8
- [x] 배포 파일: Dockerfile 2개·compose·Caddyfile·dockerignore·`.env.example`·워크플로·admin/backup/restore 스크립트·README
- [x] FE 구현 (green): `AiRemainingNote`·store `isBlocked` (AC24)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] 로컬 compose 연습 (AC2·AC6·AC30) + ui-verifier (12-05, 리뷰 반영 뒤 프로필·복구 다시 확인)
- [x] contract-checker 통과 (LevelSwitcher 멈춤 문구 `61de3fb`, resetsAt 감시 키 `d5877db`)
- [x] reviewer 지적 사항 반영 (반드시 수정: 인코딩 경로 요청 한도 우회 `49b9307`. 권장은 PR 본문, #383)
- [x] 문서: `docs/conventions.md` 에러 코드, `data/demo/README.md`(DEMO_PASSWORD·탈퇴 막힘), `backend/CLAUDE.md`·`frontend/CLAUDE.md`, 기획서 7.6절 `AI_LIMITS_EXEMPT_EMAILS` 언급, 산출물 03 ERD·`Schema.sql`, `docs/환경설정.md`(compose 연습)
- [x] PR CI 초록 (PR #384, Codex ✅ `86fc439` P2 1건 → #386)
- [x] 상태 DONE (PR #384)

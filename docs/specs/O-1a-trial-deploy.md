# O-1a 시험 배포

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #450) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | O-1a (로드맵 트랙 1, 12/10~12/11) |
| 우선순위 | T0 (배포는 12/14 동결 대상 밖) |
| 영역 오너 | A 김동환 |
| 관련 필수 요구사항 | 배포 (기획서 7.8절 5·6·28·34·35, 결정로그 12-04 ㉘·㉞) |
| 의존 spec | WP-2 배포 기반(`docs/specs/WP-2-deploy-base.md`), WP-3 초대 코드, WP-11 코드 Q&A |
| 관련 이슈 | #340, #391, #446, #443, #327, #448 (구현 PR에 `Closes`) |
| 승인 | 김동환 2026-12-10 (AC1~AC12, #448 흡수 AC13~AC15 같은 날 추가 승인) |

## 1. 목적

WP-2가 만든 배포 기반(compose·Caddy·가드·백업 스크립트)을 실제 GCP VM에 올려, 12/11부터 팀 두 사람이 공개 주소에서 ST-1 검증(12/15~)을 할 수 있게 한다. 배포에서만 드러나는 빈틈(설정 누락, 재시작, 큰 저장소, 긴 동기화)을 이 PR에서 고치고, 실제로 한 배포 절차를 저장소에 남겨 O-1b(12/18~20)와 시연 PC가 그대로 따라 하게 한다.

### 1.1 이미 한 것 (12-10 사람, 사용자 보고. 서버는 mock LLM으로 정상 가동)

| 항목 | 값·내용 |
|---|---|
| 프로젝트 / VM | GCP 프로젝트 `<프로젝트 ID>` (공개 저장소라 적지 않는다) / VM `waycode` (`asia-northeast3-c`, e2-medium, Ubuntu 24.04, 디스크 30GB) |
| 고정 IP / 공개 주소 | `34.158.192.64` / `https://waycode-app.duckdns.org` (DuckDNS `waycode`는 다른 사람 소유라 `waycode-app`) |
| 방화벽 | TCP 80·443 공개. SSH 22는 IAP 범위 `35.235.240.0/20`만, 기본 rdp·icmp 규칙 삭제 |
| SSH | 콘솔 브라우저 SSH가 앱 내장 브라우저에서 멈춰 `gcloud compute ssh waycode --zone asia-northeast3-c --tunnel-through-iap`로 접속 (gcloud는 `winget install Google.CloudSDK`) |
| 저장소 | clone 기본 브랜치 main에는 `deploy/`가 없어 VM은 **develop**을 쓴다. 배포 때도 develop에서 `git pull` |
| 이미지 | `ghcr.io/whans1996/vibenote-backend`·`vibenote-web` `:deploy-1210` (둘 다 public 패키지, VM `docker login` 불필요). 태그 `deploy-1210` = develop `b4f0b699` (WP-11 #444 머지) |
| 상태 | 컨테이너 3개(mysql·backend·web) healthy, Flyway V58까지 적용 |
| 비용 | VM 월 약 $35. GCP 예산 알림 월 ₩70,000 (50·90·100%, 크레딧 차감 전 총비용 기준) |
| 운영자 / 한도 면제 | 운영자 회원 ID 16 (ADMIN 승격 끝). `AI_LIMITS_EXEMPT_USER_IDS=1,16` (데모 1번 + 운영자) |
| 초대 코드 | 운영자용 1회(사용 끝), **참가자용 1개 최대 5명·7일(12/17까지)**. 원문은 저장소·이슈·PR에 쓰지 않는다 |
| GitHub 토큰 | 봇 계정 `KimDongHwan12` fine-grained(공개 저장소 읽기 전용), **만료 2027-01-09** |
| LLM | **임시 mock** (`LLM_PROVIDER=mock`, `ALLOW_MOCK_LLM=true`). GMS 키를 받으면 전환 (AC4). `SAMPLE_ANALYSIS_IDS`는 키를 넣은 뒤 만든다 |
| 백업 | crontab 매일 UTC 19:30 = KST 04:30 `backup.sh` → `~/vibenote-backups`, 최근 7개만 (VM 시계가 UTC라 `30 19 * * *`). 테스트 백업 성공, 사람 PC(저장소 밖 홈 폴더)로 1회 복사 끝. 복구 연습(WP-2 AC30)은 아직 |
| 관리자 화면 | `/admin` 메뉴가 개념 카드·챌린지·설명 신고·수준 지표·글 신고 넷뿐이라 초대 코드는 `admin.sh`로만 → #448 (AC13~AC15로 흡수) |
| 첫 기동 순서 | **80·443을 처음부터 연 채** 초대 코드 1개(1회용)만 만들고 → 운영자 가입 → `admin.sh promote 16` (1.2절 ①) |

겪은 함정 (README "함정"절과 작업로그 `AI 활용` 줄에 남긴다, 산출물 08 소재):

- Windows PowerShell에서 SSH로 여러 줄 명령·stdin을 보내면 줄바꿈(CRLF)·BOM·잘림이 생겼다. **LF 스크립트 파일을 `gcloud compute scp`로 올려 VM에서 실행**하면 안정적이다
- GitHub 토큰은 만들 때 한 번만 보인다. 복사 버튼이 아니라 터미널 글자를 드래그 복사하면 클립보드를 덮어써서 여러 번 실패했다 → 토큰은 복사 버튼으로 받아 바로 `.env`에 붙인다
- crontab은 VM 시간대(UTC) 기준이다. KST 04:30 = UTC 19:30 (전날)

### 1.2 정한 것 (12-10 `/spec O-1a`, 사용자 선택)

| | 항목 | 결정 |
|---|---|---|
| ① | 첫 기동 순서 | 결정 ㉘의 "운영자 먼저 가입 → 승격 → **포트 개방**"을 "**포트를 처음부터 열고** 초대 코드 1개만 만든 상태로 가입 → 승격"으로 바꾼다. Caddy가 Let's Encrypt 인증서를 받으려면 80·443이 열려 있어야 하고, 가입은 초대 코드로만 되므로(㉞) 남이 먼저 가입해 승격되는 R17은 그대로 막힌다 |
| ② | 코드 Q&A 임베딩 | **켠다.** compose가 `GEMINI_API_KEY`를 backend에 넘기지 않아 배포에서 K2가 키워드 순서로만 답하고 있었다(빈틈). 기획서 7.8절 25(Gemini = K2 임베딩)와 같다. Gemini 예산 알림은 사람이 건다 |
| ③ | 초대 대상 | 운영자(김동환) 1회용 + **참가자용 1개 최대 5명·7일(12/17까지)** (12-10 실제 발급. spec 초안의 "김준섭 1회용"을 바꿈). 김준섭과 ST-1 검증 인원에게 주고, 발표 청중·평가자 코드는 O-1b에서 만든다 (GMS 크레딧 보호) |
| ④ | 흡수 이슈 | #340 확인만, #391 Ollama 없음 확정, #446 PENDING 정리, #443 후보 파일 상한, #327 NCS 동기화 실측·마감 (모두 흡수). 12-10 사람이 `/admin`을 열어 보고 등록한 **#448 관리자 초대 코드 화면도 흡수** (사용자 선택. 대안: O-1a 뒤 이슈 브랜치, ST-1) |
| ⑥ | 초대 코드 화면 (#448) | 기존 API(`/api/admin/signup-invites` 목록·생성·취소)에 관리자 화면만 더한다. BE 변경 없음. **승격(promote)은 웹에 두지 않는다** (결정 ㉘, `admin.sh`만). 관리자 라우트(`router/routes/admin.js`)가 공통 파일이라 PR에서 @JoonseobKim 멘션 |
| ⑤ | 실측 | LLM이 mock인 동안은 배포 흐름(가입·업로드·새로고침·백업)만 확인하고, GMS 키가 들어온 뒤 분석 1회 시간·호출 수, 큰 저장소 Q&A를 잰다. 키가 12/11까지 안 오면 실측 AC(AC12)만 ST-1로 넘긴다 (2절 표 "필수/나중") |

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다. "사람 확인"은 VM에서 사람이 돌린 결과를 PR 본문 "시험 배포 기록"에 붙인다 (VM 명령은 사람이 IAP SSH로 돌린다).

**필수** = AC1~AC11 (12/11 넘겨주기 전), AC13~AC15 (O-1b 청중 코드 전, 12/11 목표), **나중** = AC12 (GMS 키가 늦으면 ST-1로 넘김).

### 설정 빈틈 (배포 compose·문서)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | `application.yml`·`application-prod.yml`이 쓰는 환경변수 `${KEY}` | `deploy.test.mjs`가 compose backend `environment:`와 대조하면 | 각 키는 compose에 있거나, 이유를 적은 "넘기지 않는 키" 목록(`DB_URL`·`OLLAMA_*`·`GEMINI_MODEL` 등)에 있어야 한다. 어느 쪽에도 없으면 실패한다 (WP-15처럼 새 키를 더할 때 같은 빈틈을 막는다) |
| AC2 | compose·`.env.example` | 배포하면 | backend가 `GEMINI_API_KEY`·`WORK24_RECRUIT_AUTH_KEY`를 받고, `.env.example`에 두 키가 설명과 함께 있다 (값 없음, 기존 AC1 검사 유지). `LLM_PROVIDER=gms` + Gemini 키면 코드 Q&A가 `EmbeddingReranker`를 쓴다 (`EmbeddingConfig` 기존 동작) |
| AC3 | `deploy/README.md` | 다른 사람이 처음부터 배포하면 | 1.1절 사실대로 따라 할 수 있다: ① VM clone 뒤 `git switch develop`, 업데이트도 develop(`deploy-*` 태그 push → VM `git pull` → `compose pull` → `up -d`) ② gcloud 설치(`winget install Google.CloudSDK`)·IAP SSH 명령과 방화벽(22는 `35.235.240.0/20`) ③ **포트를 처음부터 연 채** 초대 코드 1개 → 가입 → 승격 → 참가자 코드 (5절 순서 고침) ④ 봇 토큰 만료 2027-01-09 전에 교체 ⑤ mock으로 먼저 띄웠다가 GMS로 바꾸는 절차(AC4) ⑥ 백업 crontab을 UTC로(`30 19 * * *` = KST 04:30, 6절의 `30 4 * * *` 고침)·전날 PC로 복사 ⑦ 비용·예산 알림 ⑧ "함정"절(1.1절 세 가지) ⑨ 남은 일(8절)의 체크리스트. 바뀐 순서는 결정로그 새 행·기획서 7.8절 28 비고·점검 문서 1.8절 링크 문구에 같이 반영한다 |
| AC4 | 서버가 mock으로 떠 있다 | 사람이 `.env`를 `LLM_PROVIDER=gms`·`ALLOW_MOCK_LLM=false`·`GMS_API_KEY`·`GEMINI_API_KEY`로 바꾸고 `up -d` 하면 | backend가 prod 가드를 통과해 GMS로 분석하고, `SAMPLE_ANALYSIS_IDS`는 이 뒤에 시연 계정으로 샘플을 분석·공개한 ID로 넣는다 (README 절차. 사람 확인) |
| AC5 | #340 내보내기 파일 이름 | 배포 주소에서 포트폴리오를 내보내면 | Caddy가 FE·API를 한 출처로 내므로 CORS 노출 헤더 없이 파일 이름이 `{프로젝트}-v{n}.md`다. 사람 확인 뒤 #340을 닫는다 (코드 변경 없음) |
| AC6 | #391 VM 메모리 4GB | 배포에서 GMS가 실패하면 | Ollama를 넣지 않는다(qwen2.5-coder:7b가 메모리에 못 들어감). `LLM_503`으로 끝나며, 분석 요청 화면·`/terms` 4절 문구("로컬 AI가 있으면 간이 분석, 없으면 실패")가 이 상태와 맞는지 확인하고, README "비상 스위치·비용" 절에 "배포에는 간이 분석 폴백이 없다"를 적는다. 화면 간이 모드 배지는 간이 결과가 없으면 나오지 않으므로 고치지 않는다 |

### 재시작·부하 빈틈 (BE)

| ID | Given | When | Then |
|---|---|---|---|
| AC7 | (#446) 10분 넘게 `PENDING`인 코드 질문과 그 사용 기록 | 기동 때 `AnalysisRecovery.recover()`나 5분마다 `StuckJobWatchdog.sweep()`이 돌면 | 그 질문은 `FAILED`가 되고 그 질문의 `code_question_usages` 행이 지워져 하루 횟수가 돌아온다. sweep에서 10분(`jobs.stuck.question`)이 안 된 `PENDING`은 그대로다. 기동 복구는 이어 갈 요청 스레드가 없으므로 다른 작업의 재시작 복구와 같이 시각과 관계없이 모두 정리한다 (구현 때 명확히 함). `DONE` 질문의 사용 기록은 지우지 않는다. 갱신은 `status = 'PENDING'` 조건이라 늦게 끝난 정상 `complete`와 겹치면 한쪽만 이긴다 |
| AC8 | (#446) 정리와 정상 완료가 겹친다 | sweep이 FAILED로 바꾼 뒤 늦은 `complete`가 오면 | `complete`는 0행 갱신으로 끝나고 예외 없이 로그만 남긴다 (반대 순서면 sweep이 0행) |
| AC9 | (#443) 질문 낱말이 흔해 후보 파일이 수백 개 | 코드 질문 후보를 고르면 | `findFiles`가 원문을 읽는 파일을 **최대 200개**로 자른다. 순서는 경로 일치 → 선정 파일 → 일치 낱말 수 많은 순 → 경로순. 상한은 `qa.candidate-files`(기본 200) 설정이다. 200개 이하 저장소의 기존 WP-11 테스트 결과는 바뀌지 않는다 |
| AC10 | (#327) 관리자 NCS 동기화 | 전체 받기가 `ncs.total-timeout`(기본 100초)을 넘으면 | 남은 쪽을 받지 않고 502 `NCS_002`, DB는 바뀌지 않는다. FE `NCS_SYNC_TIMEOUT_MS`(120초)는 마감보다 길다. 실측값(시간·쪽 수)은 배포 서버나 키 있는 PC에서 한 번 재서 #327과 README에 남기고, 100초가 모자라면 기본값을 실측 × 1.5로 고친다 |

### 관리자 초대 코드 화면 (#448, FE)

| ID | Given | When | Then |
|---|---|---|---|
| AC13 | ADMIN이 `/admin` | 사이드 메뉴를 보면 | "가입 초대"(`adminNav` order 50)가 있고 `/admin/signup-invites` → `AdminSignupInvitesView.vue`가 목록을 보인다: 이름표·사용 수/최대·만료 시각·상태(사용 가능 / 만료 / 다 씀 / 취소), 최근 만든 순. 빈 목록이면 "아직 만든 초대 코드가 없어요"와 만들기 폼. ADMIN이 아니면 기존 관리자 가드대로 막힌다 |
| AC14 | 만들기 폼 (이름표 1~50자, 최대 사용 수 1~500, 유효 일수 1~30) | 값이 범위 밖이면 / 맞으면 | 범위 밖이면 요청하지 않고 칸 아래에 안내한다 (서버 400 `COMMON_400`도 같은 자리에). 맞으면 `POST` 201 응답의 **원문 코드를 한 번만** 보이는 패널(코드·만료·"이 화면을 벗어나면 다시 볼 수 없어요")과 **복사 버튼**(`navigator.clipboard`, 성공·실패 안내)을 띄우고 목록 맨 위에 새 행을 더한다. 목록 응답의 `code`는 null이라 목록에 원문이 남지 않고, 패널을 닫거나 화면을 떠나면 원문은 상태 어디에도 남지 않는다 |
| AC15 | 사용 가능한 코드 | "취소"를 누르고 확인하면 | `DELETE` 204 뒤 그 행 상태가 "취소"가 되고 버튼이 사라진다. 404면 "이미 없는 코드예요" 뒤 목록을 다시 불러온다. 확인은 브라우저 `confirm`이 아니라 화면 안 확인(기존 관리자 화면 패턴) |

### 배포 확인 (사람, PR 본문 "시험 배포 기록")

| ID | Given | When | Then |
|---|---|---|---|
| AC11 | `https://waycode-app.duckdns.org` (mock이어도 된다) | 사람이 아래를 돌리면 | ① 인증서가 Let's Encrypt ② `curl -sI`로 보안 헤더 한 번씩, `/actuator/health` 404 ③ 초대 코드 없는 가입 거절 ④ 10MB ZIP 업로드 성공 ⑤ `/analyses/1` 등 SPA 주소 새로고침 정상 ⑥ `docker compose restart backend` 뒤 로그인 유지(Refresh)·데이터 유지 ⑦ `backup.sh` 한 번 → 파일 두 개 생성, `crontab -l`이 UTC 19:30. 김준섭 초대 코드를 만들어 넘기면 12/11 넘겨주기(A→A·B)가 끝난다 |
| AC12 | GMS 키가 들어온 서버 | 시연 샘플 저장소(수백 파일)로 분석 1회, 1,000파일 이상 저장소로 코드 질문 1회 | 분석 시간·GMS 호출 수·`docker stats` 메모리 최대, 질문 응답 시간을 기록한다. 호출 수로 `LLM_DAILY_CALL_LIMIT`(지금 1500 = 분석 약 100회분) 기본값이 맞는지 보고, 다르면 `.env.example` 설명과 `application.yml` 기본값을 고친다. Q&A가 30초를 넘으면 AC9 상한을 줄인다 |

## 3. API 계약

새 API·응답 변경 없음. `openapi.json` 변경 없음. AC13~AC15는 기존 `GET·POST /api/admin/signup-invites`, `DELETE /api/admin/signup-invites/{id}`(Swagger 태그 `관리자`, 응답 `SignupInviteResponse`, 생성 때만 `code`에 원문)를 쓴다.

- AC7·AC8은 기존 `GET /api/analyses/{id}/questions`(DONE만)에 영향 없음. FAILED 질문은 지금처럼 목록에 나오지 않는다
- AC10은 기존 `POST /api/admin/ncs-units/sync`의 502 `NCS_002`를 마감 초과에도 쓴다 (새 코드 없음)

## 4. DB 변경

- Flyway: 없음 (`code_questions.status`·`created_at`, `code_question_usages`의 질문 참조는 WP-11에 있다. 없으면 `/implement` 때 `node scripts/next-migration.mjs`로 번호를 받아 인덱스만 더한다)
- 사용 테이블: `code_questions`, `code_question_usages`

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/admin/signup-invites` → `views/admin/AdminSignupInvitesView.vue` (`router/routes/admin.js` children에 직접, `adminNav: { label: '가입 초대', order: 50 }`) |
| 컴포넌트 | 화면 안에 목록·만들기 폼·원문 패널·취소 확인. 기존 공통 컴포넌트 재사용, 새 공통 컴포넌트 없음 |
| store | 없음 (화면 지역 상태. 원문 코드는 패널 상태에만) |
| API 함수 | `src/api/adminSignupInvites.js`의 `fetchSignupInvites()`·`createSignupInvite(body)`·`revokeSignupInvite(id)` |
| 상태별 UI | 로딩 / 빈 목록 / 에러(다시 시도) / 만들기 중 버튼 잠금 / 복사 성공·실패 |

`NCS_SYNC_TIMEOUT_MS`(120초)는 AC10 실측 뒤 마감 기본값이 100초를 넘게 바뀔 때만 같이 늘린다. NCS 동기화 메뉴는 #448 참고대로 이번에 넣지 않는다 (공공데이터 키가 있을 때만 의미).

## 6. LLM

프롬프트·스키마·fixture 변경 없음. 배포 서버 공급자 전환(mock → gms)만 설정으로 한다 (AC4).

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC2 | `scripts/test/deploy.test.mjs` `O1a AC1 …`·`O1a AC2 …` | node --test |
| AC3·AC6 | `deploy/README.md`·결정로그·기획서 (reviewer가 1.1절과 대조) | 문서 |
| AC4·AC5·AC11·AC12 | PR 본문 "시험 배포 기록" | 사람 확인 |
| AC7 | `CodeQuestionSweepTest#AC7_10분_넘은_PENDING은_FAILED와_사용기록_삭제`, `#AC7_최근_PENDING은_그대로` (Testcontainers MySQL) | 통합 |
| AC8 | `CodeQuestionSweepTest#AC8_정리_뒤_늦은_complete는_0행` | 통합 |
| AC9 | `CodeQuestionMapperTest#AC9_후보_파일은_상한까지_순서대로`, 기존 `CodeQuestionServiceTest` 그대로 통과 | 통합 |
| AC10 | `NcsSyncServiceTest#AC10_전체_마감을_넘으면_NCS_002_DB_무변경` (가짜 클라이언트로 시계 진행) | 단위 |
| AC13 | `views/admin/__tests__/AdminSignupInvitesView.spec.js` 목록·상태 4종·빈 목록, 관리자 메뉴 항목 | Vitest |
| AC14 | 같은 파일: 범위 밖이면 요청 없음, 201이면 원문 패널·복사(`navigator.clipboard` 모킹)·패널 닫으면 원문 사라짐 | Vitest |
| AC15 | 같은 파일: 취소 204 → 상태 "취소", 404 → 안내 후 다시 불러오기 | Vitest |
| AC13~15 | ui-verifier `/admin/signup-invites` 데스크톱·모바일 | 화면 |

## 8. 범위 밖

- O-1b 최종 배포(12/18~20): EV-3 최종 프롬프트 반영, 시연 사전 분석, mysqldump VM 밖 복사 확정, 시연 PC compose, 발표 청중 초대 코드
- **사람이 할 남은 일** (코드 아님, README 체크리스트로만): GMS 키 발급 뒤 mock 해제(AC4)·샘플 분석 생성(`SAMPLE_ANALYSIS_IDS`), 발표 전 `DEMO_PASSWORD` 교체·**노출된 초대 코드 취소**·봇 토큰 만료 확인, 시연·발표 전날 사람 PC로 백업 복사와 복구 연습(WP-2 AC30), Gemini 예산 알림(GCP 예산 알림과 결제 계정이 다르면), **12월 비용 약 2만 원의 원인 확인**(VM 월 약 $35 예상과 대조, 예산 알림 월 7만 원). 한도 면제(`1,16`)·백업 crontab·참가자 초대 코드는 12-10에 끝냈다
- Ollama 배포·더 작은 로컬 모델 (#391에서 뺌), 업타임 감시·Sentry (결정 35)
- WP-15 Spring AI 전환 (12/11~12, `docs/specs/WP-15-spring-ai-chat.md`). AC1 검사가 WP-15의 새 환경변수도 잡는다
- K1 GitHub App, 정리 cron (결정 35)

## 9. 결정 필요

- 없음 (AC10 마감 기본값과 AC12의 상한 조정은 실측으로 정한다)

## 10. 구현 체크리스트

- [x] 브랜치 `feature/O-1a-deploy`
- [x] AC1·AC2 compose·`.env.example`·검사 (red → green)
- [x] AC7~AC10 BE 실패 테스트 → 구현
- [x] AC3·AC6 README·결정로그(12-10 행)·기획서 7.8절 28 비고·점검 문서 1.8절, `backup.sh` crontab 주석
- [x] AC13~AC15 FE 실패 테스트 → 화면, ui-verifier(로컬 ADMIN, 데스크톱·모바일 SC-42 스크린샷. 모바일 관리자 메뉴가 가로 스크롤 줄이라 현재 탭이 화면 밖 → `AdminLayout.vue` 여러 줄 감기로 고침, #449), 화면 설계서(산출물 06) 관리자 화면 행, PR에서 @JoonseobKim 멘션 (공통 라우트)
- [ ] 새 이미지 태그(`deploy-1211` 등)로 VM 업데이트, AC5·AC11 사람 확인 → PR 본문 기록
- [ ] 김준섭 초대 코드 전달 (넘겨주기 12/11, 저장소 밖으로. 받는 쪽 이슈 #451)
- [ ] AC12 (GMS 키가 오면) 또는 ST-1로 넘김 표시 (12/11까지 키를 기다린다)
- [x] reviewer 지적 사항 반영 (반드시 수정 1: NCS 마지막 쪽·남은 시간 확인, 권장 7)
- [x] PR #450 CI 초록·Codex ✅ 0262791, `Closes #391 #446 #443 #448 #449`, `Refs #340 #327` (사람 확인·실측 뒤 닫는다, reviewer 권장)
- [x] 상태 DONE, 로드맵·WBS·간트 끝 12/10 (하루 일찍), 넘겨주기 이슈 #451

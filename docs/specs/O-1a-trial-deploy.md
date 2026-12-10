# O-1a 시험 배포

| 항목 | 값 |
|---|---|
| 상태 | APPROVED <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | O-1a (로드맵 트랙 1, 12/10~12/11) |
| 우선순위 | T0 (배포는 12/14 동결 대상 밖) |
| 영역 오너 | A 김동환 |
| 관련 필수 요구사항 | 배포 (기획서 7.8절 5·6·28·34·35, 결정로그 12-04 ㉘·㉞) |
| 의존 spec | WP-2 배포 기반(`docs/specs/WP-2-deploy-base.md`), WP-3 초대 코드, WP-11 코드 Q&A |
| 관련 이슈 | #340, #391, #446, #443, #327 (구현 PR에 `Closes`) |
| 승인 | 김동환 2026-12-10 |

## 1. 목적

WP-2가 만든 배포 기반(compose·Caddy·가드·백업 스크립트)을 실제 GCP VM에 올려, 12/11부터 팀 두 사람이 공개 주소에서 ST-1 검증(12/15~)을 할 수 있게 한다. 배포에서만 드러나는 빈틈(설정 누락, 재시작, 큰 저장소, 긴 동기화)을 이 PR에서 고치고, 실제로 한 배포 절차를 저장소에 남겨 O-1b(12/18~20)와 시연 PC가 그대로 따라 하게 한다.

### 1.1 이미 한 것 (12-10 사람, 사용자 보고)

| 항목 | 값·내용 |
|---|---|
| 프로젝트 / VM | GCP 프로젝트 `gen-lang-client-0544127759` / VM `waycode` (`asia-northeast3-c`, e2-medium, Ubuntu 24.04, 디스크 30GB) |
| 고정 IP / 공개 주소 | `34.158.192.64` / `https://waycode-app.duckdns.org` (DuckDNS `waycode`는 다른 사람 소유라 `waycode-app`) |
| 방화벽 | TCP 80·443 공개. SSH 22는 IAP 범위 `35.235.240.0/20`만, 기본 rdp·icmp 규칙 삭제 |
| SSH | 콘솔 브라우저 SSH가 앱 내장 브라우저에서 멈춰 `gcloud compute ssh waycode --zone asia-northeast3-c --tunnel-through-iap`로 접속 (gcloud는 `winget install Google.CloudSDK`) |
| 저장소 | clone 기본 브랜치 main에는 `deploy/`가 없어 VM은 **develop**을 쓴다. 배포 때도 develop에서 `git pull` |
| 이미지 | `ghcr.io/whans1996/vibenote-backend`·`vibenote-web` `:deploy-1210` (둘 다 public 패키지, VM `docker login` 불필요) |
| 비용 | VM 월 약 $35. GCP 예산 알림 월 ₩70,000 (50·90·100%, 크레딧 차감 전 총비용 기준) |
| 운영자 / 한도 면제 | 운영자 회원 ID 16 (ADMIN 승격 끝). `AI_LIMITS_EXEMPT_USER_IDS=1,16` |
| GitHub 토큰 | 봇 계정 `KimDongHwan12` fine-grained(공개 저장소 읽기 전용), **만료 2027-01-09** |
| LLM | **임시 mock** (`LLM_PROVIDER=mock`, `ALLOW_MOCK_LLM=true`). GMS 키를 받으면 전환 (AC4). `SAMPLE_ANALYSIS_IDS`는 키를 넣은 뒤 만든다 |
| 백업 | crontab 매일 KST 04:30 `backup.sh` → `~/vibenote-backups`, 최근 7개만. VM 시계가 UTC라 crontab에는 UTC로 바꿔 적는다(`30 19 * * *`). 시연·발표 전날 사람 PC로 복사 |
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
| ③ | 초대 대상 | 팀 두 사람만: 운영자(김동환) 1회용 + 김준섭 1회용. 발표 청중·평가자 코드는 O-1b에서 만든다 (GMS 크레딧 보호) |
| ④ | 흡수 이슈 | #340 확인만, #391 Ollama 없음 확정, #446 PENDING 정리, #443 후보 파일 상한, #327 NCS 동기화 실측·마감 (모두 흡수) |
| ⑤ | 실측 | LLM이 mock인 동안은 배포 흐름(가입·업로드·새로고침·백업)만 확인하고, GMS 키가 들어온 뒤 분석 1회 시간·호출 수, 큰 저장소 Q&A를 잰다. 키가 12/11까지 안 오면 실측 AC(AC12)만 ST-1로 넘긴다 (2절 표 "필수/나중") |

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다. "사람 확인"은 VM에서 사람이 돌린 결과를 PR 본문 "시험 배포 기록"에 붙인다 (VM 명령은 사람이 IAP SSH로 돌린다).

**필수** = AC1~AC11 (12/11 넘겨주기 전), **나중** = AC12 (GMS 키가 늦으면 ST-1로 넘김).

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
| AC7 | (#446) 10분 넘게 `PENDING`인 코드 질문과 그 사용 기록 | 기동 때 `AnalysisRecovery.recover()`나 5분마다 `StuckJobWatchdog.sweep()`이 돌면 | 그 질문은 `FAILED`가 되고 그 질문의 `code_question_usages` 행이 지워져 하루 횟수가 돌아온다. 10분이 안 된 `PENDING`은 그대로다. 갱신은 `status = 'PENDING'` 조건이라 늦게 끝난 정상 `complete`와 겹치면 한쪽만 이긴다 |
| AC8 | (#446) 정리와 정상 완료가 겹친다 | sweep이 FAILED로 바꾼 뒤 늦은 `complete`가 오면 | `complete`는 0행 갱신으로 끝나고 예외 없이 로그만 남긴다 (반대 순서면 sweep이 0행) |
| AC9 | (#443) 질문 낱말이 흔해 후보 파일이 수백 개 | 코드 질문 후보를 고르면 | `findFiles`가 원문을 읽는 파일을 **최대 200개**로 자른다. 순서는 경로 일치 → 선정 파일 → 일치 낱말 수 많은 순 → 경로순. 상한은 `qa.candidate-files`(기본 200) 설정이다. 200개 이하 저장소의 기존 WP-11 테스트 결과는 바뀌지 않는다 |
| AC10 | (#327) 관리자 NCS 동기화 | 전체 받기가 `ncs.total-timeout`(기본 100초)을 넘으면 | 남은 쪽을 받지 않고 502 `NCS_002`, DB는 바뀌지 않는다. FE `NCS_SYNC_TIMEOUT_MS`(120초)는 마감보다 길다. 실측값(시간·쪽 수)은 배포 서버나 키 있는 PC에서 한 번 재서 #327과 README에 남기고, 100초가 모자라면 기본값을 실측 × 1.5로 고친다 |

### 배포 확인 (사람, PR 본문 "시험 배포 기록")

| ID | Given | When | Then |
|---|---|---|---|
| AC11 | `https://waycode-app.duckdns.org` (mock이어도 된다) | 사람이 아래를 돌리면 | ① 인증서가 Let's Encrypt ② `curl -sI`로 보안 헤더 한 번씩, `/actuator/health` 404 ③ 초대 코드 없는 가입 거절 ④ 10MB ZIP 업로드 성공 ⑤ `/analyses/1` 등 SPA 주소 새로고침 정상 ⑥ `docker compose restart backend` 뒤 로그인 유지(Refresh)·데이터 유지 ⑦ `backup.sh` 한 번 → 파일 두 개 생성, `crontab -l`이 UTC 19:30. 김준섭 초대 코드를 만들어 넘기면 12/11 넘겨주기(A→A·B)가 끝난다 |
| AC12 | GMS 키가 들어온 서버 | 시연 샘플 저장소(수백 파일)로 분석 1회, 1,000파일 이상 저장소로 코드 질문 1회 | 분석 시간·GMS 호출 수·`docker stats` 메모리 최대, 질문 응답 시간을 기록한다. 호출 수로 `LLM_DAILY_CALL_LIMIT`(지금 1500 = 분석 약 100회분) 기본값이 맞는지 보고, 다르면 `.env.example` 설명과 `application.yml` 기본값을 고친다. Q&A가 30초를 넘으면 AC9 상한을 줄인다 |

## 3. API 계약

새 API·응답 변경 없음. `openapi.json` 변경 없음.

- AC7·AC8은 기존 `GET /api/analyses/{id}/questions`(DONE만)에 영향 없음. FAILED 질문은 지금처럼 목록에 나오지 않는다
- AC10은 기존 `POST /api/admin/ncs-units/sync`의 502 `NCS_002`를 마감 초과에도 쓴다 (새 코드 없음)

## 4. DB 변경

- Flyway: 없음 (`code_questions.status`·`created_at`, `code_question_usages`의 질문 참조는 WP-11에 있다. 없으면 `/implement` 때 `node scripts/next-migration.mjs`로 번호를 받아 인덱스만 더한다)
- 사용 테이블: `code_questions`, `code_question_usages`

## 5. 프론트엔드

변경 없음. `NCS_SYNC_TIMEOUT_MS`(120초)는 AC10 실측 뒤 마감 기본값이 100초를 넘게 바뀔 때만 같이 늘린다.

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

## 8. 범위 밖

- O-1b 최종 배포(12/18~20): EV-3 최종 프롬프트 반영, 시연 사전 분석, mysqldump VM 밖 복사 확정, 시연 PC compose, 발표 청중 초대 코드
- **사람이 할 남은 일** (코드 아님, README 체크리스트로만): GMS 키 발급 뒤 mock 해제(AC4)·샘플 분석 생성(`SAMPLE_ANALYSIS_IDS`), 발표 전 `DEMO_PASSWORD` 교체와 봇 토큰 만료 확인, 시연·발표 전날 사람 PC로 백업 복사와 복구 연습(WP-2 AC30), Gemini 예산 알림(GCP 예산 알림과 결제 계정이 다르면). 한도 면제(`1,16`)와 백업 crontab은 12-10에 끝냈다
- Ollama 배포·더 작은 로컬 모델 (#391에서 뺌), 업타임 감시·Sentry (결정 35)
- WP-15 Spring AI 전환 (12/12~13, 별도 spec). AC1 검사가 WP-15의 새 환경변수도 잡는다
- K1 GitHub App, 정리 cron (결정 35)

## 9. 결정 필요

- 없음 (AC10 마감 기본값과 AC12의 상한 조정은 실측으로 정한다)

## 10. 구현 체크리스트

- [x] 브랜치 `feature/O-1a-deploy`
- [ ] AC1·AC2 compose·`.env.example`·검사 (red → green)
- [ ] AC7~AC10 BE 실패 테스트 → 구현
- [ ] AC3·AC6 README·결정로그·기획서 7.8절 28 비고·점검 문서 1.8절
- [ ] 새 이미지 태그(`deploy-1211` 등)로 VM 업데이트, AC5·AC11 사람 확인 → PR 본문 기록
- [ ] 김준섭 초대 코드 전달 (넘겨주기 12/11)
- [ ] AC12 (GMS 키가 오면) 또는 ST-1로 넘김 표시
- [ ] reviewer 지적 사항 반영
- [ ] PR CI 초록, `Closes #340 #391 #446 #443 #327`
- [ ] 상태 DONE (PR 머지 후), 로드맵·WBS·간트 끝 날짜

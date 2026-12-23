# O-1b 최종 배포

| 항목 | 값 |
|---|---|
| 상태 | APPROVED <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | O-1b (로드맵 트랙 1, 12/18~12/20, REL-1 리허설 12/21 전) |
| 우선순위 | T0 (배포는 12/14 동결 대상 밖) |
| 영역 오너 | A 김동환 |
| 관련 필수 요구사항 | 배포·발표 시연 (기획서 7.8절 5·6·28·34·35, 결정로그 12-04 ㉘·㉞, 12-13 WP-14, 12-14 O-1c, 12-16 AX-1 ③) |
| 의존 spec | O-1a 시험 배포(`docs/specs/O-1a-trial-deploy.md`), WP-2 배포 기반, WP-14 시연 모드, O-1c OpenAI 공급자, UC-1 시연 안정성, NU-1·NU-2 새 UI, AX-1 AI 전체 파일 분석(진행 중) |
| 관련 이슈 | #506 (9절 ④ 흡수, PR①에 `Closes #506`) |
| 승인 | 김동환 2026-12-17 (9절 ②~⑥ 추천안대로, ①은 AC5 때 사람이 확인) |

## 1. 목적

발표(12/24)와 리허설(REL-1, 12/21~)에 쓸 **최종 서버**를 만든다. 시험 배포(O-1a, `deploy-1211`, LLM 임시 mock) 뒤 develop에 들어간 것(동결 뒤 수정·EV-3 최종 프롬프트·UC-1~3·O-1c·새 UI NU-1a~h·NU-2)을 새 이미지로 올리고, 실제 LLM(OpenAI `gpt-4.1-mini`)으로 시연 사전 분석 두 개를 만들어 `scripts/demo.mjs --demo` 6장면이 배포 주소에서 끝까지 돌게 한다. 그 상태를 백업해 VM 밖과 시연 PC에 두어, 서버가 죽어도 시연 PC compose로 같은 화면을 띄울 수 있게 한다.

이 항목은 **대부분 사람이 VM·GitHub·OpenAI 결제 계정에서 하는 일**이다. 저장소에 들어가는 것은 ① 따라 할 수 있는 최종 배포 절차(`deploy/README.md` 9절) ② 준비가 됐는지 한 번에 보는 읽기 전용 점검 스크립트(`deploy/preflight.sh`, 9절 ②) ③ 사람이 한 결과 기록(PR② 본문 "최종 배포 기록"과 로드맵)이다. PR은 둘로 나눈다: VM이 `git pull`로 받아야 하는 절차·스크립트(PR①)를 먼저 머지하고, 사람 확인이 끝나면 기록(PR②)을 올린다.

### 1.1 지금 상태 (12-17, 저장소·작업로그 기준)

| 항목 | 값 |
|---|---|
| 서버 | `https://waycode-app.duckdns.org` · VM `waycode` · 이미지 `:deploy-1211` (develop보다 수백 커밋 뒤, 새 UI 없음, 카드 220장) |
| LLM | O-1a 때 **임시 mock** (`LLM_PROVIDER=mock`). OpenAI 전환(README 3-2절 5번)·`SAMPLE_ANALYSIS_IDS`는 README 8절에 미완료로 남아 있다 → 사람 확인 필요 (9절 ①) |
| 시연 계정 | demo 프로필 시드의 `sprout@example.com`(새싹개발자)이 팀 "스터디메이트"(민준 OWNER·서연·지호) MEMBER로 **이미 들어 있다** (`db/demo/R__seed_demo_data.sql`). WP-14 AC9의 "시연 계정을 팀에 넣기"는 확인만 한다. 팀 최근 활동은 NU-2 `DemoRecentActivitySeed`가 기동마다 채운다 |
| 한도 면제 | `AI_LIMITS_EXEMPT_USER_IDS=1,16` (데모 1번 + 운영자 16). 1번이 sprout인지 확인한다 |
| 초대 코드 | 참가자용 1개(5명·12/17까지 → 오늘 만료). 발표 청중 코드는 이 항목에서 만든다 |
| 백업 | crontab 매일 KST 04:30, 사람 PC 복사 1회(12-10). 복구 연습(WP-2 AC30)은 VM 데이터로는 아직 |
| 시연 저장소 | `data/demo/team-repo` 빌더로 만든 v1(HEAD `360a76b`)을 공개 GitHub 저장소(예: `studymate-demo`)에 올리는 것은 사람 일(`data/demo/README.md` 2절). 올렸는지 확인 필요 |
| AX-1 | 레인 `ax-1`에서 진행 중 (C1·C2 push, 다음 C3). 결정로그 12-16 ③: **O-1b 사전 분석 전 머지가 목표, 12/19 안에 못 하면 O-1b는 그대로 하고 AX-1은 12/21 리허설 전 별도 배포** |

## 2. 수용 기준 (Acceptance Criteria)

> "사람 확인"은 VM·브라우저에서 사람이 한 결과를 PR 본문 "최종 배포 기록"에 붙인다 (비밀값·초대 코드 원문·비밀번호는 적지 않는다). VM 명령은 사람이 IAP SSH로 돌린다.

### 저장소 (이 PR의 코드·문서)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | `deploy/README.md` | 다른 사람이 9절 "최종 배포·발표 준비"만 보고 따라 하면 | 순서대로 할 수 있다: ① 배포할 커밋에 `deploy-MMDD` 태그 → Actions 이미지 → VM `git pull`·`IMAGE_TAG`·`pull`·`up -d` ② `deploy/.env` 최종값 표(키 이름·발표 값·이유, 값 원문 없음): `LLM_PROVIDER=openai`·`ALLOW_MOCK_LLM=false`·`OPENAI_API_KEY`·`GMS_API_KEY`(선택 폴백)·`GEMINI_API_KEY`·`AI_LIMITS_EXEMPT_USER_IDS`·`SAMPLE_ANALYSIS_IDS`·`AUTH_LOGIN_LIMIT=60`·`AUTH_SIGNUP_LIMIT=30`·`AUTH_REFRESH_LIMIT=300`(UC-1 S4)·`DEMO_PASSWORD` 교체·`LLM_DAILY_CALL_LIMIT`(AX-1이 들어가면 그 토큰 예산 키도) ③ 사전 분석 두 개 만들기(AC5)와 ID를 `demo.mjs --fallback`·`--finale`·`SAMPLE_ANALYSIS_IDS`에 넣는 법 ④ 장면 5 자소서 확인 기록 하나 ⑤ 청중 초대 코드·노출 코드 취소 ⑥ 백업 → VM 밖 복사 → 복구 연습 ⑦ 시연 PC compose ⑧ AX-1이 늦게 들어올 때 다시 배포·사전 분석을 다시 만드는 순서. 8절 "남은 일" 체크리스트는 9절로 옮기거나 끝난 것으로 고친다 |
| AC2 | VM에서 `deploy/preflight.sh` (읽기 전용) | 실행하면 | 항목마다 ✅/⚠️ 한 줄과 끝에 ⚠️ 개수를 낸다: 세 컨테이너 healthy, 이미지 태그, `LLM_PROVIDER`가 mock이 아니고 `ALLOW_MOCK_LLM`이 false, `DEMO_PASSWORD`가 `data/demo/README.md`의 공개 시연 비밀번호와 다름(비교만 하고 출력하지 않음), `AUTH_*`가 발표 값 이상, `SAMPLE_ANALYSIS_IDS`의 분석이 모두 DONE·공개, 시연 계정이 팀에 있음, 시연 계정에 자소서 확인 기록이 있음, 가장 최근 백업 파일이 24시간 안. **비밀값 원문을 출력하지 않는다**(키는 "있음/없음"만). DB 조회는 `SELECT`만 한다 |
| AC3 | `scripts/test/deploy.test.mjs` | 하네스 테스트가 돌면 | `preflight.sh`가 `bash -n` 문법 검사를 통과하고, `echo`·`printf`로 `.env` 값(`$OPENAI_API_KEY` 등 비밀 키 변수)을 내보내지 않으며, SQL에 `INSERT`·`UPDATE`·`DELETE`·`DROP`·`ALTER`가 없다. README 9절 `.env` 표의 키가 compose backend `environment:`에 모두 있다 (O-1a AC1 검사와 같은 목록 기준) |
| AC4 | 결정로그·로드맵·WBS·간트·기획서 7.8절 | PR①(AC1~AC3, VM이 `git pull`로 `preflight.sh`를 받으려면 먼저 머지)과 사람 확인 뒤 PR②(기록) | PR①에 9절 결정이 결정로그 새 행으로 들어간다. PR②(`docs(O-1b): 최종 배포 기록`)에 실제 시작·끝 날짜, 사전 분석 ID, 실측값, AX-1 배포 방식(같이/따로)이 로드맵·WBS·간트·spec 상태 DONE에 반영되고, `deploy/README.md` 머리말 "지금 서버"가 새 태그·OpenAI로 바뀐다 |

| AC11 | (#506) `provider=openai`·GMS 키가 있는 배포에서 OpenAI가 응답 없이 시간 초과 | 코드 질문을 보내면 | FE `frontend/src/api/analyses.js`의 `QA_TIMEOUT_MS`가 **300초**라 서버 최악 대기(임베딩 + 형식 오류 재시도 2 × (OpenAI 60초 + GMS 60초) ≈ 240초 남짓)보다 먼저 포기하지 않는다. `analyses.spec.js`가 코드 질문 요청의 `timeout`이 300,000인지 확인한다. 다른 요청의 타임아웃은 바뀌지 않는다 |

### 사람 확인 (PR 본문 "최종 배포 기록")

| ID | Given | When | Then |
|---|---|---|---|
| AC5 | 새 이미지(`deploy-1218` 등, NU-1h·NU-2 포함)로 올린 서버 | 사람이 OpenAI로 바꾸고 분석 1번을 돌리면 | 기동 거부 없음, Flyway 최신 버전까지 적용, `llm_usage_logs.provider`가 `openai`, 새 UI 랜딩이 보인다. O-1a AC12 실측(분석 1회 시간·호출 수·`docker stats` 메모리 최대·1,000파일 이상 저장소 코드 질문 응답 시간)을 이 분석으로 같이 잰다 |
| AC6 | 시연 계정(sprout) | 사전 분석 두 개를 만들면 | ① 시연 저장소(`studymate-demo` v1) ② 바이브노트 자신(이 저장소) 분석이 DONE·공개이고, ID를 기록한다. ①에는 장면 5용 자소서 확인 기록이 하나 있다. `SAMPLE_ANALYSIS_IDS`에 넣고 `up -d` 뒤 `/samples`에 보인다. (12-19 AU-1 AC65 추가) 팀장 `minjun` 계정으로 시연 저장소를 한 번 분석하고 `DEMO_TEAM_REPOS`를 넣어 재기동하면 시연 팀에 팀 프로젝트·공유 분석·목표가 보인다 (`deploy/README.md` 9절 ③-4) |
| AC7 | 배포 주소와 사람 PC | `DEMO_EMAIL=… DEMO_PASSWORD=… node scripts/demo.mjs --demo --base <배포 주소> --api <배포 주소> --url <시연 저장소> --fallback <①> --finale <②>`를 돌리면 | 6장면이 끝까지 돈다. `--wait 10`(허용 최소값 10~600초, `scripts/lib/demo/args.mjs`)처럼 짧게 주면 장면 2가 사전 분석 ①로 넘어간다 (넘어가기 확인) |
| AC8 | 발표 준비 | 사람이 하면 | 청중 초대 코드(이름표 "발표 청중", 최대 사용 수·유효 일수는 9절 ③)를 만들고 원문은 저장소 밖에 둔다. 남은 참가자 코드는 취소하거나 만료를 확인한다. `DEMO_PASSWORD`를 바꾸고, `AUTH_*` 발표 값을 넣고 `up -d`. `preflight.sh`가 ⚠️ 0 |
| AC9 | AC6까지 끝난 VM | `backup.sh` → 사람 PC로 `gcloud compute scp` → 시연 PC(또는 사람 PC) 로컬 compose에서 같은 태그로 `restore.sh` | 사전 분석·시연 계정·팀이 그대로 보인다 (WP-2 AC30 복구 연습을 실제 데이터로). 시연 PC는 `SITE_ADDRESS=localhost`로 뜨고, 서버가 죽었을 때 쓸 대비 화면이 된다 (9절 ②) |
| AC10 | AX-1이 12/19 안에 머지된 경우 / 아닌 경우 | | 머지됐으면 AX-1 포함 태그로 AC5~AC9를 한 번에 한다. 아니면 AC5~AC9를 지금 develop으로 끝내고, AX-1 머지 뒤(12/21 리허설 전) 새 태그로 다시 올려 AC6의 두 분석을 다시 만들고 AC9 백업을 다시 한다 (AX-1 결과는 새 분석에만 생긴다) |

## 3. API 계약

새 API·응답 변경 없음. `openapi.json` 변경 없음.

## 4. DB 변경

없음 (Flyway 파일 없음). `preflight.sh`는 `SELECT`만 쓴다: `analyses`(상태·공개), `team_members`·`teams`, 자소서 확인 기록 테이블, `users`(시연 계정 id).

## 5. 프론트엔드

`QA_TIMEOUT_MS` 상수 하나만 바꾼다 (AC11). 화면 변경 없음. 화면 확인은 AC5·AC7 사람 확인과 ST-1 스크린샷 재촬영이 한다.

## 6. LLM

프롬프트·스키마·fixture 변경 없음. **실제 LLM 호출은 모두 사람이 배포 서버에서 한다** (절대 규칙 6): AC5 분석 1번, AC6 사전 분석 2개(+자소서 확인 1번), AC7 장면 2 현장 분석 1번. 비용 추정은 9절 ⑤.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC4 | `deploy/README.md` 9절·결정로그·로드맵 (reviewer가 1.1절·2절과 대조) | 문서 |
| AC2·AC3 | `scripts/test/deploy.test.mjs` `O1b AC2 …`·`O1b AC3 …` (`bash -n`은 Git Bash·CI ubuntu에서 돈다) | node --test |
| AC2 | VM에서 사람이 한 번 실행 (출력에 비밀값 없음 확인) | 사람 확인 |
| AC11 | `frontend/src/api/__tests__/analyses.spec.js` `O1b AC11 …` (경로는 기존 파일 위치를 따른다) | Vitest |
| AC5~AC10 | PR② 본문 "최종 배포 기록" | 사람 확인 |

## 8. 범위 밖

- AX-1 기능 자체 (레인 `ax-1`, `docs/specs/AX-1-ai-full-file-analysis.md`). 이 항목은 배포 시점만 맞춘다
- ST-1 스크린샷 재촬영·산출물 (12/19), REL-1 리허설·보고서·발표 자료 (12/21~)
- 업타임 감시·Sentry·GitHub App·정리 cron (결정 35), Ollama 배포 (#391)
- GitLab 제출 push (사람)
- #532 UI 잔여 차이 (NU-2 후속)

## 9. 결정 필요

> 12-17 김동환 "추천안대로 승인": ②~⑥은 추천안으로 확정. ④는 #506 제안 1(FE 타임아웃 300초)로 한다 (서버 마감 150초인 제안 2보다 변경이 작고 시연 전 위험이 낮다).

| | 질문 | 추천안 | 이유 |
|---|---|---|---|
| ① | VM의 LLM이 지금 mock인가, 이미 OpenAI인가 | (사실 확인, 미답) | README 8절에 미완료로 남아 있다. AC5 때 사람이 `.env`를 보고 mock이면 바꾼다 |
| ② | 저장소에 넣을 것 | **README 9절 + `preflight.sh`(읽기 전용)** | 리허설 2회·발표 당일 아침에 같은 점검을 반복한다. 대안: README만 (AC2·AC3 빼고 문서·사람 확인만) |
| ③ | 청중 초대 코드 | **1개, 최대 50명, 7일 (12/24까지)**. 발표 뒤 취소 | 발표장 인원 + 평가자. 리허설에는 쓰지 않는다 |
| ④ | 흡수할 follow-up | **#506 (코드 질문 FE 타임아웃 < OpenAI→GMS 폴백 최악 대기) 흡수** | 시연 서버에서 OpenAI가 느리면 화면이 먼저 포기한다. 작은 FE 상수 변경. 대안: ST-1에서 따로 |
| ⑤ | 사전 분석 순서·비용 | **12/18 새 태그 배포·OpenAI 전환·백업까지, 사전 분석은 AX-1 머지(목표 12/19)를 기다렸다가 한 번만**. 12/19 안에 안 되면 지금 develop으로 만들고 AX-1 뒤 다시 | 사전 분석을 두 번 만들면 비용이 두 배다. 분석 1번 약 $0.15(README 4절, AX-1 전). AX-1은 파일 전체 요약·`gpt-4.1` 모듈 요약이 붙어 바이브노트 자신 분석이 훨씬 비싸진다 → AX-1 머지 뒤 dev 저장소 1번으로 비용을 재고 나서 ②를 돌린다 |
| ⑥ | 시연 PC compose의 역할 | **대비 화면: VM 백업을 복구해 사전 분석을 보여 준다** (LLM은 키를 넣지 않고 `mock`, 현장 분석은 하지 않음) | 발표장 네트워크·VM 장애 때 장면 1·3~6을 이어 갈 수 있다. 대안: 이미지 pull·기동만 확인 |

## 10. 구현 체크리스트

- [x] spec 승인 (9절 ②~⑥, 12-17)
- [x] AC2·AC3 실패 테스트 → `deploy/preflight.sh` (backend 환경변수는 `exec` 한 번으로 읽고 비밀 키는 컨테이너 안에서 있음/없음·공개 값 비교만, DB는 `SET SESSION TRANSACTION READ ONLY` 뒤 `SELECT`. 리뷰 반영: 자소서 기록은 장면 5처럼 사전 분석 ①(`SAMPLE_ANALYSIS_IDS` 첫 ID)에서 찾고, 사전 분석이 시연 계정 것인지도 본다. Codex 리뷰 반영: 마무리 ②에 DONE 실행 흐름이 있는지 보고 README ③에 흐름 만들기 단계, macOS bash 3.2에서도 테스트가 돌게 연관 배열을 쓰지 않는다)
- [x] AC1 README 9절·8절 정리, AC4 PR① 몫(결정로그 12-17 행). 로드맵·WBS·간트 실제 날짜는 PR②
- [x] AC11 #506 실패 테스트 → `QA_TIMEOUT_MS` 300초
- [ ] PR① (CI·Codex) → 사람 머지 (목표 12/18 오전)
- [ ] 사람: 태그 → VM 업데이트 → OpenAI 전환 → AC5 → (AX-1 대기) → AC6~AC9
- [ ] PR② 기록: 사람 확인 결과·사전 분석 ID·실측값, 상태 DONE, 로드맵·WBS·간트 실제 날짜

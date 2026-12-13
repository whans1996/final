# WP-14 시연 자동화: `scripts/demo.mjs --demo`

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #483) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-14 (로드맵 트랙 5 확장, 12/13~12/13) |
| 우선순위 | T0 (12-04 확장 계획, 기획서 7.8절 17·1.4절 6장면) |
| 영역 오너 | A 김동환 (AI·분석·학습 루프·하네스) |
| 관련 필수 요구사항 | 발표 시연 (확장 계획 1.1절 11~14, 1.4절) |
| 의존 spec | V-3 E2E 스모크(`scripts/demo.mjs --ci`, 장면 1~6 정의), WP-4 URL 분석, WP-5 코드 지도(AC14 단계 배지), WP-9 자소서 검증, WP-10 팀 현황 |
| 관련 이슈 | #367 (WP-14 묶음, 구현 PR `Closes #367`) |
| 승인 | 김동환 2026-12-13 |

## 1. 목적

발표(12/24) 시연 약 7분·6장면 + 마무리를 **장면 단위 반자동**으로 돈다 (확장 계획 1.1절 12). 장면 안의 클릭은 스크립트가 하고, 장면 넘김은 발표자가 리모컨(PageDown)으로 한다. 장면 2는 현장에서 실제로 URL을 분석하고, 정한 시간 안에 끝나지 않으면 미리 분석해 둔 같은 저장소 결과로 넘어간다 (1.1절 11). 마지막에는 바이브노트 자신을 분석한 코드 지도를 보인다 (1.1절 13).

V-3가 만든 장면 정의(`scripts/lib/demo/scenes.mjs`)와 실행기(`runner.mjs`)를 그대로 쓰고, `--demo`가 바꾸는 것은 브라우저 띄우기·장면 사이 기다림·장면 2·5·6의 시연용 동작·마무리 장면뿐이다. `--ci`(V-3)의 동작은 바꾸지 않는다.

### 1.1 12-13 결정 (사용자 선택)

1. 시연 대상은 **인자 + 환경변수**로 받는다: `--url <저장소 주소>`, `--fallback <사전 분석 ID>`, `--finale <바이브노트 자신 분석 ID>`, 계정은 `DEMO_EMAIL`·`DEMO_PASSWORD` 환경변수(비밀번호를 셸 기록에 남기지 않는다). 사전 분석은 O-1b(12/18~20)에 배포 DB에 만들므로 ID는 그때 정한다.
2. `--demo`의 장면 5는 **이전 확인 기록의 맨 위 결과**를 연다(없으면 새로 확인한다). 장면 6은 로그아웃하지 않고 **시연 계정 그대로** 그 계정의 팀 현황을 연다 (시연 계정은 팀에 들어 있어야 한다, O-1b 준비 항목).
3. WP-5 AC14 "코드 지도 흐름 겹치기 단계 배지" 검사는 마무리 장면에 넣되, 실제 LLM 사전 분석으로만 확인된다(mock 흐름 단계에는 `fileId`가 없다, 결정로그 12-08). 오늘은 mock으로 `--demo` 흐름(넘김·전환·녹화)만 확인하고, 배지는 ST-1 리허설에서 확인해 #367에 남긴다.

## 2. 수용 기준 (Acceptance Criteria)

> 하네스 테스트 이름은 `node:test`로 `WP14 AC1 …`. 화면을 여는 검사(AC5~AC11)는 로컬 실행으로 확인하고 결과를 10절에 적는다.

### 2.1 인자·준비

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | `parseDemoArgs` | `--demo --url https://github.com/o/r --fallback 12 --finale 34 --wait 60 --slow 200 --record --auto`를 주면 | `{ mode: 'demo', url, fallback: 12, finale: 34, waitSec: 60, slowMo: 200, record: true, auto: true }`가 된다. 기본값은 `waitSec` 90(1.4절 가안), `slowMo` 300, `record`·`auto` false |
| AC2 | `--demo`에 | `--url`이 없거나 http(s)·GitHub 저장소 주소가 아니면, `--fallback`이 없거나 양의 정수가 아니면, `--finale`이 양의 정수가 아니면, `--wait`가 10~600이 아니면, `--ci`와 `--url`·`--fallback`·`--finale`·`--wait`·`--slow`·`--record`·`--auto`를 함께 주면 | `error`에 이유가 담기고 `demo.mjs`는 안내와 함께 exit 2. `--scene`은 `--ci` 1~6, `--demo` 1~7(7 = 마무리) |
| AC3 | `--demo`인데 `DEMO_EMAIL`이나 `DEMO_PASSWORD` 환경변수가 없으면 | 실행하면 | 장면을 시작하지 않고 두 변수를 설정하라고 안내한 뒤 exit 2. 비밀번호는 출력·기록 파일 어디에도 쓰지 않는다 |
| AC4 | 장면 목록 | `scenesFor('ci')`·`scenesFor('demo')`를 부르면 | `ci`는 V-3와 같은 1~6이고, `demo`는 1~6 + `{ no: 7, name: '마무리' }`다. 마무리는 `--finale`이 없으면 "`--finale`이 없어 건너뜀"으로 넘어간다(실패 아님) |

### 2.2 시연 진행 (`--demo`)

| ID | Given | When | Then |
|---|---|---|---|
| AC5 | `--demo` | 실행하면 | 화면이 보이는 Chromium(최대화, `slowMo`, 동작 줄이기 끔, `ko-KR`)이 뜨고, **장면마다 시작 전에** 터미널에 `⏸ 다음: 2 분석 시작 (PageDown)`을 출력한 뒤 브라우저의 PageDown(또는 터미널 Enter)을 기다린다. 기다리는 동안이 아닐 때 누른 PageDown은 무시한다(장면 중 잘못 누른 것이 다음 쉼을 건너뛰지 않게). 브라우저 PageDown은 페이지 스크롤을 막는다. 마지막 장면 뒤에도 한 번 더 기다렸다가 브라우저를 닫는다. `--auto`면 기다리지 않는다(백업 영상·점검용) |
| AC6 | 장면 2 (`--demo`) | 시연 계정으로 화면에서 로그인하고, 분석 요청 화면에서 입력 방식 URL로 `--url`을 넣어 분석을 요청하면 | 진행 화면이 보이고, `--wait`초(요청 단계 포함) 안에 "분석 완료"가 되면 그 분석으로 장면 3~5를 한다. 하루 분석 한도 등으로 요청 버튼이 꺼져 있으면 기다리지 않고 그 이유로 넘어간다. 안 되면 터미널에 `⏩ 90초 안에 끝나지 않아 사전 분석 #12로 넘어갑니다`를 출력하고 `/analyses/<fallback>`으로 가서 "분석 완료" 배지를 확인한다(`--fallback`이 틀렸거나 시연 계정 분석이 아니면 장면 2에서 실패). 요청 자체가 실패해도(한도·GitHub 오류 등) 같은 방식으로 사전 분석으로 넘어간다. 진행 중인 실시간 분석은 취소하지 않는다 |
| AC7 | 장면 3 (`--demo`) | 장면 2의 분석에 흐름이 이미 있으면 | 흐름을 새로 만들지 않고 첫 흐름의 재생을 연다(사전 분석은 흐름이 있다). 없으면 `--ci`와 같이 API 하나로 만든다. 수준 전환은 `--ci`와 같은 검사를 하되 실제 LLM이 만드는 동안의 "만드는 중"을 기다린다 |
| AC8 | 장면 5 (`--demo`) | 그 분석의 프로젝트 면접 준비 → 자소서 탭을 `?analysisId=<그 분석>`으로 열면(같은 프로젝트의 최신 현장 분석이 아니라) | 이전 확인 기록(쓸 거리 찾기·실패·확인 중 제외)이 있으면 맨 위 기록을 열어 근거 라벨이 붙은 문장과 예상 질문을 보인다. 기록이 없으면 `--ci`처럼 시연용 자소서(`cover-letter.txt`)로 새로 확인한다 |
| AC9 | 장면 6 (`--demo`) | 로그아웃하지 않고 팀 목록을 열면 | 시연 계정이 든 첫 팀의 팀 현황(담당 지도·"나" 표시 멤버 행)과 대시보드 오늘 할 일을 보인다. 팀이 없으면 "시연 계정이 팀에 없습니다 (O-1b 준비)"로 실패한다 |
| AC10 | 마무리 장면 7 (`--demo --finale <id>`) | `/analyses/<finale>?tab=structure`를 열고 흐름 겹치기에서 첫 흐름을 고르면 | 주소에 `flow`가 붙고 코드 지도에 단계 배지(`[data-e2e=step-badge]`)가 1개 이상 보인다 (WP-5 AC14 G3 19). mock에는 단계 파일이 없어 이 검사는 실제 LLM 사전 분석에서만 통과한다(1.1절 3) |
| AC11 | `--record` | 실행하면 | 브라우저 화면을 `.harness/demo/<시각>/`에 webm으로 녹화하고 끝날 때 경로를 출력한다 (REL-1 백업 영상 소재). `--demo`의 장면 실패는 `--ci`처럼 같은 폴더에 스크린샷·문제를 남기고 다음 장면 기다림으로 넘어간다(기대는 장면은 건너뜀). 상한을 넘은 장면이 있어도 `--ci`와 달리 남은 장면을 모두 건너뛰지 않고 첫 화면으로 돌아가 이어 간다(12-13 리뷰). 브라우저 창이 닫히면 기다림을 풀고 끝낸다 |

### 2.3 `--ci` 회귀

| ID | Given | When | Then |
|---|---|---|---|
| AC12 | `--ci` (V-3) | 로컬(BE `local,demo` + FE dev)과 CI `E2E 스모크`에서 돌면 | 지금처럼 headless로 장면 1~6을 돌고 통과한다. `--demo` 전용 동작(PageDown·URL·사전 분석·같은 계정 장면 6·마무리)은 `--ci`에서 돌지 않는다. V-3 AC15의 "`--demo`는 WP-14에서 만든다, exit 2" 검사는 AC1~AC4 검사로 바뀐다 |

## 3. API 계약

없음 (새 API·응답 변경 없음). 화면과 기존 API만 쓴다.

## 4. DB 변경

없음.

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | 새 화면·FE 코드 변경 없음. 선택자는 V-3·WP-5가 단 것(`data-e2e=step-badge`, `data-e2e=flow-overlay`, `data-history-item`·`data-action=open` 등)을 쓴다. 꼭 필요한 새 속성은 `data-e2e`로 A 영역 파일에만 단다 |
| 상태별 UI | 바꾸지 않는다 |

## 6. LLM

이 PR은 실제 LLM을 부르지 않는다 (절대 규칙 6). 로컬 확인은 mock(`local,demo`)으로 하고, 실제 LLM 시연은 배포 서버(prod, O-1b 사전 분석)에서 ST-1·REL-1 리허설 때 사람이 돌린다. URL 분석의 GitHub 받기는 LLM이 아니므로 로컬 확인에 쓴다.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC2 | `scripts/test/demo.test.mjs` (`parseDemoArgs` 표 검사) | node:test |
| AC3 | `scripts/test/demo.test.mjs` (`demoAccount(env)` 순수 함수: 없음 → 안내, 있음 → 계정) | node:test |
| AC4 | `scripts/test/demo.test.mjs` (`scenesFor`) | node:test |
| AC5 | `scripts/test/demo.test.mjs` (`createAdvanceGate`: 기다릴 때만 신호를 받고, 기다리지 않을 때 신호는 버린다, `auto`면 바로 넘어간다) + 로컬 `--demo` 실행 | node:test + 수동 |
| AC6~AC9·AC11 | 로컬 `--demo --auto --record`(BE `local,demo`·mock, FE dev, `DEMO_EMAIL=sprout@example.com`): ① `--wait 10`으로 사전 분석 전환 ② ZIP으로 만든 분석을 `--fallback`으로. 결과는 10절에 적는다 | 수동 E2E |
| AC10 | 코드 + mock 실행에서 "단계 배지 없음" 실패가 마무리 장면에서만 나는지 확인. 실제 통과는 ST-1 리허설 (#367 댓글) | 수동, ST-1 |
| AC12 | `node scripts/demo.mjs --ci` 로컬 + CI `E2E 스모크` | E2E |

## 8. 범위 밖

- 배포 DB의 사전 분석·시연 계정·팀 구성 만들기 (O-1b 12/18~20, ST-1 시연 사전 분석)
- `--wait` 최종값 (리허설 실측 뒤 정함, 1.4절 가안 90초)
- 실제 LLM으로 도는 시연 리허설과 단계 배지 실제 확인 (ST-1·REL-1, 사람)
- 장면 안 말할 틈 조정·발표 대본 (REL-1)
- 시연 PC compose 확인·리모컨 확인 (REL-1, 1.1절 17)
- `--ci`에 URL 분석 추가 (외부 GitHub에 기대어 CI가 흔들린다)

## 9. 결정 필요

- 없음 (12-13 사용자 결정 1.1절)

## 9.1 로컬 확인 결과 (12-13, BE `local,demo`·mock + DB `vibenote_e2e`, FE dev, 시연 계정 `sprout`)

- `--ci` 6장면 통과 (시연 동작을 넣은 뒤 두 번, AC12)
- A `--demo --auto --record --url https://github.com/spring-guides/gs-rest-service --wait 150`: 장면 2 현장 URL 분석(mock) 17.5초 완료 → 그 분석으로 장면 3·5·6 통과, 녹화 webm 9.7MB (AC5·AC6·AC11). 장면 4는 개념 탭 "코드 줄로 이동"(`data-e2e=concept-lines`)이 없어 실패: mock 개념 fixture가 이 저장소 코드 줄과 이어지지 않는다 (팀 저장소 ZIP인 `--ci`에서는 통과). 실제 LLM 사전 분석으로 ST-1에서 다시 본다
- B `--demo --auto --url https://github.com/octocat/Hello-World --fallback <A 분석> --finale <A 분석> --wait 10`: 코드 파일이 없는 저장소라 현장 분석이 실패해 `⏩ 현장 분석이 실패해 사전 분석 #14로 넘어갑니다` → 장면 5는 확인 기록을 열어 1.6초(AC8), 장면 6은 같은 계정의 팀(AC9). 장면 3은 처음에 흐름 응답 본문을 못 읽어(캐시) 새로 만들려다 실패 → 화면 조건(API 선택지가 그려지면 흐름 목록도 있음)으로 바꿔 `--scene 3` 통과(AC7). 장면 7은 mock 흐름 파일이 지도에 없어 "이 흐름의 파일이 지도에 없어요" → 30초 기다리지 않고 이유를 밝혀 실패하게 고침 (AC10, 실제 통과는 ST-1)
- PageDown: headless Chromium에서 `bindPageDown`이 기다리기 전 키는 버리고, 새로 고침 뒤에도 신호를 보내고, 스크롤을 막는 것을 확인 (scrollY 0)

- 12-13 reviewer 반영 뒤 다시: `--ci` 6장면 통과, `--demo` B는 `⏩ 현장 분석 #18이 실패해 사전 분석 #14로 넘어갑니다` → 배지 확인 → 장면 3·5·6 통과(4·7은 위와 같은 mock 한계). `.harness/demo/` 기록에 시연 비밀번호 없음

## 10. 구현 체크리스트

- [x] 브랜치 `feature/WP-14-demo-mode`
- [x] Flyway 마이그레이션 (없음)
- [x] AC1~AC5 실패 테스트 (`scripts/test/demo.test.mjs`, red 확인 뒤 green, 리뷰 반영 뒤 18개)
- [x] `args.mjs`·`scenes.mjs`(`scenesFor`, 장면 2·3·5·6 시연 동작, 마무리)·`gate.mjs`·`demo.mjs`(headed·녹화·계정)
- [x] 로컬 `--demo --auto` 확인(전환·녹화), `--ci` 6장면 회귀 (아래 결과)
- [x] 문서: CLAUDE.md 명령어 표 `--demo`, `docs/환경설정.md` 발표 시연 절, V-3 spec AC15 주석, 로드맵 WP-14·O-1b 행(시연 계정 팀·자소서 기록 준비)
- [x] reviewer 반영: 반드시 4(비밀번호 가림·사전 분석 배지 확인·`analysisId`·CI e2e 필터 gate.mjs) + 권장 6(요청 단계 기한·꺼진 버튼 이유, 창 닫힘, 확인 기록만, 로그인 안 됨 구분, 응답 ok, 상한 초과 뒤 이어 가기)
- [x] Codex 반영 (P2 2건: 상한 넘은 장면 새 페이지로 격리·처리 중 자소서 기록이면 입력 화면부터, 2b3973d) → Codex COMPLETE 2b3973d, PR CI 초록
- [x] 상태 DONE (PR #483, 머지는 사람)

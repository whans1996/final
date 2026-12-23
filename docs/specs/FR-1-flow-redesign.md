# FR-1 흐름 재설계 (방 네 개·체험·서랍·면접 대조·팀·지속)

| 항목 | 값 |
|---|---|
| 상태 | APPROVED <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | FR-1 (로드맵 트랙 `9 흐름 재설계`: `FR-1` 계획 PR, `FR-1a`~`FR-1h` 구현 PR. PR 본문 `Roadmap: FR-1a` 등) |
| 우선순위 | 발표(12/24) 전에 전부, 되돌리기 스위치 없음 (기획서 7.12 결정 1·5). 밀리면 묶음마다 [필수] → [나중] 순 |
| 영역 오너 | A 김동환 (FR-1a~h **전부**, B 영역 화면·파일 포함. 12-21 사용자 "내가 다할거라서 넘겨주기는 없다"). B 영역 파일(가입·셸·메뉴·랜딩·공통 부품)을 고치는 PR은 알림으로 @JoonseobKim 멘션만 한다 (CLAUDE.md 규칙 1) |
| 관련 필수 요구사항 | ⑤ 분석, ⑦ 학습(퀴즈·복습), ⑨ 팀, ⑬ AI 활용(Spring AI·챗봇·RAG) |
| 의존 spec | UX-8 (흐름 단원 V77·API), WP-15 (Spring AI 챗봇·RAG), WP-9 (면접·자소서), WP-8 (공고), WP-7 (학습 루프·연속 기록), UX-7 (직무·목표 V75, StartGuideCard), UX-10 (첫 입장 기능 지도) |
| 관련 이슈 | #575 (B 넘겨주기, 12-21 넘겨주기 없음으로 닫음) |
| 승인 | 김동환 2026-12-21 사전 위임 ("기준을 채운 spec은 자체 APPROVED", 레인 fr-1c·fr-1e 기동 승인). 기준: 결정 1~24를 모두 AC나 범위 밖에 대응, 묶음마다 AC 15개 이하·[필수]/[나중] 표시, 0절 파일 소유에 겹침 없음 |

## 1. 목적

12-21 진단: 기능은 거의 다 있지만 **한 분석 화면에 몰려 있어 순서가 보이지 않는다**. 조사 요점은 "코드를 설명해 주는 서비스는 많고 **설명하게 만드는** 서비스는 없다"이다 (기획서 7.12, 로컬 조사 보고서 `.harness/reports/왜이코드 연관 서비스 조사.md`).
그래서 분석 하나를 **방 네 개(한눈에 / 지도 / 배우기 / 말하기)** 로 나누고, 어느 방에서나 옆 서랍으로 개념 카드와 AI에게 묻기를 연다. 비회원은 샘플 흐름을 체험한 뒤 가입하고, 면접은 내 답변을 내 코드와 대조한다.

판단 기준: 그 화면이 **"설명할 수 있는 흐름 n/5"** 를 늘리는가.
성공 기준: 데모 계정으로 분석 하나를 열면 한눈에 방(대표 흐름 3~5개)이 보이고, 배우기 방에서 흐름 하나를 끝내면 대시보드 맨 위가 "설명할 수 있는 흐름 1/5"가 되며, 말하기 방에서 음성이나 글로 답하면 내 주장마다 "근거 있음 `파일:줄` / 코드에서 못 찾음 / 코드와 다름"과 항목 점수가 보인다.

### 1.1 나누기

| 로드맵 | 내용 | 결정 | AC | 브랜치 | 세션 |
|---|---|---|---|---|---|
| FR-1a | 분석 방 네 개·여정 막대·옆 서랍 틀·첫 화면·대기 화면·사실/해석 표시 | 2·3·8·23③ | AC1~AC14 | `feature/FR-1a-rooms` | 메인 |
| FR-1b | 체험 뒤 가입·가입 직후 3질문·말풍선 도움말 | 6·7 | AC15~AC26 | `feature/FR-1b-onboarding` | 메인 |
| FR-1c | 챗봇 서랍 내용·RAG 넓히기·방마다 답하는 방식 | 9·10·11 | AC27~AC40 | `feature/FR-1c-chat-rag` | 레인 `fr-1c` |
| FR-1d | 배우기 방·스텝퍼·모션 설정·선택 단원 | 23①②④ | AC41~AC52 | `feature/FR-1d-learn-room` | 메인 (FR-1a 뒤) |
| FR-1e | 말하기 방 면접: 답변↔코드 대조·꼬리 질문·받아쓰기·항목 점수 | 12·13·14 | AC53~AC66 | `feature/FR-1e-interview-match` | 레인 `fr-1e` · ✅ PR #595 (12/22) |
| FR-1f | 자소서↔코드↔면접 3방향·공고 → 빈칸·IT 뉴스 | 15·18·19 | AC67~AC77 | `feature/FR-1f-cover-job-news` | 메인 (FR-1e 뒤) |
| FR-1g | 대시보드 "설명할 수 있는 흐름 n/5"·스트릭·첫 여정 5칸 | 7(체크리스트)·20·21 | AC78~AC87 | `feature/FR-1g-dashboard` | 메인 또는 레인 |
| FR-1h | 팀 모듈 히트맵·개인 옵트인·작성×이해 지도 | 16·17 | AC88~AC98 | `feature/FR-1h-team-authors` | 메인 또는 레인 |

결정 4(문구 유지)·22(시장 자료만)는 구현이 없고 보고서·발표 자료(REL-1)에 쓴다. 결정 24(B 시안과의 관계)는 0.7절대로 넘겨주기 없이 A가 B 시안 토큰·부품 위에서 처리한다.

### 1.2 일정 (로드맵 정본)

12/21 계획 PR → 12/22 FR-1a(메인)·FR-1c·FR-1e(레인) 동시 → 12/22~23 FR-1d·FR-1g·FR-1b → 12/23 오전 FR-1f·FR-1h → 12/23 재배포·리허설 2(새 구조) → 12/24 발표.
**머지 순서 원칙**: FR-1a가 `AnalysisDetailView.vue`를 쪼개므로 FR-1d는 FR-1a 머지 뒤 시작한다. 나머지는 0.6절 파일 소유만 지키면 순서와 상관없다.

## 0. 공통 계약 (모든 묶음이 먼저 지킨다)

### 0.1 방 주소 (FR-1a가 만든다)

| 방 | 주소 | 이름(route name) | 들어가는 것 |
|---|---|---|---|
| 한눈에 | `/analyses/:id` | `analysis-overview` | 프로젝트 신분증(한 문장·스택·API 수, 지금 `ProjectGlance`·`AnalysisOverviewTab`), 대표 흐름 3~5개(지금 `FlowUnitHome` 목록), 진행 중이면 대기 화면 |
| 지도 | `/analyses/:id/map` | `analysis-map` | `?tab=structure`(기본)·`files`·`flows` 하위 보기 — 지금 탭 컴포넌트를 그대로 넣는다 |
| 배우기 | `/analyses/:id/learn` · `/analyses/:id/learn/:unitId` | `analysis-learn` · `analysis-learn-unit` | 흐름 단원 목록·단원 4단계(`?stage=&step=`), `?tab=concepts`·`quiz` 하위 보기 |
| 말하기 | `/analyses/:id/talk` | `analysis-talk` | 이 분석의 면접 질문·답 피드백(지금 `project-interview` 화면의 컴포넌트), 피치·자소서 링크 |

**옛 주소 별칭** (router `beforeEnter`·`redirect`, 옛 링크·북마크·알림이 깨지지 않게):

| 옛 주소 | 새 주소 |
|---|---|
| `/analyses/:id?tab=structure\|map\|files\|file\|flows\|flow` | `/analyses/:id/map?tab=<structure\|files\|flows>` (나머지 쿼리 `file`·`lines`·`tour`·`flow`(지도 겹치기) 유지) |
| `?tab=concepts\|concept\|quiz\|quizzes` | `/analyses/:id/learn?tab=<concepts\|quiz>` |
| `?flow=<unitId>&stage=&step=` (흐름 단원) | `/analyses/:id/learn/<unitId>?stage=&step=` |
| `?tab=interview` | `/analyses/:id/talk` |
| `?ask=1&conversation=` | 지금 방 + `?drawer=ask&conversation=` |
| `?glance=1`, `?tab=overview` | `/analyses/:id` |
| `?view=classic` | `/analyses/:id/map` (옛 탭 화면 대신) |
| `?sample=1` | 그대로 유지 (모든 방에서 샘플 모드) |

FE 링크 도우미 `utils/codeLink.js`·`utils/journeyNext.js`는 FR-1a가 새 주소로 바꾼다. 다른 묶음은 링크를 직접 만들지 말고 이 두 파일의 함수(`codeLink(analysisId, {fileId, lines})`, `roomLink(analysisId, room, query)` — FR-1a가 추가)를 쓴다.

### 0.2 옆 서랍 (틀은 FR-1a, 묻기 내용은 FR-1c, 카드 내용은 FR-1a)

- 상태는 주소에 둔다: `?drawer=ask|card` · `&conversation=<id>`(묻기) · `&card=<conceptId>`(카드). 닫으면 두 쿼리를 지운다.
- 틀 `components/analysis/room/SideDrawer.vue` (FR-1a): 640px 이상 오른쪽 서랍, 미만은 아래 시트(지금 `MemberStatusDrawer` 방식, Reka Dialog). 탭 두 개 "개념 카드"·"AI에게 묻기". 비회원은 묻기 탭 대신 가입 안내.
- 서랍이 묻기 패널에 넘기는 **맥락 props** (FR-1c가 `CodeQaPanel.vue`에서 받는다. 그 전에는 모르는 prop이라 무시된다):

```js
// <CodeQaPanel :analysis-id="id" :context="drawerContext" />
drawerContext = {
  room: 'OVERVIEW' | 'MAP' | 'LEARN' | 'TALK',
  fileId: Number | null, startLine: Number | null, endLine: Number | null, // 지도에서 고른 파일·줄
  nodeId: String | null,            // 지도 노드 (모듈·층·API)
  flowUnitId: Number | null, stepOrder: Number | null, // 배우기 방 지금 단계
  quizQuestionId: Number | null,    // 배우기 방에서 풀고 있는 문항 (되묻기 판단용)
  conceptId: Number | null,
}
```

- 카드 탭 `components/analysis/room/DrawerConceptCard.vue` (FR-1a): 개념 카드 요약·내 코드 등장 줄·"카드 화면으로" 링크. 다른 묶음이 카드를 서랍으로 열 때는 `openCard(conceptId)`(FR-1a가 `composables/useRoomDrawer.js`에 둔다)를 부른다.

### 0.3 예약 LLM 단계 (FR-1c가 **첫 커밋**에 전부 넣는다)

다른 묶음은 `LlmStage.java`·`LlmSchemas`·`MockLlmClient.java`·`fixture-provenance.json`·`MockLlmClientTest`·`LlmSchemasTest`·`PromptTemplatesTest`를 고치지 않는다. 자기 단계의 **프롬프트 본문**(`prompts/<stage>/*.md`)과 **fixture 내용**만 자기 PR에서 고친다 (FR-1c가 넣은 자리 표시를 덮어씀). 스키마 필드는 아래로 고정하고, 바꿔야 하면 FR-1c 레인에 SendMessage로 요청한다.

| 단계 (`key()`) | 쓰는 묶음 | 입력 | 출력 스키마 요점 |
|---|---|---|---|
| `QA_COACH` (`qa_coach`) | FR-1c | 질문, 맥락, 검색 조각(코드·카드·기록), 풀고 있는 문항(정답 제외) | `{ "reply": str, "hint": str, "askBack": str, "citations": [{ "kind": "CODE\|CARD\|NCS\|RECORD", "ref": str, "fileId": int?, "startLine": int?, "endLine": int?, "conceptId": int? }] }` |
| `INTERVIEW_CLAIMS` (`interview_claims`) | FR-1e | 질문, 답변 글 | `{ "claims": [{ "text": str, "query": str }] }` (최대 5개) |
| `INTERVIEW_MATCH` (`interview_match`) | FR-1e·FR-1f | 질문, 답변, 주장별 검색 조각, (FR-1f) 자소서 문장 | `{ "verdicts": [{ "claim": int, "verdict": "SUPPORTED\|NOT_FOUND\|CONTRADICTED", "fileId": int?, "startLine": int?, "endLine": int?, "reason": str }], "why": {"score": 0-5, "tip": str}, "tradeoff": {"score": 0-5, "tip": str}, "followUp": {"question": str, "fileId": int?, "startLine": int?, "endLine": int?}, "consistency": "SAME\|PARTIAL\|DIFFERENT\|NONE" }` |
| `CUSTOM_UNIT` (`custom_unit`) | FR-1d | 고른 파일 1~5개 요약·요청 경로 조각 | UX-8 `flow_unit` 스키마의 `steps` 형식과 같게 `{ "title": str, "oneLine": str, "steps": [{ "order", "fileId", "symbol", "startLine", "endLine", "sentence", "why" }] }` |
| `COVER_LETTER_QUESTION` (`cover_letter_question`) | FR-1f | 자소서 문장·코드 근거 라벨 | `{ "questions": [{ "question": str, "sentenceIndex": int, "keyPoints": [str] }] }` (3개) |
| `NEWS_TAG` (`news_tag`) | FR-1f | 뉴스 제목 최대 20개, 시드 개념 키 목록 | `{ "tags": [{ "index": int, "conceptKeys": [str] }] }` |

받아쓰기는 LLM 단계가 아니다. FR-1e가 `llm/speech/SpeechToTextClient`(인터페이스, `EmbeddingClient`와 같은 방식)와 `OpenAiSpeechToTextClient`·`MockSpeechToTextClient`를 새로 만든다.

### 0.4 DB·에러 코드·API 문서

- **마이그레이션 번호는 미리 나누지 않는다.** PR 직전 `node scripts/next-migration.mjs`로 잡고, 다른 묶음이 먼저 머지해 겹치면 `git mv`로 이름(번호)만 바꾼다 (규칙 4 예외). 배포는 12/23에 모두 머지한 뒤 한 번 하므로 순서 문제는 없다.
- **에러 코드 접두어**: FR-1b `ONBOARD_`, FR-1c `QA_`(기존 뒤 번호), FR-1d `ANALYSIS_038~`, FR-1e `INTERVIEW_004~`·`SPEECH_`, FR-1f `COVER_LETTER_`(기존 뒤)·`NEWS_`·`JOB_`(기존 뒤), FR-1g 없음(조회만), FR-1h `TEAM_`(기존 뒤). `ErrorCode.java`·`docs/conventions.md` 3절 표는 줄 추가 충돌만 나므로 먼저 머지한 쪽 기준으로 푼다.
- `docs/api/openapi.json` 충돌은 손으로 풀지 않고 BE 테스트로 다시 만든다 (CLAUDE.md).

### 0.5 Mock·실호출

기본 `llm.provider=mock`으로 모든 AC가 통과해야 한다 (규칙 6). 받아쓰기도 mock이 기본이고 실제 OpenAI 호출은 사람이 `prompt-evaluator`로만 한다. 새 외부 데이터(뉴스)는 `data/datasets.json`에 먼저 등록한다 (규칙 11).

### 0.6 파일 소유 (같은 파일을 두 묶음이 고치지 않는다)

| 파일·폴더 | 소유 | 다른 묶음은 |
|---|---|---|
| `views/AnalysisDetailView.vue`(쪼개서 방 View로), `router/routes/analysis.js`, `views/analysis/rooms/*`(새), `components/analysis/room/*`(새: `RoomLayout`·`JourneyRail`·`SideDrawer`·`DrawerConceptCard`·`FactBadge`), `composables/useRoomDrawer.js`, `utils/codeLink.js`·`utils/journeyNext.js`, `components/analysis/flow/FlowSummaryLine.vue`(`JourneyBar.vue`는 #582에서 삭제), `scripts/lib/demo/scenes.mjs`, 진행 중 화면 부품(`AnalysisProgress*`) | FR-1a | 새 링크는 0.1절 함수로. 방 안에 넣을 부품은 자기 컴포넌트로 만들고 FR-1a(또는 FR-1d)가 방에 끼운다 |
| `components/analysis/flow/*`, `views/analysis/rooms/LearnRoom.vue`(FR-1a가 만든 뒤), `composables/useReducedMotion.js`, BE `analysis/flow/unit/*`·`FlowUnitMapper` | FR-1d | — |
| `components/analysis/CodeQaPanel.vue`·`CodeQaThreadList.vue`, BE `analysis/qa/*`, `llm/LlmStage.java`·`LlmSchemas`·`MockLlmClient.java`·`llm-schemas/*`·`fixture-provenance.json`(0.3절 예약) | FR-1c | 0.3절 단계의 프롬프트 본문·fixture 내용만 각 묶음 |
| `components/interview/*`(새 `voice/*` 포함), `views/interview/*`, BE `interview/*`(자소서 제외), `llm/speech/*`(새), `application.yml`의 `speech.*`·multipart | FR-1e | FR-1f는 FR-1e 머지 뒤 `interview/*`를 고친다 |
| BE `coverletter/*`, `job/*`, `news/*`(새), FE `components/coverletter/*`·`components/job/*`·`components/news/*`(새)·`router/routes/news.js`(새), `data/datasets.json` | FR-1f | — |
| `views/dashboard/DashboardView.vue`, `components/dashboard/*`(StartGuideCard 제외), BE `learning/*` | FR-1g | — |
| `views/onboarding/*`(새), `components/onboarding/*`(새: `CoachMark`·`useCoachMarks`), `components/dashboard/StartGuideCard.vue`, BE `user/onboarding/*`(새) | FR-1b | 코치마크를 붙일 자리는 `data-coach="<key>"` 속성만 자기 파일에 단다 |
| BE `team/*`, FE `views/team/*`·`components/team/*` | FR-1h | — |
| B 영역: `views/SignupView.vue`, `layouts/AppShell.vue`, `components/shell/*`, `components/common/*`, 랜딩 `views/landing/*`, 토큰·글꼴, 개념 카드 화면 `views/concept*` | B 영역이지만 FR-1에서는 A가 고친다 | 고치는 묶음 PR에서 @JoonseobKim 멘션(알림). B가 같은 파일을 진행 중이면(UX-9) `git merge origin/develop`로 먼저 받고 B 시안 모양을 유지한다 |

### 0.7 B 시안과의 관계 (결정 24, 12-21 넘겨주기 없음)

7.12는 "무엇이 어떤 순서로 어디에", B 시안(UX-9)은 "어떻게 보이나"를 정한다. A는 B 토큰·공통 부품만 써서 방·서랍·면접·팀 화면을 만들고, **B 시안과 파일이 겹치면 B 시안이 우선**이다. **12-21 사용자 "내가 다할거라서 넘겨주기는 없다"**: 방 네 개 주소와 첫 화면, 말풍선 도움말, 챗봇 서랍, 팀 히트맵 자리, UX-10과 겹치는 온보딩 5개(`WayFeatureMap`·`StartGuideCard`·`WayRoute`·`OnboardingSteps`·`HelpStartView`)를 하나의 온보딩으로 묶는 일까지 A가 B 시안(UX-9) 토큰·부품으로 직접 한다. 넘겨주기 이슈 #575는 닫았다.

## 2. 수용 기준

> 테스트 이름에 AC 번호를 넣는다. [필수] = 시연 6장면·리허설 2에 보이는 것, [나중] = 밀리면 빼는 것 (빼면 follow-up 이슈).

### 2.1 FR-1a 분석 방 네 개

| ID | 표시 | Given | When | Then |
|---|---|---|---|---|
| AC1 | 필수 | 끝난 분석 | `/analyses/:id`를 열면 | 한눈에 방: 한 문장·스택·API 수·대표 흐름 3~5개(흐름 단원 목록 앞 5개)가 보이고, 흐름을 누르면 `/learn/:unitId`로 간다 |
| AC2 | 필수 | 끝난 분석 | 지도·배우기·말하기 주소를 각각 열면 | 각 방이 자기 주소로 그려지고 브라우저 뒤로 가기로 방 사이를 오간다 |
| AC3 | 필수 | 옛 주소(0.1절 별칭 표 10줄) | 열면 | 표의 새 주소로 바뀌고 나머지 쿼리(`file`·`lines`·`tour`·`conversation`·`sample`)가 유지된다 (router 단위 테스트, 별칭마다 한 줄) |
| AC4 | 필수 | 어느 방이든 | 화면 왼쪽에 | 여정 막대: 방 네 개, 지금 방 표시, "다음 할 일" 한 줄(`journeyNext` 결과)이 고정된다. 640px 미만은 위쪽 가로 막대 |
| AC5 | 필수 | 어느 방이든 회원 | 길잡이 버튼을 누르면 | 옆 서랍이 열리고 주소에 `?drawer=ask`가 붙는다. 닫으면 지워지고, 그 주소로 새로 열어도 서랍이 열린 채 시작한다 |
| AC6 | 필수 | 지도 방에서 파일·줄을 고른 상태 | 서랍 묻기를 열면 | `CodeQaPanel`에 0.2절 `context`(room `MAP`, fileId, 줄)가 넘어간다 (컴포넌트 테스트) |
| AC7 | 필수 | 개념 이름 링크(배우기 방 개념·지도 패널) | 누르면 | 화면을 옮기지 않고 서랍 카드 탭(`?drawer=card&card=<id>`)에 카드 요약·내 코드 등장 줄이 보인다 |
| AC8 | 필수 | 분석 진행 중 | `/analyses/:id`를 열면 | 대기 화면: 스택·한 줄 요약이 저장되는 대로 먼저 보이고, 층 → API → 흐름 순으로 채워진 것만 보인다(이미 응답에 있는 값만, 새 BE 없음). 예측 질문 하나("API가 몇 개일까?")를 고르면 끝난 뒤 정답과 비교한다 |
| AC9 | 필수 | 스택·API·구조·흐름 단계처럼 코드에서 뽑은 값 | 방에 보일 때 | `FactBadge` "코드에서 확인"이 붙고, AI 설명 글에는 "AI 설명" 표시가 붙는다 (모든 방 같은 모양) |
| AC10 | 필수 | 시연 스크립트 | `node scripts/demo.mjs --ci`를 돌리면 | 장면 2~4·7이 새 주소·선택자로 통과한다 (`scenes.mjs` 갱신, `[role=tablist][aria-label="분석 결과"]` 의존 제거) |
| AC11 | 필수 | 샘플(`?sample=1`) 비회원 | 방 네 개를 열면 | LLM 호출 없이 보이고 서랍은 카드 탭만, 말하기 방은 "가입하고 답해 보기" 안내 |
| AC12 | 필수 | `AnalysisDetailView.vue` | 쪼갠 뒤 | 방 View 4개 + `RoomLayout`으로 나뉘고 각 파일 500줄 이하, 지금 탭 컴포넌트는 고치지 않고 재사용 |
| AC13 | 나중 | 분석 진행 중 | 지도가 채워질 때 | 층·API·흐름이 들어오는 순서로 지도 노드가 나타나는 움직임 (모션 끄기면 바로). **12-22 #579에서 층·API만 넣음** (10절) |
| AC14 | 필수 | 앱 안의 분석 링크(19개 파일) | 누르면 | 새 주소로 바로 간다 (별칭을 거치지 않음, `codeLink`·`roomLink` 사용) |

### 2.2 FR-1b 체험 뒤 가입·3질문·말풍선 도움말

| ID | 표시 | Given | When | Then |
|---|---|---|---|---|
| AC15 | 필수 | 비회원 | 랜딩 "샘플 흐름 따라가 보기"를 누르면 | 공개 샘플 분석의 흐름 단원 하나가 4단계로 열린다(LLM 호출 없음, 저장 없음). 흐름 단원 목록·상세 GET이 공개 샘플이면 비회원에게 열린다 |
| AC16 | 필수 | 비회원 체험 중 | 확인 문제를 풀면 | 화면에서 채점한다(지금 `SampleQuiz` 방식) |
| AC17 | 필수 | 비회원 체험 중 | "내 말로 설명"·"결과 저장"·"내 코드 넣기"를 누르면 | 가입 화면으로 가고 가입 뒤 같은 체험 자리로 돌아온다(`redirect`. "내 코드로 해 보기"·"내 코드 넣기"는 분석 요청으로, UX-17 AC41) |
| AC18 | 필수 | 막 가입한 회원 | 첫 로그인 때 | `/welcome` 3질문: ① 목표 직무(기존 `CareerRolePicker`·`saveCareerGoal`) ② 내 프로젝트가 있나(있다 → 분석 시작, 없다 → 샘플 흐름) ③ 코드 3줄을 보고 자가 진단 → `updateMe({level})` |
| AC19 | 필수 | 3질문 | 건너뛰면 | 대시보드로 가고 다시 묻지 않는다(BE에 완료 시각 저장, PC를 바꿔도 같음) |
| AC20 | 필수 | 가입 폼 | 열면 | 수준 고르기가 없다 (B 영역 `SignupView.vue`를 FR-1b가 고치고 PR에서 멘션, 기본 수준은 3질문 ③이 정함) |
| AC21 | 필수 | 3질문을 마친 첫 로그인 | 화면에 | 말풍선 도움말이 핵심 4개만 차례로: 분석 시작 → 지도 → 첫 흐름 → 오늘의 길. 말풍선마다 "바로 해 보기"(그 자리로 이동)·"다음"·"그만 보기" |
| AC22 | 필수 | 핵심 4개를 본 회원 | 다른 화면을 처음 열면 | 그 화면의 말풍선 하나만 한 번 보인다 (`data-coach` 자리, 본 기록 BE 저장) |
| AC23 | 필수 | 도움말 메뉴 | "도움말 다시 보기" | 본 기록을 지우고 핵심 4개부터 다시 |
| AC24 | 나중 | 말풍선 | 보일 때 | 길잡이 캐릭터(UX-9 시안 부품을 FR-1b가 씀)가 말풍선을 띄운다. 캐릭터가 없으면 글 말풍선만 |
| AC25 | 필수 | 키보드·화면 읽기 | 말풍선이 뜨면 | 포커스가 말풍선으로 가고 Esc로 닫히며 `aria-describedby`로 대상과 연결된다 |
| AC26 | 필수 | API | `GET·PUT /api/users/me/onboarding` | `{welcomeDoneAt, hasProject, coachSeen: [key]}` 읽기·쓰기 (본인만. PUT 요청은 `welcomeDone`·`hasProject`·`coachSeen` 중 보낸 것만 바꾼다, 3절) |

### 2.3 FR-1c 챗봇 서랍·RAG

| ID | 표시 | Given | When | Then |
|---|---|---|---|---|
| AC27 | 필수 | FR-1c 첫 커밋 | 넣으면 | 0.3절 6단계가 `LlmStage`·스키마·fixture·프롬프트 자리 표시·fixture 출처와 함께 들어가 기존 `LlmStage.values()` 검사 테스트가 통과한다 |
| AC28 | 필수 | 질문 요청에 `room`·`context` | `POST /api/analyses/{id}/questions` | 저장된 질문에 방·맥락이 남고, 맥락의 파일·줄·흐름 단계가 검색 조각 맨 앞에 들어간다 |
| AC29 | 필수 | 이 분석에 연결된 개념 카드 | 질문이 그 개념과 맞으면 | 답 출처에 `kind=CARD` 카드(최대 2장)와 NCS 단위 이름이 함께 나오고 "내 코드 여기 + 이 개념 카드" 형식으로 답한다 |
| AC30 | 필수 | 내 오답·설명 통과 흐름·수준 | 질문하면 | 본인 기록만 맥락에 들어가고(`kind=RECORD`), 다른 사람 기록은 들어가지 않는다 (권한 테스트) |
| AC31 | 필수 | 남의 공개 분석 | 질문하면 | 지금처럼 선정 파일 조각만 검색한다 (결정 26 유지) |
| AC32 | 필수 | 한눈에·지도·말하기 방 | 질문하면 | 바로 답하고 근거 줄(`파일:줄`)을 붙인다 (기존 QA 단계) |
| AC33 | 필수 | 배우기 방 + 풀고 있는 문항(`quizQuestionId`) | 질문하면 | `QA_COACH`로 정답 대신 되묻기(`askBack`)·힌트를 준다 |
| AC34 | 필수 | 배우기 방 답 | 정답 보기 문장이나 문항 해설과 15자 이상 겹치면 | 응답 검사가 막고 한 번 다시 만든다. 또 겹치면 "힌트만 드릴게요" 고정 문구 (규칙 기반, LLM 없음) |
| AC35 | 필수 | 좋은 답 | "복습에 넣기" | 출처 카드가 내 복습 계획에 들어간다(기존 복습 계획 API) |
| AC36 | 나중 | 좋은 답 | "카드로 저장" | 출처 카드의 내 메모에 질문·답 요약이 붙는다(기존 내 카드 메모 API, 없으면 FR-1c가 만든다) |
| AC37 | 필수 | 서랍 묻기 | 열면 | 지금 방 이름과 맥락 칩("지도 · `AuthService.java:42-60`")이 보이고 칩을 지우면 맥락 없이 묻는다 |
| AC38 | 필수 | 하루 한도·비상 스위치 | 기존과 같이 | `QA_429`·`QA_502`·`QA_409` 그대로, 되묻기도 한 번으로 센다 |
| AC39 | 필수 | mock | 모든 방 | fixture로 결정적 답, `kind`별 출처가 하나씩 나오는 fixture |
| AC40 | 나중 | 카드·NCS 조각 | 임베딩 | 카드 요약을 `code_chunk_embeddings`와 같은 방식으로 미리 임베딩해 재정렬 (mock·키 없으면 키워드만) |

### 2.4 FR-1d 배우기 방

| ID | 표시 | Given | When | Then |
|---|---|---|---|---|
| AC41 | 필수 | 흐름 단원 목록 | 배우기 방을 열면 | 추천 순서로 보이고 "다음 추천" 하나가 크게, 나머지도 잠그지 않고 누를 수 있다 |
| AC42 | 필수 | 흐름 따라 읽기 | 단계를 넘기면 | 스텝퍼: 지금 단계 코드 줄과 지도 노드가 같은 색으로 강조되고 ←/→ 키로 넘긴다 |
| AC43 | 필수 | 모션 끄기 | `?motion=off`이거나 설정이 꺼짐이거나 OS 동작 줄이기 | 모든 방의 움직임이 멈춘다 (`useReducedMotion`이 셋 다 본다, 설정은 localStorage `vn.motion`) |
| AC44 | 필수 | 근거 줄이 없는 AI 문항 | 확인 문제·퀴즈에 | 보이지 않는다 (흐름 확인·분석 퀴즈 둘 다) |
| AC45 | 필수 | 흐름 확인·설명 화면 | 보일 때 | 코드에서 뽑은 단계는 "코드에서 확인", AI 문장은 "AI 설명" 표시 (FR-1a `FactBadge`) |
| AC46 | 필수 | 지도 방에서 모듈이나 파일 1~5개를 고름 | "이 코드로 단원 만들기" | `POST /api/analyses/{id}/flow-units/custom` 202, `CUSTOM_UNIT`로 단원이 생기고(출처 `CUSTOM`) 같은 4단계(읽기 → 확인 3문항 → 내 말로 → 면접 질문)를 쓴다 |
| AC47 | 필수 | 선택 단원 | 하루 3개를 넘기면 | `ANALYSIS_038` 429, 고른 파일이 0개·6개 이상이면 400 |
| AC48 | 필수 | 선택 단원 | 목록에 | 자동 흐름과 구분 표시("내가 고른 코드"), 설명 통과하면 n/5에 함께 센다 |
| AC49 | 필수 | 배우기 방 하위 보기 | `?tab=concepts`·`quiz` | 개념·퀴즈 탭이 배우기 방 안에서 그대로 동작 |
| AC50 | 나중 | 시드 개념 카드 상위 10~15개 | 서랍 카드에서 | 순서·상태를 보이는 짧은 애니메이션(카드 그림 데이터 `animation`), 모션 끄기면 정지 그림. 12-22 #591 구현: 그림 데이터는 카드 API·DB 대신 FE `components/analysis/room/conceptPictos.js`(시드 카드 이름 → `animation` 줄·칸, 15장)에 두고 `ConceptPicto`가 칸을 차례로 한 번 나타나게 한다(✓ 통과·✗ 막힌 곳 글자 + 줄마다 한 문장, 결정로그 12-22). 이름이 시드 카드에 있는지는 `conceptPictos.spec.js`가 원본으로 확인 |
| AC51 | 필수 | 흐름 완료 | 설명 통과 | 축하는 이때만(결정 21), 모션 끄기면 글로만 |
| AC52 | 나중 | 스텝퍼 | 지도 겹치기 | 배우기 방 옆에 작은 지도를 띄워 지금 노드를 보인다. 12-22 #591 구현: 흐름 읽기 단계 순서도 위에 `FlowMiniMap`(층 네 줄 FE·Controller·Service·DB/Mapper, 지금 층 길 주황 + "지금"·지나온 층 "지나옴", 요청 점 0.42초 한 번 이동, 1024 미만 가로 네 칸·점 없음) |

### 2.5 FR-1e 말하기 방 면접

| ID | 표시 | Given | When | Then |
|---|---|---|---|---|
| AC53 | 필수 | 면접 답변 제출 | 피드백이 끝나면 | `INTERVIEW_CLAIMS`로 기술 주장 최대 5개를 뽑고 주장마다 내 저장소에서 조각을 찾아 `INTERVIEW_MATCH`로 판정한다 |
| AC54 | 필수 | 판정 | 화면에 | 주장마다 "근거 있음 `파일:줄`(누르면 지도 방 그 줄) / 코드에서 못 찾음 / 코드와 다름" |
| AC55 | 필수 | `SUPPORTED` 판정 | 줄 범위가 찾은 조각 밖이면 | 코드 검사가 `NOT_FOUND`로 바꾼다 (근거 일치는 코드가 판정) |
| AC56 | 필수 | 항목 점수 | 답변마다 | 근거 일치(코드 계산: SUPPORTED 1·NOT_FOUND 0.5·CONTRADICTED 0 평균 × 5)·왜·트레이드오프(LLM 0~5)·전달력(음성만, 0~5) 막대와 합계(100점 환산). 기존 GOOD/PARTIAL/WEAK도 유지 |
| AC57 | 필수 | `followUp`에 근거 줄이 있으면 | 피드백 화면 | 그 코드에서 만든 꼬리 질문을 보이고 바로 답할 수 있다(기존 꼬리 질문 저장 `follow_up_of` 재사용) |
| AC58 | 필수 | 음성으로 답하기 | 처음 누르면 | 녹음 동의·"음성은 받아쓰기를 위해 OpenAI로 보내져요. 왜이코드 서버에는 음성을 저장하지 않아요(OpenAI는 남용 감시로 최대 30일 보관할 수 있어요)" 고지, 동의해야 녹음 (12-22 PR 리뷰: "바로 지워진다"는 OpenAI 보관 정책과 달라 고침). **UX-17 (12-23)**: 코드 이름을 함께 보낸다고도 알린다(질문은 말하지 않은 정답이 섞여 보내지 않는다, UX-17 AC31). 마이크가 켜지기 전에는 "아직 말하지 마세요", 녹음 중에는 소리 크기 막대, 3초 조용하면 안내 |
| AC59 | 필수 | 녹음 끝 | 보내면 | `POST /api/interview-questions/{questionId}/transcriptions`(multipart `audio`, webm·ogg·mp4·m4a, 10MB·3분 이하) → `{text, durationSeconds}`, 서버는 음성을 디스크에 쓰지 않고 응답 뒤 버린다. 3분은 브라우저가 보낸 길이가 아니라 서버가 파일에서 잰 실제 길이(Opus 패킷·AAC 샘플 수, 1초 여유)로 지키고, 잴 수 없는 파일은 `SPEECH_400` (12-22 Codex 리뷰). **UX-17 (12-23)**: 응답에 `sample`(예시 글 여부)을 더했다. 받아쓰기 요청에 질문·근거의 영어 이름만 도움 글로 넣고(질문 글은 넣지 않는다, AC31) `chunking_strategy=auto`를 쓴다(공급자가 400으로 거절하면 둘을 빼고 한 번 더). 소리가 전혀 없거나 1초 미만이면 보내지 않는다 |
| AC60 | 필수 | 받아쓴 글 | 화면에 | 고칠 수 있는 글 상자로 보이고 보내면 일반 답변과 같은 피드백·대조를 탄다(`source=VOICE`) |
| AC61 | 필수 | 음성 답변 | 전달력 | 브라우저가 잰 말 속도(음절/분)·3초 이상 침묵 수·군말 수(받아쓴 글에서 "음·어·그·약간·이제" 규칙)를 답변과 함께 보내고 점수에 쓴다 |
| AC62 | 필수 | 받아쓰기 | 하루 20회를 넘기면 | `SPEECH_429`, 형식·길이 오류 `SPEECH_400`, 크기 `SPEECH_413`(또는 공통 413), 공급자 실패 `SPEECH_502`(횟수 차감 없음). 같은 회원의 받아쓰기가 진행 중인데 또 보내면 기다리게 하지 않고 `SPEECH_409`(한도 직전 동시 요청도 하나만 통과). 음성을 메모리에만 두므로 동시에 받는 multipart 업로드는 `app.multipart.max-concurrent`(8)개까지이고 넘치면 공통 429 `COMMON_429` |
| AC63 | 필수 | mock | 받아쓰기 | `MockSpeechToTextClient`가 fixture 글을 돌려주고 실제 호출이 없다. 이때 `sample=true`라 화면이 "연습용 서버라 실제 목소리 대신 예시 글을 넣었어요"라고 알린다 (UX-17) |
| AC64 | 필수 | 막힌 답(합계 40점 미만) | 피드백 아래 | "이 흐름 다시 배우기"(배우기 방 그 단원)·"복습에 넣기" 버튼 |
| AC65 | 나중 | 마이크 없는 브라우저 | 음성 버튼 | 숨기고 글 답변만 |
| AC66 | 필수 | 비용 | 받아쓰기·대조 | `llm_usage_logs`에 단계별로 남고 하루 토큰 예산·비상 스위치를 따른다 |

### 2.6 FR-1f 자소서·공고·뉴스

| ID | 표시 | Given | When | Then |
|---|---|---|---|---|
| AC67 | 필수 | 코드 근거 검사를 끝낸 자소서 | "이 자소서로 면접 질문" | `COVER_LETTER_QUESTION`로 강조 문장 3개에서 질문 3개를 만들어 말하기 방 목록에 "자소서" 표시로 넣는다 |
| AC68 | 필수 | 자소서 질문에 답함 | 대조할 때 | `INTERVIEW_MATCH`에 자소서 문장이 들어가 `consistency`(같은 이야기 / 일부 / 다름)를 보인다 |
| AC69 | 필수 | 자소서 문장 | 화면에 | 문장 ↔ 코드 근거 ↔ 내 면접 답변을 한 줄로 잇는 3방향 표 |
| AC70 | 필수 | 목표 공고가 있는 회원 | 분석의 공고 대조를 열면 | 요구 스킬마다 내 코드 근거(`파일:줄`)·이해도(설명 통과·퀴즈) · 빈칸이면 개념 카드·흐름 단원 추천 (기존 `job-focus` 응답을 넓힘) |
| AC71 | 필수 | 빈칸 스킬 | "채우러 가기" | 서랍 카드나 배우기 방 그 단원으로 |
| AC72 | 필수 | 공채속보 API | 조건 확인 | 지금 키·사용 조건(개인 키 자동승인인지)을 `docs/산출물/09-데이터셋.md`·WP-8 spec에 적는다 (코드 변경 없을 수 있음) |
| AC73 | 필수 | 뉴스 출처 | 등록 | Hacker News API·기업 기술블로그 RSS(목록은 `data/datasets.json`, 라이선스 칸: 제목·링크·발췌 200자만, 언론 제외) |
| AC74 | 필수 | 주기 수집(3시간) | 돌면 | `news_items`에 제목·링크·발췌·발행 시각을 쌓고 `NEWS_TAG`로 시드 개념 키를 붙인다 (mock fixture, 같은 링크 중복 없음) |
| AC75 | 필수 | 회원 | `GET /api/news?limit=20` | 최신순, 내 분석 개념과 겹치는 글이 위, 글마다 연결된 개념 칩. 누르면 원문 새 창 |
| AC76 | 필수 | 뉴스 화면 | `/news` | 목록과 개념 칩(서랍 카드로 열기). 메뉴 항목도 FR-1f가 넣는다 |
| AC77 | 나중 | 대시보드 | 뉴스 3개 | FR-1g 머지 뒤 한 줄로 끼움 |

### 2.7 FR-1g 대시보드

| ID | 표시 | Given | When | Then |
|---|---|---|---|---|
| AC78 | 필수 | 회원 | 대시보드를 열면 | 맨 위 주 지표 "설명할 수 있는 흐름 n/5": n = 내 분석들에서 설명 통과한 흐름 단원 수(자동·선택 단원 모두, 같은 단원 한 번), 5 = 목표 |
| AC79 | 필수 | n ≥ 5 | 지표 | "5/5 달성" 뒤 다음 목표 10 (n/10) |
| AC80 | 필수 | 주 지표 아래 | 보조 | 퀴즈 정답률(최근 14일)·복습 유지율(최근 14일 복습 정답률). 읽은 양은 주 지표에 쓰지 않는다 |
| AC81 | 필수 | API | `GET /api/users/me/learning-summary` | `explainableFlows {explained, goal}`·`quizAccuracy14d`·`reviewRetention14d`·`freezesLeft`(AC82, 달력에만 있던 값), `onboarding`에 `flowRead`·`flowExplained`·`reviewDone`(AC84) 필드 추가 (기존 필드 유지) |
| AC82 | 필수 | 연속 기록 | 대시보드 위쪽 | 연속 n일·이번 달 남은 쉼(프리즈) 수 카드 (기존 BE 값 `streak`·`freezesLeft`) |
| AC83 | 필수 | 축하 | 언제 | 흐름 완료·7일 연속 때만. 3·14·30일 등 다른 마일스톤 연출은 끈다 (XP·리그·리더보드 없음) |
| AC84 | 필수 | 첫 여정 | 대시보드 | "첫 여정 5칸" 체크리스트: 분석 시작 → 지도 보기 → 첫 흐름 읽기 → 첫 설명 통과 → 오늘의 길 복습 하나 (지금 `OnboardingSteps`를 바꿈), 다 채우면 접힌다 |
| AC85 | 필수 | 대시보드 순서 | 위에서부터 | 주 지표 → 연속 기록 → 이어 하기 → 오늘의 길 → 내 프로젝트 (나머지는 접힘) |
| AC86 | 필수 | 시연 장면 6 | `today-panel` | 선택자 유지 |
| AC87 | 나중 | 주 지표 | 누르면 | 흐름별 상태(설명 통과·진행 중·안 함) 목록 |

### 2.8 FR-1h 팀

| ID | 표시 | Given | When | Then |
|---|---|---|---|---|
| AC88 | 필수 | 팀 프로젝트 | 팀 화면 기본 | 이름 없는 모듈×영역(FE·BE·통신·네트워크·CS·DB) 히트맵: 칸마다 이해 비율(설명 통과·퀴즈), 순위표 없음 |
| AC89 | 필수 | API | `GET /api/teams/{id}/projects/{projectId}/heatmap` | 칸 목록 `{module, area, understood, total}`, 사람 이름·아이디 없음 (응답 검사 테스트) |
| AC90 | 필수 | 회원 | "내 레이더" | 나 vs 내 역할 요구선 레이더는 본인만 본다 (`GET .../me/radar`, 남의 것 403) |
| AC91 | 필수 | 팀원 비교 | "자세히 공유" 켠 사람만 | 팀원별 상태에 나온다 (`PUT /api/teams/{id}/me/share-detail {enabled}`), 기본 꺼짐. 기존 팀원별 상태 화면도 이 설정을 따른다 |
| AC92 | 필수 | git 주소로 분석한 팀 프로젝트 | "만든 사람 불러오기" | GitHub API로 핵심 파일(흐름 단계 파일, 최대 30개)의 커밋 작성자를 가져와 팀원 GitHub 아이디와 짝지어 "누가 만들었나" 초안을 채운다 |
| AC93 | 필수 | 초안 | 담당 지정 화면에서 | 팀이 확인·수정하고 저장하면 확정. zip 분석이면 직접 지정만 |
| AC94 | 필수 | GitHub 호출 | 한도·실패 | 한도(토큰이 있으면 공개 저장소에 한해 2,000회/시, 없으면 60회/시, 12-23) 안에서, 실패하면 초안 없이 직접 지정 안내 (`TEAM_` 에러), 테스트는 가짜 HTTP |
| AC95 | 필수 | 작성 × 이해 | 팀 화면 | 모듈마다 만든 사람 수·설명 가능한 사람 수, "만든 사람만 아는 모듈"·"발표 버스 팩터 1" 표시 |
| AC96 | 필수 | 격차 | 모듈 | "이 흐름 단원 배정"(팀원에게 단원 추천)·"만든 사람에게 질문"(팀 게시판 글쓰기로 연결) 카드 |
| AC97 | 나중 | 코드 지도 | 겹치기 | 지도 방에서 작성×이해 색 겹치기 (12-22 #596: 팀 프로젝트 화면 "내 코드 지도에 겹쳐 보기" → `/analyses/:id/map?team=&teamProject=`, 코드 지도 위에 모듈별 만든 사람 수·설명할 수 있는 사람 수·격차 표시를 글자로 겹친다. 그래프 노드 색칠은 하지 않는다, 10절 FR-1h 결정 ⑩) |
| AC98 | 필수 | 팀원 GitHub 아이디 | 없을 때 | 팀 프로젝트 참여자 화면에서 본인이 입력 (`team_project_participants.github_login`) |

## 3. API 계약 요약

> 자세한 필드는 구현 PR에서 `openapi.json`이 정본이다. 아래는 묶음 사이에 맞춰야 하는 것만.

| 묶음 | 메서드·경로 | 요점 |
|---|---|---|
| FR-1b | `GET·PUT /api/users/me/onboarding` | 응답 `{welcomeDoneAt, hasProject, coachSeen: [str]}`. PUT 요청은 보낸 필드만 바꾼다 `{welcomeDone?: bool, hasProject?: bool, coachSeen?: [str]}`: `welcomeDone=true`는 처음 시각을 지키고(`false`는 그대로), `coachSeen`은 새로 본 key를 이미 본 것에 더한다(영문 소문자·숫자·`-`·`.` 40자 이하, 더한 뒤 100개 이하, 빈 배열이면 모두 지움). 400 `COMMON_400` |
| FR-1b | 기존 `GET /api/analyses/{id}/flow-units`·`/{unitId}` | 공개 샘플 분석이면 비회원 허용 (읽음·설명·만들기는 회원만) |
| FR-1c | 기존 `POST /api/analyses/{id}/questions` | 요청에 `room`(enum)·`context`(0.2절 객체) 추가, 응답에 `room`·`context`, 출처에 `kind`·`conceptId`·`ref`(카드·NCS 이름, 기록 요약) 추가 (기존 필드 유지, CODE 밖 출처는 파일·줄이 null) |
| FR-1d | `POST /api/analyses/{id}/flow-units/custom` | `{fileIds: [int] (1~5)}` 또는 `{modulePath: str}` → 202 `{unitId, status}`. 409 `ANALYSIS_033` = DONE 아님·전체 실행 끔·퀴즈 없음(확인 3문항을 담을 곳), 429 `ANALYSIS_038` |
| FR-1d | 기존 흐름 단원 응답 | `source: "ROUTE" \| "CUSTOM"`·`status: "PENDING" \| "DONE" \| "FAILED"`(선택 단원 생성 상태, 목록은 FAILED를 뺀다) 추가. 자동 흐름이 없어도(FLOWS SKIPPED) 선택 단원이 있으면 목록 `status`는 `DONE`. 화면은 상세를 2초마다 불러 PENDING을 기다린다. 선택 단원은 `method: "CUSTOM"`, `path` = 모듈 경로나 첫 파일 경로, 번호 101부터 |
| FR-1e | `POST /api/interview-questions/{questionId}/transcriptions` | multipart `audio` → `{text, durationSeconds}` |
| FR-1e | 기존 `POST /api/interview-questions/{questionId}/answers` | 요청에 `source: TEXT\|VOICE`, `delivery {syllablesPerMinute, longPauses, fillers}` 추가. 답변 응답에 `source`·`delivery`, `claims[] {text, verdict, evidence{fileId,path,startLine,endLine}?, reason}`·`rubric {evidence, why, tradeoff, delivery, total, whyTip, tradeoffTip}`(DONE이고 대조가 성공했을 때만, 아니면 null), 코드에서 나온 꼬리 질문은 기존 `feedback.followUp` 글을 바꾸고 근거 줄을 `feedback.followUpEvidence`로 (구현 12-22: 기존 꼬리 답 흐름 `follow_up_of`를 그대로 쓰려고) |
| FR-1f | `POST /api/cover-letters/{id}/interview-questions` | 202, 질문 3개 생성 |
| FR-1f | 기존 `GET /api/analyses/{id}/job-focus` | 스킬마다 `evidence[]`·`understood`·`cards[]`·`flowUnits[]` 추가 |
| FR-1f | `GET /api/news?limit=` | `[{id, source, title, url, excerpt, publishedAt, concepts: [{id, name}]}]` |
| FR-1g | 기존 `GET /api/users/me/learning-summary` | `explainableFlows`·`quizAccuracy14d`·`reviewRetention14d`·`freezesLeft`, `onboarding.flowRead·flowExplained·reviewDone` 추가 |
| FR-1h | `GET /api/teams/{id}/projects/{projectId}/heatmap`, `GET .../me/radar`·`GET .../members/{userId}/radar`(남의 것 403 `TEAM_024`), `PUT /api/teams/{id}/me/share-detail`, `PUT .../me/github-login`(AC98), `POST .../authors/sync`, `GET·PUT .../authors` | 3절 위 AC 대로 (10절 FR-1h 결정) |

## 4. DB 변경 (번호는 0.4절대로 PR 직전에 잡는다)

| 묶음 | 변경 |
|---|---|
| FR-1b | `user_onboarding(user_id PK, welcome_done_at, has_project, coach_seen JSON)` |
| FR-1c | `code_questions`에 `room VARCHAR(16) NULL`, `context JSON NULL` (출처 `kind`는 기존 citations JSON 안) |
| FR-1d | `analysis_flow_units`에 `source VARCHAR(8) NOT NULL DEFAULT 'ROUTE'`, `status VARCHAR(10) NOT NULL DEFAULT 'DONE'`(접수 즉시 `unitId`를 주려고 행을 PENDING으로 먼저 만든다), `created_by BIGINT NULL`(users FK SET NULL) — V78. FLOWS를 다시 돌려도 CUSTOM 단원은 남는다 |
| FR-1e | `interview_answers`에 `source VARCHAR(8) NOT NULL DEFAULT 'TEXT'`, `claims JSON NULL`, `rubric JSON NULL`, `delivery JSON NULL` (음성 원본 칼럼 없음) |
| FR-1f | `interview_questions`에 `cover_letter_id BIGINT NULL`, `news_items(id, source, url UNIQUE, title, excerpt, published_at, concept_keys JSON, created_at)` |
| FR-1g | 없음 (집계 조회만) |
| FR-1h | `team_project_participants`에 `github_login VARCHAR(39) NULL`, `team_file_authors(id, team_project_id, path, github_login, user_id NULL, commits, fetched_at, confirmed BOOLEAN)`. "자세히 공유"는 새 칼럼 없이 기존 `team_members.share_level = 'DETAIL'` (10절 FR-1h 결정 ①) |

## 5. 프론트엔드 요점

- 방 View: `views/analysis/rooms/{OverviewRoom,MapRoom,LearnRoom,TalkRoom}.vue` + `components/analysis/room/RoomLayout.vue`(여정 막대·서랍·방 머리). 지금 탭 컴포넌트·흐름 단원 컴포넌트는 그대로 넣는다.
- B 토큰·공통 부품(`components/common/*`)만 쓴다. 새 공통 부품이 필요하면 A 폴더에 둔다 (넘겨주기 없음).
- 모든 새 화면은 키보드·화면 읽기(포커스 이동·`aria-*`)와 640px 미만을 확인한다 (ui-verifier).

## 6. LLM

0.3절 표가 정본이다. 프롬프트는 `prompts/<stage>/common.md` 하나로 시작하고(수준별은 [나중]), 출력은 스키마 strict. 근거 줄은 프롬프트에 넣은 조각 범위 안만 남긴다(기존 QA 규칙). 평가 데이터는 프롬프트·fixture에 쓰지 않는다 (규칙 11).

## 7. 비용 추정 (gpt-4.1-mini, 12-14 O-1c 기준 대략)

- 질문 하나: 기존 QA와 같음 + 카드·기록 조각 1~2천 토큰.
- 면접 답변 하나: CLAIMS(입력 ~1천) + MATCH(입력 ~6천) ≈ 기존 피드백의 2배.
- 받아쓰기: 3분 이하 음성 1회. 하루 20회 한도.
- 선택 단원: 기존 흐름 단원 하나와 비슷, 하루 3개 한도.
- 뉴스 태깅: 3시간마다 제목 20개씩 최대 3회 (남은 글이 한 묶음보다 적으면 1회. 12-22 FR-1f 리뷰).

## 8. 테스트 계획

| 묶음 | 위치 | 종류 |
|---|---|---|
| FR-1a | `router/__tests__/analysisRooms.spec.js`(별칭 표), 방 View 컴포넌트 테스트, `scripts/demo.mjs --ci` | Vitest·E2E 스모크 |
| FR-1b | `OnboardingControllerTest`, `FlowUnitIntegrationTest`(공개 샘플), `views/onboarding/__tests__`, `components/onboarding/__tests__`(`CoachMark.spec.js`·`coachSpots.spec.js`), `StartGuideCard.spec.js` | MockMvc·Vitest |
| FR-1c | `CodeQuestionContextTest`(AC28)·`CodeQuestionKnowledgeTest`(AC29~31·33·34·38), `qa/CoachAnswerGuardTest`(AC34), `qa/CardEmbeddingRankTest`(AC40), `LlmSchemasTest`·`MockLlmClientTest`·`PromptTemplatesTest`(AC27·39), `CodeQaPanel.spec.js`(AC29·33·35~37) | MockMvc·단위·Vitest. 카드 고르기는 `ConceptCardRetrieverTest` 대신 통합 테스트(실제 DB의 카드·연결·NCS)로 본다 |
| FR-1d | `FlowUnitCustomControllerTest`, `useReducedMotion.spec.js`, 배우기 방 컴포넌트 테스트 | MockMvc·Vitest |
| FR-1e | `InterviewMatchServiceTest`, `TranscriptionControllerTest`(mock·크기·형식·한도), `VoiceAnswerRecorder.spec.js`(MediaRecorder 가짜) | MockMvc·단위·Vitest |
| FR-1f | `CoverLetterInterviewTest`, `NewsCollectorTest`(가짜 HTTP), `JobFocusTest` | MockMvc·단위 |
| FR-1g | `LearningSummaryServiceTest#AC78~`, `DashboardView.spec.js` | 단위·Vitest |
| FR-1h | `TeamHeatmapControllerTest`(이름 없음 검사), `GitHubAuthorFetcherTest`(가짜 HTTP), `TeamModulesTest`(모듈 이름 통일 #596), 팀 화면·지도 방 겹치기(`TeamMapOverlay`) 테스트 | MockMvc·Vitest |

## 9. 범위 밖

- 시선·표정 분석, 단어별 시각 받아쓰기(`whisper-1` 종료 예정), CLOVA (결정 13).
- XP·리그·리더보드 (결정 21), 팀 순위표 (결정 16).
- 언론 기사·요약 재게시 (결정 18), 서비스 도움말 검색 RAG (결정 10).
- 자체 사용자 테스트 (결정 22).
- 3D 장면 (결정 23②).
- 되돌리기 스위치 (결정 5): 새 구조만 남긴다. 옛 주소는 별칭으로만 살린다.

## 10. 결정 기록

- 12-21 인터뷰 결정 1~24: 기획서 7.12, 결정로그 12-21.
- 12-21 spec 정리(김동환 사전 위임): spec은 묶음별 8편 대신 **한 파일**(UX-8 방식)로 둔다 — 레인들이 같은 0절 계약을 한곳에서 본다. 마이그레이션 번호는 미리 나누지 않는다(0.4절). 예약 LLM 단계는 FR-1c 첫 커밋(0.3절).
- 12-21 FR-1c 구현: 카드·NCS·내 기록 출처는 LLM이 아니라 코드가 검색 결과로 붙인다(지어낸 카드 ID 방지). 맥락의 파일·줄은 요청에 `fileId`가 없을 때 붙인 파일처럼 쓰고, 흐름 단계는 못 쓰면(없음·선정 밖·줄 범위 밖) 조용히 건너뛴다. 코치 답이 정답·해설과 15자 이상 이어서 겹치면 같은 질문 안에서 1회 다시 만들고 또 겹치면 고정 문구(한도는 한 번). 맥락 칩은 FR-1-ui 4.3절대로 고른 것마다 ✕. AC36 카드 메모는 기존 `/api/concepts/{id}/note`(새 API 없음). AC40(나중)은 #586으로 미룬다.
- 12-21 FR-1c 리뷰 반영: 코치는 퀴즈를 풀 수 있는 회원(주인·팀 공유, `QuizService.canSolve`)만 쓰고, 아니면 일반 답 + 저장 맥락에서 문항을 뺀다(화면 힌트 모드 이름표는 `room=LEARN`이고 맥락에 문항이 남은 답에만). 응답 검사는 15자 겹침에 더해 정답 번호("2번"·"보기 2"·"정답은 2", "n번째"는 제외)와 4~14자 짧은 정답 보기를 통째로 옮긴 경우도 잡는다. 서랍에서 연 카드는 공개(PUBLISHED)만, 분석 연결 카드는 개념 탭과 같이 HIDDEN·주인이 숨긴 연결 제외. 맥락 칩에 "연 개념 카드"도 둔다.
- 12-21 FR-1a 구현 중 정함 (spec 범위 안의 세부, PR #584. 후속 #579 AC13·#582 리뷰 권장·#589 방 이동 때 풀던 퀴즈 보존):
  - 예전 route 이름 `analysis-detail`은 한눈에 방과 **같은 경로**의 이름 전용 기록으로 남긴다. 다른 묶음 파일(면접·팀·대시보드)의 `{ name: 'analysis-detail', query: { tab } }` 링크가 주소는 예전처럼 깔끔하고, 누르면 0.1절 별칭대로 새 방으로 간다. 주소로 들어오면 먼저 등록한 한눈에 방이 받는다.
  - `?glance=1`·`?tab=overview`는 한눈에 방으로 가고 "프로젝트 한눈에"는 접힌 채다 (신분증·대표 흐름이 첫 화면이라 펼친 채 둘 이유가 없다).
  - 서랍 묻기 대화 기억(닫았다 다시 열면 그 대화)은 분석 화면 하나에 한 칸이다. 다른 분석으로 옮기면 버린다 (UC-5 AC6 유지).
  - 방을 옮기면 방 화면을 새로 그린다 (`RouterView` key = 방 이름). 같은 방 안의 하위 보기(지도 3개·배우기 3개)는 한 번 연 것을 숨겨 두고 다시 부르지 않는다 (UC-5 D4 유지). 그래서 배우기 방에서 개념 연결을 바꾸면 지도 방 파일 보기는 돌아올 때 새로 불러온다.
    - 12-22 후속(#589): 방 화면은 계속 새로 그리고, 잃으면 안 되는 풀던 상태만 분석 화면이 살아 있는 동안 방 메모리(`useAnalysisRoom.js` `useRoomMemory`)에 둔다 — 샘플 퀴즈의 고른 답·채점, 회원 퀴즈 "한 문항씩"을 시작했는지(답·지금 문항은 기존 sessionStorage 초안)와 제출 뒤 정답 보기(채점 결과·보던 문항). 다른 분석으로 가거나 새로고침하면 버린다. 방 전체를 `KeepAlive`로 숨겨 두는 안은 숨긴 방의 폴링·낡은 데이터(위 "돌아올 때 새로 불러온다") 때문에 쓰지 않는다.
  - AC13 [나중] 진행 중 지도 노드 순서 움직임은 이번 PR에 넣지 않고 follow-up 이슈로 남긴다.
  - 방을 옮기거나(여정 막대) 배우기 방에서 단원·단계를 옮겨도 `drawer`·`conversation`·`card`·`sample`·`level` 쿼리를 이어 준다 (열린 서랍과 이어 가던 대화가 그대로, UC-5 AC6). 방을 옮기면 학습 길 진행을 다시 받아 "다음 할 일"을 새로 고친다 (UX-7 AC52).
  - 스택 표시(AC9): 설정 파일에서 찾은 `stackSummary`가 있으면 그것을 "코드에서 확인"으로, 없으면 `overview.techStack`(찾은 것과 AI가 덧붙인 것을 합친 값)을 "AI 설명"으로 보인다. 서랍 카드의 등장 줄은 줄마다 `grade`(CODE/AI)대로.
  - 대기 화면 예측(AC8)은 API가 이미 채워져 답이 보이면 새로 묻지 않는다 (이미 고른 예측은 남긴다).
  - 서랍을 닫으면 포커스가 연 자리(누른 개념 링크, 없으면 길잡이 버튼)로 돌아온다. 640px 미만 아래 시트는 0.2절의 Reka Dialog 대신 같은 `aside`를 아래에 붙여 쓴다 (본문을 막지 않는 보조 패널이라 포커스를 가두지 않는다).
  - 서랍 맥락(0.2절)의 `nodeId`(`?node=`)·`quizQuestionId`(`?question=`)는 FR-1a가 읽기만 하고, 그 쿼리를 다는 쪽은 지도 노드를 고르는 화면(FR-1d 이후)과 배우기 방 문항(FR-1d)이다. 그 전에는 null이다.
- 12-22 FR-1c Codex 리뷰 반영(PR #593): 코치는 질문이 코드와 안 맞아도("힌트 주세요") 답하도록 푸는 문항의 근거를 고정 후보로 넣는다(흐름 확인 문항은 그 단계 줄, 아니면 근거 인용 줄 앞뒤 5줄). 코드형 문항(CODE_BLANK·PREDICT_NEXT)은 문제에 보이는 코드도 코치 프롬프트에 넣는다(정답·해설은 계속 뺀다). 카드 출처는 분석 연결 카드도 공개(PUBLISHED)만(공개 전 카드는 링크·메모·복습이 404). "카드로 저장"은 같은 카드 메모의 읽기·붙이기·저장을 화면 안 모든 답 사이에서 차례로 한다.
- 12-22 FR-1c Codex 재리뷰 반영(PR #593): 응답 검사의 정답 번호는 보기 번호만 본다 — "3번 줄"·"3번 라인"·"3번 단계"·"3번~7번 줄"·"줄 3번" 같은 코드 위치 안내는 정답 번호와 같아도 통과시킨다(코치 프롬프트가 파일·줄 힌트를 요구한다). 묻기 패널의 파일은 붙인 파일·줄(`fileId`)과 맥락(`context.fileId`) 두 길로 오므로, 맥락 파일 칩이나 붙인 줄 칩 어느 쪽 ✕를 눌러도 같은 파일이면 둘 다 보내지 않는다. 뺀 칩은 묶음(파일·노드·흐름·문항·카드)마다 따로 기억해 그 값이나 방이 바뀔 때만 다시 붙이고, 파일은 주소에서 줄만 지워져도 뺀 채로 두다가 줄을 새로 고르거나 다른 파일을 고르면 다시 붙인다.
- 12-22 FR-1c AC40 구현(이슈 586, PR #593에 함께): 카드 글(이름 + 요약 + NCS 이름) 벡터는 `code_chunk_embeddings`에 글 해시 + 모델로 저장해 다시 쓴다(새 테이블 없음, 카드 글이 바뀌면 다시 임베딩, 한 질문에 새 카드 50장까지). 서랍에 연 카드는 맨 앞, 나머지는 유사도 순. 낱말이 안 겹쳐도 유사도 `qa.card-min-similarity`(0.65) 이상이면 고르고, 낱말이 걸린 카드는 남긴다. mock·키 없음·실패면 낱말 점수만 (`CardEmbeddingRanker`, `CardEmbeddingRankTest`).
- 12-21 FR-1g 구현 해석: 주 지표 n은 통과한 흐름 단원을 한 번씩, 지운 분석의 단원은 빼고 지운 설명은 센다. 목표는 5 → 10 → 다음 10의 배수. 첫 여정 "첫 설명 통과" 칸은 지운 분석·다시 만든 단원도 센다(한 번 채운 칸이 다시 비지 않게, 이슈 466 원칙). "다 채우면 접힌다"는 체크리스트를 그리지 않는 것으로 했다. 지도 칸은 DB 없이 브라우저에 회원별로(`utils/firstJourney.js` `markMapSeen`, 부르는 곳은 FR-1a #580). 단원을 다시 만들면 n이 줄어들던 문제는 #581에서 같은 method·path의 새 단원에 설명을 다시 잇게 고쳤다(사라진 경로의 통과는 빠진다). 복습 유지율은 복습 화면 4버튼 평가 중 "다시"가 아닌 비율(체크만 한 완료와 퀴즈 정답 자동 완료(`review_counted = FALSE`)는 뺀다, PR #588 Codex).
- 12-22 #579 AC13 지도 자람 (spec 범위 안의 세부): 대기 화면 "먼저 채워진 것"의 층 줄·API 줄이 처음 그려질 때 한 번, 화면 위 → 아래 순서로 0.12초씩 늦춰 나타난다(`AnalysisProgressPanel.vue` `growNode`, 모두 `--vn-dur-enter` 1.2초 안, 동작 줄이기면 바로). 진행 중 응답(`/status`·상세 `overview`)에는 흐름이 없어(새 BE 없음, AC8) 층·API만이다. 진행 중 상세는 개요가 저장될 때 한 번 받으므로 지금은 층·API가 한 응답에 함께 와서 한 번에 차례로 나타나고, 나중 응답으로 노드가 늘면 늘어난 것만 나타난다. 같은 구역의 기존 "판 내려앉음"(NU-1e AC-E6, 3D 기울기)은 그대로 두고 노드는 판이 0.3초 내려온 뒤부터 나타난다 — FR-1-ui 1절 원칙 3 "3D 없음"의 예외로 유지한다 (사용자 결정 12-22, 결정로그).
- 12-22 FR-1d 구현 중 정함 (spec 범위 안의 세부, PR #592. 후속 #591 AC50·AC52 [나중]·#580 지도 방 markMapSeen):
  - 모션 끄기(AC43): `useReducedMotion()`이 OS·설정·`?motion=off` 셋 중 하나라도 켜지면 참. 설정은 앱 전체가 함께 보는 값이라 설정 화면에서 바꾸면 열린 화면도 바로 따른다. CSS 움직임(`hl-sweep` 등)은 `<html class="vn-motion-off">`로 OS 동작 줄이기처럼 끝 상태다 (`?motion=off`는 JS 분기만, CSS 클래스는 설정만).
  - 근거 없는 문항(AC44): **BE가 저장할 때 숨긴다**(`hidden_at` = 저장 시각, `QuizSaveService`). 근거 없음 = 분석 퀴즈 문항(PIPELINE·EXPANDED, `flow_unit_id` 없음)은 저장된 `evidence`가 없고, 흐름 확인 문항은 돌아갈 단계(`step_order`)가 없다. 규칙으로 만든 예측 문항(`PREDICT_NEXT`)은 코드 자체가 근거라 늘 남긴다. 판정은 저장된 값 기준이라 보는 사람 권한과 무관하다(팀 "퀴즈만 공유" 팀원은 근거 위치가 null이어도 문항을 받는다). 퀴즈에 근거 있는 보이는 문항이 하나도 없으면(근거를 저장하기 전 옛 퀴즈) 숨기지 않는다. 모든 조회가 `hidden_at IS NULL`을 보이는 문항으로 쓰므로 퀴즈·제출 전체 집합(partial 아님)·여정·팀 집계가 같은 집합을 본다. 주인은 문항 관리(WP-7 AC19 숨긴 문항)에서 되살릴 수 있다. 이미 저장된 문항은 V79가 같은 규칙으로 숨긴다. (처음 구현은 FE가 `evidence == null`로 걸렀으나 팀원에게 문항이 모두 사라지고 전체 풀이가 될 수 없어 바꿈, 12-22 PR 전 리뷰)
  - 다음 추천(AC41): 추천 순서 = BE 목록 순서(`no`). 내 분석이고 흐름을 고르는 중이 아니면 아직 안 끝난(`nextStage != DONE`) 첫 흐름을 큰 카드로, 목록은 그대로 모두 누를 수 있다.
  - 축하(AC51): 이 화면에서 보낸 설명이 통과한 그때만. 이미 통과한 결과를 다시 열면 없다.
  - 선택 단원(AC46) 고르기는 지도 방 파일 보기에서 "지금 파일 담기"로 1~5개(분석별 sessionStorage). 만들면 배우기 방의 그 단원(`/learn/:unitId`)으로 바로 가서 PENDING이면 2초마다 기다린다 (PR 리뷰 12-22).
  - 단계 표시(AC45, PR #592 Codex): 단계 문장(`RouteNarrator`·`custom_unit`이 씀)은 "AI 설명", 파일·줄 위치와 코드는 "코드에서 확인". `grounded`는 문장 속 이름이 코드에 있는지만 보므로 문장을 사실로 표시하지 않는다 (거짓이면 "추정"도 함께).
- 12-22 FR-1f 구현 중 정함 (spec 범위 안의 세부. AC77 [나중]은 FR-1g 머지 뒤라 이번 PR에 넣지 않음):
  - 자소서 질문(AC67)은 새 범주 없이 `TECH_CHOICE`·generation 0·`interview_questions.cover_letter_id`+`cover_letter_sentence_no`로 구분한다. 흐름 질문처럼 다시 만들기·보관 대상이 아니고, 자소서 기록을 지우면 질문·답이 CASCADE로 지워진다.
  - 자소서 하나에 한 번만 만든다(`cover_letter_checks.question_status`·`question_requested_at`). 실패했거나 5분 넘게 멈춘 PENDING은 다시 받고, 응답에서도 오래 멈춘 PENDING은 FAILED로 보인다. 따로 하루 한도를 두지 않는다(자소서 확인 하루 한도 안에서만 생기고, 비상 스위치 `LlmBudget`은 본다 → 503 `LLM_001`). 새 에러 코드는 없다(`COVER_LETTER_404`·`COVER_LETTER_409` 재사용, 이유는 메시지).
  - 강조 문장 고르기: `NOT_CODE`를 빼고 확인됨 → 일부 → 못 찾음, 같은 라벨은 문장 순서로 3개. 프롬프트에는 원문을 저장했으면 원문 문장, 아니면 주장 요약과 라벨·근거 위치(`path:줄`)만 보낸다(코드 원문은 보내지 않음).
  - 대조(AC68)에 넣는 자소서 문장도 같은 규칙(원문 문장, 없으면 주장 요약). 결과는 `rubric.consistency`(`SAME`·`PARTIAL`·`DIFFERENT`, 자소서 질문이 아니거나 판정 없음이면 null)로 보이고 점수(total)에는 넣지 않는다.
  - 3방향 표(AC69)는 새 API 없이 FE가 `GET /api/cover-letters/{id}`와 `GET /api/analyses/{id}/interview`를 합친다. 답 칸은 그 문장 질문의 최근 원래 답(꼬리 질문 답 제외)과 점수·자소서 일치, 없으면 말하기 방 링크.
  - 공고 대조(AC70·AC71)는 `job-focus` 응답에 `hasPosting`·`skills[]`를 더한다(직무와 무관하게 채움). 지도 방의 "내 직무에서 먼저 볼 파일" 접기 안에 둔다. "채우러 가기"는 배울 흐름 단원이 있으면 배우기 방 그 단원, 없으면 지금 방의 서랍 카드.
  - 뉴스(AC75·AC76): 최신 100개 창 안에서 내 분석 개념과 겹치는 글을 먼저, 그 안은 최신순. 발행 시각은 오프셋이 붙은 ISO(`+09:00`, conventions 1절). 개념 칩에 `mine`과 그 개념이 나온 내 최근 완료 분석 `analysisId`를 줘서 내 코드 개념은 그 분석 방 서랍 카드로, 아니면 카드 화면으로 간다(분석 방 밖이라 서랍이 없다). 메뉴는 옆 메뉴 네 묶음(UX-8 AC41)을 바꾸지 않고 둘러보기 묶음 탭 줄·명령창에 "개발 뉴스"(SC-47)로 넣는다.
  - 리뷰 반영 (12-22): 면접 묶음을 만든 적 없는(NONE) 분석에도 자소서 질문이 있으면 말하기 방 목록에 보이고 답할 수 있다. 묶음을 다시 만드는 중(PENDING)에도 자소서 질문에는 답할 수 있다(흐름 질문과 같이 다시 만들기가 바꾸지 않는다). 흐름·자소서 질문 붙이기는 분석 행을 잠근 뒤 번호를 매긴다. 자소서 일치 판정은 LLM 판정이라 근거 기호(■ 코드로 확인) 대신 상태 아이콘 + 글자(`ConsistencyMark`)로 보인다. 공고 대조는 공고 키워드만 가볍게 읽고 흐름 단원 파일을 한 번에 읽는다(단원별 상세 조회 없음). 뉴스 수집은 스케줄러 스레드를 2개로 두어 다른 정기 작업을 막지 않고, 출처 리다이렉트는 같은 호스트의 http·https로만 3번까지 따라가며 본문 읽기 전체 시간을 30초로 자른다. 태그는 한 묶음(20개)이 꽉 차면 3번까지 더 붙인다(`app.news.tag-rounds`).
  - Codex 반영 (12-22): 자소서 질문은 쓸 수 있는 질문이 3개일 때만 DONE이다(모자라면 형식 오류 → 재시도 1회 뒤 FAILED라 다시 요청할 수 있다). 한 문제씩 보기에서 다른 질문으로 넘어가 숨겨진 질문의 음성 녹음·동의 묻기는 취소한다(`VoiceAnswerRecorder` `active`).
- 12-21 FR-1h 구현 결정 (레인 fr-1h, 사전 위임 범위 안):
  - ① "자세히 공유"(AC91)는 4절의 `team_project_participants.share_detail` 칼럼 대신 기존 팀 공개 수준 `team_members.share_level = 'DETAIL'`로 둔다 (켜면 DETAIL, 끄면 SUMMARY, 숨김은 그대로). 같은 뜻의 설정이 둘이면 기존 팀원별 상태·상세 서랍과 어긋나고, API가 팀 단위(`/teams/{id}/me/share-detail`)라 팀 단위 값이 맞다.
  - ② 영역(결정 16의 5칸 FE·BE·통신·네트워크·CS·DB): 문항은 개념 카드 분류(css·html·javascript·typescript·react·vue → FE, java·spring·security → BE, web → 통신·네트워크, cs·tooling → CS, database·mybatis·jpa → DB), 개념 분류가 없거나 모르면 파일 층(vue·js → FE, controller·service·domain·config → BE, mapper → DB). 흐름 단원 설명은 단계 파일의 층. 모듈은 AX-1 `module_key`, 없으면 파일의 상위 폴더. "설명할 수 있다"(AC95) = 그 모듈을 지나는 흐름 설명 통과 또는 그 모듈 문항을 1개 이상·절반 이상 맞힘. 히트맵·설명 가능 인원은 T-1a와 같이 HIDDEN을 빼고, 합계로 SUMMARY 한 명을 알아낼 수 있으면 비운다(#454 규칙).
  - ③ 레이더 요구선(AC90)은 목표 직무(UX-7)별 고정 표(백엔드 FE30·BE80·통신60·CS60·DB70, 프론트엔드 80·30·60·50·20, 풀스택 70·70·60·50·50, 데이터 20·40·40·60·80, 아직 모름 모두 50)로 둔다. 점수가 아니라 방향 표시다 (`TeamRadarRoles`).
  - ④ "남의 것 403"(AC90)을 확인할 수 있게 `GET .../members/{userId}/radar`를 두고 본인이 아니면 공개 수준과 관계없이 403 `TEAM_024`.
  - ⑤ AC96 "이 흐름 단원 배정"은 보는 사람 **자신의** 기준 분석의 흐름 단원 링크(남의 분석은 열 권한이 없다), "만든 사람에게 질문"은 팀 전용 게시판이 없어 기존 팀원 질문(WP-10 피어 질문, `/teams/{id}/status?tab=questions&ask=`) 글쓰기로 잇는다.
  - ⑥ GitHub(AC92·AC94): 공개 저장소인지 확인한 뒤 토큰을 붙여 부르고 서버 전체 지난 1시간 2,000회(토큰이 없으면 60회) 상한(넘으면 부르지 않고 503 `TEAM_027`), 파일당 기본 브랜치 최근 커밋 100개, 팀이 확정한 파일은 다시 불러오지 않는다. GitHub이 아니거나(GitLab) 흐름 단계 파일이 없으면 409 `TEAM_026`(직접 지정). 핵심 파일은 내 기준 분석 먼저·흐름 순서로 최대 30개.
  - ⑦ 리뷰 반영(12-22): "만든 사람만 아는 모듈"(`onlyAuthorsKnow`)은 만든 사람 이름과 함께 보이므로, 본인·DETAIL·HIDDEN을 뺀 만든 사람(SUMMARY)이 한 명인데 그 사람이 설명자면 null로 숨긴다(#454 규칙을 모듈 단위로, 버스 팩터·격차 카드는 그대로). 팀 단위로 숨겨져 설명 가능 인원이 모두 null이면 패널에 이유 한 줄. 만든 사람 저장은 기준 분석들의 흐름 단계 파일·이미 저장된 경로만 받는다. 같은 팀 프로젝트에서 다른 팀원이 쓰는 GitHub 아이디는 400. GitHub 불러오기는 지난 1시간 안에 받은 초안을 다시 부르지 않고(두 번 눌러도 서버 한도를 쓰지 않음), 한 번에 전체 마감 40초.
  - ⑧ (12-22 #596으로 해결) 모듈 이름은 팀 프로젝트에서 한 번 정한다(`TeamModules`): 팀원 기준 분석들의 `module_key`(AX-1)를 경로별로 모아 최근 분석 것을 쓰고, 키가 없는 파일은 같은 폴더 파일들이 가장 많이 쓴 키, 그것도 없으면 상위 폴더. 그래서 팀원 분석의 AX-1 여부가 달라도 같은 파일은 한 모듈로 센다. 레이더 목표 직무는 팀 Mapper가 `user_career_goal`을 직접 읽지 않고 `CareerGoalService.jobRoleOf(userId)`로 읽는다.
  - ⑨ FR-1d(#592) 선택 단원과의 관계: 핵심 파일·"이 흐름 단원 배정" 추천은 코드가 고른 요청 경로 단원(`source = ROUTE`, `status = DONE`)만 쓴다. 선택 단원(CUSTOM)의 설명 통과는 "설명할 수 있다"에 그대로 센다.
  - ⑩ PR 전 리뷰 반영(12-22, ⑦의 가림 규칙을 바꾼다): ⓐ "만든 사람만 아는 모듈"은 설명자를 만든 사람 쪽과 아닌 쪽으로 나눠 알려 주므로, 어느 한쪽에 값을 모르는 팀원(집계에 든 SUMMARY, 본인 제외)이 꼭 한 명이면 **그 사람이 설명자인지와 관계없이** null로 숨긴다(값이 있을 때만 숨기면 숨겼다는 사실로 값을 알 수 있다. 만든 사람이 아닌 쪽 한 명은 PR #607 Codex). 그때 격차(`gap`)도 이 값을 쓰지 않는다. ⓑ GitHub 초안은 `user_id` 없이 저장하고 읽을 때 지금 참여자의 GitHub 아이디와 짝짓는다(초안을 받은 뒤 넣거나 고친 아이디도 바로 반영, 확정 행은 저장된 팀원 그대로). ⓒ 퀴즈는 가장 최근 풀이 한 건이 아니라 **문항별 마지막 답**으로 센다(흐름 확인 3문항·오답 다시 풀기 뒤에도 앞서 푼 문항이 남는다). 개념이 없는 흐름 확인 문항은 그 단원 그 단계(`step_order`)의 파일로 모듈·영역을 정한다(PR #607 Codex). 흐름 설명은 **한 번이라도 통과**했으면 설명할 수 있는 사람이다. ⓓ GitHub 불러오기는 도중에 실패하거나 전체 마감(40초)을 넘기면 받은 파일까지 저장하고 503 `TEAM_027`(화면은 저장된 만큼 다시 보인다). 부르지 않은 몫은 서버 한도(시간당 60회)에 세지 않고, 커밋 작성자가 없는 파일도 "받았음" 표시 행(`github_login`·`user_id` NULL, `fetched_at`)을 남겨 1시간 안에는 다시 부르지 않는다. ⓔ 화면: 만든 사람 저장은 확정 파일 중 고친 것과 고른 사람이 있거나 고친 초안만(초안에서 모두 해제하면 빈 목록), 30개씩 나눠 보낸다. 불러오기 요청 제한 시간은 60초(서버 전체 마감 40초 + 저장). 격차 카드 밖 모듈도 만든 사람·설명할 수 있는 사람 수를 목록으로 보인다. 만든 사람 저장은 요청자와 넣을 회원 행을 id 순으로 잠근 뒤 팀 행을 잠근다(교착 방지)(손대지 않은 확정 파일을 다시 보내 다른 팀원의 수정을 덮어쓰지 않게). 내 분석 연결·자세히 공유를 바꾸면 히트맵·열린 내 레이더·작성 × 이해 지도를 다시 받는다. ⓕ AC97(#596): 그래프 부품(`StructureGraph`)은 다른 후속 레인(#591)이 고치므로 노드 색칠 대신 코드 지도 위 목록(`TeamMapOverlay`)으로 겹친다. 지도 방은 로그인한 내 분석에서 `?team=&teamProject=`가 양의 정수일 때만 부품을 두고, 숫자는 팀 화면과 같은 `GET …/authors`의 `modules`라 가림 규칙이 그대로 적용된다.
- 12-22 FR-1b 구현 중 정함 (spec 범위 안의 세부):
  - 기록 API(AC26): PUT은 보낸 필드만 바꾼다(위 3절). 마친 시각은 처음 것을 지키고 `welcomeDone=false`로 지우지 않는다(AC19 "다시 묻지 않는다"). 새 에러 코드는 없다(`ONBOARD_` 접두어 안 씀, 검증 실패는 `COMMON_400`). 탈퇴하면 행을 지운다. `coachSeen`은 덮어쓰지 않고 더한다: FE는 새로 본 key만 보내고 BE가 회원 행을 잠근 뒤 이미 본 것에 더해, 다른 탭·PC가 남긴 기록("그만 보기"의 `off` 포함)이 지워지지 않고 같은 회원의 PUT 둘이 겹쳐도 교착하지 않는다. 빈 배열만 모두 지운다(AC23) (12-22 PR 전 리뷰).
  - 체험(AC15~AC17)은 `/try`(`?analysis=&unit=&stage=read|check|explain|interview`) 한 화면이다. 첫 공개 샘플의 단계가 있는 첫 흐름 단원을 연다. 흐름 단원 GET은 이미 공개 샘플이면 비회원에게 열려 있어 컨트롤러를 바꾸지 않고 테스트만 더했다. 확인 단계는 샘플 퀴즈(`SampleQuiz`, 화면 채점). 한 번 연 퀴즈는 다른 단계로 갔다 와도 그대로 두어 고른 답·채점 결과가 남는다(분석 화면의 방 메모리가 체험에는 없어서, 12-22 Codex 리뷰). "내 말로"·"면접"·"결과 저장"은 가입 뒤 같은 체험 자리로, "내 코드 넣기"는 가입 뒤 분석 요청(`/analyses/new`)으로 돌아온다. 가입한 회원이 돌아오면 가입 안내 대신 "내 코드로 해 보기"다(샘플은 남의 분석이라 설명·면접을 남길 수 없다). 랜딩 진입은 `LandingSample` "샘플 흐름 따라가 보기"와 기능 지도(`WayFeatureMap`) 비회원 "따라 읽기" 칸(FR-1-ui 10절).
  - 3질문(AC18·AC19): `/welcome`은 셸 없는 화면이다. ① 직무는 `CareerRolePicker`와 같은 직무 목록(`CAREER_ROLES`)을 FR-1-ui 5.2절 선택 카드(`ChoiceCards`)로 그린다(라디오 행 부품은 설정 화면 그대로. 모양 spec의 "카드 4개·아이콘"과 달리 직무 목록 그대로 5개이고 아이콘은 없다: 설정 화면과 같은 직무 집합을 써야 저장 값이 어긋나지 않는다). 이미 정한 목표가 있으면 그 직무를 골라 두고 회사·공고는 지우지 않는다. 카드를 마우스·터치로 고르면 0.35초 뒤 다음 질문으로 넘어가고(모션 끄기면 바로), 키보드(화살표)로 고를 때는 "다음"을 눌러야 넘어간다. 마지막 질문은 "시작하기"를 눌러야 저장한다. 가입 전에 가던 곳(`redirect`)이 있으면 마치든 건너뛰든 그리로 간다(AC17), 없으면 ②의 답대로(있다 → 분석 요청, 없다 → `/try`), 건너뛰면 대시보드. 가입 화면은 3질문 전까지 기본 수준 입문(`BEGINNER`)으로 가입시킨다(AC20). 자동 로그인이 실패해 로그인 화면(`?joined=1`)으로 온 회원도 로그인하면 3질문부터다.
  - `StartGuideCard`(UX-7 AC84·AC85 대시보드 3단계 시작 안내·5문항 자가 진단)는 FR-1-ui 10절대로 3질문으로 대체했다: 3질문 기록이 없고 목표 직무도 없는 회원에게만 "세 가지 답하기"(→ `/welcome`)·"건너뛰기" 카드 하나를 보인다(가입 뒤 3질문 전에 창을 닫은 회원, FR-1b 전 회원). 건너뛰면 BE에 마친 것으로 남기고(실패하면 예전 localStorage 키), 예전 카드에서 건너뛴 회원에게는 다시 묻지 않는다. `selfDiagnosis.js`(5문항)는 지웠다. 공고 입력은 설정 화면(희망 직무 절)에 그대로 있다.
  - 말풍선(AC21~AC23·AC25): 핵심 4개는 **대시보드에서만** 차례로 보인다(자리: 분석 시작 = 첫 홈 기능 지도의 "분석" 칸 → 없으면 "새 프로젝트 분석" 버튼·첫 여정 칸, 지도·첫 흐름 = 첫 여정 5칸의 남은 칸, 오늘의 길 = 오늘의 길 구역. 같은 key 자리가 둘이면 화면에서 먼저 나오는 곳). 앞 차례 자리가 그려질 때까지 기다린다: 대시보드가 학습 현황을 받아 자리를 다 그렸다는 표시(`data-coach-ready`)가 있는데도 없는 key(이미 끝낸 첫 여정 칸)만 바로 본 것으로 넘기고, 불러오는 중이거나 실패한 화면에서는 아무것도 저장하지 않고 기다린다(늦게 그려진 자리를 본 것으로 남기지 않게, 12-22 PR 전 리뷰). 주소의 쿼리만 바뀌면(탭·서랍) 떠 있는 말풍선은 그대로 두고, 닫힐 때 포커스는 말풍선 안에 있었을 때만 대상으로 돌려준다. "바로 해 보기"는 링크·버튼 자리면 그 화면으로 가고 구역이면 그 자리로 포커스를 옮긴다. Esc는 "이번만 닫기"라 본 것으로 남기지 않는다(FR-1-ui 5.1). "그만 보기"는 `coachSeen`에 `off`를 남겨 화면 말풍선까지 끈다. 화면 말풍선(AC22) 자리는 FR-1b가 `data-coach`만 달았다: 지도 방(`map-room`)·배우기 방(`learn-room`)·말하기 방(`talk-room`)·복습(`review-today`)·개념 카드(`concept-cards`), 글은 `components/onboarding/coachMarks.js`. 새 자리는 그 파일의 `SCREEN_COACHES`에 글을 더하거나 요소에 `data-coach-text`를 단다(`coachSpots.spec.js`가 자리와 글을 맞춰 본다). 분석 상세처럼 조회가 끝나야 방을 그리는 화면은 정한 횟수 안에 자리가 없으면 화면이 바뀔 때(DOM 추가)마다 다시 찾는다(말풍선을 띄우거나 화면을 옮기면 그만 본다). 본 key는 "도움말 다시 보기"(모두 지우기)만 빼고 늘기만 해서, 늦게 온 앞 저장의 응답이 그사이 남긴 `off`를 지우지 못하고, 모두 지우기 전에 보낸 저장의 응답과, 저장·모두 지우기보다 늦게 온 첫 조회 응답은 버린다(12-22 Codex 리뷰).
  - "도움말 다시 보기"(AC23)는 헤더에 `?` 메뉴가 없어 닉네임 메뉴(640 미만은 더보기 서랍)의 "도움말·문의" 아래에 둔다. 3질문 기록이 없는 예전 회원도 볼 수 있게 마친 것으로 함께 남긴다. 대시보드에서 눌러도 바로 다시 시작한다.
  - 도움말 "처음 시작하기"(`HelpStartView`)에 기능 지도를 넣었다(FR-1-ui 10절 "도움말 = 기능 지도 재사용").
  - AC24 [나중] 길잡이 캐릭터는 넣지 않았다 (글 말풍선만, 후속 #598).

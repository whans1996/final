# UX-8 면접 설명 중심 재설계 (흐름 단원)

| 항목 | 값 |
|---|---|
| 상태 | DONE (UX-8c PR #567 · UX-8a PR #568 · UX-8b PR #571, 12-21) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | UX-8 (로드맵 `UX-8a` 분석 확장 BE · `UX-8b` 흐름 단원 화면 FE · `UX-8c` 정리 FE 공통·문구. PR 본문 `Roadmap: UX-8a` 등) |
| 우선순위 | 발표 전 마지막 재설계 (기능 동결 예외, 사용자 12-20 "12/22 밤까지 A·B·C 모두") |
| 영역 오너 | A 김동환 (세 레인 모두). 메뉴·레이아웃(UX-8c)과 공통 컴포넌트는 B 영역이라 그 PR에서 김준섭(@JoonseobKim)을 멘션한다 |
| 관련 필수 요구사항 | ⑤ 분석, ⑦ 학습(퀴즈·복습), ⑬ AI 활용·화면 |
| 의존 spec | AX-1 (전체 실행·요청 경로·파일 내 말로 설명), UX-7 (학습 길 journey·투어·퀴즈 한 문항씩, PR #561), F-14 (퀴즈), WP-7b (내 말로 설명), I-1a·AU-1 (면접 질문), F-28b (선별 밖 파일 설명) |
| 관련 이슈 | 없음 (근거: 12-20 사용자 지적 6가지, `docs/점검/2026-12-20-입문자-UX-점검.md`, ui-draft 세션 "기능 흐름 하나 = 한 단원" 제안) |
| 승인 | 김동환 2026-12-20 ("승인하고 머지 전까지 진행해", 결정 4개 추천안) |

## 1. 목적

서비스의 끝을 **"AI로 만든 내 프로젝트를 면접에서 근거를 들어 설명할 수 있다"**로 좁힌다.
12-20 실제 화면 점검에서 나온 문제는 여섯 가지다. UI가 난잡하다, 기능을 쓰기 어렵다, 기능이 난잡하다, 분석이 부실하다, 분석 → 학습 → 포트폴리오·자소서 → 면접 흐름이 약하다, 글이 너무 많다.
진단: 기능은 있는데 **무엇을 위해, 어떤 순서로 쓰는지가 없다.**

그래서 학습 단위를 "파일·탭"에서 **"기능 흐름 하나 = 한 단원"**으로 바꾼다. 로그인, 할 일 추가 같은 요청 경로 3~5개를 분석이 스스로 고르고, 흐름마다 아래 순서로 간다.

따라 읽기 → 확인 문제 3개(틀리면 그 단계로) → 내 말로 설명(통과하면 "설명할 수 있음") → 그 흐름의 면접 질문

**기능은 하나도 빼지 않는다.** 코드 지도·개념 카드·AI에게 묻기·퀴즈·복습·면접·포트폴리오·자소서는 그대로 두고 자리와 순서만 바꾼다.
이미 있는 것을 다시 쓴다: 요청 경로 단계 문장(AX-1 ROUTE), 흐름 재생·순서도(UX-7b), 근거 줄 링크, 파일 해설·수준 전환, 퀴즈 채점·오답 노트·복습 간격, 내 말로 설명 첨삭(AX-1 C5), 면접 질문·답 피드백, Q&A 출처.

성공 기준: 데모 계정으로 분석 하나를 열면 첫 화면이 "한눈에 + 흐름 5개"이고, 흐름 하나를 끝까지 따라가면 "흐름 5개 중 1개를 설명할 수 있어요"가 보이며, 그 흐름의 면접 질문에 답할 수 있다.

### 1.1 나누기 (레인 3개, 동시에)

| 레인 | 로드맵 | 내용 | AC | 브랜치 |
|---|---|---|---|---|
| A 분석 확장 (BE) | UX-8a | 핵심 흐름 자동 고르기, 흐름 단원 API, 흐름 확인 문제(예측 유형 포함), 흐름 내 말로 설명, 흐름 면접 질문, 전체 파일 자세한 해설, 비용 상한 | AC1~AC22 | `feature/UX-8a-flow-units-api` |
| B 흐름 단원 화면 (FE) | UX-8b | 첫 화면 "한눈에 + 흐름 목록", 흐름 단원 4단계, 진행 한 문장·진행 표시, 예측 문항 그리기, 되돌리기 스위치 | AC23~AC40 | `feature/UX-8b-flow-units-ui` |
| C 정리 (FE 공통·문구) | UX-8c | 메뉴 네 묶음, 글 줄이기(한 줄 + 핵심 3개 + 더 보기), 첫 화면·소개 문구 통일 | AC41~AC50 | `feature/UX-8c-nav-copy` |

세 레인은 **3절 API 계약을 먼저 고정**하고 동시에 시작한다. 파일 경계는 8.2절이다. B는 A가 머지되기 전에는 계약 그대로의 가짜 응답(테스트 mock)으로 만들고, A 머지 뒤 실제 API로 확인한다.

### 1.2 반대 의견 (기록)

- **크기**: 이 spec은 PR 하나 기준(1~3일)보다 크다. 그래서 레인 셋으로 나누고, A·B는 **스위치 둘**(`analysis.flow-units.ui`, `analysis.full.explain.enabled`)로 어느 쪽이 늦어도 지금 화면으로 돌아가게 한다. 12/22 밤에 다 머지하지 못하면 C → A → B 순으로 먼저 머지하고, B는 스위치를 끈 채 배포할 수 있다.
- **#561(UX-7)과 겹침**: UX-7은 "4단계 학습 길(읽기·정리·풀기·말하기)"을 분석 전체 기준으로 만들었고, UX-8은 같은 생각을 **흐름 하나 기준**으로 다시 묶는다. UX-7의 journey API·막대는 지우지 않는다. 스위치가 켜져 있으면 분석 결과 맨 위 막대만 흐름 진행 표시로 바뀌고(AC32), 대시보드 "이어서 하기"는 journey `next`가 흐름 단원을 가리킨다(AC20). 스위치를 끄면 UX-7 화면 그대로다.
- **진행 표시 자리**: 사용자 묶음에서 "분석 화면 진행 표시"는 C에 있었지만, 분석 화면 파일(`AnalysisDetailView.vue`)을 B가 고치므로 **B로 옮긴다**(AC32). C가 같은 파일을 고치면 두 레인이 한 파일에서 충돌한다.
- **기존 분석**: 흐름 단원은 AX-1 요청 경로(ROUTE)가 있어야 만든다. 전체 실행이 꺼진 옛 분석은 흐름이 없으므로 지금 화면을 보인다(AC9·AC27). 12/18 뒤 분석(시연 분석 포함)은 ROUTE가 있어 주인이 "흐름 만들기"(AC10)로 바로 만든다.

## 2. 수용 기준

> 테스트 이름에 AC 번호를 넣는다. BE는 MockMvc·서비스 단위 테스트(mock LLM), FE는 Vitest. 모든 LLM은 mock 프로필로 시험한다.

### 2.1 A. 핵심 흐름 고르기 (UX-8a)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 전체 실행의 ROUTE 단계가 끝난 분석에서 | 새 단계 FLOWS가 돌면 | **코드가(LLM 없이)** 요청 경로 중 흐름 단원 3~5개(`analysis.flow-units.max` 5, `min` 3)를 고른다. 후보: 근거가 있는(`grounded`) 단계가 2개 이상이고 컨트롤러 단계가 있는 경로 |
| AC2 | 후보가 여럿이면 | 고를 때 | 점수 = 단계 수(최대 5)×2 + FE 호출 단계 있음 3 + 데이터 접근(매퍼·리포지토리) 단계 있음 2 + 인증 경로(`login`·`signin`·`signup`·`auth`·`token`·`session` 포함) 4 + 쓰기 메서드(POST·PUT·PATCH·DELETE) 1. 점수 높은 순, 같으면 경로·메서드 사전순. 같은 자원(`/api/` 다음 첫 조각)은 2개까지만. 순서는 인증 경로 먼저, 그다음 점수순 (테스트: 고정 경로 10개 → 기대 5개와 순서). **UX-17 (12-23) 개정**: 인증은 경로 조각이 그 낱말일 때만(`/authors`는 아니다), 로그인·가입은 4 더. 관리자 경로 −8, 로그아웃·토큰 다시 받기·비밀번호 −4(인증 점수 없음). API가 3개 이상인 자원 중 가장 많은 것 +4, 그다음 둘 +2(목록·만들기처럼 하위 동작이 아닌 GET·POST만) |
| AC3 | 후보가 3개 미만이면 | 고를 때 | 있는 만큼만(0~2개) 만든다. 0개면 FLOWS는 `total=0`으로 건너뛰고 목록 `status=NONE`이다 (FE만·라이브러리 저장소) |
| AC4 | 고른 흐름마다 | LLM `flow_unit` 한 번(분석당 1회, 흐름 전부 묶음)이 | 흐름 이름(`title` 20자 이내, 예: "로그인", "할 일 추가"), 한 줄 설명(`oneLine` 60자 이내), 단계마다 "왜 이 단계가 필요한가"(`why` 80자 이내), 확인 문항 2개, 면접 질문 2개를 쓴다. 단계 파일·줄·문장은 ROUTE 결과를 **복사해 저장**한다(경로를 다시 만들어도 단원은 그대로) |
| AC5 | `flow_unit` 응답의 이름(백틱 이름, 문항·질문 속 심볼)이 | 그 흐름 단계 코드에 없으면 | AX-1 AC10처럼 그 흐름만 한 번 다시 부르고, 그래도 틀리면 그 흐름 `grounded=false`("추정" 배지). 형식 오류·실패면 그 흐름은 이름을 `{METHOD} {path}`로, `why`·문항·질문 없이 저장하고 FLOWS는 `PARTIAL`이다 |

### 2.2 A. 흐름 확인 문제·예측 유형 (UX-8a)

| ID | Given | When | Then |
|---|---|---|---|
| AC6 | 흐름 단원이 저장되면 | 확인 문제를 붙일 때 | 흐름마다 문항 3개를 그 분석 퀴즈(`quiz_questions`)에 `origin=FLOW`, `flow_unit_id`, `step_order`(틀리면 돌아갈 단계)와 함께 덧붙인다: `flow_unit`의 MCQ 2개 + 규칙으로 만든 예측 문항 1개(AC7). 기존 문항·풀이 기록은 바뀌지 않는다 |
| AC7 | 단계가 3개 이상인 흐름이면 | 예측 문항을 만들 때 | 새 유형 `PREDICT_NEXT`("이 코드 다음엔 어디로 갈까?"): `code`는 가운데 단계(k = ⌊n/2⌋, 1부터) 메서드 줄(최대 15줄), 정답은 k+1 단계 `파일 이름 · 메서드`, 오답 3개는 같은 흐름의 다른 단계와 다른 흐름 단계에서 정답과 겹치지 않게 고른다(결정적, 시드 = 흐름 id). 오답 후보가 3개 미만이거나 단계가 3개 미만이면 `flow_unit`에 세 번째 MCQ를 받아 대신 쓴다 |
| AC8 | 분석에 퀴즈가 없으면(생성 실패) / 퀴즈를 다시 만들면 | 확인 문제를 붙일 때 / 다시 만든 뒤 | 그 흐름 `checks`는 빈 배열이다(확인 단계는 통과로 본다) / `origin=FLOW` 문항은 남는다(다시 만들기는 `PIPELINE`·`EXPANDED` 문항만 바꾼다) |

### 2.3 A. 흐름 단원 API·진행 (UX-8a)

| ID | Given | When | Then |
|---|---|---|---|
| AC9 | 분석을 볼 수 있는 사람이 | `GET /api/analyses/{id}/flow-units`를 부르면 | 3.1절 응답: `ui`(스위치), `status`(`OFF`·`PENDING`·`RUNNING`·`DONE`·`PARTIAL`·`NONE`), 흐름 목록(이름·한 줄·메서드·경로·단계 수·내 진행·다음 단계), `summary`(흐름 수·설명할 수 있는 흐름 수). 전체 실행이 꺼진(`full_analysis=0`) 분석은 `status=OFF`, 흐름 `[]` |
| AC10 | 주인이 ROUTE가 끝났는데 흐름이 없거나 `PARTIAL`인 분석에서 | `POST /api/analyses/{id}/flow-units`를 부르면 | 202, FLOWS 단계만 따로 돈다(12/18 뒤 분석·시연 분석용). 이미 `DONE`이면 409 `ANALYSIS_035`, ROUTE 전이면 409 `ANALYSIS_036`, 비주인 404 `ANALYSIS_404` |
| AC11 | 흐름 상세 `GET …/flow-units/{unitId}`는 | 부를 때 | 단계(순서·층·파일·줄·문장·`why`·`grounded`), 확인 문항(정답 없이, 내 마지막 결과), 면접 질문(내 마지막 등급), 내 마지막 내 말로 설명(상태·통과)을 준다. 비주인은 단계 파일이 모두 선별 파일인 흐름만(공식 샘플은 예외, UX-17 AC42) 보고(AX-1 AC21과 같은 규칙), 문항·질문·설명은 `available=false` |
| AC12 | 로그인한 사람이 | `PUT …/flow-units/{unitId}/read` `{read:true}` | "따라 읽음"을 남긴다(본인 기준, 멱등, `false`면 지움). 공개 분석을 남이 읽어도 주인 진행에 섞이지 않는다 |
| AC13 | 진행 계산 | 목록·상세를 부를 때 | `read` = 읽음 표시 있음, `checked` = 확인 문항마다 내 **마지막** 답이 정답(문항 0개면 true), `explained` = 그 흐름 내 말로 설명 중 통과(AC15)가 하나라도 있음, `interviewAnswered` = 그 흐름 면접 질문에 낸 답(DONE) 수. `nextStage` = `READ` → `CHECK` → `EXPLAIN` → `INTERVIEW` → `DONE` 중 처음 안 끝난 것(INTERVIEW는 답 1개 이상이면 끝) |
| AC14 | 확인 문제 제출은 | 새 API 없이 | 기존 `POST /api/quizzes/{quizId}/attempts`(`partial=true`, 그 흐름 문항 3개)로 한다. 채점·오답 노트·복습 간격·챌린지 세기는 지금 규칙 그대로다. 응답 `results[].questionId`로 FE가 틀린 문항의 `stepOrder`를 찾는다 |

### 2.4 A. 흐름 내 말로 설명·면접 질문 (UX-8a)

| ID | Given | When | Then |
|---|---|---|---|
| AC15 | 주인이 흐름 화면에서 30~1,000자 글을 쓰고 | `POST …/flow-units/{unitId}/self-explanations` | 202 `PENDING`, 비동기로 LLM `flow_self_explain`이 흐름 단계 코드로 첨삭한다. 결과 항목: `verdict`(CORRECT·PARTIAL·MISSING·WRONG)·문장·`stepOrder`·근거 줄(실존 범위만). **통과(`passed`) = WRONG 0개 · MISSING 1개 이하 · CORRECT 2개 이상**(코드로 계산, LLM이 정하지 않음) |
| AC16 | 글 길이 위반 / 비회원 / 다른 회원·DONE 아님 / 하루 한도 | 요청할 때 | 400 `COMMON_400` / 401 `AUTH_401` / 404 `ANALYSIS_404`·409 `ANALYSIS_033` / 429(카드·파일·흐름 합산 `ai-limits.self-explanation` 20, 기존 코드). `GET …/self-explanations`는 내 최근 5개, 지우기는 `DELETE /api/self-explanations/{id}` 그대로 |
| AC17 | `flow_unit`이 쓴 면접 질문 2개는 | 저장될 때 | 기존 면접 질문(`interview_questions`)에 `flow_unit_id`·`category=FLOW`·근거(그 흐름 단계 파일·줄 1~3개)와 함께 들어간다. 답하기·피드백·꼬리 질문은 기존 `POST /api/interview-questions/{qid}/answers` 그대로다 |
| AC18 | 흐름 질문이 붙은 분석에서 | 면접 화면 질문 만들기(UX-7 AC66 자동 생성 포함)·다시 만들기·보관을 하면 | 흐름 질문이 없을 때와 똑같이 동작한다(흐름 질문만 있으면 "질문 없음"으로 보고 자동 생성한다). 다시 만들기·보관은 흐름 질문을 지우거나 옮기지 않는다. `GET /interview` 질문에 `flowUnitId`(없으면 null)가 붙는다 |

### 2.5 A. 전체 파일 자세한 해설·비용 상한·스위치 (UX-8a)

| ID | Given | When | Then |
|---|---|---|---|
| AC19 | `analysis.full.explain.enabled`가 켜진 전체 실행에서 | 새 단계 EXPLAIN(맨 끝)이 돌면 | 선별 30개 밖 코드 파일에 기존 파일 해설(`file` 단계, 분석 수준, F-28b와 같은 저장)을 중요도 순으로 만든다. 상한 둘 중 먼저 닿는 쪽에서 멈춘다: 파일 수 `max-files`(기본 150), 분석당 토큰 `max-tokens`(기본 600,000). 상한으로 멈추면 실패가 아니고 `phases.EXPLAIN.capped`에 남은 수를 적는다. 하루 토큰 예산(AX-1 AC17)은 그대로 먼저 적용된다 |
| AC20 | 흐름 단원이 있는 분석의 주인이 | `GET /api/analyses/{id}/journey`를 부르면 | `ui=FLOW_UNITS`일 때 `next`는 첫 미완료 흐름을 가리킨다: `{kind:"FLOW_UNIT", unitId, title, stage}`. 흐름이 없거나 스위치가 꺼졌으면 지금(UX-7) 그대로다 |
| AC21 | 스위치 `analysis.flow-units.ui`(환경변수 `FLOW_UNITS_UI`)가 `false`면 | 목록을 부를 때 | `ui=CLASSIC`을 준다(흐름 생성·API는 계속 동작해서 다시 켜면 바로 보인다). `analysis.full.flows`·`analysis.full.explain`이 `false`면 그 단계는 `total=0`으로 건너뛴다 |
| AC22 | 새 프롬프트·mock fixture는 | 만들 때 | dev 데이터(DS-02-01)와 저장소 자신만 쓴다(eval split 금지, CLAUDE.md). `PromptEvalRunner`에 `flow_unit`·`flow_self_explain` 단계를 더해 이름 실존률·근거 줄 유효율·스키마 적합률을 낸다(CI는 mock으로 끝까지 도는지만) |

### 2.6 B. 첫 화면 "한눈에 + 흐름 목록" (UX-8b)

| ID | Given | When | Then |
|---|---|---|---|
| AC23 | `ui=FLOW_UNITS`이고 흐름이 1개 이상인 DONE 분석을 열면 | 첫 화면에 | 탭 대신 **한눈에(3분)** 카드와 **흐름 목록**이 보인다. 한눈에: 한 줄 요약 + 스택 칩 + 층 요약 3줄(AX-1 `/map` 층 요약) + "다 읽는 데 약 3분". 나머지 개요는 "더 보기" 안 |
| AC24 | 흐름 목록 | 그릴 때 | 행마다 번호·이름·한 줄·`METHOD 경로`(작게)·4단계 점(읽기·확인·내 말로·면접)·"이어서 →" 버튼. 맨 위 한 문장: "흐름 5개 중 2개를 설명할 수 있어요"(`summary.explained`/`summary.total`). 0개 설명이면 "첫 흐름부터 따라가 볼까요?" |
| AC25 | 지도·개념 카드·AI에게 묻기는 | 흐름 화면에서 | 사라지지 않고 "보조 도구" 줄(코드 지도 · 개념 카드 · 퀴즈 전체 · 파일)로 남는다. 누르면 지금 탭 화면(`?tab=structure` 등)으로 가고, "흐름으로 돌아가기"가 있다. AI에게 묻기 버튼(UX-7 AC58)은 그대로 어디서나 보인다 |
| AC26 | `status`가 `PENDING`·`RUNNING`이면 | 첫 화면에 | "핵심 흐름을 고르는 중이에요" 줄과 진행(`/full-run` 폴링 재사용), 그동안 한눈에 카드와 보조 도구는 쓸 수 있다 |
| AC27 | `ui=CLASSIC` / `status`가 `OFF`·`NONE` / 주소에 `?view=classic` / 목록 API 실패 | 분석을 열면 | **지금(UX-7) 화면 그대로**다(되돌리기). `NONE`이면 지도 위에 "이 저장소에서는 요청 흐름을 찾지 못했어요" 한 줄. 주인이고 ROUTE가 끝났는데 흐름이 없으면 "흐름 만들기" 버튼(AC10) |

### 2.7 B. 흐름 단원 4단계 (UX-8b)

| ID | Given | When | Then |
|---|---|---|---|
| AC28 | 흐름 하나를 열면 (`?flow={unitId}`, 뒤로 가기·새로 고침 유지) | 화면에 | 위에 진행 표시 **읽기 → 확인 → 내 말로 → 면접**(지금 단계 `aria-current`, 끝난 단계 ✓), 아래에 지금 단계 내용 하나만 보인다. 단계는 눌러서 건너뛸 수 있다 |
| AC29 | 읽기 단계 | 볼 때 | 단계를 하나씩: 왼쪽 순서도(UX-7b `FlowSequence` 재사용, 지금 단계 밝힘), 오른쪽 `파일:줄` 코드(근거 줄 강조) + 한 줄 문장 + "왜?" 한 줄. 이전·다음, 마지막 단계에서 "다 읽었어요"가 `PUT …/read`를 보내고 확인 단계로 간다 |
| AC30 | 확인 단계 | 3문항을 풀고 제출하면 | 한 문항씩(UX-7 `QuizOneByOne` 방식) 풀고 한 번 제출(AC14). 틀린 문항마다 "N단계 다시 보기"가 그 단계(`stepOrder`) 읽기 화면으로 간다. 모두 맞으면 내 말로 단계로 간다. 문항이 0개면 "확인 문제 없음"과 바로 다음 |
| AC31 | 내 말로 단계 | 글을 내면 | 쓰는 칸 위에 도움 한 줄("요청이 어디로 들어와서 어디를 거쳐 무엇을 돌려주는지 써 보세요"), 제출 → PENDING 점 → 첨삭(기존 `RedPen`·`EvidenceLink`, `stepOrder`는 "N단계" 칩). `passed`면 "설명할 수 있음" 배지와 면접 단계 버튼, 아니면 빠진 점·틀린 점과 "다시 써 보기" |
| AC32 | 면접 단계 | 볼 때 | 그 흐름 면접 질문 2개, 답하기는 기존 면접 답 컴포넌트·API 그대로. "모든 면접 질문 보기"는 `/projects/:id/interview`로 간다. 분석 결과 맨 위 UX-7 학습 길 막대는 `ui=FLOW_UNITS`일 때 흐름 진행 표시(흐름 n개 중 m개)로 바뀌고, `CLASSIC`이면 그대로다 |
| AC33 | 비주인(공개·공유 분석 방문자)이면 | 흐름을 열 때 | 읽기 단계만 보이고, 확인·내 말로·면접은 "분석 주인만 할 수 있어요"(`available=false`). 진행 표시는 읽기만 |
| AC34 | 흐름 단계 `grounded=false` / 흐름 이름이 `METHOD 경로` 대체 | 그릴 때 | "추정" 배지(AX-1 점선 규칙) / 이름 자리에 경로를 그대로 |

### 2.8 B. 예측 문항·파일·면접 화면 (UX-8b)

| ID | Given | When | Then |
|---|---|---|---|
| AC35 | `type=PREDICT_NEXT` 문항은 | 퀴즈 탭·전체 풀이·오답 노트·흐름 확인에서 | 코드 블록 + "이 코드 다음에 실행되는 곳은?" 머리 + 4지 보기로 그린다(CODE_BLANK와 같은 코드 칸 모양). 퀴즈 탭은 흐름 문항을 "흐름 확인 문항" 묶음으로 보인다 |
| AC36 | 선별 밖 파일에 EXPLAIN이 만든 해설이 있으면 | 파일 탭에서 | "간단 해설" 대신 자세한 해설(수준 전환 포함)을 보이고 배지는 "전체 해설"이다. 없으면 지금처럼 간단 해설 |
| AC37 | 면접 화면(`ProjectInterviewView`) 질문 목록에서 | `flowUnitId`가 있는 질문은 | "로그인 흐름" 같은 흐름 칩이 붙고, 칩을 누르면 그 분석의 그 흐름(`?flow=`)으로 간다 |
| AC38 | 분석 결과 머리 바 "다음:"(`ResultHeaderBar`)이 | journey `next.kind=FLOW_UNIT`을 받으면 | "로그인 흐름 · 확인 문제 풀기"처럼 보이고 그 흐름(`?flow=`)으로 간다. 이름·링크는 C의 `journeyNext.js`(AC48)를 쓴다. 대시보드 "이어서 하기"는 같은 함수라 C가 확인한다 |
| AC39 | 375 화면 | 흐름 읽기 단계에서 | 순서도가 위, 코드가 아래로 쌓이고 가로 스크롤이 없다. 1440·375 × 라이트·다크 ui-verifier 통과 |
| AC40 | 위 변경 뒤 | `node scripts/demo.mjs --ci` | 6장면이 통과한다. 장면 2(분석 결과)는 흐름 목록을, 새 장면 흐름 하나(읽기 → 확인 → 내 말로)를 더하는 것은 REL-1 리허설 대본에 맞춰 B 레인이 고친다 (`scripts/lib/demo/scenes.mjs`) |

### 2.9 C. 메뉴 네 묶음 (UX-8c)

| ID | Given | When | Then |
|---|---|---|---|
| AC41 | 회원 옆 메뉴(≥640)·더보기 드로어·명령창 | 그릴 때 | 대시보드(묶음 이름 없음) 아래 네 묶음이다. **내 프로젝트**: 내 프로젝트(분석·학습) · 분석 요청 · 팀 · 개념 카드. **복습**: 오늘 복습 · 오답 노트(`/review?tab=wrong`). **면접 준비**: 면접 질문(`/interview`) · 포트폴리오·자소서(`/interview?tab=cover-letter`). 면접 준비 홈(`InterviewHomeView`)은 받은 `tab`(`ProjectInterviewView`가 받는 `pitch`·`cover-letter`만, 그 밖의 값은 버림)을 프로젝트 링크(`project-interview`)의 query로 그대로 넘겨서, 프로젝트를 고르면 그 탭이 열린다(테스트: `?tab=cover-letter`로 홈을 열고 프로젝트를 누르면 자소서 탭). 쿼리가 붙은 메뉴 항목(오답 노트·포트폴리오·자소서)은 주소의 `tab`이 같을 때만 현재 항목(`aria-current`)이고, 그때 같은 경로의 쿼리 없는 항목(오늘 복습·면접 질문)은 현재 항목이 아니다 **둘러보기**: 커뮤니티 · 공개 분석 · 소식 · 챌린지 |
| AC42 | 지금 있는 메뉴 항목·route는 | 바꾼 뒤 | 하나도 없어지지 않는다(테스트: 바꾸기 전 `meta.nav` 항목 목록 ⊆ 바꾼 뒤 메뉴·탭 줄·명령창 항목). 주소는 그대로이고 묶음·이름·순서만 바뀐다 |
| AC43 | 640 미만 하단 탭 | 그릴 때 | 대시보드 · 내 프로젝트 · 복습 · 면접 준비 4개(카드는 드로어의 내 프로젝트 묶음으로) |
| AC44 | 비회원 윗메뉴 | 그릴 때 | 샘플 체험 · 개념 카드 · 둘러보기(커뮤니티·공개 분석·챌린지) · 로그인·회원가입. 지금 `guestGroup` 규칙을 새 묶음 key로 옮긴다 |

### 2.10 C. 글 줄이기·문구 통일 (UX-8c)

| ID | Given | When | Then |
|---|---|---|---|
| AC45 | 새 공통 컴포넌트 `MoreText`(한 줄 요약 + 핵심 최대 3개 + "더 보기" 접기)가 | 아래 화면 안내 문단에 쓰이면 | 처음에는 한 줄 + 점 3개만 보이고 나머지는 접힌다: 대시보드, 분석 요청, 면접 준비 홈, 복습 허브, 도움말 처음 시작하기. 접힌 글도 화면 낭독기로 읽힌다(`details`/`aria-expanded`) |
| AC46 | 랜딩 첫 화면·HTML `<title>`·`meta description`·OG 기본 문구·README 첫 줄·도움말 첫 문장 | 볼 때 | 한 줄 문구가 **"AI가 만든 내 프로젝트, 면접에서 설명할 수 있게"**로 같다(상수 하나 `utils/tagline.js`에서 읽고, 테스트가 각 위치를 확인) |
| AC47 | 랜딩 | 볼 때 | 단계 소개가 "분석 → 흐름 따라 읽기 → 확인 → 내 말로 설명 → 면접" 다섯 칸이고 문단은 칸마다 한 줄이다. 샘플·인기 개념 칸은 그대로 |
| AC48 | `utils/journeyNext.js` | `next.kind=FLOW_UNIT`이면 | 이름 "{title} 흐름 · {단계 이름}", 링크 `{ name: 'analysis-detail', params: { id }, query: { flow: unitId } }`를 만든다 (대시보드·머리 바가 같이 씀) |
| AC49 | 메뉴·셸 변경 PR은 | 올릴 때 | 본문 "공통·B 영역 변경"에 바뀐 파일을 적고 @JoonseobKim을 멘션한다. `06-화면설계서` 메뉴 그림 설명을 같은 PR에서 고치고 스크린샷은 REL-1 재촬영으로 미룬다 |
| AC50 | 1440·375 × 라이트·다크 | 바꾼 뒤 | ui-verifier로 대시보드·랜딩·메뉴 펼침·드로어를 보고 콘솔 에러 0 |

## 3. API 계약 (A ↔ B, 먼저 고정)

> Swagger Tag: `분석`(흐름 단원·흐름 내 말로 설명), 문항은 기존 `퀴즈`, 면접 질문은 기존 태그. 구현 뒤 `docs/api/openapi.json`과 일치해야 한다(contract-checker). **12/21 구현 중 계약을 바꾸면 이 절을 먼저 고치고 두 레인에 알린다.**

### 3.1 `GET /api/analyses/{id}/flow-units`

- 권한: 분석을 볼 수 있는 사람 (비회원 공개 분석 포함, 비밀 링크는 `X-Share-Token`). 비주인은 단계 파일이 모두 선별 파일인 흐름만(공식 샘플은 예외, UX-17 AC42)
- 응답 `200`

```json
{
  "ui": "FLOW_UNITS",
  "status": "DONE",
  "summary": { "total": 5, "explained": 2 },
  "units": [
    {
      "id": 41,
      "no": 1,
      "title": "로그인",
      "oneLine": "아이디·비밀번호를 확인하고 로그인 토큰을 돌려줘요",
      "method": "POST",
      "path": "/api/auth/login",
      "stepCount": 5,
      "grounded": true,
      "progress": { "read": true, "checked": true, "explained": true, "interviewAnswered": 1 },
      "nextStage": "DONE"
    },
    {
      "id": 42,
      "no": 2,
      "title": "할 일 추가",
      "oneLine": "입력한 할 일을 검사해서 DB에 저장해요",
      "method": "POST",
      "path": "/api/todos",
      "stepCount": 4,
      "grounded": true,
      "progress": { "read": true, "checked": false, "explained": false, "interviewAnswered": 0 },
      "nextStage": "CHECK"
    }
  ]
}
```

- `ui`: `FLOW_UNITS` | `CLASSIC`(스위치 꺼짐). `status`: `OFF`(전체 실행 꺼짐) · `PENDING` · `RUNNING` · `DONE` · `PARTIAL` · `NONE`(고를 흐름 0개). 실행 행이 아직 없으면 분석 DONE은 `OFF`, 진행 중은 `PENDING`이고, UX-8 전에 끝난 실행(FLOWS 안 돎)은 흐름이 있으면 `PARTIAL`, 없으면 `NONE`이다(11절). 흐름의 `oneLine`(`flow_unit` 실패, AC5)과 단계의 `sentence`·`why`·`symbol`·`startLine`·`endLine`은 null일 수 있다. `nextStage`: `READ` · `CHECK` · `EXPLAIN` · `INTERVIEW` · `DONE`. 비회원은 `progress`가 모두 false·0
- 에러: 404 `ANALYSIS_404`(없음·볼 수 없음)

### 3.2 `POST /api/analyses/{id}/flow-units`

- 권한: 주인. 본문 없음. 응답 `202` `{ "status": "PENDING" }`

| 상태 | 코드 | 언제 |
|---|---|---|
| 404 | ANALYSIS_404 | 없음·주인 아님 |
| 409 | ANALYSIS_033 | 분석이 DONE이 아님 |
| 409 | ANALYSIS_034 | 전체 실행(ROUTE 또는 FLOWS)이 아직 진행 중 (기존 코드, 12-21 구현 때 더함) |
| 409 | ANALYSIS_035 | 흐름이 이미 `DONE` (새 코드) |
| 409 | ANALYSIS_036 | 요청 경로(ROUTE)가 아직 없음 (새 코드) |
| 503 | LLM_001 | 비상 스위치·하루 토큰 상한 |

### 3.3 `GET /api/analyses/{id}/flow-units/{unitId}`

- 권한: 3.1과 같음
- 응답 `200`

```json
{
  "id": 42,
  "no": 2,
  "title": "할 일 추가",
  "oneLine": "입력한 할 일을 검사해서 DB에 저장해요",
  "method": "POST",
  "path": "/api/todos",
  "grounded": true,
  "steps": [
    { "order": 1, "layer": "vue", "fileId": 310, "path": "frontend/src/views/TodoView.vue", "symbol": "addTodo", "startLine": 42, "endLine": 55,
      "sentence": "`addTodo()`가 입력한 제목을 POST /api/todos로 보내요.", "why": "화면에서 받은 입력을 서버로 넘기는 시작점이에요.", "grounded": true },
    { "order": 2, "layer": "controller", "fileId": 101, "path": "backend/src/main/java/com/example/todo/web/TodoController.java", "symbol": "create", "startLine": 30, "endLine": 38,
      "sentence": "`TodoController.create()`가 본문을 @Valid로 검사하고 서비스로 넘겨요.", "why": "잘못된 입력을 업무 로직 전에 막아요.", "grounded": true },
    { "order": 3, "layer": "service", "fileId": 102, "path": "backend/src/main/java/com/example/todo/TodoService.java", "symbol": "create", "startLine": 18, "endLine": 31,
      "sentence": "`TodoService.create()`가 로그인한 사용자 id를 붙여 저장을 맡겨요.", "why": "누구의 할 일인지 정하는 업무 규칙이 여기 있어요.", "grounded": true },
    { "order": 4, "layer": "mapper", "fileId": 140, "path": "backend/src/main/resources/mapper/TodoMapper.xml", "symbol": "insert", "startLine": 12, "endLine": 16,
      "sentence": "`insert`가 todos 테이블에 한 줄을 넣어요.", "why": "실제로 DB에 남기는 곳이에요.", "grounded": true }
  ],
  "checks": {
    "available": true,
    "quizId": 77,
    "questions": [
      { "id": 901, "type": "MCQ", "question": "`TodoController.create()`에서 @Valid가 하는 일은?", "code": null,
        "choices": ["본문 값을 검사한다", "DB에 저장한다", "토큰을 만든다", "화면을 다시 그린다"], "stepOrder": 2, "lastResult": "CORRECT" },
      { "id": 902, "type": "MCQ", "question": "할 일의 주인(사용자 id)을 정하는 단계는?", "code": null,
        "choices": ["TodoView.addTodo", "TodoController.create", "TodoService.create", "TodoMapper.insert"], "stepOrder": 3, "lastResult": "WRONG" },
      { "id": 903, "type": "PREDICT_NEXT", "question": "이 코드 다음에 실행되는 곳은?", "code": "public TodoResponse create(Long userId, TodoRequest req) {\n    Todo todo = Todo.of(userId, req.title());\n    todoMapper.insert(todo);\n    return TodoResponse.from(todo);\n}",
        "choices": ["TodoMapper.xml · insert", "TodoView.vue · addTodo", "TodoController.java · create", "AuthService.java · login"], "stepOrder": 4, "lastResult": null }
    ]
  },
  "interview": {
    "available": true,
    "questions": [
      { "id": 5120, "question": "할 일을 추가할 때 요청이 어떤 층을 거치는지, 각 층이 왜 필요한지 설명해 주세요.", "stepOrders": [2, 3, 4], "lastGrade": null },
      { "id": 5121, "question": "@Valid 검사를 서비스가 아니라 컨트롤러에서 하는 이유는 무엇인가요?", "stepOrders": [2], "lastGrade": "PARTIAL" }
    ]
  },
  "selfExplanation": { "available": true, "last": { "id": 930, "status": "DONE", "passed": false } },
  "progress": { "read": true, "checked": false, "explained": false, "interviewAnswered": 0 },
  "nextStage": "CHECK"
}
```

- 정답·해설은 여기 없다(제출 응답에서만, F-14 규칙). `lastResult`: `CORRECT` | `WRONG` | null(안 풂). 비주인은 `checks.available=false`·`questions: []`, `interview`·`selfExplanation`도 `available=false`
- 에러: 404 `ANALYSIS_404` / 404 `ANALYSIS_037`(흐름 없음·볼 수 없음, 새 코드)

### 3.4 `PUT /api/analyses/{id}/flow-units/{unitId}/read`

- 권한: 로그인(남의 공유 분석은 3.1처럼 `X-Share-Token` 헤더를 함께 보낸다). 요청 `{ "read": true }`. 응답 `200` `{ "read": true }`. 에러: 401 `AUTH_401`, 404 `ANALYSIS_404`·`ANALYSIS_037`, 400 `COMMON_400`(`read` 없음)

### 3.5 확인 문제 제출 (기존)

- `POST /api/quizzes/{quizId}/attempts` `{ "answers": [{ "questionId": 901, "selectedIndex": 0 }, { "questionId": 902, "selectedIndex": 1 }, { "questionId": 903, "selectedIndex": 0 }], "partial": true }` — 응답의 `results[]`(`questionId`·정답 여부·해설·근거)는 지금 형식 그대로. 필드 이름은 기존 `QuizAttemptRequest`·`QuizAnswerRequest`를 따른다

### 3.6 `POST /api/analyses/{id}/flow-units/{unitId}/self-explanations`

- 권한: 주인. 요청 `{ "text": "할 일 추가 요청은 화면의 addTodo가 보내고, 컨트롤러가 @Valid로 검사한 다음 서비스가 사용자 id를 붙여 매퍼로 DB에 넣어요." }`
- 응답 `202` `{ "id": 931, "status": "PENDING" }`

### 3.7 `GET /api/analyses/{id}/flow-units/{unitId}/self-explanations`

- 권한: 주인. 내 최근 5개 (PENDING이면 FE가 2초마다 다시 부름)

```json
{
  "items": [
    {
      "id": 931,
      "flowUnitId": 42,
      "status": "DONE",
      "text": "할 일 추가 요청은 …",
      "passed": true,
      "result": {
        "items": [
          { "verdict": "CORRECT", "quote": "@Valid로 검사한 다음", "comment": "컨트롤러가 본문을 검사한다는 점을 맞게 짚었어요.", "stepOrder": 2, "startLine": 30, "endLine": 31 },
          { "verdict": "CORRECT", "quote": "사용자 id를 붙여", "comment": "주인을 서비스에서 정한다는 점이 맞아요.", "stepOrder": 3, "startLine": 20, "endLine": 22 },
          { "verdict": "MISSING", "quote": null, "comment": "응답으로 무엇을 돌려주는지(TodoResponse)가 빠졌어요.", "stepOrder": 3, "startLine": 30, "endLine": 30 }
        ],
        "feedback": "흐름 순서를 정확히 설명했어요. 응답까지 말하면 면접에서 더 단단해요."
      },
      "errorCode": null,
      "requestedAt": "2026-12-21T14:02:11+09:00"
    }
  ]
}
```

| 상태 | 코드 | 언제 |
|---|---|---|
| 400 | COMMON_400 | 글 30자 미만·1,000자 초과 |
| 401 | AUTH_401 | 비회원 |
| 404 | ANALYSIS_404 / ANALYSIS_037 | 분석 없음·주인 아님 / 흐름 없음 |
| 409 | ANALYSIS_033 | 분석이 DONE이 아님 |
| 429 | CONCEPT_004 (카드·파일 단위와 같은 코드) | 하루 20회 (카드·파일·흐름 합산) |
| 503 | LLM_001 | 비상 스위치·하루 토큰 상한 |

### 3.8 기존 응답에 더하는 필드

| API | 더하는 것 |
|---|---|
| `GET /api/analyses/{id}/quiz`·풀이 상세·오답 노트 | 문항 `type`에 `PREDICT_NEXT`, 문항에 `flowUnitId`(없으면 null)·`stepOrder`(없으면 null) |
| `GET /api/analyses/{id}/interview` | 질문에 `flowUnitId`(없으면 null) |
| `GET /api/analyses/{id}/journey` | `next.kind`에 `FLOW_UNIT`, 그때 `next.unitId`·`next.title`·`next.stage` |
| `GET /api/analyses/{id}/full-run` | `phases`에 `FLOWS`·`EXPLAIN` 키, `EXPLAIN.capped`(상한으로 못 한 파일 수) |
| `GET /api/analyses/{id}/files/{fileId}` | 선별 밖 파일도 EXPLAIN 해설이 있으면 `explanation`이 채워지고 `explanationSource: "FULL_RUN"` |

## 4. DB 변경

- Flyway: `V77__ux8_flow_units.sql` (12-20 계획은 V76이었으나 #560 `V76__quiz_fail_reason`이 먼저 써서 12-21 구현 때 V77로 바꿨다. 다른 레인은 마이그레이션을 만들지 않는다)
  - `analysis_flow_units(id BIGINT PK AUTO_INCREMENT, analysis_id BIGINT NOT NULL FK analyses ON DELETE CASCADE, no INT NOT NULL, method VARCHAR(10), path VARCHAR(500), title VARCHAR(60), one_line VARCHAR(200), steps JSON NOT NULL /* [{order, layer, fileId, path, symbol, startLine, endLine, sentence, why, grounded}] */, grounded TINYINT(1) NOT NULL, prompt_version VARCHAR(20), model VARCHAR(60), created_at DATETIME NOT NULL, UNIQUE(analysis_id, no))`
  - `flow_unit_reads(user_id BIGINT FK users ON DELETE CASCADE, flow_unit_id BIGINT FK analysis_flow_units ON DELETE CASCADE, read_at DATETIME NOT NULL, PRIMARY KEY(user_id, flow_unit_id))`
  - `quiz_questions` + `flow_unit_id BIGINT NULL`(FK ON DELETE CASCADE) · `step_order INT NULL`. `origin`에 `FLOW` 값, `type`에 `PREDICT_NEXT` 값 (열 길이 확인)
  - `interview_questions` + `flow_unit_id BIGINT NULL`(FK ON DELETE CASCADE) · `step_orders JSON NULL`
  - `self_explanations` + `flow_unit_id BIGINT NULL`(FK **ON DELETE SET NULL**: 파일 대상 V70과 같은 이유로, 흐름을 다시 만들 때 행이 지워져 하루 한도가 다시 열리지 않게. 12-21 구현 때 바꿈. 12-22 이슈 581: 다시 만들 때 `FlowUnitSaver`가 같은 method·path의 새 단원에 설명을 다시 이어, 통과한 설명이 단원 진행과 대시보드 주 지표(FR-1g AC78)에 남는다. 사라진 경로의 설명은 NULL로 남는다) + `passed TINYINT(1) NULL`(AC15 통과, 코드가 계산해 저장) + 인덱스 `(flow_unit_id, user_id, requested_at)`. "카드·파일·흐름 중 정확히 하나"는 MySQL이 CASCADE FK 열에 CHECK를 못 걸어(V69 주석) 서비스에서 지킨다
  - `analysis_files` + `explain_source VARCHAR(10) NULL`: EXPLAIN이 만든 해설이면 `FULL_RUN`(3.8절 `explanationSource`). 요청 시 설명 상태(`explain_status`)와 섞지 않으려고 따로 둔다 (12-21 구현 때 더함)
  - 전체 실행 단계(`FLOWS`·`EXPLAIN`)는 `analysis_full_runs.phases` JSON 키라 DDL 없음. EXPLAIN 해설은 F-28b 파일 해설 저장 그대로
  - 분석 삭제(soft delete)는 흐름 단원 행을 지우지 않고 `steps`·`one_line`만 비운다(요청 경로처럼). 행을 지우면 FLOW 문항과 그 풀이 기록이 CASCADE로 사라져 정답률 집계가 바뀐다. 흐름 내 말로 설명은 파일 단위와 같이 글·결과만 지운다
  - 전체 실행 다시 채우기(AX-1 `POST /full-run`)는 앞 실행의 FLOWS가 `DONE`이면 그 단계를 그대로 두고 흐름 단원을 다시 만들지 않는다(AC4 "경로를 다시 만들어도 단원은 그대로", 위와 같은 CASCADE 이유. 12-21 리뷰 반영). FLOWS가 `PARTIAL`·없음이면 `POST /flow-units`(AC10)와 전체 실행 다시 채우기가 흐름 단원을 다시 만들지만, **이미 다 만든 단원(면접 질문이 있는 단원)과 회원의 문항 풀이·면접 답이 있는 단원은 남기고** 만들지 못한 단원만 새로 만든다 (12-23 강사 리뷰 1번. 이전에는 모두 지워 풀이·면접 답·읽음이 사라졌다)
- 산출물: `03-ERD`·`Schema.sql`(`export-schema.mjs`)을 A 레인 PR에서 고친다

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | 새 route 없음. `/analyses/:id`(흐름 목록) · `/analyses/:id?flow=42`(흐름 하나) · `?view=classic`(되돌리기). router 파일은 C만 고친다 |
| B 컴포넌트 (새) | `components/analysis/flow/FlowUnitHome.vue`(한눈에 + 목록 + 한 문장), `FlowGlance.vue`, `FlowUnitRow.vue`, `FlowUnitView.vue`(4단계 틀), `FlowStageSteps.vue`(읽기 → 확인 → 내 말로 → 면접 진행 표시), `FlowReadStep.vue`, `FlowCheckStep.vue`, `FlowExplainStep.vue`, `FlowInterviewStep.vue`, `FlowToolsBar.vue`(보조 도구) |
| B 고침 | `views/AnalysisDetailView.vue`(분기·`?flow`·`?view`), `components/analysis/AnalysisQuizTab.vue`·`QuizOneByOne.vue`(흐름 묶음), `components/quiz/QuizQuestion.vue`·`WrongNoteItem.vue`(PREDICT_NEXT), `components/analysis/AnalysisFilesTab.vue`(전체 해설 배지), `views/interview/ProjectInterviewView.vue`(흐름 칩), `scripts/lib/demo/scenes.mjs` |
| C 컴포넌트 | 새 `components/common/MoreText.vue`, `utils/tagline.js`. 고침: `utils/navItems.js`, `components/shell/*`(AppSidebar·NavDrawer·bottomTabs·CommandPalette 항목), `layouts/AppShell.vue`·`GuestShell.vue`, `router/routes/*.js`(**`meta.nav`만**), `utils/commandItems.js`, `utils/journeyNext.js`, `views/landing/**`, `views/dashboard/DashboardView.vue`(문구·MoreText만), `views/AnalysisRequestView.vue`(안내 문단만), `views/reviewplan/ReviewHubView.vue`(안내만), `views/interview/InterviewHomeView.vue`(안내 문단 + 프로젝트 링크에 `tab` 쿼리 넘기기, AC41), `views/help/HelpStartView.vue`, `index.html`, `README.md` 첫 줄 |
| store | 새 store 없음. 흐름 화면은 지역 상태 + `useLatestRequest` |
| API 함수 (B) | `src/api/analyses.js`: `fetchFlowUnits()`, `fetchFlowUnit()`, `startFlowUnits()`, `markFlowUnitRead()`, `requestFlowSelfExplanation()`, `fetchFlowSelfExplanations()`. 문항 제출·면접 답은 기존 함수 |
| 상태별 UI | 목록: 골격 / PENDING·RUNNING 진행 줄 / NONE·OFF·CLASSIC → 지금 화면 / 에러 → 지금 화면 + 작은 안내. 흐름: 단계별 빈 상태(문항 0개, 질문 0개), 비주인 잠금 문구, PENDING 점(동작 줄이기면 정지), FAILED "다시 시도", 429 한도 문구 |
| 디자인 | 물음길 규칙(NU-1)·금지 목록(`frontend/CLAUDE.md`). 진행 표시는 UX-7 `JourneyBar` 모양(StateIcon)을 따른다. 글은 단계마다 한 줄 + "왜?" 한 줄 |

## 6. LLM

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | 전체 실행(AX-1 `FullAnalysisJob`) 단계 순서: DIGEST → MODULE → ROUTE → **FLOWS** → EXPAND → EMBED → **EXPLAIN**. FLOWS는 ROUTE 바로 뒤라 학습을 빨리 시작하고, 가장 무거운 EXPLAIN은 맨 끝. 흐름 내 말로 설명은 요청 시 비동기(`SelfExplanationLauncher` 재사용) |
| 새 `LlmStage` | `FLOW_UNIT`(`flow_unit`), `FLOW_SELF_EXPLAIN`(`flow_self_explain`). EXPLAIN은 기존 `file` 단계 그대로(프롬프트 안 고침) |
| 프롬프트 파일 | `prompts/flow_unit/common.md`(수준 무관, `{{level}}`로 문장 난이도만), `prompts/flow_self_explain/common.md`(`{{level}}`). 첫 줄 `<!-- v1 -->`. 구분자 이스케이프·인젝션 방어 문구는 기존 템플릿과 같게 |
| 모델 | `stage-models`: `flow_unit: gpt-4.1`(분석당 1회, 학습 첫인상), `flow_self_explain: gpt-4.1-mini`. 키 검증 목록에 더한다 |
| 입력 | FLOW_UNIT: 고른 흐름마다 단계(파일 경로·층·메서드 이름·ROUTE 문장 + 메서드 본문 줄 범위만, 단계당 2,000자, 흐름당 8단계) + 회원 수준. FLOW_SELF_EXPLAIN: 흐름 단계 코드(번호 붙은 줄) + ROUTE 문장 + 내 글 |
| 출력 JSON 스키마 | `llm-schemas/{flow_unit,flow_self_explain}.json` (아래) |
| Mock fixture | `llm-fixtures/flow_unit.json`, `llm-fixtures/flow_self_explain.json`. `MockLlmClient`가 프롬프트의 흐름 번호마다 결정적 항목을 만든다(AX-1 digest와 같은 방식: 심볼은 입력에 실제로 있는 메서드 이름, 문장은 경로 기반). 원본 문구는 dev(DS-02-01)·저장소 자신만 |
| 캐시·재사용 | `flow_unit`: `(고른 흐름들의 단계 파일 content_hash 정렬 해시, prompt_version, model, level)` 키로 같은 저장소 재분석에서 재사용. EXPLAIN은 기존 파일 해설 캐시 그대로 |
| 속도·예산 | AX-1 `concurrency`·`tokens-per-minute`·429 백오프·하루 토큰 예산을 그대로 따른다. EXPLAIN 상한은 `analysis.full.explain.max-files`·`max-tokens` |

```json
// flow_unit.json 요지
{ "flows": [ { "no": 1, "title": "할 일 추가", "oneLine": "…", "steps": [ { "order": 1, "why": "…", "symbols": ["addTodo"] } ],
    "checks": [ { "question": "…", "choices": ["…","…","…","…"], "answerIndex": 0, "explanation": "…", "stepOrder": 2, "symbols": ["create"] } ],
    "interview": [ { "question": "…", "keyPoints": ["…"], "stepOrders": [2, 3] } ] } ] }
// checks는 3개를 받는다(세 번째는 예측 문항을 못 만들 때만 씀, AC7)
// flow_self_explain.json: { "items": [ { "verdict": "CORRECT|PARTIAL|MISSING|WRONG", "quote": "…", "comment": "…", "stepOrder": 2, "startLine": 30, "endLine": 31 } ], "feedback": "…" }
```

## 7. 비용 추정

> 단가는 OpenAI 공개 가격(gpt-4.1 입력 $2.00·출력 $8.00, gpt-4.1-mini 입력 $0.40·출력 $1.60, 100만 토큰당)으로 잡은 **[추측]**이다. 실제 단가는 배포 전 OpenAI 가격 페이지에서 확인하고, 토큰 수는 12/23 재배포 사전 분석 실측(`llm_usage_logs`)으로 고친다.

| 항목 | 언제 | 토큰(보통) | 비용(보통) | 위쪽 끝 |
|---|---|---|---|---|
| FLOW_UNIT (gpt-4.1) | 분석당 1회 | 입력 ≈ 12,000 · 출력 ≈ 3,000 | ≈ $0.05 | 흐름 5개 × 8단계 × 2,000자 ≈ 입력 27,000 → ≈ $0.08 |
| FLOW_SELF_EXPLAIN (mini) | 요청마다 (하루 20회 한도 공유) | 입력 ≈ 6,000 · 출력 ≈ 600 | ≈ $0.004 | 20회 ≈ $0.08/사람·일 |
| EXPLAIN (mini, 기존 `file`) | 분석당 1회, 선별 밖 파일 | 파일당 입력 ≈ 1,500 · 출력 ≈ 800 → 150파일 ≈ 345,000 | ≈ $0.29 | `max-tokens` 600,000에서 멈춤 → ≈ $0.6 |
| 합계 (분석 1회에 더해지는 것) | | ≈ 360,000 | **≈ $0.35 (약 500원)** | ≈ $0.7 |

- 하루 토큰 예산 20,000,000(AX-1)은 그대로 둔다. 기존 분석 ≈ 15만 + 전체 실행 ≈ 70만에 36만이 더해져 분석 1회 ≈ 120만 토큰 → 하루 약 16회 분석까지(시연·리허설에 충분). 넘으면 AX-1 AC17대로 `PARTIAL`·`LLM_BUDGET`
- 시연 분석 재실행(12/23)은 3~4개 저장소라 ≈ $1.5 이내

## 8. 일정·레인·파일 경계

### 8.1 일정

| 날짜 | 할 일 |
|---|---|
| 12/20 (일) | 이 spec 승인 → 로드맵 행·결정로그 머지. 3절 계약 고정 |
| 12/21 (월) | 세 레인 동시 구현 (A: AC1~AC22, B: AC23~AC40 mock으로, C: AC41~AC50). 저녁에 A PR → 리뷰·Codex |
| 12/22 (화) | 오전 A 머지 → B가 develop 받아 실제 API로 확인 → B·C 머지. **밤까지 셋 다 머지** (못 하면 C → A → B, B는 스위치 끈 채) |
| 12/23 (수) | 재배포(O-1b 절차) + 시연 분석 흐름 만들기(AC10) + REL-1 리허설 2 |
| 12/24 (목) | 발표 |

- 레인은 **develop에서 시작**한다. #561(UX-7)은 12-20 20:44(KST) 머지되어 UX-7 화면·journey API가 develop에 있다.
- 마이그레이션 번호는 A만 쓴다(V77, #560이 V76을 먼저 써서 바꿈). 다른 PR이 먼저 V77을 쓰면 A가 커밋 직전에 바꾼다.

### 8.2 파일 경계 (두 레인이 같은 파일을 고치지 않는다)

| 레인 | 고치는 곳 | 손대지 않는 곳 |
|---|---|---|
| A (BE) | `backend/**` 전부(분석 `flow` 묶음·`full` 단계·퀴즈·면접·내 말로 설명·journey), `prompts/flow_unit/**`·`flow_self_explain/**`, `llm-fixtures`·`llm-schemas` 새 파일, `V77__ux8_flow_units.sql`, `application.yml`(`analysis.flow-units.*`·`analysis.full.explain.*`·`flows`·`stage-models`), `docs/api/openapi.json`, `docs/산출물/03-ERD.md`·`Schema.sql`·`07`·`08` | `frontend/**` 전부 |
| B (FE 분석 화면) | `views/AnalysisDetailView.vue`, `components/analysis/**`(새 `flow/` 포함), `components/quiz/QuizQuestion.vue`·`WrongNoteItem.vue`, `views/interview/ProjectInterviewView.vue`, `src/api/analyses.js`, 그 테스트, `scripts/lib/demo/scenes.mjs`, `docs/산출물/06-화면설계서.md` 분석 결과 절 | `router/**`, `components/shell/**`, `layouts/**`, `utils/navItems.js`·`journeyNext.js`, `views/dashboard/**`·`landing/**`, `backend/**` |
| C (FE 공통·문구) | 5절 "C 컴포넌트" 목록, `README.md` 첫 줄, `docs/산출물/06-화면설계서.md` 메뉴 절 | `views/AnalysisDetailView.vue`, `components/analysis/**`, `components/quiz/**`, `views/interview/ProjectInterviewView.vue`, `src/api/**`, `backend/**` |

- B와 C가 함께 쓰는 것: `journeyNext.js`(C가 만들고 B는 읽기만), `MoreText.vue`(C가 첫 커밋으로 먼저 push, B는 필요하면 C 머지 뒤 쓴다. B의 AC는 MoreText 없이 충족)
- `06-화면설계서.md`는 B·C가 다른 절만 고친다. 같은 줄을 건드리면 늦게 머지하는 쪽이 맞춘다

## 9. 테스트 계획

| AC | 위치 |
|---|---|
| AC1~AC3 | `analysis/flow/unit/FlowUnitPickerTest`(고정 경로 10개 → 기대 5개·순서, 0개·2개) |
| AC4·AC5 | `FlowUnitGeneratorTest`(mock 응답·지어낸 이름 재시도·실패 시 대체 이름) |
| AC6~AC8 | `FlowCheckBuilderTest`(FLOW 문항 3개, PREDICT_NEXT 정답·오답 결정성, 오답 부족 시 MCQ 대체), `analysis/full/FlowUnitIntegrationTest`(저장·퀴즈 없으면 문항 0개). 다시 만들기는 퀴즈가 있으면 덧붙이기만 해서(`saveMore`) FLOW 문항이 남는다 |
| AC9~AC14 | `FlowUnitIntegrationTest`(MockMvc: 권한·비주인 선별 규칙·상태·진행 계산·read 멱등·마지막 답 기준 checked·흐름만 다시 만들기) |
| AC15·AC16 | `FlowUnitIntegrationTest`(400·401·404·037·202 → 첨삭 DONE·passed), `FlowSelfExplanationParserTest`(통과 규칙 경계: WRONG 1·MISSING 2·CORRECT 1, 단계·줄 범위) |
| AC17·AC18 | `FlowUnitIntegrationTest`(흐름 질문 2개·면접 NONE·`flowUnitId`), `InterviewServiceTest`(다시 만들기·보관이 흐름 질문 유지) |
| AC19 | `FlowUnitIntegrationTest`(선별 밖 코드 파일만, 파일 수 상한 → `capped`) |
| AC20·AC21 | `FlowUnitIntegrationTest`(FLOW_UNIT next, `flows`·`explain` 끔 → SKIPPED), `FlowUnitServiceTest`(스위치 false → CLASSIC) |
| AC22 | `EvalPipelineTest`(mock으로 `flow_self_explain` 단계 끝까지), `FixtureProvenanceTest`(출처·eval 이름 없음) |
| AC23~AC34 | `flow/__tests__/*.spec.js`(Vitest), `AnalysisDetailView.spec.js`(`?flow`·`?view=classic`·CLASSIC·OFF·NONE·에러 분기) |
| AC35~AC38 | `QuizQuestion.spec.js`·`WrongNoteItem.spec.js`(PREDICT_NEXT), `AnalysisFilesTab.spec.js`, `ProjectInterviewView.spec.js`, `ResultHeaderBar.spec.js`(C의 `journeyNext.js` 머지 전에는 mock) |
| AC39·AC40 | ui-verifier(1440·375 × 라이트·다크), `demo.mjs --ci` |
| AC41~AC44 | `navItems.spec.js`(네 묶음·항목 보존 집합 비교·쿼리 항목 현재 표시), `InterviewHomeView.spec.js`(`tab` 넘기기), `AppSidebar.spec.js`·`NavDrawer.spec.js`·`AppBottomTabs.spec.js`·`CommandPalette.spec.js`, `routes.spec.js` |
| AC45~AC48 | `MoreText.spec.js`, `tagline.spec.js`(각 위치 문구 일치), `LandingSteps.spec.js`, `journeyNext.spec.js`, `DashboardView.spec.js`(이어서 하기가 흐름 단원으로) |
| AC49·AC50 | PR 본문 확인, ui-verifier |
| 계약 | contract-checker: 3절 ↔ `openapi.json` ↔ `src/api/analyses.js` (B가 A 머지 뒤) |

## 10. 범위 밖

- 기능 삭제·숨김 (사용자 결정: 하나도 빼지 않음)
- 흐름을 사용자가 직접 고르거나 순서를 바꾸기, 흐름 이름 고치기 (다음 버전)
- 전체 실행이 꺼진 옛 분석에 흐름 만들기 (다시 분석하면 된다)
- 실행 흐름 F-21(사용자가 고른 API의 LLM 흐름, 분석당 6개)은 그대로 보조 도구 안에 둔다. 흐름 단원과 합치지 않는다
- 줄 단위 실행 예측(변수 값 변화). 이번 예측 문항은 "다음에 실행되는 곳"(단계 단위)만
- 포트폴리오·자소서 화면 개편 (메뉴 자리만 옮긴다)
- 발표 자료 본문 (REL-1). 이 spec은 문구 한 줄(AC46)만 정한다

## 11. 결정 (12-20 김동환, 네 가지 모두 추천안. 결정로그 12-20)

| # | 질문 | 정한 것 | 검토한 다른 안 |
|---|---|---|---|
| Q1 | 되돌리기 스위치 기본값 | **켜짐**(`analysis.flow-units.ui: ${FLOW_UNITS_UI:true}`). 리허설에서 문제가 나면 `FLOW_UNITS_UI=false`로 BE 재시작만 하면 지금 화면이다 | 꺼짐으로 배포하고 리허설 뒤 켜기 |
| Q2 | 전체 파일 해설 비용 상한 | **선별 밖 150파일 · 분석당 60만 토큰** (`analysis.full.explain.max-files: 150`, `max-tokens: 600000`, ≈ $0.3~0.6) | 300파일·120만(≈ $1.2) / 80파일·30만(≈ $0.3) |
| Q3 | 전체 파일 해설 시점 | **분석 뒤 백그라운드**(전체 실행 맨 끝 EXPLAIN). 결과 화면은 지금 시간에 열린다 | 분석 직후 파이프라인 안(DONE이 늦어짐) / 파일을 열 때 요청(F-28b 버튼) |
| Q4 | 기획서 1절 한 줄 정의 | **바꾼다**. 이전 정의(11-26)는 아래 줄에 남긴다 | 그대로 두고 목표 한 줄만 더하기 |

구현 중 새로 생긴 것 (12-21, A 레인):

| # | 질문 | 상태 | 추천 |
|---|---|---|---|
| Q5 | 6절 `flow_unit` 캐시(같은 저장소 다시 분석 때 재사용)를 이번 PR에 넣을까 | **결정 필요** (이번 PR에는 없음, 후속 #566) | 후속 이슈로 미룬다: 분석당 1회(gpt-4.1, 약 3만 토큰 ≈ $0.08)라 절약이 작고, 캐시 표·키 계산이 더해져 12/22 머지 일정이 밀린다 |

구현에서 정한 세부 (계약은 그대로):
- 목록 `status`: 실행 행이 없으면 분석 DONE이면 `OFF`, 아니면 `PENDING`. 실행이 끝났는데 FLOWS가 돌지 않았으면(UX-8 전 실행) 흐름이 있으면 `PARTIAL`, 없으면 `NONE`(FE가 AC27 "흐름 만들기"를 보인다)
- `POST /flow-units`: ROUTE가 아직 진행 중이면 409 `ANALYSIS_034`(이미 진행 중), ROUTE가 끝나지 않고 실행도 끝났으면 `ANALYSIS_036`
- 흐름 면접 질문은 면접 질문 다시 만들기 중(`PENDING`)에도 답할 수 있다 (다시 만들기가 흐름 질문을 바꾸지 않으므로, AC18)
- 학습 길 `next`(AC20)는 흐름이 모두 `DONE`이면 지금(UX-7) 규칙으로 돌아간다

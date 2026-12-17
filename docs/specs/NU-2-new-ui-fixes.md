# NU-2 새 UI 실측 버그 수정

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #533) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | NU-2 (로드맵 `NU-2`, PR 본문 `Roadmap: NU-2`) |
| 우선순위 | 동결 뒤 예외 (NU-1 후속 수정, 12-16 사용자 "정리하고 시작해") |
| 영역 오너 | A 김동환. 디자인 공통(`views/landing`·`components/common`)·B 화면도 NU-1처럼 A가 고치고 PR에서 김준섭을 @멘션한다 |
| 관련 필수 요구사항 | ⑬ (화면·UI) |
| 의존 spec | NU-1 (새 UI 물음길, AC-H4), DS-09 (데모 데이터), WP-10 (팀 현황), V-3·WP-14 (시연 6장면 선택자) |
| 관련 이슈 | 없음 (B 영역 "함께하는 사람" 추천은 follow-up 이슈 #530 → PR #531로 해결, 8절) |
| 승인 | 김동환 2026-12-16 |

## 1. 목적

NU-1a~h 머지 전 실측 점검(`.harness/review/04-앱-실측.md`, 01·02 보고서)에서 나온 작은 버그를 한 PR로 고친다. 시연(12/24)·스크린샷 재촬영(ST-1)·최종 배포(O-1b) 전에 **모바일 첫 화면, 가로 밀림, 틀린 빈 상태 문구, 반복 안내, mock 근거, 팀 현황 빈 창, 랜딩 첫 문장**을 바로잡는다.
**큰 UX 정리(메뉴 16→7, 대시보드 재구성, 복습 통합)와 분석 결과 머리 한 줄·탭 9→6은 하지 않는다** (분석 결과 정리는 AX-1 PR, 나머지는 나중 레인). 새 API·마이그레이션은 없다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다. 화면 측정 AC(390×844)는 ui-verifier의 Playwright 측정값을 PR 본문에 적는다.

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 390×844, 끝난 분석(v1, 시연 저장소 ZIP)의 주인 | `/analyses/:id`를 처음 열면 (스크롤 전) | 탭 줄(`[data-tabs-bar]`)의 아래끝이 하단 탭 바(`AppBottomTabs`) 위끝보다 위에 있어 탭이 첫 화면에 보인다 (라이트·다크). 1280에서는 머리 2단 배치가 지금과 같다. 시연 선택자(`button[data-level]`·`[aria-pressed]`·`[data-status=badge]`·`?tab=`)는 그대로다 |
| AC2 | 390×844 | 퀴즈(`/analyses/:id/quiz`)·결과·오답 노트에 공백 없는 긴 경로 보기(`src/main/resources/mapper/ArticleMapper.xml의 …`)가 있으면 | 보기 글이 줄바꿈되어 `document.documentElement.scrollWidth`가 390이다 |
| AC3 | 분석이 0개인 새 회원 | 대시보드 학습 현황 "이어서 학습"을 보면 | "모든 퀴즈를 풀었어요"가 아니라 빈 상태 문구("아직 푼 퀴즈가 없어요. 첫 분석을 요청해 보세요" 류)와 분석 요청 링크가 보인다. 분석이 있고 이어서 풀 퀴즈가 0개면 지금처럼 "모든 퀴즈를 풀었어요" |
| AC4 | 면접 질문 8개가 있는 면접 화면 (분석 면접 탭·프로젝트 면접) | 화면을 열면 | "오늘 남은 피드백 n/m회 · 실패하거나 서버 오류면 차감하지 않아요" 줄이 질문 목록 위에 **한 번만** 보이고, 질문마다의 "AI 피드백 받기" 버튼은 그 한 줄을 `aria-describedby`로 가리킨다. 다 썼을 때 버튼 비활성은 지금과 같다 |
| AC5 | 터치 기기(`pointer: coarse`) | 분석 결과 설명 수준 바꾸기(LevelSwitcher)를 보면 | 단축키 `[` `]` 안내가 보이지 않는다 (마우스 기기에서는 보인다) |
| AC6 | `mock` 프로필로 시연 저장소(studymate v1) ZIP을 분석하면 | 면접 질문 근거·개념 등장 위치·실행 흐름 단계 파일을 보면 | 근거가 모두 1번 파일 L1-L3이 아니라 프롬프트에 들어간 **여러 파일**에 나뉘고, 줄 범위가 파일마다 다르며 파일 길이 안에 있다. 흐름 단계 파일은 분석에 포함된 파일을 가리킨다 (같은 입력이면 같은 결과, 랜덤 없음) |
| AC7 | `demo` 프로필 DB, 팀 "스터디메이트" | 서버를 띄운 날 팀 현황을 7일·30일로 보면 | 팀장·팀원(민준·서연·지호)의 퀴즈·복습 수와 마지막 학습일이 **서버를 띄운 날 기준 최근 날짜**로 채워져 두 창 모두 비어 있지 않다. 시연 회원 `sprout`의 기록은 시드가 만들지 않는다. 다시 띄워도 중복 행이 생기지 않는다 |
| AC8 | 1280×800 랜딩 | 히어로 제목을 보면 | 시안처럼 "AI가 쓴 코드, / 이제 내가 설명할 / 수 있게" 세 줄이고, 첫 줄이 형광펜 띠에 가리지 않는다 (J3). 390에서는 자연 줄바꿈이고 가로 스크롤이 없다 |
| AC9 | 390×844 | 대시보드·파일 탭·오늘 복습·퀴즈·면접 질문 5화면을 시안 Q-Mobile 보드와 나란히 보면 | 다른 점을 고치거나, 고치지 않는 것은 이 spec 9절에 이유와 함께 적는다 (NU-1 AC-H4 잔여). 5화면 모두 가로 스크롤이 없다 |

## 3. API 계약

없음. API·DTO·`openapi.json` 변경 없음.

## 4. DB 변경

- Flyway(`db/migration`): 없음
- 데모 시드(`demo` 프로필만): Flyway 밖 스크립트 `src/main/resources/demo/recent-activity.sql`을 `team.DemoRecentActivitySeed`(`@Profile("demo")`, `SmartInitializingSingleton`)가 **기동할 때마다** Flyway 뒤에 실행한다 (9절 결정 1)
  - `learning_days`에 민준·서연·지호의 `CURDATE() - INTERVAL n DAY` 행(최근 0~24일, 퀴즈·복습·읽기 수)을 `INSERT IGNORE`로 넣는다
  - `review_plans`에 같은 세 사람의 끝낸 계획(DONE, 시드 카드 이름으로 찾음)을 같은 (회원, 카드, 날짜)가 없을 때만 넣는다. 회원·카드당 TODO 하나 규칙(#329) 때문에 TODO는 넣지 않는다
  - 넣기 전에 이 스크립트가 전에 넣은 끝낸 계획(세 회원·시드 카드·DONE·MANUAL·CHECK·GOOD·`created_at` = 전날 0시)을 지운다. 날이 바뀐 뒤 다시 띄울 때마다 쌓이면 "12월 복습 10번" 챌린지가 기동한 날 수만큼 올라 달성·알림이 생긴다 (reviewer). `learning_days`는 표지가 없어 지우지 않는다(기록 수만 늘고 다른 효과는 없다). `done_at`은 미래가 되지 않게 `LEAST(NOW(), …)`
  - 회원·카드는 JOIN으로 찾아 없거나 숨긴 카드는 그 행만 건너뛰고, 시드가 실패해도 경고만 남기고 기동을 이어 간다(배포는 `prod,demo`). 이름 오타는 `DemoDataTest` NU2_AC7이 행 수(끝낸 계획 7건)로 잡는다
  - 넣은 뒤 세 사람의 미달성 챌린지 참여를 `ChallengeProgressService.recountOpen`으로 다시 센다 (DS-09 AC11 "progress = 다시 센 값")
  - Flyway 반복 마이그레이션으로 두지 않는 이유: 내용이 같으면 다시 적용되지 않아 날짜가 기동일을 따라가지 못하고, 플레이스홀더 치환(`${flyway:timestamp}`)은 꺼져 있다(backend/CLAUDE.md)
- 사용 테이블: `learning_days`, `review_plans`, `users`, `concepts` (읽기)

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| AC1 | `views/AnalysisDetailView.vue` 머리(`data-section=result-head`): 390에서 높이를 줄인다. 후보: 단축키 줄 숨김(AC5), "다음 할 일" 카드(`AnalysisNextAction`)를 `<lg`에서 한 줄짜리로, 보조 줄(“어떻게 골랐나요?”·남은 횟수)을 작게. 줄일 양은 측정으로 정한다. 1280 배치는 바꾸지 않는다 |
| AC2 | `components/quiz/QuizQuestion.vue`·`WrongNoteItem.vue`(+결과 보기): 보기 글에 `wrap-anywhere`(overflow-wrap:anywhere) |
| AC3 | `components/dashboard/LearningSummaryPanel.vue`: `noAnalyses`면 빈 상태 문구 (`data-message=continue-none`), 아니면 지금 문구 (`continue-empty`) |
| AC4 | `components/interview/InterviewTab.vue`(목록 위 1회 `AiRemainingNote`), `InterviewAnswerBox.vue`(질문마다 줄 제거, 부모가 준 id를 `aria-describedby`로). 프로젝트 면접 화면도 같은 컴포넌트를 쓰는지 확인 |
| AC5 | `components/analysis/LevelSwitcher.vue`: 단축키 줄에 `pointer-coarse:hidden`(Tailwind 4 변형) |
| AC8 | `views/landing/LandingHero.vue`: `lg` 이상에서 줄 나눔 고정(`<br class="hidden lg:block">`), 형광펜 띠 줄 간격 조정 |
| AC9 | 시안 캔버스 `project/Q-Mobile*.dc.html`(artifacts MCP `read_file`)과 ui-verifier 390 스크린샷 대조 |
| 상태별 UI | AC3 빈 상태, AC4 사용량 모름·다 씀·일시 정지는 `AiRemainingNote` 그대로 |

## 6. LLM (mock만)

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | INTERVIEW, CONCEPT, FLOW (실호출 없음, `MockLlmClient`만) |
| 프롬프트 파일 | 바꾸지 않음 |
| Mock fixture | `llm-fixtures/interview.json`·`concept.json`·`flow/*.json` |
| 방식 | 퀴즈 근거(`fillQuizEvidence`)처럼 `MockLlmClient`가 프롬프트의 `<<<FILE no=.. path=..>>>` 블록을 읽어 fixture의 `fileNo`·`lines`·`lineHint`·`path`를 **프롬프트에 있는 파일에 돌아가며** 붙이고, 줄 범위는 그 파일 줄 수 안에서 문항마다 다르게 고른다 (결정적). 프롬프트에 파일 블록이 없으면 fixture 그대로 |
| 데이터 | dev·demo split만 (`data/datasets.json`: DS-02-01 dev, DS-09 demo). eval 데이터 쓰지 않음 |

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `AnalysisDetailView.spec.js#AC1_…`(모바일 축약 클래스) + ui-verifier 390 측정 (탭 줄 bottom ≤ 하단 탭 바 top) | Vitest + Playwright 측정 |
| AC2 | `QuizQuestion.spec.js#AC2_…`·`WrongNoteItem.spec.js` (줄바꿈 클래스) + ui-verifier 390 scrollWidth | Vitest + 측정 |
| AC3 | `LearningSummaryPanel.spec.js#AC3_…` (분석 0개 / 분석 있음 두 경우) | Vitest |
| AC4 | `InterviewTab.spec.js#AC4_…` (질문 8개 → 안내 1개, 버튼 aria-describedby), `InterviewAnswerBox.spec.js` 갱신 | Vitest |
| AC5 | `LevelSwitcher.spec.js#AC5_…` (`pointer-coarse:hidden` 클래스) | Vitest |
| AC6 | `MockLlmClientTest#AC6_…` (파일 3개 프롬프트 → 근거 fileNo 2개 이상·줄 범위 다름·범위 안, 같은 입력 같은 출력) | JUnit 단위 |
| AC7 | `DemoDataTest#NU2_AC7_…` (기동 뒤 팀 현황 SQL 7일·30일 합계 > 0, 다시 실행해도 행 수 같음, sprout 행 없음) + 기존 AC11 챌린지 달성도 불변식 | Testcontainers 통합 |
| AC8 | `LandingHero.spec.js#AC8_…` (줄 나눔 요소) + ui-verifier 1280·390 스크린샷 | Vitest + 측정 |
| AC9 | ui-verifier 390 5화면 스크린샷 ↔ Q-Mobile 보드 | 수동 대조 (spec 9절 기록) |
| 회귀 | `node scripts/demo.mjs --ci` 6장면 (레인 BE :8081·FE :5174) | E2E 스모크 |

## 8. 범위 밖

- 분석 결과 머리 한 줄 바·탭 9→6·"다음 할 일" 중복 제거 (AX-1 PR)
- 옆 메뉴 16→7, 대시보드 "오늘의 길"·0 카드 숨기기, 복습 메뉴 통합, 퀴즈·복습 "내 코드 이 줄" 링크 (나중 레인)
- fixture 본문 글(개요·설명 문장)을 시연 저장소 내용으로 새로 쓰기 (9절 결정 2)
- **B 영역**: "함께하는 사람" 추천이 활동 없는 빈 계정(e2e 포함)을 거르지 않는 문제 (`PeopleMapper.findPopular`). NU-2에서 고치지 않고 follow-up 이슈 #530(`area:B`, 담당 JoonseobKim)으로 넘겼고 PR #531(12-17 머지)로 해결됐다. NU-2 PR 본문에서 김준섭을 멘션한다
- 랜딩 투어 동작 줄이기 시작 상태, 팀 현황 지표 글꼴(N6), 오늘 복습 앞면(L2·N5)

## 9. 결정 필요

- 없음. 12-16 사용자 결정: (AC7) 최근 날짜 learning_days·review_plans를 기동마다 다시 넣는 반복 시드, (AC6) MockLlmClient가 근거 파일·줄만 프롬프트 파일에 맞춘다 (fixture 본문 글은 그대로)
- AC9 Q-Mobile 대조 (12-17, ui-verifier 390×844 라이트·터치, 레인 BE local,demo + mock 분석. 보드는 `support.js` 없이 렌더되지 않아 HTML 구조·문구·순서로 비교). 5화면 모두 scrollWidth 390, 콘솔 에러는 로그인 전 refresh 401뿐이다. 아래 차이는 가림·밀림·문구 버그가 아니라 배치 재구성이라 NU-2에서 고치지 않고 남긴다
  - 대시보드: 시안은 오늘 진행 막대 + "오늘 N장 했어요 / 목표 10장", 앱은 "오늘 ■ 6 / 3"(■ = 달력 범례의 목표 채움) 한 줄. "오늘 할 일" 순서도 다르다 → 대시보드 "오늘의 길" 정리 레인(8절)
  - 분석 결과 파일 탭: 시안은 접이식 "파일 고르기" 줄 아래 바로 상세, 앱은 파일 30개 목록 뒤에 상세가 온다(목록 경로 줄바꿈). 탭 줄 끝 글자가 잘려 보이는 것은 시안도 9개 탭이라 같다 → 분석 결과 정리 AX-1
  - 오늘 복습: 순서·평가 버튼 날짜 형식은 같다. 설명 글자 수 안내가 시안 20~500자, 앱 30~1000자(서버 검증 값이라 시안을 고치는 쪽). 앱에만 선행 카드 링크·오늘 순서 목록이 있다
  - 퀴즈 풀이: 구조 같음. 뒤로가기 문구("분석으로 돌아가기" vs "studymate 분석으로 돌아가기")와 번호 원 손글씨 장식 위치만 다르다 → 퀴즈 "내 코드 이 줄" 링크 레인(8절)에서 함께
  - 면접 질문: 시안의 근거 층 3D 지도·범례·관련 카드 링크가 앱에 없고, 근거 경로가 전체 경로라 카드가 길다. 분류마다 번호가 1부터, 타이머 선택지(끔/60/120초 vs 끄기/1/2/3분), "다시 만들기" 위치(앱 위, 시안 아래)가 다르다 → 면접 화면 개편은 follow-up
  - 위 차이는 follow-up 이슈 #532(`area:A`)에 모았다

## 10. 구현 체크리스트

- [x] 브랜치 `feature/NU-2-new-ui-fixes` (레인 `nu-2`)
- [x] AC별 테스트 작성 (AC6·AC7·AC1은 red 확인, FE AC2~AC5·AC8은 테스트를 먼저 쓰고 따로 red를 돌리지 않음)
- [x] BE 구현 (AC6·AC7, green)
- [x] FE 구현 (AC1~AC5·AC8, green)
- [x] 측정 (12-17, 레인 BE local,demo): AC1 390 탭 줄 bottom 708 < 하단 탭 바 top 788(라이트·다크), 1280 머리 그대로 · AC8 1280 세 줄 · AC9 5화면 scrollWidth 390 (9절)
- [x] 시연 6장면 E2E 회귀 (장면 3은 AC6 때문에 범례를 펼쳐 확인하도록 고침)
- [x] reviewer 지적 사항 반영 (시드 기동 안정성·누적, mock 실패 흐름·개념 상한·줄 끝 정규식·미래 done_at, 경계 테스트)
- [x] 산출물 반영 (화면 설계서 06 SC-07)
- [x] 로드맵·WBS(04)·간트(05) NU-2 행, 결정로그·작업로그
- [x] follow-up 이슈 (B 추천) — #530, PR #531로 해결
- [x] PR #533 CI 초록 · Codex COMPLETE (지적 없음, head e558db9)
- [x] 상태 DONE (PR #533, 머지는 사람이 GitHub에서)

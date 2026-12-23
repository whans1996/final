# LP-1 랜딩 SC-01

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #281) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | LP-1 (로드맵 LP-1, 화면 SC-01, 요구사항 NF-01) |
| 우선순위 | T0 (기획서 7.4b, 시연 줄거리 첫 화면) |
| 영역 오너 | B 김준섭 |
| 관련 필수 요구사항 | 없음 (NF-01 사용성) |
| 의존 spec | F-29a·F-29b (토큰·공통 컴포넌트·`meta.layout: 'bare'`), SD-1 (`frontend/src/views/landing/sample.json`, 3절 계약), U-1a (`ShikiCode`), U-1b (`StructureGraph`), F-09 (`GET /api/concepts`) |
| 관련 이슈 | 없음 |
| 승인 | 김준섭, 2026-11-30 |

## 1. 목적

처음 온 방문자(로그아웃 상태)가 `/` 한 화면에서 "AI가 쓴 코드를 내 지식으로 만드는 서비스"라는 것을 알고, **실제 분석 결과 샘플**(수준별 설명 · 형광펜 코드 줄 · 개념 카드 · 퀴즈 · 코드 지도)을 직접 눌러 보고, 가입한 뒤 안내 없이 분석 요청(SC-05)까지 가게 한다 (NF-01). 시연은 로그아웃 상태의 이 화면에서 시작한다. 화면 인상은 **세련**이고 시그니처 두 개(형광펜·코드 지도)를 모두 보여 준다 (결정로그 11-25·11-27).

샘플은 FE 고정 JSON이라 서버 호출이 없어 실패하지 않는다. 서버를 부르는 것은 공개 카드 절 하나뿐이고, 그 절이 실패해도 다른 절에는 영향이 없다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `it('AC3 무료로 시작하기는 가입 후 분석 요청으로 가는 링크다')`

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 로그아웃 상태 | `/`에 들어가면 | `LandingView`가 앱 셸(옆 메뉴·윗쪽 메뉴) 없이 전체 폭으로 그려진다 (`meta.layout: 'bare'`). 랜딩 전용 윗막대(로고 · 개념 카드 · 로그인 · 회원가입 · 다크 토글 `ThemeToggle`)와 푸터가 있고, 랜드마크 `header`·`main`·`footer`, `h1` 1개, 절마다 `h2`가 있다. 기존 `HomeView.vue`(자리 표시)는 없앤다 |
| AC2 | 로그인 상태 | `/`에 들어가면 | `/dashboard`로 보낸다 (랜딩을 볼 수 없다). `guestOnly` 화면(로그인·가입)에 로그인 상태로 들어갔을 때와 관리자 권한이 없을 때 보내는 곳도 `home` → `dashboard`로 바꿔 두 번 돌지 않게 한다. 로그아웃하면 `home`으로 가서 랜딩이 보인다 (`useLogout` 그대로) |
| AC3 | 히어로 | 화면을 열면 | 한 줄 가치 제안(`h1`)과 보조 문구, 주 버튼 "무료로 시작하기", 보조 버튼 "샘플 분석 보기"가 있다. 주 버튼은 `/signup?redirect=/analyses/new` 링크다 (가입 후 SignupView가 분석 요청으로 보낸다). 보조 버튼은 샘플 절로 스크롤하고(reduced-motion이면 즉시) 샘플 절 제목에 포커스를 옮긴다 |
| AC4 | 샘플 절 | 수준 탭 입문·주니어·숙련(`BaseTabs`, 기본 **주니어**)을 바꾸면 | 그 수준의 `overview.summary`·`techStack`·`layers` 역할과 파일별 `role`·`summary`, 읽기 순서의 `reason`이 바뀐다. 개념·퀴즈·코드 지도·지금 보던 파일과 형광펜은 그대로다 (SD-1 3절: 개념·퀴즈는 수준별로 두지 않는다). 375px에서 탭 3칸은 가로 스크롤 없이 균등하다 |
| AC5 | 샘플 코드 상자 | 파일을 보여 주면 | `ShikiCode`로 문법 색을 칠하고, 1~`headerLines`줄(라이선스 머리 주석)은 "라이선스 머리 주석 N줄" 한 줄 버튼으로 접힌다 (`aria-expanded`, 누르면 펼침·다시 접기). 줄 번호는 원문 번호 그대로다 (접힌 뒤 첫 줄이 `headerLines + 1`). 형광펜 범위가 접힌 줄과 겹치면 자동으로 펼친다. 원문 내용은 지우지 않는다 (Apache-2.0 4(c)). 파일 목록 3개(경로·레이어·지금 수준의 `role`)에서 파일을 고를 수 있다 |
| AC6 | 첫 화면 | 랜딩을 열면 | 첫 개념(`concepts.items[0]`)이 고른 상태로 시작한다: 그 파일(`SampleXmlApplication.java`)을 보여 주고 `lineHint` 범위(L25~L30)에 형광펜이 칠해진다. 코드 상자는 **상자 안에서만** 스크롤하고 페이지는 움직이지 않는다 (첫 화면 `window.scrollY`가 0 그대로, `scrollIntoView`를 부르지 않음) |
| AC7 | 개념 카드 2~3개 (샘플) | 개념 하나를 누르면 | 그 개념의 파일로 바꾸고 `lineHint`(`L24` → 24~24, `L22-L25` → 22~25)를 형광펜으로 칠한다 (reduced-motion이 아니면 칠하는 연출 `animate`). 고른 개념은 `aria-pressed="true"`이고 `contextNote`가 보인다. 각 개념에 "카드 보기" 링크 `/concepts?keyword=<name>`(URL 인코딩)이 있다. `lineHint`를 읽을 수 없거나 범위가 파일 줄 수를 넘으면 파일만 바꾸고 형광펜은 칠하지 않는다 |
| AC8 | 읽기 순서 | 읽기 순서 목록을 보면 | `overview.readingOrder` 5개가 순서대로 경로·`reason`과 함께 보인다. 샘플 `files`에 있는 항목(id 3·7·12)만 버튼이고, 누르면 그 파일을 형광펜 없이 보여 준다. 나머지(5·9)는 버튼이 아니라 글자로만 보인다 |
| AC9 | 코드 지도 | 구조 그래프(`StructureGraphLoader`, `sample.structure` 노드 14·간선 7)에서 노드를 고르면 | 샘플 `files`에 있는 노드(3·7·12)는 패널에 "이 파일 코드 보기" 버튼이 나오고, 누르면 코드 상자가 그 파일(형광펜 없음)로 바뀌고 코드 상자로 스크롤한다. 다른 노드는 패널에 "샘플에는 이 파일 코드가 없어요"가 나오고 버튼·링크가 없다. SC-07 구조 탭의 기존 동작(파일 탭 `RouterLink`)은 그대로다. 간선의 `line`(MYBATIS는 고정 1)으로 형광펜을 칠하지 않는다 |
| AC10 | 샘플 퀴즈 1문항 | 선지를 고르고 "채점하기"를 누르면 | 서버를 부르지 않고 FE에서 `answerIndex`로 채점해 `QuizQuestion`(A, import만)의 결과 모드로 정답·오답·해설을 보여 준다. 고르기 전에는 "채점하기"가 비활성이다. 정답이면 정답 배지가 튄다(`popDelay`, reduced-motion이면 움직임 없음). 채점 뒤 "다시 풀기"(선택 초기화)와 "내 코드로 퀴즈 만들기"(AC3와 같은 가입 링크)가 보인다 |
| AC11 | 샘플 출처 | 샘플 절을 보면 | `source.attribution` 문구와 원본 링크(`source.url`, 새 탭 `rel="noopener noreferrer"`), "AI가 만든 결과를 사람이 다듬었습니다"(`generatedBy.curated`가 true일 때)가 보인다 (SD-1 3절 출처 표시, Apache-2.0 4(d)) |
| AC12 | 학습 흐름·마무리 | 아래로 내리면 | 학습 흐름 3단계(① 코드 올리기: ZIP·저장소 주소 → ② 수준별 설명·개념 카드 → ③ 퀴즈·복습, Lucide 아이콘 + 한 줄)와 마무리 버튼 "내 코드로 시작하기"(AC3와 같은 링크)가 있다. 375px에서 3단계는 세로로 쌓인다 |
| AC13 | 공개 카드 절 | 랜딩을 열면 | `fetchConcepts({ sort: 'POPULAR', size: 4 })`를 한 번 부르고 `ConceptCard` 최대 4장과 "전체 보기"(`/concepts`)를 보여 준다. 로딩 중 "불러오는 중…", 실패하면 그 절 안에 서버 `message`(없으면 기본 문구) + "다시 시도"(누르면 다시 부름), 0장이면 절 전체를 숨긴다. 어느 경우에도 샘플 절 등 다른 절은 그대로 그려진다 |
| AC14 | 반응형·다크 | 1280px·375px, 라이트·다크에서 열면 | 375px에서 페이지 가로 스크롤이 없고(코드 상자·그래프 안에서만 스크롤), 히어로 버튼이 세로로 쌓이며, 샘플 절은 코드 → 설명·개념 → 퀴즈 순 한 열이 된다. 1024px 이상은 코드와 설명·개념이 두 열이다. 다크에서 형광펜·코드 색·글자 대비가 읽힌다 (ui-verifier 4장, 콘솔 에러 0) |
| AC15 | sample.json 계약 | 테스트가 sample.json을 읽으면 | `version === 1`이고, 랜딩이 쓰는 필드가 있으며(세 수준 `overview`·`files`, `concepts.items` 2~3개, `quiz`, `structure`, `source.attribution`·`url`), 모든 개념의 `fileId`가 `files`에 있고 `lineHint`가 그 파일 줄 수 안이며 머리 주석(`headerLines`) 뒤를 가리킨다. A가 모양을 바꾸면 이 테스트가 먼저 깨진다 |

## 3. API 계약

새 API·변경 없음. 쓰는 것:

- `GET /api/concepts?sort=POPULAR&size=4` (F-09, 공개, 기존 `src/api/concepts.js`의 `fetchConcepts`). 응답 `items[]`의 `{ id, name, category, difficulty, summary, avgRating, wishCount }`를 `ConceptCard`에 그대로 넘긴다.
- 샘플 데이터: `frontend/src/views/landing/sample.json` (A 소유, SD-1 3절). **import만 하고 고치지 않는다.** 고칠 것이 있으면 A에게 이슈나 PR 코멘트로 알린다. FE에서 하는 변환은 `lineHint` 문자열 → `{ start, end }`뿐이다.

## 4. DB 변경

- Flyway: 없음
- 사용 테이블: 없음 (공개 카드 조회는 기존 API)

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/` (`name: 'home'`, `meta.layout: 'bare'`) → `views/landing/LandingView.vue`. `views/HomeView.vue`와 `views/__tests__/HomeView.spec.js`는 지운다 |
| 컴포넌트 (B, `views/landing/`) | `LandingView`(절 배치) · `LandingTopBar` · `LandingFooter`(서비스 한 줄 + 공개 화면 링크 개념 카드·커뮤니티·챌린지, bare 화면이라 `meta.nav` 대신 직접 둔다) · `LandingHero` · `LandingSample`(수준 탭·파일 목록·코드 상자·개념·읽기 순서·코드 지도·출처) · `LandingQuiz` · `LandingSteps` · `LandingPopularConcepts` · `lineHint.js`(`parseLineHint('L22-L25') → { start: 22, end: 25 }`, 못 읽으면 null) |
| 고치는 B 컴포넌트 | `components/replay/ShikiCode.vue`: `foldLines`(기본 0) prop 추가 (AC5, 0이면 지금과 같음) · `components/graph/StructureGraph.vue`·`StructureGraphLoader.vue`·`StructureNodePanel.vue`: `openableFileIds`(기본 null) prop + `open-file` 이벤트 추가 (AC9, null이면 지금처럼 파일 탭 `RouterLink`) |
| 공통 파일 (PR에 @whans1996 멘션) | `router/index.js`: `/` 라우트 교체 + `authGuard`에서 로그인 상태의 `home` → `dashboard`, `guestOnly`·`requiresAdmin` 실패 → `dashboard` (AC2) · `router/__tests__/authGuard.spec.js` · `App.spec.js`·`tailwindMigration.spec.js`가 `HomeView`를 참조하면 함께 고친다 |
| A 파일 | `components/quiz/QuizQuestion.vue`는 **import만** (결과 모드 `result: { correct, answerIndex, selectedIndex, explanation, choices }`). 모양이 맞지 않으면 A 파일을 고치지 않고 `LandingQuiz` 안에서 그린다 · `sample.json` import만 |
| 공통 컴포넌트 (그대로 사용) | `BaseButton` · `BaseTabs` · `BaseCard` · `AsyncState` · `ConceptCard` · `ThemeToggle` |
| store | `useAuthStore`(가드만). 새 store 없음 |
| API 함수 | `src/api/concepts.js`의 `fetchConcepts()` (기존). 늦은 응답은 `useLatestRequest`로 무시 |
| 상태별 UI | 샘플: 상태 없음(고정 JSON) / 공개 카드: 로딩 "불러오는 중…" · 에러 `message` + "다시 시도" · 빈 목록이면 절 숨김 |
| 모션 | 형광펜 칠하기(ShikiCode `animate`)·정답 배지 튀기·"샘플 분석 보기" 부드러운 스크롤만. 모두 `useReducedMotion`이면 끈다. 스크롤 연출(GSAP)은 U-1d |
| 문구 (초안, 구현 때 다듬음) | h1 "AI가 쓴 코드, 이제 내가 설명할 수 있게" · 보조 "수준별 설명 → 개념 카드 → 퀴즈·복습으로 내 프로젝트를 근거를 들어 설명하세요" |

## 6. LLM (AI 기능만)

해당 없음. 샘플 내용은 SD-1이 GMS 실행 결과를 사람이 다듬어 고정했다 (demo 분할 DS-02-04, eval 데이터 아님). LP-1은 LLM을 부르지 않는다.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `views/landing/__tests__/LandingView.spec.js` · `src/__tests__/App.spec.js`(bare 셸) | Vitest |
| AC2 | `router/__tests__/authGuard.spec.js` | Vitest |
| AC3, AC12 | `LandingView.spec.js` (링크 `to`, 스크롤·포커스는 `scrollIntoView` 모의) | Vitest |
| AC4~AC8, AC11 | `views/landing/__tests__/landingSample.spec.js` · `lineHint.spec.js` · `components/replay/__tests__/ShikiCode.spec.js`(접기) | Vitest |
| AC9 | `landingSample.spec.js` · `components/graph/__tests__/StructureNodePanel.spec.js`(openable·기본 동작 유지) | Vitest |
| AC10 | `views/landing/__tests__/LandingQuiz.spec.js` | Vitest |
| AC13 | `views/landing/__tests__/LandingPopularConcepts.spec.js` (`fetchConcepts` 모의: 성공·실패·다시 시도·0장) | Vitest |
| AC14 | ui-verifier `/` 1280·375 × 라이트·다크, 375 가로 스크롤 없음·콘솔 에러 0 | ui-verifier |
| AC15 | `views/landing/__tests__/sampleContract.spec.js` (컴포넌트 테스트 `landingSample.spec.js`와 대소문자만 다른 이름이면 macOS에서 한 파일이 되므로 따로 둔다) | Vitest |

## 8. 범위 밖

- 스크롤 연출(GSAP, 절이 나타나는 애니메이션) → U-1d (12/12~)
- 코드 지도의 "이해한 영역이 밝아짐"(본 파일·푼 퀴즈 노드 강조) → 이번에는 넣지 않는다 (사용자 선택 11-30)
- `sample.json` 내용·모양 변경 (A 소유. 필요하면 A에게 알림)
- 회원용 랜딩, 로그인 상태에서 랜딩 보기
- 시연 DB 공개 카드의 찜·리뷰 데이터 → DS-09
- BE 변경, 새 API, SEO 메타·OG 이미지, 다국어
- 퀴즈 결과 저장·복습 넣기 (비회원이라 서버 기록 없음)

## 9. 결정 필요

- 없음 (11-30 사용자 선택: 코드 상자 = B `ShikiCode` + 머리 주석 접기, 코드 지도 = 노드 누르면 코드 전환, 가입 후 = 분석 요청 SC-05, 첫 화면 = 첫 개념 형광펜. 기본 수준 탭 주니어는 대상 사용자·개념 출처(JUNIOR)에 맞춘 기본값)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/LP-1-landing`
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] FE 구현 (green)
- [x] ui-verifier 통과 (데스크톱·모바일, 라이트·다크)
- [x] reviewer 지적 사항 반영 (AC15 계약 테스트 복구 9e7fc1b, 권장 5건 5301143)
- [x] 산출물 반영: 06 화면 설계서 SC-01(현재 구현·스크린샷 `screens/SC-01-landing-{desktop,mobile}.png` 교체), 01 요구사항 정의서 NF-01 확인
- [x] PR 본문 `Roadmap: LP-1`, 공통 파일 @whans1996 멘션
- [x] PR CI 초록
- [x] 상태 DONE (PR #281)

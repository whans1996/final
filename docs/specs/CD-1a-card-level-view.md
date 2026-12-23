# CD-1a 카드 화면 개편: 카드 상세 내 수준 설명 탭 + 카드 화면 Tailwind 이전

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #265) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | CD-1a (로드맵 트랙 B, 계획 11/30~12/02. CD-1을 CD-1a·CD-1b로 나눔, 결정로그 11-29) |
| 우선순위 | T1 (기획서 7.4b "카드 상세 내 수준 화면") |
| 영역 오너 | B 김준섭. `concept` 화면·컴포넌트는 공통 파일이라 PR에서 @whans1996 멘션 (K-2가 같은 목록·필터 파일을 12/03부터 고친다) |
| 관련 필수 요구사항 | ⑤ 개념 카드, ⑨ 화면 |
| 의존 spec | F-10(상세), F-09(목록), F-11(리뷰), F-12(찜), K-1(`levels`·`viewerLevel` API, DONE), F-29a(토큰·공통 컴포넌트), V-4(`useLatestRequest`) |
| 관련 이슈 | 없음 (#243 `FOLLOW_SYSTEM`은 A 화면(AM-1)까지 옮긴 뒤라 이 PR에서 닫지 않는다) |
| 승인 | 김준섭 2026-11-29 |

## 1. 목적

K-1로 카드마다 수준별 한 줄 요약·본문 3벌(`levels`)과 내 수준(`viewerLevel`)이 응답에 오지만, 화면은 아직 공통 본문 하나만 보여 준다. 그래서 입문자와 시니어가 같은 글을 읽는다.
CD-1a는 ① 카드 상세 "설명" 절에 **입문·주니어·숙련 탭**을 두고 처음에는 내 수준 탭을 연다. ② 카드 목록·상세와 그 화면의 카드 컴포넌트를 **Tailwind·토큰으로 옮겨** 다크 모드에서도 바르게 보이게 한다 (F-29 "B 카드 상세 다크 우선").
B의 나머지 화면(커뮤니티·팔로우·피드·로그인·가입·설정·프로필·관리자 카드)은 CD-1b(11/30~12/02, CD-1a가 일찍 끝나 당김)가 옮긴다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_…` (Vitest는 `it('AC1 …')`)

용어: 수준 L의 글이 **있다** = `levels`에서 L 항목의 `summary`나 `body`가 null·빈 문자열이 아니다. 수준 순서는 `BEGINNER`(입문)·`JUNIOR`(주니어)·`SENIOR`(숙련)다 (탭·안내 문구의 이름은 가입·설정과 같은 `LEVELS` 라벨, 11-29).

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | `levels` 3개가 모두 비어 있는 카드(지금 시드 85장), 또는 `levels`가 없거나 배열이 아닌 응답 | `/concepts/:id`를 열면 | 탭 없이 지금처럼 "쉬운 설명" 절에 공통 `body`를 Markdown으로 보인다. `body`도 null이면 절을 제목째 숨긴다 (F-10 AC9 그대로) |
| AC2 | 수준 글이 하나 이상 있는 카드 | 화면을 열면 | `data-section="body"` 절 제목이 "수준별 설명"이 되고, 글이 **있는 수준만** 탭(`BaseTabs`, `aria-label="설명 수준"`)으로 위 순서대로 보인다. 글이 없는 수준은 탭을 만들지 않는다 |
| AC3 | 탭 L을 열었고 L의 `body`가 있을 때 | 내용을 보면 | L의 `summary`가 있으면 형광펜 강조 한 줄(`data-role="level-summary"`)로 먼저 보이고, 그 아래에 **L의 `body`**를 Markdown으로 보인다. 공통 `body`는 이 탭에 보이지 않는다. 다만 공통 `body`의 `## 주의` 항목 가운데 L의 `body`에 없는 것은 뒤에 `## 놓치기 쉬운 점`으로 붙인다 (12-11 개정, #461 (가). 주의 항목은 목록 줄과 문단 줄 모두, "더 읽기:" 링크 줄은 뺀다. 오늘 복습 카드 본문도 BE `CautionMerge`로 같은 규칙) |
| AC4 | 탭 L을 열었고 L의 `body`가 없을 때 | 내용을 보면 | L의 `summary` 강조 한 줄 아래에 **공통 `body`**를 Markdown으로 보인다 (기획서 6.1절 "없으면 공통 본문 + 내 수준 요약"). 공통 `body`도 null이면 요약 한 줄만 보인다 |
| AC5 | 로그인 회원(`viewerLevel: "JUNIOR"`)이고 주니어 글이 있을 때 | 화면을 열면 | 처음 열린 탭이 주니어이고, 그 탭 이름 옆에 "내 수준" 배지가 붙는다. 다른 탭을 누르면 그 수준 내용으로 바뀐다(←/→ 키로도 옮겨 간다, Reka Tabs) |
| AC6 | 로그인 회원의 수준 글이 없을 때 (예: `viewerLevel: "JUNIOR"`인데 입문·숙련 글만 있음) | 화면을 열면 | 가까운 수준을 연다: 입문 → 주니어 → 숙련 / 주니어 → 입문 → 숙련 / 숙련 → 주니어 → 입문 순서로 첫 번째로 글이 있는 수준. 탭 위에 "내 수준(주니어) 글이 아직 없어 입문 글을 보여 드려요." 안내(`data-role="level-fallback"`)가 보인다. 내 수준 탭이 없으니 "내 수준" 배지도 없다 |
| AC7 | 비로그인·탈퇴 회원(`viewerLevel: null`, 깨진 토큰은 #376부터 401) | 화면을 열면 | 입문 탭을 먼저 열고(없으면 AC6의 입문 순서), "내 수준" 배지와 AC6 안내는 보이지 않는다 |
| AC8 | 탭을 숙련으로 바꾼 뒤 | 관련 카드를 눌러 `:id`만 바뀌면 | 새 카드 기준으로 AC5~AC7 규칙대로 처음 탭을 다시 고른다 (앞 카드의 선택을 들고 가지 않는다). 탭 선택은 URL·저장소에 남기지 않는다 |
| AC9 | 이전 대상 12개 파일 (5절 표) | `src/__tests__/tailwindMigration.spec.js`가 파일 원문을 읽으면 | 어느 파일에도 `<style` 블록, 별칭 변수(`--color-primary`·`--color-background`·`--space-`·`--radius`), 16진 색(`#rgb`·`#rrggbb`)이 없다. 대상 목록은 이 테스트의 배열이 정본이고 CD-1b가 이어 붙인다 |
| AC10 | 라이트·다크 테마 | SC-09 `/concepts`, SC-10 `/concepts/:id`(수준 탭 있는 카드·없는 카드)를 1280px·375px로 열면 | ui-verifier에서 콘솔 에러·빈 화면이 없고, 다크에서 글자·배경·코드 블록·별점·형광펜 요약이 토큰 색으로 보인다(흰 배경 덩어리·검은 글자가 남지 않음). 375px에서 페이지 가로 스크롤이 없고 탭 줄과 긴 예제 코드는 그 안에서만 가로로 스크롤한다 (F-10 AC13) |
| AC11 | 이전 전후 | 기존 FE 테스트(5절 표의 spec 파일)를 돌리면 | 모두 통과한다. 화면 동작(검색 조건 쿼리, 찜·리뷰·복사·글쓰기·뒤로 가기, 늦은 응답 무시)은 바뀌지 않는다. 테스트가 클래스 이름으로 찾던 곳만 `data-*` 속성으로 바꾼다 |

## 3. API 계약

새 API·변경 없음. K-1이 넣은 `GET /api/concepts/{id}`의 `viewerLevel`·`levels`(언제나 3개, `{level, summary, body}`, 없는 값 null)를 그대로 쓴다. `docs/api/openapi.json`은 바뀌지 않는다.

```json
{
  "id": 92,
  "name": "GraphQL API (DGS)",
  "summary": "스키마로 정의한 질의를 한 엔드포인트에서 받는 API 방식이다.",
  "body": "## 핵심\n- 클라이언트가 필요한 필드만 고른다.",
  "viewerLevel": "JUNIOR",
  "levels": [
    { "level": "BEGINNER", "summary": "식당에서 메뉴판 대신 원하는 재료를 적어 주문하는 방식이에요.", "body": null },
    { "level": "JUNIOR", "summary": "@DgsQuery 메서드가 스키마의 Query 필드 하나를 맡아 결과를 돌려줍니다.", "body": null },
    { "level": "SENIOR", "summary": null, "body": null }
  ]
}
```

위 응답이면 탭은 입문·주니어 두 개, 처음 탭은 주니어("내 수준"), 주니어 탭 내용 = 주니어 요약 + 공통 `body`.

## 4. DB 변경

- Flyway: 없음
- 사용 테이블: 없음 (FE만)

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/concepts` → `ConceptListView.vue` (SC-09), `/concepts/:id` → `ConceptDetailView.vue` (SC-10) |
| 새 파일 | `components/concept/ConceptLevelTabs.vue` (props `levels`·`viewerLevel`·`body`, 절 내용 전체), `utils/conceptLevels.js` (순수 함수 `availableLevels(levels)`·`initialLevel(available, viewerLevel)`·`levelContent(levels, level, body)`), `src/__tests__/tailwindMigration.spec.js` (AC9) |
| 이전 대상 12개 | views: `concept/ConceptListView.vue`·`concept/ConceptDetailView.vue` / components/concept: `CodeBlock`·`ConceptAppearances`·`ConceptCard`·`ConceptFilterBar`·`ConceptReviews`·`MarkdownBody`·`ReviewForm`·`StarRating`·`UserWishes`·`WishButton` |
| 공통 컴포넌트 | 버튼 `BaseButton`(글쓰기·목록으로·리뷰 버튼), 태그 `BaseBadge`(카테고리·난이도, "내 수준"은 `tone="primary"`), 카드 `BaseCard`(`ConceptCard`), 탭 `BaseTabs`, 로딩·에러는 `AsyncState`가 맞으면 쓴다(문구는 F-10 AC13 그대로). 형광펜 요약은 `bg-highlight` 토큰 |
| `MarkdownBody` | `v-html` 없이 렌더하는 지금 방식을 유지하고, 요소별 스타일은 렌더러가 붙이는 Tailwind 클래스로 옮긴다 (F-10 AC14 테스트 유지) |
| 옮기지 않는 것 | `ReviewPlanAddButton.vue`(A 파일, AM-1·A 기능 PR) — 상세 화면에 그대로 둔다 |
| store | 없음 (탭 선택은 컴포넌트 상태) |
| API 함수 | 바뀌지 않음 (`src/api/concepts.js`의 `fetchConcept`) |
| 상태별 UI | 로딩 "불러오는 중…" / 404 안내 + 목록으로 / 에러 `message` (F-10 AC13 그대로) |
| 기존 테스트 (AC11) | `views/__tests__/ConceptDetailView.spec.js`·`ConceptListView.spec.js`, `components/concept/__tests__/*.spec.js` 7개 |
| 산출물 | `docs/산출물/06-화면설계서.md` SC-09·SC-10 스크린샷(라이트·다크, 데스크톱·모바일)을 `screens/CD-1a-*.png`로 넣고 SC-10 설명에 수준 탭을 적는다. `01-요구사항정의서.md` K-1 행의 "(화면은 CD-1)"을 CD-1a로 |

ui-verifier 데이터: 수준 글이 있는 카드는 로컬 `mock` 분석의 새 초안(`GraphQL API (DGS)`, 요약 3개)을 관리자 화면에서 공개해 만든다 (K-1 AC11). 시드 카드는 수준 글이 없어 AC1 화면으로 쓴다.

## 6. LLM (AI 기능만)

해당 없음 (K-1이 만든 데이터를 보여 주기만 한다).

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1~AC4, AC6·AC7 규칙 | `utils/__tests__/conceptLevels.spec.js` (`levels` 없음·배열 아님·빈 문자열, 수준별 가까운 순서 3종 × 글 조합, body 있음·없음·공통 body null) | Vitest 단위 |
| AC2~AC7 화면 | `components/concept/__tests__/ConceptLevelTabs.spec.js` (탭 개수·순서·aria-label, 강조 요약, 내 수준 배지, 안내 문구, 탭 클릭 전환) | Vitest |
| AC1·AC8 | `views/__tests__/ConceptDetailView.spec.js`에 추가 (탭 없는 카드, `:id` 변경 후 처음 탭 재선택) | Vitest |
| AC9 | `src/__tests__/tailwindMigration.spec.js` (`import.meta.glob(..., { query: '?raw' })`) | Vitest |
| AC10 | ui-verifier `/concepts`, `/concepts/{시드 카드}`, `/concepts/{공개한 초안}` × 라이트·다크 × 1280·375 | ui-verifier |
| AC11 | 5절 기존 spec 파일 전체 (`node scripts/verify.mjs fe`) | Vitest |

## 8. 범위 밖

- B 나머지 화면 이전(커뮤니티·팔로우·피드·로그인·가입·설정·프로필·관리자 카드) → **CD-1b** (11/30~12/02)
- 카드 목록에서 내 수준 카드를 앞에 두는 정렬, 스택·카테고리 먼저 거르기 → K-2 (A)
- 수준 글 편집 UI → S-1 (A, T2) (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절)
- 카드 상세 내 복습 상태·오답·완료 버튼 → J3-11·12 (B 여유 작업, T2)
- 탭 선택을 URL 쿼리·로컬 저장소에 남기기 (사용자 선택 11-29)
- `ReviewPlanAddButton` 등 A 파일 이전, #243 `FOLLOW_SYSTEM` 다시 켜기 (AM-1 뒤)
- 시드 카드 수준별 글 채우기 → K-3c·K-3d (A)

## 9. 결정 필요

- 없음 (11-29 사용자 선택: CD-1a·CD-1b 분할, 수준 탭 + 처음은 내 수준, 비로그인은 입문, 선택은 저장하지 않음)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/CD-1a-card-level-view`
- [x] Flyway 마이그레이션 (없음)
- [x] AC별 실패 테스트 작성 (red 확인) — AC1~9
- [x] BE 구현 (없음)
- [x] FE 구현 (green) — AC1~8 (conceptLevels.js·ConceptLevelTabs·상세 절), AC9 이전 12개, AC11 기존 테스트 통과(클래스 선택자 → `data-field`·`data-on`·`data-role`)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신 (없음)
- [x] contract-checker 통과 (`levels`·`viewerLevel` 사용처, 불일치 0건)
- [x] ui-verifier 통과 (FE 변경 시, 데스크톱·모바일, 라이트·다크. 수준 탭은 응답에 예시 글을 넣어 확인, 로그인 리뷰 폼·내 리뷰 상자 다크 확인)
- [x] reviewer 지적 사항 반영 (반드시 수정 0, 권장: 제목·별 크기, 헤더 버튼 폭, BaseTabs 슬롯 문서, 스크린샷 재촬영, 로그인 다크 확인)
- [x] 산출물 반영 (화면 설계서 SC-09·SC-10 설명·스크린샷 `screens/CD-1a-*.png`, 요구사항 정의서 K-1 행은 이미 CD-1a)
- [x] PR CI 초록 (Codex ✅ 5fe1418)
- [x] 상태 DONE (PR 머지 후)

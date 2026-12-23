# CD-1b B 나머지 화면 Tailwind 이전·다크 확인

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #269) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | CD-1b (로드맵 트랙 B, 계획 11/30~12/02. CD-1을 CD-1a·CD-1b로 나눔, 결정로그 11-29) |
| 우선순위 | T1 (F-29 "scoped CSS 전부 Tailwind 이전", 기획서 6절 5번 UI) |
| 영역 오너 | B 김준섭. 로그인·가입·설정·프로필·피드 항목·관리자 카드·관리자 셸은 공통 파일이라 PR에서 @whans1996 멘션 |
| 관련 필수 요구사항 | ⑨ 화면 (커뮤니티 ⑪·회원 ①·관리자 카드 ⑤ 화면) |
| 의존 spec | CD-1a(`tailwindMigration.spec.js`·이전 방식, DONE), F-29a(토큰·공통 컴포넌트), F-29b(앱 셸·`AdminLayout` AC13), V-4(`useLatestRequest`) |
| 관련 이슈 | #205 (A와 합의되면 AC10·AC11로 흡수하고 PR에 `Closes #205`. 합의 전에는 9절) |
| 승인 | 김준섭, 2026-11-29 (#205 AC10·AC11은 A 합의 시 유지, 9절) |

## 1. 목적

F-29a가 토큰·다크 테마를 넣었지만 B 화면 대부분은 아직 scoped CSS와 별칭 변수·16진 색을 써서, 다크 테마에서 흰 상자·검은 글자가 남는다. CD-1a가 카드 화면 12개를 옮겼고, CD-1b는 **나머지 B 화면 24개 파일과 담당 없는 공통 셸 3개**를 같은 방식으로 Tailwind·토큰으로 옮겨 라이트·다크 모두 바르게 보이게 한다.
화면 동작은 바꾸지 않는다. 예외는 #205 문구 두 개(탈퇴 안내에 팀 삭제, 관리자 카드 숨김 확인)로, A와 합의되면 같은 파일을 여는 이 PR에서 고친다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다 (Vitest는 `it('AC1 …')`)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 이전 대상 27개 파일 (5절 표) | `src/__tests__/tailwindMigration.spec.js`가 파일 원문을 읽으면 | 어느 파일에도 `<style` 블록, 별칭 변수(`--color-primary`·`--color-background`·`--space-`·`--radius`), 16진 색이 없다. 대상 배열은 CD-1a 12개 + CD-1b 27개 = **39개**이고, 개수 검사도 39로 바꾼다 |
| AC2 | 이전 전후 | 기존 FE 테스트(5절 "기존 테스트")를 돌리면 | 모두 통과한다. 화면 동작(검색·게시판 탭 쿼리, 글·댓글 CRUD, 첨부 선택, 작성 중 떠나기 확인, 팔로우·언팔로우, 피드 더 보기, 로그인·가입 검증 메시지, 설정 저장·탈퇴, 관리자 카드 상태 탭·검색·저장·삭제, 늦은 응답 무시)은 바뀌지 않는다. 테스트가 클래스 이름으로 찾던 곳만 `data-*` 속성으로 바꾼다 |
| AC3 | 커뮤니티 SC-14·SC-15·SC-16 (`/community`, `/community/:id`, `/community/write`·`/:id/edit`) | 라이트·다크 × 1280px·375px로 열면 | ui-verifier에서 콘솔 에러·빈 화면이 없고, 게시판 탭·글 행·본문·첨부 카드·댓글·입력창·버튼이 토큰 색으로 보인다(흰 배경 덩어리·검은 글자가 남지 않음). 375px에서 페이지 가로 스크롤이 없다 |
| AC4 | 피드 SC-17 `/feed`, 프로필 SC-18 `/users/:id`, 팔로우 목록 `/users/:id/follows?tab=followers|followings` | 같은 조건으로 열면 | AC3과 같다. 프로필 안의 A 컴포넌트(`UserChallenges`)는 옮기지 않으므로 그 영역은 판정에서 뺀다 |
| AC5 | 로그인 SC-02, 가입 SC-03, 설정 SC-19 `/me/settings` | 같은 조건으로 열면 | AC3과 같다. 입력 칸 테두리·초점 링, 필드 에러·폼 에러, 수준 선택, 탈퇴 영역(위험 색)이 다크에서도 구분된다 |
| AC6 | 관리자 카드 SC-20 `/admin/concepts`, `/admin/concepts/new`, `/admin/concepts/:id/edit` (ADMIN) | 같은 조건으로 열면 | AC3과 같다. 상태 탭 개수 배지, 표(375px에서는 표 상자 안에서만 가로 스크롤), 폼 칸, 상태별 버튼이 토큰 색으로 보이고 `AdminLayout` 관리자 메뉴도 다크에서 바르게 보인다 |
| AC7 | 관리자 홈 `/admin`, 없는 주소(NotFound) | 같은 조건으로 열면 | AC3과 같다 |
| AC8 | 공통 컴포넌트로 바꿀 수 있는 요소 | 이전하면 | 버튼은 `BaseButton`, 상태·개수 표시는 `BaseBadge`, 게시판·상태 탭은 `BaseTabs`(지금 동작·키보드 그대로), 폼 칸은 `FormField`를 쓴다. 맞지 않는 곳(예: 표 셀 안의 링크형 버튼)은 토큰 클래스로 두고 이유를 주석 한 줄로 적는다 |
| AC9 | 이전 범위 | PR diff를 보면 | A 파일(`UserChallenges`, `components/analysis`·`challenge`·`team`·`reviewplan` 등, 관리자 챌린지 화면)과 `HomeView`(LP-1)는 바뀌지 않는다 |
| AC10 (#205, 합의 시) | 로그인 회원이 `/me/settings` 탈퇴 영역을 보면 | 안내 문구를 읽으면 | 지금 문구에 "내가 만든 팀은 공유한 분석·팀 목표와 함께 삭제됩니다."가 더해진다 (`TeamService.deleteTeamsOwnedBy` 동작과 같게) |
| AC11 (#205, 합의 시) | ADMIN이 DRAFT·PUBLISHED 카드 편집에서 | "숨김"을 누르면 | `window.confirm("이 카드를 숨기면 카드 목록·검색·추천에서 빠지고, 분석에서 다시 추출되어도 새 초안이 생기지 않습니다. 숨길까요?")`를 띄우고, 취소하면 저장 요청을 보내지 않는다. 이미 HIDDEN인 카드의 "저장"과 다른 상태 버튼은 확인 없이 지금처럼 저장한다 |

AC11 문구의 "다시 추출되어도 새 초안이 생기지 않는다"는 BE 동작과 같다: `ConceptResponseParser`가 이름이 같은 HIDDEN 카드를 찾으면 새 초안을 만들지 않고 분석에도 연결하지 않는다 (`ConceptPrompts`는 HIDDEN을 프롬프트 목록에서 뺀다).

## 3. API 계약

새 API·변경 없음. `docs/api/openapi.json`은 바뀌지 않는다.

## 4. DB 변경

- Flyway: 없음
- 사용 테이블: 없음 (FE만)

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | SC-02 `/login`, SC-03 `/signup`, SC-14~16 `/community…`, SC-17 `/feed`, SC-18 `/users/:id`(+팔로우 목록), SC-19 `/me/settings`, SC-20 `/admin/concepts…`, `/admin`, NotFound |
| 이전 대상 (B 24개) | views: `LoginView`·`SignupView`·`MySettingsView`·`UserProfileView`·`UserFollowsView`, `community/FeedView`·`PostDetailView`·`PostListView`·`PostWriteView`, `admin/concept/AdminConceptEditView`·`AdminConceptListView` / components: `community/AttachmentPicker`·`BoardTabs`·`CommentForm`·`CommentItem`·`PostAttachment`·`PostComments`·`PostRow`, `follow/FollowSummary`·`FollowUserItem`, `feed/FeedItem`, `concept/admin/AdminConceptForm`·`AdminConceptStatusTabs`·`AdminConceptTable` |
| 이전 대상 (공통 셸 3개, 11-29 사용자 선택) | `layouts/AdminLayout`, `views/admin/AdminHomeView`, `views/NotFoundView` |
| 규모 | scoped CSS 약 1,900줄 (B 1,821 + 셸 84) |
| 옮기지 않는 것 | `HomeView`(LP-1이 랜딩으로 새로 만든다), `UserChallenges`·관리자 챌린지 화면·나머지 A 파일(AM-1) |
| 공통 컴포넌트 | `BaseButton`·`BaseBadge`·`BaseTabs`·`BaseCard`·`FormField`·`AsyncState`·`EmptyState` (AC8). 확인 창은 지금처럼 `window.confirm` (`ConfirmDialog` 교체는 범위 밖) |
| store·API 함수 | 바뀌지 않음 |
| 기존 테스트 (AC2) | `components/community/__tests__` 6개, `follow/__tests__/FollowSummary`, `feed/__tests__/FeedItem`, `concept/admin/__tests__/AdminConceptForm`, `views/__tests__/` `Login`·`Signup`·`MySettings`·`UserProfile`·`UserFollows`·`PostDetail`·`PostList`·`PostWrite`·`AdminConceptEdit`·`AdminConceptList` View, `views/community/__tests__/FeedView`, `layouts/__tests__/AdminLayout` |
| 산출물 | `docs/산출물/06-화면설계서.md` SC-02·03·14~20 스크린샷(라이트·다크 데스크톱, 다크 모바일)을 `screens/CD-1b-*.png`로 넣는다. #205 흡수 시 SC-19·SC-20 설명에 탈퇴 안내·숨김 확인을 적는다 |

ui-verifier 데이터: 로컬 `mock` 프로필에 회원 2명(팔로우 관계)·게시글(첨부 있음)·댓글과 ADMIN 계정을 만들어 확인한다. 만든 데이터는 끝나고 지운다.

## 6. LLM (AI 기능만)

해당 없음.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `src/__tests__/tailwindMigration.spec.js` (배열 39개, 개수 검사 39) | Vitest |
| AC2 | 5절 기존 테스트 전체 (`node scripts/verify.mjs fe`) | Vitest |
| AC3~AC7 | ui-verifier: 5절 화면 × 라이트·다크 × 1280·375 | ui-verifier |
| AC8·AC9 | reviewer (diff에서 A 파일·`HomeView` 변경 없음, 공통 컴포넌트 사용) | 리뷰 |
| AC10 | `views/__tests__/MySettingsView.spec.js`에 추가 (탈퇴 안내에 팀 삭제 문구) | Vitest |
| AC11 | `views/__tests__/AdminConceptEditView.spec.js`에 추가 (DRAFT·PUBLISHED 숨김 → confirm, 취소면 `updateAdminConcept` 안 부름, HIDDEN 저장은 confirm 없음) | Vitest |

## 8. 범위 밖

- A 화면 이전(`UserChallenges`, 분석·챌린지·팀·복습·퀴즈 화면) → AM-1 (A, 12/09~12/11). 관리자 챌린지 목록·수정은 #243 PR(B, 12/01)이 옮김 (스크린샷은 ST-1 PR, 06 SC-21 절 CD-1b 표)
- 랜딩 `HomeView` → LP-1 (B, 12/03~)
- #243 `FOLLOW_SYSTEM` 다시 켜기 (AM-1 뒤)
- `window.confirm`을 `ConfirmDialog`로 바꾸기
- 화면 배치·기능 변경 (#205 문구 두 개 말고는 보이는 동작을 바꾸지 않는다)

## 9. 결정 필요

- **#205 흡수 합의 (11-29 결과: 미흡수 → 12-01 B가 처리)**: 12-01 A 동의로 담당을 B로 바꾸고 `feature/issue-205-withdraw-hide-confirm` 이슈 브랜치에서 AC10·AC11 문구 그대로 고쳤다 (F-03 AC10·F-13 AC14에 반영). 이하 11-29 기록: PR #269까지 A 답이 없어 AC10·AC11은 구현하지 않았고, #205는 AM-1(A)에 그대로 둔다. 아래는 제안 당시 기록. 지금 담당은 A(AM-1)이다. 11-29 이슈 댓글로 A에게 CD-1b 흡수를 제안했다. A가 동의하면 이 줄을 지우고 AC10·AC11을 그대로 두고 이슈 담당자를 B로 바꾼다. 동의하지 않으면 AC10·AC11을 지우고 문구는 바꾸지 않는다.

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/CD-1b-tailwind-rest`
- [x] Flyway 마이그레이션 (없음)
- [x] AC별 실패 테스트 작성 (red 확인) — AC1 배열 39개 (27개 실패 확인). AC10·AC11은 #205 합의 대기
  - 주석의 이슈 번호(`#206`)가 3자리 16진 색에 걸려 검사 전에 주석을 뺀다 (11-29)
- [x] BE 구현 (없음)
- [x] FE 구현 (green) — 27개 파일 이전, AC2 기존 테스트 통과 (클래스 선택자는 `data-*`로, FormField 칸 에러는 `[data-field=x] [data-error]`로)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신 (없음)
- [x] contract-checker 통과 (API 변경 없음 확인, /pr-review) — API 변경이 없어 생략
- [x] ui-verifier 통과 (데스크톱·모바일, 라이트·다크) — 일반 15개·관리자 8개 라우트. 관리자 표 전체 탭 넘침 1건 수정(e6db7f1)
- [x] reviewer 지적 사항 반영 — 반드시 수정 0, 권장 5건 반영(6b62b49·ecdaf3b: 16진 색 4·8자리, th 정렬, 이유 주석, 다크 데스크톱 7장)
- [x] 산출물 반영 (화면 설계서 SC-02·03·14~20 스크린샷 `screens/CD-1b-*.png` 30장: 라이트·다크 데스크톱, 다크 모바일, vite preview 빌드본)
- [x] PR CI 초록 (Codex COMPLETE ecdaf3b)
- [x] 상태 DONE (PR 머지 후)

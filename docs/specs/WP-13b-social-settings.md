# WP-13b 소셜·설정 (가입·설정 화면, 알림 목록, 코드 블록, 대댓글, 회원 검색·추천, 관리자 글 관리)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #407) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-13b (WP-13을 둘로 나눈 뒤쪽. 앞쪽 WP-13a는 DONE, PR #400) |
| 우선순위 | T1 (트랙 B, 12-04 확장 계획) |
| 영역 오너 | B 김준섭 |
| 관련 필수 요구사항 | 명세서 "게시판·댓글 CRUD"(대댓글·관리자 삭제), "회원 CRUD"(비밀번호 변경·설정), ⑬ 화면 품질 |
| 의존 spec | WP-3 (가입 초대 코드·고지·동의·비밀번호 변경·모든 기기 로그아웃·알림 설정 API, DONE PR #393), NT-1 (알림·종 드롭다운, DONE), F-17·F-18 (게시판·댓글), F-02 (팔로우), U-1a (`useShiki`), WP-12a·WP-12b (`ConfirmDialog`·`BaseTabs`·행 목록·메뉴 3묶음, DONE), WP-13a (DONE) |
| 관련 이슈 | #394 (넘겨주기 A→B WP-3 가입·설정 화면, `Closes`), #369 (WP-13 묶음, `Closes`), #401 (메모 저장 중 입력 유실, `Closes`), #402 (/showcase 범위 밖 page, `Closes`) |
| 승인 | 김준섭 2026-12-06 |

## 1. 목적

초대 코드로 가입하는 시험 배포(O-1a, 12/12~13) 사용자가 가입 화면에서 비밀번호를 확인할 수 없고, 설정 화면에서 비밀번호를 바꾸거나 다른 기기를 로그아웃하거나 알림을 끌 수 없다 (서버 API는 WP-3 PR #393에 있다). 커뮤니티는 글에 코드를 붙이면 평문으로 보여 읽기 어렵고, 댓글에 답할 수 없으며, 알림은 종 드롭다운에서만 보이고, 함께 공부할 사람을 찾을 방법이 없다. 관리자는 남의 글·댓글을 지울 수 없다.
이 spec은 **WP-3 B 가입·설정 화면(#394)**, **J3 알림 목록·설정**, **J1 게시글 코드 블록**, **J7 대댓글**, **J4 회원 검색·추천**, **A2 관리자 글·댓글 삭제·신고 대기열**과 WP-13a 후속 #401·#402를 PR 하나로 끝낸다.
근거: `docs/점검/2026-12-04-확장계획.md` 2부 항목 표(A2·J1·J3·J4·J7·U17), 기획서 7.8절 1·35·36·38, 로드맵 WP-13b 행·넘겨주기 12/05 A→B WP-3, 이슈 #394 본문(받는 쪽 할 일·주의), #369.

**필수/나중** (기획서 7.8절 1. 필수 = 시연 6장면에 나오는 것·O-1a에 필요한 것): 시연 6장면에 커뮤니티는 없다. **#394 가입·설정 화면(AC1~AC6)은 필수**다 (O-1a 초대 가입자가 쓰는 화면이고, 서버가 이미 요구하는 동의·비밀번호 규칙을 화면이 따라야 한다). 나머지는 **나중**이고 12/14에 남으면 T2로 간다. 각 AC 끝에 표시한다. 구현 순서도 필수 → J7(마이그레이션) → J1 → J3 → J4 → #401·#402 → A2(맨 뒤)다.

**정한 것** (12-06 사용자 선택, 모두 추천안):
- PR 하나로 하고 A2는 맨 뒤에 한다. 12/09에 A2가 남으면 A2만 T2로 넘긴다 (A2 마이그레이션 V43은 A2를 구현할 때만 넣는다).
- J1은 ` ``` ` 울타리 블록만 코드 블록으로 그리고 Shiki(`useShiki`)로 색칠한다. 나머지 글은 지금처럼 평문이다. 글쓰기 화면에 "코드 블록 넣기" 버튼과 미리보기 탭을 둔다. 댓글은 평문 그대로다. **`v-html`을 쓰지 않는다** (Shiki `codeToTokens` 토큰을 `<span>`으로 그린다).
- J7은 **1단계**다. 답글의 답글은 같은 부모 아래에 붙고 "@상대 닉네임"이 보인다. 답글이 달린 댓글을 지우면 "삭제된 댓글입니다" 자리표시로 남고 답글은 유지된다. 답글을 받은 댓글 작성자에게 새 알림 `REPLY`가 간다 (설정에서 끌 수 있다).
- J4 추천은 **내 팔로잉이 팔로우한 사람**(겹치는 수 많은 순) → 모자라면 **팔로워 많은 순**으로 채운다(12-17 #530: 팔로워나 활동 기록이 있는 회원만). 화면은 새 `/people`(커뮤니티 메뉴 묶음)이다.

**뺀 것** (기획서 7.8절 35·38): A2 회원 정지, J5 관리자 지표·행위 기록, J2 도배 방지.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC9_답글은_부모_아래에_붙고_REPLY_알림을_보낸다()`

### WP-3 B 가입·설정 화면 (#394) **[필수]**

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 가입 화면(`/signup`)에서 | 비밀번호 칸 옆 눈 아이콘 버튼을 누르면 (U17) | 입력 `type`이 `password` ↔ `text`로 바뀌고 버튼의 `aria-pressed`와 `aria-label`("비밀번호 보기"/"비밀번호 숨기기")이 따라 바뀐다. 가입 화면에는 비밀번호 확인 칸을 두지 않는다 (보기 버튼이 그 역할을 한다, 12-06 구현 때 사용자 결정). A가 넣은 칸(초대 코드는 `inviteRequired`이거나 설정을 못 받았을 때 보임, 동의 체크 `agreeTerms`·`ageOver14` 둘 다 켜야 가입 버튼, `termsVersion` 그대로 보냄, `USER_004` → `details.inviteCode`, 고지 버전 변경 → `details.termsVersion`)은 그대로이고 `SignupView.spec.js` "WP-3 AC8" 묶음이 통과한다. 칸 배치·간격·오류 문구 위치는 WP-12b 폼 규칙(`FormField`)을 따른다 **[필수]** |
| AC2 | 로그인한 회원이 설정 화면(`/me/settings`) "비밀번호 변경" 절에서 | 현재 비밀번호·새 비밀번호·새 비밀번호 확인을 넣고 저장하면 | 화면이 먼저 확인 칸 불일치·가입과 같은 새 비밀번호 규칙(`utils/authValidation`)을 검사하고, 통과하면 `changePassword({ currentPassword, newPassword })`를 부른다. 성공하면 응답으로 `useAuthStore().setSession()`을 하고 칸을 비우고 "비밀번호를 바꿨어요. 다른 기기는 로그아웃됐어요"를 `aria-live="polite"`로 알린다. 세 칸 모두 AC1과 같은 보기 버튼이 있다 **[필수]** |
| AC3 | | 비밀번호 변경이 실패하면 | 400 `USER_001` → 현재 비밀번호 칸 아래 `details.currentPassword`, 400 `COMMON_400` → 새 비밀번호 칸 아래 `details.newPassword`(현재와 같음 포함), 403 `USER_005` → 절 위 "시연 계정은 비밀번호를 바꿀 수 없어요", 429 `COMMON_429` → "잠시 뒤 다시 시도해 주세요 (10분에 5번까지)". 실패해도 입력은 지우지 않는다 (현재 비밀번호 칸만 비운다) **[필수]** |
| AC4 | 로그인한 회원이 설정 화면 "로그인 기기" 절에서 | "모든 기기에서 로그아웃"을 누르면 | `ConfirmDialog`(`danger`, "이 기기를 포함해 모든 기기에서 로그아웃합니다")로 묻고, 확인하면 `logoutAll()`(204) → `useAuthStore().clear()` → `/login`으로 간다. 실패하면 대화창 안에 오류 문구를 보이고 로그인 상태를 유지한다 **[필수]** |
| AC5 | 로그인한 회원이 설정 화면 "알림" 절을 열면 | `fetchNotificationSettings()` 결과로 | 종류마다 한국어 라벨(`COMMENT` 내 글에 댓글 · `REPLY` 내 댓글에 답글 · `FOLLOW` 새 팔로워 · `CHALLENGE_COMPLETE` 챌린지 달성, 모르는 종류는 "기타 알림")과 스위치(`role="switch"`, `aria-checked`)가 보인다. 스위치를 바꾸면 바로 반영하고 `updateNotificationSetting(type, enabled)`를 부르며, 응답의 전체 목록으로 다시 그린다. 실패하면 스위치를 되돌리고 절 안에 오류 문구를 보인다. 요청 중인 스위치는 다시 누를 수 없다. 설정을 못 불러오면 절 안에 오류와 다시 시도 버튼만 보인다 **[필수]** |
| AC6 | 설정 화면 "탈퇴" 확인창과 랜딩 푸터 | 를 보면 | 탈퇴 확인창(`ConfirmDialog` `danger`로 바꿈. 지금 체크박스 + 비밀번호 칸은 유지)에 "팀장인 팀은 가장 먼저 가입한 팀원에게 넘어가고, 혼자인 팀은 삭제됩니다" 한 줄이 있다. 랜딩 푸터(`LandingFooter.vue`)에 `/terms` "이용 안내·개인정보 처리 방침" 링크가 있다. 설정 화면은 프로필 → 비밀번호 변경 → 로그인 기기 → 알림 → 탈퇴 순 절로 나뉘고 각 절 제목은 `h2`다 **[필수]** |

### J7 대댓글

| ID | Given | When | Then |
|---|---|---|---|
| AC7 | 회원이 글 P의 댓글 C(최상위)에 | `POST /api/posts/{postId}/comments`로 `{ "content": "...", "parentId": C }`를 보내면 | 201이고 응답 `parentId`가 C다. 답글 D(부모 C)에 `parentId: D`로 보내면 저장되는 `parentId`는 C이고(1단계), 응답 `replyToNickname`이 D 작성자 닉네임이다 (C에 바로 단 답글이면 C 작성자). `parentId` 없이 보내면 지금과 같은 최상위 댓글이다 **[나중]** |
| AC8 | | `parentId`가 다른 글의 댓글이거나, 없는 댓글이거나, 자리표시(삭제된) 댓글이면 | 404 `POST_003`. 글이 없으면 404 `POST_404` **[나중]** |
| AC9 | 회원 U가 V의 댓글(또는 답글)에 답글을 달면 | 저장 뒤 | V에게 `REPLY` 알림("회원님의 댓글에 답글을 남겼어요 · {글 제목 40자}", 링크 `/community/{postId}#comment-{새 답글 id}`)이 간다. U = V이면 보내지 않는다. 글쓴이에게 가는 `COMMENT` 알림은 최상위 댓글에만 보낸다 (답글에는 보내지 않는다). V가 설정에서 `REPLY`를 껐으면 보내지 않는다 **[나중]** |
| AC10 | 답글이 있는 댓글 C를 | 작성자가 지우면 (`DELETE`) | 204이고 C는 행을 남긴 채 `deleted_at`을 채운다. 목록에서 C는 `deleted: true`, `content: ""`, `authorId: null`, `authorNickname: null`이고 답글은 그대로 보인다. 답글이 없는 댓글은 지금처럼 행을 지운다. 자리표시 C의 마지막 답글이 지워지면 C 행도 함께 지운다. 자리표시 댓글은 수정·삭제·답글이 404 `POST_003`이다. 글 목록·상세의 `commentCount`는 자리표시를 세지 않는다 **[나중]** |
| AC11 | | `GET /api/posts/{postId}/comments`를 부르면 | 최상위 댓글을 작성 순으로, 각 최상위 바로 뒤에 그 답글을 작성 순으로 늘어놓은 평평한 목록이고, 항목마다 `parentId`(최상위 `null`)·`replyToNickname`(최상위·탈퇴한 상대 `null`)·`deleted`가 있다 **[나중]** |
| AC12 | 글 상세 댓글 절에서 | 회원이 댓글·답글의 "답글" 버튼을 누르면 | 그 댓글 묶음 아래에 답글 입력창(`CommentForm`, "@닉네임에게 답글" 안내)이 열리고 등록하면 그 묶음 끝에 붙는다. 답글은 한 단계 들여쓰기(375px에서도 본문 폭 280px 이상)로 보이고 "@닉네임"이 앞에 붙는다. 자리표시 댓글은 "삭제된 댓글입니다"만 보이고 버튼이 없다. 알림 링크의 `#comment-{id}`로 들어오면 그 댓글로 스크롤하고 잠깐 강조한다. 비회원에게는 답글 버튼이 없다 **[나중]** |

### J1 게시글 코드 블록

| ID | Given | When | Then |
|---|---|---|---|
| AC13 | 글 본문에 ` ```java ` … ` ``` ` 울타리가 있으면 | 글 상세를 열면 | 울타리 안은 고정폭 코드 상자(언어 이름 표시, 가로 스크롤, 복사 버튼)로, 밖은 지금처럼 줄바꿈을 살린 평문으로 보인다. 언어가 `useShiki`가 아는 것(`utils/shikiLang.js`)이면 라이트·다크 테마 색을 칠하고, 모르거나 없거나 Shiki를 못 불러오면 색 없이 그린다. 닫히지 않은 울타리는 글 끝까지 코드로 본다. **HTML로 해석하지 않는다** (`<script>`가 든 코드도 글자 그대로, `v-html` 없음). 서버 저장 형식·API는 바뀌지 않는다 **[나중]** |
| AC14 | 글쓰기·수정 화면에서 | "코드 블록 넣기" 버튼을 누르면 / "미리보기" 탭을 고르면 | 커서 위치(선택한 글이 있으면 그 글을 감싸)에 ` ``` `/` ``` ` 울타리를 넣고 커서를 안에 둔다 / AC13과 같은 렌더러로 본문을 보여 준다 (`BaseTabs` "쓰기·미리보기"). 글자 수 한도는 지금 그대로다 **[나중]** |

### J3 알림 목록

| ID | Given | When | Then |
|---|---|---|---|
| AC15 | 회원이 | `GET /api/notifications?unread=true`를 부르면 | 안 읽은 알림만 최신순으로, `total`도 안 읽은 수 기준이다. `unread`가 없거나 `false`면 지금과 같은 전체 목록이다 **[나중]** |
| AC16 | 회원이 `/notifications`를 열면 | 목록을 보면 | "전체 / 안 읽음" 탭(`BaseTabs`, 쿼리 `filter`)과 알림 행(`NotificationItem` 재사용, 20개씩 "더 보기"), "모두 읽음" 버튼이 있다. 행을 누르면 읽음으로 바꾸고 링크로 간다. "모두 읽음" 뒤 종 배지가 0이 된다(store). 비었으면 "아직 알림이 없어요"/"안 읽은 알림이 없어요". 종 드롭다운 아래에 "모든 알림 보기" 링크와 "알림 설정"(`/me/settings#notifications`) 링크가 있다. 비회원은 로그인 화면으로 간다 **[나중]** |

### J4 회원 검색·추천

| ID | Given | When | Then |
|---|---|---|---|
| AC17 | 회원이 | `GET /api/users/search?q=스프링&page=1&size=20`을 부르면 | 닉네임에 `q`(앞뒤 공백 제거, 대소문자 무시, `%`·`_`는 글자 그대로 = `LikeEscape`)가 들어간 **활동 중인** 회원을 닉네임 일치(같음 → 앞 일치 → 포함) 다음 id 순으로 준다. 나 자신·탈퇴 회원은 빠진다. 항목마다 `following`(내가 팔로우 중인지)·`followerCount`가 있다. `q`가 비었거나 30자를 넘으면 400 `COMMON_400`(`details.q`). 비로그인은 401 **[나중]** |
| AC18 | 회원 U가 A·B를 팔로우하고, A·B가 모두 X를, A만 Y를 팔로우할 때 | `GET /api/users/recommendations`를 부르면 | 최대 10명이고 X(`reason: "FOLLOWED_BY_FOLLOWING"`, `mutualCount: 2`, `via`에 A·B 중 닉네임 순 첫 사람) → Y(`mutualCount: 1`) 순이다. 모자라면 팔로워 많은 순(같으면 id 순) 회원으로 채우고(12-17 #530: 팔로워나 활동 기록이 하나라도 있는 회원만, 빈 계정은 채우지 않는다) `reason: "POPULAR"`, `mutualCount: 0`, `via: null`이다. 나 자신·이미 팔로우한 사람·탈퇴 회원은 어느 쪽에도 없다. 활동 회원이 모자라면 있는 만큼만 준다 **[나중]** |
| AC19 | 회원이 `/people`(메뉴 "함께하는 사람", 커뮤니티 묶음, 회원만)을 열면 | 화면을 보면 | 위에 닉네임 검색창(쿼리 `q`가 정본, 입력 300ms 뒤 검색, 20명씩 "더 보기"), 검색어가 없을 때는 "추천" 목록(이유 문구: "{via}님 외 n명이 팔로우해요"/"팔로워가 많은 회원")이 보인다. 행은 닉네임(프로필 링크)·수준·소개 한 줄·팔로워 수·팔로우 버튼이고 팔로우·취소는 기존 API로 바로 바뀐다(실패하면 되돌리고 알림). 검색 결과가 없으면 "'{q}'와 맞는 회원이 없어요" **[나중]** |

### WP-13a 후속 (#401·#402)

| ID | Given | When | Then |
|---|---|---|---|
| AC20 | 카드 상세 "내 메모"를 저장하는 동안 (#401) | 입력창을 보면 | 요청이 끝날 때까지 입력창이 `readonly`이고 저장 버튼이 "저장 중"으로 눌리지 않는다. 그래서 보낸 뒤 더 입력한 글이 응답으로 사라지는 일이 없다 (Vitest: 요청 중 `setValue`가 반영되지 않음) **[나중]** |
| AC21 | `/showcase?page=5`로 들어왔는데 공개 분석이 3개(1쪽)뿐이면 (#402) | 목록을 받으면 | `items`가 비고 `total > 0`이면 마지막 쪽(`ceil(total/size)`)으로 쿼리를 `replace`해 다시 부르고 목록과 쪽 이동이 보인다. `total`이 0일 때만 빈 문구를 보인다 **[나중]** |

### A2 관리자 글·댓글 삭제·신고 대기열 (맨 뒤)

| ID | Given | When | Then |
|---|---|---|---|
| AC22 | `ADMIN` 회원이 | 남의 글 `DELETE /api/posts/{id}`·남의 댓글 `DELETE /api/posts/{postId}/comments/{commentId}`를 부르면 | 204이고 작성자가 지운 것과 같다 (댓글은 AC10 규칙). 일반 회원이 남의 것을 지우면 지금처럼 403 `POST_403`/`POST_004`. 관리자도 남의 글·댓글을 **수정**할 수는 없다(403). 화면은 관리자에게 남의 글·댓글에도 "삭제"(관리자 표시) 버튼을 보이고 `ConfirmDialog`(`danger`)로 묻는다 **[나중]** |
| AC23 | 회원이 남의 글·댓글을 | `POST /api/posts/{postId}/reports` · `POST /api/posts/{postId}/comments/{commentId}/reports`로 `{ "reason": "SPAM" }`을 보내면 | 204이고 신고 행이 생긴다. 같은 회원이 같은 대상을 다시 신고하면 사유만 바뀌고 204다 (멱등). 사유 허용값 `SPAM`·`ABUSE`·`PRIVACY`·`OTHER` 밖이면 400 `COMMON_400`(`details.reason`), 내 글·댓글이면 400 `POST_005`, 대상이 없거나 자리표시면 404 `POST_404`/`POST_003`. 비로그인 401. 화면: 글·댓글의 "더 보기" 메뉴에 "신고"가 있고 사유 4개 라디오 대화창으로 보낸 뒤 "신고했어요"를 알린다 **[나중]** |
| AC24 | `ADMIN`이 | `GET /api/admin/community-reports?page=1&size=20`을 부르면 | 대상(글·댓글)마다 한 행으로 묶어 최근 신고 시각 순으로 준다: `targetType`·`targetId`·`postId`·`excerpt`(대상 본문 앞 80자, 글은 제목)·`authorId`·`authorNickname`·`reportCount`·`reasons`(사유별 수)·`lastReportedAt`. 일반 회원 403 `AUTH_403`, 비로그인 401 **[나중]** |
| AC25 | `ADMIN`이 대기열에서 | 대상을 삭제(AC22 API)하거나 `DELETE /api/admin/community-reports?targetType=POST&targetId=12`(무시)를 부르면 | 그 대상의 신고 행이 모두 지워져 대기열에서 빠진다 (204, 없어도 204). 작성자가 스스로 지운 대상·탈퇴로 지워진 대상의 신고도 함께 지워진다 (글이 지워지면 그 글 댓글의 신고도). `targetType` 허용값 밖이면 400 `COMMON_400` **[나중]** |
| AC26 | `ADMIN`이 `/admin/community-reports`(관리자 메뉴 "글 신고")를 열면 | 화면을 보면 | AC24 행 목록(대상 종류 배지·발췌·작성자·신고 수·사유 칩·최근 시각, 행을 누르면 그 글(댓글이면 `#comment-{id}`)을 새 탭으로)과 행마다 "삭제"·"무시" 버튼(`ConfirmDialog`)이 있고, 처리하면 행이 빠진다. 비었으면 "처리할 신고가 없어요" **[나중]** |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다 (contract-checker, CI가 검사). Swagger Tag: `커뮤니티`(댓글·신고), `알림`, `회원`(검색·추천), `관리자`(신고 대기열).
> AC1~AC6(필수)은 **새 API가 없다** (WP-3 PR #393의 `changePassword`·`logoutAll`·`fetchNotificationSettings`·`updateNotificationSetting`을 쓴다).

### `POST /api/posts/{postId}/comments` (바뀜: `parentId` 추가)

- 권한: 로그인 필요
- 요청

```json
{ "content": "저도 같은 데서 막혔어요. 프록시 때문이었어요.", "parentId": 101 }
```

- 응답 `201` (`CommentResponse`, 아래 목록 항목과 같은 형식)

```json
{
  "id": 140, "content": "저도 같은 데서 막혔어요. 프록시 때문이었어요.",
  "authorId": 9, "authorNickname": "스프링러버", "edited": false,
  "createdAt": "2026-12-07T14:10:05+09:00", "updatedAt": "2026-12-07T14:10:05+09:00",
  "parentId": 101, "replyToNickname": "코딩새싹", "deleted": false
}
```

- 에러

| 상태 | 코드 | 언제 |
|---|---|---|
| 400 | COMMON_400 | 내용 검증 실패 (지금과 같음) |
| 404 | POST_404 | 글 없음 |
| 404 | POST_003 | `parentId`가 없는 댓글·다른 글의 댓글·자리표시 댓글 |

### `GET /api/posts/{postId}/comments` (바뀜: 항목에 `parentId`·`replyToNickname`·`deleted`, 순서 AC11)

- 응답 `200` (`CommentListResponse`, 기존 감싸기 그대로)

```json
{
  "items": [
    { "id": 101, "content": "", "authorId": null, "authorNickname": null, "edited": false,
      "createdAt": "2026-12-07T13:00:00+09:00", "updatedAt": "2026-12-07T13:20:00+09:00",
      "parentId": null, "replyToNickname": null, "deleted": true },
    { "id": 140, "content": "저도 같은 데서 막혔어요.", "authorId": 9, "authorNickname": "스프링러버", "edited": false,
      "createdAt": "2026-12-07T14:10:05+09:00", "updatedAt": "2026-12-07T14:10:05+09:00",
      "parentId": 101, "replyToNickname": null, "deleted": false }
  ]
}
```

`authorNickname`은 이제 `nullable`이다 (자리표시). 탈퇴한 작성자는 지금처럼 `authorId: null`·`"탈퇴한 사용자"`.

### `DELETE /api/posts/{postId}` · `DELETE /api/posts/{postId}/comments/{commentId}` (바뀜: `ADMIN` 허용, 댓글은 AC10 자리표시)

- 권한: 작성자 또는 `ADMIN`. 응답 `204`. 에러는 지금과 같음 (`POST_403`·`POST_004`는 작성자도 관리자도 아닐 때)

### `GET /api/notifications` (바뀜: `unread` 쿼리)

- 쿼리: `page`(1부터)·`size`(20, 최대 100, 기존 `PageQuery`)·`unread`(boolean, 기본 false). 응답 `PageResponse<NotificationResponse>` 그대로

### `GET /api/users/search`

- 권한: 로그인 필요. 쿼리 `q`(1~30자), `page`(1부터)·`size`(20, 최대 100, `PageQuery`)
- 응답 `200`

```json
{
  "items": [
    { "id": 12, "nickname": "스프링러버", "level": "JUNIOR", "bio": "백엔드 공부 중", "followerCount": 4, "following": false }
  ],
  "page": 1, "size": 20, "total": 1
}
```

- 에러: 400 `COMMON_400`(`details.q`), 401 `AUTH_401`

### `GET /api/users/recommendations`

- 권한: 로그인 필요
- 응답 `200`

```json
{
  "items": [
    { "id": 31, "nickname": "자바고수", "level": "SENIOR", "bio": null, "followerCount": 7, "following": false,
      "reason": "FOLLOWED_BY_FOLLOWING", "mutualCount": 2, "via": { "id": 12, "nickname": "스프링러버" } },
    { "id": 5, "nickname": "운영자", "level": "SENIOR", "bio": "왜이코드 운영", "followerCount": 20, "following": false,
      "reason": "POPULAR", "mutualCount": 0, "via": null }
  ]
}
```

### `POST /api/posts/{postId}/reports` · `POST /api/posts/{postId}/comments/{commentId}/reports` (A2)

- 권한: 로그인 필요. 요청 `{ "reason": "SPAM" }` (`SPAM`·`ABUSE`·`PRIVACY`·`OTHER`). 응답 `204`
- 에러

| 상태 | 코드 | 언제 |
|---|---|---|
| 400 | COMMON_400 | 사유 허용값 밖 (`details.reason`) |
| 400 | POST_005 (새) | 내 글·댓글 신고 ("본인 글·댓글은 신고할 수 없습니다.") |
| 404 | POST_404 / POST_003 | 글 없음 / 댓글 없음·자리표시 |

### `GET /api/admin/community-reports` · `DELETE /api/admin/community-reports?targetType=&targetId=` (A2)

- 권한: `ADMIN`. 목록 쿼리 `page`·`size`. 무시 응답 `204`
- 목록 응답 `200`

```json
{
  "items": [
    { "targetType": "COMMENT", "targetId": 140, "postId": 12, "excerpt": "광고 링크 ...",
      "authorId": 44, "authorNickname": "홍보봇", "reportCount": 3,
      "reasons": { "SPAM": 2, "ABUSE": 1 }, "lastReportedAt": "2026-12-08T10:00:00+09:00" }
  ],
  "page": 1, "size": 20, "total": 1
}
```

- 에러: 400 `COMMON_400`(`targetType`), 401, 403 `AUTH_403`

## 4. DB 변경

- **V42 `V42__comment_replies.sql`** (J7, 번호는 구현 때 `node scripts/next-migration.mjs`로 다시 확인. WP-4가 V41을 쓴다)
  - `comments`에 `parent_id BIGINT NULL`(FK → `comments(id)` `ON DELETE CASCADE`), `reply_to_user_id BIGINT NULL`(FK → `users(id)` `ON DELETE SET NULL`), `deleted_at DATETIME NULL`, `KEY idx_comments_parent (parent_id)`
  - `posts` 목록·상세 `comment_count` 조각은 `deleted_at IS NULL`만 센다
- **V43 `V43__community_reports.sql`** (A2, A2를 구현할 때만)
  - `community_reports(id, user_id FK users ON DELETE CASCADE, target_type ENUM('POST','COMMENT'), target_id BIGINT, post_id BIGINT FK posts ON DELETE CASCADE, reason VARCHAR(20), created_at, updated_at, UNIQUE(user_id, target_type, target_id), KEY(target_type, target_id), KEY(created_at))`. 댓글 신고는 `post_id` CASCADE로 글과 함께 지워지고, 댓글만 지워질 때는 서비스가 지운다
- 알림 종류 `REPLY`는 `NotificationType` SOCIAL 블록에 더한다 (VARCHAR라 마이그레이션 없음)
- 탈퇴(`UserWithdrawalService`): 댓글은 지금처럼 남고(작성자 표시만 바뀜), 탈퇴 회원이 쓴 댓글이 자리표시가 되지는 않는다. 회원은 soft delete라 `community_reports.user_id` CASCADE는 일어나지 않고 탈퇴 회원이 낸 신고는 남는다 (12-06 구현 때 확인, 대기열 처리에 영향 없음)
- 산출물 03 ERD에 두 변경을 반영한다

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/signup` `SignupView.vue`(AC1) · `/me/settings` `MySettingsView.vue`(AC2~AC6, 절별 컴포넌트 `components/settings/PasswordChangeSection.vue`·`SessionSection.vue`·`NotificationSettingsSection.vue`) · `/community/:id` `PostDetailView.vue`(AC12·AC13) · `/community/write`·`/:id/edit` `PostWriteView.vue`(AC14) · 새 `/notifications` `views/NotificationsView.vue`(AC16, `requiresAuth`, 메뉴 없음) · 새 `/people` `views/community/PeopleView.vue`(AC19, `nav: { label: '함께하는 사람', show: 'user', group: 'together', icon: 'UserSearch' }`) · 새 `/admin/community-reports` `views/admin/AdminCommunityReportsView.vue`(AC26, `adminNav`) |
| 컴포넌트 | 새 `components/community/PostBody.vue`(본문을 평문·코드 조각으로 나눠 그림, AC13) + `components/community/postBlocks.js`(울타리 나누기, 순수 함수) · `components/common/CodeBlock.vue`(Shiki 토큰 → span, 복사 버튼. 흐름 재생과 별개) · `components/common/PasswordInput.vue`(보기 버튼, AC1·AC2) · `CommentItem.vue`·`PostComments.vue`·`CommentForm.vue` 답글(AC12) · `components/community/ReportDialog.vue`(AC23) · `components/people/PersonRow.vue`(AC19) · `NotificationBell.vue` 아래 링크 2개(AC16) · `LandingFooter.vue` 링크(AC6) · `ConceptNoteSection.vue`(AC20) · `ShowcaseView.vue`(AC21) |
| store | `useNotificationsStore` (모두 읽음 뒤 배지 0, 기존), `useAuthStore().setSession`·`clear` (기존) |
| API 함수 | `api/auth.js` `changePassword`·`logoutAll`(기존) · `api/users.js` `fetchNotificationSettings`·`updateNotificationSetting`(기존), 새 `searchUsers(q, page)`·`fetchRecommendations()` · `api/notifications.js` `fetchNotifications({ page, unread })` · `api/posts.js` `createComment(postId, { content, parentId })`·새 `reportPost`·`reportComment` · 새 `api/admin.js`(또는 기존 관리자 API 파일) `fetchCommunityReports`·`dismissCommunityReport` |
| 상태별 UI | 각 AC의 로딩 / 빈 목록 / 에러(절 안에 오류 + 다시 시도) 문구. 모든 새 화면 375·1440·라이트·다크 |

새 FE 파일은 `.github/CODEOWNERS`에 B로 더한다 (CI 하네스 테스트, WP-13a 교훈). 공통 파일(`NotificationBell`·`App`/메뉴 테스트·`SecurityConfig`·`PostMapper.xml` 등)을 바꾸면 PR에 @whans1996 멘션.

## 6. LLM (AI 기능만)

해당 없음. 이 spec은 LLM을 부르지 않는다.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `views/__tests__/SignupView.spec.js`(U17 + 기존 WP-3 AC8), `components/common/__tests__/PasswordInput.spec.js` | Vitest |
| AC2·AC3 | `components/settings/__tests__/PasswordChangeSection.spec.js` | Vitest |
| AC4 | `components/settings/__tests__/SessionSection.spec.js` | Vitest |
| AC5 | `components/settings/__tests__/NotificationSettingsSection.spec.js` | Vitest |
| AC6 | `views/__tests__/MySettingsView.spec.js`, `views/landing/__tests__/LandingFooter.spec.js` | Vitest |
| AC7·AC8·AC10·AC11 | `post/CommentReplyApiTest#AC7_…`~`#AC11_…` (기존 댓글 테스트처럼 주제별 파일) | MockMvc 통합 (Testcontainers) |
| AC9 | `post/CommentReplyApiTest#AC9_…` (notifications 행 확인) | MockMvc 통합 |
| AC10 | `CommentReplyApiTest#AC10_답글이_있는_댓글을_지우면_…`가 글 상세·목록 `commentCount`도 확인 | MockMvc 통합 |
| AC12 | `components/community/__tests__/PostComments.spec.js`, `CommentItem.spec.js` | Vitest |
| AC13 | `components/community/__tests__/postBlocks.spec.js`(나누기·닫히지 않은 울타리), `PostBody.spec.js`(script 글자 그대로, Shiki 실패 시 평문) | Vitest |
| AC14 | `views/__tests__/PostWriteView.spec.js` | Vitest |
| AC15 | `notification/NotificationControllerTest#AC15_…` | MockMvc 통합 |
| AC16 | `views/__tests__/NotificationsView.spec.js`, `components/notification/__tests__/NotificationBell.spec.js` | Vitest |
| AC17·AC18 | `follow/PeopleApiTest#AC17_…`·`#AC18_…` (B follow 패키지 `PeopleController`) | MockMvc 통합 |
| AC19 | `views/community/__tests__/PeopleView.spec.js` | Vitest |
| AC20 | `components/concept/__tests__/ConceptNoteSection.spec.js` | Vitest |
| AC21 | `views/showcase/__tests__/ShowcaseView.spec.js` | Vitest |
| AC22 | `post/CommunityModerationApiTest#AC22_…`, `PostDetailView.spec.js` | MockMvc 통합 + Vitest |
| AC23·AC25 | `post/CommunityModerationApiTest#AC23_…`·`#AC25_…` | MockMvc 통합 |
| AC24 | `post/CommunityModerationApiTest#AC24_…` | MockMvc 통합 |
| AC26 | `views/admin/__tests__/AdminCommunityReportsView.spec.js` | Vitest |
| 전체 | `FlywayMigrationTest`(V42·V43), ui-verifier (`/signup`·`/me/settings`·`/community/:id`·`/community/write`·`/notifications`·`/people`·`/admin/community-reports`, 375·1440·라이트·다크) | 통합·화면 |

## 8. 범위 밖

- A2 회원 정지, J5 관리자 지표·행위 기록, J2 도배 방지 (기획서 7.8절 35·38)
- 댓글 Markdown·코드 블록, 글의 Markdown(제목·목록·굵게 등), 인라인 코드 (J1은 울타리 블록만)
- 2단계 이상 대댓글, 댓글 좋아요, 멘션 자동완성·멘션 알림
- 실시간 알림(웹소켓·SSE), 알림 삭제, A 영역 알림 종류(NT-2)의 라벨 (A가 종류를 더하면 그 PR에서 AC5 라벨 표에 한 줄 더한다. 그전에는 "기타 알림")
- 검색에서 이메일·소개글 검색, 비회원 검색, 추천의 학습 기록 기반 유사도
- 신고 사유 직접 입력, 신고자에게 처리 결과 알림, 작성자에게 관리자 삭제 알림
- 팀 상세의 `window.confirm` → `ConfirmDialog` (A #395)

## 9. 결정 필요

- 없음 (12-06 사용자 선택 4개 반영)
- 구현 메모 (12-06): AC23 "더 보기" 메뉴는 글·댓글에 아직 메뉴가 없어 새로 만들지 않고, 머리 줄의 "신고" 글자 버튼(댓글)·"신고" 버튼(글)으로 같은 대화창을 연다. 메뉴가 생기면 그 안으로 옮긴다

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/WP-13b-social-settings`
- [x] 필수 AC1~AC6 (FE만)
- [x] Flyway V42 (J7), V43 (A2)
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] BE 구현 (green)
- [x] FE 구현 (green)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] CODEOWNERS 새 FE 파일
- [x] contract-checker 통과
- [x] ui-verifier 통과 (FE 변경 시, 데스크톱·모바일)
- [x] reviewer 지적 사항 반영
- [x] 산출물 반영 (06 화면 설계서 SC-03·SC-19 고침 + 새 SC-37 `/notifications`·SC-38 `/people`·SC-39 `/admin/community-reports`, 03 ERD, 01 요구사항 정의서, `docs/conventions.md` 3절 `POST_005`)
- [x] PR CI 초록 (`Closes #394` `#369` `#401` `#402`)
- [x] 상태 DONE (PR 머지 후)

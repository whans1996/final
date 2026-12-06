# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 20:50 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-13b-social-settings

## 현재 기능

**WP-13b 소셜·설정** · spec `docs/specs/WP-13b-social-settings.md` **APPROVED** (김준섭 12-06) · 브랜치 `feature/WP-13b-social-settings` · AC1~AC26
(WP-13a는 PR #400 12/06 머지·DONE. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ **필수 AC1~AC6 끝** (FE만, `verify fe` 통과): `common/PasswordInput.vue`(U17) · `settings/PasswordChangeSection`·`SessionSection`·`NotificationSettingsSection`(id=notifications) · `MySettingsView` 절 순서·탈퇴 ConfirmDialog(팀장 위임 한 줄, #205 안내 문구도 WP-3 AC14대로 고침) · `LandingFooter` /terms
- ✅ **J1 끝** (AC13·AC14) `community/postBlocks.js`(나누기·fenceLang·insertCodeFence) · `common/CodeBlock.vue`(Shiki 토큰 span, 실패 시 평문) · `community/PostBody.vue` → `PostDetailView` 본문 · `PostWriteView` "코드 블록 넣기"·쓰기/미리보기 탭
- ✅ **J7 끝** (AC7~AC12): V42 `comment_replies`, `CommentReplyApiTest` 11개, openapi.json · FE `CommentItem`·`PostComments`(묶음 끝 답글 입력창, #comment-N 강조)·`CommentForm`. total·commentCount는 자리표시 제외

- ✅ **J3 끝** AC15 BE `?unread=true` · AC16 `views/NotificationsView.vue`(/notifications, 탭 filter 쿼리, 더 보기, 모두 읽음) + 종 아래 링크 2개, REPLY 아이콘

## 바로 다음 할 일
1. J4 AC17·AC18 BE: `user/UserSearchControllerTest#AC17_…`·`#AC18_…` red → `GET /api/users/search?q=&page=&size=`(활동 회원, 같음→앞 일치→포함→id, 나·탈퇴 제외, LikeEscape, q 1~30자 COMMON_400 details.q) · `GET /api/users/recommendations`(팔로잉의 팔로잉 mutualCount순 → 팔로워 많은 순, 최대 10, via 닉네임 순 첫 사람) → openapi.json → AC19 FE `/people` `views/community/PeopleView.vue`·`components/people/PersonRow.vue`
2. 그 뒤 AC20·AC21 → A2(V다음) 맨 뒤
3. 산출물 03 ERD(comments 3컬럼)·06 SC-03·SC-19 절(가입 보기 버튼, 설정 절 5개)은 /pr-review 전에 고친다

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 공통 파일 변경(PasswordInput·CodeBlock·SignupView·MySettingsView·authValidation·NotificationType·V42·FlywayMigrationTest·tailwindMigration.spec·CODEOWNERS) → PR에 @whans1996 멘션
- BE 테스트가 이 PC에서 느리다 (18분). 페이지는 1부터, 관리자 403은 `AUTH_403`
- 레인 `final-v1` 작업 트리가 detached·포트 미등록으로 남아 동시 세션 2/2를 차지함 (사람 확인 대기)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다

# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 21:41 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-13b-social-settings

## 현재 기능

**WP-13b 소셜·설정** · spec `docs/specs/WP-13b-social-settings.md` **APPROVED** · 브랜치 `feature/WP-13b-social-settings` · AC1~AC26

## 진행
- ✅ **AC1~AC21 끝** (A2만 남음): 필수 AC1~AC6 가입·설정 화면(#394) · J7 대댓글 AC7~AC12 (V42) · J1 코드 블록 AC13·AC14 · J3 알림 목록 AC15·AC16 · J4 회원 검색·추천 AC17~AC19 (`/people`, 메뉴 order 8.5) · AC20 #401 · AC21 #402
- ✅ **A2 BE AC22~AC25** V43 `community_reports` · ADMIN 삭제(수정은 403) · `POST/…/reports` 신고(upsert, POST_005) · `/api/admin/community-reports` 목록·무시 · 댓글 삭제 때 신고 정리 (`CommunityModerationApiTest` 11개)
- 12-06 결정: 가입 화면 비밀번호 확인 칸 없음 (보기 버튼이 대신, spec AC1 고침)
- spec 테스트 위치 고침: J7 `post/CommentReplyApiTest`, J4 `follow/PeopleApiTest`(B follow 패키지 `PeopleController`)

## 바로 다음 할 일
1. A2 FE: AC22 `PostDetailView`·`CommentItem` 관리자 "삭제"(ConfirmDialog danger) · AC23 글·댓글 "신고" + `components/community/ReportDialog.vue`(사유 4개 라디오) · `api/posts.js` `reportPost`·`reportComment` · AC26 `views/admin/AdminCommunityReportsView.vue`(adminNav "글 신고") + 새 `api/adminCommunityReports.js`
2. 기능 마무리: contract-checker · ui-verifier(`/signup`·`/me/settings`·`/community/:id`·`/community/write`·`/notifications`·`/people`) · 산출물 03 ERD(comments 3컬럼)·06 SC-03·SC-15·SC-19 + 새 SC-37 `/notifications`·SC-38 `/people`·01 요구사항 → `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 공통 파일 변경(PasswordInput·CodeBlock·SignupView·MySettingsView·authValidation·api/users.js·routes/user.js·NotificationType·V42·FlywayMigrationTest·navItems/App spec·tailwindMigration.spec·CODEOWNERS) → PR에 @whans1996 멘션
- BE 18분. 페이지는 1부터, 관리자 403은 `AUTH_403`
- 레인 `final-v1` 작업 트리가 detached·포트 미등록으로 남아 동시 세션 2/2를 차지함 (사람 확인 대기)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다

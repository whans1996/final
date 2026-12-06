# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 20:01 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-13b-social-settings

## 현재 기능

**WP-13b 소셜·설정** · spec `docs/specs/WP-13b-social-settings.md` **APPROVED** (김준섭 12-06) · 브랜치 `feature/WP-13b-social-settings` · AC1~AC26
(WP-13a는 PR #400 12/06 머지·DONE. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ 12-06 구현 때 사용자 결정: 가입 화면에 비밀번호 확인 칸은 두지 않는다 (보기 버튼이 대신, spec AC1 문구 고침)
- ✅ **필수 AC1~AC6 끝** (FE만, `verify fe` 통과): `common/PasswordInput.vue`(U17) · `settings/PasswordChangeSection`·`SessionSection`·`NotificationSettingsSection`(id=notifications) · `MySettingsView` 절 순서·탈퇴 ConfirmDialog(팀장 위임 한 줄, #205 안내 문구도 WP-3 AC14대로 고침) · `LandingFooter` /terms
- ✅ **J7 BE AC7~AC11** (V42 `comment_replies`, `CommentReplyApiTest` 11개 + post·notification 패키지 통과, openapi.json 갱신). 목록 total·commentCount는 자리표시 제외
- 기존 F-03 탈퇴 테스트는 확인창을 거치도록 고침 (`withdrawWith` 도우미), `tailwindMigration.spec.js` 대상 149개

## 바로 다음 할 일
1. J7 AC12 FE: `api/posts.js` `createComment(postId, { content, parentId })` → `PostComments.vue`(묶음·답글 입력창, hiddenCount는 자리표시 뺀 items 수로) · `CommentItem.vue`(답글 버튼·@닉네임·들여쓰기·자리표시 "삭제된 댓글입니다"·`#comment-{id}` 스크롤 강조) · `CommentForm.vue`("@닉네임에게 답글") + `PostComments.spec.js`·`CommentItem.spec.js` AC12
2. 그 뒤 J1(AC13·AC14) → J3(AC15·AC16) → J4(AC17~AC19) → AC20·AC21 → A2(V다음) 맨 뒤
3. 산출물 03 ERD(comments 3컬럼)·06 SC-03·SC-19 절(가입 보기 버튼, 설정 절 5개)은 /pr-review 전에 고친다

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 공통 파일 변경(PasswordInput·SignupView·MySettingsView·authValidation·tailwindMigration.spec·CODEOWNERS) → PR에 @whans1996 멘션
- BE 테스트가 이 PC에서 느리다 (18분). 페이지는 1부터, 관리자 403은 `AUTH_403`
- 레인 `final-v1` 작업 트리가 detached·포트 미등록으로 남아 동시 세션 2/2를 차지함 (사람 확인 대기)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다

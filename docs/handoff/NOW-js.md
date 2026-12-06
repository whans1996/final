# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 21:18 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-13b-social-settings

## 현재 기능

**WP-13b 소셜·설정** · spec `docs/specs/WP-13b-social-settings.md` **APPROVED** (김준섭 12-06) · 브랜치 `feature/WP-13b-social-settings` · AC1~AC26

## 진행
- ✅ **필수 AC1~AC6 끝** (FE만, `verify fe` 통과): `common/PasswordInput.vue`(U17) · `settings/PasswordChangeSection`·`SessionSection`·`NotificationSettingsSection`(id=notifications) · `MySettingsView` 절 순서·탈퇴 ConfirmDialog(팀장 위임 한 줄, #205 안내 문구도 WP-3 AC14대로 고침) · `LandingFooter` /terms
- ✅ **J1 끝** (AC13·AC14) `community/postBlocks.js`(나누기·fenceLang·insertCodeFence) · `common/CodeBlock.vue`(Shiki 토큰 span, 실패 시 평문) · `community/PostBody.vue` → `PostDetailView` 본문 · `PostWriteView` "코드 블록 넣기"·쓰기/미리보기 탭
- ✅ **J7 끝** (AC7~AC12): V42 `comment_replies`, `CommentReplyApiTest` 11개, openapi.json · FE `CommentItem`·`PostComments`(묶음 끝 답글 입력창, #comment-N 강조)·`CommentForm`. total·commentCount는 자리표시 제외

- ✅ **J3 끝** AC15 BE `?unread=true` · AC16 `views/NotificationsView.vue`(/notifications, 탭 filter 쿼리, 더 보기, 모두 읽음) + 종 아래 링크 2개, REPLY 아이콘

- ✅ **J4 끝** BE `follow/PeopleController` search·recommendations (`PeopleApiTest`, DTO는 A와 겹치지 않게 `PeopleRecommendationResponse`) · FE `/people` `PeopleView`·`people/PersonRow` (메뉴 order 8.5 = 팀 다음, A 팀 테스트가 "팀은 피드 바로 다음")

## 바로 다음 할 일
1. AC20 #401: `components/concept/ConceptNoteSection.vue` 저장 중 textarea `readonly`·버튼 "저장 중" + `ConceptNoteSection.spec.js` AC20 (요청 중 setValue 반영 안 됨). AC21 #402: `views/showcase/ShowcaseView.vue` items 비고 total>0이면 마지막 쪽으로 query replace 후 다시 부름 + `ShowcaseView.spec.js` AC21
2. 그 뒤 A2(V다음) 맨 뒤
3. 산출물 03 ERD(comments 3컬럼)·06 SC-03·SC-19 절(가입 보기 버튼, 설정 절 5개)은 /pr-review 전에 고친다

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 공통 파일 변경(PasswordInput·CodeBlock·SignupView·MySettingsView·authValidation·NotificationType·V42·FlywayMigrationTest·tailwindMigration.spec·CODEOWNERS) → PR에 @whans1996 멘션
- BE 테스트가 이 PC에서 느리다 (18분). 페이지는 1부터, 관리자 403은 `AUTH_403`
- 레인 `final-v1` 작업 트리가 detached·포트 미등록으로 남아 동시 세션 2/2를 차지함 (사람 확인 대기)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다

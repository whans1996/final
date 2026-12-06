# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 21:47 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-13b-social-settings

## 현재 기능

**WP-13b 소셜·설정** · spec `docs/specs/WP-13b-social-settings.md` **APPROVED** · 브랜치 `feature/WP-13b-social-settings` · AC1~AC26

## 진행
- ✅ **AC1~AC26 모두 green** (BE·FE 구현 끝): 가입·설정(#394) · J7 대댓글(V42) · J1 코드 블록 · J3 알림 목록 · J4 검색·추천(`/people`) · #401·#402 · A2 관리자 삭제·신고·대기열(V43, `POST_005`, `/admin/community-reports`)
- 12-06 결정·메모: 가입 화면 비밀번호 확인 칸 없음 · AC23 "더 보기" 메뉴 대신 "신고" 버튼 (spec 9절) · 회원 soft delete라 신고 user_id CASCADE 안 일어남 (spec 4절)
- spec 테스트 위치: J7 `post/CommentReplyApiTest`, J4 `follow/PeopleApiTest`, A2 `post/CommunityModerationApiTest`

## 바로 다음 할 일
1. 기능 마무리: contract-checker(새·바뀐 API 9개) → dev 서버·BE(local) 띄워 ui-verifier(`/signup`·`/me/settings`·`/community/:id`·`/community/write`·`/notifications`·`/people`·`/admin/community-reports`, 375·1440·라이트·다크)
2. 산출물: 03 ERD(comments 3컬럼·community_reports) · 06 SC-03·SC-15·SC-19 고침 + 새 SC-37 `/notifications`·SC-38 `/people`·SC-39 `/admin/community-reports` · 01 요구사항 정의서
3. `/pr-review` (Closes #394 #369 #401 #402, 공통 파일 @whans1996 멘션)

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 공통 파일 변경(PasswordInput·CodeBlock·SignupView·MySettingsView·authValidation·api/users.js·routes/user.js·routes/admin.js·NotificationType·ErrorCode·V42·V43·FlywayMigrationTest·navItems/App spec·tailwindMigration.spec·CODEOWNERS) → PR에 @whans1996 멘션
- BE 18분. 레인 `final-v1` 작업 트리 detached로 남음 (사람 확인 대기)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다

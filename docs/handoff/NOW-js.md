# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 17:21 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-13b-social-settings

## 현재 기능

**WP-13b 소셜·설정** · spec `docs/specs/WP-13b-social-settings.md` **APPROVED** (김준섭 12-06) · 브랜치 `feature/WP-13b-social-settings` · AC1~AC26
(WP-13a는 PR #400 12/06 머지·DONE. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ spec 승인 (12-06), 사용자 결정 4개 + 12-06 구현 때 1개: 가입 화면에 비밀번호 확인 칸은 두지 않는다 (보기 버튼이 대신, spec AC1 문구 고침)
- ✅ AC1 `components/common/PasswordInput.vue`(보기 버튼 aria-pressed·aria-label) + `SignupView.vue` 적용, `PasswordInput.spec.js`·`SignupView.spec.js` WP-13b AC1 통과 (WP-3 AC8 묶음 그대로 통과)

## 바로 다음 할 일
1. AC2·AC3 `components/settings/PasswordChangeSection.vue` + `__tests__/PasswordChangeSection.spec.js` (`changePassword` → `auth.setSession`, USER_001→currentPassword·COMMON_400→newPassword·USER_005·COMMON_429)
2. AC4 `SessionSection.vue`(ConfirmDialog danger → `logoutAll` → `auth.clear` → /login), AC5 `NotificationSettingsSection.vue`(role=switch, 라벨 COMMENT·REPLY·FOLLOW·CHALLENGE_COMPLETE·기타)
3. AC6 `MySettingsView.vue` 절 순서(프로필→비밀번호→로그인 기기→알림→탈퇴, h2) + 탈퇴 ConfirmDialog(팀장 위임 한 줄, 기존 #205 안내 문구는 WP-3 AC14로 틀려짐 → 고침) + `LandingFooter.vue` /terms 링크
4. 그 뒤 J7 V42(`next-migration.mjs`) → J1 → J3 → J4 → AC20·AC21 → A2(V43) 맨 뒤

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 공통 파일 변경(PasswordInput·SignupView·MySettingsView·CODEOWNERS) → PR에 @whans1996 멘션
- 새 FE 파일은 CODEOWNERS에 B로 (components/settings/ 추가함)
- BE 테스트가 이 PC에서 느리다 (18분). 페이지는 1부터, 관리자 403은 `AUTH_403`
- 레인 `final-v1` 작업 트리가 detached·포트 미등록으로 남아 동시 세션 2/2를 차지함 (사람 확인 대기)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다

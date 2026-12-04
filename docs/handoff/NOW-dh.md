# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 21:43 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-1-visibility-security

## 현재 기능

**WP-1 공개 범위·보안 PR②** (AC15~AC23) · 브랜치 `feature/WP-1-visibility-security`(PR① #374 머지 12/04, 같은 브랜치 재사용) · spec `docs/specs/WP-1-visibility-security.md` APPROVED · 이슈 #356

## 진행
- ✅ AC15~AC23 구현 커밋 `a617fae`·산출물 `469c154`, contract-checker 0건, ui-verifier 통과, develop 병합 `d92a135`
- ✅ `/pr-review`: verifier all ✅, reviewer 반드시 1(로그인 회원 링크 열람 404)·권장 5 모두 반영 `3a859eb` (안내 띠 문구, SharedLinkView router.replace·형식 검사, stats 401(#376 댓글), 링크 목록 만료·취소 50개 상한, conventions ANALYSIS_012·013)
- 🔨 ui-verifier 재촬영 중 (wp1_active·wp1_member·wp1_malformed·analyses_45). PR 설명 `.harness/pr-WP-1-2.md` 작성됨(스크린샷 자리 `SCREENSHOTS`), roadmap check ✅

## 바로 다음 할 일
1. ui-verifier 결과 확인
2. 스크린샷 복사: `.harness/screens/desktop_analyses_45.png`→`docs/산출물/screens/SC-07-share-links-desktop.png`(mobile 동일), `wp1_active_*`→`SC-32-shared-view-*`, `wp1_revoked_*`→`SC-32-revoked-*`, `wp1_member_desktop`→`SC-07-shared-member-desktop`, 06 화면설계서 SC-07 관리 영역 표(350행 뒤)에 행 추가
3. 커밋·push → `node scripts/pr-screens.mjs SC-07 SC-32` 출력으로 `SCREENSHOTS` 교체 → 사용자 확인 후 `gh pr create --base develop --title "feat(WP-1): 공개 범위·보안 PR② — 비밀 링크, 비공개 확인, 프로필·첨부 공개 범위" --body-file .harness/pr-WP-1-2.md` → Codex 루프

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일: `SecurityConfig`(PUBLIC_GET `/api/share-links/current`), `http.js`(X-Share-Token 인터셉터), `ErrorCode`, V32, `FlywayMigrationTest`, `tailwindMigration.spec.js`, `UserController`·`UserStatsMapper`, B 파일 `PostAnalysisAttachment`·`PostDetailApiTest`·`PostAttachment.vue`·`posts.js` → PR 본문 @JoonseobKim 멘션
- `.harness/pr-WP-1.md`는 PR① 것. PR②는 `pr-WP-1-2.md`
- WP-4는 `.claude/worktrees/wp4`. V32는 이 브랜치 → WP-4는 V33 이후

# NOW — 김동환 동시 세션 레인 `fr-1g`

> 레인 `fr-1g`(worktree `.claude/worktrees/fr-1g`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-22 06:53 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/FR-1b-onboarding

## 현재 기능

**FR-1b** 체험 뒤 가입·3질문·말풍선 도움말 · 브랜치 `feature/FR-1b-onboarding`(FR-1g 위에 쌓임) · 레인 `fr-1g` · spec `docs/specs/FR-1-flow-redesign.md` 2.2절 AC15~AC26 · 12-22 dh-home → dh-ssafy 교대 (메인 지시). 같이 열린 **FR-1g PR #588** (`feature/FR-1g-dashboard`)

## 진행
- FR-1g: Codex ✅ 22fec17, CI 9개 초록(478828f6 기준). develop(FR-1d #592) 병합 8696de8f — spec 10절 충돌은 FR-1g·FR-1d 기록 둘 다 남김. 병합 push의 pre-push 전체 검증이 교대로 중단돼 wip 체크포인트로 올림 → 다음 정식 push에서 pre-push가 돈다
- FR-1b ✅ BE 92c33190: V84 `user_onboarding`, `user/onboarding/*`(OnboardingController·Service·Mapper, GET·PUT `/api/users/me/onboarding`), `UserWithdrawalService` 탈퇴 정리, `FlywayMigrationTest` 표, openapi.json. `OnboardingControllerTest` 5·`FlowUnitIntegrationTest#FR1b_AC15_…` 통과
- FR-1b ✅ FE 5afc3a58: `views/onboarding/{TrialView,WelcomeView,welcomeRoute}`, `components/onboarding/{CoachHost,CoachMark,coachMarks,useCoachMarks,useCoachRestart}`, `api/onboarding.js`, 라우트 `/welcome`·`/try`(routes/dashboard.js), SignupView 수준 제거·가입 뒤 /welcome, LoginView joined→/welcome, LandingSample 체험 링크, UserMenu·AppShell "도움말 다시 보기"·CoachHost, StartGuideCard는 3질문 마치면 숨김, 대시보드 data-coach. 관련 FE 테스트 통과(CoachMark 9·Welcome 6·Trial 5·Signup·UserMenu·StartGuideCard·Dashboard)

## 바로 다음 할 일
1. FR-1g: `git switch feature/FR-1g-dashboard` → (wip tip 그대로) 문서 한 줄이라도 정식 커밋 `docs(FR-1g): …` 후 `git push`(pre-push 검증) → 메인에 알림. PR #588 본문 "Squash and merge" 메모를 "머지 커밋으로 머지"로 고쳐 `gh pr edit 588 --body-file .harness/pr-FR-1g.md`(파일 없으면 `gh pr view 588 --json body`로 받아 고침)
2. FR-1b: `git switch feature/FR-1b-onboarding` → `git merge feature/FR-1g-dashboard`(develop #592 포함)
3. FR-1b 문서: spec 10절 해석(PUT 본문은 `welcomeDone`·`hasProject`·`coachSeen` 부분 갱신, "그만 보기"=`off` key, 체험은 `/try`, AC15는 컨트롤러 무변경(이미 비회원 GET 허용), AC24 [나중] 미구현), 3절 FR-1b 행, 06 화면설계서 `/welcome`·`/try`·말풍선, ERD(`docs/산출물/` ERD) `user_onboarding`
4. BE·FE 띄워 ui-verifier(`/try`·`/welcome`·대시보드 말풍선) → reviewer·contract-checker → PR (`Roadmap: FR-1b`, "FR-1g 머지 뒤 develop 병합 필요", @JoonseobKim B 파일: SignupView·LoginView·LandingSample·UserMenu·AppShell·UserWithdrawalService·FlywayMigrationTest) → Codex COMPLETE

## 막힌 점 / 결정 필요
- 없음

## 주의
- 마이그레이션 **V84** (메인 배정, FR-1d V78·V79·FR-1h V80·FR-1c V81·FR-1e V82·FR-1f V83). PR 직전 `node scripts/next-migration.mjs` 재확인
- 사용자는 이제 머지 커밋으로 머지한다 (wip 커밋이 develop에 남음)

# NOW — 김동환 동시 세션 레인 `fr-1b`

> 레인 `fr-1b`(worktree `.claude/worktrees/fr-1b`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-22 08:42 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/FR-1b-onboarding

## 현재 기능

**FR-1b** 체험 뒤 가입·3질문·말풍선 도움말 · 브랜치 `feature/FR-1b-onboarding` · 레인 `fr-1b` (BE :8084 · FE :5177) · spec `docs/specs/FR-1-flow-redesign.md` 2.2절 AC15~AC26, 모양 `docs/specs/FR-1-ui.md` · PR 아직 없음 (develop 기준으로 연다, FR-1g #588은 12-22 머지됨)

## 진행
- 12-22 dh-ssafy 이어받음 (dh-home에서는 레인 fr-1g에 얹혀 있었다). `origin/develop` 병합 aac96e87 (FR-1g #588·FR-1d #592 포함, 충돌은 `NOW-dh.fr-1g.md`만 → develop 쪽)
- ✅ BE 92c33190: V84 `user_onboarding`, `user/onboarding/*`(GET·PUT `/api/users/me/onboarding`), `UserWithdrawalService` 탈퇴 정리, `FlywayMigrationTest` 표, openapi.json. `OnboardingControllerTest`·`FlowUnitIntegrationTest#FR1b_AC15_…`
- ✅ FE 5afc3a58: `views/onboarding/{TrialView,WelcomeView,welcomeRoute}`, `components/onboarding/{CoachHost,CoachMark,coachMarks,useCoachMarks,useCoachRestart}`, `api/onboarding.js`, 라우트 `/welcome`·`/try`, SignupView 수준 제거·가입 뒤 /welcome, LoginView joined→/welcome, LandingSample 체험 링크, UserMenu·AppShell "도움말 다시 보기"·CoachHost, StartGuideCard는 3질문 마치면 숨김, 대시보드 `data-coach`

## 바로 다음 할 일
1. 병합 뒤 검증: `node scripts/verify.mjs be`·`fe` (openapi.json은 BE 테스트가 다시 만든다)
2. 구현을 AC15~AC26·`FR-1-ui.md`와 대조 (AC24 [나중]은 하지 않는다)
3. 문서: spec 10절 FR-1b 해석(PUT 본문 `welcomeDone`·`hasProject`·`coachSeen` 부분 갱신, "그만 보기"=`off` key, 체험 주소 `/try`, AC15는 컨트롤러 무변경, AC24 미구현), 06 화면설계서 `/welcome`·`/try`·말풍선, ERD `user_onboarding`, 01·03·07 자기 행
4. BE(:8084)·FE(:5177) 띄워 ui-verifier(`/try`·`/welcome`·대시보드 말풍선) → `/pr-review`(reviewer·contract-checker) → PR(`Roadmap: FR-1b`, @JoonseobKim) → CI 초록 → `node scripts/codex-review.mjs <PR> --request --wait --status` COMPLETE까지

## 막힌 점 / 결정 필요
- 없음

## 주의
- 마이그레이션 **V84 고정** (h V80·c V81·e V82·f V83). 공통 문서는 자기 행·절만 추가하고 줄 순서를 바꾸지 않는다. `ErrorCode`는 자기 도메인 블록 끝에만
- 사용자 지시(12-22): 리뷰·Codex 지적은 follow-up으로 넘기지 않고 전부 고친다(5회 상한 넘어도 COMPLETE까지). PR 생성 사전 승인, 머지는 사람이
- B 영역 파일(SignupView·LoginView·LandingSample·UserMenu·AppShell·OnboardingSteps)은 spec 범위만. 레인에서 `npm install` 금지, LLM은 mock만

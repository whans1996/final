# NOW — 김동환 동시 세션 레인 `ux-8c`

> 레인 `ux-8c`(worktree `.claude/worktrees/ux-8c`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-21 10:26 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/UX-8c-nav-copy

## 현재 기능

**UX-8c** 정리 FE 공통·문구 (AC41~AC50) · 브랜치 `feature/UX-8c-nav-copy` · 레인 `ux-8c` (dh-ssafy, BE :8081 · FE :5174) · spec `docs/specs/UX-8-interview-flow-units.md` APPROVED · 12-21 dh-home→dh-ssafy 교대 이어받음

## 진행
- ✅ dh-ssafy 셋업 · `lane.mjs new UX-8c` · `git merge origin/develop`(80fdd28, 충돌 없음)
- ✅ AC41~AC46·AC48·AC49 (dh-home wip 2개) · ✅ AC47 랜딩 다섯 칸 `feat(UX-8c)` 8f653da8
- ✅ 첫 push가 pre-push 전체 검증에서 3개 실패(AC41·AC44 메뉴 변경이 wip "관련 테스트" 범위 밖 테스트를 깸) → `AnalysisListView.spec.js`(분석 요청이 지금 위치)·`TeamListView.spec.js`(팀은 project 묶음 분석 요청 다음)·`SampleListView.spec.js`(guestGroup home) 갱신, 47개 통과, `test(UX-8c)` 커밋
- 🟡 재push(pre-push 전체 검증) 실행 중. 실패하면 `.harness/logs/verify-*.log` 최신 파일의 FAIL 줄부터

## 바로 다음 할 일
1. push 확인(`git status -sb`가 ahead 0)
2. AC45 화면 적용: `views/DashboardView.vue`·`AnalysisRequestView`·`interview/InterviewHomeView.vue`·`ReviewHubView` 안내 문단, `help/HelpStartView.vue` 처음 시작하기(start-what)를 `components/common/MoreText.vue` `<MoreText lead points>`로. HelpStartView lead는 `${TAGLINE}.`로 시작해야 `utils/__tests__/tagline.spec.js` 통과
3. AC50 ui-verifier(1440·375 × 라이트·다크, FE :5174) → `/pr-review` → PR(Roadmap: UX-8c, "공통·B 영역 변경" 절 + @JoonseobKim) → Codex COMPLETE까지

## 막힌 점 / 결정 필요
- 없음. 커밋·push 중에는 파일을 고치지 않는다(hook이 작업 트리로 테스트)

## 주의
- 파일 경계 spec 8.2: AnalysisDetailView(895줄 "AI가 쓴 코드" 문구)·components/analysis/**·quiz/**·ProjectInterviewView·src/api/**·backend 금지. BE OG 기본 문구도 A 레인
- B 영역 변경(PR 본문에 적기): navItems·shell/*·AppShell·GuestShell·routes meta.nav·commandItems·MoreText·`views/landing/__tests__/LandingView.spec.js`(AC47 단계 수) + @JoonseobKim
- 메뉴를 더 바꾸면 커밋 전 `npx vitest run src/views` 전체로 이전 메뉴 기대값이 남았는지 본다

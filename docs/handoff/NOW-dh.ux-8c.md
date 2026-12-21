# NOW — 김동환 동시 세션 레인 `ux-8c`

> 레인 `ux-8c`(worktree `.claude/worktrees/ux-8c`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-21 10:17 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UX-8c-nav-copy

## 현재 기능

**UX-8c** 정리 FE 공통·문구 (AC41~AC50) · 브랜치 `feature/UX-8c-nav-copy` · 레인 `ux-8c` · spec `docs/specs/UX-8-interview-flow-units.md` APPROVED · 12-21 dh-home→dh-ssafy 교대 (wip 2개 push)

## 진행
- ✅ AC45 `components/common/MoreText.vue`(컴포넌트만) · ✅ AC48 `journeyNext` FLOW_UNIT·`FLOW_STAGE_LABELS`(+ ContinueCard) · ✅ AC46 `utils/tagline.js`(랜딩·푸터·index.html·README·도움말·빈 제목)
- ✅ AC41~AC44 메뉴 네 묶음(`NAV_GROUPS` project·review·interview·explore), `meta.nav.extra` 쿼리 항목(오답 노트 `?tab=wrong`·포트폴리오·자소서 `?tab=cover-letter`), `activeNavPath(path, items, section, query)`, 하단 탭, InterviewHomeView `tab` 넘기기, 명령창 같은 경로·다른 탭 버그 수정 — 관련 테스트 616개 통과(커밋 전 직접 실행). 메모리 부족으로 정식 커밋 hook이 죽어 **wip 커밋**으로 올림
- ✅ AC49 `docs/산출물/06-화면설계서.md` 메뉴 절·SC-30/43/36·와이어프레임 (첫 wip에 포함)
- 🟡 AC47 `LandingSteps.vue` 다섯 칸 + `__tests__/LandingSteps.spec.js` 초안 커밋(둘째 wip) — **LandingView.spec.js 미갱신이라 깨짐**

## 바로 다음 할 일
1. `git switch feature/UX-8c-nav-copy && git pull` (SSAFY PC는 `node scripts/lane.mjs new UX-8c`로 레인) → `git merge origin/develop` + `git merge origin/feature/UX-8-interview-flow`(AC41 spec 수정 47d41437, 구현은 이미 반영됨)
2. AC47 마무리: `views/landing/__tests__/LandingView.spec.js`에서 단계 4→5칸, h3 이름(분석·흐름 따라 읽기·확인·내 말로 설명·면접), 제목 '한 줄의 길로, 읽고 → 정리하고 → 풀고 → 말해요'(~199줄) → '흐름 하나씩, 읽고 → 확인하고 → 내 말로 → 면접까지', AC22 개수 4→5 → `npx vitest run src/views/landing` 통과 → **정식 커밋** `feat(UX-8c): AC47 랜딩 다섯 칸` (hook이 앞 wip 영역까지 검사)
3. AC45 화면 적용: DashboardView·AnalysisRequestView·InterviewHomeView·ReviewHubView 안내 문단, HelpStartView 처음 시작하기(start-what)를 `<MoreText lead points>`로. HelpStartView lead는 `${TAGLINE}.`로 시작해야 `utils/__tests__/tagline.spec.js` 통과
4. AC50 ui-verifier(1440·375 × 라이트·다크) → `/pr-review` → PR(Roadmap: UX-8c, "공통·B 영역 변경" 절 + @JoonseobKim) → Codex COMPLETE까지

## 막힌 점 / 결정 필요
- 없음. dh-home은 레인 8개로 커밋 hook ~15분·메모리 부족으로 hook 강제 종료됨. 커밋·push 중에는 파일을 고치지 않는다(hook이 작업 트리로 테스트)

## 주의
- 파일 경계 spec 8.2: AnalysisDetailView(895줄 "AI가 쓴 코드" 문구)·components/analysis/**·quiz/**·ProjectInterviewView·src/api/**·backend 금지. BE OG 기본 문구도 A 레인
- 메뉴·셸·공통 컴포넌트는 B 영역 → PR 본문 "공통·B 영역 변경"(navItems·shell/*·AppShell·GuestShell·routes meta.nav·commandItems·MoreText) + @JoonseobKim (AC49)
- `FLOW_STAGE_LABELS`는 B 레인(UX-8b)이 쓸 수 있게 export함

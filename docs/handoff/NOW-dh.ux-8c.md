# NOW — 김동환 동시 세션 레인 `ux-8c`

> 레인 `ux-8c`(worktree `.claude/worktrees/ux-8c`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-20 21:16 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UX-8c-nav-copy

## 현재 기능

**UX-8c** 정리 FE 공통·문구 (AC41~AC50) · 브랜치 `feature/UX-8c-nav-copy` · 레인 `ux-8c` (BE :8085 · FE :5178) · spec `docs/specs/UX-8-interview-flow-units.md` APPROVED (spec PR #562 머지 대기, 이 브랜치에 합쳐 둠)

## 진행
- AC45 `components/common/MoreText.vue` + `MoreText.spec.js` 3개 green (첫 커밋, B가 쓸 수 있게 먼저 push)
- 다음 묶음: AC46 tagline · AC48 journeyNext · AC41~AC44 메뉴 네 묶음

## 바로 다음 할 일
1. AC46 `frontend/src/utils/tagline.js`(TAGLINE 상수) + `utils/__tests__/tagline.spec.js`: index.html title·meta description·og, README 첫 줄, LandingHero, HelpStartView 첫 문장이 같은지
2. AC48 `utils/journeyNext.js` `journeyAction`에 `FLOW_UNIT` → "{title} 흐름 · {stage 이름}", `{ name:'analysis-detail', params:{id}, query:{flow: unitId} }` (journeyNext.spec.js)
3. AC41~AC44 `utils/navItems.js` NAV_GROUPS 네 묶음(project·review·interview·explore) + 쿼리 항목(오답 노트 `/review?tab=wrong`, 포트폴리오·자소서 `/interview?tab=cover-letter`) 지원, `bottomTabs.js` 4개, 비회원 guestGroup 이동, 항목 보존 테스트

## 막힌 점 / 결정 필요
- `/interview?tab=cover-letter`: InterviewHomeView가 tab을 모른다 → 카드 링크에 `tab`을 넘겨 ProjectInterviewView 자소서 탭으로 가게 할 예정 (안내 문단 밖 최소 변경, PR에 적기)

## 주의
- 파일 경계 spec 8.2: AnalysisDetailView·components/analysis/**·quiz/**·ProjectInterviewView·src/api/**·backend 금지
- 메뉴·셸·공통 컴포넌트는 B 영역 → PR 본문 "공통·B 영역 변경" + @JoonseobKim 멘션 (AC49)

# NOW — 김동환 동시 세션 레인 `ux-8c`

> 레인 `ux-8c`(worktree `.claude/worktrees/ux-8c`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-21 10:32 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/UX-8c-nav-copy

## 현재 기능

**UX-8c** 정리 FE 공통·문구 (AC41~AC50) · 브랜치 `feature/UX-8c-nav-copy` · 레인 `ux-8c` (dh-ssafy, BE :8081 · FE :5174) · spec `docs/specs/UX-8-interview-flow-units.md` APPROVED · 12-21 dh-home→dh-ssafy 교대 이어받음

## 진행
- ✅ dh-ssafy 셋업 · 레인 · develop(80fdd28) merge
- ✅ AC41~AC44·AC46·AC48·AC49 (dh-home) · ✅ AC47 8f653da8 · ✅ 메뉴 이전 기대값 테스트 3개 갱신(pre-push에서 드러남) · push f6fe18cc
- ✅ AC45 7afe1f9a: 대시보드·분석 요청·면접 준비 홈·복습 허브·도움말 처음 시작하기 안내를 `MoreText`(한 줄 + 점 3 + 더 보기)로. 테스트 `views/__tests__/moreTextAdoption.spec.js`. views·utils·common 1795개 통과
- 🟡 AC50 화면 점검 전

## 바로 다음 할 일
1. AC50: FE `cd frontend && npm run dev`(레인 포트 5174) + BE local(:8081, DB `vibenote_ux_8c`. PC마다 한 번 MySQL root로 `GRANT ALL PRIVILEGES ON \`vibenote\_%\`.* TO 'vibenote'@'localhost';` — 사람) → ui-verifier 1440·375 × 라이트·다크로 랜딩·메뉴 펼침·드로어·하단 탭(비회원/회원), 대시보드·복습·면접 준비 홈의 MoreText 접힘/펼침, 콘솔 에러 0. 로그인 화면은 `.harness/dev-admin.local.json` 계정
2. `/pr-review` → PR(Roadmap: UX-8c). 본문 "공통·B 영역 변경": navItems·shell/*·AppShell·GuestShell·routes meta.nav·commandItems·MoreText·HelpStartView·`views/landing/__tests__/LandingView.spec.js` + @JoonseobKim → Codex COMPLETE까지

## 막힌 점 / 결정 필요
- 없음. 커밋·push 중에는 파일을 고치지 않는다(hook이 작업 트리로 테스트)

## 주의
- 파일 경계 spec 8.2: AnalysisDetailView·components/analysis/**·quiz/**·ProjectInterviewView·src/api/**·backend 금지
- 메뉴를 더 바꾸면 커밋 전 `npx vitest run src/views` 전체로 이전 메뉴 기대값이 남았는지 본다
- `FLOW_STAGE_LABELS`는 B 레인(UX-8b)이 쓸 수 있게 export함

# NOW — 김동환 동시 세션 레인 `ux-18`

> 레인 `ux-18`(worktree `.claude/worktrees/ux-18`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-23 20:55 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/UX-18-way-map-ui

## 현재 기능

**UX-18 왜?를 따라 걷는 길** · 브랜치 `feature/UX-18-way-map-ui` · 레인 `ux-18` (BE :8081 · FE :5174) · spec `docs/specs/UX-18-way-map-ui.md` (APPROVED)

## 진행
- 공통 부품(색·캐릭터·길·눌리는 버튼·밑줄 탭·로고 A·위쪽 메뉴 넷) 넣음. 로컬 시연 데이터 분석 #1 (`sprout` 계정)
- 화면은 영역별 에이전트가 동시에 옮긴다. 작업 지침 `.harness/brief.md`(커밋 안 됨)
- 시연 8장면(spec 7절)과 발표 자료(밤 → 낮, 19장)는 12-23 인터뷰로 정함

## 바로 다음 할 일
1. 영역별 화면 결과 모아 전체 테스트·화면 점검 (`node scripts/verify.mjs fe`, 다크·390px)
2. 시연 대본: `scripts/lib/demo/plan.mjs`에 8장면 추가(기존 6장면은 예비로 남김), 바뀐 메뉴 이름 맞추기, `node scripts/demo.mjs --ci`
3. 발표 자료 새 판(HTML·PPT·PDF)을 `docs/산출물/발표/`에
4. PR 열기 (`Roadmap: UX-18`, @JoonseobKim 멘션)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 새 화면으로 시연이 두 번 연속 통과하지 못하면 UX-17 화면과 원래 6장면으로 발표한다

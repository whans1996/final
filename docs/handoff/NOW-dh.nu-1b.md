# NOW — 김동환 동시 세션 레인 `nu-1b`

> 레인 `nu-1b`(worktree `.claude/worktrees/nu-1b`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-15 21:33 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-1b-motion-parts

## 현재 기능

**NU-1b** · 브랜치 `feature/NU-1b-motion-parts` · 레인 `nu-1b` (BE :8081 · FE :5174) · 새 UI ② 연출 부품 (spec `docs/specs/NU-1-new-ui-question-path.md` AC-B1~B9, APPROVED) · Opus/high

## 진행
- AC-B1~B9 모두 green, 커밋함. `composables/useInView.js`·`usePointerTilt.js`, `components/motion/` QLogo·QPath·QCodeMap3D·EvidenceLine·RedPen·TextHighlighter(+ `__tests__/`, `motionEnv.js` 모의), `main.css` keyframes `vn-draw`·`vn-glow-dot`·`vn-glow-once`, `/dev/components` 맨 아래 "물음길 연출 부품"(`views/dev/MotionPartsDemo.vue`, 지금 테마 + 다크 고정, `data-action=motion-replay`)
- `Highlighter` → `TextHighlighter` (eslint multi-word). spec·로드맵·WBS 이름도 고침
- 화면 확인(Playwright, 레인 FE :5174, BE 없음): 라이트·다크 1280·390 콘솔 에러 없음(BE 꺼짐 502 refresh만), 가로 스크롤 없음, 빛 점이 SVG offset-path로 길 위(거리 0px), 근거선 done → 형광펜 2줄
- 레인 Vite가 junction node_modules 글꼴을 403으로 막던 것 고침 (`fix(harness)`, vite.config.js)

## 바로 다음 할 일
1. push → `/pr-review` (reviewer·verifier, PR 본문 `Roadmap: NU-1b`, 공통 파일 main.css·composables·views/dev·vite.config.js라 @JoonseobKim 멘션, 스크린샷)
2. CI 초록 + Codex COMPLETE까지 루프. 머지는 사람이

## 막힌 점 / 결정 필요
- 없음

## 주의
- 메인 세션(NU-1c 앱 셸)도 `main.css`를 고칠 수 있다. 이 레인은 움직임 절 keyframes만 추가
- EvidenceLine은 좁은 화면 세로 배치에서 선이 코드를 가로지른다. NU-1e에서 640 미만은 숨기는 쪽 권장 (예시는 `max-sm:hidden`)
- 레인이라 `npm install` 금지

# NOW — 김동환 동시 세션 레인 `ux-18`

> 레인 `ux-18`(worktree `.claude/worktrees/ux-18`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-24 01:09 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/UX-18-present-fullscreen

## 현재 기능
UX-18 발표 실행기 안정화 (`docs/specs/UX-18-way-map-ui.md` 7절, 브랜치 `feature/UX-18-present-fullscreen`). 시연 시간 배분은 PR #636으로 머지됨

## 진행
- 12-24 교육장 PC(dh-ssafy)에서 `present.mjs`로 자료 → 시연 → 자료 복귀를 혼자 돌려 문제 둘을 찾아 고침
  - 🔨 발표 자료가 작은 창(1265x1372)으로 뜸: `--start-fullscreen`이 `newContext()` 창에 안 먹음 → 띄운 뒤 CDP로 전체 화면 (`fillScreen`)
  - 🔨 장면 5가 가끔 실패(Element is not attached to the DOM): 스크롤하는 순간 다시 그려지면 새 요소를 찾음 (`human.mjs` `reveal`, 장면 7·8의 스크롤도)
- ✅ 확인: 다음을 두 번 눌러도 시연 하나만, 끝나면 13장으로 자동 복귀, 장면 하나가 실패해도 이어 감, 마이크가 없으면 준비한 글로 답함, 배포 사이트 장면 1(로그인 전)

## 바로 다음 할 일
1. 이 브랜치 PR → CI·Codex → 사람이 머지 → 집·발표 PC에서 develop 다시 받기 (서버 재배포 없음)
2. 사람: 발표 PC에서 `scripts/demo-setup.cmd`(계정 입력) → "시연 녹화" → "발표" 통 리허설
3. 리허설에서 밀리는 장면이 있으면 `plan-loop.mjs`의 `LOOP_PLAN` 초와 `시연-대본.md`를 같이 고친다

## 막힌 점
- 배포 사이트에서 로그인 뒤 장면 2~8은 이 PC에서 못 돌림 (시연 계정 비밀번호는 사람이 넣는다)
- 교육장 자리 PC에 마이크가 없음: 헤드셋이나 USB 마이크 필요

## 주의
- 12-24 복습 카드 한 장(의존성 주입)은 장면 8에 쓰인다. "알았음"·평가로 넘기지 않는다
- 시연 계정은 팀원과 함께 쓴다. 같은 시간에 돌리지 않는다

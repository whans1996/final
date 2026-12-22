# NOW — 김동환 동시 세션 레인 `fu-fr1gd`

> 레인 `fu-fr1gd`(worktree `.claude/worktrees/fu-fr1gd`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-22 09:02 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/issue-581-fr1g-fr1d-followups

## 현재 기능

**fu-fr1gd** · 브랜치 `feature/issue-581-fr1g-fr1d-followups` · 레인 `fu-fr1gd` (BE :8087 · FE :5180) · follow-up 이슈 #581(먼저, 필수) → #591(시간 되면, 별도 브랜치·PR). 이슈 브랜치라 spec 없이 이슈 본문이 범위

## 진행
- #581 구현 끝(커밋 전): 흐름 단원을 다시 만들 때 같은 method·path의 새 단원에 흐름 설명을 다시 잇는다
  - `FlowUnitSaver.save`: `mapper.findRouteExplanationLinks` → `deleteUnits` → 단원 넣기 → `relinkExplanations`
  - `FlowUnitMapper.java`·`FlowUnitMapper.xml`에 두 쿼리와 `ExplanationLink` record
  - 테스트 `FlowUnitSaverRelinkTest`(AC78 네 개: 같은 경로·사라진 경로·지운 설명과 선택 단원·중복 경로) red 확인 뒤 구현
  - 문서: `docs/specs/UX-8-interview-flow-units.md` 328행, `docs/specs/FR-1-flow-redesign.md` 359행 한 구절씩
- reviewer: 반드시 수정 없음, 권장 2건(테스트 보강·FR-1 spec 구절) 반영함. 보강한 테스트는 아직 안 돌림
- 이슈 제안 (b)(집계를 method·path 기준)는 SET NULL 뒤 설명 행에 method·path가 없어 새 컬럼 없이는 불가 → (a)로 함
- PR 본문 초안 `.harness/pr-issue-581.md`

## 바로 다음 할 일
1. `cd backend && ./gradlew test --tests "*FlowUnitSaverRelinkTest"` 초록 확인 → `node scripts/verify.mjs be`
2. 커밋 `fix(FR-1g): 흐름 단원을 다시 만들어도 통과한 설명이 주 지표에 남게 (#581)` → push → `gh pr create --base develop --title "fix(FR-1g): …" --body-file .harness/pr-issue-581.md` (본문 `Closes #581`)
3. CI 초록 → `node scripts/codex-review.mjs <PR> --request --wait --status`, FINDINGS면 전부 고치고 반복(상한 넘어도 끝까지, follow-up으로 넘기지 않음)
4. COMPLETE 뒤 #591: `feature/issue-591-…` 새 브랜치(origin/develop). AC50 시드 카드 짧은 애니메이션(`DrawerConceptCard.vue`), AC52 작은 지도 겹치기(`FlowReadStep.vue`, 모양 `docs/specs/FR-1-ui.md` 4.8절). `useReducedMotion` 존중

## 막힌 점 / 결정 필요
- 없음

## 주의
- 다른 레인 PR과 충돌 금지: `FlowUnitIntegrationTest.java`(FR-1b), `MapRoom.vue`(FR-1h·#580), `docs/specs/FR-1-flow-redesign.md`·`docs/로드맵.md`·`openapi.json`(여러 레인)은 건드리지 않거나 자기 줄만
- 마이그레이션 V80~V84 예약, 필요하면 V85부터. 레인에서 `npm install` 금지, LLM은 mock만. 머지는 사람이 한다

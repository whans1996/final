# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-13 20:07 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UC-1-demo-stability

## 현재 기능
UC 묶음 PR 단계 (사용자 지시 "가능한 이슈 전부 머지 전까지"). UC-1 PR #495, UC-6 PR #496(Codex COMPLETE, CI 확인·완료 표시 커밋 남음). 다음 UC-4(spec 초안 scratchpad `UC-4-code-map.md`) → UC-7 → UC-5 → UC-9.

## 진행 상태
- [x] UC-1 Codex P2 4건 반영: Retry-After 존중, 늦은 복원 뒤 라우트 이동, guestOnly면 대시보드, 옛 개념·퀴즈 실행 attempt 가드(52f8dad, #494 흡수, StuckJobWatchdogTest UC1_AC6_감시로_실패한_옛_실행은…)
- [ ] UC-1 push 중(pre-push 전체) → `node scripts/codex-review.mjs 495 --request --wait --status` (재리뷰 5/5회째, 또 지적되면 P2는 follow-up 이슈 + `--resolve`)
- [ ] UC-6: `git switch feature/UC-6-card-data` → 완료 표시 커밋(spec DONE·로드맵 UC-6 12/13·WBS `PR #496 🟡`·간트 `:active, ruc6, 2026-12-13, 1d`)

## 바로 다음 할 일
1. UC-1 push 결과 확인 → Codex 재요청(백그라운드)
2. UC-6 완료 표시 커밋·push (docs만)
3. UC-4: develop에서 `feature/UC-4-code-map`, scratchpad spec을 `docs/specs/UC-4-code-map.md`로 복사 → `utils/structureZoom.js`(startFolder·layoutLayer·links), `utils/structureGraph.js`(layoutLayer), `components/graph/StructureGraph.vue`(선·미니맵·패널 수), `components/analysis/AnalysisStructureTab.vue`(범례 접기·생성 코드 묶음·펼칠 때 렌더·모바일), `views/AnalysisDetailView.vue` `?tab=map`

## 막힌 점
- 없음

## 주의
- 브랜치를 오갈 때 수정 파일이 어느 브랜치 것인지 확인. push 검증 중에는 작업 트리를 바꾸지 않는다
- 메모리: BE 검증·push는 `GRADLE_OPTS=-Dorg.gradle.workers.max=2`

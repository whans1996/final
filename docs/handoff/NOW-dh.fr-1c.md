# NOW — 김동환 동시 세션 레인 `fr-1c`

> 레인 `fr-1c`(worktree `.claude/worktrees/fr-1c`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-22 08:56 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/FR-1c-chat-rag

## 현재 기능

**FR-1c** 챗봇 서랍·RAG · 브랜치 `feature/FR-1c-chat-rag` · 레인 `fr-1c` (BE :8082 · FE :5175) · **PR #593** · spec `docs/specs/FR-1-flow-redesign.md` 2.3절 AC27~AC40 (APPROVED), 화면 정본 `docs/specs/FR-1-ui.md` 4.3절. 사용자 지시(12-22): 리뷰·Codex 지적은 follow-up으로 넘기지 않고 전부 고친다, 재리뷰 5회 상한을 넘어도 Codex COMPLETE까지 반복, 머지는 사람

## 진행
- AC27~AC39 ✅ · AC40 → #586 · reviewer 지적 반영 ✅ · 마이그레이션 V81 고정(h V80·e V82·f V83·b V84)
- Codex 1~5회차 지적 모두 반영, FR-1a #584·FR-1d #592 머지 뒤 develop 병합 2번 ✅
- 12-22 (dh-ssafy) FR-1g #588 머지 → `git merge origin/develop` `2da39577` (충돌 `docs/specs/FR-1-flow-redesign.md` 3곳: API 표 FR-1c 행은 내 쪽, 결정 기록은 양쪽 행. roadmap --check ✅)
- Codex 6회차 FINDINGS 2건(P2) 반영 `52c2b77c` (정식 커밋, 빠른 검사 ✅):
  - `CoachAnswerGuard.saysNumber`: "3번 줄"·"3번 라인"·"3번 단계"·"3번~7번 줄"·"줄 3번"은 통과 (`PLACE`·`PLACE_AFTER`), 테스트 `CoachAnswerGuardTest.FR1c_AC34_정답_번호와_같은_줄_번호_안내는_통과하고_보기_번호는_계속_걸린다_Codex`
  - `CodeQaPanel.vue`: 뺀 칩을 묶음별 값으로 기억(`removed`·`chipSnapshot`·`isRemoved`), `removeChip('file')`·`removeAttach()`가 같은 파일이면 `fileId`·`context.fileId` 둘 다 뺌, 보낼 첨부는 `sentAttach`. 테스트 `CodeQaPanel.spec.js` "FR-1c AC37 … (Codex)" 2개 + "AC32 맥락에 없는 파일 … (Codex)"
- push 진행 중(pre-push 전체 검증, 12-22 08:52 시작)

## 바로 다음 할 일
1. push 결과 확인(`git status -sb`가 ahead면 `git push origin feature/FR-1c-chat-rag` 다시. 메모리 부족으로 멈추면 잠시 뒤 재시도)
2. 자체 검토에서 찾은 빈틈: 파일을 뺀 뒤 **같은 줄을 다시 골라도** 다시 붙지 않는다 → `CodeQaPanel.vue`의 맥락 watch에서 남긴 묶음의 값을 지금 값(`chipSnapshot(key, props.context)`)으로 새로 적고, `CodeQaPanel.spec.js` 첫 Codex 테스트 끝에 "같은 줄 42-60을 다시 고르면 붙는다" 단언 추가 → 정식 커밋·push
3. `node scripts/codex-review.mjs 593 --request --wait --status` → FINDINGS면 고치고 반복, COMPLETE + CI 초록까지. 그 뒤 사용자가 **Squash and merge** (wip 커밋 있음)
4. 머지 뒤: 메인 작업 트리에서 `node scripts/lane.mjs done fr-1c`, 머지일이 12/22와 다르면 로드맵·WBS·간트 FR-1c 끝 날짜 고침

## 막힌 점 / 결정 필요
- 없음. 다른 레인과 Gradle·Vitest가 겹치면 검증이 느리거나 멈춘다(`AnalysisDetailView.spec.js` AC15 폴링 테스트가 부하 때 15초 초과, 단독 실행은 green) → 잠시 뒤 재시도

## 주의
- `RoomLayout.vue`·`SideDrawer`·방 View는 FR-1a 소유라 고치지 않았다 (패널 안에서만 동기화, `clear-attach`는 그대로 emit)
- 공통 문서는 자기 행·절만 추가, 줄 순서 유지. 다른 레인 PR이 먼저 머지되면 `git merge origin/develop`(rebase·force push 금지), openapi.json 충돌은 BE 테스트로 재생성
- 메인 작업 트리·다른 레인 폴더로 cd·git switch 하지 않는다. 레인에서 npm install 금지

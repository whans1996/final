# NOW — 김동환 동시 세션 레인 `issue-540`

> 레인 `issue-540`(worktree `.claude/worktrees/issue-540`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-18 16:28 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/issue-540-ax1-retry-storage

## 현재 기능

**issue-540** (AX-1 Codex P2 후속: 보강 문항 재시도·AI 설명 열기 저장소 실패) · 브랜치 `feature/issue-540-ax1-retry-storage` · 레인 `issue-540` (BE :8082 · FE :5175). 아직 커밋 없음

## 진행
- BE: `FullRunMapper.findExpandedWithoutQuestions`(문항 0개 EXPANDED 연결, 숨긴 카드·연결 제외, 숨긴 문항도 셈) → `FullAnalysisJob.expand()` 문항 대상. max-concepts 넘으면 잘라 PARTIAL. `QuizGenerator.generateMoreOrThrow`(생성 호출 실패 → 예외 → PARTIAL, 예산이면 LLM_BUDGET). `expandQuiz` 저장을 `tx` + `run.holdIfActive()`로 감쌈 (reviewer 권장 1)
- reviewer 권장 6건 모두 반영: `ExpandIntegrationTest`에 AC29 테스트 4개(재시도·숨김 조건·max-concepts 상한·예산), 3차 실행 `verify(never QUIZ)`, 주석 수정
- FE: `AnalysisFilesTab.vue` `aiOpenKeys` ref(Set) + 저장소 병합 저장. Vitest 62개 통과 (#540 4개 + 병합 1개)
- spec AX-1 AC29·AC34·테스트 표에 #540 규칙 반영. 앞선 `verify.mjs fe` 통과

## 바로 다음 할 일
1. 백그라운드 `verify.mjs be`(옛 코드 기준) 끝나면 `./gradlew test --tests "*ExpandIntegrationTest" --tests "*QuizGeneratorTest"`로 새 테스트 green 확인
2. 커밋 `fix(AX-1): 보강 문항 실패를 다시 채우기로 복구, AI 설명 열기를 저장소 없이도 (#540)` → `git push -u origin feature/issue-540-ax1-retry-storage`(pre-push 전체 검증)
3. `.harness/pr-issue-540.md`(Closes #540, Roadmap 줄 없음) → `gh pr create --base develop` → `codex-review.mjs <PR> --request --wait --status` 루프

## 막힌 점 / 결정 필요
- 없음

## 주의
- 동시 레인 issue-537 파일(`AnalysisRequestView`·`AnalysisStructureTab`·`AnalysisDetailView`·`CodeMapTable`)은 건드리지 않는다. 레인에서 npm install 금지 (doctor의 FE 의존성 경고는 무시)

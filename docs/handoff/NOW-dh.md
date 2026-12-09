# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 18:16 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-11-qa-search

## 현재 기능
WP-11 Q&A·검색 (spec `docs/specs/WP-11-qa-search.md`, APPROVED 12-09) · 브랜치 `feature/WP-11-qa-search` · PR① #442 Codex 1차 FINDINGS 3건 반영(fa4e0ee), push 중 (사용자 지시: 머지 전까지 진행)

## 진행 상태
- [x] PR① AC1~AC17 구현·contract-checker·reviewer·ui-verifier·산출물, PR #442 생성
- [x] Codex 1차(head 1525020) P1×2·P2×1 반영: 상세 `canCompare`(바뀐 부분 탭), 내보내기 `?level=`, 합치기 대상 모든 쪽 (fa4e0ee)
- [ ] push(pre-push 전체 검증) → `node scripts/codex-review.mjs 442 --request --wait --status` → COMPLETE + CI 초록
- [ ] PR② K2 AC18~AC32

## 바로 다음 할 일
1. push 확인(`git status -sb`가 원격과 같음) → `gh api repos/whans1996/final/pulls/442/comments`의 Codex 지적 3개에 "fa4e0ee에서 반영" 답글 → `node scripts/codex-review.mjs 442 --request --wait --status`
2. FINDINGS면 지적마다 검증·수정·테스트 반복. COMPLETE·CI 초록이면 사람에게 머지 요청
3. 그다음 PR②: `node scripts/next-migration.mjs` → V58 `code_questions`·`code_chunk_embeddings` → `LlmStage.QA`·`prompts/qa/*`·`llm-schemas/qa.json`·`llm-fixtures/qa.json` → AC18~ 실패 테스트(`analysis/qa/CodeQuestionControllerTest`)

## 막힌 점
없음

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다
- PR 본문(.harness/pr-wp11-body.md)의 AC15·AC17 설명이 Codex 반영 뒤 바뀜 → `gh pr edit 442 --body-file`로 갱신할 것
- 메모리가 부족하면 백그라운드 push가 멈출 수 있다 (12-09 한 번 발생)
- PR #437(B) 리뷰 요청이 나에게 와 있음

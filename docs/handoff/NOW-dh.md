# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 19:25 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-11-qa-search

## 현재 기능
WP-11 Q&A·검색 (spec `docs/specs/WP-11-qa-search.md`, APPROVED 12-09) · PR① #442 **CI 초록 + Codex COMPLETE(5c62a30) → 사람 머지 대기** · 다음 PR② K2 코드 Q&A (사용자 지시: 머지 전까지 진행)

## 진행 상태
- [x] PR① U6·U16·K3 AC1~AC17, reviewer·contract-checker·ui-verifier·산출물, Codex 1차 3건 반영(fa4e0ee) → 재리뷰 COMPLETE, CI 9개 통과
- [ ] 사람이 GitHub에서 #442 머지 (Roadmap: WP-11 (일부)라 로드맵 완료 표시는 PR②에서)
- [ ] PR② K2 AC18~AC32

## 바로 다음 할 일
1. #442 머지됐으면 `git switch develop && git pull` → `git switch -c feature/WP-11b-code-qa` (머지 전이면 `feature/WP-11-qa-search`에서 이어 브랜치) 
2. `node scripts/next-migration.mjs` → V58 `code_questions`·`code_chunk_embeddings` (spec 5절 DDL)
3. `LlmStage.QA`·`prompts/qa/{beginner,junior,senior}.md`·`llm-schemas/qa.json`·`llm-fixtures/qa.json`(dev 데이터만, eval 금지) → AC18~ 실패 테스트(`analysis/qa/CodeQuestionControllerTest`)부터
4. PR② 완료 커밋에서 로드맵·WBS(04)·간트(05) WP-11 끝 날짜, `Closes #366`·`Closes #111`

## 막힌 점
없음

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다
- 메모리가 부족하면 백그라운드 push가 멈춘다 (12-09 두 번) → push는 포그라운드로
- PR #437(B) 리뷰 요청이 나에게 와 있음

# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 20:10 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-11-code-qa

## 현재 기능
WP-11 Q&A·검색 (spec `docs/specs/WP-11-qa-search.md`, APPROVED 12-09) · PR① #442 **12/09 머지** · 지금 PR② K2 코드 Q&A (`feature/WP-11-code-qa`, push됨, PR 아직 없음)

## 진행 상태
- [x] PR① U6·U16·K3 AC1~AC17 머지 (#442, 12/09 19:47 KST)
- [x] PR② 첫 커밋: 로드맵·WBS·간트·spec WP-11 시작 12/09 (676ee33)
- [x] chore(harness) `closingRefs()`가 코드 표기·코드 블록·HTML 주석 안 키워드 무시 (5a211cd) + conventions 7절. #442가 안내 문장으로 닫은 #366·#111은 다시 열었다
- [x] 상대 PR #437 리뷰 승인 (06-화면설계서 충돌만 머지 전 해결 요청)
- [ ] PR② K2 AC18~AC32 (`/implement WP-11`, Opus/high 새 세션)

## 바로 다음 할 일
1. `node scripts/next-migration.mjs` → V58 `code_questions`·`code_chunk_embeddings` (spec 5절 DDL)
2. `LlmStage.QA`·`prompts/qa/{beginner,junior,senior}.md`·`llm-schemas/qa.json`·`llm-fixtures/qa.json`(dev 데이터만, eval 금지)
3. AC18부터 실패 테스트(`analysis/qa/CodeQuestionControllerTest`) 먼저 → 구현
4. PR② 완료 커밋에서 로드맵·WBS(04)·간트(05) WP-11 끝 날짜. PR 본문 "해결 이슈"에 `Closes #366`·`Closes #111`, 하네스 변경이라 @JoonseobKim 멘션

## 막힌 점
없음

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다
- 메모리가 부족하면 백그라운드 push가 멈춘다 (12-09 두 번) → push는 포그라운드로
- PR 본문에 다음 PR 몫 이슈는 `Refs #n`으로 쓴다 (닫는 키워드 오탐, conventions 7절)

# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 20:43 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-11-code-qa

## 현재 기능
WP-11 Q&A·검색 (spec `docs/specs/WP-11-qa-search.md`, APPROVED 12-09) · PR① #442 **12/09 머지** · 지금 PR② K2 코드 Q&A (`feature/WP-11-code-qa`, 구현 중·아직 커밋 전)

## 진행 상태
- [x] PR① U6·U16·K3 AC1~AC17 머지 (#442)
- [x] PR② BE: V58(`code_questions`·`code_question_usages`·`code_chunk_embeddings`), `LlmStage.QA`·`prompts/qa/*`·`llm-schemas/qa.json`·`llm-fixtures/qa.json`, `llm/EmbeddingClient`(Gemini·Noop·`EmbeddingConfig`), `analysis/qa/*`(ChunkRetriever·EmbeddingReranker·CodeQuestionService·Controller), QA 한도 20, 탈퇴 정리 — 대상 테스트 37개 통과
- [x] PR② FE: `CodeQaPanel.vue`, 상세 "묻기" 탭·"이 줄에 대해 묻기", `askQuestion`·`fetchQuestions`, 사용량 QA 표기 — vitest 통과
- [x] spec 9절 ⑨~⑭ 구현 중 정함, 01·03·08 산출물
- [ ] 전체 `verify be`·`fe`(openapi.json 재생성) → 커밋 → contract-checker → ui-verifier(06 스크린샷) → reviewer → `/pr-review`

## 바로 다음 할 일
1. 전체 검증 결과 확인 → `feat(WP-11): K2 코드 Q&A AC18~AC32` 커밋(openapi.json 포함) → push
2. `node scripts/export-schema.mjs`로 `Schema.sql` 다시 생성
3. contract-checker(spec 3절 questions API ↔ openapi ↔ `api/analyses.js`), ui-verifier(`/analyses/:id?tab=qa`, 파일 탭 줄 칠한 뒤 "이 줄에 대해 묻기")
4. `/pr-review`: 본문 `Roadmap: WP-11`, `Closes #366`·`Closes #111`, 공통 파일(V58·ErrorCode·UserWithdrawalService) @JoonseobKim 멘션. 완료 커밋에서 로드맵·WBS·간트 끝 날짜

## 막힌 점
없음

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다
- push는 포그라운드로 (메모리 부족 시 백그라운드 push 멈춤)
- 공통 파일: V58 마이그레이션, `ErrorCode`(QA 블록), `user/UserWithdrawalService` → PR 본문 @JoonseobKim

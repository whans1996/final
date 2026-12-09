# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 21:07 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-11-code-qa

## 현재 기능
WP-11 Q&A·검색 (spec `docs/specs/WP-11-qa-search.md`, APPROVED 12-09) · PR① #442 **12/09 머지** · 지금 PR② K2 코드 Q&A (`feature/WP-11-code-qa`, AC18~AC32 구현 커밋 cbb7ddf push, 마무리 점검 중)

## 진행 상태
- [x] PR① U6·U16·K3 AC1~AC17 머지 (#442)
- [x] PR② BE: V58(`code_questions`·`code_question_usages`·`code_chunk_embeddings`), `LlmStage.QA`·`prompts/qa/*`·`llm-schemas/qa.json`·`llm-fixtures/qa.json`, `llm/EmbeddingClient`(Gemini·Noop·`EmbeddingConfig`), `analysis/qa/*`(ChunkRetriever·EmbeddingReranker·CodeQuestionService·Controller), QA 한도 20, 탈퇴 정리 — 대상 테스트 37개 통과
- [x] PR② FE: `CodeQaPanel.vue`, 상세 "묻기" 탭·"이 줄에 대해 묻기", `askQuestion`·`fetchQuestions`, 사용량 QA 표기 — vitest 통과
- [x] 전체 verify(pre-push BE 커버리지 하한·FE 빌드) 통과, Schema.sql V58, spec 9절 ⑨~⑭·01·03·08 산출물, contract-checker(불일치 1: 목록 `@ParameterObject` 고침·openapi 재생성 필요), 06 SC-07 묻기 탭 글
- [ ] ui-verifier(BE `local,demo`로 띄움, sprout 계정) → 스크린샷 `SC-07-code-qa-{desktop,mobile}.png` → 커밋 → `/pr-review`

## 바로 다음 할 일
1. BE(bootRun)를 끈 뒤 `node scripts/verify.mjs be --tests "*OpenApiExportTest"`로 openapi.json 재생성(`CodeQuestionController` list에 `@ParameterObject` 더함)
2. ui-verifier 스크린샷을 `docs/산출물/screens/SC-07-code-qa-{desktop,mobile}.png`로 (06 SC-07 표에 img 줄 이미 있음)
3. 커밋 `fix(WP-11): 질문 목록 page·size를 Swagger에 펼쳐 보이기` + `docs(WP-11): SC-07 묻기 탭·Schema.sql` → push
4. `/pr-review`: 본문 `Roadmap: WP-11`, `Closes #366`·`Closes #111`, 공통 파일(V58·ErrorCode·UserWithdrawalService) @JoonseobKim 멘션. 완료 커밋에서 로드맵·WBS·간트 끝 날짜

## 막힌 점
없음

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다
- push는 포그라운드로 (메모리 부족 시 백그라운드 push 멈춤)
- 공통 파일: V58 마이그레이션, `ErrorCode`(QA 블록), `user/UserWithdrawalService` → PR 본문 @JoonseobKim

# NOW — 김동환 동시 세션 레인 `fr-1c`

> 레인 `fr-1c`(worktree `.claude/worktrees/fr-1c`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-21 20:12 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/FR-1c-chat-rag

## 현재 기능

**FR-1c** 챗봇 서랍·RAG · 브랜치 `feature/FR-1c-chat-rag` · 레인 `fr-1c` (BE :8082 · FE :5175) · spec `docs/specs/FR-1-flow-redesign.md` 2.3절 AC27~AC40 (APPROVED), 0절 공통 계약

## 진행
- AC27 ✅ 3d06deb2 예약 LLM 단계 6개(QA_COACH·INTERVIEW_CLAIMS·INTERVIEW_MATCH·CUSTOM_UNIT·COVER_LETTER_QUESTION·NEWS_TAG): `LlmStage`·`llm-schemas/*.json`·`llm-fixtures/*.json`·`prompts/<stage>/common.md` 자리 표시·`fixture-provenance.json`, 테스트 `FR1c_AC27_*` (LlmSchemasTest·MockLlmClientTest·PromptTemplatesTest)·FixtureProvenanceTest 목록 추가. 단독 커밋으로 push → fr-1e가 cherry-pick
- 다음 AC28~: RAG 맥락 넓히기 (BE `analysis/qa/*`)

## 바로 다음 할 일
1. AC28: `code_questions`에 `room VARCHAR(16) NULL`·`context JSON NULL` 마이그레이션(`node scripts/next-migration.mjs`로 번호, PR 직전 다시 확인). `POST /api/analyses/{id}/questions` 요청에 `room`·`context`(0.2절) 추가, 맥락 파일·줄·흐름 단계 조각을 검색 결과 맨 앞에. 테스트 `CodeQuestionControllerTest#AC28_*`
2. AC29~31: `ConceptCardRetriever`(카드 최대 2장 + NCS, kind=CARD/NCS), 본인 기록만 RECORD, 남의 공개 분석은 선정 파일 조각만
3. AC33·34: 배우기 방 + quizQuestionId → QA_COACH, `CoachAnswerGuard`(정답·해설 15자 겹침 차단, 1회 재생성 후 고정 문구)
4. FE: `CodeQaPanel.vue`가 `context` prop 받기·맥락 칩(AC37), 복습에 넣기(AC35)

## 막힌 점 / 결정 필요
- 없음

## 주의
- `SideDrawer`·`AnalysisDetailView`·방 View는 FR-1a(메인) 소유라 고치지 않는다. `CodeQaPanel`만 고친다
- 0.3절 스키마 필드는 고정. 다른 묶음이 바꾸려면 이 레인에 SendMessage로 요청한다
- 메인 작업 트리·다른 레인 폴더로 cd·git switch 하지 않는다. 레인에서 npm install 금지

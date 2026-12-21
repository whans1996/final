# NOW — 김동환 동시 세션 레인 `fr-1c`

> 레인 `fr-1c`(worktree `.claude/worktrees/fr-1c`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-21 22:01 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/FR-1c-chat-rag

## 현재 기능

**FR-1c** 챗봇 서랍·RAG · 브랜치 `feature/FR-1c-chat-rag` · 레인 `fr-1c` (BE :8082 · FE :5175) · spec `docs/specs/FR-1-flow-redesign.md` 2.3절 AC27~AC40 (APPROVED), 0절 공통 계약. 사용자 지시(메인 경유 12-21 20:40): AC40까지 → /pr-review → PR(`Roadmap: FR-1c`) → Codex COMPLETE까지, 머지는 사람

## 진행
- AC27 ✅ 3d06deb2 (로컬 커밋, push 전. pre-push가 75분 걸려 내가 멈춤 → 다음 push 때 함께)
- AC28~34·35·36·37 🟡 구현함, 커밋 전. BE: `QaRoom`·`QaContext`·`V78`(room·context)·`findStepRange`, `Citation`에 kind·conceptId·ref(CODE·CARD·NCS·RECORD), `ConceptCardRetriever`(카드 2장·NCS·본인 기록), QA 프롬프트 `{{cards}}`·`{{record}}`, 코치: `QaQuiz`·`findQuiz`·`CoachAnswerGuard`(15자 겹침)·`QaAnswer.parseCoach`·`QaAnswerAdvisor` 재생성 1회→`HINT_ONLY`, `prompts/qa_coach/common.md` v1. FE: `CodeQaPanel` `context` prop·맥락 칩, `CodeQaCitations.vue`(종류별 출처·복습에 넣기·카드로 저장)
- 테스트: BE `CodeQuestionContextTest`·`CodeQuestionKnowledgeTest`·`qa/CoachAnswerGuardTest` (verifier 실행 중), FE `CodeQaPanel.spec.js` 31개 green

## 바로 다음 할 일
1. BE verifier 결과 → 실패 고치기 → `feat(FR-1c): AC28~AC37 …` 커밋(openapi.json 포함) → `git push -u origin feature/FR-1c-chat-rag`
2. AC38(한도·QA_429/502/409 그대로, 코치 재생성도 1회) 테스트 확인, AC39(mock 모든 방 결정적) 확인
3. AC40(나중): 카드 요약 임베딩 재정렬 — 시간 되면, 아니면 follow-up 이슈
4. 산출물(ERD code_questions room·context, API 명세)·spec 체크 → /pr-review

## 막힌 점 / 결정 필요
- 없음. 이 PC에 Gradle·Vitest가 여러 레인에서 동시에 돌아 느리다 (Vitest는 `--pool=threads`로 통과)

## 주의
- `SideDrawer`·`AnalysisDetailView`·방 View는 FR-1a 소유. 서랍은 `<CodeQaPanel :context>`만 넘기면 된다
- 0.3절 스키마 필드 고정. AC36 카드 메모는 기존 `/concepts/{id}/note` API(B 영역 concepts.js는 import만)
- 메인 작업 트리·다른 레인 폴더로 cd·git switch 하지 않는다. 레인에서 npm install 금지

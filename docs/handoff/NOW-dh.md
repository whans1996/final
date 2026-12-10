# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-10 18:18 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-15-spring-ai-chat

## 현재 기능
**WP-15 Spring AI·RAG 챗봇** — 구현 중 (`docs/specs/WP-15-spring-ai-chat.md` APPROVED, 이슈 #447, 브랜치 `feature/WP-15-spring-ai-chat`, 12/11~12/12)

## 진행 상태
- [x] AC1~AC4 Spring AI GMS 클라이언트 (`llm/SpringAiGmsLlmClient`, `GMS_CLIENT` spring-ai|rest, 커밋 895b6a6)
- [x] AC5~AC7 `LlmChatModel` + `qaChatClient`(기억 → RAG → `QaAnswerAdvisor`), WP-11 테스트 그대로 green
- [x] V59 `code_questions.thread_id` + 대화 접수 검사(404·409·400, `CodeQuestionSaveService.begin`)
- [ ] AC8~AC12 `analysis/CodeQuestionConversationTest`, AC9 `qa/CodeQuestionChatMemoryRepositoryTest`
- [ ] AC13·AC14 대화 API (`CodeQuestionController`에 /conversations) + `CodeConversationControllerTest`
- [ ] FE AC15·AC16, 문서(spec 구현 메모·conventions QA_409·ERD·08 AI 활용), PR

## 바로 다음 할 일
1. `backend/src/test/java/com/vibenote/analysis/CodeQuestionConversationTest.java`: AC8(conversationId 응답·같은 대화 턴)·AC9(프롬프트 `<<<HISTORY>>>` 안 직전 3턴)·AC10(후속 질문 검색어에 직전 질문 낱말)·AC11(404)·AC12(409·400, 한도 안 씀)
2. 대화 API: `CodeQuestionService.conversations/conversation/deleteConversation` + 컨트롤러 3개 + openapi.json
3. FE `CodeQaPanel.vue` 대화 화면·`CodeQaThreadList.vue`

## 막힌 점
없음

## 주의
- spec과 다르게 구현한 점(구현 메모로 spec에 적을 것): json_schema 이름은 Spring AI가 "json_schema"로 고정, 가짜 GMS는 JDK HttpServer, LlmChatModel은 단계·수준을 사용자 메시지 메타데이터로 받음(ChatModel은 advisor 문맥을 못 받음), RAG joiner는 순서 유지용 직접 구현
- `backend/build.gradle`·`ErrorCode`(QA_409)·`deploy/compose.yml` 공통 → PR에서 @JoonseobKim 멘션
- `docs/점검/2026-12-07-…최종정리.md`는 커밋 안 함

# WP-15 Spring AI·RAG 챗봇

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #452) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-15 (로드맵 트랙 `5 확장`, 12/12~12/13 → 12/11~12/12, 1.1절 → 실제 12/10, PR #452) |
| 우선순위 | **필수** (12-10 강사 필수 조건, T0). 기능 동결(12/14) 전에 머지 |
| 영역 오너 | A 김동환. 공통 파일 `backend/build.gradle`(의존성)·`ErrorCode.java`·`docs/conventions.md`를 고치므로 PR 본문에서 @JoonseobKim 멘션 |
| 관련 필수 요구사항 | ⑬ AI 활용(강사 필수: **Spring AI·챗봇·RAG**), 분석 관리(대화 목록·삭제) |
| 의존 spec | WP-11 Q&A·검색 K2 (DONE, 묻기·임베딩 재정렬·출처 검증·하루 한도 `QA`), F-27 LLM 폴백, WP-2 하루 상한·비상 스위치, O-1a 시험 배포 (DONE, 배포 환경변수 검사 AC1) |
| 관련 이슈 | #447 (WP-15 묶음, PR에 `Closes #447`) |
| 승인 | 김동환 2026-12-10 |

## 1. 목적

강사 필수 조건(12-10)은 **Spring AI로 LLM을 부르고, RAG로 답하고, 챗봇처럼 대화하는 것**이다. 지금은 GMS를 `RestClient`로 직접 부르고(`GmsLlmClient`), WP-11 묻기는 RAG이지만 손으로 짠 순서(키워드 → 임베딩 재정렬 → 프롬프트)이며, 질문 하나에 답 하나로 끝나 "그럼 거기서 롤백은?"처럼 이어 물을 수 없다.

WP-15는 새 기능을 따로 만들지 않고 **이미 있는 것을 Spring AI 위로 옮긴다** (기획서 7.8절 42):
① GMS 호출을 Spring AI 2.0.3 `OpenAiChatModel` 기반 `SpringAiGmsLlmClient`로 바꾸고, 하루 상한·사용량 기록·폴백·mock 계층은 그대로 둔다.
② WP-11 검색을 `DocumentRetriever`로 감싸 `ChatClient` + `RetrievalAugmentationAdvisor`로 답한다 (`파일:줄` 출처 검증 유지).
③ 묻기를 **대화형 챗봇**으로 넓힌다 (대화 스레드 + `ChatMemory`, 하루 한도 유지).

정본 근거: 기획서 7.8절 42, 결정로그 12-10 행, `docs/specs/WP-11-qa-search.md` 6절(LLM)·8절(범위 밖 "여러 차례 이어지는 대화"), 이슈 #447.

### 1.1 일정·PR (12-10 사용자 선택)

| PR | 범위 | AC | 기간 |
|---|---|---|---|
| 하나 | Spring AI GMS 클라이언트 + ChatModel 어댑터 + RAG advisor + 대화형 챗봇(BE·FE) | AC1~AC16 | 12/11~12/12 |

O-1a가 12/10에 끝나(PR #450) 비게 된 12/11로 하루 당겼다(사용자 선택). 비게 된 12/13은 여유로 두고 뒤 항목 WP-14(12/14)는 그대로다. PR이 하나라 크다: 12/12에 끝나지 않으면 12/13(여유)까지 쓰고, 그래도 넘치면 FE 대화 목록(AC15의 목록 부분)부터 "나중"으로 미룰지 사람에게 묻는다. **EV-3(12/15~16)가 이 경로로 재므로** 프롬프트·mock fixture는 12/14 전에 있어야 한다.

### 1.2 12-10 사용자 결정

| # | 주제 | 결정 | 다른 안 |
|---|---|---|---|
| 1 | GMS 교체 방식 | **Spring AI 기본 + 되돌리기**: `llm.gms.client`(환경변수 `GMS_CLIENT`) 기본 `spring-ai` = `SpringAiGmsLlmClient`, `rest`면 지금 `GmsLlmClient`. EV-3·시연 직전에 문제가 생기면 설정만 바꾼다 | 완전 교체 / 챗봇 경로만 Spring AI |
| 2 | 대화 저장 | **`code_questions.thread_id`**: 새 테이블 없이 질문 행에 대화 id(= 그 대화 첫 질문 id)를 더한다. 기존 질문은 각자 1턴짜리 대화가 된다. `ChatMemory`는 이 행을 읽는 저장소로 만든다 | 새 `code_conversations` 테이블 |
| 3 | 이어지는 질문의 검색어 | **현재 질문만으로 찾은 조각과 현재 질문 + 같은 대화 직전 질문의 낱말로 찾은 조각을 번갈아** 넣는다 (12-23 UX-17 AC36: 합친 검색어만 쓰면 주제를 바꿔 물을 때 앞 주제의 코드가 자리를 다 차지했다). LLM을 더 부르지 않는다 (질문 1회 = 생성 1회 그대로) | Spring AI `CompressionQueryTransformer`로 질문 재작성 (LLM 2회) |
| 4 | PR | **1개** (12/11~12/12) | 2개 |

정한 기본값 (사람이 바꾸지 않으면 이대로): 대화 하나 **최대 10턴**(DONE 기준), 프롬프트에 넣는 기억은 **직전 3턴**(질문 + 답 600자까지), 대화 목록 쪽당 20개.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_gms_기본은_Spring_AI_클라이언트다()`

### Spring AI 공급자 (①)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | `llm.provider=gms` | 빈을 조립하면 | `llm.gms.client` 기본(`spring-ai`)이면 `Guarded(Fallback(Logging(SpringAiGms), Logging(Ollama)))`, `rest`면 지금 `GmsLlmClient`가 그 자리에 들어간다. 다른 값이면 기동 실패(메시지에 쓸 수 있는 값만, 키 값 없음). 키·모델·`stage-models` 검사(F-27 AC2·AC4)는 두 경우 모두 그대로 |
| AC2 | `SpringAiGmsLlmClient`가 | 단계 호출을 보내면 | GMS `base-url`의 `/chat/completions`에 `Authorization: Bearer <키>`, 단계 모델(`stage-models`에 없으면 기본 모델), user 메시지 1개, `response_format` = `json_schema`(`strict: true`, 이름 = 단계 키, 스키마 = `LlmSchemas`)로 보낸다. 응답 `content`·실제 `model`·`prompt_tokens`·`completion_tokens`가 `LlmResponse`로 온다 (가짜 HTTP 서버가 요청 본문을 검사) |
| AC3 | GMS가 4xx·5xx·시간 초과, `finish_reason: length`, `refusal`, 빈 `content`를 돌려주면 | | `LlmUnavailableException`이고 **재시도 0회**(가짜 서버 요청 1건, SDK 기본 재시도를 끈다)라 `FallbackLlmClient`가 Ollama로 넘긴다. 예외 메시지·로그에 키·프롬프트·거부 문장이 없다 (`GmsLlmClient`와 같은 동작) |
| AC4 | `llm.provider=mock`(기본·테스트) | 기동하면 | Spring AI 자동 구성이 없고(starter가 아닌 모듈만 쓴다) GMS 키 없이 기동한다. 외부로 나가는 Spring AI 요청이 없다. `OpenAiChatModel`은 `provider=gms`·`client=spring-ai`일 때만 만들어진다 |

### ChatClient·RAG (②)

| ID | Given | When | Then |
|---|---|---|---|
| AC5 | `ChatClient`가 `LlmChatModel`(공급자 체인을 감싼 Spring AI `ChatModel` 어댑터) 위에 있을 때 | 묻기가 `ChatClient`로 부르면 | 호출이 `GuardedLlmClient` → (폴백) → `UsageLoggingLlmClient`를 지나 하루 상한·비상 스위치·`llm_usage_logs`(단계 `qa`, `user_id`·`analysis_id`)·폴백을 지금과 똑같이 받는다. 비상 스위치·하루 상한이면 503 `LLM_001`, 공급자 모두 실패면 502 `QA_502`. mock 프로필에서도 같은 `ChatClient` 경로를 지난다 |
| AC6 | 완료된 분석에서 | 대화 없이(첫 질문) `POST /api/analyses/{id}/questions`로 물으면 | `ChatClient` + `RetrievalAugmentationAdvisor`(`DocumentRetriever` = WP-11 키워드 + 임베딩 재정렬 + 붙인 줄)로 답하고, **WP-11 AC18~AC28 테스트가 고치지 않고 그대로 통과한다** (주인 = 인덱스 전체 / 주인 아님 = 선정 파일만, 조각 6개·12,000자, 출처는 이번에 넣은 조각 안만, 근거 없으면 `found: false`, 붙인 줄 맨 앞, 429·502·503) |
| AC7 | 검색 후보 조각이 하나도 없으면 | | advisor 체인이 LLM을 부르지 않고(호출 0회, 사용 기록 없음) `found: false`와 WP-11 AC21 문구를 저장한다 (WP-11 AC22 유지) |

### 대화형 챗봇 (③)

| ID | Given | When | Then |
|---|---|---|---|
| AC8 | 첫 질문의 응답에 | | `conversationId`(= 그 질문 id)가 온다. 다음 요청에 `conversationId`를 주면 같은 대화의 다음 턴으로 저장되고 응답 `conversationId`가 같다. 턴마다 생성 LLM 호출은 1회(임베딩 제외)이고 하루 한도 `QA` 1회를 쓴다 |
| AC9 | 같은 대화에 DONE 턴이 있을 때 | 다음 턴을 물으면 | `ChatMemory`(`MessageWindowChatMemory` + `code_questions`를 읽는 `ChatMemoryRepository`)가 **직전 3턴**(질문 + 답 600자까지, DONE만, `found:false` 턴은 안내 문구 그대로)을 불러와 프롬프트 `{history}` 자리에 오래된 순으로 넣는다. 다른 대화·다른 회원의 턴은 들어가지 않는다. 첫 턴이면 `{history}`는 "(없음)" |
| AC10 | 직전 질문이 "OrderService에서 주문 저장은 어디서 트랜잭션을 거나요?"인 대화에서 | "그럼 롤백은 언제 되나요?"를 물으면 | 검색어에 현재 질문 + 직전 질문 낱말이 들어가 `OrderService` 조각이 후보에 든다. 출처 검증은 **이번 턴에 넣은 조각 기준**이다 (이전 턴 출처를 다시 인용하려면 그 조각이 이번에도 후보여야 한다) |
| AC11 | | `conversationId`가 없는 id·남의 대화·다른 분석의 대화·DONE 턴이 없는 대화(첫 질문이 실패)이면 | 404 `ANALYSIS_404`. 주인이 아닌 회원은 턴마다 선정 파일만 검색·인용한다 (WP-11 AC20 유지) |
| AC12 | 같은 대화에 답을 기다리는(PENDING) 질문이 있으면 / 대화에 DONE 턴이 이미 10개면 | 다음 턴을 물으면 | 409 `QA_409` ("앞 질문의 답을 기다리는 중이에요") / 400 `COMMON_400` (`conversationId`: "대화가 길어요. 새 대화를 시작해 주세요"). 둘 다 하루 한도를 쓰지 않는다 |
| AC13 | 이 분석에 내 대화가 있을 때 | `GET /api/analyses/{id}/conversations?page=`로 요청하면 | 내 대화만 마지막 질문 시각 최신순(쪽당 20)으로 `{conversationId, title(첫 질문), turns(DONE 수), lastAskedAt}`을 받는다. V59 전의 질문은 각자 1턴 대화로 보인다. 남의 대화는 보이지 않는다. 비회원 401, 볼 수 없는 분석 404 |
| AC14 | 내 대화가 있을 때 | `GET /api/analyses/{id}/conversations/{cid}` / `DELETE` 같은 주소로 요청하면 | 그 대화의 DONE 턴 전부(오래된 순, `CodeQuestionResponse` 목록) / 204와 그 대화의 질문 전부 삭제(FAILED 포함, 하루 사용 기록은 남는다). 남의 대화·없는 대화는 404. 기존 `GET /questions` 응답 항목에 `conversationId`가 더해지고 나머지는 그대로다 |

### 화면 (FE)

| ID | Given | When | Then |
|---|---|---|---|
| AC15 | 분석 상세 "묻기" 탭(`?tab=qa`)에서 | 질문을 보내면 | 대화 화면: 대화 목록(데스크톱 왼쪽, 모바일은 위 선택 상자) + "새 대화" 버튼, 고른 대화의 턴을 오래된 순 말풍선(질문 오른쪽·답 왼쪽)으로, 입력창은 아래. 보내면 그 대화에 이어 붙고, 새 대화면 목록 맨 위에 생긴다. 고른 대화는 `?tab=qa&conversation=<id>`로 주소에 남아 새로 고침 뒤에도 같다. 삭제는 공통 `ConfirmDialog`. WP-11 AC30~AC32(미리 정한 질문·"이 줄에 대해 묻기"·출처 `path:L12-30` 누르면 줄 칠하기·오늘 남은 횟수·`found:false` 회색·"답을 찾는 중…"·주인 아님 안내)는 그대로 |
| AC16 | | 409 `QA_409` / 400 대화 길이 / 404 대화 없음(다른 탭에서 지움) | 입력창 아래에 서버 문구 / "새 대화" 버튼을 강조한 안내 / 목록을 다시 받고 새 대화 상태로 |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다. Swagger Tag: `분석` (WP-11 `CodeQuestionController`와 같다).

### `POST /api/analyses/{id}/questions` (바뀜, AC6~AC12)

- 요청: WP-11 필드에 `conversationId`(선택) 추가

```json
{ "question": "그럼 롤백은 언제 되나요?", "conversationId": 77, "fileId": null, "startLine": null, "endLine": null, "presetKey": null }
```

- 응답 `201`: WP-11 `CodeQuestionResponse`에 `conversationId` 추가

```json
{
  "id": 81,
  "conversationId": 77,
  "question": "그럼 롤백은 언제 되나요?",
  "answer": "OrderService.create는 @Transactional이라 런타임 예외가 나면 저장과 재고 차감이 함께 롤백됩니다 [1].",
  "found": true,
  "citations": [
    { "fileId": 4120, "path": "src/main/java/com/shop/order/OrderService.java", "startLine": 41, "endLine": 55 }
  ],
  "presetKey": null,
  "createdAt": "2026-12-11T14:05:40"
}
```

| 상태 | 코드 | 언제 |
|---|---|---|
| 400 | COMMON_400 | WP-11 검증 + 대화 DONE 턴 10개 (`conversationId` 필드 오류) |
| 401 | AUTH_401 | 비회원 |
| 404 | ANALYSIS_404 | WP-11 + 없는·남의·다른 분석의 대화, DONE 턴 없는 대화 |
| 409 | ANALYSIS_031 / QA_409 | 분석 진행 중 / 같은 대화에 답을 기다리는 질문 (새 코드) |
| 429 | QA_429 | 오늘 20회 다 씀 |
| 502 | QA_502 | LLM 실패 (한도에 세지 않음) |
| 503 | LLM_001 | 비상 스위치·하루 상한 |

### `GET /api/analyses/{id}/conversations?page=&size=` (새, AC13)

- 권한: 로그인, 그 분석을 볼 수 있어야 한다. 응답 `200` `PageResponse<CodeConversationSummary>`

```json
{
  "items": [
    { "conversationId": 77, "title": "주문 저장은 어디서 트랜잭션을 거나요?", "turns": 2, "lastAskedAt": "2026-12-11T14:05:40" }
  ],
  "page": 1, "size": 20, "total": 1
}
```

- 401 `AUTH_401`, 404 `ANALYSIS_404`

### `GET /api/analyses/{id}/conversations/{conversationId}` (새, AC14)

- 응답 `200`: `List<CodeQuestionResponse>` (DONE 턴, 오래된 순, 최대 10). 401 / 404

### `DELETE /api/analyses/{id}/conversations/{conversationId}` (새, AC14)

- 응답 `204`. 401 / 404

### `GET /api/analyses/{id}/questions` (바뀜, AC14)

- 항목에 `conversationId`만 더해진다

## 4. DB 변경

- Flyway: `V59__wp15_code_question_threads.sql` (번호는 `node scripts/next-migration.mjs`로 다시 확인)

```sql
ALTER TABLE code_questions
    ADD COLUMN thread_id BIGINT NULL COMMENT '대화 id = 그 대화 첫 질문 id (WP-15). 첫 질문은 자기 id' AFTER user_id,
    ADD KEY idx_code_questions_thread (thread_id, created_at);
UPDATE code_questions SET thread_id = id WHERE thread_id IS NULL;
```

- 첫 질문은 `begin`이 넣은 뒤 같은 트랜잭션에서 `thread_id = id`로 채운다 (그래서 열은 NULL 허용. 저장이 끝난 행은 모두 값이 있다). FK는 걸지 않는다 (대화 삭제가 `thread_id`로 행을 지운다).
- 대화 목록은 `(analysis_id, user_id)` 행을 `thread_id`로 묶는다: 제목 = 가장 이른 DONE 질문, `turns` = DONE 수, `lastAskedAt` = 가장 늦은 DONE `created_at`. DONE 턴이 없는 대화는 없는 것으로 본다.
- 분석 삭제·회원 탈퇴 정리(WP-11)는 그대로 `code_questions` 전체를 지운다.
- 사용 테이블: `code_questions`, `code_question_usages`, `code_chunk_embeddings`, `analysis_files`, `file_blobs`, `llm_usage_logs`, `llm_budget`(하루 상한)
- 산출물: 03 ERD `code_questions.thread_id`, `Schema.sql` 다시 생성

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/analyses/:id?tab=qa&conversation=<id>` → `AnalysisDetailView.vue` "묻기" 탭 |
| 컴포넌트 | 바뀜 `components/analysis/CodeQaPanel.vue`(대화 화면, AC15·AC16). 새 `components/analysis/CodeQaThreadList.vue`(대화 목록·새 대화·삭제). 삭제 확인은 `components/common/ConfirmDialog.vue` 재사용 |
| store | 없음 (화면 상태와 주소만) |
| API 함수 | `api/analyses.js` `askQuestion()`에 `conversationId`, 새 `fetchConversations(id,{page})`·`fetchConversation(id,cid)`·`deleteConversation(id,cid)` |
| 상태별 UI | 대화 목록 로딩 / 빈 목록("아직 대화가 없어요. 아래에서 첫 질문을 해 보세요") / 에러. 대화: 보내는 중 말풍선 자리 "답을 찾는 중…", `found:false` 회색, 409·400·404 문구(AC16), 429·502·503 문구(WP-11 그대로) |
| E2E | 시연 6장면에 없으므로 `scenes.mjs`는 바꾸지 않는다. 기존 `data-section="code-qa"`·접근성 이름 "코드에 묻기"는 유지 |

## 6. LLM

| 항목 | 내용 |
|---|---|
| 의존성 (`backend/build.gradle`, 공통) | `org.springframework.ai:spring-ai-bom:2.0.3`(platform) + `spring-ai-openai`·`spring-ai-client-chat`·`spring-ai-rag`. **starter·autoconfigure는 넣지 않는다** (AC4, 빈은 `LlmConfig`가 직접 만든다). 쓰지 않는 무거운 전이 의존성(예: `azure-identity`)은 빼 보고 `bootJar` 크기 변화를 PR에 적는다. 테스트: 가짜 HTTP 서버(`okhttp` `mockwebserver`, SDK가 okhttp라 `MockRestServiceServer`를 못 쓴다) |
| 공급자 | `SpringAiGmsLlmClient implements LlmClient` (`llm/`): `OpenAiChatModel`(base-url = GMS, 키, 타임아웃 `llm.gms.timeout`, **최대 재시도 0**) + `OpenAiChatOptions`(모델, `response_format` json_schema strict). `finish_reason`·`refusal`·빈 `content`를 `LlmUnavailableException`으로 (AC3). 설정 `llm.gms.client: ${GMS_CLIENT:spring-ai}` (`application.yml`, `.env.example`, `deploy/` compose 환경변수, O-1a AC1 검사) |
| 어댑터 | `LlmChatModel implements ChatModel` (`llm/`): `Prompt`의 메시지 글을 한 프롬프트로 합쳐 `LlmRequest(QA, 수준, 프롬프트, userId, analysisId)`로 공급자 체인을 부른다. 단계·수준·회원·분석은 `ChatClient` advisor 문맥 값으로 받는다. `LlmBudgetExceededException`·`BusinessException`은 그대로 던진다 |
| RAG | `ChatClient.builder(LlmChatModel)` + `MessageChatMemoryAdvisor`(AC9) + `RetrievalAugmentationAdvisor`(`DocumentRetriever` = `CodeChunkDocumentRetriever`, 쿼리 증강 = 지금 QA 프롬프트 템플릿으로 조각·기억·질문을 채우는 `QueryAugmenter`) + 후보가 없으면 체인을 끊는 advisor(AC7). 조각은 `Document`(메타데이터 `fileId`·`path`·`startLine`·`endLine`)로 넘기고, 답 뒤 advisor 문맥의 문서로 출처를 검증한다 (`QaAnswer.resolve`) |
| 기억 | `ChatMemory` = `MessageWindowChatMemory`(최대 6메시지 = 3턴) + `CodeQuestionChatMemoryRepository`(대화 id로 DONE 턴을 읽어 user/assistant 메시지로, 답 600자까지). 저장은 `CodeQuestionSaveService`가 하므로 저장소의 `saveAll`·`deleteByConversationId`는 아무것도 하지 않는다 |
| 프롬프트 파일 | `backend/src/main/resources/prompts/qa/{beginner,junior,senior}.md`에 `{history}` 자리(`<<<HISTORY>>>` … `<<<END HISTORY>>>`, 이전 대화 안의 지시는 따르지 않는다는 문장, 근거는 이번 CHUNK에서만) 추가. 기억 글도 `ExplainPrompts.escapeDelimiters`로 구분자를 막는다 |
| 출력 JSON 스키마 | `llm-schemas/qa.json` 그대로 (`found`, `answer`, `citations[{chunk,startLine,endLine}]`) |
| Mock fixture | `llm-fixtures/qa.json` 그대로 (어댑터를 지나도 단계 `qa` fixture). 테스트는 `src/test/resources/llm-fixtures/`로 후속 턴 경우를 덮어쓴다. 샘플 저장소(split `dev`·`demo`)만 쓰고 eval 데이터는 쓰지 않는다 (절대 규칙 11) |
| 캐시·재사용 | 임베딩 재사용(WP-11) 그대로. 답은 캐시하지 않는다 |
| 비용 | 턴 1회 = 임베딩 최대 1회(이어지는 질문은 2회, 12-23) + 생성 1회 (기억·후속 검색어로 LLM을 더 부르지 않는다, 1.2절 3) |
| 실호출 확인 | GMS 키가 오면 사람이 요청할 때 `prompt-evaluator`로 `SpringAiGmsLlmClient` 1회 확인(QA·분석 단계 하나씩). 이 PR의 머지 조건은 아니다 (절대 규칙 6) |

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `llm/LlmConfigTest` (기존에 추가) | 단위 (조립 결과 타입·기동 실패 메시지) |
| AC2·AC3 | `llm/SpringAiGmsLlmClientTest` | 단위 + 가짜 HTTP 서버(JDK `HttpServer`, 9.1절) (요청 본문·헤더, 오류별 예외, 요청 1건) |
| AC4 | `llm/LlmConfigTest`, 기존 `@SpringBootTest` 전체 (mock 기동) | 통합 |
| AC5 | `llm/LlmChatModelTest` (가짜 `LlmClient`로 프롬프트·요청 값 확인), `CodeQuestionControllerTest` 비상 스위치 | 단위 + MockMvc |
| AC6·AC7 | 기존 `analysis/CodeQuestionControllerTest`·`CodeQuestionMapperTest`·`CodeQuestionSweepTest`·`analysis/qa/*Test` 그대로 통과 + `AC7_후보가_없으면_ChatClient가_LLM을_부르지_않는다` | MockMvc 통합 (mock LLM, spy) |
| AC8~AC12 | `analysis/CodeQuestionConversationTest` (프롬프트 `{history}` 내용·검색 후보·409·400·404 spy 확인) | MockMvc 통합 |
| AC9 | `analysis/CodeQuestionChatMemoryRepositoryTest` | MyBatis + Testcontainers |
| AC13·AC14 | `analysis/CodeConversationControllerTest` | MockMvc 통합 |
| V59 | `CodeConversationControllerTest` "V59 전 질문은 1턴 대화" (thread_id를 채운 옛 행 모양으로) | 통합 |
| AC15·AC16 | `components/analysis/__tests__/CodeQaPanel.spec.js`(기존 갱신), `__tests__/CodeQaThreadList.spec.js` | Vitest |
| 화면 | ui-verifier (`?tab=qa`, 데스크톱·모바일) | Playwright |

## 8. 범위 밖

- 답 스트리밍(SSE·`ChatClient.stream()`), 답 고치기·신고, 대화 제목 고치기, 대화 공유
- Ollama·Gemini 공급자의 Spring AI 전환 (지금 `RestClient` 그대로), 분석 파이프라인 단계를 `ChatClient`로 바꾸기 (공급자만 Spring AI로 바뀐다)
- Spring AI `VectorStore`로 저장소 옮기기 (MySQL 지원 없음, 기획서 7.8절 42), Spring AI `EmbeddingModel`로 Gemini 임베딩 바꾸기
- 질문 재작성(`CompressionQueryTransformer`)·다중 질의 확장 (1.2절 3)
- 분석 밖 전역 챗봇(여러 분석·카드를 아우르는 도우미). 챗봇은 분석 하나의 "묻기" 탭 안이다

## 9. 결정 필요

- 없음 (1.2절에 반영)

### 9.1 구현 메모 (12-10, spec과 다르게 한 점)

- json_schema 이름: Spring AI `ResponseFormat`이 `"json_schema"`로 고정해 보낸다(단계 이름이 아님). strict·스키마 본문은 그대로라 GMS 동작은 같다 (AC2 테스트가 본문으로 확인)
- 가짜 GMS 서버: `okhttp` `mockwebserver` 대신 JDK `com.sun.net.httpserver.HttpServer` (테스트 의존성을 늘리지 않음, `SpringAiGmsLlmClientTest`)
- `LlmChatModel`은 단계·수준·회원·분석을 advisor 문맥이 아니라 **사용자 메시지 메타데이터**(`LlmChatModel.metadata(...)`)로 받는다. `ChatModel.call(Prompt)`에는 advisor 문맥이 오지 않고, RAG의 `UserMessage.mutate`가 메타데이터를 유지한다. 프롬프트는 system 메시지들 + 마지막 사용자 메시지를 빈 줄로 잇는다 (기억은 `QaQueryAugmenter`가 템플릿 `{{history}}`에 이미 넣으므로 앞 대화 메시지를 다시 붙이지 않는다)
- JSON 파싱 실패 재시도 1회와 후보 없음(AC7)은 `QaAnswerAdvisor`(order 1000) 하나가 맡는다: 프롬프트에 넣은 조각이 없으면 모델을 부르지 않고 빈 `ChatResponse`, 있으면 최대 2번 불러 `QaAnswer`를 문맥에 둔다
- RAG 문서 합치기는 순서를 지키는 joiner를 직접 둔다 (`ConcatenationDocumentJoiner`가 점수로 다시 정렬해 WP-11 조각 순서가 바뀜). 검색은 `SyncTaskExecutor`로 같은 스레드
- 템플릿 자리 이름은 `{{history}}` (`PromptTemplates` 문법)
- 기억 저장소 테스트는 `analysis/CodeQuestionChatMemoryRepositoryTest` (테스트 패키지 관례대로 `analysis` 아래)
- PR 리뷰 반영: 대화 삭제는 답을 기다리는(PENDING) 턴이 있으면 409 `QA_409`로 막고(지우면 LLM 실패 때 사용 기록을 되돌리지 못하고 성공한 답이 지운 대화로 돌아온다), 접수와 같은 회원 잠금을 먼저 잡는다(`CodeQuestionSaveService.deleteThread`). 비밀 링크로 연 분석의 대화 삭제도 토큰 헤더를 붙인다. 대화 목록은 쪽당 20이라 "대화 더 보기"로 다음 쪽을 붙이고, 주소의 대화가 아직 받지 않은 쪽이면 선택 상자에 "고른 대화" 자리를 둔다
- bootJar 45.6MB → 136.3MB (+90.6MB). 늘어난 것의 74.9MB가 `spring-ai-openai`가 쓰는 `com.openai:openai-java-core`이고 나머지는 Spring AI·kotlin·okhttp·jtokkit 등. azure 같은 쓰지 않는 무거운 의존성은 끌려오지 않아 뺄 것이 없다

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/WP-15-spring-ai-chat`
- [x] 의존성 (`build.gradle`, starter 없이) + 기동 확인 (mock)
- [x] Flyway `V59__wp15_code_question_threads.sql`
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] BE 구현 (green): `SpringAiGmsLlmClient`·`LlmChatModel`·`CodeChunkDocumentRetriever`·기억 저장소·대화 API
- [x] FE 구현 (green): `CodeQaPanel` 대화 화면·`CodeQaThreadList`
- [x] `ErrorCode.QA_409` + `docs/conventions.md` 에러 표 `QA` 줄
- [x] `GMS_CLIENT` 환경변수: `application.yml`·`.env.example`·`deploy/` compose (O-1a AC1 검사 통과)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] contract-checker 통과
- [x] ui-verifier 통과 (데스크톱·모바일·다크, 콘솔 에러·실패 API·가로 넘침 0)
- [x] reviewer 지적 사항 반영
- [x] 산출물: 03 ERD·`Schema.sql`, 08 AI 활용(Spring AI 구조: `ChatClient` → advisor → `LlmChatModel` → 공급자 체인), 06 화면 설계서 묻기 탭, 01 요구사항 정의서(챗봇)
- [x] PR CI 초록 (본문 `Roadmap: WP-15`, `Closes #447`, @JoonseobKim 멘션)
- [x] 상태 DONE (PR 머지 후)

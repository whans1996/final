# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-10 17:57 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-15-spring-ai-chat

## 현재 기능
**WP-15 Spring AI·RAG 챗봇** — **spec APPROVED (김동환 12-10), 구현 전** (`docs/specs/WP-15-spring-ai-chat.md`, 12/11~12/12로 하루 당김, 이슈 #447, 브랜치 `feature/WP-15-spring-ai-chat`)
직전: O-1a PR #450 12/10 머지, `deploy-1211` 태그 push됨 (VM 업데이트·AC5·AC11 확인은 사람)

## 진행 상태
- [x] develop 합침(6f8bdff), spec 초안 AC1~AC16, 결정 1.2절(Spring AI 기본 + `GMS_CLIENT=rest` 되돌리기 / `code_questions.thread_id` / 현재+직전 질문 낱말 / PR 1개)
- [x] 일정 당김 반영 (승인 커밋에 함께): 로드맵 WP-15 12/11~12/12·WBS·간트·기획서 7.8절 42·O-1a spec 8절·결정로그 새 행·#447 제목/본문
- [x] 승인·커밋 `docs(WP-15): spec 승인`·push

## 바로 다음 할 일
1. (끝남) spec 승인 커밋·push
2. 새 세션 `/implement WP-15` (Opus/high): 먼저 `backend/build.gradle`에 `spring-ai-bom:2.0.3` platform + `spring-ai-openai`·`spring-ai-client-chat`·`spring-ai-rag`(starter 아님) 넣고 mock 기동 확인(AC4) → `V59__wp15_code_question_threads.sql` → `llm/SpringAiGmsLlmClientTest`(MockWebServer, AC2·AC3) → `LlmConfigTest` AC1 → `LlmChatModel`(AC5) → `CodeQuestionService`를 `ChatClient`+`RetrievalAugmentationAdvisor`로 바꾸고 기존 `CodeQuestionControllerTest` 그대로 green(AC6·AC7) → 대화 AC8~AC14 → FE `CodeQaPanel`·`CodeQaThreadList`(AC15·AC16)

## 막힌 점
없음 (GMS 키 대기: 실호출 확인만 영향, 머지 조건 아님)

## 주의
- `backend/build.gradle`·`ErrorCode`·`conventions.md`는 공통 → PR에서 @JoonseobKim 멘션. EV-3(12/15~)가 이 경로로 잰다
- Spring AI 2.0.3 OpenAI 모듈은 openai-java SDK(okhttp): `MockRestServiceServer` 못 씀, SDK 재시도 0으로
- 초대 코드 원문·비밀번호·GCP 프로젝트 ID는 저장소에 쓰지 않는다. `docs/점검/2026-12-07-…최종정리.md`는 커밋 안 함

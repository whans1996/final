# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-10 18:47 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-15-spring-ai-chat

## 현재 기능
**WP-15 Spring AI·RAG 챗봇** — 구현 끝, PR 전 점검 중 (`docs/specs/WP-15-spring-ai-chat.md` APPROVED, 이슈 #447, 브랜치 `feature/WP-15-spring-ai-chat`, 12/11~12/12)

## 진행 상태
- [x] AC1~AC4 Spring AI GMS 클라이언트 (`llm/SpringAiGmsLlmClient`, `GMS_CLIENT` spring-ai|rest)
- [x] AC5~AC7 `LlmChatModel` + `qaChatClient`(기억 → RAG → `QaAnswerAdvisor`), WP-11 테스트 그대로 green
- [x] AC8~AC14 V59 `thread_id`·대화 접수 검사·대화 API (커밋 101dcd8, push됨)
- [x] AC15·AC16 FE 대화 화면 `CodeQaPanel.vue`·`CodeQaThreadList.vue`·`?conversation=` (1c92966)
- [x] 문서: spec 9.1 구현 메모·체크리스트, conventions QA_409, 산출물 01·03·06·08·Schema.sql (712b760)
- [ ] contract-checker·reviewer (돌리는 중) → 지적 반영
- [ ] ui-verifier: 8080에 떠 있는 BE가 이전 코드라 다시 띄워야 함 (사람에게 요청)
- [ ] `/pr-review` → PR (`Roadmap: WP-15`, `Closes #447`, @JoonseobKim) → CI·Codex COMPLETE (머지는 사람)

## 바로 다음 할 일
1. reviewer·contract-checker 지적 반영 (모두 확인, 반드시 수정은 고침)
2. BE를 현재 브랜치로 다시 띄운 뒤(`cd backend && ./gradlew bootRun --args='--spring.profiles.active=local'`) ui-verifier로 `/analyses/<완료 분석 id>?tab=qa` 데스크톱·모바일
3. `/pr-review` 10단계 완료 표시(로드맵·WBS·간트 WP-15 행) 후 PR

## 막힌 점
- :8080 BE 프로세스를 끄는 것이 자동 모드에서 막혀 화면 점검 대기

## 주의
- bootJar 45.6MB → 136.3MB (+90.6MB, 그중 `openai-java-core` 74.9MB, 뺄 수 없음) → PR 본문에 적기
- `backend/build.gradle`·`ErrorCode`(QA_409)·`deploy/compose.yml`·`docs/conventions.md` 공통 → PR에서 @JoonseobKim 멘션
- `docs/점검/2026-12-07-…최종정리.md`는 커밋 안 함

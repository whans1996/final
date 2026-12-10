# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-10 09:29 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-15-spring-ai-chat

## 현재 기능
**WP-15 Spring AI·RAG 챗봇** (12-10 강사 필수 조건, 12/12~12/13, 브랜치 `feature/WP-15-spring-ai-chat`, 이슈 #447) — 로드맵·기획서 7.4b·7.8절 42·결정로그·WBS·간트·WP-11 spec 범위 밖 주석 반영 커밋. spec 없음
병행: **O-1a 시험 배포** (12/10~12/11, 브랜치 `feature/O-1a-deploy`, spec 없음) — 사람이 GCP·DuckDNS·봇 토큰 준비 중 (절차는 `deploy/README.md` 1~6절)

## 진행 상태
- [x] Spring AI 호환 확인 (12-10 Maven Central): **2.0.3** = Boot 4.1.3·Framework 7.0.11 기준 ✅ (우리 Boot 4.1.2), 2.1.0 = Boot 4.2 ❌. 벡터 저장소에 MySQL 없음(MariaDB만)
- [x] WP-15 로드맵 행·문서 반영 (이 브랜치 첫 커밋), 이슈 #447
- [ ] `/spec WP-15`
- [ ] O-1a spec·배포 (사람 준비 끝나면)

## 바로 다음 할 일
1. `/spec WP-15` (Opus/high): 안 = ① `SpringAiLlmClient implements LlmClient`(`backend/src/main/java/com/vibenote/llm/`, `ChatClient` + OpenAI 모듈로 GMS `/chat/completions`, `GuardedLlmClient`·`UsageLoggingLlmClient`·`FallbackLlmClient`·`LlmBudget` 유지, mock 프로필 그대로) ② WP-11 K2 검색을 `DocumentRetriever`로 감싼 `RetrievalAugmentationAdvisor`(MySQL 임베딩 그대로, `파일:줄` 출처 필수) ③ 묻기를 대화형으로(대화 스레드 테이블 + `ChatMemory`, 하루 한도 유지). 근거 `docs/기획서.md` 7.8절 42, `docs/specs/WP-11-qa-search.md`
2. O-1a: 사람 준비 결과를 받으면 `git switch feature/O-1a-deploy && git merge origin/develop` → `/spec O-1a` (#340·#391·#446·#443 실측, 첫 기동 순서는 "운영자 코드 1개 → 가입 → 승격 → 참가자 코드", 80·443은 인증서 때문에 처음부터 연다)

## 막힌 점
없음

## 주의
- WP-15는 `backend/build.gradle`(공통) 변경 → PR에서 @JoonseobKim 멘션. EV-3(12/15~)가 이 경로로 잰다
- 이 브랜치 upstream은 없음: push는 `git push -u origin feature/WP-15-spring-ai-chat`
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다 (미추적)

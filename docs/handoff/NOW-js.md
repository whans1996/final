# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 21:26 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-seed-cards

## 현재 기능

**WP-7b 마지막 PR** (`feature/WP-7b-seed-cards`) — ✅ 2.7 AC37 끝 → 다음 2.6 AC32·AC33 · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] · #426·#424 머지됨 (12-07)

## 진행
- ✅ AC37 기반 (1cd65d3): 카테고리 15종(html·css·jpa), 별칭, 관리자 정규식·스키마·프롬프트 3종·NCS 기본 연결·카탈로그 거르기·예제 언어 html·css·DS-01 새 출처 2곳(Spring Data JPA·Axios)·openapi.json
- ✅ AC37 카드 20장 (24ad752): html·css·jpa 5장씩·javascript/axios 5장, 작성 에이전트 4 → 다른 검수 에이전트 4가 20장 모두 고침(spec 9절 "2.7 묶음"), seed-check --be 오류 0, SeedConceptsTest 220장 green, DS-05·09-데이터셋·기획서·02·03·06 갱신
- push 진행 중 (pre-push 전체 검증). PR은 아직 안 엶 (AC32·AC33까지 한 PR)

## 바로 다음 할 일
1. push 결과 확인 (실패면 `.harness/logs/verify-*.log` 마지막 파일)
2. 2.6 AC32·AC33 내 말로 설명하기: spec 2.6 표·3절 "내 말로 설명하기"·4절 DB·6절 LLM 읽기 → `node scripts/next-migration.mjs`로 V 번호 → `self_explanations` 테이블, `LlmStage.SELF_EXPLAIN`·`llm-schemas/self_explain.json`·`prompts/self_explain/*.md`·mock fixture, `concept/SelfExplanationReviewer`, `POST /api/concepts/{id}/self-explanations`·`GET|DELETE /api/self-explanations/{id}`, `AiLimitKind.SELF_EXPLANATION`(`ai-limits.self-explanation: 20`, 시연 100, `CONCEPT_004`), 기동 때 PENDING→FAILED. 테스트 `concept/SelfExplanationTest#WP7_AC32_*`·`AC33`, `AiUsageControllerTest` 네 번째 항목. FE 카드 상세·오늘 복습 "내 말로 설명하기"(2초 폴링, suggestedGrade 강조)
3. 그다음 `/pr-review` → PR 본문 `Roadmap: WP-7b`·`Closes #412`·spec DONE·@whans1996 멘션(프롬프트·시드 카드·LLM 단계 = A 영역)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
- AC32 프롬프트는 내 글을 데이터 구획으로 넣고 그 안의 지시를 따르지 않는다(#115). 실제 LLM 호출 금지(mock만)
- 레인 `final-v1` detached

# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 21:20 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-seed-cards

## 현재 기능

**WP-7b 마지막 PR** (`feature/WP-7b-seed-cards`) — 2.7 AC37 새 카드 20장 → 2.6 AC32·AC33 · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] · #426·#424 머지됨 (12-07)

## 진행
- ✅ AC37 기반 (1cd65d3): 카테고리 15종, 별칭, 관리자 정규식·스키마·프롬프트 3종·NCS 기본 연결·카탈로그 거르기·예제 언어 html·css·DS-01 새 출처 2곳·openapi.json
- 미커밋: 카드 20장 `data/seed/concepts/{html,css,jpa}/*.md`·`javascript/axios-*.md`(작성 에이전트 4개, seed-check 오류 0) + `seed-build` 생성본 3개(220장), `SeedConceptsTest.K3d_AC1_WP7_AC37_…`(220장), spec 9절 "2.7 묶음 AC37", 기획서·02·03·06 "15종", DS-05·09-데이터셋(220행·출처 2곳·이력 행)
- 🟡 쓴 에이전트와 다른 검수 에이전트 4개가 reference 원문 대조 검수 중(카드 파일 직접 고침), `seed-check --be` 백그라운드 실행 중

## 바로 다음 할 일
1. 검수 결과 받으면 `node scripts/seed-build.mjs` → `node scripts/seed-check.mjs --be` 오류 0 → `cd backend && ./gradlew test --tests "*SeedConceptsTest"`
2. 검수 결과 요약을 spec 9절 "2.7 묶음 AC37" 마지막 줄에 적고 커밋 `feat(WP-7b): AC37 새 시드 카드 20장 (html·css·jpa·axios)`
3. 그다음 2.6 AC32·AC33 내 말로 설명하기 (`POST /api/concepts/{id}/self-explanations`, `SelfExplanationReviewer`, stage `SELF_EXPLAIN`, `CONCEPT_004`) → 마지막 PR `Roadmap: WP-7b`·`Closes #412`·spec DONE

## 막힌 점 / 결정 필요
- 없음

## 주의
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
- 프롬프트·시드 카드(CODEOWNERS A 영역)를 바꿨으니 PR에서 @whans1996 멘션, "공통 코드 변경"에 적는다
- 레인 `final-v1` detached

# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 10:31 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3d-seed-batch2

## 현재 기능

**K-3d 시드 2차 (200장 + MySQL 저장본 대조 + Gemini 판정 이번만)** · 브랜치 `feature/K-3d-seed-batch2` · spec `docs/specs/K-3d-seed-batch2.md` **APPROVED** (12-03) · 로드맵 K-3d 12/03~12/04 · Opus/high

## 진행
- ✅ AC3·AC5·AC6 코드 `0ce6ebf`, 원고 200장 `9c458d5` (seed-check ①② 0, seedExampleTest·SeedConceptsTest K3d_AC1·NcsUnitSeedTest 통과)
- ✅ MySQL 저장본 14페이지: 12-03 사용자 지시로 Claude가 curl 기본 UA로 저장 (`.harness/seed-source/saved/`, spec 9절·결정로그 12-03 새 행, 미커밋)
- ✅ 사용자가 Gemini 판정 실행 승인 (12-03, "이번에만")
- 🟡 push 미완: `node scripts/verify.mjs be fe harness seed` 백그라운드 실행 중 (통과하면 verified.json 캐시로 `git push`)

## 바로 다음 할 일
1. verify 통과 → spec·결정로그·NOW 커밋 → `git push`
2. `cd backend && ./gradlew seedSource --console=plain -Pjudge=none -Pcards=<database 14장>` → open.via=saved·chars 확인
3. prompt-evaluator: 보정 `-Pjudge=gemini -Pcards=java/record,web/response-entity,spring/async,vue/reactivity,typescript/unknown-never -Pforce` → 일치율(70%·판정 실패 2장 기준) → `git restore data/seed/source-check.json` → 시범 5장(10달러 넘으면 멈춤) → `-Pcards=$(cat .harness/k3d/targets.txt)` 110장 → A 1회 수정 → 고친 카드만 2회차 → 부록 C·09·08

## 막힌 점 / 결정 필요
- 없음

## 주의
- 확신 낮은 문장: junit5 생명주기 정의, dispatcher-servlet 하위 절 이름, testcontainers datasource, dns A·CNAME(reference MDN 한계)
- SeedConceptsTest·R__seed_*.sql 공통 → PR에 @JoonseobKim. 김준섭 PR #331(E-3, prompteval A 영역) 리뷰 요청 있음
- 스크립트는 Write 도구로 scratchpad에 (bash heredoc 안 `\`·백틱 깨짐)

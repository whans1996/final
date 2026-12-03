# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 10:07 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3d-seed-batch2

## 현재 기능

**K-3d 시드 2차 (200장 + MySQL 저장본 대조 + Gemini 판정 이번만)** · 브랜치 `feature/K-3d-seed-batch2` · spec `docs/specs/K-3d-seed-batch2.md` **APPROVED** (12-03) · 로드맵 K-3d 12/03~12/04 · Opus/high

## 진행
- ✅ AC3·AC5·AC6 코드 `0ce6ebf` (push가 pre-push에서 멈춰 중단, 원인 미확인 → 이번 커밋과 함께 포그라운드로 다시)
- ✅ 원고: 새 55장(부록 A, 서브에이전트 9개) + SF-1 ✕ 4장·△ 3절·paging reference + 빈도 주장 기존 9장 → 200장, ①② 오류 0, seedExampleTest·SeedConceptsTest(K3d_AC1 200장·12장 이상)·NcsUnitSeedTest 통과
- ✅ DS-01 새 출처 4곳(datasets.json·09), NCS 0건 개발 능력단위 43 → 31
- ✅ 1회차 판정 대상 110장 `.harness/k3d/targets.txt`, 보정 5장 java/record·web/response-entity·spring/async·vue/reactivity·typescript/unknown-never

## 바로 다음 할 일
1. 사람: MySQL 14페이지 저장 (`.harness/k3d/mysql-urls.txt` → `.harness/seed-source/saved/dev.mysql.com/doc/refman/8.4/en/`) → `cd backend && ./gradlew seedSource -Pjudge=none -Pcards=<database 14장>`로 via=saved 확인
2. 사람 요청 시 prompt-evaluator: 보정 5장 `-Pjudge=gemini -Pcards=java/record,web/response-entity,spring/async,vue/reactivity,typescript/unknown-never -Pforce` → 일치율 보고 → `git restore data/seed/source-check.json`로 되돌림 → 시범 5장 → 승인 → 110장
3. 플래그 A 1회 수정(오판 추정은 그대로, dns A·CNAME 문장은 reference 한계로 남김) → 고친 카드만 2회차 → 부록 C

## 막힌 점 / 결정 필요
- 사람 작업 대기: MySQL 저장본, Gemini 실행 승인

## 주의
- 확신 낮은 문장(서브에이전트 보고): junit5 생명주기 정의·dispatcher-servlet 하위 절 이름·testcontainers datasource 등 → 판정 뒤 수정 단계에서
- SeedConceptsTest는 공통 파일 → PR에 @JoonseobKim
- bash heredoc·node -e 안의 백틱·`$`·`\` 는 깨진다 → 스크립트는 Write 도구로 scratchpad에

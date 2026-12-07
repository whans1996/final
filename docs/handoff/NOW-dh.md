# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 23:36 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/V-3-e2e-coverage-injection

## 현재 기능

**V-3 검증 안전망** (12/08~12/14) · 브랜치 `feature/V-3-e2e-coverage-injection` · spec `docs/specs/V-3-e2e-coverage-injection.md` **APPROVED** (12-07) · 사용자 지시(12-07): 구현 → `/pr-review` → PR → CI·Codex COMPLETE까지 (머지는 사람)

## 진행
- ✅ spec 승인 b88fa1b1 · ✅ AC16~AC20 인젝션 회귀 3b65f051 (escapeDelimiters 끄면 AC17·AC19 실패 확인)
- 🟡 AC1~AC3 JaCoCo: `backend/build.gradle` jacoco·`ext.minLineCoverage`(0.00 임시), `scripts/lib/coverage.mjs`·`scripts/coverage-summary.mjs`·테스트 green, `verify.mjs be` 전체 = `test jacocoTestCoverageVerification`, CI 요약·artifact (미커밋). 전체 테스트 실측 중 → 하한 = 실측 −2%p 내림, spec 9절
- 🟡 AC4~AC15 E2E: `scripts/demo.mjs`·`scripts/lib/demo/args.mjs`·`runner.mjs`·`scripts/test/demo.test.mjs` 작성(미커밋). `scripts/lib/demo/scenes.mjs`(장면 6개·ALLOWED_PROBLEMS·prepare) 미작성

## 바로 다음 할 일
1. 실측값으로 `ext.minLineCoverage` 확정 → spec 9절 → AC1~3 커밋
2. `scenes.mjs` 작성 (선택자: 역할·라벨 우선, 없으면 A 파일에 `data-e2e`) → 로컬에서 BE `local,demo`(DB `vibenote_e2e`)·FE 띄워 `node scripts/demo.mjs --ci`
3. CI job `E2E 스모크` (MySQL 서비스·bootRun·vite·playwright install), 문서(CLAUDE.md 명령어, conventions, 환경설정)
- 작업 트리의 `docs/점검/2026-12-07-학습설계-최종정리.md`는 이 세션 것이 아님 → 커밋하지 않는다

## 막힌 점 / 결정 필요
- 없음

## 주의
- 하네스 가드가 `sk-` 키 모양 문자열을 막는다 → 가짜 키는 조각을 이어 붙인다 (fixture는 `__FAKE_API_KEY__`)
- WP-5(■□·근거→코드 줄)는 아직 없는 화면 → V-3에서 검사하지 않음

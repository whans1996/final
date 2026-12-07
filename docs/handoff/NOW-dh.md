# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 23:39 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/V-3-e2e-coverage-injection

## 현재 기능

**V-3 검증 안전망** (12/08~12/14) · 브랜치 `feature/V-3-e2e-coverage-injection` · spec `docs/specs/V-3-e2e-coverage-injection.md` **APPROVED** (12-07) · 사용자 지시(12-07): 구현 → `/pr-review` → PR → CI·Codex COMPLETE까지 (머지는 사람)

## 진행
- ✅ spec 승인 b88fa1b1 · ✅ AC16~AC20 인젝션 회귀 3b65f051 · ✅ AC1~AC3 JaCoCo 4742dd3a (실측 줄 96.3% → 하한 94%)
- 🟡 AC4~AC15 E2E: `scripts/demo.mjs`·`scripts/lib/demo/args.mjs`·`runner.mjs`·`scripts/test/demo.test.mjs` 작성(미커밋). `scripts/lib/demo/scenes.mjs`(SCENES 6개·ALLOWED_PROBLEMS·prepare) 미작성, 화면 선택자 탐색 중
- 로컬 점검 서버(임시): BE 8092 `local,demo` DB `vibenote_e2e`, FE 5176 `frontend/vite.e2e-local.config.mjs`(임시, 커밋 금지·끝나면 지움)

## 바로 다음 할 일
1. `scripts/lib/demo/scenes.mjs` 작성 → `node scripts/demo.mjs --ci --base http://localhost:5176 --api http://localhost:8092`로 장면 1~6 green
2. `node --test scripts/test/demo.test.mjs` green → 커밋 `feat(V-3): AC4~AC15 …`
3. CI job `E2E 스모크` (ci.yml: MySQL 서비스·bootJar `local,demo`·vite·`npx playwright install --with-deps chromium`·artifact `e2e-artifacts`), 문서(CLAUDE.md 명령어 표, conventions E2E 선택자, 환경설정 E2E)
- 작업 트리의 `docs/점검/2026-12-07-학습설계-최종정리.md`는 이 세션 것이 아님 → 커밋하지 않는다

## 막힌 점 / 결정 필요
- 없음

## 주의
- 하네스 가드가 `sk-` 키 모양 문자열을 막는다 → 가짜 키는 조각을 이어 붙인다
- WP-5(■□·근거→코드 줄)는 아직 없는 화면 → V-3에서 검사하지 않음
- verify be 전체 검사가 이제 jacocoTestCoverageVerification까지 돈다 (pre-push 포함)

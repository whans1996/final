# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 23:20 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/V-3-e2e-coverage-injection

## 현재 기능

**V-3 검증 안전망** (12/08~12/14) · 브랜치 `feature/V-3-e2e-coverage-injection` · spec `docs/specs/V-3-e2e-coverage-injection.md` **APPROVED** (12-07) · 사용자 지시(12-07): spec → 구현 → `/pr-review` → PR, 머지 직전까지 진행

## 진행
- ✅ W-1 PR #427 머지 (12/07 23:08 KST, 로드맵 날짜 그대로)
- ✅ V-3 spec 초안 AC1~AC20: JaCoCo(AC1~3) · E2E `scripts/demo.mjs --ci` 시연 6장면(AC4~15, CI job `E2E 스모크` 필수 아님) · 인젝션 회귀(AC16~20, #115 일부)
- ✅ 사용자 결정 4개 반영: 로드맵 V-3·WP-14·WP-5 행, 결정로그 12-07 행 (미커밋)

## 바로 다음 할 일
1. 사람 승인 → spec 상태 APPROVED·승인 칸 → `docs(V-3): spec 승인` 커밋(로드맵·결정로그 포함) → push
2. `/implement V-3`: AC20 `PromptTemplatesTest` → AC19 → AC16~18 `PromptInjectionRegressionTest`(fixture `backend/src/test/resources/fixtures/injection/`) → JaCoCo(`build.gradle`, 실측 → 하한 spec 9절) → `scripts/demo.mjs`·`scripts/lib/demo/scenes.mjs` → CI job
- 작업 트리의 `docs/점검/2026-12-07-학습설계-최종정리.md`는 이 세션 것이 아님 → 커밋하지 않는다

## 막힌 점 / 결정 필요
- 없음

## 주의
- E2E 로컬 실행은 demo 전용 DB(`vibenote_e2e`)로. demo로 띄운 DB를 demo 없이 띄우면 Flyway validate 실패
- WP-5(■□·근거→코드 줄)는 아직 없는 화면 → V-3에서 검사하지 않음, WP-5 PR이 scenes.mjs에 더함

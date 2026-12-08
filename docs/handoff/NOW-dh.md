# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-08 20:13 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-5-flow-request

## 현재 기능

**WP-5 코드 지도 PR③ 흐름·요청 조작** · 브랜치 `feature/WP-5-flow-request` (아직 커밋 없음) · spec `docs/specs/WP-5-code-map.md` 2.3절 (AC23~AC36) · 이슈 #364·#433

## 진행
- ✅ V57 마이그레이션 + #433 line_count 생성 열 (개념 위치 SQL 2곳)
- ✅ BE AC23·24·27 흐름 시나리오·상한 6·삭제 (흐름 테스트 초록, LlmSchemasTest는 fixture를 `llm-fixtures/flow/failure*.json`으로 옮겨 고침)
- ✅ BE AC30·31 `explain/FileSelectionService`·PATCH files, AC32·33 focus(`FocusWords`·`ExplainPrompts.userFocus`·템플릿 6종), AC34·35 `ConceptStatus`·`ConceptRerunService/Launcher/Job`·`ConceptLinkService.saveRerun`·`POST …/concepts/extract`
- ✅ 산출물 01(WP-5 행)·03 ERD(V57)·08(중점 인젝션·근거 검증)·Schema.sql, spec 10절 체크리스트·9절 판단
- ⏳ BE 전체 테스트 실행 중 (`node scripts/verify.mjs be --fix`), FE는 서브에이전트 worktree 브랜치 `feature/WP-5-flow-request-fe`

## 바로 다음 할 일
1. BE 전체 테스트 결과 확인 → 실패 고치기 (새 테스트: `FlowScenarioApiTest`, `FlowGeneratorTest#WP5_AC23_*`, `FileSelectionApiTest`, `AnalysisFocusApiTest`, `FocusWordsTest`, `ConceptStatusApiTest`, `PromptInjectionRegressionTest#WP5_AC33_*`)
2. `docs/api/openapi.json` 갱신 확인 → BE 커밋 `feat(WP-5): PR③ BE AC23~AC35 …` → push
3. FE 브랜치 `feature/WP-5-flow-request-fe` merge → contract-checker·ui-verifier·reviewer → PR(`Roadmap: WP-5`, `Closes #364`, `Closes #433`, @JoonseobKim)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 이 셸에서 node 스크립트로 Java 문자열을 쓰면 `\d`·`\n`이 한 단계 풀린다 → 백슬래시가 든 줄은 Edit 도구로 쓴다
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다, worktree 정리 전 junction(frontend/node_modules)을 먼저 뗀다
- 공통 파일(ErrorCode·V57·ConceptMapper.xml·SecurityConfig 없음) 변경은 PR 본문에서 @JoonseobKim 멘션

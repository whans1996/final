# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 12:02 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-26b-ts-react-structure

## 현재 기능

**F-26b ① TS·React 구조** · spec `docs/specs/F-26b-ts-react-structure.md` APPROVED · 브랜치 `feature/F-26b-ts-react-structure` · 로드맵 12/02~12/08 · `/implement` 진행 중 (AC 14개 중 12개 완료)

## 진행
- ✅ AC1~AC7·AC12·AC14 (커밋 43d7b5f·20d965c 등), 하네스 seed 영역 분리 (41b804f)
- ✅ AC8~AC10 (BE 1768개 통과, openapi.json 갱신). spec 5.5·8절에 구현 세부 반영
  - AC8 `ApiDetector.scan` 선별 우선 정렬·`fileSelected`, `ExplainPrompts.overviewInput` 경로를 index에서, `AnalysisPipeline.explain` → `findApiAndFlowFiles`
  - AC9 `FlowGenerator.call` → `findApiAndFlowFiles`, `create`는 단계 fileId를 선별 파일에만. `EvalPipeline.apiAndFlowFiles` helper
  - AC10 `StructureService.analyze(analyzer, files, apiFiles, apis, budget)`, `HttpLinker.outsideSelection` → `NOT_SELECTED`

## 바로 다음 할 일
1. push 확인 후 `git merge origin/develop` (SF-1 #298 등 20커밋)
2. AC11(#156): `ExplainPrompts.overviewInput` 파일 목록 줄 선별 ` *`, `prompts/overview/{beginner,junior,senior}.md` readingOrder 지시, `OverviewExplainer` 버린 개수 INFO. 테스트 `ExplainPromptsTest#F26b_AC11_*`, `OverviewExplainerTest#F26b_AC11_*`
3. AC13 FE `AnalysisOverviewTab.vue` `fileSelected === false` → "설명 대상 아님", `analyses.js` JSDoc, `AnalysisOverviewTab.spec.js`
4. openapi.json(OpenApiExportTest), contract-checker, ui-verifier, `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- PR 본문: 공통 파일 `backend/build.gradle`·`.github/workflows/ci.yml`·`CLAUDE.md` 변경 → @JoonseobKim 멘션, 하네스 변경 섞임 명시, `Closes #283`·`Closes #156`
- Bash heredoc의 python `\\n`이 실제 줄바꿈으로 들어갔다: Java 문자열에 `\n` 넣을 땐 Edit 도구 사용

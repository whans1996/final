# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 12:15 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-26b-ts-react-structure

## 현재 기능

**F-26b ① TS·React 구조** · spec `docs/specs/F-26b-ts-react-structure.md` APPROVED · 브랜치 `feature/F-26b-ts-react-structure` · 로드맵 12/02~12/08 · `/implement` 진행 중 (AC 14개 중 13개 완료, 남은 것 AC13 FE)

## 진행
- ✅ AC1~AC7·AC12·AC14 (커밋 43d7b5f·20d965c 등), 하네스 seed 영역 분리 (41b804f)
- ✅ AC8~AC10 (028c7f0, BE 1768개 통과, openapi.json 갱신). spec 5.5·8절에 구현 세부 반영
- ✅ AC11 #156: 파일 목록 선별 줄 ` *`(`ExplainPrompts.SELECTED_MARK`), 개요 프롬프트 3종 지시, `OverviewExplainer` 버린 개수 INFO. develop 20커밋 병합(504f20e)
  - AC8 `ApiDetector.scan` 선별 우선 정렬·`fileSelected`, `ExplainPrompts.overviewInput` 경로를 index에서, `AnalysisPipeline.explain` → `findApiAndFlowFiles`
  - AC9 `FlowGenerator.call` → `findApiAndFlowFiles`, `create`는 단계 fileId를 선별 파일에만. `EvalPipeline.apiAndFlowFiles` helper
  - AC10 `StructureService.analyze(analyzer, files, apiFiles, apis, budget)`, `HttpLinker.outsideSelection` → `NOT_SELECTED`

## 바로 다음 할 일
1. AC13 FE: `frontend/src/components/analysis/AnalysisOverviewTab.vue` API 표 링크 칸 `api.fileSelected === false` → "설명 대상 아님"(`text-muted`, 링크 없음). `src/api/analyses.js` JSDoc overview.apis에 `fileSelected?: boolean|null`. 테스트 `AnalysisOverviewTab.spec.js` AC13 (false·true·없음)
2. contract-checker, ui-verifier(개요 탭 데스크톱·모바일), DS-09 v1 ZIP 수동(AC7), #121 본문 남은 6개로, 산출물 09·08 메모, `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- PR 본문: 공통 파일 `backend/build.gradle`·`.github/workflows/ci.yml`·`CLAUDE.md` 변경 → @JoonseobKim 멘션, 하네스 변경 섞임 명시, `Closes #283`·`Closes #156`
- Bash heredoc의 python `\\n`이 실제 줄바꿈으로 들어갔다: Java 문자열에 `\n` 넣을 땐 Edit 도구 사용

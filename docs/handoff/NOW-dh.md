# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 11:41 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-26b-ts-react-structure

## 현재 기능

**F-26b ① TS·React 구조** · spec `docs/specs/F-26b-ts-react-structure.md` APPROVED · 브랜치 `feature/F-26b-ts-react-structure` · 로드맵 12/02~12/08 · `/implement` 진행 중 (AC 14개 중 9개 완료)

## 진행
- ✅ AC1~AC5·AC12·AC14 (7007d03·d60f4d9·43d7b5f): TS·JSX 토크나이저(`JsTokenizer.Mode`), TS 모듈 해석(`JsImport.typeOnly`), `TsTypeEraser`, `StructureAnalyzer.JS_EXTENSIONS`
- ✅ AC6·AC7 (20d965c): `ImportanceRanker.weight()`(tsx·jsx 6, 요청 경로 하한 8), `ENTRY_PATH` React, `FileSelector.isRequestPath`. 테스트 `pipeline/ImportanceRankerTsTest` 5개
- ✅ 하네스 (41b804f, 사용자 결정으로 이 PR에 포함): 시드 예제 검사 → `seed` 영역·`seedExampleTest` 태스크. 결정로그 12-01, 기획서 7.7 H-17
- 느림 원인: 같은 시간 게임 클라이언트·안티치트·Webex·Chrome이 CPU 90% (사용자에게 보고). 힙은 원인 아님

## 바로 다음 할 일
1. AC8 개요 API 인덱스 전체 탐지: `AnalysisMapper.findApiAndFlowFiles`(XML: selected=TRUE OR layer IN controller·service·mapper, content 포함, id순) 추가 → `AnalysisPipeline.explain`에서 `ApiDetector.detect(files)` 대신 선별 먼저·선별 밖 다음 순서로 탐지, `ApiEndpoint`에 `Boolean fileSelected`(@Schema nullable) 추가, `ExplainPrompts.overviewInput` API 줄 경로를 인덱스 경로표로. 테스트 `AnalysisPipelineTest#AC8_*`, `ExplainPromptsTest#AC8_*`
2. AC9 `FlowGenerator.call`·평가 러너(`prompteval/EvalPipeline`) 흐름 입력을 `findApiAndFlowFiles`로. AC10 `StructureService.analyze`가 같은 목록으로 `ApiDetector.scan`, `HttpLinker`는 API fileId가 노드에 없으면 `HTTP_CALL`·`NOT_SELECTED`
3. AC11 #156: 파일 목록 줄 선별 ` *`, `prompts/overview/*.md` 3종 readingOrder 지시, `OverviewExplainer` 버린 개수 INFO 로그. AC13 FE `AnalysisOverviewTab.vue` `fileSelected === false` → "설명 대상 아님" + `analyses.js` JSDoc
4. openapi.json 갱신(OpenApiExportTest), contract-checker, ui-verifier, DS-09 AC7 수동, #121 본문 정리, `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- PR 본문: 공통 파일 `backend/build.gradle`·`.github/workflows/ci.yml`·`CLAUDE.md` 변경 → @JoonseobKim 멘션, 하네스 변경 섞임 명시, `Closes #283`·`Closes #156`
- 미확인 HTTP 연결의 detail은 원문 발췌라 TS면 타입이 보인다 (의도)
- 검증이 느리면 다른 프로그램 CPU 사용부터 확인 (typeperf `\Process(*)\% Processor Time`)

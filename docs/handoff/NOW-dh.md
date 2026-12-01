# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 12:18 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-26b-ts-react-structure

## 현재 기능

**F-26b ① TS·React 구조** · spec `docs/specs/F-26b-ts-react-structure.md` APPROVED · 브랜치 `feature/F-26b-ts-react-structure` · 로드맵 12/02~12/08 · `/implement` 진행 중 (AC 14개 모두 green, 마무리 검증 단계)

## 진행
- ✅ AC1~AC7·AC12·AC14 (커밋 43d7b5f·20d965c 등), 하네스 seed 영역 분리 (41b804f)
- ✅ AC8~AC10 (028c7f0, BE 1768개 통과, openapi.json 갱신). spec 5.5·8절에 구현 세부 반영
- ✅ AC11 #156: 파일 목록 선별 줄 ` *`(`ExplainPrompts.SELECTED_MARK`), 개요 프롬프트 3종 지시, `OverviewExplainer` 버린 개수 INFO (8ef1fa8). develop 20커밋 병합(504f20e)
- ✅ AC13 FE: `AnalysisOverviewTab.vue` `fileSelected === false` → "설명 대상 아님", `analyses.js` JSDoc. FE 검증 통과
  - AC8 `ApiDetector.scan` 선별 우선 정렬·`fileSelected`, `ExplainPrompts.overviewInput` 경로를 index에서, `AnalysisPipeline.explain` → `findApiAndFlowFiles`
  - AC9 `FlowGenerator.call` → `findApiAndFlowFiles`, `create`는 단계 fileId를 선별 파일에만. `EvalPipeline.apiAndFlowFiles` helper
  - AC10 `StructureService.analyze(analyzer, files, apiFiles, apis, budget)`, `HttpLinker.outsideSelection` → `NOT_SELECTED`

## 바로 다음 할 일
1. contract-checker(F-26b, `ApiEndpoint.fileSelected` ↔ `analyses.js`), BE·FE 띄우고 ui-verifier(SC-07 개요 탭 데스크톱·모바일)
2. DS-09 v1 ZIP 수동 확인(AC7, 사람) → PR 본문. #121 본문을 spec 9절의 남은 6개로 고침
3. 산출물: `docs/산출물/09-데이터셋.md` DS-09 AC6 메모, `08-외부API-생성형AI-활용.md` 지원 범위에 TS·React 구조
4. `/pr-review` (새 세션 권장)

## 막힌 점 / 결정 필요
- 없음

## 주의
- PR 본문: 공통 파일 `backend/build.gradle`·`.github/workflows/ci.yml`·`CLAUDE.md` 변경 → @JoonseobKim 멘션, 하네스 변경 섞임 명시, `Closes #283`·`Closes #156`
- Bash heredoc의 python `\\n`이 실제 줄바꿈으로 들어갔다: Java 문자열에 `\n` 넣을 땐 Edit 도구 사용

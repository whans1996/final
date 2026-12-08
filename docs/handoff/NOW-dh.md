# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-08 10:27 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-5-code-map

## 현재 기능

**WP-5 코드 지도** · 브랜치 `feature/WP-5-code-map` · spec `docs/specs/WP-5-code-map.md` **APPROVED (12-08)** · 이슈 #364 · PR① 시연 화면(AC1~AC14) 진행 중

## 진행
- ✅ e241146 AC1·AC2 BE 흐름 단계 줄 범위·근거 등급 (`SymbolLocator`·`FlowEvidenceGrader`, 공용 fixture `backend/src/test/resources/symbols/`)
- ✅ 418190a AC3·AC4 BE 개념 위치 `ConceptLocationGrader`(B `ConceptMapper.xml`·`ConceptAppearanceResponse`도), 구조 노드 `summary`·`tags`, 간선 `grade`
- ✅ d6656b9 AC5~AC7 FE: 상세 탭 BaseTabs·'코드 지도', 흐름 겹치기(`utils/structureGraph.js flowOverlay`, `?flow=`), 노드 패널 요약·■ 코드로 확인
- ✅ 3194a42 AC8~AC10 FE: `GradeMark`·`utils/flowEvidence.js`, 재생 BE 범위, 줄 이동(`selectFile(fileId, lines)`), CodeViewer 왼쪽 줄·포커스
- ⏳ AC11 다음 행동 · AC12 용어 · AC13 큰 파일 · AC14 scenes.mjs

## 바로 다음 할 일
1. AC11: 새 `components/analysis/AnalysisNextAction.vue` (DONE 흐름 0개 → "실행 흐름 하나 만들기 →" ?tab=flows, 퀴즈 READY·미제출 → "확인 퀴즈 풀기 →" ?tab=quiz, 그 밖 "/review" "오늘 복습하기 →", 남의 분석 "코드 지도 보기 →"), `AnalysisDetailView.vue` "분석이 끝났습니다" 아래. 테스트 `AnalysisNextAction.spec.js`
2. AC12: "인덱스·선별·GMS" 문구 바꾸기(`utils/analysisStatus.js`, `views/Analysis*`, `components/analysis/*`) + "어떻게 골랐나요?" BaseDisclosure + `src/__tests__/jargon.spec.js`
3. AC13: `CodeViewer`·`replay/ShikiCode` 3,000줄 자르기·±1,500 창, 1,501~3,000줄 평문
4. AC14: `scripts/lib/demo/scenes.mjs` 장면 3 `[data-e2e="grade-mark"]`, 장면 4 lines 형광펜, 코드 지도 `[data-e2e="flow-overlay"]`→`[data-e2e="step-badge"]`. `node --test scripts/test/demo*.test.mjs`, `node scripts/demo.mjs --ci`
5. 그다음 verify·contract-checker·ui-verifier·reviewer → 산출물 06·08 → `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- 작업 트리의 `docs/점검/2026-12-07-학습설계-최종정리.md`는 이 세션 것이 아님 → 커밋하지 않는다
- Python으로 파일을 고치면 Windows에서 CRLF가 된다 → `open(..., newline='')`. heredoc 안 백슬래시는 반으로 줄어든다 → 정규식은 Edit 도구로
- PR에서 @JoonseobKim 멘션: B 파일 `ConceptMapper.xml`·`ConceptAppearanceResponse`·`ConceptAppearances.vue`, `utils/structureGraph.js`·`components/graph/*`
- 선별 밖 개념 등장 위치(fileId null)는 B 화면에서 지금처럼 분석 상세로 간다 (AC10 "경로만"은 A 개념 탭에서 이미 링크 없음)

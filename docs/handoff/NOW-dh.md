# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-08 09:44 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-5-code-map

## 현재 기능

**WP-5 코드 지도** · 브랜치 `feature/WP-5-code-map` · spec `docs/specs/WP-5-code-map.md` **APPROVED (12-08)** · 이슈 #364 · PR① 시연 화면(AC1~AC14) 진행 중

## 진행
- ✅ a880d7f spec 승인 커밋 (로드맵·WBS·간트·기획서·결정로그 포함)
- ✅ e241146 AC1·AC2: `flow/SymbolLocator`(Java JavaParser, 그 밖·파싱 실패는 FE 규칙 포팅 `SymbolRangeScanner`), `FlowEvidenceGrader`·`FileLinks`, `FlowWebLayerService`가 같은 LRU에 간선·줄 범위. `FlowStep`에 `startLine`·`endLine`·`grade`(`analysis/EvidenceGrade`). 공용 fixture `backend/src/test/resources/symbols/`(Spotless 제외, CODEOWNERS 추가)
- ⏳ AC3 개념 위치 `startLine`·`endLine`·`grade` (lineHint `L12-L30` 파싱, 파일 줄 수 안이면 CODE)

## 바로 다음 할 일
1. AC3: `analysis/concept/AnalysisConceptItem`·`GET /api/concepts/{id}` 등장 위치 DTO에 필드 추가. 새 `analysis/concept/ConceptLocationGrader`(lineHint 파싱 + 파일 줄 수 비교) + `ConceptLocationGraderTest`, 통합 `WP5_AC3_…` 테스트. B 영역 카드 API에도 실리므로 PR에서 @JoonseobKim 멘션
2. AC4: `structure/StructureNode`에 `summary`(AnalysisFile.getSummary)·`tags: []`, `StructureEdge`에 `grade: CODE` (4인자 보조 생성자 유지), `StructureServiceTest#WP5_AC4_…`, openapi.json 재생성(`OpenApiExportTest`)
3. 그다음 FE AC5~AC13 (BaseTabs·코드 지도 탭·GradeMark·줄 이동·다음 행동·용어·큰 파일), AC14 `scripts/lib/demo/scenes.mjs`

## 막힌 점 / 결정 필요
- 없음

## 주의
- 작업 트리의 `docs/점검/2026-12-07-학습설계-최종정리.md`는 이 세션 것이 아님 → 커밋하지 않는다
- Python으로 파일을 고치면 Windows에서 CRLF가 된다 → `open(..., newline='')` 사용
- 에러 코드 ANALYSIS_025~030은 PR③에서 B WP-7b와 겹치는지 다시 확인. 마이그레이션 PR③ V57 예상
- 개념 등장 위치 필드(AC3)·StructureGraph·BaseTabs는 PR에서 @JoonseobKim 멘션

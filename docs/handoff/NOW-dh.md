# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 00:14 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/P-1b-incremental-reanalysis

## 현재 기능

**P-1b 증분 재분석·이번 버전에서 바뀐 부분** · spec `docs/specs/P-1b-incremental-reanalysis.md` **APPROVED (11-30) · 구현 중 (BE 끝, FE 남음)** · 브랜치 `feature/P-1b-incremental-reanalysis` · 로드맵 12/01~12/04 (Opus/high) · PR 아직 없음

## 진행
- ✅ BE AC1~AC11 green·push: V20(content_hash STORED 생성 열), `analysis/version/` (VersionCompareService: compare·copyExplanations·copyConceptLinks·changedSelectedFiles, AnalysisChangesController/Service/Response), `AnalysisPipeline.explain/extract`, `ConceptLinkService.save`, 상세 `baseVersionNumber`, `CHANGES_409`(conventions·ErrorCodeTest), 면접 프롬프트 3개, openapi.json
- ✅ 테스트: ContentHashMigrationTest·BaseAnalysisSelectionTest·IncrementalPipelineTest·AnalysisChangesControllerTest·InterviewChangedFilesTest
- ✅ f776a659 #260 결정 기록 (PR에 `Closes #260`), 원문 공유 저장은 #293

## 바로 다음 할 일
1. AC12 FE: `frontend/src/api/analyses.js` `fetchAnalysisChanges(id, { signal })` + `components/analysis/AnalysisChangesTab.vue`(요약 줄·새/바뀐 파일 BaseBadge·새 개념 카드 링크·접힌 지워진 파일, AsyncState·EmptyState, useLatestRequest) + `views/AnalysisDetailView.vue` 탭 `changes` "바뀐 부분"(OWNER_TABS, `analysis.baseVersionNumber` 있을 때만, 개요 다음). Vitest: `AnalysisChangesTab.spec.js`, `AnalysisDetailView.spec.js`, `api/__tests__/analyses.spec.js`
2. contract-checker → ui-verifier(Docker·BE local·FE dev) → 산출물 ERD 03·06 SC-05·01 P-1b 행·08 호출 절감 → `/pr-review`
3. pre-push 시간 단축 논의 (사용자와 약속, 미착수)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일 변경: V20, ErrorCode(CHANGES_409), conventions.md, ErrorCodeTest → PR에서 @JoonseobKim 멘션
- 테스트에서 CONCEPT 응답은 doReturn 고정이라 llm_usage_logs가 안 남는다 → 호출 수는 spy 요청으로 센다

# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 00:13 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/P-1b-incremental-reanalysis

## 현재 기능

**P-1b 증분 재분석·이번 버전에서 바뀐 부분** · spec `docs/specs/P-1b-incremental-reanalysis.md` **APPROVED (11-30) · 구현 중** · 브랜치 `feature/P-1b-incremental-reanalysis` · 로드맵 12/01~12/04 (Opus/high) · PR 아직 없음

## 진행
- ✅ AC1·AC2·AC3·AC6: `VersionCompareService.compare`(saveFiles 안)·`copyExplanations`, `AnalysisService.reuseExplanations`, `AnalysisPipeline.explain`은 `explanationReused=false`만 LLM. `BaseAnalysisSelectionTest`·`IncrementalPipelineTest` green
- ✅ AC4·AC5: 추출은 `explanationReused=false` 파일만(없으면 LLM 생략), `ConceptLinkService.save` 끝에 `VersionCompareService.copyConceptLinks`(남은 자리, 숨김 제외)·`markNewInVersion`. 테스트는 `p1b-test-` 카드 + `"new":{name}` 응답(카탈로그 글자 수 상한 회피), 호출 수는 spy 요청으로
- ✅ AC8·AC9·AC11: `AnalysisChangesController`·`AnalysisChangesService`·`AnalysisChangesResponse`, `CHANGES_409`(conventions 61행 표), 상세 `baseVersionNumber`, openapi.json 갱신
- ✅ AC10: prompts/interview 3개에 "이번 버전에서 바뀐 파일" 절, `VersionCompareService.changedSelectedFiles`(20개)·`InterviewPrompts.changedFiles`, `InterviewChangedFilesTest` green (BE 끝)
- ✅ AC7: V20(content_hash STORED 생성 열 SHA2 — 테스트 INSERT 18곳 그대로), `ContentHash.sha256Hex`, `ContentHashMigrationTest` green
- ✅ spec 승인(11-30) AC1~AC12, 미룬 원문 공유 저장은 #293 + 결정로그 11-30 P-1b 행 (사용자 선택: 파일·개념 단위 "바뀐 부분" 탭, 해시 열만, 면접 프롬프트에 바뀐 파일)

## 바로 다음 할 일
1. AC10: 테스트 `interview/InterviewChangedFilesTest` 작성됨(미커밋, red 미확인) → red → `prompts/interview/{beginner,junior,senior}.md`에 "## 이번 버전에서 바뀐 파일
{{changedFiles}}" 절+규칙(spec 6절), `InterviewGenerator` 106행 Map에 `changedFiles`(ADDED·MODIFIED 선별, 중요도순 20개, `경로 (새 파일|바뀜)`, 없으면 "없음")
2. AC12 FE `components/analysis/AnalysisChangesTab.vue` + `api/analyses.js fetchAnalysisChanges` + `AnalysisDetailView` 탭(OWNER_TABS, baseVersionNumber) → contract-checker·ui-verifier·산출물(ERD 03, 06 SC-05, 01, 08)
3. pre-push 시간 단축 논의 (사용자와 약속, 미착수)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 기준 선택은 SELECTING `saveFiles` 트랜잭션 안, 복사는 LLM 전 짧은 트랜잭션, LLM은 트랜잭션 밖 (spec 4절)
- 분석 soft delete가 analysis_files·analysis_concepts를 지운다 → 비교 결과는 이번 분석 행에만 저장 (AC6·AC8)

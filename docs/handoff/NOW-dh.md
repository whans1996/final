# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 23:33 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/P-1b-incremental-reanalysis

## 현재 기능

**P-1b 증분 재분석·이번 버전에서 바뀐 부분** · spec `docs/specs/P-1b-incremental-reanalysis.md` **APPROVED (11-30) · 구현 중** · 브랜치 `feature/P-1b-incremental-reanalysis` · 로드맵 12/01~12/04 (Opus/high) · PR 아직 없음

## 진행
- ✅ AC1·AC2·AC3·AC6: `VersionCompareService.compare`(saveFiles 안)·`copyExplanations`, `AnalysisService.reuseExplanations`, `AnalysisPipeline.explain`은 `explanationReused=false`만 LLM. `BaseAnalysisSelectionTest`·`IncrementalPipelineTest` green
- ✅ AC7: V20(content_hash STORED 생성 열 SHA2 — 테스트 INSERT 18곳 그대로), `ContentHash.sha256Hex`, `ContentHashMigrationTest` green
- ✅ f776a659 #260 결정 기록 (PR에 `Closes #260`)
- ✅ spec 승인(11-30) AC1~AC12, 미룬 원문 공유 저장은 #293 + 결정로그 11-30 P-1b 행 (사용자 선택: 파일·개념 단위 "바뀐 부분" 탭, 해시 열만, 면접 프롬프트에 바뀐 파일)

## 바로 다음 할 일
1. AC4 개념: `IncrementalPipelineTest#AC4_…` red → `AnalysisPipeline.extract`에서 추출 입력을 `explanationReused=false` 파일로 줄이고(없으면 LLM 생략), 기준 연결 중 file_id가 UNCHANGED 파일(같은 path)인 것을 새 file_id로 복사(추출 결과 우선, 합계 `concept.max-links` 15), `new_in_version` 채우기 (`ConceptLinkService.save` 확인부터)
2. AC5 퀴즈 새로 생성 단언 추가 → AC8·9·11 `GET /api/analyses/{id}/changes`·상세 `baseVersionNumber` → AC10 면접 `{{changedFiles}}` → AC12 FE `AnalysisChangesTab.vue`
3. pre-push 시간 단축 논의 (사용자와 약속, 미착수)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 기준 선택은 SELECTING `saveFiles` 트랜잭션 안, 복사는 LLM 전 짧은 트랜잭션, LLM은 트랜잭션 밖 (spec 4절)
- 분석 soft delete가 analysis_files·analysis_concepts를 지운다 → 비교 결과는 이번 분석 행에만 저장 (AC6·AC8)

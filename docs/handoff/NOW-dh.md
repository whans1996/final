# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 23:14 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/P-1b-incremental-reanalysis

## 현재 기능

**P-1b 증분 재분석·이번 버전에서 바뀐 부분** · spec `docs/specs/P-1b-incremental-reanalysis.md` **APPROVED (11-30) · 구현 중** · 브랜치 `feature/P-1b-incremental-reanalysis` · 로드맵 12/01~12/04 (Opus/high) · PR 아직 없음

## 진행
- ✅ AC7: V20(content_hash STORED 생성 열 SHA2 — 테스트 INSERT 18곳 그대로), `ContentHash.sha256Hex`, `ContentHashMigrationTest` green
- ✅ PR #289(K-3c) 11/30 22:59 KST 머지 확인 (로드맵 날짜 정정 불필요)
- ✅ 첫 커밋 f776a659: #260 결정 기록 (결정로그·P-1a AC15·9절), PR 본문에 `Closes #260`
- ✅ spec 승인(11-30) AC1~AC12, 미룬 원문 공유 저장은 #293 + 결정로그 11-30 P-1b 행 (사용자 선택: 파일·개념 단위 "바뀐 부분" 탭, 해시 열만, 면접 프롬프트에 바뀐 파일)

## 바로 다음 할 일
1. AC1·AC2: `backend/src/test/java/com/vibenote/analysis/version/BaseAnalysisSelectionTest` (IntegrationTestBase 상속, 자체 회원 정리) — SELECTING 분석에 `AnalysisService.saveFiles` 호출 → base_analysis_id·change_type·removed_paths 단언. 구현은 `analysis/version/VersionCompareService.compare(analysisId)`(saveFiles 트랜잭션 안, MANDATORY) + `VersionCompareMapper.xml` (기준 선택 SQL, 경로·해시는 Java 맵 비교)
2. 그다음 AC3·AC6 설명 복사 → AC4 개념 → AC8·9·11 API → AC10 면접 → AC12 FE (spec 10절)
3. pre-push 시간 단축 논의 (사용자와 약속, 미착수)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 기준 선택은 SELECTING `saveFiles` 트랜잭션 안, 복사는 LLM 전 짧은 트랜잭션, LLM은 트랜잭션 밖 (spec 4절)
- 분석 soft delete가 analysis_files·analysis_concepts를 지운다 → 비교 결과는 이번 분석 행에만 저장 (AC6·AC8)
- `--no-verify`·wip 우회 금지

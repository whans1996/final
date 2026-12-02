# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 18:42 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-2a-ncs-catalog

## 현재 기능

**K-2a NCS 공공데이터 바탕 데이터 + 카탈로그 개편** · 브랜치 `feature/K-2a-ncs-catalog` (worktree `.claude/worktrees/k2a`) · spec `docs/specs/K-2a-ncs-catalog.md` **APPROVED** · 로드맵 K-2a 12/02~12/05 · Opus/high

## 진행
- ✅ **BE 전부**: AC1·AC2·AC4 V25·시드·`ncs-fetch.mjs`·스냅샷 91건 (red 확인 건너뜀) · AC5~AC9 조회 API·카드 목록 `ncsUnit`·`LEVEL_FIRST`·상세 `ncsUnits` · AC10~12 관리자 동기화
- ✅ AC3 `ConceptDraftService.createDraft` → `NcsCategoryDefaults`·`NcsUnitMapper.isUnlinkedAiConcept`·`insertLinksIgnore` (`b7b71163`, INSERT…SELECT…NOT EXISTS는 동시 저장 Deadlock 재현해 나눔)
- ✅ AC18~20 `analysis/concept/ConceptCatalogFilter`, `ConceptPrompts.input(analysisId, …)` 거르기·상한 초과 WARN (`e847df90`). AC18 문구를 4절 표에 맞춤(.vue → javascript 포함, 결정로그 12-02)
- ✅ develop 병합(#326 ST-1): 03-ERD V23~V25·테이블 36개, 09 양쪽 유지
- 검증: BE 전체 2045개 중 EvalPipelineTest 1개 실패 → 카탈로그 카테고리 12종으로 고쳐 prompteval 67개 통과

## 바로 다음 할 일
1. FE AC13·AC14: `frontend/src/components/concept/NcsUnitPicker.vue`(세분류 탭·능력단위 칩·카드 수, `GET /api/ncs-units`) → 카드 목록 `?ncsUnit=` 쿼리, 정렬 "내 수준 먼저"(`LEVEL_FIRST`). 테스트 `NcsUnitPicker.spec.js`·`ConceptFilterBar.spec.js`·`ConceptListView.spec.js`
2. AC15 `ConceptNcsUnits.vue`(상세 능력단위 칩·출처 표기), AC16 LicensesView DS-10, AC17 관리자 카드 화면 "NCS 동기화" 버튼
3. 9절 문서: 기획서·06 화면설계서·01 요구사항, PR 전 `node scripts/export-schema.mjs`(Docker)로 Schema.sql V25

## 막힌 점 / 결정 필요
- 없음

## 주의
- 카드 목록·상세·관리자 화면·`ErrorCode`·`SecurityConfig`·ConceptMapper.xml(F-09)·ConceptListApiTest는 공통/B 파일 → PR에서 @JoonseobKim. PR 본문에 `Closes #319` 넣지 않는다 (#320이 닫음)
- NCS 원본 응답(9MB)은 커밋하지 않는다. `.env`는 AI가 읽지 않는다. 키가 필요한 실행은 사람이 `!`로 한다
- FE 작업 전 Docker 켜기 (이 PC는 oxlint를 Docker로 돌림)

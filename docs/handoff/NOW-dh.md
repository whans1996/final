# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 19:32 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-2a-ncs-catalog

## 현재 기능

**K-2a NCS 공공데이터 바탕 데이터 + 카탈로그 개편** · 브랜치 `feature/K-2a-ncs-catalog` (worktree `.claude/worktrees/k2a`) · spec `docs/specs/K-2a-ncs-catalog.md` **APPROVED** · 로드맵 K-2a 12/02~12/05 · Opus/high

## 진행
- ✅ **BE AC1~AC12·AC18~20** (AC3 `b7b71163`: 동시 저장 Deadlock 재현해 판정·INSERT 분리, AC18~20 `e847df90`: `.vue` → javascript 포함, 결정로그 12-02)
- ✅ **FE AC13·AC14** `NcsUnitPicker`·`ConceptListView` `?ncsUnit=`·로그인 기본 `LEVEL_FIRST`·`fetchConcepts` ncsUnit (`024261cd`)
- ✅ FE AC15 `ConceptNcsUnits`·상세 "NCS 능력단위" 절 (`43c754a1`, red 확인 건너뜀) · AC16 `referenceSources.mjs` `openData`(DS-10)·LicensesView (`2b56cf2e`) · AC17 `AdminNcsSyncButton` (`521d632b`)
- 검증: FE 전체(lint·test·build) 통과, BE 전체 통과(push 때 pre-push)
- ⚠️ AC1·AC2·AC15는 red 확인 건너뜀 (spec 체크리스트에 적음)

## 바로 다음 할 일
1. `contract-checker`(spec 3절 ↔ openapi.json ↔ `src/api/ncsUnits.js`·`concepts.js`·`adminConcepts.js`), `ui-verifier`(`/concepts` 필터·칩, `/concepts/:id`, `/licenses`, `/admin/concepts` 데스크톱·모바일)
2. 9절 문서: 기획서(K-2a 반영 절), `docs/산출물/06` 화면설계서(SC-09 능력단위·상세 절·라이선스·관리자 버튼), `01` 요구사항, `node scripts/export-schema.mjs`(Docker)로 Schema.sql V25
3. `/pr-review` → PR (본문 `Roadmap: K-2a`, @JoonseobKim 공통·B 파일, `Closes #319` 넣지 않음)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통/B 파일: 카드 목록·상세·관리자 화면과 그 spec(ConceptListView·ConceptDetailView·AdminConceptListView·LicensesView), ConceptFilterBar, `ErrorCode`·`SecurityConfig`·ConceptMapper.xml(F-09)·ConceptListApiTest → PR에서 @JoonseobKim
- NCS 원본 응답(9MB)은 커밋하지 않는다. `.env`는 AI가 읽지 않는다. 키가 필요한 실행(실제 동기화)은 사람이 한다
- bash heredoc·node -e 안의 정규식 역슬래시는 깨진다 → Edit 도구로 쓴다

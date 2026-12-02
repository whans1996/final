# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 18:09 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-2a-ncs-catalog

## 현재 기능

**K-2a NCS 공공데이터 바탕 데이터 + 카탈로그 개편** · 브랜치 `feature/K-2a-ncs-catalog` (worktree `.claude/worktrees/k2a`) · spec `docs/specs/K-2a-ncs-catalog.md` **APPROVED** · 로드맵 K-2a 12/02~12/05 · Opus/high

## 진행
- ✅ AC4 `scripts/ncs-fetch.mjs` (`e89c57e7`), 스냅샷 `data/ncs/ncs-units.json` 12-02 받음 (15,520건 → 6종·구버전 제외 91건)
- ✅ AC1·AC2 `V25__ncs_units.sql`, `R__seed_ncs_units.sql`(seed-build 생성), 기본 연결 `backend/src/main/resources/ncs/category-defaults.json`(AC3도 이 파일), 카드 25장 frontmatter `ncs:` 예외(spec 4절 구현 메모), `NcsUnitSeedTest` 5개
- ✅ AC5·AC6 `concept/ncs/` `NcsUnitController`·Service·Mapper·DTO, `NCS_404`, 공개 GET 경로, `NcsUnitControllerTest` 4개, openapi, 컨벤션 3절 `NCS` 접두어, CODEOWNERS `/data/ncs/`·`resources/ncs/`
- ✅ AC7·AC8·AC9 카드 목록 `ncsUnit` 필터, 로그인 기본 `LEVEL_FIRST`(수준 모르면 POPULAR), 상세 `ncsUnits`. 문서: datasets.json DS-10, 09·03 산출물 (`1dcd18dd`)
- ✅ AC10~12 `concept/ncs/sync/` `NcsClient`·`HttpNcsClient`(키 가림)·`NcsSyncService`(받은 뒤 한 트랜잭션 upsert)·`AdminNcsSyncController`, `NCS_001`·`NCS_002`, `ncs.*` 설정, `.env.example`, live 테스트
- ⚠️ AC1·AC2는 V25·생성본을 먼저 만든 뒤 테스트를 써서 red 확인을 건너뜀 (NcsUnitSeedTest는 바로 green)

## 바로 다음 할 일

1. AC3 AI 초안 카드 저장 때 카테고리 기본 연결 (`ConceptExtractionService`·`category-defaults.json`), AC18~20 `ConceptCatalogFilter`
2. FE AC13~17 (`NcsUnitPicker`·`ConceptNcsUnits`·LicensesView DS-10·관리자 동기화 버튼), 기획서·06 화면설계서·01 요구사항

## 막힌 점 / 결정 필요
- 없음

## 주의
- 상대 PR #326(ST-1)이 03-ERD·09-데이터셋을 고친다: V24 행은 #326이 넣으므로 내 것은 뺐다. 먼저 머지되는 쪽 뒤에 충돌을 풀고 ERD 머리말 테이블 수(34 → 36)를 고친다
- 카드 목록·상세·관리자 화면·`ErrorCode`·`SecurityConfig`·ConceptMapper.xml(F-09 블록)·ConceptListApiTest(AC1 이름·정렬 메시지)는 공통/B 파일 → PR에서 @JoonseobKim. K-2a PR 본문에 `Closes #319`를 넣지 않는다 (#320이 닫음)
- NCS 원본 응답(9MB)은 커밋하지 않는다. `.env`는 AI가 읽지 않는다. 키가 필요한 실행은 사람이 `!`로 한다

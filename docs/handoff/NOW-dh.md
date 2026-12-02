# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 16:55 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-2a-ncs-catalog

## 현재 기능

**K-2a NCS 공공데이터 바탕 데이터 + 카탈로그 개편** · 브랜치 `feature/K-2a-ncs-catalog` (worktree `.claude/worktrees/k2a`) · spec `docs/specs/K-2a-ncs-catalog.md` **APPROVED** · 로드맵 K-2a 12/02~12/05 · Opus/high

## 진행
- ✅ AC4 `scripts/ncs-fetch.mjs` (`e89c57e7`), 스냅샷 `data/ncs/ncs-units.json` 12-02 받음 (15,520건 → 6종·구버전 제외 91건)
- ✅ AC1·AC2 `V25__ncs_units.sql`, `R__seed_ncs_units.sql`(seed-build 생성), 기본 연결 `backend/src/main/resources/ncs/category-defaults.json`(AC3도 이 파일), 카드 25장 frontmatter `ncs:` 예외(spec 4절 구현 메모), `NcsUnitSeedTest` 5개
- ⚠️ AC1·AC2는 V25·생성본을 먼저 만든 뒤 테스트를 써서 red 확인을 건너뜀 (NcsUnitSeedTest는 바로 green)

## 바로 다음 할 일
1. AC5·AC6 `concept/ncs/` 패키지: `NcsUnitController`(`GET /api/ncs-units?subClass=`, `GET /api/ncs-units/{code}`, Tag `개념 카드`, 공개 → `SecurityConfig.PUBLIC_PATHS`), `NcsUnitService`·`NcsUnitMapper`(+XML, `conceptCount`=연결된 PUBLISHED 카드 수), DTO `NcsUnitSummaryResponse`·`NcsUnitResponse`(source 메타는 스냅샷 출처 상수), ErrorCode `NCS_404`. 테스트 `NcsUnitControllerTest` AC5·AC6 먼저 red
2. AC7·AC8·AC9 `ConceptControllerTest`에 추가 (`ncsUnit` 필터, `LEVEL_FIRST` 기본 정렬, 상세 `ncsUnits`)
3. AC10~12 `NcsClient`(RestClient, `ncs.api-base`) + `AdminNcsSyncController`, ErrorCode `NCS_001`(503)·`NCS_002`(502), `.env.example` `DATA_GO_KR_SERVICE_KEY=`
4. 문서 묶음(9절): `data/datasets.json` DS-10, `09-데이터셋.md`, `03-ERD.md` 두 테이블

## 막힌 점 / 결정 필요
- 없음

## 주의
- 카드 목록·상세·관리자 화면·`ErrorCode`·`SecurityConfig`는 공통/B 파일 → PR에서 @JoonseobKim. K-2a PR 본문에 `Closes #319`를 넣지 않는다 (#320이 닫음)
- NCS 원본 응답(9MB)은 커밋하지 않는다. `.env`는 AI가 읽지 않는다. 키가 필요한 실행은 사람이 `!`로 한다
- 스냅샷을 다시 받으면 `node scripts/seed-build.mjs`로 생성본도 다시 만든다 (CI `--check`)
- bash heredoc이 `\\`를 바꾼다: 정규식이 든 파일은 Write·Edit 도구로 쓴다

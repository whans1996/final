# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 19:15 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-27b-level-rubric

## 현재 기능

**F-27b v2 프롬프트** (수준 기준표·학습 필드·퀴즈 정답 유일 점검·수준별 mock) · 브랜치 `feature/F-27b-level-rubric` · spec `docs/specs/F-27b-level-rubric.md` APPROVED (12-01) · 로드맵 12/02~12/04, 넘겨주기 A→B 12/04

## 진행
- ✅ AC1~AC12 커밋·push, AC6 ui-verifier 통과, 파일 묶음 batch-size 6→5
- 🔨 AC13·AC14 (미커밋, 전체 BE 테스트 verifier 실행 중): `MockLlmClient.fixture()`가 `llm-fixtures/<stage>/<level>.json` → `<stage>.json` 순, 없으면 두 경로를 알리는 예외. fixture 함수는 없는 경로에 null
- 수준별 fixture 12개 작성(main `overview|file|flow|quiz/<level>.json`), 공통 4개 `git rm`. 파일 5항목, 퀴즈 beginner·junior 6·senior 5. senior 문장은 DS-02-01 원본과 대조해 고침(save()에 @Transactional, 서비스 @Validated, Page limit 100)
- 테스트 전용 `src/test/resources/llm-fixtures/overview.json` → `overview/{beginner,junior,senior}.json` (AnalysisExplainingPipelineTest AC1이 씀)
- 테스트: `MockLlmClientTest#F27b_AC13_*` 4개, `LlmSchemasTest` 하위 폴더 순회·`F27b_AC14_*` 3개, `MainFixturesTest` 수준별(파일 5개 기대), `AnalysisPipelineTest#F27b_AC14_수준별_mock으로_끝까지_돌면_그_수준_fixture대로_저장한다`

## 바로 다음 할 일
1. (완료) AC13·AC14 커밋·push
2. (완료) LlmStage 주석
3. 마무리: 산출물(ERD·Schema.sql `node scripts/export-schema.mjs`, 06 화면설계서 SC-07 두 칸, 08 AI 활용 퀴즈 점검·수준 기준표), contract-checker, `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- GMS 실호출은 끝(사용자 승인 12-01, dev DS-02-01만). 더 부르지 않는다. eval 금지
- 평가 러너 `LevelJudge` 입력은 바꾸지 않는다(AC11)
- 이번 주 A 항목 6개(F-27b·E-2·T-1·I-1b·I-2·K-2). 12/08 중간 점검

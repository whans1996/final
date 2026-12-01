# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 21:04 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/E-2-rubric-pairwise

## 현재 기능

**E-2 D·E 기준표(1~5점)·v1/v2 블라인드 쌍 비교·기준선 대비 판정** · 브랜치 `feature/E-2-rubric-pairwise`(push됨, PR 없음) · spec `docs/specs/E-2-rubric-pairwise.md` **APPROVED (김동환 12-01)**, 구현 전 · 로드맵 12/02~12/08, 넘겨주기 A→B 12/08

## 진행
- ✅ F-27b PR #311 머지 (12/01 20:11 KST, 로드맵 날짜와 같음)
- ✅ spec 승인(0e0369e): AC1~AC11, 결정 4개(모두 추천안) → 결정로그·기획서 6.1절 허용폭
- ✅ EV-1r 추가(a9f511a, 김준섭 제안): B가 E-2 머지 뒤 12/08~12/09 v1 재채점 → 로드맵·WBS·간트·결정로그, EV-2 의존 EV-1r
- ✅ handoff 커밋·push (5fc5bc1, 작업로그·노션 사례 행)
- ⬜ 구현 (AC1~AC11 전부)

## 바로 다음 할 일
1. 김준섭 답(12-02 예정, 사용자가 확인 프롬프트를 보냄) 받으면 spec 9절 "아직 빈칸" 줄을 채운다: 원 보고서·ZIP 개수, DS-03-02가 08:59 시범(`9031e8f0`) 것인지와 처리 안(가 재실행 / 나 08에 적기 / 다 개념·퀴즈 쌍 빼기), Gemini RPD·RPM. (다)면 AC4에 "제외 fixture·단계 옵션"을 더할지 사용자에게 묻고, 고른 안은 결정로그에 한 줄. 한도가 모자라면 로드맵 EV-1r·EV-2 기간 조정
2. `/clear` 후 `/implement E-2` (Opus/high). 순서: `EvalTexts` 분리(LevelJudge 입력 불변, `LevelJudgeTest` green) → 합성 v1 보고서(`backend/src/test/resources/prompt-eval/synthetic/reports/`, 기존 `DS-02-01-all.json`을 고쳐 새 필드 없음·파일 하나·흐름 하나는 한쪽만) → `RubricJudgeTest`·`PairwiseJudgeTest`·`EvalSummaryTest#AC7_*` red → `RubricJudge`·`PairwiseJudge`·`EvalSummary` 기준선 대비 표·`PromptGradeRunner -Pbaseline`
3. 답이 늦어도 2를 먼저 시작해도 된다 (답은 EV-2 실행 방식만 바꾼다)

## 막힌 점 / 결정 필요
- 김준섭 답 대기 (구현을 막지 않음, spec 9절)

## 주의
- 앱 코드·API·DB 변경 없음 (prompteval 테스트 소스만). `LevelJudge`·`QuizCheck` 입력 불변 (F-27b AC11)
- 채점기 재채점은 원 보고서 + `fixtureZip`(또는 `.harness/prompt-eval/repos/` 같은 이름)이 있어야 한다 (`EvalGrader.sources`)
- 로드맵 B 행(EV-1r·EV-2)을 고쳤다 → E-2 PR 본문에서 @JoonseobKim 멘션
- 판정 실호출(Gemini)은 사람 승인 시 dev DS-02-01만. eval 금지

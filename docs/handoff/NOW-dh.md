# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 00:23 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/E-2-rubric-pairwise

## 현재 기능

**E-2 D·E 기준표(1~5점)·v1/v2 블라인드 쌍 비교·기준선 대비 판정** · 브랜치 `feature/E-2-rubric-pairwise` · spec `docs/specs/E-2-rubric-pairwise.md` APPROVED · `/implement` **AC1~AC11 green** (prompteval 57/57) · 로드맵 12/02~12/08, 넘겨주기 A→B 12/08

## 진행
- ✅ spec 9절 빈칸 채움 (DS-03-02 (가) 재실행, Gemini Tier 1 RPD 150K) · 결정로그·로드맵·WBS 반영
- ✅ `EvalTexts` 분리 (LevelJudge 입력 불변, `LevelJudge.calls()` 추가) · `ForbiddenJudge.calls()`
- ✅ `RubricJudge`(D `levels`·E `quiz`, details `levelRubric`·`quizRubric`) · `PairwiseJudge`(`baseline`·`judge`·`calls`, details `pairwise`·`pairwiseUnmatched`)
- ✅ `EvalGrader.grade(report,label,baselines)`: D.rubric·E.rubric·pairwise·`judgeCalls` · `EvalSummary.markdown(grades,baselines)`: 열 종류 RATIO·COUNT·SCORE, 새 열 4개, 기준선 대비·쌍 비교 표 · `PromptGradeRunner -Pbaseline`
- ✅ 합성 v1 `DS-02-01-v1.json` · 프롬프트 `judge/rubric-level.md`·`rubric-quiz.md`·`pairwise.md` · `FakeJudge`
- ✅ 문서: prompt-evaluator 에이전트(명령·예상 호출·EV-1r 순서), 08 E-2 채점기 보강, 09 DS-04 사용 기능, spec 체크리스트

## 바로 다음 할 일
1. (사용자 승인 시) dev 3차 실호출로 빠짐 0 확인: `promptGrade -Preport=../.harness/prompt-eval/20261201-183647-DS-02-01-all.json` (Gemini 약 43회). 2차에서 원인 확인: Gemini가 `{"items":[...]}` 대신 최상위 배열로 답함 + E 판정기가 D 실패 기록을 덮어씀 → 배열도 읽기·판정기 하나·프롬프트에 "객체 하나" 명시 (커밋됨)
2. `/pr-review` (Roadmap: E-2, @JoonseobKim 멘션). PR 본문에 관찰: E 기준표 점수가 세트 안에서 전부 같음(5/4/5) → 문항 변별력은 EV-1r 결과로 다시 본다

## 막힌 점 / 결정 필요
- 없음

## 주의
- 앱 코드·API·DB 변경 없음 (prompteval 테스트 소스만). `LevelJudge`·`QuizCheck` 입력 불변 (F-27b AC11)
- 쌍 비교 엇갈림 = 두 번 모두 tie가 아니고 서로 다른 버전. tie가 하나라도 있으면 무승부(엇갈림 아님)
- 판정 실호출(Gemini, 유료 Tier 1)은 사람 승인 시 dev DS-02-01만. eval 금지

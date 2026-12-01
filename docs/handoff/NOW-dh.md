# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 23:54 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/E-2-rubric-pairwise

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
1. dev 실호출 1차(v2 dev 보고서, Gemini 43회): D 기준표 8 key 중 5개·E senior 세트가 빠짐(예외 로그 없음 → 형식 오류 추정, 서브에이전트가 보고한 429 줄은 결과 XML에 없음). `details.rubricFailures`·`pairwiseFailures`(응답 앞 300자·오류) 추가함 → 사용자 승인 뒤 같은 명령으로 다시 채점해 원인 확인 (`promptGrade -Preport=../.harness/prompt-eval/20261201-183647-DS-02-01-all.json`)
2. 원인에 맞춰 파서·프롬프트 수정(테스트 먼저) → `/pr-review` (Roadmap: E-2, @JoonseobKim 멘션)

## 막힌 점 / 결정 필요
- 실호출 형식 오류 원인 미확인 (재실행 승인 필요)

## 주의
- 앱 코드·API·DB 변경 없음 (prompteval 테스트 소스만). `LevelJudge`·`QuizCheck` 입력 불변 (F-27b AC11)
- 쌍 비교 엇갈림 = 두 번 모두 tie가 아니고 서로 다른 버전. tie가 하나라도 있으면 무승부(엇갈림 아님)
- 판정 실호출(Gemini, 유료 Tier 1)은 사람 승인 시 dev DS-02-01만. eval 금지

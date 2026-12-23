# E-2 평가 D·E 기준표(1~5점) + v1/v2 블라인드 쌍 비교 + 기준선 대비 판정

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #313) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | E-2 (로드맵 트랙 1, 12/02~12/08, 12/08 B에 넘김 → EV-2 v2 평가) |
| 우선순위 | T0 (기획서 7.4b, NF-04 검증 트랙) |
| 영역 오너 | A 김동환 (AI·분석·학습 루프) |
| 관련 필수 요구사항 | NF-04 (AI 품질 평가), 산출물 08·09 |
| 의존 spec | E-1(러너·채점기, `docs/specs/E-1-eval-runner-grader.md`), F-27b(v2 프롬프트, 보고서 파일 행 `whyThisWay`·`commonMisconception`, AC11 `LevelJudge` 입력 불변) |
| 관련 이슈 | 없음 (#107은 11-27에 닫힘, 남은 일이 E-2·EV-2. #203의 "E-2"는 점검 문서의 다른 ID) |
| 승인 | 김동환 2026-12-01 |

## 1. 목적

EV-1 기준선에서 D 수준 구분 정확도는 96~98%로 천장이다. "수준을 맞힐 수 있나"만으로는 v2 수준 기준표(F-27b)가 설명을 **더 잘** 만들었는지 보이지 않고, E도 정답 유일률·기계 검사만 있어 오답 보기·해설의 학습 가치가 숫자로 남지 않는다. E-2는 채점기(`promptGrade`)에 세 가지를 더해 EV-2(B, 12/12)가 "v2가 v1보다 낫다"를 숫자로 말하게 한다.

1. **D·E 기준표 1~5점** (판정 LLM): D는 출력마다 "의도한 수준의 기준표에 맞는 정도" 1개, E는 문항마다 코드 근거·오답 보기·해설 3기준.
2. **v1/v2 블라인드 쌍 비교**: 같은 저장소·같은 단위(개요, 파일, 흐름, 퀴즈 세트) × 같은 수준의 v1·v2 출력을 버전을 숨기고 A/B 순서를 바꿔 두 번 묻는다. v2 승률을 낸다.
3. **기준선 대비 판정**: v2 합격선(기획서 6.1절) "모든 지표가 기준선보다 나빠지지 않음"을 `summary.md` 표로 판정한다. 판정 LLM 지표는 EV-1에서 잰 채점 흔들림(D ±1.6%p, E 정답 유일 ±2.3%p, 금지 사실 1↔2건)을 넘는 하락만 나빠짐으로 본다.

**블라인드 분업**(E-1과 같다): A는 코드만 만들고 dev(DS-02-01)로 만든 합성 보고서·라벨로 테스트한다. eval 채점은 B가 하고 점수만 공유한다. 이 spec과 테스트에는 eval 저장소·라벨·EV-1 보고서 내용이 들어가지 않는다.

## 2. 수용 기준 (Acceptance Criteria)

> 코드는 `backend/src/test/java/com/vibenote/prompteval/`. 실제 판정(`promptGrade`)은 `@Tag("prompt-eval")`로 `test`에서 빠진다. 아래 테스트는 전부 `test`에서 **가짜 판정 클라이언트·DS-02-01 합성 보고서(v1·v2)**로 돈다.

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 개요·파일·흐름이 있는 보고서를 (수준 하나여도 된다) | 판정을 켜고 채점하면 | key(개요 `overview`, 파일 경로, 흐름 `METHOD path`)마다 **한 번** 그 key의 수준별 출력을 의도한 수준과 함께 보내 출력마다 1~5점을 받고, `D.rubric`에 `mean`·`byLevel`(`beginner`·`junior`·`senior`)·`byStage`(`overview`·`file`·`flow`)·`scored`·`excluded`를 낸다. 파일 텍스트는 `role`+`explanation`+`whyThisWay`+`commonMisconception`(있는 것만, v1에는 없음)이다. 기존 `D.accuracy`(`LevelJudge`)의 입력과 값은 그대로다 (F-27b AC11) |
| AC2 | 퀴즈가 있는 보고서를 | 판정을 켜고 채점하면 | 수준마다 **한 번** 퀴즈 세트(개념 이름·문항·보기·정답 번호·해설)를 보내 문항마다 `grounding`(이 프로젝트 코드에 묶인 문항인가)·`distractors`(오답 보기가 그럴듯하지만 분명히 틀린가)·`explanation`(해설이 왜 맞고 왜 틀린지 가르치는가) 1~5점을 받고, `E.rubric`에 세 기준 평균·`mean`(세 기준 평균)·`questions`·`excluded`를 낸다 |
| AC3 | 기준표 판정 응답이 | 형식에 맞지 않으면 (JSON 아님, 1~5 정수 아님, id 빠짐·중복·모름) 또는 호출이 예외로 끝나면 | 한 번 더 묻고, 또 실패하면 그 호출 묶음(key 하나, 퀴즈 세트 하나)을 빼고 뺀 출력·문항 수를 `excluded`에 센다. 나머지는 계속 채점한다 |
| AC4 | v2 보고서와 `-Pbaseline=<v1 보고서 파일\|폴더>`로 | 채점하면 | v2 보고서마다 같은 `fixture`·`provider`·`stage`의 v1 보고서를 고른다 (단계는 12-02 리뷰로 추가: 개요만 다시 돌린 보고서가 뽑혀 단위가 다 빠지지 않게. 여럿이면 요약과 같은 규칙: 돌린 수준이 가장 많은 것, 같으면 파일 이름순 마지막). 비교 단위는 (단계 key, 수준)이고 퀴즈는 수준마다 세트 하나다. 양쪽 모두 비어 있지 않은 텍스트가 있는 단위만 비교하고, 한쪽에만 있는 단위 수를 `unmatched`로 센다 (F-26b로 선별 파일·API가 달라질 수 있다). 고를 v1 보고서가 없으면 `pairwise: "기준선 없음"` |
| AC5 | 비교할 단위가 있으면 | 쌍 비교를 하면 | key마다(퀴즈는 수준마다) 한 호출에 그 key의 수준별 쌍을 의도한 수준과 함께 seed로 정한 A/B 순서로 묻고, 두 번째 호출은 모든 쌍의 순서를 뒤집어 묻는다. 두 번 모두 같은 버전을 고르면 그 버전 승, 한 번이라도 `tie`이거나 두 번이 엇갈리면 무승부이고, 엇갈린 수는 `inconsistent`로 따로 센다. 한 호출이 형식 오류(1회 재질문 뒤)로 실패하면 그 key의 쌍을 모두 빼고 `excluded`에 센다. `pairwise`에 `v2Wins`·`v1Wins`·`ties`·`inconsistent`·`judged`·`excluded`·`unmatched`·`winRate`(= (v2Wins + 0.5 × ties) / judged)를 전체와 `byStage`(`overview`·`file`·`flow`·`quiz`)로 낸다 |
| AC6 | 쌍 비교 판정 프롬프트에는 | 어느 호출이든 | "v1"·"v2"·"기준선"·모델 이름·보고서 파일 이름이 들어가지 않는다 (블라인드). 같은 seed면 A/B 순서가 같고, 두 번째 호출은 첫 호출과 모든 쌍의 순서가 반대다 |
| AC7 | `-Pbaseline=<v1 채점 폴더>`를 주고 폴더를 채점하면 | `summary.md`를 쓸 때 | ① "기준선 대비" 표: 그룹(공급자 × 단계 × 분할 × 오염)마다 지표 열별로 v1 평균(기준선 폴더의 `*-grade.json`, 같은 중복 제거 규칙)·v2 평균·차이·✅/❌. 높을수록 좋은 지표는 v2 ≥ v1, 낮을수록 좋은 지표(B 없는 경로·없는 심볼·금지 사실, C wrong·뺀 수준)는 v2 ≤ v1이면 ✅. **판정 LLM 지표**(B 금지 사실, D 수준 구분, D 기준표, E 정답 유일, E 기준표 3기준)는 허용폭(비율 3%p, 1~5점 0.15점, 금지 사실 합 +1건) 안의 하락도 ✅(유지)로 표시한다. v1 값이 없으면 `-`이고, 기준표 열이 비면 "기준선을 이 채점기로 다시 채점" 안내 한 줄을 쓴다 ② "쌍 비교" 표: 그룹마다 v2 승·v1 승·무승부·엇갈림·승률, 단계별 승률. 두 표 모두 점수·개수만 쓴다 |
| AC8 | Gemini 키가 없거나 `-Pjudge=none`이면 | 채점하면 | `D.rubric`·`E.rubric`·`pairwise`가 `"판정 건너뜀"`이고 LLM을 부르지 않는다. 기준선 대비 표의 판정 없는 지표는 그대로 계산된다 |
| AC9 | 판정을 켜고 채점하면 | 판정 호출 전에 | 보고서마다 판정 예상 호출 수를 종류별(수준 판정·정답·금지 사실·D 기준표·E 기준표·쌍 비교)로 출력한다. 형식 오류로 더 묻는 호출은 넣지 않는다 |
| AC10 | 채점 결과의 | `scores`·콘솔·`summary.md`에는 | 점수·개수만 있다. 기준표 점수·쌍 비교 판정의 key·수준별 값은 `details`에만 남는다 (E-1 AC10. eval 파일 경로가 key이므로) |
| AC11 | 쌍 비교·기준표 테스트의 v1·v2 합성 보고서는 | `split`을 확인하면 | 모두 `data/datasets.json`에서 `split: dev`인 DS-02-01에서 만든 것이다 (`EvalFixturesTest` 검사 범위에 v1 합성 보고서를 넣는다) |

## 3. API 계약

없음 (테스트 소스의 수동 실행 도구. 앱 API·`openapi.json` 변경 없음).

명령 (B가 eval로, A는 dev로만 실행):

```
# v1(기준선) 보고서를 이 채점기로 다시 채점 (기준표가 생긴다. 생성 LLM은 부르지 않는다)
./gradlew promptGrade -Preport=../.harness/prompt-eval/<v1 폴더> -Plabels=<폴더> [-Pjudge=gemini] [-Pseed=42]
# v2 채점 + 쌍 비교 + 기준선 대비 (baseline 폴더에 v1 보고서와 위에서 만든 *-grade.json이 함께 있다)
./gradlew promptGrade -Preport=../.harness/prompt-eval/<v2 폴더> -Pbaseline=../.harness/prompt-eval/<v1 폴더> -Plabels=<폴더> [-Pseed=42]
```

채점 결과 `scores`에 더해지는 것 (합성 값):

```json
{
  "D": {
    "accuracy": 0.96, "judged": 27, "excluded": 0, "groups": 9, "judge": "gemini-3.5-flash-lite",
    "rubric": {
      "mean": 3.9, "scored": 27, "excluded": 0,
      "byLevel": { "beginner": 4.1, "junior": 3.8, "senior": 3.7 },
      "byStage": { "overview": 4.0, "file": 3.9, "flow": 3.8 }
    }
  },
  "E": {
    "mechanical": 0.93, "uniqueAnswer": 1.0, "questions": 15,
    "rubric": { "grounding": 4.2, "distractors": 3.5, "explanation": 3.9, "mean": 3.87, "questions": 15, "excluded": 0 }
  },
  "pairwise": {
    "v2Wins": 19, "v1Wins": 6, "ties": 5, "inconsistent": 3, "judged": 30, "excluded": 0, "unmatched": 4, "winRate": 0.717,
    "byStage": {
      "overview": { "v2Wins": 2, "v1Wins": 0, "ties": 1, "inconsistent": 1, "judged": 3, "winRate": 0.833 },
      "file": { "v2Wins": 12, "v1Wins": 4, "ties": 2, "inconsistent": 1, "judged": 18, "winRate": 0.722 },
      "flow": { "v2Wins": 3, "v1Wins": 2, "ties": 1, "inconsistent": 1, "judged": 6, "winRate": 0.583 },
      "quiz": { "v2Wins": 2, "v1Wins": 0, "ties": 1, "inconsistent": 0, "judged": 3, "winRate": 0.833 }
    }
  }
}
```

`summary.md`에 더해지는 표 (합성 값, 열 일부):

```
## 기준선 대비 (허용폭: 판정 지표 비율 3%p · 1~5점 0.15점 · 금지 사실 +1건)
| 공급자 | 단계 | 분할 | 오염 | 지표 | 기준선 | v2 | 차이 | 판정 |
| gms | all | eval | none | D 수준 구분 | 97.3% | 96.1% | -1.2%p | ✅ 유지 |
| gms | all | eval | none | E 정답 유일 | 94.1% | 100.0% | +5.9%p | ✅ |
| gms | all | eval | none | C must 재현율 | 36.8% | 35.0% | -1.8%p | ❌ |

## 쌍 비교 (v2 vs 기준선, 순서 바꿔 2회, 엇갈리면 무승부)
| 공급자 | 단계 | 분할 | 오염 | 저장소 | v2 승 | 기준선 승 | 무승부 | 엇갈림 | 승률 | 개요 | 파일 | 흐름 | 퀴즈 |
```

## 4. DB 변경

- Flyway: 없음
- 사용 테이블: 없음 (채점기는 Docker·DB가 필요 없다)

## 5. 프론트엔드

없음.

## 6. LLM (AI 기능만)

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | 채점기 판정 3종 추가: D 기준표, E 기준표, 쌍 비교. 앱 `LlmStage`에 판정 단계를 넣지 않는다 (E-1과 같이 기존 `OVERVIEW`·`FILE`·`FLOW`·`QUIZ` 값으로 요청) |
| 프롬프트 파일 | `backend/src/test/resources/prompt-eval/judge/rubric-level.md`·`rubric-quiz.md`·`pairwise.md`. 수준 기준은 기획서 6.1절 문장(기존 `level.md`와 같은 문장)에 수준별 1·3·5점 기준 문장을 더한다. 쌍 비교는 "길이·항목 수로 고르지 말 것", "의도한 수준의 독자에게 더 정확하고 더 도움이 되는 쪽", 차이가 없으면 `tie`. 파일에 라벨·eval 내용 없음 |
| 입력 | D 기준표: key 하나의 수준별 출력 텍스트(id = 수준) + 수준 기준표·점수 기준. E 기준표: 수준 하나의 퀴즈 세트(문항 번호, 개념, 문항, 보기 0~3, 정답 번호, 해설). 쌍 비교: key 하나의 수준별 쌍 (id = 수준, 각 쌍에 A·B 텍스트, 의도한 수준) |
| 출력 JSON | D 기준표 `{"items":[{"id":"senior","score":4}]}` · E 기준표 `{"items":[{"no":1,"grounding":4,"distractors":3,"explanation":5}]}` · 쌍 비교 `{"pairs":[{"id":"junior","winner":"A"}]}` (`A`·`B`·`tie`). 판정이 객체 없이 항목 배열만 내도 같은 항목으로 읽는다 (12-02 dev 실호출에서 `gemini-3.5-flash-lite`가 그렇게 답해 묶음이 빠졌다. 항목 검사는 그대로). 실패한 판정의 응답 앞 300자·오류는 `details.rubricFailures`·`pairwiseFailures`에만 남긴다 (AC10). E-1 판정기(D 수준 구분·B 금지 사실·E 정답 유일)도 #312로 같은 방식(`levelFailures`·`forbiddenFailures`·`quizFailures`, 콘솔 출력 없음)으로 맞췄다 |
| 판정의 한계 | 판정 입력에 소스 코드가 없다. 프롬프트는 "설명끼리 모순되거나 일반적으로 틀린 내용"만 감점하게 하고, 코드를 봐야 아는 사실로는 가르지 않게 한다 (12-02 리뷰). 코드 대조는 기계 지표(B 없는 경로·심볼, 근거 유효율)와 라벨 지표(B 금지 사실, C)가 맡는다 |
| 판정 모델 | Gemini (`LiveLlmClients.gemini`, EV-1과 같은 `gemini-3.5-flash-lite` 설정). 생성 모델 GMS와 다른 계열 |
| Mock fixture | 테스트는 판정 응답을 가짜 `LlmClient`(프롬프트 내용을 보고 응답)로 준다. 앱 `llm-fixtures/` 변경 없음 |
| 텍스트 추출 | 개요·흐름 텍스트는 `LevelJudge`와 같은 함수를 공유한다 (`EvalTexts`로 옮김). 파일은 기준표·쌍 비교용 `fileTextFull`(새 필드 포함)과 수준 판정용 `fileText`(지금 그대로)를 나눈다 |
| 비용 | 저장소 하나 `all` × 3수준, key K개(개요 1 + 파일 + 흐름, EV-1 기준 약 9~14)일 때 추가 판정 = D 기준표 K + E 기준표 3 + 쌍 비교 2 × (K + 3). 약 35~50회/저장소. EV-2 9개 저장소: v2 약 320~450회 + v1 재채점 기준표 약 110~150회 (+ 기존 판정). `-PpauseMs=4000`이면 판정만 약 40~50분 |

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `RubricJudgeTest#AC1_key마다_한_번_수준별_1에서_5점을_받는다`, `#AC1_파일은_새_필드까지_판정에_보낸다`, `#AC1_수준_하나_보고서도_채점한다`, `LevelJudgeTest`(기존, 입력 불변 green) | 단위 (가짜 판정 클라이언트) |
| AC2 | `RubricJudgeTest#AC2_퀴즈_세트마다_세_기준_점수를_받는다` | 단위 |
| AC3 | `RubricJudgeTest#AC3_형식_오류는_한_번_더_묻고_빼고_센다`, `#AC3_범위_밖_점수는_형식_오류다` | 단위 |
| AC4 | `PairwiseJudgeTest#AC4_같은_fixture와_공급자의_기준선을_고른다`, `#AC4_한쪽에만_있는_단위는_unmatched로_센다`, `#AC4_기준선이_없으면_기준선_없음` | 단위 (합성 v1·v2) |
| AC5 | `PairwiseJudgeTest#AC5_두_번_같은_쪽이면_승_엇갈리면_무승부`, `#AC5_형식_오류_key는_빼고_센다`, `#AC5_승률은_무승부를_반으로_센다` | 단위 |
| AC6 | `PairwiseJudgeTest#AC6_프롬프트에_버전과_모델_이름이_없다`, `#AC6_같은_seed면_순서가_같고_두번째는_반대다` | 단위 |
| AC7 | `EvalSummaryTest#AC7_기준선_대비_표는_허용폭을_판정_지표에만_쓴다`, `#AC7_낮을수록_좋은_지표는_줄어야_통과`, `#AC7_기준선_값이_없으면_대시와_안내`, `#AC7_쌍_비교_표를_그룹별로_낸다` | 단위 |
| AC8 | `EvalGraderTest#AC8_판정을_끄면_기준표와_쌍_비교를_건너뛴다` | 단위 |
| AC9 | `EvalGraderTest#AC9_판정_예상_호출_수를_종류별로_센다` | 단위 |
| AC10 | `EvalSummaryTest#AC10_요약에_라벨_내용이_나오지_않는다`(기존, 새 표 포함으로 확장), `EvalGraderTest#AC10_기준표와_쌍_비교_세부는_details에만_있다`, #312 뒤 `LevelJudgeTest`·`ForbiddenJudgeTest`·`QuizCheckTest#E2_AC10_*`(판정 실패는 `details.*Failures`에만, 콘솔 없음) | 단위 |
| AC11 | `EvalFixturesTest#AC11_테스트_fixture는_dev_분할에서만_만든다`(기존, v1 합성 보고서 포함) | 단위 |

## 8. 범위 밖

- EV-2 실행·점수 공유와 산출물 08 v2 결과 작성 (B, 12/12~12/13)
- 기존 `LevelJudge`(수준 맞히기)·`QuizCheck` 정답 유일 판정의 입력·로직 변경 (F-27b AC11로 기준선과 비교 가능하게 둔다)
- 판정 모델 여러 개 다수결, 사람 평가 표본, 판정 모델 자체의 정확도 검증
- 라벨 없이 판정 LLM이 사실성(B)을 문장 단위로 자유 판정하기 (E-1 범위 밖 그대로)
- 쌍 비교로 v2 합격 여부를 정하는 하한 (승률은 보고만 한다. 합격선은 기획서 6.1절 절대 하한 + 기준선 대비)
- 앱 프롬프트·러너(`EvalPipeline`) 변경, 추천(recommend) 단계 평가
- 기준선 v1 보고서를 새로 만드는 일 (아래 9절, B 확인)

## 9. 결정 필요

1. **(B 확인, 구현을 막지 않음)** EV-2 쌍 비교의 기준선은 EV-1 원 보고서(11-27, `js-ssafy`의 `.harness/prompt-eval/ev1-20261127-v2/`, gitignore)다. 다시 채점에는 원 보고서와 그 `fixtureZip`(또는 `.harness/prompt-eval/repos/`의 같은 이름 ZIP)이 함께 있어야 한다 (`EvalGrader.sources`가 ZIP을 다시 읽는다). 없으면 v1을 F-27b 전 develop(`eb5922e5`)에서 다시 실행해야 하고 GMS 약 270회가 든다 (그 경우 선별은 F-26b 뒤라 EV-1과 다르다).
   - 12-01 김준섭 답: 평가 세트 원격 HEAD `3ab0db0` 그대로(뒤 커밋 0), 라벨 같음. EV-1은 develop `5b96f367`(11-27 11:06 #237, `38aa2c39`까지 backend 변경 없음). **v1 재채점은 B가 E-2 머지 뒤 12/08~12/09에 먼저 한다** (로드맵 EV-1r, EV-2는 v2 실행·채점만).
   - 12-01 21:56 김준섭 2차 답: fixture ZIP은 `3ab0db0`에서 **다시 만들 수 있다** (ZIP이 없어도 v1 재실행 270회는 필요 없음). DS-03-02 보고서는 08:59 시범(`9031e8f0`, K-3a 전 시드 목록) 보고서를 다시 채점만 했을 가능성이 높다 (js-ssafy에서 생성 시각으로 확정). `9031e8f0`과 `5b96f367` 사이에는 시드 카탈로그(`R__seed_concepts.sql`, K-3a)와 러너 #221 수정이 있어, 시범 보고서면 그 저장소의 개념·퀴즈 쌍 비교에 프롬프트 차이와 카탈로그 차이가 섞인다 (개요·파일·흐름은 영향 없음).
   - **결정 (12-01, 김동환·김준섭 추천)**: 시범 보고서로 확정되면 **(가) DS-03-02만 develop `5b96f367`에서 다시 실행**한다 (GMS 약 33회, 사람 승인 실행). 그러면 9개 보고서가 같은 코드·시드 목록이 된다. E-2와 상관없으므로 확정되는 대로 **EV-1r 전(12/02~12/07)에 B가 미리** 하고, EV-1r에서는 이 보고서로 다시 채점한다. 시범 것이 아니면 하지 않는다. AC4는 바꾸지 않는다 (제외 옵션 없음). 고르지 않은 안: 그대로 두고 08에 적기, 그 저장소의 개념·퀴즈 쌍만 빼기(AC4 옵션 추가).
   - 12-01 Gemini 한도 (김동환 결제 키, AI Studio 확인): **Tier 1(유료, 사용량 과금)**, `gemini-3.5-flash-lite` RPM 4K · TPM 4M · RPD 150K (프로젝트 단위, 같은 키를 쓰는 실행은 나눠 쓴다). 지난 28일 최대 사용은 RPM 51 · TPM 83.92K · RPD 1.33K. 보고서 하나의 판정은 key 수(개요 1 + 파일 최대 30 + 흐름)에 비례해 D 기준표 1회·쌍 비교 2회씩 + 수준 3개분이라 9개 보고서 전부도 하루 수천 회 이내 → **한도 때문에 EV-1r·EV-2 기간을 바꿀 필요 없음**. 정확한 호출 수는 구현 뒤 AC9 출력으로 확인한다. 한도 걱정은 없지만 호출마다 과금되므로 실호출은 지금처럼 사람 승인으로만 한다.
   - **아직 빈칸 (구현을 막지 않음)**: 원 보고서·ZIP 개수 (js-ssafy).
   - **12-02 결과 (김준섭)**: 원 보고서는 js-ssafy에만 있어 쓰지 않았다. GMS 키 만료(12-09) 전에 js-home에서 v1(`5b96f367`, DS-02-10 제외 8개)·v2(9개)를 다시 실행해 채점했다 → 위 DS-03-02 시범 보고서 문제도 사라짐(9개가 같은 코드·시드 목록). 채점 중 `LevelJudge`·`ForbiddenJudge`가 배열만 온 응답을 형식 오류로 빼던 것을 `RubricJudge.items`와 같은 규칙으로 고쳤다. 점수는 08 1.3절 4차 평가.

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/E-2-rubric-pairwise`
- [x] Flyway 마이그레이션 (없음)
- [x] 텍스트 추출을 `EvalTexts`로 옮기기 (`LevelJudge` 입력 불변, 기존 테스트 green)
- [x] 합성 v1 보고서 (DS-02-01, `synthetic/reports/`에 기존 v2 보고서를 고쳐 만든다. 파일 행 새 필드 없음, 파일 하나·흐름 하나는 한쪽에만)
- [x] 판정 프롬프트 3개 (`judge/rubric-level.md`·`rubric-quiz.md`·`pairwise.md`)
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] `RubricJudge`·`PairwiseJudge` + `EvalGrader`·`PromptGradeRunner`(`-Pbaseline`, 예상 호출 수)·`EvalSummary`(기준선 대비·쌍 비교 표) (green)
- [x] `prompt-evaluator` 에이전트(명령·호출 수·`-Pbaseline`), `docs/산출물/08` 평가 방법(지표 설명), `09-데이터셋.md` DS-04 사용 기능
- [x] dev 실호출 확인 (사람 승인, F-27b v2 dev 보고서 DS-02-01, Gemini만 3회 × 43호출): 1차 D 8 key 중 5개·E senior 세트가 빠짐 → 2차에서 응답이 최상위 배열임을 확인 → 3차 빠짐 0 (D 기준표 24/24, E 24/24). 쌍 비교는 dev v1 보고서가 없어 EV-1r에서 처음 실호출
- [x] reviewer 지적 사항 반영 (반드시 수정 1: `promptGrade` 태스크가 `-Pbaseline`을 넘기지 않음. 권장 8건 반영, 무시 가능 1건 → #312)
- [x] PR CI 초록
- [x] 상태 DONE (PR #313, 완료 표시는 머지 직전 커밋)

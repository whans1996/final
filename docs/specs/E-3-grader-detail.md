# E-3 평가 채점기 보강 (EV-3 전: D 혼동·D 새 필드·B 단계·E 비유일 문항)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #331) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | E-3 (로드맵 B, 12/03 (계획 12/03~12/04), 의존 E-2. EV-3 12/15 전) |
| 우선순위 | T1 (EV-3과 같다. 기획서 7.4b, NF-04 검증 트랙) |
| 영역 오너 | B 김준섭 (12-03 김동환 답장으로 B가 맡음). 코드 `prompteval`은 A 김동환 영역이라 PR 본문에서 @whans1996를 멘션하고 머지 전에 확인받는다 |
| 관련 필수 요구사항 | NF-04 (AI 품질 평가), 산출물 08 |
| 의존 spec | E-1(러너·채점기, `docs/specs/E-1-eval-runner-grader.md`), E-2(기준표·쌍 비교·기준선 대비 표, `docs/specs/E-2-rubric-pairwise.md`), F-27b(AC11 `LevelJudge` 입력 불변) |
| 관련 이슈 | 없음 |
| 승인 | 김준섭 2026-12-03 |

## 1. 목적

EV-2(v2)에서 D 수준 구분이 내려가고 B 금지 사실이 늘었고, E 정답 유일률이 기대만큼 오르지 않았다. 하지만 지금 채점기는 **맞힌 수·합계만** 남겨서 왜 그런지 볼 수 없다 (EV-3 사전 분석 1절, 커밋하지 않은 `.harness/ev3-prep.md`).

- D: 어느 수준을 어느 수준으로 헷갈렸는지(혼동 행렬)와 단계별 정확도가 없다. 또 D는 F-27b AC11 결정에 따라 파일의 `role`+`explanation`만 본다. 그래서 v2 새 필드(`whyThisWay`·`commonMisconception`)가 수준 구분에 도움이 되는지 모른다. 사용자는 화면에서 이 필드도 읽는다.
- B: 금지 사실을 말한 것이 개요·파일·흐름·개념·퀴즈 중 어느 단계 출력인지 모른다.
- E: 정답 유일 실패 문항이 정답이 없어서인지, 여럿이어서인지, `answerIndex`와 달라서인지 모른다.

E-3은 이 넷을 채점기에 더한다. EV-3(12/15)은 새 키로 v2를 **다시 채점만 해서** 원인 가설을 확인한 뒤 프롬프트를 고친다. E-3 자체는 LLM을 부르지 않는다 (크레딧 0).

**블라인드 분업**(E-1·E-2와 같다): 테스트는 가짜 판정 클라이언트(`FakeJudge`)와 dev(DS-02-01)로 만든 합성 보고서·라벨로만 돈다. 이 spec·테스트·PR에는 eval 저장소·라벨·EV 보고서 내용이 들어가지 않는다.

## 2. 수용 기준 (Acceptance Criteria)

> 코드는 `backend/src/test/java/com/vibenote/prompteval/`. 아래 테스트는 모두 `test`에서 가짜 판정 클라이언트로 돈다 (`@Tag("live")`·`prompt-eval` 아님).

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 개요·파일·흐름이 있는 3수준 보고서를 | 판정을 켜고 채점하면 | `D`에 지금 값(`accuracy`·`judged`·`excluded`·`groups`·`judge`)이 **같은 판정 응답이면 같은 값**으로 남고, 다음이 더해진다. `confusion`: 정답 수준 → 판정 수준 → 개수(3×3, 0도 적는다). `byStage`: `overview`·`file`·`flow`마다 `judged`·`correct`·`accuracy`. 혼동 행렬 대각선 합 = 맞힌 수, 전체 합 = `judged`다. 출력마다 `{key, stage, level, guess}`는 `details.levelGuesses`에만 남긴다 |
| AC2 | 파일 행에 `whyThisWay`나 `commonMisconception`이 있는 (v2) 보고서를 | 판정을 켜고 채점하면 | `D.full`에 `accuracy`·`judged`·`excluded`·`calls`가 있다. 파일 묶음 중 어느 수준이든 `fileTextFull` ≠ `fileText`인 묶음만 새 필드를 넣은 텍스트로 **한 번 더** 판정하고(`calls`에 센다), 나머지 묶음(개요·흐름·새 필드 없는 파일)은 AC1 판정 결과를 그대로 쓴다. 다시 판정한 묶음의 출력별 결과는 `details.levelGuessesFull`에만 남긴다. 기존 `D.accuracy` 입력은 `fileText` 그대로다 (F-27b AC11) |
| AC3 | 새 필드가 없는 (v1) 보고서를 | 판정을 켜고 채점하면 | `D.full.calls`가 0이고 `D.full.accuracy` = `D.accuracy`다 (추가 호출 없음) |
| AC4 | 금지 문장이 있는 라벨과 보고서를 | 판정을 켜고 채점하면 | 금지 사실 판정 입력이 단계 절로 나뉜다: `[overview]`, 파일마다 `[file]`, 흐름마다 `[flow]`, `[concept]`, `[quiz]`, 나머지 텍스트 필드 `[other]`. 절 머리에는 경로·endpoint를 넣지 않고, 절 본문을 합치면 지금 `outputText`와 같은 문장 집합이다 (`NOT_TEXT` 제외, 퀴즈는 정답 보기만). 판정 응답 `{"made":[{"no":1,"stages":["file"]}]}`를 읽고, `B.forbiddenByStage`에 단계별 개수(`overview`·`file`·`flow`·`concept`·`quiz`·`other`·`unknown`, 한 주장이 여러 단계면 각 단계에 하나씩)를 더한다. `B.forbiddenHits`(수준별 서로 다른 번호 수의 합)·`forbiddenChecked`·`forbiddenExcluded`의 뜻과 판정 호출 수(수준마다 한 번)는 그대로다. `details.forbiddenHits` 항목은 `{level, no, stages, claim}`이 된다 |
| AC5 | 금지 사실 판정 응답이 | 번호만 있으면(`{"made":[1]}` 또는 `[1]`) | 그 주장은 `stages: ["unknown"]`로 센다. `stages`가 비었거나 그 수준 판정 입력에 없는 절 이름(모르는 단계 포함, 12-03 리뷰 반영)이거나, 같은 번호가 두 번이거나, 번호가 범위 밖이면 형식 오류로 보고 한 번 더 묻는다. 또 실패하면 지금처럼 그 수준을 빼고 `forbiddenExcluded`에 센다 |
| AC6 | 퀴즈가 있는 보고서를 | 판정을 켜고 채점하면 | `E.answerIssues`에 `none`(정답으로 볼 보기 없음)·`multiple`(둘 이상)·`mismatch`(하나지만 `answerIndex`와 다름) 개수가 있고, 세 값의 합 = 판정한 문항 수 − 정답 유일 문항 수다. 문항마다 `{key: "<수준> <번호>", correct, answerIndex}`는 `details.quizNonUnique`에만 남긴다. `uniqueAnswer`·`excluded`는 그대로다 |
| AC7 | Gemini 키가 없거나 `-Pjudge=none`이면 | 채점하면 | `D`는 지금처럼 `"판정 건너뜀"`(새 항목 포함)이고 `E.answerIssues`도 `"판정 건너뜀"`이다. LLM을 부르지 않는다. 판정 예상 호출 출력에 `수준 판정(새 필드)`(= AC2에서 다시 판정할 파일 묶음 수)이 더해지고, 다른 종류의 수는 그대로다 |
| AC8 | `-Pbaseline=<기준선 채점 폴더>`로 폴더를 채점하면 | `summary.md`를 쓸 때 | 지표 표와 기준선 대비 표에 `D 수준 구분(새 필드)` 열(비율, 판정 지표, 허용폭 3%p)이 더해진다. 기준선 `*-grade.json`에 값이 없으면 `-`다. 또 그룹(공급자 × 단계 × 분할 × 오염)별 합계 절 두 개가 더해진다. ① **D 수준 혼동**: 정답 → 판정 9칸 개수와 단계별 정확도 ② **B 금지 사실 단계별**: 단계별 개수. 둘 다 개수·비율만 쓴다. 기준선이 E-3 전 채점기 결과(`B.forbiddenByStage` 없음)면 B 금지 사실은 바로 비교되지 않으니 기준선을 다시 채점하라는 안내를 낸다 (12-03 리뷰 반영) |
| AC9 | 채점 결과의 | `scores`·콘솔·`summary.md`에는 | 점수·개수만 있다. key(eval 파일 경로·endpoint), 금지 문장, 문항별 판정은 `details`에만 남는다 (E-1 AC10, #312). 테스트는 합성 라벨의 금지 문장과 파일 경로가 `summary.md`·`scores`에 없는지 확인한다 |
| AC10 | 이 항목의 테스트 보고서·라벨은 | `split`을 확인하면 | 기존 dev(DS-02-01) 합성 보고서와 테스트 안에서 만든 최소 JSON만 쓴다. eval 분할(DS-02-05~10·DS-03·DS-04)을 열지 않는다 (절대 규칙 11) |
| AC11 | PR을 올리면 | 문서를 보면 | `docs/로드맵.md` E-3 행(B, 12/03~12/04, 의존 E-2)과 EV-3 의존에 E-3, 04 WBS·05 간트 E-3 행, 결정로그 12-03 행(채점기 보강 B 담당, D 새 필드는 별도 지표, B 단계 표시는 한 호출·프롬프트 변경)이 있다. 08 평가 절에 새 출력(혼동 행렬·새 필드 D·단계별 금지 사실·비유일 유형)과 "B 금지 사실 프롬프트가 바뀌어 EV-3에서는 v1·v2를 E-3 채점기로 다시 채점해 비교한다"를 적는다. PR 본문에 @whans1996 멘션과 `Roadmap: E-3`이 있다 |

## 3. API 계약

없음 (테스트 소스 채점기만).

## 4. DB 변경

없음.

## 5. 프론트엔드

없음.

## 6. LLM (AI 기능만)

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | 채점기 판정만 바꾼다. 앱 프롬프트·스키마·fixture는 그대로다 |
| 프롬프트 파일 | `backend/src/test/resources/prompt-eval/judge/forbidden.md`만 바꾼다: 출력이 단계 절로 나뉜다는 설명, 응답 형식 `{"made":[{"no":1,"stages":["file"]}]}` (단계는 그 주장을 한 절의 머리 이름, 여럿 가능). 고르는 기준 문장(부정·언급 없음은 고르지 않음, 비슷한 단어만으로 고르지 않음)은 그대로 둔다. `level.md`는 그대로 (AC2는 입력 텍스트만 다르다) |
| 출력 JSON | 금지 사실 `{"made":[{"no":1,"stages":["file","quiz"]}]}` (번호만 와도 읽는다, AC5). 수준 판정·정답 판정 응답 형식은 그대로 |
| 판정 모델 | 그대로 (Gemini `gemini-3.5-flash-lite`, E-1·E-2) |
| Mock fixture | 앱 `llm-fixtures/` 변경 없음. `FakeJudge`가 새 금지 사실 형식으로 답하게 한다 |
| 비교 가능성 | D `accuracy`는 입력이 같아 v1·v2 점수와 바로 비교된다. **B 금지 사실은 프롬프트가 바뀌므로** EV-3에서 버전을 비교할 때는 v1·v2 보고서도 E-3 채점기로 다시 채점한다 (생성 GMS 0, 판정 Gemini만) |
| 비용 | E-3 구현·테스트는 0. EV-3 재채점 때 추가 판정 = 저장소마다 새 필드가 있는 파일 묶음 수(v2 약 5~10, v1 0). 금지 사실·정답 판정 호출 수는 그대로다 |

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `LevelJudgeTest#AC1_*` (FakeJudge가 일부러 틀리게 답해 혼동 행렬·단계별 값 확인, 기존 accuracy 불변) | 단위 |
| AC2·AC3 | `LevelJudgeTest#AC2_*`·`#AC3_*` (v2 합성 보고서 새 필드 묶음만 추가 호출, v1은 0) | 단위 |
| AC4·AC5 | `ForbiddenJudgeTest#AC4_*`·`#AC5_*` (절 머리·절 본문 합 = `outputText` 문장 집합, 새 형식·번호만·형식 오류) | 단위 |
| AC6 | `QuizCheckTest#AC6_*` (정답 없음·여럿·불일치 세 경우) | 단위 |
| AC7 | `EvalGraderTest#AC7_*` (판정 끔 → 호출 0·건너뜀, 예상 호출에 새 종류) | 단위 |
| AC8·AC9 | `EvalSummaryTest#AC8_*`·`#AC9_*` (새 열·두 절, 기준선에 값 없음 `-`, 라벨 문장·경로 없음) | 단위 |
| AC10 | `EvalFixturesTest` (기존 검사 범위 그대로 통과) | 기존 |
| AC11 | PR 리뷰 (`reviewer`) | 리뷰 |

## 8. 범위 밖

- 실제 판정 실행(재채점)과 혼동 행렬 해석: EV-3(12/15~, 새 키).
- 프롬프트(`prompts/`) 수정: EV-3.
- D 기준표·E 기준표·쌍 비교(`RubricJudge`·`PairwiseJudge`) 변경.
- D 판정 입력을 새 필드로 **바꾸기** (F-27b AC11을 지키고 별도 지표로만 더한다, 12-03 사용자 선택).
- 금지 사실을 단계마다 따로 판정하기 (호출 약 4배, 12-03 사용자 선택에서 제외).

## 9. 결정 필요

- 없음 (12-03 사용자 선택: D 새 필드는 별도 지표 `D.full`, B 단계는 한 호출에 단계 절 표시)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/E-3-grader-detail`
- [x] AC별 실패 테스트 작성 (red 확인: AC1~AC3. AC4~AC9는 테스트와 구현을 같이 쓰고 패키지 전체 green으로 확인)
- [x] 구현 (green): `LevelJudge`(AC1~AC3), `ForbiddenJudge`·`forbidden.md`·`EvalGrader.NOT_TEXT`(AC4·AC5), `QuizCheck`(AC6), `EvalGrader` 예상 호출(AC7), `EvalSummary`(AC8·AC9). `FakeJudge`는 금지 사실에 빈 목록으로 답해 새 형식에서도 유효해 고치지 않음. 기존 `RubricJudgeTest#AC1_파일은_새_필드까지_판정에_보낸다`의 "수준 판정 입력 불변" 검사는 기존 D 호출로 좁힘 (AC2로 D.full 호출에는 새 필드가 들어감)
- [x] `node scripts/verify.mjs be` 통과 (`all` 통과, pre-push BE 전체)
- [x] reviewer 지적 사항 반영 (반드시 수정 1·권장 3)
- [x] 문서 반영 (AC11: 로드맵·WBS·간트·결정로그는 승인 커밋, 08 1.3절 4차 평가 뒤 E-3 항목)
- [x] PR #331 CI 초록, Codex COMPLETE (902db6d), @whans1996 멘션
- [x] 상태 DONE (머지 직전 완료 표시)

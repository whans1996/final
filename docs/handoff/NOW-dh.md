# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 20:56 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/E-2-rubric-pairwise

## 현재 기능

**E-2 D·E 기준표(1~5점)·v1/v2 블라인드 쌍 비교·기준선 대비 판정** · 브랜치 `feature/E-2-rubric-pairwise`(push됨) · spec `docs/specs/E-2-rubric-pairwise.md` **APPROVED (김동환 12-01)** · 로드맵 12/02~12/08, 넘겨주기 A→B 12/08

## 진행
- ✅ F-27b PR #311 머지 (12/01 20:11 KST, 로드맵 날짜와 같음)
- ✅ E-2 spec 초안: AC1~AC11, 결정 4개(사용자 선택, 모두 추천안) → 결정로그 12-01 행, 기획서 6.1절 v2 합격선 허용폭 문장
- ✅ spec 승인 커밋·push (`docs(E-2): spec 승인`) · EV-1r 로드맵·WBS·간트·결정로그 (김준섭 제안)

## 바로 다음 할 일
1. `/clear` 후 `/implement E-2` (Opus/high)부터 시작
2. 구현 순서: `EvalTexts` 분리(LevelJudge 입력 불변) → 합성 v1 보고서(`backend/src/test/resources/prompt-eval/synthetic/reports/`, DS-02-01) → `RubricJudgeTest`·`PairwiseJudgeTest`·`EvalSummaryTest#AC7_*` red → `RubricJudge`·`PairwiseJudge`·`EvalSummary` 기준선 대비 표·`PromptGradeRunner -Pbaseline`
3. 김준섭 답 일부 받음 (12-01, spec 9절): 평가 세트 `3ab0db0`·라벨 그대로, EV-1 = develop `5b96f367`, v1 재채점은 B가 EV-1r(12/08~12/09, 로드맵 추가). **빈칸 재질문 보냄**(원 보고서·ZIP 개수, DS-03-02가 08:59 시범 `9031e8f0` 것인지와 처리 안 가/나/다, Gemini RPD·RPM) → 답을 spec 9절·결정로그에 반영

## 막힌 점 / 결정 필요
- 없음. spec 9절 B 확인은 구현을 막지 않음

## 주의
- 앱 코드·API·DB 변경 없음 (prompteval 테스트 소스만). `LevelJudge`·`QuizCheck` 입력 불변 (F-27b AC11)
- 판정 실호출(Gemini)은 사람 승인 시 dev DS-02-01만. eval 금지
- 이번 주 A 항목 6개 중 F-27b ✅, 남은 E-2·T-1·I-1b·I-2·K-2. 12/08 중간 점검

# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-02 16:18 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-1r-v1-regrade

## 현재 기능

**EV-1r v1 재채점 + EV-2 v2 채점** · 브랜치 `feature/EV-1r-v1-regrade` · 로드맵 EV-1r 12/08~09·EV-2 12/12~13 (실행 12/02로 당김, A 동의) · spec `docs/specs/E-2-rubric-pairwise.md` 9절 · 절차 `.claude/agents/prompt-evaluator.md` "EV-1r 절차"

## 진행

- ✅ GMS 실행 (김준섭 키, 잔여 약 400, 12-09 만료): v2 9개 `.harness/prompt-eval/ev2-20261202/`, v1 8개 `ev1r-20261202/` (`5b96f367` worktree `../final-v1`). DS-02-10은 v1 제외(크레딧) → 기준선 비교 8개
- ❌ Gemini 무료 키 채점: 하루 한도 429로 무효 → 사용자가 `~/.vibenote/.env` Gemini 키를 **김동환 유료 키**로 바꿈 (과금은 사용자 결정으로만)
- ❌ v1 1차 채점(유료 키, 751회): 429 0건이나 D 수준 구분이 보고서마다 10%↑ 빠짐 → 원인: `LevelJudge.parse`가 최상위 배열 응답을 못 읽음
- ✅ `a051daef` fix(E-2): `LevelJudge.parse`가 `RubricJudge.items(root,"items")` 사용, `LevelJudgeTest#AC7_판정_응답이_최상위_배열이어도_읽는다`. prompteval 테스트 통과. **A 영역 → PR에 @whans1996 멘션**

## 바로 다음 할 일

1. 사용자 승인 대기: 김동환 유료 키로 v1 재채점(약 750) → 통과(뺀 수 ≤10%, 429 0)하면 v2 채점(약 1,390). 명령: `cd backend && ./gradlew promptGrade --console=plain -Preport=../.harness/prompt-eval/ev1r-20261202 -Plabels=/Users/joonseobkim/git/final/data/raw/eval/labels -Pjudge=gemini -Pseed=42 -PpauseMs=1000` → v2는 `-Preport=…/ev2-20261202 -Pbaseline=../.harness/prompt-eval/ev1r-20261202`. 실행은 `prompt-evaluator`
2. 집계: *Failures 종류(429·503·형식), "EV-1r 절차" 4단계 뺀 수 명령
3. docs PR (`Roadmap: EV-1r`, Closes #315, @whans1996 LevelJudge): 08 EV-1r 소절(재실행·DS-02-10 제외), 로드맵 EV-1r·EV-2 날짜, E-2 spec 9절, 결정로그 12-02. 묶음 폴더 `ev1r-b*`·`ev2-b*` 삭제, `git worktree remove ../final-v1`

## 막힌 점 / 결정 필요

- 유료 키 재채점 승인 (auto mode가 승인 없이 막음)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 보고서는 gitignore, js-home에만 있다

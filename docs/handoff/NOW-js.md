# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-02 14:56 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-1r-v1-regrade

## 현재 기능

**EV-1r v1 재채점 + EV-2 v2 실행 (GMS 만료 12/09 전 집 PC에서)** · 브랜치 `feature/EV-1r-v1-regrade` · 로드맵 EV-1r 12/08~09·EV-2 12/12~13 (실행만 12/02로 당김, 12-02 A 동의) · spec `docs/specs/E-2-rubric-pairwise.md` 9절 · 절차 `.claude/agents/prompt-evaluator.md` "EV-1r 절차"

## 진행

- 12-02 결정(A 동의): 교육장 원 보고서는 쓰지 않는다. 김준섭 GMS 키(잔여 20,807, 만료 12-09 18:00)로 v1·v2를 js-home에서 모두 다시 실행
- ✅ v2 9개 (develop, `.harness/prompt-eval/ev2-20261202/`) 약 12,177 크레딧
- ✅ v1 8개 (`5b96f367` worktree `../final-v1`, `.harness/prompt-eval/ev1r-20261202/`) 약 8,185 크레딧. **DS-02-10은 크레딧 부족으로 v1 제외**(사용자 결정) → 기준선 비교·쌍 비교는 8개, v2 절대 하한은 9개
- GMS 잔여 약 400. 17개 보고서 모두 fixtureZip 존재 확인

## 바로 다음 할 일

1. **Gemini 무료 키(김준섭, 과금 금지)로 날짜별 묶음 채점** (하루 한도 약 500, 17:00 KST 초기화). 12-02 1차 전체 채점은 429로 무효. 묶음 폴더 `.harness/prompt-eval/<묶음>`: 12/02 ev1r-b1(376) · 12/03 ev1r-b2(375) · 12/04 ev2-b1(345) · 12/05 ev2-b2(332) · 12/06 ev2-b3(340) · 12/07 ev2-b4(370). 명령 `promptGrade -Preport=../.harness/prompt-eval/<묶음> -Plabels=<eval labels> -Pjudge=gemini -Pseed=42` (ev2는 `-Pbaseline=../.harness/prompt-eval/ev1r-b1`·`b2` 중 해당 v1 묶음)
2. 묶음마다 *Failures 종류(429·503·형식)와 뺀 수 10% 확인. 429가 나오면 한도 재추정
3. 다 끝나면 묶음별 grade를 합쳐 점수 표 (채점기에 재사용 기능 없음: 다시 돌리면 전부 재판정). 기준선 비교는 8개 공통
4. docs PR (`Roadmap: EV-1r`, Closes #315): 08 EV-1r 소절, 로드맵 EV-1r·EV-2 날짜, E-2 spec 9절, 결정로그 12-02. 끝나면 `git worktree remove ../final-v1`

## 막힌 점 / 결정 필요

- 없음 (Gemini는 무료 키만, 과금 절대 금지)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 보고서는 gitignore. js-home에만 있다

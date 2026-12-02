# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-02 17:49 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-1r-v1-regrade

## 현재 기능

**EV-1r v1 재채점 + EV-2 v2 채점** · 브랜치 `feature/EV-1r-v1-regrade` · 로드맵 EV-1r 12/08~09·EV-2 12/12~13 (실행 12/02로 당김, A 동의) · spec `docs/specs/E-2-rubric-pairwise.md` 9절 · 절차 `.claude/agents/prompt-evaluator.md` "EV-1r 절차"

## 진행

- ✅ GMS 실행 (김준섭 키, 잔여 약 400, 12-09 만료): v2 9개 `.harness/prompt-eval/ev2-20261202/`, v1 8개 `ev1r-20261202/` (`5b96f367` worktree `../final-v1`). DS-02-10은 v1 제외(크레딧) → 기준선 비교 8개
- ❌ Gemini 무료 키 채점: 하루 한도 429로 무효 → 사용자가 `~/.vibenote/.env` Gemini 키를 **김동환 유료 키**로 바꿈 (과금은 사용자 결정으로만)
- ✅ 판정기 수정 (A 영역, PR에 @whans1996): `a051daef` LevelJudge·`878d16db` ForbiddenJudge가 최상위 배열 응답을 읽음 (`RubricJudge.items`), 테스트 `LevelJudgeTest#AC7_판정_응답이_최상위_배열이어도_읽는다`·`ForbiddenJudgeTest#AC6_판정_응답이_최상위_배열이어도_읽는다`
- ✅ v1 재채점(김동환 선불 키, 사용자 승인): 429 0, D·E 뺀 수 0, B 금지 `[]` 4건만 빠짐(B 합계는 같음) → 기준선 `ev1r-20261202` 확정

## 바로 다음 할 일

1. ✅ v2 채점 완료 (12-02 17:4x, 37분, 뺀 수 전부 0, 실패 형식 3건). summary `ev2-20261202/summary.md`. low 그룹 기준선 대비 표는 v2에 DS-02-10이 섞여 3 vs 4 → 8개 공통으로 다시 집계 필요 (grade.json에서 node로, LLM 호출 없이)
2. 점수 공유: B→A v2 점수 넘겨주기(원래 12/13)를 앞당김. 절대 하한 ❌ 정답 유일(전 그룹)·스키마 최종(high), 기준선 대비 하락 D 수준 구분 -5.6~-7.4%p·B 금지 +2~3건, 상승 D 기준표 +0.4~0.5·쌍 비교 승률 67~71%
3. docs PR (`Roadmap: EV-1r`, Closes #315, @whans1996 LevelJudge): 08 EV-1r 소절(재실행·DS-02-10 제외), 로드맵 EV-1r·EV-2 날짜, E-2 spec 9절, 결정로그 12-02. 묶음 폴더 `ev1r-b*`·`ev2-b*` 삭제, `git worktree remove ../final-v1`

## 막힌 점 / 결정 필요

- 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 보고서는 gitignore, js-home에만 있다

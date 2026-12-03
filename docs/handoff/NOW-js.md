# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 09:19 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/E-3-grader-detail

## 현재 기능

**E-3 평가 채점기 보강 (EV-3 전)** · 브랜치 `feature/E-3-grader-detail` (develop 95c6d94 기준, 아직 push 안 함) · spec `docs/specs/E-3-grader-detail.md` **APPROVED** (12-03) · 로드맵 E-3 12/03~12/04 (새 행, 12-03 A 요청: 채점기 보강은 B가 PR로, `prompteval`은 A 영역이라 PR에 @whans1996 멘션)

## 진행

- ✅ spec 초안 AC1~AC11. 12-03 사용자 선택: D 새 필드는 기존 D 입력(F-27b AC11)을 두고 별도 지표 `D.full`, B 금지 사실은 한 호출에 단계 절(`[overview]`·`[file]`…) 표시
- ✅ 로드맵 E-3 행·EV-3 의존 E-3, WBS·간트 E-3 행, 결정로그 12-03 행 (커밋 전, 승인 커밋에 넣는다)
- ✅ #267 닫음 (PR #270 이후 dh-home pre-push FE 통과 근거)
- SF-2(`feature/SF-2-seed-review-batch2`, develop 합쳐 push함)는 K-3d 머지 대기. A: K-3d ③은 Gemini로 전부 판정, 12/04 전후 일찍 넘길 수 있음 → 그때 SF-2 일정 정함

## 바로 다음 할 일

1. (끝남) spec 승인 커밋·push
2. `/clear` 후 `/implement E-3` (Opus/high): `LevelJudgeTest#AC1_*` 혼동 행렬 red부터 → `LevelJudge.judge`에 `confusion`·`byStage`·`details.levelGuesses`
3. 이어서 AC2·AC3 `D.full`(파일 묶음 `EvalTexts.fileTextFull` ≠ `fileText`만 재판정) → AC4·AC5 `ForbiddenJudge` 단계 절·`forbidden.md`·`FakeJudge` → AC6 `QuizCheck.answerIssues` → AC7 `EvalGrader.judgeCalls` → AC8·AC9 `EvalSummary`

## 막힌 점 / 결정 필요

- 없음. 확인할 것: A 답장의 "✕ 4장 다시 쓴 것까지 판정"이 K-3d에서 A가 ✕ 4장을 다시 쓴다는 뜻이면 SF-2 AC7(✕는 B가 다시 씀)이 바뀐다 → K-3d spec이 올라오면 확인

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다** (E-3 테스트는 FakeJudge·dev 합성 보고서만)
- Gemini 과금 키는 사용자 명시 승인 없이 쓰지 않는다. E-3은 LLM 호출 0

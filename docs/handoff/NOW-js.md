# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 10:10 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/E-3-grader-detail

## 현재 기능

**E-3 평가 채점기 보강 (EV-3 전)** · 브랜치 `feature/E-3-grader-detail` · spec `docs/specs/E-3-grader-detail.md` **APPROVED** (12-03) · 로드맵 E-3 12/03~12/04 · `prompteval`은 A 영역 → PR에 @whans1996 멘션 (12-03 A 요청)

## 진행

- ✅ AC1~AC5: `LevelJudge` 혼동 행렬·단계별·`D.full` (7065b7f), `ForbiddenJudge` 단계 절·`forbiddenByStage` (dfb406c)
- ✅ AC6~AC9: `QuizCheck.answerIssues`·예상 호출 새 종류 (1d2b196), `EvalSummary` 새 열·두 절 (81986dd)
- ✅ AC11 문서: 로드맵·WBS·간트·결정로그(승인 커밋), 08 1.3절 E-3 항목, spec 체크리스트
- ✅ /pr-review: verify all 통과, reviewer 반드시 수정 1(D.full 묶음 순서, 2d5ebb3)·권장 3(97b1ca8) 반영. PR 설명 `.harness/pr-E-3.md` (Roadmap ✅ E-3)
- K-3d spec 확인: AC9에서 **A가 SF-1 ✕ 4장을 다시 씀** → SF-2 AC7 수정 필요

## 바로 다음 할 일

1. 사용자 확인 뒤 `gh pr create --base develop --title "feat(E-3): 평가 채점기 보강 (D 혼동·D 새 필드·B 단계·E 비유일)" --body-file .harness/pr-E-3.md` → CI·Codex 루프 (`node scripts/codex-review.mjs <PR> --request --wait --status`)
2. E-3 뒤 SF-2 브랜치(`feature/SF-2-seed-review-batch2`)에서 spec AC7 고치기: ✕ 4장은 A가 K-3d AC9로 다시 씀 → B는 이해도 판정만. 결정로그 행

## 막힌 점 / 결정 필요

- 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다** (테스트는 FakeJudge·dev 합성 보고서만)
- prompteval은 A 영역 (PR "공통 코드 변경"에 적기). Gemini 과금 키는 사용자 승인 없이 쓰지 않는다

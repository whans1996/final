# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 09:27 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/E-3-grader-detail

## 현재 기능

**E-3 평가 채점기 보강 (EV-3 전)** · 브랜치 `feature/E-3-grader-detail` (push함) · spec `docs/specs/E-3-grader-detail.md` **APPROVED** (12-03) · 로드맵 E-3 12/03~12/04 · `prompteval`은 A 영역 → PR에 @whans1996 멘션 (12-03 A 요청)

## 진행

- 🟡 AC1~AC3 `LevelJudge` 구현 끝 (`confusion`·`byStage`·`levelGuesses`, `D.full`·`levelGuessesFull`, `static fullCalls`). `RubricJudgeTest#AC1_파일은_새_필드까지_판정에_보낸다`의 "수준 판정 입력 불변"을 기존 D 호출로 좁히고 D.full 호출엔 새 필드 확인 (spec AC2 때문)
- 🟡 AC4·AC5 `ForbiddenJudge` 구현 끝 (`sectionedText`, 번호→단계 `parse`, `forbiddenByStage`, details `{level,no,stages,claim}`), `EvalGrader.NOT_TEXT` package-private, `judge/forbidden.md` 새 형식. prompteval 전체 테스트 실행 중 (커밋 전)
- ✅ K-3d spec 확인: AC9에서 **A가 SF-1 ✕ 4장을 다시 씀** → SF-2 AC7 수정 필요

## 바로 다음 할 일

1. green이면 커밋 2개: `feat(E-3): AC1~AC3 …`(LevelJudge·LevelJudgeTest·RubricJudgeTest), `feat(E-3): AC4·AC5 …`(ForbiddenJudge·Test·forbidden.md·EvalGrader) → push
2. AC6 `QuizCheckTest#E3_AC6_*` → `QuizCheck.grade`에 `answerIssues{none,multiple,mismatch}`·`details.quizNonUnique`
3. AC7 `EvalGrader.judgeCalls`에 `수준 판정(새 필드)`=`LevelJudge.fullCalls`, 판정 끔이면 `answerIssues` 건너뜀 → AC8·AC9 `EvalSummary` 새 열·두 절 → AC11 08 문서
4. E-3 뒤 SF-2 브랜치에서 spec AC7 고치기 (✕ 4장은 A가 씀 → B는 이해도 판정만, 결정로그 행)

## 막힌 점 / 결정 필요

- 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다** (테스트는 FakeJudge·dev 합성 보고서만)
- prompteval은 A 영역 (hook 경고 예상됨, PR "공통 코드 변경"에 적기). Gemini 과금 키는 사용자 승인 없이 쓰지 않는다 (E-3은 LLM 호출 0)

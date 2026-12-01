# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 19:46 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-27b-level-rubric

## 현재 기능

**F-27b v2 프롬프트** (수준 기준표·학습 필드·퀴즈 정답 유일 점검·수준별 mock) · 브랜치 `feature/F-27b-level-rubric` · spec `docs/specs/F-27b-level-rubric.md` APPROVED (12-01) · 로드맵 12/02~12/04, 넘겨주기 A→B 12/04

## 진행
- ✅ AC1~AC14 커밋·push. contract-checker 불일치 0. 산출물(ERD·Schema.sql V21, 06 SC-07 두 칸·스크린샷 `SC-07-files-learning-*`, 08 1.2·1.3절, 09 DS-06) 커밋 adaa317
- 🔨 `/pr-review` 진행 중: verifier(all)·reviewer 백그라운드 실행 중. PR 설명 `.harness/pr-F-27b.md` 작성(Roadmap 검사 ✅, 스크린샷 링크 adaa317)
- PR은 아직 열지 않음 (사용자 확인 후 `gh pr create --base develop --title "feat(F-27b): v2 프롬프트 — 수준 기준표·파일 학습 필드·퀴즈 정답 유일 점검·수준별 mock" --body-file .harness/pr-F-27b.md`)

## 바로 다음 할 일
1. reviewer 지적 6건 수정 완료(미커밋), 전체 BE 검증 중: `EvalPipeline` 파일 학습 필드 복사·quizCheck null 구분, `QuizGenerator.check()` `LlmUnavailableException` catch, `prompts/quiz/*.md` 목록 지시 무시 규칙, `AnalysisPipeline` 주석, 테스트 `EvalPipelineTest#F27b_AC7_평가_러너도…`·`F27b_AC9_점검이_공급자_예외로…`·`F27b_AC11_퀴즈_생성이_실패하면…`, `QuizPromptsTest` 규칙 문구, `AnalysisExplainingPipelineTest#F27b_AC4` QUIZ 프롬프트 검사
2. 통과하면 `fix(F-27b): 평가 러너 흔한 오해 전달·점검 실패 범위·quizCheck null (리뷰)` 커밋·push. `QuizCheck` 접두어 판정은 그대로 둠(판정 이름끼리 접두어 아님)
3. 사용자 확인 뒤 PR 생성(`.harness/pr-F-27b.md`) → Codex 루프 → 완료 표시

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일 3개(application.yml batch-size, V21, openapi.json) → PR 본문에서 @JoonseobKim 멘션(작성함)
- GMS 실호출은 끝(사용자 승인 12-01, dev DS-02-01만). 더 부르지 않는다. eval 금지
- 평가 러너 `LevelJudge` 입력은 바꾸지 않는다(AC11)
- 이번 주 A 항목 6개(F-27b·E-2·T-1·I-1b·I-2·K-2). 12/08 중간 점검

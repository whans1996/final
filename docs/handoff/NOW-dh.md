# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 18:30 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-9-interview-cover-letter

## 현재 기능

**WP-9 면접·자소서** (12/08~12/09) · 브랜치 `feature/WP-9-interview-cover-letter` · spec `docs/specs/WP-9-interview-cover-letter.md` **APPROVED** · #365·#404 흡수 · 사용자 지시(12-07): 나중 AC까지 구현 → `/pr-review` → PR, 머지 직전까지 진행

## 진행
- ✅ BE 필수 (AC1~AC21·AC30·AC43) · ✅ FE 필수 AC22~AC27 · ✅ AC28·AC29 (49b4a8b0, push)
- ✅ AC31·AC34·AC35 커밋 f190df2a (아직 push 안 함 — pre-push가 작업 트리를 검증하므로 AC32~AC36 뒤 함께)
- ✅ AC32·AC33·AC36: `PUT·DELETE /api/analyses/{id}/pitch/script`(`PitchService.saveScript/resetScript`, 포트폴리오는 고친 글), `PitchResponse.editedScript·editedBeforeRegeneration`, 소개 프롬프트 담당 절(`PitchPrompts.ownershipSection`, `PitchGenerator`가 `TeamOwnershipReader`). Pitch*·OpenApiExportTest green

## 바로 다음 할 일
1. push (BE 커밋 3개, pre-push BE 전체)
2. FE 나중 AC37~AC42 (`CoverLetterResult`·새 `CoverLetterJobMatch`·`CoverLetterMaterial`, `InterviewAnswerHistory` 버전 비교, `PitchScriptCard` 고치기, `InterviewFeedback` 힌트 먼저, `InterviewAnswerBox` 타이머·꼬리 답, api `addCoverLetterReview`·`submitAnswer` 옵션·`saveScript`·`resetScript`) → 산출물 → `/pr-review`

## 막힌 점 / 결정 필요
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- `verify.mjs be --fix`가 spotless를 적용하지 않을 때가 있다 → 커밋 전 `backend`에서 `./gradlew spotlessApply`
- Bash heredoc 안 Python 문자열의 `\n`이 실제 줄바꿈이 됐다 → Java 문자열 이스케이프는 Edit 도구로
- 공통 `ErrorCode`·`AiLimitKind`·`MockLlmClient`·`AnalysisRecovery`·`TeamOwnershipReader`·`AiRemainingNote`·`AiUsagePanel` 고침 → PR에서 @JoonseobKim
- 레인 wp-4 폴더로 cd 금지

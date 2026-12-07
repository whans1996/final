# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 18:41 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-9-interview-cover-letter

## 현재 기능

**WP-9 면접·자소서** (12/08~12/09) · 브랜치 `feature/WP-9-interview-cover-letter` · spec `docs/specs/WP-9-interview-cover-letter.md` **APPROVED** · #365·#404 흡수 · 사용자 지시(12-07): 나중 AC까지 구현 → `/pr-review` → PR, 머지 직전까지 진행

## 진행
- ✅ BE 필수 (AC1~AC21·AC30·AC43) · ✅ FE 필수 AC22~AC27 · ✅ AC28·AC29 (49b4a8b0, push)
- ✅ AC31~AC36 (f190df2a·0c07fc84, push 완료)
- ✅ FE 나중 AC37~AC42: `CoverLetterResult` 복습 추가·`CoverLetterJobMatch`, `CoverLetterMaterial`(MATERIAL 흐름 `CoverLetterTab`), `PitchScriptCard` 고치기·`PitchTab` 저장/되돌리기, `InterviewFeedback` summaryFirst·P5, `InterviewAnswerBox` 꼬리 답·타이머, `InterviewAnswerHistory` 버전 비교. verify fe 통과

## 바로 다음 할 일
1. contract-checker(새 API 3개: cover-letters review, pitch/script PUT·DELETE, answers followUpOf·elapsedSeconds) → ui-verifier(SC-31 자소서·면접·소개 탭)
2. 산출물: 01 요구사항(L1~L7·I6·I7·K4), 03 `node scripts/export-schema.mjs`, 06 SC-31, 07 `node scripts/export-api-doc.mjs`, 08 새 단계 2개, `/terms` 자소서 항목
3. `/pr-review` → PR (`Roadmap: WP-9`, `Closes #365`, `Closes #404`, @JoonseobKim)

## 막힌 점 / 결정 필요
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- `verify.mjs be --fix`가 spotless를 적용하지 않을 때가 있다 → 커밋 전 `backend`에서 `./gradlew spotlessApply`
- Bash heredoc 안 Python 문자열의 `\n`이 실제 줄바꿈이 됐다 → Java 문자열 이스케이프는 Edit 도구로
- 공통 `ErrorCode`·`AiLimitKind`·`MockLlmClient`·`AnalysisRecovery`·`TeamOwnershipReader`·`AiRemainingNote`·`AiUsagePanel` 고침 → PR에서 @JoonseobKim
- 레인 wp-4 폴더로 cd 금지

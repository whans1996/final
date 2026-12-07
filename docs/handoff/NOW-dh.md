# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 18:00 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-9-interview-cover-letter

## 현재 기능

**WP-9 면접·자소서** (12/08~12/09) · 브랜치 `feature/WP-9-interview-cover-letter` · spec `docs/specs/WP-9-interview-cover-letter.md` **APPROVED** · #365·#404 흡수

## 진행
- ✅ BE 필수 (AC1~AC21·AC30·AC43, V53·V54, openapi.json) · ✅ develop 합치기 0cef403b
- ✅ FE 필수 AC22~AC27 커밋 6faba960 (자소서 탭·결과·기록, 탭/분석 바꾸기 확인, AC27 teamProject, AiRemainingNote·AiUsagePanel COVER_LETTER, 산출물 06 SC-31, spec 체크리스트 BE·FE 필수 [x])
- ✅ push 완료 (origin과 같음). 1차 거부 `InterviewFeedbackPromptsTest.WP9_AC20` = develop의 `{{stack}}` → 테스트 고침. 3차 거부는 `utils/__tests__/symbolRange.spec.js` AC4 1초 시간 테스트가 부하로 1.2초(무관, 단독 통과) → 다시 push로 통과

## 바로 다음 할 일
1. (새 세션 권장) BE 나중 AC28: `POST /api/cover-letters/{id}/review` → `CoverLetterController.addReview` → `CoverLetterService.addReview`(CONFIRMED·PARTIAL 문장 카드 + 빠진 강점 카드, `ReviewPlanService.addAutoPlans(U, ids, 내일 KST, INTERVIEW)`, `{added, skipped}`, DONE CHECK 아니면 409 `COVER_LETTER_409`). 테스트 `CoverLetterControllerTest#AC28_…` red 먼저
2. AC29 `jobMatch`: `CoverLetterService` 응답 조립에서 `users.desired_job` 있으면 `AnalysisJobFocusService.getFocus(U, A, null)` 파일과 문장 근거·개념 대조 (`mentioned`·`notMentioned` 최대 5). `CoverLetterControllerTest#AC29_…`
3. 이후 AC31~AC36 BE(I6 version, I7 pitch script PUT/DELETE, K4·P10 hint/followUp, T3 pitch 프롬프트), FE 나중 AC37~AC42, 산출물 01·03(`node scripts/export-schema.mjs`)·07·08·`/terms`

## 막힌 점 / 결정 필요
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 자소서 fixture·예시는 팀이 쓴 글만 (eval 금지, R14). evidence에 `fileId` 포함(EvidenceLinks 링크용, contract-checker 때 확인)
- 공통 `ErrorCode`·`AiLimitKind`·`MockLlmClient`·`AnalysisRecovery`·`TeamOwnershipReader`·`AiRemainingNote`·`AiUsagePanel` 고침 → PR에서 @JoonseobKim
- 커밋 hook은 untracked FE spec도 돌린다 (미완성 테스트가 있으면 다른 커밋도 거부됨). Python 쓰기는 `newline=''`. 레인 wp-4 폴더로 cd 금지

# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 18:21 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-9-interview-cover-letter

## 현재 기능

**WP-9 면접·자소서** (12/08~12/09) · 브랜치 `feature/WP-9-interview-cover-letter` · spec `docs/specs/WP-9-interview-cover-letter.md` **APPROVED** · #365·#404 흡수 · 사용자 지시(12-07): 나중 AC까지 구현 → `/pr-review` → PR, 머지 직전까지 진행

## 진행
- ✅ BE 필수 (AC1~AC21·AC30·AC43, V53·V54) · ✅ FE 필수 AC22~AC27 (6faba960)
- ✅ AC28·AC29 (49b4a8b0, push 완료): `CoverLetterService.addReview`·`jobMatch`
- ✅ AC31·AC34·AC35: 답 `version`(매퍼 `answerColumns` 서브쿼리)·`followUpOf`·`followUpQuestion`·`elapsedSeconds`, 피드백 `hint`·`followUp`(파서·스키마·fixture·프롬프트 3종), `InterviewAnswerService.submit(…, InterviewAnswerRequest)`. interview·llm·OpenApiExportTest 315개 green

## 바로 다음 할 일
1. (AC31·AC34·AC35 커밋·push 뒤) 다음 AC32
2. AC32·AC33 내용: `PUT·DELETE /api/analyses/{id}/pitch/script` (`PitchController`·`PitchService.saveScript/resetScript`, `PitchMapper.xml` edited_* 열, `PitchResponse.editedScript`·`editedBeforeRegeneration`, `portfolio()`가 고친 글 사용). 테스트 `PitchControllerTest#WP9_AC32_…`·`AC33_…`
3. AC36 T3 pitch 프롬프트 담당 절(`PitchPromptsTest`), FE 나중 AC37~AC42, 산출물 01·03(`node scripts/export-schema.mjs`)·07·08, `/pr-review` → PR

## 막힌 점 / 결정 필요
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 자소서 fixture·예시는 팀이 쓴 글만 (eval 금지, R14). evidence에 `fileId` 포함
- 꼬리 답 version은 같은 원래 답의 꼬리 답끼리 센다 (원래 답 1·2·3과 따로)
- 공통 `ErrorCode`·`AiLimitKind`·`MockLlmClient`·`AnalysisRecovery`·`TeamOwnershipReader`·`AiRemainingNote`·`AiUsagePanel` 고침 → PR에서 @JoonseobKim
- 커밋 hook은 untracked FE spec도 돌린다. Python 쓰기는 `newline=''`. 레인 wp-4 폴더로 cd 금지

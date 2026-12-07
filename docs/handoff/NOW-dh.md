# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 18:07 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-9-interview-cover-letter

## 현재 기능

**WP-9 면접·자소서** (12/08~12/09) · 브랜치 `feature/WP-9-interview-cover-letter` · spec `docs/specs/WP-9-interview-cover-letter.md` **APPROVED** · #365·#404 흡수

## 진행
- ✅ BE 필수 (AC1~AC21·AC30·AC43, V53·V54, openapi.json) · ✅ FE 필수 AC22~AC27 (6faba960) · push 완료
- ✅ BE 나중 AC28·AC29 (`POST /api/cover-letters/{id}/review` → `CoverLetterService.addReview`, GET 응답 `jobMatch` → `CoverLetterService.jobMatch`, openapi.json). coverletter·job·reviewplan·OpenApiExportTest 125개 green
- spec 3절 jobMatch 예시 직무 이름을 `job-roles.json` name("응용SW 개발자")으로 고침

## 바로 다음 할 일
1. 다음 AC31 (I6): `InterviewControllerTest`에 `AC31_…` red 먼저 — 답마다 `version`(그 질문의 내 답 중 만든 순 1부터)을 `GET /api/analyses/{id}/interview`·`GET /api/interview-answers/{id}` 응답에 넣는다
2. 이후 AC32~AC36 BE(I7 `PUT·DELETE /api/analyses/{id}/pitch/script`, K4·P10 피드백 hint/followUp·꼬리 답, T3 pitch 프롬프트 담당 절), FE 나중 AC37~AC42, 산출물 01·03(`node scripts/export-schema.mjs`)·07·08·`/terms`

## 막힌 점 / 결정 필요
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 자소서 fixture·예시는 팀이 쓴 글만 (eval 금지, R14). evidence에 `fileId` 포함
- jobMatch는 `AnalysisJobFocusService.getFocus` 순서·직무 카드만 본다 (문장 카드가 쓰인 직무 파일도 "나온 파일")
- 공통 `ErrorCode`·`AiLimitKind`·`MockLlmClient`·`AnalysisRecovery`·`TeamOwnershipReader`·`AiRemainingNote`·`AiUsagePanel` 고침 → PR에서 @JoonseobKim
- 커밋 hook은 untracked FE spec도 돌린다. Python 쓰기는 `newline=''`. 레인 wp-4 폴더로 cd 금지

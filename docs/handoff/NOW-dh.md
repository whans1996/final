# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 20:56 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-9-interview-cover-letter

## 현재 기능

**WP-9 면접·자소서** (12/08~12/09) · 브랜치 `feature/WP-9-interview-cover-letter` · spec `docs/specs/WP-9-interview-cover-letter.md` **APPROVED** · #365·#404 흡수 · 사용자 지시(12-07): 나중 AC까지 구현 → `/pr-review` → PR, 머지 직전까지 진행

## 진행
- ✅ BE 필수 (AC1~AC21·AC30·AC43) · ✅ FE 필수 AC22~AC27 · ✅ AC28·AC29 (49b4a8b0, push)
- ✅ AC31~AC36 (f190df2a·0c07fc84, push 완료)
- ✅ FE 나중 AC37~AC42: `CoverLetterResult` 복습 추가·`CoverLetterJobMatch`, `CoverLetterMaterial`(MATERIAL 흐름 `CoverLetterTab`), `PitchScriptCard` 고치기·`PitchTab` 저장/되돌리기, `InterviewFeedback` summaryFirst·P5, `InterviewAnswerBox` 꼬리 답·타이머, `InterviewAnswerHistory` 버전 비교. verify fe 통과 (f98059d9, push)
- ✅ PR #425 열림, Codex 지적 9건(P1 1: 자소서 한도 삭제 우회 → V55) 반영, Codex ✅ fe7f351, CI 초록, 완료 표시(spec DONE·로드맵·WBS·간트, W-1·V-3 12/08로 당김)
- ✅ verify all·ui-verifier 통과, reviewer 반드시 2·권장 7 반영(claim 원문 옮김 차단, 팀 판정 브랜치 규칙, PENDING 원문 숨김, 쓸 거리 버튼 한도, 생성기·감시 테스트, 소개 편집 닫힘 버그)
- ✅ contract-checker 코드 불일치 0 · 산출물 01·03·06·07·08·Schema.sql·`/terms` (028d8dc1)

## 바로 다음 할 일
1. **PR #425 사람이 GitHub에서 머지** (CI 초록·**Codex ✅ fe7f351** 재리뷰 8회, 완료 표시 커밋 포함). 머지 전에 develop에 새 머지가 있으면 `git merge origin/develop` → push → CI 확인
2. 머지 뒤 `/clear` → `/pickup`: 다음은 **W-1 실행 흐름 웹 바깥 층**·**V-3 JaCoCo·E2E 스모크** (WP-9가 12/07에 끝나 둘 다 12/08 시작으로 당김). `/spec W-1`부터 (spec 없음이면)
- BE 로컬 실행은 `DB_URL=…/vibenote_wp9?…&createDatabaseIfNotExist=true` (공용 `vibenote` DB에 다른 브랜치 "seed demo data" 기록)
- 작업 트리의 결정로그 "학습 설계 검토" 행·기획서·로드맵 LD 줄·`docs/점검/2026-12-07-*`는 이 세션 것이 아님 → 커밋하지 않았다

## 막힌 점 / 결정 필요
- (별도 작업, 코드 변경 없음) 화려한 UI 시안 캔버스 https://claude.ai/artifact/4QGSSkjnQdyT1zyVfJy4KW — 기존 7장 + 남은 화면 15장 작성 중(scratchpad). 실제 적용은 금지 목록 `frontend/src/__tests__/uiBans.spec.js`·`frontend/CLAUDE.md`·결정로그를 먼저 바꿔야 함 (사용자가 B와 직접 정리)
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- `verify.mjs be --fix`가 spotless를 적용하지 않을 때가 있다 → 커밋 전 `backend`에서 `./gradlew spotlessApply`
- Bash heredoc 안 Python 문자열의 `\n`이 실제 줄바꿈이 됐다 → Java 문자열 이스케이프는 Edit 도구로
- 공통 `ErrorCode`·`AiLimitKind`·`MockLlmClient`·`AnalysisRecovery`·`TeamOwnershipReader`·`AiRemainingNote`·`AiUsagePanel` 고침 → PR에서 @JoonseobKim
- 레인 wp-4 폴더로 cd 금지

# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 15:13 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-9-interview-cover-letter

## 현재 기능

**WP-9 면접·자소서** (12/08~12/09) · 브랜치 `feature/WP-9-interview-cover-letter` · spec `docs/specs/WP-9-interview-cover-letter.md` **APPROVED** (김동환 12-07) · #365·#404 흡수

## 진행
- ✅ WP-10 PR #421 머지(12/07 14:59 KST, #363·#395 닫힘)
- ✅ WP-9 spec 승인: AC1~AC43 (필수 AC1~AC27·AC43 = 자소서 L1~L4·R5·P5·T4·T5·#404, 나중 AC28~AC42 = L5~L7·I6·I7·K4·P10·T3). 결정로그 12-07 WP-9 행
- 결정: PR 하나에 전부 · 원문 미저장이면 AI 주장 요약(40자)만 · `COVER_LETTER` 하루 5회 · I6 버전 번호·비교만

## 바로 다음 할 일
1. `/clear` → `/implement WP-9` (Opus/high)
2. `node scripts/next-migration.mjs`로 번호 확인(V52~ 예상) → `V{n}__cover_letter_checks.sql`, `V{n+1}__interview_answer_follow_up_pitch_edit.sql` (spec 4절)
3. 실패 테스트부터: `CoverLetterControllerTest#AC1_…`(새 `coverletter` 패키지), `CoverLetterResponseParserTest`(AC11 라벨 규칙), #404는 `InterviewControllerTest` `@BeforeEach` `Mockito.reset` + id로 좁힌 `never()`
4. 레인 wp-4 PR #423: CI 마이그레이션 번호(V49 겹침)·Codex FINDINGS → 레인 세션에서

## 막힌 점 / 결정 필요
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 자소서 fixture·예시는 팀이 쓴 글만 (eval 금지, R14). 원문은 save_original=false면 DONE·FAILED 저장 트랜잭션에서 NULL, 문장 원문은 result JSON에 넣지 않음
- 공통 `ErrorCode`·`AiLimitKind`·CODEOWNERS 고침 → PR에서 @JoonseobKim
- 새 FE 파일은 `tailwindMigration.spec.js` 배열·개수에. 레인 wp-4 폴더로 cd 금지

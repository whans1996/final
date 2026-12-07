# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 17:01 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-9-interview-cover-letter

## 현재 기능

**WP-9 면접·자소서** (12/08~12/09) · 브랜치 `feature/WP-9-interview-cover-letter` · spec `docs/specs/WP-9-interview-cover-letter.md` **APPROVED** · #365·#404 흡수

## 진행
- ✅ BE 필수 커밋 (AC1~AC21·AC30·AC43, V53·V54, openapi.json) · ✅ develop 합치기 0cef403b
- ✅ FE 필수 AC22~AC27 구현·관련 테스트 green (미커밋): 새 `api/coverLetters.js`, `utils/coverLetterLabels.js`, `components/coverletter/` 8개 + `__tests__/`; 고침 `ProjectInterviewView.vue`(자소서 탭·탭/분석 바꾸기 확인), `InterviewTab.vue`(AC27 teamProject), `AiRemainingNote`·`AiUsagePanel`·`api/aiUsage.js`·`api/interviews.js` jsdoc, 테스트 fixture·spec들, `tailwindMigration.spec.js` 178개, 산출물 06 SC-31, spec 체크리스트
- ⏳ verifier로 `node scripts/verify.mjs fe` 실행 중

## 바로 다음 할 일
1. FE 검증 통과 확인 (실패면 그 테스트 고침) → `git add frontend docs` → 커밋 `feat(WP-9): AC22~AC27 자소서 탭 FE` → `git push`
2. BE 나중 AC28(`POST /api/cover-letters/{id}/review`, `CoverLetterService.addReview` → `ReviewPlanService.addAutoPlans`), AC29(`jobMatch`, `AnalysisJobFocusService.getFocus`) — `CoverLetterControllerTest#AC28_…`·`AC29_…` red 먼저
3. 그다음 AC31~AC36(I6·I7·K4·P10·T3) BE, FE 나중 AC37~AC42, 산출물 01·03(`export-schema.mjs`)·07·08·`/terms`

## 막힌 점 / 결정 필요
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 자소서 fixture·예시는 팀이 쓴 글만 (eval 금지, R14). evidence에 `fileId` 포함(EvidenceLinks 링크용, contract-checker 때 확인)
- 공통 `ErrorCode`·`AiLimitKind`·`MockLlmClient`·`AnalysisRecovery`·`TeamOwnershipReader`·`AiRemainingNote`·`AiUsagePanel` 고침 → PR에서 @JoonseobKim
- 커밋 hook은 untracked FE spec도 돌린다 (미완성 테스트가 있으면 다른 커밋도 거부됨). Python 쓰기는 `newline=''`. 레인 wp-4 폴더로 cd 금지

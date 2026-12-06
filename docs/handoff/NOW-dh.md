# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-06 12:28 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-7-learning-loop

## 현재 기능

**WP-7 학습 루프** (#361) · 브랜치 `feature/WP-7-learning-loop` · spec `docs/specs/WP-7-learning-loop.md` **APPROVED**(12-06) · 로드맵 12/07~12/08 · Opus/high · 사용자 지시: 머지 전(PR·CI·Codex COMPLETE)까지 진행

## 진행
- ✅ `docs(WP-7): spec 승인`, `feat(WP-7): AC35 시드 검사기 ④ 원문 인용 규칙`
- ✅ `feat(WP-7): AC1~AC5·AC9~AC11·AC14·AC15·AC26` (e7498edb, 미push): V40, ReviewSchedule·grade/undo/preview/today API, 퀴즈 confident·RESET, learning-summary onboarding, FE `/review` TodayReviewView·GradeButtons, 카드 상세 평가(ReviewPlanAddButton), QuizNextActions·점수 role=status(ScoreCountUp 삭제), 대시보드 OnboardingSteps. BE 전체 2537 통과(Flyway 표 목록 갱신 후 대상 재확인), FE 전체 통과
- 🟡 R22 카드 다시 쓰기: 백그라운드 에이전트 4개(Oracle 24·MDN 22·MySQL 14+인용 5·그룹 B). MySQL 끝(19장, ④ 0). 작업 트리 `data/seed/concepts/**` 미커밋

## 바로 다음 할 일
1. 카드 에이전트가 모두 끝나면 `git diff --stat data/seed` 확인 → `node scripts/seed-build.mjs` → `node scripts/seed-check.mjs`(④ 0 확인) → `node scripts/seed-check.mjs --be`
2. `data/seed/rewrite-r22.json`(파일·이전 해시·검토자) 작성, `LicensesView.vue`+spec 문구(AC36) → `feat(WP-7): AC34~AC36 시드 다시 쓰기` 커밋 → push (pre-push가 seed 검사)
3. 검사기 ④ 미탐: base64·oauth2-login·security-headers의 영어 구절(`is`·`of` 등 기능어) → 해당 줄 고치기
4. spec AC26 ① 문구 "개념 카드 둘러보기"로 바뀐 것 기록(구현 중 바뀜), 체크리스트 갱신, 산출물(화면 설계서 SC-04/08/10/11 + `/review`, ERD V40, 요구사항) → contract-checker·ui-verifier → `/pr-review`

## 막힌 점 / 결정 필요
- spec 9절: 나중 항목(AC6~8·12·13·16~25·27~33·37) 이 PR에 넣을지 → 12/08 중간 점검

## 주의
- PR에 @JoonseobKim 멘션: ErrorCode, V40, R__seed_concepts.sql, App.spec·navItems.spec(메뉴 추가), conceptCategories·LicensesView(예정)
- WP-4 레인: 마이그레이션 V41 사용 중(V40과 안 겹침), DashboardView 겹칠 수 있음

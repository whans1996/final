# NOW — 김동환 동시 세션 레인 `fr-1g`

> 레인 `fr-1g`(worktree `.claude/worktrees/fr-1g`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-22 06:22 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/FR-1b-onboarding

## 현재 기능

**FR-1b** 체험 뒤 가입·3질문·말풍선 도움말 · 브랜치 `feature/FR-1b-onboarding` (FR-1g 브랜치 끝 478828f6에서, develop 최신) · 레인 `fr-1g` (BE :8086 · FE :5179) · spec `docs/specs/FR-1-flow-redesign.md` 2.2절 AC15~AC26, 3절·4절 FR-1b 행 · 메인 세션 지시(12-21): 동시 세션 상한이라 이 레인에서 이어서, PR → Codex COMPLETE까지 (머지는 사람)

## 진행
- 이전: FR-1g PR #588 Codex ✅ 22fec17, 완료 표시 478828f6, CI 감시 중 → 사람이 Squash 머지
- 🟡 FR-1b 시작: 코드 위치 조사 중

## 바로 다음 할 일
1. BE `user/onboarding/*` 새로: `V84__user_onboarding.sql` (user_id PK, welcome_done_at, has_project, coach_seen JSON) → `OnboardingControllerTest` AC26 red → `GET·PUT /api/users/me/onboarding`
2. 공개 샘플이면 `GET /api/analyses/{id}/flow-units`·`/{unitId}` 비회원 허용 (FR-1d 소유 컨트롤러는 권한 한 줄만, PR 본문에 메모) — AC15
3. FE `views/onboarding/WelcomeView.vue` `/welcome` 3질문(AC18·19), `components/onboarding/CoachMark.vue`·`useCoachMarks`(AC21·22·25), SignupView 수준 고르기 제거(AC20), 랜딩 체험 버튼(AC15·17), 도움말 메뉴 "도움말 다시 보기"(AC23)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 마이그레이션 **V84** (메인 배정). PR 직전 `node scripts/next-migration.mjs` 재확인
- PR 본문: "FR-1g 머지 뒤 develop 병합 필요", B 파일(SignupView·랜딩·도움말 메뉴) @JoonseobKim 멘션, FR-1d `analysis/flow/unit` 컨트롤러 권한 한 줄 메모
- PC 메모리 부족: 하네스가 백그라운드 작업을 끊을 수 있다

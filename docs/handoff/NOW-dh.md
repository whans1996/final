# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 22:13 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-2b-ncs-learning

## 현재 기능

**K-2b NCS 능력단위 기준 학습** · 브랜치 `feature/K-2b-ncs-learning` (push함) · spec `docs/specs/K-2b-ncs-learning.md` **APPROVED** (12-02) · 로드맵 K-2b 12/03~12/05 · Opus/high · 사용자: 머지 전까지 진행

## 진행
- ✅ spec 승인 (AC1~AC13)
- ✅ BE AC1~AC9 green (관련 74 + 계산기 단위 2): `GET /api/users/me/ncs-progress`(LearningMapper.findNcsProgress, conceptStates에 wrong_count), T-1a 상세 `ncsUnits`(TeamProjectMapper.findQuestionNcsUnits + 계산기), `POST /api/review-plans/ncs-units/{code}`(ReviewPlanService.addNcsUnit, V26 reason NCS), openapi.json 갱신
- 🟡 FE: `api/learning.js` fetchNcsProgress·`api/reviewPlans.js` addNcsUnitPlans, `components/dashboard/NcsProgressPanel.vue` 작성(아직 DashboardView에 안 붙임)

## 바로 다음 할 일
1. FE AC10: DashboardView.vue에 `useSection(() => fetchNcsProgress())` + `<section data-section="ncs-progress">` NcsProgressPanel, spec `NcsProgressPanel.spec.js`
2. FE AC11: `components/team/NcsUnderstandingBars.vue` → TeamProjectView.vue 레이어 절 아래 (`project.ncsUnits` 빈 배열이면 안 그림)
3. FE AC12·13: `components/reviewplan/NcsPlanAdder.vue`(NcsUnitPicker 재사용, B 파일에 `title` prop 추가 → PR @JoonseobKim), ReviewPlanItem.vue REASON_LABELS에 NCS '능력단위'
4. contract-checker·ui-verifier·9절 문서 → /pr-review

## 막힌 점 / 결정 필요
- 없음

## 주의
- NcsUnitPicker.vue(B 파일)에 제목 prop을 더하면 PR 본문 공통 코드 변경에 @JoonseobKim
- bash heredoc·node -e 안의 백틱·정규식 역슬래시는 깨진다 → Edit 도구로 쓴다

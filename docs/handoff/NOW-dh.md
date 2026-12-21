# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-21 17:40 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/FR-1-plan

## 현재 기능

**FR-1 흐름 재설계 — 1막 토대 확정** (12/21~12/23, A) · 브랜치 `feature/FR-1-plan`(origin/develop 0d19dbaf = #574 포함에서 분기) · PR 없음 · 지금 단계: **1막 1번 끝 → 2번 로드맵**
정본: 기획서 7.12 결정 1~23, 결정로그 12-21 두 행, 로컬 `.harness/reports/왜이코드 연관 서비스 조사.md`. 사용자 사전 위임(12-21): 기준을 채운 spec은 자체 APPROVED, 레인 fr-1c·fr-1e 기동 승인, 머지·GitLab push는 사람

## 진행

- [x] 흐름 재설계 인터뷰 → 기획서 7.12 결정 1~23·Phase 10 행, 결정로그 12-21 두 행 (REL-1 브랜치 미커밋분을 `git switch --merge`로 이식, stash·reset 없음)
- [ ] 1막 2 로드맵: 트랙 `9 흐름 재설계`, FR-1a~h 행, 넘겨주는 시점 12/22 B→A(UX-10 합의), WBS(04)·간트(05), `node scripts/roadmap.mjs --check`
- [ ] 1막 3 `docs/specs/FR-1-contract.md`: route·`?tab=`·별칭 대응표, 서랍·코치마크 인터페이스, 예약 LlmStage·mock fixture, 신규 API, 마이그레이션 V78~, 파일 소유 표
- [ ] 1막 4 spec 8편(AC 15개 이하, 필수/나중 절삭선) · 5 handoff 이슈(UX-10 겹침 5개, 회신 12/22 12:00) · 6 계획 PR(@JoonseobKim)·레인 fr-1c·fr-1e 기동

## 바로 다음 할 일

1. `docs/로드맵.md` 항목 표 끝(UX-10 행 뒤)에 FR-1a~h 8행 추가(ID·담당 A·트랙 `9 흐름 재설계`·시작·끝·의존·할 일·모델), 넘겨주는 시점 표에 12/22 B→A UX-10 행 → `docs/산출물/04-WBS.md`·`05-간트차트.md` 같은 행 → `node scripts/roadmap.mjs --check`
2. 파일 소유 근거: 이 세션 Explore 결과(AnalysisDetailView는 FR-1a 단독, DashboardView는 FR-1g 단독, llm/{LlmStage,LlmSchemas,MockLlmClient}는 FR-1c가 첫 커밋에 전부 예약, scenes.mjs는 FR-1a)

## 막힌 점 · 주의

- 코드에 `data-demo` 속성은 없다. 시연 선택자 정본은 `scripts/lib/demo/scenes.mjs`(data-section·data-action·data-e2e·`?tab=`)
- 가입 3질문과 거의 같은 `components/dashboard/StartGuideCard.vue`(직무·공고·5문항 자가 진단)가 이미 있다 → FR-1b는 이동·재사용
- 대시보드 첫 방문 안내 5종(WayFeatureMap·StartGuideCard·WayRoute·OnboardingSteps·HelpStartView) 정리는 김준섭 합의 전 손대지 않는다
- 조사 보고서 `.harness/reports/왜이코드 연관 서비스 조사.md`는 git에 없다(공개 저장소라 커밋 금지). 다른 PC에서는 사람이 옮긴 사본이 있어야 열린다 — 없으면 기획서 7.12 근거 열만으로 진행

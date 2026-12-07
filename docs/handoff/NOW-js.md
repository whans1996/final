# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 14:43 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-review-schedule

## 현재 기능

**WP-7b 학습 루프 [나중] PR②** (A→B 넘겨받음, `handoff` #412) · 브랜치 `feature/WP-7b-review-schedule` · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] · PR① #418 머지됨(12/07 14:27, 2.4·2.3) · 이번 PR: 2.1 AC6~AC8 → 2.5 → 2.2 → 2.7 → 2.6 (나눠 올리면 `Roadmap: WP-7b (일부)`)

## 진행
- ✅ 2.1 AC6~AC8: c8cbc1f(BE: AC6 통합 테스트, AC7 `PATCH /api/review-plans/{id}` `{planDate}`·`ReviewPlanService.changeDate`, AC8 `LearningMapper.conceptStates.learned_at`·`findLearningTimes`·`MyLearningResponse{learnedAt,nextPlanId,nextPlanDate}`를 카드 상세·복습 항목에), 780b551(FE: `ReviewPlanAddButton` "복습 예정 · 날짜 바꾸기", 상세 "n월 n일 학습함", `changePlanDate`, `addDays`)
- 테스트: `ReviewPlanScheduleApiTest`, `ConceptMyLearningTest`, `ReviewPlanAddButton.spec` WP-7b AC7, `ConceptDetailView.spec` WP-7b AC8 · 관련 BE 252개·FE verify ✅
- spec 9절 "2.1 묶음" 결정 기록 (A 확인 요청: nextPlanId 추가, PATCH 둘 중 하나)

## 바로 다음 할 일
1. push 결과 확인 (pre-push BE 전체)
2. 2.5 개념 연결·복습 담기: spec 2.5절 AC28~AC31 읽기 → AC28 `PATCH /api/analyses/{id}/concepts/{conceptId}` `{hidden}`·`POST /api/analyses/{id}/concepts` 실패 테스트부터 (`analysis_concepts.hidden_at`·`source`는 V44에 이미 있음, 마이그레이션 필요 여부 확인) — 12/10까지
3. 그다음 2.2(AC12 선수 개념·AC13 내 문항) → 2.7 → 2.6 · #416

## 막힌 점 / 결정 필요
- 없음. spec 9절 WP-7b 결정(2.4·2.3·2.1 묶음)은 A 확인 대기 (PR 본문에 적는다)

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` · push 검증 중엔 gradle 돌리지 않기
- PR 공통 코드 변경 @whans1996: LearningMapper.xml `conceptStates`(learned_at 열·lastAnswers answered_at), LearningQueryService, ReviewPlan*(A 영역 파일), ConceptService·ConceptDetailResponse·ConceptDetailView(공통)
- develop CI cdc6db28(#414 머지) BE 실패: StuckJobWatchdog DB 연결 로그, 원인 미확인 → b8a38b43 CI 결과로 판단
- 레인 `final-v1` detached

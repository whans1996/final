# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 15:05 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-review-schedule

## 현재 기능

**WP-7b 학습 루프 [나중] PR②** (A→B 넘겨받음, `handoff` #412) · 브랜치 `feature/WP-7b-review-schedule` · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] · PR① #418 머지됨(2.4·2.3) · 이번 PR: 2.1 ✅ → 2.5 AC28~30 ✅·AC31 남음 → 2.2 → 2.7 → 2.6

## 진행
- ✅ 2.1 AC6~AC8 (c8cbc1f·780b551), push됨
- ✅ 2.5 AC28 (8b9ec9a BE·aa91f8e FE: 연결 숨기기·되살리기·직접 연결, ANALYSIS_022·023), AC29 (2a4a379 BE `POST /api/review-plans/bulk`·FE 개념 탭 고르기), AC30 (2c92094 비회원 → /login?redirect) · spec 9절 2.1·2.5 묶음 결정 기록
- 검증: 관련 BE 테스트(reviewplan 73·analysis concept·job) ✅, FE verify ✅

## 바로 다음 할 일
1. AC31 (U9, SC-11 `views/reviewplan/ReviewPlanView.vue`·`components/reviewplan/ReviewPlanItem.vue`): 실패 테스트 먼저 `ReviewPlanView.spec.js`·`ReviewPlanItem.spec.js`에 `WP-7b AC31 *`
   - 삭제: 누르면 행 자리에 "삭제했어요 · 되돌리기" 5초(`vi.useFakeTimers`), 되돌리기면 그대로, 5초 지나거나 화면 떠나면(`onBeforeUnmount`) 그때 `deleteReviewPlan`
   - 체크박스: 오늘·밀린 TODO는 체크 = `gradeReviewPlan(id,'GOOD')`(응답 `{plan,nextPlan}`, nextPlan을 목록에 반영), 미래 TODO는 평가 불가(BE 409 REVIEW_PLAN_003)라 지금처럼 status DONE, 평가로 끝낸 행(grade 있음) 해제 = `undoGrade`, 그 밖 DONE 해제 = status TODO. 행 옆 "평가하기" 링크 `/review?plan={id}`(오늘·밀린 TODO만) — `TodayReviewView`가 `?plan=`이면 그 항목부터 보이게(없으면 무시)
2. 2.5 끝나면 push → 2.2(AC12 선수 개념 `concept_prerequisites`·seed-build, AC13 내 문항) → 2.7 → 2.6 · #416

## 막힌 점 / 결정 필요
- 없음. spec 9절 WP-7b 결정(2.4·2.3·2.1·2.5)은 A 확인 대기 (PR 본문에 적는다)

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` · push 검증 중엔 gradle 돌리지 않기
- PR 공통 코드 변경 @whans1996: LearningMapper.xml `conceptStates`, ReviewPlan*·analysis/concept·AnalysisController·AnalysisDetailView·JobMapper(A 영역), ErrorCode, ConceptService·ConceptDetailResponse·ConceptDetailView(공통)
- 상대 PR #421(WP-10, V46·build.gradle heap)이 먼저 머지되면 `git merge origin/develop` · develop CI cdc6db28 BE 실패 원인 미확인
- 레인 `final-v1` detached

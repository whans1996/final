# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 11:02 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-learning-loop-later

## 현재 기능

**WP-7b 학습 루프 [나중] AC 23개** (A→B 넘겨받음, `handoff` #412) · 브랜치 `feature/WP-7b-learning-loop-later` · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] (새 spec 없음) · PR 아직 없음 (`Roadmap: WP-7b`, 마지막 PR에 `Closes #412`, PR마다 @whans1996 멘션)

## 진행
- ✅ 묶음 2.4 (AC22~AC25·AC27) BE·FE 완료, 마이그레이션 없음(V44에 스키마 있음)
  - BE: `PATCH /me` dailyGoal·targetDate, `learning/LearningDayService`(퀴즈·복습·읽기 기록), `learning/calendar/LearningCalendar`(순수 계산), `GET /api/users/me/learning-calendar`(+`hasPrevious`), learning-summary 새 필드 7개
  - FE: `components/settings/LearningGoalSection.vue`(설정), `components/dashboard/TodayPanel.vue`·`LearningCalendar.vue`(대시보드 "오늘 할 일"), `TodayReviewView` 완료 화면 기념 배지, `api/learning.js fetchLearningCalendar`
  - 테스트: BE `UserProfileApiTest#WP7_AC25_*`, `quiz/LearningDayRecordTest`, `quiz/LearningCalendarApiTest`, `learning/calendar/LearningCalendarTest` · FE `LearningGoalSection.spec`, `LearningCalendar.spec`, `DashboardView.spec`(WP-7 오늘 할 일), `TodayReviewView.spec`(AC24)
  - 구현 중 정한 것은 spec 9절에 적음 (면접일 지우기 `""`, 지금 목표량으로 다시 계산, hasPrevious 등) → PR에서 A 확인
- ⏳ 산출물(화면 설계서 SC-04·SC-19, 요구사항 정의서)·ui-verifier·contract-checker는 2.4를 PR로 올릴 때

## 바로 다음 할 일
1. 2.4만 먼저 PR로 올릴지 결정(추천: 2.3까지 한 PR). 올리면 `/pr-review` → 본문 `Roadmap: WP-7b (일부)`, @whans1996
2. 묶음 2.3 퀴즈: AC16 틀린 문항만 다시 U3 → AC17 풀이 중 보존 U14(FE `QuizView`) → AC19·20 문항 숨김·수·난이도 I5 → AC21 빈 상태 U15 → AC18 O/X·코드 빈칸 G11(퀴즈 프롬프트·스키마·fixture, 12/14까지 못 하면 뺌). spec 2.3·3절 "퀴즈" 읽고 시작
3. 그다음 2.1 → 2.5(12/10까지 머지) → 2.2 → 2.7 → 2.6

## 막힌 점 / 결정 필요
- 없음 (spec 9절 WP-7b 항목은 A 확인 대기)

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- A 영역 파일(quiz·reviewplan·learning·dashboard·TodayReviewView) 수정 → PR에 @whans1996. 공통 `UpdateProfileRequest`·`MyProfileResponse`·`api/users.js`·`MySettingsView` 변경
- G11은 12/14까지 머지 못 하면 뺀다 · 레인 `final-v1` detached 남음

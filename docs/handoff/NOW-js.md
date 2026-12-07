# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 10:45 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-learning-loop-later

## 현재 기능

**WP-7b 학습 루프 [나중] AC 23개** (A→B 넘겨받음, `handoff` #412) · 브랜치 `feature/WP-7b-learning-loop-later` · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] (새 spec 없음) · PR 아직 없음 (`Roadmap: WP-7b`, 마지막 PR에 `Closes #412`, PR마다 @whans1996 멘션)

## 진행
- 묶음 2.4 (목표량·연속·달력·면접일) BE 완료: 스키마는 V44에 이미 있어 마이그레이션 없음
  - ✅ AC25 BE: `PATCH /api/users/me` `dailyGoal`(1~20)·`targetDate`(오늘 이후, `""`면 지움, 과거·없는 날짜는 400 details.targetDate), `GET /me`에 두 값 (`UserProfileApiTest#WP7_AC25_*`)
  - ✅ AC22: `learning/LearningDayService`(퀴즈 답 수·복습 평가 수·되돌리기 빼기·카드 읽기 하루 1번). 호출: `QuizService.submit`, `ReviewPlanService.grade/completeByQuiz/undoGrade`, `ConceptService.getDetail`(활성 회원만, 이 메서드만 쓰기 트랜잭션) (`quiz/LearningDayRecordTest`)
  - ✅ AC23·24 BE: `learning/calendar/LearningCalendar`(순수 계산, `LearningCalendarTest` spec 예 그대로), `GET /api/users/me/learning-calendar?month=`(`quiz/LearningCalendarApiTest`)
  - ✅ learning-summary에 `todayReviewCount·dailyGoal·todayCount·streak·milestone·targetDate·plansBeforeTarget` 추가 (`ReviewPlanService.countDue/countTodoBefore`)
- 결정(spec 9절에 적을 것): 목표량은 지금 값을 지난 날에도 적용, `freezesLeft`는 이번 달 기준, 면접일 지우기는 `""`(null은 "안 바꿈" 규칙 유지), days는 그달의 가입일~오늘만

## 바로 다음 할 일
1. FE AC25: `views/user/MySettingsView.vue`(또는 설정 화면)에 목표량(1~20)·면접일 입력 → `api/users.js` updateMe
2. FE AC27·AC24: `components/dashboard/TodayPanel.vue`(오늘 복습 n개+"시작" `/review`, "오늘 2 / 3", 연속 n일, 면접 D-n·복습 n개, milestone 배지 `BaseBadge`) + `LearningCalendar.vue`(`<table>` 7열, ■/연한 □/"쉼"/빈칸, aria-label, 이전·다음 달) + `api/learning.js` `fetchLearningCalendar` → `DashboardView.vue`. Vitest `LearningCalendar.spec.js`·`DashboardView.spec.js`
3. 그다음 묶음 2.3 (U3·U14·G11·I5·U15) → 2.1 → 2.5(12/10까지 머지) → 2.2 → 2.7 → 2.6

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- A 영역 파일(quiz·reviewplan·learning) 수정 → PR에 @whans1996. 공통 `UpdateProfileRequest`·`MyProfileResponse` 변경
- G11은 12/14까지 머지 못 하면 뺀다 · 레인 `final-v1` detached 남음

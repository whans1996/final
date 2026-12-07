# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 12:43 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-learning-loop-later

## 현재 기능

**WP-7b 학습 루프 [나중] AC 23개** (A→B 넘겨받음, `handoff` #412) · 브랜치 `feature/WP-7b-learning-loop-later` (원격 있음) · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] (새 spec 없음) · PR 아직 없음 (`Roadmap: WP-7b`, 마지막 PR에 `Closes #412`, PR마다 @whans1996 멘션)

## 진행
- ✅ 2.4 (AC22~AC25·AC27, AC24) BE·FE·산출물
- ✅ 2.3 (AC16~AC21) BE·FE·산출물 전부 커밋: partial·`?only=`, 보존·떠나기, 빈 상태·더 보기, 문항 숨김(00f0391), 문항 더 만들기(a54a4a9), **G11 O/X·코드 빈칸(849961c, 12/14까지 머지 못 하면 이 커밋 revert)**, 산출물(6becfaa)
- spec 9절에 2.4·2.3 구현 중 결정 모두 기록 (A 확인 대기)
- AC18 뒤 `EvalPipelineCatalogTest` 수정(14df843). pre-push가 매번 다른 테스트 하나씩 `Java heap space`로 실패 → 사용자 승인으로 `backend/build.gradle` test `maxHeapSize = '1536m'`(5ddfb80, 공통 → PR에 @whans1996) → push(전체 검증) 진행 중. 원격은 아직 AC17까지

## 바로 다음 할 일
1. push 결과 확인 → 통과면 NOW 커밋·push. 또 OOM이면 사용자에게 보고(heap 설정이 안 먹은 것)
2. `/pr-review`: verifier(be·fe) → reviewer → contract-checker(learning-calendar·users/me·quiz PATCH·attempts partial·POST quiz 본문) → ui-verifier(`/dashboard` 오늘 할 일·달력, `/me/settings` 학습 목표, `/analyses/{id}/quiz?only=`, 퀴즈 탭 문항 관리·더 만들기) → PR① 본문 `Roadmap: WP-7b (일부)`, @whans1996, 공통 파일 변경 목록
3. 그다음 2.1: AC6(이미 `ReviewSchedule.nextDate` 목표일 당김 있음 → 테스트 `ReviewScheduleTest#WP7_AC6_*` 확인), AC7 `PATCH /api/review-plans/{id}` planDate, AC8 `myLearning.learnedAt·nextPlanDate` → 2.5(12/10까지) → 2.2 → 2.7 → 2.6

## 막힌 점 / 결정 필요
- 없음. develop CI BE가 메모리·DB 연결로 빨간 상태(#414 뒤) → 김동환에게 알릴 것

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` · push 검증 중엔 gradle 돌리지 않기
- A 영역 파일 수정 → PR에 @whans1996. 공통 `UpdateProfileRequest`·`MyProfileResponse`·`api/users.js`·`MySettingsView`·`AnalysisService.isOwned`·퀴즈 프롬프트·스키마
- 레인 `final-v1` detached 남음

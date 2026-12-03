# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 20:39 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-343-userprofile-test-timeout

## 현재 기능

**#343 UserProfileView AC9 테스트 타임아웃** · 브랜치 `feature/issue-343-userprofile-test-timeout` · 로드맵 밖 이슈 작업 (12/04~12/14 빈 기간) · SF-2 PR #344 머지됨 12/03
## 진행
- ✅ `frontend/src/views/__tests__/UserProfileView.spec.js` AC9 닉네임 메뉴 테스트: `mountAt(App, '/')` → `mountAt(UserMenu, '/concepts')`, 로그인 뒤 `/users/3` 프로필 링크 확인. 단독 361ms → 107ms (c6c028b)
- ✅ `verify.mjs fe` 통과 (lint·test·build)
- 다른 App 전체 마운트: `AnalysisListView.spec.js`(A 영역, 2곳)·`App.spec.js`(#288에서 GSAP 끔)는 그대로. PR 본문에 적고 @whans1996 멘션
## 바로 다음 할 일
1. push → PR (`Closes #343`, 공통 파일이라 @whans1996 멘션) → CI 초록·Codex COMPLETE → 사람이 머지
2. 머지 뒤 `/clear` → `/pickup`. 남은 빈 기간: EV-3 AC2 앞당기기는 Gemini(김동환 선불) 비용 확인 먼저, ST-1 B 산출물(03·06·09)은 12/14 동결 뒤
## 막힌 점 / 결정 필요
- 없음
## 주의
- EV-3 브랜치 `feature/EV-3-v3-eval`(spec APPROVED, AC2 재채점 승인 대기)는 develop 미머지로 남아 있다
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출 금지. Gradle 한 번에 하나. stash pop 금지

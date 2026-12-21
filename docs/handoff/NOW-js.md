# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-21 22:54 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-11-journey-extras

## 현재 기능

**UX-11 흐름이 잘 보이게 더하는 것 3가지** · 브랜치 `feature/UX-11-journey-extras` (develop 1b5f069 = #583 머지 뒤) · Opus/medium · PR 올림

## 진행
- ✅ #577·#578·#583 머지: 정본 `docs/specs/FR-1-ui.md`, 시안 HTML `docs/specs/FR-1-ui-mockup.html`, 도트 길잡이, 레퍼런스 웹 보강
- ✅ 이 PR: 정본 14절 ① 헤더 "다음 한 걸음"(`journeyNext`, FR-1g) ② 면접 준비 첫 화면 = 흐름별 준비 상태(잠금 없음, FR-1e·1f) ③ 기존 `components/analysis/LevelSwitcher.vue`를 방 머리 수준 이름표로(FR-1a). 시안 ⑰ `InterviewHome` · ⑱ `LevelSwitch` (18장, 잘림 0건), 결정로그 1행
- ✅ 배포 사이트 확인: https://waycode-app.duckdns.org = `deploy-1221b`(#571까지). #572·#574·#577 이후는 미배포

## 바로 다음 할 일
1. PR CI 확인 → 사용자 머지
2. 사용자가 오늘 남은 작업 정리 중 — 받으면 그대로

## 막힌 점 / 결정 필요
- 없음

## 주의
- 시안 원본 `.dc.html`: scratchpad `fr1/project`(세션 임시) + `.harness/mockups/fr1-canvas/`(git 밖). HTML 재생성 스크립트 scratchpad `build_mockup.py`는 세션이 끝나면 사라짐 → 그 뒤엔 HTML 직접 수정
- FR-1 화면 구현·배포는 A(#575). 과금 LLM 금지

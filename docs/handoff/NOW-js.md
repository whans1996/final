# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-21 23:44 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-12-done

## 현재 기능

**12-21 마무리 → 다음 세션 대기** · 브랜치 `feature/UX-12-done` (develop = #587 머지 뒤) · Opus/medium · UX-12 완료 표시 PR

## 진행
- ✅ 오늘 머지: #577 정본 `docs/specs/FR-1-ui.md`·도트 길잡이 `WayBuddy` · #578 시안 HTML `docs/specs/FR-1-ui-mockup.html` · #583 레퍼런스 웹 보강(정본 9절, 시안 ⑭⑮⑯) · #585 다음 한 걸음·면접 준비 흐름별·수준 이름표(정본 14절, 시안 ⑰⑱) · #587 공통 `BaseButton` 최소 높이(375 복습 겹침)·수준 이름 숙련
- ✅ 사용자 작업 1~6 모두 정본·시안에 반영(4번만 코드). FR-1 화면 구현·배포는 A(#575, #584 FR-1a·#588 FR-1g 진행 중)
- ✅ 배포 사이트 = `deploy-1221b`(#571까지). #572 이후는 12/23 재배포 때

## 바로 다음 할 일
1. (새 세션, 팀원 파일과 안 겹치는 것) 개념 카드 상세 "함께 보면 좋은 카드"(정본 8절 #6): `views/concept/ConceptDetailView.vue`에, 지도 패널 `components/analysis/map/MapMethodPanel.vue`가 쓰는 `relatedConcepts` 데이터를 카드 단위로 받을 API가 있는지 먼저 확인(없으면 BE concept 쪽 — B 영역)
2. 관리자 화면 점검: 시드 관리자 계정 찾기(`backend/src/main/resources` 시드·`deploy/README.md`) → scratchpad 없으면 `node scripts/ui-check.mjs /admin ...`
3. (제안만) 복습·오답 노트의 "퀴즈 이어서 풀기 · 긴 저장소 이름" 짧게 — A 영역이라 손대지 않음

## 막힌 점 / 결정 필요
- 없음

## 주의
- 수준 이름은 입문·주니어·**숙련**(시니어 아님)
- 시안 원본은 `.harness/mockups/fr1-canvas/`(git 밖) + 캔버스 https://claude.ai/artifact/7CQXgGSAGTnzAS7LkJDNzG. 시안을 바꾸면 `FR-1-ui-mockup.html`도 같이(변환 스크립트는 세션 임시였음 → HTML 직접 수정)
- 과금 LLM 금지. 로컬 BE `local,demo` + DB `vibenote_e2e`, FE 5173

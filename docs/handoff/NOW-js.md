# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-19 19:57 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-3-map-lines

## 현재 기능

**UX-3 공부용 지도 선 얽힘 줄이기** · 브랜치 `feature/UX-3-map-lines` · **PR #552 머지 대기** (CI ✅, Codex ✅ f243f94) · Opus/high

## 진행
- ✅ 구현: `utils/studyMap.js` `orderRows`·`countCrossings`·`studyEdges`, 열 틈 64px. `StudyMap.vue` 가리키기·초점·연 파일 강조, `MapLegend` `back` 점선
- ✅ reviewer 반드시 2·권장 6 반영, `verify all` ✅(BE 95.5%), CI ✅(FE·E2E 6장면), Codex COMPLETE 지적 없음
- ✅ 완료 표시: 로드맵·WBS·간트 UX-3 12/19 PR #552

## 바로 다음 할 일
1. 사용자가 GitHub에서 PR #552 머지 → `/pickup`: `git switch develop && git pull`, 머지일이 12/19가 아니면 로드맵·WBS·간트 UX-3 끝 날짜 고치는 첫 커밋
2. FE 손보기 이어서(사용자 요청 "FE 더 손보자"): 다음 후보 AU-1 AC55 관리자 메뉴 하나로 → 새 브랜치 `feature/UX-4-…`, 로드맵·WBS·간트·결정로그 행 먼저
3. 12/21~ REL-1: 보고서 `docs/산출물/10-최종보고서.md` 먼저, 리허설은 A O-1b 뒤

## 막힌 점 / 결정 필요
- REL-1 리허설은 A O-1b 뒤, 제출 zip 이름용 지역·반·이름 (사람)

## 주의
- 로컬 BE `local,demo` + DB `vibenote_e2e`, FE 5173. 지도 확인: minjun@example.com 분석 1 `/analyses/1?tab=structure`
- 과금 LLM 금지(mock). eval 내용 기록 금지. Gradle 한 번에 하나
- stash@{0}(ST-1 시절 sf1-spec)은 건드리지 않음

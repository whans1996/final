# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-19 19:37 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-3-map-lines

## 현재 기능

**UX-3 공부용 지도 선 얽힘 줄이기** · 브랜치 `feature/UX-3-map-lines` · spec 없음(UX-2처럼 로드맵·결정로그 12-19로) · Opus/high

## 진행
- ✅ 12-19 UX-2 머지(PR #551), 주간 `/progress`(#550)
- ✅ UX-3 구현: `utils/studyMap.js` `orderRows`(barycenter 교차 줄이기)·`countCrossings`·`studyEdges`(옆면 나눠 찍기, 2열 이상은 줄 틈, back 점선, same 열 틈 곡선), 열 틈 32→64px. `StudyMap.vue` 가리키기·초점·열린 파일 선 강조(`data-state` on/off), `MapLegend` `back` 점선 견본. 테스트 `studyMap.spec.js` UX-3 4개·`StudyMap.spec.js` UX-3 3개, `verify fe` ✅
- ✅ 문서: 로드맵·WBS·간트 UX-3 행, 결정로그 12-19, 06 UX-3 절·사진 3장
- 🟡 커밋·`/pr-review` → PR

## 바로 다음 할 일
1. 커밋 3개(docs 행 / fix 코드 / docs 06) → `/pr-review` → PR (`Roadmap: UX-3`), Codex 루프
2. 사용자가 더 원하면 같은 브랜치에 FE 손보기 추가 (후보: AU-1 AC55 관리자 메뉴 하나로)
3. 12/21~ REL-1: 보고서 먼저, 리허설은 A O-1b 뒤

## 막힌 점 / 결정 필요
- REL-1 리허설은 A O-1b 뒤, 제출 zip 이름용 지역·반·이름 (사람)

## 주의
- 로컬 BE `local,demo` + DB `vibenote_e2e`, FE 5173 켜져 있음. 지도 확인은 minjun@example.com 분석 1 (`/analyses/1?tab=structure`)
- 과금 LLM 금지(mock). eval 내용 기록 금지. Gradle 한 번에 하나
- stash@{0}(ST-1 시절 sf1-spec)은 건드리지 않음

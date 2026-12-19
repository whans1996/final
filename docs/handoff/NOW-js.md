# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-19 19:47 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-3-map-lines

## 현재 기능

**UX-3 공부용 지도 선 얽힘 줄이기** · 브랜치 `feature/UX-3-map-lines` · spec 없음(로드맵·결정로그 12-19) · Opus/high

## 진행
- ✅ 구현: `utils/studyMap.js` `orderRows`(교차 줄이기)·`countCrossings`·`studyEdges`(면 나눠 찍기, 2열 이상은 줄 틈 0..rows-1·세로 구간 틈 1/4, back 점선, same 열 틈 곡선), 열 틈 64px. `StudyMap.vue` hover·focus·openFileId 강조(흐린 선 30%), `MapLegend` `back`
- ✅ reviewer: 반드시 2·권장 6 모두 반영 (커밋 0cef2d3), `verify fe` ✅, 사진 3장 다시 찍음
- ✅ PR 설명 `.harness/pr-UX-3.md` (Roadmap ✅ UX-3, 스크린샷 자리 `SCREENSHOTS`)
- 🟡 verifier 전체(all) 실행 중 → 끝나면 push

## 바로 다음 할 일
1. `git push -u origin feature/UX-3-map-lines` (timeout 600000) → `node scripts/pr-screens.mjs UX-3-study-map-desktop UX-3-study-map-hover-desktop UX-3-study-map-hover-dark` 출력으로 `.harness/pr-UX-3.md`의 `SCREENSHOTS` 바꾸기 → `gh pr create --base develop --title "fix(UX-3): 공부용 지도 선 얽힘 줄이기" --body-file .harness/pr-UX-3.md`
2. `node scripts/codex-review.mjs <PR> --request --wait --status` 백그라운드, CI 확인 → 초록이면 10단계 완료 표시(로드맵·WBS·간트 UX-3 끝 12/19, PR 번호)
3. 그다음 FE 손보기 후보: AU-1 AC55 관리자 메뉴 하나로 (새 브랜치)

## 막힌 점 / 결정 필요
- REL-1 리허설은 A O-1b 뒤, 제출 zip 이름용 지역·반·이름 (사람)

## 주의
- 로컬 BE `local,demo` + DB `vibenote_e2e`, FE 5173. 지도 확인: minjun@example.com 분석 1 `/analyses/1?tab=structure`
- 과금 LLM 금지(mock). eval 내용 기록 금지. Gradle 한 번에 하나 (verifier 끝난 뒤 push)
- stash@{0}(ST-1 시절 sf1-spec)은 건드리지 않음

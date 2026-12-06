# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 23:16 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-382-structure-graph-zoom

## 현재 기능

**#382 U-1b 구조 그래프 과확대·미니맵 가림** · 브랜치 `feature/issue-382-structure-graph-zoom` · PR 아직 없음 · FE만, API 변경 없음

## 진행
- ✅ PR #409 머지 (12/06 23:11) · #408 닫힘
- ✅ #382 수정 (0afc0f0): `StructureGraph.vue` `fitAll()`에 `maxZoom: FIT_MAX_ZOOM(1)`, 미니맵은 `showMinimap` = 640px 이상 && 간선에 닿은 노드 5개 이상(`MINIMAP_MIN_NODES`)
- ✅ 테스트 `#382 …` 2건 + AC9 fixture `STRUCTURE_5`로 교체 (`StructureGraph.spec.js`) · `verify.mjs fe` 통과
- ✅ spec U-1b AC5·AC9·관련 이슈, 산출물 06 화면설계서 SC-07 줄 갱신

## 바로 다음 할 일
1. `/pr-review` → PR 열기 (`Closes #382`, Roadmap 줄 없음/이슈 PR)
2. CI 초록 + Codex COMPLETE → 사람이 GitHub에서 머지
3. 그다음: 내 영역 이슈 없음. 로드맵 다음 B 항목 EV-3은 12/15~ (원격 `feature/EV-3-v3-eval`)

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 레인 `final-v1` 작업 트리 detached로 남음 (사람 확인 대기)
- 상대 PR #406이 공통 `usePolling`·B `LandingSample.vue`를 바꿈 → 머지되면 `git merge origin/develop`
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다

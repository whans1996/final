# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 23:24 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-382-structure-graph-zoom

## 현재 기능

**#382 U-1b 구조 그래프 과확대·미니맵 가림** · 브랜치 `feature/issue-382-structure-graph-zoom` · **PR #410** (`Closes #382`) · FE만, API 변경 없음

## 진행
- ✅ PR #409 머지 (12/06 23:11) · #408 닫힘
- ✅ #382 수정 (0afc0f0): `StructureGraph.vue` `fitAll()`에 `maxZoom: FIT_MAX_ZOOM(1)`, `showMinimap` = 640px 이상 && 간선에 닿은 노드 5개 이상(`MINIMAP_MIN_NODES`)
- ✅ reviewer 반드시 0 · 권장 3 반영 (c356fca) · ui-verifier 랜딩 코드 지도 회귀 없음 · `verify.mjs fe` 통과
- ✅ PR #410 열림 · **Codex ✅ 535e3ff** (지적 없음) · CI Frontend 진행 중이었음

## 바로 다음 할 일
1. `gh pr checks 410` 초록 확인 → 사람이 GitHub에서 머지 (spec·로드맵 일정 변경 없음, 완료 표시 커밋 불필요). 머지 전 상대 PR #406이 먼저 들어오면 `git merge origin/develop` → push → CI
2. 머지 뒤 `/pickup`: #382 닫혔는지 확인, develop으로 switch
3. 그다음: 내 영역 열린 이슈 없음. 로드맵 다음 B 항목 EV-3은 12/15~ (원격 `feature/EV-3-v3-eval`, 새 GMS 키 필요). 그 전 빈 기간은 사용자와 정한다

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 레인 `final-v1` 작업 트리 detached로 남음 (사람 확인 대기)
- 상대 PR #406이 공통 `usePolling`·B `LandingSample.vue`를 바꿈 → 머지되면 `git merge origin/develop`
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다

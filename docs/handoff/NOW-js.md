# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 23:18 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-382-structure-graph-zoom

## 현재 기능

**#382 U-1b 구조 그래프 과확대·미니맵 가림** · 브랜치 `feature/issue-382-structure-graph-zoom` · PR 아직 없음 (설명 초안 `.harness/pr-issue-382.md`) · FE만, API 변경 없음

## 진행
- ✅ PR #409 머지 (12/06 23:11) · #408 닫힘
- ✅ #382 수정 (0afc0f0): `StructureGraph.vue` `fitAll()`에 `maxZoom: FIT_MAX_ZOOM(1)`, `showMinimap` = 640px 이상 && 간선에 닿은 노드 5개 이상(`MINIMAP_MIN_NODES`)
- ✅ reviewer 반드시 0 · 권장 3 반영 (c356fca): 결정로그 행, 테스트 "#382 미니맵 기준은 그려진 전체 노드 수라…", `Closes #382`
- ✅ spec U-1b AC5·AC9·관련 이슈, 산출물 06 SC-07 갱신 · `verify.mjs fe` 통과
- 🟡 ui-verifier: 랜딩 `/` 샘플 구조 탭(노드 8개) 데스크톱·모바일 확인 중

## 바로 다음 할 일
1. ui-verifier 스크린샷을 `docs/산출물/screens/`에 넣을지 판단 → `.harness/pr-issue-382.md`의 `SCREENSHOTS` 자리 채우기 (`node scripts/pr-screens.mjs SC-07`)
2. push (`TMPDIR=… git push -u origin feature/issue-382-structure-graph-zoom`) → 사용자 확인 뒤 `gh pr create --base develop --title "fix(U-1b): 작은 구조 그래프 과확대·미니맵 가림 (#382)" --body-file .harness/pr-issue-382.md`
3. `node scripts/codex-review.mjs <PR> --request --wait --status` (백그라운드) → COMPLETE + CI 초록이면 사람이 머지

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 레인 `final-v1` 작업 트리 detached로 남음 (사람 확인 대기)
- 상대 PR #406이 공통 `usePolling`·B `LandingSample.vue`를 바꿈 → 머지되면 `git merge origin/develop`
- EV-3(12/15~): NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다

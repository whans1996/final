# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 20:49 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1b-structure-graph-flow

## 현재 기능

**U-1b 인터랙티브 구조 그래프 (mermaid → Vue Flow)** · spec `docs/specs/U-1b-structure-graph-flow.md` **APPROVED (11-29)** · 브랜치 `feature/U-1b-structure-graph-flow` · 로드맵 U-1b 11/30
U-1a는 PR #271 머지 완료(11/29)

## 진행

- ✅ spec 승인 (AC1~AC15). 사용자 결정: Vue Flow로 교체(토글 없음), 레이어 열 직접 배치(dagre·elk 안 씀), 이웃 강조·필터·미니맵·노드 드래그 모두, 모바일은 같은 그래프 + 터치
- 구현 아직 없음

## 바로 다음 할 일

1. `/clear` → `/implement U-1b` (Opus/high)
2. `npm i -E @vue-flow/core@1.48.2 @vue-flow/minimap@1.5.4 @vue-flow/background@1.3.2`, CODEOWNERS에 `/frontend/src/components/graph/`·`/frontend/src/utils/**/structureGraph.*` → @JoonseobKim
3. AC1~AC4 red: `frontend/src/utils/__tests__/structureGraph.spec.js` (`buildGraph`·`layoutGraph`·`neighborsOf`·`filterGraph`) → `src/utils/structureGraph.js`
4. 이어서 `components/graph/StructureGraph.vue`·`StructureNode.vue`·`StructureNodePanel.vue`(AC5~AC13), `AnalysisStructureTab.vue` 진입점(AC14·AC15)

## 막힌 점 / 결정 필요
- 일정: 하루를 넘기면 로드맵 U-1b 끝을 12/01로 미룬다(LP-1 12/03까지 B 일정 비어 있음)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- `components/analysis/`는 A(@whans1996) 파일 → 구현 PR에서 멘션
- `feature/issue-241-fe-deps-check`는 하네스(김동환 담당)라 손대지 않음

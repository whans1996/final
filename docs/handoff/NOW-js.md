# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 20:54 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1b-structure-graph-flow

## 현재 기능

**U-1b 인터랙티브 구조 그래프 (mermaid → Vue Flow)** · spec `docs/specs/U-1b-structure-graph-flow.md` APPROVED (11-29) · 브랜치 `feature/U-1b-structure-graph-flow` · 로드맵 U-1b 11/30

## 진행

- ✅ 의존성 `@vue-flow/core@1.48.2`·`minimap@1.5.4`·`background@1.3.2` (고정), CODEOWNERS `components/graph/`·`structureGraph.*` → B
- ✅ AC1~AC4 `src/utils/structureGraph.js` (`buildGraph`·`layoutGraph`·`neighborsOf`·`filterGraph`, `LAYER_COLOR_TOKENS`) + `utils/__tests__/structureGraph.spec.js` 16개 green
- 🔨 AC5~AC13 그래프 컴포넌트 진행 중

## 바로 다음 할 일

1. `src/components/graph/StructureNode.vue`(button 루트, `aria-label="{이름}, {레이어}"`, `title`=경로, `data-dimmed`, 레이어 색 띠) · `StructureNodePanel.vue`(aria-live, 쓰는/쓰이는 파일 수, 파일 탭 링크, 선택 해제)
2. `StructureGraph.vue`: `useVueFlow(id)`의 fitView·zoomIn·zoomOut, `zoomOnScroll=false`·`preventScrolling=false`·`zoomActivationKeyCode=['Meta','Control']`, min 0.2/max 2, `nodesFocusable=false`(노드 button이 포커스), 필터 줄·컨트롤·미니맵(≥640 matchMedia)·배치 되돌리기. 테스트는 `@vue-flow/core` stub mock
3. `AnalysisStructureTab.vue`(A 파일) 진입점 AC14·AC15 → ui-verifier

## 막힌 점 / 결정 필요
- 일정: 하루를 넘기면 로드맵 U-1b 끝을 12/01로 미룬다(LP-1 12/03까지 B 일정 비어 있음)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- `components/analysis/`는 A(@whans1996) 파일 → 구현 PR에서 멘션
- `feature/issue-241-fe-deps-check`는 하네스(김동환 담당)라 손대지 않음

# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 20:59 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1b-structure-graph-flow

## 현재 기능

**U-1b 인터랙티브 구조 그래프 (mermaid → Vue Flow)** · spec `docs/specs/U-1b-structure-graph-flow.md` APPROVED (11-29) · 브랜치 `feature/U-1b-structure-graph-flow` · 로드맵 U-1b 11/30

## 진행

- ✅ 의존성 `@vue-flow/core@1.48.2`·`minimap@1.5.4`·`background@1.3.2` (고정), CODEOWNERS `components/graph/`·`structureGraph.*` → B
- ✅ AC1~AC4 `src/utils/structureGraph.js` (`buildGraph`·`layoutGraph`·`neighborsOf`·`filterGraph`, `LAYER_COLOR_TOKENS`) + `utils/__tests__/structureGraph.spec.js` 16개 green
- ✅ AC5~AC13 `components/graph/StructureGraph.vue`·`StructureNode.vue`·`StructureNodePanel.vue` + `__tests__/` 26개 green (VueFlow stub mock). 화면 확인(AC10·AC11)은 ui-verifier 남음
- 🔨 AC14·AC15 진입점

## 바로 다음 할 일

1. `components/analysis/AnalysisStructureTab.vue`(A 파일): `<MermaidDiagram>` → `defineAsyncComponent(() => import('@/components/graph/StructureGraph.vue'))`, 로딩 "그래프를 준비하는 중…"(role=status), 실패 "그래프를 그리지 못했어요." + 다시 시도(청크 재요청), `buildStructureMermaid` import 삭제. 테스트 `analysis/__tests__/AnalysisStructureTab.spec.js` 수정
2. `npm run build`로 `@vue-flow` 별도 청크 확인 → BE local + FE dev 띄워 ui-verifier (데스크톱·375 × 라이트·다크, 휠 스크롤)
3. 산출물 06 SC-07 구조 탭 갱신 → `/pr-review` (@whans1996 멘션)

## 막힌 점 / 결정 필요
- 일정: 하루를 넘기면 로드맵 U-1b 끝을 12/01로 미룬다(LP-1 12/03까지 B 일정 비어 있음)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- `components/analysis/`는 A(@whans1996) 파일 → 구현 PR에서 멘션
- `feature/issue-241-fe-deps-check`는 하네스(김동환 담당)라 손대지 않음

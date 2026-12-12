# U-1b 인터랙티브 구조 그래프 (mermaid → Vue Flow)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #273) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | U-1b (U-1을 a 흐름 재생 / b 구조 그래프 Vue Flow / c 퀴즈·복습 보상 / d 랜딩 GSAP로 나눔, 11-29) |
| 우선순위 | T1 |
| 영역 오너 | B 김준섭 (카드·소셜·디자인 공통) |
| 관련 필수 요구사항 | 명세서 "확장"(구조 시각화·재미 요소). 기획서 6절 U-1, 7.4b 문제 4 "전체 구조가 보이지 않음"(U-1 그래프 연출), 결정로그 11-25 UI(시그니처 코드 지도, 분석·구조 화면 = 신뢰, 모션 reduced-motion 준수) |
| 의존 spec | F-21a 구조 그래프 (DONE, `GET /api/analyses/{id}/structure`의 `nodes`·`edges`·`edgesTruncated`), F-29a 디자인 토큰, U-1a `useReducedMotion` |
| 관련 이슈 | #382 (12-06: 작은 그래프 과확대·미니맵 가림 → AC5·AC9) |
| 승인 | JoonseobKim 2026-11-29 |

## 1. 목적

구조 탭의 mermaid 그림은 정적 이미지라 파일이 20~60개가 되면 글자가 작아지고, "이 파일이 어디와 이어지는지"를 보려면 연결 목록을 따로 읽어야 한다.
그림을 **Vue Flow 인터랙티브 그래프**로 바꿔 이동·확대, 노드를 고르면 직접 연결된 파일만 밝아지는 **이웃 강조**, 레이어·연결 종류 필터, 미니맵, 노드 드래그를 넣는다 (시그니처 "코드 지도", 결정로그 11-25).
BE·API는 바꾸지 않는다. F-21a의 "코드에서 확정한 연결만 그린다" 원칙과 연결 목록·확인하지 못한 연결 목록은 그대로 둔다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1 레이어 순서대로 열을 만든다`

### 배치·변환 (`src/utils/structureGraph.js`, 순수 함수, B 새 파일)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | F-21a 응답 `{ nodes, edges }` | `buildGraph(structure)` 하면 | 간선 정리는 F-21a AC14와 같다: 양 끝이 `nodes`에 없는 간선은 버리고, 같은 `(from, to, type)`은 한 번만, 간선이 있는 파일만 노드로 만든다. 노드 id `f{fileId}`, 간선 id `e{from}-{to}-{type}`. 노드 data는 `{ fileId, name, path, layer, layerLabel, role }`, 간선 data는 `{ type, line }`. `HTTP`는 `kind: 'api'`, `IMPORT`·`MYBATIS`는 `kind: 'code'` |
| AC2 | AC1 결과 | 배치하면 | **레이어 행 배치** (11-29 개정, #274): 노드가 있는 레이어만 `LAYER_ORDER` 순서로 위에서 아래로 놓고(레이어 사이 `LAYER_GAP` 140px), 한 레이어 안은 왼쪽부터 한 줄에 `ROW_SIZE` 3개씩(노드 간격 `NODE_GAP` 240px), 넘치면 그 레이어 안 다음 줄(`ROW_GAP` 72px)에 둔다. 위치는 정수 px. 간선은 노드 아래(나감)에서 위(들어옴)로 붙는다. 순서는 첫 레이어는 `fileId` 오름차순이고, 그다음 레이어는 앞 레이어들에서 이어진 노드 순번의 평균(무게중심)이 작은 순, 같으면 `fileId` 순이다. 앞 레이어와 연결이 없는 노드는 그 레이어 맨 뒤에 `fileId` 순으로 둔다. 레이어 칩·Tab 순서도 이 배치(위→아래, 왼→오)를 따른다. 입력이 같으면 위치도 늘 같다 |
| AC3 | 노드 id와 AC1 결과 | `neighborsOf(graph, nodeId)` 하면 | `{ nodeIds, edgeIds }`: 그 노드, 그 노드와 간선 하나로 이어진 노드(들어오는·나가는 쪽 모두), 그 간선들. 없는 id면 빈 집합 |
| AC4 | 숨길 레이어 집합과 숨길 연결 종류(`code`·`api`) | `filterGraph(graph, { hiddenLayers, hiddenKinds })` 하면 | 숨긴 레이어의 노드와 그 노드에 닿은 간선, 숨긴 종류의 간선을 뺀다. 남은 노드는 간선이 없어져도 그 자리(AC2 위치)에 남는다(필터를 바꿀 때 노드가 뛰지 않게). 다시 켜면 원래 상태로 돌아온다 |

### 그래프 화면 (`src/components/graph/StructureGraph.vue`, B 새 컴포넌트)

| ID | Given | When | Then |
|---|---|---|---|
| AC5 | 간선이 있는 `DONE` 분석의 구조 탭(주인·공개 분석을 보는 타인 모두) | 탭을 열면 | 기존 mermaid 그림 자리에 Vue Flow 그래프가 그려진다: 노드 = 파일 이름(텍스트 보간, `v-html` 없음) + 레이어 라벨 + 레이어 색 띠, 마우스를 올리면 경로(`title`). `code` 간선은 실선 화살표, `api` 간선은 진한 실선·열린 화살촉 + `HTTP` 라벨 (12-11 개정 #463: 점선은 AI 해석 흐름 선로에만 쓴다). 처음에는 `fitView`로 전체가 보인다(1배보다 크게 확대하지 않는다, `maxZoom: 1`, #382). 범례는 간선 종류(색·HTTP 라벨)와 확인 등급(실선·점선)을 나눠 "종류: 회색 선·닫힌 화살촉 = 코드 참조 · 진한 선·열린 화살촉 + HTTP = API 호출 · 확인: 실선 = 코드에서 확정"로 쓰고 (12-11 개정 #463), `edgesTruncated` 안내·연결 없는 파일·연결 목록·확인하지 못한 연결은 F-21a AC14·AC15 그대로다 |
| AC6 | 그래프에서 | 노드를 누르거나, 노드에 포커스를 두고 Enter·Space를 누르면 | 그 노드가 선택된다: AC3의 노드·간선만 진하게, 나머지는 흐리게(`data-dimmed="true"`, 불투명도 0.4 — 11-30 #274 다크 가독성으로 0.25에서 올림) 그린다. 그래프 옆(375px에서는 아래) 상세 패널에 파일 이름, 경로, 레이어 라벨, 역할(`role`, null이면 "역할 설명이 없어요."), "이 파일이 쓰는 파일 n개 · 이 파일을 쓰는 파일 m개"(보이는 간선 기준), "파일 탭에서 열기" 링크(`?tab=files&file={fileId}`)가 나온다. 같은 노드를 다시 누르거나, 빈 배경을 누르거나, Esc를 누르거나, 패널의 "선택 해제"를 누르면 선택이 풀리고 모두 원래 진하기로 돌아온다 |
| AC7 | 그래프 위 필터 줄 | 레이어 칩(노드가 있는 레이어만, `aria-pressed`)이나 "코드 참조"·"API 호출" 토글을 누르면 | AC4대로 노드·간선을 숨긴다(API 호출 토글은 `api` 간선이 하나라도 있을 때만 보인다). 선택한 노드가 숨겨지면 선택을 푼다. 보이는 간선이 0개가 되면 그래프 위에 "선택한 조건에 맞는 연결이 없어요." 안내와 "필터 초기화" 버튼(모두 켬)을 보인다. 필터는 연결 목록·확인하지 못한 연결 목록에 영향을 주지 않는다 |
| AC8 | 그래프에서 | 노드를 끌면 | 노드가 옮겨지고 붙은 간선이 따라온다. 위치는 저장하지 않는다(탭을 다시 열면 AC2 배치). 노드를 하나라도 옮겼으면 "배치 되돌리기" 버튼이 나타나고, 누르면 AC2 위치로 돌아가고 `fitView`한다. 끄는 동작은 선택(AC6)으로 치지 않는다 |
| AC9 | 그래프 오른쪽 아래 | 그리면 | 직접 만든 확대·축소·"전체 보기" 버튼(lucide 아이콘, 한국어 `aria-label`·`title`)이 있고, 640px 이상이고 노드가 5개 이상이면 미니맵(`@vue-flow/minimap`, 끌어서 이동 가능, 노드 색 = 레이어 색)이 있다. 640px 미만이거나 노드가 4개 이하이면 미니맵을 그리지 않는다(작은 그래프의 노드를 가리지 않게, #382). 배경은 점 무늬(`@vue-flow/background`) |
| AC10 | 데스크톱과 375px 화면에서 | 그래프를 쓰면 | 그래프 상자는 높이 고정(640px 이상 560px, 미만 420px)이고 페이지 가로 스크롤이 없다. 마우스 휠만 굴리면 **페이지가 스크롤**되고(그래프가 가로채지 않음), Ctrl·⌘ + 휠이나 두 손가락 핀치로 확대한다. 끌기·한 손가락 끌기로 이동한다. 확대 범위 0.2~2배 |
| AC11 | 라이트·다크 두 테마에서 | 그래프를 열면 | 노드·간선·라벨·미니맵·컨트롤 색이 토큰(`surface`·`text`·`text-muted`·`border`·`primary`·`highlight` 등)에서 오고 다크에서 바뀐다(Tailwind 기본 팔레트·고정 hex 없음). 노드 글자와 흐린 노드가 둘 다 구분돼 읽힌다(ui-verifier 스크린샷) |
| AC12 | `prefers-reduced-motion: reduce`일 때 / `no-preference`일 때 | `fitView`·"전체 보기"·"배치 되돌리기"·강조 전환을 하면 | reduce: 애니메이션 없이 바로(`duration: 0`, 강조 전환 없음). no-preference: 300ms. 점선 간선을 흐르게 하는 애니메이션(`animated`)은 어느 쪽에서도 쓰지 않는다 |
| AC13 | 키보드·스크린리더 사용자 | 그래프를 쓰면 | 그래프 상자는 `role="group"`·`aria-label="파일 의존 그래프 (노드 n개, 연결 m개)"`, 노드는 Tab으로 닿고 `aria-label="{파일 이름}, {레이어 라벨}"`, 필터·컨트롤·패널 버튼은 모두 키보드로 닿는다. 노드를 선택하면 상세 패널 내용이 `aria-live="polite"`로 읽힌다. 그래프를 쓰지 못해도 같은 정보는 "연결 목록"에 있다 |

### 불러오기 (구조 탭 진입점)

| ID | Given | When | Then |
|---|---|---|---|
| AC14 | 앱을 처음 열 때 / 구조 탭을 열 때 | | 구조 탭을 열기 전에는 Vue Flow를 불러오지 않는다(`StructureGraph`는 `StructureGraphLoader`의 `defineAsyncComponent` 동적 import). `npm run build` 결과에서 `@vue-flow/*`는 진입 청크가 아닌 별도 청크에 있다. 불러오는 동안 그래프 자리에 "그래프를 준비하는 중…"(`role="status"`) |
| AC15 | 그래프 청크 불러오기나 그리기가 실패할 때 | | 그래프 자리에 "그래프를 그리지 못했어요."와 "다시 시도"(청크를 다시 부름)를 보인다. 범례·연결 목록·확인하지 못한 연결 목록은 그대로 보인다. 간선이 0개인 분석은 F-21a AC15대로 그래프 없이 "파일 사이 연결을 찾지 못했습니다."와 레이어별 목록이다(Vue Flow를 불러오지 않음) |

## 3. API 계약

없음. 기존 `GET /api/analyses/{id}/structure`(F-21a 3절)를 그대로 쓴다. `openapi.json` 변경 없음.

## 4. DB 변경

- Flyway: 없음

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | SC-07 구조 탭 `/analyses/:id?tab=structure` (라우트 변경 없음) |
| 새 컴포넌트 (B) | `src/components/graph/StructureGraphLoader.vue`(진입점: 동적 import·준비 중·실패 + 다시 시도, 그래프 아래 오류만 잡음. reviewer 지적으로 탭에서 옮김 11-29), `src/components/graph/StructureGraph.vue`(Vue Flow 래퍼, 필터 줄·컨트롤·미니맵·상세 패널), `src/components/graph/StructureNode.vue`(커스텀 노드), `src/components/graph/StructureNodePanel.vue`(상세 패널). Tailwind + 토큰. scoped 스타일은 Vue Flow 기본 CSS 덮어쓰기(`.vue-flow__*`를 토큰 색으로)만 (`frontend/CLAUDE.md` 예외: 토큰으로 안 되는 그래프 라이브러리 스타일) |
| 새 유틸 (B) | `src/utils/structureGraph.js`(`buildGraph`·`layoutGraph`·`neighborsOf`·`filterGraph`, `NODE_GAP`·`ROW_GAP`·`LAYER_GAP`·`ROW_SIZE`, 레이어 → 색 토큰 이름) |
| A 파일 최소 수정 | `src/components/analysis/AnalysisStructureTab.vue`: `<MermaidDiagram>` 자리를 `<StructureGraphLoader :structure>`로 바꾼다(로딩·실패 AC14·AC15는 Loader가 한다). `buildStructureMermaid`·`MermaidDiagram` import를 지운다. 그 밖(범례·목록·스타일)은 고치지 않는다(AM-1 이전 안 함). `MermaidDiagram.vue`·`utils/mermaid.js`와 그 테스트는 지우지 않는다(F-21a 5절 "F-21b 재사용"). (12-12 #468 개정: 쓰는 곳이 없어 두 파일·테스트·`mermaid` 의존성을 지웠다, 결정 D14) PR에 @whans1996 멘션 |
| API 함수 | 기존 `src/api/analyses.js`의 `fetchAnalysisStructure()` (변경 없음) |
| 의존성 | `@vue-flow/core`(1.48.2)·`@vue-flow/minimap`(1.5.4)·`@vue-flow/background`(1.3.2) 추가, 버전 고정, 모두 MIT. `@vue-flow/controls`는 쓰지 않는다(버튼 이름이 영어라 직접 만든다). 레이아웃 라이브러리(dagre·elk)는 쓰지 않는다 |
| CODEOWNERS | `/frontend/src/components/graph/`·`/frontend/src/utils/**/structureGraph.*` → @JoonseobKim |
| 상태별 UI | 그래프 준비 중(AC14) / 그리기 실패 + 다시 시도(AC15) / 필터 결과 0개 + 필터 초기화(AC7) / 간선 0개(F-21a AC15 그대로) |

## 6. LLM (AI 기능만)

해당 없음 (LLM 호출 없음).

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1~AC4 | `src/utils/__tests__/structureGraph.spec.js` (직접 쓴 작은 nodes·edges. eval 데이터 쓰지 않음) | Vitest 단위 |
| AC5~AC9, AC12, AC13 | `src/components/graph/__tests__/StructureGraph.spec.js` (`@vue-flow/core`의 `VueFlow`를 props·이벤트를 받는 stub으로 mock, `useVueFlow`의 `fitView`·`zoomIn` 등 spy, `matchMedia` mock), `StructureNode.spec.js`, `StructureNodePanel.spec.js` | Vitest 컴포넌트 |
| AC5·AC14·AC15 진입 | `src/components/analysis/__tests__/AnalysisStructureTab.spec.js` 케이스 수정 (A 파일. mermaid mock → `StructureGraph` mock, 그래프 밖 범례·목록), 준비 중·청크 reject·그리기 실패·다시 시도는 `components/graph/__tests__/StructureGraphLoader.spec.js`(loader prop 주입) | Vitest 컴포넌트 |
| AC14 | 빌드 청크 확인 (`/pr-review` 때 `npm run build` 출력) | 수동 |
| AC10·AC11 (+AC5~AC9 실제 동작) | ui-verifier: `/analyses/:id?tab=structure` 데스크톱·375px × 라이트·다크, 노드 선택·필터 하나 끄기·노드 끌기·휠 스크롤이 페이지를 움직이는지 | 화면 점검 |

## 8. 범위 밖

- BE·`openapi.json` 변경, AI 추정 연결 (F-21a 원칙 그대로)
- F-21b 메서드 단위 흐름 그래프, 실행 흐름 탭의 그래프화 (U-1a 재생과 별개)
- 노드 위치 저장, 이미지 내려받기, 노드 묶기(레이어 접기), 검색
- dagre·elk 같은 자동 레이아웃, 간선 교차 최소화 반복
- "이해한 영역이 밝아짐"(학습 진도와 연결한 코드 지도. 학습 데이터는 A의 L-1c 뒤에 따로 판단)
- `AnalysisStructureTab.vue`의 Tailwind 이전 (AM-1), `MermaidDiagram`·`utils/mermaid.js`·`mermaid` 의존성 삭제

## 9. 결정 필요

- 없음 (11-29 사용자 결정: Vue Flow로 교체(토글 없음), 레이어 열 직접 배치(11-29 #274에서 레이어 행 배치로 개정), 이웃 강조·필터·미니맵·노드 드래그 모두, 모바일은 같은 그래프 + 터치)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/U-1b-structure-graph-flow`
- [x] Flyway 마이그레이션 (없음)
- [x] AC별 실패 테스트 작성 (red 확인) — AC1~AC15 ✅ (AC10·AC11 화면은 ui-verifier)
- [x] FE 구현 (green) — AC1~AC15 ✅ (`utils/structureGraph.js`, `components/graph/`, 진입점 `StructureGraphLoader.vue`(탭에서 사용). 빌드: 진입 청크에 `@vue-flow` 없음, `StructureGraph-*.js` 별도 청크)
- [x] `@vue-flow/core`·`minimap`·`background` 의존성 추가 (버전 고정), CODEOWNERS 줄 추가
- [x] ui-verifier 통과 (데스크톱·모바일, 라이트·다크) — 11-29 하네스 로그인 만료로 보류 → #274에서 확인 (11-29~30, 1024 미만 높이 버그 수정·레이어 행 배치 개정)
- [x] reviewer 지적 사항 반영 (반드시 수정 3건 + 권장 7건)
- [x] 산출물 반영 (`docs/산출물/06-화면설계서.md` SC-07 구조 탭, 01 F-21, README. SC-07 스크린샷 교체는 #274)
- [x] PR CI 초록 (@whans1996 멘션: A 파일 `AnalysisStructureTab.vue`·테스트), Codex ✅ 56e0ae4
- [x] 상태 DONE (PR #273)

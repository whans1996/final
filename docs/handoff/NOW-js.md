# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 19:56 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1a-flow-replay

## 현재 기능

**U-1a 실행 흐름 재생 (Shiki + 형광펜 이동)** · spec `docs/specs/U-1a-flow-replay.md` APPROVED 11-29 · 브랜치 `feature/U-1a-flow-replay` · `/implement U-1a` 진행 중
이번 세션 목표: AC1~AC4 → AC5·AC6 (ShikiCode) → AC7~AC12 (FlowReplay)

## 진행

- ✅ AC1~AC4 `src/utils/symbolRange.js` `findSymbolRange` + `src/utils/__tests__/symbolRange.spec.js` 31개 통과 (주석·문자열을 공백으로 지운 뒤 정규식·괄호 짝. .vue는 <script>만, XML은 `<!-- -->` 지움)
- 이름 하나만 온 symbol은 타입 선언 줄 → 없으면 같은 이름 함수, `a.b.Type`처럼 끝이 타입이면 그 줄 (spec AC2 해석)

## 바로 다음 할 일

1. AC5·AC6: `npm i -E shiki` → `src/utils/shikiLang.js`(확장자→언어) + `shikiLang.spec.js`, `src/composables/useShiki.js`(`shiki/core` + `shiki/engine/javascript` + 언어·테마 개별 동적 import, 모듈 캐시, `tokenize(code, lang)`), `src/components/replay/ShikiCode.vue` + `__tests__/ShikiCode.spec.js`(`vi.mock('@/composables/useShiki')`)
2. AC7~AC12: `src/components/replay/FlowReplay.vue` + `useReducedMotion.js`, 그다음 `AnalysisFlowCard.vue` 진입 버튼·`AnalysisFlowsTab.vue` analysisId 한 줄·CODEOWNERS 줄

## 막힌 점 / 결정 필요
- 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.** symbolRange 테스트 조각은 직접 쓴 것
- A 파일(`AnalysisFlowCard.vue`·`AnalysisFlowsTab.vue`)을 고치면 PR에 @whans1996 멘션
- `feature/issue-241-fe-deps-check`는 하네스(김동환 담당)라 손대지 않음

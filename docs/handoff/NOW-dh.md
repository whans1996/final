# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 21:56 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/W-1-web-outer-layer

## 현재 기능

**W-1 실행 흐름에 웹 바깥 층** (12/07~, 계획 12/08~12/14) · 브랜치 `feature/W-1-web-outer-layer` · spec `docs/specs/W-1-web-outer-layer.md` **APPROVED** (12-07) · 사용자 지시(12-07): 구현 → `/pr-review` → PR, 머지 직전까지 진행

## 진행
- ✅ spec 승인 (글은 FE 상수 수준 3종, 재생에는 안 넣음, "웹 흐름 접기" 기본 펼침), 결정로그 행
- ✅ BE AC3~AC8 (f920e52a): `ApiPathMatcher.resolve`, 숨은 `httpCalls`, `flow/web` Reader·Builder·카드 이름 표
- ✅ BE AC1·AC2·AC9·AC10: `FlowWebLayerService.attach`(LRU, 실패 시 null)·`FlowController`가 트랜잭션 뒤 붙임·`FlowMapper.findPublishedConcepts`·`FlowResponse.webLayer`·openapi
- ⬜ FE AC11~AC13: `utils/webLayerTemplates.js`, `components/analysis/FlowWebStep.vue`, `AnalysisFlowCard`(앞뒤·접기), `AnalysisFlowsTab`(level 전달)

## 바로 다음 할 일
1. FE: `src/utils/__tests__/webLayerTemplates.spec.js`(9 key × 3 수준) red → 템플릿 → `FlowWebStep.spec.js` → `AnalysisFlowCard.spec.js` W1 케이스(앞뒤 순서·근거 select-file·카드 RouterLink·접기) → `AnalysisFlowsTab`이 `levelStore` 지금 수준을 `level`로 넘김
2. 그다음 `/pr-review` (contract-checker·ui-verifier·reviewer), 산출물 06 SC-07·07 API 명세·로드맵·WBS·간트
- 작업 트리의 `docs/점검/2026-12-07-학습설계-최종정리.md`는 이 세션 것이 아님 → 커밋하지 않는다

## 막힌 점 / 결정 필요
- 없음 · 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 커밋 전 `backend`에서 `./gradlew spotlessApply`
- 구조 응답 JSON·openapi 구조 스키마는 바뀌면 안 된다 (httpCalls는 `@JsonIgnore`·`@Schema(hidden)`)
- `JavaComments.strip`은 블록 주석을 한 칸으로 줄여 줄 번호가 밀린다 → 웹 근거는 `WebFactsReader.blank`(줄 유지)
- 공통 파일 안 건드림 (concept 패키지 대신 `FlowMapper`)

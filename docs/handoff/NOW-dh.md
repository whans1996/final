# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 21:45 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/W-1-web-outer-layer

## 현재 기능

**W-1 실행 흐름에 웹 바깥 층** (12/07~, 계획 12/08~12/14) · 브랜치 `feature/W-1-web-outer-layer` · spec `docs/specs/W-1-web-outer-layer.md` **APPROVED** (12-07) · 사용자 지시(12-07): 구현 → `/pr-review` → PR, 머지 직전까지 진행

## 진행
- ✅ WP-9 PR #425 머지(12/07), 레인 wp-4(PR #423 머지)·vigilant-pare 정리 → 동시 세션 1/2
- ✅ W-1 spec 승인 (결정: 글은 FE 상수 수준 3종, 재생에는 안 넣음, 카드마다 "웹 흐름 접기" 기본 펼침), 결정로그 행
- ⬜ BE: 5.1 `ApiMatch.endpoint`·`StructureLinks.httpCall`·`AnalysisStructureResponse.httpCalls`(숨김) → 5.2 `flow/web/WebLayerBuilder` → 5.3 `WebFactsReader`·`FlowWebLayerService`(LRU)·`FlowMapper.findPublishedConceptIds`·`FlowResponse.webLayer`
- ⬜ FE: `utils/webLayerTemplates.js`, `components/analysis/FlowWebStep.vue`, `AnalysisFlowCard`(앞뒤·접기), `AnalysisFlowsTab`(level 전달)

## 바로 다음 할 일
1. `/implement W-1`: AC3부터 — `ApiPathMatcherTest#W1_AC3_*`(단일 최구체 후보 + method 확정일 때만 endpoint) red → `ApiMatch`에 `ApiEndpoint endpoint` 추가 → `HttpLinker.emit`에서 `out.httpCall(...)`
2. 이어서 `WebFactsReaderTest`(AC4~6, `JavaComments.strip` 줄 유지 확인) → `WebLayerBuilderTest`(AC1·2·5·7) → `FlowControllerTest#W1_*`(AC1·8·9·10)
- BE 로컬 실행은 브랜치 전용 DB(`DB_URL=…/vibenote_w1?…&createDatabaseIfNotExist=true`)
- 작업 트리의 `docs/점검/2026-12-07-학습설계-최종정리.md`는 이 세션 것이 아님 → 커밋하지 않는다

## 막힌 점 / 결정 필요
- 없음
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- `verify.mjs be --fix`가 spotless를 적용하지 않을 때가 있다 → 커밋 전 `backend`에서 `./gradlew spotlessApply`
- Java 문자열 이스케이프는 Edit 도구로 (heredoc Python `\n` 함정)
- 구조 응답 JSON·openapi 구조 스키마는 바뀌면 안 된다 (httpCalls는 `@JsonIgnore`·`@Schema(hidden)`)
- 개념 카드 조회는 B 영역 concept 패키지 대신 `FlowMapper`에 둔다

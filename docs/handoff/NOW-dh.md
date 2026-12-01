# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 10:22 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-26b-ts-react-structure

## 현재 기능

**F-26b ① TS·React 구조** · spec `docs/specs/F-26b-ts-react-structure.md` APPROVED · 브랜치 `feature/F-26b-ts-react-structure` · 로드맵 12/02~12/08 · `/implement` 진행 중

## 진행
- ✅ AC2·AC4 토크나이저 (7007d03): `JsTokenizer` `Mode` JS·TS·TSX, JSX → `( 0 , ( 식 ) , … )`, Vue lang=ts
- ✅ AC1·AC3·AC12 모듈 해석 (d60f4d9): `JsImport.typeOnly`, SUFFIXES ts·tsx·index, `.js`→`.ts`, 템플릿 안 import
- ✅ AC5·AC14 + AC1·AC2 구조 (43d7b5f): `TsTypeEraser`(확실한 자리만), `JsModuleReader.read`가 TS면 지움, `StructureAnalyzer.JS_EXTENSIONS`에 ts·tsx·jsx. 테스트 `TsTypeEraserTest` 6, `StructureAnalyzerTsTest` 4 통과
- ⚠️ `StructureWorkloadTest`의 Java 테스트 2개(AC1 긴 점 이름·메서드 많은 Java)가 이 PC에서 10초 상한 근처로 흔들림(9.3~10.2초). Java만 넣는 테스트라 이번 변경과 무관, 00:58에는 통과 → #278 유형

## 바로 다음 할 일
1. push 결과 확인 (pre-push가 위 Java 시간 테스트로 거부하면 다시 시도, 계속이면 사용자에게 보고하고 #278에 기록)
2. AC6 `ImportanceRanker`: `GRAPH_EXCLUDED` 제거, `.tsx`·`.jsx` 가중치 6(layer js 유지), `ENTRY_PATH`에 `src/main.{ts,tsx,jsx}`·`src/index.{js,ts,tsx,jsx}`·`App.{tsx,jsx}`. 테스트 `ImportanceRankerTest#AC6_*`(React 컴포넌트 40개, TodoList 5곳 import > Legacy)
3. AC7 #283: `FileSelector.isRequestPath(path, content)`(extends OncePerRequestFilter·GenericFilterBean, implements Filter·HandlerInterceptor, `*Filter.java`·`*Interceptor.java`), `ImportanceRanker` 가중치 max(layer, 8), config 상한 밖. 테스트 `FileSelectorTest#AC7_*`, `ImportanceRankerTest#AC7_*`(DTO 25개)
4. 그다음 AC8~AC10(개요 API 전체 탐지·`ApiEndpoint.fileSelected`·`findApiAndFlowFiles`·HttpLinker NOT_SELECTED), AC11 readingOrder `*`, AC13 FE

## 막힌 점 / 결정 필요
- 없음

## 주의
- 마이그레이션 없음. fixture는 합성 코드만 (eval DS-02-09·10 금지)
- 미확인 HTTP 연결의 detail은 원문 발췌라 TS면 `fetch(url as string)`처럼 타입이 보인다 (의도)
- pre-push가 도는 동안 BE 파일을 고치지 않는다

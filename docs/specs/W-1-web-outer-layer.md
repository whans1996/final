# W-1 실행 흐름에 웹 바깥 층 (고정 템플릿 + 카드 연결)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #427) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | W-1 (로드맵 트랙 1 분석·프로젝트, T1) |
| 우선순위 | T1 (기획서 7.4b, 12/14 기능 동결 대상) |
| 영역 오너 | A 김동환 (AI·분석·학습 루프) |
| 관련 필수 요구사항 | ⑬ AI 활용 알고리즘(흐름 설명의 보강). 문제 1 "AI 코드를 이해하지 못함"·문제 4 "전체 구조가 보이지 않음" (기획서 7절 표) |
| 의존 spec | F-07 실행 흐름 (DONE), F-21a 구조 그래프·F-26b ① FE→BE 간선 (DONE), WP-6 수준 탭 (DONE), K-3 시드 카드 (DONE) |
| 관련 이슈 | 없음 (#380 흐름 재생 수준 글은 WP-6 후속이라 흡수하지 않는다) |
| 승인 | whans1996 2026-12-07 (사용자 지시: 구현 → /pr-review → PR, 머지 직전까지 진행) |

## 1. 목적

지금 실행 흐름(F-07)은 내 코드 안의 controller → service → mapper만 보여 준다. 면접 단골 질문인 "요청이 어떻게 처리되나요?"에 답하려면 그 앞뒤, 곧 **브라우저 → 내 화면 코드 → HTTP 요청 → 필터 → DispatcherServlet → (내 코드) → 트랜잭션 커밋 → JSON 직렬화 → HTTP 응답 → 화면 갱신**이 한 줄로 이어져야 한다 (11-26 결정로그 "웹 흐름·CS 학습").
프레임워크·웹 단계는 LLM이 쓰지 않는다. 보이지 않는 코드를 지어내지 않도록 **고정 템플릿**으로 넣고, **내 코드에 근거가 있을 때만** 그 단계를 보이며, 근거 위치(파일·줄)와 해당 개념 카드(시드)를 연결한다. LLM 호출·DB 변경은 없다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_DONE_흐름에_웹_바깥_층이_붙는다()`
> 단계 key: 앞 `BROWSER_EVENT` → `FE_CALL` → `HTTP_REQUEST` → `FILTER` → `DISPATCHER`, 뒤 `TX_COMMIT` → `JSON_SERIALIZE` → `HTTP_RESPONSE` → `SCREEN_UPDATE` (5.2절 표)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | `DONE` 분석에 `DONE` 흐름 `POST /api/todos`가 있고, 선별 파일에 그 API를 `api.post('/api/todos', …)`로 부르는 `frontend/src/views/TodoList.vue`(42줄), `OncePerRequestFilter`를 상속한 `JwtFilter.java`, `@RestController` `TodoController.java`, 흐름 단계 파일 `TodoService.java`에 `@Transactional`이 있을 때 | `GET /api/analyses/{id}/flows` 하면 | 그 흐름 항목의 `webLayer.before`가 `BROWSER_EVENT, FE_CALL, HTTP_REQUEST, FILTER, DISPATCHER`, `webLayer.after`가 `TX_COMMIT, JSON_SERIALIZE, HTTP_RESPONSE, SCREEN_UPDATE` 순이다. 각 단계는 3절 형태(`key`, `evidence[]`, `moreEvidence`, `concepts[]`)이고 `FE_CALL` 근거는 `{fileId, path: "frontend/src/views/TodoList.vue", line: 42}`다. LLM을 부르지 않는다 |
| AC2 | 그 API를 부르는 FE 호출이 없을 때 (FE 파일이 없거나, 호출 URL을 알 수 없거나, 다른 API로 판정됐을 때) | 조회하면 | `BROWSER_EVENT`·`FE_CALL`·`SCREEN_UPDATE`가 없다. `HTTP_REQUEST`·`DISPATCHER`·`HTTP_RESPONSE`는 controller 파일을 근거로 그대로 있다 |
| AC3 | FE 호출의 method가 정해지지 않았거나(`fetch(url)`), 같은 경로·같은 구체성의 API가 둘 이상이라 **이 API 하나로 정해지지 않을 때** / 더 구체적인 다른 API(`/api/todos/stats` 대 `/api/todos/{id}`)와 맞을 때 | 구조를 계산하면 | 그 호출은 이 흐름의 FE 근거가 아니다 (엔드포인트 단위 기록은 하나로 정해진 경우만, 5.1절). 기존 구조 응답(`nodes`·`edges`·`unresolved`)과 openapi의 구조 스키마는 바뀌지 않는다. **UX-17 (12-23)**: `/analyses/${id}`를 받을 수 있는 API가 `/analyses/{id:\d+}` 하나뿐이면 정규식 변수라도 그 API로 정한다. 같은 메서드의 리터럴 API와도 맞으면 지금처럼 정하지 않는다 |
| AC4 | 선별 파일에 필터·인터셉터·보안 설정이 있을 때: `extends OncePerRequestFilter`·`extends GenericFilterBean`·`implements Filter`(`jakarta.servlet.Filter` 포함)·`@WebFilter` / `implements HandlerInterceptor` / `SecurityFilterChain 이름(` 빈 메서드 | 조회하면 | `FILTER` 단계가 있고 근거는 그 파일들(`fileId` 오름차순, 앞 3개, 나머지는 `moreEvidence`)이며 줄은 처음 맞은 줄이다. 주석(`//`, `/* */`) 안에만 있는 것은 세지 않는다. 하나도 없으면 `FILTER` 단계가 없다 |
| AC5 | 흐름 단계 파일(`fileId`가 있는 단계)과 controller 파일 중 주석 밖 `@Transactional`이 있는 파일이 있을 때 / 없을 때 | 조회하면 | `TX_COMMIT` 단계가 있고 근거는 그 파일·처음 맞은 줄(앞 3개) / 없다. 흐름에 들지 않은 파일의 `@Transactional`은 세지 않는다. **#462 (12-11) 개정**: 근거 줄은 단계마다 그 단계 메서드(`symbol`의 `Class.method`)에 붙은 `@Transactional` → 없으면 그 클래스에 붙은 것 순으로 찾고, 같은 클래스의 다른 메서드에만 붙은 줄은 가리키지 않는다(없으면 단계 없음). controller가 단계에 없으면 클래스 줄만 본다 |
| AC5b | (#462, 12-11) `scenario: FAILURE`인 DONE 흐름 | 조회하면 | 뒤쪽이 `TX_ROLLBACK`(근거는 AC5와 같은 줄, 카드 `@Transactional 선언적 트랜잭션`·`트랜잭션 전파와 롤백 규칙`) → `ERROR_HANDLER`(분석에 주석 밖 `@RestControllerAdvice`·`@ControllerAdvice` Java 파일 중 `@ExceptionHandler`가 있거나 `ResponseEntityExceptionHandler`를 상속한 것이 있으면 그 줄. 테스트 레이어는 빼고, 여럿이면 `@RestControllerAdvice` 먼저·id 순 하나(PR #471 리뷰), 선별 밖이면 `fileId` 없이 경로·줄(12-12 #468 개정: AC7처럼 주인에게만 실린다), 카드 `전역 예외 처리 (@RestControllerAdvice)`·`ProblemDetail 오류 응답 (RFC 9457)`) → `HTTP_RESPONSE` → `SCREEN_UPDATE`이고 `TX_COMMIT`·`JSON_SERIALIZE`가 없다. `NORMAL`은 지금과 같다. FAILURE 흐름 LLM 입력(F-07, 수준 전환 포함)에도 같은 기준의 예외 처리기 파일 하나를 controller 바로 다음에 넣는다. (#470, 12-12) 후보는 원문 LIKE 대신 파일을 저장할 때 같은 기준으로 계산한 `analysis_files.error_advice`(V65)로 고른다 (V65 전 분석은 예전 조건으로 채운 넓은 후보를 코드가 다시 판정) |
| AC6 | controller 파일에 주석 밖 `@RestController`나 `@ResponseBody`가 있을 때 / `@Controller`만 있을 때 | 조회하면 | `JSON_SERIALIZE` 단계가 있고 근거는 그 줄 / 없다. `DISPATCHER` 근거는 `@RestController`·`@Controller` 줄, `HTTP_REQUEST`·`HTTP_RESPONSE` 근거는 controller 파일 같은 줄이다 |
| AC7 | controller가 선별 밖(`overview.apis[].fileSelected = false`, F-26b AC9)일 때 / FE 호출 파일 확장자가 `.vue` · `.jsx`·`.tsx` · 그 밖(`.js`·`.ts`)일 때 | 조회하면 | 선별 밖 파일 근거는 `fileId: null`(경로·줄은 있음, 파일 탭 링크 없음). (12-12 #468 개정, 결정 D13) 주인에게는 선별 밖 파일 근거도 `fileId`가 붙어 열 수 있고, 남·비회원에게는 지금 선별 파일이 아닌 근거를 빼며 근거가 남지 않은 단계는 싣지 않는다(`WebLayerBuilder.scope`) / `BROWSER_EVENT`·`SCREEN_UPDATE` 카드가 Vue 카드 · React 카드 · (이벤트 없음, 화면 갱신은 `브라우저 렌더링 과정`)이다 (5.2절 표) |
| AC8 | 5.2절 표의 카드 이름이 시드에 `PUBLISHED`로 있을 때 / 관리자가 숨겼거나(`HIDDEN`) 없을 때 | 조회하면 | `concepts`에 `{id, name}`이 표 순서로 들어간다 / 그 카드만 빠진다 (단계는 남는다). 표의 모든 카드 이름은 `R__seed_concepts.sql`에 있다 (테스트가 파일을 읽어 확인) |
| AC9 | 흐름이 `PENDING`·`FAILED`일 때 / 구조 계산 자리를 얻지 못하거나(`ANALYSIS_007`) 예상하지 못한 예외가 날 때 | 조회하면 | 그 흐름의 `webLayer`는 `null` / 모든 흐름의 `webLayer`가 `null`이고 응답은 200 그대로다 (흐름 조회를 막지 않는다). 다음 조회에서 다시 계산한다 |
| AC10 | `DONE` 흐름이 하나 이상인 분석을 3초 폴링 등으로 다시 조회할 때 | 두 번째 조회부터 | 웹 근거(파일 내용 스캔·FE 호출)를 다시 계산하지 않고 분석 id별 메모리 캐시를 쓴다 (`analysis.flow.web-cache-size`, 기본 50, LRU). `DONE` 흐름이 없으면 계산하지 않는다. 공개 분석의 다른 회원·비회원 조회(F-19, WP-1)도 같은 `webLayer`를 받는다 |
| AC11 | `DONE` 흐름 카드에 `webLayer`가 있을 때 | 실행 흐름 탭을 보면 | 내 코드 단계 목록 앞에 `before`, 뒤에 `after` 단계가 "웹 바깥 층" 표시(번호 대신 아이콘, 흐린 배경)로 나오고, 제목·설명은 FE 고정 템플릿(`utils/webLayerTemplates.js`)의 **지금 보이는 수준**(WP-6 수준 탭, 없으면 분석의 원래 수준) 글이다. 근거는 `경로:줄`로 보이고 `fileId`가 있으면 눌러 파일 탭으로 간다(`select-file`). 카드는 `/concepts/{id}` 링크 칩이다. `moreEvidence > 0`이면 "외 n곳" |
| AC12 | 카드에서 | "웹 흐름 접기"를 누르면 / `webLayer`가 `null`·비었을 때 | 웹 단계가 숨고 버튼이 "웹 흐름 펼치기"로 바뀐다 (카드마다 화면 상태, 기본 펼침) / 웹 단계와 버튼이 없고 지금 화면 그대로다. 흐름 재생(U-1a)·고치기·틀렸어요(WP-6)는 내 코드 단계만 그대로 다룬다 |
| AC13 | 데스크톱과 375px, 라이트·다크에서 | 웹 단계가 있는 흐름 카드를 보면 | 페이지 가로 스크롤이 없고(긴 경로는 `FilePath` 줄바꿈, 카드 칩 줄바꿈) 콘솔 에러가 없다 |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다 (contract-checker, CI가 검사). Swagger Tag: `분석` (기존 그대로).

### `GET /api/analyses/{id}/flows` (기존) · `POST /api/analyses/{id}/flows` (기존, 202 응답도 같은 형태)

- 권한·에러: 그대로 (F-07 3절, 공개 조회 F-19·WP-1)
- 응답 항목에 `webLayer` 추가 (`DONE`이 아니거나 계산하지 못하면 `null`)

```json
[
  {
    "id": 7,
    "method": "POST",
    "path": "/api/todos",
    "status": "DONE",
    "errorCode": null,
    "errorMessage": null,
    "summary": "새 할 일을 등록하면 컨트롤러가 입력을 검사하고, 서비스가 저장을 맡기고, 매퍼가 todos 테이블에 INSERT 합니다.",
    "steps": [
      { "no": 1, "layer": "controller", "fileId": 101, "path": "src/main/java/com/example/todo/TodoController.java", "symbol": "TodoController.create", "title": "요청 받기", "description": "…" }
    ],
    "webLayer": {
      "before": [
        {
          "key": "BROWSER_EVENT",
          "evidence": [{ "fileId": 131, "path": "frontend/src/views/TodoList.vue", "line": 42 }],
          "moreEvidence": 0,
          "concepts": [{ "id": 212, "name": "이벤트 처리와 수식어 (@submit.prevent)" }]
        },
        {
          "key": "FE_CALL",
          "evidence": [{ "fileId": 131, "path": "frontend/src/views/TodoList.vue", "line": 42 }],
          "moreEvidence": 0,
          "concepts": [{ "id": 150, "name": "async/await와 Promise" }]
        },
        {
          "key": "HTTP_REQUEST",
          "evidence": [{ "fileId": 101, "path": "src/main/java/com/example/todo/TodoController.java", "line": 12 }],
          "moreEvidence": 0,
          "concepts": [
            { "id": 301, "name": "HTTP 메시지 구조 (요청 줄·헤더·본문)" },
            { "id": 171, "name": "REST API와 HTTP 메서드" }
          ]
        },
        {
          "key": "FILTER",
          "evidence": [{ "fileId": 120, "path": "src/main/java/com/example/auth/JwtFilter.java", "line": 15 }],
          "moreEvidence": 0,
          "concepts": [{ "id": 160, "name": "필터와 인터셉터" }]
        },
        {
          "key": "DISPATCHER",
          "evidence": [{ "fileId": 101, "path": "src/main/java/com/example/todo/TodoController.java", "line": 12 }],
          "moreEvidence": 0,
          "concepts": [
            { "id": 158, "name": "DispatcherServlet 요청 처리 흐름" },
            { "id": 168, "name": "@RestController와 요청 매핑" }
          ]
        }
      ],
      "after": [
        {
          "key": "TX_COMMIT",
          "evidence": [{ "fileId": 102, "path": "src/main/java/com/example/todo/TodoService.java", "line": 20 }],
          "moreEvidence": 0,
          "concepts": [
            { "id": 140, "name": "@Transactional 선언적 트랜잭션" },
            { "id": 90, "name": "트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK)" }
          ]
        },
        {
          "key": "JSON_SERIALIZE",
          "evidence": [{ "fileId": 101, "path": "src/main/java/com/example/todo/TodoController.java", "line": 12 }],
          "moreEvidence": 0,
          "concepts": [{ "id": 161, "name": "JSON 직렬화 (Jackson)" }]
        },
        {
          "key": "HTTP_RESPONSE",
          "evidence": [{ "fileId": 101, "path": "src/main/java/com/example/todo/TodoController.java", "line": 12 }],
          "moreEvidence": 0,
          "concepts": [
            { "id": 303, "name": "HTTP 상태 코드 (2xx·4xx·5xx)" },
            { "id": 166, "name": "ResponseEntity와 HTTP 상태 코드" }
          ]
        },
        {
          "key": "SCREEN_UPDATE",
          "evidence": [{ "fileId": 131, "path": "frontend/src/views/TodoList.vue", "line": 42 }],
          "moreEvidence": 0,
          "concepts": [{ "id": 220, "name": "반응성 (ref·reactive)" }]
        }
      ]
    },
    "createdAt": "2026-12-08T10:00:00+09:00"
  }
]
```

- 스키마: `FlowWebLayer { before: WebStep[], after: WebStep[] }`, `WebStep { key: WebStepKey, evidence: WebEvidence[] (1~3), moreEvidence: int ≥ 0, concepts: WebConcept[] (0~2) }`, `WebEvidence { fileId: long|null, path: string, line: int ≥ 1 }`, `WebConcept { id: long, name: string }`. 글(제목·설명)은 응답에 없다 (FE 고정 템플릿, 결정 1)
- 새 에러 코드 없음

## 4. DB 변경

- Flyway: 없음
- 사용 테이블: `analysis_files`(선별 파일·controller 파일 내용 읽기, 캐시 미스 때만), `concepts`(이름으로 `PUBLISHED` 카드 id 조회, `FlowMapper` 새 쿼리. B 영역 concept 패키지는 건드리지 않는다)

## 5. 백엔드 설계

### 5.1 엔드포인트 단위 FE 호출 (`structure/http`, AC3)

- `ApiPathMatcher.resolve`가 파일 판정 `ApiMatch`와 함께, 가장 구체적인 후보가 **API 하나**이고 요청 method가 정해졌으며 모든 후보가 확실할 때만 그 `ApiEndpoint`를 `Resolved(match, endpoint)`로 돌려준다 (아니면 `endpoint` null). 기존 `match`는 `resolve(...).match()`라 파일 판정(`MATCHED`·`AMBIGUOUS`·`NONE`)과 `ApiMatch` 값은 지금 그대로다
- `HttpLinker.emit`이 `MATCHED`이고 `endpoint`가 있으면 `StructureLinks.httpCall(fromFileId, line, method, path)`로 남긴다 (선별 밖 controller여도 남긴다. 같은 (파일, API)는 가장 작은 줄 하나)
- `AnalysisStructureResponse`에 숨은 구성요소 `httpCalls`·`budgetExhausted`(`@JsonIgnore`·`@Schema(hidden = true)`)를 더해 캐시와 함께 들고 다닌다. 구조 응답 JSON과 openapi의 구조 스키마는 바뀌지 않는다. `edgesTruncated`(간선 150개 상한 초과 포함)는 화면 표시용 자르기라 웹 근거 캐시 판단에 쓰지 않는다 (reviewer)

### 5.2 웹 단계 표 (고정, `flow/web/WebLayerBuilder`)

| key | 위치 | 보이는 조건 (근거) | 카드 (시드 이름, 표 순서) |
|---|---|---|---|
| `BROWSER_EVENT` | 앞 | 이 API의 FE 호출이 있음 (호출 파일·줄) | `.vue`: `이벤트 처리와 수식어 (@submit.prevent)` · `.jsx`·`.tsx`: `이벤트 처리와 제어 입력` · 그 밖: 없음 |
| `FE_CALL` | 앞 | 같음 | `async/await와 Promise` |
| `HTTP_REQUEST` | 앞 | controller 파일 (`@RestController`·`@Controller` 줄, 없으면 1) | `HTTP 메시지 구조 (요청 줄·헤더·본문)`, `REST API와 HTTP 메서드` |
| `FILTER` | 앞 | 선별 파일 중 필터·인터셉터·`SecurityFilterChain` (AC4) | `필터와 인터셉터`, (보안 설정이 근거에 있으면) `SecurityFilterChain` |
| `DISPATCHER` | 앞 | controller 파일 (`HTTP_REQUEST`와 같은 줄) | `DispatcherServlet 요청 처리 흐름`, `@RestController와 요청 매핑` |
| `TX_COMMIT` | 뒤 | 흐름 단계 파일·controller 중 `@Transactional` (AC5) | `@Transactional 선언적 트랜잭션`, `트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK)` |
| `TX_ROLLBACK` | 뒤 (FAILURE만, #462) | `TX_COMMIT`과 같은 근거 (AC5b) | `@Transactional 선언적 트랜잭션`, `트랜잭션 전파와 롤백 규칙` |
| `JSON_SERIALIZE` | 뒤 | controller의 `@RestController`·`@ResponseBody` (AC6) | `JSON 직렬화 (Jackson)` |
| `ERROR_HANDLER` | 뒤 (FAILURE만, #462) | 분석의 `@RestControllerAdvice`·`@ControllerAdvice` 파일 (AC5b) | `전역 예외 처리 (@RestControllerAdvice)`, `ProblemDetail 오류 응답 (RFC 9457)` |
| `HTTP_RESPONSE` | 뒤 | controller 파일 | `HTTP 상태 코드 (2xx·4xx·5xx)`, `ResponseEntity와 HTTP 상태 코드` |
| `SCREEN_UPDATE` | 뒤 | 이 API의 FE 호출이 있음 | `.vue`: `반응성 (ref·reactive)` · `.jsx`·`.tsx`: `useState 상태` · 그 밖: `브라우저 렌더링 과정` |

- controller 파일은 개요 `apis[]`에서 흐름의 (method, path)와 같은 항목의 `fileId`다. 그 파일 내용을 읽지 못하면(없으면) controller 근거 단계(`HTTP_REQUEST`·`DISPATCHER`·`JSON_SERIALIZE`·`HTTP_RESPONSE`)를 뺀다
- FE 호출 카드 갈래는 첫 근거 파일의 확장자로 정한다. 근거는 `fileId` 오름차순·줄 오름차순
- 근거 탐지는 Java 파일만, `flow/web/WebFactsReader.blank`로 주석과 문자열·문자 리터럴 내용을 줄바꿈은 남기고 공백으로 바꾼 뒤 정규식으로 한다 (구현 중 확인: `pipeline/JavaComments.strip`은 블록 주석을 한 칸으로 줄여 줄 번호가 밀린다)

### 5.3 조립·캐시 (`flow/web`)

- `WebFactsReader` (순수 함수): 파일 목록(선별 + controller) → 파일별 `@Transactional`·`@RestController`·`@Controller`·`@ResponseBody` 첫 줄, 필터 근거 목록
- `WebFacts` = 위 결과 + 구조의 `httpCalls` + 선별 여부. `FlowWebLayerService`가 분석 id별 LRU(`analysis.flow.web-cache-size`)로 둔다. 미스면 `analysisService.findFiles`·`findControllerFiles`와 `StructureService`(구조 캐시를 같이 씀)로 만든다. 구조 작업 예산을 다 쓴 결과(`budgetExhausted`, 구조 캐시와 같은 기준)면 웹 근거도 캐시하지 않는다. 같은 분석을 동시에 조회하면 근거는 한 번만 계산하고 나머지는 기다린다. 분석 삭제가 커밋되면(`AnalysisDeletedEvent`) 비운다
- `FlowController`가 `FlowService.list`·`request`의 응답(열람·소유 확인 끝, 트랜잭션 끝남)에 `FlowWebLayerService.attach`를 부른다: 파일 원문 스캔 동안 DB 커넥션을 잡지 않으려고 서비스 트랜잭션 밖에 둔다 (구현 중 정함. 컨트롤러는 두 서비스를 차례로 부를 뿐 판단을 하지 않는다). `DONE` 흐름이 없으면 아무것도 계산하지 않는다. 계산 중 `BusinessException`(ANALYSIS_007)·`RuntimeException`이면 경고 로그만 남기고 전부 `null` (AC9)
- 카드 id는 `FlowMapper.findPublishedConcepts(names)` 한 번(표의 이름 전체, 조회마다. 관리자가 숨기면 바로 빠지게 캐시하지 않는다)

## 6. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/analyses/:id?tab=flows` (SC-07 실행 흐름 탭), 공개 분석 열람 화면도 같은 카드 |
| 컴포넌트 | `components/analysis/AnalysisFlowCard.vue`(앞뒤 웹 단계·접기), 새 `components/analysis/FlowWebStep.vue`(웹 단계 한 줄: 아이콘·제목·설명·근거·카드 칩), `AnalysisFlowsTab.vue`(지금 수준 `level`을 카드에 넘김) |
| 유틸 | 새 `utils/webLayerTemplates.js`: key 9개 × `{ title, BEGINNER, JUNIOR, SENIOR }`. 입문은 비유 한 줄, 주니어는 Spring·브라우저 용어, 숙련은 주의점(필터 순서·트랜잭션 경계·직렬화 실패 시점 등). 모르는 key는 그리지 않는다 |
| store | 없음 (수준은 기존 `analysisExplanations` store) |
| API 함수 | 없음 (`fetchAnalysisFlows` 응답에 필드만 늘어남) |
| 상태별 UI | `webLayer` 있음(앞·뒤 단계) / `null`·빈 배열(지금 화면 그대로) / 접힘 |
| 디자인 | v2 토큰·공통 부품(`BaseButton`·`BaseBadge`), 금지 목록(`uiBans.spec.js`) 지킴. 카드 칩은 `RouterLink` |

## 7. LLM

- 없음. 웹 단계 글은 FE 고정 템플릿이고 근거는 규칙 기반 탐지다. 흐름 프롬프트·mock fixture·`LlmStage.FLOW` 호출 수는 바뀌지 않는다
- 템플릿 글은 팀이 직접 쓴다 (eval 데이터 쓰지 않음, CLAUDE.md 절대 규칙 11)

## 8. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1, AC2, AC7 | `analysis/flow/web/WebLayerBuilderTest#AC1_*`·`AC2_*`·`AC7_*`, `WebConceptNamesTest#AC7_*`(.vue·.jsx·.tsx·그 밖) | 단위 |
| AC3 | `analysis/structure/http/ApiPathMatcherTest#W1_AC3_*`, `structure/StructureAnalyzerTest#W1_AC3_*`(httpCalls 기록·구조 JSON에 없음) | 단위 |
| AC4, AC5, AC6 | `analysis/flow/web/WebFactsReaderTest#AC4_*`·`AC5_*`·`AC6_*`, `WebLayerBuilderTest#AC5_*` (흐름 밖 파일 제외) | 단위 |
| AC5 개정·AC5b (#462) | `WebFactsReaderTest#이슈462_AC4_*`, `WebLayerBuilderTest#이슈462_AC1_*`·`이슈462_AC4_*`, `FlowContextBuilderTest#이슈462_AC3_*`, FE `webLayerTemplates.spec.js` (11개 단계) | 단위 |
| AC8 | `analysis/flow/web/WebConceptNamesTest#AC8_*` (R__seed_concepts.sql 읽기), `flow/FlowWebLayerApiTest#W1_AC8_*` (Testcontainers 시드, HIDDEN 제외) | 단위 + 통합 |
| AC1, AC2, AC9, AC10 | `analysis/flow/FlowWebLayerApiTest#W1_AC1_*`·`W1_AC2_*`, `flow/web/FlowWebLayerServiceTest#AC9_*`·`AC10_*` (캐시 적중, 간선만 잘린 구조는 캐시, 예산 소진은 캐시 안 함, 삭제 시 비움, 동시 조회 1회 계산, DONE 없으면 계산 안 함, ANALYSIS_007·일반 예외 → null 뒤 다시 계산) | MockMvc 통합 + 단위 |
| AC10 (공개) | `FlowWebLayerApiTest#W1_AC10_공개_분석은_비회원도_webLayer를_받는다` | MockMvc 통합 |
| AC11, AC12 | `src/components/analysis/__tests__/AnalysisFlowCard.spec.js` W1 케이스, `FlowWebStep.spec.js`, `src/utils/__tests__/webLayerTemplates.spec.js`(9 key × 3 수준 비어 있지 않음), `AnalysisFlowsTab.spec.js`(level 전달), `FlowWebStep.spec.js#AC13`(근거 경로 `min-w-0 wrap-anywhere`) | Vitest |
| AC13 | ui-verifier: `/analyses/:id?tab=flows` 데스크톱·375px × 라이트·다크 (mock 프로필 흐름) | 화면 점검 |

## 9. 범위 밖

- 흐름 재생(U-1a)에 웹 단계 넣기·근거 줄 형광펜 (화면 연출은 U-1 B, 기획서 6.1절)
- 파일 탭의 근거 **줄** 이동 (WP-5 C1 "근거 → 코드 줄"에서 한다. 지금은 파일만 연다)
- 예외 → 오류 응답 단계(`@RestControllerAdvice`), CORS 사전 요청, 인증 실패 분기 같은 갈래 흐름
- React 컴포넌트 → hook → API 흐름(새 파서, 기획서 6.1절 ③), 비-Spring 백엔드
- 웹 단계 글의 수준별 고치기·틀렸어요(WP-6 문단) — 고정 글이라 붙이지 않는다
- `cs` 카드 새로 쓰기 (지금 시드 카드만 연결)

## 10. 결정 필요

- 없음 (12-07 사용자 결정: ① 웹 단계 글은 FE 상수 `utils/webLayerTemplates.js`에 수준 3종으로 둔다 — BE에 두면 수준 전환마다 3벌을 실어야 하고 LLM과 무관한 화면 문구라서 ② 흐름 재생(U-1a)에는 넣지 않는다 — 연출은 U-1 B 영역이고 재생은 `fileId` 없는 단계를 "분석에 포함되지 않음"으로 보여 오해를 준다 ③ 카드마다 "웹 흐름 접기" 토글, 기본 펼침)

## 11. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/W-1-web-outer-layer`
- [x] Flyway 마이그레이션 (없음)
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] BE 구현 (green) — 5.1 httpCalls, 5.2 builder, 5.3 reader·캐시·attach
- [x] FE 구현 (green) — 템플릿, `FlowWebStep`, 카드·탭
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] contract-checker 통과
- [x] ui-verifier 통과 (데스크톱·모바일 × 라이트·다크)
- [x] reviewer 지적 사항 반영
- [x] 산출물 반영: `06-화면설계서.md` SC-07 실행 흐름 탭, `07` API 명세(생성), `01` 요구사항 정의서 W-1 행(있으면), 로드맵·WBS·간트 실적
- [x] PR CI 초록
- [x] 상태 DONE (PR 머지 전 마지막 커밋)

# F-26b ① TS·React 구조: TS·TSX·JSX 그래프, 선별 보강, 개요 API 전체 탐지

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #301) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | F-26b (로드맵 F-26b = ① 구조. ② TS·React 전용 HTTP 패턴은 F-26b2, T2-2) (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절) |
| 우선순위 | T1 (2차 백로그 7.4b, 12/14 동결 대상) |
| 영역 오너 | A 김동환 (AI·분석·학습 루프) |
| 관련 필수 요구사항 | ⑬ AI 활용 (분석 파이프라인 입력 품질: 선별·구조·API 커버리지) |
| 의존 spec | F-21a 구조 그래프 (DONE, JS 토크나이저·모듈 해석·`HttpLinker`), F-26a 인덱스·중요도 선별 (DONE, `ImportanceRanker`), F-06 개요 (DONE, 개요 `apis`·`readingOrder`), F-07 실행 흐름 (DONE, `FlowContextBuilder`). W-1이 이 spec의 TS·React 그래프를 쓴다 |
| 관련 이슈 | #283 (Filter·Interceptor 선별), #156 (readingOrder 미선별 경로), #121 일부 (`.js` 안 JSX, 템플릿 `${}` 안 동적 `import()`·`require()`. 나머지 6개는 #121에 남기고 본문을 고친다) |
| 승인 | whans1996 2026-12-01 |

## 1. 목적

EV-1 기준선(11/27, 08 산출물 3차 평가)에서 가장 약한 지표는 **파일 선별(36~70%)·FE 파일 선별(high 그룹 0%)·API 재현율(37~65%)**이었고, 공개 TS·React 저장소 2개는 API 탐지 0건으로 흐름 단계가 통째로 빠졌다. 근거 유효율(95~99%)·수준 구분(96~98%)은 이미 하한을 넘는다.

원인은 입력 쪽에 있다. (1) ts·tsx·jsx와 Vue `<script lang="ts">`는 토크나이저가 읽지 못해 그래프에 없으므로 연결 수가 0이다. 그래서 React 저장소는 중요한 컴포넌트를 고를 근거가 없다. (2) 선별에 들지 못한 controller의 API는 개요 API 목록·실행 흐름에서 빠진다. (3) JWT 필터처럼 요청 경로에 있는 Spring 파일이 OTHER로 판정되어 DTO에 밀린다(#283).

F-26b ①은 **TS·TSX·JSX를 JS와 같은 구조 그래프에 넣고**(import + 기존 FE→BE HTTP 연결기), **선별 규칙을 보강**하고, **개요 API를 인덱스 전체 controller에서 탐지**한다. F-21a의 원칙 "그린 선은 전부 맞다(확정 못 하면 사유와 함께 목록)"는 TS에서도 그대로 지킨다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_인터페이스와_제네릭이_있는_ts도_토큰으로_나눈다()`
> fixture는 테스트 코드에서 만든 합성 파일·ZIP만 쓴다. eval 데이터(DS-02-09·10 등 `split=eval`)는 쓰지 않는다 (절대 규칙 11). DS-09 데모 저장소(`split=demo`)는 AC7 수동 확인에만 쓴다.

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | `.ts` 파일에 `interface`·`type` 별칭·제네릭(`Map<string, Todo[]>`)·`as`·`satisfies`·non-null `!`·선택 속성 `?:`·`enum`·데코레이터(`@Injectable()`)·`abstract`·접근 제한자(`private readonly`)·`declare`가 있으면 | 구조를 계산하면 | PARSE_ERROR 없이 읽고, 그 파일의 `import … from './x'`·`export … from`·`import('./y')`가 JS와 같은 IMPORT 간선이 된다. 타입만 가져오는 import(`import type {…}`, `export type {…} from`, 모든 지정자가 `type`인 `import { type A, type B }`)는 간선을 만들지 않는다(실행 시 지워지는 의존). 값과 타입이 섞인 import는 간선을 만든다 |
| AC2 | `.tsx`·`.jsx` 파일과 JSX를 쓰는 `.js` 파일(#121)에 요소·조각(`<>…</>`)·자기 닫힘 태그·따옴표와 `{}`가 든 속성·`'`·`/`·`%`가 든 텍스트(`don't / 50%`)·중첩 `{}` 식(`onClick={() => api.post('/api/todos')}`)·`cond && <A/>`·`list.map(x => <Item key={x.id} />)`가 있으면 | 구조를 계산하면 | PARSE_ERROR 없이 읽고 import 간선을 만든다. JSX 텍스트·속성 문자열 안의 단어는 import·호출로 읽지 않고, `{}` 식 안의 호출은 HTTP 판정에 들어간다. `.ts`의 `<Todo>x` 단언·`.tsx`의 제네릭 화살표(`<T,>(x: T) => x`)는 JSX로 읽지 않는다 |
| AC3 | `src/a/List.tsx`가 `./Item`·`../api`·`@/hooks/useTodos`·`./util.js`를 import하고 저장소에 `src/a/Item.tsx`·`src/api/index.ts`·`src/hooks/useTodos.ts`·`src/a/util.ts`가 있으면 / 대상이 선별되지 않았으면 | 모듈 경로를 풀면 | 네 개 모두 IMPORT 간선이 된다 (후보 순서: 그대로 → `.ts` → `.tsx` → `.js` → `.jsx` → `.mjs` → `.vue` → `/index.ts` → `/index.tsx` → `/index.js` → `/index.jsx`, `.js`로 끝나는 지정자는 같은 이름의 `.ts`·`.tsx`도 본다) / 경로가 ts·tsx·jsx면 지금처럼 `IMPORT`·`NOT_SELECTED`로 남는다. 패키지 이름·`@/` 밖 별칭(tsconfig `paths`)은 지금처럼 무시한다 |
| AC4 | `.vue`에 `<script setup lang="ts">`나 `<script lang="tsx">` 블록이 있으면 | 구조를 계산하면 | 지금처럼 PARSE_ERROR(`TypeScript 스크립트는 지원하지 않습니다`)가 되지 않고 AC1·AC2 규칙으로 읽어 import·HTTP를 판정한다. 블록 밖 줄 번호는 원본과 같다 |
| AC5 | TS 파일에 `api.get<Todo[]>('/todos')`, `const api: AxiosInstance = axios.create({ baseURL: '/api' })`, `fetch(url as string)`, `const BASE = '/api' as const`, `export const TODOS = \`${BASE}/todos\` satisfies string`가 있고 BE에 맞는 API가 있으면 | HTTP 간선을 판정하면 | 타입 표기를 뺀 같은 JS 파일과 **같은 간선·확인하지 못한 연결**이 나온다 (줄 번호 포함). 삼항(`cond ? '/a' : '/b'`)·객체 리터럴(`{ url: '/x' }`)·선택 매개변수(`(id?: number) =>`)·`case 'x':`·라벨의 `:`는 타입 표기로 지우지 않는다. 타입을 확실히 가려낼 수 없는 식이면 URL을 모름(`URL_UNKNOWN`)으로 남기고 **틀린 간선을 만들지 않는다** |
| AC6 | React+TS FE(`src/main.tsx` → `App.tsx`, 컴포넌트 40개 중 `TodoList.tsx`는 5개 파일이 import하고 `Legacy.tsx`는 아무도 쓰지 않음)와 Spring BE가 있는 인덱스이면 | 선별하면 | ts·tsx·jsx도 연결 수를 센다(`GRAPH_EXCLUDED` 제거). `TodoList.tsx`가 `Legacy.tsx`보다 importance가 높고 먼저 선별된다. `.tsx`·`.jsx`는 layer `js` 그대로이되 가중치는 Vue 컴포넌트와 같은 6이다. `src/main.{ts,tsx,jsx}`·`src/index.{js,ts,tsx,jsx}`·`App.{tsx,jsx}`·`src/App.js`(CRA, 12-01 리뷰)는 진입점 보너스(+5)를 받는다. 기존 Vue·Java 판정·점수는 바뀌지 않는다 |
| AC7 | BE에 controller·service가 참조하는 DTO 25개와 `SecurityConfig`만 참조하는 `auth/JwtAuthenticationFilter.java`(`extends OncePerRequestFilter`)·`WebInterceptor.java`(`implements HandlerInterceptor`)가 있고 BE 몫이 DTO로 찰 만큼 좁으면 (#283) | 선별하면 | 두 파일이 DTO보다 먼저 선별된다. 판정은 주석 밖 코드의 `extends OncePerRequestFilter`·`GenericFilterBean`, `implements Filter`·`HandlerInterceptor`, 또는 파일명 `*Filter.java`·`*Interceptor.java`(domain layer 제외: 검색 조건 DTO `ProductSearchFilter.java` 등, 12-01 리뷰)이고, layer는 바꾸지 않은 채 **요청 경로 가중치 8**(service와 같음, layer 가중치보다 낮으면 8로 올림)을 받는다. config 상한(`max-config` 3)에 세지 않는다. 수동: DS-09 v1 ZIP 분석의 선별에 `JwtAuthenticationFilter.java`가 들어간다 (PR 본문에 결과) |
| AC8 | controller 12개 중 5개만 선별된 분석이면 | 개요를 만들면 | 개요 `apis`가 선별된 controller의 API를 먼저, 이어서 선별되지 않은 controller의 API를 담는다(합계 `MAX_APIS` 50, 넘으면 지금처럼 `incomplete`). 개요 프롬프트의 API 줄에 그 파일 경로가 나온다(지금은 `?`). 각 API에 `fileSelected`(선별 파일이면 true)가 붙는다. 이 변경 전에 저장된 개요는 바뀌지 않는다(`fileSelected`가 없으면 FE는 선별로 본다) |
| AC9 | AC8에서 선별되지 않은 controller의 API를 고르면 | 실행 흐름을 요청·생성하면 | 흐름이 만들어진다. 흐름 입력은 선별 파일 + 인덱스의 선별 밖 controller·service·mapper 파일 중에서 지금 규칙(`FlowContextBuilder`)으로 고른다. 평가 러너도 같은 경로를 쓴다 (E-1 AC1) |
| AC10 | FE 호출이 선별되지 않은 controller의 API와 맞으면 / 같은 method+path가 선별 controller와 선별 밖 controller에 모두 있으면 | 구조를 계산하면 | 간선을 그리지 않고 `HTTP_CALL`·`NOT_SELECTED`(상세 `POST /api/todos`)로 남긴다 / 간선을 확정하지 않는다(#122 규칙). 구조 탭의 노드는 지금처럼 선별 파일뿐이다 |
| AC11 | 개요 입력의 파일 목록에 선별 파일과 선별 밖 파일이 섞여 있으면 (#156) | 개요를 만들면 | 선별 파일 줄 끝에 ` *`를 붙이고, 개요 프롬프트 3종이 "`readingOrder`는 `*` 표시 파일에서만 고른다"를 지시한다. 응답이 선별 밖 경로를 고르면 그 항목을 버리고 버린 개수를 INFO 로그로 남긴다(지금처럼 분석은 실패하지 않음). mock fixture는 선별 파일만 고른다 |
| AC12 | 템플릿 리터럴 `${}` 안에 `import('./lazy')`·`require('./x')`가 있으면 (#121) | 구조를 계산하면 | 바깥의 같은 문과 똑같이 IMPORT 간선(또는 `NOT_SELECTED`)이 된다 |
| AC13 | 개요 탭 API 목록에 `fileSelected: false`인 API가 있으면 | 화면을 보면 | 그 행은 "코드 보기" 링크 대신 "설명 대상 아님"을 보인다(선별 밖 파일 상세는 404라서). `true`이거나 값이 없으면 지금처럼 링크다. 실행 흐름 탭은 바뀌지 않는다 |
| AC14 | TS·TSX 파일 하나가 토크나이저로 나눌 수 없거나 예산·토큰 상한을 넘으면 / 같은 입력을 두 번 넣으면 | 구조·선별을 계산하면 | 그 파일만 PARSE_ERROR이고 분석은 계속된다 / 결과가 같다(단계 예산 기준, F-26a AC11). F-21a·F-26a의 기존 테스트는 Vue `lang="ts"` PARSE_ERROR 기대(AC4로 바뀜)를 빼고 그대로 통과한다 |

## 3. API 계약

> Swagger Tag: `분석` (`docs/conventions.md` 8절). 새 엔드포인트는 없다. 개요 응답의 API 항목에 필드 하나가 붙는다.

### `GET /api/analyses/{id}` (기존) — `overview.apis[]`

- 권한: 지금과 같음 (F-19 `findViewable`)
- 응답 `200` 일부

```json
{
  "overview": {
    "apis": [
      { "method": "GET", "path": "/api/todos", "fileId": 101, "fileSelected": true },
      { "method": "POST", "path": "/api/admin/notices", "fileId": 233, "fileSelected": false }
    ]
  }
}
```

- `fileSelected`: `boolean`, nullable. 이 기능 전에 저장된 개요는 `null`이다(선별 파일로 본다). `ApiEndpoint` 레코드에 `Boolean fileSelected` 추가 + `@Schema(nullable = true)`, `docs/api/openapi.json` 갱신.
- `POST /api/analyses/{id}/flows`(F-07)는 형식이 같고, 고를 수 있는 API가 늘어난다(AC9). 에러 코드는 바뀌지 않는다.
- 구조 응답(`GET /api/analyses/{id}/structure`)은 형식이 같다. `unresolved[].kind = HTTP_CALL`·`reason = NOT_SELECTED` 조합이 새로 나올 수 있다(두 enum 값은 이미 있다).

## 4. DB 변경

- Flyway: 없음. `analysis_files`는 F-26a부터 인덱스 전체 내용을 저장한다. 개요 JSON에 `fileSelected`가 더해질 뿐 열은 그대로다.
- 사용 테이블: `analysis_files`(새 조회 `findApiAndFlowFiles`: 선별 파일 + 선별 밖 controller·service·mapper layer 파일, content 포함, id 오름차순), `analyses`(개요 JSON).

## 5. 백엔드 설계

### 5.1 토크나이저 TS·JSX 모드 (`structure/js/JsTokenizer`)

- `tokenizeFile`이 확장자로 모드를 고른다: `.js`·`.mjs`·`.jsx` = JS+JSX, `.ts` = TS, `.tsx` = TS+JSX, `.vue`는 `<script>`의 `lang`(`ts` → TS, `tsx` → TS+JSX, 없으면 JS+JSX). 지금의 `TS_LANGS` 예외는 없앤다.
- **JSX**: 식이 올 자리(정규식이 올 수 있는 자리와 같은 판정)에서 `<` 다음이 식별자·`>`이면 JSX 요소로 읽는다. 요소는 `( 0 , ( 식 ) , … )` 토큰으로 바꾼다: 태그·속성 이름·속성 문자열·텍스트는 토큰으로 내지 않고(텍스트는 줄 수만 센다), `{…}` 식만 재귀로 읽어 괄호로 감싸 쉼표로 잇는다. 식끼리 붙어 가짜 호출(`a (b)`)이 되지 않게 하고, 화살표 함수 범위 등 기존 선언 판정을 그대로 쓰기 위해서다. 바꾼 토큰은 길이 0이고 토큰 상한에 센다. 길이 0인 `0`은 URL 계산에서 값으로 쓰지 않는다(요소 값은 모름, Codex PR #301). 닫는 태그 짝이 맞지 않으면 그 파일 PARSE_ERROR. `.ts` 모드에서는 JSX를 읽지 않는다(`<T>x` 단언). TS+JSX 모드에서 `<` 다음이 `식별자,`·`식별자 extends`·`식별자 =`(기본 타입 인자, Codex PR #301)이면 제네릭 화살표로 본다. `<식별자>(` 모양은 JSX로 읽어 보고 실패하면 `<`로 되돌린다(타입 자리 제네릭 함수 타입, 파일당 16회). 요소 이름 뒤 타입 인자(`<Select<Option> …>`)는 건너뛴다.
- JS(`.js`) 파일의 JSX는 식 자리 `<` + 식별자에서만 켜므로 기존 JS(비교 연산자는 값 뒤에만 옴)의 토큰 결과가 바뀌지 않는다. 기존 F-21a 토크나이저 테스트 전부가 회귀 기준이다.

### 5.2 타입 지우기 (`structure/js/TsTypeEraser`, 새 클래스)

- 토큰 목록에서 타입 토큰을 빼 JS와 같은 모양으로 만든 뒤 지금의 `readImports`·`JsDeclarations`·`HttpLinker`에 넘긴다. 줄 번호는 남은 토큰의 원래 값을 쓴다.
- 지우는 곳(확실한 문법 자리만): `interface X {…}`(본문은 제네릭 머리·extends 타입 인자의 꺾쇠 쌍 뒤에서 찾음)·`type X = …;`·`declare …` 문 전체(`declare function`은 반환 타입에서 끝남, 세미콜론 없어도), `import type`·`export type` 문, `enum`은 값을 읽지 않고 `let X ;`로 바꿈(같은 이름의 바깥 선언을 가리는 바인딩만 남김, Codex PR #301 → URL이면 `URL_UNKNOWN`), 변수 선언자 `const|let|var 이름 :` 뒤 타입(`=`·`,`·`;` 전까지 괄호 깊이 0), 함수·메서드·화살표의 매개변수 목록 안 `이름 :`·`이름 ?:` 뒤 타입과 `)` 뒤 반환 타입(`) :` … `{`·`=>`), 호출·`new` 직전의 타입 인자(`이름 <…> (`, 괄호·꺾쇠 짝이 맞을 때만), `as 타입`·`satisfies 타입`(식 끝 또는 `)`·`,`·`;`·`]`·`}` 전까지), 식 뒤 non-null `!`(뒤가 `.`·`)`·`,`·`;`·`]`일 때), 클래스 멤버의 접근 제한자·`readonly`·`abstract`·`implements …`, 데코레이터 `@이름(…)`.
- **지우지 않는 곳**: 삼항의 `:`(앞에 짝이 맞는 `?`가 있음), 객체 리터럴·구조 분해의 `:`, `case`·`default`·라벨의 `:`. 판단이 서지 않으면 지우지 않는다 → 뒤 판정이 실패하면 그 호출은 `URL_UNKNOWN`·그 선언은 모름이 된다(빠지는 쪽). AC5 테스트는 "TS 변형 = JS 원본" 대조 표로 둔다.

### 5.3 모듈 해석 (`structure/js/JsModuleReader`)

- `SUFFIXES`·`CODE_EXTENSIONS`를 AC3 순서로 늘린다. `.js`로 끝나는 지정자에 맞는 파일이 없으면 `.js`를 뗀 이름으로 `.ts`·`.tsx`를 본다.
- import 지정자 정보에 "타입만"(AC1)을 더해 `linkImports`에서 간선·`NOT_SELECTED`를 만들지 않는다.
- `StructureAnalyzer`의 JS 대상 확장자에 `ts`·`tsx`·`jsx`를 더한다.

### 5.4 선별 (`pipeline/ImportanceRanker`)

- `GRAPH_EXCLUDED` 제거. 가중치: `.tsx`·`.jsx` 6, 요청 경로 Java(AC7) max(layer 가중치, 8). `ENTRY_PATH`를 AC6 경로로 넓힌다. 요청 경로 판정은 `FileSelector`에 `isRequestPath(path, content)`로 둔다(layer 판정은 그대로).
- FE 판정(`isFrontend`)은 그대로 `vue`·`js` layer 기준이라 ts·tsx·jsx도 FE다.

### 5.5 개요 API·흐름·구조의 입력 (`AnalysisPipeline`·`FlowGenerator`·`StructureService`)

- 새 조회 `AnalysisMapper.findApiAndFlowFiles(analysisId)` (4절). `ApiDetector.scan`은 이 목록을 **선별 파일 먼저, 그다음 선별 밖**(각각 id 순)으로 훑어 같은 method+path는 지금처럼 첫 것만 남기고 중복으로 보낸다. 결과 API에 `fileSelected`를 붙인다.
- `ExplainPrompts.overviewInput`의 API 줄 경로는 인덱스 경로표에서 찾는다.
- `FlowGenerator.call`·평가 러너의 흐름 입력 파일을 `findApiAndFlowFiles`로 바꾼다 (`FlowContextBuilder`는 그대로). 응답 단계의 `fileId`·`layer`는 선별 파일 경로에만 붙인다(선별 밖 파일 상세는 404라 흐름 탭 링크가 깨지지 않게, AC13 "실행 흐름 탭은 바뀌지 않는다". 12-01 구현 중 결정).
- `StructureService.analyze`는 `incomplete`·`duplicates`를 controller 파일 전체(`findControllerFiles`, 선별 밖 포함. 리뷰 뒤 선별 밖 service·mapper 내용은 읽지 않게 좁힘)로 다시 훑는다. `HttpLinker`는 맞은 API의 `fileId`가 구조 노드(선별 파일)에 없으면 간선 대신 `NOT_SELECTED`를 남긴다(AC10). 판정은 API의 `fileSelected == false`로 한다(앱에서는 "노드에 없음"과 같고, `null`인 옛 개요는 선별 파일 API뿐이다).

### 5.6 readingOrder (#156, `ExplainPrompts`·`OverviewExplainer`·`prompts/overview/*.md`)

- 파일 목록 줄 `경로 [layer]` 뒤에 선별이면 ` *`. 프롬프트 3종의 `readingOrder` 지시를 "`*` 표시가 붙은 파일 경로만"으로 고친다. 버린 항목 수 INFO 로그.

## 6. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | SC-07 분석 상세 개요 탭 (`AnalysisOverviewTab.vue`) |
| 컴포넌트 | API 표의 링크 칸: `api.fileSelected === false`면 "설명 대상 아님" (`text-muted`, 링크 없음). 이 파일은 지금 Tailwind 이전 전이라 그 칸만 고치고 이전은 AM-1에 둔다 |
| store | 없음 |
| API 함수 | 변경 없음 (`src/api/analyses.js` JSDoc의 overview 타입에 `fileSelected?: boolean|null` 추가) |
| 상태별 UI | 기존과 같음 |

## 7. LLM

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | `EXPLAINING` 개요 (입력만 바뀜), 흐름(입력 파일 후보만 넓어짐) |
| 프롬프트 파일 | `backend/src/main/resources/prompts/overview/{beginner,junior,senior}.md` — `readingOrder` 지시 한 줄 (AC11) |
| 입력 | 파일 목록 줄에 선별 표시 ` *`, API 줄에 선별 밖 controller API와 경로 |
| 출력 JSON 스키마 | 변경 없음 |
| Mock fixture | `llm-fixtures/overview*.json`: `readingOrder`가 선별 파일만 가리키는지 확인 (지금도 그렇다면 그대로) |
| 캐시·재사용 | P-1b 재사용 규칙 그대로. 이 변경 뒤 첫 재분석은 개요를 다시 만든다(지금도 개요는 매번 만든다) |

- 선별·API·프롬프트가 바뀌므로 AI 출력이 바뀐다. EV-1(11/27) 뒤라 머지 제약은 풀렸고, 효과는 EV-2(12/12)의 파일 선별·FE 선별·API 재현율과 v1 수집 단계 누락 저장소 3개로 본다.

## 8. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `structure/js/JsTokenizerTsTest#AC1_*`, `JsModuleReaderTsTest#AC1_*`, `StructureAnalyzerTsTest#AC1_*` | 단위 |
| AC2 | `JsTokenizerTsTest#AC2_*`, `StructureAnalyzerTsTest#AC2_*` | 단위 |
| AC3 | `JsModuleReaderTsTest#AC3_*` | 단위 |
| AC4 | `JsTokenizerTsTest#AC4_*` (기존 Vue TS PARSE_ERROR 테스트는 `JsTokenizerTest#AC5_vue의_script_lang_속성은_이름이_lang일_때만_본다`로 바꿈) | 단위 |
| AC5 | `TsTypeEraserTest#AC5_*` (TS 변형 ↔ JS 원본 대조 표, 삼항·객체·case·라벨 음성 사례), `StructureAnalyzerTsTest#AC5_*` | 단위 |
| AC6 | `ImportanceRankerTsTest#AC6_*` | 단위 |
| AC7 | `ImportanceRankerTsTest#AC7_*`(`FileSelector.isRequestPath` 포함) + DS-09 수동 (PR 본문) | 단위 + 수동 |
| AC8 | `AnalysisPipelineTest#AC8_*` (Testcontainers, mock LLM), `ExplainPromptsTest#AC8_*` | 통합 + 단위 |
| AC9 | `FlowGeneratorTest#AC9_*`, `FlowControllerTest#AC9_*` | 통합 |
| AC10 | `StructureServiceTest#F26b_AC10_*`, `StructureAnalyzerTest#F26b_AC10_*` (HttpLinker 단위) | 단위 |
| AC11 | `ExplainPromptsTest#AC11_*`, `OverviewExplainerTest#AC11_*` | 단위 |
| AC12 | `JsModuleReaderTsTest#AC12_*` | 단위 |
| AC13 | `AnalysisOverviewTab.spec.js` AC13 | Vitest |
| AC14 | `StructureAnalyzerTsTest#AC14_*`, 기존 F-21a·F-26a 테스트 전체 | 단위 |

- AC5 대조 표는 합성 코드로 만든다. React·TS 샘플 저장소는 합성 ZIP(`AnalysisPipelineTest`)으로만 쓴다.

## 9. 범위 밖

- **F-21b 근거(파일:줄) 필수·기계 검증 (#108)**: T2로 내린다(T2-3, F-26b2 뒤). EV-1 근거 유효율이 95~99%로 하한 90%를 이미 넘는다 (12-01 결정) (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절)
- 6절 원안의 계층 요약(파일 → 모듈 → 개요)·긴 파일 메서드 단위 분할·그래프를 따라 흐름 입력 채우기: 7.4b에서 F-26b가 ①·②로 좁혀져 하지 않는다 (12-01 결정)
- **F-26b2 (T2-2)**: TS·React 전용 HTTP 패턴(타입 붙은 API 래퍼 함수, React Query·SWR 훅, tsconfig `paths` 별칭, 모노레포 workspace 패키지 import). 이번에는 기존 연결기를 TS 모듈에 그대로 돌리고 제네릭 타입 인자만 지운다 (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절)
- React 컴포넌트 → hook → API 흐름(새 자작 파서, 7.4b ③ 하지 않음)
- `.d.ts`(F-26a에서 인덱스 제외)·`.cts`·`.mts`, Next.js 라우팅 규칙(`app/`·`pages/` 진입점)
- 구조 탭을 인덱스 전체로 그리기(U-1·F-28), 선별 밖 파일 상세 열기(F-28 요청 시 설명)
- #121의 나머지 6개(비엄격 모드 블록 함수, 여러 줄 토큰 끝 줄, `ApiDetector` 클래스 위치 정규식, config 별칭 변경 추적, `${}` 안 함수·const 범위, HEAD↔GET 등 HTTP 빠지는 쪽): 이슈에 남긴다
- `StudyMateApplication` 같은 `@SpringBootApplication` 클래스 선별(#283 출처에 같이 적힘. 진입점 보너스가 이미 있고 이번 판정 대상 아님)
- 개요 탭 Tailwind 이전(AM-1)

## 10. 결정 필요

- (없음. 12-01 사용자 선택: F-21b T2, 6절 원안 중 API 전체 탐지만, 기존 HTTP 연결기 TS 적용, #283·#156·#121 일부 흡수)

## 11. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/F-26b-ts-react-structure`
- [x] Flyway 마이그레이션 (없음)
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] BE 구현 (green): 토크나이저 TS·JSX(5.1) → 타입 지우기(5.2) → 모듈 해석(5.3) → 선별(5.4) → API·흐름·구조 입력(5.5) → readingOrder(5.6)
- [x] FE 구현 (green): `AnalysisOverviewTab.vue` AC13
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신 (`ApiEndpoint.fileSelected`)
- [x] contract-checker 통과 (12-01, 불일치 0)
- [x] ui-verifier 통과 (개요 탭, 데스크톱·모바일, 12-01: 합성 controller 35개 → "설명 대상 아님" 5행·"코드 보기" 30행, 콘솔은 로그인 전 refresh 401뿐)
- [x] DS-09 v1 ZIP 수동 확인 (AC7) → PR 본문 (12-01: 선별 30개에 `JwtAuthenticationFilter.java` 포함, 분석 27)
- [x] #121 본문을 남은 6개로 고침 (12-01)
- [x] PR 본문 `Closes #283`·`Closes #156`
- [x] reviewer 지적 사항 반영 (12-01: 반드시 수정 1 + 권장 9 모두, 사용자 선택)
- [x] 산출물 반영: 09 데이터셋 DS-09 AC6 메모, 08 커버리지 설명(지원 범위에 TS·React 구조)
- [x] PR CI 초록
- [x] 상태 DONE (PR #301. Codex 6회 비수렴 → `codex-stopped`, 남은 TS 드문 문법 #306)

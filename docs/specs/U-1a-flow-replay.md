# U-1a 실행 흐름 재생 (Shiki 문법 색 + 형광펜 이동)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #271) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | U-1a (U-1을 a 흐름 재생 / b 구조 그래프 Vue Flow / c 퀴즈·복습 보상 / d 랜딩 GSAP로 나눔, 11-29) |
| 우선순위 | T1 |
| 영역 오너 | B 김준섭 (카드·소셜·디자인 공통) |
| 관련 필수 요구사항 | 명세서 "확장"(재미 요소). 기획서 6절 U-1, 결정로그 11-25 UI(시그니처 형광펜·모션은 학습 순간 집중·reduced-motion 준수) |
| 의존 spec | F-07 실행 흐름 (DONE, `GET /flows`의 `steps[]`), F-06 파일 (`GET /files/{fileId}`의 `content`), F-29a 디자인 토큰 (`highlight`·`code-bg`·`code-text`), V-4 `useLatestRequest` |
| 관련 이슈 | 없음 |
| 승인 | JoonseobKim 2026-11-29 |

## 1. 목적

실행 흐름 탭은 단계를 글 목록으로만 보여 줘서, "요청이 실제로 어느 코드 줄을 지나가는지" 따라가려면 파일 탭을 오가야 한다.
DONE 흐름 카드에 **"흐름 재생"**을 더해, 단계를 하나씩(또는 자동으로) 넘기면 그 단계 파일의 코드가 문법 색(Shiki)으로 열리고 **그 메서드 블록에 형광펜이 칠해진 채 화면 가운데로 이동**하게 한다 (시그니처 형광펜, 결정로그 11-25).
BE·프롬프트·API는 바꾸지 않는다. 단계에 줄 번호가 없으므로 FE가 `symbol`로 파일 안 위치를 찾고, 못 찾으면 숨기지 않고 그 사실을 알린다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1 symbol의 메서드 선언 블록을 찾는다`
> "블록"은 선언 줄부터 짝이 맞는 닫는 `}`(XML은 닫는 태그) 줄까지다. 줄 번호는 1부터.

### 위치 찾기 (`findSymbolRange(content, symbol, path)`, 순수 함수 `src/utils/symbolRange.js`)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | `.java`·`.js`·`.mjs`·`.ts`·`.vue` 파일과 `symbol` `TodoService.create`(구분자 `.`·`#`·`::`, 끝의 `()`·`(…)`는 뗀다) | 찾으면 | 이름 `create`의 **선언**을 찾는다: Java 메서드(`… create(` 앞이 `.`·`new`·`return`·`=`가 아니고, 그 줄이나 다음 3줄 안에 `;`보다 `{`가 먼저 나옴), JS `function create(`·`create(…) {`(메서드 축약)·`create = (`·`create = async (`·`create: function`·`create: (`·`const create = (`. 주석(`//`, `/* */`)과 문자열 안은 보지 않는다. 결과는 `{ start, end }`. end는 선언 뒤 첫 `{`부터 문자열·주석 밖 중괄호 짝을 맞춘 줄이다. 짝이 안 맞으면 end = start |
| AC2 | 같은 이름 선언이 여러 개일 때(오버로드) / `symbol`의 클래스 부분(`TodoService`)과 같은 이름의 `class`·`interface`·`enum`·`record` 선언이 파일에 있을 때 | 찾으면 | 파일 안 첫 번째 선언을 쓴다 / 메서드 이름이 없는 `symbol`(`TodoController`)이면 그 타입 선언 줄 하나(`{ start: n, end: n }`)를 돌려준다 |
| AC3 | MyBatis XML(`.xml`)과 `symbol` `TodoMapper.insert` | 찾으면 | `id="insert"`(작은따옴표 포함) 속성을 가진 `<select>`·`<insert>`·`<update>`·`<delete>`·`<sql>`·`<resultMap>` 여는 줄부터 같은 태그의 닫는 줄까지. `<!-- -->` 안은 보지 않는다 |
| AC4 | `symbol`이 null·빈 문자열이거나 / 선언을 찾지 못하거나 / 그 밖의 확장자(`.yml`, `.sql` 등)일 때 | 찾으면 | `null` (예외를 던지지 않는다). 블록이 80줄을 넘으면 `end = start + 79`로 자른다 |

### 문법 색 (`ShikiCode.vue`, B 새 컴포넌트)

| ID | Given | When | Then |
|---|---|---|---|
| AC5 | `content`·`path`·`highlight({start,end}\|null)`가 주어지면 | 그리면 | `CodeViewer`와 같은 줄 구조(줄마다 `data-line`, 줄 번호 열 `aria-hidden`, 범위 줄 `data-highlighted="true"` + `bg-highlight`, 상자 안 가로 스크롤)로 그리고, 토큰 색은 Shiki `codeToTokens`(라이트 `github-light`·다크 `github-dark` 두 벌, CSS 변수로 `.dark`에서 바뀜)로 칠한다. `v-html`을 쓰지 않는다. 언어는 확장자로: java·xml·javascript(`.js`·`.mjs`·`.cjs`)·typescript·vue·jsx·tsx·sql·yaml·json, 그 밖은 색 없이 평문 |
| AC6 | Shiki 모듈을 아직 못 불러왔거나 불러오기에 실패했을 때 | 그리면 | 같은 줄 구조의 **평문**(색 없음)으로 그리고 형광펜·스크롤은 그대로 동작한다. 실패해도 에러 메시지를 띄우지 않는다(콘솔 경고 1회). Shiki는 `shiki/core` + JavaScript 정규식 엔진(WASM 없음) + 언어·테마 개별 import를 **동적 import**로만 불러오며, 재생을 처음 열 때 한 번 만들어 재사용한다(모듈 단위 캐시) |

### 재생 (`FlowReplay.vue`, B 새 컴포넌트, `AnalysisFlowCard`에서 연다)

| ID | Given | When | Then |
|---|---|---|---|
| AC7 | `DONE` 흐름 카드(남의 공개 분석 포함, F-19 AC14) | "흐름 재생" 버튼을 누르면 | 카드의 단계 목록 자리에 재생 패널이 열린다: 진행 표시 `2 / 5`, 단계 칩 목록(번호·레이어 라벨, 지금 단계 `aria-current="step"`), 지금 단계의 title·symbol·description, 그 단계 파일 경로, `ShikiCode`. 1단계에서 시작한다. "목록으로" 버튼을 누르면 원래 단계 목록으로 돌아간다. `PENDING`·`FAILED` 카드와 steps가 비면 버튼이 없다 |
| AC8 | 재생 중 | "이전"·"다음"·단계 칩을 누르거나 패널에 포커스가 있을 때 ←·→ 키를 누르면 | 그 단계로 바뀐다. 1단계에서 "이전", 마지막에서 "다음"은 비활성. 단계가 바뀌면 그 단계 파일을 `fetchAnalysisFile(analysisId, fileId)`로 불러(같은 fileId는 패널이 열린 동안 다시 부르지 않음) AC1~AC4 범위에 형광펜을 칠하고 범위 첫 줄을 상자 가운데로 스크롤한다. 범위가 `null`이면 형광펜 없이 파일 맨 위를 보여 주고 "이 단계의 코드 위치를 찾지 못했어요. 파일 전체를 보여 줍니다." 안내를 띄운다 |
| AC9 | 단계 `fileId`가 null일 때(선별 밖 파일, W-1의 고정 템플릿 단계) / 파일 불러오기가 실패할 때 | 그 단계로 가면 | 코드 상자 대신 "이 단계의 파일은 분석에 포함되지 않았어요." / 서버 `message`와 "다시 시도" 버튼(그 파일만 다시 부름). 다른 단계로 이동은 막지 않는다 |
| AC10 | 단계를 빠르게 바꿔 앞 단계 파일 응답이 나중에 올 때 | 응답이 도착하면 | 지금 단계의 파일만 보여 준다(늦은 응답 무시, `useLatestRequest`). 패널을 닫거나 카드가 사라지면 진행 중인 요청 결과를 버린다 |
| AC11 | `prefers-reduced-motion: no-preference`일 때 | "자동 재생"을 누르면 | 4초(`AUTO_PLAY_MS`)마다 다음 단계로 넘어가고 버튼은 "일시정지"로 바뀐다. 마지막 단계에 닿으면 멈춘다. 사용자가 이전·다음·칩·키로 직접 옮기거나 파일 불러오기 중이면 그 단계 표시가 끝난 뒤부터 다시 4초를 센다(이전·다음을 누르면 자동 재생은 멈춤). 패널을 닫거나 탭을 떠나면 타이머를 지운다. 형광펜은 0.3초 동안 왼쪽에서 오른쪽으로 칠해지고 스크롤은 `smooth` |
| AC12 | `prefers-reduced-motion: reduce`일 때 | 재생을 열면 | "자동 재생" 버튼이 없고, 형광펜은 애니메이션 없이 바로 칠해지며 스크롤은 `auto`(즉시)다 |
| AC13 | 데스크톱과 375px 화면에서 | 재생을 열면 | 페이지 가로 스크롤이 없다(긴 줄은 코드 상자 안에서만 스크롤, 단계 칩은 줄바꿈). 라이트·다크 두 테마에서 코드 글자와 형광펜 줄의 대비가 읽힌다(ui-verifier 스크린샷). 버튼은 모두 키보드로 닿고 `aria-label`이 있다. 진행 표시는 `aria-live="polite"` |
| AC14 | 앱을 처음 열 때 | 재생을 열기 전까지 | Shiki 모듈을 불러오지 않는다(동적 import 호출 없음). `npm run build` 결과에서 Shiki는 진입 청크가 아닌 별도 청크에 있다 |

## 3. API 계약

없음. 기존 `GET /api/analyses/{id}/flows`(F-07 3절)와 `GET /api/analyses/{id}/files/{fileId}`(F-06, `AnalysisFileResponse.content`)를 그대로 쓴다. `openapi.json` 변경 없음.

## 4. DB 변경

- Flyway: 없음

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | SC-07 실행 흐름 탭 `/analyses/:id?tab=flows` (라우트 변경 없음) |
| 새 컴포넌트 (B) | `src/components/replay/FlowReplay.vue`(재생 패널), `src/components/replay/ShikiCode.vue`(문법 색 코드 상자). Tailwind + 토큰, scoped 스타일은 형광펜 애니메이션만 (`frontend/CLAUDE.md` 예외) |
| 새 유틸·composable (B) | `src/utils/symbolRange.js`(`findSymbolRange`), `src/utils/shikiLang.js`(확장자 → 언어), `src/composables/useShiki.js`(동적 import·모듈 캐시·`tokenize(code, lang)`), `src/composables/useReducedMotion.js`(`matchMedia` 구독) |
| A 파일 최소 수정 | `src/components/analysis/AnalysisFlowCard.vue`: DONE 카드 머리에 "흐름 재생" 버튼, 재생 중이면 `<ol class="steps">` 대신 `FlowReplay`(props `analysisId`·`flow`). `analysisId`는 `AnalysisFlowsTab.vue`에서 카드로 한 줄 넘긴다. 스타일 이전(AM-1)은 하지 않는다. PR에 @whans1996 멘션 |
| API 함수 | 기존 `src/api/analyses.js`의 `fetchAnalysisFile()` (변경 없음) |
| 의존성 | `shiki` 추가 (`frontend/package.json`, 버전 고정) |
| CODEOWNERS | `/frontend/src/components/replay/`·`symbolRange.*`·`shikiLang.*` → @JoonseobKim (주인 없는 파일 CI 실패 방지) |
| 상태별 UI | 파일 불러오는 중(코드 상자 자리에 "코드를 불러오는 중…" `role="status"`) / 파일 없음(AC9) / 불러오기 실패 + 다시 시도(AC9) / 위치 못 찾음 안내(AC8) |

## 6. LLM (AI 기능만)

해당 없음 (LLM 호출 없음).

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1~AC4 | `src/utils/__tests__/symbolRange.spec.js` (직접 쓴 짧은 Java·JS·Vue·XML 조각. eval 데이터 쓰지 않음) | Vitest 단위 |
| AC5~AC6 | `src/components/replay/__tests__/ShikiCode.spec.js` (`useShiki` mock: 토큰 반환·reject), `src/utils/__tests__/shikiLang.spec.js` | Vitest 컴포넌트 |
| AC7~AC12 | `src/components/replay/__tests__/FlowReplay.spec.js` (api mock, fake timers, `matchMedia` mock) | Vitest 컴포넌트 |
| AC7 진입 | `src/components/analysis/__tests__/AnalysisFlowCard.spec.js`에 케이스 추가 (A 파일) | Vitest 컴포넌트 |
| AC14 | `FlowReplay.spec.js`(열기 전 `useShiki` 로드 함수 미호출) + 빌드 청크 확인(`/pr-review` 때 `npm run build` 출력) | Vitest + 수동 |
| AC13 | ui-verifier: `/analyses/:id?tab=flows` 데스크톱·375px × 라이트·다크, 재생 열고 2단계로 이동 | 화면 점검 |

## 8. 범위 밖

- U-1b 구조 그래프 Vue Flow, U-1c 퀴즈·복습 보상, U-1d 랜딩 GSAP (각자 spec)
- BE가 단계에 줄 번호를 주는 것(F-07 응답·프롬프트 변경, A 영역). FE 위치 찾기가 부족하면 follow-up 이슈로 남긴다
- 파일 탭·면접 화면 등 `CodeViewer`를 쓰는 다른 화면의 문법 색 (A 화면, AM-1 뒤 따로 판단)
- `AnalysisFlowCard`·`AnalysisFlowsTab`의 Tailwind 이전 (AM-1)
- 재생 상태를 URL에 남기기(새로고침 뒤 이어 보기), 단계 사이 화살표 연출

## 9. 결정 필요

- 없음 (11-29 사용자 결정: U-1을 a~d로 나누고 지금은 a만, 위치는 FE가 symbol로 찾기, Shiki는 재생 화면 새 컴포넌트만, 단계 버튼 + 자동 재생)

구현 중 해석 (11-29, `/implement`·reviewer):

- AC1 Java: 호출 오탐(`create(x, () -> {`·`create(new Cb() {`·`if (n > create(x)) {`)을 거르려고, 선언 줄과 다음 3줄 안에서 매개변수 짝 `)` 뒤에 공백·`throws A, B`만 있고 `{`가 올 때만 선언으로 본다 (spec 문구 "`;`보다 `{`가 먼저"보다 엄격)
- AC2: 이름 하나만 온 symbol은 타입 선언 줄을 먼저 찾고 없으면 같은 이름의 함수를 찾는다. `com.demo.TodoController`처럼 끝이 타입이면 메서드를 못 찾은 뒤 그 타입 선언 줄을 쓴다
- AC4: 깨진 큰 입력에서 화면이 멈추지 않게 괄호 짝 찾기는 선언 줄 + 3줄 안으로, `<script`·XML 여는 태그 정규식은 길이 상한(2000자)을 둔다
- AC8: ←→ 키는 코드 상자(`data-code-box`) 안에서는 가로 스크롤로 두고 단계를 넘기지 않는다. 수식키(Alt·Meta·Ctrl·Shift)와 함께 누르면 무시한다
- AC13: 재생을 열면 패널에, "목록으로"를 누르면 "흐름 재생" 버튼에 포커스를 둔다

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/U-1a-flow-replay`
- [x] Flyway 마이그레이션 (없음)
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] FE 구현 (green)
- [x] `shiki` 의존성 추가 (4.6.0 고정), CODEOWNERS 줄 추가
- [x] ui-verifier 통과 (데스크톱·모바일, 라이트·다크)
- [x] reviewer 지적 사항 반영
- [x] 산출물 반영 (`docs/산출물/06-화면설계서.md` SC-07 실행 흐름 탭에 재생 패널)
- [x] PR CI 초록 (@whans1996 멘션: A 파일 `AnalysisFlowCard.vue`·`AnalysisFlowsTab.vue`·테스트)
- [x] 상태 DONE (PR 머지 후)

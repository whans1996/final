---
name: ES 모듈 (import·export)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/JavaScript/Guide/Modules
---

## summary

ES 모듈은 JavaScript 파일 하나를 독립된 범위로 보고, 파일이 `export`로 공개한 이름만 다른 파일이 `import`로 받아 쓰게 하는 언어 표준이다. 파일 사이의 의존을 코드 첫머리에 드러내고 전역 이름 충돌을 막는다.

## body

## 핵심
- 모듈 안에서 선언한 변수·함수는 그 파일 밖에서 보이지 않는다. 공개하려면 선언 앞에 `export`를 붙이거나 `export { a, b }`로 모아 적는다.
- 이름 있는 내보내기는 받는 쪽도 `import { a } from "./x.js"`처럼 같은 이름을 쓴다. 기본 내보내기(`export default`)는 파일마다 하나이고, 받는 쪽이 중괄호 없이 이름을 정한다.
- `as`로 이름을 바꾸어 받을 수 있고, `import * as api from "./x.js"`는 모든 내보내기를 속성으로 가진 객체 하나를 준다.
- 모듈 코드는 자동으로 엄격 모드로 실행된다. 여러 파일이 같은 모듈을 가져와도 그 모듈의 최상위 코드는 한 번만 실행되고, 모두 같은 인스턴스를 공유한다.
- `import("./x.js")`처럼 함수 모양으로 부르면 실행 중 필요한 시점에 모듈을 불러오며, 결과는 모듈 객체로 이행하는 Promise다.

## 주의
- `import`·`export` 선언은 파일 최상위에만 쓸 수 있다. 조건에 따라 불러와야 하면 `import()`를 쓴다.
- 빌드 도구 없이 브라우저에서 모듈을 직접 쓰려면 `<script type="module">`로 넣는다. 이때 HTML을 더블클릭해 `file://` 주소로 열면 크롬 같은 브라우저는 모듈 요청을 출처가 다른 요청으로 보고 CORS 오류로 막으므로, 간단한 로컬 웹 서버로 띄워서 연다.
- 브라우저는 `from` 뒤의 경로를 URL로 그대로 요청한다. 그래서 `./concepts`처럼 확장자를 빼거나 `vue`처럼 패키지 이름만 쓰면 파일을 찾지 못한다. 바이브노트 FE에서 확장자 없이 써도 되는 것은 Vite가 빌드하면서 경로를 풀어 주기 때문이다.

## summary-beginner

ES 모듈은 파일마다 문을 달아 두는 방식이에요. 파일이 문밖에 내놓은 것(export)만 다른 파일이 받아 올(import) 수 있고, 안에 둔 것은 다른 파일에서 보이지 않아요.

## summary-junior

`export`로 공개하고 `import { 이름 } from "상대경로"`(이름 있는 내보내기), `import 아무이름 from`(기본 내보내기), `import * as 객체 from`(전체)로 받는다. 경로는 가져오는 파일 위치 기준이며, `import()`는 실행 중에 모듈을 불러오는 Promise를 준다.

## summary-senior

ES 모듈은 의존을 실행 전에 알 수 있는 정적 구조로 만들었다. 덕분에 도구가 코드를 돌리지 않고 의존 관계를 분석할 수 있다. 그 대가로 모듈 최상위 상태는 사실상 공유 싱글턴이 되고, 순환 의존에서는 아직 초기화되지 않은 이름을 만날 수 있다.

## body-beginner

바이브노트 프론트엔드에 개념 카드를 불러오는 코드가 있다고 해 볼게요. 서버 주소를 만드는 함수, 카드를 받아 오는 함수, 몇 번 요청했는지 세는 변수가 한 파일에 모여 있어요. 이 파일에서 다른 파일이 써도 되는 것에만 `export`를 붙여요. 나머지는 파일 안에서만 쓰는 살림살이예요.

예제의 `requestCount` 변수는 `export`가 없어서 다른 파일이 직접 읽거나 바꿀 수 없어요. 대신 이 파일이 공개한 `getRequestCount()` 함수를 통해서만 값을 볼 수 있어요. 그래서 다른 파일에 같은 이름의 변수가 있어도 서로 부딪히지 않아요.

받아 오는 쪽은 `import ... from "../api/concepts.js"`처럼 어느 파일에서 가져올지 경로를 적어요. `../`는 "한 폴더 위로 올라가기"라는 뜻이에요.

## 용어
- 모듈: 자기만의 범위를 가진 JavaScript 파일 하나예요
- export (내보내기): 파일 안의 함수·값을 다른 파일이 쓸 수 있게 공개하는 일이에요
- import (가져오기): 다른 파일이 공개한 것을 이 파일로 불러오는 일이에요
- 기본 내보내기: 그 파일을 대표하는 것 하나를 내보내는 방식이에요. 파일마다 하나만 둘 수 있어요
- 상대 경로: 지금 파일이 있는 폴더를 기준으로 다른 파일 위치를 적는 방법이에요
- 엄격 모드: 실수하기 쉬운 문법을 오류로 바꿔 주는 실행 방식이에요

## 언제 보게 되나
Vue 컴포넌트나 Pinia 스토어 파일을 열면 맨 위에 `import` 줄이 여러 개 있어요. 함수가 어디서 왔는지 궁금할 때 그 줄의 경로를 따라가면 원래 파일을 찾을 수 있어요.

## body-junior

## 핵심
- 예제는 두 파일이다. `src/api/concepts.js`가 내보내고, `src/views/conceptPage.js`가 `"../api/concepts.js"`로 가져온다. 경로는 가져오는 파일이 있는 `src/views/`에서 한 단계 올라가 `src/api/`로 들어가는 상대 경로다.
- `import fetchConcept, { LEVELS as levelNames, conceptUrl } from ...`은 기본 내보내기 하나와 이름 있는 내보내기 둘을 한 줄로 받으면서 그중 `LEVELS`의 이름을 바꾼 것이다.
- `import * as conceptApi`로 받은 객체와 위에서 받은 이름은 같은 모듈에서 나왔으므로 `conceptApi.LEVELS === levelNames`가 참이다.
- 가져온 이름에는 다시 대입할 수 없다(읽기 전용). 값을 바꾸려면 내보낸 모듈이 함수를 제공해야 한다.
- 다른 모듈 내용을 그대로 다시 내보내려면 `export { conceptUrl } from "./concepts.js"`를 쓴다. 이렇게 다시 내보낸 이름은 그 파일 안에서 직접 쓸 수 없다.

## 순서
1. 정적 `import`는 파일 본문이 실행되기 전에 처리된다. 가져올 모듈이 먼저 불러와지고 그 최상위 코드가 한 번 실행된다.
2. 그다음 가져오는 파일의 본문이 실행된다.
3. `openQuiz`의 `import("./quizPanel.js")`는 그 줄에 도달했을 때 비로소 모듈을 요청하고, `await`로 모듈 객체를 받는다.

이 순서 때문에 처음 화면에 필요 없는 퀴즈 패널 코드를 사용자가 버튼을 누를 때까지 미룰 수 있다.

## 주의
- 두 모듈에서 같은 이름을 가져오면 선언이 겹쳐 SyntaxError가 난다. 한쪽을 `as`로 바꾼다.
- 예제의 `src/views/quizPanel.js`는 설명용으로 이름만 적은 파일이라 이 예제에는 없다.

## body-senior

## 설계 의도
`import`·`export`를 최상위 선언으로만 허용한 것은 의존 그래프를 실행 전에 확정하려는 선택이다. 조건문 안에서 불러오는 것을 막은 대신, 브라우저와 빌드 도구는 코드를 실행하지 않고도 어떤 파일이 무엇을 쓰는지 알 수 있다. 실행 중에 정해야 하는 경우만 `import()`라는 별도 통로로 열어 두었다.

## 다른 선택지
- 이름 있는 내보내기 위주: 받는 쪽이 같은 이름을 쓰게 되므로 검색과 이름 바꾸기가 쉬워진다. 파일이 여러 기능을 내놓는다면 이쪽을 권한다.
- 기본 내보내기: 파일의 대표 기능이 하나일 때 받는 쪽을 짧게 쓸 수 있지만, 파일마다 다른 이름으로 받아도 막을 방법이 없다.
- 네임스페이스 객체(`import * as`): 가져올 이름이 많거나 다른 모듈과 이름이 겹칠 때 출처를 접두어로 남긴다.

## 위험
- 모듈 최상위 변수는 앱 전체가 공유한다. 예제의 `requestCount`는 어떤 화면에서 불러도 같은 카운터를 올린다. 사용자별·요청별로 달라야 할 상태를 모듈 최상위에 두면 섞일 수 있다.
- 두 모듈이 서로를 가져오는 순환 의존에서는 한쪽 모듈이 아직 실행되지 않은 상태에서 그 이름을 읽어 ReferenceError가 날 수 있다. 공통 부분을 세 번째 모듈로 빼면 순환을 끊을 수 있다.

## example

```js
// src/api/concepts.js : 개념 카드 API를 모은 모듈
// (설명용으로 fetch로 줄인 모습. 실제 바이브노트 파일은 axios 공통 클라이언트를 쓴다)
const BASE = "/api/concepts";
let requestCount = 0; // export하지 않아 이 파일 밖에서 보이지 않는다

export const LEVELS = ["beginner", "junior", "senior"];

export function conceptUrl(id, level = "junior") {
  return `${BASE}/${id}?level=${level}`;
}

export function getRequestCount() {
  return requestCount;
}

export default async function fetchConcept(id, level) {
  requestCount += 1;
  const res = await fetch(conceptUrl(id, level));
  if (!res.ok) throw new Error(`개념 카드 조회 실패: ${res.status}`);
  return res.json();
}
```

```js
// src/views/conceptPage.js : src/views에서 한 단계 올라가 src/api의 모듈을 가져온다
import fetchConcept, { LEVELS as levelNames, conceptUrl } from "../api/concepts.js";
import * as conceptApi from "../api/concepts.js";

export async function openConcept(id) {
  console.log(conceptUrl(id, levelNames[0])); // /api/concepts/7?level=beginner
  console.log(conceptApi.LEVELS === levelNames); // true : 같은 모듈 인스턴스
  const card = await fetchConcept(id, "beginner");
  console.log(conceptApi.getRequestCount()); // 1
  return card;
}

export async function openQuiz(cardId) {
  // 퀴즈 패널은 버튼을 눌렀을 때만 불러온다 (src/views/quizPanel.js, 이 예제에는 없음)
  const quizPanel = await import("./quizPanel.js");
  return quizPanel.start(cardId);
}
```

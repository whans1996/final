---
name: ES 모듈 (import·export)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/JavaScript/Guide/Modules
---

## summary

ES 모듈은 파일마다 스코프를 따로 두고, `export`로 내보낸 것만 다른 파일이 `import`로 가져다 쓰게 하는 JavaScript 표준 모듈 방식이다. 코드를 파일 단위로 나누고 의존 관계를 드러내려고 쓴다.

## body

## 핵심
- 이름 있는 내보내기는 `export const x`나 `export { a, b }`로 쓰고, 가져올 때 `import { a, b } from "./file.js"`처럼 중괄호 안에 같은 이름을 적는다.
- 기본 내보내기(`export default`)는 모듈마다 하나만 둘 수 있고, 가져올 때는 중괄호 없이 원하는 이름을 붙인다.
- `as`로 이름을 바꿀 수 있고, `import * as M from "..."`으로 모듈 전체를 객체 하나로 받을 수 있다.
- 모듈은 자동으로 엄격 모드로 실행되고, 모듈 안에서 선언한 것은 전역 스코프에 노출되지 않는다.
- `import("...")`를 함수처럼 부르면 모듈 객체로 이행하는 Promise를 받아, 필요할 때만 모듈을 불러올 수 있다.

## 주의
- `export`는 파일 최상위에만 쓸 수 있다. 함수 안에서는 쓸 수 없다.
- 여러 모듈에서 같은 이름을 가져오면 SyntaxError가 난다. `as`로 이름을 바꿔 충돌을 피한다.
- 브라우저에서 직접 쓸 때는 `<script type="module">`이어야 하고, HTML을 `file://`로 열면 CORS 오류가 나므로 로컬 웹 서버로 띄워 시험한다.

## summary-beginner

ES 모듈은 코드를 파일별 상자에 나눠 담고, 상자 밖으로 내놓은 것(export)만 다른 파일이 꺼내 쓰게(import) 하는 방법이에요.

## summary-junior

`export`(이름 있는 내보내기·`export default`)로 내보내고 `import { 이름 } from "./경로.js"`, `import 기본이름 from`, `import * as`로 가져온다. `import()`는 모듈을 나중에 불러오는 Promise를 돌려준다.

## summary-senior

파일마다 스코프를 닫고 의존을 `import` 문으로 드러내 전역 이름 충돌을 막는 설계다. 대신 모듈 안의 이름은 전역·콘솔에서 바로 볼 수 없고, 일반 스크립트를 모듈로 옮기면 엄격 모드로 동작이 달라질 수 있다.

## body-beginner

모듈 파일은 가게의 창고와 비슷해요. 창고 안에 있는 물건은 손님이 볼 수 없고, 진열대에 올린 물건만 다른 가게가 주문할 수 있어요. 여기서 진열대에 올리는 일이 `export`, 다른 파일에서 주문해 받아 오는 일이 `import`예요.

이렇게 나누면 파일마다 변수 이름이 겹쳐도 서로 부딪히지 않아요. 한 파일에서 `count`라는 변수를 만들어도, 내보내지 않으면 다른 파일은 그 존재조차 모르거든요.

## 용어
- 모듈: 자기만의 범위를 가진 JavaScript 파일 하나
- export (내보내기): 이 파일의 함수·변수·클래스를 바깥에서 쓸 수 있게 내놓는 것
- import (가져오기): 다른 파일이 내놓은 것을 이 파일로 불러오는 것
- 기본 내보내기 (`export default`): 파일을 대표하는 것 하나를 내보내는 방식. 파일마다 하나만 둘 수 있어요
- 스코프: 변수가 보이는 범위

## 언제 보게 되나
Vue 프로젝트 파일을 열면 맨 위에 `import ... from "..."` 줄이 여러 개 있어요. 컴포넌트, Pinia 스토어, API 함수 파일이 서로를 이어 주는 연결선이라고 보면 돼요. 어떤 함수가 어디서 왔는지 궁금하면 이 줄의 경로를 따라가 보세요.

## body-junior

## 핵심
- 이름 있는 내보내기는 선언 앞에 `export`를 붙이거나 파일 끝에 `export { a, b }`로 모아 쓴다. 가져올 때는 `import { a, b } from "./mod.js"`처럼 이름을 맞춘다.
- `export default`는 모듈당 하나다. `import anyName from "./mod.js"`처럼 중괄호 없이 이름을 직접 붙인다.
- 이름 바꾸기는 양쪽 모두 된다: `export { name as squareName }`, `import { draw as drawSquare }`.
- `import * as Mod from "./mod.js"`는 모든 내보내기를 속성으로 가진 모듈 객체를 준다.

## 순서
1. 브라우저는 `<script type="module">`을 만나면 `defer` 속성을 붙인 것처럼 다룬다.
2. 정적 `import` 문은 보통 파일 맨 위에 모아 두어, 이 파일이 무엇에 기대는지 먼저 밝힌다.
3. 동적 `import()`는 코드가 그 줄에 도달했을 때 모듈을 불러오고, 결과를 Promise로 넘긴다. 그래서 `await import(...)`나 `.then((module) => ...)`으로 받는다.

정적 import는 파일 맨 위에서 의존을 한눈에 보여 주고, 동적 import는 처음에 필요 없는 모듈을 늦게 불러와 초기 로딩을 가볍게 하려고 쓴다.

## 다시 내보내기
`export * from "./a.js"`나 `export { name } from "./a.js"`로 여러 하위 모듈을 한 파일에 모을 수 있다. 다만 이렇게 다시 내보낸 이름은 그 파일 안에서 직접 쓸 수 없다.

## 주의
- `export`를 함수 안에 쓰면 문법 오류다.
- 두 모듈에서 같은 이름을 가져오면 SyntaxError가 나므로 `as`로 바꾼다.
- 네이티브 브라우저 모듈에서는 경로의 파일 확장자를 생략할 수 없다.

## body-senior

## 설계 의도
모듈은 파일마다 스코프를 따로 가지고, 가져온 기능은 그 스크립트 안에서만 보인다. 전역 객체에 이름을 붙이던 방식과 달리 의존이 `import` 문에 드러나므로 이름 충돌과 숨은 의존이 줄어든다.

## 대가
모듈 안의 이름은 전역에 없으므로 브라우저 콘솔에서 바로 꺼내 볼 수 없다. 문법 오류는 DevTools에 보이지만, 전역 이름을 들여다보는 식의 디버깅 방법 일부는 쓸 수 없다.

## 다른 선택지
- 브라우저가 모듈을 지원하기 전에는 CommonJS·AMD(RequireJS) 같은 모듈 시스템이나 Webpack·Babel 같은 도구로 코드를 나눴다. 네이티브 모듈은 브라우저가 로딩을 최적화할 수 있어 라이브러리로 처리하는 것보다 효율적이라고 문서는 설명한다.
- 기본 내보내기는 모듈의 대표 기능 하나를 쉽게 내놓으려고 만든 것이고, CommonJS·AMD 모듈과 함께 쓰는 데도 도움이 된다. 여러 기능을 내놓는 파일은 이름 있는 내보내기를 쓰는 편이 좋다.
- 이름이 겹칠 때는 내보내는 쪽과 가져오는 쪽 어디서든 `as`로 바꿀 수 있다. 손댈 수 없는 서드파티 모듈이라면 가져오는 쪽을 바꾸는 편이 낫고, 바꿀 이름이 많으면 `import * as Square`처럼 모듈 객체로 받아 네임스페이스처럼 쓰는 편이 깔끔하다.

## 위험
일반 스크립트로 쓰던 코드를 `type="module"`로 바꾸면 자동으로 엄격 모드가 적용되어 이전과 다르게 동작할 수 있다. 모듈로 옮긴 뒤에는 기존 동작을 다시 확인하기를 권한다.

## example

```js
// api/user.js : 이름 있는 내보내기와 기본 내보내기
const BASE = "/api/users";

export const PAGE_SIZE = 20;

export function userUrl(id) {
  return `${BASE}/${id}`;
}

export default async function fetchUser(id) {
  const res = await fetch(userUrl(id));
  if (!res.ok) throw new Error("사용자 조회 실패: " + res.status);
  return res.json();
}
```

```js
// views/profile.js : 가져오기, 이름 바꾸기, 모듈 객체, 동적 import
import fetchUser, { PAGE_SIZE as size, userUrl } from "../api/user.js";
import * as userApi from "../api/user.js";

export async function showProfile(id) {
  console.log(userUrl(id), size);
  console.log(userApi.PAGE_SIZE === size); // true
  return fetchUser(id);
}

export async function openChart(el) {
  // 차트 모듈은 버튼을 눌렀을 때만 불러온다
  const chart = await import("./chart.js"); // views/chart.js (이 예제에는 없음)
  chart.draw(el);
}
```

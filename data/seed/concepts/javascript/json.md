---
name: JSON.parse와 JSON.stringify
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Global_Objects/JSON
---

## summary

JSON은 데이터를 글자로 주고받기 위한 텍스트 형식이고, 내장 객체 `JSON`의 두 메서드가 JavaScript 값과 이 텍스트 사이를 오간다. `JSON.stringify`는 값을 JSON 텍스트로, `JSON.parse`는 JSON 텍스트를 값으로 바꾼다.

## body

## 핵심
- JSON으로 나타낼 수 있는 값은 객체, 배열, 문자열, 유한한 숫자, `true`·`false`, `null` 여섯 가지다.
- 객체 속성 이름과 문자열은 반드시 큰따옴표로 감싼다. 주석, 끝 쉼표, 작은따옴표는 JSON 문법에 없다.
- `JSON.stringify`는 객체 속성 값이 `undefined`·함수·심볼이면 그 속성을 빼고, 배열 안에서는 `null`로 바꾼다. `NaN`과 `Infinity`도 `null`이 된다.
- `Date`처럼 `toJSON` 메서드가 있는 값은 그 메서드의 결과로 직렬화된다. `Date`는 ISO 형식 문자열이 된다.
- `JSON.parse`는 문법이 틀린 텍스트를 받으면 `SyntaxError`를 던진다.
- `JSON` 자체는 생성자가 아니다. `Math`처럼 메서드만 모아 둔 객체라 `new`로 만들 수 없다.

## 주의
- 직렬화한 뒤 다시 파싱해도 원래 값으로 돌아오지 않는 경우가 있다. `Date`는 문자열로, `Map`·`Set`은 빈 객체로 남는다.
- `BigInt` 값은 기본적으로 직렬화할 수 없어 `TypeError`가 난다.

## summary-beginner

JSON은 데이터를 편지처럼 글자로 옮겨 적는 정해진 양식이에요. `JSON.stringify`는 객체를 양식에 맞춰 글자로 받아 적고, `JSON.parse`는 받은 글자를 읽어 다시 객체로 만들어요.

## summary-junior

`JSON.stringify(값, 대체자, 들여쓰기)`는 `toJSON`과 대체자를 거쳐 JSON 텍스트를 만들고, `JSON.parse(텍스트, 복원자)`는 텍스트를 값으로 만든 뒤 복원자로 속성마다 손볼 기회를 준다. 문법 오류는 `SyntaxError`로 알린다.

## summary-senior

JSON은 표현할 수 있는 타입을 일부러 적게 둔 교환 형식이라 언어와 시스템을 가리지 않는다. 그 대가로 날짜·큰 정수·컬렉션 같은 값은 양쪽이 변환 규칙을 미리 합의해야 하고, 이 합의가 API 계약의 일부가 된다.

## body-beginner

개념 카드 복습 계획을 서버에 저장한다고 해 볼게요. 화면에 있는 계획은 JavaScript 객체인데, 네트워크로는 글자만 보낼 수 있어요. 그래서 보내기 전에 `JSON.stringify`로 객체를 글자로 받아 적어요.

서버가 보내 준 답장도 글자로 와요. 이 글자를 `JSON.parse`로 읽으면 다시 객체가 되어서 `plan.conceptId`처럼 속성을 꺼내 쓸 수 있어요.

다만 이 양식에 적을 수 없는 것들이 있어요.
- 값이 정해지지 않은 `undefined` 속성이나 함수는 받아 적을 때 빠져요.
- 날짜(`Date`)는 `"2026-12-08T00:00:00.000Z"` 같은 글자로 바뀌고, 다시 읽어도 날짜가 아니라 글자로 남아요.
- 따옴표를 빼먹거나 마지막에 쉼표를 남긴 글자는 읽다가 오류가 나요.

## 용어
- JSON: 데이터를 글자로 적는 형식이에요. 이름은 JavaScript 객체 표기법의 영어 머리글자예요.
- 직렬화: 값을 보내거나 저장할 수 있게 글자로 바꾸는 일이에요.
- 파싱: 글자를 읽어 다시 값으로 만드는 일이에요.
- 속성: 객체 안의 `이름: 값` 한 쌍이에요.
- `SyntaxError`: 글자가 정해진 문법에 맞지 않을 때 나는 오류예요.

## 언제 보게 되나
`fetch`로 요청을 보낼 때 `body: JSON.stringify(데이터)`를 쓰는 코드, 응답을 `response.json()`으로 읽는 코드, 브라우저 저장소에 객체를 넣고 꺼낼 때 두 메서드를 짝으로 쓰는 코드에서 보게 돼요.

## body-junior

## 핵심
- `stringify`의 둘째 인자가 배열이면 그 이름의 속성만 남긴다. 비밀번호 같은 필드를 빼고 보낼 때 쓸 수 있다.
- 둘째 인자가 함수(대체자)면 `(key, value)`를 받아 돌려준 값으로 직렬화한다. `undefined`를 돌려주면 그 속성이 빠진다.
- 셋째 인자에 숫자나 문자열을 주면 들여쓰기한 보기 좋은 텍스트가 나온다. 로그·디버깅용이다.
- `parse`의 둘째 인자(복원자)는 파싱이 끝난 값을 속성마다 받아 바꿀 수 있다. 날짜 문자열을 `Date`로 되돌리는 데 쓴다.

## 순서
`JSON.stringify(plan, 대체자)`는 값마다 이렇게 처리한다.
1. 값에 `toJSON` 메서드가 있으면 먼저 부른다. `Date`는 여기서 문자열이 된다.
2. 대체자 함수가 있으면 그 결과를 넘긴다. 맨 처음 호출은 키가 빈 문자열이고 값이 전체 객체다.
3. 결과가 직렬화할 수 없는 값이면 객체 속성은 빼고 배열 칸은 `null`로 쓴다.

`JSON.parse(text, 복원자)`는 반대로 텍스트 전체를 먼저 값으로 만든 다음, 가장 안쪽 속성부터 바깥쪽으로 복원자를 부르고 마지막에 빈 키와 최상위 값으로 한 번 더 부른다. 그래서 `9007199254740993` 같은 큰 정수는 복원자에 닿기 전에 이미 가까운 다른 숫자로 바뀌어 있다. 큰 정수를 지키는 가장 확실한 방법은 서버가 그 필드를 문자열로 보내게 하는 것이다.

## 주의
- 서버가 오류 페이지(HTML)를 돌려주면 그 텍스트를 파싱하다 `SyntaxError`가 난다. 외부에서 온 텍스트를 파싱할 때는 `try...catch`로 감싸고 실패했을 때의 기본값을 정해 두기를 권한다.
- 순환 참조가 있는 객체를 직렬화하면 `TypeError`가 난다.

## body-senior

## 설계 의도
JSON은 JavaScript 리터럴 문법에서 출발했지만 타입과 문법을 일부러 좁혔다. 언어마다 다른 날짜·정수·함수 개념을 빼고 어느 시스템이든 해석할 수 있는 최소 공통분모만 남긴 것이다. 그래서 무엇을 어떤 모양으로 보낼지는 형식이 아니라 API 계약이 정한다.

## 대가
- 날짜: 문자열로만 오가므로 형식(ISO 8601 등)과 시간대를 계약에 적고, 받는 쪽에서 복원자나 별도 변환 함수로 바꾼다.
- 큰 정수: JavaScript 숫자는 2의 53제곱을 넘으면 정수를 정확히 나타내지 못한다. 그보다 큰 id를 JSON 숫자로 받으면 파싱 순간에 값이 바뀌므로, 이런 필드는 문자열로 주고받도록 서버와 맞춘다.
- `BigInt`·`Map`·클래스 인스턴스: 기본 직렬화가 없거나 정보가 사라진다. `toJSON`을 두거나 대체자·복원자 한 쌍으로 규칙을 정한다.

## 다른 선택지
- 깊은 복사가 목적이면 `JSON.parse(JSON.stringify(x))` 대신 `structuredClone(x)`를 쓰면 `Date`·`Map`·`Set`을 유지한다.
- 사람이 손으로 고치는 설정 파일처럼 주석이 필요한 곳은 JSON이 아닌 다른 형식을 고르는 편이 낫다.

## example

```js
// 1) 회원가입 요청: 배열 대체자로 보낼 필드만 남긴다
const form = { email: "a@example.com", password: "pw1234!", nickname: "러너" };
console.log(JSON.stringify(form, ["email", "nickname"])); // {"email":"a@example.com","nickname":"러너"}

// 2) 빠지거나 바뀌는 값
const draft = { title: "클로저", memo: undefined, onSave() {}, score: NaN, tags: ["js", undefined] };
console.log(JSON.stringify(draft)); // {"title":"클로저","score":null,"tags":["js",null]}

// 3) Date는 문자열이 되고, 다시 읽어도 문자열이다
const plan = { conceptId: 12, nextReviewAt: new Date("2026-12-08T00:00:00Z") };
const text = JSON.stringify(plan);
console.log(text); // {"conceptId":12,"nextReviewAt":"2026-12-08T00:00:00.000Z"}
console.log(typeof JSON.parse(text).nextReviewAt); // string

// 복원자로 날짜 필드만 Date로 되돌린다
const revived = JSON.parse(text, (key, value) => (key === "nextReviewAt" ? new Date(value) : value));
console.log(revived.nextReviewAt instanceof Date, revived.nextReviewAt.getUTCDate()); // true 8

// 4) 들여쓰기 (디버깅용)
console.log(JSON.stringify({ level: "JUNIOR", ok: true }, null, 2));
// {
//   "level": "JUNIOR",
//   "ok": true
// }

// 5) 외부 텍스트 파싱은 실패를 대비한다
function parseOr(raw, fallback) {
  try {
    return JSON.parse(raw);
  } catch (e) {
    console.log(e.name); // SyntaxError
    return fallback;
  }
}
console.log(parseOr('{"quizCount":3}', {})); // { quizCount: 3 }
console.log(parseOr("{quizCount: 3,}", {})); // {} : 따옴표 없는 키·끝 쉼표
console.log(parseOr("<html>502</html>", {})); // {} : 오류 페이지

// 6) 큰 정수와 BigInt
console.log(JSON.parse("9007199254740993")); // 9007199254740992 : 정밀도 손실
try {
  JSON.stringify({ id: 1n });
} catch (e) {
  console.log(e.name); // TypeError
}
```

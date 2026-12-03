---
name: JSON.parse와 JSON.stringify
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Global_Objects/JSON
---

## summary

`JSON.stringify`는 JavaScript 값을 JSON 문자열로, `JSON.parse`는 JSON 문자열을 다시 JavaScript 값으로 바꾼다. 서버와 데이터를 주고받거나 브라우저 저장소에 객체를 넣고 꺼낼 때 쓴다.

## body

## 핵심
- `JSON`은 생성자가 아니라 정적 메서드만 가진 객체다(`Math`와 같다). `new JSON()`이나 `JSON()`처럼 쓸 수 없다.
- JSON은 객체·배열·숫자·문자열·불리언·`null`을 직렬화하는 문법이다. JavaScript 문법을 바탕으로 했지만 JavaScript 문법 대부분은 JSON이 아니다.
- `JSON.stringify(value, replacer)`는 값을 JSON 문자열로 만든다. replacer 함수로 특정 속성의 값을 바꾸거나 일부 속성만 넣을 수 있다.
- `JSON.parse(text, reviver)`는 JSON 문자열을 값으로 바꾼다. reviver 함수로 만들어진 값과 그 속성을 바꿀 수 있다.

## 주의
- JSON의 속성 이름은 큰따옴표 문자열이어야 하고, 끝 쉼표·작은따옴표 문자열·주석은 쓸 수 없다. 객체 리터럴처럼 쓴 텍스트를 parse에 넘기지 않는다.
- JSON에는 `undefined`가 없고 `NaN`·`Infinity`도 지원하지 않는다. 숫자의 앞자리 0, 소수점 뒤에 숫자가 없는 형태도 허용하지 않는다.
- JavaScript 숫자는 정밀도가 정해진 부동소수점이라, 아주 큰 JSON 숫자는 parse할 때 가장 가까운 값으로 반올림된다. 이런 값은 문자열로 주고받기를 권한다.
- BigInt 같은 타입을 어떻게 직렬화할지는 그 타입에 `toJSON` 메서드를 두거나 stringify의 replacer로 정한다.

## summary-beginner

JSON은 데이터를 글자로 적어 주고받는 약속된 형식이에요. `JSON.stringify`는 객체를 글자로 포장하고, `JSON.parse`는 받은 글자를 다시 객체로 풀어 줘요.

## summary-junior

`JSON.stringify(value, replacer)`는 값을 JSON 텍스트로, `JSON.parse(text, reviver)`는 JSON 텍스트를 값으로 바꾼다. JSON은 큰따옴표 키만 허용하고 `undefined`·주석·`NaN`을 지원하지 않는다.

## summary-senior

JSON은 JavaScript 문법을 바탕으로 하되 표현할 수 있는 타입을 좁혀 다른 시스템과 주고받기 쉽게 한 통신 형식이다. 대신 BigInt나 고정밀 숫자는 그대로 오가지 못해 받는 시스템에 맞는 변환 규칙을 직접 정해야 한다.

## body-beginner

택배로 물건을 보낸다고 생각해 보세요. 물건(객체)은 그대로 보낼 수 없어서 상자(글자)에 포장해 보내고, 받는 사람이 상자를 풀어 다시 꺼내요. `JSON.stringify`가 포장, `JSON.parse`가 풀기예요.

상자에 넣을 수 있는 물건은 정해져 있어요. 객체, 배열, 숫자, 문자열, `true`·`false`, `null`이에요. `undefined`는 넣을 수 없고, 이름표(속성 이름)는 꼭 큰따옴표로 써야 해요. 그래서 JavaScript 코드에서 쓰던 `{ name: 'a' }` 모양을 그대로 JSON이라고 할 수는 없어요.

## 용어
- JSON: 데이터를 글자로 적는 형식 (JavaScript Object Notation)
- 직렬화: 값을 보내거나 저장할 수 있게 글자로 바꾸는 일
- 파싱: 글자를 읽어 다시 값으로 바꾸는 일
- 속성 이름: 객체에서 `name: "민지"`의 `name` 같은 이름표
- `undefined`: 아직 값이 정해지지 않았다는 뜻의 값

## 언제 보게 되나
서버에 요청 본문을 보내기 전에 `JSON.stringify`를 부르는 코드, 그리고 localStorage에 객체를 넣고 꺼낼 때 stringify와 parse를 짝으로 쓰는 코드(Web Storage 카드 참고)에서 보게 돼요.

## body-junior

## 핵심
- stringify와 parse는 짝이다. 보내는 쪽에서 stringify한 문자열을 받는 쪽이 parse해 값으로 되돌린다.
- 외부에서 온 텍스트는 JSON 문법에 맞지 않을 수 있다. 예제의 `safeParse`처럼 parse를 try...catch로 감싸 두고, 실패하면 기본값을 쓰기를 권한다.
- 직렬화 방법을 바꿀 때는 replacer(stringify 둘째 인자)나 값의 `toJSON` 메서드를, 해석 결과를 바꿀 때는 reviver(parse 둘째 인자)를 쓴다.

## 순서
1. 보낼 값을 `JSON.stringify(data, replacer)`로 문자열로 만든다. 예제에서는 replacer가 BigInt 값을 문자열로 바꾼다.
2. 그 문자열을 요청 본문이나 저장소로 보낸다.
3. 받는 쪽은 `JSON.parse(str, reviver)`를 부른다. 텍스트가 먼저 값으로 해석되고, 그다음 reviver가 속성마다 (key, value)를 받는다.
4. reviver가 문자열로 온 `gross_gdp`를 `BigInt`로 되돌린다.

3번에서 reviver가 받는 값은 이미 해석이 끝난 값이다. 그래서 큰 숫자를 JSON 숫자로 받으면 reviver에 도착하기 전에 정밀도가 사라진다. 원문이 필요하면 reviver의 셋째 인자 `context.source`로 다시 해석한다.

## 주의
- 작은따옴표나 끝 쉼표가 들어간 텍스트는 JSON이 아니다.
- `JSON.parse("12345678901234567890")`은 `12345678901234568000`을 돌려준다.

## body-senior

## 설계 의도
JSON은 다른 시스템과 주고받는 통신 형식이다. 그래서 고정밀 숫자를 어떻게 보낼지는 JavaScript 쪽 사정보다 받는 시스템의 능력으로 정한다.

## 다른 선택지
- JSON 문자열로 보내기: 받는 쪽이 고정밀 숫자를 지원하지 않으면 숫자를 문자열로 직렬화하고 받는 쪽에서 문자열로 다룬다. 오래된 JavaScript에서는 이 방법뿐이다.
- JSON 숫자로 보내기: 받는 쪽이 Python 정수처럼 고정밀 숫자를 지원하면 `JSON.rawJSON()`으로 JSON 원문을 직접 지정해, 정밀도를 잃는 number 변환 없이 숫자로 보낸다.
- 사람이 직접 고치는 설정 파일이라면 JSON 대신 JSON5나 YAML을 쓸 수 있다.

## 위험
- 같은 텍스트라도 JavaScript 객체 리터럴로 읽을 때와 JSON으로 읽을 때 다른 값이 될 수 있다. 소스에 붙여 넣은 객체 리터럴과 parse 결과가 같다고 가정하지 않는다.
- 숫자를 stringify에 넘기려고 replacer나 `toJSON`에서 number로 바꾸는 순간 이미 정밀도를 잃는다. 반대로 문자열을 넘기면 JSON 숫자가 아니라 문자열로 직렬화된다.

## example

```js
const user = { id: 1, name: "민지", tags: ["vue", "spring"] };

// 객체 → JSON 문자열 (요청 본문·localStorage에 넣을 때)
const text = JSON.stringify(user);
console.log(text); // {"id":1,"name":"민지","tags":["vue","spring"]}

// JSON 문자열 → 객체
const restored = JSON.parse(text);
console.log(restored.tags[0]); // vue

// 외부에서 온 텍스트는 문법이 틀릴 수 있다
function safeParse(raw, fallback) {
  try {
    return JSON.parse(raw);
  } catch (e) {
    console.error("JSON 형식 오류:", e.message);
    return fallback;
  }
}
console.log(safeParse('{"ok": true}', null)); // { ok: true }
console.log(safeParse("{'ok': true,}", null)); // null : 작은따옴표·끝 쉼표

// 큰 숫자: JSON 숫자로 받으면 parse할 때 반올림된다
console.log(JSON.parse("12345678901234567890")); // 12345678901234568000

// 그래서 문자열로 보내고, 받는 쪽에서 BigInt로 되돌린다
const data = { gross_gdp: 12345678901234567890n };
const str = JSON.stringify(data, (key, value) =>
  key === "gross_gdp" ? value.toString() : value,
);
console.log(str); // {"gross_gdp":"12345678901234567890"}

const parsed = JSON.parse(str, (key, value) =>
  key === "gross_gdp" ? BigInt(value) : value,
);
console.log(parsed.gross_gdp); // 12345678901234567890n
```

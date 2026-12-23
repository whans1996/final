---
name: 기본 타입과 타입 추론
category: typescript
difficulty: BEGINNER
reference: https://www.typescriptlang.org/docs/handbook/2/everyday-types.html
---

## summary

TypeScript의 기본 타입(`string`·`number`·`boolean`·배열)과 유니언을 쓰는 법, 그리고 표기하지 않아도 초깃값과 호출 위치에서 타입을 알아내는 타입 추론을 다룬다.

## body

## 핵심
- 원시 타입은 소문자 `string`·`number`·`boolean`을 쓴다. `number` 하나가 모든 숫자를 덮고 `int`·`float`은 없다.
- 배열은 `number[]`와 `Array<number>` 두 표기가 같다. `[number]`는 배열이 아니라 튜플이다.
- 타입 표기는 이름 뒤에 `: 타입`으로 붙인다. 초깃값이 있으면 `let msg = "hi"`처럼 표기 없이도 `string`으로 추론된다.
- 함수는 매개변수마다 타입을 적고, 반환 타입은 보통 추론된다. `names.forEach(s => ...)`처럼 호출 위치에서 매개변수 타입이 정해지기도 한다 (문맥적 타입).
- 유니언 `number | string`은 둘 중 하나를 받고, `"left" | "right"` 같은 리터럴 유니언은 정해진 값만 받는다.

## 주의
- 대문자 `String`·`Number`·`Boolean`은 거의 쓰지 않는 내장 타입을 가리킨다. AI 코드에서 보이면 소문자로 바꾼다.
- 유니언 값에는 모든 멤버에 유효한 연산만 쓸 수 있다. `string | number`에 `toUpperCase()`를 바로 부르면 오류다.
- 추론할 타입이 없는 자리는 `any`가 되어 타입 검사가 꺼진다. `noImplicitAny`가 이를 오류로 알린다.

## summary-beginner

타입은 변수에 붙이는 "여기엔 글자만", "여기엔 숫자만" 같은 이름표예요. 이름표를 직접 안 붙여도 처음 넣은 값을 보고 TypeScript가 알아서 붙여 줘요.

## summary-junior

`let age: number`처럼 이름 뒤에 타입을 적고, 초깃값·콜백 호출 위치에서 타입을 추론한다. `number[]`·`string | number`·리터럴 유니언으로 값의 범위를 정한다.

## summary-senior

표기는 함수 매개변수 같은 경계에 두고 나머지는 추론에 맡겨 표기량을 줄인다. 대신 추론이 실패한 자리는 조용히 `any`가 되어 검사에서 빠지는 대가가 있다.

## body-beginner

타입은 서랍에 붙인 이름표 같아요. '양말' 서랍에 컵을 넣으려 하면 바로 알아차리듯이, TypeScript는 글자만 넣기로 한 변수에 숫자를 넣으려 하면 코드를 실행하기 전에 알려 줘요. 이름표를 일일이 붙이지 않아도 처음 넣은 값을 보고 TypeScript가 알아서 붙여 주는데, 이것을 타입 추론이라고 해요.

## 용어
- 타입: 값의 종류예요. 글자는 `string`, 숫자는 `number`, 참·거짓은 `boolean`이에요.
- 타입 표기: `let age: number`처럼 이름 뒤에 콜론과 타입을 적는 거예요.
- 타입 추론: `let age = 20`처럼 표기가 없어도 값에서 `number`를 알아내는 거예요.
- 배열 타입: `string[]`는 글자들이 담긴 배열이에요.
- 유니언: `number | string`은 '숫자 또는 글자'라는 뜻이에요.

## 언제 보나요
AI가 만든 `.ts` 파일에서 `function find(id: number)`처럼 매개변수 뒤에 붙은 `: number`를 가장 먼저 보게 돼요. 정수와 실수를 나누는 타입은 따로 없고 `number` 하나로 써요.

## body-junior

## 핵심
- 원시 타입은 소문자 `string`·`number`·`boolean`이다. 대문자 `String`·`Number`는 거의 쓰지 않는 내장 타입이다.
- 배열은 `number[]`와 `Array<number>`가 같은 타입이다.
- `const`로 선언한 문자열은 리터럴 타입(`"Hello"`)이 되고, `let` 문자열은 `string`이 된다.

## 순서
1. 변수는 선언할 때 초깃값에서 타입이 정해진다 (`let msg = "hi"` → `string`).
2. 함수를 호출하면 매개변수 표기로 인자를 검사한다. `greet(name: string)`에 `greet(42)`는 오류이고, 표기가 없어도 인자 개수는 검사한다.
3. 반환 타입은 `return` 문에서 추론되고, 값을 돌려주는 `async` 함수는 `Promise<number>`처럼 된다.
4. 콜백은 호출하는 쪽이 매개변수 타입을 정해 준다. `names.forEach(s => ...)`에서 `s`는 `string`이다.

타입이 선언 지점에서 먼저 정해지므로, 그 뒤의 사용을 모두 그 타입에 맞춰 검사할 수 있다.

## 주의
- `string | number` 값에 `id.toUpperCase()`는 오류다. `typeof id === "string"`으로 좁힌 뒤 쓴다. `number[] | string`의 `slice`처럼 모든 멤버에 있는 메서드는 좁히지 않아도 된다.
- 객체 타입에서 타입을 적지 않은 속성은 `any`가 된다.

## body-senior

## 설계 의도
표기는 이름 뒤에 붙이고, 초깃값이나 호출 위치로 알 수 있는 타입은 추론에 맡긴다. 그래서 생각보다 적은 표기로 검사가 동작한다. 반환 타입은 대개 추론되지만, 문서 역할을 하거나 실수로 반환 타입이 바뀌는 것을 막으려고 명시하기도 한다.

## 다른 선택지
고정된 값 집합은 리터럴 유니언(`"left" | "right" | "center"`)으로 표현할 수 있다. enum도 있지만 타입만이 아니라 언어와 런타임에 값을 더하는 기능이라, 문서는 존재를 알되 조심해서 쓰라고 한다.

## 위험
추론할 타입이 없는 자리는 `any`로 떨어져 검사가 꺼진다. 또 객체 속성은 넓혀서 추론된다. `const req = { method: "GET" }`의 `req.method`는 `"GET"`이 아니라 `string`이라서, `"GET" | "POST"`를 받는 함수에 넘기면 오류가 난다. `const`로 선언했다고 속성까지 리터럴 타입이 되지는 않는다는 점을 기억한다.

## example

```ts
// 초깃값에서 추론: userName은 string, count는 number
let userName = "Alice";
let count = 0;

// 배열 두 가지 표기는 같은 타입
const scores: number[] = [90, 85];
const tags: Array<string> = ["ts", "js"];

// 매개변수는 표기, 반환 타입은 명시 (생략해도 string으로 추론된다)
function greet(person: string, times: number): string {
  return `${person}님 안녕하세요 `.repeat(times);
}
// greet(42, 1); // 이렇게 쓰면 오류: number는 string 매개변수에 넣을 수 없다

// 문맥적 타입: s는 string으로 정해진다
tags.forEach((s) => console.log(s.toUpperCase()));

// 유니언: 모든 멤버에 있는 연산만 바로 쓸 수 있다
function printId(id: number | string) {
  // console.log(id.toUpperCase()); // 오류: number에는 toUpperCase가 없다
  if (typeof id === "string") {
    console.log(id.toUpperCase());
  } else {
    console.log(id.toFixed(0));
  }
}

// 리터럴 유니언: 정해진 값만 허용
type Align = "left" | "right" | "center";
function align(text: string, a: Align): string {
  return `${a}:${text}`;
}
align("제목", "center");
// align("제목", "centre"); // 오류: "centre"는 Align이 아니다

// const 문자열은 리터럴 타입, let 문자열은 string
const fixed = "Hello"; // 타입 "Hello"
let changeable = "Hello"; // 타입 string
changeable = "Bye";

count = scores.length;
console.log(greet(userName, count), fixed, changeable);
printId(101);
```

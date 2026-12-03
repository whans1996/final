---
name: 함수 타입 (매개변수·반환·선택 인자)
category: typescript
difficulty: BEGINNER
reference: https://www.typescriptlang.org/docs/handbook/2/functions.html
---

## summary

TypeScript는 함수의 매개변수와 반환값에 타입을 붙이고, `(a: string) => void` 같은 함수 타입 표현식으로 콜백의 모양을 적는다. 선택·기본·나머지 매개변수와 오버로드로 여러 방식의 호출을 표현한다.

## body

## 핵심
- 함수 타입 표현식 `(a: string) => void`는 "string 매개변수 `a` 하나를 받고 반환값이 없는 함수"라는 뜻이다. `type GreetFunction = (a: string) => void`처럼 이름을 붙여 쓸 수 있다.
- `x?: number`는 선택 매개변수이고 타입은 `number | undefined`가 된다. `x = 10`처럼 기본값을 주면 함수 안에서 `x`는 `number`다.
- 나머지 매개변수 `...m: number[]`는 다른 매개변수 뒤에 오고, 타입은 `T[]`·`Array<T>`·튜플 형태로 적는다.
- `void`는 값을 돌려주지 않는 함수의 반환 타입이다. `return`이 없으면 반환 타입이 `void`로 추론된다.
- 오버로드는 시그니처 여러 개 아래에 호환되는 구현 하나를 두는 방식이다.

## 주의
- 함수 타입에서 매개변수 이름은 생략할 수 없다. `(string) => void`는 이름이 `string`이고 타입이 `any`인 매개변수로 읽힌다.
- 콜백 타입에는 그 인자 없이 호출할 생각이 있을 때만 선택 매개변수를 쓴다. `index?`로 적으면 "콜백이 인자 하나로 불릴 수도 있다"는 뜻이 된다.
- 유니언 매개변수로 표현할 수 있으면 오버로드 대신 유니언을 쓰라고 문서가 권한다.

## summary-beginner

함수 타입은 "이 함수는 글자 하나를 받고 아무것도 돌려주지 않아요"처럼 함수의 사용 설명서를 적는 거예요. 잘못된 값을 넣으면 실행 전에 TypeScript가 알려 줘요.

## summary-junior

매개변수에 `name: string`, 반환에 `: void`처럼 타입을 붙이고, 콜백은 `(a: string) => void` 함수 타입 표현식으로 적는다. `x?`·`x = 10`·`...rest: T[]`와 오버로드 시그니처로 여러 호출 방식을 표현한다.

## summary-senior

오버로드는 호출 방식별 반환 타입을 정확히 주지만 구현 시그니처가 밖에서 안 보이고 유니언 인자를 받지 못한다. 그래서 문서는 가능하면 유니언 매개변수를 권한다.

## body-beginner

함수 타입은 가전제품 사용 설명서와 비슷해요. "220V 전원을 꽂으면 바람이 나와요"처럼, `(a: string) => void`는 "글자 하나를 넣으면 돌려주는 값 없이 일을 해요"라는 설명이에요. 설명서와 다른 값을 넣으면 TypeScript가 코드를 실행하기 전에 빨간 줄로 알려 줘요. 매개변수 이름 뒤에 `?`를 붙이면 "안 넣어도 돼요"라는 뜻이고, `times = 2`처럼 쓰면 안 넣었을 때 2를 써요. `...numbers: number[]`처럼 점 세 개를 붙이면 숫자를 몇 개든 받을 수 있어요.

## 용어
- 매개변수: 함수가 받는 값에 붙인 이름이에요.
- 반환값: 함수가 일을 마치고 돌려주는 값이에요.
- 콜백: 다른 함수에 넘겨서 나중에 불리게 하는 함수예요.
- void: "돌려주는 값이 없어요"를 뜻하는 반환 타입이에요.
- 오버로드: 같은 함수를 여러 방식으로 부를 수 있게 사용법을 여러 개 적는 거예요.

## 언제 보나요
AI가 만든 코드에서 `onClick: (e: MouseEvent) => void` 같은 props 타입이나 `function f(x?: number)` 같은 선언을 보면 함수 타입이에요.

## body-junior

## 핵심
- 콜백 매개변수: `function greeter(fn: (a: string) => void)`처럼 받는 함수의 모양을 적는다. 이름이 필요하면 `type GreetFunction`으로 뺀다.
- 기본값: `function f(x = 10)`에서 `undefined`로 넘어온 인자는 `10`으로 바뀌므로 함수 안에서 `x`는 `number`다.
- 나머지 매개변수에 타입을 안 적으면 `any`가 아니라 `any[]`로 본다. 반대로 `Math.atan2(...args)`처럼 배열을 펼쳐 넘길 수도 있다.
- 매개변수 구조 분해는 `function sum({ a, b }: { a: number; b: number })`처럼 타입을 구조 분해 뒤에 적는다.

## 오버로드를 읽는 순서
1. 위쪽 시그니처들(`makeDate(timestamp: number): Date`, `makeDate(m, d, y): Date`)이 밖에서 부를 수 있는 사용법이다.
2. 마지막 구현 시그니처는 밖에서 보이지 않고 직접 호출할 수 없다. 그래서 시그니처는 구현 위에 두 개 이상 둔다.
3. 구현 시그니처는 모든 오버로드와 호환되어야 한다.

## 주의
- `() => void` 타입 자리에 값을 돌려주는 함수를 넘겨도 오류가 아니고 반환값은 무시된다. `forEach((el) => dst.push(el))`가 되는 이유다.
- 반대로 `function f(): void`처럼 리터럴 함수 정의에 직접 `void`를 적으면 값을 돌려주면 안 된다.

## body-senior

## 설계 의도
함수 타입 표현식은 화살표 함수와 모양을 맞춰, 값과 타입을 같은 문법 감각으로 읽게 했다. 문맥상 `void` 반환 타입이 반환값을 막지 않는 것도 의도된 동작이다. `Array.prototype.push`는 숫자를 돌려주지만 `forEach` 콜백에 그대로 넘길 수 있어야 하기 때문이다.

## 다른 선택지
- 오버로드와 유니언 매개변수: 오버로드는 호출 방식별 반환 타입을 나누지만, `string | any[]` 값을 넘기면 어느 오버로드에도 맞지 않는다. 문서는 가능하면 유니언을 권한다.
- 속성이 있는 호출 가능 값은 함수 타입 표현식으로 못 적으니 객체 타입 안에 호출 시그니처 `(someArg: number): boolean`을 쓴다.
- 임의의 함수를 받기만 하고 호출하지 않으면 `Function`보다 `() => void`가 안전하다. `Function` 값 호출은 `any`를 돌려준다.

## 위험
- 콜백 타입에 `index?: number`처럼 선택 매개변수를 두면, 구현 쪽은 그 인자가 없을 수 있다고 처리해야 해 불필요한 검사가 생긴다.
- 매개변수 이름을 빠뜨린 `(string) => void`는 `any` 매개변수로 통과해 타입 검사가 사라진다.

## example

```ts
// Adapted from https://www.typescriptlang.org/docs/handbook/2/functions.html (CC BY 4.0)

// 1) 함수 타입 표현식: 매개변수 이름이 꼭 필요하다
type GreetFunction = (a: string) => void;

function greeter(fn: GreetFunction) {
  fn("Hello, World");
}
greeter((s) => console.log(s));

// 2) 선택 매개변수와 기본값
function formatPrice(price: number, currency?: string) {
  // currency는 string | undefined
  return `${price}${currency ?? "원"}`;
}
function repeat(text: string, times = 2) {
  // 기본값 덕분에 times는 number
  return text.repeat(times);
}

// 3) 나머지 매개변수와 펼쳐 넘기기
function multiply(n: number, ...m: number[]) {
  return m.map((x) => n * x);
}
const args = [8, 5] as const;
const angle = Math.atan2(...args);

// 4) void 반환: 문맥상 void 콜백은 값을 돌려줘도 무시된다
function logAll(items: string[]): void {
  items.forEach((item) => console.log(item));
}
const src = [1, 2, 3];
const dst = [0];
src.forEach((el) => dst.push(el));

// 5) 오버로드: 시그니처 두 개 + 밖에서 보이지 않는 구현 하나
function makeDate(timestamp: number): Date;
function makeDate(m: number, d: number, y: number): Date;
function makeDate(mOrTimestamp: number, d?: number, y?: number): Date {
  if (d !== undefined && y !== undefined) {
    return new Date(y, mOrTimestamp, d);
  }
  return new Date(mOrTimestamp);
}
const d1 = makeDate(12345678);
const d2 = makeDate(5, 5, 5);
// makeDate(1, 3); // 이렇게 쓰면 오류: 인자 2개를 받는 오버로드가 없다

// 유니언 매개변수로 충분하면 오버로드 대신 쓴다
function len(x: any[] | string) {
  return x.length;
}

console.log(formatPrice(1000), repeat("ab"), multiply(10, 1, 2), angle, d1, d2, len("hi"));
logAll(["a", "b"]);
```

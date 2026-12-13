---
name: any·unknown·never
category: typescript
difficulty: JUNIOR
reference: https://www.typescriptlang.org/docs/handbook/2/functions.html
prereq: 타입 좁히기와 판별 유니언
---

## summary

`unknown`은 `any`처럼 어떤 값이든 나타내지만 그 값으로 아무것도 할 수 없게 해 더 안전하고, `never`는 예외를 던지거나 프로그램을 끝내는 함수, 또는 유니언에 남은 타입이 없는 상태를 나타낸다.

## body

## 핵심
- `any`: 매개변수 타입을 적지 않으면 암묵적으로 `any`가 된다. `firstElement(arr: any[])`처럼 쓰면 반환 타입도 `any`라, 배열 요소의 타입을 돌려주는 편보다 못하다.
- `unknown`: `any`처럼 어떤 값이든 담을 수 있지만, 좁히기 전에는 그 값으로 아무것도 할 수 없다.
- `never`: 항상 예외를 던지는 함수처럼 정상적으로 반환하지 않는 함수의 반환 타입이다. 좁히기로 유니언에 남은 타입이 없을 때도 나타난다.
- `void`는 반환값이 없는 함수의 추론된 반환 타입이고, TypeScript에서 `undefined`와 다른 타입이다.

## 주의
- 파싱 결과처럼 타입을 알 수 없는 값은 `safeParse(s: string): unknown`처럼 `unknown`으로 돌려주는 편이 `any`보다 안전하다.
- AI 코드에서 `unknown` 값을 `as any`로 바꿔 쓴 곳이 보이면, 값을 먼저 확인하는 코드로 고쳐 보자.
- 전역 `Function` 타입은 호출 결과가 `any`라 피하는 것이 좋다. 함수를 받기만 한다면 `() => void`가 더 안전하다.

## summary-beginner

`unknown`은 무엇이든 담기지만 확인하기 전엔 꺼내 쓸 수 없는 상자, `never`는 절대 값이 나오지 않는 자리라고 생각하면 쉬워요. 그래서 `unknown`은 `any`보다 안전해요.

## summary-junior

`any`는 모든 연산을 허용하고, `unknown`은 `typeof` 등으로 좁혀야 쓸 수 있으며, `never`는 `throw`만 하는 함수의 반환 타입이나 좁히기로 남은 경우가 없을 때의 타입이다.

## summary-senior

`unknown`은 `any`처럼 무엇이든 받으면서 사용 지점에 확인을 강제해, 검사가 꺼지는 범위를 경계 안에 가둔다. `never`는 '도달할 수 없음'을 타입으로 표현한다.

## body-beginner

세 타입은 택배를 받는 태도에 비유해 볼 수 있어요. `any`는 상자를 열어 보지 않고 바로 쓰는 태도, `unknown`은 열어서 확인한 뒤 쓰는 태도에 가깝다고 생각하면 쉬워요. `never`는 '이 주소로는 택배가 오지 않는다'는 표시쯤으로 떠올리면 돼요.

## 용어
- `any`: 매개변수 타입을 적지 않으면 저절로 붙는 타입이에요. `unknown`보다 덜 안전해요.
- `unknown`: 무엇이든 담을 수 있지만, 확인하기 전에는 쓸 수 없는 타입이에요.
- `never`: 값이 있을 수 없는 자리의 타입이에요. 항상 에러를 던지는 함수가 대표적이에요.
- `void`: 돌려주는 값이 없는 함수의 반환 타입이에요.

## 언제 보나요
AI가 만든 코드에서 `data: any`, `function parse(s: string): unknown`, `function fail(msg: string): never` 같은 표기가 보이면 각 타입이 무엇을 뜻하는지 떠올려 보세요. `fail`처럼 `never`를 돌려주는 함수는 예외를 던지거나 프로그램을 끝내요.

## body-junior

## 핵심
- `f1(a: any)`와 `f2(a: unknown)`은 둘 다 어떤 값이든 받지만, `unknown`인 `a`로는 아무 연산도 할 수 없다.
- `unknown`을 돌려주는 함수(`safeParse(s: string): unknown`)는 호출한 쪽이 값을 확인하게 만든다.
- `never`를 반환하는 `fail(msg)`는 항상 `throw`한다.
- 특수 타입 `object`는 원시 타입(`string`·`number`·`null` 등)이 아닌 모든 값을 가리킨다. 빈 객체 타입 `{}`와도, 전역 `Object`와도 다르며 `Object`는 쓸 일이 거의 없다.

## 순서
1. `safeParse(s: string): unknown`처럼 `unknown`을 돌려주는 함수를 호출한다.
2. 돌려받은 값으로는 확인하기 전에 아무 연산도 할 수 없다.
3. `string | number`를 둘 다 처리한 뒤의 마지막 `else`처럼 남은 경우가 없으면 값의 타입은 `never`가 된다.

확인을 먼저 하게 만드는 것이 `unknown`의 목적이라, 검사 없이 연산부터 쓰는 순서는 컴파일 단계에서 막힌다.

## 주의
- `void`와 `undefined`는 다른 타입으로 취급된다.
- 콜백을 `Function` 타입으로 받으면 호출 결과가 `any`가 된다. 호출 없이 받기만 하면 `() => void`를 쓴다.

## body-senior

## 설계 의도
`any`와 `unknown`은 둘 다 무엇이든 받는 타입이지만, `any`는 검사를 끄고 `unknown`은 검사를 사용 지점으로 미룬다. 그래서 `unknown`은 아무 값이나 받는 함수 타입을 표현할 때 쓸모가 있다.

## 다른 선택지
- 함수 값을 받을 때 전역 `Function`은 호출 결과가 `any`라 타입이 없다. 받기만 한다면 `() => void`가 더 안전하다.
- 반환값이 없는 함수는 `void`, 정상적으로 끝나지 않는 함수는 `never`로 구분한다.

## 위험
`firstElement2<Type extends any[]>(arr: Type)`처럼 쓰면 `arr[0]`을 제약 타입으로 풀어 추론된 반환 타입이 `any`가 되므로, 반환 타입이 `Type`으로 추론되는 `firstElement1` 방식이 낫다. `never`가 예상하지 못한 곳에 나타나면 좁히기 과정에서 모든 경우가 이미 제거됐다는 뜻이므로 분기 조건을 다시 본다.

## example

```ts
// any: 무엇이든 허용 → 없는 메서드 호출도 검사하지 않는다
function f1(a: any) {
  a.b(); // 통과
}

// unknown: 무엇이든 받지만, 좁히기 전에는 아무것도 못 한다
function f2(a: unknown) {
  // a.b(); // 이렇게 쓰면 오류: 'a'는 unknown 타입이다
  if (typeof a === "string") {
    console.log(a.toUpperCase());
  }
}

// 외부 입력을 unknown으로 돌려주면 호출하는 쪽이 확인하게 된다
function safeParse(s: string): unknown {
  return JSON.parse(s);
}

interface User {
  id: number;
  name: string;
}

// 속성이 있는지만 보면 {"id":"x","name":null}도 통과하므로 각 속성의 타입까지 확인한다
function isUser(v: unknown): v is User {
  if (typeof v !== "object" || v === null) return false;
  return "id" in v && typeof v.id === "number" && "name" in v && typeof v.name === "string";
}

const data = safeParse('{"id":1,"name":"민지"}');
if (isUser(data)) {
  console.log(data.name);
}

// never: 정상적으로 끝나지 않는 함수의 반환 타입
function fail(msg: string): never {
  throw new Error(msg);
}

// never: 좁히기로 남은 경우가 없을 때
function show(x: string | number) {
  if (typeof x === "string") {
    return x.length;
  } else if (typeof x === "number") {
    return x.toFixed(1);
  } else {
    return fail(`예상 못 한 값: ${x}`); // 여기서 x는 never
  }
}

// void: 반환값이 없는 함수. 함수를 받기만 할 때는 Function 대신 () => void
function runLater(cb: () => void): void {
  setTimeout(cb, 0);
}

f1({ b: () => {} });
f2("ts");
runLater(() => console.log(show("abc")));
```

---
name: any·unknown·never
category: typescript
difficulty: JUNIOR
reference: https://www.typescriptlang.org/docs/handbook/2/functions.html
---

## summary

`any`는 어떤 연산이든 허용하고, `unknown`은 무엇이든 받지만 좁히기 전에는 쓸 수 없게 하며, `never`는 정상적으로 끝나지 않는 함수나 남은 경우가 없는 상태를 나타낸다.

## body

## 핵심
- `any`: 어떤 연산이든 허용한다. 매개변수가 `any`면 없는 메서드를 호출해도 오류가 나지 않는다.
- `unknown`: `any`처럼 어떤 값이든 담을 수 있지만, 좁히기 전에는 그 값으로 아무것도 할 수 없다.
- `never`: 항상 예외를 던지는 함수처럼 정상적으로 반환하지 않는 함수의 반환 타입이다. 좁히기로 유니언에 남은 타입이 없을 때도 나타난다.
- `void`는 반환값이 없는 함수의 추론된 반환 타입이고, TypeScript에서 `undefined`와 다른 타입이다.

## 주의
- 외부에서 들어온 값을 `any`로 두면 그 값을 쓰는 코드의 실수가 드러나지 않는다. `unknown`으로 받아 확인한 뒤 쓴다.
- AI 코드가 `unknown` 오류를 `as any`로 덮으면 확인 단계가 통째로 사라진다.
- 전역 `Function` 타입은 호출 결과가 `any`라 피하는 것이 좋다. 함수를 받기만 한다면 `() => void`가 더 안전하다.

## summary-beginner

`any`는 "아무거나 괜찮아, 검사 안 할게", `unknown`은 "뭐가 들었는지 모르니 확인하고 써", `never`는 "여기에는 올 수 있는 값이 없어"라는 뜻의 타입이에요.

## summary-junior

`any`는 모든 연산을 허용하고, `unknown`은 `typeof` 등으로 좁혀야 쓸 수 있으며, `never`는 `throw`만 하는 함수의 반환 타입이나 좁히기로 남은 경우가 없을 때의 타입이다.

## summary-senior

`unknown`은 `any`처럼 무엇이든 받으면서 사용 지점에 확인을 강제해, 검사가 꺼지는 범위를 경계 안에 가둔다. `never`는 '도달할 수 없음'을 타입으로 표현한다.

## body-beginner

세 타입은 택배를 받는 세 가지 태도와 비슷해요. `any`는 내용물을 확인하지 않고 바로 쓰는 태도라 편하지만 위험해요. `unknown`은 '뭐가 들었는지 모르니 열어서 확인하고 쓰자'는 태도예요. `never`는 '이 주소로는 택배가 올 수 없다'는 표시예요.

## 용어
- `any`: 타입 검사를 하지 않는 타입이에요. 어떤 기능을 불러도 TypeScript가 말리지 않아요.
- `unknown`: 무엇이든 담을 수 있지만, 확인하기 전에는 쓸 수 없는 타입이에요.
- 좁히기: `typeof x === "string"`처럼 확인해서 타입을 구체적으로 만드는 거예요.
- `never`: 값이 있을 수 없는 자리의 타입이에요. 항상 에러를 던지는 함수가 대표적이에요.
- `void`: 돌려주는 값이 없는 함수의 반환 타입이에요.

## 언제 보나요
AI가 만든 코드에서 `data: any`, 파싱 결과를 돌려주는 `function parse(s: string): unknown`, `function fail(msg: string): never` 같은 표기를 보게 돼요. `any`가 많을수록 TypeScript가 지켜 주는 범위가 줄어든다고 생각하면 돼요.

## body-junior

## 핵심
- `any` 매개변수 `a`에는 `a.b()`가 허용되고, `unknown` 매개변수에 같은 코드를 쓰면 오류다.
- `unknown`을 돌려주는 함수(`safeParse(s: string): unknown`)는 호출한 쪽이 값을 확인하게 만든다.
- `never`를 반환하는 `fail(msg)`는 항상 `throw`한다.
- 소문자 `object`는 원시 타입이 아닌 모든 값이다. `{}`·`Object`와 다르며 문서는 소문자 `object`를 쓰라고 한다.

## 순서
1. 값이 `unknown`으로 들어온다 (파싱 결과 같은 외부 입력).
2. `typeof` 같은 검사로 좁힌다.
3. 좁혀진 분기 안에서만 그 타입의 연산을 쓴다.
4. `string | number`를 둘 다 처리한 뒤의 마지막 `else`처럼 남은 경우가 없으면 값의 타입은 `never`가 된다.

확인을 먼저 하게 만드는 것이 `unknown`의 목적이라, 검사 없이 연산부터 쓰는 순서는 컴파일 단계에서 막힌다.

## 주의
- `void`와 `undefined`는 다른 타입으로 취급된다.
- 콜백을 `Function` 타입으로 받으면 호출 결과가 `any`가 된다. 호출 없이 받기만 하면 `() => void`를 쓴다.

## body-senior

## 설계 의도
`any`와 `unknown`은 둘 다 무엇이든 받는 타입이지만, `any`는 검사를 끄고 `unknown`은 검사를 사용 지점으로 미룬다. 그래서 `unknown`은 함수 본문에 `any`를 들이지 않고도 아무 값이나 받는 방법이 된다. 대가는 쓰기 전에 매번 좁히는 코드가 늘어난다는 점이다.

## 다른 선택지
- 함수 값을 받을 때 전역 `Function`은 호출 결과가 `any`라 타입이 없다. 받기만 한다면 `() => void`가 더 안전하다.
- 반환값이 없는 함수는 `void`, 정상적으로 끝나지 않는 함수는 `never`로 구분한다.

## 위험
`any` 값에는 어떤 연산도 허용되므로, 그 값을 다루는 코드의 오타나 잘못된 호출이 컴파일 단계에서 드러나지 않는다. 외부 입력 경계(파싱 결과, 응답 데이터)를 `unknown`으로 두면 확인 없이 쓰는 코드를 그 경계에서 막을 수 있다. `never`가 예상하지 못한 곳에 나타나면 좁히기 과정에서 모든 경우가 이미 제거됐다는 뜻이므로 분기 조건을 다시 본다.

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

function isUser(v: unknown): v is User {
  return typeof v === "object" && v !== null && "id" in v && "name" in v;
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

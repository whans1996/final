---
name: 타입 단언과 non-null 단언 (as·!)
category: typescript
difficulty: JUNIOR
reference: https://www.typescriptlang.org/docs/handbook/2/everyday-types.html
prereq: 타입 좁히기와 판별 유니언, strict 모드 (noImplicitAny·strictNullChecks)
---

## summary

타입 단언(`as`)은 개발자가 컴파일러보다 값의 타입을 더 잘 알 때 그 타입으로 다루라고 알리는 문법이고, `!`는 값이 null·undefined가 아니라고 알린다. 둘 다 실행 중 검사가 없다.

## body

## 핵심
- `document.getElementById("main_canvas") as HTMLCanvasElement`처럼 더 구체적인 타입으로 다루게 한다.
- 꺾쇠 형식 `<HTMLCanvasElement>expr`도 같지만 `.tsx` 파일에서는 쓸 수 없다.
- 단언은 더 구체적이거나 덜 구체적인 타입으로만 가능하다. `"hello" as number`는 오류다.
- 후위 `x!`는 확인 없이 `null`·`undefined`를 타입에서 빼는 non-null 단언이다.
- `as const`는 객체 속성들을 리터럴 타입으로 고정한다.

## 주의
- 단언은 컴파일할 때 지워지고 실행 중 검사가 없다. 틀린 단언이어도 예외나 `null`이 생기지 않는다.
- `as any as T`처럼 두 번 단언하면 단언 규칙까지 우회하게 된다. 이런 코드를 보면 정말 필요한 곳인지 확인한다.
- `!`도 실행 중 효과가 없으므로, 값이 null일 수 없다고 확실할 때만 쓴다.

## summary-beginner

타입 단언은 TypeScript에게 "이건 내가 확인했으니 이 타입이라고 믿어 줘"라고 말하는 거예요. 실제로 다시 확인하는 장치는 없어서, 틀리게 말해도 경고 없이 넘어가요.

## summary-junior

`value as Type`(또는 `<Type>value`)으로 값을 특정 타입으로 다루게 하고, `x!`로 `null`·`undefined`를 타입에서 뺀다. `as const`는 속성을 리터럴 타입으로 고정한다.

## summary-senior

단언은 컴파일러가 알 수 없는 사실(DOM 요소의 실제 종류 등)을 개발자가 보증하는 탈출구다. 실행 중 검사가 없으므로 그 보증이 틀리면 타입 안전성도 함께 잃는다.

## body-beginner

타입 단언은 상자의 이름표를 손으로 고쳐 붙이는 것과 같아요. 상자에 '물건'이라고만 적혀 있을 때, 열어 본 사람이 '이건 컵'이라고 고쳐 적으면 다들 컵으로 믿죠. 하지만 아무도 다시 열어 보지 않아서, 잘못 적으면 그 실수가 그대로 남아요.

## 용어
- 타입 단언(`as`): '이 값을 이 타입으로 봐 줘'라고 알리는 문법이에요. `값 as 타입`으로 써요.
- non-null 단언(`!`): 값 뒤에 붙여 '이건 `null`·`undefined`가 아니야'라고 알리는 표시예요.
- `as const`: 값을 '그 값 그대로'의 타입으로 고정해요.
- 런타임: 코드가 실제로 실행되는 때예요. 단언은 이때 아무 일도 하지 않아요.

## 언제 보나요
AI가 만든 코드에서 `document.getElementById("app") as HTMLDivElement`나 `user!.name`처럼 쓴 곳을 보게 돼요. 빨간 줄(타입 오류)을 빨리 없애려고 붙인 경우도 있으니, 정말 그 타입이 맞는지 한 번 더 확인해요.

## body-junior

## 핵심
- `expr as T`는 `T`가 원래 타입보다 더 구체적이거나 덜 구체적일 때만 허용된다. 관계없는 타입(`"hello" as number`)은 오류다.
- 이 규칙이 너무 엄격하면 `expr as any as T` 또는 `expr as unknown as T`로 두 번 단언할 수 있다.
- `x!`는 `null`·`undefined`를 확인 없이 타입에서 뺀다.
- 리터럴 추론: `const req = { method: "GET" }`의 `req.method`는 `string`이라 `"GET" | "POST"` 매개변수에 넘기면 오류다. 객체에 `as const`를 붙이거나 `req.method as "GET"`으로 고친다.

## 순서
1. 컴파일러가 값의 타입을 정한다 (`getElementById`는 어떤 `HTMLElement`라는 것까지만 안다).
2. 단언이 그 타입을 개발자가 적은 타입으로 바꾼다. 이때 더 구체적이거나 덜 구체적인 관계인지만 본다.
3. JS로 내보낼 때 단언은 지워진다. 실행 중에는 아무 검사도 하지 않는다.

검사가 2단계에서 끝나고 3단계에서 사라지므로, 단언이 틀려도 예외가 나지 않고 잘못된 값이 다음 코드로 흘러간다.

## 주의
- `as any`는 그 값의 타입 검사를 꺼 버린다. 오류를 없애려고 붙였다면 원래 타입 문제를 먼저 본다.
- `!`는 `strictNullChecks`가 켜진 코드에서 null 확인을 생략하는 용도다. `if (x === null)` 같은 확인으로 좁힐 수 있으면 그쪽이 안전하다.

## body-senior

## 설계 의도
단언은 컴파일러가 알 수 없는 정보를 개발자가 보증하게 하는 탈출구다. id로 찾은 DOM 요소처럼 TypeScript는 `HTMLElement`까지만 알지만 개발자는 `HTMLCanvasElement`임을 아는 경우를 위해 있다. 실행 중 검사를 넣지 않고 컴파일 때 지우는 방식이므로, 보증이 틀리면 그 책임은 전부 코드에 남는다.

## 다른 선택지
- null 가능성은 `!` 대신 `if (x === null)` 같은 좁히기로 처리할 수 있다. 확인 코드가 실제로 실행되므로 틀린 가정이 드러난다.
- 리터럴 타입이 필요하면 `as const`로 객체 전체를 고정하거나, 속성 하나만 `"GET" as "GET"`으로 단언한다.
- 관계없는 타입 사이의 단언 금지 규칙은 명백한 실수를 막는 장치다. `as unknown as T`로 이를 넘으면 그 장치도 사라진다.

## 위험
`as`와 `!`가 쌓인 코드는 타입 검사를 통과해도 실제 값과 타입이 어긋나 있을 수 있다. 특히 `strictNullChecks`를 켠 뒤 생긴 오류를 `!`로 일괄 처리하면, 켜서 얻으려던 null 검사가 사라진다.

## example

```ts
// 1) as: 컴파일러는 어떤 HTMLElement라는 것까지만 안다
const canvas = document.getElementById("main_canvas") as HTMLCanvasElement;
// 꺾쇠 형식도 같다 (.tsx 파일에서는 쓸 수 없다)
const canvas2 = <HTMLCanvasElement>document.getElementById("main_canvas");

// 단언은 실행 중에 검사하지 않는다. 요소가 없거나 다른 종류여도 예외가 나지 않는다
console.log(canvas, canvas2);

// 관계없는 타입으로는 단언할 수 없다
// const n = "hello" as number; // 이렇게 쓰면 오류
// 이중 단언은 이 규칙을 넘는다 (꼭 필요한지 먼저 의심한다)
const forced = "hello" as unknown as number;

// 2) non-null 단언 !: 확인 없이 null·undefined를 타입에서 뺀다
function riskyLength(x?: string | null) {
  return x!.length;
}

// 더 안전한 모양: 확인한 뒤 쓴다
function safeLength(x?: string | null) {
  if (x === null || x === undefined) {
    return 0;
  }
  return x.length;
}

// 3) as const: 리터럴 타입으로 고정
declare function handleRequest(url: string, method: "GET" | "POST"): void;

const req = { url: "https://example.com", method: "GET" } as const;
handleRequest(req.url, req.method);

const req2 = { url: "https://example.com", method: "GET" };
// handleRequest(req2.url, req2.method); // 오류: string은 "GET" | "POST"에 넣을 수 없다
handleRequest(req2.url, req2.method as "GET");

console.log(forced, riskyLength("ab"), safeLength(null));
```

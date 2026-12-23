---
name: 타입 좁히기와 판별 유니언
category: typescript
difficulty: JUNIOR
reference: https://www.typescriptlang.org/docs/handbook/2/narrowing.html
prereq: 객체 타입 (interface·type 별칭), enum과 리터럴 유니언
---

## summary

타입 좁히기는 `typeof`·`in`·`instanceof`·비교 같은 검사를 보고 유니언 값의 타입을 분기 안에서 더 구체적으로 정하는 동작이다. 멤버마다 값이 다른 `kind` 같은 판별 속성을 두면, 그 값을 검사하는 것만으로 멤버가 정해져 `!` 단언 없이 속성을 쓸 수 있다.

## body

## 핵심
- `typeof x === "string"`, `x instanceof Date`, `"swim" in animal`, `x === null` 같은 검사가 분기 안의 타입을 좁힌다.
- TypeScript는 `return`·대입을 따라 도달 가능한 경로를 분석해(제어 흐름 분석) 지점마다 타입을 다르게 본다.
- 판별 유니언: `Shape`를 `kind` 값이 서로 다른 `Circle`·`Square`의 유니언으로 나누면 `kind`가 판별 속성이 되고, `shape.kind === "circle"` 검사로 `Circle`만 남는다.
- `pet is Fish` 형태의 타입 서술어 함수로 직접 만든 검사도 좁히기에 쓴다.

## 주의
- `typeof null`은 `"object"`라서 `typeof x === "object"`만으로는 `null`이 빠지지 않는다.
- `if (strs)` 같은 참·거짓 검사로 감싸면 빈 문자열을 제대로 처리하지 못하는 실수가 생기기 쉽다.
- 선택 속성(`radius?`)에 붙인 `!` 단언은 코드를 옮기면 틀리기 쉬우니, AI 코드에서 보이면 멤버를 나눈 판별 유니언으로 바꿀 수 있는지 살펴보자.

## summary-beginner

타입 좁히기는 "숫자 또는 글자"인 값을 `if`로 확인한 뒤, 그 안에서는 "이제 글자야"라고 TypeScript가 알아듣는 거예요. 확인 없이 숫자만 받는 기능에 넘기면 TypeScript가 오류로 알려 줘요.

## summary-junior

`typeof`·`instanceof`·`in`·`===`·`switch` 검사와 `pet is Fish` 서술어가 분기 안의 유니언 타입을 좁힌다. 공통 판별 속성 `kind`의 값을 검사하면 유니언이 그 값을 가진 멤버로 좁혀진다.

## summary-senior

선택 속성을 모은 한 `Shape` 대신 `kind` 값이 다른 멤버 타입으로 나누면 컴파일러가 `kind`만 보고 속성 존재를 알아 `!`가 필요 없다. 이 인코딩은 `strictNullChecks` 설정과 상관없이 오류를 내고, `never` 대입으로 빠진 경우도 검사한다.

## body-beginner

타입 좁히기는 공항 보안 검색대에 비유해 볼 수 있어요. 검색대를 지나기 전에는 '누군가의 가방'이지만 지나고 나면 '확인된 가방'이 된다고 생각하면 쉬워요. `string | number`인 값도 `if (typeof id === "string")`을 통과하면 그 안에서는 `string`으로 다뤄져서 `toUpperCase()` 같은 글자 기능을 쓸 수 있어요.

## 용어
- 유니언: `padding: number | string`처럼 값이 숫자일 수도, 글자일 수도 있다고 적은 타입이에요.
- 타입 가드: `typeof padding === "number"`처럼 TypeScript가 타입을 좁히는 데 쓰는 특별한 검사예요. `typeof`, `instanceof`, `in` 등이 있어요.
- 좁히기: 선언한 타입보다 더 구체적인 타입으로 다듬는 과정이에요.
- 판별 유니언: 멤버마다 공통 속성 `kind`에 서로 다른 값(`"circle"`, `"square"`)을 둬서 그 값으로 어느 타입인지 가리는 유니언이에요.

## 언제 보나요
AI가 만든 코드에서 `switch (shape.kind)`나 `if (typeof value === "string")` 같은 분기가 보이면 좁히기라고 생각하고 읽어 보세요. TypeScript는 이런 분기의 갈래마다 값의 타입을 따로 알아내요.

## body-junior

## 핵심
- `typeof`가 돌려주는 값은 `"string"`·`"number"`·`"bigint"`·`"boolean"`·`"symbol"`·`"undefined"`·`"object"`·`"function"`이다.
- `x != null`(느슨한 비교)은 `null`과 `undefined`를 함께 걸러 낸다.
- `"swim" in animal`은 `swim` 속성이 있는 멤버로 좁히고, 그 속성이 선택인 타입은 양쪽 분기에 다 남는다.
- `function isFish(pet: Fish | Bird): pet is Fish`가 `true`를 돌려주면 호출한 쪽에서 `Fish`로 좁혀진다.

## 순서
1. `padding: number | string`처럼 선언한 타입에서 출발해, 프로그램이 실행될 수 있는 경로를 따라간다.
2. 검사·`return`·대입을 만날 때마다 그 지점의 타입을 좁힌다. `number` 분기에서 `return`하면 그 아래에는 `string`만 남는다.
3. if/else가 다시 만나는 지점에서는 각 분기의 타입이 다시 합쳐진다.

좁혀진 타입은 경로마다 다르지만, 대입이 맞는지는 언제나 처음 선언한 타입으로 검사한다. 그래서 `string | number` 변수에 `true`를 넣으면 좁히기와 상관없이 오류다.

## 주의
- `typeof strs === "object"`로 배열을 확인해도 `null`이 남는다. `strs && typeof strs === "object"`처럼 함께 검사한다.
- 본문을 `if (strs)`로 감싼 `printAll`은 빈 문자열을 제대로 처리하지 못하니, `null`만 막는 구체적인 비교를 쓴다.

## body-senior

## 설계 의도
`kind: "circle" | "square"`와 선택 속성 `radius?`·`sideLength?`를 한 타입에 넣으면, `kind`를 확인해도 컴파일러는 `radius`가 있다고 알 수 없다. 멤버를 `Circle { kind: "circle"; radius: number }`와 `Square`로 나누면 `kind` 검사만으로 필요한 속성이 보장된다. 타입 정의가 늘어나는 대신 단언 없이 안전해진다.

## 다른 선택지
- `shape.radius!`로 오류를 없앨 수 있지만, 코드가 바뀌면 깨지기 쉽다.
- 값의 모양을 직접 판별해야 하면 `pet is Fish` 같은 타입 서술어나 단언 함수를 쓴다.

## 위험과 대비
`Shape`를 `Circle | Square | Triangle`로 넓히고 `switch`에 `Triangle` 분기를 넣지 않으면 `default`에 `Triangle`이 남는다. `default`에 `const _exhaustiveCheck: never = shape;`를 두면 처리하지 않은 멤버가 `never`에 대입되지 않아 컴파일 오류로 드러난다. `never`에는 `never` 말고 어떤 타입도 대입할 수 없기 때문이다. 또 `strictNullChecks`가 꺼져 있으면 선택 속성 접근이 오류 없이 통과해서, 첫 번째 설계의 문제가 보이지도 않는다.

## example

```ts
// Adapted from TypeScript Handbook "Narrowing" (CC BY 4.0, https://www.typescriptlang.org/docs/handbook/2/narrowing.html)
interface Circle {
  kind: "circle";
  radius: number;
}
interface Square {
  kind: "square";
  sideLength: number;
}
type Shape = Circle | Square;

// 판별 유니언: kind를 검사하면 멤버가 정해진다
function getArea(shape: Shape): number {
  switch (shape.kind) {
    case "circle":
      return Math.PI * shape.radius ** 2; // 여기서 shape는 Circle
    case "square":
      return shape.sideLength ** 2; // 여기서 shape는 Square
    default: {
      // 모든 멤버를 처리하면 shape는 never. 새 멤버를 빠뜨리면 이 줄이 오류가 된다
      const _exhaustiveCheck: never = shape;
      return _exhaustiveCheck;
    }
  }
}

// typeof와 참·거짓 검사: typeof null도 "object"라 함께 걸러야 한다
function printAll(strs: string | string[] | null) {
  if (strs && typeof strs === "object") {
    for (const s of strs) console.log(s);
  } else if (typeof strs === "string") {
    console.log(strs);
  }
}

// in 연산자와 타입 서술어
type Fish = { swim: () => void };
type Bird = { fly: () => void };

function isFish(pet: Fish | Bird): pet is Fish {
  return "swim" in pet;
}

function move(pet: Fish | Bird) {
  if (isFish(pet)) {
    pet.swim(); // Fish
  } else {
    pet.fly(); // Bird
  }
}

// instanceof
function format(x: Date | string): string {
  return x instanceof Date ? x.toISOString() : x.toUpperCase();
}

console.log(getArea({ kind: "circle", radius: 2 }), format(new Date()));
printAll(["a", "b"]);
move({ swim: () => console.log("헤엄") });
```

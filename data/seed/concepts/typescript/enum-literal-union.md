---
name: enum과 리터럴 유니언
category: typescript
difficulty: JUNIOR
reference: https://www.typescriptlang.org/docs/handbook/enums.html
prereq: 기본 타입과 타입 추론
---

## summary

enum은 이름 붙은 상수 묶음을 정의하는 TypeScript 기능으로, 숫자 enum·문자열 enum·`const enum`이 있다. 같은 일을 `as const` 객체와 리터럴 유니언(`"DRAFT" | "PUBLISHED"`)으로도 할 수 있어 둘 중 고르는 기준을 알아 둔다.

## body

## 핵심
- 숫자 enum은 초기값이 없으면 첫 멤버가 `0`이고, 뒤 멤버는 앞 값에 1씩 더한다. `Up = 1`로 시작하면 `Down`은 `2`다.
- 문자열 enum은 멤버마다 문자열 리터럴(또는 다른 문자열 enum 멤버)로 초기화해야 하고 자동 증가가 없다. 대신 런타임 값이 읽기 쉽다.
- enum은 런타임에 실제 객체로 남는다. 숫자 enum에는 값 → 이름 역방향 매핑(`Direction[1] === "Up"`)이 생기지만 문자열 enum에는 생기지 않는다.
- `const enum`은 컴파일 때 완전히 지워지고 사용하는 자리에 값이 그대로 들어간다. 그래서 계산된 멤버를 가질 수 없다.
- 문서는 `as const` 객체로 충분하면 enum이 필요 없을 수 있다고 말한다. 이 방식은 코드를 JavaScript 표준에 맞춰 둔다는 장점이 있다.

## 주의
- enum 키 목록 타입이 필요하면 `keyof Direction` 대신 `keyof typeof Direction`을 쓴다.
- 숫자 enum의 런타임 값은 `2`처럼 그 자체로 뜻이 잘 드러나지 않는다. 로그·API 응답에 실릴 값이면 문자열 enum이나 문자열 리터럴 유니언을 쓰는 편이 좋다.
- 선언 파일(`.d.ts`)에 있는 ambient `const enum`을 배포하면 받는 쪽이 `isolatedModules`와 함께 쓸 수 없다.

## summary-beginner

enum은 "초안, 공개됨"처럼 정해진 몇 가지 값에 이름을 붙여 묶어 둔 목록이에요. `"DRAFT" | "PUBLISHED"`처럼 글자 값을 나열한 타입으로도 같은 일을 할 수 있어요.

## summary-junior

`enum Status { Draft = "DRAFT" }`는 런타임 객체를 만들고, `type Status = "DRAFT" | "PUBLISHED"`는 타입만 만든다. `const enum`은 사용처에 값을 넣고 객체를 남기지 않으며, `as const` 객체 + `keyof typeof`로 enum을 대신할 수 있다.

## summary-senior

enum은 이름 공간과 런타임 객체를 함께 주지만 JavaScript에 없는 문법이다. `as const` 객체와 리터럴 유니언은 표준 JavaScript에 맞춰지는 대신, 이름 붙은 멤버 타입 같은 enum 전용 동작을 잃는다.

## body-beginner

enum은 자판기 버튼과 비슷해요. 자판기에는 "콜라, 사이다, 물"처럼 정해진 버튼만 있고, 없는 음료는 누를 수 없죠. `enum Status { Draft, Published }`라고 쓰면 상태 값이 그 몇 가지로 정해지고, `Status.Draft`처럼 이름으로 골라 써요. 오타가 나면 TypeScript가 바로 알려 줘요. 요즘은 `type Status = "DRAFT" | "PUBLISHED"`처럼 글자 값을 나열한 타입으로도 같은 효과를 내요. 이건 타입 검사에만 쓰이고 실행되는 코드에는 아무것도 남지 않아요.

## 용어
- enum(열거형): 이름 붙은 상수 값을 묶어 둔 목록이에요.
- 멤버: enum 안의 값 하나(`Draft`, `Published`)예요.
- 리터럴 타입: `"DRAFT"`처럼 딱 그 값 하나만 허용하는 타입이에요.
- 유니언: `|`로 여러 타입 중 하나를 허용하는 타입이에요.
- 런타임: 코드가 실제로 실행되는 때예요. 타입은 이때 사라져요.

## 언제 보나요
AI가 만든 코드에서 주문 상태·권한·방향처럼 값이 몇 가지로 정해진 데이터를 다룰 때 `enum`이나 `"A" | "B"` 타입을 보게 돼요.

## body-junior

## 핵심
- 숫자 enum: `enum Direction { Up = 1, Down, Left, Right }`이면 `Down`은 `2`, `Right`는 `4`다. 초기값 없는 멤버는 맨 앞이거나, 숫자 상수로 초기화된 멤버 뒤에 와야 한다.
- 문자열 enum: `enum Status { Draft = "DRAFT", Published = "PUBLISHED" }`. 역방향 매핑이 없다.
- 리터럴 유니언: `type CardStatus = "DRAFT" | "PUBLISHED"`. 타입만 있고 런타임 객체가 없다.
- `as const` 객체: `const ODirection = { Up: 0, Down: 1 } as const`와 `typeof ODirection[keyof typeof ODirection]`로 값 유니언 타입을 얻는다.

## 컴파일 결과를 보는 순서
1. 일반 enum은 이름 → 값, (숫자면) 값 → 이름을 모두 담은 객체로 컴파일된다. 다른 멤버 참조는 속성 접근으로 남고 인라인되지 않는다.
2. `const enum`은 객체가 사라지고 `Direction.Up`이 쓰인 자리에 값 `0`이 직접 들어간다. 그래서 상수 멤버만 허용한다.
3. 리터럴 유니언과 `as const`의 타입 부분은 컴파일 뒤 남지 않는다. `as const` 객체 자체는 일반 객체로 남는다.

## 고르는 기준
런타임에 값 목록을 돌거나 이름으로 접근해야 하면 enum이나 `as const` 객체를, 타입 검사만 필요하면 리터럴 유니언을 고르는 편이 좋다.

## 주의
- `keyof Status`는 enum 키 유니언이 아니다. `keyof typeof Status`로 `"Draft" | "Published"`를 얻는다.

## body-senior

## 설계 의도
enum은 값 공간과 타입 공간에 동시에 이름을 만든다. 멤버가 모두 리터럴이면 각 멤버가 타입이 되고 enum 타입은 멤버의 유니언이 되어, 서로 다른 멤버 비교 같은 버그를 컴파일러가 잡는다. 대가는 JavaScript에 없는 문법이라는 점이다. 문서는 `as const` 객체가 코드를 JavaScript 현재 상태에 맞춰 두고, 나중에 JavaScript에 enum이 생기면 그 문법으로 옮길 수 있다는 점을 가장 큰 장점으로 든다.

## 다른 선택지
- `const enum`은 생성 코드와 간접 참조 비용을 없애지만, 선언 파일의 ambient const enum을 프로젝트 사이에 공유하면 문제가 생긴다.
- 문서가 제시하는 대응은 두 가지다. linter로 `const enum`을 아예 금지하거나, `preserveConstEnums`로 일반 enum과 같은 JavaScript를 내보내 ambient const enum을 배포하지 않는 것이다.

## 위험
- ambient const enum을 배포하면 받는 쪽은 `isolatedModules`와 그 enum 값을 함께 쓸 수 없다.
- ambient const enum은 런타임 `.js` 파일이 있다는 보장이 없어, 값으로 쓴 import가 남으면 런타임에 해석되지 않는 import 오류가 날 수 있다.

## example

```ts
// Adapted from https://www.typescriptlang.org/docs/handbook/enums.html (CC BY 4.0)

// 숫자 enum: Up = 1부터 1씩 증가 (Down 2, Left 3, Right 4)
enum Direction {
  Up = 1,
  Down,
  Left,
  Right,
}
const nameOfUp = Direction[Direction.Up]; // 역방향 매핑: "Up"

// 문자열 enum: 런타임 값이 읽기 쉽다. 역방향 매핑은 없다
enum Status {
  Draft = "DRAFT",
  Published = "PUBLISHED",
}
type StatusKey = keyof typeof Status; // "Draft" | "Published"

// const enum: 사용처에 값이 들어가고 객체는 남지 않는다
const enum Level {
  Low,
  High,
}
const level = Level.High; // 컴파일 결과: const level = 1

// as const 객체 + 값 유니언 타입 (enum 대신)
const ODirection = {
  Up: 0,
  Down: 1,
  Left: 2,
  Right: 3,
} as const;
type DirectionValue = (typeof ODirection)[keyof typeof ODirection]; // 0 | 1 | 2 | 3

function walk(dir: DirectionValue) {
  return dir === ODirection.Up ? "위로" : "다른 방향";
}

// 리터럴 유니언: 타입만 있고 런타임 객체가 없다
type CardStatus = "DRAFT" | "PUBLISHED";

function publish(status: CardStatus): CardStatus {
  return status === "DRAFT" ? "PUBLISHED" : status;
}
// publish("draft"); // 이렇게 쓰면 오류: "draft"는 CardStatus가 아니다

const key: StatusKey = "Draft";
console.log(nameOfUp, Status[key], level, walk(ODirection.Down), publish("DRAFT"));
```

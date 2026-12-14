---
name: 객체 타입 (interface·type 별칭)
category: typescript
difficulty: BEGINNER
reference: https://www.typescriptlang.org/docs/handbook/2/objects.html
prereq: 기본 타입과 타입 추론
---

## summary

객체 타입은 객체가 가질 속성 이름과 타입을 정한다. `interface`나 `type` 별칭으로 이름을 붙여 재사용하고, `?`·`readonly`로 선택 속성과 읽기 전용 속성을 표시한다.

## body

## 핵심
- 객체 타입은 `{ name: string; age: number }`처럼 그 자리에 바로 쓰거나, `interface`·`type` 별칭으로 이름을 붙여 쓴다.
- `?`가 붙은 속성은 생략할 수 있다. 값을 넣으면 선언한 타입과 맞아야 한다.
- `interface B extends A`는 A의 속성을 가져와 새 속성을 더한다. 여러 타입을 한 번에 확장할 수도 있다.
- 교차 타입 `A & B`는 두 타입의 속성을 모두 가진 타입을 만든다.
- 이름을 미리 모르는 키는 인덱스 시그니처 `[key: string]: number`로 표현한다.

## 주의
- `readonly`는 타입 검사에서 그 속성의 재대입만 막고 런타임에는 영향이 없다. 속성 안의 객체까지 불변이 되지는 않는다.
- 객체 리터럴에 타입에 없는 속성(오타 `colour` 등)을 쓰면 초과 속성 오류가 난다. 대부분 진짜 버그이므로 AI 코드처럼 `as`로 덮지 말고 속성 이름부터 확인한다.

## summary-beginner

객체 타입은 "이 객체에는 이름(글자)과 나이(숫자)가 있어야 해요"라고 적어 둔 설계도예요. 설계도에 이름을 붙여 두면 여러 곳에서 다시 쓸 수 있어요.

## summary-junior

`interface User { id: number; email?: string }`나 `type Point = { x: number }`로 객체 모양을 정한다. `extends`·`&`로 합치고 `readonly`로 재대입을 막는다.

## summary-senior

interface 확장은 같은 이름 속성의 타입 충돌을 오류로 알리고, 교차 타입은 충돌을 오류 없이 합쳐 `never`를 만든다. 어느 쪽으로 합칠지가 문제를 언제 발견하는지를 정한다.

## body-beginner

객체 타입은 택배 상자에 붙은 내용물 목록 같아요. 목록에 '책 1권, 펜 1개'라고 적혀 있으면 상자를 열기 전에도 무엇이 들어 있는지 알 수 있죠. TypeScript도 `{ name: string; age: number }`처럼 적어 두면 그 객체에 `name`과 `age`가 있다고 보고 검사해요.

## 용어
- 속성: 객체 안의 `이름: 값` 한 쌍이에요.
- `interface`: 객체 모양에 이름을 붙이는 문법이에요. `interface User { ... }`처럼 써요.
- `type` 별칭: `type Point = { ... }`처럼 타입에 이름을 붙이는 문법이에요. 객체가 아닌 타입에도 쓸 수 있어요.
- 선택 속성: `email?: string`처럼 `?`를 붙이면 없어도 되는 속성이 돼요.
- `readonly`: 다시 대입할 수 없는 속성이에요.

## 언제 보나요
AI가 만든 코드에서 서버 응답 모양을 `interface UserResponse`로 정의하거나, 함수가 받는 옵션을 `type Options`로 적어 둔 곳에서 보게 돼요. 이 정의를 먼저 읽으면 그 객체를 쓰는 코드가 훨씬 잘 읽혀요.

## body-junior

## 핵심
- 쓰는 법은 세 가지다: 그 자리의 익명 객체 타입, `interface`, `type` 별칭. 객체 모양에는 둘 다 쓸 수 있고, `type`은 객체가 아닌 타입도 표현한다.
- `strictNullChecks`에서 선택 속성을 읽으면 `T | undefined`가 된다. 구조 분해 기본값(`{ xPos = 0 }`)을 주면 함수 안에서는 값이 항상 있다.
- 문자열 인덱스 시그니처가 있으면 이름 붙은 속성도 모두 그 값 타입과 맞아야 한다.

## 순서
1. `interface`·`type`으로 모양을 선언한다.
2. 객체 리터럴을 그 타입의 변수에 넣거나 인자로 넘기면, 타입에 없는 속성이 있을 때 초과 속성 오류가 난다.
3. 속성을 읽을 때 선택 속성이면 `undefined`일 수 있음을 처리한다.

초과 속성 검사는 객체 리터럴에 걸리므로, 리터럴을 먼저 다른 변수에 담았다가 넘기면 피해 간다 (대상 타입과 겹치는 속성이 하나도 없으면 여전히 오류다). 그래서 오타가 통과하는 경로가 생길 수 있다.

## 주의
- `readonly resident` 속성이 있어도 `home.resident.age++`는 허용된다. 읽기 전용은 그 속성 자체의 재대입만 막는다.
- 초과 속성 오류를 `as`로 덮지 말고, 정말 추가 속성이 필요하면 타입 정의를 고친다.

## body-senior

## 설계 의도
`interface`의 `extends`와 `&` 교차 타입은 둘 다 타입을 합치지만 충돌 처리가 다르다. 같은 이름의 interface는 속성이 호환되면 합쳐지고, 같은 이름 속성의 타입이 다르면 오류가 난다. 교차 타입은 오류 없이 합쳐서, `name`이 한쪽은 `string`이고 다른 쪽은 `number`이면 결과의 `name`이 `never`가 된다. 오류를 선언 시점에 볼지, 값을 만들 때야 볼지의 차이다.

## 다른 선택지
- 같은 모양에 담는 내용만 다르면 제네릭 객체 타입(`interface Box<Type> { contents: Type }`) 하나로 정의한다. 타입마다 따로 만들거나 `any`로 받고 형변환하는 방식을 피할 수 있다.
- 바꾸지 않을 배열은 `ReadonlyArray<T>`(`readonly T[]`)로 받으면 `push` 같은 변경 메서드가 막힌다. 반대로 `readonly string[]`을 일반 `string[]`에 넣을 수는 없다.

## 위험
`readonly`는 타입 호환성 검사에서 무시되므로, 읽기 전용으로 받은 객체도 쓰기 가능한 다른 참조를 통해 바뀔 수 있다. 런타임 효과도 없으므로 실제 불변이 필요하면 타입만 믿지 않는다.

## example

```ts
// interface로 이름 붙인 객체 타입
interface User {
  readonly id: number;
  name: string;
  email?: string; // 선택 속성
}

// type 별칭도 객체 모양을 표현할 수 있다
type Point = { x: number; y: number };

// 확장: Admin은 User의 속성을 모두 갖고 role을 더한다
interface Admin extends User {
  role: "owner" | "member";
}

// 교차 타입: 두 타입의 속성을 모두 갖는다
type Labeled = { label: string };
type LabeledPoint = Point & Labeled;

function describe(user: User): string {
  // 선택 속성은 없을 수 있으므로 기본값을 준다
  const email = user.email ?? "(없음)";
  return `${user.id} ${user.name} ${email}`;
}

const admin: Admin = { id: 1, name: "민지", role: "owner" };
// admin.id = 2; // 이렇게 쓰면 오류: id는 readonly
admin.name = "민지2"; // readonly가 아닌 속성은 바꿀 수 있다

// 초과 속성 검사: 객체 리터럴에 타입에 없는 속성을 쓰면 오류
// const u: User = { id: 2, name: "준", emial: "a@b.c" }; // 오류: emial은 User에 없다

const p: LabeledPoint = { x: 1, y: 2, label: "시작점" };

// 인덱스 시그니처: 이름을 미리 모르는 키
interface Scores {
  [subject: string]: number;
}
const scores: Scores = { math: 90, english: 85 };

// 구조 분해 기본값: 호출하는 쪽에는 선택, 함수 안에서는 항상 값이 있다
function move({ x = 0, y = 0 }: Partial<Point>): Point {
  return { x: x + 1, y: y + 1 };
}

console.log(describe(admin), p.label, scores["math"], move({ x: 3 }));
```

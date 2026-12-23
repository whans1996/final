---
name: keyof와 매핑된 타입
category: typescript
difficulty: SENIOR
reference: https://www.typescriptlang.org/docs/handbook/2/mapped-types.html
prereq: 유틸리티 타입 (Partial·Pick·Omit), TypeScript 제네릭
---

## summary

매핑된 타입은 `keyof`로 얻은 키 유니언을 `[P in keyof T]`로 돌며 각 속성을 바꿔 새 객체 타입을 만드는 제네릭 타입이다. 속성 타입·`readonly`·`?`·키 이름을 한꺼번에 변환한다.

## body

## 핵심
- `{ [P in keyof Type]: boolean }`은 `Type`의 모든 속성을 `boolean`으로 바꾼 타입이다.
- 수정자 앞에 `-`를 붙이면 빼고 `+`를 붙이면 더한다. 생략하면 `+`로 본다. `-readonly`는 읽기 전용을, `-?`는 선택을 없앤다.
- `as` 절(TypeScript 4.1부터)로 키 이름을 바꾼다. 템플릿 리터럴 타입과 `Capitalize`로 `getName` 같은 키를 만든다.
- `as` 절에서 키를 `never`로 보내면 그 속성이 빠진다 (`as Exclude<P, "kind">`).

## 주의
- 키 유니언은 `keyof`가 아니어도 된다. 임의 타입의 유니언을 돌며 키를 만들 수 있다.
- `as` 절과 조건부 타입이 겹치면 결과 모양이 코드에 보이지 않는다. AI가 만든 복잡한 매핑 타입은 결과 타입을 주석으로 적어 두고 읽는다.

## summary-beginner

매핑된 타입은 객체 타입의 모든 칸에 같은 규칙을 한 번에 적용하는 '일괄 변환' 도구예요. "모든 칸을 참·거짓으로", "모든 칸 이름 앞에 get 붙이기" 같은 일을 해요.

## summary-junior

`[P in keyof T]`로 `T`의 키를 돌며 값 타입 `T[P]`를 바꾸고, `-readonly`·`-?`로 수정자를 빼며, `as`로 키 이름을 바꾸거나 `never`로 걸러 낸다.

## summary-senior

매핑된 타입은 속성 목록을 손으로 복제하지 않고 원본에서 계산해 동기화를 보장한다. 대신 `as`·조건부 타입이 겹치면 결과 모양이 코드에 보이지 않아 읽기 어려워진다.

## body-beginner

매핑된 타입은 스프레드시트에서 한 열 전체에 같은 수식을 채우는 것과 비슷해요. 칸마다 일일이 고치지 않고 '모든 칸에 이 규칙을 적용해'라고 한 번만 적으면 돼요. 객체 타입의 속성이 몇 개든, 모든 속성에 같은 변환을 해서 새 타입을 만들어 줘요.

## 용어
- `keyof T`: 타입 `T`의 속성 이름들을 모은 유니언이에요.
- `[P in ...]`: 유니언에서 키를 하나씩 꺼내 `P`에 넣으며 도는 문법이에요.
- `T[P]`: `T`에서 속성 `P`의 타입이에요.
- 수정자: 속성에 붙는 `readonly`(고칠 수 없음)와 `?`(없어도 됨)예요.

## 언제 보나요
라이브러리의 타입 정의나 AI가 만든 공통 타입 파일에서 `{ [K in keyof T]: ... }` 모양을 보게 돼요. 처음에는 낯설지만, '원래 타입의 모든 속성에 무엇을 하는가'만 찾으면 읽을 수 있어요.

## body-junior

## 핵심
- `type OptionsFlags<Type> = { [Property in keyof Type]: boolean }`은 모든 속성을 `boolean`으로 바꾼다.
- `CreateMutable<Type>`은 `-readonly`로 읽기 전용을 없애고, `Concrete<Type>`은 `-?`로 모든 속성을 필수로 만든다.
- `Getters<Type>`은 `as` 절과 템플릿 리터럴 타입으로 `name`을 `getName` 메서드로 바꾼다. 핸드북 예제는 키를 `Capitalize<string & Property>`처럼 `string`과 교차해 넘긴다.
- `as Exclude<Property, "kind">`는 `kind` 키를 `never`로 보내 결과에서 뺀다.

## 순서
1. `keyof T`로 키 유니언을 만든다.
2. `in`이 키를 하나씩 `P`에 넣는다.
3. `as` 절이 있으면 키를 새 이름으로 바꾸고, `never`가 된 키는 결과에서 빠진다.
4. 수정자(`readonly`, `?`와 앞의 `+`/`-`)와 값 타입(`T[P]` 등)을 적용한다.

읽을 때는 1~3단계로 결과의 키 목록을 먼저 확정하고 4단계로 값을 보면, 결과 객체의 모양을 머릿속에 그리기 쉽다.

## 주의
- 수정자 앞 기호를 생략하면 `+`로 취급된다.
- 키 이름 바꾸기(`as`)는 TypeScript 4.1부터 쓸 수 있다.

## body-senior

## 설계 의도
매핑된 타입은 인덱스 시그니처 문법을 바탕으로, 정해진 키 유니언을 돌며 새 객체 타입을 계산한다. 원본 타입에서 파생하므로 속성이 추가·삭제되면 결과도 따라간다. 대신 결과 모양이 소스에 펼쳐져 있지 않아, 읽는 사람이 변환 규칙을 머릿속에서 실행해야 한다.

## 다른 선택지
- 키를 걸러야 하면 `as` 절에서 조건부 타입으로 `never`를 만들어 뺀다 (예제의 `RemoveKind`).
- 키 유니언이 꼭 `keyof`일 필요는 없다. `EventConfig`처럼 이벤트 타입들의 유니언을 돌며 각 `kind` 값을 키로 쓰는 핸들러 객체를 만들 수 있다.
- 값 쪽에 조건부 타입을 넣으면 속성 타입에 따라 다른 결과를 낸다. 예를 들어 `pii: true`인 속성만 `true`로 표시하는 타입을 만들 수 있다.

## 위험
`-readonly`로 만든 가변 타입은 원래 잠가 둔 속성을 바꿀 수 있는 경로를 열어 주므로, 쓰는 범위를 좁혀 둔다. 조건부 타입까지 겹친 매핑은 결과 타입을 주석이나 테스트용 대입으로 고정해 두어야 의도와 어긋날 때 알아챌 수 있다.

## example

```ts
// 1) 모든 속성의 타입을 boolean으로 바꾸기
type OptionsFlags<T> = {
  [P in keyof T]: boolean;
};
type Features = { darkMode: () => void; newUserProfile: () => void };
type FeatureFlags = OptionsFlags<Features>; // { darkMode: boolean; newUserProfile: boolean }

// 2) 수정자 빼기: -readonly, -?
type CreateMutable<T> = { -readonly [P in keyof T]: T[P] };
type Concrete<T> = { [P in keyof T]-?: T[P] };

type LockedAccount = { readonly id: string; readonly name: string };
type UnlockedAccount = CreateMutable<LockedAccount>;

type MaybeUser = { id: string; name?: string; age?: number };
type User = Concrete<MaybeUser>;

// 3) as로 키 이름 바꾸기 + 템플릿 리터럴 타입
type Getters<T> = {
  [P in keyof T as `get${Capitalize<string & P>}`]: () => T[P];
};
type Person = { name: string; age: number };
type PersonGetters = Getters<Person>; // { getName: () => string; getAge: () => number }

// 4) never로 키 걸러내기
type RemoveKind<T> = { [P in keyof T as Exclude<P, "kind">]: T[P] };
type Circle = { kind: "circle"; radius: number };
type CircleProps = RemoveKind<Circle>; // { radius: number }

// 5) keyof가 아닌 유니언을 돌기: 이벤트 kind마다 핸들러
type SquareEvent = { kind: "square"; x: number };
type CircleEvent = { kind: "circle"; radius: number };
type EventConfig<E extends { kind: string }> = {
  [Ev in E as Ev["kind"]]: (event: Ev) => void;
};
type Handlers = EventConfig<SquareEvent | CircleEvent>;

const flags: FeatureFlags = { darkMode: true, newUserProfile: false };
const acc: UnlockedAccount = { id: "a1", name: "민지" };
acc.name = "준"; // readonly가 빠져서 대입 가능
const user: User = { id: "u1", name: "민지", age: 20 };
// const bad: User = { id: "u2" }; // 이렇게 쓰면 오류: name·age가 필요하다
const getters: PersonGetters = { getName: () => "민지", getAge: () => 20 };
const props: CircleProps = { radius: 3 };
const handlers: Handlers = {
  square: (e) => console.log(e.x),
  circle: (e) => console.log(e.radius),
};
console.log(flags, acc, user, getters.getName(), props.radius, handlers);
```

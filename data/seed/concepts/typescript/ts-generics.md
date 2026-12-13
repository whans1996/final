---
name: TypeScript 제네릭
category: typescript
difficulty: JUNIOR
reference: https://www.typescriptlang.org/docs/handbook/2/generics.html
prereq: 함수 타입 (매개변수·반환·선택 인자), 객체 타입 (interface·type 별칭)
---

## summary

제네릭은 함수·인터페이스·클래스가 다룰 타입을 `<Type>` 매개변수로 받아, 여러 타입에 쓰면서도 입력과 출력 타입의 연결을 잃지 않게 한다. `any`로 받으면 사라지는 타입 정보를 지킨다.

## body

## 핵심
- `function identity<Type>(arg: Type): Type`는 호출한 쪽의 타입을 받아 반환 타입에 그대로 쓴다.
- 호출할 때 `identity<string>("a")`처럼 직접 지정하거나, `identity("a")`처럼 인자에서 추론하게 둔다. 추론이 실패하는 복잡한 경우에만 직접 적는다.
- `extends`로 제약을 건다. `<Type extends Lengthwise>`이면 본문에서 `.length`를 쓸 수 있다.
- `Key extends keyof Type`처럼 한 타입 매개변수로 다른 매개변수를 제약해, 객체에 실제로 있는 키만 받게 한다.

## 주의
- 제약 없는 `Type`은 어떤 타입이든 될 수 있으므로 `arg.length`는 오류다.
- 제네릭 대신 `any`를 쓰면 입력이 숫자였다는 정보가 반환값에서 사라진다. AI 코드의 `any` 매개변수는 제네릭으로 바꿀 수 있는지 본다.
- 클래스의 타입 매개변수는 인스턴스 쪽에만 적용되어 static 멤버에서는 쓸 수 없다.

## summary-beginner

제네릭은 '무엇이든 담을 수 있지만, 담은 것이 무엇인지는 기억하는 상자'예요. 숫자를 넣으면 꺼낼 때도 숫자라고 TypeScript가 알고 있어요.

## summary-junior

`<Type>`으로 타입 매개변수를 선언하고 `identity<string>(...)` 또는 인자 추론으로 채운다. `extends`로 제약을 걸고 `Key extends keyof Type`으로 키를 제한한다.

## summary-senior

제네릭은 `any`가 버리는 입력·출력 타입의 연결을 지키는 대신, 제약이 없으면 본문에서 아무 멤버도 쓸 수 없게 한다. 제약(`extends`)으로 그 균형을 맞춘다.

## body-beginner

제네릭은 투명한 보관 상자와 비슷해요. 상자 자체는 무엇이든 담을 수 있지만, 투명해서 안에 든 것이 사과인지 책인지 늘 보이죠. 그냥 `any` 상자를 쓰면 뭐든 담기는 대신 꺼낼 때 무엇이 들었는지 알 수 없어요. 제네릭은 담은 타입을 기억해서 꺼낼 때도 같은 타입이라고 알려 줘요.

## 용어
- 타입 매개변수: `<Type>`처럼 꺾쇠 안에 적는, 나중에 채워질 타입 자리예요.
- 타입 인자: `identity<string>`의 `string`처럼 그 자리에 실제로 넣는 타입이에요.
- 추론: 타입 인자를 안 적어도 넘긴 값을 보고 TypeScript가 채워 주는 거예요.
- 제약: `extends`로 '이 속성은 꼭 있어야 해'라고 정하는 거예요.

## 언제 보나요
AI가 만든 코드에서 `Promise<User>`, `Array<string>`, `ApiResponse<T>` 같은 꺾쇠 표기를 보게 돼요. 응답 모양은 같고 안의 데이터만 다를 때, 타입을 하나만 만들어 두고 꺾쇠 안만 바꿔 쓰는 거예요.

## body-junior

## 핵심
- 타입 매개변수는 함수 이름 뒤, 인터페이스·클래스 이름 뒤의 `<Type>`에 선언한다.
- 매개변수를 `Type[]`로 받으면 배열임이 보장되어 `.length`를 쓸 수 있고, 반환도 같은 원소 타입의 배열이 된다.
- 인터페이스에 매개변수를 둔 `GenericIdentityFn<Type>`은 쓸 때 `GenericIdentityFn<number>`처럼 타입을 정해야 한다.
- 기본값 `<T = HTMLDivElement>`를 주면 타입 인자를 생략할 수 있다.

## 순서
1. 호출하면 타입 인자를 정한다. 직접 적었으면 그것을, 아니면 넘긴 인자에서 추론한다. 추론할 후보가 없으면 기본값을 쓴다.
2. 정해진 타입이 `extends` 제약을 만족하는지 검사한다. `loggingIdentity(3)`은 `length`가 없어 오류다.
3. 그 타입으로 매개변수와 반환 타입을 채운다.

타입 인자가 먼저 정해져야 제약을 검사하고 반환 타입을 알 수 있으므로 이 순서로 읽으면 된다.

## 주의
- 본문에서 쓰려는 멤버가 있으면 제약으로 드러낸다. 제약 없이 `arg.length`를 쓰면 오류다.
- 기본값이 있는 타입 매개변수 뒤에 필수 매개변수를 둘 수 없고, 기본값은 제약을 만족해야 한다.

## body-senior

## 설계 의도
제네릭은 '여러 타입에 쓰기'와 '타입 정보 지키기'를 함께 얻으려는 장치다. `any`로도 여러 타입을 받을 수 있지만 반환값이 입력 타입과의 연결을 잃는다. 그 대가로 컴파일러는 제약 없는 타입 매개변수를 어떤 타입이든 될 수 있는 값으로 다뤄, 본문에서 멤버 접근을 막는다.

## 다른 선택지
- 타입 매개변수를 호출 시그니처에 둘지(`<Type>(arg: Type) => Type`), 인터페이스에 둘지(`GenericIdentityFn<Type>`) 고른다. 앞은 호출할 때마다 타입이 정해지고, 뒤는 인터페이스를 쓰는 시점에 고정된다.
- 매개변수끼리 제약(`Key extends keyof Type`)을 걸면 `getProperty(x, "m")`처럼 없는 키를 컴파일 시점에 막는다.
- 인스턴스를 만드는 팩토리는 `create<Type>(c: { new (): Type }): Type`처럼 생성자 타입을 받는다.

## 위험
제네릭 클래스의 static 멤버는 타입 매개변수를 쓸 수 없고, 제네릭 enum·namespace는 만들 수 없다. 기본값은 제약을 만족해야 하므로 제약을 바꿀 때 기본값도 함께 확인한다.

## example

```ts
// any는 입력 타입과 출력 타입의 연결을 잃는다
function identityAny(arg: any): any {
  return arg;
}

// 제네릭: 호출한 쪽의 타입을 그대로 돌려준다
function identity<Type>(arg: Type): Type {
  return arg;
}
const a = identity<string>("hello"); // 직접 지정: string
const b = identity(42); // 인자에서 추론: number

// 제약: length가 있는 타입만 받는다
interface Lengthwise {
  length: number;
}
function loggingIdentity<Type extends Lengthwise>(arg: Type): Type {
  console.log(arg.length); // 제약 덕분에 쓸 수 있다
  return arg;
}
loggingIdentity("abc");
loggingIdentity({ length: 10, value: 3 });
// loggingIdentity(3); // 이렇게 쓰면 오류: number에는 length가 없다

// 타입 매개변수끼리 제약: 실제로 있는 키만 받는다
function getProperty<Type, Key extends keyof Type>(obj: Type, key: Key) {
  return obj[key];
}
const x = { a: 1, b: 2, c: 3 };
getProperty(x, "a");
// getProperty(x, "m"); // 오류: "m"은 x의 키가 아니다

// 제네릭 인터페이스: 응답 모양은 같고 데이터 타입만 다르다
interface ApiResponse<T> {
  success: boolean;
  data: T;
}
interface User {
  id: number;
  name: string;
}
const res: ApiResponse<User[]> = { success: true, data: [{ id: 1, name: "민지" }] };

// 제네릭 클래스
class Stack<Item> {
  private items: Item[] = [];
  push(item: Item) {
    this.items.push(item);
  }
  pop(): Item | undefined {
    return this.items.pop();
  }
}
const s = new Stack<number>();
s.push(1);

console.log(identityAny(1), a, b, res.data[0].name, s.pop());
```

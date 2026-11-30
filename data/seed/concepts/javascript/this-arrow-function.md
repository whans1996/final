---
name: this와 화살표 함수
category: javascript
difficulty: JUNIOR
reference: https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Functions/Arrow_functions
---

## summary

일반 함수의 `this`는 함수를 어떻게 호출했는지로 정해지고, 화살표 함수는 자기 `this`가 없어 둘러싼 스코프의 `this`를 그대로 쓴다. 콜백에서 바깥 `this`를 유지하려고 화살표 함수를 쓴다.

## body

## 핵심
- `obj.method()`처럼 메서드로 부르면 일반 함수의 `this`는 `obj`다. 그냥 함수로 부르면 객체를 가리키지 않는다.
- 화살표 함수는 자체 `this`, `arguments`, `super`가 없다. 정의된 위치의 바깥 `this`를 쓴다.
- 화살표 함수의 `this`는 `call`, `apply`, `bind`로 바꿀 수 없다.
- 표현식 본문은 결과를 바로 반환하고, 블록 본문 `{ }`은 `return`이 필요하다. 객체를 바로 반환하려면 `() => ({ id: 1 })`처럼 괄호로 감싼다.

## 주의
- 객체 메서드를 화살표 함수로 정의하면 `this`가 그 객체가 아니다. 메서드는 일반 함수(메서드 단축 문법)로 쓴다.
- 화살표 함수는 생성자로 쓸 수 없다. `new`로 부르면 TypeError가 난다.
- `callback || () => {}`는 SyntaxError다. `callback || (() => {})`처럼 괄호로 묶는다.

## summary-beginner

`this`는 "지금 이 일을 시킨 주인"을 가리키는 말이에요. 일반 함수는 부를 때마다 주인이 바뀌고, 화살표 함수는 태어난 곳의 주인을 계속 따라가요.

## summary-junior

일반 함수의 `this`는 호출 방식(`obj.f()`, `f.call(x)`, 일반 호출)으로 정해지고, 화살표 함수는 렉시컬 `this`를 쓰며 `bind`·`new`·`arguments`를 지원하지 않는다.

## summary-senior

화살표 함수는 `this`·`arguments` 바인딩을 없애 콜백에서 바깥 문맥을 잃는 문제를 풀었다. 대신 메서드·생성자·제너레이터로는 쓸 수 없고, 클래스 필드로 쓰면 인스턴스마다 함수가 새로 생긴다.

## body-beginner

회사에서 "이거 처리해 주세요"라는 쪽지를 받았다고 해 볼게요. 일반 함수는 쪽지를 누가 건넸는지에 따라 "주인(`this`)"이 달라져요. 팀장이 건네면 팀장 일, 동료가 건네면 동료 일이 되는 거죠.

화살표 함수는 자기만의 주인이 없어요. 대신 자기가 만들어진 자리의 주인을 그대로 따라가요. 그래서 `setTimeout` 같은 곳에 넘겨도 원래 주인을 잃지 않아요.

## 용어
- `this`: 함수 안에서 "지금 이 함수를 부른 대상"을 가리키는 특별한 이름
- 화살표 함수: `(a) => a + 1`처럼 `=>`로 쓰는 짧은 함수
- 콜백: 다른 함수에 넘겨서 나중에 불리게 하는 함수
- 메서드: 객체의 속성으로 들어 있는 함수

## 언제 보게 되나
AI가 쓴 코드에는 `items.map((i) => i.id)`, `setTimeout(() => { ... }, 300)`처럼 화살표 함수가 아주 많아요. Vue `<script setup>`에서는 `this`를 거의 쓰지 않지만, 옛 방식인 옵션 API나 클래스 코드를 보면 `this` 때문에 헷갈리는 일이 생겨요.

## body-junior

## 핵심
- 매개변수가 하나이고 단순한 이름이면 괄호를 생략할 수 있다. 없거나 여럿이거나, 기본값·구조 분해·나머지 매개변수가 있으면 괄호가 필요하다.
- 화살표 함수 안의 `arguments`는 둘러싼 일반 함수의 인수를 가리킨다. 보통은 `...args`(나머지 매개변수)를 쓴다.
- 화살표 함수에는 `prototype` 속성이 없고 `new.target`도 쓸 수 없다.
- `async (x) => { ... }`처럼 비동기 화살표 함수를 만들 수 있다.

## 순서
일반 함수 메서드 안에서 콜백을 넘길 때 `this`는 이렇게 흐른다.
1. `counter.start()`로 메서드를 부르면 `start` 안의 `this`는 `counter`다.
2. 안에서 `setTimeout(function () { this.count++ })`처럼 일반 함수를 넘기면, 그 함수는 나중에 일반 호출되어 `this`가 `counter`가 아니다.
3. 대신 `setTimeout(() => { this.count++ })`로 넘기면 화살표 함수가 1번의 `this`를 그대로 쓴다.

화살표 함수는 호출될 때가 아니라 정의된 위치에서 `this`를 가져오기 때문에, 누가 나중에 부르든 결과가 같다.

## 주의
- 객체 리터럴의 메서드나 `Object.defineProperty`의 getter를 화살표 함수로 쓰면 `this`가 객체를 가리키지 않는다.
- 매개변수 목록과 `=>` 사이에서 줄을 바꾸면 SyntaxError다.
- `() => { foo: 1 }`은 블록으로 읽혀 `undefined`를 반환한다.

## body-senior

## 설계 의도
화살표 함수는 짧은 문법과 함께 `this`·`arguments`·`super` 바인딩을 갖지 않는 쪽을 택했다. 그래서 바깥 메서드 안에서 만든 콜백이 별도 조치 없이 바깥 `this`를 쓴다. 그 대가로 메서드, 생성자, 제너레이터로는 쓸 수 없다.

## 다른 선택지
- 메서드: 객체·클래스의 메서드는 일반 메서드 문법으로 쓴다. 호출한 객체가 `this`가 된다.
- 클래스 필드 화살표 함수(`handleClick = () => {}`): 메서드를 떼어 넘겨도 `this`가 인스턴스에 고정된다. 다만 필드는 프로토타입이 아니라 인스턴스에 생기므로 인스턴스마다 함수와 클로저가 새로 만들어져 메모리를 더 쓴다.
- `bind`: 일반 함수의 `this`를 고정해야 할 때 쓴다. 화살표 함수에는 효과가 없다.

## 위험
AI 코드가 객체 리터럴 메서드를 화살표 함수로 바꿔 쓰면 `this.x`가 `undefined`가 되는 버그가 생긴다. 반대로 콜백을 일반 함수로 바꾸면 바깥 `this`를 잃는다. 리팩터링 때 함수 모양을 바꾸면 `this`를 쓰는 곳을 함께 확인한다.

## example

```js
const timer = {
  count: 0,
  // 메서드는 일반 함수 문법: this는 timer
  startWithArrow() {
    setTimeout(() => {
      this.count += 1; // 화살표 함수는 바깥(startWithArrow)의 this를 쓴다
      console.log("arrow:", this.count); // 1
    }, 10);
  },
  startWithFunction() {
    setTimeout(function () {
      // 일반 함수로 나중에 불리므로 this가 timer가 아니다
      console.log("function:", this === timer); // false
    }, 10);
  },
  // 이렇게 쓰면 안 된다: 화살표 함수 메서드의 this는 timer가 아니다
  badReset: () => {
    return typeof this;
  },
};

timer.startWithArrow();
timer.startWithFunction();
console.log(timer.badReset());

// 객체를 바로 반환할 때는 괄호로 감싼다
const toOption = (user) => ({ value: user.id, label: user.name });
console.log(toOption({ id: 1, name: "민지" }));

// 클래스 필드 화살표 함수: 떼어 넘겨도 this가 인스턴스에 고정된다
class Clicker {
  clicks = 0;
  handle = () => {
    this.clicks += 1;
    return this.clicks;
  };
}
const c = new Clicker();
const { handle } = c;
console.log(handle(), handle()); // 1 2

// new로 부르면 오류: TypeError (화살표 함수는 생성자가 아니다)
// const Bad = () => {}; new Bad();
```

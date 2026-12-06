---
name: this와 화살표 함수
category: javascript
difficulty: JUNIOR
reference: https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Functions/Arrow_functions
---

## summary

일반 함수 안의 `this`는 함수를 부르는 방식에 따라 매번 정해진다. 화살표 함수에는 자기 `this`가 없어서 자신을 감싼 코드의 `this`를 그대로 쓰므로, 메서드 안에서 넘기는 콜백에 알맞다.

## body

## 핵심
- 일반 함수의 `this`는 호출 모양으로 정해진다. `progress.advance()`처럼 점 앞 객체와 함께 부르면 그 객체, `new`로 부르면 새로 만든 객체, `call`·`apply`·`bind`를 쓰면 넘긴 값이 된다.
- 점 앞 객체 없이 그냥 부르면 엄격 모드(클래스 본문·모듈 포함)에서는 `this`가 `undefined`이고, 엄격 모드가 아니면 전역 객체다.
- 화살표 함수는 `this`·`arguments`·`super`를 따로 만들지 않고, 정의된 자리의 바깥 값을 읽는다. 그래서 `call`·`bind`로 넘긴 `this`도 무시된다.
- 화살표 함수는 생성자가 될 수 없다. `new`로 부르면 TypeError가 난다.

## 주의
- 객체 리터럴의 메서드를 화살표 함수로 적으면 `this`가 그 객체가 아니다. 메서드는 `advance(step) { ... }` 같은 메서드 문법으로 쓰는 편이 좋다.
- 본문이 `{`로 시작하면 블록으로 읽힌다. 객체를 바로 돌려주려면 `(card) => ({ id: card.id })`처럼 소괄호로 감싼다.
- `onDone || () => {}`는 문법 오류다. `onDone || (() => {})`처럼 화살표 함수 전체를 괄호로 묶는다.

## summary-beginner

`this`는 함수 안에서 "나를 부른 주인"을 가리키는 말이에요. 일반 함수는 부를 때마다 주인을 새로 확인하고, 화살표 함수는 주인을 따로 정하지 않고 자기를 만든 바깥 함수의 주인을 빌려 써요.

## summary-junior

일반 함수의 `this`는 호출 방식(메서드 호출, `new`, `call`·`bind`, 단순 호출)으로 정해진다. 화살표 함수는 바깥 스코프의 `this`를 쓰고 `call`·`bind`로 바꿀 수 없으며 생성자로 쓸 수 없다. 메서드 안 타이머·이벤트 콜백에 알맞다.

## summary-senior

화살표 함수는 `this` 결정을 호출 시점에서 정의 위치로 옮긴 함수다. 콜백이 바깥 문맥을 잃는 문제는 사라지지만, 메서드·생성자로는 쓸 수 없고 클래스 필드에 두면 인스턴스마다 함수가 따로 생긴다는 비용이 있다.

## body-beginner

함수를 부를 때 앞에 붙는 이름을 이름표라고 생각해 보세요. `progress.advance(30)`이라고 부르면 이름표가 `progress`라서, 일반 함수 안의 `this`는 `progress`가 돼요. 이름표 없이 `advance(30)`처럼 함수만 떼어 부르면 `this`가 비어 버려요.

화살표 함수는 이름표를 아예 보지 않아요. 자기를 감싼 바깥 함수가 받은 `this`를 그대로 가져다 써요. 그래서 예제의 `labelSteps`처럼 메서드 안에서 `map`에 화살표 함수를 넘기면, `map`이 그 함수를 부를 때도 `this`가 여전히 `progress`예요. 같은 자리에 일반 함수를 넘기면 `map`이 이름표 없이 부르니 `progress`를 잃어요.

## 용어
- `this`: 함수 안에서 "지금 이 함수를 부른 대상"을 가리키는 특별한 이름
- 화살표 함수: `(card) => card.id`처럼 `=>`로 짧게 쓰는 함수
- 메서드: 객체 안에 들어 있는 함수
- 콜백: 다른 함수에 넘겨서 나중에 대신 불러 달라고 맡기는 함수
- 타이머: `setTimeout`처럼 정해 둔 시간 뒤에 콜백을 부르는 기능

## 이게 왜 필요해요?
`this`를 잃으면 `this.percent` 같은 값이 `undefined`가 되거나 오류가 나요. 어떤 함수 모양을 쓰느냐에 따라 `this`가 달라진다는 것을 알면 이런 버그를 코드만 보고 찾을 수 있어요.

## body-junior

## 핵심
- 화살표 함수는 정의될 때 바깥 함수의 `this`를 읽어 둔다. 예제의 `makeLabeler.call({ label: '퀴즈' })`가 돌려준 함수는 나중에 `call({ label: '복습' })`로 불러도 `퀴즈`를 돌려준다.
- 매개변수가 이름 하나뿐이면 괄호를 생략할 수 있다. 매개변수가 없거나 둘 이상이거나 기본값·구조 분해·나머지 매개변수를 쓰면 괄호가 필요하다.
- 화살표 함수 안에서 인수 목록이 필요하면 `arguments` 대신 `(...args) => ...`처럼 나머지 매개변수를 쓴다.
- 화살표 함수에는 `prototype` 속성이 없다. `async (id) => { ... }`처럼 비동기 함수로는 만들 수 있다.

## 순서
예제의 `progress.labelSteps(['파일 읽기', '개념 추출'])`에서 `this`는 이렇게 이어진다.
1. 점 앞 객체와 함께 불렀으므로 `labelSteps` 안의 `this`는 `progress`다.
2. `map`에 넘기는 화살표 함수가 이 자리에서 만들어지며 1번의 `this`를 바깥 값으로 잡는다.
3. `map`이 요소마다 콜백을 부른다. 화살표 함수는 부르는 방식을 보지 않으므로 `this.label`이 `'분석'`이다.

`labelStepsBroken`은 2번에서 일반 함수를 넘겨, 3번에서 `map`이 정한 `this`를 받는다. `map`에 둘째 인자를 주지 않았고 모듈은 엄격 모드라 그 값은 `undefined`다. 타이머(`setTimeout`)나 이벤트 처리기에 넘기는 콜백도 같은 이유로 화살표 함수를 쓴다.

## 주의
- 클래스 메서드를 `const { reset } = timer`처럼 떼어 부르면 클래스 본문이 엄격 모드라 `this`가 `undefined`가 되어 TypeError가 난다. `reset.call(timer)`나 `bind`로 대상을 정해 준다.
- 매개변수 목록과 `=>` 사이에서 줄을 바꾸면 문법 오류다.

## body-senior

## 설계 판단
`this`를 호출 방식으로 정하면 같은 함수를 여러 객체가 메서드로 나눠 쓸 수 있다. 대신 함수를 값으로 떼어 넘기는 순간 대상이 사라진다. 화살표 함수는 이 둘 중 콜백 쪽에 맞춰, 바인딩을 만들지 않고 바깥 스코프를 읽는 함수로 설계되었다. 그래서 두 함수 모양은 대체재가 아니라 역할이 나뉜 도구로 보는 편이 맞다.

## 대가
- 클래스 필드 화살표 함수(`tick = () => {}`)는 떼어 넘겨도 `this`가 인스턴스에 묶이지만, 프로토타입이 아니라 인스턴스마다 새 함수가 생긴다. 인스턴스가 많으면 메모리가 늘고, 상속에도 어긋난다. 프로토타입에 없으니 하위 클래스에서 `super.tick()`을 부르면 TypeError가 나고, 하위 클래스가 같은 이름의 메서드를 정의해도 인스턴스에 붙은 필드에 가려진다.
- 화살표 함수에는 `prototype`이 없고 생성자로 쓸 수 없으므로, 나중에 `new`로 쓸 가능성이 있는 함수에는 맞지 않는다.

## 다른 선택지
- 프로토타입 메서드 + 넘기는 쪽에서 `bind`: 함수는 하나로 두고, 콜백으로 넘길 때만 대상을 고정한다.
- 콜백 자리에서 감싸기(`() => timer.reset()`): 메서드 정의는 그대로 두고 호출하는 쪽에서 대상을 명시한다.

## example

```js
const progress = {
  label: '분석',
  percent: 0,
  // 메서드 문법: 점 앞 객체(progress)가 this
  advance(step) {
    this.percent += step;
    return `${this.label} ${this.percent}%`;
  },
  // 화살표 콜백은 labelSteps의 this를 그대로 쓴다
  labelSteps(steps) {
    return steps.map((step) => `${this.label}: ${step}`);
  },
  // 일반 함수 콜백은 map이 정한 this를 받는다 (모듈은 엄격 모드라 undefined)
  labelStepsBroken(steps) {
    return steps.map(function (step) {
      return this === undefined ? `this 없음: ${step}` : step;
    });
  },
};

console.log(progress.advance(30)); // 분석 30%
console.log(progress.labelSteps(['파일 읽기', '개념 추출'])); // [ '분석: 파일 읽기', '분석: 개념 추출' ]
console.log(progress.labelStepsBroken(['파일 읽기'])); // [ 'this 없음: 파일 읽기' ]

// 화살표 함수의 this는 call로 바뀌지 않는다
function makeLabeler() {
  return () => this.label;
}
const labeler = makeLabeler.call({ label: '퀴즈' });
console.log(labeler.call({ label: '복습' })); // 퀴즈

// 객체를 바로 돌려줄 때는 소괄호로 감싼다
const toChip = (card) => ({ id: card.id, text: card.name });
console.log(toChip({ id: 3, name: '클로저' })); // { id: 3, text: '클로저' }

class QuizTimer {
  remaining = 3;
  // 클래스 필드 화살표 함수: 인스턴스마다 생기고 this가 고정된다
  tick = () => {
    this.remaining -= 1;
    return this.remaining;
  };
  // 프로토타입 메서드: 떼어 부르면 this를 잃는다
  reset() {
    this.remaining = 3;
  }
}
const timer = new QuizTimer();
const { tick, reset } = timer;
console.log(tick(), tick()); // 2 1
try { reset(); } catch (e) { console.log(e.constructor.name); } // TypeError : 클래스 본문은 엄격 모드
reset.call(timer);
console.log(timer.remaining); // 3

const Arrow = () => {};
try { new Arrow(); } catch (e) { console.log(e.constructor.name); } // TypeError : 생성자가 아니다
```

---
name: 프로토타입과 프로토타입 체인
category: javascript
difficulty: JUNIOR
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Inheritance_and_the_prototype_chain
prereq: JavaScript 클래스 문법
---

## summary

자바스크립트 객체는 각자 프로토타입이라는 다른 객체를 가리키는 숨은 연결을 가진다. 속성을 읽을 때 자기 속성에 없으면 프로토타입, 그 프로토타입의 프로토타입 순서로 `null`에 닿을 때까지 찾아 올라가며, 클래스 상속도 이 연결 위에서 동작한다.

## body

## 핵심
- 모든 객체는 내부 슬롯 `[[Prototype]]`으로 다른 객체(또는 `null`)를 가리킨다. 읽을 때는 `Object.getPrototypeOf(obj)`를 쓴다.
- 속성을 읽으면 자기 속성 → 프로토타입 → 그 위 프로토타입 순서로 찾고, 끝까지 없으면 `undefined`다.
- 자기 속성에 같은 이름을 두면 위쪽 값을 가린다(섀도잉). 속성에 값을 대입하면 setter가 없는 한 항상 자기 속성이 생긴다.
- 상속받은 메서드를 불러도 `this`는 프로토타입이 아니라 메서드를 꺼낸 객체를 가리킨다.
- `new`로 만든 객체의 프로토타입은 생성자 함수의 `prototype` 속성이다. `class B extends A`는 `B.prototype`의 프로토타입을 `A.prototype`으로 잇는 것과 같은 사슬을 만든다.

## 주의
- `obj.__proto__` 접근자는 비표준·사용 중단 기능이다. 읽기는 `Object.getPrototypeOf`, 만들 때 지정은 `Object.create`나 `class ... extends`를 쓴다.
- 이미 만든 객체의 프로토타입을 `Object.setPrototypeOf`로 바꾸면 엔진 최적화가 깨질 수 있다. 프로토타입은 생성할 때 정한다.
- `Array.prototype` 같은 내장 프로토타입에 메서드를 덧붙이지 않는다. 나중에 같은 이름의 표준 기능이 생기면 충돌한다.

## summary-beginner

객체가 모르는 것을 물어보면 자기 부모 객체에게 물어보고, 부모도 모르면 그 부모에게 물어봐요. 이렇게 이어진 줄을 프로토타입 체인이라고 해요. 배열에서 `map`을 쓸 수 있는 것도 이 줄 덕분이에요.

## summary-junior

속성 조회는 자기 속성 → `[[Prototype]]` → … → `null` 순서다. `new`로 만든 인스턴스의 프로토타입은 생성자의 `prototype`이고, `extends`는 이 사슬을 한 칸 더 잇는다. 자기 속성만 확인할 때는 `Object.hasOwn`을 쓴다.

## summary-senior

클래스는 별도의 상속 모델이 아니라 생성자와 프로토타입 위의 문법이다. 위임 기반이라 메서드는 인스턴스마다 복사되지 않고 공유되지만, 긴 사슬과 없는 속성 조회는 사슬 끝까지 걷는 비용을 낸다.

## body-beginner

반 친구에게 모르는 걸 물어봤는데 친구도 모르면 선생님께, 선생님도 모르면 교감 선생님께 물어보는 장면을 떠올려 보세요. 자바스크립트 객체도 비슷해요. 객체에 없는 속성을 읽으면 그 객체가 연결해 둔 다른 객체(프로토타입)에서 찾아요. 거기도 없으면 그 위로 계속 올라가고, 끝까지 없으면 `undefined`를 돌려줘요.

그래서 `[1, 2, 3].map(...)`을 쓸 수 있어요. 배열 하나하나가 `map`을 들고 있는 게 아니라, 모든 배열이 함께 가리키는 `Array.prototype`에 `map`이 있어서 거기서 찾아 쓰는 거예요.

## 용어
- 프로토타입: 객체가 연결해 둔 다른 객체예요. 없는 속성을 찾을 때 여기를 봐요.
- 프로토타입 체인: 프로토타입이 줄줄이 이어진 길이에요. 맨 끝은 `null`이에요.
- 자기 속성: 객체가 직접 가진 속성이에요. 프로토타입에서 빌려 온 것과 구분해요.
- 섀도잉: 객체가 위쪽과 같은 이름의 속성을 직접 가져서 위쪽 값이 가려지는 거예요.

## 언제 보게 되나
개발자 도구에서 객체를 펼치면 맨 아래 `[[Prototype]]` 항목이 보여요. 그걸 펼치면 그 객체가 빌려 쓰는 메서드들이 나와요.

## body-junior

## 핵심
- 생성자 함수의 `prototype` 속성은 그 함수로 만든 인스턴스의 프로토타입이 된다. 기본으로 `constructor` 속성이 함수 자신을 가리킨다.
- 함수 자신의 `[[Prototype]]`(보통 `Function.prototype`)과 함수의 `prototype` 속성은 다른 것이다. 헷갈리기 쉬운 지점이다.
- `Object.create(proto)`는 지정한 프로토타입을 가진 새 객체를 만든다. `Object.create(null)`은 프로토타입이 없는 객체를 만든다.
- 객체 리터럴의 `{ __proto__: proto }` 키는 표준 문법으로, 생성 시점에 프로토타입을 정한다. 이것은 사용 중단된 `obj.__proto__` 접근자와 다르다.

## 순서 (예제의 `quiz.describe()`)
1. `quiz` 자기 속성에서 `describe`를 찾는다. 없다.
2. `Object.getPrototypeOf(quiz)`인 `Quiz.prototype`에서 찾는다. 없다.
3. 그 위 `StudyItem.prototype`에서 찾는다. 있다. 이 함수를 `this = quiz`로 실행한다.
4. 함수 안의 `this.title`은 `quiz`의 자기 속성에서 바로 찾는다.

## 주의
- `for...in`은 상속받은 열거 가능 속성까지 돈다. 자기 속성만 다루려면 `Object.keys`나 `Object.hasOwn(obj, key)`를 쓴다.
- 값이 `undefined`인지로 속성 존재를 판단하면 안 된다. 속성이 있으면서 값이 `undefined`일 수 있다.
- `Constructor.prototype`을 통째로 새 객체로 바꾸면 이미 만든 인스턴스는 옛 객체를 계속 가리키고 `constructor`도 사라진다.

## body-senior

## 설계 판단
- 자바스크립트의 상속은 복사가 아니라 위임이다. 메서드를 프로토타입 하나에 두고 모든 인스턴스가 공유하므로 인스턴스가 많아도 함수는 하나다. 반대로 인스턴스마다 메서드를 따로 만들면 같은 일을 하는 함수가 인스턴스 수만큼 생겨 중복이다.
- `class`는 이 모델 위의 문법이다. 프로토타입으로 직접 대응하는 방법이 없는 것은 비공개 요소(`#field`) 정도다.

## 성능과 위험
- 사슬 위쪽에 있는 속성일수록 찾는 비용이 들고, 없는 속성 조회는 항상 사슬 끝까지 간다. 성능이 중요한 경로에서는 사슬을 짧게 둔다.
- 생성 뒤 `Object.setPrototypeOf`로 프로토타입을 바꾸면 엔진이 최적화를 되돌릴 수 있다. 생성 시점에 `Object.create`·리터럴 `__proto__`·`extends`로 정한다.
- 내장 프로토타입 확장은 미래 표준과 이름이 겹칠 위험이 있다. 이런 확장이 SmooshGate 같은 사고로 이어진 적이 있고, 언어가 발전하는 데도 걸림돌이 된다. 허용할 만한 경우는 새 표준 기능을 오래된 엔진에 채워 넣는 폴리필 정도다.

## 다른 선택지
- 키를 그대로 쓰는 사전 객체가 필요하면 `Object.create(null)`이나 `Map`을 쓰면 `toString` 같은 상속 속성과 이름이 섞이지 않는다.

## diagram
flowchart LR
  Q[quiz 인스턴스: title] --> QP[Quiz.prototype: grade]
  QP --> SP[StudyItem.prototype: describe]
  SP --> OP[Object.prototype: toString]
  OP --> N[null]

## practice
- 객체가 가진 메서드가 어디서 왔는지 궁금하면 개발자 도구에서 `[[Prototype]]`을 펼쳐 사슬을 따라간다.
- 객체를 키-값 사전으로 쓸 때 `in` 연산자는 상속 속성도 참으로 보므로 `Object.hasOwn`이나 `Map`을 쓴다.
- 내장 객체에 메서드를 붙이는 코드는 리뷰에서 일반 함수나 모듈 유틸로 바꾸자고 제안한다.
- 성능이 중요한 경로에서 상속 단계가 깊어지면 사슬이 길어진다는 점을 기억하고, 필요한 기능을 가진 객체를 필드로 두는 조합 방식과 비교한다.

## interview
- **Q. 프로토타입 체인이 무엇인가요?**
  - 객체가 가리키는 프로토타입이 줄줄이 이어진 구조다. 속성을 읽을 때 자기 속성에 없으면 이 사슬을 따라 `null`까지 찾아 올라간다.
- **Q. 클래스 상속과 프로토타입은 어떤 관계인가요?**
  - 클래스는 프로토타입 위의 문법이다. `extends`는 자식의 `prototype` 객체가 부모의 `prototype` 객체를 가리키게 이어 준다.
- **Q. 자기 속성인지 어떻게 확인하나요?**
  - `Object.hasOwn(obj, key)`를 쓴다. `in`이나 `for...in`은 상속받은 속성까지 포함한다.

## example

```js
class StudyItem {
  constructor(title) {
    this.title = title;
  }
  describe() {
    return `학습 항목: ${this.title}`;
  }
}

class Quiz extends StudyItem {
  grade(answer) {
    return answer === '정답' ? '맞았어요' : '다시 풀어 봐요';
  }
}

const quiz = new Quiz('프로토타입 체인');

// 사슬 따라가기
console.log(Object.getPrototypeOf(quiz) === Quiz.prototype); // true
console.log(Object.getPrototypeOf(Quiz.prototype) === StudyItem.prototype); // true
console.log(Object.getPrototypeOf(StudyItem.prototype) === Object.prototype); // true
console.log(Object.getPrototypeOf(Object.prototype)); // null

// describe는 StudyItem.prototype에서 찾지만 this는 quiz다
console.log(quiz.describe()); // 학습 항목: 프로토타입 체인
console.log(Object.hasOwn(quiz, 'title')); // true
console.log(Object.hasOwn(quiz, 'describe')); // false
console.log('describe' in quiz); // true : in은 상속 속성도 본다

// 섀도잉: 자기 속성이 위쪽 메서드를 가린다
quiz.describe = () => '이 퀴즈만 다른 설명';
console.log(quiz.describe()); // 이 퀴즈만 다른 설명
console.log(new Quiz('다른 퀴즈').describe()); // 학습 항목: 다른 퀴즈

// 생성할 때 프로토타입 지정하기
const base = { hello() { return `안녕, ${this.name}`; } };
const learner = Object.create(base);
learner.name = '학습자';
console.log(learner.hello()); // 안녕, 학습자

const dict = Object.create(null); // 상속 속성이 없는 사전
console.log('toString' in dict); // false
```

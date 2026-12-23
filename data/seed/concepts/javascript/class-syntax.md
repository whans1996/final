---
name: JavaScript 클래스 문법
category: javascript
difficulty: JUNIOR
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Using_classes
prereq: this와 화살표 함수
---

## summary

클래스는 객체가 가질 데이터(필드)와 동작(메서드)을 한 블록에 적어 두고 `new`로 같은 구조의 객체를 찍어 내는 문법이다. 내부적으로는 프로토타입 상속 위에서 동작하며 `#` 비공개 필드, `static` 멤버, `extends` 상속을 함께 제공한다.

## body

## 핵심
- `new 클래스이름(...)`을 실행하면 빈 인스턴스가 만들어지고 필드 초깃값이 채워진 뒤 `constructor`가 돈다. `constructor` 안의 `this`가 그 인스턴스다.
- 클래스 본문에 적은 메서드는 인스턴스마다 복사되지 않고 프로토타입 한 곳에 있어 모든 인스턴스가 함께 쓴다.
- `get 이름()`·`set 이름(v)` 접근자는 메서드를 속성처럼 읽고 쓰게 한다. 계산값이나 대입 검증에 쓴다.
- 이름이 `#`으로 시작하는 필드·메서드는 그 클래스 본문 안에서만 쓸 수 있다. 밖에서 쓰면 코드를 실행하기 전에 문법 오류가 난다.
- `static`이 붙은 멤버는 인스턴스가 아니라 클래스 자신에 붙는다.
- 클래스를 `new` 없이 함수처럼 부르면 `TypeError`가 난다.

## 주의
- 파생 클래스 `constructor`에서는 `super(...)`를 부르기 전에 `this`를 쓸 수 없다. 쓰면 `ReferenceError`다.
- getter만 있는 속성에 값을 넣으면 엄격 모드(모듈과 클래스 본문 포함)에서는 `TypeError`, 엄격 모드가 아니면 조용히 무시된다.

## summary-beginner

클래스는 시험지 양식 같아요. 양식(클래스)을 한 번 만들어 두면 `new`를 쓸 때마다 같은 칸을 가진 새 시험지(객체)가 나오고, 칸에 적는 내용은 시험지마다 달라요.

## summary-junior

`class` 본문에 공개 필드·`#` 비공개 필드·메서드·`get`/`set` 접근자·`static` 멤버를 선언하고, `constructor`로 인스턴스를 초기화한다. `extends`로 물려받으며 파생 `constructor`는 `this`보다 `super()`를 먼저 부른다.

## summary-senior

클래스는 프로토타입 상속을 읽기 쉬운 선언 문법으로 정리한 것이고, `#` 필드는 언어 차원의 진짜 은닉을 준다. 그 대가로 은닉한 값은 테스트·디버깅에서도 공개 메서드로만 볼 수 있고, 상속 계층이 깊어질수록 바꾸기 어려워진다.

## body-beginner

퀴즈 화면을 만든다고 해 볼게요. 퀴즈를 풀 때마다 "어떤 개념인지", "몇 문제 맞혔는지" 같은 같은 칸이 필요해요. 이 칸들과 "답을 기록한다" 같은 동작을 한 번에 적어 둔 양식이 클래스예요.

`new QuizSession("클로저")`라고 쓰면 양식대로 새 퀴즈 기록 하나가 만들어져요. 이때 `constructor`가 먼저 실행돼서 받은 개념 이름을 이 기록에 적어 둬요. 기록을 여러 개 만들어도 서로 섞이지 않아요.

답안 목록처럼 밖에서 함부로 고치면 안 되는 칸은 이름 앞에 `#`을 붙여요. 그러면 클래스 안의 코드만 그 칸을 만질 수 있고, 바깥에서는 `answer()` 같은 정해진 방법으로만 바꿀 수 있어요.

## 용어
- 클래스: 객체를 만드는 양식이에요.
- 인스턴스: 클래스로 만든 객체 하나하나예요.
- 필드: 인스턴스가 가진 값을 담는 칸이에요.
- 메서드: 클래스 안에 적은 함수예요. 인스턴스의 동작이 돼요.
- `constructor`: 인스턴스를 만들 때 맨 처음 한 번 실행되는 준비 함수예요.
- `this`: 지금 다루는 바로 그 인스턴스를 가리키는 말이에요.
- 상속: 이미 있는 클래스를 바탕으로 기능을 더한 새 클래스를 만드는 것이에요.

## 언제 보게 되나
에러 종류를 나누려고 `class ApiError extends Error`처럼 쓰는 코드, API 호출을 한데 묶은 서비스 객체, 프론트엔드 상태를 다루는 객체에서 만나게 돼요.

## body-junior

## 핵심
- 필드 선언(`status = "READY"`)은 인자와 상관없는 초깃값에 쓰고, 인자로 받는 값은 `constructor`에서 `this`에 넣는다. 비공개 필드는 본문에 먼저 선언해야 쓸 수 있다.
- `#필드 in 값`은 그 값이 이 클래스로 만든 객체인지 오류 없이 확인한다. 다른 객체의 비공개 필드를 읽기 전에 거르는 데 쓴다.
- 같은 클래스 안이라면 다른 인스턴스의 비공개 필드도 읽을 수 있다.
- `static` 메서드 안의 `this`는 호출한 클래스다. `new this(...)`로 만들면 파생 클래스에서 불렀을 때 파생 클래스 인스턴스가 나온다.

## 순서
`new TimedQuizSession("JSON", 30)`을 실행하면:
1. 파생 클래스 `constructor`가 시작된다. 아직 `this`는 준비되지 않았다.
2. `super("JSON")`이 부모 `constructor`를 실행한다. 이때 부모 필드(`#answers`, `status`)가 채워지고 `this`가 생긴다.
3. 이어서 파생 클래스의 필드(`#limitSec`)가 초기화된다.
4. `super` 뒤의 코드가 `this.#limitSec = 30`을 실행하고, 끝나면 그 인스턴스가 `new`의 결과가 된다.

`this`가 부모 쪽에서 만들어지기 때문에, 언어가 `super()` 이전의 `this` 사용을 막는다.

## 주의
- 메서드를 `constructor` 안에서 `this.summary = function () {}`로 만들면 인스턴스마다 함수가 새로 생긴다. 공유할 동작은 본문에 메서드로 둔다.
- 메서드를 이벤트 핸들러로 떼어 넘기면 `this`가 사라진다. 화살표 함수로 감싸거나 `bind`로 묶는다.

## body-senior

## 설계 의도
클래스는 새 객체 모델이 아니다. 메서드는 여전히 프로토타입에 붙고, 클래스로 쓴 코드는 생성자 함수와 프로토타입으로 바꿔 쓸 수 있다. 문법만 다른 객체지향 언어 사용자에게 익숙하게 맞춰 계층 구조를 선언적으로 읽히게 했다.

`#` 필드는 이름이 문법에 박혀 있어 엔진이 실행 전에 모든 사용처를 확인할 수 있다. 그래서 바깥 접근이 런타임 우회 없이 막히고, 공개 메서드의 동작만 지키면 내부 필드를 바꿔도 사용하는 쪽이 깨지지 않는다.

## 대가
- 은닉이 강한 만큼 테스트에서 내부 상태를 직접 확인할 수 없다. 공개 getter나 결과 메서드로 검증할 수 있게 설계해 둔다.
- `extends` 계층이 깊어지면 부모를 바꿀 때 영향 범위를 가늠하기 어렵다. 공통 기능이 두세 클래스에만 필요하면 상속보다 함수나 객체를 넘겨 조합하는 편이 바꾸기 쉽다.

## 다른 선택지
- 팩토리 함수 + 클로저: `createQuizSession()`이 객체를 돌려주고 비공개 값은 함수 지역 변수로 둔다. `this` 문제가 없지만 메서드를 인스턴스마다 새로 만든다.
- 평범한 객체 + 모듈 함수: 상태가 단순한 데이터라면 클래스 없이 객체와 그것을 받는 함수로도 충분하고, JSON으로 주고받을 때 변환이 필요 없다.

## 위험
AI가 만든 코드에서 `constructor` 끝에 `return { ... }`가 보이면 의심한다. 객체를 돌려주는 순간 `new`는 그 객체를 내놓으므로, 그때까지 `this`에 채운 필드와 프로토타입 메서드가 모두 사라진 엉뚱한 결과가 나온다. 다른 모양의 객체가 필요하면 `static` 팩토리 메서드(예제의 `fromApi`)로 만든다.

## example

```js
class QuizSession {
  static MAX_QUESTIONS = 3; // 클래스 자신에 붙는 값
  #answers = []; // 비공개 필드: 클래스 밖에서 접근 불가
  status = "READY"; // 공개 필드

  constructor(conceptName) {
    this.conceptName = conceptName;
  }

  answer(isCorrect) {
    if (this.#answers.length >= QuizSession.MAX_QUESTIONS) throw new RangeError("문항 수 초과");
    this.#answers.push(isCorrect);
    this.status = "IN_PROGRESS";
  }

  get correctCount() {
    return this.#answers.filter(Boolean).length;
  }

  isAheadOf(other) {
    if (!(#answers in other)) return false; // QuizSession이 아니면 거른다
    return this.#answers.length > other.#answers.length; // 같은 클래스라 읽을 수 있다
  }

  summary() {
    return `${this.conceptName} ${this.correctCount}/${this.#answers.length}`;
  }

  static fromApi(dto) {
    const s = new this(dto.conceptName); // this = 호출한 클래스
    dto.answers.forEach((a) => s.answer(a));
    return s;
  }
}

class TimedQuizSession extends QuizSession {
  #limitSec;
  constructor(conceptName, limitSec) {
    super(conceptName); // this를 쓰기 전에 먼저
    this.#limitSec = limitSec;
  }
  summary() {
    return `${super.summary()} (제한 ${this.#limitSec}초)`;
  }
}

const s = QuizSession.fromApi({ conceptName: "클로저", answers: [true, false, true] });
console.log(s.summary(), s.status); // 클로저 2/3 IN_PROGRESS
const t = new TimedQuizSession("JSON", 30);
t.answer(true);
console.log(t.summary()); // JSON 1/1 (제한 30초)
console.log(s.isAheadOf(t), s.isAheadOf({ conceptName: "가짜" })); // true false
try {
  s.correctCount = 99; // getter만 있는 속성 (모듈은 엄격 모드)
} catch (e) {
  console.log(e.name); // TypeError
}
// QuizSession("JSON") → new 없이 부르면 TypeError
// s.#answers → 클래스 밖에서 쓰면 실행 전 SyntaxError
```

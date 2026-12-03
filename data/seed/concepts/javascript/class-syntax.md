---
name: JavaScript 클래스 문법
category: javascript
difficulty: JUNIOR
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Using_classes
---

## summary

JavaScript 클래스는 `constructor`·메서드·필드를 한곳에 모아 같은 모양의 객체를 만드는 문법이다. 기존 프로토타입 상속 위에 얹은 추상화이며, `#` 비공개 필드, `static`, `extends`·`super`를 지원한다.

## body

## 핵심
- `new Color(255, 0, 0)`처럼 `new`로 호출하면 `constructor`가 실행되고, 그 안의 `this`는 새로 만들어진 인스턴스를 가리킨다. 클래스를 `new` 없이 부르면 TypeError다.
- 클래스 본문에 선언한 메서드는 인스턴스에 자동으로 붙는다. `get`·`set` 접근자를 쓰면 메서드를 속성처럼 읽고 쓸 수 있다.
- `#values` 같은 비공개 필드는 클래스 밖에서 쓰면 실행 전에 문법 오류가 난다. 같은 클래스라면 다른 인스턴스의 비공개 필드에도 접근할 수 있다.
- `static`을 붙인 메서드·필드는 인스턴스가 아니라 클래스 자체에 붙는다(`Color.isValid(...)`).
- `extends`로 파생 클래스를 만들고, 파생 클래스의 constructor에서는 `this`를 쓰기 전에 `super(...)`를 호출해야 한다.

## 주의
- constructor에서 값을 반환하지 않는다. 원시값이 아닌 값을 반환하면 그 값이 `new`의 결과가 되고 `this`는 버려진다.
- getter만 있고 setter가 없는 접근자에 대입해도 값은 바뀌지 않는다.
- 비공개 필드는 같은 이름으로 두 번 선언하거나 `delete this.#x`로 지울 수 없다. 둘 다 문법 오류다.

## summary-beginner

클래스는 붕어빵 틀 같아요. 틀(클래스)을 한 번 만들어 두면 `new`로 같은 모양의 붕어빵(객체)을 계속 찍어 낼 수 있고, 틀에 적은 기능을 모든 붕어빵이 함께 써요.

## summary-junior

`class`는 `constructor`로 인스턴스를 초기화하고, 본문의 메서드·`get`/`set` 접근자·`#` 비공개 필드·`static` 멤버를 정의한다. `extends`로 상속하고 `super()`·`super.method()`로 부모를 부른다.

## summary-senior

클래스는 프로토타입 상속을 다른 객체지향 언어에 가까운 문법으로 감싼 추상화다. `#` 필드로 밖에서 꺼낼 방법이 전혀 없는 강한 은닉을 얻는 대신, 공개 메서드가 없으면 디버깅·테스트에서도 그 값에 접근할 수 없다.

## body-beginner

붕어빵 가게를 떠올려 보세요. 틀(클래스)에는 "팥을 넣는다", "반으로 접는다" 같은 방법이 정해져 있고, 반죽을 부을 때마다(`new`) 새 붕어빵(인스턴스)이 나와요. 붕어빵마다 속 재료는 달라도 만드는 방법은 틀에 한 번만 적어 두면 돼요.

`constructor`는 붕어빵이 막 나올 때 한 번 실행되는 준비 단계예요. 여기서 받은 값을 `this`에 담아 두면, 그 붕어빵만의 정보가 돼요. 이름 앞에 `#`을 붙인 필드는 틀 안에서만 만질 수 있는 비밀 재료예요.

## 용어
- 클래스: 같은 모양의 객체를 만드는 틀
- 인스턴스: 클래스로 만든 객체 하나하나
- `constructor`: 인스턴스를 만들 때 처음 실행되는 함수
- `this`: 지금 만들어지거나 사용 중인 그 인스턴스
- 메서드: 클래스 안에 정의한 함수
- 상속(`extends`): 다른 클래스의 기능을 물려받아 새 클래스를 만드는 것

## 언제 보게 되나
JavaScript에 내장된 `Date`도 클래스라서 `new Date()`로 써 왔어요. 직접 만든 클래스는 API 호출을 묶은 서비스 객체나 에러 종류를 나눈 클래스에서 보게 돼요.

## body-junior

## 핵심
- 필드는 `myField = "foo"`처럼 본문에 선언하고, constructor 인자와 무관한 초깃값을 줄 때 쓴다. `#values;`처럼 비공개 필드는 반드시 본문에 먼저 선언한다.
- `#values in other`로 다른 객체가 이 클래스의 비공개 필드를 가졌는지 확인할 수 있다. 예제의 `redDifference`는 이 검사로 Color가 아닌 값을 걸러 TypeError를 던진다.
- 접근자 `get red()`·`set red(v)`를 두면 `color.red = 0`처럼 속성 대입 모양으로 검증 코드를 거치게 할 수 있다.
- `extends`를 쓰면 static 메서드도 상속되어 `super.isValid(...)`로 부모 것을 부르고 덧붙일 수 있다.

## 순서
`new ColorWithAlpha(255, 0, 0, 0.5)`는 이렇게 진행된다.
1. 파생 클래스의 constructor가 호출된다. 이 시점의 `this`는 아직 초기화되지 않았다.
2. `super(r, g, b)`가 부모 `Color`의 constructor를 불러 `this`를 초기화한다. 대략 `this = new Color(r, g, b)`에 해당한다.
3. 그다음에야 `this.#alpha = a`처럼 `this`를 쓸 수 있다.
4. constructor가 끝나면 `this`가 `new`의 결과로 반환된다.

`super()` 전에 다른 코드를 둘 수는 있지만 `this`는 쓸 수 없다. 언어가 초기화되지 않은 `this`에 접근하지 못하게 막기 때문이다.

## 주의
- 메서드를 constructor 안에서 `this.getRed = function () {}`로 만드는 대신 클래스 본문에 선언한다.
- Chrome 콘솔에서는 클래스 밖에서도 비공개 필드가 읽히지만, 개발자 도구에서만 허용하는 예외다.

## body-senior

## 설계 의도
JavaScript 클래스는 기존 프로토타입 상속의 추상화라서, 클래스로 쓴 패턴은 모두 프로토타입 기반 코드로 바꿀 수 있다. 클래스 자체도 보통의 값이고 자기 프로토타입 체인을 가진다. 문법을 Java 같은 언어에 가깝게 해 객체 계층과 상속을 다루기 쉽게 한 것이다.

`#` 필드는 특수 문법이라 실행 전에 정적 분석으로 모든 사용처를 찾을 수 있다. 그래서 클래스 밖 접근을 문법 오류로 막고, 공개 메서드가 없으면 밖에서 꺼낼 방법이 전혀 없는 강한 은닉이 된다. 공개 메서드의 동작만 유지하면 비공개 필드는 마음껏 리팩터링해도 된다.

## 다른 선택지
- 팩토리 함수: 클래스에 constructor만 있고 메서드가 없다면 평범한 객체를 만드는 `createX` 함수와 큰 차이가 없다. 메서드를 인스턴스에 붙이는 틀이 필요할 때 클래스가 의미가 있다.
- 접근자와 getter 메서드: `getRed()`·`setRed()` 메서드는 Java 개발자에게 익숙하지만, JavaScript에서는 단순 접근에 접근자 필드가 더 자연스럽다.
- static 유틸리티: 관련 기능을 클래스 이름 아래 모으면 `Number.parseInt`처럼 무엇을 다루는지 이름에 드러난다.

## 위험
constructor가 객체를 반환하면 `this`에 설정한 필드가 모두 버려진다. 반환값을 두지 않는 편이 안전하다.

## example

```js
class Color {
  #values; // 비공개 필드: 클래스 밖에서 접근 불가

  constructor(r, g, b) {
    this.#values = [r, g, b];
  }

  get red() {
    return this.#values[0];
  }

  set red(value) {
    if (value < 0 || value > 255) throw new RangeError("Invalid R value");
    this.#values[0] = value;
  }

  redDifference(other) {
    if (!(#values in other)) throw new TypeError("Color instance expected");
    return this.#values[0] - other.#values[0]; // 같은 클래스의 다른 인스턴스
  }

  toString() {
    return this.#values.join(", ");
  }

  static isValid(r, g, b) {
    return [r, g, b].every((v) => v >= 0 && v <= 255);
  }
}

class ColorWithAlpha extends Color {
  #alpha;

  constructor(r, g, b, a) {
    super(r, g, b); // this를 쓰기 전에 반드시 먼저 호출
    this.#alpha = a;
  }

  toString() {
    return `${super.toString()}, ${this.#alpha}`;
  }

  static isValid(r, g, b, a) {
    return super.isValid(r, g, b) && a >= 0 && a <= 1;
  }
}

const red = new Color(255, 0, 0);
const crimson = new Color(220, 20, 60);
console.log(red.red, red.redDifference(crimson)); // 255 35
red.red = 200; // setter가 범위를 검사한다
console.log(red.toString()); // 200, 0, 0
console.log(new ColorWithAlpha(255, 0, 0, 0.5).toString()); // 255, 0, 0, 0.5
console.log(Color.isValid(1000, 0, 0), ColorWithAlpha.isValid(255, 0, 0, -1)); // false false
// red.#values      → 클래스 밖에서 쓰면 실행 전 SyntaxError
// Color(1, 2, 3)   → new 없이 부르면 TypeError
```

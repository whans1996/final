---
name: 클로저
category: javascript
difficulty: JUNIOR
reference: https://developer.mozilla.org/ko/docs/Web/JavaScript/Closures
---

## summary

클로저는 함수가 자신이 만들어진 자리의 변수들을 계속 참조할 수 있는 성질이다. 함수를 돌려준 바깥 함수가 끝난 뒤에도 그 변수가 살아 있어서, 외부에서 못 건드리는 상태나 미리 정해 둔 설정값을 함수에 담아 둘 수 있다.

## body

## 핵심
- 함수가 어떤 변수를 볼 수 있는지는 호출한 자리가 아니라 코드에 함수를 적은 자리로 정해진다.
- 함수는 만들어지는 순간 주변 변수 환경과 연결된다. 그래서 바깥 함수가 반환된 뒤에도 안쪽 함수가 그 변수를 읽고 바꿀 수 있다.
- 연결되는 것은 변수 자체다. 함수를 만든 뒤 변수 값이 바뀌면 함수도 바뀐 값을 본다.
- 바깥 함수를 호출할 때마다 새 환경이 생긴다. 같은 공장 함수로 만든 두 함수는 상태를 나누지 않는다.

## 언제 쓰나
- 바깥에서 직접 바꾸면 안 되는 값(점수, 횟수)을 숨기고 정해진 함수로만 바꾸게 할 때
- 설정값 하나를 정해 둔 함수를 여러 개 찍어 낼 때 (예: 복습 간격 1일용·7일용 계산 함수)

## 주의
- `var`로 선언한 반복 변수는 반복 전체에서 하나뿐이다. 반복 안에서 만든 함수들이 모두 그 하나를 보므로, 나중에 부르면 반복이 끝난 뒤의 값이 나온다. 반복마다 따로 잡으려면 `let`을 쓴다.
- 함수가 참조를 쥐고 있는 동안 그 변수는 메모리에서 치워지지 않는다. 큰 데이터를 잡은 함수를 오래 들고 있지 않는 편이 좋다.

## summary-beginner

클로저는 함수가 자기가 만들어진 곳의 변수를 기억해 두고 계속 쓰는 거예요. 바깥 함수가 일을 마쳐도 안쪽 함수는 그 변수를 꺼내 쓸 수 있어서, 남이 함부로 못 바꾸는 값을 보관할 때 써요.

## summary-junior

안쪽 함수는 정의된 위치의 변수 환경을 참조한 채로 반환된다. `createQuizSession('클로저')`를 부를 때마다 독립된 `correct`·`total`이 생기고, 반환된 `answer`·`report`만 그 값에 접근한다. 반복문에서는 `var`가 변수 하나를 공유하므로 `let`을 쓴다.

## summary-senior

클로저는 함수 스코프만으로 캡슐화와 설정 고정을 얻는 수단이다. 클래스 없이 상태를 숨길 수 있지만, 참조하는 동안 변수가 수거되지 않고 값이 아닌 변수를 잡는다는 점이 버그와 메모리 문제의 출발점이 된다.

## body-beginner

학교 사물함을 떠올려 보세요. 관리실(바깥 함수)이 사물함을 하나 만들고 학생에게 열쇠(안쪽 함수)만 건네준 뒤 문을 닫아요. 관리실이 문을 닫아도 사물함은 그대로 있고, 열쇠를 가진 학생만 안에 든 물건(변수)을 넣고 뺄 수 있어요. 이 "열쇠와 그 열쇠로만 열리는 사물함"을 묶어서 클로저라고 불러요.

예제의 `createQuizSession`이 관리실이에요. 안에서 `correct`(맞힌 수)를 만들고 `answer`와 `report`라는 열쇠 두 개만 돌려줘요. 그래서 바깥에서 `closureQuiz.correct`를 읽으면 `undefined`가 나와요. 점수는 `answer`를 불러야만 바뀌어요.

관리실에 두 번 부탁하면 사물함도 두 개가 생겨요. '클로저' 퀴즈와 'Promise' 퀴즈의 점수가 섞이지 않는 이유예요.

## 용어
- 스코프: 어떤 변수를 쓸 수 있는 코드 범위
- 바깥 함수·안쪽 함수: 함수 안에서 또 만든 함수가 안쪽 함수, 그것을 감싼 함수가 바깥 함수예요
- 반환: 함수가 일을 마치고 결과를 돌려주는 것
- 반복문: 같은 코드를 여러 번 되풀이하는 `for` 같은 문장

## 이게 왜 필요해요?
값을 아무 데서나 바꿀 수 있으면 "점수가 왜 이렇게 됐지?"를 찾기 어려워요. 클로저로 바꾸는 길을 하나로 정해 두면 값이 바뀐 이유를 그 함수에서만 찾으면 돼요.

## body-junior

## 핵심
- 변수 이름을 찾을 때는 함수 자신의 스코프에서 시작해 함수가 적힌 위치의 바깥 블록·함수·모듈, 마지막으로 전역 순서로 올라간다. 호출한 쪽의 변수는 보지 않는다.
- 클로저는 함수 객체가 생길 때 만들어진다. 예제의 `reviewAfter(1)`과 `reviewAfter(7)`은 본문은 같지만 각자 다른 `days`를 가진다.
- 잡히는 것은 변수이므로 예제의 `describe`는 만든 뒤 `level`을 바꾸면 바뀐 값을 출력한다. 만든 시점의 값을 남기려면 그때 값을 다른 상수에 복사해 둔다.
- `let`·`const`는 블록마다 새 바인딩을 만든다. `for (let k ...)`는 반복마다 새 `k`가 생겨 각 함수가 자기 회차 값을 본다.

## 순서
1. `createQuizSession('클로저')`를 호출하면 `cardName`·`correct`·`total`을 담은 새 환경이 생긴다.
2. 객체 리터럴 안의 `answer`·`report` 함수가 만들어지며 1번 환경을 가리킨다.
3. 바깥 함수가 반환되어도 두 함수가 환경을 가리키고 있어 변수는 남는다.
4. `closureQuiz.answer(true)`를 부르면 1번 환경의 `correct`·`total`이 바뀌고, 다른 세션의 환경은 그대로다.

## 주의
- `for (var n ...)` 안에서 만든 함수들은 그 반복문을 감싼 함수(최상위라면 모듈) 전체에 하나뿐인 `n`을 공유해 예제처럼 모두 `카드 4`를 돌려준다. `let`으로 바꾸거나 `forEach` 콜백 매개변수를 쓴다.
- 이벤트 리스너나 타이머 콜백이 큰 응답 객체를 잡고 있으면 리스너를 지우거나 타이머를 멈출 때까지 그 객체가 남는다.

## body-senior

## 설계 판단
JavaScript는 스코프를 코드 위치로 정적으로 정하고, 함수 값이 그 환경 참조를 함께 갖게 했다. 접근 제어 문법이 없던 시기에는 이 성질 하나로 즉시 실행 함수 기반 모듈 패턴이 만들어졌고, 지금도 상태와 그 상태를 다루는 함수를 돌려주는 공장 함수 구조의 바탕이 된다.

## 대가
- 메모리: 살아 있는 함수가 참조하는 변수는 수거되지 않는다. 엔진이 실제로 붙드는 범위는 구현마다 다를 수 있으므로, 오래 사는 콜백 안에서는 필요한 값만 꺼내 쓰는 편이 안전하다.
- 생성 비용: 공장 함수를 부를 때마다 메서드 함수도 새로 만들어진다. 인스턴스가 많고 숨길 상태가 없다면 프로토타입에 둔 메서드가 함수 하나를 공유한다.
- 디버깅: 숨긴 상태는 바깥에서 볼 수 없어 로그나 테스트로 확인하려면 읽기 전용 접근 함수를 따로 열어야 한다.

## 다른 선택지
- 클래스 비공개 필드(`#correct`): 상태를 숨기는 목적은 같고, 메서드를 프로토타입에서 공유한다. 인스턴스 여러 개를 만들 때 비교해 볼 만하다.
- 모듈 스코프 변수: 앱 전체에 상태가 하나만 있으면 되는 경우 공장 함수 없이 모듈 최상위 변수와 내보낸 함수로 충분하다. 대신 인스턴스를 여러 개 만들 수 없다.

## example

```js
// 퀴즈 세션: 맞힌 수는 돌려준 함수로만 바뀐다
function createQuizSession(cardName) {
  let correct = 0;
  let total = 0;
  return {
    answer(isRight) {
      total += 1;
      if (isRight) correct += 1;
    },
    report() {
      return `${cardName}: ${correct}/${total}`;
    },
  };
}

const closureQuiz = createQuizSession('클로저');
const promiseQuiz = createQuizSession('Promise');
closureQuiz.answer(true);
closureQuiz.answer(false);
promiseQuiz.answer(true);
console.log(closureQuiz.report()); // 클로저: 1/2
console.log(promiseQuiz.report()); // Promise: 1/1
console.log(closureQuiz.correct); // undefined : 바깥에서는 보이지 않는다

// 설정값을 기억하는 함수: 복습 간격(일)을 정해 두고 다음 날짜를 계산한다
function reviewAfter(days) {
  return (from) => new Date(from.getTime() + days * 86_400_000).toISOString().slice(0, 10);
}
const tomorrow = reviewAfter(1);
const nextWeek = reviewAfter(7);
const solvedAt = new Date('2026-12-06T00:00:00Z');
console.log(tomorrow(solvedAt), nextWeek(solvedAt)); // 2026-12-07 2026-12-13

// 잡히는 것은 값이 아니라 변수다
let level = 'beginner';
const describe = () => `지금 수준: ${level}`;
level = 'senior';
console.log(describe()); // 지금 수준: senior

// 반복문: var는 변수 하나, let은 반복마다 새 변수
const viaVar = [];
for (var n = 1; n <= 3; n++) viaVar.push(() => `카드 ${n}`);
const viaLet = [];
for (let k = 1; k <= 3; k++) viaLet.push(() => `카드 ${k}`);
console.log(viaVar.map((f) => f())); // [ '카드 4', '카드 4', '카드 4' ]
console.log(viaLet.map((f) => f())); // [ '카드 1', '카드 2', '카드 3' ]
```

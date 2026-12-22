---
name: 얕은 복사와 깊은 복사 (참조 값)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Glossary/Deep_copy
prereq: 구조 분해 할당과 전개 구문, JSON.parse와 JSON.stringify
---

## summary

얕은 복사는 바깥 한 층만 새로 만들고 안쪽 객체는 원본과 같은 것을 함께 가리키는 복사이고, 깊은 복사는 안쪽 객체까지 모두 새로 만들어 원본과 공유하는 참조가 없는 복사다. 전개 구문·`Object.assign`·`slice`는 얕은 복사이고, 깊은 복사가 필요하면 `structuredClone`을 쓴다.

## body

## 핵심
- 객체와 배열은 변수에 값 자체가 아니라 그 객체를 가리키는 참조가 담긴다. `const b = a`는 복사가 아니라 같은 객체를 가리키는 이름을 하나 더 만든 것이다.
- 얕은 복사: `{ ...obj }`, `[...arr]`, `Object.assign({}, obj)`, `arr.slice()`, `Array.from(arr)`, `arr.concat()`. 바깥 껍데기는 새것이지만 안쪽 객체는 원본과 공유한다.
- 깊은 복사: 원본과 복사본이 어떤 참조도 나누지 않아서 한쪽을 어떻게 바꿔도 다른 쪽에 영향이 없다.
- 언어 자체에는 깊은 복사 기능이 없다. 브라우저와 Node 같은 실행 환경이 웹 API `structuredClone()`을 제공한다.
- `JSON.parse(JSON.stringify(obj))`도 깊은 복사가 되지만, JSON으로 바꿀 수 있는 데이터에만 쓸 수 있다.

## 주의
- 함수, 심볼, DOM 요소는 복사할 수 없다. 이런 값이 든 객체를 `structuredClone`에 넘기면 오류가 난다.
- JSON 방식은 `Date`가 문자열로 바뀌고 `undefined` 값을 가진 속성이 사라지는 등 원래 모양을 잃는다. 자기 자신을 다시 가리키는 순환 구조는 오류가 난다.
- 원시 값(숫자·문자열·불리언)만 든 객체는 얕은 복사로도 충분하다. 공유할 안쪽 객체가 없기 때문이다.

## summary-beginner

얕은 복사는 책 표지만 새로 만들고 속지는 원래 책과 같이 쓰는 복사예요. 그래서 속지에 낙서하면 두 책 모두 바뀌어요. 깊은 복사는 속지까지 전부 새로 찍어서 한쪽을 고쳐도 다른 쪽은 그대로예요.

## summary-junior

`{ ...a }`·`Object.assign`·`slice`는 한 층만 복사해 중첩 객체를 공유한다. 중첩된 값을 바꿀 때는 바꾸는 경로의 각 층을 전개 구문으로 새로 만들거나, 통째로 독립된 사본이 필요하면 `structuredClone`을 쓴다.

## summary-senior

깊은 복사는 비용이 크고 의미가 모호하다(접근자·프로토타입·특수 객체를 어떻게 다룰지 구현마다 다르다). 그래서 상태 관리에서는 전부 복사하기보다 바뀌는 경로만 새로 만들고 나머지 참조를 공유하는 방식을 쓴다.

## body-beginner

변수에 숫자를 넣으면 숫자 자체가 들어가요. 그런데 객체나 배열을 넣으면 "그 객체가 어디 있는지"를 적은 쪽지(참조)가 들어가요. 그래서 `const copy = original`이라고 쓰면 객체가 두 개가 되는 게 아니라, 같은 객체를 가리키는 쪽지가 두 장이 될 뿐이에요.

진짜로 따로 쓰고 싶으면 복사를 해야 해요. `{ ...original }`처럼 전개 구문을 쓰면 바깥 상자는 새로 생겨요. 하지만 상자 안에 또 상자(중첩 객체)가 있으면, 안쪽 상자는 여전히 원본과 같은 것을 가리켜요. 이것이 얕은 복사예요. 안쪽 상자까지 전부 새로 만드는 것이 깊은 복사이고, `structuredClone(original)`로 할 수 있어요.

## 용어
- 참조: 객체가 있는 곳을 가리키는 값이에요.
- 원시 값: 숫자, 문자열, `true`·`false`처럼 더 쪼갤 수 없는 값이에요. 복사하면 값 자체가 복사돼요.
- 중첩 객체: 객체 안에 들어 있는 또 다른 객체예요.
- 전개 구문: `...`을 써서 객체나 배열의 내용을 펼쳐 넣는 문법이에요.

## 언제 보게 되나
"복사본을 고쳤는데 원본도 바뀌었어요"라는 버그를 만나면 거의 항상 얕은 복사 때문에 안쪽 객체를 함께 쓰고 있는 경우예요.

## body-junior

## 핵심
- 얕은 복사를 만드는 내장 방법: 전개 구문, `Object.assign()`, `Array.prototype.slice()`, `Array.prototype.concat()`, `Array.from()`. 모두 한 층만 복사한다.
- 중첩 값을 바꾸면서 원본을 지키려면 바뀌는 경로의 각 층을 새로 만든다. `{ ...card, stats: { ...card.stats, correct: 3 } }`.
- `structuredClone(value)`는 `Date`·`Map`·`Set` 같은 값도 복사하고 순환 참조도 처리한다. 복사할 수 없는 값(함수 등)이 있으면 오류를 던진다.
- `JSON.parse(JSON.stringify(value))`는 결과가 JSON 범위의 값(객체·배열·문자열·숫자·불리언·`null`)으로 바뀐다.

## 순서 (예제의 얕은 복사 함정)
1. `shallow = { ...card }`로 바깥 객체를 새로 만든다. `shallow.stats`와 `card.stats`는 같은 객체다.
2. `shallow.title`을 바꾸면 원본은 그대로다. 바깥 층은 새것이기 때문이다.
3. `shallow.stats.correct`를 바꾸면 원본도 바뀐다. 안쪽 층은 공유하기 때문이다.

## 주의
- 배열의 `sort()`·`reverse()`는 원본을 바꾼다. 복사본에서 정렬하려면 먼저 `[...arr]`로 복사한다.
- 깊은 복사는 데이터가 크면 그만큼 느리다. 화면 상태를 바꿀 때마다 전체를 깊게 복사하지 않는다.

## body-senior

## 깊은 복사가 어려운 이유
깊은 복사는 보통 재귀로 만든다. 같은 타입의 새 객체를 만들고, 자기 속성을 설명자까지 복사하고, 값마다 다시 깊은 복사를 하고, `Map` 내용처럼 속성이 아닌 데이터를 처리하고, 순환 참조를 기억해 둬야 한다. 열거 불가능한 속성, 심볼 키, 접근자, 프로토타입을 어떻게 다룰지는 정해진 답이 없어서 라이브러리마다 결과가 다르다.

## 선택 기준
- `structuredClone`: JSON 방식보다 다루는 타입이 많고, 전송 가능한 객체는 복제 대신 소유권을 옮길 수도 있다. 다만 언어 기능이 아니라 실행 환경이 제공하는 웹 API다.
- JSON 왕복: 서버로 보낼 형태와 같은 데이터만 다룰 때 결과를 예측하기 쉽다. 특수 객체가 섞이면 조용히 모양이 바뀐다.
- 구조적 공유(바뀐 경로만 새로 만들기): 상태 관리에서 쓰는 방식이다. 바뀌지 않은 부분은 참조가 그대로라서 `===` 비교만으로 변경 여부를 판단할 수 있다.

## 위험
- 깊게 복사한 객체는 원본과의 연결이 끊긴다. 같은 엔터티를 여러 화면이 깊은 복사본으로 들고 있으면 어느 쪽이 최신인지 맞추는 문제가 생긴다.

## diagram
flowchart LR
  A[card 원본] --> S[stats 객체]
  B[얕은 복사본] --> S
  C[깊은 복사본] --> S2[새 stats 객체]

## practice
- 원본을 지켜야 하는 함수 인자는 바꾸기 전에 필요한 층만 복사한다.
- 중첩이 깊은 상태를 자주 바꾸면 구조를 평평하게 만들 수 있는지 먼저 본다.
- 테스트 픽스처를 여러 테스트가 나눠 쓰면 한 테스트의 변경이 다른 테스트에 새므로 `structuredClone`으로 매번 새로 만든다.
- 복사 후 원본이 바뀌는 버그는 어느 층까지 새로 만들었는지 `===`로 비교해 보면 바로 보인다.

## interview
- **Q. 얕은 복사와 깊은 복사의 차이는요?**
  - 얕은 복사는 바깥 한 층만 새로 만들어 안쪽 객체를 원본과 공유하고, 깊은 복사는 안쪽까지 모두 새로 만들어 공유하는 참조가 없다.
- **Q. 전개 구문으로 복사했는데 원본이 바뀌는 이유는요?**
  - 전개 구문은 얕은 복사라서 중첩 객체는 같은 참조를 가리키기 때문이다. 바꾸는 경로의 층도 새로 만들어야 한다.
- **Q. `JSON.parse(JSON.stringify())` 방식의 한계는요?**
  - JSON으로 바꿀 수 없는 함수·심볼 같은 값은 다룰 수 없고, `Date` 같은 값은 문자열로 바뀌며, 순환 참조는 오류가 난다.

## example

```js
const card = {
  title: '클로저',
  stats: { correct: 1, total: 2 },
  solvedAt: new Date('2026-12-20T00:00:00Z'),
};

// 대입은 복사가 아니다
const alias = card;
console.log(alias === card); // true

// 얕은 복사: 바깥 층만 새것
const shallow = { ...card };
shallow.title = '클로저 (복사본)';
shallow.stats.correct = 2;
console.log(card.title); // 클로저 : 바깥 층은 안전
console.log(card.stats.correct); // 2 : 안쪽 층은 공유
console.log(shallow.stats === card.stats); // true

// 바뀌는 경로만 새로 만들기
const updated = { ...card, stats: { ...card.stats, correct: 3 } };
console.log(card.stats.correct, updated.stats.correct); // 2 3

// 깊은 복사: structuredClone
const deep = structuredClone(card);
deep.stats.total = 10;
console.log(card.stats.total); // 2
console.log(deep.solvedAt instanceof Date); // true

// JSON 왕복은 Date를 문자열로 바꾼다
const viaJson = JSON.parse(JSON.stringify(card));
console.log(typeof viaJson.solvedAt); // string

// 함수가 든 값은 structuredClone이 복사하지 못한다
try {
  structuredClone({ grade: () => '정답' });
} catch (e) {
  console.log(e.name); // DataCloneError
}
```

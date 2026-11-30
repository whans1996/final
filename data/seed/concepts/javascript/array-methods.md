---
name: 배열 메서드 (map·filter·reduce)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Global_Objects/Array/reduce
---

## summary

`reduce`는 배열의 각 요소에 리듀서 콜백을 실행해 그 반환값을 누산기에 쌓고, 하나의 결과값을 돌려준다. `arr.map((el) => el.x).reduce(...)`처럼 `map`으로 값을 뽑은 뒤 이어 쓸 수도 있다.

## body

## 핵심
- `map`으로 필요한 값만 뽑고 `reduce`로 모으면, `arr.map((el) => el.x).reduce(maxFn, -Infinity)`처럼 비었거나 큰 배열에서도 동작하게 쓸 수 있다.
- `reduce(fn, initialValue)`의 콜백은 `accumulator`, `currentValue`, `currentIndex`, `array`를 받고, 콜백의 반환값이 다음 호출의 `accumulator`가 된다.
- 초기값을 주면 인덱스 0부터, 주지 않으면 첫 요소를 누적값으로 삼고 인덱스 1부터 시작한다.

## 주의
- 초기값 없이 빈 배열에 `reduce`를 부르면 TypeError가 난다. 초기값을 주면 그 초기값이 그대로 반환된다.
- 초기값을 빼면 요소 수에 따라 결과 형식이 세 가지로 갈리므로, 보통 초기값을 주는 편이 안전하다.
- 콜백의 반환값이 그대로 누산기에 할당되므로, 콜백 끝에서 누적값을 `return`하는 것을 빠뜨리지 말자.

## summary-beginner

`reduce`는 배열의 요소를 하나씩 꺼내 상자 하나에 계속 모아 주는 일꾼이라고 생각해 보세요. 다 모으고 나면 결과값 하나만 남아요.

## summary-junior

`arr.map(fn)`·`arr.filter(fn)`은 새 배열을 반환하고, `arr.reduce((acc, cur) => ..., initialValue)`는 콜백 반환값을 다음 `acc`로 넘기며 마지막 반환값을 결과로 돌려준다.

## summary-senior

`reduce`는 콜백 반환값을 누산기로 이어 주는 규칙 하나로 합계·개수 세기·그룹화·중첩 배열 펼치기까지 표현한다. 대신 초기값을 생략하면 결과 형식이 입력에 따라 달라지고 빈 배열에서는 TypeError가 난다.

## body-beginner

`reduce`는 지나가는 물건을 상자 하나에 계속 모으는 작업자라고 생각해 보세요. 배열의 요소가 하나씩 지나갈 때마다 작업자(콜백)가 상자(누산기)에 넣고, 마지막에는 결과값 하나만 남아요. 예를 들어 `[0, 1, 2, 3]`을 `reduce`로 모두 더하면 `6`이 나와요.

## 용어
- 콜백: `reduce`에 넘겨서 배열의 요소마다 한 번씩 실행되는 함수예요.
- 누산기 (`accumulator`): 콜백이 돌려준 값을 쌓아 두는 곳이에요. 콜백의 반환값이 다음 누산기가 돼요.
- 현재 값 (`currentValue`): 지금 처리하고 있는 요소예요.
- 초기값 (`initialValue`): 처음 호출할 때 누산기에 넣을 값이에요. 주지 않으면 배열의 첫 번째 요소를 써요.

## 언제 보게 되나
합계 구하기, 이름별 개수 세기, 나이가 같은 사람끼리 묶기처럼 목록을 하나로 정리할 때 `reduce`를 써요. 빈 배열에 초기값 없이 `reduce`를 부르면 오류가 나니, AI가 쓴 코드에서 `reduce`를 보면 초기값이 있는지 먼저 살펴보세요.

## body-junior

## 핵심
- `reduce`는 빈 요소를 빼고 배열의 각 요소마다 콜백을 한 번씩 실행한다.
- `reduce`의 콜백 인자는 순서대로 `accumulator`, `currentValue`, `currentIndex`, `array`다.
- `reduce`는 마지막 콜백 호출의 반환값을 결과로 돌려준다. 결과는 숫자·객체·배열 무엇이든 될 수 있다.

## 순서
1. 초기값이 있으면 `accumulator = initialValue`, `currentValue = arr[0]`으로 첫 호출을 한다.
2. 초기값이 없으면 `accumulator = arr[0]`, `currentValue = arr[1]`로 첫 호출을 한다.
3. 매번 콜백이 돌려준 값이 다음 호출의 `accumulator`가 된다.
4. 마지막 요소까지 처리한 뒤의 반환값이 결과다.

초기값 유무에 따라 시작 위치가 다르기 때문에, 요소가 하나뿐이고 초기값이 없으면 콜백은 한 번도 불리지 않고 그 요소가 그대로 나온다. 빈 배열에 초기값까지 없으면 첫 누적값을 정할 수 없어 TypeError가 난다.

## 주의
- 객체 배열의 속성을 더할 때 초기값을 빼면 첫 누적값이 객체가 되어 결과가 어긋난다. `reduce((sum, o) => sum + o.x, 0)`처럼 초기값을 준다.
- 콜백을 블록 본문(`{ ... }`)으로 쓸 때는 끝에 `return acc;`를 빠뜨리지 않는다. 콜백의 반환값이 그대로 다음 누산기가 된다.

## body-senior

## 설계 의도
`reduce`는 콜백의 반환값을 누산기에 할당하고 순회 내내 유지하는 방식 하나로, MDN 예제처럼 합계·개수 세기·속성별 분류·중첩 배열 펼치기·프로미스 순차 실행·함수 파이프까지 만든다. `reduce`로 `map`을 직접 구현하는 예제도 있을 만큼 범용적이다.

## 대가
초기값을 생략하면 첫 요소가 누적값이 되어 결과 형태가 입력에 따라 달라지고, 빈 배열에서는 예외가 난다.

## 다른 선택지
- 중복 제거: 정렬 후 `reduce`로 걸러 낼 수도 있지만 `Set`과 `Array.from()`을 쓸 수 있으면 그쪽이 간단하다.
- 값 뽑기와 모으기 나누기: 객체 배열에서 최댓값을 구할 때 `map`으로 값을 먼저 뽑고 `reduce`에 초기값 `-Infinity`를 주면 빈 배열에서도 동작한다. 한 콜백에 모든 일을 넣기보다 이렇게 나누는 편이 읽기 쉽다.

## 위험
배열이 비었는데 초기값이 없으면 TypeError가 나고, 요소가 하나뿐인데 초기값이 없으면 콜백을 부르지 않고 그 값이 그대로 나온다. AI 코드의 `reduce`를 리뷰할 때는 초기값이 있는지, 콜백이 모든 분기에서 누적값을 돌려주는지부터 확인하자.

## example

```js
const orders = [
  { id: 1, status: "PAID", price: 12000, category: "book" },
  { id: 2, status: "CANCELED", price: 8000, category: "food" },
  { id: 3, status: "PAID", price: 3000, category: "food" },
];

// filter: 결제된 주문만, map: 화면에 보일 문자열로
const paidLabels = orders
  .filter((o) => o.status === "PAID")
  .map((o) => `#${o.id} ${o.price.toLocaleString()}원`);

// reduce: 합계 (초기값 0을 꼭 준다)
const total = orders
  .filter((o) => o.status === "PAID")
  .reduce((sum, o) => sum + o.price, 0);

// reduce: 카테고리별 묶기 (초기값은 빈 객체)
const byCategory = orders.reduce((acc, o) => {
  if (!acc[o.category]) acc[o.category] = [];
  acc[o.category].push(o.id);
  return acc; // return을 빼면 다음 acc가 undefined가 된다
}, {});

console.log(paidLabels); // ["#1 12,000원", "#3 3,000원"]
console.log(total); // 15000
console.log(byCategory); // { book: [1], food: [2, 3] }
console.log([].reduce((a, b) => a + b, 0)); // 0 (초기값이 그대로 나온다)
// [].reduce((a, b) => a + b); // 이렇게 쓰면 오류: TypeError (빈 배열 + 초기값 없음)
```

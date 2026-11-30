---
name: 배열 메서드 (map·filter·reduce)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Global_Objects/Array/reduce
---

## summary

`map`은 각 요소를 바꾼 새 배열을, `filter`는 조건에 맞는 요소만 남긴 새 배열을, `reduce`는 요소들을 하나의 값으로 누적한 결과를 돌려준다. 반복문 없이 목록 데이터를 가공할 때 쓴다.

## body

## 핵심
- `map(fn)`은 요소마다 `fn`의 반환값을 모아 같은 길이의 새 배열을 만든다.
- `filter(fn)`은 `fn`이 참으로 판정되는 값을 돌려준 요소만 모아 새 배열을 만든다.
- `reduce(fn, initialValue)`의 콜백은 `accumulator`, `currentValue`, `currentIndex`, `array`를 받고, 콜백의 반환값이 다음 호출의 `accumulator`가 된다.
- 초기값을 주면 인덱스 0부터, 주지 않으면 첫 요소를 누적값으로 삼고 인덱스 1부터 시작한다.

## 주의
- 초기값 없이 빈 배열에 `reduce`를 부르면 TypeError가 난다. 초기값을 주면 그 초기값이 그대로 반환된다.
- 초기값을 빼면 요소 수에 따라 결과 모양이 달라질 수 있다. 보통은 초기값을 주는 편이 안전하다.
- `reduce` 콜백에서 누적값을 `return`하지 않으면 다음 호출의 누적값이 `undefined`가 된다.

## summary-beginner

배열 메서드는 줄 선 물건들에 같은 일을 차례로 해 주는 컨베이어 벨트예요. `map`은 모양을 바꾸고, `filter`는 골라내고, `reduce`는 하나로 모아요.

## summary-junior

`arr.map(fn)`·`arr.filter(fn)`은 새 배열을 반환하고, `arr.reduce((acc, cur) => ..., initialValue)`는 콜백 반환값을 다음 `acc`로 넘기며 마지막 반환값을 결과로 돌려준다.

## summary-senior

반복문의 인덱스·임시 변수 관리를 콜백 하나로 감춰 "무엇을 할지"만 쓰게 한다. 대신 `reduce`는 누적 규칙이 콜백 안에 숨어 읽기 어려워지고, 초기값을 빼면 빈 배열에서 예외가 난다.

## body-beginner

공장의 컨베이어 벨트를 떠올려 보세요. 배열의 요소들이 벨트 위에 한 줄로 지나가고, 각 메서드는 벨트 옆에 선 작업자예요.

- `map` 작업자는 지나가는 물건마다 포장을 바꿔요. 들어온 개수만큼 나가요.
- `filter` 작업자는 조건에 맞는 물건만 통과시키고 나머지는 빼요.
- `reduce` 작업자는 지나가는 물건을 하나의 상자에 계속 모아요. 마지막에 상자 하나가 남아요.

## 용어
- 콜백: 메서드에 넘겨서 요소마다 대신 불리는 함수
- 누적값 (`accumulator`): `reduce`가 지금까지 모은 결과
- 초기값 (`initialValue`): `reduce`가 모으기 시작할 때의 빈 상자. 합계라면 `0`, 묶기라면 `{}`
- 새 배열: 원래 배열은 그대로 두고 새로 만든 결과 배열

## 언제 보게 되나
AI가 쓴 Vue 코드에서 서버가 준 목록을 화면용으로 바꿀 때 자주 나와요. `items.filter((i) => i.done).map((i) => i.title)`처럼 이어 쓰거나, 장바구니 합계를 `reduce`로 구하는 식이에요. `computed` 안에서도 많이 보여요.

## body-junior

## 핵심
- `map`과 `filter`는 새 배열을 돌려주므로 `.filter(...).map(...)`처럼 이어 쓸 수 있다.
- `reduce`의 콜백 인자는 순서대로 `accumulator`, `currentValue`, `currentIndex`, `array`다.
- `reduce`는 마지막 콜백 호출의 반환값을 결과로 돌려준다. 결과는 숫자·객체·배열 무엇이든 될 수 있다.
- 희소 배열의 빈 자리는 `reduce`가 건너뛴다.

## 순서
1. 초기값이 있으면 `accumulator = initialValue`, `currentValue = arr[0]`으로 첫 호출을 한다.
2. 초기값이 없으면 `accumulator = arr[0]`, `currentValue = arr[1]`로 첫 호출을 한다.
3. 매번 콜백이 돌려준 값이 다음 호출의 `accumulator`가 된다.
4. 마지막 요소까지 처리한 뒤의 반환값이 결과다.

초기값 유무에 따라 시작 위치가 다르기 때문에, 요소가 하나뿐이고 초기값이 없으면 콜백은 한 번도 불리지 않고 그 요소가 그대로 나온다. 빈 배열에 초기값까지 없으면 첫 누적값을 정할 수 없어 TypeError가 난다.

## 주의
- 객체 배열의 속성을 더할 때 초기값을 빼면 첫 누적값이 객체가 되어 결과가 어긋난다. `reduce((sum, o) => sum + o.x, 0)`처럼 초기값을 준다.
- 블록 본문 화살표 함수(`{ ... }`)로 쓰고 `return`을 빠뜨리면 누적값이 `undefined`가 된다.

## body-senior

## 설계 의도
`reduce`는 "이전 결과와 현재 요소로 다음 결과를 만든다"는 규칙 하나로 합계, 개수 세기, 그룹화, 중첩 배열 펼치기, 함수 합성, Promise 순차 연결까지 표현한다. 반복문의 상태 변수를 콜백의 반환값으로 옮긴 셈이다.

## 대가
표현력이 큰 만큼 콜백 안의 누적 규칙을 읽어야 결과를 알 수 있다. 초기값을 생략하면 첫 요소가 누적값이 되어 결과 형태가 입력에 따라 달라지고, 빈 배열에서는 예외가 난다.

## 다른 선택지
- 중복 제거: 정렬 후 `reduce`로 걸러 낼 수도 있지만 `Set`과 `Array.from()`을 쓸 수 있으면 그쪽이 간단하다.
- 변환·선별: 요소를 하나씩 바꾸거나 고르는 일이면 `map`·`filter`가 의도를 이름으로 드러내므로, `reduce`는 정말 하나의 값으로 모을 때 쓰는 편이 읽기 쉽다.

## 위험
AI 코드는 `reduce` 한 번에 변환·선별·그룹화를 모두 넣는 경우가 있다. 초기값이 빠졌는지, 콜백이 모든 분기에서 누적값을 돌려주는지 먼저 확인한다.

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

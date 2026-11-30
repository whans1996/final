---
name: 배열 메서드 (map·filter·reduce)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Indexed_collections
---

## summary

`map`은 요소마다 콜백을 실행한 반환값으로 새 배열을, `filter`는 콜백이 true를 돌려준 요소만 담은 새 배열을 만들고, `reduce`는 콜백으로 요소들을 하나의 값으로 줄인다. 반복문 없이 목록을 가공할 때 쓴다.

## body

## 핵심
- `map(callback)`은 모든 요소에 `callback`을 실행한 반환값으로 새 배열을 만들고, `filter(callback)`은 `callback`이 true를 돌려준 요소만 담은 새 배열을 만든다.
- `forEach(fn)`도 모든 요소에 콜백을 실행하지만 결과로 `undefined`를 돌려준다.
- `reduce(callback, initialValue)`의 콜백은 `accumulator`, `currentValue`, `currentIndex`, `array`를 받고, 앞 호출의 반환값이 다음 호출의 `accumulator`가 된다.
- `initialValue`를 주면 첫 호출이 `(initialValue, 첫 요소)`로, 주지 않으면 `(첫 요소, 둘째 요소)`로 시작한다.

## 주의
- `sort()`와 `reverse()`는 새 배열을 만들지 않고 원래 배열을 제자리에서 바꾼 뒤 그 배열의 참조를 돌려준다.
- `push`·`pop`·`shift`·`unshift`·`splice`도 원래 배열에 요소를 넣거나 빼는 메서드다.
- 희소 배열의 빈 자리는 `forEach`와 `filter`가 건너뛰고, `map`은 결과 배열에도 빈 자리로 남긴다.

## summary-beginner

배열 메서드는 줄지어 지나가는 물건에 같은 일을 차례로 해 주는 컨베이어 벨트 작업자예요. `map`은 모양을 바꾸고, `filter`는 골라내고, `reduce`는 하나로 모아요.

## summary-junior

`arr.map(fn)`·`arr.filter(fn)`은 새 배열을 반환하고, `arr.reduce((accumulator, currentValue) => ..., initialValue)`는 콜백이 마지막에 돌려준 값을 결과로 반환한다. `arr.forEach(fn)`은 콜백만 실행하고 `undefined`를 반환한다.

## summary-senior

반복 메서드는 배열 순회를 메서드 안에 감추고 요소마다 할 일만 콜백으로 받는다. 대신 새 배열을 돌려주는 메서드와 원본을 제자리에서 바꾸는 메서드를 구분해야 하고, `reduce`는 반복 메서드 가운데 가장 덜 직관적이다.

## body-beginner

공장의 컨베이어 벨트를 떠올려 보세요. 배열의 요소들이 벨트 위에 한 줄로 지나가고, 각 메서드는 벨트 옆에 선 작업자예요.

- `map` 작업자는 지나가는 물건마다 모양을 바꿔 새 줄에 올려요.
- `filter` 작업자는 조건에 맞는 물건만 새 줄로 통과시켜요.
- `reduce` 작업자는 지나가는 물건을 상자 하나에 계속 모아서, 마지막에 값 하나를 남겨요.

## 용어
- 콜백: 메서드에 넘겨서 요소마다 대신 불리는 함수예요.
- 누산기 (`accumulator`): `reduce`가 지금까지 모은 값이에요. 콜백이 돌려준 값이 다음 누산기가 돼요.
- 초기값 (`initialValue`): `reduce`가 모으기 시작할 때 누산기에 넣는 값이에요. 합계를 구할 때는 보통 `0`을 줘요.
- 새 배열: `map`·`filter`가 결과로 따로 만들어 돌려주는 배열이에요.

## 언제 보게 되나
AI가 쓴 화면 코드에서 서버가 준 목록을 보여 줄 모양으로 바꿀 때 자주 나와요. `items.filter((i) => i.done).map((i) => i.title)`처럼 이어 쓰거나, 장바구니 합계를 `reduce`로 구하는 식이에요. 처음에는 `map`과 `filter`부터 익히고 `reduce`는 그다음에 보는 편이 쉬워요.

## body-junior

## 핵심
- `map`·`filter`는 새 배열을 돌려주므로 `.filter(...).map(...)`처럼 이어 쓸 수 있다. `forEach`는 `undefined`를 돌려주므로 결과를 이어 받을 수 없다.
- `filter`는 콜백이 true를 돌려준 요소를 모두, `find`는 그런 요소 가운데 첫 번째 하나를 돌려준다.
- `every`는 모든 요소에서 콜백이 true를 돌려줄 때, `some`은 하나라도 true를 돌려줄 때 true를 반환한다.
- `forEach`·`map` 같은 반복 메서드는 선택 인자 `thisArg`를 두 번째로 받을 수 있고, 주면 콜백 안의 `this`가 그 값이 된다.

## 순서
1. `initialValue`가 있으면 첫 호출은 `accumulator = initialValue`, `currentValue = 첫 요소`다.
2. `initialValue`가 없으면 첫 호출은 `accumulator = 첫 요소`, `currentValue = 둘째 요소`다.
3. 이후 호출마다 `accumulator`는 앞 호출의 반환값, `currentValue`는 다음 요소가 된다.
4. 마지막 호출이 돌려준 값이 `reduce`의 결과다.

초기값이 없으면 첫 요소가 누산기 자리를 차지하므로, 객체 배열의 속성을 더할 때는 `reduce((sum, o) => sum + o.price, 0)`처럼 초기값을 주어야 첫 누산기가 객체가 되지 않는다.

## 주의
- 블록 본문 화살표 함수(`{ ... }`)에서 `return`을 빠뜨리면 다음 호출의 `accumulator`가 `undefined`가 된다.
- `sort()`는 원본을 제자리에서 정렬한다. 비교 콜백 `(a, b)`가 음수를 돌려주면 `a`가 앞에, 양수면 `b`가 앞에 오고, 0이면 둘의 원래 순서를 유지한다.

## body-senior

## 설계 의도
`forEach`·`map`·`filter`·`reduce` 같은 반복 메서드는 배열 전체를 순회하는 일을 메서드가 맡고, 요소마다 할 일만 콜백으로 받는다. 새 배열을 돌려주는 메서드(`map`·`filter`·`concat`·`slice`·`flat`)와 원본을 제자리에서 바꾸는 메서드(`sort`·`reverse`)가 한 객체에 섞여 있으니, 이름만 보고 원본이 바뀌는지 짐작하지 않는 편이 안전하다.

## 대가
MDN은 `reduce`와 `reduceRight`를 반복 메서드 중 가장 덜 직관적인 것으로 꼽고, 두 값을 되풀이해 합쳐 하나의 값으로 줄이는 알고리즘에 쓰라고 한다. 그래서 변환·선별이면 `map`·`filter`로 의도를 이름에 드러내고, `reduce`는 정말 하나로 모을 때 쓰는 편이 읽기 쉽다.

## 다른 선택지
- 그룹으로 묶기: `reduce`로 객체를 쌓는 대신 `Object.groupBy(arr, fn)`을 쓰면 콜백이 돌려준 문자열마다 해당 요소 배열을 가진 객체가 나온다. 키를 문자열로 쓸 수 없다면 `Map.groupBy()`가 아무 값이나 키로 쓰는 `Map`으로 묶는다.
- 변환 후 펼치기: `flatMap()`은 `map()` 뒤에 깊이 1의 `flat()`을 한 번에 한다.

## 위험
`sort()`의 비교 콜백은 비교에만 쓰이고 요소 순서대로 불린다는 보장이 없어서 반복 메서드로 치지 않으며 `thisArg`도 받지 않는다. 그러니 비교 콜백 안에서 순서에 기대는 부수 효과를 넣지 말자. AI 코드의 `reduce`를 리뷰할 때는 초기값이 있는지, 콜백이 모든 분기에서 누산기를 돌려주는지부터 확인하자.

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

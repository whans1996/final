---
name: Map과 Set
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Keyed_collections
---

## summary

`Map`은 어떤 값이든 키로 쓸 수 있는 키-값 모음이고, `Set`은 같은 값이 한 번만 들어가는 값 모음이다. 둘 다 넣은 순서대로 순회되며, 실행 중에 정해지는 키로 값을 찾거나 중복을 없앨 때 쓴다.

## body

## 핵심
- `Map`: `set(key, value)`로 넣고 `get(key)`로 꺼내며, `has`·`delete`·`clear`와 개수 `size`가 있다. `for...of`로 돌면 `[key, value]` 쌍이 넣은 순서대로 나온다.
- `Set`: `add(value)`로 넣고 `has`·`delete`·`size`를 쓴다. 이미 있는 값은 다시 들어가지 않는다.
- 배열 ↔ Set: `new Set(배열)`로 만들면 중복이 지워지고, `Array.from(set)`이나 전개 구문 `[...set]`으로 다시 배열로 바꾼다(전개 구문은 구조 분해 할당과 전개 구문 카드 참고).
- 키와 값이 같은지는 SameValueZero로 판단한다. `===`처럼 비교하되 `NaN`은 자기 자신과 같다고 보고, `+0`과 `-0`도 같다고 본다.

## 주의
- 객체의 키는 문자열이나 심볼뿐이고 개수는 직접 세야 한다. 객체에는 프로토타입이 있어 기본 키가 섞여 있다는 점도 다르다(`Object.create(null)`로 피할 수 있다).
- 키가 실행 중에야 정해지고 특히 외부 입력에서 온다면 객체 대신 Map을 쓰기를 권한다. 모양이 미리 정해져 있고 키가 모두 문자열이면 객체가 낫다.
- 배열에서 값으로 지우려면 `arr.splice(arr.indexOf(val), 1)`처럼 인덱스를 찾아야 해서 느리고, `indexOf`로는 `NaN`을 찾지 못한다. 값으로 지울 일이 많으면 Set의 `delete(value)`를 쓴다.

## summary-beginner

`Map`은 이름표를 붙여 물건을 넣는 사물함이고, `Set`은 같은 물건은 하나만 넣을 수 있는 상자예요. 넣은 순서도 기억해서 그 순서대로 꺼내 볼 수 있어요.

## summary-junior

`Map`은 `set`·`get`·`has`·`delete`와 `size`로 키-값을 다루고 키 타입에 제한이 없다. `Set`은 `add`·`has`·`delete`로 고유한 값을 모으며, `[...new Set(arr)]`로 배열 중복을 지운다.

## summary-senior

Map·Set은 객체와 배열을 사전·집합으로 빌려 쓰던 방식의 한계(문자열 키, 프로토타입 기본 키, 값 삭제 비용)를 덜어 준다. 대신 모양이 미리 정해져 있고 키가 모두 문자열인 데이터라면 여전히 객체가 더 알맞다.

## body-beginner

학교 사물함을 떠올려 보세요. `Map`은 사물함마다 이름표(키)를 붙이고 그 안에 물건(값)을 넣어 두는 거예요. 이름표만 알면 바로 꺼낼 수 있고, 이름표로는 글자뿐 아니라 숫자나 객체도 쓸 수 있어요.

`Set`은 "같은 물건은 하나만" 규칙이 있는 상자예요. 이미 들어 있는 물건을 또 넣으려 하면 그냥 무시돼요. 그래서 `["vue", "spring", "vue"]` 같은 목록을 Set에 넣으면 중복이 사라져요.

둘 다 넣은 순서를 기억해서, 꺼내 볼 때도 그 순서대로 나와요.

## 용어
- 키: 값을 찾을 때 쓰는 이름표
- 값: 키에 연결해 저장한 데이터
- 중복: 같은 값이 두 번 이상 들어 있는 것
- 순회: 모음 안의 항목을 처음부터 하나씩 꺼내 보는 것
- `size`: 모음에 들어 있는 항목 수
- 배열: `[1, 2, 3]`처럼 값을 순서대로 담는 모음
- 객체: `{ id: 1 }`처럼 이름과 값 쌍을 담는 것
- 전개 구문(`...`): 모음 안의 값을 하나씩 풀어 새 배열에 넣는 표기. `[...new Set(tags)]`는 Set을 다시 배열로 바꾼다

## 언제 보게 되나
카테고리별 개수를 세는 코드, 선택한 항목 id를 모아 두는 코드, 태그 목록에서 중복을 없애는 `[...new Set(tags)]` 같은 코드에서 보게 돼요.

## body-junior

## 핵심
- Map의 키는 어떤 타입이든 되고, 키를 문자열로 바꿀 필요가 없다. 객체를 키로 쓰면 `===`처럼 같은 객체여야 찾는다. 내용이 같은 다른 객체로는 `get`이 `undefined`를 돌려준다.
- `size`가 항상 개수를 알려 주므로 객체처럼 따로 셀 필요가 없다.
- Set은 값으로 바로 지울 수 있고(`delete(value)`), 중복을 직접 관리할 필요가 없다.

## 순서
예제의 `countByCategory`가 카테고리별 개수를 세는 순서다.
1. 빈 `new Map()`을 만든다.
2. 카드마다 `counts.get(category)`로 지금 개수를 읽는다. 처음 보는 키면 `undefined`라서 `?? 0`으로 0을 쓴다.
3. 1을 더해 `counts.set(category, 새 개수)`로 다시 넣는다.
4. 다 돌면 `for (const [category, n] of counts)`로 처음 나온 카테고리부터 순서대로 출력한다.

카테고리 이름이 실행 중에 데이터에서 정해지기 때문에, 미리 모양을 정하는 객체보다 Map이 맞는다.

## 주의
- `NaN`은 `===`로는 자기 자신과 다르지만 Set·Map에서는 같은 값으로 본다.
- Set으로 바꾸면 중복이 지워지므로, 개수를 세야 하는 데이터라면 Set이 아니라 Map에 개수를 담는다.

## body-senior

## 설계 의도
Map·Set은 객체·배열로 흉내 내던 사전·집합을 전용 타입으로 만든 것이다. 키 비교는 SameValueZero 하나로 정해져 있어 `NaN` 키도 찾을 수 있다.

## 다른 선택지
- `WeakMap`: 키는 객체나 등록되지 않은 심볼이어야 하고, 키를 강하게 참조하지 않아 키 객체의 가비지 컬렉션을 막지 않는다. 대신 키 목록을 얻을 수 없다. 목록이 가비지 컬렉션 상태에 따라 달라져 결과가 비결정적이 되기 때문이다.
- `WeakSet`: 객체·심볼만 담고 열거할 수 없다. 메모리 누수 없이 DOM 요소에 표시를 해 두는 정도로 쓰임이 좁다.

## 참고
WeakMap으로 객체의 비공개 데이터를 숨기던 방식은 이제 클래스의 비공개 필드로 대신할 수 있다. 새 코드라면 어느 쪽이 의도를 더 잘 드러내는지 보고 고르기를 권한다.

## example

```js
// Map: 실행 중에 정해지는 키로 개수 세기
function countByCategory(cards) {
  const counts = new Map();
  for (const card of cards) {
    counts.set(card.category, (counts.get(card.category) ?? 0) + 1);
  }
  return counts;
}

const cards = [
  { title: "클로저", category: "javascript" },
  { title: "트랜잭션", category: "database" },
  { title: "Map과 Set", category: "javascript" },
  { title: "DI", category: "spring" },
];
const counts = countByCategory(cards);
console.log(counts.size); // 3
console.log(counts.get("javascript")); // 2
console.log(counts.has("python")); // false
for (const [category, n] of counts) {
  console.log(`${category}: ${n}`); // javascript, database, spring 순서 (넣은 순서)
}

// 객체도 키가 된다: 같은 객체여야 찾는다
const owner = { id: 1 };
const lastSeen = new Map();
lastSeen.set(owner, "2026-12-03");
console.log(lastSeen.get(owner)); // 2026-12-03
console.log(lastSeen.get({ id: 1 })); // undefined : 내용이 같아도 다른 객체

// Set: 중복 제거와 값으로 지우기
const tags = ["vue", "spring", "vue", "mysql", "spring"];
const unique = [...new Set(tags)];
console.log(unique); // ["vue", "spring", "mysql"]
console.log(Array.from(new Set(tags)).length); // 3

const selected = new Set();
selected.add(10);
selected.add(20);
selected.add(10); // 이미 있어서 무시된다
selected.delete(20); // 인덱스 없이 값으로 지운다
console.log(selected.size, selected.has(10)); // 1 true

// SameValueZero: NaN도 같은 값으로 본다
const nums = new Set([NaN, NaN]);
console.log(nums.size); // 1
console.log([NaN].indexOf(NaN)); // -1 : 배열 indexOf로는 못 찾는다
```

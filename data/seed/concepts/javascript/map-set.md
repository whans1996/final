---
name: Map과 Set
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Keyed_collections
prereq: 동등 비교 (==·===)와 truthy·falsy
---

## summary

`Set`은 겹치지 않는 값들의 모음이고, `Map`은 키마다 값 하나를 짝지어 두는 모음이다. 키와 값에 어떤 타입이든 쓸 수 있고 넣은 순서를 기억하므로, 중복 제거·소속 확인·실행 중에 생기는 키로 묶기에 알맞다.

## body

## 핵심
- `Set`은 `add`로 넣고 `has`로 들어 있는지 확인하고 `delete`로 값을 바로 지운다. 같은 값을 다시 넣어도 하나로 남는다.
- `Map`은 `set(키, 값)`으로 넣고 `get(키)`로 꺼낸다. 없는 키는 `undefined`를 돌려준다. `has`·`delete`·`clear`도 있다.
- 두 모음 모두 항목 수를 `size` 속성으로 바로 알 수 있고, `for...of`로 돌면 넣은 순서대로 나온다. `Map`은 `[키, 값]` 쌍으로 나온다.
- 같은 값인지는 `===`와 거의 같게 판단하되, `NaN`은 `NaN`과 같다고 보고 `+0`과 `-0`도 같다고 본다.
- 객체를 키나 값으로 넣으면 내용이 아니라 그 객체 자체로 구별한다.

## 주의
- 일반 객체를 사전처럼 쓰면 키가 문자열(또는 심볼)로 바뀐다. 숫자 `12`를 넣어도 `"12"`가 된다. 키 타입을 지켜야 하면 `Map`을 쓴다.
- `JSON.stringify(map)`은 내용 없이 `{}`를 만든다. 서버로 보낼 때는 `Object.fromEntries(map)`이나 `[...map]`으로 바꾼 뒤 직렬화한다.

## summary-beginner

`Set`은 이름이 한 번씩만 적히는 출석부예요. 같은 이름을 또 적어도 한 줄로 남아요. `Map`은 번호표마다 물건 하나를 맡겨 두는 보관소예요. 번호표만 보여 주면 맡긴 물건을 바로 찾아 줘요.

## summary-junior

`Set`은 `add`·`has`·`delete`·`size`로 고유한 값을, `Map`은 `set`·`get`·`has`·`delete`·`size`로 타입을 바꾸지 않는 키-값 쌍을 다룬다. 둘 다 삽입 순서로 순회되며, 배열과는 `[...set]`·`new Set(arr)`, 객체와는 `Object.fromEntries`·`Object.entries`로 오간다.

## summary-senior

`Map`·`Set`은 객체와 배열로 흉내 내던 사전·집합을 전용 자료구조로 분리해 키 타입 변환, 상속된 키 충돌, 값 삭제 비용을 없앴다. 다만 JSON처럼 평범한 객체·배열만 다루는 형식과 만나는 경계에서는 변환 비용이 생긴다.

## body-beginner

복습 기능을 만든다고 해 볼게요. 회원이 퀴즈에서 틀린 개념을 모아 "다시 볼 목록"을 만들려고 해요.

같은 개념을 두 번 틀려도 목록에는 한 번만 있어야 하죠. 이럴 때 `Set`이 딱 맞아요. `Set`에 개념 번호를 넣으면 이미 있는 번호는 다시 들어가지 않아요. 다 본 개념은 번호로 바로 지울 수 있어요.

이번에는 "개념마다 몇 번 틀렸는지"를 세고 싶어요. 개념 번호(키)마다 틀린 횟수(값)를 붙여 두면 되는데, 이게 `Map`이에요. `get(번호)`로 지금까지 센 수를 꺼내고 1을 더해 `set`으로 다시 넣으면 돼요.

일반 객체로도 비슷하게 할 수 있지만, 객체는 숫자 번호를 몰래 글자로 바꿔 버려요. `Map`은 넣은 그대로 숫자로 기억해요.

## 용어
- 모음(컬렉션): 값 여러 개를 담는 자료 묶음이에요.
- 키: 값을 찾을 때 쓰는 번호표예요.
- 값: 키에 붙여 둔 데이터예요.
- 중복: 같은 값이 두 번 이상 있는 것이에요.
- 순회: 모음의 항목을 처음부터 하나씩 꺼내 보는 것이에요.
- 직렬화: 데이터를 서버로 보내거나 저장하려고 글자(JSON)로 바꾸는 일이에요.

## 언제 보게 되나
체크박스로 고른 항목 번호를 모아 두는 코드, 태그 목록의 중복을 지우는 `[...new Set(tags)]`, 서버 응답을 id별로 찾아 쓰려고 미리 `Map`에 담아 두는 코드에서 보게 돼요.

## body-junior

## 핵심
- `new Set(배열)`·`new Map([[키, 값], ...])`처럼 순회 가능한 값으로 바로 만들 수 있다. `Object.entries(obj)`의 결과도 `Map` 생성자에 넣을 수 있다.
- `map.keys()`·`map.values()`·`map.entries()`는 반복자를 돌려준다. 배열 메서드를 쓰려면 `[...map.values()]`로 펼친다.
- 최근 표준에는 `Set`끼리 비교하는 `union`·`intersection`·`difference` 메서드가 추가되었다. 지원하지 않는 실행 환경이 있을 수 있으니 대상 브라우저를 확인한다.
- 객체 키는 같은 참조여야 찾는다. 서버에서 다시 받은 같은 내용의 객체로는 `get`이 실패하므로, 이런 경우 키로 객체 대신 id를 쓴다.

## 순서
예제에서 오답 수를 세는 흐름이다.
1. 빈 `Map`을 만든다.
2. 결과를 돌며 맞은 문제는 건너뛴다.
3. `get(conceptId)`로 지금 수를 읽고, 처음 보는 키면 `undefined`이므로 `?? 0`으로 바꾼다.
4. 1을 더해 `set`으로 덮어쓴다. 같은 키에 `set`하면 순서는 처음 넣은 자리 그대로다.
5. 다 모은 뒤 `Object.fromEntries`로 객체로 바꿔 API에 보낸다.

`?? 0`을 쓰는 이유는 `get`이 "키 없음"을 `undefined`로 알려 주기 때문이다. `||`를 써도 결과는 같지만 값으로 0을 저장하는 맵에서는 `??`가 의도를 정확히 드러낸다.

## 주의
- `map[키] = 값`처럼 대괄호로 넣으면 `Map` 항목이 아니라 객체 속성이 생긴다. `get`으로 꺼낼 수 없으니 항상 `set`을 쓴다.
- `size`는 메서드가 아니라 속성이다. `map.size()`처럼 부르면 `TypeError`가 난다.

## body-senior

## 설계 의도
예전 코드는 "id로 찾기"를 `{}`로, "중복 없는 목록"을 배열로 흉내 냈다. 그러면 개념 번호가 몰래 문자열이 되고, `"constructor"` 같은 이름이 물려받은 속성과 부딪히고, 목록에서 하나를 지울 때마다 위치부터 찾아야 했다. `Map`·`Set`은 "찾기용 모음"이라는 역할만 맡는 타입이라, 키를 넣은 그대로 비교하고, 개수를 바로 알려 주고, 넣은 순서대로 돌려준다.

## 대가
- 경계 변환: JSON·`localStorage`·API 본문은 객체·배열만 다루므로 저장·전송할 때마다 변환 코드가 붙는다.
- 키가 미리 정해진 레코드(회원 정보처럼 필드 이름이 고정된 데이터)는 객체가 더 읽기 쉽고 구조 분해와도 잘 맞는다. 항목을 자주 넣고 빼는 사전, 실행 중에 생기는 키에 `Map`을 쓰는 편이 좋다.

## 다른 선택지
- `WeakMap`·`WeakSet`: 화면 요소나 응답 객체처럼 언젠가 버려질 객체에 계산 결과를 붙여 둘 때 쓴다. 키로는 객체(또는 `Symbol.for`로 등록하지 않은 심볼)만 받으며, 그 객체를 아무도 쓰지 않게 되면 붙여 둔 값도 함께 치워질 수 있다. 언제 치워질지 모르므로 순회도 `size`도 없다.
- 클래스 `#` 필드: 인스턴스마다 숨긴 값을 두는 것이 목적이라면 `WeakMap`보다 `#` 필드가 읽기 쉽다.

## example

```js
// 퀴즈 결과에서 개념별 오답 수 세기
const results = [
  { conceptId: 12, correct: false },
  { conceptId: 7, correct: true },
  { conceptId: 12, correct: false },
  { conceptId: 30, correct: false },
];
const wrongByConcept = new Map();
for (const r of results) {
  if (r.correct) continue;
  wrongByConcept.set(r.conceptId, (wrongByConcept.get(r.conceptId) ?? 0) + 1);
}
console.log(wrongByConcept.get(12), wrongByConcept.get(7)); // 2 undefined
console.log([...wrongByConcept.keys()]); // [ 12, 30 ] : 숫자 키 그대로

// 객체는 키를 문자열로 바꾼다
const asObject = {};
asObject[12] = 2;
console.log(Object.keys(asObject)); // [ '12' ]

// API로 보낼 때는 객체로 바꾼다
console.log(JSON.stringify(wrongByConcept)); // {}
console.log(JSON.stringify(Object.fromEntries(wrongByConcept))); // {"12":2,"30":1}

// Set: 다시 볼 개념 목록
const reviewQueue = new Set([12, 30]);
reviewQueue.add(12); // 이미 있어서 그대로
reviewQueue.add(7);
reviewQueue.delete(30); // 값으로 바로 지운다
console.log([...reviewQueue], reviewQueue.size); // [ 12, 7 ] 2

// 집합 비교 (최근 표준 메서드)
const bookmarked = new Set([7, 44]);
console.log([...reviewQueue.intersection(bookmarked)]); // [ 7 ]
console.log([...reviewQueue.union(bookmarked)]); // [ 12, 7, 44 ]

// 객체 키는 같은 객체여야 찾는다
const card = { id: 12 };
const openedAt = new Map([[card, "12-06"]]);
console.log(openedAt.get(card), openedAt.get({ id: 12 })); // 12-06 undefined

// NaN도 하나로 본다
console.log(new Set([NaN, NaN, 0, -0]).size); // 2
```

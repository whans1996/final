---
name: 상태 불변성 (객체·배열 상태 바꾸기)
category: react
difficulty: BEGINNER
reference: https://react.dev/learn/updating-objects-in-state
prereq: useState 상태, 얕은 복사와 깊은 복사 (참조 값)
---

## summary

React state에 넣은 객체와 배열은 읽기 전용으로 다루고, 바꿀 때는 기존 것을 고치지 않고 새 객체·새 배열을 만들어 set 함수에 넘긴다. 중첩된 값을 바꾸면 바뀐 속성에서 맨 위까지 각 층을 전개 구문으로 새로 만든다.

## body

## 핵심
- `position.x = 5`처럼 state 안의 객체를 직접 고치는 것을 변경(mutation)이라고 한다. React는 이런 변경을 알아채지 못한다.
- 객체는 `{ ...person, name: '새 이름' }`처럼 복사하면서 바뀐 속성만 덮어쓴다. 전개 구문은 한 층만 복사한다.
- 중첩 객체는 바뀐 속성부터 위로 모든 층을 새로 만든다. `{ ...person, stats: { ...person.stats, correct: 3 } }`.
- 배열은 원본을 바꾸는 메서드 대신 새 배열을 돌려주는 방법을 쓴다. 추가는 `[...arr, item]`·`concat`, 삭제는 `filter`·`slice`, 바꾸기는 `map`이다.
- 정렬·뒤집기는 `[...arr]`로 복사한 뒤 복사본에 `sort`·`reverse`를 쓴다.

## 주의
- 피할 배열 메서드: `push`·`unshift`(추가), `pop`·`shift`·`splice`(삭제), `arr[i] = ...`(바꾸기), `sort`·`reverse`(원본 정렬).
- 배열을 복사해도 안의 객체는 원본과 같다. `copy[0].seen = true`는 원래 state의 객체를 바꾸는 변경이다. 항목 하나를 바꿀 때는 `map`에서 그 항목만 `{ ...item, seen: true }`로 새로 만든다.
- 방금 새로 만든 지역 객체는 자유롭게 고쳐도 된다. 문제는 이미 state에 들어 있는 객체를 고치는 것이다.

## summary-beginner

state에 든 객체와 배열은 고치지 말고 새로 만들어서 바꿔 넣어요. 공책에 지우개로 고쳐 쓰는 대신 새 쪽에 고친 내용을 적어 내는 것과 같아요. 그래야 React가 바뀐 걸 알아채고 화면을 다시 그려요.

## summary-junior

객체는 `{ ...obj, key: value }`, 배열은 추가 `[...arr, x]`, 삭제 `filter`, 바꾸기 `map`으로 새 값을 만든다. 전개 구문은 얕은 복사라 중첩 객체는 바뀐 경로의 층마다 다시 펼쳐야 하고, 배열 안 객체도 `map`에서 새로 만든다.

## summary-senior

state를 스냅숏으로 다루면 이전 상태가 보존되어 `===` 비교만으로 변경을 판단할 수 있고, `memo` 같은 최적화와 되돌리기 기능이 쉬워진다. 깊은 중첩에서 펼치기가 번거로우면 구조를 평평하게 만들거나 Immer로 변경처럼 쓰고 새 객체를 얻는다.

## body-beginner

React에 "이 값이 바뀌었어"라고 알려 주는 방법은 set 함수에 새 값을 넘기는 거예요. 그런데 객체를 직접 고친 뒤 같은 객체를 넘기면, React 입장에서는 "아까 받은 그 객체네"라고 보고 바뀐 걸 모를 수 있어요.

그래서 규칙은 간단해요. state 안의 객체와 배열은 읽기만 하고, 바꿀 때는 새로 만들어요.

- 객체: `{ ...form, title: '새 제목' }`처럼 원래 내용을 펼쳐 넣고 바뀐 칸만 덮어써요.
- 배열에 추가: `[...cards, newCard]`
- 배열에서 삭제: `cards.filter((c) => c.id !== id)`
- 배열 항목 바꾸기: `cards.map((c) => (c.id === id ? { ...c, done: true } : c))`

## 용어
- 불변성: 한 번 만든 값을 고치지 않고, 바꿀 때마다 새 값을 만드는 방식이에요.
- 변경(mutation): 이미 있는 객체나 배열의 내용을 직접 고치는 거예요.
- 전개 구문: `...`을 써서 객체나 배열의 내용을 펼쳐 넣는 문법이에요.
- 중첩: 객체 안에 또 객체가 들어 있는 모양이에요.

## 언제 보게 되나
"버튼을 눌렀는데 데이터는 바뀌었는데 화면이 그대로예요"라는 문제를 만나면, state 객체를 직접 고치지 않았는지부터 확인해요.

## body-junior

## 핵심
- 변경 방법 대응표: 추가 `push`·`unshift` → 전개 구문·`concat`, 삭제 `pop`·`shift`·`splice` → `filter`·`slice`, 바꾸기 `splice`·인덱스 대입 → `map`, 정렬 `sort`·`reverse` → 복사 후 정렬.
- 가운데 끼워 넣기: `[...arr.slice(0, i), item, ...arr.slice(i)]`.
- `slice`는 복사하고 `splice`는 원본을 바꾼다. 이름이 비슷하니 리뷰에서 특히 본다.
- 객체는 메모리 안에서 실제로 중첩된 것이 아니라 서로를 가리키는 별개 객체다. 두 객체가 같은 안쪽 객체를 가리킬 수 있고, 그것을 고치면 양쪽이 함께 바뀐다.

## 순서 (예제의 `handleSolve`)
1. `cards.map`으로 새 배열을 만든다.
2. 대상 카드만 `{ ...card, stats: { ...card.stats, correct: card.stats.correct + 1 } }`로 바깥·안쪽 층을 새로 만든다.
3. 나머지 카드는 원래 객체를 그대로 넣는다. 바뀌지 않은 항목은 참조가 같다.
4. 새 배열을 `setCards`에 넘긴다.

## 주의
- 중첩이 깊어 펼치기가 길어지면 `use-immer`의 `useImmer`를 쓸 수 있다. 업데이트 함수에서 `draft`를 변경하듯 쓰면 라이브러리가 새 객체를 만들어 준다. `useState`와 한 컴포넌트에서 섞어 써도 된다.
- 같은 데이터를 여러 곳에 중첩해 두지 말고 ID로 참조하는 평평한 구조를 고려한다.

## body-senior

## 왜 변경하지 않는가
- 디버깅: 이전 state가 그대로 남아 있어 로그로 렌더 사이 값을 비교할 수 있다.
- 최적화: `memo`처럼 이전 값과 `===`로 비교해 작업을 건너뛰는 기능은 객체를 고치지 않는다는 전제에서만 믿을 수 있다.
- 새 기능: React의 최근 기능들은 state가 스냅숏처럼 동작한다고 가정한다. 과거 state를 고치면 이 기능들을 쓰지 못할 수 있다.
- 요구사항 변화: 되돌리기·변경 이력·폼 초기화는 과거 사본이 바뀌지 않아야 쉽게 만든다.
- 구현 단순성: React가 객체를 감싸거나 추적하지 않아도 되므로 어떤 객체든 state에 넣을 수 있다.

## 선택지
- 직접 펼치기: 의존성이 없고 무엇이 새로 만들어지는지 코드에 다 보인다. 중첩이 깊으면 장황하다.
- 구조 평탄화: 중첩 대신 ID로 연결하면 갱신 경로가 짧아지고 같은 데이터를 두 곳에 두는 문제가 사라진다.
- Immer: 변경하는 듯한 코드로 새 객체를 얻는다. 간결하지만 `draft` 밖의 객체를 고치면 여전히 변경이다.

## 위험
- 얕은 복사 뒤 안쪽 객체를 고치는 코드는 화면이 우연히 갱신되기도 해서 버그가 숨어 있다가, 비교 기반 최적화를 붙이는 순간 드러난다.

## diagram
flowchart LR
  A[cards 이전 배열] --> C1[카드1 객체]
  A --> C2[카드2 객체]
  B[cards 새 배열] --> C1
  B --> N2[카드2 새 객체]
  N2 --> S2[stats 새 객체]

## practice
- 리뷰에서 state 배열에 `push`·`splice`·`sort`를 직접 쓰는 코드가 보이면 새 배열을 만드는 방식으로 바꾸자고 제안한다.
- 배열 안 객체 하나를 바꿀 때는 `map`으로 대상만 새로 만들고 나머지는 그대로 둔다.
- 정렬된 목록을 보여 줄 때는 state를 정렬하지 말고 렌더 중에 복사본을 정렬해 쓴다.
- 중첩 갱신 코드가 여러 층으로 길게 펼쳐지면 구조를 평평하게 바꾸거나 Immer를 검토한다.

## interview
- **Q. React state를 직접 바꾸면 안 되는 이유는요?**
  - React가 변경을 알아채지 못해 화면이 갱신되지 않을 수 있고, 이전 값과 `===` 비교로 작업을 건너뛰는 최적화와 되돌리기 같은 기능이 이전 state가 보존된다는 전제를 깨기 때문이다.
- **Q. 중첩 객체 state는 어떻게 바꾸나요?**
  - 바뀐 속성에서 맨 위까지 각 층을 전개 구문으로 새로 만든다. 전개 구문은 한 층만 복사하기 때문이다.
- **Q. 배열 state에서 항목을 지우거나 바꾸는 방법은요?**
  - 지우기는 `filter`, 바꾸기는 `map`으로 새 배열을 만든다. `splice`나 인덱스 대입은 원본을 바꾸므로 쓰지 않는다.

## example

```jsx
import { useState } from 'react';

const initialCards = [
  { id: 1, title: '클로저', stats: { correct: 0, total: 0 } },
  { id: 2, title: '호이스팅', stats: { correct: 1, total: 2 } },
];

export default function CardBoard() {
  const [cards, setCards] = useState(initialCards);

  function handleSolve(id) {
    // 이렇게 하면 안 됨: cards.find((c) => c.id === id).stats.correct += 1; setCards(cards)
    setCards(
      cards.map((card) =>
        card.id === id
          ? { ...card, stats: { ...card.stats, correct: card.stats.correct + 1, total: card.stats.total + 1 } }
          : card,
      ),
    );
  }

  function handleAdd(title) {
    setCards([...cards, { id: Date.now(), title, stats: { correct: 0, total: 0 } }]);
  }

  function handleRemove(id) {
    setCards(cards.filter((card) => card.id !== id));
  }

  // 정렬은 복사본에서: state 원본은 그대로 둔다
  const sorted = [...cards].sort((a, b) => a.title.localeCompare(b.title));

  return (
    <div>
      <button onClick={() => handleAdd('프로토타입')}>카드 추가</button>
      <ul>
        {sorted.map((card) => (
          <li key={card.id}>
            {card.title} ({card.stats.correct}/{card.stats.total})
            <button onClick={() => handleSolve(card.id)}>맞힘</button>
            <button onClick={() => handleRemove(card.id)}>삭제</button>
          </li>
        ))}
      </ul>
    </div>
  );
}
```

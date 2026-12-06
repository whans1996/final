---
name: React 리스트 렌더링과 key
category: react
difficulty: BEGINNER
reference: https://react.dev/learn/rendering-lists
---

## summary

React는 배열을 `map()`으로 JSX 요소 배열로 바꿔 목록을 그린다. 각 요소에는 형제 사이에서 고유하고 바뀌지 않는 `key`를 붙여야 React가 추가·삭제·정렬을 정확히 반영한다.

## body

## 핵심
- `items.map(item => <li key={item.id}>{item.name}</li>)`처럼 `map()` 바로 안의 JSX 요소에 `key`를 준다.
- 일부만 보여 주려면 `filter()`로 먼저 걸러 새 배열을 만들고 그 결과를 `map()`한다.
- key는 문자열이나 숫자이고, 형제 사이에서만 고유하면 된다. 다른 배열에서는 같은 key를 다시 써도 된다.
- DB에서 온 데이터는 DB id를, 앱에서 만든 데이터는 증가 카운터·`crypto.randomUUID()`로 만들 때 정한 값을 key로 쓴다.

## 주의
- 배열 인덱스를 key로 쓰지 않는다. key를 안 주면 React가 인덱스를 쓰는데, 항목을 끼워 넣거나 지우거나 순서를 바꾸면 항목과 인덱스의 대응이 어긋나 미묘한 버그가 생긴다.
- `key={Math.random()}`처럼 렌더링 중에 key를 만들지 않는다. 매번 key가 달라져 모든 컴포넌트와 DOM이 새로 만들어지고 목록 안의 입력값도 사라진다.
- 화살표 함수에 `{`를 쓰면 `return`을 꼭 적는다. `item => { <li>..</li> }`는 아무것도 돌려주지 않는다.

## summary-beginner

목록을 그릴 때 항목마다 붙이는 이름표가 key예요. 이름표가 있어야 React가 항목이 추가되거나 순서가 바뀌어도 누가 누구인지 헷갈리지 않아요.

## summary-junior

배열을 `filter()`로 거르고 `map()`으로 JSX 배열을 만든다. `map()` 안의 요소에 데이터에서 온 안정적인 `key`를 주며, `key`는 컴포넌트 props로 전달되지 않는다.

## summary-senior

key는 렌더링 사이에 배열 항목과 컴포넌트를 짝짓는 힌트다. 데이터에 포함된 안정적 id를 요구하는 대신, 재정렬·삽입·삭제에서도 상태와 DOM이 올바른 항목에 남는다.

## body-beginner

교실 사물함을 떠올려 보세요. 사물함에 "세 번째 칸"이라고만 써 두면, 학생 한 명이 전학 가서 칸을 당기는 순간 남의 물건이 내 칸에 들어와요. 학생 이름표를 붙여 두면 칸이 옮겨져도 물건 주인이 바뀌지 않죠. React 목록의 key가 바로 이 이름표예요.

목록은 데이터 배열을 `map()`으로 돌면서 항목마다 `<li>` 같은 요소를 하나씩 만들어 그려요. 이때 각 요소에 `key`를 붙여요. key를 빠뜨리면 브라우저 콘솔에 아래처럼 시작하는 경고가 떠요. 목록의 항목마다 서로 다른 key를 붙이라는 뜻이에요.

```text
Each child in a list should have a unique "key" prop.
```

Vue의 `v-for`에 `:key`를 붙이던 것과 같은 이유예요.

## 용어
- `map()`: 배열의 각 항목을 다른 값으로 바꾼 새 배열을 만드는 함수예요.
- `filter()`: 조건에 맞는 항목만 남긴 새 배열을 만드는 함수예요.
- key: 같은 목록 안에서 항목을 구별하는 고유한 문자열이나 숫자예요.

AI가 만든 코드에서 `key={index}`나 `key={i}`가 보이면 목록이 바뀌는 화면인지 꼭 확인해 보세요.

## body-junior

## 핵심
- `map()` 호출 바로 안에 있는 JSX 요소가 key를 받는다. 컴포넌트로 뽑아냈다면 `<Recipe key={r.id} {...r} />`처럼 호출하는 쪽에 key를 두고, 컴포넌트가 돌려주는 루트 요소에 두지 않는다.
- key는 React가 쓰는 힌트일 뿐 props로 전달되지 않는다. 자식이 id가 필요하면 `<Profile key={id} userId={id} />`처럼 따로 넘긴다.
- 항목 하나가 여러 DOM 노드를 그려야 하면 `<div>`로 감싸거나 `<Fragment key={...}>`를 쓴다. 짧은 `<>` 문법은 key를 받지 못한다.

## 순서
- 렌더링마다 React는 이전 key와 새 key를 비교해 같은 key의 항목을 같은 컴포넌트로 본다. 그래서 key는 렌더링 사이에 바뀌면 안 되고, 렌더링 중이 아니라 데이터에 미리 들어 있어야 한다.
- 데이터를 만들 때 key를 정해 두는 이유가 여기 있다. 렌더링할 때 만들면 매번 다른 key가 되어 짝을 찾지 못한다.

## 주의
- 인덱스 key는 순서가 절대 바뀌지 않는 정적 목록에서만 괜찮다.
- `Math.random()` key는 느리고 입력값을 잃게 만든다.
- 같은 배열을 `filter()` 두 번으로 나누면 항목마다 조건을 두 번 확인한다. 조건이 가벼우면 괜찮지만 무거우면 반복문 하나로 합친다.

## body-senior

key 설계의 핵심은 "항목의 정체성은 데이터가 가진다"는 것이다. React는 key로 배열 항목과 컴포넌트를 짝지어, 순서가 바뀌거나 중간에 항목이 들어가도 해당 항목의 상태와 DOM을 그대로 옮긴다. 그래서 key는 형제 사이에서 고유하고, 렌더링 사이에 바뀌지 않아야 한다.

선택지는 출처에 따라 갈린다. 서버 데이터면 DB id가 가장 자연스럽다. 클라이언트에서 만드는 항목이면 생성 시점에 증가 카운터, `crypto.randomUUID()`, `uuid` 같은 패키지로 id를 붙인다. id가 없고 중복이 없다고 확신할 수 있으면 재료 이름 같은 값도 쓸 수 있다.

위험은 두 방향이다. 인덱스 key는 삽입·삭제·정렬 때 상태가 다른 항목에 붙는 조용한 버그를 만든다. 반대로 매번 새로 만드는 무작위 key는 모든 항목을 다시 만들어 성능을 떨어뜨리고 입력값을 잃게 한다. 인덱스가 허용되는 경우는 순서가 변하지 않는 정적 목록뿐이다.

## example

```jsx
// Adapted from react.dev (CC BY 4.0, https://react.dev/learn/rendering-lists)
import { Fragment } from 'react';

const people = [
  { id: 1, name: '퀴리', profession: 'chemist' },
  { id: 2, name: '라마르', profession: 'inventor' },
  { id: 3, name: '호지킨', profession: 'chemist' },
];

function Person({ personId, name }) {
  return <span data-id={personId}>{name}</span>;
}

export default function ChemistList() {
  const chemists = people.filter((p) => p.profession === 'chemist');

  return (
    <>
      <ul>
        {chemists.map((p) => (
          // key는 map 바로 안의 요소에, 자식에게 필요한 id는 따로 넘긴다
          <li key={p.id}>
            <Person personId={p.id} name={p.name} />
          </li>
        ))}
      </ul>
      <dl>
        {people.map((p) => (
          <Fragment key={p.id}>
            <dt>{p.name}</dt>
            <dd>{p.profession}</dd>
          </Fragment>
        ))}
      </dl>
    </>
  );
}
```

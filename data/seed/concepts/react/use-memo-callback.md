---
name: useMemo·useCallback 메모이제이션
category: react
difficulty: SENIOR
reference: https://react.dev/reference/react/useMemo
prereq: useEffect와 정리 함수, 클로저
---

## summary

`useMemo`는 계산 결과를, `useCallback`은 함수 자체를 다시 렌더링 사이에 캐시해 의존성이 바뀔 때만 새로 만든다. 성능 최적화 용도로만 쓰고, 없어도 올바르게 동작하는 코드여야 한다.

## body

## 핵심
- `useMemo(calculateValue, deps)`는 첫 렌더링에 계산하고, 이후 deps가 `Object.is`로 모두 같으면 저장한 값을 돌려준다.
- `useCallback(fn, deps)`는 `useMemo(() => fn, deps)`와 같다. 함수를 돌려주는 계산을 감싸는 번거로움을 없앤 것이다.
- 쓸모가 있는 경우는 세 가지다. 눈에 띄게 느린 계산이면서 deps가 드물게 바뀔 때, `memo`로 감싼 자식에 props로 넘길 때, 다른 Hook의 의존성일 때.
- `console.time`으로 재서 1ms 이상이면 메모이제이션을 고려한다. 수천 개 객체를 만들거나 돌지 않는다면 대개 비싸지 않다.

## 주의
- 의존성 배열을 빠뜨리면 매 렌더링마다 다시 계산한다. AI 코드에서 `useMemo(() => ...)`만 쓰고 두 번째 인자가 없는 경우를 확인한다.
- 렌더링마다 새로 만드는 객체를 deps에 넣으면 메모이제이션이 매번 깨진다. 그 객체를 계산 안으로 옮긴다.
- 모든 값을 감싸지 않는다. 대부분은 이득도 해도 크지 않지만 읽기 어려워진다.
- 반복문 안에서 `useMemo`를 부를 수 없다. 항목을 컴포넌트로 뽑아 그 최상위에서 부르거나 그 컴포넌트를 `memo`로 감싼다.

## summary-beginner

useMemo와 useCallback은 한 번 계산한 결과나 만든 함수를 기억해 두었다가, 재료가 그대로면 다시 만들지 않고 꺼내 쓰는 기능이에요. 화면이 느릴 때 쓰는 속도 개선 도구예요.

## summary-junior

`useMemo(calculateValue, deps)`는 값을, `useCallback(fn, deps)`는 함수를 캐시한다. deps를 `Object.is`로 이전과 비교해 같으면 이전 결과를 돌려주며, Strict Mode 개발 환경에서는 계산을 두 번 부른다.

## summary-senior

메모이제이션은 재계산·재렌더링을 건너뛰는 대신 의존성 관리와 가독성 비용을 낸다. 캐시는 의미 보장이 아니라 React가 버릴 수 있으므로, 동작이 캐시에 의존하면 state나 ref를 써야 한다.

## body-beginner

수학 숙제에서 긴 계산을 한 번 하고 답을 메모해 두는 것과 비슷해요. 문제의 숫자가 그대로면 메모를 보고 답을 쓰고, 숫자가 바뀌었을 때만 다시 계산하죠.

React 컴포넌트는 다시 렌더링될 때마다 본문 전체가 다시 실행돼요. 그래서 큰 목록을 거르는 계산도 관계없는 값이 바뀔 때마다 다시 돌아요. `useMemo`로 감싸면 재료(의존성)가 그대로일 때 이전 결과를 꺼내 써요. `useCallback`은 계산 결과 대신 함수를 기억해 두는 버전이에요.

Vue의 `computed`가 자동으로 하던 캐시를, React에서는 의존성을 직접 적어 가며 한다고 생각하면 돼요.

## 용어
- 메모이제이션: 계산 결과를 저장해 두고 같은 입력이면 다시 쓰는 기법이에요.
- 의존성 배열: 계산에 쓰는 값의 목록이에요. 이 중 하나라도 바뀌면 다시 계산해요.
- `memo`: props가 그대로면 자식 컴포넌트를 다시 그리지 않게 감싸는 함수예요.

AI가 만든 코드에 `useMemo`·`useCallback`이 아주 많다면, 정말 필요한 곳인지 한 번 따져 볼 만해요.

## body-junior

## 순서
- 첫 렌더링: 인자 없이 `calculateValue()`를 호출해 결과를 저장하고 돌려준다.
- 다음 렌더링: deps의 각 항목을 이전 값과 `Object.is`로 비교한다. 모두 같으면 저장한 값을, 하나라도 다르면 다시 계산해 저장하고 돌려준다.
- 그래서 `useMemo`는 첫 렌더링을 빠르게 하지 못하고, 업데이트 때 일을 건너뛸 뿐이다.

## 핵심
- 부모가 다시 렌더링되면 자식도 기본적으로 모두 다시 렌더링된다. 자식을 `memo`로 감싸면 props가 같을 때 건너뛰지만, 매번 새 배열·객체·함수를 넘기면 props가 늘 달라 효과가 없다.
- 이때 넘기는 값은 `useMemo`, 넘기는 함수는 `useCallback`으로 같은 참조를 유지한다.
- deps는 계산 안에서 읽는 모든 반응형 값(props, state, 본문의 변수·함수)이고, React 린트가 빠진 것을 검사한다.

## 주의
- `useMemo(() => { matchMode: 'whole' }, deps)`는 객체가 아니라 함수 본문으로 해석되어 `undefined`를 돌려준다. 명시적으로 `return`을 쓴다.
- 계산 함수는 순수해야 한다. Strict Mode에서 두 번 불려도 결과가 같아야 하며, props를 바꾸는 것은 버그다.
- Effect 의존성으로 쓰는 객체는 `useMemo`보다 Effect 안에서 만드는 것이 낫다.

## body-senior

설계상 `useMemo`는 성능 최적화일 뿐 의미 보장이 아니다. React는 개발 중 파일 수정, 첫 마운트 중 일시 중단 같은 이유로 캐시를 버릴 수 있고, 앞으로 가상화 목록처럼 화면 밖 항목의 캐시를 버리는 기능도 생길 수 있다. 그래서 값이 유지되어야 동작이 맞는다면 state나 ref를 써야 한다. 코드는 메모이제이션 없이 먼저 올바르게 동작해야 한다.

다른 선택지가 먼저다. 문서는 메모이제이션이 필요 없게 만드는 원칙을 든다. 래퍼가 JSX를 `children`으로 받게 하기, state를 필요한 만큼만 끌어올리기, 렌더링 로직을 순수하게 두기, state를 고치는 불필요한 Effect 없애기, 객체·함수를 Effect 안이나 컴포넌트 밖으로 옮겨 의존성 줄이기다. 그래도 느리면 React DevTools Profiler로 이득을 볼 컴포넌트를 찾는다. React Compiler는 값과 함수를 자동으로 메모이제이션해 수동 `useMemo`의 필요를 줄인다.

위험은 과잉 적용이다. 모든 것을 감싸면 가독성이 떨어지고, 늘 새로 만들어지는 값 하나가 컴포넌트 전체의 메모이제이션을 깨뜨린다. 페이지 일부를 통째로 바꾸는 정도의 거친 상호작용 앱에는 대개 필요 없고, 도형을 움직이는 편집기처럼 세밀한 상호작용에서 효과가 있다.

## example

```jsx
// Adapted from react.dev (CC BY 4.0, https://react.dev/reference/react/useMemo)
import { memo, useCallback, useMemo, useState } from 'react';

function filterTodos(todos, tab) {
  return todos.filter((t) => (tab === 'done' ? t.done : tab === 'active' ? !t.done : true));
}

const TodoList = memo(function TodoList({ items, onToggle }) {
  return (
    <ul>
      {items.map((t) => (
        <li key={t.id} onClick={() => onToggle(t.id)}>
          {t.done ? '✔ ' : ''}{t.text}
        </li>
      ))}
    </ul>
  );
});

export default function TodoPage({ todos, setTodos }) {
  const [tab, setTab] = useState('all');
  const [dark, setDark] = useState(false);

  // dark만 바뀔 때는 다시 거르지 않고, TodoList도 같은 items를 받아 건너뛴다
  const visible = useMemo(() => filterTodos(todos, tab), [todos, tab]);

  const handleToggle = useCallback(
    (id) => {
      setTodos((prev) => prev.map((t) => (t.id === id ? { ...t, done: !t.done } : t)));
    },
    [setTodos]
  );

  return (
    <div className={dark ? 'dark' : 'light'}>
      <button onClick={() => setDark(!dark)}>테마</button>
      <button onClick={() => setTab('all')}>전체</button>
      <button onClick={() => setTab('active')}>진행 중</button>
      <button onClick={() => setTab('done')}>완료</button>
      <TodoList items={visible} onToggle={handleToggle} />
    </div>
  );
}
```

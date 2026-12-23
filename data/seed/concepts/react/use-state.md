---
name: useState 상태
category: react
difficulty: BEGINNER
reference: https://react.dev/reference/react/useState
prereq: 컴포넌트와 JSX
---

## summary

`useState`는 컴포넌트에 기억할 값(state)을 추가하는 Hook이다. `[값, set함수]` 쌍을 돌려주고, set 함수를 부르면 다음 렌더링에서 새 값으로 화면을 다시 그린다.

## body

## 핵심
- `const [count, setCount] = useState(0)`처럼 배열 구조 분해로 받고, 이름은 `[something, setSomething]`으로 짓는다.
- 초기값은 첫 렌더링에만 쓰인다. 계산이 무거우면 `useState(createTodos)`처럼 함수 자체를 넘긴다.
- set 함수는 다음 렌더링의 값만 바꾼다. 호출 직후에 변수를 읽으면 여전히 이전 값이다.
- 이전 값을 기준으로 여러 번 바꿀 때는 `setCount(c => c + 1)` 같은 업데이터 함수를 쓴다.

## 주의
- 객체·배열 state를 직접 바꾸지 않는다. `form.name = 'x'; setForm(form)`은 같은 참조라 `Object.is`로 같다고 보고 다시 그리지 않는다. `setForm({ ...form, name: 'x' })`처럼 새 객체로 바꾼다.
- `onClick={handleClick()}`처럼 렌더링 중에 set을 부르는 핸들러를 호출하면 "Too many re-renders" 오류가 난다. `onClick={handleClick}`으로 함수를 넘긴다.
- `useState`는 컴포넌트나 커스텀 Hook의 최상위에서만 부른다. 반복문·조건문 안에서 부르지 않는다.

## summary-beginner

useState는 컴포넌트에 기억할 값(state 변수)을 하나 더해 주는 React Hook이에요. 함께 받은 set 함수로 값을 바꾸면 React가 컴포넌트를 다시 렌더링해요.

## summary-junior

`useState(initialState)`는 현재 state와 set 함수를 돌려준다. set 함수는 다음 값이나 업데이터 함수를 받고, 다음 렌더링을 예약하며, 이벤트 핸들러 안의 여러 호출은 한 번에 묶어 처리된다.

## summary-senior

state를 읽기 전용 스냅숏으로 두고 교체만 허용해, React가 `Object.is` 비교만으로 다시 그릴지 정할 수 있게 했다. 대신 객체·배열 state는 직접 고치지 못하고 언제나 새 객체로 바꿔 넣어야 한다.

## body-beginner

`useState`는 컴포넌트에 state 변수를 하나 더해 주는 Hook이에요. `const [count, setCount] = useState(0)`처럼 쓰면 처음 값은 0이 되고, 돌려받은 `setCount`로 값을 바꿀 수 있어요.

값이 적힌 메모장과 그 값을 고치는 펜을 한 쌍으로 받는다고 생각하면 이해하기 쉬워요. set 함수에 새 값을 넘기면 React가 컴포넌트를 다시 렌더링해서 화면이 바뀌어요.

React에서 state는 읽기 전용으로 다뤄요. 그래서 객체를 직접 고치지 말고 `{ ...form }`처럼 새 객체를 만들어 set 함수에 넘겨야 해요.

## 용어
- state 변수: `useState`가 컴포넌트에 더해 주는 값이에요. set 함수로 바꿔요.
- Hook: `useState` 같은 React 함수예요. 컴포넌트나 직접 만든 Hook의 최상위에서만 부를 수 있고, 반복문·조건문 안에서는 부를 수 없어요.
- 다시 렌더링: set 함수가 일으키는 일로, 컴포넌트를 새 state로 다시 그리는 거예요.

처음에는 입력창에 적은 글자나 버튼을 누른 횟수를 state에 담는 예제부터 따라 해 보세요.

## body-junior

## 핵심
- `useState(initialState)`는 두 값을 가진 배열을 돌려준다. 첫 렌더링의 state는 초기값과 같고, 이후 초기값 인자는 무시된다.
- 함수를 넘기면 초기화 함수로 보고 초기화 때 한 번만 부른다. `useState(createTodos())`처럼 호출 결과를 넘기면 매 렌더링마다 함수가 실행된다.
- 이름은 `[something, setSomething]`처럼 배열 구조 분해로 짓는 것이 관례다.

## 순서
- set을 부르면 값이 즉시 바뀌지 않는다. React는 이벤트 핸들러가 모두 끝난 뒤 쌓인 업데이트를 한 번에 처리해 다시 그린다(배칭).
- 그래서 42에서 `setAge(age + 1)`을 세 번 불러도 43이 된다. 세 번 모두 같은 스냅숏 `age`를 읽기 때문이다.
- `setAge(a => a + 1)`을 세 번 부르면 React가 업데이터를 큐에 넣고 다음 렌더링에서 차례로 적용해 45가 된다.

## 주의
- set 직후 `console.log(count)`는 이전 값을 찍는다. 다음 state 값을 써야 하면 set 함수에 넘기기 전에 `const next = count + 1`처럼 변수에 저장해 둔다.
- 객체·배열을 직접 고친 뒤 같은 참조를 넘기면 `Object.is`로 같다고 보아 업데이트가 무시된다. `{ ...form }`처럼 새 객체로 바꿔 넣는다.
- 개발 모드 Strict Mode에서는 초기화 함수와 업데이터를 두 번 부른다. 함수가 순수하면 동작에 영향이 없고, 두 호출 중 한 결과는 버려진다.

## body-senior

state를 불변 스냅숏으로 다루는 설계 덕분에 React는 새 값과 현재 값을 `Object.is`로만 비교해 같으면 그 컴포넌트와 자식의 다시 그리기를 건너뛸 수 있다. 대신 객체와 배열은 직접 고치면 업데이트가 무시되므로, 언제나 새 객체로 바꿔 넣어야 한다.

현재 props·state로 계산할 수 있는 값은 state로 두지 않고 렌더링 중에 계산하며, 비싸면 `useMemo`를 쓴다. 하위 트리 전체를 초기화해야 하면 `<Form key={version} />`처럼 `key`를 바꿔 컴포넌트를 새로 만든다.

이전 렌더링 정보를 담으려 렌더링 중에 set을 부르는 패턴은 조건문 안에서, 현재 렌더링 중인 컴포넌트의 state에만 허용된다. 조건이 빠지면 무한히 다시 그리다 멈춘다. 문서는 이 패턴이 이해하기 어려워 보통 피하는 편이 낫지만 Effect 안에서 state를 갱신하는 것보다는 낫다고 설명한다. 렌더링 중 set을 부르면 React는 그 컴포넌트가 return한 직후, 자식을 그리기 전에 다시 렌더링하므로 자식이 두 번 렌더링되지 않는다.

## example

```jsx
// Adapted from react.dev (CC BY 4.0, https://react.dev/reference/react/useState)
import { useState } from 'react';

function createInitialTodos() {
  return [{ id: 1, text: '문서 읽기', done: false }];
}

export default function TodoApp() {
  const [todos, setTodos] = useState(createInitialTodos);
  const [text, setText] = useState('');
  const [count, setCount] = useState(0);

  function handleAdd() {
    const next = { id: Date.now(), text, done: false };
    setTodos([...todos, next]);
    setText('');
  }

  function handleToggle(id) {
    // 이렇게 쓰면 갱신 안 됨: todo.done = !todo.done; setTodos(todos)
    setTodos(todos.map((t) => (t.id === id ? { ...t, done: !t.done } : t)));
  }

  function handleTriple() {
    setCount((c) => c + 1);
    setCount((c) => c + 1);
    setCount((c) => c + 1);
  }

  return (
    <div>
      <input value={text} onChange={(e) => setText(e.target.value)} />
      <button onClick={handleAdd}>추가</button>
      <ul>
        {todos.map((t) => (
          <li key={t.id} onClick={() => handleToggle(t.id)}>
            {t.done ? '✔ ' : ''}{t.text}
          </li>
        ))}
      </ul>
      <button onClick={handleTriple}>+3 ({count})</button>
    </div>
  );
}
```

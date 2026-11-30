---
name: useState 상태
category: react
difficulty: BEGINNER
reference: https://react.dev/reference/react/useState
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

useState는 컴포넌트에게 메모장을 하나 주는 기능이에요. 메모장에 적힌 값을 바꾸면 React가 그 값으로 화면을 다시 그려 줘요.

## summary-junior

`useState(initialState)`는 현재 state와 set 함수를 돌려준다. set 함수는 다음 값이나 업데이터 함수를 받고, 다음 렌더링을 예약하며, 이벤트 핸들러 안의 여러 호출은 한 번에 묶어 처리된다.

## summary-senior

state를 읽기 전용 스냅숏으로 두고 교체만 허용해, React가 `Object.is` 비교만으로 다시 그릴지 정할 수 있게 했다. 대신 객체를 고칠 때마다 경로 위 객체를 모두 복사해야 한다.

## body-beginner

버튼을 누른 횟수나 입력창에 적은 글자처럼, 화면을 다시 그린 뒤에도 기억해야 하는 값이 있어요. 이런 값은 React에게 맡겨 두는 게 좋아요. 그 창구가 `useState`예요.

메모장에 비유하면, `useState(0)`은 "처음엔 0이라고 적어 둬"라는 뜻이고, 돌려받은 `setCount`는 메모장 값을 고치는 펜이에요. 펜으로 고치면 React가 새 값으로 화면을 다시 그려요.

Vue의 `ref`와 비슷한 역할이지만, 값을 직접 바꾸지 않고 꼭 set 함수로 바꾼다는 점이 달라요.

## 용어
- state: 컴포넌트가 렌더링 사이에 기억하는 값이에요.
- Hook: `use`로 시작하는 React 함수예요. 컴포넌트 맨 위에서 불러요.
- 렌더링: 컴포넌트 함수를 실행해 화면에 그릴 내용을 만드는 일이에요.

AI가 만든 React 코드에서 입력창, 토글, 카운터처럼 화면이 바뀌는 곳이면 거의 항상 보게 돼요.

## body-junior

## 핵심
- `useState(initialState)`는 두 값을 가진 배열을 돌려준다. 첫 렌더링의 state는 초기값과 같고, 이후 초기값 인자는 무시된다.
- 함수를 넘기면 초기화 함수로 보고 초기화 때 한 번만 부른다. `useState(createTodos())`처럼 호출 결과를 넘기면 매 렌더링마다 함수가 실행된다.
- set 함수는 반환값이 없고 식별자가 바뀌지 않아 Effect 의존성에서 빼도 된다.

## 순서
- set을 부르면 값이 즉시 바뀌지 않는다. React는 이벤트 핸들러가 모두 끝난 뒤 쌓인 업데이트를 한 번에 처리해 다시 그린다(배칭).
- 그래서 42에서 `setAge(age + 1)`을 세 번 불러도 43이 된다. 세 번 모두 같은 스냅숏 `age`를 읽기 때문이다.
- `setAge(a => a + 1)`을 세 번 부르면 React가 업데이터를 큐에 넣고 다음 렌더링에서 차례로 적용해 45가 된다.

## 주의
- set 직후 `console.log(count)`는 이전 값을 찍는다. 새 값이 필요하면 `const next = count + 1`처럼 변수에 먼저 담는다.
- 중첩 객체는 바뀌는 경로의 객체를 모두 복사한다. 배열은 전개·`map`·`filter`로 새 배열을 만든다.
- 개발 모드 Strict Mode에서는 초기화 함수와 업데이터를 두 번 부른다. 순수 함수라면 결과가 같다.

## body-senior

state를 불변 스냅숏으로 다루는 설계 덕분에 React는 새 값과 현재 값을 `Object.is`로만 비교해 같으면 그 컴포넌트와 자식의 다시 그리기를 건너뛸 수 있다. 대가는 갱신 비용이다. 중첩 객체는 경로마다 전개 복사를 해야 하고, 이것이 번거로우면 문서가 소개하는 Immer(`useImmer`)로 변경 문법을 쓰면서 불변 갱신을 얻을 수 있다.

state 자체를 줄이는 선택지도 있다. 현재 props·state로 계산할 수 있는 값은 state로 두지 않고 렌더링 중에 계산하며, 비싸면 `useMemo`를 쓴다. 하위 트리 전체를 초기화해야 하면 `<Form key={version} />`처럼 `key`를 바꿔 컴포넌트를 새로 만든다.

이전 렌더링 정보를 담으려 렌더링 중에 set을 부르는 패턴은 조건문 안에서, 현재 렌더링 중인 컴포넌트의 state에만 허용된다. 조건이 빠지면 무한히 다시 그리다 멈춘다. 문서는 이 패턴을 되도록 피하라고 하지만, Effect 안에서 state를 고치는 것보다는 낫다고 본다.

## example

```jsx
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

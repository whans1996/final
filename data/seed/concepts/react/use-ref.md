---
name: useRef (값 기억·DOM 접근)
category: react
difficulty: JUNIOR
reference: https://react.dev/reference/react/useRef
---

## summary

`useRef`는 렌더링에 필요하지 않은 값을 기억하는 React Hook이다. `current` 속성 하나를 가진 객체를 돌려주며, 값을 바꿔도 다시 렌더링하지 않아 interval ID 저장이나 DOM 노드 접근에 쓴다.

## body

## 핵심
- `const ref = useRef(initialValue)`는 `current`가 초기값인 객체를 돌려주고, 다음 렌더링부터는 같은 객체를 돌려준다. 초기값 인자는 첫 렌더링 뒤 무시된다.
- `ref.current`는 state와 달리 직접 바꿀 수 있다. 바꿔도 React는 컴포넌트를 다시 렌더링하지 않는다. ref는 평범한 JavaScript 객체라서 React가 바뀐 때를 알지 못하기 때문이다.
- `<input ref={inputRef} />`처럼 JSX에 넘기면 React가 DOM 노드를 만들어 화면에 넣은 뒤 `current`에 그 노드를 넣고, 노드가 화면에서 빠지면 `null`로 되돌린다.
- 화면에 보여 줄 값은 ref 대신 state에 둔다.

## 주의
- 렌더링 중에 `ref.current`를 읽거나 쓰지 않는다. 초기화만 예외이고, 그 밖에는 이벤트 핸들러나 Effect에서 읽고 쓴다.
- 직접 만든 컴포넌트는 기본적으로 안쪽 DOM 노드의 ref를 내보내지 않는다. React 19 기준으로는 `ref`를 props로 받아 안쪽 `<input ref={ref} />`에 넘긴다.
- `useRef(new VideoPlayer())`는 첫 렌더링에만 결과를 쓰지만 함수는 매 렌더링 호출된다. 비싼 객체라면 `null`로 시작해 `if (ref.current === null)`일 때만 만든다.

## summary-beginner

useRef는 컴포넌트가 들고 다니는 작은 주머니예요. 안에 넣은 값은 화면을 다시 그려도 남아 있지만, 값을 바꿔도 화면은 다시 그려지지 않아요.

## summary-junior

`useRef(initialValue)`는 `{ current }` 객체를 돌려주고 매 렌더링 같은 객체를 준다. `ref.current`를 바꿔도 다시 렌더링하지 않으며, JSX의 `ref` 속성에 넘기면 React가 DOM 노드를 채운다.

## summary-senior

ref는 다시 렌더링을 일으키지 않는 변경 가능한 값을 얻는 대신, React가 그 변화를 모른다. 그래서 렌더링 중에 읽고 쓰면 컴포넌트가 순수 함수라는 React의 기대가 깨진다.

## body-beginner

useRef를 컴포넌트 옆에 달린 주머니라고 생각해 보세요. 주머니 안의 쪽지(`ref.current`)는 언제든 꺼내 고쳐 쓸 수 있고, 컴포넌트가 다시 그려져도 사라지지 않아요. 대신 쪽지를 고쳐도 React는 눈치채지 못해서 화면은 그대로예요.

그래서 화면에 보여 줄 필요는 없지만 기억해 둘 값에 잘 맞아요. 예를 들어 스톱워치의 `setInterval`이 돌려준 번호를 넣어 두었다가 멈출 때 꺼내 쓸 수 있어요. 또 `<input ref={inputRef} />`처럼 연결하면 그 입력창 요소를 직접 잡아서 `inputRef.current.focus()`로 커서를 옮길 수 있어요.

화면에 숫자를 보여 줘야 한다면 ref가 아니라 state를 써야 해요. ref 값을 바꿔도 화면이 다시 그려지지 않으니까요.

## 용어
- ref: `current` 속성 하나를 가진 객체예요. 다시 그려져도 같은 객체가 유지돼요.
- 렌더링: React가 컴포넌트 함수를 실행해 화면에 그릴 내용을 계산하는 일이에요.
- DOM 노드: 브라우저 화면에 실제로 만들어진 `<input>` 같은 요소예요.
- interval ID: `setInterval`이 돌려주는 번호예요. `clearInterval`에 넘겨 멈출 때 써요.

입력창에 자동으로 커서를 두거나, 타이머를 멈추는 코드에서 보게 돼요.

## body-junior

## 순서
- 1단계: 컴포넌트 최상위에서 `const inputRef = useRef(null);`로 선언한다.
- 2단계: `<input ref={inputRef} />`로 연결한다. 첫 렌더링 중에는 아직 DOM 노드가 없으므로 `current`는 초기값 `null`이다.
- 3단계: React가 DOM 노드를 만들어 화면에 넣은 뒤 `current`를 그 노드로 채운다. 그래서 `inputRef.current.focus()`는 이벤트 핸들러나 Effect에서 부른다.
- 노드가 화면에서 빠지면 React가 `current`를 다시 `null`로 바꾼다.

## 핵심
- ref를 쓰면 일반 변수와 달리 다시 렌더링해도 값이 유지되고, state와 달리 바꿔도 다시 렌더링하지 않으며, 컴포넌트 밖 변수와 달리 컴포넌트 복사본마다 따로 저장된다.
- `intervalRef.current = setInterval(...)`로 저장하고 `clearInterval(intervalRef.current)`로 멈춘다.
- 클릭 수처럼 이벤트 핸들러 안에서만 읽고 쓰는 값은 ref에 둬도 된다.

## 주의
- JSX에 `{ref.current}`를 그리면 클릭해도 숫자가 바뀌지 않는다. 렌더링에 쓰는 정보는 state로 옮긴다.
- 자기 컴포넌트 `<MyInput ref={inputRef} />`에 ref를 넘기면 `TypeError: Cannot read properties of null`이 날 수 있다. React 19 문서 기준 해법은 `MyInput`이 `ref`를 props로 받아 안쪽 `<input>`에 넘기는 것이다. React 18 이하 코드에서는 같은 목적으로 `forwardRef`로 감싼 형태를 보게 된다.
- Strict Mode 개발 환경에서는 컴포넌트 함수를 두 번 불러 ref 객체도 두 번 만들고 하나는 버린다. 컴포넌트가 순수하면 동작에 영향이 없다.

## body-senior

ref는 다시 렌더링을 일으키지 않는 변경 가능한 저장소다. 대신 React는 `current`가 언제 바뀌었는지 알지 못한다. 그래서 문서는 렌더링 중 `ref.current` 읽기·쓰기를 금지한다. React는 컴포넌트 본문이 순수 함수처럼 동작하기를, 즉 props·state·context가 같으면 같은 JSX를 돌려주고 호출 순서와 인자가 다른 호출 결과에 영향을 주지 않기를 기대하는데 렌더링 중 ref 접근이 이를 깨기 때문이다.

규칙을 어겨도 당장은 동작할 수 있다. 문서는 React에 새로 추가되는 기능 대부분이 이 기대에 기댈 것이라고 경고한다. 렌더링 중 무언가를 읽거나 써야 한다면 ref 대신 state를 쓴다.

예외는 초기화다. `if (playerRef.current === null) { playerRef.current = new VideoPlayer(); }`는 결과가 항상 같고 초기화 때만 실행되어 예측할 수 있으므로 허용된다. `useRef(new VideoPlayer())`처럼 매 렌더링 비싼 객체를 만드는 낭비를 이렇게 피한다. 타입 검사기에서 매번 null 검사를 피하고 싶으면 `getPlayer()` 같은 함수 안에서 처음 한 번만 만들어 반환하는 패턴도 문서에 있다.

## example

```jsx
// Adapted from https://react.dev/reference/react/useRef (CC BY 4.0)
import { useRef, useState } from 'react';

// React 19 문법: ref를 일반 prop처럼 받아 안쪽 <input>에 넘긴다
function MyInput({ value, onChange, ref }) {
  return <input value={value} onChange={onChange} ref={ref} />;
}

export default function Stopwatch() {
  const [startTime, setStartTime] = useState(null);
  const [now, setNow] = useState(null);
  const [memo, setMemo] = useState('');
  const intervalRef = useRef(null); // 화면에 안 보이는 값: interval ID
  const inputRef = useRef(null); // DOM 노드: 화면에 들어간 뒤 React가 채운다

  function handleStart() {
    setStartTime(Date.now());
    setNow(Date.now());
    clearInterval(intervalRef.current);
    intervalRef.current = setInterval(() => {
      setNow(Date.now());
    }, 10);
  }

  function handleStop() {
    // 이벤트 핸들러에서는 ref를 읽고 써도 된다
    clearInterval(intervalRef.current);
    inputRef.current.focus();
  }

  let secondsPassed = 0;
  if (startTime != null && now != null) {
    secondsPassed = (now - startTime) / 1000;
  }

  return (
    <>
      {/* 화면에 보이는 시간은 state로 계산한다. {intervalRef.current}를 그리지 않는다 */}
      <h1>지난 시간: {secondsPassed.toFixed(3)}초</h1>
      <button onClick={handleStart}>시작</button>
      <button onClick={handleStop}>멈추고 메모하기</button>
      <MyInput value={memo} onChange={(e) => setMemo(e.target.value)} ref={inputRef} />
    </>
  );
}
```

---
name: useReducer 상태 관리
category: react
difficulty: JUNIOR
reference: https://react.dev/reference/react/useReducer
prereq: useState 상태
---

## summary

`useReducer`는 컴포넌트에 reducer를 더하는 React Hook이다. state를 바꾸는 로직을 이벤트 핸들러에서 컴포넌트 밖의 함수 하나로 옮기고, `dispatch(action)`으로 무슨 일이 일어났는지만 알린다.

## body

## 핵심
- `const [state, dispatch] = useReducer(reducer, initialArg, init?)`는 현재 state와 `dispatch` 함수를 돌려준다.
- `reducer(state, action)`은 순수해야 하고, 현재 state와 action을 받아 다음 state를 반환한다.
- action은 어떤 값이든 되지만, 보통 `{ type: 'added_todo', text }`처럼 `type`으로 무엇이 일어났는지 표시하고 reducer에 필요한 최소 정보만 담는다.
- `useState`와 매우 비슷하지만 업데이트 로직을 한 함수로 모을 수 있다.

## 주의
- reducer에서 state를 직접 고치지 않는다. `state.age = 43; return state;` 대신 `return { ...state, age: state.age + 1 };`처럼 언제나 새 객체를 반환한다.
- 새 객체를 만들 때 다른 필드를 빠뜨리면 그 필드가 `undefined`가 된다. `...state`로 기존 필드를 복사한다.
- `case`에서 `return`을 빠뜨리거나 action type이 어느 `case`와도 맞지 않으면 state 전체가 `undefined`가 될 수 있다. `switch` 밖에서 `throw Error('Unknown action: ' + action.type)`으로 알아차린다.

## summary-beginner

useReducer는 "무엇을 했는지" 적힌 주문서를 받아 다음 상태를 계산해 주는 계산 담당자를 컴포넌트에 붙이는 Hook이에요. 상태를 바꾸는 규칙을 한곳에 모아 둘 수 있어요.

## summary-junior

`useReducer(reducer, initialArg, init?)`는 `[state, dispatch]`를 돌려준다. `dispatch({ type })`를 부르면 React가 `reducer(state, action)`의 반환값을 다음 state로 저장하고 다시 렌더링한다.

## summary-senior

업데이트 로직을 이벤트 핸들러에서 떼어 순수한 reducer 하나로 모은 설계다. 무슨 일이 일어났는지와 state가 어떻게 바뀌는지를 나눠 얻는 대신, action과 `switch`를 따로 써야 하고 state는 언제나 새 객체로 바꿔야 한다.

## body-beginner

식당을 떠올려 보세요. 손님(이벤트 핸들러)은 주방에 "김밥 하나 추가" 같은 주문서만 건네고, 주방장(reducer)이 정해진 규칙대로 음식을 만들어요. 손님이 직접 주방에 들어가 요리하지 않으니 규칙이 한곳에 모여 있어요.

useReducer도 같아요. 버튼을 누르면 `dispatch({ type: 'added_todo' })`처럼 "무엇을 했는지"만 알려요. 그러면 React가 reducer 함수에 지금 상태와 그 주문서를 넘기고, reducer가 다음 상태를 계산해 돌려줘요. React는 그 값으로 화면을 다시 그려요.

`useState`와 하는 일은 매우 비슷해요. 상태를 바꾸는 방법이 여러 가지로 늘어나서 이벤트 핸들러마다 흩어지기 시작하면 useReducer로 한곳에 모아 볼 만해요.

## 용어
- reducer: 지금 상태와 action을 받아 다음 상태를 돌려주는 함수예요.
- action: 사용자가 한 일을 설명하는 값이에요. 보통 `type`이 들어 있는 객체예요.
- dispatch: action을 React에 보내는 함수예요.
- 순수 함수: 같은 입력이면 언제나 같은 결과를 내고, 바깥 값을 바꾸지 않는 함수예요.
- Hook: `use`로 시작하는, 컴포넌트에 기능을 붙이는 React 함수예요.
- 이벤트 핸들러: 클릭 같은 일이 생겼을 때 실행되는 함수예요.

할 일 목록, 장바구니, 여러 칸짜리 입력 폼처럼 상태가 바뀌는 경우가 많은 화면에서 보게 돼요.

## body-junior

## 순서
- 1단계: 컴포넌트 최상위에서 `useReducer(reducer, initialArg)`를 부른다. 초기 state는 `initialArg`이고, 세 번째 인자 `init`를 주면 `init(initialArg)`의 결과가 된다.
- 2단계: 이벤트 핸들러에서 `dispatch({ type: 'changed_draft', nextDraft })`처럼 action 하나만 넘긴다. `dispatch`는 반환값이 없다.
- 3단계: React가 현재 state와 action을 reducer에 넘기고, 반환값을 다음 state로 저장한 뒤 그 state로 다시 렌더링한다.
- 그래서 `dispatch` 직후에 `state`를 읽으면 여전히 이전 값이다. 다음 값이 필요하면 `reducer(state, action)`을 직접 불러 계산한다.

## 핵심
- `useReducer(reducer, createInitialState(username))`는 매 렌더링 함수를 호출한다. `useReducer(reducer, username, createInitialState)`처럼 초기화 함수를 세 번째 인자로 넘기면 초기화 때만 부른다.
- 새 state가 현재 state와 `Object.is`로 같으면 React는 그 컴포넌트와 자식의 다시 렌더링을 건너뛴다.
- `dispatch`는 식별자가 안정적이라 Effect 의존성에서 빠져 있는 경우가 있다. 넣어도 Effect가 다시 실행되지는 않는다.

## 주의
- 렌더링 중에 조건 없이 dispatch하면 "Too many re-renders" 오류가 난다. 이벤트 핸들러 자리에 `onClick={handleClick()}`처럼 호출 결과를 넘기지 말고 `onClick={handleClick}`처럼 함수를 넘긴다.
- Strict Mode 개발 환경에서는 reducer와 초기화 함수를 두 번 부르고 한 결과를 버린다. 배열에 `push`하는 reducer라면 항목이 두 번 들어가 실수가 드러난다.

## body-senior

`useReducer`는 state 업데이트 로직을 이벤트 핸들러에서 꺼내 컴포넌트 밖의 함수 하나로 옮긴다. action은 사용자가 한 상호작용 하나를 설명하고, 데이터가 여러 군데 바뀌더라도 action은 하나다. action type 이름은 그 컴포넌트 안에서만 쓰인다.

이 분리를 위해 reducer는 순수해야 한다. 순수해야 하는 것은 컴포넌트·초기화 함수·reducer뿐이고, 이벤트 핸들러는 순수할 필요가 없어 React가 두 번 부르지 않는다.

state를 직접 바꾸지 못하는 것이 대가다. 객체와 배열을 고칠 때마다 새로 만들어야 하므로 코드가 길어진다. 변경 없이 갱신하는 코드가 번거롭다면 문서는 Immer 같은 라이브러리로 줄이는 방법을 예제로 보여 준다.

`useState`와 비교하면 두 Hook은 매우 비슷하다. 업데이트 로직을 한곳에서 읽고 싶을 때 `useReducer`를 고르는 편이 좋다. 자세한 비교는 문서의 "choosing between useState and useReducer" 글이 다룬다.

## example

```jsx
// Adapted from https://react.dev/reference/react/useReducer (CC BY 4.0)
import { useReducer } from 'react';

function createInitialState(username) {
  return { draft: '', nextId: 1, todos: [{ id: 0, text: username + '의 첫 할 일' }] };
}

function reducer(state, action) {
  switch (action.type) {
    case 'changed_draft': {
      return { ...state, draft: action.nextDraft };
    }
    case 'added_todo': {
      // 이렇게 쓰면 안 됨: state.todos.push(...); return state;
      return {
        draft: '',
        nextId: state.nextId + 1,
        todos: [...state.todos, { id: state.nextId, text: state.draft }],
      };
    }
    case 'removed_todo': {
      return { ...state, todos: state.todos.filter((t) => t.id !== action.id) };
    }
  }
  throw Error('Unknown action: ' + action.type);
}

export default function TodoList({ username }) {
  // 초기화 함수는 세 번째 인자로 넘겨 첫 렌더링에만 부른다
  const [state, dispatch] = useReducer(reducer, username, createInitialState);

  function handleAdd() {
    dispatch({ type: 'added_todo' });
    // 여기서 state.todos는 아직 이전 값이다
  }

  return (
    <>
      <input
        value={state.draft}
        onChange={(e) => dispatch({ type: 'changed_draft', nextDraft: e.target.value })}
      />
      <button onClick={handleAdd}>추가</button>
      <ul>
        {state.todos.map((t) => (
          <li key={t.id}>
            {t.text}
            <button onClick={() => dispatch({ type: 'removed_todo', id: t.id })}>삭제</button>
          </li>
        ))}
      </ul>
    </>
  );
}
```

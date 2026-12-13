---
name: 이벤트 처리와 제어 입력
category: react
difficulty: BEGINNER
reference: https://react.dev/reference/react-dom/components/input
prereq: useState 상태, 폼과 입력 요소 (form·label·input)
---

## summary

제어 입력은 `<input>`의 값을 state가 정하고 `onChange`에서 그 state를 고치는 방식이다. 입력값을 화면 어디서나 쓰고 검증하기 쉬워지며, 폼 제출은 `onSubmit`에서 처리한다.

## body

## 핵심
- 텍스트 입력은 `value={text}`와 `onChange={e => setText(e.target.value)}`를 짝으로 쓴다.
- 체크박스·라디오는 `checked`와 `e.target.checked`를 쓴다. `value`가 아니다.
- 초기값만 주고 브라우저에 맡기려면(비제어 입력) `defaultValue`·`defaultChecked`를 쓴다.
- `<form onSubmit>`에서 `e.preventDefault()`로 새로고침을 막고, `new FormData(e.target)`로 `name`별 값을 읽을 수 있다.

## 주의
- `value`만 주고 `onChange`를 빼면 입력이 읽기 전용이 되어 글자를 칠 수 없다. 콘솔에도 경고가 뜬다. 의도한 것이면 `readOnly`를 붙인다.
- API 응답처럼 처음에 `null`·`undefined`일 수 있는 값을 `value`에 넣지 않는다. 비제어에서 제어로 바뀐다는 경고가 난다. `useState('')`로 시작하거나 `value={v ?? ''}`로 넘긴다.
- `onChange`에서 `toUpperCase()`로 바꾸거나 `setTimeout`으로 늦게 갱신하면 커서가 맨 앞으로 튄다. `e.target.value`를 그대로 동기적으로 넣는다.
- 컴포넌트 함수 안에 다른 컴포넌트를 정의하면 입력이 매번 새로 만들어져 커서가 튄다.

## summary-beginner

입력창의 글자를 React state가 붙잡고 있는 방식을 제어 입력이라고 해요. 사용자가 한 글자 칠 때마다 `onChange`가 state를 고치고, 화면은 그 state를 그대로 보여 줘요.

## summary-junior

`value`(또는 `checked`)로 state를 넘기고 `onChange`에서 `e.target.value`(또는 `e.target.checked`)로 동기 갱신한다. 비제어 입력은 `defaultValue`를 쓰고, 한 입력이 두 방식을 오가면 안 된다.

## summary-senior

제어 입력은 입력값의 주인을 state 하나로 모아 검증과 표시를 일관되게 한다. 대신 키를 누를 때마다 다시 렌더링되므로, 큰 트리 아래에 두면 타이핑이 느려질 수 있다.

## body-beginner

입력창을 받아쓰기에 비유해 볼게요. 사용자가 글자를 치면 React가 그 글자를 공책(state)에 받아 적고, 입력창은 공책에 적힌 내용만 보여 줘요. 공책에 안 적으면 입력창도 바뀌지 않아요. 그래서 `value`만 주고 받아 적는 `onChange`를 빼면 글자가 안 쳐져요.

이렇게 state가 입력값을 정하는 입력을 제어 입력이라고 해요. 반대로 처음 값만 정해 주고 이후는 브라우저에 맡기는 입력은 비제어 입력이에요.

Vue의 `v-model`이 하던 일을 React에서는 `value`와 `onChange` 두 개로 직접 연결한다고 보면 돼요.

## 용어
- 이벤트 핸들러: 클릭이나 입력 같은 사용자 행동이 일어날 때 실행되는 함수예요. `onChange`, `onSubmit`처럼 `on`으로 시작해요.
- `e.target.value`: 이벤트가 일어난 입력창에 지금 들어 있는 글자예요.
- 제어 입력: `value`를 state로 넘겨, React가 값을 정하는 입력창이에요.

로그인 폼, 검색창, 글쓰기 화면처럼 사용자가 무언가를 입력하는 곳이면 AI가 만든 코드에서 거의 항상 보게 돼요.

## body-junior

## 핵심
- 문자열 `value`를 받은 텍스트 입력, 불리언 `checked`를 받은 체크박스는 제어 입력으로 취급된다. React는 입력이 항상 그 값을 보여 주도록 강제한다.
- `onChange`는 키 입력마다 바로 실행되며 브라우저의 `input` 이벤트처럼 동작한다. React에서는 `onInput`보다 `onChange`가 관용적이다.
- 폼의 `<button>`은 `type`이 없으면 제출 버튼이 된다. 제출하지 않을 버튼은 `type="button"`을 단다.

## 순서
- 키 입력 → `onChange(e)` → `setText(e.target.value)` → 다시 렌더링 → 입력이 새 `value`를 표시한다.
- 갱신은 핸들러 안에서 동기적으로 해야 한다. state를 고치지 않으면 React가 키 입력마다 입력을 원래 `value`로 되돌리고, 늦게 고치면 커서가 맨 앞으로 튄다.
- 제출은 `onSubmit` → `e.preventDefault()`(기본은 현재 URL로 보내고 새로고침) → state나 `FormData`로 값 사용 순이다.

## 주의
- 한 입력이 생명주기 동안 제어와 비제어를 오가면 안 된다. `value`는 처음부터 끝까지 문자열이어야 한다.
- `type="number"`라도 state는 문자열로 받고, 계산할 때 `Number(age)`로 바꾼다.
- 입력마다 key가 바뀌거나 렌더링마다 state가 초기화되면 입력이 다시 마운트되어 커서가 튄다.

## body-senior

제어 입력과 비제어 입력은 값의 주인이 누구냐의 선택이다. 제어 입력은 state가 주인이라 즉시 검증·다른 화면 반영이 쉽다. 비제어 입력은 브라우저가 주인이라 `defaultValue`로 시작해 제출 시점에 `FormData`로 한꺼번에 읽는다. 각 입력에 `name`을 주면 그것이 폼 데이터의 키가 되고, `Object.fromEntries(formData.entries())`로 평범한 객체로 바꾸거나 `fetch` 본문으로 바로 보낼 수 있다.

제어 입력의 대가는 렌더링 빈도다. 키 입력마다 state가 바뀌므로 그 state를 가진 컴포넌트가 큰 트리를 다시 그리면 타이핑이 느려진다. 문서가 권하는 첫 대안은 state를 입력과 관련된 작은 컴포넌트로 내리는 것이다. 바깥 화면이 입력값에 의존해 다시 그리기를 피할 수 없다면 `useDeferredValue`로 입력 반응성을 지킨다.

또 하나의 위험은 값 형태가 흔들리는 것이다. 처음 `undefined`였다가 문자열이 되면 React가 제어 여부를 판단할 수 없어 경고한다. 서버 데이터를 기다리는 폼은 빈 문자열을 기본값으로 둔다.

## example

```jsx
import { useState } from 'react';

export default function SignupForm() {
  const [name, setName] = useState('');
  const [agree, setAgree] = useState(false);
  const [age, setAge] = useState('20');

  function handleSubmit(e) {
    e.preventDefault();
    const data = Object.fromEntries(new FormData(e.target).entries());
    console.log(data, Number(age) + 1);
  }

  return (
    <form onSubmit={handleSubmit}>
      <label>
        이름
        <input name="name" value={name} onChange={(e) => setName(e.target.value)} />
      </label>
      <label>
        나이
        <input name="age" type="number" value={age} onChange={(e) => setAge(e.target.value)} />
      </label>
      <label>
        <input
          type="checkbox"
          name="agree"
          checked={agree}
          onChange={(e) => setAgree(e.target.checked)}
        />
        약관 동의
      </label>
      <input name="memo" defaultValue="비제어 입력" />
      <button type="button" onClick={() => setName('')}>지우기</button>
      <button type="submit" disabled={!agree}>가입</button>
    </form>
  );
}
```

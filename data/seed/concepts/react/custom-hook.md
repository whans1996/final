---
name: 커스텀 훅과 Hook 규칙
category: react
difficulty: JUNIOR
reference: https://react.dev/learn/reusing-logic-with-custom-hooks
prereq: useState 상태, useEffect와 정리 함수
---

## summary

커스텀 훅은 이름이 `use`로 시작하고 안에서 다른 Hook을 부르는 함수로, 여러 컴포넌트가 쓰는 상태 로직을 재사용하게 한다. 공유되는 것은 로직이지 state 자체가 아니다.

## body

## 핵심
- 이름은 `use` 다음에 대문자로 짓는다(`useOnlineStatus`). React 린트는 이 이름을 보고 Hook 호출 규칙을 검사한다.
- Hook과 컴포넌트만 다른 Hook을 부를 수 있다. Hook을 하나도 부르지 않는 함수는 `use`를 붙이지 않고 일반 함수(`getSorted`)로 둔다.
- 같은 커스텀 훅을 두 컴포넌트에서 부르면 각자 독립된 state와 Effect를 갖는다.
- 커스텀 훅 코드는 호출한 컴포넌트가 다시 렌더링될 때마다 다시 실행되므로 항상 최신 props·state를 받는다.

## 주의
- 중복된 코드마다 훅을 만들지 않는다. `useState` 하나를 감싸는 정도의 훅은 대개 불필요하다.
- `useMount`, `useEffectOnce` 같은 생명주기 래퍼 훅을 만들지 않는다. 의존성 변화를 무시하게 되고, 린트는 직접 쓴 `useEffect`만 검사하므로 잡지 못한다.
- 커스텀 훅도 컴포넌트처럼 순수해야 한다. 컴포넌트 본문의 일부로 보고 쓴다.
- 훅에 콜백을 받아 Effect 의존성에 그대로 넣으면 렌더링마다 Effect가 다시 연결된다.

## summary-beginner

커스텀 훅은 여러 컴포넌트에서 똑같이 쓰는 동작을 하나로 묶어 둔 "나만의 Hook"이에요. 이름을 `use`로 시작하게 지어서 React와 도구가 Hook임을 알아보게 해요.

## summary-junior

커스텀 훅은 `useState`·`useEffect` 같은 Hook을 부르는 `useXxx` 함수다. 반환값은 불리언이나 객체 등 무엇이든 되고, 호출할 때마다 state와 Effect가 독립적으로 생긴다.

## summary-senior

커스텀 훅은 Effect 같은 구현 세부를 숨기고 컴포넌트가 의도만 드러내게 한다. 대신 생명주기를 흉내 내는 훅은 린터가 의존성을 검사하지 못하게 해 더 큰 문제를 만든다.

## body-beginner

요리에 비유하면 커스텀 훅은 자주 쓰는 소스 레시피예요. 여러 요리(컴포넌트)에서 같은 소스를 쓴다면 레시피를 한 번 적어 두고 필요할 때마다 그대로 만들면 되죠. 다만 레시피를 공유할 뿐 소스 냄비를 같이 쓰는 건 아니에요. 각 요리가 자기 냄비에 소스를 따로 만들어요.

React에서도 같아요. 두 컴포넌트가 `useOnlineStatus()`를 부르면 같은 계산 방법을 쓰지만, 각자 자기 state를 따로 가져요.

Vue의 컴포저블(`useXxx` 함수)과 거의 같은 생각이라 Vue를 배웠다면 금방 익숙해질 거예요.

## 용어
- Hook: `useState`, `useEffect`처럼 `use`로 시작하는 React 함수예요.
- 커스텀 훅: 내가 직접 만든, 안에서 다른 Hook을 부르는 `use` 함수예요.
- 린트: 코드 규칙을 자동으로 검사해 주는 도구예요. React용 린트는 Hook 이름 규칙도 확인해요.

AI가 만든 코드에서 `hooks/` 폴더나 `useFetch`, `useAuth` 같은 이름을 보면 커스텀 훅이에요.

## body-junior

## 핵심
- 커스텀 훅은 원하는 값을 돌려준다. `useOnlineStatus()`는 불리언을, `useFormInput('Mary')`는 `{ value, onChange }` 같은 props 객체를 돌려줄 수 있다.
- 한 훅의 반환값을 다른 훅의 입력으로 넘길 수 있다. 렌더링마다 최신 값이 넘어가므로 안쪽 Effect는 입력이 바뀔 때 다시 동기화한다.
- state를 실제로 공유하려면 커스텀 훅이 아니라 state를 부모로 끌어올려 props로 내려야 한다.

## 순서
- 컴포넌트가 렌더링 → 컴포넌트 본문이 위에서부터 실행 → 커스텀 훅 본문도 그 자리에서 실행 → 안의 `useState`·`useEffect`가 그 컴포넌트에 속하게 된다.
- 그래서 이름 규칙이 중요하다. `getColor()`는 state를 가질 수 없다고 읽히지만 `useOnlineStatus()`는 안에 state나 Effect가 있을 수 있다고 읽힌다.
- 나중에 Hook 호출이 들어갈 함수에 `use`를 붙여 두면, 그 순간부터 조건문 안에서 부를 수 없다는 점도 같이 지켜진다.

## 주의
- 훅이 받은 이벤트 콜백을 Effect 의존성에 넣으면 매번 재연결된다. `useEffectEvent`로 감싸면 의존성에서 빠지고 `roomId` 같은 진짜 의존성이 바뀔 때만 다시 실행된다.
- 거의 같은 데이터 요청 Effect 두 개는 `useData(url)` 하나로 정리할 수 있지만, 서로 다른 것을 동기화한다면 Effect를 따로 두는 것이 맞다.

## body-senior

커스텀 훅의 설계 의도는 컴포넌트가 "어떻게"가 아니라 "무엇을"을 말하게 하는 것이다. 브라우저 이벤트 구독 같은 구현은 훅 안에 숨기고, 컴포넌트는 `useOnlineStatus()`처럼 의도만 남긴다. 이 경계는 업그레이드에도 유리하다. 같은 훅을 `useState`+`useEffect` 대신 `useSyncExternalStore`로 바꿔 서버·클라이언트 초기값 같은 경계 상황을 처리해도 호출하는 컴포넌트는 고칠 필요가 없었다.

포기하지 말아야 할 것은 구체성이다. 좋은 훅은 `useData(url)`, `useChatRoom(options)`, `useMediaQuery(query)`처럼 고수준의 구체적 용도에 맞춰 이름 짓고 할 수 있는 일을 제한한다. 지나치게 추상적인 API는 해결하는 것보다 많은 문제를 만든다. `useMount`처럼 `useEffect` 자체를 감싸는 생명주기 훅은 React의 패러다임에 맞지 않고, 의존성 변화를 무시해도 린트가 잡지 못한다.

Effect를 쓸 때마다 훅으로 감쌀지 검토하는 습관도 권장된다. Effect는 외부 시스템과의 동기화를 위한 탈출구라, 감싸 두면 데이터 흐름이 명시되고 다른 사람이 불필요한 의존성을 더하는 것을 막는다.

## example

```jsx
// Adapted from react.dev (CC BY 4.0, https://react.dev/learn/reusing-logic-with-custom-hooks)
import { useEffect, useState } from 'react';

function useOnlineStatus() {
  const [isOnline, setIsOnline] = useState(true);
  useEffect(() => {
    function handleOnline() {
      setIsOnline(true);
    }
    function handleOffline() {
      setIsOnline(false);
    }
    window.addEventListener('online', handleOnline);
    window.addEventListener('offline', handleOffline);
    return () => {
      window.removeEventListener('online', handleOnline);
      window.removeEventListener('offline', handleOffline);
    };
  }, []);
  return isOnline;
}

function useFormInput(initialValue) {
  const [value, setValue] = useState(initialValue);
  return { value, onChange: (e) => setValue(e.target.value) };
}

// Hook을 부르지 않으므로 use를 붙이지 않는다
function getInitials(first, last) {
  return first.charAt(0) + last.charAt(0);
}

export default function ProfileForm() {
  const isOnline = useOnlineStatus();
  const firstName = useFormInput('Mary'); // 두 호출은 state가 각각 따로다
  const lastName = useFormInput('Poppins');

  return (
    <form>
      <input {...firstName} />
      <input {...lastName} />
      <p>{getInitials(firstName.value, lastName.value)}</p>
      <button disabled={!isOnline}>{isOnline ? '저장' : '연결 끊김'}</button>
    </form>
  );
}
```

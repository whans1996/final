---
name: useEffect와 정리 함수
category: react
difficulty: JUNIOR
reference: https://react.dev/reference/react/useEffect
prereq: useState 상태
---

## summary

`useEffect`는 컴포넌트를 타이머·네트워크 연결·브라우저 이벤트 같은 React 밖의 외부 시스템과 동기화하는 Hook이다. setup 함수가 돌려준 정리(cleanup) 함수로 연결을 끊는다.

## body

## 핵심
- `useEffect(setup, dependencies?)`의 setup은 마운트 때 실행되고, 의존성이 바뀐 커밋마다 이전 값으로 cleanup → 새 값으로 setup 순으로 다시 실행되며, 언마운트 때 cleanup이 한 번 더 실행된다.
- 의존성 배열 `[a, b]`는 처음과 값이 바뀐 뒤에만, `[]`는 처음에만, 배열이 없으면 매 커밋 뒤에 실행된다. 비교는 `Object.is`다.
- Effect 안에서 읽는 props·state·컴포넌트 본문의 변수와 함수는 모두 의존성에 넣어야 한다. 의존성은 고르는 것이 아니다.
- 개발 모드 Strict Mode에서는 첫 setup 전에 setup+cleanup을 한 번 더 실행한다. cleanup이 setup을 정확히 되돌리면 차이가 없다.

## 주의
- 외부 시스템과 동기화하는 일이 아니면 Effect가 필요 없을 가능성이 크다. props로 계산할 수 있는 값을 Effect에서 state로 옮기는 코드가 그런 예다.
- `react-hooks/exhaustive-deps` 린트 경고를 주석으로 끄지 않는다. React가 틀린 의존성으로 동작하게 된다.
- Effect에서 state를 바꾸고 그 state가 다시 의존성이면 무한 루프가 된다. `setCount(c => c + 1)` 같은 업데이터로 의존성을 없앤다.
- 데이터를 가져올 때는 cleanup에서 `ignore = true`로 바꿔 늦게 도착한 응답을 버린다. 응답 순서는 보장되지 않는다.

## summary-beginner

useEffect는 화면이 그려진 뒤 바깥 세상과 연결하는 일을 맡기는 곳이에요. 연결했으면 끊는 방법(정리 함수)도 함께 적어 두면, React가 알맞은 때에 끊어 줘요.

## summary-junior

`useEffect(setup, deps)`는 커밋 뒤 setup을 실행하고, deps 중 하나라도 `Object.is`로 달라지면 이전 cleanup을 먼저 부른 뒤 setup을 다시 부른다. 언마운트 때도 cleanup을 부른다.

## summary-senior

Effect를 생명주기가 아닌 "외부 시스템과의 동기화" 단위로 정의해, 의존성 변화마다 끊고 다시 잇는 대칭 구조를 강제한다. 대신 의존성을 마음대로 고를 수 없고 불필요한 Effect가 성능 문제의 원인이 되기 쉽다.

## body-beginner

방에 들어가면 불을 켜고, 나갈 때는 끄는 것과 비슷해요. 컴포넌트가 화면에 나타나면 채팅 서버에 연결하고, 사라지면 연결을 끊어야 하죠. `useEffect` 안에 "켜는 일"을 쓰고, 그 함수가 돌려주는 함수에 "끄는 일"을 쓰면 돼요.

두 번째 인자인 배열에는 Effect가 쓰는 값을 적어요. 그 값이 바뀌면 React가 먼저 불을 끄고 새 값으로 다시 켜 줘요. 채팅방 번호가 바뀌면 이전 방 연결을 끊고 새 방에 연결하는 식이에요.

Vue를 배웠다면 `onMounted`·`onUnmounted`와 `watch`를 합친 것처럼 보일 수 있어요. "언제 실행할까"보다 "무엇과 맞춰 둘까"로 생각하면 더 이해하기 쉬워요.

## 용어
- Effect: 렌더링과 별개로, 타이머·네트워크·브라우저 이벤트처럼 React 밖의 것과 맞추는 코드예요.
- 정리 함수(cleanup): setup이 한 일을 되돌리는 함수예요. 연결을 끊거나 타이머를 지워요.
- 의존성 배열: Effect가 읽는 값의 목록이에요. 이 값이 바뀌면 Effect가 다시 실행돼요.

AI가 만든 코드에서 데이터를 불러오거나 `window`에 이벤트를 다는 곳에서 보게 돼요.

## body-junior

## 순서
- 마운트: setup 실행.
- 다시 렌더링 후 의존성이 바뀐 커밋: 이전 렌더의 cleanup → 새 렌더의 setup.
- 언마운트: 마지막 cleanup.
- cleanup이 먼저 도는 이유는 이전 값으로 맺은 연결(예: 이전 `roomId`)을 끊어야 새 값으로 다시 맺을 수 있기 때문이다.

## 핵심
- 의존성 배열은 항목 수가 고정되어야 하고 `[roomId, serverUrl]`처럼 인라인으로 쓴다.
- 렌더링 중에 만든 객체·함수는 매번 새 값이라 의존성에 넣으면 매 커밋마다 Effect가 다시 돈다. 그 객체를 Effect 안에서 만들어 원시값만 의존성에 남긴다.
- set 함수는 식별자가 안정적이라 의존성에서 빼도 된다.
- 상호작용이 아닌 Effect는 보통 브라우저가 그린 뒤 실행된다. 화면 깜빡임을 막아야 하면 `useLayoutEffect`를 쓴다.

## 주의
- `async` 함수를 쓰더라도 경쟁 상태를 막는 cleanup이 필요하다. `let ignore = false`를 두고 cleanup에서 `ignore = true`로 바꾼 뒤, 응답을 받으면 `ignore`를 확인한다.
- Effect는 클라이언트에서만 실행되고 서버 렌더링 중에는 실행되지 않는다.
- setup 없이 cleanup만 있는 코드는 문제 신호다.

## body-senior

`useEffect`의 설계 의도는 Effect를 "외부 시스템과의 동기화"로 좁히는 것이다. 마운트·업데이트를 따로 다루지 않고, 의존성이 바뀔 때마다 끊고 다시 잇게 만들어 cleanup과 setup의 대칭을 강제한다. 개발 모드의 추가 setup+cleanup 사이클은 이 대칭이 깨진 코드를 드러내기 위한 장치다.

포기한 것은 자유로운 의존성 선택이다. 읽는 반응형 값은 모두 의존성이 되며, 빼려면 값이 반응형이 아님을 보여야 한다(컴포넌트 밖으로 옮기기, Effect 안에서 만들기, 업데이터 함수). 최신 값을 읽되 다시 실행하고 싶지 않으면 `useEffectEvent`로 Effect 이벤트를 분리한다.

데이터 가져오기는 대안을 먼저 본다. Effect로 가져오면 서버 렌더링이 안 되고, 네트워크 폭포와 캐시 부재, 보일러플레이트가 따른다. 문서는 프레임워크의 데이터 로딩이나 TanStack Query·useSWR·React Router 같은 클라이언트 캐시를 권한다.

반복되는 Effect는 `useChatRoom`처럼 커스텀 Hook으로 감싸 의도를 드러낸다. `useMemo`·`useCallback`으로 의존성을 고정하는 것은 마지막 수단이다.

## example

```jsx
// Adapted from react.dev (CC BY 4.0, https://react.dev/reference/react/useEffect)
import { useEffect, useState } from 'react';

function fetchBio(person) {
  return new Promise((resolve) => {
    setTimeout(() => resolve(person + '의 소개'), 300);
  });
}

export default function Page({ person }) {
  const [bio, setBio] = useState(null);
  const [seconds, setSeconds] = useState(0);

  useEffect(() => {
    let ignore = false;
    setBio(null);
    fetchBio(person).then((result) => {
      if (!ignore) setBio(result);
    });
    return () => {
      ignore = true; // 늦게 온 이전 person 응답은 버린다
    };
  }, [person]);

  useEffect(() => {
    const id = setInterval(() => {
      setSeconds((s) => s + 1); // 업데이터라 seconds를 의존성에 넣지 않아도 된다
    }, 1000);
    return () => clearInterval(id);
  }, []);

  return (
    <section>
      <p>{bio ?? '불러오는 중...'}</p>
      <p>{seconds}초 지남</p>
    </section>
  );
}
```

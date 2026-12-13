---
name: 상태 끌어올리기 (컴포넌트 간 상태 공유)
category: react
difficulty: BEGINNER
reference: https://react.dev/learn/sharing-state-between-components
prereq: useState 상태, React props와 children
---

## summary

두 컴포넌트의 state가 언제나 함께 바뀌어야 할 때, 각자의 state를 지우고 가장 가까운 공통 부모로 옮긴 뒤 props로 내려 주는 방법이다. 이를 상태 끌어올리기(lifting state up)라고 한다.

## body

## 핵심
- 세 단계로 한다. 자식에서 state를 지우고, 공통 부모에서 하드코딩한 값을 props로 넘겨 보고, 마지막으로 부모에 state를 두고 이벤트 핸들러와 함께 내려 준다.
- 자식은 부모의 state를 직접 바꿀 수 없다. 부모가 `onShow={() => setActiveIndex(0)}`처럼 바꾸는 함수를 prop으로 내려 줘야 자식이 부모 state를 바꿀 수 있다.
- 끌어올리면 저장하는 값의 모양이 바뀌기도 한다. 패널마다 `isActive` 불리언을 두는 대신 부모가 `activeIndex` 숫자 하나로 "어느 패널이 열렸나"를 기억하면 한 번에 하나만 열리게 된다.
- state 조각마다 그것을 "소유"하는 컴포넌트를 하나 정한다. 이를 단일 진실 공급원(single source of truth)이라고 한다.

## 주의
- 공유해야 하는 state를 여러 컴포넌트에 복제하지 말고, 공통 부모로 끌어올려 필요한 자식에게 내려 준다.
- 단일 진실 공급원은 모든 state를 한곳에 모으라는 뜻이 아니다. state 조각마다 담당 컴포넌트가 정해져 있다는 뜻이다.

## summary-beginner

형제 컴포넌트가 같은 값을 함께 써야 할 때, 그 값을 둘의 부모에게 맡기고 부모가 나눠 주게 하는 방법이에요. 아이들이 각자 메모하지 않고 부모 한 사람이 기록을 들고 있는 셈이에요.

## summary-junior

자식의 `useState`를 지우고 공통 부모에 state를 둔 뒤, 값은 `isActive={activeIndex === 0}`처럼, 바꾸는 방법은 `onShow={() => setActiveIndex(0)}`처럼 props로 내려 준다.

## summary-senior

state를 공통 부모로 올려 여러 자식을 조율할 수 있게 하는 대신, 자식은 제어 컴포넌트가 되어 부모가 props로 모든 것을 설정해야 한다. 비제어는 쓰기 쉽지만 함께 조율하기 어렵다.

## body-beginner

교실의 두 모둠이 각자 "지금 발표하는 모둠" 메모를 들고 있다고 해 봐요. 두 메모가 어긋나면 두 모둠이 동시에 발표하겠죠. 선생님 한 사람이 "지금은 1모둠"이라고 기록하고 알려 주면 어긋날 일이 없어요. 상태 끌어올리기가 바로 이 방법이에요.

React에서는 각 컴포넌트가 자기 state를 가지고, 서로의 state는 모르는 독립적인 상태예요. 그래서 패널 두 개 중 하나만 열리게 하고 싶으면, 각 패널의 state를 지우고 둘을 감싸는 부모 컴포넌트에 state를 하나 둬요. 부모는 "열려 있는지"를 props로 내려 주고, 버튼을 눌렀을 때 부를 함수도 함께 내려 줘요.

## 용어
- state: 컴포넌트가 기억하는 값이에요. 바뀌면 화면이 다시 그려져요.
- props: 부모가 자식에게 넘겨주는 값이에요. 자식은 받기만 해요.
- 공통 부모: 함께 움직여야 하는 두 컴포넌트를 모두 감싸는 가장 가까운 위쪽 컴포넌트예요.
- 이벤트 핸들러: 클릭 같은 일이 생겼을 때 실행되는 함수예요.
- 형제 컴포넌트: 같은 부모 아래에 나란히 놓인 컴포넌트예요.
- 아코디언: 제목을 누르면 내용(패널)이 펼쳐지고 접히는 메뉴예요.

아코디언 메뉴, 서로 맞춰 바뀌는 입력창 두 개, 검색어로 목록 걸러 내기처럼 여러 컴포넌트가 같은 값을 봐야 하는 화면에서 만나게 돼요.

## body-junior

## 순서
- 1단계: 자식(`Panel`)에서 `const [isActive, setIsActive] = useState(false);`를 지우고 `isActive`를 props 목록에 추가한다. 이제 `Panel`은 `isActive`를 스스로 정하지 못한다.
- 2단계: 두 자식의 가장 가까운 공통 부모(`Accordion`)를 찾아 `isActive={true}`처럼 하드코딩한 값을 넘겨 화면이 props대로 바뀌는지 확인한다.
- 3단계: 부모에 `const [activeIndex, setActiveIndex] = useState(0);`를 두고 `isActive={activeIndex === 0}`, `onShow={() => setActiveIndex(0)}`를 내려 준다. 자식의 버튼은 `onClick={onShow}`를 쓴다.
- 왜 이 순서인가: 하드코딩한 값을 먼저 내려 보면 `Accordion`이 두 패널의 props를 정하는 진실의 근원이 된다는 점이 보인다.

## 핵심
- `Accordion`의 `activeIndex`가 0이면 첫 패널이 `isActive = true`를 받고, 1로 바뀌면 두 번째 패널이 받는다.
- 이벤트 핸들러를 내려 주면 자식이 부모 state를 바꿀 수 있다. 자식은 `setActiveIndex`를 직접 볼 수 없다.

## 주의
- `Panel`에서 `useState`를 지웠다면 `setIsActive(true)` 같은 호출도 `onShow` prop으로 바꾼다.

## body-senior

이 문서는 컴포넌트를 제어(controlled)와 비제어(uncontrolled)로 나눠 보는 관점을 준다. 자기 state를 가진 컴포넌트는 부모가 그 값에 영향을 줄 수 없어 비제어라고 부르고, 중요한 정보가 props로 정해지면 제어라고 부른다.

비제어 컴포넌트는 부모가 설정할 것이 적어 쓰기 쉽지만, 여러 개를 서로 맞춰 움직이게 하기는 어렵다. 제어 컴포넌트는 가장 유연한 대신 부모가 props로 동작을 모두 정해야 한다. 실제 컴포넌트는 보통 state와 props가 섞여 있으므로, 이 둘은 엄격한 기술 용어라기보다 설계를 말할 때 쓰는 구분이다.

컴포넌트를 쓸 때 어떤 정보를 props로 제어하고 어떤 정보를 state로 둘지 정해야 하지만, 나중에 리팩터링으로 바꿀 수 있다. 앱을 만드는 동안 state를 아래로 내리거나 다시 위로 올리는 일은 자연스러운 과정이다.

state가 사는 위치도 다양하다. 입력창처럼 트리 아래쪽 컴포넌트 가까이에 사는 state가 있고, 앱 위쪽에 사는 state도 있다. 클라이언트 라우팅 라이브러리도 보통 현재 경로를 React state에 두고 props로 내려 주는 방식으로 구현된다.

## example

```jsx
// Adapted from https://react.dev/learn/sharing-state-between-components (CC BY 4.0)
import { useState } from 'react';

export default function Accordion() {
  // 공통 부모가 "어느 패널이 열렸나"를 소유한다 (단일 진실 공급원)
  const [activeIndex, setActiveIndex] = useState(0);
  return (
    <>
      <h2>알마티</h2>
      <Panel
        title="소개"
        isActive={activeIndex === 0}
        onShow={() => setActiveIndex(0)}
      >
        카자흐스탄에서 가장 큰 도시다.
      </Panel>
      <Panel
        title="이름의 유래"
        isActive={activeIndex === 1}
        onShow={() => setActiveIndex(1)}
      >
        카자흐어로 사과를 뜻하는 말에서 왔다.
      </Panel>
    </>
  );
}

// 제어 컴포넌트: 열림 여부를 자기 state가 아니라 props로 받는다
function Panel({ title, children, isActive, onShow }) {
  // 이전 비제어 버전: const [isActive, setIsActive] = useState(false);
  return (
    <section className="panel">
      <h3>{title}</h3>
      {isActive ? <p>{children}</p> : <button onClick={onShow}>보기</button>}
    </section>
  );
}
```

---
name: React props와 children
category: react
difficulty: BEGINNER
reference: https://react.dev/learn/passing-props-to-a-component
---

## summary

props는 부모 컴포넌트가 자식에게 값을 넘기는 통로이고, 태그 사이에 넣은 JSX는 `children` prop으로 전달된다. 자식은 props를 읽기만 하며 바꾸지 않는다.

## body

## 핵심
- 부모는 HTML 속성처럼 `<Avatar person={user} size={100} />`로 넘기고, 자식은 `function Avatar({ person, size })`처럼 구조 분해로 읽는다.
- props에는 객체·배열·함수를 포함한 어떤 자바스크립트 값이든 넣을 수 있다.
- 기본값은 `{ size = 100 }`처럼 구조 분해에서 준다. prop이 없거나 `undefined`일 때만 적용되고 `null`·`0`이면 적용되지 않는다.
- `<Card><Avatar /></Card>`처럼 태그 안에 넣은 JSX는 `Card`의 `children` prop이 된다.

## 주의
- props는 읽기 전용 스냅숏이다. 자식이 props를 바꾸려 하지 말고, 사용자 입력에 반응해야 하면 state를 쓴다.
- `{...props}` 전개는 편하지만 아껴 쓴다. 여러 컴포넌트에서 반복된다면 컴포넌트를 나누고 `children`으로 내용을 넘기는 편이 낫다.
- 구조 분해할 때 괄호 안의 `{ }`를 빠뜨리면 의미가 달라진다. `function Avatar(person)`은 props 객체 전체를 `person`이라는 이름으로 받는다.

## summary-beginner

props는 부모 컴포넌트가 자식에게 건네는 쪽지예요. 자식은 쪽지를 읽기만 하고 고치지 않아요. 태그 사이에 넣은 내용은 `children`이라는 이름의 쪽지로 전달돼요.

## summary-junior

부모는 JSX 속성으로 값을 넘기고, 자식 함수는 단일 인자인 props 객체를 `{ person, size = 100 }`처럼 구조 분해해 읽는다. 중첩한 JSX는 `children` prop으로 들어온다.

## summary-senior

props는 함수 인자와 같은 역할을 해서 부모와 자식을 서로 몰라도 되게 만든다. 대신 값이 불변이라, 상호작용으로 바뀌는 데이터는 state로 따로 다뤄야 한다.

## body-beginner

props는 함수에 넘기는 인자와 비슷해요. 리모컨의 손잡이(knob)를 돌려 소리를 조절하듯, 부모가 넘기는 값에 따라 자식 컴포넌트의 모습이 달라져요.

넘길 때는 HTML 속성을 쓰듯 `<Avatar size={100} />`라고 적고, 받을 때는 함수 괄호 안에 `{ size }`처럼 이름을 적어 꺼내요. 숫자, 글자, 객체, 배열, 함수까지 무엇이든 넘길 수 있어요.

Vue의 props와 거의 같은 역할이고, 태그 사이에 내용을 끼워 넣는 `children`은 Vue의 기본 슬롯과 비슷하게 생각하면 돼요.

## 용어
- props: 부모가 자식 컴포넌트에 넘기는 값들을 담은 객체예요.
- 구조 분해: `{ person, size }`처럼 객체에서 필요한 값만 이름으로 꺼내는 자바스크립트 문법이에요.
- JSX: 자바스크립트 안에 `<Avatar />`처럼 HTML과 비슷한 모양으로 화면을 적는 문법이에요.
- children: 컴포넌트 태그 사이에 넣은 JSX예요. 카드·패널처럼 틀만 정하고 내용은 부모가 채우는 컴포넌트에서 자주 봐요.

AI가 만든 코드에서 `function Something({ ... })`처럼 함수 괄호 안에 중괄호가 있으면 props를 받는 부분이에요.

## body-junior

## 핵심
- 전달은 두 단계다. 부모 JSX에 `person={{ name: 'Lin' }}`처럼 적고, 자식에서 `function Avatar({ person, size })`로 읽는다. 이중 중괄호는 JSX 중괄호 안에 객체 리터럴을 넣은 것이다.
- 컴포넌트 함수는 인자를 하나(props 객체)만 받는다. 구조 분해는 `props.person`, `props.size`를 읽는 것과 같다.
- 기본값 `size = 100`은 prop이 빠졌거나 `size={undefined}`일 때 쓰인다. `null`이나 `0`은 그대로 전달된다.

## 순서
- 부모가 다시 렌더링되면 자식은 새 props를 받는다. 예를 들어 `time` prop이 매초 바뀌면 자식은 매번 그 시점의 값을 본다.
- 자식이 다른 값을 원하면 부모에게 새 props를 달라고 해야 한다. 부모가 새 객체를 넘기면 이전 props는 버려진다.

## 주의
- 자식에서 props를 직접 바꾸지 않는다. 입력에 따라 바뀌는 값은 state로 만든다.
- `<Avatar {...props} />` 전개는 받은 props를 쓰지 않고 그대로 넘기는 컴포넌트에 알맞다. 남용하면 어떤 값이 흐르는지 읽기 어렵고, 명시적으로 반복해 넘기는 쪽이 더 읽기 쉬울 때도 있다.
- `awards.length`로 계산할 수 있는 개수를 `awardCount` prop으로 따로 넘기지 않는다.

## body-senior

props가 주는 것은 독립성이다. 부모는 자식이 값을 어떻게 쓰는지 몰라도 넘기는 값을 바꿀 수 있고, 자식은 부모를 보지 않고도 쓰는 방식을 바꿀 수 있다. 함수 인자와 같은 계약이기 때문이다.

설계 선택지는 두 가지가 자주 부딪친다. 값을 하나씩 나눠 넘길지, `person` 같은 객체 하나로 묶어 넘길지는 문서도 대체로 동등하다고 본다. 더 중요한 갈림길은 `{...props}` 전개와 `children`이다. 전개가 곳곳에 퍼졌다면 컴포넌트 경계가 잘못 잡힌 신호이고, 내용을 JSX `children`으로 넘기도록 나누면 중간 컴포넌트가 몰라도 되는 값을 줄일 수 있다.

`children`은 컴포넌트에 구멍을 하나 뚫어 두고 부모가 임의의 JSX로 채우게 하는 방식이다. 패널·그리드 같은 시각적 래퍼에 잘 맞는다.

위험은 불변성을 잊는 것이다. props는 렌더링 시점의 읽기 전용 스냅숏이라, 자식 안에서 고쳐 상호작용을 구현하려 하면 동작하지 않는다. 그 역할은 state가 맡는다.

## example

```jsx
// Adapted from react.dev (CC BY 4.0, https://react.dev/learn/passing-props-to-a-component)
function Avatar({ person, size = 100 }) {
  return (
    <img
      className="avatar"
      src={person.imageUrl}
      alt={person.name}
      width={size}
      height={size}
    />
  );
}

function Card({ title, children }) {
  return (
    <section className="card">
      <h2>{title}</h2>
      <div className="card-body">{children}</div>
    </section>
  );
}

export default function Profile() {
  const user = { name: 'Lin Lanying', imageUrl: '/lin.jpg' };
  return (
    <Card title="작성자">
      <Avatar person={user} size={80} />
      <p>{user.name}</p>
    </Card>
  );
}
```

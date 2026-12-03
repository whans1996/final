---
name: 조건부 렌더링
category: react
difficulty: BEGINNER
reference: https://react.dev/learn/conditional-rendering
---

## summary

조건부 렌더링은 조건에 따라 다른 JSX를 보여 주거나 빼는 방법이다. React는 따로 문법을 두지 않고 `if`, 삼항 연산자 `? :`, 논리 AND `&&` 같은 JavaScript 문법으로 분기한다.

## body

## 핵심
- `if`문과 `return`으로 조건마다 다른 JSX 트리를 돌려줄 수 있다.
- 아무것도 그리지 않으려면 컴포넌트에서 `null`을 반환한다. 다만 이 컴포넌트를 쓰는 개발자를 놀라게 할 수 있어서, 보통은 부모 JSX에서 그 컴포넌트를 넣거나 빼는 편을 고른다.
- `{cond ? <A /> : <B />}`는 조건이 참이면 `<A />`, 거짓이면 `<B />`를 그린다.
- `{cond && <A />}`는 조건이 참이면 `<A />`, 거짓이면 아무것도 그리지 않는다. React는 `false`를 `null`·`undefined`처럼 JSX 트리의 빈자리로 본다.
- 분기가 길어지면 `let` 변수에 JSX를 먼저 담고 `{content}`처럼 중괄호로 넣는다.

## 주의
- `&&` 왼쪽에 숫자를 그대로 두면 안 된다. 왼쪽이 `0`이면 식 전체가 `0`이 되어 화면에 0이 그려진다. `count > 0 && ...`처럼 왼쪽을 불리언으로 만들어 쓴다.
- 삼항을 겹겹이 중첩하면 읽기 어려워진다. 자식 컴포넌트로 빼거나 `if`와 변수로 바꾸기를 권한다.

## summary-beginner

조건부 렌더링은 "챙긴 물건에는 체크 표시, 안 챙긴 물건은 그냥 이름만"처럼 조건에 따라 화면에 보여 줄 것을 바꾸는 방법이에요. 평소 쓰는 JavaScript의 if나 연산자로 골라요.

## summary-junior

`if`와 `return`, `cond ? <A /> : <B />`, `cond && <A />`, `null` 반환으로 조건에 따라 JSX를 고르거나 뺀다. `&&` 왼쪽이 숫자 0이면 0이 그대로 화면에 그려진다.

## summary-senior

React는 조건 분기를 JavaScript 제어 흐름에 맡겨, 변수와 함수로 마크업을 정리할 수 있게 했다. 대신 쓰는 방법이 여러 가지라 짧은 연산자를 겹쳐 쓰면 마크업이 지저분해지기 쉽다.

## body-beginner

여행 짐 목록을 떠올려 보세요. 이미 챙긴 물건 옆에는 ✅를 붙이고, 아직 안 챙긴 물건은 이름만 적어요. 이렇게 상황에 따라 화면에 다른 내용을 보여 주는 것이 조건부 렌더링이에요.

React에는 조건 분기를 위한 특별한 문법이 없어요. 컴포넌트는 JavaScript 함수이기 때문에 `if`문, `? :`, `&&`를 그대로 써서 어떤 JSX를 돌려줄지 골라요. 아무것도 보여 주고 싶지 않으면 `null`을 돌려주면 돼요.

한 가지 조심할 점이 있어요. `{count && <p>새 메시지</p>}`에서 `count`가 0이면 화면에 숫자 0이 나타나요. `{count > 0 && ...}`처럼 참·거짓으로 바꿔서 쓰면 안전해요.

## 용어
- JSX: JavaScript 안에서 HTML처럼 화면 구조를 적는 문법이에요.
- 삼항 연산자: `조건 ? 참일 때 : 거짓일 때` 모양의 짧은 if/else예요.
- `&&`(논리 AND): 왼쪽이 참일 때만 오른쪽 값을 돌려주는 연산자예요.
- `null`: "아무것도 없음"을 뜻하는 값이에요. 컴포넌트가 돌려주면 그 자리에 아무것도 그려지지 않아요.

로그인했는지에 따라 버튼을 바꾸거나, 목록이 비었을 때 안내 문구를 보여 주는 코드에서 만나게 돼요.

## body-junior

## 핵심
- `if (isPacked) { return <li>{name} ✅</li>; } return <li>{name}</li>;`처럼 `if`와 `return`으로 컴포넌트 전체를 분기할 수 있다.
- 일부만 다르면 `{isPacked ? name + ' ✅' : name}`처럼 JSX 안에 삼항을 넣는다. `className`을 두 곳에서 고쳐야 하는 중복이 줄어든다.
- `let content = name;`으로 기본값을 두고 `if`에서 다시 대입한 뒤 `{content}`로 넣는 방식은 글자뿐 아니라 임의의 JSX에도 쓸 수 있다.

## 순서
- `&&` 식은 먼저 왼쪽을 불리언으로 바꿔 조건을 검사한다.
- 왼쪽이 참이면 식의 값은 오른쪽 JSX가 된다. 거짓이면 식 전체가 `false`가 되고, React는 `false`를 `null`·`undefined`와 같은 빈자리로 보고 아무것도 그리지 않는다.
- 왼쪽이 `0`이면 식의 값이 `0` 자체가 된다. `0`은 빈자리가 아니라 숫자라서 React는 0을 그린다. 그래서 `messageCount > 0 && ...`처럼 왼쪽을 불리언으로 만든다.

## 주의
- `if`로 다른 `<li>`를 돌려주는 코드와 삼항을 쓰는 코드는 서로 다른 "인스턴스"를 만들지 않는다. JSX 요소는 상태를 가지지 않는 가벼운 설명(청사진)이라 두 코드는 완전히 같다.
- 중첩된 조건 마크업이 많아지면 자식 컴포넌트로 추출하기를 권한다.

## body-senior

React는 조건 분기를 템플릿 전용 문법 대신 JavaScript의 `if`·`return`·연산자에 맡겼다. 마크업도 코드의 일부이므로 복잡한 표현식은 변수와 함수로 정리할 수 있다는 것이 문서의 설명이다.

방법을 고르는 기준은 이렇다. 컴포넌트 전체가 달라지면 `if`와 `return`, 작은 차이는 삼항, 보이거나 안 보이기만 하면 `&&`가 어울린다. 짧은 연산자가 오히려 코드를 읽기 어렵게 만들면 `if`와 `let` 변수로 돌아간다. 문서도 이런 단축 표현은 흔하지만 반드시 써야 하는 것은 아니라고 말한다.

`null`을 반환하는 컴포넌트는 렌더링하는 쪽에서 보면 아무것도 나오지 않아 놀랄 수 있다. 그래서 보통은 자식이 스스로 사라지게 하기보다 부모 JSX에서 넣고 빼는 쪽을 고른다.

`if`로 다른 JSX를 돌려주든 삼항을 쓰든 결과는 같다. JSX 요소는 상태를 가진 인스턴스가 아니라 설명일 뿐이기 때문이다. 상태가 어떻게 유지되는지는 문서의 "Preserving and Resetting State"가 다룬다.

## example

```jsx
// Adapted from https://react.dev/learn/conditional-rendering (CC BY 4.0)
function Item({ name, isPacked, isHidden }) {
  // 1) 아무것도 그리지 않을 때는 null을 반환한다
  if (isHidden) {
    return null;
  }
  // 2) 기본값을 변수에 두고 조건에 맞으면 다른 JSX로 바꾼다
  let content = name;
  if (isPacked) {
    content = <del>{name + ' ✅'}</del>;
  }
  return <li className="item">{content}</li>;
}

function Inbox({ messageCount }) {
  return (
    <div>
      {/* 이렇게 쓰면 0일 때 화면에 0이 보인다: {messageCount && <p>새 메시지</p>} */}
      {messageCount > 0 && <p>새 메시지 {messageCount}개</p>}
      {/* 3) 삼항: 참이면 앞, 거짓이면 뒤를 그린다 */}
      {messageCount > 0 ? <button>모두 읽기</button> : <span>새 메시지 없음</span>}
    </div>
  );
}

export default function PackingList() {
  return (
    <section>
      <Inbox messageCount={0} />
      <ul>
        <Item name="우주복" isPacked={true} isHidden={false} />
        <Item name="헬멧" isPacked={false} isHidden={false} />
        <Item name="지난 메모" isPacked={true} isHidden={true} />
      </ul>
    </section>
  );
}
```

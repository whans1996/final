---
name: 컴포넌트와 JSX
category: react
difficulty: BEGINNER
reference: https://react.dev/learn/writing-markup-with-jsx
prereq: ES 모듈 (import·export)
---

## summary

React 컴포넌트는 화면 조각을 돌려주는 자바스크립트 함수이고, JSX는 그 함수 안에 HTML처럼 생긴 마크업을 쓰게 해 주는 문법 확장이다. 마크업과 렌더링 로직을 한곳에 두어 함께 고치기 쉽다.

## body

## 핵심
- 컴포넌트 하나는 자바스크립트 함수이고, 브라우저에 그릴 마크업을 JSX로 돌려준다.
- 여러 요소를 돌려주려면 부모 태그 하나나 Fragment(`<>` `</>`)로 감싼다. Fragment는 실제 HTML에 흔적을 남기지 않는다.
- 모든 태그를 닫는다. `<img>`는 `<img />`, `<li>`는 `</li>`까지 쓴다.
- 속성은 대부분 camelCase로 쓴다. `class`는 `className`, `stroke-width`는 `strokeWidth`가 된다. `aria-*`·`data-*`만 하이픈을 그대로 둔다.

## 주의
- HTML을 그대로 붙여 넣으면 닫지 않은 태그나 `class` 속성 때문에 JSX로 동작하지 않는다. 변환기를 쓰더라도 규칙을 알고 고칠 수 있어야 한다.
- JSX는 결국 자바스크립트 객체로 바뀌므로, 감싸지 않은 태그 두 개를 나란히 돌려줄 수 없다.
- 속성 이름이 틀리면 React가 브라우저 콘솔에 고칠 이름을 알려 주니, AI가 만든 코드를 실행했을 때 콘솔 경고를 먼저 확인한다.

## summary-beginner

컴포넌트는 화면을 만드는 레고 블록 하나이고, JSX는 그 블록 안에 HTML처럼 생긴 모양을 그리는 문법이에요. 자바스크립트 파일 안에 바로 화면 모양을 적을 수 있어요.

## summary-junior

React 컴포넌트는 JSX를 반환하는 자바스크립트 함수다. JSX는 자바스크립트 객체로 변환되고, 속성은 그 객체의 키가 되므로 `className`·`strokeWidth` 같은 camelCase 이름을 쓴다.

## summary-senior

JSX는 HTML·CSS·JS를 파일로 나누던 방식 대신 렌더링 로직과 마크업을 컴포넌트 단위로 묶는다. 수정할 때 둘이 어긋나지 않는 대신, HTML보다 엄격한 규칙(닫힌 태그, camelCase)을 지켜야 한다.

## body-beginner

웹 페이지를 레고로 만든다고 생각해 보세요. 버튼, 목록, 프로필 사진 같은 블록을 하나씩 만들어 두고 조립하면 페이지가 돼요. React에서 이 블록 하나를 컴포넌트라고 불러요.

컴포넌트는 자바스크립트 함수인데, 함수가 돌려주는 값이 HTML처럼 생겼어요. 이 모양을 JSX라고 해요. HTML과 비슷하지만 조금 더 엄격해서, 태그를 꼭 닫아야 하고 `class` 대신 `className`이라고 써야 해요.

Vue를 배웠다면 `<template>`에 쓰던 마크업이 함수의 `return` 안으로 들어왔다고 보면 이해가 쉬워요.

## 용어
- 컴포넌트: 화면 한 조각을 만드는 함수. 다른 컴포넌트 안에서 태그처럼 다시 쓸 수 있어요.
- JSX: 자바스크립트 안에 HTML 같은 마크업을 쓰게 해 주는 문법 확장이에요. React와 따로 쓸 수도 있어요.
- Fragment: `<>`와 `</>`로 여러 요소를 묶는 빈 태그예요. 실제 화면 HTML에는 나타나지 않아요.

AI가 만든 React 코드를 열면 거의 모든 파일에서 `return (...)` 안의 JSX를 보게 돼요.

## body-junior

## 핵심
- 컴포넌트는 함수이고 `return`에 JSX를 둔다. JSX는 내부적으로 평범한 자바스크립트 객체로 변환된다.
- JSX 속성은 객체의 키가 되므로 자바스크립트 변수 이름 규칙을 따른다. 하이픈을 쓸 수 없고 `class` 같은 예약어도 안 된다. 그래서 `className`, `strokeWidth`처럼 쓴다.
- 예외로 `aria-*`, `data-*` 속성은 HTML처럼 하이픈을 그대로 쓴다.

## 순서
- HTML을 JSX로 옮길 때는 루트 요소를 하나로 묶고, 모든 태그를 닫고, 속성을 camelCase로 바꾼다.
- 루트를 먼저 묶는 이유는 함수가 배열로 감싸지 않고서는 객체 두 개를 한꺼번에 돌려줄 수 없기 때문이다. 불필요한 `<div>`를 피하려면 Fragment를 쓴다.

## 주의
- `<img>`·`<input>`·`<br>`처럼 HTML에서 닫지 않던 태그도 `/>`로 닫아야 한다.
- 속성 이름을 잘못 쓰면 React가 콘솔에 올바른 이름을 제안하는 메시지를 출력한다. 화면에 뜨는 오류 메시지도 대부분 문제 위치를 알려 준다.
- HTML·SVG 변환기는 실무에서 편하지만, 결과를 검토하려면 위 규칙을 직접 알아야 한다.

## body-senior

JSX의 출발점은 관심사 분리 방식의 변화다. 예전에는 내용은 HTML, 디자인은 CSS, 로직은 JS 파일로 나눴지만, 페이지가 상호작용을 많이 하게 되면서 로직이 내용을 결정하는 일이 늘었다. React는 그래서 파일 종류가 아니라 컴포넌트 단위로 마크업과 렌더링 로직을 묶는다.

얻는 것은 동기화다. 한 컴포넌트를 고칠 때 마크업과 로직이 같은 곳에 있어 함께 바뀌고, 버튼과 사이드바처럼 관계없는 부분은 서로 격리되어 안전하게 바꿀 수 있다. 포기하는 것은 HTML의 관대함이다. JSX는 자바스크립트 객체로 변환되므로 객체 키 규칙을 따라야 하고, 루트 하나·닫힌 태그 같은 제약이 생긴다.

JSX와 React는 별개라는 점도 알아 둔다. JSX는 문법 확장이고 React는 라이브러리라 각각 따로 쓸 수 있으며, 컴포넌트를 JSX 없이 작성하는 방법도 있다. 다만 대부분의 코드베이스가 간결함 때문에 JSX를 택한다.

## example

```jsx
// Adapted from react.dev (CC BY 4.0, https://react.dev/learn/writing-markup-with-jsx)
// HTML: <img src="/hedy.jpg" alt="Hedy" class="photo"> 는 JSX에서 오류
function ProfileCard() {
  return (
    <>
      <h1>오늘 할 일</h1>
      <img src="/hedy.jpg" alt="Hedy" className="photo" />
      <ul data-testid="todo-list" aria-label="할 일 목록">
        <li>신호등 설계</li>
        <li>영화 대본 연습</li>
      </ul>
      <svg width="24" height="24">
        <circle cx="12" cy="12" r="10" stroke="black" strokeWidth="2" fill="none" />
      </svg>
    </>
  );
}

export default function App() {
  return (
    <main className="page">
      <ProfileCard />
      <ProfileCard />
    </main>
  );
}
```

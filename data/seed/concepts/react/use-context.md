---
name: Context로 깊이 전달 (useContext)
category: react
difficulty: JUNIOR
reference: https://react.dev/learn/passing-data-deeply-with-context
prereq: React props와 children, 상태 끌어올리기 (컴포넌트 간 상태 공유)
---

## summary

Context는 부모가 아래 트리 전체에 값을 제공하고, 깊이 있는 자식이 `useContext`로 바로 읽게 하는 기능이다. 여러 단계로 props를 넘기는 prop drilling을 줄일 때 쓴다.

## body

## 핵심
- `createContext(기본값)`으로 만들고 파일에서 export한다. 유일한 인자가 기본값이다.
- 제공은 `<ThemeContext value={theme}>...</ThemeContext>`처럼 감싸고, 읽기는 `const theme = useContext(ThemeContext)`로 한다.
- 이 제공 문법은 React 19부터다. React 18 이하 프로젝트나 기존 코드에서는 같은 자리에 `<ThemeContext.Provider value={theme}>`를 쓰며, 하는 일은 같다.
- 읽는 컴포넌트는 UI 트리에서 가장 가까운 위쪽 제공자의 값을 쓴다. 제공자가 없으면 기본값을 쓴다.
- 제공하는 쪽과 읽는 쪽 사이에 컴포넌트나 `<div>`가 몇 개 있어도 상관없다.

## 주의
- 몇 단계 넘긴다고 바로 Context로 옮기지 않는다. 먼저 props로 넘기고, 다음으로 컴포넌트를 나눠 JSX를 `children`으로 넘겨 본다.
- `useContext`도 Hook이라 컴포넌트 최상위에서만 부른다. 반복문·조건문 안에서 부르지 않는다.
- 서로 다른 Context는 서로 덮어쓰지 않는다. 값을 바꾸려면 같은 Context의 제공자를 더 안쪽에 둔다.

## summary-beginner

Context는 집 안 어디서나 들리는 방송 같은 거예요. 위에서 한 번 방송하면 중간 방을 거치지 않고도 아래에 있는 컴포넌트가 바로 들을 수 있어요.

## summary-junior

`createContext(default)`로 Context를 만들고 `<MyContext value={v}>`로 하위 트리에 제공하며, 하위 컴포넌트는 `useContext(MyContext)`로 가장 가까운 제공자의 값을 읽는다.

## summary-senior

Context는 중간 컴포넌트를 건너뛰는 암묵적 전달을 얻는 대신, 어떤 컴포넌트가 어떤 데이터를 쓰는지 props만큼 분명하지 않게 된다. 그래서 props와 children 분리를 먼저 시도한다.

## body-beginner

학교 방송실을 떠올려 보세요. 교장 선생님이 전달할 말이 있을 때 반장 → 부반장 → 학생 순서로 쪽지를 돌리면 번거롭죠. 방송실에서 한 번 말하면 모든 교실이 바로 들어요. Context가 이 방송 역할을 해요.

React에서 값을 아래로 내릴 때는 보통 props를 써요. 그런데 아주 깊은 곳의 컴포넌트가 값을 필요로 하면, 중간 컴포넌트들은 쓰지도 않는 값을 계속 넘겨야 해요. 이럴 때 위쪽에서 Context로 값을 제공하고, 필요한 컴포넌트만 `useContext`로 꺼내 쓰면 돼요.

Vue의 `provide`/`inject`와 거의 같은 역할이에요.

## 용어
- prop drilling: 값을 깊은 곳까지 보내려고 여러 단계의 컴포넌트에 props를 계속 넘기는 상황이에요.
- 제공자: `<MyContext value={...}>`처럼 값을 아래 트리에 내려 주는 컴포넌트예요.
- 기본값: 위에 제공자가 없을 때 대신 쓰이는 값이에요.

AI가 만든 코드에서 다크 모드 테마, 로그인한 사용자 정보를 다루는 곳에서 보게 돼요.

## body-junior

## 순서
- 1단계: `export const LevelContext = createContext(1);`로 만든다.
- 2단계: 값이 필요한 컴포넌트에서 `useContext(LevelContext)`로 읽는다.
- 3단계: 값을 정하는 컴포넌트가 `<LevelContext value={level}>{children}</LevelContext>`로 자식을 감싼다.
- React 18 이하나 AI가 만든 기존 코드에서는 3단계가 `<LevelContext.Provider value={level}>`로 보인다. 같은 제공자이고, `.Provider` 없이 쓰는 형태는 React 19부터다.
- 3단계가 빠지면 읽는 쪽은 1단계의 기본값을 받는다. 제공자를 감쌌다면 가장 가까운 제공자의 값이 이긴다.

## 핵심
- 한 컴포넌트가 같은 Context를 읽고 다시 제공할 수 있다. `Section`이 위의 `level`을 읽어 `value={level + 1}`로 제공하면 중첩될수록 값이 커진다.
- 값은 고정된 것이 아니다. 다음 렌더링에 다른 값을 넘기면 그 Context를 읽는 아래 컴포넌트가 모두 갱신된다. 그래서 state와 함께 자주 쓴다.
- 기본값에는 객체를 포함해 어떤 값이든 줄 수 있다.

## 주의
- 쓰지 않는 값을 넘기는 중간 컴포넌트가 있다면 먼저 `<Layout><Posts posts={posts} /></Layout>`처럼 `children`으로 구조를 바꿔 본다.
- 한 컴포넌트가 여러 Context를 동시에 읽거나 제공해도 된다. 각 Context는 완전히 분리되어 있다.

## body-senior

Context는 CSS 상속과 닮은 방식이다. 위에서 정한 값이 아래로 흘러가고, 덮어쓰는 유일한 방법은 더 안쪽에 같은 Context 제공자를 두는 것이다. 덕분에 중간 컴포넌트를 바꾸지 않고 트리 깊은 곳에 값을 전달할 수 있다.

포기하는 것은 명시성이다. props는 어떤 컴포넌트가 어떤 데이터를 쓰는지 드러내지만 Context는 숨긴다. 그래서 문서는 순서를 권한다. 먼저 props로 넘기고, 다음으로 컴포넌트를 나눠 JSX를 `children`으로 넘겨 데이터를 정하는 곳과 쓰는 곳 사이 층을 줄인다. 둘 다 맞지 않을 때 Context를 고려한다. 몇 단계 깊다는 사실만으로 Context를 택할 이유는 되지 않는다.

잘 맞는 경우는 트리 곳곳의 먼 컴포넌트가 같은 정보를 필요로 할 때다. 테마, 현재 로그인 계정, 현재 라우트가 대표적이다. 대부분의 라우팅 라이브러리가 내부적으로 Context로 현재 경로를 들고 있어 링크가 자신이 활성인지 안다. 복잡한 상태는 reducer와 Context를 함께 써서 먼 컴포넌트까지 내리는 방식이 흔하다.

## example

```jsx
import { createContext, useContext, useState } from 'react';

const ThemeContext = createContext('light');

function ThemedButton({ children }) {
  const theme = useContext(ThemeContext);
  return <button className={'btn-' + theme}>{children}</button>;
}

function Toolbar() {
  // 중간 컴포넌트는 theme을 몰라도 된다
  return (
    <div className="toolbar">
      <ThemedButton>저장</ThemedButton>
    </div>
  );
}

export default function App() {
  const [theme, setTheme] = useState('dark');
  return (
    <>
      <ThemeContext value={theme}>
        <Toolbar />
        <button onClick={() => setTheme(theme === 'dark' ? 'light' : 'dark')}>
          테마 바꾸기
        </button>
      </ThemeContext>
      {/* 제공자 밖이라 기본값 'light'를 읽는다 */}
      <ThemedButton>도움말</ThemedButton>
    </>
  );
}
```

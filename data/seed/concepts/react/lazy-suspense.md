---
name: lazy와 Suspense 코드 분할
category: react
difficulty: JUNIOR
reference: https://react.dev/reference/react/lazy
---

## summary

`lazy`는 컴포넌트 코드를 처음 렌더링할 때까지 불러오지 않고 미루는 React API다. `lazy(() => import('./X.js'))`로 선언하고, 불러오는 동안 보여 줄 화면은 `<Suspense fallback>`으로 정한다.

## body

## 핵심
- `const MarkdownPreview = lazy(() => import('./MarkdownPreview.js'));`처럼 컴포넌트 밖, 모듈 최상위에서 선언한다.
- `load` 함수는 Promise(또는 `then`이 있는 thenable)를 반환해야 하고, 그 결과의 `.default`가 React 컴포넌트여야 한다. 그래서 불러올 컴포넌트는 default export로 내보낸다.
- 코드를 아직 불러오는 중에 렌더링하면 그 컴포넌트는 중단(suspend)된다. lazy 컴포넌트나 그 부모를 `<Suspense fallback={<Loading />}>`로 감싸면 그동안 `fallback`이 대신 보인다.
- Promise와 그 결과는 캐시되므로 React는 `load`를 두 번 이상 부르지 않는다.

## 주의
- 컴포넌트 안에서 `lazy`를 선언하면 다시 렌더링할 때마다 state가 모두 초기화된다. 선언은 언제나 모듈 최상위에 둔다.
- 불러오기에 실패해 Promise가 거부되면 React는 그 이유를 throw하고, 가장 가까운 Error Boundary가 처리한다.
- 동적 `import()`는 번들러나 프레임워크의 지원이 필요할 수 있다.

## summary-beginner

lazy는 "필요할 때 가져오기" 기능이에요. 화면에 처음 나올 때가 되어서야 그 컴포넌트 코드를 불러오고, 기다리는 동안에는 Suspense가 로딩 화면을 대신 보여 줘요.

## summary-junior

`lazy(load)`는 `load`가 돌려준 Promise의 `.default`를 첫 렌더링 시점에 불러와 그리는 컴포넌트를 만든다. 불러오는 동안은 suspend되므로 `<Suspense fallback>`으로 로딩 UI를 정한다.

## summary-senior

`lazy`는 컴포넌트 코드를 처음 렌더링할 때까지 미뤄 필요할 때만 불러오게 하는 대신, 로딩 상태를 `<Suspense>`로, 실패를 Error Boundary로 따로 다뤄야 하고 default export와 동적 `import()` 지원이 필요하다.

## body-beginner

도서관에서 책을 빌린다고 생각해 보세요. 읽을 책을 모두 한꺼번에 빌리지 않고, 지금 읽을 책만 빌린 뒤 다른 책은 필요할 때 가지러 가요. 기다리는 동안에는 "가져오는 중" 안내판을 세워 두고요.

`lazy`가 이 역할을 해요. 평소에는 `import MarkdownPreview from './MarkdownPreview.js'`처럼 미리 불러오지만, `lazy(() => import('./MarkdownPreview.js'))`로 바꾸면 그 컴포넌트가 화면에 처음 나올 때 코드를 불러와요. 이때 `<Suspense fallback={<Loading />}>`로 감싸 두면 불러오는 동안 `Loading`이 대신 보여요.

한 번 불러온 코드는 기억해 두기 때문에, 다음에 다시 보여 줄 때는 로딩 화면 없이 바로 나와요.

## 용어
- 코드 분할: 앱 코드를 한 덩어리로 내려받지 않고 필요한 부분을 나눠 나중에 불러오는 방식이에요.
- 동적 `import()`: 실행 중에 필요한 순간 파일을 불러오는 JavaScript 문법이에요. Promise를 돌려줘요.
- Promise: "나중에 결과가 올 것"을 나타내는 JavaScript 값이에요.
- fallback: 진짜 내용이 준비되기 전까지 대신 보여 주는 화면이에요.
- default export: 파일에서 `export default`로 내보낸 대표 값이에요.

미리보기 창, 큰 차트, 관리자 화면처럼 처음부터 보이지 않는 화면을 나중에 불러오는 코드에서 보게 돼요.

## body-junior

## 순서
- 1단계: 모듈 최상위에서 `lazy(() => import('./MarkdownPreview.js'))`로 선언한다. 이때는 아직 `load`를 부르지 않는다.
- 2단계: 그 컴포넌트를 처음 렌더링하려 할 때 React가 `load`를 부르고 Promise가 끝나기를 기다린다. 그동안 컴포넌트는 suspend된다.
- 3단계: 가장 가까운 `<Suspense>`의 `fallback`이 그 자리에 보인다.
- 4단계: Promise가 이행되면 React가 결과의 `.default`를 컴포넌트로 렌더링한다. 거부되면 가장 가까운 Error Boundary로 넘어간다.
- 왜 이 순서인가: `load`를 처음 렌더링할 때까지 부르지 않아야 화면에 나오지 않는 컴포넌트의 코드를 내려받지 않는다.

## 핵심
- `load`는 인자를 받지 않는다. 반환한 Promise와 그 결과가 캐시되어 `load`는 한 번만 호출된다.
- `.default`에는 함수 컴포넌트, `memo`, `forwardRef` 컴포넌트 같은 유효한 컴포넌트 타입이 와야 한다.
- `<Suspense>`는 lazy 컴포넌트 자체를 감싸도 되고 그 부모를 감싸도 된다.

## 주의
- `function Editor() { const Preview = lazy(...); }`처럼 컴포넌트 안에서 선언하면 다시 렌더링할 때마다 state가 초기화된다. 선언을 모듈 최상위로 옮긴다.
- 불러올 컴포넌트를 named export로만 내보냈다면 `.default`가 없다. default export로 내보낸다.

## body-senior

`lazy`는 정적 `import` 대신 동적 `import()`를 감싸 컴포넌트 코드를 처음 렌더링할 때까지 미룬다. 로딩은 컴포넌트가 suspend되는 방식으로 표현되어, 로딩 표시는 `<Suspense>` 경계가, 실패 처리는 Error Boundary가 맡는다. 컴포넌트 자신이 로딩·오류 분기를 들고 있지 않아도 되는 대신, 두 경계를 트리 어디에 둘지 정해야 한다.

`<Suspense>` 경계는 lazy 컴포넌트 하나만 감쌀 수도, 그 부모를 넓게 감쌀 수도 있다. 어느 범위를 로딩 표시로 묶을지는 화면 설계에 따라 고르는 편이 좋다. 로딩 상태를 다루는 자세한 방법은 `<Suspense>` 문서가 따로 설명한다.

`load`가 반환한 Promise와 결과는 캐시된다. 그래서 문서 예제에서 미리보기를 껐다 다시 켜면 로딩 상태 없이 바로 보인다. 반대로 컴포넌트 안에서 `lazy`를 선언하면 다시 렌더링할 때마다 state가 모두 초기화된다는 위험이 문서에 적혀 있다. 그래서 문서는 lazy 컴포넌트를 언제나 모듈 최상위에 선언하라고 한다.

제약도 있다. 동적 `import()`는 번들러나 프레임워크 지원이 필요할 수 있고, 불러올 모듈은 컴포넌트를 default export로 내보내야 한다.

## example

```jsx
// Adapted from https://react.dev/reference/react/lazy (CC BY 4.0)
import { useState, Suspense, lazy } from 'react';
import Loading from './Loading.js';

// 모듈 최상위에서 선언한다. MarkdownPreview.js는 컴포넌트를 default export로 내보낸다
const MarkdownPreview = lazy(() => import('./MarkdownPreview.js'));

export default function MarkdownEditor() {
  // 이렇게 쓰면 안 됨: 여기서 lazy(...)를 선언하면 렌더링마다 state가 초기화된다
  const [showPreview, setShowPreview] = useState(false);
  const [markdown, setMarkdown] = useState('Hello, **world**!');

  return (
    <>
      <textarea value={markdown} onChange={(e) => setMarkdown(e.target.value)} />
      <label>
        <input
          type="checkbox"
          checked={showPreview}
          onChange={(e) => setShowPreview(e.target.checked)}
        />
        미리보기
      </label>
      <hr />
      {showPreview && (
        // 처음 체크할 때 코드를 불러오고, 그동안 Loading이 보인다
        <Suspense fallback={<Loading />}>
          <h2>미리보기</h2>
          <MarkdownPreview markdown={markdown} />
        </Suspense>
      )}
    </>
  );
}
```

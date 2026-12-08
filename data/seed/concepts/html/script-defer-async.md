---
name: 스크립트 로딩 (defer·async·type=module)
category: html
difficulty: JUNIOR
reference: https://developer.mozilla.org/ko/docs/Web/HTML/Reference/Elements/script
prereq: 브라우저 렌더링 과정, ES 모듈 (import·export)
---

## summary

`script` 태그의 속성은 스크립트를 언제 내려받고 언제 실행할지를 정한다. 속성이 없으면 HTML 읽기를 멈추고, `defer`는 문서를 다 읽은 뒤 적힌 순서대로, `async`는 도착하는 대로 실행한다. `type="module"`은 기본으로 `defer`처럼 동작한다.

## body

## 핵심
- 속성 없는 외부 스크립트: 파서가 그 자리에서 멈추고 파일을 받아 실행한 뒤 다음 HTML을 읽는다.
- `defer`: HTML을 읽는 동안 함께 받고, 문서를 끝까지 읽은 뒤 `DOMContentLoaded` 직전에 문서에 적힌 순서대로 실행한다. `src`가 없는 인라인 스크립트에는 효과가 없다.
- `async`: 함께 받다가 도착하는 즉시 실행한다. 여러 개면 실행 순서가 보장되지 않고, `DOMContentLoaded`보다 먼저일 수도 나중일 수도 있다.
- `type="module"`: 인라인이든 외부 파일이든 처음부터 지연 실행 쪽에 속한다. 그래서 `defer`는 적으나 마나이고, 바꿀 수 있는 것은 `async`뿐이다. `async`를 달면 그 모듈과 `import`한 파일이 모두 도착한 순간 바로 실행된다.
- 모듈은 엄격 모드로 돌고, 최상위 변수가 전역이 되지 않으며, 같은 주소의 모듈은 한 번만 실행된다.

## 주의
- 다른 출처의 모듈 스크립트는 CORS 허용이 있어야 받아진다. 파일을 더블클릭해 `file://`로 열면 모듈이 실패하는 것도 같은 이유다.
- `async` 스크립트끼리 서로 의존하면 순서가 뒤바뀌어 가끔만 실패하는 오류가 생긴다.

## summary-beginner

스크립트를 언제 실행할지 고르는 표시예요. 아무것도 안 붙이면 페이지 읽기를 멈추고 바로 실행하고, `defer`는 다 읽은 뒤 차례대로, `async`는 도착하는 대로 실행해요.

## summary-junior

일반 스크립트는 파싱을 막고, `defer`는 파싱 뒤 문서 순서로, `async`는 받는 즉시 순서 없이 실행한다. `type="module"`은 기본이 `defer`와 같고, 엄격 모드·모듈 스코프·CORS 규칙이 함께 따라온다.

## summary-senior

로딩 속성은 "실행 시점"과 "순서 보장"을 맞바꾸는 선택이다. 파싱 차단은 첫 화면 전에 꼭 필요한 짧은 코드에만 쓰고, 앱 본체는 모듈(지연), 서로 무관한 외부 측정 코드는 `async`로 두는 구성이 기본값이다.

## body-beginner

식당 주방에서 요리사가 레시피를 읽으며 요리한다고 해 볼게요. 레시피 중간에 "옆 가게에서 소스를 사 와서 넣으세요"라는 줄이 있으면, 요리사는 소스가 올 때까지 손을 놓고 기다려요. 이게 아무 속성 없는 `script`예요.

`defer`는 "소스는 미리 주문해 두고, 요리를 다 만든 다음 주문한 순서대로 뿌려요"예요. 기다리는 시간이 없고 순서도 지켜져요. `async`는 "주문해 두고, 도착하는 대로 아무 때나 바로 넣어요"예요. 빠르지만 어느 소스가 먼저 들어갈지는 몰라요.

`type="module"`은 요즘 방식의 스크립트예요. 따로 적지 않아도 `defer`처럼 동작하고, 필요한 다른 파일을 `import`로 직접 불러와요.

## 용어
- 파싱: 브라우저가 HTML 글자를 읽어 화면 구조(DOM)로 바꾸는 일이에요
- 파싱 차단: 스크립트를 실행하느라 HTML 읽기를 멈추는 것이에요
- `DOMContentLoaded`: HTML을 다 읽고 지연 스크립트까지 실행한 뒤 일어나는 이벤트예요
- 모듈: `import`·`export`로 서로 연결되는 자바스크립트 파일이에요

## 언제 보게 되나
Vite로 만든 Vue 프로젝트의 `index.html`에 `<script type="module" src="/src/main.js">`가 있어요. 빌드하면 결과 파일에도 `type="module"` 스크립트가 `head`에 들어가요. AI가 분석 도구나 차트 라이브러리를 붙이라고 제안하면 `async`·`defer`가 같이 보일 수 있어요.

## body-junior

## 순서 (예제 복습 통계 페이지)
1. 파서가 `theme-init.js`를 만나면 HTML 읽기를 멈추고 받아서 실행한다. 저장된 다크 모드 설정을 첫 페인트 전에 입히려고 일부러 막는 스크립트다.
2. 이어서 나오는 `defer` 두 개(`chart.umd.js`, `review-chart.js`)와 `async` 하나, 모듈 하나를 만나면 받기만 시작하고 파싱을 계속한다.
3. `collect.js`(`async`)는 도착하는 순간 실행된다. 아직 파싱 중이면 그 순간만 잠깐 멈춘다. 다른 스크립트와 순서가 정해지지 않으므로 아무것에도 의존하지 않아야 한다.
4. 문서를 끝까지 읽으면 지연 목록을 적힌 순서대로 실행한다. 차트 라이브러리 → 차트 그리기 코드 → `main.js` 순서라 `review-chart.js`는 라이브러리 전역 객체와 `canvas` 요소를 둘 다 믿고 쓸 수 있다.
5. 지연 목록이 다 끝나면 `DOMContentLoaded`가 일어난다.
6. 모듈을 지원하는 브라우저는 `nomodule` 스크립트를 받지 않는다. 모듈을 모르는 옛 브라우저만 이 안내 스크립트를 실행한다.

## 핵심
- `defer`를 단 외부 클래식 스크립트와 `async`가 없는 모듈 스크립트는 같은 지연 목록에 들어가 문서 순서를 함께 따른다.
- 인라인 클래식 스크립트는 `defer`·`async`를 무시하고 즉시 실행된다. 인라인 모듈은 지연된다.
- 모듈의 최상위 `await`는 그 모듈과 그것을 가져오는 모듈의 실행을 기다리게 한다.

## 주의
- 모듈 안에서 `var`나 함수 선언으로 만든 이름은 `window`에 붙지 않는다. 클래식 스크립트가 전역 함수를 기대하면 `window.이름 = ...`처럼 명시적으로 내보낸다.
- `defer` 스크립트에서 `document.write`는 무시된다.

## body-senior

## 설계 의도
HTML 파서는 스크립트가 `document.write`로 뒤에 올 문서를 바꿀 수 있다는 오래된 전제 때문에 클래식 스크립트를 만나면 멈춘다. `defer`·`async`는 "이 스크립트는 그런 일을 하지 않는다"는 약속을 받고 파서를 풀어 주는 장치이고, 모듈은 처음부터 이 약속을 기본으로 삼았다. 순서를 지켜야 하면 `defer`, 지킬 필요가 없으면 `async`라는 두 축으로 나뉜다.

## 대가
지연 실행은 첫 화면이 그려진 뒤에야 앱이 움직인다는 뜻이다. SPA라면 번들을 받고 실행할 때까지 빈 `div#app`만 보인다. 모듈은 `import`를 따라 파일을 하나씩 찾아가므로 의존 단계가 깊으면 왕복이 늘어난다. 그래서 빌드 도구가 묶고, 필요한 조각은 `modulepreload` 링크로 미리 받게 한다.

## 다른 선택지
- 예전에는 스크립트를 `</body>` 바로 앞에 두어 차단을 피했다. 본문을 거의 다 읽은 뒤라 멈춰도 손해가 적지만, 받기 시작이 문서 끝으로 밀릴 수 있어 `head`의 `defer`가 대개 낫다.
- 지금 화면에 필요 없는 코드는 라우트 단위 동적 `import()`로 나눠 나중에 받는다.
- 아주 작은 초기화 코드(테마, 기능 감지)는 차단 인라인 스크립트로 두는 편이 깜빡임을 막는다.

## 위험
외부 출처의 `async` 스크립트(분석·광고)는 페이지와 같은 권한으로 실행된다. 그 서버가 뚫리면 우리 페이지에서 토큰을 읽을 수 있다. 꼭 필요한 것만 넣고, 고정 버전 파일이면 `integrity`로 내용을 고정하며, CSP의 `script-src`로 출처를 좁힌다.

## example

```html
<!doctype html>
<html lang="ko">
  <head>
    <meta charset="utf-8" />
    <title>왜이코드 | 복습 통계</title>

    <!-- ① 속성 없음: 받아서 실행할 때까지 HTML 읽기가 멈춘다 (첫 페인트 전에 테마를 입히려는 의도) -->
    <script src="/js/theme-init.js"></script>

    <!-- ② defer: 읽기와 함께 받고, 문서를 다 읽은 뒤 적힌 순서대로 실행 -->
    <script defer src="/vendor/chart.umd.js"></script>
    <script defer src="/js/review-chart.js"></script>

    <!-- ③ async: 도착하는 대로 실행. 어떤 스크립트에도 의존하지 않는 코드만 -->
    <script async src="https://stats.example/collect.js"></script>

    <!-- ④ 모듈: 기본이 지연 실행, import로 의존 파일을 직접 가져온다 -->
    <script type="module" src="/src/main.js"></script>
    <script nomodule src="/js/unsupported-browser.js"></script>
  </head>
  <body>
    <h1>이번 주 복습</h1>
    <canvas id="review-chart" width="600" height="300"></canvas>
    <div id="app"></div>
  </body>
</html>
```

---
name: 네비게이션 가드 (Vue Router)
category: vue
difficulty: JUNIOR
reference: https://router.vuejs.org/guide/advanced/navigation-guards.html
prereq: 라우트와 동적 매칭 (Vue Router), Pinia 스토어
---

## summary

네비게이션 가드는 라우트 이동 직전에 실행되는 함수다. 로그인하지 않은 사용자를 로그인 화면으로 보내는 등 이동을 허용·취소·변경할 수 있다.

## body

## 핵심
- 전역 가드 `router.beforeEach((to, from) => ...)`에서 `false`를 반환하면 이동을 취소하고, 경로를 반환하면 그곳으로 보낸다.
- 라우트에 `meta: { requiresAuth: true }`를 달아 가드에서 확인하는 방식이 일반적이다.
- 가드 안에서 Pinia 스토어를 쓸 수 있다(앱에 Pinia가 설치된 뒤 호출).

## 주의
프론트엔드 가드는 화면 이동만 막는다. 보안은 반드시 백엔드 API가 인증·인가로 지켜야 한다.

## summary-beginner

네비게이션 가드는 페이지를 옮기기 직전에 서 있는 "문지기"예요. 들어가도 되는지 보고 통과시키거나, 막거나, 다른 페이지로 돌려보내요.

## summary-junior

`router.beforeEach((to, from) => ...)` 같은 가드는 이동 중에 호출되어 반환값으로 결정한다. `false`면 취소, 라우트 위치면 리다이렉트, `undefined`·`true`면 다음 가드로 넘긴다.

## summary-senior

가드를 전역·라우트별·컴포넌트 안 세 층으로 나눠 관심사별로 걸 수 있게 했다. `next` 콜백 대신 반환값으로 결정하게 바꿔 두 번 호출 같은 실수를 구조적으로 없앴다.

## body-beginner

놀이공원 입구를 떠올려 보세요. 문지기가 표를 확인하고, 표가 없으면 매표소로 보내고, 문제가 있으면 아예 못 들어가게 막아요. Vue Router의 네비게이션 가드도 페이지 이동이 일어날 때마다 이런 확인을 해요. 예를 들어 로그인하지 않은 사용자가 마이페이지로 가려 하면 로그인 화면으로 돌려보낼 수 있어요.

## 용어
- 네비게이션: 한 라우트(페이지)에서 다른 라우트로 옮기는 일
- `to`: 가려는 곳의 라우트 정보
- `from`: 지금 떠나는 곳의 라우트 정보
- 리다이렉트: 원래 가려던 곳 대신 다른 곳으로 보내는 것

## 언제 보게 되나
AI가 만든 라우터 파일(`router/index.js`)에서 `router.beforeEach`로 로그인 여부를 확인하는 코드를 볼 수 있어요. 글을 쓰다 페이지를 떠나려 할 때 "저장하지 않은 내용이 있어요" 창이 뜨는 것도 가드로 만들어요. 다만 가드는 화면 이동만 막을 뿐이라, 데이터 보호는 서버가 따로 해야 한다는 점을 기억하세요.

## body-junior

## 핵심
- 전역: `router.beforeEach`(모든 이동), `router.beforeResolve`(이동 확정 직전), `router.afterEach`(이동 뒤, 결과를 바꿀 수 없음).
- 라우트별: 라우트 정의의 `beforeEnter`. 함수 배열로 여러 가드를 재사용할 수 있다.
- 컴포넌트 안: `beforeRouteEnter`·`beforeRouteUpdate`·`beforeRouteLeave`. 컴포지션 API에서는 `onBeforeRouteUpdate`·`onBeforeRouteLeave`.
- 반환값: `false`는 취소(주소창이 바뀌었으면 `from`으로 되돌림), 라우트 위치는 리다이렉트(`router.push`처럼 `name`·`replace: true` 사용 가능), 오류를 던지면 취소되고 `router.onError()` 콜백이 불린다.

## 순서
1. 전역 `beforeEach`가 먼저 호출된다.
2. 컴포넌트 안 가드와 비동기 라우트 컴포넌트가 처리된 뒤 `beforeResolve`가 이동 확정 직전에 호출된다.
3. 이동이 끝나면 `afterEach(to, from, failure)`가 불린다.

`beforeResolve`가 늦게 불리는 덕분에, 사용자가 페이지에 못 들어가는 경우 하지 않아도 될 데이터 패칭을 여기에 두기 좋다.

## 주의
- 로그인 리다이렉트에는 `to.name !== 'Login'` 조건을 둬서 무한 리다이렉트를 막는다.
- 세 번째 인자 `next`를 선언하면 반드시 경로마다 한 번만 호출해야 한다. Vue Router 5.0.3부터 개발 모드에서 사용 중단 경고가 나므로 값을 반환하는 방식으로 쓴다.

## body-senior

## 설계 의도
가드를 세 층으로 나눈 이유는 검사 범위가 다르기 때문이다. 앱 전체 규칙(인증)은 전역, 특정 라우트 진입 규칙은 `beforeEnter`, 화면 상태에 달린 규칙(저장 안 한 편집)은 컴포넌트 안에 둔다. `next` 인자는 흔한 실수의 원인이라 RFC를 거쳐 제거 대상이 되었고, 반환값 방식으로 결정이 한 번만 나게 됐다.

## 다른 선택지와 기준
- `beforeEnter` 대신 라우트 `meta` 필드 + 전역 가드로 비슷한 동작을 만들 수 있다. 여러 라우트에 같은 규칙을 걸 때는 meta 쪽이 관리하기 쉽다.
- 인증은 이른 `beforeEach`, 권한 요청·데이터 준비처럼 무거운 일은 `beforeResolve`, 분석 전송·제목 변경은 `afterEach`에서 `failure`가 없을 때 한다.
- Vue 3.3부터 가드 안에서 `inject()`를 쓸 수 있어 `app.provide()` 값이나 Pinia 스토어를 읽을 수 있다.

## 위험
- `beforeEnter`는 다른 라우트에서 들어올 때만 실행된다. `/users/2`에서 `/users/3`처럼 params·query·hash만 바뀌면 다시 불리지 않는다.
- `beforeRouteEnter`는 인스턴스가 만들어지기 전이라 `this`가 없다.
- `next`를 선언만 하고 호출하지 않으면 값을 반환해도 이동이 실패하거나 끝나지 않는다.
- `__VUE_OPTIONS_API__`를 `false`로 두면 옵션 API 가드는 호출되지 않는다.

## example

```js
// router/index.js
router.beforeEach((to) => {
  const auth = useAuthStore();
  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    return { name: "login", query: { redirect: to.fullPath } };
  }
});
```

```js
// 라우트 정의
const routes = [{ path: "/analyses", component: AnalysisList, meta: { requiresAuth: true } }];
```

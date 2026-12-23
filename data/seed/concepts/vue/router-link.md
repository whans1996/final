---
name: RouterLink와 이름 있는 라우트
category: vue
difficulty: BEGINNER
reference: https://router.vuejs.org/guide/
prereq: 라우트와 동적 매칭 (Vue Router)
---

## summary

RouterLink는 Vue Router가 제공하는 링크 컴포넌트이고, RouterView는 현재 URL에 맞는 화면 컴포넌트를 그리는 자리다. 일반 a 태그 대신 RouterLink를 쓰면 페이지를 새로 불러오지 않고 URL만 바꿔 화면을 옮긴다.

## body

## 핵심
- `createRouter({ history, routes })`로 라우터를 만들고, `routes`에 URL 경로(`path`)와 보여 줄 컴포넌트(`component`)를 짝지어 적는다.
- `app.use(router)`는 `mount()`보다 먼저 호출한다. 이때 RouterLink·RouterView가 전역 등록되고 `$router`·`$route`가 생긴다.
- `<RouterLink to="/about">`는 a 태그와 달리 페이지를 다시 불러오지 않고 URL을 바꾸며, URL 만들기와 인코딩도 맡는다.
- `<RouterView />`가 현재 경로에 해당하는 컴포넌트를 그린다. 어디에 두어도 되지만 앱 어딘가에는 꼭 있어야 한다.
- 코드에서 이동할 때는 `useRouter()`로 얻은 라우터의 `push()`를 쓰고, 현재 경로 정보는 `useRoute()`로 읽는다.

## 주의
- RouterView를 빼먹으면 라우트를 정의해도 아무 화면도 그려지지 않는다.
- `createMemoryHistory()`는 브라우저 URL을 무시하므로 실제 앱에서는 보통 `createWebHistory()`나 `createWebHashHistory()`를 쓴다.
- 앱 안 이동은 `<a href>` 대신 RouterLink로 쓰는 편이 좋다. a 태그는 서버에서 페이지를 다시 불러온다.

## summary-beginner

RouterLink는 앱 안에서 화면을 옮겨 주는 "엘리베이터 버튼"이고, RouterView는 문이 열리면 그 층의 화면이 나타나는 "자리"예요. 건물 밖으로 나갔다 들어오지 않고 화면만 바꿔요.

## summary-junior

`<RouterLink to="...">`로 링크를 만들면 Vue Router가 페이지를 다시 불러오지 않고 URL을 바꾸고, `<RouterView />`가 그 경로에 매핑된 컴포넌트를 렌더링한다. 코드에서는 `useRouter().push()`로 이동한다.

## summary-senior

라우팅을 Vue 컴포넌트 시스템 위에 올려 URL과 화면을 선언적으로 잇는다. 링크 생성·인코딩을 RouterLink에 맡겨 일관성을 얻는 대신, 앱 전체가 라우터 플러그인 등록과 history 모드 선택에 의존하게 된다.

## body-beginner

큰 건물의 엘리베이터를 떠올려 보세요. 버튼(RouterLink)을 누르면 건물 밖으로 나갔다 다시 들어오지 않고 원하는 층(화면)으로 바로 가요. 문이 열리는 자리(RouterView)에 그 층의 모습이 보여요. 보통 웹 링크인 a 태그는 페이지 전체를 서버에서 다시 받아 오지만, RouterLink는 주소만 바꾸고 필요한 화면만 갈아 끼워요.

## 용어
- **라우터(router)**: 주소(URL)에 따라 어떤 화면을 보여 줄지 정하는 안내원이에요.
- **라우트(route)**: "이 주소면 이 화면"이라는 규칙 한 줄이에요.
- **RouterLink**: 화면을 옮기는 링크를 만드는 Vue Router 컴포넌트예요.
- **RouterView**: 지금 주소에 맞는 화면이 그려지는 자리예요.
- **SPA**: 페이지를 새로 불러오지 않고 한 페이지 안에서 화면을 바꾸는 웹앱이에요.

## 언제 보게 되나
AI가 만든 Vue 프로젝트의 `App.vue`에서 메뉴 링크와 `<RouterView />`를 보게 돼요. 로그인 버튼을 누른 뒤 다른 화면으로 보내는 코드에서는 `router.push()`를 만나요.

## body-junior

## 핵심
- 라우터는 `createRouter({ history, routes })`로 만든다. `routes`의 각 항목은 `path`와 `component`를 가지며, 그 컴포넌트가 RouterView에 그려진다.
- RouterLink·RouterView는 전역 등록되므로 따로 import하지 않아도 되지만, 원하면 `import { RouterLink } from 'vue-router'`로 지역 등록할 수 있다.
- 템플릿에서는 `$route.fullPath`로 현재 경로를, `$router`로 라우터를 쓴다. `<script setup>`에서는 `this`가 없으므로 `useRoute()`·`useRouter()`를 쓴다.
- `to`에는 경로 문자열 외에 `{ name: 'about' }`처럼 라우트 이름을 담은 객체를 줄 수도 있다. 이름으로 링크를 만들면 경로 문자열을 여러 곳에 흩어 쓰지 않아도 된다.

## 순서
1. `createRouter()`로 라우터 인스턴스를 만든다.
2. `createApp(App).use(router)`로 플러그인을 등록한다. 이때 RouterLink·RouterView 전역 등록, `$router`·`$route` 추가, 컴포저블 사용 준비, 첫 경로 해석이 일어난다.
3. `mount('#app')`으로 앱을 띄운다.

문서는 대부분의 Vue 플러그인처럼 `use()`를 `mount()`보다 먼저 호출해야 한다고 적는다. 2단계의 전역 등록과 첫 경로 해석이 앱을 띄우기 전에 끝나 있도록 이 순서를 지키기를 권한다.

## 주의
- 템플릿에서 `$router`(라우터)와 `$route`(현재 경로)는 r 한 글자 차이라 헷갈리기 쉽다.
- in-DOM 템플릿에서는 kebab-case만 쓰고 셀프 클로징이 안 되므로 `<router-view></router-view>`로 쓴다.

## body-senior

## 설계 의도
Vue Router는 Vue의 컴포넌트 시스템 위에 만들어져서, 라우트 설정은 "URL 경로 → 컴포넌트" 표로 끝나고 화면 전환은 RouterView 한 곳에 모인다. RouterLink가 URL 생성과 인코딩을 맡기 때문에 링크를 문자열로 직접 조립하는 코드를 줄일 수 있다.

## 다른 선택지와 기준
- history 모드는 `createWebHistory()`, `createWebHashHistory()`, `createMemoryHistory()` 중에서 고른다. 메모리 history는 브라우저 URL을 무시하고 자체 URL을 쓰므로 Playground 같은 환경에 맞고, 실제 앱에는 보통 앞의 둘을 쓴다.
- 라우터 접근은 ES 모듈에서 내보낸 인스턴스를 직접 import하는 방법과, 컴포넌트 안에서 `useRouter()`·`this.$router`로 얻는 방법이 있다. 컴포넌트 밖 모듈에서는 직접 import가 맞는 경우도 있다.
- 번들러와 SFC 없이 전역 빌드로도 쓸 수 있으며, 그때는 `VueRouter` 전역 객체에서 `createRouter`를 꺼낸다.

## 위험
RouterView가 어디에도 없으면 라우터는 아무것도 렌더링하지 않는다. 레이아웃을 쪼개며 RouterView를 옮길 때 빠뜨리지 않았는지 확인하는 편이 좋다.

## example

```js
// router/index.js
import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import AboutView from '../views/AboutView.vue'

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: HomeView },
    { path: '/about', name: 'about', component: AboutView },
  ],
})

// main.js: use()를 mount()보다 먼저
// createApp(App).use(router).mount('#app')
```

```vue
<!-- App.vue -->
<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

function goAbout() {
  router.push('/about')
}
</script>

<template>
  <nav>
    <RouterLink to="/">홈</RouterLink>
    <RouterLink :to="{ name: 'about' }">소개</RouterLink>
    <button type="button" @click="goAbout">소개로 이동</button>
  </nav>
  <p>현재 경로: {{ $route.fullPath }}</p>
  <main>
    <RouterView />
  </main>
</template>
```

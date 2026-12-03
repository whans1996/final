---
name: 라우트 지연 로딩 (동적 import)
category: vue
difficulty: JUNIOR
reference: https://router.vuejs.org/guide/advanced/lazy-loading.html
---

## summary

라우트 지연 로딩은 `component: () => import('./views/X.vue')`처럼 화면 컴포넌트를 동적 import로 적어, 그 라우트에 처음 들어갈 때 불러오게 하는 방법이다. 번들을 라우트별 청크로 나눠 첫 로딩을 가볍게 한다.

## body

## 핵심
- 정적 `import UserDetails from ...` 대신 `const UserDetails = () => import(...)`로 바꾸면 된다. 라우트 정의 안에 바로 적어도 된다.
- `component`(와 `components`) 옵션은 컴포넌트의 Promise를 반환하는 함수를 받는다. 처음 들어갈 때만 가져오고 그 뒤에는 캐시된 것을 쓴다.
- Vite나 webpack 같은 번들러를 쓰면 동적 import만으로 코드 분할이 자동으로 된다.
- 같은 라우트 아래 컴포넌트를 한 번의 요청으로 받고 싶으면 같은 청크로 묶는다 (Vite는 `manualChunks`).

## 주의
- `defineAsyncComponent`로 만든 비동기 컴포넌트를 라우트 컴포넌트로 쓰지 않는다. 라우트 컴포넌트에는 `() => import()` 함수를 그대로 준다.
- 함수형 컴포넌트를 라우트 컴포넌트로 쓰려면 `displayName`을 붙여 지연 로딩 함수와 구분되게 한다.

## summary-beginner

모든 화면을 처음부터 한꺼번에 받지 않고, 사용자가 그 화면에 처음 들어갈 때 그 화면만 받아 오게 하는 방법이에요. 첫 화면이 더 빨리 떠요.

## summary-junior

라우트의 `component`에 `() => import('./views/X.vue')`처럼 Promise를 반환하는 함수를 주면, Vue Router가 첫 진입 때만 불러와 캐시한다. 번들러가 이 동적 import를 보고 별도 청크로 나눈다.

## summary-senior

라우트 단위로 코드를 나눠 첫 번들 크기를 줄이는 대신, 화면에 처음 들어갈 때 청크 요청이 하나 더 생긴다. 함께 쓰이는 화면은 같은 청크로 묶어 요청 수와 청크 크기 사이에서 균형을 잡는다.

## body-beginner

뷔페 대신 주문하면 그때 나오는 식당을 떠올려 보세요. 뷔페는 모든 음식을 미리 차려 두느라 문을 여는 데 오래 걸리지만, 주문식은 손님이 고른 음식만 만들어 내요. 라우트 지연 로딩도 앱의 모든 화면 코드를 처음에 다 받는 대신, 사용자가 어떤 화면에 처음 들어갈 때 그 화면 코드만 받아 와요. 한 번 받은 화면은 기억해 두었다가 다시 들어갈 때 그대로 써요.

## 용어
- **번들(bundle)**: 여러 자바스크립트 파일을 묶어 브라우저가 받기 좋게 만든 결과 파일이에요.
- **청크(chunk)**: 번들을 나눈 조각이에요. 필요할 때 따로 받아 와요.
- **동적 import**: `import('./파일')`처럼 실행 중에 필요한 순간 파일을 불러오는 문법이에요.
- **Promise**: "나중에 결과를 줄게"라는 약속 객체예요.

## 언제 보게 되나
AI가 만든 `router/index.js`에서 `component: () => import('@/views/...')` 줄을 보게 돼요. 위쪽에 import 문 없이 화살표 함수로 화면을 적어 둔 모양이라면 지연 로딩이에요.

## body-junior

## 핵심
- `component: () => import('./views/UserDetails.vue')`처럼 쓴다. 함수가 Promise를 반환하기만 하면 되므로 `() => Promise.resolve({ /* 컴포넌트 정의 */ })` 같은 더 복잡한 함수도 된다.
- 문서는 일반적으로 모든 라우트에 동적 import를 쓰는 편이 좋다고 권한다.
- Vite: `vite.config.js`의 `build.rollupOptions.output.manualChunks`에 청크 이름과 파일 목록을 적어 묶는다.
- webpack: `import(/* webpackChunkName: "group-user" */ './UserDetails.vue')`처럼 같은 청크 이름 주석을 달면 같은 비동기 청크로 묶인다.

## 순서
1. 앱이 시작될 때는 라우트 정의만 있고 화면 컴포넌트 코드는 아직 받지 않는다.
2. 사용자가 그 라우트에 처음 들어가면 Vue Router가 함수를 호출해 컴포넌트를 가져온다.
3. 가져온 컴포넌트를 RouterView에 그리고, 다음 진입부터는 캐시된 버전을 쓴다.

2단계가 진입 시점에 있기 때문에 사용자가 가지 않는 화면의 코드는 끝까지 내려받지 않는다.

## 주의
- 라우트 컴포넌트는 그냥 함수여야 한다. 비동기 컴포넌트는 라우트 컴포넌트 안에서 쓰는 것은 괜찮다.
- 라우트 파일 위쪽에 view 컴포넌트의 정적 import가 남아 있지 않은지 확인하기를 권한다. 지연 로딩하려던 화면이 정적 import로 섞이면 나눈 의미가 줄어든다.

## body-senior

## 설계 의도
번들러로 앱을 만들면 JavaScript 번들이 커져 페이지 로드 시간에 영향을 준다. 라우트별로 청크를 나누고 방문할 때만 불러오면 더 효율적이라는 것이 이 기능의 출발점이다. Vue Router는 별도 API를 만들지 않고 "Promise를 반환하는 함수"라는 약속만 정해, 동적 import와 번들러의 코드 분할에 그대로 올라탔다.

## 다른 선택지와 기준
- 라우트마다 청크를 따로 두는 것이 기본이고, 같은 라우트 아래 중첩된 화면들을 한 번의 요청으로 받고 싶으면 같은 청크로 묶는다. Vite는 `manualChunks`, webpack은 `webpackChunkName` 주석을 쓴다.
- Vue의 비동기 컴포넌트(`defineAsyncComponent`)는 비슷해 보이지만 별개 기능이다. 라우트 단위 분할은 라우트 함수로, 화면 안 일부 분할은 비동기 컴포넌트로 나눠 쓴다.

## 위험
- 라우트 컴포넌트 자리에 함수를 받기 때문에, Vue Router는 함수형 컴포넌트와 지연 로딩 함수를 구분할 방법이 필요하다. 그래서 함수형 컴포넌트를 라우트 컴포넌트로 쓰려면 `displayName`을 붙여야 한다. 흔한 경우는 아니지만 이 규칙을 모르면 원인을 찾기 어렵다.

## example

```js
// router/index.js
import { createRouter, createWebHistory } from 'vue-router'

// 정적 import 대신 Promise를 반환하는 함수로 적는다
const UserDetails = () => import('../views/UserDetails.vue')

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/users/:id', component: UserDetails },
    // 라우트 정의 안에 바로 적어도 된다
    { path: '/users/:id/dashboard', component: () => import('../views/UserDashboard.vue') },
    { path: '/users/:id/edit', component: () => import('../views/UserProfileEdit.vue') },
  ],
})
```

```js
// vite.config.js: 사용자 화면 셋을 같은 청크(group-user)로 묶는다
import { defineConfig } from 'vite'

export default defineConfig({
  build: {
    rollupOptions: {
      output: {
        manualChunks: {
          'group-user': [
            './src/views/UserDetails',
            './src/views/UserDashboard',
            './src/views/UserProfileEdit',
          ],
        },
      },
    },
  },
})
```

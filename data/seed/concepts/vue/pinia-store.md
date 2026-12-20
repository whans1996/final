---
name: Pinia 스토어
category: vue
difficulty: BEGINNER
reference: https://pinia.vuejs.org/core-concepts/
prereq: 반응성 (ref·reactive)
---

## summary

Pinia는 Vue의 공식 상태 관리 라이브러리다. 로그인 사용자처럼 여러 화면이 함께 쓰는 상태를 스토어 하나에 모아 두고 어디서나 읽고 바꾼다.

## body

## 핵심
- `defineStore("이름", ...)`로 정의한다. state(상태), getters(계산 값), actions(상태를 바꾸는 함수, API 호출)로 구성된다.
- setup 문법을 쓰면 `ref`가 state, `computed`가 getter, 함수가 action이 된다.
- 컴포넌트에서 `useXxxStore()`로 꺼내 쓴다.

## 주의
- 한 화면에서만 쓰는 상태까지 스토어에 넣으면 흐름이 복잡해진다.
- 새로고침하면 스토어 상태는 사라진다. 유지가 필요한 값(토큰 등)은 저장 위치와 보안을 따로 결정한다.

## summary-beginner

Pinia 스토어는 여러 화면이 함께 쓰는 정보를 넣어 두는 "공용 게시판"이에요. 어느 화면에서든 같은 게시판을 꺼내 읽고 고칠 수 있어요.

## summary-junior

`defineStore(id, options | setupFn)`로 스토어를 정의하고, 컴포넌트의 `<script setup>`에서 `useXxxStore()`를 호출해 state·getters·actions에 접근한다.

## summary-senior

Pinia는 옵션 스토어(쉬움)와 setup 스토어(유연함) 두 문법을 함께 둔다. setup 스토어는 watcher·컴포저블을 자유롭게 쓰는 대신 비공개 state를 가질 수 없고 SSR에서 복잡해진다.

## body-beginner

학교 교실 앞 게시판을 떠올려 보세요. 시간표나 공지처럼 모두가 알아야 하는 정보는 각자 공책에 따로 적지 않고 게시판 하나에 붙여 둬요. 누군가 공지를 바꾸면 모두가 바뀐 공지를 보게 되죠. Pinia 스토어가 바로 이 게시판이에요. 로그인한 사용자 정보, 장바구니처럼 여러 화면이 함께 보는 값을 한곳에 모아 둬요.

## 용어
- 스토어: 공유할 상태와 그 상태를 다루는 함수를 묶은 단위
- state: 스토어가 들고 있는 데이터
- getters: state로 계산한 값 (컴포넌트의 computed와 비슷함)
- actions: state를 바꾸는 함수 (컴포넌트의 메서드와 비슷함)

## 언제 보게 되나
AI가 만든 Vue 프로젝트의 `stores/` 폴더에 `useAuthStore`, `useCartStore`처럼 `use…Store` 이름의 파일이 있다면 Pinia 스토어예요. 화면에서는 `const store = useCounterStore()`처럼 꺼내 써요.

## body-junior

## 핵심
- `defineStore()`의 첫 인자는 앱 전체에서 고유한 id다. Pinia가 이 id로 스토어를 devtools에 연결한다. 반환 함수 이름은 `use`와 `Store`로 감싸는 것이 관례다.
- 두 번째 인자는 옵션 객체(`state`·`getters`·`actions`) 또는 setup 함수다.
- setup 스토어에서는 `ref()`가 state, `computed()`가 getter, 함수가 action이 된다. state는 모두 반환해야 Pinia가 state로 인식한다.
- 스토어마다 파일을 따로 두면 번들러 코드 분할과 TypeScript 추론을 얻는다.

## 순서
1. `defineStore()`는 정의만 한다. 이 시점에는 스토어가 만들어지지 않는다.
2. 컴포넌트 `<script setup>`(또는 `setup()`)에서 `useCounterStore()`를 처음 호출할 때 스토어가 생성된다.
3. 반환된 `store`에서 state·getters·actions를 바로 쓴다. `reactive`로 감싼 객체라 getter에 `.value`를 붙이지 않는다.

## 주의
- `const { name, doubleCount } = store`처럼 구조 분해하면 반응성이 끊겨 값이 처음 값에 고정된다. state·getter는 `storeToRefs(store)`로 꺼내고, action은 스토어에 바인딩되어 있어 그대로 구조 분해해도 된다.
- 옵션 스토어의 action 안에서는 `this.count++`처럼 `this`로 state에 접근한다.

## body-senior

## 설계 의도
Pinia는 Vue의 옵션 API·컴포지션 API 구분을 그대로 가져와 두 문법을 둔다. 옵션 스토어는 다루기 쉽고, setup 스토어는 스토어 안에서 watcher를 만들고 컴포저블을 자유롭게 쓸 수 있어 더 유연하다. 문서는 어느 쪽이 정답이라 하지 않고 익숙한 쪽을 고르라고 한다.

## setup 스토어의 대가
- 비공개 state를 둘 수 없다. state를 일부만 반환하거나 readonly로 만들면 SSR, devtools, 플러그인이 깨진다.
- 컴포저블을 쓰면 SSR에서 복잡해진다.
- `inject()`나 `useRoute()`로 앱 수준에서 제공된 값을 읽을 수 있지만, route나 주입값은 스토어 소유가 아니므로 반환하지 않는다. 컴포넌트에서 직접 `useRoute()`·`inject()`로 읽으면 된다.

## 고르는 기준
- 팀이 옵션 API에 익숙하고 스토어 로직이 단순하면 옵션 스토어.
- 스토어 안에서 다른 상태를 감시하거나 기존 컴포저블을 재사용해야 하면 setup 스토어.
- 아직 setup 컴포넌트를 쓰지 않는 코드에서는 map 헬퍼로 Pinia를 쓸 수 있다.

## 위험
스토어가 `reactive` 객체라는 점을 놓치고 구조 분해하면 화면이 갱신되지 않는 버그가 조용히 생긴다.

## diagram
flowchart LR
  A[컴포넌트 A] -->|액션 호출| S[(Pinia 스토어)]
  B[컴포넌트 B] -->|액션 호출| S
  S -->|상태 변경| ST[state]
  ST --> G[getters 계산]
  G --> A
  G --> B

## practice
- 여러 화면이 함께 쓰는 값(로그인 사용자, 장바구니)만 스토어에 두고, 한 화면 안 값은 컴포넌트에 둔다.
- API 호출과 상태 변경은 액션에 모아 컴포넌트는 호출만 하게 한다.
- 스토어에서 값을 꺼내 구조 분해할 때는 storeToRefs를 쓴다.
- 새로고침에도 남겨야 하는 값만 따로 저장하고, 스토어 전체를 저장하지 않는다.

## interview
- **Q. Pinia는 왜 쓰나요?**
  - 여러 컴포넌트가 공유하는 상태를 한 곳에 두고 같은 규칙으로 읽고 바꾸기 위해서다.
- **Q. state·getters·actions는 각각 무엇인가요?**
  - 상태 데이터, 상태에서 계산한 값, 상태를 바꾸는 동작이다.
- **Q. 모든 상태를 스토어에 넣으면 안 되는 이유는요?**
  - 전역이 되면 어디서 바뀌는지 추적하기 어렵고 결합이 커지므로 공유가 필요한 것만 둔다.

## example

```js
// stores/auth.js
import { defineStore } from "pinia";
import { ref, computed } from "vue";
```

```js
export const useAuthStore = defineStore("auth", () => {
  const user = ref(null);
  const isLoggedIn = computed(() => user.value !== null);

  async function login(email, password) {
    const res = await api.post("/api/auth/login", { email, password });
    user.value = res.data.user;
  }

  function logout() {
    user.value = null;
  }

  return { user, isLoggedIn, login, logout };
});
```

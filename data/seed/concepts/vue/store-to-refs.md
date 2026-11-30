---
name: storeToRefs
category: vue
difficulty: JUNIOR
reference: https://pinia.vuejs.org/core-concepts/#Destructuring-from-a-Store
---

## summary

Pinia 스토어를 구조 분해하면 반응성이 끊긴다. storeToRefs로 state와 getter를 ref로 꺼내면 반응성을 유지한 채 구조 분해할 수 있다.

## body

## 핵심
- `const { user } = useAuthStore()`는 그 순간의 값만 복사한다. 이후 변경이 화면에 반영되지 않는다.
- `const { user } = storeToRefs(store)`는 ref를 돌려주므로 반응성이 유지된다.
- action(함수)은 `storeToRefs`로 꺼내지 않고 스토어에서 직접 구조 분해한다.

## 주의
"로그인했는데 헤더가 안 바뀐다" 같은 버그의 흔한 원인이다.

## summary-beginner

storeToRefs는 Pinia 스토어에서 값을 꺼낼 때 "실시간 연결선"을 함께 붙여 주는 도구예요. 그냥 꺼내면 사진처럼 그 순간 값만 남지만, 이걸 쓰면 계속 최신 값을 봐요.

## summary-junior

`storeToRefs(store)`는 스토어의 반응형 속성(state·getter)마다 ref를 만들어 돌려준다. 그래서 `const { name } = storeToRefs(store)`로 구조 분해해도 반응성이 유지된다. action은 스토어에서 바로 꺼낸다.

## summary-senior

스토어를 `reactive` 객체로 둬 `.value` 없는 접근을 얻은 대신 구조 분해가 막혔다. `storeToRefs()`는 그 대가를 반응형 속성만 ref로 바꿔 메우고, action·비반응형 속성은 일부러 건너뛴다.

## body-beginner

축구 경기 전광판을 떠올려 보세요. 전광판을 사진으로 찍어 두면 그 순간 점수만 남고, 골이 들어가도 사진 속 점수는 그대로예요. 반대로 전광판에 연결된 작은 화면을 하나 달아 두면 골이 들어갈 때마다 같이 바뀌죠.

Pinia 스토어에서 `const { name } = store`처럼 값을 꺼내는 것은 사진을 찍는 것과 같아요. 처음 값에 멈춰 버려요. `storeToRefs(store)`로 꺼내면 연결된 화면처럼 스토어 값이 바뀔 때 함께 바뀌어요.

## 용어
- 구조 분해: `const { a, b } = obj`처럼 객체에서 여러 값을 한 번에 꺼내는 문법
- ref: 값을 감싸 Vue가 변화를 지켜볼 수 있게 만든 상자
- action: 스토어 값을 바꾸는 함수

## 언제 보게 되나
AI가 만든 컴포넌트에서 `const { user, isLoggedIn } = storeToRefs(authStore)` 같은 줄을 자주 봐요. "로그인했는데 화면이 안 바뀐다"는 버그가 나면 스토어를 그냥 구조 분해했는지 먼저 확인해 보세요.

## body-junior

## 핵심
- `useXxxStore()`가 돌려주는 스토어는 `reactive`로 감싼 객체다. setup의 props처럼 바로 구조 분해하면 반응성이 끊긴다.
- `storeToRefs(store)`는 모든 반응형 속성에 대해 ref를 만든다. 플러그인이 추가한 속성도 포함된다.
- action과 비반응형 속성(ref도 reactive도 아닌 값)은 건너뛴다.
- action은 스토어에 바인딩되어 있으므로 `const { increment } = store`처럼 스토어에서 직접 구조 분해해도 된다.

## 순서
1. `const store = useCounterStore()`로 스토어를 먼저 얻는다. 이 호출 전에는 스토어가 만들어지지 않는다.
2. `const { name, doubleCount } = storeToRefs(store)`로 state·getter를 ref로 꺼낸다.
3. `const { increment } = store`로 action을 꺼낸다.

state와 action을 따로 꺼내는 이유는 `storeToRefs()`가 action을 반환하지 않기 때문이다.

## 주의
- `const { name, doubleCount } = store`로 꺼내면 `name`은 처음 값, `doubleCount`는 처음 계산값에 고정된다. 이후 `store.increment()`를 불러도 바뀌지 않는다.
- 꺼낸 값은 ref이므로 스크립트에서는 `.value`로 읽는다. 템플릿에서는 자동 언래핑된다.

## body-senior

## 설계 의도
Pinia는 스토어를 `reactive` 객체로 감싸 getter에도 `.value`를 붙이지 않게 했다. 그 대가로 Vue의 `reactive()`가 가진 구조 분해 한계를 그대로 물려받았다. `storeToRefs()`는 반응형 속성만 골라 ref로 감싸, 편한 접근과 구조 분해를 함께 쓰게 해 주는 보정 장치다. action을 일부러 빼는 것은 action이 이미 스토어에 바인딩된 함수라 ref로 만들 이유가 없기 때문이다.

## 다른 선택지와 기준
- 구조 분해하지 않고 `store.doubleCount`처럼 스토어에서 직접 읽는다. 쓰는 속성이 적으면 가장 단순하다.
- 하나의 값만 필요하면 `computed(() => store.doubleCount)`로 감싸도 반응형으로 쓸 수 있다.
- 스토어의 state만 쓰고 action은 거의 부르지 않는 컴포넌트라면 `storeToRefs()`가 특히 잘 맞는다.

## 위험
- 구조 분해로 반응성이 끊겨도 오류가 나지 않아 조용히 화면이 멈춘다.
- setup 스토어에서 반환하지 않은 값이나 ref·reactive가 아닌 값은 `storeToRefs()` 결과에 나오지 않는다.

## example

```vue
<script setup>
import { storeToRefs } from "pinia";
import { useAuthStore } from "@/stores/auth";

const store = useAuthStore();
const { user, isLoggedIn } = storeToRefs(store); // 반응성 유지
const { logout } = store;                         // 액션은 그대로
</script>

<template>
  <span v-if="isLoggedIn">{{ user.nickname }}</span>
  <button v-if="isLoggedIn" @click="logout">로그아웃</button>
</template>
```

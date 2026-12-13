---
name: storeToRefs
category: vue
difficulty: JUNIOR
reference: https://pinia.vuejs.org/core-concepts/#Destructuring-from-a-Store
prereq: Pinia 스토어, 구조 분해 할당과 전개 구문
---

## summary

Pinia 스토어를 구조 분해하면 반응성이 끊긴다. storeToRefs로 state와 getter를 ref로 꺼내면 반응성을 유지한 채 구조 분해할 수 있다.

## body

## 핵심
- `const { user } = useAuthStore()`는 그 순간의 값만 복사한다. 이후 변경이 화면에 반영되지 않는다.
- `const { user } = storeToRefs(store)`는 ref를 돌려주므로 반응성이 유지된다.
- action(함수)은 `storeToRefs`로 꺼내지 않고 스토어에서 직접 구조 분해한다.

## 주의
- 스토어를 그대로 구조 분해한 값은 처음 값에 고정되어, 이후 action을 불러 스토어가 바뀌어도 따라 바뀌지 않는다.

## summary-beginner

storeToRefs는 Pinia 스토어에서 값을 꺼내면서도 반응성을 지켜 주는 도구예요. 스토어를 그냥 구조 분해하면 반응성이 끊겨 처음 값에 멈춰 버려요.

## summary-junior

`storeToRefs(store)`는 스토어의 반응형 속성(state·getter)마다 ref를 만들어 돌려준다. 그래서 `const { name } = storeToRefs(store)`로 구조 분해해도 반응성이 유지된다. action은 스토어에서 바로 꺼낸다.

## summary-senior

스토어를 `reactive`로 감싸 getter에 `.value`를 쓰지 않게 한 대신, setup의 props처럼 구조 분해할 수 없게 되었다. `storeToRefs()`는 그 대가를 반응형 속성만 ref로 바꿔 메우고, action·비반응형 속성은 일부러 건너뛴다.

## body-beginner

Pinia 스토어에서 `const { name } = store`처럼 값을 꺼내면 반응성이 끊겨요. 나중에 스토어 값이 바뀌어도 꺼낸 `name`은 처음 값 그대로예요. 전광판을 사진으로 찍어 두면 골이 들어가도 사진 속 점수는 그대로인 것과 비슷하다고 생각하면 쉬워요.

`storeToRefs(store)`로 꺼내면 반응성이 유지돼서, 스토어 값이 바뀔 때 꺼낸 값도 함께 바뀌어요. 값을 바꾸는 메서드인 action은 `storeToRefs` 없이 스토어에서 바로 꺼내도 돼요.

## 용어
- 구조 분해: `const { name, doubleCount } = store`처럼 스토어에서 여러 속성을 한 번에 꺼내는 것이에요. 스토어에 그대로 쓰면 반응성이 끊겨요.
- ref: `storeToRefs`가 스토어의 반응형 속성마다 만들어 주는 값이에요. 반응성을 유지한 채 꺼낼 수 있게 해 줘요.
- action: 스토어의 메서드예요. 스토어에 바인딩되어 있어서 바로 구조 분해해도 돼요.

## 언제 보게 되나
컴포넌트에서 스토어 값이 화면에 반영되지 않으면, 스토어를 `storeToRefs` 없이 구조 분해했는지부터 확인해 보세요.

## body-junior

## 핵심
- `useXxxStore()`가 돌려주는 스토어는 `reactive`로 감싼 객체다. setup의 props처럼 바로 구조 분해하면 반응성이 끊긴다.
- `storeToRefs(store)`는 모든 반응형 속성에 대해 ref를 만든다. 플러그인이 추가한 속성도 포함된다.
- action과 비반응형 속성(ref도 reactive도 아닌 값)은 건너뛴다.
- action은 스토어에 바인딩되어 있으므로 `const { increment } = store`처럼 스토어에서 직접 구조 분해해도 된다.

## 순서
1. `const store = useCounterStore()`로 스토어를 먼저 얻는다. 스토어는 컴포넌트 `<script setup>` 안에서 `use...Store()`를 호출해야 만들어진다.
2. `const { name, doubleCount } = storeToRefs(store)`로 state·getter를 ref로 꺼낸다.
3. `const { increment } = store`로 action을 꺼낸다.

state와 action을 따로 꺼내는 이유는 `storeToRefs()`가 action을 반환하지 않기 때문이다.

## 주의
- `const { name, doubleCount } = store`로 꺼내면 `name`은 처음 값, `doubleCount`는 처음 계산값에 고정된다. 이후 `store.increment()`를 불러도 바뀌지 않는다.

## body-senior

## 설계 의도
Pinia는 스토어를 `reactive` 객체로 감싸 getter에도 `.value`를 붙이지 않게 했다. 그 대가로 Vue의 `reactive()`가 가진 구조 분해 한계를 그대로 물려받았다. `storeToRefs()`는 반응형 속성만 골라 ref로 감싸, 편한 접근과 구조 분해를 함께 쓰게 해 주는 보정 장치다. action을 일부러 빼는 것은 action이 이미 스토어에 바인딩된 함수라 ref로 만들 이유가 없기 때문이다.

## 다른 선택지와 기준
- 구조 분해하지 않고 `store.doubleCount`처럼 스토어에서 직접 읽는다. 쓰는 속성이 몇 개뿐이라면 이쪽이 읽기 쉬운 편이다.
- `computed(() => store.doubleCount)`처럼 computed로 감싸 꺼내도 반응형이 유지된다.
- 문서는 `storeToRefs()`가 스토어에서 state만 쓰고 action은 부르지 않을 때 유용하다고 설명한다.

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

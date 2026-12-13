---
name: v-model과 defineModel
category: vue
difficulty: BEGINNER
reference: https://ko.vuejs.org/guide/components/v-model
prereq: 반응성 (ref·reactive), props와 emit
---

## summary

v-model은 입력 값과 상태를 양방향으로 묶는다. Vue 3.4부터 자식 컴포넌트는 defineModel() 한 줄로 부모의 v-model을 받을 수 있다.

## body

## 핵심
- 기본 요소: `<input v-model="keyword">`는 값 표시(`:value`)와 입력 이벤트(`@input`)를 한 번에 처리한다.
- 수식어: `v-model.trim`(앞뒤 공백 제거), `v-model.number`(숫자 변환), `v-model.lazy`(change 시점에 반영).
- 컴포넌트: 자식에서 `const model = defineModel()`을 선언하면, 부모의 `v-model` 값을 읽고 `model.value = ...`로 바꿀 수 있다.
- 여러 값을 묶으려면 이름을 붙인다: 부모 `v-model:title`, 자식 `defineModel("title")`.

## 최신 문법
3.4 이전에는 자식이 `modelValue` prop과 `update:modelValue` 이벤트를 직접 선언해야 했다. AI 코드에서 이 방식이 보이면 예전 문법이다(지금도 동작한다).

## 주의
- 같은 상태를 여러 컴포넌트가 v-model로 고치면 흐름을 추적하기 어렵다. 공유 상태는 스토어로 옮긴다.

## summary-beginner

v-model은 입력 칸과 변수를 "양쪽으로 이어 붙이는 끈"이에요. 칸에 글자를 쓰면 변수가 바뀌고, 변수를 바꾸면 칸에 보이는 값도 바뀌어요.

## summary-junior

`v-model`은 값 바인딩과 업데이트 이벤트를 합친 문법이다. 컴포넌트에서는 `modelValue` prop과 `update:modelValue` 이벤트로 확장되며, 3.4부터 자식은 `defineModel()`이 돌려주는 ref로 이를 처리한다.

## summary-senior

`defineModel()`은 prop + emit 보일러플레이트를 컴파일러 매크로로 감춘 설계다. 코드는 짧아지지만 내부가 단방향 prop과 이벤트라는 사실이 가려져, 기본값 때문에 부모와 자식이 어긋나는 함정이 생긴다.

## body-beginner

무전기 두 대를 떠올려 보세요. 한쪽에서 말하면 다른 쪽에서 들리고, 반대쪽에서 말해도 똑같이 전해지죠. `v-model`은 입력 칸과 변수 사이에 이런 무전기를 놓는 것과 같아요. 사용자가 입력 칸에 글자를 치면 변수가 바뀌고, 코드에서 변수를 바꾸면 입력 칸의 글자도 바뀌어요.

직접 만든 입력 컴포넌트에도 `v-model`을 쓸 수 있어요. 부모가 `<Child v-model="countModel" />`처럼 연결하면, 자식은 `defineModel()` 한 줄로 그 값을 받아 읽고 바꿀 수 있어요.

## 용어
- 양방향 바인딩: 값이 화면에서 변수로, 변수에서 화면으로 두 방향 모두 흐르는 것
- 매크로: 컴파일할 때 더 긴 코드로 바뀌는 특별한 함수 (`defineModel` 등)
- 수식어: `v-model.trim`처럼 점 뒤에 붙여 동작을 조금 바꾸는 표시

## 언제 보게 되나
로그인·검색·글쓰기 폼처럼 입력이 있는 화면에서 거의 항상 봐요. AI가 만든 입력 컴포넌트 안에 `const model = defineModel()`이 있다면 부모의 `v-model`을 받는 컴포넌트예요.

## body-junior

## 핵심
- 네이티브 `<input v-model="searchText">`는 `:value="searchText"`와 `@input="searchText = $event.target.value"`로 확장된다.
- 컴포넌트에서는 `:model-value`와 `@update:model-value`로 확장된다.
- `defineModel()`이 반환하는 ref의 `.value`는 부모 값과 동기화되고, 자식이 바꾸면 부모 값도 업데이트된다. 이 ref를 다시 네이티브 input의 `v-model`에 넘길 수 있다.
- prop 옵션을 그대로 받는다: `defineModel({ required: true })`, `defineModel({ default: 0 })`.
- 인자: 부모 `v-model:title`, 자식 `defineModel('title')`. 여러 개를 묶어 다중 바인딩을 만든다.

## 순서
1. 부모의 `v-model="foo"`는 `:modelValue="foo"`와 `@update:modelValue`로 컴파일된다.
2. 자식의 `defineModel()`은 `modelValue` prop과 `update:modelValue` 이벤트로 확장된다.
3. 자식이 `model.value`를 바꾸면 이벤트가 발생하고, 부모가 `foo`를 새 값으로 바꾼다.

결국 값을 실제로 바꾸는 쪽은 부모다. 자식은 이벤트로 요청할 뿐이라 props의 단방향 원칙이 지켜진다.

## 주의
- 3.4 이전 코드는 `defineProps(['modelValue'])`와 `defineEmits(['update:modelValue'])`를 직접 쓴다. 같은 동작의 장황한 형태다.
- 배열·객체 기본값은 함수로 감싸 지정한다.

## body-senior

## 설계 의도
컴포넌트 v-model은 결국 prop 하나와 이벤트 하나의 약속이다. 3.4 이전에는 자식이 이를 매번 직접 선언해야 했고, `defineModel()`은 이 패턴을 컴파일러가 대신 만들도록 했다. 그 대가로 내부 확장 결과를 모르면 동작을 오해하기 쉽다.

## 위험
`defineModel({ default: 1 })`처럼 기본값을 두고 부모가 값을 주지 않으면 동기화가 깨질 수 있다. 부모의 `myRef`는 `undefined`인데 자식의 model은 `1`인 상태가 된다. 부모가 항상 값을 넘기는 계약이면 `required: true`가 더 안전하다.

## 다른 선택지와 기준
- 옵션 API에서는 `props: ['modelValue']`, `emits: ['update:modelValue']`를 선언하거나, get은 prop을 돌려주고 set은 이벤트를 emit하는 쓰기 가능한 computed로 구현한다.
- 커스텀 수식어는 `const [model, modifiers] = defineModel()`로 받고, `get`·`set` 옵션에서 값을 변환한다. 3.4 이전에는 `modelModifiers` prop(인자가 있으면 `titleModifiers`처럼 arg + "Modifiers")으로 받는다.
- 여러 필드를 한 컴포넌트에서 묶을 때는 `v-model:first-name`, `v-model:last-name`처럼 인자별 바인딩을 쓴다. 컴포넌트에 추가 옵션이 필요 없다.

## example

```vue
<!-- SearchInput.vue -->
<script setup>
const keyword = defineModel({ type: String, default: "" });
</script>

<template>
  <input v-model.trim="keyword" placeholder="개념 검색" />
</template>
```

```vue
<!-- 부모 -->
<script setup>
import { ref } from "vue";
const keyword = ref("");
</script>

<template>
  <SearchInput v-model="keyword" />
  <p>검색어: {{ keyword }}</p>
</template>
```

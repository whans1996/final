---
name: 템플릿 ref (useTemplateRef)
category: vue
difficulty: JUNIOR
reference: https://ko.vuejs.org/guide/essentials/template-refs
prereq: 생명주기 훅 (onMounted·onUnmounted)
---

## summary

템플릿 ref는 렌더링된 DOM 요소나 자식 컴포넌트 인스턴스에 직접 접근하는 방법이다. 포커스 주기, 스크롤, 차트 라이브러리 연결처럼 DOM을 직접 다뤄야 할 때 쓴다.

## body

## 핵심
- 템플릿에 `ref="이름"`을 붙이고, 스크립트에서 `useTemplateRef("이름")`(Vue 3.5+)으로 가져온다.
- DOM은 마운트 뒤에 생기므로 `onMounted` 이후에 `.value`를 쓴다.
- 자식 컴포넌트는 `<script setup>`이 기본으로 닫혀 있어, 자식이 `defineExpose`로 공개한 것만 접근할 수 있다.

## 최신 문법
3.5 이전에는 `const input = ref(null)`처럼 템플릿의 ref 이름과 **같은 이름의 변수**를 선언하는 방식이었다. 지금도 동작하지만 이름이 우연히 같아서 연결되는 구조라 헷갈리기 쉽다.

## 주의
- 상태로 해결할 수 있는 일(보이기·숨기기, 값 바꾸기)을 DOM 직접 조작으로 하지 않는다. 반응성과 어긋난다.
- `v-if`로 사라진 요소의 ref는 `null`이다.

## summary-beginner

템플릿 ref는 화면에 그려진 특정 요소에 붙이는 "이름표"예요. 이름표를 붙여 두면 스크립트에서 그 요소를 직접 찾아 포커스를 주거나 다른 라이브러리에 넘길 수 있어요.

## summary-junior

템플릿 요소에 `ref="my-input"`을 달고 `useTemplateRef('my-input')`(3.5+)으로 참조를 얻는다. 값은 마운트 뒤에 채워지므로 `onMounted` 이후에 `.value`로 DOM 요소나 자식 인스턴스를 쓴다.

## summary-senior

선언적 렌더링이 가린 DOM에 직접 닿는 탈출구다. 자식 컴포넌트 ref는 강한 결합을 만들기 쉬워, `<script setup>` 자식은 기본 비공개로 두고 `defineExpose`로 연 것만 보이게 했다.

## body-beginner

교실에서 선생님이 "철수야" 하고 이름을 부르면 그 학생을 바로 찾을 수 있죠. Vue는 보통 화면을 알아서 그려 주기 때문에 우리가 요소를 하나하나 찾을 일이 적어요. 그래도 가끔은 특정 요소를 직접 불러야 할 때가 있어요. 화면이 열리자마자 검색창에 커서를 깜빡이게 하거나, 차트 같은 외부 라이브러리에 그릴 자리를 알려 줄 때예요. 이때 요소에 `ref`라는 이름표를 붙이고 스크립트에서 그 이름으로 불러요.

단, 학생이 교실에 들어오기 전에는 이름을 불러도 대답이 없겠죠. 요소도 화면에 붙은 뒤에야 찾을 수 있어요.

## 용어
- DOM 요소: 화면에 실제로 그려진 `<input>`, `<div>` 같은 태그
- 마운트: 컴포넌트가 화면에 붙은 상태
- 참조: 그 요소를 가리키는 값

## 언제 보게 되나
AI가 만든 코드에서 `input.value.focus()`, 스크롤 이동, 차트 초기화 코드 옆에 `ref="..."`가 있다면 템플릿 ref예요.

## body-junior

## 핵심
- `useTemplateRef()`의 첫 인자는 템플릿의 `ref` 값과 같아야 한다. TypeScript에서는 IDE와 `vue-tsc`가 어떤 요소인지 보고 타입을 추론한다.
- 3.5 이전에는 템플릿 `ref` 값과 같은 이름의 `ref(null)` 변수를 선언했다. 옵션 API에서는 `this.$refs.input`으로 읽는다.
- 자식 컴포넌트에 달면 참조는 그 컴포넌트 인스턴스다.
- `v-for` 안에서는 ref 값이 요소 배열이 되고 마운트 뒤에 채워진다.

## 순서
1. 첫 렌더가 일어나는 동안에는 요소가 아직 없어 ref가 `null`(`$refs`는 `undefined`)이다.
2. 마운트가 끝나면 ref에 요소가 들어간다. 그래서 `onMounted` 안에서 `input.value.focus()`를 부른다.
3. `v-if` 등으로 요소가 언마운트되면 다시 `null`이 된다.

이 때문에 `watchEffect`로 ref를 감시한다면 `if (input.value)`로 `null`인 경우를 꼭 처리한다.

## 주의
- 템플릿 표현식에서 ref를 바로 읽으면 첫 렌더에서 비어 있다.
- `v-for` ref 배열은 원본 배열과 같은 순서를 보장하지 않는다. 인덱스로 짝짓지 않는다.
- 자식이 `defineExpose`를 쓴다면 `await` 전에 호출해야 노출된다.

## body-senior

## 설계 의도
Vue의 선언적 렌더링은 대부분의 DOM 조작을 감추지만, 포커스나 서드파티 라이브러리 초기화처럼 직접 접근이 필요한 경우를 위해 `ref`라는 특별한 속성을 남겼다. 3.5의 `useTemplateRef()`는 변수 이름과 템플릿 문자열이 우연히 같아야 연결되던 방식을 명시적인 인자로 바꿨다.

## 컴포넌트 ref의 결합 문제
옵션 API 자식이나 `<script setup>`이 아닌 자식을 참조하면 부모는 자식의 `this`와 같은 인스턴스를 얻어 모든 속성·메서드에 접근한다. 이것은 구현 세부에 강하게 결합된 코드를 만들기 쉽다. 그래서 문서는 컴포넌트 ref를 꼭 필요할 때만 쓰고, 대부분은 props와 emit 인터페이스로 상호작용하라고 권한다. `<script setup>` 자식은 기본 비공개이고, `defineExpose({ a, b })`로 공개한 것만 보인다. 옵션 API에서는 `expose` 옵션으로 같은 제한을 건다.

## 다른 선택지
함수 ref(`:ref="(el) => { ... }"`)는 컴포넌트가 업데이트될 때마다 호출되어 참조를 어디에 저장할지 직접 정한다. 언마운트 시 인자로 `null`을 받으므로 정리 코드를 함께 둘 수 있다. 동적으로 많은 요소를 다루거나 저장 위치를 직접 정해야 할 때 맞다.

## example

```vue
<script setup>
import { useTemplateRef, onMounted } from "vue";

const searchInput = useTemplateRef("search");

onMounted(() => {
  searchInput.value.focus();   // 화면이 열리면 검색창에 포커스
});
</script>

<template>
  <input ref="search" type="search" placeholder="개념 검색" />
</template>
```

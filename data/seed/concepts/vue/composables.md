---
name: 컴포저블
category: vue
difficulty: JUNIOR
reference: https://ko.vuejs.org/guide/reusability/composables
prereq: 반응성 (ref·reactive), 생명주기 훅 (onMounted·onUnmounted)
---

## summary

컴포저블은 상태와 로직을 묶어 여러 컴포넌트에서 재사용하는 함수다. 이름은 보통 use로 시작한다(useFetch, useAuth).

## body

## 핵심
- 안에서 `ref`, `computed`, `watch`, 생명주기 훅을 써서 상태 로직을 캡슐화하고 필요한 값을 반환한다.
- 호출할 때마다 새 상태가 만들어진다. 전역으로 공유할 상태는 상태 관리(Pinia 같은 스토어)로 따로 다룬다.
- 반환할 때 여러 ref를 담은 평범한 객체로 돌려주면 구조 분해해도 반응성이 유지된다.

## 주의
- `<script setup>` 안이나 setup 시점에 동기적으로 호출해야 생명주기 훅이 올바르게 연결된다.

## summary-beginner

컴포저블은 여러 화면에서 똑같이 쓰는 "상태가 있는 기능"을 함수 하나로 꺼내 둔 도구 상자예요. 필요한 컴포넌트가 불러 쓰기만 하면 돼요.

## summary-junior

컴포저블은 `ref`·`watchEffect`·`onMounted` 같은 컴포지션 API로 상태를 가진 로직을 감싸고, 필요한 ref들을 객체로 반환하는 `use`로 시작하는 함수다.

## summary-senior

컴포저블은 믹스인의 속성 출처 불명·이름 충돌·암묵적 결합을 명시적인 인자와 반환값으로 바꾼 설계다. 대신 setup 맥락에서 동기적으로 호출해야 한다는 제약을 받아들인다.

## body-beginner

날짜를 예쁘게 바꾸는 함수처럼 입력을 넣으면 바로 결과가 나오는 함수는 "상태가 없는" 함수예요. 반면 마우스 위치처럼 시간이 지나며 계속 바뀌는 값을 들고 있는 기능은 "상태가 있는" 로직이에요. 컴포저블은 이런 상태 있는 로직을 함수로 꺼내 여러 컴포넌트가 나눠 쓰게 해 줘요.

비유하면 컴포저블은 "조립 키트"예요. 키트를 하나 뜯을 때마다 새 부품 세트가 나오듯, 컴포넌트가 `useMouse()`를 부를 때마다 자기만의 x, y 값을 따로 받아요. 그래서 서로 값을 망가뜨리지 않아요.

## 용어
- 컴포지션 API: `ref`, `onMounted`처럼 함수로 상태와 생명주기를 다루는 Vue의 API 모음
- 상태: 시간이 지나며 바뀌는 값 (마우스 위치, 불러온 데이터 등)
- 부수 효과: 이벤트 리스너 등록, 데이터 불러오기처럼 함수 바깥에 영향을 주는 일

## 언제 보게 되나
AI가 만든 코드에서 `useFetch`, `useAuth`처럼 `use`로 시작하는 함수는 컴포저블인 경우가 많아요. 컴포넌트에서는 `const { data, error } = useFetch(url)`처럼 꺼내 써요.

## body-junior

## 핵심
- 이름은 camelCase로 쓰고 `use`로 시작하는 것이 관례다.
- 안에서 `ref`, `watch`, `watchEffect`, `onMounted`, `onUnmounted` 등 컴포지션 API를 모두 쓸 수 있다.
- 권장 반환 형태는 여러 ref를 담은 평범한 객체다. 그래야 `const { x, y } = useMouse()`처럼 구조 분해해도 반응성이 남는다.
- 인자로 ref나 getter가 올 수 있다면 `toValue()`로 값을 꺼낸다. ref면 `.value`, 함수면 호출 결과, 둘 다 아니면 그대로 돌려준다.

## 순서
1. 컴포넌트의 `<script setup>`(또는 `setup()`)이 실행되며 컴포저블을 동기적으로 호출한다.
2. 컴포저블 안의 `onMounted`·`watchEffect`가 지금 활성인 컴포넌트 인스턴스에 등록된다.
3. 마운트 뒤 `onMounted`에서 리스너를 붙이고, 언마운트 때 `onUnmounted`에서 떼어 낸다.

이 순서가 중요한 이유는 Vue가 활성 컴포넌트 인스턴스를 알 수 있는 곳이 setup 맥락뿐이기 때문이다. 그래야 생명주기 훅을 등록하고, 언마운트 때 watcher를 함께 해제해 메모리 누수를 막는다.

## 주의
- URL이 바뀔 때마다 다시 불러오려면 `toValue(url)`을 `watchEffect` 콜백 안에서 호출해야 의존성이 추적된다. 바깥에서 한 번 꺼내 두면 다시 실행되지 않는다.
- `reactive()` 객체를 반환하면 구조 분해 시 반응성 연결이 끊긴다.
- 리스너를 붙였다면 `onUnmounted`에서 반드시 정리한다.

## body-senior

## 설계 의도
Vue 2의 믹스인도 로직을 재사용했지만, 여러 믹스인을 섞으면 어떤 속성이 어디서 왔는지 흐려지고, 같은 키를 등록하면 충돌하며, 믹스인끼리 공유 키로 암묵적으로 엮였다. 컴포저블은 값을 반환하고 인자로 넘기는 일반 함수 모양을 택해 이 세 문제를 없앴다. 그래서 Vue 3는 믹스인을 마이그레이션용으로만 남겨 두고 권장하지 않는다.

## 대가
활성 인스턴스에 기대는 구조라 `<script setup>`이나 `setup()`에서 동기적으로 불러야 한다. `await` 뒤에서도 부를 수 있는 곳은 컴파일러가 맥락을 복원해 주는 `<script setup>`뿐이다.

## 다른 선택지
- 렌더리스 컴포넌트(스코프 슬롯): 로직과 시각적 레이아웃을 함께 재사용할 때 맞다. 다만 인스턴스가 추가로 생겨 앱 전체에 퍼지면 성능 부담이 된다. 순수 로직만 나눌 때는 컴포저블이 낫다.
- 공유 상태: 컴포저블은 호출마다 새 상태를 만든다. 여러 컴포넌트가 한 상태를 함께 봐야 하면 상태 관리 방식을 따로 고른다.

## 위험
SSR 앱이라면 DOM을 만지는 부수 효과는 `onMounted` 같은 마운트 이후 훅에 둔다. 이 훅들은 브라우저에서만 호출되어 DOM 접근이 보장되기 때문이다.

## example

```js
// composables/useFetch.js
import { ref, watchEffect, toValue } from "vue";

// url: 문자열, ref, getter 모두 받는다
export function useFetch(url) {
  const data = ref(null);
  const error = ref(null);

  watchEffect(() => {
    // toValue(url)을 콜백 안에서 불러야 url 안의 반응형 값이 의존성으로 추적된다
    const target = toValue(url);
    data.value = null;
    error.value = null;

    fetch(target)
      .then((res) => res.json())
      .then((json) => (data.value = json))
      .catch((err) => (error.value = err));
  });

  // ref를 담은 평범한 객체로 반환 → 구조 분해해도 반응성이 남는다
  return { data, error };
}
```

```vue
<!-- components/PostDetail.vue -->
<script setup>
import { useFetch } from "../composables/useFetch.js";

const props = defineProps({ id: Number });

// getter를 넘기면 props.id가 바뀔 때마다 watchEffect가 다시 불러온다
const { data, error } = useFetch(() => `/api/posts/${props.id}`);
</script>

<template>
  <p v-if="error">불러오지 못했어요: {{ error.message }}</p>
  <pre v-else-if="data">{{ data }}</pre>
  <p v-else>불러오는 중...</p>
</template>
```

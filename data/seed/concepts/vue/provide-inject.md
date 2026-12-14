---
name: provide/inject
category: vue
difficulty: JUNIOR
reference: https://ko.vuejs.org/guide/components/provide-inject
prereq: props와 emit
---

## summary

provide/inject는 상위 컴포넌트가 제공한 값을 중간 컴포넌트를 거치지 않고 하위 컴포넌트가 바로 꺼내 쓰는 방법이다. props를 여러 단계로 계속 넘기는 문제(prop drilling)를 줄인다.

## body

## 핵심
- 상위: `provide(키, 값)`. 하위: `inject(키, 기본값)`.
- ref를 provide하면 하위에서도 반응형으로 갱신된다.
- 키는 문자열보다 `Symbol`을 파일로 export해 쓰면 이름 충돌을 막는다.
- 앱 전체에는 `app.provide`로 제공한다.

## 언제 무엇을
- 부모-자식 한 단계: props/emit.
- 특정 컴포넌트 트리 안에서만 공유(탭 그룹, 폼 컨텍스트): provide/inject.
- 앱 전체에서 공유(로그인 사용자): Pinia 스토어.

## 주의
- 하위에서 값을 마음대로 바꾸면 흐름을 추적하기 어렵다. `readonly`로 제공하고, 바꾸는 함수를 함께 provide한다.
- 어디서 제공된 값인지 코드만 보고 찾기 어렵다. 남용하지 않는다.

## summary-beginner

provide/inject는 할머니가 손주에게 직접 용돈을 보내는 것처럼, 위쪽 컴포넌트가 중간 단계를 건너뛰고 아래쪽 컴포넌트에 값을 바로 건네는 방법이에요.

## summary-junior

조상 컴포넌트가 `provide(key, value)`로 값을 제공하면 깊이와 상관없이 자손이 `inject(key, 기본값)`으로 꺼낸다. 키는 문자열이나 Symbol이다.

## summary-senior

prop drilling을 없애려고 조상을 의존성 제공자로 만드는 설계다. 중간 컴포넌트의 선언이 사라지는 대신, 값이 어디서 왔는지 코드에 덜 드러나고 키 충돌 관리가 필요해진다.

## body-beginner

할머니가 손주에게 용돈을 주고 싶은데, 매번 엄마 아빠를 거쳐 전달해야 한다면 번거롭겠죠. 엄마 아빠는 그 돈에 관심도 없는데 받아서 넘기는 일만 해야 하니까요. Vue에서 props로 깊은 자식에게 값을 넘길 때 생기는 일이 이와 같아요. 이것을 "props drilling"이라고 불러요.

provide/inject를 쓰면 할머니(위쪽 컴포넌트)가 "이 이름으로 값을 맡겨 둘게"라고 provide하고, 손주(아래쪽 컴포넌트)는 같은 이름으로 inject해서 바로 꺼내요. 중간 컴포넌트는 아무것도 하지 않아도 돼요.

## 용어
- provide: 자손이 쓸 수 있게 값을 맡겨 두는 것
- inject: 조상이 맡긴 값을 이름(키)으로 꺼내는 것
- 주입 키: 값을 찾을 때 쓰는 이름. 글자(문자열)나 Symbol을 쓴다

## 언제 보게 되나
폼 안의 여러 입력 칸, 탭 묶음처럼 한 덩어리 컴포넌트들이 같은 정보를 나눠 볼 때 쓰여요. 앱 전체에 값을 주는 `app.provide(...)`는 플러그인 코드에서 보게 돼요.

## body-junior

## 핵심
- `provide()`는 키와 값을 받는다. 한 컴포넌트가 서로 다른 키로 여러 번 호출할 수 있다.
- 값으로 `ref` 같은 반응형 상태를 넘기면 자손이 제공자와 반응형으로 연결된다. 주입된 ref는 자동 언래핑되지 않는다.
- 같은 키를 여러 조상이 제공하면 부모 체인에서 가장 가까운 쪽 값을 쓴다.
- `app.provide()`로 제공한 값은 앱의 모든 컴포넌트에서 쓸 수 있다.

## 순서
1. `<script setup>`이 아니면 `provide()`·`inject()`는 `setup()` 안에서 동기적으로 호출해야 한다.
2. 옵션 API에서는 주입이 컴포넌트 자체 상태보다 먼저 해결된다. 그래서 `data()`에서 주입된 값을 초기값으로 쓸 수 있다.
3. 키를 찾지 못하면 런타임 경고가 난다. 선택적 제공자라면 `inject('message', 'default value')`처럼 기본값을 준다.

## 주의
- 기본값을 만드는 비용이 크면 `inject('key', () => new ExpensiveClass(), true)`처럼 세 번째 인자를 `true`로 두어 팩토리 함수로 처리한다.
- 옵션 API의 `provide()` 함수에서 `this.message`를 그대로 넘기면 반응형이 아니다. `computed(() => this.message)`로 감싼다.
- 자손이 값을 바꿔야 하면 상태와 함께 변경 함수(`updateLocation`)를 제공한다.

## body-senior

## 설계 의도
props만 쓰면 관심 없는 중간 컴포넌트까지 prop을 선언하고 전달해야 하고, 체인이 길수록 영향받는 컴포넌트가 늘어난다. provide/inject는 조상을 자손 전체의 의존성 제공자로 만들어 이 전달을 없앴다. 대가로 값의 출처가 템플릿에서 보이지 않게 된다.

## 변경 책임을 어디에 두나
문서는 반응형 상태의 변경을 가능하면 제공자 안에서만 하라고 권한다. 상태와 변경 로직이 한 컴포넌트에 있어야 유지보수가 쉽다. 자손이 바꿔야 하면 변경 함수를 함께 제공하고, 아예 바꾸지 못하게 하려면 `readonly()`로 감싸 제공한다.

## 다른 선택지와 기준
- 한두 단계 전달이면 props가 더 명시적이다.
- 특정 컴포넌트 트리 안에서 공유하면 컴포넌트 provide, 앱 전체나 플러그인이 제공하면 `app.provide()`.
- 옵션 API에서 로컬 이름을 바꾸려면 `inject: { localMessage: { from: 'message' } }` 객체 문법을 쓴다.

## 위험
대규모 앱이나 다른 개발자가 쓸 컴포넌트에서 문자열 키를 쓰면 충돌할 수 있다. Symbol 키를 별도 파일에서 export해 제공자·주입자가 같은 키를 import하게 한다.

## example

```js
// keys.js
export const FormKey = Symbol("form");
```

```vue
<!-- ConceptForm.vue (상위) -->
<script setup>
import { provide, reactive, readonly } from "vue";
import { FormKey } from "./keys";

const errors = reactive({});
function setError(field, message) { errors[field] = message; }
provide(FormKey, { errors: readonly(errors), setError });
</script>
```

```vue
<!-- FormField.vue (몇 단계 아래) -->
<script setup>
import { inject } from "vue";
import { FormKey } from "./keys";

const props = defineProps({ name: String });
const { errors } = inject(FormKey);
</script>

<template>
  <slot />
  <p v-if="errors[props.name]" class="error">{{ errors[props.name] }}</p>
</template>
```

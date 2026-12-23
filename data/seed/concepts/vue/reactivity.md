---
name: 반응성 (ref·reactive)
category: vue
difficulty: BEGINNER
reference: https://ko.vuejs.org/guide/essentials/reactivity-fundamentals
---

## summary

Vue의 반응성은 상태가 바뀌면 그 상태를 쓰는 화면이 자동으로 다시 그려지는 성질이다. Composition API에서는 ref와 reactive로 반응형 상태를 만든다.

## body

## 핵심
- `ref(값)`: 어떤 타입이든 감싼다. 스크립트에서는 `.value`로 읽고 쓰고, 템플릿에서는 `.value` 없이 쓴다.
- `reactive(객체)`: 객체 자체를 반응형으로 만든다. 객체·배열에만 쓸 수 있다.
- 공식 문서는 기본 선택으로 `ref`를 권한다.

## Options API와 비교
- Vue 2 시절 방식인 Options API는 `data()`, `methods`, `computed` 객체 속성으로 컴포넌트를 나눠 쓰고 `this.count`로 접근한다.
- Vue 3의 `<script setup>` + Composition API는 `ref`·함수를 그냥 선언하고, 관련 로직을 한곳에 모으거나 컴포저블로 빼기 쉽다.
- AI가 두 방식을 한 컴포넌트에 섞어 내는 경우가 있다. 한 프로젝트 안에서는 한 방식으로 통일한다.

## 주의
- `reactive` 객체를 구조 분해하거나 통째로 새 객체를 대입하면 반응성이 끊긴다.
- 스크립트에서 `.value`를 빼먹는 실수가 흔하다.

## summary-beginner

반응성은 값이 바뀌면 그 값을 보여 주는 화면이 저절로 다시 그려지는 성질이에요. 값을 `ref`라는 상자에 담아 두면 Vue가 상자를 지켜봐요.

## summary-junior

`ref()`는 값을 `.value` 속성이 있는 객체로 감싸고, `reactive()`는 객체 자체를 Proxy로 만든다. 렌더링 때 읽힌 상태가 바뀌면 그 상태를 쓰는 컴포넌트가 다시 렌더링된다.

## summary-senior

Vue는 getter·setter와 Proxy로 접근을 가로채 의존성을 추적한다. 단순 변수는 가로챌 수 없어 `.value`라는 문법 비용을 받아들였고, `reactive()`는 교체·구조 분해에 약해 `ref()`가 기본으로 권장된다.

## body-beginner

택배 보관함에 센서가 달려 있다고 상상해 보세요. 누군가 상자 안의 물건을 바꾸면 센서가 알아채고, 그 상자를 지켜보던 사람에게 바로 알려 줘요. Vue의 `ref`가 이 센서 달린 상자예요. `const count = ref(0)`처럼 값을 상자에 넣어 두면, 화면은 이 상자를 지켜보다가 값이 바뀌면 알아서 다시 그려져요. 그냥 변수 `let count = 0`은 센서가 없어서 바뀌어도 화면이 모르고요.

## 용어
- 반응형 상태: 바뀌면 화면이 자동으로 갱신되는 값
- `.value`: `ref` 상자 안의 실제 값을 꺼내거나 바꾸는 손잡이. 스크립트에서는 붙이고, 템플릿에서는 생략한다
- 렌더링: 상태를 바탕으로 화면(DOM)을 그리는 일

## 언제 보게 되나
AI가 만든 Vue 3 코드의 `<script setup>`에서 `const items = ref([])`, `count.value++` 같은 줄을 거의 항상 봐요. 화면이 안 바뀌는 버그가 나면 `.value`를 빼먹었는지, 그냥 변수로 선언했는지 먼저 확인해 보세요.

## body-junior

## 핵심
- `ref(값)`은 어떤 값이든 담고 깊은 반응성을 가진다. 중첩 객체·배열을 바꿔도 감지된다. 객체 값은 내부에서 `reactive()`로 변환된다.
- `reactive(객체)`는 객체·배열·Map·Set에만 쓸 수 있고 원시 타입은 안 된다. 반환값은 원본과 다른 Proxy이며, 프록시만 반응형이다.
- `<script setup>`에서 선언한 최상위 변수·함수는 템플릿에서 바로 쓸 수 있다. 템플릿에서 ref는 자동 언래핑되어 `.value`를 붙이지 않는다.
- 깊은 반응성이 필요 없으면 `shallowRef()`·`shallowReactive()`로 끈다.

## 순서
1. 컴포넌트가 처음 렌더링될 때 Vue는 사용된 ref를 모두 추적한다.
2. ref가 바뀌면 추적 중인 컴포넌트의 재렌더링이 트리거된다.
3. DOM 업데이트는 동기적으로 적용되지 않고 "다음 틱"까지 모인다. 그래서 상태를 여러 번 바꿔도 컴포넌트는 한 번만 업데이트된다.
4. 바뀐 DOM을 바로 읽어야 하면 `await nextTick()` 뒤에 읽는다.

## 주의
- `let state = reactive({...})`에 새 `reactive()`를 다시 대입하면 첫 참조와 연결이 끊긴다.
- `let { count } = state`처럼 원시 속성을 구조 분해하거나 함수에 넘기면 반응성이 끊긴다.
- 템플릿 언래핑은 최상위 속성에만 된다. `{{ object.id + 1 }}`은 `[object Object]1`이 되므로 `id`를 최상위로 구조 분해한다.

## body-senior

## 설계 의도
일반 자바스크립트는 단순 변수의 읽기·쓰기를 감지할 수 없다. Vue는 객체 속성의 getter에서 추적하고 setter에서 트리거하는 방식을 택했고, 그 결과가 ref의 `.value`다. 같은 이유로 ref는 함수에 넘겨도 최신 값과 반응성 연결을 유지해 재사용 코드로 빼기 좋다.

## ref와 reactive 중 무엇을
`reactive()`는 속성 접근으로 추적하므로 같은 객체 참조를 계속 써야 한다. 객체 교체, 원시 속성 구조 분해, 속성을 함수에 넘기기에서 연결이 끊기고 원시 타입은 담지 못한다. 문서는 이 한계 때문에 `ref()`를 기본으로 권한다. `reactive()` 안의 ref는 자동 언래핑되지만, 반응형 배열이나 Map의 요소인 ref는 언래핑되지 않아 `.value`가 필요하다는 비대칭도 기억한다.

## 성능 선택지
깊은 반응성은 편하지만 대용량 객체를 관찰하는 비용이 든다. `shallowRef()`는 `.value` 접근만 추적하므로 큰 불변 구조나 외부 라이브러리가 관리하는 상태에 쓴다.

## 위험
- 원본 객체를 직접 바꾸면 업데이트가 일어나지 않는다. 항상 프록시만 다룬다.
- 옵션 API에서 `data()`에 없던 속성을 `this`에 직접 붙이면 반응형 업데이트를 일으키지 못한다.
- 디바운스처럼 상태를 가진 함수를 `methods`에 바로 두면 인스턴스끼리 공유되어 서로 간섭한다.

## diagram
sequenceDiagram
  participant T as 템플릿
  participant R as ref 값
  participant E as 이벤트
  T->>R: 화면을 그리며 값을 읽음
  Note over T,R: 읽은 곳을 기억함
  E->>R: count.value 변경
  R-->>T: 이 값을 쓴 곳만 다시 그리게 알림
  T->>R: 새 값으로 다시 그림

## practice
- 숫자·문자열 같은 단일 값은 ref, 여러 필드를 묶은 객체는 reactive나 ref 객체로 둔다.
- 스크립트에서는 .value로 읽고 쓰고, 템플릿에서는 .value 없이 쓴다.
- reactive 객체를 구조 분해하면 반응성이 끊기니 toRefs나 속성 접근을 쓴다.
- 값에서 파생되는 것은 따로 저장하지 말고 computed로 만든다.

## interview
- **Q. ref와 reactive는 언제 각각 쓰나요?**
  - 기본값 하나는 ref, 관련 필드 묶음은 reactive를 쓰되 한 가지로 통일하면 읽기 쉽다.
- **Q. 왜 ref에는 .value가 필요한가요?**
  - 값을 감싼 객체를 읽고 쓸 때 변화를 추적하려고 접근 지점을 만든 것이다.
- **Q. 구조 분해하면 반응성이 사라지는 이유는요?**
  - 속성 값을 그냥 복사해서 가져오므로 원래 객체와 연결이 끊기기 때문이다.

## example

```vue
<script setup>
import { ref } from "vue";

const count = ref(0);
const todos = ref([]);

function add(text) {
  todos.value.push({ id: Date.now(), text });
  count.value++;
}
</script>

<template>
  <p>할 일 {{ count }}개</p>
  <button @click="add('새 할 일')">추가</button>
</template>
```

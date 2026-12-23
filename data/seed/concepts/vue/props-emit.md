---
name: props와 emit
category: vue
difficulty: BEGINNER
reference: https://ko.vuejs.org/guide/components/props
prereq: 반응성 (ref·reactive)
---

## summary

부모 컴포넌트는 props로 자식에게 데이터를 내려주고, 자식은 emit으로 이벤트를 올려 부모에게 알린다. 데이터는 아래로, 이벤트는 위로 흐른다.

## body

## 핵심
- `defineProps`로 받을 값과 타입을 선언한다.
- `defineEmits`로 올릴 이벤트 이름을 선언하고, `emit("이름", 값)`으로 보낸다.
- 부모는 `<Child :item="x" @remove="onRemove" />`처럼 연결한다.

## 최신 문법 (Vue 3.5)
- `const { title, size = "md" } = defineProps({ ... })`처럼 props를 구조 분해해도 반응성이 유지되고, 기본값을 자바스크립트 문법으로 줄 수 있다.
- 단, 구조 분해한 값을 `watch`하려면 `watch(() => title, ...)`처럼 함수로 감싼다.
- 부모와 값을 양방향으로 묶는 경우(입력 컴포넌트)는 props + emit 대신 `defineModel`(3.4+)이 더 간단하다.

## 주의
- 자식이 props를 직접 바꾸면 안 된다(읽기 전용). 바꾸고 싶으면 이벤트를 올려 부모가 바꾸게 한다.
- 여러 단계 아래로 계속 전달해야 하면 provide/inject나 Pinia 스토어를 고려한다.

## summary-beginner

props는 부모 컴포넌트가 자식에게 건네주는 "택배 상자"예요. 자식은 상자 안 물건을 쓰기만 하고, 바꾸고 싶으면 부모에게 이벤트로 알려요.

## summary-junior

`defineProps()`로 받을 prop의 이름·타입·필수 여부·기본값을 선언한다. prop은 부모에서 자식으로 흐르는 단방향 바인딩이고, 자식은 이벤트를 발생시켜 부모가 상태를 바꾸게 한다.

## summary-senior

prop을 읽기 전용 하향 바인딩으로 두어 자식이 부모 상태를 몰래 바꾸는 일을 막고 데이터 흐름을 추적하기 쉽게 했다. 대신 객체·배열의 중첩 변경까지 막지는 않는다.

## body-beginner

부모가 자식에게 택배를 보낸다고 생각해 보세요. 부모는 상자에 "제목", "좋아요 수" 같은 물건을 넣어 보내고, 자식은 받은 물건으로 화면을 그려요. 자식이 물건을 마음대로 바꿔 버리면 부모는 무슨 일이 생겼는지 모르게 되죠. 그래서 자식은 받은 값을 고치지 않고, 바꾸고 싶으면 "이렇게 바꿔 주세요" 하고 부모에게 이벤트를 보내요. 그러면 부모가 직접 값을 바꾸고 새 상자를 다시 보내 줘요.

## 용어
- prop: 부모가 자식 컴포넌트에 넘기는 값
- 단방향 데이터 흐름: 값이 부모에서 자식 쪽으로만 흐르는 것
- `:` (v-bind): 값을 글자 그대로가 아니라 자바스크립트 표현식으로 넘기라는 표시

## 언제 보게 되나
`<BlogPost :title="post.title" />`처럼 컴포넌트 태그에 속성을 넘기는 곳, 그리고 자식 파일 맨 위의 `defineProps(...)`에서 거의 항상 봐요. 숫자 `42`나 `false`를 넘길 때도 `:`를 붙여야 글자가 아닌 값으로 전달돼요.

## body-junior

## 핵심
- `<script setup>`에서는 `defineProps()` 매크로, 아니면 `props` 옵션으로 선언한다. 둘은 같은 옵션 API를 공유한다.
- 객체 문법에서는 키가 prop 이름, 값이 타입 생성자다. `{ type, required, default, validator }`로 검증을 건다. 객체·배열 기본값은 팩토리 함수에서 반환한다.
- 모든 prop은 기본적으로 선택이다. 전달되지 않으면 Boolean이 아닌 prop은 `undefined`, Boolean prop은 `false`가 된다.
- 선언은 camelCase(`greetingMessage`), 템플릿에서 전달할 때는 kebab-case(`greeting-message`)가 관례다.

## 순서
1. props는 컴포넌트 인스턴스가 생성되기 전에 검증된다.
2. 그래서 `default`·`validator` 안에서는 `data`·`computed` 같은 인스턴스 속성을 쓸 수 없다.
3. 부모가 업데이트되면 자식의 모든 prop이 최신 값으로 갱신된다. 자식이 바꾼 값은 이때 덮어써지므로 직접 바꾸면 안 된다.

## 주의
- `props.foo = 'bar'`는 읽기 전용이라 콘솔 경고가 난다. 초기값으로만 쓸 거면 `ref(props.initialCounter)`, 변환이 필요하면 `computed(() => props.size.trim())`로 만든다.
- 3.5부터 `const { foo } = defineProps(...)` 구조 분해도 반응성이 유지된다. 다만 `watch(foo, ...)`는 동작하지 않으니 `watch(() => foo, ...)`로 감싼다.

## body-senior

## 설계 의도
prop은 하향식 단방향 바인딩이다. 자식이 실수로 부모 상태를 바꾸는 일을 막아 앱의 데이터 흐름을 읽기 쉽게 만드는 것이 목적이다. 명시적 선언을 요구하는 이유도 있다. 선언된 prop과 폴스루 속성을 Vue가 구분해야 하기 때문이다.

## 포기한 것
객체·배열 prop의 중첩 속성 변경은 막지 않는다. 자바스크립트가 참조로 전달하고, Vue가 이를 막는 것은 비효율적이라서다. 그 결과 자식이 부모 상태에 영향을 줄 수 있고 부모 쪽에서는 드러나지 않는다. 설계상 강하게 묶인 부모·자식이 아니라면 자식이 이벤트를 발생시켜 부모가 바꾸게 한다.

## 다른 선택지와 기준
- 타입 기반 선언 `defineProps<{ msg: string }>()`는 런타임 선언으로 컴파일된다. TypeScript를 쓰면 이쪽이 중복이 적다. 기본값은 3.5의 구조 분해 기본값 문법과 잘 맞는다.
- 런타임 선언은 커스텀 클래스를 `type`에 넣어 `instanceof`로 검사하거나 `validator`를 붙일 수 있다.

## 위험
- `[String, Boolean]` 순서로 선언하면 속성만 쓴 `disabled`가 `true`가 아니라 빈 문자열이 된다. Boolean을 String보다 앞에 둔다.
- `defineProps()` 인자는 컴파일 때 바깥 스코프로 옮겨지므로 `<script setup>`의 다른 변수를 참조할 수 없다.
- prop 검증 경고는 개발 빌드에서만 나온다.

## diagram
flowchart TD
  P[부모 컴포넌트] -->|props 아래로| C[자식 컴포넌트]
  C -->|emit 위로| P
  P --> S[(부모의 상태)]
  C -.->|직접 수정은 안 함| S

## practice
- 자식은 props를 읽기만 하고, 바꾸고 싶으면 이벤트를 emit해서 부모가 상태를 바꾸게 한다.
- defineProps와 defineEmits에 타입이나 검증을 적어 컴포넌트의 입출력을 한눈에 보이게 한다.
- 이벤트 이름은 "무엇이 일어났나"로 짓고(예: save, select) 부모가 처리 방법을 정한다.
- props가 너무 많아지면 객체 하나로 묶거나 컴포넌트를 나눌 신호로 본다.

## interview
- **Q. props와 emit의 데이터 흐름을 설명해 보세요.**
  - 데이터는 부모에서 자식으로 props로 내려가고, 변화는 자식에서 부모로 이벤트로 올라간다.
- **Q. 자식에서 props를 직접 바꾸면 안 되는 이유는요?**
  - 데이터 출처가 둘이 되어 흐름을 추적하기 어렵고, 부모 상태와 어긋나기 때문이다.
- **Q. 깊은 컴포넌트까지 값을 넘길 때는 어떻게 하나요?**
  - props 연쇄가 길어지면 provide/inject나 스토어 같은 대안을 고려한다.

## example

```vue
<!-- ConceptItem.vue -->
<script setup>
const props = defineProps({ concept: { type: Object, required: true } });
const emit = defineEmits(["wish"]);
</script>

<template>
  <li>
    {{ props.concept.name }}
    <button @click="emit('wish', props.concept.id)">찜</button>
  </li>
</template>
```

```vue
<!-- 부모 -->
<ConceptItem v-for="c in concepts" :key="c.id" :concept="c" @wish="toggleWish" />
```

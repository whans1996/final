---
name: v-if·v-for와 key
category: vue
difficulty: BEGINNER
reference: https://ko.vuejs.org/guide/essentials/list
prereq: 반응성 (ref·reactive)
---

## summary

v-if는 조건에 따라 요소를 만들거나 없애고, v-for는 배열을 반복해 요소를 그린다. v-for에는 항목을 구분하는 고유한 :key를 붙여야 Vue가 바뀐 부분만 정확히 갱신한다.

## body

## 핵심
- `v-if` / `v-else-if` / `v-else`: 조건이 거짓이면 DOM에서 제거된다.
- `v-show`: CSS `display`만 바꾼다. 자주 토글하는 요소에 유리하다.
- `v-for="item in items" :key="item.id"`: key는 DB id처럼 바뀌지 않는 고유 값을 쓴다.

## 주의
- **배열 인덱스를 key로 쓰지 않는다.** 항목을 추가·삭제·정렬하면 인덱스가 바뀌어 입력 값이나 상태가 엉뚱한 항목에 붙는다.
- **같은 요소에 v-if와 v-for를 함께 쓰지 않는다.** Vue 3에서는 v-if가 먼저 평가되어 반복 변수를 쓸 수 없다(Vue 2와 반대). 걸러진 목록은 computed로 만들거나 `<template v-for>`로 감싼다.
- 목록이 비었을 때의 화면(빈 상태)을 `v-if`로 따로 보여 준다.

## summary-beginner

v-for는 목록을 한 줄씩 찍어 내는 "도장"이고, key는 줄마다 붙이는 "이름표"예요. 이름표가 있어야 목록 순서가 바뀌어도 Vue가 누가 누구인지 헷갈리지 않아요.

## summary-junior

`v-for="item in items"`로 배열·객체·정수를 반복 렌더링하고, `:key="item.id"`로 각 노드의 정체성을 알려 준다. 같은 요소에 `v-if`를 함께 두면 `v-if`가 먼저 평가된다.

## summary-senior

key 없는 기본 "제자리 패치"는 DOM을 옮기지 않아 효율적이지만, 자식 상태나 입력 값에 기대는 목록에서는 상태가 엇갈린다. key는 그 효율 일부를 정체성 추적과 맞바꾸는 장치다.

## body-beginner

출석부를 떠올려 보세요. 학생들이 자리를 바꿔 앉았는데 선생님이 "첫째 줄, 둘째 줄" 하고 자리 번호로만 기억한다면, 누가 숙제를 냈는지 엉뚱하게 기록할 수 있어요. 학생마다 이름표가 있으면 자리가 바뀌어도 정확히 찾아내죠.

Vue의 `v-for`는 배열을 돌며 같은 모양의 요소를 여러 개 그려 줘요. 이때 `:key`가 학생 이름표 역할을 해요. 항목마다 바뀌지 않는 고유한 값(보통 `id`)을 key로 붙이면, 목록 순서가 바뀌거나 항목이 빠져도 Vue가 각 줄을 제대로 알아봐요.

## 용어
- 디렉티브: `v-for`, `v-if`처럼 `v-`로 시작하는 Vue 전용 속성
- 별칭: `item in items`에서 지금 반복 중인 항목을 부르는 이름(`item`)
- key: 각 줄을 구분하는 고유한 값

## 언제 보게 되나
AI가 만든 목록 화면에는 거의 항상 `<li v-for="item in items" :key="item.id">`가 있어요. key가 빠졌거나 같은 줄에 `v-if`가 함께 붙어 있다면 고쳐야 할 신호예요.

## body-junior

## 핵심
- 두 번째 별칭으로 인덱스를 받는다: `(item, index) in items`. 객체는 `(value, key, index)`, 정수 `n in 10`은 1부터 시작한다.
- 여러 요소를 묶어 반복하려면 `<template v-for>`를 쓰고, key는 `<template>`에 단다.
- key는 문자열·숫자 같은 원시 값이어야 한다. 객체를 key로 쓰지 않는다.
- 컴포넌트에 `v-for`를 쓰면 데이터가 자동으로 들어가지 않는다. `:item="item"`처럼 props로 넘긴다.

## 순서
1. 같은 노드에 `v-for`와 `v-if`가 있으면 `v-if`가 먼저 평가된다.
2. 그래서 `v-if="!todo.isComplete"`에서 `todo`는 아직 정의되지 않아 오류가 난다.
3. 목록을 거르려면 걸러진 배열을 돌려주는 computed로 바꾸고, 목록 전체를 숨기려면 `v-if`를 `ul` 같은 컨테이너로 옮긴다.

## 주의
- `push`·`splice`·`sort` 같은 변이 메서드는 감지된다. `filter`·`slice`처럼 새 배열을 돌려주는 메서드는 결과로 배열을 교체해야 한다.
- computed getter 안에서 `reverse()`·`sort()`를 부르면 원본이 바뀐다. `[...numbers].reverse()`처럼 복사본에 쓴다.
- 반복 내용이 단순하지 않다면 key를 빠뜨리지 않는다.

## body-senior

## 설계 의도
key가 없을 때 Vue는 항목 순서가 바뀌어도 DOM 요소를 옮기지 않고, 각 자리에 그 인덱스의 내용을 다시 채우는 제자리 패치를 쓴다. 효율은 좋지만 출력이 자식 컴포넌트 상태나 폼 입력 같은 임시 DOM 상태에 기대면 상태가 다른 항목에 남는다. key를 주면 Vue가 노드 정체성을 추적해 기존 요소를 재사용하고 재정렬한다.

## 언제 key를 생략하나
문서는 가능하면 항상 key를 주라고 하되, 반복 내용이 컴포넌트나 상태를 가진 요소 없이 단순하거나 성능을 위해 기본 동작을 일부러 쓰는 경우를 예외로 둔다.

## 컴포넌트와 데이터 전달
`v-for`가 반복 항목을 컴포넌트에 자동 주입하지 않는 것은 의도다. 자동 주입하면 컴포넌트가 `v-for` 동작에 묶인다. props로 출처를 명시하면 다른 맥락에서도 재사용할 수 있다.

## 위험과 대안
- `v-if`와 `v-for`를 한 요소에 쓰면 암묵적 우선순위 때문에 읽기 어렵고 오류가 난다. `<template v-for>`로 감싸는 편이 더 명확하다.
- 배열을 새로 교체해도 Vue는 겹치는 객체의 DOM을 최대한 재사용하므로 전체가 다시 그려지지 않는다. 중첩 루프처럼 computed를 쓸 수 없으면 메서드로 거른다.

## example

```vue
<script setup>
import { computed } from "vue";
const props = defineProps({ concepts: Array });
const published = computed(() => props.concepts.filter((c) => c.status === "PUBLISHED"));
</script>

<template>
  <p v-if="published.length === 0">아직 공개된 카드가 없습니다.</p>
  <ul v-else>
    <li v-for="concept in published" :key="concept.id">
      {{ concept.name }}
      <span v-show="concept.wished">★</span>
    </li>
  </ul>
</template>
```

---
name: 슬롯 (slot)
category: vue
difficulty: JUNIOR
reference: https://ko.vuejs.org/guide/components/slots
prereq: props와 emit
---

## summary

슬롯은 부모가 자식 컴포넌트 안의 정해진 자리에 원하는 템플릿을 끼워 넣게 하는 기능이다. 모달, 카드, 레이아웃처럼 틀은 같고 내용만 다른 컴포넌트를 만들 때 쓴다.

## body

## 핵심
- 기본 슬롯: 자식의 `<slot />` 자리에 부모가 태그 사이에 넣은 내용이 들어간다. `<slot>기본 내용</slot>`으로 대체 내용을 둘 수 있다.
- 이름 있는 슬롯: 자식 `<slot name="footer" />`, 부모 `<template #footer>...</template>`.
- 범위 슬롯: 자식이 `<slot :item="item" />`처럼 데이터를 올려 주면, 부모가 `<template #default="{ item }">`로 받아 그리는 방식을 정한다. 목록 컴포넌트에서 항목 모양을 부모가 정할 때 쓴다.

## 주의
- props로 충분한 단순 텍스트까지 슬롯으로 받으면 사용법이 복잡해진다.
- 슬롯 내용은 부모의 범위에서 컴파일된다. 슬롯 안에서는 부모의 변수만 쓸 수 있고, 자식 데이터는 범위 슬롯으로 받아야 한다.

## summary-beginner

슬롯은 컴포넌트 안에 뚫어 둔 "빈 액자"예요. 액자 틀은 자식 컴포넌트가 만들고, 그 안에 넣을 그림은 부모가 골라 끼워요.

## summary-junior

자식 템플릿의 `<slot>` 아웃렛 자리에 부모가 넘긴 템플릿 조각이 렌더링된다. `name` 속성과 `v-slot`(축약 `#`)으로 여러 자리를 구분하고, 슬롯 props로 자식 데이터를 부모에 넘긴다.

## summary-senior

슬롯은 템플릿을 함수 인자처럼 넘겨 틀과 내용을 나누는 설계다. 스코프드 슬롯은 로직과 시각 출력을 함께 조합하게 해 주지만, 로직만 재사용할 때는 컴포넌트 중첩 비용이 붙는다.

## body-beginner

액자 가게를 떠올려 보세요. 가게(자식 컴포넌트)는 멋진 액자 틀을 만들어 두고, 손님(부모 컴포넌트)은 그 안에 넣을 사진을 가져와요. 같은 틀에 가족사진도, 풍경 사진도 넣을 수 있죠. 슬롯이 바로 이 액자 안쪽 자리예요. 예를 들어 화려한 버튼 컴포넌트는 버튼 모양과 스타일만 맡고, 버튼 안 글자나 아이콘은 쓰는 쪽이 정해요.

손님이 사진을 안 가져오면 가게에서 기본 그림을 넣어 둘 수도 있어요. 이것을 폴백(기본) 콘텐츠라고 해요.

## 용어
- 슬롯 아웃렛: 자식 템플릿의 `<slot>` 태그. 내용이 들어갈 자리
- 슬롯 콘텐츠: 부모가 컴포넌트 태그 사이에 넣은 내용
- 명명된 슬롯: 이름을 붙여 자리를 여러 개 만든 슬롯 (header, footer 등)

## 언제 보게 되나
AI가 만든 모달, 카드, 레이아웃 컴포넌트에서 `<slot />`과 부모 쪽 `<template #header>`를 볼 수 있어요. 틀은 같고 내용만 바뀌는 화면이면 슬롯일 가능성이 높아요.

## body-junior

## 핵심
- 이름 없는 `<slot>`은 암묵적으로 `default`다. `<slot name="header">`로 이름을 붙이고, 부모는 `<template v-slot:header>`나 `<template #header>`로 채운다.
- `<slot>` 태그 사이에 쓴 내용은 폴백이며, 부모가 아무것도 주지 않을 때만 렌더링된다.
- 기본·명명 슬롯을 함께 받으면 `<template>`이 아닌 최상위 노드는 기본 슬롯 콘텐츠가 된다.
- `$slots`와 `v-if`를 조합해 콘텐츠가 전달됐을 때만 감싸는 요소를 그린다.

## 순서
1. 부모 템플릿에서 슬롯 콘텐츠가 정의되므로 부모 스코프의 데이터로 평가된다.
2. 자식은 `<slot text="hello" :count="1" />`처럼 아웃렛에 속성을 넘기며 렌더링한다.
3. 부모는 `v-slot="{ text, count }"`로 그 슬롯 props를 받아 표현식에 쓴다.

이 순서 때문에 슬롯 콘텐츠는 기본적으로 자식 데이터를 볼 수 없다. 자식 값이 필요하면 2번처럼 자식이 직접 넘겨야 한다.

## 주의
- 명명된 슬롯과 기본 스코프드 슬롯을 섞을 때 컴포넌트 태그에 직접 `v-slot`을 쓰면 컴파일 오류가 난다. 기본 슬롯도 `<template #default="...">`로 명시한다.
- 슬롯의 `name`은 예약어라 슬롯 props에 들어가지 않는다.
- 자식의 `<style scoped>`는 슬롯 콘텐츠에 적용되지 않는다. 부모에서 스타일을 주거나 자식에서 `:deep()`을 쓴다.

## body-senior

## 설계 의도
슬롯은 함수에 인자를 넘기듯 템플릿 조각을 넘기는 구조다. 자식은 바깥 틀과 스타일을, 부모는 안쪽 내용을 책임진다. 표현식이 정의된 스코프만 보게 한 것은 자바스크립트 렉시컬 스코프와 맞추기 위해서이고, 그래서 자식 데이터는 슬롯 props라는 명시적 통로로만 건넨다. 스코프드 슬롯은 실제로 자식이 props를 인자로 호출하는 슬롯 함수에 가깝게 컴파일된다.

## 다른 선택지와 기준
- 스코프드 슬롯: 목록 컴포넌트가 데이터 로딩·페이지네이션 로직과 시각 출력을 함께 캡슐화하고, 각 항목의 모양만 부모에게 맡길 때 맞다.
- 렌더리스 컴포넌트: 로직만 담고 출력은 전부 슬롯에 위임한다. 문서는 이 경우 대부분을 컴포지션 API(컴포저블)로 더 효율적으로 만들 수 있고 불필요한 컴포넌트 중첩 비용도 피할 수 있다고 본다.
- 단순한 값 전달이라면 props로 충분하다.

## 위험
- 기본 슬롯 props가 다른 명명된 슬롯에서도 보일 것이라 착각하기 쉽다. 기본 슬롯을 명시적 `<template>`으로 쓰면 스코프 경계가 드러난다.
- 동적 슬롯 이름 `#[dynamicSlotName]`은 동적 디렉티브 인자의 문법 제약을 그대로 따른다.

## example

```vue
<!-- BaseCard.vue -->
<template>
  <section class="card">
    <header><slot name="header">제목 없음</slot></header>
    <slot />
    <footer v-if="$slots.footer"><slot name="footer" /></footer>
  </section>
</template>
```

```vue
<!-- DataList.vue: 범위 슬롯 -->
<template>
  <ul>
    <li v-for="item in items" :key="item.id"><slot :item="item" /></li>
  </ul>
</template>
```

```vue
<!-- 부모 -->
<BaseCard>
  <template #header>트랜잭션 전파</template>
  <p>REQUIRED와 REQUIRES_NEW의 차이</p>
  <template #footer><button>찜</button></template>
</BaseCard>
```

```vue
<DataList :items="concepts">
  <template #default="{ item }">{{ item.name }} · {{ item.difficulty }}</template>
</DataList>
```

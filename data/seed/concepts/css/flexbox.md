---
name: Flexbox 레이아웃
category: css
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Learn_web_development/Core/CSS_layout/Flexbox
prereq: 박스 모델과 box-sizing
---

## summary

Flexbox는 부모에 `display: flex`를 걸어 자식들을 한 방향(가로 또는 세로)으로 늘어놓고, 남거나 모자란 공간을 나누고, 정렬을 맞추는 1차원 레이아웃 방식이다. 도구 줄, 버튼 묶음, 카드 한 줄처럼 한 줄 단위 배치에 쓴다.

## body

## 핵심
- `display: flex`를 건 요소가 플렉스 컨테이너, 그 바로 아래 자식들이 플렉스 항목이다. 손자 요소는 영향을 받지 않는다.
- 주축은 `flex-direction`이 정한다. 기본값 `row`는 가로, `column`은 세로다. 교차축은 주축과 직각인 방향이다.
- `justify-content`는 주축 방향 정렬과 남는 공간 배분, `align-items`는 교차축 정렬이다. `align-items` 기본값 `stretch`는 항목을 교차축으로 늘린다.
- `gap`은 항목 사이 간격만 만든다. 바깥 가장자리에는 생기지 않는다.
- `flex`는 늘어나는 비율(grow), 줄어드는 비율(shrink), 시작 크기(basis)를 한 번에 쓴다. 기본은 `0 1 auto`, `flex: 1`은 `1 1 0%`다.
- 기본값 `flex-wrap: nowrap`에서는 항목이 한 줄에 머물며 줄어들다가 넘친다. `wrap`이면 다음 줄로 내려간다.

## 주의
- 항목 하나에 `margin-left: auto`를 주면 남는 공간을 그 margin이 가져가 항목이 오른쪽 끝으로 밀린다.

## summary-beginner

Flexbox는 책꽂이 같아요. 책꽂이(부모)에 "책을 옆으로 나란히 꽂아"라고 정하면, 책(자식)이 한 줄로 서고 남는 칸을 어떻게 나눌지, 키가 다른 책을 위·가운데·아래 어디에 맞출지 정할 수 있어요.

## summary-junior

컨테이너에 `display: flex`를 주고 `flex-direction`으로 주축을 고른다. 주축 정렬은 `justify-content`, 교차축 정렬은 `align-items`, 간격은 `gap`, 공간 배분은 항목의 `flex`로 정한다. 긴 내용이 든 항목이 줄어들지 않으면 `min-width: 0`을 의심한다.

## summary-senior

Flexbox는 내용 크기에서 출발해 남는 공간을 나누는 내용 중심 1차원 모델이다. 행과 열을 함께 맞춰야 하는 배치는 Grid가 맞고, `order`나 `row-reverse`로 보이는 순서만 바꾸면 키보드·화면 낭독기 순서와 어긋난다.

## body-beginner

책꽂이에 책을 꽂는다고 해 볼게요. 책꽂이(부모 요소)에 `display: flex`라고 적는 순간, 그 안의 책(자식 요소)들이 한 방향으로 나란히 서요. 기본은 옆으로(가로) 꽂고, `flex-direction: column`이라고 하면 위에서 아래로 쌓아요.

책을 다 꽂고 칸이 남으면 어떻게 할지도 정할 수 있어요. 왼쪽으로 몰기, 가운데 모으기, 책 사이를 똑같이 벌리기 같은 것들이죠(`justify-content`). 키가 다른 책들을 위에 맞출지, 가운데에 맞출지도 고를 수 있어요(`align-items`). 책꽂이가 좁아서 다 안 들어가면 다음 칸으로 내려 꽂게 할 수도 있어요(`flex-wrap: wrap`).

책 사이 간격은 `gap` 한 줄이면 돼요. 책마다 margin을 붙이는 것보다 깔끔해요.

## 용어
- 플렉스 컨테이너: `display: flex`를 건 부모 요소예요
- 플렉스 항목: 컨테이너의 바로 아래 자식 요소들이에요
- 주축: 항목이 늘어서는 방향이에요. 기본은 가로예요
- 교차축: 주축과 직각인 방향이에요. 주축이 가로면 세로예요
- `gap`: 항목과 항목 사이의 간격이에요

## 언제 보게 되나
AI가 만든 화면에서 제목 옆에 버튼을 나란히 놓거나, 무언가를 가운데에 놓을 때 `display: flex`와 `align-items: center`를 함께 쓴 코드를 만날 수 있어요. Tailwind를 쓰는 왜이코드 화면에서는 `flex`, `items-center`, `gap-2` 같은 클래스 이름으로 보여요.

## body-junior

## 순서 (예제 `ConceptToolbar`)
1. `.toolbar`는 `display: flex`라 제목, 개수, 버튼이 가로로 선다. `align-items: center`로 글자 크기가 다른 세 요소의 세로 가운데를 맞춘다.
2. `.add`의 `margin-left: auto`가 남는 공간을 전부 가져가 버튼만 오른쪽 끝으로 간다. `justify-content`를 쓰지 않아도 된다.
3. `.cards`는 `flex-wrap: wrap`이라 카드가 한 줄에 다 못 들어가면 다음 줄로 내려간다.
4. `.card`의 `flex: 1 1 240px`은 240px에서 출발해 남는 폭을 똑같이 나눠 가지고, 모자라면 줄어든다. 240px이 안 들어갈 만큼 좁아지면 다음 줄로 내려간다.
5. `.card`의 `min-width: 0`은 긴 코드 한 줄 때문에 카드가 줄어들지 못하는 문제를 막는다. 덕분에 `.sample`의 말줄임표가 동작한다.
6. 카드 안은 `flex-direction: column`이라 이름과 코드가 세로로 쌓인다.

## 핵심
- 플렉스 항목의 `min-width` 기본값은 `auto`이고, 이는 "내용의 최소 폭 아래로는 줄어들지 않는다"는 뜻이다. 줄바꿈 없는 긴 글자, 코드, 표가 든 항목이 넘치면 `min-width: 0`을 준다.
- `align-self`로 항목 하나만 교차축 정렬을 바꿀 수 있다.
- `flex-direction: column`이면 축이 바뀌어 `justify-content`가 세로, `align-items`가 가로를 맡는다.

## 주의
- `flex: 1`(basis 0)과 `flex: auto`(basis 내용 크기)는 다르다. 앞쪽은 내용이 최소 폭을 넘지 않는 한 같은 폭으로, 뒤쪽은 내용이 긴 항목이 더 넓게 나뉜다.

## body-senior

## 설계 의도
Flexbox는 항목의 내용 크기(또는 basis)를 먼저 재고, 컨테이너에 남거나 모자란 공간을 grow·shrink 비율로 나누는 알고리즘이다. 크기를 미리 정하지 않아도 내용에 맞춰 배치가 결정되므로, 버튼 묶음이나 태그 목록처럼 개수와 길이가 매번 달라지는 한 줄에 강하다. `float`와 `inline-block`으로 흉내 내던 세로 가운데 정렬, 남는 공간 채우기를 정식 기능으로 만든 것이기도 하다.

## 대가
한 번에 한 축만 다룬다. `wrap`으로 여러 줄이 되어도 각 줄은 따로 계산되어, 줄 사이에 열이 맞지 않는다. 마지막 줄에 카드가 하나 남으면 그 카드만 한 줄 전체로 늘어나는 것도 이 때문이다. 열을 맞춰야 하면 Grid로 간다.

## 다른 선택지
- 행과 열이 함께 맞아야 하는 카드 격자, 달력, 페이지 큰 틀은 Grid가 맞다.
- 한 방향으로 쌓기만 하면 되는 세로 목록은 플렉스 없이 일반 블록 흐름과 margin만으로도 충분하다.

## 위험
`order` 속성이나 `row-reverse`·`column-reverse`는 보이는 순서만 바꾸고 HTML 순서는 그대로 둔다. Tab 키 이동과 화면 낭독기는 HTML 순서를 따르므로, 눈으로 보는 순서와 초점 이동 순서가 엇갈린다. 순서가 의미를 가지는 곳에서는 HTML 자체를 원하는 순서로 쓴다.

## example

```vue
<!-- ConceptToolbar.vue: 개념 카드 목록 위의 도구 줄과 카드 줄 -->
<template>
  <header class="toolbar">
    <h2 class="title">내 개념 카드</h2>
    <span class="count">{{ cards.length }}장</span>
    <button class="add" type="button">카드 추가</button>
  </header>
  <ul class="cards">
    <li v-for="card in cards" :key="card.id" class="card">
      <strong>{{ card.name }}</strong>
      <code class="sample">{{ card.sample }}</code>
    </li>
  </ul>
</template>

<script setup>
defineProps({
  cards: { type: Array, required: true }, // [{ id, name, sample }]
})
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center; /* 교차축(세로) 가운데 */
  gap: 8px;
}

.add {
  margin-left: auto; /* 남는 공간을 가져가 오른쪽 끝으로 */
}

.cards {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  padding: 0;
  list-style: none;
}

.card {
  flex: 1 1 240px; /* 240px에서 출발해 남는 폭을 나눈다 */
  min-width: 0; /* 긴 코드 때문에 줄어들지 못하는 것을 막는다 */
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px;
  border: 1px solid #e5e5e5;
}

.sample {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
</style>
```

---
name: CSS Grid 레이아웃
category: css
difficulty: JUNIOR
reference: https://developer.mozilla.org/ko/docs/Web/CSS/Guides/Grid_layout
prereq: Flexbox 레이아웃
---

## summary

CSS Grid는 부모에 행과 열의 선을 먼저 그어 두고, 자식을 그 칸에 놓는 2차원 레이아웃 방식이다. 달력, 카드 격자, 페이지의 머리·본문·옆 칸처럼 가로와 세로를 함께 맞춰야 하는 배치에 쓴다.

## body

## 핵심
- `display: grid`를 건 요소가 그리드 컨테이너이고, 바로 아래 자식이 그리드 항목이다.
- `grid-template-columns`로 열 트랙의 개수와 크기를 정한다. 행을 정하지 않으면 항목 수에 맞춰 암시적 행이 생기고, 그 크기는 `grid-auto-rows`로 정한다.
- `fr`는 고정 크기 트랙과 `gap`을 빼고 남은 공간을 나누는 비율 단위다. `repeat(7, 1fr)`은 같은 비율 열 7개다.
- `minmax(최소, 최대)`는 트랙이 줄고 늘 수 있는 범위다. `repeat(auto-fill, minmax(200px, 1fr))`은 미디어 쿼리 없이 화면 폭에 맞춰 열 개수를 바꾼다.
- 항목은 선 번호(`grid-column: 1 / 3`, `span 2`)나 이름 붙인 영역(`grid-template-areas`와 `grid-area`)으로 놓는다. 따로 정하지 않은 항목은 빈칸을 차례로 채운다.
- Grid 항목끼리는 세로 margin이 합쳐지지 않는다.

## 주의
- `1fr`의 최솟값은 0이 아니라 내용의 최소 크기다. 긴 코드 한 줄이 든 열이 다른 열보다 넓어지면 `minmax(0, 1fr)`로 바꾼다.

## summary-beginner

Grid는 바둑판이에요. 먼저 가로줄과 세로줄을 그어 칸을 만들어 두고, 각 요소에게 "너는 3번째 칸", "너는 두 칸 차지" 하고 자리를 정해 줘요. 줄이 미리 있어서 가로와 세로가 저절로 반듯하게 맞아요.

## summary-junior

컨테이너에 `grid-template-columns`로 열 트랙을 정하고 `gap`으로 간격을 준다. `fr`·`repeat()`·`minmax()`로 트랙 크기를, 선 번호나 `grid-template-areas`로 항목 위치를 정한다. 칸 폭이 내용 때문에 어긋나면 `minmax(0, 1fr)`을 쓴다.

## summary-senior

Grid는 틀(트랙)을 먼저 정하고 내용을 넣는 2차원 모델이라, 행과 열이 함께 맞는 배치와 화면 크기별 재배치를 CSS만으로 처리한다. 대신 보이는 위치와 HTML 순서가 쉽게 갈라지므로 접근성 순서를 따로 챙겨야 한다.

## body-beginner

바둑판이나 엑셀 표를 떠올려 보세요. 줄이 먼저 그어져 있고, 돌이나 숫자는 그 칸에 들어가요. CSS Grid도 부모 요소에 "열은 7개, 간격은 4px" 하고 줄부터 그어요. 그러면 자식 요소들이 첫 칸부터 차례로 들어가고, 7칸이 차면 자동으로 다음 줄로 넘어가요.

Flexbox가 책을 한 줄로 늘어놓는 책꽂이라면, Grid는 가로와 세로가 다 맞춰진 서랍장이에요. 그래서 달력처럼 요일 칸이 위아래로 반듯해야 하는 화면에 잘 맞아요. 큰 요소는 "두 칸을 차지해"라고 하면 옆 칸까지 넓게 써요.

`fr`라는 단위도 자주 나와요. "남은 자리를 몇 조각으로 나눌까"라는 뜻이에요. `1fr 2fr`이면 남은 폭을 1:2로 나눠요.

## 용어
- 그리드 컨테이너: `display: grid`를 건 부모 요소예요
- 트랙: 한 줄의 행 또는 한 줄의 열이에요
- 그리드 선: 트랙 사이의 경계선이에요. 1번부터 번호가 붙어요
- `fr`: 남은 공간을 나누는 비율 단위예요
- 영역: 여러 칸을 묶어 이름을 붙인 사각형 구역이에요

## 언제 보게 되나
AI에게 대시보드나 카드 목록 화면을 만들어 달라고 하면 `grid-template-columns: repeat(...)` 같은 줄을 볼 수 있어요. 왜이코드의 복습 달력처럼 칸이 반듯하게 맞는 화면도 Grid로 그려요.

## body-junior

## 순서 (예제 `ReviewCalendar`)
1. `.page`는 열 두 개(`minmax(0, 1fr)`과 240px)로 나뉘고, `grid-template-areas`가 첫 줄 전체를 `head`, 둘째 줄을 `cal`과 `side`로 이름 붙인다. 각 요소는 `grid-area`로 자기 영역에 들어간다.
2. `.calendar`는 같은 폭 열 7개다. 요일 머리 7개가 첫 줄을 채운다.
3. 1일 칸에만 `gridColumnStart`를 인라인 스타일로 준다. 1일이 수요일이면 4번째 선에서 시작하고, 2일부터는 빈칸을 차례로 따라간다.
4. `grid-auto-rows: minmax(56px, auto)`라 날짜 줄은 최소 56px이고 내용이 많으면 늘어난다.
5. 복습할 카드가 있는 날은 `.due`로 형광펜 색을 칠한다.
6. 40rem보다 좁은 화면에서는 `.page`를 한 열로 바꾸고 영역을 `head`, `cal`, `side` 차례로 한 줄씩 다시 적는다. HTML은 손대지 않는다.

## 핵심
- `auto-fill`은 항목이 모자라도 빈 트랙을 남기고, `auto-fit`은 빈 트랙을 0으로 접어 있는 항목을 늘린다.
- 선 번호 `-1`은 명시적으로 정한 마지막 선이라 `grid-column: 1 / -1`은 한 줄 전체를 뜻한다.
- `grid-template-areas`의 이름 묶음은 사각형이어야 한다. ㄱ자 모양이면 선언 전체가 무효다.

## 주의
- 암시적 트랙은 `grid-template-columns` 바깥에서 생긴다. 정해 둔 열보다 큰 `grid-column` 값을 주면 열이 새로 생겨 배치가 넓어진다.

## body-senior

## 설계 의도
Flexbox가 내용에서 출발해 공간을 나눈다면, Grid는 트랙이라는 틀을 먼저 정하고 내용을 그 틀에 맞춘다. 틀이 부모에 모여 있어 자식 컴포넌트는 자기 위치를 몰라도 되고, 화면 크기가 바뀔 때 부모의 트랙과 영역 정의만 바꾸면 전체 배치가 바뀐다. 예전에는 표나 float로 흉내 내며 HTML 구조까지 레이아웃에 맞춰야 했던 일을 CSS 쪽으로 옮긴 것이다.

## 대가
틀이 부모에 있다는 건 손자 요소가 그 틀을 모른다는 뜻이기도 하다. 카드 안의 제목·본문·버튼 줄을 이웃 카드와 높이까지 맞추려면 `grid-template-rows: subgrid`로 부모 트랙을 물려받아야 한다. subgrid는 2023년 무렵부터 주요 브라우저가 모두 지원하므로, 지원 범위가 더 넓어야 하는 서비스라면 확인한다.

## 다른 선택지
- 한 줄에 항목을 늘어놓고 남는 공간만 나누면 되는 곳은 Flexbox가 단순하다. 큰 틀은 Grid, 칸 안은 Flexbox로 섞어 쓰는 경우가 많다.
- 카드 격자에서 열 개수만 바뀌면 되는 경우 `repeat(auto-fill, minmax(...))` 한 줄이 미디어 쿼리 여러 개보다 낫다.

## 위험
`grid-template-areas`, 선 번호, `order`로 보이는 위치를 바꿔도 Tab 이동과 화면 낭독기는 HTML 순서를 따른다. 예제는 좁은 화면에서도 HTML과 같은 `head`, `cal`, `side` 순서로 쌓아 어긋남이 없다. 예를 들어 옆 칸을 달력 위로 올리는 식으로 영역 순서를 바꾸게 되면, HTML 순서가 여전히 읽는 순서로 자연스러운지 확인한다.

## example

```vue
<!-- ReviewCalendar.vue: 복습 달력 한 달 -->
<template>
  <section class="page">
    <h2 class="head">12월 복습</h2>
    <ol class="calendar">
      <li v-for="w in weekdays" :key="w" class="weekday">{{ w }}</li>
      <li
        v-for="day in days"
        :key="day.date"
        :class="['day', { due: day.dueCount > 0 }]"
        :style="day.date === 1 ? { gridColumnStart: firstWeekday + 1 } : null"
      >
        <span>{{ day.date }}</span>
        <small v-if="day.dueCount">{{ day.dueCount }}장</small>
      </li>
    </ol>
    <aside class="side">오늘 복습할 카드</aside>
  </section>
</template>

<script setup>
defineProps({
  days: { type: Array, required: true }, // [{ date: 1, dueCount: 3 }, ...]
  firstWeekday: { type: Number, required: true }, // 1일의 요일 (0 = 일요일)
})
const weekdays = ['일', '월', '화', '수', '목', '금', '토']
</script>

<style scoped>
.page {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 240px;
  grid-template-areas:
    "head head"
    "cal  side";
  gap: 16px;
}
.head { grid-area: head; }
.side { grid-area: side; }

.calendar {
  grid-area: cal;
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  grid-auto-rows: minmax(56px, auto);
  gap: 4px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.due { background: var(--vn-highlight); }

@media (width < 40rem) {
  .page {
    grid-template-columns: minmax(0, 1fr);
    grid-template-areas: "head" "cal" "side";
  }
}
</style>
```

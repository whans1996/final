---
name: 상호작용 상태 스타일 (:hover·:focus-visible·:disabled)
category: css
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/CSS/Reference/Selectors/:focus-visible
ncs: 2001020711_25v4, 2001020710_25v3
prereq: 캐스케이드와 선택자 명시도
---

## summary

버튼·링크·입력 칸은 마우스를 올림(`:hover`), 포커스를 받음(`:focus`·`:focus-visible`), 누르는 중(`:active`), 쓸 수 없음(`:disabled`) 같은 상태마다 모양이 달라야 사용자가 지금 무엇이 일어나는지 안다. 상태 스타일은 UI 가이드에 정해 두고 컴포넌트마다 같은 규칙으로 쓴다.

## body

## 핵심
- `:focus`는 포커스를 받은 요소에 항상 맞는다. `:focus-visible`은 포커스를 받았고, 브라우저가 "지금은 포커스를 눈에 보여 줘야 한다"고 판단할 때만 맞는다.
- 그 판단은 브라우저의 휴리스틱이다. 보통 키보드(Tab)로 옮겨 왔을 때는 맞고, 마우스로 버튼을 눌렀을 때는 맞지 않는다. 글자를 입력하는 칸은 마우스로 눌러도 보통 맞는다.
- 포커스 표시를 지우지 않는다. `outline: none`만 쓰면 키보드 사용자는 지금 어디에 있는지 알 수 없다. 모양을 바꾸려면 `:focus-visible`에 다른 표시를 준다.
- 포커스 표시도 UI 요소라 주변 색과 3:1 이상의 대비(WCAG 1.4.11)를 갖춰야 저시력 사용자나 밝은 햇빛 아래에서도 보인다.
- 터치 화면에는 마우스를 올린 상태가 없다. 꼭 필요한 정보나 동작을 `:hover`에만 두지 않는다.
- `:disabled`는 `disabled` 속성이 붙은 폼 요소에 맞는다. 이런 요소는 눌리지 않고 Tab 순서에서도 빠진다.

## 주의
- 상태 규칙의 명시도가 같으면 뒤에 쓴 규칙이 이긴다. 보통 기본 → `:hover` → `:focus-visible` → `:active` → `:disabled` 차례로 써서, 쓸 수 없는 버튼이 마우스를 올렸을 때 다시 활성처럼 보이지 않게 한다.

## summary-beginner

버튼은 마우스를 올렸을 때, 키보드로 골랐을 때, 누를 때, 누를 수 없을 때 모습이 달라야 해요. 특히 키보드로 고른 버튼에 보이는 테두리는 "지금 여기예요"라는 표시라서 지우면 안 되고, 모양만 바꾸고 싶으면 `:focus-visible`을 써요.

## summary-junior

상태 스타일은 기본 → `:hover` → `:focus-visible` → `:active` → `:disabled` 차례로 쓴다. 포커스 링은 `outline: none`으로 지우지 말고 `:focus-visible`에서 대비 3:1 이상으로 다시 그린다. 호버는 터치에 없으므로 정보를 호버에만 두지 않는다.

## summary-senior

`:focus-visible`은 "언제 보이나"는 브라우저 휴리스틱에 맡기고 "어떻게 보이나"만 작성자가 정하게 나눈 선택자다. 그래서 마우스 사용자의 시각적 소음 불만과 키보드 접근성을 함께 풀지만, 입력 방식에 따라 표시가 나타났다 사라지는 일관성 문제는 남는다.

## body-beginner

엘리베이터 버튼을 떠올려 볼게요. 손가락을 가까이 대면 살짝 빛나고, 누르면 쏙 들어가고, 눌린 층은 불이 켜지고, 공사 중인 층은 버튼이 회색이라 눌러도 반응이 없어요. 버튼 모양만 보고도 지금 어떤 상태인지 알 수 있죠.

웹 버튼도 상태마다 모양을 바꿔요. 마우스를 올리면(`:hover`) 색이 조금 진해지고, 누르는 동안(`:active`) 살짝 눌린 듯 보이고, 쓸 수 없으면(`:disabled`) 흐려져요.

가장 중요한 건 포커스 표시예요. 마우스 없이 키보드 Tab 키로 버튼 사이를 옮겨 다니는 사람에게 버튼 둘레의 테두리는 "지금 여기 있어요"라는 유일한 표시예요. 그런데 마우스로 누를 때도 테두리가 생겨서 보기 싫다고 지워 버리면, 키보드 사용자는 길을 잃어요. 그래서 `:focus-visible`을 써요. 브라우저가 "이 사람은 키보드로 왔구나"처럼 표시가 필요하다고 볼 때만 테두리를 보여 줘요.

## 용어
- 상태: 버튼이 지금 놓인 처지예요. 올림, 포커스, 누름, 비활성 등이 있어요
- 포커스: 키보드 입력을 받을 요소가 지금 선택된 상태예요
- 포커스 링: 포커스를 받은 요소 둘레에 그려지는 테두리예요
- `outline`: 요소 바깥에 그리는 선이에요. 자리를 차지하지 않아서 포커스 링에 자주 써요
- 의사 클래스: `:hover`처럼 요소의 상태에 따라 맞는 선택자예요. 콜론(`:`)으로 시작해요
- 휴리스틱: 브라우저가 상황을 보고 알아서 정하는 판단 규칙이에요

## 언제 보게 되나요
CSS에서 `button:hover`, `a:focus-visible` 같은 줄을 보거나, 디자인 가이드에 "버튼 상태: 기본·호버·포커스·비활성"이라는 표를 볼 때 이 개념이에요. AI가 만든 CSS에 `outline: none`이 있으면 대신 그려 주는 포커스 표시가 있는지 꼭 확인해요.

Tab 키로 화면을 한 바퀴 돌아보면 포커스 표시가 잘 보이는지 바로 알 수 있어요.

## body-junior

## 핵심
- `:focus-visible`을 쓰면 표시가 나타나는 시점은 바꾸지 않고 모양만 바꾼다. 브라우저 기본 포커스 링도 요즘은 비슷한 휴리스틱으로 보이므로, 기본 링을 지우고 같은 시점에 새 링을 그리는 셈이다.
- 스크립트로 포커스를 옮기는 경우(모달을 열고 첫 버튼에 `focus()`)에도 표시가 필요하다. 이때 보일지는 보통 직전 입력 방식에 따라 브라우저가 정한다.
- `disabled` 속성과 `aria-disabled="true"`는 다르다. `disabled`는 클릭·Tab·폼 제출을 모두 막는다. `aria-disabled`는 보조 기술에 "비활성"이라고 알리기만 하고 포커스와 클릭은 그대로라, 동작은 스크립트로 직접 막아야 한다. 그 대신 Tab으로 가서 "왜 못 누르는지" 안내를 읽을 수 있다.

## 순서 (예제 `AppButton`)
1. `.btn` 기본 모양을 먼저 쓴다. 나머지 상태는 이 값에서 달라지는 부분만 적는다.
2. `@media (hover: hover)` 안에 `:hover`를 둔다. 마우스처럼 올릴 수 있는 기기에서만 적용되어, 터치 뒤 호버 색이 남는 일을 막는다.
3. `:focus-visible`에 `outline`과 `outline-offset`으로 포커스 링을 그린다. 링 색은 배경과 3:1 이상이 되게 고른다.
4. `:active`를 그 뒤에 둔다. 누르는 순간의 피드백이 호버보다 앞서 보여야 하기 때문이다.
5. `:disabled`와 `[aria-disabled="true"]`를 맨 뒤에 둔다. 비활성 모양이 앞의 모든 상태를 덮어야 하기 때문이다.
6. `loading` prop이 참이면 `aria-disabled`를 붙이고 `onClick`에서 이벤트를 보내지 않는다. 버튼에 포커스가 남아 있어 분석 요청을 보내는 중에 포커스를 잃지 않는다.

## 주의
- `outline: none` 뒤에 `box-shadow`로 링을 그리면 Windows 고대비 모드처럼 강제 색 모드에서 그림자가 사라질 수 있다. 링은 `outline`으로 그리기를 권한다.
- `:hover`로만 보이는 삭제 버튼이나 툴팁은 터치와 키보드 사용자에게 없는 기능이 된다. `:focus-visible`이나 `:focus-within`에도 같은 규칙을 걸거나 항상 보이게 둔다.

## body-senior

## 설계 의도
예전에는 사용자 에이전트가 클릭한 버튼에도 포커스 링을 그려, 보기 싫다는 이유로 `outline: none`이 널리 퍼졌고 키보드 접근성이 깨졌다. `:focus-visible`은 표시 시점을 브라우저 휴리스틱에 맡겨 이 갈등을 나눈다. 작성자는 "어떻게 보일지"만 정하면 되고, 키보드 사용자는 늘 표시를 받는다. 상태 스타일을 버튼 컴포넌트 한 곳에 모으는 것도 같은 생각으로, 화면마다 상태를 다시 정하지 않게 한다.

## 다른 선택지
- `:focus`에 링을 두기: 언제나 보이므로 입력 방식에 따라 표시가 사라지지 않는다. 마우스 사용자에게도 링이 보이는 것을 받아들일 수 있다면 가장 단순하고 일관적이다.
- `disabled` vs `aria-disabled`: 잠깐 못 누르는 상태(제출 중)나 이유를 읽어야 하는 상태에는 포커스가 남는 `aria-disabled`, 폼 값까지 보내지 않아야 하는 입력에는 `disabled`를 고른다.
- `:focus-within`: 카드 안 어떤 요소라도 포커스를 받으면 카드 전체를 강조하고 싶을 때 쓴다.

## 위험
- 표시가 입력 방식에 따라 나타났다 사라지는 것 자체가 인지 장애가 있는 사용자나 기기에 익숙하지 않은 사용자를 헷갈리게 할 수 있다. 읽기 위주 사용자가 많은 화면이라면 `:focus`에 항상 보이는 링을 두는 편을 검토한다.
- `aria-disabled`만 바꾸고 클릭 처리를 막지 않으면, 보기에는 비활성인데 실제로는 요청이 나간다. 예제처럼 이벤트를 보내는 함수에서 먼저 막는다.

## example

```css
/* 링크 상태: 같은 명시도라 뒤에 쓴 규칙이 이긴다 */
a.card-link { color: var(--vn-primary); }
a.card-link:hover { text-decoration: underline; }
a.card-link:focus-visible { outline: 2px solid var(--vn-focus); outline-offset: 2px; }

/* 하면 안 되는 예: 대신 그려 주는 표시 없이 지우기 */
/* button:focus { outline: none; } */
```

```vue
<!-- AppButton.vue: 상태 스타일을 한 곳에 모은 버튼 -->
<template>
  <button
    class="btn"
    :type="type"
    :disabled="disabled"
    :aria-disabled="loading ? 'true' : undefined"
    @click="onClick"
  >
    <slot />
  </button>
</template>

<script setup>
const props = defineProps({
  type: { type: String, default: 'button' },
  disabled: { type: Boolean, default: false }, // 클릭·Tab 모두 막는다
  loading: { type: Boolean, default: false },  // 포커스는 남기고 동작만 막는다
})
const emit = defineEmits(['click'])

function onClick(event) {
  if (props.loading) return // aria-disabled는 동작을 막지 않으므로 직접 막는다
  emit('click', event)
}
</script>

<style scoped>
.btn {
  padding: 0.5rem 1rem;
  border: 1px solid var(--vn-border);
  background: var(--vn-surface);
  color: var(--vn-text);
  cursor: pointer;
}
@media (hover: hover) {
  .btn:hover { background: var(--vn-primary-soft); }
}
.btn:focus-visible {
  outline: 2px solid var(--vn-focus); /* 배경과 3:1 이상 */
  outline-offset: 2px;
}
.btn:active { transform: translateY(1px); }
.btn:disabled,
.btn[aria-disabled='true'] {
  opacity: 0.5;
  cursor: not-allowed;
  transform: none; /* 앞의 :active 효과도 덮는다 */
}
</style>
```

---
name: CSS 사용자 정의 속성 (CSS 변수)
category: css
difficulty: SENIOR
reference: https://developer.mozilla.org/ko/docs/Web/CSS/Guides/Cascading_variables/Using_custom_properties
prereq: 캐스케이드와 선택자 명시도
---

## summary

사용자 정의 속성은 `--vn-text: #111111`처럼 하이픈 두 개로 시작하는 이름에 값을 담고 `var(--vn-text)`로 꺼내 쓰는 CSS 기능이다. 보통 속성처럼 캐스케이드와 상속을 따르므로, 조상 요소에서 값만 바꿔 테마·디자인 토큰을 한 번에 바꿀 수 있다.

## body

## 핵심
- 선언은 `--이름: 값;`, 사용은 `var(--이름)`이다. 이름은 대소문자를 구분한다. `var()`는 속성 값 자리에만 들어가고, 미디어 쿼리 조건·선택자·속성 이름 자리에는 쓸 수 없다.
- 보통 속성처럼 자손에게 물려준다. `:root`에 두면 문서 전체에서 쓰고, `.dark`나 컴포넌트 루트에서 다시 선언하면 그 아래만 다른 값이 된다.
- 자바스크립트로 요소 하나에 값을 넣으면 그 요소와 자손만 바뀐다. 쓰기는 `el.style.setProperty('--tile-progress', '40%')`, 읽기는 `getComputedStyle(el).getPropertyValue('--tile-progress')`다.
- 값 안에 다른 `var()`가 있으면 그 변수를 선언한 요소에서 풀어 쓰고, 자손은 이미 풀린 값을 받는다.
- 브라우저는 선언할 때 값을 따지지 않고, 꺼내 쓰는 속성에서 맞는지 본다. `color: var(--gap)`처럼 맞지 않으면 그 속성은 앞 규칙으로 돌아가지 않고 `unset`처럼 동작해 상속값이나 초기값이 된다.
- `var(--이름, 대체값)`의 두 번째 인자는 변수에 쓸 값이 없을 때(선언되지 않았거나 순환 참조로 무효일 때) 쓰인다. 첫 쉼표 뒤 전체가 대체값이다.

## 주의
- 등록하지 않은 변수는 타입이 없어 전환 효과로 부드럽게 바뀌지 않는다. `@property`로 문법과 초기값을 등록하면 색·길이로 다뤄 애니메이션할 수 있다.

## summary-beginner

CSS 변수는 색이나 크기에 붙이는 별명이에요. "우리 브랜드 노랑 = #ffe14d"라고 한 번 정해 두고 여기저기서 별명으로 부르면, 나중에 별명이 가리키는 색 하나만 바꿔도 화면 전체가 같이 바뀌어요.

## summary-junior

`--이름`으로 선언하고 `var(--이름, 대체값)`으로 쓴다. 상속되므로 조상에서 다시 선언해 범위별로 값을 바꾼다. 값은 쓰는 자리에서 검사되어, 맞지 않으면 앞 규칙이 아니라 상속값·초기값이 된다는 점을 기억한다.

## summary-senior

사용자 정의 속성은 런타임에 살아 있는 캐스케이드 값이라, 원시 토큰과 의미 토큰을 나눠 테마를 클래스 하나로 바꾸는 디자인 시스템의 바탕이 된다. 타입 검사가 없고 계산 시점이 선언 요소라는 점이 주된 함정이다.

## body-beginner

친구들 사이에서 쓰는 별명을 떠올려 볼게요. "반장"이라고 부르면 그해 반장이 누구든 그 사람을 가리켜요. 반장이 바뀌어도 "반장 불러 줘"라는 말은 그대로 쓰면 되죠.

CSS 변수도 별명이에요. `--vn-highlight: #ffe14d`라고 "형광펜 색"에 별명을 붙여 두고, 버튼이든 달력 칸이든 `var(--vn-highlight)`라고 부르면 돼요. 나중에 형광펜 색을 바꾸고 싶으면 별명이 가리키는 값 한 줄만 고치면 돼요.

더 좋은 점은, 화면의 한 구역에서만 별명이 다른 값을 가리키게 할 수 있다는 거예요. 다크 모드가 그래요. 화면 맨 바깥에 `dark`라는 표시가 붙으면 "글자 색"이라는 별명이 검정 대신 흰색을 가리키도록 바꿔 두면, 글자를 쓰는 모든 곳이 한 번에 바뀌어요.

## 용어
- 사용자 정의 속성: `--`로 시작하는 이름에 값을 담는 CSS 속성이에요. 흔히 CSS 변수라고 불러요
- `var()`: 변수에 담긴 값을 꺼내 쓰는 함수예요
- `:root`: 문서의 가장 바깥 요소(`html`)를 가리키는 선택자예요
- 디자인 토큰: 색, 간격, 글자 크기처럼 디자인 결정을 이름 붙여 모아 둔 값이에요
- 대체값: 변수가 없을 때 대신 쓰는 값이에요

## 언제 보게 되나
왜이코드 화면 코드를 열면 `var(--vn-border)`, `var(--color-text)` 같은 이름을 볼 수 있어요. 전부 프론트엔드의 `main.css` 한 파일에 모아 둔 디자인 토큰이에요.

## body-junior

## 순서 (예제 `StatTile`)
1. 전역 토큰 `--vn-text`, `--vn-success` 등은 `main.css`의 `:root`(라이트)와 `.dark`(다크)에 이미 있다. `<html>`에 `dark` 클래스가 붙으면 값이 바뀐다.
2. `.tile`은 전역 토큰을 `--tile-accent`, `--tile-soft`라는 컴포넌트용 이름으로 받는다. `--vn-primary-soft`가 없을 때를 대비해 대체값을 둔다.
3. `tone-success`·`tone-danger` 클래스는 같은 두 변수만 다른 토큰으로 다시 선언한다. 아래 `.value`와 `.bar` 규칙은 고치지 않는다.
4. 진행률은 템플릿의 `:style`이 `--tile-progress`를 요소에 직접 넣는다. Vue는 `--`로 시작하는 키를 사용자 정의 속성으로 설정한다.
5. `.bar`의 그라데이션이 `--tile-progress` 지점까지 강조색, 그 뒤를 연한 색으로 칠한다. 값이 없으면 대체값 `0%`라 전부 연한 색이다.

## 핵심
- 컴포넌트 루트에서 별칭을 다시 선언하면, 바깥 테마가 바뀔 때 그 안의 별칭도 새 값으로 다시 계산된다.

## 주의
- 단위를 빼먹은 `--gap: 16`은 선언할 때 오류가 나지 않는다. `padding: var(--gap)`에서 무효가 되어 padding이 초기값 0이 된다. 문법 오류로 걸러지지 않아서, 화면이 왜 붙어 보이는지 한참 찾게 된다.

## body-senior

## 설계 의도
Sass 변수 같은 빌드 타임 치환과 달리, 사용자 정의 속성은 브라우저에 남아 캐스케이드·상속에 참여하는 진짜 속성이다. 그래서 값의 범위를 선택자로 정할 수 있다. 왜이코드 FE는 원시 팔레트 `--vn-*`를 `:root`와 `.dark`에 두고, 예전 화면용 의미 이름 `--color-*`와 Tailwind 색 이름은 그 원시 토큰을 가리키게 했다. 다크 모드는 `<html>`에 클래스 하나를 붙였다 떼는 일로 끝나고, 사용자가 고른 테마를 OS 설정보다 앞세울 수 있다.

## 대가
- 타입이 없다. 오타 난 이름은 조용히 대체값이나 상속값이 되고, 잘못된 단위는 쓰는 자리에서야 무효가 된다. `@property`로 `syntax`를 등록하면 등록 문법에 맞지 않는 선언은 무시되어 이 부분이 줄어든다.
- 계산 시점이 선언 요소다. `:root { --color-primary: var(--vn-primary); }`만 두면, 테마 클래스가 루트가 아닌 자손에 붙었을 때 그 아래에서도 별칭은 루트에서 계산된 라이트 값 그대로다. 그래서 왜이코드 `main.css`는 별칭을 `:root, .dark` 두 선택자에 함께 선언한다.
- 조상에서 값을 바꾸면 그 아래 모든 요소의 스타일을 다시 계산한다. 마우스 위치처럼 자주 바뀌는 값은 `:root`가 아니라 필요한 가장 작은 요소에 둔다.

## 다른 선택지
- Sass·Less 변수: 빌드 때 값으로 바뀐다. 미디어 쿼리 조건에도 쓸 수 있지만 실행 중에 바꿀 수 없다.
- Vue `<style>` 안의 `v-bind()`: 컴포넌트 상태를 해시가 붙은 사용자 정의 속성으로 바꿔 루트 요소에 인라인으로 넣는다. 결국 같은 기능을 쓰는 문법이다.
- Tailwind `@theme`: 토큰을 유틸리티 클래스 이름으로 노출한다. 왜이코드는 `@theme inline`으로 클래스가 `--vn-*`를 그대로 가리키게 해 테마 전환을 변수 쪽에 맡긴다.

## 위험
사용자 입력을 그대로 `setProperty`에 넣으면, 그 변수가 배경 이미지 같은 자리에 쓰일 때 `url(...)` 값으로 외부 주소 요청을 만들게 할 수 있다. 색·숫자처럼 형식이 정해진 값만 검사해서 넣는다. 테마를 첫 칠하기 뒤에 붙이면 잠깐 라이트 화면이 보였다가 바뀌므로, 테마 클래스는 앱 스크립트보다 먼저 실행되는 짧은 인라인 스크립트에서 붙인다.

## example

```vue
<!-- StatTile.vue: 대시보드 지표 타일. 색은 디자인 토큰 변수로만 받는다 -->
<template>
  <article :class="['tile', `tone-${tone}`]" :style="{ '--tile-progress': `${percent}%` }">
    <h3 class="label">{{ label }}</h3>
    <p class="value">{{ value }}</p>
    <div class="bar" role="progressbar" :aria-valuenow="percent" aria-valuemin="0" aria-valuemax="100" />
  </article>
</template>

<script setup>
defineProps({
  label: { type: String, required: true },
  value: { type: String, required: true },
  percent: { type: Number, default: 0 },
  tone: { type: String, default: 'neutral' }, // neutral | success | danger
})
</script>

<style scoped>
/* 전역 토큰(main.css의 :root·.dark)을 컴포넌트용 이름으로 받는다. 여기서 선언해야 테마 전환을 따라간다 */
.tile {
  --tile-accent: var(--vn-text);
  --tile-soft: var(--vn-primary-soft, #f5f5f5);
  padding: 16px;
  border: 1px solid var(--vn-border);
  background: var(--vn-surface);
  color: var(--vn-text);
}
.tone-success {
  --tile-accent: var(--vn-success);
  --tile-soft: var(--vn-success-soft);
}
.tone-danger {
  --tile-accent: var(--vn-danger);
  --tile-soft: var(--vn-danger-soft);
}

.value {
  color: var(--tile-accent);
  font-size: 1.5rem;
}

.bar {
  height: 6px;
  background: linear-gradient(
    to right,
    var(--tile-accent) var(--tile-progress, 0%),
    var(--tile-soft) 0
  );
}
</style>
```

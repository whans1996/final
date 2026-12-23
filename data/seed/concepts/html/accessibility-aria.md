---
name: 웹 접근성 기본 (alt·aria-label·키보드 포커스)
category: html
difficulty: JUNIOR
reference: https://developer.mozilla.org/ko/docs/Learn_web_development/Core/Accessibility/HTML
prereq: 시맨틱 요소 (header·main·nav·section), 폼과 입력 요소 (form·label·input)
ncs: 2001020225_23v6, 2001020708_25v4
---

## summary

웹 접근성은 화면을 보지 못하거나 마우스를 쓰지 못하는 사용자도 같은 기능을 쓸 수 있게 만드는 일이다. 출발점은 세 가지다. 그림에는 `alt`로 대체 글을 주고, 글자 없는 컨트롤에는 `aria-label` 등으로 이름을 주고, 모든 동작을 키보드(Tab·Enter·Space)로 할 수 있게 한다.

## body

## 핵심
- 내용을 전하는 이미지는 `alt`에 그림이 알려 주는 정보를 짧게 적는다. 꾸밈용 이미지는 `alt=""`처럼 값을 비워 "읽을 것 없음"을 밝힌다. 빈 값과 속성 생략은 다르다. 속성이 아예 없으면 낭독기가 대신 읽을 거리를 찾다가 파일 경로를 소리 내기도 한다.
- 아이콘만 있는 버튼처럼 보이는 글자가 없는 컨트롤은 `aria-label`로 이름을 준다. 화면에 제목 글자가 있으면 `aria-labelledby`로 그 요소의 `id`를 가리킨다.
- ARIA는 보조 기술에 알리는 정보만 바꾼다. `div`에 `role="button"`을 달아도 Tab 이동이나 Enter 동작은 생기지 않는다. 같은 일을 하는 HTML 요소가 있으면 그것을 먼저 쓴다.
- Tab 순서는 DOM 순서를 따른다. `tabindex="0"`은 순서에 넣고, `-1`은 스크립트로만 포커스를 줄 수 있게 하며, 1 이상의 값은 화면 순서와 어긋난 이동을 만들기 쉬우니 쓰지 않는다.

## 주의
- `outline: none`으로 포커스 표시를 지우면 키보드 사용자는 지금 어디 있는지 모른다. 바꾸려면 `:focus-visible`로 다른 표시를 준다.
- `aria-hidden="true"`를 포커스 받을 수 있는 요소나 그 조상에 달지 않는다. 포커스는 가는데 낭독기는 아무것도 읽지 않는다.

## summary-beginner

웹 접근성은 누구나 쓸 수 있는 웹을 만드는 일이에요. 그림에는 설명 글을, 글자 없는 버튼에는 이름을 달고, 마우스 없이 키보드만으로도 모든 버튼을 누를 수 있게 해요.

## summary-junior

이미지는 `alt`(꾸밈은 빈 값), 글자 없는 컨트롤은 `aria-label`·`aria-labelledby`로 접근 가능한 이름을 주고, 동작은 `button`·`a` 같은 기본 요소로 만들어 키보드 포커스와 Enter·Space를 그대로 얻는다.

## summary-senior

접근성의 대부분은 올바른 HTML 요소 선택에서 공짜로 나온다. ARIA는 기본 요소로 표현할 수 없는 상태(펼침·실시간 알림 등)를 채우는 보충 수단이고, 잘못 쓰면 아무것도 안 쓴 것보다 나빠진다.

## body-beginner

엘리베이터 버튼을 떠올려 보세요. 숫자 옆에 점자가 있고, 문이 열리면 "3층입니다"라는 안내 방송이 나와요. 눈으로 숫자를 못 보는 사람도 혼자 엘리베이터를 탈 수 있게 한 장치예요.

웹 화면에도 이런 장치가 필요해요. 화면 낭독기는 화면의 글자를 소리로 읽어 주는데, 그림이나 아이콘은 읽을 수가 없어요. 그래서 그림에는 `alt`로 "무엇을 보여 주는 그림인지" 적어 두고, 돋보기 아이콘만 있는 버튼에는 `aria-label="검색"`처럼 이름을 붙여요.

손이 불편해 마우스를 못 쓰는 사람은 키보드의 Tab 키로 버튼 사이를 옮겨 다니고 Enter로 눌러요. `button` 태그로 만든 버튼은 이게 저절로 되지만, `div`에 클릭만 달아 만든 가짜 버튼은 Tab으로 갈 수조차 없어요.

## 용어
- 화면 낭독기: 화면 내용을 소리로 읽어 주는 프로그램이에요
- `alt`: 이미지를 글로 대신 설명하는 속성이에요
- ARIA: 보조 기술에 "이건 버튼이에요, 지금 펼쳐져 있어요" 같은 정보를 더 알려 주는 속성 묶음이에요
- 포커스: 키보드 입력을 받을 요소가 지금 선택된 상태예요. 보통 테두리로 표시돼요

## 언제 보게 되나
AI가 만들어 준 화면에서 `<img>`에 `alt`가 없거나, `<div @click="...">`로 만든 버튼이 보이면 접근성 문제부터 의심해요. 린트 도구가 "alt가 없어요" 같은 경고를 띄울 때도 이 개념이에요.

## body-junior

## 순서 (예제 퀴즈 풀기 화면)
1. `section`을 `aria-labelledby`로 퀴즈 질문(`h2`)과 이어 구역 이름을 준다.
2. 설명 그림에는 그림이 전하는 내용을 `alt`로 적고, 구분선 그림은 `alt=""`로 비운다.
3. 선택지는 `fieldset`·`legend`로 묶고, 각 `radio`를 `label` 안에 넣어 글자를 눌러도 고를 수 있게 한다. 같은 `name`이라 방향키로도 옮겨 다닌다.
4. 힌트 버튼은 아이콘만 있으므로 `aria-label="힌트 보기"`로 이름을 주고, 아이콘 `svg`는 `aria-hidden="true"`로 숨긴다. 펼침 상태는 `aria-expanded`로 알린다.
5. 제출은 `div`가 아니라 `button`이다. Tab으로 오고 Enter·Space로 눌린다.
6. 결과 문구는 처음부터 화면에 있는 `role="status"` 요소에 넣는다. 내용이 바뀌면 낭독기가 하던 말을 마친 뒤 새 문구를 읽어 준다.

## 핵심
- `aria-label`은 요소 안의 글자보다 우선한다. 보이는 글자와 다른 이름을 주면 음성으로 조작하는 사용자가 화면 글자를 말해도 버튼이 반응하지 않는다.
- 역할이 없는 `div`·`span`에 단 `aria-label`은 보조 기술이 무시할 수 있다.
- 오류 문구는 `aria-describedby`로 해당 입력 칸과 이어 준다.

## 주의
- 실시간 알림 영역(`role="status"`, `aria-live`)은 내용을 바꾸기 전에 이미 DOM에 있어야 한다. 알림과 함께 새로 만들면 읽지 않는 낭독기가 있다.
- 색만으로 정답·오답을 구분하지 않는다. 글자나 아이콘을 함께 둔다.

## body-senior

## 설계 의도
브라우저는 DOM에서 접근성 트리를 만들어 운영체제의 보조 기술에 넘긴다. 각 노드는 역할·이름·상태를 갖고, HTML 요소는 이 셋의 기본값을 이미 들고 있다. ARIA는 기본값을 덮어쓰거나 채우는 속성일 뿐 동작은 만들지 않는다. 그래서 "기본 요소를 먼저, 부족한 상태만 ARIA로"가 기본 원칙이다.

## 대가
기본 요소는 모양 제약이 있어서 디자인을 맞추려고 `div`로 다시 만드는 유혹이 생긴다. 그 순간 포커스, 키 처리, 역할, 상태 알림을 전부 직접 구현해야 하고, 콤보 상자·탭·모달처럼 복잡한 위젯은 키보드 규칙(방향키, Esc, 포커스 가두기)까지 맞춰야 한다.

## 다른 선택지
- 모달은 직접 만들기보다 `dialog` 요소의 `showModal()`을 쓴다. 바깥 내용을 비활성으로 만들고 Esc 닫기를 브라우저가 맡는다.
- SPA에서 경로가 바뀌어도 브라우저는 포커스를 옮기지 않는다. 새 화면의 `h1`에 `tabindex="-1"`을 주고 라우터 이동 뒤 포커스를 옮기거나, 알림 영역으로 바뀐 화면 이름을 읽어 준다.
- 정적 검사(eslint 접근성 플러그인)와 자동 점검 도구로 빠진 `alt`·이름을 먼저 걸러 내고, 키보드만으로 화면을 끝까지 써 보는 수동 점검을 더한다.

## 위험
자동 점검을 통과해도 쓸 수 없는 화면이 있다. `aria-label`이 붙어 있어도 "버튼"처럼 뜻 없는 이름이거나, 포커스가 모달 뒤로 빠져나가거나, 글자 대비가 낮은 문제는 도구가 다 잡지 못한다. 일반 글자는 배경과 4.5:1 이상의 대비를 권장 기준으로 삼는다.

## example

```vue
<script setup>
import { ref } from "vue";

const props = defineProps({ quiz: { type: Object, required: true } });
const choice = ref(null);
const result = ref("");
const hintOpen = ref(false);

function submit() {
  result.value = choice.value === props.quiz.answer ? "정답이에요" : "아쉬워요. 해설을 확인해 보세요";
}
</script>

<template>
  <section aria-labelledby="quiz-title">
    <h2 id="quiz-title">{{ quiz.question }}</h2>

    <!-- 내용을 전하는 그림은 alt에 정보를(그림이 퀴즈마다 바뀌니 alt도 퀴즈 데이터에서), 꾸밈 그림은 빈 alt -->
    <img :src="quiz.diagramUrl" :alt="quiz.diagramAlt" />
    <img src="/img/divider.svg" alt="" />

    <fieldset>
      <legend>답을 고르세요</legend>
      <label v-for="(text, i) in quiz.choices" :key="i">
        <input v-model="choice" type="radio" name="quiz-choice" :value="i" />
        {{ text }}
      </label>
    </fieldset>

    <!-- 글자 없는 아이콘 버튼: aria-label로 이름, 펼침 상태는 aria-expanded -->
    <button
      type="button"
      aria-label="힌트 보기"
      :aria-expanded="hintOpen"
      aria-controls="quiz-hint"
      @click="hintOpen = !hintOpen"
    >
      <svg aria-hidden="true" width="16" height="16"><circle cx="8" cy="8" r="7" /></svg>
    </button>
    <p v-show="hintOpen" id="quiz-hint">{{ quiz.hint }}</p>

    <!-- div에 @click을 달지 않는다: button은 Tab·Enter·Space를 기본으로 지원한다 -->
    <button type="button" :disabled="choice === null" @click="submit">제출</button>

    <!-- 처음부터 있는 알림 영역: 내용이 바뀌면 낭독기가 읽어 준다 -->
    <p role="status">{{ result }}</p>
  </section>
</template>
```

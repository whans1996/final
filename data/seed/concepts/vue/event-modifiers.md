---
name: 이벤트 처리와 수식어 (@submit.prevent)
category: vue
difficulty: BEGINNER
reference: https://ko.vuejs.org/guide/essentials/event-handling
---

## summary

`v-on`(줄여서 `@`)은 DOM 이벤트가 일어날 때 실행할 코드를 연결하는 디렉티브다. `@submit.prevent`처럼 점으로 붙이는 수식어가 `preventDefault()` 같은 DOM 처리를 대신해 핸들러는 데이터 로직에 집중한다.

## body

## 핵심
- `v-on:click="handler"` 또는 `@click="handler"`로 쓴다. 값은 인라인 핸들러(`count++`)나 메서드 핸들러(`greet`)다.
- 메서드 핸들러는 네이티브 DOM Event 객체를 자동으로 받는다. 인라인 핸들러에서는 `$event`나 화살표 함수로 이벤트를 넘긴다.
- 이벤트 수식어: `.stop`(전파 중단), `.prevent`(기본 동작 막기), `.self`, `.capture`, `.once`, `.passive`.
- 키 수식어: `@keyup.enter`처럼 키 이름을 붙이면 그 키일 때만 핸들러가 불린다.

## 주의
- 폼 제출 버튼을 눌렀는데 페이지가 새로고침되면 `<form @submit.prevent="onSubmit">`으로 기본 동작을 막는다.
- `.passive`와 `.prevent`는 함께 쓰지 않는다. 브라우저 경고가 날 수 있다.
- 수식어는 적은 순서대로 코드가 만들어지므로 `.prevent.self`와 `.self.prevent`는 다르게 동작한다.

## summary-beginner

버튼을 누르거나 폼을 보낼 때 "이 일을 해 줘"라고 연결하는 방법이 `@click`, `@submit`이에요. 뒤에 `.prevent`처럼 꼬리표를 붙이면 새로고침 같은 브라우저 기본 행동을 막아 줘요.

## summary-junior

`@event="..."`에 인라인 문이나 메서드 이름을 넣어 리스너를 단다. `.prevent`·`.stop`·`.self` 수식어는 `event.preventDefault()`·`stopPropagation()` 호출을 대신하고, `.enter`·`.ctrl`·`.exact` 같은 키 수식어로 조건을 건다.

## summary-senior

DOM 이벤트 세부 처리를 템플릿의 수식어로 옮겨 메서드를 데이터 로직에 집중시킨다. 대가로 수식어 순서가 생성 코드 순서가 되므로, 조합할 때 순서를 의식해야 한다.

## body-beginner

초인종을 떠올려 보세요. 초인종(버튼)이 눌리면 "문을 연다"라는 행동을 미리 연결해 두는 것이 `@click`이에요. 그런데 어떤 초인종은 누르면 집 전체 조명이 깜빡이는 기본 기능이 있다고 해 볼게요. `.prevent`는 그 기본 기능은 끄고 내가 연결한 행동만 하게 하는 꼬리표예요. 폼을 보낼 때 브라우저가 페이지를 새로고침하는 기본 행동을 `@submit.prevent`가 막아 줘요.

## 용어
- **이벤트**: 클릭, 키 입력, 폼 제출처럼 화면에서 일어나는 일이에요.
- **핸들러**: 이벤트가 일어나면 실행되는 코드나 함수예요.
- **v-on / @**: 이벤트와 핸들러를 연결하는 Vue 문법이에요. `@`는 줄임말이에요.
- **수식어**: `.prevent`처럼 점으로 붙이는 꼬리표예요. 이벤트를 어떻게 다룰지 바꿔요.
- **기본 동작**: 폼 제출 시 새로고침처럼 브라우저가 원래 하는 행동이에요.

## 언제 보게 되나
로그인·글쓰기 폼에서 AI가 쓴 `<form @submit.prevent="onSubmit">`과, 검색창의 `@keyup.enter="search"`를 보게 돼요.

## body-junior

## 핵심
- 메서드 vs 인라인 감지: 템플릿 컴파일러는 값이 `foo`, `foo.bar`, `foo['bar']`처럼 식별자·속성 경로면 메서드 핸들러로, `foo()`·`count++`면 인라인 핸들러로 처리한다.
- 인자 넘기기: `@click="say('hello')"`처럼 인라인에서 메서드를 호출하면 이벤트 대신 원하는 인자를 넘길 수 있다. 원래 이벤트도 필요하면 `say('hi', $event)`나 `(event) => say('hi', event)`로 쓴다.
- `.capture`·`.once`·`.passive`는 네이티브 `addEventListener` 옵션과 같다. `.once`는 최대 한 번만 실행된다.
- 시스템 수정 키 `.ctrl`·`.alt`·`.shift`·`.meta`, 정확한 조합을 요구하는 `.exact`, 마우스 버튼 `.left`·`.right`·`.middle`이 있다.

## 순서
수식어는 적은 순서대로 코드가 생성된다.
1. `@click.prevent.self`는 먼저 기본 동작을 막고 그다음 대상 검사를 하므로, 해당 엘리먼트와 자식 모두에서 클릭 기본 동작이 막힌다.
2. `@click.self.prevent`는 대상이 그 엘리먼트일 때만 다음으로 넘어가므로, 해당 엘리먼트 클릭에서만 기본 동작이 막힌다.

## 주의
- `keyup.ctrl`은 ctrl을 누른 상태에서 다른 키를 뗄 때 불린다. ctrl만 뗄 때는 불리지 않는다.
- `@click.ctrl`은 Alt·Shift가 함께 눌려도 실행된다. ctrl만일 때로 제한하려면 `@click.ctrl.exact`를 쓴다.

## body-senior

## 설계 의도
핸들러 안에서 `event.preventDefault()`나 `event.stopPropagation()`을 부르는 일은 매우 흔하다. 문서는 메서드가 DOM 이벤트 세부사항 대신 데이터 로직에만 집중하는 편이 낫다고 보고, 이 처리를 디렉티브 접미사인 수식어로 옮겼다. 덕분에 같은 메서드를 다른 이벤트·다른 조건에서 재사용하기 쉽다.

## 다른 선택지와 기준
- 단순한 상태 변경은 인라인 핸들러, 로직이 길면 메서드 핸들러를 쓴다.
- 이벤트 객체와 커스텀 인자가 모두 필요하면 `$event` 또는 인라인 화살표 함수 중 하나를 고른다.
- 키는 `KeyboardEvent.key` 값을 케밥 케이스로 바꿔 `@keyup.page-down`처럼 바로 쓸 수 있고, 자주 쓰는 키는 `.enter`·`.esc`·`.delete` 같은 별칭이 있다. `.delete`는 Delete와 Backspace를 모두 잡는다.

## 위험
- `.left`·`.right`·`.middle`은 물리 버튼이 아니라 주·보조·보조2 포인팅 이벤트를 뜻한다. 왼손잡이 마우스 설정이나 트랙패드 탭에서는 물리적 위치와 다르게 트리거될 수 있다.
- `.passive`는 브라우저에 기본 동작을 막지 않겠다고 알리므로 `.prevent`와 같이 쓰면 경고가 난다.

## example

```vue
<script setup>
import { ref } from 'vue'

const email = ref('')
const message = ref('')

function onSubmit() {
  // .prevent가 새로고침을 막아 주므로 여기서는 데이터만 다룬다
  message.value = `${email.value}로 로그인 요청`
}

function clear(reason, event) {
  // 인라인 핸들러에서 $event로 원래 이벤트를 넘겨받는다
  console.log(reason, event.type)
  email.value = ''
}
</script>

<template>
  <form @submit.prevent="onSubmit">
    <input v-model="email" @keyup.esc="clear('esc', $event)" placeholder="이메일" />
    <button type="submit">로그인</button>
  </form>
  <!-- 최대 한 번만 실행 -->
  <button type="button" @click.once="clear('once', $event)">한 번만 지우기</button>
  <!-- Ctrl만 눌렀을 때만 실행 -->
  <button type="button" @click.ctrl.exact="clear('ctrl', $event)">Ctrl+클릭</button>
  <p>{{ message }}</p>
</template>
```

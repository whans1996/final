---
name: 폼과 입력 요소 (form·label·input)
category: html
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Learn_web_development/Extensions/Forms/Your_first_form
prereq: 이벤트 처리와 수식어 (@submit.prevent)
---

## summary

`form`은 입력 요소를 묶어 한 번에 제출하는 단위이고, `input`은 값을 받는 칸, `label`은 그 칸의 이름이다. `label`을 입력 칸과 이어 두면 이름을 눌러도 칸이 선택되고 화면 낭독기가 칸의 이름을 읽어 준다. `type`과 `required` 같은 속성으로 브라우저가 기본 검사도 해 준다.

## body

## 핵심
- `label`은 `for` 값을 입력 칸의 `id`와 같게 하거나, 입력 칸을 `label` 안에 넣어 연결한다.
- 서버로 보내지는 이름은 `id`가 아니라 `name`이다. `name`이 없는 칸은 기본 제출 데이터에 들어가지 않는다.
- `type`(`email`·`password`·`number`·`checkbox`·`radio` 등)은 모바일 키보드 모양과 기본 검사를 바꾼다. 같은 `name`을 가진 `radio`끼리는 하나만 고를 수 있다.
- `required`·`minlength`·`pattern`·`min`/`max` 조건을 어기면 브라우저가 제출을 멈추고 안내 말풍선을 띄운다. 이때는 `submit` 이벤트가 일어나지 않는다. `maxlength`는 검사보다 앞서 그 길이를 넘는 입력 자체를 막는다.
- `form` 안의 `button`은 `type`을 안 적으면 제출 버튼이다.

## 주의
- `placeholder`는 `label`을 대신하지 못한다. 글자를 치면 사라지고, 연한 색이라 읽기 어렵다.
- 브라우저 검사는 사용자 편의일 뿐이다. 요청은 얼마든지 조작할 수 있으니 서버에서 다시 검증한다.

## summary-beginner

폼은 종이 신청서와 같아요. 칸마다 "이메일", "비밀번호" 같은 이름표(`label`)가 붙어 있고, 다 채운 뒤 제출 버튼을 누르면 한꺼번에 보내져요. 빈칸이나 잘못된 형식이 있으면 브라우저가 먼저 알려 줘요.

## summary-junior

`label`은 `for`/`id`로 입력 칸과 이어 접근 가능한 이름을 만들고, 제출 데이터의 키는 `name`이다. `type`·`required` 등 제약 검사를 통과해야 `submit` 이벤트가 일어나므로, Vue의 `@submit.prevent` 처리기는 검사를 통과한 뒤에만 실행된다.

## summary-senior

HTML 폼은 입력 수집·검증·전송을 브라우저가 기본으로 맡는 선언형 모델이다. SPA에서 전송을 스크립트로 바꿔도 연결된 이름, 키보드 제출, 제약 검사 같은 기본 동작은 그대로 쓸 수 있으니 버리지 않는 편이 낫다.

## body-beginner

은행에서 쓰는 종이 신청서를 떠올려 보세요. 칸 옆에 "이름", "연락처" 같은 제목이 적혀 있고, 다 쓰면 창구에 한 번에 내요. 직원은 빈칸이 있으면 "여기 비었어요" 하고 돌려줘요.

HTML 폼도 똑같아요. `form`이 신청서 한 장, `input`이 빈칸, `label`이 칸 옆의 제목이에요. `label`을 칸과 제대로 이어 두면 좋은 점이 두 가지 있어요. 작은 체크 상자 대신 글자를 눌러도 선택되니까 손가락으로 누르기 쉬워지고, 화면을 소리로 듣는 사용자에게 "이메일, 입력 칸"처럼 칸의 이름을 읽어 줄 수 있어요.

빈칸을 확인하는 직원 역할은 브라우저가 해요. `required`를 붙인 칸이 비어 있으면 제출 전에 말풍선으로 알려 줘요.

## 용어
- 폼(form): 여러 입력 칸을 묶어 한 번에 보내는 단위예요
- `input`: 글자, 체크, 선택 같은 값을 받는 칸이에요. 닫는 태그가 없어요
- `label`: 입력 칸의 이름표예요
- `name`: 서버로 보낼 때 값에 붙는 이름이에요
- 제출(submit): 폼에 적은 값을 한꺼번에 보내는 동작이에요

## 언제 보게 되나
로그인, 회원 정보 수정, 퀴즈 답안 제출처럼 사용자가 값을 적는 화면이면 어디서나 봐요. AI가 만든 Vue 화면에서 `<form @submit.prevent="...">`가 보이면 브라우저의 기본 제출(페이지 이동)을 막고 스크립트로 보내는 폼이에요.

## body-junior

## 순서 (예제 회원가입 폼)
1. `form`에 `@submit.prevent="signUp"`을 단다. 기본 제출은 페이지를 새로 불러오므로 막고, 대신 `signUp`이 `fetch`로 JSON을 보낸다.
2. 이메일 칸은 `type="email"`과 `required`를 달고, `label`의 `for`를 칸의 `id`와 같은 `signup-email`로 맞춘다.
3. 비밀번호 칸은 `type="password"`, `minlength="8"`, `autocomplete="new-password"`를 단다. 마지막 값은 비밀번호 관리자에게 "새 비밀번호를 만드는 칸"이라고 알려 준다.
4. 설명 수준은 `radio` 세 개를 같은 `name="level"`로 묶는다. 묶음 제목은 `fieldset`과 `legend`로 붙이고, 각 선택지는 `label` 안에 칸을 넣는 방식으로 연결한다.
5. "지우기" 버튼은 `type="button"`으로 적는다. 빼먹으면 폼 안 버튼이라 제출 버튼이 된다.
6. 사용자가 "가입하기"를 누르거나 입력 칸에서 Enter를 치면 브라우저가 먼저 제약을 검사한다. 통과하면 `submit` 이벤트가 일어나 `signUp`이 실행된다.

## 핵심
- `disabled` 칸은 기본 제출 데이터에서 빠지고, `readonly` 칸은 들어간다.
- `autocomplete`에 `email`·`current-password`·`new-password` 같은 값을 주면 자동 완성과 비밀번호 관리자가 정확히 동작한다.
- 스크립트에서 `form.submit()`을 부르면 제약 검사와 `submit` 이벤트를 모두 건너뛴다. 검사를 거치게 하려면 `form.requestSubmit()`을 쓴다.

## 주의
- 요청이 끝날 때까지 제출 버튼을 `disabled`로 바꿔 같은 내용이 두 번 전송되지 않게 한다.
- 오류 문구를 띄웠다면 칸과 이어 둬야(`aria-describedby`) 화면 낭독기 사용자도 무엇이 틀렸는지 듣는다.

## body-senior

## 설계 의도
HTML 폼은 스크립트 없이도 입력을 모아 서버로 보내도록 만든 선언형 장치다. `name`/값 쌍, `action`·`method`, 제약 속성만 적으면 키보드 제출, 검사, 전송을 브라우저가 처리한다. SPA는 전송 부분만 스크립트로 바꾸고 나머지 기본 동작은 그대로 빌려 쓰는 구조가 가장 적은 코드로 접근성까지 챙기는 길이다.

## 대가
브라우저 기본 검사 말풍선은 모양과 문구를 마음대로 바꾸기 어렵고 브라우저마다 다르게 보인다. 디자인을 맞추려고 `novalidate`로 끄면 같은 검사와 오류 안내, 오류 칸으로 포커스 옮기기를 직접 만들어야 한다.

## 다른 선택지
- 기본 검사를 켜 두고 `setCustomValidity()`로 문구만 바꾸는 방법이 있다.
- 검사 규칙이 많으면 스키마 기반 검증 라이브러리로 FE·BE 규칙을 한 정의에서 관리하기도 한다. 그래도 서버의 Bean Validation 같은 최종 검증은 따로 둔다.
- 입력 칸을 `div`와 클릭 처리기로 흉내 내지 않는다. 키보드 조작, 자동 완성, 제출 연결을 모두 잃는다.

## 위험
비밀번호 칸을 `type="text"`로 두거나 `GET` 폼으로 보내면 값이 화면이나 주소창, 서버 접근 기록에 남는다. 민감한 값은 `password` 칸과 `POST` 본문으로 보낸다.

## example

```vue
<script setup>
import { reactive, ref } from "vue";

const form = reactive({ email: "", password: "", level: "BEGINNER" });
const sending = ref(false);
const levels = [
  { value: "BEGINNER", label: "입문" },
  { value: "JUNIOR", label: "주니어" },
  { value: "SENIOR", label: "시니어" },
];

function clearForm() {
  form.email = "";
  form.password = "";
}

// 브라우저 기본 검사(required·type=email·minlength)를 통과해야 여기까지 온다
async function signUp() {
  sending.value = true;
  try {
    await fetch("/api/members", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(form),
    });
  } finally {
    sending.value = false;
  }
}
</script>

<template>
  <form @submit.prevent="signUp">
    <label for="signup-email">이메일</label>
    <input id="signup-email" v-model.trim="form.email" type="email" name="email" autocomplete="email" required />

    <label for="signup-password">비밀번호 (8자 이상)</label>
    <input
      id="signup-password"
      v-model="form.password"
      type="password"
      name="password"
      autocomplete="new-password"
      minlength="8"
      required
    />

    <fieldset>
      <legend>처음 볼 설명 수준</legend>
      <label v-for="lv in levels" :key="lv.value">
        <input v-model="form.level" type="radio" name="level" :value="lv.value" />
        {{ lv.label }}
      </label>
    </fieldset>

    <button type="button" @click="clearForm">지우기</button>
    <button type="submit" :disabled="sending">가입하기</button>
  </form>
</template>
```

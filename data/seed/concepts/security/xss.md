---
name: XSS (교차 사이트 스크립팅) 방어
category: security
difficulty: JUNIOR
reference: https://developer.mozilla.org/en-US/docs/Web/Security/Attacks/XSS
prereq: 쿠키와 세션
---

## summary

XSS는 사용자가 넣은 값이 페이지 안에서 코드로 해석되어, 그 페이지를 연 다른 사람의 브라우저에서 공격자 스크립트가 도는 문제다. 스크립트는 우리 사이트 권한으로 돌기 때문에 화면 조작, 사용자 대신 API 호출, 읽을 수 있는 토큰 유출로 이어진다.

## body

## 핵심
- 값이 들어오는 길에 따라 나눈다. 저장해 둔 글이 모든 방문자에게 보이는 저장형, 요청 값(검색어·URL 파라미터)이 응답에 그대로 비치는 반사형, 프론트 코드가 값을 직접 HTML로 넣는 DOM 기반이 있다.
- 첫 방어선은 넣는 순간의 처리다. 글자로만 보이게 바꾸는 인코딩(이스케이프)이 기본이고, HTML을 살려야 할 때만 위험한 부분을 걸러내는 정화를 쓴다.
- Vue 템플릿의 `{{ }}` 출력은 글자 노드로 들어가 HTML로 해석되지 않는다. 반대로 `v-html`, `innerHTML`은 문자열을 HTML로 해석하므로 넣기 전에 정화가 필요하다.
- 두 번째 방어선은 콘텐츠 보안 정책(CSP)이다. 허용하지 않은 스크립트가 실행되지 않게 브라우저에 규칙을 준다.

## 주의
- 링크 주소(`href`)에 사용자 값을 넣으면 `javascript:`로 시작하는 주소가 클릭 시 실행될 수 있다. 템플릿의 자동 인코딩은 이것을 막지 않으므로 허용할 스킴을 직접 확인한다.
- LLM이 만든 설명도 외부 입력이다. 바이브노트는 AI 설명과 카드 본문을 HTML로 넣지 않고, 굵게·코드 같은 몇 가지 표기만 직접 해석해 글자로 그린다. 다른 화면에서 HTML을 그려야 한다면 사용자 글과 똑같이 정화를 거친다.

## summary-beginner

XSS는 글자인 척 들어온 명령이 다른 사람 화면에서 몰래 실행되는 공격이에요. 남이 쓴 내용은 화면에 넣기 전에 "그냥 글자"로 바꿔 두면 막을 수 있어요.

## summary-junior

외부 값이 인코딩·정화 없이 HTML·속성·URL 자리에 들어가면 스크립트로 실행된다. `{{ }}` 출력을 기본으로 쓰고, `v-html`에는 정화한 값만 넣고, CSP를 보조로 둔다.

## summary-senior

XSS 방어는 삽입 위치별 인코딩·정화라는 1차 방어와, 뚫렸을 때 실행을 막는 CSP라는 2차 방어를 겹치는 구조다. 어느 한쪽만 믿으면 설정 하나가 어긋날 때 바로 무너진다.

## body-beginner

반 친구들이 쪽지를 써서 게시판에 붙인다고 해 볼게요. 쪽지는 읽기만 하면 되는데, 이 게시판은 쪽지에 "이걸 본 사람은 사물함 비밀번호를 크게 말하기"라고 적혀 있으면 정말로 그대로 따라 하는 이상한 게시판이에요. 브라우저가 바로 그래요. 페이지 안에 코드처럼 생긴 글이 섞이면 실행해 버려요.

그래서 바이브노트는 회원이 쓴 글이나 AI가 만든 설명을 화면에 넣을 때 "이건 그냥 글자야"라고 표시해서 넣어요. 그러면 `<` 같은 기호가 섞인 명령처럼 생긴 글도 화면에 글자 그대로 보일 뿐 실행되지 않아요.

## 용어
- **XSS(교차 사이트 스크립팅)**: 남의 코드를 우리 사이트 코드처럼 실행시키는 공격이에요.
- **스크립트**: 브라우저가 실행하는 자바스크립트 코드예요.
- **인코딩(이스케이프)**: `<`, `>` 같은 기호를 화면용 글자로 바꿔 HTML로 해석되지 않게 하는 처리예요.
- **정화(새니타이즈)**: HTML은 살리되 위험한 태그·속성만 골라 지우는 처리예요.
- **CSP**: "이 페이지에서는 이런 스크립트만 실행해도 된다"고 브라우저에 알려 주는 규칙이에요.

## body-junior

## 순서
1. 공격자가 커뮤니티 댓글에 `<img src=x onerror="...">`를 저장한다.
2. 그 댓글을 보여 주는 화면이 `v-html`로 내용을 넣는다고 하자. (바이브노트 댓글 화면은 `v-html`을 쓰지 않는다.)
3. 브라우저가 `<img>` 요소를 만들고, 이미지 로드가 실패하면서 `onerror` 속성의 코드가 실행된다.

`innerHTML`로 넣은 `<script>` 태그는 실행되지 않지만, 위처럼 이벤트 속성을 쓰면 실행된다. 그래서 "script 태그만 지우면 된다"는 처리로는 부족하다.

## 방어 고르기
- 글자로만 보이면 되는 값: `{{ memo }}`로 출력한다. 가장 단순하고 안전하다.
- HTML 서식이 꼭 필요한 값: 널리 쓰이는 정화 라이브러리(DOMPurify 등)로 걸러낸 결과만 `v-html`에 넣는다. 굵게·코드 정도만 필요하면 그 표기만 직접 해석해 컴포넌트로 그리는 편이 더 안전하다.
- 링크 주소: `new URL()`로 해석해 `http:`·`https:`인지 확인한 뒤 바인딩한다.

## 주의
- 정화 규칙을 정규식으로 직접 만드는 것은 피하는 편이 좋다. HTML 해석 규칙이 복잡해서 빠져나갈 틈이 생기기 쉽다.
- 토큰을 `HttpOnly` 쿠키에 두면 스크립트가 토큰을 읽지는 못하지만, 그 페이지에서 사용자 대신 요청을 보내는 것까지 막지는 못한다.

## body-senior

## 설계 관점
외부 값이 어디에 꽂히느냐에 따라 위험이 다르다. Vue의 `{{ }}`와 일반 속성 바인딩은 값을 글자로만 다루지만, `:href`에 들어간 `javascript:` 주소나 `:onclick` 같은 이벤트 속성, 동적으로 만든 `<script>`·`<style>` 안은 그 보호 밖이다. 그래서 출력마다 인코딩을 맞추는 것보다, 외부 값이 이런 자리에 닿지 않게 컴포넌트 구조를 정하는 편이 근본 해법이다.

## 다른 선택지
- 렌더링 형식 바꾸기: LLM 설명을 HTML 대신 마크다운 일부 문법만 해석하는 컴포넌트로 그리면 정화할 범위가 좁아진다.
- Trusted Types: CSP로 켜면 `innerHTML` 같은 위험한 대입에 일반 문자열을 넘길 때 오류가 나고, 미리 등록한 정책 함수가 만든 값만 통과한다. 정화를 대신해 주지는 않으므로 정책 함수 안에 쓸 정화 도구는 따로 고른다.
- 엄격한 CSP: nonce나 hash가 맞는 스크립트만 실행시키면, 주입된 인라인 스크립트와 인라인 이벤트 핸들러가 막힌다.

## 대가
엄격한 CSP는 인라인 스크립트·인라인 이벤트 핸들러를 쓰던 코드를 고쳐야 적용할 수 있다. 그래서 먼저 보고 전용 헤더(`Content-Security-Policy-Report-Only`)로 위반만 모아 본 뒤 차단으로 바꾸는 순서를 권한다. CSP는 예비 방어이므로, 이것을 이유로 출력 인코딩을 생략하지 않는다.

## example

```js
// 인코딩이 하는 일: HTML 특수 문자를 화면용 글자로 바꾼다
function escapeHtml(text) {
  return text
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

const comment = '<img src=x onerror="fetch(`/api/notifications`)">';
console.log(escapeHtml(comment));
// &lt;img src=x onerror=&quot;fetch(`/api/notifications`)&quot;&gt;

// 링크 주소는 스킴을 확인한다
function safeLink(input) {
  try {
    const url = new URL(input, "https://vibenote.example");
    return ["http:", "https:"].includes(url.protocol) ? url.href : "#";
  } catch {
    return "#";
  }
}
console.log(safeLink("javascript:alert(1)")); // #
console.log(safeLink("/concepts/12")); // https://vibenote.example/concepts/12
```

```vue
<!-- HTML 서식을 꼭 살려야 하는 화면의 예 (바이브노트는 v-html 대신 직접 해석한 블록을 텍스트로 그린다) -->
<script setup>
import { computed } from "vue";
import DOMPurify from "dompurify";

const props = defineProps({ memo: String, explanationHtml: String, link: String });

// 서식이 필요한 HTML만 정화해서 v-html에 넣는다
const safeExplanation = computed(() => DOMPurify.sanitize(props.explanationHtml ?? ""));
const safeHref = computed(() => {
  try {
    const url = new URL(props.link ?? "", window.location.origin);
    return ["http:", "https:"].includes(url.protocol) ? url.href : "#";
  } catch {
    return "#";
  }
});
</script>

<template>
  <p>{{ memo }}</p>
  <div v-html="safeExplanation"></div>
  <a :href="safeHref">참고 링크</a>
</template>
```

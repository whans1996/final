---
name: XSS (교차 사이트 스크립팅) 방어
category: security
difficulty: JUNIOR
reference: https://developer.mozilla.org/en-US/docs/Web/Security/Attacks/XSS
---

## summary

XSS는 공격자가 게시글·댓글 같은 입력에 스크립트를 넣어, 다른 사용자의 브라우저에서 실행되게 하는 공격이다. 토큰·쿠키 탈취나 사용자 대신 요청 보내기로 이어진다.

## body

## 핵심
- 저장형(DB에 저장된 글), 반사형(URL 파라미터가 그대로 출력), DOM 기반(프론트 코드가 위험하게 삽입)이 있다.
- 기본 방어는 **출력할 때 이스케이프**다. Vue의 `{{ }}`는 자동으로 이스케이프한다.
- 위험한 지점: Vue `v-html`, `innerHTML`, 마크다운을 HTML로 변환해 그대로 넣는 코드.
- HTML을 꼭 보여 줘야 하면 허용 태그만 남기는 sanitizer(예: DOMPurify)를 거친다.
- 추가 방어: 토큰을 HttpOnly 쿠키에 두기, Content-Security-Policy 헤더.

## AI 코드에서 보이는 모습
마크다운 미리보기·AI 설명 렌더링에서 `v-html="marked(text)"`처럼 변환 결과를 그대로 넣는 코드가 XSS 통로가 된다. LLM 출력도 신뢰할 수 없는 입력으로 다룬다.

## 주의
- 입력 시점에 태그를 지우는 것만으로는 부족하다. 출력 위치(HTML 본문, 속성, URL, 스크립트)마다 필요한 처리가 다르다.
- `href`에 사용자 입력을 넣으면 `javascript:` 주소가 실행될 수 있다.

## summary-beginner

누군가 댓글에 글자 대신 "몰래 실행될 명령"을 숨겨 두면, 그 댓글을 보는 다른 사람 브라우저에서 명령이 실행돼요. 이런 공격이 XSS예요. 화면에 넣기 전에 명령이 글자로만 보이게 바꿔 주면 막을 수 있어요.

## summary-junior

XSS는 외부 입력이 정화 없이 페이지에 들어가 스크립트로 실행되는 공격이다. 기본 방어는 출력 인코딩과 HTML 정화(DOMPurify 등)이고, Content Security Policy가 보조 방어선이 된다.

## summary-senior

XSS 방어는 "입력이 실행 가능한 코드가 되지 않게" 하는 1차 방어와 "들어와도 실행되지 않게" 하는 CSP 2차 방어를 겹친다. 템플릿의 자동 인코딩은 편하지만 삽입 위치에 따라 보호 범위가 달라 과신하면 위험하다.

## body-beginner

학교 게시판에 누가 "이 쪽지를 읽은 사람은 지갑을 책상 위에 두세요"라고 적었다고 해 볼게요. 사람은 그냥 웃고 넘기지만, 브라우저는 페이지에 들어온 코드를 시키는 대로 실행해 버려요. 그래서 쪽지 내용을 "읽기만 하는 글자"로 바꿔서 붙여야 해요.

## 용어
- **XSS(교차 사이트 스크립팅)**: 공격자의 코드를 우리 사이트의 코드인 것처럼 실행시키는 공격이에요.
- **동일 출처 정책**: 서로 다른 사이트의 코드가 서로의 데이터를 건드리지 못하게 막는 브라우저의 기본 규칙이에요. XSS는 이 규칙을 피해 가요.
- **인코딩(이스케이프)**: `<` 같은 특수 문자를 화면용 글자로 바꿔, HTML로 해석되지 않게 하는 처리예요.
- **정화(sanitize)**: HTML에서 위험한 부분만 골라 지우는 처리예요.

댓글, 게시글, 프로필 소개, 검색어 표시처럼 사용자가 쓴 내용을 화면에 다시 보여 주는 곳이면 어디서나 생길 수 있어요. AI가 만든 화면 코드에서 사용자 글을 HTML로 그대로 넣는 부분이 있는지 먼저 찾아보세요.

## body-junior

## 핵심
- XSS가 생기려면 두 조건이 겹친다. 외부 입력을 받고, 그 입력을 실행되지 않게 처리하지 않은 채 페이지에 넣는 것이다.
- 입력 통로는 URL 파라미터만이 아니다. 저장된 댓글처럼 모든 방문자에게 반복해서 보이는 저장형 XSS는 특히 피해가 크다.
- 클라이언트 렌더링에서는 `Element.innerHTML`처럼 문자열을 HTML로 해석하는 API가 위험 지점이다. 서버 렌더링에서는 템플릿에 값을 끼워 넣는 순간이 위험 지점이다.

## 순서
1. 공격자가 `<img src=x onerror=...>` 같은 값을 URL이나 댓글에 넣는다.
2. 페이지가 그 값을 인코딩 없이 HTML로 넣는다.
3. 브라우저가 `<img>` 요소를 만들고, 이미지 로드가 실패하면서 `onerror` 코드가 실행된다.

그래서 방어는 2단계에 둔다. 값을 넣기 직전에 인코딩하거나 정화하면 3단계가 일어나지 않는다.

## 주의
- 템플릿 엔진의 자동 인코딩을 끄는 기능(Django의 safe 필터, React의 `dangerouslySetInnerHTML`)을 쓰면 정화 책임이 개발자에게 넘어온다. Vue 프로젝트라면 HTML을 그대로 넣는 지시어(`v-html`)를 쓰는 곳을 먼저 점검하는 습관을 들인다.
- 정화는 직접 구현하기 어렵다. OWASP 등 많은 전문가가 권하는 DOMPurify 같은 검증된 라이브러리를 쓴다.

## body-senior

## 설계 관점
인코딩 규칙은 삽입 위치마다 다르다. 태그 사이 본문, 속성 값, `<script>`·`<style>` 안은 브라우저가 해석하는 방식이 달라서, 한 곳에서 안전한 처리가 다른 곳에서는 안전하지 않다. 템플릿 엔진의 인코딩은 주로 본문 위치를 겨냥한다. 예를 들어 따옴표 없는 속성 값에 넣으면 `onmouseover=alert(1)` 같은 값이 인코딩을 통과해 실행될 수 있다. 이벤트 핸들러 속성이나 `<iframe>`의 `src`에 입력을 넣는 것, `<script>`·`<style>` 안에 넣는 것은 거의 항상 위험하다고 보는 편이 맞다.

## 다른 선택지
- Trusted Types API는 HTML을 받는 위험 API에 정화 함수를 거친 값만 들어가게 강제하는 틀이다. 정화 함수 자체는 제공하지 않으므로 DOMPurify 같은 라이브러리와 함께 쓴다. 아직 브라우저 지원이 고르지 않다.
- 엄격한 CSP는 nonce나 hash로 허용할 스크립트를 지정한다. 주입된 `<script>`는 맞는 값이 없어 실행되지 않고, 인라인 이벤트 핸들러·`javascript:` URL·`eval()` 같은 통로도 막힌다.

## 위험
CSP는 앞선 방어가 뚫렸을 때를 위한 예비책이다. CSP만 믿고 출력 인코딩을 생략하면 정책 설정이 조금만 느슨해져도 바로 뚫린다. 신뢰할 만한 템플릿 엔진을 쓰되, 그 문서에서 보호의 한계를 확인해 두는 것이 출발점이다.

## example

```vue
<!-- 안전: 자동 이스케이프 -->
<p>{{ comment.content }}</p>
```

```vue
<!-- 위험: 입력에 <img src=x onerror=alert(1)>이 있으면 실행된다 -->
<div v-html="comment.content"></div>
```

```vue
<!-- 마크다운을 보여 줘야 할 때 -->
<script setup>
import { computed } from "vue";
import { marked } from "marked";
import DOMPurify from "dompurify";

const props = defineProps({ markdown: String });
const safeHtml = computed(() => DOMPurify.sanitize(marked.parse(props.markdown ?? "")));
</script>

<template>
  <div v-html="safeHtml"></div>
</template>
```

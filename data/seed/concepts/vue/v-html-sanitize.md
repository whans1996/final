---
name: v-html과 XSS (HTML 정화)
category: vue
difficulty: JUNIOR
reference: https://ko.vuejs.org/guide/best-practices/security
prereq: XSS (교차 사이트 스크립팅) 방어
ncs: 2001020225_23v6, 2001020611_25v6
---

## summary

Vue는 `{{ }}`와 속성 바인딩 값을 자동으로 이스케이프하지만, `v-html`은 문자열을 HTML 그대로 넣는다. 사용자 입력을 v-html에 넣으면 스크립트가 실행될 수 있으므로 정화한 문자열만 넣는다.

## body

## 핵심
- `{{ userText }}`는 자동 이스케이프되어 `<script>`가 글자로 보인다. 브라우저의 `textContent` 같은 네이티브 API로 처리된다.
- `:title="value"` 같은 동적 속성 바인딩도 `setAttribute` 같은 네이티브 API로 이스케이프된다.
- `v-html`(렌더 함수의 `innerHTML`)은 이스케이프 없이 HTML을 그대로 렌더링한다. HTML이 안전하다고 확신할 때만 쓰는 기능이다.
- 사용자 입력을 그대로 v-html에 넣는 대신, 정화 라이브러리를 거친 문자열만 넣기를 권한다. 글자만 보여 주면 되는 곳은 `{{ }}`를 쓴다.

## 주의
- Markdown을 HTML로 바꾼 결과도 사용자 입력이다. 변환한 뒤 정화하고 나서 v-html에 넣는다.
- 사용자 입력을 컴포넌트 템플릿 문자열에 이어 붙이는 대신, 데이터로 넘겨 `{{ }}`로 출력한다. 신뢰할 수 없는 템플릿은 임의의 JavaScript 실행을 허용하는 것과 같다.
- 사용자 URL을 `:href`에 넣을 때는 `javascript:` 실행을 막도록 정화된 URL만 넣고, 그 정화는 백엔드에서 저장 전에 하는 편이 좋다.

## summary-beginner

Vue는 화면에 글자를 넣을 때 위험한 태그를 "그냥 글자"로 바꿔 줘요. 그런데 v-html은 이 보호막을 끄고 HTML을 그대로 넣기 때문에, 남이 쓴 글은 깨끗이 걸러서 넣어야 해요.

## summary-junior

텍스트 보간과 속성 바인딩은 자동 이스케이프되지만 `v-html`·`innerHTML`은 문자열을 HTML로 렌더링한다. 사용자 제공 HTML은 정화 라이브러리로 거른 뒤 `computed`로 만든 안전한 문자열만 바인딩한다.

## summary-senior

Vue는 기본 출력을 이스케이프해 실수로 인한 삽입을 막고, HTML 렌더링은 v-html로 명시하게 해 책임을 개발자에게 넘겼다. 정화는 위험을 줄이는 수단이다. 별개로 문서는 샌드박스 iframe 밖의 사용자 HTML을 100% 안전하다고 보지 않는다.

## body-beginner

편지를 대신 읽어 주는 비서를 떠올려 보세요. 보통 비서는 편지에 "금고를 열어라"라고 적혀 있어도 그 문장을 소리 내어 읽기만 해요. Vue의 `{{ }}`가 이렇게 동작해서, 사용자 글에 위험한 코드가 있어도 글자로만 보여요. 그런데 `v-html`은 비서에게 "편지에 적힌 대로 해"라고 시키는 것과 같아요. 그래서 남이 쓴 글을 v-html에 넣을 때는 위험한 부분을 먼저 걸러 낸 깨끗한 글만 넣어요. 걸러도 100% 안전하다는 보장은 없어서 조심해야 해요.

## 용어
- **이스케이프**: `<`를 `&lt;`처럼 바꿔서 태그가 아니라 글자로 보이게 하는 일이에요.
- **v-html**: 문자열을 HTML로 해석해 화면에 넣는 Vue 속성(템플릿 태그에 붙이는 특별한 표시)이에요.
- **Markdown**: 글에 `#`·`*` 같은 기호로 제목·굵게를 적는 서식이에요.
- **XSS(교차 사이트 스크립팅)**: 공격자가 넣은 스크립트가 다른 사용자의 브라우저에서 실행되는 공격이에요.
- **정화(sanitize)**: HTML에서 스크립트처럼 위험한 부분을 지우고 안전한 태그만 남기는 일이에요.

## 언제 보게 되나
게시글이나 메모를 Markdown으로 받아 HTML로 바꿔 보여 주는 화면에서 AI가 `v-html`을 쓰는 코드를 보게 돼요. 그때 정화 단계가 있는지 꼭 확인하세요.

## body-junior

## 핵심
- 자동 이스케이프: `<h1>{{ s }}</h1>`에 `'<script>alert("hi")</script>'`가 들어오면 `&lt;script&gt;...`로 바뀌어 스크립트가 실행되지 않는다. `:title="s"`에 `'" onclick="..."'`를 넣어 속성을 닫고 HTML을 끼워 넣는 시도도 이스케이프로 막힌다.
- 명시적 HTML 렌더링: 템플릿의 `v-html`, 렌더 함수의 `h('div', { innerHTML })`, JSX의 `innerHTML`은 이스케이프하지 않는다.
- 사용자 HTML을 보여 줘야 한다면 원본 문자열 대신 정화 라이브러리(예: DOMPurify)를 거친 문자열을 `computed`로 만들어 v-html에 바인딩하기를 권한다 (정화 라이브러리 사용은 MDN XSS 문서가 권한다). Markdown 변환은 `marked` 같은 라이브러리로 한다(예제).

## 순서
1. 사용자 입력(Markdown 등)을 받는다.
2. 필요하면 HTML로 변환한다.
3. 변환된 HTML을 정화한다.
4. 정화된 문자열만 v-html에 넣는다.

실제로 렌더링되는 것은 변환 결과이므로, 정화는 변환 뒤 v-html 바로 앞에 두는 편이 좋다. 변환 전에만 거르면 변환이 만든 HTML은 검사를 받지 않는다.

## 주의
- `:style`에 사용자 값을 통째로 넣는 대신 `{ color: userColor }`처럼 객체 문법으로 안전한 속성만 열어 준다. 투명 박스를 덮어 클릭재킹을 할 수 있기 때문이다.
- `onclick`·`onfocus` 같은 이벤트 속성에 사용자 JavaScript 문자열을 바인딩하지 않는다.

## body-senior

## 설계 의도
Vue는 템플릿과 렌더 함수의 출력을 기본으로 이스케이프하고, 이스케이프를 브라우저 네이티브 API(`textContent`·`setAttribute`)에 맡긴다. 그래서 브라우저 자체가 취약하지 않은 한 기본 출력은 안전하다. 반대로 v-html은 "이 HTML은 안전하다"는 판단을 개발자에게 넘기는 출구다.

## 다른 선택지와 기준
- 사용자 HTML·CSS·JavaScript 실행이 기능의 핵심이라면(CodePen 같은 서비스) 샌드박스된 iframe 안에서만 허용하는 방식이 있다. 문서는 그 기능의 중요성과 최악의 시나리오를 팀이 저울질하라고 권한다.
- 그 HTML을 쓴 사용자에게만 보이는 화면이면 문서는 안전하다고 볼 수 있는 경우로 든다. 다른 사용자에게 보이면 샌드박스된 iframe 안이 아닌 한 문서는 100% 안전하다고 보지 않는다.

## 위험
- 서버가 렌더링한, 사용자 콘텐츠가 섞인 HTML 위에 Vue를 마운트하면 일반 HTML로는 안전해도 Vue 템플릿으로는 안전하지 않은 내용이 실행될 수 있다. 그런 노드에는 Vue를 마운트하지 않는 것이 모범 사례다.
- DOM에 렌더링되는 내용에 영향을 주는 3rd-party 컴포넌트·의존성도 소스에서 위험한 패턴을 검토하라고 문서는 권한다.

## example

```vue
<!-- 사용자가 쓴 Markdown 메모를 보여 주는 컴포넌트 -->
<script setup>
import { computed } from 'vue'
import { marked } from 'marked'
import DOMPurify from 'dompurify'

const props = defineProps({
  source: { type: String, required: true },
})

// 위험: <div v-html="marked.parse(source)"> 처럼 변환 결과를 그대로 넣지 않는다
// 안전: 변환 → 정화 → 정화된 문자열만 v-html에 넣는다
const safeHtml = computed(() => DOMPurify.sanitize(marked.parse(props.source)))
</script>

<template>
  <!-- 글자만 보여 주면 되는 제목은 자동 이스케이프되는 보간으로 -->
  <h2>{{ props.source.split('\n')[0] }}</h2>
  <article v-html="safeHtml"></article>
</template>
```

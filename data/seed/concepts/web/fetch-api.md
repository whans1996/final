---
name: Fetch API
category: web
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/API/Fetch_API/Using_Fetch
---

## summary

Fetch API는 브라우저에서 HTTP 요청을 보내는 표준 함수 fetch()다. Promise를 반환하므로 async/await와 함께 쓴다. axios 같은 라이브러리도 내부 개념은 같다.

## body

## 핵심
- `fetch(url, { method, headers, body })` → `Response`. 본문은 `await res.json()`으로 꺼낸다.
- JSON을 보낼 때는 `Content-Type: application/json`과 `JSON.stringify(body)`.
- 쿠키를 함께 보내려면 `credentials: "include"`(다른 출처) 또는 `"same-origin"`.
- `AbortController`로 요청을 취소하거나 타임아웃을 건다.

## 주의
- **fetch는 404·500에서도 예외를 던지지 않는다.** 네트워크 실패일 때만 reject된다. `res.ok`를 직접 확인한다. axios는 2xx가 아니면 예외를 던지므로 둘의 동작이 다르다.
- 응답 본문은 한 번만 읽을 수 있다.
- 204 응답에 `res.json()`을 부르면 오류가 난다.

## summary-beginner

fetch는 브라우저에서 서버로 "이 자료 좀 주세요" 하고 택배를 부르는 함수예요. 답은 상자째 오기 때문에 상자를 열어 안의 내용(JSON)을 한 번 더 꺼내야 해요.

## summary-junior

`fetch(url, init)`는 `Response`로 이행하는 Promise를 돌려주고, 본문은 `response.json()`·`blob()` 같은 추출 메서드로 다시 Promise를 받아 꺼낸다. 404 같은 응답은 거부되지 않으니 `response.ok`를 확인한다.

## summary-senior

fetch는 콜백 기반 XMLHttpRequest를 Promise 기반으로 대체해 서비스 워커에서도 쓰게 했지만, HTTP 오류를 거부로 바꾸지 않는 저수준 API라 상태 확인과 본문 파싱은 호출하는 쪽이 맡는다.

## body-beginner

택배를 받으면 상자를 먼저 받고, 상자를 열어야 안의 물건을 꺼낼 수 있죠. `fetch()`도 같아요. 서버에 요청을 보내면 먼저 응답 상자(`Response`)가 오고, 그 안의 JSON 내용은 `json()`을 불러 한 번 더 꺼내야 해요. 두 단계 모두 기다려야 하는 일이라 보통 `await`를 두 번 써요.

그리고 상자가 도착했다고 주문한 물건이 들어 있는 건 아니에요. 서버가 "없는 주소(404)"라고 답해도 fetch는 실패로 보지 않아요. 그래서 상자에 붙은 `ok` 표시를 꼭 확인해야 해요.

## 용어
- 요청(Request): 브라우저가 서버에 보내는 "이것 주세요" 메시지예요.
- 응답(Response): 서버가 돌려준 답 전체예요. 상태 코드, 헤더, 본문이 들어 있어요.
- JSON: 서버와 데이터를 주고받을 때 자주 쓰는 글자 형식이에요.
- `response.ok`: 상태 코드가 200~299이면 true가 되는 표시예요.

## 언제 보게 되나
AI가 만든 프론트엔드 코드에서 목록을 불러오거나 글을 저장하는 함수를 열면 `fetch(`나 비슷한 요청 라이브러리 호출이 꼭 들어 있어요.

## body-junior

## 순서
1. `fetch(url, init)`을 부르면 Promise가 돌아온다. `init`에는 `method`, `headers`, `body`, `credentials`, `mode`, `signal` 같은 옵션을 넣는다.
2. 응답이 오면 Promise가 `Response`로 이행한다. 네트워크 오류나 잘못된 CORS 설정이면 `TypeError`로 거부된다.
3. `response.ok`(200~299)와 `status`로 성공 여부를 확인한다.
4. `response.json()`·`text()`·`blob()`으로 본문을 꺼낸다. 이것도 Promise다.

상태를 먼저 보는 이유는 404·500 응답도 이행으로 오기 때문이다. 오류 응답 본문을 성공 데이터처럼 쓰면 화면에 엉뚱한 값이 나온다.

## 옵션
- JSON 전송: `headers: { "Content-Type": "application/json" }`와 `body: JSON.stringify(data)`. body의 유형은 Content-Type과 맞아야 한다.
- 파일 전송: `FormData`를 `body`에 넣는다. Content-Type을 명시하지 않으면 요청이 알아서 설정한다.
- `credentials`: 기본은 `same-origin`이다. 교차 출처에도 자격 증명을 보내려면 `include`, 보내지 않으려면 `omit`.
- 취소: `AbortController`의 `signal`을 넘기고 `controller.abort()`를 부른다.

## 주의
- 요청·응답 본문은 한 번만 읽을 수 있다. 두 번 써야 하면 읽기 전에 `clone()`으로 복사한다.
- `credentials: "include"`면 서버의 `Access-Control-Allow-Origin`에 와일드카드를 쓸 수 없다.

## body-senior

Fetch API는 요청·응답·헤더를 `Request`·`Response`·`Headers` 객체로 드러내는 저수준 인터페이스다. 콜백 기반 XMLHttpRequest를 Promise 기반으로 바꾸고 서비스 워커에서도 같은 객체를 쓰게 한 것이 설계 의도다. 대가로 HTTP 오류를 거부로 바꾸거나 JSON을 자동 파싱하는 편의는 없다. 거부는 네트워크 오류·CORS 오류 같은 설정 문제에만 일어난다.

### 고르는 기준
- 호출마다 `ok` 확인과 파싱을 반복하게 되므로, 실무에서는 상태 확인·오류 변환·JSON 파싱을 묶은 공통 함수를 하나 두는 편이 낫다.
- 같은 요청을 옵션만 바꿔 다시 쓰려면 `new Request(기존요청, init)`으로 복사한다. 본문은 한 번만 읽히므로 복사는 본문을 읽기 전에 한다.
- 응답 형식이 확실하지 않으면 `headers.get("content-type")`을 먼저 보고 파싱한다.

### 위험
- `credentials: "include"`는 교차 출처 요청에도 자격 증명을 싣는다. 서버는 정확한 출처를 지정해야 하고, 브라우저는 preflight에는 자격 증명을 보내지 않는다.
- 스트림으로 읽는 본문 청크는 줄 단위로 나뉘지 않은 `Uint8Array`다. 디코딩과 줄 나누기를 직접 해야 한다.
- `Headers` 메서드는 잘못된 헤더 이름이나 불변 보호에 걸리면 `TypeError`를 던지지만, 그 밖의 실패는 조용히 넘어간다. 헤더를 바꿨다고 믿지 말고 결과를 확인한다.

## example

```js
async function createPost(post) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 10_000);
  try {
    const res = await fetch("/api/posts", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(post),
      credentials: "same-origin",
      signal: controller.signal,
    });
    if (!res.ok) {
      const error = await res.json();          // {code, message}
      throw new Error(error.message);
    }
    return await res.json();
  } finally {
    clearTimeout(timer);
  }
}
```

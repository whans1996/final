---
name: Fetch API
category: web
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/API/Fetch_API/Using_Fetch
---

## summary

Fetch API는 브라우저 표준 함수 `fetch()`로 HTTP 요청을 보내고 응답을 `Response` 객체로 받는 인터페이스다. 결과가 Promise로 오므로 `await`와 함께 쓰고, 상태 확인과 본문 읽기는 호출하는 쪽이 직접 한다.

## body

## 핵심
- `fetch(주소, 옵션)`은 응답 헤더가 도착하면 `Response`로 이행하는 Promise를 돌려준다. 본문은 `json()`·`text()`·`blob()`을 다시 `await`해서 읽는다.
- 서버가 404나 500으로 답해도 Promise는 이행된다. 거부는 네트워크 연결 실패, CORS 차단, 요청 취소처럼 응답 자체를 받지 못했을 때만 일어난다. 그래서 `res.ok`(상태 200~299)를 직접 확인한다.
- JSON을 보낼 때는 `body`에 `JSON.stringify(데이터)`를 넣고 `Content-Type: application/json` 헤더를 함께 적는다. `FormData`를 보낼 때는 Content-Type을 적지 않아야 브라우저가 경계값까지 알맞게 채운다.
- 쿠키 같은 자격 증명은 기본값(`credentials: "same-origin"`)에서 같은 출처 요청에만 실린다.
- 시간 제한이나 취소는 `AbortController`의 `signal`을 옵션으로 넘기고 `abort()`를 부른다.

## 주의
- 응답 본문은 한 번만 읽을 수 있다. 두 번 필요하면 읽기 전에 `res.clone()`으로 복사한다.
- 본문이 없는 204 응답에 `res.json()`을 부르면 해석 오류가 난다. 상태를 보고 건너뛴다.

## summary-beginner

fetch는 서버에 "이 자료 보내 주세요"라고 편지를 부치는 함수예요. 답장 봉투가 먼저 오고, 봉투를 열어야 안의 내용(JSON)을 읽을 수 있어요. 봉투가 왔다고 좋은 소식인 건 아니라서 `ok` 표시를 꼭 확인해요.

## summary-junior

`await fetch(url, { method, headers, body, signal })`로 `Response`를 받고, `res.ok`·`res.status`를 확인한 뒤 `await res.json()`으로 본문을 읽는다. 4xx·5xx는 거부되지 않으므로 오류로 바꾸는 일은 직접 한다.

## summary-senior

fetch는 요청과 응답을 `Request`·`Response`·`Headers` 객체로 드러낸 저수준 API다. HTTP 의미(상태 코드 해석, 오류 본문 형식, 시간 제한)를 정하지 않으므로, 앱마다 이 정책을 한 곳의 공통 함수로 모아 두는 편이 좋다.

## body-beginner

친구에게 편지로 부탁을 한다고 해 볼게요. 편지를 부치면(요청) 얼마 뒤 답장 봉투가 와요(응답). 봉투 겉에는 "잘 처리했어요"인지 "그런 건 없어요"인지 적힌 표시(상태 코드)가 있고, 안에는 자세한 내용(본문)이 들어 있어요.

`fetch()`도 이 순서예요. 먼저 봉투(`Response`)가 오고, 내용은 `json()`으로 한 번 더 열어야 해요. 두 번 다 시간이 걸리는 일이라 `await`를 두 번 써요.

헷갈리기 쉬운 점은, "그런 퀴즈는 없어요(404)"라는 답장도 fetch 입장에서는 무사히 도착한 편지라는 거예요. 우체국이 편지를 잃어버린 경우(네트워크 오류)만 실패로 쳐요. 그래서 봉투의 `ok` 표시를 보고 좋은 소식인지 직접 확인해야 해요.

## 용어
- 요청: 브라우저가 서버에 보내는 부탁이에요. 주소, 방법(GET·POST), 내용이 들어가요
- 응답: 서버가 돌려준 답이에요. 상태 코드, 헤더, 본문으로 이루어져요
- 상태 코드: 결과를 나타내는 세 자리 숫자예요. 200번대는 성공, 404는 찾을 수 없음, 500번대는 서버 오류예요
- 본문: 응답 안에 든 실제 내용이에요
- JSON: 서버와 데이터를 주고받을 때 쓰는 글자 형식이에요
- `res.ok`: 상태 코드가 200~299이면 참이 되는 표시예요

## 언제 보게 되나
프론트엔드에서 개념 카드 목록을 불러오거나 퀴즈 답안을 저장하는 함수를 열면 `fetch(` 호출이나 그것을 감싼 요청 함수가 들어 있어요.

## body-junior

## 순서 (예제 `apiFetch`)
1. `AbortController`를 만들고 `setTimeout`으로 10초 뒤 `abort()`를 예약한다. 이 `signal`을 옵션에 넘긴다.
2. `fetch`에 `method`, `headers`, `body`, `credentials`, `signal`을 넘긴다. 보낼 데이터가 있을 때만 `JSON.stringify`와 Content-Type을 붙인다.
3. `Response`를 받으면 `res.ok`부터 본다. 실패면 오류 본문을 읽어 `Error`로 던진다. 오류 본문이 JSON이 아닐 수도 있으므로 `json()` 실패는 `statusText`로 대신한다.
4. 성공이면 204는 `null`로, 나머지는 `res.json()`으로 돌려준다.
5. `finally`에서 타이머를 지운다. 성공·실패와 상관없이 실행된다.

3번을 먼저 하는 이유는 404·500 응답도 이행으로 오기 때문이다. 확인하지 않으면 `{ code, message }` 같은 오류 본문을 정상 데이터로 화면에 그리게 된다.

## 핵심
- 거부 이유로 구분할 수 있다. 네트워크·CORS 문제는 `TypeError`, `abort()`로 취소하면 이름이 `AbortError`인 `DOMException`이다.
- `credentials`는 `same-origin`(기본), `include`(다른 출처에도 싣기), `omit`(싣지 않기) 중 하나다.
- `res.headers.get("content-type")`으로 본문 형식을 확인한 뒤 읽는 방법도 있다.

## 주의
- 본문을 읽는 메서드를 두 번 부르면 이미 사용된 본문이라 `TypeError`가 난다.

## body-senior

## 설계 의도
fetch는 콜백과 이벤트로 다루던 XMLHttpRequest를 Promise 기반으로 바꾸고, 요청·응답을 독립 객체로 만들어 페이지 코드와 서비스 워커가 같은 모델을 쓰게 했다. 상태 코드를 오류로 바꾸지 않는 것도 이 저수준 성격의 일부다. 404가 정상 흐름인 API(존재 여부 확인 등)도 있으므로 해석을 호출자에게 남겼다.

## 대가
호출마다 `ok` 확인, 오류 본문 해석, JSON 파싱, 시간 제한을 되풀이해야 한다. 이 코드가 화면마다 흩어지면 어떤 곳은 확인을 빠뜨리고 어떤 곳은 다른 형식으로 오류를 띄운다. 예제처럼 공통 함수(`apiFetch`) 하나에 정책을 모으고, 화면 코드(`submitQuiz`)는 경로와 데이터만 넘기는 구조를 권한다.

## 다른 선택지
- 공통 함수 대신 요청 라이브러리를 쓸 수도 있다. 이때는 그 라이브러리가 상태 코드를 어떻게 다루는지 문서로 확인하고, fetch와 섞어 쓰는 곳의 오류 처리를 맞춘다.
- 시간 제한은 직접 만든 `AbortController` 대신 `AbortSignal.timeout(ms)`로 만든 신호를 넘기는 방법도 있다. 사용자가 누르는 취소 버튼까지 다뤄야 하면 컨트롤러를 직접 두는 편이 낫다.

## 위험
`credentials: "include"`는 다른 출처 요청에도 쿠키를 싣는다. 이때 서버는 `Access-Control-Allow-Origin`에 `*` 대신 정확한 출처를 적고 자격 증명 허용 헤더도 보내야 하며, 그렇지 않으면 브라우저가 응답을 막는다. 꼭 필요한 요청에만 켜는 편이 안전하다.

## example

```js
// 공통 요청 함수: 상태 확인, 오류 변환, JSON 파싱, 시간 제한을 한곳에 모은다
async function apiFetch(path, { method = "GET", body, timeoutMs = 10_000 } = {}) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(path, {
      method,
      headers: body ? { "Content-Type": "application/json" } : {},
      body: body ? JSON.stringify(body) : undefined,
      credentials: "same-origin",
      signal: controller.signal,
    });
    if (!res.ok) {
      // 404·500도 여기까지 온다: fetch는 이 경우 거부하지 않는다
      const err = await res.json().catch(() => ({ message: res.statusText }));
      throw new Error(`${res.status} ${err.message}`);
    }
    return res.status === 204 ? null : await res.json();
  } finally {
    clearTimeout(timer);
  }
}

// 화면 코드는 경로와 데이터만 넘긴다
function submitQuiz(quizId, choice) {
  return apiFetch(`/api/quizzes/${quizId}/answers`, { method: "POST", body: { choice } });
}

// 브라우저 없이 확인하려고 fetch를 가짜 서버로 바꾼다 (실제 앱에서는 하지 않는다)
globalThis.fetch = async (path, init) => {
  if (path.startsWith("/api/quizzes/99/")) {
    return Response.json({ code: "QUIZ_NOT_FOUND", message: "퀴즈를 찾을 수 없습니다" }, { status: 404 });
  }
  const { choice } = JSON.parse(init.body);
  return Response.json({ correct: choice === 2 });
};

submitQuiz(1, 2).then(console.log); // { correct: true }
submitQuiz(99, 1).catch((e) => console.log(e.message)); // 404 퀴즈를 찾을 수 없습니다
```

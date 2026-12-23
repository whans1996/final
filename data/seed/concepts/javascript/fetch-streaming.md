---
name: 스트리밍 응답 읽기 (Fetch·ReadableStream)
category: javascript
difficulty: JUNIOR
reference: https://developer.mozilla.org/en-US/docs/Web/API/Streams_API/Using_readable_streams
prereq: Fetch API, async/await와 Promise
---

## summary

fetch 응답의 `body`는 ReadableStream이라서, 응답이 끝나기를 기다리지 않고 도착하는 조각을 하나씩 읽을 수 있다. AI 답변이 글자 단위로 흘러나오는 화면이 이 방식이다.

## body

## 핵심
- `const res = await fetch(url)` 뒤에 `res.body.getReader()`로 리더를 얻고, `await reader.read()`를 반복하면 `{ done, value }`가 온다. `value`는 바이트 조각(`Uint8Array`)이다.
- 바이트를 글자로 바꾸려면 `TextDecoder`를 쓴다. 한글 같은 여러 바이트 글자가 조각 사이에서 잘릴 수 있어 `decode(value, { stream: true })`로 이어서 해석한다.
- `done`이 `true`가 되면 서버가 응답을 끝낸 것이다.
- 중간에 멈추려면 `AbortController`의 `signal`을 `fetch`에 넘기고 `abort()`를 부른다.

## 주의
- 한 조각이 항상 한 줄·한 JSON 단위인 것은 아니다. 줄 단위로 처리하려면 버퍼에 모아 줄바꿈으로 자르고, 마지막 덜 온 줄은 남겨 둔다.
- 스트림은 한 번 읽으면 다시 읽지 못한다. `res.json()`과 `res.body`를 같이 쓰지 않는다.
- 네트워크가 끊기면 `read()`가 오류를 던질 수 있어 `try/catch`가 필요하다.

## diagram

sequenceDiagram
  participant C as 화면
  participant S as 서버
  C->>S: fetch 요청
  S-->>C: 조각 1
  C->>C: 화면에 덧붙임
  S-->>C: 조각 2
  C->>C: 화면에 덧붙임
  S-->>C: 끝 (done)

## practice

- AI 채팅 답변처럼 오래 걸리는 응답은 스트림으로 읽어 첫 글자를 빨리 보여 준다.
- 서버가 `text/event-stream`을 보내면 줄 단위(`data:`)로 잘라 처리한다.
- 컴포넌트가 사라질 때 `AbortController`로 요청을 취소해 불필요한 읽기를 멈춘다.
- 조각 경계 때문에 생기는 깨진 글자·잘린 JSON은 버퍼링 코드부터 의심한다.

## interview

- **Q. `res.json()`과 스트림 읽기는 무엇이 다른가요?**
  - `res.json()`은 응답 전체가 도착해야 값을 준다. 스트림은 도착하는 대로 조각을 처리할 수 있다.
- **Q. 스트림에서 한글이 깨질 수 있는 이유는?**
  - 한 글자가 여러 바이트인데 조각 경계에서 잘릴 수 있다. `TextDecoder`를 `stream: true`로 써서 이어 붙여 해석한다.
- **Q. 스트림 읽기를 중간에 멈추려면?**
  - `AbortController`의 signal을 fetch에 넘기고 `abort()`를 호출하거나 `reader.cancel()`을 부른다.

## summary-beginner

스트림은 수도꼭지에서 물이 흐르는 것과 같아요. 물통이 가득 찰 때까지 기다리지 않고, 흘러나오는 대로 바로 컵에 받을 수 있어요.

## summary-junior

`res.body.getReader()`로 조각을 반복해 읽고 `TextDecoder`로 글자로 바꾼다. 조각 경계에서 글자·줄이 잘릴 수 있어 버퍼링이 필요하다. 취소는 `AbortController`로 한다.

## summary-senior

스트리밍은 전체 완료 전에 부분 결과를 쓰게 해 체감 지연을 줄이지만, 프레이밍(어디서 한 메시지가 끝나는가)을 직접 책임져야 한다. 취소, 오류 중단, 부분 결과의 일관성 처리가 설계 포인트다.

## body-beginner

편지를 한 번에 다 받지 않고 한 줄씩 도착하는 걸 상상해 보세요. 도착하는 대로 읽을 수 있어서 기다리는 시간이 줄어요. AI 챗봇이 글자를 하나씩 보여 주는 화면이 바로 이거예요.

`fetch`로 요청한 뒤 "리더"라는 읽는 도구를 받아서, `read()`를 계속 불러요. 더 올 게 없으면 `done`이 `true`가 돼요.

## 용어
- **스트림**: 데이터가 조금씩 이어서 도착하는 흐름이에요.
- **리더**: 스트림에서 조각을 하나씩 꺼내는 도구예요.
- **TextDecoder**: 바이트를 글자로 바꿔 주는 도구예요.
- **조각(chunk)**: 한 번에 도착하는 데이터 덩어리예요.

## 언제 보게 되나
- AI 답변이 글자 단위로 나오는 화면을 만들 때 만나요.
- 큰 파일 다운로드 진행률을 보여 줄 때도 보게 돼요.

## body-junior

## 예제로 보는 쓰임
1. `fakeBody`는 서버 응답 대신 쓰는 ReadableStream이다. 일부러 한글 한 글자의 바이트를 두 조각으로 나눠 보낸다.
2. `getReader()`로 리더를 얻고 `while (true)` 안에서 `await reader.read()`를 부른다.
3. `done`이 `true`이면 반복을 끝낸다.
4. `TextDecoder.decode(value, { stream: true })`는 잘린 바이트를 기억했다가 다음 조각과 합쳐 해석한다. 덕분에 "안녕"이 깨지지 않는다.
5. 실제 요청에서는 `fakeBody` 자리에 `(await fetch(url)).body`가 온다.

## 주의
- `stream: true`를 빼면 잘린 바이트가 깨진 글자(�)로 나온다.
- 응답이 JSON 한 덩어리인데 스트림처럼 읽으면 조각만으로는 파싱할 수 없다. 끝까지 모아야 한다.
- 브라우저와 서버 중간의 프록시가 응답을 모아서 보내면 스트리밍 효과가 사라질 수 있다.

## body-senior

## 프레이밍은 직접 책임진다
스트림은 바이트 흐름일 뿐 메시지 경계를 알려 주지 않는다. 줄바꿈 구분(NDJSON, SSE)이나 길이 접두 같은 규약을 정하고, 버퍼에 쌓아 완결된 단위만 처리한다. 덜 온 꼬리는 다음 조각까지 보관한다.

## 취소와 역압
사용자 이탈·재요청에서 `AbortController`로 연결을 끊어 서버 자원을 반환한다. 소비가 생산보다 느리면 스트림의 내부 큐가 쌓일 수 있으므로, 화면 갱신을 묶어서(배치) 처리하는 것이 비용이 덜 든다.

## 부분 결과의 일관성
중간에 오류가 나면 이미 그려 둔 부분 결과를 유지할지 지울지 정해야 한다. 서버 오류를 스트림 안의 이벤트로 알릴지 상태 코드로 알릴지도 미리 정한다(헤더가 이미 나간 뒤에는 상태 코드를 바꿀 수 없다).

## 피할 것
- 조각을 곧바로 `JSON.parse`하는 것.
- 중간 프록시의 버퍼링을 확인하지 않고 "스트리밍이 안 된다"고 코드만 고치는 것.

## example

```js
// 서버 응답을 흉내 낸 ReadableStream (한글 한 글자를 두 조각으로 쪼갠다)
const bytes = new TextEncoder().encode("안녕, 스트림");
const fakeBody = new ReadableStream({
  start(controller) {
    controller.enqueue(bytes.slice(0, 4));   // "안" + "녕"의 앞 1바이트
    controller.enqueue(bytes.slice(4));      // 나머지
    controller.close();
  },
});

async function readAll(body) {
  const reader = body.getReader();
  const decoder = new TextDecoder();
  let text = "";
  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    text += decoder.decode(value, { stream: true }); // 잘린 바이트를 이어서 해석
    console.log("지금까지:", text);
  }
  return text + decoder.decode();
}

readAll(fakeBody).then((t) => console.log("완료:", t));
// 실제로는 const res = await fetch(url); readAll(res.body)
```

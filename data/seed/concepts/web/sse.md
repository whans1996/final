---
name: SSE (서버 전송 이벤트)
category: web
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-async.html
---

## summary

SSE(Server-Sent Events)는 서버가 하나의 HTTP 연결을 열어 둔 채 클라이언트에게 이벤트를 계속 밀어주는 방식이다. 진행률, 알림처럼 서버 → 클라이언트 단방향 실시간 갱신에 쓴다.

## body

## 핵심
- 스프링 MVC는 `SseEmitter`를 반환해 SSE를 보낸다. 응답 타입은 `text/event-stream`.
- 브라우저는 `new EventSource(url)`로 받고, 연결이 끊기면 자동으로 다시 연결한다.
- 양방향 통신이 필요하면 WebSocket, 몇 초 지연이 괜찮으면 폴링(주기적 조회)이 더 단순하다.

## 비교
- 폴링: 구현이 가장 쉽다. 요청이 많고 지연이 있다.
- SSE: HTTP 그대로, 서버 → 클라이언트 단방향. 연결을 오래 유지한다.
- WebSocket: 양방향. 별도 프로토콜과 인프라 설정이 필요하다.

## 주의
- 연결마다 서버 자원을 잡는다. 타임아웃을 정하고, 완료·오류 시 `complete()`로 닫는다.
- 브라우저 `EventSource`는 커스텀 헤더(Authorization)를 넣을 수 없다. 쿠키 인증을 쓰거나 다른 방식을 고른다.
- 프록시(Nginx)가 응답을 버퍼링하면 이벤트가 늦게 도착한다.

## summary-beginner

SSE는 라디오 방송처럼, 한 번 주파수를 맞춰 두면 서버가 새 소식이 생길 때마다 계속 보내 주는 방식이에요. 브라우저가 "새 소식 있어요?" 하고 매번 묻지 않아도 돼요.

## summary-junior

스프링 MVC 컨트롤러가 `produces = TEXT_EVENT_STREAM_VALUE`로 `SseEmitter`를 반환하면 응답이 열린 채 남고, 다른 스레드에서 `emitter.send()`로 W3C SSE 형식 이벤트를 보내다가 `complete()`로 끝낸다.

## summary-senior

SSE는 서블릿 비동기 처리 위에서 응답을 열어 둔 채 컨테이너 스레드를 돌려주는 방식이다. 하지만 각 쓰기는 여전히 블로킹이고 클라이언트가 떠나도 알림이 없어, 하트비트와 연결 정리를 직접 챙겨야 한다.

## body-beginner

라디오를 생각해 보세요. 한 번 주파수를 맞추면 방송국이 뉴스가 생길 때마다 알아서 들려주죠. 내가 1분마다 방송국에 전화해 "새 뉴스 있어요?" 하고 물을 필요가 없어요. SSE도 같아요. 브라우저가 서버에 한 번 연결해 두면, 서버가 새 이벤트가 생길 때마다 그 연결로 계속 보내 줘요.

방향은 서버에서 브라우저 쪽 한 방향이에요. 그래서 진행률 표시, 알림처럼 "서버가 알려 주기만 하면 되는" 기능에 잘 맞아요.

## 용어
- 이벤트: 서버가 보내는 소식 하나예요. 이름과 데이터를 담을 수 있어요.
- 스트림: 한 번에 끝나지 않고 조금씩 이어서 오는 데이터 흐름이에요.
- `SseEmitter`: 스프링에서 SSE 이벤트를 보내는 도구예요.
- 하트비트: "아직 연결돼 있어요"를 확인하려고 주기적으로 보내는 작은 신호예요.

## 언제 보게 되나
AI 분석처럼 오래 걸리는 작업의 진행률을 화면에 실시간으로 보여 줄 때, AI가 만든 코드에서 `SseEmitter`나 `text/event-stream`을 볼 때 만나요.

## body-junior

## 핵심
- `SseEmitter`는 `ResponseBodyEmitter`의 하위 클래스로, 보낸 이벤트를 W3C SSE 형식으로 쓴다.
- 컨트롤러는 emitter를 만들어 어딘가에 저장해 두고 반환한다. 이벤트는 다른 스레드에서 `send()`로 보내고, 끝나면 `complete()`를 부른다.
- 타임아웃은 `SseEmitter`에 기본값을 정할 수 있다. 서블릿 컨테이너 수준에서 비동기 처리가 켜져 있어야 한다.

## 순서
1. 컨트롤러가 `SseEmitter`를 반환하면 스프링 MVC가 요청을 비동기 모드(`request.startAsync()`)로 바꾼다.
2. 필터·서블릿 체인은 빠져나가고 컨테이너 스레드는 풀려나지만 응답은 열린 채 남는다.
3. 다른 스레드가 `send()`할 때마다 응답에 이벤트가 쓰인다.
4. `complete()`나 오류로 요청이 마무리된다.

컨테이너 스레드를 먼저 돌려주는 이유는 오래 열려 있는 연결이 요청 처리 스레드를 붙잡지 않게 하기 위해서다.

## 주의
- `send()`가 `IOException`을 던지면(클라이언트가 떠난 경우 등) `complete`나 `completeWithError`를 직접 부르지 않는다. 컨테이너가 오류 알림을 시작하고 스프링 MVC가 정리한다.
- 서블릿 API는 클라이언트가 떠난 것을 알려 주지 않는다. 빈(주석만 있는) 이벤트 같은 하트비트를 주기적으로 보내야 끊긴 연결을 알아챌 수 있다.

## body-senior

스프링 MVC의 SSE는 서블릿 비동기 처리 위에 있다. 요청을 비동기 모드로 바꿔 필터·서블릿 체인을 빠져나가게 하고 응답만 열어 두는 구조라, 기존 MVC 스택을 그대로 쓰면서 스트리밍을 얻는다. 포기한 것은 논블로킹이다. 응답에 쓰는 각 동작은 별도 스레드에서 블로킹으로 일어나며, 쓰기마다 추가 스레드가 필요 없는 WebFlux와 다르다.

### 다른 선택지
- `ResponseBodyEmitter`: SSE 형식이 필요 없는 객체 스트림.
- `StreamingResponseBody`: 메시지 변환 없이 `OutputStream`에 바로 쓰기. 파일 다운로드에 맞는다.
- `Flux<ServerSentEvent>` 같은 리액티브 타입: `text/event-stream`·`application/x-ndjson`처럼 스트리밍 미디어 타입이면 emitter처럼 적응된다. `application/json`이면 `DeferredResult<List<?>>`처럼 한 번에 모아 보낸다.
- WebSocket(STOMP, SockJS): 하트비트가 내장되어 있고, SSE를 지원하지 않는 브라우저까지 넓게 대응한다.

### 위험
- 클라이언트 이탈을 알 수 없으므로 하트비트 없이 두면 끊긴 emitter가 쌓인다. 저장소에서 emitter를 지우는 정리 경로를 완료·타임아웃·오류 모두에 둔다.
- 비동기 요청은 마무리될 때 같은 URL로 ASYNC 디스패치가 한 번 더 일어난다 (`DeferredResult` 값 설정, emitter 오류 정리 등). 요청당 한 번만 돈다고 가정한 공통 처리 코드가 있으면 이 재디스패치를 견디는지 본다.

## example

```java
@GetMapping(value = "/api/analyses/{id}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public SseEmitter subscribe(@PathVariable long id) {
    SseEmitter emitter = new SseEmitter(Duration.ofMinutes(5).toMillis());
    progressPublisher.register(id, emitter);
    emitter.onCompletion(() -> progressPublisher.remove(id, emitter));
    emitter.onTimeout(emitter::complete);
    return emitter;
}
```

```java
// 진행률이 바뀔 때
emitter.send(SseEmitter.event().name("progress").data(Map.of("status", "EXPLAINING", "progress", 60)));
```

```js
// 브라우저
const source = new EventSource("/api/analyses/42/events");
source.addEventListener("progress", (e) => {
  const { status, progress } = JSON.parse(e.data);
});
```

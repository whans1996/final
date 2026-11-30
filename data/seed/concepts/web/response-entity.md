---
name: ResponseEntity와 HTTP 상태 코드
category: web
difficulty: BEGINNER
reference: https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/return-types.html
---

## summary

ResponseEntity는 응답 본문과 함께 HTTP 상태 코드와 헤더를 직접 정할 수 있는 반환 타입이다. 상태 코드는 요청 결과를 클라이언트에게 알리는 약속이다.

## body

## 핵심
- 2xx 성공(200 OK, 201 Created, 202 Accepted, 204 No Content), 4xx 클라이언트 오류(400, 401, 403, 404, 409), 5xx 서버 오류.
- 생성은 201과 `Location` 헤더, 비동기 접수는 202, 본문 없는 삭제는 204가 자주 쓰인다.
- 객체만 반환하면 기본은 200이다.

## 주의
에러인데 200과 `{"success": false}`를 보내면 클라이언트와 모니터링이 실패를 알아채기 어렵다. 상태 코드로 표현한다.

## summary-beginner

ResponseEntity는 답장 택배를 통째로 꾸미는 도구예요. 상자 안 물건(본문)뿐 아니라 상자 겉의 송장과 스티커(상태 코드, 헤더)까지 직접 정해서 보낼 수 있어요.

## summary-junior

컨트롤러가 `ResponseEntity<B>`를 반환하면 헤더와 본문을 포함한 응답 전체가 `HttpMessageConverter`로 변환되어 쓰인다. 본문 없이 헤더만 보낼 때는 `HttpHeaders`를 반환할 수도 있다.

## summary-senior

반환 타입으로 응답 전체를 표현하게 해 상태·헤더 결정을 컨트롤러 코드에 드러냈지만, 같은 결과를 내는 반환 방식이 여럿이라 프로젝트 안에서 규칙을 정하지 않으면 섞이기 쉽다.

## body-beginner

택배를 보낼 때 상자 안 물건만 중요한 게 아니죠. 겉에 송장과 "파손 주의" 스티커가 붙어 있어야 받는 쪽이 어떻게 다룰지 알아요. 서버 응답도 같아요. 데이터(본문) 말고도 상태 코드와 헤더라는 겉 정보가 함께 가요.

컨트롤러에서 객체만 돌려주면 스프링이 그것을 본문으로 바꿔 보내요. `ResponseEntity`로 돌려주면 겉 정보까지 직접 정할 수 있어요. "새로 만들었어요", "보낼 내용이 없어요" 같은 결과를 정확히 알려 주고 싶을 때 써요.

## 용어
- 상태 코드: 요청이 어떻게 처리됐는지 알려 주는 번호예요. 받는 쪽은 이 번호를 보고 성공인지 실패인지 판단해요.
- 헤더: 응답에 붙는 이름-값 메모예요.
- 본문(body): 실제로 전달하는 데이터예요. REST API에서는 보통 JSON이에요.
- `ResponseEntity<B>`: 본문 타입이 `B`인 응답 전체를 나타내는 반환 타입이에요.

## 언제 보게 되나
AI가 만든 REST 컨트롤러에서 생성·삭제 API의 반환 타입이 `ResponseEntity<...>`로 되어 있는 것을 자주 봐요. 조회 API는 객체를 그냥 돌려주는 경우가 많아요.

## body-junior

## 핵심
- `@ResponseBody`가 붙은 반환값은 `HttpMessageConverter`로 변환되어 응답에 쓰인다.
- `ResponseEntity<B>`·`HttpEntity<B>`는 헤더와 본문을 포함한 응답 전체를 지정하며, 역시 `HttpMessageConverter`로 변환되어 쓰인다.
- 본문 없이 헤더만 보내려면 `HttpHeaders`를 반환한다. 본문에 세부 정보를 담은 RFC 9457 오류 응답은 `ErrorResponse`·`ProblemDetail`로 만든다.

## 순서
1. 핸들러 메서드가 값을 반환한다.
2. 스프링 MVC가 반환 타입을 보고 처리 방법을 고른다. `ResponseEntity`면 응답 전체, `@ResponseBody`면 본문이다.
3. 본문은 `HttpMessageConverter`가 변환해 응답에 쓴다.

반환 타입이 처리 방법을 정하므로, 같은 데이터라도 무엇으로 감싸 반환하느냐에 따라 응답이 달라진다.

## 주의
- `void` 반환은 `ServletResponse`·`OutputStream` 인자나 `@ResponseStatus`가 있으면 응답을 이미 다 처리한 것으로 본다. 그런 것이 없으면 REST 컨트롤러에서는 "본문 없음"을 뜻한다.
- `SseEmitter`·`StreamingResponseBody`도 `ResponseEntity`의 본문으로 쓸 수 있다. 스트리밍 응답에 헤더를 함께 정할 때 쓴다.

## body-senior

스프링 MVC는 반환 타입 하나로 "무엇을 어떻게 쓸지"를 정하게 했다. 덕분에 컨트롤러 시그니처만 보고 응답 모양을 짐작할 수 있지만, 선택지가 많아 일관성은 팀 규칙이 지켜야 한다.

### 다른 선택지와 고르는 기준
- 객체 반환(`@ResponseBody`): 기본 응답으로 충분한 조회. 가장 짧다.
- `ResponseEntity<B>`: 상태·헤더를 요청마다 다르게 정해야 할 때.
- `HttpHeaders`: 본문 없이 헤더만 보낼 때.
- `ErrorResponse`·`ProblemDetail`: RFC 9457 오류 본문을 표준 모양으로 낼 때. 오류 응답 형식을 통일하는 기준점으로 삼기 좋다.
- 비동기: `DeferredResult`(아무 스레드에서 나중에 결과 생산), `Callable`(스프링 MVC가 관리하는 스레드에서 실행), `CompletableFuture`(하위 서비스가 이미 그 타입을 돌려줄 때 편의).

### 위험
- `void`의 의미가 인자·애너테이션에 따라 바뀐다. 리팩터링으로 `HttpServletResponse` 인자를 지우면 응답 처리 방식이 달라질 수 있다.
- `Flux` 같은 다중 값 리액티브 타입은 요청 미디어 타입에 따라 스트림이 되거나 `List`로 모여 한 번에 렌더링된다. 스트리밍을 기대했다면 미디어 타입을 확인한다.
- 객체 반환·`ResponseEntity`·`ProblemDetail`이 섞이면 응답 규칙을 읽기 어렵다. 성공과 오류 응답 방식을 하나씩 정해 둔다.

## example

```java
@PostMapping("/api/posts")
public ResponseEntity<PostResponse> create(@RequestBody PostRequest req) {
    PostResponse created = postService.create(req);
    return ResponseEntity
            .created(URI.create("/api/posts/" + created.id()))
            .body(created);
}
```

```java
@DeleteMapping("/api/posts/{id}")
public ResponseEntity<Void> delete(@PathVariable long id) {
    postService.delete(id);
    return ResponseEntity.noContent().build();
}
```

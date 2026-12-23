---
name: ResponseEntity와 HTTP 상태 코드
category: web
difficulty: BEGINNER
reference: https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/http/ResponseEntity.html
prereq: @RestController와 요청 매핑, HTTP 상태 코드 (2xx·4xx·5xx)
---

## summary

`ResponseEntity`는 `HttpEntity`(헤더·본문)에 HTTP 상태 코드를 더한 클래스로, `@Controller` 메서드의 반환값으로 쓰면 상태·헤더·본문을 직접 정할 수 있다. `RestTemplate`의 `getForEntity()`도 이 타입을 돌려준다.

## body

## 핵심
- 정적 빌더로 상태를 고른다: `ok()`(OK), `created(URI)`(CREATED와 `Location` 헤더), `accepted()`(ACCEPTED), `noContent()`(NO_CONTENT), `badRequest()`, `notFound()`, `internalServerError()`.
- 그 밖의 상태는 `status(int)`나 `status(HttpStatusCode)`로 정한다.
- 빌더에 `header(이름, 값)`으로 헤더를 더하고 `body(...)`로 본문을 넣는다.
- `ok(body)`는 본문과 OK 상태를 한 번에 만드는 줄임이다.

## 주의
- `noContent()`·`notFound()`는 본문을 넣는 `BodyBuilder`가 아니라 헤더만 더하는 `HeadersBuilder`를 돌려준다.
- 실패인데 OK에 `{"success": false}`를 담아 보내기보다 `badRequest()`·`notFound()` 같은 상태로 알리는 편이 클라이언트가 알아채기 쉽다.

## summary-beginner

ResponseEntity는 답장 택배를 통째로 꾸미는 도구예요. 상자 안 물건(본문)뿐 아니라 상자 겉의 송장과 스티커(상태 코드, 헤더)까지 직접 정해서 보낼 수 있어요.

## summary-junior

`ResponseEntity.created(location).header(...).body(...)`처럼 정적 빌더로 상태·헤더·본문을 정해 `@Controller` 메서드에서 반환한다. 생성자 `new ResponseEntity<>(body, headers, HttpStatus.CREATED)`로도 같은 응답을 만든다.

## summary-senior

상태마다 정적 빌더를 두고 본문을 받는 `BodyBuilder`와 헤더만 받는 `HeadersBuilder`를 나눠 응답 모양을 타입에 드러냈지만, 같은 응답을 생성자·빌더·`ok(body)`로 각각 만들 수 있어 프로젝트 안에서 방식을 정해 두는 편이 좋다.

## body-beginner

택배를 보낼 때 상자 안 물건만 중요한 게 아니죠. 겉에 송장과 "파손 주의" 스티커가 붙어 있어야 받는 쪽이 어떻게 다룰지 알아요. 서버 응답도 같아요. 데이터(본문) 말고도 상태 코드와 헤더라는 겉 정보가 함께 가요.

`ResponseEntity`를 돌려주면 이 겉 정보까지 직접 정할 수 있어요. 예를 들어 `ResponseEntity.created(주소)`는 "새로 만들었어요"(CREATED) 상태와 새 자원의 주소를 담은 `Location` 헤더를 함께 붙여 줘요. 보낼 내용이 없을 때는 `ResponseEntity.noContent()`로 NO_CONTENT 상태를 보내요.

## 용어
- 상태 코드: 요청이 어떻게 처리됐는지 알려 주는 값이에요. OK, CREATED, NOT_FOUND 같은 이름이 있어요.
- 헤더: 응답에 붙는 이름-값 메모예요. `header("MyResponseHeader", "MyValue")`처럼 붙여요.
- 본문(body): 실제로 전달하는 데이터예요.
- `ResponseEntity<T>`: 여기서 `T`는 본문의 타입이에요.

## 언제 보게 되나
AI가 만든 컨트롤러에서 반환 타입이 `ResponseEntity<...>`인 메서드를 보면, `return` 줄의 `ok`·`created`·`noContent` 같은 이름부터 읽어 보세요. 그 이름이 곧 응답 상태예요.

## body-junior

## 핵심
- `ResponseEntity<T>`는 `HttpEntity<T>`를 확장해 `HttpStatusCode` 상태를 더한 클래스다. 본문·헤더는 상속한 `getBody()`·`getHeaders()`로, 상태는 `getStatusCode()`로 읽는다.
- 정적 메서드는 상태를 정한 빌더를 돌려준다. `ok()`·`created(URI)`·`accepted()`·`badRequest()`·`status(...)`는 `BodyBuilder`이고, `noContent()`·`notFound()`는 `HeadersBuilder`다.
- `ok(body)`·`of(Optional)`·`ofNullable(body)`는 빌더 없이 바로 `ResponseEntity`를 만드는 줄임이다.

## 순서
1. 정적 메서드로 상태를 정한다 (`ResponseEntity.created(location)`).
2. `header("MyResponseHeader", "MyValue")`처럼 헤더를 더한다.
3. `BodyBuilder`라면 `body(...)`로 본문을 넣어 응답을 완성한다.

상태를 정하는 첫 호출이 어떤 빌더를 돌려줄지 정하므로, 본문을 넣을 수 있는지가 그 자리에서 갈린다.

## 주의
- `of(Optional)`·`ofNullable(body)`는 값이 비었거나 null이면 빈 본문과 NOT FOUND 상태로 응답한다.
- 7.0부터 `unprocessableEntity()`는 deprecated이고, 대신 `unprocessableContent()`를 쓴다.

## body-senior

`ResponseEntity`는 `HttpEntity`에 상태 코드만 더한 얇은 확장이라, 서버의 `@Controller` 반환값과 `RestTemplate`의 `getForEntity()`·`exchange()` 결과가 같은 타입을 쓴다. 정적 빌더는 상태마다 이름을 붙여 응답 의도를 코드에 드러내고, 본문을 받는 빌더와 헤더만 받는 빌더를 타입으로 나눴다.

### 다른 선택지와 고르는 기준
- 생성자 `new ResponseEntity<>(body, headers, status)`: `HttpHeaders` 객체를 따로 만들어 둘 때 쓴다.
- 정적 빌더 `created(location).header(...).body(...)`: 상태·헤더·본문을 한 줄로 이어 쓸 때 쓴다.
- `ok(body)`·`ofNullable(body)`: 상태가 OK(값이 없으면 NOT FOUND)로 정해진 조회에 맞다.
- `ProblemDetail`: 더할 헤더가 없으면 `ResponseEntity`로 감쌀 필요 없이 컨트롤러에서 바로 반환할 수 있다. 헤더가 필요하면 `ResponseEntity.of(problemDetail)`로 그 상태를 따르는 빌더를 얻는다.

### 위험
- `MultiValueMap` 헤더를 받는 생성자는 7.0에서 deprecated되어 앞으로 제거될 예정이다. 이전 예제를 따라 쓴 코드는 `HttpHeaders`를 받는 생성자로 바꿔 둔다.
- 객체 반환·`ResponseEntity`·`ProblemDetail`이 섞이면 응답 규칙을 읽기 어렵다. 성공과 오류 응답 방식을 하나씩 정해 두는 편이 좋다.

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

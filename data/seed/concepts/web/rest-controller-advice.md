---
name: 전역 예외 처리 (@RestControllerAdvice)
category: web
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-exceptionhandler.html
prereq: @RestController와 요청 매핑, 예외 처리와 커스텀 예외
---

## summary

`@ControllerAdvice`(REST API에서는 흔히 `@RestControllerAdvice`) 클래스에 `@ExceptionHandler` 메서드를 두면, 컨트롤러 메서드에서 나온 예외를 컨트롤러 밖 한곳에서 받아 오류 응답으로 바꿀 수 있다.

## body

## 핵심
- `@ExceptionHandler` 메서드는 처리할 예외 타입을 메서드 인자로 선언해 고른다.
- 바로 던져진 최상위 예외뿐 아니라 감싼 예외 안에 든 원인(cause) 예외도 매칭된다.
- 더 구체적인 예외 타입의 핸들러가 우선한다.
- 반환값으로 `ResponseEntity`, `@ResponseBody` 객체, RFC 9457 형식의 `ProblemDetail`·`ErrorResponse`를 쓸 수 있다.

## 주의
- `handle(Exception ex)`처럼 넓은 인자로 받으면 감싼 예외 상황에서 감싼 예외가 들어오므로, 실제 예외는 `ex.getCause()`로 꺼내야 한다.
- advice가 여러 개면 우선순위가 높은 advice의 원인 매칭이 낮은 advice의 최상위 매칭보다 먼저 선택된다.
- 팀 안에서는 모든 API가 같은 오류 응답 형식을 쓰도록 맞춰 두는 편이 프론트엔드가 해석하기 쉽다.

## summary-beginner

전역 예외 처리는 건물 곳곳에서 생긴 문제를 한 고객센터 창구로 모아 같은 안내문으로 답해 주는 것과 같아요. 컨트롤러마다 따로 사과문을 쓰지 않아도 돼요.

## summary-junior

`@ControllerAdvice` 클래스의 `@ExceptionHandler` 메서드는 메서드 인자로 선언한 예외 타입에 맞는 컨트롤러 예외를 받아, `ResponseEntity`나 RFC 9457 형식의 `ProblemDetail`을 반환해 오류 응답을 만든다.

## summary-senior

`@ExceptionHandler`는 `DispatcherServlet`의 `HandlerExceptionResolver` 구조 위에서 동작해 예외 처리를 컨트롤러 밖에 모은다. 대신 루트·원인 예외 매칭의 차이가 예상과 다를 수 있고, advice가 여럿이면 우선순위가 매칭 깊이보다 앞선다.

## body-beginner

큰 쇼핑몰에서 어느 매장에서 문제가 생기든 손님은 1층 고객센터로 안내받죠. 고객센터는 문제 종류를 보고 정해진 안내문으로 답해요. 전역 예외 처리도 같아요. 컨트롤러 여러 곳에서 오류(예외)가 나도, 한 클래스가 그것을 모아 받아 같은 모양의 오류 응답으로 바꿔 보내요.

어떤 예외를 맡을지는 처리 메서드의 인자에 예외 종류를 적어서 정해요.

## 용어
- 예외(exception): 파일을 못 읽을 때 나는 `IOException`처럼, 컨트롤러 메서드가 일을 끝내지 못하고 던지는 오류 객체예요.
- `@ExceptionHandler`: 컨트롤러 메서드에서 나온 예외를 처리하는 메서드에 붙이는 애너테이션이에요.
- `@ControllerAdvice`: `@ExceptionHandler` 메서드를 컨트롤러가 아닌 별도 클래스에 모아 둘 때 붙여요 (REST API에서는 `@RestControllerAdvice`로 자주 보여요).
- `ResponseEntity`: 헤더와 본문까지 담은 응답 전체를 나타내는 객체예요. 예외 처리 메서드가 이걸 돌려주면 그대로 응답이 돼요.

## 언제 보게 되나
AI가 만든 백엔드 프로젝트에서 `GlobalExceptionHandler` 같은 클래스가 보이면, 화면의 오류 메시지가 어디서 만들어지는지 찾을 때 이 클래스부터 열어 보는 편이 빨라요.

## body-junior

## 핵심
- `@Controller`나 `@ControllerAdvice` 클래스에 `@ExceptionHandler` 메서드를 두면 컨트롤러 메서드의 예외를 처리한다. 컨트롤러 안에 두면 그 컨트롤러만, advice에 두면 여러 컨트롤러에 적용된다.
- 처리할 예외 타입은 메서드 인자로 선언하는 것이 좋다. 애너테이션에 `@ExceptionHandler({A.class, B.class})`처럼 좁혀 적을 수도 있다.
- 반환값은 `ResponseEntity<B>`, `@ResponseBody` 객체, RFC 9457 형식의 `ErrorResponse`·`ProblemDetail` 등을 쓸 수 있다.

## 순서
1. 컨트롤러 메서드에서 예외가 전파된다.
2. `DispatcherServlet`의 `HandlerExceptionResolver` 구조가 맞는 `@ExceptionHandler`를 찾는다. 바로 던져진 최상위 예외뿐 아니라 감싼 예외 안의 원인(cause)도 어느 깊이든 매칭된다.
3. 여러 메서드가 맞으면 원인 매칭보다 최상위(root) 매칭이 우선하고, `ExceptionDepthComparator`가 던져진 타입에서 가까운 순으로 정렬한다.
4. 고른 메서드의 반환값이 응답이 된다.

## 주의
- `handle(Exception ex)`처럼 넓은 인자로 여러 타입을 받으면, 감싼 예외 상황에서는 감싼 예외가 들어온다. 실제 예외는 `ex.getCause()`로 찾아야 한다.
- 오류 응답의 `Model` 인자는 항상 비어 있다.

## body-senior

예외 처리를 컨트롤러 밖 `HandlerExceptionResolver` 단계로 모은 덕에 컨트롤러는 정상 흐름만 남는다. 대가는 루트 예외와 원인 예외 매칭의 차이가 예상과 다르게 동작할 수 있다는 점이다.

### 설계 포인트
- 인자 시그니처는 가능한 한 구체적으로 둔다. 여러 타입을 한 메서드로 받기보다 타입마다 `@ExceptionHandler`를 나누면 루트·원인 불일치가 줄어든다.
- 같은 예외라도 `produces`로 미디어 타입을 나눌 수 있다. API 클라이언트에는 JSON 오류, 브라우저에는 HTML 오류 화면을 주는 식이며 중복으로 거부되지 않는다.
- 핸들러가 예외를 원래 모양 그대로 다시 던지면 처음부터 매칭되지 않은 것처럼 나머지 해석 체인으로 넘어간다. 최상위 매칭만 다루고 싶거나 정적으로 정할 수 없는 상황에 따라 처리 여부를 가를 때 쓸모 있다.

### 위험
- 루트가 원인보다 우선한다는 규칙은 한 클래스 안에서만 적용된다. advice가 여러 개면 우선순위가 높은 advice의 원인 매칭이 낮은 advice의 루트 매칭보다 먼저 선택된다. 그래서 주요 루트 예외 매핑은 order로 우선순위를 정한 `@ControllerAdvice`에 선언하라고 권한다.
- `HttpSession` 인자는 세션을 강제로 만들고 세션 접근은 스레드 안전하지 않다. 예외 처리에서 세션을 꼭 써야 하는지 먼저 따진다.

## example

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 자체 형식: {"code":"USER_404","message":"회원을 찾을 수 없습니다"}
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handle(BusinessException e) {
        ErrorCode code = e.getErrorCode();
        return ResponseEntity.status(code.status())
                .body(new ErrorResponse(code.name(), code.message()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnknown(Exception e) {
        log.error("처리되지 않은 예외", e);
        return ResponseEntity.internalServerError()
                .body(new ErrorResponse("SERVER_500", "서버 오류가 발생했습니다"));
    }
}
```

```java
// ProblemDetail 방식 (RFC 9457)
@ExceptionHandler(BusinessException.class)
public ProblemDetail handle(BusinessException e) {
    ProblemDetail pd = ProblemDetail.forStatusAndDetail(e.getErrorCode().status(), e.getMessage());
    pd.setTitle("요청을 처리할 수 없습니다");
    pd.setProperty("code", e.getErrorCode().name());
    return pd;
}
// {"type":"about:blank","title":"요청을 처리할 수 없습니다","status":404,"detail":"...","code":"USER_404"}
```

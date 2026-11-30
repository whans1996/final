---
name: 전역 예외 처리 (@RestControllerAdvice)
category: web
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-exceptionhandler.html
---

## summary

@RestControllerAdvice 클래스의 @ExceptionHandler 메서드는 모든 컨트롤러에서 던진 예외를 한곳에서 잡아 일관된 에러 응답으로 바꾼다.

## body

## 핵심
- 컨트롤러마다 try-catch를 쓰지 않아도 된다.
- 비즈니스 예외는 에러 코드·HTTP 상태·메시지로, 검증 예외는 필드 오류 목록으로, 예상 못한 예외는 500으로 변환한다.
- 더 구체적인 예외 타입의 핸들러가 우선한다.

## 응답 형식: ProblemDetail과 자체 형식
- **ProblemDetail**(Spring 6): HTTP API 에러 표준 RFC 9457 형식(`type`, `title`, `status`, `detail`, `instance`)을 만드는 클래스다. 필요한 필드는 `setProperty`로 더한다. 스프링이 던지는 기본 예외(검증 실패, 지원하지 않는 메서드 등)도 같은 형식으로 바꾸려면 `ResponseEntityExceptionHandler`를 상속하거나 `spring.mvc.problemdetails.enabled=true`를 쓴다.
- **자체 형식**: `{code, message, details}`처럼 팀이 정한 구조. 프론트엔드가 `code`로 분기하기 쉽다. 바이브노트가 이 방식이다.
- 어느 쪽이든 **모든 API가 같은 형식**을 쓰는 것이 핵심이다. 섞여 있으면 프론트엔드가 에러를 해석하지 못한다.

## 주의
500 응답에 예외 메시지나 스택 트레이스를 그대로 담으면 내부 정보가 노출된다. 로그에만 남기고 응답은 일반 메시지로 보낸다.

## summary-beginner

전역 예외 처리는 건물 곳곳에서 생긴 문제를 한 고객센터 창구로 모아 같은 안내문으로 답해 주는 것과 같아요. 컨트롤러마다 따로 사과문을 쓰지 않아도 돼요.

## summary-junior

`@ControllerAdvice`(REST용은 `@RestControllerAdvice`) 클래스의 `@ExceptionHandler` 메서드는 컨트롤러 메서드에서 던진 예외를 받아, 메서드 인자로 선언한 예외 타입에 맞춰 `ResponseEntity`·`ProblemDetail` 같은 응답으로 바꾼다.

## summary-senior

예외 처리를 `HandlerExceptionResolver` 단계 한곳에 모아 컨트롤러를 정상 흐름만 남게 했지만, 루트·원인 예외 매칭과 여러 advice 사이의 우선순위 규칙을 모르면 엉뚱한 핸들러가 선택된다.

## body-beginner

큰 쇼핑몰에서 어느 매장에서 문제가 생기든 손님은 1층 고객센터로 안내받죠. 고객센터는 문제 종류를 보고 정해진 안내문으로 답해요. 전역 예외 처리도 같아요. 컨트롤러 여러 곳에서 오류(예외)가 나도, 한 클래스가 그것을 모아 받아 같은 모양의 오류 응답으로 바꿔 보내요.

이렇게 하면 컨트롤러마다 try-catch를 반복해 쓰지 않아도 되고, 프론트엔드는 어떤 API에서 실패하든 같은 형식의 오류를 받게 돼요.

## 용어
- 예외(exception): 프로그램이 정상적으로 진행할 수 없을 때 "문제 생겼어요" 하고 던지는 신호예요.
- `@ExceptionHandler`: "이 종류의 예외는 내가 처리할게" 하고 표시하는 애너테이션이에요.
- `@RestControllerAdvice`: 여러 컨트롤러에 공통으로 적용되는 예외 처리 클래스에 붙여요.
- 오류 응답: 실패했을 때 보내는 응답이에요. 보통 상태 코드와 메시지가 들어가요.

## 언제 보게 되나
AI가 만든 백엔드 프로젝트에서 `GlobalExceptionHandler` 같은 이름의 클래스를 자주 봐요. 화면에 뜨는 오류 메시지가 어디서 만들어지는지 찾을 때 이 클래스를 열어 보면 돼요.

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

예외 처리를 컨트롤러 밖 `HandlerExceptionResolver` 단계로 모은 덕에 컨트롤러는 정상 흐름만 남는다. 대가는 "어떤 핸들러가 고를지"가 매칭 규칙에 숨는다는 점이다.

### 설계 포인트
- 인자 시그니처는 가능한 한 구체적으로 둔다. 여러 타입을 한 메서드로 받기보다 타입마다 `@ExceptionHandler`를 나누면 루트·원인 불일치가 줄어든다.
- 같은 예외라도 `produces`로 미디어 타입을 나눌 수 있다. API 클라이언트에는 JSON 오류, 브라우저에는 HTML 오류 화면을 주는 식이며 중복으로 거부되지 않는다.
- 핸들러가 예외를 원래 모양 그대로 다시 던지면 처음부터 매칭되지 않은 것처럼 나머지 해석 체인으로 넘어간다. 루트 매칭일 때만 처리하고 싶을 때 쓴다.

### 위험
- 루트가 원인보다 우선한다는 규칙은 한 클래스 안에서만 적용된다. advice가 여러 개면 우선순위가 높은 advice의 원인 매칭이 낮은 advice의 루트 매칭보다 먼저 선택된다. 주요 루트 매핑은 순서를 지정한 advice에 모은다.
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

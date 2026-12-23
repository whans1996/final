---
name: ProblemDetail 오류 응답 (RFC 9457)
category: web
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html
prereq: 전역 예외 처리 (@RestControllerAdvice), HTTP 상태 코드 (2xx·4xx·5xx)
ncs: 2001020212_23v6, 2001020218_23v6
---

## summary

`ProblemDetail`은 오류 응답 본문을 RFC 9457 표준 모양(type·title·status·detail 등)으로 담는 스프링 객체다. `@ExceptionHandler`에서 돌려주면 그 status가 HTTP 상태가 되고, 팀마다 제각각인 오류 형식을 표준으로 맞출 수 있다.

## body

## 핵심
- `ProblemDetail`은 RFC 9457 표준 필드와 비표준 필드를 함께 담는 단순한 그릇이다.
- `ErrorResponse`는 HTTP 상태·헤더·RFC 9457 본문을 드러내는 계약이고, 스프링 MVC 예외는 모두 이것을 구현한다. `ErrorResponseException`은 그 기본 구현이라 직접 만든 예외의 부모로 쓰기 좋다.
- `@ExceptionHandler`나 `@RequestMapping` 메서드에서 `ProblemDetail`·`ErrorResponse`를 돌려주면 RFC 9457 응답이 되고, `ProblemDetail`의 status가 HTTP 상태를 정한다.
- `ResponseEntityExceptionHandler`를 상속한 `@ControllerAdvice`를 두면 스프링 MVC 기본 예외와 `ErrorResponseException`이 모두 이 형식으로 바뀐다.

## 주의
- 비표준 필드는 `properties` 맵에 넣는다. Jackson을 쓰면 이 맵이 JSON 최상위 속성으로 펼쳐진다.
- 스프링 MVC 예외의 기본 상세 문구가 구현 내부를 드러내지 않도록 메시지를 바꿔 두는 편이 좋다.
- 스프링 부트에서 `spring.mvc.problemdetails.enabled`를 켜면 부트가 `ResponseEntityExceptionHandler`를 자동 구성한다. 특정 기본 예외를 직접 처리하려면 순서 0인 부트 핸들러보다 앞서게 별도 `@ControllerAdvice`의 순서를 정한다.

## summary-beginner

`ProblemDetail`은 오류가 났을 때 쓰는 정해진 양식의 사고 신고서 같아요. 어떤 종류인지, 제목, 상태 번호, 자세한 설명 칸이 정해져 있어서 받는 쪽이 늘 같은 방식으로 읽을 수 있어요.

## summary-junior

`ProblemDetail.forStatusAndDetail(status, detail)`로 만든 객체를 `@ExceptionHandler`에서 돌려주면 `application/problem+json` 본문의 RFC 9457 응답이 된다. 직접 만든 예외는 `ErrorResponseException`을 상속해 응답 모양을 예외가 들게 할 수 있다.

## summary-senior

오류 본문을 표준 형식에 맞춰 클라이언트가 형식 하나로 해석하게 하고, 예외가 응답 모양을 스스로 들게 해 처리기를 단순하게 했다. 대신 자체 오류 코드 같은 필드는 비표준 속성으로 얹어야 하고, 기본 메시지가 내부 정보를 드러내지 않게 다듬는 일이 남는다.

## body-beginner

회사에서 사고가 나면 정해진 신고서 양식을 써요. "사고 종류, 제목, 처리 결과 번호, 자세한 내용" 칸이 정해져 있어서, 누가 써도 담당자가 같은 방식으로 읽죠. 서버의 오류 응답도 이런 양식이 있으면 프론트엔드가 오류를 한 가지 방법으로 처리할 수 있어요.

RFC 9457이 그 양식의 표준이고, 스프링에서는 `ProblemDetail` 객체가 그 신고서예요. 오류 처리 메서드가 이 객체를 돌려주면 스프링이 표준 모양의 JSON으로 바꿔 보내요. 표준 칸 말고 우리 팀만의 오류 코드도 덧붙일 수 있어요.

## 용어
- RFC 9457: HTTP API의 오류 응답 본문 모양을 정한 표준 문서예요.
- type: 오류 종류를 가리키는 URI예요.
- title: 오류 종류를 짧게 설명한 제목이에요.
- status: 404·409 같은 HTTP 상태 코드예요.
- detail: 이번 오류에 대한 자세한 설명이에요.
- `@ExceptionHandler`: 예외가 나면 대신 응답을 만드는 메서드에 붙이는 표시예요.
- `@RestControllerAdvice`: 컨트롤러에서 난 예외를 한곳에서 대신 처리하는 클래스에 붙이는 표시예요.

## 언제 보게 되나요
오류 응답이 `{"type": ..., "title": ..., "status": 404, "detail": ...}` 모양이면 `ProblemDetail`일 수 있어요. 그 응답을 만드는 `@RestControllerAdvice` 클래스를 찾아보면 오류 문구를 어디서 정하는지 알 수 있어요.

## body-junior

## 핵심
- `@ExceptionHandler` 메서드가 `ProblemDetail`을 돌려주면 그 status가 HTTP 상태가 된다.
- Jackson JSON·XML 코덱은 `ProblemDetail`에 `application/problem+json`·`application/problem+xml`을 생성 미디어 타입으로 써서 콘텐츠 협상에서 우선되게 한다.
- 비표준 필드는 `properties` 맵에 넣거나(`setProperty("code", ...)`), `ProblemDetail`을 상속해 전용 속성을 둔다. 상속할 때는 복사 생성자로 기존 객체에서 만든다.
- 직접 만든 예외가 `ErrorResponseException`을 상속하면, `ResponseEntityExceptionHandler`를 상속한 advice가 따로 핸들러 없이 그 예외를 RFC 9457 본문으로 바꾼다.

## 순서
1. 컨트롤러에서 예외가 던져진다.
2. `ResponseEntityExceptionHandler`의 `@ExceptionHandler` 메서드가 `ErrorResponse` 예외(스프링 기본 웹 예외 포함)를 받는다.
3. `MessageSource`로 type·title·detail 메시지 코드를 풀어 `ProblemDetail` 필드를 고친다.
4. status로 HTTP 상태를 정하고 본문을 쓴다.

메시지 코드를 3단계에서 푸는 덕분에 예외 클래스를 고치지 않고 메시지 파일만으로 문구를 바꾸고 다국어로 낼 수 있다.

## 주의
- 메시지 코드 기본 규칙은 title은 `problemDetail.title.`, type은 `problemDetail.type.` 뒤에 예외의 전체 클래스 이름을, detail은 `problemDetail.` 뒤에 클래스 이름(필요하면 접미사)을 붙인다.
- 7.1부터는 `instance` 필드를 요청 경로로 채우지 않는다 (그 이전 버전에서는 요청 경로가 들어가 예제 응답과 다를 수 있다). 문제 발생 하나를 가리키는 식별자로 쓰라는 명세의 뜻에 맞춘 변경이다.

## body-senior

## 설계 의도
예외가 `ErrorResponse`를 구현해 자신이 어떤 HTTP 응답이 되는지 스스로 드러내게 하고, `ResponseEntityExceptionHandler`가 이를 한곳에서 표준 본문으로 렌더링한다. 형식을 표준에 맞춘 대신 팀 고유 정보는 비표준 속성으로 얹는다.

## 다른 선택지
- 모든 RFC 9457 응답에 공통 처리를 하려면 `WebMvcConfigurer`로 `ErrorResponse` 인터셉터를 등록한다.
- 클라이언트 쪽에서는 `RestClientResponseException`·`WebClientResponseException`의 `getResponseBodyAs`로 본문을 `ProblemDetail`이나 그 하위 클래스로 읽는다.

## 위험
- 부트의 자동 구성 핸들러는 순서 0이라, 같은 예외를 맡는 내 advice의 순서를 정하지 않으면 내 처리가 적용되지 않을 수 있다.

## example

```java
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

// 예외가 자신의 HTTP 응답 모양(상태·본문)을 직접 들고 있다
class CardNotFoundException extends ErrorResponseException {
    CardNotFoundException(long id) {
        super(HttpStatus.NOT_FOUND, problem(id), null);
    }

    private static ProblemDetail problem(long id) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "카드 " + id + "번이 없습니다");
        pd.setType(URI.create("https://vibenote.example/problems/card-not-found"));
        pd.setTitle("카드를 찾을 수 없음");
        pd.setProperty("code", "CARD_404"); // 비표준 필드 → JSON 최상위 속성
        return pd;
    }
}

// 스프링 MVC 기본 예외와 ErrorResponseException(위 예외 포함)을 RFC 9457 본문으로 바꾼다
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    // 직접 만든 핸들러도 ProblemDetail을 돌려주면 같은 형식이 된다
    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail handleState(IllegalStateException ex) {
        ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        pd.setTitle("요청을 지금 처리할 수 없음");
        pd.setDetail("잠시 후 다시 시도해 주세요"); // 내부 메시지(ex.getMessage())는 내보내지 않는다
        return pd;
    }
}
```

```http
HTTP/1.1 404 Not Found
Content-Type: application/problem+json

{"type":"https://vibenote.example/problems/card-not-found","title":"카드를 찾을 수 없음","status":404,"detail":"카드 4번이 없습니다","code":"CARD_404"}
```

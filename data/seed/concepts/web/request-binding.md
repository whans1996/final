---
name: 요청 파라미터 바인딩 (@PathVariable·@RequestParam·@RequestBody)
category: web
difficulty: BEGINNER
reference: https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/arguments.html
prereq: @RestController와 요청 매핑, URI 구조 (스킴·호스트·경로·쿼리)
---

## summary

컨트롤러 메서드 파라미터에 어노테이션을 붙여 URL 경로, 쿼리 문자열, 요청 본문(JSON)의 값을 자바 객체로 받는다.

## body

## 핵심
- `@PathVariable`: `/users/{id}`의 `id`처럼 경로의 일부.
- `@RequestParam`: `?page=2&keyword=spring` 같은 쿼리 문자열. `required = false`, `defaultValue`로 선택값을 지정한다.
- `@RequestBody`: 요청 본문 JSON을 객체(주로 record DTO)로 변환한다.

## 주의
- 식별자는 경로, 검색·필터·정렬 조건은 쿼리, 생성·수정 데이터는 본문에 두는 것이 일반적이다.
- 본문 JSON 형식이 틀리면 400 응답이 난다. 전역 예외 처리에서 일관된 에러 형식으로 바꿔 준다.

## summary-beginner

요청 바인딩은 주문서의 여러 칸(주소, 옵션, 요청 사항)에서 필요한 값을 꺼내 메서드 매개변수 자리에 하나씩 넣어 주는 일이에요. 우리는 어느 칸에서 꺼낼지만 표시하면 돼요.

## summary-junior

컨트롤러 메서드 파라미터에 `@PathVariable`(URI 변수), `@RequestParam`(요청 파라미터), `@RequestBody`(본문)를 붙이면 스프링이 값을 꺼내 선언한 타입으로 변환해 넣어 준다.

## summary-senior

파라미터 선언만으로 요청의 어느 부분을 어떻게 변환할지 정하게 해 서블릿 API 의존을 줄였지만, 애너테이션을 생략했을 때의 기본 규칙이 의도와 다르게 작동할 수 있다.

## body-beginner

식당 주문서를 떠올려 보세요. 테이블 번호, 메뉴, 요청 사항이 서로 다른 칸에 적혀 있고, 주방은 칸을 보고 필요한 값을 꺼내 쓰죠. 서버에 오는 요청도 여러 칸으로 되어 있어요. 주소(URL) 안의 값, 주소 뒤 `?` 다음에 붙는 값, 요청 본문에 담긴 JSON이 따로따로 와요.

스프링에서는 컨트롤러 메서드의 매개변수 앞에 "이 값은 어느 칸에서 꺼내라"는 표시를 붙여요. 그러면 스프링이 값을 꺼내 숫자나 객체처럼 원하는 모양으로 바꿔 넣어 줘요. 직접 문자열을 잘라 내고 숫자로 바꾸는 코드를 쓰지 않아도 돼요.

## 용어
- 바인딩: 요청에 담긴 값을 메서드 매개변수에 연결해 넣는 일이에요.
- `@PathVariable`: 주소 안의 `{id}` 같은 자리에서 값을 꺼내요.
- `@RequestParam`: `?page=2` 같은 요청 파라미터에서 값을 꺼내요.
- `@RequestBody`: 요청 본문(보통 JSON)을 객체로 바꿔요.

## 언제 보게 되나
AI가 만든 컨트롤러의 메서드 선언부를 보면 매개변수 앞에 이 애너테이션들이 붙어 있어요. 그 한 줄만 읽어도 이 API가 어떤 입력을 어디서 받는지 알 수 있어요.

## body-junior

## 핵심
- `@PathVariable`은 URI 템플릿 변수, `@RequestParam`은 서블릿 요청 파라미터(멀티파트 파일 포함), `@RequestHeader`는 헤더, `@CookieValue`는 쿠키 값을 꺼낸다. 값은 선언한 타입으로 변환된다.
- `@RequestBody`는 본문을 `HttpMessageConverter`로 선언한 타입으로 변환한다. 헤더까지 함께 필요하면 `HttpEntity<B>`로 받는다.
- `required` 속성이 있는 애너테이션과 `java.util.Optional`을 함께 쓰면 `required=false`와 같다.

## 순서 (애너테이션이 없을 때)
1. 지원 목록에 있는 타입(`HttpServletRequest`, `Principal`, `Locale` 등)이면 그것으로 해석한다.
2. 아니고 단순 타입(`BeanUtils#isSimpleProperty` 기준)이면 `@RequestParam`으로 해석한다.
3. 그 밖의 타입은 `@ModelAttribute`로 해석되어 데이터 바인딩과 검증이 적용된다.

그래서 DTO 파라미터에서 `@RequestBody`를 빠뜨리면 JSON 본문을 읽지 않고 `@ModelAttribute`로 바인딩된다. "값이 다 null로 들어온다"면 이것부터 확인한다.

## 주의
- 검증 오류를 직접 받으려면 `Errors`나 `BindingResult`를 검증 대상 파라미터 바로 뒤에 선언해야 한다.
- `HttpSession` 파라미터는 세션이 반드시 있게 만든다. 세션 접근은 스레드 안전하지 않다.
- 리액티브 타입은 메서드 인자로 지원되지 않는다.

## body-senior

스프링 MVC는 컨트롤러를 서블릿 API에서 떼어 내고, 파라미터 선언이 곧 요청 해석 규칙이 되게 했다. 시그니처만 봐도 입력이 드러나고 테스트가 쉬워지는 대신, 해석 규칙이 애너테이션·타입·기본 규칙에 나뉘어 있어 생략이 많을수록 동작을 추론하기 어렵다.

### 다른 선택지
- 저수준 접근: `HttpServletRequest`, `InputStream`·`Reader`(원본 본문), `WebRequest`(서블릿 API를 직접 쓰지 않는 일반 접근). 변환 규칙을 직접 다뤄야 할 때만 쓴다.
- `@RequestBody`와 `HttpEntity<B>`: 본문만 필요하면 전자, 헤더도 함께 보려면 후자.
- `@ModelAttribute`: 폼·쿼리 파라미터 여러 개를 객체 하나로 묶는다.

### 위험
- `HttpSession`을 받으면 세션이 강제로 생긴다. 같은 세션에 동시 요청이 허용된다면 `RequestMappingHandlerAdapter`의 `synchronizeOnSession`을 켜는 것을 검토한다.
- `Principal` 파라미터는 `@AuthenticationPrincipal`이 붙으면 스프링 시큐리티 리졸버가 `Authentication#getPrincipal`로 풀고, 없으면 `HttpServletRequest#getUserPrincipal`로 `Authentication` 자체가 들어온다. 같은 자리처럼 보여도 들어오는 객체가 다르다.
- 공개 API는 애너테이션 생략 규칙에 기대지 말고 명시하는 편이 안전하다.

## example

```java
@GetMapping("/api/concepts")
public PageResponse<ConceptResponse> search(
        @RequestParam(required = false) String keyword,
        @RequestParam(defaultValue = "1") int page) { ... }
```

```java
@PatchMapping("/api/posts/{id}")
public PostResponse update(@PathVariable long id, @RequestBody PostUpdateRequest req) { ... }
```

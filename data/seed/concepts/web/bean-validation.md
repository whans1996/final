---
name: Bean Validation (@Valid)
category: web
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/core/validation/beanvalidation.html
prereq: 요청 파라미터 바인딩 (@PathVariable·@RequestParam·@RequestBody)
---

## summary

Bean Validation은 모델 필드에 `@NotNull`·`@Size`·`@Min` 같은 제약을 선언해 두면 검증기가 그 선언대로 객체를 검사하게 하는 Java API이고, 스프링이 이를 지원한다.

## body

## 핵심
- `DataBinder`에 검증기를 설정하고 `binder.validate()`를 부르면 검증 오류가 binder의 `BindingResult`에 자동으로 쌓인다.
- 스프링 MVC는 AOP 없이 같은 메서드 검증 기반을 내장으로 지원한다.
- 클래스패스에 Hibernate Validator 같은 공급자가 있으면 자동으로 감지된다.

## 패키지 이름
- 검증 API 타입은 `jakarta.validation` 패키지에 있다 (`jakarta.validation.Validator`, `jakarta.validation.ConstraintValidator`). AI가 다른 패키지를 import한 코드를 내놓으면 이 이름부터 확인해 보자.

## 주의
- 서비스 메서드를 검증하려면 대상 클래스에 `@Validated`를 붙여야 한다. 메서드 파라미터에 제약만 있고 클래스에 `@Validated`가 없으면 빠뜨리지 않았는지 확인한다.
- 메서드 검증은 프록시를 거치므로 메서드·접근자로 호출해야 하고, 직접 필드 접근으로는 동작하지 않는다.
- 입력 형식은 DTO 제약으로, "이미 가입된 이메일" 같은 비즈니스 규칙은 Service에서 확인하는 편이 역할이 잘 나뉜다.

## summary-beginner

Bean Validation은 입력 칸마다 "꼭 채우기", "64자 이하" 같은 규칙 스티커를 붙여 두면, 검사기가 그 스티커대로 값이 맞는지 대신 확인해 주는 방식이에요.

## summary-junior

필드에 `@NotNull`·`@Size`·`@Min` 같은 제약 애너테이션을 선언하면 Bean Validation 검증기가 그 선언대로 객체를 검사한다. 스프링은 `LocalValidatorFactoryBean`으로 검증기를 빈으로 만들어 주입할 수 있게 한다.

## summary-senior

검증 규칙을 흩어진 if 문 대신 모델 위의 선언(메타데이터)으로 모아 여러 계층이 공유하게 했지만, 서비스 메서드 검증은 AOP 프록시에 기대므로 프록시의 제약을 그대로 안는다.

## body-beginner

놀이기구 입구에 "키 120cm 이상" 표지판이 붙어 있으면, 직원은 표지판에 적힌 대로만 확인하면 돼요. Bean Validation도 같아요. 데이터를 담는 클래스의 필드 위에 "비어 있으면 안 됨", "64자 이하", "0 이상" 같은 규칙을 애너테이션으로 붙여 두면, 검증기가 그 규칙대로 값을 검사해요. 규칙을 if 문으로 여기저기 흩어 쓰지 않아도 되고, 규칙이 필드 바로 옆에 있어 읽기도 쉬워요.

## 용어
- 제약(constraint): 값이 지켜야 할 규칙이에요. `@NotNull`, `@Size(max=64)`, `@Min(0)`처럼 써요. 기본 제공 규칙 말고 직접 만든 규칙도 쓸 수 있어요.
- 검증기(Validator): 붙어 있는 규칙을 읽고 실제 값을 확인하는 부품이에요.
- 애너테이션: `@`로 시작하는 표시예요. 코드에 설명표를 붙이는 것과 비슷해요.
- Hibernate Validator: Bean Validation 공급자 중 하나예요. 클래스패스에 있으면 스프링이 알아서 찾아 써요.

## 언제 보게 되나
AI가 만든 회원가입·글쓰기 요청 클래스(DTO)를 열면 필드마다 `@NotNull`, `@Size` 같은 애너테이션이 줄줄이 붙어 있는 것을 볼 수 있어요. 그 클래스가 "어떤 입력을 받아 주는지"가 거기에 적혀 있다고 생각하면 돼요.

## body-junior

## 핵심
- 필드에 제약을 선언하면 런타임이 그 제약을 강제한다. 기본 제약 외에 직접 만든 제약도 쓸 수 있다.
- `LocalValidatorFactoryBean`을 빈으로 두면 기본 부트스트랩으로 Bean Validation이 초기화되고, 클래스패스에 있는 Hibernate Validator 같은 공급자가 자동으로 감지된다.
- 이 빈은 `jakarta.validation.Validator`를 구현하고 스프링의 `org.springframework.validation.Validator`로도 적응하므로 어느 쪽 타입으로도 주입받을 수 있다.

## 순서
1. `DataBinder`를 대상 객체로 만들고 `setValidator`로 검증기를 정한 뒤, `binder.bind(...)`로 값을 대상 객체에 채운다.
2. `binder.validate()`를 호출해 검증기를 실행한다. 검증 오류는 `getBindingResult()`로 꺼낸다.
3. `LocalValidatorFactoryBean`이 스프링 Validator로 쓰이면 내부 jakarta 검증기를 부른 뒤 `ConstraintViolation`을 `FieldError`로 바꿔 `Errors`에 등록한다.

문서 예제도 대상 객체에 바인딩을 마친 다음 검증 로직을 호출하는 순서다.

## 주의
- `@Valid` 메서드 파라미터는 필드·속성의 위반까지 연쇄(cascade)로 잡히고, 그 결과는 오류를 `FieldError`로 보여 주는 `ParameterErrors`로 묶인다.
- 서비스 메서드 파라미터를 검증하려면 `MethodValidationPostProcessor`를 빈으로 등록하고 클래스에 `@Validated`를 붙인다.
- `@Size` 위반이면 `Size.person.name`, `Size.name`, `Size.java.lang.String`, `Size` 같은 오류 코드가 만들어지므로, 메시지 소스에 그 코드로 문구를 등록해 기본 메시지를 바꿀 수 있다.

## body-senior

제약을 애너테이션 메타데이터로 선언하게 한 것은 검증 규칙을 모델 옆에 모아 웹·서비스 계층이 같은 규칙을 공유하게 하려는 설계다. 대신 규칙이 언제 실행되는지는 프레임워크가 정하므로, 호출 경로마다 검증이 실제로 도는지 확인해야 한다.

### 다른 선택지
- 메서드 검증(`MethodValidationPostProcessor` + `@Validated`): 서비스 경계에서 파라미터를 검사한다. 인터페이스 메서드면 JDK 동적 프록시, 아니면 CGLIB 프록시에 기대므로 프록시의 제약을 받고, 직접 필드 접근으로는 동작하지 않는다.
- 스프링 MVC·WebFlux의 내장 메서드 검증: 같은 기반을 AOP 없이 쓴다. 웹 입력만 검사하면 이쪽으로 충분하다.
- `DataBinder`에 로컬로 거는 스프링 `Validator`: `addValidators`·`replaceValidators`로 여러 검증기를 걸 수 있어, 전역 Bean Validation과 로컬 규칙을 함께 쓸 때 맞다.

### 예외 모양 고르기
기본은 `ConstraintViolationException`이다. `setAdaptConstraintViolations(true)`를 켜면 `MethodValidationException`이 나고, 오류가 파라미터별 `ParameterValidationResult`로 묶인다. 오류 응답을 파라미터 단위로 만들려면 후자가 다루기 쉽다.

### 위험
커스텀 `ConstraintValidator`는 `SpringConstraintValidatorFactory` 덕분에 다른 빈을 주입받을 수 있다. 편하지만 DB 조회 같은 무거운 의존을 넣으면 검증이 느려지고 단위 테스트가 어려워지니 꼭 필요한 곳에만 쓴다.

## example

```java
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 64) String password,
        @NotBlank @Size(max = 20) String nickname) { }
```

```java
@PostMapping("/api/auth/signup")
public ResponseEntity<Void> signup(@Valid @RequestBody SignupRequest req) { ... }
```

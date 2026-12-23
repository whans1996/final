---
name: 커스텀 검증 애너테이션 (ConstraintValidator)
category: web
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/core/validation/beanvalidation.html
prereq: Bean Validation (@Valid), 애너테이션 만들기 (@Retention·@Target)
---

## summary

기본 제약(`@NotBlank` 등)으로 표현할 수 없는 규칙은 `@Constraint` 애너테이션과 `ConstraintValidator` 구현 한 쌍으로 직접 만든다. 스프링이 검증기를 만들어 주므로 다른 빈을 주입받아 쓸 수 있다.

## body

## 핵심
- 제약 하나는 두 부분으로 이뤄진다: 제약과 속성을 선언하는 `@Constraint` 애너테이션, 실제 검사를 하는 `jakarta.validation.ConstraintValidator` 구현.
- `@Constraint(validatedBy = ...)`가 구현 클래스를 가리키고, 실행 중 제약 애너테이션을 만나면 `ConstraintValidatorFactory`가 그 구현을 만든다.
- `LocalValidatorFactoryBean`은 기본으로 `SpringConstraintValidatorFactory`를 구성해 스프링이 검증기를 만들게 하므로, 검증기도 다른 빈처럼 의존성을 주입받는다.
- 서비스 메서드의 파라미터를 검사하려면 `MethodValidationPostProcessor`를 두고 대상 클래스에 `@Validated`를 붙인다.

## 주의
- 스프링 메서드 검증은 AOP 프록시에 기대므로 프록시를 거친 메서드 호출만 검사된다. 필드에 직접 접근하면 동작하지 않는다.
- 스프링 MVC는 같은 메서드 검증을 AOP 없이 기본으로 지원한다.
- 기본 오류 메시지는 `MessageSource` 메시지 파일에 오류 코드로 키를 적어 바꿀 수 있다.

## summary-beginner

커스텀 검증 애너테이션은 기본 검사 도장으로는 부족할 때 우리 서비스만의 검사 도장을 새로 파는 일이에요. 도장(애너테이션)과 실제로 확인하는 검사원(검증기)을 한 쌍으로 만들어요.

## summary-junior

`@Constraint(validatedBy = XxxValidator.class)`를 붙인 애너테이션을 만들고 `ConstraintValidator<A, T>`의 `isValid`를 구현한다. 스프링이 검증기를 만들기 때문에 생성자로 다른 빈을 주입받을 수 있다.

## summary-senior

제약 선언과 검사 구현을 분리해 같은 규칙을 DTO 필드와 메서드 파라미터 어디에나 붙이게 했다. 검증기를 스프링 빈처럼 만들어 저장소 조회 같은 규칙도 넣을 수 있지만, 메서드 검증은 프록시를 거친 호출에서만 동작한다.

## body-beginner

놀이공원 입구에는 "키 120cm 이상" 같은 기본 표지판이 있죠. 그런데 "올해 연간 회원권이 있는 사람만" 같은 규칙은 표지판만으로는 확인할 수 없어서, 회원 명단을 볼 수 있는 직원이 필요해요. 커스텀 검증 애너테이션이 그 역할이에요. 표지판(애너테이션)을 붙여 두면 직원(검증기)이 실제로 확인해요.

스프링에서는 그 직원이 다른 부품을 넘겨받을 수 있어요. 그래서 "목록에 있는 카테고리인지" 같은 확인도 할 수 있어요.

## 용어
- 검증(validation): 들어온 값이 규칙에 맞는지 확인하는 일이에요.
- Bean Validation: `@NotBlank`·`@Size`처럼 애너테이션으로 규칙을 선언하는 자바 표준이에요.
- 제약(constraint): `@NotBlank`처럼 값이 지켜야 할 규칙 하나예요.
- 검증기(validator): 그 규칙을 실제로 검사하는 클래스예요.
- 의존성 주입: 스프링이 필요한 부품을 객체에 대신 넣어 주는 일이에요.

## 언제 보게 되나요
요청 DTO에 `@ValidCategory`처럼 처음 보는 애너테이션이 붙어 있으면, 그 이름으로 `ConstraintValidator`를 구현한 클래스를 찾아보세요. 실제 규칙은 그 클래스의 `isValid` 메서드에 있어요.

## body-junior

## 핵심
- 애너테이션에 `@Constraint(validatedBy = AllowedCategoryValidator.class)`와 `@Target`·`@Retention(RUNTIME)`을 붙인다.
- 검증기는 `ConstraintValidator<AllowedCategory, String>`을 구현하고 `isValid(value, context)`에서 참·거짓을 돌려준다.
- 스프링이 검증기를 만들므로 문서 예제처럼 `@Autowired` 필드나 생성자로 다른 빈을 받을 수 있다.
- 컨트롤러에서는 `@Valid @RequestBody`로 DTO를 검사하고, 서비스 메서드는 클래스에 `@Validated`를 붙여 파라미터를 검사한다.

## 순서
1. 요청 DTO나 메서드 파라미터에 붙은 제약 애너테이션을 만난다.
2. `ConstraintValidatorFactory`(스프링에서는 `SpringConstraintValidatorFactory`)가 `validatedBy`에 적힌 검증기를 만든다. 이때 의존성이 주입된다.
3. `isValid`가 불려 결과가 위반 목록으로 모인다.
4. 메서드 검증에서는 기본으로 `ConstraintViolationException`이 던져진다.

검증기가 스프링을 거쳐 만들어지기 때문에 2단계에서 주입이 가능하다. 그래서 검증기를 직접 `new`로 만들지 않고 애너테이션으로만 연결한다.

## 주의
- `MethodValidationPostProcessor`의 `setAdaptConstraintViolations(true)`를 켜면 `ConstraintViolationException` 대신 파라미터별로 묶은 `MethodValidationException`이 던져진다.
- 같은 클래스 안에서 자기 메서드를 부르면 프록시를 거치지 않아 메서드 검증이 일어나지 않는다.

## body-senior

## 설계 의도
선언(`@Constraint`)과 구현(`ConstraintValidator`)을 나눠, 도메인 모델에는 규칙의 이름만 남기고 검사 로직은 교체 가능한 클래스로 뺐다. 스프링은 `SpringConstraintValidatorFactory`로 검증기 생성을 맡아 주입을 열어 줬다. 대가는 검증기가 다른 빈에 기대면 그 규칙을 스프링 밖에서 단독으로 쓰기 어려워진다는 점이다.

## 다른 선택지
- Bean Validation API를 직접 쓰려면 `jakarta.validation.Validator`를, 스프링 `Errors`에 `FieldError`로 받으려면 `org.springframework.validation.Validator`를 주입받는다. `LocalValidatorFactoryBean`이 둘 다 구현한다.
- 메서드 검증 예외를 다루기 쉽게 하려면 `setAdaptConstraintViolations(true)`로 `MethodValidationException`을 받는다. 파라미터별 `ParameterValidationResult`로 오류가 묶인다.
- 스프링 MVC 컨트롤러라면 AOP 없이 기본 메서드 검증을 쓸 수 있다.

## 위험
- 메서드 검증은 JDK 동적 프록시나 CGLIB 프록시에 기대므로, 프록시를 거치지 않는 호출이나 필드 직접 접근에서는 검사가 빠진다.
- 검증기 안에서 저장소를 조회하면 검사마다 외부 호출이 생긴다. 규칙이 무거우면 서비스 로직으로 옮길지 따져 보기를 권한다.

## example

```java
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = AllowedCategoryValidator.class)
@interface AllowedCategory {
    String message() default "지원하지 않는 카테고리입니다";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

@Component
class CategoryRegistry {
    private final Set<String> names = Set.of("java", "spring", "web");
    boolean exists(String name) { return names.contains(name); }
}

// 스프링이 만들어 주므로 다른 빈을 생성자로 받을 수 있다
class AllowedCategoryValidator implements ConstraintValidator<AllowedCategory, String> {
    private final CategoryRegistry registry;
    AllowedCategoryValidator(CategoryRegistry registry) { this.registry = registry; }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || registry.exists(value); // null 검사는 @NotBlank에 맡긴다
    }
}

record CardRequest(@NotBlank String name, @NotBlank @AllowedCategory String category) {}

@RestController
class CardController {
    @PostMapping("/api/cards")
    String create(@Valid @RequestBody CardRequest request) { return request.name(); }
}

@Service
@Validated // 스프링 메서드 검증 대상: 프록시를 거친 호출만 검사한다
class CardService {
    public String move(@AllowedCategory String category, @NotBlank String name) { return category + "/" + name; }
}
```

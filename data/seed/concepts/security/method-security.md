---
name: 메서드 보안 (@PreAuthorize)
category: security
difficulty: JUNIOR
reference: https://docs.spring.io/spring-security/reference/servlet/authorization/method-security.html
---

## summary

메서드 보안은 요청 수준에 더해 메서드 수준에서도 인가를 모델링하는 기능으로(`also supports modeling at the method level`), 메서드에 `@PreAuthorize`를 붙이면 호출(`method invocations`) 전에 권한을 검사한다. SpEL 식으로 역할뿐 아니라 파라미터 값까지 조건으로 쓸 수 있다.

## body

## 핵심
- `@EnableMethodSecurity`로 켠다. (예전 `@EnableGlobalMethodSecurity`는 이제 사용 중단(`now deprecated`)되었고 옮기기가 권장된다(`encouraged to migrate`).)
- `@PreAuthorize("hasRole('ADMIN')")`: 관리자만 호출할 수 있다.
- `@PreAuthorize("#userId == authentication.principal.id")`: 메서드 파라미터가 들어간 식을 평가해(`evaluate more complex expressions that involve the method parameters`) `#userId`를 로그인 사용자와 비교한다.
- 실패하면 인터셉터가 `AccessDeniedException`을 던지고, `ExceptionTranslationFilter`가 이를 잡아 403 상태 코드로 응답한다(`returns a 403 status code`).

## URL 규칙과 비교
- 메서드 수준 인가를 요청 수준 인가보다 언제 선호할지(`favor method-level authorization over request-level authorization`)는 어느 정도 취향 문제(`comes down to taste`)이고, 가장 큰 차이(`main tradeoff`)는 인가 규칙을 어디에 둘지다.
- 메서드 보안은 서비스 계층에서 보안을 강제하거나(`Enforcing security at the service layer`) 메서드 파라미터·반환값이 판단에 들어가는 세밀한 인가 로직(`fine-grained authorization logic`)에 알맞다.
- 소유자 확인(내 글만 수정)처럼 DB 조회가 필요한 검사는 Service 코드나 커스텀 빈 호출(`@bean.check(...)`)로 하기도 한다.

## 주의
- 어노테이션 방식에서는 어노테이션이 없는 메서드는 보호되지 않으므로(`unannotated methods are not secured`), `HttpSecurity`에 모든 요청을 받는 규칙(`catch-all authorization rule`)을 함께 두기를 권한다.
- SpEL은 문자열이라 오타를 컴파일 때 잡지 못할 수 있다. 테스트로 확인한다.

## summary-beginner

건물 입구 경비원 말고, 중요한 방 문 앞마다 따로 서 있는 경비원이에요. 메서드 위에 "관리자만" 같은 표시를 붙이면, 그 메서드가 실행되기 직전에 자격을 확인해요.

## summary-junior

`@EnableMethodSecurity`를 켜면 `@PreAuthorize`·`@PostAuthorize` 등이 동작한다. `@PreAuthorize`는 메서드 호출 전에, `@PostAuthorize`는 `returnObject`를 돌려주기 직전에 SpEL 식을 평가한다.

## summary-senior

메서드 보안은 메서드 파라미터와 반환값이 인가 판단에 들어가는(`contribute to the authorization decision`) 세밀한 규칙을 메서드 곁에 두게 한다. 대가(`main tradeoff`)는 인가 규칙을 설정 클래스와 메서드 중 어디에 둘지(`authorization rules to live`)다.

## body-beginner

박물관을 떠올려 보세요. 입구에서 표를 확인하는 경비원(URL 규칙)이 있지만, 귀중품 보관실 문 앞에는 "직원만 출입"이라는 경비원이 따로 있어요. 어느 복도로 돌아오든 그 방에 들어가려면 결국 문 앞 경비원을 지나야 하죠. 메서드 보안이 그 문 앞 경비원이에요.

## 용어
- **메서드 보안**: 클래스의 메서드 하나하나에 권한 조건을 붙이는 방식이에요.
- **`@PreAuthorize`**: "실행하기 전에 이 조건을 확인해"라는 표시예요.
- **`@PostAuthorize`**: "실행한 뒤 결과를 돌려주기 전에 확인해"라는 표시예요. 결과가 내 것인지 볼 때 써요.
- **SpEL**: `hasRole('ADMIN')`처럼 따옴표 안에 쓰는 스프링의 작은 조건식 언어예요.

AI가 만든 서비스 클래스에서 메서드 위에 `@PreAuthorize(...)`가 보이면 이 기능이에요. 권한이 없으면 메서드가 아예 실행되지 않고 접근 거부 오류가 나요.

## body-junior

## 핵심
- `@EnableMethodSecurity`는 `@PreAuthorize`·`@PostAuthorize`·`@PreFilter`·`@PostFilter`를 기본으로 켠다(`Enables ... by default`). 예전 `@EnableGlobalMethodSecurity`를 쓰고 있다면 `@EnableMethodSecurity`로 옮기기를 권한다(`you should migrate`).
- `@PreAuthorize("hasAuthority('db') and hasRole('ADMIN')")`처럼 조건을 조합하고, `@authz.decide()`처럼 빈 메서드를 부를 수 있다.
- 메서드 파라미터는 SpEL에서 `#이름`으로 참조하고, 이름은 `DefaultSecurityParameterNameDiscoverer`가 찾는다(`discover the parameter names`). Spring Data의 `@Param("n")`이 붙어 있으면 그 값을 이름으로 써서(`the value is used`) `#n == authentication.name`처럼 비교한다.
- `@PreAuthorize`는 클래스·인터페이스 수준에도 둘 수 있고(`also supported ... at the class and interface level`), `@IsAdmin` 같은 메타 어노테이션(`meta annotations`)으로 묶을 수 있다.

## 순서
1. 메서드 호출이 들어오면 인가 매니저가 `MethodSecurityExpressionHandler`로 SpEL 식을 파싱한다(`parse`).
2. `Supplier<Authentication>`과 `MethodInvocation`을 담은 `MethodSecurityExpressionRoot`로 평가 컨텍스트(`EvaluationContext`)를 만든다.
3. 평가가 통과하면(`evaluation passes`) Spring AOP가 메서드를 호출한다(`proceeds to invoke the method`). 실패하면 인터셉터가 `AuthorizationDeniedEvent`를 발행하고(`publishes`) `AccessDeniedException`을 던진다(`throws`).
4. `@PostAuthorize`가 있으면 `returnObject`로 결과를 검사한 뒤 돌려준다.

`Authentication`을 Supplier로 받는 이유는 실제로 필요할 때까지 조회를 미루기 위해서다. 이 지연 조회(`defer the lookup`)는 `@EnableGlobalMethodSecurity` 대신 `@EnableMethodSecurity`를 쓸 때 자동으로 적용된다(`automatically`).

## 주의
- 문서처럼 `@WithMockUser(roles="ADMIN")` 테스트로 규칙이 지켜지는지 확인하기를 권한다(`enforcing the authorization rule`): 허용 역할은 통과하고 다른 역할은 `AccessDeniedException`이 나는지 본다.

## body-senior

## 설계 의도
`@PreAuthorize`·`@PostAuthorize`에 SpEL 식(`SpEL expressions`)을 쓰면 스프링 시큐리티가 알맞은 `AuthorizationManager` 인스턴스를 만들어 준다(`takes care of creating the appropriate AuthorizationManager instances`). `@EnableMethodSecurity`는 메타데이터 소스·결정 매니저·투표자(`metadata sources`, `decision managers`, `voters`) 대신 단순해진 `AuthorizationManager` API(`simplified AuthorizationManager API`)를 쓴다. 어노테이션은 편의 계층이고, 필요하면 그 아래를 직접 다룰 수 있다.

## 다른 선택지
- `@EnableMethodSecurity(prePostEnabled = false)`로 기본 advisor를 끄고, `AuthorizationManagerBeforeMethodInterceptor.preAuthorize(...)`로 직접 만든 매니저를 등록할 수 있다.
- 어노테이션 없이 AspectJ 포인트컷(`execution(* com.mycompany.*Service.*(..))`)에 `hasRole("USER")`를 걸어 서비스 전체를 한 번에 보호할 수 있다. 규칙이 한곳에 모이지만 메서드를 읽어서는 규칙이 보이지 않는다.
- pre·post 어노테이션용 `AuthorizationManager` 생성을 직접 제어하려면(`creating instances`) 커스텀 `AuthorizationManagerFactory`를 만든다. 예를 들어 모든 역할 검사에 ADMIN 허용을 더한다.
- `@AuthorizeReturnObject`는 반환 객체의 메서드에도 인가를 이어 붙인다.

## 위험
- `@PostAuthorize`는 메서드가 반환된 뒤(`After the method returns`) 검사하므로, 데이터베이스 쓰기를 하는 클래스에는 권장되지 않는다(`not recommended for classes that perform database writes`). 실행 자체가 부수 효과를 남기는 메서드에는 맞지 않는다.
- 메타 어노테이션 템플릿(`hasRole('{value}')`)은 편하지만, 값이 식 안에 그대로 들어가므로 호출부에서 넘기는 문자열을 정해 둔 값으로만 쓴다.

## example

```java
@Configuration
@EnableMethodSecurity
public class MethodSecurityConfig { }
```

```java
@Service
public class AdminConceptService {

    @PreAuthorize("hasRole('ADMIN')")
    public void publish(long conceptId) {
        conceptMapper.updateStatus(conceptId, Status.PUBLISHED);
    }
}
```

```java
@PreAuthorize("#userId == authentication.principal.id")
public ProfileResponse getMyProfile(long userId) { ... }
```

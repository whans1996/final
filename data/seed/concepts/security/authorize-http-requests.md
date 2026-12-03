---
name: URL별 인가 규칙 (authorizeHttpRequests)
category: security
difficulty: JUNIOR
reference: https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html
---

## summary

`authorizeHttpRequests`는 요청 경로·HTTP 메서드마다 `permitAll`·`hasRole`·`authenticated` 같은 인가 규칙을 선언하는 Spring Security 설정이다. 규칙은 나열한 순서대로(`in the order listed`) 보고 첫 일치만 적용한다(`only the first match`).

## body

## 핵심
- 규칙 하나는 요청 매처(`requestMatchers(...)`, `anyRequest()`)와 인가 규칙의 쌍이다. `AuthorizationFilter`는 이 쌍을 선언한 순서대로 보고 처음 맞는 규칙만 요청에 적용한다.
- `permitAll`은 인가가 필요 없는 공개 엔드포인트, `denyAll`은 어떤 경우에도 허용하지 않는 규칙이다. 두 경우 모두 세션에서 `Authentication`을 꺼내지 않는다.
- `hasAuthority`는 일치하는 `GrantedAuthority`를 요구하고, `hasRole`은 `ROLE_`(또는 설정한 기본 접두어)를 붙여 주는 `hasAuthority`의 지름길이다.
- `requestMatchers`에는 경로 문자열 말고도 `HttpMethod`, `RegexRequestMatcher`, 직접 만든 `RequestMatcher`를 줄 수 있다.

## 주의
- 첫 일치만 쓰이므로, 문서 예처럼 `/endpoint` 규칙을 `/**`보다 먼저 두면 `/**`가 `/endpoint`에도 맞더라도 문제가 없다(`not a problem`). 좁은 규칙을 위에, `anyRequest()`를 맨 끝에 두는 편이 좋다.
- 기본으로 모든 디스패처 타입을 인가하므로(`authorizes all dispatcher types by default`) `FORWARD`·`ERROR` 디스패치에서 미묘한 불일치(`subtle mismatches`)로 뜻밖의 `AccessDeniedException`이 날 수 있다. 필요하면 `dispatcherTypeMatchers(FORWARD, ERROR).permitAll()`을 둔다.

## summary-beginner

건물 입구의 출입 안내판처럼 "로비는 누구나, 사무실은 사원증, 서버실은 관리자만"을 적어 두는 설정이에요. 경비원은 안내판을 위에서부터 읽다가 처음 맞는 줄을 따라요.

## summary-junior

`authorizeHttpRequests`에 `requestMatchers("/api/admin/**").hasRole("ADMIN")`처럼 매처와 규칙을 나열하면 `AuthorizationFilter`가 선언 순서대로 비교해 처음 맞는 규칙으로 허용하거나 `AccessDeniedException`을 던진다.

## summary-senior

규칙을 우선순위 순서(`in order of precedence`)로 나열하고 `AuthorizationFilter`가 첫 일치(`first match`)만 적용하게 해, 규칙을 위에서부터 차례로 읽으면 결과를 알 수 있게 했다. 대가로 규칙 목록은 선언한 순서대로(`in the order they were declared`) 하나씩 검토되므로, 규칙 배치 순서를 개발자가 직접 맞춰야 한다.

## body-beginner

회사 건물 입구에 출입 안내판이 있다고 해 볼게요. "로비: 누구나", "서버실: 관리자만", "그 밖의 곳: 사원증 필요". 경비원은 위에서부터 읽다가 처음 맞는 줄대로 판단하고 그 아래 줄은 보지 않아요. 그래서 "그 밖의 곳" 줄이 맨 위에 있으면 서버실도 사원증만으로 들어가게 돼요. `authorizeHttpRequests`가 이 안내판이에요.

## 용어
- **인가(authorization)**: 누구인지 확인된 요청이 이 주소를 써도 되는지 판단하는 일이에요.
- **요청 매처**: "이 요청이 어떤 주소에 해당하는가"를 가려내는 조건이에요. `requestMatchers("/api/auth/**")`처럼 써요.
- **`permitAll`**: 누구나 들어올 수 있는 공개 주소라는 뜻이에요.
- **`authenticated`**: 로그인(인증)한 요청만 허용한다는 뜻이에요.
- **`hasRole`**: 관리자 같은 특정 역할이 있어야 허용한다는 뜻이에요.
- **`anyRequest`**: 위 줄들에 걸리지 않은 나머지 모든 요청이에요.

## 언제 보게 되나
AI가 만든 `SecurityConfig`에서 `.requestMatchers(...).permitAll()` 줄이 이어진 부분이 이 안내판이에요. 줄 순서와 마지막 `anyRequest()` 줄을 꼭 확인해 보세요.

## body-junior

## 순서
1. 먼저(`First`) `AuthorizationFilter`가 `SecurityContextHolder`에서 `Authentication`을 꺼내는(`retrieves`) `Supplier`를 만든다(`constructs`).
2. 그 `Supplier`와 `HttpServletRequest`를 `AuthorizationManager`에 넘기고, `AuthorizationManager`는 요청을 `authorizeHttpRequests`의 패턴과 맞춰 해당 규칙을 실행한다.
3. 인가가 거부되면(`If authorization is denied`) `AuthorizationDeniedEvent`가 발행되고(`published`) `AccessDeniedException`이 던져지며(`thrown`), `ExceptionTranslationFilter`가 이 예외를 처리한다(`handles`).
4. 접근이 허용되면(`If access is granted`) `AuthorizationGrantedEvent`가 발행되고, `AuthorizationFilter`가 `FilterChain`을 이어 가 애플리케이션이 평소대로 처리한다(`process normally`).

## 왜 이 순서인가
`AuthorizationManager` API는 `Supplier<Authentication>`을 쓰므로, 요청이 항상 허용되거나 항상 거부되는(`always permitted or always denied`) 규칙에서는 `Authentication`을 조회하지 않아(`not queried`) 요청이 더 빨라진다(`faster request`).

## 핵심
- `AuthorizationFilter`는 기본으로 Spring Security 필터 체인의 마지막에 있다. 그래서 인증 필터와 공격 방어 필터는 인가를 요구하지 않는다.
- 내가 만든 필터를 `AuthorizationFilter` 앞에 넣으면 그 필터도 인가를 요구하지 않는다.
- `AuthorizationFilter`는 요청마다뿐 아니라 디스패치마다(`on every dispatch`) 실행된다(`runs`). 그래서 뷰로 포워드하거나(`forwarding`) 오류를 디스패치하면(`dispatching the error`) 원래 요청에 한 번, 그 디스패치에 한 번(`once`) 해서 인가가 두 번 일어난다(`authorization happens twice`).

## 주의
- 규칙은 나열한 순서대로 처리되고 첫 일치만 적용되므로(`applying only the first match`), `/api/**`를 `/api/admin/**`보다 먼저 두면 `/api/admin/**` 요청에도 `/api/**` 규칙이 적용되어 관리자 규칙은 쓰이지 않는다. 좁은 규칙을 먼저 둔다.

## body-senior

## 설계 의도
Spring Security는 기본으로 모든 요청에 인증을 요구하지만, `HttpSecurity`를 쓰면 인가 규칙을 직접 선언해야 한다. 마지막 규칙을 `anyRequest().denyAll()`로 두면 규칙 목록이 허용 목록(allow list)이 되어, 새 경로에 규칙을 깜빡해도 열리지 않는다. 문서는 기본 거부를 건강한 보안 습관으로 본다.

## 다른 선택지
- 정적 리소스(`static resources`)는 필터 체인에서 무시(`ignore`)하기보다 `permitAll`로 허용하는 편이 더 안전하다(`more secure`). 정적 리소스에도 보안 헤더(`secure headers`)를 써야 하는데, 무시된 요청(`request is ignored`)에는 Spring Security가 헤더를 쓸 수 없기 때문이다. Spring Security 6부터는 인가 규칙이 필요할 때만 세션을 조회해 예전의 성능 대가도 사라졌다.
- `securityMatchers`는 주어진 `HttpSecurity`를 요청에 적용할지(`should be applied`) 정하고, `requestMatchers`는 그 요청에 적용할 인가 규칙(`authorization rules`)을 정한다.
- 경로 변수와 현재 사용자를 비교하는 등 규칙이 복잡하면 `access(...)`로 직접 만든 `AuthorizationManager`를 쓴다.

## 위험
- `REQUEST` 디스패치에서 만든 보안 컨텍스트가 뒤 디스패치로 이어지더라도(`carries over to subsequent dispatches`), 미묘한 불일치로 `FORWARD`·`ERROR` 디스패치에서 뜻밖의 `AccessDeniedException`이 날 수 있다(`unexpected`).

## example

```java
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
class AuthorizationConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                // 뷰 포워드와 오류 응답 디스패치는 허용한다
                .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                // 위에서부터 처음 맞는 규칙 하나만 적용된다: 좁은 규칙을 먼저 둔다
                .requestMatchers("/api/auth/**", "/css/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN") // ROLE_ADMIN을 찾는다
                .requestMatchers(HttpMethod.DELETE, "/api/notes/**").hasAnyRole("USER", "ADMIN")
                .requestMatchers("/api/**").authenticated()
                // 위 규칙에 걸리지 않은 나머지는 모두 거부한다 (허용 목록)
                .anyRequest().denyAll());
        // 잘못된 순서 예: "/api/**" 규칙을 "/api/admin/**"보다 먼저 두면
        // 관리자 API도 로그인만으로 열린다
        return http.build();
    }
}
```

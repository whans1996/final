---
name: SecurityFilterChain
category: security
difficulty: JUNIOR
reference: https://docs.spring.io/spring-security/reference/servlet/architecture.html
prereq: 인증과 인가, 필터와 인터셉터
---

## summary

스프링 시큐리티는 요청이 컨트롤러에 닿기 전에 여러 보안 필터를 순서대로 통과시킨다. SecurityFilterChain 빈으로 어떤 필터를 어떤 규칙으로 쓸지 설정한다.

## body

## 핵심
- `HttpSecurity`로 CSRF, 세션 정책, URL별 권한, 커스텀 필터 위치를 정한다.
- JWT 방식 API 서버는 보통 세션을 쓰지 않고(STATELESS), CSRF를 끄고, JWT 검증 필터를 `addFilterBefore`로 `UsernamePasswordAuthenticationFilter` 앞에 두는 구성을 많이 쓴다.
- 401·403 응답 형식은 `AuthenticationEntryPoint`, `AccessDeniedHandler`로 바꾼다.

## Security 6(Boot 3)에서 바뀐 점
- `WebSecurityConfigurerAdapter`를 상속해 `configure(HttpSecurity)`를 오버라이드하는 방식은 **제거되었다**. `SecurityFilterChain`을 `@Bean`으로 등록한다.
- `authorizeRequests` → `authorizeHttpRequests`, `antMatchers`·`mvcMatchers` → `requestMatchers`.
- `.and()`로 잇는 체인 대신 람다 DSL(`csrf(csrf -> csrf.disable())`)을 쓴다. 예전 방식은 사용 중단되었다.
- AI가 Boot 2 시절 예제를 내면 위 세 가지가 섞여 컴파일되지 않을 수 있다.

## 주의
- `permitAll` 경로 목록이 넓으면 보호해야 할 API까지 열릴 수 있으니 주의한다. 기본은 `authenticated()`로 두고 공개 경로만 연다.
- 규칙은 위에서부터 처음 맞는 것이 적용된다. `anyRequest()`는 마지막에 둔다.
- 세션 쿠키 기반 인증이라면 CSRF를 끄면 안 된다.

## summary-beginner

공항 보안 검색대처럼, 요청이 컨트롤러에 닿기 전에 여러 검사대를 차례로 지나게 하는 장치예요. 어떤 검사대를 어떤 순서로 둘지 정한 목록이 SecurityFilterChain이에요.

## summary-junior

`FilterChainProxy`는 요청마다 맞는 `SecurityFilterChain`을 골라 그 안의 보안 필터(`CsrfFilter`, `UsernamePasswordAuthenticationFilter`, `AuthorizationFilter` 등)를 정해진 순서로 실행한다. 체인은 `HttpSecurity`로 만들어 `@Bean`으로 등록한다.

## summary-senior

보안을 서블릿 컨테이너가 아니라 스프링 빈 안의 필터 체인으로 관리해 의존성 주입·요청 조건 매칭·체인 분리를 얻었다. 대신 필터 순서와 중복 등록 같은 함정을 개발자가 이해하고 있어야 한다.

## body-beginner

공항을 떠올려 보세요. 탑승구에 가기 전에 신분증 확인, 짐 검사, 몸 검색을 차례로 지나요. 순서가 바뀌면 곤란하겠죠. 신분을 확인하기도 전에 "이 사람은 1등석 라운지 출입 가능"이라고 판단할 수는 없으니까요.

## 용어
- **필터(Filter)**: 요청이 컨트롤러로 가기 전에 잠깐 붙잡아 검사하거나 바꾸는 코드예요.
- **필터 체인**: 필터들을 순서대로 이어 놓은 줄이에요.
- **SecurityFilterChain**: 스프링 시큐리티가 쓰는 보안 필터들의 줄이에요. 어느 요청에 어떤 검사를 할지 정해요.
- **HttpSecurity**: 이 줄을 설정할 때 쓰는 도구예요. `csrf`, `formLogin` 같은 메서드로 필터를 켜고 꺼요.

AI가 만든 스프링 부트 프로젝트에 `SecurityConfig` 클래스가 있고 그 안에 `SecurityFilterChain`을 돌려주는 `@Bean` 메서드가 있다면, 이 서버의 보안 규칙이 거기 모여 있다는 뜻이에요.

## body-junior

## 핵심
- `HttpSecurity`의 DSL 메서드가 필터를 추가한다. 예: `csrf()`는 `CsrfFilter`, `formLogin()`은 `UsernamePasswordAuthenticationFilter`, `authorizeHttpRequests()`는 `AuthorizationFilter`.
- 직접 만든 필터는 `addFilterBefore`·`addFilterAfter`·`addFilterAt`으로 기준 필터의 앞·뒤·같은 자리에 넣는다.
- 어떤 필터를 빼고 싶으면 `httpBasic(basic -> basic.disable())`처럼 DSL의 disable을 쓴다.
- 시작 로그에 "Will secure any request with [...]"로 실제 필터 목록이 찍힌다.

## 순서
1. 서블릿 컨테이너가 요청 URI 경로를 보고 필터와 서블릿(DispatcherServlet)으로 FilterChain을 만든다.
2. `DelegatingFilterProxy`가 스프링 빈인 `FilterChainProxy`에 일을 넘긴다.
3. `FilterChainProxy`가 등록된 `SecurityFilterChain` 중 처음 맞는 하나를 고른다.
4. 그 체인의 보안 필터가 정해진 순서대로 실행된다. 예를 들어 `CsrfFilter`가 앞쪽에서 먼저 돈다.

필터는 자기 뒤쪽 필터와 서블릿에만 영향을 주므로 순서가 매우 중요하다. 인증 필터가 인가 필터보다 먼저 와야 인가 단계가 누구인지 알 수 있다.

## 주의
- 커스텀 필터에 `@Component`를 붙이면 스프링 부트가 컨테이너에도 등록해, 컨테이너와 스프링 시큐리티에서 두 번, 다른 순서로 실행될 수 있다. `FilterRegistrationBean`의 enabled를 false로 둔다.
- `httpBasic()`을 켠 채 `addFilterAt(basic, BasicAuthenticationFilter.class)`를 하면 같은 종류 필터가 두 번 들어간다.

## body-senior

## 설계 의도
서블릿 컨테이너는 스프링 빈을 모르고, 필터 등록은 컨테이너 시작 전에 끝나야 한다. `DelegatingFilterProxy`는 실제 필터 빈 조회를 늦춰 이 문제를 푼다. 그 뒤의 `FilterChainProxy`는 스프링 시큐리티 서블릿 지원의 출발점이라 문제를 추적할 때 디버그 지점으로 좋다.

## 다른 선택지
- 컨테이너 필터는 URL만으로 호출 여부를 정하지만, `FilterChainProxy`는 `RequestMatcher`로 `HttpServletRequest`의 무엇이든 기준으로 체인을 고를 수 있다.
- `SecurityFilterChain`을 여러 개 두면 `/api/**`와 나머지처럼 체인마다 따로 구성할 수 있다. 처음 맞는 체인 하나만 실행되므로 좁은 패턴의 체인을 앞에 둔다. 특정 요청을 무시하려고 필터가 0개인 체인을 둘 수도 있다.

## 위험
- 체인 순서를 잘못 두면 넓은 패턴의 체인이 먼저 잡아 다른 체인 규칙이 적용되지 않는다.
- 인증이 필요한 자원에 인증 없이 오면 `RequestCache`가 요청을 저장했다가 인증 뒤 다시 보낸다. 세션을 쓰지 않는 API라면 `NullRequestCache`로 저장하지 않게 할 수 있다. 보통 필터 순서를 다 알 필요는 없지만, 필요하면 `FilterOrderRegistration` 코드를 확인한다.

## diagram
flowchart LR
A[요청] --> B[CORS 필터]
B --> C[CSRF 필터]
C --> D[JWT 검증 필터]
D --> E[인가 필터]
E --> F[DispatcherServlet]

## practice
- JWT 검증 필터는 `addFilterBefore`로 로그인 폼 필터 앞에 끼워 넣는다.
- 필터 순서가 틀리면 인증 정보가 없는 채로 인가 검사가 돌아 모든 요청이 403이 된다.
- 공개 경로(로그인·문서)는 `permitAll`로 열고 나머지는 `authenticated`로 닫는다.
- 401·403 응답 모양은 `AuthenticationEntryPoint`·`AccessDeniedHandler`로 맞춘다.

## interview
- **Q. SecurityFilterChain이란?**
  - 요청이 컨트롤러에 닿기 전에 지나는 보안 필터들의 줄이다. 빈으로 등록해 설정한다.
- **Q. 필터 순서가 중요한 이유는?**
  - 앞 필터가 만든 인증 정보를 뒤 필터가 쓰기 때문이다. 인증 필터는 인가 필터보다 앞에 있어야 한다.
- **Q. 커스텀 JWT 필터는 어디에 두나요?**
  - 보통 `UsernamePasswordAuthenticationFilter` 앞에 둔다.

## example

```java
@Bean
public SecurityFilterChain filterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter)
        throws Exception {
    http.csrf(csrf -> csrf.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .anyRequest().authenticated())
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
    return http.build();
}
```

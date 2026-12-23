---
name: 인증·인가 실패 응답 (AuthenticationEntryPoint·AccessDeniedHandler)
category: security
difficulty: JUNIOR
reference: https://docs.spring.io/spring-security/reference/servlet/architecture.html
prereq: SecurityFilterChain, HTTP 상태 코드 (2xx·4xx·5xx)
---

## summary

보안 필터에서 난 인증 실패는 AuthenticationEntryPoint가, 인가 실패는 AccessDeniedHandler가 응답으로 바꾼다. 둘을 직접 구현하면 401·403 응답을 API의 JSON 형식에 맞출 수 있다.

## body

## 핵심
- `ExceptionTranslationFilter`가 뒤쪽 필터와 애플리케이션에서 던진 `AuthenticationException`·`AccessDeniedException`을 HTTP 응답으로 바꾼다.
- 사용자가 인증되지 않았거나 `AuthenticationException`이면 "인증 시작"으로 간다. `SecurityContextHolder`를 비우고, 요청을 `RequestCache`에 저장한 뒤, `AuthenticationEntryPoint`로 자격 증명을 요구한다.
- 인증은 됐는데 `AccessDeniedException`이면 `AccessDeniedHandler`가 처리한다.
- `AuthorizationFilter`나 메서드 보안(`@PreAuthorize`)이 던진 예외도 여기서 잡힌다.

## 주의
- 401(인증 필요)과 403(권한 없음)은 섞어 쓰기 쉽다. 보통 API는 EntryPoint에서 401, AccessDeniedHandler에서 403을 돌려주게 나눈다.
- 로그인하지 않은 사용자가 보호된 URL에 오면 `AccessDeniedException`이 나도 AccessDeniedHandler가 아니라 EntryPoint로 간다. 403 응답을 고치려고 Handler만 바꾸면 이 경우가 바뀌지 않는다.
- `ExceptionTranslationFilter`는 자기가 호출한 나머지 체인에서 나온 예외를 잡는다. 그보다 앞에 둔 JWT 필터에서 예외를 던지면 이 흐름으로 처리되는지 따로 확인한다.

## summary-beginner

건물 출입 관리와 같아요. 출입증이 없는 사람은 안내 데스크(AuthenticationEntryPoint)로 보내고, 출입증은 있지만 들어갈 수 없는 층이면 경비(AccessDeniedHandler)가 막아요.

## summary-junior

ExceptionTranslationFilter는 AuthenticationException이나 미인증 사용자를 AuthenticationEntryPoint로, 인증된 사용자의 AccessDeniedException을 AccessDeniedHandler로 보내 HTTP 응답을 만든다.

## summary-senior

보안 예외를 필터 한 곳에서 응답으로 바꿔 컨트롤러가 인증·인가 실패를 몰라도 되게 한다. 대신 그 필터보다 앞이나 체인 밖에서 난 예외는 이 경로를 타지 않아 따로 다뤄야 한다.

## body-beginner

로그인이 필요한 API를 로그인 없이 부르거나, 일반 사용자가 관리자 API를 부르면 서버는 "안 돼요"라고 답해야 해요. 이때 어떤 모양으로 답할지 정하는 부품이 둘 있어요.

회사 건물을 떠올려 보세요. 출입증이 아예 없는 사람은 안내 데스크로 보내 "먼저 출입증을 받아 오세요"라고 해요. 출입증은 있지만 임원 층에 가려는 직원은 경비가 "이 층은 권한이 없어요"라고 막아요. 앞의 안내 데스크가 `AuthenticationEntryPoint`, 뒤의 경비가 `AccessDeniedHandler`예요.

## 용어
- **인증**: "누구인지" 확인하는 일이에요. 실패하면 보통 401로 답해요.
- **인가**: "이 일을 해도 되는지" 확인하는 일이에요. 실패하면 보통 403으로 답해요.
- **예외**: 프로그램이 "문제가 생겼다"고 알리는 신호예요.

프론트엔드가 401을 받으면 로그인 화면으로, 403을 받으면 "권한 없음" 안내로 보내는 경우가 많아요. 그래서 둘이 뒤섞이면 화면이 엉뚱하게 움직여요. AI가 만든 보안 설정에서 이 두 이름을 보면 각각 어떤 상태 코드를 돌려주는지 확인해 보세요.

## body-junior

## 핵심
`ExceptionTranslationFilter`는 보안 필터 중 하나로, 기본 필터 순서에서 `AnonymousAuthenticationFilter` 뒤, `AuthorizationFilter` 앞에 있다. 하는 일은 `try`로 나머지 체인(`filterChain.doFilter`)을 호출하고, 그 안에서 보안 예외가 나오면 응답으로 바꾸는 것이다.

## 순서
1. 나머지 필터와 컨트롤러를 호출한다. 예외가 없으면 아무것도 하지 않는다.
2. 예외가 `AuthenticationException`이거나 사용자가 인증되지 않았으면 "인증 시작"을 한다. `SecurityContextHolder`를 비우고, 인증 성공 뒤 다시 보낼 수 있게 요청을 `RequestCache`에 저장하고, `AuthenticationEntryPoint`로 자격 증명을 요구한다(로그인 페이지로 보내거나 `WWW-Authenticate` 헤더를 보냄).
3. 그 밖의 `AccessDeniedException`이면 `AccessDeniedHandler`를 호출한다.

인증 여부를 먼저 보는 순서는 "아직 누구인지 모르는 사람"에게는 권한 없음보다 인증을 요구하는 편이 맞다는 판단으로 이해하면 된다.

## 주의
- 요청 저장이 필요 없는 API 서버라면 `NullRequestCache`로 저장을 끌 수 있다.
- 기본 응답에는 거부 이유가 없다. 401·403이 나면 스프링 시큐리티 로그를 먼저 본다.
- 예외를 던지는 필터는 `ExceptionTranslationFilter`보다 뒤에 있어야 이 처리를 받는다. 커스텀 필터 위치는 `addFilterBefore`·`addFilterAfter`로 정한다.

## body-senior

인증·인가 실패를 `ExceptionTranslationFilter` 한 곳에서 번역하는 설계 덕분에 `AuthorizationFilter`와 메서드 보안은 예외만 던지면 되고, 응답 형식은 EntryPoint와 Handler 두 지점에서만 정한다. 컨트롤러가 보안 실패를 알 필요가 없다는 것이 얻는 점이다.

포기하는 것은 범위다. 이 필터는 자기가 감싼 `doFilter` 호출 안에서 나온 예외만 다룬다. 기본 순서에서 이 필터보다 앞에 있는 필터가 던진 예외는 이 경로 밖에 있다. JWT 필터를 인증 필터 근처(앞쪽)에 두는 흔한 구성에서는, 토큰 오류 때 필터가 직접 응답을 쓸지 예외를 던질지 정해 두고 실제 응답을 테스트로 확인한다.

또 하나의 선택은 요청 저장이다. 기본 `HttpSessionRequestCache`는 인증 시작 때 원래 요청을 세션에 저장해 로그인 뒤 되돌려 준다. 화면 로그인에는 편하지만, 무상태 API에는 필요 없는 세션 사용이 될 수 있어 `NullRequestCache`로 바꾸는 선택지가 있다.

필터를 `@Component`로 등록하면 서블릿 컨테이너와 스프링 시큐리티가 한 번씩, 다른 순서로 호출할 수 있다. 이 경우 `FilterRegistrationBean`의 `setEnabled(false)`로 컨테이너 등록을 끈다.

## example

```java
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.savedrequest.NullRequestCache;

@Configuration
class SecurityConfig {

    // 인증 없음·인증 실패 → 401
    @Bean
    AuthenticationEntryPoint jsonEntryPoint() {
        return (request, response, ex) ->
                writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED");
    }

    // 인증은 됐지만 권한 없음 → 403
    @Bean
    AccessDeniedHandler jsonAccessDeniedHandler() {
        return (request, response, ex) ->
                writeError(response, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN");
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, AuthenticationEntryPoint entryPoint,
            AccessDeniedHandler deniedHandler) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .requestCache(cache -> cache.requestCache(new NullRequestCache())) // API: 요청 저장 안 함
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler));
        return http.build();
    }

    private static void writeError(HttpServletResponse response, int status, String code)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"code\":\"" + code + "\"}");
    }
}
```

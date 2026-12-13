---
name: 현재 사용자 꺼내기 (SecurityContext·@AuthenticationPrincipal)
category: security
difficulty: JUNIOR
reference: https://docs.spring.io/spring-security/reference/servlet/authentication/architecture.html
prereq: SecurityFilterChain
---

## summary

스프링 시큐리티는 인증된 사용자를 SecurityContextHolder 안의 Authentication에 담아 둔다. 컨트롤러는 @AuthenticationPrincipal로 그 principal을 파라미터로 바로 받는다.

## body

## 핵심
- `SecurityContextHolder` → `SecurityContext` → `Authentication` 순으로 들어 있다. `Authentication`에는 principal(누구인가), credentials(주로 비밀번호), authorities(권한)가 있다.
- 스프링 시큐리티는 `SecurityContextHolder`가 어떻게 채워졌는지 따지지 않는다. 값이 있으면 그것을 현재 인증된 사용자로 쓴다. 그래서 JWT 필터가 직접 넣어도 된다.
- 채울 때는 `SecurityContextHolder.createEmptyContext()`로 새 컨텍스트를 만들어 `setAuthentication` 후 `setContext`로 넣는다.
- Spring MVC에서는 `@AuthenticationPrincipal`로 현재 principal을, `@CurrentSecurityContext`로 `SecurityContext` 전체를 받는다.
- 기본 저장 방식은 `ThreadLocal`이라 같은 스레드의 메서드는 인자로 넘기지 않아도 꺼낼 수 있다.

## 주의
- `SecurityContextHolder.getContext().setAuthentication(auth)`처럼 이미 있는 컨텍스트를 고치는 코드를 볼 수 있다. 공식 문서는 여러 스레드 간 경쟁 상태를 피하려면 새 컨텍스트를 만들어 넣으라고 권한다.
- `@AuthenticationPrincipal` 파라미터 타입은 필터가 principal로 넣은 객체 타입과 맞춘다. 필터는 `AuthUser`를 넣었는데 컨트롤러는 `UserDetails`로 받으면 원하는 값을 받지 못한다.
- 요청 스레드에서 새로 만든 스레드는 기본 설정으로는 같은 컨텍스트를 보지 못한다. 필요하면 `MODE_INHERITABLETHREADLOCAL` 같은 저장 전략을 검토한다.

## summary-beginner

놀이공원 입구에서 받은 손목 밴드와 같아요. 로그인에 성공하면 스프링 시큐리티가 "이 사람은 누구"라는 밴드를 채워 주고, 컨트롤러는 @AuthenticationPrincipal로 그 밴드를 보고 사용자를 알아요.

## summary-junior

인증 필터가 SecurityContextHolder.setContext()로 Authentication을 넣으면, 컨트롤러는 @AuthenticationPrincipal로 principal을, @CurrentSecurityContext로 SecurityContext를 받는다.

## summary-senior

SecurityContextHolder는 ThreadLocal에 인증 정보를 두어 인자 전달 없이 어디서든 꺼내게 한다. 편한 대신 스레드 경계를 넘으면 정보가 따라가지 않아 저장 전략을 따로 정해야 한다.

## body-beginner

로그인한 사용자가 "내 정보 보기"를 누르면, 서버는 요청을 보낸 사람이 누구인지 알아야 해요. 스프링 시큐리티는 그 정보를 요청마다 정해진 보관함에 넣어 둬요.

놀이공원 손목 밴드를 떠올려 보세요. 입구(인증 필터)에서 표를 확인하면 밴드를 채워 주고, 안에 있는 놀이기구(컨트롤러)는 표를 다시 보지 않고 밴드만 봐요. 컨트롤러 메서드에 `@AuthenticationPrincipal`을 붙인 파라미터를 두면 그 밴드에 적힌 사용자를 바로 받아요.

## 용어
- **SecurityContextHolder**: 지금 요청의 인증 정보를 담아 두는 보관함이에요.
- **Authentication**: "누가, 어떤 권한으로" 들어왔는지 담은 객체예요.
- **principal**: Authentication 안에서 "누구인가"를 나타내는 값이에요. 프로젝트마다 직접 만든 사용자 객체를 넣기도 해요.
- **JWT**: 로그인한 사용자가 서버에서 받아 요청마다 보내는, 서명된 신분 확인용 문자열이에요.

## 언제 보게 되나
JWT로 로그인하는 API를 AI로 만들었다면, 토큰을 확인하는 필터와 `@AuthenticationPrincipal`을 쓰는 컨트롤러가 짝으로 나올 거예요. 필터가 넣은 것과 컨트롤러가 받는 것이 같은 종류인지 한번 확인해 보세요.

## body-junior

## 핵심
`Authentication`은 두 가지 역할을 한다. 로그인할 때는 사용자가 낸 자격 증명을 `AuthenticationManager`에 넘기는 입력이고, 인증 뒤에는 `SecurityContext`에서 꺼내는 현재 사용자다. 현재 사용자에서는 `getName()`, `getPrincipal()`, `getAuthorities()`를 쓴다.

## 순서
1. JWT 필터가 토큰을 검증하고 principal(예: `AuthUser`)과 권한으로 `Authentication`을 만든다.
2. `SecurityContextHolder.createEmptyContext()`로 새 `SecurityContext`를 만들고 `setAuthentication`으로 넣은 뒤 `SecurityContextHolder.setContext`로 등록한다.
3. 같은 요청 스레드에서 컨트롤러가 실행되면 `@AuthenticationPrincipal AuthUser user`로 principal을 받는다. 서비스에서는 `SecurityContextHolder.getContext().getAuthentication()`으로 꺼낼 수도 있다.
4. 요청 처리가 끝나면 `FilterChainProxy`가 컨텍스트를 비운다.

새 컨텍스트를 만들어 넣는 이유는 이미 있는 컨텍스트를 고치면 여러 스레드 사이에 경쟁 상태가 생길 수 있기 때문이다. 요청이 끝날 때 비우는 이유는 스레드가 다음 요청에 재사용될 때 이전 사용자가 남지 않게 하려는 것이다.

## 주의
- `AuthenticationManager`에 넘기는 입력용 `Authentication`은 `isAuthenticated()`가 `false`다. 필터에서 컨텍스트에 넣는 것은 인증된 상태로 만든 객체인지 확인한다.
- 서블릿 API만 필요하면 `HttpServletRequest#getRemoteUser`로 사용자 이름을 얻을 수도 있다.

## body-senior

`SecurityContextHolder`가 기본으로 `ThreadLocal`을 쓰는 이유는 인증 정보를 모든 메서드 시그니처에 넘기지 않게 하려는 것이다. 대가는 정보가 스레드에 묶인다는 점이다. 요청 스레드가 새 스레드를 만들어 일을 넘기면 기본 모드에서는 그 스레드가 같은 사용자를 보지 못한다. 문서에 있는 대안은 `MODE_INHERITABLETHREADLOCAL`(만든 스레드에 같은 신원을 물려줌)과 `MODE_GLOBAL`(JVM 전체가 하나를 공유, Swing 같은 독립 실행 앱용)이며, 시스템 속성이나 `SecurityContextHolder`의 정적 메서드로 바꾼다.

컨트롤러에서 꺼내는 방법도 고를 수 있다. `@AuthenticationPrincipal`은 principal만 받아 시그니처가 단순해진다. 권한까지 봐야 하면 `@CurrentSecurityContext`로 컨텍스트 전체를 받는다. 서비스 깊은 곳에서 `SecurityContextHolder`를 직접 부를 수도 있지만, 그러면 서비스가 스프링 시큐리티에 직접 기대게 될 수 있다.

위험은 두 가지다. 이미 있는 컨텍스트를 `getContext().setAuthentication`으로 고치면 스레드 간 경쟁 상태가 생길 수 있다. 또 `ProviderManager`는 기본으로 인증 결과에서 민감한 credentials를 지우므로, `UserDetails`를 캐시해 쓰는 무상태 앱에서는 캐시된 객체가 함께 지워지지 않게 복사하거나 `eraseCredentialsAfterAuthentication`을 조정한다.

## example

```java
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.filter.OncePerRequestFilter;

// 필터가 principal로 넣는 객체. 컨트롤러 파라미터 타입과 같아야 한다
record AuthUser(long id) {}

class JwtAuthFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        Long userId = verify(request.getHeader("Authorization"));
        if (userId != null) {
            Authentication auth = UsernamePasswordAuthenticationToken.authenticated(
                    new AuthUser(userId), null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
            SecurityContext context = SecurityContextHolder.createEmptyContext(); // 새로 만든다
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
        }
        chain.doFilter(request, response);
    }

    private Long verify(String header) {
        return header != null && header.startsWith("Bearer ") ? 1L : null; // 실제로는 서명·만료 검증
    }
}

@RestController
class MeController {
    @GetMapping("/api/users/me")
    long me(@AuthenticationPrincipal AuthUser user) {
        return user.id();
    }

    @GetMapping("/api/users/me/authorities")
    String authorities(@CurrentSecurityContext SecurityContext context) {
        return context.getAuthentication().getAuthorities().toString();
    }
}
```

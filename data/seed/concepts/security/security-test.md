---
name: 보안 테스트 (@WithMockUser)
category: security
difficulty: JUNIOR
reference: https://docs.spring.io/spring-security/reference/servlet/test/method.html
ncs: 2001020611_25v6, 2001040315_21v5, 2001020227_23v6
prereq: 스프링 부트 테스트 (@SpringBootTest·@WebMvcTest), SecurityFilterChain
---

## summary

@WithMockUser는 테스트 메서드가 실행되기 전에 가짜 로그인 사용자를 SecurityContext에 넣는다. 실제 회원이나 토큰 없이 권한별 동작(허용·거부)을 시험할 수 있다.

## body

## 핵심
- 기본 사용자는 username `user`, password `password`, 권한 `ROLE_USER`다. 사용자가 실제로 존재할 필요는 없다.
- `roles = {"USER", "ADMIN"}`은 `ROLE_` 접두사를 붙여 `ROLE_USER`·`ROLE_ADMIN`이 되고, `authorities = {"ADMIN"}`은 접두사 없이 그대로 들어간다.
- 클래스에 붙이면 모든 테스트가 그 사용자로 실행되고, 일부만 `@WithAnonymousUser`로 익명 사용자로 바꿀 수 있다.
- `@WithUserDetails`는 `UserDetailsService`에서 실제 사용자를 읽어 오고, `@WithSecurityContext`는 팩토리로 원하는 `SecurityContext`를 직접 만든다.

## 주의
- `@WithMockUser`의 principal은 스프링 시큐리티의 `User`다. 컨트롤러가 `@AuthenticationPrincipal AuthUser`처럼 직접 만든 타입을 받는다면 `@WithSecurityContext`로 같은 타입의 principal을 넣는다.
- `hasRole("ADMIN")` 규칙을 시험하면서 `authorities = "ADMIN"`을 주면 접두사가 없어 기대와 다르게 거부될 수 있다. 역할은 `roles`로 준다.
- 실행 중인 서버에 실제 HTTP 요청을 보내는 테스트에는 이 애너테이션이 적용되지 않는다. 그때는 요청 자체에 인증(예: Bearer 토큰)을 넣는다.
- CSRF 보호를 켠 설정이라면 MockMvc로 보내는 POST·PUT·DELETE 요청에 CSRF 토큰을 함께 넣는지 확인한다. 빠뜨리면 권한 문제가 아닌데도 거부되어 원인을 헷갈린다.

## summary-beginner

연극 리허설에서 배우에게 "오늘은 관리자 역할"이라는 이름표를 붙여 주는 것과 같아요. @WithMockUser는 진짜 로그인 없이 테스트 동안만 가짜 사용자로 행동하게 해요.

## summary-junior

@WithMockUser(username, roles, authorities)는 beforeTestMethod 시점에 UsernamePasswordAuthenticationToken을 SecurityContext에 넣는다. @WithAnonymousUser·@WithUserDetails·@WithSecurityContext로 사용자 종류를 바꾼다.

## summary-senior

테스트용 SecurityContext를 애너테이션으로 선언해 인증 절차와 권한 검증을 떼어 놓는다. 빠르고 읽기 쉬운 대신 실제 토큰 검증 경로는 건너뛰므로, 그 경로는 요청에 직접 인증을 넣는 테스트로 따로 확인한다.

## body-beginner

권한을 검사하는 API를 테스트하려면 "로그인한 상태"가 필요해요. 그런데 테스트마다 회원 가입, 로그인, 토큰 발급을 하면 테스트가 길어지고 느려져요.

연극 리허설을 떠올려 보세요. 진짜 왕이 무대에 설 필요는 없어요. 배우에게 "왕" 이름표만 붙이면 다른 배우들이 왕처럼 대해 줘요. `@WithMockUser`가 그 이름표예요. 테스트 메서드 위에 붙이면 그 테스트 동안만 가짜 사용자가 로그인한 것처럼 동작해요.

## 용어
- **SecurityContext**: 지금 로그인한 사용자 정보를 담아 두는 곳이에요.
- **역할(role)**: "일반 사용자", "관리자"처럼 사용자의 등급이에요. 스프링 시큐리티는 이름 앞에 `ROLE_`을 붙여 관리해요.
- **익명 사용자**: 로그인하지 않은 사용자예요. `@WithAnonymousUser`로 흉내 내요.

AI가 만든 보안 테스트에서 "관리자는 성공, 일반 사용자는 거부" 같은 짝을 보면 메서드마다 이 이름표가 다르게 붙어 있을 거예요. 이름표만 보고도 어떤 상황을 시험하는지 읽을 수 있어요.

## body-junior

## 핵심
`@WithMockUser`는 `UsernamePasswordAuthenticationToken`을 만들어 `SecurityContext`에 넣고, principal로 스프링 시큐리티의 `User`를 쓴다. `@WithMockUser("customUser")`로 이름만 바꾸거나 `roles`·`authorities`로 권한을 정한다.

## 순서
1. 테스트 메서드가 시작되기 전에 `WithSecurityContextTestExecutionListener`가 애너테이션을 읽어 `SecurityContextHolder`를 채운다.
2. 기본 시점은 `TestExecutionListener.beforeTestMethod`로, JUnit의 `@BeforeEach`보다 앞이다.
3. 테스트가 끝나면 컨텍스트를 비운다.

`@BeforeEach`에서 테스트 사용자를 DB에 만든 뒤 `@WithUserDetails`로 읽어야 한다면 순서가 맞지 않는다. 이때 `setupBefore = TestExecutionEvent.TEST_EXECUTION`을 주면 `@BeforeEach` 뒤, 테스트 메서드 직전에 컨텍스트를 만든다.

## 주의
- `@WithUserDetails`는 `@WithMockUser`와 달리 사용자가 실제로 있어야 한다.
- 같은 사용자 설정을 여러 클래스에서 쓰면 `@WithMockUser(value = "rob", roles = "ADMIN")`을 메타 애너테이션으로 묶는다.
- JUnit 5의 `@Nested`를 쓰면 바깥 클래스에 붙인 애너테이션이 안쪽 클래스에도 적용된다.

## body-senior

테스트 지원 애너테이션의 설계 의도는 "누가 요청했는가"를 테스트 선언으로 옮기는 것이다. 권한 규칙 검증이 로그인 절차나 토큰 발급과 분리되어 빠르고 읽기 쉬워진다. 포기하는 것은 진짜 인증 경로다. 애너테이션은 `SecurityContext`를 직접 채우므로 JWT 필터의 서명·만료 검증은 실행되지 않는다. 실행 중인 서버로 실제 HTTP 요청을 보내는 테스트에는 적용되지도 않는다.

고르는 기준은 principal이 무엇이어야 하느냐다. 권한만 보면 되면 `@WithMockUser`, 실제 `UserDetailsService`의 결과가 필요하면 `@WithUserDetails`(사용자 존재 필요, 빈 이름은 `userDetailsServiceBeanName`으로 지정), 직접 만든 principal 타입이 필요하면 `@WithSecurityContext`와 `WithSecurityContextFactory`다. 팩토리에는 `@Autowired` 같은 스프링 애너테이션을 쓸 수 있다.

위험은 테스트와 운영의 principal이 달라지는 것이다. 운영 필터는 `AuthUser`를 넣는데 테스트는 `User`를 넣으면, 권한 테스트는 통과해도 principal을 쓰는 코드는 검증되지 않는다. 그래서 커스텀 principal을 쓰는 프로젝트는 팩토리 기반 애너테이션을 하나 만들어 공유한다.

## example

```java
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.context.support.WithSecurityContext;
import org.springframework.security.test.context.support.WithSecurityContextFactory;
import org.springframework.test.web.servlet.MockMvc;

record AuthUser(long id) {} // 운영 필터가 넣는 principal과 같은 타입

@Retention(RetentionPolicy.RUNTIME)
@WithSecurityContext(factory = WithAuthUserFactory.class)
@interface WithAuthUser {
    long id() default 1L;
}

class WithAuthUserFactory implements WithSecurityContextFactory<WithAuthUser> {
    @Override
    public SecurityContext createSecurityContext(WithAuthUser annotation) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                new AuthUser(annotation.id()), null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        return context;
    }
}

@SpringBootTest
@AutoConfigureMockMvc
class ArticleSecurityTest {

    @Autowired MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "USER") // 권한 ROLE_USER, principal은 스프링 시큐리티 User
    void 일반_사용자는_관리자_API에서_403() throws Exception {
        mockMvc.perform(get("/api/admin/stats")).andExpect(status().isForbidden());
    }

    @Test
    @WithAuthUser(id = 7L)
    void 로그인한_사용자는_글을_쓴다() throws Exception {
        mockMvc.perform(post("/api/articles").with(csrf()) // CSRF를 켠 설정이면 필요
                        .contentType("application/json").content("{\"title\":\"t\"}"))
                .andExpect(status().isCreated());
    }
}
```

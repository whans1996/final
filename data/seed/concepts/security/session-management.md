---
name: 세션 관리와 STATELESS
category: security
difficulty: SENIOR
reference: https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html
prereq: 쿠키와 세션, SecurityFilterChain
---

## summary

스프링 시큐리티는 기본으로 인증 정보를 HTTP 세션에 저장해 다음 요청에서 다시 쓴다. JWT API는 SessionCreationPolicy.STATELESS로 세션을 만들지 않고 요청마다 토큰으로 다시 인증한다.

## body

## 핵심
- `sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))`를 쓰면 `SecurityContextRepository`가 `NullSecurityContextRepository`로 바뀌고, 요청을 세션에 저장하는 일도 막힌다.
- Spring Security 6부터 `SecurityContextHolderFilter`는 저장소에서 컨텍스트를 읽기만 한다. 요청 사이에 유지하려면 `SecurityContextRepository`로 명시적으로 저장해야 한다.
- 세션을 쓰는 앱은 동시 세션 제어(`maximumSessions(1)`)와 세션 고정 보호(`sessionFixation`)를 설정할 수 있다.
- `NEVER`로 두어도 인증 뒤 원래 요청으로 돌아가려고 요청을 세션에 저장하면서 세션이 생길 수 있다.

## 주의
- STATELESS로 바꿨다면 CSRF 설정도 함께 다시 본다. 다만 쿠키로 인증하는 경로가 남아 있다면 CSRF 보호를 끄지 않는다.
- 세션 고정 보호를 `none`으로 끄면 앱이 공격에 취약해진다. 권장되지 않는다.
- 사용자 정의 `UserDetails`로 동시 세션 제어를 쓰면 `equals()`와 `hashCode()`를 재정의한다.

## summary-beginner

세션은 서버가 "이 손님은 아까 로그인했어"라고 적어 두는 장부예요. STATELESS는 장부를 쓰지 않고, 손님이 올 때마다 신분증(JWT)을 다시 보여 주게 하는 방식이에요.

## summary-junior

SessionCreationPolicy.STATELESS는 HttpSession을 만들지 않게 하고 NullSecurityContextRepository를 써서 인증 정보를 요청 사이에 저장하지 않는다. 그래서 요청마다 필터가 토큰으로 다시 인증한다.

## summary-senior

STATELESS는 서버 저장 상태를 없애 요청마다 재인증하는 대신 세션에 기대던 기능(동시 세션 제어, 요청 저장 후 복귀)을 포기한다. 세션이 필요한 경로만 다른 체인으로 나누는 선택지가 있다.

## body-beginner

웹 서버는 기본적으로 요청 하나하나를 따로 받아요. 그래서 "방금 로그인한 사람"을 기억하려면 어딘가에 적어 둬야 해요. 스프링 시큐리티는 기본으로 그 기록을 세션이라는 서버 쪽 저장 공간에 둬요.

카페 단골 장부를 떠올려 보세요. 세션 방식은 사장님이 장부에 "3번 손님은 회원"이라고 적어 두고 다음에 알아보는 방식이에요. STATELESS 방식은 장부를 아예 쓰지 않아요. 손님은 올 때마다 회원 카드(JWT)를 보여 주고, 사장님은 카드가 진짜인지 매번 확인해요.

## 용어
- **세션(HttpSession)**: 서버가 사용자별로 정보를 잠깐 보관하는 공간이에요.
- **JWT**: 서버가 서명해 발급하는 로그인 증명 토큰이에요. 요청마다 함께 보내 "나는 로그인한 누구"임을 보여 줘요.
- **STATELESS**: 서버가 요청 사이에 인증 상태를 보관하지 않는다는 뜻이에요.
- **세션 고정 공격**: 공격자가 미리 정한 세션 번호를 피해자가 로그인할 때 그대로 쓰게 만드는 공격이에요.

JWT로 로그인하는 API의 보안 설정에 `SessionCreationPolicy.STATELESS`가 있다면, 이 한 줄이 "장부를 쓰지 않는다"는 뜻이라는 것만 알아도 설정이 훨씬 읽기 쉬워져요.

## body-junior

## 핵심
기본 설정에서 스프링 시큐리티는 인증된 `SecurityContext`를 HTTP 세션에 저장한다. `SessionCreationPolicy.STATELESS`를 주면 세션을 만들지 않는다. 내부적으로는 `NullSecurityContextRepository`를 써서 컨텍스트를 저장하지 않고, 요청을 세션에 저장하는 일도 막는다.

## 순서
1. 요청이 오면 `SecurityContextHolderFilter`가 `SecurityContextRepository`에서 컨텍스트를 읽어 `SecurityContextHolder`에 채운다. STATELESS라면 읽어 올 것이 없다.
2. JWT 필터가 토큰을 검증해 `SecurityContextHolder`에 인증을 넣는다.
3. 요청이 끝나도 저장소가 `NullSecurityContextRepository`라 남는 것이 없다. 다음 요청은 1번부터 다시 한다.

요청마다 다시 인증하는 이유는 HTTP Basic처럼 매 요청 자격 증명을 보내는 방식에는 저장할 상태가 필요 없기 때문이다. Bearer 토큰 인증도 같은 성격이다.

## 주의
- Spring Security 6부터는 컨텍스트를 자동으로 저장하지 않는다. 세션 로그인을 직접 구현하면 `SecurityContextRepository`로 명시적으로 저장해야 다음 요청에서 로그인이 유지된다.
- `NEVER`는 "세션을 새로 만들지 않는다"에 가깝지만, 요청 저장 때문에 세션이 생기는 경우가 있다. 세션을 완전히 없애려면 STATELESS를 쓴다.
- 로그아웃 때 세션 쿠키를 지우려면 `Clear-Site-Data` 헤더를 쓰는 `HeaderWriterLogoutHandler`나 `deleteCookies("JSESSIONID")`를 쓴다. 후자는 컨테이너마다 동작을 확인한다.

## body-senior

STATELESS의 설계 의도는 인증 상태를 서버에 두지 않는 것이다. 얻는 것은 세션 저장소 없이 요청마다 독립적으로 인증하는 단순함이고, 포기하는 것은 세션에 기대는 기능들이다. 동시 세션 제어(`maximumSessions`, `maxSessionsPreventsLogin`)는 세션 레지스트리와 `HttpSessionEventPublisher`를 전제로 하고, 인증 뒤 원래 요청으로 돌려보내는 요청 저장도 세션을 쓴다.

다른 선택지는 문서 안에 있다. 첫째, Bearer 토큰처럼 무상태 인증을 쓰면서도 `HttpSessionSecurityContextRepository`를 지정해 인증 결과를 세션에 저장할 수 있다. 둘째, 체인을 나눠 API는 STATELESS로, 관리자 화면처럼 세션 로그인이 필요한 경로는 세션 정책과 동시 세션 제어를 두는 구성이다. 기준은 "서버가 로그인 상태를 기억해야 하는 기능이 그 경로에 있는가"다.

실제 위험도 있다. 세션 고정 보호를 `none`으로 끄면 취약해지므로 기본값(Servlet 3.1 이상은 `changeSessionId`)을 유지한다. `invalidSessionUrl`은 로그아웃 뒤 브라우저를 닫지 않고 다시 로그인할 때 세션 쿠키가 남아 있으면 잘못 오류를 보고할 수 있어, 로그아웃 때 쿠키를 지우게 설정한다. Spring Security 5에서 올렸다면 `requireExplicitSave`는 이전 동작을 잠시 유지하는 마이그레이션용 설정임을 기억한다.

## example

```java
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
class SessionConfig {

    // JWT API: 세션을 만들지 않고, 요청마다 토큰으로 다시 인증한다
    @Bean
    @Order(1)
    SecurityFilterChain apiChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**")
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 세션 쿠키로 인증하지 않는 경로이므로 CSRF 정책도 함께 다시 정한다
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated());
        return http.build();
    }

    // 관리자 화면: 세션 로그인. 세션 고정 보호 유지, 동시 로그인 1개, 두 번째 로그인 거부
    @Bean
    @Order(2)
    SecurityFilterChain adminChain(HttpSecurity http) throws Exception {
        http.sessionManagement(s -> s
                        .sessionFixation(fixation -> fixation.changeSessionId())
                        .maximumSessions(1)
                        .maxSessionsPreventsLogin(true))
                .formLogin(Customizer.withDefaults())
                .logout(logout -> logout.deleteCookies("JSESSIONID"))
                .authorizeHttpRequests(auth -> auth.anyRequest().hasRole("ADMIN"));
        return http.build();
    }

    // 동시 세션 제어가 세션 종료를 알 수 있게 등록한다
    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }
}
```

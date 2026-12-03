---
name: 보안 응답 헤더 (HSTS·X-Frame-Options·CSP)
category: security
difficulty: JUNIOR
reference: https://docs.spring.io/spring-security/reference/servlet/exploits/headers.html
ncs: 2001020611_25v6, 2001020613_25v6
---

## summary

Spring Security는 보안 응답 헤더의 기본 묶음(`default set of Security HTTP Response Headers`)을 제공해(`provides`) 안전한 기본값(`secure defaults`)을 준다. CSP처럼 기본으로 붙지 않는 헤더는 `headers()` 설정으로 직접 선언한다.

## body

## 핵심
- 기본으로 포함되는(`includes ... by default`) 헤더에는 캐시 제어(`Cache Control`), `Content-Type` 옵션, HSTS(`Strict Transport Security`), `X-Frame-Options`, `X-XSS-Protection`이 있다.
- 헤더는 `http.headers(headers -> ...)` 안에서 `cacheControl`·`frameOptions`·`httpStrictTransportSecurity`·`contentSecurityPolicy` 같은 헤더별 메서드로 바꾼다.
- CSP(`Content Security Policy`)는 애플리케이션 맥락(`context of the application`)을 모르면 적절한 기본값(`reasonable default`)을 알 수 없어서 기본으로 추가되지 않는다(`does not add`). `policyDirectives(...)`로 정책을 선언한다.
- Referrer Policy, Permissions Policy, Clear-Site-Data 헤더도 기본으로 붙지 않으며 설정으로 켠다.

## 주의
- 각 헤더는 모범 사례지만 모든 클라이언트가 이 헤더를 쓰지는 않는다. 문서는 추가 테스트를 권한다.
- CSS·JavaScript·이미지를 캐시하고 싶다면 캐시 제어 전체를 끄기보다 그 응답에서 `HttpServletResponse.setHeader`로 Spring Security가 넣은 헤더를 덮어쓰는 편이 범위가 좁다.
- `headers.disable()`을 부르면 HTTP 보안 응답 헤더 전체(`all of the HTTP Security response headers`)가 꺼진다. 한 헤더만 바꾸려면 그 헤더의 메서드만 설정하기를 권한다.

## summary-beginner

서버가 응답에 "이 페이지는 이렇게 다뤄 주세요"라는 안내문을 붙여 브라우저에게 보내는 거예요. Spring Security는 이런 안내문 몇 가지를 처음부터 붙여 줘요.

## summary-junior

Spring Security는 기본 보안 헤더 묶음을 응답에 넣고, `http.headers()`의 `frameOptions`·`httpStrictTransportSecurity`·`contentSecurityPolicy` 등으로 헤더마다 값을 바꾸거나 `defaultsDisabled()`로 기본 묶음을 끈다.

## summary-senior

안전한 기본 헤더를 먼저 켜 두고 헤더별로 조정하게 해, 설정하지 않아도 기본 보호를 얻게 했다. 대신 CSP처럼 애플리케이션마다 정답이 다른 헤더는 개발자가 직접 정책을 정해야 하고, 헤더를 따르지 않는 클라이언트에는 효과가 없다.

## body-beginner

택배 상자에 "취급 주의", "위로 쌓지 마세요" 스티커가 붙어 있으면 배송 기사가 그대로 지켜 주죠. 보안 응답 헤더는 서버가 응답에 붙이는 이런 스티커예요. 브라우저가 스티커를 읽고 "이 페이지는 다른 사이트 안에 끼워 넣지 말자", "이 사이트는 HTTPS로만 접속하자"처럼 행동해요. Spring Security를 쓰면 이런 스티커 몇 장이 처음부터 붙어요.

## 용어
- **응답 헤더**: 서버가 응답 본문과 함께 보내는 `이름: 값` 형태의 추가 정보예요.
- **캐시**: 브라우저가 받은 응답을 저장해 두었다가 다시 쓰는 것이에요.
- **HSTS**: 이 사이트에는 HTTPS로만 접속하라고 브라우저에 알리는 헤더예요.
- **X-Frame-Options**: 우리 페이지를 다른 페이지의 프레임 안에 넣어 보여 줘도 되는지 알리는 헤더예요.
- **CSP**: 어느 출처의 스크립트를 실행해도 되는지 같은 규칙을 적어 보내는 헤더예요.

## 언제 보게 되나
AI가 만든 `SecurityConfig`에서 `.headers(...)`로 시작하는 설정을 보면 이 헤더들을 바꾸는 코드예요. `.headers(headers -> headers.disable())`가 있다면 기본 스티커가 모두 떨어진 상태라 이유를 확인해 보세요.

## body-junior

## 핵심
- `frameOptions(frame -> frame.sameOrigin())`는 기본 X-Frame-Options 대신 `SAMEORIGIN` 값을 보낸다.
- `httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).preload(true).maxAgeInSeconds(31536000))`로 HSTS 값을 명시할 수 있다.
- `contentSecurityPolicy(csp -> csp.policyDirectives("...").reportOnly())`처럼 `reportOnly()`를 붙이면 CSP를 report-only 헤더로 보낸다.
- 지원하지 않는 헤더는 `addHeaderWriter(new StaticHeadersWriter("X-Custom-Security-Header", "header-value"))`로 더한다.

## 순서
1. 아무것도 설정하지 않으면 기본 묶음(`default set`)의 보안 헤더가 붙는다.
2. 기본값을 유지하면서(`you want the defaults`) 특정 헤더만 바꿀 수 있다(`customize specific headers`).
3. `defaultsDisabled()`를 부르면 기본 묶음이 빠지고, 뒤에 명시한 헤더(예: `cacheControl`)만 붙는다.
4. `headers.disable()`을 부르면 HTTP 보안 응답 헤더를 모두 끈다(`disable all`).

문서의 첫 설정 예도 기본값은 두고 `X-Frame-Options`만 `SAMEORIGIN`으로 지정한다(`specify SAMEORIGIN for X-Frame-Options`). 기본 보호를 잃지 않고 필요한 헤더만 고치게 하려는 구성이다.

## 주의
- 로그아웃 때 캐시·쿠키를 지우게 하려면 `logout`에 `new HeaderWriterLogoutHandler(new ClearSiteDataHeaderWriter(CACHE, COOKIES))`를 더한다. `headers()`가 아니라 `logout()` 쪽 설정이다.
- Referrer Policy는 `referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.SAME_ORIGIN))`로 켠다.

## body-senior

## 설계 의도
Spring Security는 보안 헤더를 "켜진 상태"로 시작하고, 흔한 헤더는 전용 메서드로, 나머지는 헤더 작성기(`HeaderWriter`)를 꽂는 훅으로 열어 두었다. 설정하지 않아도 기본 보호가 생기는 대신, 기본 묶음에 무엇이 들어 있는지 알고 있어야 바꿀 때 실수를 줄인다.

## 다른 선택지
- CSP는 바로 강제하는 대신 `reportOnly()`로 위반만 보고받다가 정책이 안정되면 강제로 바꿀 수 있다. 정책 선언은 애플리케이션 작성자의 몫이다.
- Spring Web MVC를 쓰면 특정 응답 캐시는 보통(`typically`) MVC 설정 안에서 다루며, 방법은 Spring 레퍼런스의 정적 리소스(`Static Resources`) 부분에 있다. 필요하면(`If necessary`) `cacheControl(cache -> cache.disable())`로 캐시 제어 헤더 자체를 끌 수도 있지만, 응답 단위로 덮어쓰는 방법을 먼저 검토하기를 권한다.
- 특정 경로에만 헤더를 다르게 쓰려면 `DelegatingRequestMatcherHeaderWriter`로 요청 매처와 헤더 작성기를 묶는다. 문서는 `/login`에만 X-Frame-Options를 쓰는 예를 든다.

## 위험
- HTTP Public Key Pinning은 서블릿 지원이 남아 있지만 더는 권장되지 않는다.
- 헤더는 브라우저가 따를 때만 효과가 있으므로, 헤더만으로 보호가 끝났다고 보기보다 실제 클라이언트로 확인하기를 권한다.

## example

```java
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.header.writers.StaticHeadersWriter;

@Configuration
@EnableWebSecurity
class HeaderConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.headers(headers -> headers
                // 기본 헤더는 그대로 두고, 아래 헤더만 바꾸거나 더한다
                .frameOptions(frame -> frame.sameOrigin())
                .httpStrictTransportSecurity(hsts -> hsts
                        .includeSubDomains(true)
                        .maxAgeInSeconds(31536000))
                // CSP는 기본으로 붙지 않는다. 먼저 report-only로 보내 위반만 확인한다
                .contentSecurityPolicy(csp -> csp
                        .policyDirectives("script-src 'self'; object-src 'none'")
                        .reportOnly())
                .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.SAME_ORIGIN))
                .addHeaderWriter(new StaticHeadersWriter("X-Custom-Security-Header", "header-value")));
        return http.build();
    }
}
```

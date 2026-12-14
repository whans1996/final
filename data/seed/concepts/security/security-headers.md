---
name: 보안 응답 헤더 (HSTS·X-Frame-Options·CSP)
category: security
difficulty: JUNIOR
reference: https://docs.spring.io/spring-security/reference/servlet/exploits/headers.html
ncs: 2001020611_25v6, 2001020613_25v6
prereq: HTTPS와 TLS 핸드셰이크, XSS (교차 사이트 스크립팅) 방어
---

## summary

보안 응답 헤더는 서버가 브라우저에게 "이 응답은 이렇게만 다뤄라"라고 지시하는 줄이다. Spring Security는 캐시 금지·형식 추측 금지·HTTPS 고정·프레임 금지 헤더를 기본으로 붙이고, CSP처럼 사이트마다 답이 다른 헤더는 `headers()` 설정에서 직접 켜게 한다.

## body

## 핵심
아무것도 설정하지 않아도 붙는 헤더와, 각각이 막는 일은 다음과 같다.
- `Cache-Control`·`Pragma`·`Expires`: 로그인한 회원의 응답이 공용 PC 브라우저나 중간 캐시에 남지 않게 한다.
- `X-Content-Type-Options: nosniff`: 브라우저가 내용을 보고 형식을 짐작하지 못하게 한다. 텍스트로 올린 파일이 스크립트로 실행되는 일을 막는다.
- `Strict-Transport-Security`(HSTS): 정해진 기간 동안 이 사이트에는 HTTPS로만 접속하게 한다. HTTPS 요청의 응답에만 붙는다.
- `X-Frame-Options: DENY`: 다른 사이트가 우리 화면을 `iframe`에 넣고 투명하게 덮어 클릭을 훔치는 공격(클릭재킹)을 막는다.
- `X-XSS-Protection: 0`: 오래된 브라우저의 XSS 필터를 끄라고 알린다. 그 필터 자체가 악용된 사례가 있어서다.

CSP, `Referrer-Policy`, `Permissions-Policy`, `Clear-Site-Data`는 기본으로 붙지 않는다. 필요하면 `http.headers(headers -> ...)` 안에서 헤더별 메서드로 켠다.

## 주의
- `headers.disable()`은 위의 기본 헤더를 모두 없앤다. 헤더 하나만 바꾸려면 그 헤더의 메서드만 설정한다.
- `defaultsDisabled()` 뒤에는 직접 적은 헤더만 남는다.
- 헤더는 브라우저가 읽고 따를 때만 효과가 있다. `curl`이나 서버끼리의 호출에는 아무 보호도 주지 않는다.

## summary-beginner

서버가 응답과 함께 "이 화면은 다른 사이트 안에 넣지 마", "앞으로는 안전한 주소로만 와" 같은 안내를 붙여 보내는 거예요. Spring Security를 쓰면 이런 안내 몇 가지가 처음부터 붙어 있어요.

## summary-junior

기본 묶음(캐시 금지, `nosniff`, HTTPS에서만 붙는 HSTS, `X-Frame-Options: DENY`, `X-XSS-Protection: 0`)은 그대로 두고, `http.headers()`의 헤더별 메서드로 필요한 것만 바꾸거나 CSP·`Referrer-Policy` 같은 헤더를 더한다.

## summary-senior

보안 헤더를 켜진 상태로 시작하고 헤더 단위로 조정하게 해서, 설정을 잊어도 기본 보호가 남는다. 대신 CSP처럼 사이트 구조에 따라 정답이 다른 헤더는 개발자가 정책을 설계해야 하고, 헤더를 따르지 않는 클라이언트에는 효과가 없다.

## body-beginner

약국에서 받은 약 봉투에는 "식후 30분", "냉장 보관" 같은 안내가 적혀 있죠. 약사가 적어 주고, 환자는 그 안내를 보고 약을 다뤄요. 보안 응답 헤더는 서버(약사)가 응답에 적어 보내는 이런 안내이고, 브라우저(환자)가 그대로 따라요.

예를 들어 "이 화면을 다른 사이트 안에 넣어 보여 주지 마"라는 안내가 있으면, 나쁜 사이트가 왜이코드 화면을 몰래 자기 페이지에 끼워 넣어 클릭을 유도할 수 없어요. "앞으로 1년간 이 사이트는 HTTPS로만 접속해"라는 안내가 있으면, 사용자가 주소를 `http://`로 쳐도 브라우저가 알아서 안전한 주소로 바꿔요.

## 용어
- **응답 헤더**: 서버가 응답 내용과 함께 보내는 `이름: 값` 모양의 추가 정보예요.
- **HSTS**: 이 사이트에는 HTTPS로만 접속하라고 브라우저에 알리는 헤더예요.
- **클릭재킹**: 진짜 사이트를 투명하게 겹쳐 놓고 사용자가 모르게 버튼을 누르게 하는 속임수예요.
- **CSP**: 어느 곳에서 온 스크립트·이미지만 써도 되는지 정해 주는 헤더예요.
- **캐시**: 브라우저가 받은 응답을 저장해 두었다가 다시 쓰는 것이에요.

## 직접 확인하기
브라우저 개발자 도구의 Network 탭에서 왜이코드 API 요청 하나를 눌러 응답 헤더를 보세요. `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff` 같은 줄이 보이면 Spring Security의 기본 안내가 붙어 있는 거예요.

## body-junior

## 순서
기본 헤더가 어떻게 붙는지 직접 보는 방법이다.
1. 백엔드를 로컬에서 띄우고 `curl -I http://localhost:8080/api/concepts`로 응답 헤더만 본다.
2. `Cache-Control`, `X-Content-Type-Options`, `X-Frame-Options`, `X-XSS-Protection`이 보인다. `Strict-Transport-Security`는 보이지 않는다. HTTP 요청이기 때문이다.
3. HTTPS로 배포한 서버에 같은 요청을 보내면 HSTS 줄이 함께 보인다.

## 바꾸는 방법
상황별로 `http.headers(headers -> ...)` 안에서 고칠 곳이 다르다.
- **처음 CSP를 붙일 때**: 바로 막으면 화면이 깨질 수 있으므로 `contentSecurityPolicy(csp -> csp.policyDirectives("...").reportOnly())`로 `Content-Security-Policy-Report-Only`부터 보내고, 콘솔에 뜨는 위반을 정리한 뒤 `reportOnly()`를 뺀다.
- **운영 도메인을 HTTPS로 옮긴 뒤**: `httpStrictTransportSecurity(hsts -> hsts.maxAgeInSeconds(...).includeSubDomains(true))`로 기간과 하위 도메인 범위를 정한다. 기간은 짧게 시작해 늘린다.
- **같은 사이트의 다른 화면이 API 응답을 `iframe`에 띄워야 할 때**: `frameOptions(frame -> frame.sameOrigin())`로 `DENY`를 `SAMEORIGIN`으로 낮춘다.
- **전용 메서드가 없는 헤더**: `addHeaderWriter(new StaticHeadersWriter("헤더이름", "값"))`로 고정 값을 더한다.

## 주의
- 로그아웃 때 브라우저 캐시·쿠키를 비우는 `Clear-Site-Data`는 Spring Security의 `logout()`에 `HeaderWriterLogoutHandler`를 더하는 방식으로 붙는다. 왜이코드처럼 `logout()`을 끄고 로그아웃 API를 직접 만든 구조에서는 이 핸들러가 돌지 않으므로, 필요하면 로그아웃 응답에 헤더를 직접 넣는다.
- 기본 `Cache-Control: no-cache, no-store, ...` 때문에 이미지·스크립트까지 매번 새로 받는다고 `cacheControl`을 통째로 끄면, 로그인한 회원의 API 응답도 캐시에 남는다. 캐시해도 되는 응답에만 컨트롤러나 리소스 설정에서 `Cache-Control`을 직접 적는다. 응답에 이미 적힌 `Cache-Control`이 있으면 Spring Security는 기본값으로 덮지 않는다.

## body-senior

## 설계 의도
Spring Security는 보안 헤더를 켠 채로 시작하고, 자주 쓰는 헤더는 전용 메서드로, 나머지는 `HeaderWriter`를 끼우는 확장점으로 열어 두었다. 설정을 하나도 하지 않은 앱도 기본 보호를 얻는다. CSP가 기본 묶음에 없는 이유는 반대다. 어떤 스크립트·이미지 출처를 허용할지는 앱마다 달라서 라이브러리가 안전한 기본값을 고를 수 없다.

## 다른 선택지
- **HTML을 주는 곳에 둔다**: CSP와 프레임 제한은 브라우저가 문서(HTML)를 열 때 적용된다. 화면은 프론트 서버가, 데이터는 API가 주는 구조라면 실제로 효과가 나는 곳은 HTML을 내려주는 쪽(웹 서버 설정)이다. API의 JSON 응답에는 기본 헤더로 충분한 경우가 많다.
- **`<meta>` 태그로 CSP 넣기**: SPA의 `index.html`에 `<meta http-equiv="Content-Security-Policy">`로 넣을 수 있지만, 이 방식에서는 `frame-ancestors`·`report-uri`·`sandbox` 지시어가 무시되고 보고 전용 모드도 쓸 수 없다. 프레임 제한과 위반 보고가 필요하면 응답 헤더로 보낸다.
- **`frame-ancestors`**: CSP의 `frame-ancestors`는 허용할 출처를 여러 개 적을 수 있어 `X-Frame-Options`보다 세밀하다. 강제 모드 CSP에 이 지시어가 있으면 브라우저는 `X-Frame-Options`를 보지 않는다. 보고 전용 CSP에만 있으면 `X-Frame-Options`가 그대로 적용된다.
- **경로별 헤더**: Swagger UI(`/swagger-ui/**`)처럼 HTML을 내려주는 일부 경로에만 다른 정책을 주고 싶다면, `DelegatingRequestMatcherHeaderWriter`로 "이 경로면 이 헤더"를 묶어 `addHeaderWriter`에 넣는다.

## 위험
- HSTS에 `preload`를 켜고 브라우저 목록에 등록하면 되돌리기가 어렵고, `includeSubDomains`는 아직 HTTPS가 아닌 하위 도메인을 접속 불가로 만든다.
- 공개 키 고정(HPKP)은 키를 잘못 고정하면 사이트가 오래 열리지 않는 위험 때문에 주요 브라우저가 지원을 없앴다. Spring Security 7에도 `httpPublicKeyPinning`이 남아 있지만 폐기 예정 표시가 붙어 있고, 보내도 효과가 없다.
- 리버스 프록시(nginx 등)와 애플리케이션이 같은 헤더를 각각 붙이면 응답에 두 줄이 나간다. CSP가 두 개면 브라우저는 둘 다 적용해 양쪽이 모두 허용하는 것만 통과시키고, `X-Frame-Options`가 `DENY`와 `SAMEORIGIN`처럼 서로 다르면 프레임을 아예 막는다. 한쪽에서 완화한 설정이 효과가 없어지므로 헤더를 붙이는 곳을 한 군데로 정한다.

## example

```java
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

@Configuration
class ApiHeaderConfig {

    @Bean
    SecurityFilterChain apiChain(HttpSecurity http) throws Exception {
        http.headers(headers -> headers
                // 기본 묶음(캐시 금지·nosniff·HSTS·X-Frame-Options DENY)은 건드리지 않는다
                // CSP: 보고 전용이라 막지 않고 위반을 브라우저 콘솔에 알리기만 한다 (보고 주소를 적으면 서버로도 받는다)
                .contentSecurityPolicy(csp -> csp
                        .policyDirectives("default-src 'self'; img-src 'self' data:; frame-ancestors 'none'")
                        .reportOnly())
                // 다른 사이트로 나가는 요청에는 출처(도메인)만 알린다
                .referrerPolicy(referrer -> referrer
                        .policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                // 쓰지 않는 브라우저 기능은 끈다
                .permissionsPolicyHeader(permissions -> permissions
                        .policy("camera=(), microphone=(), geolocation=()")));
        return http.build();
    }
}
```

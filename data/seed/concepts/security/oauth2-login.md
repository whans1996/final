---
name: OAuth2 소셜 로그인
category: security
difficulty: SENIOR
reference: https://docs.spring.io/spring-security/reference/servlet/oauth2/login/core.html
prereq: 인증과 인가, SecurityFilterChain
---

## summary

OAuth 2.0 로그인은 "이 사람이 누구인가"를 구글·깃허브 같은 제공자가 확인하게 하고, 우리 서버는 제공자가 돌려준 인가 코드로 토큰과 사용자 정보를 받아 우리 회원과 연결하는 방식이다. 우리 DB에 그 사용자의 비밀번호를 둘 필요가 없다.

## body

## 핵심
- 한 번의 로그인은 다섯 걸음이다. ① 서버가 브라우저를 제공자의 인가 주소로 보낸다 ② 사용자가 제공자에서 로그인하고 동의한다 ③ 제공자가 인가 코드를 붙여 우리 redirect URI로 돌려보낸다 ④ 서버가 코드를 토큰으로 바꾸고 그 토큰으로 사용자 정보를 받는다 ⑤ 받은 정보를 우리 회원과 연결한다.
- 스프링 시큐리티에서는 `oauth2Login()`이 ①·③·④를 맡는 필터를 건다. 제공자 하나의 설정은 `ClientRegistration` 하나에 담기고, 스프링 부트에서는 `spring.security.oauth2.client.registration.<id>` 속성으로 만든다.
- 구글·깃허브·페이스북·X는 인가·토큰·사용자 정보 주소가 `CommonOAuth2Provider`에 이미 들어 있어 client-id와 client-secret만 적으면 된다. Okta도 이 목록에 있지만 회사마다 주소가 달라 주소는 직접 적는다. 카카오·네이버처럼 목록에 없는 곳도 `provider.<id>` 아래에 주소들을 직접 적는다.
- 왜이코드는 지금 이메일·비밀번호로 로그인하고, Access JWT는 메모리에, Refresh 토큰은 `HttpOnly` 쿠키에 둔다. 소셜 로그인을 붙인다면 ⑤ 뒤에 이 두 토큰을 똑같이 발급하는 연결 고리를 직접 만들어야 한다.

## 주의
- client-secret은 우리 서버만 아는 값이다. 환경변수로 넣고 저장소·프론트 코드에는 두지 않는다.
- 서버가 인가 요청에 담아 보내는 redirect URI가 제공자 콘솔에 등록한 주소와 맞지 않으면 제공자가 돌려보내기를 거부한다. 구글처럼 완전히 같아야 받아 주는 곳이 많으니 스킴·포트·경로까지 맞춘다.
- 로그인 뒤 우리 토큰을 `?token=...` 같은 URL 쿼리로 프론트에 넘기면 브라우저 기록·서버 로그에 남는다. 쿠키로 넘기고 프론트가 API로 받아 가게 한다.
- 이메일이 같다는 이유만으로 기존 왜이코드 계정에 자동으로 붙이지 않는다. 제공자가 그 이메일을 확인했는지 보고, 가능하면 사용자가 직접 연결하게 한다.

## summary-beginner

우리 서비스가 회원을 직접 확인하지 않고, 구글 같은 큰 서비스가 "이 사람 맞아요"라고 확인해 준 결과를 믿고 들여보내는 방식이에요. 사용자는 새 비밀번호를 만들지 않고 쓰던 계정으로 바로 들어올 수 있어요.

## summary-junior

`spring.security.oauth2.client.registration.<id>`에 client-id·client-secret을 적으면 부트가 `ClientRegistration`을 만든다. `oauth2Login()`을 켜면 `/oauth2/authorization/<id>`로 로그인을 시작하고, 제공자가 `/login/oauth2/code/<id>`로 돌려보낸 요청을 처리한다.

## summary-senior

사용자 인증을 제공자에게 넘기는 대신, 우리는 redirect URI·제공자 주소·식별자 속성을 정확히 맞추고, 제공자 계정을 우리 회원과 우리 토큰 체계에 잇는 부분을 책임진다. 스프링은 흔한 제공자의 기본값과 자동 구성으로 앞부분의 부담을 줄여 준다.

## body-beginner

공연장 입장을 떠올려 보세요. 공연장 직원이 관객의 신분증을 하나하나 검사하지 않고, 예매 사이트에서 본인 확인을 마친 관객에게 입장 팔찌를 채워 줘요. 공연장이 우리 서비스, 예매 사이트가 구글이나 깃허브, 팔찌가 우리 서비스의 로그인 토큰이에요.

왜이코드는 지금 이메일과 비밀번호로 가입하고 로그인해요. 여기에 "깃허브로 계속하기" 버튼을 붙인다면 이 방식을 쓰게 돼요. 사용자는 비밀번호를 하나 더 외우지 않아도 되고, 우리 서버는 그 사람의 깃허브 비밀번호를 볼 일이 없어요.

## 용어
- **제공자**: 사용자를 대신 확인해 주는 외부 서비스예요. 구글, 깃허브, 카카오 같은 곳이에요.
- **Client ID·Client Secret**: 제공자 개발자 콘솔에 우리 앱을 등록하면 받는 아이디와 비밀 값이에요. 비밀 값은 서버만 알고 있어야 해요.
- **Redirect URI**: 사용자가 제공자에서 로그인을 마친 뒤 돌아올 우리 서비스 주소예요.
- **동의 화면**: "이 앱이 내 이메일을 봐도 될까요?"라고 제공자가 사용자에게 묻는 화면이에요.
- **인가 코드**: 제공자가 돌려보낼 때 붙여 주는 한 번 쓰는 쪽지예요. 서버가 이것을 토큰으로 바꿔요.

설정 파일에 `oauth2.client.registration`이 보이면, 제공자 콘솔에 적은 주소·값과 서버 설정이 같은지부터 확인해 보세요.

## body-junior

## 설정 읽는 법
- `registration.<id>` 아래는 "우리 앱이 그 제공자에게 누구인가"다. client-id, client-secret, scope, redirect-uri가 여기 온다.
- `provider.<id>` 아래는 "그 제공자의 주소는 어디인가"다. `authorization-uri`, `token-uri`, `user-info-uri`, `user-name-attribute`, `jwk-set-uri`가 여기 온다.
- `<id>`가 `github`처럼 `CommonOAuth2Provider` 이름과 같으면(대소문자 무관) provider 절이 없어도 된다. 깃허브 OAuth 앱을 개발용·운영용으로 따로 만들어 등록 이름을 `github-dev`·`github-prod`로 나눴다면 이름으로는 기본값을 찾지 못하므로, 각 등록에 `provider: github`를 적는다.

## 순서
로컬에서 깃허브 로그인을 확인하는 흐름이다.
1. 깃허브 개발자 설정에서 OAuth 앱을 만들고, 돌아올 주소로 `http://localhost:8080/login/oauth2/code/github`을 적는다. 기본 템플릿 `{baseUrl}/login/oauth2/code/{registrationId}`를 채운 값이다.
2. 받은 값을 환경변수로 넣고 `application.yml`에서 `${...}`로 읽는다.
3. 브라우저에서 `/oauth2/authorization/github`로 가면 깃허브 로그인 화면으로 넘어간다.
4. 동의 후 1번 주소로 돌아오면 필터가 코드를 토큰으로 바꾸고 사용자 정보를 받아 로그인 성공 처리로 넘긴다.

1번에 등록한 주소와 서버가 3번에서 깃허브에 알려 주는 주소가 다르면, 깃허브는 로그인 대신 redirect URI 오류를 보여 준다.

## 주의
- 서버가 프록시나 로드 밸런서 뒤에 있으면 `{baseUrl}`이 내부 주소로 채워질 수 있다. 바깥 주소가 들어가는지 확인하고, 스프링 부트라면 `server.forward-headers-strategy` 설정을 살펴본다.
- 깃허브에서 이메일을 비공개로 둔 사용자는 사용자 정보 응답의 `email`이 비어 있을 수 있다. 회원 연결 키를 이메일로 잡지 말고 제공자 이름과 제공자 쪽 사용자 id 조합으로 잡는다.

## body-senior

## 설계 의도
설정을 "제공자마다 같은 값"과 "앱마다 다른 값"으로 나눈 구조다. 큰 제공자의 엔드포인트 주소는 어느 앱에서나 같으므로 스프링이 `CommonOAuth2Provider`에 상수로 들고 있고, 개발자는 앱마다 다른 client-id·secret만 넣는다. 제공자가 표준 메타데이터를 공개한다면 `issuer-uri` 하나만 적어도 된다. 앱이 시작할 때 그 주소의 공개 설정 문서를 읽어 나머지 주소를 채우므로, 그 순간 제공자에 접속할 수 있어야 한다.

## 자동 구성과 내 설정
- 스프링 부트 4는 이 일을 두 자동 구성으로 나눈다. `OAuth2ClientAutoConfiguration`은 속성을 읽어 `ClientRegistrationRepository`와 `OAuth2AuthorizedClientService` 빈을 만든다. 서블릿 앱에서는 `OAuth2ClientWebSecurityAutoConfiguration`이 `oauth2Login()`을 켠 `SecurityFilterChain`을 더하는데, 앱에 `SecurityFilterChain` 빈이 하나도 없을 때만 그렇게 한다.
- 왜이코드는 `SecurityConfig`에 체인을 직접 정의했으므로 부트가 로그인 체인을 만들지 않는다. 등록 정보 빈은 속성만 있으면 그대로 생기니, 기존 체인에 `oauth2Login()`을 더하는 것으로 충분하다.
- 등록 정보를 속성 대신 코드로 관리하려면 `ClientRegistrationRepository` 빈을 직접 등록한다. 같은 타입의 빈이 있으면 부트는 속성으로 만드는 쪽을 건너뛴다.

## 무상태 JWT와 잇기
- 로그인 성공 처리기(`successHandler`)에서 `OAuth2AuthenticationToken`의 등록 id와 사용자 속성으로 회원을 찾거나 만들고, 이메일 로그인과 같은 방식으로 우리 토큰을 발급한다.
- `oauth2Login()`은 ①에서 만든 인가 요청(`state` 포함)을 기본 저장소 `HttpSessionOAuth2AuthorizationRequestRepository`로 HTTP 세션에 보관했다가 ③에서 대조한다. 왜이코드 체인처럼 세션 정책이 `STATELESS`여도 이 저장소는 세션을 만든다. 세션을 아예 없애려면 `AuthorizationRequestRepository`를 쿠키 기반으로 직접 구현해 `authorizationEndpoint`에 끼운다. 스프링이 기본으로 주는 쿠키 구현은 없다.

## 위험
- `user-name-attribute`는 사용자 정보에서 식별자로 쓸 속성이다. 구글 OpenID Connect는 `sub`, 깃허브는 `id`처럼 제공자마다 다르므로 바꿀 수 없는 값을 고른다. 표시 이름처럼 바뀌는 값을 고르면 같은 사람이 다른 회원이 된다.
- 계정 연결을 이메일로 자동 처리하면, 이메일을 확인하지 않는 제공자에서 남의 이메일로 가입한 공격자가 기존 계정을 가져갈 수 있다.

## example

```yaml
# application.yml: 값은 환경변수로만 넣는다
spring:
  security:
    oauth2:
      client:
        registration:
          github:
            client-id: ${GITHUB_CLIENT_ID}
            client-secret: ${GITHUB_CLIENT_SECRET}
            scope: read:user, user:email
```

```java
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration
class SocialLoginConfig {

    // 왜이코드처럼 체인이 이미 있다면 새 체인을 만들지 말고, 기존 체인에 .oauth2Login(...) 줄만 더한다
    @Bean
    SecurityFilterChain socialLoginChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/oauth2/**", "/login/oauth2/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(oauth -> oauth.successHandler(linkMemberAndIssueTokens()));
        return http.build();
    }

    // 제공자 확인이 끝난 뒤: 우리 회원과 연결하고 우리 토큰을 발급한다
    AuthenticationSuccessHandler linkMemberAndIssueTokens() {
        return (request, response, authentication) -> {
            OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
            String provider = token.getAuthorizedClientRegistrationId(); // "github"
            OAuth2User user = token.getPrincipal();
            Object providerUserId = user.getAttribute("id"); // 깃허브의 바뀌지 않는 사용자 번호
            // 1) (provider, providerUserId)로 회원을 찾거나 새로 만든다
            // 2) Refresh 토큰은 HttpOnly 쿠키로 내려주고, Access JWT는 프론트가 /api/auth/refresh로 받아 간다
            response.sendRedirect("/login/complete?provider=" + provider);
        };
    }
}
```

---
name: OAuth2 소셜 로그인
category: security
difficulty: SENIOR
reference: https://docs.spring.io/spring-security/reference/servlet/oauth2/login/core.html
---

## summary

OAuth2 로그인은 구글·깃허브·카카오 같은 외부 서비스가 사용자를 인증하고, 우리 서버는 그 결과(사용자 정보)를 받아 로그인 처리하는 방식이다. 그래서 우리 서버가 사용자 비밀번호를 직접 받을 필요가 없다.

## body

## 핵심
- 흐름(Authorization Code): 로그인 버튼 → 제공자 로그인·동의 화면 → 우리 서버 콜백으로 인가 코드 전달 → 서버가 코드를 토큰으로 교환 → 사용자 정보 조회 → 우리 회원과 연결.
- 스프링 시큐리티는 `spring-boot-starter-oauth2-client` + `spring.security.oauth2.client.registration.*` 설정 + `oauth2Login()`으로 이 흐름을 처리한다.
- 구글·깃허브 등은 제공자 정보가 내장되어 있다. 카카오·네이버는 `provider` 설정을 직접 적는다.
- `OAuth2UserService`는 제공자에게서 사용자 정보를 받아 오는 단계다. 처음 로그인한 사용자를 우리 DB에 저장하거나 기존 계정과 연결하는 코드는 보통 이 단계나 로그인 성공 처리에 직접 둔다.

## 주의
- client secret은 환경변수로 받고, 저장소에는 커밋하지 않기를 권한다.
- 제공자 콘솔에 등록한 Redirect URI와 서버 설정이 정확히 같아야 한다.
- SPA + JWT 구조라면 로그인 성공 뒤 우리 토큰을 발급해 프론트로 넘기는 단계를 직접 구현해야 한다. 토큰을 URL 쿼리로 넘기면 기록에 남으므로 쿠키 등 다른 방법을 고려한다.
- 이메일이 같다는 이유만으로 기존 계정과 자동 연결하는 것은 피하고, 제공자가 이메일을 검증했는지 확인한 뒤 연결하기를 권한다.

## summary-beginner

우리 서비스가 직접 회원증을 만들지 않고, 구글 같은 큰 회사가 "이 사람 우리 회원 맞아요"라고 확인해 준 결과를 믿고 들여보내는 방식이에요. 사용자는 이미 있는 계정으로 바로 로그인할 수 있어요.

## summary-junior

`spring.security.oauth2.client.registration.[registrationId]`에 client-id·client-secret을 적으면 스프링 부트가 `ClientRegistration`을 만들고, `oauth2Login()`이 `/login/oauth2/code/{registrationId}`로 돌아오는 흐름을 처리한다.

## summary-senior

OAuth 2.0 로그인은 인증을 외부 제공자에 위임해 비밀번호 관리를 덜어 내는 대신, 제공자 설정(엔드포인트·redirect URI·프록시 환경)을 정확히 맞추는 책임을 진다. 스프링은 흔한 제공자의 기본값으로 그 부담을 줄인다.

## body-beginner

호텔 체크인을 떠올려 보세요. 호텔이 손님 신분을 직접 조사하지 않고, 손님이 내민 여권(구글 계정)을 보고 "정부가 확인한 사람이니 믿자" 하고 방 열쇠를 줘요. 우리 서버는 호텔, 구글은 여권을 발급한 정부 역할이에요.

## 용어
- **OAuth 2.0 로그인**: 외부 서비스 계정으로 우리 서비스에 로그인하는 방식이에요.
- **Client ID·Client Secret**: 외부 서비스에 우리 앱을 등록하면 받는 아이디와 비밀 값이에요. 비밀 값은 남에게 보이면 안 돼요.
- **Redirect URI**: 사용자가 외부 서비스에서 로그인하고 동의한 뒤 다시 돌아올 우리 서비스 주소예요.
- **동의 화면**: "이 앱이 내 이메일을 보도록 허락할까요?"라고 묻는 외부 서비스의 화면이에요.

"구글로 로그인" 버튼이 있는 서비스를 만들 때 이 개념을 만나요. AI가 만든 설정 파일에 `oauth2.client.registration`이 보이면, 외부 서비스 콘솔에 등록한 주소와 값이 서로 맞는지부터 확인해 보세요.

## body-junior

## 핵심
- 기본 redirect URI 템플릿은 `{baseUrl}/login/oauth2/code/{registrationId}`다. 로컬 구글 예시라면 제공자 콘솔의 허용 redirect URI에 `localhost:8080/login/oauth2/code/google`을 넣는다.
- `registrationId`는 `ClientRegistration`의 고유 식별자다. 구글처럼 기본값이 있는 제공자는 client-id·client-secret만 있으면 된다.
- 등록 이름을 `google-login`처럼 바꾸고 싶으면 `provider: google`을 적어 기본값을 그대로 쓴다.
- 기본값이 없는 제공자는 `spring.security.oauth2.client.provider.[providerId]`에 `authorization-uri`·`token-uri`·`user-info-uri`·`user-name-attribute`·`jwk-set-uri`를 직접 적는다.

## 순서
1. 앱을 실행해 보호된 페이지에 가면 자동 생성된 로그인 페이지로 이동하고, 제공자 링크가 보인다.
2. 링크를 누르면 제공자에서 인증하고 동의 화면에서 접근을 허락한다.
3. 브라우저가 redirect URI로 돌아온다.
4. 스프링 시큐리티가 등록된 제공자 정보로 로그인을 마무리한다.

3단계의 주소가 콘솔 등록값과 다르면 제공자가 돌려보내지 않으므로, 등록값과 템플릿을 반드시 맞춘다.

## 주의
- 프록시 서버 뒤에서 실행하면 `{baseUrl}`이 달라질 수 있다. 문서의 프록시 서버 설정을 확인한다.

## body-senior

## 설계 의도
제공자마다 `authorization-uri`·`token-uri`·`user-info-uri`는 자주 바뀌지 않는다. 그래서 스프링은 `CommonOAuth2Provider` 같은 기본값을 제공해 필요한 설정을 최소화했다. 표준 제공자라면 `issuer-uri`만 주고 OpenID Connect 설정 엔드포인트나 인가 서버 메타데이터 엔드포인트로 나머지를 발견하게 할 수도 있다.

## 다른 선택지
- 스프링 부트 자동 구성(`OAuth2ClientAutoConfiguration`)을 덮어쓰려면 `ClientRegistrationRepository` 빈(예: `InMemoryClientRegistrationRepository`)을 직접 등록하거나 `oauth2Login()`이 있는 `SecurityFilterChain`을 정의한다.
- 스프링 부트 없이 쓰면 `OAuth2AuthorizedClientService`와 `OAuth2AuthorizedClientRepository` 빈까지 직접 구성해야 한다.

## 고르는 기준
설정 속성 방식은 간결하고 환경별로 값을 바꾸기 쉬운 편이다. 자바 설정 방식은 `ClientRegistration.withRegistrationId(...)`로 인증 방식(`CLIENT_SECRET_BASIC`)·grant type(`AUTHORIZATION_CODE`)·scope까지 코드에서 명시적으로 드러낸다.

## 위험
- client-secret은 코드나 설정 파일에 그대로 두지 않기를 권한다. 문서 예시 값은 자리표시일 뿐이므로 실제 값은 환경변수로 넣는다.
- `user-name-attribute`는 사용자 정보에서 사용자 이름(식별자)으로 쓸 속성을 정한다. 제공자의 식별자 속성(예: `sub`)을 확인하고 정한다.

## example

```yaml
# application.yml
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
@Bean
SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login/**").permitAll()
                .anyRequest().authenticated())
        .oauth2Login(oauth -> oauth
                .userInfoEndpoint(info -> info.userService(customOAuth2UserService))
                .successHandler(oauth2SuccessHandler));     // 여기서 우리 JWT 발급
    return http.build();
}
```

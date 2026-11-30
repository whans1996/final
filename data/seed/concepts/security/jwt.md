---
name: JWT 기반 인증
category: security
difficulty: SENIOR
reference: https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html
---

## summary

스프링 시큐리티 리소스 서버는 `Authorization: Bearer` 헤더로 온 JWT를 디코딩하고 서명과 `exp`·`nbf`·`iss`를 검증해 인증한다. `issuer-uri`로 인가 서버를 지정하면 그 공개 키를 찾아 들어오는 JWT를 검증한다.

## body

## 핵심
- JWT로 인코딩된 Bearer 토큰을 받는 리소스 서버에는 `spring-security-oauth2-resource-server`와 `spring-security-oauth2-jose`가 둘 다 필요하다.
- 리소스 서버는 `Authorization: Bearer` 헤더가 있는 요청을 처리하고, 인가 서버의 공개 키로 토큰을 검증한 뒤 `exp`·`nbf` 시각과 `iss` 클레임을 확인한다.
- 인가 서버가 새 키를 내놓으면 검증에 쓰는 키도 자동으로 교체된다.

## 주의
- 기본 최소 설정은 `iss`와 `exp`·`nbf`만 검증한다. 다른 서비스용 토큰을 거르려면 `audiences`로 `aud` 클레임도 검증한다.
- `scope` 클레임 값은 `SCOPE_` 접두어가 붙은 권한이 되므로 `hasAuthority('SCOPE_contacts')`처럼 검사한다.
- 서명 알고리즘은 `jws-algorithms` 속성(예: `RS512`)으로 지정할 수 있다.
- 인가 서버의 JWK Set은 기본으로 메모리에 5분 동안 캐시되므로, 필요하면 이 시간을 조정한다.

## summary-beginner

JWT는 공연장 입장 팔찌처럼, 한 번 받아 두면 요청할 때마다 보여 주는 "도장 찍힌 출입증"이에요. 서버는 도장이 진짜인지, 유효 기간이 지났는지만 확인하고 들여보내요.

## summary-junior

스프링 시큐리티 리소스 서버는 `Authorization: Bearer` 헤더의 JWT를 `JwtDecoder`로 디코딩해 서명과 `exp`·`nbf`·`iss`를 검증하고, `JwtAuthenticationToken`을 `SecurityContextHolder`에 넣는다.

## summary-senior

리소스 서버는 토큰 발급을 인가 서버에 맡기고 검증만 한다. 공개 키 조회와 키 교체를 자동화해 운영 부담을 덜지만, 검증 규칙(iss·aud·권한 클레임)을 정확히 맞추는 책임은 리소스 서버에 남는다.

## body-beginner

축제장 입구에서 손목에 도장 찍힌 팔찌를 받는다고 해 볼게요. 그 뒤로는 부스마다 표를 다시 사지 않고 팔찌만 보여 주면 돼요. 부스 직원은 "이 도장이 축제 본부 도장이 맞나", "오늘 날짜 팔찌가 맞나"만 확인하죠. JWT가 그 팔찌이고, 도장이 서명이에요.

## 용어
- **JWT**: Bearer 토큰을 담는 형식 중 하나예요. 스프링 시큐리티 리소스 서버가 이 형식의 토큰을 디코딩하고 검증해요.
- **Bearer 토큰**: 요청 헤더 `Authorization: Bearer 토큰값`에 담아 보내는 토큰이에요.
- **서명 검증**: 리소스 서버가 인가 서버의 공개 키를 찾아, 들어온 토큰이 그 서버가 발급한 것이 맞는지 확인하는 과정이에요.
- **클레임**: 토큰에 담긴 발급자(`iss`), 만료 시각(`exp`) 같은 항목이에요.

로그인 뒤 받은 토큰을 매 요청의 `Authorization: Bearer` 헤더에 붙여 보내는 코드를 볼 때 이 개념을 만나게 돼요. AI가 만든 백엔드에서 `oauth2ResourceServer`나 `JwtDecoder`가 보이면 이 방식으로 요청을 검증하고 있다는 뜻이에요.

## body-junior

## 핵심
- JWT 리소스 서버에는 `spring-security-oauth2-resource-server`와, JWT 디코딩·검증을 담당하는 `spring-security-oauth2-jose`가 둘 다 필요하다.
- 스프링 부트에서는 `spring.security.oauth2.resourceserver.jwt.issuer-uri`로 인가 서버를 지정하면 공개 키를 찾아 스스로 설정한다.
- 기본 인증 결과의 principal은 `Jwt` 객체이고, `Authentication#getName`은 `sub` 클레임에 대응한다.
- `scope`·`scp` 클레임의 값은 `SCOPE_` 접두어가 붙은 권한이 된다. 예: `hasAuthority('SCOPE_contacts')`.

## 순서
1. 필터가 `Authorization: Bearer` 헤더가 있는 요청을 잡아 토큰을 꺼낸다.
2. `JwtAuthenticationProvider`가 `JwtDecoder`로 토큰을 디코딩하고, `jwks_url`에서 얻은 공개 키로 서명을 검증한다.
3. `exp`·`nbf` 시각과 `iss` 클레임을 검증한다.
4. `JwtAuthenticationConverter`가 `Jwt`를 권한 목록으로 바꾼다.
5. 성공하면 `JwtAuthenticationToken`이 만들어지고, 필터가 이것을 `SecurityContextHolder`에 넣는다.

서명이 틀린 토큰의 클레임은 믿을 수 없으므로 서명 검증이 클레임 검증보다 먼저 온다. 권한 변환은 검증이 끝난 토큰에 대해서만 한다.

## 주의
- 역할처럼 쓰고 싶다면 `JwtGrantedAuthoritiesConverter`의 `authorityPrefix`·`authoritiesClaimName`을 바꾼다. 문서 예제처럼 접두어를 `ROLE_`로, 권한 클레임 이름을 `authorities`로 바꿀 수 있다.
- `issuer-uri`를 쓰려면 인가 서버가 Provider Configuration 엔드포인트나 Authorization Server Metadata 엔드포인트를 지원해야 한다.

## body-senior

## 설계 의도
스프링 시큐리티는 리소스 서버를 "검증만 하는 쪽"으로 둔다. 인가 서버의 공개 키 발견은 첫 JWT 요청 때 시작하는데, 그 덕에 리소스 서버의 시작이 인가 서버 가용성에 묶이지 않는다. 인가 서버가 새 키를 내놓으면 검증 키도 자동으로 교체된다.

## 다른 선택지
- 인가 서버가 설정 엔드포인트를 지원하지 않거나 독립적으로 초기화해야 하면 `jwk-set-uri`를 직접 준다. 이때 시작 시점에 인가 서버를 호출하지 않으며, `issuer-uri`를 함께 주면 `iss` 검증은 유지된다.
- 디코더를 직접 빈으로 정의하거나 DSL에서 `jwtAuthenticationConverter`를 바꿔 권한 매핑을 맞출 수 있다.

## 위험
- 기본 최소 설정은 `iss`와 `exp`·`nbf`만 검증한다. 같은 인가 서버가 여러 서비스에 토큰을 발급한다면 `audiences` 속성으로 `aud` 클레임도 검증해야 다른 서비스용 토큰을 거를 수 있다.
- JWK Set URI는 표준화되어 있지 않으므로 보통 인가 서버 문서에서 찾아 지정한다.
- 토큰 기반이므로 검증이 끝난 토큰은 유효 기간 안에서 계속 쓰인다. 유효 기간(`nbf`~`exp`)을 짧게 잡는 정책을 함께 정한다.

## example

```http
// 요청
GET /api/users/me
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIiwicm9sZSI6IlVTRVIiLCJleHAiOjE3OTk5OTk5OTl9.서명
```

```java
// 필터에서 검증
String token = resolveBearer(request);
if (token != null && jwtTokenProvider.isValid(token)) {
    long userId = jwtTokenProvider.getUserId(token);
    Authentication auth = new UsernamePasswordAuthenticationToken(
            new AuthUser(userId), null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
    SecurityContextHolder.getContext().setAuthentication(auth);
}
```

---
name: CSRF (사이트 간 요청 위조)
category: security
difficulty: JUNIOR
reference: https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html
prereq: 쿠키와 세션
---

## summary

CSRF는 사용자가 로그인한 상태에서 공격자 사이트가 사용자 브라우저를 이용해 우리 서버로 원치 않는 요청(송금, 탈퇴)을 보내게 하는 공격이다. 브라우저가 쿠키를 자동으로 붙이기 때문에 생긴다.

## body

## 핵심
- 공격 조건: 인증 정보가 **쿠키로 자동 전송**되고, 서버가 요청 출처를 확인하지 않을 때.
- 방어:
  - CSRF 토큰: 서버가 준 임의 값을 요청 헤더·폼에 담아 보내게 하고 검증한다. 스프링 시큐리티는 기본으로 켜져 있다.
  - `SameSite` 쿠키 속성(Lax·Strict): 다른 사이트에서 시작된 요청에 쿠키를 붙이지 않는다.
  - 상태를 바꾸는 작업은 GET으로 만들지 않는다.

## CSRF를 꺼도 되는 경우
- 브라우저가 쿠키로 자동 인증하지 않는 API(예: `Authorization: Bearer` 헤더만 쓰고 JWT를 메모리에 보관)라면 CSRF 보호를 끌 수 있다.
- 단, Refresh 토큰처럼 **쿠키로 받는 엔드포인트가 있으면** 그 경로는 SameSite=Strict 등으로 따로 지킨다.

## 주의
- 예제 코드에 `csrf.disable()`이 있으면 서버의 인증 방식부터 확인한다. 세션·쿠키 인증을 쓰는 서버에서 끄면 바로 취약해진다.
- 시큐리티 6부터 CSRF 토큰은 요청마다 값을 가려서(XOR) 내보내고, 실제로 쓰일 때까지 만들지 않는다(지연 로딩). 그래서 Boot 2 시절 예제처럼 `CookieCsrfTokenRepository.withHttpOnlyFalse()` 한 줄만 넣으면 SPA에서 403이 난다. 공식 문서의 "Single-Page Applications" 절 구성을 따른다.

## summary-beginner

내가 은행 사이트에 로그인해 둔 사이, 다른 사이트가 내 브라우저를 몰래 시켜 "송금" 버튼을 누르게 하는 공격이에요. 서버는 진짜 내 화면에서 온 요청인지 확인하는 비밀 번호(토큰)로 막아요.

## summary-junior

스프링 시큐리티는 POST 같은 안전하지 않은 HTTP 메서드에 대해 CSRF 보호를 기본으로 켠다. `CsrfFilter`가 저장된 `CsrfToken`과 요청에 담긴 토큰을 비교하고, 틀리거나 없으면 `AccessDeniedException`으로 막는다.

## summary-senior

CSRF 방어는 서버가 기대 토큰을 어디에 저장하고(세션·쿠키), 요청에서 어떻게 꺼낼지(헤더·파라미터)를 나눠 설계한다. BREACH 대비 무작위화와 지연 토큰이 기본이 되면서 SPA 연동에는 별도 설정이 필요해졌다.

## body-beginner

편지 봉투에 찍는 "비밀 도장"을 떠올려 보세요. 우리 회사에서 보낸 서류에는 매번 회사만 아는 도장이 찍혀 있어요. 누군가 회사 이름만 적어서 가짜 서류를 보내도 도장이 없으니 바로 들통나죠. CSRF 토큰이 그 도장이에요.

## 용어
- **CSRF**: 사이트 간 요청 위조. 로그인된 브라우저를 이용해 사용자가 원하지 않은 요청을 보내게 하는 공격이에요.
- **CSRF 토큰**: 서버가 만든 임의의 값이에요. 진짜 화면에서만 알 수 있어서, 요청에 이 값이 맞게 들어 있는지로 진짜 요청을 가려요.
- **안전하지 않은 메서드**: POST처럼 서버 데이터를 바꾸는 요청 방식이에요.

로그인 기능이 있는 웹 서비스를 만들면 꼭 생각해야 하는 주제예요. AI가 만든 보안 설정에서 `csrf.disable()` 한 줄이 보이면, 우리 서비스가 끄더라도 괜찮은 구조인지 한 번 따져 보세요.

## body-junior

## 핵심
- 기본 저장소는 `HttpSessionCsrfTokenRepository`로, 기대 토큰을 세션에 둔다.
- `CookieCsrfTokenRepository`는 토큰을 `XSRF-TOKEN` 쿠키에 쓰고, `X-XSRF-TOKEN` 헤더나 `_csrf` 파라미터에서 읽는다. 이 이름은 Angular에서 온 기본값이다.
- 토큰은 POST 같은 요청과, `<form>`의 숨은 `<input>`처럼 토큰을 화면에 그리는 요청에서 필요하다. JSON을 쓰는 JavaScript 앱은 헤더로 보내면 된다.

## 순서
1. `CsrfFilter`가 현재 요청에 CSRF 보호가 필요한지 판단한다. 필요 없으면 바로 다음 필터로 넘긴다.
2. 필요하면 `DeferredCsrfToken`에서 저장된 `CsrfToken`을 그제야 읽는다.
3. `CsrfTokenRequestHandler`가 클라이언트가 보낸 실제 토큰을 꺼낸다.
4. 두 값이 맞으면 진행하고, 틀리거나 없으면 `AccessDeniedHandler`로 넘긴다.

토큰 로딩을 2단계까지 미루는 이유는 보호가 필요 없는 요청에서 세션 접근 같은 비용을 아끼기 위해서다.

## 주의
- 스프링 시큐리티 6부터 `CsrfToken`은 요청마다 무작위성을 넣는다. 쿠키에 담긴 원래 값만 아는 SPA는 그대로 보내면 검증에 실패하므로 `csrf.spa()` 같은 SPA용 설정을 쓴다.
- 일부 경로만 빼려면 `ignoringRequestMatchers("/api/*")`처럼 범위를 좁혀 끈다.

## body-senior

## 설계 의도
보호가 기본으로 켜져 있어 끄려면 코드로 명시해야 한다. 저장(`CsrfTokenRepository`)과 요청 처리(`CsrfTokenRequestHandler`)를 분리해, 세션·쿠키·직접 구현한 저장소를 바꿔 끼워도 검증 흐름은 같게 유지된다. 6에서 토큰 무작위화로 BREACH 공격을 막는 대신, 쿠키로 원래 값을 읽는 JavaScript 앱과의 연동이 복잡해졌다.

## 다른 선택지
- SPA: `csrf.spa()`(XML은 `<spa/>`)로 무작위화와 지연 토큰을 함께 고려한 구성을 쓴다.
- 여러 페이지 앱: 쿠키 대신 meta 태그나 응답 헤더로 토큰을 내보낼 수 있다. 다만 모든 엔드포인트에 적용되는 `@ControllerAdvice`로 내보내면 요청마다 토큰을 읽게 되어, 세션 저장소에서는 지연 토큰의 이점이 사라진다. 컨트롤러 계층은 필터 체인 뒤에 호출된다는 점도 기억한다.
- 브라우저 트래픽을 받지 않는 백엔드는 CSRF를 끌 수 있다고 문서가 안내한다.

## 위험
- 브라우저가 쓰는 서버에서 전체를 `disable()`하면 보호가 통째로 사라진다. 끌 필요가 있으면 경로 단위로 좁힌다.
- 본문에서 토큰을 읽으려고 `MultipartFilter`를 시큐리티 필터 앞에 두면, 누구나 서버에 임시 파일을 올릴 수 있다. 문서는 대부분 서버에서 영향이 작다고 보고 이 방식을 권하지만, 허용하는 위험을 알고 고른다.

## example

```java
// JWT를 헤더로만 받는 API 서버
http.csrf(csrf -> csrf.disable())
    .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
```

```java
// 세션·쿠키 인증 + SPA (시큐리티 6): 쿠키로 CSRF 토큰을 주고 헤더로 돌려받는다
http.csrf(csrf -> csrf
        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
        // 6의 기본 핸들러(XOR)는 쿠키 원문 값을 거부한다. 원문 값을 받는 핸들러로 바꾼다
        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()));
// 토큰은 지연 로딩이라 첫 요청에 쿠키가 없을 수 있다.
// 토큰을 한 번 읽어 주는 필터를 추가한다 (공식 문서 Single-Page Applications 절)
// 프론트: 상태를 바꾸는 요청마다 X-XSRF-TOKEN 헤더에 XSRF-TOKEN 쿠키 값을 담는다
```

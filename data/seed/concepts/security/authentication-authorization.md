---
name: 인증과 인가
category: security
difficulty: BEGINNER
reference: https://docs.spring.io/spring-security/reference/servlet/authorization/architecture.html
prereq: HTTP 상태 코드 (2xx·4xx·5xx)
---

## summary

인증(Authentication)은 "누구인가"를 확인하는 것이고, 인가(Authorization)는 "그 사람이 이 일을 해도 되는가"를 판단하는 것이다.

## body

## 핵심
- 인증 실패는 401 Unauthorized, 인증은 됐지만 권한이 없으면 403 Forbidden이다.
- 스프링 시큐리티는 인증 결과를 `SecurityContext`에 담고, URL 규칙이나 `@PreAuthorize`로 인가를 판단한다.

## 주의
- "로그인했는가"만 확인하고 "내 글인가"를 확인하지 않으면 남의 글을 수정·삭제할 수 있다. 소유자 확인은 Service에서 한다.
- 관리자 API는 URL 규칙으로 역할을 강제한다.

## summary-beginner

회사 출입증으로 "누구인지" 확인하는 게 인증이고, 그 사람이 "서버실 문까지 열 수 있는지" 따지는 게 인가예요. 둘은 이어져 있지만 서로 다른 질문이에요.

## summary-junior

인증이 끝나면 `Authentication` 객체에 `GrantedAuthority` 목록이 담기고, 이후 `AuthorizationManager`가 그 권한을 읽어 `authorize`로 접근 허용 여부를 결정한다.

## summary-senior

스프링 시큐리티는 "권한을 채우는 쪽(AuthenticationManager)"과 "권한으로 판단하는 쪽(AuthorizationManager)"을 나눠, 판단 로직을 요청·메서드·메시지 어디서나 같은 인터페이스로 갈아 끼울 수 있게 했다.

## body-beginner

놀이공원을 떠올려 보세요. 입구에서 티켓을 확인하는 건 "이 사람이 정말 손님인가"를 보는 인증이에요. 그다음 놀이기구마다 "자유이용권인가, 키 120cm 이상인가"를 보는 건 인가예요. 티켓이 있어도 모든 기구를 탈 수 있는 건 아니죠.

## 용어
- **인증(Authentication)**: 로그인처럼 "당신이 누구인지" 확인하는 과정이에요.
- **인가(Authorization)**: 확인된 사람이 "이 기능을 써도 되는지" 판단하는 과정이에요.
- **권한(Authority)**: "글 읽기", "글 삭제"처럼 사람에게 붙은 허가 표시예요.
- **역할(Role)**: 관리자·일반 회원처럼 사용자 종류를 나타내는 권한이에요. 스프링에서는 `ROLE_ADMIN`처럼 `ROLE_` 접두어가 붙어요.

스프링 시큐리티 설정에서 `hasRole("ADMIN")`이나 `authenticated()`를 보면, 앞의 것은 인가 규칙이고 뒤의 것은 "인증된 사람만"이라는 뜻이에요. AI가 만든 API에서 로그인 확인만 있고 "내 글인지" 확인이 없다면 인가가 빠진 거예요.

## body-junior

## 핵심
- 모든 `Authentication` 구현은 주체(principal)에게 부여된 `GrantedAuthority` 목록을 갖는다. 스프링 시큐리티가 기본으로 주는 구현은 문자열을 감싸는 `SimpleGrantedAuthority`다.
- 역할 기반 규칙은 기본으로 `ROLE_` 접두어를 붙인다. "USER" 역할을 요구하면 `getAuthority()`가 "ROLE_USER"인 권한을 찾는다. 접두어는 `GrantedAuthorityDefaults` 빈으로 바꾼다.
- 가장 흔한 판단자는 `AuthorityAuthorizationManager`다. 설정된 권한 중 하나라도 있으면 허용한다.
- `AuthenticatedAuthorizationManager`는 익명, 완전 인증, remember-me 인증 사용자를 구분한다.

## 순서
1. `AuthenticationManager`가 인증을 마치며 `Authentication`에 `GrantedAuthority`를 넣는다.
2. 요청·메서드 단위 인가 컴포넌트가 `AuthorizationManager.authorize(authentication, secureObject)`를 부른다.
3. 결과가 허용이면 진행하고, 거부면 접근이 막힌다. 판단을 하지 않을 때는 null을 돌려줄 수 있다.

인가는 인증이 채워 둔 권한을 읽기만 하므로 반드시 인증 뒤에 온다. 그래서 `authorize`는 `Authentication`을 `Supplier`로 받는다.

## 주의
- `hasRole("ROLE_ADMIN")`처럼 접두어를 두 번 붙이는 실수가 흔하다.

## body-senior

## 설계 의도
`AuthorizationManager`는 요청 기반·메서드 기반·메시지 기반 인가 컴포넌트가 모두 호출하는 최종 판단자다. `authorize`에 보호 대상 객체(secureObject)가 함께 넘어오므로, 예를 들어 `MethodInvocation`의 Customer 인자를 꺼내 "이 주체가 이 고객을 다룰 수 있는가"를 판단하는 로직도 같은 자리에 넣을 수 있다.

## 다른 선택지
- 직접 `AuthorizationManager`를 구현해 Open Policy Agent나 자체 권한 DB를 조회하게 할 수 있다.
- `ConditionalAuthorizationManager`는 조건에 따라 두 매니저 중 하나에 위임한다. 두 번째 인증 수단을 등록한 사용자에게만 다중 인증을 요구하는 경우에 쓴다.
- role hierarchy로 어떤 역할이 다른 역할을 포함하는지 정해, URL 인가와 `@PreAuthorize`·`@Secured`·JSR-250 인가에 한 번에 적용할 수 있다.
- 예전 `AccessDecisionManager`·`AccessDecisionVoter` 투표 방식은 레거시 컴포넌트다. 쓰려면 `spring-security-access` 의존성이 필요하고, 어댑터로 `AuthorizationManager`에 이어 붙일 수 있다.

## 위험
remember-me 로그인과 완전 인증을 같은 것으로 취급하면 민감한 작업이 재확인 없이 열린다. 많은 사이트가 remember-me에는 제한된 접근만 주고 전체 접근은 다시 로그인하게 한다.

## diagram
flowchart LR
A[요청] --> B{누구인가}
B -->|인증 실패| C[401 Unauthorized]
B -->|인증 성공| D{권한이 있나}
D -->|권한 없음| E[403 Forbidden]
D -->|권한 있음| F[요청 처리]

## practice
- 로그인·토큰 검증은 인증, "이 사용자가 이 글을 지울 수 있나"는 인가로 구분해 코드를 나눈다.
- 로그인 안 한 요청은 401, 로그인했지만 권한이 없으면 403으로 응답한다.
- 화면에서 버튼을 숨기는 것만으로는 막은 게 아니다. 서버에서 반드시 권한을 확인한다.
- 내 글만 수정할 수 있게 소유자 확인을 서비스에서 한다.

## interview
- **Q. 인증과 인가의 차이는?**
  - 인증은 누구인지 확인하는 것, 인가는 그 사람이 무엇을 할 수 있는지 확인하는 것이다.
- **Q. 401과 403은 언제 쓰나요?**
  - 신원을 모르면 401, 신원은 알지만 권한이 없으면 403이다.
- **Q. 인가를 프런트에서만 하면 안 되는 이유는?**
  - 요청은 화면을 거치지 않고 직접 보낼 수 있어서 서버 검사가 없으면 뚫린다.

## example

```java
http.authorizeHttpRequests(auth -> auth
        .requestMatchers("/api/auth/**").permitAll()      // 인증 불필요
        .requestMatchers("/api/admin/**").hasRole("ADMIN") // 인가: 관리자만
        .anyRequest().authenticated());                    // 나머지는 인증 필요
```

```java
// 소유자 확인 (인가)
if (post.userId() != loginUserId) {
    throw new BusinessException(ErrorCode.FORBIDDEN);
}
```

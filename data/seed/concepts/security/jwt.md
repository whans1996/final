---
name: JWT 기반 인증
category: security
difficulty: SENIOR
reference: https://www.rfc-editor.org/rfc/rfc7519
prereq: 인증과 인가, Base64 인코딩, 세션 관리와 STATELESS
---

## summary

JWT는 클레임 집합(JWT Claims Set)을 JSON 객체로 표현하고 JWS(서명·MAC)나 JWE(암호화) 구조에 담아, 마침표로 구분한 base64url 부분들로 주고받는 토큰 형식이다. 발급자·대상·만료 같은 정보를 압축된 문자열로 전달하려고 쓴다.

## body

## 핵심
- JWT는 JOSE Header와 JWT Claims Set으로 이루어지고, JOSE Header는 클레임 집합에 어떤 암호 연산을 적용했는지 나타낸다.
- JWT는 마침표(`.`)로 구분한 URL-safe 부분들의 나열이고, 각 부분은 base64url로 인코딩한 값이다.
- 등록 클레임은 `iss`(발급자)·`sub`(주체)·`aud`(대상)·`exp`(만료 시각)·`nbf`(이 시각 전 사용 금지)·`iat`(발급 시각)·`jti`(토큰 식별자)이고, 모두 쓸지 말지 고를 수 있는 선택 사항(OPTIONAL)이다.
- `exp`·`nbf`·`iat` 값은 NumericDate, 곧 1970-01-01T00:00:00Z UTC부터 센 초 수다.

## 주의
- 현재 시각이 `exp`보다 앞서야 토큰을 받아들일 수 있다. 시계 차이(clock skew)를 감안해 몇 분 이내의 작은 여유(leeway)를 둘 수 있다.
- `aud`가 있는데 처리하는 쪽을 나타내는 값이 그 안에 없으면 토큰을 거부해야 한다.
- `alg`가 `none`인 Unsecured JWT는 서명 값이 빈 문자열이다. 암호로 보호되지 않은 JWT 내용은 신뢰 판단(trust decision)의 근거로 쓰지 않는다.

## summary-beginner

JWT는 "누가 발급했고, 누구 것이고, 언제까지 쓸 수 있는지"를 적은 쪽지에 위조 방지 도장을 찍어 둔 출입증 같은 거예요. 마침표로 나뉜 긴 문자열 모양으로 주고받아요.

## summary-junior

JWT는 JOSE Header와 `iss`·`sub`·`aud`·`exp` 등을 담은 JWT Claims Set을 base64url로 인코딩한 부분들을 마침표로 이어 붙인 문자열이다. 헤더가 JWS용이면 클레임이 서명되거나 MAC되고, JWE용이면 암호화된다.

## summary-senior

RFC 7519는 클레임 이름을 짧게 두어 표현을 압축(compact)하는 데 집중하고, 어떤 클레임을 필수로 할지는 애플리케이션이 정하게 남겨 둔다. 범용성을 얻은 대신 `aud`·`exp` 확인과 키 신뢰 같은 검증 규칙은 쓰는 쪽이 직접 챙겨야 한다.

## body-beginner

축제장 입구에서 팔찌를 받는다고 해 볼게요. 팔찌에는 "어느 본부가 발급했는지", "누구 것인지", "언제까지 유효한지"가 적혀 있고, 위조를 막는 도장이 찍혀 있어요. JWT가 이 팔찌이고, 적힌 항목이 클레임, 도장이 서명이에요.

## 용어
- **클레임**: 토큰에 담긴 정보 한 조각이에요. 이름과 값의 쌍으로 적어요.
- **JWT Claims Set**: 클레임들을 모아 둔 JSON 객체예요.
- **JOSE Header**: 이 토큰에 서명을 했는지, 암호화를 했는지 같은 처리 방식을 적어 둔 부분이에요.
- **base64url**: JWT의 각 부분을 URL에 넣어도 안전한 글자로 바꾸는 인코딩이에요.
- **`exp`**: 이 시각부터는 토큰을 받아 주면 안 되는 만료 시각이에요.

## 언제 보게 되나
AI가 만든 로그인 코드에서 마침표로 나뉜 긴 문자열이 요청과 함께 오가면 JWT일 가능성이 커요. 처음에는 그 안의 `exp`(만료)와 `iss`(발급자)가 어떻게 쓰이는지부터 살펴보세요.

## body-junior

## 핵심
- JOSE Header가 JWS용이면 JWT Claims Set이 JWS Payload가 되어 서명이나 MAC이 붙고, JWE용이면 Claims Set이 JWE로 암호화된다.
- `iss`는 토큰을 발급한 주체(principal)를, `sub`는 토큰이 말하는 대상 주체를 나타내며 둘 다 대소문자를 구분하는(case-sensitive) StringOrURI 값이다. `sub`는 발급자 안에서 고유하거나 전역에서 고유해야 한다. `aud`는 보통 문자열 배열이고, 대상이 하나면 문자열 하나로 써도 된다.
- `jti`는 토큰마다 겹치지 않게 붙이는 고유 식별자(unique identifier)로, 같은 JWT가 다시 쓰이는 재전송(replay)을 막는 데 쓸 수 있다.
- `iat`는 발급 시각이라 토큰의 나이(age), 곧 발급 뒤 얼마나 지났는지 판단하는 데 쓸 수 있다.

## 순서
1. 마침표로 나뉜 부분 중 JOSE Header를 base64url로 풀어 JWS인지 JWE인지, 어떤 연산이 적용됐는지 본다.
2. 서명(또는 MAC)이나 암호화를 확인한다. 이때 쓰는 키는 토큰의 발급자(`iss`)가 통제하는 키임을 확인할 수 있어야 한다.
3. 그다음 Claims Set에서 `nbf`·`exp`로 지금 처리해도 되는 시간인지, `aud`로 내가 대상인지를 확인한다.

JWT 내용은 암호로 보호되고 판단에 필요한 맥락과 묶이기 전까지는 신뢰 판단에 쓸 수 없다. 그래서 클레임을 읽고 판단하기 전에 보호 여부부터 확인한다.

## 주의
- `nbf`는 그 시각 "전"에는 받아들이면 안 되는 시각이라, 현재 시각이 `nbf`와 같거나 그 뒤여야 한다.
- 직접 만든 클레임 이름은 레지스트리에 등록하거나 충돌에 강한 이름으로 지어 공개 클레임으로 쓴다. 발급자와 수신자가 합의한 비공개 클레임으로 쓸 수도 있다.

## body-senior

## 설계 의도
등록 클레임은 모두 선택 사항이고 RFC는 쓸모 있는 클레임의 출발점만 준다. 어떤 클레임이 필수인지는 JWT를 쓰는 애플리케이션(application)이 정하고, 클레임 처리(processing) 방식도 대개 애플리케이션마다 다르다. 이름이 세 글자로 짧은 것도 표현을 압축하려는 목표 때문이다.

## 다른 선택지
- 클레임을 서명만 할지(JWS) 암호화할지(JWE) 고를 수 있고, JWT를 다른 JWS나 JWE로 한 번 더 감싸 Nested JWT를 만들 수도 있다.
- 암호화된 JWT에서 복호화 전에 `iss`·`sub`·`aud`를 봐야 한다면 이 클레임을 헤더 파라미터로 복제할 수 있다. 받는 쪽은 복제된 값이 Claims Set의 값과 같은지 확인해야 한다.
- JWT를 담은 바깥 구조에 서명하는 식으로 다른 수단이 보호를 맡는다면 서명·암호화 없이 `alg`가 `none`인 Unsecured JWT를 쓸 수 있다.

## 위험
- Unsecured JWT는 서명 값이 빈 문자열이라 내용이 보호되지 않는다. 바깥 보호 수단이 없는 경로에서 `alg: none` 토큰을 받아 주면, 보호되지 않은 내용으로 신뢰 판단을 하는 셈이다.
- 비대칭 개인 키와 대칭 비밀 키를 지키는 일은 JWT를 다루는 쪽이 풀어야 할 보안 문제다.
- 발급자가 여럿이면 `jti` 값이 발급자 사이에서도 겹치지 않게 해야 한다.

## diagram
sequenceDiagram
participant C as 클라이언트
participant S as 서버
C->>S: 로그인 (아이디·비밀번호)
S->>S: 확인 후 서명해 JWT 발급
S-->>C: JWT
C->>S: 요청 + Authorization 헤더
S->>S: 서명·만료 검증
S-->>C: 응답

## practice
- 로그인 성공 시 사용자 ID와 만료 시각을 담은 JWT를 서명해 내려준다.
- 요청마다 필터가 `Authorization: Bearer` 헤더에서 토큰을 꺼내 서명과 만료를 검증한다.
- JWT 본문은 암호화가 아니라 인코딩이라 누구나 읽는다. 비밀번호 같은 값을 넣지 않는다.
- 서명 키는 환경 변수로 받고 코드나 저장소에 두지 않는다.

## interview
- **Q. JWT의 구성은?**
  - 헤더·페이로드·서명 세 부분을 점으로 이어 붙인다. 서명으로 위조를 막는다.
- **Q. JWT는 안전한가요?**
  - 서명이 있어 변조는 막지만 내용은 누구나 읽을 수 있다. 짧은 만료와 HTTPS가 필요하다.
- **Q. 발급한 JWT를 취소할 수 있나요?**
  - 서버가 상태를 안 두므로 만료 전에는 어렵다. 짧은 만료와 refresh 토큰, 차단 목록으로 보완한다.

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

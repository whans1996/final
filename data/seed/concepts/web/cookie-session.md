---
name: 쿠키와 세션
category: web
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/HTTP/Guides/Cookies
---

## summary

HTTP는 요청끼리 기억이 없으므로, 서버는 쿠키로 브라우저에 작은 값을 저장하게 하고 다음 요청마다 돌려받는다. 세션은 서버가 사용자 상태를 저장하고 그 식별자만 쿠키로 주고받는 방식이다.

## body

## 핵심
- 서버가 `Set-Cookie` 헤더로 쿠키를 주면, 브라우저는 조건이 맞는 요청마다 `Cookie` 헤더로 자동 전송한다.
- 보안 속성:
  - `HttpOnly`: 자바스크립트에서 읽을 수 없다. 토큰 탈취(XSS)를 줄인다.
  - `Secure`: HTTPS에서만 전송한다.
  - `SameSite=Strict|Lax|None`: 다른 사이트에서 시작된 요청에 쿠키를 보낼지 정한다. CSRF를 줄인다.
  - `Max-Age`·`Expires`: 수명. `Path`: 전송할 경로 범위.
- 세션 방식은 서버 메모리·저장소에 상태가 있고, JWT 방식은 토큰 자체에 정보가 있다. Refresh 토큰을 HttpOnly 쿠키에 두는 혼합 방식도 많이 쓴다.

## 주의
- 토큰을 `localStorage`에 두면 XSS 한 번에 탈취된다. 민감한 토큰은 HttpOnly 쿠키가 낫다.
- 쿠키로 인증하면 CSRF 대책(SameSite, CSRF 토큰)이 필요하다.
- 프론트와 백엔드 출처가 다르면 `credentials: "include"`와 CORS `allowCredentials`가 함께 필요하다.

## summary-beginner

쿠키는 서버가 브라우저에 채워 주는 손목 밴드 같은 거예요. 브라우저가 다음 요청마다 밴드를 보여 주면 서버가 "아까 그 사람이구나" 하고 알아봐서 로그인 상태가 이어져요.

## summary-junior

서버가 응답의 `Set-Cookie` 헤더로 값을 주면 브라우저가 저장했다가 같은 서버로 가는 요청의 `Cookie` 헤더에 담아 보낸다. `Expires`·`Max-Age`·`Domain`·`Path`·`Secure`·`HttpOnly`로 수명과 범위를 정한다.

## summary-senior

쿠키는 상태 없는 HTTP에 상태를 붙이는 가장 단순한 수단이지만, 모든 요청에 실려 가는 성능 비용과 XSS·CSRF로 인증된 세션이 탈취될 위험을 함께 진다.

## body-beginner

놀이공원 입구에서 손목 밴드를 채워 주면, 놀이기구마다 밴드만 보여 주면 되죠. 매번 표를 다시 살 필요가 없어요. 쿠키가 이 손목 밴드예요. HTTP는 요청 하나하나를 따로 처리해서 앞 요청을 기억하지 못해요. 그래서 서버가 쿠키를 건네고 브라우저가 다음 요청마다 그것을 함께 보내면, 서버는 두 요청이 같은 브라우저에서 왔다는 것을 알 수 있어요. 로그인 상태를 유지하는 것도 이 원리예요.

## 용어
- 쿠키: 서버가 브라우저에 보내 저장하게 하는 작은 데이터 조각이에요.
- 세션 관리: 로그인, 장바구니처럼 서버가 기억해야 할 정보를 다루는 일이에요. 쿠키의 대표적인 쓰임이에요.
- HttpOnly: 자바스크립트가 읽지 못하게 막는 쿠키 표시예요.
- Secure: HTTPS로 암호화된 요청에만 실어 보내라는 표시예요.

## 언제 보게 되나
로그인 기능을 만들 때, 개발자 도구의 저장소(Storage) 화면에서 쿠키 목록을 볼 때, AI가 만든 로그인 응답 코드에 `Set-Cookie`가 있을 때 만나요. 비밀번호 같은 민감한 정보는 쿠키에 넣지 않는다는 것만은 꼭 기억하세요.

## body-junior

## 순서
1. 서버가 응답에 `Set-Cookie: 이름=값`을 담아 보낸다. 한 응답에 여러 개를 둘 수 있다.
2. 브라우저가 쿠키를 저장한다.
3. 이후 같은 서버로 보내는 요청마다 저장한 쿠키를 `Cookie: a=1; b=2`처럼 한 헤더에 모아 돌려보낸다.
4. 만료된 쿠키나 `Domain`·`Path` 범위 밖의 요청에는 보내지 않는다.

## 핵심 속성
- 수명: `Expires`·`Max-Age`가 없으면 세션 쿠키라 현재 세션이 끝날 때 지워진다. 있으면 그 날짜나 기간이 지나 지워진다. 만료 시각은 서버가 아니라 클라이언트 시간 기준이다.
- `Domain`: 생략하면 현재 호스트에만 보내고 서브도메인은 빠진다. 지정하면 서브도메인이 항상 포함된다.
- `Path=/docs`면 `/docs/Web/HTTP`처럼 그 아래 경로에도 보낸다.
- `HttpOnly`면 `document.cookie`로 읽을 수 없고 서버로만 전송된다. 서버 쪽 세션 쿠키는 보통 이렇게 둔다.

## 주의
- 세션 쿠키라도 브라우저가 재시작 때 세션을 복원하면 계속 남을 수 있다. 로그아웃은 서버 쪽에서 무효화하는 흐름으로 설계한다.
- `Secure`를 붙여도 민감한 값을 쿠키에 직접 담지 않는다.
- 클라이언트에 데이터를 저장하는 게 목적이면 쿠키 대신 `localStorage`·`sessionStorage`·IndexedDB를 쓴다. 쿠키는 매 요청에 실려 가서 성능을 떨어뜨린다.

## body-senior

쿠키는 브라우저가 알아서 실어 보낸다는 점이 장점이자 약점이다. 클라이언트 코드 없이 상태가 이어지지만, 같은 이유로 공격자가 만든 요청에도 함께 실려 간다.

### 설계 대가
- 모든 요청에 실려 가므로 특히 모바일 회선에서 성능 비용이 된다. 그래서 클라이언트 저장 용도로는 Web Storage나 IndexedDB가 권장된다.
- 쿠키는 인증된 세션을 식별하는 데 쓰이므로, 가로채이면 곧바로 세션 하이재킹으로 이어진다. 흔한 경로는 소셜 공학과 XSS다.

### 위험과 대응
- XSS: 자바스크립트가 읽을 수 있는 쿠키는 `document.cookie`를 외부 주소로 보내는 코드 한 줄로 새어 나간다. 세션 쿠키에는 `HttpOnly`를 둔다.
- CSRF: 로그인 쿠키가 살아 있으면 다른 페이지에 심은 이미지 태그 하나로 송금 같은 민감한 요청이 나갈 수 있다. `SameSite`, 민감한 동작의 추가 확인, 민감한 쿠키의 짧은 수명, 입력 필터링을 함께 쓴다.
- `Domain`을 지정하면 서브도메인까지 쿠키가 퍼진다. 필요 없으면 생략해 현재 호스트로 좁힌다.

### 다른 고려
서드파티 쿠키는 광고·추적에 주로 쓰이고 차단 도구도 있다. EU처럼 기기에 정보를 저장하기 전에 사용자 동의를 요구하는 지역도 있으므로, 추적용 쿠키는 고지·동의 흐름과 함께 설계한다.

## example

```java
// Spring: Refresh 토큰을 HttpOnly 쿠키로 내려주기
ResponseCookie cookie = ResponseCookie.from("refresh_token", refreshToken)
        .httpOnly(true)
        .secure(true)
        .sameSite("Strict")
        .path("/api/auth")
        .maxAge(Duration.ofDays(14))
        .build();
return ResponseEntity.ok()
        .header(HttpHeaders.SET_COOKIE, cookie.toString())
        .body(new TokenResponse(accessToken));
```

```http
// 응답 헤더
// Set-Cookie: refresh_token=...; Path=/api/auth; Max-Age=1209600; Secure; HttpOnly; SameSite=Strict
```

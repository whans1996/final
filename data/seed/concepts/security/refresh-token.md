---
name: Refresh 토큰과 Access 토큰 재발급
category: security
difficulty: JUNIOR
reference: https://www.rfc-editor.org/rfc/rfc6749
ncs: 2001020611_25v6
prereq: JWT 기반 인증
---

## summary

Refresh 토큰은 지금 쓰는 access 토큰이 무효가 되거나 만료됐을 때 새 access 토큰을 얻는 데 쓰는 자격 증명(credentials)이다. 인가 서버(authorization server)에만 쓰고 리소스 서버(resource server)에는 보내지 않는다.

## body

## 핵심
- access 토큰은 보호된 자원(protected resource)에 접근할 때 쓰는 자격 증명(credentials)이고, refresh 토큰은 access 토큰을 얻을 때 쓰는 자격 증명이다.
- refresh 토큰 발급은 선택 사항이고 인가 서버(authorization server)의 재량이다. 발급한다면 access 토큰을 줄 때 함께 준다.
- refresh 토큰은 인가 서버에서만 쓰도록 되어 있어 리소스 서버(resource server)로는 보내지 않는다.
- 재발급은 토큰 엔드포인트에 `x-www-form-urlencoded` 형식으로 `grant_type=refresh_token`과 `refresh_token` 매개변수를 보내 요청하고(둘 다 필수), `scope`는 선택이다.

## 주의
- 재발급 요청의 `scope`에는 자원 소유자(resource owner)가 처음에 허락하지 않은 범위를 넣을 수 없다. `scope`를 빼면 원래 허락받은 범위와 같은 것으로 본다.
- 인가 서버가 새 refresh 토큰을 주면 클라이언트는 예전 refresh 토큰을 버리고 새 것으로 바꿔야 한다.
- refresh 토큰은 전송·저장 중에 기밀로 지켜야 하고, 서버 인증이 있는 TLS로만 보내야 한다.

## summary-beginner

놀이기구 앞에서 보여 주는 하루 팔찌가 access 토큰이라면, 팔찌가 끊겼을 때 매표소에서만 보여 주고 새 팔찌를 받는 회원증이 refresh 토큰이에요.

## summary-junior

클라이언트는 토큰 엔드포인트에 `grant_type=refresh_token`과 `refresh_token`을 보내고, 인가 서버는 (기밀 클라이언트라면) 클라이언트를 인증하고 refresh 토큰을 검증한 뒤 새 access 토큰을 주며 새 refresh 토큰도 줄 수 있다.

## summary-senior

refresh 토큰을 두면 access 토큰을 자원 소유자가 허락한 것보다 짧은 수명·적은 권한으로 발급할 수 있고, 재발급 요청은 인가 서버에만 보낸다. 대신 인가 서버는 refresh 토큰과 클라이언트의 묶음(binding)을 유지하고 확인해야 하며, 클라이언트 인증이 불가능하면 오용을 찾아낼 다른 수단을 두는 것이 권장된다.

## body-beginner

놀이공원을 떠올려 보세요. 놀이기구 앞에서는 하루 팔찌만 보여 주면 돼요. 팔찌가 끊어지면 매표소에 회원증을 보여 주고 새 팔찌를 받아요. 회원증은 놀이기구 앞에서는 꺼내지 않고 매표소에서만 써요. access 토큰이 팔찌, refresh 토큰이 회원증, 매표소가 인가 서버, 놀이기구가 리소스 서버예요.

## 용어
- **자격 증명**: 내가 누구인지, 무엇을 할 수 있는지 증명하는 값이에요.
- **access 토큰**: 보호된 자원에 접근할 때 쓰는 자격 증명 문자열이에요.
- **refresh 토큰**: 새 access 토큰을 받을 때 인가 서버에만 보여 주는 자격 증명 문자열이에요.
- **클라이언트**: 인가 서버에서 토큰을 받아 리소스 서버에 보호된 자원을 요청하는 애플리케이션이에요. 웹 앱이나 모바일 앱이 여기에 해당해요.
- **인가 서버(authorization server)**: 클라이언트를 인증하고 access 토큰과 refresh 토큰을 발급하는 서버예요.
- **리소스 서버(resource server)**: access 토큰을 검증하고 보호된 자원 요청을 처리하는 서버예요.
- **스코프**: 토큰으로 할 수 있는 일의 범위예요.

## 언제 보게 되나
AI가 만든 로그인 코드에 `refreshToken` 필드나 재발급용 경로가 있다면 이 흐름이에요. 그 경로에 어떤 토큰을 보내는지, 새 refresh 토큰을 받으면 예전 것을 버리는지 살펴보세요.

## body-junior

## 순서
1. 클라이언트가 인가 서버(authorization server)에 인증하며 인가 그랜트(authorization grant)를 내면, 인가 서버가 access 토큰과 refresh 토큰을 준다.
2. 클라이언트는 access 토큰을 제시하며 리소스 서버(resource server)에 보호된 자원 요청을 보낸다. access 토큰이 만료될 때까지 이 단계를 되풀이한다.
3. 토큰이 무효이면 리소스 서버가 `invalid token error`를 돌려준다. 클라이언트가 access 토큰 만료를 미리 알면 이 단계를 건너뛰고 4단계로 간다.
4. 클라이언트가 refresh 토큰을 인가 서버에 보내 새 access 토큰을 요청한다.
5. 인가 서버는 (기밀 클라이언트라면) 클라이언트를 인증하고 refresh 토큰을 검증한 뒤 새 access 토큰을 주고, 새 refresh 토큰을 함께 줄 수도 있다.

## 왜 이 순서인가
refresh 토큰은 보통 오래 쓰는 자격 증명이라 발급받은 클라이언트에 묶여 있다. 그래서 인가 서버는 기밀 클라이언트(confidential client)나 클라이언트 자격 증명을 받은 클라이언트에 클라이언트 인증을 요구하고, refresh 토큰이 인증된 그 클라이언트에게 발급된 것인지 확인한 다음에 토큰을 검증한다.

## 주의
- 검증에 실패하거나 요청이 잘못됐으면 인가 서버는 5.2절에 정한 오류 응답을 돌려준다.
- 토큰을 담은 응답에는 `Cache-Control: no-store`와 `Pragma: no-cache`를 넣어야 한다.
- 새 refresh 토큰을 발급하면 그 범위(`scope`)는 클라이언트가 요청에 담아 보낸 refresh 토큰의 범위와 같아야 한다.

## body-senior

## 설계 의도
refresh 토큰을 두면 access 토큰을 자원 소유자(resource owner)가 허락한 것보다 짧은 수명과 적은 권한으로 발급하고, 같거나 더 좁은 범위(scope)의 access 토큰을 더 받을 수 있다. refresh 토큰은 인가 서버 전용이라 리소스 서버로는 보내지 않는다. refresh 토큰은 발급받은 클라이언트에 묶여 있으므로, 인가 서버는 그 묶음(binding)을 유지하고 클라이언트 신원을 인증할 수 있을 때마다 확인해야 한다.

## 다른 선택지
- 회전(refresh token rotation): access 토큰을 재발급할 때마다 새 refresh 토큰을 주고 이전 refresh 토큰은 무효로 한다.
- 인가 서버는 새 refresh 토큰을 준 뒤 예전 refresh 토큰을 폐기할 수도 있고, 아예 refresh 토큰을 발급하지 않을 수도 있다.

## 위험
- 클라이언트 인증이 불가능하면 묶음을 확인할 수 없으므로, 인가 서버는 refresh 토큰 오용을 찾아낼 다른 수단을 두는 것이 권장된다.

## diagram
sequenceDiagram
participant C as 클라이언트
participant S as 서버
C->>S: 요청 + access 토큰
S-->>C: 401 (만료)
C->>S: refresh 토큰으로 재발급 요청
S->>S: refresh 토큰 확인
S-->>C: 새 access 토큰
C->>S: 원래 요청 다시 보냄
S-->>C: 정상 응답

## practice
- access 토큰은 짧게(분 단위), refresh 토큰은 길게(일 단위) 만든다.
- 클라이언트는 401을 받으면 한 번만 재발급을 시도하고, 실패하면 로그인 화면으로 보낸다.
- refresh 토큰은 서버에 저장해 로그아웃 때 폐기할 수 있게 한다.
- refresh 토큰은 `HttpOnly` 쿠키처럼 스크립트가 읽지 못하는 곳에 둔다.

## interview
- **Q. refresh 토큰을 왜 쓰나요?**
  - access 토큰을 짧게 해 탈취 피해를 줄이면서도 사용자가 자주 다시 로그인하지 않게 하려는 것이다.
- **Q. refresh 토큰이 탈취되면?**
  - 서버 저장소에서 폐기하고, 재발급 때마다 새 refresh 토큰으로 바꾸는 회전 방식으로 피해를 줄인다.
- **Q. 재발급 요청이 동시에 여러 개 오면?**
  - 한 번만 재발급하고 나머지는 그 결과를 기다리게 해 중복 호출을 막는다.

## example

```http
### 1) 처음 토큰 응답: access 토큰과 함께 refresh 토큰을 준다 (발급 여부는 인가 서버가 정한다)
HTTP/1.1 200 OK
Content-Type: application/json;charset=UTF-8
Cache-Control: no-store
Pragma: no-cache

{"access_token":"at-1a2b3c","token_type":"Bearer","expires_in":3600,"refresh_token":"rt-9x8y7z"}

### 2) access 토큰이 만료되면 리소스 서버가 아니라 인가 서버의 토큰 엔드포인트로 재발급을 요청한다
POST /token HTTP/1.1
Host: auth.example.com
Authorization: Basic Y2xpZW50LWlkOmNsaWVudC1zZWNyZXQ=
Content-Type: application/x-www-form-urlencoded

grant_type=refresh_token&refresh_token=rt-9x8y7z

### 3) 재발급 응답: 새 refresh 토큰이 오면 클라이언트는 rt-9x8y7z를 버리고 rt-4d5e6f로 바꾼다
HTTP/1.1 200 OK
Content-Type: application/json;charset=UTF-8
Cache-Control: no-store
Pragma: no-cache

{"access_token":"at-7g8h9i","token_type":"Bearer","expires_in":3600,"refresh_token":"rt-4d5e6f"}

### 4) 무효·만료·폐기된 refresh 토큰을 보내면
HTTP/1.1 400 Bad Request
Content-Type: application/json;charset=UTF-8
Cache-Control: no-store
Pragma: no-cache

{"error":"invalid_grant"}
```

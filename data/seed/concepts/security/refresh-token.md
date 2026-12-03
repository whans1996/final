---
name: Refresh 토큰과 Access 토큰 재발급
category: security
difficulty: JUNIOR
reference: https://www.rfc-editor.org/rfc/rfc6749
ncs: 2001020611_25v6, 2001020610_25v6
---

## summary

Refresh 토큰은 지금 쓰는 access 토큰이 무효가 되거나 만료됐을 때 새 access 토큰을 얻는 데 쓰는 자격 증명이다. 인가 서버에만 보내고 리소스 서버에는 보내지 않는다.

## body

## 핵심
- access 토큰은 보호된 자원에 접근할 때 쓰는 자격 증명이고, refresh 토큰은 access 토큰을 얻을 때 쓰는 자격 증명이다.
- refresh 토큰 발급은 선택 사항이고 인가 서버가 정한다. 발급한다면 access 토큰을 줄 때 함께 준다.
- refresh 토큰은 인가 서버에만 쓰고 리소스 서버에는 보내지 않는다.
- 재발급은 토큰 엔드포인트에 `grant_type=refresh_token`과 `refresh_token` 값을 보내 요청하고, `scope`는 선택이다.

## 주의
- 재발급 요청의 `scope`에는 자원 소유자가 처음에 허락하지 않은 범위를 넣을 수 없다. `scope`를 빼면 원래 허락받은 범위와 같은 것으로 본다.
- 인가 서버가 새 refresh 토큰을 주면 클라이언트는 예전 refresh 토큰을 버리고 새 것으로 바꿔야 한다.
- refresh 토큰은 전송·저장 중에 기밀로 지켜야 하고, 서버 인증이 있는 TLS로만 보내야 한다.

## summary-beginner

놀이기구 앞에서 보여 주는 하루 팔찌가 access 토큰이라면, 팔찌가 끊겼을 때 매표소에서만 보여 주고 새 팔찌를 받는 회원증이 refresh 토큰이에요.

## summary-junior

클라이언트는 access 토큰이 만료되면 토큰 엔드포인트에 `grant_type=refresh_token`과 refresh 토큰을 보내고, 인가 서버는 클라이언트 인증과 토큰 검증 뒤 새 access 토큰(선택적으로 새 refresh 토큰)을 준다.

## summary-senior

access 토큰을 짧은 수명과 좁은 권한으로 두고 재발급은 인가 서버만 맡게 역할을 나눴다. 대신 인가 서버는 refresh 토큰과 클라이언트의 묶음을 유지하고 검증해야 하며, 클라이언트를 인증할 수 없으면 오용을 다른 방법으로 찾아야 한다.

## body-beginner

놀이공원을 떠올려 보세요. 놀이기구 앞에서는 하루 팔찌만 보여 주면 돼요. 팔찌가 끊어지면 매표소에 회원증을 보여 주고 새 팔찌를 받아요. 회원증은 놀이기구 앞에서는 꺼내지 않고 매표소에서만 써요. access 토큰이 팔찌, refresh 토큰이 회원증, 매표소가 인가 서버, 놀이기구가 리소스 서버예요.

## 용어
- **access 토큰**: 보호된 자원(API)에 접근할 때 보여 주는 문자열이에요.
- **refresh 토큰**: 새 access 토큰을 받을 때만 쓰는 문자열이에요.
- **클라이언트**: 토큰을 받아 쓰는 애플리케이션이에요. 웹 앱이나 모바일 앱이 여기에 해당해요.
- **인가 서버**: 토큰을 발급하는 서버예요.
- **리소스 서버**: 보호된 자원을 가지고 access 토큰을 받아 확인하는 서버예요. 인가 서버와 같은 서버일 수도 있어요.
- **스코프(scope)**: 토큰으로 할 수 있는 일의 범위예요.

## 언제 보게 되나
AI가 만든 로그인 코드에 `refreshToken` 필드나 재발급용 경로가 있다면 이 흐름이에요. 그 경로에 어떤 토큰을 보내는지, 새 refresh 토큰을 받으면 예전 것을 버리는지 살펴보세요.

## body-junior

## 순서
1. 클라이언트가 인가 서버에 인가 그랜트를 내고 인증하면, 인가 서버가 access 토큰과 refresh 토큰을 준다.
2. 클라이언트는 access 토큰으로 리소스 서버에 요청한다. 토큰이 만료될 때까지 이 단계를 되풀이한다.
3. 만료된 토큰이면 리소스 서버가 invalid token 오류를 돌려준다. 클라이언트가 만료를 미리 알면 이 단계를 건너뛴다.
4. 클라이언트가 refresh 토큰을 인가 서버에 보내 새 access 토큰을 요청한다.
5. 인가 서버는 클라이언트를 인증하고 refresh 토큰을 검증한 뒤 새 access 토큰을 주고, 새 refresh 토큰을 함께 줄 수도 있다.

## 왜 이 순서인가
refresh 토큰은 발급받은 클라이언트에 묶여 있다. 그래서 인가 서버는 기밀 클라이언트나 자격 증명을 받은 클라이언트에 클라이언트 인증을 요구하고, refresh 토큰이 그 클라이언트에게 발급된 것인지 확인한 다음에 토큰을 검증한다.

## 주의
- refresh 토큰이 무효·만료·폐기됐거나 다른 클라이언트에 발급된 것이면 오류 코드 `invalid_grant`로 응답한다.
- 토큰을 담은 응답에는 `Cache-Control: no-store`와 `Pragma: no-cache`를 넣어야 한다.
- 새 refresh 토큰을 발급하면 그 범위는 클라이언트가 보낸 refresh 토큰의 범위와 같아야 한다.

## body-senior

## 설계 의도
refresh 토큰을 두면 access 토큰을 자원 소유자가 허락한 것보다 짧은 수명과 적은 권한으로 발급할 수 있다. refresh 토큰은 인가 서버와만 오가므로 리소스 서버는 이를 다룰 필요가 없다. 대가로 인가 서버는 refresh 토큰과 클라이언트 사이의 묶음을 유지하고, 클라이언트를 인증할 수 있을 때마다 그 묶음을 확인해야 한다.

## 다른 선택지
- 회전(rotation): 재발급 응답마다 새 refresh 토큰을 주고 이전 것은 무효로 하되 보관해 둔다. 탈취된 토큰을 공격자와 정상 클라이언트가 둘 다 쓰면 한쪽이 무효 토큰을 내게 되어 인가 서버가 침해를 알아챈다.
- 인가 서버는 재발급 뒤 예전 refresh 토큰을 폐기할 수도 있고, 아예 refresh 토큰을 발급하지 않을 수도 있다.

## 위험
- 클라이언트 인증이 불가능한 클라이언트는 묶음 확인으로 도용을 막기 어렵다. 이때 인가 서버는 refresh 토큰 오용을 찾아낼 다른 수단을 두어야 한다.
- refresh 토큰은 권한 없는 쪽이 만들거나 고치거나 추측할 수 없어야 한다.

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

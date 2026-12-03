---
name: WebSocket 양방향 통신
category: cs
difficulty: JUNIOR
reference: https://www.rfc-editor.org/rfc/rfc6455
---

## summary

WebSocket은 HTTP Upgrade 요청으로 시작해, 하나의 TCP 연결 위에서 클라이언트와 서버가 서로 원할 때 메시지를 보내는 양방향 프로토콜이다. 메시지는 프레임으로 나뉘고, Close 프레임을 주고받아 닫는다.

## body

## 핵심
- 클라이언트는 `Upgrade: websocket`, `Connection: Upgrade`, `Sec-WebSocket-Key`, `Sec-WebSocket-Version: 13`을 담은 GET을 보내고, 서버는 `101 Switching Protocols`와 `Sec-WebSocket-Accept`로 답한다. 101이 아닌 응답은 핸드셰이크가 끝나지 않았다는 뜻이고 HTTP 의미가 그대로 적용된다.
- 핸드셰이크가 끝나면 양쪽이 상대와 상관없이 원할 때 데이터를 보낸다.
- 메시지는 하나 이상의 프레임으로 이루어진다. 데이터 프레임은 Text(0x1, UTF-8)와 Binary(0x2), 제어 프레임은 Close(0x8)·Ping(0x9)·Pong(0xA)이다.
- URI 스킴은 `ws`(기본 포트 80)와 TLS 위의 `wss`(기본 포트 443)다.
- 닫을 때는 한쪽이 Close 프레임을 보내고 상대가 Close로 답한 뒤 TCP 연결을 닫는다. 정상 종료 코드는 1000이다.

## 주의
- 클라이언트가 서버로 보내는 프레임은 모두 마스킹해야 하고, 서버는 마스킹되지 않은 프레임을 받으면 연결을 닫아야 한다. 서버가 보내는 프레임은 마스킹하지 않는다.
- 중간 장치가 프레임을 합치거나 나눌 수 있으므로, 프레임 경계에 기대는 대신 메시지 단위로 처리한다.
- 특정 사이트에서만 쓰는 서버는 `Origin` 헤더가 기대한 출처인지 확인하고, 아니면 403으로 핸드셰이크를 거절하기를 권한다.

## summary-beginner

WebSocket은 서버와 전화를 연결해 두는 것과 같아요. 한 번 연결하면 끊을 때까지 브라우저와 서버가 서로 원할 때 바로 말을 걸 수 있어서, 채팅이나 게임처럼 실시간으로 주고받는 기능에 써요.

## summary-junior

`Upgrade: websocket` 요청에 서버가 `101 Switching Protocols`와 `Sec-WebSocket-Accept`로 답하면 연결이 열린다. 이후 Text·Binary 데이터 프레임과 Close·Ping·Pong 제어 프레임을 주고받는다.

## summary-senior

WebSocket은 HTTP 포트·프록시 같은 기존 인프라와 공존하려고 HTTP Upgrade로 시작하고, 그 뒤에는 TCP에 가까운 최소한의 프레이밍만 둔다. 메시지 형식이나 메타데이터 같은 상위 규칙은 애플리케이션이 그 위에 직접 얹어야 한다.

## body-beginner

보통의 HTTP는 문자 메시지와 비슷해요. 물어볼 때마다 새로 보내고, 답을 받으면 대화가 끝나요. 서버에 새 소식이 생겼는지 알려면 브라우저가 "새 소식 있어요?"를 계속 물어봐야 해요. 이렇게 계속 물어보는 방식을 폴링이라고 해요.

WebSocket은 전화와 비슷해요. 처음에 "전화로 바꿔도 될까요?"라고 HTTP로 물어보고, 서버가 "좋아요"(101)라고 답하면 그때부터 끊을 때까지 양쪽이 아무 때나 말할 수 있어요. 끊을 때도 "이제 끊을게요", "네, 끊어요" 하고 인사를 주고받아요.

## 용어
- **양방향**: 클라이언트와 서버가 서로에게 먼저 보낼 수 있다는 뜻이에요.
- **폴링**: 새 데이터가 있는지 클라이언트가 반복해서 물어보는 방식이에요.
- **핸드셰이크**: 연결을 시작하거나 끝낼 때 주고받는 약속된 인사예요.
- **업그레이드**: HTTP로 시작한 연결을 다른 프로토콜로 바꾸자고 요청하는 일이에요.
- **프레임**: WebSocket이 데이터를 실어 보내는 한 덩어리예요.

채팅, 게임, 주식 시세, 여러 사람이 동시에 편집하는 화면을 만들 때 만나게 되고, 개발자 도구 네트워크 탭에서 상태가 101인 요청으로 보여요.

## body-junior

## 순서
1. 클라이언트가 `GET /chat HTTP/1.1`에 `Upgrade: websocket`, `Connection: Upgrade`, 연결마다 무작위로 고른 16바이트를 base64로 바꾼 `Sec-WebSocket-Key`, `Sec-WebSocket-Version: 13`을 담아 보낸다. 브라우저 클라이언트는 `Origin`도 보낸다.
2. 서버는 키 뒤에 정해진 GUID `258EAFA5-E914-47DA-95CA-C5AB0DC85B11`을 붙여 SHA-1 해시를 구하고, base64로 인코딩해 `Sec-WebSocket-Accept`로 돌려준다. 상태 코드는 101이다.
3. 이후 양쪽이 프레임을 보낸다. 클라이언트는 프레임마다 새로 고른 예측 불가능한 32비트 마스킹 키로 payload를 XOR 마스킹한다.
4. 닫을 때는 상태 코드(예: 1000)와 이유를 담은 Close 프레임을 보내고, 받은 쪽도 Close로 답한 뒤 TCP 연결을 닫는다.

## 왜 이 순서인가
핸드셰이크가 HTTP Upgrade 요청 모양이라 HTTP 서버와 같은 포트를 쓸 수 있다. 서버가 키로 계산한 Accept 값은 핸드셰이크를 실제로 읽었다는 증명이라, HTML 폼처럼 WebSocket 클라이언트가 아닌 곳에서 온 요청으로는 연결이 맺어지지 않는다. Close 프레임을 따로 주고받는 것은 프록시 같은 중간 장치가 있으면 TCP 종료만으로는 끝까지 믿을 수 없기 때문이다.

## 주의
- Close를 보낸 뒤에는 데이터 프레임을 더 보내지 말고 상대의 Close만 기다린다.
- Ping을 받으면 같은 데이터를 담은 Pong으로 답해야 한다. Ping은 keepalive나 상대가 살아 있는지 확인하는 데 쓸 수 있다.
- 제어 프레임의 payload는 125바이트 이하이고 나눠 보낼 수 없다.

## body-senior

RFC 6455는 WebSocket을 웹의 제약 안에서 가능한 한 날것의 TCP를 스크립트에 내주는 프로토콜로 설명한다. 프레이밍은 스트림을 프레임으로 바꾸고 텍스트와 바이너리를 구분하는 최소한만 두고, 메타데이터는 애플리케이션이 위에 얹는다. 기존 HTTP 포트와 프록시를 그대로 쓰려고 Upgrade 핸드셰이크를 택했고, 그 때문에 생기는 복잡함은 감수했다. 대체하려던 대상은 HTTP 폴링으로, 클라이언트마다 여러 TCP 연결이 필요하고 메시지마다 HTTP 헤더가 붙는 부담이 있었다.

## 고르는 기준
- 서버에서 클라이언트로 한 방향 푸시만 필요하면 일반 HTTP 응답을 쓰는 SSE(web/sse 카드)를 먼저 검토하는 편이 좋다. 클라이언트도 같은 연결로 수시로 보내야 하는 채팅·게임·동시 편집처럼 양방향이 필요할 때 WebSocket을 고른다.
- 로드 밸런서와 여러 서버가 있는 구성에서는 WebSocket 전용 호스트를 HTTP 서버와 따로 두는 편이 관리하기 쉬울 수 있다고 RFC가 적는다.

## 위험
- 거대한 프레임 하나나 끝없는 조각 메시지로 상대 메모리를 고갈시킬 수 있으므로 프레임 크기와 재조립한 메시지 크기에 한도를 둔다.
- 브라우저가 아닌 클라이언트는 `Origin`을 마음대로 보낼 수 있다. 인증은 쿠키·HTTP 인증·TLS 인증처럼 일반 HTTP 서버가 쓰는 방식으로 따로 해야 한다.
- 기밀성과 무결성은 TLS 위(`wss`)에서만 얻는다.

## example

```text
# 1) 여는 핸드셰이크: HTTP Upgrade 요청 (RFC 6455 1.2절 예시 값)
GET /chat HTTP/1.1
Host: server.example.com
Upgrade: websocket
Connection: Upgrade
Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==
Origin: http://example.com
Sec-WebSocket-Version: 13

HTTP/1.1 101 Switching Protocols
Upgrade: websocket
Connection: Upgrade
Sec-WebSocket-Accept: s3pPLMBiTxaQ9kYGzzhZRbK+xOo=
# Accept = base64( SHA-1( Key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11" ) )

# 2) 데이터 전송: 양쪽이 아무 때나 프레임을 보낸다
클라이언트                                    서버
  | --- Text "안녕" (마스킹됨) -------------> |
  | <-- Text "새 메시지 도착" (마스킹 없음) -- |   서버가 먼저 보낼 수 있다
  | <-- Ping --------------------------------- |
  | --- Pong (Ping과 같은 데이터) -----------> |

# 3) 닫는 핸드셰이크
  | --- Close 1000 (정상 종료) --------------> |   이후 데이터 프레임을 보내지 않는다
  | <-- Close 1000 --------------------------- |
  (서버가 TCP 연결을 닫는다)

# 101이 아닌 응답(예: Origin이 허용되지 않음 → 403)이면 WebSocket 연결은 열리지 않는다
```

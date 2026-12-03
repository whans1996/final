---
name: WebSocket 양방향 통신
category: cs
difficulty: JUNIOR
reference: https://www.rfc-editor.org/rfc/rfc6455
---

## summary

WebSocket은 HTTP 업그레이드 요청(`HTTP Upgrade request`)으로 핸드셰이크한 뒤, 양쪽이 각자 원할 때 데이터를 보내는(`send data at will`) 양방향(`two-way`) 채널을 여는 프로토콜이다. 메시지는 하나 이상의 프레임(`frames`)으로 이루어지고, Close 프레임을 주고받아 닫는다.

## body

## 핵심
- 클라이언트는 `Upgrade: websocket`, `Connection: Upgrade`, `Sec-WebSocket-Key`, `Sec-WebSocket-Version: 13`을 담은 GET을 보내고, 서버는 `101 Switching Protocols`와 `Sec-WebSocket-Accept`로 답한다. 101이 아닌 응답은 핸드셰이크가 끝나지 않았다는 뜻이고 HTTP 의미가 그대로 적용된다.
- 프로토콜은 핸드셰이크와 데이터 전송 두 부분(`two parts`)으로 되어 있어, 핸드셰이크가 성공하면 데이터 전송(`data transfer`)이 시작되고, 양쪽이 상대와 상관없이(`independently`) 원할 때 데이터를 보낸다.
- 메시지(`message`)는 하나 이상의 프레임(`frames`)으로 이루어진다. 프레임은 UTF-8 텍스트(`textual data`), 바이너리(`binary data`), 연결 종료 같은 프로토콜 수준 신호를 담는 제어 프레임(`control frames`)으로 나뉜다.
- 닫을 때는 한쪽이 Close 프레임으로 종료 핸드셰이크(`closing handshake`)를 시작하고, 상대가 Close로 답하면 처음 보낸 쪽이 연결을 닫는다(`closes the connection`).

## 주의
- 클라이언트는 서버로 보내는 프레임을 모두 마스킹해야 하고(`MUST mask all frames`), 서버는 마스킹되지 않은 프레임(`not masked`)을 받으면 연결을 닫아야 한다. 서버는 클라이언트로 보내는 프레임을 마스킹하지 않는다(`MUST NOT mask`).
- 조각난 메시지는 중간 장치(`intermediary`)가 합치거나 나눌 수 있으므로(`coalesced or split`), 프레임 경계에 기대기보다 메시지 단위로 처리하기를 권한다.
- 특정 사이트에서만 쓰는 서버는 `Origin` 헤더가 기대한 출처인지 확인하고, 아니면 403으로 핸드셰이크를 거절하기를 권한다.

## summary-beginner

WebSocket은 서버와 전화를 연결해 두는 것과 같아요. 한 번 연결하면 끊을 때까지 브라우저와 서버가 서로 원할 때 바로 말을 걸 수 있어서, 채팅이나 게임처럼 실시간으로 주고받는 기능에 써요.

## summary-junior

`Upgrade: websocket` 요청에 서버가 `101 Switching Protocols`와 `Sec-WebSocket-Accept`로 답하면 연결이 열린다. 이후 텍스트·바이너리 데이터 프레임과 Close·Ping·Pong 같은 제어 프레임(`control frames`)을 주고받는다.

## summary-senior

WebSocket은 HTTP 서버 소프트웨어·중간 장치와 호환되게(`compatible with HTTP-based server-side software and intermediaries`) HTTP Upgrade로 시작해 한 포트를 HTTP와 함께 쓰고, 그 뒤에는 최소한의 프레이밍(`minimal framing`)만 둔다. 메타데이터(`metadata`)는 애플리케이션이 그 위에 얹는다(`layered on top`).

## body-beginner

보통의 HTTP는 문자 메시지와 비슷해요. 물어볼 때마다 새로 보내고, 답을 받으면 대화가 끝나요. 서버에 새 소식이 생겼는지 알려면 브라우저가 "새 소식 있어요?"를 계속 물어봐야 해요. 이렇게 계속 물어보는 방식을 폴링이라고 해요.

WebSocket은 전화와 비슷해요. 처음에 "전화로 바꿔도 될까요?"라고 HTTP로 물어보고, 서버가 "좋아요"(101)라고 답하면 그때부터 끊을 때까지 양쪽이 아무 때나 말할 수 있어요. 끊을 때도 "이제 끊을게요", "네, 끊어요" 하고 인사를 주고받아요.

## 용어
- **양방향**: 클라이언트와 서버가 서로에게 먼저 보낼 수 있다는 뜻이에요.
- **폴링**: 새 데이터가 있는지 클라이언트가 반복해서 물어보는 방식이에요.
- **핸드셰이크**: 연결을 시작하거나 끝낼 때 주고받는 약속된 인사예요.
- **업그레이드**(`Upgrade`): HTTP로 시작한 연결을 다른 프로토콜로 바꾸자고 요청하는 일로, WebSocket의 여는 핸드셰이크가 이 HTTP 업그레이드 요청 모양이에요.
- **프레임**(`frame`): 개념상 단위(`conceptual units`)인 메시지를 이루는 한 덩어리로, 메시지 하나는 프레임 하나 이상으로 이루어져요.

채팅처럼 실시간으로 주고받는 화면을 만들 때 만나게 되고, 서버의 핸드셰이크 응답 첫 줄이 `HTTP/1.1 101 Switching Protocols`라서 개발자 도구 네트워크 탭에서 상태가 101인 요청으로 보여요.

## body-junior

## 순서
1. 클라이언트가 `GET /chat HTTP/1.1`에 `Upgrade: websocket`, `Connection: Upgrade`, `Sec-WebSocket-Key`, `Sec-WebSocket-Version: 13`을 담아 HTTP 업그레이드 요청(`HTTP Upgrade request`)을 보낸다. 브라우저 클라이언트는 `Origin`도 보낸다.
2. 서버는 키 뒤에 정해진 GUID `258EAFA5-E914-47DA-95CA-C5AB0DC85B11`을 붙여 SHA-1 해시를 구하고, base64로 인코딩해 `Sec-WebSocket-Accept`로 돌려준다. 상태 코드는 101이다.
3. 핸드셰이크가 성공하면 데이터 전송(`data transfer`)이 시작되고 양쪽이 프레임을 보낸다. 클라이언트는 TLS 위에서도 보내는 프레임을 모두 마스킹한다.
4. 닫을 때는 한쪽이 Close 프레임을 보내고, 받은 쪽이 아직 보내지 않았다면 Close로 답하며(`sends a Close frame in response`), 그 응답을 받은 처음 쪽이 연결을 닫는다.

## 왜 이 순서인가
핸드셰이크가 HTTP Upgrade 요청 모양이라 HTTP 서버와 같은 포트를 쓸 수 있다. 서버가 키로 계산한 Accept 값은 핸드셰이크를 실제로 읽었다는 증명이라, HTML 폼처럼 WebSocket 클라이언트가 아닌 곳에서 온 요청으로는 연결이 맺어지지 않는다. Close 프레임을 따로 주고받는 것은 TCP 종료 핸드셰이크(`FIN/ACK`)가 가로채는 프록시(`intercepting proxies`) 같은 중간 장치가 있으면 종단 간(`end-to-end`)에 늘 믿을 만하지 않기 때문이다.

## 주의
- Close 프레임을 보낸 쪽은 더 이상 데이터를 보내지 않고(`does not send any further data`), Close를 받은 쪽은 그 뒤에 오는 데이터를 버린다(`discards`).
- Ping을 받으면 같은 데이터를 담은 Pong으로 답해야 하고, Ping은 keepalive 용도로도 쓸 수 있다.

## body-senior

RFC 6455는 WebSocket을 최소한의 프레이밍(`minimal framing`) 원칙으로 설계했다고 설명한다. 프레이밍은 스트림 기반을 프레임 기반으로 바꾸고(`frame-based instead of stream-based`) 유니코드 텍스트와 바이너리 프레임을 구분하는 것뿐이고, 메타데이터는 애플리케이션이 위에 얹는다. 여는 핸드셰이크는 HTTP 서버 소프트웨어와 중간 장치(`intermediaries`)와 호환되게 HTTP Upgrade 요청 모양을 택해, HTTP 클라이언트와 WebSocket 클라이언트가 한 포트(`single port`)를 같이 쓸 수 있게 했다.

## 고르는 기준
- 서버에서 클라이언트로 한 방향 푸시만 필요하면 일반 HTTP 응답을 쓰는 SSE(web/sse 카드)를 먼저 검토하는 편이 좋다. 클라이언트도 같은 연결로 수시로 보내야 하는 채팅·게임·동시 편집처럼 양방향이 필요할 때 WebSocket을 고른다.

## 위험
- 클라이언트 프레임 마스킹은 가로채는 프록시 같은 네트워크 중간 장치를 혼란시키지 않고 보안상 이유를 지키려는 규칙이라, 서버는 마스킹 안 된 프레임을 받으면 1002(`protocol error`) 상태 코드로 Close 프레임을 보낼 수 있다.
- 브라우저가 아닌 클라이언트는 `Origin`을 마음대로 보낼 수 있다. `Origin`은 웹 브라우저의 스크립트가 권한 없이 교차 출처로 서버를 쓰는 것(`unauthorized cross-origin use`)을 막는 용도라, 클라이언트 인증은 따로 준비해야 한다.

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

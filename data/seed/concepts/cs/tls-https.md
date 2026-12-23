---
name: HTTPS와 TLS 핸드셰이크
category: cs
difficulty: SENIOR
reference: https://www.rfc-editor.org/rfc/rfc8446
ncs: 2001020232_23v5, 2001020611_25v6, 2001020614_25v6
prereq: TCP와 UDP, HTTP 메시지 구조 (요청 줄·헤더·본문)
---

## summary

HTTPS는 HTTP를 TLS 위에서 보내는 방식이다. TLS 1.3(RFC 8446)은 핸드셰이크로 서버를 인증하고 키를 합의한 뒤, 그 키로 레코드를 암호화해 도청·변조를 막는다.

## body

## 핵심
- TLS는 두 끝점 사이에 **인증**(서버는 항상, 클라이언트는 선택), **기밀성**(끝점만 데이터를 볼 수 있음), **무결성**(변조하면 들킴)을 제공한다.
- 핸드셰이크는 키 교환 → 서버 매개변수 → 인증의 세 단계다. 클라이언트가 `ClientHello`에 `key_share`를 담아 보내고, 서버가 `ServerHello`로 답한 뒤 `EncryptedExtensions`, `Certificate`, `CertificateVerify`, `Finished`를 보낸다.
- TLS 1.3에서는 `ServerHello` 이후의 핸드셰이크 메시지가 모두 암호화된다.
- 키 교환 방식은 (EC)DHE, PSK 단독, PSK + (EC)DHE 세 가지다. 공개키 기반 교환은 전방 비밀성을 준다.
- TLS는 응용 프로토콜과 독립적이라 HTTP 같은 상위 프로토콜이 그대로 얹힌다.

## 주의
- `Secure` 쿠키, OAuth2 리다이렉트처럼 HTTPS를 전제로 한 기능은 HTTP로 띄운 개발 환경과 동작이 다를 수 있다.
- 0-RTT 조기 데이터는 연결 사이의 재전송(replay)을 막아 주지 않는다. 상태를 바꾸는 요청에 쓰지 않는다.
- 인증서 검증을 끄는 코드(모든 인증서 신뢰)는 TLS의 인증을 통째로 없앤다. AI가 "SSL 오류 해결"로 제안하는 경우가 있으니 받아들이지 않는다.

## summary-beginner

HTTPS는 편지를 자물쇠 달린 상자에 넣어 보내는 것과 같아요. 처음에 서로 확인하고 열쇠를 정하는 인사(핸드셰이크)를 한 뒤, 그 열쇠로 잠근 내용만 주고받아요.

## summary-junior

TLS 1.3 핸드셰이크는 `ClientHello`(`key_share`) → `ServerHello` → `EncryptedExtensions` → `Certificate` → `CertificateVerify` → `Finished` 순으로 서버를 인증하고 트래픽 키를 만든다.

## summary-senior

TLS 1.3은 정적 RSA·압축·재협상을 없애고 AEAD만 남겨 선택지를 줄이는 대신 안전한 기본값을 얻었다. 0-RTT는 왕복을 줄이는 대가로 재전송 방어와 전방 비밀성을 포기한다.

## body-beginner

친구에게 비밀 편지를 보낸다고 해 볼게요. 우체국 직원이 열어 볼 수 있으니 자물쇠 달린 상자에 넣고 싶어요. 그런데 열쇠를 어떻게 나눠 갖죠? HTTPS는 처음에 서로 몇 번 메시지를 주고받으며, 상대가 진짜 그 사이트인지 확인하고 둘만 아는 열쇠를 만들어요. 그 뒤로는 그 열쇠로 잠근 내용만 오가요.

그래서 중간에서 누군가 데이터를 엿봐도 내용을 읽을 수 없고, 몰래 바꾸면 받는 쪽이 알아채요.

## 용어
- **HTTPS**: HTTP 통신을 TLS로 보호한 것이에요. 주소가 `https://`로 시작해요.
- **TLS**: 통신을 암호화하고 상대를 확인하는 약속(프로토콜)이에요.
- **핸드셰이크**: 본격적인 대화 전에 인증하고 열쇠를 정하는 인사 과정이에요.
- **인증서**: "이 서버가 진짜 이 사이트예요"를 증명하는 전자 신분증이에요.

로그인 폼을 만들 때, 배포한 사이트에 자물쇠 표시가 없거나 "안전하지 않음" 경고가 뜰 때 만나게 돼요.

## body-junior

## 순서
1. **키 교환**: 클라이언트가 `ClientHello`에 지원 버전(`supported_versions`), 암호 스위트, `key_share`를 담아 보낸다. 서버가 고른 매개변수와 자신의 `key_share`를 `ServerHello`로 돌려준다. 이 시점부터 양쪽이 핸드셰이크 트래픽 키를 계산할 수 있다.
2. **서버 매개변수**: 서버가 `EncryptedExtensions`(암호화됨)로 나머지 확장을 알린다. 클라이언트 인증이 필요하면 `CertificateRequest`도 보낸다.
3. **인증**: 서버가 `Certificate`, 개인키로 서명한 `CertificateVerify`, 핸드셰이크 전체에 대한 MAC인 `Finished`를 보낸다. 클라이언트도 `Finished`로 마무리한다.
4. 이후 애플리케이션 데이터(HTTP 요청·응답)는 레코드 프로토콜이 핸드셰이크로 만든 키로 보호한다.

## 왜 이 순서인가
키를 먼저 합의해야 그 뒤 메시지(인증서 포함)를 암호화할 수 있고, `Finished`는 앞의 모든 메시지를 묶어 확인하므로 맨 끝에 와야 중간에 바뀐 메시지를 잡아낸다.

## 주의
- 클라이언트의 `key_share`가 서버가 받아들일 그룹과 맞지 않으면 서버는 `HelloRetryRequest`로 다시 보내라고 한다. 왕복이 한 번 늘어난다.
- 프로토콜 오류는 경고(alert)와 함께 연결을 끊는다. 순서가 어긋난 메시지는 `unexpected_message` 경고가 된다.

## body-senior

## 설계 의도와 대가
TLS 1.3은 정적 RSA·정적 Diffie-Hellman 암호 스위트, 압축, 재협상을 없애고 대칭 알고리즘을 AEAD로 한정했다. 협상할 선택지를 줄여 잘못된 설정의 여지를 없애는 쪽을 택한 것이다. `ServerHello` 뒤 메시지를 모두 암호화해 인증서 같은 정보도 노출을 줄였다.

## 다른 선택지와 기준
- **(EC)DHE**: 공개키 기반 교환으로 전방 비밀성을 준다. 기본값으로 둔다.
- **PSK 재개**: 이전 핸드셰이크에서 만든 키로 다음 연결을 빠르게 연다. PSK 단독 모드는 애플리케이션 데이터의 전방 비밀성을 잃으므로, 필요하면 PSK + (EC)DHE를 쓴다.
- **0-RTT**: 클라이언트가 첫 비행(first flight)에 데이터를 보낼 수 있어 지연이 준다. 대신 연결 간 재전송을 막는 보장이 없고 전방 비밀성도 없다. 멱등한 읽기 요청처럼 다시 실행돼도 괜찮은 것만 허용한다.

## 위험
- 서버 인증은 인증서와 `CertificateVerify` 서명에 기댄다. 검증을 끄면 기밀성이 있어도 상대가 누구인지 모르는 연결이 된다.
- 클라이언트 인증은 선택이므로, 사용자 식별은 여전히 애플리케이션(세션·JWT)이 맡는다.

## example

```text
# TLS 1.3 전체 핸드셰이크 (RFC 8446 2절 흐름을 단순화)
#   {} = 핸드셰이크 트래픽 키로 보호   [] = 애플리케이션 트래픽 키로 보호

클라이언트                                         서버
ClientHello
  + key_share
  + supported_versions
  + server_name (SNI)        -------->
                                                  ServerHello
                                                    + key_share
                                                  {EncryptedExtensions}
                                                  {CertificateRequest*}
                                                  {Certificate}
                                                  {CertificateVerify}
                             <--------            {Finished}
{Certificate*}
{CertificateVerify*}
{Finished}                   -------->
[GET /api/me HTTP/1.1]       <------->            [HTTP/1.1 200 OK]

# * 는 서버가 클라이언트 인증을 요구할 때만
# key_share가 맞지 않으면: ClientHello → HelloRetryRequest → ClientHello(다시) → ...
# 0-RTT: 이전 연결의 PSK로 ClientHello와 함께 (early data)를 보낸다 → 재전송 방어 없음
```

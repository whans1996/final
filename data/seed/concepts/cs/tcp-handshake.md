---
name: TCP 연결 수립과 종료 (3-way·4-way 핸드셰이크)
category: cs
difficulty: JUNIOR
reference: https://www.rfc-editor.org/rfc/rfc9293.html
ncs: 2001020232_23v5
prereq: TCP와 UDP
---

## summary

TCP 연결은 SYN·SYN-ACK·ACK 세 번으로 열고, 양쪽이 각자 FIN을 보내고 ACK를 받는 네 번으로 닫는다. 연결마다 상태(`LISTEN`·`ESTABLISHED`·`CLOSE-WAIT`·`TIME-WAIT` 등)가 바뀌므로, 서버에 쌓인 상태를 보면 어느 쪽이 연결을 제대로 닫지 않았는지 알 수 있다.

## body

## 핵심
- RFC 9293은 연결 상태를 `LISTEN`, `SYN-SENT`, `SYN-RECEIVED`, `ESTABLISHED`, `FIN-WAIT-1`, `FIN-WAIT-2`, `CLOSE-WAIT`, `CLOSING`, `LAST-ACK`, `TIME-WAIT`로 나누고, 연결 정보(TCB)가 없는 상태를 `CLOSED`라고 부른다.
- 열기: 서버는 `LISTEN`에서 기다리고, 클라이언트가 SYN을 보내면 `SYN-SENT`, 서버가 SYN-ACK로 답하면 `SYN-RECEIVED`, 마지막 ACK가 오가면 둘 다 `ESTABLISHED`가 된다.
- 닫기: 먼저 닫는 쪽이 FIN을 보내고(`FIN-WAIT-1`→`FIN-WAIT-2`), 받은 쪽은 `CLOSE-WAIT`에서 자기 애플리케이션이 닫기를 기다린다. 그쪽도 FIN을 보내면 `LAST-ACK`를 거쳐 닫히고, 먼저 닫은 쪽은 `TIME-WAIT`에 남는다.
- 닫기는 방향마다 따로다. FIN을 보낸 쪽도 상대가 아직 보내는 데이터는 계속 받을 수 있다(half-close).

## 주의
- `TIME-WAIT`는 2×MSL 동안 유지해야 한다. RFC 9293은 MSL을 2분으로 잡는다.
- 서버에 `CLOSE-WAIT`가 계속 늘면 상대는 이미 닫았는데 우리 프로그램이 소켓을 닫지 않고 있다는 뜻이다.

## summary-beginner

TCP는 통화를 시작할 때 "여보세요", "네 들려요", "좋아요" 세 번 확인하고, 끊을 때는 양쪽이 각자 "저는 할 말 끝났어요"와 "알겠어요"를 주고받아 네 번에 걸쳐 끊어요.

## summary-junior

열기는 SYN → SYN-ACK → ACK, 닫기는 FIN → ACK가 양방향으로 한 번씩이다. 먼저 닫은 쪽은 `TIME-WAIT`에서 2×MSL을 기다리고, 상대 FIN을 받은 쪽은 자기 애플리케이션이 `close()`할 때까지 `CLOSE-WAIT`에 머문다.

## summary-senior

TIME-WAIT은 마지막 ACK가 사라졌을 때 상대의 FIN 재전송에 답하고, 이전 연결의 늦게 온 세그먼트가 같은 주소·포트 쌍의 새 연결에 섞이지 않게 하는 비용이다. 시작 순서 번호를 밖에서 추측할 수 없게 고르는 것도 같은 목적과 보안을 함께 노린다.

## body-beginner

TCP 연결은 전화 통화와 비슷해요. 처음에는 서로 들리는지 확인해야 말을 시작할 수 있어요. 그래서 "여보세요(SYN)", "네, 들려요. 저도 여보세요(SYN-ACK)", "네, 들려요(ACK)" 세 번을 주고받고 나서야 데이터를 보내요.

끊을 때는 한 번에 끊지 않아요. 한쪽이 "저는 할 말 다 했어요(FIN)"라고 하면 상대는 "알겠어요(ACK)"라고 답해요. 그래도 상대는 아직 할 말이 남았을 수 있어서, 남은 말을 다 하고 나서 자기도 "저도 끝났어요(FIN)"라고 해요. 그러면 처음 쪽이 "알겠어요(ACK)"로 마무리해요. 그래서 끊을 때는 네 번이에요.

## 용어
- **SYN**: 연결을 시작하자는 신호예요. 내가 쓸 번호의 시작값도 함께 알려요.
- **ACK**: "여기까지 받았어요"라는 확인이에요.
- **FIN**: "저는 더 보낼 데이터가 없어요"라는 신호예요.
- **상태**: 연결이 지금 어느 단계에 있는지 가리키는 이름이에요. `ESTABLISHED`는 연결이 열려 데이터를 주고받는 중이라는 뜻이에요.

## 언제 보게 되나
서버가 꺼져 있어 접속이 거절되거나, 운영 서버에서 연결 상태 목록을 볼 때 이 이름들이 나와요.

## body-junior

## 순서
1. 서버 소켓이 `listen` 상태로 기다린다(`LISTEN`).
2. 클라이언트가 시작 순서 번호를 담은 SYN을 보낸다(`SYN-SENT`).
3. 서버가 자기 시작 순서 번호를 담은 SYN과 클라이언트 SYN에 대한 ACK를 한 세그먼트로 보낸다(`SYN-RECEIVED`).
4. 클라이언트가 ACK를 보내면 양쪽이 `ESTABLISHED`가 된다.
5. 닫을 때 먼저 `close()`한 쪽이 FIN을 보내고 `FIN-WAIT-1`, ACK를 받으면 `FIN-WAIT-2`가 된다.
6. FIN을 받은 쪽은 ACK를 보내고 `CLOSE-WAIT`로 간다. 자기 애플리케이션이 `close()`해야 FIN을 보내고 `LAST-ACK`로 간다.
7. 먼저 닫은 쪽이 그 FIN에 ACK를 보내고 `TIME-WAIT`에서 2×MSL을 기다린 뒤 `CLOSED`가 된다.

## 왜 이 순서인가
양쪽이 각자 시작 순서 번호를 정하고 상대에게 확인받아야 이후 바이트를 셀 수 있으므로 SYN과 ACK가 양방향으로 필요하다. 닫기가 네 번인 것은 두 방향을 따로 닫기 때문이다. 상대가 FIN을 받은 뒤에도 남은 데이터를 다 보낼 수 있다.

## 주의
- 양쪽이 동시에 FIN을 보내면 `CLOSING` 상태를 거친다. 양쪽이 동시에 SYN을 보내는 동시 열기도 표준이 지원해야 하는 경우다.
- 연결에 속하지 않는 세그먼트를 받거나 연결을 강제로 끊을 때는 RST를 보낸다. `SYN-RECEIVED`에서 올바른 RST를 받으면 원래 `LISTEN`이었던 쪽은 `LISTEN`으로 돌아간다.

## body-senior

## 설계 의도
- **TIME-WAIT**: 먼저 닫은 쪽이 2×MSL을 기다리는 이유는 두 가지다. 마지막 ACK가 사라져 상대가 FIN을 다시 보내면 답할 수 있어야 하고, 앞 연결에서 늦게 도착한 세그먼트가 같은 주소·포트 쌍으로 새로 연 연결의 데이터로 받아들여지면 안 된다.
- **시작 순서 번호(ISN)**: RFC 9293은 ISN을 시계 기반으로 만들어야 한다고 정하고, 여기에 연결 식별자와 비밀 키를 넣은 의사 난수 함수 값을 더하기를 권한다. 같은 연결 식별자의 이전 연결과 구분하고, 경로 밖 공격자가 순서 번호를 추측해 세그먼트를 끼워 넣지 못하게 하려는 것이다.

## 다른 선택지와 기준
- half-close 대신 한 번에 양방향을 닫는 반이중 종료도 허용된다. 이때는 닫은 뒤 받은 데이터를 버리고 RST로 알려 상대가 데이터 손실을 알게 할 수 있다.
- TIME-WAIT가 쌓이는 쪽은 연결을 먼저 닫는 쪽이다. 짧은 요청마다 연결을 새로 여는 클라이언트라면 커넥션을 다시 쓰는 편이 상태 수를 줄인다.

## 위험
- `CLOSE-WAIT` 누적은 네트워크가 아니라 애플리케이션 결함이다. 응답 본문을 끝까지 읽지 않거나 스트림·클라이언트를 닫지 않아 소켓이 남는 코드부터 본다.

## diagram
sequenceDiagram
participant C as 클라이언트
participant S as 서버
C->>S: SYN
S-->>C: SYN + ACK
C->>S: ACK (연결 열림)
C->>S: FIN (클라이언트 먼저 닫음)
S-->>C: ACK (서버는 CLOSE-WAIT)
S-->>C: FIN (서버 앱이 닫음)
C->>S: ACK (클라이언트는 TIME-WAIT)

## practice
- 운영 서버에서 `ss -tan`이나 `netstat -an`으로 상태별 연결 수를 세어 본다. `CLOSE-WAIT`가 계속 늘면 우리 코드가 연결을 닫지 않는 곳을 찾는다.
- 외부 API를 부를 때 응답 스트림과 클라이언트를 `try-with-resources`로 닫는다.
- 짧은 요청을 반복하는 클라이언트는 커넥션 풀·keep-alive로 연결을 다시 써서 핸드셰이크와 `TIME-WAIT` 수를 줄인다.
- 접속 거절(`Connection refused`)은 SYN에 RST가 돌아온 경우이므로, 그 포트에서 기다리는 프로세스가 있는지 먼저 확인한다.

## interview
- **Q. 연결을 열 때는 세 번인데 닫을 때는 왜 네 번인가요?**
  - 닫기는 방향마다 따로라서 각 방향의 FIN과 ACK가 필요하다. 상대는 FIN을 받은 뒤에도 남은 데이터를 보낸 다음에 자기 FIN을 보낸다.
- **Q. TIME-WAIT는 왜 있나요?**
  - 마지막 ACK가 사라졌을 때 상대의 FIN 재전송에 답하고, 이전 연결의 늦은 세그먼트가 새 연결에 섞이지 않게 하려고 2×MSL 동안 기다린다.
- **Q. 서버에 CLOSE-WAIT가 많이 쌓이면 무엇을 의심하나요?**
  - 상대가 FIN을 보냈는데 우리 애플리케이션이 `close()`하지 않은 것이다. 닫지 않은 소켓·스트림을 코드에서 찾는다.

## example

```text
# 연결 열기 (서버 :8080)
클라이언트 상태      세그먼트                  서버 상태
CLOSED                                         LISTEN
SYN-SENT       --- SYN (seq=100) --------->    SYN-RECEIVED
ESTABLISHED    <-- SYN,ACK (seq=300,ack=101)
               --- ACK (ack=301) --------->    ESTABLISHED

# 연결 닫기 (클라이언트가 먼저 close)
FIN-WAIT-1     --- FIN ------------------->    CLOSE-WAIT  (서버 앱이 close할 때까지)
FIN-WAIT-2     <-- ACK --------------------
               <-- 남은 응답 데이터 --------    (half-close: 클라이언트는 계속 받는다)
               <-- FIN --------------------    LAST-ACK
TIME-WAIT      --- ACK ------------------->    CLOSED
(2×MSL 뒤) CLOSED

# 상태별 개수 보기 (리눅스)
$ ss -tan | awk 'NR>1 {print $1}' | sort | uniq -c
    120 ESTAB
     35 TIME-WAIT
      2 CLOSE-WAIT
```

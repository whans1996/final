---
name: 레이트 리밋 (429 Too Many Requests)
category: web
difficulty: JUNIOR
reference: https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/429
prereq: HTTP 상태 코드 (2xx·4xx·5xx)
---

## summary

레이트 리밋은 같은 사용자나 IP가 일정 시간에 보낼 수 있는 요청 수를 제한하는 장치다. 한도를 넘으면 서버는 429 상태 코드로 거절하며, 무차별 대입 공격과 과도한 호출로부터 서비스를 지킨다.

## body

## 핵심
- 시간당 요청 수 상한을 두고, 넘으면 처리하지 않고 HTTP 429를 돌려준다.
- 응답에 `Retry-After` 헤더를 넣어 몇 초 뒤에 다시 시도하라고 알려 줄 수 있다.
- 대표 알고리즘은 토큰 버킷이다. 버킷에 토큰이 일정 속도로 채워지고, 요청마다 토큰 하나를 쓴다. 비면 거절한다.
- 제한 기준은 IP, 로그인 사용자, API 키 중 목적에 맞게 고른다.
- 로그인·인증 코드 발송 같은 민감한 곳은 더 엄격히 제한한다.

## 주의
- IP만 기준으로 하면 같은 공유기를 쓰는 사용자가 함께 막힌다.
- 서버가 여러 대면 각자 세는 한도가 따로 놀아서, 공유 저장소(Redis 등)나 앞단 게이트웨이에서 센다.

## summary-beginner

놀이공원 입장 줄처럼 한 번에 들어오는 사람 수를 정해 두는 거예요. 너무 많이 몰리면 "잠시 후에 오세요(429)"라고 돌려보내요. 서버가 쓰러지지 않게 지키는 방법이에요.

## summary-junior

일정 시간 요청 수를 세어 초과하면 429와 `Retry-After`로 거절한다. 토큰 버킷이 흔한 방식이며 기준은 IP·사용자·API 키다. 로그인 같은 민감한 곳은 더 낮게 잡고, 서버가 여럿이면 공유 저장소로 센다.

## summary-senior

레이트 리밋은 보호와 공정성의 도구다. 한도 값, 기준 단위, 거절 시 클라이언트 안내, 분산 환경의 계수 일관성, 정상 트래픽 오탐을 함께 설계한다. 앱 안보다 앞단에서 막으면 자원이 덜 든다.

## body-beginner

식당에서 한 사람이 음식을 100번 연달아 주문하면 주방이 마비돼요. 그래서 "1분에 5번까지만 주문 가능"이라고 규칙을 둬요. 6번째 주문은 "잠깐만요"라고 거절해요.

서버에서는 이 거절 응답이 429예요. 예제는 토큰이 3개 든 주머니예요. 요청마다 하나씩 쓰고, 다 쓰면 거절해요. 시간이 지나면 토큰이 다시 채워져요.

## 용어
- **레이트 리밋**: 일정 시간 요청 수를 제한하는 거예요.
- **429**: 요청이 너무 많다는 HTTP 상태 코드예요.
- **토큰 버킷**: 토큰을 쓰고 채우는 방식으로 속도를 제한하는 알고리즘이에요.

## 언제 보게 되나
- 로그인 시도를 막을 때 만나요.
- 외부 API를 호출하다 "너무 많은 요청" 오류를 받을 때 만나요.

## body-junior

## 적용 방법
1. 제한 단위를 정한다. 예: 로그인은 IP당 분당 5회, 일반 API는 사용자당 분당 100회.
2. 필터나 인터셉터에서 요청 직전에 카운트를 확인한다.
3. 초과하면 429와 `Retry-After`(초)를 응답하고, 본문에 이유를 짧게 적는다.
4. 클라이언트는 429를 받으면 바로 재시도하지 않고 대기 후 점차 간격을 늘린다.
5. 한도에 가까워지면 알 수 있게 남은 횟수 헤더를 내려 주기도 한다.

## 주의
- 429도 오류 응답이므로 오류 응답 형식을 일관되게 맞춘다.
- 정상 사용자의 갑작스러운 몰림은 버킷 크기를 넉넉히 하면 흡수된다.

## body-senior

## 알고리즘 선택
고정 창은 구현이 쉽지만 창 경계에서 두 배가 몰릴 수 있다. 슬라이딩 창은 정확하나 저장이 더 든다. 토큰 버킷은 평균 속도를 제한하면서 짧은 몰림은 허용해 API에 잘 맞는다.

## 분산 환경
서버별 메모리로 세면 한도가 서버 수만큼 커진다. 공유 저장소의 원자적 증가 연산으로 세거나, 게이트웨이·프록시 계층에서 제한한다. 저장소 장애 시 막을지 열어 둘지(실패 정책)를 정한다.

## 오탐과 우회
프록시 뒤에서는 실제 클라이언트 IP를 신뢰할 헤더로만 읽어야 한다. 헤더를 그대로 믿으면 공격자가 값을 바꿔 한도를 피한다.

## diagram

flowchart LR
  req[요청] --> chk{토큰 남음}
  chk -->|있음| ok[처리 200]
  chk -->|없음| deny[429 거절]
  deny --> retry[Retry-After 후 재시도]

## practice
- 로그인·비밀번호 재설정 API에 별도의 엄격한 한도를 둔다.
- 429 응답에 `Retry-After`를 넣고 클라이언트는 대기 후 재시도하도록 만든다.
- 한도 값은 설정으로 빼서 운영 중 조정한다.

## interview
- **Q. 429는 언제 쓰나?**
  - 일정 시간 안에 보낸 요청이 한도를 넘었을 때 쓴다.
- **Q. 서버가 여러 대일 때 레이트 리밋의 어려움은?**
  - 서버마다 따로 세면 한도가 어긋나서 공유 저장소나 앞단에서 세어야 한다.

## example

```js
class TokenBucket {
  constructor(capacity, refillPerSec) {
    this.capacity = capacity;
    this.tokens = capacity;
    this.refillPerSec = refillPerSec;
    this.last = 0;
  }
  take(nowSec) {
    const gained = (nowSec - this.last) * this.refillPerSec;
    this.tokens = Math.min(this.capacity, this.tokens + gained);
    this.last = nowSec;
    if (this.tokens >= 1) {
      this.tokens -= 1;
      return { status: 200 };
    }
    return { status: 429, retryAfter: Math.ceil((1 - this.tokens) / this.refillPerSec) };
  }
}

const bucket = new TokenBucket(3, 1); // 최대 3개, 초당 1개 충전
for (let i = 0; i < 5; i++) console.log(bucket.take(0).status); // 200 200 200 429 429
console.log(bucket.take(2).status);   // 2초 뒤 토큰이 채워져 200
```

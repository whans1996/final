---
name: 커넥션 풀 (HikariCP)
category: database
difficulty: JUNIOR
reference: https://docs.spring.io/spring-boot/reference/data/sql.html
prereq: @Transactional 선언적 트랜잭션
---

## summary

커넥션 풀은 DB 연결을 미리 몇 개 만들어 두고 빌려 쓰고 돌려주는 장치다. 요청마다 연결을 새로 맺는 비용을 줄이고 동시 연결 수에 상한을 두며, 스프링 부트의 기본 풀은 HikariCP다.

## body

## 핵심
- DB 연결을 맺는 일은 비싸다. 풀은 연결을 미리 만들어 두었다가 요청이 오면 빌려주고, 끝나면 돌려받아 재사용한다.
- 풀 크기(`maximum-pool-size`)가 동시에 쓸 수 있는 연결 수의 상한이다. 부트의 HikariCP 기본값은 10이다.
- 풀의 연결이 모두 사용 중이면 새 요청은 기다리고, 대기 시간(`connection-timeout`)을 넘기면 오류가 난다.
- `@Transactional` 메서드는 시작할 때 연결을 빌려 끝날 때 돌려준다. 메서드가 길수록 연결을 오래 쥐고 있다.
- 풀 크기는 DB가 감당하는 연결 수를 넘지 않게 정한다. 서버가 여러 대면 합계를 따진다.

## 주의
- 풀을 무작정 키우면 DB가 오히려 느려진다. 동시에 처리할 수 있는 양에는 한계가 있다.
- 트랜잭션 안에서 외부 API를 부르면 응답을 기다리는 동안 연결을 점유해 풀이 말라 버린다.

## summary-beginner

커넥션 풀은 식당의 정해진 개수의 테이블 같아요. 손님(요청)이 오면 빈 테이블을 쓰고 식사가 끝나면 비워 줘요. 테이블이 다 찼으면 손님은 줄을 서요.

## summary-junior

풀이 연결을 재사용하고 `maximum-pool-size`로 동시 연결을 제한한다. 모두 사용 중이면 `connection-timeout`까지 기다리다 실패한다. 트랜잭션 범위를 짧게 유지하고 풀 크기는 DB 한계와 서버 수를 보고 정한다.

## summary-senior

풀 고갈은 대개 풀이 작아서가 아니라 연결을 오래 쥐는 코드 때문이다. 크기를 늘리기 전에 트랜잭션 범위, 느린 쿼리, 외부 호출 위치를 먼저 본다. 풀 합계는 DB의 최대 연결 수 아래에 둔다.

## body-beginner

DB에 말을 걸려면 전화선(연결)이 필요한데, 선을 새로 까는 데 시간이 걸려요. 그래서 전화선 10개를 미리 깔아 두고 필요할 때 빌려 써요. 다 쓰면 돌려놔요.

10개를 다 쓰는 중이면 11번째 손님은 기다려요. 너무 오래 기다리면 "연결을 못 얻었어요" 오류가 나요. 예제는 연결 2개짜리 작은 풀로 이 흐름을 흉내 내요.

## 용어
- **연결(커넥션)**: 앱과 DB 사이의 통로예요.
- **풀 크기**: 동시에 쓸 수 있는 연결의 최대 개수예요.
- **대기 시간**: 빈 연결이 나기를 기다리는 한도예요.

## 언제 보게 되나
- 사용자가 몰릴 때 "연결을 얻지 못했다"는 오류를 만나요.
- 설정 파일에서 `hikari` 옵션을 볼 때 만나요.

## body-junior

## 설정과 점검
1. 스프링 부트 기본 설정으로 HikariCP가 붙는다. 조정은 `spring.datasource.hikari.maximum-pool-size`, `connection-timeout`에서 한다.
2. 대기 오류가 나면 풀 크기를 올리기 전에 어느 코드가 연결을 오래 쥐는지 본다.
3. `@Transactional`은 필요한 범위만 감싼다. 트랜잭션 안에서 외부 API 호출·파일 처리를 하지 않는다.
4. 느린 쿼리는 인덱스로 줄이면 연결 점유 시간이 줄어든다.
5. 메트릭(활성·대기 연결 수)을 모니터링해 풀이 가득 차는지 본다.

## 주의
- 서버 3대가 각각 풀 크기 10이면 DB는 연결 30개를 받는다. 합계가 DB 한도를 넘지 않게 한다.
- 오래 쓰는 연결은 DB·방화벽이 끊을 수 있어 `max-lifetime`을 DB 설정보다 짧게 둔다.

## body-senior

## 크기 정하기
풀 크기는 클수록 좋지 않다. DB의 코어·디스크가 동시에 처리하는 양이 한계라, 작은 풀이 대기열로 부하를 걸러 주는 편이 처리량에 유리한 경우가 많다. 부하 테스트로 대기 시간과 처리량을 보고 조정한다.

## 고갈의 원인 추적
풀 고갈은 증상이다. 느린 쿼리, 긴 트랜잭션, 트랜잭션 안 외부 호출, 연결 누수(반환 안 함)를 순서대로 본다. 누수 감지 옵션으로 오래 쥔 연결의 호출 위치를 찾을 수 있다.

## 가상 스레드와의 관계
요청 스레드가 늘어도 연결 수는 풀이 정한다. 스레드를 늘린다고 DB 처리량이 늘지 않으므로 풀 상한이 사실상 동시 DB 작업의 한도다.

## diagram

flowchart LR
  req[요청] --> pool{커넥션 풀}
  pool -->|빈 연결 있음| use[연결 사용]
  pool -->|모두 사용 중| wait[대기]
  use --> db[(DB)]
  use -->|반환| pool

## practice
- 트랜잭션 범위를 서비스 메서드 단위로 짧게 유지하는지 리뷰에서 본다.
- 풀 설정 변경은 DB 최대 연결 수와 서버 대수와 함께 검토한다.
- 대기 오류가 나면 느린 쿼리 로그와 풀 메트릭을 같이 본다.

## interview
- **Q. 커넥션 풀을 쓰는 이유는?**
  - 연결 생성 비용을 줄이고 동시 연결 수에 상한을 두기 위해서다.
- **Q. 풀 크기를 크게 하면 항상 좋은가?**
  - 아니다. DB가 감당할 한계가 있어 오히려 느려질 수 있다.

## example

```js
// 연결 2개짜리 풀을 흉내 낸 예제
class Pool {
  constructor(size) {
    this.free = Array.from({ length: size }, (_, i) => `conn-${i + 1}`);
    this.waiting = [];
  }
  acquire() {
    if (this.free.length > 0) return this.free.pop();
    return null; // 빈 연결이 없으면 기다려야 한다
  }
  release(conn) {
    this.free.push(conn);
  }
}

const pool = new Pool(2);
const a = pool.acquire();
const b = pool.acquire();
const c = pool.acquire();
console.log(a, b, c);          // conn-2 conn-1 null
pool.release(a);               // 하나 돌려주면
console.log(pool.acquire());   // conn-2
```

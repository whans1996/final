---
name: 잠금 읽기 (SELECT … FOR UPDATE)
category: database
difficulty: SENIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/innodb-locking-reads.html
---

## summary

잠금 읽기는 SELECT로 읽은 행에 잠금을 걸어, 트랜잭션이 끝날 때까지 다른 트랜잭션이 그 행을 바꾸지 못하게 한다. 읽은 값을 근거로 곧이어 쓰는 작업을 안전하게 만든다.

## body

## 핵심
- `SELECT ... FOR UPDATE`는 읽은 행에 배타 잠금을 건다. 트랜잭션이 끝날 때까지 다른 트랜잭션은 그 행을 고치거나 잠금 읽기로 가져가지 못하고 기다린다.
- `SELECT ... FOR SHARE`는 공유 잠금이다. 다른 트랜잭션도 같은 행을 공유 잠금으로 읽을 수 있지만 고칠 수는 없다.
- 잠금은 `COMMIT`·`ROLLBACK` 때 풀린다. 스프링에서는 `@Transactional` 메서드가 끝날 때다.
- 이미 잠긴 행을 만나면 기본은 기다린다. `NOWAIT`를 붙이면 바로 오류가 나고, `SKIP LOCKED`를 붙이면 잠긴 행을 뺀 결과가 온다.

## 주의
- `@Transactional` 없이 MyBatis 매퍼의 `FOR UPDATE` 쿼리를 부르면 문장마다 자동 커밋되어 잠금이 곧바로 풀린다. 읽기와 쓰기를 한 트랜잭션에 묶는다.
- 일반 `SELECT`는 잠금을 기다리지 않는다. 잠금 읽기는 같은 행을 잠그거나 고치려는 쪽만 막는다.
- `WHERE` 조건이 인덱스를 타지 못하면 훑은 행이 모두 잠겨 생각보다 넓은 범위가 막힐 수 있다.

## summary-beginner

도서관에서 책을 빌리기 전에 "내가 보고 있어요" 하고 예약 표시를 해 두는 것처럼, 읽은 줄에 표시를 걸어 내가 끝낼 때까지 남이 못 고치게 하는 읽기예요.

## summary-junior

`@Transactional` 메서드 안에서 MyBatis 매퍼로 `SELECT ... FOR UPDATE`를 실행하면 읽은 행에 배타 잠금이 걸리고, 메서드가 끝나 커밋·롤백될 때 풀린다. 공유 잠금은 `FOR SHARE`, 기다리지 않으려면 `NOWAIT`·`SKIP LOCKED`를 붙인다.

## summary-senior

잠금 읽기는 "확인한 값이 쓸 때까지 그대로다"라는 보장을 얻는 대신, 같은 행을 노리는 요청을 한 줄로 세우고 교착 상태 가능성을 떠안는 비관적 방식이다. 조건부 `UPDATE`나 버전 컬럼 같은 낙관적 방법과 견줘 고른다.

## body-beginner

도서관 열람실의 인기 책 한 권을 떠올려 보세요. 내가 그 책을 펴 놓고 메모를 하는 동안 다른 사람이 가져가 버리면 곤란하겠죠. 그래서 책 위에 "사용 중" 표시를 올려 두는 거예요. 내가 다 쓰고 표시를 치우면 다른 사람이 쓸 수 있어요.

잠금 읽기가 바로 이 "사용 중" 표시예요. 보통의 읽기는 표시 없이 그냥 보기만 해서, 그 사이에 다른 사람이 내용을 바꿀 수 있어요. 잠금 읽기는 읽는 순간 표시를 걸어 두고, 내 작업 묶음(트랜잭션)이 끝날 때 표시를 치워요.

## 용어
- **잠금(lock)**: 다른 사람이 같은 데이터를 동시에 고치지 못하게 거는 표시예요.
- **트랜잭션**: 여러 작업을 한 덩어리로 묶어 함께 확정하거나 함께 취소하는 단위예요.
- **커밋·롤백**: 트랜잭션을 확정하는 것과 취소하는 것이에요. 이때 잠금이 풀려요.
- **교착 상태(deadlock)**: 두 사람이 서로 상대의 표시가 치워지기를 기다리며 둘 다 멈춘 상태예요.

남은 좌석 예약, 쿠폰 수량 차감, 주문 번호 매기기처럼 "읽고 나서 바로 고치는" 기능을 만들 때 이 개념을 보게 돼요.

## body-junior

## 어디서 만나나
쿠폰 발급, 재고 차감, 좌석 예약처럼 "남은 수량을 읽고 → 확인하고 → 줄이는" 서비스 메서드다. AI가 쓴 매퍼 XML의 `<select>` 끝에 `FOR UPDATE`가 붙어 있으면 이 흐름이다.

## 순서
1. 서비스 메서드에 `@Transactional`을 붙인다. 메서드 전체가 한 트랜잭션이 된다.
2. 매퍼로 `SELECT remaining FROM coupon WHERE id = #{id} FOR UPDATE`를 실행한다. 다른 요청이 먼저 잠갔다면 여기서 기다린다.
3. 자바 코드에서 `remaining > 0`인지 확인한다.
4. 수량을 줄이는 `UPDATE`와 발급 기록 `INSERT`를 실행한다.
5. 메서드가 끝나 커밋되면 잠금이 풀리고, 기다리던 요청이 줄어든 값을 읽는다.

확인(3단계)보다 잠금(2단계)이 먼저여야 확인과 쓰기 사이에 값이 바뀌지 않는다. 일반 `SELECT`로 읽으면 두 요청이 똑같이 "남은 수량 1"을 보고 둘 다 발급할 수 있다.

## 주의
- 같은 클래스 안에서 `this.issue()`처럼 자기 메서드를 부르면 스프링 프록시를 거치지 않아 `@Transactional`이 적용되지 않는다. 그러면 잠금이 문장 하나 뒤에 바로 풀린다.
- 잠근 뒤 외부 API 호출처럼 오래 걸리는 일을 하면, 그동안 같은 행을 노리는 요청이 모두 기다린다. 잠금 구간에는 DB 작업만 둔다.
- 여러 행을 잠글 때는 요청마다 같은 순서(`ORDER BY id`)로 잠가야 서로 엇갈려 기다리는 교착 상태를 줄인다.

## body-senior

잠금 읽기는 충돌을 미리 막는 비관적 제어다. 같은 행을 노리는 요청이 그 행 하나에서 차례로 처리되므로 정확성은 쉽게 얻지만, 인기 상품처럼 한 행에 요청이 몰리면 처리량이 그 행의 잠금 시간에 묶이고 대기 시간 초과(`innodb_lock_wait_timeout`)나 교착 상태 오류를 서비스가 다뤄야 한다.

같은 문제의 다른 선택지가 있다. 읽은 값으로 하는 일이 "0보다 크면 1 빼기" 정도라면 `UPDATE coupon SET remaining = remaining - 1 WHERE id = ? AND remaining > 0` 한 문장 뒤 영향 행 수를 보는 편이 잠금 구간이 짧다. 충돌이 드물다면 `version` 컬럼을 두고 `WHERE version = ?`로 갱신한 뒤 0행이면 재시도하는 낙관적 방식도 있다. 계산이 복잡하거나 여러 행을 함께 확인해야 할 때 잠금 읽기가 맞다.

`FOR SHARE`는 "읽은 행이 사라지지만 않으면 되는" 확인용이다. 읽은 값을 곧 고칠 거라면 처음부터 `FOR UPDATE`를 쓴다. 두 요청이 공유 잠금을 쥔 채 서로 배타 잠금으로 올리려 하면 교착 상태가 된다.

대기 정책도 설계다. `NOWAIT`는 혼잡할 때 기다리지 않고 실패시켜 사용자에게 재시도를 안내할 때 쓴다. `SKIP LOCKED`는 여러 작업자가 일감 테이블에서 서로 다른 행을 나눠 가질 때 쓰고, 결과가 전체 상태가 아니므로 재고 확인처럼 정확한 값이 필요한 조회에는 쓰지 않는다.

## example

```sql
CREATE TABLE coupon (
  id        INT PRIMARY KEY,
  name      VARCHAR(30) NOT NULL,
  remaining INT NOT NULL
);

CREATE TABLE coupon_issue (
  id        INT AUTO_INCREMENT PRIMARY KEY,
  coupon_id INT NOT NULL,
  user_id   INT NOT NULL
);

CREATE TABLE job_queue (
  id     INT PRIMARY KEY,
  status VARCHAR(10) NOT NULL
);

INSERT INTO coupon VALUES (1, '신규 가입 쿠폰', 2);
INSERT INTO job_queue VALUES (1, 'READY'), (2, 'READY'), (3, 'READY');

-- 남은 수량을 읽고 바로 차감: 읽는 순간 행을 잠근다
START TRANSACTION;
SELECT remaining FROM coupon WHERE id = 1 FOR UPDATE;
-- remaining > 0 인지 애플리케이션이 확인한 뒤
UPDATE coupon SET remaining = remaining - 1 WHERE id = 1;
INSERT INTO coupon_issue (coupon_id, user_id) VALUES (1, 42);
COMMIT;  -- 여기서 잠금이 풀린다

-- 큐에서 일감 하나 가져가기: 다른 작업자가 잠근 행은 건너뛴다
START TRANSACTION;
-- 고른 id를 받아 그 행만 바꾼다 (앱에서는 매퍼가 돌려준 id를 다음 UPDATE에 넘긴다)
SELECT id INTO @job_id FROM job_queue WHERE status = 'READY' ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED;
UPDATE job_queue SET status = 'RUNNING' WHERE id = @job_id;
COMMIT;

-- 기다리지 않고 바로 실패하고 싶을 때 (다른 세션이 잠갔으면 오류)
START TRANSACTION;
SELECT remaining FROM coupon WHERE id = 1 FOR UPDATE NOWAIT;
COMMIT;

SELECT c.remaining, COUNT(i.id) AS issued
FROM coupon c LEFT JOIN coupon_issue i ON i.coupon_id = c.id
GROUP BY c.id, c.remaining;
```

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
- `SELECT ... FOR UPDATE`: 읽은 행에 `UPDATE`와 같은 잠금을 건다. 다른 트랜잭션의 수정과 `FOR SHARE` 읽기를 막는다.
- `SELECT ... FOR SHARE`: 공유 잠금을 건다. 다른 세션은 읽을 수는 있지만 커밋 전까지 수정할 수 없다. 예전 표기 `LOCK IN SHARE MODE`와 같다.
- 두 잠금은 트랜잭션이 커밋되거나 롤백될 때 풀린다.
- 잠금 읽기는 `autocommit`이 꺼진 상태(`START TRANSACTION` 뒤)에서만 의미가 있다.
- 잠금이 걸린 행을 만나면 기다리는 것이 기본이고, `NOWAIT`(바로 오류)·`SKIP LOCKED`(잠긴 행 빼고 반환)로 바꿀 수 있다.

## 주의
- 일반 `SELECT`로 값을 읽고 그 값으로 `UPDATE`하면, 그 사이에 다른 트랜잭션이 행을 바꾸거나 지울 수 있다. 재고·포인트·순번처럼 읽고 고치는 흐름에는 `FOR UPDATE`를 쓴다.
- 스프링에서 `@Transactional` 없이 Mapper의 `FOR UPDATE` 쿼리를 부르면 문장마다 자동 커밋되어 잠금이 바로 풀린다. 읽기와 쓰기를 같은 트랜잭션에 묶는다.
- 카운터를 `FOR SHARE`로 읽고 고치면, 두 사용자가 동시에 읽었을 때 적어도 한쪽은 갱신하다 교착 상태에 빠진다.
- 바깥 문장의 `FOR UPDATE`는 중첩 서브쿼리의 테이블 행까지 잠그지 않는다. 서브쿼리에도 잠금 절을 따로 붙여야 한다.

## summary-beginner

도서관에서 책을 빌리기 전에 "내가 보고 있어요" 하고 예약 표시를 해 두는 것처럼, 읽은 줄에 표시를 걸어 내가 끝낼 때까지 남이 못 고치게 하는 읽기예요.

## summary-junior

`START TRANSACTION` 안에서 `SELECT ... FOR UPDATE`로 행을 읽으면 배타 잠금이 걸리고, `COMMIT`·`ROLLBACK` 때 풀린다. 공유 잠금은 `FOR SHARE`, 기다리지 않으려면 `NOWAIT`·`SKIP LOCKED`를 붙인다.

## summary-senior

잠금 읽기는 "읽은 값이 쓰기 전까지 그대로다"라는 보장을 얻는 대신, 다른 트랜잭션을 기다리게 하고 교착 상태 가능성을 떠안는 비관적 방식이다. 대기 정책은 `NOWAIT`·`SKIP LOCKED`로 고른다.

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

## 핵심
- `FOR UPDATE`: 검색이 만난 인덱스 레코드의 행과 관련 인덱스 항목을 잠근다. 권한은 `SELECT`와 함께 `UPDATE`·`DELETE`·`LOCK TABLES` 중 하나가 필요하다.
- `FOR SHARE`: 공유 잠금. 다른 트랜잭션이 커밋하지 않은 변경이 있으면 그 트랜잭션이 끝날 때까지 기다렸다가 최신 값을 읽는다.
- `FOR UPDATE NOWAIT`: 잠긴 행이 있으면 기다리지 않고 오류를 낸다.
- `FOR UPDATE SKIP LOCKED`: 잠긴 행을 결과에서 빼고 돌려준다.

## 순서
1. `START TRANSACTION`으로 `autocommit`을 끈다.
2. `SELECT ... FOR UPDATE`로 고칠 행을 읽고 잠근다. 다른 트랜잭션이 잠갔다면 여기서 기다린다.
3. 읽은 값을 근거로 `UPDATE`·`INSERT`를 한다.
4. `COMMIT`(또는 `ROLLBACK`)으로 잠금을 푼다.

2단계에서 잠금을 먼저 잡아야 3단계까지 그 행이 바뀌지 않는다. 그래서 읽기와 쓰기가 같은 트랜잭션 안에 있어야 한다.

## 주의
- 일반 `SELECT`는 잠금을 무시하고 스냅샷을 읽는다. 누군가 `FOR UPDATE`로 잠가도 일반 조회는 막히지 않는다.
- 부모 행이 있는지 보고 자식 행을 넣을 때는, 그 사이에 부모가 지워지지 않도록 `FOR SHARE`로 부모를 읽는다.
- 순번 하나만 올리면 되는 경우 `UPDATE t SET n = LAST_INSERT_ID(n + 1)` 뒤 `SELECT LAST_INSERT_ID()`로 테이블을 한 번만 건드릴 수도 있다.

## body-senior

잠금 읽기는 비관적 동시성 제어다. 충돌이 날 것이라 보고 먼저 잠가서, 읽은 값이 쓰기 전까지 바뀌지 않는다는 보장을 얻는다. 대가는 대기와 교착 상태다. 같은 행을 노리는 요청이 몰리면 줄을 서게 된다.

`FOR SHARE`와 `FOR UPDATE`의 선택이 핵심이다. 부모 존재 확인처럼 "읽은 행이 사라지지만 않으면 되는" 경우는 `FOR SHARE`로 충분하다. 반대로 읽은 값을 고쳐 쓰는 카운터는 `FOR SHARE`로 읽으면 두 사용자가 동시에 읽었을 때 적어도 한쪽이 갱신하다 교착에 빠지므로, 처음부터 `FOR UPDATE`로 배타 잠금을 잡는다.

대기 정책도 고를 수 있다. `NOWAIT`는 기다리는 대신 즉시 실패해 사용자에게 재시도를 맡긴다. `SKIP LOCKED`는 잠긴 행을 건너뛰므로 여러 작업자가 큐 테이블에서 일감을 나눠 가질 때 경합을 줄인다. 다만 일관되지 않은 데이터를 보여 주므로 일반 트랜잭션 작업에는 맞지 않고, 두 옵션 모두 행 잠금에만 적용되며 문장 기반 복제에서는 안전하지 않다.

잠금 범위가 바깥 쿼리에만 걸린다는 점도 위험이다. 서브쿼리로 고른 행이 다른 트랜잭션에서 바뀔 수 있으니, 필요하면 서브쿼리에도 잠금 절을 붙인다.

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
SELECT id FROM job_queue WHERE status = 'READY' ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED;
UPDATE job_queue SET status = 'RUNNING' WHERE id = 1;
COMMIT;

-- 기다리지 않고 바로 실패하고 싶을 때 (다른 세션이 잠갔으면 오류)
START TRANSACTION;
SELECT remaining FROM coupon WHERE id = 1 FOR UPDATE NOWAIT;
COMMIT;

SELECT c.remaining, COUNT(i.id) AS issued
FROM coupon c LEFT JOIN coupon_issue i ON i.coupon_id = c.id
GROUP BY c.id, c.remaining;
```

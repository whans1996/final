---
name: 트랜잭션 격리 수준 (InnoDB)
category: database
difficulty: SENIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-isolation-levels.html
---

## summary

격리 수준은 동시에 도는 트랜잭션들이 서로의 변경을 얼마나 보게 할지 정하는 설정이다. InnoDB는 네 가지를 제공하고 기본값은 REPEATABLE READ이며, 성능과 일관성 사이에서 고른다.

## body

## 핵심
- InnoDB는 `READ UNCOMMITTED`, `READ COMMITTED`, `REPEATABLE READ`, `SERIALIZABLE` 네 수준을 제공한다. 기본값은 `REPEATABLE READ`다.
- `REPEATABLE READ`: 한 트랜잭션 안의 일반 `SELECT`는 첫 읽기 때 만든 스냅샷을 계속 읽는다.
- `READ COMMITTED`: 일반 `SELECT`마다 새 스냅샷을 만든다. 같은 트랜잭션에서도 다른 트랜잭션이 커밋한 변경이 보인다.
- `SERIALIZABLE`: `autocommit`이 꺼져 있으면 일반 `SELECT`를 모두 `SELECT ... FOR SHARE`로 바꿔 실행한다.
- 세션 단위로는 `SET TRANSACTION`, 서버 기본값은 `--transaction-isolation` 옵션으로 바꾼다.

## 주의
- `REPEATABLE READ` 트랜잭션에서 일반 `SELECT`와 잠금 문장(`UPDATE`, `SELECT ... FOR UPDATE`)을 섞으면, 둘이 서로 다른 시점의 데이터를 봐서 결과가 헷갈린다. 일반 `SELECT`로 읽은 값을 근거로 `UPDATE`하는 코드를 조심한다.
- `READ COMMITTED`는 갭 잠금을 대부분 쓰지 않아, 다른 세션이 범위 안에 새 행을 넣는 팬텀 행이 생길 수 있다.
- `READ UNCOMMITTED`는 커밋되지 않은 변경을 읽는 더티 리드가 생길 수 있다.

## summary-beginner

여러 사람이 같은 장부를 동시에 고칠 때, 남이 고치는 중인 내용을 언제부터 볼 수 있게 할지 정하는 규칙이에요. 엄격할수록 헷갈림은 줄지만 서로 기다리는 일이 늘어요.

## summary-junior

`SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED`처럼 세션의 격리 수준을 정한다. InnoDB 기본값 `REPEATABLE READ`는 트랜잭션의 첫 읽기 스냅샷을 유지하고, `READ COMMITTED`는 읽을 때마다 새 스냅샷을 쓴다.

## summary-senior

격리 수준은 잠금 비용과 일관성의 교환이다. `REPEATABLE READ`는 스냅샷 일관성과 갭 잠금을 얻는 대신 잠금 범위가 넓고, `READ COMMITTED`는 잠금을 줄이는 대신 팬텀과 읽기마다 달라지는 결과를 받아들인다.

## body-beginner

반 친구들이 함께 쓰는 공용 장부를 떠올려 보세요. 내가 장부를 읽는 사이에 다른 친구가 숫자를 고치고 있다면, 나는 고친 숫자를 봐야 할까요, 고치기 전 숫자를 봐야 할까요? 이걸 정하는 규칙이 격리 수준이에요.

MySQL의 InnoDB는 이 규칙을 네 단계로 준비해 두었어요. 가장 느슨한 단계는 남이 아직 확정하지 않은 내용까지 보여 주고, 가장 엄격한 단계는 읽는 것조차 줄을 서게 해요. 기본값은 그 중간쯤인 `REPEATABLE READ`예요.

## 용어
- **트랜잭션**: 여러 작업을 "모두 성공하거나 모두 취소"되는 한 덩어리로 묶은 것이에요.
- **커밋**: 트랜잭션의 변경을 확정하는 것이에요.
- **스냅샷**: 어느 순간의 데이터를 찍어 둔 사진이에요. 그 사진을 기준으로 읽어요.
- **더티 리드**: 아직 커밋되지 않은 변경을 읽어 버리는 일이에요.

대부분은 기본값 그대로 쓰지만, 동시에 같은 데이터를 고치는 기능(재고, 포인트)을 만들거나 AI가 격리 수준을 바꾸는 코드를 넣었을 때 이 개념을 보게 돼요.

## body-junior

## 핵심
- 확인: `SELECT @@transaction_isolation;`
- 세션 변경: `SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED;`
- 서버 기본값: 명령줄이나 옵션 파일의 `--transaction-isolation`.
- 수준별 일반 `SELECT`의 동작:
  - `READ UNCOMMITTED`: 잠금 없이 읽고, 커밋 안 된 변경을 볼 수 있다(더티 리드).
  - `READ COMMITTED`: 읽을 때마다 새 스냅샷.
  - `REPEATABLE READ`: 트랜잭션의 첫 읽기 스냅샷을 계속 쓴다.
  - `SERIALIZABLE`: `autocommit`이 꺼져 있으면 `FOR SHARE` 잠금 읽기로 바뀐다.

## 순서
1. 트랜잭션 A가 `START TRANSACTION` 뒤 첫 `SELECT`를 한다. `REPEATABLE READ`면 이때 스냅샷이 정해진다.
2. 트랜잭션 B가 같은 행을 고치고 커밋한다.
3. A가 같은 `SELECT`를 다시 한다. `REPEATABLE READ`면 1단계와 같은 값, `READ COMMITTED`면 B의 새 값이 보인다.
4. A가 그 행을 `UPDATE`하면 스냅샷이 아니라 최신 상태를 대상으로 잠금을 건다.

스냅샷을 언제 만드느냐가 수준을 가르기 때문에 이 순서로 봐야 결과를 예측할 수 있다.

## 주의
- 3·4단계처럼 일반 `SELECT`로 본 값과 `UPDATE`가 보는 값이 다를 수 있다. 읽은 값을 근거로 쓰려면 잠금 읽기(`FOR UPDATE`)를 쓴다.
- 일괄 보고서처럼 잠금 부담을 줄이고 싶을 때 `READ COMMITTED`를 쓰지만, 같은 트랜잭션 안에서 결과가 달라질 수 있다.

## body-senior

`REPEATABLE READ`가 기본인 이유는 중요한 데이터에 높은 일관성을 주기 때문이다. 일반 `SELECT`는 첫 읽기의 스냅샷을 유지하고, 잠금 읽기·`UPDATE`·`DELETE`는 검색 조건에 따라 잠금 범위가 달라진다. 고유 인덱스로 한 행을 찾으면 그 레코드만 잠그고, 그 밖의 조건이면 훑은 범위에 갭 잠금이나 넥스트 키 잠금을 걸어 다른 세션의 끼워 넣기를 막는다. 일관성을 얻는 대가가 넓은 잠금이다.

`READ COMMITTED`는 반대쪽 선택이다. 잠금 읽기와 `UPDATE`·`DELETE`가 인덱스 레코드만 잠그고 갭은 잠그지 않는다(외래 키 검사·중복 키 검사는 예외). `UPDATE`·`DELETE`는 `WHERE`를 평가한 뒤 맞지 않는 행의 잠금을 풀어 교착 상태 가능성이 크게 줄지만, 없어지지는 않는다. 대가는 팬텀 행이고, 바이너리 로그는 행 기반만 지원한다(`binlog_format=MIXED`이면 자동으로 행 기반을 쓴다).

`SERIALIZABLE`은 주로 XA 트랜잭션이나 동시성·교착 문제를 추적할 때 쓰인다. `autocommit`이 켜져 있으면 각 `SELECT`가 자기 트랜잭션이라 막히지 않는다는 점을 알아 둔다.

실제 위험은 `REPEATABLE READ`에서 일반 `SELECT`로 읽은 값과 잠금 문장이 보는 최신 값이 다르다는 점이다. 이 혼용은 권장되지 않으며, 그런 흐름에는 보통 `SERIALIZABLE`이 필요하다. 수준을 올리기 전에 해당 읽기만 잠금 읽기로 바꾸는 것도 대안이다.

## example

```sql
CREATE TABLE account (
  id      INT PRIMARY KEY,
  owner   VARCHAR(20) NOT NULL,
  balance INT NOT NULL
);

INSERT INTO account VALUES (1, 'kim', 1000), (2, 'lee', 500);

-- 현재 세션의 격리 수준 (기본 REPEATABLE READ)
SELECT @@transaction_isolation;

-- REPEATABLE READ: 첫 SELECT의 스냅샷을 트랜잭션 끝까지 읽는다
START TRANSACTION;
SELECT balance FROM account WHERE id = 1;
-- (다른 세션이 여기서 balance를 바꾸고 커밋해도 아래 SELECT는 같은 값을 본다)
SELECT balance FROM account WHERE id = 1;
-- UPDATE는 스냅샷이 아니라 최신 행을 잠그고 고친다
UPDATE account SET balance = balance - 100 WHERE id = 1;
COMMIT;

-- 이 세션만 READ COMMITTED로 바꾼다: SELECT마다 새 스냅샷
SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED;
SELECT @@transaction_isolation;

START TRANSACTION;
SELECT id, balance FROM account ORDER BY id;
-- (다른 세션의 커밋이 다음 SELECT에는 보인다)
SELECT id, balance FROM account ORDER BY id;
COMMIT;

-- 원래 기본값으로 되돌린다
SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ;
```

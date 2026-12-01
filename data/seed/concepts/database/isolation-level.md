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
- 격리 수준은 한 트랜잭션이 다른 트랜잭션의 변경을 언제부터, 커밋 전 값까지 볼지를 정한다. 단계는 `READ UNCOMMITTED`, `READ COMMITTED`, `REPEATABLE READ`, `SERIALIZABLE` 네 가지이고 InnoDB 기본값은 `REPEATABLE READ`다.
- 스프링 `@Transactional`은 격리 수준을 적지 않으면(`Isolation.DEFAULT`) DB 설정을 그대로 따른다. 메서드마다 바꾸려면 `@Transactional(isolation = Isolation.READ_COMMITTED)`처럼 적는다.
- `REPEATABLE READ`에서는 한 트랜잭션 안에서 같은 조회를 반복해도 처음 읽은 기준(스냅샷)으로 같은 결과가 나온다.
- `READ COMMITTED`에서는 조회할 때마다 그 순간까지 커밋된 값을 본다.

## 주의
- 격리 수준을 올려도 "읽은 값으로 계산해 다시 쓰는" 코드의 경쟁은 사라지지 않는다. 그런 흐름은 `SELECT ... FOR UPDATE`로 읽거나 `UPDATE ... SET balance = balance - 100`처럼 한 문장으로 쓴다.
- AI가 동시성 버그를 `SERIALIZABLE`로 덮으려 하면 일반 조회까지 잠금을 잡아 대기와 교착 상태가 늘 수 있다.
- `READ UNCOMMITTED`는 커밋 전 값을 읽을 수 있어 웹 서비스 데이터에는 거의 쓰지 않는다.

## summary-beginner

여러 사람이 같은 장부를 동시에 고칠 때, 남이 고치는 중인 내용을 언제부터 볼 수 있게 할지 정하는 규칙이에요. 엄격할수록 헷갈림은 줄지만 서로 기다리는 일이 늘어요.

## summary-junior

스프링에서는 `@Transactional(isolation = Isolation.READ_COMMITTED)`처럼 메서드마다 격리 수준을 정하고, 적지 않으면 MySQL 기본값 `REPEATABLE READ`를 따른다. 현재 값은 `SELECT @@transaction_isolation`으로 확인한다.

## summary-senior

격리 수준은 "한 트랜잭션 안에서 결과가 흔들리지 않음"과 "잠금·대기 비용"을 맞바꾸는 손잡이다. 기본 `REPEATABLE READ`는 일관된 스냅샷을 얻는 대신 잠금 범위가 넓고, `READ COMMITTED`는 잠금을 줄이는 대신 조회마다 결과가 달라질 수 있다.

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

## 어디서 만나나
- 스프링 서비스에서는 `@Transactional` 메서드 하나가 트랜잭션 하나다. 격리 수준을 적지 않았다면 MySQL 기본값 `REPEATABLE READ`로 돈다.
- AI 코드에 `isolation = Isolation.READ_COMMITTED`나 `SERIALIZABLE`이 붙어 있으면, 왜 기본값에서 바꿨는지부터 확인한다.

## 순서
포인트 서비스가 한 트랜잭션 안에서 잔액을 두 번 조회한 뒤 차감한다고 하자.
1. 첫 `SELECT`가 실행된다. `REPEATABLE READ`면 이때 읽기 기준(스냅샷)이 정해진다.
2. 다른 요청이 같은 행을 고치고 커밋한다.
3. 같은 `SELECT`를 다시 실행한다. `REPEATABLE READ`면 1과 같은 값, `READ COMMITTED`면 2에서 바뀐 값이 나온다.
4. `UPDATE`는 스냅샷이 아니라 지금 커밋된 최신 행을 잠그고 고친다.

스냅샷이 언제 정해지고 쓰기는 무엇을 기준으로 하는지 알아야 3·4단계 결과를 예측할 수 있다.

## 주의
- 3단계에서 읽은 잔액으로 자바 코드에서 새 값을 계산해 4단계에 넣으면, 2단계의 변경을 덮어쓸 수 있다. 읽고 고치는 흐름은 `FOR UPDATE`로 읽거나 `SET balance = balance - #{amount}`처럼 DB에서 계산한다.
- MyBatis는 같은 트랜잭션 안에서 같은 조회를 같은 인자로 반복하면 1차 캐시 결과를 돌려줄 수 있다. 3단계 차이를 코드로 재현할 때는 이 점도 감안한다.
- `@Transactional`이 없으면 문장마다 자동 커밋되어, 격리 수준이 지키려는 "한 트랜잭션 안의 읽기"가 애초에 없다.

## body-senior

격리 수준은 동시성 문제를 "DB 전체 규칙"으로 풀지 "문장 하나"로 풀지 고르는 문제다. 기본 `REPEATABLE READ`는 트랜잭션 안의 읽기를 고정하고 범위 조건의 쓰기에서 갭까지 잠가 새 행 끼워 넣기를 막는다. 얻는 것은 예측 가능한 읽기이고, 내주는 것은 넓은 잠금 범위라 쓰기가 몰릴 때 대기와 교착 상태가 늘 수 있다는 점이다.

`READ COMMITTED`는 반대쪽에 선다. 갭 잠금을 대부분 쓰지 않아 경합이 줄지만, 같은 조회가 트랜잭션 안에서 달라지고 범위 조회에 없던 행이 나타날 수 있다. `SERIALIZABLE`은 일반 조회까지 공유 잠금 읽기로 바꿔 가장 엄격하지만, 조회가 많은 웹 요청에는 대기 비용이 커서 보통 기본 선택지가 되지 않는다.

고르는 기준은 범위다. 요청 대부분이 짧은 트랜잭션인 웹 서비스라면 기본값을 두고, 문제가 되는 지점만 잠금 읽기, `WHERE stock > 0` 같은 조건부 `UPDATE`와 영향 행 수 확인, 고유 제약으로 푼다. 서비스 전체 수준을 바꾸는 것은 그래도 안 될 때다.

실제 위험은 수준을 바꿨다고 안심하는 것이다. 일반 `SELECT`로 읽은 값은 어떤 수준에서든 쓰는 순간 낡았을 수 있다. AI가 격리 수준 변경으로 동시성 버그를 고쳤다고 하면, 읽고 쓰는 구간이 실제로 잠금이나 한 문장으로 보호되는지 먼저 본다.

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

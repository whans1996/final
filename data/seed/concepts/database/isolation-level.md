---
name: 트랜잭션 격리 수준 (InnoDB)
category: database
difficulty: SENIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-isolation-levels.html
prereq: 트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK)
ncs: 2001020413_19v4, 2001020405_19v4, 2001020414_19v4
---

## summary

격리 수준은 동시에 실행되는 트랜잭션이 서로의 변경을 언제, 어디까지 보게 할지 정하는 설정이다. InnoDB는 네 단계를 두고 기본값은 REPEATABLE READ이며, 읽기의 일관성과 잠금 대기 비용 사이에서 고른다.

## body

## 핵심
- 네 단계는 느슨한 쪽부터 `READ UNCOMMITTED`, `READ COMMITTED`, `REPEATABLE READ`, `SERIALIZABLE`이다. InnoDB 기본값은 `REPEATABLE READ`이고, 현재 값은 `SELECT @@transaction_isolation`으로 본다.
- 일반 `SELECT`는 잠금 없이 스냅샷(어느 순간의 데이터 사본)을 읽는다. `REPEATABLE READ`는 트랜잭션에서 처음 읽을 때 만든 스냅샷을 끝까지 쓰고, `READ COMMITTED`는 `SELECT`마다 그 순간까지 커밋된 내용으로 새 스냅샷을 만든다.
- `READ UNCOMMITTED`는 예외적으로 스냅샷 규칙을 따르지 않아, 다른 트랜잭션이 아직 커밋하지 않은 값까지 읽을 수 있다.
- `UPDATE`·`DELETE`와 잠금 읽기(`FOR UPDATE`)는 어느 단계에서든 스냅샷이 아니라 최신 커밋 값을 잠그고 다룬다.
- 스프링 `@Transactional`은 `isolation`을 적지 않으면(`Isolation.DEFAULT`) DB 설정을 그대로 쓴다.

## 주의
- 격리 수준을 높여도 "읽은 값으로 자바에서 계산해 다시 쓰는" 흐름의 덮어쓰기는 막히지 않는다. 잠금 읽기를 쓰거나 `SET wish_count = wish_count + 1`처럼 DB에서 계산한다.
- `SERIALIZABLE`은 트랜잭션 안의 일반 조회까지 공유 잠금 읽기로 바꾸므로, 조회가 많은 요청에 걸면 대기와 교착 상태가 늘 수 있다.

## summary-beginner

여럿이 같은 장부를 동시에 고칠 때, 남이 고치는 중인 내용을 언제부터 보이게 할지 정하는 규칙이에요. 규칙이 엄격할수록 헷갈리는 일은 줄지만 서로 기다리는 시간이 늘어요.

## summary-junior

`@Transactional(isolation = Isolation.READ_COMMITTED)`처럼 메서드마다 정하고, 적지 않으면 MySQL 기본 `REPEATABLE READ`를 따른다. 두 단계의 차이는 일반 `SELECT`가 트랜잭션 첫 스냅샷을 계속 쓰는지, 조회마다 새로 만드는지에 있다.

## summary-senior

격리 수준은 "트랜잭션 안에서 읽은 결과가 흔들리지 않음"과 "잠금 범위·대기 비용"을 맞바꾸는 서비스 전체의 손잡이다. 동시성 버그는 보통 이 손잡이보다 문제 구간의 잠금 읽기나 조건부 갱신으로 좁혀 푸는 편이 대가가 작다.

## body-beginner

모둠 활동 출석표를 여러 친구가 함께 고친다고 해 볼게요. 내가 출석표를 보고 있는 사이 다른 친구가 몇 명을 고치고 있어요. 나는 고친 뒤의 모습을 봐야 할까요, 고치기 전 모습을 봐야 할까요? 아직 다 고치지도 않은 중간 모습을 봐도 될까요? 이걸 정하는 규칙이 격리 수준이에요.

MySQL은 이 규칙을 네 단계로 준비해 뒀어요. 가장 느슨한 단계는 친구가 아직 확정하지 않은 중간 모습까지 보여 주고, 가장 엄격한 단계는 읽기조차 순서를 기다리게 해요. 기본값은 "내가 처음 본 모습을 끝날 때까지 계속 보여 주는" 단계예요.

## 용어
- **트랜잭션**: 여러 작업을 "모두 반영하거나 모두 취소"하는 한 덩어리로 묶은 것이에요.
- **커밋**: 트랜잭션의 변경을 확정하는 것이에요. 커밋 전에는 다른 사람에게 보이지 않는 게 보통이에요.
- **스냅샷**: 어느 순간의 데이터를 찍어 둔 사진이에요. 일반 조회는 이 사진을 보고 답해요.
- **잠금**: "내가 고치는 동안 이 줄은 건드리지 마세요" 하고 걸어 두는 표시예요.

평소에는 기본값 그대로 쓰면 돼요. 같은 데이터를 동시에 고치는 기능(찜 수, 포인트)을 만들 때나 코드에 격리 수준을 바꾸는 설정이 보일 때 이 개념을 떠올리면 돼요.

## body-junior

## 어디서 만나나
- 스프링 서비스의 `@Transactional` 메서드 하나가 DB 트랜잭션 하나다. `isolation` 속성이 있으면, 트랜잭션 매니저가 커넥션의 격리 수준을 그 값으로 바꿨다가 끝나면 되돌린다.
- SQL로 바꿀 때 `SET SESSION TRANSACTION ISOLATION LEVEL ...`은 그 연결의 이후 트랜잭션 전부, `SESSION` 없이 쓴 `SET TRANSACTION ...`은 바로 다음 트랜잭션 하나에만 적용된다.

## 같은 조회를 두 번 할 때
찜 수를 한 트랜잭션 안에서 두 번 읽는 서비스가 있다고 하자.
1. 첫 `SELECT wish_count`를 실행한다. `REPEATABLE READ`면 이때 스냅샷이 만들어진다.
2. 다른 요청이 같은 행의 찜 수를 올리고 커밋한다.
3. 같은 `SELECT`를 다시 실행한다. `REPEATABLE READ`면 1과 같은 값, `READ COMMITTED`면 2가 반영된 값이다.
4. 이어서 `UPDATE`를 하면 두 단계 모두 스냅샷이 아니라 2가 반영된 최신 행을 잠그고 고친다.

자기 트랜잭션에서 고친 행은 스냅샷과 상관없이 바로 다음 조회에 보인다.

## 주의
- 3에서 읽은 값에 1을 더해 자바에서 `UPDATE ... SET wish_count = #{newCount}`로 쓰면 2의 변경을 덮어쓴다. 증가는 SQL 안에서 계산한다.
- MyBatis는 같은 `SqlSession` 안에서 같은 조회를 같은 인자로 다시 부르면 1차 캐시 결과를 돌려줄 수 있다. 3단계 차이를 테스트로 재현할 때 이 점도 감안한다.
- `@Transactional`이 없으면 문장마다 자동 커밋되어 "한 트랜잭션 안의 두 번 읽기" 자체가 없다.

## body-senior

격리 수준을 고르는 일은 동시성 문제를 서비스 전체 규칙으로 풀지, 문제 구간 하나로 풀지 정하는 일이다.

## 기본값 REPEATABLE READ의 대가
트랜잭션 안의 일반 조회가 흔들리지 않는 대신, 범위 조건으로 잠금 읽기나 `UPDATE`를 하면 찾은 행 사이의 빈 구간(갭)까지 잠가 그 구간에 새 행이 끼어드는 것을 막는다. 예측 가능한 결과를 얻지만, 쓰기가 몰리는 테이블에서는 잠금 범위가 넓어 대기와 교착 상태가 늘 수 있다.

## 다른 선택지
- `READ COMMITTED`: 갭 잠금을 대부분 쓰지 않아 경합이 줄고, 조건에 맞지 않은 행의 잠금도 일찍 푼다. 대신 같은 조회가 트랜잭션 안에서 달라지고, 범위 조회에 없던 행이 나타날 수 있다. 이 단계에서는 바이너리 로그를 행 기반으로 남겨야 한다.
- `SERIALIZABLE`: 트랜잭션 안의 일반 조회도 공유 잠금을 잡아 가장 엄격하다. 짧은 조회가 많은 웹 요청에서는 대기 비용이 커서 기본 선택이 되기 어렵다.
- 수준은 두고 구간만 보호: 잠금 읽기, `WHERE` 조건을 붙인 `UPDATE`와 영향 행 수 확인, 고유 제약, 버전 컬럼을 쓰는 낙관적 잠금이 있다. 바뀌는 범위가 작고 다른 기능에 영향이 없다.

## 실제로 생길 위험
- 수준을 올렸다고 안심하는 경우다. 어느 단계든 일반 `SELECT`로 읽은 값은 쓰는 순간 이미 낡았을 수 있다. 수준 변경으로 동시성 버그를 고쳤다는 코드는 읽고 쓰는 구간이 실제로 잠금이나 한 문장으로 보호되는지 먼저 확인한다.
- 메서드마다 다른 격리 수준이 섞이면 같은 테이블을 두고 결과 규칙이 기능마다 달라져, 버그 재현 조건을 찾기 어려워진다.

## diagram
sequenceDiagram
  participant A as 트랜잭션 A
  participant B as 트랜잭션 B
  participant D as DB
  A->>D: 잔액 조회 100
  B->>D: 잔액을 50으로 수정 후 커밋
  A->>D: 같은 조회 다시
  alt READ COMMITTED
    D-->>A: 50 (값이 바뀜)
  else REPEATABLE READ
    D-->>A: 100 (처음 본 그대로)
  end

## practice
- 대부분 기본값(InnoDB는 REPEATABLE READ)을 그대로 쓰고, 정말 필요한 곳만 바꾼다.
- 재고 차감처럼 읽고 고치는 흐름은 격리 수준만 믿지 말고 잠금 읽기나 조건부 UPDATE를 함께 쓴다.
- 트랜잭션은 짧게 유지해서 다른 트랜잭션이 오래 기다리지 않게 한다.
- 데드락이나 갱신 유실이 보이면 로그에서 두 트랜잭션의 순서를 먼저 그려 본다.

## interview
- **Q. 격리 수준은 무엇을 정하나요?**
  - 동시에 도는 트랜잭션이 서로의 변경을 언제 볼 수 있는지를 정한다.
- **Q. 더티 리드와 반복 불가능 읽기는 어떻게 달라요?**
  - 더티 리드는 커밋 전 값을 읽는 것이고, 반복 불가능 읽기는 같은 조회가 커밋된 변경 때문에 다른 값을 내는 것이다.
- **Q. 격리 수준을 높이면 무엇을 잃나요?**
  - 이상 현상은 줄지만 잠금과 충돌이 늘어 동시 처리 성능이 떨어진다.

## example

```sql
CREATE TABLE concepts (
  id         BIGINT PRIMARY KEY,
  name       VARCHAR(100) NOT NULL,
  wish_count INT NOT NULL DEFAULT 0
);

INSERT INTO concepts VALUES (1, '트랜잭션', 12), (2, '인덱스', 30);

-- 현재 세션의 격리 수준 (기본 REPEATABLE READ)
SELECT @@transaction_isolation;

-- REPEATABLE READ: 시작 순간 스냅샷을 만들고 끝까지 그 기준으로 읽는다
START TRANSACTION WITH CONSISTENT SNAPSHOT;
SELECT name, wish_count FROM concepts WHERE id = 1;
-- (다른 연결이 여기서 wish_count를 바꾸고 커밋해도 아래 조회는 같은 값을 본다)
SELECT name, wish_count FROM concepts WHERE id = 1;
-- 증가는 최신 행을 잠그고 SQL 안에서 계산한다. 자기 변경은 바로 보인다
UPDATE concepts SET wish_count = wish_count + 1 WHERE id = 1;
SELECT name, wish_count FROM concepts WHERE id = 1;
COMMIT;

-- 이 연결의 이후 트랜잭션을 READ COMMITTED로: SELECT마다 새 스냅샷
SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED;
SELECT @@transaction_isolation;
START TRANSACTION;
SELECT id, wish_count FROM concepts ORDER BY id;
-- (다른 연결의 커밋이 다음 조회에는 반영된다)
SELECT id, wish_count FROM concepts ORDER BY id;
COMMIT;

-- 기본값으로 되돌린 뒤, 바로 다음 트랜잭션 하나만 SERIALIZABLE로
SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ;
SET TRANSACTION ISOLATION LEVEL SERIALIZABLE;
START TRANSACTION;
SELECT wish_count FROM concepts WHERE id = 2;  -- 공유 잠금을 잡는 읽기가 된다
COMMIT;

-- 한 번만 적용한 설정은 끝났고 세션 값이 남아 있다
SELECT @@transaction_isolation;
```

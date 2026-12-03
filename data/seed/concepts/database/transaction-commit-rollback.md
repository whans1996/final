---
name: 트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK)
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/commit.html
---

## summary

트랜잭션은 여러 SQL 문을 "모두 반영하거나 모두 취소하는" 한 묶음으로 다루는 방법이다. START TRANSACTION으로 시작해 COMMIT으로 확정하고 ROLLBACK으로 되돌린다.

## body

## 핵심
- MySQL은 기본으로 autocommit이 켜져 있다. 문장 하나하나가 끝나자마자 확정되어 나중에 `ROLLBACK`으로 되돌릴 수 없다.
- `START TRANSACTION`은 `COMMIT`이나 `ROLLBACK`을 만날 때까지 autocommit을 끈다. 트랜잭션이 끝나면 autocommit은 이전 상태로 돌아간다.
- `COMMIT`은 묶음의 변경을 영구히 반영하고, `ROLLBACK`은 묶음의 변경을 모두 취소한다.
- `BEGIN`도 트랜잭션을 시작하지만, 옵션을 붙일 수 있는 `START TRANSACTION`이 권장 형태다.
- `SET autocommit = 0`은 현재 연결(세션)에만 적용된다.

## 주의
- 트랜잭션 도중에 다시 `START TRANSACTION`을 실행하면 진행 중이던 트랜잭션이 먼저 커밋된다. 그 뒤의 `ROLLBACK`은 앞 변경을 되돌리지 못한다.
- `CREATE TABLE`·`ALTER TABLE` 같은 일부 문장도 실행 전에 진행 중인 트랜잭션을 커밋한다(묵시적 커밋). 데이터 변경과 스키마 변경을 한 트랜잭션으로 묶으려 하지 않는다.
- 트랜잭션을 지원하지 않는 저장 엔진의 테이블은 변경이 바로 저장되어 `ROLLBACK`으로 취소되지 않는다. 함께 묶을 테이블은 InnoDB로 둔다.

## summary-beginner

여러 작업을 "전부 하거나, 하나도 안 하거나"로 묶는 상자예요. 상자를 열고 작업한 뒤 COMMIT하면 확정, ROLLBACK하면 상자 안의 작업이 모두 없던 일이 돼요.

## summary-junior

`START TRANSACTION`으로 autocommit을 잠시 끄고, 이어지는 `UPDATE`·`INSERT`를 `COMMIT`으로 한꺼번에 확정하거나 `ROLLBACK`으로 모두 취소한다. 끝나면 autocommit은 원래 상태로 돌아간다.

## summary-senior

트랜잭션 경계를 명시하면 여러 문장의 변경을 원자적으로 다룰 수 있다. 대신 경계 안에 묵시적 커밋 문장이나 비트랜잭션 테이블이 섞이면 그 보장이 조용히 깨지고, 경계가 길수록 잠금을 오래 쥔다.

## body-beginner

계좌 이체를 떠올려 보세요. 내 계좌에서 3만 원을 빼고 친구 계좌에 3만 원을 더해야 해요. 빼기만 되고 더하기 전에 문제가 생기면 돈이 사라지겠죠. 그래서 두 작업을 한 상자에 넣고, 둘 다 성공하면 확정하고 하나라도 실패하면 상자째 취소해요. 이 상자가 트랜잭션이에요.

## 용어
- **트랜잭션**: 함께 성공하거나 함께 취소되어야 하는 작업 묶음이에요.
- **COMMIT**: 묶음 안의 변경을 확정해요. 이후에는 취소할 수 없어요.
- **ROLLBACK**: 묶음 안의 변경을 모두 되돌려요.
- **autocommit**: 문장 하나가 끝날 때마다 자동으로 확정하는 설정이에요. MySQL은 처음에 켜져 있어요.

포인트를 쓰고 기록을 남기거나, 주문과 재고를 함께 바꾸는 코드처럼 두 테이블 이상을 같이 바꾸는 기능에서 만나게 돼요. 스프링의 `@Transactional`도 결국 이 묶음을 다루는 도구라서, SQL 수준의 동작을 먼저 알아 두면 이해가 쉬워요.

## body-junior

## 만나는 상황
포인트 차감 + 사용 기록 삽입처럼 한쪽만 반영되면 데이터가 어긋나는 서비스 메서드다. 서비스 코드의 트랜잭션 경계가 실제로 어떤 SQL 묶음이 되는지 읽을 때 이 문장들이 기준이 된다.

## 순서
1. `START TRANSACTION` — autocommit이 잠시 꺼진다.
2. `UPDATE`·`INSERT` 등을 실행한다. 아직 확정되지 않았다.
3. 모두 성공하면 `COMMIT`, 하나라도 실패하면 `ROLLBACK`.
4. 끝나면 autocommit이 이전 상태로 돌아간다.

확정을 마지막에 한 번만 하기 때문에, 중간에 실패해도 앞 문장들을 함께 취소할 수 있다.

## 고르는 기준
- 함께 바뀌어야 하는 문장이 둘 이상이면 트랜잭션으로 묶는다. 문장 하나는 autocommit으로 충분하다.
- 읽기만 하는 묶음은 `START TRANSACTION READ ONLY`로 의도를 드러낼 수 있다.

## 주의
- 문장 하나가 오류로 실패하면 보통 그 문장만 취소되고 트랜잭션은 계속 열려 있다(교착 상태로 실패하면 InnoDB가 트랜잭션 전체를 롤백한다). 나머지까지 취소하려면 `ROLLBACK`을 직접 실행해야 한다.
- 트랜잭션 안에서 `START TRANSACTION`을 다시 실행하면 앞 묶음이 커밋된다. 중첩 트랜잭션처럼 쓰지 않는다.
- `CREATE TABLE`처럼 묵시적 커밋을 일으키는 문장은 트랜잭션 밖에서 실행한다.

## body-senior

이 문법은 "기본은 문장 단위 확정(autocommit), 필요할 때만 묶음"으로 설계되어 있다. 짧은 쓰기가 대부분인 서비스에서는 편하지만, 묶음이 필요한 곳을 개발자가 빠짐없이 표시해야 한다.

## 다른 선택지와 고르는 기준
- `SET autocommit = 0`: 세션 전체를 묶음 모드로 바꾼다. autocommit은 세션 변수라서, 연결을 다시 쓰는 커넥션 풀에서는 바꾼 값이 그 연결을 다음에 쓰는 코드까지 이어질 수 있다. 묶음마다 경계를 여닫는 `START TRANSACTION`을 쓰는 편이 다루기 쉽다.
- `COMMIT AND CHAIN`: 커밋 직후 같은 격리 수준과 접근 모드로 새 트랜잭션을 바로 시작한다. 긴 일괄 작업을 구간별로 확정할 때 쓸 수 있다.
- `START TRANSACTION WITH CONSISTENT SNAPSHOT`: InnoDB의 `REPEATABLE READ`에서 시작 시점부터 일관된 읽기를 연다.

## 실제로 생길 위험
- 트랜잭션 안에 비트랜잭션 테이블 변경이 섞이면 `ROLLBACK` 뒤에도 그 변경만 남고 경고만 나온다.
- 문장 하나가 실패해 취소되어도 그 문장이 잡은 잠금은 트랜잭션이 끝날 때까지 남는다. 실패 처리 후 커밋·롤백을 빠뜨리면 다른 요청이 그 잠금을 기다리게 된다.
- `START TRANSACTION`은 `LOCK TABLES`로 잡은 테이블 잠금을 풀어 버린다. 두 기능을 섞어 쓰지 않는다.

## example

```sql
CREATE TABLE point_account (
  id      INT PRIMARY KEY,
  balance INT NOT NULL
) ENGINE = InnoDB;

INSERT INTO point_account VALUES (1, 100), (2, 0);

-- 1) 두 UPDATE를 한 묶음으로 확정한다
START TRANSACTION;
UPDATE point_account SET balance = balance - 30 WHERE id = 1;
UPDATE point_account SET balance = balance + 30 WHERE id = 2;
COMMIT;

-- 2) 중간에 문제가 생겼다고 보고 묶음을 모두 취소한다
START TRANSACTION;
UPDATE point_account SET balance = balance - 50 WHERE id = 1;
UPDATE point_account SET balance = balance + 50 WHERE id = 2;
ROLLBACK;

SELECT id, balance FROM point_account ORDER BY id;  -- 70, 30 (2번 묶음은 취소됨)

-- 3) 트랜잭션 안에서 START TRANSACTION을 다시 쓰면 앞 변경이 커밋된다
START TRANSACTION;
UPDATE point_account SET balance = balance - 10 WHERE id = 1;
START TRANSACTION;  -- 여기서 위 UPDATE가 확정된다
ROLLBACK;           -- 되돌릴 것이 없다

SELECT id, balance FROM point_account ORDER BY id;  -- 60, 30
```

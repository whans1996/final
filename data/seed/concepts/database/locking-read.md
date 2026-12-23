---
name: 잠금 읽기 (SELECT … FOR UPDATE)
category: database
difficulty: SENIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/innodb-locking-reads.html
prereq: 트랜잭션 격리 수준 (InnoDB)
ncs: 2001020413_19v4, 2001020405_19v4, 2001020414_19v4
---

## summary

잠금 읽기는 SELECT로 행을 읽으면서 그 행에 잠금을 걸어, 내 트랜잭션이 끝날 때까지 다른 트랜잭션이 고치지 못하게 한다. "남은 횟수를 확인하고 바로 차감하기"처럼 읽은 값에 따라 쓰는 흐름에 쓴다.

## body

## 핵심
- `SELECT ... FOR UPDATE`는 찾은 행에 배타 잠금을 건다. 다른 트랜잭션은 그 행을 `UPDATE`·`DELETE`하거나 잠금 읽기로 가져가려 하면 기다린다.
- `SELECT ... FOR SHARE`는 공유 잠금이다. 여러 트랜잭션이 함께 공유 잠금을 쥘 수 있지만, 그동안 아무도 그 행을 고치지 못한다.
- 잠금 읽기는 스냅샷이 아니라 가장 최근에 커밋된 값을 읽는다. 그래서 확인한 값과 곧 고칠 값이 같은 기준이다.
- 잠금은 트랜잭션이 `COMMIT`이나 `ROLLBACK`으로 끝날 때 풀린다. 스프링이라면 `@Transactional` 메서드가 끝나는 시점이다.
- 잠긴 행을 만났을 때 기본은 기다리기다. `NOWAIT`는 기다리지 않고 바로 오류를 내고, `SKIP LOCKED`는 잠긴 행을 빼고 나머지만 돌려준다.

## 주의
- 트랜잭션 밖(자동 커밋)에서 실행한 `FOR UPDATE`는 그 문장이 끝나자마자 잠금이 풀려 아무것도 지키지 못한다.
- 잠금을 걸지 않는 일반 `SELECT`는 잠긴 행도 기다리지 않고 스냅샷으로 읽는다. 잠금 읽기는 같은 행을 잠그거나 고치려는 쪽만 줄 세운다.
- `WHERE` 조건이 인덱스를 쓰지 못하면 조건에 맞는 행만이 아니라 훑고 지나간 행까지 잠길 수 있다.

## summary-beginner

공용 회의실 예약표에 "지금 제가 쓰는 중이에요" 팻말을 걸어 두는 것처럼, 읽은 줄에 표시를 걸고 내 일이 끝날 때까지 남이 그 줄을 못 고치게 하는 읽기 방법이에요.

## summary-junior

`@Transactional` 메서드 안에서 매퍼로 `SELECT ... FOR UPDATE`를 실행하면 읽은 행이 커밋·롤백까지 잠긴다. 확인용으로 행이 바뀌지만 않으면 될 때는 `FOR SHARE`, 기다리지 않으려면 `NOWAIT`, 잠긴 행을 건너뛰려면 `SKIP LOCKED`를 붙인다.

## summary-senior

잠금 읽기는 "확인한 값이 쓸 때까지 그대로"라는 보장을 사는 비관적 방식이다. 같은 행을 노리는 요청을 한 줄로 세우는 대가로 처리량이 그 행 하나에 묶이고 교착 상태 가능성을 떠안으므로, 조건부 UPDATE 한 문장으로 끝날 일인지 먼저 따진다.

## body-beginner

회사 공용 회의실을 예약한다고 해 볼게요. 예약표를 보니 3시가 비어 있어요. 그런데 내가 이름을 적으려는 사이 다른 사람도 같은 칸을 보고 이름을 적으면, 두 사람이 같은 시간에 회의실에 오게 돼요.

그래서 예약표를 보는 순간 "제가 쓰는 중이에요" 팻말을 걸어 두는 거예요. 팻말이 걸린 동안 다른 사람은 그 칸에 이름을 못 적고 기다려요. 내가 이름을 다 적고 팻말을 치우면 그때 다음 사람이 바뀐 예약표를 보고 판단해요. 잠금 읽기가 바로 이 팻말이에요.

보통의 읽기는 팻말 없이 보기만 해서, 내가 보는 사이에 다른 사람이 내용을 바꿀 수 있어요.

## 용어
- **잠금**: 다른 사람이 같은 데이터를 동시에 고치지 못하게 거는 표시예요.
- **트랜잭션**: 여러 작업을 한 덩어리로 묶어 함께 확정하거나 함께 취소하는 단위예요.
- **커밋·롤백**: 트랜잭션을 확정하는 것과 취소하는 것이에요. 이때 팻말(잠금)이 치워져요.
- **교착 상태**: 두 사람이 서로 상대의 팻말이 치워지기를 기다리며 둘 다 멈춰 버린 상태예요.

"하루에 분석은 세 번까지" 같은 제한처럼, 남은 횟수를 확인하고 곧바로 줄이는 기능을 만들 때 이 개념을 써요.

## body-junior

## 어디서 만나나
"남은 양을 읽고 → 확인하고 → 줄이는" 서비스 메서드다. 하루 분석 횟수 차감, 쿠폰 발급, 좌석 예약이 같은 모양이다. 매퍼 XML의 `<select>` 끝에 `FOR UPDATE`가 붙어 있으면 이 흐름인지 확인한다.

## 실행 순서
1. 서비스 메서드에 `@Transactional`을 붙여 메서드 전체를 트랜잭션 하나로 만든다.
2. 매퍼로 `SELECT used, daily_limit ... FOR UPDATE`를 실행한다. 다른 요청이 먼저 잠갔다면 여기서 기다린다.
3. 자바에서 `used < dailyLimit`인지 확인한다. 넘었으면 예외를 던져 롤백한다.
4. `used`를 올리는 `UPDATE`와 분석 행 `INSERT`를 실행한다.
5. 메서드가 끝나 커밋되면 잠금이 풀리고, 기다리던 요청이 올라간 `used`를 읽는다.

2가 3보다 먼저여야 확인과 쓰기 사이에 값이 바뀌지 않는다. 일반 `SELECT`로 읽으면 두 요청이 똑같이 "한 번 남음"을 보고 둘 다 통과할 수 있다.

## 주의
- 같은 클래스 안에서 `this.register()`처럼 자기 메서드를 부르면 스프링 프록시를 거치지 않아 `@Transactional`이 적용되지 않는다. 잠금이 문장 하나만큼만 유지된다.
- 잠근 상태에서 외부 API 호출이나 LLM 요청처럼 오래 걸리는 일을 하지 않는다. 그동안 같은 행을 노리는 요청이 모두 기다린다.
- 여러 행을 잠글 때는 요청마다 같은 순서(`ORDER BY id`)로 잠그기를 권한다. 순서가 엇갈리면 서로 기다리는 교착 상태가 생긴다.

## body-senior

잠금 읽기는 충돌이 일어나기 전에 막는 비관적 제어다. 같은 행을 노리는 요청이 그 행에서 차례로 처리되므로 정확성을 얻기 쉽지만, 인기 있는 행 하나에 요청이 몰리면 처리량이 그 행의 잠금 시간으로 제한된다.

## 다른 선택지와 고르는 기준
- 조건부 갱신 한 문장: 확인 내용이 "한도 미만이면 1 올리기" 정도라면 `UPDATE ... SET used = used + 1 WHERE ... AND used < daily_limit`를 실행하고 영향 행 수가 0인지로 판단한다. 잠금 구간이 문장 하나로 줄고 왕복도 한 번이다.
- 낙관적 잠금: 버전 컬럼을 두고 `WHERE version = ?`로 갱신해, 충돌이 드물 때 대기 없이 처리하고 충돌하면 재시도한다.
- 공유 잠금(`FOR SHARE`): 부모 행이 사라지거나 바뀌지만 않으면 되는 확인용이다. 읽은 행을 곧 고칠 거라면 처음부터 `FOR UPDATE`를 쓴다. 두 트랜잭션이 공유 잠금을 쥔 채 서로 배타 잠금으로 올리려 하면 교착 상태가 된다.
- 조인에서는 `FOR UPDATE OF 테이블`로 잠글 테이블을 좁힐 수 있다.

## 대기 정책
- 기본 대기는 `innodb_lock_wait_timeout`(기본 50초)까지 기다리다 오류를 낸다. 웹 요청이 그만큼 붙잡히지 않게 짧은 트랜잭션을 유지한다.
- `NOWAIT`는 혼잡할 때 바로 실패시켜 사용자에게 재시도를 안내할 때, `SKIP LOCKED`는 여러 작업자가 한 일감 테이블에서 겹치지 않게 하나씩 가져갈 때 맞는다. `SKIP LOCKED` 결과는 일관된 목록이 아니므로 화면 조회에는 쓰지 않는다.
- InnoDB는 교착 상태를 찾으면 한쪽 트랜잭션을 롤백시킨다. 롤백된 쪽은 처음부터 다시 시도하도록 만들어 둔다.

## example

```sql
CREATE TABLE analysis_quotas (
  user_id     BIGINT NOT NULL,
  quota_date  DATE NOT NULL,
  used        INT NOT NULL,
  daily_limit INT NOT NULL,
  PRIMARY KEY (user_id, quota_date)
);
CREATE TABLE analyses (
  id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  status  VARCHAR(20) NOT NULL,
  KEY idx_analyses_status (status, id)
);

INSERT INTO analysis_quotas VALUES (1, '2026-12-06', 2, 3);
INSERT INTO analyses (user_id, status) VALUES (2, 'QUEUED'), (3, 'QUEUED'), (4, 'QUEUED');

-- 남은 횟수를 읽는 순간 잠그고, 확인한 뒤 차감과 등록을 한 트랜잭션에서 한다
START TRANSACTION;
SELECT used, daily_limit FROM analysis_quotas
WHERE user_id = 1 AND quota_date = '2026-12-06' FOR UPDATE;
-- (애플리케이션이 used < daily_limit 을 확인했다고 가정)
UPDATE analysis_quotas SET used = used + 1 WHERE user_id = 1 AND quota_date = '2026-12-06';
INSERT INTO analyses (user_id, status) VALUES (1, 'QUEUED');
COMMIT;  -- 여기서 잠금이 풀린다

-- 잠금 없이 한 문장으로: 한도에 닿았으므로 영향 행 0
UPDATE analysis_quotas SET used = used + 1
WHERE user_id = 1 AND quota_date = '2026-12-06' AND used < daily_limit;
SELECT ROW_COUNT() AS changed;

-- 작업자가 대기 중인 분석 하나를 집는다: 다른 작업자가 잠근 행은 건너뛴다
START TRANSACTION;
SELECT id INTO @picked FROM analyses
WHERE status = 'QUEUED' ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED;
UPDATE analyses SET status = 'FETCHING' WHERE id = @picked;
COMMIT;

-- 확인만 할 때는 공유 잠금, 기다리지 않으려면 NOWAIT (잠겨 있으면 바로 오류)
START TRANSACTION;
SELECT status FROM analyses WHERE id = 1 FOR SHARE;
SELECT used FROM analysis_quotas WHERE user_id = 1 AND quota_date = '2026-12-06' FOR UPDATE NOWAIT;
COMMIT;

SELECT id, user_id, status FROM analyses ORDER BY id;
```

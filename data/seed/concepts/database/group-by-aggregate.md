---
name: GROUP BY와 집계 함수
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/aggregate-functions.html
prereq: JOIN (INNER·LEFT)
ncs: 2001020413_19v4, 2001020405_19v4, 2001020415_19v1
---

## summary

집계 함수(COUNT·SUM·AVG·MAX·MIN)는 여러 행을 값 하나로 줄인다. GROUP BY로 행을 묶어 두면 "사용자마다 퀴즈 응시 수"처럼 묶음별 숫자를 쿼리 한 번에 구한다.

## body

## 핵심
- `GROUP BY`에 적은 컬럼 값이 같은 행끼리 한 묶음이 되고, 집계 함수는 묶음마다 값 하나를 낸다. `GROUP BY`가 없으면 거른 행 전체가 한 묶음이다.
- `COUNT(*)`는 행 수, `COUNT(컬럼)`은 그 컬럼이 `NULL`이 아닌 행 수, `COUNT(DISTINCT 컬럼)`은 서로 다른 값의 수를 센다. `SUM`·`AVG`·`MAX`·`MIN`도 `NULL`은 빼고 계산한다.
- 묶음에 셀 값이 하나도 없으면 `COUNT`는 0을 돌려주고, `SUM`·`AVG`·`MAX`·`MIN`은 0이 아니라 `NULL`을 돌려준다.
- 행 단위 조건은 `WHERE`(묶기 전), 집계 결과에 대한 조건은 `HAVING`(묶은 뒤)에 쓴다.
- MySQL 8에서 `GROUP BY`는 결과를 정렬해 주지 않는다. 순서가 필요하면 `ORDER BY`를 따로 적는다.

## 주의
- `LEFT JOIN` 뒤 `COUNT(*)`는 짝이 없는 왼쪽 행도 1로 센다. 오른쪽 테이블의 컬럼(`COUNT(a.id)`)을 센다.
- 자식 테이블 두 개를 한 번에 조인하면 행이 곱해져 개수와 합계가 부푼다.
- 기본 설정(`ONLY_FULL_GROUP_BY`)에서는 묶음마다 값이 하나로 정해지지 않는 컬럼을 `SELECT`에 두면 오류다.
- `GROUP_CONCAT()` 결과는 `group_concat_max_len`(기본 1024바이트)에서 잘린다.

## summary-beginner

가계부 내역을 식비·교통비 같은 항목마다 묶어서 "항목별 사용 횟수", "항목별 합계"처럼 한 줄씩으로 줄이는 계산이에요. 무엇으로 묶을지는 GROUP BY에, 묶음마다 할 계산은 COUNT·SUM 같은 함수로 적어요.

## summary-junior

`GROUP BY` 컬럼으로 행을 묶고, 묶음마다 `COUNT()`·`SUM()`·`AVG()`·`MAX()`·`MIN()`을 계산한다. `COUNT(*)`와 `COUNT(컬럼)`은 `NULL`을 세는지가 다르고, 빈 묶음에서 `COUNT`만 0이고 나머지는 `NULL`이다.

## summary-senior

목록에 붙는 숫자를 어디서 만들지가 설계 질문이다. `GROUP BY` 한 번은 N+1 호출을 없애지만 조인 모양에 따라 숫자가 조용히 틀어지고, 미리 저장한 개수 컬럼은 읽기는 빠른 대신 쓰기마다 갱신과 잠금 경합을 부른다.

## body-beginner

가계부에 쓴 돈이 한 건씩 한 줄로 적혀 있다고 해 볼게요. "이번 달 식비로 몇 번 썼지?", "교통비는 모두 얼마지?"를 알고 싶으면 같은 항목끼리 모은 다음, 모은 묶음마다 세거나 더하면 돼요. 모으는 일이 `GROUP BY`, 묶음마다 하는 계산이 집계 함수예요.

왜이코드로 바꿔 보면 "사용자마다 퀴즈를 몇 번 풀었나", "사용자마다 남은 복습이 몇 개인가"를 구할 때 써요. 사용자 수만큼 쿼리를 따로 보내지 않고 쿼리 한 번으로 전부 구할 수 있어요.

한 가지 기억할 점이 있어요. 퀴즈를 한 번도 안 푼 사람의 "푼 횟수"는 0으로 나오지만, "점수 합계"는 0이 아니라 "값 없음(NULL)"으로 나와요. 셀 것이 없을 때 개수는 0이 맞지만, 합계는 낼 재료가 없기 때문이에요.

## 용어
- **집계 함수**: 여러 값을 받아 하나로 줄이는 함수예요. `COUNT`(개수), `SUM`(합), `AVG`(평균), `MAX`(가장 큰 값), `MIN`(가장 작은 값)이 있어요.
- **GROUP BY**: 어떤 컬럼 값이 같은 줄끼리 묶으라는 지시예요.
- **NULL**: 값이 비어 있다는 표시예요. 집계 함수는 이걸 빼고 계산해요.
- **HAVING**: 묶은 다음 "개수가 2개 이상인 묶음만"처럼 묶음을 고르는 조건이에요.

## body-junior

## 실행 순서
1. `FROM`·`JOIN`으로 행을 만든다.
2. `WHERE`로 행을 거른다.
3. `GROUP BY` 값이 같은 행끼리 묶고 묶음마다 집계 함수를 계산한다.
4. `HAVING`으로 묶음을 거른다.
5. `SELECT` 목록을 만들고 `ORDER BY`·`LIMIT`을 적용한다.

집계 값은 3단계에서 생기므로 `COUNT(*) >= 2` 같은 조건은 `HAVING`에만 쓸 수 있다. 반대로 `status = 'TODO'`처럼 행만 보고 판단할 조건은 `WHERE`에 둬야 묶을 행 자체가 줄어든다.

## ONLY_FULL_GROUP_BY 오류를 만났을 때
- 그 컬럼을 `GROUP BY`에 넣거나 집계 함수로 감싼다.
- 기본 키로 묶었다면 같은 테이블의 다른 컬럼은 그대로 고를 수 있다. 값이 키에 따라 하나로 정해진다는 것을 MySQL이 알기 때문이다.
- 오류를 피하려고 SQL 모드에서 이 옵션을 빼지 않는다. 묶음 안 어느 행의 값이 나올지 정해지지 않는다.

## MyBatis로 받을 때
- 별칭(`AS attempts`)을 결과 DTO 필드 이름과 맞추고 `resultType`으로 받는다.
- `SUM`·`AVG`·`MAX` 결과는 `NULL`일 수 있으므로 기본형 `int`·`long` 필드나 반환 타입으로 받지 않는다. 쿼리에서 `COALESCE(SUM(...), 0)`으로 0을 주거나 래퍼 타입으로 받는다.

## body-senior

목록 숫자를 만드는 방법은 셋이다. 행마다 `COUNT` 쿼리를 따로 보내면 N+1 호출이 된다. `GROUP BY` 한 번으로 모으면 호출은 하나지만 결과가 조인 모양에 민감해진다. 부모 테이블에 개수를 미리 저장하면(왜이코드 `concepts.wish_count`처럼) 읽기는 빠르지만, 쓰기마다 같은 트랜잭션에서 그 값을 고쳐야 하고 인기 있는 행 하나에 갱신이 몰리면 잠금 대기가 생긴다.

## 조인이 숫자를 틀리게 만드는 방식
사용자에 퀴즈 응시와 복습 계획을 함께 조인하면 사용자 한 명의 행이 (응시 수 × 복습 수)만큼 생겨 두 개수가 모두 부푼다. 오류가 나지 않으므로 테스트 데이터가 작을 때는 놓치기 쉽다. 개수는 `COUNT(DISTINCT ...)`로 되돌릴 수 있지만 합계는 되돌릴 수 없으므로, 자식 테이블마다 파생 테이블에서 먼저 집계하고 그 결과를 붙이는 편이 안전하다.

## 경계에서 정할 것
- "값 없음"과 0을 화면에서 구분해야 하는지 먼저 정한다. 평균 점수는 "아직 기록 없음"과 "0점"이 다른 뜻이라 `NULL`을 그대로 넘기는 편이 맞을 수 있고, 합계 표시는 `COALESCE`로 0을 주는 편이 단순하다.
- 아무 행의 값이어도 괜찮은 컬럼이라면 모드를 끄지 말고 `ANY_VALUE()`로 그 의도를 쿼리에 드러낸다.
- 소계·총계 줄이 필요하면 `WITH ROLLUP`으로 한 번에 받을 수 있다. 합계 줄은 묶음 컬럼이 `NULL`로 나오므로, 원래 `NULL`인 값과 구분하려면 `GROUPING()`을 함께 쓴다.

## example

```sql
CREATE TABLE users (id BIGINT PRIMARY KEY, nickname VARCHAR(30) NOT NULL);
CREATE TABLE quiz_attempts (
  id BIGINT PRIMARY KEY, user_id BIGINT NOT NULL,
  score INT NOT NULL, total INT NOT NULL, created_at DATETIME NOT NULL
);
CREATE TABLE review_plans (id BIGINT PRIMARY KEY, user_id BIGINT NOT NULL, status VARCHAR(10) NOT NULL);

INSERT INTO users VALUES (1, 'mina'), (2, 'jun'), (3, 'sora');
INSERT INTO quiz_attempts VALUES
  (100, 1, 4, 5, '2026-12-01 10:00:00'), (101, 1, 2, 5, '2026-12-02 10:00:00'),
  (102, 2, 5, 5, '2026-12-02 11:00:00');
INSERT INTO review_plans VALUES (200, 1, 'TODO'), (201, 1, 'DONE'), (202, 1, 'TODO'), (203, 2, 'TODO');

-- 사용자별 퀴즈 통계: 응시가 없는 sora는 attempts 0, avg_rate·last_attempt는 NULL
SELECT u.id, u.nickname,
       COUNT(a.id) AS attempts,
       COALESCE(SUM(a.score), 0) AS total_score,
       ROUND(AVG(a.score / a.total) * 100, 1) AS avg_rate,
       MAX(a.created_at) AS last_attempt
FROM users u
LEFT JOIN quiz_attempts a ON a.user_id = u.id
GROUP BY u.id          -- 기본 키로 묶어 u.nickname도 고를 수 있다
ORDER BY u.id;

-- WHERE는 묶기 전에 행을, HAVING은 묶은 뒤 묶음을 거른다
SELECT user_id, COUNT(*) AS todo_count
FROM review_plans
WHERE status = 'TODO'
GROUP BY user_id
HAVING COUNT(*) >= 2;

-- 잘못된 예: 자식 두 개를 함께 조인하면 mina는 2 × 3 = 6줄이 되어 두 개수 모두 6
SELECT u.id, COUNT(a.id) AS attempts, COUNT(r.id) AS plans
FROM users u
LEFT JOIN quiz_attempts a ON a.user_id = u.id
LEFT JOIN review_plans r ON r.user_id = u.id
GROUP BY u.id ORDER BY u.id;

-- 바로잡기: 자식마다 먼저 집계한 뒤 붙인다
SELECT u.id, COALESCE(a.cnt, 0) AS attempts, COALESCE(r.cnt, 0) AS plans
FROM users u
LEFT JOIN (SELECT user_id, COUNT(*) AS cnt FROM quiz_attempts GROUP BY user_id) a ON a.user_id = u.id
LEFT JOIN (SELECT user_id, COUNT(*) AS cnt FROM review_plans GROUP BY user_id) r ON r.user_id = u.id
ORDER BY u.id;

-- 빈 입력: COUNT는 0, 나머지 집계는 NULL
SELECT COUNT(*) AS n, SUM(score) AS s, MAX(score) AS m FROM quiz_attempts WHERE user_id = 3;

-- 상태별 개수와 마지막 합계 줄
SELECT status, COUNT(*) AS cnt FROM review_plans GROUP BY status WITH ROLLUP;
```

---
name: 윈도우 함수 (ROW_NUMBER·RANK·LAG)
category: database
difficulty: JUNIOR
reference: https://www.postgresql.org/docs/current/tutorial-window.html
prereq: GROUP BY와 집계 함수
ncs: 2001020414_19v4, 2001020413_19v4, 2001020415_19v1
---

## summary

윈도우 함수는 현재 행과 관련된 여러 행을 보고 값을 계산하되, 집계처럼 행을 하나로 줄이지 않고 행마다 결과를 붙인다. `OVER` 안의 `PARTITION BY`로 묶음을, `ORDER BY`로 순서를 정해 순번·순위·앞 행 값·누적 합을 구한다.

## body

## 핵심
- 함수 이름 뒤에 `OVER (...)`가 붙으면 윈도우 함수다. `OVER`가 함수가 볼 행의 범위를 정한다.
- `PARTITION BY user_id`는 같은 사용자 행끼리 묶고 묶음마다 따로 계산한다. 생략하면 결과 전체가 한 묶음이다.
- `OVER` 안의 `ORDER BY`는 묶음 안의 처리 순서이고, 쿼리 결과의 출력 순서와는 별개다.
- `ROW_NUMBER()`는 1부터 이어지는 순번, `RANK()`는 동점 뒤 번호를 건너뛰는 순위, `DENSE_RANK()`는 건너뛰지 않는 순위다. `LAG(값)`·`LEAD(값)`은 앞·뒤 행의 값이고 없으면 `NULL`이다.
- `SUM`·`AVG` 같은 집계 함수도 `OVER`를 붙이면 윈도우 함수가 된다. `OVER` 안에 `ORDER BY`가 있으면 묶음 처음부터 현재 행(과 동점 행)까지의 누적 값이, 없으면 묶음 전체 값이 나온다.

## 주의
- 윈도우 함수는 `SELECT` 목록과 `ORDER BY`에만 쓸 수 있고 `WHERE`·`GROUP BY`·`HAVING`에는 쓸 수 없다. 결과로 거르려면 서브쿼리 안에서 계산하고 밖에서 거른다.
- `ROW_NUMBER()`는 `ORDER BY` 값이 같은 행끼리의 순서를 정하지 않는다. 결과를 고정하려면 `id` 같은 컬럼을 정렬에 덧붙인다.

## summary-beginner

반별 성적표에서 각 학생 줄은 그대로 두고, 옆 칸에 "반에서 몇 등"이나 "지난 시험보다 몇 점 올랐는지"를 적어 주는 계산이에요. 묶어서 한 줄로 줄이는 합계와 달리 줄 수가 그대로예요.

## summary-junior

`ROW_NUMBER() OVER (PARTITION BY user_id ORDER BY attempted_at DESC)`처럼 묶음과 순서를 정해 행마다 값을 붙인다. "사용자별 최근 N건"은 서브쿼리에서 순번을 붙이고 밖에서 `WHERE pos <= N`으로 거른다. 동점 순위는 `RANK`·`DENSE_RANK`, 직전 값 비교는 `LAG`다.

## summary-senior

윈도우 함수는 행을 줄이지 않고 묶음 단위 계산을 붙여 순번·순위·직전 값·누적 합을 쿼리 한 번의 결과로 표현한다. 다만 집계 뒤에 계산되므로 필터에 쓸 수 없고, 프레임 기본값을 모르면 누적 값과 마지막 값이 예상과 달라진다.

## body-beginner

반별 시험 성적표를 떠올려 볼게요. "반마다 평균"을 구하면 반 하나가 한 줄로 줄어들어요. 그런데 학생 한 명 한 명의 줄은 그대로 두고, 그 옆 칸에 "우리 반에서 몇 등", "지난 시험보다 몇 점 올랐나"를 적고 싶을 때가 있어요. 이게 윈도우 함수예요.

"우리 반에서"가 묶음(`PARTITION BY`)이고, "점수 높은 순으로"가 묶음 안의 순서(`ORDER BY`)예요. 계산할 때 같은 반 친구들 줄을 창문(window)으로 들여다보듯 함께 본다고 생각하면 돼요.

동점자가 있을 때 등수를 매기는 방법도 고를 수 있어요. 1등, 2등, 2등 다음을 4등으로 할지(`RANK`), 3등으로 할지(`DENSE_RANK`)예요.

## 용어
- **윈도우 함수**: 현재 행과 관련된 여러 행을 보고 값을 계산해, 행마다 결과를 붙이는 함수예요.
- **파티션**: `PARTITION BY`로 나눈 묶음이에요. 계산은 묶음 안에서만 해요.
- **순번**: 1, 2, 3처럼 빠짐없이 이어지는 번호예요.
- **동점**: 정렬 기준 값이 같은 행이에요.
- **누적 합**: 처음부터 지금 행까지 더한 값이에요.

## 언제 보게 되나
"사용자마다 최근 퀴즈 3건", "개념별 점수 순위", "직전 시도보다 점수가 올랐나" 같은 화면을 만들 때 써요. 매퍼 SQL에 `OVER (`가 보이면 윈도우 함수예요.

## body-junior

## 사용자별 최근 2건 구하기 (예제 2번)
1. 안쪽 쿼리에서 `ROW_NUMBER() OVER (PARTITION BY user_id ORDER BY attempted_at DESC, id DESC) AS pos`로 사용자마다 최신순 번호를 붙인다. 행 수는 그대로다.
2. `id DESC`를 덧붙여 시각이 같은 행의 순서도 정한다. 정하지 않으면 동점 행끼리의 번호가 실행마다 달라질 수 있다.
3. 바깥 쿼리에서 `WHERE pos <= 2`로 거른다. 윈도우 함수는 `WHERE`보다 나중에 계산되므로 같은 쿼리의 `WHERE`에는 쓸 수 없다.

## 함수 고르기
- 동점을 같은 등수로 두려면 `RANK()`(뒤 번호를 건너뜀) 또는 `DENSE_RANK()`(건너뛰지 않음). 점수 100, 90, 90, 80이면 각각 1·2·2·4와 1·2·2·3이다.
- 앞 행과 비교하려면 `LAG(score)`다. 두 칸 앞은 `LAG(score, 2)`, 없을 때 기본값은 세 번째 인자로 준다.
- 같은 `OVER` 정의를 여러 함수가 쓰면 `WINDOW w AS (...)`로 한 번 정의하고 `OVER w`로 부른다.

## 주의
- 집계 함수에 `OVER (ORDER BY ...)`를 붙이면 묶음 전체가 아니라 현재 행까지의 누적이 된다. 묶음 전체 값이 필요하면 `ORDER BY`를 빼거나 프레임을 끝까지로 넓힌다.
- 윈도우 함수는 일반 집계 뒤에 계산된다. 그래서 집계 결과를 윈도우 함수의 인자로 넣을 수는 있지만 그 반대는 안 된다.

## body-senior

## 설계 의도
집계는 묶음을 한 행으로 줄인다. 윈도우 함수는 행의 정체성을 유지한 채 묶음 계산을 붙여, 순번·순위·직전 값·누적 합을 쿼리 한 번의 결과로 표현한다.

## 프레임
- 각 행에는 프레임(묶음 안에서 일부 함수가 보는 행 집합)이 있다. `ORDER BY`가 있으면 기본 프레임은 묶음 시작부터 현재 행과 그 동점 행까지, 없으면 묶음 전체다.
- 그래서 `ORDER BY`를 준 `LAST_VALUE`는 묶음의 마지막이 아니라 현재 행(또는 마지막 동점 행) 값을 돌려주기 쉽다. 묶음 끝까지 보려면 `ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING`으로 프레임을 넓힌다.
- 누적 합에서 정렬 값이 같은 행은 같은 프레임에 들어가 같은 누적 값을 받는다. 행마다 다른 누적을 원하면 정렬 기준에 유일한 컬럼을 덧붙인다.

## 다른 선택지와 위험
- 윈도우 함수로 거르는 쿼리는 안쪽에서 대상 행 전체에 번호를 붙인 뒤 거른다. 안쪽 `WHERE`로 대상 행을 먼저 줄여 둔다.

## diagram
flowchart LR
  T[(quiz_attempts 행 전체)] --> P[PARTITION BY user_id로 묶음 나누기]
  P --> O[묶음 안에서 ORDER BY로 줄 세우기]
  O --> F[행마다 순번·순위·LAG 값 붙이기]
  F --> R[행 수는 그대로인 결과]
  R --> W[밖의 쿼리에서 순번으로 거르기]

## practice
- "그룹별 상위 N건"은 서브쿼리에서 `ROW_NUMBER()`를 붙이고 바깥에서 거른다.
- `OVER`의 `ORDER BY`에는 유일한 컬럼을 덧붙여 동점 행의 순서를 고정한다.
- 누적 합과 묶음 전체 값을 구분해서 `ORDER BY` 유무와 프레임을 정한다.
- 같은 창 정의를 여러 번 쓰면 `WINDOW` 절로 한 번만 적는다.

## interview
- **Q. 윈도우 함수와 GROUP BY 집계는 무엇이 다른가요?**
  - 집계는 묶음을 한 행으로 줄이고, 윈도우 함수는 행을 그대로 둔 채 묶음 계산 결과를 행마다 붙인다.
- **Q. ROW_NUMBER, RANK, DENSE_RANK의 차이는요?**
  - 동점 처리다. ROW_NUMBER는 동점에도 다른 번호, RANK는 같은 등수 뒤 번호를 건너뛰고, DENSE_RANK는 건너뛰지 않는다.
- **Q. 윈도우 함수 결과로 WHERE에서 거를 수 있나요?**
  - 없다. WHERE보다 나중에 계산되므로 서브쿼리 안에서 계산하고 바깥에서 거른다.

## example

```sql
CREATE TABLE quiz_attempts (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id      BIGINT NOT NULL,
  concept_id   BIGINT NOT NULL,
  score        INT NOT NULL,
  attempted_at DATETIME NOT NULL
);

INSERT INTO quiz_attempts (user_id, concept_id, score, attempted_at) VALUES
  (1, 10, 60, '2026-12-01 09:00:00'),
  (1, 10, 80, '2026-12-03 09:00:00'),
  (1, 11, 90, '2026-12-05 09:00:00'),
  (2, 10, 100, '2026-12-02 10:00:00'),
  (2, 10, 90, '2026-12-04 10:00:00'),
  (3, 10, 90, '2026-12-06 11:00:00');

-- 1 사용자마다 최신순 번호: 행 수는 그대로다
SELECT user_id, concept_id, score, attempted_at,
       ROW_NUMBER() OVER (PARTITION BY user_id ORDER BY attempted_at DESC, id DESC) AS pos
FROM quiz_attempts;

-- 2 사용자마다 최근 2건: 안쪽에서 번호를 붙이고 바깥에서 거른다
SELECT user_id, concept_id, score
FROM (
  SELECT user_id, concept_id, score,
         ROW_NUMBER() OVER (PARTITION BY user_id ORDER BY attempted_at DESC, id DESC) AS pos
  FROM quiz_attempts
) AS ranked
WHERE pos <= 2;

-- 3 개념 10의 점수 100, 90, 90, 80, 60 → RANK 1·2·2·4·5, DENSE_RANK 1·2·2·3·4
SELECT user_id, score,
       RANK() OVER w AS rnk,
       DENSE_RANK() OVER w AS dense_rnk
FROM quiz_attempts
WHERE concept_id = 10
WINDOW w AS (ORDER BY score DESC);

-- 4 직전 시도보다 몇 점 올랐나: 첫 시도는 앞 행이 없어 NULL
SELECT user_id, attempted_at, score,
       score - LAG(score) OVER (PARTITION BY user_id ORDER BY attempted_at) AS diff
FROM quiz_attempts;

-- 5 집계 함수 + OVER: ORDER BY가 있으면 누적, 없으면 묶음 전체
SELECT user_id, attempted_at, score,
       SUM(score) OVER (PARTITION BY user_id ORDER BY attempted_at) AS running_total,
       AVG(score) OVER (PARTITION BY user_id) AS user_avg
FROM quiz_attempts;
```

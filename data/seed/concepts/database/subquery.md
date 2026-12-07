---
name: 서브쿼리 (IN·EXISTS·스칼라)
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/subqueries.html
ncs: 2001020413_19v4, 2001020405_19v4, 2001020415_19v1
prereq: JOIN (INNER·LEFT)
---

## summary

서브쿼리는 SQL 문장 안에 괄호로 넣은 또 하나의 SELECT다. "퀴즈에 나온 적 있는 카드"처럼 다른 테이블에서 구한 결과를 조건이나 값으로 쓸 때, 질문을 단계별로 나눠 적게 해 준다.

## body

## 핵심
- 서브쿼리는 `SELECT`뿐 아니라 `INSERT`·`UPDATE`·`DELETE` 안에도 들어갈 수 있다. 서브쿼리를 품은 쪽을 바깥 쿼리라고 한다.
- 돌려주는 모양이 값 하나(스칼라), 열 하나, 표 전체 중 무엇이냐에 따라 놓을 수 있는 자리가 다르다. 스칼라는 `=` 비교나 `SELECT` 목록에, 열 하나는 `IN` 뒤에, 표는 `FROM` 절(파생 테이블)에 둔다.
- 바깥 행의 값을 안에서 참조하는 서브쿼리를 상관 서브쿼리라고 한다. `EXISTS (SELECT 1 FROM ... WHERE q.concept_id = c.id)`처럼 바깥 행마다 짝이 있는지 물을 때 쓴다.
- `EXISTS`는 안쪽이 한 행이라도 돌려주는지만 본다. 그래서 안쪽 `SELECT` 목록에 무엇을 적든 결과가 같다.

## 주의
- 스칼라 자리에 둔 서브쿼리가 두 행 이상을 돌려주면 실행 중에 오류가 난다.
- `NOT IN (SELECT ...)`은 안쪽 결과에 `NULL`이 하나라도 있으면 어떤 행도 참이 되지 않아 결과가 비어 버린다. 짝이 없는 행을 찾을 때는 `NOT EXISTS`가 안전하다.
- MySQL은 `UPDATE`·`DELETE`하는 테이블을 같은 문장의 서브쿼리에서 읽는 것을 막는다. 대상 id를 먼저 조회하거나 조인 형태의 `UPDATE`로 바꾼다.

## summary-beginner

질문 안에 작은 질문을 하나 더 넣는 방법이에요. "퀴즈에 나온 카드 번호 목록"을 먼저 구하고, 그 목록에 든 카드만 고르는 식으로 두 단계를 한 문장에 적어요.

## summary-junior

서브쿼리는 결과 모양에 맞는 자리에 둔다. 값 하나는 `=`나 `SELECT` 목록, 열 하나는 `IN`, 존재 여부는 `EXISTS`·`NOT EXISTS`, 표는 `FROM` 절이다. 안쪽에 `NULL`이 섞일 수 있으면 `NOT IN` 대신 `NOT EXISTS`를 쓴다.

## summary-senior

서브쿼리는 질문을 부분별로 나눠 읽기 쉽게 하고 1:N 조인의 행 불어남을 피하게 해 준다. 대신 같은 결과를 조인·파생 테이블·CTE로도 쓸 수 있어, 읽는 사람의 이해와 옵티마이저가 고를 계획을 함께 보고 형태를 정한다.

## body-beginner

학교 도서관에서 "이번 달에 책을 빌린 학생 이름"을 알고 싶다고 해 볼게요. 먼저 대출 기록에서 학생 번호만 모으고, 그다음 학생 명부에서 그 번호를 가진 이름을 찾으면 돼요. 이 두 단계를 한 문장에 담는 것이 서브쿼리예요. 안쪽 질문(번호 모으기)을 괄호 안에 넣고, 바깥 질문(이름 찾기)이 그 결과를 써요.

바이브노트로 바꾸면 "퀴즈 문항에 한 번이라도 나온 개념 카드"를 고를 때 써요. 문항 표에서 카드 번호를 모으고, 카드 표에서 그 번호의 카드를 고르는 거예요.

조심할 점이 하나 있어요. "나온 적 없는 카드"를 찾으려고 `NOT IN`을 쓰면, 문항 표에 카드 번호가 빈 칸(NULL)인 줄이 하나만 있어도 결과가 통째로 비어 버려요. 빈 칸이 "어떤 번호인지 모름"이라서, 그 번호가 아니라고 확신할 수 없기 때문이에요.

## 용어
- **서브쿼리**: SQL 문장 안에 괄호로 넣은 `SELECT`예요.
- **바깥 쿼리**: 서브쿼리를 품고 있는 문장이에요.
- **IN**: "이 목록 안에 있나?"를 묻는 말이에요.
- **EXISTS**: "짝이 하나라도 있나?"를 묻는 말이에요.
- **스칼라**: 값 딱 하나를 뜻해요. 예: 카드마다 문항 수 하나.

## body-junior

## 만나는 상황
MyBatis 매퍼에서 "이미 찜한 카드인가"처럼 존재 여부를 볼 때 `EXISTS`, 다른 테이블에서 모은 id로 거를 때 `IN`, 목록의 행마다 개수 하나를 붙일 때 스칼라 서브쿼리를 만난다.

## 고르는 기준
- 존재 여부만 필요: `EXISTS`. 짝이 여럿이어도 바깥 행이 한 번만 나온다.
- 짝이 없는 행: `NOT EXISTS`. 바이브노트 `quiz_questions.concept_id`처럼 `NULL`을 허용하는 컬럼을 안쪽에서 고르면 `NOT IN`은 결과가 비므로 쓰지 않는다.
- 오른쪽 테이블 컬럼도 결과에 보여야 함: 서브쿼리가 아니라 JOIN.
- 집계 결과를 다시 거르거나 여러 컬럼을 붙여야 함: `FROM (SELECT ... GROUP BY ...) AS t` 파생 테이블. 파생 테이블에는 별칭이 꼭 있어야 한다.

## 읽는 순서
1. 괄호 안쪽부터 읽고 "무엇을 돌려주는지(값·열·표)"를 먼저 정한다.
2. 안쪽이 바깥 별칭(`c.id`)을 참조하면 상관 서브쿼리다. 바깥 행 하나마다 안쪽 조건이 그 행 값으로 바뀐다고 읽는다.
3. 바깥 쿼리가 그 결과를 어떤 자리에서 쓰는지 본다.

## 주의
- 스칼라 서브쿼리가 늘 한 행이라는 가정은 고유 제약이나 집계 함수로 보장될 때만 믿는다. 테스트 데이터에서 한 행이었다고 운영에서도 한 행인 것은 아니다.
- JOIN으로 바꿔 쓸 때는 두 방식의 결과 행 수가 같은지 확인한다. 1:N이면 JOIN 쪽에서 바깥 행이 반복된다.

## body-senior

서브쿼리를 고르는 기준은 "사람이 읽기 쉬운 형태"와 "행이 불어나지 않는 형태"다. 존재 여부를 묻는 질문을 조인으로 쓰면 1:N에서 행이 반복되어 `DISTINCT`로 다시 줄여야 하지만, `EXISTS`로 쓰면 질문이 문장 모양 그대로 드러난다.

## 다른 선택지와 고르는 기준
- JOIN: 오른쪽 컬럼이 결과에 필요할 때. MySQL 8 옵티마이저는 `IN`·`EXISTS` 서브쿼리를 세미조인으로 바꿔 처리하기도 하므로, 성능만 보고 조인으로 고쳐 쓸 필요는 줄었다. 계획은 `EXPLAIN`으로 확인한다.
- CTE(`WITH ... AS (...)`): 같은 중간 결과를 한 문장에서 여러 번 쓰거나, 서브쿼리가 겹겹이 중첩되어 읽기 어려울 때 이름을 붙여 위로 꺼낸다.
- 스칼라 서브쿼리 여러 개 vs 파생 테이블 하나: 행마다 개수를 서너 개 붙이면 서브쿼리가 같은 테이블을 여러 번 읽는다. 한 번 집계한 파생 테이블을 조인하는 편이 읽기도 실행도 단순할 수 있다.

## 실제로 생길 위험
- `NOT IN`은 오늘 `NULL`이 없어서 맞게 동작하다가, 참조 동작이 `SET NULL`인 컬럼에 `NULL`이 처음 생기는 날 결과가 조용히 비어 버린다. 오류가 나지 않아 화면이 빈 것으로만 드러난다.
- 바깥 행이 많은 목록에서 상관 서브쿼리를 쓰면 옵티마이저가 바꿔 주지 못하는 형태일 때 행마다 안쪽을 다시 실행할 수 있다. 목록 쿼리는 운영 규모 데이터로 `EXPLAIN`을 확인하기를 권한다.

## example

```sql
CREATE TABLE concepts (id BIGINT PRIMARY KEY, name VARCHAR(100) NOT NULL, category VARCHAR(50) NOT NULL);
CREATE TABLE quiz_questions (id BIGINT PRIMARY KEY, concept_id BIGINT NULL, question VARCHAR(200) NOT NULL);
CREATE TABLE concept_wishes (
  user_id BIGINT NOT NULL, concept_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, concept_id)
);

INSERT INTO concepts VALUES
  (10, 'JOIN', 'database'), (11, '인덱스', 'database'), (12, 'Pinia', 'vue'), (13, 'useState', 'react');
INSERT INTO quiz_questions VALUES
  (100, 10, 'LEFT JOIN 결과는?'), (101, 10, 'ON과 WHERE의 차이는?'),
  (102, 12, 'store는 언제 쓰나?'), (103, NULL, '카드가 지워진 문항');
INSERT INTO concept_wishes VALUES (1, 11), (1, 12), (2, 10);

-- IN: 퀴즈에 나온 적 있는 카드 (JOIN, Pinia)
SELECT name FROM concepts
WHERE id IN (SELECT concept_id FROM quiz_questions);

-- EXISTS (상관): 1번 사용자가 찜한 카드
SELECT c.name FROM concepts c
WHERE EXISTS (SELECT 1 FROM concept_wishes w WHERE w.concept_id = c.id AND w.user_id = 1);

-- NOT IN 함정: 103번 문항의 NULL 때문에 결과가 비어 버린다
SELECT name FROM concepts
WHERE id NOT IN (SELECT concept_id FROM quiz_questions);

-- NOT EXISTS: 퀴즈에 한 번도 나오지 않은 카드 (인덱스, useState)
SELECT c.name FROM concepts c
WHERE NOT EXISTS (SELECT 1 FROM quiz_questions q WHERE q.concept_id = c.id);

-- 스칼라 서브쿼리: 카드마다 문항 수 하나
SELECT c.name,
       (SELECT COUNT(*) FROM quiz_questions q WHERE q.concept_id = c.id) AS question_count
FROM concepts c ORDER BY c.id;

-- 파생 테이블: 카테고리별 찜 수를 먼저 구하고 다시 거른다
SELECT t.category, t.wishes
FROM (SELECT c.category, COUNT(*) AS wishes
      FROM concept_wishes w JOIN concepts c ON c.id = w.concept_id
      GROUP BY c.category) AS t
WHERE t.wishes >= 2;

-- 스칼라 자리에 여러 행이 오면 오류다
-- SELECT name FROM concepts WHERE id = (SELECT concept_id FROM quiz_questions WHERE concept_id IS NOT NULL);
```

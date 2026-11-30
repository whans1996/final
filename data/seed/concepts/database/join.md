---
name: JOIN (INNER·LEFT)
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/join.html
---

## summary

JOIN은 여러 테이블의 행을 조건으로 이어 붙여 한 결과로 만든다. INNER JOIN은 양쪽에 짝이 있는 행만, LEFT JOIN은 왼쪽 행을 모두 남기고 짝이 없으면 오른쪽을 NULL로 채운다.

## body

## 핵심
- `ON` 절은 테이블을 어떻게 이을지, `WHERE` 절은 결과에 어떤 행을 남길지 정하는 데 쓴다.
- `LEFT JOIN`에서 오른쪽에 맞는 행이 없으면 오른쪽 컬럼이 모두 `NULL`인 행이 대신 붙는다.
- 짝이 없는 왼쪽 행만 찾으려면 `LEFT JOIN ... WHERE 오른쪽.id IS NULL`로 쓴다.
- MySQL에서 `JOIN`, `INNER JOIN`, `CROSS JOIN`은 같은 뜻이다. 조건이 없으면 모든 조합(카테시안 곱)이 나온다.

## 주의
- `LEFT JOIN` 뒤 `WHERE`에 오른쪽 테이블 컬럼 조건(`WHERE c.status = 'OPEN'`)을 두면, `NULL`로 채워진 행이 그 조건을 통과하지 못해 빠진다. 결과가 사실상 INNER JOIN과 같아진다. 오른쪽 행을 고르는 조건은 `ON`에 둔다.
- 쉼표 조인(`FROM a, b`)과 `JOIN`을 섞으면 쉼표의 우선순위가 낮아 `Unknown column ... in 'on clause'` 오류가 날 수 있다. 쉼표 대신 `JOIN`으로 통일한다.
- `ON` 절은 자기 피연산자 테이블만 참조할 수 있다. 아직 이어 붙이지 않은 테이블의 컬럼을 쓰면 오류다.

## summary-beginner

두 표를 공통 번호로 나란히 붙여 보는 방법이에요. 짝이 있는 줄만 보려면 INNER, 왼쪽 표는 빠짐없이 보고 짝이 없으면 빈칸으로 두려면 LEFT를 써요.

## summary-junior

`INNER JOIN ... ON`은 조건이 맞는 행 쌍만 돌려주고, `LEFT JOIN ... ON`은 왼쪽 행을 모두 돌려주며 짝이 없을 때 오른쪽 컬럼을 `NULL`로 채운다. 이어 붙이는 조건은 `ON`, 결과를 거르는 조건은 `WHERE`에 둔다.

## summary-senior

`LEFT JOIN`은 "왼쪽 행은 빠지지 않는다"는 보장을 주는 대신 `NULL`이 섞인 행을 다뤄야 하는 부담을 준다. 조건을 `ON`과 `WHERE` 중 어디에 두느냐가 그 보장을 지킬지 깨뜨릴지를 정한다.

## body-beginner

학생 명단과 동아리 가입 명단을 떠올려 보세요. 두 명단에 같은 학번이 있으면 한 줄로 붙여 볼 수 있어요. 이게 JOIN이에요.

INNER JOIN은 양쪽 명단에 모두 있는 학생만 보여 줘요. 동아리에 가입하지 않은 학생은 결과에서 빠져요. LEFT JOIN은 왼쪽(학생 명단)을 빠짐없이 보여 주고, 동아리 정보가 없는 학생은 그 칸을 비워 둬요. DB에서는 이 빈칸이 `NULL`이에요.

## 용어
- **ON**: 두 표를 어떤 기준으로 붙일지 적는 곳이에요. 예: `ON s.id = m.student_id`.
- **NULL**: "값이 없음"을 뜻하는 특별한 표시예요.
- **왼쪽·오른쪽 테이블**: `FROM` 바로 뒤가 왼쪽, `JOIN` 뒤가 오른쪽이에요.

게시글 목록에 작성자 이름을 같이 보여 주거나, 댓글이 하나도 없는 글까지 목록에 띄울 때 JOIN을 쓰게 돼요. "빠지면 안 되는 쪽"을 왼쪽에 두고 LEFT JOIN을 고르면 돼요.

## body-junior

## 핵심
- `INNER JOIN t2 ON 조건`: 조건을 만족하는 행 쌍만 남는다. `INNER`는 생략해 `JOIN`으로 써도 같다.
- `LEFT JOIN t2 ON 조건`: 왼쪽 행은 모두 남고, 맞는 오른쪽 행이 없으면 오른쪽 컬럼이 `NULL`인 행이 붙는다.
- `USING (col)`: 양쪽에 같은 이름의 컬럼이 있을 때 `ON a.col = b.col` 대신 쓴다. `SELECT *` 결과에 그 컬럼이 한 번만 나온다.
- `RIGHT JOIN`도 있지만, 다른 DB와의 호환을 위해 `LEFT JOIN`으로 바꿔 쓰는 편이 권장된다.

## 순서
1. `FROM`의 왼쪽 테이블과 `JOIN`의 오른쪽 테이블을 `ON` 조건으로 잇는다. `LEFT JOIN`이면 짝 없는 왼쪽 행에 `NULL` 행을 붙인다.
2. 이어진 결과에 `WHERE` 조건을 적용해 행을 거른다.
3. 그래서 오른쪽 컬럼 조건을 `WHERE`에 두면 1단계에서 붙은 `NULL` 행이 2단계에서 걸러진다.

## 주의
- "댓글 없는 글도 보여 주고, 댓글은 승인된 것만" 같은 요구라면 `LEFT JOIN comment c ON c.post_id = p.id AND c.approved = 1`처럼 조건을 `ON`에 넣는다. `WHERE c.approved = 1`로 쓰면 댓글 없는 글이 사라진다.
- 짝 없는 행 찾기는 `WHERE 오른쪽.id IS NULL`이 정석이다. 이때는 `WHERE`에 두는 것이 맞다.
- 테이블 별칭(`post p`)을 붙이고 컬럼마다 별칭을 앞에 적어 어느 테이블 것인지 드러낸다.

## body-senior

조인의 의미는 `ON`과 `WHERE`의 역할 분리에서 나온다. `ON`은 행을 어떻게 짝지을지, `WHERE`는 짝지은 결과에서 무엇을 남길지를 정한다. INNER JOIN에서는 두 곳에 둔 조건의 결과가 같아 차이가 드러나지 않지만, LEFT JOIN에서는 같은 조건이 위치에 따라 다른 결과를 낸다. AI가 쓴 쿼리에서 LEFT JOIN을 보면 오른쪽 컬럼 조건이 어디 있는지부터 확인한다.

`USING`과 `NATURAL JOIN`은 공통 컬럼을 하나로 합쳐(coalesce) 보여 준다. 짧게 쓸 수 있지만 `NATURAL JOIN`은 이름이 같은 모든 컬럼을 조건으로 삼으므로, 나중에 `created_at` 같은 컬럼이 양쪽에 생기면 조건이 바뀐다. 명시적인 `ON`이 변경에 강하다.

쉼표 조인은 `JOIN`보다 우선순위가 낮아, 두 방식을 섞으면 `ON` 절이 예상과 다른 피연산자를 보게 되어 오류가 난다. 한 쿼리에서는 한 방식만 쓴다.

조인 순서는 보통 옵티마이저가 정한다. `STRAIGHT_JOIN`으로 왼쪽 테이블을 먼저 읽도록 강제할 수 있지만, 옵티마이저 선택이 나쁜 드문 경우에만 쓴다. 한 조인에는 테이블을 최대 61개까지 참조할 수 있다.

## example

```sql
CREATE TABLE post (
  id    INT PRIMARY KEY,
  title VARCHAR(50) NOT NULL
);

CREATE TABLE comment (
  id       INT PRIMARY KEY,
  post_id  INT NOT NULL,
  approved TINYINT NOT NULL,
  body     VARCHAR(100) NOT NULL
);

INSERT INTO post VALUES (1, '공지'), (2, '질문'), (3, '잡담');
INSERT INTO comment VALUES (10, 1, 1, '확인'), (11, 1, 0, '스팸'), (12, 2, 0, '대기 중');

-- INNER: 댓글이 있는 글만 (3번 글은 빠짐)
SELECT p.title, c.body
FROM post p
JOIN comment c ON c.post_id = p.id;

-- LEFT + ON에 조건: 모든 글이 남고, 승인 댓글이 없으면 body가 NULL
SELECT p.title, c.body
FROM post p
LEFT JOIN comment c ON c.post_id = p.id AND c.approved = 1;

-- LEFT + WHERE에 조건: NULL 행이 걸러져 1번 글만 남는다 (사실상 INNER)
SELECT p.title, c.body
FROM post p
LEFT JOIN comment c ON c.post_id = p.id
WHERE c.approved = 1;

-- 댓글이 하나도 없는 글 찾기
SELECT p.title
FROM post p
LEFT JOIN comment c ON c.post_id = p.id
WHERE c.id IS NULL;
```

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
- 화면 하나에 여러 테이블의 정보가 필요할 때 쓴다. 게시글 목록에 작성자 이름을 붙이거나, 글마다 댓글을 붙이는 경우다.
- `JOIN`(`INNER JOIN`)은 `ON` 조건에 맞는 짝이 있는 행만 남긴다.
- `LEFT JOIN`은 왼쪽 테이블 행을 모두 남기고, 짝이 없으면 오른쪽 컬럼을 `NULL`로 채운다.
- 짝을 짓는 조건은 `ON`, 결과에서 걸러 낼 조건은 `WHERE`에 둔다.

## 주의
- `LEFT JOIN` 뒤 `WHERE`에 오른쪽 테이블 컬럼 조건을 두면 `NULL`로 채운 행이 빠져 INNER JOIN과 같은 결과가 된다.
- 1:N 관계(글 하나에 댓글 여러 개)를 조인하면 왼쪽 행이 짝의 수만큼 반복된다. 개수를 세거나 `LIMIT`으로 자를 때 기준이 조인된 행 수가 된다.
- 반복된 행은 `DISTINCT`로 가릴 수 있지만, 그러면 조인 조건이 틀린 원인이 숨는다. `DISTINCT`가 보이면 조인 조건부터 다시 본다.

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

## 만나는 상황
MyBatis 매퍼에서 게시글 상세를 작성자·댓글과 함께 가져올 때 자주 본다. MyBatis에서는 조인한 SQL을 쓰고 `<resultMap>`의 `<collection>`으로 댓글 행들을 글 하나의 목록으로 묶는 방식이 있다.

## 고르는 기준
- 결과에서 빠지면 안 되는 쪽을 `FROM` 뒤(왼쪽)에 둔다.
- 오른쪽 짝이 반드시 있으면(글마다 작성자가 있다) `JOIN`, 없을 수 있으면(댓글 없는 글) `LEFT JOIN`을 고른다.
- 오른쪽 행 중 일부만 붙이려면(승인된 댓글만) 그 조건을 `ON`에 둔다. 왼쪽 행 자체를 거르는 조건(특정 작성자의 글만)은 `WHERE`에 둔다.

## 순서
1. `ON` 조건으로 짝을 짓는다. `LEFT JOIN`이면 짝 없는 왼쪽 행에 `NULL`로 채운 오른쪽을 붙인다.
2. 그 결과에 `WHERE`를 적용한다.

그래서 `WHERE c.approved = 1`처럼 오른쪽 컬럼 조건을 `WHERE`에 두면 1단계에서 붙인 `NULL` 행이 2단계에서 사라지고, 댓글 없는 글이 목록에서 빠진다.

## 주의
- 두 테이블 모두 `id` 같은 이름의 컬럼이 있으면 `c.id AS comment_id`처럼 별칭을 붙여야 resultMap이 값을 엉뚱한 속성에 넣지 않는다.
- 글 목록에 댓글을 조인한 채 `LIMIT 10`을 걸면 글 10개가 아니라 조인된 행 10개로 잘린다.

## body-senior

조인은 "한 번의 쿼리로 여러 테이블을 가져온다"는 선택이다. 왕복이 한 번으로 줄고 짝짓기를 DB가 처리하지만, 1:N 관계에서는 왼쪽 행이 반복된 넓은 결과를 받아 애플리케이션에서 다시 묶어야 한다.

## 다른 선택지와 고르는 기준
- 쿼리 나누기: 글 목록을 먼저 페이지로 자른 뒤, 그 글들의 댓글을 `IN (...)`으로 한 번 더 가져온다(MyBatis `<foreach>`). 페이지 기준이 정확하고 행이 반복되지 않는다.
- MyBatis 중첩 select(`<collection select="...">`)는 쓰기 쉽지만 글마다 쿼리가 하나씩 더 나가는 N+1 문제가 생긴다. 목록 화면에서는 피한다.
- 짝이 있는지 없는지만 알면 될 때는 조인 대신 `EXISTS`·`NOT EXISTS` 서브쿼리를 쓰면 행이 불어나지 않는다.

## 실제로 생길 위험
- `LEFT JOIN`을 써 놓고 `WHERE`에 오른쪽 조건을 두어 조용히 INNER JOIN이 되는 경우다. 테스트 데이터에 "짝 없는 행"이 없으면 놓친다.
- 1:N 조인 위에서 `COUNT(*)`나 `SUM()`을 하면 반복된 행까지 세어 숫자가 부풀려진다.
- `LEFT JOIN` 결과의 `NULL`은 자바 객체의 필드에 그대로 들어올 수 있으므로, 서비스·화면 코드가 그 경우를 처리하는지 확인한다.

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

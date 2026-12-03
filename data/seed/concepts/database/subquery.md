---
name: 서브쿼리 (IN·EXISTS·스칼라)
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/subqueries.html
ncs: 2001020413_19v4, 2001020405_19v4, 2001020415_19v1
---

## summary

서브쿼리는 다른 SQL 문 안에 괄호로 넣은 SELECT다. "글을 쓴 적 있는 회원"처럼 다른 테이블의 결과를 조건이나 값으로 쓸 때, 질문을 단계별로 나눠 적게 해 준다.

## body

## 핵심
- 서브쿼리는 바깥 문장 안에 괄호로 감싼 `SELECT`다. 바깥 문장은 `SELECT`뿐 아니라 `INSERT`·`UPDATE`·`DELETE`도 될 수 있다.
- 돌려주는 모양에 따라 값 하나(스칼라), 행 하나, 열 하나, 표 전체로 나뉜다.
- `WHERE id IN (SELECT ...)`는 서브쿼리가 돌려준 열 값 목록에 들어 있는지 본다.
- `WHERE EXISTS (SELECT 1 FROM ... WHERE 바깥 컬럼과 비교)`는 짝이 되는 행이 하나라도 있는지만 본다. 바깥 행의 값을 참조하는 이런 서브쿼리를 상관 서브쿼리라고 한다.
- `SELECT` 목록에 넣은 스칼라 서브쿼리는 바깥 행마다 값 하나(예: 글 수)를 붙인다.

## 주의
- 스칼라 자리(`=` 비교, `SELECT` 목록)의 서브쿼리가 두 행 이상을 돌려주면 오류가 난다. 집계 함수나 고유 키 조건으로 한 행만 나오게 쓴다.
- `NOT IN (SELECT col ...)`은 서브쿼리 결과에 `NULL`이 섞이면 아무 행도 돌려주지 않는다. "없는 것"을 찾을 때는 `NOT EXISTS`를 쓰는 편이 안전하다.
- 같은 결과를 JOIN으로 쓸 수 있으면 두 방식의 결과 행 수가 같은지 확인한다. 1:N 조인은 바깥 행을 반복시키지만 `IN`·`EXISTS`는 반복시키지 않는다.

## summary-beginner

질문 안에 작은 질문을 하나 더 넣는 방법이에요. "글을 쓴 사람 번호 목록"을 먼저 구하고, 그 목록에 든 회원만 고르는 식으로 단계를 나눠 적을 수 있어요.

## summary-junior

`WHERE col IN (SELECT ...)`는 값 목록 포함 여부, `WHERE EXISTS (SELECT 1 ... WHERE 바깥 컬럼 비교)`는 짝 행 존재 여부, `SELECT` 목록의 `(SELECT COUNT(*) ...)`는 행마다 값 하나를 계산한다.

## summary-senior

서브쿼리는 문장을 부분별로 떼어 읽게 해 주고 복잡한 조인·UNION을 대신할 길을 준다. 대신 같은 질문을 조인과 서브쿼리 중 무엇으로 쓰느냐에 따라 행 수와 NULL 처리가 달라지므로 그 차이를 알고 골라야 한다.

## body-beginner

도서관에서 "이번 달에 책을 빌린 학생 명단"을 뽑는다고 해 봐요. 먼저 대출 기록에서 학생 번호를 모으고, 그다음 학생 명부에서 그 번호에 해당하는 이름을 찾지요. SQL에서는 이 두 단계를 한 문장에 적을 수 있는데, 안쪽에 들어간 질문이 서브쿼리예요.

서브쿼리는 늘 괄호로 감싸요. 안쪽 결과를 "이 목록에 있나?"(IN), "짝이 하나라도 있나?"(EXISTS), "값 하나"(스칼라)로 바깥에서 써요.

## 용어
- **서브쿼리**: 다른 SQL 문 안에 괄호로 넣은 `SELECT`예요.
- **바깥 쿼리**: 서브쿼리를 품고 있는 문장이에요.
- **IN**: 값이 목록 안에 있는지 확인해요.
- **EXISTS**: 조건에 맞는 행이 하나라도 있으면 참이에요.
- **스칼라**: 값 딱 하나를 말해요. 예: 글 개수 `3`.

회원 목록에 "글 수"를 같이 보여 주거나, 이미 북마크한 카드인지 확인하는 SQL에서 만나게 돼요.

## body-junior

## 만나는 상황
MyBatis 매퍼에서 "이미 북마크했는가", "팀원인가"처럼 존재 여부를 볼 때 `EXISTS`, 다른 테이블에서 구한 id 목록으로 거를 때 `IN`, 목록에 글 수·최근 점수를 붙일 때 스칼라 서브쿼리를 쓴다.

## 고르는 기준
- 짝이 있는지만 알면 될 때: `EXISTS`. 안쪽 `SELECT` 목록은 결과에 쓰이지 않으므로 보통 `SELECT 1`로 쓴다.
- 짝이 없는 행을 찾을 때: `NOT EXISTS`. `NOT IN`은 안쪽 결과에 `NULL`이 있으면 결과가 비어 버린다.
- 오른쪽 테이블의 컬럼도 결과에 보여야 할 때: 서브쿼리 대신 JOIN을 쓴다.
- 행마다 집계 값 하나가 필요할 때: 스칼라 서브쿼리, 또는 `GROUP BY`한 결과를 조인한다.

## 순서
상관 서브쿼리(`EXISTS (... WHERE p.member_id = m.id)`)는 바깥 행의 값을 받아 조건을 판단한다. 그래서 안쪽 `WHERE`에 바깥 별칭을 빠뜨리면 모든 바깥 행에 같은 결과가 나온다.

## 주의
- 스칼라 자리의 서브쿼리가 두 행 이상을 돌려주면 오류가 난다. `MAX()`·`COUNT()`나 고유 키 조건으로 한 행을 보장한다.
- JOIN으로 바꿀 때 1:N이면 바깥 행이 반복되므로 `DISTINCT`가 필요한지 결과 행 수로 확인한다.

## body-senior

서브쿼리는 문장의 각 부분을 따로 떼어 읽게 해 주고, 복잡한 조인이나 UNION이 필요할 작업을 다른 방식으로 적게 해 준다. 얻는 것은 의도가 드러나는 SQL이고, 내주는 것은 같은 질문을 쓰는 여러 형태 사이의 미묘한 차이를 직접 관리해야 한다는 점이다.

## 다른 선택지와 고르는 기준
- JOIN: 오른쪽 컬럼이 결과에 필요하면 JOIN이 맞다. 존재 여부만 볼 때 JOIN을 쓰면 1:N에서 행이 불어나 `DISTINCT`로 다시 줄여야 한다.
- 파생 테이블(`FROM (SELECT ...) AS t`): 집계 결과를 한 번 만들고 여러 컬럼을 붙일 때 스칼라 서브쿼리를 여러 개 쓰는 것보다 읽기 쉽다.
- `ANY`·`ALL` 비교: 목록 전체와 크기를 비교할 때 쓰지만, 읽는 사람이 헷갈리기 쉬우니 `MAX()`·`MIN()` 비교로 바꿀 수 있는지 먼저 본다.

## 실제로 생길 위험
- 스칼라 서브쿼리가 테스트 데이터에서는 한 행이었다가 운영 데이터에서 두 행이 되어 오류가 나는 경우다. 고유 제약이 그 한 행을 보장하는지 확인한다.
- 실행 계획은 옵티마이저가 정하므로, 목록 화면처럼 바깥 행이 많은 쿼리는 `EXPLAIN`으로 서브쿼리 처리 방식을 확인하는 편이 좋다.

## example

```sql
CREATE TABLE member (
  id   INT PRIMARY KEY,
  name VARCHAR(30) NOT NULL
);

CREATE TABLE post (
  id        INT PRIMARY KEY,
  member_id INT NULL,
  title     VARCHAR(50) NOT NULL
);

INSERT INTO member VALUES (1, '민지'), (2, '서준'), (3, '하린');
INSERT INTO post VALUES (10, 1, '첫 글'), (11, 1, '두 번째 글'), (12, 2, '질문'), (13, NULL, '탈퇴 회원 글');

-- IN: 글을 쓴 적 있는 회원 (민지, 서준)
SELECT name FROM member
WHERE id IN (SELECT member_id FROM post);

-- EXISTS: 같은 질문을 상관 서브쿼리로 (바깥 m.id를 안에서 참조)
SELECT m.name FROM member m
WHERE EXISTS (SELECT 1 FROM post p WHERE p.member_id = m.id);

-- NOT IN: post.member_id에 NULL이 있어 결과가 비어 버린다
SELECT name FROM member
WHERE id NOT IN (SELECT member_id FROM post);

-- NOT EXISTS: 글이 없는 회원 (하린)
SELECT m.name FROM member m
WHERE NOT EXISTS (SELECT 1 FROM post p WHERE p.member_id = m.id);

-- 스칼라 서브쿼리: 회원마다 글 수 하나
SELECT m.name,
       (SELECT COUNT(*) FROM post p WHERE p.member_id = m.id) AS post_count
FROM member m;

-- JOIN으로 바꾸면 1:N이라 민지가 두 번 나온다 → DISTINCT가 필요
SELECT DISTINCT m.name
FROM member m
JOIN post p ON p.member_id = m.id;
```

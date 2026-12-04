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
- 다른 테이블에서 구한 id 목록으로 거를 때는 `WHERE id IN (SELECT ...)`처럼 열 하나를 돌려주는 서브쿼리를 쓴다.
- 짝이 되는 행이 있는지만 볼 때는 `WHERE EXISTS (SELECT 1 FROM ... WHERE 바깥 컬럼과 비교)` 형태를 쓰기를 권한다.
- 행마다 글 수 같은 값 하나를 붙이고 싶다면 `SELECT` 목록에 스칼라 서브쿼리를 두는 방법을 권한다.

## 주의
- 서브쿼리는 돌려주는 결과 종류에 따라 쓸 수 있는 자리가 정해지는 경우가 많으므로, `=` 비교나 `SELECT` 목록 같은 스칼라 자리에는 값 하나를 돌려주는 서브쿼리를 둔다. 스칼라 자리에서 서브쿼리가 두 행 이상이면 오류가 나므로, 집계 함수나 고유 키 조건으로 한 행만 나오게 한다.
- `NOT IN (SELECT col ...)`을 쓸 때는 서브쿼리 결과에 `NULL`이 섞일 수 있는지 먼저 확인하기를 권한다. `NOT IN`은 안쪽 결과에 `NULL`이 있으면 행이 하나도 안 남을 수 있으니, "없는 것"을 찾을 때는 `NOT EXISTS`로도 써 보고 결과를 비교해 본다.
- 같은 결과를 JOIN으로 쓸 수 있으면 두 방식의 결과 행 수가 같은지 확인한다.

## summary-beginner

질문 안에 작은 질문을 하나 더 넣는 방법이에요. "글을 쓴 사람 번호 목록"을 먼저 구하고, 그 목록에 든 회원만 고르는 식으로 단계를 나눠 적을 수 있어요.

## summary-junior

서브쿼리는 값 하나·행 하나·열 하나·표를 돌려주고, 결과 종류에 따라 `=` 비교, `IN`·`ANY`, `EXISTS`·`NOT EXISTS`, `FROM` 절의 파생 테이블처럼 쓸 수 있는 자리가 달라진다.

## summary-senior

서브쿼리는 문장을 부분별로 떼어 읽게 해 주고 복잡한 조인·UNION을 대신할 길을 준다. 대신 같은 질문이라도 1:N 조인은 행이 반복될 수 있고, `NOT IN` 서브쿼리는 안쪽에 NULL이 있으면 결과가 달라질 수 있다. 바꿔 쓸 때는 결과를 비교해 본다.

## body-beginner

도서관에서 "이번 달에 책을 빌린 학생 명단"을 뽑는다고 해 봐요. 먼저 대출 기록에서 학생 번호를 모으고, 그다음 학생 명부에서 그 번호에 해당하는 이름을 찾지요. SQL에서는 이 두 단계를 한 문장에 적을 수 있는데, 안쪽에 들어간 질문이 서브쿼리예요.

서브쿼리는 늘 괄호로 감싸요. 안쪽 결과를 "이 목록에 있나?"(IN), "짝이 하나라도 있나?"(EXISTS), "값 하나"(스칼라)로 바깥에서 써요.

## 용어
- **서브쿼리**: 다른 SQL 문 안에 괄호로 넣은 `SELECT`예요.
- **바깥 쿼리**: 서브쿼리를 품고 있는 문장이에요.
- **IN**: "이 목록에 들어 있나?"를 물을 때 쓰는 낱말로 기억해 두면 좋아요.
- **EXISTS**: "짝이 하나라도 있나?"를 물을 때 쓰는 낱말로 기억해 두면 좋아요.
- **스칼라**: 값 딱 하나를 말해요.

회원 목록에 "글 수"를 같이 보여 주거나, 이미 북마크한 카드인지 확인하는 SQL에서 만나게 돼요.

## body-junior

## 만나는 상황
MyBatis 매퍼에서 "이미 북마크했는가", "팀원인가"처럼 존재 여부를 볼 때 `EXISTS`, 다른 테이블에서 구한 id 목록으로 거를 때 `IN`, 목록에 글 수·최근 점수를 붙일 때 스칼라 서브쿼리를 쓴다.

## 고르는 기준
- 짝이 있는지만 알면 될 때는 `EXISTS`를 쓰기를 권한다. MySQL은 `EXISTS` 안쪽의 `SELECT` 목록을 보지 않으므로 `SELECT *`든 `SELECT 1`이든 결과가 같다.
- 짝이 없는 행을 찾을 때는 `NOT EXISTS`를 쓰는 편이 좋다. `NOT IN`은 안쪽에 `NULL`이 있으면 '알 수 없음'이 되어 행이 하나도 남지 않을 수 있으니, 쓰려면 안쪽 결과에 `NULL`이 섞이는지 먼저 확인하기를 권한다.
- 오른쪽 테이블의 컬럼도 결과에 보여야 할 때: 서브쿼리 대신 JOIN을 쓴다.
- 행마다 집계 값 하나가 필요하면 스칼라 서브쿼리와 `GROUP BY`한 결과의 조인 중에서 고르기를 권한다.

## 중첩과 바깥 별칭
서브쿼리는 바깥 쿼리 안에 중첩되고, 서브쿼리 안에 다시 서브쿼리를 넣을 수도 있다. 상관 서브쿼리는 바깥 행의 값을 안쪽 조건에 가져와 읽는다 (실제 실행 방식은 옵티마이저가 정한다). `EXISTS` 안쪽 `WHERE`에는 `p.member_id = m.id`처럼 바깥 별칭과의 비교를 빠뜨리지 않는 편이 좋다.

## 주의
- 서브쿼리는 돌려주는 결과 종류에 따라 쓸 수 있는 자리가 정해지는 경우가 많으므로, 스칼라 자리에는 값 하나만 나오는 서브쿼리를 둔다. `MAX()`·`COUNT()`나 고유 키 조건으로 한 행을 보장한다.
- JOIN으로 바꿀 때 1:N이면 바깥 행이 반복되므로 `DISTINCT`가 필요한지 결과 행 수로 확인한다.

## body-senior

서브쿼리는 문장의 각 부분을 따로 떼어 읽게 해 주고, 복잡한 조인이나 UNION이 필요할 작업을 다른 방식으로 적게 해 준다. 얻는 것은 의도가 드러나는 SQL이고, 내주는 것은 같은 질문을 쓰는 여러 형태 사이의 미묘한 차이를 직접 관리해야 한다는 점이다.

## 다른 선택지와 고르는 기준
- JOIN: 오른쪽 컬럼이 결과에 필요하면 JOIN이 맞다. 존재 여부만 볼 때 JOIN을 쓰면 1:N에서 행이 불어나 `DISTINCT`로 다시 줄여야 한다.
- 파생 테이블(`FROM (SELECT ...) AS t`): 집계 결과를 한 번 만들고 여러 컬럼을 붙일 때 스칼라 서브쿼리를 여러 개 쓰는 것보다 읽기 쉽다.
- `ANY`·`ALL` 비교: 목록 전체와 크기를 비교할 때 쓰지만, 읽는 사람이 헷갈리기 쉬우니 `MAX()`·`MIN()` 비교로 바꿀 수 있는지 먼저 본다. 다만 안쪽 결과가 비었거나 NULL이 있으면 결과가 달라질 수 있으니 그 경우를 확인한다.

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

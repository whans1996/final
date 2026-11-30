---
name: GROUP BY와 집계 함수
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/aggregate-functions.html
---

## summary

집계 함수(COUNT·SUM·AVG·MAX·MIN)는 여러 행의 값을 하나로 줄인다. GROUP BY와 함께 쓰면 "글마다 댓글 수"처럼 묶음별 통계를 한 번의 쿼리로 구할 수 있다.

## body

## 핵심
- 집계 함수는 따로 적힌 예외가 없으면 `NULL` 값을 무시한다.
- `COUNT(*)`는 `NULL`이 있어도 행 수를 세고, `COUNT(col)`은 `col`이 `NULL`이 아닌 행만 센다. `COUNT(DISTINCT col)`은 서로 다른 값의 수다.
- `GROUP BY` 없이 집계 함수를 쓰면 전체 행을 한 묶음으로 본다.
- 맞는 행이 없을 때 `COUNT()`는 `0`을, `SUM()`·`AVG()`·`MAX()`·`MIN()`은 `NULL`을 돌려준다.
- `GROUP_CONCAT()`은 묶음 안의 값을 쉼표로 이어 한 문자열로 만든다.

## 주의
- `LEFT JOIN`으로 붙인 뒤 `COUNT(*)`를 쓰면 짝이 없는 행도 1로 센다. 댓글 없는 글을 0으로 세려면 `COUNT(c.id)`처럼 오른쪽 테이블 컬럼을 센다.
- 행이 없으면 `SUM()`이 `0`이 아니라 `NULL`이다. Java에서 `long`으로 받으려면 `COALESCE(SUM(x), 0)`처럼 기본값을 준다.
- `GROUP_CONCAT()` 결과는 `group_concat_max_len`(기본 1024) 길이에서 잘린다. 긴 목록을 이걸로 만들지 말고 따로 조회한다.
- `SUM()`·`AVG()`에 날짜·시간 컬럼을 그대로 넣으면 숫자로 바뀌며 값이 망가진다.

## summary-beginner

반 학생들의 점수를 "반마다 평균", "반마다 인원수"처럼 묶어서 한 줄로 줄여 주는 계산이에요. 묶는 기준을 GROUP BY에 적어요.

## summary-junior

`GROUP BY` 컬럼으로 행을 묶고, 묶음마다 `COUNT()`·`SUM()`·`AVG()`·`MAX()`·`MIN()`으로 값을 하나 계산한다. `COUNT(*)`와 `COUNT(col)`은 `NULL` 처리 방식이 다르다.

## summary-senior

집계 함수가 `NULL`을 무시하고 빈 입력에 `NULL`을 돌려주는 규칙은 SQL의 일관성을 지키지만, 그 결과를 받는 애플리케이션이 0과 "값 없음"을 직접 구분해야 하는 부담을 남긴다.

## body-beginner

반 성적표를 떠올려 보세요. 학생이 한 줄씩 적힌 표에서 "1반 평균 점수", "2반 학생 수"를 알고 싶다면 같은 반끼리 묶은 다음 묶음마다 계산하면 돼요. 묶는 일이 `GROUP BY`, 묶음마다 하는 계산이 집계 함수예요.

`GROUP BY`를 쓰지 않고 집계 함수만 쓰면 표 전체를 한 묶음으로 계산해요. 예를 들어 `SELECT COUNT(*) FROM student`는 전체 학생 수 한 줄을 돌려줘요.

## 용어
- **집계 함수**: 여러 값을 받아 하나로 줄이는 함수예요. `COUNT`(개수), `SUM`(합), `AVG`(평균), `MAX`(최댓값), `MIN`(최솟값)이 있어요.
- **GROUP BY**: 어떤 컬럼 값이 같은 행끼리 묶으라는 지시예요.
- **NULL**: 값이 비어 있다는 표시예요. 집계 함수는 보통 이걸 빼고 계산해요.

게시글마다 댓글 수, 사용자마다 학습한 카드 수, 날짜별 가입자 수처럼 목록 화면에 숫자를 붙일 때 자주 보게 돼요.

## body-junior

## 핵심
- `COUNT(*)`: 행 수. `COUNT(1)`과 성능이 같다(InnoDB).
- `COUNT(col)`: `col`이 `NULL`이 아닌 행 수. 맞는 행이 없으면 `0`이다.
- `COUNT(DISTINCT a, b)`: `NULL`이 없는 서로 다른 조합의 수.
- `SUM()`·`AVG()`: 정수·`DECIMAL` 인자에는 `DECIMAL`, `FLOAT`·`DOUBLE` 인자에는 `DOUBLE`을 돌려준다. `COUNT()`는 `BIGINT`다.
- `GROUP_CONCAT(col ORDER BY col SEPARATOR ', ')`: 묶음 안 값을 이어 붙인다. 기본 구분자는 쉼표다.

## 순서
1. `FROM`·`JOIN`으로 행을 만든다.
2. `GROUP BY` 컬럼 값이 같은 행끼리 묶는다.
3. 묶음마다 집계 함수를 계산해 한 행으로 줄인다.

그래서 `LEFT JOIN` 결과에 집계를 하면, 짝이 없어 `NULL`로 채워진 행도 묶음 안에 들어간다. 이때 무엇을 세느냐(`*`인지 오른쪽 컬럼인지)로 결과가 달라진다.

## 주의
- 매퍼 반환 타입을 `long`으로 두고 `SUM()`을 받으면 행이 없을 때 `NULL`이 와서 문제가 된다. `COALESCE(SUM(amount), 0)`으로 바꾸거나 래퍼 타입으로 받는다.
- `SELECT` 목록에는 `GROUP BY` 컬럼과 집계 결과만 두는 습관을 들인다. 집계할 것이 없는데 중복 제거만 하려고 `GROUP BY`를 쓴 쿼리라면 의도를 다시 확인한다.
- InnoDB는 내부 행 수를 따로 들고 있지 않아 `COUNT(*)`도 행을 훑는다. 큰 테이블의 전체 개수는 느릴 수 있다.

## body-senior

집계 규칙의 기본 원칙은 "`NULL`은 모르는 값이므로 계산에서 뺀다"다. 그래서 `COUNT(col)`과 `COUNT(*)`가 갈리고, 빈 입력에 대해 `COUNT()`만 `0`, 나머지는 `NULL`을 낸다. 이 구분을 화면까지 끌고 갈지, 쿼리에서 `COALESCE`로 접을지를 정하는 것이 설계 결정이다.

InnoDB의 `COUNT(*)`는 현재 트랜잭션에 보이는 행만 세므로, 내부 카운터 없이 가장 작은 보조 인덱스를 훑는다. 정확성을 얻는 대신 큰 테이블에서 비용을 치른다. 대략적인 개수면 `SHOW TABLE STATUS`, 정확하고 빠른 개수가 필요하면 애플리케이션이 관리하는 카운터 테이블이 대안이다. 다만 카운터 테이블은 동시 갱신이 많으면 병목이 될 수 있다.

`GROUP_CONCAT()`은 편하지만 `group_concat_max_len`에서 조용히 잘린다. 값을 크게 올리면 메모리 부족 위험이 있고, 실제 상한은 `max_allowed_packet`이 정한다. 묶음 안의 목록이 필요하면 `JSON_ARRAYAGG()`로 JSON 배열을 만들 수도 있지만, 원소 순서가 정해지지 않는다는 점을 감안한다.

대부분의 집계 함수는 `OVER` 절을 붙여 윈도 함수로도 쓸 수 있다. 행을 줄이지 않고 묶음별 합계를 옆에 붙이고 싶을 때의 대안이다.

## example

```sql
CREATE TABLE post (
  id    INT PRIMARY KEY,
  title VARCHAR(50) NOT NULL
);

CREATE TABLE comment (
  id      INT PRIMARY KEY,
  post_id INT NOT NULL,
  likes   INT NOT NULL
);

INSERT INTO post VALUES (1, '공지'), (2, '질문'), (3, '잡담');
INSERT INTO comment VALUES (10, 1, 3), (11, 1, 5), (12, 2, 1);

-- 잘못된 예: COUNT(*)는 댓글 없는 3번 글도 1로 센다
SELECT p.id, p.title, COUNT(*) AS comment_count
FROM post p
LEFT JOIN comment c ON c.post_id = p.id
GROUP BY p.id, p.title;

-- 올바른 예: 오른쪽 컬럼을 세면 3번 글은 0, 좋아요 합은 COALESCE로 0
SELECT p.id, p.title,
       COUNT(c.id) AS comment_count,
       COALESCE(SUM(c.likes), 0) AS total_likes,
       GROUP_CONCAT(c.id ORDER BY c.id SEPARATOR ',') AS comment_ids
FROM post p
LEFT JOIN comment c ON c.post_id = p.id
GROUP BY p.id, p.title
ORDER BY p.id;

-- GROUP BY 없이 쓰면 전체가 한 묶음
SELECT COUNT(*) AS total, MAX(likes) AS best FROM comment;
```

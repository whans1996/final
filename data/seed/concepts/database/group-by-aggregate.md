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
- 목록 화면에 "글마다 댓글 수"를 붙일 때, 글마다 `COUNT` 쿼리를 따로 보내지 않고 `GROUP BY` 한 번으로 묶음별 숫자를 구한다.
- `COUNT(*)`는 행 수를, `COUNT(col)`은 `col`이 `NULL`이 아닌 행 수를 센다. `SUM`·`AVG`·`MAX`·`MIN`도 `NULL`은 빼고 계산한다.
- `WHERE`는 묶기 전에 행을 거르고, `HAVING`은 묶은 뒤 집계 결과로 묶음을 거른다.
- MySQL 8은 기본으로 `ONLY_FULL_GROUP_BY`가 켜져 있어, 묶음마다 값이 하나로 정해지지 않는 컬럼을 `SELECT`에 두면 오류를 낸다.

## 주의
- `LEFT JOIN` 뒤 `COUNT(*)`는 댓글 없는 글도 1로 센다. 오른쪽 테이블 컬럼(`COUNT(c.id)`)을 센다.
- 묶음에 값이 하나도 없으면 `SUM()`은 `0`이 아니라 `NULL`이다. 기본형으로 받으려면 `COALESCE(SUM(x), 0)`을 쓴다.
- 자식 테이블 두 개를 한꺼번에 조인하면 글 한 줄이 (댓글 수 × 좋아요 수)번 나타나, 그 위에서 센 값과 합계가 실제보다 커진다.
- `GROUP_CONCAT()` 결과는 길이 제한에서 잘린다. 긴 목록은 따로 조회한다.

## summary-beginner

반 학생들의 점수를 "반마다 평균", "반마다 인원수"처럼 묶어서 한 줄로 줄여 주는 계산이에요. 묶는 기준을 GROUP BY에 적어요.

## summary-junior

`GROUP BY` 컬럼으로 행을 묶고, 묶음마다 `COUNT()`·`SUM()`·`AVG()`·`MAX()`·`MIN()`으로 값을 하나 계산한다. `COUNT(*)`와 `COUNT(col)`은 `NULL` 처리 방식이 다르다.

## summary-senior

집계 함수가 `NULL`을 무시하고 빈 입력에 `NULL`을 돌려주는(`COUNT`는 0) 규칙은 SQL의 일관성을 지키지만, 그 결과를 받는 애플리케이션이 0과 "값 없음"을 직접 구분해야 하는 부담을 남긴다.

## body-beginner

반 성적표를 떠올려 보세요. 학생이 한 줄씩 적힌 표에서 "1반 평균 점수", "2반 학생 수"를 알고 싶다면 같은 반끼리 묶은 다음 묶음마다 계산하면 돼요. 묶는 일이 `GROUP BY`, 묶음마다 하는 계산이 집계 함수예요.

`GROUP BY`를 쓰지 않고 집계 함수만 쓰면 표 전체를 한 묶음으로 계산해요. 예를 들어 `SELECT COUNT(*) FROM student`는 전체 학생 수 한 줄을 돌려줘요.

## 용어
- **집계 함수**: 여러 값을 받아 하나로 줄이는 함수예요. `COUNT`(개수), `SUM`(합), `AVG`(평균), `MAX`(최댓값), `MIN`(최솟값)이 있어요.
- **GROUP BY**: 어떤 컬럼 값이 같은 행끼리 묶으라는 지시예요.
- **NULL**: 값이 비어 있다는 표시예요. 집계 함수는 보통 이걸 빼고 계산해요.

게시글마다 댓글 수, 사용자마다 학습한 카드 수, 날짜별 가입자 수처럼 목록 화면에 숫자를 붙일 때 자주 보게 돼요.

## body-junior

## 순서
1. `FROM`·`JOIN`으로 행을 만든다.
2. `WHERE`로 행을 거른다.
3. `GROUP BY` 값이 같은 행끼리 묶고, 묶음마다 집계 함수를 계산한다.
4. `HAVING`으로 묶음을 거른다.
5. `SELECT` 목록을 만들고 `ORDER BY`·`LIMIT`을 적용한다.

집계 결과는 3단계에서야 생기므로 `COUNT(c.id) > 0` 같은 조건은 `WHERE`가 아니라 `HAVING`에 쓴다. 반대로 묶기 전에 걸러도 되는 조건을 `HAVING`에 두면 필요 없는 행까지 묶게 된다.

## MyBatis에서 받기
- 결과는 `resultType`으로 지정한 DTO(예: `postId`, `commentCount`)에 담는다. 별칭을 DTO 필드 이름과 맞춘다.
- 반환 타입이 `long` 같은 기본형인 매퍼 메서드는 `NULL` 결과를 담지 못해 실패한다. 쿼리에서 `COALESCE`로 0을 주거나 `Long`으로 받는다.

## 주의
- `ONLY_FULL_GROUP_BY` 오류가 나면 그 컬럼을 `GROUP BY`에 넣거나 집계 함수로 감싼다. 기본 키로 묶었다면 같은 테이블의 다른 컬럼은 함께 고를 수 있다.
- 오류를 없애려고 SQL 모드에서 `ONLY_FULL_GROUP_BY`를 빼지 않는다. 묶음 안 어느 행의 값이 나올지 정해지지 않는다.
- 중복 제거만 하려고 쓴 `GROUP BY`라면 `DISTINCT`가 의도에 맞는지 확인한다.

## body-senior

집계 쿼리의 설계 질문은 "목록의 숫자를 어디서 만드느냐"다. 행마다 `COUNT`를 따로 호출하면 N+1 쿼리가 되고, `GROUP BY` 한 번으로 모으면 쿼리는 하나지만 결과가 조인 모양에 민감해진다. 세 번째 선택지는 댓글 수를 부모 테이블 컬럼에 미리 저장하는 것이다. 읽기는 빨라지지만 쓰기마다 그 값을 고쳐야 하고, 인기 글 한 행에 갱신이 몰리면 잠금 대기가 생긴다.

조인 위험은 오류 없이 틀린 숫자를 낸다. 글에 댓글 테이블과 좋아요 테이블을 함께 조인하면 댓글 수 × 좋아요 수만큼 행이 생겨 `COUNT(*)`·`SUM`이 부풀려진다. 개수는 `COUNT(DISTINCT c.id)`로 바로잡을 수 있지만 합계는 그렇지 않으므로, 자식 테이블마다 서브쿼리로 먼저 집계한 뒤 조인하는 편이 안전하다.

`NULL` 처리도 경계에서 정할 일이다. "값 없음"과 0을 화면에서 구분해야 하는지 먼저 정하고, 구분이 필요 없으면 쿼리에서 `COALESCE`로 접는다.

`ONLY_FULL_GROUP_BY`는 결과가 실행마다 달라질 수 있는 쿼리를 막는 장치다. 아무 행의 값이어도 괜찮은 경우라면 모드를 끄기보다 `ANY_VALUE()`로 그 의도를 쿼리에 드러내는 편이 낫다.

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

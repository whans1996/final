---
name: JOIN (INNER·LEFT)
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/join.html
prereq: 기본 키와 외래 키
ncs: 2001020413_19v4, 2001020405_19v4, 2001020415_19v1
---

## summary

JOIN은 두 테이블의 행을 조건에 맞춰 짝지어 한 결과로 합친다. INNER JOIN은 짝이 있는 행만 남기고, LEFT JOIN은 왼쪽 테이블 행을 모두 남긴 채 짝이 없으면 오른쪽 값을 NULL로 채운다.

## body

## 핵심
- 정규화로 나눠 둔 데이터를 화면 하나에 모을 때 쓴다. 후기 목록에 작성자 닉네임을 붙이거나, 카드 목록에 "내가 찜했는지"를 표시하는 경우다.
- `JOIN`(= `INNER JOIN`)은 `ON` 조건을 만족하는 행 쌍만 결과에 넣는다. 짝이 없는 행은 어느 쪽이든 빠진다.
- `LEFT JOIN`은 `FROM` 쪽(왼쪽) 행을 하나도 빠뜨리지 않는다. 짝이 없으면 오른쪽 컬럼을 모두 `NULL`로 채운 한 줄을 만든다.
- 왼쪽 행 하나에 짝이 여럿이면(카드 하나에 찜 여러 개) 왼쪽 행이 짝 수만큼 반복된다.
- MySQL에는 `FULL OUTER JOIN`이 없다. 양쪽을 모두 남겨야 하면 `LEFT JOIN`과 `RIGHT JOIN` 결과를 `UNION`으로 합친다.

## 주의
- `LEFT JOIN`을 쓰고 오른쪽 테이블 조건을 `WHERE`에 두면 `NULL`로 채운 줄이 걸러져 결과가 INNER JOIN과 같아진다. 짝을 고르는 조건은 `ON`에 둔다.
- 1:N 조인 결과에 `LIMIT`을 걸면 왼쪽 행 수가 아니라 반복된 줄 수로 잘린다.
- 반복된 줄을 `DISTINCT`로 지우면 당장 화면은 맞아 보여도 조인 조건이 틀린 원인이 가려진다.

## summary-beginner

두 표를 공통 번호로 나란히 붙여 한 표처럼 보는 방법이에요. INNER는 양쪽에 모두 있는 줄만, LEFT는 왼쪽 표의 줄을 빠짐없이 보여 주고 짝이 없으면 오른쪽 칸을 비워 둬요.

## summary-junior

`JOIN ... ON`은 조건이 맞는 행 쌍만, `LEFT JOIN ... ON`은 왼쪽 행 전부와 짝(없으면 `NULL`)을 돌려준다. `ON`은 짝을 고르는 조건, `WHERE`는 합친 뒤 결과를 거르는 조건이라 오른쪽 조건을 어디에 두느냐로 결과가 갈린다.

## summary-senior

조인은 왕복 한 번에 여러 테이블을 모으는 대신 1:N 관계에서 행이 불어나 페이지 자르기와 집계를 어렵게 한다. 목록 화면에서는 조인과 "먼저 자르고 따로 가져오기" 중 어느 쪽이 데이터 양에 맞는지 고른다.

## body-beginner

반 명단과 도서관 대출 명단이 따로 있다고 해 볼게요. 두 명단에 같은 학번이 있으면 한 줄로 이어 붙여 "누가 무슨 책을 빌렸나"를 볼 수 있어요. 이게 JOIN이에요.

INNER JOIN은 두 명단에 모두 나오는 학생만 보여 줘요. 책을 한 권도 안 빌린 학생은 결과에 없어요. LEFT JOIN은 왼쪽 명단(반 명단)의 학생을 모두 보여 주고, 빌린 책이 없으면 책 칸을 비워 둬요. 그래서 "책을 안 빌린 학생"을 찾을 때는 LEFT JOIN을 써요.

한 학생이 책을 세 권 빌렸다면 그 학생 이름은 세 줄에 걸쳐 나와요. 짝 하나마다 한 줄씩 생기기 때문이에요.

## 용어
- **ON**: 두 표를 무엇으로 이어 붙일지 적는 곳이에요. 예: `ON w.concept_id = c.id`.
- **왼쪽·오른쪽 테이블**: `FROM` 바로 뒤에 쓴 표가 왼쪽, `JOIN` 뒤에 쓴 표가 오른쪽이에요.
- **NULL**: "값이 없음"을 뜻하는 표시예요. LEFT JOIN에서 짝이 없을 때 빈 칸에 들어가요.
- **별칭**: `concepts c`처럼 표 이름을 짧게 부르는 이름이에요.

왜이코드 카드 목록에서 내가 찜한 카드에만 하트를 칠할 때, 카드는 모두 보여야 하니까 LEFT JOIN을 써요.

## body-junior

## 만나는 상황
MyBatis 매퍼에서 후기 목록에 작성자 닉네임을 붙이거나, 카드 목록에 로그인한 사용자의 찜 여부를 붙일 때 만난다. 조인 결과를 객체로 옮길 때는 `<resultMap>`의 `<association>`(1:1)·`<collection>`(1:N)을 쓴다.

## 고르는 순서
1. 결과에서 빠지면 안 되는 쪽을 `FROM` 뒤(왼쪽)에 둔다. "카드 목록"이면 `concepts`다.
2. 오른쪽 짝이 언제나 있으면(후기마다 작성자가 있다) `JOIN`, 없을 수도 있으면(찜하지 않은 카드) `LEFT JOIN`을 고른다.
3. 오른쪽 행 가운데 일부와만 짝지으려면(로그인한 사용자의 찜만) 그 조건을 `ON`에 넣는다. 왼쪽 행 자체를 거르는 조건(특정 카테고리 카드만)은 `WHERE`에 넣는다.

## 왜 ON과 WHERE가 다른가
DB는 먼저 `ON`으로 짝을 짓고, `LEFT JOIN`이면 짝 없는 왼쪽 행에 `NULL` 줄을 붙인다. 그다음 그 결과에 `WHERE`를 적용한다. 그래서 `WHERE w.user_id = 1`은 앞 단계에서 붙인 `NULL` 줄을 모두 지워, 찜하지 않은 카드가 목록에서 사라진다.

## 주의
- 양쪽에 `id`처럼 같은 이름의 컬럼이 있으면 `r.id AS review_id`처럼 별칭을 붙인다. 별칭이 없으면 resultMap이 엉뚱한 속성에 값을 넣을 수 있다.
- 양쪽 컬럼 이름이 같으면 `USING (user_id, concept_id)`로 짧게 쓸 수 있다.

## body-senior

조인은 "한 번에 다 가져온다"는 선택이다. 왕복이 한 번으로 줄고 짝짓기를 DB가 하지만, 1:N 관계를 여러 개 붙이면 행이 곱으로 불어나 전송량이 커지고, 페이지 자르기와 개수 세기의 기준이 흐려진다.

## 다른 선택지와 고르는 기준
- 나눠 가져오기: 카드 목록을 먼저 `LIMIT`으로 자른 뒤, 그 카드들의 찜·후기를 `IN (...)`으로 한 번 더 가져온다(MyBatis `<foreach>`). 쿼리는 둘이지만 페이지 기준이 정확하고 행이 불어나지 않는다.
- 중첩 select(`<collection select="...">`): 매퍼는 단순해지지만 왼쪽 행마다 쿼리가 하나씩 더 나가는 N+1 문제가 생긴다. 목록 화면에는 맞지 않는다.
- 존재 여부만 필요할 때: 조인 대신 `EXISTS`·`NOT EXISTS`를 쓰면 짝이 여럿이어도 행이 반복되지 않는다.

## 실제로 생길 위험
- `LEFT JOIN`을 써 놓고 오른쪽 조건을 `WHERE`에 둬서 조용히 INNER JOIN이 되는 경우다. 테스트 데이터가 모두 짝을 갖고 있으면 결과가 같아 보여 통과한다. "짝 없는 행"을 테스트 데이터에 일부러 넣어 두기를 권한다.
- 1:N 조인 위에서 `COUNT(*)`·`SUM()`을 하면 반복된 줄까지 세어 숫자가 부푼다.
- `LEFT JOIN`의 `NULL`은 자바 객체 필드에 그대로 들어온다. 기본형 필드에 매핑하거나 서비스 코드가 `null`을 처리하지 않으면 실행 중에 실패한다.

## diagram
flowchart LR
  A[회원 3명] --> J{JOIN 종류}
  B[주문 2건] --> J
  J -->|INNER| R1[주문 있는 회원만 나옴]
  J -->|LEFT| R2[회원 전부, 주문 없으면 NULL]

## practice
- 목록 화면 쿼리는 기준 테이블을 먼저 정하고, 없어도 보여야 하면 LEFT JOIN을 쓴다.
- LEFT JOIN한 쪽 조건은 WHERE가 아니라 ON에 둔다. WHERE에 두면 INNER처럼 줄어든다.
- 1:N을 조인하면 행이 늘어나므로 COUNT나 합계 전에 중복이 생기는지 확인한다.
- 느린 조인은 EXPLAIN으로 조인 컬럼에 인덱스가 쓰이는지 먼저 본다.

## interview
- **Q. INNER JOIN과 LEFT JOIN의 차이는요?**
  - INNER는 양쪽에 짝이 있는 행만, LEFT는 왼쪽 행을 모두 두고 짝이 없으면 오른쪽을 NULL로 채운다.
- **Q. LEFT JOIN인데 결과가 INNER처럼 줄었어요. 왜죠?**
  - 오른쪽 테이블 조건을 WHERE에 걸어 NULL 행이 걸러졌기 때문이다. ON으로 옮기면 된다.
- **Q. 조인이 느릴 때 어디를 보나요?**
  - 조인 컬럼 인덱스와 실행 계획, 그리고 먼저 줄일 수 있는 조건을 확인한다.

## example

```sql
CREATE TABLE users (id BIGINT PRIMARY KEY, nickname VARCHAR(30) NOT NULL);
CREATE TABLE concepts (id BIGINT PRIMARY KEY, name VARCHAR(100) NOT NULL);
CREATE TABLE concept_wishes (
  user_id BIGINT NOT NULL, concept_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, concept_id)
);
CREATE TABLE concept_reviews (
  id BIGINT PRIMARY KEY, concept_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL, rating TINYINT NOT NULL
);

INSERT INTO users VALUES (1, 'mina'), (2, 'jun');
INSERT INTO concepts VALUES (10, 'JOIN'), (11, '인덱스'), (12, '트랜잭션');
INSERT INTO concept_wishes VALUES (1, 10), (2, 10), (2, 11);
INSERT INTO concept_reviews VALUES (100, 10, 1, 5), (101, 10, 2, 4), (102, 11, 2, 3);

-- INNER: 후기마다 카드 이름과 작성자를 붙인다 (후기 없는 12번 카드는 나오지 않는다)
SELECT c.name, u.nickname, r.rating
FROM concept_reviews r
JOIN concepts c ON c.id = r.concept_id
JOIN users u ON u.id = r.user_id
ORDER BY r.id;

-- LEFT + ON에 사용자 조건: 카드 세 장이 모두 남고 mina가 찜한 카드만 wished = 1
SELECT c.id, c.name, (w.user_id IS NOT NULL) AS wished
FROM concepts c
LEFT JOIN concept_wishes w ON w.concept_id = c.id AND w.user_id = 1
ORDER BY c.id;

-- 같은 조건을 WHERE로 옮기면 NULL 줄이 지워져 10번 카드만 남는다 (사실상 INNER)
SELECT c.id, c.name
FROM concepts c
LEFT JOIN concept_wishes w ON w.concept_id = c.id
WHERE w.user_id = 1;

-- 1:N이면 왼쪽 행이 반복된다: JOIN 카드는 찜이 둘이라 두 줄
SELECT c.name, w.user_id
FROM concepts c
JOIN concept_wishes w ON w.concept_id = c.id
ORDER BY c.id, w.user_id;

-- 아직 아무도 후기를 쓰지 않은 카드
SELECT c.name
FROM concepts c
LEFT JOIN concept_reviews r ON r.concept_id = c.id
WHERE r.id IS NULL;

-- 컬럼 이름이 같으면 USING: jun이 찜도 하고 후기도 쓴 카드
SELECT concept_id, rating
FROM concept_wishes
JOIN concept_reviews USING (user_id, concept_id)
WHERE user_id = 2;
```

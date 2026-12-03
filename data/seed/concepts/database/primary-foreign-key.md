---
name: 기본 키와 외래 키
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/create-table-foreign-keys.html
ncs: 2001020404_19v4, 2001020405_19v4
---

## summary

기본 키(PRIMARY KEY)는 행 하나를 가리키는 식별자이고, 외래 키(FOREIGN KEY)는 다른 테이블의 키를 가리켜 없는 부모를 참조하는 행이 생기지 않게 막는 제약이다.

## body

## 핵심
- 기본 키는 보통 `id BIGINT AUTO_INCREMENT PRIMARY KEY`로 두고, 자식 테이블은 `CONSTRAINT 이름 FOREIGN KEY (post_id) REFERENCES post (id)`로 부모를 가리킨다.
- 외래 키가 있으면 없는 부모를 가리키는 자식 행의 `INSERT`·`UPDATE`를 DB가 거부한다.
- 부모 행을 지울 때 자식을 어떻게 할지는 `ON DELETE`로 정한다. 적지 않으면 자식이 남은 부모의 삭제가 거부된다.
- MyBatis에서 부모를 넣고 바로 자식을 넣으려면 `useGeneratedKeys`로 새 기본 키 값을 받아 온다.

## 주의
- 외래 키 컬럼과 참조하는 기본 키의 타입을 맞춘다. 한쪽은 `BIGINT`, 다른 쪽은 `INT`처럼 다르면 제약이 만들어지지 않는다.
- 외래 키 위반은 Spring에서 `DataIntegrityViolationException`으로 올라온다. 그대로 500 응답으로 내보내지 말고 의미 있는 오류로 바꾼다.
- `ON DELETE CASCADE`는 한 번의 삭제로 자식 행을 모두 지운다. 남아야 하는 기록에는 쓰지 않는다.

## summary-beginner

기본 키는 행마다 붙는 이름표이고, 외래 키는 "이 댓글은 몇 번 게시글 것"처럼 다른 표의 이름표를 적어 두는 칸이에요. 없는 게시글 번호는 적을 수 없게 막아 줘요.

## summary-junior

`PRIMARY KEY`로 부모 행을 식별하고, 자식 테이블에서 `FOREIGN KEY ... REFERENCES`로 그 키를 참조한다. 부모 삭제·변경 시 동작은 `ON DELETE`·`ON UPDATE`의 참조 동작으로 정한다.

## summary-senior

외래 키는 참조 무결성을 DB가 보장하게 하는 대신, 쓰기마다 부모 확인과 인덱스 유지 비용을 치르고 관련 테이블 사이에 잠금이 번지는 것을 받아들이는 선택이다.

## body-beginner

게시판을 떠올려 보세요. 게시글 표의 각 행에는 1번, 2번 같은 번호가 붙어 있고, 댓글 표의 각 행에는 "몇 번 게시글의 댓글인지"가 적혀 있어요.

게시글 번호가 기본 키이고, 댓글 표에 적힌 게시글 번호가 외래 키예요. 외래 키를 걸어 두면 존재하지 않는 999번 게시글에 댓글을 달려고 할 때 DB가 거부해요. 또 댓글이 달린 게시글을 지울 때 함께 지울지, 지우지 못하게 막을지도 정할 수 있어요.

## 용어
- **기본 키(PRIMARY KEY)**: 표에서 행 하나를 콕 집어 가리키는 값이에요. 보통 `id` 컬럼이에요.
- **외래 키(FOREIGN KEY)**: 다른 표의 키를 가리키는 컬럼이에요.
- **부모·자식 테이블**: 가리킴을 받는 쪽(게시글)이 부모, 가리키는 쪽(댓글)이 자식이에요.
- **참조 동작**: 부모 행이 지워지거나 바뀔 때 자식 행을 어떻게 할지 정한 규칙이에요.

테이블을 처음 설계할 때, 그리고 자식 행을 넣다가 외래 키 오류를 만났을 때 이 개념을 보게 돼요.

## body-junior

## 순서
1. Flyway 마이그레이션에서 부모 테이블을 먼저 만들고, 자식 테이블을 만들면서 외래 키를 선언한다. 가리킬 부모 테이블이 아직 없으면 자식 테이블을 만들 수 없다.
2. 서비스에서는 부모를 먼저 `INSERT`한다. `<insert useGeneratedKeys="true" keyProperty="id">`로 두면 실행 뒤 `post.getId()`에 새 키가 채워지고, 이 값을 자식 행에 넣는다.
3. 지울 때는 반대 순서다. `ON DELETE` 동작을 적지 않았다면 자식을 먼저 지우고 부모를 지운다.

이 순서를 지켜야 하는 이유는 DB가 자식 값을 쓸 때마다 부모에 그 키가 있는지 보고, 부모를 지울 때마다 남은 자식이 있는지 보기 때문이다.

## 고르는 기준 (`ON DELETE`)
- 글과 함께 사라져도 되는 댓글처럼 부모에 딸린 행은 `CASCADE`.
- 주문·학습 이력처럼 남아야 하는 기록은 적지 않고(삭제 거부) 서비스 코드에서 처리한다.
- 부모가 없어도 의미가 남는 행은 `SET NULL`. 이때 자식 컬럼은 `NULL`을 허용해야 한다.

## 주의
- `CONSTRAINT fk_comment_post`처럼 제약 이름을 직접 붙이면 나중 마이그레이션에서 지우거나 바꾸기 쉽다.
- 테스트 데이터도 부모부터 넣는다. 자식부터 넣으면 외래 키 오류로 테스트가 실패한다.

## body-senior

외래 키는 "고아 행이 없다"는 보장을 애플리케이션 대신 DB에 맡기는 선택이다. 매퍼, 배치, 손으로 실행한 SQL처럼 쓰기 경로가 여러 개여도 보장이 유지된다. 대가는 자식을 쓸 때마다 부모 확인이 들어가고, 부모·자식 테이블이 잠금과 스키마 변경에서 서로 묶인다는 점이다. 이 비용 때문에 외래 키를 두지 않고 애플리케이션에서 무결성을 지키는 팀도 있지만, 그러면 고아 행을 찾아 정리하는 일이 따라온다.

참조 동작은 삭제 정책을 어디에 둘지의 결정이다. `CASCADE`는 정리를 DB에 넘기지만 서비스 코드는 무엇이 함께 지워졌는지 모르고, 실수로 한 삭제가 여러 테이블로 번진다. 삭제를 거부하는 기본 동작은 지우는 순서를 서비스가 책임지게 해 코드가 길어지지만 의도가 드러난다. 기록을 남겨야 하면 행을 지우지 않고 `deleted_at`으로 표시하는 소프트 삭제도 대안이다.

기본 키 선택도 위험과 이어진다. InnoDB는 기본 키 순서로 행을 저장하므로 `AUTO_INCREMENT` 정수 키는 새 행이 뒤에 붙어 쓰기에 유리하다. 무작위 UUID를 기본 키로 쓰면 삽입 위치가 흩어지고, 그 키를 가리키는 외래 키 컬럼과 인덱스도 함께 커진다.

## example

```sql
CREATE TABLE post (
  id    BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(100) NOT NULL
);

CREATE TABLE comment (
  id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  post_id BIGINT NOT NULL,
  body    VARCHAR(500) NOT NULL,
  CONSTRAINT fk_comment_post FOREIGN KEY (post_id) REFERENCES post (id)
    ON DELETE CASCADE
);

-- 부모를 먼저 넣고 자식을 넣는다
INSERT INTO post (title) VALUES ('첫 글'), ('둘째 글');
INSERT INTO comment (post_id, body) VALUES (1, '좋아요'), (1, '저도요'), (2, '질문 있어요');

-- 없는 부모(999)를 가리키는 INSERT는 거부된다
-- INSERT INTO comment (post_id, body) VALUES (999, '고아 댓글');

-- 1번 글을 지우면 CASCADE로 그 댓글 2개도 함께 지워진다
DELETE FROM post WHERE id = 1;

SELECT c.id, c.post_id, c.body FROM comment c;
```

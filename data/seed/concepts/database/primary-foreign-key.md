---
name: 기본 키와 외래 키
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/create-table-foreign-keys.html
---

## summary

기본 키(PRIMARY KEY)는 행 하나를 가리키는 식별자이고, 외래 키(FOREIGN KEY)는 다른 테이블의 키를 가리켜 없는 부모를 참조하는 행이 생기지 않게 막는 제약이다.

## body

## 핵심
- 외래 키는 `FOREIGN KEY (col) REFERENCES parent(col)`로 선언한다. 참조 대상은 보통 부모 테이블의 기본 키다.
- 부모에 없는 값을 자식 행에 넣거나 바꾸려는 `INSERT`·`UPDATE`는 거부된다.
- 부모 행을 지우거나 바꿀 때의 동작은 `ON DELETE`·`ON UPDATE`로 정한다: `CASCADE`, `SET NULL`, `RESTRICT`, `NO ACTION`.
- 아무것도 적지 않으면 기본값은 `NO ACTION`이고, InnoDB에서는 `RESTRICT`와 같아 자식이 있는 부모 행의 삭제를 바로 거부한다.
- 자식 테이블의 외래 키 컬럼에 맞는 인덱스가 없으면 MySQL이 자동으로 만든다.

## 주의
- 외래 키 컬럼과 참조 컬럼의 타입은 비슷해야 하고, `INT`처럼 정수 타입은 크기와 부호까지 같아야 한다. `BIGINT`와 `INT UNSIGNED`를 섞으면 제약을 만들 수 없다.
- `ON DELETE SET NULL`을 쓰려면 자식 컬럼이 `NOT NULL`이면 안 된다.
- `foreign_key_checks`를 꺼 둔 동안 넣은 행은 다시 켜도 검사되지 않는다. 데이터 적재가 끝나면 바로 켜고, 평소에는 켜 둔다.
- `CASCADE`로 지워지는 자식 행에는 트리거가 실행되지 않는다.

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

## 핵심
- 문법: `[CONSTRAINT 이름] FOREIGN KEY (자식컬럼) REFERENCES 부모(부모컬럼) [ON DELETE 동작] [ON UPDATE 동작]`.
- `CASCADE`: 부모를 지우거나 바꾸면 맞는 자식 행도 함께 지우거나 바꾼다.
- `SET NULL`: 부모를 지우거나 바꾸면 자식의 외래 키 컬럼을 `NULL`로 만든다.
- `RESTRICT`·`NO ACTION`: InnoDB에서는 둘 다 자식이 있으면 부모 삭제·변경을 바로 거부한다. 생략하면 `NO ACTION`이다.
- `SET DEFAULT`는 문법으로는 인식되지만 InnoDB는 이 정의를 거부한다.

## 순서
1. 부모 테이블(기본 키 포함)을 먼저 만든다.
2. 자식 테이블을 만들며 외래 키를 선언한다. 맞는 인덱스가 없으면 이때 자동으로 생긴다.
3. 데이터도 부모 행을 먼저 넣고 자식 행을 넣는다. 거꾸로 넣으면 자식 `INSERT`가 거부된다.
4. 지울 때는 참조 동작에 따라 자식이 함께 지워지거나, 부모 삭제가 거부된다.

이 순서인 이유는 MySQL이 자식 값을 쓸 때마다 부모에 맞는 키가 있는지 확인하기 때문이다.

## 주의
- 제약 이름을 안 주면 `child_ibfk_1`처럼 자동 이름이 붙는다. 마이그레이션에서 나중에 `DROP FOREIGN KEY`로 지우려면 `CONSTRAINT`로 이름을 직접 주는 편이 관리하기 쉽다.
- `TEXT`·`BLOB` 컬럼은 외래 키에 쓸 수 없다.
- 부모와 자식은 같은 저장 엔진이어야 하고, 임시 테이블은 쓸 수 없다.

## body-senior

외래 키는 무결성 검사를 애플리케이션이 아니라 DB에 둔다. 코드 경로가 여러 개여도 고아 행이 생기지 않는다는 보장을 얻는다. 대신 자식 쓰기마다 부모 키 확인이 들어가고, 이를 빠르게 하려고 양쪽 모두에 인덱스가 필요하다.

참조 동작 선택이 설계의 핵심이다. `CASCADE`는 정리를 자동화하지만 한 번의 삭제가 여러 테이블로 번지고, 연쇄로 지워진 행에는 트리거가 돌지 않는다. 삭제 이력이나 감사 로그를 트리거에 기대고 있다면 빠진다. `RESTRICT`(기본 동작과 같음)는 지우는 순서를 애플리케이션이 책임지게 한다. 주문처럼 남아야 하는 기록에는 이쪽이 안전하다.

운영 관점의 위험도 있다. MySQL은 외래 키로 이어진 테이블까지 메타데이터 잠금을 넓혀 DDL과 DML이 동시에 부딪치지 않게 한다. 그래서 자식 테이블의 `ALTER TABLE`이 부모 테이블 작업에도 영향을 준다.

`foreign_key_checks`를 끄면 적재 순서 제약에서 벗어날 수 있지만, 다시 켤 때 기존 데이터를 훑지 않는다. 이때 들어간 잘못된 참조는 스스로 찾아야 한다.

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

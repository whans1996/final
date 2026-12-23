---
name: 기본 키와 외래 키
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/create-table-foreign-keys.html
ncs: 2001020404_19v4, 2001020405_19v4, 2001020403_19v4
---

## summary

기본 키는 테이블에서 행 하나를 콕 집어 가리키는 값이고, 외래 키는 다른 테이블의 키를 가리키는 컬럼이다. 외래 키를 걸면 존재하지 않는 부모를 가리키는 행을 DB가 막아 준다.

## body

## 핵심
- 기본 키(`PRIMARY KEY`)는 값이 겹치지 않고 `NULL`도 될 수 없다. 테이블마다 하나이며, 컬럼 여러 개를 묶은 복합 기본 키도 된다(왜이코드 `analysis_concepts`의 `(analysis_id, concept_id)`).
- 외래 키(`FOREIGN KEY ... REFERENCES 부모 (컬럼)`)가 걸린 자식 컬럼에는 부모 테이블에 실제로 있는 값이나 `NULL`만 들어간다.
- 부모 행을 지우거나 키를 바꿀 때 자식을 어떻게 할지는 `ON DELETE`·`ON UPDATE`로 정한다. `CASCADE`(함께 지움), `SET NULL`(자식 값을 비움), `RESTRICT`(거부) 가운데 고르고, 적지 않으면 거부가 기본이다.
- 자식의 외래 키 컬럼에 인덱스가 없으면 MySQL이 만들어 준다. 부모 확인과 자식 찾기를 빠르게 하려는 것이다.

## 주의
- 자식 컬럼과 부모 키의 타입이 맞아야 한다. 정수는 크기와 부호까지 같아야 해서, `BIGINT`를 `INT`로 가리키면 제약이 만들어지지 않는다.
- 외래 키 위반은 스프링에서 `DataIntegrityViolationException`으로 올라온다. 그대로 500으로 내보내지 말고 "없는 카드" 같은 응답으로 바꾼다.
- `CASCADE`는 여러 단계로 이어진다. 사용자 한 명을 지우면 그 분석, 분석의 파일까지 한 번에 사라질 수 있다.

## summary-beginner

기본 키는 행마다 붙은 번호표이고, 외래 키는 "이 파일은 몇 번 분석 것"처럼 다른 표의 번호표를 적어 두는 칸이에요. 없는 번호를 적으려 하면 DB가 받아 주지 않아요.

## summary-junior

부모는 `PRIMARY KEY`로 행을 식별하고, 자식은 `CONSTRAINT fk_... FOREIGN KEY (col) REFERENCES 부모 (id)`로 그 키를 가리킨다. 부모가 지워질 때의 동작은 `ON DELETE CASCADE`·`SET NULL`·생략(거부) 중에서 데이터의 성격에 맞춰 고른다.

## summary-senior

외래 키는 "고아 행 없음"을 모든 쓰기 경로에서 DB가 지키게 하는 대신, 쓰기마다 부모 확인 비용과 관련 테이블 사이의 잠금 전파를 받아들이는 선택이다. 삭제 정책을 DB의 참조 동작에 둘지 서비스 코드에 둘지도 함께 정해진다.

## body-beginner

택배 보관함을 떠올려 보세요. 칸마다 1번, 2번 같은 번호가 붙어 있어 헷갈릴 일이 없어요. 이 번호가 기본 키예요. 그리고 택배 문자에는 "3번 칸에 넣었어요"라고 칸 번호가 적혀 있지요. 이렇게 다른 곳의 번호를 적어 둔 것이 외래 키예요.

외래 키를 걸어 두면 보관함에 없는 99번 칸을 적은 문자는 보낼 수 없어요. 왜이코드에서도 "몇 번 분석에서 나온 파일인지"를 파일 표에 적어 두는데, 외래 키 덕분에 없는 분석 번호를 가진 파일은 생기지 않아요.

반대로 분석을 지울 때는 그 분석의 파일을 어떻게 할지 정해 둬야 해요. 함께 지울 수도 있고, 남은 파일이 있으면 분석 삭제를 거부할 수도 있어요.

## 용어
- **기본 키**: 표에서 행 하나를 가리키는 겹치지 않는 값이에요. 보통 `id` 컬럼이에요.
- **외래 키**: 다른 표의 키 값을 적어 두는 컬럼이에요.
- **부모·자식 테이블**: 가리킴을 받는 쪽(분석)이 부모, 가리키는 쪽(파일)이 자식이에요.
- **고아 행**: 부모가 없는데 부모를 가리키는 자식 행이에요. 외래 키가 이걸 막아 줘요.

## body-junior

## 만드는 순서
1. Flyway 마이그레이션에서 부모 테이블을 먼저 만들고, 자식 테이블을 만들면서 외래 키를 선언한다. 가리킬 테이블이 아직 없으면 생성이 실패한다.
2. 서비스에서도 부모부터 넣는다. MyBatis `<insert useGeneratedKeys="true" keyProperty="id">`로 두면 실행 뒤 부모 객체의 `id`에 새 `AUTO_INCREMENT` 값이 채워지고, 그 값을 자식 `INSERT`에 넘긴다.
3. 지울 때는 반대다. 참조 동작을 적지 않았다면 자식을 먼저 지워야 부모를 지울 수 있다.

DB는 자식 값을 쓸 때마다 부모에 그 키가 있는지 확인하고, 부모를 지울 때마다 남은 자식을 확인한다. 순서를 어기면 그 확인에서 막힌다. 테스트 데이터를 넣을 때도 같다.

## ON DELETE 고르기
- 부모에 딸려 함께 사라져도 되는 행(분석의 파일 목록): `CASCADE`.
- 부모가 사라져도 의미가 남는 행(퀴즈 문항이 가리키던 카드가 지워진 경우): `SET NULL`. 자식 컬럼이 `NULL`을 허용해야 한다.
- 남아야 하는 기록이거나, 지우기 전에 확인이 필요한 경우: 동작을 적지 않아 삭제를 거부하고 서비스 코드에서 처리한다.

## 주의
- 제약 이름은 `fk_<자식>_<부모>`처럼 직접 붙이기를 권한다. 오류 메시지에 이름이 나오고, 나중에 `ALTER TABLE ... DROP FOREIGN KEY`로 지울 때 이름이 필요하다.
- 걸린 제약과 동작은 `INFORMATION_SCHEMA.REFERENTIAL_CONSTRAINTS`의 `DELETE_RULE`로 확인한다.

## body-senior

외래 키는 참조 무결성을 애플리케이션 대신 DB에 맡기는 결정이다. 매퍼, 배치, 운영자가 직접 실행한 SQL처럼 쓰기 경로가 여럿이어도 고아 행이 생기지 않는다. 대가로 자식 쓰기마다 부모 인덱스를 확인하고, 그 확인이 부모 행에 공유 잠금을 걸어 부모를 고치는 트랜잭션과 서로 기다리게 할 수 있다.

## 다른 선택지와 고르는 기준
- 외래 키 없이 서비스 코드로 지키기: 대량 적재나 샤딩처럼 DB가 확인하기 어려운 구조에서 고른다. 대신 모든 경로가 규칙을 지킨다는 보장이 사라진다. 왜이코드 `activities.target_id`처럼 대상 테이블이 여럿인 다형 참조는 외래 키로 표현할 수 없어 이 방식을 쓴다.
- 지우는 대신 상태 바꾸기: 사용자 탈퇴처럼 기록을 남겨야 하면 `status`를 바꾸는 논리 삭제를 쓰고 참조 동작은 거부로 둔다. 실수로 지워도 연쇄 삭제가 일어나지 않는다.
- `CASCADE`: 정리 코드가 사라지지만 서비스는 무엇이 함께 지워졌는지 알지 못한다. 연쇄 삭제로 지워진 행에는 트리거도 실행되지 않는다.

## 기본 키 고르기
InnoDB는 기본 키 순서로 행 자체를 저장하고, 보조 인덱스마다 기본 키 값을 함께 담는다. 그래서 `AUTO_INCREMENT` 정수 키는 새 행이 끝에 붙어 쓰기가 고르고 보조 인덱스도 작다. 무작위 UUID 문자열 키는 삽입 위치가 흩어지고 모든 보조 인덱스가 커진다. 외부에 노출할 식별자가 따로 필요하면 기본 키는 정수로 두고 별도 컬럼을 추가하는 편이 낫다.

## diagram
flowchart LR
  subgraph 회원 테이블
    U[id 기본 키]
  end
  subgraph 주문 테이블
    O[id 기본 키]
    F[member_id 외래 키]
  end
  F -->|값이 가리킴| U
  X{없는 회원 번호?} -.->|넣기 거부| F

## practice
- 테이블마다 기본 키를 먼저 정하고, 보통 값이 바뀌지 않는 자동 증가 숫자 컬럼을 쓴다.
- 외래 키 컬럼에는 인덱스를 두어 조인과 삭제 검사가 느려지지 않게 한다.
- 삭제 규칙(ON DELETE)은 "회원을 지우면 주문은?"처럼 업무 질문으로 정해서 리뷰에 적는다.
- 마이그레이션 파일에서 외래 키 제약 이름을 직접 붙여 오류 메시지를 알아보기 쉽게 한다.

## interview
- **Q. 기본 키와 외래 키는 어떻게 달라요?**
  - 기본 키는 한 행을 구분하는 값이고, 외래 키는 다른 테이블의 기본 키를 가리켜 관계를 지킨다.
- **Q. 외래 키를 걸면 무엇이 막히나요?**
  - 없는 부모 값을 참조하는 행을 넣거나, 자식이 남은 부모를 지우는 일이 막힌다.
- **Q. 기본 키로 자연 키보다 대리 키를 쓰는 이유는요?**
  - 자연 키는 바뀔 수 있어서 연결된 모든 곳을 고쳐야 하므로, 변하지 않는 번호를 따로 둔다.

## example

```sql
CREATE TABLE users (id BIGINT AUTO_INCREMENT PRIMARY KEY, nickname VARCHAR(30) NOT NULL);
CREATE TABLE concepts (id BIGINT PRIMARY KEY, name VARCHAR(100) NOT NULL);
CREATE TABLE analyses (
  id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  title   VARCHAR(100) NULL,
  CONSTRAINT fk_analyses_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
CREATE TABLE analysis_files (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  analysis_id BIGINT NOT NULL,
  path        VARCHAR(500) NOT NULL,
  CONSTRAINT fk_analysis_files_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);
CREATE TABLE analysis_concepts (
  analysis_id BIGINT NOT NULL,
  concept_id  BIGINT NOT NULL,
  file_id     BIGINT NULL,
  PRIMARY KEY (analysis_id, concept_id),
  CONSTRAINT fk_analysis_concepts_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE,
  CONSTRAINT fk_analysis_concepts_concept FOREIGN KEY (concept_id) REFERENCES concepts (id),
  CONSTRAINT fk_analysis_concepts_file FOREIGN KEY (file_id) REFERENCES analysis_files (id) ON DELETE SET NULL
);

-- 부모부터 넣는다. 새로 만든 id는 LAST_INSERT_ID()로 (useGeneratedKeys가 받아 오는 값)
INSERT INTO users (nickname) VALUES ('mina');
INSERT INTO concepts VALUES (10, 'JOIN'), (11, '인덱스');
INSERT INTO analyses (user_id, title) VALUES (LAST_INSERT_ID(), '게시판 프로젝트');
INSERT INTO analysis_files (analysis_id, path) VALUES (1, 'src/PostList.vue'), (1, 'src/api/posts.js');
INSERT INTO analysis_concepts VALUES (1, 10, 1), (1, 11, 2);

-- 아래 문장들은 오류로 거부된다
-- INSERT INTO analysis_concepts VALUES (1, 99, NULL);  -- 없는 카드 99 (외래 키 위반)
-- INSERT INTO analysis_concepts VALUES (1, 10, NULL);  -- 같은 (분석, 카드) 쌍 (기본 키 중복)
-- DELETE FROM concepts WHERE id = 10;                  -- 동작 생략: 쓰이는 카드는 지울 수 없다

-- SET NULL: 파일을 지우면 연결 행은 남고 file_id만 비워진다
DELETE FROM analysis_files WHERE id = 2;
SELECT analysis_id, concept_id, file_id FROM analysis_concepts ORDER BY concept_id;

-- CASCADE가 이어진다: 사용자를 지우면 분석, 파일, 연결 행까지 사라진다
DELETE FROM users WHERE id = 1;
SELECT (SELECT COUNT(*) FROM analyses) AS analyses, (SELECT COUNT(*) FROM analysis_concepts) AS links;

SELECT CONSTRAINT_NAME, TABLE_NAME, REFERENCED_TABLE_NAME, DELETE_RULE
FROM INFORMATION_SCHEMA.REFERENTIAL_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = DATABASE() ORDER BY CONSTRAINT_NAME;
```

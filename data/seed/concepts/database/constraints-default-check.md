---
name: 제약 조건 (NOT NULL·DEFAULT·CHECK)
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/create-table-check-constraints.html
ncs: 2001020413_19v4, 2001020405_19v4, 2001020406_16v3
prereq: 기본 키와 외래 키
---

## summary

NOT NULL·DEFAULT·CHECK는 컬럼에 들어올 수 있는 값을 테이블 정의에 적어 두는 규칙이다. 서비스 코드의 검증을 거치지 않은 값이 들어와도 DB가 같은 기준으로 한 번 더 걸러 준다.

## body

## 핵심
- `NOT NULL`: 그 컬럼은 값이 없는 상태(`NULL`)를 받지 않는다.
- `DEFAULT`: `INSERT`에서 그 컬럼을 빼먹었거나 값 자리에 `DEFAULT`라고 적었을 때 채울 값이다. 리터럴 외에 괄호로 감싼 식도 쓸 수 있다.
- `CHECK (조건식)`: 행이 들어가거나 바뀔 때마다 식을 계산해, 결과가 거짓이면 그 문장을 오류로 끝낸다. MySQL 8.0.16부터 실제로 검사한다.
- 조건식이 다른 컬럼을 함께 봐야 하면(`status`와 `done_at`의 관계 등) 컬럼 옆이 아니라 컬럼 목록 뒤에 테이블 제약으로 쓴다.

## 주의
- 식 안의 컬럼이 `NULL`이라 결과가 참도 거짓도 아니면(UNKNOWN) 통과한다. 빈 값까지 막으려면 `NOT NULL`을 함께 건다.
- `NULL`을 직접 적어 넣으면 `DEFAULT`로 바뀌지 않는다. `NOT NULL` 컬럼이면 그대로 오류다.
- `INSERT IGNORE`는 `CHECK` 위반 행을 오류 대신 경고로 넘기고 저장하지 않는다. 실패를 알아야 하는 저장에는 쓰지 않는다.
- `CHECK` 제약 이름은 스키마 전체에서 겹치면 안 된다. 이름에 테이블 이름을 넣어 두면 충돌을 피한다.

## summary-beginner

신청서 칸마다 "꼭 적어요", "안 적으면 이 값으로 해요", "1부터 5까지만 돼요" 같은 안내를 붙여 두는 거예요. 안내를 어긴 값은 DB가 받아 주지 않아요.

## summary-junior

`NOT NULL`은 `NULL` 저장을 거부하고, `DEFAULT`는 생략한 컬럼을 채우며, `CHECK`는 `INSERT`·`UPDATE` 때 식이 거짓인 행을 거부한다. 식이 `NULL` 때문에 UNKNOWN이면 통과하므로 `NOT NULL`과 짝지어 쓴다.

## summary-senior

값 규칙을 스키마에 두면 저장 경로가 몇 개든 한 기준으로 지켜진다. 다만 CHECK는 한 행 안에서 언제 계산해도 같은 답이 나오는 식만 받으므로, 다른 행이나 현재 시각을 봐야 하는 규칙은 애플리케이션이 맡아야 한다.

## body-beginner

동아리 가입 신청서를 떠올려 보세요. "이름은 꼭 적어요", "학년을 안 적으면 1학년으로 볼게요", "만족도는 1~5 중에서 골라요" 같은 안내가 양식에 인쇄돼 있으면, 누가 내든 같은 기준으로 걸러져요. DB 테이블에도 칸마다 이런 안내를 붙일 수 있어요.

바이브노트의 복습 계획 표를 예로 들면, "어느 카드를 복습할지"는 비어 있으면 안 되고(NOT NULL), 상태를 안 적으면 "할 일"로 시작하고(DEFAULT), 상태는 "할 일"과 "완료" 둘 중 하나만 된다(CHECK)는 규칙을 적어 둘 수 있어요.

## 용어
- **제약 조건**: 칸에 들어갈 수 있는 값을 정하는 규칙이에요.
- **NULL**: "아직 값이 없음"을 뜻하는 표시예요. 0이나 빈 글자와는 달라요.
- **NOT NULL**: 이 칸은 비워 둘 수 없다는 규칙이에요.
- **DEFAULT**: 값을 안 적었을 때 대신 들어가는 기본값이에요.
- **CHECK**: 값이 조건을 지키는지 검사하는 규칙이에요. 예: `rating BETWEEN 1 AND 5`.

화면이나 서버 코드에서 값을 검사해도, 관리 도구로 직접 넣은 값은 그 검사를 거치지 않아요. 그래서 꼭 지켜야 하는 규칙은 테이블에도 적어 두는 편이 좋아요.

## body-junior

## 만나는 상황
Flyway 마이그레이션의 `CREATE TABLE`에서 `status ... NOT NULL DEFAULT 'TODO'`나 `CONSTRAINT ck_... CHECK (...)`를 만난다. 같은 규칙이 서비스 코드의 검증(`@NotNull`, `@Min` 등)과 일치하는지 맞춰 보며 읽는다.

## 한 행이 저장되는 순서
1. `INSERT`에 없는 컬럼, 값 자리에 `DEFAULT`라고 적은 컬럼에 기본값을 채운다.
2. `NOT NULL` 컬럼에 `NULL`이 남아 있으면 오류다.
3. 완성된 행으로 `CHECK` 식을 모두 계산한다. 하나라도 거짓이면 오류, 참이나 UNKNOWN이면 저장한다.

`UPDATE`도 바뀐 뒤의 행으로 3번을 다시 한다. 그래서 `status`만 `'DONE'`으로 바꾸고 `done_at`을 비워 두면, 두 컬럼을 함께 보는 CHECK에 걸린다. 기본값도 CHECK를 통과해야 하므로 규칙을 바꿀 때 기본값을 같이 확인한다.

## 고르는 기준
- 언제나 있어야 하는 값: `NOT NULL`.
- 처음 상태가 정해진 값(상태, 횟수, 생성 시각): `NOT NULL DEFAULT ...`.
- 범위·허용 목록·컬럼 사이 관계: `CHECK`. 이름은 `ck_<테이블>_<뜻>`처럼 직접 붙이기를 권한다. 위반 오류에 제약 이름이 나와 원인을 바로 찾는다.

## 주의
- 이름 없이 컬럼 옆에 쓴 CHECK는 `<테이블>_chk_1` 같은 이름이 자동으로 붙는다. 나중에 지우거나 바꿀 때 이름을 먼저 조회해야 한다.
- 정의된 제약은 `SHOW CREATE TABLE`이나 `INFORMATION_SCHEMA.CHECK_CONSTRAINTS`로 확인한다.

## body-senior

CHECK가 받는 식은 의도적으로 좁다. 리터럴, 연산자, 결정적인 내장 함수, 같은 테이블 컬럼만 쓸 수 있고 `NOW()`·`RAND()` 같은 비결정 함수, 서브쿼리, 변수, 저장 함수, `AUTO_INCREMENT` 컬럼은 쓸 수 없다. 덕분에 한 행만 보고 언제 계산해도 같은 결론이 나지만, "사용자당 진행 중 복습은 하나" 같은 행 사이 규칙은 UNIQUE 인덱스나 서비스 로직의 몫이다.

## 다른 선택지와 고르는 기준
- 상태 목록은 `ENUM`과 `CHECK (status IN (...))` 중 고른다. 바이브노트 스키마는 상태 컬럼에 `ENUM`, 평점 범위에 `CHECK`를 쓴다. `ENUM`은 저장이 작고 목록이 타입에 드러나지만 값 순서가 정렬에 영향을 주고, 목록을 바꾸려면 컬럼 정의를 고쳐야 한다. `CHECK`는 제약만 바꾸면 된다.
- 기존 데이터를 정리하기 전이라 바로 강제할 수 없으면 `NOT ENFORCED`로 정의만 남겨 두고, 정리가 끝난 뒤 `ENFORCED`로 바꾸는 단계적 방법이 있다.

## 실제로 생길 위험
- 외래 키에 `ON DELETE CASCADE`·`SET NULL` 같은 참조 동작이 걸린 컬럼은 CHECK에 쓸 수 없다. 바이브노트 `follows` 테이블이 "자기 자신 팔로우 금지"를 DB가 아니라 서비스에서 검사하는 이유가 이것이다.
- 조건식 결과가 SQL 모드에 따라 달라지는 식이면, 세션 설정이 다른 연결에서 같은 행의 판정이 갈릴 수 있다.
- 일괄 적재에 `IGNORE`를 쓰면 위반 행이 경고만 남기고 빠진다. 적재 건수와 원본 건수를 대조하지 않으면 누락을 알아채기 어렵다.

## example

```sql
CREATE TABLE review_plans (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id      BIGINT NOT NULL,
  concept_id   BIGINT NOT NULL,
  plan_date    DATE NOT NULL,
  status       VARCHAR(10) NOT NULL DEFAULT 'TODO',
  reason       VARCHAR(10) NOT NULL DEFAULT 'MANUAL',
  repeat_count INT NULL CHECK (repeat_count >= 0),
  done_at      DATETIME NULL,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT ck_review_plans_status CHECK (status IN ('TODO', 'DONE')),
  CONSTRAINT ck_review_plans_done CHECK (status = 'TODO' OR done_at IS NOT NULL)
);

-- status·reason·created_at은 기본값으로 채워진다
INSERT INTO review_plans (user_id, concept_id, plan_date) VALUES (1, 10, '2026-12-07');

-- 완료 상태는 완료 시각과 함께 넣어야 두 컬럼 CHECK를 통과한다
INSERT INTO review_plans (user_id, concept_id, plan_date, status, done_at)
VALUES (1, 11, '2026-12-06', 'DONE', '2026-12-06 21:30:00');

-- repeat_count가 NULL이면 식이 UNKNOWN이라 통과, reason은 DEFAULT 키워드로 기본값
INSERT INTO review_plans (user_id, concept_id, plan_date, repeat_count, reason)
VALUES (2, 10, '2026-12-08', NULL, DEFAULT);

-- 아래 문장들은 오류로 거부된다
-- INSERT INTO review_plans (user_id, concept_id, plan_date, status) VALUES (2, 12, '2026-12-09', 'SKIP');  -- ck_review_plans_status
-- INSERT INTO review_plans (user_id, concept_id, plan_date, reason) VALUES (2, 12, '2026-12-09', NULL);   -- NOT NULL (기본값으로 안 바뀜)
-- UPDATE review_plans SET status = 'DONE' WHERE id = 1;                                                    -- ck_review_plans_done

-- 관련 컬럼을 함께 바꾸면 통과한다
UPDATE review_plans SET status = 'DONE', done_at = '2026-12-07 08:10:00' WHERE id = 1;

-- IGNORE는 위반 행을 경고로 넘기고 저장하지 않는다
INSERT IGNORE INTO review_plans (user_id, concept_id, plan_date, repeat_count)
VALUES (3, 10, '2026-12-10', -1);

SELECT id, user_id, status, reason, repeat_count, done_at FROM review_plans ORDER BY id;

-- 이름 없이 쓴 repeat_count 제약에는 자동 이름이 붙어 있다
SELECT CONSTRAINT_NAME, CHECK_CLAUSE
FROM INFORMATION_SCHEMA.CHECK_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = DATABASE()
ORDER BY CONSTRAINT_NAME;
```

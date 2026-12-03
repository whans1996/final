---
name: 제약 조건 (NOT NULL·DEFAULT·CHECK)
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/create-table-check-constraints.html
ncs: 2001020413_19v4, 2001020405_19v4, 2001020406_16v3
---

## summary

NOT NULL·DEFAULT·CHECK는 테이블 정의에 적어 두는 값 규칙이다. 애플리케이션 검증을 빠져나간 잘못된 값도 DB가 마지막으로 막아 주어 데이터가 어느 경로로 들어오든 같은 규칙을 지킨다.

## body

## 핵심
- `NOT NULL`은 그 컬럼에 `NULL`이 들어오지 못하게 한다.
- `DEFAULT 값`은 `INSERT`가 그 컬럼을 적지 않았을 때 넣을 값이다.
- `CHECK (조건식)`은 행을 넣거나 고칠 때 조건식을 계산해 결과가 `FALSE`이면 오류로 막는다. `INSERT`·`UPDATE`·`REPLACE`·`LOAD DATA`에서 검사한다.
- `CONSTRAINT 이름 CHECK (...)`로 이름을 붙일 수 있다. 이름을 생략하면 `테이블명_chk_1`처럼 만들어진다.
- `CHECK`는 기본이 `ENFORCED`(강제)이고, `NOT ENFORCED`를 붙이면 정의만 남고 검사하지 않는다.

## 주의
- `CHECK` 조건식이 `NULL` 때문에 `UNKNOWN`이 되면 통과한다. 빈 값도 막으려면 `NOT NULL`을 같이 건다.
- `INSERT IGNORE`·`UPDATE IGNORE`는 `CHECK` 위반을 오류 대신 경고로 바꾸고 그 행을 건너뛴다. 실패를 알아야 하는 저장 경로에는 `IGNORE` 대신 일반 `INSERT`를 쓴다.
- `CHECK` 이름은 테이블이 아니라 스키마 안에서 겹치면 안 된다. 여러 테이블에 `chk_status`처럼 같은 이름을 주면 두 번째 테이블 생성이 실패한다.

## summary-beginner

표의 칸마다 "비워 두면 안 돼요", "안 적으면 이 값을 넣어요", "0~100 사이만 돼요" 같은 규칙을 붙여 두는 거예요. 잘못된 값이 들어오면 DB가 받아 주지 않아요.

## summary-junior

`NOT NULL`은 `NULL` 저장을 막고, `DEFAULT`는 생략된 컬럼 값을 채우고, `CHECK (expr)`는 `INSERT`·`UPDATE` 때 조건식이 `FALSE`인 행을 오류로 거부한다. `NULL`로 `UNKNOWN`이 된 조건식은 통과한다.

## summary-senior

값 규칙을 스키마에 두면 저장 경로가 늘어도 규칙이 한 곳에서 지켜진다. 대신 CHECK 식에는 비결정 함수·서브쿼리·변수를 쓸 수 없어, 다른 행이나 다른 테이블을 봐야 하는 규칙은 여전히 애플리케이션 몫으로 남는다.

## body-beginner

시험 답안지 양식을 떠올려 보세요. "이름 칸은 꼭 채워요", "반을 안 적으면 1반으로 처리해요", "점수는 0~100 사이만 적어요" 같은 규칙이 양식에 인쇄돼 있으면, 누가 내든 같은 기준으로 걸러져요. DB 테이블에도 이런 규칙을 붙일 수 있어요.

## 용어
- **제약 조건**: 컬럼에 들어갈 수 있는 값을 정하는 규칙이에요.
- **NULL**: "값이 없음"을 뜻하는 표시예요.
- **NOT NULL**: 이 칸은 비워 둘 수 없다는 규칙이에요.
- **DEFAULT**: 값을 안 적었을 때 대신 들어갈 기본값이에요.
- **CHECK**: 값이 조건식을 만족하는지 검사하는 규칙이에요. 예: `score BETWEEN 0 AND 100`.

자바 코드에서 값을 검사해도, 관리 도구로 직접 넣은 데이터나 다른 서비스가 넣은 데이터는 그 검사를 거치지 않아요. 그래서 꼭 지켜야 하는 규칙은 테이블에도 적어 두는 편이 좋아요. 마이그레이션 파일(`CREATE TABLE`)을 읽을 때 이 단어들을 보게 돼요.

## body-junior

## 만나는 상황
Flyway 마이그레이션의 `CREATE TABLE`에서 `status VARCHAR(20) NOT NULL DEFAULT 'PENDING'`, `CHECK (score BETWEEN 0 AND 100)` 같은 정의를 만난다. 서비스 코드의 검증과 같은 규칙인지 맞춰 보는 것이 읽는 요령이다.

## 고르는 기준
- 반드시 있어야 하는 값: `NOT NULL`.
- 처음에 정해진 상태로 시작하는 값(상태, 개수, 생성 시각): `NOT NULL DEFAULT ...`.
- 범위·목록·컬럼 사이 관계(`end_date >= start_date`): `CHECK`. 다른 컬럼을 참조하는 조건은 컬럼 정의 밖의 테이블 제약으로 쓴다. 컬럼 정의 안의 `CHECK`는 그 컬럼만 참조할 수 있다.

## 순서
1. `INSERT`가 컬럼을 생략하면 그 컬럼에 `DEFAULT` 값이 채워진다.
2. 완성된 행으로 `CHECK` 조건식을 계산한다. `FALSE`면 오류, `TRUE`나 `UNKNOWN`이면 통과한다.

그래서 `DEFAULT`도 `CHECK`를 만족해야 하고, 명시적으로 `NULL`을 넣으면 `DEFAULT`가 아니라 `NULL`이 그대로 검사된다.

## 주의
- 이름을 직접 붙이는 편이 좋다. 위반 오류 메시지에 제약 이름이 나오므로 `chk_quiz_score_range`처럼 쓰면 원인을 바로 찾는다. 스키마 전체에서 겹치지 않게 테이블 이름을 넣는다.
- 확인은 `SHOW CREATE TABLE`이나 `INFORMATION_SCHEMA.CHECK_CONSTRAINTS`로 한다.

## body-senior

CHECK는 행 하나 안에서 판단할 수 있는 규칙만 DB에 맡기도록 설계되어 있다. 식에는 리터럴, 결정적인 내장 함수, 연산자, 같은 테이블의 컬럼만 쓸 수 있고, `NOW()` 같은 비결정 함수, 저장 함수, 변수, 서브쿼리, `AUTO_INCREMENT` 컬럼은 쓸 수 없다. 덕분에 언제 다시 계산해도 같은 답이 나오지만, "같은 팀에 리더는 한 명" 같은 행 간 규칙은 UNIQUE 인덱스나 애플리케이션 로직으로 풀어야 한다.

## 다른 선택지와 고르는 기준
- 목록 값 제한은 `CHECK (status IN (...))`와 `ENUM` 중 고를 수 있다. 값 목록이 자주 바뀔 것 같으면 제약 하나를 바꾸는 `CHECK`가 다루기 쉽다.
- `NOT ENFORCED`는 규칙을 문서로 남기되 기존 데이터 정리 전이라 강제하지 못할 때 쓸 수 있는 중간 단계다.

## 실제로 생길 위험
- 조건식은 평가 시점의 SQL 모드로 계산된다. 식이 SQL 모드에 영향을 받으면 세션마다 결과가 달라질 수 있다.
- `CHECK`가 참조하는 컬럼에는 외래 키의 `ON UPDATE`·`ON DELETE` 동작을 쓸 수 없다. 외래 키 연쇄 동작과 CHECK를 한 컬럼에 겹쳐 설계하지 않는다.
- `IGNORE` 문장은 위반 행을 경고와 함께 건너뛰므로, 일괄 적재에서 행이 조용히 빠질 수 있다.

## example

```sql
CREATE TABLE quiz_attempt (
  id      INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  score   INT NOT NULL DEFAULT 0,
  status  VARCHAR(10) NOT NULL DEFAULT 'PENDING',
  bonus   INT NULL CHECK (bonus >= 0),
  CONSTRAINT chk_quiz_attempt_score CHECK (score BETWEEN 0 AND 100),
  CONSTRAINT chk_quiz_attempt_status CHECK (status IN ('PENDING', 'DONE'))
);

-- 생략한 score·status에는 DEFAULT(0, 'PENDING')가 들어간다
INSERT INTO quiz_attempt (user_id) VALUES (1);

INSERT INTO quiz_attempt (user_id, score, status, bonus) VALUES (2, 80, 'DONE', 5);

-- bonus가 NULL이면 조건식이 UNKNOWN이라 통과한다
INSERT INTO quiz_attempt (user_id, score, bonus) VALUES (3, 50, NULL);

-- 아래 두 문장은 오류로 거부된다
-- INSERT INTO quiz_attempt (user_id, score) VALUES (4, 150);      -- CHECK 위반
-- INSERT INTO quiz_attempt (user_id, status) VALUES (5, NULL);    -- NOT NULL 위반

-- IGNORE는 CHECK 위반을 경고로 바꾸고 그 행을 건너뛴다 (조용히 빠짐)
INSERT IGNORE INTO quiz_attempt (user_id, score) VALUES (6, 150);

SELECT user_id, score, status, bonus FROM quiz_attempt ORDER BY id;

-- 이름을 생략한 bonus 제약은 quiz_attempt_chk_1처럼 만들어진다
SELECT CONSTRAINT_NAME, CHECK_CLAUSE
FROM INFORMATION_SCHEMA.CHECK_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = DATABASE()
ORDER BY CONSTRAINT_NAME;
```

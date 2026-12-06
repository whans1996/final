---
name: 트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK)
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/commit.html
---

## summary

트랜잭션은 SQL 여러 개를 "전부 반영하거나 전부 취소하는" 한 단위로 묶는 방법이다. START TRANSACTION으로 열고, 모두 성공하면 COMMIT으로 확정하고, 중간에 문제가 생기면 ROLLBACK으로 처음 상태로 되돌린다.

## body

## 핵심
- 아무 설정 없이 연결하면 autocommit이 켜진 상태라, 퀴즈 응시 행을 넣는 `INSERT` 하나도 성공하자마자 확정된다. 이미 확정된 것은 뒤에서 `ROLLBACK`을 불러도 돌아오지 않는다.
- 여러 문장을 한 묶음으로 다루려면 먼저 `START TRANSACTION`(같은 뜻의 `BEGIN`)으로 묶음을 연다. 열린 동안에는 문장마다 확정하지 않고, `COMMIT`이나 `ROLLBACK`으로 묶음을 닫으면 그 연결은 다시 이전의 autocommit 설정대로 움직인다.
- `COMMIT`은 묶음 안의 변경을 영구히 남기고 다른 연결에도 보이게 한다. `ROLLBACK`은 묶음 안의 변경을 모두 버린다.
- `SAVEPOINT 이름`으로 묶음 중간에 표시를 남기면, `ROLLBACK TO SAVEPOINT 이름`으로 그 뒤의 변경만 되돌릴 수 있다.
- 스프링에서는 `@Transactional` 메서드가 이 경계가 된다. 메서드가 정상으로 끝나면 커밋, 런타임 예외로 끝나면 롤백한다.

## 주의
- 문장 하나가 오류로 실패하면 보통 그 문장만 취소되고 트랜잭션은 열린 채로 남는다. 앞 문장까지 취소하려면 `ROLLBACK`을 직접 실행해야 한다. 교착 상태로 실패한 경우는 예외로, InnoDB가 트랜잭션 전체를 롤백한다.
- `CREATE TABLE`·`ALTER TABLE` 같은 스키마 변경 문장과, 진행 중에 다시 실행한 `START TRANSACTION`은 그 전에 열린 트랜잭션을 먼저 커밋해 버린다(묵시적 커밋).
- InnoDB처럼 트랜잭션을 지원하는 저장 엔진의 테이블만 롤백된다.

## summary-beginner

여러 작업을 "전부 하거나, 하나도 안 하거나"로 묶는 상자예요. 상자 안에서 작업하다가 다 잘 되면 COMMIT으로 확정하고, 하나라도 틀어지면 ROLLBACK으로 상자 안의 작업을 모두 없던 일로 만들어요.

## summary-junior

`START TRANSACTION`으로 자동 확정을 멈추고, 이어지는 `INSERT`·`UPDATE`를 `COMMIT`으로 한꺼번에 확정하거나 `ROLLBACK`으로 모두 취소한다. 일부만 되돌리려면 `SAVEPOINT`를 쓰고, 스키마 변경 문장은 묵시적으로 커밋하므로 묶음 밖에서 실행한다.

## summary-senior

트랜잭션 경계를 넓게 잡으면 원자성의 범위는 커지지만 잠금을 쥐는 시간도 길어진다. 경계는 "함께 성공하거나 함께 실패해야 하는 최소 범위"로 잡고, 묵시적 커밋 문장과 외부 호출이 그 안에 섞이지 않게 하는 것이 설계의 핵심이다.

## body-beginner

퀴즈를 다 풀고 "제출"을 눌렀다고 해 볼게요. 바이브노트는 이때 세 가지를 저장해요. 몇 점을 받았는지, 문항마다 무엇을 골랐는지, 틀린 카드를 언제 복습할지요. 그런데 점수만 저장되고 답안 저장에서 문제가 생기면, 점수는 있는데 무엇을 틀렸는지 모르는 이상한 기록이 남아요.

그래서 세 가지 저장을 상자 하나에 넣어요. 상자를 열고(START TRANSACTION) 차례로 저장한 뒤, 모두 잘 되면 상자를 닫아 확정해요(COMMIT). 중간에 하나라도 실패하면 상자 안의 저장을 모두 없던 일로 해요(ROLLBACK). 그러면 "전부 저장됨"이나 "아무것도 저장 안 됨" 둘 중 하나만 남아요.

## 용어
- **트랜잭션**: 함께 성공하거나 함께 취소되어야 하는 작업 묶음이에요.
- **COMMIT**: 묶음 안의 변경을 확정해요. 확정한 뒤에는 되돌릴 수 없어요.
- **ROLLBACK**: 묶음 안의 변경을 모두 되돌려요.
- **autocommit**: 문장 하나가 끝날 때마다 바로 확정하는 설정이에요. MySQL은 처음에 켜져 있어요.
- **SAVEPOINT**: 묶음 중간에 꽂아 두는 책갈피예요. 책갈피 뒤의 작업만 되돌릴 수 있어요.

## body-junior

## 만나는 상황
퀴즈 제출처럼 테이블 여러 개를 함께 바꾸는 서비스 메서드다. `@Transactional`이 붙은 메서드는 시작할 때 트랜잭션을 열고, 끝날 때 커밋이나 롤백을 실행한다. SQL 클라이언트에서 같은 흐름을 직접 재현해 보면 경계를 이해하기 쉽다.

## 실행 순서
1. `START TRANSACTION`으로 묶음을 연다.
2. `quiz_attempts`에 응시 행을 넣고, `LAST_INSERT_ID()`로 받은 id로 `quiz_answers`에 답안을 넣는다. 아직 다른 연결에는 보이지 않는다.
3. 틀린 문항의 카드로 `review_plans` 행을 넣는다.
4. 모두 성공하면 `COMMIT`, 어느 하나라도 실패하면 `ROLLBACK`.

확정이 마지막에 한 번뿐이라 2·3 어디서 실패해도 앞 저장을 함께 버릴 수 있다.

## 고르는 기준
- 함께 바뀌어야 하는 문장이 둘 이상이면 묶는다. 문장 하나는 autocommit으로 충분하다.
- 묶음의 일부가 실패해도 나머지는 살리고 싶으면 `SAVEPOINT`를 쓴다. 예: 추천 복습 계획 추가가 실패해도 채점 결과는 남긴다.
- 읽기만 하는 묶음은 `START TRANSACTION READ ONLY`로 의도를 드러낼 수 있다.

## 주의
- 오류가 난 문장 뒤에 아무 처리 없이 다음 문장을 실행하면, 실패한 문장만 빠진 채 나머지가 커밋될 수 있다. 실패를 만나면 롤백하도록 코드를 짠다.
- `SET autocommit = 0`은 그 연결에만 적용된다. 커넥션 풀이 연결을 재사용하므로, 바꿨다면 돌려놓는다.

## body-senior

MySQL은 "기본은 문장마다 확정, 필요할 때만 묶음"으로 설계되어 있다. 짧은 쓰기가 대부분인 웹 서비스에는 편하지만, 어디까지 묶을지는 개발자가 경계를 직접 선언해야 정해진다.

## 경계를 잡는 기준
- 트랜잭션 안에서 바꾼 행의 잠금은 커밋이나 롤백까지 유지된다. 경계 안에서 LLM 호출이나 외부 API 호출을 기다리면, 그 시간만큼 같은 행을 노리는 요청이 모두 멈춘다. 외부 호출은 경계 밖으로 빼고, 결과를 받은 뒤 짧은 트랜잭션으로 저장한다.
- 경계 안에 묵시적 커밋 문장이 섞이면 "원자적"이라는 가정이 소리 없이 깨진다. 데이터 이전 스크립트에서 `ALTER TABLE`과 `UPDATE`를 한 묶음으로 쓰지 않는다.

## 다른 선택지
- `SAVEPOINT`: 실패해도 되는 부분 작업을 표시해 그 부분만 되돌린다. 스프링의 중첩 전파(`NESTED`)가 이 기능을 쓴다.
- `COMMIT AND CHAIN`: 커밋 직후 같은 설정으로 새 트랜잭션을 바로 연다. 큰 일괄 작업을 구간별로 확정할 때 쓸 수 있다.
- `SET autocommit = 0`: 세션 전체를 묶음 모드로 바꾼다. 커밋을 잊으면 잠금과 언두 기록이 계속 쌓이므로, 애플리케이션에서는 명시적 경계가 더 안전하다.

## 실제로 생길 위험
- 답안 `INSERT`가 중복 키 오류로 취소돼도, 그 문장이 실행 중에 건 행 잠금은 묶음을 닫을 때까지 풀리지 않는다. 서비스가 예외를 삼키고 롤백 없이 연결을 오래 쥐고 있으면 같은 행을 노리는 다른 요청이 그 잠금 앞에서 기다린다.
- 오래 열린 트랜잭션은 InnoDB가 옛 버전 행을 지우지 못하게 만들어 언두 기록이 불어나고, 다른 조회도 느려질 수 있다.

## example

```sql
CREATE TABLE quiz_attempts (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL,
  score INT NOT NULL, total INT NOT NULL
);
CREATE TABLE quiz_answers (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, attempt_id BIGINT NOT NULL,
  question_id BIGINT NOT NULL, is_correct BOOLEAN NOT NULL,
  UNIQUE KEY uk_quiz_answers_attempt_question (attempt_id, question_id)
);
CREATE TABLE review_plans (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL,
  concept_id BIGINT NOT NULL, plan_date DATE NOT NULL
);

-- 1) 채점 결과: 응시, 답안, 오답 복습을 한 묶음으로 확정한다
START TRANSACTION;
INSERT INTO quiz_attempts (user_id, score, total) VALUES (1, 1, 2);
SET @attempt = LAST_INSERT_ID();
INSERT INTO quiz_answers (attempt_id, question_id, is_correct) VALUES (@attempt, 100, TRUE), (@attempt, 101, FALSE);
INSERT INTO review_plans (user_id, concept_id, plan_date) VALUES (1, 10, '2026-12-07');
COMMIT;

-- 2) 중간에 실패했다고 보고 묶음 전체를 버린다
START TRANSACTION;
INSERT INTO quiz_attempts (user_id, score, total) VALUES (2, 2, 2);
-- (여기서 답안 INSERT가 중복 키 오류로 실패했다고 하자. 그 문장만 취소되고 묶음은 열려 있다)
ROLLBACK;
SELECT COUNT(*) AS attempts FROM quiz_attempts;  -- 1

-- 3) SAVEPOINT: 묶음의 뒷부분만 되돌린다
START TRANSACTION;
INSERT INTO review_plans (user_id, concept_id, plan_date) VALUES (1, 11, '2026-12-08');
SAVEPOINT extra_plans;
INSERT INTO review_plans (user_id, concept_id, plan_date) VALUES (1, 12, '2026-12-09');
ROLLBACK TO SAVEPOINT extra_plans;  -- 12번 카드 계획만 취소
COMMIT;

-- 4) autocommit을 끄면 COMMIT 전까지 확정되지 않는다 (이 연결에만 적용)
SET autocommit = 0;
UPDATE quiz_attempts SET score = 2 WHERE user_id = 1;
ROLLBACK;
SET autocommit = 1;

-- 5) 묵시적 커밋: CREATE TABLE이 앞의 DELETE를 먼저 확정해 ROLLBACK이 소용없다
START TRANSACTION;
DELETE FROM review_plans WHERE concept_id = 11;
CREATE TABLE review_plans_backup (id BIGINT PRIMARY KEY);
ROLLBACK;

SELECT a.user_id, a.score, r.concept_id
FROM quiz_attempts a LEFT JOIN review_plans r ON r.user_id = a.user_id
ORDER BY r.concept_id;  -- score 1, 10번 카드만 남는다
```

---
name: 중복 키 처리 (UNIQUE·ON DUPLICATE KEY UPDATE)
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/insert-on-duplicate.html
prereq: 기본 키와 외래 키
---

## summary

INSERT ... ON DUPLICATE KEY UPDATE는 넣으려는 행의 PRIMARY KEY나 UNIQUE 값이 이미 있으면 새 행을 만드는 대신 그 행을 고친다. "없으면 넣고, 있으면 바꾸기"를 조회 없이 문장 하나로 처리한다.

## body

## 핵심
- 새 행이 기본 키나 `UNIQUE` 인덱스의 기존 값과 부딪히면, MySQL은 삽입을 멈추고 그 기존 행에 `ON DUPLICATE KEY UPDATE` 뒤의 대입을 실행한다.
- 무엇이 "같은 행"인지는 문장이 아니라 테이블의 고유 제약이 정한다. 바이브노트 추천 이유 캐시라면 `PRIMARY KEY (user_id, concept_id)`가 그 기준이다.
- 넣으려던 새 값은 행 별칭으로 부른다: `VALUES (...) AS r ON DUPLICATE KEY UPDATE reason = r.reason`. 이전 표기 `VALUES(reason)` 함수는 사용 중단 예정이다.
- 영향 행 수는 새로 넣으면 1, 기존 행을 바꾸면 2, 기존 값과 똑같아 바뀐 것이 없으면 0이다.

## 주의
- 매퍼 반환값을 `== 1`로 성공 판정하면 갱신 때 2를 받아 실패로 오해한다. 값이 그대로인 경우의 반환값은 JDBC 연결 옵션에 따라 1로 보고되기도 한다.
- `AUTO_INCREMENT` 컬럼이 있는 테이블은 갱신으로 끝나도 자동 증가 번호가 하나 소비될 수 있어 id에 빈 번호가 생긴다.
- 고유 인덱스가 둘 이상인 테이블에서는 서로 다른 기존 행과 동시에 부딪힐 수 있고, 그때는 그중 한 행만 고친다.

## summary-beginner

도장 쿠폰 카드에 도장을 찍을 때, 카드가 없으면 새 카드를 만들고 이미 있으면 그 카드에 도장만 하나 더 찍는 방식이에요. "있나 없나 먼저 찾아보기"를 DB가 알아서 해 줘요.

## summary-junior

매퍼 `<insert>`에 `INSERT ... VALUES (...) AS r ON DUPLICATE KEY UPDATE col = r.col`을 쓰면 고유 키가 겹칠 때 기존 행을 고친다. 겹침 기준은 테이블의 `PRIMARY KEY`·`UNIQUE`이고, 반환값은 삽입 1·갱신 2다.

## summary-senior

조회 후 분기하던 두 단계를 고유 인덱스에 맡긴 한 문장으로 합쳐 동시 요청 사이의 틈을 없앤다. 대신 "같은 행"의 기준이 SQL이 아니라 스키마에 숨어 있어, 나중에 붙인 고유 인덱스 하나가 문장의 동작을 바꿀 수 있다.

## body-beginner

카페 도장 쿠폰을 떠올려 보세요. 처음 온 손님이면 새 쿠폰 카드를 만들어 도장 하나를 찍고, 이미 카드가 있는 손님이면 그 카드에 도장을 하나 더 찍어요. 손님마다 카드는 딱 한 장이어야 하지요.

DB에서도 이런 일이 많아요. 바이브노트에서 "사용자마다, 날짜마다 푼 문제 수 한 줄"을 저장한다면, 그날 처음 푼 문제면 새 줄을 만들고 이미 줄이 있으면 숫자만 올려야 해요. ON DUPLICATE KEY UPDATE는 이 판단을 한 문장으로 해 줘요.

DB가 "이미 있다"를 판단하는 기준은 "겹치면 안 된다"고 정해 둔 컬럼이에요. 사용자 번호와 날짜를 묶어 겹치지 않게 정해 두면, 같은 사용자의 같은 날짜 줄이 또 들어오려 할 때 새 줄 대신 기존 줄을 고쳐요.

## 용어
- **UNIQUE**: 이 컬럼(또는 컬럼 묶음)에 같은 값이 두 번 들어갈 수 없다는 규칙이에요.
- **중복 키**: 그 규칙에 걸리는, 이미 있는 값이에요.
- **업서트(upsert)**: update와 insert를 합친 말로, 있으면 고치고 없으면 넣는 동작이에요.
- **영향 행 수**: 문장 하나가 몇 줄을 바꿨는지 DB가 알려 주는 숫자예요.

## body-junior

## 어디서 만나나
추천 이유 캐시, 날짜별 학습 통계, 사용자 설정처럼 "조합마다 한 줄"인 데이터를 저장하는 서비스다. `selectOne()`으로 있는지 보고 `insert()`나 `update()`로 나누는 코드를 이 문장 하나로 바꿀 수 있다.

## 순서
1. 고유 제약부터 건다: `PRIMARY KEY (user_id, study_date)`. 제약이 없으면 부딪힐 일이 없어 매번 새 행이 쌓인다.
2. 매퍼 `<insert>`에 문장을 쓴다. 누적이면 `VALUES (#{userId}, #{date}, 1) AS n(uid, d, add_solved) ON DUPLICATE KEY UPDATE solved = solved + add_solved`처럼 쓴다.
3. 서비스는 이 매퍼 메서드 하나만 부른다. 처음이면 삽입, 이미 있으면 누적이 DB 안에서 정해진다.
4. 어느 쪽이었는지 알아야 하면 반환값(1 또는 2)을 본다.

판단을 DB에 맡겨야 "있는지 확인"과 "쓰기" 사이에 다른 요청이 끼어들 틈이 사라진다. 조회 후 분기 코드는 두 요청이 동시에 "없음"을 보고 둘 다 삽입을 시도할 수 있다.

## 주의
- `AS n(uid, d, add_solved)`처럼 새 값에 테이블과 다른 컬럼 이름을 붙이면, 대입식에서 `solved`는 기존 값, `add_solved`는 새 값이라는 구분이 분명해진다.
- `UPDATE` 절에 적지 않은 컬럼은 기존 값을 그대로 유지한다. 갱신 시각처럼 같이 바꿔야 할 컬럼은 빠짐없이 적는다.

## body-senior

이 문장은 "이미 있는가"의 판단을 애플리케이션에서 고유 인덱스로 옮긴다. 판단과 쓰기가 한 문장 안에서 끝나므로 동시 요청 사이에 경쟁이 생기지 않는다. 대가는 기준이 SQL에 드러나지 않는다는 점이다. 나중에 누가 같은 테이블에 고유 인덱스를 하나 더 걸면, 같은 문장이 그 새 키의 충돌에도 갱신으로 반응한다.

## 다른 선택지와 고르는 기준
- `INSERT IGNORE`: 겹치면 아무것도 하지 않으면 될 때(찜 추가) 짧다. 다만 중복 키뿐 아니라 값 잘림 같은 다른 오류도 경고로 바꿔 넘기므로, 데이터 검증을 기대하는 저장에는 쓰지 않는다.
- `REPLACE`: 겹치는 기존 행을 지우고 새로 넣는다. 적지 않은 컬럼이 기본값으로 돌아가고, 자동 증가 id가 바뀌며, 외래 키 참조 동작이 걸린 자식 행이 함께 지워질 수 있다. "고치기"를 원하면 맞지 않는다.
- 조회 후 분기 + 고유 제약: 갱신 전에 복잡한 비즈니스 판단이 필요하면 이 방식을 쓰고, 동시 삽입 때 나는 중복 키 예외를 잡아 다시 조회한다.

## 실제로 생길 위험
- 부딪힌 기존 행에 잠금이 걸리므로, 같은 키로 요청이 몰리면 그 행에서 대기가 생기고 여러 행을 한 번에 업서트할 때는 순서에 따라 교착 상태가 날 수 있다. 여러 행이면 키 순서로 정렬해 보내기를 권한다.
- 자동 증가 번호 소비는 갱신이 대부분인 테이블에서 id를 빠르게 늘린다. 조합 자체가 키인 테이블이라면 별도 `AUTO_INCREMENT` id를 두지 않는 편이 낫다.

## example

```sql
-- 추천 이유 캐시: 사용자 × 카드마다 한 줄
CREATE TABLE recommendation_reasons (
  user_id      BIGINT NOT NULL,
  concept_id   BIGINT NOT NULL,
  reason       VARCHAR(300) NOT NULL,
  refreshed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id, concept_id)
);
-- 날짜별 학습 통계: 사용자 × 날짜마다 한 줄
CREATE TABLE study_stats (
  user_id    BIGINT NOT NULL,
  study_date DATE NOT NULL,
  solved     INT NOT NULL,
  correct    INT NOT NULL,
  PRIMARY KEY (user_id, study_date)
);

-- 처음: 행이 없으니 삽입 (영향 행 수 1)
INSERT INTO recommendation_reasons (user_id, concept_id, reason, refreshed_at)
VALUES (1, 10, '최근 퀴즈에서 JOIN 문항을 틀렸어요', '2026-12-05 09:00:00') AS r
ON DUPLICATE KEY UPDATE reason = r.reason, refreshed_at = r.refreshed_at;

-- 같은 키로 다시: 기존 행의 이유와 시각만 바뀐다 (영향 행 수 2)
INSERT INTO recommendation_reasons (user_id, concept_id, reason, refreshed_at)
VALUES (1, 10, '찜한 인덱스 카드와 이어지는 개념이에요', '2026-12-06 09:00:00') AS r
ON DUPLICATE KEY UPDATE reason = r.reason, refreshed_at = r.refreshed_at;
SELECT ROW_COUNT() AS affected;

-- 누적: 새 값에 다른 이름을 붙여 기존 값과 구분한다. 여러 행도 한 번에
INSERT INTO study_stats (user_id, study_date, solved, correct)
VALUES (1, '2026-12-06', 1, 1), (2, '2026-12-06', 3, 2), (1, '2026-12-06', 2, 1)
  AS n(uid, d, add_solved, add_correct)
ON DUPLICATE KEY UPDATE solved = solved + add_solved, correct = correct + add_correct;
SELECT user_id, study_date, solved, correct FROM study_stats ORDER BY user_id;  -- 1번: 3, 2

-- REPLACE는 지우고 다시 넣는다: 적지 않은 refreshed_at이 기본값(지금 시각)으로 돌아간다
REPLACE INTO recommendation_reasons (user_id, concept_id, reason)
VALUES (1, 10, 'REPLACE로 덮어쓴 이유');
SELECT reason, refreshed_at FROM recommendation_reasons;
```

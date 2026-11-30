---
name: 중복 키 처리 (UNIQUE·ON DUPLICATE KEY UPDATE)
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/insert-on-duplicate.html
---

## summary

INSERT ... ON DUPLICATE KEY UPDATE는 넣으려는 행이 UNIQUE 인덱스나 PRIMARY KEY 값과 겹치면 새 행 대신 기존 행을 고친다. "없으면 넣고 있으면 갱신"을 한 문장으로 처리한다.

## body

## 핵심
- 넣을 행이 `UNIQUE` 인덱스나 `PRIMARY KEY`에 중복 값을 만들면 `INSERT` 대신 기존 행의 `UPDATE`가 일어난다.
- 새로 넣을 값은 행 별칭으로 참조한다: `VALUES (...) AS new ON DUPLICATE KEY UPDATE c = new.a + new.b`. 컬럼 별칭(`AS new(m, n, p)`)을 주면 `c = m + n`처럼 짧게 쓸 수 있다.
- 영향 받은 행 수는 새로 넣으면 1, 기존 행을 바꾸면 2, 같은 값으로 바꿔 변화가 없으면 0이다.
- 갱신할 컬럼은 쉼표로 여러 개 적을 수 있다.

## 주의
- `VALUES(col)` 함수로 새 값을 참조하는 방식은 폐기 예정이다. AI가 이 형태로 쓰면 행 별칭(`AS new`)으로 바꾼다.
- `UNIQUE` 인덱스가 여러 개인 테이블에서는 쓰지 않는 편이 좋다. 여러 행이 겹쳐도 한 행만 갱신된다.
- InnoDB에서 `AUTO_INCREMENT` 컬럼이 있으면, 실제로는 갱신만 일어나도 자동 증가 값이 올라간다. id가 띄엄띄엄 생기는 것은 정상이다.
- 영향 행 수를 "1이면 성공"으로 검사하는 코드는 갱신 때 2를 받아 실패로 오판한다.

## summary-beginner

출석부에 이름을 적을 때 이미 이름이 있으면 새 줄을 쓰지 않고 그 줄의 출석 횟수만 하나 올리는 방식이에요. "없으면 추가, 있으면 수정"을 한 번에 해요.

## summary-junior

`INSERT ... VALUES (...) AS new ON DUPLICATE KEY UPDATE c = new.a + new.b`는 `UNIQUE`·`PRIMARY KEY` 충돌 시 기존 행을 갱신한다. 영향 행 수 1·2·0으로 삽입·갱신·변화 없음을 구분한다.

## summary-senior

조회 후 분기하는 두 문장을 한 문장으로 합쳐 경쟁 조건을 줄이는 대신, 어떤 고유 키가 충돌했는지 문장이 드러내지 않고 자동 증가 값 소비·복제 안전성 같은 부수 효과를 받아들인다.

## body-beginner

출석부를 떠올려 보세요. 학생이 오면 이름을 찾아보고, 이미 있으면 출석 횟수에 1을 더하고, 없으면 새 줄에 이름을 적어요. 이 "찾아보고 → 있으면 수정, 없으면 추가"를 DB가 한 문장으로 해 주는 게 `ON DUPLICATE KEY UPDATE`예요.

DB가 "이미 있다"를 판단하는 기준은 겹치면 안 된다고 정해 둔 컬럼이에요. 기본 키나 `UNIQUE`로 지정한 컬럼에 같은 값이 들어오려 하면, 새 줄을 만드는 대신 기존 줄을 고쳐요.

## 용어
- **UNIQUE**: 이 컬럼(또는 컬럼 묶음)에 같은 값이 두 번 들어갈 수 없다는 규칙이에요.
- **중복 키**: 그 규칙에 걸리는 값이에요.
- **업서트(upsert)**: update와 insert를 합친 말로, 있으면 고치고 없으면 넣는 동작을 가리켜요.

"사용자마다 하루 조회 수 1줄", "사용자와 카드 조합마다 북마크 1개"처럼 조합이 하나뿐이어야 하는 데이터를 저장할 때 자주 써요.

## body-junior

## 핵심
- 충돌 판단은 `PRIMARY KEY`와 모든 `UNIQUE` 인덱스를 기준으로 한다. 그래서 "무엇이 겹치면 갱신할지"는 테이블에 건 고유 제약이 정한다.
- 행 별칭: `VALUES (1, 2, 3) AS new ON DUPLICATE KEY UPDATE c = new.a + new.b`. 컬럼 별칭도 줄 수 있다: `AS new(m, n, p)`.
- 컬럼 별칭을 쓰지 않거나 별칭이 컬럼 이름과 같으면, `ON DUPLICATE KEY UPDATE` 안에서 행 별칭으로 컬럼을 구분해야 한다. 누적처럼 기존 값과 새 값을 함께 쓸 때는 컬럼 별칭을 테이블 컬럼과 다른 이름으로 주면 헷갈리지 않는다.
- 행 별칭은 테이블 이름과 같으면 안 된다.

## 순서
1. 먼저 고유 제약(`UNIQUE (user_id, concept_id)`)을 테이블에 건다. 이것이 없으면 중복이 생기지 않으니 항상 `INSERT`만 된다.
2. `INSERT`를 시도한다.
3. 고유 키 충돌이 나면 `ON DUPLICATE KEY UPDATE`의 대입을 기존 행에 적용한다.
4. 영향 행 수(1·2·0)로 무엇이 일어났는지 확인한다.

## 주의
- AI 코드가 "SELECT로 있는지 확인 → 없으면 INSERT"를 두 문장으로 나눠 쓰면, 그 사이에 다른 요청이 같은 키를 넣어 중복 키 오류가 날 수 있다. 고유 제약을 걸고 이 문장 하나로 합치는 편이 안전하다.
- `VALUES()` 함수 표기는 폐기 예정이다. 새 코드는 행 별칭을 쓴다.
- 영향 행 수는 갱신 시 2다. 접속 옵션 `CLIENT_FOUND_ROWS`를 켜면 변화 없는 갱신도 0 대신 1로 나온다.
- `IGNORE`와 함께 쓰면 고유 키가 여러 개일 때 예상과 다르게 동작할 수 있다.

## body-senior

이 문장은 고유 제약을 "존재 확인"의 근거로 쓴다. 애플리케이션이 먼저 조회하고 분기하는 대신 DB의 고유 인덱스 충돌을 신호로 삼으므로, 판단과 쓰기가 한 문장 안에서 끝난다.

대가는 충돌 기준이 문장 밖에 있다는 점이다. 테이블에 고유 인덱스가 둘 이상이면 어느 쪽이 충돌했는지에 따라 갱신 대상이 달라지고, 여러 행과 겹쳐도 한 행만 갱신된다. 매뉴얼도 고유 인덱스가 여러 개인 테이블에서는 피하라고 권한다. 같은 이유로 그런 테이블에 대한 이 문장은 문장 기반 복제에서 안전하지 않은 것으로 표시된다.

`INSERT ... SELECT ... ON DUPLICATE KEY UPDATE`도 `SELECT`의 행 순서가 보장되지 않아 문장 기반 복제에서 원본과 복제본이 달라질 수 있다. `MIXED` 모드에서는 행 기반으로 기록된다.

InnoDB에서는 갱신으로 끝나도 자동 증가 값이 올라가므로, 쓰기가 잦은 업서트 테이블은 id가 빠르게 소모된다. 집계 테이블처럼 자연 키(`user_id`, `date`)가 있으면 그것을 `PRIMARY KEY`로 삼고 대리 키를 두지 않는 것도 선택지다.

## example

```sql
CREATE TABLE daily_view (
  user_id    INT  NOT NULL,
  view_date  DATE NOT NULL,
  view_count INT  NOT NULL,
  PRIMARY KEY (user_id, view_date)
);

-- 첫 호출: 행이 없으니 INSERT (영향 행 수 1)
-- 컬럼 별칭(delta)을 테이블 컬럼과 다르게 주면 view_count는 기존 값을 뜻한다
INSERT INTO daily_view (user_id, view_date, view_count)
VALUES (1, '2026-11-30', 1) AS new(uid, vdate, delta)
ON DUPLICATE KEY UPDATE view_count = view_count + delta;

-- 두 번째 호출: 기본 키가 겹치니 UPDATE (영향 행 수 2)
INSERT INTO daily_view (user_id, view_date, view_count)
VALUES (1, '2026-11-30', 1) AS new(uid, vdate, delta)
ON DUPLICATE KEY UPDATE view_count = view_count + delta;

SELECT * FROM daily_view;  -- view_count = 2

CREATE TABLE bookmark (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  user_id    INT NOT NULL,
  concept_id INT NOT NULL,
  memo       VARCHAR(100) NOT NULL,
  UNIQUE KEY uk_bookmark (user_id, concept_id)
);

-- 여러 행을 한 번에: (1, 10)은 두 번 나오므로 두 번째가 메모만 바꾼다
INSERT INTO bookmark (user_id, concept_id, memo)
VALUES (1, 10, '처음'), (1, 11, '다른 카드'), (1, 10, '고친 메모') AS new
ON DUPLICATE KEY UPDATE memo = new.memo;

SELECT id, user_id, concept_id, memo FROM bookmark ORDER BY id;
```

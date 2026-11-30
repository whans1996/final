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
- 넣으려는 행이 `PRIMARY KEY`나 `UNIQUE` 인덱스 값과 겹치면 새 행을 만들지 않고 기존 행에 `UPDATE` 절의 대입을 적용한다.
- "무엇이 겹치면 갱신할지"는 문장이 아니라 테이블의 고유 제약이 정한다. 북마크라면 `UNIQUE (user_id, concept_id)`가 그 기준이다.
- 새로 넣으려던 값은 행 별칭으로 가리킨다: `VALUES (...) AS new ON DUPLICATE KEY UPDATE memo = new.memo`.
- 영향 행 수는 새로 넣으면 1, 기존 행을 바꾸면 2다.

## 주의
- `VALUES(col)` 함수로 새 값을 가리키는 표기는 폐기 예정이다. AI 코드에 보이면 행 별칭으로 바꾼다.
- 매퍼가 돌려준 영향 행 수를 `== 1`로 성공 판정하면 갱신 때 2를 받아 실패로 오판한다.
- `AUTO_INCREMENT` id가 있는 테이블은 갱신으로 끝나도 자동 증가 값이 소비될 수 있어 id에 빈 번호가 생긴다.

## summary-beginner

출석부에 이름을 적을 때 이미 이름이 있으면 새 줄을 쓰지 않고 그 줄의 출석 횟수만 하나 올리는 방식이에요. "없으면 추가, 있으면 수정"을 한 번에 해요.

## summary-junior

MyBatis `<insert>`에 `INSERT ... VALUES (...) AS new ON DUPLICATE KEY UPDATE memo = new.memo`를 쓰면 고유 키가 겹칠 때 기존 행을 고친다. 매퍼가 돌려주는 영향 행 수는 삽입이면 1, 갱신이면 2다.

## summary-senior

조회 후 분기하던 두 단계를 고유 제약에 맡긴 한 문장으로 합쳐 동시 요청 사이의 틈을 없앤다. 대신 갱신 기준이 문장이 아니라 스키마에 숨고, 갱신으로 끝나도 자동 증가 값이 소비되는 부수 효과를 받아들인다.

## body-beginner

출석부를 떠올려 보세요. 학생이 오면 이름을 찾아보고, 이미 있으면 출석 횟수에 1을 더하고, 없으면 새 줄에 이름을 적어요. 이 "찾아보고 → 있으면 수정, 없으면 추가"를 DB가 한 문장으로 해 주는 게 `ON DUPLICATE KEY UPDATE`예요.

DB가 "이미 있다"를 판단하는 기준은 겹치면 안 된다고 정해 둔 컬럼이에요. 기본 키나 `UNIQUE`로 지정한 컬럼에 같은 값이 들어오려 하면, 새 줄을 만드는 대신 기존 줄을 고쳐요.

## 용어
- **UNIQUE**: 이 컬럼(또는 컬럼 묶음)에 같은 값이 두 번 들어갈 수 없다는 규칙이에요.
- **중복 키**: 그 규칙에 걸리는 값이에요.
- **업서트(upsert)**: update와 insert를 합친 말로, 있으면 고치고 없으면 넣는 동작을 가리켜요.

"사용자마다 하루 조회 수 1줄", "사용자와 카드 조합마다 북마크 1개"처럼 조합이 하나뿐이어야 하는 데이터를 저장할 때 자주 써요.

## body-junior

## 어디서 만나나
북마크, 일별 조회 수, 사용자 설정처럼 "조합마다 한 줄"인 데이터를 저장하는 서비스다. AI 코드가 `selectOne()`으로 있는지 보고 결과에 따라 `insert()`·`update()`로 나누면, 이 문장 하나로 바꿀 수 있는지 본다.

## 순서
1. 테이블에 고유 제약을 먼저 건다: `PRIMARY KEY (user_id, view_date)`나 `UNIQUE (user_id, concept_id)`. 제약이 없으면 겹침이 생기지 않아 매번 새 행이 들어간다.
2. 매퍼 XML `<insert>`에 문장을 쓴다: `VALUES (#{userId}, #{date}, 1) AS new(uid, vdate, delta) ON DUPLICATE KEY UPDATE view_count = view_count + delta`.
3. 서비스는 이 매퍼 메서드 하나만 부른다. 처음이면 삽입, 이미 있으면 누적이 DB 안에서 정해진다.
4. 무엇이 일어났는지 알아야 하면 반환값을 본다. 1이면 삽입, 2면 갱신이다.

제약이 있어야 충돌이 생기고, 판단을 DB에 맡겨야 "확인"과 "쓰기" 사이에 다른 요청이 끼어들 틈이 없어진다.

## 주의
- 조회 후 분기 코드는 두 요청이 동시에 "없음"을 보고 둘 다 삽입할 수 있다. 고유 제약이 있으면 한쪽이 중복 키 오류로 실패하고, 없으면 중복 행이 쌓인다.
- 누적할 때 컬럼 별칭(`delta`)을 테이블 컬럼과 다른 이름으로 주면, `view_count`는 기존 값이고 `delta`는 새 값이라는 구분이 분명해진다.
- 값이 그대로인 갱신의 영향 행 수는 접속 옵션(`CLIENT_FOUND_ROWS`)에 따라 달라질 수 있다. 반환값으로 분기한다면 실제 값을 테스트로 확인한다.

## body-senior

이 문장은 "이미 있는가"의 판단을 애플리케이션에서 DB 고유 인덱스로 옮긴다. 판단과 쓰기가 한 문장 안에서 끝나니 동시 요청 사이의 틈이 사라지고 서비스 코드도 짧아진다.

대가는 갱신 기준이 SQL에 드러나지 않는다는 점이다. 나중에 누가 테이블에 고유 인덱스를 하나 더 걸면, 같은 문장이 그 키의 충돌로도 갱신을 일으켜 의도와 다른 행을 고칠 수 있다. 업서트 대상 테이블은 고유 키를 하나로 유지하는 편이 안전하다. 또 갱신으로 끝나도 자동 증가 값이 소비될 수 있으니, 일별 집계처럼 자연 키가 분명하면 그것을 `PRIMARY KEY`로 삼고 대리 키를 두지 않는 것도 선택지다.

다른 선택지와 고르는 기준은 이렇다. 겹치면 아무것도 하지 않으면 되는 경우(첫 방문 기록)는 `INSERT IGNORE`가 짧지만, 중복 키 말고 다른 오류까지 경고로 바꿀 수 있다. `REPLACE`는 기존 행을 지우고 새로 넣으므로 적지 않은 컬럼이 기본값으로 돌아가고 외래 키의 연쇄 삭제가 일어날 수 있다. 그냥 `INSERT`한 뒤 스프링의 `DuplicateKeyException`을 잡아 처리하는 방법은 충돌이 드물고 충돌 때 다른 처리를 해야 할 때 맞다.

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

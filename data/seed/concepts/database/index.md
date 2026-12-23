---
name: 인덱스와 복합 인덱스
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/multiple-column-indexes.html
ncs: 2001020405_19v4, 2001020408_19v4, 2001020404_19v4
prereq: 기본 키와 외래 키
---

## summary

인덱스는 컬럼 값을 미리 정렬해 두고 조건에 맞는 행으로 곧장 찾아가게 하는 자료 구조다. 컬럼 여러 개를 묶은 복합 인덱스는 첫 컬럼부터 이어진 조건에만 쓰이므로, 자주 보내는 쿼리 모양에 맞춰 컬럼 순서를 정한다.

## body

## 핵심
- 인덱스는 지정한 컬럼 순서대로 값을 정렬해 두고, 값마다 그 행의 위치(InnoDB에서는 기본 키)를 함께 적어 둔 목록이다.
- 복합 인덱스 `(user_id, status, plan_date)`는 먼저 `user_id`로, 같은 `user_id` 안에서는 `status`로, 그 안에서는 `plan_date`로 정렬된다. 그래서 `user_id` → `user_id + status` → 세 컬럼 모두처럼 앞에서부터 이어진 조건에 쓰인다.
- 앞쪽 컬럼을 모두 등호로 고정하면, 다음 컬럼의 범위 조건과 그 컬럼 기준 정렬까지 인덱스 순서로 처리된다.
- 대가도 있다. 행을 넣고 고치고 지울 때마다 인덱스도 같이 고쳐야 하고, 인덱스마다 저장 공간을 차지한다.

## 주의
- 첫 컬럼 조건이 빠지면 그 복합 인덱스로 구간을 바로 찾아가지 못한다. 중간 컬럼이 빠지면 그 앞까지만 쓰인다.
- 컬럼을 함수로 감싼 조건(`DATE(created_at) = ...`)과 `%`로 시작하는 `LIKE`는 인덱스로 범위를 좁히지 못한다.
- 이미 `(user_id, plan_date)`가 있으면 `(user_id)` 단일 인덱스는 같은 일을 하므로 따로 만들 필요가 없다.

## summary-beginner

책 맨 뒤의 찾아보기처럼 값을 미리 가나다순으로 정리해 두고, 원하는 줄을 빨리 찾게 해 주는 목록이에요. 여러 칸을 묶은 찾아보기는 첫 칸부터 차례로 찾을 때만 도움이 돼요.

## summary-junior

`(user_id, status, plan_date)` 인덱스는 `user_id = ?`, `user_id = ? AND status = ?`, 거기에 `plan_date` 범위나 `ORDER BY plan_date`를 더한 쿼리에 쓰인다. `status`나 `plan_date`만 거르는 쿼리에는 이 인덱스로 구간을 좁히지 못한다.

## summary-senior

복합 인덱스는 정렬 순서 하나를 사서 자주 오는 쿼리의 등호·범위·정렬을 한꺼번에 처리하는 결정이다. 그 순서에 맞지 않는 쿼리는 돕지 못하고 쓰기마다 갱신 비용을 내므로, 컬럼 순서는 어떤 쿼리가 자주 오는지에 대한 판단이다.

## body-beginner

도서관 책장을 떠올려 보세요. 책이 먼저 "분야"별로, 같은 분야 안에서는 "저자 이름"순으로 꽂혀 있어요. "소설 분야의 김 작가 책"은 금방 찾을 수 있어요. 소설 칸으로 가서 ㄱ 자리를 보면 되니까요. 그런데 분야와 상관없이 "김 작가 책 전부"를 찾으려면 분야 칸마다 다 들러야 해요.

복합 인덱스가 이 책장 배치와 같아요. `(사용자, 상태, 날짜)` 순서로 만든 인덱스는 "이 사용자의, 아직 안 한, 오늘까지의 복습"을 찾을 때 빨라요. 하지만 사용자를 빼고 "날짜가 오늘인 복습 전부"를 찾을 때는 이 순서가 도움이 안 돼요.

## 용어
- **인덱스**: 컬럼 값을 정렬해 두고 그 값이 있는 행을 바로 찾아가게 해 주는 목록이에요.
- **복합 인덱스**: 컬럼 여러 개를 정해진 순서로 묶어 만든 인덱스예요.
- **왼쪽부터 이어진 조건**: 인덱스의 첫 컬럼부터 빠짐없이 이어서 쓴 조건이에요. `(A, B, C)`라면 `A`, `A와 B`, `A와 B와 C`예요.
- **범위 조건**: `>=`, `<`, `BETWEEN`처럼 값 하나가 아니라 구간을 고르는 조건이에요.

왜이코드의 "오늘의 복습" 화면이나 "내 퀴즈 기록" 목록처럼 사용자별로 걸러 보여 주는 화면이 이런 인덱스 덕분에 빨라져요.

## body-junior

## 만나는 상황
매퍼의 목록 쿼리가 대표적이다. "오늘의 복습"이라면 `WHERE user_id = #{userId} AND status = 'TODO' AND plan_date <= #{today} ORDER BY plan_date`가 된다. 마이그레이션에 `CREATE INDEX`가 새로 들어오면 그 인덱스가 실제로 이런 쿼리 모양과 맞는지 확인한다.

## 컬럼 순서 정하기
1. 언제나 등호로 들어오는 컬럼을 앞에 둔다. 위 쿼리에서는 `user_id`, `status`다.
2. 범위로 거르거나 정렬하는 컬럼을 그 뒤에 둔다. 위 쿼리에서는 `plan_date`다.
3. 같은 쿼리에 `EXPLAIN`을 붙여 `key`에 새 인덱스가 나오고 `Extra`에 `Using filesort`가 없는지 본다.

등호 컬럼이 먼저 와야 하는 이유는, 앞 컬럼이 값 하나로 정해져야 뒤 컬럼 값이 정렬된 채로 한 구간에 모이기 때문이다. 범위 컬럼을 앞에 두면 그 뒤 컬럼은 구간 안에서 흩어져 있어 더 좁히지 못한다.

## 인덱스가 쓰이지 않는 모양
- `<if>`로 첫 컬럼 조건이 빠지는 동적 SQL 조합.
- 서로 다른 컬럼을 `OR`로 묶은 조건(`user_id = ? OR status = ?`).
- 컬럼 쪽에 함수나 계산을 씌운 조건. `DATE(done_at) = ?` 대신 `done_at >= ? AND done_at < ?`로 풀어 쓴다.
- 문자열 컬럼을 숫자와 비교하는 것처럼 타입이 어긋나 컬럼 값을 변환해야 하는 조건.

## body-senior

인덱스 설계는 쓰기 비용을 내고 특정 읽기 경로를 사는 거래다. 테이블 하나에 인덱스가 늘수록 `INSERT` 한 번이 고쳐야 할 정렬 목록도 늘고, 버퍼 풀 메모리를 나눠 쓴다. 그래서 "어떤 쿼리가 얼마나 자주 오는가"가 먼저 정해져야 순서를 고를 수 있다.

## 다른 선택지와 고르는 기준
- 컬럼마다 단일 인덱스: 조건 조합이 자주 바뀌는 검색 화면에서는 유연하다. 늘 함께 오는 조건이라면 복합 인덱스 하나가 읽는 행이 적다.
- 커버링 인덱스: `SELECT`하는 컬럼까지 인덱스에 넣으면 테이블 본문을 다시 읽지 않는다. 인덱스가 넓어지는 만큼 쓰기 비용이 커지므로 호출이 아주 잦은 쿼리에만 고려한다.
- 건너뛰기 스캔(skip scan): MySQL 8은 첫 컬럼의 값 종류가 적으면 첫 컬럼 조건 없이도 복합 인덱스를 쓰는 경우가 있다. 다만 쓸 수 있는 쿼리 조건이 좁아 설계 근거로 삼지 않는 편이 좋다.
- 보이지 않는 인덱스(`ALTER TABLE ... ALTER INDEX ... INVISIBLE`): 인덱스를 지우기 전에 옵티마이저에게서만 숨겨 보고, 문제가 생기면 바로 되돌릴 수 있다.

## 실제로 생길 위험
- 쿼리는 바뀌었는데 인덱스는 예전 마이그레이션 그대로인 경우, 결과는 맞아서 테스트가 통과하고 데이터가 쌓인 뒤에야 느려진다.
- 행이 몇 개뿐인 개발 DB에서는 옵티마이저가 인덱스 대신 전체 스캔을 고르기도 해, 인덱스가 맞는지 판단할 수 없다.
- 쓰이지 않는 인덱스가 쌓이면 읽기 이득 없이 쓰기만 느려진다. 지우기 전 확인에 보이지 않는 인덱스를 쓸 수 있다.

## diagram
flowchart TD
  Q[WHERE email = 값] --> R[루트 노드]
  R -->|범위 비교| M[중간 노드]
  M -->|범위 비교| L[리프 노드]
  L -->|행 위치| T[(테이블 행)]
  Q -.->|인덱스 없으면| S[테이블 전체 훑기]

## practice
- 자주 조회하는 WHERE·JOIN·ORDER BY 컬럼에 인덱스를 만들고, 만든 뒤 EXPLAIN으로 실제로 쓰이는지 확인한다.
- 복합 인덱스는 같음 조건 컬럼을 앞에, 범위 조건 컬럼을 뒤에 둔다.
- 인덱스는 쓰기를 느리게 하므로 쓰지 않는 인덱스는 리뷰에서 정리한다.
- 컬럼에 함수를 씌우거나 앞부분 와일드카드로 찾으면 인덱스가 안 타니 쿼리를 고친다.

## interview
- **Q. 인덱스는 왜 빠른가요?**
  - 책 색인처럼 정렬된 트리에서 값을 찾아가서 전체를 읽지 않고 필요한 행만 간다.
- **Q. 인덱스를 많이 만들면 안 되는 이유는요?**
  - 삽입·수정·삭제 때 인덱스도 함께 고쳐야 해서 쓰기가 느려지고 저장 공간도 쓴다.
- **Q. 복합 인덱스에서 컬럼 순서가 왜 중요하죠?**
  - 왼쪽 컬럼부터 정렬되어 있어서, 앞 컬럼 조건 없이는 뒤 컬럼만으로 효율적으로 찾기 어렵다.

## example

```sql
CREATE TABLE review_plans (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT NOT NULL,
  concept_id BIGINT NOT NULL,
  status     VARCHAR(10) NOT NULL,
  plan_date  DATE NOT NULL,
  done_at    DATETIME NULL,
  KEY idx_review_plans_user_status_date (user_id, status, plan_date)
);

INSERT INTO review_plans (user_id, concept_id, status, plan_date, done_at) VALUES
  (1, 10, 'TODO', '2026-12-05', NULL),
  (1, 11, 'TODO', '2026-12-08', NULL),
  (1, 12, 'DONE', '2026-12-04', '2026-12-04 22:10:00'),
  (2, 10, 'TODO', '2026-12-06', NULL),
  (3, 13, 'DONE', '2026-12-06', '2026-12-06 08:00:00');

-- 왼쪽부터 이어진 조건: 인덱스로 구간을 찾고 plan_date 순서도 그대로 쓴다
SELECT concept_id, plan_date FROM review_plans
WHERE user_id = 1 AND status = 'TODO' AND plan_date <= '2026-12-07'
ORDER BY plan_date;

-- 첫 컬럼만 써도 인덱스를 쓸 수 있다
SELECT concept_id, status FROM review_plans WHERE user_id = 1;

-- 중간 컬럼(status)이 빠지면 user_id까지만 인덱스로 좁힌다
SELECT concept_id FROM review_plans WHERE user_id = 1 AND plan_date = '2026-12-08';

-- 첫 컬럼이 빠지면 이 인덱스로 구간을 찾지 못한다
SELECT user_id, concept_id FROM review_plans WHERE plan_date = '2026-12-06';

-- 함수를 씌운 조건 대신 범위로 풀어 쓴다
SELECT id FROM review_plans WHERE user_id = 1 AND status = 'DONE'
  AND plan_date >= '2026-12-01' AND plan_date < '2027-01-01';

-- 실행 계획의 key·key_len·Extra로 비교한다 (행이 적으면 전체 스캔을 고르기도 한다)
EXPLAIN SELECT concept_id FROM review_plans
WHERE user_id = 1 AND status = 'TODO' AND plan_date <= '2026-12-07' ORDER BY plan_date;
EXPLAIN SELECT user_id, concept_id FROM review_plans WHERE plan_date = '2026-12-06';

-- 지우기 전에 옵티마이저에게서만 숨겨 보고 되돌린다
ALTER TABLE review_plans ALTER INDEX idx_review_plans_user_status_date INVISIBLE;
ALTER TABLE review_plans ALTER INDEX idx_review_plans_user_status_date VISIBLE;
```

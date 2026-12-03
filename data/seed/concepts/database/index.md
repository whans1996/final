---
name: 인덱스와 복합 인덱스
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/multiple-column-indexes.html
ncs: 2001020405_19v4, 2001020408_19v4
---

## summary

인덱스는 컬럼 값을 정렬해 두고 조건에 맞는 행으로 바로 찾아가게 해 주는 구조다. 여러 컬럼을 묶은 복합 인덱스는 앞쪽 컬럼부터 조건이 있어야 쓰이므로, 자주 보내는 쿼리의 WHERE·ORDER BY 모양에 맞춰 컬럼 순서를 정한다.

## body

## 핵심
- 웹 서비스에서 인덱스가 필요한 곳은 주로 목록·검색 쿼리다. `WHERE user_id = ? ORDER BY created_at DESC`처럼 같은 모양으로 자주 불리는 쿼리에 맞춰 만든다.
- 복합 인덱스 `(a, b, c)`는 `a`, `a·b`, `a·b·c`처럼 첫 컬럼부터 빠짐없이 이어진 조건에 쓰인다. 이것을 왼쪽 접두사 규칙이라고 한다.
- 앞 컬럼을 등호로 고정하면 다음 컬럼에 범위 조건을 주거나 그 컬럼으로 정렬할 때도 인덱스를 활용할 수 있다.
- 인덱스는 읽기를 빠르게 하는 대신, 행을 넣고 고치고 지울 때마다 함께 갱신해야 한다.

## 주의
- 첫 컬럼 조건 없이 뒤 컬럼만 거르면 그 복합 인덱스로 원하는 구간을 바로 찾아가지 못한다.
- 컬럼에 함수를 씌운 조건(`DATE(created_at) = ?`)은 인덱스를 쓰지 못할 수 있으니 `EXPLAIN`으로 확인한다. `%`로 시작하는 `LIKE`는 인덱스로 범위를 좁히지 못한다.
- 조건 컬럼마다 단일 인덱스를 따로 만들었다면, 늘 함께 거르는 컬럼은 복합 인덱스 하나로 묶을 수 있는지 먼저 본다.

## summary-beginner

책 맨 뒤의 찾아보기처럼, 값을 미리 정렬해 둬서 원하는 줄을 빨리 찾게 해 주는 목록이에요. 여러 칸을 묶은 찾아보기는 첫 칸부터 순서대로 찾을 때만 도움이 돼요.

## summary-junior

`CREATE INDEX idx_orders_user_created ON orders (user_id, created_at)`는 `user_id` 조건, `user_id`와 `created_at` 범위 조건, `user_id`로 거른 뒤 `created_at`으로 정렬하는 쿼리에 쓰인다. `created_at`만 거르는 쿼리에는 도움이 안 된다.

## summary-senior

복합 인덱스는 정렬 순서 하나로 등호 조건·범위 조건·정렬을 함께 받아 내는 대신, 그 순서에 맞지 않는 쿼리는 돕지 못하고 쓰기마다 유지 비용을 낸다. 컬럼 순서는 서비스가 어떤 쿼리를 자주 보낼지에 대한 판단이다.

## body-beginner

전화번호부를 떠올려 보세요. 성으로 먼저 정렬하고, 성이 같으면 이름으로 정렬돼 있어요. "김" 씨를 찾거나 "김민수"를 찾기는 쉬워요. 하지만 이름이 "민수"인 사람을 성과 상관없이 찾으려면 처음부터 끝까지 넘겨 봐야 해요.

복합 인덱스가 바로 이 전화번호부예요. `(성, 이름)` 순서로 만든 인덱스는 성으로 찾거나 성과 이름으로 찾을 때 빨라요. 이름만으로 찾을 때는 도움이 안 돼요. 그래서 인덱스를 만들 때 어떤 컬럼을 앞에 둘지가 중요해요.

## 용어
- **인덱스**: 컬럼 값을 정렬해 두고 그 값이 있는 행을 바로 찾아가게 해 주는 구조예요.
- **복합 인덱스**: 컬럼 여러 개를 순서대로 묶어 만든 인덱스예요.
- **왼쪽 접두사**: 인덱스 컬럼을 첫 번째부터 빠짐없이 이어서 쓴 부분이에요. `(A, B, C)`라면 `A`, `A B`, `A B C`예요.

목록 화면이 느려졌을 때, 또는 AI가 마이그레이션 파일에 `CREATE INDEX`를 넣었을 때 이 개념을 보게 돼요.

## body-junior

## 만나는 상황
MyBatis 매퍼의 목록 쿼리가 대표적이다. "내 주문 목록"이라면 `WHERE user_id = #{userId} AND status = #{status} ORDER BY created_at DESC LIMIT 20` 같은 모양이 된다. 화면이 느리다는 말에 AI가 Flyway 마이그레이션 파일에 `CREATE INDEX`를 넣어 줄 때, 그 인덱스가 정말 이 쿼리에 맞는지 판단해야 한다.

## 컬럼 순서를 고르는 기준
1. 늘 등호(`=`)로 들어오는 컬럼을 앞에 둔다. 위 쿼리라면 `user_id`, `status`다.
2. 범위 조건(`>=`, `BETWEEN`)이나 `ORDER BY`에 쓰는 컬럼을 그 뒤에 둔다. `(user_id, status, created_at)`이면 거르기와 정렬을 인덱스 하나로 처리할 수 있다.
3. 만든 뒤 같은 쿼리에 `EXPLAIN`을 붙여 `key`에 그 인덱스가 나오는지 본다.

이 순서인 이유는 인덱스가 첫 컬럼 값으로 먼저 정렬되고, 그 값이 같은 행끼리 다음 컬럼으로 정렬되기 때문이다. 앞 컬럼이 하나의 값으로 정해져야 뒤 컬럼 값이 한 구간에 모여 있다.

## 주의
- `<if>`로 조건이 붙었다 빠졌다 하는 동적 SQL은 실제로 만들어지는 WHERE 모양이 여러 가지다. 첫 컬럼 조건이 빠지는 경우에는 이 인덱스가 돕지 못한다.
- 서로 다른 컬럼을 `OR`로 묶은 조건(`user_id = ? OR status = ?`)도 이 복합 인덱스를 그대로 쓰지 못한다.
- `(user_id, created_at)`가 이미 있는데 `(user_id)` 단일 인덱스를 또 만들면 쓰기 비용만 늘어난다.

## body-senior

복합 인덱스는 "자주 오는 쿼리 몇 개를 위해 정렬 순서 하나를 산다"는 결정이다. 얻는 것은 거르기와 정렬을 인덱스 안에서 끝내는 속도이고, 내는 것은 쓰기마다 드는 갱신 비용과 저장 공간, 그리고 그 순서에 맞지 않는 쿼리는 돕지 못한다는 제약이다.

## 다른 선택지와 고르는 기준
- 컬럼마다 단일 인덱스: 조건 조합이 자주 바뀌는 검색 화면에서는 유연하다. 다만 늘 함께 거르는 조건이라면 복합 인덱스 쪽이 읽는 행이 적다.
- 커버링 인덱스: `SELECT`하는 컬럼까지 인덱스에 넣으면 테이블을 다시 읽지 않는다(`EXPLAIN`의 `Extra`에 `Using index`). 인덱스가 넓어져 쓰기 비용이 커지므로 호출이 아주 잦은 쿼리에만 고려한다.
- 인덱스를 늘리기 전에 쿼리를 바꾸는 길도 있다. 함수를 씌운 조건을 범위 조건으로 풀어 쓰는 식이다.

## 실제로 생길 위험
- 쿼리는 바뀌었는데 인덱스는 예전 마이그레이션 그대로인 경우다. 결과는 맞으니 테스트는 통과하고, 데이터가 쌓인 뒤 느려져서야 알게 된다.
- 행이 몇 개 없는 개발 DB에서는 인덱스 유무의 차이가 드러나지 않고, 옵티마이저가 인덱스를 고르지 않기도 한다. 실행 계획은 데이터 양을 갖춘 환경에서 확인한다.
- 쓰이지 않는 인덱스가 쌓이면 읽기 이득 없이 쓰기만 느려진다.

## example

```sql
CREATE TABLE member (
  id         INT NOT NULL,
  last_name  CHAR(30) NOT NULL,
  first_name CHAR(30) NOT NULL,
  joined_on  DATE NOT NULL,
  PRIMARY KEY (id),
  INDEX idx_name (last_name, first_name)
);

INSERT INTO member VALUES
  (1, 'Kim', 'Minsu', '2026-11-01'),
  (2, 'Kim', 'Jiwoo', '2026-11-05'),
  (3, 'Lee', 'Minsu', '2026-11-10'),
  (4, 'Park', 'Hana', '2026-11-20');

-- 왼쪽 접두사: idx_name을 쓸 수 있다
SELECT id, joined_on FROM member WHERE last_name = 'Kim';
SELECT id, joined_on FROM member WHERE last_name = 'Kim' AND first_name = 'Minsu';
SELECT id, joined_on FROM member WHERE last_name = 'Kim' AND first_name >= 'J' AND first_name < 'K';

-- 왼쪽 컬럼을 건너뜀: idx_name을 검색에 쓰지 못한다
SELECT id, joined_on FROM member WHERE first_name = 'Minsu';

-- OR로 두 컬럼을 묶음: 역시 idx_name 검색에 쓰이지 않는다
SELECT id, joined_on FROM member WHERE last_name = 'Kim' OR first_name = 'Minsu';

-- possible_keys·key 컬럼에 idx_name이 나오는지 비교한다
EXPLAIN SELECT id, joined_on FROM member WHERE last_name = 'Kim' AND first_name = 'Minsu';
EXPLAIN SELECT id, joined_on FROM member WHERE first_name = 'Minsu';
```

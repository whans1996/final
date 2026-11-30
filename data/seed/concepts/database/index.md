---
name: 인덱스와 복합 인덱스
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/multiple-column-indexes.html
---

## summary

인덱스는 컬럼 값으로 행을 빨리 찾게 해 주는 정렬된 구조다. 여러 컬럼을 묶은 복합 인덱스는 왼쪽 컬럼부터 차례로 조건을 줄 때만 검색에 쓰이므로 컬럼 순서가 중요하다.

## body

## 핵심
- 복합 인덱스는 컬럼 값들을 이어 붙인 값으로 정렬된 배열처럼 생각할 수 있다. 최대 16개 컬럼까지 묶을 수 있다.
- `(col1, col2, col3)` 인덱스는 `col1`, `col1·col2`, `col1·col2·col3` 조건 검색에 쓰인다. 이것을 왼쪽 접두사(leftmost prefix)라고 한다.
- 왼쪽 컬럼에 값을 주고 다음 컬럼에 범위 조건(`>=`, `<`)을 주는 검색에도 쓰인다.
- 컬럼 순서를 잘 정하면 복합 인덱스 하나로 여러 종류의 쿼리를 빠르게 할 수 있다.

## 주의
- `(col1, col2)` 인덱스가 있어도 `WHERE col2 = ?`만 주면 왼쪽 컬럼을 건너뛰어 인덱스를 검색에 쓰지 못한다. AI가 인덱스를 만들 때 실제 쿼리의 조건 순서와 맞는지 본다.
- `WHERE col1 = ? OR col2 = ?`처럼 두 컬럼을 `OR`로 묶은 조건에도 이 복합 인덱스는 쓰이지 않는다.
- 단일 컬럼 인덱스를 `col1`, `col2`에 따로 만들면 옵티마이저는 Index Merge를 시도하거나 더 많이 걸러 내는 하나를 고른다. 두 컬럼을 늘 함께 거른다면 복합 인덱스 하나가 낫다.

## summary-beginner

책 맨 뒤의 찾아보기처럼, 값을 미리 정렬해 둬서 원하는 줄을 빨리 찾게 해 주는 목록이에요. 여러 칸을 묶은 찾아보기는 첫 칸부터 순서대로 찾을 때만 도움이 돼요.

## summary-junior

`INDEX idx (last_name, first_name)`처럼 만든 복합 인덱스는 `last_name` 조건, 또는 `last_name`과 `first_name` 조건이 함께 있을 때 검색에 쓰인다. `first_name`만으로는 쓰이지 않는다.

## summary-senior

복합 인덱스는 컬럼을 이어 붙인 정렬 순서 하나로 여러 쿼리를 받아 내는 대신, 그 순서가 곧 지원할 수 있는 조건의 모양을 정해 버린다. 컬럼 순서 선택이 쿼리 패턴에 대한 약속이 된다.

## body-beginner

전화번호부를 떠올려 보세요. 성으로 먼저 정렬하고, 성이 같으면 이름으로 정렬돼 있어요. "김" 씨를 찾거나 "김민수"를 찾기는 쉬워요. 하지만 이름이 "민수"인 사람을 성과 상관없이 찾으려면 처음부터 끝까지 넘겨 봐야 해요.

복합 인덱스가 바로 이 전화번호부예요. `(성, 이름)` 순서로 만든 인덱스는 성으로 찾거나 성과 이름으로 찾을 때 빨라요. 이름만으로 찾을 때는 도움이 안 돼요. 그래서 인덱스를 만들 때 어떤 컬럼을 앞에 둘지가 중요해요.

## 용어
- **인덱스**: 컬럼 값을 정렬해 두고 그 값이 있는 행을 바로 찾아가게 해 주는 구조예요.
- **복합 인덱스**: 컬럼 여러 개를 순서대로 묶어 만든 인덱스예요.
- **왼쪽 접두사**: 인덱스 컬럼을 첫 번째부터 빠짐없이 이어서 쓴 부분이에요. `(A, B, C)`라면 `A`, `A B`, `A B C`예요.

목록 화면이 느려졌을 때, 또는 AI가 마이그레이션 파일에 `CREATE INDEX`를 넣었을 때 이 개념을 보게 돼요.

## body-junior

## 핵심
- 만들기: `CREATE TABLE ... INDEX name (last_name, first_name)` 또는 `CREATE INDEX idx ON t (col1, col2)`.
- 쓰이는 조건 (`(last_name, first_name)` 기준):
  - `WHERE last_name = 'Jones'`
  - `WHERE last_name = 'Jones' AND first_name = 'John'`
  - `WHERE last_name = 'Jones' AND (first_name = 'John' OR first_name = 'Jon')`
  - `WHERE last_name = 'Jones' AND first_name >= 'M' AND first_name < 'N'`
- 쓰이지 않는 조건: `WHERE first_name = 'John'`, `WHERE last_name = 'Jones' OR first_name = 'John'`.

## 순서
1. 자주 쓰는 쿼리의 `WHERE` 조건을 모은다.
2. 늘 등호로 주는 컬럼을 앞에, 범위로 주는 컬럼을 뒤에 둔다.
3. 만든 뒤 `EXPLAIN`으로 `key` 컬럼에 그 인덱스가 잡히는지 확인한다.

왼쪽부터 순서대로 정렬된 구조이기 때문에, 앞 컬럼 값이 정해져야 뒤 컬럼 값이 모여 있는 구간을 찾을 수 있다. 그래서 컬럼 순서가 검색 가능 여부를 정한다.

## 주의
- "조건에 쓰는 컬럼마다 단일 인덱스"는 AI가 흔히 내놓는 답이다. 같이 거르는 컬럼은 복합 인덱스 하나로 묶을지 먼저 검토한다.
- 기존 복합 인덱스의 왼쪽 컬럼과 똑같은 단일 인덱스를 또 만드는 경우가 있다. 그 조건은 이미 복합 인덱스가 받아 준다.
- 컬럼을 많이 묶은 넓은 인덱스 대신, 다른 컬럼 값으로 만든 짧은 해시 컬럼에 인덱스를 거는 방법도 있다.

## body-senior

복합 인덱스의 설계 의도는 "정렬 순서 하나로 여러 질의를 처리한다"다. 컬럼 값을 이어 붙인 값으로 정렬되므로, 앞 컬럼이 고정된 구간 안에서만 뒤 컬럼이 정렬되어 있다. 이 구조가 왼쪽 접두사 규칙을 만든다. 얻는 것은 인덱스 수를 줄이면서 여러 조건 조합을 받는 효율이고, 포기하는 것은 앞 컬럼을 건너뛴 조건에 대한 지원이다.

대안은 두 가지다. 첫째, 단일 컬럼 인덱스 여러 개를 두고 옵티마이저의 Index Merge에 맡긴다. 조건 조합이 다양해 순서를 하나로 정할 수 없을 때 고려하지만, 같이 거르는 조건이 정해져 있다면 복합 인덱스가 행을 바로 가져온다. 둘째, 여러 컬럼으로 만든 해시 컬럼에 인덱스를 건다. 짧고 충분히 고유하면 넓은 복합 인덱스보다 빠를 수 있다. 다만 값을 해시로 바꾸므로 범위 조건에는 맞지 않고, 조회할 때는 원래 컬럼 조건도 함께 적어 둔다.

실제 위험은 쿼리가 바뀌어도 인덱스가 그대로인 경우다. 조건 순서가 바뀌거나 `OR`로 바뀌면 인덱스가 조용히 쓰이지 않게 되고, 결과는 맞으니 느려진 뒤에야 알게 된다. 인덱스를 추가하거나 쿼리를 바꾼 PR에는 실행 계획을 함께 확인한다.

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

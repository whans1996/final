---
name: EXPLAIN 실행 계획
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/explain-output.html
ncs: 2001020414_19v4, 2001020408_19v4
---

## summary

EXPLAIN은 쿼리를 실행하기 전에 MySQL이 어떤 테이블을 어떤 인덱스로 어떻게 읽을지 보여 준다. 느린 쿼리에서 전체 스캔이나 추가 정렬이 일어나는지 확인할 때 쓴다.

## body

## 핵심
- 쿼리 앞에 `EXPLAIN`을 붙이면 결과 대신 실행 계획이 나온다. 쿼리에 나오는 테이블마다 한 행이다.
- 먼저 볼 열은 `key`(실제로 고른 인덱스), `type`(읽는 방식), `rows`(읽을 것으로 예상한 행 수)다.
- `key`가 `NULL`이고 `type`이 `ALL`이면 인덱스 없이 테이블 전체를 읽는다.
- `Extra`는 추가 작업을 알려 준다. `Using filesort`는 인덱스 순서를 쓰지 못해 따로 정렬한다는 신호다.

## 주의
- 행이 몇 개 없는 개발 DB에서 본 계획은 운영 데이터에서 달라질 수 있다. 옵티마이저는 데이터 양과 통계를 보고 계획을 고른다.
- `rows`는 추정치다. 실제 결과 행 수와 차이가 날 수 있다.
- `possible_keys`에 인덱스가 보여도 `key`가 비어 있으면 그 인덱스는 후보였을 뿐 쓰이지 않았다.

## summary-beginner

내비게이션이 출발 전에 "이 길로 갈게요"라고 경로를 보여 주듯, DB가 쿼리를 어떤 순서와 방법으로 처리할지 미리 보여 주는 명령이에요.

## summary-junior

MyBatis 매퍼의 SQL에서 `#{}` 자리를 실제 값으로 바꾸고 앞에 `EXPLAIN`을 붙여 실행하면 테이블마다 `key`·`type`·`rows`·`Extra`가 나온다. `key`로 인덱스 사용 여부를, `Extra`로 따로 정렬하는지를 본다.

## summary-senior

`EXPLAIN`은 실행 없이 옵티마이저의 계획과 추정치를 보여 주므로 싸고 안전하지만, 그 숫자는 통계에 기댄 예측이라 실제 비용과 어긋날 수 있다는 한계를 안고 읽어야 한다.

## body-beginner

내비게이션에 목적지를 넣으면 출발하기 전에 "고속도로로 가요, 20분 걸려요" 하고 경로를 보여 주지요. `EXPLAIN`도 같아요. 쿼리를 실제로 돌리기 전에 DB가 어떤 표를 어떤 방법으로 읽을지 계획을 보여 줘요.

계획에서 가장 먼저 볼 것은 "찾아보기(인덱스)를 쓰는지, 표를 처음부터 끝까지 다 넘기는지"예요. 다 넘기는 방법은 표가 작을 때는 괜찮지만, 행이 많아지면 느려져요.

## 용어
- **실행 계획**: DB가 쿼리를 처리하려고 세운 작업 순서예요.
- **옵티마이저**: 여러 방법 중 가장 빠를 것 같은 계획을 고르는 DB 안의 부품이에요.
- **전체 스캔**: 인덱스 없이 표의 모든 행을 하나씩 읽는 방법이에요. `EXPLAIN`에서는 `type`이 `ALL`로 보여요.
- **인덱스**: 값을 정렬해 둔 찾아보기 목록이에요.

목록 화면이 느려졌을 때, 또는 AI가 "인덱스를 추가하면 빨라진다"고 제안했을 때 정말 그 인덱스가 쓰이는지 확인하려고 `EXPLAIN`을 써요.

## body-junior

## 만나는 상황
목록 API가 느리다는 이야기가 나오거나, AI가 "인덱스를 추가하면 빨라진다"며 마이그레이션을 내놓을 때 쓴다. 매퍼 XML의 SQL을 복사해 `#{authorId}` 같은 자리를 실제 값으로 바꾸고, MySQL 클라이언트에서 앞에 `EXPLAIN`을 붙여 실행한다.

## 읽는 순서
1. `key`: 실제로 고른 인덱스다. 의도한 인덱스인지부터 확인해야 나머지 숫자를 해석할 수 있다.
2. `type`: 읽는 방식이다. 기본 키 등호로 한 행을 집으면 `const`, 인덱스로 같은 값을 가진 행들을 찾으면 `ref`, 인덱스로 구간을 훑으면 `range`, 테이블 전체를 읽으면 `ALL`이다.
3. `rows`: 읽을 것으로 예상한 행 수다. 돌려줄 행보다 훨씬 크면 많이 읽고 버린다는 뜻이다.
4. `Extra`: `Using filesort`(따로 정렬), `Using temporary`(임시 테이블), `Using index`(인덱스만 읽고 끝냄)를 찾는다.

## 고치는 기준
- `ALL`에 `rows`가 크다면 `WHERE` 컬럼에 맞는 인덱스를 검토한다.
- 인덱스로 거르는데 `Using filesort`가 붙는다면 정렬 컬럼을 복합 인덱스 뒤쪽에 넣을 수 있는지 본다. 예제의 `(author_id, created_at)`가 그 모양이다.
- 고친 뒤 같은 쿼리로 다시 `EXPLAIN`을 실행해 전후를 비교한다.

## 주의
- `<if>`가 들어간 동적 SQL은 조건 조합마다 계획이 다를 수 있다. 자주 쓰이는 조합과 조건이 가장 적은 조합을 함께 본다.

## body-senior

`EXPLAIN`은 쿼리를 실행하지 않고 옵티마이저가 고른 계획만 보여 준다. 그래서 가볍게 쓸 수 있지만 `rows`·`filtered`는 통계에 기댄 예측이고, 실제 비용과 어긋날 수 있다. "무엇을 하려는가"는 보여 줘도 "얼마나 걸렸는가"는 보여 주지 않는 도구다.

## 다른 선택지
- `EXPLAIN ANALYZE`는 쿼리를 실제로 실행해 단계별 실제 행 수와 시간을 함께 보여 준다. 추정과 실제의 차이를 볼 수 있지만, 무거운 쿼리라면 그만큼 시간이 들고 DB에 부담을 준다.
- `FORMAT=JSON`·`FORMAT=TREE`는 기본 표 형식에 없는 세부와 단계 구조를 보여 준다.
- 어떤 쿼리를 볼지는 느린 쿼리 로그(slow query log)로 먼저 골라내는 편이 효율적이다.

## 실제로 생길 위험
- 개발 DB에서 확인한 계획을 믿고 넘어갔다가, 데이터가 쌓인 운영에서 다른 계획이 나올 수 있다.
- 계획이 마음에 들지 않는다고 `FORCE INDEX`나 `STRAIGHT_JOIN`으로 고정하면 당장은 빨라져도, 데이터 분포가 바뀌었을 때 옵티마이저가 더 나은 계획으로 옮겨 가지 못한다.
- `Using filesort`·`Using temporary`가 보인다고 곧 문제는 아니다. 결과가 작으면 비용도 작고, 결과가 커질수록 비용이 늘어나는 지점을 알려 주는 신호로 읽는다.

## example

```sql
CREATE TABLE post (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  author_id  INT NOT NULL,
  title      VARCHAR(100) NOT NULL,
  view_count INT NOT NULL,
  created_at DATETIME NOT NULL,
  INDEX idx_author_created (author_id, created_at)
);

INSERT INTO post (author_id, title, view_count, created_at) VALUES
  (1, '첫 글', 10, '2026-11-01 09:00:00'),
  (1, '둘째 글', 3, '2026-11-02 09:00:00'),
  (2, '질문', 7, '2026-11-03 09:00:00'),
  (3, '후기', 25, '2026-11-04 09:00:00');

-- 기본 키로 한 행: type = const
EXPLAIN SELECT * FROM post WHERE id = 2;

-- 복합 인덱스의 왼쪽 컬럼으로 검색: possible_keys·key에 idx_author_created가 나온다
EXPLAIN SELECT id, title FROM post WHERE author_id = 1 ORDER BY created_at DESC;

-- 인덱스 없는 컬럼 조건 + 정렬: key = NULL, Extra에 Using filesort가 보일 수 있다
EXPLAIN SELECT id, title FROM post WHERE view_count > 5 ORDER BY view_count DESC;

-- 세부 정보는 JSON 형식으로
EXPLAIN FORMAT=JSON SELECT id, title FROM post WHERE author_id = 1;
```

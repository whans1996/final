---
name: EXPLAIN 실행 계획
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/explain-output.html
---

## summary

EXPLAIN은 쿼리를 실행하기 전에 MySQL이 어떤 테이블을 어떤 인덱스로 어떻게 읽을지 보여 준다. 느린 쿼리에서 전체 스캔이나 추가 정렬이 일어나는지 확인할 때 쓴다.

## body

## 핵심
- `EXPLAIN SELECT ...`의 결과는 쿼리에 쓰인 테이블마다 한 행이다.
- `type`은 접근 방식이다. 좋은 쪽부터 `system`, `const`, `eq_ref`, `ref`, ..., `range`, `index`, `ALL` 순이다.
- `possible_keys`는 고를 수 있었던 인덱스, `key`는 실제로 고른 인덱스다. `key`가 `NULL`이면 인덱스를 쓰지 않았다.
- `rows`는 읽어야 한다고 추정한 행 수다. InnoDB에서는 정확한 값이 아니라 추정치다.
- `Extra`의 `Using filesort`(정렬용 추가 단계)와 `Using temporary`(임시 테이블)는 눈여겨볼 신호다.

## 주의
- `type`이 `ALL`이면 전체 테이블 스캔이다. 조인에서 첫 테이블이 아닌데 `ALL`이면 보통 매우 나쁘다.
- `rows`를 실제 행 수로 믿지 않는다. 추정치이므로 실제 결과 개수와 크게 다르면 계획이 잘못 세워졌을 수 있다.
- `Using index`는 인덱스만 읽고 끝냈다는 좋은 신호이고, `Using where`는 조건으로 행을 걸렀다는 뜻일 뿐 인덱스를 썼다는 뜻이 아니다.

## summary-beginner

내비게이션이 출발 전에 "이 길로 갈게요"라고 경로를 보여 주듯, DB가 쿼리를 어떤 순서와 방법으로 처리할지 미리 보여 주는 명령이에요.

## summary-junior

`EXPLAIN`을 쿼리 앞에 붙이면 테이블마다 `type`, `possible_keys`, `key`, `rows`, `filtered`, `Extra`를 보여 준다. `key`와 `type`으로 인덱스 사용 여부를, `Extra`로 추가 정렬·임시 테이블 여부를 본다.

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

## 핵심
- `type` 값 읽기:
  - `const`: 기본 키나 고유 인덱스로 많아야 한 행을 찾는다.
  - `eq_ref`: 조인에서 앞 테이블 행마다 `PRIMARY KEY`나 `UNIQUE NOT NULL` 인덱스로 한 행을 읽는다.
  - `ref`: 고유하지 않은 인덱스나 인덱스의 왼쪽 일부로 같은 값을 가진 행들을 읽는다.
  - `range`: 인덱스로 범위 안의 행만 읽는다.
  - `index`: 인덱스 트리 전체를 훑는다. `ALL`과 비슷하지만 테이블 대신 인덱스를 읽는다.
  - `ALL`: 전체 테이블 스캔이다.
- `key_len`은 고른 인덱스에서 쓴 길이다. `NULL` 허용 컬럼은 1바이트 더 길게 나온다.
- `filtered`는 테이블 조건으로 남을 행의 추정 비율(%)이다. `rows × filtered`가 다음 테이블과 조인될 행 수의 추정이다.

## 순서
1. 느린 쿼리 앞에 `EXPLAIN`을 붙여 실행한다.
2. 테이블마다 `type`과 `key`를 본다. `ALL`이고 `key`가 `NULL`이면 인덱스가 없거나 쓰이지 않은 것이다.
3. `rows`를 본다. 조인이면 각 행의 `rows`를 곱한 값이 읽을 행 수의 대략적인 추정이다.
4. `Extra`에서 `Using filesort`·`Using temporary`를 찾는다.
5. 인덱스나 쿼리를 고친 뒤 다시 `EXPLAIN`으로 비교한다.

## 주의
- `possible_keys`에 인덱스가 있어도 `key`가 `NULL`일 수 있다. 후보였지만 고르지 않았다는 뜻이다.
- 반대로 `key`에 `possible_keys`에 없는 인덱스가 나올 수 있다. 그 인덱스가 조회할 컬럼을 모두 담고 있을 때다.
- `GROUP BY`와 `ORDER BY`가 다른 컬럼을 쓰면 `Using temporary`가 흔히 붙는다.

## body-senior

`EXPLAIN`은 실행하지 않고 옵티마이저의 선택만 드러낸다. 운영 데이터에 부담 없이 볼 수 있다는 장점이 있지만, `rows`와 `filtered`는 통계에 기댄 추정이다. 특히 InnoDB의 `rows`는 정확하지 않을 수 있으므로, 계획을 판단할 때 실제 결과 행 수와 견줘 본다.

조인 쿼리에서는 각 행의 `rows`를 곱해 읽을 행 수를 어림한다. 이 추정과 실제가 크게 다르면 옵티마이저가 조인 순서를 잘못 골랐을 수 있다. 이때 `STRAIGHT_JOIN`으로 테이블 순서를 바꿔 비교해 보는 방법이 있지만, 순서를 고정하는 것이므로 데이터 분포가 바뀌면 오히려 나빠질 수 있다.

출력 형식도 선택지다. 기본 표 형식은 한눈에 보기 쉽고, `FORMAT=JSON`은 `attached_condition`처럼 표에 없는 세부를 보여 준다. 트리 형태로 보는 `FORMAT=TREE`, 다른 연결에서 실행 중인 문장을 보는 `EXPLAIN FOR CONNECTION`도 있다.

`Using filesort`와 `Using temporary`는 곧 장애라는 뜻이 아니다. 작은 결과에는 문제가 없고, 결과가 커질수록 비용이 늘어나는 지점을 알려 주는 신호로 읽는다.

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

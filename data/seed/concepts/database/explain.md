---
name: EXPLAIN 실행 계획
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/explain-output.html
ncs: 2001020414_19v4, 2001020408_19v4
prereq: 인덱스와 복합 인덱스
---

## summary

EXPLAIN은 MySQL이 쿼리를 어떤 순서로, 어떤 인덱스를 써서, 몇 행쯤 읽을 계획인지 실행 전에 보여 준다. 느린 쿼리가 전체 스캔이나 별도 정렬을 하는지 확인하는 첫 도구다.

## body

## 핵심
- `SELECT`(그리고 `UPDATE`·`DELETE`·`INSERT`) 앞에 `EXPLAIN`을 붙이면 결과 행 대신 계획표가 나온다. 쿼리가 읽는 테이블마다 한 줄이다.
- 계획표에서 가장 먼저 볼 칸은 셋이다. `key`는 실제로 고른 인덱스, `type`은 테이블에 접근하는 방식, `rows`는 읽게 될 것으로 짐작한 행 수다.
- `type`은 대략 `const`(기본 키나 UNIQUE로 한 행) → `ref`(인덱스로 같은 값 찾기) → `range`(인덱스 구간) → `index`(인덱스 전체 훑기) → `ALL`(테이블 전체) 순으로 읽는 양이 많아진다.
- `Extra` 칸은 덤으로 하는 일을 알려 준다. `Using filesort`는 인덱스 순서로 해결하지 못해 따로 정렬한다는 뜻이고, `Using index`는 테이블 본문을 열지 않고 인덱스만으로 답했다는 뜻이다.

## 주의
- 계획은 데이터 양과 통계로 정해진다. 행이 몇 개뿐인 로컬 DB에서 `ALL`이 나와도 이상한 게 아니고, 운영 데이터에서는 다른 계획이 나올 수 있다.
- `rows`는 짐작한 값이라 실제 읽은 행 수와 다를 수 있다.
- `possible_keys`는 후보 목록일 뿐이다. `key`가 `NULL`이면 후보가 있어도 쓰지 않은 것이다.

## summary-beginner

지도 앱이 "출발" 버튼을 누르기 전에 어느 길로 갈지 미리 보여 주듯, DB가 쿼리를 어떤 길로 처리할지 미리 보여 주는 명령이에요. 찾아보기(인덱스)를 쓰는지가 가장 중요한 단서예요.

## summary-junior

매퍼 SQL의 `#{}`를 실제 값으로 바꾸고 앞에 `EXPLAIN`을 붙여 실행한다. `key`로 어떤 인덱스를 골랐는지, `type`으로 접근 방식을, `rows`로 읽을 양을, `Extra`의 `Using filesort`·`Using temporary`로 추가 작업을 확인한다.

## summary-senior

`EXPLAIN`은 실행하지 않고 옵티마이저의 계획과 추정치만 보여 줘 안전하고 빠르지만, 숫자가 통계에 기댄 예측이라 실제 비용과 어긋날 수 있다. 실제 시간이 필요하면 쿼리를 정말 실행하는 `EXPLAIN ANALYZE`와 구분해 쓴다.

## body-beginner

지도 앱에 목적지를 넣으면 "이 길로 가면 15분" 하고 경로부터 보여 주지요. `EXPLAIN`도 비슷해요. 쿼리를 정말 돌리기 전에 "이 표를 먼저 읽고, 이 찾아보기를 써서, 대략 이만큼 볼 거예요" 하는 계획을 보여 줘요.

계획에서 제일 먼저 볼 것은 "찾아보기를 쓰는지, 표를 처음부터 끝까지 다 넘기는지"예요. 표가 작을 때는 다 넘겨도 금방 끝나지만, 바이브노트에 분석 기록이 수십만 개 쌓이면 다 넘기는 방법은 느려져요.

## 용어
- **실행 계획**: DB가 쿼리를 처리하려고 세운 작업 순서예요.
- **옵티마이저**: 여러 방법 가운데 가장 빨라 보이는 계획을 고르는 DB 안의 판단 장치예요.
- **인덱스**: 값을 정렬해 둔 찾아보기 목록이에요. 책 뒤의 색인과 비슷해요.
- **전체 스캔**: 인덱스 없이 표의 모든 줄을 하나씩 읽는 방법이에요. 계획표의 `type` 칸에 `ALL`로 나와요.

"내 분석 목록" 화면이 느려졌을 때, 또는 인덱스를 새로 만들자는 제안을 받았을 때 정말 그 인덱스가 쓰이는지 `EXPLAIN`으로 확인해요.

## body-junior

## 준비
매퍼 XML에서 SQL을 복사하고 `#{userId}` 같은 자리를 실제 값으로 바꾼다. `<if>`가 있는 동적 SQL이면 실제로 만들어지는 조합을 하나 골라 완성된 SQL로 만든다. MySQL 클라이언트에서 앞에 `EXPLAIN`을 붙여 실행한다.

## 읽는 순서
1. `table`과 줄 순서: 조인이면 위쪽 줄 테이블을 먼저 읽고, 그 행마다 아래쪽 테이블을 찾는다.
2. `key`·`key_len`: 고른 인덱스와 그 인덱스를 몇 바이트까지 썼는지다. 복합 인덱스에서 `key_len`이 짧으면 앞쪽 컬럼만 쓴 것이다.
3. `type`·`rows`: 접근 방식과 읽을 양이다. 돌려줄 행이 20개인데 `rows`가 수만이면 많이 읽고 버리는 중이다.
4. `Extra`: `Using filesort`, `Using temporary`, `Using index`, `Using where`를 확인한다.

## 고치는 기준
- `type`이 `ALL`이고 `rows`가 크면 `WHERE`에 쓰는 컬럼으로 인덱스를 검토한다.
- 인덱스로 거른 뒤에도 `Using filesort`가 붙으면, 정렬 컬럼을 같은 복합 인덱스의 뒤쪽에 둘 수 있는지 본다. 예제의 `(user_id, created_at)`가 "사용자별 최신순" 목록에 맞춘 모양이다.
- 복합 인덱스의 첫 컬럼 없이 둘째 컬럼만 조건에 쓰면 그 인덱스로 구간을 좁히지 못한다.
- 고친 뒤 같은 SQL로 다시 `EXPLAIN`을 실행해 전후 계획표를 나란히 비교한다.

## body-senior

`EXPLAIN`은 옵티마이저가 "무엇을 하려는지"를 보여 주지 "얼마나 걸렸는지"는 보여 주지 않는다. `rows`와 `filtered`는 인덱스 통계로 짐작한 값이라, 값 분포가 한쪽으로 쏠린 컬럼에서는 실제와 크게 어긋날 수 있다.

## 다른 선택지
- `EXPLAIN ANALYZE`: 쿼리를 실제로 실행하고 단계마다 실제 행 수와 걸린 시간을 짐작치 옆에 보여 준다. 차이를 직접 볼 수 있지만 무거운 쿼리는 그만큼 DB를 쓰고, 데이터를 바꾸는 문장에는 쓰지 않는다.
- `FORMAT=TREE`·`FORMAT=JSON`: 기본 표에 없는 단계 구조와 비용 추정을 보여 준다. 조인과 서브쿼리가 섞인 쿼리는 트리 형식이 읽기 쉽다.
- 무엇을 분석할지는 느린 쿼리 로그로 먼저 골라내는 편이 효율적이다. 계획표는 원인을 좁히는 도구이지 대상을 찾는 도구가 아니다.

## 실제로 생길 위험
- 로컬 DB의 계획만 보고 배포하면, 데이터가 쌓인 운영에서 옵티마이저가 다른 계획을 고를 수 있다. 운영과 비슷한 양의 데이터로 확인하기를 권한다.
- `FORCE INDEX`로 계획을 고정하면 당장은 빨라도, 데이터 분포가 바뀐 뒤 옵티마이저가 더 나은 계획으로 옮겨 가지 못한다.
- `Using filesort`나 `Using temporary`가 곧 문제는 아니다. 정렬할 행이 적으면 비용도 작으므로, 결과 건수가 늘 때 비용이 같이 커지는 지점인지로 판단한다.

## example

```sql
CREATE TABLE analyses (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT NOT NULL,
  title      VARCHAR(100) NULL,
  status     VARCHAR(20) NOT NULL,
  is_public  BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME NOT NULL,
  KEY idx_analyses_user_created (user_id, created_at)
);

INSERT INTO analyses (user_id, title, status, is_public, created_at) VALUES
  (1, '할 일 앱', 'DONE', TRUE, '2026-12-01 10:00:00'),
  (1, '게시판', 'DONE', FALSE, '2026-12-03 14:00:00'),
  (2, '쇼핑몰', 'FAILED', FALSE, '2026-12-04 09:00:00'),
  (3, '채팅', 'EXPLAINING', TRUE, '2026-12-05 21:00:00');

-- 행이 몇 개뿐이라 운영과 계획이 다를 수 있다 (주의 참고)

-- 기본 키 등호: type = const
EXPLAIN SELECT * FROM analyses WHERE id = 3;

-- "내 분석 목록 최신순": 복합 인덱스로 거르고 그 순서대로 읽으면 filesort가 필요 없다
EXPLAIN SELECT id, title FROM analyses
WHERE user_id = 1 ORDER BY created_at DESC LIMIT 20;

-- 필요한 컬럼이 인덱스에 다 있으면 Extra에 Using index (id는 기본 키라 함께 들어 있다)
EXPLAIN SELECT id, created_at FROM analyses WHERE user_id = 1;

-- 인덱스 없는 컬럼 조건 + 정렬: key = NULL, type = ALL, Extra에 Using filesort
EXPLAIN SELECT id, title FROM analyses
WHERE status = 'DONE' ORDER BY created_at DESC;

-- 단계 구조는 트리 형식으로, 실제 행 수와 시간은 ANALYZE로
EXPLAIN FORMAT=TREE SELECT id, title FROM analyses WHERE user_id = 1;
EXPLAIN ANALYZE SELECT id, title FROM analyses WHERE user_id = 1 ORDER BY created_at DESC;
```

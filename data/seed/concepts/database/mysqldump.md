---
name: 데이터 덤프와 이관 (mysqldump)
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/mysqldump.html
ncs: 2001020411_19v4, 2001020412_19v4, 2001020208_23v5
---

## summary

mysqldump는 DB의 테이블 정의와 데이터를 다시 실행할 수 있는 SQL 문으로 뽑아 내는 논리 백업 도구다. 덤프 파일을 다른 서버의 `mysql` 클라이언트로 실행하면 같은 구조와 데이터가 만들어져, 백업과 서버 이관에 쓴다.

## body

## 핵심
- 논리 백업은 데이터 파일을 복사하지 않고 `CREATE TABLE`·`INSERT` 같은 SQL 문을 만든다. 그래서 파일을 열어 보거나 고칠 수 있고, 개발용 복제본을 만들기 쉽다.
- 대상은 세 가지로 고른다. DB 이름 뒤에 테이블을 적으면 그 테이블만, `--databases`는 여러 DB를, `--all-databases`는 서버 전체를 뽑는다. `--databases`를 쓰면 덤프에 `CREATE DATABASE`와 `USE`가 들어간다.
- `--single-transaction`은 덤프 전에 트랜잭션을 `REPEATABLE READ`로 시작해, InnoDB 테이블을 그 시점의 일관된 상태로 뽑으면서 다른 애플리케이션을 막지 않는다.
- `--no-data`는 행 없이 테이블 정의만 뽑는다. 빈 복사본을 만들거나 스키마를 비교할 때 쓴다.
- 트리거는 기본으로 포함된다(`--skip-triggers`로 끈다). 저장 프로시저·함수는 `--routines`, 이벤트는 `--events`를 줘야 들어간다.
- 복원은 덤프 파일을 `mysql` 클라이언트에 입력으로 넣어 SQL을 다시 실행하는 것이다. 실행하는 계정에는 덤프 안 문장을 실행할 권한(예: `CREATE`)이 있어야 한다.

## 주의
- 명령줄에 비밀번호를 적는 것은 안전하지 않다. `-p`만 주어 입력받거나 옵션 파일에 두기를 권한다.
- Windows PowerShell에서 `>`로 덤프를 받으면 파일이 UTF-16으로 저장되어 다시 불러올 수 없다. `--result-file`로 저장한다.
- 큰 데이터의 빠른 백업용은 아니다. SQL을 다시 실행하며 행 삽입과 인덱스 생성을 하므로 복원이 매우 느릴 수 있다.

## summary-beginner

mysqldump는 데이터베이스를 "다시 만드는 방법이 적힌 SQL 파일"로 저장하는 도구예요. 이 파일을 다른 컴퓨터의 MySQL에서 실행하면 똑같은 표와 데이터가 생겨서, 백업이나 이사할 때 써요.

## summary-junior

InnoDB 운영 DB는 `--single-transaction`으로 잠금 없이 일관된 덤프를 받고, 프로시저·이벤트가 있으면 `--routines`·`--events`를 더한다. 복원은 `mysql db < dump.sql`이고, 이관 뒤에는 테이블별 행 수와 내용 지문을 원본과 비교해 확인한다.

## summary-senior

mysqldump는 사람이 읽고 고칠 수 있는 이식성 높은 SQL을 얻는 대신 덤프·복원 속도와 확장성을 포기한다. 데이터가 커지면 병렬 덤프 도구나 물리 백업을 검토하고, 이관은 리허설과 검증 쿼리를 포함한 절차로 설계한다.

## body-beginner

이사를 떠올려 보세요. 가구를 통째로 트럭에 싣는 방법도 있지만, "책장은 이렇게 조립하고 책은 이 순서로 꽂는다"는 설명서를 써서 새집에서 그대로 다시 만드는 방법도 있어요. mysqldump는 두 번째 방법이에요. 데이터베이스를 "표를 이렇게 만들고 이 데이터를 넣어라"라는 SQL 설명서 파일로 적어 둬요.

이 파일을 새 서버의 MySQL에서 실행하면 표와 데이터가 똑같이 다시 생겨요. 그래서 데이터를 지켜 두는 백업에도, 개발 PC에서 배포 서버로 옮기는 이관에도 써요.

옮긴 다음에는 꼭 확인해요. 예를 들어 개념 카드가 원래 120개였다면 새 서버에서도 120개인지 세어 봐요.

## 용어
- **덤프**: 데이터베이스 내용을 파일로 뽑아 낸 것이에요.
- **논리 백업**: 데이터 파일 대신 "다시 만드는 SQL"로 저장하는 백업이에요.
- **복원**: 덤프 파일을 실행해 데이터베이스를 다시 만드는 일이에요.
- **이관(전환)**: 데이터를 한 서버에서 다른 서버로 옮기는 일이에요.
- **트랜잭션**: 한꺼번에 성공하거나 한꺼번에 취소되는 작업 묶음이에요. 덤프를 한 순간의 모습으로 찍는 데 써요.

## 언제 보게 되나요
- 배포 서버를 새로 만들고 개발 DB의 시드 데이터를 옮길 때요.
- 큰 변경을 하기 전에 지금 상태를 저장해 둘 때요.

덤프 파일에는 회원 이메일 같은 실제 데이터가 들어 있어요. 저장소에 커밋하거나 아무 데나 올리지 않도록 조심해요.

## body-junior

## 핵심
- 예제의 첫 명령은 `--single-transaction`으로 `waycode` DB를 잠금 없이 뽑고, `--routines`·`--events`로 프로시저와 이벤트까지 담는다. `--default-character-set=utf8mb4`를 명시해 한글 카드 이름이 깨지지 않게 한다(지정하지 않아도 utf8mb4를 쓰지만, 이관 절차에서는 적어 두는 편이 좋다).
- 비밀번호는 `--defaults-extra-file`로 지정한 옵션 파일의 `[client]` 그룹에 둔다. 이 옵션은 명령의 맨 앞에 와야 한다. 옵션 파일은 본인만 읽을 수 있게 권한을 좁히고 저장소에 넣지 않는다.
- `--result-file`로 저장하면 셸 리디렉션의 인코딩 문제(PowerShell의 UTF-16)를 피한다.
- DB 이름만 주고 뽑은 덤프에는 `CREATE DATABASE`가 없으므로, 복원 전에 대상 DB를 utf8mb4로 먼저 만들고 그 DB 이름을 `mysql`에 넘긴다.
- 검증은 두 가지를 함께 본다. `COUNT(*)`로 행 수를 맞추고, 예제 SQL처럼 컬럼을 이어 붙인 `CRC32` 합계로 내용이 같은지 본다. `information_schema.tables`의 `TABLE_ROWS`는 InnoDB에서 추정값이라 검증에 쓰지 않는다.

## 순서
1. 리허설: 운영과 같은 크기의 사본으로 덤프·복원·검증을 끝까지 한 번 해 보고 걸린 시간을 잰다.
2. 쓰기 멈춤: 이관 시점에 애플리케이션 쓰기를 막아 덤프 뒤 변경이 빠지지 않게 한다.
3. 덤프 → 대상 DB 생성 → 복원.
4. 검증: 테이블별 행 수와 내용 지문을 원본과 비교한다.
5. 전환: 애플리케이션 접속 정보를 새 서버로 바꾼다. 문제가 생기면 원본으로 되돌린다.
리허설로 걸리는 시간을 알아야 쓰기를 멈출 시간을 정할 수 있고, 검증을 전환보다 먼저 해야 되돌리기가 쉽다.

## 주의
- `--single-transaction` 덤프가 도는 동안 다른 연결이 `ALTER TABLE`·`DROP TABLE`·`TRUNCATE TABLE` 같은 DDL을 실행하면 내용이 틀리거나 덤프가 실패할 수 있다. 마이그레이션 배포와 덤프 시간이 겹치지 않게 한다.
- 이 옵션으로 일관되게 뽑히는 것은 InnoDB 테이블뿐이다. MyISAM·MEMORY 테이블은 덤프 중에도 바뀔 수 있다. 또 `--lock-tables`와 함께 쓸 수 없다.
- MySQL 8.4부터 `--all-databases`만으로는 프로시저·이벤트가 들어가지 않는다. 서버 전체를 뽑을 때도 `--routines`·`--events`를 명시한다.

## body-senior

## 설계 의도
- mysqldump는 결과를 SQL 텍스트로 남겨, 버전이 다른 서버로 옮기거나 일부 테이블만 고쳐 넣기 쉽게 했다. 그 대신 덤프와 복원이 단일 흐름으로 SQL을 다시 실행하므로 데이터가 커질수록 느려진다.
- `--single-transaction`은 잠금 대신 InnoDB의 일관된 읽기에 기대어 서비스를 멈추지 않고 덤프한다. 일관성의 범위가 트랜잭션 테이블로 한정되는 것이 그 대가다.

## 다른 선택지
- MySQL Shell 덤프 유틸리티: 여러 스레드로 병렬 덤프하고 압축·진행률 표시를 지원한다. 데이터가 커서 mysqldump 시간이 이관 창을 넘으면 검토한다.
- 물리 백업(데이터 파일 복사): 대용량을 빠르게 복원해야 할 때 맞다. 대신 같은 MySQL 버전·구성에 묶이고 내용을 열어 볼 수 없다.
- 기준: 수 GB 이하이고 사람이 내용을 확인·수정할 필요가 있으면 mysqldump, 복원 시간 목표가 짧고 데이터가 크면 물리 백업이나 병렬 도구다.

## 위험
- 백업 계정 권한이 부족하면 일부 객체가 빠질 수 있다. 테이블은 `SELECT`, 뷰는 `SHOW VIEW`, 트리거는 `TRIGGER`, 이벤트는 `EVENT`, 루틴은 전역 `SELECT` 권한이 필요하고, `--no-tablespaces`를 주지 않으면 `PROCESS`도 필요하다. 덤프가 끝났다고 성공으로 보지 말고 복원 결과를 검증하기를 권한다.
- `CHECKSUM TABLE` 값은 행 형식에 따라 달라질 수 있어 서버 설정이 다른 이관에서는 비교 기준으로 쓰기 어렵다. 컬럼 값으로 계산한 지문이 더 안전하다.
- 덤프 파일은 평문 개인정보다. 보관 위치·암호화·삭제 시점을 정하지 않으면 백업이 유출 경로가 된다.

## example

```bash
# 비밀번호는 옵션 파일([client] 그룹)에 둔다. --defaults-extra-file은 맨 앞에 쓴다
mysqldump --defaults-extra-file=$HOME/.waycode-backup.cnf \
  --single-transaction --routines --events \
  --default-character-set=utf8mb4 \
  --result-file=waycode-20261213.sql waycode

# 스키마만 (빈 복사본, 구조 비교용)
mysqldump --defaults-extra-file=$HOME/.waycode-backup.cnf \
  --no-data --result-file=waycode-schema.sql waycode

# 새 서버에 대상 DB를 만들고 복원한다 (-p만 주면 비밀번호를 물어본다)
mysql -u admin -p -e "CREATE DATABASE waycode CHARACTER SET utf8mb4"
mysql -u admin -p --default-character-set=utf8mb4 waycode < waycode-20261213.sql

# 원본과 대상에서 같은 검증 쿼리(아래 SQL의 SELECT)를 돌려 결과를 비교한다
mysql -u admin -p -N waycode -e "SELECT COUNT(*) FROM concepts"
```

```sql
-- 연습용 테이블 (빈 스키마에서 검증 쿼리를 시험해 본다)
CREATE TABLE concepts (
  id BIGINT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  category VARCHAR(50) NOT NULL
);
INSERT INTO concepts VALUES (10, 'JOIN', 'database'), (12, 'Pinia', 'vue');

-- 행 수와 내용 지문: 원본·대상에서 같은 값이어야 한다
SELECT COUNT(*) AS row_count,
       SUM(CRC32(CONCAT_WS('|', id, name, category))) AS fingerprint
FROM concepts;

-- 카테고리별로 나눠 보면 어긋난 곳을 좁히기 쉽다
SELECT category, COUNT(*) AS row_count
FROM concepts GROUP BY category ORDER BY category;
```

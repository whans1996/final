---
name: DB 계정과 최소 권한 (GRANT)
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/grant.html
ncs: 2001020413_19v4, 2001020405_19v4, 2001020612_25v6
prereq: 인증과 인가
---

## summary

GRANT는 DB 계정이 어떤 범위(서버 전체·DB·테이블·컬럼)에서 무슨 작업을 할 수 있는지 허가하고, REVOKE는 그 허가를 거둔다. 계정마다 꼭 필요한 권한만 주면 비밀번호가 새어도 피해가 그 범위에 머문다.

## body

## 핵심
- 순서는 계정 먼저, 권한은 그다음이다. `CREATE USER`로 계정을 만들고 `GRANT 권한 ON 범위 TO 계정`으로 허가를 붙인다. MySQL 8에서는 `GRANT`가 없는 계정을 대신 만들어 주지 않는다.
- 계정 이름은 `'이름'@'접속 위치'` 두 부분이다. 같은 이름이라도 접속 위치가 다르면 다른 계정이고, 위치를 생략하면 어디서나 접속하는 `'%'`가 된다.
- 범위는 `ON` 뒤 표기로 정한다. `*.*`는 서버 전체, `vibenote.*`는 DB 하나, `vibenote.users`는 테이블 하나이고, `SELECT (id, nickname)`처럼 권한 뒤에 컬럼을 적으면 컬럼 단위다.
- 역할(role)은 권한 묶음에 이름을 붙인 것이다. 역할에 권한을 주고 계정에 역할을 주면, 역할을 고칠 때 그 역할을 가진 계정 모두에 반영된다.
- 결과는 `SHOW GRANTS FOR 계정`으로 확인한다.

## 주의
- 계정의 실제 권한은 여러 범위에서 받은 권한을 모두 더한 것이다. 서버 전체에 준 권한은 DB 단위에서 빼려 해도 기본 설정으로는 빠지지 않으므로, 앱 계정에는 처음부터 DB 단위로 준다.
- `ALL PRIVILEGES ON vibenote.*`에는 `DROP`도 들어 있다. 필요한 권한을 하나씩 나열하기를 권한다.
- 테이블을 지워도 그 테이블에 준 권한 기록은 남는다. 같은 이름으로 다시 만들면 옛 권한이 그대로 살아난다.

## summary-beginner

DB 계정마다 "읽기만", "읽고 쓰기", "표 만들기까지"처럼 할 수 있는 일을 정해 주는 열쇠 꾸러미예요. 필요한 열쇠만 주면 꾸러미를 잃어버려도 열리는 문이 적어요.

## summary-junior

`GRANT SELECT, INSERT, UPDATE, DELETE ON vibenote.* TO 'vn_app'@'10.0.%'`는 DB 하나의 데이터 읽기·쓰기만 허용한다. 범위는 `*.*`·`db.*`·`db.tbl`·컬럼 목록으로 좁히고, 묶음은 역할로 관리하며, `REVOKE ... FROM`으로 거둔다.

## summary-senior

권한을 계정·범위별로 쪼개면 침해 때 피해 범위가 줄어든다. 대신 권한이 범위별로 더해지기만 하는 모델이라 "넓게 주고 일부 막기"가 기본으로는 안 되므로, 좁게 시작하고 역할로 묶어 계정 수가 늘어나는 관리 부담을 줄인다.

## body-beginner

학교 열쇠 꾸러미를 떠올려 보세요. 방과후 강사 선생님은 강의실 열쇠만, 행정실 선생님은 행정실과 창고 열쇠까지, 교장 선생님은 모든 열쇠를 가져요. 모두에게 전체 열쇠를 주면 편하지만, 한 꾸러미만 잃어버려도 학교 전체가 열려요.

DB 계정도 같아요. 왜이코드 서버가 평소 하는 일은 데이터를 읽고 쓰는 것뿐이에요. 그러니 서버가 쓰는 계정에는 읽기·쓰기 열쇠만 주고, 표를 만들거나 지우는 열쇠는 따로 둔 계정에만 주는 거예요. 열쇠를 주는 명령이 `GRANT`, 돌려받는 명령이 `REVOKE`예요.

## 용어
- **계정**: DB에 접속할 때 쓰는 이름이에요. `'이름'@'접속 위치'`처럼 적어요.
- **권한**: `SELECT`(읽기), `INSERT`(추가), `UPDATE`(수정), `DELETE`(삭제), `CREATE`·`DROP`(표 만들기·지우기) 같은 허가예요.
- **역할**: 권한 여러 개를 하나로 묶어 이름 붙인 꾸러미예요.
- **최소 권한**: 맡은 일에 꼭 필요한 권한만 주는 원칙이에요.

혼자 개발할 때는 관리자 계정 하나로 다 하기 쉬워요. 서버에 올릴 때 계정을 나누는 이유가 여기에 있어요.

## body-junior

## 만나는 상황
배포 환경의 DB를 준비하면서 애플리케이션 계정을 만들 때다. 왜이코드처럼 Flyway가 시작할 때 스키마를 바꾸는 구조라면, 평소 요청 처리(데이터 읽기·쓰기)와 마이그레이션(테이블 생성·변경)에 필요한 권한이 다르다. 스프링 부트는 `spring.flyway.user`로 마이그레이션 전용 계정을 따로 지정할 수 있다.

## 순서
1. 관리 계정으로 역할을 만들고 권한을 붙인다: 읽기·쓰기용, 스키마 변경용, 통계 조회용.
2. 계정을 만들면서 `DEFAULT ROLE`로 기본 역할을 지정한다. 역할은 부여만으로는 켜지지 않고, 기본 역할로 정하거나 접속 뒤 `SET ROLE`로 켜야 쓰인다.
3. `SHOW GRANTS FOR 계정 USING 역할`로 역할까지 펼친 실제 권한을 확인한다.
4. 앱 설정(`spring.datasource.username`)에는 읽기·쓰기 계정만 넣는다.

## 고르는 기준
- 앱 계정: `vibenote.*`의 `SELECT`·`INSERT`·`UPDATE`·`DELETE`.
- 마이그레이션 계정: 거기에 `CREATE`·`ALTER`·`DROP`·`INDEX`·`REFERENCES`.
- 통계·리포트 계정: 필요한 테이블의 `SELECT`, 이메일 같은 민감 컬럼이 있는 테이블은 컬럼 단위 `SELECT`.
- 접속 위치를 알면 `'%'` 대신 `'10.0.%'`처럼 좁힌다.

## 주의
- 권한 관리 스크립트에 비밀번호를 그대로 적지 않는다. `GRANT`·`CREATE USER` 문장은 클라이언트 기록이나 로그에 남을 수 있다.
- 퇴사자나 유출이 의심되는 계정은 지우기 전에 `ALTER USER ... ACCOUNT LOCK`으로 바로 막을 수 있다.

## body-senior

MySQL은 권한을 범위별(전역·DB·테이블·컬럼·루틴) 표에 따로 저장하고, 요청마다 이 범위들을 더해 허용 여부를 정한다. 빼기가 없는 모델이므로 처음부터 좁게 주고 필요할 때 더하는 방향이 맞다.

## 다른 선택지와 고르는 기준
- 역할로 묶기: 계정이 늘어도 권한 정의는 역할 몇 개에 모인다. 대신 역할 활성화 규칙(기본 역할, `activate_all_roles_on_login`)을 모르면 "권한을 줬는데 안 된다"는 문제가 생긴다.
- 부분 회수(`partial_revokes`): 켜 두면 전역 권한을 준 뒤 특정 DB만 `REVOKE`할 수 있다. 거의 모든 DB를 다루는 운영 계정에 맞고, 앱 계정은 DB 단위 부여가 더 단순하다.
- 마이그레이션을 배포 파이프라인에서만 실행: 앱 계정은 스키마 권한이 아예 없어지므로, 앱이 뚫려도 테이블을 지울 수 없다. 대신 배포 단계가 하나 늘어난다.

## 실제로 생길 위험
- DB 단위 부여에서 DB 이름의 `_`·`%`는 와일드카드로 해석된다. `vibenote_dev.*`에 준 권한이 `vibenoteXdev` 같은 이름에도 맞을 수 있으므로 `vibenote\_dev`처럼 이스케이프한다. 왜이코드의 시드 예제 검사도 `seed\_check\_%` 패턴으로 검사용 스키마에만 권한을 준다. 다만 MySQL 8.4는 DB 단위 부여의 와일드카드 해석 자체를 사용 중단 예정으로 두었으므로, 새로 짜는 권한은 정확한 DB 이름으로 주는 편이 오래간다.
- 테이블을 지우고 같은 이름으로 다시 만들면 남아 있던 옛 권한이 그대로 적용된다. 정리할 때 권한도 `REVOKE`로 함께 정리한다.

## example

```text
-- 관리 계정으로 한 번 실행한다 (비밀번호 자리는 배포 비밀값으로 채운다)
CREATE ROLE 'vibenote_rw', 'vibenote_ddl', 'vibenote_stats';
GRANT SELECT, INSERT, UPDATE, DELETE ON vibenote.* TO 'vibenote_rw';
GRANT CREATE, ALTER, DROP, INDEX, REFERENCES ON vibenote.* TO 'vibenote_ddl';
GRANT SELECT ON vibenote.concepts TO 'vibenote_stats';
GRANT SELECT (id, nickname, level) ON vibenote.users TO 'vibenote_stats';

-- 앱 서버는 사설망 대역에서만 접속하도록 접속 위치를 좁힌다
CREATE USER 'vn_app'@'10.0.%' IDENTIFIED BY '<APP_DB_PASSWORD>' DEFAULT ROLE 'vibenote_rw';
CREATE USER 'vn_flyway'@'10.0.%' IDENTIFIED BY '<FLYWAY_DB_PASSWORD>' DEFAULT ROLE 'vibenote_rw', 'vibenote_ddl';
CREATE USER 'vn_stats'@'%' IDENTIFIED BY '<STATS_DB_PASSWORD>' DEFAULT ROLE 'vibenote_stats';

-- 역할에서 거두면 그 역할을 가진 모든 계정에 반영된다
REVOKE DELETE ON vibenote.* FROM 'vibenote_rw';

-- 역할까지 펼친 실제 권한 확인
SHOW GRANTS FOR 'vn_app'@'10.0.%' USING 'vibenote_rw';

-- 유출이 의심되면 지우기 전에 먼저 막는다
ALTER USER 'vn_stats'@'%' ACCOUNT LOCK;
```

```sql
-- 지금 접속한 계정, 켜진 역할, 가진 권한 확인 (권한을 바꾸지 않는 문장)
SELECT CURRENT_USER(), CURRENT_ROLE();
SHOW GRANTS;
```

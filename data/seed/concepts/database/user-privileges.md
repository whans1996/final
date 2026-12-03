---
name: DB 계정과 최소 권한 (GRANT)
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/grant.html
ncs: 2001020413_19v4, 2001020405_19v4, 2001020612_25v6
---

## summary

GRANT는 DB 계정에 어떤 대상(전체·DB·테이블·컬럼)에서 무엇을 할 수 있는지 권한을 주고, REVOKE는 거둔다. 애플리케이션 계정에 필요한 권한만 주면 코드나 비밀번호가 새어도 피해 범위가 줄어든다.

## body

## 핵심
- 계정은 `CREATE USER`로 먼저 만들고 `GRANT 권한 ON 대상 TO 계정`으로 권한을 준다. 거둘 때는 `REVOKE 권한 ON 대상 FROM 계정`을 쓴다.
- 권한 수준은 대상 표기로 정한다: `*.*`는 전역, `vibenote.*`는 DB 하나, `vibenote.member`는 테이블 하나, `SELECT (id, nickname)`처럼 괄호를 붙이면 컬럼.
- 계정 이름은 `'사용자'@'호스트'` 형식이다. 호스트를 생략하면 `'%'`(모든 호스트)가 된다.
- `ALL PRIVILEGES`는 그 수준의 권한을 모두 주지만 `GRANT OPTION`은 빠진다. `WITH GRANT OPTION`을 주면 그 계정이 자기 권한을 다른 계정에 넘길 수 있다.
- 결과는 `SHOW GRANTS FOR 계정`으로 확인한다.

## 주의
- 권한은 전역·DB·테이블·컬럼 수준을 합친(OR) 결과다. 전역에서 준 권한은 아래 수준에서 생략한다고 막히지 않으므로, 앱 계정에는 전역(`*.*`) 대신 DB 수준으로 준다.
- 테이블이나 DB를 삭제해도 그 대상에 준 권한은 자동으로 사라지지 않는다. 같은 이름으로 다시 만들면 권한이 그대로 적용된다.
- `GRANT` 문장은 서버 로그나 클라이언트 기록 파일에 남을 수 있다. 계정 관리 스크립트에 비밀번호를 적는 대신 환경변수로 받는 편이 좋다.

## summary-beginner

DB 계정마다 "읽기만", "읽고 쓰기", "표 만들기까지"처럼 할 수 있는 일을 정해 주는 출입증이에요. 꼭 필요한 문만 열어 주면 출입증을 잃어버려도 피해가 작아요.

## summary-junior

`GRANT SELECT, INSERT, UPDATE, DELETE ON vibenote.* TO 'app'@'%'`는 DB 하나에서 데이터 읽기·쓰기만 허용한다. 대상은 `*.*`(전역)·`db.*`·`db.tbl`·컬럼 목록으로 좁히고, `REVOKE ... FROM`으로 거둔다.

## summary-senior

권한을 계정과 대상별로 쪼개 주면 침해 시 피해 범위를 좁힐 수 있다. 대신 권한이 수준별로 OR로 합쳐지는 모델이라 "넓게 주고 일부만 막기"가 기본으로는 안 되고, 계정을 역할별로 나눠 관리하는 부담을 진다.

## body-beginner

회사 건물의 출입증을 떠올려 보세요. 방문객 카드는 로비만, 직원 카드는 사무실까지, 관리자 카드는 서버실까지 열려요. 모두에게 관리자 카드를 주면 편하지만, 한 장만 잃어버려도 서버실이 열리지요. DB 계정도 같아요. 계정마다 할 수 있는 일을 정해 주는 명령이 `GRANT`예요.

## 용어
- **계정**: DB에 접속하는 이름이에요. `'사용자'@'접속 위치'`처럼 써요.
- **권한**: `SELECT`(읽기), `INSERT`(추가), `UPDATE`(수정), `DELETE`(삭제), `CREATE`·`DROP`(표 만들기·지우기) 같은 허가예요.
- **GRANT / REVOKE**: 권한을 주는 명령 / 거두는 명령이에요.
- **최소 권한**: 일에 꼭 필요한 권한만 주는 원칙이에요.

로컬 개발에서는 `root` 계정 하나로 다 하기 쉬워요. 하지만 서버에 올릴 때는 애플리케이션용 계정을 따로 만들고 데이터 읽기·쓰기 권한만 주는 편이 좋아요. 설정 파일의 DB 사용자 이름을 볼 때 이 개념을 떠올리면 돼요.

## body-junior

## 만나는 상황
배포 환경을 준비하며 애플리케이션이 접속할 DB 계정을 만들 때다. 마이그레이션(테이블 생성·변경)과 평소 요청 처리(데이터 읽기·쓰기)는 필요한 권한이 다르다.

## 순서
1. 관리 계정으로 `CREATE USER 'vibenote_app'@'%' IDENTIFIED BY ...`를 실행해 계정을 만든다.
2. `GRANT SELECT, INSERT, UPDATE, DELETE ON vibenote.* TO 'vibenote_app'@'%'`로 데이터 권한만 준다.
3. 스키마를 바꾸는 계정은 따로 만들어 `CREATE`·`ALTER`·`DROP`·`INDEX`·`REFERENCES`까지 준다.
4. `SHOW GRANTS FOR 'vibenote_app'@'%'`로 결과를 확인한다.

계정을 먼저 만들고 권한을 붙이는 순서이므로, 권한을 바꿔도 계정 비밀번호·접속 설정은 그대로다.

## 고르는 기준
- 앱 계정: DB 수준(`vibenote.*`)의 데이터 권한만.
- 특정 표만 읽는 리포트 계정: 테이블 수준 `SELECT`, 민감 컬럼이 있으면 컬럼 수준 `SELECT (id, nickname)`.
- `ALL` 대신 필요한 권한을 나열하기를 권한다. `ALL ON db.*`에는 `DROP`도 들어간다.

## 주의
- `'app'`처럼 호스트를 빼면 `'app'@'%'`가 되어 어디서나 접속할 수 있는 계정을 뜻한다. 접속 위치를 알면 호스트를 적는 편이 좋다.
- `WITH GRANT OPTION`은 앱 계정에 주지 않는다. 권한 관리는 관리 계정에만 맡긴다.

## body-senior

MySQL 권한은 전역·DB·테이블·컬럼·루틴 수준에 각각 저장되고, 실제 허용 여부는 이 수준들을 OR로 합쳐 정한다. 그래서 "상위에서 넓게 주고 하위에서 일부 막기"는 기본 모델에서 되지 않는다. 처음부터 좁게 주고 필요할 때 더하는 방향이 이 모델에 맞다.

## 다른 선택지와 고르는 기준
- 부분 회수(`partial_revokes`): 켜 두면 전역 권한을 준 뒤 특정 DB에서만 `REVOKE`할 수 있다. 관리용 계정처럼 거의 모든 DB가 필요한 경우에 맞고, 앱 계정은 DB 수준 부여가 더 단순하다.
- 역할(role): `GRANT 'app_rw' TO 계정`처럼 권한 묶음을 여러 계정에 나눠 줄 수 있다. 부여한 역할은 자동으로 활성화되지 않으므로 활성화 설정까지 확인해야 한다.

## 실제로 생길 위험
- DB 이름에 `_`가 들어간 DB 수준 부여에서 `_`·`%`는 와일드카드로 해석될 수 있고 이 쓰임은 폐기 예정이다. `vibenote_dev`처럼 이름에 `_`가 있으면 `\_`로 이스케이프하기를 권한다.
- 삭제한 테이블의 권한이 남아 있다가 같은 이름의 테이블이 다시 생기면 예전 권한이 그대로 적용된다. 테이블을 정리할 때 권한도 `REVOKE`로 함께 정리한다.
- `WITH GRANT OPTION`을 받은 계정끼리 권한을 주고받으면 의도보다 넓은 권한이 합쳐질 수 있다.

## example

```text
-- 관리 계정으로 한 번 실행한다 (비밀번호는 환경변수에서 받은 값으로 바꾼다)
CREATE USER 'vibenote_app'@'%' IDENTIFIED BY '<APP_DB_PASSWORD>';
CREATE USER 'vibenote_migrator'@'%' IDENTIFIED BY '<MIGRATOR_DB_PASSWORD>';
CREATE USER 'vibenote_report'@'%' IDENTIFIED BY '<REPORT_DB_PASSWORD>';

-- 앱: DB 하나에서 데이터 읽기·쓰기만
GRANT SELECT, INSERT, UPDATE, DELETE ON vibenote.* TO 'vibenote_app'@'%';

-- 마이그레이션: 테이블 생성·변경까지
GRANT CREATE, ALTER, DROP, INDEX, REFERENCES,
      SELECT, INSERT, UPDATE, DELETE ON vibenote.* TO 'vibenote_migrator'@'%';

-- 리포트: 테이블 하나 읽기 + 다른 테이블은 컬럼 두 개만 읽기
GRANT SELECT ON vibenote.concept TO 'vibenote_report'@'%';
GRANT SELECT (id, nickname) ON vibenote.member TO 'vibenote_report'@'%';

-- 잘못 준 권한 거두기
REVOKE DELETE ON vibenote.* FROM 'vibenote_app'@'%';

-- 결과 확인
SHOW GRANTS FOR 'vibenote_app'@'%';
```

```sql
-- 지금 접속한 계정과 그 계정이 가진 권한 확인 (권한을 바꾸지 않는 문장)
SELECT CURRENT_USER();
SHOW GRANTS FOR CURRENT_USER();
```

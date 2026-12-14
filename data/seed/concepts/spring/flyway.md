---
name: Flyway DB 마이그레이션
category: spring
difficulty: BEGINNER
reference: https://docs.spring.io/spring-boot/how-to/data-initialization.html
ncs: 2001020405_19v4, 2001020214_23v6, 2001020228_23v6
prereq: 기본 키와 외래 키
---

## summary

Flyway는 `V1__init.sql`처럼 버전이 붙은 SQL 스크립트로 DB 스키마를 만들고 초기화하는 마이그레이션 도구다. Flyway 모듈을 클래스패스에 넣으면 스프링 부트가 시작할 때 `Flyway.migrate()`로 마이그레이션을 실행한다.

## body

## 핵심
- `V1__init.sql`, `V2__add_column.sql`: 버전 마이그레이션. 이름은 `V<VERSION>__<NAME>.sql`이고 버전은 `2_1`처럼 밑줄로 구분할 수 있다.
- 스크립트는 기본으로 `classpath:db/migration`에 두며, 위치는 `spring.flyway.locations`로 바꾼다.
- 스프링 부트는 의존성만 있으면 시작 시 자동으로 마이그레이션한다. Flyway 10 이상에서 MySQL을 쓰려면 `flyway-mysql` 모듈도 추가한다.

## 주의
- 이미 적용된 V 파일을 고치기보다, 바꿀 내용은 새 버전 파일로 더하는 편이 안전하다.
- Flyway를 쓰면서 `schema.sql`·`data.sql`을 함께 쓰는 것은 권장되지 않고, 지원도 앞으로 제거될 예정이다.
- 여럿이 함께 작업한다면 새 파일을 만들기 전에 최신 버전 번호부터 확인하는 습관을 들이자.

## summary-beginner

Flyway는 DB 구조를 바꾼 기록을 번호 붙은 일기장처럼 쌓아 두는 도구예요. 앱이 켜질 때 그 기록을 순서대로 실행해 어느 컴퓨터에서든 같은 DB 구조를 만들어 줘요.

## summary-junior

Flyway 모듈을 클래스패스에 넣으면 Boot가 시작할 때 `Flyway.migrate()`를 호출한다. `classpath:db/migration`의 `V<VERSION>__<NAME>.sql` 스크립트가 대상이고, 위치는 `spring.flyway.locations`로 바꾼다.

## summary-senior

Flyway 같은 마이그레이션 도구를 쓰면 스키마 생성 수단을 하나로 모아야 한다. 이런 도구가 감지되면 `ddl-auto` 기본값이 `none`이 되어 스키마 생성을 마이그레이션 스크립트에 맡긴다.

## body-beginner

반 친구들이 함께 쓰는 교환 일기장을 떠올려 보세요. 1번, 2번, 3번처럼 번호가 붙어 있어서 누가 읽어도 같은 순서로 이야기를 따라갈 수 있어요. Flyway도 DB 구조를 바꾸는 SQL 파일에 버전 번호를 붙여 두고, 앱이 시작할 때 순서대로 실행해 줘요.

## 용어
- 마이그레이션: DB 구조(테이블, 컬럼)를 바꾸는 작업이에요. 여기서는 그 작업을 적은 SQL 파일을 말해요.
- 스키마: DB 안에 어떤 테이블과 컬럼이 있는지 정한 설계도예요.
- `V1__init.sql`: 파일 이름 규칙이에요. `V` 뒤에 버전, 밑줄 두 개, 그다음에 이름이 와요.
- `db/migration`: 이 파일들을 넣어 두는 기본 폴더예요.

## 언제 보게 되나
스프링 부트 프로젝트에 Flyway 모듈이 들어 있으면 `db/migration` 폴더에서 `V1__init.sql`, `V2__...sql` 같은 스크립트를 보게 돼요. 테이블을 바꾸고 싶다면 기존 파일을 고치기보다 새 번호의 파일을 더하는 편이 안전해요.

## body-junior

## 핵심
- 시작할 때 마이그레이션을 돌리려면 Flyway 모듈을 클래스패스에 넣는다. 메모리·파일 DB는 `spring-boot-starter-flyway`로 되고, MySQL은 `org.flywaydb:flyway-mysql` 같은 DB별 모듈이 더 필요하다.
- 스크립트 이름은 `V<VERSION>__<NAME>.sql`이고 버전은 `1`이나 `2_1`처럼 밑줄로 구분한다.
- `spring.flyway.locations`에 `classpath:`·`filesystem:` 위치를 쉼표로 여러 개 줄 수 있다. `classpath:db/migration/{vendor}`로 DB 종류별 폴더를 쓸 수도 있다.
- 마이그레이션은 `JavaMigration`을 구현한 빈으로 자바로도 쓸 수 있다.

## 순서
1. Boot가 Flyway를 자동 구성하고, 기본으로 `@Primary` `DataSource`를 쓴다.
2. 시작 시 `Flyway.migrate()`로 마이그레이션을 실행한다.
3. 테스트 실행이면 `src/test/resources/db/migration`의 스크립트(예: `V9999__test-data.sql`)가 운영 마이그레이션 뒤에 실행된다.
JPA `EntityManagerFactory`처럼 DB 초기화에 의존하는 빈은 Boot가 감지해, 스키마가 준비된 뒤에 만들어지게 한다.

## 주의
- Flyway를 쓰면서 `schema.sql`·`data.sql`을 함께 쓰지 않는다. 권장되지 않고, 지원도 앞으로 제거될 예정이다.
- 테스트용 마이그레이션 파일은 테스트를 실행할 때만 돌고, uber jar나 컨테이너에 포함되지 않는다.

## body-senior

## 설계 의도
- Boot는 스키마 생성 수단을 하나만 쓰라고 권한다. Flyway·Liquibase를 쓰면 그것만으로 스키마를 만들고 초기화하는 구조다.
- `ddl-auto`는 내장 DB이고 Flyway·Liquibase가 감지되지 않을 때만 `create-drop`이 기본이고, 그 밖에는 `none`이다. 마이그레이션 도구가 감지되면 기본값이 `none`이 되어 스키마 생성을 마이그레이션 쪽에 맡긴다.

## 다른 선택지와 기준
- 기본 SQL 스크립트(`schema.sql`·`data.sql`): 간단하지만 기본으로 내장 메모리 DB에서만 실행된다. 항상 돌리려면 `spring.sql.init.mode=always`가 필요하다.
- Liquibase: YAML·JSON·XML·SQL 변경 로그를 지원한다. 여러 형식이 필요하면 고려한다.
- 더 세밀한 제어가 필요하면 `FlywayConfigurationCustomizer` 빈으로 설정을 다듬거나, `FlywayMigrationStrategy` 빈으로 `migrate()` 호출 방식을 바꾼다.
- 본 앱과 다른 `DataSource`로 마이그레이션하려면 `@FlywayDataSource` 빈을 두거나 `spring.flyway.url`·`user`·`password`로 Flyway 전용 `DataSource`를 쓴다. 두 `DataSource`를 함께 두면 `@Bean`의 `defaultCandidate`를 false로 한다.

## 실제 위험
- 프로필별로 `spring.flyway.locations`를 바꿔 dev 전용 마이그레이션을 돌릴 수 있지만, 그만큼 환경마다 실행된 스크립트 집합이 달라진다. 어떤 위치가 어느 프로필에서 켜지는지 문서로 남겨 두는 편이 좋다.

## example

```text
src/main/resources/db/migration/
├─ V1__init.sql
├─ V2__analysis_soft_delete.sql
├─ V3__add_concept_tags.sql      ← 변경은 새 파일로
└─ R__seed_concepts.sql          ← 바뀌면 다시 실행
```

```sql
-- V3__add_concept_tags.sql
ALTER TABLE concepts ADD COLUMN tags VARCHAR(200) NULL;
```

```yaml
# application.yml
spring:
  flyway:
    enabled: true
    locations: classpath:db/migration
```

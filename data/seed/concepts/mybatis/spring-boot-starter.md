---
name: MyBatis 스프링 부트 설정
category: mybatis
difficulty: BEGINNER
reference: https://mybatis.org/spring-boot-starter/mybatis-spring-boot-autoconfigure/
prereq: 의존성 주입 (DI)
---

## summary

mybatis-spring-boot-starter는 DataSource를 보고 SqlSessionFactory를 자동으로 만들고, @Mapper 인터페이스를 빈으로 등록해 준다. 설정은 application.yml의 mybatis.* 항목으로 한다.

## body

## 핵심
- `mybatis.mapper-locations`: XML 매퍼 파일 위치.
- `mybatis.configuration.map-underscore-to-camel-case: true`: `user_id` → `userId` 자동 매핑.
- `mybatis.type-aliases-package`: resultType에 패키지 없이 클래스 이름만 쓸 수 있게 한다.
- `@Mapper`를 붙이거나 `@MapperScan`으로 패키지를 지정해 Mapper를 등록한다.

## 버전 맞추기
- Spring Boot 3(Java 17+)에는 `mybatis-spring-boot-starter` **3.x**를 쓴다. 2.x는 Boot 2용이라 Boot 3에서 자동 구성이 동작하지 않는다.
- AI가 오래된 예제의 버전(2.x)을 그대로 넣는 경우가 많다. 의존성 버전을 먼저 확인한다.

## 주의
XML 위치 설정이 틀리면 앱은 뜨지만 호출 시점에 `Invalid bound statement (not found)` 오류가 난다.

## summary-beginner

MyBatis를 스프링 부트에서 쓰려면 원래 이것저것 조립해야 하는데, 그 조립을 대신 해 주는 "조립 완료 키트"예요. 의존성 한 줄과 설정 몇 줄이면 매퍼를 바로 주입받아 쓸 수 있어요.

## summary-junior

starter는 기존 DataSource를 찾아 `SqlSessionFactoryBean`으로 `SqlSessionFactory`를 만들고, `SqlSessionTemplate`을 등록한 뒤 `@Mapper` 인터페이스를 스캔해 빈으로 등록한다. 설정은 `mybatis.*` 프로퍼티로 한다.

## summary-senior

자동 구성은 반복 설정을 거의 0으로 줄이는 대신 무엇이 언제 만들어지는지를 숨긴다. 수동 설정으로 넘어가는 순간 자동 구성이 해 주던 일(예: SpringBootVFS)을 직접 챙겨야 한다.

## body-beginner

가구를 살 때 부품만 오는 제품과 조립된 채 오는 제품이 있죠. MyBatis를 스프링에서 쓰려면 원래 `SqlSessionFactory`와 매퍼 인터페이스를 직접 만들어 연결해야 해요. starter는 이걸 조립된 채로 배달해 주는 서비스예요.

## 용어
- **starter**: 필요한 라이브러리와 자동 설정을 한 번에 묶어 둔 스프링 부트 의존성이에요.
- **DataSource**: DB 연결을 빌려주는 객체예요. 보통 `spring.datasource.*` 설정으로 만들어져요.
- **빈(Bean)**: 스프링이 만들어 관리하고, 필요한 곳에 넣어 주는 객체예요.
- **`@Mapper`**: "이 인터페이스를 MyBatis 매퍼로 등록해 줘"라는 표시예요.

AI가 만든 스프링 부트 프로젝트의 `build.gradle`에서 `mybatis-spring-boot-starter`를, `application.yml`에서 `mybatis:`로 시작하는 설정을 보게 될 거예요. 매퍼를 서비스 생성자에 그냥 받아 쓰는 코드가 동작하는 이유가 바로 이 키트 덕분이에요.

## body-junior

## 핵심
- 스프링에서 MyBatis를 쓰려면 최소한 `SqlSessionFactory` 하나와 매퍼 인터페이스 하나가 필요하다. starter가 이 둘을 자동으로 준비한다.
- 설정 접두어는 `mybatis`다. `mapper-locations`(XML 매퍼 위치), `type-aliases-package`(별칭으로 쓸 클래스 패키지), `type-handlers-package`, `executor-type`(SIMPLE·REUSE·BATCH), `configuration.*`(MyBatis Core 설정)을 둔다.
- `configuration.*`는 `config-location`(별도 MyBatis XML 설정 파일)과 동시에 쓸 수 없다.

## 순서
1. 이미 있는 DataSource를 자동 감지한다.
2. 그 DataSource로 `SqlSessionFactoryBean`을 통해 `SqlSessionFactory`를 만들어 등록한다.
3. `SqlSessionFactory`에서 `SqlSessionTemplate`을 만들어 등록한다.
4. 매퍼를 스캔해 `SqlSessionTemplate`과 연결하고 스프링 컨텍스트에 등록한다.

각 단계가 앞 단계의 결과를 입력으로 쓰기 때문에 이 순서가 고정된다. DataSource 설정이 없으면 뒤 단계가 모두 만들어지지 않는다.

## 주의
- 기본 스캔 대상은 `@Mapper`가 붙은 인터페이스다. 다른 어노테이션이나 마커 인터페이스로 스캔하려면 `@MapperScan`을 쓴다.
- 컨텍스트에 `MapperFactoryBean`이 하나라도 있으면 자동 스캔을 시작하지 않는다. 매퍼를 `@Bean`으로 직접 등록하면 다른 매퍼가 사라질 수 있다.

## body-senior

## 설계 의도
starter의 목표는 반복 코드를 거의 0으로 줄이고 XML 설정을 줄이는 것이다. 그래서 기본값을 정해 두고, 바꿀 지점은 확장 인터페이스로 열어 두었다. `ConfigurationCustomizer` 빈을 만들면 자동 구성된 MyBatis `Configuration`을, `SqlSessionFactoryBeanCustomizer` 빈(2.2.2 이상)을 만들면 `SqlSessionFactoryBean`을 고칠 수 있다. 문서 예제처럼 Interceptor·TypeHandler·LanguageDriver·DatabaseIdProvider를 빈으로 등록하면 자동 구성이 감지해 쓴다.

## 다른 선택지
- 데이터소스가 여러 개면 `SqlSessionFactoryBean`을 직접 만드는 수동 설정이 필요하다. 이때는 자동 구성이 쓰던 `SpringBootVFS`를 `factoryBean.setVfs(SpringBootVFS.class)`로 직접 지정해야 한다. 실행 가능한 jar에서 타입 별칭·타입 핸들러 클래스를 찾는 데 쓰이기 때문이다.
- `inject-sql-session-on-mapper-scan`을 false로 하면 2.2.1 이전 동작으로 돌아간다. spring-native와 함께 쓰면 기본값 true를 유지한다.

## 위험
- 자동 감지되는 LanguageDriver가 하나뿐이면 자동으로 기본 스크립트 언어가 된다. 의존성 하나 추가로 동적 SQL 해석 방식이 바뀔 수 있다.
- starter는 MyBatis-Spring·Spring Boot·Java 버전 요구사항이 정해져 있다. 버전 표를 확인하지 않고 예제 버전을 복사하면 자동 구성이 맞지 않을 수 있다.

## diagram
flowchart TD
DS[DataSource 감지] --> F[SqlSessionFactoryBean으로 SqlSessionFactory 생성]
F --> T[SqlSessionTemplate 등록]
T --> M["@Mapper 인터페이스 스캔"]
M --> B[매퍼를 빈으로 등록]
B --> S[서비스가 매퍼를 주입받아 사용]
Y["application.yml의 mybatis 설정"] -.-> F

## practice
- `application.yml`에 `mybatis.mapper-locations`로 XML 위치를, `map-underscore-to-camel-case`로 이름 변환을 정한다.
- XML에 적은 구문을 찾지 못하는 것 같으면 `mybatis.mapper-locations` 설정부터 확인한다.
- 매퍼는 `@Mapper`를 붙이거나 `@MapperScan`으로 등록한다. 매퍼를 `@Bean`으로 하나라도 직접 등록하면 자동 스캔이 시작되지 않아 다른 매퍼가 사라질 수 있다.
- 자동 구성을 조금만 바꿀 때는 `ConfigurationCustomizer` 빈을 쓰고, 데이터소스가 여러 개일 때 수동 설정으로 넘어간다.
- starter 의존성 버전은 문서의 버전 요구사항 표에서 Spring Boot·Java 버전과 맞는지 확인한다.

## interview
- **Q. MyBatis starter가 자동으로 해 주는 일은?**
  - DataSource를 감지해 SqlSessionFactory와 SqlSessionTemplate을 만들고, `@Mapper` 인터페이스를 스캔해 빈으로 등록한다.
- **Q. `@Mapper`와 `@MapperScan`은 어떻게 다른가요?**
  - `@Mapper`는 인터페이스마다 붙이는 표시로 자동 스캔의 기본 대상이다. `@MapperScan`은 패키지나 다른 어노테이션·마커 인터페이스 기준으로 스캔 범위를 직접 정한다.
- **Q. 데이터소스가 여러 개면 어떻게 하나요?**
  - SqlSessionFactoryBean을 직접 만들고, 자동 구성이 해 주던 SpringBootVFS 지정 같은 일을 직접 챙긴다.

## example

```yaml
# application.yml
mybatis:
  mapper-locations: classpath:mapper/**/*.xml
  type-aliases-package: com.example.domain
  configuration:
    map-underscore-to-camel-case: true
    default-fetch-size: 100
```

---
name: Testcontainers 통합 테스트
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-boot/reference/testing/testcontainers.html
ncs: 2001040316_21v5, 2001040321_21v5, 2001040317_21v5
prereq: 스프링 부트 테스트 (@SpringBootTest·@WebMvcTest), Docker Compose 서비스 정의
---

## summary

Testcontainers는 테스트를 실행할 때 Docker로 실제 DB(MySQL 등)를 띄워 준다. H2 같은 대체 DB가 아니라 운영과 같은 DB로 SQL을 검증한다.

## body

## 핵심
- Docker가 실행 중이어야 한다.
- Boot 3.1부터 `@ServiceConnection`을 붙이면 컨테이너 주소·계정이 데이터소스 설정에 자동으로 연결된다. 예전에는 `@DynamicPropertySource`로 직접 넣었다.
- 컨테이너를 `static`으로 두면 테스트 클래스 안에서 한 번만 띄운다. 여러 클래스가 공유하는 싱글톤 컨테이너로 만들면 더 빠르다.
- Flyway 마이그레이션도 테스트 시작 시 그대로 적용된다.

## 주의
- H2로 테스트하면 MySQL 전용 문법(ENUM, JSON, ON DUPLICATE KEY)에서 운영과 다르게 동작할 수 있으니 주의한다.
- 컨테이너 이미지는 운영 DB 버전과 맞추기를 권한다(`mysql:8.4`).
- 처음 실행할 때 이미지를 내려받아 오래 걸린다. CI에서는 이미지 캐시를 고려하는 편이 좋다.

## summary-beginner

Testcontainers는 테스트할 때만 잠깐 진짜 데이터베이스를 빌려 오는 도구예요. Docker라는 상자 안에 MySQL 같은 서비스를 띄워 두고, 테스트가 그 진짜 서비스와 대화하게 해 줘요.

## summary-junior

Testcontainers는 JUnit과 통합되어 테스트 전에 Docker 컨테이너를 띄운다. `@Testcontainers`와 static 필드의 `@Container`, 그리고 `@ServiceConnection`으로 컨테이너 접속 정보를 스프링 설정에 연결한다.

## summary-senior

가짜 대신 실제 백엔드 서비스로 통합 테스트를 하는 대신 Docker 의존과 컨테이너 생명주기 관리 부담을 진다. 특히 캐시된 스프링 컨텍스트보다 컨테이너가 먼저 멈추지 않게 관리 방식을 골라야 한다.

## body-beginner

요리 대회 연습을 할 때 장난감 부엌이 아니라 진짜 부엌을 잠깐 빌려 쓰면 실전과 똑같이 연습할 수 있죠. Testcontainers는 테스트할 때 진짜 데이터베이스를 잠깐 빌려 오는 도구예요. 테스트가 시작되면 상자(컨테이너)를 열어 MySQL 같은 서비스를 켜고, 테스트가 끝나면 상자를 닫아요.

이렇게 하면 "내 컴퓨터에서는 되는데 실제 DB에서는 안 되는" 문제를 미리 찾을 수 있어요.

## 용어
- Docker: 프로그램을 상자(컨테이너)에 담아 어디서나 똑같이 실행하게 해 주는 도구예요.
- 컨테이너: Docker가 띄운 작은 실행 환경이에요. 안에서 데이터베이스 같은 서비스가 돌아가요.
- 이미지: 컨테이너를 만드는 설계도예요. `mysql:8.4`처럼 이름과 버전으로 불러요.
- 통합 테스트: 실제 서비스와 연결해서 여러 부분을 함께 확인하는 테스트예요.

## 언제 보게 되나요
테스트 클래스 위에 `@Testcontainers`가 붙어 있거나, 필드에 `@Container`·`@ServiceConnection`이 보이면 이 도구로 실제 DB를 띄우는 테스트예요.

## body-junior

## 핵심
- `@Testcontainers`는 일반 JUnit 테스트에도, `@SpringBootTest`와 함께도 쓸 수 있다. 컨테이너는 static 필드에 `@Container`로 선언한다.
- 컨테이너에 `@ServiceConnection`을 붙이면 스프링 부트가 `ConnectionDetails` 빈을 자동으로 만들어 자동 구성에 넘기고, 연결 관련 설정 속성을 덮어쓴다. `spring-boot-testcontainers` 모듈을 테스트 의존성으로 추가해야 한다.
- 서비스 연결 없이 쓰려면 `@DynamicPropertySource` 메서드에서 컨테이너가 알려 주는 접속 정보를 속성으로 직접 넣는다. 예제의 MySQL 컨테이너라면 `registry.add("spring.datasource.url", mysql::getJdbcUrl)`처럼 쓴다.
- 컨테이너를 `@TestConfiguration` 안의 `@Bean`으로 정의해 스프링 빈으로 관리할 수도 있다.

## 순서
1. JUnit 확장이 테스트 실행 전에 컨테이너를 띄운다.
2. 스프링이 컨테이너 정보로 연결 정보를 만든다(`@ServiceConnection` 또는 `@DynamicPropertySource`).
3. 애플리케이션 컨텍스트가 그 연결 정보로 빈을 만든다.
4. JUnit 확장을 쓰면 static 필드는 테스트 클래스가 끝난 뒤, non-static 필드는 테스트 메서드마다 컨테이너가 멈춘다.

컨테이너가 먼저 떠 있어야 접속 주소를 알 수 있으므로 1이 컨텍스트 생성보다 앞선다.

## 주의
- 연결 정보는 기본으로 Docker 이미지 이름의 저장소 부분으로 찾는다. `GenericContainer`는 어떤 이미지인지 알 수 없으므로 `@ServiceConnection(name = "redis")`처럼 이름을 알려 줘야 한다.

## body-senior

## 설계 의도
스프링 부트는 Testcontainers 컨테이너를 빈으로 관리하거나, `ContainerConnectionDetailsFactory`가 컨테이너 타입·이미지 이름으로 `ConnectionDetails` 빈을 만들게 해서 접속 설정을 코드에서 지웠다. 연결 속성을 하나씩 옮겨 적는 `@DynamicPropertySource`보다 선언이 짧지만, 지원하는 팩토리가 있는 서비스에서만 자동으로 된다.

## 관리 방식 고르기
- JUnit 확장(`@Testcontainers`·`@Container`): 가장 간단하지만 컨테이너가 테스트 클래스나 메서드가 끝나면 멈춘다.
- 스프링 빈(`@TestConfiguration`의 `@Bean`) 또는 `@ImportTestcontainers`: 컨테이너 수명이 애플리케이션 컨텍스트를 따른다.
- 흔한 패턴은 컨테이너를 인터페이스의 static 필드로 선언하고 `@ImportTestcontainers(MyContainers.class)`로 가져오는 것이다.

## 위험
- 스프링 TestContext 프레임워크는 같은 설정의 컨텍스트를 캐시해 다른 테스트에 재사용한다. JUnit 확장이 이미 멈춘 컨테이너에 기대는 빈이 캐시에 남아 있으면 뒤 테스트나 빈 소멸 콜백이 실패할 수 있다.
- 컨테이너를 빈으로 관리하지 않으면 빈과 컨테이너의 종료 순서가 보장되지 않아 연결이 끊겨 예외가 날 수 있다. 컨텍스트를 캐시하는 동안 계속 써야 한다면 빈으로 관리하거나 `@ImportTestcontainers`를 쓴다.

## example

```java
@SpringBootTest
@Testcontainers
class ConceptMapperTest {

    @Container
    @ServiceConnection                       // Boot 3.1+: 데이터소스 자동 연결
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4");

    @Autowired ConceptMapper conceptMapper;

    @Test
    void 공개된_카드만_검색한다() {
        List<Concept> result = conceptMapper.search("트랜잭션", null);
        assertThat(result).allMatch(c -> c.status() == Status.PUBLISHED);
    }
}
```

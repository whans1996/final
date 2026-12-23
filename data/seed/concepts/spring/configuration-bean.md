---
name: @Configuration과 @Bean
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/core/beans/java/bean-annotation.html
prereq: IoC 컨테이너와 빈, 컴포넌트 스캔과 스테레오타입
---

## summary

@Configuration 클래스 안의 @Bean 메서드는 반환한 객체를 빈으로 등록한다. 직접 만든 클래스가 아니라 라이브러리 객체를 빈으로 쓰거나 생성 과정을 코드로 제어할 때 쓴다.

## body

## 핵심
- 컴포넌트 스캔은 내가 만든 클래스에, `@Bean`은 외부 라이브러리 객체(예: `PasswordEncoder`, `RestClient`)에 주로 쓴다.
- 메서드 이름이 기본 빈 이름이 된다.
- `@Configuration` 클래스에서 다른 `@Bean` 메서드를 호출해도 같은 싱글톤 빈이 반환된다.

## 주의
같은 타입 빈이 둘 이상이면 주입할 때 모호해진다. `@Primary`나 `@Qualifier`로 고른다.

## summary-beginner

`@Bean`은 스프링에게 "이 물건은 내가 직접 만들어 줄 테니 맡아서 관리해 줘"라고 건네는 방법이에요. 메서드가 만든 객체가 그대로 빈이 돼요.

## summary-junior

`@Configuration`이나 `@Component` 클래스의 메서드에 `@Bean`을 붙이면, 반환 타입의 빈 정의가 `ApplicationContext`에 등록된다. 빈 이름은 기본으로 메서드 이름이다.

## summary-senior

`@Bean` 메서드는 객체 생성 과정을 자바 코드로 직접 제어하게 해 준다. 대신 반환 타입을 넓게 선언하면 컨테이너가 실제 타입을 늦게 알게 되어 타입 매칭이 흔들릴 수 있다.

## body-beginner

빵집을 떠올려 보세요. 대부분의 빵은 가게가 정해진 방식대로 굽지만, 손님이 "이건 제가 직접 만든 케이크예요, 진열해 주세요"라고 맡길 수도 있어요. 컴포넌트 스캔이 가게가 알아서 굽는 빵이라면, `@Bean`은 내가 직접 만든 객체를 스프링에게 맡기는 방법이에요.

## 용어
- 빈: 스프링이 관리하는 객체예요.
- `@Configuration`: 빈을 만드는 메서드들을 모아 두는 설정 클래스라는 표시예요.
- `@Bean`: "이 메서드가 돌려주는 객체를 빈으로 등록해 줘"라는 표시예요.
- `ApplicationContext`: 빈을 담아 관리하는 스프링 컨테이너예요.

## 언제 보게 되나
설정 클래스 안에 `@Bean`이 붙은 메서드가 여러 개 있고, 각 메서드가 `new`로 객체를 만들어 돌려주는 코드를 자주 보게 돼요. 메서드 이름이 곧 빈 이름이 된다는 것만 먼저 기억해 두세요.

## body-junior

## 핵심
- `@Bean`은 `@Configuration` 클래스나 `@Component` 클래스 안에서 쓸 수 있다.
- 빈 이름은 기본으로 메서드 이름이다. `@Bean(name = ...)`으로 바꾸고, 문자열 배열을 주면 별칭 여러 개가 된다.
- 기본 스코프는 singleton이고 `@Scope`로 바꾼다. 스코프 프록시가 필요하면 `proxyMode`(`TARGET_CLASS`·`INTERFACES`·`NO`)를 준다.
- `@Description`으로 빈 설명을 달 수 있다. JMX 등으로 모니터링할 때 유용하다.

## 의존성과 생명주기
- `@Bean` 메서드의 파라미터가 그 빈을 만드는 데 필요한 의존성이다. 해석 방식은 생성자 주입과 거의 같다.
- `@PostConstruct`·`@PreDestroy`, `InitializingBean`·`DisposableBean`·`Lifecycle`, `*Aware` 인터페이스를 모두 지원한다.
- `@Bean(initMethod = ..., destroyMethod = ...)`로 초기화·소멸 메서드를 지정할 수 있다. 직접 자바 코드로 만드는 것이니 생성 중에 초기화 메서드를 바로 불러도 된다.

## 주의
public `close`나 `shutdown` 메서드가 있는 빈은 자동으로 소멸 콜백에 등록된다. JNDI로 얻은 자원처럼 수명이 앱 밖에서 관리되는 객체, 특히 `DataSource`는 `@Bean(destroyMethod = "")`로 이를 끈다.

## body-senior

## 설계 의도
- `@Bean`은 XML `<bean>` 선언을 자바 메서드로 옮긴 것이라, 생성 과정 전체를 코드로 표현할 수 있다. 자바로 직접 다루므로 모든 것을 컨테이너 생명주기에 맡길 필요도 없다.
- 인터페이스의 default 메서드에도 빈을 정의할 수 있어, 여러 인터페이스를 구현하는 방식으로 설정을 조합할 수 있다.

## 반환 타입 고르는 기준
- 반환 타입을 인터페이스로 선언하면 컨테이너는 싱글톤이 만들어지기 전까지 그 인터페이스 타입만 안다.
- 지연되지 않은 싱글톤은 선언 순서대로 만들어지므로, 구현 타입(`@Autowired TransferServiceImpl`)으로 찾는 주입은 시점에 따라 결과가 달라질 수 있다.
- 항상 서비스 인터페이스로만 참조한다면 인터페이스 반환도 괜찮다. 여러 인터페이스를 구현하거나 구현 타입으로 참조될 수 있다면 가능한 한 구체적인 타입을 반환한다.

## 다른 선택지
- JNDI 자원은 `JndiObjectFactoryBean`보다 `JndiTemplate`·`JndiLocatorDelegate`로 직접 조회한다. `FactoryBean` 타입을 반환하게 되면 다른 `@Bean` 메서드에서 참조하기 어려워진다.
- Spring Framework 7.0부터는 `ConfigurationBeanNameGenerator`(예: `FullyQualifiedConfigurationBeanNameGenerator`)로 기본 이름 규칙을 바꿀 수 있다.

## example

```java
@Configuration
public class SecurityBeans {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

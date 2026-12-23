---
name: IoC 컨테이너와 빈
category: spring
difficulty: BEGINNER
reference: https://docs.spring.io/spring-framework/reference/core/beans/basics.html
---

## summary

스프링 IoC 컨테이너(`ApplicationContext`)는 설정 메타데이터를 읽어 애플리케이션을 이루는 객체인 빈을 만들고 설정하고 서로 조립한다. 코드는 필요한 의존성을 메타데이터로 선언하기만 하면 된다.

## body

## 핵심
- `ApplicationContext`가 빈을 만들고, 의존 관계를 연결하고, 생명주기를 관리한다.
- 빈은 서비스, 저장소(DAO), 웹 컨트롤러처럼 애플리케이션을 실제로 이루는 객체다.

## AI 코드에서 보이는 모습
컴포넌트 클래스에 단 애너테이션(`@Service` 같은)과 `@Configuration` 클래스의 `@Bean` 메서드가 모두 빈을 정의하는 설정 메타데이터다.

## 주의
주문 한 건 같은 세밀한 도메인 객체는 보통 빈으로 등록하지 않는다. 그런 객체는 저장소와 비즈니스 로직이 만들고 불러온다.

## summary-beginner

IoC 컨테이너는 설명서(설정 메타데이터)를 읽고 내 애플리케이션의 객체를 대신 만들어 서로 연결해 주는 곳이에요. 이 컨테이너가 만들고 조립하는 객체들을 빈이라고 불러요.

## summary-junior

`ApplicationContext`가 IoC 컨테이너다. 설정 메타데이터(`@Service` 같은 애너테이션, `@Configuration` 클래스의 `@Bean` 메서드, XML)를 읽어 빈을 만들고 설정하고 서로 연결한다.

## summary-senior

IoC 컨테이너는 설정 메타데이터를 쓰는 형식과 완전히 분리되어 애너테이션·Java·XML 설정을 섞어 쓸 수 있고, 애플리케이션 코드가 `getBean()`을 부르지 않으면 스프링 API에 의존하지 않는다. 대신 의존성은 자동 주입 애너테이션 같은 메타데이터로 선언한다.

## body-beginner

처음에는 식당 주방에 빗대어 생각하면 쉬워요. 요리사(내 클래스)가 재료를 직접 사 오지 않고 주방 관리자(컨테이너)가 준비해 둔 재료로 요리만 한다고 떠올려 보세요. 스프링에서는 컨테이너가 설정 메타데이터를 읽고 객체를 만들어 서로 연결해 줘요.

## 용어
- IoC 컨테이너: `ApplicationContext`라는 인터페이스가 나타내는 것으로, 빈을 만들고 설정하고 조립하는 일을 맡아요.
- 빈(Bean): 컨테이너가 만들어 관리하는 객체예요. 서비스, 저장소(DAO), 웹 컨트롤러 같은 객체를 보통 빈으로 정의해요.
- 설정 메타데이터: 컨테이너에게 무엇을 만들고 설정하고 조립할지 알려 주는 정보예요. 애너테이션을 단 클래스, 설정 클래스, XML 파일로 쓸 수 있어요.

## 언제 보게 되나요
스프링 부트 프로젝트에서는 실행할 때 컨테이너가 자동으로 만들어지기 때문에 직접 만들 일이 거의 없어요. 대신 애너테이션을 단 컴포넌트 클래스나 자동 주입 애너테이션처럼 의존성을 메타데이터로 선언한 코드를 보면, 그 객체는 컨테이너가 넣어 준다고 이해하면 돼요.

## body-junior

## 핵심
- `org.springframework.context.ApplicationContext` 인터페이스가 IoC 컨테이너를 나타낸다. 빈을 생성(instantiate)하고, 설정(configure)하고, 서로 조립(assemble)한다.
- 컨테이너는 설정 메타데이터를 읽어 무엇을 만들지 안다. 컴포넌트 클래스에 단 애너테이션, `@Configuration` 클래스의 `@Bean` 메서드, XML·Groovy 파일이 모두 메타데이터다.
- `@Configuration` 클래스 안의 `@Bean` 메서드 하나가 빈 정의 하나에 대응한다.
- 독립 실행 애플리케이션에서는 `AnnotationConfigApplicationContext` 등을 직접 만들지만, 스프링 부트는 관례에 따라 컨텍스트를 알아서 띄운다.

## 순서
1. 애플리케이션 클래스와 설정 메타데이터가 컨테이너에 주어진다.
2. 컨테이너가 빈 정의를 읽고 객체를 만들고 설정한다.
3. 빈 사이의 의존 관계를 연결한다.
4. `ApplicationContext`가 만들어지고 초기화가 끝나면 바로 실행할 수 있는 애플리케이션이 된다.

메타데이터가 먼저인 이유는 컨테이너가 그 설명서 없이는 무엇을 무엇에 연결할지 알 수 없기 때문이다.

## 주의
- `context.getBean(...)`으로 빈을 꺼낼 수는 있지만, 애플리케이션 코드에서는 호출하지 않는 것이 이상적이다. 대신 자동 주입(autowiring) 애너테이션 같은 메타데이터로 의존성을 선언한다.
- 주문 한 건 같은 세밀한 도메인 객체는 보통 컨테이너에 등록하지 않는다. 그런 객체는 저장소와 비즈니스 로직이 만들고 불러온다.

## body-senior

## 설계 의도
스프링 IoC 컨테이너는 설정 메타데이터가 어떤 형식으로 쓰였는지와 완전히 분리되어 있다. 그래서 애너테이션 기반 설정, Java 기반 설정(`@Configuration`·`@Bean`·`@Import`·`@DependsOn`), XML, Groovy를 한 애플리케이션에서 함께 쓸 수 있고, `GenericApplicationContext`에 `XmlBeanDefinitionReader` 같은 리더를 여러 개 붙여 서로 다른 출처의 빈 정의를 섞을 수도 있다. 또 코드가 `getBean()`을 전혀 부르지 않으면 스프링 API에 의존하지 않게 된다는 점이 주입 방식을 택한 핵심 이유다.

## 선택지와 기준
- 애너테이션 기반 설정은 애플리케이션의 컴포넌트 클래스 자체에 메타데이터를 단다.
- Java 기반 설정은 `@Configuration` 클래스를 써서 애플리케이션 클래스 바깥에서 빈을 정의한다.

## 위험
- XML 설정을 나눌 때 `../`로 상위 디렉터리를 가리키는 상대 경로는 권장되지 않는다. 특히 `classpath:` URL에서는 클래스패스 구성이 바뀌면 다른 디렉터리를 고를 수 있다.
- 절대 경로를 쓰면 설정이 특정 위치에 묶이므로, `${…}` 플레이스홀더로 한 단계 간접화하는 편이 낫다.

## diagram
flowchart TD
A[설정·애너테이션] --> B[IoC 컨테이너]
B --> C[빈 생성]
C --> D[의존성 연결]
D --> E[(빈 저장소)]
E --> F[필요한 곳에 주입]

## practice
- `@Service`·`@Component`를 붙이면 컨테이너가 빈으로 등록한다. 직접 `new`로 만든 객체는 빈이 아니다.
- 외부 라이브러리 객체는 `@Configuration` 클래스의 `@Bean` 메서드로 등록한다.
- 빈이 안 만들어지면 컴포넌트 스캔 범위(패키지)와 애너테이션 누락부터 확인한다.
- 같은 타입 빈이 둘이면 `@Primary`나 이름으로 고른다.

## interview
- **Q. IoC란 무엇인가요?**
  - 객체 생성과 연결의 제어권을 코드가 아니라 컨테이너가 가지는 것이다.
- **Q. 빈이란?**
  - 스프링 컨테이너가 만들고 관리하는 객체다. 기본은 하나만 만들어 공유하는 싱글톤이다.
- **Q. ApplicationContext와 BeanFactory의 차이는?**
  - ApplicationContext가 BeanFactory에 이벤트, 메시지, 환경 설정 같은 기능을 더한 것이다. 보통 ApplicationContext를 쓴다.

## example

```java
@Service
public class GreetingService {
    public String greet(String name) {
        return "안녕하세요, " + name;
    }
}
```

```java
// 직접 new 하지 않고 컨테이너에서 받는다
@RestController
public class GreetingController {
    private final GreetingService greetingService;

    public GreetingController(GreetingService greetingService) {
        this.greetingService = greetingService;
    }
}
```

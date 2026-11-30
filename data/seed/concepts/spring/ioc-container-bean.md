---
name: IoC 컨테이너와 빈
category: spring
difficulty: BEGINNER
reference: https://docs.spring.io/spring-framework/reference/core/beans/basics.html
---

## summary

스프링은 객체를 직접 new 하지 않고 컨테이너가 만들어 관리한다. 컨테이너가 관리하는 객체를 빈(Bean)이라 부르고, 객체 생성의 제어권이 개발자에서 프레임워크로 넘어간 것을 제어의 역전(IoC)이라 한다.

## body

## 핵심
- `ApplicationContext`가 빈을 만들고, 의존 관계를 연결하고, 생명주기를 관리한다.
- 기본적으로 빈은 애플리케이션에 하나만 만들어지는 싱글톤이다.

## AI 코드에서 보이는 모습
`@Service`, `@Repository`, `@Controller`, `@Configuration`의 `@Bean` 메서드가 모두 빈을 등록하는 방법이다.

## 주의
싱글톤 빈은 여러 요청이 동시에 쓴다. 빈 필드에 요청별 상태(현재 사용자 등)를 저장하면 요청끼리 섞인다.

## summary-beginner

IoC 컨테이너는 스프링이 객체를 대신 만들어 보관하고 필요한 곳에 넣어 주는 창고 관리자 같은 존재예요. 그 창고가 맡아 관리하는 객체를 빈이라고 불러요.

## summary-junior

`ApplicationContext`가 IoC 컨테이너다. 설정 메타데이터(`@Service` 같은 애너테이션, `@Configuration` 클래스의 `@Bean` 메서드, XML)를 읽어 빈을 만들고 설정하고 서로 연결한다.

## summary-senior

컨테이너를 설정 형식과 분리해 애너테이션·Java·XML 설정을 섞어 쓸 수 있게 했고, 코드는 `getBean` 없이 주입만 받아 스프링 API에 묶이지 않는다. 대신 객체 조립 과정은 설정을 따라가야 보인다.

## body-beginner

식당 주방을 떠올려 보세요. 요리사가 재료를 직접 사러 가지 않고, 주방 관리자가 미리 준비해 둔 재료를 받아서 요리만 해요. 스프링에서는 IoC 컨테이너가 이 주방 관리자 역할을 해요. 내 클래스는 "이런 객체가 필요해요"라고 적어 두기만 하고, 실제로 만들어 건네는 일은 컨테이너가 해요.

## 용어
- IoC(제어의 역전): 객체를 만드는 주도권이 내 코드에서 프레임워크로 넘어간 것을 말해요.
- 빈(Bean): 컨테이너가 만들고 관리하는 객체예요. 서비스, 저장소(DAO), 웹 컨트롤러 같은 것들이 보통 빈이 돼요.
- 설정 메타데이터: 컨테이너에게 "무엇을 어떻게 만들고 연결할지" 알려 주는 설명서예요. 애너테이션, 설정 클래스, XML 파일로 쓸 수 있어요.

## 언제 보게 되나요
스프링 부트 프로젝트에서는 실행할 때 컨테이너가 자동으로 만들어지기 때문에 직접 만들 일이 거의 없어요. 대신 `@Service`가 붙은 클래스나, 생성자 파라미터로 다른 객체를 받는 코드를 보면 "아, 이건 컨테이너가 넣어 주는구나" 하고 이해하면 돼요.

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
- `context.getBean(...)`으로 빈을 꺼낼 수는 있지만, 애플리케이션 코드에서는 호출하지 않는 것이 이상적이다. 생성자 주입 같은 메타데이터로 의존성을 선언한다.
- 주문 한 건 같은 세밀한 도메인 객체는 보통 컨테이너에 등록하지 않는다. 그런 객체는 저장소와 비즈니스 로직이 만들고 불러온다.

## body-senior

## 설계 의도
스프링 IoC 컨테이너는 설정 메타데이터가 어떤 형식으로 쓰였는지와 완전히 분리되어 있다. 그래서 애너테이션 기반 설정, Java 기반 설정(`@Configuration`·`@Bean`·`@Import`·`@DependsOn`), XML, Groovy를 한 애플리케이션에서 함께 쓸 수 있고, `GenericApplicationContext`에 `XmlBeanDefinitionReader` 같은 리더를 여러 개 붙여 서로 다른 출처의 빈 정의를 섞을 수도 있다. 또 코드가 `getBean()`을 전혀 부르지 않으면 스프링 API에 의존하지 않게 된다는 점이 주입 방식을 택한 핵심 이유다.

## 선택지와 기준
- 컴포넌트 클래스에 애너테이션을 다는 방식은 클래스와 정의가 한곳에 있어 간단하다.
- `@Configuration` 클래스에서 `@Bean`으로 정의하면 빈 정의를 애플리케이션 클래스 밖에 둔다. 고칠 수 없는 외부 라이브러리 객체를 등록할 때 보통 이쪽을 고른다.

## 위험
- XML 설정을 나눌 때 `../`로 상위 디렉터리를 가리키는 상대 경로는 권장되지 않는다. 특히 `classpath:` URL에서는 클래스패스 구성이 바뀌면 다른 디렉터리를 고를 수 있다.
- 절대 경로를 쓰면 설정이 특정 위치에 묶이므로, `${…}` 플레이스홀더로 한 단계 간접화하는 편이 낫다.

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

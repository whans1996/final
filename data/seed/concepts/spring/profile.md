---
name: 프로파일 (@Profile)
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/core/beans/environment.html
prereq: @Configuration과 @Bean
ncs: 2001020211_23v6, 2001020214_23v6
---

## summary

프로파일은 실행 환경(local, test, prod 등)에 따라 다른 빈과 설정을 활성화하는 기능이다.

## body

## 핵심
- `@Profile("local")`이 붙은 빈은 그 프로파일이 활성일 때만 등록된다.
- 스프링 부트는 `application-{프로파일}.yml`을 함께 읽는다.
- `spring.profiles.active`(실행 인자, 환경변수)로 켠다.

## AI 코드에서 보이는 모습
개발용 Mock 구현과 운영용 실제 구현을 프로파일로 나누는 패턴이 많다.

## 주의
운영 설정 파일에 비밀번호나 API 키를 직접 쓰지 말고 환경변수로 받는다.

## summary-beginner

프로파일은 상황에 따라 갈아 끼우는 옷장 같은 기능이에요. "개발용"을 켜면 연습용 부품이, "운영용"을 켜면 진짜 부품이 등록되도록 미리 나눠 둘 수 있어요.

## summary-junior

`@Profile("production")`이 붙은 클래스나 `@Bean` 메서드는 그 프로파일이 활성일 때만 등록된다. 활성화는 `spring.profiles.active` 속성이나 `Environment`의 `setActiveProfiles()`로 한다.

## summary-senior

환경별 빈 차이를 시스템 변수와 XML import 조합 대신 컨테이너 기능으로 옮겼다. 설정은 한곳에 모이지만, 프로파일을 켜지 않으면 필요한 빈이 아예 없어 시작 단계에서 실패할 수 있다.

## body-beginner

여행 가방을 싼다고 생각해 보세요. 바다에 갈 때는 수영복을, 산에 갈 때는 등산화를 넣죠. 가방(애플리케이션)은 같지만 어디로 가느냐(실행 환경)에 따라 넣는 물건이 달라져요. 프로파일은 이렇게 "이 환경에서는 이 부품을 쓴다"를 미리 이름표로 정해 두는 기능이에요.

예를 들어 내 컴퓨터에서 개발할 때는 메모리 안에서만 도는 가짜 데이터베이스를 쓰고, 실제 서버에서는 진짜 데이터베이스에 연결하게 나눌 수 있어요.

## 용어
- 프로파일: 환경마다 묶어 둔 빈 정의 그룹의 이름이에요. `development`, `production`처럼 지어요.
- 활성(active) 프로파일: 지금 켜져 있는 프로파일이에요. 여러 개를 동시에 켤 수도 있어요.
- 기본(default) 프로파일: 아무 프로파일도 켜지 않았을 때 적용되는 프로파일이에요. 이름이 `default`예요.

## 언제 보게 되나요
AI가 만든 설정 클래스에서 `@Profile("local")` 같은 줄을 보거나, 실행 명령에 `spring.profiles.active`가 들어 있으면 프로파일을 쓰고 있는 거예요.

## body-junior

## 핵심
- `@Profile`은 지정한 프로파일 중 하나 이상이 활성일 때만 그 컴포넌트를 등록 대상으로 만든다. 클래스에도, `@Bean` 메서드에도 붙일 수 있다.
- `@Configuration` 클래스에 붙이면 그 안의 모든 `@Bean` 메서드와 `@Import`가 함께 건너뛰어진다.
- `@Profile({"p1", "!p2"})`는 p1이 활성이거나 p2가 비활성이면 등록된다. 식에는 `!`·`&`·`|`를 쓸 수 있다.

## 순서
1. 실행 전에 활성 프로파일을 정한다. `spring.profiles.active`는 시스템 환경변수, JVM 시스템 속성(`-Dspring.profiles.active="profile1,profile2"`), web.xml 서블릿 컨텍스트 파라미터, JNDI로 줄 수 있다. 통합 테스트에서는 `@ActiveProfiles`를 쓴다.
2. 컨테이너가 빈 정의를 읽으면서 `@Profile` 조건을 확인한다.
3. 조건이 맞는 빈만 등록한다. 아무 프로파일도 켜지 않았다면 `default` 프로파일의 빈이 쓰인다.

활성 프로파일이 먼저 정해져야 등록 여부를 판단할 수 있다. 그래서 프로파일을 켜지 않고 실행하면 `NoSuchBeanDefinitionException`이 날 수 있다.

## 주의
- 어떤 프로파일이든 하나라도 켜면 `default` 프로파일은 적용되지 않는다.
- 같은 빈을 프로파일별로 나눌 때는 메서드 이름을 다르게 짓고 `@Bean("dataSource")`처럼 빈 이름을 같게 준다.

## body-senior

## 설계 의도
예전에는 환경별 설정을 시스템 환경변수와 `${placeholder}`가 든 XML `<import/>`를 조합해 갈아 끼웠다. 빈 정의 프로파일은 이 문제를 핵심 컨테이너 기능으로 끌어들여, "상황 A에서는 이 빈 묶음, 상황 B에서는 저 묶음"을 선언으로 표현하게 했다. `Environment`가 활성·기본 프로파일을 판단하는 책임을 진다.

## 선택지와 기준
- 클래스 단위 `@Profile`은 설정 묶음 전체를 바꿀 때, 메서드 단위는 빈 하나의 변형만 바꿀 때 알맞다.
- `@Profile("production")`을 메타 애너테이션으로 써서 `@Production` 같은 합성 애너테이션을 만들 수 있다.
- XML 프로파일은 프로파일 식을 지원하지 않는다. `!`로 부정하거나 `<beans profile>`을 중첩해 AND를 표현한다.
- 기본 프로파일 이름은 `setDefaultProfiles()`나 `spring.profiles.default`로 바꿀 수 있다.

## 위험
- 이름이 같은 `@Bean` 메서드를 오버로딩하면 `@Profile` 조건을 모든 오버로드에 일관되게 달아야 한다. 어긋나면 첫 선언의 조건만 의미가 있어서, 인자 시그니처로 변형을 고르는 용도로는 쓸 수 없다.

## example

```java
@Configuration
public class MailConfig {

    @Bean
    @Profile("local")
    public MailSender fakeMailSender() {
        return new LoggingMailSender();
    }

    @Bean
    @Profile("prod")
    public MailSender smtpMailSender() {
        return new SmtpMailSender();
    }
}
```

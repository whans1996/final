---
name: 스프링 부트 자동 구성
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-boot/reference/using/auto-configuration.html
prereq: @Configuration과 @Bean, 컴포넌트 스캔과 스테레오타입
---

## summary

자동 구성(Auto-configuration)은 클래스패스에 있는 라이브러리와 설정값을 보고 필요한 빈을 스프링 부트가 알아서 등록해 주는 기능이다.

## body

## 핵심
- 예: HSQLDB가 클래스패스에 있고 DB 연결 빈을 직접 정의하지 않았다면 메모리 DB가 자동으로 구성된다.
- 자동 구성은 "내가 같은 빈을 직접 정의하지 않았을 때만" 동작한다(조건부 등록). 직접 정의하면 그쪽이 우선한다.
- 원치 않는 자동 구성 클래스는 `@SpringBootApplication`의 `exclude` 속성으로 끈다.

## 주의
- 어떤 자동 구성이 왜 적용됐는지 알려면 `--debug`로 실행해 콘솔에 찍히는 조건 평가 보고서를 본다.
- `@SpringBootApplication`이나 `@EnableAutoConfiguration`은 둘 중 하나만, 주 `@Configuration` 클래스에 한 번만 붙인다.
- 자동 구성 클래스에서 공개 API로 보는 것은 클래스 이름뿐이다. 안쪽의 중첩 설정 클래스나 빈 메서드는 내부용이라 직접 쓰지 않는다.

## summary-beginner

자동 구성은 이사 갈 때 짐을 보고 알아서 가구를 배치해 주는 도우미 같아요. 추가한 라이브러리를 보고 스프링 부트가 필요한 설정을 대신 만들어 줘요.

## summary-junior

`@SpringBootApplication`(또는 `@EnableAutoConfiguration`)을 붙이면 Boot가 클래스패스의 jar를 보고 빈을 구성한다. 원치 않는 구성은 `exclude`·`excludeName`이나 `spring.autoconfigure.exclude`로 끈다.

## summary-senior

자동 구성은 비침투적이라 내 빈을 정의하면 해당 부분이 물러난다. 대신 공개 API로 보장되는 것은 자동 구성 클래스 이름뿐이고, 안쪽 설정 클래스와 빈 메서드는 내부용이다.

## body-beginner

이사를 도와주는 사람을 떠올려 보세요. 침대와 책상이 들어오는 걸 보고 "여기는 침실이겠구나" 하고 알아서 배치해 줘요. 내가 직접 놓은 가구가 있으면 그 자리는 건드리지 않아요. 스프링 부트의 자동 구성도 이렇게 내가 추가한 라이브러리를 보고 필요한 설정을 대신 만들어 줘요.

## 용어
- 클래스패스: 내가 추가한 jar 의존성이 올라가는 자리로, 자동 구성은 여기에 무엇이 있는지 보고 움직여요.
- `DataSource`: DB 연결을 맡는 빈이에요. 내가 직접 만들면 Boot가 준비한 기본 내장 DB 지원은 물러나요.
- `@SpringBootApplication`: 메인 클래스에 붙는 애너테이션으로, 자동 구성을 켜는 역할도 해요.

## 언제 보게 되나
- 예를 들어 HSQLDB가 클래스패스에 있고 DB 연결 빈을 직접 만들지 않았다면, Boot가 메모리 DB를 알아서 구성해요.
- 메인 클래스에 `@SpringBootApplication`이 붙어 있다면 그 앱은 자동 구성을 켜 둔 거예요.

궁금하면 앱을 `--debug`로 실행해 보세요. 어떤 자동 구성이 왜 적용됐는지 콘솔에 보고서가 찍혀요.

## body-junior

## 핵심
- 자동 구성은 `@Configuration` 클래스 하나에 `@EnableAutoConfiguration`이나 `@SpringBootApplication`을 붙여야 켜진다. 둘 중 하나만, 주 설정 클래스에 한 번만 붙인다.
- 내 `DataSource` 빈을 추가하면 기본 내장 DB 지원이 물러난다.
- 엔티티·Spring Data 리포지토리 같은 것은 기본 자동 구성 패키지에서 찾으며, 이 패키지는 `@EnableAutoConfiguration`(직접 붙였거나 `@SpringBootApplication`에 들어 있는 것)이 정한다. 다른 패키지는 `@AutoConfigurationPackage`로 더한다.

## 끄는 방법
- 클래스를 알면 `@SpringBootApplication(exclude = { DataSourceAutoConfiguration.class })`.
- 클래스가 클래스패스에 없으면 `excludeName`에 전체 이름을 쓴다.
- 설정 파일에서는 `spring.autoconfigure.exclude`를 쓴다. 애너테이션과 속성을 함께 써도 된다.

## 디버깅 순서
1. 이상한 빈이 생기면 먼저 `--debug`로 실행해 조건 보고서를 본다.
2. 원인이 된 자동 구성 클래스 이름을 찾는다.
3. 그 이름으로 `exclude`하거나 내 빈을 정의해 대체한다.
짐작으로 빈을 덮어쓰기보다 보고서부터 보는 편이 진짜 원인을 찾기 쉽다.

## body-senior

## 설계 의도
- 자동 구성은 비침투적이다. 언제든 내 설정을 정의해 자동 구성의 특정 부분만 대체할 수 있어, 문서도 이를 자동 구성을 점진적으로 바꿔 나가는 방식으로 설명한다.
- 켜는 지점을 `@EnableAutoConfiguration` 하나로 모았다. 여러 곳에 붙이지 말고 주 `@Configuration` 클래스 한 곳에만 둔다.

## 공개 API의 경계
- 자동 구성 클래스는 public이지만 공개 API로 보는 것은 클래스 이름뿐이다. 이름은 끄는 데 쓰라고 공개된 것이다.
- 안쪽의 중첩 설정 클래스나 빈 메서드는 내부용이며, 문서도 이를 직접 쓰지 말라고 권한다.

## 다른 선택지와 기준
- 특정 자동 구성이 맞지 않으면 내 빈을 정의해 물러나게 하는 방법과 `exclude`로 아예 끄는 방법이 있다. 일부만 바꾸고 싶으면 빈 정의, 그 기능 전체가 필요 없으면 `exclude`가 맞다.
- 끌 클래스가 클래스패스에 없으면 `excludeName`, 설정 파일에서 끄려면 `spring.autoconfigure.exclude` 속성을 쓴다.
- 어떤 자동 구성이 왜 적용됐는지는 `--debug`가 남기는 조건 보고서가 근거다.

## example

```yaml
# application.yml 만으로 DataSource와 MyBatis SqlSessionFactory가 자동 구성된다
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/app
    username: app
    password: change-me
mybatis:
  mapper-locations: classpath:mapper/**/*.xml
```

---
name: 스프링 부트 자동 구성
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-boot/reference/using/auto-configuration.html
---

## summary

자동 구성(Auto-configuration)은 클래스패스에 있는 라이브러리와 설정값을 보고 필요한 빈을 스프링 부트가 알아서 등록해 주는 기능이다.

## body

## 핵심
- 예: MySQL 드라이버와 `spring.datasource.*` 설정이 있으면 `DataSource` 빈이 자동으로 생긴다.
- 자동 구성은 "내가 같은 빈을 직접 정의하지 않았을 때만" 동작한다(조건부 등록). 직접 정의하면 그쪽이 우선한다.
- starter 의존성(`spring-boot-starter-web` 등)이 필요한 라이브러리와 자동 구성을 함께 가져온다.

## Boot 3에서 바뀐 점
- 자동 구성 클래스는 `@AutoConfiguration`을 붙이고, `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 파일에 한 줄씩 등록한다.
- 예전 `spring.factories`의 `EnableAutoConfiguration` 키 방식은 Boot 3.0에서 제거됐다. 블로그·AI 예제가 이 방식을 쓰면 Boot 2 시절 코드다.
- Boot 2 라이브러리를 Boot 3에 넣으면 자동 구성이 조용히 동작하지 않을 수 있다. starter 버전이 Boot 3를 지원하는지 확인한다.

## 주의
무엇이 자동으로 등록됐는지 모르면 디버깅이 어렵다. `--debug`로 실행하면 조건 평가 보고서를 볼 수 있다.

## summary-beginner

자동 구성은 이사 갈 때 짐을 보고 알아서 가구를 배치해 주는 도우미 같아요. 추가한 라이브러리를 보고 스프링 부트가 필요한 설정을 대신 만들어 줘요.

## summary-junior

`@SpringBootApplication`(또는 `@EnableAutoConfiguration`)을 붙이면 Boot가 클래스패스의 jar를 보고 빈을 구성한다. 원치 않는 구성은 `exclude`·`excludeName`이나 `spring.autoconfigure.exclude`로 끈다.

## summary-senior

자동 구성은 비침투적이라 내 빈을 정의하면 해당 부분이 물러난다. 설정을 덜 쓰는 대신, 무엇이 왜 적용됐는지는 조건 보고서로 따로 확인해야 한다.

## body-beginner

이사를 도와주는 사람을 떠올려 보세요. 침대와 책상이 들어오는 걸 보고 "여기는 침실이겠구나" 하고 알아서 배치해 줘요. 내가 직접 놓은 가구가 있으면 그 자리는 건드리지 않아요. 스프링 부트의 자동 구성도 이렇게 내가 추가한 라이브러리를 보고 필요한 설정을 대신 만들어 줘요.

## 용어
- 클래스패스: 앱이 실행될 때 쓸 수 있는 라이브러리(jar) 목록이에요.
- 빈: 스프링이 만들어 관리하는 객체예요.
- `@SpringBootApplication`: 메인 클래스에 붙는 애너테이션으로, 자동 구성을 켜는 역할도 해요.

## 언제 보게 되나
- 예를 들어 HSQLDB가 클래스패스에 있고 DB 연결 빈을 직접 만들지 않았다면, Boot가 메모리 DB를 알아서 구성해요.
- 설정을 적지 않았는데 무언가 동작한다면 자동 구성 덕분인 경우가 많아요.

궁금하면 앱을 `--debug`로 실행해 보세요. 어떤 자동 구성이 왜 적용됐는지 콘솔에 보고서가 찍혀요.

## body-junior

## 핵심
- 자동 구성은 `@Configuration` 클래스 하나에 `@EnableAutoConfiguration`이나 `@SpringBootApplication`을 붙여야 켜진다. 둘 중 하나만, 주 설정 클래스에 한 번만 붙인다.
- 내 `DataSource` 빈을 추가하면 기본 내장 DB 지원이 물러난다. 이렇게 필요한 부분만 조금씩 내 설정으로 바꿀 수 있다.
- `@EnableAutoConfiguration`이 기본 자동 구성 패키지를 정하고, 엔티티·Spring Data 리포지토리 같은 것을 이 패키지에서 찾는다. 다른 패키지는 `@AutoConfigurationPackage`로 더한다.

## 끄는 방법
- 클래스를 알면 `@SpringBootApplication(exclude = { DataSourceAutoConfiguration.class })`.
- 클래스가 클래스패스에 없으면 `excludeName`에 전체 이름을 쓴다.
- 설정 파일에서는 `spring.autoconfigure.exclude`를 쓴다. 애너테이션과 속성을 함께 써도 된다.

## 디버깅 순서
1. 이상한 빈이 생기면 먼저 `--debug`로 실행해 조건 보고서를 본다.
2. 원인이 된 자동 구성 클래스 이름을 찾는다.
3. 그 이름으로 `exclude`하거나 내 빈을 정의해 대체한다.
보고서 없이 짐작으로 빈을 덮어쓰면 진짜 원인을 놓치기 쉬우므로 보고서부터 본다.

## body-senior

## 설계 의도
- 자동 구성은 비침투적이다. 언제든 내 설정을 정의해 특정 부분만 대체할 수 있어, 처음엔 기본값으로 시작하고 필요한 곳만 점진적으로 바꾸는 흐름을 전제한다.
- 켜는 지점을 `@EnableAutoConfiguration` 하나로 모았다. 여러 곳에 붙이지 말고 주 `@Configuration` 클래스 한 곳에만 둔다.

## 공개 API의 경계
- 자동 구성 클래스는 public이지만 공개 API로 보는 것은 클래스 이름뿐이다. 이름은 끄는 데 쓰라고 공개된 것이다.
- 안쪽의 중첩 설정 클래스나 빈 메서드는 내부용이며, 문서도 이를 직접 쓰지 말라고 권한다. 내 코드는 클래스 이름 외의 구현에 기대지 않게 짠다.

## 다른 선택지와 기준
- 특정 자동 구성이 맞지 않으면 내 빈을 정의해 물러나게 하는 방법과 `exclude`로 아예 끄는 방법이 있다. 일부만 바꾸고 싶으면 빈 정의, 그 기능 전체가 필요 없으면 `exclude`가 맞다.
- 어떤 자동 구성이 왜 적용됐는지는 `--debug`가 남기는 조건 보고서가 근거다. 짐작보다 이 보고서로 판단한다.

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

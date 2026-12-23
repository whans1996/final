---
name: 외부 설정과 @ConfigurationProperties
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-boot/reference/features/external-config.html
prereq: @Value로 설정 값 주입
---

## summary

스프링 부트는 application.yml, 환경변수, 실행 인자에서 설정값을 읽는다. @ConfigurationProperties는 관련 설정을 타입이 있는 객체 하나로 묶어 준다.

## body

## 핵심
- 우선순위가 있다. 실행 인자와 환경변수가 설정 파일보다 우선하므로, 운영 값은 환경변수로 덮어쓴다.
- `@Value("${...}")`는 값 하나, `@ConfigurationProperties(prefix = "...")`는 묶음에 적합하다.
- record로 선언하면 불변 설정 객체가 된다.

## 주의
비밀 값(API 키, DB 비밀번호)은 설정 파일에 쓰지 말고 환경변수나 configtree(마운트된 파일)처럼 파일 밖에서 받는다. 저장소에 한번 커밋하면 이력에 남으니 조심한다.

## summary-beginner

외부 설정은 요리법은 그대로 두고 소금 양만 메모지로 바꿔 끼우는 것과 같아요. 코드를 고치지 않고 설정 파일이나 환경변수로 값을 바꿔 여러 환경에서 같은 앱을 돌려요.

## summary-junior

설정값은 `@Value("${name}")`로 하나씩 주입하거나, `Environment`로 읽거나, `@ConfigurationProperties(prefix = "...")` 객체에 묶어 받는다. 원본은 properties·YAML 파일, 환경변수, 실행 인자 등이다.

## summary-senior

`@ConfigurationProperties`는 흩어진 설정을 타입 있는 빈 하나로 묶어 검증과 느슨한 바인딩(relaxed binding)을 얻는다. 대신 값 하나를 바로 꽂는 간편함은 줄고, SpEL 식을 쓰려면 `@Value`를 함께 써야 한다.

## body-beginner

요리책을 떠올려 보세요. 요리법(코드)은 그대로 두고, 집마다 입맛에 맞게 "소금 1스푼" 같은 부분만 메모지로 바꿔 끼우면 편하죠. 스프링 부트의 외부 설정도 이렇게 코드는 그대로 두고 값만 밖에서 바꿀 수 있게 해 줘요. 덕분에 개발 PC와 서버에서 같은 코드를 다른 값으로 돌릴 수 있어요.

## 용어
- 외부 설정: 코드 밖에 두는 설정값이에요. `application.properties`·`application.yaml` 파일, 환경변수, 실행할 때 주는 인자 등이 있어요.
- `@Value`: 설정값 하나를 필드에 넣어 달라는 표시예요.
- `@ConfigurationProperties`: 같은 접두사로 시작하는 설정 여러 개를 객체 하나에 묶어 받는 방법이에요.
- 프로필: `application-{profile}.properties`처럼 환경별로 나눈 설정 파일이에요.

## 언제 보게 되나
`application.yml`에 DB 주소나 업로드 폴더 같은 값이 적혀 있고, 코드에서 `@Value`나 `@ConfigurationProperties`로 그 값을 읽는 모습을 자주 보게 돼요. 값이 여러 개로 묶이면 `@ConfigurationProperties` 쪽이 읽기 편해요.

## body-junior

## 핵심
- jar 안의 `application.properties`에 기본값을 두고, 새 환경에서는 jar 밖의 `application.properties`로 덮어쓴다. 일회성 테스트는 `--name="Spring"` 같은 실행 인자로 준다.
- 같은 위치에 `.properties`와 YAML이 함께 있으면 `.properties`가 우선한다. 앱 전체에서 한 형식만 쓰는 것이 권장된다.
- 값 안에서 `${name}`으로 다른 값을 참조하고, `${name:default}`로 기본값을 줄 수 있다.
- `@ConfigurationProperties`의 prefix는 kebab-case(`my.main-project.person`)로 쓴다. 생성자 파라미터·record 컴포넌트에는 `@DefaultValue`로 기본값을 준다.

## 위치 지정 순서
- `spring.config.location`은 기본 위치를 대체하고, `spring.config.additional-location`은 기본 위치에 더한다. 추가 위치의 값이 기본 위치 값을 덮어쓸 수 있다.
- 지정한 위치가 없으면 `ConfigDataLocationNotFoundException`으로 앱이 시작되지 않는다. 없어도 되는 위치에는 `optional:` 접두사를 붙인다.

## 주의
- `@Value`를 쓴다면 kebab-case 소문자 이름(`${demo.item-price}`)으로 참조한다. 그래야 `demo.itemPrice`와 환경변수 `DEMO_ITEMPRICE`까지 함께 잡힌다.
- `@PropertySource`로 더한 값은 컨텍스트 refresh 때 들어오므로 `logging.*`·`spring.main.*`처럼 그 전에 읽히는 설정에는 늦다.

## body-senior

## 설계 의도
- `@Value`는 핵심 컨테이너 기능이고, `@ConfigurationProperties`는 강타입 빈이 설정을 관리·검증하게 하는 Boot의 대안이다. 속성이 많거나 계층형일수록 후자가 맞다.
- 공개 API로 보는 것은 `@ConfigurationProperties`에 매핑되는 속성 이름이고, 그 클래스의 getter·setter는 직접 쓰라고 둔 것이 아니다.

## 다른 선택지와 기준
- SpEL이 필요하면 `@Value`를 쓴다. 설정 파일 안의 SpEL은 파일을 읽을 때가 아니라 `@Value`로 소비될 때 평가된다.
- 타입 변환을 바꾸려면 `conversionService` 빈, `CustomEditorConfigurer`, `@ConfigurationPropertiesBinding` 변환기 중 고른다.
- 여러 앱이 같은 시스템 환경을 공유하면 `SpringApplication.setEnvironmentPrefix(…)`로 환경변수 접두사를 나눈다.

## 실제 위험
- `Optional`을 설정 속성으로 쓰는 것은 권장되지 않는다. 값이 없으면 빈 `Optional`이 아니라 `null`이 바인딩된다.
- JSON 설정(`SPRING_APPLICATION_JSON`)의 null은 값 없음으로 취급되어, 낮은 순위의 값을 null로 덮어쓸 수 없다.
- 값이 왜 그렇게 정해졌는지 모르겠다면 actuator의 `env`·`configprops` 엔드포인트로 진단한다.

## example

```java
@ConfigurationProperties(prefix = "app.upload")
public record UploadProperties(String dir, long maxBytes) { }
```

```java
@SpringBootApplication
@ConfigurationPropertiesScan
public class App { }
```

```yaml
# application.yml
app:
  upload:
    dir: ./uploads
    max-bytes: 2097152
```

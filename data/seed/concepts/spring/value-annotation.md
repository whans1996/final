---
name: @Value로 설정 값 주입
category: spring
difficulty: BEGINNER
reference: https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/value-annotations.html
prereq: 의존성 주입 (DI)
---

## summary

`@Value("${키}")`는 application.properties 같은 외부 설정 값을 빈의 생성자 파라미터나 필드에 넣는다. `${키:기본값}`으로 기본값을 주고, `#{...}`로 SpEL 식을 계산할 수도 있다.

## body

## 핵심
- `@Value("${catalog.name}")`는 외부 설정에서 `catalog.name` 값을 찾아 주입한다.
- `${catalog.name:defaultCatalog}`처럼 콜론 뒤에 기본값을 줄 수 있다.
- 문자열 값은 `int`·`Integer` 같은 단순 타입으로 자동 변환되고, 쉼표로 나눈 값은 `String[]`으로 바뀐다.
- `#{...}` 안에 SpEL 식을 쓰면 값이 실행 시점에 계산된다.

## 주의
- 스프링의 기본 값 해석기는 관대해서, 키를 못 찾으면 `${catalog.name}` 글자 그대로를 값으로 넣는다. 엄격하게 막으려면 `PropertySourcesPlaceholderConfigurer` 빈을 선언한다.
- 스프링 부트는 `PropertySourcesPlaceholderConfigurer` 빈을 기본으로 구성해 application.properties·application.yml에서 값을 읽는다.
- 같은 접두사의 설정이 여러 개라면 `@ConfigurationProperties`로 묶어 받는 편이 관리하기 쉽다.
- 비밀 키 값은 설정 파일에 직접 적기보다 환경변수에서 읽어 오기를 권한다.

## summary-beginner

`@Value`는 코드 밖 설정 파일에 적어 둔 값을 꺼내 와 변수에 채워 주는 쪽지 같아요. 값이 바뀌어도 코드를 고치지 않고 설정 파일만 바꾸면 돼요.

## summary-junior

`@Value("${app.key}")`를 생성자 파라미터나 필드에 붙이면 프로퍼티 값을 주입하고, `${app.key:기본값}`으로 기본값을, `#{...}`로 SpEL 계산 값을 넣는다. 문자열은 `ConversionService`가 대상 타입으로 바꾼다.

## summary-senior

`@Value`는 키 하나를 주입 지점에 바로 묶어 가볍게 쓰는 대신, 키 이름이 코드 곳곳에 흩어진다. 못 찾은 키를 시작 단계에서 실패시킬지 글자 그대로 넣을지는 `PropertySourcesPlaceholderConfigurer` 유무로 갈린다.

## body-beginner

식당 주방을 떠올려 보세요. 요리사는 레시피(코드)를 외우고 있지만, 오늘의 메뉴 가격은 벽에 붙은 메뉴판(설정 파일)을 보고 말하죠. 가격이 바뀌면 레시피가 아니라 메뉴판만 고쳐요. `@Value`가 바로 "메뉴판에서 이 줄을 읽어 와"라는 표시예요.

`@Value("${catalog.name}")`라고 쓰면 설정 파일에서 `catalog.name` 줄을 찾아 그 값을 넣어 줘요. `${catalog.name:defaultCatalog}`처럼 콜론 뒤에 값을 적으면, 줄이 없을 때 쓸 기본값이 돼요. `"30"`처럼 글자로 적힌 값도 `int` 변수라면 숫자로 바꿔 넣어 줘요.

## 용어
- 설정 파일(application.properties): `키=값` 모양으로 앱 설정을 적어 두는 파일이에요. 스프링 부트는 application.yml도 읽어요.
- 자리 표시자(placeholder): `${...}`처럼 "여기에 설정 값을 채워 줘"라고 비워 둔 자리예요.
- 주입: 스프링이 값이나 객체를 대신 넣어 주는 일이에요.
- SpEL: `#{...}` 안에 쓰는 스프링 표현식 언어예요. 간단한 계산을 할 수 있어요.

## 언제 보게 되나요
로그인 기능을 만들면 JWT 비밀 키나 토큰 만료 시간을 `@Value("${jwt.secret}")`처럼 받아 오는 코드가 나와요. 그 키가 설정 파일 어디에 있는지 찾아보면 흐름이 보여요.

## body-junior

## 핵심
- 생성자 파라미터에 붙이는 형태가 문서 예제의 기본 모양이다: `MovieRecommender(@Value("${catalog.name}") String catalog)`.
- `${key:default}`는 키가 없을 때 기본값을 쓴다.
- 스프링의 `BeanPostProcessor`가 내부에서 `ConversionService`로 문자열을 대상 타입으로 바꾼다. 직접 만든 타입으로 바꾸려면 컨버터를 등록한 `ConversionService` 빈을 제공한다.
- `#{systemProperties['user.catalog'] + 'Catalog'}`처럼 SpEL을 쓰면 실행 시점에 계산되고, `#{{'Thriller': 100}}`처럼 맵 같은 구조도 만들 수 있다.

## 순서
1. 설정 소스(스프링 부트라면 application.properties·application.yml)가 준비된다.
2. 빈을 만들 때 `${...}` 자리 표시자를 설정 값으로 푼다.
3. 풀린 문자열을 파라미터 타입으로 변환해 넣는다.

변환은 값이 풀린 다음에 일어난다. 그래서 키를 못 찾았을 때 무엇을 넣느냐(글자 그대로인지, 실패인지)가 변환 결과에도 영향을 준다.

## 주의
- 기본 해석기는 못 찾은 키를 `${catalog.name}` 글자 그대로 넣는다. `PropertySourcesPlaceholderConfigurer` 빈이 있으면 풀 수 없는 `${}`가 하나라도 있을 때 초기화가 실패한다.
- 자바 설정으로 `PropertySourcesPlaceholderConfigurer`를 등록할 때 `@Bean` 메서드는 `static`이어야 한다.

## body-senior

## 설계 의도
`@Value`는 주입 지점마다 키를 직접 적는 방식이라 설정 클래스 없이 바로 쓸 수 있다. 대신 같은 키가 여러 클래스에 문자열로 흩어지고, 타입 변환은 `ConversionService`에 맡긴다.

## 다른 선택지
- 못 찾은 키를 시작 단계에서 잡고 싶다면 `PropertySourcesPlaceholderConfigurer`를 둔다. 스프링 부트는 이 빈을 기본으로 구성한다.
- `setPlaceholderPrefix()`·`setValueSeparator()`·`setEscapeCharacter()`로 자리 표시자 문법을 바꿀 수 있다.
- 같은 접두사의 값이 여러 개면 `@ConfigurationProperties`로 한 객체에 묶는 편이 키 관리와 검증에 낫다.

## 위험
- 부트를 쓰지 않는 구성에서 해석기가 관대하면, 키 오타가 `${...}` 문자열로 그대로 들어가 늦게서야 드러난다.
- SpEL은 실행 시점에 계산되므로 식이 길어질수록 설정 값의 출처를 따라가기 어렵다. 계산은 짧게 두기를 권한다.

## example

```java
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class JwtSettings {
    private final String secret;
    private final int expireMinutes;
    private final String[] allowedOrigins;
    private final Map<String, Integer> quizCountByLevel;

    JwtSettings(
            @Value("${app.jwt.secret}") String secret,                // 키가 없으면 부트에서는 시작 실패
            @Value("${app.jwt.expire-minutes:30}") int expireMinutes, // 없으면 30, 문자열을 int로 변환
            @Value("${app.cors.origins}") String[] allowedOrigins,     // 쉼표로 나눈 값 → 배열
            @Value("#{{'BEGINNER': 3, 'JUNIOR': 5}}") Map<String, Integer> quizCountByLevel) { // SpEL
        this.secret = secret;
        this.expireMinutes = expireMinutes;
        this.allowedOrigins = allowedOrigins;
        this.quizCountByLevel = quizCountByLevel;
    }

    int expireMinutes() { return expireMinutes; }
    boolean allows(String origin) { return java.util.Arrays.asList(allowedOrigins).contains(origin); }
    int quizCount(String level) { return quizCountByLevel.getOrDefault(level, 3); }
    boolean hasSecret() { return !secret.isBlank(); }
}
```

```properties
# application.properties (비밀 값은 환경변수에서 읽는다)
app.jwt.secret=${JWT_SECRET}
app.cors.origins=http://localhost:5173,https://vibenote.example
# app.jwt.expire-minutes 는 적지 않아 기본값 30이 쓰인다
```

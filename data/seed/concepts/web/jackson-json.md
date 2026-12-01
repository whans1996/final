---
name: JSON 직렬화 (Jackson)
category: web
difficulty: JUNIOR
reference: https://docs.spring.io/spring-boot/reference/features/json.html
---

## summary

스프링 부트는 Jackson 라이브러리로 자바 객체와 JSON을 서로 변환한다. 요청 본문은 객체로(역직렬화), 반환값은 JSON으로(직렬화) 바뀐다.

## body

## 핵심
- JSON 필드 이름은 보통 getter(record는 접근자) 이름을 따른다.
- 날짜(`LocalDateTime`) 형식은 `spring.jackson.*` 속성으로 바꿀 수 있다.
- Jackson 애너테이션(`@JsonProperty`, `@JsonIgnore` 등)으로 이름과 포함 여부를 조정한다.

## 주의
- 엔티티를 그대로 반환하면 원치 않는 필드(비밀번호 해시 등)까지 나갈 수 있으니 응답 DTO를 쓴다.
- 서로를 참조하는 객체는 직렬화가 끝나지 않을 수 있으니 DTO로 끊는 편이 좋다.

## summary-beginner

Jackson은 자바 객체와 JSON 글자 사이를 오가는 통역사예요. 스프링 부트가 이 통역사를 미리 준비해 두기 때문에 우리는 대부분 객체만 다루면 돼요.

## summary-junior

스프링 부트는 Jackson 3을 기본 라이브러리로 쓰고, 클래스패스에 Jackson이 있으면 `JsonMapper` 빈을 자동 구성한다. 직접 만든 `ValueSerializer`·`ValueDeserializer`는 `@JacksonComponent`로 등록한다.

## summary-senior

부트는 JSON 매퍼를 자동 구성해 설정을 속성과 빈 등록으로 줄였지만, Jackson 2에서 3으로 옮겨 가는 동안 두 버전이 함께 있으면 어느 매퍼를 쓸지 영역마다 직접 정해야 한다.

## body-beginner

외국인 친구와 이야기할 때 통역사가 있으면 나는 내 말로 말하고, 통역사가 알아서 바꿔 전해 주죠. 서버에서도 비슷한 일이 일어나요. 자바 코드는 객체로 생각하고, 브라우저와는 JSON이라는 글자 형식으로 대화해요. Jackson이 그 사이의 통역사예요.

스프링 부트는 Jackson을 기본 통역사로 골라 두고 기본 설정까지 해 둬요. 그래서 처음에는 Jackson 설정 코드를 따로 쓰지 않아도 되고, 날짜 모양처럼 특별히 바꾸고 싶은 것이 생길 때만 손대면 돼요.

## 용어
- 직렬화: 객체를 JSON 같은 글자로 바꾸는 일이에요.
- 역직렬화: 반대로 JSON 글자를 객체로 되돌리는 일이에요.
- 자동 구성: 라이브러리가 프로젝트에 들어 있으면 스프링 부트가 알아서 기본 설정을 해 주는 것이에요.
- 빈(Bean): 스프링이 만들어 관리하는 객체예요.

## 언제 보게 되나
AI가 쓴 코드에 `JsonMapper`를 주입받는 줄이 있거나, `@JacksonComponent`가 붙은 직렬화 클래스가 있을 때 만나요. 응답 JSON 모양이 예상과 다를 때도 Jackson 쪽을 살펴보게 돼요.

## body-junior

## 핵심
- Jackson 3이 기본이며 `spring-boot-starter-json`에 들어 있다. 클래스패스에 있으면 `JsonMapper` 빈이 자동 구성되고, 설정 속성으로 동작을 조정할 수 있다.
- Jackson 3의 패키지는 `tools.jackson.*`이다 (예: `tools.jackson.databind.ValueSerializer`).
- 특정 타입의 JSON 모양을 직접 정하려면 `ValueSerializer`·`ValueDeserializer`를 구현한다.

## 등록 순서
1. 직렬화기 클래스(또는 직렬화기를 내부 클래스로 가진 클래스)에 `@JacksonComponent`를 붙인다.
2. `@JacksonComponent`는 `@Component`를 메타 애너테이션으로 가지므로 컴포넌트 스캔으로 빈이 된다.
3. 애플리케이션 컨텍스트의 모든 `@JacksonComponent` 빈이 Jackson에 자동 등록된다.

보통 Jackson 모듈을 만들어 등록하던 일을 빈 하나로 줄인 것이다. 그래서 컴포넌트 스캔 범위 밖에 두면 2단계에서 빠져 등록되지 않는다.

## 주의
- 수정할 수 없는 클래스에는 `@JacksonMixin` 클래스로 애너테이션을 덧붙인다. 부트가 애플리케이션 패키지를 스캔해 `JacksonMixinModule`로 등록한다.
- 객체 하나를 쓰는 직렬화기는 `ObjectValueSerializer`의 `serializeObject`를 쓰면 객체 시작·끝 쓰기를 직접 하지 않아도 된다. 역직렬화 쪽에는 `nullSafeValue`가 있다.
- 검색으로 찾은 예제가 `ObjectMapper` 같은 Jackson 2용 이름을 쓰면 버전부터 확인한다.

## body-senior

부트의 JSON 지원은 "라이브러리를 클래스패스에 두면 매퍼 빈이 생기고, 조정은 속성과 빈으로 한다"는 자동 구성 원칙을 따른다. 매퍼를 직접 만들지 않으니 설정이 한곳에 모이지만, 기본값이 어디서 오는지는 코드에 드러나지 않는다.

### 다른 선택지
- Jackson 3: 기본이자 권장 라이브러리다.
- Jackson 2: `spring-boot-jackson2` 모듈이 `ObjectMapper` 빈과 `spring.jackson2.*` 속성, `Jackson2ObjectMapperBuilderCustomizer`를 준다. 이후 4.x 릴리스에서 제거될 예정이라 이전용으로만 쓴다.
- Gson, JSON-B(Eclipse Yasson 권장), Kotlin Serialization도 자동 구성된다.

### 커스터마이즈 방식 고르기
- 설정 속성: 전역 동작만 바꿀 때.
- `@JacksonComponent` 직렬화기: 특정 타입의 JSON 모양을 코드로 정할 때.
- `@JacksonMixin`: 고칠 수 없는 클래스에 애너테이션을 덧입힐 때.

### 위험
Jackson 2와 3이 함께 있으면 Jackson 2를 우선할지를 영역마다 따로 정한다. 스프링 MVC는 `spring.http.converters.preferred-json-mapper`, WebFlux는 `spring.http.codecs.preferred-json-mapper`이고 웹소켓 메시징·RSocket·GraphQL에도 각자 속성이 있다. 한쪽만 `jackson2`로 바꾸면 일부 경로만 다른 매퍼를 쓰게 되니 이전 기간에는 목록을 함께 점검한다.

## example

```java
public record UserResponse(
        long id,
        String nickname,
        @JsonProperty("joinedAt") LocalDateTime createdAt) { }
```

```java
// 응답: {"id":1,"nickname":"vibecoder","joinedAt":"2026-11-18T10:00:00"}
```

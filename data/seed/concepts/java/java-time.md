---
name: 날짜와 시간 API (java.time)
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/time/package-summary.html
---

## summary

java.time(Java 8+)은 LocalDate·LocalDateTime·Instant·Duration 같은 불변 타입으로 날짜와 시간을 다룬다. 예전 Date·Calendar의 문제(가변, 0부터 시작하는 월)를 해결했다.

## body

## 핵심
- `LocalDate`(날짜), `LocalDateTime`(날짜+시간, 시간대 없음), `ZonedDateTime`(시간대 포함), `Instant`(UTC 기준 시점).
- `Duration`(초·나노초 간격), `Period`(년·월·일 간격).
- 모든 타입이 불변이다. `plusDays(1)`은 새 객체를 돌려준다.
- 스프링·Jackson·MyBatis 모두 java.time을 바로 지원한다. MySQL `DATETIME` ↔ `LocalDateTime`, `DATE` ↔ `LocalDate`.

## 주의
- `LocalDateTime.now()`는 서버 시간대를 따른다. 서버·DB·JVM 시간대(예: Asia/Seoul)를 맞춰 두지 않으면 9시간 차이 버그가 난다.
- 테스트에서 현재 시각에 의존하면 결과가 날마다 달라진다. `Clock`을 주입받아 고정한다.
- `plusDays` 결과를 변수에 다시 담지 않으면 아무 일도 일어나지 않는다.

## summary-beginner

java.time은 날짜, 시각, 기간을 다루는 자바의 도구 상자예요. "생일", "가게 여는 시각", "2주 뒤"처럼 쓰임새마다 알맞은 타입이 따로 있어요.

## summary-junior

`java.time` 패키지는 `Instant`·`LocalDate`·`LocalTime`·`LocalDateTime`·`ZonedDateTime`을 중심으로 날짜·시간을 다룬다. 모든 클래스가 불변이라 `plusWeeks`·`with` 같은 메서드는 새 객체를 돌려준다.

## summary-senior

java.time은 날짜·시간·날짜시간·오프셋·시간대를 별도 타입으로 나눠 타입 안전성을 얻었다. 완전한 순수성 대신 클래스 수를 줄이는 실용적 타협을 택했고, 기본 클래스는 ISO 달력만 지원한다.

## body-beginner

달력과 시계, 그리고 세계 시계를 떠올려 보세요. 생일을 적을 때는 달력만 있으면 되고, 가게 문 여는 시각은 시계만 있으면 되죠. 다른 나라 사람과 약속을 잡을 때만 세계 시계가 필요해요. java.time도 이렇게 필요한 만큼만 담는 타입을 따로 줘요. 날짜만 필요하면 `LocalDate`, 시각만 필요하면 `LocalTime`, 둘 다 필요하면 `LocalDateTime`을 써요.

## 용어
- 불변: 한 번 만든 날짜 객체는 바뀌지 않아요. 하루를 더하면 새 날짜 객체가 생겨요.
- 시간대(time-zone): 'Europe/Paris', 'Asia/Seoul'처럼 지역마다 다른 시간 규칙이에요.
- 오프셋: '+02:00'처럼 UTC 기준으로 몇 시간 차이 나는지 적은 값이에요.
- `Duration`과 `Period`: 둘 다 "얼마 동안"이에요. `Duration`은 초 단위 같은 정밀한 길이, `Period`는 "2년 3개월"처럼 사람이 쓰는 단위예요.

## 언제 보게 되나
- AI가 만든 코드에서 가입일·작성일 필드가 `LocalDateTime`으로 선언된 모습을 볼 수 있어요.
- 로그에 찍는 시점이나 저장용 시각에는 `Instant`가 쓰여요.

## body-junior

## 핵심
- 다섯 가지로 시작하면 된다. `Instant`(타임스탬프), `LocalDate`(날짜), `LocalTime`(시각), `LocalDateTime`(날짜+시각, 오프셋·시간대 없음), `ZonedDateTime`(시간대와 UTC 오프셋 포함).
- 메서드 접두사가 일정하다. `of`·`parse`는 정적 팩토리, `get`은 값 읽기, `is`는 검사, `with`는 불변판 setter, `plus`·`minus`는 더하기·빼기, `to`는 변환, `at`은 결합(`date.atTime(time)`)이다.
- 현재 `Instant`는 `Clock`에서 얻을 수 있다.
- `today.plusWeeks(2).with(next(FRIDAY))`처럼 `TemporalAdjuster`로 "2주 뒤 다음 금요일" 같은 규칙을 표현한다.

## 순서
1. 도메인 값은 가능하면 `LocalDate`·`LocalTime`·`LocalDateTime`으로 모델링한다. 생일은 `LocalDate`다.
2. 시점을 기록·저장할 때는 `Instant`를 쓴다.
3. 시간대는 마지막에, 사용자 화면(UI) 계층에서 붙인다.
- 이 순서인 이유는 시간대를 쓰는 순간 계산이 크게 복잡해지기 때문이다.

## 주의
- 불변이라 `date.plusWeeks(2)`의 결과를 변수에 담지 않으면 원래 값은 그대로다.
- 이 패키지의 생성자·메서드에 null을 넘기면 따로 적혀 있지 않아도 `NullPointerException`이 난다. 다만 검사용으로 boolean을 돌려주는 메서드는 보통 null에 false를 돌려준다.
- 계산에서 숫자 범위를 넘으면 `ArithmeticException`이나 `DateTimeException`이 난다.

## body-senior

java.time은 날짜, 시각, 날짜시간과 그 오프셋·시간대 변형을 서로 다른 클래스로 나눠 개념이 섞이지 않게 했다. 대신 타입 안전성을 끝까지 밀지는 않았다. 시·분, 시·분·초 같은 정밀도별 클래스나 필드·기간 단위별 클래스는 클래스 수와 변환 문제가 커서 버렸고, `LocalTime` 하나가 모든 정밀도를 맡는다. 문서 스스로 순수성과 실용성 사이의 타협이라고 밝힌다.

시간대 처리는 가장 신중하게 골라야 하는 선택이다. `ZonedDateTime`은 'Europe/Paris' 같은 `ZoneId`를 고려한 정확한 계산이 필요할 때 쓰지만, 시간대를 널리 쓰면 애플리케이션이 크게 복잡해진다. 데이터베이스와 네트워크 경계에서는 `OffsetDateTime`이 대안이다. 대부분의 데이터베이스는 'Europe/Paris' 같은 시간대는 저장하지 못해도 '+02:00' 같은 오프셋은 저장할 수 있기 때문이다. 다만 오프셋은 완전한 시간대보다 정보가 적다.

달력 체계도 같은 원칙이다. 데이터 모델과 저장소에는 ISO 객체를 두고 지역 달력은 화면에 보여 줄 때만 변환한다. 여러 달력을 앱 전체에서 다루려는 `ChronoLocalDate`는 설계 방식 자체가 크게 달라지므로 대부분의 애플리케이션은 피하는 편이 좋다. 레거시 코드와 맞물릴 때는 `java.util.Date`에 가장 가까운 것이 `Instant`, `GregorianCalendar`에 가장 가까운 것이 `ZonedDateTime`이라는 대응을 기준으로 옮긴다.

## example

```java
LocalDate today = LocalDate.now(clock);
LocalDate nextReview = today.plusDays(3);              // 새 객체
```

```java
boolean overdue = plan.dueDate().isBefore(today);
long days = ChronoUnit.DAYS.between(start, today);
```

```java
Duration latency = Duration.between(startedAt, Instant.now());
log.info("LLM 응답 {}ms", latency.toMillis());
```

```java
String label = createdAt.format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm"));
```

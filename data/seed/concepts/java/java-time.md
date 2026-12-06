---
name: 날짜와 시간 API (java.time)
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/time/package-summary.html
---

## summary

`java.time`(Java 8+)은 날짜, 시각, 시점, 기간을 뜻에 따라 다른 타입으로 나눠 다루는 API다. `LocalDate`·`LocalDateTime`·`Instant`·`ZonedDateTime`·`Duration`·`Period` 모두 바뀌지 않는 객체라, 계산하면 새 객체를 돌려준다.

## body

## 핵심
- 달력 날짜만 필요하면 `LocalDate`, 벽시계 날짜와 시각이면 `LocalDateTime`, 세계 어디서나 같은 한 순간이면 `Instant`, 특정 지역의 시각이면 `ZonedDateTime`을 쓴다.
- 길이를 나타내는 타입은 둘이다. `Duration`은 초·나노초 단위의 정확한 길이, `Period`는 "1개월 3일"처럼 달력 단위의 길이다.
- 월은 1부터 12까지 센다. `LocalDate.of(2026, 11, 17)`은 11월 17일이다.
- "지금"은 `Clock`에서 얻을 수 있다. `LocalDate.now(clock)`처럼 시계를 넘기면 테스트에서 시각을 고정할 수 있다.

## 주의
- 모든 타입이 불변이라 `today.plusDays(3)`의 결과를 변수에 받지 않으면 아무 일도 일어나지 않는다.
- 인자 없는 `LocalDateTime.now()`는 JVM 기본 시간대를 따른다. 서버마다 시간대 설정이 다르면 같은 코드가 다른 날짜를 만든다. 시간대나 `Clock`을 명시하는 편이 안전하다.

## summary-beginner

java.time은 달력, 손목시계, 세계 시계, 타이머를 한데 모은 도구 상자예요. "복습할 날짜", "분석에 걸린 시간"처럼 필요한 것에 맞는 도구를 골라 써요.

## summary-junior

`LocalDate.now(clock)`으로 오늘을 얻고 `plusDays`·`with(TemporalAdjusters.next(...))`로 새 날짜를 계산한다. 날짜 사이는 `Period`·`ChronoUnit.DAYS.between`, 시점 사이는 `Duration.between`으로 재고, 시점을 지역 시각으로 보여 줄 때만 `atZone`을 쓴다.

## summary-senior

java.time은 "언제인가"를 시점(`Instant`)과 지역 시각(`Local*`), 그 둘을 잇는 시간대·오프셋으로 나눠 의미가 섞이는 버그를 타입으로 막는다. 대신 어떤 값을 어떤 타입으로 저장하고 어디서 시간대를 붙일지 정하는 일은 설계자가 해야 한다.

## body-beginner

책상 위에 탁상 달력, 벽시계, 세계 시계, 스톱워치가 있다고 해 볼게요. 다음 복습 날짜를 적을 때는 달력만 보면 되고, 해외 친구와 통화 시간을 맞출 때는 세계 시계가 필요하고, 분석이 얼마나 걸렸는지 잴 때는 스톱워치를 써요. java.time도 이렇게 쓰임새마다 다른 타입을 줘요.

예제의 `ReviewCalendar`에서는
- `LocalDate`(달력)로 오늘과 3일 뒤 복습 날짜, 다음 월요일 주간 퀴즈 날짜를 구해요.
- `Period`로 가입한 날부터 며칠이 지났는지 세요.
- `Duration`(스톱워치)으로 분석에 걸린 시간을 밀리초로 재요.
- `ZonedDateTime`(세계 시계)으로 같은 순간을 서울과 뉴욕 시각으로 보여 줘요.

날짜 객체는 한 번 만들면 바뀌지 않아요. `plusDays(3)`은 원래 날짜를 고치는 게 아니라 3일 뒤 날짜를 새로 만들어 줘요. 그래서 결과를 변수에 꼭 받아야 해요.

## 용어
- **불변**: 한 번 만든 객체의 값이 바뀌지 않는다는 뜻이에요.
- **시간대**: "Asia/Seoul"처럼 지역마다 정해진 시각 규칙이에요. 서머타임 같은 변화도 담고 있어요.
- **오프셋**: "+09:00"처럼 세계 표준시(UTC)와 몇 시간 차이 나는지 적은 값이에요.
- **UTC**: 세계 시각의 기준이 되는 시간이에요. 서울은 UTC보다 9시간 빨라요.
- **`Clock`**: "지금이 언제인지" 알려 주는 객체예요. 테스트에서는 멈춘 시계를 넣을 수 있어요.
- **포매터**: 날짜를 "2026-12-06 10:30" 같은 글자로 바꾸는 도구예요.

## 언제 보게 되나
- 가입일, 작성일, 복습 예정일처럼 날짜가 들어가는 도메인 객체의 필드에서 만나요.
- 처리 시간을 로그에 남기거나, 화면에 날짜를 보기 좋게 표시하는 코드에서도 볼 수 있어요.

## body-junior

## 예제 흐름
1. `Clock.fixed(Instant.parse("2026-12-06T01:30:00Z"), SEOUL)`로 멈춘 시계를 만든다. 실행할 때마다 같은 결과가 나와 테스트에 쓰기 좋다.
2. 같은 시계에서 `Instant.now(clock)`(한 시점), `LocalDateTime.now(clock)`(서울 벽시계 10:30), `LocalDate.now(clock)`(오늘)을 얻는다.
3. `today.plusDays(3)`은 새 날짜를 돌려준다. 바로 다음 줄의 `today.plusDays(100)`은 결과를 버렸으므로 `today`는 그대로다.
4. `today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))`는 "다음 월요일" 같은 달력 규칙을 표현한다.
5. `Period.between(joined, today)`는 년·월·일로 나눈 길이(`P19D`), `ChronoUnit.DAYS.between`은 총 일수(19)다.
6. `Duration.between(requested, now)`는 두 시점 사이의 정확한 길이다. `toMillis()`로 밀리초를 꺼낸다.
7. `now.atZone(...)`으로 한 시점을 지역 시각으로 바꾸고, `DateTimeFormatter`로 글자로 만든다.

## 메서드 이름 규칙
예제에 나온 메서드만 모아 봐도 앞말이 역할을 알려 준다. `LocalDate.of`·`Instant.parse`처럼 객체를 새로 만드는 쪽은 정적 메서드이고, `plusDays`·`minusMillis`는 값을 옮긴 새 객체를, `with(...)`는 한 부분만 갈아 끼운 새 객체를 돌려준다. `atZone`은 시점에 시간대를 붙여 다른 타입을 만들고, `toMillis`는 값을 다른 표현으로 꺼낸다. 이 앞말은 패키지 전체에서 같은 뜻으로 쓰이므로 처음 보는 메서드도 짐작하기 쉽다.

## 주의
- `DateTimeFormatter`는 불변이라 상수로 만들어 여러 스레드가 함께 써도 된다.
- 문서에 따로 적힌 경우가 아니면 이 패키지의 메서드는 `null` 인자를 받지 않고 `NullPointerException`을 던진다. 값이 없을 수 있는 날짜는 호출 전에 걸러 낸다.
- 옛 `java.util.Date`와 만나는 지점에서는 `date.toInstant()`·`Date.from(instant)`로 바꾸고, 안쪽 코드는 java.time 타입만 쓰는 편이 좋다.

## body-senior

## 의미별로 나눈 타입
옛 `Date`는 이름과 달리 시점 하나를 담으면서 출력할 때는 기본 시간대를 섞어 썼다. java.time은 이것을 갈라, 시점(`Instant`)과 지역 시각(`LocalDateTime`), 그리고 둘을 잇는 규칙(`ZoneId`, `ZoneOffset`)을 별도 타입으로 만들었다. 시간대 없이 시점을 계산하려 하면 컴파일러가 막으므로, "서버 시간대가 바뀌자 날짜가 하루 밀렸다" 같은 버그를 타입 수준에서 줄인다.

## 저장과 표시의 경계
- 언제 일어났는지 기록하는 값(분석 요청 시각, 로그)은 시점으로 다루고, 사람에게 보여 줄 때만 사용자 시간대로 바꾸기를 권한다.
- "매일 오전 9시 알림", "생일"처럼 지역의 벽시계 의미가 본질인 값은 `LocalTime`·`LocalDate`로 두고, 실행할 때 시간대를 붙인다.
- 저장소가 시간대 이름을 담지 못하고 오프셋만 담을 수 있다면 `OffsetDateTime`이 경계용 타입이 된다. 오프셋은 서머타임 규칙을 모르므로 미래 시각 계산에는 `ZoneId`가 필요하다.

## 서머타임이 있는 지역의 계산
`ZonedDateTime`에서 `plusDays(1)`은 "다음 날 같은 벽시계 시각"이고, `plusHours(24)`는 "정확히 24시간 뒤"다. 서머타임이 바뀌는 날에는 두 결과가 한 시간 어긋난다. 사용자의 일정에는 달력 단위(`Period`, `plusDays`), 타임아웃이나 측정에는 정확한 길이(`Duration`)를 쓰는 식으로 의도에 맞춰 고른다.

## 시계를 주입하는 이유
`now()`를 곳곳에서 직접 부르면 시각에 따라 결과가 달라지는 코드를 테스트할 방법이 없다. `Clock`을 생성자로 받아 쓰면 운영에서는 시스템 시계를, 테스트에서는 예제처럼 고정 시계를 넣을 수 있다.

## example

```java
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;

class ReviewCalendar {
    static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm XXX");

    public static void main(String[] args) {
        // 테스트에서도 같은 결과가 나오게 "지금"을 고정한 시계
        Clock clock = Clock.fixed(Instant.parse("2026-12-06T01:30:00Z"), SEOUL);

        Instant now = Instant.now(clock);                         // 시간대 없는 한 시점
        LocalDateTime seoulNow = LocalDateTime.now(clock);        // 서울 벽시계: 2026-12-06T10:30
        LocalDate today = LocalDate.now(clock);

        LocalDate nextReview = today.plusDays(3);                 // 새 객체를 돌려준다
        today.plusDays(100);                                      // 결과를 버리면 today는 그대로
        LocalDate weeklyQuiz = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        System.out.println(seoulNow + " / 복습 " + nextReview + " / 주간 퀴즈 " + weeklyQuiz);
        // 2026-12-06T10:30 / 복습 2026-12-09 / 주간 퀴즈 2026-12-07

        LocalDate joined = LocalDate.of(2026, 11, 17);            // 월은 1부터 센다
        Period sinceJoin = Period.between(joined, today);         // 달력 단위 길이
        long days = ChronoUnit.DAYS.between(joined, today);       // 총 일수
        System.out.println(sinceJoin + " = " + days + "일");      // P19D = 19일

        Instant requested = now.minusMillis(2_350);
        Duration took = Duration.between(requested, now);         // 정확한 길이
        System.out.println("분석 소요 " + took.toMillis() + "ms"); // 2350ms

        ZonedDateTime inNewYork = now.atZone(ZoneId.of("America/New_York"));
        System.out.println(now.atZone(SEOUL).format(FMT) + " = " + inNewYork.format(FMT));
        // 2026-12-06 10:30 +09:00 = 2026-12-05 20:30 -05:00
    }
}
```

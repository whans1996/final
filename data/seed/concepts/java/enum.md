---
name: enum 활용
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/java/javaOO/enum.html
---

## summary

enum은 가능한 값이 몇 개로 정해진 집합을 하나의 타입으로 만든다. enum도 클래스라서 상수마다 값을 담는 필드, 생성자, 메서드를 함께 둘 수 있고, 잘못된 값이 들어올 틈을 컴파일 단계에서 막는다.

## body

## 핵심
- enum 타입 변수에는 선언에 적힌 상수 중 하나(또는 `null`)만 들어간다. 문자열이나 정수 상수로 상태를 나타낼 때처럼 오타 값이 섞이지 않는다.
- 상수 옆 괄호의 값은 생성자로 전달된다. `FIRST(1)`이면 생성자가 1을 받아 필드에 담는다.
- 컴파일러가 `values()`(선언 순서의 전체 배열)와 `valueOf(String)`(이름으로 상수 찾기)을 만들어 준다. 모든 enum은 `name()`·`ordinal()`도 가진다.
- 상수는 타입마다 하나씩만 존재하므로 `==`로 비교해도 된다.

## 주의
- 필드나 메서드를 두려면 상수 목록을 본문 맨 앞에 쓰고 세미콜론으로 끝내야 한다.
- 생성자에 `public`이나 `protected`를 붙일 수 없다. `new`로 상수를 더 만들 수 없게 하려는 규칙이다.
- DB나 JSON에 저장할 때는 `ordinal()` 숫자보다 `name()` 문자열을 쓰는 편이 안전하다. 상수 순서를 바꾸면 숫자의 뜻이 바뀐다.

## summary-beginner

enum은 고를 수 있는 보기가 정해진 객관식 문항 같아요. 보기에 없는 답은 적을 수 없어서, 이상한 값이 들어와 프로그램이 헷갈리는 일을 막아 줘요.

## summary-junior

`enum ReviewStep { FIRST(1), SECOND(3), ...; }`처럼 상수 목록 뒤에 필드·생성자·메서드를 둔다. 상수별 동작은 메서드 안의 `switch`로 나누고, 상수를 키로 쓰는 맵은 `EnumMap`을 쓴다. 문자열은 `valueOf`로 바꾸되 없는 이름이면 예외가 난다.

## summary-senior

enum은 인스턴스 집합을 선언에 고정해 값과 그 값에 딸린 데이터·동작을 한 타입에 모은다. 대신 상수가 컴파일 시점에 정해져 있어야 하고 다른 클래스를 상속할 수 없으므로, 운영 중에 늘어나는 목록에는 맞지 않는다.

## body-beginner

시험지의 객관식 문항을 떠올려 보세요. 보기 ①②③④ 중에서만 고를 수 있고 "⑤ 아무거나"는 쓸 수 없어요. enum도 미리 정한 보기 중 하나만 변수에 넣을 수 있게 하는 타입이에요.

예제의 `ReviewStep`은 복습 단계를 나타내요. 보기는 `FIRST`(첫 복습), `SECOND`, `THIRD`, `MASTERED`(다 외움) 넷뿐이에요. 단계마다 "다음 복습까지 며칠"이라는 숫자도 함께 들고 있어서, `FIRST`는 1일 뒤, `SECOND`는 3일 뒤처럼 날짜를 계산할 수 있어요. 퀴즈를 맞히면 다음 단계로, 틀리면 다시 `FIRST`로 돌아가요.

만약 단계를 그냥 문자열 `"second"`로 적었다면, 누가 `"secnod"`라고 잘못 써도 프로그램은 몰라요. enum으로 만들면 없는 이름은 컴파일할 때 바로 걸려요.

## 용어
- **상수**: enum에 미리 적어 둔 값 하나하나예요. 이름은 보통 대문자로 써요.
- **필드**: 객체가 들고 있는 값이에요. 예제의 `daysUntilNext`예요.
- **생성자**: 상수가 만들어질 때 괄호 안 값을 받아 필드에 넣는 부분이에요.
- **메서드**: 객체가 할 수 있는 동작이에요. 예제의 `next()`, `dueFrom()`이에요.
- **컴파일**: 코드를 실행하기 전에 자바가 검사하고 번역하는 단계예요.

## 언제 보게 되나
- 회원 등급, 분석 진행 상태, 학습 수준처럼 값이 몇 개로 정해진 것을 다루는 코드에서 만나요.
- 오류 코드에 HTTP 상태와 메시지를 묶어 두는 코드에서도 볼 수 있어요.

## body-junior

## 선언 순서
1. 상수 목록을 본문 첫머리에 적는다. 필드나 메서드가 뒤따르면 마지막 상수 뒤에 세미콜론을 찍는다.
2. 필드는 `private final`로 두어 상수가 들고 있는 값이 바뀌지 않게 한다.
3. 생성자를 둔다. 접근 제어자를 생략해도 `private`으로 다룬다.
4. 메서드를 둔다. 예제의 `next(boolean correct)`는 `switch (this)`로 상수마다 다음 단계를 정한다.

## 예제에서 볼 것
- `switch` 식이 네 상수를 모두 다루므로 `default`가 없어도 컴파일된다. 나중에 상수를 추가하면 이 `switch`가 컴파일 오류를 내서 빠진 분기를 알려 준다.
- `ReviewStep.valueOf("THIRD")`는 이름이 정확히 같아야 한다. `"third"`처럼 대소문자가 다르면 `IllegalArgumentException`이 난다. 외부 입력을 바꿀 때는 이 예외를 처리해 두는 편이 좋다.
- `EnumMap`은 키를 상수 선언 순서로 유지하고 내부를 배열로 다뤄 가볍다. 출력이 `{FIRST=2, SECOND=1}`로 넣은 순서와 상관없이 정렬되어 나온다.

## 주의
- 모든 enum은 이미 `java.lang.Enum`을 물려받았으므로 `extends`를 쓸 수 없다. 인터페이스 구현(`implements`)은 된다.
- `values()`는 부를 때마다 새 배열을 만든다. 자주 부르는 반복문 안이라면 결과를 변수에 담아 쓰는 편이 좋다.

## body-senior

## 값과 동작을 한곳에
enum의 설계 핵심은 상수가 정수가 아니라 객체라는 점이다. 생성자를 바깥에서 부를 수 없으니 인스턴스 집합이 선언에 고정되고, 각 상수는 자기 데이터와 동작을 가진다. 그래서 "복습 단계가 몇 일 뒤인가"를 서비스 코드 곳곳의 `if`로 흩어 두는 대신 `ReviewStep`에 모을 수 있다. 새 단계를 추가할 때 고칠 곳이 enum 하나로 줄고, 예제처럼 `switch` 식을 쓰면 빠진 분기를 컴파일러가 찾아 준다.

## 상수마다 다른 동작
상수별 동작이 길어지면 enum 안에 추상 메서드를 선언하고 상수마다 `{ ... }` 본문으로 구현하는 방법도 있다. `switch` 한 곳에 모으는 방식은 전체 규칙을 한눈에 보기 좋고, 상수별 본문은 상수와 동작을 나란히 두기 좋다. 규칙이 서로 얽혀 있는지 독립적인지로 고르기를 권한다.

## 대가와 경계
- 상속을 포기했다. 여러 enum이 공통 동작을 가져야 하면 인터페이스를 함께 구현하게 하고, 공통 로직은 인터페이스의 default 메서드나 별도 클래스로 둔다.
- 목록이 코드에 박힌다. 관리자가 화면에서 항목을 추가하는 카테고리처럼 운영 중에 바뀌는 집합을 enum으로 만들면 항목 하나에도 배포가 필요하다. 그런 집합은 DB 테이블로 두는 편이 맞다.
- 저장 형식이 계약이 된다. 상수 이름을 DB에 저장했다면 상수 이름을 바꾸는 일은 데이터 마이그레이션이 필요한 변경이다.

## example

```java
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

enum ReviewStep {
    FIRST(1), SECOND(3), THIRD(7), MASTERED(30);         // 상수 목록이 맨 앞, 세미콜론으로 끝

    private final int daysUntilNext;                     // 상수마다 다른 값

    ReviewStep(int daysUntilNext) {                      // 제어자가 없어도 private으로 다룬다
        this.daysUntilNext = daysUntilNext;
    }

    ReviewStep next(boolean correct) {                   // 상태 전이 규칙을 enum 안에 둔다
        if (!correct) {
            return FIRST;
        }
        return switch (this) {                           // 네 상수를 모두 다뤄 default가 없다
            case FIRST -> SECOND;
            case SECOND -> THIRD;
            case THIRD, MASTERED -> MASTERED;
        };
    }

    LocalDate dueFrom(LocalDate today) {
        return today.plusDays(daysUntilNext);
    }
}

class ReviewDemo {
    public static void main(String[] args) {
        LocalDate today = LocalDate.of(2026, 12, 6);
        ReviewStep step = ReviewStep.FIRST;
        for (boolean correct : new boolean[] {true, true, false, true}) {
            step = step.next(correct);
            System.out.println(step + " → " + step.dueFrom(today));
        }
        // SECOND → 2026-12-09, THIRD → 2026-12-13, FIRST → 2026-12-07, SECOND → 2026-12-09

        System.out.println(ReviewStep.valueOf("THIRD").name()); // THIRD ("third"면 예외)

        Map<ReviewStep, Integer> cards = new EnumMap<>(ReviewStep.class);
        cards.merge(ReviewStep.SECOND, 1, Integer::sum);
        cards.merge(ReviewStep.FIRST, 2, Integer::sum);
        System.out.println(cards);                               // {FIRST=2, SECOND=1}
        System.out.println(step == ReviewStep.SECOND);           // true: 상수는 하나뿐이라 == 비교
    }
}
```

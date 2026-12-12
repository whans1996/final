---
name: 패턴 매칭 switch와 record 패턴 (Java 21)
category: java
difficulty: SENIOR
reference: https://docs.oracle.com/en/java/javase/21/language/pattern-matching-switch.html
prereq: switch 식과 instanceof 패턴 매칭, record, sealed 클래스와 인터페이스
---

## summary

Java 21의 패턴 매칭 switch는 값이 같은지뿐 아니라 어떤 타입인지, record라면 안에 무엇이 들었는지까지 보고 분기한다. `when` 가드와 `case null`을 쓸 수 있고, sealed 타입을 다루면 빠진 경우를 컴파일러가 찾아 준다.

## body

## 핵심
- 타입 패턴 `case Choice c ->`는 타입 확인과 형변환, 변수 선언을 한 번에 한다.
- record 패턴 `case Submission(long id, Choice(int i)) ->`는 record의 구성 요소를 꺼내며, 안쪽에 다른 패턴을 겹쳐 쓸 수 있다.
- `when` 뒤에 조건을 붙이면 패턴이 맞고 조건도 참일 때만 그 case를 고른다.
- `case null ->`로 null을 switch 안에서 처리한다. null을 다루는 case가 없으면 선택식이 null일 때 `NullPointerException`이 난다.
- 선택식 타입이 sealed라면 허용된 하위 타입을 모두 다룰 때 `default` 없이 컴파일된다.

## 주의
- 앞의 case가 뒤 case에 맞는 값을 모두 먼저 가져가면(예: 넓은 타입이 좁은 타입보다 앞) 컴파일 오류다. 좁은 타입과 가드가 붙은 case를 위에 둔다.
- 이 문법은 Java 21에서 정식 기능이 되었다. 그보다 낮은 버전으로 컴파일하는 프로젝트에서는 `if (x instanceof T t)` 연쇄로 써야 한다.

## summary-beginner

패턴 매칭 switch는 들어온 물건의 "종류와 내용"을 보고 갈 곳을 정하는 분류 기계예요. 값이 정확히 같은지만 보던 예전 switch와 달리, 상자 종류와 상자 안 내용, 추가 조건까지 보고 나눠요.

## summary-junior

`switch (submission)`에서 `case Submission(long id, Choice(int i)) when i == 2 ->`처럼 record 패턴과 가드를 쓰고, `case null`로 null을 처리한다. 좁은 case를 먼저 두고, sealed 타입을 빠짐없이 다루면 `default`가 필요 없다.

## summary-senior

패턴 매칭 switch는 데이터와 그 데이터를 다루는 연산을 분리하는 설계를 언어 차원에서 지원한다. 새 연산을 추가하기는 쉬워지지만, 새 하위 타입을 추가하면 그 타입을 다루는 모든 switch를 고쳐야 한다. 완전성 검사가 그 수정 지점을 알려 준다.

## body-beginner

우체국 분류 기계를 떠올려 보세요. 들어온 우편물이 편지인지 소포인지 먼저 보고, 소포라면 무게가 얼마인지까지 확인해 "무거운 소포 칸", "가벼운 소포 칸"으로 보내요. 패턴 매칭 switch도 들어온 값의 종류(타입)를 보고, 그 안에 든 내용까지 꺼내 확인한 뒤 갈 길을 정해요.

예제는 퀴즈 제출물(`Submission`)을 채점해요. 제출물 안에는 세 종류의 답 중 하나가 들어 있어요.
- `Choice`: 객관식 번호를 고른 답
- `ShortText`: 짧은 글로 쓴 답
- `Skipped`: 건너뛴 답

`case Submission(long id, Choice(int i)) when i == CORRECT_INDEX`는 "객관식 답이고, 고른 번호가 정답 번호이면"이라는 뜻이에요. 한 줄로 종류 확인, 번호 꺼내기, 조건 확인을 모두 해요. 제출물 자체가 없으면(null) `case null`이 "제출 없음"으로 처리해요.

## 용어
- **선택식**: `switch (s)`의 괄호 안 값이에요. 이 값을 보고 갈 길을 골라요.
- **패턴**: "이 타입이면 이 이름으로 받겠다"는 표현이에요. `Choice c`처럼 써요.
- **record**: 값을 담는 클래스를 짧게 만드는 문법이에요. 괄호 안에 담을 값들을 적어요.
- **가드(`when`)**: 패턴 뒤에 붙이는 추가 조건이에요.
- **sealed**: "이 타입의 하위 타입은 이것들뿐"이라고 명단을 정해 두는 표시예요.
- **null**: 아무것도 가리키지 않는 값이에요.

## 언제 보게 되나
- 이벤트 종류, 응답 종류, 결제 수단처럼 정해진 몇 가지 모양 중 하나인 데이터를 나눠 처리하는 최신 자바 코드에서 만나요.
- sealed 인터페이스와 record 여러 개를 함께 선언한 코드 근처에서 볼 수 있어요.

## body-junior

## 예제로 보는 규칙
1. `grade`의 선택식 타입은 `Submission`이다. 위에서부터 차례로 맞춰 보고 처음 맞는 case 하나만 실행한다.
2. `Choice(int i)` 가드 case가 `Choice c` case보다 위에 있다. 가드가 붙은 case는 뒤 case를 가리지 않으므로 이 순서가 맞다. 순서를 뒤집으면 가드 case에 도달할 수 없어 컴파일 오류다.
3. `ShortText(String t) when t.isBlank()` 뒤에 가드 없는 `ShortText(String t)`를 두어 나머지 글 답을 받는다.
4. `Skipped()`는 구성 요소가 없는 record 패턴이다.
5. `QuizAnswer`가 sealed이고 `Choice`·`ShortText`·`Skipped`를 모두 다뤘으므로 `default`가 없다.
6. `describe(Object)`처럼 선택식이 sealed가 아닌 타입이면 모든 값을 다룰 수 없으니 `default`나 `case Object o` 같은 포괄 case가 필요하다.

## 선택식과 변수 범위
- 선택식에는 참조 타입과 `char`·`byte`·`short`·`int`(및 래퍼)를 쓸 수 있다. `long`·`float`·`double`·`boolean`은 Java 21 기준으로 쓸 수 없다.
- 패턴 변수(`id`, `i`, `t`)는 그 case의 오른쪽에서만 쓸 수 있다.

## 주의
- null과 나머지를 한 줄에서 처리하려면 `case null, default ->`를 쓴다. 패턴과 null을 한 case에 섞을 수는 없다.
- 콜론(`:`) 형태로 쓸 때 패턴 case로 흘러 들어가는 fall-through는 컴파일 오류다. 화살표 형태를 쓰는 편이 안전하다.
- record 패턴의 구성 요소 타입은 `var`로 줄일 수 있다(`Submission(var id, var a)`). 다만 타입이 보이지 않으면 읽기 어려워진다.

## body-senior

## 데이터 중심 설계
지금까지 자바에서 "종류마다 다른 동작"은 보통 하위 클래스가 메서드를 재정의하는 다형성으로 풀었다. 이 방식은 새 종류를 추가하기 쉽지만, 새 연산(채점, 통계, 화면 표시)을 추가하려면 모든 클래스를 고쳐야 한다. sealed 타입 + record + 패턴 매칭 switch는 반대 방향을 택한다. 데이터는 단순한 record로 두고 연산은 switch 하나로 모으므로 새 연산은 메서드 하나로 끝난다. 대신 새 종류(예: `Voice` 답)를 추가하면 모든 switch가 영향을 받는다. 이때 `default` 없이 쓴 switch는 컴파일 오류로 수정 지점을 전부 알려 주므로, 의도적으로 `default`를 빼 두는 편이 변경에 강하다.

## 실행 시점의 어긋남
완전성은 컴파일할 때 검사한다. switch를 담은 클래스를 컴파일한 뒤 sealed 계층에 하위 타입을 추가하고 그 계층만 다시 컴파일하면, 예전 switch는 새 타입을 만나 실행 중 `MatchException`을 던진다. 계층을 다른 모듈이나 라이브러리로 배포한다면, 하위 타입 추가를 호환성이 깨지는 변경으로 다루고 사용하는 쪽도 다시 컴파일하게 하는 편이 안전하다.

## 고르는 기준
- 종류가 닫혀 있고 연산이 자주 늘어나는 도메인(응답 종류, 이벤트, 결과 타입)은 패턴 매칭 switch가 맞다.
- 바깥 팀이 종류를 계속 추가하는 확장 지점이라면 인터페이스와 재정의가 맞다. 이런 곳에 switch를 두면 종류가 추가될 때마다 switch를 쥔 쪽이 따라 고쳐야 한다.
- 가드가 길어지면 분기 규칙이 switch 안에 숨어 읽기 어렵다. 조건이 도메인 개념이라면 record의 메서드(예: `choice.isCorrect()`)로 옮기기를 권한다.

## example

```java
import java.util.Arrays;
import java.util.List;

sealed interface QuizAnswer permits Choice, ShortText, Skipped { }
record Choice(int index) implements QuizAnswer { }
record ShortText(String text) implements QuizAnswer { }
record Skipped() implements QuizAnswer { }

record Submission(long memberId, QuizAnswer answer) { }

class Grading {
    static final int CORRECT_INDEX = 2;

    static String grade(Submission s) {
        return switch (s) {
            case null -> "제출 없음";                              // null도 case로 처리
            case Submission(long id, Choice(int i)) when i == CORRECT_INDEX -> id + "번: 정답";
            case Submission(long id, Choice c) -> id + "번: 오답(" + c.index() + "번 선택)";
            case Submission(long id, ShortText(String t)) when t.isBlank() -> id + "번: 빈 답안";
            case Submission(long id, ShortText(String t)) -> id + "번: 서술형 채점 대기(" + t.length() + "자)";
            case Submission(long id, Skipped()) -> id + "번: 건너뜀";
        };   // QuizAnswer가 sealed라 default 없이 완전하다
    }

    static String describe(Object o) {                         // sealed가 아니면 포괄 case가 필요
        return switch (o) {
            case Integer n when n < 0 -> "음수 점수";
            case Integer n -> "점수 " + n;
            case String str -> "문자열 " + str.length() + "자";
            default -> "기타 " + o.getClass().getSimpleName();
        };
    }

    public static void main(String[] args) {
        List<Submission> inbox = Arrays.asList(
                new Submission(1, new Choice(2)),
                new Submission(2, new Choice(4)),
                new Submission(3, new ShortText("불변 데이터 운반자")),
                new Submission(4, new Skipped()),
                null);
        inbox.forEach(s -> System.out.println(grade(s)));
        // 1번: 정답 / 2번: 오답(4번 선택) / 3번: 서술형 채점 대기(10자) / 4번: 건너뜀 / 제출 없음
        System.out.println(describe(-5) + ", " + describe("record") + ", " + describe(3.0));
        // 음수 점수, 문자열 6자, 기타 Double
    }
}
```

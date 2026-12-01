---
name: 패턴 매칭 switch와 record 패턴 (Java 21)
category: java
difficulty: SENIOR
reference: https://docs.oracle.com/en/java/javase/21/language/pattern-matching-switch.html
---

## summary

Java 21부터 switch에서 값뿐 아니라 타입으로 분기하고(case Circle c), record를 분해(case Point(int x, int y))할 수 있다. sealed 인터페이스와 함께 쓰면 모든 경우를 처리했는지 컴파일러가 확인한다.

## body

## 핵심
- **Java 21부터** 쓸 수 있다. 바이브노트 백엔드는 Java 17이라 이 문법이 컴파일되지 않지만, 분석하는 저장소에서는 만날 수 있다.
- `case 타입 변수 ->`: 타입별 분기와 형변환을 한 번에 한다.
- `case Record(타입 a, 타입 b) ->`: record의 구성 요소를 바로 꺼낸다.
- `case X x when 조건 ->`: 가드 조건을 붙인다.
- `sealed interface Shape permits Circle, Square`처럼 하위 타입을 닫아 두면 `default` 없이도 빠진 경우를 컴파일 오류로 알려 준다.
- `case null ->`로 null도 switch 안에서 처리할 수 있다.

## Java 17에서는
같은 일을 `if (shape instanceof Circle c) ... else if ...` 연쇄로 한다.

## 주의
- 위쪽 case가 아래 case를 항상 가리면(더 넓은 타입이 먼저) 컴파일 오류가 난다. 좁은 타입부터 쓴다.

## summary-beginner

패턴 매칭 switch는 "들어온 게 어떤 모양인지" 보고 갈 길을 고르는 분류대예요. 값이 정확히 같은지만 보던 예전 switch와 달리, 종류(타입)와 조건으로 나눌 수 있어요.

## summary-junior

`switch`의 선택식에 참조 타입을 넣고 `case Rectangle r ->`처럼 타입 패턴, `case Pair<I>(I i, C c) ->`처럼 record 패턴, `when` 가드, `case null`을 쓸 수 있다. sealed 타입이면 `default` 없이 완전성을 검사한다.

## summary-senior

패턴 매칭 switch는 `if-else instanceof` 연쇄를 완전성·지배 관계를 컴파일러가 검사하는 하나의 식으로 바꾼다. 대신 sealed 계층이 바뀌면 switch를 담은 클래스도 다시 컴파일해야 한다.

## body-beginner

택배 분류대를 떠올려 보세요. 상자가 오면 "작은 상자는 왼쪽, 냉장 상자는 오른쪽, 깨지기 쉬운 상자 중 무거운 건 따로"처럼 모양과 조건을 보고 길을 정해요. 패턴 매칭 switch도 들어온 값이 어떤 타입인지 확인하고, 맞으면 그 타입의 변수로 바로 꺼내 써요. 예전에는 `if (s instanceof Rectangle r) ... else if ...`를 길게 이어 썼지만, 이제는 `switch` 하나로 깔끔하게 나눌 수 있어요.

## 용어
- 선택식(selector): `switch (s)`의 괄호 안 값이에요. 이 값을 보고 갈 길을 골라요.
- 패턴: `Rectangle r`처럼 "이 타입이면 r이라는 이름으로 받겠다"는 표현이에요.
- 가드(`when`): `case String s when s.length() == 1`처럼 패턴에 붙이는 추가 조건이에요.
- record 패턴: record의 구성 요소를 괄호 안에서 바로 꺼내는 패턴이에요.

## 언제 보게 되나
- AI가 만든 최신 자바 코드에서 도형, 이벤트, 응답 종류처럼 여러 하위 타입을 나눠 처리할 때 보게 돼요.
- sealed 인터페이스와 짝을 이뤄 자주 나와요.

## body-junior

## 핵심
- 선택식은 아무 참조 타입이나 `int`일 수 있다. `long`·`float`·`double`·`boolean`은 안 된다.
- `case Rectangle r -> ...`는 타입이 맞으면 `r`로 바로 쓴다. 화살표(`->`)와 콜론(`:`) 형태 모두 쓸 수 있다.
- `case String s when s.length() == 1 ->`처럼 가드를 붙이면 case 안의 if문을 밖으로 꺼낼 수 있다.
- `case null ->`로 null을 따로 처리한다. null label이 없는데 선택식이 null이면 예전처럼 `NullPointerException`이 난다.

## 순서
1. 컴파일러는 앞 case가 뒤 case를 항상 가리는지(지배 관계)를 검사한다.
2. 그래서 좁은 타입·가드가 붙은 case를 먼저, 넓은 타입을 나중에 둔다. `case CharSequence cs` 뒤의 `case String s`는 앞 case에 지배되어 컴파일 오류다.
3. 모든 경우를 다루지 못하면 `default`나 마지막 포괄 패턴을 둔다. 선택식 타입이 sealed라 허용된 하위 타입을 모두 다뤘다면 `default`가 필요 없다.
4. 실행할 때는 위에서부터 차례로 맞춰 보고 처음 맞는 case 하나만 실행한다. 지배 관계 검사가 필요한 이유다.

## 주의
- `case null, String s`는 잘못된 조합이다. null과 나머지를 묶으려면 `case null, default ->`를 쓴다.
- 콜론 형태에서 패턴 case로 흘러 들어가는 fall-through는 컴파일 오류다. 패턴 변수의 범위는 자기 case 문장 그룹까지다.
- `case Object obj`는 null에 맞지 않는다. null 처리를 기대하면 `case null`을 명시한다.

## body-senior

패턴 매칭 switch는 선택식이 상수와 정확히 같은지 보던 switch를 "어떤 패턴에 맞는가"를 보는 구조로 넓혔다. 얻은 것은 컴파일러 검사다. 앞 case가 뒤 case를 항상 가리면 지배 관계 오류로, 빠진 경우가 있으면 완전성 오류로 알려 준다. `if-else instanceof` 연쇄에서는 이런 검사가 없어 마지막 `else`에서 예외를 던지는 식으로 방어해야 한다.

sealed 계층과 함께 쓸 때 진가가 나온다. 허용된 하위 클래스를 모두 다루면 `default` 없이 컴파일되고, 제네릭 sealed 타입이면 `I<Integer>`처럼 타입 인자로 불가능한 하위 타입을 빼고 따진다. `default`를 두지 않아야 새 하위 타입이 추가됐을 때 컴파일러가 빠진 분기를 알려 줄 수 있다.

실제 위험은 컴파일 시점과 실행 시점이 어긋날 때다. switch를 담은 클래스를 컴파일한 뒤 sealed 계층을 바꿔 다시 컴파일하면, 컴파일 때는 완전했던 switch가 실행 중 `MatchException`을 던질 수 있다. 문서는 이런 변경을 마이그레이션 비호환으로 보고 switch를 담은 클래스를 다시 컴파일하라고 한다. 계층을 다른 모듈에 공개한다면 하위 타입 추가를 배포 단위의 호환성 변경으로 다루는 편이 안전하다.

null 처리도 선택지가 생겼다. 예전처럼 switch 앞에서 null을 걸러도 되고, `case null`이나 `case null, default`로 switch 안에 모아도 된다.

## example

```java
sealed interface Result permits Success, Failure { }
record Success(String data) implements Result { }
record Failure(String code, String message) implements Result { }
```

```java
String render(Result result) {
    return switch (result) {
        case Success(String data) -> "성공: " + data;
        case Failure(String code, String msg) when code.startsWith("LLM") -> "AI 오류: " + msg;
        case Failure(String code, String msg) -> "오류(" + code + "): " + msg;
    };   // sealed라 default 불필요
}
```

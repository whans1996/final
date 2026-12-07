---
name: switch 식과 instanceof 패턴 매칭
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/17/language/switch-expressions-and-statements.html
prereq: enum 활용
---

## summary

switch 식(Java 14+)은 화살표 갈래로 값을 바로 만들어 switch 전체를 하나의 값으로 쓰게 하고, 다음 갈래로 흘러내리는 실수를 없앤다. instanceof 패턴(Java 16+)은 타입 확인과 형변환, 변수 선언을 한 번에 한다.

## body

## 핵심
- `case GOOD, EASY -> 값;`처럼 화살표 갈래는 맞는 갈래 하나만 실행하고 끝난다. `break`가 필요 없다.
- switch 식은 값을 돌려주므로 `int days = switch (rating) { ... };`처럼 대입하거나 `return`에 바로 쓸 수 있다.
- 갈래에서 여러 문장이 필요하면 중괄호 블록을 쓰고 `yield 값;`으로 결과를 정한다.
- switch 식은 가능한 모든 값을 다뤄야 한다. enum이라면 상수를 모두 적거나 `default`를 둔다.
- `if (answer instanceof String text)`가 참이면 그 안에서 `text`를 바로 `String`으로 쓴다.

## 주의
- 콜론(`case X:`) 형태의 switch 문은 `break`를 빠뜨리면 다음 갈래까지 실행된다. 새로 쓰는 분기는 화살표 형태를 고르는 편이 좋다.
- enum 상수를 모두 다룬 switch 식에 `default`를 넣으면, 나중에 상수가 늘어도 컴파일러가 알려 주지 않는다. 넣을지는 의도를 정하고 고르기를 권한다.

## summary-beginner

switch 식은 버튼을 누르면 그 버튼의 결과 하나만 나오는 자판기 같아요. 예전 switch처럼 옆 버튼 결과까지 줄줄이 나오는 일이 없고, 나온 결과를 바로 변수에 담을 수 있어요.

## summary-junior

`return switch (rating) { case AGAIN -> 1; case GOOD, EASY -> { ...; yield n; } ... };`처럼 쓴다. 화살표 갈래는 흘러내리지 않고, enum 상수를 모두 다루면 `default`가 필요 없다. instanceof 패턴 변수는 조건이 참으로 확정되는 범위에서만 쓸 수 있다.

## summary-senior

switch 식은 분기를 값으로 만들고 완전성을 검사해 빠진 경우를 컴파일 시점에 드러낸다. 그 대가로 식 안에서 `break`·`continue`·`return`으로 바깥 흐름을 바꿀 수 없으므로, 값을 계산하는 일과 흐름을 바꾸는 일을 분리하게 된다.

## body-beginner

자판기를 떠올려 보세요. 콜라 버튼을 누르면 콜라 하나만 나와요. 그런데 고장 난 자판기는 콜라 버튼을 눌렀는데 사이다, 주스까지 줄줄이 나와요. 예전 `case X:` 형태의 switch는 `break`를 깜빡하면 이렇게 다음 갈래까지 실행됐어요. 예제의 `legacyLabel(HARD)`가 "어려움"이 아니라 "좋음"을 돌려주는 것이 그 실수예요.

화살표(`->`)를 쓰는 switch 식은 맞는 갈래 하나만 실행하고 끝나요. 게다가 결과를 값으로 돌려줘요. 예제의 `nextIntervalDays`는 복습 평가(`AGAIN`, `HARD`, `GOOD`, `EASY`)에 따라 다음 복습까지 며칠 기다릴지를 계산해서 바로 돌려줘요.

`instanceof` 패턴은 "이 답이 글자(String)라면 `text`라는 이름으로 받을게"라는 뜻이에요. 확인과 동시에 이름을 붙여 주니, 따로 바꿔 담는 코드를 쓰지 않아도 돼요.

## 용어
- **식**: 계산하면 값 하나가 나오는 코드예요. `1 + 2`처럼요.
- **문**: 값을 만들지 않고 일을 하는 코드예요. 예전 switch는 문이었어요.
- **fall-through**: 한 갈래가 끝난 뒤 멈추지 않고 다음 갈래로 흘러내리는 동작이에요.
- **`yield`**: switch 식의 블록 안에서 "이 값이 결과예요"라고 알리는 키워드예요.
- **enum**: 정해진 값 몇 개 중 하나만 고를 수 있는 타입이에요. 예제의 `Rating`이에요.
- **형변환**: 값을 다른 타입으로 바꿔 보는 것이에요. `(String) answer`처럼 써요.

## 언제 보게 되나
- 상태나 등급 enum에 따라 숫자, 메시지, 색상을 정하는 코드에서 만나요.
- 여러 타입이 올 수 있는 값(`Object`)을 받아 종류별로 처리하는 코드에서 `instanceof` 패턴을 볼 수 있어요.

## body-junior

## 예제로 보는 switch 식
1. `case AGAIN -> 1;`: 오른쪽 식의 값이 switch 식의 값이 된다.
2. `case GOOD, EASY -> { ... yield ...; }`: 여러 상수를 쉼표로 묶고, 블록 안에서 계산한 뒤 `yield`로 값을 낸다. 블록에서 `yield`를 빠뜨리면 컴파일 오류다.
3. 네 상수를 모두 다뤘으므로 `default`가 없다. `Rating`에 상수가 추가되면 이 switch가 컴파일 오류를 내 빠진 갈래를 알려 준다.
4. `legacyLabel`은 콜론 형태의 switch 문이다. `HARD` 갈래에 `break`가 없어 `GOOD` 갈래까지 실행된다.

## 예제로 보는 instanceof 패턴
- `answer instanceof String text && !text.isBlank()`: `&&` 오른쪽은 왼쪽이 참일 때만 실행되므로 거기서 `text`를 쓸 수 있다. `||`로 이으면 `text`가 확정되지 않아 쓸 수 없다.
- `if (!(answer instanceof Integer choice)) return ...;`: 부정형으로 걸러 내고 바로 빠져나가면, 그 아래 코드에서는 `choice`가 확정되어 쓸 수 있다.

## 주의
- switch 식 안에서 `return`, `break`, `continue`로 바깥 메서드나 반복문의 흐름을 바꿀 수 없다. 갈래에서 예외를 던지는 것은 된다.
- `break`는 switch 문에서, `yield`는 switch 식에서만 쓴다.
- 화살표 형태는 switch 문에도 쓸 수 있다. 값을 만들지 않는 분기라도 화살표 형태로 쓰면 fall-through 실수를 피한다.

## body-senior

## 문에서 식으로
예전 switch는 문이라, 결과를 얻으려면 변수를 미리 선언하고 갈래마다 대입해야 했다. 갈래 하나에서 대입이나 `break`를 빠뜨려도 컴파일러가 잡지 못하는 경우가 많았다. switch 식은 분기 결과를 값으로 만들어 "모든 갈래가 값을 낸다"는 것을 컴파일러가 확인하게 했다. 대신 식은 값 하나로 끝나거나 예외를 던져야 하므로, 식 안에서 바깥 반복문을 `continue`하는 식의 흐름 제어를 포기했다. 반복문 안에서 특정 값일 때 건너뛰어야 한다면 그 조건을 switch 밖에서 먼저 처리하기를 권한다.

## 완전성과 default의 선택
enum을 다루는 switch 식에서 상수를 모두 적고 `default`를 빼면, 상수 추가가 곧 컴파일 오류가 되어 수정 지점을 놓치지 않는다. 반대로 외부 라이브러리의 enum처럼 상수가 늘어날 수 있는데 다시 컴파일할 수 없는 상황이라면, 컴파일 뒤에 추가된 상수가 실행 중 오류(Java 21부터는 `MatchException`, 그 전에는 `IncompatibleClassChangeError`)로 이어질 수 있다. 내가 관리하는 enum은 `default` 없이, 바깥 enum은 의미 있는 `default`를 두는 식으로 소유권에 따라 고르는 편이 낫다.

## 흐름에 따른 변수 범위
instanceof 패턴 변수는 선언된 블록이 아니라 "조건이 참으로 확정되는 곳"에서만 보인다. 이 규칙 덕분에 부정형 검사 후 조기 반환하는 가드 스타일과 잘 맞는다. 다만 같은 이름의 필드가 있으면 패턴 변수가 범위 안에서 필드를 가리므로, 패턴 변수 이름은 필드와 겹치지 않게 짓는 편이 읽기 쉽다.

## 다음 단계
타입마다 다르게 처리하는 if 연쇄가 길어지면, Java 21의 패턴 매칭 switch로 옮겨 완전성 검사까지 받는 방법이 있다 (java/pattern-matching-switch 카드).

## example

```java
enum Rating { AGAIN, HARD, GOOD, EASY }

class SwitchDemo {
    // switch 식: 갈래마다 값을 내고, switch 전체가 하나의 값이 된다
    static int nextIntervalDays(Rating rating, int current) {
        return switch (rating) {
            case AGAIN -> 1;
            case HARD -> Math.max(1, current);
            case GOOD, EASY -> {                                 // 여러 상수를 한 갈래로
                int grown = current * 2;
                yield rating == Rating.EASY ? grown + 2 : grown; // 블록에서는 yield
            }
        };                                                       // 네 상수를 모두 다뤄 default 없음
    }

    // 예전 switch 문: break를 빠뜨리면 다음 갈래로 흘러내린다
    static String legacyLabel(Rating rating) {
        String label;
        switch (rating) {
            case AGAIN:
                label = "다시";
                break;
            case HARD:
                label = "어려움";                                // break가 없다
            case GOOD:
                label = "좋음";
                break;
            default:
                label = "쉬움";
        }
        return label;
    }

    // instanceof 패턴: 확인·형변환·변수 선언을 한 번에
    static String describe(Object answer) {
        if (answer instanceof String text && !text.isBlank()) {  // && 오른쪽에서 바로 text 사용
            return "서술형 " + text.length() + "자";
        }
        if (!(answer instanceof Integer choice)) {               // 부정형으로 걸러 내면
            return "알 수 없는 답";
        }
        return "객관식 " + choice + "번";                         // 여기서는 choice가 확정
    }

    public static void main(String[] args) {
        System.out.println(nextIntervalDays(Rating.GOOD, 3));    // 6
        System.out.println(nextIntervalDays(Rating.EASY, 3));    // 8
        System.out.println(legacyLabel(Rating.HARD));            // 좋음 (fall-through)
        System.out.println(describe("불변 객체") + ", " + describe(2) + ", " + describe(" "));
        // 서술형 5자, 객관식 2번, 알 수 없는 답
    }
}
```

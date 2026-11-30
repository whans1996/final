---
name: switch 식과 instanceof 패턴 매칭
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/17/language/switch-expressions-and-statements.html
---

## summary

Java 14의 switch 식은 화살표(->)로 값을 바로 돌려주고 break 누락 실수를 없앤다. Java 16의 instanceof 패턴 매칭은 타입 확인과 형변환을 한 번에 한다.

## body

## 핵심
- switch 식: `case A, B -> 값;` 형태로 쓰고, switch 전체가 값이 된다. 위에서 아래로 떨어지는(fall-through) 동작이 없다.
- enum을 switch 식으로 다룰 때 모든 상수를 처리하면 `default`가 없어도 된다. 상수가 새로 추가되면 컴파일 오류로 알려 준다.
- 여러 줄이 필요하면 블록 안에서 `yield 값;`으로 돌려준다.
- `if (obj instanceof String s)`: 확인이 통과하면 `s`를 바로 String으로 쓴다. 따로 `(String) obj` 형변환을 쓰지 않는다.

## AI 코드에서 보이는 모습
상태 enum(예: 분석 단계, 주문 상태)에 따라 메시지·진행률을 정하는 코드에서 자주 보인다. 예전 스타일 `case X: ... break;`와 섞여 있으면 새 문법으로 정리할 수 있다.

## 주의
- 화살표(`->`)와 콜론(`:`) 스타일을 한 switch 안에서 섞을 수 없다.
- `default`를 습관처럼 넣으면 enum 상수가 추가돼도 컴파일러가 알려 주지 못한다.

## summary-beginner

switch 식은 여러 갈래 중 하나를 골라 그 결과 값을 바로 돌려주는 문법이에요. 갈래 끝마다 "여기서 멈춰"를 적지 않아도 다음 갈래로 넘어가지 않아요.

## summary-junior

switch 식은 `case MONDAY, FRIDAY -> 6;`처럼 화살표 label로 값을 만들고, 블록이 필요하면 `yield`로 값을 돌려준다. 화살표 label은 fall-through가 없어 `break`가 필요 없다.

## summary-senior

switch 식은 분기를 값으로 만들고 완전성을 강제해 빠진 경우를 컴파일 시점에 드러낸다. 대신 식 안에서 `break`·`continue`·`return`으로 빠져나갈 수 없다.

## body-beginner

자판기를 떠올려 보세요. 버튼을 누르면 그 버튼의 음료 하나만 나오고, 옆 버튼 음료까지 같이 나오지는 않아요. switch 식의 화살표(`->`) 갈래도 이렇게 맞는 갈래 하나만 실행하고 끝나요. 예전 `case X:` 방식은 `break`를 깜빡하면 다음 갈래까지 줄줄이 실행되는 실수가 잦았어요. 또 switch 식은 결과를 값으로 돌려주니까, 변수를 미리 만들어 두고 갈래마다 값을 넣는 대신 `int n = switch (day) { ... };`처럼 바로 받을 수 있어요.

## 용어
- 식(expression): 계산하면 값 하나가 나오는 코드예요. `1 + 2`처럼요.
- 문(statement): 값을 만들지 않고 일을 하는 코드예요. 예전 switch는 문이었어요.
- fall-through: 한 갈래가 끝난 뒤 멈추지 않고 다음 갈래로 흘러 내려가는 동작이에요.
- `yield`: switch 식의 블록 안에서 "이 값이 결과예요"라고 알려 주는 키워드예요.

## 언제 보게 되나
- AI가 만든 코드에서 enum 상태에 따라 메시지나 숫자를 정할 때 자주 보게 돼요.
- 예전 `case X: ... break;` 코드와 섞여 있는 경우도 많아요.

## body-junior

## 핵심
- 화살표 label 형태는 `case label_1, label_2 -> 식;`, `-> throw ...;`, `-> { 블록 }` 셋 중 하나다. 이것을 switch labeled rule이라고 부른다.
- 화살표 오른쪽이 식이면 그 값이 switch 식의 값이 된다. 블록이면 `yield 값;`으로 값을 정한다.
- 콜론 형태(`case L:`)도 switch 식에 쓸 수 있고, 이때도 값은 `yield`로 돌려준다.
- `break`의 대상은 switch 문만, `yield`의 대상은 switch 식만 될 수 있다.

## 순서
1. 런타임은 화살표 왼쪽의 label 중 하나라도 맞으면 오른쪽 코드를 실행한다.
2. 실행이 끝나면 다른 갈래로 넘어가지 않고 switch를 빠져나간다.
3. switch 식은 값으로 정상 종료하거나 예외를 던져 비정상 종료해야 한다. 그래서 값을 만들지 않는 블록이나 문장 그룹은 컴파일 오류다.

## 주의
- switch 식은 완전해야 한다. 모든 가능한 값에 맞는 label이 있어야 하므로 보통 `default`가 필요하다. enum의 알려진 상수를 모두 다루면 컴파일러가 암묵적인 `default`를 넣는다.
- 화살표 블록에서 `yield`를 빠뜨리면 컴파일되지 않는다.
- 문서는 `case L ->` 사용을 권장한다. 콜론 형태는 `break`나 `yield`를 빠뜨리기 쉬워 의도하지 않은 fall-through가 생긴다.

## body-senior

switch 식은 분기 결과를 변수에 대입하던 패턴을 값을 돌려주는 식으로 바꾸고, 지루하고 잊기 쉬운 `break`를 화살표 label로 없앴다. 이로써 switch 문과 식이 갈린다. 문은 `break`의 대상이고 식은 `yield`의 대상이라, 어느 쪽을 쓰는지 코드에서 구분된다.

얻은 것 중 핵심은 완전성 검사다. switch 문과 달리 switch 식은 모든 값에 대응하는 label이 있어야 한다. enum 상수를 모두 다뤘다면 `default` 없이도 컴파일된다. 이때 `default`를 습관처럼 넣으면 새 상수가 추가돼도 다른 갈래로 조용히 흘러가 버리니, 모든 상수를 명시하는 편이 변화에 강하다.

포기한 것은 제어 흐름의 자유다. 식은 반드시 값 하나로 끝나거나 예외를 던져야 하므로, 식 안에서 `break`·`yield`·`return`·`continue`로 바깥으로 점프할 수 없다. 반복문 안에서 특정 값일 때 `continue`하고 싶다면 switch 식 밖에서 조건을 먼저 처리하거나, 값을 만드는 일과 흐름을 바꾸는 일을 나누는 편이 낫다.

화살표 label은 switch 문에도 쓸 수 있으므로, 값을 만들지 않고 부수 효과만 있는 분기라도 콜론 형태 대신 화살표 형태를 고르면 fall-through 실수를 피할 수 있다.

## example

```java
enum Status { FETCHING, EXPLAINING, QUIZ, DONE, FAILED }
```

```java
int progress = switch (status) {
    case FETCHING -> 10;
    case EXPLAINING, QUIZ -> 60;
    case DONE -> 100;
    case FAILED -> {
        log.warn("분석 실패");
        yield 0;
    }
};   // 모든 상수를 다뤘으므로 default 불필요
```

```java
// instanceof 패턴 매칭 (Java 16+)
if (ex instanceof BusinessException be) {
    return be.getErrorCode();
}
```

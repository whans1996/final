---
name: sealed 클래스와 인터페이스
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/17/language/sealed-classes-and-interfaces.html
---

## summary

sealed(Java 17)는 어떤 클래스가 이 타입을 상속·구현할 수 있는지 permits로 정해 두는 문법이다. 하위 타입이 닫혀 있으므로 "가능한 경우가 이것뿐"임을 컴파일러가 안다.

## body

## 핵심
- `sealed interface Shape permits Circle, Square { }`: Circle과 Square만 Shape를 구현할 수 있다.
- 허용된 하위 타입은 `final`, `sealed`, `non-sealed` 중 하나를 선언해야 한다. record는 자동으로 final이라 잘 어울린다.
- 결과 타입(성공·실패), 이벤트 종류, 결제 수단처럼 경우의 수가 정해진 모델에 쓴다.
- Java 21의 패턴 매칭 switch와 함께 쓰면 `default` 없이 모든 경우를 처리했는지 컴파일러가 확인한다.

## 주의
- 같은 패키지(모듈을 쓰면 같은 모듈)에 있어야 permits로 묶을 수 있다.
- 나중에 하위 타입을 자주 추가해야 하는 확장 지점에는 맞지 않는다.

## summary-beginner

sealed는 "이 가족에는 이 아이들만 들어올 수 있어요"라고 명단을 정해 두는 문법이에요. 명단에 없는 클래스는 상속하거나 구현할 수 없어요.

## summary-junior

`sealed` 제어자와 `permits` 절로 상속·구현할 수 있는 클래스를 지정한다. 허용된 하위 클래스는 sealed 클래스를 직접 상속하고 `final`·`sealed`·`non-sealed` 중 정확히 하나를 선언해야 한다.

## summary-senior

sealed는 상속을 코드 재사용이 아니라 도메인의 가능한 경우를 모델링하는 도구로 쓰게 한다. 계층을 닫아 컴파일러가 경우를 알게 하는 대신, 하위 타입을 같은 모듈이나 패키지에 두어야 한다.

## body-beginner

회원제 동아리를 떠올려 보세요. 회원 명단에 이름이 있는 사람만 동아리 이름을 걸고 활동할 수 있어요. sealed 클래스도 `permits` 뒤에 "나를 상속할 수 있는 클래스" 명단을 적어 두고, 명단 밖의 클래스가 상속하려 하면 막아요. 예를 들어 도형 라이브러리에서 원, 정사각형, 직사각형만 도형으로 인정하고 라이브러리를 쓰는 사람이 마음대로 새 도형을 추가하지 못하게 할 때 써요.

## 용어
- 상속: 기존 클래스의 필드와 메서드를 물려받아 새 클래스를 만드는 것이에요.
- `permits`: 상속을 허락할 클래스 명단을 적는 자리예요.
- `final`: 더는 아무도 상속할 수 없다는 표시예요.
- `non-sealed`: 명단 제한을 풀어서 누구나 다시 상속할 수 있게 하는 표시예요.

## 언제 보게 되나
- AI가 만든 최신 자바 코드에서 결과 타입(성공·실패)이나 이벤트 종류처럼 경우의 수가 정해진 모델에서 보게 돼요.
- record와 짝을 이뤄 `sealed interface ... permits` 아래에 record 여러 개가 나열된 모습이 흔해요.

## body-junior

## 핵심
- 선언: 클래스에 `sealed`를 붙이고, `extends`·`implements` 절 뒤에 `permits Circle, Square, Rectangle`을 적는다.
- 하위 클래스를 sealed 클래스와 같은 파일에 정의하면 `permits` 절을 생략할 수 있다.
- 인터페이스도 같다. `sealed interface Expr permits ConstantExpr, PlusExpr, ...`처럼 구현할 클래스와 확장할 인터페이스를 적는다.
- record는 암묵적으로 final이라 별도 제어자 없이 `permits`에 넣을 수 있다.

## 순서
1. sealed 클래스를 컴파일할 때 컴파일러는 허용된 하위 클래스 파일 모두에 접근할 수 있어야 한다. 하위 클래스가 다시 sealed라면 그 하위 클래스까지 필요하다.
2. 각 하위 클래스는 sealed 클래스를 직접 상속해야 한다.
3. 각 하위 클래스는 봉인을 어떻게 이어 갈지 `final`(끝), `sealed`(다시 명단 지정), `non-sealed`(제한 해제) 중 하나로 정한다.

## 주의
- 이름 있는 모듈이면 같은 모듈, 이름 없는 모듈이면 같은 패키지에 하위 클래스를 둬야 한다. 다른 패키지에 흩어 두면 같은 이름 있는 모듈일 때만 컴파일된다.
- 하위 클래스에 세 제어자 중 하나를 빠뜨리면 컴파일되지 않는다.
- `non-sealed`로 연 하위 클래스는 sealed 클래스가 그 아래 확장을 막을 수 없다.

## body-senior

상속의 주된 쓰임은 코드 재사용이지만, sealed는 도메인에 존재하는 가능성을 정의하고 엔티티 사이 관계를 고정하는 쪽에 초점을 둔다. 라이브러리 작성자가 클라이언트가 새 기본 도형을 선언하지 못하게 막고 싶을 때가 대표적이다. 봉인하면 허용할 클래스를 직접 지정하고 그 밖의 임의 클래스는 막을 수 있다.

닫힌 계층은 컴파일러에게 정보를 준다. 예를 들어 캐스트 검사가 sealed 계층을 따라간다. `Shape`가 `Polygon`만 허용하는 sealed 인터페이스라면, final 클래스 `UtahTeapot`으로의 캐스트는 절대 성공할 수 없으므로 컴파일 오류가 된다. final이 아닌 `Ring`으로의 캐스트는 하위 클래스가 생길 수 있어 허용된다.

설계 선택은 하위 클래스마다 내리는 세 가지 제어자다. `final`은 계층을 완전히 닫고, `sealed`는 한 단계 더 명단을 관리하며, `non-sealed`는 그 지점부터 확장을 연다. `non-sealed`를 한 곳이라도 두면 그 아래로는 알 수 없는 하위 클래스가 생기므로, 닫힌 계층이 주는 보장이 그 가지에서는 약해진다.

대가는 배치 제약이다. 하위 클래스가 같은 모듈이나 패키지에 있어야 하고 컴파일 시점에 모두 접근 가능해야 하므로, 외부 팀이 플러그인처럼 하위 타입을 추가하는 확장 지점에는 맞지 않는다. 그런 곳에는 일반 인터페이스나 `non-sealed` 가지를 둔다. 실행 중 계층을 확인해야 하면 `Class.isSealed()`와 `permittedSubclasses()`를 쓸 수 있다.

## example

```java
public sealed interface PaymentMethod permits Card, BankTransfer, Point { }
```

```java
public record Card(String number) implements PaymentMethod { }
public record BankTransfer(String bank, String account) implements PaymentMethod { }
public record Point(long amount) implements PaymentMethod { }
```

```java
// Java 17: instanceof 패턴 매칭으로 분기
String describe(PaymentMethod m) {
    if (m instanceof Card c) return "카드 " + c.number().substring(12);
    if (m instanceof BankTransfer b) return b.bank() + " 이체";
    if (m instanceof Point p) return p.amount() + "포인트";
    throw new IllegalStateException();   // Java 21 switch에서는 불필요
}
```

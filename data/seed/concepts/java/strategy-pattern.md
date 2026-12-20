---
name: 전략 패턴 (Strategy)
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Comparator.html
prereq: 인터페이스와 다형성, 람다와 함수형 인터페이스
---

## summary

전략 패턴은 바꿔 끼울 수 있는 알고리즘을 인터페이스 뒤로 빼서, 사용하는 쪽이 구현을 몰라도 되게 하는 설계다. 자바의 `Comparator`가 대표적인 예로, 정렬 로직은 그대로 두고 비교 기준만 갈아 끼운다.

## body

## 핵심
- 알고리즘마다 클래스를 만들고 같은 인터페이스를 구현한다. 사용하는 객체(컨텍스트)는 인터페이스 타입만 안다.
- 실행 중에 전략을 바꿀 수 있고, 새 전략은 기존 코드를 고치지 않고 클래스를 추가해 넣는다.
- 자바 8 이후에는 메서드가 하나뿐인 인터페이스를 람다로 바로 넘길 수 있어, 전략 클래스를 따로 만들지 않아도 된다.
- 조건문(`if`/`switch`)으로 알고리즘을 고르던 코드를 객체 선택으로 바꾸는 방법이다.

## 주의
- 전략이 두세 개고 앞으로도 안 늘어날 것이면 `switch`가 더 단순하다. 패턴은 변하는 부분이 실제로 있을 때 쓴다.
- 전략이 상태를 가지면 여러 스레드에서 공유할 때 위험하다. 가능하면 상태 없이 만든다.

## summary-beginner

내비게이션에서 "최단 거리"와 "무료 도로 우선"을 고르는 것과 같아요. 길 안내 프로그램은 그대로고 길 찾는 규칙만 바꿔 끼워요. 새 규칙이 생겨도 프로그램은 고치지 않아도 돼요.

## summary-junior

알고리즘을 `interface`로 정의하고 구현체를 객체로 주입해 쓴다. `if`/`switch` 분기 대신 전략 선택으로 바꾸고, 메서드 하나짜리 전략은 람다로 넘긴다. `Comparator`, 스프링의 여러 구현체 주입이 같은 구조다.

## summary-senior

전략 패턴은 변하는 부분과 변하지 않는 부분을 인터페이스 경계로 나눈다. 개방-폐쇄 원칙을 구현하는 가장 흔한 방법이지만, 전략 선택 로직이 다른 곳의 조건문으로 옮겨 갈 뿐일 수 있다. 선택은 한 곳(팩토리·설정)에 모으고 전략은 무상태로 둔다.

## body-beginner

점심에 뭘 먹을지 정할 때 "가장 가까운 곳", "가장 싼 곳", "가장 평점 높은 곳"처럼 고르는 기준이 여러 개 있어요. 식당 목록은 그대로인데 기준만 바꾸면 순서가 달라져요.

코드에서도 똑같이 해요. 정렬하는 기계는 그대로 두고, "어떻게 비교할지"라는 기준을 따로 만들어서 필요할 때 끼워 넣어요. 이 기준 하나하나가 전략이에요.

이렇게 하면 좋은 점이 있어요.
- 새 기준(예: 가장 매운 곳)이 생겨도 기존 코드는 안 고쳐요.
- 기준마다 따로 테스트하기 쉬워요.

## 용어
- **전략**: 바꿔 끼울 수 있는 알고리즘 하나예요.
- **컨텍스트**: 전략을 가져다 쓰는 쪽이에요.
- **인터페이스**: 전략이 지켜야 할 약속(메서드 목록)이에요.
- **주입**: 전략 객체를 밖에서 넣어 주는 일이에요.

## 언제 보게 되나
- 할인 정책, 정렬 기준, 결제 수단처럼 "방식이 여러 가지"인 곳에서 만나요.
- `list.sort(Comparator...)`를 쓸 때도 이미 쓰고 있어요.

## body-junior

## 예제로 보는 쓰임
1. `DiscountPolicy`는 `discount(int price)` 하나만 가진 전략 인터페이스다. `NoDiscount`, `RateDiscount`는 클래스 구현체다.
2. `Checkout`은 정책을 생성자로 받아 `total`에서 호출만 한다. 정책 종류는 모른다.
3. `new Checkout(price -> 1000)`처럼 람다로 일회성 전략을 넣을 수 있다. 메서드가 하나뿐인 인터페이스라 가능하다.
4. `Comparator<String>`을 `sort`에 넘기는 것도 전략이다. `Comparator.comparing(String::length)`로 기준을 만들어 쓴다.
5. 스프링에서는 같은 인터페이스의 구현 빈을 `Map<String, 인터페이스>`로 받아 이름으로 전략을 고르는 방법을 쓴다.

## 주의
- 전략 인터페이스에 메서드를 계속 추가하면 구현체가 모두 깨진다. 작게 유지한다.
- 전략을 고르는 `switch`가 컨텍스트 안에 남아 있으면 패턴의 이점이 사라진다.
- 구현체가 늘면 이름이 비슷해 헷갈린다. 정책의 의미가 드러나게 짓는다.

## body-senior

## 변경 축을 찾는 일
전략은 "무엇이 자주 바뀌는가"에 대한 답이다. 할인 규칙이 해마다 바뀐다면 그 규칙을 전략으로 빼고, 결제 흐름 자체는 안정된 코드로 둔다. 변경 축이 없는데 미리 추상화하면 읽는 비용만 늘어난다. 같은 분기가 세 곳 이상에 반복될 때가 도입 시점의 신호다.

## 선택의 책임
전략을 바꿔 끼울 수 있게 되면 "누가 어떤 전략을 고르는가"가 새 문제가 된다. 설정 값으로 고르거나 팩토리, DI 컨테이너에 맡겨 선택을 한 곳으로 모은다. 선택 로직이 여러 곳에 흩어지면 조건문이 단지 위치만 옮긴 셈이다.

## 상태와 동시성
전략 객체를 싱글턴으로 공유하는 경우가 많으므로 무상태로 만드는 것이 안전하다. 필요한 값은 메서드 인자로 받는다. 람다는 쓰기 쉽지만 이름이 없어 로그·테스트에서 구분하기 어려우니, 중요한 정책은 이름 있는 클래스로 둔다.

## 피할 것
- 전략이 컨텍스트의 내부 필드를 직접 건드리는 구조. 필요한 데이터를 인자로 넘긴다.
- 구현체가 하나뿐이고 늘 일 없는데 인터페이스부터 만드는 일.

## diagram

flowchart LR
ctx[Checkout] --> st{DiscountPolicy}
st --> a[NoDiscount]
st --> b[RateDiscount]
st --> c[람다 전략]

## practice

- 정책이 자주 바뀌는 곳(할인·알림 방식·정렬 기준)을 `if` 대신 인터페이스와 구현체로 나눈다.
- 스프링에서는 구현체를 빈으로 등록하고 `Map<String, Policy>`로 받아 키로 고른다.
- 전략마다 단위 테스트를 따로 쓰고, 컨텍스트는 가짜 전략으로 테스트한다.

## interview

- **Q. 전략 패턴은 어떤 문제를 푸나요?**
  - 알고리즘을 인터페이스 뒤로 빼서, 사용하는 코드를 고치지 않고 구현을 바꾸거나 추가하게 한다. 조건문 분기를 줄인다.
- **Q. 자바 표준 라이브러리에서 전략 패턴의 예는요?**
  - `Comparator`가 대표적이다. 정렬 알고리즘은 같고 비교 기준을 `Comparator`로 넘긴다.
- **Q. 상태 패턴과 무엇이 다른가요?**
  - 구조는 비슷하지만, 전략은 사용하는 쪽이 외부에서 고르고, 상태는 객체 내부 상태에 따라 스스로 바뀐다.

## example

```java
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

interface DiscountPolicy {
    int discount(int price);
}

class NoDiscount implements DiscountPolicy {
    public int discount(int price) { return 0; }
}

class RateDiscount implements DiscountPolicy {
    private final int percent;

    RateDiscount(int percent) { this.percent = percent; }

    public int discount(int price) { return price * percent / 100; }
}

class Checkout {
    private final DiscountPolicy policy;       // 구현이 아니라 인터페이스에 의존

    Checkout(DiscountPolicy policy) { this.policy = policy; }

    int total(int price) { return price - policy.discount(price); }
}

class StrategyDemo {
    public static void main(String[] args) {
        System.out.println(new Checkout(new NoDiscount()).total(10_000));       // 10000
        System.out.println(new Checkout(new RateDiscount(10)).total(10_000));   // 9000
        System.out.println(new Checkout(price -> 1000).total(10_000));          // 9000, 람다 전략

        List<String> words = new ArrayList<>(List.of("kiwi", "banana", "fig"));
        words.sort(Comparator.comparing(String::length));      // 비교 기준이 전략
        System.out.println(words);                              // [fig, kiwi, banana]
        words.sort(Comparator.<String>naturalOrder().reversed());
        System.out.println(words);                              // [kiwi, fig, banana]
    }
}
```

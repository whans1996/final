---
name: 의존성 주입 (DI)
category: spring
difficulty: BEGINNER
reference: https://docs.spring.io/spring-framework/reference/core/beans/dependencies/factory-collaborators.html
prereq: IoC 컨테이너와 빈, 인터페이스와 다형성
---

## summary

의존성 주입은 객체가 필요한 다른 객체를 스스로 만들지 않고 외부(스프링 컨테이너)로부터 받는 방식이다. 생성자 주입이 권장된다.

## body

## 핵심
- 생성자 주입: 필드를 `final`로 둘 수 있고, 필요한 의존성이 빠지면 객체가 만들어지지 않는다.
- 생성자가 하나면 `@Autowired`를 생략해도 된다.
- 테스트에서 가짜 객체를 생성자로 넣기 쉽다.

## AI 코드에서 보이는 모습
Lombok `@RequiredArgsConstructor`와 `private final` 필드를 함께 쓴 모습으로 볼 수 있다. 이것도 생성자 주입이다.

## 주의
필드에 `@Autowired`를 붙이는 필드 주입은 테스트와 불변성에 불리하다.

## summary-beginner

의존성 주입은 요리사가 재료를 직접 사러 가지 않고, 주방에서 손질된 재료를 받아 요리만 하는 것과 같아요. 객체는 필요한 다른 객체를 스프링에게서 받아 써요.

## summary-junior

스프링 컨테이너는 생성자 인자나 setter 메서드로 의존 객체를 넣어 준다. 필수 의존성은 생성자로, 선택 의존성은 setter나 설정 메서드로 받는 것이 기본 원칙이다.

## summary-senior

생성자 주입은 필수 의존성을 `final` 필드로 고정하고 인자를 코드로 검증하게 해 준다. setter 주입은 선택 의존성을 나중에 넣는 유연함을 주는 대신, 필수라는 사실을 따로 표시해야 한다.

## body-beginner

식당 주방을 떠올려 보세요. 요리사가 요리할 때마다 시장에 가서 재료를 사 오면 요리에 집중하기 어려워요. 대신 누군가 재료를 준비해 건네주면 요리사는 요리만 하면 돼요. 의존성 주입에서 요리사는 내 클래스, 재료는 그 클래스가 쓰는 다른 객체, 재료를 건네주는 쪽은 스프링 컨테이너예요.

## 용어
- 의존성: 어떤 객체가 일을 하려고 필요로 하는 다른 객체예요. 예를 들어 영화 목록을 보여 주는 객체는 영화를 찾아 주는 객체가 필요해요.
- 주입: 그 필요한 객체를 밖에서 넣어 주는 일이에요.
- 생성자 주입: 객체를 만들 때 생성자의 인자로 받는 방식이에요.
- setter 주입: 객체를 만든 뒤 `setXxx` 메서드로 받는 방식이에요.

## 언제 보게 되나
서비스 클래스 맨 위에 `private final` 필드가 있고, 그 값을 생성자에서 받는 코드를 자주 보게 돼요. 그게 바로 생성자 주입이에요. 처음에는 "필요한 건 생성자로 받는다"만 기억해도 충분해요.

## body-junior

## 핵심
- 생성자 기반 DI: 컨테이너가 생성자 인자로 의존 객체를 넘긴다. 받은 값을 `final` 필드에 담을 수 있다.
- setter 기반 DI: 컨테이너가 객체를 만든 뒤 setter 메서드를 호출해 값을 넣는다.
- static 팩토리 메서드로 빈을 만들 때도, 그 메서드의 인자는 반환되는 빈의 의존성으로 취급된다.
- 두 방식은 한 클래스에서 섞어 쓸 수 있다.

## 고르는 기준
- 없으면 동작할 수 없는 필수 의존성은 생성자로 받는다.
- 없어도 되는 선택 의존성은 setter나 설정 메서드로 받는다.
- setter에 `@Autowired`를 붙여 필수로 만들 수도 있지만, 생성자로 받고 인자를 코드로 검증하는 편이 더 낫다.
- 생성자 안에서 받은 인자가 비어 있지 않은지 바로 확인해 두면, 잘못 만든 객체가 쓰이기 전에 문제를 드러낼 수 있다.

## 주의
- 필수 의존성을 setter로 받는 코드는 위 기준에 어긋나므로, 생성자로 옮길지 먼저 검토한다.
- 숫자·문자열 같은 값도 빈과 마찬가지로 생성자 인자로 받을 수 있다. 의존성이 객체일 필요는 없다.

## body-senior

## 설계 의도
- 생성자 주입은 의존성을 객체 생성 시점에 확정한다. 필드를 `final`로 둘 수 있고, 인자 검증을 생성자 한곳에서 할 수 있다.
- setter 주입은 값을 setter 메서드로 따로 넣는 방식이라 선택 의존성에 어울린다. setter로 받는 값을 필수로 만들려면 `@Autowired`를 붙여야 하는데, 문서는 이보다 생성자 주입을 권한다.

## 다른 선택지와 기준
- 생성자, setter, static 팩토리 메서드 인자가 모두 주입 지점이 될 수 있다. 생성자를 private으로 두고 팩토리 메서드로만 만들게 하는 설계도 가능하다.
- 문서의 경험칙은 "필수는 생성자, 선택은 setter·설정 메서드"다. setter에 `@Autowired`를 붙여 필수로 만드는 방법보다 생성자 주입과 인자 검증이 권장된다.

## 리뷰 기준
AI가 만든 코드에서 필수 협력 객체를 setter로 받고 있다면 생성자 주입으로 바꿀지 검토한다. 반대로 생성자 인자가 지나치게 많아진다면, 주입 방식보다 클래스가 너무 많은 일을 하는지부터 본다.

## diagram
flowchart LR
subgraph 직접 new
A[OrderService] -->|new로 생성| B[MySqlRepo]
end
subgraph 컨테이너가 건네줌
C[컨테이너] -->|주입| D[OrderService]
C -->|주입| E[Repository 인터페이스]
D --> E
end

## practice
- 생성자 주입을 기본으로 쓴다. 필드를 `final`로 두면 빠진 의존성이 컴파일 때 드러난다.
- 필드 주입(`@Autowired`)은 테스트에서 가짜 객체를 넣기 어려워 피한다.
- 구현 클래스가 아니라 인터페이스에 의존하게 만들어 테스트에서 쉽게 바꾼다.
- 의존성이 너무 많아지면 클래스 책임이 큰 신호로 보고 쪼갠다.

## interview
- **Q. 의존성 주입이란?**
  - 필요한 객체를 내가 만들지 않고 밖에서 건네받는 방식이다.
- **Q. 생성자 주입을 권장하는 이유는?**
  - 불변으로 둘 수 있고, 의존성 누락을 일찍 알며, 스프링 없이도 테스트할 수 있다.
- **Q. 순환 의존이 생기면?**
  - 설계가 얽힌 신호다. 책임을 나누거나 한쪽을 이벤트·별도 서비스로 분리해 끊는다.

## example

```java
@Service
public class OrderService {
    private final OrderMapper orderMapper;
    private final PaymentClient paymentClient;

    public OrderService(OrderMapper orderMapper, PaymentClient paymentClient) {
        this.orderMapper = orderMapper;
        this.paymentClient = paymentClient;
    }
}
```

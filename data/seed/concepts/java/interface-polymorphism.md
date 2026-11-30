---
name: 인터페이스와 다형성
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/javase/tutorial/java/IandI/createinterface.html
---

## summary

인터페이스는 "무엇을 할 수 있는가"만 약속하고, 실제 동작은 구현 클래스가 정한다. 구현이 서로 크게 달라도 같은 인터페이스를 지키면, 호출하는 쪽은 인터페이스의 메서드만으로 어느 구현이든 부를 수 있다.

## body

## 핵심
- 인터페이스는 메서드 시그니처(약속)만 정의하고, 클래스가 `implements`로 그 약속을 지킨다.
- 호출하는 쪽은 인터페이스 타입만 알면 되므로 구현을 바꿔도 코드를 고치지 않는다.
- 인터페이스에는 상수, 메서드 시그니처, default 메서드, static 메서드, 중첩 타입만 둘 수 있고, 본문은 default·static 메서드에만 있다.
- 회사가 구현 클래스는 숨긴 채 인터페이스만 고객에게 공개하는 API 형태로도 쓴다.

## 주의
- 호출하는 쪽에서는 구현 클래스 타입을 직접 쓰기보다 인터페이스 타입으로 받는 편이 낫다.
- 구현은 원래 인터페이스를 계속 지키는 동안에만 자유롭게 고칠 수 있다.

## summary-beginner

인터페이스는 "이런 기능을 이런 모양으로 제공하겠다"는 약속서예요. 약속만 지키면 누가 어떻게 만들었든 같은 방법으로 쓸 수 있어요.

## summary-junior

`interface`는 메서드 시그니처·상수·default·static 메서드를 담는 참조 타입이다. 클래스가 `implements`로 구현하며 선언된 메서드마다 본문을 채워야 하고, 인터페이스 자체는 `new`로 만들 수 없다.

## summary-senior

인터페이스는 호출하는 쪽과 구현하는 쪽이 서로의 코드를 몰라도 되게 하는 계약이다. 그 대가로 구현은 언제든 고칠 수 있어도, 공개한 인터페이스 자체는 계속 지켜야 한다.

## body-beginner

전기 콘센트를 떠올려 보세요. 콘센트 모양이라는 약속만 지키면 어느 회사가 만든 드라이기든 꽂아 쓸 수 있어요. 인터페이스도 같은 역할을 해요. "이 이름의 메서드를 이런 입력으로 부르면 이런 결과를 준다"고 약속만 정해 두고, 실제 동작은 클래스가 각자 만들어요. 쓰는 쪽은 약속만 보고 코드를 짜면 되니까, 만드는 쪽이 속을 바꿔도 영향을 덜 받아요.

## 용어
- 시그니처: `int signalTurn(Direction direction, boolean signalOn);`처럼 본문 없이 적은 메서드 머리예요. 인터페이스에서는 중괄호 없이 세미콜론으로 끝나요.
- 구현(`implements`): 클래스가 인터페이스의 약속을 실제 코드로 채우는 것이에요.
- 인터페이스 사용자(클라이언트): 인터페이스에 적힌 메서드를 불러 쓰는 쪽이에요. 로봇 자동차 예에서는 주행 시스템 회사가 여기에 해당해요.

## 언제 보게 되나
- 구현 클래스가 여러 개 있고, 쓰는 쪽이 그중 무엇이든 같은 메서드로 부르는 코드에서 보게 돼요.
- 다른 팀이나 외부 라이브러리와 기능을 주고받는 경계에서도 자주 쓰여요.

## body-junior

## 핵심
- 인터페이스에는 상수, 메서드 시그니처, default 메서드, static 메서드, 중첩 타입만 둘 수 있다. 메서드 본문은 default·static 메서드에만 있다.
- 인터페이스는 인스턴스로 만들 수 없다. 클래스가 구현하거나 다른 인터페이스가 확장할 수만 있다.
- 인스턴스를 만들 수 있는 클래스가 인터페이스를 구현하면, 선언된 메서드마다 본문을 제공해야 한다.

## 순서
1. 인터페이스 정의는 새 클래스를 만드는 것과 비슷하며, 메서드 시그니처를 나열한다. `int signalTurn(Direction direction, boolean signalOn);`처럼 본문 없이 세미콜론으로 끝낸다.
2. 구현 클래스가 `implements OperateCar`를 선언하고 각 메서드의 본문을 채운다. 인터페이스 사용자에게 보이지 않는 보조 클래스 같은 다른 멤버도 둘 수 있다.
3. 호출하는 쪽은 인터페이스에 정의된 시그니처와 반환 타입만 보고 메서드를 부른다.
- 이 순서인 이유는 각 그룹이 상대 코드가 어떻게 쓰였는지 모른 채 자기 코드를 쓰려면, 함께 따를 계약이 먼저 공개되어 있어야 하기 때문이다.

## 주의
- 인터페이스의 메서드 시그니처에는 중괄호를 붙이지 않는다. 본문은 default·static 메서드에만 쓸 수 있다.
- 구현 클래스에서 메서드 하나라도 빠뜨리면 그 클래스는 인스턴스를 만들 수 없다.

## body-senior

인터페이스의 목적은 서로 다른 그룹이 상대의 구현을 모른 채 각자 코드를 쓰게 하는 것이다. 자동차 제조사와 주행 시스템 회사가 공개된 인터페이스 하나에만 의존하면, 제조사는 그 인터페이스를 지키는 한 구현을 언제든 고칠 수 있다. 그래서 인터페이스는 내부 구현을 숨긴 채 공개하는 API 역할도 한다.

대가는 고객이 의존해 온 원래 인터페이스를 계속 구현해야 한다는 점이다. 따라서 공개 범위가 넓은 인터페이스일수록 처음에 작고 신중하게 정하는 편이 낫다.

서로 다른 그룹이 상대 구현을 모른 채 함께 써야 하는 기능이라면 인터페이스로 분리하는 편이 낫다. 반대로 구현이 하나뿐이고 바깥에 공개하지 않는 코드라면 굳이 나누지 않아도 된다. 공통 구현까지 물려줘야 한다면 같은 단원의 Abstract Methods and Classes 절과 비교해 보고 고르는 편이 좋다.

## example

```java
public interface Notifier {
    void send(String to, String message);

    default boolean supports(String channel) {   // Java 8+ 기본 구현
        return false;
    }
}
```

```java
@Component
public class EmailNotifier implements Notifier {
    public void send(String to, String message) { /* 메일 발송 */ }

    @Override
    public boolean supports(String channel) { return "EMAIL".equals(channel); }
}
```

```java
@Service
public class NotificationService {
    private final List<Notifier> notifiers;      // 구현 빈이 모두 주입된다

    public NotificationService(List<Notifier> notifiers) {
        this.notifiers = notifiers;
    }

    public void notify(String channel, String to, String message) {
        notifiers.stream()
                .filter(n -> n.supports(channel))
                .findFirst()
                .orElseThrow()
                .send(to, message);
    }
}
```

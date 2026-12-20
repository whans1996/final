---
name: 객체지향 4대 특성 (캡슐화·상속·추상화·다형성)
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/java/concepts/index.html
prereq: 접근 제어자 (public·protected·private), 인터페이스와 다형성
---

## summary

객체지향은 데이터와 그 데이터를 다루는 동작을 객체로 묶어 설계하는 방식이다. 흔히 캡슐화, 상속, 추상화, 다형성을 4대 특성으로 꼽으며, 서로 맞물려 변경에 강한 코드를 만든다.

## body

## 핵심
- **캡슐화**: 필드를 `private`으로 감추고 메서드로만 다루게 해, 객체가 자기 상태의 규칙을 스스로 지킨다.
- **상속**: 부모 클래스의 필드와 메서드를 자식이 물려받아 재사용하고 확장한다. `extends`로 쓴다.
- **추상화**: 세부 구현은 가리고 필요한 동작만 드러낸다. 인터페이스와 추상 클래스가 그 도구다.
- **다형성**: 같은 타입의 변수로 여러 구현을 다룬다. 호출하는 쪽은 실제 타입을 몰라도 된다.

## 주의
- 상속은 코드 재사용만을 위해 쓰면 부모가 바뀔 때 자식이 함께 깨진다. "이다(is-a)" 관계일 때만 쓰고, 아니면 필드로 가지는 합성을 먼저 고려한다.
- getter·setter를 모든 필드에 기계적으로 만들면 캡슐화가 아니다. 상태를 바꾸는 이유가 드러나는 메서드(`deposit`)를 둔다.

## summary-beginner

자동차 운전을 생각해 봐요. 엔진 속은 몰라도 핸들과 페달만 쓰면 돼요(캡슐화·추상화). 새 차 모델은 기본 차를 바탕으로 기능을 더해요(상속). 어떤 차든 "달려"라고 하면 각자 방식으로 달려요(다형성).

## summary-junior

캡슐화는 `private` 필드와 규칙을 지키는 메서드, 상속은 `extends`로 재사용·확장, 추상화는 인터페이스·추상 클래스로 동작만 노출, 다형성은 부모 타입 변수로 자식 구현을 호출하는 것이다. 상속보다 합성을 먼저 고려한다.

## summary-senior

4대 특성은 목적이 아니라 변경 비용을 낮추는 수단이다. 캡슐화로 불변식을 지키고, 추상화로 의존 방향을 정하며, 다형성으로 분기문을 구현 교체로 바꾼다. 상속은 결합이 가장 강하므로 계약(리스코프 치환)을 지킬 수 있을 때만 쓴다.

## body-beginner

은행 계좌를 예로 들어 볼게요.

**캡슐화**: 계좌의 잔액은 금고 안에 있어요. 아무나 숫자를 고칠 수 없고, "입금"이나 "출금" 창구를 통해서만 바꿀 수 있어요. 창구가 "잔액보다 많이 출금할 수 없다"는 규칙을 지켜요.

**상속**: 일반 계좌의 기능(입금, 출금)을 물려받아, 이자 계산만 더한 적금 계좌를 만들어요.

**추상화**: 손님은 "출금해 주세요"만 말해요. 돈이 어떻게 세어지는지는 몰라도 돼요.

**다형성**: 일반 계좌든 적금 계좌든 "한 달이 지났다"고 알리면 각자 알맞게 처리해요. 호출하는 쪽은 종류를 가리지 않아요.

## 용어
- **캡슐화**: 데이터를 감추고 정해진 통로로만 다루게 하는 일이에요.
- **상속**: 기존 클래스의 기능을 물려받는 일이에요.
- **추상화**: 중요한 것만 남기고 세부는 감추는 일이에요.
- **다형성**: 같은 이름의 요청에 종류마다 다르게 반응하는 성질이에요.
- **합성**: 다른 객체를 필드로 가져 쓰는 방법이에요.

## 언제 보게 되나
- 클래스를 설계하거나 코드 리뷰에서 "필드를 왜 public으로 열었나요"를 들을 때 만나요.
- 인터페이스를 만들고 구현체를 바꿔 끼울 때 써요.

## body-junior

## 예제로 보는 쓰임
1. `Account`의 `balance`는 `private`이고 `withdraw`만이 값을 바꾼다. 잔액이 모자라면 예외를 던져 음수 잔액을 막는다. 이것이 캡슐화다.
2. `SavingsAccount`는 `Account`를 `extends`해 `deposit`·`withdraw`를 물려받고 `monthEnd`만 새로 정의한다. 이것이 상속이다.
3. `Account`는 추상 메서드 `monthEnd()`만 선언한다. 호출하는 쪽은 `monthEnd`가 무엇을 하는지 세부는 모른다. 이것이 추상화다.
4. `for (Account a : accounts) a.monthEnd();`는 실제 타입에 따라 서로 다른 구현을 부른다. `if (a instanceof ...)` 분기가 필요 없다. 이것이 다형성이다.

## 주의
- 자식에서 부모 메서드를 재정의할 때는 부모의 약속(반환·예외·의미)을 깨지 않아야 한다. 깨면 다형성이 오히려 버그를 만든다.
- 생성자에서 재정의 가능한 메서드를 부르면 자식 필드가 초기화되기 전에 호출될 수 있다.
- 단순 코드 재사용이면 상속보다 합성이나 유틸 메서드가 안전하다.

## body-senior

## 특성이 아니라 변경 비용으로 본다
캡슐화는 "상태가 바뀌는 곳을 한 군데로 모아 불변식을 지키는" 기법이다. 추상화는 "의존 방향을 구현이 아닌 계약으로 돌리는" 기법이고, 다형성은 그 계약 뒤의 구현을 바꿔 끼우는 장치다. 이 셋이 맞물리면 새 요구가 기존 코드 수정이 아니라 새 구현 추가로 처리된다.

## 상속의 비용
상속은 부모의 내부 구현에 자식이 묶이는 가장 강한 결합이다. 부모가 호출 순서를 바꾸거나 메서드를 추가하면 자식이 깨질 수 있다(깨지기 쉬운 기반 클래스 문제). 그래서 상속을 염두에 두지 않은 클래스는 `final`로 막고, 확장 지점은 인터페이스·전략 객체로 열어 둔다. `sealed`로 허용 자식을 제한하는 방법도 있다.

## 빈약한 도메인 모델을 경계한다
객체가 getter·setter만 갖고 규칙은 서비스에 흩어지면 캡슐화가 무너진다. 규칙은 데이터를 가진 객체에 두고(`account.withdraw`), 서비스는 흐름을 조율하게 나눈다. 단, 영속 계층과 맞물려 모든 규칙을 엔티티에 넣을 수는 없으므로 팀의 합의가 필요하다.

## 피할 것
- 깊은 상속 계층. 세 단계를 넘으면 구조를 합성으로 바꿀 수 있는지 본다.
- 부모 타입 변수에서 `instanceof`로 자식을 분기하는 코드. 다형성을 우회한 신호다.

## diagram

flowchart TD
acc[Account: 추상화] --> sav[SavingsAccount: 상속]
acc --> chk[CheckingAccount: 상속]
sav --> poly{monthEnd 호출: 다형성}
chk --> poly
acc -.->|private balance| enc[캡슐화]

## practice

- 코드 리뷰에서 필드가 `public`이거나 setter가 남발되면, 상태를 바꾸는 의미 있는 메서드로 바꾸자고 제안한다.
- 새 기능을 상속으로 붙이기 전에 "이다 관계인가, 합성으로 되지 않나"를 먼저 묻는다.
- `if/else`나 `switch`로 타입별 분기가 늘어나면 인터페이스와 구현 클래스로 나눈다.

## interview

- **Q. 객체지향의 4대 특성을 설명해 주세요.**
  - 캡슐화(상태를 감추고 메서드로만 접근), 상속(기능 물려받기), 추상화(핵심 동작만 노출), 다형성(같은 요청에 구현별로 다르게 동작)이다.
- **Q. 상속보다 합성을 권하는 이유는 무엇인가요?**
  - 상속은 부모 구현에 강하게 묶여 변경에 취약하다. 합성은 필요한 동작을 객체로 가져 쓰므로 교체와 테스트가 쉽다.
- **Q. 오버로딩과 오버라이딩의 차이는요?**
  - 오버로딩은 같은 이름에 매개변수를 달리하는 것(컴파일 때 결정)이고, 오버라이딩은 자식이 부모 메서드를 다시 정의하는 것(실행 때 실제 타입으로 결정)이다.

## example

```java
import java.util.List;

abstract class Account {
    private long balance;                       // 캡슐화: 밖에서 직접 못 고친다

    void deposit(long amount) {
        if (amount <= 0) throw new IllegalArgumentException("입금액은 양수");
        balance += amount;
    }

    void withdraw(long amount) {
        if (amount > balance) throw new IllegalStateException("잔액 부족");
        balance -= amount;
    }

    long balance() { return balance; }

    abstract void monthEnd();                   // 추상화: 무엇을 할지만 선언
}

class SavingsAccount extends Account {          // 상속: 입출금을 물려받는다
    @Override
    void monthEnd() { deposit(balance() / 100); }   // 이자 1%
}

class CheckingAccount extends Account {
    @Override
    void monthEnd() { withdraw(Math.min(500, balance())); }   // 수수료
}

class OopDemo {
    public static void main(String[] args) {
        Account s = new SavingsAccount();
        Account c = new CheckingAccount();
        s.deposit(10_000);
        c.deposit(10_000);

        List<Account> accounts = List.of(s, c);
        for (Account a : accounts) a.monthEnd();    // 다형성: 실제 타입에 따라 다르게 동작

        System.out.println(s.balance() + " " + c.balance());   // 10100 9500
        try {
            c.withdraw(1_000_000);
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());     // 잔액 부족
        }
    }
}
```

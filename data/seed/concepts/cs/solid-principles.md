---
name: SOLID 원칙 (객체지향 설계 다섯 원칙)
category: cs
difficulty: JUNIOR
reference: https://refactoring.guru/design-patterns/factory-method
ncs: 2001020221_23v6, 2001020217_23v6, 2001020222_23v6
prereq: 응집도와 결합도, 인터페이스와 다형성
---

## summary

SOLID는 단일 책임(S), 개방-폐쇄(O), 리스코프 치환(L), 인터페이스 분리(I), 의존 역전(D) 다섯 설계 원칙의 머리글자다. 변경이 한 곳에 머물고 새 기능을 기존 코드를 깨지 않고 더할 수 있게 하려는 지침이며, 규칙처럼 무조건 지키기보다 문제에 맞춰 적용한다.

## body

## 핵심
- **단일 책임(SRP)**: 클래스 하나는 한 가지 일만 맡는다. 열 가지 일을 하는 클래스는 그중 하나를 고칠 때 나머지 아홉을 깨뜨릴 수 있다.
- **개방-폐쇄(OCP)**: 새 종류를 더할 때 기존 클라이언트 코드를 고치지 않아도 되게 만든다. 팩토리 메서드처럼 새 하위 클래스를 추가하는 것으로 확장한다.
- **리스코프 치환(LSP)**: 하위 클래스는 상위 클래스 자리에 넣어도 문제없이 동작해야 한다. 코드를 재사용하려고만 상속하고 실제로는 상위 클래스의 확장이 아니면 이 원칙을 어기기 쉽다.
- **인터페이스 분리(ISP)**: 여러 클라이언트가 한 클래스의 일부 메서드만 쓴다면, 그 부분을 따로 인터페이스로 뽑아 역할을 드러낸다.
- **의존 역전(DIP)**: 상위 정책 코드가 하위 세부(DB, 로거, 시스템 시각)에 직접 기대지 않고, 도메인에 맞게 만든 추상화에 기댄다.

## 주의
- 다섯 원칙은 서로 겹치고 때로 부딪친다. 추상화를 하나 더할 때마다 읽고 검증할 코드도 늘어난다.
- 아직 필요 없는 확장점을 미리 만드는 것은 원칙을 지킨 것이 아니라 과설계다.

## summary-beginner

SOLID는 코드를 바꾸기 쉽게 만드는 다섯 가지 습관의 이름이에요. 한 클래스는 한 가지 일만, 새 기능은 기존 코드를 덜 고치고 추가, 자식 클래스는 부모 대신 써도 안전하게, 인터페이스는 쓰는 쪽에 맞게 작게, 중요한 코드는 세부 기술 대신 약속(인터페이스)에 기대게 해요.

## summary-junior

SRP는 Extract Class로, OCP는 새 하위 클래스·구현 추가로, LSP는 상속 대신 위임(Replace Inheritance with Delegation)으로, ISP는 Extract Interface로, DIP는 도메인 모양의 인터페이스(저장소, 업무 시각)로 드러난다. 스프링에서는 그 인터페이스의 구현을 주입받는다.

## summary-senior

SOLID는 지켜야 할 규칙보다 자주 돌아보는 지침에 가깝다. 원칙끼리 겹치고 충돌하며 모든 추상화에는 비용이 있으므로, 문제를 이해한 뒤 리팩터링으로 필요한 만큼 적용하는 편이 미리 설계하는 것보다 안전하다.

## body-beginner

가방 하나에 노트북·도시락·운동복을 다 넣고 다니면, 도시락이 새면 노트북까지 젖어요. 물건마다 칸을 나누면 한 칸의 문제가 다른 칸으로 번지지 않아요. SOLID는 코드에서 이런 칸 나누기를 다섯 가지 방향으로 정리한 이름이에요.

## 용어
- **책임**: 클래스가 맡은 일이에요. "이 클래스를 고칠 이유"라고 생각하면 쉬워요.
- **확장**: 새 기능을 덧붙이는 일이에요.
- **상속**: 부모 클래스의 기능을 자식 클래스가 물려받는 문법이에요(`extends`).
- **인터페이스**: "이런 메서드를 제공한다"는 약속만 적은 타입이에요.
- **추상화**: 세부 내용은 감추고 필요한 모양만 드러낸 것이에요.

## 언제 보게 되나
- 클래스 하나가 수백 줄이 되어 어디를 고쳐야 할지 모를 때 SRP를 떠올려요.
- `if (type == ...)` 분기에 새 종류를 계속 추가하고 있을 때 OCP를 떠올려요.
- 스프링에서 서비스가 구현 클래스가 아니라 인터페이스를 주입받는 코드를 볼 때 DIP와 만나요.

## body-junior

## 원칙별로 코드에서 보이는 모습
- **SRP**: 클래스가 맡은 일이 늘어나면 한 기능 묶음의 필드·메서드를 새 클래스로 옮긴다(Extract Class). 너무 잘게 나눴다면 Inline Class로 다시 합친다.
- **OCP**: 운송 수단마다 분기하던 코드를 팩토리 메서드로 바꾸면, 새 운송 수단은 새 하위 클래스로 추가되고 기존 클라이언트 코드는 그대로다.
- **LSP**: 하위 클래스가 상위 클래스 메서드 중 일부만 쓰거나 의미 없는 메서드까지 물려받는다면, 상속을 끊고 상위 객체를 필드로 들고 필요한 호출만 넘긴다(Replace Inheritance with Delegation).
- **ISP**: 여러 클라이언트가 같은 일부 메서드만 쓰면 그 메서드를 인터페이스로 뽑는다(Extract Interface). 인터페이스는 공통 코드가 아니라 공통 역할만 뽑는다는 점에 주의한다.
- **DIP**: 서비스가 JDBC나 로거 같은 하위 API를 직접 부르지 않고, `CardRepository`·`BusinessClock`처럼 업무 말로 지은 인터페이스를 부른다. 구현은 바깥에서 주입한다.

## 왜 이 방향인가
변경은 보통 한 이유로 생긴다. 그 이유에 해당하는 코드가 한 클래스, 한 인터페이스 뒤에 모여 있으면 바꿀 곳과 테스트할 곳이 줄어든다. 예제의 `CouponService`는 시각을 `BusinessClock`으로 받으므로, 테스트에서 날짜를 고정해 만료 규칙을 바로 확인할 수 있다.

## DI와 헷갈리지 않기
의존성 주입(DI)은 객체가 협력 객체를 어떻게 받느냐의 문제이고, DIP는 그 협력 객체가 어떤 수준의 추상화이냐의 문제다. 생성자로 `JdbcTemplate`을 주입받아도 서비스가 SQL 세부에 기대고 있다면 DIP는 지켜지지 않은 것이다.

## body-senior

## 원칙이 아니라 지침
SOLID는 서로 겹치고 때로 부딪친다. 예를 들어 의존 역전은 처음 제시될 때 개방-폐쇄와 리스코프 치환을 합친 것으로 설명되기도 했다. 그래서 체크리스트처럼 하나씩 통과시키기보다, 지금 문제가 어떤 변경에 약한지 먼저 보고 그에 맞는 원칙을 꺼내 쓴다.

## 추상화의 비용
- 메서드와 확장점이 늘수록 클래스를 잘못 쓸 방법도, 확인해야 할 경로도 늘어난다.
- 아직 이해하지 못한 문제를 미리 쪼개면 YAGNI(필요해질 때 만든다)를 어긴다. 의존 역전은 처음부터 설계하기보다 TDD 중 리팩터링으로 들이는 편이 낫다는 견해가 있다.
- 수명이 짧은 코드라면 하위 API에 바로 기대는 편이 더 나은 선택일 수 있다.

## 좋은 추상화의 기준
- 인터페이스를 만들었다고 추상화가 생기는 것은 아니다. JDBC를 그대로 감싼 인터페이스는 이름만 바뀐 세부다. 도메인이 실제로 필요로 하는 연산(카드 저장, 오늘 날짜)만 담아야 의존 역전이 된다.
- 너무 넓은 범용 API(예: 범용 로거의 수많은 메서드)는 쓰는 방식이 제각각이 되기 쉽다. 시스템이 쓰는 몇 가지 메서드만 가진 좁은 관문으로 감싸면 사용이 일관된다.

## diagram

flowchart LR
s[CouponService 상위 정책] -->|기댄다| c(BusinessClock 인터페이스)
sys[SystemBusinessClock] -.->|구현| c
fix[FixedBusinessClock 테스트용] -.->|구현| c

## practice

- 서비스가 `LocalDate.now()`나 로거·DB API를 여기저기서 직접 부르면, 업무 말로 지은 작은 인터페이스 뒤로 모을 수 있는지 본다.
- 새 종류를 더할 때마다 같은 `switch`를 여러 파일에서 고치고 있다면 개방-폐쇄를 적용할 자리다.
- 상속한 클래스가 상위 메서드 일부를 `UnsupportedOperationException`으로 막고 있다면 상속 대신 위임을 검토한다.
- 구현이 하나뿐이고 바뀔 계획도 없는 곳에 인터페이스부터 만들지는 않는다.

## interview

- **Q. SOLID의 다섯 원칙을 짧게 설명해 보세요.**
  - 클래스는 한 가지 일만(SRP), 기존 코드 수정 없이 확장(OCP), 하위 타입은 상위 타입 자리에서 안전하게(LSP), 인터페이스는 쓰는 쪽에 맞게 작게(ISP), 상위 정책은 세부 대신 추상화에 기대게(DIP)다.
- **Q. 의존 역전 원칙과 의존성 주입은 어떻게 다른가요?**
  - 주입은 협력 객체를 받는 방법이고, 의존 역전은 그 협력 객체가 도메인 수준의 추상화여야 한다는 원칙이다.
- **Q. SOLID를 항상 지켜야 하나요?**
  - 원칙끼리 겹치고 충돌하며 추상화마다 비용이 있다. 문제를 이해한 뒤 필요한 곳에 리팩터링으로 적용하는 편이 낫다.

## example

```java
import java.time.LocalDate;

// DIP: 상위 정책은 업무 말로 지은 좁은 인터페이스에 기댄다
interface BusinessClock {
    LocalDate today();
}

class SystemBusinessClock implements BusinessClock {
    public LocalDate today() { return LocalDate.now(); }
}

class FixedBusinessClock implements BusinessClock {   // 테스트용 구현
    private final LocalDate date;
    FixedBusinessClock(LocalDate date) { this.date = date; }
    public LocalDate today() { return date; }
}

// SRP: 쿠폰 만료 판단 한 가지만 맡는다
class CouponService {
    private final BusinessClock clock;
    CouponService(BusinessClock clock) { this.clock = clock; } // 구현은 밖에서 주입

    boolean isUsable(LocalDate expiresOn) {
        return !clock.today().isAfter(expiresOn);
    }
}

class SolidDemo {
    public static void main(String[] args) {
        LocalDate expires = LocalDate.of(2026, 12, 24);
        CouponService before = new CouponService(new FixedBusinessClock(LocalDate.of(2026, 12, 23)));
        CouponService after = new CouponService(new FixedBusinessClock(LocalDate.of(2026, 12, 25)));
        System.out.println(before.isUsable(expires)); // true
        System.out.println(after.isUsable(expires));  // false
        new CouponService(new SystemBusinessClock()); // 운영에서는 실제 시각
    }
}
```

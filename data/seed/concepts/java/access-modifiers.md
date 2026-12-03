---
name: 접근 제어자 (public·protected·private)
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-6.html
---

## summary

접근 제어자 public·protected·private와 아무것도 안 붙인 package 접근은 클래스·필드·메서드를 어디서 쓸 수 있는지 정한다. 내부 상태는 숨기고 필요한 메서드만 열어 두는 캡슐화의 도구다.

## body

## 핵심
- `public` 멤버는 같은 패키지와 다른 패키지 어디서든 쓸 수 있다.
- 접근 제어자를 생략하면 package 접근이다. 선언한 클래스가 속한 패키지 안에서만 쓸 수 있다.
- `protected` 멤버는 같은 패키지에서 쓸 수 있고, 다른 패키지에서는 하위 클래스가 자기 객체를 구현하는 코드에서만 쓸 수 있다.
- `private` 멤버(member)는 그 선언을 둘러싼 최상위 클래스(top level class)의 몸체(body) 안에서만 쓸 수 있다.

## 주의
- 필드는 `private`으로 두고 필요한 동작만 public 메서드로 여는 편이 좋다. 잘 설계된 클래스는 상수(constants, static final)를 빼면 public·protected 필드가 거의 없다.
- 클래스에 `public`을 빼면 그 클래스는 다른 패키지에서 import조차 할 수 없다.
- public 클래스에 package 접근(package access)으로 선언한 메서드는 다른 패키지에 선언된 하위 클래스(subclass)에서 접근할 수도(accessible), 상속받을 수도(inherited) 없다.

## summary-beginner

접근 제어자는 방문 열쇠 같아요. public은 누구나, protected는 같은 동네와 자식 클래스, 아무것도 안 붙이면 같은 동네(패키지)만, private은 그 클래스 안에서만 쓸 수 있어요.

## summary-junior

`public`·`protected`·(생략 시) package 접근·`private` 순으로 범위가 좁아진다. 필드는 `private`으로 두고 `getBalance()`·`deposit()` 같은 public 메서드로만 상태를 다루게 한다.

## summary-senior

접근 제어는 이름을 쓸 수 있는 프로그램 범위를 제한해 클래스의 공개 인터페이스와 구현 세부를 나눈다. 넓게 열수록 쓰기 편하지만, 공개한 멤버는 바꾸기 어려운 약속이 된다.

## body-beginner

아파트를 떠올려 보세요. 단지 정문(public)은 누구나 드나들고, 동 출입문(package 접근)은 같은 동 주민만, 우리 집 현관(private)은 우리 가족만 열 수 있어요. protected는 같은 동 주민에 더해 다른 동에 사는 자녀도 일부 쓸 수 있는 문이에요.

자바도 클래스 안의 필드와 메서드에 이런 문을 달아요. 은행 계좌의 잔액 필드를 아무나 바꿀 수 있으면 곤란하니 private으로 잠그고, 입금 메서드만 public으로 열어서 정해진 방법으로만 잔액이 바뀌게 해요. 이것을 캡슐화라고 해요.

## 용어
- 패키지: 관련 클래스를 묶은 폴더 같은 단위예요.
- 멤버(member): 클래스 안에 선언한 필드, 메서드, 안쪽 클래스·인터페이스를 말해요.
- 하위 클래스(subclass): `extends`로 다른 클래스를 물려받은 클래스예요.
- 캡슐화: 내부 데이터를 숨기고 정해진 메서드로만 다루게 하는 설계 방법이에요.

## 언제 보게 되나
- DTO나 엔티티에서 `private` 필드와 `public` getter가 짝지어 있는 모습을 보게 돼요.

## body-junior

## 핵심
- 범위: `public`(모든 패키지) > `protected`(같은 패키지 + 다른 패키지의 하위 클래스) > package 접근(같은 패키지) > `private`(최상위 클래스 몸체 안).
- 최상위 클래스에는 `public`을 붙이거나 생략한다. 생략하면 같은 패키지에서만 보인다.
- 접근은 이름을 쓸 수 있는 "자리"를 정하는 규칙으로, 선언이 보이는 범위(scope)와는 다른 개념이다.

## 순서
1. 새 필드는 먼저 `private`으로 선언한다.
2. 바깥에서 필요한 동작만 메서드로 만들고, 같은 패키지에서만 필요하면 제어자를 생략하고, 다른 패키지에서도 필요할 때 `public`을 붙인다.
3. 좁게 시작하는 이유는, 나중에 넓히는 것은 쉽지만 이미 다른 코드가 쓰는 멤버를 좁히면 그 코드가 컴파일되지 않기 때문이다.

## 주의
- 다른 패키지의 하위 클래스라도, 매개변수로 받은 부모 타입 객체 `p`의 protected 필드 `p.x`에는 접근할 수 없다. 자기 자신이나 자기 타입 객체를 통해서만 쓸 수 있다.
- 다른 패키지에서는 protected 생성자(constructor)를 `new C(...)`로 호출할 수 없고, 하위 클래스 생성자의 상위 생성자 호출이나 익명 클래스 생성으로만 쓸 수 있다.
- 제어자를 깜빡 생략하면 public이 아니라 package 접근이 된다.

## body-senior

접근 제어의 목적은 패키지와 클래스가 바깥에 약속하는 공개 인터페이스와 내부 구현을 나누는 것이다. JLS 예제의 `points` 패키지에서도 public 클래스는 패키지의 공개 인터페이스(public interface)에 속하고, public이 아닌 `PointVec` 같은 클래스는 같은 패키지의 다른 클래스만 쓸 수 있는 구현으로 다룬다. 공개 범위를 넓히면 쓰기는 편해지지만, 그 멤버를 쓰는 코드가 늘어날수록 바꾸기 어려워진다.

protected는 생각보다 넓다. 같은 패키지 전체에 열려 있고, 다른 패키지에서는 하위 클래스가 자기 객체를 구현하는 경우로만 제한된다. 하위 클래스에만 열려는 의도라면 이 차이를 알고 쓰기를 권한다.

private의 경계는 클래스 하나가 아니라 그 선언을 둘러싼 최상위 클래스(top level class)의 몸체(body) 전체다. 모듈(module)을 쓰는 프로젝트라면 public 최상위 클래스라도 패키지를 내보내지(exported) 않으면 같은 모듈 안의 코드만 접근할 수 있다는 점도 설계 선택지가 된다.

## example

```java
class BankAccount {
    public static final int MAX_DEPOSIT = 1_000_000; // 상수는 public으로 둔다

    private long balance;          // 상태는 private: 이 최상위 클래스 몸체 안에서만
    protected String owner;        // 같은 패키지 + 다른 패키지의 하위 클래스
    int version;                   // 제어자 생략: package 접근
    private final Audit audit = new Audit();

    public BankAccount(String owner) {
        this.owner = owner;
    }

    public long getBalance() {     // 읽기만 공개
        return balance;
    }

    public void deposit(long amount) {   // 정해진 방법으로만 상태를 바꾼다
        if (amount <= 0 || amount > MAX_DEPOSIT) {
            throw new IllegalArgumentException("입금액 오류: " + amount);
        }
        balance += amount;
        version++;
        audit.record(amount);
    }

    // 중첩 클래스는 같은 최상위 클래스 몸체 안이라 private 멤버를 쓸 수 있다
    private class Audit {
        void record(long amount) {
            System.out.println(owner + " 입금 " + amount + ", 잔액 " + balance);
        }
    }
}

class AccountDemo {
    public static void main(String[] args) {
        BankAccount account = new BankAccount("민지");
        account.deposit(5000);
        System.out.println(account.getBalance()); // 5000
        System.out.println(account.version);      // 1 (같은 패키지라 접근 가능)
        // account.balance = 100;  // 컴파일 오류: balance는 private
    }
}
```

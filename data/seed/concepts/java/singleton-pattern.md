---
name: 싱글턴 패턴
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/java/javaOO/enum.html
prereq: 접근 제어자 (public·protected·private), 경쟁 상태와 동기화
---

## summary

싱글턴 패턴은 클래스의 인스턴스를 프로그램 전체에서 하나만 만들고 어디서든 같은 객체를 쓰게 하는 설계다. 자바에서는 생성자를 `private`으로 막고 정적 메서드로 하나를 돌려주며, 동시에 여러 번 만들어지지 않도록 안전하게 만들어야 한다.

## body

## 핵심
- 생성자를 `private`으로 닫고, 유일한 인스턴스를 정적 필드에 둔 뒤 `getInstance()` 같은 정적 메서드로 돌려준다.
- 가장 간단하고 안전한 방법은 클래스 로딩 때 한 번 만드는 즉시 초기화, 또는 홀더 클래스(지연 초기화)다. JVM의 클래스 초기화가 스레드 안전을 보장한다.
- 원소가 하나인 `enum`으로도 만들 수 있다. 직렬화·리플렉션 공격에도 안전하다.
- 필요한 곳에 같은 객체가 공유되므로 상태를 가지면 여러 스레드가 함께 건드린다.

## 주의
- 지연 생성을 `if (instance == null)`로만 하면 두 스레드가 동시에 들어와 객체가 둘 생길 수 있다. 동기화나 홀더 방식을 쓴다.
- 전역 상태라서 테스트에서 값이 다음 테스트로 새어 나가고, 가짜로 바꾸기 어렵다.
- 스프링 빈의 기본 스코프도 싱글턴이지만, 이쪽은 컨테이너가 하나씩 관리하는 것이라 코드에 패턴을 직접 쓸 필요가 없다.

## summary-beginner

학교에 교장 선생님이 한 명뿐인 것과 같아요. 누가 "교장 선생님 불러 주세요" 해도 늘 같은 분이에요. 새로 한 명 더 만들 수 없게 막아 두는 방식이에요.

## summary-junior

`private` 생성자와 정적 `getInstance()`로 인스턴스를 하나만 둔다. 지연 생성에 `if (null)`만 쓰면 멀티스레드에서 둘이 생기므로 홀더 클래스나 enum을 쓴다. 상태를 가지면 동기화가 필요하고 테스트가 어렵다. 스프링에서는 빈 스코프에 맡긴다.

## summary-senior

싱글턴은 편리하지만 전역 상태와 숨은 의존을 만든다. 의존성이 코드 안에 박혀 테스트에서 교체할 수 없다. 객체가 하나여야 하는 요구는 직접 구현하지 말고 DI 컨테이너의 싱글턴 스코프로 달성하고, 상태 없는 객체로 설계하는 편이 안전하다.

## body-beginner

회사에 "회계 장부"가 딱 하나 있다고 해 봐요. 여러 부서가 각자 장부를 만들면 숫자가 서로 안 맞겠죠. 그래서 장부는 하나만 두고 모두가 그걸 가져다 써요.

자바에서는 이렇게 해요.
- 누구도 `new`로 새로 만들지 못하게 막아요. (생성자를 `private`으로)
- "장부 주세요"라고 요청하면 늘 같은 장부를 줘요.

조심할 점이 있어요. 여러 사람이 동시에 장부를 처음 만들려고 하면 두 개가 생길 수 있어요. 그래서 처음 만드는 방법에 규칙이 필요해요.

## 용어
- **싱글턴**: 인스턴스가 딱 하나뿐인 클래스예요.
- **인스턴스**: `new`로 만든 객체 하나예요.
- **지연 초기화**: 처음 필요할 때 만드는 방식이에요.
- **스레드 안전**: 여러 스레드가 동시에 써도 문제가 없다는 뜻이에요.

## 언제 보게 되나
- 설정 값, 로거, 캐시처럼 공유하는 객체를 만들 때 만나요.
- 스프링에서는 빈이 기본적으로 하나씩만 만들어져서, 직접 구현하지 않아도 같은 효과를 봐요.

## body-junior

## 예제로 보는 쓰임
1. `EagerConfig`는 클래스가 로딩될 때 인스턴스를 하나 만든다. 간단하고 스레드 안전하지만, 안 써도 만들어진다.
2. `LazyHolder`는 안쪽 `Holder` 클래스가 처음 쓰일 때 인스턴스가 만들어진다. JVM의 클래스 초기화 규칙 덕에 락 없이 지연 생성과 스레드 안전을 얻는다.
3. `enum`으로 만든 `Registry.INSTANCE`는 가장 짧다. 직렬화나 리플렉션으로 두 번째 인스턴스를 만들기 어렵다.
4. `main`에서 `getInstance()`를 두 번 부르면 `==`로 같은 객체임을 확인할 수 있다.
5. 상태가 있는 싱글턴은 필드를 `volatile`이나 동기화로 보호해야 하며, 가능하면 상태를 두지 않는다.

## 주의
- `if (instance == null) instance = new X();`는 스레드 안전하지 않다. 이중 확인 잠금을 쓰면 `volatile`이 필수다.
- 테스트 사이에 싱글턴 상태를 초기화하는 방법이 없으면 순서에 따라 결과가 달라진다.
- 서로 다른 클래스 로더가 같은 클래스를 따로 로드하면 하나가 아닐 수 있다.

## body-senior

## 하나여야 한다는 요구의 위치
"객체가 하나뿐이어야 한다"는 요구는 클래스가 강제할 수도 있고, 생성하는 쪽(컨테이너)이 보장할 수도 있다. 클래스가 강제하면 호출자가 `getInstance()`에 직접 묶여 교체와 테스트가 어렵다. 컨테이너가 보장하면 클래스는 평범한 객체로 남고, 의존성은 생성자로 주입받는다. 대부분의 애플리케이션 코드에서는 후자가 낫다.

## 구현 선택
홀더 방식이나 enum은 락 없이 안전하고 읽기 쉽다. 이중 확인 잠금은 `volatile` 없이는 부분 초기화 객체를 노출할 수 있어 실수하기 쉽다. 직렬화가 필요하면 `readResolve`를 두거나 enum을 쓴다. 이 선택보다 중요한 것은 인스턴스가 불변이거나 무상태인가다.

## 전역 상태의 비용
싱글턴은 사실상 전역 변수라 어디서 바뀌는지 추적하기 어렵다. 멀티스레드에서는 공유 상태에 대한 동기화와 가시성 문제를 낳고, 단위 테스트에서는 격리를 깬다. 설정·로거·캐시처럼 한 번 정하면 거의 바뀌지 않는 객체에 한정해 쓰고, 나머지는 주입으로 푼다.

## 피할 것
- 가변 상태를 가진 싱글턴을 락 없이 공유하는 일.
- 테스트에서 싱글턴을 초기화하려고 리플렉션으로 필드를 건드리는 일.

## diagram

flowchart LR
a[호출자 A] --> g{getInstance}
b[호출자 B] --> g
g --> i[(유일한 인스턴스)]

## practice

- 공유가 필요한 객체는 직접 싱글턴을 만들지 말고 스프링 빈으로 등록해 생성자 주입으로 쓴다.
- 코드 리뷰에서 `static` 필드에 가변 객체를 두는 곳을 찾아 스레드 안전한지, 테스트가 격리되는지 본다.
- 어쩔 수 없이 직접 구현해야 하면 홀더 방식이나 enum으로 쓴다.

## interview

- **Q. 싱글턴을 스레드 안전하게 구현하는 방법은?**
  - 즉시 초기화, 홀더 클래스, enum, 또는 `volatile`을 쓴 이중 확인 잠금이 있다. 홀더 방식은 JVM 클래스 초기화를 활용한다.
- **Q. 싱글턴의 단점은 무엇인가요?**
  - 전역 상태가 되어 결합이 높아지고, 테스트에서 교체하기 어렵고, 멀티스레드에서 상태 공유 문제가 생긴다.
- **Q. 스프링 빈의 싱글턴은 GoF 싱글턴과 같은가요?**
  - 아니다. 스프링은 컨테이너 안에서 빈 이름당 하나를 관리할 뿐 클래스가 강제하지 않는다. 같은 클래스를 다른 이름으로 여러 개 등록할 수도 있다.

## example

```java
class EagerConfig {
    private static final EagerConfig INSTANCE = new EagerConfig();   // 클래스 로딩 때 한 번

    private EagerConfig() { }                                       // 밖에서 new 금지

    static EagerConfig getInstance() { return INSTANCE; }
}

class LazyHolder {
    private LazyHolder() { }

    private static class Holder {                                    // 처음 쓸 때 로딩된다
        static final LazyHolder INSTANCE = new LazyHolder();
    }

    static LazyHolder getInstance() { return Holder.INSTANCE; }
}

enum Registry {
    INSTANCE;                                                        // 가장 짧은 방법

    private int count;

    synchronized int next() { return ++count; }
}

class SingletonDemo {
    public static void main(String[] args) {
        System.out.println(EagerConfig.getInstance() == EagerConfig.getInstance());  // true
        System.out.println(LazyHolder.getInstance() == LazyHolder.getInstance());    // true
        System.out.println(Registry.INSTANCE.next());                                // 1
        System.out.println(Registry.INSTANCE.next());                                // 2
    }
}
```

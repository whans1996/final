---
name: 프록시와 자기 호출 문제 (JDK 동적 프록시·CGLIB)
category: spring
difficulty: SENIOR
reference: https://docs.spring.io/spring-framework/reference/core/aop/proxying.html
prereq: AOP (관점 지향 프로그래밍), 인터페이스와 다형성
---

## summary

스프링 AOP는 빈을 프록시로 감싸 부가 기능을 입히는데, 대상이 인터페이스를 구현하면 JDK 동적 프록시를, 아니면 대상 클래스를 상속한 CGLIB 프록시를 만든다. 프록시는 바깥에서 들어오는 호출만 가로채므로, 객체 안에서 `this`로 부른 메서드에는 `@Transactional` 같은 부가 기능이 적용되지 않는다.

## body

## 핵심
- 대상이 인터페이스를 하나 이상 구현하면 JDK 동적 프록시가 쓰이고, 대상이 구현한 모든 인터페이스가 프록시된다. 인터페이스가 없으면 CGLIB이 실행 중에 대상의 하위 클래스를 만들어 프록시로 쓴다.
- JDK 프록시는 인터페이스에 선언된 메서드만 가로챈다. CGLIB 프록시는 인터페이스에 없는 메서드까지 대상 클래스의 메서드를 모두 덮을 수 있다(단 아래 제약).
- 스프링 부트는 자동 설정으로 CGLIB 프록시를 기본으로 쓰고, `spring.aop.proxy-target-class=false`로 바꾸면 JDK 프록시를 쓴다.
- 프록시를 거친 호출이 대상 객체 안으로 들어가면, 그 안에서 `this.other()`로 부른 호출은 프록시가 아니라 대상 자신을 부른다. 그래서 `other()`에 붙은 부가 기능은 돌지 않는다.

## 주의
- CGLIB은 상속으로 프록시를 만들기 때문에 `final` 클래스는 프록시할 수 없고, `final`·`private` 메서드나 다른 패키지에서 보이지 않는 메서드에는 부가 기능을 입힐 수 없다.
- 자기 호출 문제는 오류 없이 부가 기능만 조용히 빠진다. 트랜잭션이 걸렸는지는 테스트로 확인해야 드러난다.

## summary-beginner

스프링은 빈 앞에 대리인(프록시)을 세워 두고, 바깥에서 오는 부탁은 대리인이 먼저 받아 트랜잭션 같은 준비를 해요. 그런데 빈이 자기 안에서 자기 메서드를 부르면 대리인을 거치지 않으니, 그 준비가 빠져요.

## summary-junior

인터페이스가 있으면 JDK 동적 프록시, 없으면 CGLIB 하위 클래스 프록시가 생기고 스프링 부트는 기본으로 CGLIB을 쓴다. 같은 클래스 안의 `this.method()` 호출은 프록시를 건너뛰므로 `@Transactional`·`@Async`·`@Cacheable`이 적용되지 않는다. 메서드를 다른 빈으로 옮겨 그 빈을 통해 부르는 것이 기본 해법이다.

## summary-senior

프록시 방식은 별도 컴파일 없이 위빙하는 대신 부가 기능을 "프록시를 지나는 호출"에만 붙인다. 해법은 구조 분리, 자기 주입, `AopContext.currentProxy()` 순으로 침습성이 커지고, 자기 호출까지 다뤄야 하면 바이트코드에 직접 위빙하는 AspectJ가 대안이다.

## body-beginner

회사 대표에게 오는 외부 전화는 비서가 먼저 받아 기록하고 일정을 잡아 줘요. 그런데 대표가 자기 메모를 보고 스스로 다른 일을 처리하면, 비서를 거치지 않았으니 기록도 일정 정리도 남지 않아요.

스프링에서 비서가 프록시예요. 다른 클래스가 주입받아 쓰는 빈은 사실 프록시이고, 바깥에서 부른 메서드는 프록시가 먼저 받아 트랜잭션 시작 같은 일을 해 줘요. 하지만 빈이 자기 안에서 `this`로 다른 메서드를 부르면 프록시를 건너뛰기 때문에, 그 메서드에 붙인 `@Transactional`은 아무 일도 하지 않아요.

## 용어
- **프록시**: 진짜 객체 앞에 서서 호출을 대신 받는 대리 객체예요.
- **빈**: 스프링이 만들어 관리하는 객체예요.
- **자기 호출**: 객체가 자기 안에서 자기 메서드를 부르는 것이에요.
- **인터페이스**: 메서드 이름과 모양만 정해 둔 약속이에요. JDK 프록시는 이 약속을 구현하는 방식으로 만들어져요.

## 언제 보게 되나
- `@Transactional`을 붙였는데 예외가 나도 롤백되지 않을 때

## body-junior

## 호출 흐름
1. 컨트롤러가 주입받은 `orderService`는 실제로는 프록시다.
2. `orderService.place()`를 부르면 프록시가 먼저 받아 부가 기능(트랜잭션 시작 등)을 실행하고 대상 객체의 `place()`를 부른다.
3. `place()` 안에서 `this.audit()`를 부르면 대상 객체가 자기 메서드를 직접 부른다. 프록시는 이 호출을 모른다.
4. 그래서 `audit()`에 붙은 `@Transactional(propagation = Propagation.REQUIRES_NEW)`는 무시되고, `audit()`은 바깥 트랜잭션 안에서 평범한 메서드처럼 실행된다.

## 고치는 방법 (권장 순)
1. 자기 호출이 생기지 않게 구조를 바꾼다. `audit()`을 별도 빈 `AuditService`로 옮기고 주입받아 부른다. 공식 문서가 가장 덜 침습적이라고 권하는 방법이다.
2. 자기 자신의 빈(프록시)을 주입받아 그 참조로 부른다. 공식 문서가 대안으로 소개하는 방법이다. 다만 스프링은 자기 참조 주입을 다른 후보가 없을 때만 쓰는 대체(fallback) 수단으로 다루므로 일반 의존성처럼 쓰지 않는다.
3. `AopContext.currentProxy()`로 지금 프록시를 꺼내 부른다. 공식 문서가 최후 수단으로만 허용하며 강하게 권하지 않는다. 코드가 스프링 AOP에 묶이고, 프록시를 노출하는 설정(`@EnableAspectJAutoProxy`의 `exposeProxy`나 `ProxyFactory`의 `setExposeProxy`)이 필요하다.

## 왜 프록시 종류가 중요한가
JDK 프록시는 대상이 구현한 인터페이스만 구현한 별도 객체라서 대상 클래스의 하위 타입이 아니다. 그래서 JDK 프록시를 쓰는 설정에서 구현 클래스 타입으로 주입받으면 타입이 맞지 않는다. 인터페이스에 없는 메서드에는 부가 기능도 입혀지지 않는다.

## body-senior

## 설계 의도와 대가
스프링 AOP는 프록시로 런타임에 위빙하므로 별도 컴파일러나 로드 타임 위빙 없이 쓸 수 있다. 그 대가로 부가 기능은 프록시를 거치는 호출에만 붙는다. AspectJ의 컴파일 시점·로드 시점 위빙은 부가 기능을 바이트코드 안에 넣으므로 자기 호출 문제가 없다.

## 전역 설정은 가장 강한 쪽으로 합쳐진다
`@EnableAspectJAutoProxy`, `@EnableTransactionManagement` 같은 설정의 `proxyTargetClass`는 하나의 자동 프록시 생성기로 합쳐지고, 어느 한 곳이라도 클래스 기반 프록시를 요구하면 모두 CGLIB이 된다. 그래서 한 기능의 설정만 바꿔 그 기능의 프록시 방식을 따로 정할 수 없다. 빈 하나만 다르게 하려면 `@Proxyable`로 그 빈의 방식을 지정한다.

## CGLIB의 세부
CGLIB 프록시 인스턴스는 Objenesis로 만들어 대상 생성자가 두 번 불리지 않는다. JVM이 생성자 우회를 허용하지 않으면 두 번 불릴 수 있다. 모듈 경로에 배포할 때는 `java.lang` 클래스 같은 대상에 CGLIB 프록시를 만들 수 없는 제약도 있다.

## 해법 비교
- 구조 분리: 클래스가 하나 늘지만 프록시 경계가 코드 구조에 드러나 읽는 사람이 바로 안다.
- 자기 주입: 코드 변경은 작지만 자기 자신을 참조하는 의존이 생기고, 왜 그렇게 했는지 설명이 필요하다.
- `AopContext.currentProxy()`: 클래스가 자신이 AOP 문맥에서 돈다는 것을 알게 되어 AOP로 관심사를 떼어 낸 이점이 줄어든다.
- AspectJ 위빙: 자기 호출을 포함해 프록시 제약에서 벗어나지만 빌드나 실행 설정이 늘어난다.

## diagram

sequenceDiagram
participant C as 호출자
participant P as 프록시
participant T as 대상 빈
C->>P: place()
P->>T: 트랜잭션 시작 후 place()
Note over T: this.audit() 직접 호출, 프록시를 거치지 않음
T-->>P: 결과
P-->>C: 커밋 후 결과

## practice

- 트랜잭션·비동기·캐시 메서드는 다른 빈에서 부르게 클래스를 나누고, 같은 클래스 안에서 부르지 않는다.
- 부가 기능이 꼭 돌아야 하는 메서드는 실제로 적용되는지 통합 테스트로 확인한다(예: 롤백 여부, 다른 스레드에서 실행되는지).
- `final` 클래스·메서드나 `private` 메서드에 `@Transactional`을 붙이지 않는다. CGLIB이 덮을 수 없다.
- 구현 클래스 타입으로 주입받는 코드가 있으면 `spring.aop.proxy-target-class`를 `false`로 바꾸기 전에 확인한다.

## interview

- **Q. 스프링은 언제 JDK 동적 프록시를 쓰고 언제 CGLIB을 쓰나요?**
  - 대상이 인터페이스를 구현하면 JDK 동적 프록시, 아니면 CGLIB 하위 클래스 프록시가 기본 규칙이다. 클래스 기반을 강제하는 설정이 있으면 모두 CGLIB이 되고, 스프링 부트는 기본으로 CGLIB을 쓴다.
- **Q. 같은 클래스 안에서 부른 @Transactional 메서드에 트랜잭션이 적용되지 않는 이유는?**
  - 부가 기능은 프록시가 호출을 받을 때 실행되는데, 객체 안의 `this` 호출은 프록시가 아니라 대상 객체를 직접 부르기 때문이다.
- **Q. 이 문제를 어떻게 고치나요?**
  - 메서드를 다른 빈으로 옮겨 그 빈을 통해 부르는 것이 우선이다. 자기 주입은 대안이지만 자기 참조는 대체 수단으로만 쓰이고, `AopContext.currentProxy()`는 최후 수단이다. 자기 호출까지 다뤄야 하면 AspectJ 위빙을 검토한다.

## example

```java
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
class OrderService {
    private final AuditService auditService;

    OrderService(AuditService auditService) {
        this.auditService = auditService;
    }

    @Transactional
    public void place(long orderId) {
        // 주문 저장 ...
        this.auditInside(orderId);      // 자기 호출: 프록시를 거치지 않아 REQUIRES_NEW가 무시된다
        auditService.record(orderId);   // 다른 빈(프록시)을 통해 부르므로 새 트랜잭션이 시작된다
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void auditInside(long orderId) {
        // 바깥 트랜잭션 안에서 그냥 실행된다
    }
}

@Service
class AuditService {
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(long orderId) {
        // 주문 트랜잭션과 따로 커밋된다
    }
}
```

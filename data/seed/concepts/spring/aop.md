---
name: AOP (관점 지향 프로그래밍)
category: spring
difficulty: SENIOR
reference: https://docs.spring.io/spring-framework/reference/core/aop/introduction-defn.html
prereq: IoC 컨테이너와 빈, 인터페이스와 다형성
ncs: 2001020211_23v6, 2001020221_23v6
---

## summary

AOP는 로깅·트랜잭션·권한 확인처럼 여러 곳에 반복되는 부가 기능을 핵심 로직과 분리해 한곳에서 적용하는 기법이다. 스프링은 프록시 객체로 이를 구현한다.

## body

## 핵심
- Aspect(부가 기능 모듈), Advice(언제 무엇을 할지: `@Before`, `@Around` 등), Pointcut(어디에 적용할지)으로 구성된다.
- 스프링 AOP는 빈을 프록시로 감싸 메서드 호출 앞뒤에 끼어든다. `@Transactional`도 이 방식이다.

## 주의
- 같은 클래스 안에서 자기 메서드를 호출(self-invocation)하면 프록시를 거치지 않아 AOP가 적용되지 않는다.
- private 메서드에는 적용되지 않는다.
- 너무 넓은 Pointcut은 어디서 무엇이 실행되는지 추적하기 어렵게 만든다.

## summary-beginner

AOP는 여러 방에 같은 화재경보기를 하나씩 설치하는 대신, 건물 전체에 경보 시스템을 한 번에 까는 것과 비슷해요. 트랜잭션처럼 여러 클래스에 걸친 일을 한곳에 모아 적용해요.

## summary-junior

`@Aspect` 클래스에 Pointcut 표현식과 Advice(`@Before`, `@AfterReturning`, `@Around` 등)를 정의하면, 스프링 AOP가 프록시로 대상 메서드 실행 앞뒤에 그 동작을 끼워 넣는다.

## summary-senior

스프링 AOP는 런타임 프록시로 위빙해 별도 컴파일러 없이 쓸 수 있는 대신, 조인 포인트를 메서드 실행으로만 한정한다.

## body-beginner

건물마다 방이 많다고 생각해 보세요. 방마다 직접 경보기를 달면 하나를 바꿀 때 모든 방을 돌아다녀야 해요. 대신 건물 전체를 덮는 경보 시스템을 한 번 깔면 관리가 한곳에서 끝나요. AOP는 트랜잭션 관리처럼 여러 클래스에 공통으로 필요한 일을 이렇게 한곳에 모으는 방법이에요.

## 용어
- Aspect: 여러 클래스에 걸친 관심사(예: 트랜잭션 관리)를 묶은 모듈이에요. 스프링에서는 `@Aspect`를 붙인 평범한 클래스로 만들 수 있어요.
- Join point: 프로그램 실행 중 끼어들 수 있는 지점이에요. 스프링 AOP에서는 항상 메서드 실행을 뜻해요.
- Advice: 그 지점에서 실제로 하는 일이에요. 메서드 실행 전(before), 후(after), 앞뒤를 감싸는(around) 종류가 있어요.
- Pointcut: 어느 지점에 Advice를 적용할지 고르는 조건이에요.

## 언제 보게 되나
`@Aspect`가 붙은 클래스나 `execution(...)` 같은 표현식을 보면 AOP 코드예요. 처음에는 "어디에(Pointcut) 무엇을(Advice) 하는지"만 읽어 내도 충분해요.

## body-junior

## 핵심
- Pointcut은 조인 포인트를 고르는 조건이고, 스프링은 기본으로 AspectJ 포인트컷 표현식 언어를 쓴다.
- Advice는 Pointcut과 연결되어, 조건에 맞는 모든 조인 포인트에서 실행된다.
- Advice 파라미터는 정적 타입이라 `Object` 배열 대신 반환값 타입 같은 알맞은 타입으로 받는다.

## 실행 시점
- `@Before`: 메서드 실행 전에 돈다. 예외를 던지지 않는 한 실행 흐름을 막지 못한다.
- `@AfterReturning`: 메서드가 예외 없이 정상 반환한 뒤 돈다.
- `@AfterThrowing`: 메서드가 예외를 던지고 끝났을 때 돈다.
- `@After`: 정상이든 예외든 끝나기만 하면 돈다(finally와 같다).
- `@Around`: 메서드 호출 앞뒤를 감싼다. 원래 메서드로 진행할지, 자기 값을 반환하거나 예외를 던져 건너뛸지를 직접 정한다.

## 주의
- 필요한 동작을 할 수 있는 가장 약한 Advice를 고른다. 반환값으로 캐시를 갱신하는 정도라면 `@Around`보다 `@AfterReturning`이 낫다.
- `@Around`에서는 `proceed()`를 직접 호출해야 하므로, 빠뜨리면 원래 메서드가 실행되지 않는다. 더 구체적인 Advice는 이런 실수 자체를 막는다.

## body-senior

## 설계 의도
- 스프링 AOP는 다른 순수 자바 AOP 프레임워크처럼 런타임에 위빙한다. AspectJ 컴파일러나 로드 타임 위빙 없이 쓸 수 있는 대신, 조인 포인트는 메서드 실행으로만 한정된다.
- 대상 객체는 항상 프록시로 감싸이고, 프록시는 JDK 동적 프록시나 CGLIB 프록시다. Advice는 조인 포인트를 둘러싼 인터셉터 체인으로 표현된다.
- 용어는 직관적이지 않지만 스프링 고유 용어를 만들지 않고 일반 AOP 용어를 그대로 따랐다.

## 다른 선택지와 기준
- Aspect는 `@Aspect` 애너테이션 방식(@AspectJ 스타일)이나 스키마 기반 방식으로 만들 수 있다.
- Introduction으로 기존 빈에 새 인터페이스와 구현을 덧붙일 수 있다(예: `IsModified` 인터페이스로 캐싱 단순화).
- Advice 종류는 가장 덜 강력한 것을 고른다. `@Around`는 모든 경우를 덮지만 프로그래밍 모델이 복잡해지고 실수 여지가 커진다.

## 실제 가치
Pointcut은 객체 상속 구조와 무관하게 Advice를 겨냥하게 해 준다. 예를 들어 서비스 계층의 모든 비즈니스 메서드처럼 여러 객체에 흩어진 메서드에 선언적 트랜잭션을 한 번에 적용할 수 있다. 단순 인터셉션만 제공하던 이전 기술과 구분되는 지점이 이것이다.

## diagram
sequenceDiagram
participant C as 호출자
participant P as 프록시
participant A as 부가 기능
participant T as 대상 빈
C->>P: 메서드 호출
P->>A: 앞 처리 (로그·트랜잭션)
P->>T: 실제 메서드
T-->>P: 결과
P->>A: 뒤 처리
P-->>C: 결과

## practice
- 로깅, 실행 시간 측정, 트랜잭션처럼 여러 곳에 반복되는 일을 한 곳에 모은다.
- `@Transactional`·`@Cacheable`·`@Async`가 모두 프록시로 동작한다.
- 같은 클래스 안에서 `this.메서드()`로 부르면 프록시를 거치지 않아 적용되지 않는다.
- 포인트컷을 너무 넓게 잡으면 모든 빈에 영향을 주니 패키지·애너테이션으로 좁힌다.

## interview
- **Q. AOP란?**
  - 핵심 로직과 섞이는 공통 관심사를 따로 떼어 선언적으로 끼워 넣는 방식이다.
- **Q. 스프링 AOP는 어떻게 동작하나요?**
  - 대상 빈 앞에 프록시를 두고, 호출이 프록시를 지나며 부가 기능이 실행된다.
- **Q. 자기 호출에서 AOP가 안 먹는 이유는?**
  - 같은 객체 안의 호출은 프록시가 아니라 대상 객체를 직접 부르기 때문이다.

## example

```java
@Aspect
@Component
public class TimingAspect {

    @Around("execution(* com.example..service.*.*(..))")
    public Object measure(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.currentTimeMillis();
        try {
            return pjp.proceed();
        } finally {
            long ms = System.currentTimeMillis() - start;
            System.out.println(pjp.getSignature() + " " + ms + "ms");
        }
    }
}
```

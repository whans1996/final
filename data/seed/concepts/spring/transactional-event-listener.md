---
name: 애플리케이션 이벤트 (@TransactionalEventListener)
category: spring
difficulty: SENIOR
reference: https://docs.spring.io/spring-framework/reference/core/beans/context-introduction.html
---

## summary

스프링 이벤트는 `ApplicationEventPublisher`로 이벤트를 발행하면 관리되는 빈의 `@EventListener` 메서드가 받아 처리하는 구조다. @TransactionalEventListener는 기본으로 트랜잭션이 커밋된 뒤에 리스너를 실행한다.

## body

## 핵심
- `ApplicationEventPublisher.publishEvent(이벤트)`로 발행한다. 스프링 4.2부터는 `ApplicationEvent`를 상속하지 않은 객체도 이벤트로 발행할 수 있다.
- `@EventListener`: 발행 즉시 같은 스레드·같은 트랜잭션 안에서 실행된다.
- `@TransactionalEventListener`: 기본 단계 `AFTER_COMMIT`에서, 즉 발행자의 트랜잭션이 커밋된 뒤에 실행된다.
- `@Async`와 함께 쓰면 커밋 후 별도 스레드에서 처리한다.

## AI 코드에서 보이는 모습
공식 예제에서는 메일 서비스가 차단 목록에 있는 주소를 만나면 `BlockedListEvent`를 발행하고, 알림을 맡은 다른 빈이 `@EventListener`로 그 이벤트를 받아 처리한다.

## 주의
- 비동기 리스너가 던진 예외는 호출한 쪽으로 전파되지 않는다.
- `EntityCreatedEvent<Person>`처럼 제네릭으로 거르는 리스너는 타입 소거 때문에, 발행한 이벤트가 제네릭 파라미터를 확정한 타입일 때만 동작한다.

## summary-beginner

애플리케이션 이벤트는 한 빈이 "이런 일이 있었어요"라고 이벤트를 발행하면, 그 이벤트를 받기로 한 리스너 메서드들이 받아서 처리하는 방식이에요.

## summary-junior

`ApplicationEventPublisher.publishEvent()`로 이벤트를 발행하고, 빈 메서드에 `@EventListener`를 달아 받는다. 기본은 동기 실행이라 `publishEvent()`는 모든 리스너가 끝날 때까지 기다린다.

## summary-senior

이벤트는 발행자와 처리자를 떼어 놓는 대신 흐름을 코드에서 바로 따라가기 어렵게 만든다. 기본 동기·단일 스레드 방식은 발행자의 트랜잭션 안에서 리스너가 돈다는 장점이 있지만, 리스너의 지연과 실패가 발행자에게 그대로 전해진다.

## body-beginner

처음에는 학교 방송에 빗대어 생각하면 쉬워요. 방송실이 알리면 듣고 있던 반들이 각자 움직이는 모습을 떠올려 보세요. 스프링에서는 한 빈이 `ApplicationEventPublisher`의 `publishEvent()`로 이벤트를 알리면, `@EventListener`가 붙은 메서드가 그 이벤트를 받아요.

공식 문서 예제에서는 메일 서비스가 차단된 주소를 만나면 이벤트를 알리고, 알림을 맡은 다른 빈이 그 이벤트를 받아 처리해요.

## 용어
- 이벤트: 일어난 일을 담아 발행하는 객체예요. 스프링 4.2부터는 아무 객체나 이벤트로 보낼 수 있어요.
- 발행(publish): `publishEvent()`를 불러 이벤트를 리스너들에게 보내는 일이에요.
- 리스너(listener): 이벤트를 받아 처리하는 쪽이에요. 관리되는 빈의 메서드에 `@EventListener`를 달면 리스너가 돼요.
- 동기: 기본 설정에서는 `publishEvent()`가 모든 리스너의 처리가 끝날 때까지 기다려요. 이걸 동기 방식이라고 해요.

## 언제 보게 되나요
코드에서 `publishEvent(...)` 호출과 `@EventListener`가 붙은 메서드가 함께 보이면 이벤트를 쓰는 코드라고 보면 돼요. `@TransactionalEventListener`는 그중에서 트랜잭션 결과에 맞춰 리스너를 실행하는 변형이에요.

## body-junior

## 핵심
- 이벤트는 `ApplicationEventPublisher`의 `publishEvent()`로 발행한다. 클래스가 `ApplicationEventPublisherAware`를 구현하면 컨테이너가 설정 시점에 `setApplicationEventPublisher()`를 불러 준다. 넘어오는 것은 사실 컨테이너 자신이다.
- 관리되는 빈의 아무 메서드에나 `@EventListener`를 달면 리스너가 된다. 파라미터 타입으로 받을 이벤트가 정해지고, `@EventListener(condition = "#blEvent.content == 'my-event'")`처럼 SpEL 조건을 걸 수 있다.
- 리스너가 값을 반환하면 그 값이 다음 이벤트로 발행된다. 순서는 `@Order`로 정한다.

## 순서
1. 발행자가 `publishEvent()`를 부른다.
2. 기본 설정에서는 같은 스레드에서 리스너들이 차례로 실행된다.
3. 모든 리스너가 끝나야 `publishEvent()`가 돌아온다.

동기·단일 스레드이기 때문에, 트랜잭션 안에서 발행했다면 리스너도 발행자의 트랜잭션 컨텍스트 안에서 동작한다.

## 주의
- 특정 리스너만 비동기로 돌리려면 `@Async`를 함께 단다. 이때는 값을 반환해 다음 이벤트를 발행할 수 없으므로 `ApplicationEventPublisher`를 주입해 직접 발행한다.
- 비동기 처리에서는 ThreadLocal과 로깅 컨텍스트가 기본으로 전파되지 않는다.

## body-senior

## 설계 의도
기본 이벤트 전달을 동기·단일 스레드로 둔 것은 리스너가 발행자의 트랜잭션 컨텍스트 안에서 동작하게 하려는 선택이다. 그 대가로 `publishEvent()`는 리스너가 모두 끝날 때까지 막히고, 느린 리스너 하나가 발행자 응답 시간을 늘린다.

## 다른 선택지
- 리스너 단위 비동기: `@EventListener`에 `@Async`를 더한다. 발행자는 기다리지 않지만 트랜잭션·ThreadLocal·로깅 컨텍스트를 공유하지 않는다.
- 기본 전략 바꾸기: `applicationEventMulticaster`라는 이름의 빈으로 `SimpleApplicationEventMulticaster`를 구성해 전체 이벤트 처리를 비동기로 바꿀 수 있다. 이 경우에도 ThreadLocal과 로깅 컨텍스트는 전파되지 않는다.
- 트랜잭션 결과에 맞춰 실행해야 하는 부가 작업에는 `@TransactionalEventListener`를 쓴다.

리스너가 발행자의 트랜잭션 컨텍스트 안에서 돌아야 하면 기본 동기 방식을, 리스너를 별도 스레드에서 처리해야 하면 `@Async`를 고른다.

## 위험
- 비동기로 바꾸면 요청 ID 같은 로깅 컨텍스트가 리스너 로그에서 빠져 추적이 어려워진다.
- 반환값으로 다음 이벤트를 잇는 방식은 비동기 리스너에서 동작하지 않는다.

## example

```java
public record AnalysisRequested(long analysisId) { }
```

```java
@Service
public class AnalysisService {

    @Transactional
    public long request(AnalysisRequest req, long userId) {
        Analysis analysis = Analysis.of(req, userId);
        analysisMapper.insert(analysis);  // useGeneratedKeys로 id가 채워진다
        events.publishEvent(new AnalysisRequested(analysis.getId()));
        return analysis.getId();          // 커밋되면 리스너가 실행된다
    }
}
```

```java
@Component
public class AnalysisStarter {

    @Async
    @TransactionalEventListener      // 기본 AFTER_COMMIT
    public void on(AnalysisRequested event) {
        worker.run(event.analysisId());
    }
}
```

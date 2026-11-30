---
name: 애플리케이션 이벤트 (@TransactionalEventListener)
category: spring
difficulty: SENIOR
reference: https://docs.spring.io/spring-framework/reference/core/beans/context-introduction.html
---

## summary

스프링 이벤트는 "어떤 일이 일어났다"를 발행하고 관심 있는 리스너가 받아 처리하게 해 서비스 간 직접 호출을 줄인다. @TransactionalEventListener는 트랜잭션이 커밋된 뒤에만 리스너를 실행한다.

## body

## 핵심
- `ApplicationEventPublisher.publishEvent(이벤트)`로 발행한다. 이벤트는 보통 record로 만든다.
- `@EventListener`: 발행 즉시 같은 스레드·같은 트랜잭션 안에서 실행된다.
- `@TransactionalEventListener`: 기본 단계가 `AFTER_COMMIT`이다. 롤백되면 실행되지 않으므로 "저장이 확정된 뒤 알림·비동기 작업 시작"에 맞다.
- `@Async`와 함께 쓰면 커밋 후 별도 스레드에서 처리한다.

## AI 코드에서 보이는 모습
가입 후 환영 메일, 글 작성 후 활동 피드 기록, 분석 접수 후 파이프라인 시작처럼 "주 작업 + 부가 작업"을 나눌 때 쓴다.

## 주의
- 트랜잭션 없이 발행하면 `@TransactionalEventListener`는 실행되지 않는다(`fallbackExecution = true`로 바꿀 수 있다).
- `AFTER_COMMIT` 리스너 안에서 DB에 쓰려면 이미 끝난 트랜잭션에 참여할 수 없으므로 `REQUIRES_NEW` 트랜잭션을 연다.
- 이벤트 흐름이 많아지면 코드만 보고 실행 순서를 추적하기 어렵다. 꼭 필요한 곳에만 쓴다.

## summary-beginner

애플리케이션 이벤트는 사내 방송 같은 거예요. 한 곳에서 "회원 가입이 끝났어요!" 하고 알리면, 그 소식을 듣고 싶은 곳들이 각자 알아서 할 일을 해요.

## summary-junior

`ApplicationEventPublisher.publishEvent()`로 이벤트를 발행하고, 빈 메서드에 `@EventListener`를 달아 받는다. 기본은 동기 실행이라 `publishEvent()`는 모든 리스너가 끝날 때까지 기다린다.

## summary-senior

이벤트는 발행자와 처리자를 떼어 놓는 대신 흐름을 코드에서 바로 따라가기 어렵게 만든다. 기본 동기·단일 스레드 방식은 발행자의 트랜잭션 안에서 리스너가 돈다는 장점이 있지만, 리스너의 지연과 실패가 발행자에게 그대로 전해진다.

## body-beginner

학교 방송을 떠올려 보세요. 방송실에서 "급식 준비 끝났습니다"라고 알리면, 각 반은 그 방송을 듣고 각자 급식실로 가요. 방송실은 어느 반이 듣고 있는지 몰라도 돼요. 스프링의 이벤트도 같아요. 한 서비스가 "이런 일이 일어났다"를 알리기만 하면, 관심 있는 다른 클래스들이 소식을 받아 처리해요.

이렇게 하면 회원 가입 서비스가 메일 발송, 포인트 지급 같은 부가 작업 코드를 직접 부르지 않아도 돼요.

## 용어
- 이벤트: "무슨 일이 일어났다"를 담은 작은 객체예요.
- 발행(publish): 이벤트를 알리는 거예요.
- 리스너(listener): 이벤트를 듣고 처리하는 메서드예요.
- 동기: 리스너가 처리를 다 끝낼 때까지 알린 쪽이 기다리는 방식이에요.

## 언제 보게 되나요
AI가 만든 코드에서 `publisher.publishEvent(new ...Event(...))`와 `@EventListener`가 붙은 메서드가 짝으로 보이면 이벤트를 쓰는 거예요. `@TransactionalEventListener`는 그중에서 트랜잭션 결과에 맞춰 리스너를 실행하는 변형이에요.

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

고르는 기준은 "리스너가 발행자의 트랜잭션과 같이 성공·실패해야 하는가"다.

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

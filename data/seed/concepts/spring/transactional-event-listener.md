---
name: 애플리케이션 이벤트 (@TransactionalEventListener)
category: spring
difficulty: SENIOR
reference: https://docs.spring.io/spring-framework/reference/data-access/transaction/event.html
prereq: @Transactional 선언적 트랜잭션
ncs: 2001020211_23v6, 2001020206_23v6
---

## summary

@TransactionalEventListener는 이벤트 리스너를 이벤트가 발행된 트랜잭션의 단계에 묶는다. 기본으로는 그 트랜잭션이 커밋된 뒤에 이벤트를 처리하므로, 트랜잭션 결과가 리스너에게 중요할 때 쓴다.

## body

## 핵심
- 일반 리스너는 `@EventListener`로 등록하고, 트랜잭션에 묶어야 하면 `@TransactionalEventListener`를 쓴다. 스프링 4.2부터 가능하다.
- 기본으로 커밋 단계(`AFTER_COMMIT`)에 묶여, 이벤트를 발행한 트랜잭션이 성공적으로 커밋된 뒤에만 처리한다.
- `phase` 속성으로 `BEFORE_COMMIT`, `AFTER_ROLLBACK`, 커밋이든 롤백이든 완료 시점인 `AFTER_COMPLETION`을 고를 수 있다.

## AI 코드에서 보이는 모습
공식 예제에서는 한 컴포넌트가 주문 생성 이벤트를 발행하고, 리스너는 그 트랜잭션이 커밋된 뒤에만 `CreationEvent<Order>`를 받아 처리한다.

## 주의
- 진행 중인 트랜잭션이 없으면 리스너는 아예 호출되지 않는다. 이 동작은 `fallbackExecution = true`로 바꿀 수 있다.
- 리액티브 트랜잭션은 스레드 로컬 대신 Reactor 컨텍스트를 쓰므로, 트랜잭션 컨텍스트를 이벤트의 source로 담아 발행해야 한다.

## summary-beginner

@TransactionalEventListener는 "저장이 확실히 끝나면 그때 알려 줘"라고 맡겨 둔 리스너예요. 이벤트를 발행한 트랜잭션이 커밋된 뒤에 이벤트를 처리해요.

## summary-junior

`@TransactionalEventListener`는 리스너를 트랜잭션 단계에 묶는다. 기본 `phase`는 `AFTER_COMMIT`이고 `BEFORE_COMMIT`·`AFTER_ROLLBACK`·`AFTER_COMPLETION`으로 바꿀 수 있으며, 트랜잭션이 없으면 호출되지 않는다.

## summary-senior

리스너 실행을 트랜잭션 결과에 묶어 커밋된 결과에만 반응하게 한다. 트랜잭션이 없으면 그 의미를 지킬 수 없으므로 기본으로 리스너를 호출하지 않는 쪽을 택했고, 예외는 `fallbackExecution`으로 명시해야 한다.

## body-beginner

온라인 쇼핑에 빗대어 볼게요. 결제가 확실히 끝난 뒤에야 "주문 완료" 문자를 보내야지, 결제가 실패했는데 문자부터 가면 곤란하겠죠. `@TransactionalEventListener`는 이런 순서를 맞춰 주는 리스너예요. 기본으로는 이벤트를 발행한 트랜잭션이 성공적으로 커밋된 뒤에 이벤트를 처리해요.

공식 문서 예제에서도 한 컴포넌트가 주문 생성 이벤트를 발행하고, 리스너는 그 트랜잭션이 커밋된 뒤에만 이벤트를 처리해요.

## 용어
- 리스너: 이벤트를 받아 처리하는 메서드예요. 트랜잭션과 상관없는 보통 리스너는 `@EventListener`로 만들어요.
- 커밋·롤백: 트랜잭션이 끝나는 두 가지 결과예요. 커밋은 확정, 롤백은 취소예요.
- 단계(phase): 리스너를 트랜잭션의 어느 시점에 실행할지 정하는 값이에요. 기본은 커밋 뒤(`AFTER_COMMIT`)예요.

## 언제 보게 되나요
저장한 결과가 확정된 뒤에 해야 하는 일을 나눌 때 이 애너테이션을 만나게 돼요. 트랜잭션이 없는 곳에서 발행하면 리스너가 아예 불리지 않으니, 리스너가 움직이지 않으면 트랜잭션 안에서 발행했는지부터 확인해 보세요.

## body-junior

## 핵심
- 공식 예제처럼 `@Component` 빈의 메서드에 `@TransactionalEventListener`를 달고, 받을 이벤트(예: `CreationEvent<Order>`)를 파라미터로 선언한다.
- `phase` 속성으로 묶을 단계를 고른다. `BEFORE_COMMIT`, `AFTER_COMMIT`(기본), `AFTER_ROLLBACK`, 그리고 커밋·롤백을 모두 포함하는 완료 시점 `AFTER_COMPLETION`이 있다.
- 실행 중인 트랜잭션이 없으면 리스너는 호출되지 않는다. `fallbackExecution = true`를 주면 트랜잭션이 없어도 호출된다.

## 순서
1. 트랜잭션 안에서 컴포넌트가 이벤트(예: 주문 생성)를 발행한다.
2. 리스너는 지정한 트랜잭션 단계에 묶인다.
3. 기본 `AFTER_COMMIT`이면 트랜잭션이 성공적으로 커밋된 뒤에 리스너가 이벤트를 처리한다.

이 순서를 두는 이유는 현재 트랜잭션의 결과가 리스너에게 중요하기 때문이다. 결과가 정해진 뒤에 처리해야 리스너가 그 결과에 맞게 동작할 수 있다.

## 주의
- 롤백됐을 때 처리하려면 `AFTER_ROLLBACK`을, 성공·실패 모두 처리하려면 `AFTER_COMPLETION`을 명시한다.
- 리스너가 동작하지 않으면 먼저 발행 지점이 트랜잭션 안인지, `fallbackExecution`이 필요한지 확인하는 편이 빠르다.

## body-senior

## 설계 의도
스프링 4.2부터 리스너를 트랜잭션 단계에 묶을 수 있게 한 것은, 현재 트랜잭션의 결과가 리스너에게 중요할 때 이벤트를 더 유연하게 쓰게 하려는 것이다. 트랜잭션이 없으면 요구한 의미를 지킬 수 없으므로 기본으로 리스너를 아예 호출하지 않는다. 그 대가로 트랜잭션 밖에서도 처리하려면 `fallbackExecution = true`로 명시해야 한다.

## 다른 선택지
- 트랜잭션 결과와 상관없는 처리라면 일반 `@EventListener`로 등록한다.
- 커밋 직전에 처리할 일은 `BEFORE_COMMIT`, 롤백 대응은 `AFTER_ROLLBACK`, 결과와 관계없이 마무리할 일은 `AFTER_COMPLETION`으로 고른다.

## 위험
- 6.1부터 `PlatformTransactionManager`의 스레드 바운드 트랜잭션과 `ReactiveTransactionManager`의 리액티브 트랜잭션을 모두 지원한다. 전자에서는 리스너가 현재 스레드에 묶인 트랜잭션을 보는 것이 보장된다.
- 리액티브 트랜잭션은 스레드 로컬이 아니라 Reactor 컨텍스트를 쓰므로, 트랜잭션 컨텍스트를 발행하는 이벤트 인스턴스의 source로 넣어야 한다. 자세한 방법은 `TransactionalEventPublisher` javadoc을 따른다.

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

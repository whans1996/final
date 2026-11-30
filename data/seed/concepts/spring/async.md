---
name: @Async 비동기 실행
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/integration/scheduling.html
---

## summary

@Async를 붙인 메서드는 호출한 스레드가 아니라 별도 스레드 풀에서 실행된다. 오래 걸리는 작업(분석, 메일 발송)을 요청 처리와 분리해 응답을 먼저 돌려줄 때 쓴다.

## body

## 핵심
- 설정 클래스에 `@EnableAsync`를 붙인다.
- 반환 타입은 `void` 또는 `CompletableFuture<T>`.
- Boot는 `ThreadPoolTaskExecutor`를 자동 구성한다. `spring.task.execution.pool.*`로 크기를 조정한다.
- "요청 접수 → 202 응답 → 백그라운드 처리 → 상태를 DB에 기록 → 클라이언트가 조회" 패턴과 잘 맞는다.

## 주의
- 프록시 방식이라 **같은 클래스 안에서 호출하면 비동기로 실행되지 않는다.** 다른 빈에서 호출한다.
- `void` 메서드의 예외는 호출자에게 전달되지 않는다. 메서드 안에서 잡아 실패 상태를 기록하거나 `AsyncUncaughtExceptionHandler`를 둔다.
- 호출한 스레드의 트랜잭션과 `SecurityContext`는 이어지지 않는다. 필요한 값(사용자 ID 등)은 파라미터로 넘긴다.
- 커밋 전에 비동기 작업이 시작되면 아직 저장되지 않은 데이터를 읽을 수 있다. 커밋 후에 시작하려면 이벤트(`@TransactionalEventListener`)와 함께 쓴다.

## summary-beginner

@Async는 세탁소에 옷을 맡기고 영수증만 받아 바로 나오는 것과 같아요. 메서드를 부른 쪽은 기다리지 않고, 실제 일은 다른 스레드가 맡아서 해요.

## summary-junior

`@EnableAsync`로 켜고 메서드에 `@Async`를 붙이면, 호출은 즉시 반환되고 실제 실행은 Spring `TaskExecutor`에 제출된 작업에서 일어난다. 값을 돌려주려면 `Future`나 `CompletableFuture`를 반환한다.

## summary-senior

`@Async`는 실행 방식을 `TaskExecutor` 추상화 뒤로 숨겨 호출 코드를 단순하게 만든다. 대신 `void` 메서드의 예외는 호출자에게 전달되지 않아 따로 처리해야 한다.

## body-beginner

세탁소를 떠올려 보세요. 옷을 맡기면 직원이 영수증을 주고, 나는 세탁이 끝날 때까지 기다리지 않고 다른 볼일을 봐요. 세탁은 가게 안쪽에서 따로 진행되죠. `@Async`를 붙인 메서드도 이렇게, 부른 쪽은 곧바로 다음 줄로 넘어가고 실제 일은 뒤에서 다른 스레드가 처리해요.

## 용어
- 스레드: 프로그램 안에서 일을 하나씩 처리하는 작업자예요.
- 스레드 풀: 작업자 여러 명을 미리 두고 일을 나눠 맡기는 묶음이에요.
- `TaskExecutor`: 스프링에서 "이 일을 실행해 줘"라고 맡기는 창구예요. 맡긴 일을 언제 돌릴지는 이 창구가 정해요.
- `Future`: 세탁소 영수증처럼, 나중에 결과를 찾아갈 수 있는 표예요.

## 언제 보게 되나
오래 걸리는 작업을 요청 처리와 떼어 놓고 싶을 때 `@Async`가 붙은 메서드를 보게 돼요. 설정 클래스에 `@EnableAsync`가 함께 있어야 동작한다는 것부터 기억해 두세요.

## body-junior

## 핵심
- `@Configuration` 클래스에 `@EnableAsync`를 붙여야 `@Async`가 동작한다(`@Scheduled`는 `@EnableScheduling`).
- `@Async` 메서드는 인자를 받을 수 있다. 컨테이너가 돌리는 예약 작업이 아니라 호출자가 평소처럼 부르기 때문이다.
- 값을 돌려주려면 반환 타입이 `Future`여야 한다. `CompletableFuture`를 쓰면 다음 처리 단계와 바로 조합할 수 있다.
- `@Async("otherExecutor")`처럼 이름을 주면 그 실행기로 돌린다.

## 순서
1. 호출자가 `@Async` 메서드를 부르면 즉시 반환된다.
2. 실제 실행은 `TaskExecutor`에 제출된 작업으로 큐에 들어간다.
3. `TaskExecutor`가 내부 규칙에 따라 언제 실행할지 정한다.
4. `Future`를 반환했다면 호출자는 다른 일을 하다가 `get()`으로 결과를 받는다.

## 주의
- `void` 메서드에서 던진 예외는 잡히지 않고 호출자에게 전달되지 않는다. `AsyncUncaughtExceptionHandler`로 처리한다. `Future`를 반환하면 예외는 `get()`을 부를 때 던져진다.
- `@PostConstruct` 같은 생명주기 콜백에는 `@Async`를 함께 쓸 수 없다. 별도 초기화 빈이 대상 빈의 `@Async` 메서드를 부르게 한다.

## body-senior

## 설계 의도
- `TaskExecutor`는 `java.util.concurrent.Executor`와 같은 모양의 인터페이스(`execute(Runnable)`)다. Java SE와 Jakarta EE 환경의 차이를 이 추상화 뒤로 숨긴다.
- "executor"라는 이름은 실제 구현이 풀이라는 보장이 없음을 뜻한다. 단일 스레드이거나 동기 실행일 수도 있다.
- `@Async`에 XML 대응이 없는 이유는, 메서드가 처음부터 비동기로 설계되어야지 밖에서 비동기로 다시 선언할 대상이 아니라고 보기 때문이다.

## 다른 선택지와 기준
- `ThreadPoolTaskExecutor`: 가장 많이 쓰인다. `ThreadPoolExecutor` 설정(core·max 크기, 큐 용량)을 빈 속성으로 열고, 일시 정지·재개와 우아한 종료를 지원한다.
- `SimpleAsyncTaskExecutor`: 스레드를 재사용하지 않고 호출마다 새 스레드를 만든다. 동시 실행 한도를 둘 수 있고, `virtualThreads` 옵션으로 JDK 21 가상 스레드를 쓴다.
- 다른 종류의 `Executor`에 맞춰야 하면 `ConcurrentTaskExecutor`를 쓴다.
- `TaskDecorator`로 제출된 작업을 감싸 실행 전후 동작(로깅 등)을 끼워 넣을 수 있다.

## 실제 위험
`void` 반환은 예외가 조용히 사라지는 경로가 된다. 실패를 알아야 하는 작업이면 `Future` 계열을 반환하거나 `AsyncUncaughtExceptionHandler`를 반드시 둔다.

## example

```java
@Configuration
@EnableAsync
public class AsyncConfig { }
```

```java
@Service
public class AnalysisWorker {

    @Async
    public void run(long analysisId) {
        try {
            pipeline.execute(analysisId);
            statusService.markDone(analysisId);
        } catch (Exception e) {
            log.error("분석 실패 id={}", analysisId, e);
            statusService.markFailed(analysisId, e.getMessage());
        }
    }
}
```

```java
// Controller → Service가 저장 후 다른 빈의 @Async 메서드 호출 → 즉시 202 응답
```

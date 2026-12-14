---
name: 재시도와 동시성 제한 (@Retryable·@ConcurrencyLimit)
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/core/resilience.html
ncs: 2001020111_19v5, 2001020104_19v5
prereq: AOP (관점 지향 프로그래밍)
---

## summary

Spring Framework 7은 `@Retryable`로 실패한 메서드 호출을 간격을 두고 다시 시도하고, `@ConcurrencyLimit`으로 한 메서드를 동시에 실행하는 스레드 수를 제한한다. 둘 다 `@EnableResilientMethods`로 켜며, 외부 API처럼 잠깐씩 실패하거나 몰리면 안 되는 자원을 부를 때 쓴다.

## body

## 핵심
- `@Retryable`만 달면 어떤 예외든 다시 시도한다. 첫 실패 뒤 최대 3번(`maxRetries = 3`) 더 시도하므로 호출은 최대 4번이고, 시도 사이에는 1초를 기다린다. 끝까지 실패하면 대상 메서드가 마지막에 던진 원래 예외가 호출한 쪽으로 그대로 전달된다.
- 다시 시도할 예외는 `includes`, 제외할 예외는 `excludes`로 고른다. 던진 예외뿐 아니라 그 원인(cause)으로 감싸인 예외까지 비교한다. `@Retryable(ResourceAccessException.class)`는 `includes`를 쓴 것과 같다.
- 간격은 `delay`(기본 밀리초), 늘어나는 배수는 `multiplier`, 간격 상한은 `maxDelay`, 무작위 흔들림은 `jitter`로 정한다.
- `@ConcurrencyLimit(4)`는 그 메서드를 동시에 4개까지만 실행하게 한다. 기본 동작은 자리가 날 때까지 기다리는 것이고, `@ConcurrencyLimit(1)`이면 사실상 그 빈을 잠그는 효과가 난다.
- 처리는 `@Configuration` 클래스에 `@EnableResilientMethods`를 달아 켠다. 따로 켜려면 `RetryAnnotationBeanPostProcessor`나 `ConcurrencyLimitBeanPostProcessor`를 빈으로 등록한다.
- 어노테이션 대신 코드로 다시 시도하려면 `RetryTemplate`과 `RetryPolicy.builder()`를 쓴다.

## 주의
- 멱등하지 않은 호출(포인트 적립, 메일 발송, 결제)은 다시 시도하면 두 번 처리될 수 있다. 응답만 잃어버렸을 뿐 상대 서버는 이미 처리했을 수 있기 때문이다.
- 기본값은 모든 예외를 다시 시도한다. 잘못된 요청처럼 다시 해도 똑같이 실패할 예외까지 반복하지 않도록, 일시 장애 예외만 `includes`로 좁히기를 권한다.
- `@Transactional`과 함께 쓰면 재시도가 바깥, 트랜잭션이 안쪽에 놓인다. 그래서 시도마다 새 트랜잭션이 시작된다.

## summary-beginner

전화가 안 걸리면 잠깐 기다렸다 다시 거는 것처럼, 실패한 호출을 몇 번 더 시도해 주는 표시예요. 함께 쓰는 다른 표시는 "한 번에 몇 명까지만"을 정해서, 한꺼번에 너무 많은 요청이 몰리지 않게 줄을 세워요.

## summary-junior

`@Retryable`은 기본으로 모든 예외에 1초 간격으로 최대 3번 더 시도하고, `includes`·`delay`·`multiplier`·`maxDelay`·`jitter`로 조정한다. `@ConcurrencyLimit(n)`은 동시 실행을 n개로 묶는다. 둘 다 `@EnableResilientMethods`로 켜고, 멱등하지 않은 호출은 다시 시도하지 않는다.

## summary-senior

재시도·동시성 제한·타임아웃은 가용성 같은 품질 속성을 얻기 위한 전술(tactic)로 볼 수 있다. 일시 장애를 사용자에게서 감추는 대신 응답 시간과 상대 서버 부하를 키우므로, 어떤 예외를 몇 번, 어떤 간격으로 다시 시도할지가 곧 설계 결정이다.

## body-beginner

식당에 전화로 예약한다고 해 볼게요. 통화 중이라 안 걸리면 잠깐 기다렸다가 다시 걸죠. 바로바로 다시 걸면 식당 전화만 더 막히니까, 기다리는 시간을 조금씩 늘려 가요. 이게 재시도예요.

식당 주방은 한 번에 요리 네 개까지만 만들 수 있다고 해요. 주문이 열 개 들어오면 넷만 먼저 만들고 나머지는 차례를 기다려요. 이게 동시성 제한이에요.

왜이코드는 코드를 설명할 때 외부 AI 서비스를 불러요. 이런 호출은 네트워크가 잠깐 끊기는 것처럼 일시적인 이유로 실패할 수 있어요. 그럴 때 스프링에게 "이 메서드는 실패하면 조금 기다렸다 다시 해 줘", "이 메서드는 동시에 네 개까지만 돌려 줘"라고 표시 하나로 부탁할 수 있어요.

## 용어
- 재시도: 실패한 일을 같은 방법으로 다시 해 보는 거예요.
- 일시적 장애: 네트워크 끊김처럼 잠깐 뒤에 저절로 풀릴 수 있는 실패예요.
- 예외: 프로그램이 "문제가 생겼어요"라고 알리는 신호예요.
- 어노테이션: `@Retryable`처럼 `@`로 시작해 코드에 붙이는 표시예요.
- 동시성: 여러 일이 같은 시간에 함께 실행되는 것이에요.
- 멱등: 여러 번 해도 한 번 한 것과 결과가 같은 성질이에요. 조회는 멱등이고, 포인트 적립은 아니에요.

## 언제 보게 되나요
- 외부 API를 부르는 서비스 메서드 위에서 `@Retryable`을 볼 수 있어요.
- 설정 클래스에서 `@EnableResilientMethods`를 보면 이 기능을 켠 거예요.

다시 시도해도 괜찮은 일인지 먼저 생각하는 습관이 가장 중요해요. 같은 메일이 두 번 가면 곤란하니까요.

## body-junior

## 핵심
- 예제의 `ConceptExplainService.explain`은 `@Retryable(includes = ResourceAccessException.class, maxRetries = 3, delay = 500, multiplier = 2, maxDelay = 2000, jitter = 100)`이다. 연결이 끊기거나 읽기 시간이 넘을 때 `RestClient`가 던지는 `ResourceAccessException`만 다시 시도하고, 간격은 0.5초에서 시작해 2배씩 늘되 2초를 넘지 않는다. `jitter`는 여러 요청이 같은 순간에 다시 몰리지 않게 간격을 무작위로 조금 흔든다.
- `LlmGateway.call`은 `@ConcurrencyLimit(4)`라서 외부 LLM API를 동시에 넷까지만 부른다. 다섯 번째 호출은 자리가 날 때까지 기다린다.
- 재시도와 동시성 제한을 서로 다른 빈에 둔 이유는, 재시도 한 번 한 번이 프록시를 거쳐 동시성 제한을 다시 통과하게 하려는 것이다.
- 예제의 `explainWithTemplate`은 같은 정책을 `RetryPolicy.builder()`로 만들어 `RetryTemplate`에 넘긴다. `RetryTemplate`은 `invoke(...)`와 `execute(...)` 두 방식으로 부른다. `invoke`는 마지막 원래 예외를 그대로 던지고, `execute`는 검사 예외 `RetryException`으로 감싸 그동안의 예외 목록을 볼 수 있게 한다.

## 순서
1. `@Configuration` 클래스에 `@EnableResilientMethods`를 단다. 이것이 없으면 어노테이션을 처리할 후처리기가 없어 표시만 있고 아무 일도 일어나지 않는다.
2. 대상 호출이 멱등인지 확인한다. 멱등이 아니면 재시도 대신 실패를 돌려주고 사용자가 다시 요청하게 한다.
3. 일시 장애 예외만 `includes`로 고른다. 기본값(모든 예외)을 그대로 두면 다시 해도 소용없는 실패까지 반복한다.
4. `maxRetries`·`delay`·`multiplier`·`maxDelay`로 최대 대기 시간을 계산해 본다. 예제는 흔들림을 빼면 0.5 + 1 + 2 = 3.5초를 기다린 뒤 마지막으로 실패할 수 있다.
5. 몰리면 안 되는 자원을 실제로 부르는 메서드에 `@ConcurrencyLimit`을 단다.

## 주의
- AOP 프록시로 동작하므로 같은 클래스 안에서 `this.explain()`처럼 자기 메서드를 부르면 보통 재시도가 적용되지 않는다. 다른 빈을 거쳐 부른다.
- `@Async`와 함께 쓰면 기본 순서는 비동기가 바깥, 재시도가 안쪽이다. 순서를 바꾸려면 `@EnableResilientMethods(order = ...)`와 `@EnableAsync(order = ...)`의 순서 값을 조정한다.

## body-senior

## 설계 의도
- 후보 아키텍처를 명세할 때 품질 속성(가용성, 성능)마다 그것을 얻는 전술을 고른다. 재시도는 일시 장애에서 회복하는 전술, 동시성 제한은 공유 자원이 과부하로 무너지지 않게 하는 전술, 타임아웃은 응답 없는 대상을 실패로 판정하는 전술로 볼 수 있다. 셋은 따로 정하지 않고 함께 정한다. 예를 들어 타임아웃이 길면 재시도 횟수만큼 총 대기 시간이 곱해진다.
- 정책을 어노테이션 속성으로 선언하면 업무 코드에 반복문·sleep이 섞이지 않고, 정책이 메서드 위 한 줄로 드러나 리뷰하기 쉽다. 여러 속성에 `String` 변형이 있어 설정 파일의 자리표시자로 바꿀 수도 있다.

## 다른 선택지
- `RetryTemplate`: 메서드 전체가 아니라 코드 블록 하나만 다시 시도하거나, 실행 중에 정책을 고르거나, 시도별 예외 목록이 필요할 때 고른다.
- 재시도하지 않고 실패를 저장한 뒤 사용자 요청으로 다시 실행: 멱등하지 않거나 오래 걸리는 작업에 맞다. 즉시성은 잃지만 중복 처리를 막기 쉽다.
- 동시성 제한 대신 스레드 풀 크기 제한: 비동기 작업이면 실행기(예: `SimpleAsyncTaskExecutor`)에서 동시 수를 제한할 수 있다. 동기 호출 경로를 그대로 두고 메서드 단위로 막으려면 `@ConcurrencyLimit`이 맞다.
- 계속 실패하는 대상을 잠시 아예 부르지 않는 서킷 브레이커는 이 문서의 기능에 없다. 필요하면 별도 라이브러리를 검토한다.

## 위험
- 부하 증폭: 호출 경로의 여러 계층이 각각 재시도하면 시도 수가 곱으로 늘어난다. 세 계층이 각각 최대 4번이면 맨 아래 대상은 최대 64번 호출된다. 재시도는 한 계층에서만 하기를 권한다.
- 대기 누적: 재시도 대기와 동시성 제한의 기본 대기(BLOCK)가 겹치면 사용자 요청 스레드가 오래 붙잡혀 쌓인다. 대상 API가 내려가 있는 동안 이것이 서버 전체 응답 지연으로 번질 수 있으므로 HTTP 클라이언트 타임아웃과 최대 대기 시간을 함께 정한다.

## example

```java
import java.time.Duration;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.resilience.annotation.ConcurrencyLimit;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@Configuration
@EnableResilientMethods
class ResilienceConfig {}

@Service
class LlmGateway {
    private final RestClient llmRestClient;

    LlmGateway(RestClient llmRestClient) { this.llmRestClient = llmRestClient; }

    // 외부 LLM API는 동시에 4개까지만 부른다. 넘치면 자리가 날 때까지 기다린다
    @ConcurrencyLimit(4)
    public String call(String prompt) {
        return llmRestClient.post().uri("/v1/explain").body(prompt)
                .retrieve().body(String.class);
    }
}

@Service
class ConceptExplainService {
    private final LlmGateway llmGateway;

    ConceptExplainService(LlmGateway llmGateway) { this.llmGateway = llmGateway; }

    // 연결 끊김·시간 초과만 최대 3번 더 시도: 0.5초 → 1초 → 2초 (상한 2초)
    @Retryable(includes = ResourceAccessException.class, maxRetries = 3,
            delay = 500, multiplier = 2, maxDelay = 2000, jitter = 100)
    public String explain(String code) {
        return llmGateway.call("다음 코드를 설명해 줘:\n" + code);
    }

    // 같은 정책을 코드로: 어노테이션 없이 RetryTemplate으로 감싼다
    public String explainWithTemplate(String code) {
        RetryPolicy policy = RetryPolicy.builder()
                .includes(ResourceAccessException.class)
                .maxRetries(3)
                .delay(Duration.ofMillis(500))
                .multiplier(2)
                .maxDelay(Duration.ofSeconds(2))
                .build();
        return new RetryTemplate(policy).invoke(() -> llmGateway.call(code));
    }
}
```

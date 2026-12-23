---
name: 스레드 풀 (ExecutorService·ThreadPoolExecutor)
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ThreadPoolExecutor.html
prereq: 프로세스와 스레드
---

## summary

스레드 풀은 작업 스레드 여러 개를 두고 들어오는 작업을 나눠 맡기며, 일이 끝난 스레드를 다음 작업에 다시 쓰는 실행기다. `ThreadPoolExecutor`는 코어 크기·최대 크기·대기 큐·거부 정책으로 스레드가 언제 늘고, 작업이 언제 기다리거나 거부될지를 정한다.

## body

## 핵심
- `ExecutorService`에 `submit`으로 작업을 넘기면 `Future`를 돌려받아 결과를 기다리거나 작업을 취소할 수 있다.
- `ThreadPoolExecutor`는 작업이 들어올 때 이 순서로 판단한다. 실행 중인 스레드가 코어 크기보다 적으면 새 스레드를 만든다. 아니면 큐에 넣는다. 큐가 가득 찼고 최대 크기보다 적으면 새 스레드를 만든다. 그것도 안 되면 거부한다.
- 코어 크기를 넘어 만든 스레드는 `keepAliveTime` 동안 일이 없으면 정리된다.
- 다 쓴 풀은 `shutdown()`으로 닫아야 자원이 회수된다.

## 주의
- `Executors.newFixedThreadPool`과 `newSingleThreadExecutor`는 크기 제한이 없는 큐를 쓴다. 처리보다 들어오는 작업이 많으면 큐가 끝없이 길어진다.
- 크기 제한이 없는 큐를 쓰면 스레드는 코어 크기를 넘지 않으므로 최대 크기 설정은 효과가 없다.

## summary-beginner

스레드 풀은 콜센터 상담원 팀과 같아요. 전화(작업)가 올 때마다 새 직원을 뽑지 않고, 미리 있는 상담원이 돌아가며 받아요. 모두 통화 중이면 대기열에서 기다리고, 대기열까지 꽉 차면 정해 둔 방식으로 거절해요.

## summary-junior

`ThreadPoolExecutor`는 코어 크기까지 스레드를 만들고, 그다음엔 큐에 쌓고, 큐가 차면 최대 크기까지 스레드를 늘리고, 그래도 넘치면 거부 정책을 적용한다. 기본 `AbortPolicy`는 `RejectedExecutionException`을 던진다. 끝낼 때는 `shutdown()` 뒤 `awaitTermination()`으로 기다린다.

## summary-senior

풀 크기·큐 종류·거부 정책은 과부하를 어디서 흡수할지 정하는 설계다. 무제한 큐는 지연과 메모리로, 직접 전달 큐는 스레드 수로, 크기 제한 큐는 거부로 과부하를 드러낸다. `CallerRunsPolicy`는 제출하는 쪽을 직접 일하게 해 유입 속도를 늦춘다.

## body-beginner

콜센터를 떠올려 보세요. 전화가 올 때마다 새 상담원을 뽑아 교육시키면 전화 한 통마다 준비가 오래 걸리고, 전화가 몰리면 사람이 끝없이 늘어요. 그래서 상담원 몇 명을 미리 두고, 통화가 끝난 상담원이 다음 전화를 받게 해요. 모두 바쁘면 대기열에서 기다리게 하고, 대기열도 꽉 차면 "나중에 다시 걸어 주세요"처럼 정해 둔 방식으로 처리해요.

스레드 풀이 바로 이 상담원 팀이에요. 작업마다 드는 준비 부담을 줄이고, 스레드 같은 자원을 정해 둔 만큼만 쓰게 관리해 줘요.

## 용어
- **스레드**: 프로그램 안에서 실제로 일을 하는 실행 흐름이에요. 여기서는 상담원이에요.
- **작업**: 스레드에게 맡기는 일 한 건이에요. 자바에서는 `Runnable`이나 `Callable`로 써요.
- **큐(대기열)**: 바로 처리하지 못한 작업이 줄 서는 곳이에요.
- **Future**: 맡긴 작업의 결과를 나중에 받아 갈 수 있는 번호표예요.

## 언제 보게 되나
- `Executors.newFixedThreadPool(4)` 같은 코드를 볼 때
- 비동기 작업에 실행기(executor)를 넘기는 설정을 볼 때

## body-junior

## 작업이 들어올 때의 판단 순서
1. 실행 중인 스레드 수 < `corePoolSize` → 쉬는 스레드가 있어도 새 스레드를 만들어 맡긴다.
2. 그렇지 않으면 `workQueue`에 넣는다.
3. 큐가 가득 찼고 스레드 수 < `maximumPoolSize` → 새 스레드를 만든다.
4. 큐도 가득 차고 최대 크기에도 닿았거나, 풀이 이미 종료 중이면 `RejectedExecutionHandler`가 처리한다.

## 큐 고르기
- `SynchronousQueue`(직접 전달): 작업을 보관하지 않고 바로 스레드에 넘긴다. 쉬는 스레드가 없으면 새로 만든다. 서로 의존하는 작업이 막히는 일을 피하지만 최대 크기를 크게 잡아야 해서 스레드가 끝없이 늘 수 있다.
- 용량을 정하지 않은 `LinkedBlockingQueue`(무제한): 코어 스레드가 모두 바쁘면 큐에서 기다린다.
- `ArrayBlockingQueue`(크기 제한): 자원 고갈을 막지만 큐 크기와 풀 크기를 함께 맞춰야 한다.

## 거부 정책 4가지
- `AbortPolicy`(기본): `RejectedExecutionException`을 던진다.
- `CallerRunsPolicy`: 작업을 제출한 스레드가 직접 실행한다.
- `DiscardPolicy`: 조용히 버린다.
- `DiscardOldestPolicy`: 가장 오래 기다린 작업을 버리고 다시 넣어 본다.

## 끝내기
`shutdown()`은 새 작업을 받지 않고 이미 받은 작업은 끝까지 돌린다. 기다려 주지는 않으므로 `awaitTermination()`으로 기다리고, 시간이 지나도 안 끝나면 `shutdownNow()`로 실행 중인 작업에 인터럽트를 보내고 시작하지 못한 작업 목록을 돌려받는다. `ExecutorService`는 `close()`도 있어 try-with-resources로 닫을 수 있다.

## 왜 팩토리부터
공식 문서는 보통 `Executors`의 팩토리 메서드(`newFixedThreadPool`, `newCachedThreadPool`, `newSingleThreadExecutor`)를 쓰고, 큐·거부 정책처럼 세밀한 조정이 필요할 때 `ThreadPoolExecutor`를 직접 구성하라고 안내한다.

## body-senior

## 과부하를 어디서 흡수할까
- 무제한 큐: 거부는 없지만 유입이 처리보다 빠르면 큐가 계속 자라 지연과 메모리 사용으로 드러난다.
- 직접 전달: 큐 대기 없이 스레드 수로 흡수한다. 최대 크기를 사실상 무제한으로 두면 스레드가 끝없이 늘 수 있다.
- 크기 제한 큐 + 유한한 최대 크기: 자원은 묶이지만 포화되면 거부가 일어나므로 거부 정책이 설계의 일부가 된다. 큰 큐와 작은 풀은 CPU 사용과 문맥 전환 부담을 줄이는 대신 처리량을 낮출 수 있고, 작은 큐는 더 큰 풀을 요구해 스케줄링 부담을 키울 수 있다.

## 거부 정책의 뜻
`CallerRunsPolicy`는 제출 스레드가 작업을 떠안게 해 새 작업 제출 속도를 자연스럽게 늦추는 피드백을 만든다. `DiscardOldestPolicy`는 작업 완료를 기다리는 쪽이 있거나 실패를 기록해야 하는 경우에는 맞지 않아 쓸 일이 드물다.

## 예외가 숨는 곳
`submit()`으로 넘긴 작업에서 난 예외는 `Future` 안에 담기므로 `afterExecute` 훅에도 전달되지 않는다. `get()`으로 결과를 확인하지 않으면 실패를 놓칠 수 있다. 결과가 필요 없는 작업은 작업 안에서 예외를 직접 기록한다.

## 다른 선택지
`Executors.newVirtualThreadPerTaskExecutor()`처럼 작업마다 새 가상 스레드를 시작하는 실행기도 있다. 이 방식에는 풀 크기라는 상한이 없으므로, 풀 크기로 외부 자원 사용을 제한하던 효과가 사라진다는 점을 따로 다뤄야 한다.

## diagram

flowchart TD
T[작업 제출] --> A{코어보다 적은가}
A -->|예| N[새 스레드]
A -->|아니오| Q{큐에 자리가 있나}
Q -->|예| W[큐에서 대기]
Q -->|아니오| M{최대보다 적은가}
M -->|예| N
M -->|아니오| R[거부 정책]

## practice

- 외부 API·DB를 기다리는 비동기 작업에는 이름 붙인 전용 풀을 두고 크기와 큐 길이를 정한다.
- `newFixedThreadPool`을 쓸 때는 큐가 무제한이라는 점을 알고 쓴다. 상한이 필요하면 `ThreadPoolExecutor`를 직접 만든다.
- 애플리케이션이 끝날 때 풀을 `shutdown()`하고 `awaitTermination()`으로 기다린다.
- `submit()`으로 넘긴 작업은 `Future`의 예외를 확인하거나 작업 안에서 예외를 로그로 남긴다.

## interview

- **Q. ThreadPoolExecutor는 언제 스레드를 늘리나요?**
  - 스레드가 코어 크기보다 적으면 새로 만들고, 그다음에는 큐에 넣는다. 큐가 가득 찼을 때만 최대 크기까지 스레드를 더 만든다.
- **Q. newFixedThreadPool을 운영에서 그대로 쓸 때의 위험은?**
  - 큐 크기에 제한이 없어 처리보다 작업이 빨리 들어오면 큐가 끝없이 쌓인다. 지연과 메모리 사용이 함께 늘어난다.
- **Q. shutdown과 shutdownNow는 어떻게 다른가요?**
  - `shutdown`은 새 작업만 막고 받은 작업은 끝까지 돌린다. `shutdownNow`는 실행 중인 작업에 인터럽트를 보내고 시작하지 못한 작업을 돌려준다. 둘 다 끝날 때까지 기다리지 않으므로 `awaitTermination`을 함께 쓴다.

## example

```java
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

class ThreadPoolDemo {
    public static void main(String[] args) throws Exception {
        ThreadPoolExecutor pool = new ThreadPoolExecutor(
                2,                                       // corePoolSize
                4,                                       // maximumPoolSize
                30, TimeUnit.SECONDS,                    // 코어를 넘는 스레드가 놀면 정리되는 시간
                new ArrayBlockingQueue<>(10),            // 크기 제한 큐
                new ThreadPoolExecutor.CallerRunsPolicy()); // 넘치면 제출한 스레드가 직접 실행

        Future<Integer> answer = pool.submit(() -> 6 * 7);
        System.out.println("결과: " + answer.get());    // 42

        for (int i = 0; i < 20; i++) {
            int n = i;
            pool.execute(() -> System.out.println(n + " → " + Thread.currentThread().getName()));
        }

        pool.shutdown();                                 // 새 작업은 받지 않는다
        if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
            pool.shutdownNow();                          // 실행 중인 작업에 인터럽트
        }
        System.out.println("종료됨: " + pool.isTerminated()); // 종료됨: true
    }
}
```

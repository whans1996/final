---
name: 가상 스레드 (Java 21)
category: java
difficulty: SENIOR
reference: https://docs.oracle.com/en/java/javase/21/core/virtual-threads.html
prereq: 프로세스와 스레드
---

## summary

가상 스레드는 Java 21에서 정식 기능이 된 가벼운 스레드로, JVM이 적은 수의 운영체제 스레드 위에 아주 많은 가상 스레드를 번갈아 올려 실행한다. 기다리는 동안 운영체제 스레드를 내려놓으므로, 요청마다 스레드 하나를 쓰는 블로킹 코드를 그대로 두고도 동시 처리량을 늘릴 수 있다.

## body

## 핵심
- 만들기: `Thread.ofVirtual().start(작업)`, `Thread.startVirtualThread(작업)`, 그리고 작업마다 새 가상 스레드를 만드는 `Executors.newVirtualThreadPerTaskExecutor()`.
- 가상 스레드가 `sleep`이나 블로킹 I/O로 기다리면 JVM이 그 스레드를 운영체제 스레드(캐리어)에서 내리고, 빈 캐리어에 다른 가상 스레드를 올린다.
- 효과는 처리량이다. 기다리는 시간이 긴 작업을 동시에 많이 처리할 수 있게 되지만, 작업 하나가 빨라지지는 않는다.
- 가상 스레드도 `java.lang.Thread`라서 기존 동기화, `ThreadLocal`, 디버거를 그대로 쓴다. 다만 예전 방식의 스레드 덤프에는 가상 스레드가 빠지므로 `jcmd <pid> Thread.dump_to_file`로 받는다.

## 주의
- 계산만 오래 하는 CPU 작업은 이득이 없다. 기다림이 많은 I/O 작업에 쓰는 편이 맞다.
- 가상 스레드는 싸게 만드는 것이 전제라 풀에 모아 재사용하지 않는다. 동시 실행 수를 줄여야 하면 `Semaphore`로 제한한다.

## summary-beginner

가상 스레드는 기다리는 동안 자리를 비켜 주는 아주 가벼운 일꾼이에요. 진짜 책상(운영체제 스레드)은 몇 개 없어도, 기다리는 일꾼이 자리를 비켜 주니 아주 많은 일꾼이 번갈아 일할 수 있어요.

## summary-junior

`Executors.newVirtualThreadPerTaskExecutor()`를 try-with-resources로 열고 작업마다 `submit`하면 작업마다 새 가상 스레드가 생긴다. 블로킹 호출 중에는 캐리어에서 내려가 다른 가상 스레드가 그 자리를 쓴다. 외부 API 동시 호출 수는 풀 크기 대신 `Semaphore`로 제한한다.

## summary-senior

가상 스레드는 스레드를 비싼 공유 자원에서 작업마다 쓰고 버리는 값싼 객체로 바꿔, 요청당 스레드 모델을 다시 쓸 만하게 만든다. 대신 풀로 하던 동시성 제한을 명시적으로 옮겨야 하고, 캐리어를 놓지 못하는 고정 구간을 찾아 줄여야 한다.

## body-beginner

은행 창구를 떠올려 보세요. 창구는 3개뿐인데, 손님이 서류를 작성하는 동안에도 창구를 붙잡고 있으면 3명밖에 상대할 수 없어요. 그런데 서류를 쓰는 동안 잠깐 옆 테이블로 비켜 있다가 다 쓰면 다시 창구로 오면, 같은 3개 창구로 훨씬 많은 손님을 처리할 수 있어요.

창구가 운영체제 스레드(캐리어)이고, 손님이 가상 스레드예요. 예제는 Java 파일 50개의 설명을 AI에게 요청해요. 요청 하나는 응답을 기다리는 시간이 대부분이에요(`Thread.sleep(100)`으로 흉내 냈어요). 가상 스레드 50개를 만들면, 기다리는 동안 창구를 비켜 주니까 적은 수의 창구로도 50개 요청을 거의 동시에 보낼 수 있어요.

그런데 AI 서비스가 "한 번에 10개까지만 받아요"라고 한다면요? 예제의 `Semaphore(10)`이 번호표 기계 역할을 해요. 번호표 10장이 다 나가면 다음 손님은 번호표가 돌아올 때까지 기다려요. 그래서 50개를 처리하는 데 약 0.5초가 걸려요.

## 용어
- **스레드**: 프로그램 안에서 코드를 실행하는 흐름이에요.
- **플랫폼 스레드**: 운영체제 스레드 하나를 계속 붙잡고 쓰는 예전 방식의 스레드예요.
- **캐리어**: 가상 스레드를 태워 실제로 실행해 주는 플랫폼 스레드예요.
- **블로킹**: 응답이 올 때까지 멈춰서 기다리는 것이에요.
- **세마포어(`Semaphore`)**: 동시에 들어갈 수 있는 수를 번호표로 제한하는 도구예요.
- **처리량**: 같은 시간에 끝내는 일의 양이에요.

## 언제 보게 되나
- 외부 API나 DB 호출을 많이 동시에 보내는 서버 코드에서 만나요.
- 스레드 풀 크기를 정하던 코드를 `newVirtualThreadPerTaskExecutor()`로 바꾸는 변경에서 볼 수 있어요.

## body-junior

## 예제 흐름
1. `newVirtualThreadPerTaskExecutor()`를 try-with-resources로 연다. 이 executor는 풀을 두지 않고 `submit`마다 새 가상 스레드를 만든다.
2. 파일 50개를 `submit`하면 가상 스레드 50개가 생긴다.
3. 각 작업은 `LLM_SLOTS.acquire()`로 번호표를 받는다. 10장이 다 나갔으면 그 가상 스레드만 멈춰 기다리고, 캐리어는 다른 가상 스레드를 실행한다.
4. `Thread.sleep(100)` 동안 가상 스레드는 캐리어에서 내려간다. 끝나면 다시 올라가 이어서 실행된다.
5. `finally`에서 `release()`로 번호표를 돌려준다. 예외가 나도 돌려주도록 `finally`에 둔다.
6. `r.get()`으로 결과를 기다린다. 블록을 빠져나가면 `close()`가 남은 작업이 끝나기를 기다린다.
7. `Thread.ofVirtual().name("explain-", 0)`은 이름에 0부터 번호를 붙이는 빌더다. `isVirtual()`로 가상 스레드인지 확인한다.

## 쓰는 방법
- 블로킹 API를 피해 비동기 콜백으로 바꿀 필요가 없다. 동기 코드를 그대로 쓰는 것이 가상 스레드의 장점이다.
- 가상 스레드는 항상 데몬 스레드다. 가상 스레드가 남아 있어도 다른 스레드가 모두 끝나면 JVM이 종료될 수 있으므로, 예제처럼 결과를 기다리거나 executor를 닫아 끝을 확인한다.

## 주의
- 가상 스레드 수만큼 `ThreadLocal` 값이 생긴다. 큰 객체를 캐시처럼 담으면 메모리가 빠르게 늘어난다.
- 동시에 도는 작업이 늘면 DB 커넥션 수나 외부 API 한도가 먼저 바닥난다. 자원마다 상한을 따로 둔다.

## body-senior

## 왜 다시 요청당 스레드인가
요청 하나를 스레드 하나로 처리하는 동기 코드는 읽기 쉽고 디버깅하기 쉽지만, 플랫폼 스레드가 비싸 동시 요청 수가 스레드 수에 묶였다. 그래서 처리량을 위해 비동기 콜백이나 리액티브 스타일로 옮겨 가는 대가를 치렀다. 가상 스레드는 스레드 생성과 블로킹 비용을 낮춰, 동기 스타일을 유지하면서 동시 처리량을 얻는 길을 다시 열었다. 코드는 여전히 요청 하나에 스레드 하나를 쓰지만, 기다리는 동안 운영체제 스레드를 돌려받아 다른 요청에 빌려주는 일은 JVM이 맡는다.

## 풀이 하던 일을 옮기기
플랫폼 스레드 시절의 `newFixedThreadPool(n)`에서 n은 "스레드가 비싸니 n개만 만든다"와 "DB나 외부 API에 n개까지만 보낸다"라는 두 뜻을 한 숫자에 묶어 두었다. 가상 스레드로 바꾸면 앞의 이유는 사라지고 뒤의 제한만 남는다. 그 제한은 지키려는 자원 곁으로 옮긴다. 예제는 AI 호출 바로 앞에 `Semaphore`를 두었다. 이렇게 나눠 두면 "AI 호출은 10개, DB는 커넥션 풀 크기만큼"처럼 자원마다 다른 상한이 코드에 그대로 드러난다.

## 고정(pinning)
Java 21에서는 가상 스레드가 `synchronized` 블록이나 메서드 안에서 블로킹하거나 네이티브 메서드를 실행하는 동안 캐리어에서 내려가지 못한다. 이렇게 고정된 동안에는 캐리어 하나가 통째로 묶이므로, 자주 오래 고정되면 처리량 이득이 사라진다. JFR의 `jdk.VirtualThreadPinned` 이벤트로 고정 구간을 찾을 수 있다. JDK 24부터는 `synchronized` 때문에 고정되는 일이 없어졌지만, Java 21을 쓰는 동안은 이 점을 염두에 둔다. 블로킹 호출을 감싸는 잠금이 자주 오래 걸린다면 `ReentrantLock`으로 바꾸는 방법을 검토하기를 권한다.

## 맞지 않는 곳
- CPU 계산이 대부분인 작업은 캐리어 수만큼만 동시에 돈다. 병렬 계산에는 기존 풀이나 병렬 스트림이 맞다.
- 이미 비동기 프레임워크로 작성한 코드는 스레드를 오래 붙잡지 않으므로 이득이 작다. 비동기 코드와 블로킹 코드를 한 요청 안에 섞으면 두 모델의 단점을 함께 떠안기 쉽다.

## example

```java
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;

public class FileExplainBatch {

    static final Semaphore LLM_SLOTS = new Semaphore(10);     // 외부 API 동시 호출 상한

    static String explain(String file) throws InterruptedException {
        LLM_SLOTS.acquire();                                   // 자리가 없으면 이 가상 스레드만 기다린다
        try {
            Thread.sleep(100);                                 // 블로킹 호출 흉내: 이동안 캐리어를 내려놓는다
            return file + " 설명 완료";
        } finally {
            LLM_SLOTS.release();                               // 예외가 나도 번호표를 돌려준다
        }
    }

    public static void main(String[] args) throws Exception {
        List<String> files = new ArrayList<>();
        for (int i = 1; i <= 50; i++) files.add("File" + i + ".java");

        Instant start = Instant.now();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) { // 작업마다 새 가상 스레드
            List<Future<String>> results = new ArrayList<>();
            for (String f : files) {
                results.add(executor.submit(() -> explain(f)));
            }
            for (Future<String> r : results) r.get();          // 동기 코드처럼 기다린다
        }                                                       // close()가 남은 작업을 기다린다
        long ms = Duration.between(start, Instant.now()).toMillis();
        System.out.println("50개 처리: " + ms + "ms");          // 상한 10이라 약 500ms 이상

        Thread t = Thread.ofVirtual().name("explain-", 0).start(() ->
                System.out.println(Thread.currentThread().getName()
                        + " virtual=" + Thread.currentThread().isVirtual())); // explain-0 virtual=true
        t.join();
    }
}
```

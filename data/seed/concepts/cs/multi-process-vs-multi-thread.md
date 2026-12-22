---
name: 멀티 프로세스와 멀티 스레드 비교
category: cs
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/essential/concurrency/procthread.html
prereq: 프로세스와 스레드
---

## summary

같은 일을 여러 갈래로 나눌 때 프로세스 여러 개로 나누면 메모리가 서로 막혀 있어 결과를 IPC로 주고받아야 하고, 스레드 여러 개로 나누면 힙을 함께 써서 결과를 바로 넘기는 대신 공유 데이터를 지켜야 한다.

## body

## 핵심
- 멀티 프로세스: 일꾼마다 자기 주소 공간을 가진다. 결과는 파이프·소켓 같은 IPC 통로로 바이트를 보내 주고받는다.
- 멀티 스레드: 한 프로세스 안의 일꾼들이 힙과 코드를 함께 쓰고, 호출 스택만 각자 가진다. 결과는 같은 객체로 바로 넘긴다.
- 스레드는 만드는 데 드는 자원이 프로세스보다 적다. 운영체제는 스레드도 프로세스처럼 스케줄해서, 코어가 여러 개면 서로 다른 코어에서 동시에 돌린다.

## 주의
- 스레드끼리 공유하는 객체는 동기화하지 않으면 값이 꼬인다 (경쟁 상태와 동기화 카드).
- 프로세스로 나누면 데이터를 글자나 바이트로 바꿔 보내고 다시 읽는 비용이 생긴다.

## summary-beginner

일을 나누는 방법은 두 가지예요. 따로 떨어진 사무실 여러 곳에 맡기면 서로 서류를 우편으로 보내야 하고, 한 사무실의 직원 여러 명에게 맡기면 같은 책상 위 서류를 바로 쓰지만 서로 부딪히지 않게 조심해야 해요.

## summary-junior

스레드는 `ExecutorService`에 작업을 맡기고 `Future.get()`으로 같은 힙의 결과를 받는다. 프로세스는 `ProcessBuilder`로 자식 JVM을 띄우고 표준 출력 파이프로 결과 문자열을 받아 다시 숫자로 바꾼다.

## summary-senior

나누는 단위는 장애와 메모리를 어디까지 격리할지로 고른다. 프로세스는 격리를 얻는 대신 직렬화와 기동 비용을, 스레드는 값싼 공유를 얻는 대신 공유 상태의 정합성 책임을 진다.

## body-beginner

큰 계산을 네 조각으로 나눠 빨리 끝내고 싶다고 해 볼게요.

첫째 방법은 사무실 네 곳에 한 조각씩 보내는 거예요. 사무실마다 책상과 서랍이 따로 있어서 한 곳에서 커피를 쏟아도 다른 곳 서류는 멀쩡해요. 대신 결과를 받으려면 종이에 적어 우편으로 보내야 해요. 이것이 멀티 프로세스예요.

둘째 방법은 한 사무실의 직원 네 명에게 나눠 주는 거예요. 같은 책상을 쓰니 결과를 바로 건넬 수 있고 사무실을 새로 여는 비용도 없어요. 대신 두 사람이 같은 서류에 동시에 쓰면 내용이 엉킬 수 있어요. 이것이 멀티 스레드예요.

## 용어
- **주소 공간**: 프로세스가 쓰는 메모리 범위예요. 다른 프로세스의 주소 공간은 볼 수 없어요.
- **IPC**: 프로세스끼리 데이터를 주고받는 방법이에요. 파이프, 소켓, 공유 메모리 같은 것이 있어요.
- **스레드 풀**: 스레드를 미리 몇 개 만들어 두고 작업을 차례로 맡기는 방식이에요.

## 언제 보게 되나
- 코드에 `Executors.newFixedThreadPool`이 보이면 스레드로 일을 나누는 중이에요.
- `ProcessBuilder`로 `git` 같은 다른 프로그램을 실행하는 코드는 프로세스로 나누는 예예요.

## body-junior

## 예제 흐름
1. 같은 구간 합 계산을 네 조각으로 나눈다.
2. 스레드 방식: `Executors.newFixedThreadPool(4)`에 `submit()`으로 맡기고, 돌려받은 `Future`의 `get()`으로 결과를 더한다. 결과가 같은 힙의 `Long` 객체라 변환이 없다.
3. 프로세스 방식: `ProcessBuilder`로 같은 클래스를 인자 두 개와 함께 새 JVM에서 실행한다. 자식은 결과를 표준 출력에 찍고, 부모는 `getInputStream()`으로 끝까지 읽은 뒤 `waitFor()`로 종료 코드를 확인하고 `Long.parseLong`으로 바꾼다.
4. 자식 네 개를 먼저 모두 `start()`한 뒤 결과를 읽어야 동시에 돈다. 하나씩 띄우고 기다리면 순서대로 실행된다.

## 왜 이렇게 다른가
- 프로세스는 각자 메모리 공간이 따로라 객체를 넘길 수 없다. 그래서 부모와 자식이 약속한 형식(여기서는 숫자 한 줄)으로 바꿔 보내야 한다.
- 스레드는 같은 프로세스의 메모리와 열린 파일을 함께 쓴다. 통신이 빠른 대신, 같은 객체를 고치는 코드는 동기화가 필요하다.

## 주의
- `java 파일이름.java`처럼 소스를 바로 실행하면 클래스 경로에 컴파일된 클래스가 없어 자식 실행이 실패한다. `javac`로 컴파일한 뒤 실행한다.
- 자식의 출력을 읽지 않고 기다리기만 하면 출력 버퍼가 차서 멈출 수 있다. 읽고 나서 `waitFor()`를 부른다.
- 스레드 풀은 쓰고 나면 `shutdown()`을 불러야 JVM이 끝난다.

## body-senior

## 고르는 축
- **격리**: 한 일꾼의 메모리 오염이나 비정상 종료가 다른 일꾼에게 번지면 안 되는가. 그렇다면 프로세스 경계가 맞다. 운영체제는 프로세스마다 주소 공간을 따로 줘서 서로 간섭하지 못하게 한다.
- **공유량**: 일꾼들이 큰 자료구조를 자주 함께 읽는가. 프로세스로 나누면 그 자료를 매번 직렬화하거나 운영체제가 주는 공유 메모리를 따로 설정해야 한다.
- **기동 비용**: 스레드 하나를 만드는 데 드는 자원이 프로세스 하나보다 적다. 스레드도 만드는 비용(오버헤드)은 있다.

## 다른 선택지
- 운영체제는 프로세스 사이에도 주소 공간 일부를 함께 쓰게 하는 공유 메모리를 제공한다. 격리와 공유를 섞는 방법이다.
- 메시지 전달 방식은 운영체제가 통로를 관리해 주므로 공유 상태 없이 데이터를 넘긴다.

## 위험
- 동시에 병렬로 실행되는 스레드는 코어 수까지고, 그보다 많은 스레드는 차례를 기다린다. 코어 c개로 c배 빨라지는 경우는 자원 경쟁 때문에 드물다.
- 스레드 방식에서 한 작업이 공유 객체를 잘못 고치면 같은 프로세스의 모든 작업이 그 값을 본다. 공유 객체 수를 줄이고 결과는 작업별로 따로 모아 마지막에 합치기를 권한다.

## diagram
flowchart LR
subgraph 멀티 프로세스
P1[프로세스 1 메모리] -->|파이프로 바이트| PR[부모 프로세스]
P2[프로세스 2 메모리] -->|파이프로 바이트| PR
end
subgraph 멀티 스레드
T1[스레드 1 스택] --> H[(같은 힙)]
T2[스레드 2 스택] --> H
end

## practice
- 같은 데이터를 함께 보는 계산은 스레드 풀로 나누고, 결과는 작업마다 따로 받아 마지막에 합친다.
- `git` 같은 외부 프로그램은 `ProcessBuilder`로 별도 프로세스로 실행한다.
- 자식 프로세스와 주고받는 형식(한 줄에 숫자 하나, JSON 등)을 먼저 정한다.
- 스레드 수는 코어 수를 보고 정하고, 무작정 늘리지 않는다.

## interview
- **Q. 멀티 프로세스와 멀티 스레드의 가장 큰 차이는?**
  - 메모리 공유 여부다. 프로세스는 주소 공간이 따로라 IPC로 통신하고, 스레드는 힙을 함께 써서 바로 넘기는 대신 동기화가 필요하다.
- **Q. 프로세스 하나가 죽으면 다른 프로세스는 어떻게 되나요? 스레드라면?**
  - 프로세스는 메모리가 격리돼 있어 다른 프로세스의 메모리에는 영향이 없다. 스레드는 같은 메모리를 쓰므로 잘못된 쓰기가 같은 프로세스 전체에 퍼질 수 있다.
- **Q. 스레드를 코어 수보다 훨씬 많이 만들면 빨라지나요?**
  - 동시에 병렬로 실행되는 수는 코어 수가 상한이라, 나머지 스레드는 차례를 기다린다. 코어 c개로 c배 빨라지는 이상적인 속도 향상은 실제로 드물다.

## example

```java
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

// javac SplitWork.java 로 컴파일한 뒤 java SplitWork 로 실행한다
public class SplitWork {

    static long sum(long from, long to) {                 // [from, to) 구간의 합
        long s = 0;
        for (long n = from; n < to; n++) s += n;
        return s;
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 2) {                           // 자식 프로세스로 실행될 때: 결과를 표준 출력으로 보낸다
            System.out.println(sum(Long.parseLong(args[0]), Long.parseLong(args[1])));
            return;
        }
        int parts = 4;
        long step = 10_000_000L;

        // ① 멀티 스레드: 결과가 같은 힙의 객체라 Future로 바로 받는다
        ExecutorService pool = Executors.newFixedThreadPool(parts);
        List<Future<Long>> futures = new ArrayList<>();
        for (int p = 0; p < parts; p++) {
            long from = p * step;
            futures.add(pool.submit(() -> sum(from, from + step)));
        }
        long byThreads = 0;
        for (Future<Long> f : futures) byThreads += f.get();
        pool.shutdown();

        // ② 멀티 프로세스: JVM을 따로 띄우고, 결과는 글자로 바꿔 파이프로 받는다
        String java = ProcessHandle.current().info().command().orElse("java");
        String cp = System.getProperty("java.class.path");
        List<Process> children = new ArrayList<>();
        for (int p = 0; p < parts; p++) {                 // 먼저 모두 띄워야 동시에 돈다
            long from = p * step;
            children.add(new ProcessBuilder(java, "-cp", cp, "SplitWork",
                    String.valueOf(from), String.valueOf(from + step)).redirectErrorStream(true).start());
        }
        long byProcesses = 0;
        for (Process child : children) {
            String out = new String(child.getInputStream().readAllBytes()).trim(); // 다 읽은 뒤 기다린다
            if (child.waitFor() != 0) throw new IllegalStateException("자식 실패: " + out);
            byProcesses += Long.parseLong(out);
        }
        System.out.println("스레드 " + byThreads + " / 프로세스 " + byProcesses);
    }
}
```

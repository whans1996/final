---
name: 프로세스와 스레드
category: cs
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/essential/concurrency/procthread.html
---

## summary

프로세스는 자기만의 메모리 공간을 가진 독립된 실행 환경이고, 스레드는 프로세스 안에서 돌아가는 실행 흐름이다. 같은 프로세스의 스레드는 메모리와 열린 파일을 함께 쓰므로 통신은 효율적이지만 잘못 다루면 문제가 생긴다.

## body

## 핵심
- 동시성 프로그래밍의 기본 실행 단위는 프로세스와 스레드 두 가지이고, 자바의 동시성 코드는 주로 스레드를 다룬다.
- 프로세스는 실행에 필요한 기본 자원을 대체로 따로 가지며, 특히 메모리 공간이 프로세스마다 따로다.
- 스레드는 프로세스 안에 있고 프로세스마다 최소 하나 있다. 같은 프로세스의 스레드는 메모리와 열린 파일 같은 자원을 공유한다.
- 새 스레드를 만드는 데는 새 프로세스를 만들 때보다 자원이 적게 든다. 그래서 스레드를 경량 프로세스라고도 부른다.
- 코어가 하나뿐이어도 운영체제가 처리 시간을 나눠 주는 time slicing 덕분에 여러 프로세스와 스레드가 번갈아 실행된다.

## 주의
- 여러 스레드가 같은 객체를 함께 고치면 결과가 꼬일 수 있다. 공유 데이터는 동기화로 보호하거나 공유하지 않게 설계하는 편이 좋다 (cs/race-condition 카드).
- 프로세스끼리는 메모리를 공유하지 않으므로, 데이터를 주고받을 때는 파이프나 소켓 같은 IPC를 쓴다.
- 사용자에게 하나로 보이는 애플리케이션도 실제로는 서로 협력하는 프로세스 여러 개일 수 있다.

## summary-beginner

프로세스는 각자 부엌을 따로 가진 식당 한 곳이고, 스레드는 그 부엌에서 함께 일하는 요리사들이에요. 요리사들은 같은 냉장고와 도구를 같이 써서 손발이 잘 맞지만, 같은 재료를 동시에 집으면 일이 꼬일 수 있어요.

## summary-junior

자바 애플리케이션은 대부분의 JVM에서 프로세스 하나로 실행되고 `main` 스레드에서 시작한다. 그 안에서 만든 스레드들은 같은 메모리의 객체를 함께 보며, 별도 프로세스가 필요하면 `ProcessBuilder`로 띄운다.

## summary-senior

스레드는 메모리를 공유해 생성 비용과 통신 비용을 줄이는 대신, 그 공유가 동시성 문제의 원인이 된다. 프로세스는 메모리를 나눠 서로 격리되지만 통신은 파이프·소켓 같은 IPC를 거쳐야 한다.

## body-beginner

식당을 떠올려 보세요. 식당마다 부엌, 냉장고, 조리 도구가 따로 있어요. 옆 식당의 냉장고는 열어 볼 수 없죠. 이 식당 하나가 프로세스예요. 컴퓨터에서 프로그램을 실행하면 이런 독립된 공간이 하나 생기고, 그 공간의 메모리는 다른 프로세스가 마음대로 볼 수 없어요.

한 식당 안에는 요리사가 여러 명 있을 수 있어요. 이 요리사들이 스레드예요. 요리사들은 같은 냉장고와 도구를 함께 쓰기 때문에 재료를 건네기가 쉬워요. 하지만 두 사람이 같은 그릇에 동시에 손을 대면 요리가 엉망이 될 수 있어요. 요리사를 한 명 더 뽑는 것이 식당을 하나 더 여는 것보다 훨씬 쉬운 것처럼, 스레드를 만드는 것이 프로세스를 만드는 것보다 가벼워요.

## 용어
- **프로세스**: 자기 메모리 공간을 가진, 실행 중인 프로그램 단위예요.
- **스레드**: 프로세스 안에서 일을 처리하는 실행 흐름이에요.
- **메모리**: 프로그램이 값을 기억해 두는 공간이에요.
- **동시성**: 여러 일이 함께 진행되는 것처럼 실행되는 성질이에요.
- **코어**: 실제로 명령을 실행하는 CPU 안의 처리 장치예요.

서버가 여러 요청을 동시에 처리하는 원리, "스레드에 안전하지 않다"는 경고 문구를 이해할 때 이 개념이 필요해요.

## body-junior

## 핵심
- 대부분의 JVM 구현은 프로세스 하나로 실행된다. 프로그래머 입장에서는 `main` 스레드 하나로 시작하고, 이 스레드가 다른 스레드를 만든다. 실제로는 메모리 관리나 시그널 처리 같은 일을 하는 시스템 스레드도 함께 돈다.
- 다른 프로세스가 필요하면 `ProcessBuilder`로 만든다. 새 프로세스는 자기 메모리 공간을 가지므로 자바 객체를 그대로 넘길 수 없고, 입출력 스트림 같은 IPC로 주고받는다.

## 순서
예제는 다음 순서로 실행된다.
1. 프로그램이 `main` 스레드에서 시작한다.
2. `main`이 `new Thread(...)`로 작업 스레드를 만들고 `start()`로 실행한다.
3. 두 스레드가 같은 리스트 객체를 `synchronized` 블록 안에서 쓰고 읽는다.
4. `main`은 `join()`으로 작업 스레드가 끝나기를 기다린 뒤 결과를 읽는다.
5. `ProcessBuilder.start()`로 자식 프로세스를 띄우고, 출력은 스트림으로 읽고 `waitFor()`로 종료를 기다린다.

## 왜 이 순서인가
스레드는 같은 메모리를 보므로 `main`이 만든 객체를 작업 스레드에 그대로 넘길 수 있다. 반면 스레드들은 time slicing으로 번갈아 돌거나 여러 코어에서 함께 돌아 언제 끝날지 알 수 없으므로, 결과를 읽기 전에 기다려야 한다.

## 주의
- 동기화 없이 두 스레드가 같은 값을 고치면 예제의 카운터처럼 합계가 기대보다 작게 나올 수 있다.
- 이 튜토리얼은 JDK 8 기준이라 이후 릴리스의 개선을 반영하지 않는다. 최신 API는 java/virtual-thread 카드처럼 따로 확인하는 편이 좋다.

## body-senior

프로세스와 스레드는 둘 다 실행 환경을 주지만 무엇을 나누느냐가 다르다. 프로세스는 메모리 공간을 포함한 기본 자원을 따로 가져 격리가 기본이고, 스레드는 프로세스의 메모리와 열린 파일을 공유해 생성과 통신을 가볍게 만든다. 튜토리얼도 이 공유를 효율적이지만 문제를 일으킬 수 있는 통신 방식이라고 적는다.

## 고르는 기준
- **한 프로세스 안의 여러 스레드**: 데이터를 자주 주고받고 같은 객체를 함께 봐야 할 때 고른다. 대가로 공유 데이터를 직접 보호해야 한다.
- **여러 프로세스**: 메모리를 격리해야 하거나 다른 프로그램을 실행해야 할 때 `ProcessBuilder`로 프로세스를 나눈다. 대가로 통신은 파이프·소켓 같은 IPC를 거친다. IPC는 같은 시스템뿐 아니라 다른 시스템의 프로세스 사이에도 쓰인다.

## 위험
- 코어가 하나여도 time slicing으로 스레드가 번갈아 실행되므로 동시성 문제는 생길 수 있다. 코어 수와 상관없이 공유 데이터를 보호하는 편이 좋다.
- 멀티프로세서·멀티코어는 동시 실행 능력을 크게 늘린다. 코어가 적은 환경에서 문제가 보이지 않았다고 안전하다고 보지 말고, 공유 지점을 코드에서 먼저 찾는 편이 좋다.

## example

```java
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ProcessThreadDemo {

    public static void main(String[] args) throws InterruptedException, IOException {
        // 프로그램은 main 스레드 하나로 시작한다
        System.out.println("시작 스레드: " + Thread.currentThread().getName()); // main

        // 같은 프로세스의 스레드는 같은 메모리(이 리스트 객체)를 함께 본다
        List<String> shared = new ArrayList<>();
        Thread worker = new Thread(() -> {
            synchronized (shared) {
                shared.add("worker가 넣은 값");
            }
        }, "worker");
        worker.start();
        worker.join(); // worker가 끝날 때까지 기다린 뒤 결과를 읽는다
        synchronized (shared) {
            System.out.println("main이 읽은 값: " + shared); // [worker가 넣은 값]
        }

        // 동기화 없이 두 스레드가 같은 값을 고치면 합계가 기대보다 작게 나올 수 있다
        int[] count = {0};
        Runnable add = () -> {
            for (int i = 0; i < 100_000; i++) {
                count[0]++;
            }
        };
        Thread a = new Thread(add);
        Thread b = new Thread(add);
        a.start();
        b.start();
        a.join();
        b.join();
        System.out.println("동기화 없이 센 값: " + count[0]); // 200000보다 작을 수 있다

        // 자식 프로세스는 자기 메모리 공간을 가진다: shared를 볼 수 없고 스트림(IPC)으로만 주고받는다
        ProcessBuilder pb = new ProcessBuilder("java", "-version");
        pb.redirectErrorStream(true);
        Process child = pb.start();
        String output = new String(child.getInputStream().readAllBytes());
        int exitCode = child.waitFor();
        System.out.println("자식 프로세스 종료 코드: " + exitCode);
        System.out.println(output);
    }
}
```

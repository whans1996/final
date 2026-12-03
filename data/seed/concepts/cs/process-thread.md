---
name: 프로세스와 스레드
category: cs
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/essential/concurrency/procthread.html
---

## summary

프로세스는 자기 메모리 공간을 가진 실행 단위이고, 스레드는 프로세스 안의 실행 흐름으로 같은 프로세스의 다른 스레드와 메모리를 공유한다. 그래서 두 스레드가 같은 필드를 고치는 코드에는 동기화가 필요할 수 있다.

## body

## 핵심
- `@Async`처럼 작업을 다른 스레드에 맡기는 코드에서는 여러 스레드가 한 프로세스 안에서 함께 돈다.
- 자바 애플리케이션은 보통 JVM 프로세스 하나에서 여러 스레드로 실행된다.
- 같은 프로세스의 스레드는 메모리를 공유하므로 한 스레드가 만든 객체를 다른 스레드가 그대로 쓸 수 있다.
- 프로세스는 자기 메모리 공간을 가지므로 다른 프로세스의 객체를 직접 볼 수 없다.

## 주의
- 두 스레드가 같은 필드나 객체를 동기화 없이 고치면 결과가 기대와 다를 수 있다. 공유 데이터는 `synchronized` 같은 동기화로 보호하거나 공유하지 않게 설계하는 편이 좋다 (cs/race-condition 카드).
- `ProcessBuilder`로 띄운 별도 프로세스와는 객체를 그대로 주고받을 수 없으니, 예제처럼 입출력 스트림으로 데이터를 받는다.

## summary-beginner

프로세스는 문이 닫힌 작업실 하나이고, 스레드는 그 작업실에서 같은 책상을 함께 쓰는 사람들이에요. 같은 책상을 쓰니 서류를 건네기 쉽지만, 같은 서류를 동시에 고치면 내용이 꼬일 수 있어요.

## summary-junior

자바 프로그램은 `main` 스레드에서 시작하고, `new Thread(...).start()`로 만든 스레드는 같은 객체를 함께 본다. 공유 객체는 `synchronized`로 보호하고 `join()`으로 끝나기를 기다리며, 메모리가 따로인 자식 프로세스는 `ProcessBuilder`로 띄운다.

## summary-senior

스레드로 나누면 메모리를 공유해 객체를 바로 넘길 수 있지만 공유 데이터를 직접 보호해야 하고, 프로세스로 나누면 메모리가 격리되는 대신 데이터를 스트림 같은 별도 통로로 주고받아야 한다.

## body-beginner

프로세스는 문이 닫힌 작업실 하나와 같아요. 작업실마다 책상과 서랍(메모리)이 따로 있어서 옆 작업실 서랍은 열어 볼 수 없어요. 스레드는 한 작업실 안에서 일하는 사람들이에요. 같은 책상과 서랍을 함께 쓰니 서류를 건네기는 쉽지만, 두 사람이 같은 서류의 같은 칸을 동시에 고치면 한 사람이 쓴 내용이 사라질 수 있어요. 그래서 함께 쓰는 서류는 한 번에 한 사람만 만지도록 순서를 정하는데, 이것을 동기화라고 해요.

## 용어
- **프로세스**: 자기 메모리 공간을 가진, 실행 중인 프로그램 단위예요.
- **스레드**: 프로세스 안에서 코드를 실행하는 흐름이에요. 같은 프로세스의 스레드끼리는 메모리를 함께 써요.
- **메모리**: 프로그램이 값과 객체를 기억해 두는 공간이에요.
- **동기화**: 여러 스레드가 같은 데이터를 한 번에 하나씩만 고치도록 순서를 맞추는 일이에요.
- **스레드에 안전하다(thread-safe)**: 여러 스레드가 동시에 써도 결과가 꼬이지 않는다는 뜻이에요. "안전하지 않다"면 동기화 없이 함께 쓰면 안 돼요.
- **`@Async`**: 스프링에서 메서드를 다른 스레드가 실행하도록 맡기는 표시예요.
- **JVM**: 자바 프로그램을 실행하는 프로그램이에요. 자바 앱은 보통 JVM 프로세스 하나 안에서 여러 스레드로 돌아요.

## 언제 보나요
AI가 만든 코드에서 `@Async`, `new Thread(...)`, `synchronized`가 보이거나 "스레드에 안전하지 않다"는 경고 문구를 읽을 때 이 개념이 필요해요.

## body-junior

## 핵심
- 자바 애플리케이션은 보통 JVM 프로세스 하나에서 `main` 스레드로 시작하고, 필요한 스레드를 더 만든다. `@Async`처럼 작업을 다른 스레드에 맡기는 코드도 같은 프로세스 안에서 돈다.
- 같은 프로세스의 스레드는 같은 메모리의 객체를 함께 보고, `ProcessBuilder`로 띄운 자식 프로세스는 자기 메모리 공간을 가져 부모의 객체를 볼 수 없다.

## 순서
예제는 다음 순서로 실행된다.
1. 프로그램이 `main` 스레드에서 시작한다.
2. `main`이 `new Thread(...)`로 작업 스레드를 만들고 `start()`로 실행한다.
3. 두 스레드가 같은 리스트 `shared`를 `synchronized (shared)` 블록 안에서 쓰고 읽는다.
4. `main`은 `join()`으로 작업 스레드가 끝나기를 기다린 뒤 결과를 읽는다.
5. `ProcessBuilder.start()`로 자식 프로세스를 띄우고, 출력은 `getInputStream()`으로 읽고 `waitFor()`로 종료를 기다린다.

## 왜 이 순서인가
스레드는 같은 메모리를 보므로 `main`이 만든 리스트를 작업 스레드에 그대로 넘길 수 있다. 작업 스레드가 언제 끝날지 `main`은 알 수 없으므로 `join()`으로 기다린 뒤에 읽는다. 자식 프로세스는 `shared`를 볼 수 없어서 결과를 스트림으로 받는다.

## 주의
- 예제의 `count[0]++`처럼 두 스레드가 같은 값을 동기화 없이 고치면 합계가 기대보다 작게 나올 수 있다.
- 여러 스레드가 함께 쓰는 객체의 필드에 요청마다 다른 값을 저장하면 다른 스레드의 값과 섞일 수 있다. 요청별 값은 지역 변수나 매개변수로 다루기를 권한다 (지역 변수는 스레드마다 따로 있다).

## body-senior

프로세스와 스레드를 가르는 기준은 메모리를 나누느냐다. 스레드는 메모리를 공유해 객체를 복사 없이 넘길 수 있게 한 대신, 어떤 데이터를 누가 언제 고치는지를 프로그래머가 직접 관리하게 만든다. 프로세스는 메모리를 격리해 한쪽의 잘못된 쓰기가 다른 쪽 객체를 망가뜨리지 않게 하지만, 데이터는 스트림 같은 통로로 주고받아야 한다.

## 고르는 기준
- **한 프로세스 안의 여러 스레드**: 같은 객체를 자주 함께 봐야 할 때 고르는 편이 좋다. 공유하는 상태를 줄이고, 남은 공유 데이터는 동기화로 보호하는 편이 좋다.
- **별도 프로세스**: 다른 프로그램을 실행하거나 메모리를 격리하고 싶을 때 `ProcessBuilder`로 띄우는 편이 좋다. 객체 대신 바이트를 주고받는다는 점을 설계에 넣어 두는 편이 좋다.

## 위험
- 동기화가 빠진 공유 필드는 예제의 카운터처럼 실행할 때마다 결과가 달라질 수 있어, 한 번 통과한 테스트로 안전하다고 보기 어렵다. 공유 지점을 코드에서 먼저 찾는 편이 좋다.
- `@Async`로 넘긴 작업이 호출한 쪽과 같은 객체를 고치면 같은 문제가 생기니, 넘기는 데이터를 공유하지 않는 값으로 만드는 편이 좋다.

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

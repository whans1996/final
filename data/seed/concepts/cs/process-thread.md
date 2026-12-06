---
name: 프로세스와 스레드
category: cs
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/essential/concurrency/procthread.html
---

## summary

프로세스는 운영체제가 메모리 공간을 따로 내준 실행 중인 프로그램이고, 스레드는 그 프로세스 안에서 코드를 실행하는 흐름이다. 한 프로세스의 스레드들은 힙의 객체를 함께 보고, 다른 프로세스와는 스트림 같은 통로로만 데이터를 주고받는다.

## body

## 핵심
- JVM 하나가 프로세스 하나다. 자바 프로그램은 `main` 스레드에서 시작하고, 필요하면 같은 프로세스 안에 스레드를 더 만든다.
- 같은 프로세스의 스레드는 힙에 있는 객체를 함께 쓴다. 지역 변수와 매개변수는 스레드마다 따로 가진 스택에 있어 서로 섞이지 않는다.
- 다른 프로세스의 객체는 볼 수 없다. `ProcessBuilder`로 띄운 자식 프로세스와는 입출력 스트림, 파일, 네트워크 같은 통로로 바이트를 주고받는다.

## 주의
- 여러 스레드가 같은 객체를 고치면 결과가 꼬일 수 있다. 공유 객체는 동기화된 컬렉션이나 `synchronized`로 보호하거나, 아예 공유하지 않는 구조를 고르는 편이 좋다 (cs/race-condition 카드).
- 새 스레드는 `start()`로 시작한다. `run()`을 직접 부르면 새 흐름이 생기지 않고 부른 스레드에서 그대로 실행된다.

## summary-beginner

프로세스는 따로 떨어진 주방 하나이고, 스레드는 그 주방에서 같은 냉장고를 함께 쓰는 요리사들이에요. 같은 주방 요리사끼리는 재료를 바로 건넬 수 있지만, 옆 주방 냉장고는 열 수 없어서 배달로 주고받아야 해요.

## summary-junior

`new Thread(작업, 이름).start()`로 같은 프로세스 안에 실행 흐름을 더하고 `join()`으로 끝나기를 기다린다. 스레드들은 힙 객체를 공유하고 지역 변수는 각자 가지며, `ProcessBuilder`로 띄운 자식 프로세스와는 스트림으로만 데이터를 주고받는다.

## summary-senior

스레드로 나누면 객체를 복사 없이 함께 쓰는 대신 공유 상태를 지키는 책임을 지고, 프로세스로 나누면 한쪽 장애와 메모리 오염이 번지지 않는 대신 데이터를 직렬화해 건네야 한다. 무엇을 공유할지가 둘을 고르는 기준이다.

## body-beginner

식당 건물에 주방이 두 개 있다고 생각해 보세요. 주방마다 냉장고와 조리대가 따로 있어서, 1번 주방 요리사는 2번 주방 냉장고를 열 수 없어요. 이 주방 하나하나가 프로세스예요. 한 주방 안에서 일하는 요리사들은 스레드예요. 같은 냉장고를 쓰니 재료를 바로 꺼내 건넬 수 있어요.

다만 두 요리사가 같은 냄비에 동시에 소금을 넣으면 너무 짜질 수 있어요. 그래서 함께 쓰는 재료는 한 번에 한 사람만 만지도록 순서를 정해요. 예제에서는 `log` 목록이 함께 쓰는 냄비이고, 그래서 동기화된 목록으로 만들었어요. 반대로 각 요리사가 손에 든 메모(`done` 같은 지역 변수)는 자기만 봐요.

옆 주방에 무언가를 부탁하려면 주문서를 보내고 결과를 받아야 해요. 예제에서 자식 프로세스의 결과를 출력 스트림으로 읽는 부분이 이것이에요.

## 용어
- **프로세스**: 실행 중인 프로그램 하나예요. 자기만의 메모리 공간을 가져요.
- **스레드**: 프로세스 안에서 코드를 실행하는 흐름이에요. 한 프로세스에 여러 개 있을 수 있어요.
- **pid**: 운영체제가 프로세스마다 붙이는 번호예요. 예제의 두 스레드는 같은 pid를 출력해요.
- **힙과 스택**: 힙은 객체가 놓이는 공용 공간이고, 스택은 스레드마다 따로 있는 지역 변수 공간이에요.
- **동기화**: 함께 쓰는 데이터를 한 번에 한 스레드만 고치도록 차례를 정하는 일이에요.
- **JVM**: 자바 프로그램을 실행하는 프로그램이에요. 자바 프로그램 하나는 보통 JVM 프로세스 하나로 돌아요.

## 언제 보게 되나
- 분석 작업을 다른 스레드에 맡기는 코드나 `new Thread(...)`, `ExecutorService`가 보이면 이 개념이 바탕이 돼요.
- 자바 코드가 `ProcessBuilder`로 `git` 같은 외부 프로그램을 실행하는 부분을 읽을 때도 필요해요.

## body-junior

## 예제 흐름
1. `ProcessHandle.current().pid()`로 지금 JVM 프로세스의 번호를 읽는다.
2. `explain` 작업을 두 스레드(`explain-1`, `explain-2`)에 맡기고 `start()`로 실행한다. 두 스레드는 같은 `log` 객체에 결과를 넣는다.
3. `join()`으로 두 스레드가 끝나기를 기다린 뒤 `log`를 출력한다. 두 줄 모두 같은 pid가 찍히고, 각자 센 `done`은 2로 서로 영향을 주지 않는다.
4. `ProcessBuilder`로 자식 JVM을 띄우면 다른 pid를 받는다. 자식은 `log`를 볼 수 없으므로 결과는 `getInputStream()`으로 읽고 `waitFor()`로 종료 코드를 받는다.

## 왜 이렇게 나누는가
- `log`는 힙에 있는 객체 하나를 두 스레드가 함께 고치므로 `Collections.synchronizedList`로 감쌌다. 그냥 `ArrayList`였다면 항목이 빠지거나 예외가 날 수 있다.
- `done`은 람다 안의 지역 변수라 스레드마다 스택에 따로 생긴다. 공유하지 않는 값에는 동기화가 필요 없다.
- `join()` 없이 바로 `log`를 읽으면 스레드가 아직 일하는 중일 수 있다.

## 주의
- 싱글턴 객체의 필드에 요청마다 다른 값을 담으면 여러 스레드의 값이 섞인다. 요청별 값은 지역 변수나 매개변수로 넘기기를 권한다.
- 자식 프로세스의 출력을 읽지 않고 `waitFor()`만 기다리면, 출력 버퍼가 차서 자식이 멈출 수 있다. 출력을 끝까지 읽은 뒤 `waitFor()`를 부르고, 표준 에러는 `redirectErrorStream(true)`로 같은 스트림에 모아 함께 읽는 편이 좋다. 모으기만 하고 읽지 않으면 여전히 멈출 수 있다.
- 데몬이 아닌 스레드가 하나라도 남아 있으면 `main`이 끝나도 JVM은 종료되지 않는다.

## body-senior

## 공유냐 격리냐
스레드와 프로세스의 차이는 결국 메모리를 공유하느냐다. 스레드는 만들고 전환하는 비용이 프로세스보다 작고 객체를 그대로 넘길 수 있어, 한 요청 안에서 일을 나누거나 같은 캐시를 함께 보는 작업에 맞다. 대가는 공유 상태다. 어느 객체를 누가 언제 고치는지를 코드로 지켜야 하고, 한 스레드의 잘못된 쓰기가 같은 프로세스의 모든 스레드에 퍼진다.

프로세스는 그 반대다. 자식 프로세스가 메모리를 망가뜨리거나 비정상 종료해도 부모의 힙은 안전하다. 대신 데이터를 바이트로 바꿔 보내고 받아야 하며, 띄우는 비용도 크다.

## 고르는 기준
- 같은 객체를 자주 함께 봐야 하고 한 배포 단위로 움직이는 일은 스레드로 나누는 편이 좋다. 공유하는 객체 수를 줄이고, 남은 것은 불변 객체나 동시성 컬렉션으로 두기를 권한다.
- 신뢰하기 어려운 입력을 처리하거나 외부 프로그램(`git`, 빌드 도구)을 실행하는 일은 별도 프로세스로 분리하는 편이 안전하다. 이때 시간 제한과 출력 크기 상한을 함께 정해 두기를 권한다.

## 위험
- 스레드 경쟁 버그는 실행할 때마다 나타나지 않을 수 있어, 테스트 한 번의 통과로 안전을 판단하기 어렵다. 공유 지점을 코드 리뷰에서 먼저 찾는 편이 좋다.
- 자식 프로세스 명령을 사용자 입력으로 조립하면 의도하지 않은 명령이 실행될 수 있다. `ProcessBuilder`에 인자를 목록으로 나눠 넘기고 셸을 거치지 않게 두기를 권한다.

## example

```java
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AnalysisWorkers {

    public static void main(String[] args) throws Exception {
        long pid = ProcessHandle.current().pid();               // 이 JVM 프로세스의 번호
        List<String> log = Collections.synchronizedList(new ArrayList<>()); // 두 스레드가 함께 보는 힙 객체

        Runnable explain = () -> {
            int done = 0;                                        // 지역 변수: 스레드마다 따로
            for (String file : List.of("Member.java", "Quiz.java")) {
                done += file.isEmpty() ? 0 : 1;
            }
            log.add(Thread.currentThread().getName() + " pid=" + pid + " 처리=" + done);
        };

        Thread first = new Thread(explain, "explain-1");
        Thread second = new Thread(explain, "explain-2");
        first.start();                                           // run()이 아니라 start()로 새 흐름을 연다
        second.start();
        first.join();                                            // 끝날 때까지 기다린 뒤 읽는다
        second.join();
        log.forEach(System.out::println);                        // 두 줄 모두 같은 pid, 처리=2

        // 자식 프로세스: 다른 pid, 메모리를 공유하지 않으므로 출력 스트림으로만 결과를 받는다
        String javaCmd = ProcessHandle.current().info().command().orElse("java");
        Process child = new ProcessBuilder(javaCmd, "--version")
                .redirectErrorStream(true)
                .start();
        String text = new String(child.getInputStream().readAllBytes());
        int exit = child.waitFor();
        System.out.println("자식 pid=" + child.pid() + ", 종료 코드=" + exit);
        System.out.println(text.lines().findFirst().orElse(""));
    }
}
```

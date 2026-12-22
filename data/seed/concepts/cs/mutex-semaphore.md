---
name: 뮤텍스와 세마포어 (임계 구역)
category: cs
difficulty: JUNIOR
reference: https://diveintosystems.org/book/C14-SharedMemory/semaphores.html
prereq: 경쟁 상태와 동기화
---

## summary

뮤텍스는 임계 구역에 한 번에 한 스레드만 들어가게 하는 잠금이고, 세마포어는 남은 자원 개수를 세어 그 수만큼만 동시에 들어가게 하는 카운터다. 뮤텍스는 잠근 스레드가 풀고, 세마포어는 어느 스레드든 반납할 수 있다.

## body

## 핵심
- 임계 구역: 공유 데이터를 고치는 코드처럼 한 번에 한 스레드만 실행해야 하는 부분이다.
- 뮤텍스: 처음에는 풀린 상태다. 들어가기 전에 잠그고 나올 때 푼다. 이미 잠긴 뮤텍스를 잠그려는 스레드는 풀릴 때까지 막혀(block) CPU를 받지 못한다.
- 세마포어: 0부터 최대 자원 수까지의 값을 가진다. 기다리기(wait) 연산은 값을 1 줄이고, 값이 0이면 자원이 생길 때까지 막힌다. 반납(post) 연산은 값을 1 늘리고 기다리던 스레드가 그 자원을 가져간다.
- 세마포어는 잠긴 상태(값 0)로 시작할 수도 있고, 어느 스레드든 반납할 수 있다. 뮤텍스는 잠근 스레드가 풀어야 한다.

## 주의
- 잠금은 비싸다. 반복문 한 바퀴마다 잠갔다 풀면 스레드를 늘려도 더 느려질 수 있다. 중간 계산은 지역 변수에 하고 공유 데이터에 합칠 때만 잠근다.
- 잠금을 둘 이상 함께 잡으면 교착 상태가 생길 수 있다 (교착 상태 카드).

## summary-beginner

뮤텍스는 화장실 열쇠 하나예요. 열쇠를 가진 사람만 들어가고 나올 때 돌려줘요. 세마포어는 주차장 입구의 "남은 자리 3" 전광판이에요. 자리가 0이 되면 다음 차는 누군가 나갈 때까지 기다려요.

## summary-junior

자바에서 뮤텍스는 `ReentrantLock`의 `lock()`·`unlock()`(또는 `synchronized`)으로, 세마포어는 `Semaphore(n)`의 `acquire()`·`release()`로 쓴다. 둘 다 해제는 `finally`에 두어 예외가 나도 반드시 풀거나 반납한다.

## summary-senior

뮤텍스는 소유권이 있는 상호 배제, 세마포어는 소유권 없는 개수 관리다. 그래서 세마포어는 풀(pool)처럼 남은 자원 수를 관리하는 데 맞고, 공유 데이터 한 곳을 보호하는 데는 뮤텍스를 쓴다.

## body-beginner

카페 화장실을 떠올려 보세요. 열쇠가 하나뿐이라 열쇠를 가진 사람만 들어갈 수 있어요. 다른 사람은 열쇠가 돌아올 때까지 기다려요. 이 열쇠가 **뮤텍스**예요. 한 번에 한 사람만 들어가야 하는 공간을 **임계 구역**이라고 불러요.

이번에는 자리가 3칸인 주차장이에요. 입구 전광판이 "남은 자리 3"에서 시작해 차가 들어갈 때마다 1씩 줄어요. 0이 되면 다음 차는 기다리고, 한 대가 나가면 1이 늘어 기다리던 차가 들어가요. 이 전광판 숫자가 **세마포어**예요.

둘 다 여러 스레드(프로그램 안의 실행 흐름)가 같은 것을 동시에 건드려 생기는 문제를 막으려고 써요.

## 용어
- **스레드**: 프로그램 안에서 코드를 실행하는 흐름이에요. 여러 개가 동시에 돌 수 있어요.
- **임계 구역**: 한 번에 한 스레드만 실행해야 안전한 코드 부분이에요.
- **잠금(lock)**: 임계 구역 앞에서 문을 잠그는 일이에요. 뮤텍스가 대표적인 잠금이에요.

## 언제 보게 되나
- `synchronized`, `ReentrantLock`이 보이면 뮤텍스처럼 한 번에 하나만 들어가게 하는 코드예요.
- `Semaphore`가 보이면 외부 API 호출처럼 동시에 몇 개까지만 허용하려는 코드예요.

## body-junior

## 예제 흐름
1. 스레드 다섯 개가 저장소 다섯 개를 분석한다. `Semaphore(2)` 때문에 동시에 분석 중인 것은 최대 둘이다.
2. `slots.acquire()`가 허가를 하나 가져간다. 남은 허가가 0이면 다른 스레드가 `release()`할 때까지 기다린다.
3. 분석이 끝나면 `finally`에서 `release()`로 허가를 돌려준다.
4. 완료 수를 올리는 `finished++`는 읽고 더하고 쓰는 세 단계라 여러 스레드가 겹치면 값이 빠질 수 있다. 그래서 `lock.lock()`과 `lock.unlock()` 사이의 임계 구역에 둔다.

## 왜 이렇게 나눠 쓰나
- 동시 실행 수 제한은 "몇 개 남았나"만 알면 되므로 세마포어가 맞다. 누가 가져갔는지는 상관없다.
- 공유 카운터 보호는 "한 번에 하나"가 필요하므로 뮤텍스가 맞다. `ReentrantLock`은 잠그지 않은 스레드가 `unlock()`하면 `IllegalMonitorStateException`을 던져 실수를 드러낸다.
- 자바 `Semaphore`는 반납하는 스레드가 꼭 그 허가를 가져간 스레드일 필요가 없다. 그래서 `acquire()` 없이 `release()`를 부르는 실수도 조용히 허가 수를 늘린다.

## 주의
- `unlock()`·`release()`를 `finally`에 두지 않으면 예외가 났을 때 잠금이 영원히 남는다.
- 임계 구역은 짧게 둔다. 예제에서 오래 걸리는 분석은 잠금 밖에서 하고 카운터만 잠근다.

## body-senior

## 설계 의도와 차이
- 세마포어는 어느 스레드가 자원을 가졌는지가 아니라 몇 개가 남았는지만 센다. 소유자를 따지지 않으니 어느 스레드든 반납(unlock)할 수 있고, 자원을 새로 만들 때마다 값을 올려 기다리는 스레드가 가져가게 할 수도 있다.
- 뮤텍스는 소유권이 있다. 잠근 스레드가 풀어야 하고, 처음에는 항상 풀린 상태다.
- 세마포어는 값이 0부터 시작하는 잠긴 상태로 만들 수도 있다.

## 성능 근거
- 같은 계산을 잠금 위치만 바꿔 잰 사례에서, 반복문 전체를 잠그면 사실상 한 스레드씩 실행돼 스레드를 늘려도 빨라지지 않았다. 반복마다 잠그면 잠금 연산 비용 때문에 스레드가 늘수록 훨씬 느려졌다. 각 스레드가 지역 배열에 세고 마지막에 한 번만 잠가 합칠 때 가장 빨랐다.
- 그래서 설계 기준은 "공유를 줄이고, 남은 공유 지점의 임계 구역을 짧게"다.

## 위험
- 여러 잠금을 함께 잡는 코드는 교착 상태 위험이 있다. 한 번에 잠금 하나만 잡도록 잠금·해제 쌍을 나눠 각 잠금이 자기 갱신 문장만 감싸게 한다.
- C의 POSIX 세마포어는 스레드 라이브러리 표준 밖이라 운영체제마다 함수 세부가 다를 수 있다.

## diagram
flowchart LR
T1[스레드 1] -->|acquire| S{세마포어 남은 수}
T2[스레드 2] -->|acquire| S
T3[스레드 3] -.->|0이면 대기| S
S -->|허가| W[분석 작업]
W -->|release| S
W --> L[뮤텍스 잠금]
L --> C[완료 수 증가]
C -->|unlock| L

## practice
- 외부 API나 DB처럼 동시 요청 수에 한도가 있는 대상은 `Semaphore`로 동시 호출 수를 제한한다.
- 직접 잠글 때는 임계 구역을 짧게 두고, 중간 계산은 지역 변수에 한 뒤 합칠 때만 잠근다.
- 해제는 항상 `try`-`finally`로 짝을 맞춘다.
- 잠금 안에서 네트워크 호출처럼 오래 걸리는 일을 하지 않는다.

## interview
- **Q. 뮤텍스와 세마포어의 차이는?**
  - 뮤텍스는 한 번에 하나만 들어가게 하고 잠근 스레드가 푼다. 세마포어는 남은 자원 수만큼 동시에 들어가게 하고 어느 스레드든 반납할 수 있다.
- **Q. 값이 1인 세마포어는 뮤텍스와 같나요?**
  - 한 번에 하나만 들어간다는 점은 같지만, 소유권이 없어 잠그지 않은 스레드도 반납할 수 있다는 점이 다르다.
- **Q. 잠금을 걸었더니 스레드를 늘려도 느려졌습니다. 왜일까요?**
  - 임계 구역이 너무 넓어 사실상 한 스레드씩 돌거나, 너무 자주 잠갔다 풀어 잠금 비용이 커졌을 수 있다. 지역 변수로 계산하고 합칠 때만 잠근다.

## example

```java
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

public class LockAndPermits {

    private static final ReentrantLock lock = new ReentrantLock(); // 뮤텍스: 한 번에 한 스레드
    private static final Semaphore slots = new Semaphore(2);        // 세마포어: 동시에 최대 2개
    private static int finished = 0;                                // 여러 스레드가 고치는 공유 값

    static void analyze(String repo) throws InterruptedException {
        slots.acquire();                    // 남은 허가가 0이면 반납될 때까지 기다린다
        try {
            System.out.println(repo + " 분석 시작, 남은 자리 " + slots.availablePermits());
            Thread.sleep(100);              // 오래 걸리는 일은 잠금 밖에서
        } finally {
            slots.release();                // 반납해야 기다리던 스레드가 들어온다
        }
        lock.lock();                        // 임계 구역 시작
        try {
            finished++;                     // 읽고 더하고 쓰는 세 단계
        } finally {
            lock.unlock();                  // 잠근 스레드가 직접 푼다
        }
    }

    public static void main(String[] args) throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(5);
        for (String repo : new String[] { "a", "b", "c", "d", "e" }) {
            pool.submit(() -> {
                analyze(repo);
                return null;
            });
        }
        pool.shutdown();
        pool.awaitTermination(10, TimeUnit.SECONDS);
        System.out.println("완료 " + finished);   // 항상 5
    }
}
```

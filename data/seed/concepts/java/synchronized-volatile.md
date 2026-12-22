---
name: synchronized와 volatile
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/essential/concurrency/sync.html
prereq: 프로세스와 스레드, 경쟁 상태와 동기화
---

## summary

`synchronized`는 객체마다 있는 모니터 잠금을 잡아 한 번에 한 스레드만 그 구간을 실행하게 하고, 앞 스레드가 바꾼 값을 다음에 같은 잠금을 잡는 스레드가 보게 한다. `volatile`은 잠금 없이 변수 하나의 읽기·쓰기를 다른 스레드에 바로 보이게 하지만, `count++` 같은 복합 연산은 지켜 주지 않는다.

## body

## 핵심
- 모든 객체는 고유 잠금(모니터)을 하나씩 가진다. `synchronized` 인스턴스 메서드는 `this`의 잠금을, static 메서드는 그 클래스 `Class` 객체의 잠금을 잡는다. 블록은 `synchronized (lock) { ... }`처럼 잠글 객체를 직접 적는다.
- 같은 잠금을 쓰는 구간끼리는 동시에 실행되지 않는다. 잠금을 놓는 일은 다음에 같은 잠금을 잡는 일보다 먼저 일어난 것으로 보장되므로(happens-before), 앞 스레드의 변경이 보인다.
- 메서드가 예외로 끝나도 잠금은 풀린다. 이미 가진 잠금은 다시 잡을 수 있어서(재진입), synchronized 메서드가 같은 잠금을 쓰는 다른 synchronized 메서드를 불러도 스스로 막히지 않는다.
- `volatile` 변수에 쓴 일은 이후 그 변수를 읽는 일보다 먼저 일어난 것으로 보장된다. 읽는 스레드는 최신 값과 함께, 그 값을 쓰기 전에 쓴 스레드가 한 변경도 본다.

## 주의
- `volatile`은 읽기 한 번, 쓰기 한 번만 지킨다. `count++`는 읽기·더하기·쓰기 세 단계라 `volatile`이어도 증가분이 사라질 수 있다.
- 인스턴스 잠금과 `Class` 객체 잠금은 서로 다르다. static 필드를 인스턴스 synchronized 메서드로 고치면, 인스턴스마다 다른 잠금을 잡으므로 보호가 되지 않는다.

## summary-beginner

`synchronized`는 열쇠가 하나뿐인 방과 같아요. 열쇠를 가진 사람만 들어가고 나머지는 밖에서 기다려요. `volatile`은 게시판처럼 누가 값을 바꾸면 다른 사람이 바로 새 값을 보게 해 주지만, 줄을 세워 주지는 않아요.

## summary-junior

`synchronized` 메서드·블록은 모니터 잠금으로 상호 배제와 가시성을 함께 준다. `volatile`은 가시성과 단일 읽기·쓰기의 원자성만 준다. 그래서 한 스레드가 쓰고 다른 스레드는 읽기만 하는 종료 플래그는 `volatile`, 읽고 고치는 값은 `synchronized`나 `AtomicInteger`로 지킨다.

## summary-senior

둘 다 스레드 사이에 happens-before 순서를 만드는 도구지만 범위가 다르다. `volatile`은 상태 하나를 잠금 대기 없이 알리는 데 맞고, 여러 필드가 함께 맞아야 하는 불변식은 같은 잠금 하나로 묶어야 한다. 잠금을 잘게 나누면 동시성은 늘지만, 나눈 필드의 접근이 섞여도 정말 안전한지 확신할 수 있어야 한다.

## body-beginner

방 하나에 열쇠가 하나만 걸려 있다고 생각해 보세요. 열쇠를 집은 사람만 방에 들어가 일을 하고, 다른 사람은 열쇠가 돌아올 때까지 문 앞에서 기다려요. 나온 사람이 방 안 칠판에 적어 둔 내용은 다음에 들어간 사람이 그대로 봐요. 이것이 `synchronized`예요.

`volatile`은 복도 게시판이에요. 누가 "작업 그만"이라고 바꿔 붙이면 지나가는 사람 모두 바로 새 글을 봐요. 하지만 두 사람이 동시에 게시판 숫자를 읽고 각자 1을 더해 붙이는 일은 막지 못해요. 그럴 때는 열쇠(`synchronized`)가 필요해요.

## 용어
- **스레드**: 프로그램 안에서 동시에 도는 실행 흐름이에요.
- **잠금(모니터)**: 한 번에 한 스레드만 들어가게 하는 열쇠예요. 자바 객체는 모두 하나씩 가지고 있어요.
- **가시성**: 한 스레드가 바꾼 값을 다른 스레드가 볼 수 있느냐예요.
- **원자적**: 중간에 다른 스레드가 끼어들 수 없이 한 번에 끝나는 동작이에요.

## 언제 보게 되나
- 싱글턴 코드에서 `private static volatile` 필드를 볼 때
- 카운터나 공유 목록을 고치는 메서드에 `synchronized`가 붙어 있을 때

## body-junior

## synchronized 실행 순서
1. 스레드 A가 `increment()`를 부르면 `this`의 잠금을 잡는다.
2. 그동안 스레드 B가 같은 객체의 synchronized 메서드를 부르면 잠금이 풀릴 때까지 막힌다.
3. A가 메서드를 빠져나가면 정상 반환이든 예외든 잠금이 풀린다.
4. B가 잠금을 잡고 들어가면 A가 바꾼 값을 본 상태에서 시작한다.

## volatile이 맞는 경우
- 한 스레드만 쓰고 다른 스레드는 읽기만 하는 상태 값. 예: 작업 스레드를 멈추는 `running` 플래그.
- 새 객체를 다 만든 뒤 참조를 한 번 바꿔 끼우는 경우. 읽는 쪽은 바꿔 끼우기 전에 한 변경까지 함께 본다.

## 왜 volatile만으로는 부족한가
원자적인 읽기와 쓰기는 각각 끼어들기를 막지만, 읽기와 쓰기 사이에 다른 스레드가 끼는 것은 막지 못한다. 읽고 고쳐 쓰는 연산은 잠금으로 묶거나 `AtomicInteger.incrementAndGet()`처럼 한 번에 끝나는 연산을 쓴다.

## 알아 둘 규칙
- 생성자에는 `synchronized`를 붙일 수 없다(문법 오류). 만드는 동안에는 만드는 스레드만 객체를 봐야 하므로, 생성자 안에서 `this`를 공유 목록에 넣어 밖으로 새게 하지 않는다.
- `volatile`이 아닌 `long`·`double`의 읽기·쓰기는 원자적이라는 보장이 없다. 참조와 나머지 기본 타입은 원자적이다.
- 만든 뒤 바뀌지 않는 `final` 필드는 객체 생성이 끝난 뒤라면 동기화 없이 읽어도 된다.

## body-senior

## 잠금 범위 설계
- 한 불변식에 묶인 필드들(예: 잔액과 거래 수)은 같은 잠금 하나로 지킨다. `volatile` 필드 두 개는 각각 최신 값이 보일 뿐, 두 값의 조합이 일관되게 보인다는 보장은 없다.
- 서로 무관한 필드는 별도 잠금 객체로 나눠 동시성을 높일 수 있다. 다만 두 필드에 대한 접근이 정말로 섞여도 안전할 때만 쓰고, 아주 조심해서 써야 하는 기법이다.
- `this`로 잠그면 바깥 코드도 같은 객체로 잠글 수 있다. 밖에 드러나지 않는 `private final Object lock`을 쓰면 그 잠금을 쓰는 곳을 클래스 안으로 한정할 수 있다.

## 비용과 대안
- 단순 변수를 `volatile`로 읽고 쓰는 쪽이 synchronized 코드를 거치는 것보다 효율적이다. 대신 메모리 일관성 오류를 피하려면 개발자가 더 신경 써야 하므로, 애플리케이션 규모와 복잡도를 보고 고른다.
- 공유 객체의 모든 읽기·쓰기를 synchronized 메서드로 막으면 간섭과 일관성 문제는 사라지지만, 교착 같은 활동성(liveness) 문제를 부를 수 있다.
- `java.util.concurrent`의 원자 클래스는 잠금 없이 원자적 연산을 제공하고, `ReentrantLock`은 시간 제한을 둔 잠금 시도(`tryLock`)처럼 `synchronized`에 없는 기능을 준다.

## 피할 것
- synchronized 블록 안에서 네트워크·DB 호출처럼 오래 기다리는 일을 하는 것. 그동안 같은 잠금을 기다리는 스레드가 모두 멈춘다.

## diagram

sequenceDiagram
participant A as 스레드 A
participant L as 모니터 잠금
participant B as 스레드 B
A->>L: 잠금 획득
B->>L: 잠금 요청 (대기)
A->>L: 값 변경 후 잠금 해제
L-->>B: 잠금 획득, A의 변경이 보임

## practice

- 여러 스레드가 함께 쓰는 필드에는 "어느 잠금이 이 필드를 지키는가"를 주석으로 남긴다.
- 백그라운드 작업을 멈추는 플래그는 `volatile boolean`으로 둔다.
- 숫자 하나를 세는 일은 `synchronized`보다 `AtomicInteger`를 먼저 검토한다.
- synchronized 구간은 짧게 유지하고, 그 안에서 외부 호출을 하지 않는다.

## interview

- **Q. synchronized 메서드는 무엇을 잠그나요?**
  - 인스턴스 메서드는 그 객체(`this`)의 모니터를, static 메서드는 그 클래스의 `Class` 객체 모니터를 잠근다. 둘은 서로 다른 잠금이다.
- **Q. volatile을 붙이면 count++가 안전해지나요?**
  - 아니다. `volatile`은 읽기와 쓰기 각각의 가시성과 원자성만 보장하고, 읽고 더하고 쓰는 사이에 다른 스레드가 끼는 것은 막지 못한다.
- **Q. synchronized 메서드 안에서 같은 객체의 다른 synchronized 메서드를 부르면 막히나요?**
  - 막히지 않는다. 자바의 고유 잠금은 재진입이 가능해서 이미 가진 잠금을 다시 잡을 수 있다.

## example

```java
class Worker implements Runnable {
    private volatile boolean running = true;   // 다른 스레드가 쓴 false를 바로 본다

    public void run() {
        while (running) {
            Thread.onSpinWait();
        }
        System.out.println("작업 종료");
    }

    void stop() { running = false; }
}

class Counter {
    private final Object lock = new Object();
    private int count = 0;                     // lock이 지킨다

    void increment() {
        synchronized (lock) { count++; }
    }

    int get() {
        synchronized (lock) { return count; }
    }
}

class SyncDemo {
    public static void main(String[] args) throws InterruptedException {
        Counter counter = new Counter();
        Runnable task = () -> { for (int i = 0; i < 10_000; i++) counter.increment(); };
        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        System.out.println(counter.get());     // 20000 (잠금이 없으면 이보다 작게 나올 수 있다)

        Worker worker = new Worker();
        Thread w = new Thread(worker);
        w.start();
        worker.stop();                         // volatile 쓰기 → 작업 스레드가 루프를 빠져나온다
        w.join();                              // "작업 종료"
    }
}
```

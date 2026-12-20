---
name: 교착 상태 (데드락)
category: cs
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/essential/concurrency/deadlock.html
prereq: 경쟁 상태와 동기화
---

## summary

교착 상태는 둘 이상의 스레드가 서로 상대가 가진 자원을 기다리며 영원히 멈추는 현상이다. 경쟁 상태를 막으려고 건 잠금이 서로 맞물릴 때 생기며, 잠금을 잡는 순서를 통일하면 대부분 피할 수 있다.

## body

## 핵심
- 스레드 A가 잠금 1을 잡고 잠금 2를 기다리는 동안, 스레드 B가 잠금 2를 잡고 잠금 1을 기다리면 둘 다 영원히 진행하지 못한다.
- 교착이 일어나려면 네 조건이 함께 필요하다. 상호 배제, 점유하며 대기, 빼앗을 수 없음, 순환 대기다. 하나만 깨도 교착은 없어진다.
- 가장 흔한 예방책은 모든 코드가 잠금을 같은 순서로 잡게 하는 것이다. 순환 대기가 깨진다.
- 시간 제한이 있는 잠금(`tryLock`)을 쓰면 못 잡았을 때 물러나 다시 시도할 수 있다.

## 주의
- 교착은 타이밍이 맞을 때만 나타나서 테스트는 통과하고 운영에서 가끔 멈추기도 한다.
- 교착과 달리, 스레드가 계속 움직이지만 진전이 없는 라이브락, 한 스레드만 계속 밀리는 기아도 있다.

## summary-beginner

좁은 복도에서 두 사람이 마주 보고 서로 비켜 주길 기다리는 상황이에요. 둘 다 기다리기만 하니 영원히 못 지나가요. 규칙을 정해 "항상 오른쪽 사람이 먼저"처럼 순서를 맞추면 풀려요.

## summary-junior

A는 잠금 1→2, B는 2→1 순서로 잡으면 서로 기다리며 멈춘다. 잠금 순서를 통일하고, 한 번에 잡는 잠금을 줄이고, `tryLock`에 시간 제한을 두어 예방한다. 멈췄다면 스레드 덤프에서 `deadlock` 표시를 찾는다.

## summary-senior

교착은 네 조건이 겹쳐야 하므로 설계 단계에서 하나를 깨는 방식(전역 잠금 순서, 시간 제한, 잠금 범위 축소)이 가장 싸다. 감지·복구에 의존하면 장애가 되므로, 중첩 잠금을 줄이고 락 밖에서 외부 호출을 하지 않는 규칙으로 구조를 단순하게 만든다.

## body-beginner

식당 주방에서 요리사 두 명이 있다고 해 봐요. 한 명은 칼을 들고 도마를 기다려요. 다른 한 명은 도마를 들고 칼을 기다려요. 둘 다 자기 것을 내려놓지 않으면 아무도 요리를 못 해요. 이게 교착 상태예요.

컴퓨터에서는 칼과 도마 대신 "잠금"이 있어요. 여러 스레드가 같은 데이터를 건드리지 않게 잠금을 거는데, 서로 잠금을 쥔 채 상대 것을 기다리면 멈춰요.

풀어 주는 규칙은 간단해요. "칼을 먼저 잡고, 그다음 도마"처럼 모두가 같은 순서로 집으면 돼요.

## 용어
- **잠금(락)**: 한 번에 한 스레드만 들어오게 하는 장치예요.
- **교착 상태**: 서로 기다리느라 아무도 못 움직이는 상태예요.
- **스레드 덤프**: 각 스레드가 지금 뭘 하는지 찍어 둔 기록이에요.

## 언제 보게 되나
- 서버가 에러 없이 응답을 안 하고 멈췄을 때 의심해요.
- DB 트랜잭션이 서로의 행 잠금을 기다릴 때도 같은 구조예요. DB는 보통 한쪽을 골라 실패시켜요.

## body-junior

## 예제로 보는 쓰임
1. `transfer(from, to)`가 `from`의 잠금을 먼저, `to`의 잠금을 나중에 잡는다. 두 스레드가 서로 반대 방향으로 이체하면 서로의 잠금을 기다린다.
2. 고친 버전은 두 계좌의 `id`를 비교해 항상 작은 쪽 잠금을 먼저 잡는다. 호출 방향이 달라도 순서가 같아 순환 대기가 없다.
3. `tryLock(시간)`을 쓰면 정해진 시간 안에 못 잡을 때 포기하고 재시도하거나 오류로 알릴 수 있다.
4. 멈춘 JVM은 `jstack <pid>`로 덤프를 뜨면 "Found one Java-level deadlock" 구간으로 어느 스레드가 어느 잠금을 기다리는지 볼 수 있다.

## 주의
- 잠금을 잡은 채 외부 호출(HTTP, DB)을 하면 대기 시간이 길어져 교착이 아니어도 전체가 막힌다.
- `synchronized` 메서드끼리 서로 부르는 구조에서도 순서가 엇갈리면 교착이 생긴다.
- DB의 행 잠금은 접근하는 행 순서를 맞추면 줄일 수 있다.

## body-senior

## 네 조건을 하나씩 깨는 설계
상호 배제는 자원 성격이라 깨기 어렵다. 점유 대기는 필요한 잠금을 한 번에 얻거나 못 얻으면 모두 놓게 해서 깬다. 비선점은 `tryLock` 시간 제한으로 사실상 깬다. 순환 대기는 전역 잠금 순서로 깬다. 실무에서는 순서 통일과 시간 제한 두 가지가 비용 대비 효과가 크다.

## 구조로 줄인다
교착은 잠금이 중첩될 때 생긴다. 잠금 하나로 끝나는 짧은 임계 구역, 락 안에서 외부 호출 금지, 불변 객체와 메시지 전달 같은 방식으로 아예 중첩을 없애는 편이 낫다. 잠금 순서 규칙은 코드 리뷰에서 지켜지는지 확인하기 어렵기 때문이다.

## 감지와 대응
운영에서는 스레드 덤프나 모니터링으로 교착을 감지할 수 있지만 감지는 사후 대응이다. 재현하기 어려우므로 중단 시 덤프를 자동 수집하게 해 두고, 타임아웃과 재시도 정책을 명시해 장애가 번지지 않게 한다.

## 피할 것
- 순서를 안 정한 채 여러 락을 중첩하는 일.
- 타임아웃 없는 무한 대기 잠금을 외부 호출과 함께 쓰는 일.

## diagram

flowchart LR
A((스레드 A)) -->|보유| L1[잠금 1]
B((스레드 B)) -->|보유| L2[잠금 2]
A -.->|대기| L2
B -.->|대기| L1

## practice

- 여러 자원을 잠글 때는 팀 규칙으로 잠금 순서(예: id 오름차순)를 정하고 코드에 주석으로 남긴다.
- 운영 중 멈춤 신고가 오면 먼저 스레드 덤프를 여러 번 떠서 같은 스레드가 같은 자리에 머무는지 본다.
- DB 트랜잭션은 짧게 유지하고 여러 행을 갱신할 때 항상 같은 순서로 접근한다.

## interview

- **Q. 교착 상태가 생기는 네 가지 조건은 무엇인가요?**
  - 상호 배제, 점유하며 대기, 비선점, 순환 대기다. 하나라도 깨면 교착이 생기지 않는다.
- **Q. 자바에서 교착을 어떻게 예방하나요?**
  - 잠금 순서 통일, `tryLock`의 시간 제한, 잠금 범위 축소가 대표적이다.
- **Q. 교착이 의심될 때 어떻게 확인하나요?**
  - 스레드 덤프를 떠서 서로의 잠금을 기다리는 스레드 쌍이 있는지 확인한다.

## example

```java
import java.util.concurrent.locks.ReentrantLock;

class Account {
    final int id;
    final ReentrantLock lock = new ReentrantLock();
    int balance;

    Account(int id, int balance) {
        this.id = id;
        this.balance = balance;
    }
}

class DeadlockDemo {
    // 항상 id가 작은 계좌의 잠금을 먼저 잡아 순환 대기를 없앤다
    static void transfer(Account from, Account to, int amount) {
        Account first = from.id < to.id ? from : to;
        Account second = first == from ? to : from;
        first.lock.lock();
        try {
            second.lock.lock();
            try {
                from.balance -= amount;
                to.balance += amount;
            } finally {
                second.lock.unlock();
            }
        } finally {
            first.lock.unlock();
        }
    }

    public static void main(String[] args) throws InterruptedException {
        Account a = new Account(1, 1000);
        Account b = new Account(2, 1000);
        Thread t1 = new Thread(() -> { for (int i = 0; i < 1000; i++) transfer(a, b, 1); });
        Thread t2 = new Thread(() -> { for (int i = 0; i < 1000; i++) transfer(b, a, 1); });
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        System.out.println(a.balance + " " + b.balance);  // 1000 1000, 멈추지 않는다
    }
}
```

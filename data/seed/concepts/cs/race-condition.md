---
name: 경쟁 상태와 동기화
category: cs
difficulty: SENIOR
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html
ncs: 2001020232_23v5
---

## summary

경쟁 상태는 스레드 사이 실행 순서에 따라 결과가 달라지는 버그이고, JLS는 happens-before 순서가 없는 충돌하는 접근을 데이터 경쟁(data race)이라 부른다. `synchronized`는 모니터의 unlock이 다음 lock보다 먼저 일어나게(happens-before) 해 스레드 사이 순서를 정한다.

## body

## 핵심
- 같은 변수에 대한 두 접근 중 하나라도 쓰기면 "충돌하는 접근"이고, 이 둘이 happens-before로 순서가 정해지지 않으면 데이터 경쟁(data race)이다 (JLS 17장).
- `synchronized`는 객체의 모니터를 잠가 한 번에 한 스레드만 들어오게 한다. 한 모니터의 unlock은 그 뒤의 lock보다 먼저 일어난(happens-before) 것으로 보장되어, 앞 스레드가 쓴 값이 다음 스레드에 보인다.
- `volatile`이 아닌 `long`·`double`에 대한 한 번의 쓰기는 32비트 절반씩 두 번의 쓰기로 다뤄져, 다른 스레드가 서로 다른 쓰기의 절반을 섞어 볼 수 있다.
- 자바의 스레드는 모두 `Thread` 클래스의 객체로 표현되고, 그 객체의 `start()`를 부르면 시작한다. 웹 서버 요청 스레드나 `@Async` 스레드가 함께 고치는 싱글톤 빈의 필드·공유 컬렉션은 동기화가 필요한지 먼저 확인하기를 권한다.

## 주의
- 조회수처럼 "읽어서 +1 해서 저장"하는 값은 DB면 `UPDATE ... SET view_count = view_count + 1`처럼 한 문장으로, 자바 메모리면 `AtomicLong`이나 `synchronized`로 처리하기를 권한다.
- `if (!map.containsKey(k)) map.put(k, v)`처럼 확인한 뒤 행동하는 코드는 두 동작 사이에 다른 스레드가 끼어들지 않게 한 `synchronized` 블록 안에 두기를 권한다.
- 플래그를 `volatile` 없이 두고 `while (!done) Thread.sleep(...)`으로 기다리면 끝나지 않을 수 있다. 컴파일러가 `done`을 한 번만 읽고 캐시한 값을 반복해 쓸 수 있기 때문이다.

## summary-beginner

경쟁 상태는 두 사람이 같은 칠판의 숫자를 동시에 보고 각자 1을 더해 적는 바람에, 2가 늘어야 할 숫자가 1만 느는 것과 같아요. 한 번에 한 명만 쓰게 하는 규칙이 동기화예요.

## summary-junior

`synchronized` 블록은 객체의 모니터를 잠근 뒤에야 본문을 실행하고, 본문이 정상이든 예외든 끝나면 자동으로 잠금을 푼다. 같은 모니터의 unlock은 다음 lock보다 먼저 일어나므로(happens-before), 다음 스레드는 앞 스레드가 쓴 값을 본다.

## summary-senior

자바 메모리 모델은 올바르게 동기화된 프로그램에만 순차적 일관성을 약속하고, 나머지는 컴파일러·CPU의 재배치를 허용해 성능을 얻는다. 그 대가로 동기화 경계는 개발자가 직접 설계해야 한다.

## body-beginner

교실 칠판에 "오늘 출석: 10"이라고 적혀 있어요. 학생 두 명이 동시에 들어와 각자 칠판을 보고 "10이네, 11로 고쳐야지" 하고 둘 다 11을 적어요. 두 명이 왔는데 숫자는 하나만 늘었어요. 이게 경쟁 상태예요. 누가 먼저 하느냐에 따라 결과가 달라지는 상황이죠.

해결 방법은 칠판 앞에 한 번에 한 명만 서게 하는 거예요. 먼저 온 사람이 숫자를 고치고 비켜 줘야 다음 사람이 봐요. 자바의 `synchronized`가 이런 차례 지키기 역할을 해요.

## 용어
- **스레드**: 프로그램 안에서 동시에 일하는 작업자 한 명이에요. 서버는 보통 여러 요청을 여러 스레드로 나눠 처리해요.
- **동기화**: `synchronized`처럼 객체의 모니터를 잠갔다가 일이 끝나면 풀어서 스레드의 차례를 정하는 장치예요.

조회수·좋아요 수가 동시 요청에서 가끔 덜 올라가거나 운영에서만 숫자가 어긋난다면 경쟁 상태를 먼저 의심해 보세요.

## body-junior

## 순서
`count++` 한 줄을 읽기 → 더하기 → 쓰기로 나눠 보면 문제가 보인다.
1. 스레드 A와 B가 둘 다 `count`(10)를 읽은 뒤 둘 다 11을 쓰면, 두 번 더했는데 한 번만 늘어난다.

## 왜 synchronized로 막히는가
`synchronized (lock) { count++; }`는 블록에 들어갈 때 모니터를 잠그고, 정상 종료든 예외든 나갈 때 자동으로 푼다. 한 모니터는 한 번에 한 스레드만 잡을 수 있으므로 세 단계가 다른 스레드와 섞이지 않는다. 또 unlock이 다음 lock보다 먼저 일어난 것으로 보장되므로, 다음 스레드는 앞 스레드가 쓴 값을 본다. 같은 스레드가 한 모니터를 여러 번 잠갔다면, `wait()`는 풀리지 않은 lock 횟수만큼 unlock해 모니터를 내려놓는다.

## 주의
- 인스턴스 `synchronized` 메서드는 `this`의, `static synchronized` 메서드는 그 클래스를 나타내는 `Class` 객체의 모니터를 잠그므로 둘은 서로 다른 모니터를 쓴다.
- `wait()`는 루프 안에서만 쓴다.
- `volatile`이 아닌 `long`·`double` 쓰기는 32비트씩 두 번으로 나뉠 수 있다. 공유하는 64비트 값은 `volatile`로 두거나 동기화하기를 권한다.
- 여러 락을 잡는다면 순서를 정해 둔다.

## body-senior

## 설계 의도와 대가
JLS 17장에서 올바르게 동기화된 프로그램이란 순차적 일관 방식으로 실행했을 때 데이터 경쟁이 없는 프로그램이고, 이런 프로그램에는 순차적으로 일관된 동작만 허용된다. 반대로 경쟁이 있는 코드는 재배치된 결과를 볼 수 있다. 컴파일러에게는 동기화 없는 필드를 한 번만 읽고 재사용할 자유를 주고, 데이터 경쟁이 언제 생기는지는 happens-before 관계로 정한 설계다.

## 다른 선택지와 기준
- **모니터(`synchronized`)**: 여러 동작을 한 묶음으로 원자적으로 만들 때.
- **`volatile`**: 종료 플래그처럼 다른 스레드가 바꾸는 변수 하나를 반복해 읽을 때 쓰기를 권한다. 동기화 없이 읽으면 컴파일러가 한 번 읽은 값을 루프 내내 재사용할 수 있기 때문이다.
- **`final` 필드**: 생성이 끝난 뒤에만 참조가 공개되면 다른 스레드도 올바르게 초기화된 `final` 값을 본다. 불변 객체로 공유 자체를 안전하게 만드는 길이다.
- **스레드 시작·`join`**: `start()` 호출은 시작된 스레드의 동작보다, 스레드의 모든 동작은 `join()`의 반환보다 먼저 일어난다.

## 위험
데이터 경쟁이 있는 프로그램에는 메모리 모델이 약한 보장만 준다: JLS는 `String`의 필드가 `final`이 아니었다면 다른 스레드가 같은 문자열을 `/tmp`로 봤다가 `/usr`로 볼 수도 있었다는 예를 든다. 필드마다 `volatile`을 붙이기보다, 함께 맞아야 하는 값들(불변식)을 한 `synchronized` 단위로 묶기를 권한다.

## example

```java
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public class RaceDemo {

    static long unsafeCount = 0;                 // 동기화 없음: ++ 는 읽기·더하기·쓰기
    static long syncCount = 0;                   // 모니터로 보호
    static final Object LOCK = new Object();
    static final AtomicLong atomicCount = new AtomicLong();

    public static void main(String[] args) {
        int tasks = 10_000;
        // 가상 스레드도 스레드다: 같은 경쟁 상태가 생긴다
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < tasks; i++) {
                pool.submit(() -> {
                    unsafeCount++;                   // 증가분이 사라질 수 있다
                    synchronized (LOCK) {            // 한 번에 한 스레드만
                        syncCount++;
                    }
                    atomicCount.incrementAndGet();   // 원자적 증가
                });
            }
        } // close()가 모든 작업이 끝날 때까지 기다린다

        System.out.println("unsafe = " + unsafeCount + " (10000보다 작을 수 있음)");
        System.out.println("sync   = " + syncCount);            // 10000
        System.out.println("atomic = " + atomicCount.get());    // 10000
    }
}
```

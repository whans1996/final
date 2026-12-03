---
name: 경쟁 상태와 동기화
category: cs
difficulty: SENIOR
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html
ncs: 2001020232_23v5
---

## summary

경쟁 상태는 여러 스레드가 같은 데이터를 동시에 읽고 쓸 때 실행 순서에 따라 결과가 달라지는 버그다. 자바는 `synchronized`·`volatile` 같은 동기화로 스레드 사이의 순서와 가시성을 보장한다.

## body

## 핵심
- 같은 변수에 대한 두 접근 중 하나라도 쓰기면 "충돌하는 접근"이고, 이 둘이 happens-before로 순서가 정해지지 않으면 데이터 경쟁(data race)이다 (JLS 17장).
- `synchronized`는 객체의 모니터를 잠가 한 번에 한 스레드만 들어오게 한다. 한 모니터의 unlock은 그 뒤의 lock보다 먼저 일어난(happens-before) 것으로 보장되어, 앞 스레드가 쓴 값이 다음 스레드에 보인다.
- `volatile` 필드에 쓴 값은 그 뒤 그 필드를 읽는 모든 스레드에 보인다. 다만 `count++`처럼 읽고-더하고-쓰는 묶음을 원자적으로 만들지는 않는다.
- `@Async` 메서드, 가상 스레드, 여러 요청을 처리하는 웹 서버 스레드는 모두 스레드다. 싱글톤 빈의 필드나 공유 컬렉션을 고치면 경쟁 상태가 생길 수 있다.

## 주의
- 조회수를 "읽어서 +1 해서 저장"하면 동시 요청에서 증가분이 사라진다. DB에서는 `UPDATE ... SET view_count = view_count + 1`처럼 한 문장으로, 자바 메모리에서는 `AtomicLong`이나 `synchronized`로 처리한다.
- `if (!map.containsKey(k)) map.put(k, v)`처럼 확인한 뒤 행동하는 코드는 두 동작 사이에 다른 스레드가 끼어들 수 있다.
- 플래그를 `volatile` 없이 두고 `while (!done) Thread.sleep(...)`으로 기다리면 끝나지 않을 수 있다. `sleep`에는 동기화 효과가 없다.

## summary-beginner

경쟁 상태는 두 사람이 같은 칠판의 숫자를 동시에 보고 각자 1을 더해 적는 바람에, 2가 늘어야 할 숫자가 1만 느는 것과 같아요. 한 번에 한 명만 쓰게 하는 규칙이 동기화예요.

## summary-junior

`count++`는 읽기·더하기·쓰기로 나뉘어 스레드가 끼어들 수 있다. `synchronized` 블록, `volatile` 필드, `AtomicLong.incrementAndGet()`으로 순서·가시성·원자성을 보장한다.

## summary-senior

자바 메모리 모델은 올바르게 동기화된 프로그램에만 순차적 일관성을 약속하고, 나머지는 컴파일러·CPU의 재배치를 허용해 성능을 얻는다. 그 대가로 동기화 경계는 개발자가 직접 설계해야 한다.

## body-beginner

교실 칠판에 "오늘 출석: 10"이라고 적혀 있어요. 학생 두 명이 동시에 들어와 각자 칠판을 보고 "10이네, 11로 고쳐야지" 하고 둘 다 11을 적어요. 두 명이 왔는데 숫자는 하나만 늘었어요. 이게 경쟁 상태예요. 누가 먼저 하느냐에 따라 결과가 달라지는 상황이죠.

해결 방법은 칠판 앞에 한 번에 한 명만 서게 하는 거예요. 먼저 온 사람이 숫자를 고치고 비켜 줘야 다음 사람이 봐요. 자바의 `synchronized`가 이런 차례 지키기 역할을 해요.

## 용어
- **스레드**: 프로그램 안에서 동시에 일하는 작업자 한 명이에요. 서버는 보통 여러 요청을 여러 스레드로 나눠 처리해요.
- **공유 데이터**: 여러 스레드가 함께 보는 변수나 객체예요.
- **동기화**: 스레드가 차례를 지키거나 서로의 변경을 보게 만드는 장치예요.
- **원자적**: 중간에 끼어들 수 없이 한 번에 끝나는 동작이에요.

조회수·좋아요 수가 동시 요청에서 가끔 덜 올라갈 때, 테스트는 통과하는데 운영에서만 숫자가 어긋날 때 만나게 돼요.

## body-junior

## 순서
`count++` 한 줄을 읽기 → 더하기 → 쓰기로 나눠 보면 문제가 보인다.
1. 스레드 A가 `count`(10)를 읽는다.
2. 스레드 B도 `count`(10)를 읽는다.
3. A가 11을 쓰고, B도 11을 쓴다. 증가 하나가 사라진다.

## 왜 synchronized로 막히는가
`synchronized (lock) { count++; }`는 블록에 들어갈 때 모니터를 잠그고, 정상 종료든 예외든 나갈 때 자동으로 푼다. 한 모니터는 한 번에 한 스레드만 잡을 수 있으므로 세 단계가 다른 스레드와 섞이지 않는다. 또 unlock이 다음 lock보다 먼저 일어난 것으로 보장되므로, 다음 스레드는 앞 스레드가 쓴 값을 본다. 같은 스레드는 이미 잡은 모니터를 다시 잠글 수 있다.

## 주의
- 인스턴스 `synchronized` 메서드는 `this`의, `static synchronized` 메서드는 그 `Class` 객체의 모니터를 잠근다. 둘은 서로를 막지 않는다.
- `wait()`는 루프 안에서만 쓴다. 이유 없이 깨어나는 일(spurious wake-up)이 허용되기 때문이다.
- `volatile`이 아닌 `long`·`double` 쓰기는 32비트씩 두 번으로 나뉠 수 있다. 공유하는 64비트 값은 `volatile`로 두거나 동기화한다.
- 자바는 교착 상태를 막지도, 감지하지도 않는다. 여러 락을 잡는다면 순서를 정해 둔다.

## body-senior

## 설계 의도와 대가
JLS 17장은 올바르게 동기화된 프로그램, 즉 순차적 일관 실행에 데이터 경쟁이 없는 프로그램은 모든 실행이 순차적으로 일관되게 보인다고 약속한다. 반대로 경쟁이 있는 코드는 재배치된 결과를 볼 수 있다. 성능을 위해 컴파일러와 하드웨어의 최적화를 허용하고, 그 경계를 happens-before 규칙으로 개발자에게 넘긴 설계다.

## 다른 선택지와 기준
- **모니터(`synchronized`)**: 여러 동작을 한 묶음으로 원자적으로 만들 때.
- **`volatile`**: 한 변수의 쓰기를 다른 스레드가 바로 보게 할 때(종료 플래그 등). 묶음 동작의 원자성은 없다.
- **`final` 필드**: 생성이 끝난 뒤에만 참조가 공개되면 다른 스레드도 올바르게 초기화된 `final` 값을 본다. 불변 객체로 공유 자체를 안전하게 만드는 길이다.
- **스레드 시작·`join`**: `start()` 호출은 시작된 스레드의 동작보다, 스레드의 모든 동작은 `join()`의 반환보다 먼저 일어난다.

## 위험
JLS는 데이터 경쟁이 없더라도, 원자적으로 보여야 하는 여러 동작의 묶음이 원자적이지 않으면 오류가 생길 수 있다고 적는다. 필드마다 `volatile`을 붙여도 "확인 후 행동"은 여전히 깨진다. 동기화 단위는 변수가 아니라 불변식(함께 맞아야 하는 값들)으로 정한다.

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

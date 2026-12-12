---
name: 경쟁 상태와 동기화
category: cs
difficulty: SENIOR
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html
ncs: 2001020232_23v5
prereq: 프로세스와 스레드
---

## summary

경쟁 상태는 여러 스레드의 실행 순서가 어떻게 엇갈리느냐에 따라 결과가 달라지는 버그다. 자바 메모리 모델은 같은 변수에 대한 쓰기가 낀 두 접근이 happens-before로 순서가 정해지지 않은 경우를 데이터 경쟁이라 부르고, `synchronized`·`volatile`·원자 클래스로 그 순서를 만든다.

## body

## 핵심
- 경쟁 상태는 두 모양으로 나타나기 쉽다. `count++`처럼 읽고 고쳐 쓰는 연산이 쪼개지는 경우, 그리고 "없으면 넣는다"처럼 확인한 뒤 행동하는 사이에 다른 스레드가 끼어드는 경우다.
- 같은 변수에 두 스레드가 접근하고 그중 하나라도 쓰기인데 둘 사이에 happens-before 순서가 없으면 데이터 경쟁이다. 이때 한 스레드가 쓴 값이 다른 스레드에 언제 보일지 보장되지 않는다.
- 같은 객체의 모니터로 `synchronized`를 걸면, 앞 스레드가 블록을 빠져나간 일이 다음 스레드가 들어가는 일보다 먼저 일어난 것으로 보장된다. 그래서 원자성과 가시성을 함께 얻는다.

## 주의
- 숫자 하나를 세는 일은 `AtomicInteger`·`AtomicLong`, 맵에서 "읽고 고치기"는 `ConcurrentHashMap`의 `merge`·`compute`처럼 한 번에 끝나는 연산을 쓰기를 권한다.
- 동기화한 메서드와 동기화하지 않은 메서드가 같은 필드를 함께 건드리면 보호가 깨진다. 한 필드를 지키는 잠금은 하나로 정해 두는 편이 좋다.
- DB에 있는 값이라면 자바 쪽 잠금보다 `UPDATE ... SET n = n + 1` 같은 한 문장 갱신으로 처리하는 편이 안전하다. 서버가 여러 대면 자바 잠금은 다른 서버를 막지 못한다.

## summary-beginner

경쟁 상태는 두 사람이 같은 공유 문서의 숫자를 동시에 보고 각자 1을 더해 저장하는 바람에, 2가 늘어야 할 숫자가 1만 느는 일이에요. 한 번에 한 사람만 고치게 차례를 정하는 것이 동기화예요.

## summary-junior

`count++`는 읽기·더하기·쓰기 세 단계라 스레드끼리 섞이면 증가분이 사라진다. `synchronized` 메서드나 블록으로 한 번에 한 스레드만 들어가게 하거나, `AtomicInteger.incrementAndGet()`, `ConcurrentHashMap.merge()`처럼 원자적인 연산으로 바꾼다.

## summary-senior

자바 메모리 모델은 데이터 경쟁이 없는 프로그램에만 "한 줄씩 차례로 실행한 것 같은" 결과를 약속하고, 나머지에는 컴파일러와 CPU의 재배치를 허용해 성능을 얻는다. 그래서 어느 상태를 어느 잠금이 지키는지는 개발자가 설계해야 한다.

## body-beginner

팀원 두 명이 같은 온라인 문서에 "퀴즈 제출 수: 10"을 함께 관리한다고 생각해 보세요. 둘이 거의 동시에 문서를 열어 10을 보고, 각자 11로 고쳐 저장해요. 제출은 두 번 늘었는데 숫자는 11이에요. 누가 먼저 저장하느냐에 따라 결과가 바뀌는 이 상황이 경쟁 상태예요.

해결은 문서에 "편집 중" 표시를 걸어 한 번에 한 명만 고치게 하는 거예요. 앞사람이 저장하고 표시를 풀어야 다음 사람이 최신 숫자를 보고 고쳐요. 예제의 `submitLocked()`에 붙은 `synchronized`가 이 표시 역할을 해요. `AtomicInteger`는 "읽고 더하고 저장"을 한 동작으로 끝내 주는 특별한 숫자 상자예요.

예제를 실행하면 아무 보호도 없는 `unsafeSubmits`만 20000보다 작게 나올 수 있어요. 매번 다르게 나올 수도 있고, 운 좋게 맞을 때도 있어요. 그래서 한 번 실행해 보고 괜찮다고 믿으면 안 돼요.

## 용어
- **스레드**: 프로그램 안에서 동시에 일하는 작업자 한 명이에요. 서버는 여러 요청을 여러 스레드가 나눠 처리해요.
- **경쟁 상태**: 스레드가 일하는 순서에 따라 결과가 달라지는 상황이에요.
- **동기화**: 함께 쓰는 값을 한 번에 한 스레드만 고치도록 차례를 정하는 일이에요.
- **원자적(atomic)**: 중간에 끊기지 않고 한 번에 끝나는 동작이라는 뜻이에요.
- **스레드 풀**: 미리 만들어 둔 스레드 여러 개에게 작업을 나눠 주는 도구예요. 예제의 `Executors.newFixedThreadPool(8)`이에요.

## 언제 보게 되나
- 조회수, 좋아요 수, 제출 수가 동시에 요청이 몰릴 때만 가끔 덜 올라간다면 경쟁 상태를 먼저 의심해 보세요.
- 여러 요청이 함께 쓰는 객체의 필드나 `static` 필드를 고치는 코드를 읽을 때도 떠올려 보세요.

## body-junior

## 예제에서 무슨 일이 일어나나
1. 작업 20000개를 스레드 8개가 나눠 실행한다. 작업마다 `Stats`의 네 가지 기록 방법을 한 번씩 부른다.
2. `submitUnsafe()`의 `unsafeSubmits++`는 필드를 읽고 1을 더해 다시 쓴다. 두 스레드가 같은 값을 읽고 둘 다 쓰면 하나가 사라진다.
3. `submitLocked()`는 `synchronized` 인스턴스 메서드라 `stats` 객체의 모니터를 잡은 스레드만 들어간다. 세 단계가 다른 스레드와 섞이지 않는다.
4. `atomicSubmits.incrementAndGet()`은 잠금 없이 한 번의 원자 연산으로 1을 더한다.
5. `record()`는 회원별 최고 점수를 남긴다. "지금 값을 읽고, 더 크면 바꾼다"를 `merge(memberId, score, Math::max)` 한 번으로 처리하므로 중간에 끼어들 틈이 없다.

## 잠금이 지켜 주는 것
- 같은 모니터를 쓰는 블록끼리만 서로를 막는다. 인스턴스 `synchronized` 메서드는 `this`를, `static synchronized` 메서드는 클래스 객체를 잠그므로 둘은 서로를 막지 않는다.
- 블록 안에서 예외가 나도 빠져나갈 때 잠금이 풀린다.
- 잠금을 풀고 다시 잡는 순서 덕분에 다음 스레드는 앞 스레드가 남긴 값을 본다. 잠금 없이 읽으면 이 보장이 없다.

## 주의
- `if (!map.containsKey(k)) map.put(k, v)`처럼 두 호출로 나뉜 "확인 후 행동"은 동시성 맵을 써도 원자적이지 않다. `putIfAbsent`, `computeIfAbsent`, `merge`를 쓴다.
- 다른 스레드가 바꾸는 종료 플래그는 `volatile`로 선언한다. 그렇지 않으면 반복문이 바뀐 값을 끝내 보지 못할 수 있다.
- 잠금을 두 개 이상 잡아야 하면 모든 코드에서 같은 순서로 잡아 교착 상태를 피한다.

## body-senior

## 메모리 모델이 약속하는 것
JLS 17장의 메모리 모델은 "올바르게 동기화된 프로그램"에만 강한 약속을 한다. 데이터 경쟁이 없다면 실행 결과는 모든 동작을 어떤 한 줄 순서로 늘어놓은 것처럼 보인다. 경쟁이 있으면 그 약속이 사라져, 컴파일러가 필드 읽기를 반복문 밖으로 끌어내거나 CPU가 쓰기 순서를 바꾼 결과가 보일 수 있다. 성능을 위해 재배치를 허용하고, 그 대가로 어디가 공유 지점인지 표시하는 일을 개발자에게 맡긴 설계다.

## 순서를 만드는 도구
- **모니터**: 여러 필드가 함께 맞아야 하는 불변식(예: 합계와 개수)을 한 단위로 바꿀 때 고른다. 잠금 범위가 넓을수록 안전하지만 처리량이 줄어든다.
- **`volatile`**: 변수 하나의 쓰기를 다른 스레드가 바로 보게 한다. 읽고 고쳐 쓰는 연산까지 원자적으로 만들지는 않으므로 플래그나 한 번만 바뀌는 참조에 맞다.
- **`final` 필드와 불변 객체**: 생성자가 끝난 뒤에만 참조가 다른 스레드로 넘어가면 `final` 필드 값은 동기화 없이도 바르게 보인다. 공유 자체를 위험하지 않게 만드는 길이다.
- **스레드 시작과 `join`**: `start()`를 부르기 전의 동작은 새 스레드에 보이고, 끝난 스레드의 동작은 `join()`이 돌아온 뒤에 보인다.

## 위험
- `volatile`이 아닌 `long`·`double`은 한 번의 쓰기가 32비트씩 둘로 나뉘어 보일 수 있어, 다른 스레드가 반쯤 바뀐 값을 읽을 수 있다.
- 경쟁 버그는 부하, 코어 수, JIT 최적화 시점에 따라 나타났다 사라진다. 재현이 안 된다는 사실이 안전하다는 근거가 되지 않으므로, 공유 상태 목록과 그것을 지키는 잠금을 설계 문서나 주석에 남기기를 권한다.

## example

```java
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class QuizSubmitRace {

    static class Stats {
        int unsafeSubmits;                                       // 읽기·더하기·쓰기가 쪼개진다
        int lockedSubmits;
        final AtomicInteger atomicSubmits = new AtomicInteger();
        final Map<Long, Integer> bestScore = new ConcurrentHashMap<>();

        void submitUnsafe() { unsafeSubmits++; }

        synchronized void submitLocked() { lockedSubmits++; }    // this의 모니터: 한 번에 한 스레드

        void record(long memberId, int score) {
            bestScore.merge(memberId, score, Math::max);         // 확인 후 행동을 한 번의 원자 연산으로
        }
    }

    public static void main(String[] args) {
        Stats stats = new Stats();
        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < 20_000; i++) {
                long memberId = i % 3;
                int score = i % 100;
                pool.submit(() -> {
                    stats.submitUnsafe();
                    stats.submitLocked();
                    stats.atomicSubmits.incrementAndGet();
                    stats.record(memberId, score);
                });
            }
        } // close()가 제출한 작업이 모두 끝나기를 기다린다

        System.out.println("unsafe = " + stats.unsafeSubmits);         // 20000보다 작을 수 있다
        System.out.println("locked = " + stats.lockedSubmits);         // 20000
        System.out.println("atomic = " + stats.atomicSubmits.get());   // 20000
        System.out.println("회원 1 최고 점수 = " + stats.bestScore.get(1L)); // 99
    }
}
```

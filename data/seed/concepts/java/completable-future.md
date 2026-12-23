---
name: CompletableFuture (비동기 조합)
category: java
difficulty: SENIOR
reference: https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/concurrent/CompletableFuture.html
prereq: 람다와 함수형 인터페이스, 프로세스와 스레드
---

## summary

CompletableFuture는 아직 끝나지 않은 작업의 결과 자리를 나타내는 객체로, 결과가 나오면 실행할 다음 단계를 미리 연결해 둘 수 있다. 서로 독립된 호출은 동시에 시작하고, 앞 결과가 필요한 호출은 이어 붙이며, 실패와 시간 초과도 단계로 처리한다.

## body

## 핵심
- 시작: `supplyAsync(값을 내는 작업, executor)`, `runAsync(값 없는 작업, executor)`.
- 잇기: `thenApply`는 결과를 바꾸고, `thenCompose`는 결과를 받아 또 다른 CompletableFuture를 만드는 호출을 잇고, `thenCombine`은 두 결과가 모두 나오면 합친다.
- 모으기: `allOf(...)`는 넘긴 작업이 모두 끝나면 완료된다. 값은 담지 않으므로 끝난 뒤 각 future에서 `join()`으로 꺼낸다.
- 실패와 시간: `exceptionally`로 대체 값을 정하고, `handle`은 성공 값과 예외를 함께 받는다. `orTimeout`·`completeOnTimeout`(Java 9+)으로 시간 제한을 건다.

## 주의
- executor를 넘기지 않은 async 메서드는 JVM 공용 `ForkJoinPool`에서 돈다. DB·HTTP처럼 기다리는 호출은 전용 스레드 풀을 넘기기를 권한다.
- 독립된 호출마다 곧바로 `join()`하면 하나씩 차례로 기다리게 되어 비동기 이점이 사라진다. 모두 시작한 뒤 마지막에 한 번 기다리는 편이 좋다.

## summary-beginner

CompletableFuture는 음식점 주문 알림 앱 같아요. 주문을 넣어 두고 다른 일을 하다가, 음식이 나오면 "가져와서 식탁에 차려 줘" 같은 다음 일이 이어서 실행되도록 미리 걸어 둘 수 있어요.

## summary-junior

독립된 호출은 `supplyAsync(작업, executor)`로 함께 시작하고, 앞 결과가 필요한 호출은 `thenCompose`로 잇는다. `exceptionally`·`completeOnTimeout`으로 실패와 지연을 대체 값으로 바꾸고, `allOf(...).join()`으로 한 번 기다린 뒤 각 결과를 `join()`으로 꺼낸다.

## summary-senior

CompletableFuture는 콜백 중첩 없이 비동기 단계를 그래프로 엮게 해 준다. 대신 각 단계가 어느 스레드에서 실행될지, 예외가 어떻게 감싸져 전달될지가 호출 방식과 executor 선택에 따라 달라지므로 그것까지 설계해야 한다.

## body-beginner

배달 앱으로 음식을 시켰다고 생각해 보세요. 주문을 넣은 뒤 화면 앞에서 멍하니 기다리지 않고 다른 일을 해요. 음식이 도착하면 앱이 알려 주고, 그때 미리 정해 둔 다음 일(상 차리기)을 하면 돼요. CompletableFuture도 오래 걸리는 일을 맡겨 두고 "끝나면 이걸 해 줘"를 연결해 두는 도구예요.

예제는 학습 대시보드 화면을 만들어요. 회원 정보, 오늘 복습할 개수, 퀴즈 정답률을 가져와야 하는데 하나하나 기다리면 시간이 다 더해져요.
- 회원 정보와 정답률은 서로 상관없으니 동시에 주문해요.
- 복습 개수는 회원 번호를 알아야 물어볼 수 있으니, 회원 정보가 오면 이어서 주문해요.
- 정답률 서버가 고장 나면 화면 전체가 멈추지 않도록 "-1(알 수 없음)"을 대신 써요.

## 용어
- **비동기**: 일을 맡겨 두고 끝날 때까지 멈춰 기다리지 않는 방식이에요.
- **완료**: 작업이 결과를 내고 끝난 상태예요. 실패해서 끝나면 "예외로 완료됐다"고 해요.
- **스레드 풀(executor)**: 작업을 실제로 실행해 줄 일꾼 스레드를 모아 둔 곳이에요. 예제의 `io`예요.
- **`join()`**: 결과가 나올 때까지 기다렸다가 꺼내는 메서드예요.
- **시간 제한**: 정한 시간 안에 결과가 안 오면 대신 쓸 값을 정해 두는 것이에요.

## 언제 보게 되나
- 한 화면에 필요한 데이터를 여러 서비스에서 동시에 가져와 합치는 코드에서 만나요.
- 외부 AI·HTTP 호출을 여러 개 보내고 모두 끝나기를 기다리는 코드에서도 볼 수 있어요.

## body-junior

## 예제 흐름
1. `io`라는 고정 크기 스레드 풀을 만든다. 모든 async 호출에 이 풀을 넘겨 공용 풀과 분리한다.
2. `member`와 `accuracy`를 `supplyAsync`로 거의 동시에 시작한다.
3. `due`는 `member.thenCompose(m -> supplyAsync(() -> countDueReviews(m.id()), io))`다. 회원 결과가 나와야 시작하며, 안쪽이 돌려준 future를 한 겹으로 펴 준다. `thenApply`를 썼다면 `CompletableFuture<CompletableFuture<Integer>>`가 된다.
4. `accuracy`는 예외로 끝나므로 `exceptionally`가 -1.0을 돌려준다. `completeOnTimeout(-1.0, 1, SECONDS)`는 1초 안에 값이 없으면 같은 값으로 완료시킨다.
5. `allOf(member, due, accuracy).join()`으로 한 번 기다린다. 전체 시간은 각 작업 시간의 합이 아니라 가장 긴 경로(회원 200ms + 복습 300ms)에 가깝다.
6. 끝난 future에서 `join()`으로 값을 꺼내 `Dashboard`를 만든다.

## 예외가 전달되는 방식
- 앞 단계가 예외로 끝나면 뒤의 `thenApply`·`thenCompose`는 실행되지 않고, 그 예외를 원인으로 담은 `CompletionException`으로 완료된다. 그래서 `exceptionally`는 대체 값을 넣고 싶은 지점 바로 뒤에 둔다.
- `join()`은 실패를 `CompletionException`으로, `get()`은 `ExecutionException`으로 감싸 던진다. 실제 원인은 `getCause()`로 본다.

## 주의
- `allOf`에 넘긴 작업 중 하나라도 실패하면 `allOf` 결과도 실패한다. 실패를 허용할 작업은 `exceptionally`로 먼저 감싸 두는 편이 좋다.
- 직접 만든 스레드 풀은 다 쓰면 `shutdown()`으로 닫는다.

## body-senior

## 실행 스레드는 호출 방식이 정한다
`thenApply`처럼 Async가 붙지 않은 단계는 정해진 스레드가 없다. 어느 스레드가 실행할지는 API 문서도 열어 두었다. 실제로는 앞 단계가 이미 끝났다면 단계를 등록한 스레드에서, 아직이라면 앞 단계를 완료시킨 스레드에서 실행되는 경우가 많다. 그래서 무거운 변환을 Async 없이 걸면 의도치 않게 요청 스레드나 I/O 풀 스레드를 붙잡을 수 있다. 오래 걸리는 단계는 `thenApplyAsync(fn, executor)`처럼 실행 위치를 명시하기를 권한다.

공용 `ForkJoinPool`은 JVM 전체가 함께 쓰는 풀이다. 블로킹 호출이 그 스레드를 오래 잡으면 병렬 스트림 같은 다른 사용처까지 느려진다. 공용 풀의 병렬도가 1 이하로 잡힌 환경이라면 작업마다 새 스레드를 만들어 실행한다는 점도 운영 환경 설정을 볼 때 염두에 둘 만하다.

## 취소와 시간 제한의 한계
`cancel(true)`는 future를 `CancellationException`으로 완료시킬 뿐, 이미 실행 중인 작업 스레드를 인터럽트하지 않는다. `orTimeout`도 마찬가지로 기다림을 끝낼 뿐 뒤에서 도는 호출을 멈추지 않는다. 외부 호출 자체를 끊어야 한다면 HTTP 클라이언트나 드라이버의 타임아웃을 함께 설정해야 한다.

## 넘겨줄 때의 방어
future를 다른 모듈에 돌려주면 받은 쪽이 `complete`를 불러 결과를 바꿔 버릴 수 있다. 읽기만 허용하려면 `minimalCompletionStage()`로 `CompletionStage`만 노출하거나 `copy()`로 넘기는 방법이 있다.

## 다른 선택지
요청마다 독립 호출이 몇 개뿐이고 Java 21을 쓴다면, 가상 스레드에서 블로킹 코드를 그대로 쓰는 편이 읽기 쉬울 수 있다 (java/virtual-thread 카드). 단계 그래프가 복잡하고 부분 실패·대체 값 정책이 많을수록 CompletableFuture의 조합 API가 이점을 가진다.

## example

```java
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class StudyDashboard {

    record Member(long id, String nickname) { }
    record Dashboard(String nickname, int dueReviews, double accuracy) { }

    static Member loadMember(long id) { pause(200); return new Member(id, "민지"); }
    static int countDueReviews(long memberId) { pause(300); return 4; }
    static double quizAccuracy(long memberId) {
        pause(100);
        throw new IllegalStateException("통계 서버 응답 없음");
    }

    static void pause(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    public static void main(String[] args) {
        ExecutorService io = Executors.newFixedThreadPool(4);    // 기다리는 호출 전용 풀
        try {
            CompletableFuture<Member> member =
                    CompletableFuture.supplyAsync(() -> loadMember(7L), io);
            // 회원을 읽은 뒤에만 부를 수 있는 호출은 thenCompose로 잇는다
            CompletableFuture<Integer> due = member.thenCompose(
                    m -> CompletableFuture.supplyAsync(() -> countDueReviews(m.id()), io));
            // 회원과 상관없는 호출은 처음부터 함께 시작하고, 실패·지연에 대비한다
            CompletableFuture<Double> accuracy = CompletableFuture
                    .supplyAsync(() -> quizAccuracy(7L), io)
                    .exceptionally(ex -> -1.0)                    // 실패하면 "알 수 없음"
                    .completeOnTimeout(-1.0, 1, TimeUnit.SECONDS); // 1초 넘으면 같은 값

            CompletableFuture.allOf(member, due, accuracy).join(); // 한 번만 기다린다
            Dashboard d = new Dashboard(member.join().nickname(), due.join(), accuracy.join());
            System.out.println(d); // Dashboard[nickname=민지, dueReviews=4, accuracy=-1.0]

            String title = member.thenApply(m -> m.nickname() + "님의 학습 현황").join();
            System.out.println(title);
        } finally {
            io.shutdown();
        }
    }
}
```

---
name: CompletableFuture (비동기 조합)
category: java
difficulty: SENIOR
reference: https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/concurrent/CompletableFuture.html
---

## summary

CompletableFuture는 나중에 끝나는 작업의 결과를 나타내고, thenApply·thenCombine·allOf로 여러 비동기 작업을 이어 붙이거나 함께 기다린다.

## body

## 핵심
- `supplyAsync(작업, executor)`: 다른 스레드에서 작업을 시작한다.
- `thenApply`(결과 변환), `thenCompose`(이어지는 비동기 작업), `thenCombine`(두 결과 합치기), `allOf`(모두 기다리기).
- 정상이든 예외든 이 단계가 끝나면 결과와 예외를 함께 인자로 받는 함수(`handle`·`whenComplete`)를 걸어 실패를 다룰 수 있다. 예외만 받아 대체 값을 돌려주려면 `exceptionally`를 쓴다.
- `CompletionStage`의 메서드는 모두 CompletableFuture를 돌려주므로 단계를 계속 이어 붙일 수 있다.

## 주의
- executor를 지정하지 않으면 공용 ForkJoinPool을 쓴다. 블로킹 I/O(HTTP, DB)처럼 오래 붙잡는 작업에는 전용 스레드 풀을 넘기는 편이 안전하다.
- 서로 독립된 작업은 모두 시작해 둔 뒤 `allOf(c1, c2, c3).join()`으로 한 번에 기다린다. 작업마다 바로 `join()`을 부르기보다 모아서 마지막에 기다리는 편이 낫다.

## summary-beginner

CompletableFuture는 "다 되면 알려 줄게요"라는 진동벨 같은 거예요. 주문한 일이 끝나기를 기다리는 동안 다른 일을 하고, 끝나면 이어서 할 일을 미리 걸어 둘 수 있어요.

## summary-junior

`supplyAsync`·`runAsync`로 비동기 작업을 시작하고 `thenApply`·`thenCompose`·`thenCombine`으로 잇는다. 서로 독립된 여러 작업은 `allOf(c1, c2, c3).join()`으로 모두 끝날 때까지 기다린 뒤 다음으로 넘어간다.

## summary-senior

CompletableFuture는 `Future`와 `CompletionStage`를 함께 구현해 완료 신호와 의존 동작의 조합을 한 객체에 담는다. 그 대가로 의존 동작이 어느 스레드에서 실행될지는 호출 방식과 executor 선택에 달려 있다.

## body-beginner

카페에서 받는 진동벨을 떠올려 보세요. 주문하고 벨을 받으면 자리에서 다른 일을 하다가, 벨이 울리면 음료를 받으러 가죠. CompletableFuture도 오래 걸리는 작업을 맡겨 두고 "결과가 나오면 이걸 해 줘"라고 다음 일을 미리 연결해 두는 도구예요. 기다리는 동안 프로그램이 멈춰 있지 않아도 돼요. 여러 가게에 동시에 주문하고 모두 나오면 한 번에 받는 것처럼, 여러 작업을 묶어서 기다릴 수도 있어요.

## 용어
- 비동기: 일을 맡겨 두고 끝날 때까지 기다리지 않고 다음 일을 하는 방식이에요.
- 완료: 작업이 결과를 내고 끝난 상태예요. 실패해서 끝나는 경우는 "예외로 완료"라고 해요.
- executor: 작업을 실제로 실행해 줄 스레드들을 관리하는 일꾼 관리자예요.
- `join()`: 결과가 나올 때까지 기다렸다가 받는 메서드예요.

## 언제 보게 되나
- 서로 관계없는 작업 여러 개를 모두 끝낸 뒤에 다음 단계로 넘어가야 하는 코드에서 `allOf(c1, c2, c3).join()` 모양으로 보게 돼요.

## body-junior

## 핵심
- `supplyAsync(supplier)`는 값을 돌려주는 작업, `runAsync(runnable)`은 값 없는 작업을 비동기로 실행한다. executor를 주지 않으면 `ForkJoinPool.commonPool()`에서 돈다.
- `thenApply`는 결과를 변환하고, `thenCompose`는 결과로 다음 `CompletionStage`를 만드는 작업을 잇고, `thenCombine`은 다른 단계와 결과를 합친다.
- 결과와 예외를 함께 인자로 받는 함수(`handle`·`whenComplete`)를 걸면, 이 단계가 정상으로 끝나든 예외로 끝나든 그 함수가 실행된다. 예외일 때만 대체 값을 돌려주려면 `exceptionally`를 쓴다.
- `xxxAsync(..., executor)` 형태로 단계마다 실행할 executor를 지정할 수 있다.

## 순서
1. `allOf(c1, c2, c3)`는 주어진 작업이 모두 끝나야 완료되는 새 CompletableFuture를 돌려준다.
2. 하나라도 예외로 끝나면 `allOf` 결과도 그 예외를 cause로 담은 `CompletionException`으로 끝난다.
3. `allOf` 결과에는 각 작업의 값이 담기지 않으므로, 끝난 뒤 각 future를 따로 조회해 값을 꺼낸다.
- 그래서 흔한 모양은 작업을 모두 시작해 두고 `allOf(...).join()`으로 한 번 기다린 뒤 개별 결과를 모으는 것이다.

## 주의
- `get()`은 실패 시 `ExecutionException`을, `join()`은 `CompletionException`을 던진다. 실제 원인은 둘 다 cause에 있다.
- 여러 스레드가 동시에 `complete`·`completeExceptionally`·`cancel`을 시도하면 하나만 성공한다.
- `cancel`하면 아직 끝나지 않은 의존 future도 `CancellationException`을 cause로 한 `CompletionException`으로 끝난다.

## body-senior

CompletableFuture는 값을 직접 완료시키는 저수준 조작과 `CompletionStage`의 조합 API를 한 클래스에 모았다. 덕분에 콜백을 중첩하지 않고 단계를 이어 붙일 수 있지만, 실행 스레드에 대한 통제는 약해진다. async가 아닌 메서드로 건 의존 동작은 현재 future를 완료한 스레드나 완료 메서드를 부른 다른 호출자 스레드에서 실행될 수 있다.

executor 없이 부른 async 메서드는 공용 `ForkJoinPool.commonPool()`을 쓰고, 그 풀이 병렬도 2 이상을 지원하지 않으면 작업마다 새 스레드를 만든다. 무거운 동작이나 블로킹 작업은 executor를 명시한 async 메서드로 걸어 공용 풀과 나누는 편이 안전하다. 기본값을 바꾸려면 하위 클래스에서 `defaultExecutor()`를, 반환 타입을 맞추려면 `newIncompleteFuture()`를 오버라이드한다.

넘겨받은 쪽이 future를 스스로 완료시키지 못하게 막는 장치도 있다. `copy()`는 의존 동작은 걸 수 있지만 원본을 완료시키지 못하게 하는 방어적 복사이고, `minimalCompletionStage()`는 `CompletionStage`에 정의된 방식 외로는 쓸 수 없는 단계를 돌려준다. 하위 클래스에서 `obtrudeValue`·`obtrudeException`을 막는 방법도 있다.

시간 제한이 필요하면 지정 시간 안에 끝나지 않을 때 `TimeoutException`으로 완료시키는 메서드나 `delayedExecutor`를 쓴다. 이 클래스는 지연·타임아웃을 위해 데몬 스레드를 최대 하나 두지만, 그 스레드는 동작을 실행하지 않고 촉발·취소만 맡는다.

## example

```java
ExecutorService io = Executors.newFixedThreadPool(8);
```

```java
CompletableFuture<Profile> profile =
        CompletableFuture.supplyAsync(() -> profileClient.get(userId), io);
CompletableFuture<Stats> stats =
        CompletableFuture.supplyAsync(() -> statsClient.get(userId), io);
```

```java
Dashboard dashboard = profile
        .thenCombine(stats, Dashboard::new)
        .exceptionally(ex -> Dashboard.empty())
        .join();   // 두 호출을 동시에 보내고 마지막에 한 번 기다린다
```

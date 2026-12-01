-- 생성 파일, 직접 고치지 말 것.
-- 원본은 data/seed/concepts/<category>/<slug>.md 카드 파일이고 `node scripts/seed-build.mjs`로 다시 만든다.
-- CI가 `seed-build.mjs --check`로 원본과 같은지 확인하고, `seed-check.mjs`가 형식·예제를 검사한다 (K-3a).
--
-- 시드 개념 카드 (DS-05, WBS 2.5). 반복 마이그레이션이라 내용이 바뀌면 다시 적용된다.
--
-- 출처 규칙 (docs/산출물/09-데이터셋.md DS-01 카드 작성 규칙)
--   - 근거는 DS-01(split content) 공식 문서만 쓴다. 평가(eval) 저장소 코드는 쓰지 않는다.
--   - 본문은 팀이 직접 쓴다. 원문 번역·각색 금지. Oracle·Swagger·MDN은 링크만 건다.
--   - 예제 코드는 개념에 맞게 새로 쓴다. reference_url은 대표 출처 1개.
-- 주의
--   - name(UNIQUE) 기준 upsert라 id는 유지된다(찜·리뷰 FK 보존). 대신 카드 파일을 고치면
--     관리자(F-13)가 화면에서 수정한 시드 카드 내용이 카드 파일 내용으로 덮어써진다.
--   - status는 검수 전 초안(DRAFT)일 때만 파일 값으로 바꾼다(F-13 AC12). 새 카드와 AI가 먼저 초안으로
--     만든 이름은 파일의 PUBLISHED가 되고, 관리자가 정한 PUBLISHED·HIDDEN은 유지한다.
--     시드 카드를 내리려면 관리자 화면에서 숨긴다. (status 줄은 source보다 먼저 둔다: 기존 값을 본다)
--   - 카드 이름을 바꾸면 새 카드가 생긴다. 이름은 바꾸지 말고 필요하면 새 카드를 추가한다.
--   - 작은따옴표와 역슬래시는 생성기가 이스케이프한다 (MySQL 기본 모드에서 역슬래시는 이스케이프 문자).

INSERT INTO concepts (name, category, difficulty, summary, summary_beginner, summary_junior, summary_senior,
                      body, body_beginner, body_junior, body_senior, example_code, status, source, reference_url) VALUES

-- ───────────── java ─────────────

-- data/seed/concepts/java/completable-future.md
('CompletableFuture (비동기 조합)', 'java', 'SENIOR',
 'CompletableFuture는 나중에 끝나는 작업의 결과를 나타내고, thenApply·thenCombine·allOf로 여러 비동기 작업을 이어 붙이거나 함께 기다린다.',
 'CompletableFuture는 "다 되면 알려 줄게요"라는 진동벨 같은 거예요. 주문한 일이 끝나기를 기다리는 동안 다른 일을 하고, 끝나면 이어서 할 일을 미리 걸어 둘 수 있어요.', '`supplyAsync`·`runAsync`로 비동기 작업을 시작하고 `thenApply`·`thenCompose`·`thenCombine`으로 잇는다. 서로 독립된 여러 작업은 `allOf(c1, c2, c3).join()`으로 모두 끝날 때까지 기다린 뒤 다음으로 넘어간다.', 'CompletableFuture는 `Future`와 `CompletionStage`를 함께 구현해 완료 신호와 의존 동작의 조합을 한 객체에 담는다. 그 대가로 의존 동작이 어느 스레드에서 실행될지는 호출 방식과 executor 선택에 달려 있다.',
 '## 핵심
- `supplyAsync(작업, executor)`: 다른 스레드에서 작업을 시작한다.
- `thenApply`(결과 변환), `thenCompose`(이어지는 비동기 작업), `thenCombine`(두 결과 합치기), `allOf`(모두 기다리기).
- 정상이든 예외든 이 단계가 끝나면 결과와 예외를 함께 인자로 받는 함수(`handle`·`whenComplete`)를 걸어 실패를 다룰 수 있다. 예외만 받아 대체 값을 돌려주려면 `exceptionally`를 쓴다.
- `CompletionStage`의 메서드는 모두 CompletableFuture를 돌려주므로 단계를 계속 이어 붙일 수 있다.

## 주의
- executor를 지정하지 않으면 공용 ForkJoinPool을 쓴다. 블로킹 I/O(HTTP, DB)처럼 오래 붙잡는 작업에는 전용 스레드 풀을 넘기는 편이 안전하다.
- 서로 독립된 작업은 모두 시작해 둔 뒤 `allOf(c1, c2, c3).join()`으로 한 번에 기다린다. 작업마다 바로 `join()`을 부르기보다 모아서 마지막에 기다리는 편이 낫다.',
 '카페에서 받는 진동벨을 떠올려 보세요. 주문하고 벨을 받으면 자리에서 다른 일을 하다가, 벨이 울리면 음료를 받으러 가죠. CompletableFuture도 오래 걸리는 작업을 맡겨 두고 "결과가 나오면 이걸 해 줘"라고 다음 일을 미리 연결해 두는 도구예요. 기다리는 동안 프로그램이 멈춰 있지 않아도 돼요. 여러 가게에 동시에 주문하고 모두 나오면 한 번에 받는 것처럼, 여러 작업을 묶어서 기다릴 수도 있어요.

## 용어
- 비동기: 일을 맡겨 두고 끝날 때까지 기다리지 않고 다음 일을 하는 방식이에요.
- 완료: 작업이 결과를 내고 끝난 상태예요. 실패해서 끝나는 경우는 "예외로 완료"라고 해요.
- executor: 작업을 실제로 실행해 줄 스레드들을 관리하는 일꾼 관리자예요.
- `join()`: 결과가 나올 때까지 기다렸다가 받는 메서드예요.

## 언제 보게 되나
- 서로 관계없는 작업 여러 개를 모두 끝낸 뒤에 다음 단계로 넘어가야 하는 코드에서 `allOf(c1, c2, c3).join()` 모양으로 보게 돼요.', '## 핵심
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
- `cancel`하면 아직 끝나지 않은 의존 future도 `CancellationException`을 cause로 한 `CompletionException`으로 끝난다.', 'CompletableFuture는 값을 직접 완료시키는 저수준 조작과 `CompletionStage`의 조합 API를 한 클래스에 모았다. 덕분에 콜백을 중첩하지 않고 단계를 이어 붙일 수 있지만, 실행 스레드에 대한 통제는 약해진다. async가 아닌 메서드로 건 의존 동작은 현재 future를 완료한 스레드나 완료 메서드를 부른 다른 호출자 스레드에서 실행될 수 있다.

executor 없이 부른 async 메서드는 공용 `ForkJoinPool.commonPool()`을 쓰고, 그 풀이 병렬도 2 이상을 지원하지 않으면 작업마다 새 스레드를 만든다. 무거운 동작이나 블로킹 작업은 executor를 명시한 async 메서드로 걸어 공용 풀과 나누는 편이 안전하다. 기본값을 바꾸려면 하위 클래스에서 `defaultExecutor()`를, 반환 타입을 맞추려면 `newIncompleteFuture()`를 오버라이드한다.

넘겨받은 쪽이 future를 스스로 완료시키지 못하게 막는 장치도 있다. `copy()`는 의존 동작은 걸 수 있지만 원본을 완료시키지 못하게 하는 방어적 복사이고, `minimalCompletionStage()`는 `CompletionStage`에 정의된 방식 외로는 쓸 수 없는 단계를 돌려준다. 하위 클래스에서 `obtrudeValue`·`obtrudeException`을 막는 방법도 있다.

시간 제한이 필요하면 지정 시간 안에 끝나지 않을 때 `TimeoutException`으로 완료시키는 메서드나 `delayedExecutor`를 쓴다. 이 클래스는 지연·타임아웃을 위해 데몬 스레드를 최대 하나 두지만, 그 스레드는 동작을 실행하지 않고 촉발·취소만 맡는다.',
 'ExecutorService io = Executors.newFixedThreadPool(8);

CompletableFuture<Profile> profile =
        CompletableFuture.supplyAsync(() -> profileClient.get(userId), io);
CompletableFuture<Stats> stats =
        CompletableFuture.supplyAsync(() -> statsClient.get(userId), io);

Dashboard dashboard = profile
        .thenCombine(stats, Dashboard::new)
        .exceptionally(ex -> Dashboard.empty())
        .join();   // 두 호출을 동시에 보내고 마지막에 한 번 기다린다',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/concurrent/CompletableFuture.html'),

-- data/seed/concepts/java/enum.md
('enum 활용', 'java', 'JUNIOR',
 'enum은 정해진 상수 집합을 타입으로 만든다. enum 선언은 클래스를 정의하므로 상수 목록 외에 필드·생성자·메서드도 둘 수 있다.',
 'enum은 고를 수 있는 값이 정해진 목록을 하나의 타입으로 만든 거예요. 요일이나 동서남북처럼 정해진 보기 중 하나만 들어갈 수 있게 막아 줘요.', '`enum` 키워드로 상수 집합을 선언하면 클래스가 하나 정의된다. 상수마다 생성자 인자로 값을 주고 필드·메서드를 둘 수 있으며, 컴파일러가 선언 순서대로 배열을 돌려주는 static `values()`를 추가한다.', 'enum은 가능한 값이 컴파일 시점에 모두 정해진 집합을 클래스로 고정한다. 인스턴스를 직접 만들 수 없고 다른 클래스를 상속할 수 없는 대신, 값과 그 값에 딸린 데이터·동작을 한곳에 묶는다.',
 '## 핵심
- enum 타입 변수에는 미리 정해 둔 상수 중 하나만 들어갈 수 있다.
- 상수마다 값(HTTP 상태, 메시지, 점수)을 생성자로 넣어 둔다.
- `values()`로 전체 목록, `valueOf("JUNIOR")`로 문자열 변환.

## 언제 쓰나
방위, 요일, 메뉴 선택지, 명령줄 플래그처럼 가능한 값을 컴파일 시점에 모두 아는 고정된 상수 집합을 나타낼 때 쓴다.

## 주의
- 생성자는 package-private이나 private만 허용되어 `new`로 직접 만들 수 없다.
- 필드·메서드가 있으면 상수 목록을 본문 맨 앞에 두고 세미콜론으로 끝내야 한다.
- DB에 저장할 때는 선언 순서에 기대기보다 상수 이름으로 저장하는 편이 안전하다.',
 '자판기 버튼을 떠올려 보세요. 버튼에 적힌 음료만 고를 수 있고 없는 음료를 누를 수는 없어요. enum도 마찬가지로 미리 정해 둔 값 중 하나만 변수에 넣을 수 있게 해요. 방위라면 NORTH·SOUTH·EAST·WEST, 요일이라면 SUNDAY부터 SATURDAY까지가 그 보기예요.

## 용어
- 상수: enum의 각 항목(`MONDAY`, `FRIDAY` 등)처럼 미리 정해 둔 값이에요.
- 대문자 이름: 상수라서 enum 항목 이름은 보통 대문자로 써요.
- 필드·메서드: enum도 클래스라서 값을 담는 변수(필드)와 동작(메서드)을 가질 수 있어요.

## 언제 보게 되나
- 요일, 방향, 메뉴의 선택지, 명령줄 옵션처럼 가능한 값을 미리 다 아는 경우에 써요.
- enum 값을 `switch`에 넣고 `case MONDAY:`처럼 상수마다 다르게 처리하는 코드에서도 보게 돼요.', '## 핵심
- `public enum Day { SUNDAY, MONDAY, ... }`처럼 선언하며, 이 선언 자체가 클래스(enum 타입)를 정의한다.
- 본문에 필드·생성자·메서드를 둘 수 있다. `MERCURY(3.303e+23, 2.4397e6)`처럼 상수 옆 괄호 값이 생성자로 전달된다.
- 컴파일러가 static `values()`를 자동으로 넣어 준다. 선언 순서대로 모든 상수를 배열로 돌려주므로 for-each로 순회할 때 쓴다.
- enum 값은 `switch`의 `case MONDAY:`처럼 상수 이름으로 분기할 수 있다.

## 순서
1. 상수 목록을 본문 맨 앞에 먼저 쓴다. 필드나 메서드보다 앞서야 한다.
2. 필드·메서드가 뒤따르면 상수 목록 끝에 세미콜론을 붙인다.
3. 그다음 필드, 생성자, 메서드를 선언한다. 상수는 enum이 만들어질 때 이 생성자로 자동 생성된다.

## 주의
- 생성자는 package-private이나 private만 허용된다. `new Planet(...)`처럼 직접 호출할 수 없다.
- 모든 enum은 암묵적으로 `java.lang.Enum`을 상속하므로 `extends`로 다른 클래스를 상속할 수 없다.', 'enum이 단순 정수 상수가 아니라 클래스라는 점이 설계의 핵심이다. 상수 하나하나가 그 타입의 인스턴스이고, 생성자를 외부에서 부를 수 없으므로 인스턴스 집합이 선언에 적힌 것으로 고정된다. 그 덕분에 행성마다 질량·반지름을 필드로 두고 계산 메서드를 붙이는 식으로, 값과 동작을 흩어진 분기 대신 한 타입에 모을 수 있다.

포기한 것은 상속이다. 모든 enum이 이미 `java.lang.Enum`을 확장하고 자바 클래스는 부모를 하나만 가질 수 있어서, 공통 부모 클래스로 enum 여러 개를 묶을 수 없다.

고르는 기준은 가능한 값을 컴파일 시점에 모두 아느냐다. 메뉴 선택지나 명령줄 플래그처럼 가능한 값을 모두 아는 고정된 집합이면 enum이 맞다. 운영 중에 항목이 늘어나는 집합이라면 enum보다 데이터로 두는 편이 낫다.

이 튜토리얼은 JDK 8을 기준으로 쓰였고, 예제의 분기도 `case`와 `break`를 쓰는 `switch` 문이다. 예제처럼 `default`로 나머지 요일을 한꺼번에 처리할 수도 있지만, 상수가 늘어날 수 있다면 분기마다 처리할 상수를 적어 두는 편이 안전하다.',
 'public enum ErrorCode {
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다"),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 가입된 이메일입니다");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus status() { return status; }
    public String message() { return message; }
}

throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/tutorial/java/javaOO/enum.html'),

-- data/seed/concepts/java/exception-custom.md
('예외 처리와 커스텀 예외', 'java', 'BEGINNER',
 '예외는 정상 흐름을 벗어난 상황을 호출한 쪽에 알리는 방법이다. try-catch로 처리하거나 위로 던지고, 의미가 분명한 커스텀 예외로 원인을 드러낸다.',
 '예외는 프로그램이 "여기서 더는 정상적으로 못 가요"라고 손을 드는 신호예요. 손을 든 곳에서 멈추고, 그 신호를 받아 처리할 준비가 된 곳으로 바로 건너뛰어요.', '예외는 `Throwable`이나 그 하위 클래스의 인스턴스다. `throw`로 던지면 가장 가까운 `try` 문의 `catch`가 받고, checked 예외는 처리하거나 `throws` 절에 적어야 컴파일된다.', 'checked 예외는 `throws` 절을 메서드 계약의 일부로 만들어 처리 누락을 컴파일 시점에 줄인다. 그 대가로 계약이 시그니처·오버라이딩·람다까지 퍼지며, unchecked 예외는 이 검사에서 빠진다.',
 '## 핵심
- checked 예외(`Exception` 계열)는 컴파일러가 처리를 강제하고, unchecked 예외(`RuntimeException` 계열)는 강제하지 않는다.
- 스프링 애플리케이션은 보통 `RuntimeException`을 상속한 비즈니스 예외를 만들고, 전역 핸들러가 응답으로 바꾼다.

## 주의
- `catch (Exception e) {}`처럼 예외를 삼키면 문제가 조용히 사라진다. 최소한 로그를 남기거나 다시 던진다.
- 다시 던질 때는 원래 예외를 cause로 넘겨야 스택 트레이스가 이어진다.',
 '놀이공원 비상 버튼을 떠올려 보세요. 놀이기구에 문제가 생기면 누군가 버튼을 누르고, 운행은 그 자리에서 멈춘 채 안전 요원에게 연락이 가요. 예외도 똑같아요. 코드 실행 중 문제가 생기면 예외 객체가 만들어지고, 다음 줄로 가지 않고 그 예외를 받아 줄 `catch` 블록으로 곧장 이동해요. 예외 객체에는 무슨 문제인지 적은 메시지가 담겨 있어요.

## 용어
- `try`·`catch`: `try` 안의 코드를 실행하다 예외가 나면 `catch`가 받아서 처리해요.
- `finally`: 예외가 나서 빠져나가는 중에도 실행되는 정리 블록이에요.
- checked 예외: 컴파일러가 "처리하거나 넘긴다고 적어 두세요"라고 확인하는 예외예요.
- unchecked 예외: `RuntimeException` 계열처럼 컴파일러가 확인하지 않는 예외예요.
- 커스텀 예외: `class TestException extends Exception`처럼 직접 이름 지어 만든 예외 클래스예요.

## 언제 보게 되나
- AI가 만든 백엔드 코드에서 `UserNotFoundException` 같은 이름의 예외를 만들어 던지는 모습을 자주 봐요.
- 파일이나 네트워크를 다루는 코드에서 `IOException`을 처리하라는 컴파일 오류를 만나게 돼요.', '## 핵심
- 예외 클래스는 `Throwable`과 그 하위 클래스 전부다. unchecked는 `RuntimeException`·`Error`와 그 하위 클래스, 나머지는 모두 checked다.
- 메서드·생성자에서 checked 예외가 나올 수 있으면 `throws` 절에 그 클래스나 상위 클래스를 적어야 한다.
- 커스텀 예외는 기존 예외 클래스를 상속해 만들고 `super(s)`로 메시지를 넘긴다. 받는 쪽은 `getMessage()`로 읽는다.

## 순서
1. 예외가 던져지면 그 지점부터 바깥으로, 호출한 쪽까지 거슬러 올라가며 처리할 수 있는 가장 가까운 `catch`를 찾는다.
2. `catch`가 받을 수 있는지는 던져진 객체의 클래스가 선언 타입과 같거나 그 하위 클래스인지로 판단한다.
3. `try`나 `catch` 블록이 비정상 종료되면, 맞는 `catch`를 끝내 못 찾더라도 전파되는 도중 `finally`가 실행된다.
- 그래서 `catch`는 좁은 타입부터 넓은 타입 순으로 쓴다. 앞의 `catch`가 상위 클래스를 이미 받으면 뒤의 하위 클래스 `catch`는 컴파일 오류다.

## 주의
- `catch (Foo f)` 뒤에 `catch (Bar | SubclassOfFoo e)`처럼 이미 잡힌 타입을 multi-catch에 넣으면 컴파일 오류다.
- `try` 블록이 던질 수 없는 checked 예외를 `catch`하면 컴파일 오류다. `Exception`과 그 상위 클래스는 예외다.
- 람다 본문에서 checked 예외를 던지려면 대상 함수형 인터페이스의 메서드가 `throws`로 선언해 두어야 한다.', 'checked 예외의 의도는 처리되지 않는 예외를 줄이는 것이다. `throws` 절에 적힌 checked 예외는 구현자와 사용자 사이 계약의 일부가 되고, 컴파일러가 처리기의 존재를 검사한다. 명세는 이 검사를 활용하려면 새 예외 클래스 대부분을 `RuntimeException`이 아닌 `Exception` 하위의 checked 예외로 정의하는 것이 일반적이라고 설명한다.

대가는 계약이 퍼진다는 점이다. 오버라이딩 메서드는 원래 메서드가 허용하지 않은 checked 예외를 던질 수 없고, 인터페이스 여러 개를 함께 구현하면 모든 선언과 호환되어야 한다. 람다 본문도 대상 함수형 타입의 `throws`에 묶인다. 그래서 프레임워크가 예외를 한곳에서 처리하는 구조라면 unchecked 예외를 택하는 팀이 많다. unchecked 예외는 컴파일 시점 검사에서 빠지므로, 대신 문서와 테스트로 계약을 보완해야 한다.

`Error`를 `Exception`과 다른 가지에 둔 것도 의도된 설계다. `catch (Exception e)`로 복구 가능한 예외는 모두 잡되 보통 복구할 수 없는 오류는 잡지 않게 하려는 것이다. 반대로 `Throwable`을 잡으면 이 구분이 무너진다.

인스턴스 초기화 블록이 checked 예외를 던질 수 있다면, 이름 있는 클래스는 명시적 생성자마다 `throws`를 적어야 한다. 정적 초기화 블록은 checked 예외를 아예 던질 수 없으니, 그런 초기화는 생성자나 팩토리 메서드로 옮기는 편이 낫다.',
 'public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}

public User findUser(long id) {
    User user = userMapper.findById(id);
    if (user == null) {
        throw new NotFoundException("회원이 없습니다: " + id);
    }
    return user;
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/specs/jls/se21/html/jls-11.html'),

-- data/seed/concepts/java/generics.md
('제네릭', 'java', 'JUNIOR',
 '제네릭 클래스·인터페이스는 타입 파라미터를 가지며, `List<String>`처럼 타입 인자를 붙이면 특정 매개변수화를 나타내는 매개변수화 타입이 된다. 타입 인자는 타입 파라미터의 경계에 적힌 타입의 하위 타입이어야 한다.',
 '제네릭은 상자에 "이 상자에는 문자열만 넣어요" 같은 이름표를 붙이는 문법이에요. 이름표와 다른 것을 넣으려 하면 실행하기 전에 컴파일러가 알려 줘요.', '제네릭 클래스·인터페이스 `C`에 타입 인자를 붙인 `C<T1,...,Tn>`이 매개변수화 타입이다. `<T extends C & I>`처럼 경계를 두고, `Collection<?>` 같은 와일드카드로 여러 매개변수화를 함께 받는다.', '제네릭 타입 검사는 컴파일 시점에 이뤄지고 타입 변수는 소거된다. 로 타입과 함께 쓰는 레거시 코드와 호환되는 대신, unchecked 경고를 무시하면 힙 오염이 생겨 실행 중에야 드러날 수 있다.',
 '## 핵심
- `class Cell<E>`처럼 제네릭 클래스는 타입 파라미터를 갖고, `Cell<String>`·`Pair<String,Integer>`처럼 타입 인자를 채우면 매개변수화 타입이 된다.
- `class MiscMath<T extends Number>`처럼 경계를 두면 타입 인자는 `Number`의 하위 타입이어야 한다.
- 와일드카드: `Collection<?>` 매개변수는 `Collection<String>`도 받고, 원소는 `for (Object o : c)`처럼 `Object`로 꺼낸다.
- 다이아몬드 `new ArrayList<>()`로 오른쪽 타입을 생략한다.

## 주의
- `List l = new ArrayList<Number>();`처럼 꺾쇠 없는 로 타입을 `List<String>`에 대입해도 오류가 아니라 unchecked 경고만 난다.
- 제네릭 가변 인자 배열에 다른 타입의 리스트가 들어가면(힙 오염) 넣은 줄이 아니라 값을 꺼내는 줄에서 `ClassCastException`이 난다.',
 '이삿짐 상자에 "책", "그릇" 같은 이름표를 붙여 두는 것을 떠올려 보세요. 제네릭도 `Cell<String>`처럼 클래스 이름 뒤 꺾쇠 안에 실제 타입을 적어, 그 칸에 무엇이 들어갈지 정해 두는 방법이에요. 이렇게 적어 두면 문자열 리스트에 숫자를 넣으려 할 때 컴파일러가 미리 막아 주고, 꺼낼 때도 무엇이 나올지 알 수 있어요.

## 용어
- 타입 파라미터: `class Cell<E>`의 `E`처럼 나중에 실제 타입으로 채울 자리예요.
- 타입 인자: `Cell<String>`의 `String`처럼 그 자리에 실제로 넣은 타입이에요.
- 와일드카드(`?`): "어떤 타입이든 괜찮아요"를 뜻하는 물음표예요.
- 로 타입: `Cell`처럼 꺾쇠 없이 쓴 이름이에요. 이름표를 뗀 상자라서 검사가 약해져요.

## 언제 보게 되나
- `new ArrayList<Number>()`처럼 컬렉션 객체를 만드는 코드에서 꺾쇠 안의 타입으로 보게 돼요.
- 꺾쇠 없이 쓴 로 타입 변수에 값을 넣으면 컴파일러가 "unchecked" 경고를 띄워요.', '## 핵심
- 매개변수화 타입은 `C<T1,...,Tn>` 꼴이다. `Pair<String,Integer>`처럼 타입 인자 목록에 여러 타입을 줄 수 있다.
- 와일드카드 `Collection<?>`를 매개변수로 두면 `Collection<String>` 등 어떤 매개변수화든 받을 수 있다. 원소는 `for (Object o : c)`처럼 `Object`로 꺼낸다.
- 경계 `<T extends C & I>`를 두면 `t`에서 `C`와 `I`의 멤버를 호출할 수 있다.
- 제네릭 클래스 인스턴스를 만들 때는 `new ArrayList<Number>()`처럼 타입 인자를 준다.

## 순서
1. `static void m(List<String>... stringLists)`는 부르는 곳마다 unchecked 경고가 붙는다. 호출이 원소 타입이 non-reifiable인 `List<String>` 배열을 만드는 것으로 취급되기 때문이다.
2. 메서드 안에서 그 배열을 `Object[]`로 받아 `List<Integer>`를 넣는 줄에서 힙 오염이 생기지만, 이 줄에는 경고가 없다.
3. 실행 중 `ClassCastException`은 나중에 `stringLists[0].get(0)`으로 꺼내는 줄에서 난다.

## 주의
- 로 타입 `Cell x = new Cell<String>("abc");`에서 `x.get()`은 `Object`가 되고 `x.set("def")`는 unchecked 경고를 낸다.
- `List l = new ArrayList<Number>(); List<String> ls = l;`도 unchecked 경고로만 끝난다.', '타입 변수는 소거되어 경계의 첫 타입으로 남고, `getClass()`가 `Class<? extends |T|>`처럼 소거된 타입을 돌려주는 것도 그 결과다.

로 타입을 쓰면 멤버 타입도 소거되어 `rw.iterator()`를 `Iterator<String>`에 받는 줄에 unchecked 경고가 붙는다. 반면 소거해도 자기 자신인 비제네릭 부모에게서 물려받은 `myNumbers()`는 반환 타입이 소거되지 않아 경고 없이 `Collection<Number>`에 대입된다.

힙 오염은 `List<String>`을 가리켜야 할 배열 원소가 `List<Integer>`를 가리키게 되는 상황이고, 예외는 오염이 일어난 줄이 아니라 값을 꺼내는 줄에서 `ClassCastException`으로 난다. `Object[]` 같은 공통 상위 타입과 `List<String>[]` 같은 non-reifiable 타입이 함께 있으면 이 오염을 검출할 방법이 없다. 배열을 원소가 로 타입인 `Collection[]` 변수로 받아도 경고 없이 컴파일되면서 같은 오염이 생길 수 있다.

본문이 가변 인자에 대해 타입 안전하다면 `@SafeVarargs`로 호출부 경고를 끌 수 있지만, 오염을 일으키는 본문에 붙이는 것은 전혀 적절하지 않다. 원소 타입을 가리지 않는 메서드라면 로 타입 대신 `printCollection(Collection<?> c)`처럼 와일드카드 매개변수를 둔다. 새 코드에서는 unchecked 경고를 끄기보다 원인을 찾아 고치는 습관을 들이는 편이 낫다.',
 'public record PageResponse<T>(List<T> items, long total, int page, int size) {

    public <R> PageResponse<R> map(Function<T, R> mapper) {
        return new PageResponse<>(items.stream().map(mapper).toList(), total, page, size);
    }
}

PageResponse<User> users = userService.findPage(page);
PageResponse<UserResponse> body = users.map(UserResponse::from);',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/specs/jls/se21/html/jls-4.html'),

-- data/seed/concepts/java/immutable-collections.md
('컬렉션과 불변 컬렉션 (List·Set·Map)', 'java', 'BEGINNER',
 'List는 순서가 있는 목록, Set은 중복 없는 집합, Map은 키-값 쌍이다. Java 9부터 List.of·Set.of·Map.of로 수정할 수 없는 컬렉션을 간단히 만든다.',
 '불변 컬렉션은 한 번 채우면 더하거나 빼거나 바꿀 수 없는 목록이에요. 코팅한 메뉴판처럼, 만든 뒤로는 누가 손대도 내용이 그대로예요.', '`List.of`·`Set.of`·`Map.of`·`Map.ofEntries`는 수정할 수 없는 컬렉션을 만들고, `List.copyOf`·`Set.copyOf`·`Map.copyOf`는 기존 컬렉션의 수정 불가 스냅숏을 만든다. 수정하려 하면 `UnsupportedOperationException`이 난다.', '불변 컬렉션은 원본 변경과의 격리, 적은 힙 사용을 얻는 대신 원소 하나를 바꿀 때마다 전체를 복사해야 한다. 자주 바뀌는 데이터에는 수정 가능한 컬렉션이 맞다.',
 '## 핵심
- 구현체 선택: 대부분 `ArrayList`, `HashSet`, `HashMap`. 넣은 순서가 필요하면 `LinkedHashMap`, 정렬이 필요하면 `TreeMap`.
- 변수 타입은 인터페이스(`List`, `Map`)로 선언한다.
- `List.of(...)`, `Map.of(...)`, `List.copyOf(...)`: 불변 컬렉션. 수정하면 `UnsupportedOperationException`.
- `map.getOrDefault`, `computeIfAbsent`, `merge`로 "없으면 넣기"를 짧게 쓴다.

## 주의
- `List.of`·`Map.of`는 null을 넣을 수 없다.
- `Map.of`는 순서를 보장하지 않는다. 화면 출력 순서가 중요하면 `LinkedHashMap`을 쓴다.
- 반복문으로 순회하면서 같은 컬렉션에서 삭제하면 `ConcurrentModificationException`이 난다. `removeIf`를 쓴다.',
 '코팅된 식당 메뉴판을 떠올려 보세요. 한 번 인쇄해서 코팅하면 펜으로 고칠 수 없으니, 누가 보든 같은 내용이에요. 불변 컬렉션도 이렇게 만든 뒤에는 원소를 넣거나 빼거나 바꿀 수 없어요. 프로그램 여러 곳이 같은 목록을 나눠 써도 누군가 몰래 바꿀 걱정이 없어요.

## 용어
- 컬렉션: 여러 값을 모아 담는 자료 구조예요. `List`는 순서가 있고 중복을 허용하는 목록, `Set`은 중복 없는 집합, `Map`은 키와 값의 짝이에요.
- 수정 불가(unmodifiable): 원소를 추가·삭제·교체할 수 없는 상태예요.
- 스냅숏: 어느 순간의 내용을 그대로 찍어 둔 복사본이에요.

## 언제 보게 되나
- 설정 파일에서 읽어 프로그램 시작 때 한 번 채우는 목록에 잘 맞아요.
- AI가 만든 코드에서 `List.of("a", "b")`처럼 짧은 고정 목록을 만들거나, 응답 객체에 목록을 담기 전에 `List.copyOf`로 복사하는 모습을 보게 돼요.', '## 핵심
- `List.of(e1, e2, ...)`, `Set.of(...)`, `Map.of(k1, v1, ...)`로 만든다. 고정 인자 형태는 10개(맵은 10쌍)까지이고, 더 많으면 가변 인자 형태나 `Map.ofEntries(entry(k, v), ...)`를 쓴다.
- 이 컬렉션들은 null 원소를 허용하지 않는다. 맵은 키와 값 모두 null을 쓸 수 없다.
- `Set.of`에 중복 원소, `Map.of`에 중복 키를 넣으면 `IllegalArgumentException`이 난다.
- 스트림 결과를 불변으로 보장하려면 `Collectors.toUnmodifiableSet`·`toUnmodifiableMap` 같은 `toUnmodifiable-` 컬렉터를 쓴다. `toList`·`toSet`·`toMap`은 수정 가능 여부를 보장하지 않는다.

## 순서
1. 원소를 모으는 동안은 `ArrayList` 같은 수정 가능한 컬렉션에 `addAll`로 채운다.
2. 다 모았으면 `List.copyOf(list)`로 한 번에 스냅숏을 만든다.
- 이 순서가 맞는 이유는 수정은 제자리에서 하는 편이 싸고, 불변 컬렉션에 원소 하나를 더하려면 전체를 복사해야 하기 때문이다.

## 주의
- `Set.of`·`Map.of`의 순회 순서는 일부러 무작위이고 JVM을 실행할 때마다 다를 수 있다. 순서에 기대는 코드는 디버깅하기 어려운 문제를 만든다.
- `toUnmodifiableMap(keyMapper, valueMapper)`는 키가 겹치면 `IllegalStateException`을 던진다. 중복 키가 가능하면 `mergeFunction`을 받는 오버로드를 쓴다.
- `Set.copyOf`로 중복이 있는 `List`를 복사하면 예외 없이 중복 중 임의의 하나만 남는다.', '불변 컬렉션의 핵심 가치는 격리다. `copyOf`로 만든 사본은 원본에 원소가 더해지거나 빠져도 영향을 받지 않는다. 원본이 이미 수정 불가라면 `copyOf`는 복사하지 않고 원본 참조를 그대로 돌려주는데, 바뀔 수 없는 것을 복사할 이유가 없기 때문이다.

자주 헷갈리는 대안이 `Collections.unmodifiableList`다. 이것은 뷰일 뿐이라 뷰를 통해 직접 고칠 수는 없지만, 원본 리스트를 고치면 아무 오류 없이 뷰에도 그대로 보인다. 그러니 진짜 불변이 아니다. 외부에 넘기는 값을 보호하려면 뷰가 아니라 `List.copyOf`가 맞다.

어느 쪽이든 원소 자체가 가변이면 격리는 얕다. `List.of(list1, list1)`처럼 가변 리스트를 담은 불변 리스트는 `add`를 막아도, `list1`을 고치면 내용이 바뀐 것처럼 보인다. 깊은 불변이 필요하면 원소도 불변 타입으로 만든다.

성능 면에서는 구현 클래스가 정적 팩토리 뒤에 숨은 private 클래스이고, 크기에 따라 필드 기반이나 배열 기반의 압축된 배치를 고른다. 그래서 `HashSet`을 `unmodifiableSet`으로 감쌀 때보다 고정 오버헤드와 원소당 힙 사용이 적다. 반대로 프로그램 내내 원소가 바뀌는 데이터라면 매번 전체 복사가 필요해 감당하기 어려운 비용이 되므로 수정 가능한 컬렉션을 쓴다.',
 'List<String> levels = List.of("BEGINNER", "JUNIOR", "SENIOR");   // 불변

Map<String, List<Concept>> byCategory = new HashMap<>();
for (Concept c : concepts) {
    byCategory.computeIfAbsent(c.category(), k -> new ArrayList<>()).add(c);
}

Map<String, Integer> wrongCount = new HashMap<>();
wrongCount.merge(conceptName, 1, Integer::sum);   // 없으면 1, 있으면 +1

concepts.removeIf(c -> c.status() == Status.HIDDEN);',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/core/creating-immutable-lists-sets-and-maps.html'),

-- data/seed/concepts/java/interface-polymorphism.md
('인터페이스와 다형성', 'java', 'BEGINNER',
 '인터페이스는 "무엇을 할 수 있는가"만 약속하고, 실제 동작은 구현 클래스가 정한다. 구현이 서로 크게 달라도 같은 인터페이스를 지키면, 호출하는 쪽은 인터페이스의 메서드만으로 어느 구현이든 부를 수 있다.',
 '인터페이스는 "이런 기능을 이런 모양으로 제공하겠다"는 약속서예요. 약속만 지키면 누가 어떻게 만들었든 같은 방법으로 쓸 수 있어요.', '`interface`는 메서드 시그니처·상수·default·static 메서드를 담는 참조 타입이다. 클래스가 `implements`로 구현하며 선언된 메서드마다 본문을 채워야 하고, 인터페이스 자체는 `new`로 만들 수 없다.', '인터페이스는 호출하는 쪽과 구현하는 쪽이 서로의 코드를 몰라도 되게 하는 계약이다. 그 대가로 구현은 언제든 고칠 수 있어도, 공개한 인터페이스 자체는 계속 지켜야 한다.',
 '## 핵심
- 인터페이스는 메서드 시그니처(약속)만 정의하고, 클래스가 `implements`로 그 약속을 지킨다.
- 호출하는 쪽은 인터페이스 타입만 알면 되므로 구현을 바꿔도 코드를 고치지 않는다.
- 인터페이스에는 상수, 메서드 시그니처, default 메서드, static 메서드, 중첩 타입만 둘 수 있고, 본문은 default·static 메서드에만 있다.
- 회사가 구현 클래스는 숨긴 채 인터페이스만 고객에게 공개하는 API 형태로도 쓴다.

## 주의
- 호출하는 쪽에서는 구현 클래스 타입을 직접 쓰기보다 인터페이스 타입으로 받는 편이 낫다.
- 구현은 원래 인터페이스를 계속 지키는 동안에만 자유롭게 고칠 수 있다.',
 '전기 콘센트를 떠올려 보세요. 콘센트 모양이라는 약속만 지키면 어느 회사가 만든 드라이기든 꽂아 쓸 수 있어요. 인터페이스도 같은 역할을 해요. "이 이름의 메서드를 이런 입력으로 부르면 이런 결과를 준다"고 약속만 정해 두고, 실제 동작은 클래스가 각자 만들어요. 쓰는 쪽은 약속만 보고 코드를 짜면 되니까, 만드는 쪽이 속을 바꿔도 영향을 덜 받아요.

## 용어
- 시그니처: `int signalTurn(Direction direction, boolean signalOn);`처럼 본문 없이 적은 메서드 머리예요. 인터페이스에서는 중괄호 없이 세미콜론으로 끝나요.
- 구현(`implements`): 클래스가 인터페이스의 약속을 실제 코드로 채우는 것이에요.
- 인터페이스 사용자(클라이언트): 인터페이스에 적힌 메서드를 불러 쓰는 쪽이에요. 로봇 자동차 예에서는 주행 시스템 회사가 여기에 해당해요.

## 언제 보게 되나
- 구현 클래스가 여러 개 있고, 쓰는 쪽이 그중 무엇이든 같은 메서드로 부르는 코드에서 보게 돼요.
- 다른 팀이나 외부 라이브러리와 기능을 주고받는 경계에서도 자주 쓰여요.', '## 핵심
- 인터페이스에는 상수, 메서드 시그니처, default 메서드, static 메서드, 중첩 타입만 둘 수 있다. 메서드 본문은 default·static 메서드에만 있다.
- 인터페이스는 인스턴스로 만들 수 없다. 클래스가 구현하거나 다른 인터페이스가 확장할 수만 있다.
- 인스턴스를 만들 수 있는 클래스가 인터페이스를 구현하면, 선언된 메서드마다 본문을 제공해야 한다.

## 순서
1. 인터페이스 정의는 새 클래스를 만드는 것과 비슷하며, 메서드 시그니처를 나열한다. `int signalTurn(Direction direction, boolean signalOn);`처럼 본문 없이 세미콜론으로 끝낸다.
2. 구현 클래스가 `implements OperateCar`를 선언하고 각 메서드의 본문을 채운다. 인터페이스 사용자에게 보이지 않는 보조 클래스 같은 다른 멤버도 둘 수 있다.
3. 호출하는 쪽은 인터페이스에 정의된 시그니처와 반환 타입만 보고 메서드를 부른다.
- 이 순서인 이유는 각 그룹이 상대 코드가 어떻게 쓰였는지 모른 채 자기 코드를 쓰려면, 함께 따를 계약이 먼저 공개되어 있어야 하기 때문이다.

## 주의
- 인터페이스의 메서드 시그니처에는 중괄호를 붙이지 않는다. 본문은 default·static 메서드에만 쓸 수 있다.
- 구현 클래스에서 메서드 하나라도 빠뜨리면 그 클래스는 인스턴스를 만들 수 없다.', '인터페이스의 목적은 서로 다른 그룹이 상대의 구현을 모른 채 각자 코드를 쓰게 하는 것이다. 자동차 제조사와 주행 시스템 회사가 공개된 인터페이스 하나에만 의존하면, 제조사는 그 인터페이스를 지키는 한 구현을 언제든 고칠 수 있다. 그래서 인터페이스는 내부 구현을 숨긴 채 공개하는 API 역할도 한다.

대가는 고객이 의존해 온 원래 인터페이스를 계속 구현해야 한다는 점이다. 따라서 공개 범위가 넓은 인터페이스일수록 처음에 작고 신중하게 정하는 편이 낫다.

서로 다른 그룹이 상대 구현을 모른 채 함께 써야 하는 기능이라면 인터페이스로 분리하는 편이 낫다. 반대로 구현이 하나뿐이고 바깥에 공개하지 않는 코드라면 굳이 나누지 않아도 된다. 공통 구현까지 물려줘야 한다면 같은 단원의 Abstract Methods and Classes 절과 비교해 보고 고르는 편이 좋다.',
 'public interface Notifier {
    void send(String to, String message);

    default boolean supports(String channel) {   // Java 8+ 기본 구현
        return false;
    }
}

@Component
public class EmailNotifier implements Notifier {
    public void send(String to, String message) { /* 메일 발송 */ }

    @Override
    public boolean supports(String channel) { return "EMAIL".equals(channel); }
}

@Service
public class NotificationService {
    private final List<Notifier> notifiers;      // 구현 빈이 모두 주입된다

    public NotificationService(List<Notifier> notifiers) {
        this.notifiers = notifiers;
    }

    public void notify(String channel, String to, String message) {
        notifiers.stream()
                .filter(n -> n.supports(channel))
                .findFirst()
                .orElseThrow()
                .send(to, message);
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/tutorial/java/IandI/createinterface.html'),

-- data/seed/concepts/java/java-time.md
('날짜와 시간 API (java.time)', 'java', 'BEGINNER',
 'java.time(Java 8+)은 LocalDate·LocalDateTime·Instant·Duration 같은 불변 타입으로 날짜와 시간을 다룬다. 예전 Date·Calendar의 문제(가변, 0부터 시작하는 월)를 해결했다.',
 'java.time은 날짜, 시각, 기간을 다루는 자바의 도구 상자예요. "생일", "가게 여는 시각", "2주 뒤"처럼 쓰임새마다 알맞은 타입이 따로 있어요.', '`java.time` 패키지는 `Instant`·`LocalDate`·`LocalTime`·`LocalDateTime`·`ZonedDateTime`을 중심으로 날짜·시간을 다룬다. 모든 클래스가 불변이라 `plusWeeks`·`with` 같은 메서드는 새 객체를 돌려준다.', 'java.time은 날짜·시간·날짜시간·오프셋·시간대를 별도 타입으로 나눠 타입 안전성을 얻었다. 완전한 순수성 대신 클래스 수를 줄이는 실용적 타협을 택했고, 기본 클래스는 ISO 달력만 지원한다.',
 '## 핵심
- `LocalDate`(날짜), `LocalDateTime`(날짜+시간, 시간대 없음), `ZonedDateTime`(시간대 포함), `Instant`(UTC 기준 시점).
- `Duration`(초·나노초 간격), `Period`(년·월·일 간격).
- 모든 타입이 불변이다. `plusDays(1)`은 새 객체를 돌려준다.
- 스프링·Jackson·MyBatis 모두 java.time을 바로 지원한다. MySQL `DATETIME` ↔ `LocalDateTime`, `DATE` ↔ `LocalDate`.

## 주의
- `LocalDateTime.now()`는 서버 시간대를 따른다. 서버·DB·JVM 시간대(예: Asia/Seoul)를 맞춰 두지 않으면 9시간 차이 버그가 난다.
- 테스트에서 현재 시각에 의존하면 결과가 날마다 달라진다. `Clock`을 주입받아 고정한다.
- `plusDays` 결과를 변수에 다시 담지 않으면 아무 일도 일어나지 않는다.',
 '달력과 시계, 그리고 세계 시계를 떠올려 보세요. 생일을 적을 때는 달력만 있으면 되고, 가게 문 여는 시각은 시계만 있으면 되죠. 다른 나라 사람과 약속을 잡을 때만 세계 시계가 필요해요. java.time도 이렇게 필요한 만큼만 담는 타입을 따로 줘요. 날짜만 필요하면 `LocalDate`, 시각만 필요하면 `LocalTime`, 둘 다 필요하면 `LocalDateTime`을 써요.

## 용어
- 불변: 한 번 만든 날짜 객체는 바뀌지 않아요. 하루를 더하면 새 날짜 객체가 생겨요.
- 시간대(time-zone): ''Europe/Paris'', ''Asia/Seoul''처럼 지역마다 다른 시간 규칙이에요.
- 오프셋: ''+02:00''처럼 UTC 기준으로 몇 시간 차이 나는지 적은 값이에요.
- `Duration`과 `Period`: 둘 다 "얼마 동안"이에요. `Duration`은 초 단위 같은 정밀한 길이, `Period`는 "2년 3개월"처럼 사람이 쓰는 단위예요.

## 언제 보게 되나
- AI가 만든 코드에서 가입일·작성일 필드가 `LocalDateTime`으로 선언된 모습을 자주 봐요.
- 로그에 찍는 시점이나 저장용 시각에는 `Instant`가 쓰여요.', '## 핵심
- 다섯 가지로 시작하면 된다. `Instant`(타임스탬프), `LocalDate`(날짜), `LocalTime`(시각), `LocalDateTime`(날짜+시각, 오프셋·시간대 없음), `ZonedDateTime`(시간대와 UTC 오프셋 포함).
- 메서드 접두사가 일정하다. `of`·`parse`는 정적 팩토리, `get`은 값 읽기, `is`는 검사, `with`는 불변판 setter, `plus`·`minus`는 더하기·빼기, `to`는 변환, `at`은 결합(`date.atTime(time)`)이다.
- 현재 `Instant`는 `Clock`에서 얻을 수 있다.
- `today.plusWeeks(2).with(next(FRIDAY))`처럼 `TemporalAdjuster`로 "2주 뒤 다음 금요일" 같은 규칙을 표현한다.

## 순서
1. 도메인 값은 가능하면 `LocalDate`·`LocalTime`·`LocalDateTime`으로 모델링한다. 생일은 `LocalDate`다.
2. 시점을 기록·저장할 때는 `Instant`를 쓴다.
3. 시간대는 마지막에, 사용자 화면(UI) 계층에서 붙인다.
- 이 순서인 이유는 시간대를 쓰는 순간 계산이 크게 복잡해지기 때문이다.

## 주의
- 불변이라 `date.plusWeeks(2)`의 결과를 변수에 담지 않으면 원래 값은 그대로다.
- 이 패키지의 생성자·메서드에 null을 넘기면 따로 적혀 있지 않아도 `NullPointerException`이 난다. 다만 검사용으로 boolean을 돌려주는 메서드는 보통 null에 false를 돌려준다.
- 계산에서 숫자 범위를 넘으면 `ArithmeticException`이나 `DateTimeException`이 난다.', 'java.time은 날짜, 시각, 날짜시간과 그 오프셋·시간대 변형을 서로 다른 클래스로 나눠 개념이 섞이지 않게 했다. 대신 타입 안전성을 끝까지 밀지는 않았다. 시·분, 시·분·초 같은 정밀도별 클래스나 필드·기간 단위별 클래스는 클래스 수와 변환 문제가 커서 버렸고, `LocalTime` 하나가 모든 정밀도를 맡는다. 문서 스스로 순수성과 실용성 사이의 타협이라고 밝힌다.

시간대 처리는 가장 신중하게 골라야 하는 선택이다. `ZonedDateTime`은 ''Europe/Paris'' 같은 `ZoneId`를 고려한 정확한 계산이 필요할 때 쓰지만, 시간대를 널리 쓰면 애플리케이션이 크게 복잡해진다. 데이터베이스와 네트워크 경계에서는 `OffsetDateTime`이 대안이다. 대부분의 데이터베이스는 ''Europe/Paris'' 같은 시간대는 저장하지 못해도 ''+02:00'' 같은 오프셋은 저장할 수 있기 때문이다. 다만 오프셋은 완전한 시간대보다 정보가 적다.

달력 체계도 같은 원칙이다. 데이터 모델과 저장소에는 ISO 객체를 두고 지역 달력은 화면에 보여 줄 때만 변환한다. 여러 달력을 앱 전체에서 다루려는 `ChronoLocalDate`는 설계 방식 자체가 크게 달라지므로 대부분의 애플리케이션은 피하는 편이 좋다. 레거시 코드와 맞물릴 때는 `java.util.Date`에 가장 가까운 것이 `Instant`, `GregorianCalendar`에 가장 가까운 것이 `ZonedDateTime`이라는 대응을 기준으로 옮긴다.',
 'LocalDate today = LocalDate.now(clock);
LocalDate nextReview = today.plusDays(3);              // 새 객체

boolean overdue = plan.dueDate().isBefore(today);
long days = ChronoUnit.DAYS.between(start, today);

Duration latency = Duration.between(startedAt, Instant.now());
log.info("LLM 응답 {}ms", latency.toMillis());

String label = createdAt.format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm"));',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/time/package-summary.html'),

-- data/seed/concepts/java/lambda-functional-interface.md
('람다와 함수형 인터페이스', 'java', 'JUNIOR',
 '람다는 메서드 하나짜리 인터페이스(함수형 인터페이스)의 구현을 짧게 쓰는 문법이다. 동작 자체를 값처럼 넘길 수 있게 해 준다.',
 '람다는 "이 일을 이렇게 해 줘"라는 짧은 메모를 메서드에 건네는 방법이에요. 따로 클래스를 만들지 않고도 동작 하나를 값처럼 넘길 수 있어요.', '람다식은 추상 메서드가 하나뿐인 함수형 인터페이스를 구현한다. `Predicate<T>`의 `test`, `Consumer<T>`의 `accept`, `Function<T,R>`의 `apply`처럼 `java.util.function`의 표준 인터페이스에 담아 넘긴다.', '람다식의 타입은 그 자리의 대상 타입(target type)으로 정해진다. 같은 모양의 람다를 여러 인터페이스에 쓸 수 있는 대신, 컴파일러가 대상 타입을 알 수 없는 곳에는 쓸 수 없다.',
 '## 핵심
- 추상 메서드가 하나인 인터페이스면 람다로 구현할 수 있다. `Function`, `Predicate`, `Supplier`, `Consumer`가 대표적이다.
- `(파라미터) -> 식` 형태이며, 메서드 참조(`String::length`)로 더 줄일 수 있다.

## AI 코드에서 보이는 모습
스트림, `Optional`, 정렬 기준(`Comparator`), 콜백에서 자주 나온다.

## 주의
람다 안에서 바깥 지역 변수는 읽기만 할 수 있다(사실상 final). 람다가 길어지면 이름 있는 메서드로 빼는 편이 읽기 쉽다.',
 '식당 주문서에 "양파 빼고, 덜 맵게"라고 적어 건네는 장면을 떠올려 보세요. 요리사는 요리 과정은 그대로 두고 주문서에 적힌 대로만 조금 다르게 만들어요. 람다도 마찬가지예요. 목록을 하나씩 도는 메서드는 그대로 두고, "어떤 사람만 고를지", "고른 사람에게 무엇을 할지"를 짧은 람다로 적어 건네요. 그래서 조건이 바뀔 때마다 메서드를 새로 만들 필요가 없어요.

## 용어
- 람다식: `p -> p.getAge() >= 18`처럼 화살표로 쓰는 짧은 함수예요. 왼쪽은 받는 값, 오른쪽은 할 일이에요.
- 함수형 인터페이스: 구현해야 할 메서드가 딱 하나인 인터페이스예요. 람다는 이 인터페이스의 구현이 돼요.
- `Predicate`: 참·거짓을 판단하는 인터페이스예요. `Consumer`는 받아서 무언가를 하고, `Function`은 받아서 다른 값을 돌려줘요.

## 언제 보게 되나
- AI가 만든 코드의 스트림 `filter`, `map`, `forEach` 안에서 거의 항상 보게 돼요.
- 정렬 기준이나 콜백을 넘길 때도 자주 쓰여요.', '## 핵심
- 함수형 인터페이스는 추상 메서드가 하나뿐인 인터페이스다. `interface IntegerMath { int operation(int a, int b); }`처럼 직접 만들 수도 있다.
- 간단한 모양은 JDK가 `java.util.function`에 준비해 두었다. 판단은 `Predicate<T>`(`boolean test(T t)`), 동작은 `Consumer<T>`(`void accept(T t)`), 변환은 `Function<T,R>`(`R apply(T t)`)이다.
- 스트림의 `filter`는 `Predicate`, `map`은 `Function`, `forEach`는 `Consumer`를 받는다.

## 순서
1. 람다를 어떤 인터페이스로 만들지 컴파일러가 먼저 정한다. 람다가 놓인 자리가 기대하는 타입, 즉 대상 타입을 본다.
2. 대상 타입의 추상 메서드 매개변수·반환 타입에 람다 모양이 맞는지 확인한다.
3. 실행 때는 그 인터페이스 메서드(`tester.test(p)`, `block.accept(p)`)를 부르면 람다 본문이 실행된다.
- 그래서 같은 `p -> ...` 람다가 `CheckPerson` 자리에서는 `CheckPerson`, `Predicate<Person>` 자리에서는 `Predicate<Person>`이 된다.

## 주의
- 람다는 바깥 블록의 지역 변수·매개변수 중 final이거나 사실상 final인 것만 쓸 수 있다. 람다 안에서 `z = 99;`처럼 대입하면 "must be final or effectively final" 컴파일 오류가 난다.
- 대상 타입을 정할 수 없는 곳에는 람다를 쓸 수 없다. 메서드 매개변수나 변수 선언처럼 기대하는 함수형 인터페이스가 드러나는 자리에 둔다.', '람다식은 동작 자체를 메서드 인자로 넘기는 문법이다. 핵심 설계는 대상 타입 추론이다. 람다 자체에는 고정된 타입이 없고, 놓인 자리의 함수형 인터페이스가 타입을 정한다. 그 덕분에 하나의 표현이 여러 인터페이스에 맞지만, 컴파일러가 대상 타입을 정할 수 없는 문맥에서는 람다를 쓸 수 없다.

변수 포획 규칙은 로컬·익명 클래스와 같다. 바깥 지역 변수는 final이거나 사실상 final일 때만 읽을 수 있다. 람다 안에서 바깥 상태를 바꿔 결과를 모으려는 코드는 이 제약에 막히므로, 값은 반환값으로 돌려받는 구조로 바꾸는 편이 낫다.

인터페이스 선택에도 기준이 있다. 매개변수 하나를 받아 boolean을 돌려주는 정도라면 `CheckPerson` 같은 전용 인터페이스는 정의할 가치가 적고 `Predicate<T>`로 충분하다. 반대로 `IntegerMath.operation`처럼 도메인 의미가 이름에 드러나야 하는 동작이라면 직접 선언한 인터페이스가 읽기 쉽다. 제네릭 메서드 `processElements(Iterable<X>, Predicate<X>, Function<X,Y>, Consumer<Y>)`처럼 표준 인터페이스를 조합하면 순회 코드를 한 번만 쓰고 동작만 바꿔 끼울 수 있다.',
 'List<String> names = List.of("kim", "lee", "park");

// 길이가 3보다 큰 이름만, 대문자로
Predicate<String> longName = name -> name.length() > 3;
Function<String, String> upper = String::toUpperCase;

List<String> result = names.stream()
        .filter(longName)
        .map(upper)
        .toList();   // [PARK]',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/tutorial/java/javaOO/lambdaexpressions.html'),

-- data/seed/concepts/java/optional.md
('Optional', 'java', 'JUNIOR',
 'Optional은 값이 있을 수도 없을 수도 있음을 타입으로 드러내는 컨테이너다. null 확인을 잊어 생기는 NullPointerException을 줄인다.',
 'Optional은 "안에 물건이 있을 수도, 비어 있을 수도 있는 상자"예요. 상자를 받은 쪽이 비어 있는 경우를 꼭 생각하게 만들어서 null 때문에 프로그램이 멈추는 일을 줄여 줘요.', '`Optional<T>`는 null이 아닌 값을 담거나 비어 있는 컨테이너다. `ofNullable`로 만들고 `map`·`filter`·`flatMap`으로 변환한 뒤 `orElse`·`orElseGet`·`orElseThrow`로 꺼낸다.', 'Optional은 "결과 없음"을 반환 타입에 드러내려는 도구다. null 확인을 호출자에게 강제하는 대신, 객체 하나를 더 감싸고 Optional 변수 자체가 null이 되면 안 된다는 규칙을 지켜야 한다.',
 '## 핵심
- 반환 타입으로 쓰는 것이 원래 목적이다. "없을 수 있는 조회 결과"에 어울린다.
- `orElse`, `orElseThrow`, `map`, `ifPresent`로 값을 꺼내거나 변환한다.

## 주의
- `get()`을 바로 부르면 null 확인을 안 한 것과 같다. `orElseThrow()`를 쓴다.
- 필드나 메서드 파라미터 타입으로는 권장되지 않는다.
- `orElse(무거운호출())`은 값이 있어도 호출된다. 지연이 필요하면 `orElseGet`을 쓴다.',
 '택배를 받았는데 상자를 열기 전에는 안에 물건이 있는지 모른다고 생각해 보세요. Optional은 이 상자예요. 메서드가 값을 못 찾았을 때 null을 돌려주면 받는 쪽이 확인을 깜빡하기 쉽지만, Optional 상자를 돌려주면 "비어 있을 수도 있다"는 사실이 타입에 드러나요. 받는 쪽은 비어 있으면 기본값을 쓰거나 오류를 내는 식으로 처리 방법을 정해야 해요.

## 용어
- 비어 있음(empty): 상자에 값이 없는 상태예요. `isPresent()`가 false, `isEmpty()`가 true예요.
- null: 아무 객체도 가리키지 않는다는 표시예요. null인 변수의 메서드를 부르면 `NullPointerException`이 나요.
- 기본값: 상자가 비어 있을 때 대신 쓸 값이에요. `orElse("손님")`처럼 정해요.

## 언제 보게 되나
- AI가 만든 저장소·서비스 코드에서 `findById(...)` 같은 조회 메서드가 `Optional<User>`를 돌려주는 모습을 자주 봐요.
- 스트림의 `findFirst()`도 결과를 Optional로 돌려줘요.', '## 핵심
- 만들기: `Optional.of(v)`는 v가 null이면 `NullPointerException`을 던진다. null일 수 있으면 `Optional.ofNullable(v)`, 빈 값은 `Optional.empty()`를 쓴다.
- 변환: `map`은 값이 있으면 함수 결과를 다시 Optional로 감싸고, 함수가 null을 돌려주면 빈 Optional이 된다. 함수가 이미 Optional을 돌려주면 `flatMap`을 써서 이중으로 감싸지 않는다.
- 거르기: `filter(조건)`은 값이 조건에 맞을 때만 그 값을 남긴다.
- 꺼내기: `orElse(기본값)`, `orElseGet(Supplier)`, `orElseThrow()`, `orElseThrow(예외 Supplier)`. 값 대신 Optional을 넘기려면 `or(Supplier)`를 쓴다.

## 순서
- `uris.stream().filter(...).findFirst().map(Paths::get)`처럼 Optional을 돌려받은 뒤 변환을 이어 붙이고, 마지막에 한 번 꺼낸다.
- 이렇게 하면 중간마다 값이 있는지 확인하는 코드를 쓰지 않아도 된다. 값이 없으면 빈 Optional이 끝까지 그대로 흘러간다.

## 주의
- `get()`보다 `orElseThrow()`가 권장된다. 이름에서 값이 없으면 예외가 난다는 점이 드러난다.
- 빈 Optional인지 `== Optional.empty()`로 비교하지 않는다. 싱글턴이라는 보장이 없으니 `isEmpty()`나 `isPresent()`를 쓴다.
- Optional 타입 변수에 null을 넣지 않는다. 항상 Optional 인스턴스를 가리켜야 한다.
- `toString()` 형식은 정해져 있지 않으니 화면 출력이나 비교에 쓰지 않는다.', 'Optional은 주로 메서드 반환 타입을 위해 만들어졌다. "결과 없음"을 분명히 표현해야 하고 null을 돌려주면 오류로 이어지기 쉬운 자리가 대상이다. 호출자가 빈 경우를 무시할 수 없게 만드는 대신, Optional 변수 자체는 절대 null이면 안 된다는 새 규칙을 모두가 지켜야 한다.

반환 타입 밖으로 넓히면 이점보다 비용이 커지기 쉽다. 필드나 매개변수에 쓰면 "null인 Optional"이라는 세 번째 상태가 생길 여지가 있으므로, 그런 자리는 null 허용 여부를 문서화하거나 오버로딩으로 나누는 편이 낫다.

객체 동일성에 기대지 않는 것도 중요하다. `Optional.empty()`가 싱글턴이라는 보장이 없어 `==` 비교는 우연히 맞다가 구현이나 버전이 바뀌면 틀릴 수 있다. `toString()` 형식도 구현과 버전에 따라 달라질 수 있다.

스트림과 섞을 때는 `Optional::stream`이 대안이다. `Stream<Optional<T>>`를 `flatMap(Optional::stream)`으로 펴면 값이 있는 원소만 남는다. 빈 경우의 처리를 고를 때는 예외가 맞는 상황이면 `orElseThrow(Supplier)`, 대체 조회가 필요하면 `or(Supplier)`, 기본값이 계산 비용이 크면 `orElseGet`을 쓰는 식으로 의도에 맞춘다.',
 'public Optional<User> findByEmail(String email) {
    return Optional.ofNullable(userMapper.findByEmail(email));
}

User user = findByEmail(email)
        .orElseThrow(() -> new NotFoundException("가입되지 않은 이메일"));',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html'),

-- data/seed/concepts/java/pattern-matching-switch.md
('패턴 매칭 switch와 record 패턴 (Java 21)', 'java', 'SENIOR',
 'Java 21부터 switch에서 값뿐 아니라 타입으로 분기하고(case Circle c), record를 분해(case Point(int x, int y))할 수 있다. sealed 인터페이스와 함께 쓰면 모든 경우를 처리했는지 컴파일러가 확인한다.',
 '패턴 매칭 switch는 "들어온 게 어떤 모양인지" 보고 갈 길을 고르는 분류대예요. 값이 정확히 같은지만 보던 예전 switch와 달리, 종류(타입)와 조건으로 나눌 수 있어요.', '`switch`의 선택식에 참조 타입을 넣고 `case Rectangle r ->`처럼 타입 패턴, `case Pair<I>(I i, C c) ->`처럼 record 패턴, `when` 가드, `case null`을 쓸 수 있다. sealed 타입이면 `default` 없이 완전성을 검사한다.', '패턴 매칭 switch는 `if-else instanceof` 연쇄를 완전성·지배 관계를 컴파일러가 검사하는 하나의 식으로 바꾼다. 대신 sealed 계층이 바뀌면 switch를 담은 클래스도 다시 컴파일해야 한다.',
 '## 핵심
- **Java 21부터** 쓸 수 있다. 바이브노트 백엔드는 Java 17이라 이 문법이 컴파일되지 않지만, 분석하는 저장소에서는 만날 수 있다.
- `case 타입 변수 ->`: 타입별 분기와 형변환을 한 번에 한다.
- `case Record(타입 a, 타입 b) ->`: record의 구성 요소를 바로 꺼낸다.
- `case X x when 조건 ->`: 가드 조건을 붙인다.
- `sealed interface Shape permits Circle, Square`처럼 하위 타입을 닫아 두면 `default` 없이도 빠진 경우를 컴파일 오류로 알려 준다.
- `case null ->`로 null도 switch 안에서 처리할 수 있다.

## Java 17에서는
같은 일을 `if (shape instanceof Circle c) ... else if ...` 연쇄로 한다.

## 주의
- 위쪽 case가 아래 case를 항상 가리면(더 넓은 타입이 먼저) 컴파일 오류가 난다. 좁은 타입부터 쓴다.',
 '택배 분류대를 떠올려 보세요. 상자가 오면 "작은 상자는 왼쪽, 냉장 상자는 오른쪽, 깨지기 쉬운 상자 중 무거운 건 따로"처럼 모양과 조건을 보고 길을 정해요. 패턴 매칭 switch도 들어온 값이 어떤 타입인지 확인하고, 맞으면 그 타입의 변수로 바로 꺼내 써요. 예전에는 `if (s instanceof Rectangle r) ... else if ...`를 길게 이어 썼지만, 이제는 `switch` 하나로 깔끔하게 나눌 수 있어요.

## 용어
- 선택식(selector): `switch (s)`의 괄호 안 값이에요. 이 값을 보고 갈 길을 골라요.
- 패턴: `Rectangle r`처럼 "이 타입이면 r이라는 이름으로 받겠다"는 표현이에요.
- 가드(`when`): `case String s when s.length() == 1`처럼 패턴에 붙이는 추가 조건이에요.
- record 패턴: record의 구성 요소를 괄호 안에서 바로 꺼내는 패턴이에요.

## 언제 보게 되나
- AI가 만든 최신 자바 코드에서 도형, 이벤트, 응답 종류처럼 여러 하위 타입을 나눠 처리할 때 보게 돼요.
- sealed 인터페이스와 짝을 이뤄 자주 나와요.', '## 핵심
- 선택식은 아무 참조 타입이나 `int`일 수 있다. `long`·`float`·`double`·`boolean`은 안 된다.
- `case Rectangle r -> ...`는 타입이 맞으면 `r`로 바로 쓴다. 화살표(`->`)와 콜론(`:`) 형태 모두 쓸 수 있다.
- `case String s when s.length() == 1 ->`처럼 가드를 붙이면 case 안의 if문을 밖으로 꺼낼 수 있다.
- `case null ->`로 null을 따로 처리한다. null label이 없는데 선택식이 null이면 예전처럼 `NullPointerException`이 난다.

## 순서
1. 컴파일러는 앞 case가 뒤 case를 항상 가리는지(지배 관계)를 검사한다.
2. 그래서 좁은 타입·가드가 붙은 case를 먼저, 넓은 타입을 나중에 둔다. `case CharSequence cs` 뒤의 `case String s`는 앞 case에 지배되어 컴파일 오류다.
3. 모든 경우를 다루지 못하면 `default`나 마지막 포괄 패턴을 둔다. 선택식 타입이 sealed라 허용된 하위 타입을 모두 다뤘다면 `default`가 필요 없다.
4. 실행할 때는 위에서부터 차례로 맞춰 보고 처음 맞는 case 하나만 실행한다. 지배 관계 검사가 필요한 이유다.

## 주의
- `case null, String s`는 잘못된 조합이다. null과 나머지를 묶으려면 `case null, default ->`를 쓴다.
- 콜론 형태에서 패턴 case로 흘러 들어가는 fall-through는 컴파일 오류다. 패턴 변수의 범위는 자기 case 문장 그룹까지다.
- `case Object obj`는 null에 맞지 않는다. null 처리를 기대하면 `case null`을 명시한다.', '패턴 매칭 switch는 선택식이 상수와 정확히 같은지 보던 switch를 "어떤 패턴에 맞는가"를 보는 구조로 넓혔다. 얻은 것은 컴파일러 검사다. 앞 case가 뒤 case를 항상 가리면 지배 관계 오류로, 빠진 경우가 있으면 완전성 오류로 알려 준다. `if-else instanceof` 연쇄에서는 이런 검사가 없어 마지막 `else`에서 예외를 던지는 식으로 방어해야 한다.

sealed 계층과 함께 쓸 때 진가가 나온다. 허용된 하위 클래스를 모두 다루면 `default` 없이 컴파일되고, 제네릭 sealed 타입이면 `I<Integer>`처럼 타입 인자로 불가능한 하위 타입을 빼고 따진다. `default`를 두지 않아야 새 하위 타입이 추가됐을 때 컴파일러가 빠진 분기를 알려 줄 수 있다.

실제 위험은 컴파일 시점과 실행 시점이 어긋날 때다. switch를 담은 클래스를 컴파일한 뒤 sealed 계층을 바꿔 다시 컴파일하면, 컴파일 때는 완전했던 switch가 실행 중 `MatchException`을 던질 수 있다. 문서는 이런 변경을 마이그레이션 비호환으로 보고 switch를 담은 클래스를 다시 컴파일하라고 한다. 계층을 다른 모듈에 공개한다면 하위 타입 추가를 배포 단위의 호환성 변경으로 다루는 편이 안전하다.

null 처리도 선택지가 생겼다. 예전처럼 switch 앞에서 null을 걸러도 되고, `case null`이나 `case null, default`로 switch 안에 모아도 된다.',
 'sealed interface Result permits Success, Failure { }
record Success(String data) implements Result { }
record Failure(String code, String message) implements Result { }

String render(Result result) {
    return switch (result) {
        case Success(String data) -> "성공: " + data;
        case Failure(String code, String msg) when code.startsWith("LLM") -> "AI 오류: " + msg;
        case Failure(String code, String msg) -> "오류(" + code + "): " + msg;
    };   // sealed라 default 불필요
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/21/language/pattern-matching-switch.html'),

-- data/seed/concepts/java/record.md
('record', 'java', 'JUNIOR',
 'record는 평범한 데이터 묶음을 일반 클래스보다 적은 상용구로 표현하는 특별한 클래스이며, 필드는 final이다. 생성자, getter, equals·hashCode·toString을 자동으로 만든다.',
 'record는 값을 담아 나르기만 하는 상자를 아주 짧게 만드는 특별한 클래스예요. 상자에 무엇이 들어가는지만 적으면 나머지 기본 코드는 자바가 채워 줘요.', '`record Rectangle(double length, double width) {}`처럼 헤더에 컴포넌트를 적으면 private final 필드, 같은 이름의 public 접근자, 캐노니컬 생성자, equals·hashCode·toString이 자동으로 선언된다.', 'record는 단순한 데이터 운반자를 의도한 클래스다. 상용구 코드를 없애는 대신 암묵적 final, 인스턴스 필드 금지, 직렬화 과정 커스터마이즈 불가라는 제약을 받아들인다.',
 '## 핵심
- `record Point(int x, int y) {}`만으로 필드, 생성자, 접근자 `x()`, `y()`가 생긴다. 접근자 이름에 `get`이 붙지 않는다.
- 필드는 final이라 만든 뒤 바꿀 수 없다.
- 단순한 "데이터 운반자"를 의도한 클래스라, 요청·응답 DTO처럼 값을 나르는 객체에 쓰기 좋다.

## 실무 패턴
- 요청 DTO: 컴포넌트에 애너테이션을 달면, 필드 대상 애너테이션은 자동으로 만들어지는 private final 필드에 붙는다.
- 응답 DTO: record에도 static 메서드를 선언할 수 있어, `createGoldenRectangle`처럼 객체를 만들어 주는 정적 팩토리(`from()` 등)를 둘 수 있다.
- 메서드 안에 로컬 record를 선언해 스트림 중간 결과(상인과 매출액)를 묶는 데도 쓴다.

## 주의
- setter가 없으므로 값을 바꾸려면 새 객체를 만든다.
- compact 생성자 본문에서 매개변수를 바꿔 두면(`angle = Math.toRadians(angle)`) 바뀐 값이 필드에 대입된다. 담긴 `List`까지 바뀌지 않게 하려면 여기서 `List.copyOf` 복사본으로 바꿔 두는 편이 안전하다.',
 '택배 송장을 떠올려 보세요. 받는 사람, 주소, 연락처 칸만 정해 두면 양식이 완성되듯 record도 담을 값의 이름과 타입만 적으면 클래스가 완성돼요. 보통 클래스라면 필드, 생성자, 값을 꺼내는 메서드, 비교·출력 메서드를 손으로 다 써야 하지만 record는 이것을 자동으로 만들어 줘요. 한 번 만든 뒤에는 안의 값을 바꿀 수 없어서 값을 안전하게 주고받기 좋아요.

## 용어
- 컴포넌트: 헤더 괄호 안에 적은 `length`, `width`처럼, 같은 이름의 필드와 접근자가 하나씩 만들어지는 항목이에요.
- 접근자: `length()`처럼 컴포넌트와 이름·타입이 같은 public 메서드로, 그 값을 돌려줘요.
- 생성자: `new Rectangle(4, 5)`로 객체를 만들 때 받은 값을 각 필드에 넣어 주는 부분이에요.
- final: record의 필드에 붙는 표시로, 한 번 정한 값을 다시 바꿀 수 없다는 뜻이에요.

## 언제 보게 되나
- `List.of(new Contact("Sneha", "555-1234"), ...)`처럼 연락처 같은 작은 데이터 묶음을 목록으로 다루는 코드에서 보게 돼요.
- 메서드 안에서 중간 결과를 잠깐 묶어 둘 때도 쓰여요.', '## 핵심
- 헤더의 컴포넌트마다 같은 이름·타입의 private final 필드와 public 접근자가 생긴다. 접근자는 `length()`이고 `getLength()`가 아니다.
- 캐노니컬 생성자는 헤더와 시그니처가 같고, 받은 인자를 각 필드에 대입한다.
- equals·hashCode는 타입이 같고 컴포넌트 값이 모두 같으면 같다고 본다. toString은 컴포넌트 이름과 값을 모두 담는다.
- 객체는 일반 클래스처럼 `new`로 만든다.

## 순서
1. `new Rectangle(0, 5)`를 호출하면 compact 생성자(`public Rectangle { ... }`) 본문이 먼저 실행된다.
2. 본문이 끝나면 암묵적인 매개변수가 대응하는 private 필드에 대입된다.
3. 그래서 compact 생성자에서는 매개변수를 검사하다 잘못되면 `IllegalArgumentException`을 던지고, `this.length = length` 같은 대입문은 쓰지 않는다.

## 주의
- 인스턴스 필드나 인스턴스 초기화 블록을 선언하면 컴파일되지 않는다. static 필드·static 초기화 블록·static 메서드는 선언할 수 있다.
- 접근자를 직접 구현하면 public이어야 하고 반환 타입이 컴포넌트와 같아야 한다.
- 다른 패키지의 `Record` 클래스를 와일드카드로 import하면 `java.lang.Record`와 이름이 겹쳐 컴파일 오류가 난다. 완전한 이름으로 import해서 푼다.', 'record는 상태 전체를 헤더에 드러내게 해서 생성자와 equals·hashCode·toString을 컴파일러가 대신 만들 수 있게 했다. 그 대가로 클래스는 암묵적으로 final이라 상속할 수 없고, 헤더 밖에 인스턴스 필드를 둘 수 없으며 native 메서드도 선언할 수 없다. 헤더 밖의 상태나 상속이 필요하다면 일반 클래스로 만드는 편이 낫다.

직렬화도 같은 원칙을 따른다. 무엇을 직렬화할지는 컴포넌트가 정하고 역직렬화는 캐노니컬 생성자가 맡으므로, writeObject·readObject·writeExternal 같은 메서드로 과정을 바꿀 수 없다. 생성자에 검증을 모아 두는 설계가 그래서 중요하다.

접근자나 equals·hashCode·toString을 직접 구현할 수는 있지만 공통 상위 클래스 `java.lang.Record`가 정한 특성과 동작을 지켜야 한다. 접근자에 부수 효과를 넣거나 equals 의미를 바꾸면 "값이 같으면 같은 객체"라는 기대가 깨지므로 피하는 편이 낫다.

중첩 record는 암묵적으로 static이고, Java SE 16부터는 내부 클래스 안에도 선언할 수 있다. 메서드 안의 로컬 record는 스트림 중간 결과처럼 이름 붙은 묶음이 잠깐 필요할 때 범위를 좁게 유지하는 방법이다.',
 'public record SignupRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(max = 20) String nickname) { }

public record UserResponse(long id, String nickname, List<String> roles) {
    public UserResponse {
        roles = List.copyOf(roles);              // 방어적 복사로 완전 불변
    }

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getNickname(), user.getRoles());
    }
}

UserResponse res = UserResponse.from(user);
res.nickname();   // get 없이 필드 이름으로 읽는다',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/language/records.html'),

-- data/seed/concepts/java/sealed-class.md
('sealed 클래스와 인터페이스', 'java', 'JUNIOR',
 'sealed(Java 17)는 어떤 클래스가 이 타입을 상속·구현할 수 있는지 permits로 정해 두는 문법이다. 하위 타입이 닫혀 있으므로 "가능한 경우가 이것뿐"임을 컴파일러가 안다.',
 'sealed는 "이 가족에는 이 아이들만 들어올 수 있어요"라고 명단을 정해 두는 문법이에요. 명단에 없는 클래스는 상속하거나 구현할 수 없어요.', '`sealed` 제어자와 `permits` 절로 상속·구현할 수 있는 클래스를 지정한다. 허용된 하위 클래스는 sealed 클래스를 직접 상속하고 `final`·`sealed`·`non-sealed` 중 정확히 하나를 선언해야 한다.', 'sealed는 상속을 코드 재사용이 아니라 도메인의 가능한 경우를 모델링하는 도구로 쓰게 한다. 계층을 닫아 컴파일러가 경우를 알게 하는 대신, 하위 타입을 같은 모듈이나 패키지에 두어야 한다.',
 '## 핵심
- `sealed interface Shape permits Circle, Square { }`: Circle과 Square만 Shape를 구현할 수 있다.
- 허용된 하위 타입은 `final`, `sealed`, `non-sealed` 중 하나를 선언해야 한다. record는 자동으로 final이라 잘 어울린다.
- 결과 타입(성공·실패), 이벤트 종류, 결제 수단처럼 경우의 수가 정해진 모델에 쓴다.
- Java 21의 패턴 매칭 switch와 함께 쓰면 `default` 없이 모든 경우를 처리했는지 컴파일러가 확인한다.

## 주의
- 같은 패키지(모듈을 쓰면 같은 모듈)에 있어야 permits로 묶을 수 있다.
- 나중에 하위 타입을 자주 추가해야 하는 확장 지점에는 맞지 않는다.',
 '회원제 동아리를 떠올려 보세요. 회원 명단에 이름이 있는 사람만 동아리 이름을 걸고 활동할 수 있어요. sealed 클래스도 `permits` 뒤에 "나를 상속할 수 있는 클래스" 명단을 적어 두고, 명단 밖의 클래스가 상속하려 하면 막아요. 예를 들어 도형 라이브러리에서 원, 정사각형, 직사각형만 도형으로 인정하고 라이브러리를 쓰는 사람이 마음대로 새 도형을 추가하지 못하게 할 때 써요.

## 용어
- 상속: 기존 클래스의 필드와 메서드를 물려받아 새 클래스를 만드는 것이에요.
- `permits`: 상속을 허락할 클래스 명단을 적는 자리예요.
- `final`: 더는 아무도 상속할 수 없다는 표시예요.
- `non-sealed`: 명단 제한을 풀어서 누구나 다시 상속할 수 있게 하는 표시예요.

## 언제 보게 되나
- AI가 만든 최신 자바 코드에서 결과 타입(성공·실패)이나 이벤트 종류처럼 경우의 수가 정해진 모델에서 보게 돼요.
- record와 짝을 이뤄 `sealed interface ... permits` 아래에 record 여러 개가 나열된 모습이 흔해요.', '## 핵심
- 선언: 클래스에 `sealed`를 붙이고, `extends`·`implements` 절 뒤에 `permits Circle, Square, Rectangle`을 적는다.
- 하위 클래스를 sealed 클래스와 같은 파일에 정의하면 `permits` 절을 생략할 수 있다.
- 인터페이스도 같다. `sealed interface Expr permits ConstantExpr, PlusExpr, ...`처럼 구현할 클래스와 확장할 인터페이스를 적는다.
- record는 암묵적으로 final이라 별도 제어자 없이 `permits`에 넣을 수 있다.

## 순서
1. sealed 클래스를 컴파일할 때 컴파일러는 허용된 하위 클래스 파일 모두에 접근할 수 있어야 한다. 하위 클래스가 다시 sealed라면 그 하위 클래스까지 필요하다.
2. 각 하위 클래스는 sealed 클래스를 직접 상속해야 한다.
3. 각 하위 클래스는 봉인을 어떻게 이어 갈지 `final`(끝), `sealed`(다시 명단 지정), `non-sealed`(제한 해제) 중 하나로 정한다.

## 주의
- 이름 있는 모듈이면 같은 모듈, 이름 없는 모듈이면 같은 패키지에 하위 클래스를 둬야 한다. 다른 패키지에 흩어 두면 같은 이름 있는 모듈일 때만 컴파일된다.
- 하위 클래스에 세 제어자 중 하나를 빠뜨리면 컴파일되지 않는다.
- `non-sealed`로 연 하위 클래스는 sealed 클래스가 그 아래 확장을 막을 수 없다.', '상속의 주된 쓰임은 코드 재사용이지만, sealed는 도메인에 존재하는 가능성을 정의하고 엔티티 사이 관계를 고정하는 쪽에 초점을 둔다. 라이브러리 작성자가 클라이언트가 새 기본 도형을 선언하지 못하게 막고 싶을 때가 대표적이다. 봉인하면 허용할 클래스를 직접 지정하고 그 밖의 임의 클래스는 막을 수 있다.

닫힌 계층은 컴파일러에게 정보를 준다. 예를 들어 캐스트 검사가 sealed 계층을 따라간다. `Shape`가 `Polygon`만 허용하는 sealed 인터페이스라면, final 클래스 `UtahTeapot`으로의 캐스트는 절대 성공할 수 없으므로 컴파일 오류가 된다. final이 아닌 `Ring`으로의 캐스트는 하위 클래스가 생길 수 있어 허용된다.

설계 선택은 하위 클래스마다 내리는 세 가지 제어자다. `final`은 계층을 완전히 닫고, `sealed`는 한 단계 더 명단을 관리하며, `non-sealed`는 그 지점부터 확장을 연다. `non-sealed`를 한 곳이라도 두면 그 아래로는 알 수 없는 하위 클래스가 생기므로, 닫힌 계층이 주는 보장이 그 가지에서는 약해진다.

대가는 배치 제약이다. 하위 클래스가 같은 모듈이나 패키지에 있어야 하고 컴파일 시점에 모두 접근 가능해야 하므로, 외부 팀이 플러그인처럼 하위 타입을 추가하는 확장 지점에는 맞지 않는다. 그런 곳에는 일반 인터페이스나 `non-sealed` 가지를 둔다. 실행 중 계층을 확인해야 하면 `Class.isSealed()`와 `permittedSubclasses()`를 쓸 수 있다.',
 'public sealed interface PaymentMethod permits Card, BankTransfer, Point { }

public record Card(String number) implements PaymentMethod { }
public record BankTransfer(String bank, String account) implements PaymentMethod { }
public record Point(long amount) implements PaymentMethod { }

// Java 17: instanceof 패턴 매칭으로 분기
String describe(PaymentMethod m) {
    if (m instanceof Card c) return "카드 " + c.number().substring(12);
    if (m instanceof BankTransfer b) return b.bank() + " 이체";
    if (m instanceof Point p) return p.amount() + "포인트";
    throw new IllegalStateException();   // Java 21 switch에서는 불필요
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/language/sealed-classes-and-interfaces.html'),

-- data/seed/concepts/java/stream-api.md
('스트림 API', 'java', 'JUNIOR',
 '스트림은 컬렉션 데이터를 filter·map·collect 같은 연산의 연결로 처리하는 방법이다. 반복문 대신 "무엇을 할지"를 선언적으로 쓴다.',
 '스트림은 데이터를 컨베이어 벨트에 올려 "거르기, 바꾸기, 모으기" 작업대를 차례로 지나가게 하는 방법이에요. 반복문을 직접 쓰지 않고 무엇을 할지만 이어 적어요.', '스트림 파이프라인은 소스, 0개 이상의 중간 연산(`filter`·`map`·`sorted`), 하나의 최종 연산(`forEach`·`reduce`·`collect`·`toList`)으로 이뤄진다. 중간 연산은 항상 지연되어 최종 연산이 실행될 때 소스를 순회한다.', '스트림은 연산을 지연시키고 한 번의 순회로 합쳐 최적화와 병렬화를 쉽게 한다. 대신 실행 중 소스를 건드리지 않아야 하고, 동작 매개변수의 부수 효과는 실행 순서나 실행 여부가 보장되지 않는다.',
 '## 핵심
- 생성(`list.stream()`) → 중간 연산(`filter`, `map`, `sorted`) → 최종 연산(`toList`, `collect`, `count`) 순서로 쓴다.
- 중간 연산은 최종 연산이 호출될 때 실행된다(지연 실행).
- 스트림은 한 번만 소비할 수 있다.

## 최신 문법
- Java 16부터 `.toList()`로 바로 리스트를 만든다. 결과는 **수정할 수 없는 리스트**다.
- 예전 코드의 `.collect(Collectors.toList())`는 수정 가능한 `ArrayList`를 돌려준다. 결과에 `add`하는 코드가 있으면 둘을 바꿔 쓸 때 `UnsupportedOperationException`이 난다.

## 주의
- 스트림 안에서 외부 리스트에 `add`하는 식의 부수 효과는 피한다. 결과는 `toList`·`collect`로 만든다.
- 단순한 반복은 for문이 더 읽기 쉬울 때도 있다.',
 '공장의 컨베이어 벨트를 떠올려 보세요. 상자가 벨트를 타고 "빨간 상자만 남기기", "무게 재기", "합계 내기" 작업대를 차례로 지나가요. 스트림도 리스트 같은 데이터를 벨트에 올리고 `filter`(거르기), `map`(바꾸기), `sum`이나 `toList`(모으기)를 이어 붙여 결과를 만들어요. 원래 리스트는 그대로 두고 새 결과만 만들어요. 그래서 "무엇을 할지"가 코드에 순서대로 드러나 읽기 쉬워요.

## 용어
- 소스: 벨트에 올릴 데이터가 나오는 곳이에요. 컬렉션, 배열 등이 있어요.
- 중간 연산: `filter`, `map`처럼 새 스트림을 돌려주는 작업대예요.
- 최종 연산: `sum`, `toList`, `forEach`처럼 결과를 내고 벨트를 멈추는 마지막 작업대예요.
- 지연(lazy): 최종 연산을 부르기 전까지는 실제로 아무 일도 하지 않는다는 뜻이에요.

## 언제 보게 되나
- AI가 만든 코드에서 DB 조회 결과 목록을 응답 DTO 목록으로 바꿀 때 `list.stream().map(...).toList()` 모양을 거의 항상 보게 돼요.
- 그룹별 합계를 낼 때 `Collectors.groupingBy`도 자주 나와요.', '## 핵심
- 스트림 연산은 소스를 바꾸지 않는다. 컬렉션에서 얻은 스트림을 `filter`하면 원본에서 원소를 지우는 게 아니라 걸러진 새 스트림이 생긴다.
- 중간 연산은 상태 없는 연산(`filter`, `map`)과 상태 있는 연산(`distinct`, `sorted`)으로 나뉜다. 상태 있는 연산은 결과를 내기 전에 입력 전체를 봐야 할 수 있다.
- 리덕션은 `reduce`·`collect`의 일반형과 `sum`·`max`·`count` 같은 특화형이 있다. `Collectors.toList()`, `Collectors.groupingBy(...)`처럼 미리 정의된 Collector를 `collect`에 넘긴다.

## 순서
1. `filter`를 호출하면 실제로 거르지 않고, 순회될 때 조건에 맞는 원소만 내보낼 새 스트림만 만든다.
2. 최종 연산이 실행되어야 비로소 소스 순회가 시작된다.
3. 이때 `filter`·`map`·`sum`이 한 번의 순회로 합쳐져 중간 상태를 최소로 둔다.
- 이 순서 덕분에 "1000자 넘는 첫 문자열 찾기"처럼 필요한 만큼만 보고 멈출 수 있다.

## 주의
- 파이프라인 실행 중에는 소스를 수정하지 않는다. 동시 컬렉션처럼 동시 수정을 위해 설계된 소스만 예외다.
- `forEach(s -> results.add(s))`처럼 바깥 리스트에 담는 부수 효과 대신 `.toList()`로 결과를 만든다.
- 동작 매개변수의 부수 효과는 결과에 영향이 없으면 최적화로 생략될 수 있다. `forEach`·`forEachOrdered`만 예외다.', '스트림 API의 설계는 "지연을 추구한다"는 데서 출발한다. 중간 연산을 미루면 여러 연산을 한 번의 순회로 합치고, 필요한 원소만 보고 멈출 수 있다. 입력이 무한한 스트림에서는 이 성질이 필수다. 대가는 실행 시점이 코드 위치와 다르다는 점이다. 스트림을 만든 뒤 최종 연산 전에 소스 리스트에 원소를 추가하면, JDK 컬렉션의 스트림은 그 원소까지 포함해 처리한다.

병렬 실행도 같은 설계에서 나온다. `ArrayList`처럼 스레드 안전하지 않은 소스도 실행 중 간섭만 없으면 병렬 집계를 할 수 있다. 다만 상태 있는 연산이 섞인 파이프라인은 병렬에서 여러 번 순회하거나 많은 데이터를 버퍼링해야 할 수 있고, `limit()`처럼 만남 순서에 묶인 연산은 병렬의 이점을 깎는다. 순서가 중요하지 않다면 `unordered()`로 제약을 풀거나, 순서와 무관한 `groupingByConcurrent` 같은 동시 리덕션을 고를 수 있다. 동시 리덕션은 결과가 쌓이는 순서가 비결정적이라는 단점이 있다.

가장 흔한 위험은 부수 효과다. 병렬 스트림에서 매퍼가 어느 순서로, 어느 스레드에서 실행될지는 보장되지 않는다. 결과가 소스의 순서를 지키더라도 마찬가지다. 공유 `Set`에 기록하며 판단하는 람다처럼 상태를 가진 동작 매개변수는 실행마다 결과가 달라질 수 있으니 피한다. 결과는 부수 효과가 아니라 `collect`나 `toList` 같은 리덕션으로 만든다.',
 'List<String> names = concepts.stream()
        .filter(c -> c.status() == Status.PUBLISHED)
        .map(Concept::name)
        .toList();                                   // Java 16+, 불변 리스트

Map<String, Long> countByCategory = concepts.stream()
        .collect(Collectors.groupingBy(Concept::category, Collectors.counting()));',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/package-summary.html'),

-- data/seed/concepts/java/switch-expression-instanceof.md
('switch 식과 instanceof 패턴 매칭', 'java', 'JUNIOR',
 'Java 14의 switch 식은 화살표(->)로 값을 바로 돌려주고 break 누락 실수를 없앤다. Java 16의 instanceof 패턴 매칭은 타입 확인과 형변환을 한 번에 한다.',
 'switch 식은 여러 갈래 중 하나를 골라 그 결과 값을 바로 돌려주는 문법이에요. 갈래 끝마다 "여기서 멈춰"를 적지 않아도 다음 갈래로 넘어가지 않아요.', 'switch 식은 `case MONDAY, FRIDAY -> 6;`처럼 화살표 label로 값을 만들고, 블록이 필요하면 `yield`로 값을 돌려준다. 화살표 label은 fall-through가 없어 `break`가 필요 없다.', 'switch 식은 분기를 값으로 만들고 완전성을 강제해 빠진 경우를 컴파일 시점에 드러낸다. 대신 식 안에서 `break`·`continue`·`return`으로 빠져나갈 수 없다.',
 '## 핵심
- switch 식: `case A, B -> 값;` 형태로 쓰고, switch 전체가 값이 된다. 위에서 아래로 떨어지는(fall-through) 동작이 없다.
- enum을 switch 식으로 다룰 때 모든 상수를 처리하면 `default`가 없어도 된다. 상수가 새로 추가되면 컴파일 오류로 알려 준다.
- 여러 줄이 필요하면 블록 안에서 `yield 값;`으로 돌려준다.
- `if (obj instanceof String s)`: 확인이 통과하면 `s`를 바로 String으로 쓴다. 따로 `(String) obj` 형변환을 쓰지 않는다.

## AI 코드에서 보이는 모습
상태 enum(예: 분석 단계, 주문 상태)에 따라 메시지·진행률을 정하는 코드에서 자주 보인다. 예전 스타일 `case X: ... break;`와 섞여 있으면 새 문법으로 정리할 수 있다.

## 주의
- 화살표(`->`)와 콜론(`:`) 스타일을 한 switch 안에서 섞을 수 없다.
- `default`를 습관처럼 넣으면 enum 상수가 추가돼도 컴파일러가 알려 주지 못한다.',
 '자판기를 떠올려 보세요. 버튼을 누르면 그 버튼의 음료 하나만 나오고, 옆 버튼 음료까지 같이 나오지는 않아요. switch 식의 화살표(`->`) 갈래도 이렇게 맞는 갈래 하나만 실행하고 끝나요. 예전 `case X:` 방식은 `break`를 깜빡하면 다음 갈래까지 줄줄이 실행되는 실수가 잦았어요. 또 switch 식은 결과를 값으로 돌려주니까, 변수를 미리 만들어 두고 갈래마다 값을 넣는 대신 `int n = switch (day) { ... };`처럼 바로 받을 수 있어요.

## 용어
- 식(expression): 계산하면 값 하나가 나오는 코드예요. `1 + 2`처럼요.
- 문(statement): 값을 만들지 않고 일을 하는 코드예요. 예전 switch는 문이었어요.
- fall-through: 한 갈래가 끝난 뒤 멈추지 않고 다음 갈래로 흘러 내려가는 동작이에요.
- `yield`: switch 식의 블록 안에서 "이 값이 결과예요"라고 알려 주는 키워드예요.

## 언제 보게 되나
- AI가 만든 코드에서 enum 상태에 따라 메시지나 숫자를 정할 때 자주 보게 돼요.
- 예전 `case X: ... break;` 코드와 섞여 있는 경우도 많아요.', '## 핵심
- 화살표 label 형태는 `case label_1, label_2 -> 식;`, `-> throw ...;`, `-> { 블록 }` 셋 중 하나다. 이것을 switch labeled rule이라고 부른다.
- 화살표 오른쪽이 식이면 그 값이 switch 식의 값이 된다. 블록이면 `yield 값;`으로 값을 정한다.
- 콜론 형태(`case L:`)도 switch 식에 쓸 수 있고, 이때도 값은 `yield`로 돌려준다.
- `break`의 대상은 switch 문만, `yield`의 대상은 switch 식만 될 수 있다.

## 순서
1. 런타임은 화살표 왼쪽의 label 중 하나라도 맞으면 오른쪽 코드를 실행한다.
2. 실행이 끝나면 다른 갈래로 넘어가지 않고 switch를 빠져나간다.
3. switch 식은 값으로 정상 종료하거나 예외를 던져 비정상 종료해야 한다. 그래서 값을 만들지 않는 블록이나 문장 그룹은 컴파일 오류다.

## 주의
- switch 식은 완전해야 한다. 모든 가능한 값에 맞는 label이 있어야 하므로 보통 `default`가 필요하다. enum의 알려진 상수를 모두 다루면 컴파일러가 암묵적인 `default`를 넣는다.
- 화살표 블록에서 `yield`를 빠뜨리면 컴파일되지 않는다.
- 문서는 `case L ->` 사용을 권장한다. 콜론 형태는 `break`나 `yield`를 빠뜨리기 쉬워 의도하지 않은 fall-through가 생긴다.', 'switch 식은 분기 결과를 변수에 대입하던 패턴을 값을 돌려주는 식으로 바꾸고, 지루하고 잊기 쉬운 `break`를 화살표 label로 없앴다. 이로써 switch 문과 식이 갈린다. 문은 `break`의 대상이고 식은 `yield`의 대상이라, 어느 쪽을 쓰는지 코드에서 구분된다.

얻은 것 중 핵심은 완전성 검사다. switch 문과 달리 switch 식은 모든 값에 대응하는 label이 있어야 한다. enum 상수를 모두 다뤘다면 `default` 없이도 컴파일된다. 이때 `default`를 습관처럼 넣으면 새 상수가 추가돼도 다른 갈래로 조용히 흘러가 버리니, 모든 상수를 명시하는 편이 변화에 강하다.

포기한 것은 제어 흐름의 자유다. 식은 반드시 값 하나로 끝나거나 예외를 던져야 하므로, 식 안에서 `break`·`yield`·`return`·`continue`로 바깥으로 점프할 수 없다. 반복문 안에서 특정 값일 때 `continue`하고 싶다면 switch 식 밖에서 조건을 먼저 처리하거나, 값을 만드는 일과 흐름을 바꾸는 일을 나누는 편이 낫다.

화살표 label은 switch 문에도 쓸 수 있으므로, 값을 만들지 않고 부수 효과만 있는 분기라도 콜론 형태 대신 화살표 형태를 고르면 fall-through 실수를 피할 수 있다.',
 'enum Status { FETCHING, EXPLAINING, QUIZ, DONE, FAILED }

int progress = switch (status) {
    case FETCHING -> 10;
    case EXPLAINING, QUIZ -> 60;
    case DONE -> 100;
    case FAILED -> {
        log.warn("분석 실패");
        yield 0;
    }
};   // 모든 상수를 다뤘으므로 default 불필요

// instanceof 패턴 매칭 (Java 16+)
if (ex instanceof BusinessException be) {
    return be.getErrorCode();
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/language/switch-expressions-and-statements.html'),

-- data/seed/concepts/java/text-block-var.md
('텍스트 블록과 var', 'java', 'BEGINNER',
 '텍스트 블록(Java 15)은 큰따옴표 세 개로 여러 줄 문자열을 그대로 쓰는 문법이고, var(Java 10)는 지역 변수 타입을 컴파일러가 추론하게 하는 키워드다.',
 '텍스트 블록은 여러 줄 글을 메모장에 쓰듯 그대로 붙여 넣을 수 있는 문자열이에요. 줄마다 따옴표와 더하기, `\\n`을 붙이던 번거로움이 사라져요.', '텍스트 블록은 `"""` 다음 줄부터 내용을 쓰는 문자열 리터럴이다. 결과는 일반 `String`과 같고, 컴파일러가 우연한 들여쓰기와 줄 끝 공백을 지우며 줄바꿈을 `\\n`으로 통일한다. `formatted`로 값을 채운다.', '텍스트 블록은 여러 줄 문자열에 필요한 자바 문법을 최소화해 명확성을 얻는다. 그 대가로 들여쓰기 중 무엇이 내용인지를 컴파일러 규칙에 맡기므로, 닫는 `"""`의 위치와 탭·공백 혼용이 결과를 바꾼다.',
 '## 핵심
- 텍스트 블록: `"""` 다음 줄부터 내용을 쓴다. 줄바꿈과 따옴표를 이스케이프하지 않아도 되어 JSON·SQL·프롬프트 문자열이 읽기 쉬워진다. 공통 들여쓰기는 자동으로 제거된다.
- `formatted(...)`로 값을 채운다.
- var: `var list = new ArrayList<String>();`처럼 오른쪽에서 타입이 분명할 때 쓴다. 지역 변수에만 쓸 수 있다.

## AI 코드에서 보이는 모습
테스트의 기대 JSON, LLM 프롬프트 템플릿, 긴 SQL 문자열에 텍스트 블록이 자주 쓰인다.

## 주의
- var는 타입이 사라지는 것이 아니라 컴파일 시점에 정해진다. 오른쪽만 봐서 타입이 안 보이면(`var result = service.process();`) 읽는 사람이 헷갈리므로 쓰지 않는다.
- 필드, 메서드 파라미터, 반환 타입에는 var를 쓸 수 없다.',
 '편지를 쓴다고 생각해 보세요. 예전 방식은 한 줄 쓸 때마다 "여기서 줄 바꿈"이라는 표시를 붙이고 줄끼리 테이프로 이어 붙이는 것과 비슷했어요. 텍스트 블록은 편지지 한 장에 쓰고 싶은 대로 여러 줄을 그대로 적는 방식이에요. 큰따옴표 세 개(`"""`)로 열고 닫으면, 그 사이에 쓴 줄바꿈과 따옴표가 그대로 문자열이 돼요. 안에 큰따옴표가 들어가도 `\\"`처럼 바꿔 쓸 필요가 거의 없어요.

## 용어
- 문자열 리터럴: 코드에 `"Pat Q. Smith"`처럼 직접 적은 글자 값이에요.
- 이스케이프: `\\n`(줄바꿈), `\\"`(따옴표)처럼 특별한 글자를 표현하려고 앞에 `\\`를 붙이는 방법이에요.
- 들여쓰기: 줄 앞의 공백이에요. 텍스트 블록에서는 코드 모양을 맞추려고 넣은 공백은 지워져요.

## 언제 보게 되나
- AI가 만든 코드에서 테스트의 기대 JSON, 긴 SQL, LLM 프롬프트 템플릿을 담을 때 자주 보게 돼요.
- HTML 조각이나 다른 코드 조각을 문자열로 넣을 때도 쓰여요.', '## 핵심
- 여는 `"""` 뒤에는 바로 내용을 쓸 수 없고 줄을 바꿔야 한다. `"""Pat Q. Smith"""`나 `"""red`처럼 같은 줄에 쓰면 오류다.
- 결과는 일반 문자열과 같은 `java.lang.String`이다. 같은 값의 일반 리터럴과 `equals`도, `==`(intern)도 true다.
- 닫는 `"""`를 마지막 줄 다음 줄에 두면 끝에 `\\n`이 붙는다. 마지막 내용 줄 끝에 붙여 쓰면 끝 줄바꿈이 없다.
- `"""...""".formatted(name, phone)`으로 `%s` 자리에 값을 채운다.

## 순서
1. 컴파일러가 소스의 줄 끝(`\\r`, `\\r\\n`)을 모두 `\\n`으로 통일한다.
2. 가장 적게 들여쓴 줄(닫는 `"""` 줄 포함)이 왼쪽 여백을 정하고, 그 왼쪽의 우연한 공백과 각 줄 끝 공백을 지운다. 상대적인 들여쓰기는 내용으로 남는다.
3. `\\t`, `\\040` 같은 이스케이프는 소스가 토큰으로 나뉜 뒤에 처리된다.
- 그래서 `\\040`으로 적은 줄 끝 공백은 지워지지 않고 남는다. 반면 `\\u0020`은 소스를 읽는 가장 이른 단계에서 변환되므로 줄 끝 공백을 남기는 데 쓸 수 없다.

## 주의
- 들여쓰기에 탭과 공백을 섞으면 컴파일러는 둘을 같은 한 글자로 센다. 화면에서 맞아 보여도 제거가 고르지 않게 된다. `-Xlint:text-blocks`로 경고를 켤 수 있다.
- 줄 끝 공백을 남기려면 `\\s`, `\\040`, 문자 치환(`replace`) 중 하나를 쓴다.
- 플랫폼 줄바꿈이 필요하면 `replaceAll("\\n", System.lineSeparator())`로 바꾼다.', '텍스트 블록의 주된 목적은 여러 줄 문자열을 거의 있는 그대로 코드에 넣는 것이다. 이를 위해 들여쓰기를 우연한 공백과 본질적인 공백으로 나눈다. 모든 공백을 내용으로 보면 코드를 다시 들여쓸 때마다 문자열이 바뀌어 오류가 되기 쉽기 때문이다. 대신 무엇이 지워질지는 컴파일러 규칙이 정하므로, 결과를 정확히 알려면 그 규칙을 이해해야 한다.

닫는 `"""`의 위치가 사실상 들여쓰기 제어 수단이다. 닫는 구분자를 왼쪽으로 내리면 우연한 공백이 줄어 각 줄 앞 공백이 남는다. 이 기법은 마지막 줄이 줄바꿈으로 끝날 때만 통하고, 끝 줄바꿈이 없는 블록은 `indent(n)`로 명시적으로 조정해야 한다.

줄 끝 공백 제거와 줄바꿈 정규화도 같은 의도다. 편집기가 줄 끝 공백을 몰래 지우거나 플랫폼마다 줄 끝 문자를 바꿔도 문자열 내용이 보이는 그대로 유지된다. 반면 의도적으로 끝 공백이 필요한 데이터라면 `\\s`, 문자 치환, 울타리 문자 같은 우회가 필요하다.

외부에서 읽은 텍스트를 같은 규칙으로 다루고 싶다면 `stripIndent()`가 컴파일러와 같은 알고리즘으로 들여쓰기를 지우고, `translateEscapes()`가 이스케이프를 처리한다. 다만 `translateEscapes()`는 유니코드 이스케이프는 처리하지 않는다. 긴 텍스트 블록을 람다 안에 직접 넣기보다 변수로 빼 두는 편이 읽기 쉽다.',
 'String body = """
        {
          "email": "%s",
          "nickname": "vibecoder"
        }
        """.formatted(email);

mockMvc.perform(post("/api/auth/signup")
        .contentType(MediaType.APPLICATION_JSON)
        .content(body));

var users = new ArrayList<User>();       // 타입이 오른쪽에 드러난다
for (var entry : countByCategory.entrySet()) {
    System.out.println(entry.getKey() + "=" + entry.getValue());
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/text-blocks/index.html'),

-- data/seed/concepts/java/virtual-thread.md
('가상 스레드 (Java 21)', 'java', 'SENIOR',
 '가상 스레드는 Java 21에 정식 도입된 가벼운 스레드다. 운영체제 스레드 하나 위에서 수많은 가상 스레드가 번갈아 실행되어, I/O 대기가 많은 서버에서 요청마다 스레드를 써도 자원이 부족해지지 않는다.',
 '가상 스레드는 아주 가볍게 많이 만들 수 있는 일꾼이에요. 기다리는 동안에는 자리를 비켜 주기 때문에, 적은 수의 진짜 일꾼(운영체제 스레드)으로 아주 많은 일을 동시에 맡을 수 있어요.', '가상 스레드는 `java.lang.Thread`의 한 종류로, `Thread.ofVirtual().start(...)`나 `Executors.newVirtualThreadPerTaskExecutor()`로 만든다. 블로킹 I/O를 만나면 캐리어 스레드에서 내려와 다른 가상 스레드가 그 스레드를 쓰게 한다.', '가상 스레드는 스레드를 희소 자원에서 값싼 자원으로 바꿔 요청당 스레드 방식의 처리량을 높인다. 지연 시간은 줄지 않으며, 풀링처럼 비싼 스레드를 아끼던 관행은 버려야 한다.',
 '## 핵심
- **Java 21부터** 쓸 수 있다. 바이브노트 백엔드는 Java 17이라 쓰지 않는다.
- DB·HTTP 응답을 기다리는 동안 가상 스레드가 운영체제 스레드를 내려놓으므로, 블로킹 코드를 그대로 두고도 동시 처리량이 늘어난다.
- 만들기: `Thread.ofVirtual().start(...)`, `Executors.newVirtualThreadPerTaskExecutor()`.
- Spring Boot 3.2 이상 + Java 21이면 `spring.threads.virtual.enabled=true` 한 줄로 웹 요청 처리와 `@Async`에 가상 스레드를 쓴다.

## 주의
- CPU 계산이 많은 작업은 빨라지지 않는다. 효과는 I/O 대기가 많을 때 난다.
- 가상 스레드는 싸게 만드는 것이 전제라 풀링하지 않는다.
- 동시 요청이 늘어나는 만큼 DB 커넥션 풀이나 외부 API 한도가 먼저 병목이 된다. 동시성 제한은 세마포어 등으로 따로 건다.
- 가상 스레드에서 ThreadLocal에 큰 객체를 담으면 수가 많아 메모리를 크게 쓴다.',
 '식당 테이블을 떠올려 보세요. 손님이 음식을 기다리는 동안에도 테이블을 차지하고 있으면, 테이블 수만큼만 손님을 받을 수 있어요. 그런데 기다리는 동안 잠시 자리를 비켜 주고 음식이 나오면 다시 앉을 수 있다면, 같은 테이블로 훨씬 많은 손님을 받을 수 있겠죠. 가상 스레드가 그런 방식이에요. DB 응답이나 네트워크 응답을 기다리는 동안 운영체제 스레드를 다른 가상 스레드에게 넘겨줘요. 그래서 한 프로그램 안에서 수백만 개까지도 만들 수 있어요.

## 용어
- 스레드: 프로그램 안에서 동시에 일을 처리하는 가장 작은 실행 단위예요.
- 플랫폼 스레드: 운영체제 스레드를 얇게 감싼 기존 방식의 스레드예요. 수가 운영체제 스레드 수에 묶여요.
- 블로킹 I/O: 파일·네트워크·DB 응답이 올 때까지 멈춰서 기다리는 작업이에요.
- 캐리어: 가상 스레드를 실제로 태워 실행해 주는 플랫폼 스레드예요.

## 언제 보게 되나
- AI가 만든 최신 자바 서버 코드에서 요청마다 스레드를 하나씩 쓰는 구조를 가볍게 만들 때 보게 돼요.
- `Executors.newVirtualThreadPerTaskExecutor()`를 `try` 괄호 안에서 여는 코드가 흔해요.', '## 핵심
- 플랫폼 스레드는 평생 하나의 운영체제 스레드를 붙잡으므로 개수가 운영체제 스레드 수로 제한된다. 가상 스레드는 특정 운영체제 스레드에 묶이지 않는다.
- `Thread.ofVirtual()`은 `Thread.Builder`를 돌려준다. `.name("worker-", 0)`처럼 이름 규칙을 정하고 `start(task)`로 시작한다.
- `newVirtualThreadPerTaskExecutor()`가 만든 `ExecutorService`는 스레드 풀을 쓰지 않고, `submit`할 때마다 새 가상 스레드를 만든다. `Future.get()`은 그 작업이 끝날 때까지 기다린다.

## 순서
1. 자바 런타임이 가상 스레드를 플랫폼 스레드(캐리어)에 올린다(mount). 그 플랫폼 스레드의 실행 시점은 운영체제가 정한다.
2. 가상 스레드가 블로킹 I/O를 호출하면 런타임이 가상 스레드를 멈추고 캐리어에서 내린다(unmount).
3. 비게 된 캐리어에 런타임 스케줄러가 다른 가상 스레드를 올린다.
- 이 순서 덕분에 동기 스타일로 블로킹 API를 그대로 써도 운영체제 스레드가 놀지 않는다.

## 주의
- 대부분의 시간을 I/O 대기로 보내는 작업에 맞다. 오래 걸리는 CPU 집약 작업용이 아니다.
- 가상 스레드는 풀링하지 않는다. 작업 하나마다 가상 스레드 하나를 만든다.
- 스레드 로컬 변수를 지원하지만, JVM 하나에 가상 스레드가 수백만 개일 수 있으니 신중히 쓴다.', '가상 스레드는 가상 메모리와 비슷한 발상이다. 운영체제가 큰 가상 주소 공간을 적은 RAM에 대응시키듯, 런타임이 수많은 가상 스레드를 적은 운영체제 스레드에 대응시킨다. 그 결과 요청 하나에 스레드 하나를 쓰는 방식에서 동시에 처리하는 요청 수를 늘려 처리량을 높인다. 지연 시간을 줄이는 기술은 아니다.

얻는 효과는 코드 스타일에 달려 있다. 블로킹이 싸지므로 단순한 동기 스타일과 블로킹 I/O API를 쓰라고 권하고, 그렇게 쓴 코드가 디버거·프로파일러·스레드 덤프로 관찰하기도 쉽다. 반대로 작업마다 스레드를 두지 않는 비동기 프레임워크에서는 큰 이점을 기대하기 어렵고, 동기 블로킹 코드와 비동기 프레임워크를 섞는 것은 피해야 한다.

버려야 할 관행은 스레드 풀이다. 풀은 희소 자원을 나누려고 만든 것이고 동시성 제한은 부수 효과일 뿐이다. 외부 자원 때문에 동시 실행 수를 제한해야 하면 세마포어로 일부 가상 스레드를 막는다. 세마포어에 쌓이는 대기 스레드는 풀의 작업 대기열과 구조상 같다.

운영 위험도 있다. 가상 스레드가 캐리어를 놓지 못하는 고정(pinning)이 생길 수 있고, 네이티브 메서드나 외부 함수를 실행할 때가 그 예다. `jdk.VirtualThreadPinned` 이벤트가 기본 20ms 기준으로 이를 알린다. 스레드 로컬로 트랜잭션·사용자 ID 같은 문맥을 담는 것은 괜찮지만, 문서는 더 안전하고 효율적인 scoped values도 검토하라고 한다.',
 '# application.yml (Spring Boot 3.2+, Java 21)
spring:
  threads:
    virtual:
      enabled: true

// 직접 사용
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    List<Future<String>> futures = urls.stream()
            .map(url -> executor.submit(() -> httpGet(url)))   // 요청마다 가상 스레드
            .toList();
    for (Future<String> f : futures) {
        System.out.println(f.get().length());
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/21/core/virtual-threads.html'),

-- ───────────── spring ─────────────

-- data/seed/concepts/spring/actuator.md
('Actuator (헬스 체크·메트릭)', 'spring', 'BEGINNER',
 'Spring Boot Actuator는 애플리케이션 상태 확인(health), 메트릭, 설정 정보 같은 운영용 엔드포인트를 /actuator 아래에 제공한다.',
 'Actuator는 앱에 달린 계기판 같아요. `/actuator/health` 같은 주소로 앱이 지금 건강한지 코드를 열지 않고도 밖에서 확인할 수 있게 해 줘요.', 'Actuator는 health 같은 내장 엔드포인트를 HTTP나 JMX로 노출한다. HTTP에서는 `/actuator` 뒤에 엔드포인트 ID가 붙고, 노출 범위는 `management.endpoints.web.exposure.include`로 정한다.', 'Actuator는 접근 허용(access)과 노출(exposure)을 나누고 HTTP에는 기본으로 health만 연다. 운영 정보를 쉽게 얻는 대신, 무엇을 열고 어떻게 보호할지는 개발자가 직접 책임진다.',
 '## 핵심
- `spring-boot-starter-actuator` 의존성을 추가하면 `/actuator/health`가 열린다. DB 연결 같은 하위 상태도 함께 점검한다.
- 웹에는 기본적으로 health만 노출된다. 나머지는 `management.endpoints.web.exposure.include`로 고른다.
- 로드밸런서·컨테이너 오케스트레이터의 헬스 체크, 배포 후 확인에 쓴다.
- 메트릭은 Micrometer로 수집해 Prometheus 같은 모니터링 도구로 보낸다.

## 주의
- `env`, `heapdump`, `configprops`는 비밀 값이나 메모리 내용이 드러날 수 있다. 공개 포트에 열지 않는다.
- `include: "*"` 설정은 개발용으로만 쓴다.
- Spring Security를 쓰면 actuator 경로의 접근 규칙도 따로 정한다.',
 '자동차 계기판을 떠올려 보세요. 보닛을 열지 않아도 연료와 엔진 온도를 볼 수 있죠. Actuator는 실행 중인 스프링 부트 앱에 이런 계기판을 붙여 줘요. 가장 많이 쓰는 것은 health 엔드포인트로, 앱의 기본 건강 상태를 알려 줘요.

## 용어
- 엔드포인트: 앱 상태를 보거나 조작하는 창구예요. health처럼 이미 들어 있는 것도 있고 직접 만들 수도 있어요.
- 노출(exposure): 엔드포인트를 HTTP나 JMX로 밖에서 접근할 수 있게 여는 일이에요.
- `/actuator/health`: health 엔드포인트의 기본 주소예요. HTTP에서는 `/actuator` 뒤에 엔드포인트 이름이 붙어요.

## 언제 보게 되나
- 배포한 뒤 앱이 제대로 떴는지 확인할 때 이 주소를 호출해요.
- 쿠버네티스 같은 환경에서 앱이 살아 있는지, 요청을 받을 준비가 됐는지 묻는 주소로도 써요.

보안 때문에 처음에는 HTTP로 health만 열려 있어요. 다른 엔드포인트를 더 열 때는 민감한 정보가 담겨 있지 않은지 먼저 확인하는 습관을 들이세요.', '## 핵심
- 엔드포인트는 접근이 허용되고(access) 노출되어야(exposure) 쓸 수 있다. 내장 엔드포인트는 이 조건을 만족할 때만 자동 구성된다.
- HTTP 노출은 `management.endpoints.web.exposure.include`·`exclude`로 정한다. 기본으로는 health만 HTTP에 노출된다.
- 접근 권한은 엔드포인트마다 `management.endpoint.<id>.access`로 정한다. 기본으로 shutdown과 heapdump를 뺀 엔드포인트는 접근이 제한되지 않는다.
- health 그룹(`management.endpoint.health.group.<이름>.include=db`)으로 원하는 지표만 묶을 수 있다. 쿠버네티스에서는 `/actuator/health/liveness`·`/actuator/health/readiness`가 따로 열린다.

## 순서
1. 열 엔드포인트에 민감한 정보가 담겼는지 확인한다.
2. 방화벽 뒤에 두거나 Spring Security로 보호한다.
3. 그다음 `exposure.include`를 넓힌다.
노출부터 넓히면 보호 규칙이 생기기 전까지 정보가 그대로 열리므로 이 순서를 지킨다.

## 주의
- Spring Security가 있으면 CSRF 보호가 기본으로 켜져 있어, POST가 필요한 shutdown·loggers나 PUT·DELETE 요청은 403을 받는다.
- 응답이 10초를 넘는 health 지표는 경고 로그를 남긴다. 기준은 `management.endpoint.health.logging.slow-indicator-threshold`로 바꾼다.', '## 설계 의도
- 접근 허용과 노출을 분리해 "호출할 수 있는가"와 "원격에서 보이는가"를 따로 통제한다. HTTP 기본 노출을 health로 좁힌 것은 편의보다 안전을 고른 결과다.
- `/env`·`/configprops`·`/quartz`의 값은 기본으로 `******`로 가려진다. 값을 바로 읽는 편의를 포기하고 유출 위험을 줄였다.

## 다른 선택지와 기준
- Spring Security가 있고 다른 `SecurityFilterChain`이 없으면 Boot가 health를 뺀 actuator를 보호한다. 직접 `SecurityFilterChain`을 정의하면 자동 구성이 완전히 물러나므로, `EndpointRequest.toAnyEndpoint()`로 actuator 규칙을 만들고 나머지 경로용 체인도 따로 둔다.
- 관리 포트(`management.server.port`)를 분리하면 보안상 이점이 있지만, 관리 컨텍스트는 본 앱과 포트·커넥션 풀을 공유하지 않는다.

## 실제 위험
- 분리된 포트의 프로브는 본 앱이 새 연결을 받지 못해도 성공할 수 있다. liveness·readiness 그룹은 메인 포트에도 두는 편이 낫다.
- 모든 인스턴스가 공유하는 외부 시스템을 readiness에 넣으면, 그 시스템이 내려갈 때 인스턴스가 모두 서비스에서 빠진다. 빼면 호출하는 쪽에서 서킷 브레이커 등으로 실패를 다뤄야 한다.',
 '# application.yml
management:
  endpoints:
    web:
      exposure:
        include: health, info, metrics
  endpoint:
    health:
      show-details: when-authorized

# 확인
GET /actuator/health   ->  {"status":"UP"}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/actuator/endpoints.html'),

-- data/seed/concepts/spring/aop.md
('AOP (관점 지향 프로그래밍)', 'spring', 'SENIOR',
 'AOP는 로깅·트랜잭션·권한 확인처럼 여러 곳에 반복되는 부가 기능을 핵심 로직과 분리해 한곳에서 적용하는 기법이다. 스프링은 프록시 객체로 이를 구현한다.',
 'AOP는 여러 방에 같은 화재경보기를 하나씩 설치하는 대신, 건물 전체에 경보 시스템을 한 번에 까는 것과 비슷해요. 트랜잭션처럼 여러 클래스에 걸친 일을 한곳에 모아 적용해요.', '`@Aspect` 클래스에 Pointcut 표현식과 Advice(`@Before`, `@AfterReturning`, `@Around` 등)를 정의하면, 스프링 AOP가 프록시로 대상 메서드 실행 앞뒤에 그 동작을 끼워 넣는다.', '스프링 AOP는 런타임 프록시로 위빙해 별도 컴파일러 없이 쓸 수 있는 대신, 조인 포인트를 메서드 실행으로만 한정한다.',
 '## 핵심
- Aspect(부가 기능 모듈), Advice(언제 무엇을 할지: `@Before`, `@Around` 등), Pointcut(어디에 적용할지)으로 구성된다.
- 스프링 AOP는 빈을 프록시로 감싸 메서드 호출 앞뒤에 끼어든다. `@Transactional`도 이 방식이다.

## 주의
- 같은 클래스 안에서 자기 메서드를 호출(self-invocation)하면 프록시를 거치지 않아 AOP가 적용되지 않는다.
- private 메서드에는 적용되지 않는다.
- 너무 넓은 Pointcut은 어디서 무엇이 실행되는지 추적하기 어렵게 만든다.',
 '건물마다 방이 많다고 생각해 보세요. 방마다 직접 경보기를 달면 하나를 바꿀 때 모든 방을 돌아다녀야 해요. 대신 건물 전체를 덮는 경보 시스템을 한 번 깔면 관리가 한곳에서 끝나요. AOP는 트랜잭션 관리처럼 여러 클래스에 공통으로 필요한 일을 이렇게 한곳에 모으는 방법이에요.

## 용어
- Aspect: 여러 클래스에 걸친 관심사(예: 트랜잭션 관리)를 묶은 모듈이에요. 스프링에서는 `@Aspect`를 붙인 평범한 클래스로 만들 수 있어요.
- Join point: 프로그램 실행 중 끼어들 수 있는 지점이에요. 스프링 AOP에서는 항상 메서드 실행을 뜻해요.
- Advice: 그 지점에서 실제로 하는 일이에요. 메서드 실행 전(before), 후(after), 앞뒤를 감싸는(around) 종류가 있어요.
- Pointcut: 어느 지점에 Advice를 적용할지 고르는 조건이에요.

## 언제 보게 되나
`@Aspect`가 붙은 클래스나 `execution(...)` 같은 표현식을 보면 AOP 코드예요. 처음에는 "어디에(Pointcut) 무엇을(Advice) 하는지"만 읽어 내도 충분해요.', '## 핵심
- Pointcut은 조인 포인트를 고르는 조건이고, 스프링은 기본으로 AspectJ 포인트컷 표현식 언어를 쓴다.
- Advice는 Pointcut과 연결되어, 조건에 맞는 모든 조인 포인트에서 실행된다.
- Advice 파라미터는 정적 타입이라 `Object` 배열 대신 반환값 타입 같은 알맞은 타입으로 받는다.

## 실행 시점
- `@Before`: 메서드 실행 전에 돈다. 예외를 던지지 않는 한 실행 흐름을 막지 못한다.
- `@AfterReturning`: 메서드가 예외 없이 정상 반환한 뒤 돈다.
- `@AfterThrowing`: 메서드가 예외를 던지고 끝났을 때 돈다.
- `@After`: 정상이든 예외든 끝나기만 하면 돈다(finally와 같다).
- `@Around`: 메서드 호출 앞뒤를 감싼다. 원래 메서드로 진행할지, 자기 값을 반환하거나 예외를 던져 건너뛸지를 직접 정한다.

## 주의
- 필요한 동작을 할 수 있는 가장 약한 Advice를 고른다. 반환값으로 캐시를 갱신하는 정도라면 `@Around`보다 `@AfterReturning`이 낫다.
- `@Around`에서는 `proceed()`를 직접 호출해야 하므로, 빠뜨리면 원래 메서드가 실행되지 않는다. 더 구체적인 Advice는 이런 실수 자체를 막는다.', '## 설계 의도
- 스프링 AOP는 다른 순수 자바 AOP 프레임워크처럼 런타임에 위빙한다. AspectJ 컴파일러나 로드 타임 위빙 없이 쓸 수 있는 대신, 조인 포인트는 메서드 실행으로만 한정된다.
- 대상 객체는 항상 프록시로 감싸이고, 프록시는 JDK 동적 프록시나 CGLIB 프록시다. Advice는 조인 포인트를 둘러싼 인터셉터 체인으로 표현된다.
- 용어는 직관적이지 않지만 스프링 고유 용어를 만들지 않고 일반 AOP 용어를 그대로 따랐다.

## 다른 선택지와 기준
- Aspect는 `@Aspect` 애너테이션 방식(@AspectJ 스타일)이나 스키마 기반 방식으로 만들 수 있다.
- Introduction으로 기존 빈에 새 인터페이스와 구현을 덧붙일 수 있다(예: `IsModified` 인터페이스로 캐싱 단순화).
- Advice 종류는 가장 덜 강력한 것을 고른다. `@Around`는 모든 경우를 덮지만 프로그래밍 모델이 복잡해지고 실수 여지가 커진다.

## 실제 가치
Pointcut은 객체 상속 구조와 무관하게 Advice를 겨냥하게 해 준다. 예를 들어 서비스 계층의 모든 비즈니스 메서드처럼 여러 객체에 흩어진 메서드에 선언적 트랜잭션을 한 번에 적용할 수 있다. 단순 인터셉션만 제공하던 이전 기술과 구분되는 지점이 이것이다.',
 '@Aspect
@Component
public class TimingAspect {

    @Around("execution(* com.example..service.*.*(..))")
    public Object measure(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.currentTimeMillis();
        try {
            return pjp.proceed();
        } finally {
            long ms = System.currentTimeMillis() - start;
            System.out.println(pjp.getSignature() + " " + ms + "ms");
        }
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/aop/introduction-defn.html'),

-- data/seed/concepts/spring/async.md
('@Async 비동기 실행', 'spring', 'JUNIOR',
 '@Async를 붙인 메서드는 부르면 호출한 쪽이 바로 반환되고, 실제 실행은 Spring `TaskExecutor`에 제출된 작업에서 일어난다. 호출자는 기다리지 않고 다른 일을 하다가, 값이 필요하면 `Future`의 `get()`으로 받는다.',
 '@Async는 세탁소에 옷을 맡기고 영수증만 받아 바로 나오는 것과 같아요. 메서드를 부른 쪽은 기다리지 않고, 실제 일은 다른 스레드가 맡아서 해요.', '`@EnableAsync`로 켜고 메서드에 `@Async`를 붙이면, 호출은 즉시 반환되고 실제 실행은 Spring `TaskExecutor`에 제출된 작업에서 일어난다. 값을 돌려주려면 `Future`나 `CompletableFuture`를 반환한다.', '`@Async`는 실행을 `TaskExecutor` 추상화에 맡겨 Java SE와 Jakarta EE 환경의 차이를 감춘다. 대신 `void` 메서드의 예외는 호출자에게 전달되지 않아 따로 처리해야 한다.',
 '## 핵심
- 설정 클래스에 `@EnableAsync`를 붙인다.
- 반환 타입은 `void` 또는 `CompletableFuture<T>`.
- Boot는 `ThreadPoolTaskExecutor`를 자동 구성한다. 이 실행기는 core·max 크기와 큐 용량을 빈 속성으로 설정한다.

## 주의
- `void` 메서드의 예외는 호출자에게 전달되지 않는다. 메서드 안에서 잡아 실패 상태를 기록하거나 `AsyncUncaughtExceptionHandler`를 둔다.
- 큐 용량은 기본으로 제한이 없어, 스레드가 모두 바쁠 때 작업이 계속 쌓이면 `OutOfMemoryError`가 날 수 있다. 큐가 무제한이면 max 크기도 효과가 없으니 큐 용량을 정해 둔다.',
 '세탁소를 떠올려 보세요. 옷을 맡기면 직원이 영수증을 주고, 나는 세탁이 끝날 때까지 기다리지 않고 다른 볼일을 봐요. 세탁은 가게 안쪽에서 따로 진행되죠. `@Async`를 붙인 메서드도 이렇게, 부른 쪽은 곧바로 다음 줄로 넘어가고 실제 일은 뒤에서 다른 스레드가 처리해요.

## 용어
- 스레드: 프로그램 안에서 일을 하나씩 처리하는 작업자예요.
- 스레드 풀: 작업자 여러 명을 미리 두고 일을 나눠 맡기는 묶음이에요.
- `TaskExecutor`: 스프링에서 "이 일을 실행해 줘"라고 맡기는 창구예요. 맡긴 일을 언제 돌릴지는 이 창구가 정해요.
- `Future`: 세탁소 영수증처럼, 나중에 결과를 찾아갈 수 있는 표예요.

## 언제 보게 되나
결과를 돌려주는 `@Async` 메서드라면 반환 타입이 `Future`나 `CompletableFuture`로 되어 있는 걸 보게 돼요. 설정 클래스에 `@EnableAsync`가 함께 있어야 동작한다는 것부터 기억해 두세요.', '## 핵심
- `@Configuration` 클래스에 `@EnableAsync`를 붙여야 `@Async`가 동작한다(`@Scheduled`는 `@EnableScheduling`).
- 값을 돌려주려면 반환 타입이 `Future`여야 한다. `CompletableFuture`를 쓰면 다음 처리 단계와 바로 조합할 수 있다.
- XML로 켤 때는 `<task:annotation-driven executor="myExecutor"/>`처럼 `@Async` 메서드를 돌릴 실행기를 `executor` 속성으로 지정한다.

## 순서
1. 호출자가 `@Async` 메서드를 부르면 즉시 반환된다.
2. 실제 실행은 `TaskExecutor`에 제출된 작업으로 큐에 들어간다.
3. `TaskExecutor`가 내부 규칙에 따라 언제 실행할지 정한다.
4. `Future`를 반환했다면 호출자는 다른 일을 하다가 `get()`으로 결과를 받는다.

## 주의
- `void` 메서드에서 던진 예외는 잡히지 않고 호출자에게 전달되지 않는다. `AsyncUncaughtExceptionHandler`로 처리한다. `Future`를 반환하면 예외는 `get()`을 부를 때 던져진다.
- `ThreadPoolTaskExecutor`는 활성 스레드가 core 크기보다 적으면 빈 스레드를 쓰고, core에 닿으면 큐에 넣고, 큐가 가득 차야 max 크기까지 스레드를 늘린다. max까지 차면 작업을 거부한다.', '## 설계 의도
- `TaskExecutor`는 `java.util.concurrent.Executor`와 같은 모양의 인터페이스(`execute(Runnable)`)다. Java SE와 Jakarta EE 환경의 차이를 이 추상화 뒤로 숨긴다.
- "executor"라는 이름은 실제 구현이 풀이라는 보장이 없음을 뜻한다. 단일 스레드이거나 동기 실행일 수도 있다.
- `@Async`에 XML 대응이 없는 이유는, 메서드가 처음부터 비동기로 설계되어야지 밖에서 비동기로 다시 선언할 대상이 아니라고 보기 때문이다.

## 다른 선택지와 기준
- `ThreadPoolTaskExecutor`: 가장 많이 쓰인다. `ThreadPoolExecutor` 설정(core·max 크기, 큐 용량)을 빈 속성으로 열고, 일시 정지·재개와 우아한 종료를 지원한다.
- `SimpleAsyncTaskExecutor`: 스레드를 재사용하지 않고 호출마다 새 스레드를 만든다. 동시 실행 한도를 둘 수 있고, `virtualThreads` 옵션으로 JDK 21 가상 스레드를 쓴다.
- 다른 종류의 `Executor`에 맞춰야 하면 `ConcurrentTaskExecutor`를 쓴다.
- `TaskDecorator`로 제출된 작업을 감싸 실행 전후 동작(로깅 등)을 끼워 넣을 수 있다.

## 실제 위험
`void` 반환은 예외가 조용히 사라지는 경로가 된다. 실패를 알아야 하는 작업이면 `Future` 계열을 반환하거나 `AsyncUncaughtExceptionHandler`를 반드시 둔다.',
 '@Configuration
@EnableAsync
public class AsyncConfig { }

@Service
public class AnalysisWorker {

    @Async
    public void run(long analysisId) {
        try {
            pipeline.execute(analysisId);
            statusService.markDone(analysisId);
        } catch (Exception e) {
            log.error("분석 실패 id={}", analysisId, e);
            statusService.markFailed(analysisId, e.getMessage());
        }
    }
}

// Controller → Service가 저장 후 다른 빈의 @Async 메서드 호출 → 즉시 202 응답',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/integration/scheduling.html'),

-- data/seed/concepts/spring/auto-configuration.md
('스프링 부트 자동 구성', 'spring', 'JUNIOR',
 '자동 구성(Auto-configuration)은 클래스패스에 있는 라이브러리와 설정값을 보고 필요한 빈을 스프링 부트가 알아서 등록해 주는 기능이다.',
 '자동 구성은 이사 갈 때 짐을 보고 알아서 가구를 배치해 주는 도우미 같아요. 추가한 라이브러리를 보고 스프링 부트가 필요한 설정을 대신 만들어 줘요.', '`@SpringBootApplication`(또는 `@EnableAutoConfiguration`)을 붙이면 Boot가 클래스패스의 jar를 보고 빈을 구성한다. 원치 않는 구성은 `exclude`·`excludeName`이나 `spring.autoconfigure.exclude`로 끈다.', '자동 구성은 비침투적이라 내 빈을 정의하면 해당 부분이 물러난다. 대신 공개 API로 보장되는 것은 자동 구성 클래스 이름뿐이고, 안쪽 설정 클래스와 빈 메서드는 내부용이다.',
 '## 핵심
- 예: HSQLDB가 클래스패스에 있고 DB 연결 빈을 직접 정의하지 않았다면 메모리 DB가 자동으로 구성된다.
- 자동 구성은 "내가 같은 빈을 직접 정의하지 않았을 때만" 동작한다(조건부 등록). 직접 정의하면 그쪽이 우선한다.
- 원치 않는 자동 구성 클래스는 `@SpringBootApplication`의 `exclude` 속성으로 끈다.

## 주의
- 어떤 자동 구성이 왜 적용됐는지 알려면 `--debug`로 실행해 콘솔에 찍히는 조건 평가 보고서를 본다.
- `@SpringBootApplication`이나 `@EnableAutoConfiguration`은 둘 중 하나만, 주 `@Configuration` 클래스에 한 번만 붙인다.
- 자동 구성 클래스에서 공개 API로 보는 것은 클래스 이름뿐이다. 안쪽의 중첩 설정 클래스나 빈 메서드는 내부용이라 직접 쓰지 않는다.',
 '이사를 도와주는 사람을 떠올려 보세요. 침대와 책상이 들어오는 걸 보고 "여기는 침실이겠구나" 하고 알아서 배치해 줘요. 내가 직접 놓은 가구가 있으면 그 자리는 건드리지 않아요. 스프링 부트의 자동 구성도 이렇게 내가 추가한 라이브러리를 보고 필요한 설정을 대신 만들어 줘요.

## 용어
- 클래스패스: 내가 추가한 jar 의존성이 올라가는 자리로, 자동 구성은 여기에 무엇이 있는지 보고 움직여요.
- `DataSource`: DB 연결을 맡는 빈이에요. 내가 직접 만들면 Boot가 준비한 기본 내장 DB 지원은 물러나요.
- `@SpringBootApplication`: 메인 클래스에 붙는 애너테이션으로, 자동 구성을 켜는 역할도 해요.

## 언제 보게 되나
- 예를 들어 HSQLDB가 클래스패스에 있고 DB 연결 빈을 직접 만들지 않았다면, Boot가 메모리 DB를 알아서 구성해요.
- 메인 클래스에 `@SpringBootApplication`이 붙어 있다면 그 앱은 자동 구성을 켜 둔 거예요.

궁금하면 앱을 `--debug`로 실행해 보세요. 어떤 자동 구성이 왜 적용됐는지 콘솔에 보고서가 찍혀요.', '## 핵심
- 자동 구성은 `@Configuration` 클래스 하나에 `@EnableAutoConfiguration`이나 `@SpringBootApplication`을 붙여야 켜진다. 둘 중 하나만, 주 설정 클래스에 한 번만 붙인다.
- 내 `DataSource` 빈을 추가하면 기본 내장 DB 지원이 물러난다.
- 엔티티·Spring Data 리포지토리 같은 것은 기본 자동 구성 패키지에서 찾으며, 이 패키지는 `@EnableAutoConfiguration`(직접 붙였거나 `@SpringBootApplication`에 들어 있는 것)이 정한다. 다른 패키지는 `@AutoConfigurationPackage`로 더한다.

## 끄는 방법
- 클래스를 알면 `@SpringBootApplication(exclude = { DataSourceAutoConfiguration.class })`.
- 클래스가 클래스패스에 없으면 `excludeName`에 전체 이름을 쓴다.
- 설정 파일에서는 `spring.autoconfigure.exclude`를 쓴다. 애너테이션과 속성을 함께 써도 된다.

## 디버깅 순서
1. 이상한 빈이 생기면 먼저 `--debug`로 실행해 조건 보고서를 본다.
2. 원인이 된 자동 구성 클래스 이름을 찾는다.
3. 그 이름으로 `exclude`하거나 내 빈을 정의해 대체한다.
짐작으로 빈을 덮어쓰기보다 보고서부터 보는 편이 진짜 원인을 찾기 쉽다.', '## 설계 의도
- 자동 구성은 비침투적이다. 언제든 내 설정을 정의해 자동 구성의 특정 부분만 대체할 수 있어, 문서도 이를 자동 구성을 점진적으로 바꿔 나가는 방식으로 설명한다.
- 켜는 지점을 `@EnableAutoConfiguration` 하나로 모았다. 여러 곳에 붙이지 말고 주 `@Configuration` 클래스 한 곳에만 둔다.

## 공개 API의 경계
- 자동 구성 클래스는 public이지만 공개 API로 보는 것은 클래스 이름뿐이다. 이름은 끄는 데 쓰라고 공개된 것이다.
- 안쪽의 중첩 설정 클래스나 빈 메서드는 내부용이며, 문서도 이를 직접 쓰지 말라고 권한다.

## 다른 선택지와 기준
- 특정 자동 구성이 맞지 않으면 내 빈을 정의해 물러나게 하는 방법과 `exclude`로 아예 끄는 방법이 있다. 일부만 바꾸고 싶으면 빈 정의, 그 기능 전체가 필요 없으면 `exclude`가 맞다.
- 끌 클래스가 클래스패스에 없으면 `excludeName`, 설정 파일에서 끄려면 `spring.autoconfigure.exclude` 속성을 쓴다.
- 어떤 자동 구성이 왜 적용됐는지는 `--debug`가 남기는 조건 보고서가 근거다.',
 '# application.yml 만으로 DataSource와 MyBatis SqlSessionFactory가 자동 구성된다
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/app
    username: app
    password: change-me
mybatis:
  mapper-locations: classpath:mapper/**/*.xml',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/using/auto-configuration.html'),

-- data/seed/concepts/spring/bean-scope.md
('빈 스코프', 'spring', 'JUNIOR',
 '빈 스코프는 빈 인스턴스가 얼마나 오래, 몇 개 존재하는지를 정한다. 기본은 싱글톤이고, 필요하면 prototype·request·session 스코프를 쓴다.',
 '빈 스코프는 물건을 모두가 같이 쓰는 공용품으로 둘지, 손님마다 새로 내주는 일회용품으로 둘지 정하는 규칙이에요. 기본은 하나를 모두가 같이 쓰는 싱글톤이에요.', '스코프는 빈 정의 하나로 인스턴스가 몇 개, 얼마 동안 만들어지는지 정한다. singleton은 컨테이너에 하나, prototype은 주입·`getBean()` 요청마다 새로, request·session은 HTTP 요청·세션마다 하나다.', '기본 싱글톤은 인스턴스를 캐시해 공유하므로 상태 없는 빈에 맞는다. 더 짧은 스코프 빈을 긴 스코프에 넣으려면 스코프 프록시라는 간접 계층을 받아들여야 한다.',
 '## 핵심
- singleton: 컨테이너당 하나. 대부분의 서비스·매퍼가 여기에 해당한다.
- prototype: 요청할 때마다 새로 만든다. 컨테이너는 만든 뒤 소멸을 관리하지 않는다.
- request·session: 웹 요청·HTTP 세션마다 하나. 요청 추적 ID처럼 요청 단위 정보를 담을 때 쓴다.

## 실무에서
- 대부분은 싱글톤 + 상태 없는(stateless) 빈으로 충분하다. 다른 스코프가 필요해 보이면 먼저 "메서드 파라미터로 넘기면 되지 않나"를 생각한다.
- 싱글톤 빈이 더 짧은 스코프(request·prototype) 빈을 쓰려면 `ObjectProvider`로 꺼내거나 스코프 프록시(`proxyMode`)를 쓴다.

## 주의
- 싱글톤 빈이 prototype 빈을 생성자로 주입받으면 처음 한 번만 만들어진다.
- 싱글톤 빈에 변경 가능한 필드를 두면 요청끼리 값이 섞인다(동시성 문제).',
 '카페를 떠올려 보세요. 정수기는 하나를 모든 손님이 같이 써요. 반면 컵은 손님마다 새로 내주고, 손님이 떠나면 치워요. 스프링의 빈도 이렇게 "하나를 모두가 공유할지", "요청마다 새로 만들지"를 정할 수 있고, 이 규칙을 스코프라고 불러요.

## 용어
- 빈: 스프링 컨테이너가 만들어 관리하는 객체예요.
- singleton(싱글톤): 컨테이너 안에 딱 하나만 만들어 모두가 같이 쓰는 방식이에요. 따로 정하지 않으면 이게 기본이에요.
- prototype(프로토타입): 빈을 달라고 할 때마다 새로 만들어 주는 방식이에요.
- request·session: 웹 앱에서 HTTP 요청 하나, 또는 로그인 세션 하나마다 따로 만드는 방식이에요.

## 언제 보게 되나
대부분의 서비스 클래스는 기본값인 싱글톤이라 스코프 설정을 볼 일이 드물어요. 요청마다 다른 값을 담아야 하는 객체를 만들 때 request나 session 스코프를 만나게 돼요. 그때는 "이 객체가 누구와 공유되는가"를 먼저 떠올려 보세요.', '## 핵심
- singleton: 컨테이너가 정확히 한 인스턴스를 만들어 싱글톤 캐시에 두고, 이후 모든 요청에 그 객체를 돌려준다.
- prototype: 다른 빈에 주입되거나 `getBean()`으로 요청될 때마다 새 인스턴스를 만든다. 상태가 있는 빈은 prototype, 상태 없는 빈은 singleton이 원칙이다.
- request·session: 요청(또는 세션)마다 인스턴스가 따로 생기고, 그 요청이 끝나거나 세션이 버려지면 함께 버려진다. 다른 요청은 그 상태 변화를 보지 못한다.
- request·session·application·websocket 스코프는 웹용 `ApplicationContext`에서만 쓸 수 있다. 일반 컨테이너에서 쓰면 알 수 없는 스코프라며 `IllegalStateException`이 난다.

## 순서
싱글톤 빈의 의존성은 그 싱글톤이 만들어질 때 한 번만 해석·주입된다.
1. 컨테이너가 싱글톤 빈을 만든다.
2. 그 순간 prototype 의존성을 새로 하나 만들어 넣는다.
3. 이후로는 그 하나만 계속 쓰인다.
그래서 싱글톤에 prototype을 주입해도 매번 새 객체를 받지 못한다. 실행 중에 여러 번 새 인스턴스가 필요하면 메서드 주입(Method Injection)을 쓴다.

## 주의
싱글톤 빈에 session 스코프 빈을 그냥 주입하면 처음 주입된 객체 하나만 계속 쓴다. 스코프 프록시(`<aop:scoped-proxy/>`)로 감싸야 세션마다 맞는 객체로 위임된다.', '## 설계 의도
- 싱글톤을 기본으로 두고 캐시해 공유하는 구조는 상태 없는 빈을 전제한다. DAO가 보통 prototype이 아닌 것도 대화 상태를 들고 있지 않기 때문이다.
- 의존성을 생성 시점에 한 번만 주입하는 단순한 모델을 택했다. 그 대가로 짧은 스코프 빈을 긴 스코프에 넣을 때 별도 장치가 필요하다.

## 다른 선택지와 기준
- 스코프 프록시: 대상과 같은 공개 인터페이스를 가진 프록시를 주입하고, 호출 때마다 현재 스코프(요청·세션)에서 진짜 객체를 꺼내 위임한다. 쓰는 쪽은 프록시인 줄 모른다.
- 메서드 주입: 싱글톤이 실행 중 prototype 새 인스턴스를 여러 번 얻어야 할 때 쓴다.
- `HttpServletRequest`·`HttpSession` 같은 객체는 타입 기반 자동 주입으로 바로 받을 수 있다. 이때도 스프링은 보통 프록시를 넣으므로 싱글톤 빈에서도 동작한다.
- 스코프는 확장할 수 있어 `registerScope(..)`나 `CustomScopeConfigurer`로 직접 등록한다. 단, 기존 스코프를 재정의하는 것은 나쁜 관행이고 singleton·prototype은 덮어쓸 수 없다.

## 실제 위험
웹 스코프는 singleton·prototype과 달리 약간의 초기 설정이 필요하다. `DispatcherServlet`·`RequestContextListener`·`RequestContextFilter`가 HTTP 요청을 처리 스레드에 묶어 줘야 호출 체인 아래에서 request·session 빈을 쓸 수 있다. 웹 스코프 빈을 요청 처리 밖(예: 별도 스레드)에서 쓰려 한다면 이 바인딩이 있는지부터 확인한다.',
 '@Component
@RequestScope                        // 요청마다 새 인스턴스, 싱글톤에는 프록시가 주입된다
public class RequestContext {
    private final String traceId = UUID.randomUUID().toString();
    public String traceId() { return traceId; }
}

@Service
public class AnalysisService {
    private final RequestContext requestContext;

    public AnalysisService(RequestContext requestContext) {
        this.requestContext = requestContext;
    }

    public void request() {
        log.info("[{}] 분석 요청", requestContext.traceId());
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/factory-scopes.html'),

-- data/seed/concepts/spring/cacheable.md
('캐시 추상화 (@Cacheable)', 'spring', 'JUNIOR',
 '@Cacheable을 붙인 메서드는 같은 인자로 다시 호출되면 메서드를 실행하지 않고 저장해 둔 결과를 돌려준다. 캐시는 키-값 저장소라서 호출마다 인자로 키를 만들어 저장한 값을 찾는다.',
 '@Cacheable은 자주 받는 질문의 답을 메모장에 적어 두는 것과 같아요. 같은 질문이 다시 오면 다시 계산하지 않고 적어 둔 답을 바로 돌려줘요.', '`@Cacheable("books")`는 결과를 캐시에 넣고 같은 인자로 다시 부르면 메서드를 건너뛰고 캐시 값을 돌려준다. `@CachePut`은 항상 실행해 캐시를 갱신하고, `@CacheEvict`는 캐시를 비운다.', '캐시 추상화는 애너테이션 선언만으로 캐시 채우기·갱신·삭제를 분리해 준다. 대신 기본 키 생성기는 모든 메서드 시그니처에 맞지 않아, 메서드마다 SpEL `key`로 키를 정하는 방식이 권장된다.',
 '## 핵심
- 클래스에 `@CacheConfig("books")`를 붙이면 캐시 이름 같은 설정을 메서드들이 공유하지만, 그것만으로 캐시가 켜지지는 않는다.
- `@Cacheable(cacheNames = "concepts", key = "#id")`: 결과를 저장하고 재사용한다.
- `@CacheEvict`: 데이터가 바뀔 때 캐시를 지운다. `@CachePut`: 항상 실행하고 결과로 캐시를 갱신한다.
- 캐시는 설정된 `CacheManager`에서 가져오며, 예를 들어 `CaffeineCacheManager`를 `cacheManager` 빈으로 둘 수 있다.

## 주의
- 캐시에 낡은 데이터가 남지 않게 하려면 데이터를 바꾸는 경로에 `@CacheEvict`를 함께 두는 편이 안전하다.
- `<cache:annotation-driven/>`을 DispatcherServlet의 `WebApplicationContext`에 두면 같은 컨텍스트의 컨트롤러만 살피고 서비스의 캐시 애너테이션은 찾지 않는다.
- 캐시된 값은 호출자의 컨텍스트와 상관없이 돌려주므로, 결과를 바꾸는 값은 메서드 인자로 넘겨 키에 들어가게 한다.',
 '도서관 안내 데스크를 떠올려 보세요. "이 책 어디 있어요?"라는 질문을 받을 때마다 서고를 다 뒤지면 오래 걸려요. 그래서 한 번 찾은 위치를 메모장에 적어 두고, 같은 질문이 오면 메모를 보고 바로 답해요. `@Cacheable`을 붙인 메서드도 이렇게 결과를 저장해 두고, 같은 인자로 다시 불리면 메서드를 실행하지 않고 저장한 값을 돌려줘요.

## 용어
- 캐시: 기본적으로 키와 값을 짝지어 두는 저장소예요.
- 키: 캐시에서 값을 찾는 이름표로, 메서드를 부를 때마다 인자로 만들어져요.
- 캐시 비우기(evict): 캐시에서 낡았거나 안 쓰는 데이터를 지우는 일이에요.

## 언제 보게 되나
책을 찾는 메서드 위에 `@Cacheable("books")`가 붙어 있으면, 그 결과를 `books`라는 캐시에 담아 둔다는 뜻이에요. 처음에는 `@Cacheable`과 `@CacheEvict`가 각각 어느 메서드에 붙어 있는지 짝지어 보며 읽어 보세요.', '## 핵심
- `@Cacheable`에는 최소한 캐시 이름이 필요하다. `@Cacheable({"books", "isbns"})`처럼 여러 캐시를 줄 수도 있다.
- 키는 기본으로 `KeyGenerator`(`SimpleKeyGenerator`)가 인자로 만든다. 인자가 여러 개면 복합 키를 쓴다.
- `key = "#isbn"`처럼 SpEL로 필요한 인자(또는 그 속성)만 골라 키를 만들 수 있다. 메서드 시그니처가 제각각이라 기본 생성기보다 이 방식이 권장된다.
- `condition = "#name.length() < 32"`처럼 캐시를 적용할 조건을 걸 수 있다.

## 애너테이션별 실행 방식
- `@Cacheable`: 캐시에 값이 있으면 메서드 호출을 건너뛴다. 결과를 캐시에 넣어야 하므로 반환값이 필요하다.
- `@CachePut`: 메서드를 항상 실행하고 그 결과를 캐시에 넣는다. 흐름 최적화가 아니라 캐시 채우기용이다.
- `@CacheEvict`: 캐시에서 데이터를 지우는 트리거다. 반환값을 쓰지 않으므로 `void` 메서드에도 붙일 수 있고, `allEntries = true`면 키 하나가 아니라 캐시 전체를 비운다.
- `@Caching`: 키나 조건이 다른 같은 종류의 애너테이션을 한 메서드에 여러 개 붙일 때 쓴다.

## 주의
- `key`와 `keyGenerator`는 함께 쓸 수 없다. 둘 다 지정하면 예외가 난다. `cacheManager`와 `cacheResolver`도 마찬가지다.
- 메서드 결과 `#result`는 `unless`, `@CachePut`의 식, `beforeInvocation`이 false인 `@CacheEvict`의 식에서만 쓸 수 있다. 결과를 보고 저장을 막으려면 `unless = "#result.hardback"`처럼 `unless`를 쓴다.', '## 설계 의도
- 채우기(`@Cacheable`)·갱신(`@CachePut`)·삭제(`@CacheEvict`)를 별도 애너테이션으로 나눠 각 메서드의 의도를 선언으로 드러낸다.
- `@Cacheable`·`@CachePut`·`@CacheEvict`·`@CacheConfig`는 메타 애너테이션으로 쓸 수 있다. 키나 조건까지 적은 캐시 선언을 `@SlowService` 같은 내 애너테이션 하나로 바꾸면 선언 중복이 사라지고, 코드에 `org.springframework` import를 들일 수 없을 때도 쓸모 있다.

## 다른 선택지와 기준
- 키: 메서드별 SpEL `key`가 기본 권장이고, 규칙이 복잡하거나 공유해야 하면 `keyGenerator` 빈을 지정한다.
- 캐시 선택: 고정이면 `cacheManager`, 실행 시점 인자로 캐시를 골라야 하면 `CacheResolver`를 쓴다. 둘을 같이 주면 `CacheResolver`가 지정한 `CacheManager`를 무시한다.

## 실제 위험
- Spring 4.0 이전 키 전략은 인자의 `hashCode()`만 봐서 키 충돌이 날 수 있었다. 예전 `DefaultKeyGenerator`를 되살릴 때는 이 점을 감안한다.
- 리액티브 메서드에 붙이면 `Mono`는 발행된 객체를, `Flux`는 미리 모은 목록을 통째로 저장하는 거친 방식이다. 조합·배압이 얽힌 정교한 리액티브 흐름에는 맞지 않는다.
- `@Retryable`과 함께 쓰면 재시도 Advice가 가장 바깥에 놓여, 매 재시도가 캐시를 먼저 확인한다.',
 '@Configuration
@EnableCaching
public class CacheConfig { }

@Service
public class ConceptService {

    @Cacheable(cacheNames = "concept", key = "#id")
    public ConceptResponse get(long id) {
        return ConceptResponse.from(conceptMapper.findById(id));
    }

    @CacheEvict(cacheNames = "concept", key = "#id")
    @Transactional
    public void update(long id, ConceptUpdateRequest req) {
        conceptMapper.update(id, req);
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/integration/cache/annotations.html'),

-- data/seed/concepts/spring/component-scan.md
('컴포넌트 스캔과 스테레오타입', 'spring', 'BEGINNER',
 '컴포넌트 스캔은 지정한 패키지 아래에서 @Component 계열 어노테이션이 붙은 클래스를 찾아 자동으로 빈으로 등록하는 기능이다.',
 '컴포넌트 스캔은 출석부 없이 이름표를 단 학생만 골라 출석을 부르는 것과 같아요. `@Component` 같은 이름표가 붙은 클래스를 스프링이 찾아 알아서 빈으로 등록해요.', '`@ComponentScan`(XML은 `<context:component-scan>`)이 지정한 패키지의 클래스패스를 훑어 `@Component`·`@Service`·`@Repository`·`@Controller`·`@Configuration`이 붙은 클래스를 빈으로 등록한다.', '컴포넌트 스캔은 빈 등록을 XML 대신 클래스 위 애너테이션으로 옮겨 설정을 줄인다. 대신 무엇이 등록되는지가 패키지 구조와 필터 규칙에 흩어져 한눈에 보이지 않는다.',
 '## 핵심
- `@Component`와 그 특수화인 `@Service`, `@Repository`, `@Controller`(`@RestController`)를 스테레오타입 어노테이션이라 한다.
- 스프링 부트는 `@SpringBootApplication`이 붙은 클래스의 패키지와 하위 패키지를 스캔한다.
- 역할별 어노테이션은 의도를 드러내고, `@Repository`는 DB 예외 변환 같은 추가 기능도 받는다.

## 주의
메인 클래스보다 바깥 패키지에 둔 클래스는 스캔되지 않아 "빈을 찾을 수 없음" 오류가 난다.',
 '교실에서 선생님이 출석부 없이 "이름표 단 사람 손 드세요"라고 하는 장면을 떠올려 보세요. 이름표를 단 학생만 출석으로 처리되죠. 컴포넌트 스캔도 정해 둔 패키지 안을 돌아다니며 `@Component` 같은 이름표가 붙은 클래스만 찾아 스프링이 관리하는 객체로 등록해요.

## 용어
- 빈: 스프링이 만들어 관리하는 객체예요.
- 스테레오타입 애너테이션: 클래스의 역할을 알려 주는 이름표예요. `@Component`가 기본이고, `@Service`(서비스), `@Repository`(DB 접근), `@Controller`(화면·요청 처리)가 역할별 이름표예요.
- 패키지: 클래스를 묶어 두는 폴더 같은 단위예요. 스캔은 정해진 패키지와 그 아래를 살펴봐요.

## 언제 보게 되나
서비스 클래스 위에 `@Service`, DB 접근 클래스 위에 `@Repository`가 붙어 있는 것을 거의 모든 스프링 프로젝트에서 보게 돼요. 덕분에 빈을 하나하나 직접 등록하지 않아도 돼요.', '## 핵심
- 기본으로 감지되는 후보는 `@Component`·`@Repository`·`@Service`·`@Controller`·`@Configuration`, 그리고 `@Component`를 메타 애너테이션으로 단 사용자 애너테이션이 붙은 클래스뿐이다.
- `@Service`는 `@Component`로 메타 애너테이션되어 있어 `@Component`와 똑같이 처리된다. `@RestController`는 `@Controller`와 `@ResponseBody`를 합친 합성 애너테이션이다.
- 패키지는 `{"org.example.config", "org.example.service.**"}`처럼 여러 개나 패턴으로 줄 수 있다.
- 빈 이름은 `@Service("myMovieLister")`처럼 지정하지 않으면 클래스 이름 첫 글자를 소문자로 바꾼 값이 된다(`MovieFinderImpl` → `movieFinderImpl`).

## 순서
1. `@ComponentScan`(Boot에서는 `@SpringBootApplication`에 들어 있음)이 정한 기준 패키지 아래 클래스를 훑는다.
2. 기본 필터에 맞는 클래스(위 애너테이션이 붙은 것)만 후보로 고른다.
3. 후보를 빈으로 등록하고, 컨테이너가 인스턴스를 만들면서 생성자 등으로 의존성을 주입한다.

스캔이 후보를 빈으로 등록해야 컨테이너가 그 빈을 다른 빈에 주입할 수 있다.

## 범위 조정
- `includeFilters`·`excludeFilters`에 `type`과 `expression`(또는 패턴)을 주어 후보를 더하거나 뺀다.
- `useDefaultFilters = false`면 위의 기본 감지가 꺼지고 필터로 고른 것만 등록된다.

## 주의
- 서비스 계층에는 `@Component`보다 `@Service`가 낫다. 도구 처리나 Aspect 연결에 더 알맞고, 앞으로 추가 의미가 붙을 수도 있다.
- `@Repository`는 영속 계층의 자동 예외 변환 대상 표시로도 쓰이므로 DAO에 붙인다.', '## 설계 의도
- 스테레오타입을 역할별로 나눈 것은 등록만이 아니라 도구 처리와 Aspect 연결을 위한 표지이기도 하다. 역할별 애너테이션은 포인트컷의 좋은 대상이 된다.
- 메타 애너테이션 구조 덕분에 내 애너테이션도 `@Component`로 메타 애너테이션하면 스캔 대상이 된다.

## 다른 선택지와 기준
- 스캔 외에 `@Component` 클래스 안의 `@Bean` 메서드로 빈 정의를 기여할 수도 있다. 이 메서드에는 `@Qualifier`·`@Scope`·`@Lazy`를 함께 단다.
- 이름 생성 규칙을 바꾸려면 `BeanNameGenerator`(XML `name-generator`), 스코프 해석은 `scope-resolver`, 비싱글톤 스코프용 프록시는 `scoped-proxy`(`no`·`interfaces`·`targetClass`)로 조정한다.
- 주입 지점의 `@Lazy`는 지연 해석 프록시를 넣지만 기능이 제한적이다. 선택적 의존성과 얽힌 복잡한 지연 처리는 `ObjectProvider`가 권장된다.

## 실제 위험
- Spring Framework 6.1부터 관례 기반 스테레오타입 이름 지원이 폐기 예정이다. 사용자 스테레오타입은 `@AliasFor(annotation = Component.class, attribute = "value")`로 명시적 별칭을 둬야 한다.
- 자바 모듈 시스템에서는 컴포넌트 클래스가 `module-info`에서 export되어야 하고, 비공개 멤버를 스프링이 호출해야 하면 `opens`로 열어야 한다.',
 'package com.example.app;

@SpringBootApplication   // com.example.app 이하를 스캔
public class App { }

package com.example.app.user;

@Service                 // 자동으로 빈 등록
public class UserService { }',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/classpath-scanning.html'),

-- data/seed/concepts/spring/configuration-bean.md
('@Configuration과 @Bean', 'spring', 'JUNIOR',
 '@Configuration 클래스 안의 @Bean 메서드는 반환한 객체를 빈으로 등록한다. 직접 만든 클래스가 아니라 라이브러리 객체를 빈으로 쓰거나 생성 과정을 코드로 제어할 때 쓴다.',
 '`@Bean`은 스프링에게 "이 물건은 내가 직접 만들어 줄 테니 맡아서 관리해 줘"라고 건네는 방법이에요. 메서드가 만든 객체가 그대로 빈이 돼요.', '`@Configuration`이나 `@Component` 클래스의 메서드에 `@Bean`을 붙이면, 반환 타입의 빈 정의가 `ApplicationContext`에 등록된다. 빈 이름은 기본으로 메서드 이름이다.', '`@Bean` 메서드는 객체 생성 과정을 자바 코드로 직접 제어하게 해 준다. 대신 반환 타입을 넓게 선언하면 컨테이너가 실제 타입을 늦게 알게 되어 타입 매칭이 흔들릴 수 있다.',
 '## 핵심
- 컴포넌트 스캔은 내가 만든 클래스에, `@Bean`은 외부 라이브러리 객체(예: `PasswordEncoder`, `RestClient`)에 주로 쓴다.
- 메서드 이름이 기본 빈 이름이 된다.
- `@Configuration` 클래스에서 다른 `@Bean` 메서드를 호출해도 같은 싱글톤 빈이 반환된다.

## 주의
같은 타입 빈이 둘 이상이면 주입할 때 모호해진다. `@Primary`나 `@Qualifier`로 고른다.',
 '빵집을 떠올려 보세요. 대부분의 빵은 가게가 정해진 방식대로 굽지만, 손님이 "이건 제가 직접 만든 케이크예요, 진열해 주세요"라고 맡길 수도 있어요. 컴포넌트 스캔이 가게가 알아서 굽는 빵이라면, `@Bean`은 내가 직접 만든 객체를 스프링에게 맡기는 방법이에요.

## 용어
- 빈: 스프링이 관리하는 객체예요.
- `@Configuration`: 빈을 만드는 메서드들을 모아 두는 설정 클래스라는 표시예요.
- `@Bean`: "이 메서드가 돌려주는 객체를 빈으로 등록해 줘"라는 표시예요.
- `ApplicationContext`: 빈을 담아 관리하는 스프링 컨테이너예요.

## 언제 보게 되나
설정 클래스 안에 `@Bean`이 붙은 메서드가 여러 개 있고, 각 메서드가 `new`로 객체를 만들어 돌려주는 코드를 자주 보게 돼요. 메서드 이름이 곧 빈 이름이 된다는 것만 먼저 기억해 두세요.', '## 핵심
- `@Bean`은 `@Configuration` 클래스나 `@Component` 클래스 안에서 쓸 수 있다.
- 빈 이름은 기본으로 메서드 이름이다. `@Bean(name = ...)`으로 바꾸고, 문자열 배열을 주면 별칭 여러 개가 된다.
- 기본 스코프는 singleton이고 `@Scope`로 바꾼다. 스코프 프록시가 필요하면 `proxyMode`(`TARGET_CLASS`·`INTERFACES`·`NO`)를 준다.
- `@Description`으로 빈 설명을 달 수 있다. JMX 등으로 모니터링할 때 유용하다.

## 의존성과 생명주기
- `@Bean` 메서드의 파라미터가 그 빈을 만드는 데 필요한 의존성이다. 해석 방식은 생성자 주입과 거의 같다.
- `@PostConstruct`·`@PreDestroy`, `InitializingBean`·`DisposableBean`·`Lifecycle`, `*Aware` 인터페이스를 모두 지원한다.
- `@Bean(initMethod = ..., destroyMethod = ...)`로 초기화·소멸 메서드를 지정할 수 있다. 직접 자바 코드로 만드는 것이니 생성 중에 초기화 메서드를 바로 불러도 된다.

## 주의
public `close`나 `shutdown` 메서드가 있는 빈은 자동으로 소멸 콜백에 등록된다. JNDI로 얻은 자원처럼 수명이 앱 밖에서 관리되는 객체, 특히 `DataSource`는 `@Bean(destroyMethod = "")`로 이를 끈다.', '## 설계 의도
- `@Bean`은 XML `<bean>` 선언을 자바 메서드로 옮긴 것이라, 생성 과정 전체를 코드로 표현할 수 있다. 자바로 직접 다루므로 모든 것을 컨테이너 생명주기에 맡길 필요도 없다.
- 인터페이스의 default 메서드에도 빈을 정의할 수 있어, 여러 인터페이스를 구현하는 방식으로 설정을 조합할 수 있다.

## 반환 타입 고르는 기준
- 반환 타입을 인터페이스로 선언하면 컨테이너는 싱글톤이 만들어지기 전까지 그 인터페이스 타입만 안다.
- 지연되지 않은 싱글톤은 선언 순서대로 만들어지므로, 구현 타입(`@Autowired TransferServiceImpl`)으로 찾는 주입은 시점에 따라 결과가 달라질 수 있다.
- 항상 서비스 인터페이스로만 참조한다면 인터페이스 반환도 괜찮다. 여러 인터페이스를 구현하거나 구현 타입으로 참조될 수 있다면 가능한 한 구체적인 타입을 반환한다.

## 다른 선택지
- JNDI 자원은 `JndiObjectFactoryBean`보다 `JndiTemplate`·`JndiLocatorDelegate`로 직접 조회한다. `FactoryBean` 타입을 반환하게 되면 다른 `@Bean` 메서드에서 참조하기 어려워진다.
- Spring Framework 7.0부터는 `ConfigurationBeanNameGenerator`(예: `FullyQualifiedConfigurationBeanNameGenerator`)로 기본 이름 규칙을 바꿀 수 있다.',
 '@Configuration
public class SecurityBeans {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/java/bean-annotation.html'),

-- data/seed/concepts/spring/configuration-properties.md
('외부 설정과 @ConfigurationProperties', 'spring', 'JUNIOR',
 '스프링 부트는 application.yml, 환경변수, 실행 인자에서 설정값을 읽는다. @ConfigurationProperties는 관련 설정을 타입이 있는 객체 하나로 묶어 준다.',
 '외부 설정은 요리법은 그대로 두고 소금 양만 메모지로 바꿔 끼우는 것과 같아요. 코드를 고치지 않고 설정 파일이나 환경변수로 값을 바꿔 여러 환경에서 같은 앱을 돌려요.', '설정값은 `@Value("${name}")`로 하나씩 주입하거나, `Environment`로 읽거나, `@ConfigurationProperties(prefix = "...")` 객체에 묶어 받는다. 원본은 properties·YAML 파일, 환경변수, 실행 인자 등이다.', '`@ConfigurationProperties`는 흩어진 설정을 타입 있는 빈 하나로 묶어 검증과 느슨한 바인딩(relaxed binding)을 얻는다. 대신 값 하나를 바로 꽂는 간편함은 줄고, SpEL 식을 쓰려면 `@Value`를 함께 써야 한다.',
 '## 핵심
- 우선순위가 있다. 실행 인자와 환경변수가 설정 파일보다 우선하므로, 운영 값은 환경변수로 덮어쓴다.
- `@Value("${...}")`는 값 하나, `@ConfigurationProperties(prefix = "...")`는 묶음에 적합하다.
- record로 선언하면 불변 설정 객체가 된다.

## 주의
비밀 값(API 키, DB 비밀번호)은 설정 파일에 쓰지 말고 환경변수나 configtree(마운트된 파일)처럼 파일 밖에서 받는다. 저장소에 한번 커밋하면 이력에 남으니 조심한다.',
 '요리책을 떠올려 보세요. 요리법(코드)은 그대로 두고, 집마다 입맛에 맞게 "소금 1스푼" 같은 부분만 메모지로 바꿔 끼우면 편하죠. 스프링 부트의 외부 설정도 이렇게 코드는 그대로 두고 값만 밖에서 바꿀 수 있게 해 줘요. 덕분에 개발 PC와 서버에서 같은 코드를 다른 값으로 돌릴 수 있어요.

## 용어
- 외부 설정: 코드 밖에 두는 설정값이에요. `application.properties`·`application.yaml` 파일, 환경변수, 실행할 때 주는 인자 등이 있어요.
- `@Value`: 설정값 하나를 필드에 넣어 달라는 표시예요.
- `@ConfigurationProperties`: 같은 접두사로 시작하는 설정 여러 개를 객체 하나에 묶어 받는 방법이에요.
- 프로필: `application-{profile}.properties`처럼 환경별로 나눈 설정 파일이에요.

## 언제 보게 되나
`application.yml`에 DB 주소나 업로드 폴더 같은 값이 적혀 있고, 코드에서 `@Value`나 `@ConfigurationProperties`로 그 값을 읽는 모습을 자주 보게 돼요. 값이 여러 개로 묶이면 `@ConfigurationProperties` 쪽이 읽기 편해요.', '## 핵심
- jar 안의 `application.properties`에 기본값을 두고, 새 환경에서는 jar 밖의 `application.properties`로 덮어쓴다. 일회성 테스트는 `--name="Spring"` 같은 실행 인자로 준다.
- 같은 위치에 `.properties`와 YAML이 함께 있으면 `.properties`가 우선한다. 앱 전체에서 한 형식만 쓰는 것이 권장된다.
- 값 안에서 `${name}`으로 다른 값을 참조하고, `${name:default}`로 기본값을 줄 수 있다.
- `@ConfigurationProperties`의 prefix는 kebab-case(`my.main-project.person`)로 쓴다. 생성자 파라미터·record 컴포넌트에는 `@DefaultValue`로 기본값을 준다.

## 위치 지정 순서
- `spring.config.location`은 기본 위치를 대체하고, `spring.config.additional-location`은 기본 위치에 더한다. 추가 위치의 값이 기본 위치 값을 덮어쓸 수 있다.
- 지정한 위치가 없으면 `ConfigDataLocationNotFoundException`으로 앱이 시작되지 않는다. 없어도 되는 위치에는 `optional:` 접두사를 붙인다.

## 주의
- `@Value`를 쓴다면 kebab-case 소문자 이름(`${demo.item-price}`)으로 참조한다. 그래야 `demo.itemPrice`와 환경변수 `DEMO_ITEMPRICE`까지 함께 잡힌다.
- `@PropertySource`로 더한 값은 컨텍스트 refresh 때 들어오므로 `logging.*`·`spring.main.*`처럼 그 전에 읽히는 설정에는 늦다.', '## 설계 의도
- `@Value`는 핵심 컨테이너 기능이고, `@ConfigurationProperties`는 강타입 빈이 설정을 관리·검증하게 하는 Boot의 대안이다. 속성이 많거나 계층형일수록 후자가 맞다.
- 공개 API로 보는 것은 `@ConfigurationProperties`에 매핑되는 속성 이름이고, 그 클래스의 getter·setter는 직접 쓰라고 둔 것이 아니다.

## 다른 선택지와 기준
- SpEL이 필요하면 `@Value`를 쓴다. 설정 파일 안의 SpEL은 파일을 읽을 때가 아니라 `@Value`로 소비될 때 평가된다.
- 타입 변환을 바꾸려면 `conversionService` 빈, `CustomEditorConfigurer`, `@ConfigurationPropertiesBinding` 변환기 중 고른다.
- 여러 앱이 같은 시스템 환경을 공유하면 `SpringApplication.setEnvironmentPrefix(…)`로 환경변수 접두사를 나눈다.

## 실제 위험
- `Optional`을 설정 속성으로 쓰는 것은 권장되지 않는다. 값이 없으면 빈 `Optional`이 아니라 `null`이 바인딩된다.
- JSON 설정(`SPRING_APPLICATION_JSON`)의 null은 값 없음으로 취급되어, 낮은 순위의 값을 null로 덮어쓸 수 없다.
- 값이 왜 그렇게 정해졌는지 모르겠다면 actuator의 `env`·`configprops` 엔드포인트로 진단한다.',
 '@ConfigurationProperties(prefix = "app.upload")
public record UploadProperties(String dir, long maxBytes) { }

@SpringBootApplication
@ConfigurationPropertiesScan
public class App { }

# application.yml
app:
  upload:
    dir: ./uploads
    max-bytes: 2097152',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/features/external-config.html'),

-- data/seed/concepts/spring/dependency-injection.md
('의존성 주입 (DI)', 'spring', 'BEGINNER',
 '의존성 주입은 객체가 필요한 다른 객체를 스스로 만들지 않고 외부(스프링 컨테이너)로부터 받는 방식이다. 생성자 주입이 권장된다.',
 '의존성 주입은 요리사가 재료를 직접 사러 가지 않고, 주방에서 손질된 재료를 받아 요리만 하는 것과 같아요. 객체는 필요한 다른 객체를 스프링에게서 받아 써요.', '스프링 컨테이너는 생성자 인자나 setter 메서드로 의존 객체를 넣어 준다. 필수 의존성은 생성자로, 선택 의존성은 setter나 설정 메서드로 받는 것이 기본 원칙이다.', '생성자 주입은 필수 의존성을 `final` 필드로 고정하고 인자를 코드로 검증하게 해 준다. setter 주입은 선택 의존성을 나중에 넣는 유연함을 주는 대신, 필수라는 사실을 따로 표시해야 한다.',
 '## 핵심
- 생성자 주입: 필드를 `final`로 둘 수 있고, 필요한 의존성이 빠지면 객체가 만들어지지 않는다.
- 생성자가 하나면 `@Autowired`를 생략해도 된다.
- 테스트에서 가짜 객체를 생성자로 넣기 쉽다.

## AI 코드에서 보이는 모습
Lombok `@RequiredArgsConstructor`와 `private final` 필드 조합이 자주 보인다. 이것도 생성자 주입이다.

## 주의
필드에 `@Autowired`를 붙이는 필드 주입은 테스트와 불변성에 불리하다.',
 '식당 주방을 떠올려 보세요. 요리사가 요리할 때마다 시장에 가서 재료를 사 오면 요리에 집중하기 어려워요. 대신 누군가 재료를 준비해 건네주면 요리사는 요리만 하면 돼요. 의존성 주입에서 요리사는 내 클래스, 재료는 그 클래스가 쓰는 다른 객체, 재료를 건네주는 쪽은 스프링 컨테이너예요.

## 용어
- 의존성: 어떤 객체가 일을 하려고 필요로 하는 다른 객체예요. 예를 들어 영화 목록을 보여 주는 객체는 영화를 찾아 주는 객체가 필요해요.
- 주입: 그 필요한 객체를 밖에서 넣어 주는 일이에요.
- 생성자 주입: 객체를 만들 때 생성자의 인자로 받는 방식이에요.
- setter 주입: 객체를 만든 뒤 `setXxx` 메서드로 받는 방식이에요.

## 언제 보게 되나
서비스 클래스 맨 위에 `private final` 필드가 있고, 그 값을 생성자에서 받는 코드를 자주 보게 돼요. 그게 바로 생성자 주입이에요. 처음에는 "필요한 건 생성자로 받는다"만 기억해도 충분해요.', '## 핵심
- 생성자 기반 DI: 컨테이너가 생성자 인자로 의존 객체를 넘긴다. 받은 값을 `final` 필드에 담을 수 있다.
- setter 기반 DI: 컨테이너가 객체를 만든 뒤 setter 메서드를 호출해 값을 넣는다.
- static 팩토리 메서드로 빈을 만들 때도, 그 메서드의 인자는 반환되는 빈의 의존성으로 취급된다.
- 두 방식은 한 클래스에서 섞어 쓸 수 있다.

## 고르는 기준
- 없으면 동작할 수 없는 필수 의존성은 생성자로 받는다.
- 없어도 되는 선택 의존성은 setter나 설정 메서드로 받는다.
- setter에 `@Autowired`를 붙여 필수로 만들 수도 있지만, 생성자로 받고 인자를 코드로 검증하는 편이 더 낫다.
- 생성자 안에서 받은 인자가 비어 있지 않은지 바로 확인해 두면, 잘못 만든 객체가 쓰이기 전에 문제를 드러낼 수 있다.

## 주의
- 필수 의존성을 setter로 받는 코드는 위 기준에 어긋나므로, 생성자로 옮길지 먼저 검토한다.
- 숫자·문자열 같은 값도 빈과 마찬가지로 생성자 인자로 받을 수 있다. 의존성이 객체일 필요는 없다.', '## 설계 의도
- 생성자 주입은 의존성을 객체 생성 시점에 확정한다. 필드를 `final`로 둘 수 있고, 인자 검증을 생성자 한곳에서 할 수 있다.
- setter 주입은 값을 setter 메서드로 따로 넣는 방식이라 선택 의존성에 어울린다. setter로 받는 값을 필수로 만들려면 `@Autowired`를 붙여야 하는데, 문서는 이보다 생성자 주입을 권한다.

## 다른 선택지와 기준
- 생성자, setter, static 팩토리 메서드 인자가 모두 주입 지점이 될 수 있다. 생성자를 private으로 두고 팩토리 메서드로만 만들게 하는 설계도 가능하다.
- 문서의 경험칙은 "필수는 생성자, 선택은 setter·설정 메서드"다. setter에 `@Autowired`를 붙여 필수로 만드는 방법보다 생성자 주입과 인자 검증이 권장된다.

## 리뷰 기준
AI가 만든 코드에서 필수 협력 객체를 setter로 받고 있다면 생성자 주입으로 바꿀지 검토한다. 반대로 생성자 인자가 지나치게 많아진다면, 주입 방식보다 클래스가 너무 많은 일을 하는지부터 본다.',
 '@Service
public class OrderService {
    private final OrderMapper orderMapper;
    private final PaymentClient paymentClient;

    public OrderService(OrderMapper orderMapper, PaymentClient paymentClient) {
        this.orderMapper = orderMapper;
        this.paymentClient = paymentClient;
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/dependencies/factory-collaborators.html'),

-- data/seed/concepts/spring/flyway.md
('Flyway DB 마이그레이션', 'spring', 'BEGINNER',
 'Flyway는 `V1__init.sql`처럼 버전이 붙은 SQL 스크립트로 DB 스키마를 만들고 초기화하는 마이그레이션 도구다. Flyway 모듈을 클래스패스에 넣으면 스프링 부트가 시작할 때 `Flyway.migrate()`로 마이그레이션을 실행한다.',
 'Flyway는 DB 구조를 바꾼 기록을 번호 붙은 일기장처럼 쌓아 두는 도구예요. 앱이 켜질 때 그 기록을 순서대로 실행해 어느 컴퓨터에서든 같은 DB 구조를 만들어 줘요.', 'Flyway 모듈을 클래스패스에 넣으면 Boot가 시작할 때 `Flyway.migrate()`를 호출한다. `classpath:db/migration`의 `V<VERSION>__<NAME>.sql` 스크립트가 대상이고, 위치는 `spring.flyway.locations`로 바꾼다.', 'Flyway 같은 마이그레이션 도구를 쓰면 스키마 생성 수단을 하나로 모아야 한다. 이런 도구가 감지되면 `ddl-auto` 기본값이 `none`이 되어 스키마 생성을 마이그레이션 스크립트에 맡긴다.',
 '## 핵심
- `V1__init.sql`, `V2__add_column.sql`: 버전 마이그레이션. 이름은 `V<VERSION>__<NAME>.sql`이고 버전은 `2_1`처럼 밑줄로 구분할 수 있다.
- 스크립트는 기본으로 `classpath:db/migration`에 두며, 위치는 `spring.flyway.locations`로 바꾼다.
- 스프링 부트는 의존성만 있으면 시작 시 자동으로 마이그레이션한다. Flyway 10 이상에서 MySQL을 쓰려면 `flyway-mysql` 모듈도 추가한다.

## 주의
- 이미 적용된 V 파일을 고치기보다, 바꿀 내용은 새 버전 파일로 더하는 편이 안전하다.
- Flyway를 쓰면서 `schema.sql`·`data.sql`을 함께 쓰는 것은 권장되지 않고, 지원도 앞으로 제거될 예정이다.
- 여럿이 함께 작업한다면 새 파일을 만들기 전에 최신 버전 번호부터 확인하는 습관을 들이자.',
 '반 친구들이 함께 쓰는 교환 일기장을 떠올려 보세요. 1번, 2번, 3번처럼 번호가 붙어 있어서 누가 읽어도 같은 순서로 이야기를 따라갈 수 있어요. Flyway도 DB 구조를 바꾸는 SQL 파일에 버전 번호를 붙여 두고, 앱이 시작할 때 순서대로 실행해 줘요.

## 용어
- 마이그레이션: DB 구조(테이블, 컬럼)를 바꾸는 작업이에요. 여기서는 그 작업을 적은 SQL 파일을 말해요.
- 스키마: DB 안에 어떤 테이블과 컬럼이 있는지 정한 설계도예요.
- `V1__init.sql`: 파일 이름 규칙이에요. `V` 뒤에 버전, 밑줄 두 개, 그다음에 이름이 와요.
- `db/migration`: 이 파일들을 넣어 두는 기본 폴더예요.

## 언제 보게 되나
스프링 부트 프로젝트에 Flyway 모듈이 들어 있으면 `db/migration` 폴더에서 `V1__init.sql`, `V2__...sql` 같은 스크립트를 보게 돼요. 테이블을 바꾸고 싶다면 기존 파일을 고치기보다 새 번호의 파일을 더하는 편이 안전해요.', '## 핵심
- 시작할 때 마이그레이션을 돌리려면 Flyway 모듈을 클래스패스에 넣는다. 메모리·파일 DB는 `spring-boot-starter-flyway`로 되고, MySQL은 `org.flywaydb:flyway-mysql` 같은 DB별 모듈이 더 필요하다.
- 스크립트 이름은 `V<VERSION>__<NAME>.sql`이고 버전은 `1`이나 `2_1`처럼 밑줄로 구분한다.
- `spring.flyway.locations`에 `classpath:`·`filesystem:` 위치를 쉼표로 여러 개 줄 수 있다. `classpath:db/migration/{vendor}`로 DB 종류별 폴더를 쓸 수도 있다.
- 마이그레이션은 `JavaMigration`을 구현한 빈으로 자바로도 쓸 수 있다.

## 순서
1. Boot가 Flyway를 자동 구성하고, 기본으로 `@Primary` `DataSource`를 쓴다.
2. 시작 시 `Flyway.migrate()`로 마이그레이션을 실행한다.
3. 테스트 실행이면 `src/test/resources/db/migration`의 스크립트(예: `V9999__test-data.sql`)가 운영 마이그레이션 뒤에 실행된다.
JPA `EntityManagerFactory`처럼 DB 초기화에 의존하는 빈은 Boot가 감지해, 스키마가 준비된 뒤에 만들어지게 한다.

## 주의
- Flyway를 쓰면서 `schema.sql`·`data.sql`을 함께 쓰지 않는다. 권장되지 않고, 지원도 앞으로 제거될 예정이다.
- 테스트용 마이그레이션 파일은 테스트를 실행할 때만 돌고, uber jar나 컨테이너에 포함되지 않는다.', '## 설계 의도
- Boot는 스키마 생성 수단을 하나만 쓰라고 권한다. Flyway·Liquibase를 쓰면 그것만으로 스키마를 만들고 초기화하는 구조다.
- `ddl-auto`는 내장 DB이고 Flyway·Liquibase가 감지되지 않을 때만 `create-drop`이 기본이고, 그 밖에는 `none`이다. 마이그레이션 도구가 감지되면 기본값이 `none`이 되어 스키마 생성을 마이그레이션 쪽에 맡긴다.

## 다른 선택지와 기준
- 기본 SQL 스크립트(`schema.sql`·`data.sql`): 간단하지만 기본으로 내장 메모리 DB에서만 실행된다. 항상 돌리려면 `spring.sql.init.mode=always`가 필요하다.
- Liquibase: YAML·JSON·XML·SQL 변경 로그를 지원한다. 여러 형식이 필요하면 고려한다.
- 더 세밀한 제어가 필요하면 `FlywayConfigurationCustomizer` 빈으로 설정을 다듬거나, `FlywayMigrationStrategy` 빈으로 `migrate()` 호출 방식을 바꾼다.
- 본 앱과 다른 `DataSource`로 마이그레이션하려면 `@FlywayDataSource` 빈을 두거나 `spring.flyway.url`·`user`·`password`로 Flyway 전용 `DataSource`를 쓴다. 두 `DataSource`를 함께 두면 `@Bean`의 `defaultCandidate`를 false로 한다.

## 실제 위험
- 프로필별로 `spring.flyway.locations`를 바꿔 dev 전용 마이그레이션을 돌릴 수 있지만, 그만큼 환경마다 실행된 스크립트 집합이 달라진다. 어떤 위치가 어느 프로필에서 켜지는지 문서로 남겨 두는 편이 좋다.',
 'src/main/resources/db/migration/
├─ V1__init.sql
├─ V2__analysis_soft_delete.sql
├─ V3__add_concept_tags.sql      ← 변경은 새 파일로
└─ R__seed_concepts.sql          ← 바뀌면 다시 실행

-- V3__add_concept_tags.sql
ALTER TABLE concepts ADD COLUMN tags VARCHAR(200) NULL;

# application.yml
spring:
  flyway:
    enabled: true
    locations: classpath:db/migration',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/how-to/data-initialization.html'),

-- data/seed/concepts/spring/ioc-container-bean.md
('IoC 컨테이너와 빈', 'spring', 'BEGINNER',
 '스프링 IoC 컨테이너(`ApplicationContext`)는 설정 메타데이터를 읽어 애플리케이션을 이루는 객체인 빈을 만들고 설정하고 서로 조립한다. 코드는 필요한 의존성을 메타데이터로 선언하기만 하면 된다.',
 'IoC 컨테이너는 설명서(설정 메타데이터)를 읽고 내 애플리케이션의 객체를 대신 만들어 서로 연결해 주는 곳이에요. 이 컨테이너가 만들고 조립하는 객체들을 빈이라고 불러요.', '`ApplicationContext`가 IoC 컨테이너다. 설정 메타데이터(`@Service` 같은 애너테이션, `@Configuration` 클래스의 `@Bean` 메서드, XML)를 읽어 빈을 만들고 설정하고 서로 연결한다.', 'IoC 컨테이너는 설정 메타데이터를 쓰는 형식과 완전히 분리되어 애너테이션·Java·XML 설정을 섞어 쓸 수 있고, 애플리케이션 코드가 `getBean()`을 부르지 않으면 스프링 API에 의존하지 않는다. 대신 의존성은 자동 주입 애너테이션 같은 메타데이터로 선언한다.',
 '## 핵심
- `ApplicationContext`가 빈을 만들고, 의존 관계를 연결하고, 생명주기를 관리한다.
- 빈은 서비스, 저장소(DAO), 웹 컨트롤러처럼 애플리케이션을 실제로 이루는 객체다.

## AI 코드에서 보이는 모습
컴포넌트 클래스에 단 애너테이션(`@Service` 같은)과 `@Configuration` 클래스의 `@Bean` 메서드가 모두 빈을 정의하는 설정 메타데이터다.

## 주의
주문 한 건 같은 세밀한 도메인 객체는 보통 빈으로 등록하지 않는다. 그런 객체는 저장소와 비즈니스 로직이 만들고 불러온다.',
 '처음에는 식당 주방에 빗대어 생각하면 쉬워요. 요리사(내 클래스)가 재료를 직접 사 오지 않고 주방 관리자(컨테이너)가 준비해 둔 재료로 요리만 한다고 떠올려 보세요. 스프링에서는 컨테이너가 설정 메타데이터를 읽고 객체를 만들어 서로 연결해 줘요.

## 용어
- IoC 컨테이너: `ApplicationContext`라는 인터페이스가 나타내는 것으로, 빈을 만들고 설정하고 조립하는 일을 맡아요.
- 빈(Bean): 컨테이너가 만들어 관리하는 객체예요. 서비스, 저장소(DAO), 웹 컨트롤러 같은 객체를 보통 빈으로 정의해요.
- 설정 메타데이터: 컨테이너에게 무엇을 만들고 설정하고 조립할지 알려 주는 정보예요. 애너테이션을 단 클래스, 설정 클래스, XML 파일로 쓸 수 있어요.

## 언제 보게 되나요
스프링 부트 프로젝트에서는 실행할 때 컨테이너가 자동으로 만들어지기 때문에 직접 만들 일이 거의 없어요. 대신 애너테이션을 단 컴포넌트 클래스나 자동 주입 애너테이션처럼 의존성을 메타데이터로 선언한 코드를 보면, 그 객체는 컨테이너가 넣어 준다고 이해하면 돼요.', '## 핵심
- `org.springframework.context.ApplicationContext` 인터페이스가 IoC 컨테이너를 나타낸다. 빈을 생성(instantiate)하고, 설정(configure)하고, 서로 조립(assemble)한다.
- 컨테이너는 설정 메타데이터를 읽어 무엇을 만들지 안다. 컴포넌트 클래스에 단 애너테이션, `@Configuration` 클래스의 `@Bean` 메서드, XML·Groovy 파일이 모두 메타데이터다.
- `@Configuration` 클래스 안의 `@Bean` 메서드 하나가 빈 정의 하나에 대응한다.
- 독립 실행 애플리케이션에서는 `AnnotationConfigApplicationContext` 등을 직접 만들지만, 스프링 부트는 관례에 따라 컨텍스트를 알아서 띄운다.

## 순서
1. 애플리케이션 클래스와 설정 메타데이터가 컨테이너에 주어진다.
2. 컨테이너가 빈 정의를 읽고 객체를 만들고 설정한다.
3. 빈 사이의 의존 관계를 연결한다.
4. `ApplicationContext`가 만들어지고 초기화가 끝나면 바로 실행할 수 있는 애플리케이션이 된다.

메타데이터가 먼저인 이유는 컨테이너가 그 설명서 없이는 무엇을 무엇에 연결할지 알 수 없기 때문이다.

## 주의
- `context.getBean(...)`으로 빈을 꺼낼 수는 있지만, 애플리케이션 코드에서는 호출하지 않는 것이 이상적이다. 대신 자동 주입(autowiring) 애너테이션 같은 메타데이터로 의존성을 선언한다.
- 주문 한 건 같은 세밀한 도메인 객체는 보통 컨테이너에 등록하지 않는다. 그런 객체는 저장소와 비즈니스 로직이 만들고 불러온다.', '## 설계 의도
스프링 IoC 컨테이너는 설정 메타데이터가 어떤 형식으로 쓰였는지와 완전히 분리되어 있다. 그래서 애너테이션 기반 설정, Java 기반 설정(`@Configuration`·`@Bean`·`@Import`·`@DependsOn`), XML, Groovy를 한 애플리케이션에서 함께 쓸 수 있고, `GenericApplicationContext`에 `XmlBeanDefinitionReader` 같은 리더를 여러 개 붙여 서로 다른 출처의 빈 정의를 섞을 수도 있다. 또 코드가 `getBean()`을 전혀 부르지 않으면 스프링 API에 의존하지 않게 된다는 점이 주입 방식을 택한 핵심 이유다.

## 선택지와 기준
- 애너테이션 기반 설정은 애플리케이션의 컴포넌트 클래스 자체에 메타데이터를 단다.
- Java 기반 설정은 `@Configuration` 클래스를 써서 애플리케이션 클래스 바깥에서 빈을 정의한다.

## 위험
- XML 설정을 나눌 때 `../`로 상위 디렉터리를 가리키는 상대 경로는 권장되지 않는다. 특히 `classpath:` URL에서는 클래스패스 구성이 바뀌면 다른 디렉터리를 고를 수 있다.
- 절대 경로를 쓰면 설정이 특정 위치에 묶이므로, `${…}` 플레이스홀더로 한 단계 간접화하는 편이 낫다.',
 '@Service
public class GreetingService {
    public String greet(String name) {
        return "안녕하세요, " + name;
    }
}

// 직접 new 하지 않고 컨테이너에서 받는다
@RestController
public class GreetingController {
    private final GreetingService greetingService;

    public GreetingController(GreetingService greetingService) {
        this.greetingService = greetingService;
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/basics.html'),

-- data/seed/concepts/spring/layered-architecture.md
('계층형 구조 (Controller·Service·Mapper)', 'spring', 'BEGINNER',
 '웹 애플리케이션을 요청 처리(Controller), 비즈니스 로직(Service), 데이터 접근(Mapper·Repository) 계층으로 나누는 구조다. 보통 각 계층은 아래 계층만 호출하도록 짠다.',
 '계층형 구조는 식당의 홀 직원·요리사·창고 담당처럼 일을 나눠 맡기는 방식이에요. 스프링에서는 `@Controller`, `@Service`, `@Repository` 이름표로 각 클래스가 어느 층인지 표시해요.', '`@Controller`(표현), `@Service`(서비스), `@Repository`(영속성)는 모두 `@Component`를 특수화한 스테레오타입 애너테이션이다. 컴포넌트 스캔이 이들을 찾아 빈으로 등록한다.', '같은 `@Component`라도 계층별 스테레오타입을 따로 둔 이유는 도구·애스펙트가 역할을 알아보게 하려는 것이다. `@Repository`의 예외 변환처럼 계층에 의미를 싣는 대신, 애너테이션 선택이 동작에 영향을 준다.',
 '## 핵심
- Controller: 보통 요청을 받고 검증한 뒤 Service를 호출하고 응답을 돌려준다. 비즈니스 로직은 Service에 두기를 권한다.
- Service: 규칙과 트랜잭션을 담당한다.
- Mapper: SQL을 실행한다.

## AI 코드에서 보이는 모습
AI가 만든 코드에서 Controller가 바로 Mapper를 부르거나 Service에 HTTP 관련 코드가 섞여 있으면 조심해서 본다. 계층을 건너뛰면 트랜잭션과 테스트 경계가 흐려지기 쉽다.

## 주의
DB 행 객체를 그대로 응답으로 내보내면 비밀번호 같은 필드가 노출될 수 있으니 응답 DTO로 바꿔서 보내기를 권한다.',
 '식당을 떠올려 보세요. 홀 직원은 손님 주문을 받고, 요리사는 요리를 하고, 창고 담당은 재료를 꺼내 와요. 홀 직원이 창고에 직접 들어가지 않듯이, 코드도 역할을 나눠 두면 어디를 고쳐야 할지 찾기 쉬워요.

스프링에서는 클래스 위에 이름표를 붙여 역할을 알려 줘요. 이름표가 붙은 클래스는 스프링이 자동으로 찾아서 관리해요.

## 용어
- 스테레오타입 애너테이션: 클래스의 역할을 알려 주는 이름표예요. `@Controller`, `@Service`, `@Repository`, `@Component`가 있어요.
- `@Component`: "스프링이 관리하는 부품"이라는 가장 일반적인 이름표예요. 나머지 셋은 이것을 더 구체적으로 만든 것이에요.
- 컴포넌트 스캔: 스프링이 패키지를 훑으면서 이름표 붙은 클래스를 찾아 등록하는 과정이에요.
- DAO: 데이터베이스에 접근하는 일을 맡는 객체예요.

## 언제 보게 되나요
AI가 만든 백엔드 코드를 열면 거의 모든 클래스 맨 위에 이 이름표가 붙어 있어요. 이름표만 봐도 그 클래스가 요청을 받는 쪽인지, 규칙을 처리하는 쪽인지, 데이터를 다루는 쪽인지 알 수 있어요.', '## 핵심
- `@Component`는 스프링이 관리하는 모든 컴포넌트에 쓰는 일반 스테레오타입이다. `@Repository`·`@Service`·`@Controller`는 각각 영속성·서비스·표현 계층용으로 특수화한 것이다.
- `@Service`는 `@Component`로 메타 애너테이션되어 있어 `@Component`와 똑같이 취급된다. `@RestController`는 `@Controller`와 `@ResponseBody`를 합친 합성 애너테이션이다.
- `@Repository`는 DAO 역할의 표시이며, 영속성 계층에서 예외를 자동으로 변환하는 대상이 된다.
- 빈 이름을 정하려면 `@Service("myMovieLister")`처럼 값을 준다.

## 순서
1. `@ComponentScan`(XML이면 `<context:component-scan>`)이 지정한 패키지를 훑는다.
2. 기본 필터는 `@Component`·`@Repository`·`@Service`·`@Controller`·`@Configuration`, 그리고 `@Component`로 메타 애너테이션된 사용자 애너테이션이 붙은 클래스만 후보로 고른다.
3. 후보를 빈으로 등록하고, `SimpleMovieLister(MovieFinder movieFinder)` 같은 생성자로 아래 계층 빈을 주입한다.

스캔이 후보 클래스(예: `@Repository`가 붙은 `JpaMovieFinder`)를 빈으로 등록해야 컨테이너가 그 빈을 위 계층에 주입할 수 있다.

## 주의
- 서비스 계층에 `@Component`를 쓸지 `@Service`를 쓸지 고민된다면 `@Service`가 더 낫다.
- 이름표가 없거나 스캔 패키지 밖에 있는 클래스는 빈으로 등록되지 않는다.', '## 설계 의도
`@Component` 하나로도 등록은 되지만, 계층별 스테레오타입을 쓰면 도구가 처리하거나 애스펙트와 연결하기에 더 알맞다. 예를 들어 스테레오타입은 포인트컷 대상으로 쓰기 좋다. `@Repository`는 이미 예외 자동 변환의 표시로 쓰이고, 세 애너테이션은 앞으로의 스프링 버전에서 추가 의미를 가질 수도 있다. 즉 계층 구분을 이름에만 두지 않고 프레임워크가 읽을 수 있는 메타데이터로 만든 것이다.

## 다른 선택지
- `@ComponentScan`의 `includeFilters`·`excludeFilters`로 후보를 바꿀 수 있다. 예를 들어 `@Repository`를 모두 빼고 이름이 `.*Stub.*Repository`인 클래스만 넣는 구성이 가능하다.
- `useDefaultFilters=false`로 기본 감지를 끄면 스테레오타입 자동 감지가 모두 꺼진다.

## 위험
- 스프링 프레임워크 6.1부터 관례 기반 스테레오타입 이름 지원이 폐기 예정이다. 직접 만든 스테레오타입 애너테이션은 `@AliasFor`로 `@Component`의 `value`에 대한 별칭을 명시해야 한다.',
 '@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable long id) {
        return userService.getUser(id);          // Controller -> Service
    }
}

@Service
public class UserService {
    private final UserMapper userMapper;

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public UserResponse getUser(long id) {
        User user = userMapper.findById(id);     // Service -> Mapper
        return UserResponse.from(user);
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/classpath-scanning.html#beans-stereotype-annotations'),

-- data/seed/concepts/spring/logging.md
('로깅 (SLF4J·Logback)', 'spring', 'BEGINNER',
 '스프링 부트는 SLF4J 인터페이스와 Logback 구현으로 로그를 남긴다. 로그 레벨(ERROR·WARN·INFO·DEBUG·TRACE)과 패키지별 설정으로 필요한 만큼만 출력한다.',
 '로그는 프로그램이 쓰는 일기장이에요. 스프링 부트는 처음부터 Logback이라는 일기장을 준비해 두고, 얼마나 자세히 적을지를 레벨로 정하게 해 줘요.', '스타터를 쓰면 Logback이 기본이고, 기본 설정은 콘솔에 ERROR·WARN·INFO만 찍는다. `logging.level.<로거 이름>=<레벨>`로 로거별 레벨을, `logging.file.name`으로 파일 출력을 켠다.', '스프링 부트는 로깅 구현을 열어 두고 `logging.*` 속성을 구현과 독립적으로 만들었다. 덕분에 구현을 바꿔도 설정이 유지되지만, Logback 고유 설정 키 같은 것은 부트가 관리하지 않는다.',
 '## 핵심
- 보통 `LoggerFactory.getLogger(클래스)`로 로거를 만들고, Lombok을 쓰는 프로젝트는 `@Slf4j`로 대신하기도 한다.
- 문자열 더하기 대신 `{}` 자리 표시자를 쓰기를 권한다. 레벨이 꺼져 있을 때 문자열을 만드는 비용을 줄일 수 있다.
- 예외는 마지막 인자로 넘겨 스택 트레이스가 함께 찍히게 한다.
- `logging.level.패키지=debug`로 패키지별 레벨을 정한다.

## 최신 문법
- Boot 3.4부터 `logging.structured.format.console=ecs`(또는 logstash)로 JSON 구조화 로그를 설정 한 줄로 낸다. 로그 수집 도구에서 필드로 검색할 수 있다.

## 주의
- 로거를 쓰면 시간·레벨·스레드 정보가 붙고 레벨로 출력을 조절할 수 있으니, 서버 코드에서는 `System.out.println` 대신 로거를 쓰기를 권한다.
- 비밀번호, 토큰, API 키, 개인정보는 로그에 남기지 않도록 주의한다.
- 반복문 안 INFO 로그는 로그 양을 크게 늘리므로 피하는 편이 좋다.',
 '로그는 프로그램이 스스로 쓰는 일기장이라고 생각하면 쉬워요. "몇 시에 누가 로그인했다", "여기서 오류가 났다" 같은 기록이 쌓이면 나중에 문제가 생겼을 때 일기를 거꾸로 읽어 원인을 찾을 수 있어요.

일기를 너무 자세히 쓰면 읽기 힘들고, 너무 대충 쓰면 쓸모가 없어요. 그래서 기록마다 중요도(레벨)를 붙이고, 지금은 어느 중요도 이상만 적을지 설정으로 골라요.

## 용어
- 로그 레벨: 기록의 중요도예요. 높은 순서로 ERROR, WARN, INFO, DEBUG, TRACE가 있어요.
- 로거(Logger): 기록을 남기는 도구예요. 보통 패키지나 클래스 이름으로 구분해요.
- Logback: 스프링 부트 스타터가 기본으로 쓰는 로깅 구현이에요.
- 콘솔: 프로그램을 실행한 터미널 화면이에요. 기본 설정에서는 로그가 여기에만 나와요.

## 언제 보게 되나요
서버를 켜면 터미널에 시간·레벨·메시지가 줄줄이 찍히는 것이 바로 로그예요. AI가 만든 코드에서 `log.info(...)`나 `application.yml`의 `logging.level` 설정을 보면 이 일기장을 쓰고 있는 거예요.', '## 핵심
- 스프링 부트는 내부 로깅에 Commons Logging을 쓰고 실제 구현은 열어 둔다. 스타터를 쓰면 Logback이 쓰이고, JUL·Commons Logging·Log4J·SLF4J를 쓰는 라이브러리도 제대로 동작하도록 라우팅이 포함된다.
- 레벨은 `logging.level.<로거 이름>=<레벨>`로 정하고, 루트 로거는 `logging.level.root`로 정한다. 값은 TRACE·DEBUG·INFO·WARN·ERROR·FATAL·OFF 중 하나다.
- 기본으로는 콘솔에만 쓴다. 파일로도 남기려면 `logging.file.name` 또는 `logging.file.path`를 설정한다. 둘 다 있으면 `logging.file.name`만 쓰인다.

## 순서
1. 코드에서 `log.info(...)`처럼 레벨을 골라 로그를 남긴다.
2. 그 로거에 설정한 레벨(`logging.level.<이름>`)보다 낮은 메시지는 걸러진다. 기본 설정에서는 ERROR·WARN·INFO만 통과한다.
3. 통과한 메시지는 콘솔로 나가고, 파일 속성을 설정했다면 파일에도 쓰인다. 파일은 10MB에 도달하면 교체된다.

레벨로 먼저 거르므로 끈 레벨의 메시지는 콘솔에도 파일에도 남지 않는다.

## 주의
- `--debug`로 실행하는 디버그 모드는 내장 컨테이너·Hibernate·스프링 부트 같은 핵심 로거만 자세히 찍는다. 내 애플리케이션 전체가 DEBUG가 되는 것은 아니다.
- Logback에는 FATAL 레벨이 없고 ERROR로 매핑된다.
- 로깅 속성 안의 플레이스홀더는 스프링 부트 문법을 쓴다. Logback을 쓸 때 기본값 구분자는 `:-`가 아니라 `:`이다.', '## 설계 의도
로깅 속성을 실제 로깅 인프라와 독립적으로 만든 덕분에 같은 `logging.*` 설정이 Logback·Log4j2·JUL에서 통한다. 그 대가로 `logback.configurationFile` 같은 구현 고유 키는 스프링 부트가 관리하지 않고, 롤링 정책 세부 설정도 Logback·Log4j2가 아니면 직접 구성해야 한다.

## 다른 선택지
- 구조화 로깅: `logging.structured.format.console`(또는 `.file`)을 `ecs`·`gelf`·`logstash`로 두면 JSON으로 찍는다. 이 형식들은 MDC의 키·값을 JSON에 넣고, SLF4J fluent API의 `addKeyValue`로도 값을 더할 수 있다. 필드는 `logging.structured.json.include`·`exclude`·`rename`·`add`로 조정한다.
- 사람이 읽는 텍스트 로그에 MDC 값을 넣으려면 `logging.pattern.level`만 덮어써도 된다.
- 직접 `StructuredLogFormatter`를 구현할 수도 있지만, 제네릭 타입이 `ILoggingEvent`(Logback)나 `LogEvent`(Log4j2)라서 특정 로깅 시스템에 묶인다.

## 위험
- 서블릿 컨테이너나 애플리케이션 서버에 배포하면 JUL로 남긴 로그는 애플리케이션 로그로 라우팅되지 않는다.
- 로그 정리용 셧다운 훅은 war로 배포할 때 자동 등록되지 않고, 컨텍스트 계층이 복잡하면 맞지 않을 수 있다.',
 '@Service
public class LoginService {
    private static final Logger log = LoggerFactory.getLogger(LoginService.class);

    public void login(String email) {
        log.info("로그인 시도 email={}", maskEmail(email));
        try {
            ...
        } catch (Exception e) {
            log.error("로그인 처리 실패 email={}", maskEmail(email), e);  // 예외는 마지막 인자
            throw e;
        }
    }
}

# application.yml
logging:
  level:
    root: info
    com.vibenote: debug
    org.springframework.security: warn',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/features/logging.html'),

-- data/seed/concepts/spring/profile.md
('프로파일 (@Profile)', 'spring', 'JUNIOR',
 '프로파일은 실행 환경(local, test, prod 등)에 따라 다른 빈과 설정을 활성화하는 기능이다.',
 '프로파일은 상황에 따라 갈아 끼우는 옷장 같은 기능이에요. "개발용"을 켜면 연습용 부품이, "운영용"을 켜면 진짜 부품이 등록되도록 미리 나눠 둘 수 있어요.', '`@Profile("production")`이 붙은 클래스나 `@Bean` 메서드는 그 프로파일이 활성일 때만 등록된다. 활성화는 `spring.profiles.active` 속성이나 `Environment`의 `setActiveProfiles()`로 한다.', '환경별 빈 차이를 시스템 변수와 XML import 조합 대신 컨테이너 기능으로 옮겼다. 설정은 한곳에 모이지만, 프로파일을 켜지 않으면 필요한 빈이 아예 없어 시작 단계에서 실패할 수 있다.',
 '## 핵심
- `@Profile("local")`이 붙은 빈은 그 프로파일이 활성일 때만 등록된다.
- 스프링 부트는 `application-{프로파일}.yml`을 함께 읽는다.
- `spring.profiles.active`(실행 인자, 환경변수)로 켠다.

## AI 코드에서 보이는 모습
개발용 Mock 구현과 운영용 실제 구현을 프로파일로 나누는 패턴이 많다.

## 주의
운영 설정 파일에 비밀번호나 API 키를 직접 쓰지 말고 환경변수로 받는다.',
 '여행 가방을 싼다고 생각해 보세요. 바다에 갈 때는 수영복을, 산에 갈 때는 등산화를 넣죠. 가방(애플리케이션)은 같지만 어디로 가느냐(실행 환경)에 따라 넣는 물건이 달라져요. 프로파일은 이렇게 "이 환경에서는 이 부품을 쓴다"를 미리 이름표로 정해 두는 기능이에요.

예를 들어 내 컴퓨터에서 개발할 때는 메모리 안에서만 도는 가짜 데이터베이스를 쓰고, 실제 서버에서는 진짜 데이터베이스에 연결하게 나눌 수 있어요.

## 용어
- 프로파일: 환경마다 묶어 둔 빈 정의 그룹의 이름이에요. `development`, `production`처럼 지어요.
- 활성(active) 프로파일: 지금 켜져 있는 프로파일이에요. 여러 개를 동시에 켤 수도 있어요.
- 기본(default) 프로파일: 아무 프로파일도 켜지 않았을 때 적용되는 프로파일이에요. 이름이 `default`예요.

## 언제 보게 되나요
AI가 만든 설정 클래스에서 `@Profile("local")` 같은 줄을 보거나, 실행 명령에 `spring.profiles.active`가 들어 있으면 프로파일을 쓰고 있는 거예요.', '## 핵심
- `@Profile`은 지정한 프로파일 중 하나 이상이 활성일 때만 그 컴포넌트를 등록 대상으로 만든다. 클래스에도, `@Bean` 메서드에도 붙일 수 있다.
- `@Configuration` 클래스에 붙이면 그 안의 모든 `@Bean` 메서드와 `@Import`가 함께 건너뛰어진다.
- `@Profile({"p1", "!p2"})`는 p1이 활성이거나 p2가 비활성이면 등록된다. 식에는 `!`·`&`·`|`를 쓸 수 있다.

## 순서
1. 실행 전에 활성 프로파일을 정한다. `spring.profiles.active`는 시스템 환경변수, JVM 시스템 속성(`-Dspring.profiles.active="profile1,profile2"`), web.xml 서블릿 컨텍스트 파라미터, JNDI로 줄 수 있다. 통합 테스트에서는 `@ActiveProfiles`를 쓴다.
2. 컨테이너가 빈 정의를 읽으면서 `@Profile` 조건을 확인한다.
3. 조건이 맞는 빈만 등록한다. 아무 프로파일도 켜지 않았다면 `default` 프로파일의 빈이 쓰인다.

활성 프로파일이 먼저 정해져야 등록 여부를 판단할 수 있다. 그래서 프로파일을 켜지 않고 실행하면 `NoSuchBeanDefinitionException`이 날 수 있다.

## 주의
- 어떤 프로파일이든 하나라도 켜면 `default` 프로파일은 적용되지 않는다.
- 같은 빈을 프로파일별로 나눌 때는 메서드 이름을 다르게 짓고 `@Bean("dataSource")`처럼 빈 이름을 같게 준다.', '## 설계 의도
예전에는 환경별 설정을 시스템 환경변수와 `${placeholder}`가 든 XML `<import/>`를 조합해 갈아 끼웠다. 빈 정의 프로파일은 이 문제를 핵심 컨테이너 기능으로 끌어들여, "상황 A에서는 이 빈 묶음, 상황 B에서는 저 묶음"을 선언으로 표현하게 했다. `Environment`가 활성·기본 프로파일을 판단하는 책임을 진다.

## 선택지와 기준
- 클래스 단위 `@Profile`은 설정 묶음 전체를 바꿀 때, 메서드 단위는 빈 하나의 변형만 바꿀 때 알맞다.
- `@Profile("production")`을 메타 애너테이션으로 써서 `@Production` 같은 합성 애너테이션을 만들 수 있다.
- XML 프로파일은 프로파일 식을 지원하지 않는다. `!`로 부정하거나 `<beans profile>`을 중첩해 AND를 표현한다.
- 기본 프로파일 이름은 `setDefaultProfiles()`나 `spring.profiles.default`로 바꿀 수 있다.

## 위험
- 이름이 같은 `@Bean` 메서드를 오버로딩하면 `@Profile` 조건을 모든 오버로드에 일관되게 달아야 한다. 어긋나면 첫 선언의 조건만 의미가 있어서, 인자 시그니처로 변형을 고르는 용도로는 쓸 수 없다.',
 '@Configuration
public class MailConfig {

    @Bean
    @Profile("local")
    public MailSender fakeMailSender() {
        return new LoggingMailSender();
    }

    @Bean
    @Profile("prod")
    public MailSender smtpMailSender() {
        return new SmtpMailSender();
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/environment.html'),

-- data/seed/concepts/spring/rest-client.md
('RestClient (외부 API 호출)', 'spring', 'JUNIOR',
 'RestClient는 Spring 6.1(Boot 3.2)에 추가된 동기 HTTP 클라이언트다. 메서드를 이어 붙이는 방식으로 외부 API를 호출하고 응답을 객체로 받는다. 인터페이스만 선언하는 HTTP 인터페이스(@HttpExchange)와 함께 쓸 수 있다.',
 'RestClient는 내 서버가 다른 회사 서버에 전화를 걸어 정보를 물어보는 전화기 같은 도구예요. 받은 대답(JSON)을 자바 객체로 바꿔 주는 일까지 대신 해 줘요.', '`RestClient`는 동기 HTTP 클라이언트다. `restClient.get().uri(...).retrieve().body(Pet.class)`처럼 메서드를 이어 요청을 만들고, 응답 본문을 Jackson 등으로 자바 객체로 변환해 받는다.', 'RestClient는 HTTP 라이브러리 위에 fluent API를 얹은 추상화로, RestTemplate과 같은 인프라를 공유해 옮겨 가기 쉽다. 대신 동기 방식이라 비동기·스트리밍이 필요하면 WebClient를 따로 써야 한다.',
 '## 핵심
- `restClient.get().uri(...).retrieve().body(타입)` 순서로 쓴다.
- 4xx·5xx 응답은 기본적으로 예외(`RestClientResponseException`)가 된다. `onStatus`로 상태별 처리를 바꾼다.
- Boot는 `RestClient.Builder` 빈을 제공한다. 주입받아 `baseUrl`, 기본 헤더를 정한 뒤 `build()`한다.
- HTTP 인터페이스: `@GetExchange("/users/{id}")`처럼 메서드만 선언하면 구현이 자동으로 만들어진다.

## 최신 문법
- `RestTemplate`은 유지 보수 모드다. 새 코드는 RestClient를 쓴다. `WebClient`는 리액티브(WebFlux) 스택용이다.

## 주의
- **타임아웃을 꼭 설정한다.** 외부 서버가 응답하지 않으면 요청 스레드가 계속 묶인다.
- 외부 호출을 `@Transactional` 안에서 하면 응답을 기다리는 동안 DB 커넥션을 잡는다. 호출과 저장을 나눈다.
- API 키는 환경변수로 받고 로그에 찍지 않는다.',
 '식당 주방에서 재료가 떨어지면 거래처에 전화를 걸어 주문하죠. 내 서버도 날씨, 결제, 지도처럼 직접 갖고 있지 않은 정보가 필요하면 다른 서버에 요청을 보내요. RestClient는 이 전화를 대신 걸어 주는 전화기예요. 번호(주소)를 누르고, 무엇을 원하는지 말하고, 돌아온 대답을 받아 적어 주죠.

대답은 보통 JSON이라는 글자 덩어리로 오는데, RestClient가 이걸 내가 만든 자바 클래스 객체로 바꿔 줘서 바로 꺼내 쓸 수 있어요.

## 용어
- HTTP 클라이언트: 다른 서버에 HTTP 요청을 보내는 쪽 프로그램이에요.
- 동기(synchronous): 대답이 올 때까지 기다렸다가 다음 줄로 넘어가는 방식이에요.
- URI 템플릿: `/pets/{id}`처럼 빈칸을 두고 나중에 값을 채우는 주소 모양이에요.
- 상태 코드: 서버가 돌려주는 결과 번호예요. 4xx는 요청 쪽 문제, 5xx는 서버 쪽 문제를 뜻해요.

## 언제 보게 되나요
AI에게 "외부 API 붙여 줘"라고 하면 `RestClient.builder()`나 `restClient.get()`으로 시작하는 코드가 자주 나와요. 예전 코드에서는 같은 일을 `RestTemplate`으로 하기도 해요.', '## 핵심
- `RestClient.create()`로 기본 클라이언트를, `RestClient.builder()`로 `baseUrl`·`defaultHeader`·`requestInterceptor` 등을 정한 클라이언트를 만든다.
- 요청 헤더는 `header(String, String)`, `accept(MediaType…)` 등으로, 본문이 있는 POST·PUT·PATCH는 `contentType(...)`과 `body(...)`로 정한다.
- 응답은 `retrieve()` 뒤에 `body(Class)`, 리스트 같은 제네릭 타입은 `body(ParameterizedTypeReference)`, 상태·헤더까지 필요하면 `toEntity(...)`, 본문이 없으면 `toBodilessEntity()`로 받는다.

## 순서
1. `get()`·`post()` 등으로 HTTP 메서드를 고른다.
2. `uri("https://example.com/orders/{id}", id)`로 주소를 정한다. 빌더에 `baseUrl`을 줬다면 생략할 수 있다.
3. 헤더·본문을 붙인다.
4. `retrieve()`로 요청을 보낸다.
5. `body(...)` 등으로 응답을 원하는 타입으로 변환한다.

요청을 모두 조립한 뒤에야 `retrieve()`로 보내고, 응답을 받은 뒤에야 변환할 수 있으므로 이 순서가 고정된다.

## 주의
- 4xx·5xx 응답을 받으면 기본으로 `RestClientException`의 하위 예외가 난다. 상태별로 다르게 처리하려면 `retrieve()` 뒤에 `onStatus(HttpStatusCode::is4xxClientError, ...)`를 붙인다.
- `retrieve()` 대신 `exchange()`를 쓰면 응답 전체를 직접 다루는 대신 상태 핸들러가 적용되지 않는다. 에러 처리를 직접 해야 한다.', '## 설계 의도
RestClient는 HTTP 라이브러리를 감싸는 추상화이고, 요청 팩토리(`requestFactory`)로 실제 라이브러리를 바꿀 수 있다. RestTemplate과 같은 인프라를 쓰므로 기존의 `ClientHttpRequestFactory`·`ClientHttpRequestInterceptor`를 그대로 재사용할 수 있다. 스프링 프레임워크 7.0부터 RestTemplate은 RestClient를 위해 폐기 예정이 되었고 이후 버전에서 제거될 예정이다.

## 다른 선택지
- WebClient: 비동기·스트리밍 시나리오라면 리액티브 WebClient를 고려한다.
- HTTP 인터페이스: `@HttpExchange` 메서드로 자바 인터페이스를 선언하고 `HttpServiceProxyFactory`로 프록시 클라이언트를 만든다. 어댑터(`RestClientAdapter`·`WebClientAdapter`·`RestTemplateAdapter`)만 바꾸면 밑의 클라이언트를 갈아 끼울 수 있고, 서버 쪽 `@Controller`가 같은 인터페이스를 구현할 수도 있다.
- 고르는 기준: 호출부를 직접 세밀하게 제어하려면 RestClient를, 외부 API가 많고 형태가 반복되면 HTTP 인터페이스를 쓰는 편이 읽기 쉽다.

## 위험
- HTTP 인터페이스에서는 에러 상태 처리를 클라이언트 쪽에서 정한다. RestClient라면 빌더의 `defaultStatusHandler`로 정하지 않으면 호출마다 처리가 흩어진다.',
 '@Configuration
public class GithubClientConfig {

    @Bean
    public RestClient githubRestClient(RestClient.Builder builder) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(10));
        return builder
                .baseUrl("https://api.github.com")
                .defaultHeader("Accept", "application/vnd.github+json")
                .requestFactory(factory)
                .build();
    }
}

Repo repo = githubRestClient.get()
        .uri("/repos/{owner}/{name}", owner, name)
        .retrieve()
        .onStatus(status -> status.value() == 404, (req, res) -> {
            throw new BusinessException(ErrorCode.REPO_NOT_FOUND);
        })
        .body(Repo.class);

// HTTP 인터페이스
public interface GithubApi {
    @GetExchange("/repos/{owner}/{name}")
    Repo getRepo(@PathVariable String owner, @PathVariable String name);
}

GithubApi api = HttpServiceProxyFactory
        .builderFor(RestClientAdapter.create(githubRestClient))
        .build()
        .createClient(GithubApi.class);',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/integration/rest-clients.html'),

-- data/seed/concepts/spring/scheduled.md
('@Scheduled 스케줄링', 'spring', 'JUNIOR',
 '@Scheduled를 붙인 메서드는 정해진 주기나 cron 표현식에 따라 자동으로 실행된다. 만료 데이터 정리, 집계, 알림 같은 배치 작업에 쓴다.',
 '`@Scheduled`는 메서드에 붙이는 알람 시계예요. "5초마다", "평일 오전마다"처럼 정해 두면 스프링이 그때마다 그 메서드를 알아서 실행해 줘요.', '`@EnableScheduling`을 켜고 메서드에 `@Scheduled(fixedDelay = 5000)`, `fixedRate`, `cron = "*/5 * * * * MON-FRI"` 같은 트리거 정보를 달면 스케줄러가 주기적으로 호출한다.', '스케줄링을 `TaskScheduler` 추상화 뒤에 둬서 배포 환경과 분리했다. 애너테이션 하나로 간단해지는 대신, 같은 메서드가 여러 번 등록되면 겹쳐 실행될 수 있어 등록 경로를 스스로 관리해야 한다.',
 '## 핵심
- 설정 클래스에 `@EnableScheduling`을 붙인다.
- `fixedRate`: 시작 시점 기준 주기. `fixedDelay`: 이전 실행이 끝난 뒤 기다리는 시간. `cron`: 달력 기준.
- 스프링 cron은 **6자리**(초 분 시 일 월 요일)다. 리눅스 crontab(5자리)과 다르다.
- `zone = "Asia/Seoul"`로 시간대를 명시한다.

## 주의
- Boot 기본 스케줄러 스레드는 1개다. 작업 하나가 오래 걸리면 다른 작업이 밀린다. `spring.task.scheduling.pool.size`로 늘린다.
- 서버를 여러 대 띄우면 **모든 서버에서 실행된다.** 한 번만 실행해야 하면 DB 락 같은 분산 락이 필요하다.
- 예외가 나도 다음 주기에 다시 실행되지만 로그를 남기지 않으면 실패를 모른다.',
 '아침마다 울리는 알람 시계를 떠올려 보세요. 한 번 맞춰 두면 내가 잊어도 정해진 시간에 울리죠. `@Scheduled`도 같아요. 메서드 위에 "몇 초마다" 또는 "어느 요일 몇 시에"를 적어 두면 스프링이 시간에 맞춰 그 메서드를 실행해요.

예를 들어 오래된 데이터를 매일 정리하거나, 일정 간격으로 통계를 모으는 일을 사람이 버튼을 누르지 않아도 하게 만들 수 있어요.

## 용어
- 스케줄러: 정해진 시간에 작업을 실행해 주는 관리자예요.
- fixedDelay: 앞 실행이 끝난 뒤부터 시간을 재서 다시 실행해요.
- fixedRate: 앞 실행이 시작한 시각부터 시간을 재서 다시 실행해요.
- cron 표현식: "초 분 시 일 월 요일" 여섯 칸으로 달력 시간을 적는 방법이에요.

## 언제 보게 되나요
AI가 "매일 만료된 토큰 지우기" 같은 기능을 만들 때 `@Scheduled`가 붙은 메서드와, 설정 클래스의 `@EnableScheduling`이 함께 나와요.', '## 핵심
- `@Configuration` 클래스 하나에 `@EnableScheduling`을 붙여야 `@Scheduled`가 동작한다. XML이면 `<task:annotation-driven>`을 쓴다.
- 기본 시간 단위는 밀리초다. `timeUnit = TimeUnit.SECONDS`로 바꿀 수 있다.
- `fixedDelay`는 이전 호출이 끝난 시점부터, `fixedRate`는 연속된 호출의 시작 시점 사이를 잰다.
- `initialDelay`로 첫 실행 전 대기 시간을 준다. `initialDelay`만 주면 한 번만 실행된다.
- `cron`은 공백으로 구분한 여섯 필드이고, `zone` 속성으로 시간대를 정한다. `@hourly` 같은 매크로도 쓸 수 있다.

## 순서
1. `@EnableScheduling`이 스케줄링 지원을 켠다.
2. 컨테이너가 빈에서 `@Scheduled` 메서드와 트리거 정보를 찾는다.
3. 스케줄러가 트리거에 맞춰 메서드를 호출한다.

애너테이션 지원이 먼저 켜져야 메서드를 찾아 등록할 수 있다.

## 주의
- 스케줄 메서드는 반환형이 `void`이고 인자가 없어야 한다. 다른 객체가 필요하면 의존성 주입으로 받는다.
- `@Scheduled`를 한 메서드에 여러 개 달면 각각 따로 트리거되어 겹쳐 실행될 수 있다.', '## 설계 의도
스프링은 `TaskExecutor`·`TaskScheduler` 인터페이스로 작업 실행과 스케줄링을 추상화했다. 그 덕분에 애플리케이션의 스케줄링 요구가 배포 환경과 분리되고, 애플리케이션이 스레드를 직접 만들면 안 되는 Jakarta EE 서버에서는 `DefaultManagedTaskScheduler`가 서버의 관리형 실행기에 위임한다.

## 다른 선택지
- `ThreadPoolTaskScheduler`: 6.1부터 스프링 생명주기 관리를 통한 일시 정지·재개와 우아한 종료를 지원한다.
- `SimpleAsyncTaskScheduler`: JDK 21 가상 스레드에 맞춘 옵션으로, 실행마다 새 스레드를 띄운다. fixed-delay 작업은 모두 스케줄러 스레드 하나에서 돌기 때문에 이 옵션에서는 fixed-rate나 cron이 권장된다.
- 트리거 추상화(`CronTrigger`·`PeriodicTrigger`)를 쓰면 트리거를 외부에서 주입해 바꿀 수 있다. 더 큰 요구라면 Quartz 통합도 있다.

## 위험
- 같은 `@Scheduled` 클래스의 인스턴스를 실행 중에 여러 개 만들면 인스턴스마다 콜백이 등록된다.
- 컨테이너에 일반 빈으로 등록한 클래스에 `@Configurable`까지 붙이면 초기화가 두 번 일어나 각 메서드가 두 번씩 호출된다.',
 '@Configuration
@EnableScheduling
public class SchedulingConfig { }

@Component
public class CleanupJob {

    // 매일 새벽 4시 (초 분 시 일 월 요일)
    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Seoul")
    public void deleteExpiredTokens() {
        int deleted = refreshTokenMapper.deleteExpired(LocalDateTime.now());
        log.info("만료 토큰 {}건 삭제", deleted);
    }

    @Scheduled(fixedDelay = 60_000)   // 끝나고 1분 뒤 다시
    public void retryFailedNotifications() { ... }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/integration/scheduling.html#scheduling-annotation-support-scheduled'),

-- data/seed/concepts/spring/spring-boot-test.md
('스프링 부트 테스트 (@SpringBootTest·@WebMvcTest)', 'spring', 'JUNIOR',
 '테스트 클래스에 `@SpringBootTest`나 `@WebMvcTest(대상 컨트롤러.class)`를 붙여 스프링 부트 애플리케이션을 시험한다. MockMvc로 실제 서버 없이 HTTP 요청을 보내 검증한다.',
 '스프링 부트 테스트는 가게 문을 열기 전에 하는 리허설 같아요. 진짜 손님 없이 가짜 주문(요청)을 넣어 보고, 직원(컨트롤러)이 제대로 응답하는지 확인해요.', '`@SpringBootTest`나 `@WebMvcTest(XxxController.class)`로 테스트 컨텍스트를 올리고, `MockMvc`·`MockMvcTester`로 HTTP 서버 없이 요청을 보내 응답을 검증한다. 컨트롤러가 쓰는 서비스는 `@MockitoBean`으로 바꾼다.', '`@WebMvcTest` 슬라이스는 대상 컨트롤러가 쓰는 서비스를 `@MockitoBean`으로 바꿔 검증 범위를 컨트롤러로 좁히는 대신, 가짜로 바꾼 서비스의 실제 동작은 검증 밖으로 뺀다. 그래서 무엇을 실제 빈으로 두고 무엇을 가짜로 둘지가 테스트 설계의 핵심이다.',
 '## 핵심
- `@SpringBootTest` + `@AutoConfigureMockMvc`: 컨트롤러부터 DB까지 실제 빈으로 검증한다.
- `@WebMvcTest(XxxController.class)`: 대상 컨트롤러를 지정하고, 그 컨트롤러가 쓰는 서비스는 `@MockitoBean` 필드로 가짜를 넣는다.
- MockMvc: `perform(get(...))` → `andExpect(status().isOk())`, `jsonPath("$.field")`로 응답을 검사한다.

## 최신 문법
- Spring Framework 6.2·Boot 3.4부터 가짜 빈은 `@MockitoBean`으로 만든다.
- AssertJ 스타일의 `MockMvcTester`도 추가되었다.

## 주의
- `MockMvcTester`는 AssertJ가 클래스패스에 있을 때 쓸 수 있다.
- 실제 포트로 띄워 시험하려면 `@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)`로 바꾸고 `RestTestClient`로 요청한다.',
 '연극 공연 전 리허설을 떠올려 보세요. 진짜 관객은 없지만 배우가 대사를 맞게 하는지, 조명이 제때 켜지는지 미리 확인하죠. 스프링 부트 테스트도 진짜 사용자 없이 가짜 요청을 보내서 내 서버가 올바르게 대답하는지 확인하는 리허설이에요.

전체 무대를 다 세우고 하는 리허설(통합 테스트)도 있고, 한 장면만 따로 연습하는 리허설(슬라이스 테스트)도 있어요. 한 장면만 연습할 때는 다른 배우 대신 대역을 세워요.

## 용어
- 통합 테스트: 애플리케이션의 여러 부분을 함께 띄워서 확인하는 테스트예요.
- 슬라이스 테스트: 컨트롤러처럼 한 부분만 잘라서 띄우는 테스트예요.
- 목(Mock): 진짜 대신 세우는 대역 객체예요. 정해 둔 대답만 돌려줘요.
- MockMvc: 실제 서버 없이 컨트롤러에 가짜 HTTP 요청을 보내는 도구예요.

## 언제 보게 되나요
AI가 컨트롤러를 만들고 나서 테스트도 써 달라고 하면 `@WebMvcTest`, `@MockitoBean`, `mvc.perform(get(...))` 같은 코드가 함께 나와요.', '## 핵심
- `@SpringBootTest`에 `@AutoConfigureMockMvc`를 더하면 `MockMvc`를 주입받아 `mvc.perform(get("/")).andExpect(status().isOk())`로 검증한다.
- `@WebMvcTest`도 `MockMvc`를 자동 구성한다. AssertJ가 있으면 `MockMvcTester`도 자동 구성되어 `assertThat(mvc.get().uri("/")).hasStatusOk()`처럼 쓸 수 있다.
- `@WebMvcTest`에서 컨트롤러가 의존하는 서비스는 `@MockitoBean`으로 가짜 빈을 만들고 BDDMockito의 `given(...).willReturn(...)`으로 대답을 정한다.
- `@WebMvcTest`에 `@AutoConfigureRestTestClient`를 더하면 같은 컨트롤러를 `RestTestClient`로도 시험할 수 있다.

## 순서
1. 테스트 클래스에 `@WebMvcTest`를 붙이고 `MockMvcTester` 같은 클라이언트를 `@Autowired`로 주입받는다.
2. `@MockitoBean` 필드가 컨텍스트 안의 해당 빈을 가짜로 바꾼다.
3. 테스트 메서드에서 `given(...)`으로 가짜의 대답을 먼저 정한다.
4. 요청을 보내고 상태·본문을 검증한다.

요청을 보내는 순간 컨트롤러가 가짜 서비스를 부르므로, 그 전에 대답을 정해 둬야 원하는 값으로 컨트롤러를 시험할 수 있다. 공식 예제도 `given(...).willReturn(...)`으로 대답을 정한 다음에 요청을 보내고 결과를 검사한다.

## 주의
- `MockMvcTester`는 AssertJ가 클래스패스에 있을 때만 자동 구성된다.
- `@WebMvcTest(UserVehicleController.class)`처럼 대상 컨트롤러를 지정해 범위를 좁힌다.', '## 설계 의도
Mock MVC는 전체 HTTP 서버를 띄우지 않고 MVC 컨트롤러를 빠르게 시험하려고 만든 방식이다. `@WebMvcTest` 슬라이스 테스트는 그 위에서 컨트롤러가 의존하는 서비스를 `@MockitoBean`으로 대체해 검증 대상을 컨트롤러에 집중시킨다. 대가는 가짜로 바꾼 부분의 실제 동작이 검증 밖으로 빠진다는 점이다.

## 다른 선택지
- `MockMvc`: 기존 `perform(...).andExpect(...)` 스타일.
- `MockMvcTester`: AssertJ 스타일 단언.
- `RestTestClient`: `@AutoConfigureRestTestClient`로 주입받아 `exchange()` 뒤 `expectStatus()`로 검증한다. `RestTestClientResponse`로 AssertJ 단언도 쓸 수 있다.
- `WebTestClient`: 스프링 WebFlux가 클래스패스에 있을 때 쓴다.
- `@AutoConfigureRestDocs`를 붙이면 같은 테스트에서 API 문서 조각을 만든다.

AssertJ 단언을 원하면 `MockMvcTester`나 `RestTestClientResponse`를, WebFlux가 클래스패스에 있으면 `WebTestClient`를 고른다.

## 위험
- 가짜 빈은 `given(...).willReturn(...)`으로 정해 둔 값을 돌려줄 뿐이다. 서비스와 붙인 흐름은 `@SpringBootTest` 테스트로 한 번 더 확인해 두기를 권한다.',
 '@WebMvcTest(ConceptController.class)
class ConceptControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean ConceptService conceptService;   // Boot 3.4+

    @Test
    void 카드_상세를_조회한다() throws Exception {
        given(conceptService.get(1L))
                .willReturn(new ConceptResponse(1L, "AOP", "spring"));

        mockMvc.perform(get("/api/concepts/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("AOP"));
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html'),

-- data/seed/concepts/spring/testcontainers.md
('Testcontainers 통합 테스트', 'spring', 'JUNIOR',
 'Testcontainers는 테스트를 실행할 때 Docker로 실제 DB(MySQL 등)를 띄워 준다. H2 같은 대체 DB가 아니라 운영과 같은 DB로 SQL을 검증한다.',
 'Testcontainers는 테스트할 때만 잠깐 진짜 데이터베이스를 빌려 오는 도구예요. Docker라는 상자 안에 MySQL 같은 서비스를 띄워 두고, 테스트가 그 진짜 서비스와 대화하게 해 줘요.', 'Testcontainers는 JUnit과 통합되어 테스트 전에 Docker 컨테이너를 띄운다. `@Testcontainers`와 static 필드의 `@Container`, 그리고 `@ServiceConnection`으로 컨테이너 접속 정보를 스프링 설정에 연결한다.', '가짜 대신 실제 백엔드 서비스로 통합 테스트를 하는 대신 Docker 의존과 컨테이너 생명주기 관리 부담을 진다. 특히 캐시된 스프링 컨텍스트보다 컨테이너가 먼저 멈추지 않게 관리 방식을 골라야 한다.',
 '## 핵심
- Docker가 실행 중이어야 한다.
- Boot 3.1부터 `@ServiceConnection`을 붙이면 컨테이너 주소·계정이 데이터소스 설정에 자동으로 연결된다. 예전에는 `@DynamicPropertySource`로 직접 넣었다.
- 컨테이너를 `static`으로 두면 테스트 클래스 안에서 한 번만 띄운다. 여러 클래스가 공유하는 싱글톤 컨테이너로 만들면 더 빠르다.
- Flyway 마이그레이션도 테스트 시작 시 그대로 적용된다.

## 주의
- H2로 테스트하면 MySQL 전용 문법(ENUM, JSON, ON DUPLICATE KEY)에서 운영과 다르게 동작할 수 있으니 주의한다.
- 컨테이너 이미지는 운영 DB 버전과 맞추기를 권한다(`mysql:8.4`).
- 처음 실행할 때 이미지를 내려받아 오래 걸린다. CI에서는 이미지 캐시를 고려하는 편이 좋다.',
 '요리 대회 연습을 할 때 장난감 부엌이 아니라 진짜 부엌을 잠깐 빌려 쓰면 실전과 똑같이 연습할 수 있죠. Testcontainers는 테스트할 때 진짜 데이터베이스를 잠깐 빌려 오는 도구예요. 테스트가 시작되면 상자(컨테이너)를 열어 MySQL 같은 서비스를 켜고, 테스트가 끝나면 상자를 닫아요.

이렇게 하면 "내 컴퓨터에서는 되는데 실제 DB에서는 안 되는" 문제를 미리 찾을 수 있어요.

## 용어
- Docker: 프로그램을 상자(컨테이너)에 담아 어디서나 똑같이 실행하게 해 주는 도구예요.
- 컨테이너: Docker가 띄운 작은 실행 환경이에요. 안에서 데이터베이스 같은 서비스가 돌아가요.
- 이미지: 컨테이너를 만드는 설계도예요. `mysql:8.4`처럼 이름과 버전으로 불러요.
- 통합 테스트: 실제 서비스와 연결해서 여러 부분을 함께 확인하는 테스트예요.

## 언제 보게 되나요
테스트 클래스 위에 `@Testcontainers`가 붙어 있거나, 필드에 `@Container`·`@ServiceConnection`이 보이면 이 도구로 실제 DB를 띄우는 테스트예요.', '## 핵심
- `@Testcontainers`는 일반 JUnit 테스트에도, `@SpringBootTest`와 함께도 쓸 수 있다. 컨테이너는 static 필드에 `@Container`로 선언한다.
- 컨테이너에 `@ServiceConnection`을 붙이면 스프링 부트가 `ConnectionDetails` 빈을 자동으로 만들어 자동 구성에 넘기고, 연결 관련 설정 속성을 덮어쓴다. `spring-boot-testcontainers` 모듈을 테스트 의존성으로 추가해야 한다.
- 서비스 연결 없이 쓰려면 `@DynamicPropertySource` 메서드에서 `registry.add("spring.neo4j.uri", neo4j::getBoltUrl)`처럼 속성을 직접 넣는다.
- 컨테이너를 `@TestConfiguration` 안의 `@Bean`으로 정의해 스프링 빈으로 관리할 수도 있다.

## 순서
1. JUnit 확장이 테스트 실행 전에 컨테이너를 띄운다.
2. 스프링이 컨테이너 정보로 연결 정보를 만든다(`@ServiceConnection` 또는 `@DynamicPropertySource`).
3. 애플리케이션 컨텍스트가 그 연결 정보로 빈을 만든다.
4. JUnit 확장을 쓰면 static 필드는 테스트 클래스가 끝난 뒤, non-static 필드는 테스트 메서드마다 컨테이너가 멈춘다.

컨테이너가 먼저 떠 있어야 접속 주소를 알 수 있으므로 1이 컨텍스트 생성보다 앞선다.

## 주의
- 연결 정보는 기본으로 Docker 이미지 이름의 저장소 부분으로 찾는다. `GenericContainer`는 어떤 이미지인지 알 수 없으므로 `@ServiceConnection(name = "redis")`처럼 이름을 알려 줘야 한다.', '## 설계 의도
스프링 부트는 Testcontainers 컨테이너를 빈으로 관리하거나, `ContainerConnectionDetailsFactory`가 컨테이너 타입·이미지 이름으로 `ConnectionDetails` 빈을 만들게 해서 접속 설정을 코드에서 지웠다. 연결 속성을 하나씩 옮겨 적는 `@DynamicPropertySource`보다 선언이 짧지만, 지원하는 팩토리가 있는 서비스에서만 자동으로 된다.

## 관리 방식 고르기
- JUnit 확장(`@Testcontainers`·`@Container`): 가장 간단하지만 컨테이너가 테스트 클래스나 메서드가 끝나면 멈춘다.
- 스프링 빈(`@TestConfiguration`의 `@Bean`) 또는 `@ImportTestcontainers`: 컨테이너 수명이 애플리케이션 컨텍스트를 따른다.
- 흔한 패턴은 컨테이너를 인터페이스의 static 필드로 선언하고 `@ImportTestcontainers(MyContainers.class)`로 가져오는 것이다.

## 위험
- 스프링 TestContext 프레임워크는 같은 설정의 컨텍스트를 캐시해 다른 테스트에 재사용한다. JUnit 확장이 이미 멈춘 컨테이너에 기대는 빈이 캐시에 남아 있으면 뒤 테스트나 빈 소멸 콜백이 실패할 수 있다.
- 컨테이너를 빈으로 관리하지 않으면 빈과 컨테이너의 종료 순서가 보장되지 않아 연결이 끊겨 예외가 날 수 있다. 컨텍스트를 캐시하는 동안 계속 써야 한다면 빈으로 관리하거나 `@ImportTestcontainers`를 쓴다.',
 '@SpringBootTest
@Testcontainers
class ConceptMapperTest {

    @Container
    @ServiceConnection                       // Boot 3.1+: 데이터소스 자동 연결
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4");

    @Autowired ConceptMapper conceptMapper;

    @Test
    void 공개된_카드만_검색한다() {
        List<Concept> result = conceptMapper.search("트랜잭션", null);
        assertThat(result).allMatch(c -> c.status() == Status.PUBLISHED);
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/testing/testcontainers.html'),

-- data/seed/concepts/spring/transaction-propagation.md
('트랜잭션 전파와 롤백 규칙', 'spring', 'SENIOR',
 '트랜잭션 전파(propagation)는 이미 트랜잭션이 진행 중일 때 새 @Transactional 메서드가 그 트랜잭션에 참여할지, 새로 시작할지를 정한다.',
 '트랜잭션 전파는 이미 진행 중인 작업 묶음이 있을 때, 새로 부른 메서드가 그 묶음에 같이 탈지 따로 새 묶음을 만들지 정하는 규칙이에요.', '`PROPAGATION_REQUIRED`는 바깥 트랜잭션에 참여하거나 없으면 새로 만들고, `REQUIRES_NEW`는 항상 독립된 물리 트랜잭션을, `NESTED`는 한 물리 트랜잭션 안에서 세이브포인트를 쓴다.', '전파 설정은 논리 트랜잭션 범위를 물리 트랜잭션에 어떻게 대응시킬지 고르는 일이다. 독립성을 얻으려면 커넥션을 더 쓰고, 자원을 아끼려면 안쪽 실패가 바깥 커밋을 막는 것을 받아들여야 한다.',
 '## 핵심
- REQUIRED(기본): 있으면 참여하고 없으면 새로 만든다. 안쪽에서 롤백이 표시되면 바깥 전체가 롤백된다.
- REQUIRES_NEW: 바깥 트랜잭션을 잠시 멈추고 독립 트랜잭션을 연다. 실패 로그처럼 바깥이 롤백돼도 남겨야 하는 기록에 쓴다.
- `rollbackFor`로 checked 예외도 롤백 대상으로 지정할 수 있다.

## 주의
- 안쪽 REQUIRED 메서드가 던진 예외를 바깥에서 잡아 삼켜도 이미 rollback-only로 표시되어 바깥 커밋 시 `UnexpectedRollbackException`이 난다.
- REQUIRES_NEW는 커넥션을 하나 더 쓰므로 남용하면 커넥션 풀이 고갈될 수 있다.',
 '친구들과 버스를 타고 여행 간다고 해 볼게요. 이미 출발한 버스가 있으면 같이 타고 가는 게 보통이에요(참여). 그런데 어떤 친구는 따로 택시를 불러 독립적으로 가기도 해요(새로 시작). 같은 버스를 탔다면 버스가 멈추면 모두 멈추고, 택시를 탔다면 버스와 상관없이 움직여요.

트랜잭션 전파도 같아요. 이미 트랜잭션이 진행 중일 때 새로 부른 메서드가 그 트랜잭션에 함께 탈지, 따로 자기 트랜잭션을 만들지 정해요.

## 용어
- 전파(propagation): 진행 중인 트랜잭션을 다음 메서드로 이어 줄지 정하는 규칙이에요.
- 물리 트랜잭션: 데이터베이스에서 실제로 열리는 진짜 트랜잭션이에요.
- 논리 트랜잭션: 스프링이 메서드마다 나눠 보는 트랜잭션 범위예요. 여러 논리 범위가 물리 트랜잭션 하나를 같이 쓸 수 있어요.
- rollback-only: "이 트랜잭션은 결국 롤백해야 한다"는 표시예요.

## 언제 보게 되나요
AI가 만든 코드에서 `@Transactional(propagation = Propagation.REQUIRES_NEW)` 같은 줄을 보거나, 테스트 중 `UnexpectedRollbackException`을 만나면 전파 규칙을 알아야 해요.', '## 핵심
- `PROPAGATION_REQUIRED`: 트랜잭션이 없으면 현재 범위에서 새로 열고, 있으면 바깥 트랜잭션에 참여한다. 같은 스레드에서 서비스 메서드가 여러 저장소 메서드를 부르는 구조에 알맞은 기본값이다.
- `PROPAGATION_REQUIRES_NEW`: 바깥 트랜잭션에 참여하지 않고 항상 독립된 물리 트랜잭션을 쓴다. 안쪽과 바깥이 각자 커밋·롤백된다.
- `PROPAGATION_NESTED`: 물리 트랜잭션 하나에 세이브포인트를 여러 개 두고, 안쪽 범위만 되돌린 뒤 바깥은 계속 진행할 수 있다. JDBC 세이브포인트에 대응하므로 JDBC 리소스 트랜잭션에서만 동작한다.

## 순서
REQUIRED에서 안쪽이 실패하는 경우는 이렇게 흘러간다.
1. 바깥 메서드와 안쪽 메서드가 각자 논리 범위를 갖지만 같은 물리 트랜잭션을 쓴다.
2. 안쪽 범위가 rollback-only 표시를 남긴다.
3. 바깥 범위는 그 사실을 모른 채 커밋을 시도한다.
4. 실제로는 롤백되고 `UnexpectedRollbackException`이 던져진다.

이 예외는 호출자가 커밋된 줄 착각하지 않도록 일부러 던지는 것이다.

## 주의
- 참여하는 트랜잭션은 바깥 범위의 특성을 따르고, 안쪽에 적은 격리 수준·타임아웃·read-only 설정은 조용히 무시된다.', '## 설계 의도
스프링은 메서드마다 논리 트랜잭션 범위를 만들고, 전파 설정으로 그 범위들을 물리 트랜잭션에 어떻게 대응시킬지 정한다. REQUIRED는 모든 범위를 한 물리 트랜잭션에 묶어 자원을 아끼는 대신, 안쪽의 rollback-only가 바깥 커밋을 막는다.

## 선택지와 기준
- 안쪽 실패를 바깥과 분리해야 한다면 REQUIRES_NEW. 안쪽은 끝나자마자 락을 풀고, 자기 격리 수준·타임아웃·read-only를 따로 선언할 수 있다.
- 일부만 되돌리고 같은 트랜잭션을 이어 가려면 NESTED. 단 JDBC 리소스 트랜잭션(`DataSourceTransactionManager`)에서만 된다.
- 안쪽 선언이 무시되는 것이 싫다면 트랜잭션 매니저의 `validateExistingTransaction`을 true로 둔다. 격리 수준이 다르거나 read-only가 어긋나는 참여를 거부한다.

## 위험
- REQUIRES_NEW는 바깥 트랜잭션의 커넥션을 쥔 채 새 커넥션을 얻는다. 여러 스레드가 동시에 그러면 커넥션 풀이 고갈되고 교착 상태까지 갈 수 있다. 풀 크기가 동시 스레드 수보다 최소 1 이상 크지 않다면 쓰지 않는다.',
 '@Service
public class AuditService {

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(String action, String reason) {
        auditMapper.insert(action, reason);   // 바깥이 롤백돼도 남는다
    }
}

@Transactional(rollbackFor = IOException.class)
public void importFile(Path path) throws IOException { }',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/tx-propagation.html'),

-- data/seed/concepts/spring/transactional-event-listener.md
('애플리케이션 이벤트 (@TransactionalEventListener)', 'spring', 'SENIOR',
 '@TransactionalEventListener는 이벤트 리스너를 이벤트가 발행된 트랜잭션의 단계에 묶는다. 기본으로는 그 트랜잭션이 커밋된 뒤에 이벤트를 처리하므로, 트랜잭션 결과가 리스너에게 중요할 때 쓴다.',
 '@TransactionalEventListener는 "저장이 확실히 끝나면 그때 알려 줘"라고 맡겨 둔 리스너예요. 이벤트를 발행한 트랜잭션이 커밋된 뒤에 이벤트를 처리해요.', '`@TransactionalEventListener`는 리스너를 트랜잭션 단계에 묶는다. 기본 `phase`는 `AFTER_COMMIT`이고 `BEFORE_COMMIT`·`AFTER_ROLLBACK`·`AFTER_COMPLETION`으로 바꿀 수 있으며, 트랜잭션이 없으면 호출되지 않는다.', '리스너 실행을 트랜잭션 결과에 묶어 커밋된 결과에만 반응하게 한다. 트랜잭션이 없으면 그 의미를 지킬 수 없으므로 기본으로 리스너를 호출하지 않는 쪽을 택했고, 예외는 `fallbackExecution`으로 명시해야 한다.',
 '## 핵심
- 일반 리스너는 `@EventListener`로 등록하고, 트랜잭션에 묶어야 하면 `@TransactionalEventListener`를 쓴다. 스프링 4.2부터 가능하다.
- 기본으로 커밋 단계(`AFTER_COMMIT`)에 묶여, 이벤트를 발행한 트랜잭션이 성공적으로 커밋된 뒤에만 처리한다.
- `phase` 속성으로 `BEFORE_COMMIT`, `AFTER_ROLLBACK`, 커밋이든 롤백이든 완료 시점인 `AFTER_COMPLETION`을 고를 수 있다.

## AI 코드에서 보이는 모습
공식 예제에서는 한 컴포넌트가 주문 생성 이벤트를 발행하고, 리스너는 그 트랜잭션이 커밋된 뒤에만 `CreationEvent<Order>`를 받아 처리한다.

## 주의
- 진행 중인 트랜잭션이 없으면 리스너는 아예 호출되지 않는다. 이 동작은 `fallbackExecution = true`로 바꿀 수 있다.
- 리액티브 트랜잭션은 스레드 로컬 대신 Reactor 컨텍스트를 쓰므로, 트랜잭션 컨텍스트를 이벤트의 source로 담아 발행해야 한다.',
 '온라인 쇼핑에 빗대어 볼게요. 결제가 확실히 끝난 뒤에야 "주문 완료" 문자를 보내야지, 결제가 실패했는데 문자부터 가면 곤란하겠죠. `@TransactionalEventListener`는 이런 순서를 맞춰 주는 리스너예요. 기본으로는 이벤트를 발행한 트랜잭션이 성공적으로 커밋된 뒤에 이벤트를 처리해요.

공식 문서 예제에서도 한 컴포넌트가 주문 생성 이벤트를 발행하고, 리스너는 그 트랜잭션이 커밋된 뒤에만 이벤트를 처리해요.

## 용어
- 리스너: 이벤트를 받아 처리하는 메서드예요. 트랜잭션과 상관없는 보통 리스너는 `@EventListener`로 만들어요.
- 커밋·롤백: 트랜잭션이 끝나는 두 가지 결과예요. 커밋은 확정, 롤백은 취소예요.
- 단계(phase): 리스너를 트랜잭션의 어느 시점에 실행할지 정하는 값이에요. 기본은 커밋 뒤(`AFTER_COMMIT`)예요.

## 언제 보게 되나요
저장한 결과가 확정된 뒤에 해야 하는 일을 나눌 때 이 애너테이션을 만나게 돼요. 트랜잭션이 없는 곳에서 발행하면 리스너가 아예 불리지 않으니, 리스너가 움직이지 않으면 트랜잭션 안에서 발행했는지부터 확인해 보세요.', '## 핵심
- 공식 예제처럼 `@Component` 빈의 메서드에 `@TransactionalEventListener`를 달고, 받을 이벤트(예: `CreationEvent<Order>`)를 파라미터로 선언한다.
- `phase` 속성으로 묶을 단계를 고른다. `BEFORE_COMMIT`, `AFTER_COMMIT`(기본), `AFTER_ROLLBACK`, 그리고 커밋·롤백을 모두 포함하는 완료 시점 `AFTER_COMPLETION`이 있다.
- 실행 중인 트랜잭션이 없으면 리스너는 호출되지 않는다. `fallbackExecution = true`를 주면 트랜잭션이 없어도 호출된다.

## 순서
1. 트랜잭션 안에서 컴포넌트가 이벤트(예: 주문 생성)를 발행한다.
2. 리스너는 지정한 트랜잭션 단계에 묶인다.
3. 기본 `AFTER_COMMIT`이면 트랜잭션이 성공적으로 커밋된 뒤에 리스너가 이벤트를 처리한다.

이 순서를 두는 이유는 현재 트랜잭션의 결과가 리스너에게 중요하기 때문이다. 결과가 정해진 뒤에 처리해야 리스너가 그 결과에 맞게 동작할 수 있다.

## 주의
- 롤백됐을 때 처리하려면 `AFTER_ROLLBACK`을, 성공·실패 모두 처리하려면 `AFTER_COMPLETION`을 명시한다.
- 리스너가 동작하지 않으면 먼저 발행 지점이 트랜잭션 안인지, `fallbackExecution`이 필요한지 확인하는 편이 빠르다.', '## 설계 의도
스프링 4.2부터 리스너를 트랜잭션 단계에 묶을 수 있게 한 것은, 현재 트랜잭션의 결과가 리스너에게 중요할 때 이벤트를 더 유연하게 쓰게 하려는 것이다. 트랜잭션이 없으면 요구한 의미를 지킬 수 없으므로 기본으로 리스너를 아예 호출하지 않는다. 그 대가로 트랜잭션 밖에서도 처리하려면 `fallbackExecution = true`로 명시해야 한다.

## 다른 선택지
- 트랜잭션 결과와 상관없는 처리라면 일반 `@EventListener`로 등록한다.
- 커밋 직전에 처리할 일은 `BEFORE_COMMIT`, 롤백 대응은 `AFTER_ROLLBACK`, 결과와 관계없이 마무리할 일은 `AFTER_COMPLETION`으로 고른다.

## 위험
- 6.1부터 `PlatformTransactionManager`의 스레드 바운드 트랜잭션과 `ReactiveTransactionManager`의 리액티브 트랜잭션을 모두 지원한다. 전자에서는 리스너가 현재 스레드에 묶인 트랜잭션을 보는 것이 보장된다.
- 리액티브 트랜잭션은 스레드 로컬이 아니라 Reactor 컨텍스트를 쓰므로, 트랜잭션 컨텍스트를 발행하는 이벤트 인스턴스의 source로 넣어야 한다. 자세한 방법은 `TransactionalEventPublisher` javadoc을 따른다.',
 'public record AnalysisRequested(long analysisId) { }

@Service
public class AnalysisService {

    @Transactional
    public long request(AnalysisRequest req, long userId) {
        Analysis analysis = Analysis.of(req, userId);
        analysisMapper.insert(analysis);  // useGeneratedKeys로 id가 채워진다
        events.publishEvent(new AnalysisRequested(analysis.getId()));
        return analysis.getId();          // 커밋되면 리스너가 실행된다
    }
}

@Component
public class AnalysisStarter {

    @Async
    @TransactionalEventListener      // 기본 AFTER_COMMIT
    public void on(AnalysisRequested event) {
        worker.run(event.analysisId());
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/data-access/transaction/event.html'),

-- data/seed/concepts/spring/transactional.md
('@Transactional 선언적 트랜잭션', 'spring', 'JUNIOR',
 '@Transactional을 메서드나 클래스에 붙이면 스프링이 메서드 시작 시 트랜잭션을 열고, 정상 종료 시 커밋, 예외 시 롤백한다.',
 '`@Transactional`은 "이 일은 전부 되거나 전부 없던 일로" 하라는 약속 도장이에요. 중간에 문제가 생기면 스프링이 그때까지 한 변경을 되돌려 줘요.', '`@Transactional`은 스프링 AOP로 동작하는 선언적 트랜잭션이다. 메서드 단위로 트랜잭션 동작을 정하고, 기본 규칙은 unchecked 예외에서만 자동 롤백이며 롤백 규칙으로 바꿀 수 있다.', '트랜잭션 코드를 비즈니스 코드 밖(AOP)으로 빼서 애플리케이션 코드 영향을 최소로 했다. 대신 동작이 설정과 규칙에 숨어 있어, 기본 롤백 규칙과 원격 호출 미지원 같은 경계를 알고 써야 한다.',
 '## 핵심
- 여러 SQL이 "모두 성공하거나 모두 실패"해야 할 때 쓴다. 예: 주문 저장 + 재고 차감.
- 보통 Service 계층 메서드에 붙인다.
- 조회만 하는 메서드는 `@Transactional(readOnly = true)`로 의도를 드러낸다.

## 주의
- 기본 설정은 unchecked 예외(`RuntimeException`)에서만 롤백한다. checked 예외는 커밋된다.
- 프록시 방식이라 같은 클래스 내부 호출에는 적용되지 않는다.
- 트랜잭션 안에서 외부 API처럼 오래 걸리는 호출을 하면 그동안 DB 커넥션을 잡고 있게 되므로 피하기를 권한다.',
 '은행 송금을 떠올려 보세요. 내 계좌에서 돈이 빠지고 친구 계좌에 돈이 들어가야 송금이 끝나요. 만약 빼는 것만 되고 넣는 게 실패하면 돈이 사라지겠죠. 그래서 두 일을 하나로 묶어 "둘 다 되거나, 둘 다 안 된 것으로" 처리해요. 이 묶음을 트랜잭션이라고 해요.

스프링에서는 메서드 위에 `@Transactional`을 붙이기만 하면 이 묶음 처리를 스프링이 대신 해 줘요. 트랜잭션을 시작하고 끝내는 코드를 내가 직접 쓰지 않아도 돼요.

## 용어
- 트랜잭션: 여러 작업을 하나로 묶어 전부 성공하거나 전부 취소되게 하는 단위예요.
- 커밋: 묶음 안의 변경을 확정하는 거예요.
- 롤백: 묶음 안의 변경을 모두 되돌리는 거예요.
- 선언적: "어떻게"를 코드로 쓰지 않고 "이렇게 해 줘"라고 표시만 하는 방식이에요.

## 언제 보게 되나요
AI가 만든 서비스 클래스에서 저장·수정·삭제를 여러 번 하는 메서드 위에 `@Transactional`이 붙어 있는 것을 자주 봐요.', '## 핵심
- 스프링의 선언적 트랜잭션 관리는 스프링 AOP로 구현된다. 트랜잭션 애스펙트 코드는 프레임워크에 들어 있어서 AOP 개념을 몰라도 쓸 수 있다.
- 트랜잭션 동작은 개별 메서드 수준까지 지정할 수 있고, EJB 같은 특별한 클래스가 아니라 어떤 클래스에도 적용할 수 있다.
- JTA 트랜잭션이든 JDBC·JPA·Hibernate의 로컬 트랜잭션이든 설정만 바꿔 같은 방식으로 쓴다.

## 순서
1. 호출이 들어오면 트랜잭션 애스펙트가 먼저 트랜잭션을 연다.
2. 실제 메서드 본문이 실행된다.
3. 정상으로 끝나면 커밋한다.
4. unchecked 예외가 나면 롤백한다.

애스펙트가 메서드를 감싸기 때문에 본문보다 먼저 시작하고 본문이 끝난 뒤에 결과를 결정할 수 있다.

## 주의
- 스프링의 기본 동작은 EJB 관례를 따라 unchecked 예외에서만 자동 롤백한다. checked 예외에서도 롤백해야 한다면 롤백 규칙(`@Transactional(rollbackFor = ...)`)으로 그 예외를 지정한다.
- 코드에서 직접 되돌려야 할 때는 `TransactionStatus`의 `setRollbackOnly()`를 부를 수 있지만, 보통은 설정의 롤백 규칙으로 해결한다.', '## 설계 의도
대부분의 스프링 사용자는 선언적 트랜잭션을 고른다. 애플리케이션 코드에 미치는 영향이 가장 적어서 비침투적인 경량 컨테이너라는 이상에 맞기 때문이다. 롤백 규칙을 자바 코드가 아닌 설정으로 선언하면 비즈니스 객체가 스프링 트랜잭션 API를 import하지 않아도 되므로 트랜잭션 인프라에 의존하지 않는다.

## EJB CMT와 비교
- EJB CMT는 JTA에 묶이지만 스프링 방식은 어떤 환경에서도 동작한다.
- 스프링은 EJB에 없는 선언적 롤백 규칙을 제공하고, AOP로 롤백 시점에 사용자 동작을 끼워 넣거나 트랜잭션 advice 옆에 다른 advice를 더할 수 있다.

## 위험과 한계
- 스프링은 고급 애플리케이션 서버처럼 원격 호출을 넘어 트랜잭션 컨텍스트를 전파하지 않는다. 문서도 보통은 트랜잭션이 원격 호출에 걸치지 않기를 원한다고 말한다.
- 기본 롤백 규칙을 모르고 checked 예외를 던지면 실패했는데도 커밋되는 상황이 생긴다. 업무 예외에 맞게 규칙을 조정하는 일이 흔하다.',
 '@Service
public class OrderService {

    @Transactional
    public void placeOrder(OrderRequest req) {
        orderMapper.insert(req);
        stockMapper.decrease(req.productId(), req.quantity());
        // 여기서 예외가 나면 insert도 롤백된다
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative.html'),

-- ───────────── web ─────────────

-- data/seed/concepts/web/async-await-promise.md
('async/await와 Promise', 'web', 'BEGINNER',
 'Promise는 비동기 작업이 돌려주는 객체로, 콜백을 함수에 넘기는 대신 이 객체에 `then`·`catch`로 붙인다. async/await는 Promise 위에 얹은 문법으로, 비동기 코드를 동기 코드처럼 읽히게 써 준다.',
 'Promise는 카페 진동벨처럼 "결과가 나오면 알려 줄게" 하고 먼저 건네받는 객체예요. async/await를 쓰면 그 결과를 기다리는 코드를 평범한 동기 코드처럼 위에서 아래로 쓸 수 있어요.', '`then(성공 콜백, 실패 콜백)`은 새 Promise를 반환해 단계를 체인으로 잇게 하고, 오류는 체인 끝의 `catch`가 모은다. async 함수에서는 같은 흐름을 `await`와 `try/catch`로 쓴다.', 'async/await는 Promise 위에 얹은 문법이라 기존 Promise 함수를 거의 그대로 쓰면서 동기 코드처럼 읽히게 해 주지만, `await`를 빠뜨려도 타입이 어긋나기 전까지 드러나지 않는다는 대가가 있다.',
 '## 핵심
- `then()`은 원래와 다른 새 Promise를 돌려주므로 단계를 이어 붙여 체인을 만들 수 있다.
- `catch(f)`는 `then(null, f)`의 줄임이라, 모든 단계의 오류 처리가 같으면 체인 끝에 하나만 단다.
- async 함수 안에서는 `await` 뒤의 실패를 `try/catch`로 잡는다.
- 여러 작업을 동시에 돌리는 조합 도구로 `Promise.all`·`Promise.allSettled`·`Promise.any`·`Promise.race`가 있다.

## AI 코드에서 보이는 모습
Vue 컴포넌트나 Pinia 액션에서 API를 부르는 코드를 읽을 때는 `await`가 붙은 줄부터 따라가 보면 흐름이 잡힌다.

## 주의
- `await`는 빠뜨리기 쉽고, 이 실수는 Promise를 값처럼 쓰다가 타입이 어긋날 때에야 드러난다.
- `then` 콜백 안에서 시작한 Promise를 `return`하지 않으면 그 결과를 추적할 수 없는 ''떠 있는(floating)'' Promise가 된다.
- `Promise.all`은 하나라도 거부되면 바로 거부되므로, 모든 작업이 끝나기를 기다려야 하면 `Promise.allSettled`를 쓴다.',
 '카페에서 주문하면 진동벨을 받죠. 음식이 나올 때까지 계산대 앞에 서 있지 않고, 벨이 울리면 받으러 가요. Promise가 이 진동벨이에요. 시간이 걸리는 함수는 결과 대신 Promise를 돌려주고, 우리는 거기에 "성공하면 이걸 해 줘", "실패하면 저걸 해 줘" 하는 콜백을 붙여요.

`async`/`await`를 쓰면 같은 일을 `await` 키워드만 빼면 동기 코드와 똑같아 보이는 모양으로 쓸 수 있어요. 그리고 `await`가 기다리는 동안 프로그램 전체가 멈추지는 않아요. 그 값이 필요한 부분만 기다리고, 다른 비동기 작업은 계속 돌아가요.

## 용어
- Promise: 비동기 작업이 돌려주는 객체예요. 여기에 콜백을 붙여 결과를 받아요.
- then·catch: Promise에 성공 콜백과 실패 콜백을 붙이는 메서드예요.
- await: Promise 앞에 붙여 그 결과가 나올 때까지 기다리게 하는 키워드예요.

## 언제 보게 되나
AI가 만든 Vue 코드에서 서버에 데이터를 요청하는 함수를 읽을 때, `await`가 붙은 줄부터 찾아보면 화면이 무엇을 기다리는지 알 수 있어요. `.then(...).catch(...)`로 이어 쓴 코드를 만나도 겁먹지 마세요. 같은 일을 다른 모양으로 쓴 것이라고 생각하면 돼요.', '## 핵심
- `then(successCallback, failureCallback)`은 원래와 다른 새 Promise를 반환하므로, 단계마다 `then`을 이어 체인을 만든다.
- `then` 콜백이 Promise를 반환하면 그 Promise가 끝날 때까지 기다렸다가, 다음 콜백에는 Promise가 아니라 이행 값이 넘어간다.
- async 함수에서는 같은 체인을 줄마다 `await`를 붙여 쓰고, 오류는 `try/catch`로 잡는다.

## 순서
1. `then`에 넘긴 함수는 이미 해결된 Promise라도 동기적으로 호출되지 않는다. `Promise.resolve().then(() => console.log(2)); console.log(1);`은 1, 2 순서로 찍힌다.
2. `setTimeout`으로 만든 `wait(0)`의 `then`보다 `Promise.resolve()` 뒤의 `then` 체인이 먼저 찍힌다.
3. `catch` 뒤에 이어 붙인 `then`은 앞에서 오류가 났든 아니든 실행된다.

`then` 콜백을 항상 비동기로 부르는 것은, 이미 해결됐는지에 따라 실행 순서가 달라지는 놀라움을 막기 위해서다.

## 주의
- `then` 콜백에서 `fetch(url)`을 시작하고 `return`을 빠뜨리면 다음 `then`은 `undefined`를 받고, 그 요청이 성공했는지도 알 수 없다.
- 경합이 있으면 더 나쁘다. 마지막 핸들러의 Promise를 반환하지 않으면 다음 `then`이 일찍 불려 덜 채워진 값을 읽는다.
- 단순한 체인은 중첩하지 말고 평평하게 두는 편이 좋다.', 'async/await는 Promise를 대신하는 새 모델이 아니라 그 위에 얹은 문법이다. 그래서 Promise를 돌려주는 기존 함수를 거의 고치지 않고 옮겨 갈 수 있고, 동시성 의미도 일반 Promise 체인과 같다. 얻는 것은 동기 코드와의 대칭으로, 체인 끝 `catch`가 하던 일을 `try/catch` 하나로 쓴다. Promise 체인 끝의 `catch()`는 던진 예외와 프로그래밍 오류까지 잡으므로, async/await 없이 `try/catch`를 쓸 일은 거의 없다.

### 동시성 선택지
- `Promise.all`: 결과를 배열로 받지만, 하나가 거부되면 즉시 거부되고 나머지 작업의 결과는 반환값으로 얻을 수 없다.
- `Promise.allSettled`: 모든 작업이 끝날 때까지 기다린 뒤 이행된다.
- 순차 조합: `reduce`로 `then`을 잇거나 `for...of` 안에서 `await`해 앞 결과를 다음 함수에 넘긴다.

### 위험
- `Promise.all`이 일찍 거부된 뒤에도 남은 작업은 계속 돌아, 예상치 못한 상태가 남을 수 있다.
- 처리되지 않은 거부를 받는 rejection 이벤트 핸들러는 컨텍스트마다 전역이라, 출처와 상관없이 모든 오류가 같은 핸들러로 간다.
- `setTimeout` 같은 콜백 API는 가장 낮은 층에서 한 번 Promise로 감싸고, 그 뒤로는 직접 부르지 않는 편이 안전하다.',
 'async function loadDashboard(userId) {
  try {
    const [profile, stats] = await Promise.all([
      api.get("/api/users/" + userId),
      api.get("/api/users/" + userId + "/stats"),
    ]);
    return { profile: profile.data, stats: stats.data };
  } catch (error) {
    console.error("대시보드 로딩 실패", error);
    throw error;
  }
}',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Using_promises'),

-- data/seed/concepts/web/bean-validation.md
('Bean Validation (@Valid)', 'web', 'JUNIOR',
 'Bean Validation은 모델 필드에 `@NotNull`·`@Size`·`@Min` 같은 제약을 선언해 두면 검증기가 그 선언대로 객체를 검사하게 하는 Java API이고, 스프링이 이를 지원한다.',
 'Bean Validation은 입력 칸마다 "꼭 채우기", "64자 이하" 같은 규칙 스티커를 붙여 두면, 검사기가 그 스티커대로 값이 맞는지 대신 확인해 주는 방식이에요.', '필드에 `@NotNull`·`@Size`·`@Min` 같은 제약 애너테이션을 선언하면 Bean Validation 검증기가 그 선언대로 객체를 검사한다. 스프링은 `LocalValidatorFactoryBean`으로 검증기를 빈으로 만들어 주입할 수 있게 한다.', '검증 규칙을 흩어진 if 문 대신 모델 위의 선언(메타데이터)으로 모아 여러 계층이 공유하게 했지만, 서비스 메서드 검증은 AOP 프록시에 기대므로 프록시의 제약을 그대로 안는다.',
 '## 핵심
- `DataBinder`에 검증기를 설정하고 `binder.validate()`를 부르면 검증 오류가 binder의 `BindingResult`에 자동으로 쌓인다.
- 스프링 MVC는 AOP 없이 같은 메서드 검증 기반을 내장으로 지원한다.
- 클래스패스에 Hibernate Validator 같은 공급자가 있으면 자동으로 감지된다.

## 패키지 이름
- 검증 API 타입은 `jakarta.validation` 패키지에 있다 (`jakarta.validation.Validator`, `jakarta.validation.ConstraintValidator`). AI가 다른 패키지를 import한 코드를 내놓으면 이 이름부터 확인해 보자.

## 주의
- 서비스 메서드를 검증하려면 대상 클래스에 `@Validated`를 붙여야 한다. AI 코드에서 자주 빠진다.
- 메서드 검증은 프록시를 거치므로 메서드·접근자로 호출해야 하고, 직접 필드 접근으로는 동작하지 않는다.
- 입력 형식은 DTO 제약으로, "이미 가입된 이메일" 같은 비즈니스 규칙은 Service에서 확인하는 편이 역할이 잘 나뉜다.',
 '놀이기구 입구에 "키 120cm 이상" 표지판이 붙어 있으면, 직원은 표지판에 적힌 대로만 확인하면 돼요. Bean Validation도 같아요. 데이터를 담는 클래스의 필드 위에 "비어 있으면 안 됨", "64자 이하", "0 이상" 같은 규칙을 애너테이션으로 붙여 두면, 검증기가 그 규칙대로 값을 검사해요. 규칙을 if 문으로 여기저기 흩어 쓰지 않아도 되고, 규칙이 필드 바로 옆에 있어 읽기도 쉬워요.

## 용어
- 제약(constraint): 값이 지켜야 할 규칙이에요. `@NotNull`, `@Size(max=64)`, `@Min(0)`처럼 써요. 기본 제공 규칙 말고 직접 만든 규칙도 쓸 수 있어요.
- 검증기(Validator): 붙어 있는 규칙을 읽고 실제 값을 확인하는 부품이에요.
- 애너테이션: `@`로 시작하는 표시예요. 코드에 설명표를 붙이는 것과 비슷해요.
- Hibernate Validator: Bean Validation 공급자 중 하나예요. 클래스패스에 있으면 스프링이 알아서 찾아 써요.

## 언제 보게 되나
AI가 만든 회원가입·글쓰기 요청 클래스(DTO)를 열면 필드마다 `@NotNull`, `@Size` 같은 애너테이션이 줄줄이 붙어 있는 것을 자주 봐요. 그 클래스가 "어떤 입력을 받아 주는지"가 거기에 적혀 있다고 생각하면 돼요.', '## 핵심
- 필드에 제약을 선언하면 런타임이 그 제약을 강제한다. 기본 제약 외에 직접 만든 제약도 쓸 수 있다.
- `LocalValidatorFactoryBean`을 빈으로 두면 기본 부트스트랩으로 Bean Validation이 초기화되고, 클래스패스에 있는 Hibernate Validator 같은 공급자가 자동으로 감지된다.
- 이 빈은 `jakarta.validation.Validator`를 구현하고 스프링의 `org.springframework.validation.Validator`로도 적응하므로 어느 쪽 타입으로도 주입받을 수 있다.

## 순서
1. `DataBinder`를 대상 객체로 만들고 `setValidator`로 검증기를 정한 뒤, `binder.bind(...)`로 값을 대상 객체에 채운다.
2. `binder.validate()`를 호출해 검증기를 실행한다. 검증 오류는 `getBindingResult()`로 꺼낸다.
3. `LocalValidatorFactoryBean`이 스프링 Validator로 쓰이면 내부 jakarta 검증기를 부른 뒤 `ConstraintViolation`을 `FieldError`로 바꿔 `Errors`에 등록한다.

문서 예제도 대상 객체에 바인딩을 마친 다음 검증 로직을 호출하는 순서다.

## 주의
- `@Valid` 메서드 파라미터는 필드·속성의 위반까지 연쇄(cascade)로 잡히고, 그 결과는 오류를 `FieldError`로 보여 주는 `ParameterErrors`로 묶인다.
- 서비스 메서드 파라미터를 검증하려면 `MethodValidationPostProcessor`를 빈으로 등록하고 클래스에 `@Validated`를 붙인다.
- `@Size` 위반이면 `Size.person.name`, `Size.name`, `Size.java.lang.String`, `Size` 같은 오류 코드가 만들어지므로, 메시지 소스에 그 코드로 문구를 등록해 기본 메시지를 바꿀 수 있다.', '제약을 애너테이션 메타데이터로 선언하게 한 것은 검증 규칙을 모델 옆에 모아 웹·서비스 계층이 같은 규칙을 공유하게 하려는 설계다. 대신 규칙이 언제 실행되는지는 프레임워크가 정하므로, 호출 경로마다 검증이 실제로 도는지 확인해야 한다.

### 다른 선택지
- 메서드 검증(`MethodValidationPostProcessor` + `@Validated`): 서비스 경계에서 파라미터를 검사한다. 인터페이스 메서드면 JDK 동적 프록시, 아니면 CGLIB 프록시에 기대므로 프록시의 제약을 받고, 직접 필드 접근으로는 동작하지 않는다.
- 스프링 MVC·WebFlux의 내장 메서드 검증: 같은 기반을 AOP 없이 쓴다. 웹 입력만 검사하면 이쪽으로 충분하다.
- `DataBinder`에 로컬로 거는 스프링 `Validator`: `addValidators`·`replaceValidators`로 여러 검증기를 걸 수 있어, 전역 Bean Validation과 로컬 규칙을 함께 쓸 때 맞다.

### 예외 모양 고르기
기본은 `ConstraintViolationException`이다. `setAdaptConstraintViolations(true)`를 켜면 `MethodValidationException`이 나고, 오류가 파라미터별 `ParameterValidationResult`로 묶인다. 오류 응답을 파라미터 단위로 만들려면 후자가 다루기 쉽다.

### 위험
커스텀 `ConstraintValidator`는 `SpringConstraintValidatorFactory` 덕분에 다른 빈을 주입받을 수 있다. 편하지만 DB 조회 같은 무거운 의존을 넣으면 검증이 느려지고 단위 테스트가 어려워지니 꼭 필요한 곳에만 쓴다.',
 'import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 64) String password,
        @NotBlank @Size(max = 20) String nickname) { }

@PostMapping("/api/auth/signup")
public ResponseEntity<Void> signup(@Valid @RequestBody SignupRequest req) { ... }',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/validation/beanvalidation.html'),

-- data/seed/concepts/web/cookie-session.md
('쿠키와 세션', 'web', 'BEGINNER',
 'HTTP는 요청끼리 기억이 없으므로, 서버는 쿠키로 브라우저에 작은 값을 저장하게 하고 다음 요청마다 돌려받는다. 세션은 서버가 사용자 상태를 저장하고 그 식별자만 쿠키로 주고받는 방식이다.',
 '쿠키는 서버가 브라우저에 채워 주는 손목 밴드 같은 거예요. 브라우저가 다음 요청마다 밴드를 보여 주면 서버가 "아까 그 사람이구나" 하고 알아봐서 로그인 상태가 이어져요.', '서버가 응답의 `Set-Cookie` 헤더로 값을 주면 브라우저가 저장했다가 같은 서버로 가는 요청의 `Cookie` 헤더에 담아 보낸다. `Expires`·`Max-Age`·`Domain`·`Path`·`Secure`·`HttpOnly`로 수명과 범위를 정한다.', '쿠키는 상태 없는 HTTP에 상태를 붙이는 가장 단순한 수단이지만, 모든 요청에 실려 가는 성능 비용과 XSS·CSRF로 인증된 세션이 탈취될 위험을 함께 진다.',
 '## 핵심
- 서버가 `Set-Cookie` 헤더로 쿠키를 주면, 브라우저는 조건이 맞는 요청마다 `Cookie` 헤더로 자동 전송한다.
- 보안 속성:
  - `HttpOnly`: 자바스크립트에서 읽을 수 없다. 토큰 탈취(XSS)를 줄인다.
  - `Secure`: HTTPS에서만 전송한다.
  - `SameSite=Strict|Lax|None`: 다른 사이트에서 시작된 요청에 쿠키를 보낼지 정한다. CSRF를 줄인다.
  - `Max-Age`·`Expires`: 수명. `Path`: 전송할 경로 범위.
- 세션 방식은 서버 메모리·저장소에 상태가 있고, JWT 방식은 토큰 자체에 정보가 있다. Refresh 토큰을 HttpOnly 쿠키에 두는 혼합 방식도 많이 쓴다.

## 주의
- 토큰을 `localStorage`에 두면 XSS 한 번에 탈취된다. 민감한 토큰은 HttpOnly 쿠키가 낫다.
- 쿠키로 인증하면 CSRF 대책(SameSite, CSRF 토큰)이 필요하다.
- 프론트와 백엔드 출처가 다르면 `credentials: "include"`와 CORS `allowCredentials`가 함께 필요하다.',
 '놀이공원 입구에서 손목 밴드를 채워 주면, 놀이기구마다 밴드만 보여 주면 되죠. 매번 표를 다시 살 필요가 없어요. 쿠키가 이 손목 밴드예요. HTTP는 요청 하나하나를 따로 처리해서 앞 요청을 기억하지 못해요. 그래서 서버가 쿠키를 건네고 브라우저가 다음 요청마다 그것을 함께 보내면, 서버는 두 요청이 같은 브라우저에서 왔다는 것을 알 수 있어요. 로그인 상태를 유지하는 것도 이 원리예요.

## 용어
- 쿠키: 서버가 브라우저에 보내 저장하게 하는 작은 데이터 조각이에요.
- 세션 관리: 로그인, 장바구니처럼 서버가 기억해야 할 정보를 다루는 일이에요. 쿠키의 대표적인 쓰임이에요.
- HttpOnly: 자바스크립트가 읽지 못하게 막는 쿠키 표시예요.
- Secure: HTTPS로 암호화된 요청에만 실어 보내라는 표시예요.

## 언제 보게 되나
로그인 기능을 만들 때, 개발자 도구의 저장소(Storage) 화면에서 쿠키 목록을 볼 때, AI가 만든 로그인 응답 코드에 `Set-Cookie`가 있을 때 만나요. 비밀번호 같은 민감한 정보는 쿠키에 넣지 않는다는 것만은 꼭 기억하세요.', '## 순서
1. 서버가 응답에 `Set-Cookie: 이름=값`을 담아 보낸다. 한 응답에 여러 개를 둘 수 있다.
2. 브라우저가 쿠키를 저장한다.
3. 이후 같은 서버로 보내는 요청마다 저장한 쿠키를 `Cookie: a=1; b=2`처럼 한 헤더에 모아 돌려보낸다.
4. 만료된 쿠키나 `Domain`·`Path` 범위 밖의 요청에는 보내지 않는다.

## 핵심 속성
- 수명: `Expires`·`Max-Age`가 없으면 세션 쿠키라 현재 세션이 끝날 때 지워진다. 있으면 그 날짜나 기간이 지나 지워진다. 만료 시각은 서버가 아니라 클라이언트 시간 기준이다.
- `Domain`: 생략하면 현재 호스트에만 보내고 서브도메인은 빠진다. 지정하면 서브도메인이 항상 포함된다.
- `Path=/docs`면 `/docs/Web/HTTP`처럼 그 아래 경로에도 보낸다.
- `HttpOnly`면 `document.cookie`로 읽을 수 없고 서버로만 전송된다. 서버 쪽 세션 쿠키는 보통 이렇게 둔다.

## 주의
- 세션 쿠키라도 브라우저가 재시작 때 세션을 복원하면 계속 남을 수 있다. 로그아웃은 서버 쪽에서 무효화하는 흐름으로 설계한다.
- `Secure`를 붙여도 민감한 값을 쿠키에 직접 담지 않는다.
- 클라이언트에 데이터를 저장하는 게 목적이면 쿠키 대신 `localStorage`·`sessionStorage`·IndexedDB를 쓴다. 쿠키는 매 요청에 실려 가서 성능을 떨어뜨린다.', '쿠키는 브라우저가 알아서 실어 보낸다는 점이 장점이자 약점이다. 클라이언트 코드 없이 상태가 이어지지만, 같은 이유로 공격자가 만든 요청에도 함께 실려 간다.

### 설계 대가
- 모든 요청에 실려 가므로 특히 모바일 회선에서 성능 비용이 된다. 그래서 클라이언트 저장 용도로는 Web Storage나 IndexedDB가 권장된다.
- 쿠키는 인증된 세션을 식별하는 데 쓰이므로, 가로채이면 곧바로 세션 하이재킹으로 이어진다. 흔한 경로는 소셜 공학과 XSS다.

### 위험과 대응
- XSS: 자바스크립트가 읽을 수 있는 쿠키는 `document.cookie`를 외부 주소로 보내는 코드 한 줄로 새어 나간다. 세션 쿠키에는 `HttpOnly`를 둔다.
- CSRF: 로그인 쿠키가 살아 있으면 다른 페이지에 심은 이미지 태그 하나로 송금 같은 민감한 요청이 나갈 수 있다. `SameSite`, 민감한 동작의 추가 확인, 민감한 쿠키의 짧은 수명, 입력 필터링을 함께 쓴다.
- `Domain`을 지정하면 서브도메인까지 쿠키가 퍼진다. 필요 없으면 생략해 현재 호스트로 좁힌다.

### 다른 고려
서드파티 쿠키는 광고·추적에 주로 쓰이고 차단 도구도 있다. EU처럼 기기에 정보를 저장하기 전에 사용자 동의를 요구하는 지역도 있으므로, 추적용 쿠키는 고지·동의 흐름과 함께 설계한다.',
 '// Spring: Refresh 토큰을 HttpOnly 쿠키로 내려주기
ResponseCookie cookie = ResponseCookie.from("refresh_token", refreshToken)
        .httpOnly(true)
        .secure(true)
        .sameSite("Strict")
        .path("/api/auth")
        .maxAge(Duration.ofDays(14))
        .build();
return ResponseEntity.ok()
        .header(HttpHeaders.SET_COOKIE, cookie.toString())
        .body(new TokenResponse(accessToken));

// 응답 헤더
// Set-Cookie: refresh_token=...; Path=/api/auth; Max-Age=1209600; Secure; HttpOnly; SameSite=Strict',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/HTTP/Guides/Cookies'),

-- data/seed/concepts/web/cors.md
('CORS', 'web', 'JUNIOR',
 'CORS는 브라우저가 다른 출처(도메인·포트)로 보내는 요청을 서버가 허용하는지 확인하는 규칙이다. 프론트(5173)와 백엔드(8080)를 따로 띄우면 바로 CORS 오류를 만난다.',
 'CORS는 브라우저가 "다른 곳(출처)에서 온 요청"을 서버가 허락했는지 확인하는 방문자 명단 같은 거예요. 서버가 명단에 적어 준 출처의 화면만 응답을 받을 수 있어요.', '스프링 MVC는 `@CrossOrigin`이나 `WebMvcConfigurer.addCorsMappings`로 허용할 출처·메서드·헤더를 선언하게 하고, `HandlerMapping`이 preflight 요청에는 직접 응답하고 실제 요청에는 CORS 응답 헤더를 붙인다.', 'CORS는 IFRAME·JSONP 같은 우회 대신 서버가 허용 범위를 선언하게 한 규약이다. 자격 증명을 허용할수록 설정한 도메인을 깊이 신뢰하게 되어 공격 표면이 넓어진다.',
 '## 핵심
- 출처는 프로토콜 + 호스트 + 포트다. 포트만 달라도 다른 출처다.
- 브라우저는 응답의 `Access-Control-Allow-Origin` 등 헤더를 보고 허용 여부를 판단한다. 서버가 아니라 브라우저가 막는 것이다.
- JSON 요청이나 Authorization 헤더가 있으면 먼저 OPTIONS 사전 요청(preflight)을 보낸다.

## 주의
- 스프링 시큐리티를 쓰면 시큐리티 설정에서도 CORS를 켜야 preflight가 인증에 막히지 않는다.
- `allowedOrigins("*")`와 자격 증명 허용을 같이 쓸 수 없다. 허용할 출처를 명시한다.

더 읽기: MDN 교차 출처 리소스 공유 https://developer.mozilla.org/ko/docs/Web/HTTP/Guides/CORS',
 '아파트 경비실을 떠올려 보세요. 방문객이 오면 경비원은 그 집이 미리 알려 준 방문자 명단을 보고 들여보낼지 정해요. 브라우저가 경비원이고, 서버의 CORS 설정이 방문자 명단이에요.

브라우저는 보안 때문에 지금 페이지와 다른 출처로 보내는 자바스크립트 요청을 기본으로 막아요. 한 탭에 은행 사이트, 다른 탭에 나쁜 사이트가 열려 있을 때, 나쁜 사이트의 스크립트가 내 로그인 정보로 은행 API를 부르면 안 되니까요. 서버가 "이 출처는 괜찮다"고 미리 선언해 두어야 브라우저가 응답을 화면에 넘겨줘요.

## 용어
- 출처(origin): 요청을 보낸 페이지가 어디인지를 나타내요. 요청의 `Origin` 헤더에 담겨 가요.
- preflight: 본 요청 전에 "이렇게 보내도 되나요?" 하고 먼저 묻는 예비 요청이에요.
- 자격 증명(credentials): 쿠키처럼 사용자를 알아보는 정보예요.

## 언제 보게 되나
프론트엔드 개발 서버와 백엔드 서버를 따로 띄우고 처음 API를 부를 때, 브라우저 콘솔에 CORS 오류가 빨갛게 뜨는 것으로 처음 만나요.', '## 핵심
- 교차 출처 요청(`Origin` 헤더가 있고 요청 호스트와 다른 요청)을 받으려면 CORS 설정을 명시해야 한다. 맞는 설정이 없으면 CORS 헤더가 붙지 않고 브라우저가 응답을 거부한다.
- 메서드·클래스 단위는 `@CrossOrigin`, 전역은 `addCorsMappings`에서 `registry.addMapping("/api/**")`로 선언한다.
- `@CrossOrigin` 기본값은 모든 출처·모든 헤더·그 메서드에 매핑된 HTTP 메서드, `maxAge` 30분이다. 전역 설정의 기본 메서드는 GET·HEAD·POST다.

## 순서
1. `HandlerMapping`이 요청을 핸들러에 매핑한다.
2. 그 요청과 핸들러에 맞는 CORS 설정을 확인한다.
3. preflight 요청이면 바로 응답하고, 단순·실제 요청이면 가로채 검증한 뒤 필요한 CORS 응답 헤더를 붙인다.

핸들러를 먼저 찾는 이유는 전역 설정에 핸들러별 `@CrossOrigin` 설정까지 합쳐야 최종 허용 범위가 정해지기 때문이다.

## 주의
- 전역 설정에서 PUT·DELETE가 필요하면 `allowedMethods`에 직접 적는다. 기본은 GET·HEAD·POST뿐이다.
- `allowCredentials(true)`를 켜면 `allowedOrigins`에 `"*"`를 쓸 수 없다. 구체적인 도메인을 적거나 `allowedOriginPatterns`를 쓴다.
- 스프링 시큐리티는 자체 CORS 지원이 있으므로, `CorsFilter`를 따로 만들기 전에 시큐리티 쪽 설정을 먼저 확인한다.', 'CORS는 브라우저가 막고 서버가 허용 범위를 선언하는 구조다. IFRAME이나 JSONP처럼 덜 안전하고 기능도 약한 우회 대신, 표준 헤더로 허용 범위를 표현하게 한 것이 설계 의도다. 대가는 서버 설정이 곧 보안 정책이 된다는 점이다.

### 설정 위치 고르기
- `@CrossOrigin`: 핸들러 단위로 세밀하다. 대신 흩어지면 전체 정책을 한눈에 보기 어렵다.
- `addCorsMappings` 전역 설정: 하나의 전역 맵이 모든 `HandlerMapping`에 전달된다. 대부분 앱의 기본 선택이다.
- `CorsFilter` + `CorsConfigurationSource`: 필터 단계에서 처리한다. 스프링 시큐리티와 함께 쓸 때는 시큐리티의 내장 지원과 겹치지 않게 본다.

전역과 로컬 설정은 대체로 더해진다(출처 목록을 합친다). `allowCredentials`·`maxAge`처럼 값 하나만 받는 속성은 로컬 값이 전역 값을 덮는다.

### 위험
- `allowCredentials`는 설정한 도메인을 높게 신뢰하는 선택이다. 쿠키·CSRF 토큰 같은 사용자별 민감 정보가 노출될 표면이 넓어진다.
- 자격 증명을 켠 상태에서 `allowedHeaders`·`allowedMethods`의 `"*"`는 preflight 요청의 헤더·메서드를 그대로 복사해 돌려준다. `exposedHeaders`의 `"*"`는 자격 증명 여부와 상관없이 와일드카드 그대로 쓰인다. 편하지만 가능하면 유한한 값 목록을 둔다.',
 '@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:5173")
                .allowedMethods("GET", "POST", "PATCH", "DELETE")
                .allowCredentials(true);
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc-cors.html'),

-- data/seed/concepts/web/fetch-api.md
('Fetch API', 'web', 'BEGINNER',
 'Fetch API는 브라우저에서 HTTP 요청을 보내는 표준 함수 fetch()다. Promise를 반환하므로 async/await와 함께 쓴다. axios 같은 라이브러리도 내부 개념은 같다.',
 'fetch는 브라우저에서 서버로 "이 자료 좀 주세요" 하고 택배를 부르는 함수예요. 답은 상자째 오기 때문에 상자를 열어 안의 내용(JSON)을 한 번 더 꺼내야 해요.', '`fetch(url, init)`는 `Response`로 이행하는 Promise를 돌려주고, 본문은 `response.json()`·`blob()` 같은 추출 메서드로 다시 Promise를 받아 꺼낸다. 404 같은 응답은 거부되지 않으니 `response.ok`를 확인한다.', 'fetch는 콜백 기반 XMLHttpRequest를 Promise 기반으로 대체해 서비스 워커에서도 쓰게 했지만, HTTP 오류를 거부로 바꾸지 않는 저수준 API라 상태 확인과 본문 파싱은 호출하는 쪽이 맡는다.',
 '## 핵심
- `fetch(url, { method, headers, body })` → `Response`. 본문은 `await res.json()`으로 꺼낸다.
- JSON을 보낼 때는 `Content-Type: application/json`과 `JSON.stringify(body)`.
- 쿠키를 함께 보내려면 `credentials: "include"`(다른 출처) 또는 `"same-origin"`.
- `AbortController`로 요청을 취소하거나 타임아웃을 건다.

## 주의
- **fetch는 404·500에서도 예외를 던지지 않는다.** 네트워크 실패일 때만 reject된다. `res.ok`를 직접 확인한다. axios는 2xx가 아니면 예외를 던지므로 둘의 동작이 다르다.
- 응답 본문은 한 번만 읽을 수 있다.
- 204 응답에 `res.json()`을 부르면 오류가 난다.',
 '택배를 받으면 상자를 먼저 받고, 상자를 열어야 안의 물건을 꺼낼 수 있죠. `fetch()`도 같아요. 서버에 요청을 보내면 먼저 응답 상자(`Response`)가 오고, 그 안의 JSON 내용은 `json()`을 불러 한 번 더 꺼내야 해요. 두 단계 모두 기다려야 하는 일이라 보통 `await`를 두 번 써요.

그리고 상자가 도착했다고 주문한 물건이 들어 있는 건 아니에요. 서버가 "없는 주소(404)"라고 답해도 fetch는 실패로 보지 않아요. 그래서 상자에 붙은 `ok` 표시를 꼭 확인해야 해요.

## 용어
- 요청(Request): 브라우저가 서버에 보내는 "이것 주세요" 메시지예요.
- 응답(Response): 서버가 돌려준 답 전체예요. 상태 코드, 헤더, 본문이 들어 있어요.
- JSON: 서버와 데이터를 주고받을 때 자주 쓰는 글자 형식이에요.
- `response.ok`: 상태 코드가 200~299이면 true가 되는 표시예요.

## 언제 보게 되나
AI가 만든 프론트엔드 코드에서 목록을 불러오거나 글을 저장하는 함수를 열면 `fetch(`나 비슷한 요청 라이브러리 호출이 꼭 들어 있어요.', '## 순서
1. `fetch(url, init)`을 부르면 Promise가 돌아온다. `init`에는 `method`, `headers`, `body`, `credentials`, `mode`, `signal` 같은 옵션을 넣는다.
2. 응답이 오면 Promise가 `Response`로 이행한다. 네트워크 오류나 잘못된 CORS 설정이면 `TypeError`로 거부된다.
3. `response.ok`(200~299)와 `status`로 성공 여부를 확인한다.
4. `response.json()`·`text()`·`blob()`으로 본문을 꺼낸다. 이것도 Promise다.

상태를 먼저 보는 이유는 404·500 응답도 이행으로 오기 때문이다. 오류 응답 본문을 성공 데이터처럼 쓰면 화면에 엉뚱한 값이 나온다.

## 옵션
- JSON 전송: `headers: { "Content-Type": "application/json" }`와 `body: JSON.stringify(data)`. body의 유형은 Content-Type과 맞아야 한다.
- 파일 전송: `FormData`를 `body`에 넣는다. Content-Type을 명시하지 않으면 요청이 알아서 설정한다.
- `credentials`: 기본은 `same-origin`이다. 교차 출처에도 자격 증명을 보내려면 `include`, 보내지 않으려면 `omit`.
- 취소: `AbortController`의 `signal`을 넘기고 `controller.abort()`를 부른다.

## 주의
- 요청·응답 본문은 한 번만 읽을 수 있다. 두 번 써야 하면 읽기 전에 `clone()`으로 복사한다.
- `credentials: "include"`면 서버의 `Access-Control-Allow-Origin`에 와일드카드를 쓸 수 없다.', 'Fetch API는 요청·응답·헤더를 `Request`·`Response`·`Headers` 객체로 드러내는 저수준 인터페이스다. 콜백 기반 XMLHttpRequest를 Promise 기반으로 바꾸고 서비스 워커에서도 같은 객체를 쓰게 한 것이 설계 의도다. 대가로 HTTP 오류를 거부로 바꾸거나 JSON을 자동 파싱하는 편의는 없다. 거부는 네트워크 오류·CORS 오류 같은 설정 문제에만 일어난다.

### 고르는 기준
- 호출마다 `ok` 확인과 파싱을 반복하게 되므로, 실무에서는 상태 확인·오류 변환·JSON 파싱을 묶은 공통 함수를 하나 두는 편이 낫다.
- 같은 요청을 옵션만 바꿔 다시 쓰려면 `new Request(기존요청, init)`으로 복사한다. 본문은 한 번만 읽히므로 복사는 본문을 읽기 전에 한다.
- 응답 형식이 확실하지 않으면 `headers.get("content-type")`을 먼저 보고 파싱한다.

### 위험
- `credentials: "include"`는 교차 출처 요청에도 자격 증명을 싣는다. 서버는 정확한 출처를 지정해야 하고, 브라우저는 preflight에는 자격 증명을 보내지 않는다.
- 스트림으로 읽는 본문 청크는 줄 단위로 나뉘지 않은 `Uint8Array`다. 디코딩과 줄 나누기를 직접 해야 한다.
- `Headers` 메서드는 잘못된 헤더 이름이나 불변 보호에 걸리면 `TypeError`를 던지지만, 그 밖의 실패는 조용히 넘어간다. 헤더를 바꿨다고 믿지 말고 결과를 확인한다.',
 'async function createPost(post) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 10_000);
  try {
    const res = await fetch("/api/posts", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(post),
      credentials: "same-origin",
      signal: controller.signal,
    });
    if (!res.ok) {
      const error = await res.json();          // {code, message}
      throw new Error(error.message);
    }
    return await res.json();
  } finally {
    clearTimeout(timer);
  }
}',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/API/Fetch_API/Using_Fetch'),

-- data/seed/concepts/web/filter-interceptor.md
('필터와 인터셉터', 'web', 'SENIOR',
 '서블릿 `Filter`는 나머지 필터 체인과 대상 서블릿 처리의 앞뒤에 공통 로직을 끼워 넣고, spring-web은 CORS·URL 처리 같은 필터를 기본 제공한다. 컨트롤러 단위로 끼어들 일은 인터셉터에 맡기는 편이 구분하기 쉽다.',
 '필터와 인터셉터는 건물 정문 보안 검색대와 각 층 사무실 앞 안내원 같은 거예요. 둘 다 요청이 목적지에 닿기 전에 공통으로 확인할 일을 한곳에서 맡아요.', '스프링 MVC 문서는 CORS 처리용 `CorsFilter`, 경로 끝 슬래시를 다루는 `UrlHandlerFilter` 같은 서블릿 필터를 제공한다. 직접 만들 때는 스프링 빈 수명주기와 묶이는 `GenericFilterBean`이나 요청당 한 번만 도는 `OncePerRequestFilter`를 기반 클래스로 쓴다.', '공통 처리를 필터와 인터셉터 두 층에 나눠 둘 수 있게 해 각 일을 알맞은 단계에 놓게 했지만, 스프링 시큐리티 필터 체인과의 순서를 잘못 잡으면 CORS 같은 처리가 의도대로 돌지 않는다.',
 '## 핵심
- 필터는 나머지 필터 체인과 대상 서블릿 처리의 앞과 뒤에서 실행된다.
- 필터: 인코딩, 보안(스프링 시큐리티 필터 체인), 요청 로깅처럼 스프링 MVC 바깥에서도 필요한 일.
- 스프링 부트에서는 `Filter`를 빈으로 선언하면 부트가 등록해 준다.

## 주의
- `FilterRegistrationBean`으로 등록할 때는 `ForwardedHeaderFilter`처럼 비동기·오류 처리에도 걸려야 하는 필터에 `DispatcherType.ASYNC`·`DispatcherType.ERROR`를 `REQUEST`와 함께 넣는다.
- 요청을 감싸 바꾸는 `ForwardedHeaderFilter`는 `RequestContextFilter` 같은 다른 필터보다 앞에 둬야 뒤쪽 처리기가 바뀐 요청을 본다.',
 '큰 회사 건물을 떠올려 보세요. 정문 보안 검색대는 누가 어느 층에 가든 모든 방문객을 똑같이 확인해요. 반면 층마다 있는 안내원은 "이 사무실에 온 사람"만 보고 필요한 안내를 해 주죠. 필터가 정문 검색대, 인터셉터가 층별 안내원에 가까워요.

둘 다 요청이 컨트롤러에 닿기 전후로 끼어들어 공통 작업을 하게 해 줘요. 다른 출처에서 온 요청을 허용할지 정하는 일(CORS)이나 주소 끝의 `/`를 정리하는 일을 컨트롤러마다 따로 쓰지 않고 한곳에 맡길 수 있어요.

## 용어
- 필터(Filter): 모든 요청이 지나가는 입구에서 일하는 부품이에요.
- 인터셉터(Interceptor): 스프링 MVC 안에서 컨트롤러 호출 앞뒤에 끼어드는 부품이에요.
- 공통 관심사: 여러 기능이 똑같이 필요로 하는 일이에요.

## 언제 보게 되나
스프링 부트 프로젝트에서는 `Filter`를 빈으로 선언만 해도 부트가 등록해 줘요. 그래서 설정 클래스에 필터 빈이 보이면 이 이야기예요. AI 코드에서 공통 처리를 발견하면 필터인지 인터셉터인지부터 확인해 보세요.', '## 핵심
- 스프링 MVC는 컨트롤러 애너테이션으로 세밀한 CORS 설정을 지원한다. 다만 스프링 시큐리티와 함께 쓸 때는 내장 `CorsFilter`에 기대고, 이 필터를 시큐리티 필터 체인보다 앞에 두는 것이 권장된다.
- 예전에는 스프링 MVC가 URL 끝 슬래시(`/users/`와 `/users`)를 같은 경로로 매칭했다. 이 기능은 보안상 이유로 6.0에서 deprecated, 7.0에서 제거되었고 `UrlHandlerFilter`가 더 안전한 대안이다.

## 나누는 기준
1. 인증 전에 끝나야 하는 일(CORS 사전 요청 응답 같은 것)은 필터에 두고, 시큐리티 체인보다 앞에 놓는다.
2. 요청 경로를 정리하는 일(끝 슬래시 처리)도 매칭 전에 일어나야 하므로 필터에서 한다.
3. 컨트롤러마다 다르게 다룰 일은 인터셉터 쪽에 두는 편이 찾기 쉽다.

끝 슬래시를 필터에서 먼저 지우는 이유는 URL 기반 인가 판단과 요청 매핑이 서로 다른 경로를 보지 않게 하려는 것이다. CORS를 인터셉터나 컨트롤러에만 두면, 시큐리티가 먼저 막은 요청에는 CORS 헤더가 붙지 않는다.

## 주의
- `UrlHandlerFilter`는 경로 패턴마다 308 리다이렉트(`redirect`)로 돌려보낼지, 요청을 감싸 슬래시 없는 경로로 보이게 할지(`wrapRequest`) 고른다.
- `ShallowEtagHeaderFilter`는 응답 내용의 해시가 `If-None-Match`와 같으면 304를 돌려주지만, 응답은 매번 끝까지 만들므로 대역폭만 아끼고 CPU는 아끼지 못한다.', '필터는 나머지 필터 체인과 서블릿 전체를 앞뒤로 감싸므로, 문서는 CORS와 끝 슬래시 처리를 이 층의 필터(`CorsFilter`, `UrlHandlerFilter`)로 제공한다.

### CORS: 어노테이션 대 필터
컨트롤러 애너테이션 방식은 핸들러 단위로 세밀하지만, 스프링 시큐리티가 앞에 있으면 그 설정에 닿기 전에 요청이 처리될 수 있다. 그래서 시큐리티를 쓸 때는 `CorsFilter`를 시큐리티 필터 체인 앞에 두는 쪽이 권장된다.

### 끝 슬래시: 프레임워크 매칭 대 명시적 필터
끝 슬래시를 매칭 단계에서 너그럽게 받아 주던 기능은 보안상 이유로 deprecated를 거쳐 7.0에서 제거됐다. 경로를 하나로 정리하는 일을 `UrlHandlerFilter`라는 명시적 필터로 옮긴 것이다. 경로 패턴별로 리다이렉트할지 요청을 감쌀지 필터 설정에 적으므로, 어떤 경로를 어떻게 바꾸는지가 설정에 드러난다.

### 위험
- 필터 순서를 확인하지 않고 시큐리티와 CORS 설정을 따로 더하면, 사전 요청이 인증에 막히는 문제가 생기기 쉽다.
- 끝 슬래시 매칭에 기대던 앱은 7.0에서 그 기능이 빠지므로, `UrlHandlerFilter`를 둬야 `/home`과 `/home/`을 같은 메서드가 받는다.
- `ShallowEtagHeaderFilter`를 비동기 요청에 쓰면서 `DispatcherType.ASYNC` 매핑을 빼면 마지막 비동기 디스패치까지 ETag 생성을 미루지 못한다.',
 'public class RequestTimeInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        req.setAttribute("start", System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res,
                                Object handler, Exception ex) {
        long ms = System.currentTimeMillis() - (long) req.getAttribute("start");
        log.info("{} {} {}ms", req.getMethod(), req.getRequestURI(), ms);
    }
}

@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new RequestTimeInterceptor()).addPathPatterns("/api/**");
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/filters.html'),

-- data/seed/concepts/web/jackson-json.md
('JSON 직렬화 (Jackson)', 'web', 'JUNIOR',
 '스프링 부트는 Jackson 라이브러리로 자바 객체와 JSON을 서로 변환한다. 요청 본문은 객체로(역직렬화), 반환값은 JSON으로(직렬화) 바뀐다.',
 'Jackson은 자바 객체와 JSON 글자 사이를 오가는 통역사예요. 스프링 부트가 이 통역사를 미리 준비해 두기 때문에 우리는 대부분 객체만 다루면 돼요.', '스프링 부트는 Jackson 3을 기본 라이브러리로 쓰고, 클래스패스에 Jackson이 있으면 `JsonMapper` 빈을 자동 구성한다. 직접 만든 `ValueSerializer`·`ValueDeserializer`는 `@JacksonComponent`로 등록한다.', '부트는 JSON 매퍼를 자동 구성해 설정을 속성과 빈 등록으로 줄였지만, Jackson 2에서 3으로 옮겨 가는 동안 두 버전이 함께 있으면 어느 매퍼를 쓸지 영역마다 직접 정해야 한다.',
 '## 핵심
- JSON 필드 이름은 보통 getter(record는 접근자) 이름을 따른다.
- Jackson 애너테이션(`@JsonProperty`, `@JsonIgnore` 등)으로 이름과 포함 여부를 조정한다.

## 주의
- 엔티티를 그대로 반환하면 원치 않는 필드(비밀번호 해시 등)까지 나갈 수 있으니 응답 DTO를 쓴다.
- 서로를 참조하는 객체는 무한 재귀로 직렬화가 실패할 수 있으니 DTO로 끊는 편이 좋다.',
 '외국인 친구와 이야기할 때 통역사가 있으면 나는 내 말로 말하고, 통역사가 알아서 바꿔 전해 주죠. 서버에서도 비슷한 일이 일어나요. 자바 코드는 객체로 생각하고, 브라우저와는 JSON이라는 글자 형식으로 대화해요. Jackson이 그 사이의 통역사예요.

스프링 부트는 Jackson을 기본 통역사로 골라 두고 기본 설정까지 해 둬요. 그래서 처음에는 Jackson 설정 코드를 따로 쓰지 않아도 되고, 날짜 모양처럼 특별히 바꾸고 싶은 것이 생길 때만 손대면 돼요.

## 용어
- 직렬화: 객체를 JSON 같은 글자로 바꾸는 일이에요.
- 역직렬화: 반대로 JSON 글자를 객체로 되돌리는 일이에요.
- 자동 구성: 라이브러리가 프로젝트에 들어 있으면 스프링 부트가 알아서 기본 설정을 해 주는 것이에요.
- 빈(Bean): 스프링이 만들어 관리하는 객체예요.

## 언제 보게 되나
AI가 쓴 코드에 `JsonMapper`를 주입받는 줄이 있거나, `@JacksonComponent`가 붙은 직렬화 클래스가 있을 때 만나요. 응답 JSON 모양이 예상과 다를 때도 Jackson 쪽을 살펴보게 돼요.', '## 핵심
- Jackson 3이 기본이며 `spring-boot-starter-json`에 들어 있다. 클래스패스에 있으면 `JsonMapper` 빈이 자동 구성되고, 설정 속성으로 동작을 조정할 수 있다.
- Jackson 3의 패키지는 `tools.jackson.*`이다 (예: `tools.jackson.databind.ValueSerializer`).
- 특정 타입의 JSON 모양을 직접 정하려면 `ValueSerializer`·`ValueDeserializer`를 구현한다.

## 등록 순서
1. 직렬화기 클래스(또는 직렬화기를 내부 클래스로 가진 클래스)에 `@JacksonComponent`를 붙인다.
2. `@JacksonComponent`는 `@Component`를 메타 애너테이션으로 가지므로 컴포넌트 스캔으로 빈이 된다.
3. 애플리케이션 컨텍스트의 모든 `@JacksonComponent` 빈이 Jackson에 자동 등록된다.

보통 Jackson 모듈을 만들어 등록하던 일을 빈 하나로 줄인 것이다. 그래서 컴포넌트 스캔 범위 밖에 두면 2단계에서 빠져 등록되지 않는다.

## 주의
- 수정할 수 없는 클래스에는 `@JacksonMixin` 클래스로 애너테이션을 덧붙인다. 부트가 애플리케이션 패키지를 스캔해 `JacksonMixinModule`로 등록한다.
- 객체 하나를 쓰는 직렬화기는 `ObjectValueSerializer`의 `serializeObject`를 쓰면 객체 시작·끝 쓰기를 직접 하지 않아도 된다. 역직렬화 쪽에는 `nullSafeValue`가 있다.
- 검색으로 찾은 예제가 `ObjectMapper` 같은 Jackson 2용 이름을 쓰면 버전부터 확인한다.', '부트의 JSON 지원은 "라이브러리를 클래스패스에 두면 매퍼 빈이 생기고, 조정은 속성과 빈으로 한다"는 자동 구성 원칙을 따른다. 매퍼를 직접 만들지 않으니 설정이 한곳에 모이지만, 기본값이 어디서 오는지는 코드에 드러나지 않는다.

### 다른 선택지
- Jackson 3: 기본이자 권장 라이브러리다.
- Jackson 2: `spring-boot-jackson2` 모듈이 `ObjectMapper` 빈과 `spring.jackson2.*` 속성, `Jackson2ObjectMapperBuilderCustomizer`를 준다. 이후 4.x 릴리스에서 제거될 예정이라 이전용으로만 쓴다.
- Gson, JSON-B(Eclipse Yasson 권장), Kotlin Serialization도 자동 구성된다.

### 커스터마이즈 방식 고르기
- 설정 속성: 전역 동작만 바꿀 때.
- `@JacksonComponent` 직렬화기: 특정 타입의 JSON 모양을 코드로 정할 때.
- `@JacksonMixin`: 고칠 수 없는 클래스에 애너테이션을 덧입힐 때.

### 위험
Jackson 2와 3이 함께 있으면 Jackson 2를 우선할지를 영역마다 따로 정한다. 스프링 MVC는 `spring.http.converters.preferred-json-mapper`, WebFlux는 `spring.http.codecs.preferred-json-mapper`이고 웹소켓 메시징·RSocket·GraphQL에도 각자 속성이 있다. 한쪽만 `jackson2`로 바꾸면 일부 경로만 다른 매퍼를 쓰게 되니 이전 기간에는 목록을 함께 점검한다.',
 'public record UserResponse(
        long id,
        String nickname,
        @JsonProperty("joinedAt") LocalDateTime createdAt) { }

// 응답: {"id":1,"nickname":"vibecoder","joinedAt":"2026-11-18T10:00:00"}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/features/json.html'),

-- data/seed/concepts/web/multipart-upload.md
('파일 업로드 (MultipartFile)', 'web', 'JUNIOR',
 '브라우저가 multipart/form-data로 보낸 파일은 스프링에서 MultipartFile로 받는다. 크기·형식 검증과 저장 경로 처리가 보안의 핵심이다.',
 '파일 업로드는 글자 칸과 첨부 파일을 한 봉투에 칸칸이 나눠 담아 보내는 것과 같아요. 스프링은 그 봉투를 열어 파일 칸을 `MultipartFile`이라는 모양으로 건네줘요.', '`MultipartResolver`가 켜져 있으면 `multipart/form-data` POST 요청이 파싱되어 일반 요청 파라미터처럼 쓰인다. 파일은 `@RequestParam("file") MultipartFile`로, JSON 부분은 `@RequestPart`로 받는다.', '멀티파트를 일반 요청 파라미터·데이터 바인딩 모델에 그대로 얹어 받는 방법을 통일했지만, 그만큼 파라미터 선언 방식에 따라 변환 경로와 검증 예외가 달라진다.',
 '## 핵심
- 컨트롤러 파라미터 `@RequestParam("file") MultipartFile file` 또는 `@RequestPart`로 받는다. 파일과 JSON을 함께 받을 때는 `@RequestPart`를 쓴다.
- 크기 제한: `spring.servlet.multipart.max-file-size`, `max-request-size`. 넘으면 `MaxUploadSizeExceededException`이 난다.
- `file.getOriginalFilename()`, `getContentType()`, `getSize()`, `transferTo(경로)`.

## 주의 (보안)
- **원래 파일 이름을 그대로 저장 경로에 쓰지 않는다.** `../../`가 들어 있으면 의도하지 않은 위치에 써진다(경로 조작). 저장 이름은 UUID로 만든다.
- 파일 이름은 클라이언트가 보낸 값이라 그대로 믿지 않고, `Content-Type`도 마찬가지로 본다. 허용 목록(jpg·png·webp)과 파일 앞부분의 매직 바이트를 함께 확인하기를 권한다.
- ZIP을 풀 때는 엔트리 경로가 대상 폴더 밖으로 나가는지 검사하는 편이 안전하다(Zip Slip).
- 업로드 폴더는 실행 권한이 없는 곳에 두고, 웹 루트에 바로 노출하지 않기를 권한다.',
 '이사할 때 상자 하나에 칸막이를 넣고 "옷", "책", "서류"라고 이름표를 붙여 담는다고 생각해 보세요. 받는 사람은 이름표를 보고 칸마다 꺼내면 돼요. 파일 업로드 요청도 이렇게 생겼어요. 이름 같은 글자 칸과 이미지 같은 파일 칸이 이름표(파라미터 이름)를 달고 한 요청에 담겨 와요.

스프링은 이 상자를 대신 열어서, 글자 칸은 평범한 값으로, 파일 칸은 `MultipartFile`로 건네줘요. 우리는 이름표만 맞춰 받으면 돼요.

## 용어
- multipart/form-data: 여러 칸(파트)을 한 요청에 담는 형식이에요. 파일을 보낼 때 써요.
- 파트(part): 그 요청 안의 칸 하나예요. 글자일 수도, 파일일 수도, JSON일 수도 있어요.
- MultipartFile: 스프링이 파일 칸을 건네줄 때 쓰는 모양이에요. 비었는지 확인하고 내용을 꺼낼 수 있어요.

## 언제 보게 되나
프로필 사진이나 첨부 파일 기능을 만들 때 만나요. AI가 쓴 업로드 코드는 파일을 받는 부분은 잘 쓰지만, 크기 제한이나 저장할 이름 정하기를 빠뜨리는 경우가 있으니 그 부분을 꼭 같이 보세요.', '## 핵심
- `@RequestParam("name") String name`과 `@RequestParam("file") MultipartFile file`을 나란히 받을 수 있다. `file.isEmpty()`로 비었는지 보고 `getBytes()`로 내용을 꺼낸다.
- 같은 이름으로 여러 파일이 오면 `List<MultipartFile>`로 선언한다. 이름 없이 `Map<String, MultipartFile>`·`MultiValueMap`으로 선언하면 파라미터 이름별로 채워진다.
- 폼 객체에 `MultipartFile` 필드를 두고 데이터 바인딩으로 받을 수도 있다.

## 순서
1. `MultipartResolver`가 `multipart/form-data` 요청 본문을 파싱한다.
2. 파트들이 일반 요청 파라미터처럼 노출된다.
3. 컨트롤러 파라미터 선언에 따라 `MultipartFile`·문자열·폼 객체로 넘어온다. `@RequestPart`는 `HttpMessageConverter`로 변환해 넘긴다.

파싱이 먼저 끝나야 각 파트를 파라미터 이름으로 찾을 수 있어서 이 순서다.

## 주의
- JSON 파트를 `@RequestParam`으로 받으면 그냥 문자열이다. 객체로 받으려면 `@RequestPart("meta-data") MetaData`처럼 쓴다 (`@RequestBody`와 비슷하게 역직렬화된다).
- `@RequestPart`에 `@Valid`를 붙이면 Bean Validation이 돌고, 실패하면 기본적으로 `MethodArgumentNotValidException`이 나서 400이 된다. `Errors`·`BindingResult` 파라미터를 함께 두면 컨트롤러 안에서 처리할 수 있다.', '스프링 MVC는 멀티파트를 별도 API로 만들지 않고 일반 요청 파라미터와 데이터 바인딩 모델에 얹었다. 덕분에 폼 필드와 파일을 같은 방식으로 받지만, 선언을 어떻게 하느냐에 따라 변환 경로가 달라진다.

### 다른 선택지
- `@RequestParam` + `MultipartFile`: 브라우저 폼 업로드에 가장 단순하다.
- `@RequestPart`: 브라우저가 아닌 클라이언트가 `multipart/mixed`로 JSON과 파일을 함께 보내는 REST 시나리오에 맞는다. JSON 파트가 메시지 컨버터를 거쳐 객체가 된다.
- 폼 객체 바인딩: 필드가 많을 때 파라미터 목록을 줄인다.
- `jakarta.servlet.http.Part`: 서블릿 멀티파트 파싱을 쓸 때 스프링 타입 대신 서블릿 표준 타입으로 받는다.

### 위험
- 검증 예외의 종류가 파라미터 구성에 따라 바뀐다. `@Valid @RequestPart`만 있으면 `MethodArgumentNotValidException`이지만, 다른 파라미터에 `@Constraint` 애너테이션이 있어 메서드 검증이 적용되면 `HandlerMethodValidationException`이 난다. 전역 예외 처리기에서 둘 다 400 응답으로 바꾸는지 확인한다.
- 파일 이름·크기·형식은 클라이언트가 정하는 값이다. 저장 이름은 서버가 새로 만들고, 크기 제한은 설정으로 두는 편이 안전하다.',
 '@PostMapping(value = "/api/challenges/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public ImageResponse upload(@PathVariable long id, @RequestParam("file") MultipartFile file)
        throws IOException {
    if (file.isEmpty() || file.getSize() > 2 * 1024 * 1024) {
        throw new BusinessException(ErrorCode.INVALID_FILE);
    }
    String ext = imageValidator.verifiedExtension(file);   // 확장자 + MIME + 매직 바이트
    String savedName = UUID.randomUUID() + "." + ext;      // 원래 이름은 쓰지 않는다
    Path target = uploadDir.resolve(savedName).normalize();
    if (!target.startsWith(uploadDir)) {
        throw new BusinessException(ErrorCode.INVALID_FILE);
    }
    file.transferTo(target);
    return new ImageResponse("/uploads/" + savedName);
}

# application.yml
spring:
  servlet:
    multipart:
      max-file-size: 2MB
      max-request-size: 3MB',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/multipart-forms.html'),

-- data/seed/concepts/web/request-binding.md
('요청 파라미터 바인딩 (@PathVariable·@RequestParam·@RequestBody)', 'web', 'BEGINNER',
 '컨트롤러 메서드 파라미터에 어노테이션을 붙여 URL 경로, 쿼리 문자열, 요청 본문(JSON)의 값을 자바 객체로 받는다.',
 '요청 바인딩은 주문서의 여러 칸(주소, 옵션, 요청 사항)에서 필요한 값을 꺼내 메서드 매개변수 자리에 하나씩 넣어 주는 일이에요. 우리는 어느 칸에서 꺼낼지만 표시하면 돼요.', '컨트롤러 메서드 파라미터에 `@PathVariable`(URI 변수), `@RequestParam`(요청 파라미터), `@RequestBody`(본문)를 붙이면 스프링이 값을 꺼내 선언한 타입으로 변환해 넣어 준다.', '파라미터 선언만으로 요청의 어느 부분을 어떻게 변환할지 정하게 해 서블릿 API 의존을 줄였지만, 애너테이션을 생략했을 때의 기본 규칙이 의도와 다르게 작동할 수 있다.',
 '## 핵심
- `@PathVariable`: `/users/{id}`의 `id`처럼 경로의 일부.
- `@RequestParam`: `?page=2&keyword=spring` 같은 쿼리 문자열. `required = false`, `defaultValue`로 선택값을 지정한다.
- `@RequestBody`: 요청 본문 JSON을 객체(주로 record DTO)로 변환한다.

## 주의
- 식별자는 경로, 검색·필터·정렬 조건은 쿼리, 생성·수정 데이터는 본문에 두는 것이 일반적이다.
- 본문 JSON 형식이 틀리면 400 응답이 난다. 전역 예외 처리에서 일관된 에러 형식으로 바꿔 준다.',
 '식당 주문서를 떠올려 보세요. 테이블 번호, 메뉴, 요청 사항이 서로 다른 칸에 적혀 있고, 주방은 칸을 보고 필요한 값을 꺼내 쓰죠. 서버에 오는 요청도 여러 칸으로 되어 있어요. 주소(URL) 안의 값, 주소 뒤 `?` 다음에 붙는 값, 요청 본문에 담긴 JSON이 따로따로 와요.

스프링에서는 컨트롤러 메서드의 매개변수 앞에 "이 값은 어느 칸에서 꺼내라"는 표시를 붙여요. 그러면 스프링이 값을 꺼내 숫자나 객체처럼 원하는 모양으로 바꿔 넣어 줘요. 직접 문자열을 잘라 내고 숫자로 바꾸는 코드를 쓰지 않아도 돼요.

## 용어
- 바인딩: 요청에 담긴 값을 메서드 매개변수에 연결해 넣는 일이에요.
- `@PathVariable`: 주소 안의 `{id}` 같은 자리에서 값을 꺼내요.
- `@RequestParam`: `?page=2` 같은 요청 파라미터에서 값을 꺼내요.
- `@RequestBody`: 요청 본문(보통 JSON)을 객체로 바꿔요.

## 언제 보게 되나
AI가 만든 컨트롤러의 메서드 선언부를 보면 매개변수 앞에 이 애너테이션들이 붙어 있어요. 그 한 줄만 읽어도 이 API가 어떤 입력을 어디서 받는지 알 수 있어요.', '## 핵심
- `@PathVariable`은 URI 템플릿 변수, `@RequestParam`은 서블릿 요청 파라미터(멀티파트 파일 포함), `@RequestHeader`는 헤더, `@CookieValue`는 쿠키 값을 꺼낸다. 값은 선언한 타입으로 변환된다.
- `@RequestBody`는 본문을 `HttpMessageConverter`로 선언한 타입으로 변환한다. 헤더까지 함께 필요하면 `HttpEntity<B>`로 받는다.
- `required` 속성이 있는 애너테이션과 `java.util.Optional`을 함께 쓰면 `required=false`와 같다.

## 순서 (애너테이션이 없을 때)
1. 지원 목록에 있는 타입(`HttpServletRequest`, `Principal`, `Locale` 등)이면 그것으로 해석한다.
2. 아니고 단순 타입(`BeanUtils#isSimpleProperty` 기준)이면 `@RequestParam`으로 해석한다.
3. 그 밖의 타입은 `@ModelAttribute`로 해석되어 데이터 바인딩과 검증이 적용된다.

그래서 DTO 파라미터에서 `@RequestBody`를 빠뜨리면 JSON 본문을 읽지 않고 `@ModelAttribute`로 바인딩된다. AI 코드에서 "값이 다 null로 들어온다"는 문제의 흔한 원인이다.

## 주의
- 검증 오류를 직접 받으려면 `Errors`나 `BindingResult`를 검증 대상 파라미터 바로 뒤에 선언해야 한다.
- `HttpSession` 파라미터는 세션이 반드시 있게 만든다. 세션 접근은 스레드 안전하지 않다.
- 리액티브 타입은 메서드 인자로 지원되지 않는다.', '스프링 MVC는 컨트롤러를 서블릿 API에서 떼어 내고, 파라미터 선언이 곧 요청 해석 규칙이 되게 했다. 시그니처만 봐도 입력이 드러나고 테스트가 쉬워지는 대신, 해석 규칙이 애너테이션·타입·기본 규칙에 나뉘어 있어 생략이 많을수록 동작을 추론하기 어렵다.

### 다른 선택지
- 저수준 접근: `HttpServletRequest`, `InputStream`·`Reader`(원본 본문), `WebRequest`(서블릿 API를 직접 쓰지 않는 일반 접근). 변환 규칙을 직접 다뤄야 할 때만 쓴다.
- `@RequestBody`와 `HttpEntity<B>`: 본문만 필요하면 전자, 헤더도 함께 보려면 후자.
- `@ModelAttribute`: 폼·쿼리 파라미터 여러 개를 객체 하나로 묶는다.

### 위험
- `HttpSession`을 받으면 세션이 강제로 생긴다. 같은 세션에 동시 요청이 허용된다면 `RequestMappingHandlerAdapter`의 `synchronizeOnSession`을 켜는 것을 검토한다.
- `Principal` 파라미터는 `@AuthenticationPrincipal`이 붙으면 스프링 시큐리티 리졸버가 `Authentication#getPrincipal`로 풀고, 없으면 `HttpServletRequest#getUserPrincipal`로 `Authentication` 자체가 들어온다. 같은 자리처럼 보여도 들어오는 객체가 다르다.
- 공개 API는 애너테이션 생략 규칙에 기대지 말고 명시하는 편이 안전하다.',
 '@GetMapping("/api/concepts")
public PageResponse<ConceptResponse> search(
        @RequestParam(required = false) String keyword,
        @RequestParam(defaultValue = "1") int page) { ... }

@PatchMapping("/api/posts/{id}")
public PostResponse update(@PathVariable long id, @RequestBody PostUpdateRequest req) { ... }',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/arguments.html'),

-- data/seed/concepts/web/response-entity.md
('ResponseEntity와 HTTP 상태 코드', 'web', 'BEGINNER',
 '`ResponseEntity`는 `HttpEntity`(헤더·본문)에 HTTP 상태 코드를 더한 클래스로, `@Controller` 메서드의 반환값으로 쓰면 상태·헤더·본문을 직접 정할 수 있다. `RestTemplate`의 `getForEntity()`도 이 타입을 돌려준다.',
 'ResponseEntity는 답장 택배를 통째로 꾸미는 도구예요. 상자 안 물건(본문)뿐 아니라 상자 겉의 송장과 스티커(상태 코드, 헤더)까지 직접 정해서 보낼 수 있어요.', '`ResponseEntity.created(location).header(...).body(...)`처럼 정적 빌더로 상태·헤더·본문을 정해 `@Controller` 메서드에서 반환한다. 생성자 `new ResponseEntity<>(body, headers, HttpStatus.CREATED)`로도 같은 응답을 만든다.', '상태마다 정적 빌더를 두고 본문을 받는 `BodyBuilder`와 헤더만 받는 `HeadersBuilder`를 나눠 응답 모양을 타입에 드러냈지만, 같은 응답을 생성자·빌더·`ok(body)`로 각각 만들 수 있어 프로젝트 안에서 방식을 정해 두는 편이 좋다.',
 '## 핵심
- 정적 빌더로 상태를 고른다: `ok()`(OK), `created(URI)`(CREATED와 `Location` 헤더), `accepted()`(ACCEPTED), `noContent()`(NO_CONTENT), `badRequest()`, `notFound()`, `internalServerError()`.
- 그 밖의 상태는 `status(int)`나 `status(HttpStatusCode)`로 정한다.
- 빌더에 `header(이름, 값)`으로 헤더를 더하고 `body(...)`로 본문을 넣는다.
- `ok(body)`는 본문과 OK 상태를 한 번에 만드는 줄임이다.

## 주의
- `noContent()`·`notFound()`는 본문을 넣는 `BodyBuilder`가 아니라 헤더만 더하는 `HeadersBuilder`를 돌려준다.
- 실패인데 OK에 `{"success": false}`를 담아 보내기보다 `badRequest()`·`notFound()` 같은 상태로 알리는 편이 클라이언트가 알아채기 쉽다.',
 '택배를 보낼 때 상자 안 물건만 중요한 게 아니죠. 겉에 송장과 "파손 주의" 스티커가 붙어 있어야 받는 쪽이 어떻게 다룰지 알아요. 서버 응답도 같아요. 데이터(본문) 말고도 상태 코드와 헤더라는 겉 정보가 함께 가요.

`ResponseEntity`를 돌려주면 이 겉 정보까지 직접 정할 수 있어요. 예를 들어 `ResponseEntity.created(주소)`는 "새로 만들었어요"(CREATED) 상태와 새 자원의 주소를 담은 `Location` 헤더를 함께 붙여 줘요. 보낼 내용이 없을 때는 `ResponseEntity.noContent()`로 NO_CONTENT 상태를 보내요.

## 용어
- 상태 코드: 요청이 어떻게 처리됐는지 알려 주는 값이에요. OK, CREATED, NOT_FOUND 같은 이름이 있어요.
- 헤더: 응답에 붙는 이름-값 메모예요. `header("MyResponseHeader", "MyValue")`처럼 붙여요.
- 본문(body): 실제로 전달하는 데이터예요.
- `ResponseEntity<T>`: 여기서 `T`는 본문의 타입이에요.

## 언제 보게 되나
AI가 만든 컨트롤러에서 반환 타입이 `ResponseEntity<...>`인 메서드를 보면, `return` 줄의 `ok`·`created`·`noContent` 같은 이름부터 읽어 보세요. 그 이름이 곧 응답 상태예요.', '## 핵심
- `ResponseEntity<T>`는 `HttpEntity<T>`를 확장해 `HttpStatusCode` 상태를 더한 클래스다. 본문·헤더는 상속한 `getBody()`·`getHeaders()`로, 상태는 `getStatusCode()`로 읽는다.
- 정적 메서드는 상태를 정한 빌더를 돌려준다. `ok()`·`created(URI)`·`accepted()`·`badRequest()`·`status(...)`는 `BodyBuilder`이고, `noContent()`·`notFound()`는 `HeadersBuilder`다.
- `ok(body)`·`of(Optional)`·`ofNullable(body)`는 빌더 없이 바로 `ResponseEntity`를 만드는 줄임이다.

## 순서
1. 정적 메서드로 상태를 정한다 (`ResponseEntity.created(location)`).
2. `header("MyResponseHeader", "MyValue")`처럼 헤더를 더한다.
3. `BodyBuilder`라면 `body(...)`로 본문을 넣어 응답을 완성한다.

상태를 정하는 첫 호출이 어떤 빌더를 돌려줄지 정하므로, 본문을 넣을 수 있는지가 그 자리에서 갈린다.

## 주의
- `of(Optional)`·`ofNullable(body)`는 값이 비었거나 null이면 빈 본문과 NOT FOUND 상태로 응답한다.
- 7.0부터 `unprocessableEntity()`는 deprecated이고, 대신 `unprocessableContent()`를 쓴다.', '`ResponseEntity`는 `HttpEntity`에 상태 코드만 더한 얇은 확장이라, 서버의 `@Controller` 반환값과 `RestTemplate`의 `getForEntity()`·`exchange()` 결과가 같은 타입을 쓴다. 정적 빌더는 상태마다 이름을 붙여 응답 의도를 코드에 드러내고, 본문을 받는 빌더와 헤더만 받는 빌더를 타입으로 나눴다.

### 다른 선택지와 고르는 기준
- 생성자 `new ResponseEntity<>(body, headers, status)`: `HttpHeaders` 객체를 따로 만들어 둘 때 쓴다.
- 정적 빌더 `created(location).header(...).body(...)`: 상태·헤더·본문을 한 줄로 이어 쓸 때 쓴다.
- `ok(body)`·`ofNullable(body)`: 상태가 OK(값이 없으면 NOT FOUND)로 정해진 조회에 맞다.
- `ProblemDetail`: 더할 헤더가 없으면 `ResponseEntity`로 감쌀 필요 없이 컨트롤러에서 바로 반환할 수 있다. 헤더가 필요하면 `ResponseEntity.of(problemDetail)`로 그 상태를 따르는 빌더를 얻는다.

### 위험
- `MultiValueMap` 헤더를 받는 생성자는 7.0에서 deprecated되어 앞으로 제거될 예정이다. 이전 예제를 따라 쓴 코드는 `HttpHeaders`를 받는 생성자로 바꿔 둔다.
- 객체 반환·`ResponseEntity`·`ProblemDetail`이 섞이면 응답 규칙을 읽기 어렵다. 성공과 오류 응답 방식을 하나씩 정해 두는 편이 좋다.',
 '@PostMapping("/api/posts")
public ResponseEntity<PostResponse> create(@RequestBody PostRequest req) {
    PostResponse created = postService.create(req);
    return ResponseEntity
            .created(URI.create("/api/posts/" + created.id()))
            .body(created);
}

@DeleteMapping("/api/posts/{id}")
public ResponseEntity<Void> delete(@PathVariable long id) {
    postService.delete(id);
    return ResponseEntity.noContent().build();
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/http/ResponseEntity.html'),

-- data/seed/concepts/web/rest-controller-advice.md
('전역 예외 처리 (@RestControllerAdvice)', 'web', 'JUNIOR',
 '`@ControllerAdvice`(REST API에서는 흔히 `@RestControllerAdvice`) 클래스에 `@ExceptionHandler` 메서드를 두면, 컨트롤러 메서드에서 나온 예외를 컨트롤러 밖 한곳에서 받아 오류 응답으로 바꿀 수 있다.',
 '전역 예외 처리는 건물 곳곳에서 생긴 문제를 한 고객센터 창구로 모아 같은 안내문으로 답해 주는 것과 같아요. 컨트롤러마다 따로 사과문을 쓰지 않아도 돼요.', '`@ControllerAdvice` 클래스의 `@ExceptionHandler` 메서드는 메서드 인자로 선언한 예외 타입에 맞는 컨트롤러 예외를 받아, `ResponseEntity`나 RFC 9457 형식의 `ProblemDetail`을 반환해 오류 응답을 만든다.', '`@ExceptionHandler`는 `DispatcherServlet`의 `HandlerExceptionResolver` 구조 위에서 동작해 예외 처리를 컨트롤러 밖에 모은다. 대신 루트·원인 예외 매칭의 차이가 예상과 다를 수 있고, advice가 여럿이면 우선순위가 매칭 깊이보다 앞선다.',
 '## 핵심
- `@ExceptionHandler` 메서드는 처리할 예외 타입을 메서드 인자로 선언해 고른다.
- 바로 던져진 최상위 예외뿐 아니라 감싼 예외 안에 든 원인(cause) 예외도 매칭된다.
- 더 구체적인 예외 타입의 핸들러가 우선한다.
- 반환값으로 `ResponseEntity`, `@ResponseBody` 객체, RFC 9457 형식의 `ProblemDetail`·`ErrorResponse`를 쓸 수 있다.

## 주의
- `handle(Exception ex)`처럼 넓은 인자로 받으면 감싼 예외 상황에서 감싼 예외가 들어오므로, 실제 예외는 `ex.getCause()`로 꺼내야 한다.
- advice가 여러 개면 우선순위가 높은 advice의 원인 매칭이 낮은 advice의 최상위 매칭보다 먼저 선택된다.
- 팀 안에서는 모든 API가 같은 오류 응답 형식을 쓰도록 맞춰 두는 편이 프론트엔드가 해석하기 쉽다.',
 '큰 쇼핑몰에서 어느 매장에서 문제가 생기든 손님은 1층 고객센터로 안내받죠. 고객센터는 문제 종류를 보고 정해진 안내문으로 답해요. 전역 예외 처리도 같아요. 컨트롤러 여러 곳에서 오류(예외)가 나도, 한 클래스가 그것을 모아 받아 같은 모양의 오류 응답으로 바꿔 보내요.

어떤 예외를 맡을지는 처리 메서드의 인자에 예외 종류를 적어서 정해요.

## 용어
- 예외(exception): 파일을 못 읽을 때 나는 `IOException`처럼, 컨트롤러 메서드가 일을 끝내지 못하고 던지는 오류 객체예요.
- `@ExceptionHandler`: 컨트롤러 메서드에서 나온 예외를 처리하는 메서드에 붙이는 애너테이션이에요.
- `@ControllerAdvice`: `@ExceptionHandler` 메서드를 컨트롤러가 아닌 별도 클래스에 모아 둘 때 붙여요 (REST API에서는 `@RestControllerAdvice`로 자주 보여요).
- `ResponseEntity`: 헤더와 본문까지 담은 응답 전체를 나타내는 객체예요. 예외 처리 메서드가 이걸 돌려주면 그대로 응답이 돼요.

## 언제 보게 되나
AI가 만든 백엔드 프로젝트에서 `GlobalExceptionHandler` 같은 클래스가 보이면, 화면의 오류 메시지가 어디서 만들어지는지 찾을 때 이 클래스부터 열어 보는 편이 빨라요.', '## 핵심
- `@Controller`나 `@ControllerAdvice` 클래스에 `@ExceptionHandler` 메서드를 두면 컨트롤러 메서드의 예외를 처리한다. 컨트롤러 안에 두면 그 컨트롤러만, advice에 두면 여러 컨트롤러에 적용된다.
- 처리할 예외 타입은 메서드 인자로 선언하는 것이 좋다. 애너테이션에 `@ExceptionHandler({A.class, B.class})`처럼 좁혀 적을 수도 있다.
- 반환값은 `ResponseEntity<B>`, `@ResponseBody` 객체, RFC 9457 형식의 `ErrorResponse`·`ProblemDetail` 등을 쓸 수 있다.

## 순서
1. 컨트롤러 메서드에서 예외가 전파된다.
2. `DispatcherServlet`의 `HandlerExceptionResolver` 구조가 맞는 `@ExceptionHandler`를 찾는다. 바로 던져진 최상위 예외뿐 아니라 감싼 예외 안의 원인(cause)도 어느 깊이든 매칭된다.
3. 여러 메서드가 맞으면 원인 매칭보다 최상위(root) 매칭이 우선하고, `ExceptionDepthComparator`가 던져진 타입에서 가까운 순으로 정렬한다.
4. 고른 메서드의 반환값이 응답이 된다.

## 주의
- `handle(Exception ex)`처럼 넓은 인자로 여러 타입을 받으면, 감싼 예외 상황에서는 감싼 예외가 들어온다. 실제 예외는 `ex.getCause()`로 찾아야 한다.
- 오류 응답의 `Model` 인자는 항상 비어 있다.', '예외 처리를 컨트롤러 밖 `HandlerExceptionResolver` 단계로 모은 덕에 컨트롤러는 정상 흐름만 남는다. 대가는 루트 예외와 원인 예외 매칭의 차이가 예상과 다르게 동작할 수 있다는 점이다.

### 설계 포인트
- 인자 시그니처는 가능한 한 구체적으로 둔다. 여러 타입을 한 메서드로 받기보다 타입마다 `@ExceptionHandler`를 나누면 루트·원인 불일치가 줄어든다.
- 같은 예외라도 `produces`로 미디어 타입을 나눌 수 있다. API 클라이언트에는 JSON 오류, 브라우저에는 HTML 오류 화면을 주는 식이며 중복으로 거부되지 않는다.
- 핸들러가 예외를 원래 모양 그대로 다시 던지면 처음부터 매칭되지 않은 것처럼 나머지 해석 체인으로 넘어간다. 최상위 매칭만 다루고 싶거나 정적으로 정할 수 없는 상황에 따라 처리 여부를 가를 때 쓸모 있다.

### 위험
- 루트가 원인보다 우선한다는 규칙은 한 클래스 안에서만 적용된다. advice가 여러 개면 우선순위가 높은 advice의 원인 매칭이 낮은 advice의 루트 매칭보다 먼저 선택된다. 그래서 주요 루트 예외 매핑은 order로 우선순위를 정한 `@ControllerAdvice`에 선언하라고 권한다.
- `HttpSession` 인자는 세션을 강제로 만들고 세션 접근은 스레드 안전하지 않다. 예외 처리에서 세션을 꼭 써야 하는지 먼저 따진다.',
 '@RestControllerAdvice
public class GlobalExceptionHandler {

    // 자체 형식: {"code":"USER_404","message":"회원을 찾을 수 없습니다"}
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handle(BusinessException e) {
        ErrorCode code = e.getErrorCode();
        return ResponseEntity.status(code.status())
                .body(new ErrorResponse(code.name(), code.message()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnknown(Exception e) {
        log.error("처리되지 않은 예외", e);
        return ResponseEntity.internalServerError()
                .body(new ErrorResponse("SERVER_500", "서버 오류가 발생했습니다"));
    }
}

// ProblemDetail 방식 (RFC 9457)
@ExceptionHandler(BusinessException.class)
public ProblemDetail handle(BusinessException e) {
    ProblemDetail pd = ProblemDetail.forStatusAndDetail(e.getErrorCode().status(), e.getMessage());
    pd.setTitle("요청을 처리할 수 없습니다");
    pd.setProperty("code", e.getErrorCode().name());
    return pd;
}
// {"type":"about:blank","title":"요청을 처리할 수 없습니다","status":404,"detail":"...","code":"USER_404"}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-exceptionhandler.html'),

-- data/seed/concepts/web/rest-controller.md
('@RestController와 요청 매핑', 'web', 'BEGINNER',
 '@RestController는 메서드 반환값을 JSON 같은 응답 본문으로 바로 쓰는 컨트롤러다. @GetMapping·@PostMapping 등으로 URL과 HTTP 메서드를 메서드에 연결한다.',
 '요청 매핑은 회사 안내 데스크가 "이 주소로 온 이 종류의 요청은 저 담당자에게" 하고 연결해 주는 것과 같아요. `@GetMapping` 같은 표시가 그 안내표예요.', '`@RequestMapping`은 URL·HTTP 메서드·요청 파라미터·헤더·미디어 타입으로 요청을 컨트롤러 메서드에 연결한다. 클래스에는 공통 경로를, 메서드에는 `@GetMapping`·`@PostMapping` 같은 메서드별 단축 애너테이션을 둔다.', '애너테이션 선언으로 매핑 규칙을 코드 옆에 두어 읽기 쉽게 했지만, 매핑 조건이 여러 속성에 흩어지므로 HTTP 메서드를 생략하거나 같은 요소에 매핑을 겹쳐 두면 의도와 다른 요청까지 받게 된다.',
 '## 핵심
- `@RestController` = `@Controller` + `@ResponseBody`.
- 클래스의 `@RequestMapping("/api/posts")`가 공통 경로, 메서드의 `@GetMapping("/{id}")`가 세부 경로다.
- 반환한 객체는 Jackson이 JSON으로 바꾼다.

## 주의
같은 URL과 메서드 조합이 두 군데 매핑되면 애플리케이션이 시작되지 않는다.',
 '큰 건물 1층 안내 데스크를 떠올려 보세요. 방문객이 "3층 회계팀에 서류 내러 왔어요"라고 하면, 안내원이 목적지와 용건을 보고 담당자에게 보내 주죠. 스프링 MVC의 요청 매핑도 같아요. 요청이 어느 주소(URL)로, 어떤 방식(조회, 등록 같은 HTTP 메서드)으로 왔는지 보고 그 일을 맡은 메서드를 찾아 연결해요.

클래스 위에 공통 주소를 적고, 메서드 위에는 `@GetMapping`, `@PostMapping`처럼 방식과 세부 주소를 적어요. 주소 안의 `{id}` 같은 자리는 값을 꺼내 쓰는 빈칸이에요.

## 용어
- 컨트롤러: 요청을 받아 처리하는 클래스예요.
- 매핑: 요청과 처리할 메서드를 짝지어 두는 일이에요.
- HTTP 메서드: 요청의 종류예요. 조회는 GET, 등록은 POST처럼 나뉘어요.
- 엔드포인트: 주소와 메서드가 짝지어진 API 하나예요.

## 언제 보게 되나
AI가 만든 백엔드 코드에서 `...Controller` 클래스를 열면 맨 위에 이 표시들이 모여 있어요. 화면이 부르는 API가 어느 메서드로 가는지 찾을 때 이 줄들을 먼저 봐요.', '## 핵심
- 클래스 레벨 `@RequestMapping("/persons")`는 공통 매핑, 메서드 레벨 `@GetMapping("/{id}")`는 구체적인 엔드포인트로 좁힌다.
- `@GetMapping`·`@PostMapping`·`@PutMapping`·`@DeleteMapping`·`@PatchMapping`은 `@RequestMapping`을 메타 애너테이션으로 가진 조합 애너테이션이다. 그냥 `@RequestMapping`은 기본으로 모든 HTTP 메서드에 매칭되므로 메서드별 단축형을 쓰는 편이 낫다.
- 매핑을 더 좁히는 속성: `consumes`(요청 Content-Type), `produces`(Accept와 맞출 응답 타입), `params`, `headers`.

## 순서
1. 요청 URL 경로를 미리 파싱된 `PathPattern`과 비교한다.
2. 여러 패턴이 맞으면 가장 잘 맞는 하나를 고른다.
3. 고른 메서드의 `@PathVariable` 등이 채워져 실행된다.

패턴을 미리 파싱해 두기 때문에 인코딩·경로 파라미터를 다루기 쉽고 매칭도 빠르다.

## 주의
- 같은 요소에 `@RequestMapping` 계열을 두 개 붙이면 경고만 남고 첫 번째 매핑만 쓰인다. `@GetMapping`과 `@PostMapping`을 한 메서드에 같이 붙이는 AI 코드는 의도대로 동작하지 않는다.
- `{name:정규식}` 문법으로 URI 변수에 정규식을 걸 수 있다.
- `@GetMapping`은 HEAD 요청도 자동으로 지원하므로 따로 매핑하지 않아도 된다.', '애너테이션 매핑은 규칙을 핸들러 옆에 두어 찾기 쉽게 한 대신, 조건이 경로·메서드·헤더·미디어 타입·버전에 흩어진다. 그래서 무엇을 생략했는지가 곧 무엇을 받을지가 된다.

### 다른 선택지
- `RequestMappingHandlerMapping.registerMapping`으로 코드에서 매핑을 등록할 수 있다. 런타임에 엔드포인트를 정해야 할 때 쓴다.
- `@HttpExchange` 인터페이스를 서버 컨트롤러가 구현하는 방식도 지원한다. 클라이언트와 계약을 공유해 편하지만 결합도가 높아지므로 공개 API보다는 내부 API에 맞는다. `@RequestMapping`이 여러 요청을 패턴으로 받는 데 비해 `@HttpExchange`는 엔드포인트 하나를 구체적으로 선언한다.
- API 버전: MVC 설정에서 버전 해석 방법을 정하면 `version` 속성으로 매핑한다. 버전 없는 메서드는 어떤 버전에도 맞지만 우선순위가 가장 낮다.

### 위험
- HTTP 메서드를 선언하지 않은 `@RequestMapping`은 OPTIONS 응답의 Allow 헤더에 GET·HEAD·POST·PUT·PATCH·DELETE·OPTIONS를 모두 내건다. 지원하는 메서드는 항상 명시한다.
- `@ResponseBody`·`ResponseEntity` 메서드는 URL 경로 확장자로 다른 콘텐츠 타입을 요청받을 수 있어 RFD 공격 위험이 있다. 스프링은 특정 조건에서 `Content-Disposition` 헤더를 붙여 막지만, 브라우저에 URL을 직접 입력할 때 부작용이 생길 수 있다.',
 '@RestController
@RequestMapping("/api/posts")
public class PostController {

    @GetMapping
    public List<PostResponse> list() { return postService.findAll(); }

    @PostMapping
    public PostResponse create(@RequestBody PostRequest req) { return postService.create(req); }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable long id) { postService.delete(id); }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html'),

-- data/seed/concepts/web/rest-http-methods.md
('REST API와 HTTP 메서드', 'web', 'BEGINNER',
 'REST API는 자원을 URL로 표현하고, 그 자원에 대한 행동을 HTTP 메서드(GET·POST·PUT·PATCH·DELETE)로 나타내는 설계 방식이다.',
 'HTTP 메서드는 도서관 창구에서 "빌려 주세요", "반납할게요", "새 책 등록해 주세요"처럼 요청의 종류를 말하는 동사예요. 주소(URL)는 어떤 책인지, 메서드는 무엇을 할지를 나타내요.', 'RFC 9110은 GET(현재 표현 조회), POST(대상 자원이 처리할 정보 전달), PUT(대상 자원의 상태 생성·교체), DELETE 같은 표준 메서드의 의미를 정하고, PUT·DELETE와 안전한 메서드를 멱등으로 규정한다.', 'HTTP는 메서드 의미를 자원과 무관하게 통일해 중간 장치와 도구가 요청을 이해하고 재사용하게 했다. 대신 그 의미를 지키는 책임은 자원을 만드는 서버 쪽에 있다.',
 '## 핵심
- URL은 명사(자원), 행동은 메서드로 표현한다. `POST /api/posts`(생성), `GET /api/posts/3`(조회), `DELETE /api/posts/3`(삭제).
- GET은 데이터를 바꾸지 않아야 한다.
- PUT은 전체 교체, PATCH는 일부 수정에 쓴다.
- 같은 요청을 여러 번 보내도 결과가 같은 성질(멱등성): GET·PUT·DELETE는 멱등, POST는 아니다.

## 주의
`GET /api/deletePost?id=3`처럼 동사를 URL에 넣는 설계는 캐시·크롤러가 데이터를 지우는 사고로 이어질 수 있다.',
 '도서관 창구를 떠올려 보세요. 같은 책(자원)을 두고도 "보여 주세요", "이 내용으로 바꿔 주세요", "없애 주세요"처럼 하고 싶은 일이 다르죠. 웹에서는 책이 URL로, 하고 싶은 일이 HTTP 메서드로 표현돼요. 대부분의 웹 통신은 GET, 즉 "이 주소의 자원을 보여 주세요"라는 요청이에요.

메서드마다 뜻이 정해져 있어서, 브라우저나 검색 엔진 같은 프로그램도 그 뜻을 믿고 움직여요. 예를 들어 GET은 "보기만 하는 요청"이라고 믿기 때문에 링크를 자동으로 따라가며 GET을 보내기도 해요.

## 용어
- 자원(resource): URL이 가리키는 대상이에요. 글 하나, 사용자 한 명 같은 것이요.
- 표현(representation): 자원의 지금 상태를 담아 주고받는 데이터예요. 자원 자체를 보내는 게 아니라 그 모습을 보내는 거예요.
- 멱등(idempotent): 같은 요청을 여러 번 보내도 한 번 보낸 것과 결과가 같은 성질이에요.

## 언제 보게 되나
AI가 만든 컨트롤러의 `@GetMapping`, `@PostMapping`을 볼 때, 그리고 API 명세서에서 "어떤 메서드로 부를지" 정할 때 만나요.', '## 핵심
- GET: 대상 자원의 현재 표현을 달라는 요청이다. GET 요청 본문에는 정해진 의미가 없으므로 본문을 보내지 않는다.
- POST: 본문은 대상 자원이 처리할 정보다. 200 응답 본문은 처리 결과일 수도 있고 처리 뒤의 새 상태일 수도 있다.
- PUT: 본문의 표현대로 대상 자원의 상태를 만들거나 교체해 달라는 요청이다. 성공하면 이어지는 GET이 같은 표현을 돌려줄 것으로 기대할 수 있다.
- DELETE: 허용하는 자원이 비교적 적다. PUT으로 만들었거나 POST의 201 응답 `Location`으로 알려진 자원을 되돌리는 데 쓸 수 있다.

## 멱등과 안전
- 안전한 메서드(GET 등)와 PUT·DELETE는 멱등이다. 같은 요청을 여러 번 보내도 서버에 미치는 의도된 효과가 한 번과 같다.
- POST는 안전하지 않은 메서드라 캐시된 POST 응답으로 새 POST 요청을 대신하지 않는다.

## 주의
- `page?do=delete`처럼 URL 파라미터로 동작을 고르는 설계에서, 위험한 동작은 GET으로 실행되지 않게 막아야 한다. 링크 점검·미리 가져오기·검색 색인 같은 자동 GET이 데이터를 바꿔 버린다.
- 폼 값으로 GET URL을 만들면 민감한 정보가 URI에 드러날 수 있다. 캐시 이점이 없다면 POST 본문으로 보낸다.', 'RFC 9110의 핵심 선택은 메서드를 자원별로 정의하지 않는 것이다. 한 번 정한 메서드는 어떤 자원에서도 같은 의미를 가져야 하고, 그 덕에 캐시·프록시·크롤러 같은 중간 장치가 요청을 해석할 수 있다. 서버는 자원 뒤의 구현을 숨길 수 있지만, 그 대신 메서드 의미를 지키는 책임을 진다.

### 설계 선택지
- 전체 교체가 의도면 PUT이다. 다만 PUT 성공은 처리 시점에 의도가 이뤄졌다는 뜻일 뿐, 다른 클라이언트가 동시에 바꾸면 이어지는 GET에서 같은 상태를 본다는 보장은 없다.
- 처리 요청·트랜잭션은 POST다. 응답에 영수증을 담고 `Content-Location`으로 그 영수증을 나중에 GET할 주소를 줄 수 있다.
- 상태를 바꾼 응답에 대상 URI와 같은 `Content-Location`을 넣으면 응답 본문이 새 표현이라는 뜻이라, 클라이언트가 GET을 다시 보내지 않고 로컬 사본을 갱신할 수 있다.

### 위험
- 잃어버린 갱신(lost update): 여러 클라이언트가 같은 자원을 동시에 PUT·DELETE하면 한쪽 작업이 덮인다. ETag가 있으면 `If-Match`, 없으면 `If-Unmodified-Since` 조건부 요청으로 막는다.
- GET 본문은 일부 구현이 요청 밀반입(request smuggling) 위험으로 보고 거부하거나 연결을 끊을 수 있다. 검색 조건이 길어도 GET 본문에 기대지 않는다.
- 캐시 의미는 GET·HEAD·POST에 정의되어 있지만 대부분의 캐시 구현은 GET과 HEAD만 지원한다.',
 'GET    /api/posts?page=1        목록
GET    /api/posts/42            상세
POST   /api/posts               생성 (201 + Location)
PATCH  /api/posts/42            일부 수정
DELETE /api/posts/42            삭제 (204)
POST   /api/posts/42/likes      하위 자원 생성 (좋아요)',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc9110.html'),

-- data/seed/concepts/web/springdoc-openapi.md
('OpenAPI 문서화 (springdoc)', 'web', 'BEGINNER',
 'springdoc-openapi는 스프링 컨트롤러를 분석해 OpenAPI 명세(JSON)와 Swagger UI 화면을 자동으로 만들어 준다. 만든 문서는 swagger-api 애너테이션으로 설명을 보탤 수 있다.',
 'springdoc은 식당 메뉴판을 주방 레시피에서 자동으로 뽑아 주는 도구예요. 컨트롤러 코드를 보고 "어떤 API가 있고 무엇을 주고받는지" 적힌 문서와 직접 눌러 볼 수 있는 화면을 만들어 줘요.', '`springdoc-openapi-starter-webmvc-ui` 의존성을 넣으면 `/v3/api-docs`에 OpenAPI 명세(JSON)가, `/swagger-ui.html`에 Swagger UI가 생긴다. 설명은 이 스타터에 들어 있는 swagger 3 애너테이션(`io.swagger.v3.oas.annotations`)의 `@Operation`·`@ApiResponse`·`@Schema`로 채운다.', 'springdoc은 떠 있는 애플리케이션이 `/v3/api-docs`로 명세를 내주는 방식이라, 빌드 때 파일이 필요하면 Maven 플러그인이 앱을 띄워 받아 와야 한다. 문서 엔드포인트는 자체 인증이 없어 보호는 애플리케이션 몫이다.',
 '## 핵심
- 의존성만 추가하면 `/v3/api-docs`(명세)와 `/swagger-ui.html`(화면)이 생긴다.
- `@Operation`(요약), 응답 코드별 `@ApiResponse`, `@Schema`(스키마) 같은 swagger 애너테이션으로 문서를 보완한다.
- 프론트엔드와 API 모양을 맞출 때 이 문서를 기준으로 삼는 편이 편하다.

## 주의
- `/swagger-ui`는 자체 인증·인가가 없어 애플리케이션이 직접 보호해야 한다.
- 운영에서 화면을 끄려면 `springdoc.swagger-ui.enabled=false`를 쓴다.',
 '식당에서 메뉴판을 손으로 따로 만들면, 메뉴가 바뀔 때마다 고치는 걸 잊기 쉬워요. 주방 레시피에서 메뉴판을 자동으로 뽑아낸다면 늘 최신이겠죠. springdoc이 하는 일이 이거예요. 컨트롤러 코드를 읽어서 API 목록, 요청·응답 모양을 문서로 만들어 줘요.

만들어진 문서는 JSON·YAML 형식과 HTML 화면 두 가지로 나와요. 기계가 읽는 명세 파일(JSON)과, 사람이 브라우저에서 보고 직접 요청을 보내 볼 수 있는 Swagger UI 화면이에요. 프론트엔드와 백엔드가 API 모양을 맞출 때 이 화면을 같이 보면 편해요.

## 용어
- OpenAPI 명세: springdoc이 `/v3/api-docs`(JSON)와 `/v3/api-docs.yaml`(YAML)로 내주는 API 설명 문서예요.
- Swagger UI: `/swagger-ui.html`에서 열리는, 명세를 사람이 보기 좋은 HTML 화면으로 보여 주는 페이지예요.
- `springdoc-openapi-starter-webmvc-ui`: 명세와 Swagger UI 화면을 함께 켜 주는 의존성이에요 (명세만 필요하면 `springdoc-openapi-starter-webmvc-api`).

## 언제 보게 되나
AI가 만든 컨트롤러에 `@Operation`, `@Schema` 같은 애너테이션이 붙어 있다면, 백엔드를 띄우고 `/swagger-ui.html`을 열어 그 설명이 화면에 어떻게 나오는지 확인해 보세요.', '## 핵심
- 의존성 하나로 JSON/YAML 명세와 HTML 화면이 자동 생성된다. 명세는 `/v3/api-docs`(YAML은 `/v3/api-docs.yaml`), 화면은 `/swagger-ui.html`이다.
- 설명은 swagger 3 애너테이션으로 보탠다. `@Operation(summary = ...)` 안에 응답 코드별 `@ApiResponse`를 두고, 응답 본문 타입은 `@Schema(implementation = ...)`로 적는다.
- 제목·버전·라이선스·보안 스킴 같은 문서 정보는 `OpenAPI`를 반환하는 `@Bean`에서 `Info`·`License`·`Components`로 정한다.

## 순서
1. 의존성을 넣고 애플리케이션을 띄우면 springdoc이 `/v3/api-docs`에서 명세를 내준다.
2. Swagger UI는 명세 URL을 읽어 화면을 그리므로 `springdoc.swagger-ui.url`로 다른 명세 파일을 가리킬 수도 있다.

그래서 화면이 이상하면 먼저 `/v3/api-docs` JSON을 열어 보는 편이 원인을 찾기 쉽다.

## 주의
- springfox에서 옮길 때는 springfox·swagger 2 의존성을 지우고 `springdoc-openapi-starter-webmvc-ui`를 넣은 뒤, swagger 2 애너테이션을 swagger 3(`io.swagger.v3.oas.annotations`) 것으로 바꾼다.
- 루트에 `public/index.html` 같은 정적 콘텐츠가 있고 덮이지 않게 하려면 `springdoc.swagger-ui.path`로 화면 경로를 따로 정한다.
- 명세 엔드포인트를 끄려면 `springdoc.api-docs.enabled=false`를 쓴다.', 'springdoc은 떠 있는 애플리케이션이 `/v3/api-docs`로 명세를 내주는 구조다. 그래서 명세 파일이 필요하면 앱을 띄워 받아 와야 하고, 문서 엔드포인트의 보호도 앱이 맡는다.

### 다른 선택지
- 화면 없이 명세만: `springdoc-openapi-starter-webmvc-ui` 대신 `springdoc-openapi-starter-webmvc-api`를 넣는다.
- 빌드 때 명세 파일 만들기: Maven 플러그인은 통합 테스트 전에 앱을 띄워 `/v3/api-docs`를 받아 `openapi.json`으로 저장한다. 명세를 저장소에 남겨 변경을 비교하고 싶다면 이 방식이 어울린다.
- 코드로 보강: `OpenApiCustomizer` 빈은 애플리케이션 컨텍스트가 뜬 뒤 실행되어 springdoc이 등록한 변환기를 거치므로 다형성·`@Deprecated`가 처리되지만, `ModelConverters`를 직접 부르면 이 처리를 건너뛴다.
- actuator 쪽으로: `springdoc.use-management-port=true`로 명세·화면 엔드포인트를 actuator 기본 경로 아래에 둔다.

### 위험
- `/swagger-ui`와 MCP 엔드포인트(`/mcp` 등)는 자체 인증·인가가 없어 애플리케이션이 보호해야 한다. MCP의 변경 도구 승인 옵션도 사람 확인 단계일 뿐 접근 제어가 아니다.
- 3.2.1은 Jackson 3과 swagger-core 3.0으로 옮겨 swagger 아티팩트 이름과 매퍼 커스터마이즈 방식이 바뀌었다. 다른 변경은 changelog에 정리되어 있다.',
 '@Tag(name = "게시판", description = "게시글 CRUD")
@RestController
@RequestMapping("/api/posts")
public class PostController {

    @Operation(summary = "게시글 상세 조회")
    @ApiResponse(responseCode = "404", description = "게시글 없음")
    @GetMapping("/{id}")
    public PostResponse get(@PathVariable long id) { ... }
}

public record PostResponse(
        @Schema(description = "게시글 ID", example = "42") long id,
        @Schema(description = "제목", example = "MyBatis 질문") String title) { }',
 'PUBLISHED', 'SEED', 'https://springdoc.org/'),

-- data/seed/concepts/web/sse.md
('SSE (서버 전송 이벤트)', 'web', 'JUNIOR',
 'SSE(Server-Sent Events)는 서버가 보낸 이벤트를 W3C SSE 형식으로 이어서 흘려보내는 스트림이고, 스프링 MVC에서는 컨트롤러가 `SseEmitter`를 반환해 만든다. 브라우저로 스트리밍할 때 주로 쓰는 선택지다.',
 'SSE는 라디오 방송처럼, 한 번 주파수를 맞춰 두면 서버가 새 소식이 생길 때마다 계속 보내 주는 방식이에요. 브라우저가 "새 소식 있어요?" 하고 매번 묻지 않아도 돼요.', '스프링 MVC 컨트롤러가 `produces = TEXT_EVENT_STREAM_VALUE`로 `SseEmitter`를 반환하면 응답이 열린 채 남고, 다른 스레드에서 `emitter.send()`로 W3C SSE 형식 이벤트를 보내다가 `complete()`로 끝낸다.', 'SSE는 서블릿 비동기 처리 위에서 응답을 열어 둔 채 컨테이너 스레드를 돌려주는 방식이다. 대신 응답에 쓰는 각 동작은 별도 스레드에서 블로킹으로 일어나고, 서블릿 API가 클라이언트 이탈을 알려 주지 않아 하트비트를 주기적으로 보내야 한다.',
 '## 핵심
- 스프링 MVC는 `SseEmitter`를 반환해 SSE를 보낸다. 응답 타입은 `text/event-stream`.
- 컨트롤러는 emitter를 어딘가에 저장해 두고, 다른 스레드에서 `send()`로 이벤트를 보내다가 `complete()`로 끝낸다.
- Internet Explorer는 SSE를 지원하지 않으므로, 넓은 브라우저 대응이 필요하면 SockJS 대체 전송을 쓰는 WebSocket 메시징을 고려한다.

## 비교
- `DeferredResult`: 값 하나를 다른 스레드에서 나중에 채워 돌려준다.
- `ResponseBodyEmitter`: 객체 여러 개를 `HttpMessageConverter`로 직렬화해 이어서 쓴다.
- SSE: HTTP 그대로, 서버 → 클라이언트 단방향. 응답을 열어 둔 채 이벤트를 이어서 보낸다.
- WebSocket(STOMP, SockJS): 하트비트가 내장되어 있다.

## 주의
- `SseEmitter`에 타임아웃 기본값을 정하고, 일이 끝나면 `complete()`로 닫는다.
- 서블릿 API는 클라이언트가 떠난 것을 알려 주지 않으니 하트비트를 주기적으로 보낸다.
- 서블릿 컨테이너에서 비동기 처리를 켜야 하며, Filter·Servlet 선언의 `asyncSupported`를 true로 둔다.',
 '라디오를 생각해 보세요. 한 번 주파수를 맞추면 방송국이 뉴스가 생길 때마다 알아서 들려주죠. 내가 1분마다 방송국에 전화해 "새 뉴스 있어요?" 하고 물을 필요가 없어요. SSE도 같아요. 브라우저가 서버에 한 번 연결해 두면, 서버가 새 이벤트가 생길 때마다 그 연결로 계속 보내 줘요.

방향은 서버에서 브라우저 쪽 한 방향이에요. 브라우저로 데이터를 흘려보낼 때 주로 쓰는 방법이에요.

## 용어
- 이벤트: 서버가 `send()`를 부를 때마다 W3C SSE 형식으로 보내지는 소식 하나예요.
- 스트림: `send()`로 보낸 값들이 한 응답 안에 차례로 이어지는 흐름이에요.
- `SseEmitter`: 스프링에서 SSE 이벤트를 보내는 도구예요.
- 하트비트: 연결이 아직 살아 있는지 알려고 주기적으로 보내는 빈(주석만 있는) 이벤트 같은 신호예요.

## 언제 보게 되나
AI가 만든 코드에서 `SseEmitter`나 `text/event-stream`이 보이면, 오래 걸리는 작업의 결과를 화면에 조금씩 보내 주는 코드인지 살펴보세요.', '## 핵심
- `SseEmitter`는 `ResponseBodyEmitter`의 하위 클래스로, 보낸 이벤트를 W3C SSE 형식으로 쓴다.
- 컨트롤러는 emitter를 만들어 어딘가에 저장해 두고 반환한다. 이벤트는 다른 스레드에서 `send()`로 보내고, 끝나면 `complete()`를 부른다.
- 타임아웃은 `SseEmitter`에 기본값을 정할 수 있다. 서블릿 컨테이너 수준에서 비동기 처리가 켜져 있어야 한다.

## 순서
1. 컨트롤러가 `SseEmitter`를 반환하면 스프링 MVC가 요청을 비동기 모드(`request.startAsync()`)로 바꾼다.
2. 필터·서블릿 체인은 빠져나가고 컨테이너 스레드는 풀려나지만 응답은 열린 채 남는다.
3. 다른 스레드가 `send()`할 때마다 응답에 이벤트가 쓰인다.
4. `complete()`나 오류로 요청이 마무리된다.

이 순서인 이유는 서블릿 API가 원래 필터·서블릿 체인을 한 번 지나가도록 만들어져, 체인은 빠져나가되 응답만 열어 두어야 나중에 이어서 쓸 수 있기 때문이다.

## 주의
- `send()`가 `IOException`을 던지면(클라이언트가 떠난 경우 등) `complete`나 `completeWithError`를 직접 부르지 않는다. 컨테이너가 오류 알림을 시작하고 스프링 MVC가 정리한다.
- 서블릿 API는 클라이언트가 떠난 것을 알려 주지 않는다. 빈(주석만 있는) 이벤트 같은 하트비트를 주기적으로 보내야 끊긴 연결을 알아챌 수 있다.', '스프링 MVC의 SSE는 서블릿 비동기 처리 위에 있다. 요청을 비동기 모드로 바꿔 필터·서블릿 체인을 빠져나가게 하고 응답만 열어 두는 구조라, 기존 MVC 스택을 그대로 쓰면서 스트리밍을 얻는다. 포기한 것은 논블로킹이다. 응답에 쓰는 각 동작은 별도 스레드에서 블로킹으로 일어나며, 쓰기마다 추가 스레드가 필요 없는 WebFlux와 다르다.

### 다른 선택지
- `ResponseBodyEmitter`: SSE 형식이 필요 없는 객체 스트림.
- `StreamingResponseBody`: 파일 다운로드처럼 메시지 변환 없이 `OutputStream`에 바로 쓸 때.
- `Flux<ServerSentEvent>` 같은 리액티브 타입: `text/event-stream`·`application/x-ndjson`처럼 스트리밍 미디어 타입이면 emitter처럼 적응된다. `application/json`이면 `DeferredResult<List<?>>`처럼 한 번에 모아 보낸다.
- WebSocket(STOMP, SockJS): 하트비트가 내장되어 있고, SSE를 지원하지 않는 브라우저까지 넓게 대응한다.

### 위험
- 클라이언트 이탈을 알 수 없으므로 하트비트 없이 두면 끊긴 emitter가 쌓인다. 저장소에서 emitter를 지우는 정리 경로를 완료·타임아웃·오류 모두에 둔다.
- `DeferredResult` 값이 정해질 때나 emitter 오류로 `completeWithError`가 불릴 때, 같은 URL로 ASYNC 디스패치가 한 번 더 일어난다. Filter 매핑은 ASYNC 디스패치 타입도 처리하도록 선언해야 하고, `AsyncHandlerInterceptor`는 첫 요청에서 `postHandle`·`afterCompletion` 대신 `afterConcurrentHandlingStarted`를 받는다.',
 '@GetMapping(value = "/api/analyses/{id}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public SseEmitter subscribe(@PathVariable long id) {
    SseEmitter emitter = new SseEmitter(Duration.ofMinutes(5).toMillis());
    progressPublisher.register(id, emitter);
    emitter.onCompletion(() -> progressPublisher.remove(id, emitter));
    emitter.onTimeout(emitter::complete);
    return emitter;
}

// 진행률이 바뀔 때
emitter.send(SseEmitter.event().name("progress").data(Map.of("status", "EXPLAINING", "progress", 60)));

// 브라우저
const source = new EventSource("/api/analyses/42/events");
source.addEventListener("progress", (e) => {
  const { status, progress } = JSON.parse(e.data);
});',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-async.html'),

-- ───────────── security ─────────────

-- data/seed/concepts/security/authentication-authorization.md
('인증과 인가', 'security', 'BEGINNER',
 '인증(Authentication)은 "누구인가"를 확인하는 것이고, 인가(Authorization)는 "그 사람이 이 일을 해도 되는가"를 판단하는 것이다.',
 '회사 출입증으로 "누구인지" 확인하는 게 인증이고, 그 사람이 "서버실 문까지 열 수 있는지" 따지는 게 인가예요. 둘은 이어져 있지만 서로 다른 질문이에요.', '인증이 끝나면 `Authentication` 객체에 `GrantedAuthority` 목록이 담기고, 이후 `AuthorizationManager`가 그 권한을 읽어 `authorize`로 접근 허용 여부를 결정한다.', '스프링 시큐리티는 "권한을 채우는 쪽(AuthenticationManager)"과 "권한으로 판단하는 쪽(AuthorizationManager)"을 나눠, 판단 로직을 요청·메서드·메시지 어디서나 같은 인터페이스로 갈아 끼울 수 있게 했다.',
 '## 핵심
- 인증 실패는 401 Unauthorized, 인증은 됐지만 권한이 없으면 403 Forbidden이다.
- 스프링 시큐리티는 인증 결과를 `SecurityContext`에 담고, URL 규칙이나 `@PreAuthorize`로 인가를 판단한다.

## 주의
- "로그인했는가"만 확인하고 "내 글인가"를 확인하지 않으면 남의 글을 수정·삭제할 수 있다. 소유자 확인은 Service에서 한다.
- 관리자 API는 URL 규칙으로 역할을 강제한다.',
 '놀이공원을 떠올려 보세요. 입구에서 티켓을 확인하는 건 "이 사람이 정말 손님인가"를 보는 인증이에요. 그다음 놀이기구마다 "자유이용권인가, 키 120cm 이상인가"를 보는 건 인가예요. 티켓이 있어도 모든 기구를 탈 수 있는 건 아니죠.

## 용어
- **인증(Authentication)**: 로그인처럼 "당신이 누구인지" 확인하는 과정이에요.
- **인가(Authorization)**: 확인된 사람이 "이 기능을 써도 되는지" 판단하는 과정이에요.
- **권한(Authority)**: "글 읽기", "글 삭제"처럼 사람에게 붙은 허가 표시예요.
- **역할(Role)**: 관리자·일반 회원처럼 사용자 종류를 나타내는 권한이에요. 스프링에서는 `ROLE_ADMIN`처럼 `ROLE_` 접두어가 붙어요.

스프링 시큐리티 설정에서 `hasRole("ADMIN")`이나 `authenticated()`를 보면, 앞의 것은 인가 규칙이고 뒤의 것은 "인증된 사람만"이라는 뜻이에요. AI가 만든 API에서 로그인 확인만 있고 "내 글인지" 확인이 없다면 인가가 빠진 거예요.', '## 핵심
- 모든 `Authentication` 구현은 주체(principal)에게 부여된 `GrantedAuthority` 목록을 갖는다. 스프링 시큐리티가 기본으로 주는 구현은 문자열을 감싸는 `SimpleGrantedAuthority`다.
- 역할 기반 규칙은 기본으로 `ROLE_` 접두어를 붙인다. "USER" 역할을 요구하면 `getAuthority()`가 "ROLE_USER"인 권한을 찾는다. 접두어는 `GrantedAuthorityDefaults` 빈으로 바꾼다.
- 가장 흔한 판단자는 `AuthorityAuthorizationManager`다. 설정된 권한 중 하나라도 있으면 허용한다.
- `AuthenticatedAuthorizationManager`는 익명, 완전 인증, remember-me 인증 사용자를 구분한다.

## 순서
1. `AuthenticationManager`가 인증을 마치며 `Authentication`에 `GrantedAuthority`를 넣는다.
2. 요청·메서드 단위 인가 컴포넌트가 `AuthorizationManager.authorize(authentication, secureObject)`를 부른다.
3. 결과가 허용이면 진행하고, 거부면 접근이 막힌다. 판단을 하지 않을 때는 null을 돌려줄 수 있다.

인가는 인증이 채워 둔 권한을 읽기만 하므로 반드시 인증 뒤에 온다. 그래서 `authorize`는 `Authentication`을 `Supplier`로 받는다.

## 주의
- `hasRole("ROLE_ADMIN")`처럼 접두어를 두 번 붙이는 실수가 흔하다.', '## 설계 의도
`AuthorizationManager`는 요청 기반·메서드 기반·메시지 기반 인가 컴포넌트가 모두 호출하는 최종 판단자다. `authorize`에 보호 대상 객체(secureObject)가 함께 넘어오므로, 예를 들어 `MethodInvocation`의 Customer 인자를 꺼내 "이 주체가 이 고객을 다룰 수 있는가"를 판단하는 로직도 같은 자리에 넣을 수 있다.

## 다른 선택지
- 직접 `AuthorizationManager`를 구현해 Open Policy Agent나 자체 권한 DB를 조회하게 할 수 있다.
- `ConditionalAuthorizationManager`는 조건에 따라 두 매니저 중 하나에 위임한다. 두 번째 인증 수단을 등록한 사용자에게만 다중 인증을 요구하는 경우에 쓴다.
- role hierarchy로 어떤 역할이 다른 역할을 포함하는지 정해, URL 인가와 `@PreAuthorize`·`@Secured`·JSR-250 인가에 한 번에 적용할 수 있다.
- 예전 `AccessDecisionManager`·`AccessDecisionVoter` 투표 방식은 레거시 컴포넌트다. 쓰려면 `spring-security-access` 의존성이 필요하고, 어댑터로 `AuthorizationManager`에 이어 붙일 수 있다.

## 위험
remember-me 로그인과 완전 인증을 같은 것으로 취급하면 민감한 작업이 재확인 없이 열린다. 많은 사이트가 remember-me에는 제한된 접근만 주고 전체 접근은 다시 로그인하게 한다.',
 'http.authorizeHttpRequests(auth -> auth
        .requestMatchers("/api/auth/**").permitAll()      // 인증 불필요
        .requestMatchers("/api/admin/**").hasRole("ADMIN") // 인가: 관리자만
        .anyRequest().authenticated());                    // 나머지는 인증 필요

// 소유자 확인 (인가)
if (post.userId() != loginUserId) {
    throw new BusinessException(ErrorCode.FORBIDDEN);
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/authorization/architecture.html'),

-- data/seed/concepts/security/authentication-principal.md
('현재 사용자 꺼내기 (SecurityContext·@AuthenticationPrincipal)', 'security', 'JUNIOR',
 '스프링 시큐리티는 인증된 사용자를 SecurityContextHolder 안의 Authentication에 담아 둔다. 컨트롤러는 @AuthenticationPrincipal로 그 principal을 파라미터로 바로 받는다.',
 '놀이공원 입구에서 받은 손목 밴드와 같아요. 로그인에 성공하면 스프링 시큐리티가 "이 사람은 누구"라는 밴드를 채워 주고, 컨트롤러는 @AuthenticationPrincipal로 그 밴드를 보고 사용자를 알아요.', '인증 필터가 SecurityContextHolder.setContext()로 Authentication을 넣으면, 컨트롤러는 @AuthenticationPrincipal로 principal을, @CurrentSecurityContext로 SecurityContext를 받는다.', 'SecurityContextHolder는 ThreadLocal에 인증 정보를 두어 인자 전달 없이 어디서든 꺼내게 한다. 편한 대신 스레드 경계를 넘으면 정보가 따라가지 않아 저장 전략을 따로 정해야 한다.',
 '## 핵심
- `SecurityContextHolder` → `SecurityContext` → `Authentication` 순으로 들어 있다. `Authentication`에는 principal(누구인가), credentials(주로 비밀번호), authorities(권한)가 있다.
- 스프링 시큐리티는 `SecurityContextHolder`가 어떻게 채워졌는지 따지지 않는다. 값이 있으면 그것을 현재 인증된 사용자로 쓴다. 그래서 JWT 필터가 직접 넣어도 된다.
- 채울 때는 `SecurityContextHolder.createEmptyContext()`로 새 컨텍스트를 만들어 `setAuthentication` 후 `setContext`로 넣는다.
- Spring MVC에서는 `@AuthenticationPrincipal`로 현재 principal을, `@CurrentSecurityContext`로 `SecurityContext` 전체를 받는다.
- 기본 저장 방식은 `ThreadLocal`이라 같은 스레드의 메서드는 인자로 넘기지 않아도 꺼낼 수 있다.

## 주의
- AI 코드에서 `SecurityContextHolder.getContext().setAuthentication(auth)`가 흔하다. 공식 문서는 여러 스레드 간 경쟁 상태를 피하려면 새 컨텍스트를 만들어 넣으라고 권한다.
- `@AuthenticationPrincipal` 파라미터 타입은 필터가 principal로 넣은 객체 타입과 맞춘다. 필터는 `AuthUser`를 넣었는데 컨트롤러는 `UserDetails`로 받으면 원하는 값을 받지 못한다.
- 요청 스레드에서 새로 만든 스레드는 기본 설정으로는 같은 컨텍스트를 보지 못한다. 필요하면 `MODE_INHERITABLETHREADLOCAL` 같은 저장 전략을 검토한다.',
 '로그인한 사용자가 "내 정보 보기"를 누르면, 서버는 요청을 보낸 사람이 누구인지 알아야 해요. 스프링 시큐리티는 그 정보를 요청마다 정해진 보관함에 넣어 둬요.

놀이공원 손목 밴드를 떠올려 보세요. 입구(인증 필터)에서 표를 확인하면 밴드를 채워 주고, 안에 있는 놀이기구(컨트롤러)는 표를 다시 보지 않고 밴드만 봐요. 컨트롤러 메서드에 `@AuthenticationPrincipal`을 붙인 파라미터를 두면 그 밴드에 적힌 사용자를 바로 받아요.

## 용어
- **SecurityContextHolder**: 지금 요청의 인증 정보를 담아 두는 보관함이에요.
- **Authentication**: "누가, 어떤 권한으로" 들어왔는지 담은 객체예요.
- **principal**: Authentication 안에서 "누구인가"를 나타내는 값이에요. 프로젝트마다 직접 만든 사용자 객체를 넣기도 해요.

JWT로 로그인하는 API를 AI로 만들었다면, 토큰을 확인하는 필터와 `@AuthenticationPrincipal`을 쓰는 컨트롤러가 짝으로 나올 거예요. 필터가 넣은 것과 컨트롤러가 받는 것이 같은 종류인지 한번 확인해 보세요.', '## 핵심
`Authentication`은 두 가지 역할을 한다. 로그인할 때는 사용자가 낸 자격 증명을 `AuthenticationManager`에 넘기는 입력이고, 인증 뒤에는 `SecurityContext`에서 꺼내는 현재 사용자다. 현재 사용자에서는 `getName()`, `getPrincipal()`, `getAuthorities()`를 쓴다.

## 순서
1. JWT 필터가 토큰을 검증하고 principal(예: `AuthUser`)과 권한으로 `Authentication`을 만든다.
2. `SecurityContextHolder.createEmptyContext()`로 새 `SecurityContext`를 만들고 `setAuthentication`으로 넣은 뒤 `SecurityContextHolder.setContext`로 등록한다.
3. 같은 요청 스레드에서 컨트롤러가 실행되면 `@AuthenticationPrincipal AuthUser user`로 principal을 받는다. 서비스에서는 `SecurityContextHolder.getContext().getAuthentication()`으로 꺼낼 수도 있다.
4. 요청 처리가 끝나면 `FilterChainProxy`가 컨텍스트를 비운다.

새 컨텍스트를 만들어 넣는 이유는 이미 있는 컨텍스트를 고치면 여러 스레드 사이에 경쟁 상태가 생길 수 있기 때문이다. 요청이 끝날 때 비우는 이유는 스레드가 다음 요청에 재사용될 때 이전 사용자가 남지 않게 하려는 것이다.

## 주의
- `AuthenticationManager`에 넘기는 입력용 `Authentication`은 `isAuthenticated()`가 `false`다. 필터에서 컨텍스트에 넣는 것은 인증된 상태로 만든 객체인지 확인한다.
- 서블릿 API만 필요하면 `HttpServletRequest#getRemoteUser`로 사용자 이름을 얻을 수도 있다.', '`SecurityContextHolder`가 기본으로 `ThreadLocal`을 쓰는 이유는 인증 정보를 모든 메서드 시그니처에 넘기지 않게 하려는 것이다. 대가는 정보가 스레드에 묶인다는 점이다. 요청 스레드가 새 스레드를 만들어 일을 넘기면 기본 모드에서는 그 스레드가 같은 사용자를 보지 못한다. 문서에 있는 대안은 `MODE_INHERITABLETHREADLOCAL`(만든 스레드에 같은 신원을 물려줌)과 `MODE_GLOBAL`(JVM 전체가 하나를 공유, Swing 같은 독립 실행 앱용)이며, 시스템 속성이나 `SecurityContextHolder`의 정적 메서드로 바꾼다.

컨트롤러에서 꺼내는 방법도 고를 수 있다. `@AuthenticationPrincipal`은 principal만 받아 시그니처가 단순하고 테스트에서 대체하기 쉽다. 권한까지 봐야 하면 `@CurrentSecurityContext`로 컨텍스트 전체를 받는다. 서비스 깊은 곳에서 `SecurityContextHolder`를 직접 부르면 편하지만 웹 계층에 대한 숨은 의존이 생긴다.

위험은 두 가지다. 이미 있는 컨텍스트를 `getContext().setAuthentication`으로 고치면 스레드 간 경쟁 상태가 생길 수 있다. 또 `ProviderManager`는 기본으로 인증 결과에서 민감한 credentials를 지우므로, `UserDetails`를 캐시해 쓰는 무상태 앱에서는 캐시된 객체가 함께 지워지지 않게 복사하거나 `eraseCredentialsAfterAuthentication`을 조정한다.',
 'import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.filter.OncePerRequestFilter;

// 필터가 principal로 넣는 객체. 컨트롤러 파라미터 타입과 같아야 한다
record AuthUser(long id) {}

class JwtAuthFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        Long userId = verify(request.getHeader("Authorization"));
        if (userId != null) {
            Authentication auth = UsernamePasswordAuthenticationToken.authenticated(
                    new AuthUser(userId), null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
            SecurityContext context = SecurityContextHolder.createEmptyContext(); // 새로 만든다
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
        }
        chain.doFilter(request, response);
    }

    private Long verify(String header) {
        return header != null && header.startsWith("Bearer ") ? 1L : null; // 실제로는 서명·만료 검증
    }
}

@RestController
class MeController {
    @GetMapping("/api/users/me")
    long me(@AuthenticationPrincipal AuthUser user) {
        return user.id();
    }

    @GetMapping("/api/users/me/authorities")
    String authorities(@CurrentSecurityContext SecurityContext context) {
        return context.getAuthentication().getAuthorities().toString();
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/authentication/architecture.html'),

-- data/seed/concepts/security/csrf.md
('CSRF (사이트 간 요청 위조)', 'security', 'JUNIOR',
 'CSRF는 사용자가 로그인한 상태에서 공격자 사이트가 사용자 브라우저를 이용해 우리 서버로 원치 않는 요청(송금, 탈퇴)을 보내게 하는 공격이다. 브라우저가 쿠키를 자동으로 붙이기 때문에 생긴다.',
 '내가 은행 사이트에 로그인해 둔 사이, 다른 사이트가 내 브라우저를 몰래 시켜 "송금" 버튼을 누르게 하는 공격이에요. 서버는 진짜 내 화면에서 온 요청인지 확인하는 비밀 번호(토큰)로 막아요.', '스프링 시큐리티는 POST 같은 안전하지 않은 HTTP 메서드에 대해 CSRF 보호를 기본으로 켠다. `CsrfFilter`가 저장된 `CsrfToken`과 요청에 담긴 토큰을 비교하고, 틀리거나 없으면 `AccessDeniedException`으로 막는다.', 'CSRF 방어는 서버가 기대 토큰을 어디에 저장하고(세션·쿠키), 요청에서 어떻게 꺼낼지(헤더·파라미터)를 나눠 설계한다. BREACH 대비 무작위화와 지연 토큰이 기본이 되면서 SPA 연동에는 별도 설정이 필요해졌다.',
 '## 핵심
- 공격 조건: 인증 정보가 **쿠키로 자동 전송**되고, 서버가 요청 출처를 확인하지 않을 때.
- 방어:
  - CSRF 토큰: 서버가 준 임의 값을 요청 헤더·폼에 담아 보내게 하고 검증한다. 스프링 시큐리티는 기본으로 켜져 있다.
  - `SameSite` 쿠키 속성(Lax·Strict): 다른 사이트에서 시작된 요청에 쿠키를 붙이지 않는다.
  - 상태를 바꾸는 작업은 GET으로 만들지 않는다.

## CSRF를 꺼도 되는 경우
- 브라우저가 쿠키로 자동 인증하지 않는 API(예: `Authorization: Bearer` 헤더만 쓰고 JWT를 메모리에 보관)라면 CSRF 보호를 끌 수 있다.
- 단, Refresh 토큰처럼 **쿠키로 받는 엔드포인트가 있으면** 그 경로는 SameSite=Strict 등으로 따로 지킨다.

## 주의
- 예제 코드에 `csrf.disable()`이 있으면 서버의 인증 방식부터 확인한다. 세션·쿠키 인증을 쓰는 서버에서 끄면 바로 취약해진다.
- 시큐리티 6부터 CSRF 토큰은 요청마다 값을 가려서(XOR) 내보내고, 실제로 쓰일 때까지 만들지 않는다(지연 로딩). 그래서 Boot 2 시절 예제처럼 `CookieCsrfTokenRepository.withHttpOnlyFalse()` 한 줄만 넣으면 SPA에서 403이 난다. 공식 문서의 "Single-Page Applications" 절 구성을 따른다.',
 '편지 봉투에 찍는 "비밀 도장"을 떠올려 보세요. 우리 회사에서 보낸 서류에는 매번 회사만 아는 도장이 찍혀 있어요. 누군가 회사 이름만 적어서 가짜 서류를 보내도 도장이 없으니 바로 들통나죠. CSRF 토큰이 그 도장이에요.

## 용어
- **CSRF**: 사이트 간 요청 위조. 로그인된 브라우저를 이용해 사용자가 원하지 않은 요청을 보내게 하는 공격이에요.
- **CSRF 토큰**: 서버가 만든 임의의 값이에요. 진짜 화면에서만 알 수 있어서, 요청에 이 값이 맞게 들어 있는지로 진짜 요청을 가려요.
- **안전하지 않은 메서드**: POST처럼 서버 데이터를 바꾸는 요청 방식이에요.

로그인 기능이 있는 웹 서비스를 만들면 꼭 생각해야 하는 주제예요. AI가 만든 보안 설정에서 `csrf.disable()` 한 줄이 보이면, 우리 서비스가 끄더라도 괜찮은 구조인지 한 번 따져 보세요.', '## 핵심
- 기본 저장소는 `HttpSessionCsrfTokenRepository`로, 기대 토큰을 세션에 둔다.
- `CookieCsrfTokenRepository`는 토큰을 `XSRF-TOKEN` 쿠키에 쓰고, `X-XSRF-TOKEN` 헤더나 `_csrf` 파라미터에서 읽는다. 이 이름은 Angular에서 온 기본값이다.
- 토큰은 POST 같은 요청과, `<form>`의 숨은 `<input>`처럼 토큰을 화면에 그리는 요청에서 필요하다. JSON을 쓰는 JavaScript 앱은 헤더로 보내면 된다.

## 순서
1. `CsrfFilter`가 현재 요청에 CSRF 보호가 필요한지 판단한다. 필요 없으면 바로 다음 필터로 넘긴다.
2. 필요하면 `DeferredCsrfToken`에서 저장된 `CsrfToken`을 그제야 읽는다.
3. `CsrfTokenRequestHandler`가 클라이언트가 보낸 실제 토큰을 꺼낸다.
4. 두 값이 맞으면 진행하고, 틀리거나 없으면 `AccessDeniedHandler`로 넘긴다.

토큰 로딩을 2단계까지 미루는 이유는 보호가 필요 없는 요청에서 세션 접근 같은 비용을 아끼기 위해서다.

## 주의
- 스프링 시큐리티 6부터 `CsrfToken`은 요청마다 무작위성을 넣는다. 쿠키에 담긴 원래 값만 아는 SPA는 그대로 보내면 검증에 실패하므로 `csrf.spa()` 같은 SPA용 설정을 쓴다.
- 일부 경로만 빼려면 `ignoringRequestMatchers("/api/*")`처럼 범위를 좁혀 끈다.', '## 설계 의도
보호가 기본으로 켜져 있어 끄려면 코드로 명시해야 한다. 저장(`CsrfTokenRepository`)과 요청 처리(`CsrfTokenRequestHandler`)를 분리해, 세션·쿠키·직접 구현한 저장소를 바꿔 끼워도 검증 흐름은 같게 유지된다. 6에서 토큰 무작위화로 BREACH 공격을 막는 대신, 쿠키로 원래 값을 읽는 JavaScript 앱과의 연동이 복잡해졌다.

## 다른 선택지
- SPA: `csrf.spa()`(XML은 `<spa/>`)로 무작위화와 지연 토큰을 함께 고려한 구성을 쓴다.
- 여러 페이지 앱: 쿠키 대신 meta 태그나 응답 헤더로 토큰을 내보낼 수 있다. 다만 모든 엔드포인트에 적용되는 `@ControllerAdvice`로 내보내면 요청마다 토큰을 읽게 되어, 세션 저장소에서는 지연 토큰의 이점이 사라진다. 컨트롤러 계층은 필터 체인 뒤에 호출된다는 점도 기억한다.
- 브라우저 트래픽을 받지 않는 백엔드는 CSRF를 끌 수 있다고 문서가 안내한다.

## 위험
- 브라우저가 쓰는 서버에서 전체를 `disable()`하면 보호가 통째로 사라진다. 끌 필요가 있으면 경로 단위로 좁힌다.
- 본문에서 토큰을 읽으려고 `MultipartFilter`를 시큐리티 필터 앞에 두면, 누구나 서버에 임시 파일을 올릴 수 있다. 문서는 대부분 서버에서 영향이 작다고 보고 이 방식을 권하지만, 허용하는 위험을 알고 고른다.',
 '// JWT를 헤더로만 받는 API 서버
http.csrf(csrf -> csrf.disable())
    .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

// 세션·쿠키 인증 + SPA (시큐리티 6): 쿠키로 CSRF 토큰을 주고 헤더로 돌려받는다
http.csrf(csrf -> csrf
        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
        // 6의 기본 핸들러(XOR)는 쿠키 원문 값을 거부한다. 원문 값을 받는 핸들러로 바꾼다
        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()));
// 토큰은 지연 로딩이라 첫 요청에 쿠키가 없을 수 있다.
// 토큰을 한 번 읽어 주는 필터를 추가한다 (공식 문서 Single-Page Applications 절)
// 프론트: 상태를 바꾸는 요청마다 X-XSRF-TOKEN 헤더에 XSRF-TOKEN 쿠키 값을 담는다',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html'),

-- data/seed/concepts/security/exception-handling.md
('인증·인가 실패 응답 (AuthenticationEntryPoint·AccessDeniedHandler)', 'security', 'JUNIOR',
 '보안 필터에서 난 인증 실패는 AuthenticationEntryPoint가, 인가 실패는 AccessDeniedHandler가 응답으로 바꾼다. 둘을 직접 구현하면 401·403 응답을 API의 JSON 형식에 맞출 수 있다.',
 '건물 출입 관리와 같아요. 출입증이 없는 사람은 안내 데스크(AuthenticationEntryPoint)로 보내고, 출입증은 있지만 들어갈 수 없는 층이면 경비(AccessDeniedHandler)가 막아요.', 'ExceptionTranslationFilter는 AuthenticationException이나 미인증 사용자를 AuthenticationEntryPoint로, 인증된 사용자의 AccessDeniedException을 AccessDeniedHandler로 보내 HTTP 응답을 만든다.', '보안 예외를 필터 한 곳에서 응답으로 바꿔 컨트롤러가 인증·인가 실패를 몰라도 되게 한다. 대신 그 필터보다 앞이나 체인 밖에서 난 예외는 이 경로를 타지 않아 따로 다뤄야 한다.',
 '## 핵심
- `ExceptionTranslationFilter`가 뒤쪽 필터와 애플리케이션에서 던진 `AuthenticationException`·`AccessDeniedException`을 HTTP 응답으로 바꾼다.
- 사용자가 인증되지 않았거나 `AuthenticationException`이면 "인증 시작"으로 간다. `SecurityContextHolder`를 비우고, 요청을 `RequestCache`에 저장한 뒤, `AuthenticationEntryPoint`로 자격 증명을 요구한다.
- 인증은 됐는데 `AccessDeniedException`이면 `AccessDeniedHandler`가 처리한다.
- `AuthorizationFilter`나 메서드 보안(`@PreAuthorize`)이 던진 예외도 여기서 잡힌다.

## 주의
- 401(인증 필요)과 403(권한 없음)은 섞어 쓰기 쉽다. 보통 API는 EntryPoint에서 401, AccessDeniedHandler에서 403을 돌려주게 나눈다.
- 로그인하지 않은 사용자가 보호된 URL에 오면 `AccessDeniedException`이 나도 AccessDeniedHandler가 아니라 EntryPoint로 간다. 403 응답을 고치려고 Handler만 바꾸면 이 경우가 바뀌지 않는다.
- `ExceptionTranslationFilter`는 자기가 호출한 나머지 체인에서 나온 예외를 잡는다. 그보다 앞에 둔 JWT 필터에서 예외를 던지면 이 흐름으로 처리되는지 따로 확인한다.',
 '로그인이 필요한 API를 로그인 없이 부르거나, 일반 사용자가 관리자 API를 부르면 서버는 "안 돼요"라고 답해야 해요. 이때 어떤 모양으로 답할지 정하는 부품이 둘 있어요.

회사 건물을 떠올려 보세요. 출입증이 아예 없는 사람은 안내 데스크로 보내 "먼저 출입증을 받아 오세요"라고 해요. 출입증은 있지만 임원 층에 가려는 직원은 경비가 "이 층은 권한이 없어요"라고 막아요. 앞의 안내 데스크가 `AuthenticationEntryPoint`, 뒤의 경비가 `AccessDeniedHandler`예요.

## 용어
- **인증**: "누구인지" 확인하는 일이에요. 실패하면 보통 401로 답해요.
- **인가**: "이 일을 해도 되는지" 확인하는 일이에요. 실패하면 보통 403으로 답해요.
- **예외**: 프로그램이 "문제가 생겼다"고 알리는 신호예요.

프론트엔드가 401을 받으면 로그인 화면으로, 403을 받으면 "권한 없음" 안내로 보내는 경우가 많아요. 그래서 둘이 뒤섞이면 화면이 엉뚱하게 움직여요. AI가 만든 보안 설정에서 이 두 이름을 보면 각각 어떤 상태 코드를 돌려주는지 확인해 보세요.', '## 핵심
`ExceptionTranslationFilter`는 보안 필터 중 하나로, 기본 필터 순서에서 `AnonymousAuthenticationFilter` 뒤, `AuthorizationFilter` 앞에 있다. 하는 일은 `try`로 나머지 체인(`filterChain.doFilter`)을 호출하고, 그 안에서 보안 예외가 나오면 응답으로 바꾸는 것이다.

## 순서
1. 나머지 필터와 컨트롤러를 호출한다. 예외가 없으면 아무것도 하지 않는다.
2. 예외가 `AuthenticationException`이거나 사용자가 인증되지 않았으면 "인증 시작"을 한다. `SecurityContextHolder`를 비우고, 인증 성공 뒤 다시 보낼 수 있게 요청을 `RequestCache`에 저장하고, `AuthenticationEntryPoint`로 자격 증명을 요구한다(로그인 페이지로 보내거나 `WWW-Authenticate` 헤더를 보냄).
3. 그 밖의 `AccessDeniedException`이면 `AccessDeniedHandler`를 호출한다.

인증 여부를 먼저 보는 순서는 "아직 누구인지 모르는 사람"에게는 권한 없음보다 인증을 요구하는 편이 맞다는 판단으로 이해하면 된다.

## 주의
- 요청 저장이 필요 없는 API 서버라면 `NullRequestCache`로 저장을 끌 수 있다.
- 기본 응답에는 거부 이유가 없다. 401·403이 나면 스프링 시큐리티 로그를 먼저 본다.
- 예외를 던지는 필터는 `ExceptionTranslationFilter`보다 뒤에 있어야 이 처리를 받는다. 커스텀 필터 위치는 `addFilterBefore`·`addFilterAfter`로 정한다.', '인증·인가 실패를 `ExceptionTranslationFilter` 한 곳에서 번역하는 설계 덕분에 `AuthorizationFilter`와 메서드 보안은 예외만 던지면 되고, 응답 형식은 EntryPoint와 Handler 두 지점에서만 정한다. 컨트롤러가 보안 실패를 알 필요가 없다는 것이 얻는 점이다.

포기하는 것은 범위다. 이 필터는 자기가 감싼 `doFilter` 호출 안에서 나온 예외만 다룬다. 기본 순서에서 이 필터보다 앞에 있는 필터가 던진 예외는 이 경로 밖에 있다. JWT 필터를 인증 필터 근처(앞쪽)에 두는 흔한 구성에서는, 토큰 오류 때 필터가 직접 응답을 쓸지 예외를 던질지 정해 두고 실제 응답을 테스트로 확인한다.

또 하나의 선택은 요청 저장이다. 기본 `HttpSessionRequestCache`는 인증 시작 때 원래 요청을 세션에 저장해 로그인 뒤 되돌려 준다. 화면 로그인에는 편하지만, 무상태 API에는 필요 없는 세션 사용이 될 수 있어 `NullRequestCache`로 바꾸는 선택지가 있다.

필터를 `@Component`로 등록하면 서블릿 컨테이너와 스프링 시큐리티가 한 번씩, 다른 순서로 호출할 수 있다. 이 경우 `FilterRegistrationBean`의 `setEnabled(false)`로 컨테이너 등록을 끈다.',
 'import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.savedrequest.NullRequestCache;

@Configuration
class SecurityConfig {

    // 인증 없음·인증 실패 → 401
    @Bean
    AuthenticationEntryPoint jsonEntryPoint() {
        return (request, response, ex) ->
                writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED");
    }

    // 인증은 됐지만 권한 없음 → 403
    @Bean
    AccessDeniedHandler jsonAccessDeniedHandler() {
        return (request, response, ex) ->
                writeError(response, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN");
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, AuthenticationEntryPoint entryPoint,
            AccessDeniedHandler deniedHandler) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .requestCache(cache -> cache.requestCache(new NullRequestCache())) // API: 요청 저장 안 함
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler));
        return http.build();
    }

    private static void writeError(HttpServletResponse response, int status, String code)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\\"code\\":\\"" + code + "\\"}");
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/architecture.html'),

-- data/seed/concepts/security/jwt.md
('JWT 기반 인증', 'security', 'SENIOR',
 'JWT는 클레임 집합(JWT Claims Set)을 JSON 객체로 표현하고 JWS(서명·MAC)나 JWE(암호화) 구조에 담아, 마침표로 구분한 base64url 부분들로 주고받는 토큰 형식이다. 발급자·대상·만료 같은 정보를 압축된 문자열로 전달하려고 쓴다.',
 'JWT는 "누가 발급했고, 누구 것이고, 언제까지 쓸 수 있는지"를 적은 쪽지에 위조 방지 도장을 찍어 둔 출입증 같은 거예요. 마침표로 나뉜 긴 문자열 모양으로 주고받아요.', 'JWT는 JOSE Header와 `iss`·`sub`·`aud`·`exp` 등을 담은 JWT Claims Set을 base64url로 인코딩한 부분들을 마침표로 이어 붙인 문자열이다. 헤더가 JWS용이면 클레임이 서명되거나 MAC되고, JWE용이면 암호화된다.', 'RFC 7519는 클레임 이름을 짧게 두어 표현을 압축(compact)하는 데 집중하고, 어떤 클레임을 필수로 할지는 애플리케이션이 정하게 남겨 둔다. 범용성을 얻은 대신 `aud`·`exp` 확인과 키 신뢰 같은 검증 규칙은 쓰는 쪽이 직접 챙겨야 한다.',
 '## 핵심
- JWT는 JOSE Header와 JWT Claims Set으로 이루어지고, JOSE Header는 클레임 집합에 어떤 암호 연산을 적용했는지 나타낸다.
- JWT는 마침표(`.`)로 구분한 URL-safe 부분들의 나열이고, 각 부분은 base64url로 인코딩한 값이다.
- 등록 클레임은 `iss`(발급자)·`sub`(주체)·`aud`(대상)·`exp`(만료 시각)·`nbf`(이 시각 전 사용 금지)·`iat`(발급 시각)·`jti`(토큰 식별자)이고, 모두 쓸지 말지 고를 수 있는 선택 사항(OPTIONAL)이다.
- `exp`·`nbf`·`iat` 값은 NumericDate, 곧 1970-01-01T00:00:00Z UTC부터 센 초 수다.

## 주의
- 현재 시각이 `exp`보다 앞서야 토큰을 받아들일 수 있다. 시계 차이(clock skew)를 감안해 몇 분 이내의 작은 여유(leeway)를 둘 수 있다.
- `aud`가 있는데 처리하는 쪽을 나타내는 값이 그 안에 없으면 토큰을 거부해야 한다.
- `alg`가 `none`인 Unsecured JWT는 서명 값이 빈 문자열이다. 암호로 보호되지 않은 JWT 내용은 신뢰 판단(trust decision)의 근거로 쓰지 않는다.',
 '축제장 입구에서 팔찌를 받는다고 해 볼게요. 팔찌에는 "어느 본부가 발급했는지", "누구 것인지", "언제까지 유효한지"가 적혀 있고, 위조를 막는 도장이 찍혀 있어요. JWT가 이 팔찌이고, 적힌 항목이 클레임, 도장이 서명이에요.

## 용어
- **클레임**: 토큰에 담긴 정보 한 조각이에요. 이름과 값의 쌍으로 적어요.
- **JWT Claims Set**: 클레임들을 모아 둔 JSON 객체예요.
- **JOSE Header**: 이 토큰에 서명을 했는지, 암호화를 했는지 같은 처리 방식을 적어 둔 부분이에요.
- **base64url**: JWT의 각 부분을 URL에 넣어도 안전한 글자로 바꾸는 인코딩이에요.
- **`exp`**: 이 시각부터는 토큰을 받아 주면 안 되는 만료 시각이에요.

## 언제 보게 되나
AI가 만든 로그인 코드에서 마침표로 나뉜 긴 문자열이 요청과 함께 오가면 JWT일 가능성이 커요. 처음에는 그 안의 `exp`(만료)와 `iss`(발급자)가 어떻게 쓰이는지부터 살펴보세요.', '## 핵심
- JOSE Header가 JWS용이면 JWT Claims Set이 JWS Payload가 되어 서명이나 MAC이 붙고, JWE용이면 Claims Set이 JWE로 암호화된다.
- `iss`는 토큰을 발급한 주체(principal)를, `sub`는 토큰이 말하는 대상 주체를 나타내며 둘 다 대소문자를 구분하는(case-sensitive) StringOrURI 값이다. `sub`는 발급자 안에서 고유하거나 전역에서 고유해야 한다. `aud`는 보통 문자열 배열이고, 대상이 하나면 문자열 하나로 써도 된다.
- `jti`는 토큰마다 겹치지 않게 붙이는 고유 식별자(unique identifier)로, 같은 JWT가 다시 쓰이는 재전송(replay)을 막는 데 쓸 수 있다.
- `iat`는 발급 시각이라 토큰의 나이(age), 곧 발급 뒤 얼마나 지났는지 판단하는 데 쓸 수 있다.

## 순서
1. 마침표로 나뉜 부분 중 JOSE Header를 base64url로 풀어 JWS인지 JWE인지, 어떤 연산이 적용됐는지 본다.
2. 서명(또는 MAC)이나 암호화를 확인한다. 이때 쓰는 키는 토큰의 발급자(`iss`)가 통제하는 키임을 확인할 수 있어야 한다.
3. 그다음 Claims Set에서 `nbf`·`exp`로 지금 처리해도 되는 시간인지, `aud`로 내가 대상인지를 확인한다.

JWT 내용은 암호로 보호되고 판단에 필요한 맥락과 묶이기 전까지는 신뢰 판단에 쓸 수 없다. 그래서 클레임을 읽고 판단하기 전에 보호 여부부터 확인한다.

## 주의
- `nbf`는 그 시각 "전"에는 받아들이면 안 되는 시각이라, 현재 시각이 `nbf`와 같거나 그 뒤여야 한다.
- 직접 만든 클레임 이름은 레지스트리에 등록하거나 충돌에 강한 이름으로 지어 공개 클레임으로 쓴다. 발급자와 수신자가 합의한 비공개 클레임으로 쓸 수도 있다.', '## 설계 의도
등록 클레임은 모두 선택 사항이고 RFC는 쓸모 있는 클레임의 출발점만 준다. 어떤 클레임이 필수인지는 JWT를 쓰는 애플리케이션(application)이 정하고, 클레임 처리(processing) 방식도 대개 애플리케이션마다 다르다. 이름이 세 글자로 짧은 것도 표현을 압축하려는 목표 때문이다.

## 다른 선택지
- 클레임을 서명만 할지(JWS) 암호화할지(JWE) 고를 수 있고, JWT를 다른 JWS나 JWE로 한 번 더 감싸 Nested JWT를 만들 수도 있다.
- 암호화된 JWT에서 복호화 전에 `iss`·`sub`·`aud`를 봐야 한다면 이 클레임을 헤더 파라미터로 복제할 수 있다. 받는 쪽은 복제된 값이 Claims Set의 값과 같은지 확인해야 한다.
- JWT를 담은 바깥 구조에 서명하는 식으로 다른 수단이 보호를 맡는다면 서명·암호화 없이 `alg`가 `none`인 Unsecured JWT를 쓸 수 있다.

## 위험
- Unsecured JWT는 서명 값이 빈 문자열이라 내용이 보호되지 않는다. 바깥 보호 수단이 없는 경로에서 `alg: none` 토큰을 받아 주면, 보호되지 않은 내용으로 신뢰 판단을 하는 셈이다.
- 비대칭 개인 키와 대칭 비밀 키를 지키는 일은 JWT를 다루는 쪽이 풀어야 할 보안 문제다.
- 발급자가 여럿이면 `jti` 값이 발급자 사이에서도 겹치지 않게 해야 한다.',
 '// 요청
GET /api/users/me
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIiwicm9sZSI6IlVTRVIiLCJleHAiOjE3OTk5OTk5OTl9.서명

// 필터에서 검증
String token = resolveBearer(request);
if (token != null && jwtTokenProvider.isValid(token)) {
    long userId = jwtTokenProvider.getUserId(token);
    Authentication auth = new UsernamePasswordAuthenticationToken(
            new AuthUser(userId), null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
    SecurityContextHolder.getContext().setAuthentication(auth);
}',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc7519'),

-- data/seed/concepts/security/method-security.md
('메서드 보안 (@PreAuthorize)', 'security', 'JUNIOR',
 '메서드 보안은 URL 규칙 대신 서비스·컨트롤러 메서드에 @PreAuthorize를 붙여 호출 직전에 권한을 검사한다. SpEL 식으로 역할뿐 아니라 파라미터 값까지 조건으로 쓸 수 있다.',
 '건물 입구 경비원 말고, 중요한 방 문 앞마다 따로 서 있는 경비원이에요. 메서드 위에 "관리자만" 같은 표시를 붙이면, 그 메서드가 실행되기 직전에 자격을 확인해요.', '`@EnableMethodSecurity`를 켜면 `@PreAuthorize`·`@PostAuthorize` 등이 동작한다. `@PreAuthorize`는 메서드 호출 전에, `@PostAuthorize`는 `returnObject`를 돌려주기 직전에 SpEL 식을 평가한다.', '메서드 보안은 인가 규칙을 URL이 아니라 호출 지점에 붙여, 진입 경로와 상관없이 같은 규칙을 지키게 한다. 대신 규칙이 코드 곳곳에 흩어지고 SpEL 문자열이라 컴파일 검사를 받지 못한다.',
 '## 핵심
- `@EnableMethodSecurity`로 켠다. (예전 `@EnableGlobalMethodSecurity`는 사용 중단되었다.)
- `@PreAuthorize("hasRole(''ADMIN'')")`: 관리자만 호출할 수 있다.
- `@PreAuthorize("#userId == authentication.principal.id")`: 파라미터와 로그인 사용자를 비교한다.
- 실패하면 `AccessDeniedException` → 403.

## URL 규칙과 비교
- URL 규칙(`requestMatchers("/api/admin/**").hasRole("ADMIN")`)은 한눈에 보이고 경로 단위로 막는다.
- 메서드 보안은 같은 서비스가 여러 경로에서 불려도 한곳에서 지킨다.
- 소유자 확인(내 글만 수정)처럼 DB 조회가 필요한 검사는 Service 코드나 커스텀 빈 호출(`@bean.check(...)`)로 하기도 한다.

## 주의
- 프록시 방식이라 같은 클래스 내부 호출에는 적용되지 않는다.
- SpEL은 문자열이라 오타를 컴파일 때 잡지 못할 수 있다. 테스트로 확인한다.',
 '박물관을 떠올려 보세요. 입구에서 표를 확인하는 경비원(URL 규칙)이 있지만, 귀중품 보관실 문 앞에는 "직원만 출입"이라는 경비원이 따로 있어요. 어느 복도로 돌아오든 그 방에 들어가려면 결국 문 앞 경비원을 지나야 하죠. 메서드 보안이 그 문 앞 경비원이에요.

## 용어
- **메서드 보안**: 클래스의 메서드 하나하나에 권한 조건을 붙이는 방식이에요.
- **`@PreAuthorize`**: "실행하기 전에 이 조건을 확인해"라는 표시예요.
- **`@PostAuthorize`**: "실행한 뒤 결과를 돌려주기 전에 확인해"라는 표시예요. 결과가 내 것인지 볼 때 써요.
- **SpEL**: `hasRole(''ADMIN'')`처럼 따옴표 안에 쓰는 스프링의 작은 조건식 언어예요.

AI가 만든 서비스 클래스에서 메서드 위에 `@PreAuthorize(...)`가 보이면 이 기능이에요. 권한이 없으면 메서드가 아예 실행되지 않고 접근 거부 오류가 나요.', '## 핵심
- `@EnableMethodSecurity`는 네 어노테이션의 advisor를 기본으로 등록하므로 따로 켤 것이 없다. 예전 `@EnableGlobalMethodSecurity`를 쓰고 있다면 옮긴다.
- `@PreAuthorize("hasAuthority(''db'') and hasRole(''ADMIN'')")`처럼 조건을 조합하고, `@authz.decide()`처럼 빈 메서드를 부를 수 있다.
- 파라미터는 `#이름`으로 참조한다. `@Param("n")`을 붙이면 `#n == authentication.name`처럼 쓴다.
- `@PreAuthorize`는 클래스·인터페이스 수준에 둘 수 있고, `@IsAdmin` 같은 메타 어노테이션으로 묶을 수 있다.

## 순서
1. 메서드 호출이 들어오면 인가 매니저가 `MethodSecurityExpressionHandler`로 SpEL 식을 파싱한다.
2. `Supplier<Authentication>`과 `MethodInvocation`을 담은 `MethodSecurityExpressionRoot`로 평가 컨텍스트를 만든다.
3. `@PreAuthorize`가 통과하면 메서드를 실행한다. 실패하면 `AccessDeniedException`이 난다.
4. `@PostAuthorize`가 있으면 `returnObject`로 결과를 검사한 뒤 돌려준다.

`Authentication`을 Supplier로 받는 이유는 실제로 필요할 때까지 조회를 미루기 위해서다. 이 지연 조회는 `@EnableMethodSecurity`를 쓸 때 자동으로 적용된다.

## 주의
- 테스트는 `@WithMockUser(roles="ADMIN")`으로 통과를, 다른 역할로 `AccessDeniedException`을 함께 확인한다.', '## 설계 의도
`@PreAuthorize` 같은 SpEL 어노테이션을 쓰면 스프링 시큐리티가 알맞은 `AuthorizationManager`를 만들어 준다. 즉 메서드 보안도 요청 인가와 같은 `AuthorizationManager` 모델 위에 있다. 어노테이션은 편의 계층이고, 필요하면 그 아래를 직접 다룰 수 있다.

## 다른 선택지
- `@EnableMethodSecurity(prePostEnabled = false)`로 기본 advisor를 끄고, `AuthorizationManagerBeforeMethodInterceptor.preAuthorize(...)`로 직접 만든 매니저를 등록할 수 있다.
- 어노테이션 없이 AspectJ 포인트컷(`execution(* com.mycompany.*Service.*(..))`)에 `hasRole("USER")`를 걸어 서비스 전체를 한 번에 보호할 수 있다. 규칙이 한곳에 모이지만 메서드를 읽어서는 규칙이 보이지 않는다.
- `AuthorizationManagerFactory`를 구현하면 `hasRole`이 만드는 매니저 자체를 바꿀 수 있다. 예를 들어 모든 역할 검사에 ADMIN 허용을 더한다.
- `@AuthorizeReturnObject`는 반환 객체의 메서드에도 인가를 이어 붙인다.

## 위험
- `@PostAuthorize`는 메서드를 실행한 뒤 결과를 막는다. 실행 자체가 부수 효과를 남기는 메서드에는 맞지 않는다.
- 메타 어노테이션 템플릿(`hasRole(''{value}'')`)은 편하지만, 값이 식 안에 그대로 들어가므로 호출부에서 넘기는 문자열을 정해 둔 값으로만 쓴다.',
 '@Configuration
@EnableMethodSecurity
public class MethodSecurityConfig { }

@Service
public class AdminConceptService {

    @PreAuthorize("hasRole(''ADMIN'')")
    public void publish(long conceptId) {
        conceptMapper.updateStatus(conceptId, Status.PUBLISHED);
    }
}

@PreAuthorize("#userId == authentication.principal.id")
public ProfileResponse getMyProfile(long userId) { ... }',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/authorization/method-security.html'),

-- data/seed/concepts/security/oauth2-login.md
('OAuth2 소셜 로그인', 'security', 'SENIOR',
 'OAuth2 로그인은 구글·깃허브·카카오 같은 외부 서비스가 사용자를 인증하고, 우리 서버는 그 결과(사용자 정보)를 받아 로그인 처리하는 방식이다. 그래서 우리 서버가 사용자 비밀번호를 직접 받을 필요가 없다.',
 '우리 서비스가 직접 회원증을 만들지 않고, 구글 같은 큰 회사가 "이 사람 우리 회원 맞아요"라고 확인해 준 결과를 믿고 들여보내는 방식이에요. 사용자는 이미 있는 계정으로 바로 로그인할 수 있어요.', '`spring.security.oauth2.client.registration.[registrationId]`에 client-id·client-secret을 적으면 스프링 부트가 `ClientRegistration`을 만들고, `oauth2Login()`이 `/login/oauth2/code/{registrationId}`로 돌아오는 흐름을 처리한다.', 'OAuth 2.0 로그인은 인증을 외부 제공자에 위임해 비밀번호 관리를 덜어 내는 대신, 제공자 설정(엔드포인트·redirect URI·프록시 환경)을 정확히 맞추는 책임을 진다. 스프링은 흔한 제공자의 기본값으로 그 부담을 줄인다.',
 '## 핵심
- 흐름(Authorization Code): 로그인 버튼 → 제공자 로그인·동의 화면 → 우리 서버 콜백으로 인가 코드 전달 → 서버가 코드를 토큰으로 교환 → 사용자 정보 조회 → 우리 회원과 연결.
- 스프링 시큐리티는 `spring-boot-starter-oauth2-client` + `spring.security.oauth2.client.registration.*` 설정 + `oauth2Login()`으로 이 흐름을 처리한다.
- 구글·깃허브 등은 제공자 정보가 내장되어 있다. 카카오·네이버는 `provider` 설정을 직접 적는다.
- `OAuth2UserService`는 제공자에게서 사용자 정보를 받아 오는 단계다. 처음 로그인한 사용자를 우리 DB에 저장하거나 기존 계정과 연결하는 코드는 보통 이 단계나 로그인 성공 처리에 직접 둔다.

## 주의
- client secret은 환경변수로 받고, 저장소에는 커밋하지 않기를 권한다.
- 제공자 콘솔에 등록한 Redirect URI와 서버 설정이 정확히 같아야 한다.
- SPA + JWT 구조라면 로그인 성공 뒤 우리 토큰을 발급해 프론트로 넘기는 단계를 직접 구현해야 한다. 토큰을 URL 쿼리로 넘기면 기록에 남으므로 쿠키 등 다른 방법을 고려한다.
- 이메일이 같다는 이유만으로 기존 계정과 자동 연결하는 것은 피하고, 제공자가 이메일을 검증했는지 확인한 뒤 연결하기를 권한다.',
 '호텔 체크인을 떠올려 보세요. 호텔이 손님 신분을 직접 조사하지 않고, 손님이 내민 여권(구글 계정)을 보고 "정부가 확인한 사람이니 믿자" 하고 방 열쇠를 줘요. 우리 서버는 호텔, 구글은 여권을 발급한 정부 역할이에요.

## 용어
- **OAuth 2.0 로그인**: 외부 서비스 계정으로 우리 서비스에 로그인하는 방식이에요.
- **Client ID·Client Secret**: 외부 서비스에 우리 앱을 등록하면 받는 아이디와 비밀 값이에요. 비밀 값은 남에게 보이면 안 돼요.
- **Redirect URI**: 사용자가 외부 서비스에서 로그인하고 동의한 뒤 다시 돌아올 우리 서비스 주소예요.
- **동의 화면**: "이 앱이 내 이메일을 보도록 허락할까요?"라고 묻는 외부 서비스의 화면이에요.

"구글로 로그인" 버튼이 있는 서비스를 만들 때 이 개념을 만나요. AI가 만든 설정 파일에 `oauth2.client.registration`이 보이면, 외부 서비스 콘솔에 등록한 주소와 값이 서로 맞는지부터 확인해 보세요.', '## 핵심
- 기본 redirect URI 템플릿은 `{baseUrl}/login/oauth2/code/{registrationId}`다. 로컬 구글 예시라면 제공자 콘솔의 허용 redirect URI에 `localhost:8080/login/oauth2/code/google`을 넣는다.
- `registrationId`는 `ClientRegistration`의 고유 식별자다. 구글처럼 기본값이 있는 제공자는 client-id·client-secret만 있으면 된다.
- 등록 이름을 `google-login`처럼 바꾸고 싶으면 `provider: google`을 적어 기본값을 그대로 쓴다.
- 기본값이 없는 제공자는 `spring.security.oauth2.client.provider.[providerId]`에 `authorization-uri`·`token-uri`·`user-info-uri`·`user-name-attribute`·`jwk-set-uri`를 직접 적는다.

## 순서
1. 앱을 실행해 보호된 페이지에 가면 자동 생성된 로그인 페이지로 이동하고, 제공자 링크가 보인다.
2. 링크를 누르면 제공자에서 인증하고 동의 화면에서 접근을 허락한다.
3. 브라우저가 redirect URI로 돌아온다.
4. 스프링 시큐리티가 등록된 제공자 정보로 로그인을 마무리한다.

3단계의 주소가 콘솔 등록값과 다르면 제공자가 돌려보내지 않으므로, 등록값과 템플릿을 반드시 맞춘다.

## 주의
- 프록시 서버 뒤에서 실행하면 `{baseUrl}`이 달라질 수 있다. 문서의 프록시 서버 설정을 확인한다.', '## 설계 의도
제공자마다 `authorization-uri`·`token-uri`·`user-info-uri`는 자주 바뀌지 않는다. 그래서 스프링은 `CommonOAuth2Provider` 같은 기본값을 제공해 필요한 설정을 최소화했다. 표준 제공자라면 `issuer-uri`만 주고 OpenID Connect 설정 엔드포인트나 인가 서버 메타데이터 엔드포인트로 나머지를 발견하게 할 수도 있다.

## 다른 선택지
- 스프링 부트 자동 구성(`OAuth2ClientAutoConfiguration`)을 덮어쓰려면 `ClientRegistrationRepository` 빈(예: `InMemoryClientRegistrationRepository`)을 직접 등록하거나 `oauth2Login()`이 있는 `SecurityFilterChain`을 정의한다.
- 스프링 부트 없이 쓰면 `OAuth2AuthorizedClientService`와 `OAuth2AuthorizedClientRepository` 빈까지 직접 구성해야 한다.

## 고르는 기준
설정 속성 방식은 간결하고 환경별로 값을 바꾸기 쉬운 편이다. 자바 설정 방식은 `ClientRegistration.withRegistrationId(...)`로 인증 방식(`CLIENT_SECRET_BASIC`)·grant type(`AUTHORIZATION_CODE`)·scope까지 코드에서 명시적으로 드러낸다.

## 위험
- client-secret은 코드나 설정 파일에 그대로 두지 않기를 권한다. 문서 예시 값은 자리표시일 뿐이므로 실제 값은 환경변수로 넣는다.
- `user-name-attribute`는 사용자 정보에서 사용자 이름(식별자)으로 쓸 속성을 정한다. 제공자의 식별자 속성(예: `sub`)을 확인하고 정한다.',
 '# application.yml
spring:
  security:
    oauth2:
      client:
        registration:
          github:
            client-id: ${GITHUB_CLIENT_ID}
            client-secret: ${GITHUB_CLIENT_SECRET}
            scope: read:user, user:email

@Bean
SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login/**").permitAll()
                .anyRequest().authenticated())
        .oauth2Login(oauth -> oauth
                .userInfoEndpoint(info -> info.userService(customOAuth2UserService))
                .successHandler(oauth2SuccessHandler));     // 여기서 우리 JWT 발급
    return http.build();
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/oauth2/login/core.html'),

-- data/seed/concepts/security/password-encoder.md
('비밀번호 해싱 (PasswordEncoder)', 'security', 'BEGINNER',
 '비밀번호는 원문이나 되돌릴 수 있는 암호문으로 저장하지 않고, BCrypt 같은 느린 단방향 해시로 저장한다. 로그인 시에는 입력값을 같은 방식으로 비교한다.',
 '비밀번호를 그대로 적어 두지 않고, 다시는 원래대로 되돌릴 수 없게 갈아서 저장하는 방법이에요. 로그인할 때는 입력한 비밀번호도 똑같이 갈아 본 뒤 결과가 맞는지 비교해요.', '`PasswordEncoder`는 비밀번호를 단방향으로 변환한다. 가입 때 `encode(raw)`로 저장하고, 로그인 때 `matches(raw, encoded)`로 비교한다. 기본 구성은 `PasswordEncoderFactories.createDelegatingPasswordEncoder()`다.', '스프링 시큐리티는 일부러 느린 적응형 단방향 함수를 쓰고, `{id}` 접두어로 알고리즘을 기록해 나중에 알고리즘을 바꿀 수 있게 했다. 대신 인증마다 CPU 비용을 치르고, 그 비용 차이가 정보 누출로 이어지지 않게 설계해야 한다.',
 '## 핵심
- `PasswordEncoder.encode()`로 저장하고 `matches(원문, 해시)`로 비교한다. 해시를 다시 원문으로 바꾸지 않는다.
- BCrypt는 매번 다른 salt를 섞으므로 같은 비밀번호도 해시값이 다르다. 그래서 문자열 `equals`로 비교하면 안 된다.
- 일부러 느리게 만들어 무차별 대입 공격 비용을 높인다.

## 주의
- MD5·SHA-256 한 번 적용은 너무 빨라서 비밀번호 저장에 부적합하다.
- 로그·응답·예외 메시지에 비밀번호가 찍히지 않게 한다.',
 '믹서기에 과일을 갈면 다시 원래 사과로 되돌릴 수 없죠. 그래도 같은 사과를 같은 방법으로 갈면 비슷한 주스가 나오는지 비교해 볼 수는 있어요. 비밀번호 해싱이 그런 거예요. 서버는 갈아 둔 결과만 보관하고, 원래 비밀번호는 저장하지 않아요.

## 용어
- **해시**: 값을 일정한 규칙으로 바꾼 결과예요. 원래 값으로 되돌리기 어렵게 만들어요.
- **단방향**: 바꾸기는 쉽지만 되돌리기는 사실상 불가능하다는 뜻이에요.
- **솔트(salt)**: 해시할 때 섞는 무작위 값이에요. 같은 비밀번호라도 결과가 달라지게 해요.
- **레인보우 테이블**: 공격자가 미리 많은 비밀번호의 해시를 계산해 둔 거대한 표예요.

회원가입과 로그인 기능을 만들면 반드시 쓰게 돼요. AI가 만든 코드에서 비밀번호를 그대로 DB에 넣거나 `equals`로 비교하고 있다면 꼭 고쳐야 할 부분이에요.', '## 핵심
- `PasswordEncoder`는 단방향 변환이라, DB 접속 정보처럼 원래 값으로 되돌려야 하는 자격 증명 저장에는 맞지 않는다. 사용자가 입력한 비밀번호와 비교할 값을 저장하는 용도다.
- `DelegatingPasswordEncoder`는 저장값 앞에 `{bcrypt}` 같은 `{id}`를 붙인다. 생성자에 넘긴 `idForEncode`가 새로 저장할 때 쓸 인코더를 정한다.
- BCrypt는 솔트 생성이 내장되어 있어 레인보우 테이블 공격에 강하다. `new BCryptPasswordEncoder(16)`처럼 강도를 정할 수 있다.
- Argon2·PBKDF2·SCrypt 인코더도 `defaultsForSpringSecurity_v5_8()` 같은 기본값 메서드로 만들 수 있다.

## 순서
1. 가입 요청이 오면 `encode`가 `idForEncode` 인코더로 해시를 만들고 `{bcrypt}...` 형태로 돌려준다.
2. 이 문자열 전체를 DB에 저장한다.
3. 로그인 때 `matches(입력값, 저장값)`을 부르면 저장값의 `{id}`를 읽어 맞는 인코더에 비교를 맡긴다.

접두어를 저장값에 함께 두기 때문에 비교 단계에서 어떤 알고리즘으로 만든 해시인지 따로 기억할 필요가 없다.

## 주의
- 접두어가 없거나 등록되지 않은 id(null 포함)면 `matches`가 `IllegalArgumentException`("There is no PasswordEncoder mapped for the id \\"null\\"")을 던진다. 기존 해시를 옮길 때 자주 만난다.', '## 설계 의도
과거에는 SHA-256 같은 단방향 해시로 저장했지만 공격자는 레인보우 테이블로 대응했다. 그래서 일부러 CPU를 많이 쓰는 적응형 함수를 쓴다. `DelegatingPasswordEncoder`는 알고리즘 기록을 저장값에 넣어, 새 비밀번호는 새 알고리즘으로 저장하면서 기존 해시도 계속 검증하게 해 준다.

## 다른 선택지
- 접두어 없는 기존 해시를 받아야 하면 `setDefaultPasswordEncoderForMatches(...)`로 id가 없을 때 쓸 인코더를 정한다.
- Password4j 기반 인코더(`BcryptPassword4jPasswordEncoder`, `Argon2Password4jPasswordEncoder` 등)는 `BcryptFunction.getInstance(12)`처럼 함수 객체로 파라미터를 직접 준다.
- 인코더 맵에는 `noop`·`sha256` 같은 항목도 있지만, 기존 데이터 호환용으로 보고 새 저장에는 쓰지 않는 편이 안전하다.

## 위험
`matches` 한 번은 일정한 시간이 걸리도록 만들어졌다. 그런데 호출하는 코드가 "사용자가 없으면 `matches`를 건너뛰는" 식이면, 느린 해시 때문에 응답 시간 차이가 생겨 공격자가 존재하는 사용자 이름을 가려낼 수 있다(사용자 이름 열거 공격). `DaoAuthenticationProvider`는 사용자가 없어도 더미 해시로 `matches`를 불러 이 차이를 없앤다. 로그인 로직을 직접 짤 때도 같은 원칙을 지킨다.',
 '@Service
public class AuthService {
    private final PasswordEncoder passwordEncoder;

    public void signup(SignupRequest req) {
        String hash = passwordEncoder.encode(req.password());
        userMapper.insert(req.email(), hash, req.nickname());
    }

    public User login(String email, String rawPassword) {
        User user = userMapper.findByEmail(email);
        if (user == null || !passwordEncoder.matches(rawPassword, user.passwordHash())) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        return user;
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html'),

-- data/seed/concepts/security/security-filter-chain.md
('SecurityFilterChain', 'security', 'JUNIOR',
 '스프링 시큐리티는 요청이 컨트롤러에 닿기 전에 여러 보안 필터를 순서대로 통과시킨다. SecurityFilterChain 빈으로 어떤 필터를 어떤 규칙으로 쓸지 설정한다.',
 '공항 보안 검색대처럼, 요청이 컨트롤러에 닿기 전에 여러 검사대를 차례로 지나게 하는 장치예요. 어떤 검사대를 어떤 순서로 둘지 정한 목록이 SecurityFilterChain이에요.', '`FilterChainProxy`는 요청마다 맞는 `SecurityFilterChain`을 골라 그 안의 보안 필터(`CsrfFilter`, `UsernamePasswordAuthenticationFilter`, `AuthorizationFilter` 등)를 정해진 순서로 실행한다. 체인은 `HttpSecurity`로 만들어 `@Bean`으로 등록한다.', '보안을 서블릿 컨테이너가 아니라 스프링 빈 안의 필터 체인으로 관리해 의존성 주입·요청 조건 매칭·체인 분리를 얻었다. 대신 필터 순서와 중복 등록 같은 함정을 개발자가 이해하고 있어야 한다.',
 '## 핵심
- `HttpSecurity`로 CSRF, 세션 정책, URL별 권한, 커스텀 필터 위치를 정한다.
- JWT 방식 API 서버는 보통 세션을 쓰지 않고(STATELESS), CSRF를 끄고, JWT 검증 필터를 `addFilterBefore`로 `UsernamePasswordAuthenticationFilter` 앞에 두는 구성을 많이 쓴다.
- 401·403 응답 형식은 `AuthenticationEntryPoint`, `AccessDeniedHandler`로 바꾼다.

## Security 6(Boot 3)에서 바뀐 점
- `WebSecurityConfigurerAdapter`를 상속해 `configure(HttpSecurity)`를 오버라이드하는 방식은 **제거되었다**. `SecurityFilterChain`을 `@Bean`으로 등록한다.
- `authorizeRequests` → `authorizeHttpRequests`, `antMatchers`·`mvcMatchers` → `requestMatchers`.
- `.and()`로 잇는 체인 대신 람다 DSL(`csrf(csrf -> csrf.disable())`)을 쓴다. 예전 방식은 사용 중단되었다.
- AI가 Boot 2 시절 예제를 내면 위 세 가지가 섞여 컴파일되지 않을 수 있다.

## 주의
- `permitAll` 경로 목록이 넓으면 보호해야 할 API까지 열릴 수 있으니 주의한다. 기본은 `authenticated()`로 두고 공개 경로만 연다.
- 규칙은 위에서부터 처음 맞는 것이 적용된다. `anyRequest()`는 마지막에 둔다.
- 세션 쿠키 기반 인증이라면 CSRF를 끄면 안 된다.',
 '공항을 떠올려 보세요. 탑승구에 가기 전에 신분증 확인, 짐 검사, 몸 검색을 차례로 지나요. 순서가 바뀌면 곤란하겠죠. 신분을 확인하기도 전에 "이 사람은 1등석 라운지 출입 가능"이라고 판단할 수는 없으니까요.

## 용어
- **필터(Filter)**: 요청이 컨트롤러로 가기 전에 잠깐 붙잡아 검사하거나 바꾸는 코드예요.
- **필터 체인**: 필터들을 순서대로 이어 놓은 줄이에요.
- **SecurityFilterChain**: 스프링 시큐리티가 쓰는 보안 필터들의 줄이에요. 어느 요청에 어떤 검사를 할지 정해요.
- **HttpSecurity**: 이 줄을 설정할 때 쓰는 도구예요. `csrf`, `formLogin` 같은 메서드로 필터를 켜고 꺼요.

AI가 만든 스프링 부트 프로젝트에 `SecurityConfig` 클래스가 있고 그 안에 `SecurityFilterChain`을 돌려주는 `@Bean` 메서드가 있다면, 이 서버의 보안 규칙이 거기 모여 있다는 뜻이에요.', '## 핵심
- `HttpSecurity`의 DSL 메서드가 필터를 추가한다. 예: `csrf()`는 `CsrfFilter`, `formLogin()`은 `UsernamePasswordAuthenticationFilter`, `authorizeHttpRequests()`는 `AuthorizationFilter`.
- 직접 만든 필터는 `addFilterBefore`·`addFilterAfter`·`addFilterAt`으로 기준 필터의 앞·뒤·같은 자리에 넣는다.
- 어떤 필터를 빼고 싶으면 `httpBasic(basic -> basic.disable())`처럼 DSL의 disable을 쓴다.
- 시작 로그에 "Will secure any request with [...]"로 실제 필터 목록이 찍힌다.

## 순서
1. 서블릿 컨테이너가 요청 URI 경로를 보고 필터와 서블릿(DispatcherServlet)으로 FilterChain을 만든다.
2. `DelegatingFilterProxy`가 스프링 빈인 `FilterChainProxy`에 일을 넘긴다.
3. `FilterChainProxy`가 등록된 `SecurityFilterChain` 중 처음 맞는 하나를 고른다.
4. 그 체인의 보안 필터가 정해진 순서대로 실행된다. 예를 들어 `CsrfFilter`가 앞쪽에서 먼저 돈다.

필터는 자기 뒤쪽 필터와 서블릿에만 영향을 주므로 순서가 매우 중요하다. 인증 필터가 인가 필터보다 먼저 와야 인가 단계가 누구인지 알 수 있다.

## 주의
- 커스텀 필터에 `@Component`를 붙이면 스프링 부트가 컨테이너에도 등록해, 컨테이너와 스프링 시큐리티에서 두 번, 다른 순서로 실행될 수 있다. `FilterRegistrationBean`의 enabled를 false로 둔다.
- `httpBasic()`을 켠 채 `addFilterAt(basic, BasicAuthenticationFilter.class)`를 하면 같은 종류 필터가 두 번 들어간다.', '## 설계 의도
서블릿 컨테이너는 스프링 빈을 모르고, 필터 등록은 컨테이너 시작 전에 끝나야 한다. `DelegatingFilterProxy`는 실제 필터 빈 조회를 늦춰 이 문제를 푼다. 그 뒤의 `FilterChainProxy`는 스프링 시큐리티 서블릿 지원의 출발점이라 문제를 추적할 때 디버그 지점으로 좋다.

## 다른 선택지
- 컨테이너 필터는 URL만으로 호출 여부를 정하지만, `FilterChainProxy`는 `RequestMatcher`로 `HttpServletRequest`의 무엇이든 기준으로 체인을 고를 수 있다.
- `SecurityFilterChain`을 여러 개 두면 `/api/**`와 나머지처럼 체인마다 따로 구성할 수 있다. 처음 맞는 체인 하나만 실행되므로 좁은 패턴의 체인을 앞에 둔다. 특정 요청을 무시하려고 필터가 0개인 체인을 둘 수도 있다.

## 위험
- 체인 순서를 잘못 두면 넓은 패턴의 체인이 먼저 잡아 다른 체인 규칙이 적용되지 않는다.
- 인증이 필요한 자원에 인증 없이 오면 `RequestCache`가 요청을 저장했다가 인증 뒤 다시 보낸다. 세션을 쓰지 않는 API라면 `NullRequestCache`로 저장하지 않게 할 수 있다. 보통 필터 순서를 다 알 필요는 없지만, 필요하면 `FilterOrderRegistration` 코드를 확인한다.',
 '@Bean
public SecurityFilterChain filterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter)
        throws Exception {
    http.csrf(csrf -> csrf.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .anyRequest().authenticated())
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
    return http.build();
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/architecture.html'),

-- data/seed/concepts/security/security-test.md
('보안 테스트 (@WithMockUser)', 'security', 'JUNIOR',
 '@WithMockUser는 테스트 메서드가 실행되기 전에 가짜 로그인 사용자를 SecurityContext에 넣는다. 실제 회원이나 토큰 없이 권한별 동작(허용·거부)을 시험할 수 있다.',
 '연극 리허설에서 배우에게 "오늘은 관리자 역할"이라는 이름표를 붙여 주는 것과 같아요. @WithMockUser는 진짜 로그인 없이 테스트 동안만 가짜 사용자로 행동하게 해요.', '@WithMockUser(username, roles, authorities)는 beforeTestMethod 시점에 UsernamePasswordAuthenticationToken을 SecurityContext에 넣는다. @WithAnonymousUser·@WithUserDetails·@WithSecurityContext로 사용자 종류를 바꾼다.', '테스트용 SecurityContext를 애너테이션으로 선언해 인증 절차와 권한 검증을 떼어 놓는다. 빠르고 읽기 쉬운 대신 실제 토큰 검증 경로는 건너뛰므로, 그 경로는 요청에 직접 인증을 넣는 테스트로 따로 확인한다.',
 '## 핵심
- 기본 사용자는 username `user`, password `password`, 권한 `ROLE_USER`다. 사용자가 실제로 존재할 필요는 없다.
- `roles = {"USER", "ADMIN"}`은 `ROLE_` 접두사를 붙여 `ROLE_USER`·`ROLE_ADMIN`이 되고, `authorities = {"ADMIN"}`은 접두사 없이 그대로 들어간다.
- 클래스에 붙이면 모든 테스트가 그 사용자로 실행되고, 일부만 `@WithAnonymousUser`로 익명 사용자로 바꿀 수 있다.
- `@WithUserDetails`는 `UserDetailsService`에서 실제 사용자를 읽어 오고, `@WithSecurityContext`는 팩토리로 원하는 `SecurityContext`를 직접 만든다.

## 주의
- `@WithMockUser`의 principal은 스프링 시큐리티의 `User`다. 컨트롤러가 `@AuthenticationPrincipal AuthUser`처럼 직접 만든 타입을 받는다면 `@WithSecurityContext`로 같은 타입의 principal을 넣는다.
- `hasRole("ADMIN")` 규칙을 시험하면서 `authorities = "ADMIN"`을 주면 접두사가 없어 기대와 다르게 거부될 수 있다. 역할은 `roles`로 준다.
- 실행 중인 서버에 실제 HTTP 요청을 보내는 테스트에는 이 애너테이션이 적용되지 않는다. 그때는 요청 자체에 인증(예: Bearer 토큰)을 넣는다.
- CSRF 보호를 켠 설정이라면 MockMvc로 보내는 POST·PUT·DELETE 요청에 CSRF 토큰을 함께 넣는지 확인한다. 빠뜨리면 권한 문제가 아닌데도 거부되어 원인을 헷갈린다.',
 '권한을 검사하는 API를 테스트하려면 "로그인한 상태"가 필요해요. 그런데 테스트마다 회원 가입, 로그인, 토큰 발급을 하면 테스트가 길어지고 느려져요.

연극 리허설을 떠올려 보세요. 진짜 왕이 무대에 설 필요는 없어요. 배우에게 "왕" 이름표만 붙이면 다른 배우들이 왕처럼 대해 줘요. `@WithMockUser`가 그 이름표예요. 테스트 메서드 위에 붙이면 그 테스트 동안만 가짜 사용자가 로그인한 것처럼 동작해요.

## 용어
- **SecurityContext**: 지금 로그인한 사용자 정보를 담아 두는 곳이에요.
- **역할(role)**: "일반 사용자", "관리자"처럼 사용자의 등급이에요. 스프링 시큐리티는 이름 앞에 `ROLE_`을 붙여 관리해요.
- **익명 사용자**: 로그인하지 않은 사용자예요. `@WithAnonymousUser`로 흉내 내요.

AI가 만든 보안 테스트에서 "관리자는 성공, 일반 사용자는 거부" 같은 짝을 보면 메서드마다 이 이름표가 다르게 붙어 있을 거예요. 이름표만 보고도 어떤 상황을 시험하는지 읽을 수 있어요.', '## 핵심
`@WithMockUser`는 `UsernamePasswordAuthenticationToken`을 만들어 `SecurityContext`에 넣고, principal로 스프링 시큐리티의 `User`를 쓴다. `@WithMockUser("customUser")`로 이름만 바꾸거나 `roles`·`authorities`로 권한을 정한다.

## 순서
1. 테스트 메서드가 시작되기 전에 `WithSecurityContextTestExecutionListener`가 애너테이션을 읽어 `SecurityContextHolder`를 채운다.
2. 기본 시점은 `TestExecutionListener.beforeTestMethod`로, JUnit의 `@BeforeEach`보다 앞이다.
3. 테스트가 끝나면 컨텍스트를 비운다.

`@BeforeEach`에서 테스트 사용자를 DB에 만든 뒤 `@WithUserDetails`로 읽어야 한다면 순서가 맞지 않는다. 이때 `setupBefore = TestExecutionEvent.TEST_EXECUTION`을 주면 `@BeforeEach` 뒤, 테스트 메서드 직전에 컨텍스트를 만든다.

## 주의
- `@WithUserDetails`는 `@WithMockUser`와 달리 사용자가 실제로 있어야 한다.
- 같은 사용자 설정을 여러 클래스에서 쓰면 `@WithMockUser(value = "rob", roles = "ADMIN")`을 메타 애너테이션으로 묶는다.
- JUnit 5의 `@Nested`를 쓰면 바깥 클래스에 붙인 애너테이션이 안쪽 클래스에도 적용된다.', '테스트 지원 애너테이션의 설계 의도는 "누가 요청했는가"를 테스트 선언으로 옮기는 것이다. 권한 규칙 검증이 로그인 절차나 토큰 발급과 분리되어 빠르고 읽기 쉬워진다. 포기하는 것은 진짜 인증 경로다. 애너테이션은 `SecurityContext`를 직접 채우므로 JWT 필터의 서명·만료 검증은 실행되지 않는다. 실행 중인 서버로 실제 HTTP 요청을 보내는 테스트에는 적용되지도 않는다.

고르는 기준은 principal이 무엇이어야 하느냐다. 권한만 보면 되면 `@WithMockUser`, 실제 `UserDetailsService`의 결과가 필요하면 `@WithUserDetails`(사용자 존재 필요, 빈 이름은 `userDetailsServiceBeanName`으로 지정), 직접 만든 principal 타입이 필요하면 `@WithSecurityContext`와 `WithSecurityContextFactory`다. 팩토리에는 `@Autowired` 같은 스프링 애너테이션을 쓸 수 있다.

위험은 테스트와 운영의 principal이 달라지는 것이다. 운영 필터는 `AuthUser`를 넣는데 테스트는 `User`를 넣으면, 권한 테스트는 통과해도 principal을 쓰는 코드는 검증되지 않는다. 그래서 커스텀 principal을 쓰는 프로젝트는 팩토리 기반 애너테이션을 하나 만들어 공유한다.',
 'import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.context.support.WithSecurityContext;
import org.springframework.security.test.context.support.WithSecurityContextFactory;
import org.springframework.test.web.servlet.MockMvc;

record AuthUser(long id) {} // 운영 필터가 넣는 principal과 같은 타입

@Retention(RetentionPolicy.RUNTIME)
@WithSecurityContext(factory = WithAuthUserFactory.class)
@interface WithAuthUser {
    long id() default 1L;
}

class WithAuthUserFactory implements WithSecurityContextFactory<WithAuthUser> {
    @Override
    public SecurityContext createSecurityContext(WithAuthUser annotation) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                new AuthUser(annotation.id()), null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        return context;
    }
}

@SpringBootTest
@AutoConfigureMockMvc
class ArticleSecurityTest {

    @Autowired MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "USER") // 권한 ROLE_USER, principal은 스프링 시큐리티 User
    void 일반_사용자는_관리자_API에서_403() throws Exception {
        mockMvc.perform(get("/api/admin/stats")).andExpect(status().isForbidden());
    }

    @Test
    @WithAuthUser(id = 7L)
    void 로그인한_사용자는_글을_쓴다() throws Exception {
        mockMvc.perform(post("/api/articles").with(csrf()) // CSRF를 켠 설정이면 필요
                        .contentType("application/json").content("{\\"title\\":\\"t\\"}"))
                .andExpect(status().isCreated());
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/test/method.html'),

-- data/seed/concepts/security/session-management.md
('세션 관리와 STATELESS', 'security', 'SENIOR',
 '스프링 시큐리티는 기본으로 인증 정보를 HTTP 세션에 저장해 다음 요청에서 다시 쓴다. JWT API는 SessionCreationPolicy.STATELESS로 세션을 만들지 않고 요청마다 토큰으로 다시 인증한다.',
 '세션은 서버가 "이 손님은 아까 로그인했어"라고 적어 두는 장부예요. STATELESS는 장부를 쓰지 않고, 손님이 올 때마다 신분증(JWT)을 다시 보여 주게 하는 방식이에요.', 'SessionCreationPolicy.STATELESS는 HttpSession을 만들지 않게 하고 NullSecurityContextRepository를 써서 인증 정보를 요청 사이에 저장하지 않는다. 그래서 요청마다 필터가 토큰으로 다시 인증한다.', 'STATELESS는 서버 저장 상태를 없애 요청마다 재인증하는 대신 세션에 기대던 기능(동시 세션 제어, 요청 저장 후 복귀)을 포기한다. 세션이 필요한 경로만 다른 체인으로 나누는 선택지가 있다.',
 '## 핵심
- `sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))`를 쓰면 `SecurityContextRepository`가 `NullSecurityContextRepository`로 바뀌고, 요청을 세션에 저장하는 일도 막힌다.
- Spring Security 6부터 `SecurityContextHolderFilter`는 저장소에서 컨텍스트를 읽기만 한다. 요청 사이에 유지하려면 `SecurityContextRepository`로 명시적으로 저장해야 한다.
- 세션을 쓰는 앱은 동시 세션 제어(`maximumSessions(1)`)와 세션 고정 보호(`sessionFixation`)를 설정할 수 있다.
- `NEVER`로 두어도 인증 뒤 원래 요청으로 돌아가려고 요청을 세션에 저장하면서 세션이 생길 수 있다.

## 주의
- STATELESS로 바꿨다면 CSRF 설정도 함께 다시 본다. 다만 쿠키로 인증하는 경로가 남아 있다면 CSRF 보호를 끄지 않는다.
- 세션 고정 보호를 `none`으로 끄면 앱이 공격에 취약해진다. 권장되지 않는다.
- 사용자 정의 `UserDetails`로 동시 세션 제어를 쓰면 `equals()`와 `hashCode()`를 재정의한다.',
 '웹 서버는 기본적으로 요청 하나하나를 따로 받아요. 그래서 "방금 로그인한 사람"을 기억하려면 어딘가에 적어 둬야 해요. 스프링 시큐리티는 기본으로 그 기록을 세션이라는 서버 쪽 저장 공간에 둬요.

카페 단골 장부를 떠올려 보세요. 세션 방식은 사장님이 장부에 "3번 손님은 회원"이라고 적어 두고 다음에 알아보는 방식이에요. STATELESS 방식은 장부를 아예 쓰지 않아요. 손님은 올 때마다 회원 카드(JWT)를 보여 주고, 사장님은 카드가 진짜인지 매번 확인해요.

## 용어
- **세션(HttpSession)**: 서버가 사용자별로 정보를 잠깐 보관하는 공간이에요.
- **JWT**: 서버가 서명해 발급하는 로그인 증명 토큰이에요. 요청마다 함께 보내 "나는 로그인한 누구"임을 보여 줘요.
- **STATELESS**: 서버가 요청 사이에 인증 상태를 보관하지 않는다는 뜻이에요.
- **세션 고정 공격**: 공격자가 미리 정한 세션 번호를 피해자가 로그인할 때 그대로 쓰게 만드는 공격이에요.

JWT로 로그인하는 API의 보안 설정에 `SessionCreationPolicy.STATELESS`가 있다면, 이 한 줄이 "장부를 쓰지 않는다"는 뜻이라는 것만 알아도 설정이 훨씬 읽기 쉬워져요.', '## 핵심
기본 설정에서 스프링 시큐리티는 인증된 `SecurityContext`를 HTTP 세션에 저장한다. `SessionCreationPolicy.STATELESS`를 주면 세션을 만들지 않는다. 내부적으로는 `NullSecurityContextRepository`를 써서 컨텍스트를 저장하지 않고, 요청을 세션에 저장하는 일도 막는다.

## 순서
1. 요청이 오면 `SecurityContextHolderFilter`가 `SecurityContextRepository`에서 컨텍스트를 읽어 `SecurityContextHolder`에 채운다. STATELESS라면 읽어 올 것이 없다.
2. JWT 필터가 토큰을 검증해 `SecurityContextHolder`에 인증을 넣는다.
3. 요청이 끝나도 저장소가 `NullSecurityContextRepository`라 남는 것이 없다. 다음 요청은 1번부터 다시 한다.

요청마다 다시 인증하는 이유는 HTTP Basic처럼 매 요청 자격 증명을 보내는 방식에는 저장할 상태가 필요 없기 때문이다. Bearer 토큰 인증도 같은 성격이다.

## 주의
- Spring Security 6부터는 컨텍스트를 자동으로 저장하지 않는다. 세션 로그인을 직접 구현하면 `SecurityContextRepository`로 명시적으로 저장해야 다음 요청에서 로그인이 유지된다.
- `NEVER`는 "세션을 새로 만들지 않는다"에 가깝지만, 요청 저장 때문에 세션이 생기는 경우가 있다. 세션을 완전히 없애려면 STATELESS를 쓴다.
- 로그아웃 때 세션 쿠키를 지우려면 `Clear-Site-Data` 헤더를 쓰는 `HeaderWriterLogoutHandler`나 `deleteCookies("JSESSIONID")`를 쓴다. 후자는 컨테이너마다 동작을 확인한다.', 'STATELESS의 설계 의도는 인증 상태를 서버에 두지 않는 것이다. 얻는 것은 세션 저장소 없이 요청마다 독립적으로 인증하는 단순함이고, 포기하는 것은 세션에 기대는 기능들이다. 동시 세션 제어(`maximumSessions`, `maxSessionsPreventsLogin`)는 세션 레지스트리와 `HttpSessionEventPublisher`를 전제로 하고, 인증 뒤 원래 요청으로 돌려보내는 요청 저장도 세션을 쓴다.

다른 선택지는 문서 안에 있다. 첫째, Bearer 토큰처럼 무상태 인증을 쓰면서도 `HttpSessionSecurityContextRepository`를 지정해 인증 결과를 세션에 저장할 수 있다. 둘째, 체인을 나눠 API는 STATELESS로, 관리자 화면처럼 세션 로그인이 필요한 경로는 세션 정책과 동시 세션 제어를 두는 구성이다. 기준은 "서버가 로그인 상태를 기억해야 하는 기능이 그 경로에 있는가"다.

실제 위험도 있다. 세션 고정 보호를 `none`으로 끄면 취약해지므로 기본값(Servlet 3.1 이상은 `changeSessionId`)을 유지한다. `invalidSessionUrl`은 로그아웃 뒤 브라우저를 닫지 않고 다시 로그인할 때 세션 쿠키가 남아 있으면 잘못 오류를 보고할 수 있어, 로그아웃 때 쿠키를 지우게 설정한다. Spring Security 5에서 올렸다면 `requireExplicitSave`는 이전 동작을 잠시 유지하는 마이그레이션용 설정임을 기억한다.',
 'import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
class SessionConfig {

    // JWT API: 세션을 만들지 않고, 요청마다 토큰으로 다시 인증한다
    @Bean
    @Order(1)
    SecurityFilterChain apiChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**")
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 세션 쿠키로 인증하지 않는 경로이므로 CSRF 정책도 함께 다시 정한다
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated());
        return http.build();
    }

    // 관리자 화면: 세션 로그인. 세션 고정 보호 유지, 동시 로그인 1개, 두 번째 로그인 거부
    @Bean
    @Order(2)
    SecurityFilterChain adminChain(HttpSecurity http) throws Exception {
        http.sessionManagement(s -> s
                        .sessionFixation(fixation -> fixation.changeSessionId())
                        .maximumSessions(1)
                        .maxSessionsPreventsLogin(true))
                .formLogin(Customizer.withDefaults())
                .logout(logout -> logout.deleteCookies("JSESSIONID"))
                .authorizeHttpRequests(auth -> auth.anyRequest().hasRole("ADMIN"));
        return http.build();
    }

    // 동시 세션 제어가 세션 종료를 알 수 있게 등록한다
    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html'),

-- data/seed/concepts/security/xss.md
('XSS (교차 사이트 스크립팅) 방어', 'security', 'JUNIOR',
 'XSS는 공격자가 게시글·댓글 같은 입력에 스크립트를 넣어, 다른 사용자의 브라우저에서 실행되게 하는 공격이다. 토큰·쿠키 탈취나 사용자 대신 요청 보내기로 이어진다.',
 '누군가 댓글에 글자 대신 "몰래 실행될 명령"을 숨겨 두면, 그 댓글을 보는 다른 사람 브라우저에서 명령이 실행돼요. 이런 공격이 XSS예요. 화면에 넣기 전에 명령이 글자로만 보이게 바꿔 주면 막을 수 있어요.', 'XSS는 외부 입력이 정화 없이 페이지에 들어가 스크립트로 실행되는 공격이다. 기본 방어는 출력 인코딩과 HTML 정화(DOMPurify 등)이고, Content Security Policy가 보조 방어선이 된다.', 'XSS 방어는 "입력이 실행 가능한 코드가 되지 않게" 하는 1차 방어와 "들어와도 실행되지 않게" 하는 CSP 2차 방어를 겹친다. 템플릿의 자동 인코딩은 편하지만 삽입 위치에 따라 보호 범위가 달라 과신하면 위험하다.',
 '## 핵심
- 저장형(DB에 저장된 글), 반사형(URL 파라미터가 그대로 출력), DOM 기반(프론트 코드가 위험하게 삽입)이 있다.
- 기본 방어는 **출력할 때 이스케이프**다. Vue의 `{{ }}`는 자동으로 이스케이프한다.
- 위험한 지점: Vue `v-html`, `innerHTML`, 마크다운을 HTML로 변환해 그대로 넣는 코드.
- HTML을 꼭 보여 줘야 하면 허용 태그만 남기는 sanitizer(예: DOMPurify)를 거친다.
- 추가 방어: 토큰을 HttpOnly 쿠키에 두기, Content-Security-Policy 헤더.

## AI 코드에서 보이는 모습
마크다운 미리보기·AI 설명 렌더링에서 `v-html="marked(text)"`처럼 변환 결과를 그대로 넣는 코드가 흔하다. LLM 출력도 신뢰할 수 없는 입력으로 다룬다.

## 주의
- 입력 시점에 태그를 지우는 것만으로는 부족하다. 출력 위치(HTML 본문, 속성, URL, 스크립트)마다 필요한 처리가 다르다.
- `href`에 사용자 입력을 넣으면 `javascript:` 주소가 실행될 수 있다.',
 '학교 게시판에 누가 "이 쪽지를 읽은 사람은 지갑을 책상 위에 두세요"라고 적었다고 해 볼게요. 사람은 그냥 웃고 넘기지만, 브라우저는 페이지에 들어온 코드를 시키는 대로 실행해 버려요. 그래서 쪽지 내용을 "읽기만 하는 글자"로 바꿔서 붙여야 해요.

## 용어
- **XSS(교차 사이트 스크립팅)**: 공격자의 코드를 우리 사이트의 코드인 것처럼 실행시키는 공격이에요.
- **동일 출처 정책**: 서로 다른 사이트의 코드가 서로의 데이터를 건드리지 못하게 막는 브라우저의 기본 규칙이에요. XSS는 이 규칙을 피해 가요.
- **인코딩(이스케이프)**: `<` 같은 특수 문자를 화면용 글자로 바꿔, HTML로 해석되지 않게 하는 처리예요.
- **정화(sanitize)**: HTML에서 위험한 부분만 골라 지우는 처리예요.

댓글, 게시글, 프로필 소개, 검색어 표시처럼 사용자가 쓴 내용을 화면에 다시 보여 주는 곳이면 어디서나 생길 수 있어요. AI가 만든 화면 코드에서 사용자 글을 HTML로 그대로 넣는 부분이 있는지 먼저 찾아보세요.', '## 핵심
- XSS가 생기려면 두 조건이 겹친다. 외부 입력을 받고, 그 입력을 실행되지 않게 처리하지 않은 채 페이지에 넣는 것이다.
- 입력 통로는 URL 파라미터만이 아니다. 저장된 댓글처럼 모든 방문자에게 반복해서 보이는 저장형 XSS는 특히 피해가 크다.
- 클라이언트 렌더링에서는 `Element.innerHTML`처럼 문자열을 HTML로 해석하는 API가 위험 지점이다. 서버 렌더링에서는 템플릿에 값을 끼워 넣는 순간이 위험 지점이다.

## 순서
1. 공격자가 `<img src=x onerror=...>` 같은 값을 URL이나 댓글에 넣는다.
2. 페이지가 그 값을 인코딩 없이 HTML로 넣는다.
3. 브라우저가 `<img>` 요소를 만들고, 이미지 로드가 실패하면서 `onerror` 코드가 실행된다.

그래서 방어는 2단계에 둔다. 값을 넣기 직전에 인코딩하거나 정화하면 3단계가 일어나지 않는다.

## 주의
- 템플릿 엔진의 자동 인코딩을 끄는 기능(Django의 safe 필터, React의 `dangerouslySetInnerHTML`)을 쓰면 정화 책임이 개발자에게 넘어온다. Vue 프로젝트라면 HTML을 그대로 넣는 지시어(`v-html`)를 쓰는 곳을 먼저 점검하는 습관을 들인다.
- 정화는 직접 구현하기 어렵다. OWASP 등 많은 전문가가 권하는 DOMPurify 같은 검증된 라이브러리를 쓴다.', '## 설계 관점
인코딩 규칙은 삽입 위치마다 다르다. 태그 사이 본문, 속성 값, `<script>`·`<style>` 안은 브라우저가 해석하는 방식이 달라서, 한 곳에서 안전한 처리가 다른 곳에서는 안전하지 않다. 템플릿 엔진의 인코딩은 주로 본문 위치를 겨냥한다. 예를 들어 따옴표 없는 속성 값에 넣으면 `onmouseover=alert(1)` 같은 값이 인코딩을 통과해 실행될 수 있다. 이벤트 핸들러 속성이나 `<iframe>`의 `src`에 입력을 넣는 것, `<script>`·`<style>` 안에 넣는 것은 거의 항상 위험하다고 보는 편이 맞다.

## 다른 선택지
- Trusted Types API는 HTML을 받는 위험 API에 정화 함수를 거친 값만 들어가게 강제하는 틀이다. 정화 함수 자체는 제공하지 않으므로 DOMPurify 같은 라이브러리와 함께 쓴다. 아직 브라우저 지원이 고르지 않다.
- 엄격한 CSP는 nonce나 hash로 허용할 스크립트를 지정한다. 주입된 `<script>`는 맞는 값이 없어 실행되지 않고, 인라인 이벤트 핸들러·`javascript:` URL·`eval()` 같은 통로도 막힌다.

## 위험
CSP는 앞선 방어가 뚫렸을 때를 위한 예비책이다. CSP만 믿고 출력 인코딩을 생략하면 정책 설정이 조금만 느슨해져도 바로 뚫린다. 신뢰할 만한 템플릿 엔진을 쓰되, 그 문서에서 보호의 한계를 확인해 두는 것이 출발점이다.',
 '<!-- 안전: 자동 이스케이프 -->
<p>{{ comment.content }}</p>

<!-- 위험: 입력에 <img src=x onerror=alert(1)>이 있으면 실행된다 -->
<div v-html="comment.content"></div>

<!-- 마크다운을 보여 줘야 할 때 -->
<script setup>
import { computed } from "vue";
import { marked } from "marked";
import DOMPurify from "dompurify";

const props = defineProps({ markdown: String });
const safeHtml = computed(() => DOMPurify.sanitize(marked.parse(props.markdown ?? "")));
</script>

<template>
  <div v-html="safeHtml"></div>
</template>',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/Security/Attacks/XSS'),

-- ───────────── mybatis ─────────────

-- data/seed/concepts/mybatis/annotation-mapper.md
('어노테이션 매퍼 (@Select·@Insert)', 'mybatis', 'BEGINNER',
 'MyBatis는 XML 대신 Mapper 인터페이스 메서드에 @Select·@Insert·@Update·@Delete로 SQL을 직접 적을 수도 있다. 어노테이션은 XML과 같은 설정 API 위에서 동작하며, 매핑 구문을 간단하게 구현하는 방법이다.',
 'SQL을 별도 XML 파일에 따로 두지 않고, 자바 인터페이스 메서드 위에 붙은 메모처럼 바로 적어 두는 방법이에요. `@Select`·`@Insert` 같은 어노테이션 하나가 그 메서드가 실행할 SQL을 나타내요.', 'Mapper 인터페이스 메서드에 `@Select`·`@Insert`·`@Update`·`@Delete`로 SQL을 적고, `@Param`으로 파라미터 이름을, `@Options`로 생성 키 같은 구문 옵션을 정한다.', '어노테이션은 짧은 매핑 구문을 파일 이동 없이 구현하게 해 주지만, 자바 어노테이션의 제약 때문에 조인 매핑처럼 가장 강력한 매핑은 표현하지 못한다는 대가가 있다.',
 '## 핵심
- `@Select("SELECT ... WHERE id = #{id}")`처럼 쓴다. 파라미터 규칙(`#{}`)은 XML과 같다.
- `@Options(useGeneratedKeys = true, keyProperty = "id")`로 생성 키를 받는다.
- SQL을 문자열 배열로 주면 MyBatis가 각 조각 사이에 공백을 넣어 하나로 합친다.
- 같은 Mapper 안에서 어노테이션 메서드와 XML 메서드를 섞어 쓸 수 있다(같은 메서드를 양쪽에 정의하면 오류).

## 언제 XML을 쓰나
- 동적 SQL(`<if>`, `<foreach>`), 긴 조인, resultMap 중첩 매핑은 XML이 낫다. 문서도 복잡하고 유연해야 하는 매핑에는 자바 어노테이션이 제한적이라고 밝힌다.
- 조인 매핑은 어노테이션 API로 지원되지 않는다.

## 주의
`@Options`를 붙이면 적지 않은 속성까지 기본값이 적용되므로, 그 기본값이 기대와 다른 결과를 만들지 않는지 확인한다.',
 '비유하자면 어노테이션 매퍼는 책 본문 옆 여백에 짧은 메모를 적어 두는 것과 같아요. MyBatis는 원래 SQL을 XML 파일에 적는 프레임워크였고, MyBatis 3부터는 자바 어노테이션으로도 매핑 구문을 적을 수 있게 되었어요.

## 용어
- **Mapper 인터페이스**: 매핑된 SQL 구문을 실행하는 메서드를 모아 둔 자바 인터페이스예요. 다른 인터페이스를 구현하거나 클래스를 상속할 필요가 없어요.
- **어노테이션**: `@Select`·`@Insert`처럼 메서드에 붙여, 그 메서드가 실행할 SQL을 적는 표시예요.
- **`#{param1}`·`@Param`**: 파라미터가 여러 개면 `#{param1}`, `#{param2}`처럼 순서대로 이름이 붙고, `@Param("name")`을 달면 원하는 이름으로 부를 수 있어요.

Mapper 메서드의 이름이 곧 실행할 구문의 ID라서, 메서드 위에 붙은 어노테이션을 보면 어떤 SQL이 실행되는지 알 수 있어요. 조인처럼 복잡한 매핑은 어노테이션으로 표현하기 어려우니, 그런 결과 매핑은 XML `<resultMap>`에 두고 `@ResultMap`으로 가져다 쓸 수 있어요.', '## 핵심
- `@Select`·`@Insert`·`@Update`·`@Delete`는 실행할 SQL을 문자열 하나 또는 문자열 배열로 받는다. 배열을 주면 MyBatis가 공백을 넣어 하나로 합쳐 주므로 줄을 나눌 때 생기는 공백 누락을 줄여 준다.
- 파라미터가 여러 개면 기본 이름은 `#{param1}`, `#{param2}` 순서다. `@Param("person")`을 붙이면 `#{person}`으로 부를 수 있다.
- `@Options(useGeneratedKeys = true, keyProperty = "id")`처럼 구문 옵션을 한곳에서 정한다.
- XML에 정의한 `<resultMap>`은 `@ResultMap("id")`로 재사용할 수 있다.

## 순서
1. Mapper 메서드를 호출하면 그 호출이 대응하는 SqlSession 구문 실행 메서드에 연결된다.
2. MyBatis는 메서드 이름을 매핑된 구문의 ID로 보고 그 구문을 찾는다.
3. 파라미터를 `#{}` 자리에 채워 SQL을 실행하고, 결과를 반환 타입이나 `@Results`·`@ResultMap` 규칙대로 객체로 만든다.

메서드 이름이 곧 구문 ID이기 때문에, 같은 메서드 시그니처를 두 인터페이스에 두는 것은 허용되지 않는다.

## 주의
- `@Options`를 쓰면 적지 않은 속성도 모두 기본값으로 채워진다. 자바 어노테이션은 null을 줄 수 없기 때문이다. 예를 들어 `useCache`·`flushCache` 기본값이 의도와 맞는지 확인한다.
- `@SelectKey`를 함께 쓰면 `@Options`의 keyProperty 설정은 무시된다.', 'MyBatis는 처음부터 XML 기반 프레임워크였고, MyBatis 3에서 자바 설정 API가 생기면서 어노테이션 설정이 그 위에 얹혔다. 그래서 어노테이션은 XML과 같은 기반 위의 다른 표현이지, 별도 엔진이 아니다.

## 포기한 것
- 문서가 직접 밝히듯 복잡하고 유연해야 하는 매핑에서 자바 어노테이션은 제한적이다. 특히 조인 매핑은 어노테이션 API로 지원되지 않는데, 자바 어노테이션이 순환 참조를 허용하지 않기 때문이다. `@One`·`@Many`는 별도 select를 부르는 방식이 중심이 된다.
- `@Options`는 속성을 비워 둘 수 없어서, 하나만 바꾸려 해도 나머지 기본값이 함께 적용된다. 문서도 이 기본값이 기대하지 않은 결과를 만들지 않게 주의하라고 한다.

## 다른 선택지
- `@SelectProvider` 같은 Provider 어노테이션은 SQL을 돌려주는 클래스·메서드를 지정해, 실행할 때 SQL을 만든다. 동적 SQL을 문자열 안 `<script>`보다 읽기 쉽게 만드는 대안이다.
- 결과 매핑이 복잡하면 XML `<resultMap>`을 두고 `@ResultMap`으로 참조해 섞어 쓸 수 있다.

그래서 조인 매핑이 필요한 구문은 XML `<resultMap>`에 두고, 간단한 매핑 구문만 어노테이션으로 적는 식으로 나눠 쓸 수 있다.',
 '@Mapper
public interface FollowMapper {

    @Select("SELECT COUNT(*) FROM follows WHERE following_id = #{userId}")
    long countFollowers(long userId);

    @Insert("INSERT INTO follows (follower_id, following_id) VALUES (#{followerId}, #{followingId})")
    int insert(@Param("followerId") long followerId, @Param("followingId") long followingId);

    @Select("""
            SELECT u.id, u.nickname
            FROM follows f JOIN users u ON u.id = f.follower_id
            WHERE f.following_id = #{userId}
            ORDER BY f.created_at DESC
            """)
    List<FollowerRow> findFollowers(long userId);
}',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/java-api.html'),

-- data/seed/concepts/mybatis/dynamic-sql.md
('동적 SQL', 'mybatis', 'JUNIOR',
 '동적 SQL은 조건에 따라 SQL 일부를 넣거나 빼는 MyBatis 기능이다. <if>, <where>, <choose>, <foreach>, <set> 태그를 쓴다.',
 '검색 화면에서 사용자가 채운 칸만 조건으로 쓰고 싶을 때, 상황에 맞게 SQL 문장 조각을 끼웠다 뺐다 해 주는 기능이에요. 쉼표나 AND를 손으로 맞추지 않아도 돼요.', '매퍼 XML에서 `<if>`·`<choose>`·`<where>`·`<set>`·`<trim>`·`<foreach>`·`<bind>`로 SQL을 조건부로 조립한다. 조건식은 OGNL 표현식으로 쓴다.', '문자열을 이어 붙이는 대신 태그로 SQL 구조를 표현해 공백·쉼표 실수를 줄인다. 대신 실제로 실행될 SQL이 화면에 그대로 보이지 않아 조건이 모두 빠졌을 때의 결과를 따로 따져야 한다.',
 '## 핵심
- `<where>`는 안쪽 조건이 하나라도 있으면 WHERE를 붙이고, 맨 앞의 AND·OR를 정리한다.
- `<foreach>`는 `IN (...)` 목록이나 여러 행 INSERT에 쓴다.
- `<set>`은 수정할 필드만 골라 UPDATE할 때 끝의 쉼표를 정리한다.

## 주의
- `<foreach>`에 빈 목록이 들어오면 `IN ()`이 되어 SQL 오류가 난다. 호출 전에 빈 목록을 처리한다.
- 조건이 모두 빠지면 전체 조회·전체 수정이 될 수 있다. 특히 UPDATE·DELETE에서 조심한다.',
 '동적 SQL은 레고 블록 조립과 비슷해요. 기본 판(SELECT ... FROM)은 늘 깔고, 사용자가 제목을 입력했으면 "제목 블록", 작성자를 골랐으면 "작성자 블록"을 그때그때 끼워요.

## 용어
- **조건(test)**: `<if test="title != null">`처럼 "이 값이 있으면"을 적는 부분이에요.
- **`<where>`**: 조건이 하나라도 붙으면 `WHERE`를 대신 써 주고, 맨 앞에 남은 `AND`·`OR`를 지워 주는 태그예요.
- **`<foreach>`**: 목록에 든 값을 하나씩 꺼내 `IN (1, 2, 3)` 같은 모양을 만들어 줘요.

자바 코드로 SQL 문자열을 직접 붙이다 보면 공백이나 쉼표를 하나 빠뜨려서 오류가 나기 쉬워요. 검색·필터 화면, 일부 칸만 바꾸는 수정 기능을 만들 때 AI가 쓴 매퍼 XML에서 이 태그들을 자주 보게 될 거예요.', '## 핵심
- `<if test="...">`: 조건이 참일 때만 안쪽 SQL을 넣는다. 가장 많이 쓰는 태그다.
- `<choose>`·`<when>`·`<otherwise>`: 자바의 switch처럼 여러 경우 중 하나만 고른다.
- `<where>`: 안쪽에서 내용이 나오면 `WHERE`를 붙이고, 내용이 `AND`·`OR`로 시작하면 그것을 지운다.
- `<set>`: UPDATE에서 `SET`을 붙이고 끝에 남는 쉼표를 지운다.
- `<foreach collection item index open separator close>`: List·Set·배열·Map을 돌며 반복한다. Map이면 index가 키, item이 값이 된다.

## 순서
1. 매퍼 메서드가 호출되면 파라미터 객체를 기준으로 각 태그의 `test`를 평가한다.
2. 참인 조각만 남겨 SQL 문장을 만든다.
3. `<where>`·`<set>`이 앞뒤 키워드와 구분자를 정리한 뒤 `#{}` 자리에 값을 바인딩해 실행한다.

`<where>` 없이 `WHERE` 뒤에 `<if>`만 두면, 조건이 모두 빠질 때 `SELECT * FROM BLOG WHERE`가, 첫 조건만 빠질 때 `WHERE AND ...`가 만들어져 실패한다. 그래서 정리 태그가 조건 조립 뒤에 동작해야 한다.

## 주의
- 어노테이션 매퍼에서 동적 태그를 쓰려면 SQL 전체를 `<script>`로 감싸야 한다.
- LIKE 패턴처럼 값을 가공할 때는 `<bind>`로 변수를 만들어 `#{pattern}`으로 쓰면 된다.', '## 설계 의도
MyBatis 3는 이전 버전보다 익혀야 할 엘리먼트를 절반 이하로 줄이고, 나머지 분기는 OGNL 표현식에 맡겼다. 태그 수를 줄인 대신 조건 로직이 `test` 문자열 안으로 들어가므로, 컴파일 시점 검사는 받지 못한다.

`<where>`와 `<set>`은 사실 `<trim>`의 특수한 형태다. `<trim prefix="WHERE" prefixOverrides="AND |OR ">`가 `<where>`와 같고, `<trim prefix="SET" suffixOverrides=",">`가 `<set>`과 같다. 기본 태그가 기대와 다르게 동작하면 `<trim>`으로 직접 규칙을 정하면 된다.

## 다른 선택지
- MyBatis 3.2부터 스크립트 언어를 플러그인으로 바꿀 수 있다. 기본 `xml` 언어는 동적 태그를 모두 쓸 수 있고, `raw` 언어는 동적 태그 없이 파라미터만 치환해 조금 더 빠르다. 구문에 `lang="raw"`나 `@Lang(RawLanguageDriver.class)`로 지정한다.
- `_databaseId` 변수로 데이터베이스 제품별 SQL을 한 구문 안에서 나눌 수 있다.

## 위험
조건이 모두 거짓이면 `<where>`는 WHERE 자체를 만들지 않으므로 전체 행이 대상이 된다. 조회에서는 성능 문제, UPDATE·DELETE에서는 데이터 사고로 이어지므로 필수 조건은 태그 밖에 고정해 둔다.',
 '<select id="search" resultType="Concept">
  SELECT id, name, category, difficulty FROM concepts
  <where>
    status = ''PUBLISHED''
    <if test="keyword != null and keyword != ''''">
      AND name LIKE CONCAT(''%'', #{keyword}, ''%'')
    </if>
    <if test="category != null">AND category = #{category}</if>
    <if test="ids != null and ids.size() > 0">
      AND id IN
      <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
    </if>
  </where>
</select>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/dynamic-sql.html'),

-- data/seed/concepts/mybatis/generated-keys.md
('생성 키 받기 (useGeneratedKeys)', 'mybatis', 'BEGINNER',
 'MySQL·SQL Server처럼 자동 생성 키를 지원하는 DB에서는 useGeneratedKeys와 keyProperty로, DB가 만든 키를 INSERT에 넘긴 파라미터 객체의 프로퍼티에 받을 수 있다. 내부적으로는 JDBC getGeneratedKeys 메서드를 쓴다.',
 '새 글을 저장하면 DB가 글 번호(id)를 알아서 매겨 줘요. `useGeneratedKeys`를 켜면 DB가 만든 그 번호를, 저장할 때 넘긴 객체에 바로 받아 올 수 있어요.', '`<insert useGeneratedKeys="true" keyProperty="id">`는 JDBC `getGeneratedKeys`로 DB가 만든 키를 읽어 파라미터 객체의 `id` 프로퍼티에 넣는다. 자동 생성 키가 없는 DB는 `<selectKey>`를 쓴다.', '키 생성을 DB에 맡기고 드라이버의 `getGeneratedKeys`로 돌려받는 방식은 단순하지만, 결과가 반환값이 아니라 파라미터 객체 변경으로 전달되고 DB마다 지원 방식이 다르다는 대가가 있다.',
 '## 핵심
- `<insert useGeneratedKeys="true" keyProperty="id">`: DB가 만든 키를 파라미터 객체의 `id` 필드에 넣는다.
- `keyProperty`는 `getGeneratedKeys`나 `<selectKey>`가 돌려준 키를 넣을 프로퍼티이고, 키 칼럼이 여러 개면 쉼표로 나열한다. id는 파라미터 객체에서 꺼낸다.
- 두 속성은 insert·update 구문에만 적용되고, `useGeneratedKeys`의 기본값은 false다.

## 주의
- 자동 생성 키를 지원하지 않는 DB에서는 `<selectKey>`로 키를 INSERT 전(BEFORE)이나 후(AFTER)에 조회해 프로퍼티에 넣는다.
- 키 칼럼이 테이블의 첫 번째 칼럼이 아닌 DB(PostgreSQL 등)에서는 `keyColumn`으로 칼럼 이름을 지정해야 한다.',
 '비유하자면 은행 번호표와 같아요. 번호는 내가 정하지 않고 기계(DB)가 매겨 주며, 그 종이를 손에 쥐어야(객체에 채워져야) 다음 일을 할 수 있어요.

## 용어
- **자동 생성 키**: MySQL의 AUTO_INCREMENT처럼 DB가 새 행마다 알아서 매기는 번호예요.
- **useGeneratedKeys**: "DB가 만든 번호를 받아 와 줘"라는 스위치예요. 켜지 않으면 받아 오지 않아요.
- **keyProperty**: 받아 온 번호를 객체의 어느 칸(필드)에 넣을지 정하는 이름이에요.

MySQL이나 SQL Server처럼 자동 생성 키를 지원하는 DB라면 `<insert>`에 `useGeneratedKeys`와 `keyProperty` 두 속성만 붙이면 돼요. 자동 생성 키를 지원하지 않는 DB에서는 `<selectKey>`라는 다른 방법으로 비슷한 효과를 낼 수 있어요.', '## 핵심
- `useGeneratedKeys`는 insert·update에만 적용되며 기본값은 false다. 켜면 MyBatis가 JDBC `getGeneratedKeys` 메서드를 사용한다.
- `keyProperty`는 돌려받은 키를 넣을 프로퍼티 이름이다. 기본값은 설정하지 않음이고, 키 칼럼이 여러 개면 쉼표로 나열한다.
- `keyColumn`은 키 칼럼이 테이블의 첫 번째 칼럼이 아닌 DB(PostgreSQL 등)에서만 필요하다.
- `<foreach>`로 여러 행을 한 번에 넣는 INSERT에도 같은 속성을 붙이는 예가 문서에 있다.

## 순서
1. 파라미터 객체의 프로퍼티 값이 `#{}` 자리에 바인딩되어 INSERT가 실행된다.
2. DB가 AUTO_INCREMENT 등으로 키를 만든다.
3. MyBatis가 `getGeneratedKeys`로 키를 읽어 `keyProperty`에 지정한 프로퍼티에 넣는다.
4. 호출한 쪽은 파라미터 객체에서 키를 꺼낸다.

키는 INSERT가 끝나야 존재하므로 3단계는 반드시 실행 뒤에 온다. 그래서 키를 받을 곳은 메서드 반환값이 아니라 이미 넘긴 파라미터 객체다.

## 주의
- 자동 생성 키를 지원하지 않는 DB에서는 이 설정 대신 `<selectKey>`로 키를 만든다.', '## 설계 의도
MyBatis는 키 생성을 직접 하지 않고 JDBC 드라이버의 `getGeneratedKeys`에 위임한다. 덕분에 MySQL·SQL Server처럼 자동 생성 키를 지원하는 DB에서는 속성 두 개로 끝나지만, 결과를 파라미터 객체에 써 넣는 부수 효과로 전달한다는 점을 받아들여야 한다.

## 다른 선택지
- `<selectKey keyProperty order>`: 키를 구하는 별도 SQL을 둔다. `order="BEFORE"`면 키를 먼저 조회해 프로퍼티에 넣은 뒤 INSERT를 실행하고, `AFTER`면 INSERT 뒤에 selectKey를 실행한다. 자동 생성 키가 없는 DB에서 비슷한 효과를 낸다.

## 위험
- 오라클 같은 DB는 insert 구문 안에서 일관된 호출 형태로 키를 처리하므로, 키를 얻는 방식이 DB마다 다르다는 점을 매퍼를 옮길 때 다시 확인해야 한다.',
 'public class PostInsert {            // 키를 받으려면 가변 객체
    private Long id;
    private final long userId;
    private final String title;
    // 생성자, getter, setId 생략
}

<insert id="insert" useGeneratedKeys="true" keyProperty="id">
  INSERT INTO posts (user_id, title) VALUES (#{userId}, #{title})
</insert>

PostInsert param = new PostInsert(userId, req.title());
int rows = postMapper.insert(param);   // rows = 1 (행 수)
long newId = param.getId();            // 생성된 id',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/sqlmap-xml.html'),

-- data/seed/concepts/mybatis/hash-vs-dollar.md
('#{}와 ${}의 차이 (SQL 인젝션)', 'mybatis', 'JUNIOR',
 'MyBatis의 #{}는 PreparedStatement 파라미터(?)를 만들어 그 자리에 값을 설정하고, ${}는 문자열을 바꾸거나 이스케이프하지 않고 SQL 구문에 그대로 넣는다. 사용자 입력을 ${}로 넘기면 SQL 주입 공격에 노출된다.',
 '`#{}`는 SQL의 `?` 자리에 값을 따로 채워 넣고, `${}`는 글자를 SQL 문장에 그대로 끼워 넣어요. 사용자가 입력한 값은 꼭 봉투(`#{}`)에 넣어야 안전해요.', '`#{value}`는 "prepared" 되어 PreparedStatement 파라미터(`?`)에 값이 설정되고, `${column}`은 지정한 문자열로 직접 대체되며 이스케이프되지 않는다. `${}`는 테이블·칼럼 이름처럼 SQL 메타데이터가 동적일 때 유용하다.', '`#{}`는 PreparedStatement 파라미터로 값을 안전하게 넣고, `${}`는 칼럼 이름이나 ORDER BY처럼 구문 자체를 바꾸는 문자열 대체를 맡는다. 대신 `${}`는 이스케이프를 하지 않으므로 사용자 입력 검사는 호출하는 쪽이 직접 해야 한다.',
 '## 핵심
- `#{}`를 쓰면 MyBatis가 PreparedStatement 파라미터를 만들고, JDBC에서 `?`로 값을 넘기는 것과 같은 방식으로 동작한다.
- `${column}`은 지정한 문자열로 직접 대체되며, MyBatis는 그 문자열을 변경하거나 이스케이프하지 않는다.
- `${}`는 테이블·칼럼 이름 같은 SQL 메타데이터가 동적이거나, ORDER BY처럼 구문에 변하지 않는 값을 넣고 싶을 때 쓴다.

## 주의
- 사용자로부터 받은 값을 변경 없이 `${}`로 넘기면 SQL 주입 공격에 노출되므로 그렇게 쓰지 않는다.
- 사용자 입력을 다뤄야 한다면 언제나 직접 이스케이프하고 검사한다.',
 '식당 주문서를 떠올려 보세요. `#{}`는 주문서 양식의 "메뉴" 칸에 손님이 쓴 글자를 그대로 칸 안에만 적는 거예요. 손님이 "그리고 계산은 공짜"라고 써도 그냥 메뉴 이름으로 취급돼요. `${}`는 손님이 쓴 글자를 주방 지시서 본문에 그대로 옮겨 적는 거라, 엉뚱한 지시가 섞여 들어갈 수 있어요.

## 용어
- **바인딩**: SQL 문장은 먼저 정해 두고, 값만 나중에 정해진 자리에 끼워 넣는 일이에요.
- **SQL 인젝션**: 입력값에 SQL 조각을 섞어 원래 의도와 다른 쿼리를 실행시키는 공격이에요.
- **PreparedStatement**: 값 자리를 `?`로 비워 둔 SQL을 미리 준비해 두는 JDBC 방식이에요.

정렬할 칼럼 이름처럼 SQL 구조 자체가 바뀌어야 하는 자리에서는 `${}`가 쓰이기도 해요. 다만 사용자가 보낸 값을 그대로 `${}`에 넣는 건 안전하지 않아서, 그런 값은 직접 확인하고 이스케이프해야 해요.', '## 핵심
- `#{}`를 쓰면 MyBatis가 PreparedStatement 파라미터를 만들고 `?` 자리에 값을 설정한다.
- Integer·String 같은 단순 타입은 프로퍼티가 없어 파라미터 전체가 값을 대체하고, User 같은 객체를 넘기면 id·username 같은 프로퍼티를 찾아 PreparedStatement 파라미터로 전달한다.
- `${}`는 문자열을 그대로 SQL에 끼우며, MyBatis는 이 문자열을 바꾸거나 이스케이프하지 않는다.
- `${}`가 쓸모 있는 곳은 ORDER BY 대상이나 조회할 칼럼 이름처럼 SQL 메타데이터가 동적인 경우다.

## 순서
1. MyBatis가 구문을 읽을 때 `${}`는 먼저 문자열로 치환되어 SQL 텍스트의 일부가 된다.
2. `#{}` 자리는 "prepared" 되어 PreparedStatement의 `?` 파라미터가 된다.
3. `#{}`에 해당하는 값은 그 `?` 파라미터에 설정된다.

`${}`가 문장 구조를 만드는 단계에 끼어들기 때문에 입력에 따옴표나 키워드가 있으면 SQL 자체가 바뀐다. `#{}`는 구조가 정해진 뒤 값만 넣으므로 그럴 수 없다.

## 주의
- 사용자 입력을 `${}`로 넘기지 않는다. 사용자에게 받은 값을 변경 없이 구문에 넣으면 SQL 주입 공격에 노출될 수 있다.
- 사용자 입력이 섞일 수 있다면 그 값을 직접 이스케이프하고 검사한다.', '## 설계 의도
MyBatis는 `#{}`를 PreparedStatement 파라미터로 만들어, 안전한 바인딩을 기본 문법으로 둔다. 그러나 테이블·칼럼 이름이나 ORDER BY 대상은 PreparedStatement 파라미터로 바인딩할 수 없어서, 문자열 대체 `${}`를 별도 문법으로 남겼다.

## 포기한 것
`${}`에 대해 MyBatis는 이스케이프도 검사도 하지 않는다. 그래서 사용자 입력이라면 언제나 직접 이스케이프하고 검사해야 한다는 책임이 호출 코드에 남는다.

## 다른 선택지
- 값만 바뀌는 자리라면 `#{}`로 충분하다. `${}`는 테이블·칼럼 이름처럼 메타데이터가 바뀌는 자리로 좁혀 쓰는 편이 안전하다.
- 문서 예시처럼 칼럼 이름만 `${column}`으로 바꾸고 비교할 값은 `#{value}`로 두면, 문자열 대체를 칼럼 이름 한 곳으로 묶을 수 있다.

## 위험
사용자로부터 받은 값이 변경 없이 `${}`에 들어가면 SQL 주입 공격에 노출된다. `${}`를 쓰는 메서드는 그 문자열이 어디서 오는지 호출 경로까지 함께 검토해 보자.',
 '<!-- 위험: keyword에 따옴표와 OR 1=1을 넣으면 전체 조회 -->
<select id="searchUnsafe" resultType="Post">
  SELECT * FROM posts WHERE title LIKE ''%${keyword}%''
</select>

<!-- 안전 -->
<select id="search" resultType="Post">
  SELECT * FROM posts
  WHERE title LIKE CONCAT(''%'', #{keyword}, ''%'')
  ORDER BY
  <choose>
    <when test="sort == ''POPULAR''">like_count DESC</when>
    <otherwise>created_at DESC</otherwise>
  </choose>
</select>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/sqlmap-xml.html'),

-- data/seed/concepts/mybatis/mapper-xml.md
('Mapper 인터페이스와 XML 매퍼', 'mybatis', 'BEGINNER',
 'MyBatis는 자바 인터페이스(Mapper)의 메서드와 XML에 적은 SQL을 연결한다. 메서드를 호출하면 연결된 SQL이 실행되고 결과가 객체로 매핑된다.',
 '자바 쪽에는 "이런 일을 해 줘"라는 메뉴판(인터페이스)만 두고, 실제 요리법(SQL)은 XML 파일에 따로 적어 두는 방식이에요. MyBatis가 둘을 이름으로 짝지어 줘요.', 'XML 매퍼의 `namespace`를 Mapper 인터페이스 전체 이름에, 구문 `id`를 메서드 이름에 맞추면 `session.getMapper(BlogMapper.class)`로 얻은 객체의 메서드 호출이 그 구문을 실행한다.', '문자열 구문 ID 호출 대신 인터페이스로 바인딩해 타입 안전성과 IDE 지원을 얻는다. 대가는 namespace·id라는 이름 규칙을 자바와 XML 두 곳에서 맞춰야 한다는 점이다.',
 '## 핵심
- XML의 `namespace`는 Mapper 인터페이스의 전체 이름, 각 SQL의 `id`는 메서드 이름과 같아야 한다.
- 파라미터는 `#{이름}`으로 받는다. 파라미터가 여러 개면 `@Param`으로 이름을 붙인다.
- `resultType`은 결과를 담을 클래스다. `map-underscore-to-camel-case`를 켜면 `created_at` 컬럼이 `createdAt` 필드로 들어간다.

## 주의
namespace나 id 오타는 실행 시점에 `Invalid bound statement` 오류로 드러난다.',
 '식당 메뉴판과 주방 레시피 북을 떠올려 보세요. 손님(서비스 코드)은 메뉴판에서 "1번 메뉴 주세요"라고만 말해요. 주방은 레시피 북에서 1번 메뉴 레시피를 찾아 요리하죠. 메뉴판이 Mapper 인터페이스, 레시피 북이 XML 매퍼예요.

## 용어
- **Mapper 인터페이스**: 메서드 이름·파라미터·반환 타입만 적힌 자바 인터페이스예요. 구현 클래스는 직접 만들지 않아요.
- **XML 매퍼**: `<select>`·`<insert>` 같은 태그 안에 SQL을 적어 둔 파일이에요. 한 파일에 여러 SQL을 둘 수 있어요.
- **namespace**: XML 매퍼가 어느 인터페이스 짝인지 알려 주는 이름표예요.

AI가 만든 스프링 프로젝트에서 `XxxMapper.java`와 `resources/mapper/XxxMapper.xml`이 쌍으로 보이면 이 구조예요. 메서드를 찾았는데 SQL이 안 보이면, 같은 이름의 XML 파일을 열어 보면 돼요.', '## 핵심
- `<mapper namespace="org.mybatis.example.BlogMapper">` 안의 `<select id="selectBlog">`는 전체 이름 `org.mybatis.example.BlogMapper.selectBlog`로 등록된다.
- 이 이름은 같은 이름의 Mapper 인터페이스 메서드와 바로 이어진다. 그래서 `mapper.selectBlog(101)`이 `session.selectOne("...selectBlog", 101)`과 같은 일을 한다.
- 인터페이스 방식은 문자열에 의존하지 않고, 반환 타입을 캐스팅할 필요가 없으며, IDE 도움을 받기 쉽다.
- 네임스페이스는 예전 버전에서는 선택이었지만 지금은 필수다.

## 순서
1. 설정의 `<mappers>`에 XML 매퍼를 등록하고 `SqlSessionFactory`를 만든다.
2. `SqlSession`을 열고 `getMapper(BlogMapper.class)`로 Mapper 인스턴스를 얻는다.
3. 메서드를 호출하면 namespace + 메서드 이름으로 구문을 찾아 실행한다.
4. 작업이 끝나면 try-with-resources로 `SqlSession`을 닫는다.

Mapper 인스턴스는 `SqlSession`에서 만들어지므로 세션보다 오래 살 수 없다. 그래서 세션을 먼저 열고 마지막에 닫는 순서가 된다.

## 주의
- `selectAllThings` 같은 짧은 이름은 모호하면 오류가 나니 되도록 전체 이름을 쓴다.
- `SqlSession`은 스레드에 안전하지 않다. static 필드나 인스턴스 필드에 두지 않는다.', '## 설계 의도
SQL을 XML로 분리한 것은 SQL을 일급 산출물로 다루려는 선택이다. 인터페이스 바인딩은 그 위에 타입 안전한 호출 경로를 얹는다. 대신 이름 일치라는 약속이 컴파일러 밖에 있어서, 어긋나면 실행 시점에야 드러난다.

## 수명 관리
문서가 권하는 스코프는 분명하다. `SqlSessionFactoryBuilder`는 메서드 스코프, `SqlSessionFactory`는 애플리케이션 스코프(다시 빌드하면 나쁜 냄새), `SqlSession`은 요청 또는 메서드 스코프, Mapper 인스턴스는 메서드 스코프다. 스코프를 잘못 잡으면 동시성 문제가 생긴다. 스프링 같은 DI 프레임워크를 쓰면 MyBatis-Spring이 세션과 매퍼를 빈으로 주입해 이 수명 관리를 대신 맡는다.

## 다른 선택지
- 같은 구문을 `@Select` 어노테이션으로 정의할 수 있다. 간단한 구문은 더 깔끔하지만 복잡한 구문에서는 제한적이라, 세부 매핑에는 XML이 여전히 필요하다.
- XML 설정 없이 `Configuration` 클래스로 자바 설정을 할 수도 있다.

어느 쪽이든 팀이 일관된 방식을 정하는 것이 중요하며, 어노테이션과 XML은 서로 쉽게 옮길 수 있다.',
 '@Mapper
public interface PostMapper {
    Post findById(long id);
    List<Post> findByUser(@Param("userId") long userId, @Param("size") int size);
}

<!-- resources/mapper/post/PostMapper.xml -->
<mapper namespace="com.example.post.PostMapper">
  <select id="findById" resultType="com.example.post.domain.Post">
    SELECT id, user_id, title, created_at FROM posts WHERE id = #{id}
  </select>
</mapper>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/getting-started.html'),

-- data/seed/concepts/mybatis/mybatis-test.md
('매퍼 슬라이스 테스트 (@MybatisTest)', 'mybatis', 'JUNIOR',
 '@MybatisTest는 Mapper 인터페이스와 SqlSession을 시험하는 데 필요한 부분만 띄우는 테스트 애너테이션이다. 앱 전체를 올리지 않아 매퍼 SQL을 빠르게 실제로 실행해 볼 수 있다.',
 '자동차 전체를 몰아 보지 않고 엔진만 따로 떼어 시험대에 올리는 것과 같아요. @MybatisTest는 DB와 SQL 부분만 켜서 매퍼가 제대로 동작하는지 빠르게 확인해요.', '@MybatisTest는 SqlSessionFactory·SqlSessionTemplate·매퍼 인터페이스와 내장 DB만 구성하고, 테스트마다 트랜잭션을 롤백한다. 실제 DB는 @AutoConfigureTestDatabase(replace = NONE)로 쓴다.', '@MybatisTest는 일반 @Component를 빼고 MyBatis 관련 구성만 올려 속도와 격리를 얻는다. 대신 서비스와 함께 동작하는 흐름은 검증하지 못하므로 필요한 빈은 @Import로 직접 고른다.',
 '## 핵심
- 기본으로 `SqlSessionFactory`·`SqlSessionTemplate`과 매퍼 인터페이스를 구성하고, 내장 메모리 DB를 준비한다.
- 각 테스트는 트랜잭션 안에서 돌고 끝나면 롤백된다. 테스트끼리 데이터가 남지 않는다.
- 일반 `@Component` 빈(서비스 등)은 올라오지 않는다. 매퍼를 쓰는 DAO를 함께 시험하려면 `@Import(CityDao.class)`처럼 직접 가져온다.
- 실제 DB(예: 테스트용 MySQL)를 그대로 쓰려면 `@AutoConfigureTestDatabase(replace = Replace.NONE)`를 붙인다.
- `@WebMvcTest`처럼 다른 `@...Test`와 함께 써야 하면 `@MybatisTest` 대신 `@AutoConfigureMybatis`를 붙인다.

## 주의
- 기본 동작은 내장 메모리 DB로 바꾸는 것이다. MySQL 전용 문법을 쓰는 매퍼라면 `Replace.NONE`으로 실제 DB를 쓰는지 확인한다.
- `@MybatisTest`는 `@SpringBootApplication` 클래스를 찾아 쓴다. 그 클래스에 붙은 설정 때문에 예상하지 못한 오류가 나거나 필요 없는 빈이 올라올 수 있다.
- 매퍼 하나를 확인하려고 `@SpringBootTest`로 앱 전체를 띄우는 AI 코드가 흔하다. 매퍼만 볼 때는 슬라이스 테스트가 가볍다.',
 '매퍼에 적은 SQL은 문자열이라서, 실제로 DB에 보내 보기 전에는 맞는지 알기 어려워요. 그렇다고 테스트할 때마다 앱 전체를 켜면 느리고 상관없는 부분까지 함께 움직여요.

자동차 엔진을 시험대에 따로 올려 놓고 돌려 보는 것을 떠올려 보세요. 바퀴나 핸들은 없어도 엔진이 제대로 도는지는 확인할 수 있어요. `@MybatisTest`도 매퍼와 DB 연결에 필요한 부분만 켜요. 서비스나 컨트롤러 같은 다른 부품은 켜지 않아요.

## 용어
- **슬라이스 테스트**: 앱의 한 층(여기서는 DB 접근 층)만 잘라서 시험하는 테스트예요.
- **내장 메모리 DB**: 테스트하는 동안만 메모리에 만들어지는 임시 데이터베이스예요.
- **롤백**: 테스트에서 넣은 데이터를 끝날 때 되돌려 없애는 일이에요.

테스트가 끝나면 넣은 데이터가 되돌려지기 때문에, 다음 테스트는 깨끗한 상태에서 시작해요. AI가 만든 프로젝트에서 `XxxMapperTest` 같은 테스트 클래스를 열면 이 애너테이션을 자주 보게 될 거예요.', '## 핵심
`@MybatisTest`를 테스트 클래스에 붙이면 `SqlSessionFactory`, `SqlSessionTemplate`, 매퍼 인터페이스가 구성되고 기본으로 내장 메모리 DB가 준비된다. DataSource·트랜잭션·Flyway 같은 자동 구성도 함께 들어온다. 매퍼는 `@Autowired`로 바로 주입받는다.

## 순서
1. 테스트 컨텍스트가 `@SpringBootApplication` 클래스를 찾아 기준으로 삼는다.
2. MyBatis 관련 자동 구성과 DataSource를 올린다. `@AutoConfigureTestDatabase(replace = Replace.NONE)`가 있으면 내장 DB로 바꾸지 않고 설정된 DB를 쓴다.
3. 테스트 메서드마다 트랜잭션을 열고, 끝나면 롤백한다.

롤백이 기본인 이유는 테스트끼리 데이터를 공유하지 않게 하려는 것이다. 그래서 같은 테이블에 같은 값을 넣는 테스트가 여러 개여도 서로 영향을 주지 않는다.

## 주의
- 서비스 같은 일반 `@Component`는 컨텍스트에 없다. 주입하려 하면 빈을 찾지 못한다. 꼭 필요하면 `@Import`로 가져온다.
- 다른 `@...Test` 애너테이션과 동시에 붙일 수 없다. 컨트롤러 테스트에서 매퍼까지 쓰려면 `@WebMvcTest`와 `@AutoConfigureMybatis`를 함께 쓴다.
- `@SpringBootApplication` 클래스에 붙은 설정이 테스트에 끼어들 수 있다. 문제가 되면 테스트와 같은 패키지에 테스트 전용 `@SpringBootApplication` 클래스를 둔다.', '`@MybatisTest`의 설계는 "MyBatis 층만 진짜로 실행하고 나머지는 올리지 않는다"이다. 일반 `@Component`를 빼서 컨텍스트가 작고 빠르며, 테스트가 매퍼 SQL과 매핑에만 집중한다. 포기하는 것은 서비스 로직·트랜잭션 경계와 함께 동작하는 흐름의 검증이다.

고를 수 있는 조합은 세 가지다. 매퍼만 볼 때는 `@MybatisTest`, 매퍼를 감싼 DAO까지 볼 때는 `@MybatisTest` + `@Import`, 컨트롤러와 매퍼를 함께 볼 때는 `@WebMvcTest` + `@AutoConfigureMybatis`다. 그 이상은 전체 컨텍스트 테스트의 몫이다.

위험은 두 가지다. 첫째, 기본 내장 DB는 운영 DB와 SQL 방언이 다를 수 있어 테스트는 통과해도 운영에서 깨질 수 있다. `Replace.NONE`으로 실제와 같은 DB를 쓰는 편이 안전하다. 둘째, `@SpringBootApplication` 자동 탐지 때문에 메인 클래스의 설정이 슬라이스에 섞여 예상 밖의 오류나 불필요한 빈이 생길 수 있다. 이때는 테스트 패키지에 전용 `@SpringBootApplication`을 두어 탐지 지점을 바꾼다.',
 'import static org.assertj.core.api.Assertions.assertThat;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

class Tag {
    private Long id;
    private String name;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}

@Mapper
interface TagMapper {
    @Insert("INSERT INTO tags (name) VALUES (#{name})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Tag tag);

    @Select("SELECT COUNT(*) FROM tags WHERE name = #{name}")
    long countByName(@Param("name") String name);
}

// 매퍼·SqlSession 관련 구성만 올린다. @Service 같은 일반 @Component는 없다
@MybatisTest
// 기본은 내장 메모리 DB로 바꾼다. 설정된 실제 DB(예: 테스트용 MySQL)를 쓰려면 NONE
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TagMapperTest {

    @Autowired
    TagMapper tagMapper;

    @Test
    void 저장하면_생성_키가_채워지고_조회된다() {
        Tag tag = new Tag();
        tag.setName("spring");

        tagMapper.insert(tag);

        assertThat(tag.getId()).isNotNull();
        assertThat(tagMapper.countByName("spring")).isEqualTo(1L);
        // 테스트가 끝나면 롤백되어 다음 테스트에는 남지 않는다
    }
}',
 'PUBLISHED', 'SEED', 'https://mybatis.org/spring-boot-starter/mybatis-spring-boot-test-autoconfigure/'),

-- data/seed/concepts/mybatis/n-plus-one.md
('N+1 쿼리 문제', 'mybatis', 'SENIOR',
 'N+1 문제는 목록을 한 번 조회한 뒤, 각 레코드의 연관 데이터를 불러오려고 다른 select 구문을 레코드마다 다시 실행하는 문제다. MyBatis 문서는 이 방식이 큰 데이터나 목록에서 수백, 수천 번의 SQL 실행을 낳을 수 있다고 설명한다.',
 '목록을 한 번 받아 온 뒤, 항목마다 짝이 되는 정보를 따로따로 다시 물어보느라 조회 횟수가 항목 수만큼 늘어나는 문제예요. 목록이 길면 수백, 수천 번의 조회가 생길 수 있어요.', '`<association>`·`<collection>`의 `select` 속성으로 연관 객체를 별도 구문에서 불러오면 간단하지만, 큰 목록에서는 "N+1 Selects 문제"가 생긴다. 테이블을 조인하고 `resultMap` 속성으로 내포된 결과를 매핑하면 개별 구문 실행을 피할 수 있다.', '내포된 select는 구문을 간단하게 두는 대신 큰 목록에서 SQL 실행 수가 크게 늘고, 조인 기반 내포된 결과 매핑은 한 번에 가져오는 대신 `<id>` 지정과 칼럼 별칭 관리를 떠안는다.',
 '## 핵심
- `<association>`·`<collection>`의 `select` 속성으로 다른 매핑 구문을 불러 연관 객체를 채우는 방식은 간단하지만, 큰 데이터나 목록에서는 제대로 작동하지 않는다.
- 대안은 테이블을 조인한 하나의 ResultSet을 `resultMap` 속성으로 연결한 결과맵에 매핑하는 내포된 결과(Nested Results) 방식이다.
- 목록을 받자마자 반복하며 내포된 데이터에 접근하면 지연 로딩을 켜 두어도 성능이 많이 나빠진다.

## 주의
- 조인 결과를 매핑할 때는 `<id>`에 결과 중 유일한 것을 가려낼 프로퍼티를 지정한다. 기본키가 가장 좋은 선택이다.
- 조인할 때는 칼럼 이름이 겹치지 않게 별칭을 주고, 필요하면 `columnPrefix`로 칼럼을 나눈다.',
 '비유하자면 도서관에서 학생 명단을 한 번 받은 뒤, 학생마다 빌린 책을 한 명씩 다시 묻는 것과 같아요. MyBatis 문서는 목록을 불러온 뒤 연관 데이터를 별도 select로 하나씩 불러오는 이 방식이 "N+1 Selects 문제"를 가진다고 설명해요.

## 용어
- **N+1**: 목록을 가져오는 조회 1번에, 목록의 각 항목을 위한 조회 N번이 더해진다는 뜻이에요.
- **association**: Blog가 Author 하나를 가지는 것처럼 "하나를 가지는(has-one)" 관계를 매핑하는 MyBatis 엘리먼트예요.
- **collection**: Blog가 가진 Post 목록처럼 List로 된 연관 데이터를 매핑할 때 쓰는 엘리먼트예요.
- **조인(JOIN)**: 여러 테이블을 엮어 하나의 결과(ResultSet)로 가져오는 방법이에요.

연관 데이터를 별도 select로 불러오는 매핑은 간단해서 쓰기 쉽지만, 큰 데이터나 목록에서는 제대로 작동하지 않아요. 그럴 때는 개별 구문을 여러 번 실행하는 대신 테이블을 조인해 한 번에 가져오는 방법을 쓸 수 있어요.', '## 핵심
- `<association>`·`<collection>`의 `select` 속성은 다른 매핑 구문의 ID다. `column`의 값이 그 select의 파라미터로 넘어간다.
- 이 방식은 간단하지만 큰 데이터나 목록에서는 잘 동작하지 않으며, 문서는 이를 "N+1 Selects 문제"라고 부른다.
- 대안은 중첩 결과(Nested Results)다. 테이블을 조인한 하나의 ResultSet을 `resultMap` 속성으로 연결한 결과맵에 매핑한다.

## 순서
1. Blog를 불러오는 select 구문이 실행된다.
2. Blog의 resultMap은 author 프로퍼티를 채우려고 `selectAuthor` 구문을 다시 부른다.
3. 목록이 크면 이런 구문 실행이 쌓여 수백, 수천 번의 SQL 실행으로 이어질 수 있다.

중첩 결과 매핑은 조인 결과를 한 번 받아 행을 돌며 부모·자식 객체를 조립하므로 2단계가 사라진다. 이때 MyBatis는 `<id>` 값으로 같은 부모 행을 알아보기 때문에 `<id>`를 빠뜨리면 안 된다.

## 주의
- 목록을 불러온 직후 반복문으로 내포된 데이터에 접근하면 지연 로딩이 호출되어 성능이 많이 나빠진다.
- `<id>`에는 결과 중 유일한 것을 가려낼 수 있는 프로퍼티를 고른다. 기본키가 가장 좋다.', '## 설계 의도
`<collection>`은 조인에서 내포된 select와 내포된 결과를 모두 쓸 수 있고, `resultMap` 속성은 다른 select 구문을 호출하는 대신 쓰는 대체 방법이다. 중첩 select는 구문을 작고 재사용 가능하게 두지만 실행 횟수가 결과 행 수에 비례한다. 중첩 결과는 조인 한 번으로 끝나지만 resultMap이 커지고, 조인 결과의 중복 행을 `<id>`로 묶어 객체로 접어야 한다. 문서는 `<id>`가 캐시와 중첩 결과 매핑에서 특히 성능에 영향을 준다고 설명한다.

## 고르는 기준
- 중첩 select는 큰 데이터나 목록에서 제대로 작동하지 않으므로, 목록을 다룰 때는 조인 기반 중첩 결과를 먼저 검토하는 편이 좋다.
- 문서도 association·collection의 중첩 단계와 조합에는 제한이 없지만, 매핑할 때 성능을 생각하고 단위 테스트와 성능 테스트로 가장 좋은 방법을 찾으라고 권한다.

## 위험
- 자동 매핑을 FULL로 두고 조인 결과의 Blog와 Author를 함께 자동 매핑하면, 결과의 id 칼럼 때문에 Author의 id가 Blog의 id로 채워질 수 있다. 기본값인 PARTIAL을 유지하고, 조인할 때는 칼럼에 별칭을 주어 이름을 구분한다.
- `notNullColumn`을 지정하지 않으면 자식 객체는 칼럼 중 하나라도 null이 아니면 만들어진다. 값이 있어야 하는 칼럼을 지정하면 그 칼럼이 null이 아닐 때만 자식 객체를 만든다.',
 '// 문제: 게시글 20개면 쿼리 21번
List<Post> posts = postMapper.findPage(page);
for (Post post : posts) {
    post.setAuthor(userMapper.findById(post.getUserId()));
}

// 개선: 쿼리 2번
List<Post> posts = postMapper.findPage(page);
List<Long> userIds = posts.stream().map(Post::getUserId).distinct().toList();
Map<Long, User> users = userMapper.findByIds(userIds).stream()
        .collect(Collectors.toMap(User::getId, u -> u));
posts.forEach(p -> p.setAuthor(users.get(p.getUserId())));',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/sqlmap-xml.html'),

-- data/seed/concepts/mybatis/paging.md
('페이징 쿼리 (LIMIT·OFFSET과 COUNT)', 'mybatis', 'JUNIOR',
 '목록 API는 한 번에 일부만 돌려준다. MySQL에서는 LIMIT·OFFSET으로 한 페이지를 가져오고, 같은 조건의 COUNT(*)로 전체 개수를 구해 페이지 정보를 만든다.',
 '책을 한 번에 다 펼치지 않고 한 쪽씩 넘겨 보듯, 목록을 몇 개씩 잘라서 가져오는 방법이에요. "이번 쪽 내용"과 "전체 몇 쪽인지"를 따로 물어봐요.', '목록 구문에 `LIMIT #{size} OFFSET #{offset}`을 두고, 같은 조건의 COUNT 구문을 따로 만든다. 공통 WHERE는 `<sql id>` 조각으로 정의하고 두 구문에서 `<include refid>`로 불러 쓴다.', '목록과 개수를 두 구문으로 나누면 각각 단순해지지만 조건이 어긋날 위험이 생긴다. `<sql>` 조각 재사용과 `#{}` 바인딩으로 그 위험과 주입 위험을 함께 줄이는 것이 MyBatis식 해법이다.',
 '## 핵심
- `OFFSET = (page - 1) * size`. 페이지 번호 계산은 Java(DTO)에서 하고 SQL에는 값만 넘긴다.
- 목록 쿼리와 COUNT 쿼리는 **같은 WHERE 조건**을 써야 한다. `<sql>` 조각으로 공유하면 어긋나지 않는다.
- 정렬(`ORDER BY`)이 없으면 페이지마다 순서가 달라져 중복·누락이 생긴다. 고유 키(id)를 마지막 정렬 기준으로 넣는다.
- size에 상한(예: 100)을 둔다.

## 주의
- OFFSET이 크면(뒤쪽 페이지) DB가 앞의 행을 모두 읽고 버리므로 느려진다. 무한 스크롤처럼 끝없이 넘기는 화면은 "마지막으로 본 id 다음부터"(커서 방식)를 쓴다.
- 정렬 컬럼을 사용자 입력으로 받을 때 `${}`를 쓰지 말고 `<choose>`나 enum 화이트리스트로 고른다.',
 '게시판 화면 아래의 "1 2 3 … 10" 버튼을 떠올려 보세요. 글이 천 개 있어도 화면에는 20개만 보여 주고, 버튼 개수를 정하려면 "전체 글이 몇 개인지"도 알아야 해요. 그래서 페이징은 보통 두 번 물어봐요. "이번 쪽 20개 주세요"와 "전체 몇 개예요?"예요.

## 용어
- **LIMIT**: 몇 개까지만 가져올지 정하는 SQL 문법이에요.
- **OFFSET**: 앞에서 몇 개를 건너뛸지 정해요. 3쪽이면 앞의 두 쪽만큼 건너뛰어요.
- **COUNT(\\*)**: 조건에 맞는 행이 모두 몇 개인지 세는 SQL이에요.
- **SQL 조각**: 여러 SQL에서 똑같이 쓰는 부분을 한 번만 적어 두고 불러 쓰는 것이에요.

목록 API, 검색 결과 화면, 관리자 표 화면을 만들 때 AI 코드에서 거의 항상 보게 되는 모양이에요. 목록 쿼리와 개수 쿼리의 조건이 서로 같은지 꼭 비교해 보세요.', '## 핵심
- `<sql id="searchWhere">`로 다른 구문에서 재사용할 SQL 조각을 정의하고, 목록·COUNT 구문에서 `<include refid="searchWhere"/>`로 넣는다.
- `#{size}`·`#{offset}`은 PreparedStatement 파라미터(`?`)로 바인딩된다. 숫자 같은 단순 타입이면 그 값 전체가 자리에 들어간다.
- 정렬 대상 칼럼처럼 SQL 구조가 바뀌는 부분에 `${}`를 쓰면 값이 그대로 SQL에 들어간다. 사용자 입력이면 SQL 주입 위험이 있다.

## 순서
1. 서비스가 페이지 번호와 크기로 offset을 계산해 검색 조건 객체에 담는다.
2. COUNT 구문으로 전체 개수를 구한다.
3. 같은 조건으로 목록 구문을 실행해 한 페이지를 가져온다.
4. 두 결과로 페이지 응답을 만든다.

offset 계산을 SQL 밖에서 하는 이유는 SQL에는 값만 바인딩하는 편이 읽기 쉽고 검증하기 쉬워서다. 두 쿼리가 같은 `<sql>` 조각을 쓰기 때문에 순서를 바꿔도 결과 조건은 같다.

## 주의
- 조건을 한쪽 구문에만 추가하면 페이지 수와 실제 목록이 어긋난다. 조건은 공유 조각에만 넣는 습관을 들인다.
- 정렬 기준을 요청으로 받으면 `<choose>`로 허용된 정렬만 고르게 한다.', '## 설계 의도
MyBatis는 페이징 전용 문법을 두지 않고 SQL을 그대로 쓰게 한다. 대신 `<sql>` 조각을 로딩 시점에 정적으로 끼워 넣는 재사용 수단을 준다. 조각 안의 프로퍼티 값은 포함하는 쪽마다 달라질 수 있어서, 같은 WHERE를 목록과 COUNT에서 공유하면서도 일부를 바꿔 쓸 수 있다.

## 포기한 것
SQL을 직접 쓰는 만큼 DB 방언(MySQL의 LIMIT·OFFSET 등)을 매퍼가 그대로 떠안는다. DB를 여러 개 지원해야 하면 databaseIdProvider를 설정하고 구문별 `databaseId`로 나누는 방법이 있다. 같은 구문에 databaseId가 있는 것과 없는 것이 함께 있으면 databaseId가 없는 쪽이 무시된다.

## 다른 선택지와 위험
- 정렬을 `${}`로 바꾸는 것은 빠른 방법이지만, 문서가 경고하듯 사용자 입력을 그대로 넘기면 SQL 주입에 노출된다.
- 목록 구문에 `<cache>`를 켜면 캐시가 네임스페이스에 묶이고, flushInterval이 없으면 구문이 호출될 때만 지워진다. 자주 바뀌는 목록에 캐시를 붙일 때는 이 동작을 먼저 확인한다.
- 오래 걸리는 COUNT가 걱정되면 구문의 `timeout`으로 최대 대기 시간을 둘 수 있다. 다만 드라이버에 따라 지원되지 않을 수 있다.',
 '<sql id="searchWhere">
  <where>
    status = ''PUBLISHED''
    <if test="category != null">AND category = #{category}</if>
  </where>
</sql>

<select id="findPage" resultType="Concept">
  SELECT id, name, category, difficulty FROM concepts
  <include refid="searchWhere"/>
  ORDER BY created_at DESC, id DESC
  LIMIT #{size} OFFSET #{offset}
</select>

<select id="count" resultType="long">
  SELECT COUNT(*) FROM concepts
  <include refid="searchWhere"/>
</select>

// Service
long total = conceptMapper.count(query);
List<Concept> items = conceptMapper.findPage(query);   // query.offset() = (page - 1) * size
return new PageResponse<>(items, total, query.page(), query.size());',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/select.html'),

-- data/seed/concepts/mybatis/param-annotation.md
('여러 파라미터 전달 (@Param)', 'mybatis', 'BEGINNER',
 'Mapper 메서드가 파라미터를 여러 개 받을 때 @Param("이름")을 붙이면 SQL에서 #{이름}으로 그 값을 가리킬 수 있다. 붙이지 않으면 위치 이름(param1, param2)으로만 가리킨다.',
 '택배 상자 여러 개에 이름표를 붙여 보내는 것과 같아요. @Param이 이름표이고, SQL은 그 이름표를 보고 #{이름}으로 맞는 값을 꺼내요.', '@Param("name")은 매퍼 메서드 파라미터에 이름을 붙여 SQL의 #{name}과 연결한다. 없으면 여러 파라미터는 #{param1}, #{param2}처럼 위치 이름으로 불린다.', '@Param은 SQL에서 쓸 이름을 파라미터 위치가 아니라 애너테이션 값으로 정하게 한다. 애너테이션이 조금 늘어나는 대신 위치 이름보다 읽기 쉬운 SQL을 얻고, SQL 프로바이더에서는 필요한 인자만 선언할 수 있다.',
 '## 핵심
- 파라미터가 여러 개인 Mapper 메서드는 기본적으로 순서대로 `#{param1}`, `#{param2}`라는 이름이 붙는다.
- `@Param("authorId") long authorId`처럼 붙이면 SQL에서 `#{authorId}`로 쓴다. 이름은 애너테이션 값이 정한다.
- `RowBounds`를 함께 넘기면 조회 결과 개수를 제한할 수 있다. `RowBounds`는 offset과 limit를 생성자로 받는다.
- SQL 프로바이더(`@SelectProvider` 등)에서는 `@Param`을 쓰면 프로바이더 메서드에 실제로 쓰는 인자만 선언해도 된다. 쓰지 않으면 매퍼 메서드와 같은 인자를 모두 선언해야 한다.

## 주의
- 파라미터가 둘 이상인데 `@Param` 없이 `#{userId}`처럼 이름으로 쓰는 코드는 한 번 의심해 보자. 여러 파라미터의 기본 이름은 목록의 위치로 정해지므로, 이름으로 가리키려면 `@Param`을 붙인다.
- `@Param` 값과 `#{}` 안의 이름이 정확히 같은지는 매퍼 테스트로 실제 실행해 확인하는 편이 안전하다.',
 'Mapper 메서드는 자바 코드이고, 실제로 실행되는 것은 문자열로 적은 SQL이에요. 메서드가 값을 하나만 받으면 헷갈릴 일이 적지만, 둘 이상 받으면 SQL은 "어느 값이 어디에 들어가는지"를 알아야 해요.

택배 상자에 이름표를 붙여 보낸다고 생각해 보세요. 이름표가 없으면 "첫 번째 상자, 두 번째 상자"처럼 순서로만 부를 수 있어요. MyBatis도 이름표가 없으면 `#{param1}`, `#{param2}`처럼 순서로 이름을 붙여요. `@Param("authorId")`를 붙이면 그 상자를 `#{authorId}`라는 이름으로 부를 수 있어요.

## 용어
- **Mapper 메서드**: SQL 한 개와 연결된 인터페이스 메서드예요.
- **`#{}`**: SQL 안에서 메서드로 받은 값을 넣을 자리예요.
- **`@Param`**: 파라미터에 SQL에서 쓸 이름을 붙이는 애너테이션이에요.

AI가 만든 코드에서 "작성자 id와 글 제목으로 찾기"처럼 조건이 두 개 이상인 조회·수정 메서드를 볼 때 이 개념을 만나게 돼요. 처음에는 파라미터마다 `@Param`이 붙어 있는지, 그 이름이 SQL의 `#{}`와 같은지부터 살펴보세요.', '## 핵심
파라미터가 여러 개인 매퍼 메서드에서 MyBatis는 기본으로 위치 이름 `#{param1}`, `#{param2}`를 붙인다. `@Param("slug")`를 붙인 파라미터는 `#{slug}`라는 이름으로 SQL에 연결된다. 그래서 `findByAuthorAndSlug(@Param("authorId") long authorId, @Param("slug") String slug)`라면 SQL에 `#{authorId}`와 `#{slug}`를 쓴다.

## 순서
1. 매퍼 메서드를 호출하면 MyBatis가 넘어온 인자들에 이름을 붙인다. `@Param`이 있으면 그 값, 없으면 위치 이름을 쓴다.
2. SQL에서는 그 이름을 `#{person}`처럼 `#{}` 안에 써서 해당 파라미터를 가리킨다.
3. `RowBounds` 인자는 SQL 값으로 쓰이지 않고 결과를 몇 건 건너뛰고 몇 건 가져올지(offset·limit) 정하는 데 쓰인다.

이 순서로 보면, `#{}`에 쓴 이름이 틀렸을 때 1단계에서 붙은 이름(`@Param` 값이나 위치 이름)과 비교해 보면 된다는 걸 알 수 있다.

## 주의
- 파라미터가 둘 이상이면 일부에만 붙이기보다 모두 `@Param`을 붙이는 규칙을 두는 편이 읽기 쉽다.
- SQL 프로바이더 메서드를 쓸 때 `@Param`이 없으면 매퍼 메서드와 같은 인자를 모두 선언해야 한다. `@Param`을 쓰면 필요한 인자만 받을 수 있다.
- 이름 오타는 매퍼 테스트에서 실제로 실행해 확인하는 습관을 들이자.', '`@Param`이 없는 기본 이름은 위치 기반(`param1`, `param2`)이다. `@Param`은 이 이름을 애너테이션 값으로 바꿔, SQL이 `#{param2}` 대신 `#{slug}`처럼 의미 있는 이름을 쓰게 한다. 시그니처가 조금 길어지지만 조건 두세 개짜리 조회라면 `@Param`을 붙이는 편이 읽기 쉽다.

파라미터를 하나의 객체로 묶어 넘기는 방법도 고려할 만하다. SqlSession의 구문 실행 메서드도 구문 ID와 파라미터 객체 하나(원시 타입, 자바빈, POJO, Map)를 받는다. 조건이 많아지는 검색 메서드라면 조건 객체 하나로 묶는 편이 시그니처를 다루기 쉽다. 결과 개수 제한은 offset과 limit를 생성자로 받는 `RowBounds`로도 할 수 있다.

SQL 프로바이더에서는 `@Param`이 프로바이더 메서드의 인자 선언까지 바꾼다. `@Param`을 쓰면 필요한 인자만 받을 수 있어, 매퍼 시그니처가 바뀔 때 프로바이더가 함께 깨지는 범위가 줄어든다.',
 'import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.session.RowBounds;

record ArticleRow(long id, String title, long authorId) {}

record ArticleSearch(String keyword, long authorId) {}

@Mapper
interface ArticleMapper {

    // 파라미터 2개: 이름을 붙였으므로 #{authorId}, #{slug}로 쓴다
    @Select("SELECT id, title, author_id FROM articles WHERE author_id = #{authorId} AND slug = #{slug}")
    ArticleRow findByAuthorAndSlug(@Param("authorId") long authorId, @Param("slug") String slug);

    // @Param이 없으면 위치 이름(param1, param2)으로만 가리킨다. 순서를 바꾸면 값이 뒤바뀐다
    @Select("SELECT id, title, author_id FROM articles WHERE author_id = #{param1} AND slug = #{param2}")
    ArticleRow findByPosition(long authorId, String slug);

    // 객체에 이름을 붙이면 #{이름.속성}으로 꺼낸다
    @Select("""
            SELECT id, title, author_id FROM articles
            WHERE author_id = #{cond.authorId} AND title LIKE CONCAT(''%'', #{cond.keyword}, ''%'')
            """)
    List<ArticleRow> search(@Param("cond") ArticleSearch cond);

    // RowBounds는 SQL 값이 아니라 결과 개수 제한용이다
    @Select("SELECT id, title, author_id FROM articles WHERE author_id = #{authorId} ORDER BY id DESC")
    List<ArticleRow> findRecent(@Param("authorId") long authorId, RowBounds bounds);

    @Update("UPDATE articles SET title = #{title} WHERE id = #{id}")
    int updateTitle(@Param("id") long id, @Param("title") String title);
}',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/java-api.html'),

-- data/seed/concepts/mybatis/result-map.md
('resultMap과 연관 매핑', 'mybatis', 'JUNIOR',
 'resultMap은 조회 결과 컬럼을 객체 필드에 어떻게 넣을지 직접 정의하는 MyBatis 설정이다. 조인 결과를 객체 안의 객체(association)나 목록(collection)으로 묶을 때 쓴다.',
 '조회 결과 표의 각 칸을 자바 객체의 어느 칸에 넣을지 적어 둔 "짝 맞추기 표"예요. 게시글 안에 작성자, 댓글 목록처럼 객체 안에 객체가 들어갈 때 특히 필요해요.', '`<resultMap>`은 `<id>`·`<result>`로 칼럼과 프로퍼티를 잇고, `<association>`(has-one)과 `<collection ofType>`(목록)으로 조인 결과를 중첩 객체로 묶는다. `<constructor>`로 생성자 주입도 한다.', 'MyBatis는 DB 구조가 객체 모델과 다를 수 있다고 보고 그 간극을 결과 매핑으로 메운다. 매핑을 SQL과 분리해 유연함을 얻는 대신, 칼럼 별칭과 id 설계를 개발자가 직접 맞춰야 한다.',
 '## 핵심
- `<id>`는 행을 구분하는 키다. collection 매핑에서 같은 부모 행을 하나로 묶는 기준이 된다.
- `<association>`: 1:1 (게시글 → 작성자), `<collection>`: 1:N (게시글 → 댓글 목록).
- 단순 이름 차이는 `map-underscore-to-camel-case`나 SQL 별칭으로 해결하고, 중첩 구조일 때 resultMap을 쓴다.

## 주의
- 조인한 테이블 컬럼 이름이 겹치면(`id`) 별칭으로 구분해야 값이 섞이지 않는다.
- `<id>`를 빠뜨리면 collection이 부모 행마다 따로 만들어질 수 있다.',
 '이사할 때 상자마다 "부엌", "침실" 라벨을 붙이는 것과 비슷해요. 조회 결과는 한 줄로 쭉 이어진 표인데, 자바에서는 "게시글 상자 안에 작성자 상자, 댓글 상자 여러 개"처럼 정리해야 해요. resultMap은 표의 어느 칸이 어느 상자의 어느 자리로 가는지 적은 라벨표예요.

## 용어
- **칼럼**: DB 조회 결과 표의 세로 칸 이름이에요. 예: `author_id`.
- **프로퍼티**: 자바 객체의 필드 이름이에요. 예: `author.id`.
- **association**: 하나만 딸린 객체(게시글의 작성자 한 명)를 채우는 부분이에요.
- **collection**: 여러 개 딸린 목록(게시글의 댓글들)을 채우는 부분이에요.

칼럼 이름과 필드 이름이 그대로 같으면 MyBatis가 알아서 맞춰 주기 때문에 resultMap이 필요 없어요. 조인으로 여러 테이블을 한 번에 읽어 객체 안에 객체를 만들 때, AI가 쓴 매퍼에서 긴 `<resultMap>`을 보게 될 거예요.', '## 핵심
- `<id>`와 `<result>`는 칼럼 하나를 프로퍼티 하나에 잇는다. 차이는 `<id>`가 객체 인스턴스를 구분하는 기준이라는 점이며, 캐시와 중첩 결과 매핑에서 성능을 높인다.
- `property`에는 `address.street.number`처럼 점 표기로 깊은 프로퍼티를 적을 수 있다.
- `<collection>`은 `ofType`으로 목록 안 요소 타입을 적는다. 프로퍼티 타입(List)과 요소 타입을 구분하기 위해서다.
- 조인할 때는 칼럼 별칭을 겹치지 않게 주고, 다른 resultMap을 재사용하면 `columnPrefix`로 접두어를 지정한다.

## 순서
1. SQL이 조인 결과를 한 줄씩 돌려준다.
2. MyBatis가 각 줄에서 부모의 `<id>` 칼럼을 보고 이미 만든 객체인지 확인한다.
3. 새 부모면 객체를 만들고, 같은 부모면 기존 객체를 쓴다.
4. 같은 줄의 자식 칼럼으로 association 객체를 채우거나 collection에 요소를 더한다.

2단계가 있어서 부모가 같은 여러 줄이 하나의 객체로 접힌다. `<id>`가 없거나 유일하지 않으면 이 판단이 흐려지므로, 가능하면 기본키를 `<id>`로 둔다.

## 주의
- `autoMapping`을 FULL로 두면 조인 결과에서 Blog와 Author의 `id`가 섞일 수 있다. 기본값은 PARTIAL이다.
- 자식 객체는 칼럼 하나라도 null이 아니면 만들어진다. 바꾸려면 `notNullColumn`을 쓴다.', '## 설계 의도
문서는 MyBatis가 "데이터베이스는 원하는 모양이 아니다"라는 기준으로 만들어졌다고 말한다. 정규화가 완벽하지 않고 하나의 DB가 모든 애플리케이션에 맞을 수도 없으니, 매핑을 SQL과 따로 서술해 객체 모델을 지키게 한 것이다. 간단한 구문은 resultType과 이름 기준 자동 매핑으로 충분하고, resultMap은 관계를 서술할 때 필요하다.

## 다른 선택지
- 연관 객체를 `select` 속성으로 별도 구문에서 읽을 수 있다. 단순하지만 큰 목록에서는 N+1 문제가 생긴다. 조인한 ResultSet을 `resultMap` 속성으로 연결한 중첩 결과가 그 대안이다.
- 불변 객체가 필요하면 `<constructor>`의 `idArg`·`arg`로 생성자에 값을 넣는다. 3.4.3부터 `name`으로 매개변수를 지정해 순서와 상관없이 쓸 수 있다.
- 한 결과에서 타입이 갈리면 `<discriminator>`가 칼럼 값에 따라 다른 resultMap을 고른다. 일치하는 경우가 없으면 바깥 resultMap을 쓴다.

## 위험
association·collection 중첩 단계에는 제한이 없어서 하나의 resultMap이 지나치게 커지기 쉽다. 문서도 매핑할 때 성능을 생각하라고 경고한다. 큰 매핑은 한 번에 만들지 말고 조금씩 늘리며 테스트로 확인하는 편이 디버깅에 유리하다.',
 '<resultMap id="postWithComments" type="PostDetail">
  <id property="id" column="post_id"/>
  <result property="title" column="title"/>
  <association property="author" javaType="Author">
    <id property="id" column="author_id"/>
    <result property="nickname" column="author_nickname"/>
  </association>
  <collection property="comments" ofType="Comment">
    <id property="id" column="comment_id"/>
    <result property="content" column="comment_content"/>
  </collection>
</resultMap>

<select id="findDetail" resultMap="postWithComments">
  SELECT p.id AS post_id, p.title,
         u.id AS author_id, u.nickname AS author_nickname,
         c.id AS comment_id, c.content AS comment_content
  FROM posts p
  JOIN users u ON u.id = p.user_id
  LEFT JOIN comments c ON c.post_id = p.id
  WHERE p.id = #{id}
</select>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/sqlmap-xml.html#Result_Maps'),

-- data/seed/concepts/mybatis/spring-boot-starter.md
('MyBatis 스프링 부트 설정', 'mybatis', 'BEGINNER',
 'mybatis-spring-boot-starter는 DataSource를 보고 SqlSessionFactory를 자동으로 만들고, @Mapper 인터페이스를 빈으로 등록해 준다. 설정은 application.yml의 mybatis.* 항목으로 한다.',
 'MyBatis를 스프링 부트에서 쓰려면 원래 이것저것 조립해야 하는데, 그 조립을 대신 해 주는 "조립 완료 키트"예요. 의존성 한 줄과 설정 몇 줄이면 매퍼를 바로 주입받아 쓸 수 있어요.', 'starter는 기존 DataSource를 찾아 `SqlSessionFactoryBean`으로 `SqlSessionFactory`를 만들고, `SqlSessionTemplate`을 등록한 뒤 `@Mapper` 인터페이스를 스캔해 빈으로 등록한다. 설정은 `mybatis.*` 프로퍼티로 한다.', '자동 구성은 반복 설정을 거의 0으로 줄이는 대신 무엇이 언제 만들어지는지를 숨긴다. 수동 설정으로 넘어가는 순간 자동 구성이 해 주던 일(예: SpringBootVFS)을 직접 챙겨야 한다.',
 '## 핵심
- `mybatis.mapper-locations`: XML 매퍼 파일 위치.
- `mybatis.configuration.map-underscore-to-camel-case: true`: `user_id` → `userId` 자동 매핑.
- `mybatis.type-aliases-package`: resultType에 패키지 없이 클래스 이름만 쓸 수 있게 한다.
- `@Mapper`를 붙이거나 `@MapperScan`으로 패키지를 지정해 Mapper를 등록한다.

## 버전 맞추기
- Spring Boot 3(Java 17+)에는 `mybatis-spring-boot-starter` **3.x**를 쓴다. 2.x는 Boot 2용이라 Boot 3에서 자동 구성이 동작하지 않는다.
- AI가 오래된 예제의 버전(2.x)을 그대로 넣는 경우가 많다. 의존성 버전을 먼저 확인한다.

## 주의
XML 위치 설정이 틀리면 앱은 뜨지만 호출 시점에 `Invalid bound statement (not found)` 오류가 난다.',
 '가구를 살 때 부품만 오는 제품과 조립된 채 오는 제품이 있죠. MyBatis를 스프링에서 쓰려면 원래 `SqlSessionFactory`와 매퍼 인터페이스를 직접 만들어 연결해야 해요. starter는 이걸 조립된 채로 배달해 주는 서비스예요.

## 용어
- **starter**: 필요한 라이브러리와 자동 설정을 한 번에 묶어 둔 스프링 부트 의존성이에요.
- **DataSource**: DB 연결을 빌려주는 객체예요. 보통 `spring.datasource.*` 설정으로 만들어져요.
- **빈(Bean)**: 스프링이 만들어 관리하고, 필요한 곳에 넣어 주는 객체예요.
- **`@Mapper`**: "이 인터페이스를 MyBatis 매퍼로 등록해 줘"라는 표시예요.

AI가 만든 스프링 부트 프로젝트의 `build.gradle`에서 `mybatis-spring-boot-starter`를, `application.yml`에서 `mybatis:`로 시작하는 설정을 보게 될 거예요. 매퍼를 서비스 생성자에 그냥 받아 쓰는 코드가 동작하는 이유가 바로 이 키트 덕분이에요.', '## 핵심
- 스프링에서 MyBatis를 쓰려면 최소한 `SqlSessionFactory` 하나와 매퍼 인터페이스 하나가 필요하다. starter가 이 둘을 자동으로 준비한다.
- 설정 접두어는 `mybatis`다. `mapper-locations`(XML 매퍼 위치), `type-aliases-package`(별칭으로 쓸 클래스 패키지), `type-handlers-package`, `executor-type`(SIMPLE·REUSE·BATCH), `configuration.*`(MyBatis Core 설정)을 둔다.
- `configuration.*`는 `config-location`(별도 MyBatis XML 설정 파일)과 동시에 쓸 수 없다.

## 순서
1. 이미 있는 DataSource를 자동 감지한다.
2. 그 DataSource로 `SqlSessionFactoryBean`을 통해 `SqlSessionFactory`를 만들어 등록한다.
3. `SqlSessionFactory`에서 `SqlSessionTemplate`을 만들어 등록한다.
4. 매퍼를 스캔해 `SqlSessionTemplate`과 연결하고 스프링 컨텍스트에 등록한다.

각 단계가 앞 단계의 결과를 입력으로 쓰기 때문에 이 순서가 고정된다. DataSource 설정이 없으면 뒤 단계가 모두 만들어지지 않는다.

## 주의
- 기본 스캔 대상은 `@Mapper`가 붙은 인터페이스다. 다른 어노테이션이나 마커 인터페이스로 스캔하려면 `@MapperScan`을 쓴다.
- 컨텍스트에 `MapperFactoryBean`이 하나라도 있으면 자동 스캔을 시작하지 않는다. 매퍼를 `@Bean`으로 직접 등록하면 다른 매퍼가 사라질 수 있다.', '## 설계 의도
starter의 목표는 반복 코드를 거의 0으로 줄이고 XML 설정을 줄이는 것이다. 그래서 기본값을 정해 두고, 바꿀 지점은 확장 인터페이스로 열어 두었다. `ConfigurationCustomizer` 빈을 만들면 자동 구성된 MyBatis `Configuration`을, `SqlSessionFactoryBeanCustomizer` 빈(2.2.2 이상)을 만들면 `SqlSessionFactoryBean`을 고칠 수 있다. 문서 예제처럼 Interceptor·TypeHandler·LanguageDriver·DatabaseIdProvider를 빈으로 등록하면 자동 구성이 감지해 쓴다.

## 다른 선택지
- 데이터소스가 여러 개면 `SqlSessionFactoryBean`을 직접 만드는 수동 설정이 필요하다. 이때는 자동 구성이 쓰던 `SpringBootVFS`를 `factoryBean.setVfs(SpringBootVFS.class)`로 직접 지정해야 한다. 실행 가능한 jar에서 타입 별칭·타입 핸들러 클래스를 찾는 데 쓰이기 때문이다.
- `inject-sql-session-on-mapper-scan`을 false로 하면 2.2.1 이전 동작으로 돌아간다. spring-native와 함께 쓰면 기본값 true를 유지한다.

## 위험
- 자동 감지되는 LanguageDriver가 하나뿐이면 자동으로 기본 스크립트 언어가 된다. 의존성 하나 추가로 동적 SQL 해석 방식이 바뀔 수 있다.
- starter는 MyBatis-Spring·Spring Boot·Java 버전 요구사항이 정해져 있다. 버전 표를 확인하지 않고 예제 버전을 복사하면 자동 구성이 맞지 않을 수 있다.',
 '# application.yml
mybatis:
  mapper-locations: classpath:mapper/**/*.xml
  type-aliases-package: com.example.domain
  configuration:
    map-underscore-to-camel-case: true
    default-fetch-size: 100',
 'PUBLISHED', 'SEED', 'https://mybatis.org/spring-boot-starter/mybatis-spring-boot-autoconfigure/'),

-- data/seed/concepts/mybatis/type-handler.md
('TypeHandler (JSON·커스텀 타입 매핑)', 'mybatis', 'SENIOR',
 'TypeHandler는 MyBatis가 PreparedStatement에 파라미터를 넣고 ResultSet에서 값을 꺼낼 때 알맞은 자바 타입의 값을 다루게 해 준다. 지원하지 않거나 비표준인 타입은 TypeHandler를 직접 구현해 자바 타입에 매핑한다.',
 'TypeHandler는 자바 값과 DB 값 사이의 통역사 같은 거예요. MyBatis가 지원하지 않는 타입이라면 통역 규칙을 직접 만들어 그 타입에 연결할 수 있어요.', 'TypeHandler는 MyBatis가 `PreparedStatement`에 파라미터를 넣고 `ResultSet`에서 값을 꺼낼 때마다 쓰인다. 지원하지 않는 타입은 TypeHandler 인터페이스를 구현하거나 `BaseTypeHandler<T>`를 상속해 만들고, 그 핸들러를 자바 타입에 매핑한다.', 'MyBatis는 DB 메타데이터로 타입을 추론하지 않고 등록된 핸들러를 자바 타입·JDBC 타입 조합으로 고른다. 예측 가능한 대신, 핸들러 선택이 틀어지면 조용히 잘못된 변환이 일어날 수 있다.',
 '## 핵심
- 지원하지 않는 타입은 TypeHandler 인터페이스를 구현해 직접 만든다. 문서 예제처럼 `BaseTypeHandler<T>`를 상속하면 저장용 `setNonNullParameter`와 조회용 `getNullableResult`를 구현하게 된다.
- enum, java.time, 기본 타입은 MyBatis가 이미 처리한다.
- 전역 적용은 설정 파일의 `<typeHandlers>`에 핸들러와 `javaType`을 등록하고, 특정 자리에만 쓰려면 SQL 구문에 사용할 핸들러를 명시한다.

## 주의
- 기존 타입(예: String과 VARCHAR)에 핸들러를 등록하면 이미 있는 핸들러를 덮어쓴다. 그래서 전역 등록보다 필요한 매핑에만 지정하는 편이 안전하다.
- MyBatis는 DB 메타데이터로 타입을 판단하지 않으므로, 파라미터와 결과에 맞는 핸들러가 매핑되어 있는지 직접 확인해야 한다.
- `@MappedJdbcTypes`를 붙인 핸들러는 결과 매핑에서 선택되지 않을 수 있으니, 필요하면 `includeNullJdbcType=true`를 준다.',
 'TypeHandler는 해외 여행의 환전소에 비유할 수 있어요. 비유하면 한국 돈(자바 값)을 내면 현지 돈(DB 값)으로 바꿔 주고, 돌아올 때는 반대로 바꿔 주는 곳이에요. 문자열이나 숫자, 날짜처럼 흔한 돈은 기본 환전소가 이미 다 처리해 줘요. MyBatis가 지원하지 않는 특별한 타입은 환전 규칙을 직접 만들어 그 타입에 연결해야 해요.

## 용어
- **TypeHandler**: MyBatis가 SQL에 파라미터를 넣고 결과에서 값을 꺼낼 때, 값을 알맞은 자바 타입으로 다뤄 주는 클래스예요.
- **JDBC 타입**: `@MappedJdbcTypes(JdbcType.VARCHAR)`처럼 핸들러에 지정하는 DB 쪽 값의 종류예요.
- **enum**: MyBatis는 기본으로 `EnumTypeHandler`를 써서 enum 값을 이름으로 바꿔 저장해요.

enum을 이름 대신 숫자 코드로 저장해야 할 때 이 개념을 만나게 돼요. 이때 설정 파일에 `EnumOrdinalTypeHandler`를 등록하면 순서 값으로 저장돼요. AI가 만든 코드에서 `extends BaseTypeHandler`가 보이면, 처음에는 그 핸들러가 어떤 자바 타입을 바꾸는지부터 찾아보세요.', '## 핵심
- 지원하지 않거나 비표준인 타입은 TypeHandler 인터페이스를 구현해 직접 만든다. 편하게 `BaseTypeHandler<T>`를 상속하면 저장용 `setNonNullParameter` 하나와 조회용 `getNullableResult` 세 가지(칼럼 이름·칼럼 번호·CallableStatement)를 구현하면 된다.
- MyBatis는 제네릭 타입 인자를 보고 핸들러가 다루는 자바 타입을 안다. `@MappedTypes`로 자바 타입 목록을, `@MappedJdbcTypes`로 JDBC 타입 목록을 직접 지정할 수 있다.
- 3.4.5부터 JSR-310(java.time)을 기본으로 지원한다.

## 순서
1. 파라미터를 바인딩할 때 MyBatis가 값의 자바 타입(필요하면 JDBC 타입)으로 핸들러를 고른다.
2. 핸들러의 `setNonNullParameter`가 `PreparedStatement`에 값을 넣는다.
3. 결과를 읽을 때 resultMap은 `javaType=해당 타입, jdbcType=null` 조합으로 핸들러를 고른다.
4. `getNullableResult`가 `ResultSet` 값을 자바 객체로 바꾼다.

3단계에서 jdbcType이 null로 들어가기 때문에, `@MappedJdbcTypes`를 붙인 핸들러는 결과 매핑에서 선택되지 않을 수 있다. 이때는 `includeNullJdbcType=true`를 준다. 그 자바 타입의 핸들러가 하나만 등록돼 있으면 설정하지 않아도 그 핸들러를 쓴다.

## 주의
- 기존 String·VARCHAR 핸들러를 덮어쓰면 그 타입을 쓰는 모든 매핑이 영향을 받는다.', '## 설계 의도
MyBatis는 구문이 실행될 때까지 데이터 타입을 모르고, DB 메타데이터도 보지 않는다. 그래서 타입 판단을 런타임 추론이 아니라 등록된 핸들러 매핑에 맡긴다. 결과가 예측 가능하고 빠르지만, 정확한 핸들러를 파라미터와 결과에 연결할 책임은 설정하는 쪽에 있다.

## 범위 고르기
- 전역 등록: `<typeHandlers>`에 핸들러를 두면 그 자바 타입 전체에 적용된다. 예를 들어 `EnumOrdinalTypeHandler`를 `RoundingMode`에 등록하면 이름 대신 순서 값을 저장한다.
- 구문 단위 지정: 같은 enum을 어떤 곳은 숫자, 어떤 곳은 문자열로 저장해야 하면 `<result typeHandler>`나 `#{field, typeHandler=...}`로 그 자리에만 다른 핸들러를 쓴다.
- 제네릭 핸들러: 클래스를 받는 생성자를 두면 MyBatis가 핸들러를 만들 때 실제 클래스를 넘긴다. `EnumTypeHandler`가 이렇게 Enum을 확장한 모든 클래스를 다룬다.

## 위험
- `@MappedTypes`는 javaType 속성이 함께 지정되면, `@MappedJdbcTypes`는 jdbcType 속성이 함께 지정되면 무시된다. 어노테이션만 믿고 XML 속성을 함께 쓰면 의도와 다른 핸들러가 고를 수 있다.
- JDBC 타입 자동 검색은 어노테이션을 명시한 경우에만 된다. 전역 enum 기본 핸들러는 `defaultEnumTypeHandler` 설정(3.4.5부터)으로 바꿀 수 있으므로, 기존 데이터의 저장 형식과 맞는지 먼저 확인한다.',
 'public class JsonTypeHandler<T> extends BaseTypeHandler<T> {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final Class<T> type;

    public JsonTypeHandler(Class<T> type) { this.type = type; }

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, T value, JdbcType jdbcType)
            throws SQLException {
        try {
            ps.setString(i, MAPPER.writeValueAsString(value));
        } catch (JsonProcessingException e) {
            throw new SQLException("JSON 변환 실패", e);
        }
    }

    @Override
    public T getNullableResult(ResultSet rs, String column) throws SQLException {
        return parse(rs.getString(column));
    }
    // getNullableResult(ResultSet, int), getNullableResult(CallableStatement, int), parse 생략
}

<result property="steps" column="steps" javaType="com.example.FlowStep[]"
        typeHandler="com.example.common.mybatis.JsonTypeHandler"/>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/configuration.html#typeHandlers'),

-- ───────────── vue ─────────────

-- data/seed/concepts/vue/composables.md
('컴포저블', 'vue', 'JUNIOR',
 '컴포저블은 상태와 로직을 묶어 여러 컴포넌트에서 재사용하는 함수다. 이름은 보통 use로 시작한다(useFetch, useAuth).',
 '컴포저블은 여러 화면에서 똑같이 쓰는 "상태가 있는 기능"을 함수 하나로 꺼내 둔 도구 상자예요. 필요한 컴포넌트가 불러 쓰기만 하면 돼요.', '컴포저블은 `ref`·`watchEffect`·`onMounted` 같은 컴포지션 API로 상태를 가진 로직을 감싸고, 필요한 ref들을 객체로 반환하는 `use`로 시작하는 함수다.', '컴포저블은 믹스인의 속성 출처 불명·이름 충돌·암묵적 결합을 명시적인 인자와 반환값으로 바꾼 설계다. 대신 setup 맥락에서 동기적으로 호출해야 한다는 제약을 받아들인다.',
 '## 핵심
- 안에서 `ref`, `computed`, `watch`, 생명주기 훅을 써서 상태 로직을 캡슐화하고 필요한 값을 반환한다.
- 호출할 때마다 새 상태가 만들어진다. 전역으로 공유할 상태는 Pinia 스토어가 더 적합하다.
- 반환할 때 ref를 그대로 돌려주면 구조 분해해도 반응성이 유지된다.

## 주의
- `<script setup>` 안이나 setup 시점에 동기적으로 호출해야 생명주기 훅이 올바르게 연결된다.',
 '날짜를 예쁘게 바꾸는 함수처럼 입력을 넣으면 바로 결과가 나오는 함수는 "상태가 없는" 함수예요. 반면 마우스 위치처럼 시간이 지나며 계속 바뀌는 값을 들고 있는 기능은 "상태가 있는" 로직이에요. 컴포저블은 이런 상태 있는 로직을 함수로 꺼내 여러 컴포넌트가 나눠 쓰게 해 줘요.

비유하면 컴포저블은 "조립 키트"예요. 키트를 하나 뜯을 때마다 새 부품 세트가 나오듯, 컴포넌트가 `useMouse()`를 부를 때마다 자기만의 x, y 값을 따로 받아요. 그래서 서로 값을 망가뜨리지 않아요.

## 용어
- 컴포지션 API: `ref`, `onMounted`처럼 함수로 상태와 생명주기를 다루는 Vue의 API 모음
- 상태: 시간이 지나며 바뀌는 값 (마우스 위치, 불러온 데이터 등)
- 부수 효과: 이벤트 리스너 등록, 데이터 불러오기처럼 함수 바깥에 영향을 주는 일

## 언제 보게 되나
AI가 만든 코드에서 `useFetch`, `useAuth`처럼 `use`로 시작하는 함수가 `composables/` 폴더에 있다면 거의 컴포저블이에요. 컴포넌트에서는 `const { data, error } = useFetch(url)`처럼 꺼내 써요.', '## 핵심
- 이름은 camelCase로 쓰고 `use`로 시작하는 것이 관례다.
- 안에서 `ref`, `watch`, `watchEffect`, `onMounted`, `onUnmounted` 등 컴포지션 API를 모두 쓸 수 있다.
- 권장 반환 형태는 여러 ref를 담은 평범한 객체다. 그래야 `const { x, y } = useMouse()`처럼 구조 분해해도 반응성이 남는다.
- 인자로 ref나 getter가 올 수 있다면 `toValue()`로 값을 꺼낸다. ref면 `.value`, 함수면 호출 결과, 둘 다 아니면 그대로 돌려준다.

## 순서
1. 컴포넌트의 `<script setup>`(또는 `setup()`)이 실행되며 컴포저블을 동기적으로 호출한다.
2. 컴포저블 안의 `onMounted`·`watchEffect`가 지금 활성인 컴포넌트 인스턴스에 등록된다.
3. 마운트 뒤 `onMounted`에서 리스너를 붙이고, 언마운트 때 `onUnmounted`에서 떼어 낸다.

이 순서가 중요한 이유는 Vue가 활성 컴포넌트 인스턴스를 알 수 있는 곳이 setup 맥락뿐이기 때문이다. 그래야 생명주기 훅을 등록하고, 언마운트 때 watcher를 함께 해제해 메모리 누수를 막는다.

## 주의
- URL이 바뀔 때마다 다시 불러오려면 `toValue(url)`을 `watchEffect` 콜백 안에서 호출해야 의존성이 추적된다. 바깥에서 한 번 꺼내 두면 다시 실행되지 않는다.
- `reactive()` 객체를 반환하면 구조 분해 시 반응성 연결이 끊긴다.
- 리스너를 붙였다면 `onUnmounted`에서 반드시 정리한다.', '## 설계 의도
Vue 2의 믹스인도 로직을 재사용했지만, 여러 믹스인을 섞으면 어떤 속성이 어디서 왔는지 흐려지고, 같은 키를 등록하면 충돌하며, 믹스인끼리 공유 키로 암묵적으로 엮였다. 컴포저블은 값을 반환하고 인자로 넘기는 일반 함수 모양을 택해 이 세 문제를 없앴다. 그래서 Vue 3는 믹스인을 마이그레이션용으로만 남겨 두고 권장하지 않는다.

## 대가
활성 인스턴스에 기대는 구조라 `<script setup>`이나 `setup()`에서 동기적으로 불러야 한다. `await` 뒤에서도 부를 수 있는 곳은 컴파일러가 맥락을 복원해 주는 `<script setup>`뿐이다.

## 다른 선택지
- 렌더리스 컴포넌트(스코프 슬롯): 로직과 시각적 레이아웃을 함께 재사용할 때 맞다. 다만 인스턴스가 추가로 생겨 앱 전체에 퍼지면 성능 부담이 된다. 순수 로직만 나눌 때는 컴포저블이 낫다.
- 공유 상태: 컴포저블은 호출마다 새 상태를 만든다. 여러 컴포넌트가 한 상태를 함께 봐야 하면 상태 관리 방식을 따로 고른다.

## 위험
SSR 앱이라면 DOM을 만지는 부수 효과는 `onMounted` 같은 마운트 이후 훅에 둔다. 이 훅들은 브라우저에서만 호출되어 DOM 접근이 보장되기 때문이다.',
 '// composables/useFetch.js
import { ref } from "vue";

export function useFetch(loader) {
  const data = ref(null);
  const error = ref(null);
  const loading = ref(false);

  async function run(...args) {
    loading.value = true;
    error.value = null;
    try {
      data.value = await loader(...args);
    } catch (e) {
      error.value = e;
    } finally {
      loading.value = false;
    }
  }

  return { data, error, loading, run };
}',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/reusability/composables'),

-- data/seed/concepts/vue/computed-watch.md
('computed와 watch', 'vue', 'JUNIOR',
 'computed는 파생 값을 선언적으로 계산하는 데 쓰고, DOM 변경이나 비동기 작업 결과로 다른 상태를 바꾸는 부수 효과는 상태 변화에 반응하는 watch(감시자)로 수행한다.',
 'computed는 다른 값으로 새 값을 계산해 보여 주는 "자동 계산 칸"이고, watch는 값이 바뀌면 서버 요청 같은 일을 대신 해 주는 "알림 담당"이에요.', '`computed()`로 파생 값을 선언적으로 계산하고, 상태 변화에 반응하는 부수 효과는 `watch(source, callback, options)`나 의존성을 자동으로 추적하는 `watchEffect()`로 수행한다.', 'computed는 파생 값 계산만 맡고 부수 효과는 감시자로 분리한다. watch는 의존성 추적과 부수 효과를 나눠 실행 시점을 정밀하게 제어하고, watchEffect는 둘을 합쳐 간결한 대신 의존성이 명시적이지 않다.',
 '## 핵심
- computed: 다른 반응형 상태에서 파생 값을 선언적으로 계산한다.
- watch: 반응형 상태가 바뀔 때마다 콜백을 실행해 부수 효과를 수행한다. 질문이 바뀌면 API를 불러 답을 가져오는 식이다.
- watch의 소스는 ref(계산된 ref 포함), 반응형 객체, getter 함수, 이들을 담은 배열이 될 수 있다.
- `immediate: true`로 콜백을 처음에 바로 한 번 실행할 수 있고, `watchEffect()`는 콜백에서 읽은 반응형 값을 자동으로 추적한다.

## 주의
- `watch(obj.count, ...)`처럼 반응형 객체의 속성을 바로 넘기면 숫자가 전달되어 동작하지 않는다. `() => obj.count` getter로 감싼다.
- watch는 기본으로 얕게 동작해 중첩 속성 변경에는 반응하지 않는다. `deep: true`로 바꿀 수 있지만 큰 데이터 구조에서는 모든 중첩 속성을 순회해 비용이 크다.
- 요청이 끝나기 전에 소스가 다시 바뀌면 오래된 값으로 콜백 로직이 실행된다. `onWatcherCleanup()`이나 `onCleanup`으로 이전 요청을 취소한다.',
 '엑셀 표에 빗대어 볼게요. 합계 칸은 다른 칸의 숫자로 값을 계산해 보여 주기만 해요. computed가 이런 칸이에요. 다른 반응형 값에서 새 값을 어떻게 계산하는지 선언적으로 적어 둬요.

그런데 값이 바뀌었을 때 계산 말고 다른 일을 해야 할 때가 있어요. 공식 문서 예제에서는 사용자가 입력한 질문에 물음표가 들어가면 서버에 요청을 보내 답을 받아 와요. 이런 일은 watch가 맡아요. 지켜보는 값이 바뀔 때마다 넘겨 둔 콜백을 실행해 줘요.

## 용어
- 반응형 상태: Vue가 변화를 지켜보는 값이에요. `ref()`나 `reactive()`로 만들어요.
- 부수 효과: DOM을 바꾸거나 비동기 작업 결과로 다른 상태를 바꾸는 것처럼, 값을 계산하는 것 말고 다른 일을 하는 것이에요.
- 선언적: 계산 순서를 일일이 시키지 않고 "이 값은 저 값들로 이렇게 만든다"는 관계만 적어 두는 방식이에요.
- 콜백: 값이 바뀌었을 때 실행해 달라고 watch에 넘기는 함수예요. 새 값과 이전 값을 받아요.

## 언제 보게 되나
AI가 만든 Vue 코드에서 `watch(keyword, async (value) => ...)`처럼 검색어가 바뀌면 목록을 다시 불러오는 코드가 보이면 watch를 쓰는 거예요. 화면에 보여 줄 값을 계산하기만 하면 computed부터, 값이 바뀔 때 요청을 보내야 하면 watch를 떠올려 보세요.', '## 핵심
- `watch(source, callback, options)`의 소스는 ref(계산된 ref 포함), 반응형 객체, getter 함수, 여러 소스의 배열이 될 수 있다. 콜백은 새 값과 이전 값을 받는다.
- 반응형 객체를 직접 넘기면 암묵적으로 깊은 감시자가 된다. getter가 객체를 반환하면 다른 객체를 반환할 때만 실행되며, `{ deep: true }`를 주면 깊게 감시한다.
- `immediate: true`는 콜백을 즉시 한 번 실행하고, `once: true`(3.4+)는 소스가 바뀔 때 한 번만 실행한다.
- `watchEffect()`는 콜백을 즉시 실행하면서, 동기 실행 중에 읽은 반응형 값을 의존성으로 자동 추적한다.

## 순서
1. 반응형 상태가 바뀌면 컴포넌트 업데이트와 감시자 콜백이 함께 트리거될 수 있다.
2. 감시자 콜백은 중복 호출을 막기 위해 배치 처리된다.
3. 기본으로 콜백은 상위 컴포넌트 업데이트 뒤, 소유 컴포넌트의 DOM 업데이트 전에 실행된다.

그래서 기본 콜백에서 소유 컴포넌트의 DOM을 읽으면 업데이트 전 상태다. 업데이트된 DOM이 필요하면 `flush: ''post''`나 `watchPostEffect()`를 쓴다.

## 주의
- `watch(obj.count, ...)`는 숫자를 넘기므로 동작하지 않는다. `() => obj.count`처럼 getter로 감싼다.
- 비동기 콜백을 쓰는 `watchEffect()`는 첫 `await` 전에 읽은 속성만 추적한다.', '## 설계 의도
computed는 파생 값을 선언적으로 계산하는 역할로 두고, DOM 변경이나 비동기 결과에 따른 상태 변경 같은 부수 효과는 감시자로 나눴다. watch는 명시한 소스만 추적하고 소스가 실제로 바뀔 때만 콜백을 실행해, 의존성 추적과 부수 효과를 분리하고 실행 시점을 정밀하게 제어하게 한다. watchEffect는 둘을 한 단계로 합쳐 편리하고 간결한 대신 반응형 의존성이 명시적이지 않다.

## 다른 선택지와 기준
- 의존성이 여러 개이면 `watchEffect()`로 의존성 목록을 직접 관리하지 않아도 된다. 중첩 구조의 일부 속성만 쓴다면 실제로 읽은 속성만 추적하므로 깊은 감시자보다 효율적일 수 있다.
- `flush: ''sync''`는 배치 없이 변경마다 실행되므로 단순한 불리언 감시에만 쓰고, 배열처럼 동기적으로 여러 번 바뀌는 소스에는 피한다.

## 위험
- 깊은 감시는 모든 중첩 속성을 순회하므로 큰 데이터 구조에서 비용이 크다.
- `onWatcherCleanup()`(3.5+)은 콜백의 동기 실행 중에만 호출할 수 있어 `await` 뒤에서는 쓸 수 없다. 이때는 콜백 인자로 받은 `onCleanup`을 쓴다.
- 비동기 콜백 안에서 만든 감시자는 소유 컴포넌트에 바인딩되지 않으므로, 메모리 누수를 막으려면 반환된 핸들 함수로 직접 중단해야 한다.',
 '<script setup>
import { ref, computed, watch } from "vue";

const keyword = ref("");
const concepts = ref([]);

const count = computed(() => concepts.value.length);

watch(keyword, async (value) => {
  concepts.value = await fetchConcepts({ keyword: value });
});
</script>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/essentials/watchers'),

-- data/seed/concepts/vue/dynamic-route-matching.md
('라우트와 동적 매칭 (Vue Router)', 'vue', 'BEGINNER',
 'Vue Router는 URL 경로와 화면 컴포넌트를 연결한다. /users/:id처럼 경로 일부를 파라미터로 받아 같은 화면에서 다른 데이터를 보여 주고, 화면 코드를 필요할 때 불러오도록(lazy loading) 나눈다.',
 '동적 라우트는 `/users/:id`처럼 주소의 한 칸을 빈칸으로 남겨 두는 방식이에요. 빈칸에 무엇이 들어와도 같은 화면을 보여 주고, 들어온 값만 바꿔 써요.', '라우트 `path`에 `:id` 같은 동적 세그먼트(param)를 두면 매칭된 값이 `route.params`로 노출된다. 컴포지션 API에서는 `useRoute()`로 route 객체를 얻는다.', '같은 패턴의 URL을 한 컴포넌트 인스턴스로 재사용해 생성·파괴 비용을 아낀다. 대가로 일부 생명주기 훅이 다시 불리지 않아, param 변화에 직접 반응하는 코드가 필요하다.',
 '## 핵심
- 라우트 정의: `{ path: "/concepts/:id", name: "concept-detail", component: ... }`.
- 컴포넌트에서 `useRoute().params.id`로 값을 읽는다. **값은 문자열**이다.
- 이동: `<RouterLink :to="{ name: ''concept-detail'', params: { id } }">` 또는 `router.push(...)`. 이름으로 이동하면 경로가 바뀌어도 코드를 고치지 않는다.
- 지연 로딩: `component: () => import("@/views/ConceptDetailView.vue")`. 첫 화면 로딩이 가벼워진다.
- 없는 경로: `{ path: "/:pathMatch(.*)*", component: NotFoundView }`.

## 주의
- `/concepts/1`에서 `/concepts/2`로 이동하면 **같은 컴포넌트가 재사용**되어 `onMounted`가 다시 실행되지 않는다. `watch(() => route.params.id, load)`로 다시 불러온다.
- 숫자로 쓸 때는 `Number(route.params.id)`로 바꾸고, 잘못된 값이면 404 화면으로 보낸다.',
 '호텔 객실 안내판을 떠올려 보세요. 모든 방이 같은 구조라면 "객실 ___호" 안내판 하나만 만들어 두고 번호만 바꿔 붙이면 돼요. Vue Router의 동적 라우트도 같아요. `/users/johnny`와 `/users/jolyne`은 주소가 다르지만, `/users/:id`라는 라우트 하나에 함께 걸려 같은 User 화면을 보여 줘요. 화면은 빈칸에 들어온 값(`johnny`, `jolyne`)을 꺼내 사용자마다 다른 내용을 그려요.

## 용어
- 라우트: 주소(경로)와 보여 줄 컴포넌트를 짝지어 둔 규칙
- param(파라미터): 경로에서 콜론(`:`)으로 시작하는 빈칸. 실제 주소의 그 자리 값이 담긴다
- `route.params`: 지금 주소에서 꺼낸 param 값이 모인 객체

## 언제 보게 되나
게시글 상세, 사용자 프로필처럼 "목록에서 하나를 눌러 들어가는 화면"에서 거의 항상 봐요. AI가 만든 라우터 설정에 `path: ''/posts/:id''` 같은 줄이 있다면 이 기능이에요. 존재하지 않는 주소를 잡는 404 화면 라우트도 같은 문법으로 만들어요.', '## 핵심
- 라우트 배열(`createRouter`에 넘김)에 `{ path: ''/users/:id'', component: User }`처럼 콜론으로 동적 세그먼트를 정의한다.
- 매칭되면 모든 컴포넌트에서 `route.params`로 값을 읽는다. 템플릿에서는 `$route.params.id`, `<script setup>`에서는 `useRoute()`.
- 한 경로에 param을 여러 개 둘 수 있다. `/users/:username/posts/:postId`는 `{ username, postId }`가 된다. `postId: ''123''`처럼 값은 문자열이다.
- route 객체에는 `route.query`, `route.hash`도 있다.

## 순서
1. `/users/johnny`에서 `/users/jolyne`으로 이동한다.
2. 두 경로가 같은 컴포넌트를 그리므로 기존 인스턴스를 재사용한다.
3. 그래서 일부 생명주기 훅이 다시 호출되지 않고, 처음 불러온 데이터가 그대로 남는다.
4. `watch(() => route.params.id, (newId, oldId) => { ... })`로 param 변화를 지켜보거나, `onBeforeRouteUpdate(async (to, from) => { ... })`에서 `to.params.id`로 다시 불러온다.

## 주의
- 일반 param은 `/` 사이의 글자만 맞춘다. 슬래시까지 포함해 모두 잡으려면 `/:pathMatch(.*)*`처럼 param 뒤 괄호에 정규식을 둔다.
- 이름 붙인 catch-all 라우트로 `router.push`할 때는 경로를 문자열 하나가 아닌 세그먼트 배열로 넘긴다. 그렇지 않으면 슬래시가 퍼센트 인코딩된다.', '## 설계 의도
같은 컴포넌트를 그리는 두 경로 사이에서는 인스턴스를 없애고 새로 만드는 대신 재사용한다. 효율은 얻지만, 생성 시점에 한 번 데이터를 불러오는 코드는 param이 바뀌어도 다시 돌지 않는다는 대가가 있다.

## 다른 선택지와 기준
- `watch`로 `route.params`를 감시: 바뀐 뒤에 반응하면 충분할 때 쓴다. 옵션 API에서는 `created`에서 `this.$watch`로 같은 일을 한다.
- `beforeRouteUpdate`(컴포지션 API는 `onBeforeRouteUpdate`) 내비게이션 가드: 이동이 확정되기 전에 실행되고 이동을 취소할 수도 있다. 새 데이터를 받기 전에 이동을 막아야 할 수 있다면 이쪽이 맞다.

## catch-all의 세부
`(.*)` 정규식이 슬래시까지 맞추고, 뒤의 `*`는 정규식이 아니라 반복 param 수식어다. 이 수식어가 있으면 매칭 경로를 세그먼트 배열로 저장하고 루트(`/`)면 빈 문자열이 된다. 이름 붙인 라우트로 URL을 다시 만들 때 이 배열을 쓰므로, 수식어를 빼면 슬래시가 인코딩된 단일 문자열이 된다. `pathMatch`라는 이름은 관례일 뿐이다.

## 위험
History 모드를 쓰면 서버 설정도 문서 지침대로 맞춰야 한다. 경로 문법은 express에서 영감을 받은 자체 문법이라, 선택 param이나 사용자 정규식 같은 고급 패턴은 별도 문서를 확인한다.',
 '// router/index.js
const routes = [
  { path: "/", name: "home", component: HomeView },
  {
    path: "/concepts/:id",
    name: "concept-detail",
    component: () => import("@/views/ConceptDetailView.vue"),   // 지연 로딩
  },
  { path: "/:pathMatch(.*)*", name: "not-found", component: NotFoundView },
];

<!-- ConceptDetailView.vue -->
<script setup>
import { ref, watch } from "vue";
import { useRoute } from "vue-router";

const route = useRoute();
const concept = ref(null);

watch(
  () => route.params.id,
  async (id) => { concept.value = await fetchConcept(Number(id)); },
  { immediate: true },
);
</script>',
 'PUBLISHED', 'SEED', 'https://router.vuejs.org/guide/essentials/dynamic-matching.html'),

-- data/seed/concepts/vue/lifecycle-hooks.md
('생명주기 훅 (onMounted·onUnmounted)', 'vue', 'JUNIOR',
 '생명주기 훅은 컴포넌트가 화면에 붙을 때, 갱신될 때, 사라질 때 실행할 코드를 등록하는 함수다. 첫 데이터 로딩과 정리(cleanup)에 쓴다.',
 '생명주기 훅은 컴포넌트가 화면에 붙은 뒤, 다시 그려진 뒤, 사라진 뒤에 "이때 이 일을 해 줘" 하고 미리 맡겨 두는 알람이에요.', '`onMounted`·`onUpdated`·`onUnmounted` 등은 setup 단계에서 동기적으로 호출해 마운트·DOM 업데이트·언마운트 시점에 실행될 콜백을 등록한다.', '훅을 setup 시점의 동기 등록으로 묶어 인스턴스와 정확히 연결하는 대신, 비동기 흐름 중에는 등록할 수 없다는 제약을 둔다. 대부분의 훅은 SSR에서 호출되지 않는다.',
 '## 핵심
- `onMounted`: DOM이 그려진 뒤 실행된다. 첫 API 호출, DOM 측정, 외부 라이브러리 초기화.
- `onUnmounted`(`onBeforeUnmount`): 컴포넌트가 사라질 때 실행된다. 타이머, 이벤트 리스너, `EventSource`, 구독을 정리한다.
- `onUpdated`: 반응형 상태 변경으로 다시 그린 뒤 실행된다. 상태를 바꾸면 무한 갱신에 빠질 수 있어 드물게 쓴다.
- `<script setup>` 본문 자체가 예전의 `created` 시점이다.

## 주의
- `setInterval`, `window.addEventListener`를 등록하고 정리하지 않으면 페이지를 떠난 뒤에도 계속 실행된다(메모리 누수, 중복 요청).
- 훅은 setup 시점에 동기적으로 등록해야 한다. `await` 뒤에서 등록하면 연결되지 않는다.',
 '이사 과정에 비유해 볼게요. 짐을 다 들여놓은 뒤에야 가구 위치를 재고 인터넷을 연결할 수 있죠. 이사를 나갈 때는 전기와 가스를 꼭 끊어야 하고요. 컴포넌트도 비슷해요. 화면에 다 붙은 뒤(`onMounted`)에야 그려진 요소를 만질 수 있고, 사라진 뒤(`onUnmounted`)에는 켜 두었던 타이머나 이벤트 리스너를 정리해야 해요. 정리하지 않으면 화면을 떠난 뒤에도 계속 돌아가요.

## 용어
- 마운트: 컴포넌트의 DOM이 만들어져 부모 안에 들어간 상태
- 언마운트: 컴포넌트가 화면에서 빠진 상태
- 콜백: 나중에 불러 달라고 넘겨 두는 함수

## 언제 보게 되나
AI가 만든 Vue 코드에서 `onMounted(() => { ... })` 안에서 DOM을 만지거나, `setInterval`을 켜고 `onUnmounted`에서 `clearInterval`로 끄는 모습을 자주 봐요. 짝이 맞는지 꼭 확인해 보세요.', '## 핵심
- `onMounted`: 모든 동기 자식이 마운트되고 자기 DOM 트리가 부모 컨테이너에 삽입된 뒤 호출된다. 렌더링된 DOM이나 템플릿 ref에 접근하는 부수 효과를 둔다.
- `onUpdated`: 반응형 상태 변경으로 DOM 트리가 업데이트된 뒤 호출된다.
- `onUnmounted`: 모든 자식이 언마운트되고 렌더 효과·setup 중 만든 computed·watcher가 멈춘 뒤 호출된다. 타이머·DOM 리스너·서버 연결을 정리한다.
- `onBeforeMount`·`onBeforeUpdate`·`onBeforeUnmount`는 각각 그 직전에 불린다. `onBeforeUnmount` 시점의 인스턴스는 아직 완전히 동작한다.

## 순서
1. setup 단계에서 훅을 동기적으로 등록한다. 이 페이지의 모든 API가 이 규칙을 따른다.
2. `onBeforeMount`(반응형 상태 설정은 끝났고 DOM 노드는 아직 없음) → `onMounted`.
3. 상태가 바뀌면 `onBeforeUpdate` → `onUpdated`. 부모의 updated는 자식 훅 뒤에 호출된다.
4. 제거될 때 `onBeforeUnmount` → `onUnmounted`.

## 주의
- `onUpdated` 안에서 컴포넌트 상태를 바꾸면 무한 업데이트 루프가 날 수 있다. 상태를 바꿔야 하면 `onBeforeUpdate`가 안전하다.
- 여러 상태 변경이 한 렌더 사이클로 묶이므로, 특정 변경 직후의 DOM이 필요하면 `nextTick()`을 쓴다.', '## 설계 의도
훅을 setup 단계에서 동기적으로만 호출하게 한 것은 등록 시점에 어떤 인스턴스의 훅인지 확정하기 위해서다. 대신 `await` 이후처럼 setup 흐름을 벗어난 곳에서는 등록을 기대할 수 없다.

## SSR과 클라이언트 분리
마운트·업데이트·언마운트 계열 훅은 서버 사이드 렌더링 중에 호출되지 않는다. 그래서 `onMounted`는 DOM 코드를 클라이언트로 한정하는 경계로 쓰인다. 서버에서 미리 데이터를 가져와야 하면 SSR 중에만 호출되는 `onServerPrefetch`에 Promise를 반환하는 함수를 등록한다. 서버 렌더러는 그 Promise가 해결될 때까지 기다린다. 클라이언트에서 동적으로 렌더링된 경우를 위해 `onMounted`에서 데이터가 비었는지 확인하는 패턴이 함께 쓰인다.

## 오류 경계
`onErrorCaptured`는 하위 컴포넌트에서 전파된 오류를 받는다. 여러 훅이 있으면 아래에서 위로 버블링되며, `false`를 반환하면 위쪽 훅과 `app.config.errorHandler`로 더 전파되지 않는다.

## 위험
- 오류 상태를 보여 줄 때 오류를 낸 원래 콘텐츠를 다시 렌더링하면 무한 렌더 루프에 빠진다.
- 앱 루트 컨테이너가 문서 안에 있을 때만 `onMounted` 시점의 DOM이 문서 안에 있다고 보장된다.
- 비동기 컴포넌트나 `<Suspense>` 트리 안의 자식은 부모 마운트 조건에 포함되지 않는다.',
 '<script setup>
import { ref, onMounted, onUnmounted } from "vue";

const props = defineProps({ analysisId: Number });
const status = ref(null);
let timer = null;

async function refresh() {
  status.value = await fetchAnalysisStatus(props.analysisId);
  if (status.value.status === "DONE" || status.value.status === "FAILED") {
    clearInterval(timer);
  }
}

onMounted(() => {
  refresh();
  timer = setInterval(refresh, 3000);   // 3초마다 진행률 조회
});

onUnmounted(() => clearInterval(timer)); // 화면을 떠나면 멈춘다
</script>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/api/composition-api-lifecycle'),

-- data/seed/concepts/vue/navigation-guards.md
('네비게이션 가드 (Vue Router)', 'vue', 'JUNIOR',
 '네비게이션 가드는 라우트 이동 직전에 실행되는 함수다. 로그인하지 않은 사용자를 로그인 화면으로 보내는 등 이동을 허용·취소·변경할 수 있다.',
 '네비게이션 가드는 페이지를 옮기기 직전에 서 있는 "문지기"예요. 들어가도 되는지 보고 통과시키거나, 막거나, 다른 페이지로 돌려보내요.', '`router.beforeEach((to, from) => ...)` 같은 가드는 이동 중에 호출되어 반환값으로 결정한다. `false`면 취소, 라우트 위치면 리다이렉트, `undefined`·`true`면 다음 가드로 넘긴다.', '가드를 전역·라우트별·컴포넌트 안 세 층으로 나눠 관심사별로 걸 수 있게 했다. `next` 콜백 대신 반환값으로 결정하게 바꿔 두 번 호출 같은 실수를 구조적으로 없앴다.',
 '## 핵심
- 전역 가드 `router.beforeEach((to, from) => ...)`에서 `false`를 반환하면 이동을 취소하고, 경로를 반환하면 그곳으로 보낸다.
- 라우트에 `meta: { requiresAuth: true }`를 달아 가드에서 확인하는 방식이 일반적이다.
- 가드 안에서 Pinia 스토어를 쓸 수 있다(앱에 Pinia가 설치된 뒤 호출).

## 주의
프론트엔드 가드는 화면 이동만 막는다. 보안은 반드시 백엔드 API가 인증·인가로 지켜야 한다.',
 '놀이공원 입구를 떠올려 보세요. 문지기가 표를 확인하고, 표가 없으면 매표소로 보내고, 문제가 있으면 아예 못 들어가게 막아요. Vue Router의 네비게이션 가드도 페이지 이동이 일어날 때마다 이런 확인을 해요. 예를 들어 로그인하지 않은 사용자가 마이페이지로 가려 하면 로그인 화면으로 돌려보낼 수 있어요.

## 용어
- 네비게이션: 한 라우트(페이지)에서 다른 라우트로 옮기는 일
- `to`: 가려는 곳의 라우트 정보
- `from`: 지금 떠나는 곳의 라우트 정보
- 리다이렉트: 원래 가려던 곳 대신 다른 곳으로 보내는 것

## 언제 보게 되나
AI가 만든 라우터 파일(`router/index.js`)에서 `router.beforeEach`로 로그인 여부를 확인하는 코드를 자주 봐요. 글을 쓰다 페이지를 떠나려 할 때 "저장하지 않은 내용이 있어요" 창이 뜨는 것도 가드로 만들어요. 다만 가드는 화면 이동만 막을 뿐이라, 데이터 보호는 서버가 따로 해야 한다는 점을 기억하세요.', '## 핵심
- 전역: `router.beforeEach`(모든 이동), `router.beforeResolve`(이동 확정 직전), `router.afterEach`(이동 뒤, 결과를 바꿀 수 없음).
- 라우트별: 라우트 정의의 `beforeEnter`. 함수 배열로 여러 가드를 재사용할 수 있다.
- 컴포넌트 안: `beforeRouteEnter`·`beforeRouteUpdate`·`beforeRouteLeave`. 컴포지션 API에서는 `onBeforeRouteUpdate`·`onBeforeRouteLeave`.
- 반환값: `false`는 취소(주소창이 바뀌었으면 `from`으로 되돌림), 라우트 위치는 리다이렉트(`router.push`처럼 `name`·`replace: true` 사용 가능), 오류를 던지면 취소되고 `router.onError()` 콜백이 불린다.

## 순서
1. 전역 `beforeEach`가 먼저 호출된다.
2. 컴포넌트 안 가드와 비동기 라우트 컴포넌트가 처리된 뒤 `beforeResolve`가 이동 확정 직전에 호출된다.
3. 이동이 끝나면 `afterEach(to, from, failure)`가 불린다.

`beforeResolve`가 늦게 불리는 덕분에, 사용자가 페이지에 못 들어가는 경우 하지 않아도 될 데이터 패칭을 여기에 두기 좋다.

## 주의
- 로그인 리다이렉트에는 `to.name !== ''Login''` 조건을 둬서 무한 리다이렉트를 막는다.
- 세 번째 인자 `next`를 선언하면 반드시 경로마다 한 번만 호출해야 한다. Vue Router 5.0.3부터 개발 모드에서 사용 중단 경고가 나므로 값을 반환하는 방식으로 쓴다.', '## 설계 의도
가드를 세 층으로 나눈 이유는 검사 범위가 다르기 때문이다. 앱 전체 규칙(인증)은 전역, 특정 라우트 진입 규칙은 `beforeEnter`, 화면 상태에 달린 규칙(저장 안 한 편집)은 컴포넌트 안에 둔다. `next` 인자는 흔한 실수의 원인이라 RFC를 거쳐 제거 대상이 되었고, 반환값 방식으로 결정이 한 번만 나게 됐다.

## 다른 선택지와 기준
- `beforeEnter` 대신 라우트 `meta` 필드 + 전역 가드로 비슷한 동작을 만들 수 있다. 여러 라우트에 같은 규칙을 걸 때는 meta 쪽이 관리하기 쉽다.
- 인증은 이른 `beforeEach`, 권한 요청·데이터 준비처럼 무거운 일은 `beforeResolve`, 분석 전송·제목 변경은 `afterEach`에서 `failure`가 없을 때 한다.
- Vue 3.3부터 가드 안에서 `inject()`를 쓸 수 있어 `app.provide()` 값이나 Pinia 스토어를 읽을 수 있다.

## 위험
- `beforeEnter`는 다른 라우트에서 들어올 때만 실행된다. `/users/2`에서 `/users/3`처럼 params·query·hash만 바뀌면 다시 불리지 않는다.
- `beforeRouteEnter`는 인스턴스가 만들어지기 전이라 `this`가 없다.
- `next`를 선언만 하고 호출하지 않으면 값을 반환해도 이동이 실패하거나 끝나지 않는다.
- `__VUE_OPTIONS_API__`를 `false`로 두면 옵션 API 가드는 호출되지 않는다.',
 '// router/index.js
router.beforeEach((to) => {
  const auth = useAuthStore();
  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    return { name: "login", query: { redirect: to.fullPath } };
  }
});

// 라우트 정의
const routes = [{ path: "/analyses", component: AnalysisList, meta: { requiresAuth: true } }];',
 'PUBLISHED', 'SEED', 'https://router.vuejs.org/guide/advanced/navigation-guards.html'),

-- data/seed/concepts/vue/pinia-store.md
('Pinia 스토어', 'vue', 'BEGINNER',
 'Pinia는 Vue의 공식 상태 관리 라이브러리다. 로그인 사용자처럼 여러 화면이 함께 쓰는 상태를 스토어 하나에 모아 두고 어디서나 읽고 바꾼다.',
 'Pinia 스토어는 여러 화면이 함께 쓰는 정보를 넣어 두는 "공용 게시판"이에요. 어느 화면에서든 같은 게시판을 꺼내 읽고 고칠 수 있어요.', '`defineStore(id, options | setupFn)`로 스토어를 정의하고, 컴포넌트의 `<script setup>`에서 `useXxxStore()`를 호출해 state·getters·actions에 접근한다.', 'Pinia는 옵션 스토어(쉬움)와 setup 스토어(유연함) 두 문법을 함께 둔다. setup 스토어는 watcher·컴포저블을 자유롭게 쓰는 대신 비공개 state를 가질 수 없고 SSR에서 복잡해진다.',
 '## 핵심
- `defineStore("이름", ...)`로 정의한다. state(상태), getters(계산 값), actions(상태를 바꾸는 함수, API 호출)로 구성된다.
- setup 문법을 쓰면 `ref`가 state, `computed`가 getter, 함수가 action이 된다.
- 컴포넌트에서 `useXxxStore()`로 꺼내 쓴다.

## 주의
- 한 화면에서만 쓰는 상태까지 스토어에 넣으면 흐름이 복잡해진다.
- 새로고침하면 스토어 상태는 사라진다. 유지가 필요한 값(토큰 등)은 저장 위치와 보안을 따로 결정한다.',
 '학교 교실 앞 게시판을 떠올려 보세요. 시간표나 공지처럼 모두가 알아야 하는 정보는 각자 공책에 따로 적지 않고 게시판 하나에 붙여 둬요. 누군가 공지를 바꾸면 모두가 바뀐 공지를 보게 되죠. Pinia 스토어가 바로 이 게시판이에요. 로그인한 사용자 정보, 장바구니처럼 여러 화면이 함께 보는 값을 한곳에 모아 둬요.

## 용어
- 스토어: 공유할 상태와 그 상태를 다루는 함수를 묶은 단위
- state: 스토어가 들고 있는 데이터
- getters: state로 계산한 값 (컴포넌트의 computed와 비슷함)
- actions: state를 바꾸는 함수 (컴포넌트의 메서드와 비슷함)

## 언제 보게 되나
AI가 만든 Vue 프로젝트의 `stores/` 폴더에 `useAuthStore`, `useCartStore`처럼 `use…Store` 이름의 파일이 있다면 Pinia 스토어예요. 화면에서는 `const store = useCounterStore()`처럼 꺼내 써요.', '## 핵심
- `defineStore()`의 첫 인자는 앱 전체에서 고유한 id다. Pinia가 이 id로 스토어를 devtools에 연결한다. 반환 함수 이름은 `use`와 `Store`로 감싸는 것이 관례다.
- 두 번째 인자는 옵션 객체(`state`·`getters`·`actions`) 또는 setup 함수다.
- setup 스토어에서는 `ref()`가 state, `computed()`가 getter, 함수가 action이 된다. state는 모두 반환해야 Pinia가 state로 인식한다.
- 스토어마다 파일을 따로 두면 번들러 코드 분할과 TypeScript 추론을 얻는다.

## 순서
1. `defineStore()`는 정의만 한다. 이 시점에는 스토어가 만들어지지 않는다.
2. 컴포넌트 `<script setup>`(또는 `setup()`)에서 `useCounterStore()`를 처음 호출할 때 스토어가 생성된다.
3. 반환된 `store`에서 state·getters·actions를 바로 쓴다. `reactive`로 감싼 객체라 getter에 `.value`를 붙이지 않는다.

## 주의
- `const { name, doubleCount } = store`처럼 구조 분해하면 반응성이 끊겨 값이 처음 값에 고정된다. state·getter는 `storeToRefs(store)`로 꺼내고, action은 스토어에 바인딩되어 있어 그대로 구조 분해해도 된다.
- 옵션 스토어의 action 안에서는 `this.count++`처럼 `this`로 state에 접근한다.', '## 설계 의도
Pinia는 Vue의 옵션 API·컴포지션 API 구분을 그대로 가져와 두 문법을 둔다. 옵션 스토어는 다루기 쉽고, setup 스토어는 스토어 안에서 watcher를 만들고 컴포저블을 자유롭게 쓸 수 있어 더 유연하다. 문서는 어느 쪽이 정답이라 하지 않고 익숙한 쪽을 고르라고 한다.

## setup 스토어의 대가
- 비공개 state를 둘 수 없다. state를 일부만 반환하거나 readonly로 만들면 SSR, devtools, 플러그인이 깨진다.
- 컴포저블을 쓰면 SSR에서 복잡해진다.
- `inject()`나 `useRoute()`로 앱 수준에서 제공된 값을 읽을 수 있지만, route나 주입값은 스토어 소유가 아니므로 반환하지 않는다. 컴포넌트에서 직접 `useRoute()`·`inject()`로 읽으면 된다.

## 고르는 기준
- 팀이 옵션 API에 익숙하고 스토어 로직이 단순하면 옵션 스토어.
- 스토어 안에서 다른 상태를 감시하거나 기존 컴포저블을 재사용해야 하면 setup 스토어.
- 아직 setup 컴포넌트를 쓰지 않는 코드에서는 map 헬퍼로 Pinia를 쓸 수 있다.

## 위험
스토어가 `reactive` 객체라는 점을 놓치고 구조 분해하면 화면이 갱신되지 않는 버그가 조용히 생긴다.',
 '// stores/auth.js
import { defineStore } from "pinia";
import { ref, computed } from "vue";

export const useAuthStore = defineStore("auth", () => {
  const user = ref(null);
  const isLoggedIn = computed(() => user.value !== null);

  async function login(email, password) {
    const res = await api.post("/api/auth/login", { email, password });
    user.value = res.data.user;
  }

  function logout() {
    user.value = null;
  }

  return { user, isLoggedIn, login, logout };
});',
 'PUBLISHED', 'SEED', 'https://pinia.vuejs.org/core-concepts/'),

-- data/seed/concepts/vue/props-emit.md
('props와 emit', 'vue', 'BEGINNER',
 '부모 컴포넌트는 props로 자식에게 데이터를 내려주고, 자식은 emit으로 이벤트를 올려 부모에게 알린다. 데이터는 아래로, 이벤트는 위로 흐른다.',
 'props는 부모 컴포넌트가 자식에게 건네주는 "택배 상자"예요. 자식은 상자 안 물건을 쓰기만 하고, 바꾸고 싶으면 부모에게 이벤트로 알려요.', '`defineProps()`로 받을 prop의 이름·타입·필수 여부·기본값을 선언한다. prop은 부모에서 자식으로 흐르는 단방향 바인딩이고, 자식은 이벤트를 발생시켜 부모가 상태를 바꾸게 한다.', 'prop을 읽기 전용 하향 바인딩으로 두어 자식이 부모 상태를 몰래 바꾸는 일을 막고 데이터 흐름을 추적하기 쉽게 했다. 대신 객체·배열의 중첩 변경까지 막지는 않는다.',
 '## 핵심
- `defineProps`로 받을 값과 타입을 선언한다.
- `defineEmits`로 올릴 이벤트 이름을 선언하고, `emit("이름", 값)`으로 보낸다.
- 부모는 `<Child :item="x" @remove="onRemove" />`처럼 연결한다.

## 최신 문법 (Vue 3.5)
- `const { title, size = "md" } = defineProps({ ... })`처럼 props를 구조 분해해도 반응성이 유지되고, 기본값을 자바스크립트 문법으로 줄 수 있다.
- 단, 구조 분해한 값을 `watch`하려면 `watch(() => title, ...)`처럼 함수로 감싼다.
- 부모와 값을 양방향으로 묶는 경우(입력 컴포넌트)는 props + emit 대신 `defineModel`(3.4+)이 더 간단하다.

## 주의
- 자식이 props를 직접 바꾸면 안 된다(읽기 전용). 바꾸고 싶으면 이벤트를 올려 부모가 바꾸게 한다.
- 여러 단계 아래로 계속 전달해야 하면 provide/inject나 Pinia 스토어를 고려한다.',
 '부모가 자식에게 택배를 보낸다고 생각해 보세요. 부모는 상자에 "제목", "좋아요 수" 같은 물건을 넣어 보내고, 자식은 받은 물건으로 화면을 그려요. 자식이 물건을 마음대로 바꿔 버리면 부모는 무슨 일이 생겼는지 모르게 되죠. 그래서 자식은 받은 값을 고치지 않고, 바꾸고 싶으면 "이렇게 바꿔 주세요" 하고 부모에게 이벤트를 보내요. 그러면 부모가 직접 값을 바꾸고 새 상자를 다시 보내 줘요.

## 용어
- prop: 부모가 자식 컴포넌트에 넘기는 값
- 단방향 데이터 흐름: 값이 부모에서 자식 쪽으로만 흐르는 것
- `:` (v-bind): 값을 글자 그대로가 아니라 자바스크립트 표현식으로 넘기라는 표시

## 언제 보게 되나
`<BlogPost :title="post.title" />`처럼 컴포넌트 태그에 속성을 넘기는 곳, 그리고 자식 파일 맨 위의 `defineProps(...)`에서 거의 항상 봐요. 숫자 `42`나 `false`를 넘길 때도 `:`를 붙여야 글자가 아닌 값으로 전달돼요.', '## 핵심
- `<script setup>`에서는 `defineProps()` 매크로, 아니면 `props` 옵션으로 선언한다. 둘은 같은 옵션 API를 공유한다.
- 객체 문법에서는 키가 prop 이름, 값이 타입 생성자다. `{ type, required, default, validator }`로 검증을 건다. 객체·배열 기본값은 팩토리 함수에서 반환한다.
- 모든 prop은 기본적으로 선택이다. 전달되지 않으면 Boolean이 아닌 prop은 `undefined`, Boolean prop은 `false`가 된다.
- 선언은 camelCase(`greetingMessage`), 템플릿에서 전달할 때는 kebab-case(`greeting-message`)가 관례다.

## 순서
1. props는 컴포넌트 인스턴스가 생성되기 전에 검증된다.
2. 그래서 `default`·`validator` 안에서는 `data`·`computed` 같은 인스턴스 속성을 쓸 수 없다.
3. 부모가 업데이트되면 자식의 모든 prop이 최신 값으로 갱신된다. 자식이 바꾼 값은 이때 덮어써지므로 직접 바꾸면 안 된다.

## 주의
- `props.foo = ''bar''`는 읽기 전용이라 콘솔 경고가 난다. 초기값으로만 쓸 거면 `ref(props.initialCounter)`, 변환이 필요하면 `computed(() => props.size.trim())`로 만든다.
- 3.5부터 `const { foo } = defineProps(...)` 구조 분해도 반응성이 유지된다. 다만 `watch(foo, ...)`는 동작하지 않으니 `watch(() => foo, ...)`로 감싼다.', '## 설계 의도
prop은 하향식 단방향 바인딩이다. 자식이 실수로 부모 상태를 바꾸는 일을 막아 앱의 데이터 흐름을 읽기 쉽게 만드는 것이 목적이다. 명시적 선언을 요구하는 이유도 있다. 선언된 prop과 폴스루 속성을 Vue가 구분해야 하기 때문이다.

## 포기한 것
객체·배열 prop의 중첩 속성 변경은 막지 않는다. 자바스크립트가 참조로 전달하고, Vue가 이를 막는 것은 비효율적이라서다. 그 결과 자식이 부모 상태에 영향을 줄 수 있고 부모 쪽에서는 드러나지 않는다. 설계상 강하게 묶인 부모·자식이 아니라면 자식이 이벤트를 발생시켜 부모가 바꾸게 한다.

## 다른 선택지와 기준
- 타입 기반 선언 `defineProps<{ msg: string }>()`는 런타임 선언으로 컴파일된다. TypeScript를 쓰면 이쪽이 중복이 적다. 기본값은 3.5의 구조 분해 기본값 문법과 잘 맞는다.
- 런타임 선언은 커스텀 클래스를 `type`에 넣어 `instanceof`로 검사하거나 `validator`를 붙일 수 있다.

## 위험
- `[String, Boolean]` 순서로 선언하면 속성만 쓴 `disabled`가 `true`가 아니라 빈 문자열이 된다. Boolean을 String보다 앞에 둔다.
- `defineProps()` 인자는 컴파일 때 바깥 스코프로 옮겨지므로 `<script setup>`의 다른 변수를 참조할 수 없다.
- prop 검증 경고는 개발 빌드에서만 나온다.',
 '<!-- ConceptItem.vue -->
<script setup>
const props = defineProps({ concept: { type: Object, required: true } });
const emit = defineEmits(["wish"]);
</script>

<template>
  <li>
    {{ props.concept.name }}
    <button @click="emit(''wish'', props.concept.id)">찜</button>
  </li>
</template>

<!-- 부모 -->
<ConceptItem v-for="c in concepts" :key="c.id" :concept="c" @wish="toggleWish" />',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/components/props'),

-- data/seed/concepts/vue/provide-inject.md
('provide/inject', 'vue', 'JUNIOR',
 'provide/inject는 상위 컴포넌트가 제공한 값을 중간 컴포넌트를 거치지 않고 하위 컴포넌트가 바로 꺼내 쓰는 방법이다. props를 여러 단계로 계속 넘기는 문제(prop drilling)를 줄인다.',
 'provide/inject는 할머니가 손주에게 직접 용돈을 보내는 것처럼, 위쪽 컴포넌트가 중간 단계를 건너뛰고 아래쪽 컴포넌트에 값을 바로 건네는 방법이에요.', '조상 컴포넌트가 `provide(key, value)`로 값을 제공하면 깊이와 상관없이 자손이 `inject(key, 기본값)`으로 꺼낸다. 키는 문자열이나 Symbol이다.', 'prop drilling을 없애려고 조상을 의존성 제공자로 만드는 설계다. 중간 컴포넌트의 선언이 사라지는 대신, 값이 어디서 왔는지 코드에 덜 드러나고 키 충돌 관리가 필요해진다.',
 '## 핵심
- 상위: `provide(키, 값)`. 하위: `inject(키, 기본값)`.
- ref를 provide하면 하위에서도 반응형으로 갱신된다.
- 키는 문자열보다 `Symbol`을 파일로 export해 쓰면 이름 충돌을 막는다.
- 앱 전체에는 `app.provide`로 제공한다.

## 언제 무엇을
- 부모-자식 한 단계: props/emit.
- 특정 컴포넌트 트리 안에서만 공유(탭 그룹, 폼 컨텍스트): provide/inject.
- 앱 전체에서 공유(로그인 사용자): Pinia 스토어.

## 주의
- 하위에서 값을 마음대로 바꾸면 흐름을 추적하기 어렵다. `readonly`로 제공하고, 바꾸는 함수를 함께 provide한다.
- 어디서 제공된 값인지 코드만 보고 찾기 어렵다. 남용하지 않는다.',
 '할머니가 손주에게 용돈을 주고 싶은데, 매번 엄마 아빠를 거쳐 전달해야 한다면 번거롭겠죠. 엄마 아빠는 그 돈에 관심도 없는데 받아서 넘기는 일만 해야 하니까요. Vue에서 props로 깊은 자식에게 값을 넘길 때 생기는 일이 이와 같아요. 이것을 "props drilling"이라고 불러요.

provide/inject를 쓰면 할머니(위쪽 컴포넌트)가 "이 이름으로 값을 맡겨 둘게"라고 provide하고, 손주(아래쪽 컴포넌트)는 같은 이름으로 inject해서 바로 꺼내요. 중간 컴포넌트는 아무것도 하지 않아도 돼요.

## 용어
- provide: 자손이 쓸 수 있게 값을 맡겨 두는 것
- inject: 조상이 맡긴 값을 이름(키)으로 꺼내는 것
- 주입 키: 값을 찾을 때 쓰는 이름. 글자(문자열)나 Symbol을 쓴다

## 언제 보게 되나
폼 안의 여러 입력 칸, 탭 묶음처럼 한 덩어리 컴포넌트들이 같은 정보를 나눠 볼 때 AI가 자주 써요. 앱 전체에 값을 주는 `app.provide(...)`는 플러그인 코드에서 보게 돼요.', '## 핵심
- `provide()`는 키와 값을 받는다. 한 컴포넌트가 서로 다른 키로 여러 번 호출할 수 있다.
- 값으로 `ref` 같은 반응형 상태를 넘기면 자손이 제공자와 반응형으로 연결된다. 주입된 ref는 자동 언래핑되지 않는다.
- 같은 키를 여러 조상이 제공하면 부모 체인에서 가장 가까운 쪽 값을 쓴다.
- `app.provide()`로 제공한 값은 앱의 모든 컴포넌트에서 쓸 수 있다.

## 순서
1. `<script setup>`이 아니면 `provide()`·`inject()`는 `setup()` 안에서 동기적으로 호출해야 한다.
2. 옵션 API에서는 주입이 컴포넌트 자체 상태보다 먼저 해결된다. 그래서 `data()`에서 주입된 값을 초기값으로 쓸 수 있다.
3. 키를 찾지 못하면 런타임 경고가 난다. 선택적 제공자라면 `inject(''message'', ''default value'')`처럼 기본값을 준다.

## 주의
- 기본값을 만드는 비용이 크면 `inject(''key'', () => new ExpensiveClass(), true)`처럼 세 번째 인자를 `true`로 두어 팩토리 함수로 처리한다.
- 옵션 API의 `provide()` 함수에서 `this.message`를 그대로 넘기면 반응형이 아니다. `computed(() => this.message)`로 감싼다.
- 자손이 값을 바꿔야 하면 상태와 함께 변경 함수(`updateLocation`)를 제공한다.', '## 설계 의도
props만 쓰면 관심 없는 중간 컴포넌트까지 prop을 선언하고 전달해야 하고, 체인이 길수록 영향받는 컴포넌트가 늘어난다. provide/inject는 조상을 자손 전체의 의존성 제공자로 만들어 이 전달을 없앴다. 대가로 값의 출처가 템플릿에서 보이지 않게 된다.

## 변경 책임을 어디에 두나
문서는 반응형 상태의 변경을 가능하면 제공자 안에서만 하라고 권한다. 상태와 변경 로직이 한 컴포넌트에 있어야 유지보수가 쉽다. 자손이 바꿔야 하면 변경 함수를 함께 제공하고, 아예 바꾸지 못하게 하려면 `readonly()`로 감싸 제공한다.

## 다른 선택지와 기준
- 한두 단계 전달이면 props가 더 명시적이다.
- 특정 컴포넌트 트리 안에서 공유하면 컴포넌트 provide, 앱 전체나 플러그인이 제공하면 `app.provide()`.
- 옵션 API에서 로컬 이름을 바꾸려면 `inject: { localMessage: { from: ''message'' } }` 객체 문법을 쓴다.

## 위험
대규모 앱이나 다른 개발자가 쓸 컴포넌트에서 문자열 키를 쓰면 충돌할 수 있다. Symbol 키를 별도 파일에서 export해 제공자·주입자가 같은 키를 import하게 한다.',
 '// keys.js
export const FormKey = Symbol("form");

<!-- ConceptForm.vue (상위) -->
<script setup>
import { provide, reactive, readonly } from "vue";
import { FormKey } from "./keys";

const errors = reactive({});
function setError(field, message) { errors[field] = message; }
provide(FormKey, { errors: readonly(errors), setError });
</script>

<!-- FormField.vue (몇 단계 아래) -->
<script setup>
import { inject } from "vue";
import { FormKey } from "./keys";

const props = defineProps({ name: String });
const { errors } = inject(FormKey);
</script>

<template>
  <slot />
  <p v-if="errors[props.name]" class="error">{{ errors[props.name] }}</p>
</template>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/components/provide-inject'),

-- data/seed/concepts/vue/reactivity.md
('반응성 (ref·reactive)', 'vue', 'BEGINNER',
 'Vue의 반응성은 상태가 바뀌면 그 상태를 쓰는 화면이 자동으로 다시 그려지는 성질이다. Composition API에서는 ref와 reactive로 반응형 상태를 만든다.',
 '반응성은 값이 바뀌면 그 값을 보여 주는 화면이 저절로 다시 그려지는 성질이에요. 값을 `ref`라는 상자에 담아 두면 Vue가 상자를 지켜봐요.', '`ref()`는 값을 `.value` 속성이 있는 객체로 감싸고, `reactive()`는 객체 자체를 Proxy로 만든다. 렌더링 때 읽힌 상태가 바뀌면 그 상태를 쓰는 컴포넌트가 다시 렌더링된다.', 'Vue는 getter·setter와 Proxy로 접근을 가로채 의존성을 추적한다. 단순 변수는 가로챌 수 없어 `.value`라는 문법 비용을 받아들였고, `reactive()`는 교체·구조 분해에 약해 `ref()`가 기본으로 권장된다.',
 '## 핵심
- `ref(값)`: 어떤 타입이든 감싼다. 스크립트에서는 `.value`로 읽고 쓰고, 템플릿에서는 `.value` 없이 쓴다.
- `reactive(객체)`: 객체 자체를 반응형으로 만든다. 객체·배열에만 쓸 수 있다.
- 공식 문서는 기본 선택으로 `ref`를 권한다.

## Options API와 비교
- Vue 2 시절 방식인 Options API는 `data()`, `methods`, `computed` 객체 속성으로 컴포넌트를 나눠 쓰고 `this.count`로 접근한다.
- Vue 3의 `<script setup>` + Composition API는 `ref`·함수를 그냥 선언하고, 관련 로직을 한곳에 모으거나 컴포저블로 빼기 쉽다.
- AI가 두 방식을 한 컴포넌트에 섞어 내는 경우가 있다. 한 프로젝트 안에서는 한 방식으로 통일한다.

## 주의
- `reactive` 객체를 구조 분해하거나 통째로 새 객체를 대입하면 반응성이 끊긴다.
- 스크립트에서 `.value`를 빼먹는 실수가 흔하다.',
 '택배 보관함에 센서가 달려 있다고 상상해 보세요. 누군가 상자 안의 물건을 바꾸면 센서가 알아채고, 그 상자를 지켜보던 사람에게 바로 알려 줘요. Vue의 `ref`가 이 센서 달린 상자예요. `const count = ref(0)`처럼 값을 상자에 넣어 두면, 화면은 이 상자를 지켜보다가 값이 바뀌면 알아서 다시 그려져요. 그냥 변수 `let count = 0`은 센서가 없어서 바뀌어도 화면이 모르고요.

## 용어
- 반응형 상태: 바뀌면 화면이 자동으로 갱신되는 값
- `.value`: `ref` 상자 안의 실제 값을 꺼내거나 바꾸는 손잡이. 스크립트에서는 붙이고, 템플릿에서는 생략한다
- 렌더링: 상태를 바탕으로 화면(DOM)을 그리는 일

## 언제 보게 되나
AI가 만든 Vue 3 코드의 `<script setup>`에서 `const items = ref([])`, `count.value++` 같은 줄을 거의 항상 봐요. 화면이 안 바뀌는 버그가 나면 `.value`를 빼먹었는지, 그냥 변수로 선언했는지 먼저 확인해 보세요.', '## 핵심
- `ref(값)`은 어떤 값이든 담고 깊은 반응성을 가진다. 중첩 객체·배열을 바꿔도 감지된다. 객체 값은 내부에서 `reactive()`로 변환된다.
- `reactive(객체)`는 객체·배열·Map·Set에만 쓸 수 있고 원시 타입은 안 된다. 반환값은 원본과 다른 Proxy이며, 프록시만 반응형이다.
- `<script setup>`에서 선언한 최상위 변수·함수는 템플릿에서 바로 쓸 수 있다. 템플릿에서 ref는 자동 언래핑되어 `.value`를 붙이지 않는다.
- 깊은 반응성이 필요 없으면 `shallowRef()`·`shallowReactive()`로 끈다.

## 순서
1. 컴포넌트가 처음 렌더링될 때 Vue는 사용된 ref를 모두 추적한다.
2. ref가 바뀌면 추적 중인 컴포넌트의 재렌더링이 트리거된다.
3. DOM 업데이트는 동기적으로 적용되지 않고 "다음 틱"까지 모인다. 그래서 상태를 여러 번 바꿔도 컴포넌트는 한 번만 업데이트된다.
4. 바뀐 DOM을 바로 읽어야 하면 `await nextTick()` 뒤에 읽는다.

## 주의
- `let state = reactive({...})`에 새 `reactive()`를 다시 대입하면 첫 참조와 연결이 끊긴다.
- `let { count } = state`처럼 원시 속성을 구조 분해하거나 함수에 넘기면 반응성이 끊긴다.
- 템플릿 언래핑은 최상위 속성에만 된다. `{{ object.id + 1 }}`은 `[object Object]1`이 되므로 `id`를 최상위로 구조 분해한다.', '## 설계 의도
일반 자바스크립트는 단순 변수의 읽기·쓰기를 감지할 수 없다. Vue는 객체 속성의 getter에서 추적하고 setter에서 트리거하는 방식을 택했고, 그 결과가 ref의 `.value`다. 같은 이유로 ref는 함수에 넘겨도 최신 값과 반응성 연결을 유지해 재사용 코드로 빼기 좋다.

## ref와 reactive 중 무엇을
`reactive()`는 속성 접근으로 추적하므로 같은 객체 참조를 계속 써야 한다. 객체 교체, 원시 속성 구조 분해, 속성을 함수에 넘기기에서 연결이 끊기고 원시 타입은 담지 못한다. 문서는 이 한계 때문에 `ref()`를 기본으로 권한다. `reactive()` 안의 ref는 자동 언래핑되지만, 반응형 배열이나 Map의 요소인 ref는 언래핑되지 않아 `.value`가 필요하다는 비대칭도 기억한다.

## 성능 선택지
깊은 반응성은 편하지만 대용량 객체를 관찰하는 비용이 든다. `shallowRef()`는 `.value` 접근만 추적하므로 큰 불변 구조나 외부 라이브러리가 관리하는 상태에 쓴다.

## 위험
- 원본 객체를 직접 바꾸면 업데이트가 일어나지 않는다. 항상 프록시만 다룬다.
- 옵션 API에서 `data()`에 없던 속성을 `this`에 직접 붙이면 반응형 업데이트를 일으키지 못한다.
- 디바운스처럼 상태를 가진 함수를 `methods`에 바로 두면 인스턴스끼리 공유되어 서로 간섭한다.',
 '<script setup>
import { ref } from "vue";

const count = ref(0);
const todos = ref([]);

function add(text) {
  todos.value.push({ id: Date.now(), text });
  count.value++;
}
</script>

<template>
  <p>할 일 {{ count }}개</p>
  <button @click="add(''새 할 일'')">추가</button>
</template>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/essentials/reactivity-fundamentals'),

-- data/seed/concepts/vue/slots.md
('슬롯 (slot)', 'vue', 'JUNIOR',
 '슬롯은 부모가 자식 컴포넌트 안의 정해진 자리에 원하는 템플릿을 끼워 넣게 하는 기능이다. 모달, 카드, 레이아웃처럼 틀은 같고 내용만 다른 컴포넌트를 만들 때 쓴다.',
 '슬롯은 컴포넌트 안에 뚫어 둔 "빈 액자"예요. 액자 틀은 자식 컴포넌트가 만들고, 그 안에 넣을 그림은 부모가 골라 끼워요.', '자식 템플릿의 `<slot>` 아웃렛 자리에 부모가 넘긴 템플릿 조각이 렌더링된다. `name` 속성과 `v-slot`(축약 `#`)으로 여러 자리를 구분하고, 슬롯 props로 자식 데이터를 부모에 넘긴다.', '슬롯은 템플릿을 함수 인자처럼 넘겨 틀과 내용을 나누는 설계다. 스코프드 슬롯은 로직과 시각 출력을 함께 조합하게 해 주지만, 로직만 재사용할 때는 컴포넌트 중첩 비용이 붙는다.',
 '## 핵심
- 기본 슬롯: 자식의 `<slot />` 자리에 부모가 태그 사이에 넣은 내용이 들어간다. `<slot>기본 내용</slot>`으로 대체 내용을 둘 수 있다.
- 이름 있는 슬롯: 자식 `<slot name="footer" />`, 부모 `<template #footer>...</template>`.
- 범위 슬롯: 자식이 `<slot :item="item" />`처럼 데이터를 올려 주면, 부모가 `<template #default="{ item }">`로 받아 그리는 방식을 정한다. 목록 컴포넌트에서 항목 모양을 부모가 정할 때 쓴다.

## 주의
- props로 충분한 단순 텍스트까지 슬롯으로 받으면 사용법이 복잡해진다.
- 슬롯 내용은 부모의 범위에서 컴파일된다. 슬롯 안에서는 부모의 변수만 쓸 수 있고, 자식 데이터는 범위 슬롯으로 받아야 한다.',
 '액자 가게를 떠올려 보세요. 가게(자식 컴포넌트)는 멋진 액자 틀을 만들어 두고, 손님(부모 컴포넌트)은 그 안에 넣을 사진을 가져와요. 같은 틀에 가족사진도, 풍경 사진도 넣을 수 있죠. 슬롯이 바로 이 액자 안쪽 자리예요. 예를 들어 화려한 버튼 컴포넌트는 버튼 모양과 스타일만 맡고, 버튼 안 글자나 아이콘은 쓰는 쪽이 정해요.

손님이 사진을 안 가져오면 가게에서 기본 그림을 넣어 둘 수도 있어요. 이것을 폴백(기본) 콘텐츠라고 해요.

## 용어
- 슬롯 아웃렛: 자식 템플릿의 `<slot>` 태그. 내용이 들어갈 자리
- 슬롯 콘텐츠: 부모가 컴포넌트 태그 사이에 넣은 내용
- 명명된 슬롯: 이름을 붙여 자리를 여러 개 만든 슬롯 (header, footer 등)

## 언제 보게 되나
AI가 만든 모달, 카드, 레이아웃 컴포넌트에서 `<slot />`과 부모 쪽 `<template #header>`를 자주 봐요. 틀은 같고 내용만 바뀌는 화면이면 슬롯일 가능성이 높아요.', '## 핵심
- 이름 없는 `<slot>`은 암묵적으로 `default`다. `<slot name="header">`로 이름을 붙이고, 부모는 `<template v-slot:header>`나 `<template #header>`로 채운다.
- `<slot>` 태그 사이에 쓴 내용은 폴백이며, 부모가 아무것도 주지 않을 때만 렌더링된다.
- 기본·명명 슬롯을 함께 받으면 `<template>`이 아닌 최상위 노드는 기본 슬롯 콘텐츠가 된다.
- `$slots`와 `v-if`를 조합해 콘텐츠가 전달됐을 때만 감싸는 요소를 그린다.

## 순서
1. 부모 템플릿에서 슬롯 콘텐츠가 정의되므로 부모 스코프의 데이터로 평가된다.
2. 자식은 `<slot text="hello" :count="1" />`처럼 아웃렛에 속성을 넘기며 렌더링한다.
3. 부모는 `v-slot="{ text, count }"`로 그 슬롯 props를 받아 표현식에 쓴다.

이 순서 때문에 슬롯 콘텐츠는 기본적으로 자식 데이터를 볼 수 없다. 자식 값이 필요하면 2번처럼 자식이 직접 넘겨야 한다.

## 주의
- 명명된 슬롯과 기본 스코프드 슬롯을 섞을 때 컴포넌트 태그에 직접 `v-slot`을 쓰면 컴파일 오류가 난다. 기본 슬롯도 `<template #default="...">`로 명시한다.
- 슬롯의 `name`은 예약어라 슬롯 props에 들어가지 않는다.
- 자식의 `<style scoped>`는 슬롯 콘텐츠에 적용되지 않는다. 부모에서 스타일을 주거나 자식에서 `:deep()`을 쓴다.', '## 설계 의도
슬롯은 함수에 인자를 넘기듯 템플릿 조각을 넘기는 구조다. 자식은 바깥 틀과 스타일을, 부모는 안쪽 내용을 책임진다. 표현식이 정의된 스코프만 보게 한 것은 자바스크립트 렉시컬 스코프와 맞추기 위해서이고, 그래서 자식 데이터는 슬롯 props라는 명시적 통로로만 건넨다. 스코프드 슬롯은 실제로 자식이 props를 인자로 호출하는 슬롯 함수에 가깝게 컴파일된다.

## 다른 선택지와 기준
- 스코프드 슬롯: 목록 컴포넌트가 데이터 로딩·페이지네이션 로직과 시각 출력을 함께 캡슐화하고, 각 항목의 모양만 부모에게 맡길 때 맞다.
- 렌더리스 컴포넌트: 로직만 담고 출력은 전부 슬롯에 위임한다. 문서는 이 경우 대부분을 컴포지션 API(컴포저블)로 더 효율적으로 만들 수 있고 불필요한 컴포넌트 중첩 비용도 피할 수 있다고 본다.
- 단순한 값 전달이라면 props로 충분하다.

## 위험
- 기본 슬롯 props가 다른 명명된 슬롯에서도 보일 것이라 착각하기 쉽다. 기본 슬롯을 명시적 `<template>`으로 쓰면 스코프 경계가 드러난다.
- 동적 슬롯 이름 `#[dynamicSlotName]`은 동적 디렉티브 인자의 문법 제약을 그대로 따른다.',
 '<!-- BaseCard.vue -->
<template>
  <section class="card">
    <header><slot name="header">제목 없음</slot></header>
    <slot />
    <footer v-if="$slots.footer"><slot name="footer" /></footer>
  </section>
</template>

<!-- DataList.vue: 범위 슬롯 -->
<template>
  <ul>
    <li v-for="item in items" :key="item.id"><slot :item="item" /></li>
  </ul>
</template>

<!-- 부모 -->
<BaseCard>
  <template #header>트랜잭션 전파</template>
  <p>REQUIRED와 REQUIRES_NEW의 차이</p>
  <template #footer><button>찜</button></template>
</BaseCard>

<DataList :items="concepts">
  <template #default="{ item }">{{ item.name }} · {{ item.difficulty }}</template>
</DataList>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/components/slots'),

-- data/seed/concepts/vue/store-to-refs.md
('storeToRefs', 'vue', 'JUNIOR',
 'Pinia 스토어를 구조 분해하면 반응성이 끊긴다. storeToRefs로 state와 getter를 ref로 꺼내면 반응성을 유지한 채 구조 분해할 수 있다.',
 'storeToRefs는 Pinia 스토어에서 값을 꺼내면서도 반응성을 지켜 주는 도구예요. 스토어를 그냥 구조 분해하면 반응성이 끊겨 처음 값에 멈춰 버려요.', '`storeToRefs(store)`는 스토어의 반응형 속성(state·getter)마다 ref를 만들어 돌려준다. 그래서 `const { name } = storeToRefs(store)`로 구조 분해해도 반응성이 유지된다. action은 스토어에서 바로 꺼낸다.', '스토어를 `reactive`로 감싸 getter에 `.value`를 쓰지 않게 한 대신, setup의 props처럼 구조 분해할 수 없게 되었다. `storeToRefs()`는 그 대가를 반응형 속성만 ref로 바꿔 메우고, action·비반응형 속성은 일부러 건너뛴다.',
 '## 핵심
- `const { user } = useAuthStore()`는 그 순간의 값만 복사한다. 이후 변경이 화면에 반영되지 않는다.
- `const { user } = storeToRefs(store)`는 ref를 돌려주므로 반응성이 유지된다.
- action(함수)은 `storeToRefs`로 꺼내지 않고 스토어에서 직접 구조 분해한다.

## 주의
- 스토어를 그대로 구조 분해한 값은 처음 값에 고정되어, 이후 action을 불러 스토어가 바뀌어도 따라 바뀌지 않는다.',
 'Pinia 스토어에서 `const { name } = store`처럼 값을 꺼내면 반응성이 끊겨요. 나중에 스토어 값이 바뀌어도 꺼낸 `name`은 처음 값 그대로예요. 전광판을 사진으로 찍어 두면 골이 들어가도 사진 속 점수는 그대로인 것과 비슷하다고 생각하면 쉬워요.

`storeToRefs(store)`로 꺼내면 반응성이 유지돼서, 스토어 값이 바뀔 때 꺼낸 값도 함께 바뀌어요. 값을 바꾸는 메서드인 action은 `storeToRefs` 없이 스토어에서 바로 꺼내도 돼요.

## 용어
- 구조 분해: `const { name, doubleCount } = store`처럼 스토어에서 여러 속성을 한 번에 꺼내는 것이에요. 스토어에 그대로 쓰면 반응성이 끊겨요.
- ref: `storeToRefs`가 스토어의 반응형 속성마다 만들어 주는 값이에요. 반응성을 유지한 채 꺼낼 수 있게 해 줘요.
- action: 스토어의 메서드예요. 스토어에 바인딩되어 있어서 바로 구조 분해해도 돼요.

## 언제 보게 되나
컴포넌트에서 스토어 값이 화면에 반영되지 않으면, 스토어를 `storeToRefs` 없이 구조 분해했는지부터 확인해 보세요.', '## 핵심
- `useXxxStore()`가 돌려주는 스토어는 `reactive`로 감싼 객체다. setup의 props처럼 바로 구조 분해하면 반응성이 끊긴다.
- `storeToRefs(store)`는 모든 반응형 속성에 대해 ref를 만든다. 플러그인이 추가한 속성도 포함된다.
- action과 비반응형 속성(ref도 reactive도 아닌 값)은 건너뛴다.
- action은 스토어에 바인딩되어 있으므로 `const { increment } = store`처럼 스토어에서 직접 구조 분해해도 된다.

## 순서
1. `const store = useCounterStore()`로 스토어를 먼저 얻는다. 스토어는 컴포넌트 `<script setup>` 안에서 `use...Store()`를 호출해야 만들어진다.
2. `const { name, doubleCount } = storeToRefs(store)`로 state·getter를 ref로 꺼낸다.
3. `const { increment } = store`로 action을 꺼낸다.

state와 action을 따로 꺼내는 이유는 `storeToRefs()`가 action을 반환하지 않기 때문이다.

## 주의
- `const { name, doubleCount } = store`로 꺼내면 `name`은 처음 값, `doubleCount`는 처음 계산값에 고정된다. 이후 `store.increment()`를 불러도 바뀌지 않는다.', '## 설계 의도
Pinia는 스토어를 `reactive` 객체로 감싸 getter에도 `.value`를 붙이지 않게 했다. 그 대가로 Vue의 `reactive()`가 가진 구조 분해 한계를 그대로 물려받았다. `storeToRefs()`는 반응형 속성만 골라 ref로 감싸, 편한 접근과 구조 분해를 함께 쓰게 해 주는 보정 장치다. action을 일부러 빼는 것은 action이 이미 스토어에 바인딩된 함수라 ref로 만들 이유가 없기 때문이다.

## 다른 선택지와 기준
- 구조 분해하지 않고 `store.doubleCount`처럼 스토어에서 직접 읽는다. 쓰는 속성이 몇 개뿐이라면 이쪽이 읽기 쉬운 편이다.
- `computed(() => store.doubleCount)`처럼 computed로 감싸 꺼내도 반응형이 유지된다.
- 문서는 `storeToRefs()`가 스토어에서 state만 쓰고 action은 부르지 않을 때 유용하다고 설명한다.

## 위험
- 구조 분해로 반응성이 끊겨도 오류가 나지 않아 조용히 화면이 멈춘다.
- setup 스토어에서 반환하지 않은 값이나 ref·reactive가 아닌 값은 `storeToRefs()` 결과에 나오지 않는다.',
 '<script setup>
import { storeToRefs } from "pinia";
import { useAuthStore } from "@/stores/auth";

const store = useAuthStore();
const { user, isLoggedIn } = storeToRefs(store); // 반응성 유지
const { logout } = store;                         // 액션은 그대로
</script>

<template>
  <span v-if="isLoggedIn">{{ user.nickname }}</span>
  <button v-if="isLoggedIn" @click="logout">로그아웃</button>
</template>',
 'PUBLISHED', 'SEED', 'https://pinia.vuejs.org/core-concepts/#Destructuring-from-a-Store'),

-- data/seed/concepts/vue/template-ref.md
('템플릿 ref (useTemplateRef)', 'vue', 'JUNIOR',
 '템플릿 ref는 렌더링된 DOM 요소나 자식 컴포넌트 인스턴스에 직접 접근하는 방법이다. 포커스 주기, 스크롤, 차트 라이브러리 연결처럼 DOM을 직접 다뤄야 할 때 쓴다.',
 '템플릿 ref는 화면에 그려진 특정 요소에 붙이는 "이름표"예요. 이름표를 붙여 두면 스크립트에서 그 요소를 직접 찾아 포커스를 주거나 다른 라이브러리에 넘길 수 있어요.', '템플릿 요소에 `ref="my-input"`을 달고 `useTemplateRef(''my-input'')`(3.5+)으로 참조를 얻는다. 값은 마운트 뒤에 채워지므로 `onMounted` 이후에 `.value`로 DOM 요소나 자식 인스턴스를 쓴다.', '선언적 렌더링이 가린 DOM에 직접 닿는 탈출구다. 자식 컴포넌트 ref는 강한 결합을 만들기 쉬워, `<script setup>` 자식은 기본 비공개로 두고 `defineExpose`로 연 것만 보이게 했다.',
 '## 핵심
- 템플릿에 `ref="이름"`을 붙이고, 스크립트에서 `useTemplateRef("이름")`(Vue 3.5+)으로 가져온다.
- DOM은 마운트 뒤에 생기므로 `onMounted` 이후에 `.value`를 쓴다.
- 자식 컴포넌트는 `<script setup>`이 기본으로 닫혀 있어, 자식이 `defineExpose`로 공개한 것만 접근할 수 있다.

## 최신 문법
3.5 이전에는 `const input = ref(null)`처럼 템플릿의 ref 이름과 **같은 이름의 변수**를 선언하는 방식이었다. 지금도 동작하지만 이름이 우연히 같아서 연결되는 구조라 헷갈리기 쉽다.

## 주의
- 상태로 해결할 수 있는 일(보이기·숨기기, 값 바꾸기)을 DOM 직접 조작으로 하지 않는다. 반응성과 어긋난다.
- `v-if`로 사라진 요소의 ref는 `null`이다.',
 '교실에서 선생님이 "철수야" 하고 이름을 부르면 그 학생을 바로 찾을 수 있죠. Vue는 보통 화면을 알아서 그려 주기 때문에 우리가 요소를 하나하나 찾을 일이 적어요. 그래도 가끔은 특정 요소를 직접 불러야 할 때가 있어요. 화면이 열리자마자 검색창에 커서를 깜빡이게 하거나, 차트 같은 외부 라이브러리에 그릴 자리를 알려 줄 때예요. 이때 요소에 `ref`라는 이름표를 붙이고 스크립트에서 그 이름으로 불러요.

단, 학생이 교실에 들어오기 전에는 이름을 불러도 대답이 없겠죠. 요소도 화면에 붙은 뒤에야 찾을 수 있어요.

## 용어
- DOM 요소: 화면에 실제로 그려진 `<input>`, `<div>` 같은 태그
- 마운트: 컴포넌트가 화면에 붙은 상태
- 참조: 그 요소를 가리키는 값

## 언제 보게 되나
AI가 만든 코드에서 `input.value.focus()`, 스크롤 이동, 차트 초기화 코드 옆에 `ref="..."`가 있다면 템플릿 ref예요.', '## 핵심
- `useTemplateRef()`의 첫 인자는 템플릿의 `ref` 값과 같아야 한다. TypeScript에서는 IDE와 `vue-tsc`가 어떤 요소인지 보고 타입을 추론한다.
- 3.5 이전에는 템플릿 `ref` 값과 같은 이름의 `ref(null)` 변수를 선언했다. 옵션 API에서는 `this.$refs.input`으로 읽는다.
- 자식 컴포넌트에 달면 참조는 그 컴포넌트 인스턴스다.
- `v-for` 안에서는 ref 값이 요소 배열이 되고 마운트 뒤에 채워진다.

## 순서
1. 첫 렌더가 일어나는 동안에는 요소가 아직 없어 ref가 `null`(`$refs`는 `undefined`)이다.
2. 마운트가 끝나면 ref에 요소가 들어간다. 그래서 `onMounted` 안에서 `input.value.focus()`를 부른다.
3. `v-if` 등으로 요소가 언마운트되면 다시 `null`이 된다.

이 때문에 `watchEffect`로 ref를 감시한다면 `if (input.value)`로 `null`인 경우를 꼭 처리한다.

## 주의
- 템플릿 표현식에서 ref를 바로 읽으면 첫 렌더에서 비어 있다.
- `v-for` ref 배열은 원본 배열과 같은 순서를 보장하지 않는다. 인덱스로 짝짓지 않는다.
- 자식이 `defineExpose`를 쓴다면 `await` 전에 호출해야 노출된다.', '## 설계 의도
Vue의 선언적 렌더링은 대부분의 DOM 조작을 감추지만, 포커스나 서드파티 라이브러리 초기화처럼 직접 접근이 필요한 경우를 위해 `ref`라는 특별한 속성을 남겼다. 3.5의 `useTemplateRef()`는 변수 이름과 템플릿 문자열이 우연히 같아야 연결되던 방식을 명시적인 인자로 바꿨다.

## 컴포넌트 ref의 결합 문제
옵션 API 자식이나 `<script setup>`이 아닌 자식을 참조하면 부모는 자식의 `this`와 같은 인스턴스를 얻어 모든 속성·메서드에 접근한다. 이것은 구현 세부에 강하게 결합된 코드를 만들기 쉽다. 그래서 문서는 컴포넌트 ref를 꼭 필요할 때만 쓰고, 대부분은 props와 emit 인터페이스로 상호작용하라고 권한다. `<script setup>` 자식은 기본 비공개이고, `defineExpose({ a, b })`로 공개한 것만 보인다. 옵션 API에서는 `expose` 옵션으로 같은 제한을 건다.

## 다른 선택지
함수 ref(`:ref="(el) => { ... }"`)는 컴포넌트가 업데이트될 때마다 호출되어 참조를 어디에 저장할지 직접 정한다. 언마운트 시 인자로 `null`을 받으므로 정리 코드를 함께 둘 수 있다. 동적으로 많은 요소를 다루거나 저장 위치를 직접 정해야 할 때 맞다.',
 '<script setup>
import { useTemplateRef, onMounted } from "vue";

const searchInput = useTemplateRef("search");

onMounted(() => {
  searchInput.value.focus();   // 화면이 열리면 검색창에 포커스
});
</script>

<template>
  <input ref="search" type="search" placeholder="개념 검색" />
</template>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/essentials/template-refs'),

-- data/seed/concepts/vue/v-if-v-for-key.md
('v-if·v-for와 key', 'vue', 'BEGINNER',
 'v-if는 조건에 따라 요소를 만들거나 없애고, v-for는 배열을 반복해 요소를 그린다. v-for에는 항목을 구분하는 고유한 :key를 붙여야 Vue가 바뀐 부분만 정확히 갱신한다.',
 'v-for는 목록을 한 줄씩 찍어 내는 "도장"이고, key는 줄마다 붙이는 "이름표"예요. 이름표가 있어야 목록 순서가 바뀌어도 Vue가 누가 누구인지 헷갈리지 않아요.', '`v-for="item in items"`로 배열·객체·정수를 반복 렌더링하고, `:key="item.id"`로 각 노드의 정체성을 알려 준다. 같은 요소에 `v-if`를 함께 두면 `v-if`가 먼저 평가된다.', 'key 없는 기본 "제자리 패치"는 DOM을 옮기지 않아 효율적이지만, 자식 상태나 입력 값에 기대는 목록에서는 상태가 엇갈린다. key는 그 효율 일부를 정체성 추적과 맞바꾸는 장치다.',
 '## 핵심
- `v-if` / `v-else-if` / `v-else`: 조건이 거짓이면 DOM에서 제거된다.
- `v-show`: CSS `display`만 바꾼다. 자주 토글하는 요소에 유리하다.
- `v-for="item in items" :key="item.id"`: key는 DB id처럼 바뀌지 않는 고유 값을 쓴다.

## 주의
- **배열 인덱스를 key로 쓰지 않는다.** 항목을 추가·삭제·정렬하면 인덱스가 바뀌어 입력 값이나 상태가 엉뚱한 항목에 붙는다.
- **같은 요소에 v-if와 v-for를 함께 쓰지 않는다.** Vue 3에서는 v-if가 먼저 평가되어 반복 변수를 쓸 수 없다(Vue 2와 반대). 걸러진 목록은 computed로 만들거나 `<template v-for>`로 감싼다.
- 목록이 비었을 때의 화면(빈 상태)을 `v-if`로 따로 보여 준다.',
 '출석부를 떠올려 보세요. 학생들이 자리를 바꿔 앉았는데 선생님이 "첫째 줄, 둘째 줄" 하고 자리 번호로만 기억한다면, 누가 숙제를 냈는지 엉뚱하게 기록할 수 있어요. 학생마다 이름표가 있으면 자리가 바뀌어도 정확히 찾아내죠.

Vue의 `v-for`는 배열을 돌며 같은 모양의 요소를 여러 개 그려 줘요. 이때 `:key`가 학생 이름표 역할을 해요. 항목마다 바뀌지 않는 고유한 값(보통 `id`)을 key로 붙이면, 목록 순서가 바뀌거나 항목이 빠져도 Vue가 각 줄을 제대로 알아봐요.

## 용어
- 디렉티브: `v-for`, `v-if`처럼 `v-`로 시작하는 Vue 전용 속성
- 별칭: `item in items`에서 지금 반복 중인 항목을 부르는 이름(`item`)
- key: 각 줄을 구분하는 고유한 값

## 언제 보게 되나
AI가 만든 목록 화면에는 거의 항상 `<li v-for="item in items" :key="item.id">`가 있어요. key가 빠졌거나 같은 줄에 `v-if`가 함께 붙어 있다면 고쳐야 할 신호예요.', '## 핵심
- 두 번째 별칭으로 인덱스를 받는다: `(item, index) in items`. 객체는 `(value, key, index)`, 정수 `n in 10`은 1부터 시작한다.
- 여러 요소를 묶어 반복하려면 `<template v-for>`를 쓰고, key는 `<template>`에 단다.
- key는 문자열·숫자 같은 원시 값이어야 한다. 객체를 key로 쓰지 않는다.
- 컴포넌트에 `v-for`를 쓰면 데이터가 자동으로 들어가지 않는다. `:item="item"`처럼 props로 넘긴다.

## 순서
1. 같은 노드에 `v-for`와 `v-if`가 있으면 `v-if`가 먼저 평가된다.
2. 그래서 `v-if="!todo.isComplete"`에서 `todo`는 아직 정의되지 않아 오류가 난다.
3. 목록을 거르려면 걸러진 배열을 돌려주는 computed로 바꾸고, 목록 전체를 숨기려면 `v-if`를 `ul` 같은 컨테이너로 옮긴다.

## 주의
- `push`·`splice`·`sort` 같은 변이 메서드는 감지된다. `filter`·`slice`처럼 새 배열을 돌려주는 메서드는 결과로 배열을 교체해야 한다.
- computed getter 안에서 `reverse()`·`sort()`를 부르면 원본이 바뀐다. `[...numbers].reverse()`처럼 복사본에 쓴다.
- 반복 내용이 단순하지 않다면 key를 빠뜨리지 않는다.', '## 설계 의도
key가 없을 때 Vue는 항목 순서가 바뀌어도 DOM 요소를 옮기지 않고, 각 자리에 그 인덱스의 내용을 다시 채우는 제자리 패치를 쓴다. 효율은 좋지만 출력이 자식 컴포넌트 상태나 폼 입력 같은 임시 DOM 상태에 기대면 상태가 다른 항목에 남는다. key를 주면 Vue가 노드 정체성을 추적해 기존 요소를 재사용하고 재정렬한다.

## 언제 key를 생략하나
문서는 가능하면 항상 key를 주라고 하되, 반복 내용이 컴포넌트나 상태를 가진 요소 없이 단순하거나 성능을 위해 기본 동작을 일부러 쓰는 경우를 예외로 둔다.

## 컴포넌트와 데이터 전달
`v-for`가 반복 항목을 컴포넌트에 자동 주입하지 않는 것은 의도다. 자동 주입하면 컴포넌트가 `v-for` 동작에 묶인다. props로 출처를 명시하면 다른 맥락에서도 재사용할 수 있다.

## 위험과 대안
- `v-if`와 `v-for`를 한 요소에 쓰면 암묵적 우선순위 때문에 읽기 어렵고 오류가 난다. `<template v-for>`로 감싸는 편이 더 명확하다.
- 배열을 새로 교체해도 Vue는 겹치는 객체의 DOM을 최대한 재사용하므로 전체가 다시 그려지지 않는다. 중첩 루프처럼 computed를 쓸 수 없으면 메서드로 거른다.',
 '<script setup>
import { computed } from "vue";
const props = defineProps({ concepts: Array });
const published = computed(() => props.concepts.filter((c) => c.status === "PUBLISHED"));
</script>

<template>
  <p v-if="published.length === 0">아직 공개된 카드가 없습니다.</p>
  <ul v-else>
    <li v-for="concept in published" :key="concept.id">
      {{ concept.name }}
      <span v-show="concept.wished">★</span>
    </li>
  </ul>
</template>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/essentials/list'),

-- data/seed/concepts/vue/v-model.md
('v-model과 defineModel', 'vue', 'BEGINNER',
 'v-model은 입력 값과 상태를 양방향으로 묶는다. Vue 3.4부터 자식 컴포넌트는 defineModel() 한 줄로 부모의 v-model을 받을 수 있다.',
 'v-model은 입력 칸과 변수를 "양쪽으로 이어 붙이는 끈"이에요. 칸에 글자를 쓰면 변수가 바뀌고, 변수를 바꾸면 칸에 보이는 값도 바뀌어요.', '`v-model`은 값 바인딩과 업데이트 이벤트를 합친 문법이다. 컴포넌트에서는 `modelValue` prop과 `update:modelValue` 이벤트로 확장되며, 3.4부터 자식은 `defineModel()`이 돌려주는 ref로 이를 처리한다.', '`defineModel()`은 prop + emit 보일러플레이트를 컴파일러 매크로로 감춘 설계다. 코드는 짧아지지만 내부가 단방향 prop과 이벤트라는 사실이 가려져, 기본값 때문에 부모와 자식이 어긋나는 함정이 생긴다.',
 '## 핵심
- 기본 요소: `<input v-model="keyword">`는 값 표시(`:value`)와 입력 이벤트(`@input`)를 한 번에 처리한다.
- 수식어: `v-model.trim`(앞뒤 공백 제거), `v-model.number`(숫자 변환), `v-model.lazy`(change 시점에 반영).
- 컴포넌트: 자식에서 `const model = defineModel()`을 선언하면, 부모의 `v-model` 값을 읽고 `model.value = ...`로 바꿀 수 있다.
- 여러 값을 묶으려면 이름을 붙인다: 부모 `v-model:title`, 자식 `defineModel("title")`.

## 최신 문법
3.4 이전에는 자식이 `modelValue` prop과 `update:modelValue` 이벤트를 직접 선언해야 했다. AI 코드에서 이 방식이 보이면 예전 문법이다(지금도 동작한다).

## 주의
- 같은 상태를 여러 컴포넌트가 v-model로 고치면 흐름을 추적하기 어렵다. 공유 상태는 스토어로 옮긴다.',
 '무전기 두 대를 떠올려 보세요. 한쪽에서 말하면 다른 쪽에서 들리고, 반대쪽에서 말해도 똑같이 전해지죠. `v-model`은 입력 칸과 변수 사이에 이런 무전기를 놓는 것과 같아요. 사용자가 입력 칸에 글자를 치면 변수가 바뀌고, 코드에서 변수를 바꾸면 입력 칸의 글자도 바뀌어요.

직접 만든 입력 컴포넌트에도 `v-model`을 쓸 수 있어요. 부모가 `<Child v-model="countModel" />`처럼 연결하면, 자식은 `defineModel()` 한 줄로 그 값을 받아 읽고 바꿀 수 있어요.

## 용어
- 양방향 바인딩: 값이 화면에서 변수로, 변수에서 화면으로 두 방향 모두 흐르는 것
- 매크로: 컴파일할 때 더 긴 코드로 바뀌는 특별한 함수 (`defineModel` 등)
- 수식어: `v-model.trim`처럼 점 뒤에 붙여 동작을 조금 바꾸는 표시

## 언제 보게 되나
로그인·검색·글쓰기 폼처럼 입력이 있는 화면에서 거의 항상 봐요. AI가 만든 입력 컴포넌트 안에 `const model = defineModel()`이 있다면 부모의 `v-model`을 받는 컴포넌트예요.', '## 핵심
- 네이티브 `<input v-model="searchText">`는 `:value="searchText"`와 `@input="searchText = $event.target.value"`로 확장된다.
- 컴포넌트에서는 `:model-value`와 `@update:model-value`로 확장된다.
- `defineModel()`이 반환하는 ref의 `.value`는 부모 값과 동기화되고, 자식이 바꾸면 부모 값도 업데이트된다. 이 ref를 다시 네이티브 input의 `v-model`에 넘길 수 있다.
- prop 옵션을 그대로 받는다: `defineModel({ required: true })`, `defineModel({ default: 0 })`.
- 인자: 부모 `v-model:title`, 자식 `defineModel(''title'')`. 여러 개를 묶어 다중 바인딩을 만든다.

## 순서
1. 부모의 `v-model="foo"`는 `:modelValue="foo"`와 `@update:modelValue`로 컴파일된다.
2. 자식의 `defineModel()`은 `modelValue` prop과 `update:modelValue` 이벤트로 확장된다.
3. 자식이 `model.value`를 바꾸면 이벤트가 발생하고, 부모가 `foo`를 새 값으로 바꾼다.

결국 값을 실제로 바꾸는 쪽은 부모다. 자식은 이벤트로 요청할 뿐이라 props의 단방향 원칙이 지켜진다.

## 주의
- 3.4 이전 코드는 `defineProps([''modelValue''])`와 `defineEmits([''update:modelValue''])`를 직접 쓴다. 같은 동작의 장황한 형태다.
- 배열·객체 기본값은 함수로 감싸 지정한다.', '## 설계 의도
컴포넌트 v-model은 결국 prop 하나와 이벤트 하나의 약속이다. 3.4 이전에는 자식이 이를 매번 직접 선언해야 했고, `defineModel()`은 이 패턴을 컴파일러가 대신 만들도록 했다. 그 대가로 내부 확장 결과를 모르면 동작을 오해하기 쉽다.

## 위험
`defineModel({ default: 1 })`처럼 기본값을 두고 부모가 값을 주지 않으면 동기화가 깨질 수 있다. 부모의 `myRef`는 `undefined`인데 자식의 model은 `1`인 상태가 된다. 부모가 항상 값을 넘기는 계약이면 `required: true`가 더 안전하다.

## 다른 선택지와 기준
- 옵션 API에서는 `props: [''modelValue'']`, `emits: [''update:modelValue'']`를 선언하거나, get은 prop을 돌려주고 set은 이벤트를 emit하는 쓰기 가능한 computed로 구현한다.
- 커스텀 수식어는 `const [model, modifiers] = defineModel()`로 받고, `get`·`set` 옵션에서 값을 변환한다. 3.4 이전에는 `modelModifiers` prop(인자가 있으면 `titleModifiers`처럼 arg + "Modifiers")으로 받는다.
- 여러 필드를 한 컴포넌트에서 묶을 때는 `v-model:first-name`, `v-model:last-name`처럼 인자별 바인딩을 쓴다. 컴포넌트에 추가 옵션이 필요 없다.',
 '<!-- SearchInput.vue -->
<script setup>
const keyword = defineModel({ type: String, default: "" });
</script>

<template>
  <input v-model.trim="keyword" placeholder="개념 검색" />
</template>

<!-- 부모 -->
<script setup>
import { ref } from "vue";
const keyword = ref("");
</script>

<template>
  <SearchInput v-model="keyword" />
  <p>검색어: {{ keyword }}</p>
</template>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/components/v-model'),

-- ───────────── database ─────────────

-- data/seed/concepts/database/datetime-types.md
('날짜·시간 타입 (DATETIME·TIMESTAMP)', 'database', 'BEGINNER',
 'MySQL에서 날짜와 시각을 함께 담는 타입은 DATETIME과 TIMESTAMP다. 둘은 담을 수 있는 범위와 시간대 변환 여부가 달라서, 무엇을 저장하느냐에 따라 골라 쓴다.',
 '달력과 시계를 함께 적는 칸이에요. DATETIME은 적은 그대로 보관하고, TIMESTAMP는 세계 표준시로 바꿔 보관했다가 꺼낼 때 내 시간대로 다시 바꿔 줘요.', '`DATETIME`은 입력한 날짜·시각을 시간대 변환 없이 저장하고, `TIMESTAMP`는 세션 `time_zone` 기준으로 UTC 변환을 거쳐 저장·조회한다. 범위와 소수 초 자릿수 지정도 함께 고른다.', '`TIMESTAMP`는 UTC 저장과 연결별 시간대 변환을 얻는 대신 2038년까지라는 좁은 범위를 받아들이고, `DATETIME`은 넓은 범위를 얻는 대신 값이 어느 시간대 기준인지 애플리케이션이 책임진다.',
 '## 핵심
- Spring Boot + MyBatis 코드에서는 `created_at`·`updated_at`·예약 시각 같은 컬럼으로 만난다. Java 쪽은 보통 `LocalDateTime` 필드로 주고받는다.
- `DATETIME`은 받은 날짜·시각을 글자 그대로 보관한다. 그 값이 어느 시간대 기준인지는 함께 저장되지 않는다.
- `TIMESTAMP`는 세션 `time_zone` 기준으로 받은 값을 UTC로 바꿔 보관하고, 읽을 때 그 세션의 시간대로 되돌려 준다.
- `TIMESTAMP`는 2038년 1월 19일(UTC)을 넘는 값을 담지 못한다. 먼 미래 값이 들어갈 컬럼은 `DATETIME`으로 만든다.

## 주의
- 서버·연결마다 `time_zone`이 다르면 같은 `TIMESTAMP` 행이 서로 다른 시각으로 보인다.
- `NOW()`나 `DEFAULT CURRENT_TIMESTAMP`로 채운 값은 그 순간 세션 시간대의 시각이다. DB 시간대가 UTC면 한국 시각보다 9시간 이른 값이 들어간다.
- 소수 초가 필요하면 `DATETIME(3)`처럼 자릿수를 적는다. 적지 않으면 초 단위까지만 남는다.',
 'DATETIME과 TIMESTAMP는 둘 다 "몇 년 몇 월 며칠 몇 시 몇 분 몇 초"를 담는 칸이에요. 차이는 보관하는 방식이에요.

비유하면 DATETIME은 메모지에 "19시"라고 적어 두는 것과 같아요. 누가 어디서 읽든 "19시"로 보여요. TIMESTAMP는 적을 때 세계 표준시로 바꿔 적어 두고, 읽는 사람의 시간대에 맞춰 다시 바꿔 보여 줘요. 그래서 읽는 쪽 시간대 설정이 바뀌면 보이는 값도 바뀌어요.

TIMESTAMP는 담을 수 있는 기간이 짧아요. 2038년 1월 19일을 넘는 값은 넣을 수 없어요. 반면 DATETIME은 9999년까지 담을 수 있어요.

## 용어
- **UTC**: 세계 표준시예요. 시간대마다 다른 시각을 하나의 기준으로 맞출 때 써요.
- **시간대(time zone)**: 지역마다 다른 시각 기준이에요. MySQL에서는 연결마다 `time_zone` 값으로 정해요.
- **소수 초**: 1초보다 작은 단위예요. `DATETIME(3)`이면 밀리초까지 담아요.

게시글의 작성 시각, 예약 일정, 로그인 기록처럼 "언제"를 저장하는 테이블을 만들 때 이 두 타입 중 하나를 고르게 돼요.', '## 순서
1. 애플리케이션이 커넥션을 열면 그 세션의 `time_zone`이 정해진다. 따로 바꾸지 않으면 서버의 전역 설정을 따른다.
2. 매퍼가 `#{savedAt}`으로 `LocalDateTime` 값을 넘기면, `TIMESTAMP` 컬럼은 그 값을 세션 시간대의 시각으로 보고 UTC로 바꿔 둔다. `DATETIME` 컬럼은 받은 값을 손대지 않는다.
3. 조회할 때 `TIMESTAMP`는 조회하는 세션의 시간대로 다시 바꿔 돌려준다.
4. 그래서 넣은 세션과 읽는 세션의 시간대가 같으면 두 타입 모두 넣은 값이 나오고, 다르면 `TIMESTAMP`만 시차만큼 달라진다.

## 고르는 기준
- 예약·일정처럼 "그 지역의 몇 시"가 뜻인 값, 만료일처럼 2038년을 넘을 수 있는 값은 `DATETIME`.
- 기록 시점처럼 "언제 일어났나"가 뜻이고 여러 시간대에서 읽는 값은 `TIMESTAMP`도 후보다. 범위 한계는 감안한다.
- 어느 쪽이든 팀이 기준 시간대 하나를 정하고 모든 환경을 그 값으로 맞춘다.

## 주의
- 로컬 DB와 배포 DB의 시간대 설정이 다르면 `NOW()`로 넣은 값이 환경마다 어긋난다. 테스트가 로컬에서만 통과하는 원인이 된다.
- 컬럼 자릿수보다 긴 소수 초는 그대로 남지 않으므로, 넣은 `LocalDateTime`과 읽은 값을 그대로 `equals`로 비교하면 실패할 수 있다.', '이 선택은 "시점"을 저장하느냐 "벽시계 값"을 저장하느냐의 문제다. `TIMESTAMP`는 시점을 저장하므로 시간대가 다른 사용자에게 각자의 현지 시각을 보여 주기 쉽다. 대신 범위가 2038년에서 끝나고, 같은 행의 의미가 세션 설정에 따라 달리 읽힌다. `DATETIME`은 세션 설정과 상관없이 넣은 값이 그대로 나와 예측하기 쉽지만, 기준 시간대가 스키마에 드러나지 않는다.

그래서 흔한 운영 방식은 `DATETIME`에 한 가지 기준(UTC 또는 KST)으로만 넣기로 정하고, 변환은 애플리케이션 경계에서 한 번만 하는 것이다. 이 약속이 깨지는 곳은 보통 JVM 기본 시간대, JDBC 연결 설정, MySQL 세션 `time_zone` 세 군데다. 하나만 달라도 DB가 만든 `NOW()` 값과 애플리케이션이 만든 `LocalDateTime.now()` 값이 한 테이블에서 섞인다.

이 위험은 오류 없이 저장되다가, 배포 환경이 바뀐 뒤 "9시간 밀린 예약"으로 드러난다. 시각을 만드는 주체를 DB(`DEFAULT CURRENT_TIMESTAMP`)와 애플리케이션 중 하나로 정하고, 세 설정을 환경마다 같은 값으로 고정해 두는 것이 대책이다.',
 'CREATE TABLE reservation (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  title      VARCHAR(50) NOT NULL,
  starts_at  DATETIME NOT NULL,
  saved_at   TIMESTAMP(3) NOT NULL,
  expires_at DATETIME NOT NULL
);

-- 한국 시간대로 연결했다고 가정한다
SET time_zone = ''+09:00'';

INSERT INTO reservation (title, starts_at, saved_at, expires_at)
VALUES (''발표 리허설'', ''2026-12-24 19:00:00'', ''2026-12-24 19:00:00.250'', ''9999-12-31 23:59:59'');

-- 같은 시간대로 읽으면 두 컬럼 모두 19:00
SELECT title, starts_at, saved_at FROM reservation;

-- 시간대를 UTC로 바꿔 읽으면 TIMESTAMP만 10:00으로 바뀐다
SET time_zone = ''+00:00'';
SELECT title, starts_at, saved_at FROM reservation;

-- expires_at을 TIMESTAMP로 만들었다면 9999년 값은 범위를 벗어난다
SELECT title, expires_at FROM reservation WHERE expires_at > ''2038-01-19 03:14:07'';',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/datetime.html'),

-- data/seed/concepts/database/explain.md
('EXPLAIN 실행 계획', 'database', 'JUNIOR',
 'EXPLAIN은 쿼리를 실행하기 전에 MySQL이 어떤 테이블을 어떤 인덱스로 어떻게 읽을지 보여 준다. 느린 쿼리에서 전체 스캔이나 추가 정렬이 일어나는지 확인할 때 쓴다.',
 '내비게이션이 출발 전에 "이 길로 갈게요"라고 경로를 보여 주듯, DB가 쿼리를 어떤 순서와 방법으로 처리할지 미리 보여 주는 명령이에요.', 'MyBatis 매퍼의 SQL에서 `#{}` 자리를 실제 값으로 바꾸고 앞에 `EXPLAIN`을 붙여 실행하면 테이블마다 `key`·`type`·`rows`·`Extra`가 나온다. `key`로 인덱스 사용 여부를, `Extra`로 따로 정렬하는지를 본다.', '`EXPLAIN`은 실행 없이 옵티마이저의 계획과 추정치를 보여 주므로 싸고 안전하지만, 그 숫자는 통계에 기댄 예측이라 실제 비용과 어긋날 수 있다는 한계를 안고 읽어야 한다.',
 '## 핵심
- 쿼리 앞에 `EXPLAIN`을 붙이면 결과 대신 실행 계획이 나온다. 쿼리에 나오는 테이블마다 한 행이다.
- 먼저 볼 열은 `key`(실제로 고른 인덱스), `type`(읽는 방식), `rows`(읽을 것으로 예상한 행 수)다.
- `key`가 `NULL`이고 `type`이 `ALL`이면 인덱스 없이 테이블 전체를 읽는다.
- `Extra`는 추가 작업을 알려 준다. `Using filesort`는 인덱스 순서를 쓰지 못해 따로 정렬한다는 신호다.

## 주의
- 행이 몇 개 없는 개발 DB에서 본 계획은 운영 데이터에서 달라질 수 있다. 옵티마이저는 데이터 양과 통계를 보고 계획을 고른다.
- `rows`는 추정치다. 실제 결과 행 수와 차이가 날 수 있다.
- `possible_keys`에 인덱스가 보여도 `key`가 비어 있으면 그 인덱스는 후보였을 뿐 쓰이지 않았다.',
 '내비게이션에 목적지를 넣으면 출발하기 전에 "고속도로로 가요, 20분 걸려요" 하고 경로를 보여 주지요. `EXPLAIN`도 같아요. 쿼리를 실제로 돌리기 전에 DB가 어떤 표를 어떤 방법으로 읽을지 계획을 보여 줘요.

계획에서 가장 먼저 볼 것은 "찾아보기(인덱스)를 쓰는지, 표를 처음부터 끝까지 다 넘기는지"예요. 다 넘기는 방법은 표가 작을 때는 괜찮지만, 행이 많아지면 느려져요.

## 용어
- **실행 계획**: DB가 쿼리를 처리하려고 세운 작업 순서예요.
- **옵티마이저**: 여러 방법 중 가장 빠를 것 같은 계획을 고르는 DB 안의 부품이에요.
- **전체 스캔**: 인덱스 없이 표의 모든 행을 하나씩 읽는 방법이에요. `EXPLAIN`에서는 `type`이 `ALL`로 보여요.
- **인덱스**: 값을 정렬해 둔 찾아보기 목록이에요.

목록 화면이 느려졌을 때, 또는 AI가 "인덱스를 추가하면 빨라진다"고 제안했을 때 정말 그 인덱스가 쓰이는지 확인하려고 `EXPLAIN`을 써요.', '## 만나는 상황
목록 API가 느리다는 이야기가 나오거나, AI가 "인덱스를 추가하면 빨라진다"며 마이그레이션을 내놓을 때 쓴다. 매퍼 XML의 SQL을 복사해 `#{authorId}` 같은 자리를 실제 값으로 바꾸고, MySQL 클라이언트에서 앞에 `EXPLAIN`을 붙여 실행한다.

## 읽는 순서
1. `key`: 실제로 고른 인덱스다. 의도한 인덱스인지부터 확인해야 나머지 숫자를 해석할 수 있다.
2. `type`: 읽는 방식이다. 기본 키 등호로 한 행을 집으면 `const`, 인덱스로 같은 값을 가진 행들을 찾으면 `ref`, 인덱스로 구간을 훑으면 `range`, 테이블 전체를 읽으면 `ALL`이다.
3. `rows`: 읽을 것으로 예상한 행 수다. 돌려줄 행보다 훨씬 크면 많이 읽고 버린다는 뜻이다.
4. `Extra`: `Using filesort`(따로 정렬), `Using temporary`(임시 테이블), `Using index`(인덱스만 읽고 끝냄)를 찾는다.

## 고치는 기준
- `ALL`에 `rows`가 크다면 `WHERE` 컬럼에 맞는 인덱스를 검토한다.
- 인덱스로 거르는데 `Using filesort`가 붙는다면 정렬 컬럼을 복합 인덱스 뒤쪽에 넣을 수 있는지 본다. 예제의 `(author_id, created_at)`가 그 모양이다.
- 고친 뒤 같은 쿼리로 다시 `EXPLAIN`을 실행해 전후를 비교한다.

## 주의
- `<if>`가 들어간 동적 SQL은 조건 조합마다 계획이 다를 수 있다. 자주 쓰이는 조합과 조건이 가장 적은 조합을 함께 본다.', '`EXPLAIN`은 쿼리를 실행하지 않고 옵티마이저가 고른 계획만 보여 준다. 그래서 가볍게 쓸 수 있지만 `rows`·`filtered`는 통계에 기댄 예측이고, 실제 비용과 어긋날 수 있다. "무엇을 하려는가"는 보여 줘도 "얼마나 걸렸는가"는 보여 주지 않는 도구다.

## 다른 선택지
- `EXPLAIN ANALYZE`는 쿼리를 실제로 실행해 단계별 실제 행 수와 시간을 함께 보여 준다. 추정과 실제의 차이를 볼 수 있지만, 무거운 쿼리라면 그만큼 시간이 들고 DB에 부담을 준다.
- `FORMAT=JSON`·`FORMAT=TREE`는 기본 표 형식에 없는 세부와 단계 구조를 보여 준다.
- 어떤 쿼리를 볼지는 느린 쿼리 로그(slow query log)로 먼저 골라내는 편이 효율적이다.

## 실제로 생길 위험
- 개발 DB에서 확인한 계획을 믿고 넘어갔다가, 데이터가 쌓인 운영에서 다른 계획이 나올 수 있다.
- 계획이 마음에 들지 않는다고 `FORCE INDEX`나 `STRAIGHT_JOIN`으로 고정하면 당장은 빨라져도, 데이터 분포가 바뀌었을 때 옵티마이저가 더 나은 계획으로 옮겨 가지 못한다.
- `Using filesort`·`Using temporary`가 보인다고 곧 문제는 아니다. 결과가 작으면 비용도 작고, 결과가 커질수록 비용이 늘어나는 지점을 알려 주는 신호로 읽는다.',
 'CREATE TABLE post (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  author_id  INT NOT NULL,
  title      VARCHAR(100) NOT NULL,
  view_count INT NOT NULL,
  created_at DATETIME NOT NULL,
  INDEX idx_author_created (author_id, created_at)
);

INSERT INTO post (author_id, title, view_count, created_at) VALUES
  (1, ''첫 글'', 10, ''2026-11-01 09:00:00''),
  (1, ''둘째 글'', 3, ''2026-11-02 09:00:00''),
  (2, ''질문'', 7, ''2026-11-03 09:00:00''),
  (3, ''후기'', 25, ''2026-11-04 09:00:00'');

-- 기본 키로 한 행: type = const
EXPLAIN SELECT * FROM post WHERE id = 2;

-- 복합 인덱스의 왼쪽 컬럼으로 검색: possible_keys·key에 idx_author_created가 나온다
EXPLAIN SELECT id, title FROM post WHERE author_id = 1 ORDER BY created_at DESC;

-- 인덱스 없는 컬럼 조건 + 정렬: key = NULL, Extra에 Using filesort가 보일 수 있다
EXPLAIN SELECT id, title FROM post WHERE view_count > 5 ORDER BY view_count DESC;

-- 세부 정보는 JSON 형식으로
EXPLAIN FORMAT=JSON SELECT id, title FROM post WHERE author_id = 1;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/explain-output.html'),

-- data/seed/concepts/database/group-by-aggregate.md
('GROUP BY와 집계 함수', 'database', 'BEGINNER',
 '집계 함수(COUNT·SUM·AVG·MAX·MIN)는 여러 행의 값을 하나로 줄인다. GROUP BY와 함께 쓰면 "글마다 댓글 수"처럼 묶음별 통계를 한 번의 쿼리로 구할 수 있다.',
 '반 학생들의 점수를 "반마다 평균", "반마다 인원수"처럼 묶어서 한 줄로 줄여 주는 계산이에요. 묶는 기준을 GROUP BY에 적어요.', '`GROUP BY` 컬럼으로 행을 묶고, 묶음마다 `COUNT()`·`SUM()`·`AVG()`·`MAX()`·`MIN()`으로 값을 하나 계산한다. `COUNT(*)`와 `COUNT(col)`은 `NULL` 처리 방식이 다르다.', '집계 함수가 `NULL`을 무시하고 빈 입력에 `NULL`을 돌려주는(`COUNT`는 0) 규칙은 SQL의 일관성을 지키지만, 그 결과를 받는 애플리케이션이 0과 "값 없음"을 직접 구분해야 하는 부담을 남긴다.',
 '## 핵심
- 목록 화면에 "글마다 댓글 수"를 붙일 때, 글마다 `COUNT` 쿼리를 따로 보내지 않고 `GROUP BY` 한 번으로 묶음별 숫자를 구한다.
- `COUNT(*)`는 행 수를, `COUNT(col)`은 `col`이 `NULL`이 아닌 행 수를 센다. `SUM`·`AVG`·`MAX`·`MIN`도 `NULL`은 빼고 계산한다.
- `WHERE`는 묶기 전에 행을 거르고, `HAVING`은 묶은 뒤 집계 결과로 묶음을 거른다.
- MySQL 8은 기본으로 `ONLY_FULL_GROUP_BY`가 켜져 있어, 묶음마다 값이 하나로 정해지지 않는 컬럼을 `SELECT`에 두면 오류를 낸다.

## 주의
- `LEFT JOIN` 뒤 `COUNT(*)`는 댓글 없는 글도 1로 센다. 오른쪽 테이블 컬럼(`COUNT(c.id)`)을 센다.
- 묶음에 값이 하나도 없으면 `SUM()`은 `0`이 아니라 `NULL`이다. 기본형으로 받으려면 `COALESCE(SUM(x), 0)`을 쓴다.
- 자식 테이블 두 개를 한꺼번에 조인해 집계하면 행이 곱해져 합계가 부풀려진다.
- `GROUP_CONCAT()` 결과는 길이 제한에서 잘린다. 긴 목록은 따로 조회한다.',
 '반 성적표를 떠올려 보세요. 학생이 한 줄씩 적힌 표에서 "1반 평균 점수", "2반 학생 수"를 알고 싶다면 같은 반끼리 묶은 다음 묶음마다 계산하면 돼요. 묶는 일이 `GROUP BY`, 묶음마다 하는 계산이 집계 함수예요.

`GROUP BY`를 쓰지 않고 집계 함수만 쓰면 표 전체를 한 묶음으로 계산해요. 예를 들어 `SELECT COUNT(*) FROM student`는 전체 학생 수 한 줄을 돌려줘요.

## 용어
- **집계 함수**: 여러 값을 받아 하나로 줄이는 함수예요. `COUNT`(개수), `SUM`(합), `AVG`(평균), `MAX`(최댓값), `MIN`(최솟값)이 있어요.
- **GROUP BY**: 어떤 컬럼 값이 같은 행끼리 묶으라는 지시예요.
- **NULL**: 값이 비어 있다는 표시예요. 집계 함수는 보통 이걸 빼고 계산해요.

게시글마다 댓글 수, 사용자마다 학습한 카드 수, 날짜별 가입자 수처럼 목록 화면에 숫자를 붙일 때 자주 보게 돼요.', '## 순서
1. `FROM`·`JOIN`으로 행을 만든다.
2. `WHERE`로 행을 거른다.
3. `GROUP BY` 값이 같은 행끼리 묶고, 묶음마다 집계 함수를 계산한다.
4. `HAVING`으로 묶음을 거른다.
5. `SELECT` 목록을 만들고 `ORDER BY`·`LIMIT`을 적용한다.

집계 결과는 3단계에서야 생기므로 `COUNT(c.id) > 0` 같은 조건은 `WHERE`가 아니라 `HAVING`에 쓴다. 반대로 묶기 전에 걸러도 되는 조건을 `HAVING`에 두면 필요 없는 행까지 묶게 된다.

## MyBatis에서 받기
- 결과는 `resultType`으로 지정한 DTO(예: `postId`, `commentCount`)에 담는다. 별칭을 DTO 필드 이름과 맞춘다.
- 반환 타입이 `long` 같은 기본형인 매퍼 메서드는 `NULL` 결과를 담지 못해 실패한다. 쿼리에서 `COALESCE`로 0을 주거나 `Long`으로 받는다.

## 주의
- `ONLY_FULL_GROUP_BY` 오류가 나면 그 컬럼을 `GROUP BY`에 넣거나 집계 함수로 감싼다. 기본 키로 묶었다면 같은 테이블의 다른 컬럼은 함께 고를 수 있다.
- 오류를 없애려고 SQL 모드에서 `ONLY_FULL_GROUP_BY`를 빼지 않는다. 묶음 안 어느 행의 값이 나올지 정해지지 않는다.
- 중복 제거만 하려고 쓴 `GROUP BY`라면 `DISTINCT`가 의도에 맞는지 확인한다.', '집계 쿼리의 설계 질문은 "목록의 숫자를 어디서 만드느냐"다. 행마다 `COUNT`를 따로 호출하면 N+1 쿼리가 되고, `GROUP BY` 한 번으로 모으면 쿼리는 하나지만 결과가 조인 모양에 민감해진다. 세 번째 선택지는 댓글 수를 부모 테이블 컬럼에 미리 저장하는 것이다. 읽기는 빨라지지만 쓰기마다 그 값을 고쳐야 하고, 인기 글 한 행에 갱신이 몰리면 잠금 대기가 생긴다.

조인 위험은 오류 없이 틀린 숫자를 낸다. 글에 댓글 테이블과 좋아요 테이블을 함께 조인하면 댓글 수 × 좋아요 수만큼 행이 생겨 `COUNT(*)`·`SUM`이 부풀려진다. 개수는 `COUNT(DISTINCT c.id)`로 바로잡을 수 있지만 합계는 그렇지 않으므로, 자식 테이블마다 서브쿼리로 먼저 집계한 뒤 조인하는 편이 안전하다.

`NULL` 처리도 경계에서 정할 일이다. "값 없음"과 0을 화면에서 구분해야 하는지 먼저 정하고, 구분이 필요 없으면 쿼리에서 `COALESCE`로 접는다.

`ONLY_FULL_GROUP_BY`는 결과가 실행마다 달라질 수 있는 쿼리를 막는 장치다. 아무 행의 값이어도 괜찮은 경우라면 모드를 끄기보다 `ANY_VALUE()`로 그 의도를 쿼리에 드러내는 편이 낫다.',
 'CREATE TABLE post (
  id    INT PRIMARY KEY,
  title VARCHAR(50) NOT NULL
);

CREATE TABLE comment (
  id      INT PRIMARY KEY,
  post_id INT NOT NULL,
  likes   INT NOT NULL
);

INSERT INTO post VALUES (1, ''공지''), (2, ''질문''), (3, ''잡담'');
INSERT INTO comment VALUES (10, 1, 3), (11, 1, 5), (12, 2, 1);

-- 잘못된 예: COUNT(*)는 댓글 없는 3번 글도 1로 센다
SELECT p.id, p.title, COUNT(*) AS comment_count
FROM post p
LEFT JOIN comment c ON c.post_id = p.id
GROUP BY p.id, p.title;

-- 올바른 예: 오른쪽 컬럼을 세면 3번 글은 0, 좋아요 합은 COALESCE로 0
SELECT p.id, p.title,
       COUNT(c.id) AS comment_count,
       COALESCE(SUM(c.likes), 0) AS total_likes,
       GROUP_CONCAT(c.id ORDER BY c.id SEPARATOR '','') AS comment_ids
FROM post p
LEFT JOIN comment c ON c.post_id = p.id
GROUP BY p.id, p.title
ORDER BY p.id;

-- GROUP BY 없이 쓰면 전체가 한 묶음
SELECT COUNT(*) AS total, MAX(likes) AS best FROM comment;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/aggregate-functions.html'),

-- data/seed/concepts/database/index.md
('인덱스와 복합 인덱스', 'database', 'JUNIOR',
 '인덱스는 컬럼 값을 정렬해 두고 조건에 맞는 행으로 바로 찾아가게 해 주는 구조다. 여러 컬럼을 묶은 복합 인덱스는 앞쪽 컬럼부터 조건이 있어야 쓰이므로, 자주 보내는 쿼리의 WHERE·ORDER BY 모양에 맞춰 컬럼 순서를 정한다.',
 '책 맨 뒤의 찾아보기처럼, 값을 미리 정렬해 둬서 원하는 줄을 빨리 찾게 해 주는 목록이에요. 여러 칸을 묶은 찾아보기는 첫 칸부터 순서대로 찾을 때만 도움이 돼요.', '`CREATE INDEX idx_orders_user_created ON orders (user_id, created_at)`는 `user_id` 조건, `user_id`와 `created_at` 범위 조건, `user_id`로 거른 뒤 `created_at`으로 정렬하는 쿼리에 쓰인다. `created_at`만 거르는 쿼리에는 도움이 안 된다.', '복합 인덱스는 정렬 순서 하나로 등호 조건·범위 조건·정렬을 함께 받아 내는 대신, 그 순서에 맞지 않는 쿼리는 돕지 못하고 쓰기마다 유지 비용을 낸다. 컬럼 순서는 서비스가 어떤 쿼리를 자주 보낼지에 대한 판단이다.',
 '## 핵심
- 웹 서비스에서 인덱스가 필요한 곳은 주로 목록·검색 쿼리다. `WHERE user_id = ? ORDER BY created_at DESC`처럼 같은 모양으로 자주 불리는 쿼리에 맞춰 만든다.
- 복합 인덱스 `(a, b, c)`는 `a`, `a·b`, `a·b·c`처럼 첫 컬럼부터 빠짐없이 이어진 조건에 쓰인다. 이것을 왼쪽 접두사 규칙이라고 한다.
- 앞 컬럼을 등호로 고정하면 다음 컬럼에 범위 조건을 주거나 그 컬럼으로 정렬할 때도 인덱스를 활용할 수 있다.
- 인덱스는 읽기를 빠르게 하는 대신, 행을 넣고 고치고 지울 때마다 함께 갱신해야 한다.

## 주의
- 첫 컬럼 조건 없이 뒤 컬럼만 거르면 그 복합 인덱스로 원하는 구간을 바로 찾아가지 못한다.
- 컬럼에 함수를 씌운 조건(`DATE(created_at) = ?`)이나 `%`로 시작하는 `LIKE`는 보통 인덱스로 범위를 좁히지 못한다.
- AI는 조건 컬럼마다 단일 인덱스를 따로 만드는 경우가 많다. 늘 함께 거르는 컬럼이라면 복합 인덱스 하나로 묶을 수 있는지 먼저 본다.',
 '전화번호부를 떠올려 보세요. 성으로 먼저 정렬하고, 성이 같으면 이름으로 정렬돼 있어요. "김" 씨를 찾거나 "김민수"를 찾기는 쉬워요. 하지만 이름이 "민수"인 사람을 성과 상관없이 찾으려면 처음부터 끝까지 넘겨 봐야 해요.

복합 인덱스가 바로 이 전화번호부예요. `(성, 이름)` 순서로 만든 인덱스는 성으로 찾거나 성과 이름으로 찾을 때 빨라요. 이름만으로 찾을 때는 도움이 안 돼요. 그래서 인덱스를 만들 때 어떤 컬럼을 앞에 둘지가 중요해요.

## 용어
- **인덱스**: 컬럼 값을 정렬해 두고 그 값이 있는 행을 바로 찾아가게 해 주는 구조예요.
- **복합 인덱스**: 컬럼 여러 개를 순서대로 묶어 만든 인덱스예요.
- **왼쪽 접두사**: 인덱스 컬럼을 첫 번째부터 빠짐없이 이어서 쓴 부분이에요. `(A, B, C)`라면 `A`, `A B`, `A B C`예요.

목록 화면이 느려졌을 때, 또는 AI가 마이그레이션 파일에 `CREATE INDEX`를 넣었을 때 이 개념을 보게 돼요.', '## 만나는 상황
MyBatis 매퍼의 목록 쿼리가 대표적이다. "내 주문 목록"이라면 `WHERE user_id = #{userId} AND status = #{status} ORDER BY created_at DESC LIMIT 20` 같은 모양이 된다. 화면이 느리다는 말에 AI가 Flyway 마이그레이션 파일에 `CREATE INDEX`를 넣어 줄 때, 그 인덱스가 정말 이 쿼리에 맞는지 판단해야 한다.

## 컬럼 순서를 고르는 기준
1. 늘 등호(`=`)로 들어오는 컬럼을 앞에 둔다. 위 쿼리라면 `user_id`, `status`다.
2. 범위 조건(`>=`, `BETWEEN`)이나 `ORDER BY`에 쓰는 컬럼을 그 뒤에 둔다. `(user_id, status, created_at)`이면 거르기와 정렬을 인덱스 하나로 처리할 수 있다.
3. 만든 뒤 같은 쿼리에 `EXPLAIN`을 붙여 `key`에 그 인덱스가 나오는지 본다.

이 순서인 이유는 인덱스가 첫 컬럼 값으로 먼저 정렬되고, 그 값이 같은 행끼리 다음 컬럼으로 정렬되기 때문이다. 앞 컬럼이 하나의 값으로 정해져야 뒤 컬럼 값이 한 구간에 모여 있다.

## 주의
- `<if>`로 조건이 붙었다 빠졌다 하는 동적 SQL은 실제로 만들어지는 WHERE 모양이 여러 가지다. 첫 컬럼 조건이 빠지는 경우에는 이 인덱스가 돕지 못한다.
- 서로 다른 컬럼을 `OR`로 묶은 조건(`user_id = ? OR status = ?`)도 이 복합 인덱스를 그대로 쓰지 못한다.
- `(user_id, created_at)`가 이미 있는데 `(user_id)` 단일 인덱스를 또 만들면 쓰기 비용만 늘어난다.', '복합 인덱스는 "자주 오는 쿼리 몇 개를 위해 정렬 순서 하나를 산다"는 결정이다. 얻는 것은 거르기와 정렬을 인덱스 안에서 끝내는 속도이고, 내는 것은 쓰기마다 드는 갱신 비용과 저장 공간, 그리고 그 순서에 맞지 않는 쿼리는 돕지 못한다는 제약이다.

## 다른 선택지와 고르는 기준
- 컬럼마다 단일 인덱스: 조건 조합이 자주 바뀌는 검색 화면에서는 유연하다. 다만 늘 함께 거르는 조건이라면 복합 인덱스 쪽이 읽는 행이 적다.
- 커버링 인덱스: `SELECT`하는 컬럼까지 인덱스에 넣으면 테이블을 다시 읽지 않는다(`EXPLAIN`의 `Extra`에 `Using index`). 인덱스가 넓어져 쓰기 비용이 커지므로 호출이 아주 잦은 쿼리에만 고려한다.
- 인덱스를 늘리기 전에 쿼리를 바꾸는 길도 있다. 함수를 씌운 조건을 범위 조건으로 풀어 쓰는 식이다.

## 실제로 생길 위험
- 쿼리는 바뀌었는데 인덱스는 예전 마이그레이션 그대로인 경우다. 결과는 맞으니 테스트는 통과하고, 데이터가 쌓인 뒤 느려져서야 알게 된다.
- 행이 몇 개 없는 개발 DB에서는 인덱스 유무의 차이가 드러나지 않고, 옵티마이저가 인덱스를 고르지 않기도 한다. 실행 계획은 데이터 양을 갖춘 환경에서 확인한다.
- 쓰이지 않는 인덱스가 쌓이면 읽기 이득 없이 쓰기만 느려진다.',
 'CREATE TABLE member (
  id         INT NOT NULL,
  last_name  CHAR(30) NOT NULL,
  first_name CHAR(30) NOT NULL,
  joined_on  DATE NOT NULL,
  PRIMARY KEY (id),
  INDEX idx_name (last_name, first_name)
);

INSERT INTO member VALUES
  (1, ''Kim'', ''Minsu'', ''2026-11-01''),
  (2, ''Kim'', ''Jiwoo'', ''2026-11-05''),
  (3, ''Lee'', ''Minsu'', ''2026-11-10''),
  (4, ''Park'', ''Hana'', ''2026-11-20'');

-- 왼쪽 접두사: idx_name을 쓸 수 있다
SELECT id, joined_on FROM member WHERE last_name = ''Kim'';
SELECT id, joined_on FROM member WHERE last_name = ''Kim'' AND first_name = ''Minsu'';
SELECT id, joined_on FROM member WHERE last_name = ''Kim'' AND first_name >= ''J'' AND first_name < ''K'';

-- 왼쪽 컬럼을 건너뜀: idx_name을 검색에 쓰지 못한다
SELECT id, joined_on FROM member WHERE first_name = ''Minsu'';

-- OR로 두 컬럼을 묶음: 역시 idx_name 검색에 쓰이지 않는다
SELECT id, joined_on FROM member WHERE last_name = ''Kim'' OR first_name = ''Minsu'';

-- possible_keys·key 컬럼에 idx_name이 나오는지 비교한다
EXPLAIN SELECT id, joined_on FROM member WHERE last_name = ''Kim'' AND first_name = ''Minsu'';
EXPLAIN SELECT id, joined_on FROM member WHERE first_name = ''Minsu'';',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/multiple-column-indexes.html'),

-- data/seed/concepts/database/isolation-level.md
('트랜잭션 격리 수준 (InnoDB)', 'database', 'SENIOR',
 '격리 수준은 동시에 도는 트랜잭션들이 서로의 변경을 얼마나 보게 할지 정하는 설정이다. InnoDB는 네 가지를 제공하고 기본값은 REPEATABLE READ이며, 성능과 일관성 사이에서 고른다.',
 '여러 사람이 같은 장부를 동시에 고칠 때, 남이 고치는 중인 내용을 언제부터 볼 수 있게 할지 정하는 규칙이에요. 엄격할수록 헷갈림은 줄지만 서로 기다리는 일이 늘어요.', '스프링에서는 `@Transactional(isolation = Isolation.READ_COMMITTED)`처럼 메서드마다 격리 수준을 정하고, 적지 않으면 MySQL 기본값 `REPEATABLE READ`를 따른다. 현재 값은 `SELECT @@transaction_isolation`으로 확인한다.', '격리 수준은 "한 트랜잭션 안에서 결과가 흔들리지 않음"과 "잠금·대기 비용"을 맞바꾸는 손잡이다. 기본 `REPEATABLE READ`는 일관된 스냅샷을 얻는 대신 잠금 범위가 넓고, `READ COMMITTED`는 잠금을 줄이는 대신 조회마다 결과가 달라질 수 있다.',
 '## 핵심
- 격리 수준은 한 트랜잭션이 다른 트랜잭션의 변경을 언제부터, 커밋 전 값까지 볼지를 정한다. 단계는 `READ UNCOMMITTED`, `READ COMMITTED`, `REPEATABLE READ`, `SERIALIZABLE` 네 가지이고 InnoDB 기본값은 `REPEATABLE READ`다.
- 스프링 `@Transactional`은 격리 수준을 적지 않으면(`Isolation.DEFAULT`) DB 설정을 그대로 따른다. 메서드마다 바꾸려면 `@Transactional(isolation = Isolation.READ_COMMITTED)`처럼 적는다.
- `REPEATABLE READ`에서는 한 트랜잭션 안에서 같은 조회를 반복해도 처음 읽은 기준(스냅샷)으로 같은 결과가 나온다.
- `READ COMMITTED`에서는 조회할 때마다 그 순간까지 커밋된 값을 본다.

## 주의
- 격리 수준을 올려도 "읽은 값으로 계산해 다시 쓰는" 코드의 경쟁은 사라지지 않는다. 그런 흐름은 `SELECT ... FOR UPDATE`로 읽거나 `UPDATE ... SET balance = balance - 100`처럼 한 문장으로 쓴다.
- AI가 동시성 버그를 `SERIALIZABLE`로 덮으려 하면 일반 조회까지 잠금을 잡아 대기와 교착 상태가 늘 수 있다.
- `READ UNCOMMITTED`는 커밋 전 값을 읽을 수 있어 웹 서비스 데이터에는 거의 쓰지 않는다.',
 '반 친구들이 함께 쓰는 공용 장부를 떠올려 보세요. 내가 장부를 읽는 사이에 다른 친구가 숫자를 고치고 있다면, 나는 고친 숫자를 봐야 할까요, 고치기 전 숫자를 봐야 할까요? 이걸 정하는 규칙이 격리 수준이에요.

MySQL의 InnoDB는 이 규칙을 네 단계로 준비해 두었어요. 가장 느슨한 단계는 남이 아직 확정하지 않은 내용까지 보여 주고, 가장 엄격한 단계는 읽는 것조차 줄을 서게 해요. 기본값은 그 중간쯤인 `REPEATABLE READ`예요.

## 용어
- **트랜잭션**: 여러 작업을 "모두 성공하거나 모두 취소"되는 한 덩어리로 묶은 것이에요.
- **커밋**: 트랜잭션의 변경을 확정하는 것이에요.
- **스냅샷**: 어느 순간의 데이터를 찍어 둔 사진이에요. 그 사진을 기준으로 읽어요.
- **더티 리드**: 아직 커밋되지 않은 변경을 읽어 버리는 일이에요.

대부분은 기본값 그대로 쓰지만, 동시에 같은 데이터를 고치는 기능(재고, 포인트)을 만들거나 AI가 격리 수준을 바꾸는 코드를 넣었을 때 이 개념을 보게 돼요.', '## 어디서 만나나
- 스프링 서비스에서는 `@Transactional` 메서드 하나가 트랜잭션 하나다. 격리 수준을 적지 않았다면 MySQL 기본값 `REPEATABLE READ`로 돈다.
- AI 코드에 `isolation = Isolation.READ_COMMITTED`나 `SERIALIZABLE`이 붙어 있으면, 왜 기본값에서 바꿨는지부터 확인한다.

## 순서
포인트 서비스가 한 트랜잭션 안에서 잔액을 두 번 조회한 뒤 차감한다고 하자.
1. 첫 `SELECT`가 실행된다. `REPEATABLE READ`면 이때 읽기 기준(스냅샷)이 정해진다.
2. 다른 요청이 같은 행을 고치고 커밋한다.
3. 같은 `SELECT`를 다시 실행한다. `REPEATABLE READ`면 1과 같은 값, `READ COMMITTED`면 2에서 바뀐 값이 나온다.
4. `UPDATE`는 스냅샷이 아니라 지금 커밋된 최신 행을 잠그고 고친다.

스냅샷이 언제 정해지고 쓰기는 무엇을 기준으로 하는지 알아야 3·4단계 결과를 예측할 수 있다.

## 주의
- 3단계에서 읽은 잔액으로 자바 코드에서 새 값을 계산해 4단계에 넣으면, 2단계의 변경을 덮어쓸 수 있다. 읽고 고치는 흐름은 `FOR UPDATE`로 읽거나 `SET balance = balance - #{amount}`처럼 DB에서 계산한다.
- MyBatis는 같은 트랜잭션 안에서 같은 조회를 같은 인자로 반복하면 1차 캐시 결과를 돌려줄 수 있다. 3단계 차이를 코드로 재현할 때는 이 점도 감안한다.
- `@Transactional`이 없으면 문장마다 자동 커밋되어, 격리 수준이 지키려는 "한 트랜잭션 안의 읽기"가 애초에 없다.', '격리 수준은 동시성 문제를 "DB 전체 규칙"으로 풀지 "문장 하나"로 풀지 고르는 문제다. 기본 `REPEATABLE READ`는 트랜잭션 안의 읽기를 고정하고 범위 조건의 쓰기에서 갭까지 잠가 새 행 끼워 넣기를 막는다. 얻는 것은 예측 가능한 읽기이고, 내주는 것은 넓은 잠금 범위라 쓰기가 몰릴 때 대기와 교착 상태가 늘 수 있다는 점이다.

`READ COMMITTED`는 반대쪽에 선다. 갭 잠금을 대부분 쓰지 않아 경합이 줄지만, 같은 조회가 트랜잭션 안에서 달라지고 범위 조회에 없던 행이 나타날 수 있다. `SERIALIZABLE`은 일반 조회까지 공유 잠금 읽기로 바꿔 가장 엄격하지만, 조회가 많은 웹 요청에는 대기 비용이 커서 보통 기본 선택지가 되지 않는다.

고르는 기준은 범위다. 요청 대부분이 짧은 트랜잭션인 웹 서비스라면 기본값을 두고, 문제가 되는 지점만 잠금 읽기, `WHERE stock > 0` 같은 조건부 `UPDATE`와 영향 행 수 확인, 고유 제약으로 푼다. 서비스 전체 수준을 바꾸는 것은 그래도 안 될 때다.

실제 위험은 수준을 바꿨다고 안심하는 것이다. 일반 `SELECT`로 읽은 값은 어떤 수준에서든 쓰는 순간 낡았을 수 있다. AI가 격리 수준 변경으로 동시성 버그를 고쳤다고 하면, 읽고 쓰는 구간이 실제로 잠금이나 한 문장으로 보호되는지 먼저 본다.',
 'CREATE TABLE account (
  id      INT PRIMARY KEY,
  owner   VARCHAR(20) NOT NULL,
  balance INT NOT NULL
);

INSERT INTO account VALUES (1, ''kim'', 1000), (2, ''lee'', 500);

-- 현재 세션의 격리 수준 (기본 REPEATABLE READ)
SELECT @@transaction_isolation;

-- REPEATABLE READ: 첫 SELECT의 스냅샷을 트랜잭션 끝까지 읽는다
START TRANSACTION;
SELECT balance FROM account WHERE id = 1;
-- (다른 세션이 여기서 balance를 바꾸고 커밋해도 아래 SELECT는 같은 값을 본다)
SELECT balance FROM account WHERE id = 1;
-- UPDATE는 스냅샷이 아니라 최신 행을 잠그고 고친다
UPDATE account SET balance = balance - 100 WHERE id = 1;
COMMIT;

-- 이 세션만 READ COMMITTED로 바꾼다: SELECT마다 새 스냅샷
SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED;
SELECT @@transaction_isolation;

START TRANSACTION;
SELECT id, balance FROM account ORDER BY id;
-- (다른 세션의 커밋이 다음 SELECT에는 보인다)
SELECT id, balance FROM account ORDER BY id;
COMMIT;

-- 원래 기본값으로 되돌린다
SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-isolation-levels.html'),

-- data/seed/concepts/database/join.md
('JOIN (INNER·LEFT)', 'database', 'BEGINNER',
 'JOIN은 여러 테이블의 행을 조건으로 이어 붙여 한 결과로 만든다. INNER JOIN은 양쪽에 짝이 있는 행만, LEFT JOIN은 왼쪽 행을 모두 남기고 짝이 없으면 오른쪽을 NULL로 채운다.',
 '두 표를 공통 번호로 나란히 붙여 보는 방법이에요. 짝이 있는 줄만 보려면 INNER, 왼쪽 표는 빠짐없이 보고 짝이 없으면 빈칸으로 두려면 LEFT를 써요.', '`INNER JOIN ... ON`은 조건이 맞는 행 쌍만 돌려주고, `LEFT JOIN ... ON`은 왼쪽 행을 모두 돌려주며 짝이 없을 때 오른쪽 컬럼을 `NULL`로 채운다. 이어 붙이는 조건은 `ON`, 결과를 거르는 조건은 `WHERE`에 둔다.', '`LEFT JOIN`은 "왼쪽 행은 빠지지 않는다"는 보장을 주는 대신 `NULL`이 섞인 행을 다뤄야 하는 부담을 준다. 조건을 `ON`과 `WHERE` 중 어디에 두느냐가 그 보장을 지킬지 깨뜨릴지를 정한다.',
 '## 핵심
- 화면 하나에 여러 테이블의 정보가 필요할 때 쓴다. 게시글 목록에 작성자 이름을 붙이거나, 글마다 댓글을 붙이는 경우다.
- `JOIN`(`INNER JOIN`)은 `ON` 조건에 맞는 짝이 있는 행만 남긴다.
- `LEFT JOIN`은 왼쪽 테이블 행을 모두 남기고, 짝이 없으면 오른쪽 컬럼을 `NULL`로 채운다.
- 짝을 짓는 조건은 `ON`, 결과에서 걸러 낼 조건은 `WHERE`에 둔다.

## 주의
- `LEFT JOIN` 뒤 `WHERE`에 오른쪽 테이블 컬럼 조건을 두면 `NULL`로 채운 행이 빠져 INNER JOIN과 같은 결과가 된다.
- 1:N 관계(글 하나에 댓글 여러 개)를 조인하면 왼쪽 행이 짝의 수만큼 반복된다. 개수를 세거나 `LIMIT`으로 자를 때 기준이 조인된 행 수가 된다.
- AI가 반복된 행을 `DISTINCT`로 가리는 경우가 있다. 조인 조건이 틀린 것은 아닌지 먼저 본다.',
 '학생 명단과 동아리 가입 명단을 떠올려 보세요. 두 명단에 같은 학번이 있으면 한 줄로 붙여 볼 수 있어요. 이게 JOIN이에요.

INNER JOIN은 양쪽 명단에 모두 있는 학생만 보여 줘요. 동아리에 가입하지 않은 학생은 결과에서 빠져요. LEFT JOIN은 왼쪽(학생 명단)을 빠짐없이 보여 주고, 동아리 정보가 없는 학생은 그 칸을 비워 둬요. DB에서는 이 빈칸이 `NULL`이에요.

## 용어
- **ON**: 두 표를 어떤 기준으로 붙일지 적는 곳이에요. 예: `ON s.id = m.student_id`.
- **NULL**: "값이 없음"을 뜻하는 특별한 표시예요.
- **왼쪽·오른쪽 테이블**: `FROM` 바로 뒤가 왼쪽, `JOIN` 뒤가 오른쪽이에요.

게시글 목록에 작성자 이름을 같이 보여 주거나, 댓글이 하나도 없는 글까지 목록에 띄울 때 JOIN을 쓰게 돼요. "빠지면 안 되는 쪽"을 왼쪽에 두고 LEFT JOIN을 고르면 돼요.', '## 만나는 상황
MyBatis 매퍼에서 게시글 상세를 작성자·댓글과 함께 가져올 때 자주 본다. AI는 보통 `post`와 `comment`를 조인한 SQL을 쓰고, `<resultMap>`의 `<collection>`으로 댓글 행들을 글 하나의 목록으로 묶는다.

## 고르는 기준
- 결과에서 빠지면 안 되는 쪽을 `FROM` 뒤(왼쪽)에 둔다.
- 오른쪽 짝이 반드시 있으면(글마다 작성자가 있다) `JOIN`, 없을 수 있으면(댓글 없는 글) `LEFT JOIN`을 고른다.
- 오른쪽 행 중 일부만 붙이려면(승인된 댓글만) 그 조건을 `ON`에 둔다. 왼쪽 행 자체를 거르는 조건(특정 작성자의 글만)은 `WHERE`에 둔다.

## 순서
1. `ON` 조건으로 짝을 짓는다. `LEFT JOIN`이면 짝 없는 왼쪽 행에 `NULL`로 채운 오른쪽을 붙인다.
2. 그 결과에 `WHERE`를 적용한다.

그래서 `WHERE c.approved = 1`처럼 오른쪽 컬럼 조건을 `WHERE`에 두면 1단계에서 붙인 `NULL` 행이 2단계에서 사라지고, 댓글 없는 글이 목록에서 빠진다.

## 주의
- 두 테이블 모두 `id` 같은 이름의 컬럼이 있으면 `c.id AS comment_id`처럼 별칭을 붙여야 resultMap이 값을 엉뚱한 속성에 넣지 않는다.
- 글 목록에 댓글을 조인한 채 `LIMIT 10`을 걸면 글 10개가 아니라 조인된 행 10개로 잘린다.', '조인은 "한 번의 쿼리로 여러 테이블을 가져온다"는 선택이다. 왕복이 한 번으로 줄고 짝짓기를 DB가 처리하지만, 1:N 관계에서는 왼쪽 행이 반복된 넓은 결과를 받아 애플리케이션에서 다시 묶어야 한다.

## 다른 선택지와 고르는 기준
- 쿼리 나누기: 글 목록을 먼저 페이지로 자른 뒤, 그 글들의 댓글을 `IN (...)`으로 한 번 더 가져온다(MyBatis `<foreach>`). 페이지 기준이 정확하고 행이 반복되지 않는다.
- MyBatis 중첩 select(`<collection select="...">`)는 쓰기 쉽지만 글마다 쿼리가 하나씩 더 나가는 N+1 문제가 생긴다. 목록 화면에서는 피한다.
- 짝이 있는지 없는지만 알면 될 때는 조인 대신 `EXISTS`·`NOT EXISTS` 서브쿼리를 쓰면 행이 불어나지 않는다.

## 실제로 생길 위험
- `LEFT JOIN`을 써 놓고 `WHERE`에 오른쪽 조건을 두어 조용히 INNER JOIN이 되는 경우다. 테스트 데이터에 "짝 없는 행"이 없으면 놓친다.
- 1:N 조인 위에서 `COUNT(*)`나 `SUM()`을 하면 반복된 행까지 세어 숫자가 부풀려진다.
- `LEFT JOIN` 결과의 `NULL`은 자바 객체의 필드에 그대로 들어올 수 있으므로, 서비스·화면 코드가 그 경우를 처리하는지 확인한다.',
 'CREATE TABLE post (
  id    INT PRIMARY KEY,
  title VARCHAR(50) NOT NULL
);

CREATE TABLE comment (
  id       INT PRIMARY KEY,
  post_id  INT NOT NULL,
  approved TINYINT NOT NULL,
  body     VARCHAR(100) NOT NULL
);

INSERT INTO post VALUES (1, ''공지''), (2, ''질문''), (3, ''잡담'');
INSERT INTO comment VALUES (10, 1, 1, ''확인''), (11, 1, 0, ''스팸''), (12, 2, 0, ''대기 중'');

-- INNER: 댓글이 있는 글만 (3번 글은 빠짐)
SELECT p.title, c.body
FROM post p
JOIN comment c ON c.post_id = p.id;

-- LEFT + ON에 조건: 모든 글이 남고, 승인 댓글이 없으면 body가 NULL
SELECT p.title, c.body
FROM post p
LEFT JOIN comment c ON c.post_id = p.id AND c.approved = 1;

-- LEFT + WHERE에 조건: NULL 행이 걸러져 1번 글만 남는다 (사실상 INNER)
SELECT p.title, c.body
FROM post p
LEFT JOIN comment c ON c.post_id = p.id
WHERE c.approved = 1;

-- 댓글이 하나도 없는 글 찾기
SELECT p.title
FROM post p
LEFT JOIN comment c ON c.post_id = p.id
WHERE c.id IS NULL;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/join.html'),

-- data/seed/concepts/database/locking-read.md
('잠금 읽기 (SELECT … FOR UPDATE)', 'database', 'SENIOR',
 '잠금 읽기는 SELECT로 읽은 행에 잠금을 걸어, 트랜잭션이 끝날 때까지 다른 트랜잭션이 그 행을 바꾸지 못하게 한다. 읽은 값을 근거로 곧이어 쓰는 작업을 안전하게 만든다.',
 '도서관에서 책을 빌리기 전에 "내가 보고 있어요" 하고 예약 표시를 해 두는 것처럼, 읽은 줄에 표시를 걸어 내가 끝낼 때까지 남이 못 고치게 하는 읽기예요.', '`@Transactional` 메서드 안에서 MyBatis 매퍼로 `SELECT ... FOR UPDATE`를 실행하면 읽은 행에 배타 잠금이 걸리고, 메서드가 끝나 커밋·롤백될 때 풀린다. 공유 잠금은 `FOR SHARE`, 기다리지 않으려면 `NOWAIT`·`SKIP LOCKED`를 붙인다.', '잠금 읽기는 "확인한 값이 쓸 때까지 그대로다"라는 보장을 얻는 대신, 같은 행을 노리는 요청을 한 줄로 세우고 교착 상태 가능성을 떠안는 비관적 방식이다. 조건부 `UPDATE`나 버전 컬럼 같은 낙관적 방법과 견줘 고른다.',
 '## 핵심
- `SELECT ... FOR UPDATE`는 읽은 행에 배타 잠금을 건다. 트랜잭션이 끝날 때까지 다른 트랜잭션은 그 행을 고치거나 잠금 읽기로 가져가지 못하고 기다린다.
- `SELECT ... FOR SHARE`는 공유 잠금이다. 다른 트랜잭션도 같은 행을 공유 잠금으로 읽을 수 있지만 고칠 수는 없다.
- 잠금은 `COMMIT`·`ROLLBACK` 때 풀린다. 스프링에서는 `@Transactional` 메서드가 끝날 때다.
- 이미 잠긴 행을 만나면 기본은 기다린다. `NOWAIT`를 붙이면 바로 오류가 나고, `SKIP LOCKED`를 붙이면 잠긴 행을 뺀 결과가 온다.

## 주의
- `@Transactional` 없이 MyBatis 매퍼의 `FOR UPDATE` 쿼리를 부르면 문장마다 자동 커밋되어 잠금이 곧바로 풀린다. 읽기와 쓰기를 한 트랜잭션에 묶는다.
- 일반 `SELECT`는 잠금을 기다리지 않는다. 잠금 읽기는 같은 행을 잠그거나 고치려는 쪽만 막는다.
- `WHERE` 조건이 인덱스를 타지 못하면 훑은 행이 모두 잠겨 생각보다 넓은 범위가 막힐 수 있다.',
 '도서관 열람실의 인기 책 한 권을 떠올려 보세요. 내가 그 책을 펴 놓고 메모를 하는 동안 다른 사람이 가져가 버리면 곤란하겠죠. 그래서 책 위에 "사용 중" 표시를 올려 두는 거예요. 내가 다 쓰고 표시를 치우면 다른 사람이 쓸 수 있어요.

잠금 읽기가 바로 이 "사용 중" 표시예요. 보통의 읽기는 표시 없이 그냥 보기만 해서, 그 사이에 다른 사람이 내용을 바꿀 수 있어요. 잠금 읽기는 읽는 순간 표시를 걸어 두고, 내 작업 묶음(트랜잭션)이 끝날 때 표시를 치워요.

## 용어
- **잠금(lock)**: 다른 사람이 같은 데이터를 동시에 고치지 못하게 거는 표시예요.
- **트랜잭션**: 여러 작업을 한 덩어리로 묶어 함께 확정하거나 함께 취소하는 단위예요.
- **커밋·롤백**: 트랜잭션을 확정하는 것과 취소하는 것이에요. 이때 잠금이 풀려요.
- **교착 상태(deadlock)**: 두 사람이 서로 상대의 표시가 치워지기를 기다리며 둘 다 멈춘 상태예요.

남은 좌석 예약, 쿠폰 수량 차감, 주문 번호 매기기처럼 "읽고 나서 바로 고치는" 기능을 만들 때 이 개념을 보게 돼요.', '## 어디서 만나나
쿠폰 발급, 재고 차감, 좌석 예약처럼 "남은 수량을 읽고 → 확인하고 → 줄이는" 서비스 메서드다. AI가 쓴 매퍼 XML의 `<select>` 끝에 `FOR UPDATE`가 붙어 있으면 이 흐름이다.

## 순서
1. 서비스 메서드에 `@Transactional`을 붙인다. 메서드 전체가 한 트랜잭션이 된다.
2. 매퍼로 `SELECT remaining FROM coupon WHERE id = #{id} FOR UPDATE`를 실행한다. 다른 요청이 먼저 잠갔다면 여기서 기다린다.
3. 자바 코드에서 `remaining > 0`인지 확인한다.
4. 수량을 줄이는 `UPDATE`와 발급 기록 `INSERT`를 실행한다.
5. 메서드가 끝나 커밋되면 잠금이 풀리고, 기다리던 요청이 줄어든 값을 읽는다.

확인(3단계)보다 잠금(2단계)이 먼저여야 확인과 쓰기 사이에 값이 바뀌지 않는다. 일반 `SELECT`로 읽으면 두 요청이 똑같이 "남은 수량 1"을 보고 둘 다 발급할 수 있다.

## 주의
- 같은 클래스 안에서 `this.issue()`처럼 자기 메서드를 부르면 스프링 프록시를 거치지 않아 `@Transactional`이 적용되지 않는다. 그러면 잠금이 문장 하나 뒤에 바로 풀린다.
- 잠근 뒤 외부 API 호출처럼 오래 걸리는 일을 하면, 그동안 같은 행을 노리는 요청이 모두 기다린다. 잠금 구간에는 DB 작업만 둔다.
- 여러 행을 잠글 때는 요청마다 같은 순서(`ORDER BY id`)로 잠가야 서로 엇갈려 기다리는 교착 상태를 줄인다.', '잠금 읽기는 충돌을 미리 막는 비관적 제어다. 같은 행을 노리는 요청이 그 행 하나에서 차례로 처리되므로 정확성은 쉽게 얻지만, 인기 상품처럼 한 행에 요청이 몰리면 처리량이 그 행의 잠금 시간에 묶이고 대기 시간 초과(`innodb_lock_wait_timeout`)나 교착 상태 오류를 서비스가 다뤄야 한다.

같은 문제의 다른 선택지가 있다. 읽은 값으로 하는 일이 "0보다 크면 1 빼기" 정도라면 `UPDATE coupon SET remaining = remaining - 1 WHERE id = ? AND remaining > 0` 한 문장 뒤 영향 행 수를 보는 편이 잠금 구간이 짧다. 충돌이 드물다면 `version` 컬럼을 두고 `WHERE version = ?`로 갱신한 뒤 0행이면 재시도하는 낙관적 방식도 있다. 계산이 복잡하거나 여러 행을 함께 확인해야 할 때 잠금 읽기가 맞다.

`FOR SHARE`는 "읽은 행이 사라지지만 않으면 되는" 확인용이다. 읽은 값을 곧 고칠 거라면 처음부터 `FOR UPDATE`를 쓴다. 두 요청이 공유 잠금을 쥔 채 서로 배타 잠금으로 올리려 하면 교착 상태가 된다.

대기 정책도 설계다. `NOWAIT`는 혼잡할 때 기다리지 않고 실패시켜 사용자에게 재시도를 안내할 때 쓴다. `SKIP LOCKED`는 여러 작업자가 일감 테이블에서 서로 다른 행을 나눠 가질 때 쓰고, 결과가 전체 상태가 아니므로 재고 확인처럼 정확한 값이 필요한 조회에는 쓰지 않는다.',
 'CREATE TABLE coupon (
  id        INT PRIMARY KEY,
  name      VARCHAR(30) NOT NULL,
  remaining INT NOT NULL
);

CREATE TABLE coupon_issue (
  id        INT AUTO_INCREMENT PRIMARY KEY,
  coupon_id INT NOT NULL,
  user_id   INT NOT NULL
);

CREATE TABLE job_queue (
  id     INT PRIMARY KEY,
  status VARCHAR(10) NOT NULL
);

INSERT INTO coupon VALUES (1, ''신규 가입 쿠폰'', 2);
INSERT INTO job_queue VALUES (1, ''READY''), (2, ''READY''), (3, ''READY'');

-- 남은 수량을 읽고 바로 차감: 읽는 순간 행을 잠근다
START TRANSACTION;
SELECT remaining FROM coupon WHERE id = 1 FOR UPDATE;
-- remaining > 0 인지 애플리케이션이 확인한 뒤
UPDATE coupon SET remaining = remaining - 1 WHERE id = 1;
INSERT INTO coupon_issue (coupon_id, user_id) VALUES (1, 42);
COMMIT;  -- 여기서 잠금이 풀린다

-- 큐에서 일감 하나 가져가기: 다른 작업자가 잠근 행은 건너뛴다
START TRANSACTION;
-- 고른 id를 받아 그 행만 바꾼다 (앱에서는 매퍼가 돌려준 id를 다음 UPDATE에 넘긴다)
SELECT id INTO @job_id FROM job_queue WHERE status = ''READY'' ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED;
UPDATE job_queue SET status = ''RUNNING'' WHERE id = @job_id;
COMMIT;

-- 기다리지 않고 바로 실패하고 싶을 때 (다른 세션이 잠갔으면 오류)
START TRANSACTION;
SELECT remaining FROM coupon WHERE id = 1 FOR UPDATE NOWAIT;
COMMIT;

SELECT c.remaining, COUNT(i.id) AS issued
FROM coupon c LEFT JOIN coupon_issue i ON i.coupon_id = c.id
GROUP BY c.id, c.remaining;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/innodb-locking-reads.html'),

-- data/seed/concepts/database/primary-foreign-key.md
('기본 키와 외래 키', 'database', 'BEGINNER',
 '기본 키(PRIMARY KEY)는 행 하나를 가리키는 식별자이고, 외래 키(FOREIGN KEY)는 다른 테이블의 키를 가리켜 없는 부모를 참조하는 행이 생기지 않게 막는 제약이다.',
 '기본 키는 행마다 붙는 이름표이고, 외래 키는 "이 댓글은 몇 번 게시글 것"처럼 다른 표의 이름표를 적어 두는 칸이에요. 없는 게시글 번호는 적을 수 없게 막아 줘요.', '`PRIMARY KEY`로 부모 행을 식별하고, 자식 테이블에서 `FOREIGN KEY ... REFERENCES`로 그 키를 참조한다. 부모 삭제·변경 시 동작은 `ON DELETE`·`ON UPDATE`의 참조 동작으로 정한다.', '외래 키는 참조 무결성을 DB가 보장하게 하는 대신, 쓰기마다 부모 확인과 인덱스 유지 비용을 치르고 관련 테이블 사이에 잠금이 번지는 것을 받아들이는 선택이다.',
 '## 핵심
- 기본 키는 보통 `id BIGINT AUTO_INCREMENT PRIMARY KEY`로 두고, 자식 테이블은 `CONSTRAINT 이름 FOREIGN KEY (post_id) REFERENCES post (id)`로 부모를 가리킨다.
- 외래 키가 있으면 없는 부모를 가리키는 자식 행의 `INSERT`·`UPDATE`를 DB가 거부한다.
- 부모 행을 지울 때 자식을 어떻게 할지는 `ON DELETE`로 정한다. 적지 않으면 자식이 남은 부모의 삭제가 거부된다.
- MyBatis에서 부모를 넣고 바로 자식을 넣으려면 `useGeneratedKeys`로 새 기본 키 값을 받아 온다.

## 주의
- 외래 키 컬럼과 참조하는 기본 키의 타입을 맞춘다. 한쪽은 `BIGINT`, 다른 쪽은 `INT`처럼 다르면 제약이 만들어지지 않는다.
- 외래 키 위반은 Spring에서 `DataIntegrityViolationException`으로 올라온다. 그대로 500 응답으로 내보내지 말고 의미 있는 오류로 바꾼다.
- `ON DELETE CASCADE`는 한 번의 삭제로 자식 행을 모두 지운다. 남아야 하는 기록에는 쓰지 않는다.',
 '게시판을 떠올려 보세요. 게시글 표의 각 행에는 1번, 2번 같은 번호가 붙어 있고, 댓글 표의 각 행에는 "몇 번 게시글의 댓글인지"가 적혀 있어요.

게시글 번호가 기본 키이고, 댓글 표에 적힌 게시글 번호가 외래 키예요. 외래 키를 걸어 두면 존재하지 않는 999번 게시글에 댓글을 달려고 할 때 DB가 거부해요. 또 댓글이 달린 게시글을 지울 때 함께 지울지, 지우지 못하게 막을지도 정할 수 있어요.

## 용어
- **기본 키(PRIMARY KEY)**: 표에서 행 하나를 콕 집어 가리키는 값이에요. 보통 `id` 컬럼이에요.
- **외래 키(FOREIGN KEY)**: 다른 표의 키를 가리키는 컬럼이에요.
- **부모·자식 테이블**: 가리킴을 받는 쪽(게시글)이 부모, 가리키는 쪽(댓글)이 자식이에요.
- **참조 동작**: 부모 행이 지워지거나 바뀔 때 자식 행을 어떻게 할지 정한 규칙이에요.

테이블을 처음 설계할 때, 그리고 자식 행을 넣다가 외래 키 오류를 만났을 때 이 개념을 보게 돼요.', '## 순서
1. Flyway 마이그레이션에서 부모 테이블을 먼저 만들고, 자식 테이블을 만들면서 외래 키를 선언한다. 가리킬 부모 테이블이 아직 없으면 자식 테이블을 만들 수 없다.
2. 서비스에서는 부모를 먼저 `INSERT`한다. `<insert useGeneratedKeys="true" keyProperty="id">`로 두면 실행 뒤 `post.getId()`에 새 키가 채워지고, 이 값을 자식 행에 넣는다.
3. 지울 때는 반대 순서다. `ON DELETE` 동작을 적지 않았다면 자식을 먼저 지우고 부모를 지운다.

이 순서를 지켜야 하는 이유는 DB가 자식 값을 쓸 때마다 부모에 그 키가 있는지 보고, 부모를 지울 때마다 남은 자식이 있는지 보기 때문이다.

## 고르는 기준 (`ON DELETE`)
- 글과 함께 사라져도 되는 댓글처럼 부모에 딸린 행은 `CASCADE`.
- 주문·학습 이력처럼 남아야 하는 기록은 적지 않고(삭제 거부) 서비스 코드에서 처리한다.
- 부모가 없어도 의미가 남는 행은 `SET NULL`. 이때 자식 컬럼은 `NULL`을 허용해야 한다.

## 주의
- `CONSTRAINT fk_comment_post`처럼 제약 이름을 직접 붙이면 나중 마이그레이션에서 지우거나 바꾸기 쉽다.
- 테스트 데이터도 부모부터 넣는다. 자식부터 넣으면 외래 키 오류로 테스트가 실패한다.', '외래 키는 "고아 행이 없다"는 보장을 애플리케이션 대신 DB에 맡기는 선택이다. 매퍼, 배치, 손으로 실행한 SQL처럼 쓰기 경로가 여러 개여도 보장이 유지된다. 대가는 자식을 쓸 때마다 부모 확인이 들어가고, 부모·자식 테이블이 잠금과 스키마 변경에서 서로 묶인다는 점이다. 이 비용 때문에 외래 키를 두지 않고 애플리케이션에서 무결성을 지키는 팀도 있지만, 그러면 고아 행을 찾아 정리하는 일이 따라온다.

참조 동작은 삭제 정책을 어디에 둘지의 결정이다. `CASCADE`는 정리를 DB에 넘기지만 서비스 코드는 무엇이 함께 지워졌는지 모르고, 실수로 한 삭제가 여러 테이블로 번진다. 삭제를 거부하는 기본 동작은 지우는 순서를 서비스가 책임지게 해 코드가 길어지지만 의도가 드러난다. 기록을 남겨야 하면 행을 지우지 않고 `deleted_at`으로 표시하는 소프트 삭제도 대안이다.

기본 키 선택도 위험과 이어진다. InnoDB는 기본 키 순서로 행을 저장하므로 `AUTO_INCREMENT` 정수 키는 새 행이 뒤에 붙어 쓰기에 유리하다. 무작위 UUID를 기본 키로 쓰면 삽입 위치가 흩어지고, 그 키를 가리키는 외래 키 컬럼과 인덱스도 함께 커진다.',
 'CREATE TABLE post (
  id    BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(100) NOT NULL
);

CREATE TABLE comment (
  id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  post_id BIGINT NOT NULL,
  body    VARCHAR(500) NOT NULL,
  CONSTRAINT fk_comment_post FOREIGN KEY (post_id) REFERENCES post (id)
    ON DELETE CASCADE
);

-- 부모를 먼저 넣고 자식을 넣는다
INSERT INTO post (title) VALUES (''첫 글''), (''둘째 글'');
INSERT INTO comment (post_id, body) VALUES (1, ''좋아요''), (1, ''저도요''), (2, ''질문 있어요'');

-- 없는 부모(999)를 가리키는 INSERT는 거부된다
-- INSERT INTO comment (post_id, body) VALUES (999, ''고아 댓글'');

-- 1번 글을 지우면 CASCADE로 그 댓글 2개도 함께 지워진다
DELETE FROM post WHERE id = 1;

SELECT c.id, c.post_id, c.body FROM comment c;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/create-table-foreign-keys.html'),

-- data/seed/concepts/database/upsert.md
('중복 키 처리 (UNIQUE·ON DUPLICATE KEY UPDATE)', 'database', 'JUNIOR',
 'INSERT ... ON DUPLICATE KEY UPDATE는 넣으려는 행이 UNIQUE 인덱스나 PRIMARY KEY 값과 겹치면 새 행 대신 기존 행을 고친다. "없으면 넣고 있으면 갱신"을 한 문장으로 처리한다.',
 '출석부에 이름을 적을 때 이미 이름이 있으면 새 줄을 쓰지 않고 그 줄의 출석 횟수만 하나 올리는 방식이에요. "없으면 추가, 있으면 수정"을 한 번에 해요.', 'MyBatis `<insert>`에 `INSERT ... VALUES (...) AS new ON DUPLICATE KEY UPDATE memo = new.memo`를 쓰면 고유 키가 겹칠 때 기존 행을 고친다. 매퍼가 돌려주는 영향 행 수는 삽입이면 1, 갱신이면 2다.', '조회 후 분기하던 두 단계를 고유 제약에 맡긴 한 문장으로 합쳐 동시 요청 사이의 틈을 없앤다. 대신 갱신 기준이 문장이 아니라 스키마에 숨고, 갱신으로 끝나도 자동 증가 값이 소비되는 부수 효과를 받아들인다.',
 '## 핵심
- 넣으려는 행이 `PRIMARY KEY`나 `UNIQUE` 인덱스 값과 겹치면 새 행을 만들지 않고 기존 행에 `UPDATE` 절의 대입을 적용한다.
- "무엇이 겹치면 갱신할지"는 문장이 아니라 테이블의 고유 제약이 정한다. 북마크라면 `UNIQUE (user_id, concept_id)`가 그 기준이다.
- 새로 넣으려던 값은 행 별칭으로 가리킨다: `VALUES (...) AS new ON DUPLICATE KEY UPDATE memo = new.memo`.
- 영향 행 수는 새로 넣으면 1, 기존 행을 바꾸면 2다.

## 주의
- `VALUES(col)` 함수로 새 값을 가리키는 표기는 폐기 예정이다. AI 코드에 보이면 행 별칭으로 바꾼다.
- 매퍼가 돌려준 영향 행 수를 `== 1`로 성공 판정하면 갱신 때 2를 받아 실패로 오판한다.
- `AUTO_INCREMENT` id가 있는 테이블은 갱신으로 끝나도 자동 증가 값이 소비될 수 있어 id에 빈 번호가 생긴다.',
 '출석부를 떠올려 보세요. 학생이 오면 이름을 찾아보고, 이미 있으면 출석 횟수에 1을 더하고, 없으면 새 줄에 이름을 적어요. 이 "찾아보고 → 있으면 수정, 없으면 추가"를 DB가 한 문장으로 해 주는 게 `ON DUPLICATE KEY UPDATE`예요.

DB가 "이미 있다"를 판단하는 기준은 겹치면 안 된다고 정해 둔 컬럼이에요. 기본 키나 `UNIQUE`로 지정한 컬럼에 같은 값이 들어오려 하면, 새 줄을 만드는 대신 기존 줄을 고쳐요.

## 용어
- **UNIQUE**: 이 컬럼(또는 컬럼 묶음)에 같은 값이 두 번 들어갈 수 없다는 규칙이에요.
- **중복 키**: 그 규칙에 걸리는 값이에요.
- **업서트(upsert)**: update와 insert를 합친 말로, 있으면 고치고 없으면 넣는 동작을 가리켜요.

"사용자마다 하루 조회 수 1줄", "사용자와 카드 조합마다 북마크 1개"처럼 조합이 하나뿐이어야 하는 데이터를 저장할 때 자주 써요.', '## 어디서 만나나
북마크, 일별 조회 수, 사용자 설정처럼 "조합마다 한 줄"인 데이터를 저장하는 서비스다. AI 코드가 `selectOne()`으로 있는지 보고 결과에 따라 `insert()`·`update()`로 나누면, 이 문장 하나로 바꿀 수 있는지 본다.

## 순서
1. 테이블에 고유 제약을 먼저 건다: `PRIMARY KEY (user_id, view_date)`나 `UNIQUE (user_id, concept_id)`. 제약이 없으면 겹침이 생기지 않아 매번 새 행이 들어간다.
2. 매퍼 XML `<insert>`에 문장을 쓴다: `VALUES (#{userId}, #{date}, 1) AS new(uid, vdate, delta) ON DUPLICATE KEY UPDATE view_count = view_count + delta`.
3. 서비스는 이 매퍼 메서드 하나만 부른다. 처음이면 삽입, 이미 있으면 누적이 DB 안에서 정해진다.
4. 무엇이 일어났는지 알아야 하면 반환값을 본다. 1이면 삽입, 2면 갱신이다.

제약이 있어야 충돌이 생기고, 판단을 DB에 맡겨야 "확인"과 "쓰기" 사이에 다른 요청이 끼어들 틈이 없어진다.

## 주의
- 조회 후 분기 코드는 두 요청이 동시에 "없음"을 보고 둘 다 삽입할 수 있다. 고유 제약이 있으면 한쪽이 중복 키 오류로 실패하고, 없으면 중복 행이 쌓인다.
- 누적할 때 컬럼 별칭(`delta`)을 테이블 컬럼과 다른 이름으로 주면, `view_count`는 기존 값이고 `delta`는 새 값이라는 구분이 분명해진다.
- 값이 그대로인 갱신의 영향 행 수는 접속 옵션(`CLIENT_FOUND_ROWS`)에 따라 달라질 수 있다. 반환값으로 분기한다면 실제 값을 테스트로 확인한다.', '이 문장은 "이미 있는가"의 판단을 애플리케이션에서 DB 고유 인덱스로 옮긴다. 판단과 쓰기가 한 문장 안에서 끝나니 동시 요청 사이의 틈이 사라지고 서비스 코드도 짧아진다.

대가는 갱신 기준이 SQL에 드러나지 않는다는 점이다. 나중에 누가 테이블에 고유 인덱스를 하나 더 걸면, 같은 문장이 그 키의 충돌로도 갱신을 일으켜 의도와 다른 행을 고칠 수 있다. 업서트 대상 테이블은 고유 키를 하나로 유지하는 편이 안전하다. 또 갱신으로 끝나도 자동 증가 값이 소비될 수 있으니, 일별 집계처럼 자연 키가 분명하면 그것을 `PRIMARY KEY`로 삼고 대리 키를 두지 않는 것도 선택지다.

다른 선택지와 고르는 기준은 이렇다. 겹치면 아무것도 하지 않으면 되는 경우(첫 방문 기록)는 `INSERT IGNORE`가 짧지만, 중복 키 말고 다른 오류까지 경고로 바꿀 수 있다. `REPLACE`는 기존 행을 지우고 새로 넣으므로 적지 않은 컬럼이 기본값으로 돌아가고 외래 키의 연쇄 삭제가 일어날 수 있다. 그냥 `INSERT`한 뒤 스프링의 `DuplicateKeyException`을 잡아 처리하는 방법은 충돌이 드물고 충돌 때 다른 처리를 해야 할 때 맞다.',
 'CREATE TABLE daily_view (
  user_id    INT  NOT NULL,
  view_date  DATE NOT NULL,
  view_count INT  NOT NULL,
  PRIMARY KEY (user_id, view_date)
);

-- 첫 호출: 행이 없으니 INSERT (영향 행 수 1)
-- 컬럼 별칭(delta)을 테이블 컬럼과 다르게 주면 view_count는 기존 값을 뜻한다
INSERT INTO daily_view (user_id, view_date, view_count)
VALUES (1, ''2026-11-30'', 1) AS new(uid, vdate, delta)
ON DUPLICATE KEY UPDATE view_count = view_count + delta;

-- 두 번째 호출: 기본 키가 겹치니 UPDATE (영향 행 수 2)
INSERT INTO daily_view (user_id, view_date, view_count)
VALUES (1, ''2026-11-30'', 1) AS new(uid, vdate, delta)
ON DUPLICATE KEY UPDATE view_count = view_count + delta;

SELECT * FROM daily_view;  -- view_count = 2

CREATE TABLE bookmark (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  user_id    INT NOT NULL,
  concept_id INT NOT NULL,
  memo       VARCHAR(100) NOT NULL,
  UNIQUE KEY uk_bookmark (user_id, concept_id)
);

-- 여러 행을 한 번에: (1, 10)은 두 번 나오므로 두 번째가 메모만 바꾼다
INSERT INTO bookmark (user_id, concept_id, memo)
VALUES (1, 10, ''처음''), (1, 11, ''다른 카드''), (1, 10, ''고친 메모'') AS new
ON DUPLICATE KEY UPDATE memo = new.memo;

SELECT id, user_id, concept_id, memo FROM bookmark ORDER BY id;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/insert-on-duplicate.html'),

-- ───────────── javascript ─────────────

-- data/seed/concepts/javascript/array-methods.md
('배열 메서드 (map·filter·reduce)', 'javascript', 'BEGINNER',
 '`map`은 요소마다 콜백을 실행한 반환값으로 새 배열을, `filter`는 콜백이 true를 돌려준 요소만 담은 새 배열을 만들고, `reduce`는 콜백으로 요소들을 하나의 값으로 줄인다. 반복문 없이 목록을 가공할 때 쓴다.',
 '배열 메서드는 줄지어 지나가는 물건에 같은 일을 차례로 해 주는 컨베이어 벨트 작업자예요. `map`은 모양을 바꾸고, `filter`는 골라내고, `reduce`는 하나로 모아요.', '`arr.map(fn)`·`arr.filter(fn)`은 새 배열을 반환하고, `arr.reduce((accumulator, currentValue) => ..., initialValue)`는 콜백이 마지막에 돌려준 값을 결과로 반환한다. `arr.forEach(fn)`은 콜백만 실행하고 `undefined`를 반환한다.', '반복 메서드는 배열 순회를 메서드 안에 감추고 요소마다 할 일만 콜백으로 받는다. 대신 새 배열을 돌려주는 메서드와 원본을 제자리에서 바꾸는 메서드를 구분해야 하고, `reduce`는 반복 메서드 가운데 가장 덜 직관적이다.',
 '## 핵심
- `map(callback)`은 모든 요소에 `callback`을 실행한 반환값으로 새 배열을 만들고, `filter(callback)`은 `callback`이 true를 돌려준 요소만 담은 새 배열을 만든다.
- `forEach(fn)`도 모든 요소에 콜백을 실행하지만 결과로 `undefined`를 돌려준다.
- `reduce(callback, initialValue)`의 콜백은 `accumulator`, `currentValue`, `currentIndex`, `array`를 받고, 앞 호출의 반환값이 다음 호출의 `accumulator`가 된다.
- `initialValue`를 주면 첫 호출이 `(initialValue, 첫 요소)`로, 주지 않으면 `(첫 요소, 둘째 요소)`로 시작한다.

## 주의
- `sort()`와 `reverse()`는 새 배열을 만들지 않고 원래 배열을 제자리에서 바꾼 뒤 그 배열의 참조를 돌려준다.
- `push`·`pop`·`shift`·`unshift`·`splice`도 원래 배열에 요소를 넣거나 빼는 메서드다.
- 희소 배열의 빈 자리는 `forEach`와 `filter`가 건너뛰고, `map`은 결과 배열에도 빈 자리로 남긴다.',
 '공장의 컨베이어 벨트를 떠올려 보세요. 배열의 요소들이 벨트 위에 한 줄로 지나가고, 각 메서드는 벨트 옆에 선 작업자예요.

- `map` 작업자는 지나가는 물건마다 모양을 바꿔 새 줄에 올려요.
- `filter` 작업자는 조건에 맞는 물건만 새 줄로 통과시켜요.
- `reduce` 작업자는 지나가는 물건을 상자 하나에 계속 모아서, 마지막에 값 하나를 남겨요.

## 용어
- 콜백: 메서드에 넘겨서 요소마다 대신 불리는 함수예요.
- 누산기 (`accumulator`): `reduce`가 지금까지 모은 값이에요. 콜백이 돌려준 값이 다음 누산기가 돼요.
- 초기값 (`initialValue`): `reduce`가 모으기 시작할 때 누산기에 넣는 값이에요. 합계를 구할 때는 보통 `0`을 줘요.
- 새 배열: `map`·`filter`가 결과로 따로 만들어 돌려주는 배열이에요.

## 언제 보게 되나
AI가 쓴 화면 코드에서 서버가 준 목록을 보여 줄 모양으로 바꿀 때 자주 나와요. `items.filter((i) => i.done).map((i) => i.title)`처럼 이어 쓰거나, 장바구니 합계를 `reduce`로 구하는 식이에요. 처음에는 `map`과 `filter`부터 익히고 `reduce`는 그다음에 보는 편이 쉬워요.', '## 핵심
- `map`·`filter`는 새 배열을 돌려주므로 `.filter(...).map(...)`처럼 이어 쓸 수 있다. `forEach`는 `undefined`를 돌려주므로 결과를 이어 받을 수 없다.
- `filter`는 콜백이 true를 돌려준 요소를 모두, `find`는 그런 요소 가운데 첫 번째 하나를 돌려준다.
- `every`는 모든 요소에서 콜백이 true를 돌려줄 때, `some`은 하나라도 true를 돌려줄 때 true를 반환한다.
- `forEach`·`map` 같은 반복 메서드는 선택 인자 `thisArg`를 두 번째로 받을 수 있고, 주면 콜백 안의 `this`가 그 값이 된다.

## 순서
1. `initialValue`가 있으면 첫 호출은 `accumulator = initialValue`, `currentValue = 첫 요소`다.
2. `initialValue`가 없으면 첫 호출은 `accumulator = 첫 요소`, `currentValue = 둘째 요소`다.
3. 이후 호출마다 `accumulator`는 앞 호출의 반환값, `currentValue`는 다음 요소가 된다.
4. 마지막 호출이 돌려준 값이 `reduce`의 결과다.

초기값이 없으면 첫 요소가 누산기 자리를 차지하므로, 객체 배열의 속성을 더할 때는 `reduce((sum, o) => sum + o.price, 0)`처럼 초기값을 주어야 첫 누산기가 객체가 되지 않는다.

## 주의
- 블록 본문 화살표 함수(`{ ... }`)에서 `return`을 빠뜨리면 다음 호출의 `accumulator`가 `undefined`가 된다.
- `sort()`는 원본을 제자리에서 정렬한다. 비교 콜백 `(a, b)`가 음수를 돌려주면 `a`가 앞에, 양수면 `b`가 앞에 오고, 0이면 둘의 원래 순서를 유지한다.', '## 설계 의도
`forEach`·`map`·`filter`·`reduce` 같은 반복 메서드는 배열 전체를 순회하는 일을 메서드가 맡고, 요소마다 할 일만 콜백으로 받는다. 새 배열을 돌려주는 메서드(`map`·`filter`·`concat`·`slice`·`flat`)와 원본을 제자리에서 바꾸는 메서드(`sort`·`reverse`)가 한 객체에 섞여 있으니, 이름만 보고 원본이 바뀌는지 짐작하지 않는 편이 안전하다.

## 대가
MDN은 `reduce`와 `reduceRight`를 반복 메서드 중 가장 덜 직관적인 것으로 꼽고, 두 값을 되풀이해 합쳐 하나의 값으로 줄이는 알고리즘에 쓰라고 한다. 그래서 변환·선별이면 `map`·`filter`로 의도를 이름에 드러내고, `reduce`는 정말 하나로 모을 때 쓰는 편이 읽기 쉽다.

## 다른 선택지
- 그룹으로 묶기: `reduce`로 객체를 쌓는 대신 `Object.groupBy(arr, fn)`을 쓰면 콜백이 돌려준 문자열마다 해당 요소 배열을 가진 객체가 나온다. 키를 문자열로 쓸 수 없다면 `Map.groupBy()`가 아무 값이나 키로 쓰는 `Map`으로 묶는다.
- 변환 후 펼치기: `flatMap()`은 `map()` 뒤에 깊이 1의 `flat()`을 한 번에 한다.

## 위험
`sort()`의 비교 콜백은 비교에만 쓰이고 요소 순서대로 불린다는 보장이 없어서 반복 메서드로 치지 않으며 `thisArg`도 받지 않는다. 그러니 비교 콜백 안에서 순서에 기대는 부수 효과를 넣지 말자. AI 코드의 `reduce`를 리뷰할 때는 초기값이 있는지, 콜백이 모든 분기에서 누산기를 돌려주는지부터 확인하자.',
 'const orders = [
  { id: 1, status: "PAID", price: 12000, category: "book" },
  { id: 2, status: "CANCELED", price: 8000, category: "food" },
  { id: 3, status: "PAID", price: 3000, category: "food" },
];

// filter: 결제된 주문만, map: 화면에 보일 문자열로
const paidLabels = orders
  .filter((o) => o.status === "PAID")
  .map((o) => `#${o.id} ${o.price.toLocaleString()}원`);

// reduce: 합계 (초기값 0을 꼭 준다)
const total = orders
  .filter((o) => o.status === "PAID")
  .reduce((sum, o) => sum + o.price, 0);

// reduce: 카테고리별 묶기 (초기값은 빈 객체)
const byCategory = orders.reduce((acc, o) => {
  if (!acc[o.category]) acc[o.category] = [];
  acc[o.category].push(o.id);
  return acc; // return을 빼면 다음 acc가 undefined가 된다
}, {});

console.log(paidLabels); // ["#1 12,000원", "#3 3,000원"]
console.log(total); // 15000
console.log(byCategory); // { book: [1], food: [2, 3] }
console.log([].reduce((a, b) => a + b, 0)); // 0 (초기값이 그대로 나온다)
// [].reduce((a, b) => a + b); // 이렇게 쓰면 오류: TypeError (빈 배열 + 초기값 없음)',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Indexed_collections'),

-- data/seed/concepts/javascript/closure.md
('클로저', 'javascript', 'JUNIOR',
 '클로저는 함수와 그 함수가 선언된 곳의 변수 환경을 묶은 것이다. 바깥 함수가 끝난 뒤에도 안쪽 함수가 그 변수를 계속 쓸 수 있어, 상태를 숨기거나 설정값을 기억하는 함수를 만들 때 쓴다.',
 '클로저는 함수가 태어난 곳의 물건을 배낭에 넣고 다니는 것과 같아요. 바깥 함수가 끝나도 안쪽 함수는 배낭 속 변수를 계속 꺼내 쓸 수 있어요.', '바깥 함수가 반환한 안쪽 함수는 바깥 함수의 지역 변수를 참조한 채로 남는다. `makeCounter()`를 부를 때마다 별개의 `count`를 가진 함수가 만들어진다.', '클로저는 별도 문법 없이 함수 스코프만으로 상태 은닉과 부분 적용을 얻는 방법이다. 대신 함수마다 환경을 붙들고 있어 메모리를 더 쓰고, 공유 변수를 잘못 잡으면 반복문 버그가 생긴다.',
 '## 핵심
- 안쪽 함수는 코드에 적힌 위치를 기준으로 바깥 함수의 변수에 접근한다(어휘적 범위).
- 클로저는 함수가 만들어질 때마다 생긴다. 바깥 함수를 두 번 부르면 서로 독립된 환경을 가진 함수 두 개가 나온다.
- 바깥 함수가 실행을 마친 뒤에도 안쪽 함수가 참조하는 변수는 살아 있다.
- 반환한 함수로만 접근할 수 있는 변수를 두어, 비공개 상태를 흉내 낼 수 있다.

## 주의
- `var`로 선언한 반복 변수를 콜백이 참조하면 모든 콜백이 같은 변수를 공유해 마지막 값만 보인다. `let`·`const`를 쓰면 반복마다 새 바인딩이 생긴다.
- 필요 없이 함수 안에서 함수를 만들면 인스턴스마다 스코프와 클로저가 생겨 속도와 메모리에 부담이 된다.',
 '함수를 여행자라고 생각해 보세요. 여행자는 태어난 집에서 필요한 물건(변수)을 배낭에 챙겨 떠나요. 집(바깥 함수)이 문을 닫아도 배낭 속 물건은 그대로라서, 여행자는 언제든 꺼내 쓸 수 있어요. 이 "함수 + 배낭"이 클로저예요.

그래서 `count`라는 변수를 바깥 함수 안에 두고, 그 값을 올리는 안쪽 함수만 돌려주면 바깥에서는 `count`를 직접 건드릴 수 없어요. 안쪽 함수를 통해서만 바꿀 수 있죠.

## 용어
- 스코프: 변수가 보이는 범위
- 어휘적 범위: 코드에 적힌 위치를 보고 변수가 보이는 범위를 정하는 방식
- 바깥 함수·안쪽 함수: 다른 함수 안에서 만든 함수가 안쪽 함수예요
- 비공개 변수: 바깥에서 직접 읽거나 바꿀 수 없는 변수

## 언제 보게 되나
AI가 쓴 Vue 컴포저블(`useCounter` 같은 함수)이 대표적이에요. 함수 안에서 만든 변수를 돌려준 함수들이 계속 쓰는 구조라 클로저를 이해하면 읽기 쉬워요. 이벤트 핸들러와 `setTimeout` 콜백에서도 자주 보여요.', '## 핵심
- 클로저가 붙드는 것은 값의 복사본이 아니라 변수 자체다. 바깥 변수가 바뀌면 안쪽 함수가 보는 값도 바뀐다.
- 같은 함수 본문으로 만든 클로저라도 환경은 각자다. `makeAdder(5)`와 `makeAdder(10)`은 서로 다른 `x`를 가진다.
- 클로저는 지역, 감싸는 블록·함수·모듈, 전역 스코프까지 모두 접근한다. 중첩이 깊어도 바깥 함수 전부의 변수가 보인다.
- 블록 스코프 변수(`let`·`const`)와 모듈 스코프 변수도 붙들 수 있다.

## 순서
1. 바깥 함수가 호출되면 그 호출만의 변수 환경이 생긴다.
2. 그 안에서 안쪽 함수가 만들어지면서 지금 환경을 함께 기억한다.
3. 바깥 함수가 반환해도 안쪽 함수가 환경을 참조하므로 변수는 남는다.
4. 나중에 안쪽 함수를 부르면 기억한 환경에서 변수를 찾는다.

2번이 "호출할 때"가 아니라 "만들어질 때"이기 때문에, 반복문에서 콜백을 만들 때 어떤 변수를 붙드는지가 결과를 정한다.

## 주의
- `for (var i ...)` 안에서 만든 콜백은 함수 스코프의 `i` 하나를 공유한다. `let`으로 바꾸거나, 반복마다 새 환경을 만드는 함수로 감싸거나, `forEach`를 쓴다.
- 생성자 안에서 `this.method = function () {}`로 메서드를 만들면 객체마다 새 함수가 생긴다. 공유할 메서드는 프로토타입(클래스 메서드)에 둔다.', '## 설계 의도
JavaScript는 함수가 선언된 위치로 스코프를 정하고, 함수 값이 그 환경을 함께 들고 다니게 했다. 그래서 별도 접근 제어 문법이 없던 시절에도 즉시 실행 함수로 비공개 변수와 공개 메서드를 나누는 모듈 패턴을 쓸 수 있었다.

## 대가
함수 인스턴스마다 스코프와 클로저가 생기므로, 필요 없는 곳에서 함수 안에 함수를 만들면 처리 속도와 메모리 소비에 나쁘다. 또 붙드는 것이 변수이므로 공유 변수를 잡으면 모든 클로저가 같은 값을 본다.

## 다른 선택지
- 클래스의 비공개 필드: 비공개 상태가 목적이면 클로저 모듈 패턴 대신 언어가 지원하는 private 필드를 쓸 수 있다.
- 프로토타입 메서드: 객체가 많고 메서드가 상태를 숨길 필요가 없으면 생성자 안 클로저 대신 프로토타입에 둬서 인스턴스가 함수를 공유하게 한다.
- `let`·`const`의 블록 스코프: 반복마다 별도 바인딩이 생기므로 반복문 콜백에서 추가 클로저가 필요 없다.

## 위험
모듈에서 가져온 바인딩은 라이브 바인딩이라, 클로저 안에서 쓰면 원본 모듈의 값이 바뀔 때 함께 바뀐다. "만들 때의 값"을 고정하고 싶다면 지역 상수로 복사해 둔다.',
 '// 비공개 상태: count는 반환한 함수들로만 바꿀 수 있다
function makeCounter(start = 0) {
  let count = start;
  return {
    increment() {
      count += 1;
      return count;
    },
    reset() {
      count = start;
    },
    get value() {
      return count;
    },
  };
}

const a = makeCounter();
const b = makeCounter(10);
a.increment();
a.increment();
b.increment();
console.log(a.value, b.value); // 2 11 : 환경이 서로 다르다

// 설정값을 기억하는 함수 만들기
function makeAdder(x) {
  return (y) => x + y;
}
const add5 = makeAdder(5);
console.log(add5(2)); // 7

// 반복문 함정: var는 i 하나를 공유한다
const withVar = [];
for (var i = 0; i < 3; i++) {
  withVar.push(() => i);
}
console.log(withVar.map((f) => f())); // [3, 3, 3]

// let은 반복마다 새 바인딩을 만든다
const withLet = [];
for (let j = 0; j < 3; j++) {
  withLet.push(() => j);
}
console.log(withLet.map((f) => f())); // [0, 1, 2]',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/JavaScript/Closures'),

-- data/seed/concepts/javascript/destructuring-spread.md
('구조 분해 할당과 전개 구문', 'javascript', 'BEGINNER',
 '구조 분해 할당은 배열의 요소나 객체의 속성을 한 줄로 꺼내 여러 변수에 담는 문법이다. API 응답이나 함수 옵션 객체에서 필요한 값만 골라 쓸 때 쓴다.',
 '구조 분해 할당은 택배 상자를 열어 안에 든 물건을 이름표 붙은 칸에 한 번에 옮겨 담는 문법이에요. `const { name } = user`처럼 필요한 것만 꺼내요.', '`const [a, b] = arr`, `const { id, name: userName = "익명" } = obj`처럼 배열·객체에서 값을 꺼내 변수에 담고, 이름 바꾸기·기본값·`...rest`·중첩 패턴을 함께 쓸 수 있다.', '여러 줄의 속성 접근을 패턴 하나로 줄여 함수가 어떤 입력을 쓰는지 서명에 드러낸다. 대신 기본값은 `undefined`일 때만 적용되는 규칙과 괄호·쉼표 같은 문법 함정을 알고 써야 한다.',
 '## 핵심
- 배열은 순서대로 꺼낸다: `const [first, second] = arr`. 빈 자리(`[a, , b]`)로 요소를 건너뛸 수 있다.
- 객체는 속성 이름으로 꺼낸다: `const { id, name } = user`. `{ name: userName }`처럼 다른 변수 이름으로 받을 수 있다.
- 꺼낸 값이 `undefined`일 때만 기본값이 쓰인다: `const { size = 20 } = options`.
- `...rest`는 꺼내고 남은 요소(배열)나 속성(객체)을 새 배열·객체로 모은다.
- 함수 매개변수 자리에서도 쓸 수 있다: `function load({ page = 1 } = {})`.

## 주의
- 나머지 요소 `...rest` 뒤에 쉼표를 붙이면 SyntaxError가 난다.
- 선언 없이 객체를 구조 분해해 기존 변수에 넣을 때는 문장 전체를 괄호로 감싼다: `({ a, b } = obj)`. 괄호가 없으면 왼쪽 중괄호가 블록으로 해석된다.
- 매개변수 구조 분해에 `= {}`를 붙이지 않으면 인자 없이 호출할 수 없다.',
 '택배 상자에 물건이 여러 개 들어 있다고 해 볼게요. 하나씩 꺼내 "이건 책, 이건 펜" 하고 따로 놓는 대신, 상자를 열자마자 이름표가 붙은 칸에 한 번에 옮겨 담는 것이 구조 분해 할당이에요.

`const { name, email } = user`라고 쓰면 `user` 객체에서 `name`과 `email`을 꺼내 같은 이름의 변수 두 개를 만들어요. 배열은 이름 대신 순서로 꺼내서 `const [first, second] = list`처럼 써요.

## 용어
- 구조 분해 할당: 배열이나 객체를 뜯어 여러 변수에 나눠 담는 문법
- 기본값: 꺼낸 값이 없을 때(`undefined`) 대신 넣을 값
- 나머지 요소 (`...rest`): 꺼내고 남은 것을 한데 모은 것
- 전개 구문 (`...`): 배열이나 객체를 펼쳐 다른 배열·객체 안에 넣는 문법. 구조 분해의 `...rest`와 모양은 같지만 방향이 반대예요

## 언제 보게 되나
AI가 쓴 Vue 코드에서 `const { data } = await api.get(url)`처럼 응답에서 `data`만 꺼내는 줄을 자주 봐요. 함수 매개변수에 `({ page, size })`처럼 중괄호가 있다면 그것도 구조 분해예요.', '## 핵심
- 배열 패턴은 위치로 꺼낸다. `[a, b] = [b, a]`는 두 변수의 값을 한 문장으로 바꾼다.
- 객체 패턴은 속성 이름으로 꺼낸다. `{ p: foo }`는 `p` 속성을 `foo` 변수에 담는다.
- 속성 이름이 식별자로 쓸 수 없는 문자열이면 `{ "fizz-buzz": fizzBuzz }`처럼 따옴표로 적고 새 이름을 붙인다. 계산된 키 `{ [key]: value }`도 된다.
- 이름 바꾸기와 기본값을 같이 쓸 수 있다: `{ a: aa = 10 }`.
- 중첩 패턴으로 깊은 값을 한 번에 꺼낼 수 있고, `for (const { id } of list)`처럼 반복문에서도 쓴다.

## 순서
1. 오른쪽 값(배열·객체)을 먼저 평가한다.
2. 패턴의 각 자리에 맞는 요소나 속성을 꺼낸다.
3. 꺼낸 값이 `undefined`이면 그 자리의 기본값을 쓴다.
4. 남은 요소나 속성은 `...rest`가 모은다. 그래서 `...rest`는 패턴의 맨 끝에만 올 수 있다.

## 주의
- `...rest` 뒤에 쉼표를 두면 SyntaxError다.
- 선언 없이 객체 패턴으로 할당하면 `({ a, b } = obj)`처럼 괄호가 필요하다.
- 옵션 객체를 매개변수에서 구조 분해할 때 `= {}`를 빼면 인자 없이 부를 수 없다.', '## 설계 의도
매개변수 자리의 객체 구조 분해는 옵션 객체를 받는 함수에서 `options.a`, `options.b`를 반복하던 코드를 서명 하나로 바꾼다. 함수가 실제로 어떤 키를 쓰는지 서명만 보고 알 수 있고, 기본값도 같은 자리에 적힌다.

## 대가
기본값은 꺼낸 값이 `undefined`일 때만 쓰인다. 그래서 다른 값이 들어오면 기본값이 쓰이지 않는다는 점을 서버 응답 형태와 맞춰 확인해야 한다. 또 `...rest` 뒤 쉼표나 선언 없는 객체 할당의 괄호처럼 문법 함정이 있다.

## 다른 선택지
- 속성 접근을 그대로 쓰기: 값 하나만 한 번 쓸 때는 `user.name`이 더 짧고 출처가 바로 보인다.
- 객체 rest(`const { password, ...safe } = user`): 특정 속성을 뺀 새 객체를 만들 때 쓴다. 남은 열거 가능한 속성만 모인다는 점을 알고 쓴다.

## 위험
AI 코드는 깊은 중첩 패턴을 한 줄에 몰아 쓰는 경우가 있다. 읽는 사람이 어떤 경로의 값인지 놓치기 쉬우므로, 두 단계가 넘으면 중간 변수로 나눠 쓰는 편이 낫다.',
 '// API 응답에서 필요한 값만 꺼내기
function toProfileView(response) {
  const {
    data: { id, nickname: name = "익명", tags = [] },
    meta,
  } = response;
  const [mainTag, ...otherTags] = tags;
  return { id, name, mainTag, otherCount: otherTags.length, total: meta?.total };
}

// 옵션 객체를 매개변수에서 구조 분해 (= {} 덕분에 인자 없이 호출 가능)
function buildQuery({ page = 1, size = 20, sort = "createdAt" } = {}) {
  return `?page=${page}&size=${size}&sort=${sort}`;
}

// 특정 속성을 뺀 새 객체 만들기 (객체 rest)
function withoutPassword(user) {
  const { password, ...safe } = user;
  return safe;
}

// 전개 구문으로 펼쳐서 새 배열·객체 만들기
const base = { theme: "light", lang: "ko" };
const settings = { ...base, theme: "dark" };
const ids = [1, 2];
const moreIds = [...ids, 3];

let a = 1;
let b = 2;
[a, b] = [b, a]; // 값 교환

console.log(buildQuery(), buildQuery({ page: 3 }));
console.log(settings, moreIds, a, b);
console.log(withoutPassword({ id: 1, password: "x", email: "a@b.c" }));
console.log(toProfileView({ data: { id: 7, tags: ["vue", "pinia"] }, meta: { total: 1 } }));',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Operators/Destructuring_assignment'),

-- data/seed/concepts/javascript/equality-truthy.md
('동등 비교 (==·===)와 truthy·falsy', 'javascript', 'BEGINNER',
 '`===`는 타입을 바꾸지 않고 값과 타입이 모두 같을 때만 참이고, `==`는 타입이 다르면 비교에 맞는 타입으로 바꿔 본 뒤 비교한다. `&&`·`||`·`!`는 `0`·`""`·`null`처럼 `false`로 바뀌는 값(falsy)을 거짓으로 다룬다.',
 '`===`는 "종류까지 똑같아야 같다", `==`는 "종류를 맞춰 바꿔 보고 같으면 같다"는 비교예요. `0`이나 빈 글자처럼 거짓으로 바뀌는 값들도 따로 정해져 있어요.', '`==`·`!=`는 타입이 다르면 변환해 비교하고, `===`·`!==`는 변환 없이 엄격하게 비교한다. `&&`·`||`는 falsy 여부로 피연산자 하나를 골라 돌려주며, `??`는 왼쪽이 `null`·`undefined`일 때만 오른쪽을 고른다.', '비교 연산자는 타입이 다르면 변환을 시도하고 `===`·`!==`만 변환 없는 예외로 남겨 두었다. `&&`·`||`는 값을 고르는 연산자라 기본값 코드에서 `0`·`""`까지 걸러지므로, 이런 값이 유효하면 `??`가 더 나은 대안이다.',
 '## 핵심
- `==`·`!=`는 피연산자 타입이 다르면 비교에 맞는 타입으로 바꾸려 하고, 그 결과 대개 숫자로 비교하게 된다.
- `===`·`!==`는 타입을 바꾸지 않는다. `===`는 값과 타입이 모두 같을 때만 `true`이고, `!==`는 타입이 다르기만 해도 `true`다.
- 문자열끼리는 유니코드 값을 기준으로 사전 순으로 비교한다.
- `null`, `0`, `0n`, `NaN`, 빈 문자열 `""`, `undefined`는 `false`로 바뀔 수 있는 값(falsy)이다. `!`는 피연산자가 `true`로 바뀔 수 있으면 `false`를 돌려준다.
- `&&`·`||`·`??`는 불리언이 아니라 피연산자 중 하나를 그대로 돌려준다. `"Cat" || "Dog"`는 `"Cat"`, `"Cat" && "Dog"`는 `"Dog"`다.

## 주의
- `count || 10`처럼 기본값을 주면 falsy인 `0`이나 `""`도 기본값으로 바뀐다. 이런 값이 정상일 때는 `null`·`undefined`일 때만 오른쪽을 고르는 `??`가 낫다.
- `typeof null`은 `"object"`를 돌려준다. 그래서 `null`인지는 `typeof`보다 직접 비교로 확인하는 편이 안전하다.
- `null`·`undefined`일 수 있는 값의 속성을 읽을 때 `?.`를 쓰면 `TypeError` 대신 `undefined`가 나온다.',
 '`==`와 `===`를 두 상자를 비교하는 검사원이라고 생각해 보세요. `===` 검사원은 상자 종류(타입)가 다르면 바로 "다르다"고 해요. `==` 검사원은 종류가 다르면 같은 종류로 바꿔 본 다음 내용을 비교해요. 그래서 바뀌는 과정을 모르면 결과가 예상과 다르게 느껴질 수 있어요.

`&&`·`||`·`!` 같은 논리 연산자는 값을 참·거짓으로 바꿔서 봐요. `0`, 빈 글자 `""`, `null`, `undefined`, `NaN`처럼 거짓으로 바뀌는 값이 정해져 있어요.

## 용어
- 형 변환: 비교하려고 값의 타입을 알맞게 바꾸는 것이에요.
- 엄격한 동등 (`===`): 타입을 바꾸지 않고, 값과 타입이 모두 같아야 참이에요.
- falsy: `false`로 바뀔 수 있는 값이에요. `null`, `0`, `NaN`, `""`, `undefined` 등이 있어요.
- truthy: `true`로 바뀔 수 있는 값이에요. `"Cat"` 같은 글자가 그 예예요.

## 언제 보게 되나
AI가 쓴 코드의 `!token`이나 `name || "손님"` 같은 줄이 이 규칙을 이용해요. 개수 `0`이 정상 값인데 `||`로 기본값을 주면 `0`이 기본값으로 바뀌어 버리니 조심하세요.', '## 핵심
- 비교 연산자는 비교 결과를 논리 값으로 돌려준다. 피연산자는 숫자·문자열·불리언·객체일 수 있다.
- `===`는 값과 타입이 모두 같을 때, `!==`는 타입은 같은데 값이 다르거나 타입이 다를 때 `true`다.
- `&&`는 왼쪽이 `false`로 바뀔 수 있으면 왼쪽을, 아니면 오른쪽을 돌려준다. `||`는 왼쪽이 `true`로 바뀔 수 있으면 왼쪽을, 아니면 오른쪽을 돌려준다.
- `??`는 왼쪽이 `null`도 `undefined`도 아니면 왼쪽을 돌려준다. `0 ?? 4`는 `0`, `false ?? 3`은 `false`다.

## 순서
1. `a == b`에서 두 타입이 같지 않으면 JavaScript가 비교에 알맞은 타입으로 바꾸려 한다.
2. 이 변환은 대개 두 값을 숫자로 비교하는 결과가 된다.
3. `===`·`!==`는 이 변환 단계 없이 비교한다. 그래서 타입이 다르면 `===`의 결과는 언제나 `false`다.
4. 논리 연산자는 falsy `&&` 나머지, truthy `||` 나머지처럼 결과가 정해지면 오른쪽을 평가하지 않는다(단락 평가).

## 왜 이 순서인가
단락 평가 덕분에 `user && user.name`은 `user`가 falsy면 오른쪽을 아예 평가하지 않고 왼쪽 값을 결과로 낸다.

## 주의
- `||`로 기본값을 주면 `0`·`""`도 기본값으로 바뀐다. 이런 값이 유효하면 `??`를 쓴다.
- `x ||= f()`, `x ??= f()` 같은 논리 할당은 각각 `x || f()`, `x ?? f()`의 값을 결과로 낸다.
- `typeof null`은 `"object"`이므로 `null` 검사에 `typeof`를 쓰지 않는다.', '## 설계 의도
비교 연산자 대부분은 타입이 다르면 변환을 시도하고, `===`·`!==`만 변환하지 않는 예외로 남아 있다. 문자열끼리는 유니코드 사전 순으로, 타입이 섞이면 대개 숫자로 비교되므로 같은 연산자라도 피연산자 타입에 따라 비교 방식이 바뀐다. 논리 연산자 `&&`·`||`·`??`는 불리언 대신 피연산자 하나를 고르므로 "값 선택 연산자"라고 부르는 편이 더 정확하다.

## 다른 선택지
- `||` 대 `??`: 기본값을 줄 때 `||`는 모든 falsy를, `??`는 `null`·`undefined`만 거른다. `''''`이나 `0`이 유효한 값이면 `??`가 낫다.
- `&&` 대 `?.`: `?.`는 객체가 `null`·`undefined`이면 연산을 건너뛰고 `undefined`를 돌려줘 `TypeError`를 막는다.
- 동등 비교는 `===`를 기본으로 두고, 더 엄밀한 같음 판정이 필요하면 MDN이 함께 안내하는 `Object.is`를 살펴보자.

## 위험
AI 코드가 `value || 기본값`이나 `!value`로 "값이 있는가"를 확인하면 `0`, `0n`, `NaN`, `""`도 함께 걸러진다. 수량·점수처럼 0이 정상 값인 필드는 `??`나 `null`·`undefined` 직접 비교로 바꾼다.',
 'console.log(0 == "0"); // true  : 문자열을 숫자로 바꿔 비교
console.log(0 === "0"); // false : 타입이 다르다
console.log(null == undefined); // true
console.log(null == false); // false
console.log({ a: 1 } === { a: 1 }); // false : 서로 다른 객체

console.log(NaN === NaN); // false
console.log(Object.is(NaN, NaN)); // true
console.log([NaN].indexOf(NaN)); // -1  (===로 비교)
console.log([NaN].includes(NaN)); // true (SameValueZero)

// 서버가 준 id가 문자열일 때
const selectedId = 3;
const rows = [{ id: "3", name: "A" }];
const found = rows.find((r) => Number(r.id) === selectedId);
console.log(found?.name); // "A"

// truthy·falsy 함정: 0이 정상 값인 경우
function scoreText(score) {
  if (!score) return "점수 없음"; // 0점도 여기로 빠진다
  return `${score}점`;
}
function scoreTextFixed(score) {
  if (score === null || score === undefined) return "점수 없음";
  return `${score}점`;
}
console.log(scoreText(0), scoreTextFixed(0)); // "점수 없음" "0점"
console.log(Boolean([]), Boolean("")); // true false',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Expressions_and_operators'),

-- data/seed/concepts/javascript/es-modules.md
('ES 모듈 (import·export)', 'javascript', 'BEGINNER',
 'ES 모듈은 파일마다 스코프를 따로 두고, `export`로 내보낸 것만 다른 파일이 `import`로 가져다 쓰게 하는 JavaScript 표준 모듈 방식이다. 코드를 파일 단위로 나누고 의존 관계를 드러내려고 쓴다.',
 'ES 모듈은 코드를 파일별 상자에 나눠 담고, 상자 밖으로 내놓은 것(export)만 다른 파일이 꺼내 쓰게(import) 하는 방법이에요.', '`export`(이름 있는 내보내기·`export default`)로 내보내고 `import { 이름 } from "./경로.js"`, `import 기본이름 from`, `import * as`로 가져온다. `import()`는 모듈을 나중에 불러오는 Promise를 돌려준다.', '파일마다 스코프를 닫고 의존을 `import` 문으로 드러내 전역 이름 충돌을 막는 설계다. 대신 `export`는 최상위에서만 쓸 수 있고, 브라우저에서는 웹 서버를 거쳐 불러와야 한다는 제약을 받아들인다.',
 '## 핵심
- 이름 있는 내보내기는 `export const x`나 `export { a, b }`로 쓰고, 가져올 때 `import { a, b } from "./file.js"`처럼 중괄호 안에 같은 이름을 적는다.
- 기본 내보내기(`export default`)는 모듈마다 하나만 둘 수 있고, 가져올 때는 중괄호 없이 원하는 이름을 붙인다.
- `as`로 이름을 바꿀 수 있고, `import * as M from "..."`으로 모듈 전체를 객체 하나로 받을 수 있다.
- 모듈은 자동으로 엄격 모드로 실행되고, 모듈 안에서 선언한 것은 전역 스코프에 노출되지 않는다.
- `import("...")`를 함수처럼 부르면 모듈 객체로 이행하는 Promise를 받아, 필요할 때만 모듈을 불러올 수 있다.

## 주의
- `export`는 파일 최상위에만 쓸 수 있다. 함수 안에서는 쓸 수 없다.
- 여러 모듈에서 같은 이름을 가져오면 SyntaxError가 난다. `as`로 이름을 바꿔 충돌을 피한다.
- 브라우저에서 직접 쓸 때는 `<script type="module">`이어야 하고, HTML을 `file://`로 열면 CORS 오류가 나므로 로컬 웹 서버로 띄워 시험한다.',
 '모듈 파일은 가게의 창고와 비슷해요. 창고 안에 있는 물건은 손님이 볼 수 없고, 진열대에 올린 물건만 다른 가게가 주문할 수 있어요. 여기서 진열대에 올리는 일이 `export`, 다른 파일에서 주문해 받아 오는 일이 `import`예요.

이렇게 나누면 파일마다 변수 이름이 겹쳐도 서로 부딪히지 않아요. 한 파일에서 `count`라는 변수를 만들어도, 내보내지 않으면 다른 파일은 그 존재조차 모르거든요.

## 용어
- 모듈: 자기만의 범위를 가진 JavaScript 파일 하나
- export (내보내기): 이 파일의 함수·변수·클래스를 바깥에서 쓸 수 있게 내놓는 것
- import (가져오기): 다른 파일이 내놓은 것을 이 파일로 불러오는 것
- 기본 내보내기 (`export default`): 파일을 대표하는 것 하나를 내보내는 방식. 파일마다 하나만 둘 수 있어요
- 스코프: 변수가 보이는 범위

## 언제 보게 되나
Vue 프로젝트 파일을 열면 맨 위에 `import ... from "..."` 줄이 여러 개 있어요. 컴포넌트, Pinia 스토어, API 함수 파일이 서로를 이어 주는 연결선이라고 보면 돼요. 어떤 함수가 어디서 왔는지 궁금하면 이 줄의 경로를 따라가 보세요.', '## 핵심
- 이름 있는 내보내기는 선언 앞에 `export`를 붙이거나 파일 끝에 `export { a, b }`로 모아 쓴다. 가져올 때는 `import { a, b } from "./mod.js"`처럼 이름을 맞춘다.
- `export default`는 모듈당 하나다. `import anyName from "./mod.js"`처럼 중괄호 없이 이름을 직접 붙인다.
- 이름 바꾸기는 양쪽 모두 된다: `export { name as squareName }`, `import { draw as drawSquare }`.
- `import * as Mod from "./mod.js"`는 모든 내보내기를 속성으로 가진 모듈 객체를 준다.

## 순서
1. 브라우저는 `<script type="module">`을 만나면 `defer` 속성을 붙인 것처럼 다룬다.
2. 정적 `import` 문은 보통 파일 맨 위에 모아 두어, 이 파일이 무엇에 기대는지 먼저 밝힌다.
3. 동적 `import()`는 코드가 그 줄에 도달했을 때 모듈을 불러오고, 결과를 Promise로 넘긴다. 그래서 `await import(...)`나 `.then((module) => ...)`으로 받는다.

정적 import는 파일 맨 위에서 의존을 한눈에 보여 주고, 동적 import는 처음에 필요 없는 모듈을 늦게 불러와 초기 로딩을 가볍게 하려고 쓴다.

## 다시 내보내기
`export * from "./a.js"`나 `export { name } from "./a.js"`로 여러 하위 모듈을 한 파일에 모을 수 있다. 다만 이렇게 다시 내보낸 이름은 그 파일 안에서 직접 쓸 수 없다.

## 주의
- `export`를 함수 안에 쓰면 문법 오류다.
- 두 모듈에서 같은 이름을 가져오면 SyntaxError가 나므로 `as`로 바꾼다.
- 네이티브 브라우저 모듈에서는 경로의 파일 확장자를 생략할 수 없다.', '## 설계 의도
모듈은 파일마다 스코프를 따로 가지고, 가져온 기능은 그 스크립트 안에서만 보인다. 전역 객체에 이름을 붙이던 방식과 달리 의존이 `import` 문에 드러나므로 이름 충돌과 숨은 의존이 줄어든다. 모듈이 자동으로 엄격 모드로 실행되는 것도 같은 방향의 선택이다.

## 대가
모듈 안의 이름은 전역에 없으므로 브라우저 콘솔에서 바로 꺼내 볼 수 없다. 또 HTML을 `file://`로 열면 CORS 오류가 나서 로컬 웹 서버가 필요하다.

## 다른 선택지
- 이름 있는 내보내기와 기본 내보내기: 여러 기능을 내놓는 유틸 파일은 이름 있는 내보내기가 맞고, 파일이 대표 기능 하나만 가질 때 기본 내보내기를 쓰는 편이 읽기 쉽다.
- 정적 import와 동적 `import()`: 화면 첫 렌더에 꼭 필요한 모듈은 정적으로, 특정 동작 뒤에만 쓰는 무거운 모듈은 동적으로 불러온다.
- 다시 내보내기(`export * from`): 여러 하위 모듈을 한 진입 파일로 묶어 공개 범위를 정리한다. 다만 그 파일 안에서는 다시 내보낸 이름을 쓸 수 없다.

## 위험
AI가 여러 파일에서 같은 이름의 함수를 한 파일로 가져오게 만들면 이름 충돌로 SyntaxError가 난다. 가져오는 쪽에서 `as`로 역할이 드러나는 이름을 붙인다.',
 '// api/user.js : 이름 있는 내보내기와 기본 내보내기
const BASE = "/api/users";

export const PAGE_SIZE = 20;

export function userUrl(id) {
  return `${BASE}/${id}`;
}

export default async function fetchUser(id) {
  const res = await fetch(userUrl(id));
  if (!res.ok) throw new Error("사용자 조회 실패: " + res.status);
  return res.json();
}

// views/profile.js : 가져오기, 이름 바꾸기, 모듈 객체, 동적 import
import fetchUser, { PAGE_SIZE as size, userUrl } from "../api/user.js";
import * as userApi from "../api/user.js";

export async function showProfile(id) {
  console.log(userUrl(id), size);
  console.log(userApi.PAGE_SIZE === size); // true
  return fetchUser(id);
}

export async function openChart(el) {
  // 차트 모듈은 버튼을 눌렀을 때만 불러온다
  const chart = await import("./chart.js");
  chart.draw(el);
}',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/JavaScript/Guide/Modules'),

-- data/seed/concepts/javascript/event-loop.md
('이벤트 루프와 마이크로태스크', 'javascript', 'SENIOR',
 '이벤트 루프는 태스크 큐에 쌓인 작업(스크립트, 이벤트 콜백, `setTimeout` 콜백)을 차례로 실행하고, 각 태스크가 끝나 스택이 비면 Promise 콜백 같은 마이크로태스크를 모두 먼저 처리한다. 비동기 코드의 실행 순서를 이해하려면 이 구분이 필요하다.',
 '이벤트 루프는 은행 창구 직원이에요. 번호표 손님(태스크)을 한 명씩 받는데, 손님 한 명이 끝날 때마다 "급한 짧은 일(마이크로태스크)" 목록을 먼저 다 처리해요.', '이벤트 루프는 태스크 큐(`setTimeout` 콜백, 이벤트 처리기)에서 하나씩 실행하고, 스택이 빌 때마다 마이크로태스크 큐(Promise `then`, `queueMicrotask`)를 비운다.', '마이크로태스크는 태스크 사이에 끼어드는 짧은 작업으로 실행 순서를 일관되게 맞추고 작업을 모으게 해 준다. 대신 큐가 빌 때까지 다음 태스크를 막으므로 남용하면 루프가 멈춘다.',
 '## 핵심
- 태스크는 스크립트 실행, 이벤트 발생, `setTimeout`·`setInterval` 시간 도래 때 태스크 큐에 들어간다.
- 마이크로태스크는 실행 컨텍스트 스택이 비었을 때, 다음 태스크보다 먼저 실행된다.
- Promise의 `then`·`catch` 콜백과 `MutationObserver` 콜백은 마이크로태스크로 실행된다. `queueMicrotask(fn)`으로 직접 넣을 수도 있다.
- 마이크로태스크가 다른 마이크로태스크를 넣으면, 그것도 다음 태스크 전에 같은 순회에서 처리된다.

## 주의
- `setTimeout(fn, 0)`이 Promise 콜백보다 먼저 실행된다고 생각하면 안 된다. 마이크로태스크가 먼저다.
- 마이크로태스크 안에서 마이크로태스크를 계속 넣으면 큐가 비지 않아 이벤트 루프가 다음 태스크로 넘어가지 못한다.
- 함수 안에서 `queueMicrotask`를 불러도 그 함수가 끝난 직후가 아니라 스택 전체가 빌 때 실행된다.',
 '은행 창구를 떠올려 보세요. 손님은 번호표를 뽑고 줄을 서요. 이 줄이 태스크 큐예요. 창구 직원(이벤트 루프)은 손님을 한 명씩 처리하는데, 한 명을 끝낼 때마다 옆에 붙은 "급한 메모" 묶음을 먼저 다 처리하고 다음 손님을 불러요. 이 급한 메모가 마이크로태스크예요.

그래서 `setTimeout(..., 0)`으로 "0초 뒤에 해 줘"라고 해도, 이미 붙어 있는 급한 메모(Promise 콜백)가 먼저 처리돼요.

## 용어
- 태스크: 큐에서 차례를 기다리는 큰 작업 (스크립트 실행, 클릭 처리, 타이머 콜백)
- 마이크로태스크: 지금 작업이 끝나자마자 처리하는 짧은 작업 (Promise의 `then` 콜백 등)
- 큐: 먼저 들어온 것부터 꺼내는 대기 줄
- 실행 컨텍스트 스택: 지금 실행 중인 함수들이 쌓인 곳. 이게 비어야 다음 일을 꺼내요

## 언제 보게 되나
AI가 쓴 코드의 `await`, `.then()`, `setTimeout` 출력 순서가 예상과 다를 때 이 개념이 필요해요. 콘솔 로그 순서가 이상하면 어느 것이 태스크이고 어느 것이 마이크로태스크인지 나눠 보세요.', '## 핵심
- 태스크 큐는 들어온 순서대로 처리된다. 루프의 한 주기가 시작될 때 이미 큐에 있던 태스크만 그 주기에 실행된다.
- 마이크로태스크 큐는 각 태스크가 끝나고 다른 JavaScript 코드가 실행되지 않을 때 처리된다. 한 주기 안에서 여러 번 처리될 수 있다.
- `queueMicrotask(callback)`의 콜백은 매개변수를 받지 않고 반환값도 없다. `Window`와 `Worker`에서 쓸 수 있다.
- `queueMicrotask` 콜백에서 던진 예외는 거부된 Promise가 아니라 일반 예외로 보고된다.

## 순서
```js
console.log("1 시작");
setTimeout(() => console.log("4 타임아웃"), 0);
queueMicrotask(() => console.log("3 마이크로태스크"));
console.log("2 끝");
```
1. 스크립트 자체가 태스크로 실행되며 "1 시작", "2 끝"을 찍는다.
2. 스크립트가 끝나 스택이 비면 마이크로태스크 큐를 비운다: "3 마이크로태스크".
3. 다음 주기에 타이머 태스크가 실행된다: "4 타임아웃".

이 순서인 이유는 마이크로태스크 처리가 "현재 태스크가 끝난 직후, 다음 태스크 전"에 묶여 있기 때문이다.

## 주의
- 마이크로태스크에서 `queueMicrotask`를 재귀로 부르면 다음 태스크로 영영 넘어가지 못할 수 있다.', '## 설계 의도
마이크로태스크는 현재 작업이 끝난 직후, 다른 이벤트 처리나 타이머보다 먼저 실행할 짧은 작업을 위한 큐다. 태스크와 나눈 덕분에 Promise 콜백은 항상 같은 시점에 실행되고, 프레임워크는 같은 주기의 여러 변경을 모아 한 번에 처리할 수 있다.

## 쓰는 경우
- 실행 순서 맞추기: 캐시가 있으면 동기로, 없으면 `fetch` Promise로 처리하는 함수는 호출 조건에 따라 이벤트 순서가 달라진다. 동기 분기를 `queueMicrotask`로 감싸면 두 분기 모두 마이크로태스크에서 끝나 순서가 같아진다.
- 작업 모으기: 같은 주기에 여러 번 호출된 메시지를 배열에 쌓고, 첫 호출 때만 마이크로태스크를 예약해 한 번에 보낸다.

## 다른 선택지
- 빈 Promise를 만들어 `then`으로 흉내 내기: 동작은 비슷하지만 Promise 생성·정리 비용이 들고, 예외가 거부된 Promise로 감싸진다. `queueMicrotask`는 그 부담이 없다.
- `setTimeout`: 다음 태스크로 미뤄도 될 때 쓴다.

## 위험
대부분의 앱 코드는 마이크로태스크를 직접 다룰 일이 없고, 다른 방법이 없거나 라이브러리를 만들 때 쓰는 도구다. 마이크로태스크가 계속 마이크로태스크를 추가하면 큐가 비지 않아 이벤트 루프가 그 처리에서 벗어나지 못한다.',
 'function log(msg) {
  console.log(msg);
}

// 같은 주기의 여러 호출을 마이크로태스크 하나로 모아 보낸다
const pending = [];
function sendMessage(message) {
  pending.push(message);
  if (pending.length === 1) {
    queueMicrotask(() => {
      const batch = JSON.stringify(pending.splice(0));
      log("6 보냄: " + batch);
    });
  }
}

function doWork() {
  queueMicrotask(() => log("5 doWork가 넣은 마이크로태스크"));
  log("2 doWork 실행");
}

log("1 주 프로그램 시작");
setTimeout(() => log("7 타임아웃 태스크"), 0);
Promise.resolve().then(() => log("4 Promise then"));
doWork();
sendMessage("a");
sendMessage("b"); // 이미 예약되어 있으니 배열에만 쌓인다
log("3 주 프로그램 끝");

// 출력 순서
// 1 주 프로그램 시작
// 2 doWork 실행
// 3 주 프로그램 끝
// 4 Promise then
// 5 doWork가 넣은 마이크로태스크
// 6 보냄: ["a","b"]
// 7 타임아웃 태스크',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/API/HTML_DOM_API/Microtask_guide'),

-- data/seed/concepts/javascript/optional-chaining-nullish.md
('옵셔널 체이닝과 널 병합 (?.·??)', 'javascript', 'BEGINNER',
 '옵셔널 체이닝 `?.`은 앞의 값이 `null`이나 `undefined`이면 오류 대신 `undefined`를 돌려주고, 널 병합 `??`는 그 결과가 비었을 때 기본값을 준다. 아직 안 온 데이터를 다룰 때 쓴다.',
 '`?.`는 "있으면 열어 보고, 없으면 그냥 넘어가요"라는 뜻의 조심스러운 점(.)이에요. `??`는 결과가 비었을 때 대신 쓸 값을 정해 줘요.', '`a?.b`, `a?.[key]`, `a?.()`는 `a`가 `null`·`undefined`이면 나머지를 평가하지 않고 `undefined`를 반환한다. `??`는 왼쪽이 `null`·`undefined`일 때 오른쪽 값을 쓴다.', '`?.`은 `null` 검사 분기를 식 하나로 줄여 주지만, 값이 없어야 할 곳에서도 조용히 `undefined`를 만들어 오류를 뒤로 미룬다. 어디까지가 정말 없어도 되는 값인지 정하고 써야 한다.',
 '## 핵심
- `obj?.prop`은 `obj`가 `null` 또는 `undefined`이면 TypeError 없이 `undefined`가 된다.
- 앞이 비어 있으면 뒤쪽 식은 아예 평가하지 않는다(단락 평가). `obj?.[x++]`에서 `obj`가 없으면 `x`는 늘지 않는다.
- 대괄호 접근 `arr?.[0]`, 함수 호출 `onError?.(msg)`에도 쓸 수 있다.
- `customer?.city ?? "알 수 없음"`처럼 `??`와 함께 써서 값이 없을 때 보여 줄 기본값을 정한다.

## 주의
- 할당문 왼쪽에는 쓸 수 없다. `obj?.name = "a"`는 SyntaxError다.
- `fn?.()`은 속성이 없을 때만 넘어간다. 속성은 있는데 함수가 아니면 여전히 TypeError가 난다.
- 선언되지 않은 변수 앞에는 쓸 수 없다. 선언은 되어 있고 값이 `undefined`인 변수에는 쓸 수 있다.
- `||`는 `0`이나 빈 문자열도 기본값으로 바꾸지만 `??`는 `null`·`undefined`일 때만 바꾼다. 개수 0을 그대로 보여 줘야 하면 `??`를 쓴다.',
 '친구 집에 택배를 가지러 갔다고 생각해 보세요. 보통의 점(`.`)은 집이 없어도 문을 열려다 넘어져서 프로그램이 멈춰요. `?.`는 "집이 있으면 문을 열고, 없으면 그냥 빈손으로 돌아와요"라는 조심스러운 방법이에요. 빈손은 `undefined`라는 값으로 돌아와요.

`??`는 빈손으로 돌아왔을 때 대신 쓸 물건을 정해 두는 거예요. `user?.name ?? "손님"`이라고 쓰면 이름이 없을 때 "손님"이 화면에 나와요.

## 용어
- `null`: "값이 비어 있다"고 일부러 넣어 둔 값
- `undefined`: 아직 값이 정해지지 않았다는 뜻의 값
- 단락 평가: 앞에서 결과가 정해지면 뒤쪽 코드는 실행하지 않는 것
- TypeError: 없는 것의 속성을 읽으려 할 때 나는 대표적인 오류

## 언제 보게 되나
서버에서 데이터를 가져오는 화면은 응답이 오기 전에 먼저 그려질 때가 많아요. 그래서 AI가 쓴 템플릿에 `{{ user?.profile?.nickname ?? "불러오는 중" }}` 같은 코드가 자주 나와요. 데이터가 오기 전 잠깐 비어 있는 순간에도 화면이 깨지지 않게 하려는 거예요.', '## 핵심
- 세 가지 모양이 있다: 속성 `a?.b`, 계산된 속성·배열 `a?.[expr]`, 호출 `a?.(args)`.
- `a?.b`는 개념상 `a === null || a === undefined ? undefined : a.b`와 같다. 다만 실제로 임시 변수를 만들지는 않는다.
- 여러 단계를 이어 쓸 수 있다: `order.customer?.address?.city`.
- 콜백이 선택 사항일 때 `if (onError) onError(msg)` 대신 `onError?.(msg)`로 쓸 수 있다.

## 순서
1. `?.` 왼쪽 식을 평가한다.
2. 그 값이 `null`이나 `undefined`이면 거기서 멈추고 전체 결과를 `undefined`로 한다. 오른쪽의 대괄호 안 식이나 함수 인자는 평가하지 않는다.
3. 아니면 평소처럼 속성을 읽거나 함수를 호출한다.
4. 그 결과를 `??`가 받아, `null`·`undefined`이면 오른쪽 기본값으로 바꾼다.

멈추는 지점이 왼쪽 검사 직후이기 때문에 `obj?.[x++]`처럼 부수 효과가 있는 식은 `obj`가 없으면 실행되지 않는다.

## 주의
- `obj?.a = 1`은 SyntaxError다. 쓰기 전에는 `if (obj)`로 확인한다.
- `api.save?.()`는 `save`가 없을 때만 넘어간다. `api` 자체가 비어 있을 수 있으면 `api?.save?.()`로 쓴다.
- `count || 10`은 `count`가 `0`이어도 10이 된다. 0을 살려야 하면 `count ?? 10`을 쓴다.', '## 설계 의도
`?.`은 `null`·`undefined` 확인과 접근을 한 연산자로 묶어, 중간 값이 비어 있을 수 있는 경로를 짧게 쓰게 한다. 왼쪽이 비면 나머지 식 전체를 건너뛰므로 확인 코드와 같은 의미를 유지한다.

## 대가
값이 없어서는 안 되는 곳에 `?.`을 붙이면 오류가 나야 할 지점에서 `undefined`가 조용히 흘러간다. 문제는 훨씬 뒤에서 엉뚱한 화면이나 잘못된 요청으로 드러난다. 또 `fn?.()`은 함수가 아닌 값까지 막아 주지는 않는다.

## 다른 선택지
- 명시적 확인(`if (!user) return`): 값이 없을 때 해야 할 일이 따로 있으면 분기가 의도를 더 잘 드러낸다.
- `?.` 뒤에 `??`: 비었을 때 보여 줄 값이 정해져 있으면 둘을 묶어 한 식으로 끝낸다.

## 위험
AI 코드는 모든 점을 `?.`으로 바꾸는 경향이 있다. 로그인한 사용자의 `id`처럼 반드시 있어야 하는 값까지 `?.`로 감싸면, 그 값이 빠진 버그를 테스트에서 놓친다. 비어 있어도 되는 경로에만 쓴다.',
 'function shippingLabel(order) {
  // address가 없으면 city를 읽지 않고 undefined, 그다음 ??가 기본값을 준다
  const city = order.customer?.address?.city ?? "주소 미입력";
  const firstItem = order.items?.[0]?.name ?? "상품 없음";
  return `${city} / ${firstItem}`;
}

function save(data, { onSuccess, onError } = {}) {
  try {
    if (!data?.title) throw new Error("제목이 비었습니다");
    onSuccess?.(data.title); // 콜백이 없으면 호출을 건너뛴다
  } catch (err) {
    onError?.(err.message);
  }
}

const stock = 0;
console.log(stock || 10); // 10 : 0도 비었다고 보고 바꿔 버린다
console.log(stock ?? 10); // 0  : null·undefined일 때만 바꾼다

console.log(shippingLabel({ customer: null, items: [] }));
console.log(shippingLabel({ customer: { address: { city: "서울" } }, items: [{ name: "책" }] }));
save({ title: "메모" }, { onSuccess: (t) => console.log("저장:", t) });
save(null, { onError: (m) => console.log("실패:", m) });
save({ title: "콜백 없음" });',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Operators/Optional_chaining'),

-- data/seed/concepts/javascript/this-arrow-function.md
('this와 화살표 함수', 'javascript', 'JUNIOR',
 '일반 함수의 `this`는 함수를 어떻게 호출했는지로 정해지고, 화살표 함수는 자기 `this`가 없어 둘러싼 스코프의 `this`를 그대로 쓴다. 콜백에서 바깥 `this`를 유지하려고 화살표 함수를 쓴다.',
 '`this`는 "지금 이 일을 시킨 주인"을 가리키는 말이에요. 일반 함수는 부를 때마다 주인이 바뀌고, 화살표 함수는 태어난 곳의 주인을 계속 따라가요.', '일반 함수의 `this`는 호출 방식(`obj.f()`, `f.call(x)`, 일반 호출)으로 정해지고, 화살표 함수는 렉시컬 `this`를 쓰며 `bind`·`new`·`arguments`를 지원하지 않는다.', '화살표 함수는 `this`·`arguments` 바인딩을 없애 콜백에서 바깥 문맥을 잃는 문제를 풀었다. 대신 메서드·생성자·제너레이터로는 쓸 수 없고, 클래스 필드로 쓰면 인스턴스마다 함수가 새로 생긴다.',
 '## 핵심
- `obj.method()`처럼 메서드로 부르면 일반 함수의 `this`는 `obj`다. 그냥 함수로 부르면 객체를 가리키지 않는다.
- 화살표 함수는 자체 `this`, `arguments`, `super`가 없다. 정의된 위치의 바깥 `this`를 쓴다.
- 화살표 함수의 `this`는 `call`, `apply`, `bind`로 바꿀 수 없다.
- 표현식 본문은 결과를 바로 반환하고, 블록 본문 `{ }`은 `return`이 필요하다. 객체를 바로 반환하려면 `() => ({ id: 1 })`처럼 괄호로 감싼다.

## 주의
- 객체 메서드를 화살표 함수로 정의하면 `this`가 그 객체가 아니다. 메서드는 일반 함수(메서드 단축 문법)로 쓴다.
- 화살표 함수는 생성자로 쓸 수 없다. `new`로 부르면 TypeError가 난다.
- `callback || () => {}`는 SyntaxError다. `callback || (() => {})`처럼 괄호로 묶는다.',
 '회사에서 "이거 처리해 주세요"라는 쪽지를 받았다고 해 볼게요. 일반 함수는 쪽지를 누가 건넸는지에 따라 "주인(`this`)"이 달라져요. 팀장이 건네면 팀장 일, 동료가 건네면 동료 일이 되는 거죠.

화살표 함수는 자기만의 주인이 없어요. 대신 자기가 만들어진 자리의 주인을 그대로 따라가요. 그래서 `setTimeout` 같은 곳에 넘겨도 원래 주인을 잃지 않아요.

## 용어
- `this`: 함수 안에서 "지금 이 함수를 부른 대상"을 가리키는 특별한 이름
- 화살표 함수: `(a) => a + 1`처럼 `=>`로 쓰는 짧은 함수
- 콜백: 다른 함수에 넘겨서 나중에 불리게 하는 함수
- 메서드: 객체의 속성으로 들어 있는 함수

## 언제 보게 되나
AI가 쓴 코드에는 `items.map((i) => i.id)`, `setTimeout(() => { ... }, 300)`처럼 화살표 함수가 아주 많아요. Vue `<script setup>`에서는 `this`를 거의 쓰지 않지만, 옛 방식인 옵션 API나 클래스 코드를 보면 `this` 때문에 헷갈리는 일이 생겨요.', '## 핵심
- 매개변수가 하나이고 단순한 이름이면 괄호를 생략할 수 있다. 없거나 여럿이거나, 기본값·구조 분해·나머지 매개변수가 있으면 괄호가 필요하다.
- 화살표 함수 안의 `arguments`는 둘러싼 일반 함수의 인수를 가리킨다. 보통은 `...args`(나머지 매개변수)를 쓴다.
- 화살표 함수에는 `prototype` 속성이 없고 `new.target`도 쓸 수 없다.
- `async (x) => { ... }`처럼 비동기 화살표 함수를 만들 수 있다.

## 순서
일반 함수 메서드 안에서 콜백을 넘길 때 `this`는 이렇게 흐른다.
1. `counter.start()`로 메서드를 부르면 `start` 안의 `this`는 `counter`다.
2. 안에서 `setTimeout(function () { this.count++ })`처럼 일반 함수를 넘기면, 그 함수는 나중에 일반 호출되어 `this`가 `counter`가 아니다.
3. 대신 `setTimeout(() => { this.count++ })`로 넘기면 화살표 함수가 1번의 `this`를 그대로 쓴다.

화살표 함수는 호출될 때가 아니라 정의된 위치에서 `this`를 가져오기 때문에, 누가 나중에 부르든 결과가 같다.

## 주의
- 객체 리터럴의 메서드나 `Object.defineProperty`의 getter를 화살표 함수로 쓰면 `this`가 객체를 가리키지 않는다.
- 매개변수 목록과 `=>` 사이에서 줄을 바꾸면 SyntaxError다.
- `() => { foo: 1 }`은 블록으로 읽혀 `undefined`를 반환한다.', '## 설계 의도
화살표 함수는 짧은 문법과 함께 `this`·`arguments`·`super` 바인딩을 갖지 않는 쪽을 택했다. 그래서 바깥 메서드 안에서 만든 콜백이 별도 조치 없이 바깥 `this`를 쓴다. 그 대가로 메서드, 생성자, 제너레이터로는 쓸 수 없다.

## 다른 선택지
- 메서드: 객체·클래스의 메서드는 일반 메서드 문법으로 쓴다. 호출한 객체가 `this`가 된다.
- 클래스 필드 화살표 함수(`handleClick = () => {}`): 메서드를 떼어 넘겨도 `this`가 인스턴스에 고정된다. 다만 필드는 프로토타입이 아니라 인스턴스에 생기므로 인스턴스마다 함수와 클로저가 새로 만들어져 메모리를 더 쓴다.
- `bind`: 일반 함수의 `this`를 고정해야 할 때 쓴다. 화살표 함수에는 효과가 없다.

## 위험
AI 코드가 객체 리터럴 메서드를 화살표 함수로 바꿔 쓰면 `this.x`가 `undefined`가 되는 버그가 생긴다. 반대로 콜백을 일반 함수로 바꾸면 바깥 `this`를 잃는다. 리팩터링 때 함수 모양을 바꾸면 `this`를 쓰는 곳을 함께 확인한다.',
 'const timer = {
  count: 0,
  // 메서드는 일반 함수 문법: this는 timer
  startWithArrow() {
    setTimeout(() => {
      this.count += 1; // 화살표 함수는 바깥(startWithArrow)의 this를 쓴다
      console.log("arrow:", this.count); // 1
    }, 10);
  },
  startWithFunction() {
    setTimeout(function () {
      // 일반 함수로 나중에 불리므로 this가 timer가 아니다
      console.log("function:", this === timer); // false
    }, 10);
  },
  // 이렇게 쓰면 안 된다: 화살표 함수 메서드의 this는 timer가 아니다
  badReset: () => {
    return typeof this;
  },
};

timer.startWithArrow();
timer.startWithFunction();
console.log(timer.badReset());

// 객체를 바로 반환할 때는 괄호로 감싼다
const toOption = (user) => ({ value: user.id, label: user.name });
console.log(toOption({ id: 1, name: "민지" }));

// 클래스 필드 화살표 함수: 떼어 넘겨도 this가 인스턴스에 고정된다
class Clicker {
  clicks = 0;
  handle = () => {
    this.clicks += 1;
    return this.clicks;
  };
}
const c = new Clicker();
const { handle } = c;
console.log(handle(), handle()); // 1 2

// new로 부르면 오류: TypeError (화살표 함수는 생성자가 아니다)
// const Bad = () => {}; new Bad();',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Functions/Arrow_functions'),

-- data/seed/concepts/javascript/web-storage.md
('Web Storage (localStorage·sessionStorage)', 'javascript', 'BEGINNER',
 'Web Storage는 브라우저에 키·값 문자열을 저장하는 API다. `localStorage`는 브라우저를 다시 열어도 남고, `sessionStorage`는 그 탭의 페이지 세션 동안만 남는다. 테마·필터 같은 작은 화면 설정을 기억할 때 쓴다.',
 'Web Storage는 브라우저 안에 있는 작은 메모장이에요. `localStorage`는 창을 닫아도 남는 메모, `sessionStorage`는 탭을 닫을 때까지만 남는 메모예요.', '`localStorage`·`sessionStorage`의 `setItem`·`getItem`·`removeItem`·`clear`로 출처별 문자열 키·값을 다루고, 다른 문서의 변경은 `storage` 이벤트로 받는다.', '서버 없이 브라우저에 작은 상태를 남기는 단순한 키·값 저장소다. 대신 값은 문자열뿐이고, 같은 출처의 모든 스크립트가 읽을 수 있어 비밀 값을 두기에는 맞지 않는다.',
 '## 핵심
- 키와 값은 항상 문자열이다. 객체·배열은 `JSON.stringify()`로 바꿔 넣고 `JSON.parse()`로 되살린다.
- `setItem(key, value)`로 넣거나 고치고, `getItem(key)`로 읽고, `removeItem(key)`로 지우고, `clear()`로 그 출처의 저장소를 비운다.
- 저장소는 출처(origin)마다 따로다. 다른 출처의 페이지는 같은 저장소를 읽을 수 없다.
- `localStorage`는 같은 출처의 모든 탭이 함께 쓰고, `sessionStorage`는 한 탭 안에서만 공유된다.

## 주의
- `localStorage.theme = "dark"`처럼 속성으로도 쓸 수 있지만, 내장 메서드 이름과 부딪히지 않게 항상 `setItem`·`getItem`을 쓴다.
- `window.localStorage`가 있어도 쓸 수 있다는 보장은 없다. 어떤 브라우저의 사생활 보호 모드는 용량이 0인 저장소를 준다. `try`로 감싸 확인한다.
- 같은 출처의 JavaScript는 모두 이 저장소를 읽을 수 있다. XSS로 스크립트가 실행되면 저장된 로그인 토큰도 읽히므로, 토큰은 여기 두지 않는 편이 안전하다.',
 '브라우저 안에 출처(사이트 주소)마다 메모장이 하나씩 있다고 생각해 보세요. 메모장에는 "제목: 내용" 모양으로 글자만 적을 수 있어요. `localStorage`는 브라우저를 껐다 켜도 남는 메모장이고, `sessionStorage`는 그 탭을 닫으면 사라지는 메모장이에요.

다른 사이트는 내 사이트의 메모장을 볼 수 없어요. 하지만 내 사이트에서 돌아가는 스크립트는 누구든 읽을 수 있어요. 그래서 비밀번호나 로그인 토큰 같은 중요한 값은 적지 않는 게 좋아요.

## 용어
- 출처 (origin): 사이트를 구분하는 주소 단위. 출처가 다르면 저장소도 달라요
- 키·값: 이름(키)과 내용(값)의 쌍. 둘 다 글자로 저장돼요
- JSON: 객체를 글자로 바꿔 적는 형식. 객체를 저장할 때 써요
- XSS: 남의 사이트에 몰래 스크립트를 심는 공격

## 언제 보게 되나
AI가 만든 Vue 앱에서 다크 모드, 최근 본 목록, 마지막으로 고른 탭을 기억하는 코드에 자주 나와요. Pinia 스토어에서 `localStorage.getItem("theme")`으로 처음 값을 읽어 오는 모습이 흔해요.', '## 핵심
- `setItem`은 없으면 만들고 있으면 고친다. `getItem`은 키 하나로 값을 돌려준다.
- 정수 키도 문자열로 바뀌어 저장된다. 숫자·불리언을 넣으면 꺼낼 때 문자열이므로 다시 변환한다.
- 꺼낸 값을 `JSON.parse`로 만든 객체는 사본이라, 고쳐도 저장된 원본은 그대로다. 바꾼 뒤 다시 `setItem`해야 한다.
- `length`로 비었는지 확인할 수 있다.

## 순서
1. 처음 쓰기 전에 `try` 블록에서 시험용 키를 `setItem`하고 `removeItem`해 사용 가능 여부를 본다.
2. 읽을 때는 `getItem` 결과를 `JSON.parse`로 되살린다.
3. 바꿀 때는 객체를 고친 뒤 `JSON.stringify`로 다시 넣는다.
4. 다른 탭에서 같은 값을 바꾸면 그 탭이 아닌 다른 문서들에 `storage` 이벤트가 온다. 이벤트의 `key`, `oldValue`, `newValue`, `url`, `storageArea`로 무엇이 바뀌었는지 안다.

1번을 먼저 하는 이유는 저장소 객체가 있어도 막혀 있거나 꽉 차 있을 수 있기 때문이다. 꽉 찼을 때는 `QuotaExceededError`가 난다.

## 주의
- `storage` 이벤트는 값을 바꾼 그 페이지에서는 발생하지 않는다. 같은 탭의 화면 갱신은 직접 처리한다.
- 속성 접근(`localStorage.key = ...`)은 `clear`, `getItem` 같은 내장 이름과 충돌할 수 있다.', '## 설계 의도
Web Storage는 출처마다 분리된 문자열 키·값 저장소 두 개를 준다. 하나는 브라우저를 다시 열어도 남고, 하나는 페이지 세션 동안만 남는다. 객체처럼 쓰는 단순한 API를 얻는 대신, 타입과 구조는 개발자가 `JSON` 변환으로 직접 책임진다.

## 대가
같은 출처의 모든 스크립트가 같은 저장소를 읽으므로 페이지에 XSS가 생기면 저장된 값도 함께 노출된다. 또 브라우저가 저장소를 꺼 두거나 사생활 보호 모드에서 용량 0을 주는 경우가 있어, 항상 쓸 수 있다고 가정할 수 없다.

## 다른 선택지
- `sessionStorage`: 탭이 닫히면 사라져도 되는 입력 중 상태에 맞다. 다른 탭과 섞이지 않는다.
- `localStorage`: 테마처럼 모든 탭이 같이 보는 설정에 맞다. 탭 사이 동기화는 `storage` 이벤트로 한다.
- 로그인 토큰은 스크립트가 읽을 수 없는 HttpOnly 쿠키에 두는 방식이 흔히 권장된다.

## 위험
신뢰할 수 없는 입력을 키로 써서 속성 접근으로 저장하면 내장 메서드를 덮거나 프로토타입 상속으로 예상 밖의 값을 읽을 수 있다. 메서드 API만 쓴다.',
 '// 저장소를 쓸 수 있는지 먼저 확인한다
function storageAvailable(type) {
  try {
    const storage = window[type];
    const probe = "__storage_test__";
    storage.setItem(probe, probe);
    storage.removeItem(probe);
    return true;
  } catch (e) {
    return false;
  }
}

const KEY = "vibenote.settings";
const defaults = { theme: "light", pageSize: 20 };

export function loadSettings() {
  if (!storageAvailable("localStorage")) return { ...defaults };
  const raw = localStorage.getItem(KEY); // 없으면 null
  if (raw === null) return { ...defaults };
  try {
    return { ...defaults, ...JSON.parse(raw) };
  } catch {
    return { ...defaults }; // 깨진 값이면 기본값으로
  }
}

export function saveSettings(settings) {
  if (!storageAvailable("localStorage")) return;
  localStorage.setItem(KEY, JSON.stringify(settings)); // 문자열로 바꿔 넣는다
}

// 다른 탭에서 설정을 바꾸면 이 탭에 알림이 온다 (바꾼 탭에는 오지 않는다)
window.addEventListener("storage", (event) => {
  if (event.key !== KEY) return;
  console.log("다른 탭에서 바뀜:", event.oldValue, "→", event.newValue);
});

// 탭을 닫으면 사라져도 되는 값은 sessionStorage에
sessionStorage.setItem("draft.title", "작성 중인 제목");
console.log(sessionStorage.getItem("draft.title"));',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/API/Web_Storage_API/Using_the_Web_Storage_API'),

-- ───────────── tooling ─────────────

-- data/seed/concepts/tooling/docker-compose.md
('Docker Compose 서비스 정의', 'tooling', 'JUNIOR',
 'Docker Compose의 `services`는 앱을 이루는 각 구성 요소(DB, 백엔드, 프론트엔드)를 이미지와 실행 설정으로 정의하는 곳이다. 파일 하나로 여러 컨테이너를 같은 설정으로 함께 띄운다.',
 'Docker Compose 서비스 정의는 "DB 하나, 백엔드 하나, 프론트 하나를 이렇게 띄워 줘"라고 적어 두는 주문서예요. 명령 한 번으로 여러 프로그램을 함께 켜고 끌 수 있어요.', '`services:` 아래 서비스마다 `image`·`build`·`ports`·`environment`·`volumes`·`depends_on`·`restart` 등을 적는다. 서비스는 기본 네트워크에서 서비스 이름으로 통신하고, `depends_on`이 시작 순서를 정한다.', 'Compose는 서비스를 컨테이너 구현과 분리된 추상 정의로 다뤄, 같은 정의로 여러 컨테이너를 똑같이 만들 수 있게 한다. 그 대가로 `container_name` 같은 개별 고정값은 확장성을 깎는다.',
 '## 핵심
- 서비스 하나는 이미지와 실행 인자로 정의되고, 그 서비스의 컨테이너는 모두 같은 설정으로 만들어진다.
- `image`로 이미지를 지정하거나 `build`로 이미지를 빌드할 방법을 적는다.
- 네트워크를 따로 설정하지 않으면 서비스끼리 `default` 네트워크에서 **서비스 이름**으로 서로를 찾는다(예: `db:3306`).
- `depends_on`은 서비스의 시작 순서를 정한다. `condition: service_healthy`를 쓰면 상대 서비스가 건강 상태가 된 뒤를 기다린다.

## 주의
- 컨테이너 안에서 `localhost`는 자기 자신이다. 백엔드가 DB에 붙을 때는 `localhost`가 아니라 서비스 이름을 쓴다.
- `container_name`을 지정하면 그 서비스를 컨테이너 둘 이상으로 늘릴 수 없다.
- 비밀번호를 compose 파일에 직접 적고 커밋하지 않는다. 값은 `.env`나 환경 변수로 넘기고 `.env`는 git에서 제외한다.',
 'Docker Compose는 식당 주문서와 비슷해요. "DB는 MySQL로, 백엔드는 내 코드로 빌드해서, 프론트는 nginx로" 하고 한 장에 적어 두면, `docker compose up` 한 번에 전부 준비돼요. 주문서의 각 항목을 서비스라고 불러요. 서비스끼리는 이름으로 서로를 찾아요. 그래서 백엔드 설정에 DB 주소를 `db`라고 적으면 같은 주문서의 DB 서비스로 연결돼요. 팀원이 MySQL을 직접 설치하지 않고도 같은 개발 환경을 쓰고 싶을 때 자주 보게 돼요.

## 용어
- 서비스: Compose 파일에 적은 구성 요소 하나예요. 실제로는 컨테이너로 실행돼요.
- 이미지: 컨테이너를 만드는 틀이에요. `mysql:8.0`처럼 이름과 태그로 적어요.
- 볼륨: 컨테이너를 지워도 데이터가 남도록 따로 두는 저장 공간이에요.', '## 서비스에 자주 적는 속성
- `image` 또는 `build`: 무엇으로 컨테이너를 만들지. `build`는 선택 항목이다.
- `ports`: `"8080:8080"`처럼 호스트와 컨테이너 포트를 잇는다. 따옴표로 감싼 형태가 예제에 자주 쓰인다.
- `environment`: `KEY: value` 매핑이나 `- KEY=value` 목록으로 적는다.
- `volumes`: `data:/var/lib/mysql`처럼 이름 있는 볼륨을 연결한다. 예제에서는 맨 아래 최상위 `volumes:`에 그 이름을 선언한다.
- `restart`: `no`(기본, 재시작 안 함), `always`, `on-failure[:최대 재시도]`, `unless-stopped`.

## 시작 순서
1. `depends_on`에 적힌 서비스가 먼저 시작된다.
2. `condition: service_healthy`를 쓰면 상대의 healthcheck가 통과할 때까지 기다린다.
3. 그다음 이 서비스가 시작된다.

DB가 받을 준비가 되기 전에 백엔드가 접속하면 시작이 실패할 수 있으므로, DB에 healthcheck를 두고 condition으로 기다리게 한다.

## 주의
- `profiles`가 없는 서비스는 항상 시작되고, 프로필이 붙은 서비스는 그 프로필을 켰을 때만 시작된다. 도구용 서비스가 안 뜬다면 프로필을 확인한다.', '## 설계 의도
Compose 명세는 서비스를 계산 자원의 추상 정의로 본다. 실제 실행은 플랫폼이 복제 수와 배치 조건에 따라 컨테이너로 만든다. 정의가 컨테이너 하나에 묶여 있지 않으니 같은 서비스를 여러 개로 늘릴 수 있다. `container_name`을 고정하면 이 장점을 포기하게 되어 하나 넘게 늘릴 수 없다.

## 다른 선택지
- `profiles`: 관리 도구나 디버그용 서비스를 기본 실행에서 빼고 필요할 때만 켠다.
- `extends`: 공통 설정을 다른 서비스에서 이어받는다. 매핑은 합쳐지고, 목록(sequence)과 단일 값(scalar)은 규칙에 따라 병합되거나 덮어써진다.
- `pre_start`·`post_start`·`pre_stop`: 컨테이너 생명주기 시점에 작업을 끼운다. `pre_start`는 `depends_on` 조건이 충족된 뒤에 실행된다.

## 위험
- 공유 네트워크에 연결되지 않은 서비스끼리는 통신할 수 없다. 네트워크를 직접 설계하기 시작하면 기본 네트워크에서 되던 이름 접속이 끊길 수 있다.
- `links`는 명시한 네트워크 설정을 덮지 못한다. 연결 문제를 `links`로 해결하려는 예전 방식 코드는 주의한다.',
 '# compose.yaml  (로컬 개발용: MySQL + Spring Boot + Vue)
services:
  db:
    image: mysql:8.0
    environment:
      MYSQL_DATABASE: vibenote
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
    ports:
      - "3306:3306"
    volumes:
      - db-data:/var/lib/mysql
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]
      interval: 10s
      timeout: 5s
      retries: 5
    restart: unless-stopped

  backend:
    build: ./backend
    environment:
      # 컨테이너 안에서는 localhost가 아니라 서비스 이름(db)으로 접속한다
      SPRING_DATASOURCE_URL: jdbc:mysql://db:3306/vibenote
      SPRING_DATASOURCE_USERNAME: root
      SPRING_DATASOURCE_PASSWORD: ${MYSQL_ROOT_PASSWORD}
    ports:
      - "8080:8080"
    depends_on:
      db:
        condition: service_healthy

  frontend:
    build: ./frontend
    ports:
      - "5173:80"
    depends_on:
      - backend

  adminer:
    image: adminer
    ports:
      - "8081:8080"
    profiles: ["tools"]

volumes:
  db-data:',
 'PUBLISHED', 'SEED', 'https://docs.docker.com/reference/compose-file/services/'),

-- data/seed/concepts/tooling/dockerfile.md
('Dockerfile과 멀티 스테이지 빌드', 'tooling', 'JUNIOR',
 '멀티 스테이지 빌드는 한 Dockerfile에 `FROM`을 여러 번 써서 빌드 단계와 실행 단계를 나누고, 필요한 결과물만 `COPY --from`으로 최종 이미지에 옮기는 방법이다. 빌드 도구가 빠져 최종 이미지가 작아진다.',
 '멀티 스테이지 빌드는 공장에서 제품을 만든 뒤 완성품만 상자에 담아 보내는 방식이에요. 만드는 데 쓴 큰 도구들은 공장에 두고, 실행에 필요한 것만 이미지에 넣어요.', 'Dockerfile에 `FROM <이미지> AS <이름>`으로 스테이지를 여럿 두고, 마지막 스테이지에서 `COPY --from=<이름>`으로 빌드 결과만 복사한다. `--target`으로 중간 스테이지까지만 빌드할 수도 있다.', '빌드 환경과 실행 환경을 한 파일 안에서 분리해 최종 이미지를 작고 단순하게 만든다. 대신 스테이지 사이에 무엇을 넘길지를 직접 골라야 하고, 빠뜨린 파일은 실행 시점에야 드러난다.',
 '## 핵심
- `FROM`마다 새 스테이지가 시작되고, 스테이지마다 다른 베이스 이미지를 쓸 수 있다.
- `COPY --from=<스테이지>`로 앞 스테이지의 파일 중 필요한 것만 가져온다. 가져오지 않은 것은 최종 이미지에 남지 않는다.
- `FROM ... AS build`처럼 스테이지에 이름을 붙이면 번호(0부터) 대신 이름으로 가리킬 수 있다.
- `docker build --target <스테이지>`로 특정 스테이지까지만 빌드한다.

## 주의
- `COPY --from=0`처럼 번호로 가리키면 명령 순서를 바꿨을 때 엉뚱한 스테이지를 가리킨다. 이름을 붙여 쓴다.
- 한 스테이지에서 빌드와 실행을 모두 하면 JDK·Gradle·node 같은 빌드 도구와 중간 산출물이 최종 이미지에 그대로 남는다.
- 레거시 빌더는 대상 스테이지가 의존하지 않는 스테이지까지 모두 처리한다. BuildKit은 필요한 스테이지만 빌드한다.',
 '이사할 때 공구함까지 새집에 가져갈 필요는 없죠. 멀티 스테이지 빌드도 같아요. 첫 번째 단계에서는 JDK나 Node 같은 큰 도구로 프로그램을 만들고, 두 번째 단계에서는 완성된 결과물만 옮겨 담아요. 그러면 최종 이미지에는 실행에 필요한 것만 남아 크기가 작아져요. Dockerfile에서는 `FROM`이 나올 때마다 새 단계가 시작되고, `COPY --from=단계이름`으로 앞 단계에서 만든 파일을 가져와요. 스프링 부트 jar나 Vue 빌드 결과를 컨테이너로 배포할 때 보게 돼요.

## 용어
- Dockerfile: 이미지를 어떻게 만들지 적은 설명서예요.
- 이미지: 프로그램과 실행 환경을 통째로 묶은 꾸러미예요.
- 스테이지: Dockerfile 안의 한 단계예요. `FROM`으로 시작해요.', '## 순서
1. 빌드 스테이지: `FROM eclipse-temurin:21-jdk AS build`처럼 빌드 도구가 있는 이미지로 시작해 소스를 복사하고 빌드한다.
2. 실행 스테이지: 새 `FROM`으로 실행에 필요한 가벼운 이미지를 고른다.
3. `COPY --from=build`로 결과물(jar, `dist/`)만 가져온다.
4. 실행 명령을 적는다. 최종 이미지는 마지막 스테이지 기준이다.

## 왜 이 순서인가
실행 스테이지가 빌드 스테이지의 결과를 복사하려면 빌드 스테이지가 먼저 정의되어 있어야 한다. 그리고 실행 스테이지는 빈 상태에서 시작하므로, 넘기지 않은 빌드 도구와 중간 파일은 자연스럽게 빠진다.

## 쓸 만한 기능
- `docker build --target build -t app-build .`: 빌드 스테이지까지만 만들어 디버깅하거나 테스트 스테이지를 따로 돌린다.
- `COPY --from=nginx:latest ...`: 다른 이미지에서도 파일을 가져올 수 있다. 필요하면 Docker가 내려받는다.
- `FROM build AS test`: 앞 스테이지를 이어받아 공통 베이스를 재사용한다.

## 주의
- `COPY --from` 경로는 앞 스테이지 안의 경로다. 빌드 결과 위치를 잘못 적으면 빌드가 실패하거나 빈 이미지가 된다.', '## 설계 의도
멀티 스테이지 빌드는 빌드 환경과 실행 환경을 한 Dockerfile 안에서 분리한다. 빌드용 이미지를 따로 만들고 결과를 꺼내 옮기는 별도 스크립트가 없어도 되니 파일 하나로 읽고 관리할 수 있다. 대가는 스테이지 사이 경계를 직접 설계해야 한다는 점이다. 무엇을 복사할지 빠뜨리면 실행할 때 비로소 드러난다.

## 다른 선택지
- 디버그용 스테이지와 가벼운 운영용 스테이지를 같은 파일에 두고 `--target`으로 고른다. 테스트 데이터가 든 테스트 스테이지도 같은 방식이다.
- 공통 도구를 깐 스테이지를 만들고 `FROM <스테이지> AS <새 이름>`으로 여러 스테이지가 이어받게 해 중복을 줄인다.

## 위험
- 빌더에 따라 동작이 다르다. 레거시 빌더는 `--target` 앞의 스테이지를 의존 여부와 상관없이 모두 처리하므로 필요 없는 작업까지 돈다. BuildKit은 대상이 의존하는 스테이지만 빌드한다.
- 번호로 스테이지를 가리키는 코드는 스테이지를 추가하거나 순서를 바꾸는 순간 조용히 다른 스테이지를 가리킨다. AI가 만든 Dockerfile에서 `--from=0`이 보이면 이름으로 바꾼다.',
 '# backend/Dockerfile  (Spring Boot + Gradle)

# 1단계: 빌드 (JDK와 Gradle이 있는 이미지)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY . .
RUN ./gradlew bootJar --no-daemon

# 2단계: 실행 (JRE만 있는 이미지, 빌드 도구는 들어오지 않는다)
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]

# frontend/Dockerfile  (Vue + Vite)

# 1단계: 빌드 (lock 파일 그대로 설치 후 정적 파일 생성)
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# 2단계: 정적 파일만 nginx로 서빙
FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80',
 'PUBLISHED', 'SEED', 'https://docs.docker.com/build/building/multi-stage/'),

-- data/seed/concepts/tooling/git-branch-merge.md
('Git 브랜치와 병합 (git merge)', 'tooling', 'BEGINNER',
 '`git merge`는 다른 브랜치에서 갈라져 나간 뒤 쌓인 변경을 지금 브랜치로 합친다. 두 사람이 각자 브랜치에서 작업한 결과를 하나로 모을 때 쓴다.',
 '브랜치는 같은 프로젝트를 잠시 나눠 쓰는 작업 공간이고, `git merge`는 나눠서 한 작업을 다시 하나로 모으는 명령이에요. 팀원이 한 일을 내 브랜치로 받아올 때 써요.', '`git merge <브랜치>`는 공통 조상 이후 상대 브랜치의 변경을 현재 브랜치에 합친다. 가능하면 fast-forward하고, 아니면 부모가 둘인 병합 커밋을 만들며, 충돌 시 멈추고 `--continue`·`--abort`를 기다린다.', 'merge는 기존 커밋을 그대로 두고 병합 커밋으로 두 줄기를 잇는다. 히스토리를 다시 쓰지 않아 공유 브랜치에 안전한 대신, 그래프에 병합 커밋이 남아 줄기가 복잡해지는 것을 받아들인다.',
 '## 핵심
- `git merge <브랜치>`는 이름을 준 브랜치의 변경을 **지금 체크아웃한 브랜치**로 가져온다.
- 지금 브랜치가 상대 브랜치의 조상이면 새 커밋 없이 브랜치 포인터만 앞으로 옮긴다(fast-forward).
- 갈라진 두 줄기를 합치면 부모가 둘인 병합 커밋이 생긴다. `--no-ff`는 fast-forward가 가능해도 병합 커밋을 만든다.
- 이미 모두 들어와 있으면 "Already up to date."를 출력하고 끝난다.

## 주의
- 같은 곳을 양쪽에서 고치면 충돌이 난다. 파일의 `<<<<<<<`·`=======`·`>>>>>>>` 표시를 정리하고 `git add` 후 `git commit`(또는 `git merge --continue`)으로 마친다.
- 커밋하지 않은 변경이 병합할 파일과 겹치면 병합이 시작되지 않는다. 병합 전에 커밋하거나 stash해 둔다.
- 꼬였을 때는 `git merge --abort`로 병합 전 상태로 되돌리기를 시도한다.',
 '브랜치는 같은 문서를 복사해 각자 고치는 것과 비슷해요. 나는 로그인 화면을, 팀원은 카드 목록을 각자 브랜치에서 고치고, 다 되면 `git merge`로 두 결과를 한 문서에 모아요. 서로 다른 곳을 고쳤다면 Git이 알아서 합쳐 줘요. 같은 줄을 둘 다 고쳤다면 Git이 어느 쪽을 살릴지 몰라서 멈추는데, 이걸 충돌이라고 불러요. 충돌 난 파일을 열어 표시된 부분을 직접 고친 뒤 다시 저장하면 병합을 마칠 수 있어요. 팀 프로젝트에서는 상대가 공용 브랜치에 합친 내용을 내 브랜치로 받아올 때 매일같이 보게 돼요.

## 용어
- 병합 커밋: 두 줄기를 합쳤다는 기록. 부모 커밋이 둘이에요.
- fast-forward: 내 쪽에 새 커밋이 없을 때 새 커밋 없이 앞으로 따라가기만 하는 병합이에요.
- 충돌 표시: `<<<<<<<`부터 `>>>>>>>`까지, 양쪽 내용을 나란히 보여 주는 표시예요.
- `--abort`: 하던 병합을 그만두고 시작 전으로 돌아가려는 옵션이에요.', '## 순서
- `git merge` 전에 작업 트리를 깨끗하게 만든다. 커밋하지 않은 변경이 병합이 바꿀 파일과 겹치면 Git이 아무것도 하지 않고 멈추고, 스테이징만 해 둔 변경이 있어도 중단한다.
- 시작하면 Git은 현재 브랜치 끝을 `ORIG_HEAD`에 적어 둔다. 병합이 잘못되었을 때 돌아갈 지점이다.
- 현재 브랜치가 상대의 조상이면 fast-forward, 아니면 공통 조상과 양쪽 끝을 비교하는 3방향 병합으로 커밋을 만든다. 기본 전략은 `ort`다.

## 충돌이 나면
- HEAD는 그대로이고 `MERGE_HEAD`가 상대 브랜치 끝을 가리킨다. 깔끔히 합쳐진 파일은 이미 반영되어 있다.
- 충돌 파일을 고치고 `git add` → `git commit` 또는 `git merge --continue`. 포기하려면 `git merge --abort`.
- `git ls-files -u`로 충돌 중인 경로를, `git diff`로 3방향 차이를 볼 수 있다.

## 주의
- 정리되지 않은 변경을 둔 채 병합하면 충돌 뒤 `--abort`로도 그 변경이 완전히 돌아오지 않을 수 있다. 그래서 커밋이나 stash를 먼저 한다.
- `--ff-only`는 fast-forward가 안 되면 병합을 거부한다. 받아오기만 하려는 브랜치에 쓰면 실수로 병합 커밋이 생기는 것을 막는다.', '## 설계 의도
merge는 양쪽 커밋을 그대로 두고 부모 둘을 가진 커밋으로 잇는다. 이미 공유된 커밋의 해시가 바뀌지 않으니 여러 사람이 같은 브랜치를 받아 가도 안전하다. 대가는 병합 커밋이 그래프에 쌓여 줄기를 읽기 어려워지는 것이다.

## 선택지
- `--no-ff`: 기능 단위로 병합 커밋을 남겨 어디서 무엇이 들어왔는지 경계를 보존한다.
- `--ff-only`: 선형으로 따라갈 수 있을 때만 받는다. 의도치 않은 병합 커밋을 막는다.
- `--squash`: 결과를 스테이징만 하고 `MERGE_HEAD`를 남기지 않아 커밋 하나로 만든다. 다만 Git은 이것을 병합으로 기록하지 않는다.

## 위험
- `-s ours`는 상대 브랜치의 변경을 전부 버리고, `-X ours`는 충돌한 부분만 내 쪽으로 정한다. 이름이 비슷해 AI 코드나 답변에서 혼동하기 쉽다.',
 '# 내 기능 브랜치에서 작업 중
git switch feature/login
git status                      # 커밋 안 된 변경이 없는지 먼저 확인

# 원격의 최신 develop을 받아 내 브랜치로 합친다
git fetch origin
git merge origin/develop

# 충돌이 났다면: 파일의 <<<<<<< ======= >>>>>>> 부분을 정리한 뒤
git add src/views/LoginView.vue
git merge --continue            # 또는 git commit

# 병합을 그만두고 시작 전으로 돌아가기
git merge --abort

# fast-forward가 가능할 때만 받기 (병합 커밋을 만들지 않음)
git merge --ff-only origin/develop

# fast-forward가 가능해도 병합 커밋을 남기기
git merge --no-ff feature/login',
 'PUBLISHED', 'SEED', 'https://git-scm.com/docs/git-merge'),

-- data/seed/concepts/tooling/git-rebase.md
('git rebase와 merge 고르기', 'tooling', 'JUNIOR',
 '`git rebase`는 내 커밋들을 새 기준점 위에 하나씩 다시 적용해 히스토리를 일직선으로 만든다. 다른 사람과 함께 쓰는 브랜치는 merge로 받고, rebase는 혼자 쓰는 브랜치를 정리할 때 쓰기를 권한다.',
 'rebase는 내가 쌓은 커밋들을 떼어 내서 최신 기준 위에 다시 하나씩 붙이는 명령이에요. 기록이 한 줄로 깔끔해지지만, 커밋이 새로 만들어져서 함께 쓰는 브랜치에는 조심해야 해요.', '`git rebase <upstream>`은 upstream에 없는 커밋을 cherry-pick처럼 upstream 끝에 차례로 다시 적용한다. `-i`로 커밋을 합치거나 고치고, 충돌 시 `--continue`·`--skip`·`--abort`로 진행한다.', 'rebase는 커밋을 새로 만들어 일직선 히스토리를 얻는 대신 기존 커밋의 정체성을 버린다. 기본으로 병합 커밋도 버리므로, 줄기 구조를 지키려면 `--rebase-merges`로 병합 커밋을 다시 만들게 해야 한다.',
 '## 핵심
- `git rebase <upstream>`은 upstream에 없는 내 커밋을 골라 upstream 끝 위에 순서대로 다시 적용한다.
- 다시 적용된 커밋은 내용이 같아도 새 커밋이다. 원래 커밋은 그 브랜치에 남지 않는다.
- `git rebase -i`는 커밋 목록을 편집기로 열어 `pick`·`reword`·`squash`·`fixup`·`drop`으로 정리하게 해 준다.
- 충돌이 나면 해당 커밋에서 멈춘다. 고친 뒤 `git add` → `git rebase --continue`, 건너뛰려면 `--skip`, 취소는 `--abort`.

## 주의
- 다른 사람이 이미 받아 간 브랜치는 rebase하지 말고 merge로 합치기를 권한다.
- rebase 중에는 ours와 theirs가 merge 때와 반대다. ours는 새 기준 위에 쌓인 쪽, theirs는 내 브랜치 커밋이다.
- 잘못 rebase했으면 `ORIG_HEAD`나 reflog(`브랜치@{1}`)로 이전 끝을 찾아 되돌린다.',
 'rebase는 블록을 옮겨 쌓는 일과 비슷해요. 내가 어제 쌓은 블록 세 개를 떼어 내고, 그사이 팀원이 올려 둔 최신 블록 위에 같은 순서로 다시 올려요. 결과만 보면 처음부터 최신 위에서 작업한 것처럼 한 줄로 보여요. 하지만 다시 올린 블록은 새 블록이라 이름(해시)이 바뀌어요. 그래서 이미 다른 사람이 가져간 블록을 이렇게 바꾸면 그 사람의 기록과 어긋나요. 그래서 처음에는 혼자 쓰는 브랜치를 PR 전에 정리할 때만 rebase를 써 보고, 함께 쓰는 브랜치는 merge로 받기를 권해요.

## 용어
- upstream: `git rebase <upstream>`에서 내 커밋을 옮겨 붙일 출발점이에요. 생략하면 브랜치에 설정된 upstream을 써요.
- 대화형 rebase(`-i`): 커밋 순서를 바꾸거나 여러 커밋을 하나로 합칠 때 쓰는 방식이에요. 목록의 `pick`을 `squash`·`fixup`·`edit` 같은 명령으로 바꿔요.
- `ORIG_HEAD`: rebase 시작 전 브랜치 끝을 가리키는 표시예요. 되돌릴 때 써요.', '## 순서
1. Git은 현재 브랜치에서 upstream에 없는 커밋 목록을 만든다.
2. upstream 끝으로 이동한다(분리된 HEAD 상태).
3. 목록의 커밋을 하나씩 다시 적용한다. 충돌이 나면 그 커밋에서 멈춘다.
4. 끝나면 브랜치 이름을 새로 만든 마지막 커밋으로 옮긴다.

이 순서 때문에 충돌을 커밋마다 따로 풀게 된다. merge는 한 번에 풀지만 rebase는 커밋 수만큼 멈출 수 있다.

## 자주 쓰는 형태
- `git rebase -i HEAD~3`: 최근 세 커밋을 정리한다. 목록의 커밋 이름은 고치지 말고 앞의 명령만 바꾼다.
- `git commit --fixup <커밋>` 후 `git rebase -i --autosquash`: fixup 커밋을 대상 바로 뒤로 옮겨 합친다.
- `--autostash`: 커밋 안 한 변경을 잠시 치워 두고 rebase한 뒤 다시 적용한다.

## 주의
- 충돌 해결 중 ours·theirs가 merge와 반대다. ours 전략으로 rebase하면 내 브랜치의 패치가 모두 비워져 의미가 없다.
- 그만두는 방법이 둘이다. 시작 전으로 돌아가려면 `--abort`, 지금 상태를 그대로 두고 rebase만 끝내려면 `--quit`을 쓴다.
- 이미 push해 다른 사람이 받은 브랜치는 rebase하지 말고 merge로 받기를 권한다.', '## 고르는 기준
- rebase는 기본으로 병합 커밋을 할 일 목록에서 빼고, 옮긴 커밋을 하나의 일직선 브랜치로 놓는다.
- 그래서 혼자 쓰는 브랜치를 PR 전에 다듬을 때 쓰고, 여러 사람이 받아 가는 브랜치는 merge로 합치기를 권한다.

## 실제로 생길 위험
- 내 브랜치가 딛고 선 공유 브랜치를 누군가 rebase해 force push하면, 내 브랜치는 사라진 옛 커밋을 끌고 다니게 된다. 다시 맞출 때는 옛 기준 위치를 reflog에서 찾아 `--onto`로 지정한다.
- 잘못된 rebase를 되돌릴 때는 reflog에서 rebase 전 위치를 찾아 그리로 reset한다. `ORIG_HEAD`는 다른 명령이 덮어쓸 수 있어 믿을 만한 복구 지점이 아니다.

## 다른 선택지
- `--rebase-merges`: 병합 커밋을 펴지 않고 다시 만들어 줄기 구조를 지킨다.
- `--onto`: 다른 기준으로 옮기거나 중간 커밋 범위를 빼낸다.
- `--keep-base`: 새 커밋을 만들 출발점을 upstream과 브랜치의 merge base로 둔다.',
 '# 혼자 쓰는 기능 브랜치를 PR 전에 최신 develop 위로 옮기기
git switch feature/quiz
git fetch origin
git rebase origin/develop

# 충돌이 나면 해당 커밋에서 멈춘다
git status
git add src/main/java/com/example/quiz/QuizService.java
git rebase --continue           # 이 커밋 건너뛰기: --skip, 전체 취소: --abort

# 최근 커밋 정리: 오타 수정 커밋을 대상 커밋에 합치기
git commit --fixup HEAD~1
git rebase -i --autosquash HEAD~3

# 잘못 rebase했을 때 이전 끝 찾기
git reflog show feature/quiz
git reset --hard feature/quiz@{1}

# 공유 브랜치(develop 등)는 rebase 대신 merge로 받는다
git switch feature/quiz
git merge origin/develop',
 'PUBLISHED', 'SEED', 'https://git-scm.com/docs/git-rebase'),

-- data/seed/concepts/tooling/gitignore.md
('.gitignore', 'tooling', 'BEGINNER',
 '`.gitignore`는 Git이 추적하지 않을 파일의 패턴을 적는 파일이다. 빌드 결과물, `node_modules`, 비밀값이 든 `.env`가 실수로 커밋되지 않게 막는다.',
 '`.gitignore`는 "이 파일들은 Git에 올리지 마"라고 적어 두는 목록이에요. 비밀번호가 든 파일이나 자동으로 만들어지는 폴더가 실수로 저장소에 올라가지 않게 해 줘요.', '`.gitignore`는 추적하지 않을 경로를 glob 패턴으로 적는다. `/`·`*`·`**`·`!` 규칙으로 범위를 정하고, 이미 추적 중인 파일에는 적용되지 않아 `git rm --cached`로 먼저 추적을 끊어야 한다.', '패턴 출처를 공유용(`.gitignore`)·저장소 전용(`info/exclude`)·개인 전역(`core.excludesFile`)으로 나눠 팀 규칙과 개인 환경을 분리한다. 대신 "추적 전 파일만 막는다"는 한계가 있어 이미 커밋된 비밀값은 지켜 주지 못한다.',
 '## 핵심
- 한 줄에 패턴 하나. `#`으로 시작하면 주석, 빈 줄은 아무것도 맞추지 않는다.
- 끝에 `/`를 붙이면 디렉터리만 맞춘다(`build/`). 앞이나 중간에 `/`가 있으면 그 `.gitignore`가 있는 위치 기준이다.
- `!`로 시작하면 앞에서 제외한 것을 다시 포함한다(`!.env.example`).
- 모두가 공유할 패턴은 `.gitignore`, 나만 쓰는 패턴은 `.git/info/exclude`나 전역 설정 `core.excludesFile`에 둔다.

## 주의
- **이미 추적 중인 파일은 `.gitignore`에 적어도 무시되지 않는다.** `.env`를 한 번 커밋했다면 `git rm --cached .env`로 추적을 끊고 패턴을 추가한다. 이미 올라간 비밀값은 바꿔야 한다.
- 상위 디렉터리를 제외하면 그 안의 파일은 `!`로 다시 포함할 수 없다. Git이 제외된 디렉터리 안을 보지 않기 때문이다.
- `*`는 `/`를 넘지 않는다. 하위 폴더까지 맞추려면 `**`를 쓴다.',
 '`.gitignore`는 택배를 보낼 때 붙이는 "이건 넣지 마세요" 메모 같아요. Git은 폴더 안의 파일을 전부 살펴보는데, 이 메모에 적힌 이름과 맞는 파일은 못 본 척해요. Vue 프로젝트의 `node_modules`처럼 크고 다시 만들 수 있는 폴더, 스프링 빌드 결과물 `build/`, 비밀 키가 들어 있는 `.env`를 보통 여기에 적어요. 프로젝트를 처음 만들 때, 그리고 `git status`에 올리면 안 되는 파일이 보일 때 열어 보게 돼요. 한 가지 꼭 기억할 점은, 이미 한 번 커밋한 파일은 나중에 메모에 적어도 계속 추적된다는 거예요.

## 용어
- 추적(tracked): Git이 이미 기록하고 있는 파일이에요.
- 패턴: `*.log`처럼 여러 파일 이름을 한 번에 가리키는 표현이에요. `*`는 아무 글자나 뜻해요.
- `!`: 앞에서 빼 둔 파일을 다시 넣겠다는 표시예요.', '## 패턴 규칙
- `/`가 앞이나 중간에 있으면 그 `.gitignore` 위치 기준이고, 없으면 그 아래 어느 깊이에서든 맞춘다. `hello.*`는 모든 깊이, `/hello.*`는 맨 위만이다.
- 끝의 `/`는 디렉터리만: `foo/`는 `foo` 폴더와 그 안을 맞추지만 같은 이름의 파일은 맞추지 않는다.
- `*`·`?`는 `/`를 넘지 않는다. `**/foo`는 어느 폴더의 `foo`든, `abc/**`는 `abc` 안 전부, `a/**/b`는 중간 폴더 수와 상관없이 맞춘다.
- `#` 주석, 빈 줄, 끝의 공백은 무시된다. 문자 그대로 쓰려면 `\\`로 이스케이프한다.

## 어느 패턴이 이기나
- 명령줄 패턴 → 경로 쪽 `.gitignore`(하위 폴더 파일이 상위를 덮는다) → `.git/info/exclude` → `core.excludesFile` 순으로 우선한다.
- 같은 단계 안에서는 마지막에 맞은 패턴이 결정한다. 그래서 `*.html` 다음 줄의 `!foo.html`이 살아난다.

## 주의
- `.env`를 이미 커밋했다면 `git rm --cached .env` 후 `.env`를 패턴에 추가한다. 그래야 다음 커밋부터 다시 들어오지 않는다.
- `build/` 전체를 제외해 두고 그 안의 파일 하나를 `!`로 살리려 하면 동작하지 않는다. 부모 폴더 대신 `build/*`처럼 안쪽을 제외한 뒤 다시 포함한다.', '## 설계 의도
패턴 출처를 셋으로 나눈 것은 공유 범위가 달라서다. 팀 전체 규칙은 커밋되는 `.gitignore`, 이 저장소에서만 나에게 필요한 것은 클론에 공유되지 않는 `info/exclude`, 편집기 백업 파일처럼 모든 저장소에 공통인 개인 습관은 `core.excludesFile`에 둔다. 개인 편집기 패턴으로 팀 `.gitignore`를 어지럽히지 않게 하려는 분리다.

## 포기한 것
`.gitignore`는 추적되지 않은 파일에만 작동한다. 이미 인덱스에 들어간 파일은 계속 추적되므로, 비밀값을 한 번 커밋하면 패턴 추가만으로는 막을 수 없다. `git rm --cached`는 앞으로의 추적만 끊을 뿐이니, 노출된 키는 교체하는 것이 맞다.

## 위험
- 제외된 디렉터리 안은 Git이 내려가 보지 않으므로 하위 파일 재포함이 조용히 실패한다. 화이트리스트 방식이 필요하면 `/*`로 내용만 제외하고 `!/폴더`로 단계마다 다시 연다.
- 저장소 밖 출처(`info/exclude`, `core.excludesFile`)의 패턴은 저장소 루트 기준으로 해석된다는 점도 다르다.',
 '# 빌드 결과물 (Spring Boot / Gradle)
build/
.gradle/

# 프론트엔드 의존성과 빌드 결과 (Vue / Vite)
node_modules/
dist/

# 비밀값이 든 환경 파일은 올리지 않고, 예시 파일만 올린다
.env
.env.*
!.env.example

# Vite의 로컬 전용 env 파일
*.local

# 로그
*.log

# 이미 커밋된 .env를 추적에서 빼려면 (터미널에서)
#   git rm --cached .env
#   git commit -m "chore: .env 추적 중지"',
 'PUBLISHED', 'SEED', 'https://git-scm.com/docs/gitignore'),

-- data/seed/concepts/tooling/gradle-dependencies.md
('Gradle 의존성 구성 (implementation·testImplementation)', 'tooling', 'JUNIOR',
 'Gradle은 `dependencies` 블록에 "구성 이름 + 의존성 표기"를 한 줄씩 적어 라이브러리를 선언한다. `implementation`·`runtimeOnly`·`testImplementation` 같은 구성 이름이 그 라이브러리를 어디에서(컴파일·실행·테스트) 쓸지 정한다.',
 'Gradle 의존성 구성은 "이 라이브러리는 앱을 만들 때 쓰고, 저 라이브러리는 테스트할 때만 써"라고 꼬리표를 붙이는 방법이에요. 꼬리표에 따라 Gradle이 필요한 곳에만 라이브러리를 넣어 줘요.', '`dependencies { implementation ''그룹:이름:버전'' }`처럼 구성 이름과 좌표를 적는다. `implementation`은 본 코드, `runtimeOnly`는 실행 때만, `testImplementation`은 테스트 코드용이며 `./gradlew dependencies`로 구성별 트리를 확인한다.', '구성으로 의존성의 쓰임새를 나눠 각 클래스패스에 필요한 것만 싣는다. 클래스패스가 가벼워지고 경계가 분명해지는 대신, 어느 구성에 무엇이 들어가는지를 개발자가 정확히 알아야 한다.',
 '## 핵심
- 외부 라이브러리는 `그룹:이름:버전` 형식으로 적는다. 예: `com.google.guava:guava:23.0`.
- 구성(configuration)은 의존성의 사용 범위다. 컴파일 때, 실행 때, 테스트 때처럼 쓰임새를 나눈다.
- 내가 선언한 라이브러리가 다시 필요로 하는 라이브러리(전이 의존성)도 Gradle이 자동으로 함께 가져온다.
- 멀티 프로젝트에서는 `project(":모듈")`로 다른 모듈을 의존성으로 건다.

## 주의
- 테스트에서만 쓰는 라이브러리(JUnit·Testcontainers 등)를 `implementation`에 넣으면 운영 코드 쪽에도 딸려 간다. 테스트용은 `testImplementation`에 둔다.
- `files(...)`로 jar 파일을 직접 거는 방식은 전이 의존성 같은 메타데이터가 없다. 가능하면 저장소의 모듈 의존성이나 프로젝트 의존성을 쓴다.
- 버전 충돌이 의심되면 추측하지 말고 `./gradlew dependencies`로 실제 트리를 본다.',
 'Gradle 의존성은 이삿짐 상자에 붙이는 꼬리표와 비슷해요. "거실용", "창고용"처럼 꼬리표를 붙이면 짐이 맞는 방으로 가듯, `implementation`은 앱 본체에, `testImplementation`은 테스트에만 라이브러리를 넣어 줘요. 스프링 부트 프로젝트의 `build.gradle`을 열면 `dependencies { ... }` 안에 이런 줄이 여러 개 있어요. 라이브러리 이름은 `그룹:이름:버전`처럼 콜론으로 이어 적어요. 내가 적은 라이브러리가 다른 라이브러리를 필요로 하면 그것도 Gradle이 알아서 가져와요. AI가 "이 의존성을 추가하세요"라고 할 때 어느 꼬리표로 넣는지 보는 습관을 들이면 좋아요.

## 용어
- 의존성: 내 프로젝트가 가져다 쓰는 라이브러리예요.
- 구성(configuration): `implementation`처럼 라이브러리를 어디에 쓸지 정하는 꼬리표예요.
- 전이 의존성: 내가 쓰는 라이브러리가 다시 쓰는 라이브러리예요.', '## 선언 형식
- 한 줄 = 구성 이름 + 의존성 표기. Groovy DSL(`build.gradle`)과 Kotlin DSL(`build.gradle.kts`) 모두 같은 구조다.
- 의존성 종류는 셋이다. 저장소에 있는 모듈 의존성(`그룹:이름:버전`), 같은 빌드 안의 프로젝트 의존성(`project(":utils")`), 로컬 파일 의존성(`files(...)`·`fileTree(...)`).
- 어느 저장소에서 찾을지는 빌드 파일에 따로 적는다.

## 구성 고르기
- `implementation`: 본 코드가 직접 쓰는 라이브러리.
- `runtimeOnly`: 컴파일에는 필요 없고 실행할 때만 필요한 것. 예: JDBC 드라이버.
- `compileOnly`: 컴파일할 때만 필요한 것.
- `testImplementation`: 테스트 코드에서만 쓰는 것.

## 확인 순서
1. `./gradlew dependencies`(멀티 프로젝트면 `./gradlew app:dependencies`)를 실행한다.
2. 구성마다 트리가 나온다. 실행 클래스패스에는 `implementation`과 `runtimeOnly`에 적은 것과 그 전이 의존성이 함께 보인다.
3. 같은 라이브러리의 버전이 여러 곳에서 다르게 요구되면 이 트리에서 원인을 찾는다.

## 주의
- 드라이버를 `implementation`에 넣어도 동작은 하지만, 본 코드가 드라이버 클래스에 직접 의존하게 될 여지가 생긴다. 쓰임새에 맞는 구성을 고른다.', '## 설계 의도
Gradle은 의존성을 생산자와 소비자 관계로 본다. 라이브러리나 모듈은 산출물을 만드는 쪽이고, 내 프로젝트의 구성은 그 산출물을 소비하는 쪽이다. 구성을 쓰임새별로 나누면 컴파일·실행·테스트 클래스패스마다 필요한 것만 담을 수 있다. 대가는 선언 위치를 잘못 고르면 테스트 라이브러리가 운영 클래스패스로 새거나, 실행에 필요한 것이 빠지는 실수가 생긴다는 점이다.

## 다른 선택지
- 같은 빌드 안의 코드는 jar를 복사해 `files(...)`로 걸기보다 프로젝트 의존성으로 건다. 파일 의존성에는 메타데이터가 없어 전이 의존성이 따라오지 않는다.
- 사내 jar라도 바이너리 저장소에 올려 모듈 의존성으로 쓰는 편이 관리가 쉽다.

## 위험
- 전이 의존성은 자동으로 들어오므로, 내가 적지 않은 라이브러리가 클래스패스에 있을 수 있다. 그 라이브러리를 코드에서 직접 쓰기 시작하면 상위 라이브러리 버전이 바뀔 때 함께 깨진다.
- 버전 충돌은 빌드 파일만 봐서는 드러나지 않는다. `dependencies` 작업의 트리로 확인한다.',
 '// build.gradle (Groovy DSL, Spring Boot 백엔드)
plugins {
    id ''java''
    id ''org.springframework.boot'' version ''3.4.0''
    id ''io.spring.dependency-management'' version ''1.1.6''
}

repositories {
    mavenCentral()
}

dependencies {
    // 본 코드가 직접 쓰는 라이브러리
    implementation ''org.springframework.boot:spring-boot-starter-web''
    implementation ''org.mybatis.spring.boot:mybatis-spring-boot-starter:3.0.4''
    implementation ''org.flywaydb:flyway-core''

    // 실행할 때만 필요한 것: JDBC 드라이버
    runtimeOnly ''com.mysql:mysql-connector-j''

    // 테스트 코드에서만 쓰는 것
    testImplementation ''org.springframework.boot:spring-boot-starter-test''
    testImplementation ''org.testcontainers:mysql''

    // 같은 빌드 안의 다른 모듈 (멀티 프로젝트일 때)
    // implementation project('':common'')
}

// 구성별 의존성 트리 보기:  ./gradlew dependencies --configuration runtimeClasspath',
 'PUBLISHED', 'SEED', 'https://docs.gradle.org/current/userguide/declaring_dependencies.html'),

-- data/seed/concepts/tooling/package-json.md
('package.json과 의존성 버전 범위', 'tooling', 'BEGINNER',
 '`package.json`은 배포에 필요한 `name`·`version`, 생명주기마다 실행할 `scripts`, 패키지 이름을 버전 범위에 대응시킨 의존성 목록을 담는 파일이다. 의존성마다 정확한 버전 대신 `^`·`~`·`1.2.x` 같은 범위를 적을 수 있어, 어떤 버전까지 받아들일지 정한다.',
 '`package.json`은 내 프로젝트가 어떤 패키지를 어느 버전 범위로 쓰는지, 그리고 어떤 명령(`scripts`)을 실행하는지 적어 두는 파일이에요.', '`package.json`은 `scripts`·`dependencies`·`devDependencies`·`engines` 등을 담는다. 의존성 값에는 정확한 버전, `^`·`~`·`x` 범위, `||` 조합, git URL, 로컬 경로, dist-tag를 쓸 수 있다.', '`package.json`은 "어떤 범위면 괜찮은가"라는 의도만 적고 실제 설치 버전 고정은 lock 파일에 맡긴다. 범위로 업데이트를 쉽게 받는 대신, 재현성은 lock 파일을 함께 관리해야 얻는다.',
 '## 핵심
- `scripts`는 생명주기 이벤트(키)와 그 시점에 실행할 명령(값)을 짝지은 객체다.
- `dependencies`는 패키지 이름을 버전 범위에 대응시키고, `devDependencies`는 패키지 루트에서 `npm install`이나 `npm link`를 할 때 설치된다.
- 버전 범위는 공백으로 구분한 설명자로 적는다. 예를 들어 모든 1.x 버전과 맞는다면 `^1.0`이나 `1.x`로 표현한다.
- `"private": true`면 npm이 이 패키지의 공개 배포를 거부한다.

## 주의
- `engines`는 기본적으로 권고일 뿐이다. `engine-strict` 설정이 없으면 맞지 않는 Node 버전에서도 설치가 막히지 않는다.
- 범위만 적혀 있으면 설치 시점마다 다른 버전이 깔릴 수 있다. 팀원과 같은 버전을 맞추는 것은 lock 파일의 몫이다.',
 '`package.json`은 요리 레시피의 재료 목록 같은 파일이라고 생각하면 쉬워요. `dependencies`에는 내 프로젝트가 쓰는 패키지 이름과 받아들일 버전 범위를 짝지어 적어요. 버전은 딱 하나가 아니라 범위로 적을 수 있어서, 예를 들어 `1.x`나 `^1.0`은 1.x 버전이면 어느 것이든 맞는다는 뜻이에요. `devDependencies`에 적은 패키지는 프로젝트 폴더에서 `npm install`을 할 때 함께 설치돼요. `scripts`에는 자주 쓰는 명령에 별명을 붙여 두고 `npm run 별명`으로 실행해요. 처음에는 AI가 패키지 설치를 권할 때 그 패키지가 `package.json`의 어느 목록에 추가되는지 확인하는 습관부터 들여 보세요.

## 용어
- 의존성: 패키지 이름과 버전 범위를 짝지어 적은 목록이에요. 버전 대신 git URL이나 tarball URL을 적을 수도 있어요.
- 버전 범위: 받아들일 버전을 적은 문자열이에요. 공백으로 나눈 조건을 여러 개 쓸 수 있어요.
- 스크립트: `npm run`으로 부르는 명령 별명이에요.', '## 필드별 역할
- `name`·`version`: 배포하려면 둘 다 필요하다. `version`은 node-semver가 해석할 수 있어야 한다.
- `scripts`: 생명주기 이벤트나 이름에 명령을 연결한다.
- `dependencies`: 패키지 이름 → 버전 범위·tarball URL·git URL.
- `devDependencies`: 패키지 루트에서 `npm install`이나 `npm link`를 할 때 설치된다.
- `peerDependencies`: 호스트 패키지와의 호환성을 밝힌다. npm v7부터 기본으로 설치되고, v3~v6에서는 경고만 냈다.
- `optionalDependencies`: 설치나 빌드에 실패해도 npm이 계속 진행한다. `npm install --omit=optional`로 설치하면 이 의존성들을 빼고 설치한다.

## 범위 읽기
- 호스트 패키지가 semver를 지킨다면 메이저 버전 변경만 호환을 깨므로, 모든 1.x에서 동작하면 `^1.0`이나 `1.x`로 적는다.
- git URL 뒤에 `#semver:^5.0`처럼 붙이면 npm이 원격 저장소에서 그 범위에 맞는 태그·ref를 찾는다.
- `^`·`~`의 정확한 규칙은 문서가 semver 쪽으로 넘긴다. 업그레이드 범위가 헷갈리면 semver 규칙을 직접 확인한다.

## 주의
- AI가 패키지 설치를 권하면, 그 패키지가 `dependencies`와 `devDependencies` 중 어디에 들어가는 게 맞는지 한 번 따져 보는 편이 좋다.
- `type` 필드는 Node.js가 `.js` 파일을 어떻게 해석할지 정하고, npm 자체는 쓰지 않는다.', '## 설계 의도
`package.json`은 정확한 트리 대신 허용 범위를 적어 호환 업데이트를 자연스럽게 받게 한다. 정확한 버전 고정은 lock 파일이 따로 맡는다. 두 역할을 나눈 대가로, 범위만 보고는 실제로 무엇이 깔렸는지 알 수 없다.

## 선택지
- 의존성 출처는 레지스트리 범위만이 아니다. git URL(`#commit-ish`·`#semver:`), GitHub 축약(`user/repo`), tarball URL, 로컬 경로, `npm:` 별칭도 된다. 로컬 경로는 공개 레지스트리에 배포할 패키지에는 쓰지 않는다.
- 호스트 라이브러리와 맞물리는 플러그인이라면 `dependencies` 대신 `peerDependencies`로 호환 범위만 밝힌다. `peerDependenciesMeta`로 선택 사항 표시도 할 수 있다.
- `optionalDependencies`에 같은 이름이 있으면 `dependencies` 항목을 덮는다. 양쪽에 적는 것은 혼란만 만든다.

## 위험
- `engines`는 `engine-strict` 없이는 경고만 낸다. Node 버전을 강제한다고 믿으면 안 된다.
- `private` 없이 두면 실수로 `npm publish`가 될 수 있다. 앱 저장소는 `"private": true`로 막아 두는 편이 안전하다.',
 '{
  "name": "vibenote-frontend",
  "version": "0.1.0",
  "private": true,
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview",
    "test": "vitest run"
  },
  "dependencies": {
    "vue": "^3.5.0",
    "vue-router": "^4.4.0",
    "pinia": "~2.2.0"
  },
  "devDependencies": {
    "vite": "^6.0.0",
    "@vitejs/plugin-vue": "^5.2.0",
    "vitest": "2.1.x"
  },
  "engines": {
    "node": ">=20"
  }
}',
 'PUBLISHED', 'SEED', 'https://docs.npmjs.com/cli/v11/configuring-npm/package-json'),

-- data/seed/concepts/tooling/package-lock.md
('package-lock.json과 npm ci', 'tooling', 'JUNIOR',
 '`package-lock.json`은 실제로 설치된 의존성 트리를 정확한 버전까지 기록한 파일이다. 커밋해 두면 팀원·CI·배포 환경이 같은 트리를 설치하고, `npm ci`는 이 파일 그대로 깨끗하게 설치한다.',
 '`package-lock.json`은 "지금 이 정확한 버전들을 설치했어"라는 영수증이에요. 이걸 같이 올려 두면 팀원 컴퓨터와 서버에도 똑같은 버전이 깔려요.', '`package-lock.json`은 `packages` 항목마다 `version`·`resolved`·`integrity`를 기록해 같은 트리를 재현한다. npm v7부터는 lock 파일만으로 패키지 트리 전체를 파악할 수 있어 `package.json`을 덜 읽는다.', 'lock 파일은 생성된 트리를 그대로 기록해, 중간에 의존성이 업데이트되어도 이후 설치가 같은 트리를 만들게 한다. 대가는 lock 파일 diff를 리뷰하고 충돌을 다루는 관리 비용이다.',
 '## 핵심
- npm은 `node_modules` 트리나 `package.json`을 바꿀 때마다 `package-lock.json`을 자동으로 만들거나 고친다.
- `packages` 항목은 패키지 위치마다 `version`(설치된 버전), `resolved`(실제로 받아 온 곳), `integrity`(풀어 놓은 파일의 SRI 해시)를 담는다.
- 이 파일은 저장소에 커밋하도록 만들어졌다. diff로 의존성 트리 변화를 리뷰할 수 있다.
- `npm ci`는 lock 파일이 있어야 동작하고, lock 파일에 적힌 트리 그대로 설치한다.

## 주의
- 의존성을 바꿨다면 `package.json`과 lock 파일을 같은 커밋에 넣기를 권한다.
- 프로젝트 루트에 `npm-shrinkwrap.json`이 함께 있으면 그쪽이 우선하고 `package-lock.json`은 무시된다.',
 '`package.json`이 "밀가루 1kg 정도"라고 적은 장보기 목록이라면, `package-lock.json`은 실제로 산 물건의 영수증이에요. 어느 가게의 어떤 상품을 정확히 몇 g 샀는지까지 적혀 있죠. 영수증을 같이 넘겨주면 다른 사람도 똑같은 물건을 살 수 있어요. 그래서 이 파일은 꼭 Git에 함께 올려요. `npm ci`는 이 영수증대로 처음부터 다시 장을 보는 명령이라고 생각하면 돼요. 이 파일이 Git에 남아 있으면 `node_modules` 폴더를 올리지 않고도 예전 설치 상태로 돌아갈 수 있어요.

## 용어
- lock 파일: 실제 설치된 정확한 버전을 고정해 두는 파일이에요.
- `npm ci`: lock 파일 그대로 처음부터 깨끗하게 설치하는 명령이에요.
- `integrity`: 받은 파일이 바뀌지 않았는지 확인하는 해시 값이에요.', '## 언제 무엇이 바뀌나
- `npm install 패키지`·`npm uninstall` 등으로 트리나 `package.json`이 바뀌면 npm이 lock 파일도 함께 고친다.
- 줄바꿈과 들여쓰기는 `package.json`에서 추론해 두 파일을 맞춘다.
- 루트 프로젝트는 `packages`의 빈 문자열 키(`""`)로 기록된다. `dev`·`optional`·`devOptional` 표시는 그 패키지가 어느 의존성 트리에 속하는지 알려 준다.

## 숨은 lock 파일을 쓰는 순서
1. npm v7 이후는 `node_modules/.package-lock.json`(숨은 lock 파일)을 먼저 확인한다.
2. 그 파일이 가리키는 패키지 폴더가 모두 있고, 목록에 없는 폴더가 없고, 파일 수정 시각이 폴더들보다 늦지 않은지 본다.
3. 조건을 모두 만족하면 `node_modules` 전체를 읽는 대신 이 파일의 트리 정보를 쓴다.
4. 다른 도구가 트리를 바꾼 것이 감지되면 숨은 lock 파일을 무시한다.

이 순서는 `node_modules`를 반복해서 훑지 않으려는 것이라, 숨은 lock 파일은 가장 최근 트리 변경 때 만들어진 경우에만 믿는다.

## 주의
- npm v6 이하가 만든 lock 파일은 설치 중에 빠진 정보를 `node_modules`나 레지스트리에서 채워 자동으로 갱신된다.
- `npm ci`는 lock 파일대로만 설치하므로, 의존성을 바꾼 PR에는 `package.json`과 lock 파일을 같은 커밋에 넣기를 권한다.', '## 설계 의도
범위(`package.json`)와 결과(`package-lock.json`)를 나눠, 업데이트할 때는 범위 안에서 새 버전을 받고 평소에는 기록된 트리를 그대로 재현한다. 사람이 읽을 수 있는 형식이라 의존성 변화가 PR diff에 드러나는 것도 의도다.

## 다른 선택지
- `npm-shrinkwrap.json`: 형식은 같지만 배포 패키지에 함께 실을 수 있다. `package-lock.json`은 배포되지 않고 루트가 아닌 곳에서는 무시된다. 둘 다 있으면 shrinkwrap이 우선한다. 앱 저장소에는 보통 `package-lock.json`이면 된다.
- 숨은 lock 파일 `node_modules/.package-lock.json`(npm v7 이후)은 트리 정보 캐시다. `node_modules`를 손으로 고쳤다면 이 파일을 지워야 한다.

## 위험
- `lockfileVersion`은 npm 버전에 따라 다르다(v5·v6은 1, v7·v8은 2, v9 이후는 3). 팀원끼리 npm 메이저 버전이 다르면 lock 파일 형식이 오가며 큰 diff가 생길 수 있다.
- npm v7은 `packages` 절이 있으면 lockfileVersion 1용 `dependencies` 절을 무시하지만, v6과 오갈 수 있게 그 절도 계속 갱신한다.',
 '# 1) 의존성을 추가하면 package.json과 package-lock.json이 함께 바뀐다
npm install axios
npm install -D vitest
git add package.json package-lock.json
git commit -m "build(fe): axios, vitest 추가"

# 2) 팀원·CI·Docker 빌드에서는 lock 파일 그대로 깨끗하게 설치
npm ci

# 3) package.json만 고치고 lock 파일을 갱신하지 않았다면 npm ci가 실패한다
#    → npm install 로 lock 파일을 맞춘 뒤 두 파일을 같이 커밋한다
npm install
git status

# 4) 운영 이미지처럼 dev 의존성이 필요 없을 때
npm ci --omit=dev',
 'PUBLISHED', 'SEED', 'https://docs.npmjs.com/cli/v11/configuring-npm/package-lock-json'),

-- data/seed/concepts/tooling/vite-env-mode.md
('Vite 환경 변수와 모드 (import.meta.env)', 'tooling', 'JUNIOR',
 'Vite는 `.env` 파일의 값 가운데 `VITE_`로 시작하는 것만 `import.meta.env`로 클라이언트 코드에 넘긴다. 모드(`development`·`production` 등)에 따라 `.env.[mode]` 파일을 골라 읽어 환경별 설정을 나눈다.',
 'Vite 환경 변수는 "개발할 때는 이 주소, 배포할 때는 저 주소"처럼 상황마다 다른 값을 파일로 나눠 두는 방법이에요. 이름이 `VITE_`로 시작하는 값만 화면 코드에서 꺼내 쓸 수 있어요.', 'Vite는 `.env`·`.env.local`·`.env.[mode]`·`.env.[mode].local`을 읽고 `VITE_` 접두사 변수만 `import.meta.env`에 문자열로 넣는다. 모드는 dev가 `development`, build가 `production`이고 `--mode`로 바꾼다.', '접두사 화이트리스트로 서버 전용 값이 번들에 새는 것을 기본으로 막고, 빌드 때 정적으로 치환해 tree-shaking을 얻는다. 대신 런타임에 값을 바꿀 수 없고, 노출된 `VITE_` 값은 비밀이 될 수 없다.',
 '## 핵심
- 기본 상수: `import.meta.env.MODE`(현재 모드), `BASE_URL`, `PROD`, `DEV`, `SSR`.
- `VITE_` 접두사가 붙은 변수만 클라이언트에 노출된다. `DB_PASSWORD` 같은 변수는 클라이언트에서 `undefined`다.
- 값은 모두 **문자열**이다. 숫자·불리언은 직접 변환한다.
- `vite`(dev)는 `development` 모드, `vite build`는 `production` 모드가 기본이고 `--mode`로 바꾼다.

## 주의
- **`VITE_` 변수는 빌드 때 클라이언트 번들에 들어간다.** API 키 같은 비밀값을 `VITE_`로 두면 브라우저에서 누구나 볼 수 있다. 비밀값은 백엔드에 둔다.
- `.env.local`·`.env.[mode].local`처럼 `*.local` 파일은 로컬 전용이므로 git에서 제외한다.
- `.env`를 바꾸면 개발 서버를 다시 시작해야 반영된다.',
 'Vite 환경 변수는 옷장 서랍과 비슷해요. "개발용" 서랍에는 내 컴퓨터의 백엔드 주소를, "배포용" 서랍에는 실제 서버 주소를 넣어 두면, Vite가 지금 상황에 맞는 서랍을 열어 줘요. 서랍은 `.env.development`, `.env.production` 같은 파일이에요. 코드에서는 `import.meta.env.VITE_API_BASE_URL`처럼 꺼내 써요. 다만 이름이 `VITE_`로 시작하는 값만 화면 코드로 넘어와요. 그리고 이 값은 브라우저에 그대로 실리기 때문에 비밀번호나 API 키를 넣으면 안 돼요. 프론트엔드가 백엔드 주소를 알아야 할 때 처음 보게 돼요.

## 용어
- 환경 변수: 코드 밖에서 넣어 주는 설정 값이에요.
- 모드: 지금이 개발(`development`)인지 배포(`production`)인지 같은 상황 이름이에요.
- 번들: 브라우저로 보내기 위해 하나로 묶은 결과 파일이에요.', '## 파일을 읽는 순서
- `.env`와 `.env.local`은 항상 읽고, `.env.[mode]`와 `.env.[mode].local`은 그 모드일 때만 읽는다.
- 같은 이름이면 모드 전용 파일이 공통 파일을 덮는다. 공통 파일에만 있는 변수는 그대로 쓸 수 있다.
- Vite를 실행할 때 이미 설정된 환경 변수가 가장 우선이고 `.env` 파일이 덮어쓰지 않는다.

## 왜 이 순서인가
공통 값은 `.env`에, 환경별 차이는 `.env.[mode]`에, 내 PC에서만 쓸 값은 `.local`에 두면 겹치는 부분만 덮어쓰는 구조가 된다. CI나 배포 환경에서 실제 환경 변수로 넣은 값이 가장 강한 것도 같은 이유다.

## 모드와 NODE_ENV
- 둘은 다른 개념이다. `vite build --mode staging`은 `.env.staging`을 읽지만 `NODE_ENV`는 `production`으로 남는다.
- 반대로 `NODE_ENV=development vite build`는 `NODE_ENV`만 바꾸고 모드는 `production`이다.

## 주의
- `import.meta.env.VITE_TIMEOUT === 3000`은 항상 거짓이다. 값이 문자열이므로 `Number()`로 바꾼다.
- TypeScript에서 자동 완성이 필요하면 `src/vite-env.d.ts`에서 `ImportMetaEnv`를 확장한다. 그 파일에 `import` 문이 있으면 확장이 동작하지 않는다.', '## 설계 의도
`VITE_` 접두사는 노출할 변수를 명시적으로 고르게 하는 장치다. 같은 `.env`에 서버 전용 값이 섞여 있어도 접두사가 없으면 클라이언트에 실리지 않는다. 값은 빌드 때 정적으로 치환되므로 `if (import.meta.env.DEV)` 같은 분기가 운영 번들에서 제거된다. 대가는 빌드 결과에 값이 박힌다는 점이다. 배포 후 값을 바꾸려면 다시 빌드해야 하고, 노출된 값은 비밀로 취급할 수 없다.

## 다른 선택지
- `envPrefix`로 접두사를 바꿀 수 있다. 접두사를 넓히면 그만큼 새어 나갈 범위도 넓어진다.
- HTML에서는 `%VITE_APP_TITLE%` 형식으로 값을 넣을 수 있다. 없는 이름은 JS와 달리 `undefined`가 아니라 그대로 남는다.

## 위험
- 비밀값은 백엔드나 서버리스 함수에 두라는 것이 문서의 권고다. 프론트엔드에서 외부 API를 직접 부르려고 키를 `VITE_`로 두는 AI 코드는 키를 공개하는 것과 같다.
- 변수 확장(dotenv-expand)에서 뒤에 정의된 변수를 먼저 참조하는 방식은 Vite에서는 되지만 셸이나 docker compose에서는 안 된다. 문서도 이 패턴을 피하라고 한다.',
 '# .env  (모든 모드 공통, 커밋해도 되는 값만)
VITE_APP_TITLE=VibeNote

# .env.development  (npm run dev)
VITE_API_BASE_URL=http://localhost:8080
VITE_TIMEOUT_MS=5000

# .env.production  (npm run build)
VITE_API_BASE_URL=https://api.example.com
VITE_TIMEOUT_MS=10000

# 이렇게 쓰면 안 된다: 번들에 그대로 실려 브라우저에서 보인다
# VITE_OPENAI_API_KEY=sk-...

// src/api/config.js
const env = import.meta.env;

export const apiConfig = {
  baseUrl: env.VITE_API_BASE_URL,
  // 값은 항상 문자열이므로 숫자로 바꾼다
  timeoutMs: Number(env.VITE_TIMEOUT_MS ?? ''5000''),
  title: env.VITE_APP_TITLE,
};

if (env.DEV) {
  // 빌드(production) 결과에서는 이 분기가 제거된다
  console.log(''mode:'', env.MODE, ''api:'', apiConfig.baseUrl);
}

// VITE_ 접두사가 없는 변수는 클라이언트에서 undefined다
// console.log(env.DB_PASSWORD); // undefined',
 'PUBLISHED', 'SEED', 'https://vite.dev/guide/env-and-mode'),

-- ───────────── typescript ─────────────

-- data/seed/concepts/typescript/everyday-types.md
('기본 타입과 타입 추론', 'typescript', 'BEGINNER',
 'TypeScript의 기본 타입(`string`·`number`·`boolean`·배열)과 유니언을 쓰는 법, 그리고 표기하지 않아도 초깃값과 호출 위치에서 타입을 알아내는 타입 추론을 다룬다.',
 '타입은 변수에 붙이는 "여기엔 글자만", "여기엔 숫자만" 같은 이름표예요. 이름표를 직접 안 붙여도 처음 넣은 값을 보고 TypeScript가 알아서 붙여 줘요.', '`let age: number`처럼 이름 뒤에 타입을 적고, 초깃값·콜백 호출 위치에서 타입을 추론한다. `number[]`·`string | number`·리터럴 유니언으로 값의 범위를 정한다.', '표기는 함수 매개변수 같은 경계에 두고 나머지는 추론에 맡겨 표기량을 줄인다. 대신 추론이 실패한 자리는 조용히 `any`가 되어 검사에서 빠지는 대가가 있다.',
 '## 핵심
- 원시 타입은 소문자 `string`·`number`·`boolean`을 쓴다. `number` 하나가 모든 숫자를 덮고 `int`·`float`은 없다.
- 배열은 `number[]`와 `Array<number>` 두 표기가 같다. `[number]`는 배열이 아니라 튜플이다.
- 타입 표기는 이름 뒤에 `: 타입`으로 붙인다. 초깃값이 있으면 `let msg = "hi"`처럼 표기 없이도 `string`으로 추론된다.
- 함수는 매개변수마다 타입을 적고, 반환 타입은 보통 추론된다. `names.forEach(s => ...)`처럼 호출 위치에서 매개변수 타입이 정해지기도 한다 (문맥적 타입).
- 유니언 `number | string`은 둘 중 하나를 받고, `"left" | "right"` 같은 리터럴 유니언은 정해진 값만 받는다.

## 주의
- 대문자 `String`·`Number`·`Boolean`은 거의 쓰지 않는 내장 타입을 가리킨다. AI 코드에서 보이면 소문자로 바꾼다.
- 유니언 값에는 모든 멤버에 유효한 연산만 쓸 수 있다. `string | number`에 `toUpperCase()`를 바로 부르면 오류다.
- 추론할 타입이 없는 자리는 `any`가 되어 타입 검사가 꺼진다. `noImplicitAny`가 이를 오류로 알린다.',
 '타입은 서랍에 붙인 이름표 같아요. ''양말'' 서랍에 컵을 넣으려 하면 바로 알아차리듯이, TypeScript는 글자만 넣기로 한 변수에 숫자를 넣으려 하면 코드를 실행하기 전에 알려 줘요. 이름표를 일일이 붙이지 않아도 처음 넣은 값을 보고 TypeScript가 알아서 붙여 주는데, 이것을 타입 추론이라고 해요.

## 용어
- 타입: 값의 종류예요. 글자는 `string`, 숫자는 `number`, 참·거짓은 `boolean`이에요.
- 타입 표기: `let age: number`처럼 이름 뒤에 콜론과 타입을 적는 거예요.
- 타입 추론: `let age = 20`처럼 표기가 없어도 값에서 `number`를 알아내는 거예요.
- 배열 타입: `string[]`는 글자들이 담긴 배열이에요.
- 유니언: `number | string`은 ''숫자 또는 글자''라는 뜻이에요.

## 언제 보나요
AI가 만든 `.ts` 파일에서 `function find(id: number)`처럼 매개변수 뒤에 붙은 `: number`를 가장 먼저 보게 돼요. 정수와 실수를 나누는 타입은 따로 없고 `number` 하나로 써요.', '## 핵심
- 원시 타입은 소문자 `string`·`number`·`boolean`이다. 대문자 `String`·`Number`는 거의 쓰지 않는 내장 타입이다.
- 배열은 `number[]`와 `Array<number>`가 같은 타입이다.
- `const`로 선언한 문자열은 리터럴 타입(`"Hello"`)이 되고, `let` 문자열은 `string`이 된다.

## 순서
1. 변수는 선언할 때 초깃값에서 타입이 정해진다 (`let msg = "hi"` → `string`).
2. 함수를 호출하면 매개변수 표기로 인자를 검사한다. `greet(name: string)`에 `greet(42)`는 오류이고, 표기가 없어도 인자 개수는 검사한다.
3. 반환 타입은 `return` 문에서 추론되고, 값을 돌려주는 `async` 함수는 `Promise<number>`처럼 된다.
4. 콜백은 호출하는 쪽이 매개변수 타입을 정해 준다. `names.forEach(s => ...)`에서 `s`는 `string`이다.

타입이 선언 지점에서 먼저 정해지므로, 그 뒤의 사용을 모두 그 타입에 맞춰 검사할 수 있다.

## 주의
- `string | number` 값에 `id.toUpperCase()`는 오류다. `typeof id === "string"`으로 좁힌 뒤 쓴다. `number[] | string`의 `slice`처럼 모든 멤버에 있는 메서드는 좁히지 않아도 된다.
- 객체 타입에서 타입을 적지 않은 속성은 `any`가 된다.', '## 설계 의도
표기는 이름 뒤에 붙이고, 초깃값이나 호출 위치로 알 수 있는 타입은 추론에 맡긴다. 그래서 생각보다 적은 표기로 검사가 동작한다. 반환 타입은 대개 추론되지만, 문서 역할을 하거나 실수로 반환 타입이 바뀌는 것을 막으려고 명시하기도 한다.

## 다른 선택지
고정된 값 집합은 리터럴 유니언(`"left" | "right" | "center"`)으로 표현할 수 있다. enum도 있지만 타입만이 아니라 언어와 런타임에 값을 더하는 기능이라, 문서는 존재를 알되 조심해서 쓰라고 한다.

## 위험
추론할 타입이 없는 자리는 `any`로 떨어져 검사가 꺼진다. 또 객체 속성은 넓혀서 추론된다. `const req = { method: "GET" }`의 `req.method`는 `"GET"`이 아니라 `string`이라서, `"GET" | "POST"`를 받는 함수에 넘기면 오류가 난다. `const`로 선언했다고 속성까지 리터럴 타입이 되지는 않는다는 점을 기억한다.',
 '// 초깃값에서 추론: userName은 string, count는 number
let userName = "Alice";
let count = 0;

// 배열 두 가지 표기는 같은 타입
const scores: number[] = [90, 85];
const tags: Array<string> = ["ts", "js"];

// 매개변수는 표기, 반환 타입은 명시 (생략해도 string으로 추론된다)
function greet(person: string, times: number): string {
  return `${person}님 안녕하세요 `.repeat(times);
}
// greet(42, 1); // 이렇게 쓰면 오류: number는 string 매개변수에 넣을 수 없다

// 문맥적 타입: s는 string으로 정해진다
tags.forEach((s) => console.log(s.toUpperCase()));

// 유니언: 모든 멤버에 있는 연산만 바로 쓸 수 있다
function printId(id: number | string) {
  // console.log(id.toUpperCase()); // 오류: number에는 toUpperCase가 없다
  if (typeof id === "string") {
    console.log(id.toUpperCase());
  } else {
    console.log(id.toFixed(0));
  }
}

// 리터럴 유니언: 정해진 값만 허용
type Align = "left" | "right" | "center";
function align(text: string, a: Align): string {
  return `${a}:${text}`;
}
align("제목", "center");
// align("제목", "centre"); // 오류: "centre"는 Align이 아니다

// const 문자열은 리터럴 타입, let 문자열은 string
const fixed = "Hello"; // 타입 "Hello"
let changeable = "Hello"; // 타입 string
changeable = "Bye";

count = scores.length;
console.log(greet(userName, count), fixed, changeable);
printId(101);',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/everyday-types.html'),

-- data/seed/concepts/typescript/mapped-types.md
('keyof와 매핑된 타입', 'typescript', 'SENIOR',
 '매핑된 타입은 `keyof`로 얻은 키 유니언을 `[P in keyof T]`로 돌며 각 속성을 바꿔 새 객체 타입을 만드는 제네릭 타입이다. 속성 타입·`readonly`·`?`·키 이름을 한꺼번에 변환한다.',
 '매핑된 타입은 객체 타입의 모든 칸에 같은 규칙을 한 번에 적용하는 ''일괄 변환'' 도구예요. "모든 칸을 참·거짓으로", "모든 칸 이름 앞에 get 붙이기" 같은 일을 해요.', '`[P in keyof T]`로 `T`의 키를 돌며 값 타입 `T[P]`를 바꾸고, `-readonly`·`-?`로 수정자를 빼며, `as`로 키 이름을 바꾸거나 `never`로 걸러 낸다.', '매핑된 타입은 속성 목록을 손으로 복제하지 않고 원본에서 계산해 동기화를 보장한다. 대신 `as`·조건부 타입이 겹치면 결과 모양이 코드에 보이지 않아 읽기 어려워진다.',
 '## 핵심
- `{ [P in keyof Type]: boolean }`은 `Type`의 모든 속성을 `boolean`으로 바꾼 타입이다.
- 수정자 앞에 `-`를 붙이면 빼고 `+`를 붙이면 더한다. 생략하면 `+`로 본다. `-readonly`는 읽기 전용을, `-?`는 선택을 없앤다.
- `as` 절(TypeScript 4.1부터)로 키 이름을 바꾼다. 템플릿 리터럴 타입과 `Capitalize`로 `getName` 같은 키를 만든다.
- `as` 절에서 키를 `never`로 보내면 그 속성이 빠진다 (`as Exclude<P, "kind">`).

## 주의
- 키 유니언은 `keyof`가 아니어도 된다. 임의 타입의 유니언을 돌며 키를 만들 수 있다.
- `as` 절과 조건부 타입이 겹치면 결과 모양이 코드에 보이지 않는다. AI가 만든 복잡한 매핑 타입은 결과 타입을 주석으로 적어 두고 읽는다.',
 '매핑된 타입은 스프레드시트에서 한 열 전체에 같은 수식을 채우는 것과 비슷해요. 칸마다 일일이 고치지 않고 ''모든 칸에 이 규칙을 적용해''라고 한 번만 적으면 돼요. 객체 타입의 속성이 몇 개든, 모든 속성에 같은 변환을 해서 새 타입을 만들어 줘요.

## 용어
- `keyof T`: 타입 `T`의 속성 이름들을 모은 유니언이에요.
- `[P in ...]`: 유니언에서 키를 하나씩 꺼내 `P`에 넣으며 도는 문법이에요.
- `T[P]`: `T`에서 속성 `P`의 타입이에요.
- 수정자: 속성에 붙는 `readonly`(고칠 수 없음)와 `?`(없어도 됨)예요.

## 언제 보나요
라이브러리의 타입 정의나 AI가 만든 공통 타입 파일에서 `{ [K in keyof T]: ... }` 모양을 보게 돼요. 처음에는 낯설지만, ''원래 타입의 모든 속성에 무엇을 하는가''만 찾으면 읽을 수 있어요.', '## 핵심
- `type OptionsFlags<Type> = { [Property in keyof Type]: boolean }`은 모든 속성을 `boolean`으로 바꾼다.
- `CreateMutable<Type>`은 `-readonly`로 읽기 전용을 없애고, `Concrete<Type>`은 `-?`로 모든 속성을 필수로 만든다.
- `Getters<Type>`은 `as` 절과 템플릿 리터럴 타입으로 `name`을 `getName` 메서드로 바꾼다. 핸드북 예제는 키를 `Capitalize<string & Property>`처럼 `string`과 교차해 넘긴다.
- `as Exclude<Property, "kind">`는 `kind` 키를 `never`로 보내 결과에서 뺀다.

## 순서
1. `keyof T`로 키 유니언을 만든다.
2. `in`이 키를 하나씩 `P`에 넣는다.
3. `as` 절이 있으면 키를 새 이름으로 바꾸고, `never`가 된 키는 결과에서 빠진다.
4. 수정자(`readonly`, `?`와 앞의 `+`/`-`)와 값 타입(`T[P]` 등)을 적용한다.

읽을 때는 1~3단계로 결과의 키 목록을 먼저 확정하고 4단계로 값을 보면, 결과 객체의 모양을 머릿속에 그리기 쉽다.

## 주의
- 수정자 앞 기호를 생략하면 `+`로 취급된다.
- 키 이름 바꾸기(`as`)는 TypeScript 4.1부터 쓸 수 있다.', '## 설계 의도
매핑된 타입은 인덱스 시그니처 문법을 바탕으로, 정해진 키 유니언을 돌며 새 객체 타입을 계산한다. 원본 타입에서 파생하므로 속성이 추가·삭제되면 결과도 따라간다. 대신 결과 모양이 소스에 펼쳐져 있지 않아, 읽는 사람이 변환 규칙을 머릿속에서 실행해야 한다.

## 다른 선택지
- 키를 걸러야 하면 `as` 절에서 조건부 타입으로 `never`를 만들어 뺀다 (예제의 `RemoveKind`).
- 키 유니언이 꼭 `keyof`일 필요는 없다. `EventConfig`처럼 이벤트 타입들의 유니언을 돌며 각 `kind` 값을 키로 쓰는 핸들러 객체를 만들 수 있다.
- 값 쪽에 조건부 타입을 넣으면 속성 타입에 따라 다른 결과를 낸다. 예를 들어 `pii: true`인 속성만 `true`로 표시하는 타입을 만들 수 있다.

## 위험
`-readonly`로 만든 가변 타입은 원래 잠가 둔 속성을 바꿀 수 있는 경로를 열어 주므로, 쓰는 범위를 좁혀 둔다. 조건부 타입까지 겹친 매핑은 결과 타입을 주석이나 테스트용 대입으로 고정해 두어야 의도와 어긋날 때 알아챌 수 있다.',
 '// 1) 모든 속성의 타입을 boolean으로 바꾸기
type OptionsFlags<T> = {
  [P in keyof T]: boolean;
};
type Features = { darkMode: () => void; newUserProfile: () => void };
type FeatureFlags = OptionsFlags<Features>; // { darkMode: boolean; newUserProfile: boolean }

// 2) 수정자 빼기: -readonly, -?
type CreateMutable<T> = { -readonly [P in keyof T]: T[P] };
type Concrete<T> = { [P in keyof T]-?: T[P] };

type LockedAccount = { readonly id: string; readonly name: string };
type UnlockedAccount = CreateMutable<LockedAccount>;

type MaybeUser = { id: string; name?: string; age?: number };
type User = Concrete<MaybeUser>;

// 3) as로 키 이름 바꾸기 + 템플릿 리터럴 타입
type Getters<T> = {
  [P in keyof T as `get${Capitalize<string & P>}`]: () => T[P];
};
type Person = { name: string; age: number };
type PersonGetters = Getters<Person>; // { getName: () => string; getAge: () => number }

// 4) never로 키 걸러내기
type RemoveKind<T> = { [P in keyof T as Exclude<P, "kind">]: T[P] };
type Circle = { kind: "circle"; radius: number };
type CircleProps = RemoveKind<Circle>; // { radius: number }

// 5) keyof가 아닌 유니언을 돌기: 이벤트 kind마다 핸들러
type SquareEvent = { kind: "square"; x: number };
type CircleEvent = { kind: "circle"; radius: number };
type EventConfig<E extends { kind: string }> = {
  [Ev in E as Ev["kind"]]: (event: Ev) => void;
};
type Handlers = EventConfig<SquareEvent | CircleEvent>;

const flags: FeatureFlags = { darkMode: true, newUserProfile: false };
const acc: UnlockedAccount = { id: "a1", name: "민지" };
acc.name = "준"; // readonly가 빠져서 대입 가능
const user: User = { id: "u1", name: "민지", age: 20 };
// const bad: User = { id: "u2" }; // 이렇게 쓰면 오류: name·age가 필요하다
const getters: PersonGetters = { getName: () => "민지", getAge: () => 20 };
const props: CircleProps = { radius: 3 };
const handlers: Handlers = {
  square: (e) => console.log(e.x),
  circle: (e) => console.log(e.radius),
};
console.log(flags, acc, user, getters.getName(), props.radius, handlers);',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/mapped-types.html'),

-- data/seed/concepts/typescript/narrowing.md
('타입 좁히기와 판별 유니언', 'typescript', 'JUNIOR',
 '타입 좁히기는 `typeof`·`in`·`instanceof`·비교 같은 검사를 보고 유니언 값의 타입을 분기 안에서 더 구체적으로 정하는 동작이다. 멤버마다 값이 다른 `kind` 같은 판별 속성을 두면, 그 값을 검사하는 것만으로 멤버가 정해져 `!` 단언 없이 속성을 쓸 수 있다.',
 '타입 좁히기는 "숫자 또는 글자"인 값을 `if`로 확인한 뒤, 그 안에서는 "이제 글자야"라고 TypeScript가 알아듣는 거예요. 확인 없이 숫자만 받는 기능에 넘기면 TypeScript가 오류로 알려 줘요.', '`typeof`·`instanceof`·`in`·`===`·`switch` 검사와 `pet is Fish` 서술어가 분기 안의 유니언 타입을 좁힌다. 공통 판별 속성 `kind`의 값을 검사하면 유니언이 그 값을 가진 멤버로 좁혀진다.', '선택 속성을 모은 한 `Shape` 대신 `kind` 값이 다른 멤버 타입으로 나누면 컴파일러가 `kind`만 보고 속성 존재를 알아 `!`가 필요 없다. 이 인코딩은 `strictNullChecks` 설정과 상관없이 오류를 내고, `never` 대입으로 빠진 경우도 검사한다.',
 '## 핵심
- `typeof x === "string"`, `x instanceof Date`, `"swim" in animal`, `x === null` 같은 검사가 분기 안의 타입을 좁힌다.
- TypeScript는 `return`·대입을 따라 도달 가능한 경로를 분석해(제어 흐름 분석) 지점마다 타입을 다르게 본다.
- 판별 유니언: `Shape`를 `kind` 값이 서로 다른 `Circle`·`Square`의 유니언으로 나누면 `kind`가 판별 속성이 되고, `shape.kind === "circle"` 검사로 `Circle`만 남는다.
- `pet is Fish` 형태의 타입 서술어 함수로 직접 만든 검사도 좁히기에 쓴다.

## 주의
- `typeof null`은 `"object"`라서 `typeof x === "object"`만으로는 `null`이 빠지지 않는다.
- `if (strs)` 같은 참·거짓 검사로 감싸면 빈 문자열을 제대로 처리하지 못하는 실수가 생기기 쉽다.
- 선택 속성(`radius?`)에 붙인 `!` 단언은 코드를 옮기면 틀리기 쉬우니, AI 코드에서 보이면 멤버를 나눈 판별 유니언으로 바꿀 수 있는지 살펴보자.',
 '타입 좁히기는 공항 보안 검색대에 비유해 볼 수 있어요. 검색대를 지나기 전에는 ''누군가의 가방''이지만 지나고 나면 ''확인된 가방''이 된다고 생각하면 쉬워요. `string | number`인 값도 `if (typeof id === "string")`을 통과하면 그 안에서는 `string`으로 다뤄져서 `toUpperCase()` 같은 글자 기능을 쓸 수 있어요.

## 용어
- 유니언: `padding: number | string`처럼 값이 숫자일 수도, 글자일 수도 있다고 적은 타입이에요.
- 타입 가드: `typeof padding === "number"`처럼 TypeScript가 타입을 좁히는 데 쓰는 특별한 검사예요. `typeof`, `instanceof`, `in` 등이 있어요.
- 좁히기: 선언한 타입보다 더 구체적인 타입으로 다듬는 과정이에요.
- 판별 유니언: 멤버마다 공통 속성 `kind`에 서로 다른 값(`"circle"`, `"square"`)을 둬서 그 값으로 어느 타입인지 가리는 유니언이에요.

## 언제 보나요
AI가 만든 코드에서 `switch (shape.kind)`나 `if (typeof value === "string")` 같은 분기가 보이면 좁히기라고 생각하고 읽어 보세요. TypeScript는 이런 분기의 갈래마다 값의 타입을 따로 알아내요.', '## 핵심
- `typeof`가 돌려주는 값은 `"string"`·`"number"`·`"bigint"`·`"boolean"`·`"symbol"`·`"undefined"`·`"object"`·`"function"`이다.
- `x != null`(느슨한 비교)은 `null`과 `undefined`를 함께 걸러 낸다.
- `"swim" in animal`은 `swim` 속성이 있는 멤버로 좁히고, 그 속성이 선택인 타입은 양쪽 분기에 다 남는다.
- `function isFish(pet: Fish | Bird): pet is Fish`가 `true`를 돌려주면 호출한 쪽에서 `Fish`로 좁혀진다.

## 순서
1. `padding: number | string`처럼 선언한 타입에서 출발해, 프로그램이 실행될 수 있는 경로를 따라간다.
2. 검사·`return`·대입을 만날 때마다 그 지점의 타입을 좁힌다. `number` 분기에서 `return`하면 그 아래에는 `string`만 남는다.
3. if/else가 다시 만나는 지점에서는 각 분기의 타입이 다시 합쳐진다.

좁혀진 타입은 경로마다 다르지만, 대입이 맞는지는 언제나 처음 선언한 타입으로 검사한다. 그래서 `string | number` 변수에 `true`를 넣으면 좁히기와 상관없이 오류다.

## 주의
- `typeof strs === "object"`로 배열을 확인해도 `null`이 남는다. `strs && typeof strs === "object"`처럼 함께 검사한다.
- 본문을 `if (strs)`로 감싼 `printAll`은 빈 문자열을 제대로 처리하지 못하니, `null`만 막는 구체적인 비교를 쓴다.', '## 설계 의도
`kind: "circle" | "square"`와 선택 속성 `radius?`·`sideLength?`를 한 타입에 넣으면, `kind`를 확인해도 컴파일러는 `radius`가 있다고 알 수 없다. 멤버를 `Circle { kind: "circle"; radius: number }`와 `Square`로 나누면 `kind` 검사만으로 필요한 속성이 보장된다. 타입 정의가 늘어나는 대신 단언 없이 안전해진다.

## 다른 선택지
- `shape.radius!`로 오류를 없앨 수 있지만, 코드가 바뀌면 깨지기 쉽다.
- 값의 모양을 직접 판별해야 하면 `pet is Fish` 같은 타입 서술어나 단언 함수를 쓴다.

## 위험과 대비
`Shape`를 `Circle | Square | Triangle`로 넓히고 `switch`에 `Triangle` 분기를 넣지 않으면 `default`에 `Triangle`이 남는다. `default`에 `const _exhaustiveCheck: never = shape;`를 두면 처리하지 않은 멤버가 `never`에 대입되지 않아 컴파일 오류로 드러난다. `never`에는 `never` 말고 어떤 타입도 대입할 수 없기 때문이다. 또 `strictNullChecks`가 꺼져 있으면 선택 속성 접근이 오류 없이 통과해서, 첫 번째 설계의 문제가 보이지도 않는다.',
 '// Adapted from TypeScript Handbook "Narrowing" (CC BY 4.0, https://www.typescriptlang.org/docs/handbook/2/narrowing.html)
interface Circle {
  kind: "circle";
  radius: number;
}
interface Square {
  kind: "square";
  sideLength: number;
}
type Shape = Circle | Square;

// 판별 유니언: kind를 검사하면 멤버가 정해진다
function getArea(shape: Shape): number {
  switch (shape.kind) {
    case "circle":
      return Math.PI * shape.radius ** 2; // 여기서 shape는 Circle
    case "square":
      return shape.sideLength ** 2; // 여기서 shape는 Square
    default: {
      // 모든 멤버를 처리하면 shape는 never. 새 멤버를 빠뜨리면 이 줄이 오류가 된다
      const _exhaustiveCheck: never = shape;
      return _exhaustiveCheck;
    }
  }
}

// typeof와 참·거짓 검사: typeof null도 "object"라 함께 걸러야 한다
function printAll(strs: string | string[] | null) {
  if (strs && typeof strs === "object") {
    for (const s of strs) console.log(s);
  } else if (typeof strs === "string") {
    console.log(strs);
  }
}

// in 연산자와 타입 서술어
type Fish = { swim: () => void };
type Bird = { fly: () => void };

function isFish(pet: Fish | Bird): pet is Fish {
  return "swim" in pet;
}

function move(pet: Fish | Bird) {
  if (isFish(pet)) {
    pet.swim(); // Fish
  } else {
    pet.fly(); // Bird
  }
}

// instanceof
function format(x: Date | string): string {
  return x instanceof Date ? x.toISOString() : x.toUpperCase();
}

console.log(getArea({ kind: "circle", radius: 2 }), format(new Date()));
printAll(["a", "b"]);
move({ swim: () => console.log("헤엄") });',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/narrowing.html'),

-- data/seed/concepts/typescript/object-types-interface.md
('객체 타입 (interface·type 별칭)', 'typescript', 'BEGINNER',
 '객체 타입은 객체가 가질 속성 이름과 타입을 정한다. `interface`나 `type` 별칭으로 이름을 붙여 재사용하고, `?`·`readonly`로 선택 속성과 읽기 전용 속성을 표시한다.',
 '객체 타입은 "이 객체에는 이름(글자)과 나이(숫자)가 있어야 해요"라고 적어 둔 설계도예요. 설계도에 이름을 붙여 두면 여러 곳에서 다시 쓸 수 있어요.', '`interface User { id: number; email?: string }`나 `type Point = { x: number }`로 객체 모양을 정한다. `extends`·`&`로 합치고 `readonly`로 재대입을 막는다.', 'interface 확장은 같은 이름 속성의 타입 충돌을 오류로 알리고, 교차 타입은 충돌을 오류 없이 합쳐 `never`를 만든다. 어느 쪽으로 합칠지가 문제를 언제 발견하는지를 정한다.',
 '## 핵심
- 객체 타입은 `{ name: string; age: number }`처럼 그 자리에 바로 쓰거나, `interface`·`type` 별칭으로 이름을 붙여 쓴다.
- `?`가 붙은 속성은 생략할 수 있다. 값을 넣으면 선언한 타입과 맞아야 한다.
- `interface B extends A`는 A의 속성을 가져와 새 속성을 더한다. 여러 타입을 한 번에 확장할 수도 있다.
- 교차 타입 `A & B`는 두 타입의 속성을 모두 가진 타입을 만든다.
- 이름을 미리 모르는 키는 인덱스 시그니처 `[key: string]: number`로 표현한다.

## 주의
- `readonly`는 타입 검사에서 그 속성의 재대입만 막고 런타임에는 영향이 없다. 속성 안의 객체까지 불변이 되지는 않는다.
- 객체 리터럴에 타입에 없는 속성(오타 `colour` 등)을 쓰면 초과 속성 오류가 난다. 대부분 진짜 버그이므로 AI 코드처럼 `as`로 덮지 말고 속성 이름부터 확인한다.',
 '객체 타입은 택배 상자에 붙은 내용물 목록 같아요. 목록에 ''책 1권, 펜 1개''라고 적혀 있으면 상자를 열기 전에도 무엇이 들어 있는지 알 수 있죠. TypeScript도 `{ name: string; age: number }`처럼 적어 두면 그 객체에 `name`과 `age`가 있다고 보고 검사해요.

## 용어
- 속성: 객체 안의 `이름: 값` 한 쌍이에요.
- `interface`: 객체 모양에 이름을 붙이는 문법이에요. `interface User { ... }`처럼 써요.
- `type` 별칭: `type Point = { ... }`처럼 타입에 이름을 붙이는 문법이에요. 객체가 아닌 타입에도 쓸 수 있어요.
- 선택 속성: `email?: string`처럼 `?`를 붙이면 없어도 되는 속성이 돼요.
- `readonly`: 다시 대입할 수 없는 속성이에요.

## 언제 보나요
AI가 만든 코드에서 서버 응답 모양을 `interface UserResponse`로 정의하거나, 함수가 받는 옵션을 `type Options`로 적어 둔 곳에서 자주 보게 돼요. 이 정의를 먼저 읽으면 그 객체를 쓰는 코드가 훨씬 잘 읽혀요.', '## 핵심
- 쓰는 법은 세 가지다: 그 자리의 익명 객체 타입, `interface`, `type` 별칭. 객체 모양에는 둘 다 쓸 수 있고, `type`은 객체가 아닌 타입도 표현한다.
- `strictNullChecks`에서 선택 속성을 읽으면 `T | undefined`가 된다. 구조 분해 기본값(`{ xPos = 0 }`)을 주면 함수 안에서는 값이 항상 있다.
- 문자열 인덱스 시그니처가 있으면 이름 붙은 속성도 모두 그 값 타입과 맞아야 한다.

## 순서
1. `interface`·`type`으로 모양을 선언한다.
2. 객체 리터럴을 그 타입의 변수에 넣거나 인자로 넘기면, 타입에 없는 속성이 있을 때 초과 속성 오류가 난다.
3. 속성을 읽을 때 선택 속성이면 `undefined`일 수 있음을 처리한다.

초과 속성 검사는 객체 리터럴에 걸리므로, 리터럴을 먼저 다른 변수에 담았다가 넘기면 피해 간다 (대상 타입과 겹치는 속성이 하나도 없으면 여전히 오류다). 그래서 오타가 통과하는 경로가 생길 수 있다.

## 주의
- `readonly resident` 속성이 있어도 `home.resident.age++`는 허용된다. 읽기 전용은 그 속성 자체의 재대입만 막는다.
- 초과 속성 오류를 `as`로 덮지 말고, 정말 추가 속성이 필요하면 타입 정의를 고친다.', '## 설계 의도
`interface`의 `extends`와 `&` 교차 타입은 둘 다 타입을 합치지만 충돌 처리가 다르다. 같은 이름의 interface는 속성이 호환되면 합쳐지고, 같은 이름 속성의 타입이 다르면 오류가 난다. 교차 타입은 오류 없이 합쳐서, `name`이 한쪽은 `string`이고 다른 쪽은 `number`이면 결과의 `name`이 `never`가 된다. 오류를 선언 시점에 볼지, 값을 만들 때야 볼지의 차이다.

## 다른 선택지
- 같은 모양에 담는 내용만 다르면 제네릭 객체 타입(`interface Box<Type> { contents: Type }`) 하나로 정의한다. 타입마다 따로 만들거나 `any`로 받고 형변환하는 방식을 피할 수 있다.
- 바꾸지 않을 배열은 `ReadonlyArray<T>`(`readonly T[]`)로 받으면 `push` 같은 변경 메서드가 막힌다. 반대로 `readonly string[]`을 일반 `string[]`에 넣을 수는 없다.

## 위험
`readonly`는 타입 호환성 검사에서 무시되므로, 읽기 전용으로 받은 객체도 쓰기 가능한 다른 참조를 통해 바뀔 수 있다. 런타임 효과도 없으므로 실제 불변이 필요하면 타입만 믿지 않는다.',
 '// interface로 이름 붙인 객체 타입
interface User {
  readonly id: number;
  name: string;
  email?: string; // 선택 속성
}

// type 별칭도 객체 모양을 표현할 수 있다
type Point = { x: number; y: number };

// 확장: Admin은 User의 속성을 모두 갖고 role을 더한다
interface Admin extends User {
  role: "owner" | "member";
}

// 교차 타입: 두 타입의 속성을 모두 갖는다
type Labeled = { label: string };
type LabeledPoint = Point & Labeled;

function describe(user: User): string {
  // 선택 속성은 없을 수 있으므로 기본값을 준다
  const email = user.email ?? "(없음)";
  return `${user.id} ${user.name} ${email}`;
}

const admin: Admin = { id: 1, name: "민지", role: "owner" };
// admin.id = 2; // 이렇게 쓰면 오류: id는 readonly
admin.name = "민지2"; // readonly가 아닌 속성은 바꿀 수 있다

// 초과 속성 검사: 객체 리터럴에 타입에 없는 속성을 쓰면 오류
// const u: User = { id: 2, name: "준", emial: "a@b.c" }; // 오류: emial은 User에 없다

const p: LabeledPoint = { x: 1, y: 2, label: "시작점" };

// 인덱스 시그니처: 이름을 미리 모르는 키
interface Scores {
  [subject: string]: number;
}
const scores: Scores = { math: 90, english: 85 };

// 구조 분해 기본값: 호출하는 쪽에는 선택, 함수 안에서는 항상 값이 있다
function move({ x = 0, y = 0 }: Partial<Point>): Point {
  return { x: x + 1, y: y + 1 };
}

console.log(describe(admin), p.label, scores["math"], move({ x: 3 }));',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/objects.html'),

-- data/seed/concepts/typescript/strict-mode.md
('strict 모드 (noImplicitAny·strictNullChecks)', 'typescript', 'BEGINNER',
 'strict 모드는 `tsconfig.json`의 `"strict": true` 하나로 `noImplicitAny`·`strictNullChecks` 같은 엄격한 검사를 함께 켜는 설정이다. 기본값은 느슨해서, 켜야 암묵적 any와 null 처리 누락을 잡는다.',
 'strict 모드는 TypeScript 검사를 ''꼼꼼 모드''로 바꾸는 스위치예요. 켜면 "이 값은 비어 있을 수도 있어요" 같은 경고를 더 받아서 실수를 미리 막을 수 있어요.', '`tsconfig.json`의 `"strict": true`가 `noImplicitAny`(암묵적 any 금지)와 `strictNullChecks`(null·undefined 분리) 등을 함께 켠다. 옵션은 하나씩 따로 끌 수도 있다.', '기본값을 느슨하게 둔 덕분에 기존 JS를 바로 옮길 수 있지만, 그만큼 null 누락과 암묵적 any를 놓친다. strict는 이 검사 수준을 다이얼처럼 올리는 장치다.',
 '## 핵심
- TypeScript는 기본적으로 느슨하다. 타입 표기가 선택이고, 가장 느슨한 타입으로 추론하며, `null`·`undefined`를 검사하지 않는다.
- `"strict": true`(CLI는 `--strict`)가 엄격 옵션을 모두 켜고, 필요하면 옵션별로 따로 끌 수 있다.
- `noImplicitAny`: 타입을 추론하지 못해 암묵적으로 `any`가 된 변수·매개변수를 오류로 알린다.
- `strictNullChecks`: 끄면 `null`·`undefined`를 어떤 타입에도 넣을 수 있고, 켜면 쓰기 전에 직접 처리해야 한다.

## 주의
- 기존 JS를 옮길 때는 느슨한 기본값으로 시작해 점점 올린다.
- `tsc`는 타입 오류가 있어도 기본적으로 JS를 내보낸다. 오류가 있을 때 출력을 막으려면 `noEmitOnError`를 쓴다.
- `any`를 쓰면 TypeScript를 쓰는 목적이 무너지기 쉬우니, strict를 켠 뒤 생긴 오류를 AI 코드처럼 `any`로 일괄 덮지 말자.',
 'strict 모드는 맞춤법 검사기의 ''엄격하게'' 설정과 비슷해요. 느슨하게 두면 큰 실수만 알려 주고, 엄격하게 두면 사소한 실수까지 짚어 주죠. TypeScript도 기본은 느슨해서, 엄격하게 바꿔야 비어 있을 수 있는 값이나 타입을 모르는 값을 짚어 줘요.

## 용어
- `tsconfig.json`: 여기에 `"strict": true`를 적으면 엄격한 검사 옵션이 한꺼번에 켜져요.
- `any`: TypeScript가 타입을 추론하지 않을 때 기대는 가장 느슨한 타입으로, 그냥 JavaScript를 쓰는 것과 같은 상태예요.
- `noImplicitAny`: 타입을 알 수 없어서 몰래 `any`가 된 곳을 오류로 알려 주는 옵션이에요.
- `null`·`undefined`: 기본 설정에서는 어떤 타입에도 넣을 수 있는 값이라 처리하는 걸 잊기 쉬워요.
- `strictNullChecks`: 값이 없을 수 있는 경우를 먼저 확인하게 만드는 옵션이에요.

## 언제 보나요
AI가 만든 프로젝트라면 `tsconfig.json`에 `"strict": true`가 있는지 먼저 확인해 보세요. 켜져 있으면 TypeScript가 코드를 실행하기 전에 null 처리를 잊은 곳 같은 실수를 오류로 알려 줘요.', '## 핵심
- `"strict": true`는 엄격 옵션을 한꺼번에 켜는 스위치다. 개별 옵션은 따로 끌 수 있다.
- `noImplicitAny`는 타입을 추론하지 못해 `any`로 떨어진 변수·매개변수를 오류로 만든다. `any`를 쓰면 TypeScript를 쓰는 목적 자체가 무너지기 쉽기 때문이다.
- `strictNullChecks`를 켜면 `string`에 `null`을 넣을 수 없다. `null`·`undefined` 처리를 명시적으로 만들어, 처리를 잊었는지 걱정할 일을 덜어 준다.

## 순서
1. `tsc`가 코드를 읽고 설정된 엄격 옵션으로 타입을 검사한다.
2. 오류가 있어도 기본적으로 JS 파일은 만들어진다. `noEmitOnError`를 켜면 오류가 있을 때 만들지 않는다.
3. 만들어진 JS에서는 타입 표기가 지워져 있어 실행 동작이 바뀌지 않는다.

타입은 검사에만 쓰이고 출력에서 지워지므로, strict 여부는 실행 결과가 아니라 ''어떤 실수를 미리 잡느냐''를 바꾼다.

## 주의
- 예제를 옮겨 올 때는 그 예제가 strict를 가정하는지 먼저 확인하자.
- 핸드북 예제는 따로 적지 않으면 엄격 플래그를 모두 켠 상태로 쓰여 있다.', '## 설계 의도
기본값을 느슨하게 둔 것은 기존 JavaScript를 먼저 TypeScript로 옮길 수 있게 하려는 선택이다. 대신 그 상태에서는 null 처리 누락과 암묵적 `any`가 그대로 통과한다. strict 옵션은 이 검사 수준을 다이얼처럼 올리는 장치이고, 한 번에 다 켜는 `strict`와 개별 플래그를 함께 제공한다.

## 다른 선택지
- 기존 JS 이전: 느슨한 기본값으로 시작해 엄격한 설정을 점차 늘린다. 오류가 있어도 JS를 내보내는 기본 동작이 이 과정을 돕는다.
- 오류가 있는 코드가 출력되면 안 되면 `noEmitOnError`로 출력을 막는다.

## 위험
`strictNullChecks`가 꺼져 있으면 `null`·`undefined`를 어떤 타입에도 넣을 수 있어, 문서가 ''10억 달러짜리 실수''라고 부르는 null 처리 누락을 잡지 못한다. 엄격 플래그는 하나씩 켜고 끌 수 있어 같은 코드도 설정에 따라 오류 여부가 달라지니, AI 코드를 붙여 넣을 때는 이 프로젝트의 tsconfig로 다시 검사하자.',
 '{
  "compilerOptions": {
    "strict": true,
    "noEmitOnError": true
  }
}

// 아래 코드는 strict를 끈 상태에서 통과한다. 주석은 strict를 켰을 때 나오는 오류다.

// noImplicitAny: 매개변수 타입을 적지 않으면 암묵적 any
function upper(s) {
  // strict에서는 오류: 매개변수 ''s''는 암묵적으로 any 타입이다
  return s.toUpperCase();
}
upper(42); // s가 any라서 잘못된 인자도 검사 없이 통과한다

// 고친 모양: 타입을 적으면 잘못된 호출을 미리 막는다
function upperSafe(s: string): string {
  return s.toUpperCase();
}
// upperSafe(42); // 오류: number는 string에 넣을 수 없다

// strictNullChecks: 꺼져 있으면 null을 어떤 타입에도 넣을 수 있다
let title: string = null; // strict에서는 오류: null은 string에 넣을 수 없다

// 켰을 때 쓰는 모양: null 가능성을 타입에 드러내고 확인한 뒤 쓴다
function titleLength(t: string | null): number {
  if (t === null) {
    return 0;
  }
  return t.length;
}

console.log(upperSafe("ts"), titleLength(title));',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/basic-types.html'),

-- data/seed/concepts/typescript/ts-generics.md
('TypeScript 제네릭', 'typescript', 'JUNIOR',
 '제네릭은 함수·인터페이스·클래스가 다룰 타입을 `<Type>` 매개변수로 받아, 여러 타입에 쓰면서도 입력과 출력 타입의 연결을 잃지 않게 한다. `any`로 받으면 사라지는 타입 정보를 지킨다.',
 '제네릭은 ''무엇이든 담을 수 있지만, 담은 것이 무엇인지는 기억하는 상자''예요. 숫자를 넣으면 꺼낼 때도 숫자라고 TypeScript가 알고 있어요.', '`<Type>`으로 타입 매개변수를 선언하고 `identity<string>(...)` 또는 인자 추론으로 채운다. `extends`로 제약을 걸고 `Key extends keyof Type`으로 키를 제한한다.', '제네릭은 `any`가 버리는 입력·출력 타입의 연결을 지키는 대신, 제약이 없으면 본문에서 아무 멤버도 쓸 수 없게 한다. 제약(`extends`)으로 그 균형을 맞춘다.',
 '## 핵심
- `function identity<Type>(arg: Type): Type`는 호출한 쪽의 타입을 받아 반환 타입에 그대로 쓴다.
- 호출할 때 `identity<string>("a")`처럼 직접 지정하거나, `identity("a")`처럼 인자에서 추론하게 둔다. 추론이 실패하는 복잡한 경우에만 직접 적는다.
- `extends`로 제약을 건다. `<Type extends Lengthwise>`이면 본문에서 `.length`를 쓸 수 있다.
- `Key extends keyof Type`처럼 한 타입 매개변수로 다른 매개변수를 제약해, 객체에 실제로 있는 키만 받게 한다.

## 주의
- 제약 없는 `Type`은 어떤 타입이든 될 수 있으므로 `arg.length`는 오류다.
- 제네릭 대신 `any`를 쓰면 입력이 숫자였다는 정보가 반환값에서 사라진다. AI 코드의 `any` 매개변수는 제네릭으로 바꿀 수 있는지 본다.
- 클래스의 타입 매개변수는 인스턴스 쪽에만 적용되어 static 멤버에서는 쓸 수 없다.',
 '제네릭은 투명한 보관 상자와 비슷해요. 상자 자체는 무엇이든 담을 수 있지만, 투명해서 안에 든 것이 사과인지 책인지 늘 보이죠. 그냥 `any` 상자를 쓰면 뭐든 담기는 대신 꺼낼 때 무엇이 들었는지 알 수 없어요. 제네릭은 담은 타입을 기억해서 꺼낼 때도 같은 타입이라고 알려 줘요.

## 용어
- 타입 매개변수: `<Type>`처럼 꺾쇠 안에 적는, 나중에 채워질 타입 자리예요.
- 타입 인자: `identity<string>`의 `string`처럼 그 자리에 실제로 넣는 타입이에요.
- 추론: 타입 인자를 안 적어도 넘긴 값을 보고 TypeScript가 채워 주는 거예요.
- 제약: `extends`로 ''이 속성은 꼭 있어야 해''라고 정하는 거예요.

## 언제 보나요
AI가 만든 코드에서 `Promise<User>`, `Array<string>`, `ApiResponse<T>` 같은 꺾쇠 표기를 자주 보게 돼요. 응답 모양은 같고 안의 데이터만 다를 때, 타입을 하나만 만들어 두고 꺾쇠 안만 바꿔 쓰는 거예요.', '## 핵심
- 타입 매개변수는 함수 이름 뒤, 인터페이스·클래스 이름 뒤의 `<Type>`에 선언한다.
- 매개변수를 `Type[]`로 받으면 배열임이 보장되어 `.length`를 쓸 수 있고, 반환도 같은 원소 타입의 배열이 된다.
- 인터페이스에 매개변수를 둔 `GenericIdentityFn<Type>`은 쓸 때 `GenericIdentityFn<number>`처럼 타입을 정해야 한다.
- 기본값 `<T = HTMLDivElement>`를 주면 타입 인자를 생략할 수 있다.

## 순서
1. 호출하면 타입 인자를 정한다. 직접 적었으면 그것을, 아니면 넘긴 인자에서 추론한다. 추론할 후보가 없으면 기본값을 쓴다.
2. 정해진 타입이 `extends` 제약을 만족하는지 검사한다. `loggingIdentity(3)`은 `length`가 없어 오류다.
3. 그 타입으로 매개변수와 반환 타입을 채운다.

타입 인자가 먼저 정해져야 제약을 검사하고 반환 타입을 알 수 있으므로 이 순서로 읽으면 된다.

## 주의
- 본문에서 쓰려는 멤버가 있으면 제약으로 드러낸다. 제약 없이 `arg.length`를 쓰면 오류다.
- 기본값이 있는 타입 매개변수 뒤에 필수 매개변수를 둘 수 없고, 기본값은 제약을 만족해야 한다.', '## 설계 의도
제네릭은 ''여러 타입에 쓰기''와 ''타입 정보 지키기''를 함께 얻으려는 장치다. `any`로도 여러 타입을 받을 수 있지만 반환값이 입력 타입과의 연결을 잃는다. 그 대가로 컴파일러는 제약 없는 타입 매개변수를 어떤 타입이든 될 수 있는 값으로 다뤄, 본문에서 멤버 접근을 막는다.

## 다른 선택지
- 타입 매개변수를 호출 시그니처에 둘지(`<Type>(arg: Type) => Type`), 인터페이스에 둘지(`GenericIdentityFn<Type>`) 고른다. 앞은 호출할 때마다 타입이 정해지고, 뒤는 인터페이스를 쓰는 시점에 고정된다.
- 매개변수끼리 제약(`Key extends keyof Type`)을 걸면 `getProperty(x, "m")`처럼 없는 키를 컴파일 시점에 막는다.
- 인스턴스를 만드는 팩토리는 `create<Type>(c: { new (): Type }): Type`처럼 생성자 타입을 받는다.

## 위험
제네릭 클래스의 static 멤버는 타입 매개변수를 쓸 수 없고, 제네릭 enum·namespace는 만들 수 없다. 기본값은 제약을 만족해야 하므로 제약을 바꿀 때 기본값도 함께 확인한다.',
 '// any는 입력 타입과 출력 타입의 연결을 잃는다
function identityAny(arg: any): any {
  return arg;
}

// 제네릭: 호출한 쪽의 타입을 그대로 돌려준다
function identity<Type>(arg: Type): Type {
  return arg;
}
const a = identity<string>("hello"); // 직접 지정: string
const b = identity(42); // 인자에서 추론: number

// 제약: length가 있는 타입만 받는다
interface Lengthwise {
  length: number;
}
function loggingIdentity<Type extends Lengthwise>(arg: Type): Type {
  console.log(arg.length); // 제약 덕분에 쓸 수 있다
  return arg;
}
loggingIdentity("abc");
loggingIdentity({ length: 10, value: 3 });
// loggingIdentity(3); // 이렇게 쓰면 오류: number에는 length가 없다

// 타입 매개변수끼리 제약: 실제로 있는 키만 받는다
function getProperty<Type, Key extends keyof Type>(obj: Type, key: Key) {
  return obj[key];
}
const x = { a: 1, b: 2, c: 3 };
getProperty(x, "a");
// getProperty(x, "m"); // 오류: "m"은 x의 키가 아니다

// 제네릭 인터페이스: 응답 모양은 같고 데이터 타입만 다르다
interface ApiResponse<T> {
  success: boolean;
  data: T;
}
interface User {
  id: number;
  name: string;
}
const res: ApiResponse<User[]> = { success: true, data: [{ id: 1, name: "민지" }] };

// 제네릭 클래스
class Stack<Item> {
  private items: Item[] = [];
  push(item: Item) {
    this.items.push(item);
  }
  pop(): Item | undefined {
    return this.items.pop();
  }
}
const s = new Stack<number>();
s.push(1);

console.log(identityAny(1), a, b, res.data[0].name, s.pop());',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/generics.html'),

-- data/seed/concepts/typescript/type-assertion.md
('타입 단언과 non-null 단언 (as·!)', 'typescript', 'JUNIOR',
 '타입 단언(`as`)은 개발자가 컴파일러보다 값의 타입을 더 잘 알 때 그 타입으로 다루라고 알리는 문법이고, `!`는 값이 null·undefined가 아니라고 알린다. 둘 다 실행 중 검사가 없다.',
 '타입 단언은 TypeScript에게 "이건 내가 확인했으니 이 타입이라고 믿어 줘"라고 말하는 거예요. 실제로 다시 확인하는 장치는 없어서, 틀리게 말해도 경고 없이 넘어가요.', '`value as Type`(또는 `<Type>value`)으로 값을 특정 타입으로 다루게 하고, `x!`로 `null`·`undefined`를 타입에서 뺀다. `as const`는 속성을 리터럴 타입으로 고정한다.', '단언은 컴파일러가 알 수 없는 사실(DOM 요소의 실제 종류 등)을 개발자가 보증하는 탈출구다. 실행 중 검사가 없으므로 그 보증이 틀리면 타입 안전성도 함께 잃는다.',
 '## 핵심
- `document.getElementById("main_canvas") as HTMLCanvasElement`처럼 더 구체적인 타입으로 다루게 한다.
- 꺾쇠 형식 `<HTMLCanvasElement>expr`도 같지만 `.tsx` 파일에서는 쓸 수 없다.
- 단언은 더 구체적이거나 덜 구체적인 타입으로만 가능하다. `"hello" as number`는 오류다.
- 후위 `x!`는 확인 없이 `null`·`undefined`를 타입에서 빼는 non-null 단언이다.
- `as const`는 객체 속성들을 리터럴 타입으로 고정한다.

## 주의
- 단언은 컴파일할 때 지워지고 실행 중 검사가 없다. 틀린 단언이어도 예외나 `null`이 생기지 않는다.
- AI 코드에서 흔한 `as any as T` 이중 단언은 단언 규칙까지 우회한다. 정말 필요한 곳인지 확인한다.
- `!`도 실행 중 효과가 없으므로, 값이 null일 수 없다고 확실할 때만 쓴다.',
 '타입 단언은 상자의 이름표를 손으로 고쳐 붙이는 것과 같아요. 상자에 ''물건''이라고만 적혀 있을 때, 열어 본 사람이 ''이건 컵''이라고 고쳐 적으면 다들 컵으로 믿죠. 하지만 아무도 다시 열어 보지 않아서, 잘못 적으면 그 실수가 그대로 남아요.

## 용어
- 타입 단언(`as`): ''이 값을 이 타입으로 봐 줘''라고 알리는 문법이에요. `값 as 타입`으로 써요.
- non-null 단언(`!`): 값 뒤에 붙여 ''이건 `null`·`undefined`가 아니야''라고 알리는 표시예요.
- `as const`: 값을 ''그 값 그대로''의 타입으로 고정해요.
- 런타임: 코드가 실제로 실행되는 때예요. 단언은 이때 아무 일도 하지 않아요.

## 언제 보나요
AI가 만든 코드에서 `document.getElementById("app") as HTMLDivElement`나 `user!.name`처럼 쓴 곳을 자주 보게 돼요. 빨간 줄(타입 오류)을 빨리 없애려고 붙인 경우도 있으니, 정말 그 타입이 맞는지 한 번 더 확인해요.', '## 핵심
- `expr as T`는 `T`가 원래 타입보다 더 구체적이거나 덜 구체적일 때만 허용된다. 관계없는 타입(`"hello" as number`)은 오류다.
- 이 규칙이 너무 엄격하면 `expr as any as T` 또는 `expr as unknown as T`로 두 번 단언할 수 있다.
- `x!`는 `null`·`undefined`를 확인 없이 타입에서 뺀다.
- 리터럴 추론: `const req = { method: "GET" }`의 `req.method`는 `string`이라 `"GET" | "POST"` 매개변수에 넘기면 오류다. 객체에 `as const`를 붙이거나 `req.method as "GET"`으로 고친다.

## 순서
1. 컴파일러가 값의 타입을 정한다 (`getElementById`는 어떤 `HTMLElement`라는 것까지만 안다).
2. 단언이 그 타입을 개발자가 적은 타입으로 바꾼다. 이때 더 구체적이거나 덜 구체적인 관계인지만 본다.
3. JS로 내보낼 때 단언은 지워진다. 실행 중에는 아무 검사도 하지 않는다.

검사가 2단계에서 끝나고 3단계에서 사라지므로, 단언이 틀려도 예외가 나지 않고 잘못된 값이 다음 코드로 흘러간다.

## 주의
- `as any`는 그 값의 타입 검사를 꺼 버린다. 오류를 없애려고 붙였다면 원래 타입 문제를 먼저 본다.
- `!`는 `strictNullChecks`가 켜진 코드에서 null 확인을 생략하는 용도다. `if (x === null)` 같은 확인으로 좁힐 수 있으면 그쪽이 안전하다.', '## 설계 의도
단언은 컴파일러가 알 수 없는 정보를 개발자가 보증하게 하는 탈출구다. id로 찾은 DOM 요소처럼 TypeScript는 `HTMLElement`까지만 알지만 개발자는 `HTMLCanvasElement`임을 아는 경우를 위해 있다. 실행 중 검사를 넣지 않고 컴파일 때 지우는 방식이므로, 보증이 틀리면 그 책임은 전부 코드에 남는다.

## 다른 선택지
- null 가능성은 `!` 대신 `if (x === null)` 같은 좁히기로 처리할 수 있다. 확인 코드가 실제로 실행되므로 틀린 가정이 드러난다.
- 리터럴 타입이 필요하면 `as const`로 객체 전체를 고정하거나, 속성 하나만 `"GET" as "GET"`으로 단언한다.
- 관계없는 타입 사이의 단언 금지 규칙은 명백한 실수를 막는 장치다. `as unknown as T`로 이를 넘으면 그 장치도 사라진다.

## 위험
`as`와 `!`가 쌓인 코드는 타입 검사를 통과해도 실제 값과 타입이 어긋나 있을 수 있다. 특히 `strictNullChecks`를 켠 뒤 생긴 오류를 `!`로 일괄 처리하면, 켜서 얻으려던 null 검사가 사라진다.',
 '// 1) as: 컴파일러는 어떤 HTMLElement라는 것까지만 안다
const canvas = document.getElementById("main_canvas") as HTMLCanvasElement;
// 꺾쇠 형식도 같다 (.tsx 파일에서는 쓸 수 없다)
const canvas2 = <HTMLCanvasElement>document.getElementById("main_canvas");

// 단언은 실행 중에 검사하지 않는다. 요소가 없거나 다른 종류여도 예외가 나지 않는다
console.log(canvas, canvas2);

// 관계없는 타입으로는 단언할 수 없다
// const n = "hello" as number; // 이렇게 쓰면 오류
// 이중 단언은 이 규칙을 넘는다 (꼭 필요한지 먼저 의심한다)
const forced = "hello" as unknown as number;

// 2) non-null 단언 !: 확인 없이 null·undefined를 타입에서 뺀다
function riskyLength(x?: string | null) {
  return x!.length;
}

// 더 안전한 모양: 확인한 뒤 쓴다
function safeLength(x?: string | null) {
  if (x === null || x === undefined) {
    return 0;
  }
  return x.length;
}

// 3) as const: 리터럴 타입으로 고정
declare function handleRequest(url: string, method: "GET" | "POST"): void;

const req = { url: "https://example.com", method: "GET" } as const;
handleRequest(req.url, req.method);

const req2 = { url: "https://example.com", method: "GET" };
// handleRequest(req2.url, req2.method); // 오류: string은 "GET" | "POST"에 넣을 수 없다
handleRequest(req2.url, req2.method as "GET");

console.log(forced, riskyLength("ab"), safeLength(null));',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/everyday-types.html'),

-- data/seed/concepts/typescript/unknown-never.md
('any·unknown·never', 'typescript', 'JUNIOR',
 '`unknown`은 `any`처럼 어떤 값이든 나타내지만 그 값으로 아무것도 할 수 없게 해 더 안전하고, `never`는 예외를 던지거나 프로그램을 끝내는 함수, 또는 유니언에 남은 타입이 없는 상태를 나타낸다.',
 '`unknown`은 무엇이든 담기지만 확인하기 전엔 꺼내 쓸 수 없는 상자, `never`는 절대 값이 나오지 않는 자리라고 생각하면 쉬워요. 그래서 `unknown`은 `any`보다 안전해요.', '`any`는 모든 연산을 허용하고, `unknown`은 `typeof` 등으로 좁혀야 쓸 수 있으며, `never`는 `throw`만 하는 함수의 반환 타입이나 좁히기로 남은 경우가 없을 때의 타입이다.', '`unknown`은 `any`처럼 무엇이든 받으면서 사용 지점에 확인을 강제해, 검사가 꺼지는 범위를 경계 안에 가둔다. `never`는 ''도달할 수 없음''을 타입으로 표현한다.',
 '## 핵심
- `any`: 매개변수 타입을 적지 않으면 암묵적으로 `any`가 된다. `firstElement(arr: any[])`처럼 쓰면 반환 타입도 `any`라, 배열 요소의 타입을 돌려주는 편보다 못하다.
- `unknown`: `any`처럼 어떤 값이든 담을 수 있지만, 좁히기 전에는 그 값으로 아무것도 할 수 없다.
- `never`: 항상 예외를 던지는 함수처럼 정상적으로 반환하지 않는 함수의 반환 타입이다. 좁히기로 유니언에 남은 타입이 없을 때도 나타난다.
- `void`는 반환값이 없는 함수의 추론된 반환 타입이고, TypeScript에서 `undefined`와 다른 타입이다.

## 주의
- 파싱 결과처럼 타입을 알 수 없는 값은 `safeParse(s: string): unknown`처럼 `unknown`으로 돌려주는 편이 `any`보다 안전하다.
- AI 코드에서 `unknown` 값을 `as any`로 바꿔 쓴 곳이 보이면, 값을 먼저 확인하는 코드로 고쳐 보자.
- 전역 `Function` 타입은 호출 결과가 `any`라 피하는 것이 좋다. 함수를 받기만 한다면 `() => void`가 더 안전하다.',
 '세 타입은 택배를 받는 태도에 비유해 볼 수 있어요. `any`는 상자를 열어 보지 않고 바로 쓰는 태도, `unknown`은 열어서 확인한 뒤 쓰는 태도에 가깝다고 생각하면 쉬워요. `never`는 ''이 주소로는 택배가 오지 않는다''는 표시쯤으로 떠올리면 돼요.

## 용어
- `any`: 매개변수 타입을 적지 않으면 저절로 붙는 타입이에요. `unknown`보다 덜 안전해요.
- `unknown`: 무엇이든 담을 수 있지만, 확인하기 전에는 쓸 수 없는 타입이에요.
- `never`: 값이 있을 수 없는 자리의 타입이에요. 항상 에러를 던지는 함수가 대표적이에요.
- `void`: 돌려주는 값이 없는 함수의 반환 타입이에요.

## 언제 보나요
AI가 만든 코드에서 `data: any`, `function parse(s: string): unknown`, `function fail(msg: string): never` 같은 표기가 보이면 각 타입이 무엇을 뜻하는지 떠올려 보세요. `fail`처럼 `never`를 돌려주는 함수는 예외를 던지거나 프로그램을 끝내요.', '## 핵심
- `f1(a: any)`와 `f2(a: unknown)`은 둘 다 어떤 값이든 받지만, `unknown`인 `a`로는 아무 연산도 할 수 없다.
- `unknown`을 돌려주는 함수(`safeParse(s: string): unknown`)는 호출한 쪽이 값을 확인하게 만든다.
- `never`를 반환하는 `fail(msg)`는 항상 `throw`한다.
- 특수 타입 `object`는 원시 타입(`string`·`number`·`null` 등)이 아닌 모든 값을 가리킨다. 빈 객체 타입 `{}`와도, 전역 `Object`와도 다르며 `Object`는 쓸 일이 거의 없다.

## 순서
1. `safeParse(s: string): unknown`처럼 `unknown`을 돌려주는 함수를 호출한다.
2. 돌려받은 값으로는 확인하기 전에 아무 연산도 할 수 없다.
3. `string | number`를 둘 다 처리한 뒤의 마지막 `else`처럼 남은 경우가 없으면 값의 타입은 `never`가 된다.

확인을 먼저 하게 만드는 것이 `unknown`의 목적이라, 검사 없이 연산부터 쓰는 순서는 컴파일 단계에서 막힌다.

## 주의
- `void`와 `undefined`는 다른 타입으로 취급된다.
- 콜백을 `Function` 타입으로 받으면 호출 결과가 `any`가 된다. 호출 없이 받기만 하면 `() => void`를 쓴다.', '## 설계 의도
`any`와 `unknown`은 둘 다 무엇이든 받는 타입이지만, `any`는 검사를 끄고 `unknown`은 검사를 사용 지점으로 미룬다. 그래서 `unknown`은 아무 값이나 받는 함수 타입을 표현할 때 쓸모가 있다.

## 다른 선택지
- 함수 값을 받을 때 전역 `Function`은 호출 결과가 `any`라 타입이 없다. 받기만 한다면 `() => void`가 더 안전하다.
- 반환값이 없는 함수는 `void`, 정상적으로 끝나지 않는 함수는 `never`로 구분한다.

## 위험
`firstElement2<Type extends any[]>(arr: Type)`처럼 쓰면 `arr[0]`을 제약 타입으로 풀어 추론된 반환 타입이 `any`가 되므로, 반환 타입이 `Type`으로 추론되는 `firstElement1` 방식이 낫다. `never`가 예상하지 못한 곳에 나타나면 좁히기 과정에서 모든 경우가 이미 제거됐다는 뜻이므로 분기 조건을 다시 본다.',
 '// any: 무엇이든 허용 → 없는 메서드 호출도 검사하지 않는다
function f1(a: any) {
  a.b(); // 통과
}

// unknown: 무엇이든 받지만, 좁히기 전에는 아무것도 못 한다
function f2(a: unknown) {
  // a.b(); // 이렇게 쓰면 오류: ''a''는 unknown 타입이다
  if (typeof a === "string") {
    console.log(a.toUpperCase());
  }
}

// 외부 입력을 unknown으로 돌려주면 호출하는 쪽이 확인하게 된다
function safeParse(s: string): unknown {
  return JSON.parse(s);
}

interface User {
  id: number;
  name: string;
}

// 속성이 있는지만 보면 {"id":"x","name":null}도 통과하므로 각 속성의 타입까지 확인한다
function isUser(v: unknown): v is User {
  if (typeof v !== "object" || v === null) return false;
  return "id" in v && typeof v.id === "number" && "name" in v && typeof v.name === "string";
}

const data = safeParse(''{"id":1,"name":"민지"}'');
if (isUser(data)) {
  console.log(data.name);
}

// never: 정상적으로 끝나지 않는 함수의 반환 타입
function fail(msg: string): never {
  throw new Error(msg);
}

// never: 좁히기로 남은 경우가 없을 때
function show(x: string | number) {
  if (typeof x === "string") {
    return x.length;
  } else if (typeof x === "number") {
    return x.toFixed(1);
  } else {
    return fail(`예상 못 한 값: ${x}`); // 여기서 x는 never
  }
}

// void: 반환값이 없는 함수. 함수를 받기만 할 때는 Function 대신 () => void
function runLater(cb: () => void): void {
  setTimeout(cb, 0);
}

f1({ b: () => {} });
f2("ts");
runLater(() => console.log(show("abc")));',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/functions.html'),

-- data/seed/concepts/typescript/utility-types.md
('유틸리티 타입 (Partial·Pick·Omit)', 'typescript', 'JUNIOR',
 '유틸리티 타입은 기존 타입을 변환해 새 타입을 만드는 TypeScript 내장 제네릭 타입이다. `Partial<Todo>`는 모든 속성을 선택으로 바꾸고, `Pick<Todo, "title" | "completed">`는 고른 속성만 남긴 미리보기 타입을 만든다.',
 '유틸리티 타입은 이미 있는 타입을 복사해 조금 고친 새 타입을 만들어 주는 도구예요. `Partial`은 모든 칸을 선택 사항으로, `Omit`은 고른 칸을 뺀 나머지로 바꿔 줘요.', '`Partial<Todo>`·`Required`·`Pick<Todo, "title">`·`Omit<Todo, "description">`·`Readonly`·`Record<K, V>`·`ReturnType` 같은 내장 제네릭으로 기존 타입에서 새 타입을 만든다.', '흔한 타입 변환을 전역에서 바로 쓸 수 있는 내장 제네릭으로 제공한다. `Readonly<Type>`처럼 얼린 객체에 재대입하는 실행 시점 실패를 타입으로 표현하는 데도 쓴다.',
 '## 핵심
- `Partial<T>`: 모든 속성을 선택으로 만든다. `updateTodo`의 `fieldsToUpdate: Partial<Todo>`처럼 주어진 타입의 모든 부분 집합을 받는 인자에 쓴다.
- `Required<T>`: 모든 속성을 필수로 만든다 (`Partial`의 반대).
- `Pick<T, K>`는 고른 키만 남기고, `Omit<T, K>`는 고른 키를 뺀 나머지를 남긴다.
- `Readonly<T>`는 모든 속성을 읽기 전용으로, `Record<K, V>`는 키 `K`와 값 `V`로 된 객체 타입을 만든다.
- 함수 타입에서 `ReturnType<F>`는 반환 타입을, `Parameters<F>`는 매개변수 타입 튜플을 꺼낸다.

## 주의
- `Partial<T>`는 필수 필드가 빠진 객체도 통과시킨다. AI 코드에서 새 객체를 만드는 입력에 `Partial`이 쓰였다면 필수 필드가 빠져도 되는지 확인하자.
- 오버로드된 함수에 `ReturnType`·`Parameters`를 쓰면 마지막 시그니처 기준으로 계산된다.',
 '유틸리티 타입은 문서 양식의 ''복사해서 고치기''에 비유해 볼 수 있어요. 회원 정보 양식이 있을 때 수정 화면용 양식을 처음부터 새로 만들지 않고, 원래 양식을 복사해 ''모든 칸을 비워 둬도 됨''으로 설정만 바꾸는 것과 비슷하다고 생각하면 돼요.

## 용어
- `Partial<T>`: 모든 칸을 ''안 채워도 됨''으로 바꾼 타입이에요.
- `Pick<T, 키>`: 고른 칸만 남긴 타입이에요.
- `Omit<T, 키>`: 고른 칸만 뺀 타입이에요.
- `Readonly<T>`: 모든 칸을 ''고칠 수 없음''으로 바꾼 타입이에요.
- 꺾쇠 `< >`: `Partial<Type>`의 `Type`처럼 바탕이 될 원래 타입을 넣는 자리예요.

## 언제 보나요
AI가 만든 코드에서 `Partial<Todo>`나 `Pick<Todo, "title" | "completed">` 같은 표기가 보이면, 꺾쇠 안의 원래 타입부터 찾아 읽어 보세요. 예를 들어 `Pick<Todo, "title" | "completed">`는 `Todo`에서 `title`과 `completed`만 남긴 타입이에요.', '## 핵심
- `updateTodo(todo: Todo, fieldsToUpdate: Partial<Todo>)`는 `{ ...todo, ...fieldsToUpdate }`로 두 객체를 펼쳐 합친다. 그래서 `updateTodo(todo1, { description: "throw out trash" })`처럼 `description`만 넘겨도 된다.
- `Pick<Todo, "title" | "completed">`는 두 키만, `Omit<Todo, "description">`은 그 키를 뺀 나머지를 남긴다.
- `Record<CatName, CatInfo>`는 `CatName` 유니언의 키마다 `CatInfo` 값을 갖는 객체 타입이다.
- 유니언에서 `Exclude<"a" | "b" | "c", "a">`는 `"a"`를 빼 `"b" | "c"`가 되고, `Extract`는 대입 가능한 멤버만 남기며, `NonNullable`은 `null`·`undefined`를 뺀다.
- `Awaited<Promise<Promise<number>>>`는 Promise를 재귀로 벗겨 `number`가 된다.

## 순서
1. `interface Todo { title; description; completed }`처럼 바탕 타입을 정의한다.
2. `type TodoPreview = Pick<Todo, "title" | "completed">;`처럼 유틸리티 타입에 바탕 타입과 키를 넘겨 새 타입을 만든다.
3. `const todo: TodoPreview`에는 고른 속성 `title`·`completed`만 적으면 된다.

같은 필드 목록을 여러 타입에 손으로 다시 적기보다, 바탕 타입 하나에서 만들어 쓰는 편이 고치기 쉽다.

## 주의
- `Readonly<Todo>`의 `title`에 다시 대입하면 컴파일 오류(2540)가 난다.
- `ReturnType`·`Parameters`는 오버로드된 함수에서 마지막 시그니처를 쓴다.', '## 설계 의도
유틸리티 타입은 흔한 타입 변환을 이름 붙은 제네릭으로 묶어 둔 것이다. 이 타입들은 전역에서 바로 쓸 수 있게 제공된다. `ThisType<Type>`처럼 변환된 타입을 돌려주지 않고 `this` 타입의 표시로만 쓰이는 것도 있으며, 이것은 `noImplicitThis`를 켜야 쓸 수 있다.

## 다른 선택지
- `Pick`은 남길 키를, `Omit`은 뺄 키를 적으며 문서도 둘을 서로 반대라고 설명한다. 키는 문자열 리터럴이나 그 유니언으로 준다.
- `Readonly<T>`는 대입을 컴파일 단계에서 막는다. 문서는 `Object.freeze`의 시그니처를 `freeze<Type>(obj: Type): Readonly<Type>`로 보여 주며, 얼린 객체에 재대입하는 실행 시점 실패를 타입으로 표현한다고 설명한다.
- 판별 유니언에서 멤버를 고를 때는 `Extract<Shape, { kind: "circle" }>`, 뺄 때는 `Exclude`를 쓴다.

## 위험
`Partial<T>`는 모든 속성을 선택으로 만들어 필수 필드가 빠진 객체도 통과시킨다. 필수 여부를 되돌려 검사하려면 `Required<T>`를 쓰고, 이때 빠진 속성은 필수인데 없다는 오류(2741)로 드러난다.',
 'interface Todo {
  id: number;
  title: string;
  description: string;
  completed: boolean;
}

// Partial: 바꿀 필드만 받는다
function updateTodo(todo: Todo, fieldsToUpdate: Partial<Todo>): Todo {
  return { ...todo, ...fieldsToUpdate };
}

// Pick: 목록 화면에 필요한 필드만
type TodoPreview = Pick<Todo, "id" | "title" | "completed">;

// Omit: 서버가 정하는 id를 뺀 생성 입력
type TodoCreate = Omit<Todo, "id">;

// Readonly: 재대입을 막는다
const saved: Readonly<Todo> = {
  id: 1,
  title: "타입 공부",
  description: "유틸리티 타입 정리",
  completed: false,
};
// saved.title = "다른 제목"; // 이렇게 쓰면 오류: 읽기 전용 속성

// Record: 정해진 키마다 같은 모양의 값
type Status = "todo" | "doing" | "done";
const labels: Record<Status, string> = { todo: "할 일", doing: "진행 중", done: "완료" };

// ReturnType·Parameters: 함수 타입에서 꺼내기
function createTodo(input: TodoCreate): Todo {
  return { id: Date.now(), ...input };
}
type Created = ReturnType<typeof createTodo>; // Todo
type CreateArgs = Parameters<typeof createTodo>; // [input: TodoCreate]

const draft: TodoCreate = { title: "복습", description: "퀴즈 풀기", completed: false };
const args: CreateArgs = [draft];
const created: Created = createTodo(...args);
const updated = updateTodo(created, { completed: true });
const preview: TodoPreview = { id: updated.id, title: updated.title, completed: updated.completed };
console.log(saved.title, labels.done, preview);',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/utility-types.html'),

-- ───────────── react ─────────────

-- data/seed/concepts/react/controlled-input.md
('이벤트 처리와 제어 입력', 'react', 'BEGINNER',
 '제어 입력은 `<input>`의 값을 state가 정하고 `onChange`에서 그 state를 고치는 방식이다. 입력값을 화면 어디서나 쓰고 검증하기 쉬워지며, 폼 제출은 `onSubmit`에서 처리한다.',
 '입력창의 글자를 React state가 붙잡고 있는 방식을 제어 입력이라고 해요. 사용자가 한 글자 칠 때마다 `onChange`가 state를 고치고, 화면은 그 state를 그대로 보여 줘요.', '`value`(또는 `checked`)로 state를 넘기고 `onChange`에서 `e.target.value`(또는 `e.target.checked`)로 동기 갱신한다. 비제어 입력은 `defaultValue`를 쓰고, 한 입력이 두 방식을 오가면 안 된다.', '제어 입력은 입력값의 주인을 state 하나로 모아 검증과 표시를 일관되게 한다. 대신 키를 누를 때마다 다시 렌더링되므로, 큰 트리 아래에 두면 타이핑이 느려질 수 있다.',
 '## 핵심
- 텍스트 입력은 `value={text}`와 `onChange={e => setText(e.target.value)}`를 짝으로 쓴다.
- 체크박스·라디오는 `checked`와 `e.target.checked`를 쓴다. `value`가 아니다.
- 초기값만 주고 브라우저에 맡기려면(비제어 입력) `defaultValue`·`defaultChecked`를 쓴다.
- `<form onSubmit>`에서 `e.preventDefault()`로 새로고침을 막고, `new FormData(e.target)`로 `name`별 값을 읽을 수 있다.

## 주의
- `value`만 주고 `onChange`를 빼면 입력이 읽기 전용이 되어 글자를 칠 수 없다. 콘솔에도 경고가 뜬다. 의도한 것이면 `readOnly`를 붙인다.
- API 응답처럼 처음에 `null`·`undefined`일 수 있는 값을 `value`에 넣지 않는다. 비제어에서 제어로 바뀐다는 경고가 난다. `useState('''')`로 시작하거나 `value={v ?? ''''}`로 넘긴다.
- `onChange`에서 `toUpperCase()`로 바꾸거나 `setTimeout`으로 늦게 갱신하면 커서가 맨 앞으로 튄다. `e.target.value`를 그대로 동기적으로 넣는다.
- 컴포넌트 함수 안에 다른 컴포넌트를 정의하면 입력이 매번 새로 만들어져 커서가 튄다.',
 '입력창을 받아쓰기에 비유해 볼게요. 사용자가 글자를 치면 React가 그 글자를 공책(state)에 받아 적고, 입력창은 공책에 적힌 내용만 보여 줘요. 공책에 안 적으면 입력창도 바뀌지 않아요. 그래서 `value`만 주고 받아 적는 `onChange`를 빼면 글자가 안 쳐져요.

이렇게 state가 입력값을 정하는 입력을 제어 입력이라고 해요. 반대로 처음 값만 정해 주고 이후는 브라우저에 맡기는 입력은 비제어 입력이에요.

Vue의 `v-model`이 하던 일을 React에서는 `value`와 `onChange` 두 개로 직접 연결한다고 보면 돼요.

## 용어
- 이벤트 핸들러: 클릭이나 입력 같은 사용자 행동이 일어날 때 실행되는 함수예요. `onChange`, `onSubmit`처럼 `on`으로 시작해요.
- `e.target.value`: 이벤트가 일어난 입력창에 지금 들어 있는 글자예요.
- 제어 입력: `value`를 state로 넘겨, React가 값을 정하는 입력창이에요.

로그인 폼, 검색창, 글쓰기 화면처럼 사용자가 무언가를 입력하는 곳이면 AI가 만든 코드에서 거의 항상 보게 돼요.', '## 핵심
- 문자열 `value`를 받은 텍스트 입력, 불리언 `checked`를 받은 체크박스는 제어 입력으로 취급된다. React는 입력이 항상 그 값을 보여 주도록 강제한다.
- `onChange`는 키 입력마다 바로 실행되며 브라우저의 `input` 이벤트처럼 동작한다. React에서는 `onInput`보다 `onChange`가 관용적이다.
- 폼의 `<button>`은 `type`이 없으면 제출 버튼이 된다. 제출하지 않을 버튼은 `type="button"`을 단다.

## 순서
- 키 입력 → `onChange(e)` → `setText(e.target.value)` → 다시 렌더링 → 입력이 새 `value`를 표시한다.
- 갱신은 핸들러 안에서 동기적으로 해야 한다. state를 고치지 않으면 React가 키 입력마다 입력을 원래 `value`로 되돌리고, 늦게 고치면 커서가 맨 앞으로 튄다.
- 제출은 `onSubmit` → `e.preventDefault()`(기본은 현재 URL로 보내고 새로고침) → state나 `FormData`로 값 사용 순이다.

## 주의
- 한 입력이 생명주기 동안 제어와 비제어를 오가면 안 된다. `value`는 처음부터 끝까지 문자열이어야 한다.
- `type="number"`라도 state는 문자열로 받고, 계산할 때 `Number(age)`로 바꾼다.
- 입력마다 key가 바뀌거나 렌더링마다 state가 초기화되면 입력이 다시 마운트되어 커서가 튄다.', '제어 입력과 비제어 입력은 값의 주인이 누구냐의 선택이다. 제어 입력은 state가 주인이라 즉시 검증·다른 화면 반영이 쉽다. 비제어 입력은 브라우저가 주인이라 `defaultValue`로 시작해 제출 시점에 `FormData`로 한꺼번에 읽는다. 각 입력에 `name`을 주면 그것이 폼 데이터의 키가 되고, `Object.fromEntries(formData.entries())`로 평범한 객체로 바꾸거나 `fetch` 본문으로 바로 보낼 수 있다.

제어 입력의 대가는 렌더링 빈도다. 키 입력마다 state가 바뀌므로 그 state를 가진 컴포넌트가 큰 트리를 다시 그리면 타이핑이 느려진다. 문서가 권하는 첫 대안은 state를 입력과 관련된 작은 컴포넌트로 내리는 것이다. 바깥 화면이 입력값에 의존해 다시 그리기를 피할 수 없다면 `useDeferredValue`로 입력 반응성을 지킨다.

또 하나의 위험은 값 형태가 흔들리는 것이다. 처음 `undefined`였다가 문자열이 되면 React가 제어 여부를 판단할 수 없어 경고한다. 서버 데이터를 기다리는 폼은 빈 문자열을 기본값으로 둔다.',
 'import { useState } from ''react'';

export default function SignupForm() {
  const [name, setName] = useState('''');
  const [agree, setAgree] = useState(false);
  const [age, setAge] = useState(''20'');

  function handleSubmit(e) {
    e.preventDefault();
    const data = Object.fromEntries(new FormData(e.target).entries());
    console.log(data, Number(age) + 1);
  }

  return (
    <form onSubmit={handleSubmit}>
      <label>
        이름
        <input name="name" value={name} onChange={(e) => setName(e.target.value)} />
      </label>
      <label>
        나이
        <input name="age" type="number" value={age} onChange={(e) => setAge(e.target.value)} />
      </label>
      <label>
        <input
          type="checkbox"
          name="agree"
          checked={agree}
          onChange={(e) => setAgree(e.target.checked)}
        />
        약관 동의
      </label>
      <input name="memo" defaultValue="비제어 입력" />
      <button type="button" onClick={() => setName('''')}>지우기</button>
      <button type="submit" disabled={!agree}>가입</button>
    </form>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/reference/react-dom/components/input'),

-- data/seed/concepts/react/custom-hook.md
('커스텀 훅과 Hook 규칙', 'react', 'JUNIOR',
 '커스텀 훅은 이름이 `use`로 시작하고 안에서 다른 Hook을 부르는 함수로, 여러 컴포넌트가 쓰는 상태 로직을 재사용하게 한다. 공유되는 것은 로직이지 state 자체가 아니다.',
 '커스텀 훅은 여러 컴포넌트에서 똑같이 쓰는 동작을 하나로 묶어 둔 "나만의 Hook"이에요. 이름을 `use`로 시작하게 지어서 React와 도구가 Hook임을 알아보게 해요.', '커스텀 훅은 `useState`·`useEffect` 같은 Hook을 부르는 `useXxx` 함수다. 반환값은 불리언이나 객체 등 무엇이든 되고, 호출할 때마다 state와 Effect가 독립적으로 생긴다.', '커스텀 훅은 Effect 같은 구현 세부를 숨기고 컴포넌트가 의도만 드러내게 한다. 대신 생명주기를 흉내 내는 훅은 린터가 의존성을 검사하지 못하게 해 더 큰 문제를 만든다.',
 '## 핵심
- 이름은 `use` 다음에 대문자로 짓는다(`useOnlineStatus`). React 린트는 이 이름을 보고 Hook 호출 규칙을 검사한다.
- Hook과 컴포넌트만 다른 Hook을 부를 수 있다. Hook을 하나도 부르지 않는 함수는 `use`를 붙이지 않고 일반 함수(`getSorted`)로 둔다.
- 같은 커스텀 훅을 두 컴포넌트에서 부르면 각자 독립된 state와 Effect를 갖는다.
- 커스텀 훅 코드는 호출한 컴포넌트가 다시 렌더링될 때마다 다시 실행되므로 항상 최신 props·state를 받는다.

## 주의
- 중복된 코드마다 훅을 만들지 않는다. `useState` 하나를 감싸는 정도의 훅은 대개 불필요하다.
- `useMount`, `useEffectOnce` 같은 생명주기 래퍼 훅을 만들지 않는다. 의존성 변화를 무시하게 되고, 린트는 직접 쓴 `useEffect`만 검사하므로 잡지 못한다.
- 커스텀 훅도 컴포넌트처럼 순수해야 한다. 컴포넌트 본문의 일부로 보고 쓴다.
- 훅에 콜백을 받아 Effect 의존성에 그대로 넣으면 렌더링마다 Effect가 다시 연결된다.',
 '요리에 비유하면 커스텀 훅은 자주 쓰는 소스 레시피예요. 여러 요리(컴포넌트)에서 같은 소스를 쓴다면 레시피를 한 번 적어 두고 필요할 때마다 그대로 만들면 되죠. 다만 레시피를 공유할 뿐 소스 냄비를 같이 쓰는 건 아니에요. 각 요리가 자기 냄비에 소스를 따로 만들어요.

React에서도 같아요. 두 컴포넌트가 `useOnlineStatus()`를 부르면 같은 계산 방법을 쓰지만, 각자 자기 state를 따로 가져요.

Vue의 컴포저블(`useXxx` 함수)과 거의 같은 생각이라 Vue를 배웠다면 금방 익숙해질 거예요.

## 용어
- Hook: `useState`, `useEffect`처럼 `use`로 시작하는 React 함수예요.
- 커스텀 훅: 내가 직접 만든, 안에서 다른 Hook을 부르는 `use` 함수예요.
- 린트: 코드 규칙을 자동으로 검사해 주는 도구예요. React용 린트는 Hook 이름 규칙도 확인해요.

AI가 만든 코드에서 `hooks/` 폴더나 `useFetch`, `useAuth` 같은 이름을 보면 커스텀 훅이에요.', '## 핵심
- 커스텀 훅은 원하는 값을 돌려준다. `useOnlineStatus()`는 불리언을, `useFormInput(''Mary'')`는 `{ value, onChange }` 같은 props 객체를 돌려줄 수 있다.
- 한 훅의 반환값을 다른 훅의 입력으로 넘길 수 있다. 렌더링마다 최신 값이 넘어가므로 안쪽 Effect는 입력이 바뀔 때 다시 동기화한다.
- state를 실제로 공유하려면 커스텀 훅이 아니라 state를 부모로 끌어올려 props로 내려야 한다.

## 순서
- 컴포넌트가 렌더링 → 컴포넌트 본문이 위에서부터 실행 → 커스텀 훅 본문도 그 자리에서 실행 → 안의 `useState`·`useEffect`가 그 컴포넌트에 속하게 된다.
- 그래서 이름 규칙이 중요하다. `getColor()`는 state를 가질 수 없다고 읽히지만 `useOnlineStatus()`는 안에 state나 Effect가 있을 수 있다고 읽힌다.
- 나중에 Hook 호출이 들어갈 함수에 `use`를 붙여 두면, 그 순간부터 조건문 안에서 부를 수 없다는 점도 같이 지켜진다.

## 주의
- 훅이 받은 이벤트 콜백을 Effect 의존성에 넣으면 매번 재연결된다. `useEffectEvent`로 감싸면 의존성에서 빠지고 `roomId` 같은 진짜 의존성이 바뀔 때만 다시 실행된다.
- 거의 같은 데이터 요청 Effect 두 개는 `useData(url)` 하나로 정리할 수 있지만, 서로 다른 것을 동기화한다면 Effect를 따로 두는 것이 맞다.', '커스텀 훅의 설계 의도는 컴포넌트가 "어떻게"가 아니라 "무엇을"을 말하게 하는 것이다. 브라우저 이벤트 구독 같은 구현은 훅 안에 숨기고, 컴포넌트는 `useOnlineStatus()`처럼 의도만 남긴다. 이 경계는 업그레이드에도 유리하다. 같은 훅을 `useState`+`useEffect` 대신 `useSyncExternalStore`로 바꿔 서버·클라이언트 초기값 같은 경계 상황을 처리해도 호출하는 컴포넌트는 고칠 필요가 없었다.

포기하지 말아야 할 것은 구체성이다. 좋은 훅은 `useData(url)`, `useChatRoom(options)`, `useMediaQuery(query)`처럼 고수준의 구체적 용도에 맞춰 이름 짓고 할 수 있는 일을 제한한다. 지나치게 추상적인 API는 해결하는 것보다 많은 문제를 만든다. `useMount`처럼 `useEffect` 자체를 감싸는 생명주기 훅은 React의 패러다임에 맞지 않고, 의존성 변화를 무시해도 린트가 잡지 못한다.

Effect를 쓸 때마다 훅으로 감쌀지 검토하는 습관도 권장된다. Effect는 외부 시스템과의 동기화를 위한 탈출구라, 감싸 두면 데이터 흐름이 명시되고 다른 사람이 불필요한 의존성을 더하는 것을 막는다.',
 '// Adapted from react.dev (CC BY 4.0, https://react.dev/learn/reusing-logic-with-custom-hooks)
import { useEffect, useState } from ''react'';

function useOnlineStatus() {
  const [isOnline, setIsOnline] = useState(true);
  useEffect(() => {
    function handleOnline() {
      setIsOnline(true);
    }
    function handleOffline() {
      setIsOnline(false);
    }
    window.addEventListener(''online'', handleOnline);
    window.addEventListener(''offline'', handleOffline);
    return () => {
      window.removeEventListener(''online'', handleOnline);
      window.removeEventListener(''offline'', handleOffline);
    };
  }, []);
  return isOnline;
}

function useFormInput(initialValue) {
  const [value, setValue] = useState(initialValue);
  return { value, onChange: (e) => setValue(e.target.value) };
}

// Hook을 부르지 않으므로 use를 붙이지 않는다
function getInitials(first, last) {
  return first.charAt(0) + last.charAt(0);
}

export default function ProfileForm() {
  const isOnline = useOnlineStatus();
  const firstName = useFormInput(''Mary''); // 두 호출은 state가 각각 따로다
  const lastName = useFormInput(''Poppins'');

  return (
    <form>
      <input {...firstName} />
      <input {...lastName} />
      <p>{getInitials(firstName.value, lastName.value)}</p>
      <button disabled={!isOnline}>{isOnline ? ''저장'' : ''연결 끊김''}</button>
    </form>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/learn/reusing-logic-with-custom-hooks'),

-- data/seed/concepts/react/jsx-component.md
('컴포넌트와 JSX', 'react', 'BEGINNER',
 'React 컴포넌트는 화면 조각을 돌려주는 자바스크립트 함수이고, JSX는 그 함수 안에 HTML처럼 생긴 마크업을 쓰게 해 주는 문법 확장이다. 마크업과 렌더링 로직을 한곳에 두어 함께 고치기 쉽다.',
 '컴포넌트는 화면을 만드는 레고 블록 하나이고, JSX는 그 블록 안에 HTML처럼 생긴 모양을 그리는 문법이에요. 자바스크립트 파일 안에 바로 화면 모양을 적을 수 있어요.', 'React 컴포넌트는 JSX를 반환하는 자바스크립트 함수다. JSX는 자바스크립트 객체로 변환되고, 속성은 그 객체의 키가 되므로 `className`·`strokeWidth` 같은 camelCase 이름을 쓴다.', 'JSX는 HTML·CSS·JS를 파일로 나누던 방식 대신 렌더링 로직과 마크업을 컴포넌트 단위로 묶는다. 수정할 때 둘이 어긋나지 않는 대신, HTML보다 엄격한 규칙(닫힌 태그, camelCase)을 지켜야 한다.',
 '## 핵심
- 컴포넌트 하나는 자바스크립트 함수이고, 브라우저에 그릴 마크업을 JSX로 돌려준다.
- 여러 요소를 돌려주려면 부모 태그 하나나 Fragment(`<>` `</>`)로 감싼다. Fragment는 실제 HTML에 흔적을 남기지 않는다.
- 모든 태그를 닫는다. `<img>`는 `<img />`, `<li>`는 `</li>`까지 쓴다.
- 속성은 대부분 camelCase로 쓴다. `class`는 `className`, `stroke-width`는 `strokeWidth`가 된다. `aria-*`·`data-*`만 하이픈을 그대로 둔다.

## 주의
- HTML을 그대로 붙여 넣으면 닫지 않은 태그나 `class` 속성 때문에 JSX로 동작하지 않는다. 변환기를 쓰더라도 규칙을 알고 고칠 수 있어야 한다.
- JSX는 결국 자바스크립트 객체로 바뀌므로, 감싸지 않은 태그 두 개를 나란히 돌려줄 수 없다.
- 속성 이름이 틀리면 React가 브라우저 콘솔에 고칠 이름을 알려 주니, AI가 만든 코드를 실행했을 때 콘솔 경고를 먼저 확인한다.',
 '웹 페이지를 레고로 만든다고 생각해 보세요. 버튼, 목록, 프로필 사진 같은 블록을 하나씩 만들어 두고 조립하면 페이지가 돼요. React에서 이 블록 하나를 컴포넌트라고 불러요.

컴포넌트는 자바스크립트 함수인데, 함수가 돌려주는 값이 HTML처럼 생겼어요. 이 모양을 JSX라고 해요. HTML과 비슷하지만 조금 더 엄격해서, 태그를 꼭 닫아야 하고 `class` 대신 `className`이라고 써야 해요.

Vue를 배웠다면 `<template>`에 쓰던 마크업이 함수의 `return` 안으로 들어왔다고 보면 이해가 쉬워요.

## 용어
- 컴포넌트: 화면 한 조각을 만드는 함수. 다른 컴포넌트 안에서 태그처럼 다시 쓸 수 있어요.
- JSX: 자바스크립트 안에 HTML 같은 마크업을 쓰게 해 주는 문법 확장이에요. React와 따로 쓸 수도 있어요.
- Fragment: `<>`와 `</>`로 여러 요소를 묶는 빈 태그예요. 실제 화면 HTML에는 나타나지 않아요.

AI가 만든 React 코드를 열면 거의 모든 파일에서 `return (...)` 안의 JSX를 보게 돼요.', '## 핵심
- 컴포넌트는 함수이고 `return`에 JSX를 둔다. JSX는 내부적으로 평범한 자바스크립트 객체로 변환된다.
- JSX 속성은 객체의 키가 되므로 자바스크립트 변수 이름 규칙을 따른다. 하이픈을 쓸 수 없고 `class` 같은 예약어도 안 된다. 그래서 `className`, `strokeWidth`처럼 쓴다.
- 예외로 `aria-*`, `data-*` 속성은 HTML처럼 하이픈을 그대로 쓴다.

## 순서
- HTML을 JSX로 옮길 때는 루트 요소를 하나로 묶고, 모든 태그를 닫고, 속성을 camelCase로 바꾼다.
- 루트를 먼저 묶는 이유는 함수가 배열로 감싸지 않고서는 객체 두 개를 한꺼번에 돌려줄 수 없기 때문이다. 불필요한 `<div>`를 피하려면 Fragment를 쓴다.

## 주의
- `<img>`·`<input>`·`<br>`처럼 HTML에서 닫지 않던 태그도 `/>`로 닫아야 한다.
- 속성 이름을 잘못 쓰면 React가 콘솔에 올바른 이름을 제안하는 메시지를 출력한다. 화면에 뜨는 오류 메시지도 대부분 문제 위치를 알려 준다.
- HTML·SVG 변환기는 실무에서 편하지만, 결과를 검토하려면 위 규칙을 직접 알아야 한다.', 'JSX의 출발점은 관심사 분리 방식의 변화다. 예전에는 내용은 HTML, 디자인은 CSS, 로직은 JS 파일로 나눴지만, 페이지가 상호작용을 많이 하게 되면서 로직이 내용을 결정하는 일이 늘었다. React는 그래서 파일 종류가 아니라 컴포넌트 단위로 마크업과 렌더링 로직을 묶는다.

얻는 것은 동기화다. 한 컴포넌트를 고칠 때 마크업과 로직이 같은 곳에 있어 함께 바뀌고, 버튼과 사이드바처럼 관계없는 부분은 서로 격리되어 안전하게 바꿀 수 있다. 포기하는 것은 HTML의 관대함이다. JSX는 자바스크립트 객체로 변환되므로 객체 키 규칙을 따라야 하고, 루트 하나·닫힌 태그 같은 제약이 생긴다.

JSX와 React는 별개라는 점도 알아 둔다. JSX는 문법 확장이고 React는 라이브러리라 각각 따로 쓸 수 있으며, 컴포넌트를 JSX 없이 작성하는 방법도 있다. 다만 대부분의 코드베이스가 간결함 때문에 JSX를 택한다.',
 '// Adapted from react.dev (CC BY 4.0, https://react.dev/learn/writing-markup-with-jsx)
// HTML: <img src="/hedy.jpg" alt="Hedy" class="photo"> 는 JSX에서 오류
function ProfileCard() {
  return (
    <>
      <h1>오늘 할 일</h1>
      <img src="/hedy.jpg" alt="Hedy" className="photo" />
      <ul data-testid="todo-list" aria-label="할 일 목록">
        <li>신호등 설계</li>
        <li>영화 대본 연습</li>
      </ul>
      <svg width="24" height="24">
        <circle cx="12" cy="12" r="10" stroke="black" strokeWidth="2" fill="none" />
      </svg>
    </>
  );
}

export default function App() {
  return (
    <main className="page">
      <ProfileCard />
      <ProfileCard />
    </main>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/learn/writing-markup-with-jsx'),

-- data/seed/concepts/react/list-key.md
('React 리스트 렌더링과 key', 'react', 'BEGINNER',
 'React는 배열을 `map()`으로 JSX 요소 배열로 바꿔 목록을 그린다. 각 요소에는 형제 사이에서 고유하고 바뀌지 않는 `key`를 붙여야 React가 추가·삭제·정렬을 정확히 반영한다.',
 '목록을 그릴 때 항목마다 붙이는 이름표가 key예요. 이름표가 있어야 React가 항목이 추가되거나 순서가 바뀌어도 누가 누구인지 헷갈리지 않아요.', '배열을 `filter()`로 거르고 `map()`으로 JSX 배열을 만든다. `map()` 안의 요소에 데이터에서 온 안정적인 `key`를 주며, `key`는 컴포넌트 props로 전달되지 않는다.', 'key는 렌더링 사이에 배열 항목과 컴포넌트를 짝짓는 힌트다. 데이터에 포함된 안정적 id를 요구하는 대신, 재정렬·삽입·삭제에서도 상태와 DOM이 올바른 항목에 남는다.',
 '## 핵심
- `items.map(item => <li key={item.id}>{item.name}</li>)`처럼 `map()` 바로 안의 JSX 요소에 `key`를 준다.
- 일부만 보여 주려면 `filter()`로 먼저 걸러 새 배열을 만들고 그 결과를 `map()`한다.
- key는 문자열이나 숫자이고, 형제 사이에서만 고유하면 된다. 다른 배열에서는 같은 key를 다시 써도 된다.
- DB에서 온 데이터는 DB id를, 앱에서 만든 데이터는 증가 카운터·`crypto.randomUUID()`로 만들 때 정한 값을 key로 쓴다.

## 주의
- 배열 인덱스를 key로 쓰지 않는다. key를 안 주면 React가 인덱스를 쓰는데, 항목을 끼워 넣거나 지우거나 순서를 바꾸면 항목과 인덱스의 대응이 어긋나 미묘한 버그가 생긴다.
- `key={Math.random()}`처럼 렌더링 중에 key를 만들지 않는다. 매번 key가 달라져 모든 컴포넌트와 DOM이 새로 만들어지고 목록 안의 입력값도 사라진다.
- 화살표 함수에 `{`를 쓰면 `return`을 꼭 적는다. `item => { <li>..</li> }`는 아무것도 돌려주지 않는다.',
 '교실 사물함을 떠올려 보세요. 사물함에 "세 번째 칸"이라고만 써 두면, 학생 한 명이 전학 가서 칸을 당기는 순간 남의 물건이 내 칸에 들어와요. 학생 이름표를 붙여 두면 칸이 옮겨져도 물건 주인이 바뀌지 않죠. React 목록의 key가 바로 이 이름표예요.

목록은 데이터 배열을 `map()`으로 돌면서 항목마다 `<li>` 같은 요소를 하나씩 만들어 그려요. 이때 각 요소에 `key`를 붙여요. key를 빠뜨리면 브라우저 콘솔에 "Each child in a list should have a unique key prop" 경고가 떠요.

Vue의 `v-for`에 `:key`를 붙이던 것과 같은 이유예요.

## 용어
- `map()`: 배열의 각 항목을 다른 값으로 바꾼 새 배열을 만드는 함수예요.
- `filter()`: 조건에 맞는 항목만 남긴 새 배열을 만드는 함수예요.
- key: 같은 목록 안에서 항목을 구별하는 고유한 문자열이나 숫자예요.

AI가 만든 코드에서 `key={index}`나 `key={i}`가 보이면 목록이 바뀌는 화면인지 꼭 확인해 보세요.', '## 핵심
- `map()` 호출 바로 안에 있는 JSX 요소가 key를 받는다. 컴포넌트로 뽑아냈다면 `<Recipe key={r.id} {...r} />`처럼 호출하는 쪽에 key를 두고, 컴포넌트가 돌려주는 루트 요소에 두지 않는다.
- key는 React가 쓰는 힌트일 뿐 props로 전달되지 않는다. 자식이 id가 필요하면 `<Profile key={id} userId={id} />`처럼 따로 넘긴다.
- 항목 하나가 여러 DOM 노드를 그려야 하면 `<div>`로 감싸거나 `<Fragment key={...}>`를 쓴다. 짧은 `<>` 문법은 key를 받지 못한다.

## 순서
- 렌더링마다 React는 이전 key와 새 key를 비교해 같은 key의 항목을 같은 컴포넌트로 본다. 그래서 key는 렌더링 사이에 바뀌면 안 되고, 렌더링 중이 아니라 데이터에 미리 들어 있어야 한다.
- 데이터를 만들 때 key를 정해 두는 이유가 여기 있다. 렌더링할 때 만들면 매번 다른 key가 되어 짝을 찾지 못한다.

## 주의
- 인덱스 key는 순서가 절대 바뀌지 않는 정적 목록에서만 괜찮다.
- `Math.random()` key는 느리고 입력값을 잃게 만든다.
- 같은 배열을 `filter()` 두 번으로 나누면 항목마다 조건을 두 번 확인한다. 조건이 가벼우면 괜찮지만 무거우면 반복문 하나로 합친다.', 'key 설계의 핵심은 "항목의 정체성은 데이터가 가진다"는 것이다. React는 key로 배열 항목과 컴포넌트를 짝지어, 순서가 바뀌거나 중간에 항목이 들어가도 해당 항목의 상태와 DOM을 그대로 옮긴다. 그래서 key는 형제 사이에서 고유하고, 렌더링 사이에 바뀌지 않아야 한다.

선택지는 출처에 따라 갈린다. 서버 데이터면 DB id가 가장 자연스럽다. 클라이언트에서 만드는 항목이면 생성 시점에 증가 카운터, `crypto.randomUUID()`, `uuid` 같은 패키지로 id를 붙인다. id가 없고 중복이 없다고 확신할 수 있으면 재료 이름 같은 값도 쓸 수 있다.

위험은 두 방향이다. 인덱스 key는 삽입·삭제·정렬 때 상태가 다른 항목에 붙는 조용한 버그를 만든다. 반대로 매번 새로 만드는 무작위 key는 모든 항목을 다시 만들어 성능을 떨어뜨리고 입력값을 잃게 한다. 인덱스가 허용되는 경우는 순서가 변하지 않는 정적 목록뿐이다.',
 '// Adapted from react.dev (CC BY 4.0, https://react.dev/learn/rendering-lists)
import { Fragment } from ''react'';

const people = [
  { id: 1, name: ''퀴리'', profession: ''chemist'' },
  { id: 2, name: ''라마르'', profession: ''inventor'' },
  { id: 3, name: ''호지킨'', profession: ''chemist'' },
];

function Person({ personId, name }) {
  return <span data-id={personId}>{name}</span>;
}

export default function ChemistList() {
  const chemists = people.filter((p) => p.profession === ''chemist'');

  return (
    <>
      <ul>
        {chemists.map((p) => (
          // key는 map 바로 안의 요소에, 자식에게 필요한 id는 따로 넘긴다
          <li key={p.id}>
            <Person personId={p.id} name={p.name} />
          </li>
        ))}
      </ul>
      <dl>
        {people.map((p) => (
          <Fragment key={p.id}>
            <dt>{p.name}</dt>
            <dd>{p.profession}</dd>
          </Fragment>
        ))}
      </dl>
    </>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/learn/rendering-lists'),

-- data/seed/concepts/react/react-props.md
('React props와 children', 'react', 'BEGINNER',
 'props는 부모 컴포넌트가 자식에게 값을 넘기는 통로이고, 태그 사이에 넣은 JSX는 `children` prop으로 전달된다. 자식은 props를 읽기만 하며 바꾸지 않는다.',
 'props는 부모 컴포넌트가 자식에게 건네는 쪽지예요. 자식은 쪽지를 읽기만 하고 고치지 않아요. 태그 사이에 넣은 내용은 `children`이라는 이름의 쪽지로 전달돼요.', '부모는 JSX 속성으로 값을 넘기고, 자식 함수는 단일 인자인 props 객체를 `{ person, size = 100 }`처럼 구조 분해해 읽는다. 중첩한 JSX는 `children` prop으로 들어온다.', 'props는 함수 인자와 같은 역할을 해서 부모와 자식을 서로 몰라도 되게 만든다. 대신 값이 불변이라, 상호작용으로 바뀌는 데이터는 state로 따로 다뤄야 한다.',
 '## 핵심
- 부모는 HTML 속성처럼 `<Avatar person={user} size={100} />`로 넘기고, 자식은 `function Avatar({ person, size })`처럼 구조 분해로 읽는다.
- props에는 객체·배열·함수를 포함한 어떤 자바스크립트 값이든 넣을 수 있다.
- 기본값은 `{ size = 100 }`처럼 구조 분해에서 준다. prop이 없거나 `undefined`일 때만 적용되고 `null`·`0`이면 적용되지 않는다.
- `<Card><Avatar /></Card>`처럼 태그 안에 넣은 JSX는 `Card`의 `children` prop이 된다.

## 주의
- props는 읽기 전용 스냅숏이다. 자식이 props를 바꾸려 하지 말고, 사용자 입력에 반응해야 하면 state를 쓴다.
- `{...props}` 전개는 편하지만 아껴 쓴다. 여러 컴포넌트에서 반복된다면 컴포넌트를 나누고 `children`으로 내용을 넘기는 편이 낫다.
- 구조 분해할 때 괄호 안의 `{ }`를 빠뜨리면 의미가 달라진다. `function Avatar(person)`은 props 객체 전체를 `person`이라는 이름으로 받는다.',
 'props는 함수에 넘기는 인자와 비슷해요. 리모컨의 손잡이(knob)를 돌려 소리를 조절하듯, 부모가 넘기는 값에 따라 자식 컴포넌트의 모습이 달라져요.

넘길 때는 HTML 속성을 쓰듯 `<Avatar size={100} />`라고 적고, 받을 때는 함수 괄호 안에 `{ size }`처럼 이름을 적어 꺼내요. 숫자, 글자, 객체, 배열, 함수까지 무엇이든 넘길 수 있어요.

Vue의 props와 거의 같은 역할이고, 태그 사이에 내용을 끼워 넣는 `children`은 Vue의 기본 슬롯과 비슷하게 생각하면 돼요.

## 용어
- props: 부모가 자식 컴포넌트에 넘기는 값들을 담은 객체예요.
- 구조 분해: `{ person, size }`처럼 객체에서 필요한 값만 이름으로 꺼내는 자바스크립트 문법이에요.
- JSX: 자바스크립트 안에 `<Avatar />`처럼 HTML과 비슷한 모양으로 화면을 적는 문법이에요.
- children: 컴포넌트 태그 사이에 넣은 JSX예요. 카드·패널처럼 틀만 정하고 내용은 부모가 채우는 컴포넌트에서 자주 봐요.

AI가 만든 코드에서 `function Something({ ... })`처럼 함수 괄호 안에 중괄호가 있으면 props를 받는 부분이에요.', '## 핵심
- 전달은 두 단계다. 부모 JSX에 `person={{ name: ''Lin'' }}`처럼 적고, 자식에서 `function Avatar({ person, size })`로 읽는다. 이중 중괄호는 JSX 중괄호 안에 객체 리터럴을 넣은 것이다.
- 컴포넌트 함수는 인자를 하나(props 객체)만 받는다. 구조 분해는 `props.person`, `props.size`를 읽는 것과 같다.
- 기본값 `size = 100`은 prop이 빠졌거나 `size={undefined}`일 때 쓰인다. `null`이나 `0`은 그대로 전달된다.

## 순서
- 부모가 다시 렌더링되면 자식은 새 props를 받는다. 예를 들어 `time` prop이 매초 바뀌면 자식은 매번 그 시점의 값을 본다.
- 자식이 다른 값을 원하면 부모에게 새 props를 달라고 해야 한다. 부모가 새 객체를 넘기면 이전 props는 버려진다.

## 주의
- 자식에서 props를 직접 바꾸지 않는다. 입력에 따라 바뀌는 값은 state로 만든다.
- `<Avatar {...props} />` 전개는 받은 props를 쓰지 않고 그대로 넘기는 컴포넌트에 알맞다. 남용하면 어떤 값이 흐르는지 읽기 어렵고, 명시적으로 반복해 넘기는 쪽이 더 읽기 쉬울 때도 있다.
- `awards.length`로 계산할 수 있는 개수를 `awardCount` prop으로 따로 넘기지 않는다.', 'props가 주는 것은 독립성이다. 부모는 자식이 값을 어떻게 쓰는지 몰라도 넘기는 값을 바꿀 수 있고, 자식은 부모를 보지 않고도 쓰는 방식을 바꿀 수 있다. 함수 인자와 같은 계약이기 때문이다.

설계 선택지는 두 가지가 자주 부딪친다. 값을 하나씩 나눠 넘길지, `person` 같은 객체 하나로 묶어 넘길지는 문서도 대체로 동등하다고 본다. 더 중요한 갈림길은 `{...props}` 전개와 `children`이다. 전개가 곳곳에 퍼졌다면 컴포넌트 경계가 잘못 잡힌 신호이고, 내용을 JSX `children`으로 넘기도록 나누면 중간 컴포넌트가 몰라도 되는 값을 줄일 수 있다.

`children`은 컴포넌트에 구멍을 하나 뚫어 두고 부모가 임의의 JSX로 채우게 하는 방식이다. 패널·그리드 같은 시각적 래퍼에 잘 맞는다.

위험은 불변성을 잊는 것이다. props는 렌더링 시점의 읽기 전용 스냅숏이라, 자식 안에서 고쳐 상호작용을 구현하려 하면 동작하지 않는다. 그 역할은 state가 맡는다.',
 '// Adapted from react.dev (CC BY 4.0, https://react.dev/learn/passing-props-to-a-component)
function Avatar({ person, size = 100 }) {
  return (
    <img
      className="avatar"
      src={person.imageUrl}
      alt={person.name}
      width={size}
      height={size}
    />
  );
}

function Card({ title, children }) {
  return (
    <section className="card">
      <h2>{title}</h2>
      <div className="card-body">{children}</div>
    </section>
  );
}

export default function Profile() {
  const user = { name: ''Lin Lanying'', imageUrl: ''/lin.jpg'' };
  return (
    <Card title="작성자">
      <Avatar person={user} size={80} />
      <p>{user.name}</p>
    </Card>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/learn/passing-props-to-a-component'),

-- data/seed/concepts/react/use-context.md
('Context로 깊이 전달 (useContext)', 'react', 'JUNIOR',
 'Context는 부모가 아래 트리 전체에 값을 제공하고, 깊이 있는 자식이 `useContext`로 바로 읽게 하는 기능이다. 여러 단계로 props를 넘기는 prop drilling을 줄일 때 쓴다.',
 'Context는 집 안 어디서나 들리는 방송 같은 거예요. 위에서 한 번 방송하면 중간 방을 거치지 않고도 아래에 있는 컴포넌트가 바로 들을 수 있어요.', '`createContext(default)`로 Context를 만들고 `<MyContext value={v}>`로 하위 트리에 제공하며, 하위 컴포넌트는 `useContext(MyContext)`로 가장 가까운 제공자의 값을 읽는다.', 'Context는 중간 컴포넌트를 건너뛰는 암묵적 전달을 얻는 대신, 어떤 컴포넌트가 어떤 데이터를 쓰는지 props만큼 분명하지 않게 된다. 그래서 props와 children 분리를 먼저 시도한다.',
 '## 핵심
- `createContext(기본값)`으로 만들고 파일에서 export한다. 유일한 인자가 기본값이다.
- 제공은 `<ThemeContext value={theme}>...</ThemeContext>`처럼 감싸고, 읽기는 `const theme = useContext(ThemeContext)`로 한다.
- 이 제공 문법은 React 19부터다. React 18 이하 프로젝트나 기존 코드에서는 같은 자리에 `<ThemeContext.Provider value={theme}>`를 쓰며, 하는 일은 같다.
- 읽는 컴포넌트는 UI 트리에서 가장 가까운 위쪽 제공자의 값을 쓴다. 제공자가 없으면 기본값을 쓴다.
- 제공하는 쪽과 읽는 쪽 사이에 컴포넌트나 `<div>`가 몇 개 있어도 상관없다.

## 주의
- 몇 단계 넘긴다고 바로 Context로 옮기지 않는다. 먼저 props로 넘기고, 다음으로 컴포넌트를 나눠 JSX를 `children`으로 넘겨 본다.
- `useContext`도 Hook이라 컴포넌트 최상위에서만 부른다. 반복문·조건문 안에서 부르지 않는다.
- 서로 다른 Context는 서로 덮어쓰지 않는다. 값을 바꾸려면 같은 Context의 제공자를 더 안쪽에 둔다.',
 '학교 방송실을 떠올려 보세요. 교장 선생님이 전달할 말이 있을 때 반장 → 부반장 → 학생 순서로 쪽지를 돌리면 번거롭죠. 방송실에서 한 번 말하면 모든 교실이 바로 들어요. Context가 이 방송 역할을 해요.

React에서 값을 아래로 내릴 때는 보통 props를 써요. 그런데 아주 깊은 곳의 컴포넌트가 값을 필요로 하면, 중간 컴포넌트들은 쓰지도 않는 값을 계속 넘겨야 해요. 이럴 때 위쪽에서 Context로 값을 제공하고, 필요한 컴포넌트만 `useContext`로 꺼내 쓰면 돼요.

Vue의 `provide`/`inject`와 거의 같은 역할이에요.

## 용어
- prop drilling: 값을 깊은 곳까지 보내려고 여러 단계의 컴포넌트에 props를 계속 넘기는 상황이에요.
- 제공자: `<MyContext value={...}>`처럼 값을 아래 트리에 내려 주는 컴포넌트예요.
- 기본값: 위에 제공자가 없을 때 대신 쓰이는 값이에요.

AI가 만든 코드에서 다크 모드 테마, 로그인한 사용자 정보를 다루는 곳에서 자주 보게 돼요.', '## 순서
- 1단계: `export const LevelContext = createContext(1);`로 만든다.
- 2단계: 값이 필요한 컴포넌트에서 `useContext(LevelContext)`로 읽는다.
- 3단계: 값을 정하는 컴포넌트가 `<LevelContext value={level}>{children}</LevelContext>`로 자식을 감싼다.
- React 18 이하나 AI가 만든 기존 코드에서는 3단계가 `<LevelContext.Provider value={level}>`로 보인다. 같은 제공자이고, `.Provider` 없이 쓰는 형태는 React 19부터다.
- 3단계가 빠지면 읽는 쪽은 1단계의 기본값을 받는다. 제공자를 감쌌다면 가장 가까운 제공자의 값이 이긴다.

## 핵심
- 한 컴포넌트가 같은 Context를 읽고 다시 제공할 수 있다. `Section`이 위의 `level`을 읽어 `value={level + 1}`로 제공하면 중첩될수록 값이 커진다.
- 값은 고정된 것이 아니다. 다음 렌더링에 다른 값을 넘기면 그 Context를 읽는 아래 컴포넌트가 모두 갱신된다. 그래서 state와 함께 자주 쓴다.
- 기본값에는 객체를 포함해 어떤 값이든 줄 수 있다.

## 주의
- 쓰지 않는 값을 넘기는 중간 컴포넌트가 있다면 먼저 `<Layout><Posts posts={posts} /></Layout>`처럼 `children`으로 구조를 바꿔 본다.
- 한 컴포넌트가 여러 Context를 동시에 읽거나 제공해도 된다. 각 Context는 완전히 분리되어 있다.', 'Context는 CSS 상속과 닮은 방식이다. 위에서 정한 값이 아래로 흘러가고, 덮어쓰는 유일한 방법은 더 안쪽에 같은 Context 제공자를 두는 것이다. 덕분에 중간 컴포넌트를 바꾸지 않고 트리 깊은 곳에 값을 전달할 수 있다.

포기하는 것은 명시성이다. props는 어떤 컴포넌트가 어떤 데이터를 쓰는지 드러내지만 Context는 숨긴다. 그래서 문서는 순서를 권한다. 먼저 props로 넘기고, 다음으로 컴포넌트를 나눠 JSX를 `children`으로 넘겨 데이터를 정하는 곳과 쓰는 곳 사이 층을 줄인다. 둘 다 맞지 않을 때 Context를 고려한다. 몇 단계 깊다는 사실만으로 Context를 택할 이유는 되지 않는다.

잘 맞는 경우는 트리 곳곳의 먼 컴포넌트가 같은 정보를 필요로 할 때다. 테마, 현재 로그인 계정, 현재 라우트가 대표적이다. 대부분의 라우팅 라이브러리가 내부적으로 Context로 현재 경로를 들고 있어 링크가 자신이 활성인지 안다. 복잡한 상태는 reducer와 Context를 함께 써서 먼 컴포넌트까지 내리는 방식이 흔하다.',
 'import { createContext, useContext, useState } from ''react'';

const ThemeContext = createContext(''light'');

function ThemedButton({ children }) {
  const theme = useContext(ThemeContext);
  return <button className={''btn-'' + theme}>{children}</button>;
}

function Toolbar() {
  // 중간 컴포넌트는 theme을 몰라도 된다
  return (
    <div className="toolbar">
      <ThemedButton>저장</ThemedButton>
    </div>
  );
}

export default function App() {
  const [theme, setTheme] = useState(''dark'');
  return (
    <>
      <ThemeContext value={theme}>
        <Toolbar />
        <button onClick={() => setTheme(theme === ''dark'' ? ''light'' : ''dark'')}>
          테마 바꾸기
        </button>
      </ThemeContext>
      {/* 제공자 밖이라 기본값 ''light''를 읽는다 */}
      <ThemedButton>도움말</ThemedButton>
    </>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/learn/passing-data-deeply-with-context'),

-- data/seed/concepts/react/use-effect.md
('useEffect와 정리 함수', 'react', 'JUNIOR',
 '`useEffect`는 컴포넌트를 타이머·네트워크 연결·브라우저 이벤트 같은 React 밖의 외부 시스템과 동기화하는 Hook이다. setup 함수가 돌려준 정리(cleanup) 함수로 연결을 끊는다.',
 'useEffect는 화면이 그려진 뒤 바깥 세상과 연결하는 일을 맡기는 곳이에요. 연결했으면 끊는 방법(정리 함수)도 함께 적어 두면, React가 알맞은 때에 끊어 줘요.', '`useEffect(setup, deps)`는 커밋 뒤 setup을 실행하고, deps 중 하나라도 `Object.is`로 달라지면 이전 cleanup을 먼저 부른 뒤 setup을 다시 부른다. 언마운트 때도 cleanup을 부른다.', 'Effect를 생명주기가 아닌 "외부 시스템과의 동기화" 단위로 정의해, 의존성 변화마다 끊고 다시 잇는 대칭 구조를 강제한다. 대신 의존성을 마음대로 고를 수 없고 불필요한 Effect가 성능 문제의 원인이 되기 쉽다.',
 '## 핵심
- `useEffect(setup, dependencies?)`의 setup은 마운트 때 실행되고, 의존성이 바뀐 커밋마다 이전 값으로 cleanup → 새 값으로 setup 순으로 다시 실행되며, 언마운트 때 cleanup이 한 번 더 실행된다.
- 의존성 배열 `[a, b]`는 처음과 값이 바뀐 뒤에만, `[]`는 처음에만, 배열이 없으면 매 커밋 뒤에 실행된다. 비교는 `Object.is`다.
- Effect 안에서 읽는 props·state·컴포넌트 본문의 변수와 함수는 모두 의존성에 넣어야 한다. 의존성은 고르는 것이 아니다.
- 개발 모드 Strict Mode에서는 첫 setup 전에 setup+cleanup을 한 번 더 실행한다. cleanup이 setup을 정확히 되돌리면 차이가 없다.

## 주의
- 외부 시스템과 동기화하는 일이 아니면 Effect가 필요 없을 가능성이 크다. AI 코드에서 props로 계산할 값을 Effect에서 state로 옮기는 패턴을 자주 본다.
- `react-hooks/exhaustive-deps` 린트 경고를 주석으로 끄지 않는다. React가 틀린 의존성으로 동작하게 된다.
- Effect에서 state를 바꾸고 그 state가 다시 의존성이면 무한 루프가 된다. `setCount(c => c + 1)` 같은 업데이터로 의존성을 없앤다.
- 데이터를 가져올 때는 cleanup에서 `ignore = true`로 바꿔 늦게 도착한 응답을 버린다. 응답 순서는 보장되지 않는다.',
 '방에 들어가면 불을 켜고, 나갈 때는 끄는 것과 비슷해요. 컴포넌트가 화면에 나타나면 채팅 서버에 연결하고, 사라지면 연결을 끊어야 하죠. `useEffect` 안에 "켜는 일"을 쓰고, 그 함수가 돌려주는 함수에 "끄는 일"을 쓰면 돼요.

두 번째 인자인 배열에는 Effect가 쓰는 값을 적어요. 그 값이 바뀌면 React가 먼저 불을 끄고 새 값으로 다시 켜 줘요. 채팅방 번호가 바뀌면 이전 방 연결을 끊고 새 방에 연결하는 식이에요.

Vue를 배웠다면 `onMounted`·`onUnmounted`와 `watch`를 합친 것처럼 보일 수 있어요. "언제 실행할까"보다 "무엇과 맞춰 둘까"로 생각하면 더 이해하기 쉬워요.

## 용어
- Effect: 렌더링과 별개로, 타이머·네트워크·브라우저 이벤트처럼 React 밖의 것과 맞추는 코드예요.
- 정리 함수(cleanup): setup이 한 일을 되돌리는 함수예요. 연결을 끊거나 타이머를 지워요.
- 의존성 배열: Effect가 읽는 값의 목록이에요. 이 값이 바뀌면 Effect가 다시 실행돼요.

AI가 만든 코드에서 데이터를 불러오거나 `window`에 이벤트를 다는 곳에서 자주 보게 돼요.', '## 순서
- 마운트: setup 실행.
- 다시 렌더링 후 의존성이 바뀐 커밋: 이전 렌더의 cleanup → 새 렌더의 setup.
- 언마운트: 마지막 cleanup.
- cleanup이 먼저 도는 이유는 이전 값으로 맺은 연결(예: 이전 `roomId`)을 끊어야 새 값으로 다시 맺을 수 있기 때문이다.

## 핵심
- 의존성 배열은 항목 수가 고정되어야 하고 `[roomId, serverUrl]`처럼 인라인으로 쓴다.
- 렌더링 중에 만든 객체·함수는 매번 새 값이라 의존성에 넣으면 매 커밋마다 Effect가 다시 돈다. 그 객체를 Effect 안에서 만들어 원시값만 의존성에 남긴다.
- set 함수는 식별자가 안정적이라 의존성에서 빼도 된다.
- 상호작용이 아닌 Effect는 보통 브라우저가 그린 뒤 실행된다. 화면 깜빡임을 막아야 하면 `useLayoutEffect`를 쓴다.

## 주의
- `async` 함수를 쓰더라도 경쟁 상태를 막는 cleanup이 필요하다. `let ignore = false`를 두고 cleanup에서 `ignore = true`로 바꾼 뒤, 응답을 받으면 `ignore`를 확인한다.
- Effect는 클라이언트에서만 실행되고 서버 렌더링 중에는 실행되지 않는다.
- setup 없이 cleanup만 있는 코드는 문제 신호다.', '`useEffect`의 설계 의도는 Effect를 "외부 시스템과의 동기화"로 좁히는 것이다. 마운트·업데이트를 따로 다루지 않고, 의존성이 바뀔 때마다 끊고 다시 잇게 만들어 cleanup과 setup의 대칭을 강제한다. 개발 모드의 추가 setup+cleanup 사이클은 이 대칭이 깨진 코드를 드러내기 위한 장치다.

포기한 것은 자유로운 의존성 선택이다. 읽는 반응형 값은 모두 의존성이 되며, 빼려면 값이 반응형이 아님을 보여야 한다(컴포넌트 밖으로 옮기기, Effect 안에서 만들기, 업데이터 함수). 최신 값을 읽되 다시 실행하고 싶지 않으면 `useEffectEvent`로 Effect 이벤트를 분리한다.

데이터 가져오기는 대안을 먼저 본다. Effect로 가져오면 서버 렌더링이 안 되고, 네트워크 폭포와 캐시 부재, 보일러플레이트가 따른다. 문서는 프레임워크의 데이터 로딩이나 TanStack Query·useSWR·React Router 같은 클라이언트 캐시를 권한다.

반복되는 Effect는 `useChatRoom`처럼 커스텀 Hook으로 감싸 의도를 드러낸다. `useMemo`·`useCallback`으로 의존성을 고정하는 것은 마지막 수단이다.',
 '// Adapted from react.dev (CC BY 4.0, https://react.dev/reference/react/useEffect)
import { useEffect, useState } from ''react'';

function fetchBio(person) {
  return new Promise((resolve) => {
    setTimeout(() => resolve(person + ''의 소개''), 300);
  });
}

export default function Page({ person }) {
  const [bio, setBio] = useState(null);
  const [seconds, setSeconds] = useState(0);

  useEffect(() => {
    let ignore = false;
    setBio(null);
    fetchBio(person).then((result) => {
      if (!ignore) setBio(result);
    });
    return () => {
      ignore = true; // 늦게 온 이전 person 응답은 버린다
    };
  }, [person]);

  useEffect(() => {
    const id = setInterval(() => {
      setSeconds((s) => s + 1); // 업데이터라 seconds를 의존성에 넣지 않아도 된다
    }, 1000);
    return () => clearInterval(id);
  }, []);

  return (
    <section>
      <p>{bio ?? ''불러오는 중...''}</p>
      <p>{seconds}초 지남</p>
    </section>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/reference/react/useEffect'),

-- data/seed/concepts/react/use-memo-callback.md
('useMemo·useCallback 메모이제이션', 'react', 'SENIOR',
 '`useMemo`는 계산 결과를, `useCallback`은 함수 자체를 다시 렌더링 사이에 캐시해 의존성이 바뀔 때만 새로 만든다. 성능 최적화 용도로만 쓰고, 없어도 올바르게 동작하는 코드여야 한다.',
 'useMemo와 useCallback은 한 번 계산한 결과나 만든 함수를 기억해 두었다가, 재료가 그대로면 다시 만들지 않고 꺼내 쓰는 기능이에요. 화면이 느릴 때 쓰는 속도 개선 도구예요.', '`useMemo(calculateValue, deps)`는 값을, `useCallback(fn, deps)`는 함수를 캐시한다. deps를 `Object.is`로 이전과 비교해 같으면 이전 결과를 돌려주며, Strict Mode 개발 환경에서는 계산을 두 번 부른다.', '메모이제이션은 재계산·재렌더링을 건너뛰는 대신 의존성 관리와 가독성 비용을 낸다. 캐시는 의미 보장이 아니라 React가 버릴 수 있으므로, 동작이 캐시에 의존하면 state나 ref를 써야 한다.',
 '## 핵심
- `useMemo(calculateValue, deps)`는 첫 렌더링에 계산하고, 이후 deps가 `Object.is`로 모두 같으면 저장한 값을 돌려준다.
- `useCallback(fn, deps)`는 `useMemo(() => fn, deps)`와 같다. 함수를 돌려주는 계산을 감싸는 번거로움을 없앤 것이다.
- 쓸모가 있는 경우는 세 가지다. 눈에 띄게 느린 계산이면서 deps가 드물게 바뀔 때, `memo`로 감싼 자식에 props로 넘길 때, 다른 Hook의 의존성일 때.
- `console.time`으로 재서 1ms 이상이면 메모이제이션을 고려한다. 수천 개 객체를 만들거나 돌지 않는다면 대개 비싸지 않다.

## 주의
- 의존성 배열을 빠뜨리면 매 렌더링마다 다시 계산한다. AI 코드에서 `useMemo(() => ...)`만 쓰고 두 번째 인자가 없는 경우를 확인한다.
- 렌더링마다 새로 만드는 객체를 deps에 넣으면 메모이제이션이 매번 깨진다. 그 객체를 계산 안으로 옮긴다.
- 모든 값을 감싸지 않는다. 대부분은 이득도 해도 크지 않지만 읽기 어려워진다.
- 반복문 안에서 `useMemo`를 부를 수 없다. 항목을 컴포넌트로 뽑아 그 최상위에서 부르거나 그 컴포넌트를 `memo`로 감싼다.',
 '수학 숙제에서 긴 계산을 한 번 하고 답을 메모해 두는 것과 비슷해요. 문제의 숫자가 그대로면 메모를 보고 답을 쓰고, 숫자가 바뀌었을 때만 다시 계산하죠.

React 컴포넌트는 다시 렌더링될 때마다 본문 전체가 다시 실행돼요. 그래서 큰 목록을 거르는 계산도 관계없는 값이 바뀔 때마다 다시 돌아요. `useMemo`로 감싸면 재료(의존성)가 그대로일 때 이전 결과를 꺼내 써요. `useCallback`은 계산 결과 대신 함수를 기억해 두는 버전이에요.

Vue의 `computed`가 자동으로 하던 캐시를, React에서는 의존성을 직접 적어 가며 한다고 생각하면 돼요.

## 용어
- 메모이제이션: 계산 결과를 저장해 두고 같은 입력이면 다시 쓰는 기법이에요.
- 의존성 배열: 계산에 쓰는 값의 목록이에요. 이 중 하나라도 바뀌면 다시 계산해요.
- `memo`: props가 그대로면 자식 컴포넌트를 다시 그리지 않게 감싸는 함수예요.

AI가 만든 코드에 `useMemo`·`useCallback`이 아주 많다면, 정말 필요한 곳인지 한 번 따져 볼 만해요.', '## 순서
- 첫 렌더링: 인자 없이 `calculateValue()`를 호출해 결과를 저장하고 돌려준다.
- 다음 렌더링: deps의 각 항목을 이전 값과 `Object.is`로 비교한다. 모두 같으면 저장한 값을, 하나라도 다르면 다시 계산해 저장하고 돌려준다.
- 그래서 `useMemo`는 첫 렌더링을 빠르게 하지 못하고, 업데이트 때 일을 건너뛸 뿐이다.

## 핵심
- 부모가 다시 렌더링되면 자식도 기본적으로 모두 다시 렌더링된다. 자식을 `memo`로 감싸면 props가 같을 때 건너뛰지만, 매번 새 배열·객체·함수를 넘기면 props가 늘 달라 효과가 없다.
- 이때 넘기는 값은 `useMemo`, 넘기는 함수는 `useCallback`으로 같은 참조를 유지한다.
- deps는 계산 안에서 읽는 모든 반응형 값(props, state, 본문의 변수·함수)이고, React 린트가 빠진 것을 검사한다.

## 주의
- `useMemo(() => { matchMode: ''whole'' }, deps)`는 객체가 아니라 함수 본문으로 해석되어 `undefined`를 돌려준다. 명시적으로 `return`을 쓴다.
- 계산 함수는 순수해야 한다. Strict Mode에서 두 번 불려도 결과가 같아야 하며, props를 바꾸는 것은 버그다.
- Effect 의존성으로 쓰는 객체는 `useMemo`보다 Effect 안에서 만드는 것이 낫다.', '설계상 `useMemo`는 성능 최적화일 뿐 의미 보장이 아니다. React는 개발 중 파일 수정, 첫 마운트 중 일시 중단 같은 이유로 캐시를 버릴 수 있고, 앞으로 가상화 목록처럼 화면 밖 항목의 캐시를 버리는 기능도 생길 수 있다. 그래서 값이 유지되어야 동작이 맞는다면 state나 ref를 써야 한다. 코드는 메모이제이션 없이 먼저 올바르게 동작해야 한다.

다른 선택지가 먼저다. 문서는 메모이제이션이 필요 없게 만드는 원칙을 든다. 래퍼가 JSX를 `children`으로 받게 하기, state를 필요한 만큼만 끌어올리기, 렌더링 로직을 순수하게 두기, state를 고치는 불필요한 Effect 없애기, 객체·함수를 Effect 안이나 컴포넌트 밖으로 옮겨 의존성 줄이기다. 그래도 느리면 React DevTools Profiler로 이득을 볼 컴포넌트를 찾는다. React Compiler는 값과 함수를 자동으로 메모이제이션해 수동 `useMemo`의 필요를 줄인다.

위험은 과잉 적용이다. 모든 것을 감싸면 가독성이 떨어지고, 늘 새로 만들어지는 값 하나가 컴포넌트 전체의 메모이제이션을 깨뜨린다. 페이지 일부를 통째로 바꾸는 정도의 거친 상호작용 앱에는 대개 필요 없고, 도형을 움직이는 편집기처럼 세밀한 상호작용에서 효과가 있다.',
 '// Adapted from react.dev (CC BY 4.0, https://react.dev/reference/react/useMemo)
import { memo, useCallback, useMemo, useState } from ''react'';

function filterTodos(todos, tab) {
  return todos.filter((t) => (tab === ''done'' ? t.done : tab === ''active'' ? !t.done : true));
}

const TodoList = memo(function TodoList({ items, onToggle }) {
  return (
    <ul>
      {items.map((t) => (
        <li key={t.id} onClick={() => onToggle(t.id)}>
          {t.done ? ''✔ '' : ''''}{t.text}
        </li>
      ))}
    </ul>
  );
});

export default function TodoPage({ todos, setTodos }) {
  const [tab, setTab] = useState(''all'');
  const [dark, setDark] = useState(false);

  // dark만 바뀔 때는 다시 거르지 않고, TodoList도 같은 items를 받아 건너뛴다
  const visible = useMemo(() => filterTodos(todos, tab), [todos, tab]);

  const handleToggle = useCallback(
    (id) => {
      setTodos((prev) => prev.map((t) => (t.id === id ? { ...t, done: !t.done } : t)));
    },
    [setTodos]
  );

  return (
    <div className={dark ? ''dark'' : ''light''}>
      <button onClick={() => setDark(!dark)}>테마</button>
      <button onClick={() => setTab(''all'')}>전체</button>
      <button onClick={() => setTab(''active'')}>진행 중</button>
      <button onClick={() => setTab(''done'')}>완료</button>
      <TodoList items={visible} onToggle={handleToggle} />
    </div>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/reference/react/useMemo'),

-- data/seed/concepts/react/use-state.md
('useState 상태', 'react', 'BEGINNER',
 '`useState`는 컴포넌트에 기억할 값(state)을 추가하는 Hook이다. `[값, set함수]` 쌍을 돌려주고, set 함수를 부르면 다음 렌더링에서 새 값으로 화면을 다시 그린다.',
 'useState는 컴포넌트에 기억할 값(state 변수)을 하나 더해 주는 React Hook이에요. 함께 받은 set 함수로 값을 바꾸면 React가 컴포넌트를 다시 렌더링해요.', '`useState(initialState)`는 현재 state와 set 함수를 돌려준다. set 함수는 다음 값이나 업데이터 함수를 받고, 다음 렌더링을 예약하며, 이벤트 핸들러 안의 여러 호출은 한 번에 묶어 처리된다.', 'state를 읽기 전용 스냅숏으로 두고 교체만 허용해, React가 `Object.is` 비교만으로 다시 그릴지 정할 수 있게 했다. 대신 객체·배열 state는 직접 고치지 못하고 언제나 새 객체로 바꿔 넣어야 한다.',
 '## 핵심
- `const [count, setCount] = useState(0)`처럼 배열 구조 분해로 받고, 이름은 `[something, setSomething]`으로 짓는다.
- 초기값은 첫 렌더링에만 쓰인다. 계산이 무거우면 `useState(createTodos)`처럼 함수 자체를 넘긴다.
- set 함수는 다음 렌더링의 값만 바꾼다. 호출 직후에 변수를 읽으면 여전히 이전 값이다.
- 이전 값을 기준으로 여러 번 바꿀 때는 `setCount(c => c + 1)` 같은 업데이터 함수를 쓴다.

## 주의
- 객체·배열 state를 직접 바꾸지 않는다. `form.name = ''x''; setForm(form)`은 같은 참조라 `Object.is`로 같다고 보고 다시 그리지 않는다. `setForm({ ...form, name: ''x'' })`처럼 새 객체로 바꾼다.
- `onClick={handleClick()}`처럼 렌더링 중에 set을 부르는 핸들러를 호출하면 "Too many re-renders" 오류가 난다. `onClick={handleClick}`으로 함수를 넘긴다.
- `useState`는 컴포넌트나 커스텀 Hook의 최상위에서만 부른다. 반복문·조건문 안에서 부르지 않는다.',
 '`useState`는 컴포넌트에 state 변수를 하나 더해 주는 Hook이에요. `const [count, setCount] = useState(0)`처럼 쓰면 처음 값은 0이 되고, 돌려받은 `setCount`로 값을 바꿀 수 있어요.

값이 적힌 메모장과 그 값을 고치는 펜을 한 쌍으로 받는다고 생각하면 이해하기 쉬워요. set 함수에 새 값을 넘기면 React가 컴포넌트를 다시 렌더링해서 화면이 바뀌어요.

React에서 state는 읽기 전용으로 다뤄요. 그래서 객체를 직접 고치지 말고 `{ ...form }`처럼 새 객체를 만들어 set 함수에 넘겨야 해요.

## 용어
- state 변수: `useState`가 컴포넌트에 더해 주는 값이에요. set 함수로 바꿔요.
- Hook: `useState` 같은 React 함수예요. 컴포넌트나 직접 만든 Hook의 최상위에서만 부를 수 있고, 반복문·조건문 안에서는 부를 수 없어요.
- 다시 렌더링: set 함수가 일으키는 일로, 컴포넌트를 새 state로 다시 그리는 거예요.

처음에는 입력창에 적은 글자나 버튼을 누른 횟수를 state에 담는 예제부터 따라 해 보세요.', '## 핵심
- `useState(initialState)`는 두 값을 가진 배열을 돌려준다. 첫 렌더링의 state는 초기값과 같고, 이후 초기값 인자는 무시된다.
- 함수를 넘기면 초기화 함수로 보고 초기화 때 한 번만 부른다. `useState(createTodos())`처럼 호출 결과를 넘기면 매 렌더링마다 함수가 실행된다.
- 이름은 `[something, setSomething]`처럼 배열 구조 분해로 짓는 것이 관례다.

## 순서
- set을 부르면 값이 즉시 바뀌지 않는다. React는 이벤트 핸들러가 모두 끝난 뒤 쌓인 업데이트를 한 번에 처리해 다시 그린다(배칭).
- 그래서 42에서 `setAge(age + 1)`을 세 번 불러도 43이 된다. 세 번 모두 같은 스냅숏 `age`를 읽기 때문이다.
- `setAge(a => a + 1)`을 세 번 부르면 React가 업데이터를 큐에 넣고 다음 렌더링에서 차례로 적용해 45가 된다.

## 주의
- set 직후 `console.log(count)`는 이전 값을 찍는다. 다음 state 값을 써야 하면 set 함수에 넘기기 전에 `const next = count + 1`처럼 변수에 저장해 둔다.
- 객체·배열을 직접 고친 뒤 같은 참조를 넘기면 `Object.is`로 같다고 보아 업데이트가 무시된다. `{ ...form }`처럼 새 객체로 바꿔 넣는다.
- 개발 모드 Strict Mode에서는 초기화 함수와 업데이터를 두 번 부른다. 함수가 순수하면 동작에 영향이 없고, 두 호출 중 한 결과는 버려진다.', 'state를 불변 스냅숏으로 다루는 설계 덕분에 React는 새 값과 현재 값을 `Object.is`로만 비교해 같으면 그 컴포넌트와 자식의 다시 그리기를 건너뛸 수 있다. 대신 객체와 배열은 직접 고치면 업데이트가 무시되므로, 언제나 새 객체로 바꿔 넣어야 한다.

현재 props·state로 계산할 수 있는 값은 state로 두지 않고 렌더링 중에 계산하며, 비싸면 `useMemo`를 쓴다. 하위 트리 전체를 초기화해야 하면 `<Form key={version} />`처럼 `key`를 바꿔 컴포넌트를 새로 만든다.

이전 렌더링 정보를 담으려 렌더링 중에 set을 부르는 패턴은 조건문 안에서, 현재 렌더링 중인 컴포넌트의 state에만 허용된다. 조건이 빠지면 무한히 다시 그리다 멈춘다. 문서는 이 패턴이 이해하기 어려워 보통 피하는 편이 낫지만 Effect 안에서 state를 갱신하는 것보다는 낫다고 설명한다. 렌더링 중 set을 부르면 React는 그 컴포넌트가 return한 직후, 자식을 그리기 전에 다시 렌더링하므로 자식이 두 번 렌더링되지 않는다.',
 '// Adapted from react.dev (CC BY 4.0, https://react.dev/reference/react/useState)
import { useState } from ''react'';

function createInitialTodos() {
  return [{ id: 1, text: ''문서 읽기'', done: false }];
}

export default function TodoApp() {
  const [todos, setTodos] = useState(createInitialTodos);
  const [text, setText] = useState('''');
  const [count, setCount] = useState(0);

  function handleAdd() {
    const next = { id: Date.now(), text, done: false };
    setTodos([...todos, next]);
    setText('''');
  }

  function handleToggle(id) {
    // 이렇게 쓰면 갱신 안 됨: todo.done = !todo.done; setTodos(todos)
    setTodos(todos.map((t) => (t.id === id ? { ...t, done: !t.done } : t)));
  }

  function handleTriple() {
    setCount((c) => c + 1);
    setCount((c) => c + 1);
    setCount((c) => c + 1);
  }

  return (
    <div>
      <input value={text} onChange={(e) => setText(e.target.value)} />
      <button onClick={handleAdd}>추가</button>
      <ul>
        {todos.map((t) => (
          <li key={t.id} onClick={() => handleToggle(t.id)}>
            {t.done ? ''✔ '' : ''''}{t.text}
          </li>
        ))}
      </ul>
      <button onClick={handleTriple}>+3 ({count})</button>
    </div>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/reference/react/useState'),

-- ───────────── cs ─────────────

-- data/seed/concepts/cs/base64.md
('Base64 인코딩', 'cs', 'BEGINNER',
 'Base64는 바이너리 데이터를 영문자·숫자·`+`·`/` 64개 문자로 바꿔 텍스트만 다루는 곳에 실어 보내는 인코딩이다. 누구나 되돌릴 수 있으므로 암호화가 아니다.',
 'Base64는 그림·파일 같은 데이터를 글자 64종류만으로 다시 적어서, 글자만 받는 곳에도 보낼 수 있게 해 줘요. 자물쇠가 아니라 번역이라 누구나 원래대로 되돌릴 수 있어요.', 'Base64는 3바이트를 4문자로 바꾸고 모자란 부분은 `=`로 채운다. 자바에서는 `Base64.getEncoder().encodeToString()`, URL용은 `Base64.getUrlEncoder().withoutPadding()`을 쓴다.', 'Base64는 크기가 약 33% 늘어나는 대가로 바이너리를 텍스트 전용 경로에 안전하게 싣는다. 알파벳·패딩·줄바꿈 규칙이 변형마다 달라서, 어느 형식인지를 양쪽이 명시적으로 맞춰야 한다.',
 '## 핵심
- RFC 4648의 Base64는 입력을 24비트(3바이트)씩 묶고, 6비트씩 4개로 나눠 `A-Z a-z 0-9 + /` 중 한 문자로 바꾼다. 그래서 결과는 원본보다 약 4/3배 길다.
- 마지막 묶음이 3바이트가 안 되면 `=`로 채운다. 예: `"f"` → `Zg==`, `"foobar"` → `Zm9vYmFy`.
- URL·파일 이름에 쓰는 base64url은 `+` 대신 `-`, `/` 대신 `_`를 쓴다. JWT의 각 부분이 이 형식(패딩 없음)이다.
- 자바는 `java.util.Base64`의 `getEncoder()`·`getUrlEncoder()`·`getDecoder()`를 쓴다.

## 주의
- Base64는 기밀성을 전혀 주지 않는다. HTTP Basic 인증의 `Authorization: Basic ...` 값이나 JWT 페이로드는 누구나 디코딩해 읽을 수 있으므로, 비밀은 HTTPS로 보호하고 토큰에 민감한 정보를 넣지 않는다.
- 일반 Base64와 base64url은 서로 다른 형식이다. JWT를 `getDecoder()`로 읽으면 `-`·`_`에서 실패하니 `getUrlDecoder()`를 쓴다.
- 알파벳 밖 문자는 기본적으로 거부해야 한다. 공백이나 줄바꿈이 섞인 입력을 그냥 받아 주면 검증을 우회하는 통로가 될 수 있다.',
 '친구에게 사진을 문자 메시지로만 보내야 한다고 생각해 보세요. 사진은 글자가 아니라서 그대로는 못 보내요. 그래서 사진의 데이터를 정해진 64개 글자(대문자, 소문자, 숫자, `+`, `/`)만 써서 길게 받아 적고, 받는 쪽이 같은 규칙으로 다시 사진으로 되돌려요. 이게 Base64예요.

중요한 점은 이 규칙이 비밀이 아니라는 거예요. 규칙을 아는 사람은 누구나 원래 내용으로 되돌릴 수 있어요. 그래서 비밀번호를 Base64로 바꿔도 숨겨진 게 아니에요.

## 용어
- **인코딩**: 정해진 규칙에 따라 데이터를 다른 모양으로 바꾸는 일이에요. 암호화와 달리 열쇠가 없어요.
- **바이너리**: 이미지·파일처럼 글자로 읽을 수 없는 바이트 데이터예요.
- **패딩**: 길이를 맞추려고 끝에 붙이는 `=` 문자예요.
- **JWT**: 로그인 정보를 담은 토큰으로, 점으로 나뉜 세 부분이 Base64의 한 종류로 적혀 있어요.

로그인 토큰(JWT)을 들여다볼 때, 이미지를 JSON에 넣어 보낼 때, `Authorization: Basic` 헤더를 볼 때 만나게 돼요.', '## 순서
1. 입력 바이트를 앞에서부터 3바이트(24비트)씩 묶는다.
2. 24비트를 6비트씩 4조각으로 나누고, 각 값(0~63)을 알파벳 표의 문자로 바꾼다.
3. 마지막에 1바이트가 남으면 문자 2개 + `==`, 2바이트가 남으면 문자 3개 + `=`를 붙인다.

## 왜 이 순서인가
6비트는 정확히 64가지 값을 가지므로 문자 하나에 대응시킬 수 있고, 8과 6의 최소공배수가 24라서 3바이트가 4문자로 딱 떨어진다.

## 핵심
- `Base64.getEncoder()`: `+`·`/`와 `=` 패딩을 쓰는 기본 형식.
- `Base64.getUrlEncoder().withoutPadding()`: `-`·`_`를 쓰고 패딩을 뺀다. JWT·URL 쿼리에 쓴다. 길이를 따로 알 수 있으면 패딩을 생략해도 된다는 것이 RFC 4648의 입장이다.
- RFC 4648은 참조하는 명세가 요구하지 않는 한 줄바꿈을 넣지 않는다고 정한다. MIME 형식처럼 줄 길이를 제한하는 명세는 예외다.

## 주의
- 디코딩한 결과를 문자열로 만들 때도 `StandardCharsets.UTF_8`을 명시하는 편이 안전하다.
- "인코딩했으니 안전하다"는 오해가 흔하다. AI가 만든 코드에서 비밀번호를 Base64로만 바꿔 저장하는 경우가 있는데, 비밀번호는 해시 함수로 저장한다.', 'Base64의 설계 목표는 데이터를 이해하지 못하는 경로에서도 손상 없이 운반하는 것이다. 그래서 크기 증가를 받아들이고, 안전하게 지나가는 문자만 골랐다. RFC 4648은 이 인코딩이 계산적 기밀성을 전혀 제공하지 않는다고 분명히 적는다.

## 다른 선택지
- **base64url**: URL·파일 이름에 안전한 문자로 바꾼 변형이다. RFC는 일반 Base64와 같은 것으로 취급하지 말라고 한다.
- **Base32**: 대문자와 숫자 2~7만 써서 대소문자를 구분하지 않는 환경에 맞지만 더 길어진다.
- **Base16(hex)**: 가장 단순하고 패딩이 필요 없지만 크기가 두 배가 된다.

## 위험
- 알파벳 밖 문자를 무시하는 디코더는 같은 데이터에 여러 표현을 허용하게 되고, RFC는 이것이 은닉 채널로 악용될 수 있다고 경고한다. 기본은 거부다.
- 패딩·줄바꿈 처리를 양쪽이 다르게 하면 서명 검증처럼 바이트가 정확히 같아야 하는 곳에서 실패한다. 서명은 디코딩한 바이트가 아니라 합의된 인코딩 문자열 기준인지 먼저 확인한다.',
 'import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class Base64Demo {

    public static void main(String[] args) {
        Base64.Encoder std = Base64.getEncoder();
        System.out.println(std.encodeToString("f".getBytes(StandardCharsets.UTF_8)));      // Zg==
        System.out.println(std.encodeToString("foobar".getBytes(StandardCharsets.UTF_8))); // Zm9vYmFy

        // 같은 바이트라도 기본형과 base64url은 결과가 다르다
        byte[] raw = {(byte) 0xFB, (byte) 0xFF};
        System.out.println(std.encodeToString(raw));                                     // +/8=
        System.out.println(Base64.getUrlEncoder().withoutPadding().encodeToString(raw)); // -_8

        // Basic 인증 헤더: 누구나 되돌릴 수 있다 (암호화가 아님)
        String header = "Basic " + std.encodeToString("admin:secret".getBytes(StandardCharsets.UTF_8));
        System.out.println(header); // Basic YWRtaW46c2VjcmV0
        byte[] decoded = Base64.getDecoder().decode(header.substring("Basic ".length()));
        System.out.println(new String(decoded, StandardCharsets.UTF_8)); // admin:secret

        // JWT의 헤더 부분은 base64url(패딩 없음)이라 URL 디코더로 읽는다
        String jwtHeader = "eyJhbGciOiJIUzI1NiJ9";
        byte[] json = Base64.getUrlDecoder().decode(jwtHeader);
        System.out.println(new String(json, StandardCharsets.UTF_8)); // {"alg":"HS256"}

        // 알파벳 밖 문자는 거부된다
        try {
            Base64.getDecoder().decode("Zm9v*mFy");
        } catch (IllegalArgumentException e) {
            System.out.println("거부됨: " + e.getMessage());
        }
    }
}',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc4648'),

-- data/seed/concepts/cs/browser-rendering.md
('브라우저 렌더링 과정', 'cs', 'JUNIOR',
 '브라우저는 HTML을 받아 DOM을, CSS로 CSSOM을 만들고, 둘을 합친 렌더 트리로 레이아웃(위치·크기)을 계산한 뒤 화면에 페인트한다. 이 순서를 알면 느린 첫 화면과 버벅임의 원인을 찾을 수 있다.',
 '브라우저는 받은 HTML·CSS를 설계도로 삼아 화면에 무엇이 어디에 들어갈지 정하고, 그다음 색을 칠해 화면을 완성해요. 집을 짓는 순서와 비슷해요.', '브라우저는 DOM·CSSOM 생성 → 렌더 트리 → 레이아웃 → 페인트 → 합성 순서로 화면을 그린다. `async`·`defer` 없는 스크립트는 파싱을 막고, 크기 변화는 리플로우를 일으킨다.', '브라우저는 대부분의 작업을 하나의 메인 스레드에서 단계적으로 처리해 구현을 단순하게 유지하는 대신, 파싱·스크립트·레이아웃이 서로를 기다리게 된다. 최적화는 이 단계 사이의 막힘을 줄이는 일이다.',
 '## 핵심
- 요청 전에 DNS 조회, TCP 핸드셰이크, (HTTPS면) TLS 협상을 거친다.
- HTML을 파싱해 **DOM**을, CSS를 파싱해 **CSSOM**을 만든다. 프리로드 스캐너가 파싱보다 앞서 CSS·JS·웹 폰트를 미리 요청한다.
- DOM과 CSSOM을 합쳐 **렌더 트리**를 만든다. `display: none` 요소는 빠지고 `visibility: hidden` 요소는 공간을 차지하므로 들어간다.
- **레이아웃**에서 각 노드의 너비·높이·위치를 정하고, **페인트**에서 픽셀로 그린 뒤, 레이어가 여러 개면 **합성**한다. 이 다섯 단계(DOM·CSSOM·렌더 트리·레이아웃·페인트)를 중요 렌더링 경로라 부른다.

## 주의
- `async`·`defer` 없는 `<script>`는 HTML 파싱을 멈춘다. 실행 순서가 상관없으면 `async`나 `defer`를 붙인다.
- 크기를 지정하지 않은 이미지는 도착한 뒤 리플로우를 일으킨다. `<img>`에 `width`·`height`를 적어 공간을 미리 잡는다.
- 큰 JS 번들은 화면이 보인 뒤에도 메인 스레드를 오래 차지해 클릭·스크롤 반응을 늦춘다.',
 '브라우저가 화면을 그리는 과정은 집을 짓는 일과 비슷해요. 먼저 설계도(HTML)를 보고 방이 몇 개고 어떻게 이어지는지 정리해요. 다음으로 인테리어 지침(CSS)을 보고 벽 색과 크기를 정해요. 둘을 합쳐 실제로 보일 것만 골라낸 뒤, 각 방의 위치와 크기를 재고(레이아웃), 마지막에 페인트칠을 해요(페인트).

중간에 설계가 바뀌면 다시 재고 다시 칠해야 해서 느려져요. 사진 크기를 모른 채 자리를 잡았다가 사진이 도착하면 다른 요소들이 밀려나는 것이 그 예예요.

## 용어
- **DOM**: HTML 태그를 나무 모양으로 정리한 구조예요. 자바스크립트가 이걸 바꿔 화면을 바꿔요.
- **CSSOM**: CSS 규칙을 나무 모양으로 정리한 구조예요.
- **레이아웃(리플로우)**: 요소마다 위치와 크기를 계산하는 단계예요. 다시 계산하는 걸 리플로우라고 해요.
- **페인트**: 계산된 상자를 실제 화면 픽셀로 칠하는 단계예요.

첫 화면이 하얗게 오래 비어 있을 때, 페이지가 뜨는 도중 글자가 아래로 밀릴 때 이 과정을 떠올리게 돼요.', '## 순서
1. **탐색**: DNS 조회 → TCP 핸드셰이크 → TLS 협상 후 HTML을 요청한다. 첫 응답 조각은 보통 14KB 정도다.
2. **파싱**: HTML 토큰으로 DOM을 만든다. `<script>`를 만나면 `async`·`defer`가 없는 한 파싱을 멈추고 내려받아 실행한다. CSS는 HTML 파싱을 막지 않지만 JS 실행은 막는다.
3. **스타일**: CSSOM과 DOM을 합쳐 렌더 트리를 만든다.
4. **레이아웃**: 뷰포트 크기를 기준으로 각 노드의 크기와 위치를 계산한다.
5. **페인트·합성**: 픽셀로 그리고, 레이어로 나뉜 부분을 올바른 순서로 합성한다.

## 왜 이 순서인가
스크립트가 DOM과 스타일을 바꿀 수 있으므로, 브라우저는 스크립트를 실행하기 전에 그 앞의 CSS를 기다리고, 레이아웃은 스타일이 정해진 뒤에야 계산할 수 있다.

## 주의
- 리플로우는 다시 페인트와 합성을 부른다. 이미지·광고처럼 크기를 모르는 자원은 크기를 미리 선언한다.
- 부드러운 스크롤·애니메이션을 위해서는 스타일·리플로우·페인트를 16.67ms 안에 끝내야 한다.
- Vue·React 같은 SPA는 JS가 실행되어야 DOM이 채워지므로, 번들 크기가 곧 첫 화면과 상호작용 가능 시점에 영향을 준다.', '## 설계 의도와 대가
대부분의 브라우저는 파싱, 자바스크립트 컴파일·실행을 메인 스레드 하나에서 처리한다. 그래서 무거운 스크립트가 실행되는 동안에는 화면이 보여도 입력에 반응하지 못한다. MDN은 상호작용 가능(TTI)을 첫 콘텐츠가 그려진 뒤 사용자 입력에 50ms 안에 반응하는 상태로 설명한다.

## 다른 선택지
- **스크립트 로딩**: 실행 순서가 중요하지 않은 스크립트에는 `async`나 `defer`를 붙여 파싱을 막지 않게 한다.
- **레이어 승격**: `opacity`, 3D `transform`, `will-change`, `<video>`, `<canvas>` 등은 요소를 별도 레이어로 올려 GPU로 합성하게 할 수 있어 페인트 비용이 준다. 다만 레이어는 메모리 면에서 비싸므로 남용하지 않는다.
- **프리로드 스캐너**에 맡기기: 중요한 자원이 HTML에 직접 드러나 있으면 파서보다 먼저 요청된다.

## 위험
- 첫 레이아웃이 이미지 도착 전에 끝나면, 크기를 모르는 이미지가 도착할 때마다 리플로우가 생긴다.
- DOM 노드가 많을수록 DOM 트리 생성이 오래 걸린다. 렌더링 성능은 결국 메인 스레드에 얼마나 일을 덜 주느냐로 갈린다.',
 '# 주소창에 https://app.example.com 입력 후 첫 화면까지 (MDN "브라우저는 어떻게 동작하는가")

[탐색]  DNS 조회 → TCP 핸드셰이크(SYN, SYN-ACK, ACK) → TLS 협상 → GET /
[응답]  첫 HTML 조각(약 14KB) 도착
[파싱]  <html> <head> ...
          <link rel="stylesheet" href="/app.css">   → CSS 요청 (파싱은 계속)
          <script src="/legacy.js"></script>         → 파싱 멈춤! 받아서 실행한 뒤 재개
          <script src="/app.js" defer></script>      → 파싱을 막지 않음
        <body>
          <img src="/hero.png">                      → 크기 미지정: 도착하면 리플로우
          <img src="/logo.png" width="120" height="40"> → 공간을 미리 잡음
[스타일] DOM + CSSOM → 렌더 트리 (display:none 제외, visibility:hidden 포함)
[레이아웃] 각 노드의 너비·높이·위치 계산
[페인트] 텍스트·색·테두리·그림자·이미지를 픽셀로
[합성]  opacity·3D transform·will-change 레이어를 순서대로 겹침

# 이후 크기를 모르던 자원이 도착하거나 DOM이 바뀌면
레이아웃(리플로우) → 페인트 → 합성 을 다시 거친다',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/Performance/Guides/How_browsers_work'),

-- data/seed/concepts/cs/dns.md
('DNS 이름 해석', 'cs', 'BEGINNER',
 'DNS는 `mozilla.org` 같은 사람이 읽기 쉬운 도메인 이름을 컴퓨터가 접속에 쓰는 IP 주소로 바꿔 주는 시스템이다. 외우기 어렵고 바뀔 수도 있는 IP 주소 대신 이름으로 웹 서버를 찾게 해 준다.',
 'DNS는 인터넷의 전화번호부예요. 사람이 외우기 쉬운 `mozilla.org` 같은 이름을 보고, 컴퓨터가 접속할 때 쓰는 숫자 주소(IP 주소)를 찾아 줘요.', '브라우저는 먼저 로컬 DNS 캐시에서 도메인 이름에 맞는 IP 주소를 찾고, 없으면 DNS 서버에 물어 받은 주소로 웹 서버와 통신한다. 도메인 이름은 TLD와 라벨을 점으로 이어 오른쪽부터 읽는다.', 'DNS는 도메인 정보를 전 세계 DNS 서버마다 저장하고 소수의 권한 있는 네임 서버를 기준으로 삼는다. 각 서버가 정보를 일정 시간 보관했다가 갱신하므로, 바뀐 정보가 모든 서버에 퍼지기까지 시간이 걸리는 것을 받아들인 구조다.',
 '## 핵심
- 도메인 이름은 점으로 나눈 여러 부분으로 이뤄지고 오른쪽에서 왼쪽으로 읽는다. 맨 오른쪽이 TLD(`.com`·`.org`·`.fr` 등)이고, TLD 바로 앞 라벨을 SLD라고 한다.
- 라벨은 1~63자의 영문자 A~Z, 숫자 0~9, 하이픈(`-`)으로 이뤄지며, 하이픈은 맨 앞이나 맨 끝에 올 수 없다. 라벨은 대소문자를 구분하지 않는다.
- 내가 관리하는 도메인(`mozilla.org`) 아래에는 `developer.mozilla.org`처럼 내용이 다른 서브도메인을 만들 수 있다.
- 브라우저는 먼저 컴퓨터의 로컬 DNS 캐시에서 이름에 맞는 IP 주소를 찾고, 없으면 DNS 서버에 물어본다.

## 주의
- DNS 서버는 도메인 정보를 일정 시간 보관한 뒤 자동으로 무효화하고, 권한 있는 네임 서버에 다시 물어 갱신한다. 그래서 정보를 바꾼 직후에는 서버마다 최신 정보를 받기까지 시간이 걸린다.
- 도메인 이름은 살 수 없고, 1년 이상 쓸 권리를 비용을 내고 얻는다. 권리는 갱신할 수 있고, 갱신은 다른 사람의 신청보다 우선한다.
- 등록 양식에서 이름 철자를 잘못 쓰면 결제한 뒤에는 되돌릴 수 없다.',
 'DNS는 전화번호부와 비슷해요. 친구 이름만 알면 번호부에서 전화번호를 찾아 전화를 걸 수 있듯이, 브라우저도 `mozilla.org`라는 이름으로 IP 주소를 찾은 뒤 그 주소로 웹 서버에 접속해요. 숫자 주소는 사람이 외우기 어렵고 시간이 지나며 바뀔 수도 있어서 이름을 따로 두는 거예요.

브라우저는 먼저 내 컴퓨터에 남아 있는 기록(로컬 DNS 캐시)을 봐요. 거기에 없으면 DNS 서버에 물어서 이름에 맞는 주소를 받아요.

## 용어
- **도메인 이름**: `developer.mozilla.org`처럼 점으로 나눈 이름이에요. 오른쪽에서 왼쪽으로 읽어요.
- **TLD**: 맨 오른쪽 부분(`.org`, `.com` 등)이에요. 이름 뒤에 있는 서비스의 대략적인 목적을 알려 줘요.
- **라벨**: TLD 앞에 오는 각 부분이에요. 대문자와 소문자를 구분하지 않아요.
- **IP 주소**: 인터넷에 연결된 컴퓨터에 닿을 수 있는 숫자 주소예요. `192.0.2.172` 같은 IPv4 주소와 더 긴 IPv6 주소가 있어요.

프로젝트를 배포하며 도메인을 등록하거나, 도메인 정보를 바꿨는데 한동안 예전 정보가 보일 때 DNS를 만나게 돼요.', '## 핵심
- 도메인 이름은 점으로 나눈 부분을 오른쪽에서 왼쪽으로 읽는다. 맨 오른쪽이 TLD, 그 바로 앞 라벨이 SLD이고, 부분이 몇 개여야 한다는 규칙은 없다(`informatics.ed.ac.uk`도 유효하다).
- 라벨은 1~63자이고 영문자·숫자·하이픈만 쓰며, 하이픈은 처음이나 끝에 둘 수 없다.

## 순서
1. 브라우저 주소창에 `mozilla.org`를 입력한다.
2. 브라우저는 컴퓨터의 로컬 DNS 캐시에 이 이름의 IP 주소가 있는지 묻는다. 있으면 그 주소로 바로 웹 서버와 내용을 주고받는다.
3. 없으면 DNS 서버에 묻는다. DNS 서버는 등록된 도메인 이름마다 맞는 IP 주소를 알려 주는 역할을 한다.
4. IP 주소를 알게 되면 브라우저가 웹 서버와 내용을 주고받는다.

## 왜 이 순서인가
로컬 캐시에 답이 있으면 DNS 서버에 묻는 단계 없이 끝난다. DNS 서버도 도메인 정보를 일정 시간 보관했다가, 무효화되면 권한 있는 네임 서버에 다시 물어 최신 정보를 받아 온다.

## 주의
- 등록 기관이 도메인 정보를 만들거나 바꾸면 모든 DNS 데이터베이스가 새로 고쳐져야 하므로, 이 도메인을 아는 서버들이 최신 정보를 받기까지 시간이 걸린다. 새로 등록한 이름은 몇 시간 안에 모든 DNS 서버에 퍼진다.
- 도메인을 쓸 수 있는지는 등록 기관 사이트나 `whois` 명령으로 확인한다. `whois` 결과가 `NOT FOUND`면 등록을 신청할 수 있다.', '도메인 이름은 외우기 어렵고 시간이 지나며 바뀔 수 있는 IP 주소 대신 사람이 읽을 수 있는 주소를 주려고 만든 장치다. DNS 데이터베이스는 전 세계 모든 DNS 서버에 저장되고, 이 서버들은 소수의 권한 있는 네임 서버(최상위 DNS 서버)를 기준으로 삼는다. 각 서버는 정보를 일정 시간 보관한 뒤 자동으로 무효화하고 권한 서버에서 새로 받아 오므로, 변경이 모든 서버에 반영되기까지 시간이 걸린다.

## 고르는 기준
- **서브도메인**: 내가 관리하는 도메인 아래에 `developer.`·`support.`처럼 서브도메인을 만들어 서비스마다 다른 내용을 둘 수 있다.
- **TLD**: `.com`·`.org`·`.net`은 별다른 조건이 없지만, `.gov`는 정부 기관만, `.edu`는 교육·학술 기관만 쓸 수 있고, 국가 TLD는 특정 언어나 국가 내 호스팅을 요구할 수 있다.

## 위험
- 도메인 이름은 소유하는 것이 아니라 기간 단위로 쓸 권리를 얻는 것이다. 쓰지 않는 이름은 결국 다른 사람이 다시 쓸 수 있게 된다.
- 일부 국가에서는 등록 기관이 유효한 주소를 확인하지 못하면 도메인을 닫아야 할 수 있으므로, 등록 때 실제 주소를 정확히 적는다.',
 '# A 레코드: 이름 → IPv4 주소. 두 번째 열이 TTL(초)
dig example.com A +noall +answer
# example.com.        3600  IN  A      203.0.113.10   (출력 예시)

# CNAME: 별칭이 가리키는 정식 이름을 따라간다
dig www.example.com +noall +answer
# www.example.com.    300   IN  CNAME  example.com.
# example.com.        3600  IN  A      203.0.113.10

# 이 존의 권한 네임 서버와 SOA
dig example.com NS +short
dig example.com SOA +noall +answer

# 권한 서버에 재귀 없이 직접 묻기 (캐시 영향 없이 실제 값 확인)
dig @ns1.example.com example.com A +norecurse

# 루트부터 반복 질의 과정을 따라가 보기
dig +trace example.com

# Windows·macOS 공통으로 간단히
nslookup example.com',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Learn_web_development/Howto/Web_mechanics/What_is_a_domain_name'),

-- data/seed/concepts/cs/hash-table.md
('해시 테이블과 equals·hashCode', 'cs', 'JUNIOR',
 '해시 테이블은 키와 값의 짝을 버킷에 나눠 담는 구조로, 자바 `HashMap`은 해시 함수가 원소를 버킷에 고르게 흩으면 `get`·`put`을 상수 시간에 처리한다. `HashMap`은 키의 `hashCode()`로 버킷을, `equals()`로 같은 키인지를 판단한다.',
 '해시 테이블은 이름의 첫 글자로 서랍을 정해 두는 사물함 같아요. 어느 서랍인지 바로 계산되니 하나하나 뒤지지 않고 빨리 찾을 수 있어요.', '`HashMap`은 키의 `hashCode()`로 버킷을 정하고 `equals()`로 같은 키를 찾는다. 키 클래스는 두 메서드를 같은 필드로 재정의해야 하며, 기본 용량 16·load factor 0.75에서 넘치면 재해싱한다.', '`HashMap`은 순서 보장과 동기화를 포기하고 평균 상수 시간 조회를 얻었다. 성능은 해시가 얼마나 고르게 흩어지는가에 달려 있어, 같은 `hashCode()`를 내는 키가 많으면 급격히 느려진다.',
 '## 핵심
- `HashMap`은 해시 함수가 원소를 버킷에 고르게 흩어 준다는 가정 아래 `get`·`put`을 상수 시간에 처리한다.
- 같은 키인지는 `equals()`로 비교한다. `get`은 `key.equals(k)`가 참인 항목의 값을 돌려주며, 그런 항목은 많아야 하나다. 키로 쓰는 클래스는 `equals()`와 `hashCode()`를 같은 필드 기준으로 함께 재정의해 두자.
- 기본 초기 용량은 16, 기본 load factor는 0.75다. 원소 수가 용량 × load factor를 넘으면 버킷 수를 약 두 배로 늘려 다시 해싱한다.
- `null` 키와 `null` 값을 허용하고, 순서를 보장하지 않으며, 시간이 지나며 순서가 바뀌지 않는다는 보장도 없다.

## 주의
- 같은 `hashCode()`를 내는 키를 많이 쓰면 어떤 해시 테이블이든 확실히 느려진다. AI가 만든 키 클래스라면 `hashCode()`가 몇 안 되는 값만 내지 않는지 살펴보자.
- `HashMap`은 동기화되지 않는다. `@Async` 작업이나 여러 요청 스레드가 같은 맵을 고치면 `Collections.synchronizedMap` 등으로 감싸야 한다.
- 순회 중에 맵 구조를 바꾸면 `ConcurrentModificationException`이 날 수 있다. 순회 중 삭제는 반복자 자신의 `remove`로 한다.',
 '학교 사물함을 떠올려 보세요. 사물함이 100개 있는데 이름의 첫 글자로 칸을 정해 두면, "김민지" 물건은 ''ㄱ'' 칸만 열어 보면 돼요. 100칸을 다 열어 볼 필요가 없죠. 해시 테이블도 이렇게 키에서 숫자(해시 값)를 계산해 넣을 칸을 바로 정해요.

같은 칸에 여러 물건이 들어갈 수도 있어요. 그럴 때는 그 칸 안에서 "정말 이 사람 물건이 맞나?"를 하나씩 비교해요. 자바에서는 칸을 정하는 일을 `hashCode()`가, 같은 물건인지 비교하는 일을 `equals()`가 맡아요.

## 용어
- **키와 값**: `HashMap`은 키 하나에 값 하나를 짝지어 저장해요. 같은 키로 다시 `put`하면 예전 값이 새 값으로 바뀌어요.
- **버킷**: 해시 테이블 안의 저장 칸이에요. 버킷의 개수를 용량(capacity)이라고 불러요.
- **equals**: `get`이 찾는 키와 맵에 든 키가 같은지 확인할 때 쓰는 메서드예요.

`HashMap`·`HashSet`을 쓸 때, 직접 만든 클래스를 키로 넣었는데 다시 꺼낼 수 없을 때 이 개념을 만나게 돼요.', '## 순서
`map.put(key, value)`와 `map.get(key)`는 이렇게 흘러간다.
1. `key.hashCode()`를 계산해 버킷을 고른다.
2. 그 버킷에 있는 항목들의 키를 `equals()`로 비교해 같은 키를 찾는다.
3. `put`이면 같은 키의 값을 바꾸거나 새 항목을 추가하고, 원소 수가 용량 × load factor를 넘으면 버킷을 약 두 배로 늘려 재해싱한다.
4. `get`이면 찾은 값을, 없으면 `null`을 돌려준다.

## 왜 이 순서인가
해시 값으로 후보를 한 버킷으로 좁힌 뒤에만 `equals()`를 부르므로 비교 횟수가 적다. 그래서 `equals()`가 같다고 보는 두 키는 반드시 같은 `hashCode()`를 내야 같은 버킷에서 만날 수 있다.

## 주의
- `get`이 `null`을 돌려도 "키가 없음"인지 "값이 `null`"인지 알 수 없다. 구분하려면 `containsKey`를 쓴다.
- 많은 항목을 넣을 것을 안다면 처음부터 충분한 용량으로 만들어 재해싱 횟수를 줄인다.
- 순회 시간은 원소 수뿐 아니라 용량(버킷 수)에도 비례한다. 순회가 잦다면 초기 용량을 너무 크게 잡지 않는다.', '## 설계 의도와 대가
해시가 고르게 퍼지면 `get`·`put`이 상수 시간이지만, 같은 `hashCode()`를 내는 키가 많으면 성능이 확실하게 떨어진다. 키가 `Comparable`이면 충돌한 키들 사이에서 비교 순서를 써 피해를 줄일 수 있다.

## 다른 선택지와 기준
- **load factor**: 0.75는 시간과 공간의 절충이다. 높이면 공간을 아끼지만 조회 비용이 늘고, 낮추면 그 반대다.
- **동시성**: `HashMap`은 동기화되지 않으므로, 여러 스레드가 구조를 바꾼다면 외부에서 동기화하거나 생성 시점에 `Collections.synchronizedMap(new HashMap<>(...))`으로 감싼다.
- **순서**: 순서를 보장하지 않고 시간이 지나며 순서가 바뀔 수도 있다. 그래서 응답 JSON의 키 순서나 테스트 기대값을 이 순서에 기대지 않는 편이 안전하다.

## 위험
- fail-fast 반복자는 동시 수정을 최선 노력으로만 감지한다. `ConcurrentModificationException`이 안 났다고 안전한 것이 아니며, 이 예외는 버그 탐지용으로만 쓴다.
- `hashCode()`를 상수나 소수의 값만 내도록 대충 구현하면 모든 키가 같은 버킷에 몰려 상수 시간이라는 전제가 무너진다.',
 'import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class HashKeyDemo {

    // equals·hashCode 재정의 없음: 내용이 같아도 다른 키
    static final class RawKey {
        final String email;
        RawKey(String email) { this.email = email; }
    }

    // 같은 필드로 equals·hashCode를 함께 재정의
    static final class EmailKey {
        final String email;
        EmailKey(String email) { this.email = email; }

        @Override
        public boolean equals(Object o) {
            return o instanceof EmailKey other && email.equals(other.email);
        }
        @Override
        public int hashCode() {
            return Objects.hash(email);
        }
    }

    record UserKey(String email) {} // record는 equals·hashCode를 자동 생성

    public static void main(String[] args) {
        Map<RawKey, Integer> raw = new HashMap<>();
        raw.put(new RawKey("a@x.com"), 1);
        System.out.println(raw.get(new RawKey("a@x.com")));     // null

        Map<EmailKey, Integer> ok = new HashMap<>();
        ok.put(new EmailKey("a@x.com"), 1);
        System.out.println(ok.get(new EmailKey("a@x.com")));    // 1

        Map<UserKey, Integer> rec = new HashMap<>();
        rec.put(new UserKey("a@x.com"), 1);
        System.out.println(rec.get(new UserKey("a@x.com")));    // 1

        // null 키·값 허용: get만으로는 "없음"과 "값이 null"을 구분 못 한다
        Map<String, String> m = new HashMap<>();
        m.put(null, null);
        System.out.println(m.get(null) + " / " + m.containsKey(null)); // null / true

        // 순회 중 구조 변경 → fail-fast 반복자가 예외
        Map<String, Integer> views = new HashMap<>(Map.of("a", 1, "b", 2));
        try {
            for (String k : views.keySet()) {
                views.remove(k);
            }
        } catch (ConcurrentModificationException e) {
            System.out.println("ConcurrentModificationException");
        }
        views.keySet().removeIf(k -> k.startsWith("b")); // 안전한 삭제
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/HashMap.html'),

-- data/seed/concepts/cs/http-caching.md
('HTTP 캐싱 (Cache-Control·ETag)', 'cs', 'JUNIOR',
 'HTTP 캐싱은 한 번 받은 응답을 저장해 두고 다시 요청할 때 재사용하는 방식이다. 서버는 `Cache-Control`로 얼마나 저장할지 정하고, `ETag`로 바뀌었는지 확인하게 해 전송량과 응답 시간을 줄인다.',
 'HTTP 캐싱은 한 번 받은 파일을 브라우저가 서랍에 넣어 두고, 다음에 필요할 때 다시 받지 않고 꺼내 쓰는 거예요. 서버가 "얼마 동안 써도 돼요"라고 알려 줘요.', '서버는 `Cache-Control`(`max-age`·`no-cache`·`no-store`·`private`)로 저장 정책을 정하고, `ETag`·`Last-Modified`를 주어 클라이언트가 `If-None-Match`·`If-Modified-Since`로 재검증하면 `304`로 답한다.', 'HTTP 캐싱은 응답의 신선도를 조금 포기하고 지연과 전송량을 줄이는 거래다. 정적 파일은 URL을 바꿔(revving) 오래 캐시하고, 자주 바뀌는 응답은 재검증으로 일관성을 지키는 식으로 자원마다 다르게 고른다.',
 '## 핵심
- 캐시는 한 사용자 전용인 **사설(private) 캐시**(브라우저)와 여러 사용자가 함께 쓰는 **공유(shared) 캐시**(프록시 등)로 나뉜다.
- `Cache-Control: max-age=<초>`는 응답이 유효(fresh)한 시간이다. `Expires`보다 우선한다. 유효 기간이 지나면 실효(stale) 상태가 된다.
- `no-cache`는 "저장하되 쓰기 전에 매번 서버에 재검증"이고, `no-store`는 "아무것도 저장하지 않음"이다. 이름이 비슷해도 뜻이 다르다.
- 재검증은 `ETag` 값을 `If-None-Match`로, `Last-Modified` 값을 `If-Modified-Since`로 보내 묻는다. 바뀌지 않았으면 서버는 본문 없이 `304 Not Modified`를 준다.
- 해시가 붙은 정적 파일(`index-3f9a1c.js`)은 내용이 바뀌면 이름도 바뀌므로 긴 `max-age`를 줘도 된다.

## 주의
- 로그인한 사용자별 API 응답에 `public`이나 긴 `max-age`를 주면 다른 사람에게 보이거나 바뀐 데이터가 늦게 반영될 수 있다. 사용자별 응답은 `private`, 민감한 응답은 `no-store`를 쓴다.
- 캐시 헤더를 아예 안 주면 브라우저가 `Last-Modified`를 보고 유효 기간을 추정(휴리스틱 캐싱)한다. 의도한 동작이 있다면 헤더를 명시한다.',
 '자주 가는 편의점을 떠올려 보세요. 매번 창고에서 물건을 가져오면 오래 걸리니까, 잘 팔리는 물건은 진열대에 미리 꺼내 둬요. 대신 유통기한이 지나면 새 물건인지 확인해야 하죠. HTTP 캐싱도 같아요. 브라우저가 받은 이미지·CSS·JS 파일을 저장해 두고, 유효 기간 동안은 서버에 묻지 않고 바로 써요.

유효 기간이 지나면 브라우저는 서버에 "이거 아직 같은 거죠?" 하고 물어봐요. 바뀌지 않았으면 서버는 파일을 다시 보내지 않고 "그대로 써도 돼요"라고만 답해서 시간을 아껴요.

## 용어
- **캐시**: 다시 쓰려고 저장해 둔 응답의 복사본이에요.
- **Cache-Control**: 서버가 응답에 붙이는 헤더로, 얼마나 오래 어떻게 저장할지 알려 줘요.
- **ETag**: 응답 내용마다 붙는 꼬리표 값이에요. 내용이 바뀌면 값도 바뀌어요.
- **304 Not Modified**: "바뀐 게 없으니 가진 걸 쓰세요"라는 응답이에요.

새로 배포했는데 화면이 그대로일 때, 개발자 도구 네트워크 탭에서 `304`나 `(disk cache)`를 볼 때 캐싱을 만나게 돼요.', '## 순서
1. 첫 요청에 서버가 `200`과 함께 `Cache-Control: max-age=60`, `ETag: "v42"`를 준다. 브라우저가 응답을 저장한다.
2. 60초 안의 같은 요청은 서버에 가지 않고 캐시에서 바로 쓴다.
3. 60초가 지나 실효되면 응답을 지우지 않고, `If-None-Match: "v42"`를 붙여 서버에 재검증을 요청한다.
4. 서버의 현재 ETag가 같으면 본문 없는 `304`를 주고, 브라우저는 저장본을 다시 유효하게 쓴다. 다르면 새 `200` 응답을 받는다.

## 왜 이 순서인가
유효 기간 동안은 요청 자체를 없애 가장 빠르고, 기간이 지난 뒤에도 본문 전송을 건너뛸 수 있게 두 단계로 나눈다. `ETag`는 강한 검증자이고, `Last-Modified`는 1초 단위라 약한 검증자다.

## 주의
- `max-age`와 `Expires`가 함께 있으면 `max-age`가 이긴다.
- `Vary`에 적힌 요청 헤더(예: `Accept-Encoding`)가 다르면 저장된 응답을 쓰지 않는다. 너무 많은 헤더를 `Vary`에 넣으면 캐시 효율이 떨어진다.
- `must-revalidate`는 실효된 응답을 검증 없이 쓰지 못하게 한다.
- 정적 파일 이름에 버전·해시를 붙이면 그 파일을 가리키는 링크도 함께 바꿔야 한다. 보통 빌드 도구가 처리한다.', '캐싱 정책의 핵심 결정은 "데이터가 바뀌었을 때 클라이언트가 얼마나 늦게 알아도 되는가"다. 재검증만 쓰면 항상 최신이지만 요청 왕복은 남고, 긴 `max-age`는 왕복을 없애지만 갱신을 늦춘다.

## 고르는 기준
- **바뀌면 URL이 바뀌는 자원**(해시가 붙은 JS·CSS·이미지): 파일 이름에 버전이나 해시를 넣는 revving을 쓰면 URL마다 내용이 고정되므로 아주 긴 만료를 줄 수 있다. 식별자는 충돌만 없으면 해시든 날짜든 된다.
- **같은 URL에서 내용이 바뀌는 자원**: `no-cache` + `ETag`로 저장은 하되 매번 재검증한다.
- **민감한 응답**: `no-store`로 어디에도 남기지 않는다.

## 위험
- 공유 캐시는 여러 사용자가 재사용한다. 사용자별 응답이 공유 캐시에 들어가지 않게 `private`를 명시한다. `public`은 원래 캐시하지 않을 응답(HTTP 인증이 붙은 응답 등)까지 캐시 가능하게 만든다.
- `Vary`를 `User-Agent`처럼 값이 다양한 헤더에 걸면 캐시가 사실상 쪼개진다. 값을 정규화하는 편이 낫다.
- 캐시 공간은 유한해서 저장본은 주기적으로 축출된다. 캐시를 저장소처럼 믿고 설계하지 않는다.',
 '### 1) 해시가 붙은 정적 파일: 이름이 바뀌므로 아주 오래 캐시 (revving)
GET /assets/index-3f9a1c.js HTTP/1.1
Host: app.example.com

HTTP/1.1 200 OK
Content-Type: text/javascript
Cache-Control: public, max-age=31536000

### 2) 같은 URL로 내용이 바뀌는 HTML: 저장하되 매번 재검증
GET /index.html HTTP/1.1
Host: app.example.com

HTTP/1.1 200 OK
Content-Type: text/html; charset=UTF-8
Cache-Control: no-cache
ETag: "html-20261130"

### 3) 사용자별 API 응답: 브라우저(사설 캐시)에만, 짧게
GET /api/me/concepts HTTP/1.1
Host: api.example.com

HTTP/1.1 200 OK
Content-Type: application/json
Cache-Control: private, max-age=60
ETag: "v42"

### 4) 실효 후 재검증: 바뀌지 않았으면 본문 없이 304
GET /api/me/concepts HTTP/1.1
Host: api.example.com
If-None-Match: "v42"

HTTP/1.1 304 Not Modified
ETag: "v42"

### 5) 민감한 응답(토큰 발급 등): 저장 금지
HTTP/1.1 200 OK
Content-Type: application/json
Cache-Control: no-store',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/HTTP/Guides/Caching'),

-- data/seed/concepts/cs/race-condition.md
('경쟁 상태와 동기화', 'cs', 'SENIOR',
 '경쟁 상태는 여러 스레드가 같은 데이터를 동시에 읽고 쓸 때 실행 순서에 따라 결과가 달라지는 버그다. 자바는 `synchronized`·`volatile` 같은 동기화로 스레드 사이의 순서와 가시성을 보장한다.',
 '경쟁 상태는 두 사람이 같은 칠판의 숫자를 동시에 보고 각자 1을 더해 적는 바람에, 2가 늘어야 할 숫자가 1만 느는 것과 같아요. 한 번에 한 명만 쓰게 하는 규칙이 동기화예요.', '`count++`는 읽기·더하기·쓰기로 나뉘어 스레드가 끼어들 수 있다. `synchronized` 블록, `volatile` 필드, `AtomicLong.incrementAndGet()`으로 순서·가시성·원자성을 보장한다.', '자바 메모리 모델은 올바르게 동기화된 프로그램에만 순차적 일관성을 약속하고, 나머지는 컴파일러·CPU의 재배치를 허용해 성능을 얻는다. 그 대가로 동기화 경계는 개발자가 직접 설계해야 한다.',
 '## 핵심
- 같은 변수에 대한 두 접근 중 하나라도 쓰기면 "충돌하는 접근"이고, 이 둘이 happens-before로 순서가 정해지지 않으면 데이터 경쟁(data race)이다 (JLS 17장).
- `synchronized`는 객체의 모니터를 잠가 한 번에 한 스레드만 들어오게 한다. 한 모니터의 unlock은 그 뒤의 lock보다 먼저 일어난(happens-before) 것으로 보장되어, 앞 스레드가 쓴 값이 다음 스레드에 보인다.
- `volatile` 필드에 쓴 값은 그 뒤 그 필드를 읽는 모든 스레드에 보인다. 다만 `count++`처럼 읽고-더하고-쓰는 묶음을 원자적으로 만들지는 않는다.
- `@Async` 메서드, 가상 스레드, 여러 요청을 처리하는 웹 서버 스레드는 모두 스레드다. 싱글톤 빈의 필드나 공유 컬렉션을 고치면 경쟁 상태가 생길 수 있다.

## 주의
- 조회수를 "읽어서 +1 해서 저장"하면 동시 요청에서 증가분이 사라진다. DB에서는 `UPDATE ... SET view_count = view_count + 1`처럼 한 문장으로, 자바 메모리에서는 `AtomicLong`이나 `synchronized`로 처리한다.
- `if (!map.containsKey(k)) map.put(k, v)`처럼 확인한 뒤 행동하는 코드는 두 동작 사이에 다른 스레드가 끼어들 수 있다.
- 플래그를 `volatile` 없이 두고 `while (!done) Thread.sleep(...)`으로 기다리면 끝나지 않을 수 있다. `sleep`에는 동기화 효과가 없다.',
 '교실 칠판에 "오늘 출석: 10"이라고 적혀 있어요. 학생 두 명이 동시에 들어와 각자 칠판을 보고 "10이네, 11로 고쳐야지" 하고 둘 다 11을 적어요. 두 명이 왔는데 숫자는 하나만 늘었어요. 이게 경쟁 상태예요. 누가 먼저 하느냐에 따라 결과가 달라지는 상황이죠.

해결 방법은 칠판 앞에 한 번에 한 명만 서게 하는 거예요. 먼저 온 사람이 숫자를 고치고 비켜 줘야 다음 사람이 봐요. 자바의 `synchronized`가 이런 차례 지키기 역할을 해요.

## 용어
- **스레드**: 프로그램 안에서 동시에 일하는 작업자 한 명이에요. 서버는 보통 여러 요청을 여러 스레드로 나눠 처리해요.
- **공유 데이터**: 여러 스레드가 함께 보는 변수나 객체예요.
- **동기화**: 스레드가 차례를 지키거나 서로의 변경을 보게 만드는 장치예요.
- **원자적**: 중간에 끼어들 수 없이 한 번에 끝나는 동작이에요.

조회수·좋아요 수가 동시 요청에서 가끔 덜 올라갈 때, 테스트는 통과하는데 운영에서만 숫자가 어긋날 때 만나게 돼요.', '## 순서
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
- 자바는 교착 상태를 막지도, 감지하지도 않는다. 여러 락을 잡는다면 순서를 정해 둔다.', '## 설계 의도와 대가
JLS 17장은 올바르게 동기화된 프로그램, 즉 순차적 일관 실행에 데이터 경쟁이 없는 프로그램은 모든 실행이 순차적으로 일관되게 보인다고 약속한다. 반대로 경쟁이 있는 코드는 재배치된 결과를 볼 수 있다. 성능을 위해 컴파일러와 하드웨어의 최적화를 허용하고, 그 경계를 happens-before 규칙으로 개발자에게 넘긴 설계다.

## 다른 선택지와 기준
- **모니터(`synchronized`)**: 여러 동작을 한 묶음으로 원자적으로 만들 때.
- **`volatile`**: 한 변수의 쓰기를 다른 스레드가 바로 보게 할 때(종료 플래그 등). 묶음 동작의 원자성은 없다.
- **`final` 필드**: 생성이 끝난 뒤에만 참조가 공개되면 다른 스레드도 올바르게 초기화된 `final` 값을 본다. 불변 객체로 공유 자체를 안전하게 만드는 길이다.
- **스레드 시작·`join`**: `start()` 호출은 시작된 스레드의 동작보다, 스레드의 모든 동작은 `join()`의 반환보다 먼저 일어난다.

## 위험
JLS는 데이터 경쟁이 없더라도, 원자적으로 보여야 하는 여러 동작의 묶음이 원자적이지 않으면 오류가 생길 수 있다고 적는다. 필드마다 `volatile`을 붙여도 "확인 후 행동"은 여전히 깨진다. 동기화 단위는 변수가 아니라 불변식(함께 맞아야 하는 값들)으로 정한다.',
 'import java.util.concurrent.ExecutorService;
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
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html'),

-- data/seed/concepts/cs/tcp-udp.md
('TCP와 UDP', 'cs', 'BEGINNER',
 'TCP는 연결을 맺은 뒤 바이트를 순서대로, 빠짐없이 전달하는 전송 프로토콜이다. UDP는 연결 없이 데이터그램을 하나씩 보내는 가벼운 프로토콜로, 전달·순서 보장은 애플리케이션이 맡는다.',
 'TCP는 받는 사람이 하나하나 받았다고 확인해 주는 등기 우편처럼 순서대로 빠짐없이 전달해요. UDP는 확인 없이 바로 부치는 엽서처럼 가볍지만, 잃어버려도 알아서 다시 보내 주지 않아요.', 'TCP는 SYN·SYN-ACK·ACK로 연결을 맺고 sequence number·누적 ACK·재전송으로 바이트 스트림의 순서와 전달을 보장한다. UDP는 연결 없이 데이터그램을 따로따로 보낸다.', 'TCP는 연결마다 상태(TCB)를 유지하고 재전송·혼잡 제어를 반드시 수행하는 대가로 신뢰성 있는 순서 보장 스트림을 준다. 그 대신 연결 수립 왕복이 들고 메시지 경계는 애플리케이션이 직접 만들어야 한다.',
 '## 핵심
- TCP(RFC 9293)는 연결 지향이며 애플리케이션에 신뢰성 있고 순서가 지켜지는 바이트 스트림을 제공한다.
- 연결은 3-way handshake(SYN → SYN-ACK → ACK)로 맺고, FIN으로 "더 보낼 데이터가 없다"를 알려 닫는다.
- 보내는 바이트마다 순서 번호(sequence number)가 붙고, 받는 쪽은 누적 ACK로 어디까지 받았는지 알린다. 잃어버린 세그먼트는 재전송한다.
- 포트 번호로 한 호스트 안의 여러 애플리케이션과 흐름을 구분한다. 백엔드 서버가 `8080` 포트에서 기다리는 것이 그 예다.
- UDP는 연결 수립·재전송·순서 보장 없이 데이터그램 단위로 보낸다. QUIC처럼 UDP 위에 필요한 기능을 직접 얹는 프로토콜도 있다.

## 주의
- TCP는 메시지 경계를 지키지 않는다. 한 번 쓴(write) 데이터가 한 번에 읽히(read)리라 가정하지 말고, 길이 접두어나 구분자로 메시지를 나눈다.
- 연결을 먼저 닫은 쪽은 TIME-WAIT 상태로 2×MSL 동안 남는다. 짧은 연결을 계속 새로 열기보다 커넥션 풀·keep-alive로 재사용하는 편이 낫다.',
 '컴퓨터끼리 데이터를 주고받을 때는 데이터를 작은 조각으로 나눠 보내요. TCP는 등기 우편과 비슷해요. 보내기 전에 "보낼게요", "네, 받을게요", "그럼 시작할게요" 하고 세 번 인사를 나눈 뒤, 조각마다 번호를 붙여 보내고 받는 쪽은 "여기까지 받았어요"라고 답해요. 답이 없으면 그 조각을 다시 보내요.

UDP는 엽서처럼 인사 없이 바로 보내요. 준비 과정이 없어 가볍지만, 중간에 하나가 사라지거나 순서가 바뀌어도 UDP가 챙겨 주지 않아요.

## 용어
- **세그먼트**: TCP가 데이터를 나눠 보내는 한 조각이에요.
- **핸드셰이크**: 연결을 시작하기 전에 주고받는 인사(SYN, SYN-ACK, ACK)예요.
- **ACK**: "여기까지 받았어요"라는 확인 신호예요.
- **포트**: 한 컴퓨터 안에서 어느 프로그램에게 가는 데이터인지 가리키는 번호예요.

브라우저가 우리 백엔드 서버에 접속할 때, 서버가 꺼져 있어 `Connection refused`가 뜰 때 바로 이 TCP 연결을 보고 있는 거예요.', '## 순서
1. **연결 수립**: 클라이언트가 SYN을 보내고, 서버가 SYN과 ACK를 한 세그먼트에 담아 답하고, 클라이언트가 ACK를 보내면 연결이 열린다.
2. **데이터 전송**: 모든 바이트에 순서 번호가 있고, ACK 번호 X는 "X 바로 앞 바이트까지 다 받았다"는 뜻이다. 받는 쪽은 Window 필드로 지금 더 받을 수 있는 바이트 수를 알려 보내는 속도를 맞춘다.
3. **종료**: 각 방향이 FIN으로 "더 보낼 데이터 없음"을 알리고 상대가 ACK한다.

## 왜 이 순서인가
양쪽이 각자 시작 순서 번호를 정해 상대에게 알리고 확인받아야 이후 바이트를 빠짐없이 셀 수 있다. 그래서 SYN과 ACK가 양방향으로 필요하고, 서버 쪽 SYN과 ACK를 합쳐 세 번이 된다.

## 주의
- 세그먼트 경계와 애플리케이션의 읽기·쓰기 버퍼 경계는 아무 관계가 없다. 소켓을 직접 다루면 메시지 길이를 먼저 보내는 식으로 나눈다.
- 헤더 체크섬은 TCP에서 생략할 수 없다. 손상된 세그먼트는 버려지고 재전송으로 메워진다.
- keep-alive 탐침에 응답이 한 번 없다고 연결이 죽었다고 판단하면 안 된다. 데이터 없는 ACK는 TCP가 신뢰성 있게 전달하지 않기 때문이다.', 'TCP는 신뢰성·순서·흐름 제어를 전송 계층에서 해결해 애플리케이션을 단순하게 만들었다. 그 대가로 연결마다 TCB라는 상태를 유지하고, slow start·congestion avoidance·RTO 지수 백오프 같은 기본 혼잡 제어를 반드시 구현해야 한다.

설계상 생기는 위험은 세 가지를 기억해 둔다.
- **프레이밍**: TCP는 보낸 세그먼트 경계와 사용자 버퍼 경계 사이에 아무 대응을 보장하지 않는다. 메시지 단위 프로토콜은 반드시 길이나 구분자를 직접 정의한다.
- **TIME-WAIT**: 능동적으로 닫은 쪽은 2×MSL 동안 TIME-WAIT에 머문다. 연결을 자주 열고 닫는 쪽(보통 클라이언트)에 소켓이 쌓인다.
- **작은 쓰기**: Nagle 알고리즘은 데이터가 조금씩 늘 때 작은 세그먼트를 보내지 않도록 억제한다. 작은 요청·응답을 주고받는 프로토콜은 이 동작이 지연에 주는 영향을 측정해 본다.

다른 선택지로는 UDP 위에서 필요한 기능만 직접 구현하는 방식이 있다. RFC 9293이 참고 문헌으로 드는 QUIC(RFC 9000)이 UDP 기반의 다중화·보안 전송 프로토콜로 그 예다. 고르는 기준은 "모든 바이트가 순서대로 와야 하는가"이며, 그렇다면 TCP를 직접 쓰는 편이 단순하다.',
 '# TCP: 연결 수립 → 데이터 → 종료 (RFC 9293)
클라이언트                                  서버 :8080
  | --- SYN (seq=100) ---------------------> |  ① 연결 요청
  | <-- SYN, ACK (seq=300, ack=101) -------- |  ② 수락 + 확인
  | --- ACK (seq=101, ack=301) ------------> |  ③ ESTABLISHED
  | --- "GET /api/posts ..." (seq=101) ----> |  요청 바이트
  | <-- ACK + 응답 바이트 (seq=301) --------- |  받은 만큼 누적 ACK
  | --- FIN -------------------------------> |  더 보낼 데이터 없음
  | <-- ACK -------------------------------- |
  | <-- FIN -------------------------------- |
  | --- ACK -------------------------------> |
  (먼저 닫은 클라이언트는 TIME-WAIT 2×MSL 대기)

# TCP는 메시지 경계를 지키지 않는다
보낸 쪽: write("HELLO") write("WORLD")
받는 쪽: read() → "HELLOWO"  read() → "RLD"   (나뉘는 위치는 매번 다를 수 있다)

# UDP: 연결 없이 데이터그램 하나씩
클라이언트                                  서버
  | --- 데이터그램 1 ----------------------> |
  | --- 데이터그램 2 ----X (손실)             |
  | <-- 데이터그램 (응답) ------------------ |  잃어버린 2는 앱이 알아서 다시 보낸다',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc9293'),

-- data/seed/concepts/cs/tls-https.md
('HTTPS와 TLS 핸드셰이크', 'cs', 'SENIOR',
 'HTTPS는 HTTP를 TLS 위에서 보내는 방식이다. TLS 1.3(RFC 8446)은 핸드셰이크로 서버를 인증하고 키를 합의한 뒤, 그 키로 레코드를 암호화해 도청·변조를 막는다.',
 'HTTPS는 편지를 자물쇠 달린 상자에 넣어 보내는 것과 같아요. 처음에 서로 확인하고 열쇠를 정하는 인사(핸드셰이크)를 한 뒤, 그 열쇠로 잠근 내용만 주고받아요.', 'TLS 1.3 핸드셰이크는 `ClientHello`(`key_share`) → `ServerHello` → `EncryptedExtensions` → `Certificate` → `CertificateVerify` → `Finished` 순으로 서버를 인증하고 트래픽 키를 만든다.', 'TLS 1.3은 정적 RSA·압축·재협상을 없애고 AEAD만 남겨 선택지를 줄이는 대신 안전한 기본값을 얻었다. 0-RTT는 왕복을 줄이는 대가로 재전송 방어와 전방 비밀성을 포기한다.',
 '## 핵심
- TLS는 두 끝점 사이에 **인증**(서버는 항상, 클라이언트는 선택), **기밀성**(끝점만 데이터를 볼 수 있음), **무결성**(변조하면 들킴)을 제공한다.
- 핸드셰이크는 키 교환 → 서버 매개변수 → 인증의 세 단계다. 클라이언트가 `ClientHello`에 `key_share`를 담아 보내고, 서버가 `ServerHello`로 답한 뒤 `EncryptedExtensions`, `Certificate`, `CertificateVerify`, `Finished`를 보낸다.
- TLS 1.3에서는 `ServerHello` 이후의 핸드셰이크 메시지가 모두 암호화된다.
- 키 교환 방식은 (EC)DHE, PSK 단독, PSK + (EC)DHE 세 가지다. 공개키 기반 교환은 전방 비밀성을 준다.
- TLS는 응용 프로토콜과 독립적이라 HTTP 같은 상위 프로토콜이 그대로 얹힌다.

## 주의
- `Secure` 쿠키, OAuth2 리다이렉트처럼 HTTPS를 전제로 한 기능은 HTTP로 띄운 개발 환경과 동작이 다를 수 있다.
- 0-RTT 조기 데이터는 연결 사이의 재전송(replay)을 막아 주지 않는다. 상태를 바꾸는 요청에 쓰지 않는다.
- 인증서 검증을 끄는 코드(모든 인증서 신뢰)는 TLS의 인증을 통째로 없앤다. AI가 "SSL 오류 해결"로 제안하는 경우가 있으니 받아들이지 않는다.',
 '친구에게 비밀 편지를 보낸다고 해 볼게요. 우체국 직원이 열어 볼 수 있으니 자물쇠 달린 상자에 넣고 싶어요. 그런데 열쇠를 어떻게 나눠 갖죠? HTTPS는 처음에 서로 몇 번 메시지를 주고받으며, 상대가 진짜 그 사이트인지 확인하고 둘만 아는 열쇠를 만들어요. 그 뒤로는 그 열쇠로 잠근 내용만 오가요.

그래서 중간에서 누군가 데이터를 엿봐도 내용을 읽을 수 없고, 몰래 바꾸면 받는 쪽이 알아채요.

## 용어
- **HTTPS**: HTTP 통신을 TLS로 보호한 것이에요. 주소가 `https://`로 시작해요.
- **TLS**: 통신을 암호화하고 상대를 확인하는 약속(프로토콜)이에요.
- **핸드셰이크**: 본격적인 대화 전에 인증하고 열쇠를 정하는 인사 과정이에요.
- **인증서**: "이 서버가 진짜 이 사이트예요"를 증명하는 전자 신분증이에요.

로그인 폼을 만들 때, 배포한 사이트에 자물쇠 표시가 없거나 "안전하지 않음" 경고가 뜰 때 만나게 돼요.', '## 순서
1. **키 교환**: 클라이언트가 `ClientHello`에 지원 버전(`supported_versions`), 암호 스위트, `key_share`를 담아 보낸다. 서버가 고른 매개변수와 자신의 `key_share`를 `ServerHello`로 돌려준다. 이 시점부터 양쪽이 핸드셰이크 트래픽 키를 계산할 수 있다.
2. **서버 매개변수**: 서버가 `EncryptedExtensions`(암호화됨)로 나머지 확장을 알린다. 클라이언트 인증이 필요하면 `CertificateRequest`도 보낸다.
3. **인증**: 서버가 `Certificate`, 개인키로 서명한 `CertificateVerify`, 핸드셰이크 전체에 대한 MAC인 `Finished`를 보낸다. 클라이언트도 `Finished`로 마무리한다.
4. 이후 애플리케이션 데이터(HTTP 요청·응답)는 레코드 프로토콜이 핸드셰이크로 만든 키로 보호한다.

## 왜 이 순서인가
키를 먼저 합의해야 그 뒤 메시지(인증서 포함)를 암호화할 수 있고, `Finished`는 앞의 모든 메시지를 묶어 확인하므로 맨 끝에 와야 중간에 바뀐 메시지를 잡아낸다.

## 주의
- 클라이언트의 `key_share`가 서버가 받아들일 그룹과 맞지 않으면 서버는 `HelloRetryRequest`로 다시 보내라고 한다. 왕복이 한 번 늘어난다.
- 프로토콜 오류는 경고(alert)와 함께 연결을 끊는다. 순서가 어긋난 메시지는 `unexpected_message` 경고가 된다.', '## 설계 의도와 대가
TLS 1.3은 정적 RSA·정적 Diffie-Hellman 암호 스위트, 압축, 재협상을 없애고 대칭 알고리즘을 AEAD로 한정했다. 협상할 선택지를 줄여 잘못된 설정의 여지를 없애는 쪽을 택한 것이다. `ServerHello` 뒤 메시지를 모두 암호화해 인증서 같은 정보도 노출을 줄였다.

## 다른 선택지와 기준
- **(EC)DHE**: 공개키 기반 교환으로 전방 비밀성을 준다. 기본값으로 둔다.
- **PSK 재개**: 이전 핸드셰이크에서 만든 키로 다음 연결을 빠르게 연다. PSK 단독 모드는 애플리케이션 데이터의 전방 비밀성을 잃으므로, 필요하면 PSK + (EC)DHE를 쓴다.
- **0-RTT**: 클라이언트가 첫 비행(first flight)에 데이터를 보낼 수 있어 지연이 준다. 대신 연결 간 재전송을 막는 보장이 없고 전방 비밀성도 없다. 멱등한 읽기 요청처럼 다시 실행돼도 괜찮은 것만 허용한다.

## 위험
- 서버 인증은 인증서와 `CertificateVerify` 서명에 기댄다. 검증을 끄면 기밀성이 있어도 상대가 누구인지 모르는 연결이 된다.
- 클라이언트 인증은 선택이므로, 사용자 식별은 여전히 애플리케이션(세션·JWT)이 맡는다.',
 '# TLS 1.3 전체 핸드셰이크 (RFC 8446 2절 흐름을 단순화)
#   {} = 핸드셰이크 트래픽 키로 보호   [] = 애플리케이션 트래픽 키로 보호

클라이언트                                         서버
ClientHello
  + key_share
  + supported_versions
  + server_name (SNI)        -------->
                                                  ServerHello
                                                    + key_share
                                                  {EncryptedExtensions}
                                                  {CertificateRequest*}
                                                  {Certificate}
                                                  {CertificateVerify}
                             <--------            {Finished}
{Certificate*}
{CertificateVerify*}
{Finished}                   -------->
[GET /api/me HTTP/1.1]       <------->            [HTTP/1.1 200 OK]

# * 는 서버가 클라이언트 인증을 요구할 때만
# key_share가 맞지 않으면: ClientHello → HelloRetryRequest → ClientHello(다시) → ...
# 0-RTT: 이전 연결의 PSK로 ClientHello와 함께 (early data)를 보낸다 → 재전송 방어 없음',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc8446'),

-- data/seed/concepts/cs/utf8-unicode.md
('문자 인코딩 (유니코드·UTF-8)', 'cs', 'BEGINNER',
 '유니코드는 세상의 글자마다 번호(코드 포인트)를 붙인 표이고, UTF-8은 그 번호를 1~4바이트로 바꿔 저장·전송하는 인코딩이다. 쓰는 쪽과 읽는 쪽의 인코딩이 다르면 글자가 깨진다.',
 '컴퓨터는 글자를 숫자로만 저장해요. 유니코드는 모든 글자에 번호를 붙인 큰 표이고, UTF-8은 그 번호를 바이트로 바꾸는 약속이에요. 영어는 1바이트, 한글은 3바이트를 써요.', 'UTF-8은 코드 포인트를 1~4바이트로 인코딩하며 ASCII와 호환된다. 자바에서는 `String.getBytes(StandardCharsets.UTF_8)`와 `new String(bytes, StandardCharsets.UTF_8)`로 charset을 명시해 변환한다.', 'UTF-8은 글자마다 길이가 달라지는 대가로 ASCII 호환과 바이트 순서 문제가 없는 형식을 얻었다. 그래서 n번째 글자를 바로 찾을 수 없고, 디코더는 잘못된 바이트열을 반드시 걸러야 한다.',
 '## 핵심
- UTF-8(RFC 3629)은 U+0000부터 U+10FFFF까지의 문자를 1~4옥텟으로 표현한다.
- US-ASCII 문자는 원래 값 그대로 1바이트이므로, ASCII만 담긴 문자열은 그대로 올바른 UTF-8이다.
- 첫 바이트의 비트 모양이 길이를 알려 준다: `0xxxxxxx`(1바이트), `110xxxxx`(2), `1110xxxx`(3), `11110xxx`(4). 이어지는 바이트는 모두 `10xxxxxx`다.
- 한글 음절은 3바이트다. RFC 3629의 예시에서 "한국어" 세 글자는 `ED 95 9C EA B5 AD EC 96 B4` 9바이트다.
- 자바에서는 `getBytes(StandardCharsets.UTF_8)`·`new String(bytes, StandardCharsets.UTF_8)`처럼 charset을 항상 명시한다.

## 주의
- MySQL의 `utf8`(utf8mb3)은 3바이트까지만 담아 이모지 같은 4바이트 문자를 저장하지 못한다. 테이블·연결 모두 `utf8mb4`로 맞춘다.
- 인코딩할 때와 다른 charset으로 디코딩하면 글자가 깨진다. 파일·DB·HTTP 응답(`Content-Type: ...; charset=UTF-8`)의 인코딩을 한 가지로 통일한다.
- 바이트 수와 글자 수는 다르다. DB 컬럼 길이나 입력 제한을 정할 때 어느 단위인지 확인한다.',
 '컴퓨터는 글자를 그대로 저장하지 못하고 숫자로 바꿔 저장해요. 비밀 암호표를 떠올려 보세요. 보내는 사람과 받는 사람이 같은 암호표를 써야 글을 제대로 읽을 수 있어요. 서로 다른 표를 쓰면 `ì•ˆë…•` 같은 알 수 없는 글자가 나오는데, 이걸 "글자가 깨졌다"고 해요.

유니코드는 세상의 거의 모든 글자에 번호를 붙인 표예요. UTF-8은 그 번호를 실제 바이트로 바꾸는 방법이에요. 영어 알파벳은 1바이트, 한글은 3바이트, 이모지는 4바이트처럼 글자마다 쓰는 바이트 수가 달라요.

## 용어
- **인코딩**: 글자를 바이트로 바꾸는 일이에요. 반대로 바이트를 글자로 되돌리는 건 디코딩이에요.
- **코드 포인트**: 유니코드 표에서 글자의 번호예요. `U+AC00`처럼 써요.
- **바이트**: 0~255 사이의 숫자 하나예요. 파일과 네트워크는 모두 바이트로 이뤄져요.
- **charset**: 어떤 인코딩을 쓰는지 가리키는 이름이에요. `UTF-8`이 대표적이에요.

한글이 `???`나 이상한 기호로 보일 때, 이모지를 DB에 저장하다 오류가 날 때 인코딩 문제를 만나게 돼요.', '## 순서
1. 자바 `String`의 글자를 `getBytes(StandardCharsets.UTF_8)`로 UTF-8 바이트로 바꾼다.
2. 바이트가 파일·소켓·DB 연결을 지나간다.
3. 받는 쪽이 같은 charset으로 `new String(bytes, StandardCharsets.UTF_8)`처럼 디코딩한다.

## 왜 이 순서인가
바이트에는 "어떤 인코딩으로 만들었는지"가 들어 있지 않다. 그래서 인코딩 정보는 `Content-Type`의 `charset`, DB 컬럼의 문자 집합처럼 바깥에서 함께 전달해야 한다.

## 핵심
- 첫 바이트가 `0`으로 시작하면 1바이트, `110`이면 2바이트, `1110`이면 3바이트, `11110`이면 4바이트 문자다.
- `C0`, `C1`, `F5`~`FF` 값은 UTF-8에 절대 나오지 않는다.
- U+D800~U+DFFF는 UTF-16의 서로게이트 쌍에 예약된 범위라 UTF-8로 인코딩하지 않는다.
- U+FEFF(BOM)는 UTF-8에서 `EF BB BF`이며, 파일 맨 앞에 붙어 있으면 첫 글자로 읽혀 파싱 오류를 내기도 한다.

## 주의
- charset 없이 `getBytes()`·`new String(bytes)`를 쓰면 실행 환경 기본값에 따라 결과가 달라질 수 있다.
- 한글 3바이트를 기준으로 바이트 단위 길이를 계산해 글자 중간을 자르면 깨진 바이트열이 된다.', 'UTF-8은 인코딩 단위가 1옥텟이라 바이트 순서(엔디언)를 따질 필요가 없고, 그래서 BOM도 필요 없다. 이어지는 바이트가 항상 `10`으로 시작하므로 스트림 중간에서 읽기 시작해도 다음 글자의 시작을 찾을 수 있다. 대가는 가변 길이라는 점이다. 글자 수 세기나 n번째 글자 접근에는 앞에서부터 훑는 비용이 든다고 보고 설계한다.

## 위험
- RFC 3629는 디코더가 잘못된 바이트열을 거부해야 한다고 강조한다. `C0 80` 같은 과도하게 긴 표현을 U+0000으로 받아들이면, 문자열 검사(예: 경로 구분자·NUL 필터)를 통과한 뒤 다른 의미로 해석되는 보안 문제가 생긴다.
- 서로게이트 범위를 따로 인코딩한 바이트열도 올바른 UTF-8이 아니다.
- 파일 맨 앞의 BOM은 서명으로 쓰일 수 있지만, 문자열 중간의 U+FEFF는 폭 없는 공백 문자로 다뤄야 한다. 이유 없이 지우는 것도 RFC가 권하지 않는다.

## 고르는 기준
외부 입력은 대체 문자로 조용히 바꾸기보다 `CodingErrorAction.REPORT`로 오류를 내게 해 경계에서 막는 편이 안전하다. 저장소는 4바이트 문자까지 담을 수 있게 처음부터 맞춘다.',
 'import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

public class Utf8Demo {

    public static void main(String[] args) {
        String word = "한국어";
        byte[] utf8 = word.getBytes(StandardCharsets.UTF_8);
        System.out.println(word.length() + "글자, " + utf8.length + "바이트"); // 3글자, 9바이트
        System.out.println(hex(utf8)); // ED 95 9C EA B5 AD EC 96 B4

        System.out.println("A".getBytes(StandardCharsets.UTF_8).length); // 1 (ASCII는 1바이트)

        String emoji = new String(Character.toChars(0x1F600)); // U+1F600 이모지
        System.out.println(emoji.length());                             // 2 (String은 UTF-16 단위)
        System.out.println(emoji.codePointCount(0, emoji.length()));    // 1 (코드 포인트 1개)
        System.out.println(emoji.getBytes(StandardCharsets.UTF_8).length); // 4 → MySQL은 utf8mb4

        // 인코딩과 다른 charset으로 디코딩하면 글자가 깨진다
        String broken = new String(utf8, StandardCharsets.ISO_8859_1);
        System.out.println(broken.equals(word)); // false

        // 잘못된 바이트열(C0 80: 과도하게 긴 표현)은 거부한다
        CharsetDecoder strict = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            strict.decode(ByteBuffer.wrap(new byte[] {(byte) 0xC0, (byte) 0x80}));
        } catch (CharacterCodingException e) {
            System.out.println("거부됨: " + e.getClass().getSimpleName());
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            if (sb.length() > 0) {
                sb.append('' '');
            }
            sb.append(String.format("%02X", b & 0xFF));
        }
        return sb.toString();
    }
}',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc3629')

AS seed
ON DUPLICATE KEY UPDATE
    status        = IF(concepts.status = 'DRAFT', seed.status, concepts.status),
    category      = seed.category,
    difficulty    = seed.difficulty,
    summary       = seed.summary,
    summary_beginner = seed.summary_beginner,
    summary_junior   = seed.summary_junior,
    summary_senior   = seed.summary_senior,
    body          = seed.body,
    body_beginner = seed.body_beginner,
    body_junior   = seed.body_junior,
    body_senior   = seed.body_senior,
    example_code  = seed.example_code,
    source        = seed.source,
    reference_url = seed.reference_url;

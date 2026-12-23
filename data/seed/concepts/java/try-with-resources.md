---
name: try-with-resources
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-14.html
prereq: 예외 처리와 커스텀 예외
---

## summary

try-with-resources는 `try (...)` 괄호 안에서 연 `AutoCloseable` 자원을 블록이 끝날 때 자동으로 닫아 주는 문장이다. 정상 종료든 예외든 연 순서의 반대로 닫고, 닫다가 난 예외는 버리지 않고 원래 예외에 붙여 둔다.

## body

## 핵심
- 괄호에 적을 수 있는 것은 `AutoCloseable`(또는 그 하위 타입 `Closeable`)을 구현한 객체다. 파일 스트림, DB 연결, 압축 파일 리더 등이 해당한다.
- 자원은 세미콜론으로 구분해 여러 개 열 수 있다. 왼쪽부터 열고, 블록이 끝나면 오른쪽부터 닫는다.
- 블록과 닫기 양쪽에서 예외가 나면, 바깥으로 나가는 것은 블록의 예외이고 닫기 예외는 `getSuppressed()` 목록에 들어간다.
- Java 9부터는 이미 선언한 final 또는 사실상 final 변수를 `try (shared)`처럼 괄호에 적을 수도 있다.

## 주의
- 자원을 괄호 밖에서 만들고 괄호에 적지 않으면 자동으로 닫히지 않는다.
- `catch`·`finally` 블록이 실행될 때는 자원이 이미 닫혀 있다. 그 안에서 자원을 다시 쓰지 않는다.

## summary-beginner

try-with-resources는 "나갈 때 불 끄고 문 잠그기"를 자동으로 해 주는 장치예요. 쓸 것을 괄호 안에 적어 두면, 일이 잘 끝나도, 도중에 문제가 생겨도 자바가 대신 정리해 줘요.

## summary-junior

`try (TempDir dir = ...; ZipStream zip = ...)`처럼 연 자원은 블록 뒤에 역순으로 `close()`된다. 중간 자원을 열다 실패하면 이미 연 것만 닫고, 블록 예외와 닫기 예외가 함께 나면 닫기 예외는 `getSuppressed()`로 확인한다.

## summary-senior

try-with-resources는 중첩된 try-finally로 풀어 쓰는 규칙을 언어가 정해, 닫는 순서와 예외 보존을 보장한다. 대가로 자원의 수명이 블록 하나에 묶이므로, 블록을 넘어 살아야 하는 자원은 소유권을 넘기는 설계가 따로 필요하다.

## body-beginner

실험실을 쓰고 나갈 때를 떠올려 보세요. 가스 밸브를 잠그고, 불을 끄고, 문을 잠가야 해요. 그런데 실험 도중 갑자기 경보가 울려 뛰쳐나가면 이걸 잊기 쉬워요. try-with-resources는 문에 달린 자동 장치 같아서, 어떻게 나가든 들어온 순서의 반대로 하나씩 정리해 줘요.

예제는 업로드한 ZIP 파일을 분석해요. 먼저 임시 폴더(`TempDir`)를 만들고, 그 폴더를 써서 ZIP 파일(`ZipStream`)을 열어요. 일이 끝나면 나중에 연 ZIP을 먼저 닫고, 그다음 임시 폴더를 지워요. 폴더를 먼저 지우면 아직 열려 있는 ZIP이 갈 곳을 잃으니까요.

ZIP을 읽다 오류가 나고, 닫을 때도 오류가 나면 어떻게 될까요? 자바는 처음 난 "엔트리 읽기 실패"를 주인공으로 알려 주고, 닫을 때 난 오류는 그 옆에 "억제된 예외"로 붙여 둬요. 두 오류 모두 기록에 남아요.

## 용어
- **자원**: 파일, 네트워크 연결, DB 연결, 임시 폴더처럼 다 쓰면 꼭 정리해야 하는 것이에요.
- **`AutoCloseable`**: `close()` 메서드를 가진 타입이라는 약속이에요. 이걸 지켜야 괄호 안에 적을 수 있어요.
- **`close()`**: 자원을 정리하는 메서드예요.
- **예외**: 실행 중에 생긴 문제를 알리는 신호예요.
- **억제된 예외**: 먼저 난 예외에 덧붙여 기록되는 두 번째 예외예요.
- **역순**: 거꾸로 된 순서예요. 마지막에 연 것을 먼저 닫아요.

## 언제 보게 되나
- 파일을 읽는 스트림, JDBC 연결과 쿼리 객체, 압축 파일을 여는 코드에서 만나요.
- `ExecutorService`(Java 19+)처럼 닫을 수 있게 바뀐 객체를 괄호 안에서 여는 코드도 볼 수 있어요.

## body-junior

## 예제 흐름
1. `analyze(false)`: `TempDir`을 만들고, 그 `dir`를 인자로 `ZipStream`을 연다. 뒤 자원이 앞 자원에 기대므로 이 순서로 적는다.
2. `zip.readEntry()`가 예외를 던진다. 블록을 빠져나가며 `zip`을 먼저 닫고(이때 닫기 예외가 남), 그다음 `dir`를 닫는다.
3. `catch`가 받는 것은 "엔트리 읽기 실패"이고, "ZIP 닫기 실패"는 그 예외의 `getSuppressed()`에 들어 있다.
4. `analyze(true)`: `ZipStream` 생성자가 실패한다. 이미 열린 `dir`만 닫고, 열리지 않은 `zip`은 닫지 않는다.
5. `try (shared)`: 괄호 밖에서 만든 변수를 그대로 적었다. 이 변수는 다시 대입하지 않는 사실상 final이어야 한다.
6. `try (TempDir none = null)`: 값이 null인 자원은 `close()`를 부르지 않고 넘어간다.

## 닫기 규칙
- 괄호에 선언한 자원 변수는 암묵적으로 final이다. 블록 안에서 다른 객체를 대입할 수 없다.
- 한 자원의 `close()`가 예외를 던져도 나머지 자원은 계속 닫는다.
- 블록은 정상인데 닫기만 실패하면, 그 닫기 예외가 바깥으로 나간다.

## 주의
- 직접 만드는 자원의 `close()`는 두 번 불려도 문제없게(멱등) 만들기를 권한다.
- 자원을 메서드 밖으로 돌려줘야 한다면 그 메서드 안에서 try-with-resources로 닫으면 안 된다. 받는 쪽이 닫도록 넘긴다.

## body-senior

## 언어가 정한 번역 규칙
명세는 이 문장을 자원 하나짜리 try-with-resources의 중첩으로 풀고, 각 단계를 try-catch-finally로 다시 풀어 의미를 정한다. 손으로 쓴 `finally { close(); }`는 닫기 예외가 원래 예외를 덮어쓰기 쉬워 진짜 원인을 잃곤 했다. 번역 규칙은 원래 예외를 살리고 닫기 예외를 억제된 예외로 붙인다. 정보는 남지만, 장애를 분석할 때 로그에서 `Suppressed:` 부분까지 읽어야 한다는 운영 습관이 따라와야 한다.

## catch·finally가 붙었을 때
`catch`나 `finally`가 있는 형태는 자원 명세가 안쪽 try로 들어간 것으로 번역된다. 그래서 `catch`는 블록의 예외뿐 아니라 자원을 열거나 닫다가 난 예외도 잡는다. 예제의 `catch (IllegalStateException e)`가 "ZIP 열기 실패"까지 받는 이유다. 반대로 열기 실패와 처리 실패를 다르게 다루고 싶다면 예외 타입을 나누거나 try를 두 겹으로 나누는 편이 의도가 분명하다.

## 수명이 블록을 넘을 때
이 문장은 "연 곳에서 닫는다"는 구조를 강제한다. 분석 작업 하나 동안 임시 폴더와 여러 스트림이 함께 살아야 한다면, 그것들을 필드로 가진 객체(예: `AnalysisWorkspace`)를 만들고 그 객체 자체를 `AutoCloseable`로 구현해 호출하는 쪽의 try-with-resources에 맡기는 방식이 맞다. 그 `close()` 안에서도 자식 자원을 역순으로 닫고, 하나가 실패해도 나머지를 닫도록 같은 규칙을 지키기를 권한다.

## close()에서 피할 것
`close()`가 오래 기다리거나 `InterruptedException`을 던지면, 억제된 예외로 붙는 과정에서 인터럽트 신호가 묻힐 수 있다. 정리 작업은 짧고 실패해도 다른 정리를 막지 않게 만드는 편이 안전하다.

## example

```java
class TempDir implements AutoCloseable {                     // 분석용 임시 폴더를 흉내 낸 자원
    private final String name;
    TempDir(String name) { this.name = name; System.out.println("만듦 " + name); }
    @Override public void close() { System.out.println("지움 " + name); }
}

class ZipStream implements AutoCloseable {
    private final boolean brokenClose;
    ZipStream(TempDir dir, boolean failOpen, boolean brokenClose) {
        if (failOpen) throw new IllegalStateException("ZIP 열기 실패");
        this.brokenClose = brokenClose;
        System.out.println("열림 zip");
    }
    String readEntry() { throw new IllegalStateException("엔트리 읽기 실패"); }
    @Override public void close() {
        System.out.println("닫힘 zip");
        if (brokenClose) throw new IllegalStateException("ZIP 닫기 실패");
    }
}

class UploadAnalyzer {
    static void analyze(boolean failOpen) {
        try (TempDir dir = new TempDir("upload-1");
             ZipStream zip = new ZipStream(dir, failOpen, true)) {   // 앞 자원으로 뒤 자원을 연다
            zip.readEntry();
        } catch (IllegalStateException e) {                          // 이때는 이미 모두 닫혔다
            System.out.println("잡음: " + e.getMessage());
            for (Throwable s : e.getSuppressed()) {
                System.out.println("  억제됨: " + s.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        analyze(false);
        // 만듦 upload-1 → 열림 zip → 닫힘 zip → 지움 upload-1
        // 잡음: 엔트리 읽기 실패 / 억제됨: ZIP 닫기 실패
        analyze(true);
        // 만듦 upload-1 → 지움 upload-1 → 잡음: ZIP 열기 실패 (열리지 않은 zip은 닫지 않는다)

        TempDir shared = new TempDir("cache");                     // 사실상 final 변수 (Java 9+)
        try (shared) {
            System.out.println("cache 사용");
        }
        try (TempDir none = null) {                                // null 자원은 close를 부르지 않는다
            System.out.println("자원 없이 실행");
        }
    }
}
```

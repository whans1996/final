---
name: try-with-resources
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-14.html
---

## summary

try-with-resources는 `try (자원 선언)` 괄호에 적은 AutoCloseable 자원을 try 블록이 끝나면 자동으로 닫는 문장이다. finally에서 close를 직접 부르지 않아도 되고 닫다가 난 예외도 잃지 않는다.

## body

## 핵심
- `try (var in = open(); var out = open2()) { ... }`처럼 괄호 안에 선언한 자원은 try 블록이 끝나면 자동으로 닫힌다. 블록이 정상으로 끝나든 예외로 끝나든 같다.
- 자원 타입은 `AutoCloseable`의 하위 타입이어야 한다. 아니면 컴파일 오류다.
- 자원은 왼쪽부터 초기화되고, 초기화된 순서의 반대로 닫힌다.
- 괄호 안에 새 변수를 선언하는 대신, 이미 있는 final 또는 사실상 final인 변수를 적을 수도 있다.

## 주의
- 자원을 닫다가 난 예외는, 그 전에 try 블록 등에서 이미 예외가 났다면 그 예외의 억제된(suppressed) 예외로 붙는다. 원인 분석 때 `getSuppressed()`도 확인한다.
- 자원 값이 null이면 그 자원은 닫지 않는다.
- catch·finally를 붙이면 그 블록이 실행될 때는 이미 자원이 닫혀 있다. finally에서 자원을 다시 쓰지 않는다.

## summary-beginner

try-with-resources는 "다 쓰면 알아서 문 닫기" 기능이에요. 파일이나 DB 연결처럼 꼭 닫아야 하는 것을 괄호 안에 적어 두면, 일이 끝나거나 오류가 나도 자바가 대신 닫아 줘요.

## summary-junior

`try (BufferedReader r = ...)`처럼 AutoCloseable 자원을 선언하면 블록 뒤에 `close()`가 역순으로 자동 호출된다. 닫다가 난 예외는 주 예외의 suppressed 목록에 붙는다.

## summary-senior

try-with-resources는 중첩 try-finally로 번역되어 닫기 순서와 예외 보존을 언어가 보장한다. 대신 자원은 AutoCloseable이어야 하고, 자원 범위가 try 블록 하나로 묶인다.

## body-beginner

도서관에서 책을 빌리면 반납해야 하듯, 프로그램이 연 파일이나 DB 연결도 다 쓰면 닫아야 해요. 그런데 중간에 오류가 나면 닫는 코드까지 가지 못하고 열린 채로 남기 쉬워요. try-with-resources는 반납함이 붙은 책상 같아서, 책상(try 블록)에서 일어나면 들고 있던 책이 자동으로 반납돼요.

괄호 `try ( ... )` 안에 닫아야 할 것을 적고 중괄호 안에서 일을 하면 돼요. 일이 잘 끝나도, 오류가 나도 자바가 `close()`를 불러 줘요.

## 용어
- 자원(resource): 파일, 네트워크 연결, DB 연결처럼 다 쓴 뒤 닫아야 하는 것이에요.
- `AutoCloseable`: `close()` 메서드를 가진 타입이라는 약속이에요. 이 약속을 지켜야 괄호 안에 적을 수 있어요.
- 예외: 실행 중에 생긴 오류 상황이에요.
- 억제된 예외: 먼저 난 오류에 덧붙여 기록되는 두 번째 오류예요.

## 언제 보게 되나
- 파일을 읽는 `BufferedReader`, JDBC의 `Connection`·`PreparedStatement`를 쓰는 코드에서 보게 돼요.

## body-junior

## 핵심
- 자원 명세의 변수는 따로 적지 않아도 final로 취급된다.
- 이미 있는 변수를 쓰려면 그 변수가 final이거나 사실상 final이고, try 전에 값이 확실히 대입되어 있어야 한다.
- 닫기는 null이 아닌 자원에만 일어난다.

## 순서
1. 자원을 왼쪽부터 초기화한다. 중간에 초기화가 실패하면 그때까지 초기화한 자원만 닫고 끝난다.
2. 모두 초기화되면 try 블록을 실행한다.
3. 블록이 끝나면 초기화의 역순으로 닫는다. 그래서 Connection처럼 바탕이 되는 자원을 앞에, 그것으로 만든 Statement를 뒤에 적어 두기를 권한다. 그러면 Statement가 먼저 닫히고 Connection이 마지막에 닫힌다.
4. 한 자원을 닫다가 예외가 나도 나머지 자원은 계속 닫는다.
5. catch·finally가 있으면 자원을 모두 닫은 뒤에 실행된다.

## 주의
- try 블록에서 예외 V가 났고 닫기에서도 예외가 났다면, 밖으로 나가는 것은 V이고 닫기 예외는 V의 억제된 예외 목록에 들어간다.
- 블록은 정상인데 닫기만 실패하면 그 닫기 예외가 밖으로 나간다.
- 자원을 괄호 밖에서 만들고 괄호에 적지 않으면 자동으로 닫히지 않는다.

## body-senior

이 문장의 의미는 언어 명세가 번역 규칙으로 정한다. 자원이 여러 개면 자원 하나짜리 try-with-resources가 중첩된 것으로 바꾸고, 결국 n개의 try-catch-finally가 겹친 꼴이 된다. 손으로 쓴 finally는 닫기 예외가 원래 예외를 덮어쓰기 쉽지만, 이 번역은 원래 예외를 살리고 닫기 예외를 억제된 예외로 붙여 둔다. 정보를 잃지 않는 대신 진단할 때 억제된 목록까지 봐야 한다.

catch·finally가 붙은 확장 형태는 자원 명세를 try 문 "안쪽"에 넣은 것으로 번역된다. 그래서 catch 절이 자원의 초기화나 닫기에서 난 예외까지 잡을 수 있고, finally가 실행될 때는 모든 자원이 닫혔거나 닫기를 시도한 상태다.

다른 선택지는 자원 생애가 메서드 하나를 넘을 때다. 자원을 필드에 두고 여러 메서드가 쓰는 구조라면 이 문장의 블록 범위와 맞지 않으므로, 그 객체 자체를 AutoCloseable로 만들어 호출하는 쪽의 try-with-resources로 수명을 넘기는 편이 낫다.

## example

```java
class Res implements AutoCloseable {
    private final String name;
    private final boolean failOnClose;

    Res(String name, boolean failOnClose) {
        this.name = name;
        this.failOnClose = failOnClose;
        System.out.println("open " + name);
    }

    @Override
    public void close() {
        System.out.println("close " + name);
        if (failOnClose) {
            throw new IllegalStateException("close 실패: " + name);
        }
    }
}

class TryWithResourcesDemo {
    public static void main(String[] args) {
        // 1) 닫는 순서: 연 순서의 반대
        try (Res conn = new Res("conn", false);
             Res stmt = new Res("stmt", false)) {
            System.out.println("work");
        }
        // open conn → open stmt → work → close stmt → close conn

        // 2) try 블록 예외 + 닫기 예외: 닫기 예외는 suppressed로 붙는다
        try (Res file = new Res("file", true)) {
            throw new RuntimeException("본문 실패");
        } catch (RuntimeException e) {
            // catch가 실행될 때는 이미 file이 닫혀 있다
            System.out.println("잡음: " + e.getMessage());               // 본문 실패
            for (Throwable s : e.getSuppressed()) {
                System.out.println("억제됨: " + s.getMessage());         // close 실패: file
            }
        }

        // 3) 이미 있는 사실상 final 변수도 자원으로 적을 수 있다
        Res shared = new Res("shared", false);
        try (shared) {
            System.out.println("use shared");
        }
    }
}
```

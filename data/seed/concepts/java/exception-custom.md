---
name: 예외 처리와 커스텀 예외
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-11.html
prereq: 인터페이스와 다형성
---

## summary

예외는 메서드가 정상적으로 일을 끝낼 수 없을 때 그 사실을 호출한 쪽에 알리는 객체다. `throw`로 던지면 실행이 멈추고 가장 가까운 `catch`로 건너뛰며, 직접 만든 예외 클래스로 무엇이 잘못됐는지를 이름과 필드에 담는다.

## body

## 핵심
- 예외는 `Throwable`을 상속한 객체다. `RuntimeException`과 `Error` 계열은 unchecked, 그 밖의 `Exception` 계열은 checked다.
- checked 예외를 던질 수 있는 메서드는 `throws` 절에 적어야 하고, 부르는 쪽은 잡거나 다시 `throws`로 넘겨야 컴파일된다. unchecked 예외에는 이 검사가 없다.
- 커스텀 예외는 `Exception`이나 `RuntimeException`을 상속해 만들고, 생성자에서 `super(메시지)` 또는 `super(메시지, 원인)`을 부른다. 필요한 정보(예: 퀴즈 번호)는 필드로 담는다.

## 주의
- `catch (Exception e) { }`처럼 아무것도 하지 않으면 실패가 흔적 없이 사라진다. 처리할 수 없다면 로그를 남기거나 다시 던지는 편이 좋다.
- 다른 예외로 바꿔 던질 때는 원래 예외를 원인(cause)으로 넘겨야 첫 실패 지점의 스택 트레이스가 남는다.

## summary-beginner

예외는 택배 기사가 "이 주소로는 배달할 수 없어요"라고 반송 표를 붙이는 것과 같아요. 배달을 멈추고, 반송 표를 처리할 수 있는 곳으로 상자를 바로 보내요.

## summary-junior

조회 실패 같은 규칙 위반은 `RuntimeException`을 상속한 예외로, 호출자가 대응을 골라야 하는 외부 실패는 `Exception`을 상속한 checked 예외로 만든다. 예외를 바꿔 던질 때는 `super(메시지, cause)`로 원인을 잇고, `catch`는 좁은 타입부터 쓴다.

## summary-senior

checked 예외는 실패 가능성을 메서드 시그니처에 새겨 처리 누락을 컴파일러가 잡게 한다. 그 대가로 계약이 호출 사슬, 재정의, 람다까지 번지므로, 계층 경계에서 예외를 어떤 타입으로 바꿔 넘길지가 설계 판단이 된다.

## body-beginner

택배 배송을 떠올려 보세요. 기사가 상자를 들고 가다가 주소가 없는 건물이라는 걸 알게 되면, 억지로 아무 집에나 두지 않아요. 상자에 "주소 불명" 반송 표를 붙이고 배송을 멈춘 뒤, 반송 처리 센터로 보내요. 센터는 반송 표를 읽고 보낸 사람에게 연락하는 식으로 처리해요.

자바의 예외도 같아요. 메서드가 일을 끝낼 수 없는 상황을 만나면 예외 객체(반송 표)를 만들어 `throw`로 던져요. 그러면 그 아래 코드는 실행되지 않고, 예외를 받아 줄 `catch` 블록(반송 처리 센터)으로 곧장 이동해요.

예제의 `QuizService.question(99L)`은 없는 퀴즈 번호를 받았어요. 그래서 `QuizNotFoundException`을 던지고, 바로 다음 줄 "출력되지 않음"은 정말 출력되지 않아요. `catch`가 예외를 받아 메시지를 보여 주고, 마지막으로 `finally`가 실행돼요. 예외 이름만 봐도 "퀴즈를 못 찾았구나"를 알 수 있게 직접 만든 예외가 커스텀 예외예요.

## 용어
- **`throw`**: 예외를 던지는 키워드예요.
- **`try`·`catch`**: `try` 안에서 예외가 나면 그 타입을 받는 `catch`가 처리해요.
- **`finally`**: 예외가 나든 안 나든 마지막에 실행되는 블록이에요.
- **checked 예외**: 컴파일러가 "처리하거나 넘긴다고 적으세요"라고 확인하는 예외예요.
- **unchecked 예외**: `RuntimeException` 계열처럼 컴파일러가 확인하지 않는 예외예요.
- **원인(cause)**: 예외를 다른 예외로 바꿔 던질 때 안에 넣어 두는 처음 예외예요.
- **스택 트레이스**: 예외가 어느 메서드의 몇 번째 줄에서 났는지 거꾸로 적어 둔 기록이에요.

## 언제 보게 되나
- 백엔드 코드에서 "없는 회원", "권한 없음" 같은 상황을 이름 붙인 예외로 던지고 한곳에서 응답으로 바꾸는 구조를 만나요.
- 파일이나 네트워크를 다루는 메서드를 부를 때 `IOException`을 처리하라는 컴파일 오류를 보게 돼요.

## body-junior

## 예제로 보는 두 가지 커스텀 예외
- `QuizNotFoundException`은 `RuntimeException`을 상속한다. 없는 번호를 요청한 것은 호출자가 그 자리에서 복구하기 어려운 규칙 위반이라 unchecked로 두었다. 그래서 `question()`에 `throws` 절이 없다. 퀴즈 번호를 필드 `quizId`로 담아 받는 쪽이 메시지를 파싱하지 않아도 된다.
- `RepoFetchException`은 `Exception`을 상속한 checked 예외다. 저장소를 못 가져온 것은 호출자가 재시도나 안내 문구를 골라야 하는 실패라 `throws RepoFetchException`으로 드러냈다. 안쪽의 `IOException`을 `super(메시지, cause)`로 넘겨 원인을 잇는다.

## 흐름
1. 예외가 던져지면 그 메서드의 남은 코드는 건너뛴다.
2. 둘러싼 `try`에서 던져진 예외 타입과 같거나 상위 타입인 `catch`를 위에서부터 찾는다. 없으면 호출한 메서드로 거슬러 올라가며 같은 일을 한다.
3. 맞는 `catch`를 찾든 못 찾든, 지나가는 `try`에 `finally`가 있으면 실행된다.
4. 끝까지 아무도 잡지 않으면 스레드가 스택 트레이스를 남기고 끝난다.

## 주의
- `catch`는 하위 타입부터 쓴다. `catch (Exception e)` 뒤에 `catch (IOException e)`를 두면 뒤쪽은 절대 실행될 수 없어 컴파일 오류다.
- 처리 방법이 같은 여러 예외는 `catch (IOException | TimeoutException e)`처럼 묶을 수 있다. 서로 상속 관계인 타입을 함께 묶으면 컴파일 오류다.
- `try` 블록이 던질 수 없는 checked 예외를 `catch`하면 컴파일 오류다. `Exception`과 `Throwable`은 예외다.

## body-senior

## checked 예외라는 선택
checked 예외는 "이 메서드는 이렇게 실패할 수 있다"를 타입 시스템에 올린 장치다. 호출자가 처리를 잊으면 컴파일이 실패하므로 놓치기 쉬운 실패를 강제로 마주하게 한다. 대가는 전파다. 재정의 메서드는 원래 메서드가 선언한 checked 예외와 그 하위 타입만 던질 수 있고, 람다 본문은 대상 함수형 인터페이스가 허용하는 예외만 던질 수 있다. 그래서 스트림 안에서 `IOException`을 던지는 메서드를 부르기 불편하다.

## 계층 경계에서 바꿔 던지기
저수준 예외(`IOException`, SQL 예외)를 그대로 위로 올리면 상위 계층이 하위 구현에 묶인다. 예제의 `RepoFetchException`처럼 경계에서 도메인 의미를 가진 예외로 바꾸고 원래 예외를 원인으로 남기면, 상위 코드는 "저장소를 못 가져왔다"만 알면 되고 진단 정보는 잃지 않는다. 웹 애플리케이션이라면 이런 예외를 한곳에서 응답 코드로 바꾸는 구조와 잘 맞는다.

## unchecked를 고를 때
호출자가 할 수 있는 일이 "요청을 실패로 끝낸다"뿐이라면 checked로 만들어도 `throws`만 늘어난다. 이런 실패는 unchecked로 두고 전역 처리기에 맡기는 편이 코드를 단순하게 한다. 대신 컴파일러가 처리를 확인해 주지 않으므로, 메서드 문서 주석의 `@throws`와 테스트로 계약을 보완하기를 권한다.

## 피할 것
- `Error`는 메모리 부족처럼 애플리케이션이 복구하기 어려운 문제를 뜻한다. `catch (Throwable t)`로 이것까지 삼키면 프로세스가 망가진 상태로 계속 돌 수 있다.
- 예외를 정상 흐름 분기(값이 있는지 확인 등)에 쓰면 스택 트레이스를 만드는 비용이 들고 읽기도 어렵다. 예상되는 "없음"은 `Optional`이나 반환값으로 표현하는 편이 낫다.

## example

```java
import java.io.IOException;
import java.util.Map;

// 규칙 위반: 호출자가 그 자리에서 복구하기 어려우니 unchecked
class QuizNotFoundException extends RuntimeException {
    private final long quizId;
    QuizNotFoundException(long quizId) {
        super("퀴즈를 찾을 수 없습니다: " + quizId);
        this.quizId = quizId;
    }
    long quizId() { return quizId; }
}

// 외부 실패: 호출자가 대응을 골라야 하니 checked, 원인을 cause로 보존
class RepoFetchException extends Exception {
    RepoFetchException(String repoUrl, Throwable cause) {
        super("저장소를 가져오지 못했습니다: " + repoUrl, cause);
    }
}

class QuizService {
    private final Map<Long, String> quizzes = Map.of(1L, "record의 접근자 이름은?");

    String question(long quizId) {                       // unchecked라 throws 절이 없다
        String q = quizzes.get(quizId);
        if (q == null) {
            throw new QuizNotFoundException(quizId);
        }
        return q;
    }
    String fetchReadme(String repoUrl) throws RepoFetchException {
        try {
            throw new IOException("연결 시간 초과");      // 네트워크 실패를 흉내
        } catch (IOException e) {
            throw new RepoFetchException(repoUrl, e);   // 원래 예외를 원인으로 넘긴다
        }
    }
}

class ExceptionDemo {
    public static void main(String[] args) {
        QuizService service = new QuizService();
        try {
            System.out.println(service.question(1L));
            System.out.println(service.question(99L));  // 여기서 던져진다
            System.out.println("출력되지 않음");
        } catch (QuizNotFoundException e) {
            System.out.println(e.getMessage() + " (id=" + e.quizId() + ")");
        } finally {
            System.out.println("finally는 항상 실행");
        }

        try {
            service.fetchReadme("https://example.com/repo.git");
        } catch (RepoFetchException e) {
            System.out.println(e.getMessage() + " / 원인: " + e.getCause().getMessage());
        }
    }
}
```

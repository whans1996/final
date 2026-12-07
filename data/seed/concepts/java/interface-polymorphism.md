---
name: 인터페이스와 다형성
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/javase/tutorial/java/IandI/createinterface.html
prereq: 접근 제어자 (public·protected·private)
---

## summary

인터페이스는 "이 이름의 메서드를 이런 입력과 결과로 제공한다"는 약속만 담은 타입이고, 클래스가 `implements`로 그 약속을 채운다. 인터페이스 타입 변수 하나로 여러 구현을 같은 방식으로 부르고, 실제 동작은 들어 있는 객체가 정하는 것이 다형성이다.

## body

## 핵심
- 인터페이스에는 본문 없는 추상 메서드, 본문이 있는 `default`·`static`·`private` 메서드, 상수를 둘 수 있다. 인스턴스 필드는 둘 수 없다.
- 클래스는 `implements`로 인터페이스를 구현하고 추상 메서드마다 본문을 채운다. 한 클래스가 인터페이스 여러 개를 구현할 수 있다.
- 인터페이스는 `new`로 만들 수 없다. 대신 `Grader grader = new KeywordGrader(...)`처럼 구현 객체를 인터페이스 타입 변수에 담는다.
- `grader.isCorrect(...)`를 부르면 변수 타입이 아니라 실제 객체의 메서드가 실행된다. 같은 호출이 객체에 따라 다르게 동작한다.

## 주의
- 쓰는 쪽은 구현 클래스 대신 인터페이스 타입으로 받는 편이 좋다. 구현을 바꾸거나 테스트용 가짜 구현을 넣을 때 쓰는 쪽을 고치지 않아도 된다.
- 이미 여러 곳에서 구현하는 인터페이스에 추상 메서드를 새로 넣으면 모든 구현 클래스가 컴파일되지 않는다.

## summary-beginner

인터페이스는 "채점기라면 답을 받아 맞았는지 알려 줘야 한다"처럼 할 일만 정한 약속서예요. 약속을 지키는 채점기라면 어떤 방식으로 만들었든 똑같이 꽂아 쓸 수 있어요.

## summary-junior

`interface Grader { boolean isCorrect(String answer); }`처럼 추상 메서드를 선언하고, 클래스가 `implements Grader`로 본문을 채운다. 공통 동작은 `default` 메서드, 구현을 감춘 생성은 `static` 메서드로 두며, 쓰는 쪽은 `Grader` 타입에만 의존한다.

## summary-senior

인터페이스는 쓰는 쪽과 만드는 쪽이 서로의 구현을 몰라도 되게 하는 계약이다. 구현은 언제든 바꿀 수 있지만 계약 자체는 공개한 순간부터 바꾸기 어려우므로, 작게 시작하고 늘릴 때는 default 메서드로 호환성을 지킨다.

## body-beginner

게임기 컨트롤러 단자를 떠올려 보세요. 단자 모양이라는 약속만 지키면, 어느 회사가 만든 컨트롤러든 꽂아서 쓸 수 있어요. 게임기는 컨트롤러 속이 어떻게 생겼는지 몰라도 "A 버튼 눌림" 신호만 받으면 돼요.

예제의 `Grader`(채점기)가 그 단자 모양이에요. "답을 받아서 맞았는지 알려 준다"(`isCorrect`)는 약속만 정해 두었어요. 실제 채점기는 두 가지예요.
- `Grader.exact("record")`: 답이 정확히 "record"일 때만 정답이에요.
- `KeywordGrader`: 답에 "불변", "접근자" 같은 핵심 단어가 모두 들어 있으면 정답이에요.

`QuizSession`은 어떤 채점기가 들어왔는지 몰라요. 그냥 `grader.isCorrect(answer)`를 부를 뿐이에요. 그런데 들어 있는 채점기에 따라 결과가 달라져요. 같은 "record"라는 답이 첫 번째 퀴즈에서는 정답, 두 번째에서는 오답이 되는 이유예요. 이렇게 같은 부름에 객체마다 다르게 반응하는 성질을 다형성이라고 해요.

## 용어
- **인터페이스**: 메서드 이름과 입력·결과만 정한 약속이에요.
- **구현(`implements`)**: 클래스가 인터페이스의 약속을 실제 코드로 채우는 것이에요.
- **추상 메서드**: 본문 없이 이름과 모양만 적은 메서드예요. 중괄호 대신 세미콜론으로 끝나요.
- **`default` 메서드**: 인터페이스 안에 미리 본문을 적어 둔 메서드예요. 구현 클래스가 그대로 쓰거나 바꿔 쓸 수 있어요.
- **다형성**: 같은 메서드 호출이 실제 객체에 따라 다르게 동작하는 성질이에요.
- **재정의(`@Override`)**: 물려받은 메서드를 구현 클래스에서 다시 쓰는 것이에요.

## 언제 보게 되나
- 서비스 코드가 저장소나 외부 API를 인터페이스 타입으로 받아 쓰는 구조에서 만나요.
- 테스트에서 진짜 구현 대신 가짜(Mock) 구현을 끼워 넣는 코드에서도 볼 수 있어요.

## body-junior

## 예제로 보는 구성
- `isCorrect(String)`: 추상 메서드라 구현마다 본문을 채운다. 추상 메서드가 하나뿐이라 `Grader`는 함수형 인터페이스이기도 하다. 그래서 `Grader.exact`가 람다로 구현을 만들어 돌려줄 수 있다.
- `score(String)`: `default` 메서드라 구현 클래스가 아무것도 안 해도 "정답 10점, 오답 0점"을 얻는다. `KeywordGrader`는 핵심 단어 비율로 부분 점수를 주도록 재정의했다.
- `exact(String)`: `static` 메서드다. 인터페이스 이름으로 부르며(`Grader.exact(...)`), 구현 클래스를 바깥에 드러내지 않고 객체를 만들어 준다.
- `QuizSession`: 필드 타입이 `Grader`다. 어떤 구현을 받을지는 생성자에 넘기는 쪽이 정한다.

## 순서
1. 쓰는 쪽에 필요한 동작만 골라 인터페이스로 선언한다.
2. 구현 클래스가 `implements`로 메서드를 채운다. 인터페이스 메서드는 `public`이므로 구현도 `public`이어야 한다.
3. 쓰는 쪽은 인터페이스 타입으로 받아 메서드를 부른다. 실행 중에 실제 객체의 메서드가 골라진다.

## 주의
- 구현 클래스가 추상 메서드를 하나라도 채우지 않으면 그 클래스는 `abstract`로 선언해야 하고, 객체를 만들 수 없다.
- 인터페이스 필드는 자동으로 `public static final` 상수다. 인스턴스마다 다른 상태를 둘 곳이 아니다.
- 두 인터페이스가 같은 이름의 `default` 메서드를 주면, 구현 클래스는 그 메서드를 직접 재정의해 충돌을 풀어야 한다.

## body-senior

## 계약으로서의 인터페이스
인터페이스의 가치는 의존 방향을 바꾸는 데 있다. `QuizSession`은 `Grader`라는 약속에만 기대므로, 채점 방식이 늘어나도 `QuizSession`은 다시 컴파일하지 않는다. 서로 다른 팀이나 모듈이 상대 구현을 기다리지 않고 동시에 작업할 수 있는 것도 이 덕분이다. 반대로 약속을 공개한 뒤에는 메서드 이름, 매개변수, 의미를 바꾸기 어렵다. 쓰는 쪽에 꼭 필요한 메서드만 담아 작게 시작하기를 권한다.

## 계약을 늘리는 방법
이미 구현이 많은 인터페이스에 기능을 더할 때는 추상 메서드 대신 `default` 메서드를 넣으면 기존 구현이 그대로 컴파일된다. 다만 default 구현은 모든 구현 클래스의 사정을 모른 채 쓰이므로, 기존 구현의 불변식을 깨지 않는 동작만 넣는 편이 안전하다.

## 추상 클래스와 고르기
구현끼리 공유할 상태(필드)나 생성자 로직이 있으면 추상 클래스가 맞고, 서로 관계없는 클래스들이 같은 역할을 하게 하려면 인터페이스가 맞다. 클래스는 하나만 상속할 수 있지만 인터페이스는 여러 개 구현할 수 있다는 점도 기준이 된다.

## 나누지 않아도 될 때
구현이 하나뿐이고 바깥에 공개하지 않으며 테스트에서 바꿔 끼울 필요도 없다면, 인터페이스를 미리 만들어 두는 것은 이득 없이 파일만 늘린다. 두 번째 구현이나 경계가 생길 때 추출해도 늦지 않다.

## example

```java
import java.util.List;

interface Grader {
    boolean isCorrect(String answer);                    // 약속: 본문 없이 모양만

    default int score(String answer) {                   // 공통 동작은 default로
        return isCorrect(answer) ? 10 : 0;
    }

    static Grader exact(String expected) {               // 구현을 감추는 static 팩토리
        return answer -> expected.equals(answer.trim());
    }
}

class KeywordGrader implements Grader {
    private final List<String> keywords;

    KeywordGrader(List<String> keywords) { this.keywords = keywords; }

    @Override
    public boolean isCorrect(String answer) {
        return keywords.stream().allMatch(answer::contains);
    }

    @Override
    public int score(String answer) {                    // default도 필요하면 재정의
        long hit = keywords.stream().filter(answer::contains).count();
        return (int) (10 * hit / keywords.size());
    }
}

class QuizSession {
    private final Grader grader;                         // 인터페이스 타입에만 의존

    QuizSession(Grader grader) { this.grader = grader; }

    String submit(String answer) {
        String result = grader.isCorrect(answer) ? "정답" : "오답";
        return result + " (" + grader.score(answer) + "점)";
    }
}

class GraderDemo {
    public static void main(String[] args) {
        List<QuizSession> sessions = List.of(
                new QuizSession(Grader.exact("record")),
                new QuizSession(new KeywordGrader(List.of("불변", "접근자"))));
        for (QuizSession s : sessions) {
            System.out.println(s.submit("record"));      // 같은 호출, 구현마다 다른 결과
        }
        // 정답 (10점) → 오답 (0점)
        System.out.println(sessions.get(1).submit("불변이고 접근자가 생긴다")); // 정답 (10점)
        System.out.println(sessions.get(1).submit("불변이다"));              // 오답 (5점)
    }
}
```

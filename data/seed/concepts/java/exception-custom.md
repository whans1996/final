---
name: 예외 처리와 커스텀 예외
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-11.html
---

## summary

예외는 정상 흐름을 벗어난 상황을 호출한 쪽에 알리는 방법이다. try-catch로 처리하거나 위로 던지고, 의미가 분명한 커스텀 예외로 원인을 드러낸다.

## body

## 핵심
- checked 예외(`Exception` 계열)는 컴파일러가 처리를 강제하고, unchecked 예외(`RuntimeException` 계열)는 강제하지 않는다.
- 스프링 애플리케이션은 보통 `RuntimeException`을 상속한 비즈니스 예외를 만들고, 전역 핸들러가 응답으로 바꾼다.

## 주의
- `catch (Exception e) {}`처럼 예외를 삼키면 문제가 조용히 사라진다. 최소한 로그를 남기거나 다시 던진다.
- 다시 던질 때는 원래 예외를 cause로 넘겨야 스택 트레이스가 이어진다.

## summary-beginner

예외는 프로그램이 "여기서 더는 정상적으로 못 가요"라고 손을 드는 신호예요. 손을 든 곳에서 멈추고, 그 신호를 받아 처리할 준비가 된 곳으로 바로 건너뛰어요.

## summary-junior

예외는 `Throwable`이나 그 하위 클래스의 인스턴스다. `throw`로 던지면 가장 가까운 `try` 문의 `catch`가 받고, checked 예외는 처리하거나 `throws` 절에 적어야 컴파일된다.

## summary-senior

checked 예외는 `throws` 절을 메서드 계약의 일부로 만들어 처리 누락을 컴파일 시점에 줄인다. 그 대가로 계약이 시그니처·오버라이딩·람다까지 퍼지며, unchecked 예외는 이 검사에서 빠진다.

## body-beginner

놀이공원 비상 버튼을 떠올려 보세요. 놀이기구에 문제가 생기면 누군가 버튼을 누르고, 운행은 그 자리에서 멈춘 채 안전 요원에게 연락이 가요. 예외도 똑같아요. 코드 실행 중 문제가 생기면 예외 객체가 만들어지고, 다음 줄로 가지 않고 그 예외를 받아 줄 `catch` 블록으로 곧장 이동해요. 예외 객체에는 무슨 문제인지 적은 메시지가 담겨 있어요.

## 용어
- `try`·`catch`: `try` 안의 코드를 실행하다 예외가 나면 `catch`가 받아서 처리해요.
- `finally`: 예외가 나서 빠져나가는 중에도 실행되는 정리 블록이에요.
- checked 예외: 컴파일러가 "처리하거나 넘긴다고 적어 두세요"라고 확인하는 예외예요.
- unchecked 예외: `RuntimeException` 계열처럼 컴파일러가 확인하지 않는 예외예요.
- 커스텀 예외: `class TestException extends Exception`처럼 직접 이름 지어 만든 예외 클래스예요.

## 언제 보게 되나
- AI가 만든 백엔드 코드에서 `UserNotFoundException` 같은 이름의 예외를 만들어 던지는 모습을 볼 수 있어요.
- 파일이나 네트워크를 다루는 코드에서 `IOException`을 처리하라는 컴파일 오류를 만나게 돼요.

## body-junior

## 핵심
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
- 람다 본문에서 checked 예외를 던지려면 대상 함수형 인터페이스의 메서드가 `throws`로 선언해 두어야 한다.

## body-senior

checked 예외의 의도는 처리되지 않는 예외를 줄이는 것이다. `throws` 절에 적힌 checked 예외는 구현자와 사용자 사이 계약의 일부가 되고, 컴파일러가 처리기의 존재를 검사한다. 명세는 이 검사를 활용하려면 새 예외 클래스 대부분을 `RuntimeException`이 아닌 `Exception` 하위의 checked 예외로 정의하는 것이 일반적이라고 설명한다.

대가는 계약이 퍼진다는 점이다. 오버라이딩 메서드는 원래 메서드가 허용하지 않은 checked 예외를 던질 수 없고, 인터페이스 여러 개를 함께 구현하면 모든 선언과 호환되어야 한다. 람다 본문도 대상 함수형 타입의 `throws`에 묶인다. 그래서 프레임워크가 예외를 한곳에서 처리하는 구조라면 unchecked 예외를 택하는 팀이 많다. unchecked 예외는 컴파일 시점 검사에서 빠지므로, 대신 문서와 테스트로 계약을 보완해야 한다.

`Error`를 `Exception`과 다른 가지에 둔 것도 의도된 설계다. `catch (Exception e)`로 복구 가능한 예외는 모두 잡되 보통 복구할 수 없는 오류는 잡지 않게 하려는 것이다. 반대로 `Throwable`을 잡으면 이 구분이 무너진다.

인스턴스 초기화 블록이 checked 예외를 던질 수 있다면, 이름 있는 클래스는 명시적 생성자마다 `throws`를 적어야 한다. 정적 초기화 블록은 checked 예외를 아예 던질 수 없으니, 그런 초기화는 생성자나 팩토리 메서드로 옮기는 편이 낫다.

## example

```java
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
```

```java
public User findUser(long id) {
    User user = userMapper.findById(id);
    if (user == null) {
        throw new NotFoundException("회원이 없습니다: " + id);
    }
    return user;
}
```

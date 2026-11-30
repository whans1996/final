---
name: enum 활용
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/java/javaOO/enum.html
---

## summary

enum은 정해진 상수 집합을 타입으로 만든다. 단순 상수를 넘어 필드·생성자·메서드를 가질 수 있어, 상태별 값과 동작을 한곳에 모은다.

## body

## 핵심
- 문자열 상수 대신 enum을 쓰면 오타를 컴파일 시점에 잡는다.
- 상수마다 값(HTTP 상태, 메시지, 점수)을 생성자로 넣어 둔다.
- `values()`로 전체 목록, `valueOf("JUNIOR")`로 문자열 변환.
- MyBatis는 enum을 이름 문자열로 저장·조회한다(MySQL `ENUM`·`VARCHAR` 컬럼과 잘 맞는다). Jackson도 이름으로 직렬화한다.

## AI 코드에서 보이는 모습
에러 코드(`ErrorCode.USER_NOT_FOUND(404, "...")`), 상태(`DRAFT·PUBLISHED`), 수준(`BEGINNER·JUNIOR·SENIOR`)에 자주 쓰인다.

## 주의
- `ordinal()`(선언 순서 번호)을 DB에 저장하면 상수 순서를 바꿀 때 데이터가 어긋난다. 이름으로 저장한다.
- 잘못된 문자열을 `valueOf`하면 `IllegalArgumentException`이 난다. 요청 파라미터 변환 실패는 400으로 처리한다.

## summary-beginner

enum은 고를 수 있는 값이 정해진 목록을 하나의 타입으로 만든 거예요. 요일이나 동서남북처럼 정해진 보기 중 하나만 들어갈 수 있게 막아 줘요.

## summary-junior

`enum` 키워드로 상수 집합을 선언하면 클래스가 하나 정의된다. 상수마다 생성자 인자로 값을 주고 필드·메서드를 둘 수 있으며, 컴파일러가 선언 순서대로 배열을 돌려주는 static `values()`를 추가한다.

## summary-senior

enum은 가능한 값이 컴파일 시점에 모두 정해진 집합을 클래스로 고정한다. 인스턴스를 직접 만들 수 없고 다른 클래스를 상속할 수 없는 대신, 값과 그 값에 딸린 데이터·동작을 한곳에 묶는다.

## body-beginner

자판기 버튼을 떠올려 보세요. 버튼에 적힌 음료만 고를 수 있고 없는 음료를 누를 수는 없어요. enum도 마찬가지로 미리 정해 둔 값 중 하나만 변수에 넣을 수 있게 해요. 문자열로 "MONDAY"를 주고받으면 오타가 나도 모르고 지나가기 쉽지만, enum을 쓰면 정해진 이름만 쓸 수 있어서 실수를 빨리 알아챌 수 있어요.

## 용어
- 상수: 프로그램이 도는 동안 바뀌지 않는 값이에요. enum의 각 항목(`MONDAY`, `FRIDAY` 등)이 상수예요.
- 대문자 이름: 상수라서 enum 항목 이름은 보통 대문자로 써요.
- 필드·메서드: enum도 클래스라서 값을 담는 변수(필드)와 동작(메서드)을 가질 수 있어요.

## 언제 보게 되나
- 요일, 방향, 메뉴의 선택지, 명령줄 옵션처럼 가능한 값을 미리 다 아는 경우에 써요.
- AI가 만든 코드에서 상태(작성 중·공개 등)나 에러 종류를 enum으로 나눠 두고 `switch`로 분기하는 모습을 자주 보게 돼요.

## body-junior

## 핵심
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
- 모든 enum은 암묵적으로 `java.lang.Enum`을 상속하므로 `extends`로 다른 클래스를 상속할 수 없다.
- 필드·메서드를 추가하고 상수 목록 뒤 세미콜론을 빠뜨리면 컴파일되지 않는다.

## body-senior

enum이 단순 정수 상수가 아니라 클래스라는 점이 설계의 핵심이다. 상수 하나하나가 그 타입의 인스턴스이고, 생성자를 외부에서 부를 수 없으므로 인스턴스 집합이 선언에 적힌 것으로 고정된다. 그 덕분에 행성마다 질량·반지름을 필드로 두고 계산 메서드를 붙이는 식으로, 값과 동작을 흩어진 분기 대신 한 타입에 모을 수 있다.

포기한 것은 상속이다. 모든 enum이 이미 `java.lang.Enum`을 확장하고 자바 클래스는 부모를 하나만 가질 수 있어서, 공통 부모 클래스로 enum 여러 개를 묶을 수 없다. 공통 동작이 필요하면 인터페이스를 구현하게 하는 쪽을 검토한다.

고르는 기준은 가능한 값을 컴파일 시점에 모두 아느냐다. 메뉴 선택지나 명령줄 플래그처럼 코드와 함께 바뀌는 집합이면 enum이 맞고, 운영 중 사용자가 항목을 추가하는 집합이면 enum에 넣으면 배포 없이는 바꿀 수 없으니 데이터로 두는 편이 낫다.

이 튜토리얼은 JDK 8 기준이라 예제가 고전적인 `switch` 문을 쓴다. `default`로 나머지를 뭉뚱그리면 상수를 새로 추가했을 때 빠진 분기를 알아채기 어려우니, 분기마다 처리할 상수를 명시하는 편이 안전하다.

## example

```java
public enum ErrorCode {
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
```

```java
throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
```

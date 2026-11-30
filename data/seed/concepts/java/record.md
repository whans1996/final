---
name: record
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/17/language/records.html
---

## summary

record는 평범한 데이터 묶음을 일반 클래스보다 적은 상용구로 표현하는 특별한 클래스이며, 필드는 final이다. 생성자, getter, equals·hashCode·toString을 자동으로 만든다.

## body

## 핵심
- `record Point(int x, int y) {}`만으로 필드, 생성자, 접근자 `x()`, `y()`가 생긴다. 접근자 이름에 `get`이 붙지 않는다.
- 필드는 final이라 만든 뒤 바꿀 수 없다.
- 단순한 "데이터 운반자"를 의도한 클래스라, 요청·응답 DTO처럼 값을 나르는 객체에 쓰기 좋다.

## 실무 패턴
- 요청 DTO: 컴포넌트에 애너테이션을 달면, 필드 대상 애너테이션은 자동으로 만들어지는 private final 필드에 붙는다.
- 응답 DTO: record에도 static 메서드를 선언할 수 있어, `createGoldenRectangle`처럼 객체를 만들어 주는 정적 팩토리(`from()` 등)를 둘 수 있다.
- 메서드 안에 로컬 record를 선언해 스트림 중간 결과(상인과 매출액)를 묶는 데도 쓴다.

## 주의
- setter가 없으므로 값을 바꾸려면 새 객체를 만든다.
- compact 생성자 본문에서 매개변수를 바꿔 두면(`angle = Math.toRadians(angle)`) 바뀐 값이 필드에 대입된다. 담긴 `List`까지 바뀌지 않게 하려면 여기서 `List.copyOf` 복사본으로 바꿔 두는 편이 안전하다.

## summary-beginner

record는 값을 담아 나르기만 하는 상자를 아주 짧게 만드는 특별한 클래스예요. 상자에 무엇이 들어가는지만 적으면 나머지 기본 코드는 자바가 채워 줘요.

## summary-junior

`record Rectangle(double length, double width) {}`처럼 헤더에 컴포넌트를 적으면 private final 필드, 같은 이름의 public 접근자, 캐노니컬 생성자, equals·hashCode·toString이 자동으로 선언된다.

## summary-senior

record는 단순한 데이터 운반자를 의도한 클래스다. 상용구 코드를 없애는 대신 암묵적 final, 인스턴스 필드 금지, 직렬화 과정 커스터마이즈 불가라는 제약을 받아들인다.

## body-beginner

택배 송장을 떠올려 보세요. 받는 사람, 주소, 연락처 칸만 정해 두면 양식이 완성되듯 record도 담을 값의 이름과 타입만 적으면 클래스가 완성돼요. 보통 클래스라면 필드, 생성자, 값을 꺼내는 메서드, 비교·출력 메서드를 손으로 다 써야 하지만 record는 이것을 자동으로 만들어 줘요. 한 번 만든 뒤에는 안의 값을 바꿀 수 없어서 값을 안전하게 주고받기 좋아요.

## 용어
- 컴포넌트: 헤더 괄호 안에 적은 `length`, `width`처럼, 같은 이름의 필드와 접근자가 하나씩 만들어지는 항목이에요.
- 접근자: `length()`처럼 컴포넌트와 이름·타입이 같은 public 메서드로, 그 값을 돌려줘요.
- 생성자: `new Rectangle(4, 5)`로 객체를 만들 때 받은 값을 각 필드에 넣어 주는 부분이에요.
- final: record의 필드에 붙는 표시로, 한 번 정한 값을 다시 바꿀 수 없다는 뜻이에요.

## 언제 보게 되나
- `List.of(new Contact("Sneha", "555-1234"), ...)`처럼 연락처 같은 작은 데이터 묶음을 목록으로 다루는 코드에서 보게 돼요.
- 메서드 안에서 중간 결과를 잠깐 묶어 둘 때도 쓰여요.

## body-junior

## 핵심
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
- 다른 패키지의 `Record` 클래스를 와일드카드로 import하면 `java.lang.Record`와 이름이 겹쳐 컴파일 오류가 난다. 완전한 이름으로 import해서 푼다.

## body-senior

record는 상태 전체를 헤더에 드러내게 해서 생성자와 equals·hashCode·toString을 컴파일러가 대신 만들 수 있게 했다. 그 대가로 클래스는 암묵적으로 final이라 상속할 수 없고, 헤더 밖에 인스턴스 필드를 둘 수 없으며 native 메서드도 선언할 수 없다. 헤더 밖의 상태나 상속이 필요하다면 일반 클래스로 만드는 편이 낫다.

직렬화도 같은 원칙을 따른다. 무엇을 직렬화할지는 컴포넌트가 정하고 역직렬화는 캐노니컬 생성자가 맡으므로, writeObject·readObject·writeExternal 같은 메서드로 과정을 바꿀 수 없다. 생성자에 검증을 모아 두는 설계가 그래서 중요하다.

접근자나 equals·hashCode·toString을 직접 구현할 수는 있지만 공통 상위 클래스 `java.lang.Record`가 정한 특성과 동작을 지켜야 한다. 접근자에 부수 효과를 넣거나 equals 의미를 바꾸면 "값이 같으면 같은 객체"라는 기대가 깨지므로 피하는 편이 낫다.

중첩 record는 암묵적으로 static이고, Java SE 16부터는 내부 클래스 안에도 선언할 수 있다. 메서드 안의 로컬 record는 스트림 중간 결과처럼 이름 붙은 묶음이 잠깐 필요할 때 범위를 좁게 유지하는 방법이다.

## example

```java
public record SignupRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(max = 20) String nickname) { }
```

```java
public record UserResponse(long id, String nickname, List<String> roles) {
    public UserResponse {
        roles = List.copyOf(roles);              // 방어적 복사로 완전 불변
    }

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getNickname(), user.getRoles());
    }
}
```

```java
UserResponse res = UserResponse.from(user);
res.nickname();   // get 없이 필드 이름으로 읽는다
```

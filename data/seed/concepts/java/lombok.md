---
name: Lombok (@Getter·@Data·생성자 애너테이션)
category: java
difficulty: JUNIOR
reference: https://projectlombok.org/features/Data
prereq: 접근 제어자 (public·protected·private)
---

## summary

Lombok의 @Data는 getter·setter·toString·equals·hashCode·생성자 같은 상용구 코드를 컴파일할 때 대신 만들어 주는 애너테이션이다. 클래스는 짧아지지만 무엇이 생기는지 알고 써야 한다.

## body

## 핵심
- `@Data`는 `@ToString`, `@EqualsAndHashCode`, 모든 필드의 `@Getter`, final이 아닌 필드의 `@Setter`, `@RequiredArgsConstructor`를 한 번에 붙인 것과 같다.
- 생성되는 생성자는 final 필드 전부와, 초기값 없이 `@NonNull`이 붙은 필드를 받는다. 직접 쓴 생성자가 하나라도 있으면 생성자는 만들지 않는다.
- 만들어지는 getter·setter는 모두 public이다. 범위를 바꾸려면 필드나 클래스에 `@Getter`·`@Setter`를 `AccessLevel`과 함께 따로 붙인다.
- equals·hashCode·toString은 클래스의 필드를 사용한다. transient 필드는 equals·hashCode에서 빠지고, static 필드는 모든 생성 메서드에서 빠진다.

## 주의
- `@Data`에는 `exclude`·`callSuper` 같은 옵션을 줄 수 없다. 옵션이 필요하면 `@ToString(exclude = ...)`처럼 해당 애너테이션을 따로 붙인다.
- 같은 이름·같은 매개변수 개수의 메서드가 이미 있으면 Lombok은 경고 없이 그 메서드를 만들지 않는다. `equals(MyType o)`처럼 타입이 달라도 마찬가지다.
- 비밀번호 같은 필드가 있는 클래스는 toString에서 빼 두기를 권한다. 기본 toString에는 필드 값이 함께 찍힌다.

## summary-beginner

Lombok은 클래스 위에 스티커 한 장(@Data)을 붙이면 값을 꺼내고 넣는 메서드 같은 반복 코드를 대신 써 주는 도구예요. 코드는 짧아지지만 보이지 않는 메서드가 생긴다는 점을 기억해야 해요.

## summary-junior

`@Data`는 모든 필드의 getter, final이 아닌 필드의 setter, 필드 기반 toString·equals·hashCode, final 필드를 받는 생성자를 만든다. 옵션은 `@ToString`·`@Getter` 등을 따로 붙여 조정한다.

## summary-senior

@Data는 POJO·빈의 상용구를 한 줄로 없애는 대신 모든 필드를 setter와 equals에 노출한다. 바꿀 필요 없는 값 묶음이면 언어 기능인 record가, 세밀한 통제가 필요하면 개별 애너테이션이 대안이다.

## body-beginner

회원 정보를 담는 클래스를 만들 때마다 값을 꺼내는 메서드, 값을 넣는 메서드, 비교·출력 메서드를 손으로 쓰면 지루하고 실수도 생겨요. Lombok은 이런 반복 코드를 대신 써 주는 도우미예요. 서류 양식에 도장 하나를 찍으면 정해진 칸이 한꺼번에 채워지는 것처럼, 클래스 위에 `@Data` 한 줄을 붙이면 필요한 메서드가 만들어져요.

다만 만들어진 메서드는 소스 파일에 보이지 않아요. 그래서 `getEmail()`을 부르는 코드가 있는데 클래스 안에 그 메서드가 안 보이면, 클래스 위의 Lombok 애너테이션을 먼저 확인해 보세요.

## 용어
- 애너테이션: `@Data`처럼 `@`로 시작해 코드에 붙이는 표시예요. 도구가 이 표시를 보고 일을 해요.
- getter·setter: 필드 값을 꺼내는 `getXxx()`, 값을 바꾸는 `setXxx()` 메서드예요.
- 상용구 코드: 클래스마다 거의 똑같이 반복되는 코드를 말해요.
- final 필드: 한 번 정하면 바꿀 수 없는 필드예요. `@Data`는 이 필드에는 setter를 만들지 않아요.

## 언제 보게 되나
- 요청·응답 데이터를 담는 DTO 클래스나 엔티티 클래스 위에서 `@Data`, `@Getter`, 생성자 애너테이션을 보게 돼요.

## body-junior

## 핵심
- `@Data` = `@Getter`(모든 필드) + `@Setter`(final이 아닌 필드) + `@ToString` + `@EqualsAndHashCode` + `@RequiredArgsConstructor`.
- `@RequiredArgsConstructor`가 만드는 생성자는 final 필드 전부와, 초기값 없이 `@NonNull`이 붙은 필드를 매개변수로 받는다.
- 생성된 getter·setter는 public이다. `@Setter(AccessLevel.PACKAGE)`처럼 필드에 붙이면 범위가 바뀌고, `AccessLevel.NONE`이면 아예 만들지 않는다.

## 순서
1. Lombok은 클래스에 이미 있는 메서드와 생성자를 먼저 본다.
2. 같은 이름과 같은 매개변수 개수의 메서드가 있으면 그 메서드는 만들지 않고, 생성자가 하나라도 있으면 생성자도 만들지 않는다.
3. 그다음 `@ToString(exclude = "password")`처럼 따로 붙인 애너테이션이 있으면 그 설정을 따른다. `@Data` 자체로는 이런 옵션을 줄 수 없어서 이렇게 나눈 것이다.

## 주의
- `@Data` 클래스에 생성자를 직접 하나 추가하면 Lombok이 만들던 생성자가 사라진다. 그 생성자를 쓰던 코드가 컴파일 오류가 나면 이 순서를 떠올린다.
- equals·hashCode가 모든 필드를 쓰므로, setter로 값을 바꾼 객체를 `HashSet` 키로 두지 않는 편이 좋다.
- static 필드는 getter·setter·equals 어디에도 들어가지 않는다.

## body-senior

@Data는 평범한 POJO·빈에 붙는 상용구를 한 번에 만들어 주는 단축키로 설계되었다. 대신 "모든 필드에 getter, final 아닌 모든 필드에 setter, 모든 필드로 equals·hashCode"라는 넓은 기본값을 받아들여야 하고, 세부 옵션은 @Data에서 줄 수 없다. 노출 범위를 좁히고 싶은 클래스라면 @Getter, @ToString 같은 개별 애너테이션만 고르거나 AccessLevel로 setter를 막는 편이 의도가 잘 드러난다.

record와 고르는 기준은 변경 가능성이다. record는 언어가 제공하는 final 클래스이고 컴포넌트 필드도 final이라 setter가 없다. 바꿀 필요 없는 값 묶음이면 record로 충분하고 외부 도구도 필요 없다. 반대로 값을 바꾸는 빈이 필요하거나 `getXxx()` 이름의 접근자가 필요하면 @Data가 맞는다.

위험은 보이지 않는 생성 규칙에서 나온다. 같은 이름의 메서드가 있으면 경고 없이 생성을 건너뛰므로, 매개변수 타입이 다른 equals를 실수로 써 두면 진짜 equals가 만들어지지 않는다. 팀에서 @Data를 쓰지 않기로 정했다면 `lombok.data.flagUsage` 설정으로 사용을 경고나 오류로 표시할 수 있다.

## example

```text
// Lombok 사용 (Lombok이 있는 프로젝트에서)
import lombok.Data;
import lombok.ToString;

@Data
@ToString(exclude = "password")
public class MemberForm {
    private final String email;   // final → 생성자 매개변수, setter 없음
    private String nickname;
    private String password;
}
```

```java
import java.util.Objects;

// 위 Lombok 코드와 같은 뜻을 직접 쓴 코드
class MemberForm {
    private final String email;
    private String nickname;
    private String password;

    public MemberForm(String email) {   // @RequiredArgsConstructor: final 필드만 받는다
        this.email = email;
    }

    public String getEmail() { return email; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    @Override
    public boolean equals(Object o) {
        if (o == this) return true;
        if (!(o instanceof MemberForm other)) return false;
        return Objects.equals(email, other.email)
                && Objects.equals(nickname, other.nickname)
                && Objects.equals(password, other.password);
    }

    @Override
    public int hashCode() {
        return Objects.hash(email, nickname, password);
    }

    @Override
    public String toString() {   // exclude = "password"라 비밀번호는 출력하지 않는다
        return "MemberForm(email=" + email + ", nickname=" + nickname + ")";
    }
}

// 바꿀 필요 없는 값 묶음이면 record로 충분하다
record MemberView(String email, String nickname) { }
```

---
name: 접근 제어자 (public·protected·private)
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-6.html
---

## summary

접근 제어자는 클래스와 그 멤버의 이름을 코드의 어느 위치에서 쓸 수 있는지 정한다. 범위가 넓은 순서로 `public`, `protected`, 아무것도 안 붙인 package 접근, `private`이 있고, 상태는 감추고 꼭 필요한 동작만 여는 데 쓴다.

## body

## 핵심
- `private`: 그 멤버를 선언한 최상위 클래스의 중괄호 안에서만 쓸 수 있다. 같은 파일 안의 중첩 클래스도 여기에 들어간다.
- package 접근(제어자 생략): 같은 패키지에 있는 코드라면 어느 클래스든 쓸 수 있다.
- `protected`: package 접근 범위에 더해, 다른 패키지에 있는 하위 클래스도 쓸 수 있다. 단, 인스턴스 필드·메서드는 하위 클래스 자기 타입의 객체를 통해서만이다.
- `public`: 어느 패키지에서든 쓸 수 있다.
- 최상위 클래스에는 `public`을 붙이거나 생략하는 것만 허용된다. `private`·`protected`는 클래스 안의 멤버에만 붙는다.

## 주의
- 제어자를 깜빡 빼먹으면 `public`이 아니라 package 접근이 된다. 다른 패키지에서 쓰려는데 보이지 않는다면 이것부터 확인해 보자.
- 필드를 `public`으로 열면 누구나 값을 바꿀 수 있어 규칙을 지킬 곳이 사라진다. 바뀌지 않는 상수를 빼면 필드는 `private`으로 두는 편이 좋다.

## summary-beginner

접근 제어자는 클래스 안의 값과 기능에 다는 "출입 허용 범위" 표시예요. 누구나 쓰게 할지(public), 같은 묶음 안에서만 쓰게 할지(표시 없음), 그 클래스 안에서만 쓰게 할지(private)를 정해요.

## summary-junior

필드는 `private`으로 시작하고, 바깥에 필요한 동작만 `public` 메서드로 연다. 같은 패키지에서만 쓰는 도우미는 제어자를 생략하고, 하위 클래스가 바꿔 쓸 자리만 `protected`로 둔다. 다른 패키지 하위 클래스의 `protected` 접근은 자기 타입 객체를 통해서만 된다.

## summary-senior

접근 제어는 바깥에 약속하는 표면과 언제든 바꿀 수 있는 구현을 가르는 경계다. 넓게 열면 당장 쓰기 편하지만, 열어 둔 멤버를 쓰는 코드가 늘수록 그 멤버는 바꾸기 어려운 약속이 된다.

## body-beginner

회원 정보를 보관하는 은행 금고를 떠올려 보세요. 창구(public)에서는 누구나 "이 비밀번호가 맞나요?"라고 물어볼 수 있어요. 하지만 금고 안의 진짜 비밀번호 기록(private)은 직원만 볼 수 있어요. 손님은 정해진 창구 업무로만 금고와 대화해요.

예제의 `Member` 클래스가 이렇게 되어 있어요. `passwordHash`는 `private`이라 클래스 밖에서는 읽지도 고치지도 못해요. 대신 `matches()`로 비밀번호가 맞는지만 물어볼 수 있고, 바꾸고 싶으면 `changePassword()`를 거쳐야 해요. 이 메서드는 지금 비밀번호부터 확인하니까, 아무나 비밀번호를 바꿀 수 없어요. 이렇게 데이터를 숨기고 정해진 메서드로만 다루게 하는 것을 캡슐화라고 해요.

제어자를 아무것도 안 붙인 `lastLoginIp`는 같은 패키지 안의 클래스끼리만 쓸 수 있어요. `protected`인 `badge()`는 `AdminMember`처럼 `Member`를 물려받은 클래스가 내용을 바꿔 쓸 수 있게 열어 둔 거예요.

## 용어
- **멤버**: 클래스 안에 선언한 필드, 메서드, 중첩 클래스를 함께 부르는 말이에요.
- **패키지**: 관련 있는 클래스를 묶어 두는 폴더 같은 단위예요.
- **하위 클래스**: `extends`로 다른 클래스를 물려받은 클래스예요. 예제의 `AdminMember`예요.
- **캡슐화**: 내부 데이터를 숨기고 정해진 메서드로만 다루게 하는 설계 방법이에요.
- **컴파일 오류**: 프로그램을 실행하기 전, 자바가 코드를 검사하다 멈추는 오류예요. 막힌 멤버를 쓰면 이 오류가 나요.

## 언제 보게 되나
- 요청·응답 객체나 도메인 클래스에서 `private` 필드와 `public` 메서드가 짝을 이룬 모습을 보게 돼요.
- 다른 패키지에서 메서드를 부르려는데 "보이지 않는다"는 컴파일 오류가 나면 접근 제어자를 확인해 보세요.

## body-junior

## 예제로 보는 범위
- `MAX_NICKNAME`: `public static final` 상수라 어디서 읽어도 안전하다.
- `email`, `passwordHash`, `hash()`: `private`이라 `Member` 중괄호 밖에서는 이름조차 쓸 수 없다. `MemberDemo`에서 `m.passwordHash`를 쓰면 컴파일 오류다.
- `lastLoginIp`: 제어자가 없어 package 접근이다. 예제의 세 클래스는 모두 같은 패키지(이름 없는 패키지)에 있으므로 `MemberDemo`가 쓸 수 있다.
- `level`, `badge()`: `protected`라 하위 클래스 `AdminMember`가 생성자에서 `level`을 정하고 `badge()`를 재정의한다.

## 순서
1. 새 필드는 `private`으로 선언한다.
2. 바깥에서 필요한 동작만 메서드로 만든다. 같은 패키지에서만 필요하면 제어자를 생략하고, 다른 패키지에서도 필요하면 `public`을 붙인다.
3. 하위 클래스가 바꿔 쓸 지점이 분명할 때만 `protected`를 고른다.
- 좁게 시작하는 이유는 넓히기는 쉬워도 좁히기는 어렵기 때문이다. 이미 다른 코드가 쓰는 멤버를 좁히면 그 코드가 컴파일되지 않는다.

## 주의
- 재정의하는 메서드는 원래 메서드보다 접근 범위를 좁힐 수 없다. `protected` 메서드를 `private`으로 재정의하면 컴파일 오류다.
- 다른 패키지의 하위 클래스라도 부모 타입 변수로 받은 객체의 `protected` 멤버에는 접근할 수 없다. `AdminMember`가 다른 패키지에 있다면, 그 안에서 `Member` 타입 매개변수 `other`로 받은 객체의 `other.level`은 막히고 `AdminMember` 타입 객체를 통해서만 쓸 수 있다.
- 접근 범위와 이름이 보이는 범위(scope)는 다른 개념이다. 지역 변수에는 접근 제어자를 붙이지 않는다.

## body-senior

## 경계 설계
접근 제어자는 "이 이름을 누가 써도 되는가"를 컴파일러가 강제하게 만드는 장치다. 그래서 공개 범위를 정하는 일은 곧 호환성 약속을 정하는 일이다. `public` 멤버는 다른 패키지의 코드가 언제든 의존할 수 있으므로 이름, 매개변수, 의미를 바꾸기 어렵다. `private` 멤버는 바꿔도 그 클래스만 다시 컴파일하면 된다. 예제의 `hash()`를 `private`으로 둔 것도 해시 방식을 나중에 바꿔도 바깥 코드가 영향을 받지 않게 하려는 선택이다.

## protected를 고를 때
`protected`는 이름과 달리 넓다. 같은 패키지 전체에 열리고, 다른 패키지에서는 상속 관계를 통해 열린다. 하위 클래스가 바꿔 쓸 지점을 열면 상속으로 확장할 수 있지만, 그 지점의 호출 순서와 의미까지 약속하게 된다. 확장 지점이 하나뿐이라면 상속 대신 인터페이스를 받는 구성을 검토하는 편이 변경에 덜 묶인다.

## 패키지와 모듈
package 접근은 "같은 팀이 함께 고치는 단위" 안에서만 쓰는 도우미를 숨기는 데 쓸 만하다. 패키지 구조를 도메인별로 나누면 이 경계가 도메인 경계와 맞아떨어진다. 모듈을 쓰는 프로젝트라면 한 단계가 더 있다. `public` 클래스라도 모듈이 그 패키지를 내보내지 않으면 다른 모듈에서는 쓸 수 없으므로, 라이브러리의 공개 API와 내부 구현 패키지를 모듈 단위로 가를 수 있다.

## example

```java
class Member {
    public static final int MAX_NICKNAME = 20;           // 바뀌지 않는 상수만 public 필드로

    private final String email;                          // Member 중괄호 안에서만
    private String passwordHash;
    protected int level;                                 // 같은 패키지 + 다른 패키지의 하위 클래스
    String lastLoginIp;                                  // 제어자 없음: 같은 패키지만

    public Member(String email, String rawPassword) {
        this.email = email;
        this.passwordHash = hash(rawPassword);
    }

    public String email() { return email; }

    public boolean matches(String rawPassword) {         // 비밀번호는 비교만 허용
        return passwordHash.equals(hash(rawPassword));
    }

    public void changePassword(String oldPassword, String newPassword) {
        if (!matches(oldPassword)) {
            throw new IllegalArgumentException("현재 비밀번호가 다릅니다");
        }
        passwordHash = hash(newPassword);
    }

    private static String hash(String raw) {             // 내부 구현: 바깥에 감춘다
        return Integer.toHexString(raw.hashCode());       // 예시용. 실제 비밀번호 저장에는 쓰지 않는다
    }

    protected String badge() { return "Lv." + level; }   // 하위 클래스가 바꿔 쓸 자리
}

class AdminMember extends Member {
    AdminMember(String email, String rawPassword) {
        super(email, rawPassword);
        level = 99;
    }

    @Override
    protected String badge() { return "관리자 " + super.badge(); }
}

class MemberDemo {
    public static void main(String[] args) {
        Member m = new Member("minji@vibe.note", "pw1234");
        System.out.println(m.matches("pw1234"));         // true
        m.lastLoginIp = "127.0.0.1";                     // 같은 패키지라 접근 가능
        System.out.println(new AdminMember("root@vibe.note", "x").badge()); // 관리자 Lv.99
        // m.passwordHash = "...";                       // 컴파일 오류: private
    }
}
```

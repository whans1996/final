---
name: 비밀번호 해싱 (PasswordEncoder)
category: security
difficulty: BEGINNER
reference: https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html
prereq: 인증과 인가
---

## summary

비밀번호는 되돌릴 수 없고 일부러 느린 해시(BCrypt 등)로 바꿔 저장하고, 로그인할 때는 입력값을 같은 방식으로 다시 계산해 맞춰 본다. 스프링 시큐리티에서는 `PasswordEncoder`의 `encode`와 `matches`가 이 두 일을 맡는다.

## body

## 핵심
- 가입할 때 `encode(원문)`의 결과만 DB에 넣고, 로그인할 때 `matches(입력값, 저장값)`으로 확인한다. 해시를 원문으로 되돌리는 메서드는 없다.
- BCrypt 결과는 `$2a$10$`로 시작하는 60자 문자열이다. 알고리즘 버전, 비용(10), 무작위 솔트, 해시가 한 문자열에 같이 들어 있어서, 같은 비밀번호도 저장할 때마다 다른 값이 나온다.
- 그래서 `equals`로 비교하거나 `WHERE password_hash = ?`로 회원을 찾을 수 없다. 이메일로 회원을 먼저 찾고 `matches`로 확인한다.
- 느린 것이 목적이다. BCrypt는 비용 값이 1 오를 때마다 계산 시간이 두 배가 되어, 해시가 유출돼도 하나씩 대입해 보는 공격이 비싸진다.
- 왜이코드는 `BCryptPasswordEncoder`를 빈으로 등록해 가입·로그인·비밀번호 변경에 쓴다.

## 주의
- MD5·SHA-256을 한 번 거친 값은 그래픽 카드로 초당 수십억 개를 계산할 수 있어 비밀번호 저장에 쓰지 않는다.
- 비밀번호가 로그에 남지 않게 한다. 자바 record의 자동 `toString()`은 모든 필드를 출력하므로, 로그인 요청 객체를 통째로 로그에 찍으면 비밀번호도 찍힌다.

## summary-beginner

비밀번호를 그대로 적어 두지 않고, 다시는 원래대로 되돌릴 수 없는 모양으로 바꿔 저장하는 방법이에요. 로그인할 때는 입력한 비밀번호도 똑같이 바꿔 본 뒤 결과가 맞는지 확인해요.

## summary-junior

가입 때 `passwordEncoder.encode(raw)`를 저장하고, 로그인 때 `matches(raw, stored)`로 확인한다. BCrypt는 솔트를 결과에 함께 담으므로 문자열 비교로는 확인할 수 없고, 여러 알고리즘을 섞어 쓰려면 `{bcrypt}` 같은 접두어를 붙이는 `DelegatingPasswordEncoder`를 쓴다.

## summary-senior

일부러 느린 적응형 해시로 유출 뒤의 대입 공격 비용을 높이는 대신, 로그인마다 CPU 비용을 치른다. 알고리즘 교체를 위해 저장값에 알고리즘 표시를 남기고, 느린 비교가 만드는 응답 시간 차이로 회원 존재가 드러나지 않게 설계해야 한다.

## body-beginner

달걀 프라이를 떠올려 보세요. 날달걀을 프라이로 만들기는 쉽지만, 프라이를 날달걀로 되돌릴 수는 없어요. 그래도 "이 달걀로 부친 게 맞나?"는 같은 방법으로 하나 더 부쳐 보면 알 수 있죠. 비밀번호 해싱이 이래요. 서버는 부쳐 놓은 결과만 보관하고, 로그인할 때 입력한 비밀번호를 같은 방법으로 부쳐 맞춰 봐요.

왜이코드 회원 정보에도 비밀번호 칸에는 `$2a$10$`로 시작하는 알 수 없는 글자 60개만 들어 있어요. 관리자도 원래 비밀번호를 알 수 없어서, 비밀번호를 잊으면 "찾기"가 아니라 "새로 정하기"를 해야 해요.

## 용어
- **해시**: 값을 정해진 규칙으로 바꾼 결과예요. 원래 값으로 되돌리기 어렵게 만들어요.
- **단방향**: 바꾸기는 쉽고 되돌리기는 사실상 불가능하다는 뜻이에요.
- **솔트**: 해시할 때 섞는 무작위 값이에요. 같은 비밀번호라도 결과가 매번 달라지게 해요.
- **BCrypt**: 일부러 느리게 만든 비밀번호 전용 해시 방식이에요.

회원가입이나 로그인 코드를 볼 때 비밀번호를 그대로 DB에 넣거나 `equals`로 비교하는 부분이 있다면, 반드시 고쳐야 할 곳이에요.

## body-junior

## 순서
1. **가입**: `encode(request.password())`의 결과를 회원 행의 해시 칸에 저장한다.
2. **로그인**: 이메일로 회원을 찾고 `matches(입력값, 저장된 해시)`로 확인한다. 저장값 안의 솔트와 비용을 꺼내 입력값을 같은 조건으로 다시 계산한다.
3. **비밀번호 변경**: 현재 비밀번호를 `matches`로 확인하고, 새 비밀번호를 `encode`해서 바꿔 넣는다.

## 핵심
- 등록 방법은 두 가지다. `new BCryptPasswordEncoder()`는 `$2a$...`만 만들고 읽는다. `PasswordEncoderFactories.createDelegatingPasswordEncoder()`는 `{bcrypt}$2a$...`처럼 알고리즘 이름을 앞에 붙여 저장하고, 읽을 때 그 이름을 보고 맞는 인코더에 넘긴다.
- 비용 값은 `new BCryptPasswordEncoder(12)`처럼 생성자로 정한다. 인자를 주지 않으면 10이다. 운영 서버에서 `encode` 한 번에 걸리는 시간을 재 보고 정한다.
- BCrypt는 입력의 앞 72바이트까지만 쓴다. 스프링 시큐리티 7의 `BCryptPasswordEncoder`는 72바이트를 넘는 비밀번호를 `encode`하면 `IllegalArgumentException`을 던진다. 한글은 UTF-8에서 글자당 3바이트라 25자면 넘으므로, 가입 요청 검증에서 바이트 길이 상한을 먼저 확인해 입력 오류로 돌려준다.

## 주의
- 지금처럼 접두어 없는 `$2a$...` 해시가 쌓인 상태에서 빈을 `DelegatingPasswordEncoder`로 바꾸면, 기존 회원 로그인이 `matches`에서 `IllegalArgumentException`으로 실패한다. 접두어가 없는 해시를 어느 인코더에 넘길지 정해 두지 않았기 때문이다. 스프링 시큐리티 7에서는 아래 문장으로 시작하는 메시지가 나온다. 6.3 이하 버전을 다룬 글에서 보이는 `There is no PasswordEncoder mapped for the id "null"`도 같은 원인이다.

```text
Given that there is no default password encoder configured, each password must have a password encoding prefix.
```

- 해결은 `setDefaultPasswordEncoderForMatches(new BCryptPasswordEncoder())`로 "접두어가 없으면 BCrypt로 읽어라"를 지정하는 것이다. 새로 저장하는 값에는 `{bcrypt}`가 붙고, 옛 값도 계속 확인된다. 오류 메시지가 함께 권하는 `{noop}` 접두어는 평문 비교라서 운영 데이터에 쓰지 않는다.

## body-senior

## 설계 의도
하드웨어는 계속 빨라지므로 고정된 해시는 시간이 지나면 약해진다. 그래서 비용을 올릴 수 있는 적응형 함수를 쓰고, 저장값에 알고리즘 표시를 함께 두어 새 비밀번호는 새 방식으로, 옛 비밀번호는 옛 방식으로 확인할 수 있게 했다. 느린 비교를 요청마다 돌릴 수는 없으므로, 로그인 한 번에 비밀번호를 확인하고 이후 요청은 세션이나 토큰 같은 짧은 자격 증명으로 처리한다. 왜이코드가 로그인 때만 BCrypt를 돌리고 이후 요청은 Access JWT로 확인하는 것도 같은 구조다.

## 다른 선택지
고르는 기준은 "공격자의 장비에서 무엇을 비싸게 만들 것인가"다.
- **Argon2**: 계산 한 번에 큰 메모리를 요구한다. 코어는 많지만 코어당 메모리가 적은 그래픽 카드로 대량 대입하기가 BCrypt보다 어렵다. 스프링의 `Argon2PasswordEncoder`는 BouncyCastle 의존성을 따로 추가해야 쓸 수 있다.
- **SCrypt**: Argon2보다 먼저 나온 메모리 요구형 함수다. 스프링 구현은 이것도 BouncyCastle을 쓴다.
- **PBKDF2**: 메모리 요구는 없지만, 미국 정부 암호 모듈 인증(FIPS 140)을 받아야 하는 공공·금융 시스템에서 허용되는 방식이라 그런 곳에서 고른다.
- 스프링 시큐리티 7에는 Password4j 라이브러리를 감싼 인코더(`BcryptPassword4jPasswordEncoder` 등)가 새로 생겼다. 쓰려면 Password4j 의존성을 추가한다.

## 위험
- **응답 시간으로 회원 찾기**: 이메일로 회원을 못 찾으면 곧바로 실패를 돌려주고 찾았을 때만 `matches`를 부르면, 없는 이메일의 응답이 BCrypt 한 번만큼 빠르다. 오류 메시지를 똑같이 맞춰도 이 시간 차이로 가입 여부가 드러난다. 회원이 없을 때도 미리 만들어 둔 가짜 해시로 `matches`를 한 번 돌리면 차이가 사라진다. 스프링의 `DaoAuthenticationProvider`를 거치면 이 처리가 들어 있지만, 왜이코드처럼 로그인 서비스를 직접 짠 구조에서는 직접 넣어야 한다.
- **유출된 비밀번호**: BCrypt는 `password123`도 똑같이 성실하게 해시할 뿐, 그 값이 약한지는 따지지 않는다. 스프링 시큐리티의 `CompromisedPasswordChecker`(구현체 `HaveIBeenPwnedRestApiPasswordChecker`)는 비밀번호가 공개된 유출 목록에 있는지 확인해 준다. 빈으로 두면 `DaoAuthenticationProvider`는 로그인 때 알아서 쓰지만, 가입·비밀번호 변경 API에서는 직접 호출해야 한다.

## example

```java
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

public class PasswordHashTour {

    static final PasswordEncoder BCRYPT = new BCryptPasswordEncoder(); // 비용 10
    // 회원이 없을 때 시간을 맞추려고 쓰는 가짜 해시
    static final String DUMMY_HASH = BCRYPT.encode("no-such-member");

    static boolean checkLogin(String storedHashOrNull, String rawPassword) {
        String hash = storedHashOrNull != null ? storedHashOrNull : DUMMY_HASH;
        boolean matched = BCRYPT.matches(rawPassword, hash); // 회원이 없어도 한 번은 계산한다
        return storedHashOrNull != null && matched;
    }

    public static void main(String[] args) {
        String first = BCRYPT.encode("quiz-master-77");
        String second = BCRYPT.encode("quiz-master-77");
        System.out.println(first.length());                // 60
        System.out.println(first.startsWith("$2a$10$"));   // true
        System.out.println(first.equals(second));          // false: 솔트가 매번 다르다
        System.out.println(checkLogin(second, "quiz-master-77")); // true
        System.out.println(checkLogin(second, "quiz-master-78")); // false
        System.out.println(checkLogin(null, "quiz-master-77"));   // false

        // 접두어 방식으로 옮겨 갈 때: 접두어 없는 옛 해시도 BCrypt로 읽게 한다
        DelegatingPasswordEncoder delegating =
                (DelegatingPasswordEncoder) PasswordEncoderFactories.createDelegatingPasswordEncoder();
        delegating.setDefaultPasswordEncoderForMatches(BCRYPT);
        System.out.println(delegating.encode("quiz-master-77").startsWith("{bcrypt}")); // true
        System.out.println(delegating.matches("quiz-master-77", first));                // true
    }
}
```

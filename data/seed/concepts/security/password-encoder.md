---
name: 비밀번호 해싱 (PasswordEncoder)
category: security
difficulty: BEGINNER
reference: https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html
---

## summary

비밀번호는 원문이나 되돌릴 수 있는 암호문으로 저장하지 않고, BCrypt 같은 느린 단방향 해시로 저장한다. 로그인 시에는 입력값을 같은 방식으로 비교한다.

## body

## 핵심
- `PasswordEncoder.encode()`로 저장하고 `matches(원문, 해시)`로 비교한다. 해시를 다시 원문으로 바꾸지 않는다.
- BCrypt는 매번 다른 salt를 섞으므로 같은 비밀번호도 해시값이 다르다. 그래서 문자열 `equals`로 비교하면 안 된다.
- 일부러 느리게 만들어 무차별 대입 공격 비용을 높인다.

## 주의
- MD5·SHA-256 한 번 적용은 너무 빨라서 비밀번호 저장에 부적합하다.
- 로그·응답·예외 메시지에 비밀번호가 찍히지 않게 한다.

## summary-beginner

비밀번호를 그대로 적어 두지 않고, 다시는 원래대로 되돌릴 수 없게 갈아서 저장하는 방법이에요. 로그인할 때는 입력한 비밀번호도 똑같이 갈아 본 뒤 결과가 맞는지 비교해요.

## summary-junior

`PasswordEncoder`는 비밀번호를 단방향으로 변환한다. 가입 때 `encode(raw)`로 저장하고, 로그인 때 `matches(raw, encoded)`로 비교한다. 기본 구성은 `PasswordEncoderFactories.createDelegatingPasswordEncoder()`다.

## summary-senior

스프링 시큐리티는 일부러 느린 적응형 단방향 함수를 쓰고, `{id}` 접두어로 알고리즘을 기록해 나중에 알고리즘을 바꿀 수 있게 했다. 대신 인증마다 CPU 비용을 치르고, 그 비용 차이가 정보 누출로 이어지지 않게 설계해야 한다.

## body-beginner

믹서기에 과일을 갈면 다시 원래 사과로 되돌릴 수 없죠. 그래도 같은 사과를 같은 방법으로 갈면 비슷한 주스가 나오는지 비교해 볼 수는 있어요. 비밀번호 해싱이 그런 거예요. 서버는 갈아 둔 결과만 보관하고, 원래 비밀번호는 저장하지 않아요.

## 용어
- **해시**: 값을 일정한 규칙으로 바꾼 결과예요. 원래 값으로 되돌리기 어렵게 만들어요.
- **단방향**: 바꾸기는 쉽지만 되돌리기는 사실상 불가능하다는 뜻이에요.
- **솔트(salt)**: 해시할 때 섞는 무작위 값이에요. 같은 비밀번호라도 결과가 달라지게 해요.
- **레인보우 테이블**: 공격자가 미리 많은 비밀번호의 해시를 계산해 둔 거대한 표예요.

회원가입과 로그인 기능을 만들면 반드시 쓰게 돼요. AI가 만든 코드에서 비밀번호를 그대로 DB에 넣거나 `equals`로 비교하고 있다면 꼭 고쳐야 할 부분이에요.

## body-junior

## 핵심
- `PasswordEncoder`는 단방향 변환이라, DB 접속 정보처럼 원래 값으로 되돌려야 하는 자격 증명 저장에는 맞지 않는다. 사용자가 입력한 비밀번호와 비교할 값을 저장하는 용도다.
- `DelegatingPasswordEncoder`는 저장값 앞에 `{bcrypt}` 같은 `{id}`를 붙인다. 생성자에 넘긴 `idForEncode`가 새로 저장할 때 쓸 인코더를 정한다.
- BCrypt는 솔트 생성이 내장되어 있어 레인보우 테이블 공격에 강하다. `new BCryptPasswordEncoder(16)`처럼 강도를 정할 수 있다.
- Argon2·PBKDF2·SCrypt 인코더도 `defaultsForSpringSecurity_v5_8()` 같은 기본값 메서드로 만들 수 있다.

## 순서
1. 가입 요청이 오면 `encode`가 `idForEncode` 인코더로 해시를 만들고 `{bcrypt}...` 형태로 돌려준다.
2. 이 문자열 전체를 DB에 저장한다.
3. 로그인 때 `matches(입력값, 저장값)`을 부르면 저장값의 `{id}`를 읽어 맞는 인코더에 비교를 맡긴다.

접두어를 저장값에 함께 두기 때문에 비교 단계에서 어떤 알고리즘으로 만든 해시인지 따로 기억할 필요가 없다.

## 주의
- 접두어가 없거나 등록되지 않은 id(null 포함)면 `matches`가 `IllegalArgumentException`을 던진다. 메시지는 아래처럼 나온다. 기존 해시를 옮길 때 자주 만난다.

```text
There is no PasswordEncoder mapped for the id "null"
```

## body-senior

## 설계 의도
과거에는 SHA-256 같은 단방향 해시로 저장했지만 공격자는 레인보우 테이블로 대응했다. 그래서 일부러 CPU를 많이 쓰는 적응형 함수를 쓴다. `DelegatingPasswordEncoder`는 알고리즘 기록을 저장값에 넣어, 새 비밀번호는 새 알고리즘으로 저장하면서 기존 해시도 계속 검증하게 해 준다.

## 다른 선택지
- 접두어 없는 기존 해시를 받아야 하면 `setDefaultPasswordEncoderForMatches(...)`로 id가 없을 때 쓸 인코더를 정한다.
- Password4j 기반 인코더(`BcryptPassword4jPasswordEncoder`, `Argon2Password4jPasswordEncoder` 등)는 `BcryptFunction.getInstance(12)`처럼 함수 객체로 파라미터를 직접 준다.
- 인코더 맵에는 `noop`·`sha256` 같은 항목도 있지만, 기존 데이터 호환용으로 보고 새 저장에는 쓰지 않는 편이 안전하다.

## 위험
`matches` 한 번은 일정한 시간이 걸리도록 만들어졌다. 그런데 호출하는 코드가 "사용자가 없으면 `matches`를 건너뛰는" 식이면, 느린 해시 때문에 응답 시간 차이가 생겨 공격자가 존재하는 사용자 이름을 가려낼 수 있다(사용자 이름 열거 공격). `DaoAuthenticationProvider`는 사용자가 없어도 더미 해시로 `matches`를 불러 이 차이를 없앤다. 로그인 로직을 직접 짤 때도 같은 원칙을 지킨다.

## example

```java
@Service
public class AuthService {
    private final PasswordEncoder passwordEncoder;

    public void signup(SignupRequest req) {
        String hash = passwordEncoder.encode(req.password());
        userMapper.insert(req.email(), hash, req.nickname());
    }

    public User login(String email, String rawPassword) {
        User user = userMapper.findByEmail(email);
        if (user == null || !passwordEncoder.matches(rawPassword, user.passwordHash())) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        return user;
    }
}
```

---
name: 매개변수 테스트로 경계값·동등 분할 (@ParameterizedTest)
category: java
difficulty: JUNIOR
reference: https://docs.junit.org/current/writing-tests/parameterized-classes-and-tests.html
ncs: 2001040314_21v5, 2001040312_21v5, 2001020227_23v6
prereq: JUnit 테스트 기본 (@Test·@BeforeEach·단언)
---

## summary

`@ParameterizedTest`는 테스트 메서드 하나를 여러 입력으로 반복 실행한다. 동등 분할로 입력을 묶어 대표값을 고르고, 경계값 분석으로 경계 바로 안팎 값을 더하면 적은 테스트로 규칙을 빠짐없이 확인할 수 있다.

## body

## 핵심
- 동등 분할: 프로그램이 같은 방식으로 처리할 입력을 한 클래스로 묶고, 유효 클래스와 무효 클래스마다 대표값을 하나씩 고른다. 닉네임 2~20자 규칙이면 "2~20자"는 유효, "2자 미만"·"20자 초과"·"null·빈 문자열"은 무효 클래스다.
- 경계값 분석: 비교 연산자를 잘못 쓰는 실수는 경계에서 드러나므로 최솟값-1, 최솟값, 최댓값, 최댓값+1을 넣는다. 페이지 크기 1~100 규칙이면 0, 1, 100, 101이다.
- JUnit에서는 `junit-jupiter-params` 모듈의 `@ParameterizedTest`에 인자 소스를 하나 이상 붙인다. 호출마다 결과가 따로 보고된다.
- 인자 소스: `@ValueSource`(리터럴 배열, 인자 하나), `@CsvSource`(줄마다 인자 여러 개, 입력과 기대값을 한 줄에), `@MethodSource`(팩터리 메서드가 `Stream<Arguments>` 등을 돌려줌), `@NullAndEmptySource`(null 하나와 빈 값 하나).
- `name` 속성에 `{index}`·`{0}`·`{arguments}`를 넣어 호출마다 표시 이름을 정한다.

## 주의
- `@ValueSource`로는 null을 넣을 수 없다. `@NullSource`나 `@NullAndEmptySource`를 함께 붙이고, 이때 매개변수는 원시 타입이면 안 된다.
- `@CsvSource`에서 따옴표 없이 비운 값은 null이 되고, `''`는 빈 문자열이 된다.
- 대표값만 넣고 경계를 빼거나, 경계만 넣고 무효 클래스를 빼면 설계가 반쪽이 된다. 클래스와 경계를 표로 먼저 적고 코드로 옮기기를 권한다.

## summary-beginner

같은 시험 문제를 숫자만 바꿔 여러 번 풀게 하는 방법이에요. 닉네임이 2~20자인지 볼 때 1자·2자·20자·21자처럼 경계 바로 안팎의 값을 한 번에 넣어 확인해요.

## summary-junior

입력을 유효·무효 클래스로 나눠 대표값을 고르고(동등 분할), 경계의 min-1·min·max·max+1을 더한다(경계값 분석). 이 값들을 `@ValueSource`·`@CsvSource`·`@MethodSource`·`@NullAndEmptySource`로 `@ParameterizedTest`에 넣고, `name`에 `{0}`을 넣어 실패한 입력이 이름에 보이게 한다.

## summary-senior

매개변수 테스트는 "어떤 값을 고를지"(설계)와 "어떻게 반복할지"(코드)를 나눈다. 값 목록이 곧 설계 기록이 되어 리뷰에서 빠진 클래스·경계를 찾기 쉽지만, 기대값을 테스트 안에서 계산하기 시작하면 구현을 되풀이하는 테스트가 된다.

## body-beginner

놀이기구 앞에 "키 120cm 이상 140cm 이하"라는 안내판이 있다고 해 볼게요. 직원이 아주 큰 사람과 아주 작은 사람만 확인해 보면 규칙이 맞게 적용되는지 알 수 없어요. 119cm, 120cm, 140cm, 141cm처럼 딱 경계에 선 사람을 세워 봐야 "이상"과 "초과"를 헷갈렸는지 드러나요.

테스트도 같아요. 왜이코드 닉네임이 2~20자여야 한다면 1자, 2자, 20자, 21자를 넣어 봐요. 그리고 "정상 길이", "너무 짧음", "너무 긺", "아무것도 안 적음"처럼 묶음마다 하나씩 대표 값을 골라요. 이렇게 고른 값을 테스트 메서드 하나에 차례로 넣어 주는 기능이 `@ParameterizedTest`예요.

## 용어
- 매개변수 테스트: 같은 테스트 메서드를 입력만 바꿔 여러 번 실행하는 테스트예요.
- 동등 분할: 똑같이 처리될 입력끼리 한 묶음으로 나누고, 묶음마다 하나만 골라 시험하는 방법이에요.
- 경계값 분석: 허용 범위의 끝과 그 바로 바깥 값을 골라 시험하는 방법이에요.
- 인자 소스: 테스트에 넣을 값 목록을 알려 주는 어노테이션이에요. `@ValueSource`, `@CsvSource`가 그 예예요.
- 표시 이름: 테스트 결과 화면에 보이는 이름이에요. `{0}`을 넣으면 그 회차에 쓴 값이 보여요.

## 언제 보게 되나요
- 입력 검증 코드의 테스트를 만들어 달라고 하면 `@ParameterizedTest` 아래에 `"1, false"` 같은 줄이 나열된 코드를 보게 돼요.
- 테스트 결과 화면에 같은 메서드 이름 아래로 `[1]`, `[2]`처럼 회차가 여러 줄 나오면 매개변수 테스트예요.

값을 많이 넣는 것보다 "묶음마다 하나, 경계마다 안팎 하나"를 빠짐없이 넣는 것이 중요해요.

## body-junior

## 핵심
- `@ValueSource`는 `ints`·`longs`·`strings` 같은 속성으로 원시 타입, `String`, `Class` 값 배열을 준다. 인자가 하나인 메서드에만 쓴다.
- `@CsvSource`는 문자열 한 개가 한 회차다. 기본 구분자는 쉼표이고 따옴표 문자는 작은따옴표다. `"20, true"`처럼 쓰면 문자열 `20`이 `int`로, `true`가 `boolean`으로 암묵 변환된다.
- `@MethodSource("pageSizes")`는 같은 클래스의 static 팩터리 메서드를 부른다. 클래스에 `@TestInstance(Lifecycle.PER_CLASS)`를 붙였을 때만 static이 아니어도 된다. 이름을 비우면 테스트 메서드와 같은 이름의 메서드를 찾는다.
- `@NullAndEmptySource`는 null과 빈 값을 한 번씩 준다. 빈 값은 `String`, 컬렉션·`Map`, 배열 같은 타입에서만 만들어진다.
- `name`은 `MessageFormat` 패턴이다. `{index}`는 1부터 세는 회차, `{0}`은 첫 인자, `{arguments}`는 인자 전체다. 작은따옴표를 쓰려면 두 번 겹쳐 쓴다. JUnit 6부터 문자열 인자는 표시 이름에서 따옴표로 감싸 보인다.

## 순서
1. 규칙을 한 줄로 적는다 (닉네임은 앞뒤 공백을 뺀 길이 2~20자).
2. 유효·무효 클래스를 나누고 클래스마다 대표값을 하나씩 고른다.
3. 경계마다 min-1·min·max·max+1을 고른다.
4. 기대값이 하나뿐인 묶음은 `@ValueSource`, 입력과 기대값 쌍은 `@CsvSource`, 객체나 계산된 값이 필요하면 `@MethodSource`에 담는다.
5. `name`에 입력을 넣어 실패한 회차를 바로 알아보게 한다.
값을 먼저 고르고 소스를 나중에 정해야 "쓰기 편한 소스"에 맞춰 값이 빠지는 일을 막는다.

## 주의
- 페이지 요청처럼 Bean Validation(`@Min`·`@Max`)으로 막는 규칙은 검증 결과를 보는 테스트와 컨트롤러 400 응답을 보는 테스트가 따로 필요할 수 있다. 매개변수 테스트는 경계값을 넣는 도구일 뿐, 검증이 어디서 일어나는지는 바꾸지 않는다.
- `@CsvSource`에서 null을 원시 타입 매개변수로 변환하면 `ArgumentConversionException`이 난다. 기대값이 null일 수 있으면 래퍼 타입을 쓴다.
- 경계 상수(20, 100)가 바뀌면 테스트 값도 같이 바꿔야 한다. 상수를 테스트에서 참조해 `MAX + 1`처럼 쓰는 방법도 있다.

## body-senior

## 설계 의도
- 값 목록을 어노테이션이나 팩터리 메서드로 빼서 테스트 로직과 테스트 데이터를 분리한다. 경계를 하나 추가할 때 메서드를 복사하지 않고 줄 하나만 더한다.
- 회차마다 결과를 따로 보고하므로 "21자에서만 실패"처럼 어느 경계가 깨졌는지 한눈에 보인다. 반복문 안에서 단언하면 첫 실패에서 멈추고 나머지 값의 결과를 잃는다.

## 다른 선택지
- 입력만 다르고 준비·단언이 같으면 매개변수 테스트, 준비 과정이나 단언이 달라지면 이름이 다른 `@Test` 메서드로 나누는 편이 읽기 쉽다.
- `@CsvSource`는 값이 문자열로 표현될 때, `@MethodSource`는 DTO나 컬렉션을 넘기거나 같은 값 목록을 여러 테스트가 공유할 때 고른다.
- 클래스 전체의 테스트를 같은 인자 묶음으로 돌리려면 `@ParameterizedClass`도 있다. 테스트마다 값이 다르면 메서드 단위가 단순하다.

## 위험
- 기대값을 테스트 안에서 구현과 같은 식(`size >= 1 && size <= 100`)으로 계산하면 구현이 틀려도 같이 틀린다. 기대값은 리터럴로 적기를 권한다.
- 값의 조합을 모두 넣으면 회차 수가 곱으로 늘어난다. 독립인 입력은 클래스·경계별로 따로 시험하고, 서로 영향을 주는 입력만 조합한다.

## example

```java
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class SignupRules {                                   // 예시용 규칙
    static boolean validNickname(String nickname) {   // 공백 제외 2~20자
        if (nickname == null) return false;
        int length = nickname.strip().length();
        return length >= 2 && length <= 20;
    }
    static boolean validPageSize(int size) {          // 1~100
        return size >= 1 && size <= 100;
    }
}

class SignupRulesTest {

    @ParameterizedTest(name = "[{index}] 유효 대표값 {0}")  // 동등 분할: 유효 클래스
    @ValueSource(strings = {"카드왕", "waycode_learner"})
    void acceptsValidNickname(String nickname) {
        assertTrue(SignupRules.validNickname(nickname));
    }

    @ParameterizedTest                                     // 무효 클래스: null·빈 값·공백만
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsBlankNickname(String nickname) {
        assertFalse(SignupRules.validNickname(nickname));
    }

    @ParameterizedTest(name = "길이 {0} -> {1}")            // 경계값: min-1, min, max, max+1
    @CsvSource({"1, false", "2, true", "20, true", "21, false"})
    void nicknameLengthBoundary(int length, boolean expected) {
        assertEquals(expected, SignupRules.validNickname("가".repeat(length)));
    }

    @ParameterizedTest(name = "{arguments}")
    @MethodSource("pageSizes")
    void pageSizeBoundary(int size, boolean expected) {
        assertEquals(expected, SignupRules.validPageSize(size));
    }

    static Stream<Arguments> pageSizes() {                 // 기대값은 리터럴로
        return Stream.of(arguments(0, false), arguments(1, true),
                arguments(100, true), arguments(101, false));
    }
}
```

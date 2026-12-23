---
name: JUnit 테스트 기본 (@Test·@BeforeEach·단언)
category: java
difficulty: BEGINNER
reference: https://docs.junit.org/current/writing-tests/test-classes-and-methods.html
ncs: 2001020231_23v5, 2001020211_23v6, 2001040314_21v5, 2001040315_21v5, 2001020227_23v6
---

## summary

JUnit(Jupiter) 테스트 클래스는 `@Test` 메서드와 `@BeforeEach`·`@AfterEach` 같은 생명주기 메서드로 이루어진다. 이 메서드들은 public일 필요가 없지만 private이면 안 되고 값을 반환하지 않는다.

## body

## 핵심
- `@Test`가 붙은 메서드가 테스트 메서드이고, `@BeforeAll`·`@BeforeEach`·`@AfterEach`·`@AfterAll`이 붙은 메서드가 생명주기 메서드다.
- 테스트 메서드와 생명주기 메서드는 abstract이면 안 되고 값을 반환하지 않는다. 값을 반환해야 하는 `@TestFactory` 메서드만 예외다.
- 테스트 클래스·테스트 메서드·생명주기 메서드는 public일 필요가 없지만 private이면 안 된다.
- 이 메서드들은 그 클래스에 직접 선언해도 되고, 상위 클래스나 인터페이스에서 물려받아도 된다.

## 주의
- 특별한 이유가 없으면 `public`을 빼고 package-private으로 두기를 권한다.
- 문서의 표준 테스트 클래스 예제에서 `@BeforeAll`·`@AfterAll` 메서드는 static으로 선언되어 있다. 이 모양을 따르기를 권한다.
- 결과 확인은 보통 `assertEquals(기대값, 실제값)`처럼 기대값을 앞에 두는 편이 실패 메시지를 읽기 쉽다.

## summary-beginner

JUnit은 내가 만든 코드가 맞게 동작하는지 대신 확인해 주는 채점기예요. 확인할 내용을 `@Test` 메서드에 적고, 매번 필요한 준비는 `@BeforeEach` 메서드에 적어요.

## summary-junior

`@Test` 메서드와 `@BeforeAll`·`@BeforeEach`·`@AfterEach`·`@AfterAll` 생명주기 메서드는 private·abstract가 아니어야 하고 값을 반환하지 않는다(`@TestFactory`만 예외). 상위 클래스·인터페이스에서 물려받은 메서드도 실행된다.

## summary-senior

JUnit은 테스트 클래스와 메서드에 public을 요구하지 않는다. 대신 상위 클래스에서 물려받은 테스트·필드도 하위 클래스에 적용되므로 상속 구조가 실행 범위를 넓힌다는 점을 감안해야 한다.

## body-beginner

시험지를 채점하는 선생님을 떠올려 보세요. 정답표가 있으면 답안지가 몇 장이든 빠르게 채점할 수 있어요. 테스트 코드는 이 정답표예요. 확인할 내용 하나를 `@Test` 메서드 하나에 적어 두면 JUnit이 실행해 보고 성공인지 실패인지 알려 줘요.

채점 전에 매번 책상을 정리하듯, 테스트마다 필요한 준비는 `@BeforeEach` 메서드에, 정리는 `@AfterEach` 메서드에 적어요. 테스트 메서드는 `void`로 만들고 `public`은 붙이지 않아도 돼요. 단 `private`으로 만들면 안 돼요.

## 용어
- 테스트 메서드: `@Test`가 붙은 메서드예요. 하나가 확인 항목 하나예요.
- 생명주기 메서드: `@BeforeEach`·`@AfterEach`처럼 테스트 앞뒤에 준비·정리를 맡는 메서드예요.
- 단언(assertion): `assertEquals`처럼 "이 값이어야 한다"고 확인하는 문장이에요.
- void: 돌려주는 값이 없다는 뜻이에요.
- public·private: 다른 곳에서 볼 수 있는지 정하는 표시(접근 제어자)예요. public은 모두에게 열려 있고 private은 그 클래스 안에서만 보여요.
- package-private: 접근 제어자를 아무것도 붙이지 않은 상태예요.

## 언제 보게 되나
- 프로젝트의 `src/test/java` 폴더에서 `@Test`가 붙은 클래스를 보게 돼요.

## body-junior

## 핵심
- 테스트 메서드와 생명주기 메서드는 abstract가 아니어야 하고 값을 반환하지 않는다. `@TestFactory`만 값을 반환해야 한다.
- 접근 제어: 클래스와 메서드는 public이 아니어도 되지만 private이면 안 된다. 다른 패키지의 클래스가 이 테스트 클래스를 상속하거나 모듈 경로에서 테스트하는 등 기술적인 이유가 있을 때만 public을 붙이기를 권한다.
- `@Disabled("이유")`를 붙인 테스트는 건너뛴다. `assumeTrue(조건)`의 조건이 거짓이면 그 테스트는 실패가 아니라 중단(aborted)으로 끝나고 뒤의 코드는 실행되지 않는다.
- `assertThrows(예외.class, () -> 코드)`로 코드가 그 예외를 던지는지 확인한다.

## 순서
- `@BeforeAll`(static) → 테스트마다 [`@BeforeEach` → `@Test` → `@AfterEach`] → `@AfterAll`(static) 순으로 놓는 것이 표준 테스트 클래스의 모양이다.
- 준비를 `@BeforeEach`에 모아 두면 각 테스트가 다른 테스트에 기대지 않고 같은 출발점에서 시작하게 만들기 쉽다.

## 주의
- 테스트 메서드에서 값을 반환하도록 선언하지 않는다. 결과는 반환 대신 단언으로 확인한다.
- 상위 클래스의 `@Test` 메서드는 하위 클래스가 재정의하지 않는 한 하위 클래스에서도 실행된다. 공통 테스트를 상위 클래스에 둘 때 이 점을 확인한다.

## body-senior

JUnit은 테스트 클래스·테스트 메서드·생명주기 메서드에 public을 요구하지 않고 private만 막는다. 그래서 테스트 코드에서 불필요한 `public`을 걷어 낼 수 있고, 문서도 기술적인 이유가 없으면 public을 생략하기를 권한다. public이 필요한 경우는 다른 패키지에서 이 테스트 클래스를 상속하거나 자바 모듈 시스템의 모듈 경로에서 테스트할 때다.

상속은 편리함과 위험을 함께 준다. 테스트 클래스의 필드와 테스트·생명주기 메서드는 상속되므로, 상위 클래스의 `@TempDir` 필드나 `@Test` 메서드는 하위 클래스에서도 항상 적용된다. 특히 다른 패키지에 있는 상위 클래스의 package-private `@Test` 메서드는 하위 클래스가 재정의할 수 없으므로 하위 클래스에서 항상 적용된다. 공통 테스트를 상위 클래스로 뽑을 때는 접근 제어자로 재정의 가능 여부를 정해 두기를 권한다.

작성 형태도 고를 수 있다. 상태가 필요 없는 테스트 클래스는 자바 record로 쓸 수 있다. Kotlin에서는 static 생명주기 메서드를 `companion object`에 `@JvmStatic`으로 두고, `suspend` 테스트는 JUnit이 `runBlocking`으로 실행한다. 지연을 건너뛰거나 가상 시간을 다뤄야 하면 일반 `@Test` 안에서 `kotlinx-coroutines-test`의 `runTest`를 쓰는 편이 낫다.

## example

```java
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class CartTest {                          // public 없이 package-private

    private List<Integer> cart;

    @BeforeAll
    static void initAll() {               // 표준 예제처럼 static
        System.out.println("전체 시작");
    }

    @BeforeEach
    void init() {                         // 테스트마다 같은 출발점
        cart = new ArrayList<>();
        cart.add(1000);
    }

    @Test
    void addItem() {                      // void, private 아님
        cart.add(2500);
        int total = cart.stream().mapToInt(Integer::intValue).sum();
        assertEquals(3500, total);        // (기대값, 실제값)
    }

    @Test
    void outOfRange() {
        assertThrows(IndexOutOfBoundsException.class, () -> cart.get(5));
    }

    @Test
    void onlyOnCi() {
        assumeTrue(System.getenv("CI") != null); // 거짓이면 실패가 아니라 중단
        assertEquals(1, cart.size());
    }

    @Test
    @Disabled("할인 규칙 확정 전")
    void discount() { }

    @AfterEach
    void tearDown() {
        cart.clear();
    }

    @AfterAll
    static void tearDownAll() {
        System.out.println("전체 끝");
    }
}
```

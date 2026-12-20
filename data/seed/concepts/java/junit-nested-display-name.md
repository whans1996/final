---
name: JUnit 테스트 구조화 (@Nested·@DisplayName·Given-When-Then)
category: java
difficulty: JUNIOR
reference: https://docs.junit.org/current/user-guide/
prereq: JUnit 테스트 기본 (@Test·@BeforeEach·단언)
---

## summary

`@Nested`는 테스트 클래스 안에 상황별 안쪽 클래스를 두는 JUnit 기능이고, `@DisplayName`은 테스트 이름을 읽기 좋은 글로 보여 준다. 준비(Given)·실행(When)·확인(Then)으로 나눠 쓰면 테스트가 요구사항 문서처럼 읽힌다.

## body

## 핵심
- `@Nested` 클래스는 바깥 테스트 클래스의 안쪽(비정적) 클래스다. 상황(예: "로그인한 경우", "비어 있는 경우")별로 묶고, 바깥의 `@BeforeEach`가 먼저 실행된 뒤 안쪽 준비가 이어진다.
- `@DisplayName("글")`은 클래스·메서드에 붙여 보고서와 IDE 결과에 쓰는 이름을 바꾼다. 한글 문장도 쓸 수 있다.
- 한 테스트는 준비(Given) → 실행(When) → 확인(Then) 순서로 쓰고, 하나의 행동을 확인하게 한다.
- 메서드 이름은 짧게 두고 설명은 `@DisplayName`에 쓰는 방식이 흔하다.

## 주의
- `@Nested`는 정적 중첩 클래스가 아니라 안쪽 클래스여야 한다. 정적으로 선언하면 실행되지 않는다.
- 중첩이 깊어지면 오히려 읽기 어렵다. 두 단계 정도로 둔다.
- `@DisplayName`을 길게 써도 테스트가 여러 가지를 한꺼번에 확인하면 실패 원인을 찾기 어렵다.

## diagram

flowchart TD
  A[CartTest] --> B[@Nested 빈 장바구니]
  A --> C[@Nested 상품이 있는 장바구니]
  B --> B1[합계는 0원]
  C --> C1[합계는 가격 합]
  C --> C2[수량 변경 반영]

## practice

- 클래스 하나에 테스트가 열 개를 넘으면 상황별 `@Nested`로 나눈다.
- 리포트에 보이는 문장이 요구사항을 설명하게 `@DisplayName`을 쓴다.
- 테스트 본문에 `// given`, `// when`, `// then` 주석으로 구역을 나눠 리뷰를 쉽게 한다.
- AI가 만든 테스트가 한 메서드에서 여러 행동을 확인하면 쪼개 달라고 요청한다.

## interview

- **Q. `@Nested`를 왜 쓰나요?**
  - 상황별로 테스트를 묶어 구조를 드러내고, 상황별 공통 준비를 그 안에 모아 중복을 줄인다.
- **Q. `@DisplayName`의 장점은?**
  - 메서드 이름 제약 없이 읽기 좋은 설명을 결과 화면에 보여 준다.
- **Q. Given-When-Then이란?**
  - 준비·실행·확인으로 테스트를 나누는 방식이다. 무엇을 하고 무엇을 기대하는지 분명해진다.

## summary-beginner

`@Nested`는 서랍 안의 칸막이, `@DisplayName`은 서랍에 붙인 이름표예요. 테스트가 많아져도 어느 상황의 어떤 확인인지 쉽게 찾을 수 있어요.

## summary-junior

상황별로 `@Nested` 클래스에 묶고, 읽기 좋은 이름은 `@DisplayName`으로 붙인다. 테스트는 Given-When-Then 순서에 한 가지 행동만 확인한다. 중첩은 두 단계 안으로 둔다.

## summary-senior

테스트 구조는 요구사항의 지도다. 상황별 중첩으로 공통 준비의 범위를 제한하고 이름으로 의도를 드러내면 실패 보고서만 읽어도 무엇이 깨졌는지 알 수 있다. 과한 중첩과 거대한 준비 블록은 피한다.

## body-beginner

도서관을 떠올려 보세요. 책이 "소설", "과학" 칸으로 나뉘어 있으면 찾기 쉽죠. `@Nested`가 테스트를 상황별 칸으로 나눠요. `@DisplayName`은 책등에 붙인 이름표고요.

테스트 한 개는 세 단계로 써요. 재료를 준비하고(Given), 실행하고(When), 결과를 확인해요(Then).

## 용어
- **@Nested**: 테스트 안에 상황별 안쪽 클래스를 만드는 표시예요.
- **@DisplayName**: 결과 화면에 보일 이름이에요.
- **Given-When-Then**: 준비, 실행, 확인의 순서예요.
- **단언**: 결과가 맞는지 확인하는 문장이에요.

## 언제 보게 되나
- 테스트 결과 화면이 트리처럼 접히고 한글 문장이 보일 때 만나요.
- 테스트 클래스가 길어져서 정리하고 싶을 때 보게 돼요.

## body-junior

## 예제로 보는 쓰임
1. 바깥 `CartTest`는 테스트할 장바구니 `Cart`를 둔다. 바깥 `@BeforeEach`가 빈 장바구니를 만든다.
2. `@Nested class WhenEmpty`는 "빈 장바구니" 상황이다. 합계가 0이어야 한다.
3. `@Nested class WithItems`는 안쪽 `@BeforeEach`에서 상품을 담는다. 바깥 준비가 먼저 돈 뒤 이 준비가 실행된다.
4. 각 테스트는 given·when·then 주석으로 구역을 나눈다.
5. 예제에는 외부 라이브러리 없이 JUnit만 쓴다.

## 주의
- 안쪽 클래스에서 바깥 필드를 쓸 수 있지만, 테스트끼리 상태를 공유하게 되므로 각 테스트 전에 새로 만드는 `@BeforeEach`를 쓴다.
- `@Nested` 클래스에 정적 멤버를 두는 것은 JUnit 버전에 따라 제한이 있다. 단순하게 유지한다.

## body-senior

## 상황이 준비를 소유한다
상황별 중첩의 이점은 공통 준비가 그 상황에만 적용된다는 점이다. 거대한 단일 `@BeforeEach`가 모든 테스트의 사전 조건을 한꺼번에 만들면 어떤 테스트가 무엇에 기대는지 보이지 않는다. 상황 클래스가 준비를 소유하게 하면 테스트가 자기 설명적이 된다.

## 보고서가 문서가 된다
`@DisplayName`을 요구사항 문장으로 쓰면 실패한 테스트 목록이 곧 깨진 요구사항 목록이다. 이름은 구현이 아니라 관찰 가능한 행동을 서술한다.

## 한계
중첩과 이름 규칙은 구조를 돕는 도구일 뿐이다. 한 테스트가 여러 행동을 확인하거나 준비가 지나치게 길면 설계(대상 클래스의 책임)를 의심한다.

## 피할 것
- 세 단계 이상의 깊은 중첩.
- 구현 용어로만 쓴 이름("calculate_test_1").

## example

```java
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Cart {
    private final List<Integer> prices = new ArrayList<>();
    void add(int price) { prices.add(price); }
    int total() { return prices.stream().mapToInt(Integer::intValue).sum(); }
}

@DisplayName("장바구니")
class CartTest {
    Cart cart;

    @BeforeEach
    void setUp() { cart = new Cart(); }

    @Nested
    @DisplayName("비어 있을 때")
    class WhenEmpty {
        @Test
        @DisplayName("합계는 0원이다")
        void totalIsZero() {
            // given: 빈 장바구니 (바깥 setUp)
            // when
            int total = cart.total();
            // then
            assertEquals(0, total);
        }
    }

    @Nested
    @DisplayName("상품이 담겨 있을 때")
    class WithItems {
        @BeforeEach
        void addItems() { cart.add(1000); cart.add(2500); }

        @Test
        @DisplayName("합계는 가격의 합이다")
        void totalIsSum() {
            // when
            int total = cart.total();
            // then
            assertEquals(3500, total);
        }
    }
}
```

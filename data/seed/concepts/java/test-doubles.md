---
name: 테스트 더블 (스텁·페이크·목)
category: java
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/testing/unit.html
prereq: JUnit 테스트 기본 (@Test·@BeforeEach·단언), 인터페이스와 다형성
---

## summary

테스트 더블은 테스트 대상이 기대는 진짜 협력 객체 대신 끼워 넣는 가짜 객체를 통틀어 부르는 말이다. 정해진 값을 돌려주는 스텁, 가볍게 동작하는 대용품인 페이크, 호출을 기록해 검증하는 목으로 나눈다.

## body

## 핵심
- 더블을 쓰는 이유는 느리거나(DB·네트워크) 매번 결과가 달라지거나(현재 시각·외부 API) 일부러 만들기 어려운 상황(장애)을 테스트에서 통제하기 위해서다.
- **스텁**은 미리 정한 값을 돌려준다. 대상이 그 값을 받고 어떻게 행동하는지 본다.
- **페이크**는 실제로 동작하는 가벼운 구현이다. 메모리에 저장하는 리포지토리가 대표적이다.
- **목**은 어떤 메서드가 어떤 인자로 몇 번 불렸는지 기록하고, 테스트가 그것을 검증한다. Mockito 같은 도구가 이런 객체를 만들어 준다.
- 협력 객체가 인터페이스 뒤에 있으면 생성자로 더블을 넣기 쉽다.

## 주의
- 목을 너무 많이 쓰면 구현 세부(어떤 메서드를 몇 번 불렀나)에 테스트가 묶여, 리팩터링만 해도 깨진다. 결과 값을 검증할 수 있으면 그쪽을 먼저 택한다.
- 더블이 진짜와 다르게 행동하면 테스트는 통과해도 실제로는 실패한다. 중요한 경계는 통합 테스트로 한 번 더 확인한다.
- 테스트 대상 자신을 목으로 바꾸지 않는다. 그러면 아무것도 검증하지 않는다.

## diagram

flowchart LR
  T[테스트] --> S[대상 서비스]
  S --> R{협력 객체}
  R -->|운영| D[(진짜 DB)]
  R -->|테스트| F[더블]
  F -.-> V[값·호출 확인]

## practice

- 외부 API·메일·결제 호출은 인터페이스로 감싸고, 테스트에서는 스텁이나 목으로 바꾼다.
- 리포지토리처럼 단순한 저장소는 메모리 페이크를 만들어 여러 테스트가 같이 쓴다.
- 스프링 테스트에서는 `@MockitoBean`으로 빈 하나만 목으로 바꿀 수 있다.
- 리뷰에서 목 호출 횟수만 검증하는 테스트를 보면 결과 값 검증으로 바꿀 수 있는지 먼저 묻는다.

## interview

- **Q. 스텁과 목의 차이는 무엇인가요?**
  - 스텁은 정해진 값을 돌려주는 쪽이고, 목은 호출 기록을 검증하는 쪽이다. 스텁은 입력을 통제하고 목은 출력(상호작용)을 확인한다.
- **Q. 페이크를 언제 쓰나요?**
  - 동작하는 가벼운 대용품이 필요할 때다. 메모리 리포지토리처럼 여러 테스트에서 상태를 읽고 쓰는 경우에 쓴다.
- **Q. 목을 많이 쓰면 왜 문제가 되나요?**
  - 구현 세부에 테스트가 묶여 리팩터링 때 의미 없이 깨지고, 진짜 협력 객체와의 불일치를 놓칠 수 있다.

## summary-beginner

테스트 더블은 영화 촬영의 대역 배우 같아요. 진짜 배우(진짜 DB·외부 서비스)가 없어도 연습할 수 있게 가짜를 세워 두는 거예요.

## summary-junior

스텁은 값을 돌려주고, 페이크는 가볍게 동작하며, 목은 호출을 기록해 검증한다. 협력 객체를 인터페이스 뒤에 두고 생성자로 주입하면 더블로 바꾸기 쉽다. 목은 꼭 필요한 경계에만 쓴다.

## summary-senior

더블은 테스트의 결정성과 속도를 사는 대가로 현실과의 거리를 만든다. 상태 검증이 가능하면 스텁·페이크로 결과를 보고, 목은 부수 효과가 유일한 출력일 때만 쓴다. 경계는 통합 테스트로 보완한다.

## body-beginner

영화에서 위험한 장면은 대역 배우가 대신 찍어요. 테스트도 비슷해요. 진짜 결제 서버를 부르면 돈이 나가니까, 결제 서버인 척하는 가짜를 대신 세워요.

가짜에도 종류가 있어요.
- **스텁**: 물어보면 늘 같은 답을 하는 가짜예요. "날씨는? 맑음"처럼요.
- **페이크**: 진짜처럼 조금 동작하는 가벼운 가짜예요. 메모리에 저장하는 보관함이 그래요.
- **목**: 누가 언제 무엇을 불렀는지 적어 두는 가짜예요. 나중에 "메일을 한 번 보냈나?"를 확인해요.

## 용어
- **협력 객체**: 테스트 대상이 일을 시키는 다른 객체예요.
- **스텁**: 정해진 답만 하는 가짜예요.
- **페이크**: 단순하게 동작하는 대용품이에요.
- **목**: 호출 기록을 남겨 검증하는 가짜예요.

## 언제 보게 되나
- 서비스 테스트에서 리포지토리나 외부 API를 대신할 때 만나요.
- AI가 만든 테스트에 `mock(...)`이 잔뜩 있을 때 보게 돼요.

## body-junior

## 예제로 보는 쓰임
1. `PaymentGateway`는 인터페이스다. 운영에서는 진짜 결제 서버를 부르고, 테스트에서는 더블로 바꾼다.
2. `StubGateway`는 항상 같은 결과를 돌려주는 스텁이다. 실패 응답이 왔을 때 `OrderService`가 어떻게 하는지 확인한다.
3. `SpyGateway`는 호출한 금액을 리스트에 기록하는 손으로 만든 목(스파이)이다. 호출 인자를 검증한다.
4. `InMemoryOrders`는 맵에 저장하는 페이크다. 저장하고 다시 읽는 흐름을 DB 없이 시험한다.
5. 같은 `OrderService`에 더블만 바꿔 끼우는 것은 생성자 주입 덕분이다.

## 주의
- Mockito 목은 호출하지 않은 메서드가 기본값(null·0)을 돌려준다. 의도치 않은 null이 테스트를 통과시킬 수 있다.
- 목에서 `verify`를 남발하면 구현이 바뀔 때마다 테스트도 고쳐야 한다.
- 시간·난수도 협력 객체다. `Clock` 같은 것을 주입받으면 더블로 고정할 수 있다.

## body-senior

## 상태 검증과 상호작용 검증
더블 선택은 무엇을 검증하느냐의 문제다. 결과 상태(반환값·저장된 내용)가 출력이면 스텁과 페이크로 충분하고, 부수 효과(메일 발송)가 유일한 출력이면 목으로 상호작용을 확인한다. 상태 검증 테스트가 리팩터링에 더 강하다.

## 경계에만 둔다
도메인 내부 객체끼리는 진짜를 쓰고, 프로세스 밖 경계(DB·네트워크·시계)에서만 더블을 쓴다. 내부 협력을 모두 목으로 바꾸면 설계가 바뀔 때 테스트가 전부 깨진다.

## 현실과의 간극
페이크가 진짜와 어긋나면 초록 테스트가 거짓 안심이 된다. 같은 계약 테스트를 진짜 구현과 페이크 양쪽에 돌리거나, 중요한 경로는 Testcontainers 같은 통합 테스트로 확인한다.

## 피할 것
- 대상 클래스의 일부 메서드만 부분 목으로 바꾸는 것은 대개 클래스가 너무 많은 일을 한다는 신호다.
- 목 설정이 테스트 본문보다 길면 설계를 의심한다.

## example

```java
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

interface PaymentGateway {
    boolean pay(long amount);
}

class OrderService {
    private final PaymentGateway gateway;
    private final Map<Integer, String> orders;
    private int nextId = 1;

    OrderService(PaymentGateway gateway, Map<Integer, String> orders) {
        this.gateway = gateway;
        this.orders = orders;
    }

    String place(long amount) {
        if (!gateway.pay(amount)) return "FAILED";
        orders.put(nextId++, "PAID:" + amount);
        return "PAID";
    }
}

class TestDoubleDemo {
    static class StubGateway implements PaymentGateway {   // 스텁: 정한 값만 돌려준다
        final boolean result;
        StubGateway(boolean result) { this.result = result; }
        public boolean pay(long amount) { return result; }
    }

    static class SpyGateway implements PaymentGateway {    // 손으로 만든 목: 호출을 기록한다
        final List<Long> calls = new ArrayList<>();
        public boolean pay(long amount) { calls.add(amount); return true; }
    }

    public static void main(String[] args) {
        Map<Integer, String> fake = new HashMap<>();       // 페이크: 메모리 저장소
        System.out.println(new OrderService(new StubGateway(false), fake).place(500)); // FAILED
        SpyGateway spy = new SpyGateway();
        System.out.println(new OrderService(spy, fake).place(700));                    // PAID
        System.out.println(spy.calls + " " + fake);        // [700] {1=PAID:700}
    }
}
```

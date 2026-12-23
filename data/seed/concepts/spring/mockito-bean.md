---
name: @MockitoBean으로 빈 바꿔치기
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/testing/annotations/integration-spring/annotation-mockitobean.html
ncs: 2001020211_23v6, 2001040313_21v5, 2001040315_21v5, 2001040321_21v5
prereq: 스프링 부트 테스트 (@SpringBootTest·@WebMvcTest), 의존성 주입 (DI)
---

## summary

`@MockitoBean`·`@MockitoSpyBean`은 테스트용 ApplicationContext 안의 빈을 Mockito 목이나 스파이로 바꿔 끼운다. 협력 빈의 대답을 정해 두고 대상 빈만 시험할 때 쓴다.

## body

## 핵심
- `@MockitoBean`은 컨텍스트의 빈을 Mockito 목으로, `@MockitoSpyBean`은 원래 빈을 감싼 스파이로 바꾼다.
- 필드나 생성자 파라미터에 붙이면 그 타입으로 바꿀 빈을 찾는다. 후보가 여럿이면 `@Qualifier`를 붙이고, 없으면 필드·파라미터 이름이 대신 쓰인다.
- `@MockitoBean`은 맞는 빈이 없으면 새로 만든다(REPLACE_OR_CREATE). `enforceOverride = true`면 있는 빈을 바꾸기만 한다.
- `@MockitoSpyBean`은 원래 빈의 초기 인스턴스를 잡아 스파이를 만들므로 후보 빈이 정확히 하나여야 한다.

## 주의
- `@MockitoBean`으로 바꾼 목은 컨테이너의 후처리를 건너뛰므로, 원래 빈이 `@Transactional`·`@Cacheable` 때문에 AOP 프록시로 감싸졌더라도 목은 감싸지지 않는다.
- 필드 이름을 포함한 한정자는 컨텍스트를 따로 만들지 판단하는 데 쓰인다. 여러 테스트 클래스에서 같은 빈을 바꾼다면 필드 이름을 맞춰 두기를 권한다.
- 프로토타입이나 스코프 빈을 목·스파이로 바꾸면 싱글턴으로 취급된다.
- 옛 글에서 스프링 부트의 `@MockBean`을 보면, 이 프로젝트에서는 같은 자리에 `@MockitoBean`을 쓰는 편이 좋다.

## summary-beginner

`@MockitoBean`은 연극에서 바쁜 배우 대신 대역을 세우는 것과 같아요. 테스트하는 동안 스프링이 들고 있는 진짜 부품 하나를 정해 둔 대답만 하는 가짜로 바꿔 줘요.

## summary-junior

`@MockitoBean`은 필드 타입(후보가 여럿이면 `@Qualifier`나 필드 이름)으로 컨텍스트의 빈을 찾아 Mockito 목으로 교체하고, `@MockitoSpyBean`은 원래 빈을 감싼 스파이로 교체한다.

## summary-senior

빈 교체를 컨텍스트 수준에서 해 주므로 대상 빈의 배선은 그대로 두고 협력자만 갈아 끼울 수 있다. 대신 교체 구성이 다르면 컨텍스트를 새로 만들어야 하고, 목은 AOP 프록시 밖에 놓인다.

## body-beginner

학교 연극 리허설에서 주인공 친구가 결석하면 다른 학생이 대본을 들고 대역을 서죠. 대역은 정해진 대사만 읽지만, 주인공은 그 덕분에 자기 장면을 연습할 수 있어요. `@MockitoBean`도 같아요. 내가 시험하고 싶은 서비스가 DB 조회 부품을 쓴다면, 그 부품을 정해 둔 값만 돌려주는 가짜로 바꿔 서비스만 따로 확인해요.

`@MockitoSpyBean`은 조금 달라요. 진짜 부품을 그대로 쓰면서, 어떤 메서드가 불렸는지 옆에서 기록하는 관찰자를 붙여요.

## 용어
- 빈(bean): 스프링이 만들어 들고 있다가 필요한 곳에 넣어 주는 객체예요.
- ApplicationContext: 빈들을 담아 관리하는 스프링의 상자예요.
- 목(mock): 진짜 대신 세우는 가짜 객체예요. 미리 정한 대답만 해요.
- 스파이(spy): 진짜 객체를 감싸서 호출을 기록하고, 원하면 일부 대답만 바꿀 수 있는 객체예요.
- Mockito: 자바에서 목과 스파이를 만드는 라이브러리예요.

## 언제 보게 되나요
서비스나 컨트롤러 테스트를 만들어 달라고 하면 테스트 클래스 필드에 `@MockitoBean`이 붙은 코드가 나올 수 있어요. 어떤 부품이 가짜인지 그 필드를 보면 알 수 있어요.

## body-junior

## 핵심
- 필드나 생성자 파라미터에 붙이면 타입으로 대상 빈을 찾는다. 후보가 여럿이면 `@Qualifier`, 없으면 필드·파라미터 이름이 한정자로 쓰인다. `@MockitoBean("service")`처럼 이름을 직접 줄 수도 있다.
- 클래스에 붙일 때는 `types` 속성으로 타입을 준다. 이름을 함께 주면 `types`에는 타입 하나만 둔다.
- 필드 접근 제한자에는 제약이 없다.

## 순서
1. 테스트 컨텍스트를 만들 때 `@MockitoBean` 필드에 맞는 빈을 찾는다. 있으면 목으로 바꾸고, 없으면 목을 새 빈으로 만든다.
2. `@MockitoSpyBean`은 원래 빈의 초기 인스턴스를 잡아 스파이로 감싼다. 원래 빈이 AOP 프록시 대상이면 프록시는 여전히 만들어지고 스파이를 감싼다.
3. 테스트 메서드에서 `given(...)`이나 `doReturn(...).when(spy)`로 대답을 정한 뒤 대상 빈을 부른다.

대답을 먼저 정하는 까닭은 대상 빈이 호출되는 순간 목이 그 대답을 돌려주기 때문이다. 문서 예제도 스파이의 대답은 `doReturn(...).when(spy)` 형태로 바꾼다.

## 주의
- `@MockitoSpyBean`은 후보 빈이 정확히 하나일 때만 쓸 수 있고, `@Scope(proxyMode = ScopedProxyMode.TARGET_CLASS)` 같은 스코프 프록시에는 쓸 수 없다.
- `FactoryBean`이 만드는 빈을 목으로 바꾸면 `FactoryBean` 자체가 아니라 그것이 만드는 객체 타입의 싱글턴 목이 들어간다.

## body-senior

## 설계 의도
빈 교체를 테스트 클래스의 선언으로 옮겨, 설정 파일을 따로 만들지 않고도 컨텍스트의 일부만 바꾼다. 교체 전략도 나뉜다. `@MockitoBean`은 없으면 만드는 REPLACE_OR_CREATE, `enforceOverride = true`면 반드시 있어야 하는 REPLACE, `@MockitoSpyBean`은 원래 빈을 감싸는 WRAP이다.

## 다른 선택지
- 같은 교체 구성을 여러 테스트에서 쓰려면 `@MockitoBean(types = {...})`를 메타 애너테이션으로 묶은 합성 애너테이션을 만든다.
- 진짜 동작은 두고 호출만 확인하거나 일부만 바꿀 때는 `@MockitoSpyBean`을 고른다. 이때 AOP 프록시는 스파이를 감싼 채 남는다.

## 위험
- 목은 컨테이너 후처리를 건너뛰어 AOP 프록시로 감싸지지 않는다. `@Transactional`·`@Cacheable`·`@Retryable` 동작까지 함께 시험하려던 테스트라면 그 동작이 빠진다.
- 한정자(필드 이름 포함)가 다르면 별도 ApplicationContext가 만들어질 수 있다. 테스트 클래스마다 필드 이름이 제각각이면 불필요한 컨텍스트가 늘어난다.
- `@ContextHierarchy`와 함께 쓰면 기본으로 모든 계층에 적용된다. 한 계층에만 적용하려면 `contextName`을 맞춘다.

## example

```java
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

class PointRepository {
    int balance(long userId) { throw new UnsupportedOperationException("실제로는 DB 조회"); }
}
class PriceCalculator {
    int discountRate() { return 10; }
}

class CheckoutService {
    private final PointRepository points;
    private final PriceCalculator calculator;
    CheckoutService(PointRepository points, PriceCalculator calculator) { this.points = points; this.calculator = calculator; }

    int pay(long userId, int price) {
        int discounted = price * (100 - calculator.discountRate()) / 100;
        return Math.max(0, discounted - points.balance(userId));
    }
}

@Configuration
class CheckoutConfig {
    @Bean PointRepository pointRepository() { return new PointRepository(); }
    @Bean PriceCalculator priceCalculator() { return new PriceCalculator(); }
    @Bean CheckoutService checkoutService(PointRepository p, PriceCalculator c) { return new CheckoutService(p, c); }
}

@SpringJUnitConfig(CheckoutConfig.class)
class CheckoutServiceTest {
    @Autowired CheckoutService checkoutService;      // 진짜 빈 (안에 든 협력 빈이 바뀐다)
    @MockitoBean PointRepository pointRepository;    // 타입으로 찾아 목으로 교체
    @MockitoSpyBean PriceCalculator priceCalculator; // 진짜를 감싼 스파이

    @Test
    void 포인트를_빼고_결제한다() {
        given(pointRepository.balance(1L)).willReturn(3000);
        assertThat(checkoutService.pay(1L, 10000)).isEqualTo(6000); // 10% 할인 9000 - 3000
        verify(priceCalculator).discountRate(); // 스파이는 진짜 메서드를 부르고 호출을 기록한다
    }

    @Test
    void 스파이의_대답은_doReturn으로_바꾼다() {
        doReturn(50).when(priceCalculator).discountRate();
        given(pointRepository.balance(1L)).willReturn(0);
        assertThat(checkoutService.pay(1L, 10000)).isEqualTo(5000);
    }
}
```

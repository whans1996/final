---
name: @Transactional 선언적 트랜잭션
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative.html
prereq: 트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK), IoC 컨테이너와 빈
---

## summary

`@Transactional`은 스프링 AOP가 메서드에 트랜잭션 동작을 입히는 선언적 트랜잭션 관리 방식이고, 기본 규칙은 unchecked 예외에서만 자동으로 롤백하는 것이다.

## body

## 핵심
- 여러 SQL이 "모두 성공하거나 모두 실패"해야 하는 메서드(예: 주문 저장 + 재고 차감)에 붙이기를 권한다.
- 보통 Service 계층 메서드에 붙인다.
- 조회만 하는 메서드는 `@Transactional(readOnly = true)`로 의도를 드러내기를 권한다.

## 주의
- 기본 설정은 unchecked 예외(`RuntimeException`)에서만 롤백한다. checked 예외에서도 롤백하려면 롤백 규칙으로 그 예외를 지정해야 한다.
- 같은 클래스 안에서 직접 부르는 호출은 프록시를 거치지 않아 트랜잭션이 적용되지 않으므로, 트랜잭션 메서드는 다른 빈에서 부르기를 권한다.
- 트랜잭션 안에서 외부 API처럼 오래 걸리는 호출을 하면 그동안 DB 커넥션을 잡고 있게 되므로 피하기를 권한다.

## summary-beginner

`@Transactional`은 "이 일은 전부 되거나 전부 없던 일로" 하라는 약속 도장이에요. 중간에 문제가 생기면 스프링이 그때까지 한 변경을 되돌려 줘요.

## summary-junior

`@Transactional`은 스프링 AOP로 동작하는 선언적 트랜잭션이다. 메서드 단위로 트랜잭션 동작을 정하고, 기본 규칙은 unchecked 예외에서만 자동 롤백이며 롤백 규칙으로 바꿀 수 있다.

## summary-senior

트랜잭션 코드를 비즈니스 코드 밖(AOP)으로 빼서 애플리케이션 코드 영향을 최소로 했다. 대신 동작이 설정과 규칙에 숨어 있어, 기본 롤백 규칙과 원격 호출 미지원 같은 경계를 알고 써야 한다.

## body-beginner

은행 송금을 떠올려 보세요. 내 계좌에서 돈이 빠지고 친구 계좌에 돈이 들어가야 송금이 끝나요. 만약 빼는 것만 되고 넣는 게 실패하면 돈이 사라지겠죠. 그래서 두 일을 하나로 묶어 "둘 다 되거나, 둘 다 안 된 것으로" 처리해요. 이 묶음을 트랜잭션이라고 해요.

스프링에서는 메서드 위에 `@Transactional`을 붙이기만 하면 이 묶음 처리를 스프링이 대신 해 줘요. 트랜잭션을 시작하고 끝내는 코드를 내가 직접 쓰지 않아도 돼요.

## 용어
- 롤백: 도중에 문제가 생겼을 때 그때까지 한 변경을 처음 상태로 되돌리는 거예요.
- 선언적: 트랜잭션을 시작하고 끝내는 코드를 직접 쓰지 않고, `@Transactional` 같은 표시로 "이렇게 처리해 줘"라고 알려 두는 방식이에요.

## 언제 보게 되나요
저장·수정·삭제를 여러 번 하는 서비스 메서드 위에서 `@Transactional`을 보게 돼요.

## body-junior

## 핵심
- 스프링의 선언적 트랜잭션 관리는 스프링 AOP로 구현된다. 트랜잭션 애스펙트 코드는 프레임워크에 들어 있어서 AOP 개념을 몰라도 쓸 수 있다.
- 트랜잭션 동작은 개별 메서드 수준까지 지정할 수 있고, EJB 같은 특별한 클래스가 아니라 어떤 클래스에도 적용할 수 있다.
- JTA 트랜잭션이든 JDBC·JPA·Hibernate의 로컬 트랜잭션이든 설정만 바꿔 같은 방식으로 쓴다.

## 순서
1. 호출이 들어오면 트랜잭션 애스펙트가 먼저 트랜잭션을 연다.
2. 실제 메서드 본문이 실행되고, 정상으로 끝나면 커밋한다.
3. unchecked 예외(`RuntimeException`·`Error`)가 나면 롤백한다.

트랜잭션 애스펙트가 메서드 호출을 감싸는 AOP advice로 동작하기 때문에, 본문보다 먼저 시작하고 본문이 끝난 뒤에 커밋·롤백을 정할 수 있다.

## 주의
- 스프링의 기본 동작은 EJB 관례를 따라 unchecked 예외에서만 자동 롤백한다. checked 예외에서도 롤백해야 한다면 롤백 규칙(`@Transactional(rollbackFor = ...)`)으로 그 예외를 지정한다.
- 코드에서 직접 되돌려야 할 때는 `TransactionStatus`의 `setRollbackOnly()`를 부를 수 있지만, 보통은 설정의 롤백 규칙으로 해결한다.

## body-senior

## 설계 의도
대부분의 스프링 사용자는 선언적 트랜잭션을 고른다. 애플리케이션 코드에 미치는 영향이 가장 적어서 비침투적인 경량 컨테이너라는 이상에 맞기 때문이다. 롤백 규칙을 자바 코드가 아닌 설정으로 선언하면 비즈니스 객체가 스프링 트랜잭션 API를 import하지 않아도 되므로 트랜잭션 인프라에 의존하지 않는다.

## EJB CMT와 비교
- EJB CMT는 JTA에 묶이지만 스프링 방식은 어떤 환경에서도 동작한다.
- 스프링은 EJB에 없는 선언적 롤백 규칙을 제공하고, AOP로 롤백 시점에 사용자 동작을 끼워 넣거나 트랜잭션 advice 옆에 다른 advice를 더할 수 있다.

## 위험과 한계
- 스프링은 고급 애플리케이션 서버처럼 원격 호출을 넘어 트랜잭션 컨텍스트를 전파하지 않는다. 문서도 보통은 트랜잭션이 원격 호출에 걸치지 않기를 원한다고 말한다.
- checked 예외는 기본 규칙으로 롤백되지 않으므로, 롤백이 필요한 업무 예외는 규칙에 넣었는지 확인한다.

## diagram
sequenceDiagram
participant S as 서비스 호출
participant P as 트랜잭션 프록시
participant M as 서비스 메서드
participant D as DB
S->>P: 메서드 호출
P->>D: 트랜잭션 시작
P->>M: 실행
alt 정상 종료
P->>D: COMMIT
else 런타임 예외
P->>D: ROLLBACK
end
P-->>S: 결과 또는 예외

## practice
- 여러 테이블을 함께 바꾸는 서비스 메서드에 `@Transactional`을 걸어 전부 성공하거나 전부 취소되게 한다.
- 조회만 하는 메서드에는 `readOnly = true`를 붙여 의도를 드러낸다.
- 체크 예외는 기본으로 롤백되지 않는다. 필요하면 `rollbackFor`를 지정한다.
- 같은 클래스 내부 호출과 `private` 메서드에는 적용되지 않는다.

## interview
- **Q. @Transactional은 어떻게 동작하나요?**
  - AOP 프록시가 메서드 앞뒤로 트랜잭션을 시작하고, 정상이면 커밋, 런타임 예외면 롤백한다.
- **Q. 어떤 예외에서 롤백되나요?**
  - 기본은 RuntimeException과 Error다. 체크 예외는 `rollbackFor`로 지정해야 한다.
- **Q. 트랜잭션 경계는 어디에 두나요?**
  - 보통 서비스 계층 메서드다. 한 업무 단위가 하나의 트랜잭션이 되게 한다.

## example

```java
@Service
public class OrderService {

    @Transactional
    public void placeOrder(OrderRequest req) {
        orderMapper.insert(req);
        stockMapper.decrease(req.productId(), req.quantity());
        // 여기서 RuntimeException이 나면 insert도 롤백된다.
        // checked 예외는 rollbackFor로 정하지 않으면 커밋된다
    }
}
```

---
name: 트랜잭션 전파와 롤백 규칙
category: spring
difficulty: SENIOR
reference: https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/tx-propagation.html
prereq: @Transactional 선언적 트랜잭션
---

## summary

트랜잭션 전파(propagation)는 이미 트랜잭션이 진행 중일 때 새 @Transactional 메서드가 그 트랜잭션에 참여할지, 새로 시작할지를 정한다.

## body

## 핵심
- REQUIRED(기본): 있으면 참여하고 없으면 새로 만든다. 안쪽에서 롤백이 표시되면 바깥 전체가 롤백된다.
- REQUIRES_NEW: 바깥 트랜잭션을 잠시 멈추고 독립 트랜잭션을 연다. 실패 로그처럼 바깥이 롤백돼도 남겨야 하는 기록에 쓴다.
- `rollbackFor`로 checked 예외도 롤백 대상으로 지정할 수 있다.

## 주의
- 안쪽 REQUIRED 메서드가 던진 예외를 바깥에서 잡아 삼켜도 이미 rollback-only로 표시되어 바깥 커밋 시 `UnexpectedRollbackException`이 난다.
- REQUIRES_NEW는 커넥션을 하나 더 쓰므로 남용하면 커넥션 풀이 고갈될 수 있다.

## summary-beginner

트랜잭션 전파는 이미 진행 중인 작업 묶음이 있을 때, 새로 부른 메서드가 그 묶음에 같이 탈지 따로 새 묶음을 만들지 정하는 규칙이에요.

## summary-junior

`PROPAGATION_REQUIRED`는 바깥 트랜잭션에 참여하거나 없으면 새로 만들고, `REQUIRES_NEW`는 항상 독립된 물리 트랜잭션을, `NESTED`는 한 물리 트랜잭션 안에서 세이브포인트를 쓴다.

## summary-senior

전파 설정은 논리 트랜잭션 범위를 물리 트랜잭션에 어떻게 대응시킬지 고르는 일이다. 독립성을 얻으려면 커넥션을 더 쓰고, 자원을 아끼려면 안쪽 실패가 바깥 커밋을 막는 것을 받아들여야 한다.

## body-beginner

친구들과 버스를 타고 여행 간다고 해 볼게요. 이미 출발한 버스가 있으면 같이 타고 가는 게 보통이에요(참여). 그런데 어떤 친구는 따로 택시를 불러 독립적으로 가기도 해요(새로 시작). 같은 버스를 탔다면 버스가 멈추면 모두 멈추고, 택시를 탔다면 버스와 상관없이 움직여요.

트랜잭션 전파도 같아요. 이미 트랜잭션이 진행 중일 때 새로 부른 메서드가 그 트랜잭션에 함께 탈지, 따로 자기 트랜잭션을 만들지 정해요.

## 용어
- 전파(propagation): 진행 중인 트랜잭션을 다음 메서드로 이어 줄지 정하는 규칙이에요.
- 물리 트랜잭션: 데이터베이스에서 실제로 열리는 진짜 트랜잭션이에요.
- 논리 트랜잭션: 스프링이 메서드마다 나눠 보는 트랜잭션 범위예요. 여러 논리 범위가 물리 트랜잭션 하나를 같이 쓸 수 있어요.
- rollback-only: "이 트랜잭션은 결국 롤백해야 한다"는 표시예요.

## 언제 보게 되나요
AI가 만든 코드에서 `@Transactional(propagation = Propagation.REQUIRES_NEW)` 같은 줄을 보거나, 테스트 중 `UnexpectedRollbackException`을 만나면 전파 규칙을 알아야 해요.

## body-junior

## 핵심
- `PROPAGATION_REQUIRED`: 트랜잭션이 없으면 현재 범위에서 새로 열고, 있으면 바깥 트랜잭션에 참여한다. 같은 스레드에서 서비스 메서드가 여러 저장소 메서드를 부르는 구조에 알맞은 기본값이다.
- `PROPAGATION_REQUIRES_NEW`: 바깥 트랜잭션에 참여하지 않고 항상 독립된 물리 트랜잭션을 쓴다. 안쪽과 바깥이 각자 커밋·롤백된다.
- `PROPAGATION_NESTED`: 물리 트랜잭션 하나에 세이브포인트를 여러 개 두고, 안쪽 범위만 되돌린 뒤 바깥은 계속 진행할 수 있다. JDBC 세이브포인트에 대응하므로 JDBC 리소스 트랜잭션에서만 동작한다.

## 순서
REQUIRED에서 안쪽이 실패하는 경우는 이렇게 흘러간다.
1. 바깥 메서드와 안쪽 메서드가 각자 논리 범위를 갖지만 같은 물리 트랜잭션을 쓴다.
2. 안쪽 범위가 rollback-only 표시를 남긴다.
3. 바깥 범위는 그 사실을 모른 채 커밋을 시도한다.
4. 실제로는 롤백되고 `UnexpectedRollbackException`이 던져진다.

이 예외는 호출자가 커밋된 줄 착각하지 않도록 일부러 던지는 것이다.

## 주의
- 참여하는 트랜잭션은 바깥 범위의 특성을 따르고, 안쪽에 적은 격리 수준·타임아웃·read-only 설정은 조용히 무시된다.

## body-senior

## 설계 의도
스프링은 메서드마다 논리 트랜잭션 범위를 만들고, 전파 설정으로 그 범위들을 물리 트랜잭션에 어떻게 대응시킬지 정한다. REQUIRED는 모든 범위를 한 물리 트랜잭션에 묶어 자원을 아끼는 대신, 안쪽의 rollback-only가 바깥 커밋을 막는다.

## 선택지와 기준
- 안쪽 실패를 바깥과 분리해야 한다면 REQUIRES_NEW. 안쪽은 끝나자마자 락을 풀고, 자기 격리 수준·타임아웃·read-only를 따로 선언할 수 있다.
- 일부만 되돌리고 같은 트랜잭션을 이어 가려면 NESTED. 단 JDBC 리소스 트랜잭션(`DataSourceTransactionManager`)에서만 된다.
- 안쪽 선언이 무시되는 것이 싫다면 트랜잭션 매니저의 `validateExistingTransaction`을 true로 둔다. 격리 수준이 다르거나 read-only가 어긋나는 참여를 거부한다.

## 위험
- REQUIRES_NEW는 바깥 트랜잭션의 커넥션을 쥔 채 새 커넥션을 얻는다. 여러 스레드가 동시에 그러면 커넥션 풀이 고갈되고 교착 상태까지 갈 수 있다. 풀 크기가 동시 스레드 수보다 최소 1 이상 크지 않다면 쓰지 않는다.

## example

```java
@Service
public class AuditService {

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(String action, String reason) {
        auditMapper.insert(action, reason);   // 바깥이 롤백돼도 남는다
    }
}
```

```java
@Transactional(rollbackFor = IOException.class)
public void importFile(Path path) throws IOException { }
```

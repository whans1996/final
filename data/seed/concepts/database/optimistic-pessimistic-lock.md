---
name: 낙관적 락과 비관적 락 (@Version·@Lock)
category: database
difficulty: JUNIOR
reference: https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html
prereq: 잠금 읽기 (SELECT … FOR UPDATE), Spring Data JPA 리포지토리와 쿼리 메서드
ncs: 2001020211_23v6, 2001020205_23v6, 2001020414_19v4
---

## summary

동시 수정 충돌을 다루는 두 방식이다. 낙관적 락은 잠그지 않고 버전 컬럼으로 수정 시점에 충돌을 확인해 늦은 쪽을 실패시키고, 비관적 락은 읽는 순간 DB 행 잠금을 걸어 다른 트랜잭션을 기다리게 한다. JPA에서는 `@Version`과 `@Lock`으로 고른다.

## body

## 핵심
- 낙관적 락: 엔티티에 `@Version` 필드를 둔다. Hibernate가 처음 저장할 때 값을 정하고, 수정할 때마다 올리며, UPDATE가 실행될 때마다 버전을 확인한다. 그 사이 다른 트랜잭션이 먼저 고쳤으면 수정이 실패한다.
- 스프링은 낙관적 락 위반을 `OptimisticLockingFailureException` 계열 예외로 알린다. `ObjectOptimisticLockingFailureException`이 그 하위 클래스다.
- 비관적 락: 리포지토리 메서드에 `@Lock(LockModeType.PESSIMISTIC_WRITE)`를 붙이면 조회가 `FOR UPDATE` 잠금으로 실행된다. `PESSIMISTIC_READ`는 공유 잠금(`FOR SHARE`)이다.
- `@Lock`은 쿼리 메서드에 붙이고, `findAll` 같은 기본 CRUD 메서드에 걸려면 리포지토리 인터페이스에 그 메서드를 다시 선언해 붙인다.
- `@Version` 필드 타입은 `Integer`·`Short`·`Long` 같은 숫자나 `Instant`·`LocalDateTime` 같은 시각이다.

## 주의
- 낙관적 락은 충돌이 나면 예외로 끝난다. 다시 읽어 판단부터 다시 할지, 사용자에게 알릴지를 정해 두어야 한다.
- 비관적 락은 트랜잭션이 끝날 때까지 행을 잡는다. 사용자 입력을 기다리는 동안 잡고 있지 않는다.

## summary-beginner

공용 문서를 고칠 때, 낙관적 방식은 "아마 안 겹치겠지" 하고 각자 고친 뒤 저장할 때 판 번호가 바뀌었으면 늦은 쪽을 되돌려요. 비관적 방식은 처음부터 "고치는 중" 팻말을 걸어 다른 사람을 기다리게 해요.

## summary-junior

엔티티에 `@Version`을 두면 수정 때 버전을 확인해 충돌 시 `OptimisticLockingFailureException` 계열 예외가 난다. 리포지토리 메서드에 `@Lock(LockModeType.PESSIMISTIC_WRITE)`를 붙이면 조회가 `FOR UPDATE`로 행을 잠근다.

## summary-senior

낙관적 락은 대기 없이 처리하고 충돌 비용을 실패·재시도로 내며, 비관적 락은 충돌을 대기로 바꿔 롤백을 줄이는 대신 잠금 시간만큼 처리량을 묶는다. Hibernate 쪽은 낙관적 방식을 기본으로 권하고, 비관적 잠금은 사용자 상호작용을 넘겨 잡지 말라고 한다.

## body-beginner

팀 공용 일정표를 두 사람이 동시에 고친다고 해 볼게요.

낙관적 방식은 "웬만하면 안 겹치겠지"라고 믿는 방식이에요. 일정표 귀퉁이에 판 번호(3판)가 적혀 있어요. 둘 다 3판을 보고 고치다가, 먼저 저장한 사람 덕분에 4판이 됐어요. 늦게 저장하려던 사람은 "내가 본 건 3판인데 지금은 4판이네" 하고 저장이 거절돼요. 다시 보고 고치면 돼요.

비관적 방식은 "분명 겹칠 거야"라고 보는 방식이에요. 일정표를 펼치는 순간 "제가 고치는 중" 팻말을 걸어요. 다른 사람은 팻말이 내려갈 때까지 기다려요. 겹칠 일은 없지만 기다리는 시간이 생겨요.

## 용어
- **락(잠금)**: 다른 사람이 같은 데이터를 동시에 고치지 못하게 막는 장치예요.
- **버전**: 고칠 때마다 1씩 오르는 판 번호예요. 낙관적 락이 충돌을 알아채는 데 써요.
- **충돌**: 두 트랜잭션이 같은 데이터를 거의 동시에 고치려는 상황이에요.
- **트랜잭션**: 여러 작업을 한 덩어리로 확정하거나 취소하는 단위예요.

## 언제 보게 되나
JPA 엔티티에 `@Version` 필드가 있거나, 리포지토리 메서드에 `@Lock`이 붙어 있으면 이 개념이에요. 좌석 예약, 재고 차감, 게시글 동시 편집처럼 같은 행을 여러 요청이 고치는 기능에서 만나요.

## body-junior

## 낙관적 락 순서 (예제 `SeatService.holdOptimistic`)
1. 트랜잭션 안에서 `findById`로 좌석을 읽는다. 잠금은 없고, 엔티티에는 읽은 시점의 `version`이 들어 있다.
2. 비어 있는지 확인하고 `seat.hold(who)`로 필드를 바꾼다.
3. 커밋 직전 플러시에서 UPDATE가 실행되며 버전을 확인하고 올린다.
4. 그 사이 다른 트랜잭션이 같은 좌석을 먼저 고쳤다면 버전이 달라 수정이 실패하고 예외가 난다. 예제의 `SeatFacade`는 이를 잡아 `false`를 돌려준다.

## 비관적 락 순서 (예제 `SeatService.holdPessimistic`)
1. `@Lock(LockModeType.PESSIMISTIC_WRITE)`가 붙은 `findForUpdate`가 `FOR UPDATE`로 행을 읽으며 잠근다.
2. 다른 트랜잭션이 같은 좌석을 잠그려 하면 이 트랜잭션이 끝날 때까지 기다린다.
3. 확인과 수정을 마치고 커밋하면 잠금이 풀린다.

## 왜 이렇게 쓰나
- 예외가 커밋 때 나므로 트랜잭션 메서드 안이 아니라 그 메서드를 부른 바깥 빈에서 잡는다. 같은 클래스 안에서 부르면 프록시를 거치지 않아 트랜잭션이 걸리지 않는다.
- `@Version` 필드를 래퍼 타입(`Long`)으로 두면 스프링 데이터가 값이 `null`인지로 새 엔티티를 판단한다. 기본형(`long`)은 이 판단에 쓸 수 없다.

## 주의
- JPA의 `LockModeType.READ`는 Hibernate의 OPTIMISTIC과 같은 뜻이다. 이름만 보고 공유 잠금으로 읽지 않는다.
- `OPTIMISTIC` 모드는 고치지 않은 엔티티도 트랜잭션 끝에 버전을 확인한다. 읽기만 한 값이 그 사이 바뀌지 않았음을 보장해야 할 때 쓴다.

## body-senior

## 고르는 기준
- 충돌이 드물고 대기를 줄이고 싶으면 낙관적 락이다. 충돌 비용은 실패와 재시도로 낸다. Hibernate 쪽 문서는 이 방식을 일반적으로 선호한다고 밝힌다.
- 같은 행에 요청이 몰려 실패·재시도가 오히려 비싸면 비관적 락이 롤백을 줄일 수 있다. 대신 잠금 시간만큼 그 행의 처리량이 묶이고, 사용자 상호작용을 넘겨 잠금을 잡으면 안 된다.

## 다른 선택지
- `OPTIMISTIC_FORCE_INCREMENT`는 엔티티를 고치지 않아도 트랜잭션 끝에 UPDATE로 버전을 올린다. 그 엔티티를 먼저 읽어 둔 다른 트랜잭션은 이후 버전 확인에서 실패한다.
- 버전 컬럼을 둘 수 없는 테이블은 Hibernate의 `@OptimisticLocking`으로 모든 필드나 바뀐 필드의 값을 비교하게 할 수 있다.

## 실제 위험
- 낙관적 락 실패를 그대로 재시도하면 같은 낡은 엔티티로 또 실패한다. 다시 읽고 판단부터 다시 하는 재시도여야 한다. 스프링은 이 예외를 일시적 오류(`TransientDataAccessException`) 계열로 분류한다.
- 같은 데이터를 많은 트랜잭션이 읽고 고치면 교착 상태나 잠금 대기 시간 초과 같은 오류로 응답이 멎을 수 있다. 비관적 락도 그 원인이 될 수 있다.

## diagram
sequenceDiagram
participant A as 요청 A
participant D as DB 좌석 행
participant B as 요청 B
A->>D: 조회 version 3
B->>D: 조회 version 3
A->>D: UPDATE 버전 3 확인 후 4로 올림
D-->>A: 성공
B->>D: UPDATE 버전 3 확인
D-->>B: 실패 (이미 4) 낙관적 락 예외
Note over A,B: 비관적 락이면 B는 조회 단계에서 A가 끝나길 기다린다

## practice
- 충돌이 드문 수정(프로필, 게시글 편집)은 `@Version`으로 낙관적 락을 걸고, 실패하면 다시 읽어 판단하게 한다.
- 같은 행에 요청이 몰려 롤백이 잦은 짧은 수정(좌석·재고)은 `@Lock(LockModeType.PESSIMISTIC_WRITE)`를 검토한다.
- 낙관적 락 예외는 커밋 뒤에 나므로 트랜잭션 메서드를 부른 바깥에서 잡는다.
- 비관적 락을 건 트랜잭션 안에서는 외부 호출처럼 오래 걸리는 일을 하지 않는다.

## interview
- **Q. 낙관적 락은 어떻게 충돌을 알아채나요?**
  - 엔티티의 버전 값을 수정할 때 확인해, 읽은 뒤 다른 트랜잭션이 먼저 고쳐 버전이 달라졌으면 수정을 실패시킨다.
- **Q. 낙관적 락과 비관적 락은 언제 각각 쓰나요?**
  - 충돌이 드물면 대기 없는 낙관적 락, 같은 행에 요청이 몰려 재시도 비용이 크면 비관적 락이 낫다.
- **Q. 낙관적 락 예외가 나면 그냥 다시 호출하면 되나요?**
  - 같은 낡은 값으로 다시 하면 또 실패한다. 다시 읽어 조건을 확인한 뒤 수정해야 한다.

## example

```java
import jakarta.persistence.*;
import java.util.Optional;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Entity
class Seat {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String holder;
    @Version private Long version; // 수정할 때마다 Hibernate가 올린다
    protected Seat() {}
    boolean isFree() { return holder == null; }
    void hold(String who) { this.holder = who; }
}

interface SeatRepository extends JpaRepository<Seat, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE) // 읽는 순간 FOR UPDATE로 잠근다
    @Query("select s from Seat s where s.id = :id")
    Optional<Seat> findForUpdate(@Param("id") Long id);
}

@Service
class SeatService {
    private final SeatRepository seats;
    SeatService(SeatRepository seats) { this.seats = seats; }

    @Transactional // 낙관적: 잠그지 않고 읽고, 커밋 때 버전이 달라졌으면 실패
    public void holdOptimistic(Long id, String who) {
        Seat seat = seats.findById(id).orElseThrow();
        if (!seat.isFree()) throw new IllegalStateException("이미 예약된 좌석");
        seat.hold(who);
    }

    @Transactional // 비관적: 다른 요청은 이 트랜잭션이 끝날 때까지 기다린다
    public void holdPessimistic(Long id, String who) {
        Seat seat = seats.findForUpdate(id).orElseThrow();
        if (!seat.isFree()) throw new IllegalStateException("이미 예약된 좌석");
        seat.hold(who);
    }
}

@Service
class SeatFacade {
    private final SeatService service;
    SeatFacade(SeatService service) { this.service = service; }

    public boolean tryHold(Long id, String who) {
        try {
            service.holdOptimistic(id, who); // 다른 빈을 거쳐 불러야 트랜잭션이 걸린다
            return true;
        } catch (OptimisticLockingFailureException e) {
            return false; // 먼저 고친 요청이 있다: 다시 읽어 판단하게 알린다
        }
    }
}
```

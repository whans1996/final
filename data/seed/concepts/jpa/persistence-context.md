---
name: 영속성 컨텍스트와 변경 감지
category: jpa
difficulty: JUNIOR
reference: https://docs.hibernate.org/orm/7.0/userguide/html_single/Hibernate_User_Guide.html#pc-managed-state
prereq: 엔티티 매핑 (@Entity·@Id·@GeneratedValue), @Transactional 선언적 트랜잭션
---

## summary

영속성 컨텍스트는 JPA가 트랜잭션 동안 불러온 엔티티를 기억해 두는 작업 공간이다. 같은 키의 엔티티는 한 객체로 돌려주고, 커밋 직전에 처음 읽은 값과 지금 값을 비교해 바뀐 필드를 UPDATE로 반영한다. 그래서 관리 중인 엔티티는 `save()` 없이 필드만 바꿔도 저장된다.

## body

## 핵심
- 스프링에서는 기본적으로 트랜잭션 하나에 영속성 컨텍스트 하나가 붙고, 컨텍스트가 닫히면 그 안의 엔티티는 더 이상 관리되지 않는다(준영속). 다만 스프링 부트는 OSIV(`spring.jpa.open-in-view`)를 기본으로 켜 두어, 웹 요청에서는 컨텍스트가 요청이 끝날 때까지 열려 있다.
- 같은 트랜잭션에서 같은 키로 `findById`를 두 번 부르면 두 번째는 SQL 없이 이미 들고 있는 객체를 돌려준다. 그래서 `==` 비교도 참이다.
- 엔티티를 처음 읽을 때 값의 사본(스냅샷)을 남긴다. 플러시 때 스냅샷과 현재 값을 비교해 달라진 엔티티마다 UPDATE를 만든다. 이것이 변경 감지(dirty checking)다.
- 플러시는 모아 둔 변경을 SQL로 DB에 보내는 일이고, 커밋과는 다르다. 커밋 직전에 자동으로 일어나고, 아직 보내지 않은 변경이 결과에 영향을 줄 수 있는 JPQL 쿼리를 실행하기 직전에도 일어난다.
- 읽기 전용 트랜잭션(`@Transactional(readOnly = true)`)에서는 스프링이 Hibernate가 스스로 플러시하지 않도록 설정한다. 커밋 때 스냅샷 비교를 하지 않으니, 엔티티를 많이 읽기만 하는 조회가 가벼워진다.

## 주의
- 읽기 전용 트랜잭션에서 엔티티 필드를 바꾸면 오류 없이 반영되지 않는다.
- 트랜잭션 밖에서 바꾼 필드는 그 자리에서 저장되지 않는다. 그런데 OSIV가 켜져 있으면 컨트롤러에서 고친 엔티티도 아직 관리 중이라, 같은 요청에서 뒤이어 쓰기 트랜잭션이 돌면 그 커밋에 함께 UPDATE될 수 있다. 화면용 값은 엔티티가 아니라 DTO에서 바꾼다.

## summary-beginner

영속성 컨텍스트는 JPA가 들고 있는 메모장이에요. DB에서 꺼낸 것을 메모장에 적어 두고, 일이 끝날 때 처음 적은 내용과 비교해서 바뀐 부분만 DB에 고쳐 써 줘요.

## summary-junior

트랜잭션 범위의 영속성 컨텍스트가 엔티티를 키별로 하나씩 관리한다. 같은 키 재조회는 캐시에서 돌려주고, 플러시 때 스냅샷 비교로 바뀐 필드를 UPDATE한다. 관리 중인 엔티티는 `save()`를 다시 부를 필요가 없다.

## summary-senior

영속성 컨텍스트는 작업 단위(Unit of Work)와 식별자 맵(Identity Map)을 구현한다. 쓰기를 플러시까지 미루고 객체 동일성을 보장하는 대신, SQL이 나가는 시점이 코드 줄과 어긋나고 컨텍스트 밖의 변경과는 쉽게 엇갈린다.

## body-beginner

식당 주방을 떠올려 볼게요. 요리사는 냉장고(DB)에서 재료를 꺼내 조리대(영속성 컨텍스트)에 올려 둬요. 한번 꺼낸 재료는 조리대에 있으니 또 필요하면 냉장고를 다시 열지 않고 조리대에서 집어요.

영업이 끝나면(트랜잭션 커밋) 주방장이 조리대를 훑어보며 처음 꺼낼 때와 달라진 재료가 있는지 확인해요. 달라진 것만 장부(DB)에 고쳐 적어요.

그래서 JPA에서는 회원의 점수를 바꿀 때 `member.addPoint(10)`처럼 값만 바꾸면 돼요. "저장해 주세요"를 따로 말하지 않아도 끝날 때 알아서 반영돼요. 단, 조리대 위에 있는 재료(트랜잭션 안에서 꺼낸 엔티티)만 이렇게 챙겨 줘요.

## 용어
- 영속성 컨텍스트: JPA가 엔티티를 보관하고 지켜보는 공간이에요
- 영속 상태: 영속성 컨텍스트가 지켜보고 있는 엔티티예요
- 준영속 상태: 한때 지켜봤지만 작업 공간이 닫혀 더는 지켜보지 않는 엔티티예요
- 변경 감지: 처음 값과 지금 값을 비교해 바뀐 것을 찾는 일이에요
- 플러시: 모아 둔 변경을 SQL로 DB에 보내는 일이에요

## 언제 보게 되나
AI가 만든 JPA 서비스 코드(`spring-boot-starter-data-jpa`)에서 `@Transactional` 메서드 안에 setter만 있고 `save()`가 없는 코드를 보면, 변경 감지가 저장을 맡고 있는 거예요. 왜이코드는 MyBatis를 써서 바꾼 값마다 UPDATE 문을 직접 불러요.

## body-junior

## 순서 (예제 `QuizAttemptService.grade`)
1. 트랜잭션이 시작되며 빈 영속성 컨텍스트가 열린다.
2. 첫 `members.findById`는 SELECT를 실행하고, 결과 엔티티와 스냅샷을 컨텍스트에 넣는다.
3. 같은 키의 두 번째 `findById`는 SQL 없이 같은 객체를 돌려준다. `member == again`이 참이다.
4. `attempts.save(new QuizAttempt(...))`는 새 엔티티라 저장(persist)으로 처리된다. 키 전략이 `IDENTITY`면 INSERT가 이 줄에서 바로 나가고, 아니면 플러시까지 미뤄진다.
5. 정답이면 `member.addPoint(10)`으로 필드만 바꾼다. 이 줄에서는 SQL이 나가지 않는다.
6. 메서드가 끝나 커밋하기 직전 플러시가 일어난다. 스냅샷과 비교해 `point`가 바뀐 `member`에 UPDATE가 실행되고 커밋된다.

`member`에 `members.save(member)`를 덧붙여도 결과는 같다. 이미 관리 중인 엔티티라 아무 일도 더 하지 않기 때문이다.

## 핵심
- 엔티티 상태는 비영속(new) → 영속(managed) → 준영속(detached) 또는 삭제(removed)로 바뀐다. 변경 감지는 영속 상태에만 적용된다.
- 준영속 엔티티를 다시 반영하려면 병합(merge)을 쓴다. 병합은 같은 키의 엔티티를 불러와 값을 덮어쓴 새 관리 객체를 돌려주며, 넘긴 객체 자체는 여전히 준영속이다.
- Hibernate는 기본적으로 모든 컬럼을 SET에 넣은 UPDATE를 만든다. 바뀐 컬럼만 넣으려면 `@DynamicUpdate`를 쓴다.

## 주의
- JPQL·메서드 이름 쿼리는 1차 캐시를 거치지 않고 항상 SQL을 실행한다. 결과 행 중 이미 관리 중인 키가 있으면 DB 값이 아니라 기존 객체가 돌아온다.

## body-senior

## 설계 의도
영속성 컨텍스트는 두 가지를 노린다. 첫째, 같은 트랜잭션 안에서 한 행은 한 객체로만 존재하게 해 객체 그래프가 일관되게 한다. 둘째, 변경을 모았다가 한 번에 보내 도메인 코드가 저장 시점을 신경 쓰지 않게 한다. 덕분에 서비스 코드는 객체의 메서드를 부르는 것만으로 상태 변경을 표현할 수 있다.

## 대가
- SQL 실행 순서가 코드 순서와 다르다. 예외가 커밋 시점(메서드가 끝난 뒤)에 나므로 제약 조건 위반 같은 오류의 위치를 찾기 어렵다. 필요한 곳에서는 `flush()`를 직접 불러 오류를 앞당긴다.
- 컨텍스트가 엔티티와 스냅샷을 모두 들고 있어 한 트랜잭션에서 수만 건을 읽으면 메모리가 커진다. 대량 처리는 구간마다 `flush()`·`clear()`를 하거나 조회 전용 경로를 쓴다.

## 다른 선택지
- MyBatis처럼 변경마다 UPDATE를 직접 부르는 방식은 SQL 시점이 코드에 그대로 보인다. 대신 무엇이 바뀌었는지 추적하는 일은 개발자 몫이다. 왜이코드가 이 방식을 쓴다.
- 조회 화면은 엔티티 대신 DTO로 바로 받으면 스냅샷이 생기지 않아 변경 감지 비용이 없다.

## 위험
- `@Modifying` + `@Query`로 실행한 대량 UPDATE·DELETE는 영속성 컨텍스트를 거치지 않는다. 같은 트랜잭션에 이미 불러온 엔티티는 옛 값을 그대로 들고 있으므로, `clearAutomatically = true`로 실행 뒤 컨텍스트를 비우거나 다시 조회한다.
- 같은 트랜잭션에서 외부 API를 기다리면 그동안 DB 커넥션과 컨텍스트를 함께 붙잡는다. 외부 호출은 트랜잭션 밖으로 뺀다.

## diagram
sequenceDiagram
participant S as 서비스
participant PC as 영속성 컨텍스트
participant D as DB
S->>PC: findById(1)
PC->>D: SELECT
PC-->>S: 엔티티 (스냅샷을 남김)
S->>PC: 같은 키로 findById(1)
PC-->>S: 같은 객체 (SQL 없음)
S->>S: member.addPoint(10)
Note over PC,D: 커밋 직전 플러시
PC->>D: 스냅샷과 달라진 엔티티 UPDATE

## practice
- 관리 중인 엔티티는 `@Transactional` 메서드 안에서 필드만 바꾸면 커밋 때 UPDATE된다. `save()`를 다시 부르지 않아도 된다.
- 읽기만 하는 메서드는 `@Transactional(readOnly = true)`로 두어 플러시와 스냅샷 비교를 피한다.
- `@Modifying` 대량 UPDATE·DELETE 뒤에는 `clearAutomatically = true`로 컨텍스트를 비우거나 다시 조회한다.
- 한 트랜잭션에서 많은 행을 처리할 때는 구간마다 `flush()`와 `clear()`로 메모리를 비운다.

## interview
- **Q. 변경 감지는 어떻게 동작하나요?**
  - 엔티티를 처음 읽을 때 스냅샷을 남기고, 플러시 때 지금 값과 비교해 달라진 엔티티마다 UPDATE를 만든다.
- **Q. 플러시와 커밋은 어떻게 다른가요?**
  - 플러시는 모아 둔 변경을 SQL로 DB에 보내는 일이고, 커밋은 트랜잭션을 확정하는 일이다. 플러시는 커밋 직전과, 아직 보내지 않은 변경이 결과에 영향을 줄 JPQL 실행 직전에 일어난다.
- **Q. 같은 트랜잭션에서 같은 키로 두 번 조회하면요?**
  - 두 번째는 SQL 없이 이미 관리 중인 같은 객체를 돌려준다.

## example

```java
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Member·Quiz·QuizAttempt 엔티티는 생략
interface MemberRepository extends JpaRepository<Member, Long> {}

interface QuizRepository extends JpaRepository<Quiz, Long> {}

interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {}

@Service
class QuizAttemptService {

    private final MemberRepository members;
    private final QuizRepository quizzes;
    private final QuizAttemptRepository attempts;

    QuizAttemptService(MemberRepository members, QuizRepository quizzes, QuizAttemptRepository attempts) {
        this.members = members;
        this.quizzes = quizzes;
        this.attempts = attempts;
    }

    @Transactional
    public boolean grade(Long memberId, Long quizId, int choice) {
        Member member = members.findById(memberId).orElseThrow(); // SELECT + 스냅샷
        Member again = members.findById(memberId).orElseThrow(); // SQL 없음, 같은 객체
        System.out.println(member == again); // true

        Quiz quiz = quizzes.findById(quizId).orElseThrow();
        boolean correct = quiz.getAnswer() == choice;
        attempts.save(new QuizAttempt(member, quiz, choice, correct)); // 새 엔티티 → persist

        if (correct) {
            member.addPoint(10); // 필드만 바꾼다. save() 호출 없음
        }
        return correct;
    } // 커밋 직전 플러시: 스냅샷과 달라진 member에 UPDATE

    @Transactional(readOnly = true)
    public int point(Long memberId) {
        // 읽기 전용: 플러시 모드가 수동이라 여기서 필드를 바꿔도 DB에 반영되지 않는다
        return members.findById(memberId).orElseThrow().getPoint();
    }
}
```

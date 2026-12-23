---
name: Spring Data JPA 리포지토리와 쿼리 메서드
category: jpa
difficulty: BEGINNER
reference: https://docs.spring.io/spring-data/jpa/reference/repositories/core-concepts.html
prereq: 엔티티 매핑 (@Entity·@Id·@GeneratedValue)
---

## summary

Spring Data JPA 리포지토리는 `JpaRepository<엔티티, 키 타입>`을 상속한 인터페이스만 선언하면 스프링이 구현 객체를 만들어 주는 데이터 접근 계층이다. 저장·조회·삭제 같은 기본 메서드가 따라오고, `findByName`처럼 규칙에 맞게 지은 메서드 이름에서 쿼리를 만들어 준다.

## body

## 핵심
- `interface ConceptRepository extends JpaRepository<Concept, Long>`만 선언하면 저장(`save`), 키 조회(`findById`·`existsById`), 전체 조회(`findAll`), 삭제(`deleteById`) 같은 메서드가 바로 생긴다. 구현 클래스는 실행 시점에 스프링이 만든다.
- 쿼리 메서드는 이름을 `find…By` 뒤에 엔티티 필드 이름과 조건 키워드(`And`·`Or`·`Between`·`LessThan`·`Containing`·`OrderBy` 등)를 이어 붙여 짓는다. `countBy`·`existsBy`·`deleteBy`로 시작하는 이름도 된다.
- 이름에 쓴 필드가 엔티티에 없으면 애플리케이션이 시작할 때 실패한다. 오타가 실행 중이 아니라 기동 단계에서 드러난다.
- 이름이 너무 길어지거나 조인·집계가 필요하면 `@Query`에 JPQL(엔티티 기준 쿼리 언어)을 직접 적는다.
- 마지막 인자로 `Pageable`을 받고 `Page<T>`를 돌려주면 페이지 목록과 전체 개수 쿼리가 함께 실행된다.

## 주의
- `findById`는 `Optional`을 돌려준다. `get()`으로 바로 꺼내지 말고 `orElseThrow`로 "없음"을 업무 예외로 바꾼다.
- 리포지토리는 엔티티를 돌려주므로 컨트롤러 응답으로 그대로 내보내지 말고 DTO로 옮긴다.

## summary-beginner

리포지토리는 DB 창고의 담당 직원이에요. "이름이 이거인 카드 찾아 주세요"라고 메서드 이름으로 부탁만 적어 두면, 스프링이 그 부탁을 알아듣고 SQL을 대신 만들어 실행해 줘요.

## summary-junior

`JpaRepository`를 상속한 인터페이스로 기본 CRUD를 얻고, `findByCategoryOrderByNameAsc`처럼 이름 규칙으로 조회 조건을 선언한다. 복잡한 조건은 `@Query`의 JPQL로, 목록은 `Pageable`·`Page`로 다룬다.

## summary-senior

리포지토리 추상화는 저장소 접근을 인터페이스 선언으로 줄이고 구현을 프레임워크가 만든다. 반복 코드는 사라지지만, 생성되는 쿼리와 트랜잭션 설정이 보이지 않으므로 이름 규칙이 감당하는 범위와 넘어갈 시점을 정해 두어야 한다.

## body-beginner

도서관을 떠올려 볼게요. 책을 직접 서고에서 찾지 않고 사서에게 "제목이 '자바 입문'인 책 주세요"라고 쪽지를 건네면, 사서가 찾아서 가져다줘요.

리포지토리가 이 사서예요. 우리는 `findByName(String name)`처럼 "이름으로 찾기"라는 쪽지(메서드 이름)만 인터페이스에 적어요. 메서드 몸통은 쓰지 않아요. 스프링이 쪽지를 읽고 알맞은 SQL을 만들어 실행한 뒤 결과를 객체로 돌려줘요.

저장(`save`), 번호로 찾기(`findById`), 전부 가져오기(`findAll`) 같은 기본 부탁은 `JpaRepository`를 상속하는 것만으로 이미 준비되어 있어요.

## 용어
- 리포지토리: 엔티티를 저장하고 꺼내는 일을 맡는 인터페이스예요
- 쿼리 메서드: 이름을 규칙대로 지으면 스프링이 쿼리를 만들어 주는 메서드예요
- `Optional`: 값이 있을 수도, 없을 수도 있음을 나타내는 상자예요
- JPQL: 테이블 대신 엔티티와 필드 이름으로 쓰는 JPA의 쿼리 언어예요
- 페이지: 목록을 일정 개수씩 잘라 보여 주는 단위예요

## 언제 보게 되나
AI가 만든 스프링 부트 코드에 `spring-boot-starter-data-jpa`가 들어 있으면 `repository` 폴더에서 `extends JpaRepository`를 보게 돼요. 왜이코드는 MyBatis를 써서, 같은 자리에 SQL을 직접 적는 Mapper 인터페이스와 XML 매퍼가 있어요.

## body-junior

## 순서 (예제 `ConceptRepository`)
1. `ConceptRepository`가 `JpaRepository<Concept, Long>`을 상속한다. 첫 번째 타입 인자는 엔티티, 두 번째는 기본 키 타입이다.
2. `findByName`은 이름 조건 하나로 0건 또는 1건을 찾으므로 `Optional<Concept>`로 받는다.
3. `findByCategoryOrderByNameAsc`는 카테고리로 거르고 이름 오름차순으로 정렬한다. 결과가 여러 건이라 `List`다.
4. `existsByName`은 행을 꺼내지 않고 있는지만 확인한다. 카드를 만들기 전 중복 검사에 쓴다.
5. `findByDifficulty(…, Pageable)`은 `Page`를 돌려준다. 호출하는 쪽은 `PageRequest.of(0, 20)`처럼 페이지 번호와 크기를 넘긴다.
6. `searchByName`은 이름 규칙 대신 `@Query`에 JPQL을 적었다. 파라미터는 `@Param`으로 이름을 붙여 넘긴다.
7. `ConceptService`는 생성자로 리포지토리를 주입받아 `findById(...).orElseThrow(...)`와 `save(...)`를 쓴다.

## 핵심
- 스프링 부트는 메인 애플리케이션 클래스가 있는 패키지 아래에서 리포지토리 인터페이스를 찾아 빈으로 등록한다.
- 맨 위의 `Repository`는 메서드 없이 타입만 알리는 표시용이다. 기본 CRUD는 `CrudRepository`, 정렬·페이지는 `PagingAndSortingRepository`가 따로 맡는다(스프링 데이터 3부터 둘은 상속 관계가 아니다). `JpaRepository`는 두 기능의 `List` 반환판(`ListCrudRepository`·`ListPagingAndSortingRepository`)을 모두 상속하고 `flush`·`saveAndFlush` 같은 JPA 전용 메서드를 더한다.

## 주의
- `Page`는 개수 쿼리가 추가로 나간다. 다음 페이지가 있는지만 알면 되는 무한 스크롤이라면 `Slice`를 돌려받아 개수 쿼리를 아낀다.
- 메서드 이름 쿼리 `deleteBy…`는 대상을 먼저 조회한 뒤 한 건씩 지운다. 많은 행을 지울 때는 느리다.

## body-senior

## 설계 의도
리포지토리 추상화는 저장소마다 비슷한 CRUD 코드를 매번 쓰지 않게 하려는 것이다. 엔티티 타입과 키 타입만 알면 기본 동작을 공통 구현(`SimpleJpaRepository`)으로 처리할 수 있고, 메서드 이름 규칙은 단순 조회를 코드 없이 선언으로 끝내게 한다. 이름의 필드 경로를 기동 때 검증하므로 문자열 SQL보다 실수가 일찍 드러난다.

## 대가
- 이름 규칙은 조건이 두세 개를 넘으면 읽기 어려워진다. `findByCategoryAndDifficultyAndNameContainingOrderByNameAsc` 같은 이름은 `@Query`나 동적 조건 도구(Specification, Querydsl)로 옮길 신호다.
- 생성된 SQL이 코드에 보이지 않는다. 개발 중에는 SQL 로그를 켜서 실제 쿼리 수와 모양을 확인한다.
- 기본 CRUD 메서드는 읽기 메서드에 `readOnly` 트랜잭션이 걸려 있지만, 직접 선언한 쿼리 메서드에는 트랜잭션 설정이 따로 없다. 여러 리포지토리를 묶는 작업은 서비스 메서드에 `@Transactional`을 두어 경계를 정한다.

## 다른 선택지
- MyBatis 매퍼는 SQL을 XML에 직접 쓰므로 복잡한 조회·튜닝이 자유롭다. 대신 단순 CRUD도 SQL을 써야 한다. 왜이코드가 이 방식을 쓴다.
- 한 프로젝트에서 단순 CRUD는 JPA 리포지토리로, 통계·검색 같은 무거운 조회는 별도 조회 전용 계층으로 나누는 구성도 있다.

## 위험
- `@Query`에 문자열을 이어 붙여 조건을 만들면 SQL 인젝션 위험이 생긴다. 값은 항상 `:keyword` 같은 이름 있는 파라미터로 넘긴다.
- 기본 `findAll()`은 조건 없이 테이블 전체를 읽는다. 행이 많은 테이블에서는 페이지 버전을 쓴다.

## diagram
flowchart TD
  I[ConceptRepository 인터페이스] -->|기동 때| P[스프링이 구현 객체를 만듦]
  P --> B[기본 메서드 save·findById·findAll]
  P --> N[이름 쿼리 findByName]
  P --> Q[@Query에 적은 JPQL]
  B --> D[(DB)]
  N --> D
  Q --> D

## practice
- 조건이 한두 개인 조회는 이름 쿼리로, 조건이 길어지거나 조인·집계가 필요하면 `@Query`로 옮긴다.
- `findById`가 돌려주는 `Optional`은 `orElseThrow`로 업무 예외로 바꾼다.
- 전체 개수가 필요 없는 무한 스크롤은 `Page` 대신 `Slice`를 돌려받아 개수 쿼리를 아낀다.
- `@Query`의 값은 `:keyword` 같은 이름 있는 파라미터로 받고 `@Param`으로 이름을 맞춘다.

## interview
- **Q. 구현 없이 인터페이스만 있는데 어떻게 동작하나요?**
  - 스프링이 실행 시점에 구현 객체를 만든다. 기본 CRUD는 공통 구현이 처리하고, 이름 쿼리는 메서드 이름을 해석해 쿼리를 만든다.
- **Q. 메서드 이름에 엔티티에 없는 필드를 쓰면 어떻게 되나요?**
  - 애플리케이션이 시작할 때 실패한다. 오타가 실행 중이 아니라 기동 단계에서 드러난다.
- **Q. `Page`와 `Slice`는 어떻게 다른가요?**
  - `Page`는 전체 개수 쿼리를 함께 실행하고, `Slice`는 다음 페이지가 있는지만 알아 개수 쿼리를 아낀다.

## example

```java
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Service;

// Concept 엔티티(id·name·category·difficulty)는 생략
interface ConceptRepository extends JpaRepository<Concept, Long> {

    Optional<Concept> findByName(String name); // where name = ?

    List<Concept> findByCategoryOrderByNameAsc(String category); // where category = ? order by name

    boolean existsByName(String name);

    Page<Concept> findByDifficulty(String difficulty, Pageable pageable); // 목록 + 개수 쿼리

    // 이름 규칙으로 표현하기 어려우면 JPQL을 직접 쓴다
    @Query("select c from Concept c where c.name like concat('%', :keyword, '%')")
    List<Concept> searchByName(@Param("keyword") String keyword);
}

@Service
class ConceptService {

    private final ConceptRepository concepts;

    ConceptService(ConceptRepository concepts) {
        this.concepts = concepts;
    }

    Concept get(Long id) {
        return concepts.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("카드가 없습니다: " + id));
    }

    Concept create(String name, String category, String difficulty) {
        if (concepts.existsByName(name)) {
            throw new IllegalStateException("이미 있는 카드 이름입니다: " + name);
        }
        return concepts.save(new Concept(name, category, difficulty));
    }
}
```

---
name: 지연 로딩과 fetch join (JPA N+1 해결)
category: jpa
difficulty: SENIOR
reference: https://docs.spring.io/spring-data/jpa/reference/jpa/query-methods.html#jpa.entity-graph
prereq: N+1 쿼리 문제, 연관관계 매핑 (@ManyToOne·@OneToMany)
ncs: 2001020205_23v6, 2001020211_23v6, 2001020408_19v4
---

## summary

JPA는 지연 로딩(LAZY)으로 둔 연관 엔티티를 처음 접근하는 순간에 따로 SELECT해서 채운다. 목록을 돌며 연관에 접근하면 이 추가 조회가 행 수만큼 쌓이므로, 그 화면에 필요한 연관만 JPQL의 `join fetch`나 `@EntityGraph`로 첫 쿼리에서 함께 읽도록 쿼리마다 정한다.

## body

## 핵심
- 지연 로딩 필드는 처음에 대리 객체(프록시)나 빈 껍데기 컬렉션으로 채워진다. 실제 값이 필요한 첫 접근 때 SELECT가 한 번 나간다.
- 매핑을 즉시 로딩(EAGER)으로 바꿔도 해결되지 않는다. JPQL·메서드 이름 쿼리는 먼저 목록만 읽고, 그 뒤에 즉시 로딩 연관을 행마다 따로 채우기 때문이다. 연관은 LAZY로 두고 쿼리 단위로 함께 읽을 범위를 정한다.
- `join fetch`는 조인한 연관을 결과 엔티티에 채워 넣으라는 JPQL 지시다. SQL 한 번으로 분석과 작성자를 같이 가져온다.
- 스프링 데이터의 `@EntityGraph(attributePaths = "member")`는 메서드 이름 쿼리에도 같은 효과를 준다. JPQL을 쓰지 않고 함께 읽을 경로만 적는다.
- 컬렉션 연관을 fetch join하면 부모 행이 자식 수만큼 늘어난다. Hibernate 6은 결과 엔티티의 중복을 알아서 없애 준다.

## 주의
- 컬렉션 fetch join과 페이지 조회를 같이 쓰면 Hibernate가 SQL에 LIMIT을 걸지 못하고 전체를 메모리로 읽은 뒤 잘라 낸다. 기본값으로는 경고 로그(`HHH90003004`)만 남으므로, `hibernate.query.fail_on_pagination_over_collection_fetch`를 켜 두면 예외로 바로 드러난다.
- `List` 타입 컬렉션 두 개를 한 쿼리에서 fetch join하면 `MultipleBagFetchException`이 난다.

## summary-beginner

지연 로딩은 "필요할 때 꺼내 오기"예요. 편하지만 목록을 하나씩 볼 때마다 창고에 다녀오면 느려져요. fetch join은 처음 갈 때 같이 쓸 물건까지 한 번에 챙겨 오라는 부탁이에요.

## summary-junior

연관은 `FetchType.LAZY`로 두고, 목록 쿼리에서 쓸 연관만 `join fetch` 또는 `@EntityGraph`로 함께 읽는다. to-one 연관은 페이지 조회와 같이 써도 되지만, 컬렉션은 페이지 조회 대신 배치 로딩이나 키 목록 조회로 나눈다.

## summary-senior

로딩 전략을 매핑에 고정하지 않고 유스케이스(쿼리)마다 정하는 것이 핵심이다. fetch join은 SQL 수를 하나로 줄이지만 행 증가·페이지 조회·다중 컬렉션 제약이 있어, to-one은 fetch join, 컬렉션은 배치 로딩이라는 식으로 나눠 쓴다.

## body-beginner

도서관에서 책 20권의 저자 소개를 읽어야 한다고 해 볼게요. 책 목록을 받은 뒤 저자 소개가 필요할 때마다 서고에 한 번씩 다녀오면 스무 번을 오가야 해요. 처음 갈 때 "저자 소개도 같이 가져다주세요"라고 하면 한 번에 끝나요.

JPA의 지연 로딩이 "필요할 때마다 서고에 다녀오기"예요. 분석 목록을 불러온 뒤 화면에 작성자 닉네임을 쓰려고 `analysis.getMember().getNickname()`을 부르면, 분석마다 회원 조회가 한 번씩 더 나가요.

fetch join은 "같이 가져다주세요"예요. 쿼리에 `join fetch`를 적거나 리포지토리 메서드에 `@EntityGraph`를 붙이면 분석과 작성자를 한 번에 읽어 와요.

## 용어
- 지연 로딩: 연결된 엔티티를 실제로 쓸 때 읽어 오는 방식이에요
- 즉시 로딩: 엔티티를 읽을 때 연결된 엔티티도 바로 읽는 방식이에요
- 프록시: 진짜 엔티티 대신 자리를 지키다가 처음 쓸 때 값을 채우는 대리 객체예요
- fetch join: 연결된 엔티티를 같은 쿼리에서 함께 채워 오라는 JPQL 지시예요
- N+1: 목록 1번에 행마다 추가 조회 N번이 붙는 문제예요

## 언제 보게 되나
AI가 만든 JPA 코드(`spring-boot-starter-data-jpa`)에서 목록 화면이 느리거나 SQL 로그에 같은 SELECT가 줄줄이 찍히면 이 카드를 떠올려요. 왜이코드는 MyBatis를 써서 같은 문제를 조인 SQL과 `resultMap`으로 풀어요.

## body-junior

## 순서 (예제 `FeedService`)
1. `findByStatus`는 분석 목록만 읽는다. `member`가 LAZY라 각 분석의 작성자는 프록시다.
2. `recentSlow`가 목록을 돌며 `a.getMember().getNickname()`을 부를 때마다 회원 SELECT가 하나씩 나간다. 분석 20개면 1 + 20번이다.
3. `findWithMemberByStatus`는 `join fetch a.member`로 분석과 회원을 SQL 한 번에 읽는다. `recentFast`에서 닉네임을 읽어도 추가 쿼리가 없다.
4. `findTop20ByOrderByCreatedAtDesc`는 이름 쿼리에 `@EntityGraph`를 붙여 같은 효과를 낸다. to-one 연관이라 행 수가 늘지 않아 개수 제한과 함께 써도 된다.
5. `findWithFilesById`는 컬렉션 fetch join이다. 분석 하나의 상세처럼 부모가 한 건일 때 쓰고, 목록·페이지 조회에는 쓰지 않는다. 그냥 `join fetch`면 파일이 없는 분석은 아예 조회되지 않으므로 `left join fetch`로 쓴다.

## 핵심
- `@EntityGraph`의 기본 `type`은 `FETCH`로, 그래프에 적은 경로는 즉시 읽고 나머지는 지연으로 다룬다. `LOAD`는 적지 않은 속성을 매핑에 정한 방식대로 둔다.
- 컬렉션을 목록에서 함께 읽어야 하면 `spring.jpa.properties.hibernate.default_batch_fetch_size`(또는 `@BatchSize`)로 배치 로딩을 켠다. 첫 접근 때 여러 부모의 자식을 `IN` 조건 한 번으로 읽어 쿼리 수가 1 + N에서 1 + N/배치 크기로 준다.

## 주의
- 영속성 컨텍스트가 닫힌 뒤(OSIV를 껐다면 트랜잭션이 끝난 뒤) 프록시에 처음 접근하면 `LazyInitializationException`이 난다. 서비스 안에서 DTO로 옮겨 내보낸다.

## body-senior

## 설계 의도
JPA는 매핑에 로딩 방식을 적게 하지만, 화면마다 필요한 연관은 다르다. 매핑은 가장 보수적인 LAZY로 두고, 쿼리를 만드는 쪽이 "이번에는 여기까지 읽는다"를 fetch join이나 엔티티 그래프로 정하게 한 것이다. 스프링 데이터의 `@EntityGraph`는 이 선택을 리포지토리 메서드 선언에 붙여 JPQL 없이도 표현하게 한다.

## 대가
- fetch join은 결과 행을 연관 크기만큼 부풀린다. 컬렉션 두 개를 함께 읽으면 곱으로 늘어 전송량이 커진다(Hibernate는 `List` 두 개면 아예 거부한다). `Set`으로 바꿔 예외만 피하면 곱 문제는 그대로다.
- 컬렉션 fetch join은 SQL 단계에서 페이지를 자를 수 없다. 페이지가 필요하면 부모 키만 페이지 조회하고 자식은 배치 로딩이나 `IN` 조회로 따로 읽는다.

## 다른 선택지
- 화면 전용 DTO 조회: JPQL 생성자 식이나 인터페이스 프로젝션으로 필요한 컬럼만 읽으면 엔티티·프록시·스냅샷이 생기지 않는다. 읽기 전용 목록에 잘 맞는다.
- MyBatis는 조인 SQL과 중첩 `resultMap`으로 같은 결과를 만든다. 쿼리 수가 코드에 드러나는 대신 연관 매핑을 직접 관리한다.

## 위험
- 스프링 부트는 OSIV(`spring.jpa.open-in-view`)를 기본으로 켜 둔다. 이때는 뷰·컨트롤러에서도 지연 로딩이 동작해 N+1이 오류 없이 숨고, 요청이 끝날 때까지 DB 커넥션을 붙잡는다. 끄고 서비스 안에서 필요한 연관을 미리 읽는 편이 안전하다.
- 개발 데이터가 적으면 N+1이 드러나지 않는다. 테스트에서 실행된 SQL 수를 세거나, 개발 환경에서 SQL 로그로 목록 화면의 쿼리 수를 확인한다.

## diagram
sequenceDiagram
participant S as 서비스
participant H as 하이버네이트
participant D as DB
S->>H: findByStatus
H->>D: 분석 목록 SELECT 1번
loop 분석마다
S->>H: getMember().getNickname()
H->>D: 회원 SELECT 1번씩
end
S->>H: findWithMemberByStatus
H->>D: join fetch로 분석과 회원 SELECT 1번
H-->>S: 회원이 채워진 분석 목록

## practice
- 연관은 `FetchType.LAZY`로 두고, 목록 화면마다 필요한 연관만 `join fetch`나 `@EntityGraph`로 함께 읽는다.
- to-one 연관의 fetch join은 개수 제한과 함께 써도 되지만, 컬렉션 fetch join은 상세 한 건에만 쓰고 목록은 배치 로딩(`default_batch_fetch_size`)으로 읽는다.
- `hibernate.query.fail_on_pagination_over_collection_fetch`를 켜 두면 컬렉션 fetch join과 페이지 조회를 섞은 쿼리가 예외로 바로 드러난다.
- 개발 중에는 SQL 로그를 켜고 목록 화면 한 번에 쿼리가 몇 개 나가는지 센다.

## interview
- **Q. N+1 문제는 왜 생기나요?**
  - 목록을 먼저 한 번 읽고, 지연 로딩 연관에 행마다 처음 접근할 때 SELECT가 하나씩 더 나가기 때문이다.
- **Q. 연관을 EAGER로 바꾸면 해결되지 않나요?**
  - JPQL·이름 쿼리는 목록을 먼저 읽은 뒤 즉시 로딩 연관을 행마다 따로 채우므로 쿼리 수가 줄지 않는다. 매핑은 LAZY로 두고 쿼리마다 함께 읽을 범위를 정한다.
- **Q. 컬렉션 fetch join과 페이지 조회를 같이 쓰면 어떻게 되나요?**
  - Hibernate가 조건에 맞는 결과를 전부 읽은 뒤 메모리에서 개수를 자른다. 그래서 컬렉션 fetch join에는 페이지 조회를 붙이지 않고, 컬렉션은 배치 로딩처럼 따로 읽는다.

## example

```java
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Analysis(member: @ManyToOne LAZY, files: @OneToMany)·Member 엔티티는 생략
interface AnalysisRepository extends JpaRepository<Analysis, Long> {

    List<Analysis> findByStatus(String status); // 목록만 읽는다. member는 프록시

    @Query("select a from Analysis a join fetch a.member where a.status = :status")
    List<Analysis> findWithMemberByStatus(@Param("status") String status); // SQL 1번

    @EntityGraph(attributePaths = "member") // 이름 쿼리 + 함께 읽을 경로
    List<Analysis> findTop20ByOrderByCreatedAtDesc();

    // 컬렉션 fetch join: 행이 파일 수만큼 는다. 한 건 상세에만 쓴다
    // left: 파일이 하나도 없는 분석도 결과에 남긴다
    @Query("select a from Analysis a left join fetch a.files where a.id = :id")
    Optional<Analysis> findWithFilesById(@Param("id") Long id);
}

record FeedItem(Long analysisId, String nickname) {}

@Service
class FeedService {

    private final AnalysisRepository analyses;

    FeedService(AnalysisRepository analyses) {
        this.analyses = analyses;
    }

    @Transactional(readOnly = true)
    public List<FeedItem> recentSlow() { // 1 + N: 분석마다 회원 SELECT
        List<FeedItem> items = new ArrayList<>();
        for (Analysis a : analyses.findByStatus("DONE")) {
            items.add(new FeedItem(a.getId(), a.getMember().getNickname()));
        }
        return items;
    }

    @Transactional(readOnly = true)
    public List<FeedItem> recentFast() { // 1: 회원이 이미 채워져 있다
        List<FeedItem> items = new ArrayList<>();
        for (Analysis a : analyses.findWithMemberByStatus("DONE")) {
            items.add(new FeedItem(a.getId(), a.getMember().getNickname()));
        }
        return items;
    }
}
```

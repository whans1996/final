---
name: 연관관계 매핑 (@ManyToOne·@OneToMany)
category: jpa
difficulty: JUNIOR
reference: https://docs.hibernate.org/orm/7.0/userguide/html_single/Hibernate_User_Guide.html#associations
prereq: 엔티티 매핑 (@Entity·@Id·@GeneratedValue), 기본 키와 외래 키
---

## summary

연관관계 매핑은 외래 키로 이어진 두 테이블을 엔티티끼리 객체 참조로 잇는 JPA 설정이다. 외래 키를 가진 쪽에 `@ManyToOne`을 두어 관계의 주인으로 삼고, 반대쪽 목록은 `@OneToMany(mappedBy = ...)`로 읽기용 거울처럼 선언한다. 외래 키 값은 주인 쪽 필드만 보고 정해진다.

## body

## 핵심
- `@ManyToOne` + `@JoinColumn(name = "member_id")`은 "분석 여러 개가 회원 한 명에 속한다"를 뜻하고, 그 엔티티 테이블의 외래 키 컬럼과 짝이 된다.
- 양방향으로 만들려면 반대쪽에 `@OneToMany(mappedBy = "member")`를 둔다. `mappedBy`는 "외래 키는 상대 엔티티의 `member` 필드가 관리한다"는 표시다.
- 관계의 주인은 외래 키가 있는 쪽(`@ManyToOne`)이다. 목록 쪽 컬렉션에만 추가하고 주인 쪽 필드를 비워 두면 외래 키가 저장되지 않는다.
- 기본 로딩 방식은 `@ManyToOne`이 즉시(EAGER), `@OneToMany`가 지연(LAZY)이다. 필요할 때만 읽도록 `@ManyToOne(fetch = FetchType.LAZY)`로 바꿔 두는 방식을 권한다.
- 부모가 자식의 생명주기를 맡는 관계(분석과 분석 파일)에는 `cascade = CascadeType.ALL`과 `orphanRemoval = true`를 쓴다. 부모를 저장·삭제하면 자식도 따라가고, 목록에서 뺀 자식은 플러시 때 삭제된다.

## 주의
- 양방향 관계에서 `toString`이나 JSON 변환이 서로를 계속 따라가면 무한 반복이 된다. 응답은 DTO로 옮겨서 내보낸다.
- 여러 부모가 함께 쓰는 엔티티(회원)에는 삭제 전파(`REMOVE`)를 걸지 않는다.

## summary-beginner

연관관계 매핑은 "이 분석은 저 회원 것"처럼 두 표의 연결을 자바 객체끼리의 연결로 바꿔 주는 설정이에요. `analysis.getMember()`로 바로 회원 객체를 꺼낼 수 있게 돼요.

## summary-junior

외래 키 쪽 엔티티에 `@ManyToOne`·`@JoinColumn`을 두어 관계의 주인으로 삼고, 필요하면 반대쪽에 `@OneToMany(mappedBy)`를 둔다. `@ManyToOne`은 지연 로딩으로 바꾸고, 양방향은 편의 메서드로 두 쪽을 함께 맞춘다.

## summary-senior

연관관계 매핑은 테이블의 외래 키 하나를 객체 쪽 참조 두 개로 펼친다. 이 비대칭 때문에 주인 쪽만 외래 키를 정하고, 로딩 시점·전파·고아 삭제 규칙이 쿼리 수와 데이터 생명주기를 결정한다.

## body-beginner

반 출석부와 학생 명찰을 떠올려 볼게요. 학생 명찰에는 "3반"이라고 반 번호가 적혀 있어요. 반 출석부에는 학생 목록이 있지만, 학생이 몇 반인지 정하는 건 명찰에 적힌 번호예요.

DB도 같아요. 분석 표의 `member_id` 칸(외래 키)이 이 분석이 누구 것인지 정해요. JPA에서는 분석 클래스에 `@ManyToOne`으로 회원을 연결하는데, 이게 명찰이에요. 회원 클래스에 분석 목록을 `@OneToMany`로 둘 수도 있지만, 이건 출석부처럼 보여 주기만 할 뿐 소속을 정하지는 않아요.

그래서 새 분석을 만들 때는 반드시 분석 쪽에 회원을 넣어 줘야 저장이 제대로 돼요.

## 용어
- 연관관계: 두 엔티티가 서로를 가리키는 연결이에요
- 외래 키: 다른 표의 기본 키를 가리키는 칸이에요
- 관계의 주인: 외래 키 값을 정하는 쪽이에요. 보통 `@ManyToOne`이 있는 쪽이에요
- 양방향: 두 엔티티가 서로를 필드로 가진 관계예요
- 지연 로딩: 연결된 객체를 실제로 쓸 때 DB에서 읽어 오는 방식이에요

## 언제 보게 되나
AI가 만든 JPA 코드(`spring-boot-starter-data-jpa`)에서 게시글·댓글, 주문·주문 상품 같은 엔티티를 열면 `@ManyToOne`과 `@OneToMany`를 보게 돼요. 왜이코드는 MyBatis를 써서, 같은 연결을 `resultMap`의 `<association>`·`<collection>`으로 직접 매핑해요.

## body-junior

## 순서 (예제 `Analysis`·`AnalysisFile`)
1. `Analysis.member`에 `@ManyToOne(fetch = FetchType.LAZY)`와 `@JoinColumn(name = "member_id")`를 붙인다. 분석 테이블의 `member_id` 외래 키가 이 필드와 짝이 되고, 회원은 실제로 쓸 때 읽는다.
2. `Analysis.files`는 `@OneToMany(mappedBy = "analysis")`다. 외래 키는 `AnalysisFile.analysis` 필드가 정한다.
3. `cascade = CascadeType.ALL`이라 분석을 저장하면 목록의 파일도 함께 저장되고, `orphanRemoval = true`라 목록에서 뺀 파일은 플러시 때 삭제된다.
4. `addFile`은 편의 메서드다. 목록에 넣는 일과 `file.assignTo(this)`로 주인 쪽 필드를 채우는 일을 한 번에 해서, 둘 중 하나를 빠뜨리는 실수를 막는다.
5. 리포지토리의 `findByMember_Id`는 `member` 연관을 따라가 회원 키로 거른다. 밑줄은 "여기서 연관 필드로 들어간다"는 경계 표시다.

## 핵심
- 쿼리 메서드 이름은 연관 필드를 따라 들어갈 수 있다. 이름이 겹쳐 경로를 잘못 해석할 수 있을 때는 `findByMember_Nickname`처럼 밑줄로 경계를 직접 정한다.
- 단방향 `@OneToMany`만 두고 `mappedBy`도 `@JoinColumn`도 없으면 Hibernate는 두 테이블을 잇는 별도 연결 테이블이 있다고 보고 매핑한다. 의도와 다른 스키마가 되기 쉽다.

## 주의
- 지연 로딩 필드는 처음에 대리 객체(프록시)로 채워진다. 영속성 컨텍스트가 닫힌 뒤(OSIV를 껐다면 트랜잭션이 끝난 뒤) 처음 접근하면 `LazyInitializationException`이 난다.
- 컬렉션 필드는 선언과 동시에 빈 목록으로 초기화해 `null` 확인을 없앤다.

## body-senior

## 설계 의도
테이블은 외래 키 한 곳으로 관계를 표현하지만, 객체는 양쪽에서 서로를 가리킬 수 있다. JPA는 이 차이를 "주인 한 쪽만 외래 키를 쓴다"는 규칙으로 정리했다. 반대쪽은 탐색 편의를 위한 읽기 전용 경로라서, 같은 관계를 두 번 UPDATE하는 일을 막는다.

## 대가
- 양방향은 메모리의 두 참조를 개발자가 맞춰야 한다. 편의 메서드 없이 한쪽만 고치면 같은 트랜잭션 안에서 객체 그래프와 DB가 어긋난다.
- 연관을 따라가는 코드는 짧지만 SQL 수가 보이지 않는다. 목록을 돌며 `getMember()`를 부르면 행마다 조회가 더 나갈 수 있으므로, 목록 조회는 fetch join 같은 방법으로 필요한 연관을 미리 읽는다.

## 다른 선택지
- 꼭 필요한 방향만 둔다. 회원 → 분석 목록 탐색이 없다면 `@ManyToOne` 단방향으로 충분하고, 목록은 `findByMember_Id` 같은 쿼리로 가져온다.
- 다른 집합(회원과 분석처럼 생명주기가 다른 묶음)은 객체 참조 대신 키 값(`Long memberId`)만 들고 있게 해 결합을 낮추기도 한다.

## 위험
- `@ManyToOne`에 `CascadeType.REMOVE`·`ALL`을 걸면 분석 하나를 지울 때 회원까지 지우려 한다. 전파는 부모 → 자식 방향에만 둔다.
- `orphanRemoval`은 목록에서 빠진 자식을 다음 플러시 때 DELETE한다. 다른 부모로 옮기려고 목록에서 먼저 뺀 자식도 고아로 보고 지울 수 있다.

## diagram
flowchart LR
  A[Analysis.member 필드] -->|@JoinColumn 외래 키를 정함| FK[(analyses.member_id)]
  FK --> PK[(members.id)]
  M[Member.analyses 목록] -.->|mappedBy 읽기 전용| A

## practice
- 외래 키가 있는 쪽에 `@ManyToOne(fetch = FetchType.LAZY)`와 `@JoinColumn`을 두고, 반대쪽 목록은 그 방향 탐색이 정말 필요할 때만 `mappedBy`로 더한다.
- 양방향이면 편의 메서드 하나로 목록 추가와 주인 쪽 필드 채우기를 함께 한다.
- `cascade`와 `orphanRemoval`은 부모가 생명주기를 맡는 자식(분석과 분석 파일)에만 걸고, 여러 부모가 함께 쓰는 엔티티에는 걸지 않는다.

## interview
- **Q. 연관관계의 주인은 무엇이고 왜 필요한가요?**
  - 외래 키 값을 정하는 쪽으로, 보통 `@ManyToOne`이 있는 엔티티다. 객체는 양쪽에서 서로를 가리키지만 외래 키는 하나라서, 한 쪽만 값을 정하게 해야 같은 관계를 두 번 쓰지 않는다.
- **Q. `mappedBy` 쪽 목록에만 추가하고 저장하면 어떻게 되나요?**
  - 주인 쪽 필드가 비어 있어 외래 키가 저장되지 않는다.
- **Q. 단방향 `@OneToMany`만 두면 무엇이 달라지나요?**
  - `mappedBy`도 `@JoinColumn`도 없으면 Hibernate가 두 테이블을 잇는 연결 테이블이 있다고 보고 매핑해서, 의도와 다른 스키마가 되기 쉽다.

## example

```java
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
class Analysis {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY) // 관계의 주인: member_id 값을 정한다
    @JoinColumn(name = "member_id", nullable = false)
    private Member member; // Member 엔티티는 생략

    @OneToMany(mappedBy = "analysis", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AnalysisFile> files = new ArrayList<>(); // 읽기용 거울

    protected Analysis() {}

    Analysis(Member member) {
        this.member = member;
    }

    void addFile(AnalysisFile file) { // 두 쪽을 함께 맞추는 편의 메서드
        files.add(file);
        file.assignTo(this);
    }
}

@Entity
class AnalysisFile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    private String path;

    protected AnalysisFile() {}
    AnalysisFile(String path) { this.path = path; }

    void assignTo(Analysis analysis) {
        this.analysis = analysis;
    }
}

interface AnalysisRepository extends JpaRepository<Analysis, Long> {
    List<Analysis> findByMember_Id(Long memberId); // member 연관을 따라가 회원 키로 거른다
}
```

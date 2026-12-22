---
name: 엔티티 매핑 (@Entity·@Id·@GeneratedValue)
category: jpa
difficulty: BEGINNER
reference: https://docs.spring.io/spring-data/jpa/reference/jpa/entity-persistence.html
prereq: 기본 키와 외래 키
---

## summary

엔티티 매핑은 자바 클래스 하나를 DB 테이블 하나에 대응시키는 JPA 설정이다. `@Entity`로 관리 대상임을 알리고, `@Id`로 기본 키 필드를 정하고, `@GeneratedValue`로 키 값을 누가 만들지 정한다. SQL은 JPA 구현체(보통 Hibernate)가 이 정보를 보고 만든다.

## body

## 핵심
- `@Entity`가 붙은 클래스는 JPA가 객체와 행을 오가며 다루는 대상이 된다. 기본 키 필드(`@Id`)가 반드시 있어야 한다.
- 테이블 이름은 `@Table(name = "members")`로, 컬럼 세부 사항은 `@Column(nullable = false, length = 30)`처럼 정한다. 적지 않으면 필드 이름에서 컬럼 이름을 만든다.
- `@GeneratedValue(strategy = GenerationType.IDENTITY)`는 MySQL의 `AUTO_INCREMENT`에 키 생성을 맡긴다. 이때 키는 INSERT가 실행돼야 정해지므로 저장 직후에 INSERT가 바로 나간다.
- JPA는 조회 결과로 객체를 만들 때 인자 없는 생성자를 쓴다. 밖에서 함부로 부르지 못하게 `protected`로 두는 방식을 많이 쓴다.
- enum 필드는 `@Enumerated(EnumType.STRING)`으로 이름을 저장한다. 기본값 `ORDINAL`은 순서 번호를 저장해서 상수 순서가 바뀌면 기존 데이터의 뜻이 바뀐다.

## 주의
- 스프링 데이터의 `save()`는 처음 보는 엔티티면 `persist`, 이미 저장된 적 있는 엔티티면 `merge`를 부른다. 그 판단은 래퍼 타입 `@Version` 필드가 있으면 그 값이, 없으면 id가 `null`인지가 기준이다. 그래서 키를 직접 채워 넣는 엔티티는 `merge` 쪽으로 가서 INSERT 전에 SELECT가 한 번 더 나갈 수 있다.
- `@Column(nullable = false)`는 스키마를 만들 때 쓰는 정보에 가깝다. 사용자 입력 검증은 Bean Validation에 맡긴다.

## summary-beginner

엔티티는 "이 클래스는 저 표(테이블)와 짝이에요"라고 이름표를 붙인 클래스예요. 이름표를 붙여 두면 JPA가 객체를 표의 한 줄로 저장하고, 표의 한 줄을 다시 객체로 꺼내 줘요.

## summary-junior

`@Entity`·`@Table`·`@Column`으로 클래스와 테이블의 대응을 선언하고, `@Id`·`@GeneratedValue`로 기본 키와 생성 전략을 정한다. MySQL에서는 보통 `IDENTITY`를 쓰고, enum은 `EnumType.STRING`으로 저장한다.

## summary-senior

엔티티 매핑은 객체 모델과 테이블 구조의 차이를 애너테이션 메타데이터로 메운다. SQL을 직접 쓰지 않는 대신, 키 생성 전략·새 엔티티 판단·생성자 규칙 같은 숨은 동작이 INSERT 시점과 쿼리 수를 좌우한다.

## body-beginner

학교 출석부를 떠올려 볼게요. 출석부에는 칸(번호, 이름, 반)이 정해져 있고, 학생 한 명이 한 줄을 차지해요. DB 테이블도 똑같이 생겼어요.

자바에서는 학생 한 명을 객체로 다뤄요. 객체를 출석부 한 줄로 옮겨 적는 일을 매번 손으로 하면 번거롭겠죠. 그래서 클래스에 `@Entity`라는 이름표를 붙여 "이 클래스는 출석부와 짝"이라고 알려 줘요. 그러면 JPA가 필드를 칸에 맞춰 대신 적어 줘요.

출석부의 번호처럼 한 줄을 콕 집어 주는 값이 필요해요. 그 필드에 `@Id`를 붙이고, 번호를 DB가 알아서 1, 2, 3 매기게 하려면 `@GeneratedValue`를 함께 붙여요.

## 용어
- 엔티티: `@Entity`가 붙어서 테이블 한 줄과 짝이 되는 클래스예요
- JPA: 자바 객체를 DB에 저장하고 꺼내는 방법을 정한 표준이에요. 실제 일은 Hibernate 같은 구현체가 해요
- 기본 키: 한 줄을 다른 줄과 구별하는 값이에요. 겹치면 안 돼요
- 매핑: 클래스의 필드와 테이블의 칸을 짝지어 주는 일이에요
- 애너테이션: `@`로 시작해서 코드에 정보를 붙이는 표시예요

## 언제 보게 되나
AI가 만든 스프링 부트 프로젝트의 의존성에 `spring-boot-starter-data-jpa`가 들어 있다면 `domain`이나 `entity` 폴더에서 `@Entity` 클래스를 보게 돼요. 왜이코드는 JPA 대신 MyBatis를 써서, 같은 일을 SQL을 직접 적은 매퍼와 결과 매핑으로 해요.

## body-junior

## 순서 (예제 `Member`)
1. `@Entity`와 `@Table(name = "members")`로 이 클래스가 `members` 테이블과 짝임을 선언한다.
2. `id` 필드에 `@Id`와 `@GeneratedValue(strategy = GenerationType.IDENTITY)`를 붙인다. 래퍼 타입 `Long`이라서 아직 저장 전인 객체는 `null`로 구별된다.
3. `email`·`nickname`에 `@Column`으로 NOT NULL·길이·유일 조건을 적는다. 스키마 자동 생성을 켰을 때 DDL에 반영된다.
4. `level`은 `@Enumerated(EnumType.STRING)`으로 `"JUNIOR"` 같은 문자열로 저장한다.
5. `createdAt`은 `@Column`이 없어도 매핑된다. 스프링 부트의 기본 이름 전략이 낙타 표기를 밑줄 표기로 바꿔 `created_at` 컬럼에 대응시킨다.
6. `protected Member()`는 JPA용이고, 코드에서는 값을 받는 생성자로만 만든다. 세터 대신 `changeLevel` 같은 의도가 드러나는 메서드로 값을 바꾼다.

## 핵심
- `GenerationType.AUTO`(기본값)는 구현체가 전략을 고른다. Hibernate 6은 MySQL에서 시퀀스를 흉내 내는 별도 테이블을 쓸 수 있으므로, `AUTO_INCREMENT` 컬럼을 쓰려면 `IDENTITY`를 명시한다.
- 엔티티 클래스와 그 메서드에는 `final`을 붙이지 않는다. 구현체가 지연 로딩용 대리 객체(프록시)를 하위 클래스로 만들어 메서드를 덮어쓰기 때문이다. 매핑된 필드도 JPA가 조회 후 값을 채워 넣어야 하므로 `final`로 두지 않는다.

## 주의
- `IDENTITY` 전략은 키를 받으려고 INSERT를 즉시 실행하므로 Hibernate의 INSERT 묶음 처리(batch)를 쓸 수 없다.
- `@Data`처럼 모든 필드의 세터와 `equals`를 만드는 Lombok 애너테이션을 엔티티에 그대로 붙이지 않는다. 식별자가 바뀌는 시점과 연관 필드 때문에 비교와 출력이 엉킨다.

## body-senior

## 설계 의도
JPA는 테이블 구조를 클래스 선언 옆에 두어 객체 중심으로 코드를 쓰게 한다. 컬럼 목록·INSERT 문·결과 매핑을 손으로 맞추지 않아도 되고, 필드를 추가하면 SQL이 같이 바뀐다. 대신 SQL을 만드는 주체가 구현체로 넘어가므로, 어떤 문장이 언제 나가는지는 설정과 규칙으로 읽어 내야 한다.

## 대가
- 키 생성 전략이 쓰기 성능을 정한다. `IDENTITY`는 저장마다 왕복이 생기고 묶음 INSERT가 막힌다. 대량 적재가 잦다면 시퀀스 계열 전략이나 별도 적재 경로를 검토한다.
- 버전 필드가 없으면 새 엔티티 판단이 id 값에 기대므로, 업무 키(예: 외부 시스템이 준 문자열 ID)를 기본 키로 직접 넣으면 `save()`가 병합 경로로 가서 SELECT 후 INSERT가 된다. 스프링 데이터는 `Persistable` 인터페이스의 `isNew()`로 판단을 넘겨받는 방법을 제공한다.

## 다른 선택지
- MyBatis처럼 SQL과 결과 매핑을 직접 쓰는 방식은 쿼리가 눈에 보이고 튜닝이 쉽지만, 컬럼이 늘 때마다 SQL과 매핑을 같이 고쳐야 한다. 왜이코드가 이 방식을 쓴다.
- 운영 스키마는 `ddl-auto` 자동 생성 대신 Flyway 같은 마이그레이션 도구로 관리하고, 엔티티 매핑은 그 스키마에 맞추는 편이 안전하다.

## 위험
- `ORDINAL` 저장은 enum 상수 사이에 값 하나를 끼우는 순간 기존 행의 의미를 조용히 바꾼다. 오류 없이 잘못된 데이터가 남으므로 처음부터 `STRING`으로 둔다.
- `equals`·`hashCode`를 생성 키로 구현하면 저장 전후로 값이 달라져, 해시 집합에 넣어 둔 엔티티를 다시 찾지 못할 수 있다.

## diagram
flowchart LR
  C[Member 클래스] -->|@Entity와 @Table| T[(members 테이블)]
  I[id 필드] -->|@Id와 IDENTITY| K[AUTO_INCREMENT 기본 키]
  N[nickname 필드] -->|@Column| NC[nickname 컬럼]
  E[level 필드] -->|EnumType.STRING| S[문자열 JUNIOR로 저장]

## practice
- MySQL `AUTO_INCREMENT` 컬럼을 쓰면 `GenerationType.IDENTITY`를 명시한다. `AUTO`는 구현체가 전략을 고른다.
- enum 필드는 `@Enumerated(EnumType.STRING)`으로 이름을 저장한다.
- 인자 없는 생성자는 Hibernate와 Jakarta Persistence가 요구하며 `public`이나 `protected`로 둔다.
- 자동 스키마 생성은 테스트·프로토타입에 쓰고, 운영 스키마는 증분 마이그레이션 스크립트로 관리하며 엔티티 매핑을 그 스키마에 맞춘다.

## interview
- **Q. 기본 키 필드를 왜 `long`이 아니라 `Long`으로 두나요?**
  - 저장 전 객체를 `null`로 구별할 수 있어서다. 버전 필드가 없으면 스프링 데이터의 `save()`가 이 값으로 새 엔티티인지 판단한다.
- **Q. `IDENTITY` 전략의 대가는 무엇인가요?**
  - 키를 받으려고 INSERT를 바로 실행하므로 Hibernate의 INSERT 묶음 처리를 쓸 수 없다.
- **Q. `EnumType.ORDINAL`이 위험한 이유는요?**
  - 순서 번호를 저장해서, 상수 사이에 값을 하나 끼우면 기존 행의 뜻이 오류 없이 바뀐다.

## example

```java
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "members")
class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // MySQL AUTO_INCREMENT에 맡긴다
    private Long id; // 저장 전에는 null

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false, length = 30)
    private String nickname;

    @Enumerated(EnumType.STRING) // 순서 번호 대신 "JUNIOR" 같은 이름으로 저장
    @Column(nullable = false, length = 10)
    private Level level;

    private LocalDateTime createdAt; // 기본 이름 전략이 created_at 컬럼에 대응시킨다

    protected Member() {} // JPA가 조회 결과로 객체를 만들 때 쓴다

    Member(String email, String nickname, Level level) {
        this.email = email;
        this.nickname = nickname;
        this.level = level;
        this.createdAt = LocalDateTime.now();
    }

    Long getId() {
        return id;
    }

    Level getLevel() {
        return level;
    }

    void changeLevel(Level next) { // 세터 대신 뜻이 드러나는 메서드
        this.level = next;
    }
}

enum Level {
    BEGINNER,
    JUNIOR,
    SENIOR
}
```

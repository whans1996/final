---
name: Mapper 인터페이스와 XML 매퍼
category: mybatis
difficulty: BEGINNER
reference: https://mybatis.org/mybatis-3/ko/getting-started.html
prereq: MyBatis 스프링 부트 설정
---

## summary

MyBatis는 자바 인터페이스(Mapper)의 메서드와 XML에 적은 SQL을 연결한다. 메서드를 호출하면 연결된 SQL이 실행되고 결과가 객체로 매핑된다.

## body

## 핵심
- XML의 `namespace`는 Mapper 인터페이스의 전체 이름, 각 SQL의 `id`는 메서드 이름과 같아야 한다.
- 파라미터는 `#{이름}`으로 받는다. 파라미터가 여러 개면 `@Param`으로 이름을 붙인다.
- `resultType`은 결과를 담을 클래스다. `map-underscore-to-camel-case`를 켜면 `created_at` 컬럼이 `createdAt` 필드로 들어간다.

## 주의
namespace나 id 오타는 실행 시점에 `Invalid bound statement` 오류로 드러난다.

## summary-beginner

자바 쪽에는 "이런 일을 해 줘"라는 메뉴판(인터페이스)만 두고, 실제 요리법(SQL)은 XML 파일에 따로 적어 두는 방식이에요. MyBatis가 둘을 이름으로 짝지어 줘요.

## summary-junior

XML 매퍼의 `namespace`를 Mapper 인터페이스 전체 이름에, 구문 `id`를 메서드 이름에 맞추면 `session.getMapper(BlogMapper.class)`로 얻은 객체의 메서드 호출이 그 구문을 실행한다.

## summary-senior

문자열 구문 ID 호출 대신 인터페이스로 바인딩해 타입 안전성과 IDE 지원을 얻는다. 대가는 namespace·id라는 이름 규칙을 자바와 XML 두 곳에서 맞춰야 한다는 점이다.

## body-beginner

식당 메뉴판과 주방 레시피 북을 떠올려 보세요. 손님(서비스 코드)은 메뉴판에서 "1번 메뉴 주세요"라고만 말해요. 주방은 레시피 북에서 1번 메뉴 레시피를 찾아 요리하죠. 메뉴판이 Mapper 인터페이스, 레시피 북이 XML 매퍼예요.

## 용어
- **Mapper 인터페이스**: 메서드 이름·파라미터·반환 타입만 적힌 자바 인터페이스예요. 구현 클래스는 직접 만들지 않아요.
- **XML 매퍼**: `<select>`·`<insert>` 같은 태그 안에 SQL을 적어 둔 파일이에요. 한 파일에 여러 SQL을 둘 수 있어요.
- **namespace**: XML 매퍼가 어느 인터페이스 짝인지 알려 주는 이름표예요.

AI가 만든 스프링 프로젝트에서 `XxxMapper.java`와 `resources/mapper/XxxMapper.xml`이 쌍으로 보이면 이 구조예요. 메서드를 찾았는데 SQL이 안 보이면, 같은 이름의 XML 파일을 열어 보면 돼요.

## body-junior

## 핵심
- `<mapper namespace="org.mybatis.example.BlogMapper">` 안의 `<select id="selectBlog">`는 전체 이름 `org.mybatis.example.BlogMapper.selectBlog`로 등록된다.
- 이 이름은 같은 이름의 Mapper 인터페이스 메서드와 바로 이어진다. 그래서 `mapper.selectBlog(101)`이 `session.selectOne("...selectBlog", 101)`과 같은 일을 한다.
- 인터페이스 방식은 문자열에 의존하지 않고, 반환 타입을 캐스팅할 필요가 없으며, IDE 도움을 받기 쉽다.
- 네임스페이스는 예전 버전에서는 선택이었지만 지금은 필수다.

## 순서
1. 설정의 `<mappers>`에 XML 매퍼를 등록하고 `SqlSessionFactory`를 만든다.
2. `SqlSession`을 열고 `getMapper(BlogMapper.class)`로 Mapper 인스턴스를 얻는다.
3. 메서드를 호출하면 namespace + 메서드 이름으로 구문을 찾아 실행한다.
4. 작업이 끝나면 try-with-resources로 `SqlSession`을 닫는다.

Mapper 인스턴스는 `SqlSession`에서 만들어지므로 세션보다 오래 살 수 없다. 그래서 세션을 먼저 열고 마지막에 닫는 순서가 된다.

## 주의
- `selectAllThings` 같은 짧은 이름은 모호하면 오류가 나니 되도록 전체 이름을 쓴다.
- `SqlSession`은 스레드에 안전하지 않다. static 필드나 인스턴스 필드에 두지 않는다.

## body-senior

## 설계 의도
SQL을 XML로 분리한 것은 SQL을 일급 산출물로 다루려는 선택이다. 인터페이스 바인딩은 그 위에 타입 안전한 호출 경로를 얹는다. 대신 이름 일치라는 약속이 컴파일러 밖에 있어서, 어긋나면 실행 시점에야 드러난다.

## 수명 관리
문서가 권하는 스코프는 분명하다. `SqlSessionFactoryBuilder`는 메서드 스코프, `SqlSessionFactory`는 애플리케이션 스코프(다시 빌드하면 나쁜 냄새), `SqlSession`은 요청 또는 메서드 스코프, Mapper 인스턴스는 메서드 스코프다. 스코프를 잘못 잡으면 동시성 문제가 생긴다. 스프링 같은 DI 프레임워크를 쓰면 MyBatis-Spring이 세션과 매퍼를 빈으로 주입해 이 수명 관리를 대신 맡는다.

## 다른 선택지
- 같은 구문을 `@Select` 어노테이션으로 정의할 수 있다. 간단한 구문은 더 깔끔하지만 복잡한 구문에서는 제한적이라, 세부 매핑에는 XML이 여전히 필요하다.
- XML 설정 없이 `Configuration` 클래스로 자바 설정을 할 수도 있다.

어느 쪽이든 팀이 일관된 방식을 정하는 것이 중요하며, 어노테이션과 XML은 서로 쉽게 옮길 수 있다.

## diagram
sequenceDiagram
participant S as 서비스
participant P as Mapper 인스턴스
participant C as 등록된 매핑 구문
participant D as DB
S->>P: selectBlog(101) 호출
P->>C: namespace + 메서드 이름으로 구문 찾기
C-->>P: XML에 적은 SQL
P->>D: 파라미터를 바인딩해 실행
D-->>P: 결과 행
P-->>S: resultType 객체로 매핑해 반환

## practice
- `XxxMapper.java`와 `resources/mapper/XxxMapper.xml`을 쌍으로 두고, namespace는 인터페이스 전체 이름, 구문 id는 메서드 이름과 맞춘다.
- 메서드와 구문이 연결되지 않으면 namespace·id 오타와 XML 매퍼 위치 설정부터 확인한다.
- 스프링에서는 MyBatis-Spring이 세션과 매퍼를 빈으로 주입해 수명 관리를 맡으므로, 서비스는 매퍼를 주입받아 쓰기만 한다.
- 스프링 없이 직접 쓸 때는 `SqlSession`을 필드에 두지 않고 try-with-resources로 닫는다.
- `map-underscore-to-camel-case`를 켜면 `created_at` 같은 칼럼을 별칭 없이 `createdAt` 필드에 받는다.

## interview
- **Q. Mapper 인터페이스와 XML은 어떻게 연결되나요?**
  - XML의 namespace가 인터페이스 전체 이름, 구문 id가 메서드 이름과 같으면 메서드 호출이 그 구문을 실행한다.
- **Q. 문자열 구문 ID로 부르는 대신 인터페이스를 쓰면 무엇이 좋나요?**
  - 문자열에 의존하지 않고, 반환 타입을 캐스팅할 필요가 없으며, IDE 도움을 받기 쉽다.
- **Q. SqlSession을 static 필드나 인스턴스 필드에 두면 안 되는 이유는?**
  - 스레드에 안전하지 않아 요청이나 메서드 범위로만 써야 하기 때문이다.

## example

```java
@Mapper
public interface PostMapper {
    Post findById(long id);
    List<Post> findByUser(@Param("userId") long userId, @Param("size") int size);
}
```

```xml
<!-- resources/mapper/post/PostMapper.xml -->
<mapper namespace="com.example.post.PostMapper">
  <select id="findById" resultType="com.example.post.domain.Post">
    SELECT id, user_id, title, created_at FROM posts WHERE id = #{id}
  </select>
</mapper>
```

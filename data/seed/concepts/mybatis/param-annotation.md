---
name: 여러 파라미터 전달 (@Param)
category: mybatis
difficulty: BEGINNER
reference: https://mybatis.org/mybatis-3/ko/java-api.html
prereq: Mapper 인터페이스와 XML 매퍼
---

## summary

Mapper 메서드가 파라미터를 여러 개 받을 때 @Param("이름")을 붙이면 SQL에서 #{이름}으로 그 값을 가리킬 수 있다. 붙이지 않으면 위치 이름(param1, param2)으로만 가리킨다.

## body

## 핵심
- 파라미터가 여러 개인 Mapper 메서드는 기본적으로 순서대로 `#{param1}`, `#{param2}`라는 이름이 붙는다.
- `@Param("authorId") long authorId`처럼 붙이면 SQL에서 `#{authorId}`로 쓴다. 이름은 애너테이션 값이 정한다.
- `RowBounds`를 함께 넘기면 조회 결과 개수를 제한할 수 있다. `RowBounds`는 offset과 limit를 생성자로 받는다.
- SQL 프로바이더(`@SelectProvider` 등)에서는 `@Param`을 쓰면 프로바이더 메서드에 실제로 쓰는 인자만 선언해도 된다. 쓰지 않으면 매퍼 메서드와 같은 인자를 모두 선언해야 한다.

## 주의
- 파라미터가 둘 이상인데 `@Param` 없이 `#{userId}`처럼 이름으로 쓰는 코드는 한 번 의심해 보자. 여러 파라미터의 기본 이름은 목록의 위치로 정해지므로, 이름으로 가리키려면 `@Param`을 붙인다.
- `@Param` 값과 `#{}` 안의 이름이 정확히 같은지는 매퍼 테스트로 실제 실행해 확인하는 편이 안전하다.

## summary-beginner

택배 상자 여러 개에 이름표를 붙여 보내는 것과 같아요. @Param이 이름표이고, SQL은 그 이름표를 보고 #{이름}으로 맞는 값을 꺼내요.

## summary-junior

@Param("name")은 매퍼 메서드 파라미터에 이름을 붙여 SQL의 #{name}과 연결한다. 없으면 여러 파라미터는 #{param1}, #{param2}처럼 위치 이름으로 불린다.

## summary-senior

@Param은 SQL에서 쓸 이름을 파라미터 위치가 아니라 애너테이션 값으로 정하게 한다. 애너테이션이 조금 늘어나는 대신 위치 이름보다 읽기 쉬운 SQL을 얻고, SQL 프로바이더에서는 필요한 인자만 선언할 수 있다.

## body-beginner

Mapper 메서드는 자바 코드이고, 실제로 실행되는 것은 문자열로 적은 SQL이에요. 메서드가 값을 하나만 받으면 헷갈릴 일이 적지만, 둘 이상 받으면 SQL은 "어느 값이 어디에 들어가는지"를 알아야 해요.

택배 상자에 이름표를 붙여 보낸다고 생각해 보세요. 이름표가 없으면 "첫 번째 상자, 두 번째 상자"처럼 순서로만 부를 수 있어요. MyBatis도 이름표가 없으면 `#{param1}`, `#{param2}`처럼 순서로 이름을 붙여요. `@Param("authorId")`를 붙이면 그 상자를 `#{authorId}`라는 이름으로 부를 수 있어요.

## 용어
- **Mapper 메서드**: SQL 한 개와 연결된 인터페이스 메서드예요.
- **`#{}`**: SQL 안에서 메서드로 받은 값을 넣을 자리예요.
- **`@Param`**: 파라미터에 SQL에서 쓸 이름을 붙이는 애너테이션이에요.

AI가 만든 코드에서 "작성자 id와 글 제목으로 찾기"처럼 조건이 두 개 이상인 조회·수정 메서드를 볼 때 이 개념을 만나게 돼요. 처음에는 파라미터마다 `@Param`이 붙어 있는지, 그 이름이 SQL의 `#{}`와 같은지부터 살펴보세요.

## body-junior

## 핵심
파라미터가 여러 개인 매퍼 메서드에서 MyBatis는 기본으로 위치 이름 `#{param1}`, `#{param2}`를 붙인다. `@Param("slug")`를 붙인 파라미터는 `#{slug}`라는 이름으로 SQL에 연결된다. 그래서 `findByAuthorAndSlug(@Param("authorId") long authorId, @Param("slug") String slug)`라면 SQL에 `#{authorId}`와 `#{slug}`를 쓴다.

## 순서
1. 매퍼 메서드를 호출하면 MyBatis가 넘어온 인자들에 이름을 붙인다. `@Param`이 있으면 그 값, 없으면 위치 이름을 쓴다.
2. SQL에서는 그 이름을 `#{person}`처럼 `#{}` 안에 써서 해당 파라미터를 가리킨다.
3. `RowBounds` 인자는 SQL 값으로 쓰이지 않고 결과를 몇 건 건너뛰고 몇 건 가져올지(offset·limit) 정하는 데 쓰인다.

이 순서로 보면, `#{}`에 쓴 이름이 틀렸을 때 1단계에서 붙은 이름(`@Param` 값이나 위치 이름)과 비교해 보면 된다는 걸 알 수 있다.

## 주의
- 파라미터가 둘 이상이면 일부에만 붙이기보다 모두 `@Param`을 붙이는 규칙을 두는 편이 읽기 쉽다.
- SQL 프로바이더 메서드를 쓸 때 `@Param`이 없으면 매퍼 메서드와 같은 인자를 모두 선언해야 한다. `@Param`을 쓰면 필요한 인자만 받을 수 있다.
- 이름 오타는 매퍼 테스트에서 실제로 실행해 확인하는 습관을 들이자.

## body-senior

`@Param`이 없는 기본 이름은 위치 기반(`param1`, `param2`)이다. `@Param`은 이 이름을 애너테이션 값으로 바꿔, SQL이 `#{param2}` 대신 `#{slug}`처럼 의미 있는 이름을 쓰게 한다. 시그니처가 조금 길어지지만 조건 두세 개짜리 조회라면 `@Param`을 붙이는 편이 읽기 쉽다.

파라미터를 하나의 객체로 묶어 넘기는 방법도 고려할 만하다. SqlSession의 구문 실행 메서드도 구문 ID와 파라미터 객체 하나(원시 타입, 자바빈, POJO, Map)를 받는다. 조건이 많아지는 검색 메서드라면 조건 객체 하나로 묶는 편이 시그니처를 다루기 쉽다. 결과 개수 제한은 offset과 limit를 생성자로 받는 `RowBounds`로도 할 수 있다.

SQL 프로바이더에서는 `@Param`이 프로바이더 메서드의 인자 선언까지 바꾼다. `@Param`을 쓰면 필요한 인자만 받을 수 있어, 매퍼 시그니처가 바뀔 때 프로바이더가 함께 깨지는 범위가 줄어든다.

## diagram
flowchart LR
C["findByAuthorAndSlug 호출 (7, 'intro')"] --> N{"@Param이 붙어 있나"}
N -->|있음| P["#{authorId}, #{slug} 이름"]
N -->|없음| Q["#{param1}, #{param2} 위치 이름"]
P --> S[SQL의 같은 이름 자리에 바인딩]
Q --> S

## practice
- 조건이 두 개 이상인 조회·수정 메서드는 파라미터마다 `@Param`을 붙이는 규칙을 둔다.
- 조건이 많아지는 검색 메서드는 조건 객체 하나로 묶어 넘기고, SQL에서는 그 객체의 프로퍼티 이름으로 꺼낸다.
- `@Param` 값과 `#{}` 안 이름이 같은지는 매퍼 테스트로 실제 실행해 확인한다.
- SQL 프로바이더를 쓸 때 `@Param`이 있으면 프로바이더 메서드에 필요한 인자만 선언할 수 있다.

## interview
- **Q. `@Param`이 없으면 여러 파라미터를 어떻게 가리키나요?**
  - 순서대로 붙는 위치 이름 `#{param1}`, `#{param2}`로 가리킨다.
- **Q. 파라미터가 많아지면 어떻게 하나요?**
  - 조건 객체 하나로 묶어 넘기면 시그니처가 단순해지고, SQL에서는 그 객체의 프로퍼티 이름으로 값을 꺼낸다.
- **Q. SQL 프로바이더에서 `@Param`을 쓰면 무엇이 좋나요?**
  - `@Param`을 쓰면 프로바이더 메서드에 실제로 쓰는 인자만 선언할 수 있다. 쓰지 않으면 매퍼 메서드와 같은 인자를 모두 정의해야 한다.

## example

```java
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.session.RowBounds;

record ArticleRow(long id, String title, long authorId) {}

record ArticleSearch(String keyword, long authorId) {}

@Mapper
interface ArticleMapper {

    // 파라미터 2개: 이름을 붙였으므로 #{authorId}, #{slug}로 쓴다
    @Select("SELECT id, title, author_id FROM articles WHERE author_id = #{authorId} AND slug = #{slug}")
    ArticleRow findByAuthorAndSlug(@Param("authorId") long authorId, @Param("slug") String slug);

    // @Param이 없으면 위치 이름(param1, param2)으로만 가리킨다. 순서를 바꾸면 값이 뒤바뀐다
    @Select("SELECT id, title, author_id FROM articles WHERE author_id = #{param1} AND slug = #{param2}")
    ArticleRow findByPosition(long authorId, String slug);

    // 객체에 이름을 붙이면 #{이름.속성}으로 꺼낸다
    @Select("""
            SELECT id, title, author_id FROM articles
            WHERE author_id = #{cond.authorId} AND title LIKE CONCAT('%', #{cond.keyword}, '%')
            """)
    List<ArticleRow> search(@Param("cond") ArticleSearch cond);

    // RowBounds는 SQL 값이 아니라 결과 개수 제한용이다
    @Select("SELECT id, title, author_id FROM articles WHERE author_id = #{authorId} ORDER BY id DESC")
    List<ArticleRow> findRecent(@Param("authorId") long authorId, RowBounds bounds);

    @Update("UPDATE articles SET title = #{title} WHERE id = #{id}")
    int updateTitle(@Param("id") long id, @Param("title") String title);
}
```

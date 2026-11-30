---
name: 여러 파라미터 전달 (@Param)
category: mybatis
difficulty: BEGINNER
reference: https://mybatis.org/mybatis-3/ko/java-api.html
---

## summary

Mapper 메서드가 파라미터를 여러 개 받을 때 @Param("이름")을 붙이면 SQL에서 #{이름}으로 그 값을 가리킬 수 있다. 붙이지 않으면 위치 이름(param1, param2)으로만 가리킨다.

## body

## 핵심
- 파라미터가 여러 개인 Mapper 메서드는 기본적으로 순서대로 `#{param1}`, `#{param2}`라는 이름이 붙는다.
- `@Param("authorId") long authorId`처럼 붙이면 SQL에서 `#{authorId}`로 쓴다. 이름은 애너테이션 값이 정한다.
- `RowBounds`를 함께 넘기면 조회 결과 개수를 제한할 수 있다. SQL 파라미터 이름 목록과는 따로 다룬다.
- SQL 프로바이더(`@SelectProvider` 등)에서는 `@Param`을 쓰면 프로바이더 메서드에 실제로 쓰는 인자만 선언해도 된다. 쓰지 않으면 매퍼 메서드와 같은 인자를 모두 선언해야 한다.

## 주의
- AI가 만든 매퍼에서 파라미터가 둘 이상인데 `@Param` 없이 `#{userId}`처럼 이름으로 쓰는 코드가 자주 보인다. 기본 이름은 위치 기반이라 이름으로 찾지 못할 수 있으니, 여러 개면 모두 `@Param`을 붙인다.
- `@Param` 값과 `#{}` 안의 이름이 한 글자라도 다르면 실행할 때 오류가 난다. 컴파일러가 잡아 주지 않으므로 매퍼 테스트로 확인한다.

## summary-beginner

택배 상자 여러 개에 이름표를 붙여 보내는 것과 같아요. @Param이 이름표이고, SQL은 그 이름표를 보고 #{이름}으로 맞는 값을 꺼내요.

## summary-junior

@Param("name")은 매퍼 메서드 파라미터에 이름을 붙여 SQL의 #{name}과 연결한다. 없으면 여러 파라미터는 #{param1}, #{param2}처럼 위치 이름으로 불린다.

## summary-senior

@Param은 SQL과 자바 메서드 사이의 이름 계약을 코드에 명시한다. 애너테이션이 조금 늘어나는 대신, 위치 이름에 기대는 SQL이 파라미터 순서 변경에 조용히 깨지는 위험을 줄인다.

## body-beginner

Mapper 메서드는 자바 코드이고, 실제로 실행되는 것은 문자열로 적은 SQL이에요. 메서드가 값을 하나만 받으면 헷갈릴 일이 적지만, 둘 이상 받으면 SQL은 "어느 값이 어디에 들어가는지"를 알아야 해요.

택배 상자에 이름표를 붙여 보낸다고 생각해 보세요. 이름표가 없으면 "첫 번째 상자, 두 번째 상자"처럼 순서로만 부를 수 있어요. MyBatis도 이름표가 없으면 `#{param1}`, `#{param2}`처럼 순서로 이름을 붙여요. `@Param("authorId")`를 붙이면 그 상자를 `#{authorId}`라는 이름으로 부를 수 있어요.

## 용어
- **Mapper 메서드**: SQL 한 개와 연결된 인터페이스 메서드예요.
- **`#{}`**: SQL 안에서 메서드로 받은 값을 넣을 자리예요.
- **`@Param`**: 파라미터에 SQL에서 쓸 이름을 붙이는 애너테이션이에요.

AI가 만든 코드에서 "작성자 id와 글 제목으로 찾기"처럼 조건이 두 개 이상인 조회·수정 메서드를 보면 거의 항상 `@Param`이 붙어 있을 거예요. 빠진 곳이 있으면 이름을 못 찾는 오류가 날 수 있으니 먼저 확인해 보세요.

## body-junior

## 핵심
파라미터가 여러 개인 매퍼 메서드에서 MyBatis는 기본으로 위치 이름 `#{param1}`, `#{param2}`를 붙인다. `@Param("slug")`를 붙인 파라미터는 `#{slug}`라는 이름으로 SQL에 연결된다. 그래서 `findByAuthorAndSlug(@Param("authorId") long authorId, @Param("slug") String slug)`라면 SQL에 `#{authorId}`와 `#{slug}`를 쓴다.

## 순서
1. 매퍼 메서드를 호출하면 MyBatis가 넘어온 인자들에 이름을 붙인다. `@Param`이 있으면 그 값, 없으면 위치 이름을 쓴다.
2. SQL의 `#{}`마다 그 이름으로 값을 찾아 넣는다.
3. `RowBounds` 인자는 SQL 값으로 쓰이지 않고 결과를 몇 건 건너뛰고 몇 건 가져올지(offset·limit) 정하는 데 쓰인다.

이름 붙이기가 먼저인 이유는 SQL이 자바 변수 이름을 직접 볼 수 없기 때문이다. SQL이 아는 것은 MyBatis가 붙여 준 이름뿐이다.

## 주의
- 파라미터가 둘 이상인데 일부에만 `@Param`을 붙이면 어떤 이름으로 불리는지 헷갈린다. 모두 붙이는 규칙을 둔다.
- SQL 프로바이더 메서드를 쓸 때 `@Param`이 없으면 매퍼 메서드와 같은 인자를 모두 선언해야 한다. `@Param`을 쓰면 필요한 인자만 받을 수 있다.
- 이름 오타는 컴파일 때 드러나지 않는다. 매퍼 테스트에서 실제로 실행해 본다.

## body-senior

`@Param`이 없는 기본 이름은 위치 기반(`param1`, `param2`)이다. 위치 이름에 기대는 SQL은 메서드 시그니처에서 파라미터 순서를 바꾸는 순간 값이 뒤바뀐 채 실행될 수 있고, 타입이 같으면 오류도 나지 않는다. `@Param`은 이 연결을 이름 계약으로 바꿔 리팩터링에 덜 민감하게 만든다. 대가는 시그니처가 길어지는 것뿐이다.

대안은 파라미터를 하나의 객체(자바빈·POJO·Map)로 묶어 넘기는 것이다. 조건이 많아지는 검색 메서드라면 조건 객체 하나가 시그니처를 안정시키고, 조건 두세 개짜리 조회라면 `@Param`이 더 읽기 쉽다. 결과 개수 제한은 `RowBounds`로도 할 수 있지만, 페이징은 SQL의 LIMIT로 처리할지 함께 검토한다.

SQL 프로바이더에서는 `@Param`이 프로바이더 메서드의 인자 선언까지 바꾼다. `@Param`을 쓰면 필요한 인자만 받을 수 있어, 매퍼 시그니처가 바뀔 때 프로바이더가 함께 깨지는 범위가 줄어든다.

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

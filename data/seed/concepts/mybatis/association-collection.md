---
name: 연관 매핑 (<association>·<collection>)
category: mybatis
difficulty: JUNIOR
reference: https://mybatis.org/mybatis-3/ko/sqlmap-xml.html
prereq: resultMap과 연관 매핑, JOIN (INNER·LEFT)
---

## summary

`<association>`은 객체 하나(has-one, 블로그의 작가), `<collection>`은 객체 목록(블로그의 글들)을 결과 매핑 안에 채운다. 둘 다 다른 select를 부르는 중첩 select와, 조인 결과를 resultMap으로 나누는 중첩 결과 중 하나로 쓴다.

## body

## 핵심
- `<association property="author" javaType="Author">`는 한 객체, `<collection property="posts" ofType="Post">`는 List 안 요소 타입을 적는다.
- 중첩 select: `select="selectAuthor" column="author_id"`로 다른 구문을 부르고, `column` 값을 그 구문의 파라미터로 넘긴다.
- 중첩 결과: 조인한 하나의 ResultSet을 안쪽 매핑이나 `resultMap="authorResult"`로 나눠 담는다.
- 같은 resultMap을 다른 컬럼 묶음에 다시 쓸 때는 `columnPrefix="co_"`로 접두어를 붙인 컬럼을 읽게 한다.

## 주의
- 중첩 결과 매핑에서는 각 단계에 `<id>`를 두어 같은 행을 하나로 묶게 한다. 기본키가 가장 좋은 선택이다.
- 큰 목록에 중첩 select를 쓰면 행마다 구문이 실행된다. 목록 화면은 조인 + 중첩 결과를 먼저 검토하기를 권한다 (N+1 카드 참고).

## summary-beginner

블로그 객체 안에 "작가 한 명"을 넣는 칸이 association, "글 여러 개"를 넣는 칸이 collection이에요. 따로 물어봐서 채울지, 한 번에 합쳐 받은 표에서 나눠 채울지 고를 수 있어요.

## summary-junior

`<association>`은 `javaType`, `<collection>`은 `ofType`으로 대상 타입을 적고, `select`+`column`(중첩 select)이나 안쪽 매핑·`resultMap`(중첩 결과)으로 채운다. 재사용하는 resultMap은 `columnPrefix`로 컬럼 접두어를 맞춘다.

## summary-senior

연관 객체를 별도 구문으로 읽을지 조인 결과에서 나눌지를 `select`↔`resultMap` 속성으로 고르게 했다. 다만 중첩 결과는 SQL(조인·별칭)도 함께 바꿔야 한다. 중첩 select는 구문이 단순한 대신 실행 횟수가 늘고, 중첩 결과는 한 번에 읽는 대신 별칭·id·접두어 관리를 떠안는다.

## body-beginner

택배 상자 안에 작은 상자를 넣는 모습을 떠올려 보세요. 큰 상자(블로그)에는 작가 상자 하나(association)와 글 상자 여러 개(collection)가 들어가요. 작은 상자를 채우는 방법은 두 가지예요. 작가 정보를 따로 한 번 더 물어보고 받아서 넣는 방법(중첩 select), 그리고 처음부터 블로그와 작가를 합친 큰 표를 받아 칸을 나눠 넣는 방법(중첩 결과)이에요.

## 용어
- **resultMap**: SQL 결과의 칸을 자바 객체의 어느 속성에 담을지 적어 둔 대응표예요.
- **has-one**: "하나를 가진다"는 관계예요. 블로그는 작가 한 명을 가져요.
- **javaType / ofType**: 채울 객체의 자바 타입이에요. ofType은 목록 안에 든 요소의 타입이에요.
- **중첩 select**: 연관 객체를 다른 SELECT 구문을 한 번 더 실행해 채우는 방법이에요.
- **중첩 결과**: 여러 테이블을 조인한 한 번의 결과에서 연관 객체를 나눠 채우는 방법이에요.
- **columnPrefix**: `co_`처럼 컬럼 이름 앞에 붙은 접두어를 떼고 읽게 하는 속성이에요.

## 언제 보게 되나
AI가 만든 매퍼 XML의 `<resultMap>` 안에서 `<association>`·`<collection>` 줄을 보게 돼요. 상세 화면처럼 객체 안에 객체가 필요할 때 쓰여요.

## body-junior

## 핵심
- 중첩 select의 `column`은 값을 대상 select의 파라미터로 넘긴다. 복합키는 `column="{prop1=col1,prop2=col2}"`로 여러 컬럼을 넘긴다.
- 중첩 결과는 안쪽에 `<id>`·`<result>`를 바로 적는 방식과, 외부 `<resultMap>`을 `resultMap` 속성으로 참조하는 방식이 있다. 외부 참조는 Author 매핑을 다른 곳에서 재사용하게 해 준다.
- `<collection>`의 `ofType`은 자바빈 프로퍼티 타입(List)과 컬렉션 요소 타입(Post)을 구분하려고 필요하다. 중첩 select에서 `javaType="ArrayList"`는 생략할 수 있다.
- 작가(author)와 공동 작가(coAuthor)처럼 같은 타입이 두 번 나오면 하나의 `authorResult`를 두고 공동 작가 쪽에 `columnPrefix="co_"`를 준다.

## 순서
1. SQL에서 조인 컬럼에 겹치지 않는 별칭을 준다 (`author_id`, `co_author_id`).
2. 부모 resultMap에 부모 `<id>`·`<result>`를 적는다.
3. `<association>`·`<collection>`에 안쪽 매핑을 적거나 `resultMap`·`columnPrefix`로 외부 매핑을 연결한다.

별칭을 먼저 정해야 3단계에서 어떤 컬럼을 어느 객체로 보낼지, 접두어를 무엇으로 둘지 정할 수 있다.

## 주의
- 자식 객체는 기본적으로 매핑할 컬럼 중 하나라도 null이 아니면 만들어진다. 특정 컬럼이 있을 때만 만들려면 `notNullColumn`을 쓴다.
- `columnPrefix`를 줬다면 SQL 별칭도 그 접두어로 시작해야 값이 채워진다.

## body-senior

## 설계 의도
`<association>`과 `<collection>`은 같은 속성 체계를 써서 has-one과 목록을 같은 방식으로 익히게 한다. 채우는 전략은 `select`↔`resultMap` 속성으로 고르지만, 중첩 결과는 SQL(조인·별칭)도 함께 바꿔야 한다. `resultMap` 속성은 다른 select를 호출하는 대신 쓰는 대체 방법으로, 조인한 ResultSet에서 반복되는 데이터를 결과맵을 "연결"해 다루게 한다.

## 다른 선택지와 기준
- 매핑을 재사용해야 하면 외부 resultMap + `columnPrefix`, 한 곳에서만 쓰면 안쪽에 내포한 매핑이 읽기 쉽다. 문서는 재사용성을 원하면 긴 형태를 쓸 수 있다고 소개한다.
- 한 건만 읽는 상세 화면이고 연관 구문을 따로 재사용하고 싶다면 중첩 select로 구문을 작게 두는 선택도 있다.

## 위험
- 문서도 복잡한 association·collection 매핑은 어려운 주제라고 인정한다. 단계를 한 번에 깊게 쌓지 말고 조금씩 늘리며 테스트로 확인하는 편이 좋다.

## diagram
flowchart TD
B[블로그 resultMap] --> A[association: 작가 하나]
B --> C[collection: 글 목록]
A --> Q{어떻게 채우나}
C --> Q
Q -->|select와 column| S[다른 select 구문을 한 번 더 실행]
Q -->|resultMap 또는 안쪽 매핑| J[조인 결과 한 번에서 나눠 담기]

## practice
- 상세 화면처럼 객체 안에 객체가 필요할 때, 작가 한 명은 association, 글·댓글 목록은 collection으로 채운다.
- 목록 화면에서는 행마다 구문이 실행되는 중첩 select보다 조인과 중첩 결과를 먼저 검토한다.
- 중첩 결과 매핑은 단계마다 `<id>`(가능하면 기본키)를 두어 같은 행을 하나로 묶는다.
- 같은 매핑을 공동 작가처럼 두 번 쓰면 `columnPrefix`를 주고, SQL 별칭도 그 접두어로 시작하게 맞춘다.
- 특정 칼럼에 값이 있을 때만 자식 객체를 만들려면 `notNullColumn`을 쓴다.

## interview
- **Q. association과 collection의 차이는?**
  - association은 객체 하나(has-one)를, collection은 목록을 채운다. collection은 `ofType`으로 목록 안 요소 타입을 적는다.
- **Q. 중첩 select와 중첩 결과는 어떻게 고르나요?**
  - 중첩 select는 구문이 단순하지만 행마다 실행되어 큰 목록에서 N+1이 생긴다. 중첩 결과는 조인 한 번으로 읽는 대신 별칭·id·접두어를 관리해야 한다.
- **Q. columnPrefix는 왜 쓰나요?**
  - 같은 resultMap을 다른 컬럼 묶음(예: 공동 작가)에 재사용할 때, 접두어가 붙은 컬럼을 읽게 하려고 쓴다.

## example

```xml
<mapper namespace="com.example.blog.BlogMapper">
  <!-- 작가 매핑 한 벌을 author와 coAuthor에 함께 쓴다 -->
  <resultMap id="authorResult" type="Author">
    <id property="id" column="author_id"/>
    <result property="username" column="author_username"/>
  </resultMap>

  <resultMap id="blogResult" type="Blog">
    <id property="id" column="blog_id"/>
    <result property="title" column="blog_title"/>
    <association property="author" resultMap="authorResult"/>
    <!-- 중첩 select로 채우면: <association property="author" column="author_id" javaType="Author" select="selectAuthor"/> -->
    <association property="coAuthor" resultMap="authorResult" columnPrefix="co_"/>
    <collection property="posts" ofType="Post">
      <id property="id" column="post_id"/>
      <result property="subject" column="post_subject"/>
    </collection>
  </resultMap>

  <select id="selectBlog" resultMap="blogResult">
    SELECT b.id AS blog_id, b.title AS blog_title,
           a.id AS author_id, a.username AS author_username,
           ca.id AS co_author_id, ca.username AS co_author_username,
           p.id AS post_id, p.subject AS post_subject
    FROM blog b
    JOIN author a ON a.id = b.author_id
    LEFT JOIN author ca ON ca.id = b.co_author_id
    LEFT JOIN post p ON p.blog_id = b.id
    WHERE b.id = #{id}
  </select>
</mapper>
```

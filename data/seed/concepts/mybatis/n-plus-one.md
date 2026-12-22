---
name: N+1 쿼리 문제
category: mybatis
difficulty: SENIOR
reference: https://mybatis.org/mybatis-3/ko/sqlmap-xml.html
ncs: 2001020205_23v6, 2001020408_19v4
prereq: 연관 매핑 (<association>·<collection>)
---

## summary

N+1 문제는 목록을 한 번 조회한 뒤, 각 레코드의 연관 데이터를 불러오려고 다른 select 구문을 레코드마다 다시 실행하는 문제다. MyBatis 문서는 이 방식이 큰 데이터나 목록에서 수백, 수천 번의 SQL 실행을 낳을 수 있다고 설명한다.

## body

## 핵심
- `<association>`·`<collection>`의 `select` 속성으로 다른 매핑 구문을 불러 연관 객체를 채우는 방식은 간단하지만, 큰 데이터나 목록에서는 제대로 작동하지 않는다.
- 대안은 테이블을 조인한 하나의 ResultSet을 `resultMap` 속성으로 연결한 결과맵에 매핑하는 내포된 결과(Nested Results) 방식이다.
- 목록을 받자마자 반복하며 내포된 데이터에 접근하면 지연 로딩을 켜 두어도 성능이 많이 나빠진다.

## 주의
- 조인 결과를 매핑할 때는 `<id>`에 결과 중 유일한 것을 가려낼 프로퍼티를 지정한다. 기본키가 가장 좋은 선택이다.
- 조인할 때는 칼럼 이름이 겹치지 않게 별칭을 주고, 필요하면 `columnPrefix`로 칼럼을 나눈다.

## summary-beginner

목록을 한 번 받아 온 뒤, 항목마다 짝이 되는 정보를 따로따로 다시 물어보느라 조회 횟수가 항목 수만큼 늘어나는 문제예요. 목록이 길면 수백, 수천 번의 조회가 생길 수 있어요.

## summary-junior

`<association>`·`<collection>`의 `select` 속성으로 연관 객체를 별도 구문에서 불러오면 간단하지만, 큰 목록에서는 "N+1 Selects 문제"가 생긴다. 테이블을 조인하고 `resultMap` 속성으로 내포된 결과를 매핑하면 개별 구문 실행을 피할 수 있다.

## summary-senior

내포된 select는 구문을 간단하게 두는 대신 큰 목록에서 SQL 실행 수가 크게 늘고, 조인 기반 내포된 결과 매핑은 한 번에 가져오는 대신 `<id>` 지정과 칼럼 별칭 관리를 떠안는다.

## body-beginner

비유하자면 도서관에서 학생 명단을 한 번 받은 뒤, 학생마다 빌린 책을 한 명씩 다시 묻는 것과 같아요. MyBatis 문서는 목록을 불러온 뒤 연관 데이터를 별도 select로 하나씩 불러오는 이 방식이 "N+1 Selects 문제"를 가진다고 설명해요.

## 용어
- **N+1**: 목록을 가져오는 조회 1번에, 목록의 각 항목을 위한 조회 N번이 더해진다는 뜻이에요.
- **association**: Blog가 Author 하나를 가지는 것처럼 "하나를 가지는(has-one)" 관계를 매핑하는 MyBatis 엘리먼트예요.
- **collection**: Blog가 가진 Post 목록처럼 List로 된 연관 데이터를 매핑할 때 쓰는 엘리먼트예요.
- **조인(JOIN)**: 여러 테이블을 엮어 하나의 결과(ResultSet)로 가져오는 방법이에요.

연관 데이터를 별도 select로 불러오는 매핑은 간단해서 쓰기 쉽지만, 큰 데이터나 목록에서는 제대로 작동하지 않아요. 그럴 때는 개별 구문을 여러 번 실행하는 대신 테이블을 조인해 한 번에 가져오는 방법을 쓸 수 있어요.

## body-junior

## 핵심
- `<association>`·`<collection>`의 `select` 속성은 다른 매핑 구문의 ID다. `column`의 값이 그 select의 파라미터로 넘어간다.
- 이 방식은 간단하지만 큰 데이터나 목록에서는 잘 동작하지 않으며, 문서는 이를 "N+1 Selects 문제"라고 부른다.
- 대안은 중첩 결과(Nested Results)다. 테이블을 조인한 하나의 ResultSet을 `resultMap` 속성으로 연결한 결과맵에 매핑한다.

## 순서
1. Blog를 불러오는 select 구문이 실행된다.
2. 목록의 Blog마다 resultMap이 author 프로퍼티를 채우려고 `selectAuthor` 구문을 다시 부른다.
3. 목록이 크면 이런 구문 실행이 쌓여 수백, 수천 번의 SQL 실행으로 이어질 수 있다.

중첩 결과 매핑은 조인 결과를 한 번 받아 행을 돌며 부모·자식 객체를 조립하므로 2단계가 사라진다. 이때 MyBatis는 `<id>` 값으로 같은 부모 행을 알아보기 때문에 `<id>`를 지정하는 편이 좋다.

## 주의
- 목록을 불러온 직후 반복문으로 내포된 데이터에 접근하면 지연 로딩이 호출되어 성능이 많이 나빠진다.
- `<id>`에는 결과 중 유일한 것을 가려낼 수 있는 프로퍼티를 고른다. 기본키가 가장 좋다.

## body-senior

## 설계 의도
`<collection>`은 조인에서 내포된 select와 내포된 결과를 모두 쓸 수 있고, `resultMap` 속성은 다른 select 구문을 호출하는 대신 쓰는 대체 방법이다. 중첩 select는 구문은 단순하지만 실행 횟수가 결과 행 수에 비례한다. 중첩 결과는 조인 한 번으로 끝나지만 resultMap에 조인 칼럼 별칭을 맞추고, 조인 결과의 중복 행을 `<id>`로 묶어 객체로 접어야 한다. 문서는 `<id>`가 캐시와 중첩 결과 매핑에서 특히 성능에 영향을 준다고 설명한다.

## 고르는 기준
- 중첩 select는 큰 데이터나 목록에서 제대로 작동하지 않으므로, 목록을 다룰 때는 조인 기반 중첩 결과를 먼저 검토하는 편이 좋다.
- 문서도 association·collection의 중첩 단계와 조합에는 제한이 없지만, 매핑할 때 성능을 생각하고 단위 테스트와 성능 테스트로 가장 좋은 방법을 찾으라고 권한다.

## 위험
- 자동 매핑을 FULL로 두고 조인 결과의 Blog와 Author를 함께 자동 매핑하면, 결과의 id 칼럼 때문에 Author의 id가 Blog의 id로 채워질 수 있다. 기본값인 PARTIAL을 유지하고, 조인할 때는 칼럼에 별칭을 주어 이름을 구분한다.
- `notNullColumn`을 지정하지 않으면 자식 객체는 칼럼 중 하나라도 null이 아니면 만들어진다. 값이 있어야 하는 칼럼을 지정하면 그 칼럼이 null이 아닐 때만 자식 객체를 만든다.

## diagram
sequenceDiagram
participant A as 애플리케이션
participant D as DB
A->>D: 블로그 목록 select (1번)
D-->>A: 블로그 N건
loop 블로그마다
A->>D: selectAuthor 실행
D-->>A: 작가 1건
end
Note over A,D: 합계 1 + N번 실행, 조인과 중첩 결과 매핑이면 1번

## practice
- 목록용 resultMap의 association·collection이 `select` 속성을 쓰면 행 수만큼 구문이 더 실행된다고 보고, 조인과 중첩 결과로 바꿀지 검토한다.
- 조인으로 바꿀 때는 겹치는 칼럼에 별칭을 주고, `<id>`에 기본키를 둔다.
- 자동 매핑은 기본값 PARTIAL을 유지한다. FULL이면 조인 결과의 id가 다른 객체에 채워질 수 있다.
- 목록을 받은 직후 반복문으로 연관 데이터에 접근하면 지연 로딩을 켜 두어도 성능이 많이 나빠진다.
- 어느 방식이 나은지는 단위 테스트와 성능 테스트로 확인한다.

## interview
- **Q. N+1 문제란?**
  - 목록 조회 1번 뒤, 각 행의 연관 데이터를 채우려고 다른 select 구문이 N번 더 실행되는 문제다.
- **Q. MyBatis에서는 어떻게 줄이나요?**
  - 테이블을 조인한 한 번의 결과를 `resultMap` 속성으로 연결한 중첩 결과로 매핑해, 행마다 구문을 실행하지 않게 한다.
- **Q. 중첩 결과 매핑에서 `<id>`가 중요한 이유는?**
  - 조인 결과의 중복 행 가운데 같은 부모를 알아보고 하나의 객체로 묶는 기준이기 때문이다. 기본키가 가장 좋다.

## example

```xml
<!-- 문제: 내포된 select. Blog 목록 1번 + Blog마다 selectAuthor N번 = N+1번 실행 -->
<resultMap id="blogResult" type="Blog">
  <id property="id" column="id"/>
  <result property="title" column="title"/>
  <association property="author" column="author_id" javaType="Author" select="selectAuthor"/>
</resultMap>

<select id="selectBlogs" resultMap="blogResult">
  SELECT id, title, author_id FROM blog
</select>

<!-- column="author_id" 값이 이 구문의 파라미터로 넘어간다 -->
<select id="selectAuthor" resultType="Author">
  SELECT id, username, email FROM author WHERE id = #{id}
</select>
```

```xml
<!-- 해결: 조인 한 번 + 내포된 결과(resultMap) 매핑. 별칭으로 칼럼 이름을 구분한다 -->
<select id="selectBlogsWithAuthor" resultMap="blogWithAuthorResult">
  SELECT
    B.id       AS blog_id,
    B.title    AS blog_title,
    A.id       AS author_id,
    A.username AS author_username,
    A.email    AS author_email
  FROM blog B
  LEFT OUTER JOIN author A ON B.author_id = A.id
</select>

<resultMap id="blogWithAuthorResult" type="Blog">
  <!-- id: 같은 Blog 행을 가려내는 값. 기본키를 쓴다 -->
  <id property="id" column="blog_id"/>
  <result property="title" column="blog_title"/>
  <!-- select 대신 resultMap 속성, columnPrefix로 author_ 칼럼만 Author에 매핑 -->
  <association property="author" resultMap="authorResult" columnPrefix="author_"/>
</resultMap>

<resultMap id="authorResult" type="Author">
  <id property="id" column="id"/>
  <result property="username" column="username"/>
  <result property="email" column="email"/>
</resultMap>
```

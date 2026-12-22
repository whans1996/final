---
name: resultMap과 연관 매핑
category: mybatis
difficulty: JUNIOR
reference: https://mybatis.org/mybatis-3/ko/sqlmap-xml.html#Result_Maps
prereq: Mapper 인터페이스와 XML 매퍼
---

## summary

resultMap은 조회 결과 컬럼을 객체 필드에 어떻게 넣을지 직접 정의하는 MyBatis 설정이다. 조인 결과를 객체 안의 객체(association)나 목록(collection)으로 묶을 때 쓴다.

## body

## 핵심
- `<id>`는 행을 구분하는 키다. collection 매핑에서 같은 부모 행을 하나로 묶는 기준이 된다.
- `<association>`: 1:1 (게시글 → 작성자), `<collection>`: 1:N (게시글 → 댓글 목록).
- 단순 이름 차이는 `map-underscore-to-camel-case`나 SQL 별칭으로 해결하고, 중첩 구조일 때 resultMap을 쓴다.

## 주의
- 조인한 테이블 컬럼 이름이 겹치면(`id`) 별칭으로 구분해야 값이 섞이지 않는다.
- `<id>`를 빠뜨리면 collection이 부모 행마다 따로 만들어질 수 있다.

## summary-beginner

조회 결과 표의 각 칸을 자바 객체의 어느 칸에 넣을지 적어 둔 "짝 맞추기 표"예요. 게시글 안에 작성자, 댓글 목록처럼 객체 안에 객체가 들어갈 때 특히 필요해요.

## summary-junior

`<resultMap>`은 `<id>`·`<result>`로 칼럼과 프로퍼티를 잇고, `<association>`(has-one)과 `<collection ofType>`(목록)으로 조인 결과를 중첩 객체로 묶는다. `<constructor>`로 생성자 주입도 한다.

## summary-senior

MyBatis는 DB 구조가 객체 모델과 다를 수 있다고 보고 그 간극을 결과 매핑으로 메운다. 매핑을 SQL과 분리해 유연함을 얻는 대신, 칼럼 별칭과 id 설계를 개발자가 직접 맞춰야 한다.

## body-beginner

이사할 때 상자마다 "부엌", "침실" 라벨을 붙이는 것과 비슷해요. 조회 결과는 한 줄로 쭉 이어진 표인데, 자바에서는 "게시글 상자 안에 작성자 상자, 댓글 상자 여러 개"처럼 정리해야 해요. resultMap은 표의 어느 칸이 어느 상자의 어느 자리로 가는지 적은 라벨표예요.

## 용어
- **칼럼**: DB 조회 결과 표의 세로 칸 이름이에요. 예: `author_id`.
- **프로퍼티**: 자바 객체의 필드 이름이에요. 예: `author.id`.
- **association**: 하나만 딸린 객체(게시글의 작성자 한 명)를 채우는 부분이에요.
- **collection**: 여러 개 딸린 목록(게시글의 댓글들)을 채우는 부분이에요.

칼럼 이름과 필드 이름이 그대로 같으면 MyBatis가 알아서 맞춰 주기 때문에 resultMap이 필요 없어요. 조인으로 여러 테이블을 한 번에 읽어 객체 안에 객체를 만들 때, AI가 쓴 매퍼에서 긴 `<resultMap>`을 보게 될 거예요.

## body-junior

## 핵심
- `<id>`와 `<result>`는 칼럼 하나를 프로퍼티 하나에 잇는다. 차이는 `<id>`가 객체 인스턴스를 구분하는 기준이라는 점이며, 캐시와 중첩 결과 매핑에서 성능을 높인다.
- `property`에는 `address.street.number`처럼 점 표기로 깊은 프로퍼티를 적을 수 있다.
- `<collection>`은 `ofType`으로 목록 안 요소 타입을 적는다. 프로퍼티 타입(List)과 요소 타입을 구분하기 위해서다.
- 조인할 때는 칼럼 별칭을 겹치지 않게 주고, 다른 resultMap을 재사용하면 `columnPrefix`로 접두어를 지정한다.

## 순서
1. SQL이 조인 결과를 한 줄씩 돌려준다.
2. MyBatis가 각 줄에서 부모의 `<id>` 칼럼을 보고 이미 만든 객체인지 확인한다.
3. 새 부모면 객체를 만들고, 같은 부모면 기존 객체를 쓴다.
4. 같은 줄의 자식 칼럼으로 association 객체를 채우거나 collection에 요소를 더한다.

2단계가 있어서 부모가 같은 여러 줄이 하나의 객체로 접힌다. `<id>`가 없거나 유일하지 않으면 이 판단이 흐려지므로, 가능하면 기본키를 `<id>`로 둔다.

## 주의
- `autoMapping`을 FULL로 두면 조인 결과에서 Blog와 Author의 `id`가 섞일 수 있다. 기본값은 PARTIAL이다.
- 자식 객체는 칼럼 하나라도 null이 아니면 만들어진다. 바꾸려면 `notNullColumn`을 쓴다.

## body-senior

## 설계 의도
문서는 MyBatis가 "데이터베이스는 원하는 모양이 아니다"라는 기준으로 만들어졌다고 말한다. 정규화가 완벽하지 않고 하나의 DB가 모든 애플리케이션에 맞을 수도 없으니, 매핑을 SQL과 따로 서술해 객체 모델을 지키게 한 것이다. 간단한 구문은 resultType과 이름 기준 자동 매핑으로 충분하고, resultMap은 관계를 서술할 때 필요하다.

## 다른 선택지
- 연관 객체를 `select` 속성으로 별도 구문에서 읽을 수 있다. 단순하지만 큰 목록에서는 N+1 문제가 생긴다. 조인한 ResultSet을 `resultMap` 속성으로 연결한 중첩 결과가 그 대안이다.
- 불변 객체가 필요하면 `<constructor>`의 `idArg`·`arg`로 생성자에 값을 넣는다. 3.4.3부터 `name`으로 매개변수를 지정해 순서와 상관없이 쓸 수 있다.
- 한 결과에서 타입이 갈리면 `<discriminator>`가 칼럼 값에 따라 다른 resultMap을 고른다. 일치하는 경우가 없으면 바깥 resultMap을 쓴다.

## 위험
association·collection 중첩 단계에는 제한이 없어서 하나의 resultMap이 지나치게 커지기 쉽다. 문서도 매핑할 때 성능을 생각하라고 경고한다. 큰 매핑은 한 번에 만들지 말고 조금씩 늘리며 테스트로 확인하는 편이 디버깅에 유리하다.

## diagram
flowchart TD
R[조인 결과 한 줄] --> I{이 부모 id를 이미 만들었나}
I -->|처음| N[부모 객체 새로 만들기]
I -->|이미 있음| E[기존 부모 객체 쓰기]
N --> F[자식 칼럼으로 association 채우거나 collection에 추가]
E --> F
F -->|다음 줄| R

## practice
- 칼럼과 필드 이름 차이만 있으면 `map-underscore-to-camel-case`나 SQL 별칭으로 풀고, 객체 안에 객체가 필요할 때 resultMap을 쓴다.
- `<id>`에는 가능하면 기본키를 둔다. 없거나 유일하지 않으면 같은 부모를 알아보는 판단이 흐려진다.
- 조인한 테이블들의 `id`처럼 겹치는 칼럼은 별칭으로 구분한다.
- 불변 객체는 `<constructor>`로, 한 결과에서 타입이 갈리면 `<discriminator>`로 매핑한다.
- 큰 매핑은 한 번에 만들지 말고 조금씩 늘리며 테스트로 확인한다.

## interview
- **Q. resultType과 resultMap은 어떻게 나눠 쓰나요?**
  - 이름 기준 자동 매핑으로 충분한 단순 구문은 resultType, 중첩 객체나 관계를 서술해야 하면 resultMap을 쓴다.
- **Q. `<id>`와 `<result>`의 차이는?**
  - 둘 다 칼럼을 프로퍼티에 잇지만, `<id>`는 객체 인스턴스를 구분하는 기준이라 중첩 결과에서 같은 부모 행을 묶고 캐시 성능에도 영향을 준다.
- **Q. autoMapping을 FULL로 두면 어떤 문제가 생길 수 있나요?**
  - 조인 결과에서 서로 다른 테이블의 id가 섞여 엉뚱한 객체에 채워질 수 있다. 기본값 PARTIAL을 유지하고 별칭을 준다.

## example

```xml
<resultMap id="postWithComments" type="PostDetail">
  <id property="id" column="post_id"/>
  <result property="title" column="title"/>
  <association property="author" javaType="Author">
    <id property="id" column="author_id"/>
    <result property="nickname" column="author_nickname"/>
  </association>
  <collection property="comments" ofType="Comment">
    <id property="id" column="comment_id"/>
    <result property="content" column="comment_content"/>
  </collection>
</resultMap>
```

```xml
<select id="findDetail" resultMap="postWithComments">
  SELECT p.id AS post_id, p.title,
         u.id AS author_id, u.nickname AS author_nickname,
         c.id AS comment_id, c.content AS comment_content
  FROM posts p
  JOIN users u ON u.id = p.user_id
  LEFT JOIN comments c ON c.post_id = p.id
  WHERE p.id = #{id}
</select>
```

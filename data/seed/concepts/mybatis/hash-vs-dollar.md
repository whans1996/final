---
name: #{}와 ${}의 차이 (SQL 인젝션)
category: mybatis
difficulty: JUNIOR
reference: https://mybatis.org/mybatis-3/ko/sqlmap-xml.html
ncs: 2001020205_23v6, 2001020611_25v6
prereq: Mapper 인터페이스와 XML 매퍼
---

## summary

MyBatis의 #{}는 PreparedStatement 파라미터(?)를 만들어 그 자리에 값을 설정하고, ${}는 문자열을 바꾸거나 이스케이프하지 않고 SQL 구문에 그대로 넣는다. 사용자 입력을 ${}로 넘기면 SQL 주입 공격에 노출된다.

## body

## 핵심
- `#{}`를 쓰면 MyBatis가 PreparedStatement 파라미터를 만들고, JDBC에서 `?`로 값을 넘기는 것과 같은 방식으로 동작한다.
- `${column}`은 지정한 문자열로 직접 대체되며, MyBatis는 그 문자열을 변경하거나 이스케이프하지 않는다.
- `${}`는 테이블·칼럼 이름 같은 SQL 메타데이터가 동적이거나, ORDER BY처럼 구문에 변하지 않는 값을 넣고 싶을 때 쓴다.

## 주의
- 사용자로부터 받은 값을 변경 없이 `${}`로 넘기면 SQL 주입 공격에 노출되므로 그렇게 쓰지 않는다.
- 사용자 입력을 다뤄야 한다면 언제나 직접 이스케이프하고 검사한다.

## summary-beginner

`#{}`는 SQL의 `?` 자리에 값을 따로 채워 넣고, `${}`는 글자를 SQL 문장에 그대로 끼워 넣어요. 사용자가 입력한 값은 꼭 봉투(`#{}`)에 넣어야 안전해요.

## summary-junior

`#{value}`는 "prepared" 되어 PreparedStatement 파라미터(`?`)에 값이 설정되고, `${column}`은 지정한 문자열로 직접 대체되며 이스케이프되지 않는다. `${}`는 테이블·칼럼 이름처럼 SQL 메타데이터가 동적일 때 유용하다.

## summary-senior

`#{}`는 PreparedStatement 파라미터로 값을 안전하게 넣고, `${}`는 칼럼 이름이나 ORDER BY처럼 구문 자체를 바꾸는 문자열 대체를 맡는다. 대신 `${}`는 이스케이프를 하지 않으므로 사용자 입력 검사는 호출하는 쪽이 직접 해야 한다.

## body-beginner

식당 주문서를 떠올려 보세요. `#{}`는 주문서 양식의 "메뉴" 칸에 손님이 쓴 글자를 그대로 칸 안에만 적는 거예요. 손님이 "그리고 계산은 공짜"라고 써도 그냥 메뉴 이름으로 취급돼요. `${}`는 손님이 쓴 글자를 주방 지시서 본문에 그대로 옮겨 적는 거라, 엉뚱한 지시가 섞여 들어갈 수 있어요.

## 용어
- **바인딩**: SQL 문장은 먼저 정해 두고, 값만 나중에 정해진 자리에 끼워 넣는 일이에요.
- **SQL 인젝션**: 입력값에 SQL 조각을 섞어 원래 의도와 다른 쿼리를 실행시키는 공격이에요.
- **PreparedStatement**: 값 자리를 `?`로 비워 둔 SQL을 미리 준비해 두는 JDBC 방식이에요.

정렬할 칼럼 이름처럼 SQL 구조 자체가 바뀌어야 하는 자리에서는 `${}`가 쓰이기도 해요. 다만 사용자가 보낸 값을 그대로 `${}`에 넣는 건 안전하지 않아서, 그런 값은 직접 확인하고 이스케이프해야 해요.

## body-junior

## 핵심
- `#{}`를 쓰면 MyBatis가 PreparedStatement 파라미터를 만들고 `?` 자리에 값을 설정한다.
- Integer·String 같은 단순 타입은 프로퍼티가 없어 파라미터 전체가 값을 대체하고, User 같은 객체를 넘기면 id·username 같은 프로퍼티를 찾아 PreparedStatement 파라미터로 전달한다.
- `${}`는 문자열을 그대로 SQL에 끼우며, MyBatis는 이 문자열을 바꾸거나 이스케이프하지 않는다.
- `${}`가 쓸모 있는 곳은 ORDER BY 대상이나 조회할 칼럼 이름처럼 SQL 메타데이터가 동적인 경우다.

## 순서
1. MyBatis가 구문을 읽을 때 `${}`는 먼저 문자열로 치환되어 SQL 텍스트의 일부가 된다.
2. `#{}` 자리는 "prepared" 되어 PreparedStatement의 `?` 파라미터가 된다.
3. `#{}`에 해당하는 값은 그 `?` 파라미터에 설정된다.

`${}`가 문장 구조를 만드는 단계에 끼어들기 때문에 입력에 따옴표나 키워드가 있으면 SQL 자체가 바뀐다. `#{}`는 구조가 정해진 뒤 값만 넣으므로 그럴 수 없다.

## 주의
- 사용자 입력을 `${}`로 넘기지 않는다. 사용자에게 받은 값을 변경 없이 구문에 넣으면 SQL 주입 공격에 노출될 수 있다.
- 사용자 입력이 섞일 수 있다면 그 값을 직접 이스케이프하고 검사한다.

## body-senior

## 설계 의도
MyBatis는 `#{}`를 PreparedStatement 파라미터로 만들어, 안전한 바인딩을 기본 문법으로 둔다. 그러나 테이블·칼럼 이름이나 ORDER BY 대상은 PreparedStatement 파라미터로 바인딩할 수 없어서, 문자열 대체 `${}`를 별도 문법으로 남겼다.

## 포기한 것
`${}`에 대해 MyBatis는 이스케이프도 검사도 하지 않는다. 그래서 사용자 입력이라면 언제나 직접 이스케이프하고 검사해야 한다는 책임이 호출 코드에 남는다.

## 다른 선택지
- 값만 바뀌는 자리라면 `#{}`로 충분하다. `${}`는 테이블·칼럼 이름처럼 메타데이터가 바뀌는 자리로 좁혀 쓰는 편이 안전하다.
- 문서 예시처럼 칼럼 이름만 `${column}`으로 바꾸고 비교할 값은 `#{value}`로 두면, 문자열 대체를 칼럼 이름 한 곳으로 묶을 수 있다.

## 위험
사용자로부터 받은 값이 변경 없이 `${}`에 들어가면 SQL 주입 공격에 노출된다. `${}`를 쓰는 메서드는 그 문자열이 어디서 오는지 호출 경로까지 함께 검토해 보자.

## example

```xml
<!-- 위험: keyword에 따옴표와 OR 1=1을 넣으면 전체 조회 -->
<select id="searchUnsafe" resultType="Post">
  SELECT * FROM posts WHERE title LIKE '%${keyword}%'
</select>
```

```xml
<!-- 안전 -->
<select id="search" resultType="Post">
  SELECT * FROM posts
  WHERE title LIKE CONCAT('%', #{keyword}, '%')
  ORDER BY
  <choose>
    <when test="sort == 'POPULAR'">like_count DESC</when>
    <otherwise>created_at DESC</otherwise>
  </choose>
</select>
```

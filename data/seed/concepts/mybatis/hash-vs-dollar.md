---
name: #{}와 ${}의 차이 (SQL 인젝션)
category: mybatis
difficulty: JUNIOR
reference: https://mybatis.org/mybatis-3/ko/sqlmap-xml.html
---

## summary

MyBatis에서 #{}는 PreparedStatement의 파라미터(?)로 안전하게 바인딩되고, ${}는 값을 SQL 문자열에 그대로 끼워 넣는다. 사용자 입력을 ${}로 넣으면 SQL 인젝션이 생긴다.

## body

## 핵심
- `#{keyword}` → `WHERE title LIKE ?` 로 바뀌고 값은 따로 전달된다. 입력에 따옴표가 있어도 SQL 구조가 바뀌지 않는다.
- `${column}` → 값이 SQL 텍스트 자체가 된다.
- `${}`가 필요한 경우는 정렬 컬럼명처럼 파라미터로 바인딩할 수 없는 자리뿐이다.

## AI 코드에서 보이는 모습
정렬·검색 기능을 만들 때 AI가 `ORDER BY ${sort}`나 `LIKE '%${keyword}%'`를 쓰는 경우가 있다. 리뷰에서 꼭 확인할 지점이다.

## 주의
`${}`를 써야 한다면 enum이나 화이트리스트로 검증된 값만 넘긴다. LIKE 검색은 `CONCAT('%', #{keyword}, '%')`로 쓴다.

## summary-beginner

`#{}`는 값을 봉투에 넣어 따로 건네는 방식이고, `${}`는 값을 SQL 문장에 그대로 받아 적는 방식이에요. 사용자가 입력한 값은 꼭 봉투(`#{}`)에 넣어야 안전해요.

## summary-junior

`#{value}`는 PreparedStatement의 `?` 자리에 값을 바인딩하고, `${column}`은 문자열을 이스케이프 없이 SQL 텍스트로 바로 치환한다. `${}`는 칼럼·테이블 이름처럼 SQL 메타데이터가 바뀔 때만 쓴다.

## summary-senior

`#{}`는 안전한 바인딩을 기본으로 삼고, `${}`는 바인딩할 수 없는 SQL 구조를 바꾸는 탈출구로 남겨 두었다. 그 탈출구는 검증 책임을 전부 개발자에게 넘긴다.

## body-beginner

식당 주문서를 떠올려 보세요. `#{}`는 주문서 양식의 "메뉴" 칸에 손님이 쓴 글자를 그대로 칸 안에만 적는 거예요. 손님이 "그리고 계산은 공짜"라고 써도 그냥 메뉴 이름으로 취급돼요. `${}`는 손님이 쓴 글자를 주방 지시서 본문에 그대로 옮겨 적는 거라, 엉뚱한 지시가 섞여 들어갈 수 있어요.

## 용어
- **바인딩**: SQL 문장은 먼저 정해 두고, 값만 나중에 정해진 자리에 끼워 넣는 일이에요.
- **SQL 인젝션**: 입력값에 SQL 조각을 섞어 원래 의도와 다른 쿼리를 실행시키는 공격이에요.
- **PreparedStatement**: 값 자리를 `?`로 비워 둔 SQL을 미리 준비해 두는 JDBC 방식이에요.

검색창, 정렬 버튼처럼 사용자가 고른 값이 쿼리에 들어가는 기능에서 이 차이를 꼭 확인하게 돼요. AI가 만든 매퍼 XML에서 `${`가 보이면 "이 값이 사용자 입력인가?"부터 물어보세요.

## body-junior

## 핵심
- `#{}`를 쓰면 MyBatis가 PreparedStatement 파라미터를 만들고 `?` 자리에 값을 설정한다.
- 파라미터가 Integer·String 같은 단순 타입이면 그 값 전체가 `#{}` 자리에 들어가고, User 같은 객체면 `#{username}`처럼 프로퍼티를 찾아 넘긴다.
- `${}`는 문자열을 그대로 SQL에 끼우며, MyBatis는 이 문자열을 바꾸거나 이스케이프하지 않는다.
- `${}`가 쓸모 있는 곳은 ORDER BY 대상이나 조회할 칼럼 이름처럼 SQL 메타데이터가 동적인 경우다.

## 순서
1. MyBatis가 구문을 읽을 때 `${}`는 먼저 문자열로 치환되어 SQL 텍스트의 일부가 된다.
2. 남은 `#{}`는 `?`로 바뀌고 PreparedStatement가 준비된다.
3. 실행할 때 `#{}`의 값이 `?`에 따로 전달된다.

`${}`가 문장 구조를 만드는 단계에 끼어들기 때문에 입력에 따옴표나 키워드가 있으면 SQL 자체가 바뀐다. `#{}`는 구조가 정해진 뒤 값만 넣으므로 그럴 수 없다.

## 주의
- 사용자 입력을 `${}`로 넘기지 않는다. 문서도 SQL 주입 공격에 노출된다고 경고한다.
- 꼭 써야 하면 값 목록을 미리 정해 두고 그 안의 값인지 직접 확인한다.

## body-senior

## 설계 의도
statementType의 기본값이 PREPARED인 것처럼 MyBatis는 바인딩을 기본 경로로 둔다. 그러나 테이블·칼럼 이름이나 ORDER BY 대상은 PreparedStatement 파라미터로 바인딩할 수 없어서, 문자열 대체 `${}`를 별도 문법으로 남겼다. 두 문법을 눈에 띄게 다르게 만든 것은 리뷰에서 위험 지점을 쉽게 찾게 하려는 효과도 있다.

## 포기한 것
`${}`에 대해 MyBatis는 이스케이프도 검사도 하지 않는다. 안전성 판단을 프레임워크가 아니라 호출 코드가 떠안는다. 문서는 사용자 입력이라면 언제나 직접 이스케이프하고 확인하라고 한다.

## 다른 선택지
- 정렬처럼 선택지가 정해진 경우 `<choose>`·`<when>`으로 허용된 SQL 조각만 고르게 하면 `${}` 없이 구조를 바꿀 수 있다.
- 값만 바뀌는 경우라면 LIKE 패턴도 `#{}`로 바인딩하고, 패턴 가공은 `<bind>`나 SQL 함수로 처리한다.

## 위험
`${}` 한 곳이 매퍼 전체의 안전성을 결정한다. 처음에는 내부 상수만 넘기던 자리가 나중에 요청 파라미터와 이어지는 경우가 흔하므로, `${}`를 쓰는 메서드는 호출 경로까지 함께 검토한다.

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

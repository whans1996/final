---
name: 페이징 쿼리 (LIMIT·OFFSET과 COUNT)
category: mybatis
difficulty: JUNIOR
reference: https://mybatis.org/mybatis-3/ko/sqlmap-xml.html
---

## summary

목록은 한 번에 다 가져오기보다 한 페이지씩 나눠 조회하는 편이 좋다. MyBatis에서는 페이지 크기·위치 값을 `#{}`로 PreparedStatement 파라미터에 바인딩하고, 목록과 개수 구문이 함께 쓰는 WHERE는 재사용할 수 있는 `<sql>` 조각으로 정의한다.

## body

## 핵심
- 페이지 크기·위치 값은 `#{size}`·`#{offset}`으로 넘긴다. `#{}`는 PreparedStatement의 `?` 파라미터로 바인딩되고, 숫자 같은 단순 타입은 값 전체가 그 자리에 들어간다.
- 목록과 COUNT 구문의 WHERE는 `<sql id>` 조각으로 한 번만 정의하고 `<include refid>`로 불러 쓰는 편이 조건이 어긋나지 않아 안전하다.
- 정렬 기준 마지막에는 id 같은 고유 키를 넣어 두는 습관을 들이자.

## 주의
- `ORDER BY` 칼럼처럼 SQL 구조가 바뀌는 곳에는 `${}` 문자열 대체를 쓰게 되는데, 사용자 입력을 그대로 넘기면 SQL 주입 공격에 노출된다.
- 그래서 요청으로 받은 정렬 값은 직접 이스케이프하고 허용된 값인지 검사해야 한다.

## summary-beginner

책을 한 번에 다 펼치지 않고 한 쪽씩 넘겨 보듯, 목록을 몇 개씩 잘라서 가져오는 방법이에요. "이번 쪽 내용"과 "전체 몇 쪽인지"를 따로 물어봐요.

## summary-junior

목록 구문의 페이지 크기와 위치 값은 `#{size}`·`#{offset}`으로 넘겨 PreparedStatement 파라미터로 바인딩한다. 공통 WHERE는 `<sql id>` 조각으로 정의하고 목록·COUNT 두 구문에서 `<include refid>`로 불러 쓴다.

## summary-senior

MyBatis는 페이징 전용 문법 없이 SQL을 직접 쓰게 하므로 DB 방언을 매퍼가 떠안는다. `<sql>` 조각 재사용과 `#{}` 바인딩으로 조건 중복과 주입 위험을 함께 줄이는 것이 MyBatis식 해법이다.

## body-beginner

게시판 화면 아래의 "1 2 3 … 10" 버튼을 떠올려 보세요. 글이 천 개 있어도 화면에는 20개만 보여 주고, 버튼 개수를 정하려면 "전체 글이 몇 개인지"도 알아야 해요. 그래서 페이징은 보통 두 번 물어봐요. "이번 쪽 20개 주세요"와 "전체 몇 개예요?"예요.

## 용어
- **`#{}`**: SQL 속 값 자리를 표시해요. MyBatis가 이 자리를 PreparedStatement의 `?` 파라미터로 바꿔 값을 넣어 줘요.
- **`${}`**: 값을 SQL 글자 그대로 끼워 넣어요. 사용자 입력에 쓰면 SQL 주입 공격에 노출돼서 위험해요.
- **SQL 조각**: 여러 SQL에서 똑같이 쓰는 부분을 한 번만 적어 두고 불러 쓰는 것이에요.

목록 API, 검색 결과 화면, 관리자 표 화면을 만들 때 AI 코드에서 거의 항상 보게 되는 모양이에요. 처음에는 목록 쿼리와 개수 쿼리가 같은 SQL 조각을 불러 쓰는지부터 비교해 보는 걸 추천해요.

## body-junior

## 핵심
- `<sql id="searchWhere">`로 다른 구문에서 재사용할 SQL 조각을 정의하고, 목록·COUNT 구문에서 `<include refid="searchWhere"/>`로 넣는다.
- `#{size}`·`#{offset}`은 PreparedStatement 파라미터(`?`)로 바인딩된다. 숫자 같은 단순 타입이면 그 값 전체가 자리에 들어간다.
- 정렬 대상 칼럼처럼 SQL 구조가 바뀌는 부분에 `${}`를 쓰면 값이 그대로 SQL에 들어간다. 사용자 입력이면 SQL 주입 위험이 있다.

## 순서
1. `<include refid>`가 가리키는 `<sql>` 조각은 로딩 시점에 구문 안에 정적으로 들어간다.
2. 실행할 때 `#{}` 자리는 `?`가 되고, 파라미터 객체에서 같은 이름의 프로퍼티 값을 찾아 넣는다.
3. 결과 행은 칼럼 이름 기준으로 resultType의 자바빈 프로퍼티에 자동 매핑된다.

offset은 서비스에서 계산해 값만 넘기는 편이 SQL을 읽고 검증하기 쉽다. 조각이 로딩 시점에 끼워지므로, 조건을 바꿀 때 조각 한 곳만 고치면 두 구문에 함께 반영된다.

## 주의
- 조건을 추가할 때는 한쪽 구문이 아니라 공유 조각에 넣는 습관을 들이자.
- 정렬 기준을 요청으로 받아 `${}`에 넣는다면, 사용자 입력은 직접 이스케이프하고 허용된 값인지 검사해야 한다.

## body-senior

## 설계 의도
MyBatis는 페이징 전용 문법을 두지 않고 SQL을 그대로 쓰게 한다. 대신 `<sql>` 조각을 로딩 시점에 정적으로 끼워 넣는 재사용 수단을 준다. 조각 안의 프로퍼티 값은 포함하는 쪽마다 달라질 수 있어서, 같은 WHERE를 목록과 COUNT에서 공유하면서도 일부를 바꿔 쓸 수 있다.

## 포기한 것
SQL을 직접 쓰는 만큼 DB 방언(MySQL의 LIMIT·OFFSET 등)을 매퍼가 그대로 떠안는다. DB를 여러 개 지원해야 하면 databaseIdProvider를 설정하고 구문별 `databaseId`로 나누는 방법이 있다. 같은 구문에 databaseId가 있는 것과 없는 것이 함께 있으면 뒤쪽은 무시된다.

## 다른 선택지와 위험
- 정렬을 `${}`로 바꾸는 것은 빠른 방법이지만, 문서가 경고하듯 사용자 입력을 그대로 넘기면 SQL 주입에 노출된다.
- 목록 구문이 든 매퍼에 `<cache>`를 켜면 캐시 설정은 그 네임스페이스의 모든 구문에 묶인다. 특정 select 결과만 캐시에서 빼고 싶다면 그 구문의 `useCache`·`flushCache` 속성을 바꾼다.
- 오래 걸리는 COUNT가 걱정되면 구문의 `timeout`으로 최대 대기 시간을 둘 수 있지만, 드라이버에 따라 지원되지 않을 수 있다.

## example

```xml
<sql id="searchWhere">
  <where>
    status = 'PUBLISHED'
    <if test="category != null">AND category = #{category}</if>
  </where>
</sql>
```

```xml
<select id="findPage" resultType="Concept">
  SELECT id, name, category, difficulty FROM concepts
  <include refid="searchWhere"/>
  ORDER BY created_at DESC, id DESC
  LIMIT #{size} OFFSET #{offset}
</select>
```

```xml
<select id="count" resultType="long">
  SELECT COUNT(*) FROM concepts
  <include refid="searchWhere"/>
</select>
```

```java
// Service
long total = conceptMapper.count(query);
List<Concept> items = conceptMapper.findPage(query);   // query.offset() = (page - 1) * size
return new PageResponse<>(items, total, query.page(), query.size());
```

---
name: 페이징 쿼리 (LIMIT·OFFSET과 COUNT)
category: mybatis
difficulty: JUNIOR
reference: https://mybatis.org/mybatis-3/ko/sqlmap-xml.html
prereq: Mapper 인터페이스와 XML 매퍼, 여러 파라미터 전달 (@Param)
ncs: 2001020205_23v6, 2001020413_19v4, 2001020408_19v4
---

## summary

목록 API는 보통 한 번에 일부만 돌려준다. MySQL에서는 보통 LIMIT·OFFSET으로 한 페이지를 가져오고, 같은 조건의 COUNT(*)로 전체 개수를 구해 페이지 정보를 만든다.

## body

## 핵심
- `OFFSET = (page - 1) * size`. 페이지 번호 계산은 Java(DTO)에서 하고 SQL에는 값만 넘긴다.
- 목록 쿼리와 COUNT 쿼리는 **같은 WHERE 조건**을 써야 한다. `<sql>` 조각으로 공유하면 어긋나지 않는다.
- 페이지마다 같은 순서로 나오게 하려면 `ORDER BY`를 두고 고유 키(id)를 마지막 정렬 기준으로 넣는 편이 좋다.
- size에는 상한(예: 100)을 두기를 권한다.

## 주의
- OFFSET이 큰 뒤쪽 페이지는 느려지기 쉽다. 무한 스크롤처럼 끝없이 넘기는 화면은 "마지막으로 본 id 다음부터"(커서 방식)로 가져오는 편이 좋다.
- 정렬 컬럼을 사용자 입력으로 받을 때는 `${}` 대신 `<choose>`나 enum 화이트리스트로 고른다. `${}`는 문자열을 바꾸거나 이스케이프하지 않고 그대로 넣기 때문이다.

## summary-beginner

책을 한 번에 다 펼치지 않고 한 쪽씩 넘겨 보듯, 목록을 몇 개씩 잘라서 가져오는 방법이에요. "이번 쪽 내용"과 "전체 몇 쪽인지"를 따로 물어봐요.

## summary-junior

목록 구문에 `LIMIT #{size} OFFSET #{offset}`을 두고, 같은 조건의 COUNT 구문을 따로 만든다. 공통 WHERE는 `<sql id>` 조각으로 정의하고 두 구문에서 `<include refid>`로 불러 쓴다.

## summary-senior

목록과 개수를 두 구문으로 나누면 각각 단순해지지만 조건이 어긋날 위험이 생긴다. `<sql>` 조각 재사용과 `#{}` 바인딩으로 그 위험과 주입 위험을 함께 줄이는 것이 MyBatis식 해법이다.

## body-beginner

게시판 화면 아래의 "1 2 3 … 10" 버튼을 떠올려 보세요. 글이 천 개 있어도 화면에는 20개만 보여 주고, 버튼 개수를 정하려면 "전체 글이 몇 개인지"도 알아야 해요. 그래서 페이징은 보통 두 번 물어봐요. "이번 쪽 20개 주세요"와 "전체 몇 개예요?"예요.

## 용어
- **LIMIT**: 몇 개까지만 가져올지 정하는 SQL 문법이에요.
- **OFFSET**: 앞에서 몇 개를 건너뛸지 정해요. 3쪽이면 앞의 두 쪽만큼 건너뛰어요.
- **COUNT(\*)**: 조건에 맞는 행이 모두 몇 개인지 세는 SQL이에요.
- **SQL 조각**: 여러 SQL에서 똑같이 쓰는 부분을 한 번만 적어 두고 불러 쓰는 것이에요.

목록 API, 검색 결과 화면, 관리자 표 화면을 만들 때 이런 모양을 만나게 돼요. 목록 쿼리와 개수 쿼리의 조건이 서로 같은지 꼭 비교해 보세요.

## body-junior

## 핵심
- `<sql id="searchWhere">`로 다른 구문에서 재사용할 SQL 조각을 정의하고, 목록·COUNT 구문에서 `<include refid="searchWhere"/>`로 넣는다.
- `#{size}`·`#{offset}`은 PreparedStatement 파라미터(`?`)로 바인딩된다. 예제처럼 검색 조건 객체를 넘기면 그 객체의 `size`·`offset` 프로퍼티 값이 들어가고, Integer 같은 단순 타입 하나를 넘기면 프로퍼티가 없으므로 파라미터 전체가 그 자리에 들어간다.
- 정렬 대상 칼럼처럼 SQL 구조가 바뀌는 부분에 `${}`를 쓰면 MyBatis는 문자열을 바꾸거나 이스케이프하지 않고 그대로 SQL에 넣는다. 사용자 입력이면 SQL 주입 위험이 있다.

## 순서
1. 서비스가 페이지 번호와 크기로 offset을 계산해 검색 조건 객체에 담는다.
2. COUNT 구문으로 전체 개수를 구한다.
3. 같은 조건으로 목록 구문을 실행해 한 페이지를 가져온다.
4. 두 결과로 페이지 응답을 만든다.

offset 계산을 SQL 밖에서 하는 이유는 SQL에는 값만 바인딩하는 편이 읽기 쉽고 검증하기 쉬워서다. 두 쿼리가 같은 `<sql>` 조각을 쓰기 때문에 순서를 바꿔도 결과 조건은 같다.

## 주의
- 조건을 한쪽 구문에만 추가하면 페이지 수와 실제 목록이 어긋난다. 조건은 공유 조각에만 넣는 습관을 들인다.
- 정렬 기준을 요청으로 받으면 `<choose>`로 허용된 정렬만 고르게 한다.

## body-senior

## 설계 의도
이 카드의 방식은 페이징을 SQL(LIMIT·OFFSET)로 직접 쓰고, 반복되는 부분은 MyBatis `<sql>` 조각으로 재사용한다. `<sql>` 조각은 로딩 시점에 정적으로 포함된다. 조각 안의 프로퍼티 값은 포함하는 쪽마다 달라질 수 있어서, 같은 WHERE를 목록과 COUNT에서 공유하면서도 일부를 바꿔 쓸 수 있다.

## 포기한 것
SQL을 직접 쓰는 만큼 DB 방언(MySQL의 LIMIT·OFFSET 등)을 매퍼가 그대로 떠안는다. DB를 여러 개 지원해야 하면 databaseIdProvider를 설정하고 구문별 `databaseId`로 나누는 방법이 있다. 같은 구문에 databaseId가 있는 것과 없는 것이 함께 있으면 뒤에 말한 쪽, 곧 databaseId가 없는 구문이 무시된다.

## 다른 선택지와 위험
- 정렬을 `${}`로 바꾸는 것은 빠른 방법이지만, 문서가 경고하듯 사용자 입력을 그대로 넘기면 SQL 주입에 노출된다.
- 매퍼 파일에 `<cache>`를 켜면 캐시가 그 네임스페이스에 묶여 select 결과가 캐시되고, insert·update·delete 구문이 캐시를 지운다. flushInterval을 두지 않으면 주기적으로 지우지 않고 구문이 호출될 때만 지운다. 자주 바뀌는 목록에 캐시를 붙일 때는 이 동작을 먼저 확인하기를 권한다.
- 오래 걸리는 COUNT가 걱정되면 구문의 `timeout`으로 최대 대기 시간을 둘 수 있다. 다만 드라이버에 따라 지원되지 않을 수 있다.

## diagram
sequenceDiagram
participant S as 서비스
participant M as 매퍼
participant D as DB
S->>S: offset = (page - 1) * size 계산
S->>M: COUNT 구문 호출 (검색 조건)
M->>D: 공통 WHERE 조각 + COUNT
D-->>M: 전체 개수
M-->>S: 전체 개수
S->>M: 목록 구문 호출 (같은 조건)
M->>D: 같은 WHERE + ORDER BY + LIMIT·OFFSET
D-->>M: 한 페이지 행
M-->>S: 목록
S->>S: 목록과 전체 개수로 페이지 응답 생성

## practice
- 게시판, 검색 결과, 관리자 표처럼 목록을 나눠 보여 주는 API에서 쓴다.
- 목록과 COUNT 구문의 WHERE는 `<sql>` 조각 하나로 공유해 조건이 어긋나지 않게 한다.
- 정렬 기준은 `<choose>`나 enum 허용 목록으로 고른다.

## interview
- **Q. 목록 쿼리와 COUNT 쿼리를 따로 둘 때 주의할 점은?**
  - 두 구문이 같은 WHERE 조건을 써야 한다. 조건을 `<sql>` 조각에 두고 양쪽에서 include하면 어긋나지 않는다.
- **Q. MyBatis가 결과 개수를 제한하려고 제공하는 수단은?**
  - Mapper 메서드에 `RowBounds` 인스턴스를 넘길 수 있다. 이 카드는 그 대신 SQL의 LIMIT·OFFSET으로 직접 조회하는 방식을 다룬다.
- **Q. 정렬 칼럼을 요청으로 받을 때 `${}`에 바로 넣으면 안 되는 이유는?**
  - `${}`는 문자열을 이스케이프 없이 SQL에 넣어 주입 위험이 있다. 허용된 정렬만 choose나 enum으로 고른다.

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

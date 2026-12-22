---
name: SQL 조각 재사용 (<sql>·<include>)
category: mybatis
difficulty: JUNIOR
reference: https://mybatis.org/mybatis-3/ko/sqlmap-xml.html
prereq: Mapper 인터페이스와 XML 매퍼
---

## summary

`<sql id>`는 여러 구문에서 다시 쓸 SQL 조각(컬럼 목록 등)을 정의하고, `<include refid>`로 그 조각을 구문 안에 끼워 넣는다. `<property>`로 별칭 같은 값을 포함할 때마다 다르게 줄 수 있다.

## body

## 핵심
- `<sql id="userColumns">`에 반복되는 컬럼 목록을 한 번만 적고, 각 구문에서 `<include refid="userColumns"/>`로 가져온다.
- 조각 안에 `${alias}`처럼 자리를 두고, `<include>` 안의 `<property name="alias" value="t1"/>`로 값을 채운다. 포함할 때마다 다른 값을 줄 수 있다.
- 이 프로퍼티 값은 실행할 때가 아니라 매퍼를 로딩하는 시점에 정적으로 채워진다.
- `refid` 자체에도 `${include_target}`처럼 프로퍼티를 써서 어떤 조각을 넣을지 바꿀 수 있다.

## 주의
- 조각 안의 `${}`에는 `<property>`로 적은 고정값(별칭·테이블 접두어)만 넣는다. 사용자 입력 값은 `${}` 대신 `#{}`로 바인딩한다. `${}` 문자열 대체에 사용자 값을 넣으면 SQL 주입 공격에 노출된다.
- 조각을 너무 잘게 나누면 실제 실행될 SQL을 읽기 어려워진다. 컬럼 목록처럼 여러 구문이 똑같이 쓰는 부분부터 묶기를 권한다.

## summary-beginner

여러 SQL에 똑같이 들어가는 컬럼 목록을 "도장"으로 한 번 만들어 두고, 필요한 곳마다 꾹 찍어 쓰는 기능이에요. 도장을 고치면 찍은 곳이 모두 함께 바뀌어요.

## summary-junior

`<sql id="...">`로 재사용할 SQL 조각을 정의하고 `<include refid="...">`로 구문에 포함한다. 조각 안의 `${name}` 자리는 `<include>` 안의 `<property name value>`로 로딩 시점에 채운다.

## summary-senior

매퍼 XML 안에서 SQL 중복을 줄이는 텍스트 수준 재사용이다. 컬럼 목록을 한곳에서 관리하는 대신, 구문을 읽을 때 조각 정의를 따라가야 실제 SQL이 보인다.

## body-beginner

회사 서류마다 회사 주소를 손으로 쓰지 않고 주소 도장을 찍는다고 생각해 보세요. 주소가 바뀌면 도장 하나만 새로 파면 돼요. MyBatis의 `<sql>`이 그 도장이고, `<include>`가 도장을 찍는 동작이에요. 게시글 목록 조회, 상세 조회, 검색 조회가 모두 같은 컬럼을 읽는다면 컬럼 목록을 `<sql>`로 한 번만 적어 두고 세 곳에서 `<include>`로 가져와요. 도장에 빈칸을 두고 찍을 때마다 다른 글자를 넣을 수도 있어요.

## 용어
- **SQL 조각(fragment)**: 완전한 SQL 문장이 아니라 그 일부(컬럼 목록, 조건 등)예요.
- **refid**: 가져올 조각의 이름(id)을 가리키는 속성이에요.
- **property**: 조각의 빈칸(`${alias}`)에 넣을 값을 정하는 태그예요.
- **별칭(alias)**: `posts p`의 `p`처럼 테이블을 짧게 부르는 이름이에요.

## 언제 보게 되나
AI가 만든 매퍼 XML 위쪽에 `<sql id="...Columns">`가 있고, 아래 select 구문들이 `<include refid="...">`로 그것을 가져다 쓰는 모양을 보게 돼요.

## body-junior

## 핵심
- `<sql>`은 매퍼 XML의 최상위 엘리먼트 중 하나로, 다른 구문에서 재사용할 SQL 조각을 정의한다.
- `<include refid="userColumns"><property name="alias" value="t1"/></include>`처럼 포함할 때 프로퍼티를 넘기면 조각 안 `${alias}`가 `t1`으로 바뀐다. 같은 조각을 `t1`, `t2`로 두 번 넣을 수도 있다.
- 조각이 다른 조각을 `<include>`할 수 있고, 그때 `refid="${include_target}"`처럼 넘겨받은 프로퍼티로 대상을 정할 수 있다.

## 순서
1. 매퍼 XML을 로딩할 때 `<include>`를 만나면 `refid`의 `<sql>` 조각을 찾는다.
2. `<property>` 값으로 조각 안의 `${...}` 자리를 채운다.
3. 완성된 조각이 구문 안 그 위치에 들어간다.
4. 구문을 실행할 때는 남은 `#{...}`만 PreparedStatement 파라미터로 바인딩된다.

1~3단계가 로딩 시점에 끝나기 때문에, 조각 안 `${}`는 실행 때 들어오는 메서드 파라미터가 아니라 `<property>`로 적어 둔 고정값을 채우는 용도로 쓴다.

## 주의
- 조인한 두 테이블에 같은 조각을 쓸 때는 별칭 프로퍼티를 달리 주고, 겹치는 컬럼 이름은 SQL 별칭으로 구분한다.
- 사용자 입력이 테이블·컬럼 이름을 고르게 해야 한다면 `${}`에 그대로 넣는 대신, 허용 목록과 대조해 검증한 값만 쓴다.

## body-senior

## 설계 의도
MyBatis는 SQL을 개발자가 직접 쓰게 하는 대신, 반복을 줄일 도구로 `<sql>`·`<include>`를 둔다. 프로퍼티 값을 로딩 시점에 정적으로 채우게 해서 조각 재사용을 SQL 텍스트 조립으로 한정했다. 실행 시점의 값은 계속 `#{}` 파라미터 바인딩이 맡는다.

## 다른 선택지와 기준
- 컬럼 이름과 프로퍼티 이름 차이만 문제라면 조각보다 `<resultMap>`이나 SQL 별칭으로 푸는 편이 맞다. 조각은 SQL 텍스트 중복을, 결과 매핑은 객체 매핑 중복을 줄인다.
- 결과 매핑 쪽 재사용은 `<resultMap extends>`나 외부 resultMap 참조로 따로 할 수 있다.
- 테이블·컬럼 이름이 실행 때마다 달라져야 하는 경우는 `${}` 문자열 대체를 쓸 수 있지만, 문서는 사용자 입력을 이렇게 넘기는 것이 안전하지 않다고 경고한다.

## 위험
조각과 `refid` 프로퍼티가 겹겹이 쌓이면 최종 SQL이 어떤 모양인지 XML만 보고 알기 어렵다. 조각은 컬럼 목록처럼 뜻이 분명한 단위로 두고, 중첩은 한두 단계에서 멈추기를 권한다.

## diagram
flowchart LR
S["sql 조각: alias 자리가 있는 컬럼 목록"] --> L[매퍼 로딩]
P["include 안 property: alias 값 p"] --> L
L --> F[조각의 alias 자리를 p로 채워 구문에 삽입]
F --> E["실행할 때는 #{} 값만 바인딩"]

## practice
- 목록·상세·검색 구문이 같은 컬럼을 읽으면 컬럼 목록을 `<sql>`로 한 번만 적는다.
- 목록과 COUNT 구문의 공통 WHERE를 조각으로 공유해 조건이 어긋나지 않게 한다.
- 조각 안 `${}`에는 `<property>`로 적은 별칭·접두어 같은 고정값만 넣고, 사용자 값은 `#{}`로 바인딩한다.
- 조인한 두 테이블에 같은 조각을 쓸 때는 별칭 프로퍼티를 다르게 준다.

## interview
- **Q. `<sql>`·`<include>`는 무엇을 줄이나요?**
  - 여러 구문에 반복되는 SQL 텍스트(컬럼 목록·조건)를 한곳에서 관리하게 해, 고칠 곳을 하나로 모은다.
- **Q. 조각 안 `${}` 프로퍼티는 언제 채워지나요?**
  - 실행 때가 아니라 매퍼를 로딩할 때 정적으로 채워진다. 그래서 메서드 파라미터가 아니라 `<property>`로 적은 고정값을 넣는 데 쓴다.
- **Q. SQL 조각 재사용과 resultMap 재사용은 어떻게 다른가요?**
  - 조각은 SQL 텍스트 중복을, resultMap(extends나 외부 참조)은 결과 매핑 중복을 줄인다.

## example

```xml
<mapper namespace="com.example.post.PostMapper">
  <!-- 여러 구문이 함께 쓰는 컬럼 목록. ${alias}는 include할 때 채운다 -->
  <sql id="postColumns">
    ${alias}.id, ${alias}.title, ${alias}.created_at
  </sql>

  <select id="findById" resultType="Post">
    SELECT
      <include refid="postColumns"><property name="alias" value="p"/></include>
    FROM posts p
    WHERE p.id = #{id}
  </select>

  <select id="findByAuthor" resultType="Post">
    SELECT
      <include refid="postColumns"><property name="alias" value="p"/></include>
    FROM posts p
    JOIN users u ON u.id = p.user_id
    WHERE u.nickname = #{nickname}
    ORDER BY p.created_at DESC
  </select>
</mapper>
```

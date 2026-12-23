---
name: 동적 SQL
category: mybatis
difficulty: JUNIOR
reference: https://mybatis.org/mybatis-3/ko/dynamic-sql.html
prereq: Mapper 인터페이스와 XML 매퍼, 여러 파라미터 전달 (@Param)
---

## summary

동적 SQL은 조건에 따라 SQL 일부를 넣거나 빼는 MyBatis 기능이다. <if>, <where>, <choose>, <foreach>, <set> 태그를 쓴다.

## body

## 핵심
- `<where>`는 안쪽 조건이 하나라도 있으면 WHERE를 붙이고, 맨 앞의 AND·OR를 정리한다.
- `<foreach>`는 `IN (...)` 목록이나 여러 행 INSERT에 쓴다.
- `<set>`은 수정할 필드만 골라 UPDATE할 때 끝의 쉼표를 정리한다.

## 주의
- `<foreach>`에 빈 목록이 들어오면 `IN ()`이 되어 SQL 오류가 난다. 호출 전에 빈 목록을 처리한다.
- 조건이 모두 빠지면 전체 조회·전체 수정이 될 수 있다. 특히 UPDATE·DELETE에서 조심한다.

## summary-beginner

검색 화면에서 사용자가 채운 칸만 조건으로 쓰고 싶을 때, 상황에 맞게 SQL 문장 조각을 끼웠다 뺐다 해 주는 기능이에요. 쉼표나 AND를 손으로 맞추지 않아도 돼요.

## summary-junior

매퍼 XML에서 `<if>`·`<choose>`·`<where>`·`<set>`·`<trim>`·`<foreach>`·`<bind>`로 SQL을 조건부로 조립한다. 조건식은 OGNL 표현식으로 쓴다.

## summary-senior

문자열을 이어 붙이는 대신 태그로 SQL 구조를 표현해 공백·쉼표 실수를 줄인다. 대신 실제로 실행될 SQL이 화면에 그대로 보이지 않아 조건이 모두 빠졌을 때의 결과를 따로 따져야 한다.

## body-beginner

동적 SQL은 레고 블록 조립과 비슷해요. 기본 판(SELECT ... FROM)은 늘 깔고, 사용자가 제목을 입력했으면 "제목 블록", 작성자를 골랐으면 "작성자 블록"을 그때그때 끼워요.

## 용어
- **조건(test)**: `<if test="title != null">`처럼 "이 값이 있으면"을 적는 부분이에요.
- **`<where>`**: 조건이 하나라도 붙으면 `WHERE`를 대신 써 주고, 맨 앞에 남은 `AND`·`OR`를 지워 주는 태그예요.
- **`<foreach>`**: 목록에 든 값을 하나씩 꺼내 `IN (1, 2, 3)` 같은 모양을 만들어 줘요.

자바 코드로 SQL 문자열을 직접 붙이다 보면 공백이나 쉼표를 하나 빠뜨려서 오류가 나기 쉬워요. 검색·필터 화면이나 일부 칸만 바꾸는 수정 기능의 매퍼 XML을 열면 이 태그들을 만나게 될 거예요.

## body-junior

## 핵심
- `<if test="...">`: 조건이 참일 때만 안쪽 SQL을 넣는다. 가장 많이 쓰는 태그다.
- `<choose>`·`<when>`·`<otherwise>`: 자바의 switch처럼 여러 경우 중 하나만 고른다.
- `<where>`: 안쪽에서 내용이 나오면 `WHERE`를 붙이고, 내용이 `AND`·`OR`로 시작하면 그것을 지운다.
- `<set>`: UPDATE에서 `SET`을 붙이고 끝에 남는 쉼표를 지운다.
- `<foreach collection item index open separator close>`: List·Set·배열·Map을 돌며 반복한다. Map이면 index가 키, item이 값이 된다.

## 순서
1. 매퍼 메서드가 호출되면 파라미터 객체를 기준으로 각 태그의 `test`를 평가한다.
2. 참인 조각만 남겨 SQL 문장을 만든다.
3. `<where>`·`<set>`이 앞뒤 키워드와 구분자를 정리한 뒤 `#{}` 자리에 값을 바인딩해 실행한다.

`<where>` 없이 `WHERE` 뒤에 `<if>`만 두면, 조건이 모두 빠질 때 `SELECT * FROM BLOG WHERE`가, 첫 조건만 빠질 때 `WHERE AND ...`가 만들어져 실패한다. 그래서 정리 태그가 조건 조립 뒤에 동작해야 한다.

## 주의
- 어노테이션 매퍼에서 동적 태그를 쓰려면 SQL 전체를 `<script>`로 감싸야 한다.
- LIKE 패턴처럼 값을 가공할 때는 `<bind>`로 변수를 만들어 `#{pattern}`으로 쓰면 된다.

## body-senior

## 설계 의도
MyBatis 3는 이전 버전보다 익혀야 할 엘리먼트를 절반 이하로 줄이고, 나머지 분기는 OGNL 표현식에 맡겼다. 태그 수를 줄인 대신 조건 로직이 `test` 문자열 안으로 들어가므로, 컴파일 시점 검사는 받지 못한다.

`<where>`와 `<set>`은 사실 `<trim>`의 특수한 형태다. `<trim prefix="WHERE" prefixOverrides="AND |OR ">`가 `<where>`와 같고, `<trim prefix="SET" suffixOverrides=",">`가 `<set>`과 같다. 기본 태그가 기대와 다르게 동작하면 `<trim>`으로 직접 규칙을 정하면 된다.

## 다른 선택지
- MyBatis 3.2부터 스크립트 언어를 플러그인으로 바꿀 수 있다. 기본 `xml` 언어는 동적 태그를 모두 쓸 수 있고, `raw` 언어는 동적 태그 없이 파라미터만 치환해 조금 더 빠르다. 구문에 `lang="raw"`나 `@Lang(RawLanguageDriver.class)`로 지정한다.
- `_databaseId` 변수로 데이터베이스 제품별 SQL을 한 구문 안에서 나눌 수 있다.

## 위험
조건이 모두 거짓이면 `<where>`는 WHERE 자체를 만들지 않으므로 전체 행이 대상이 된다. 조회에서는 성능 문제, UPDATE·DELETE에서는 데이터 사고로 이어지므로 필수 조건은 태그 밖에 고정해 둔다.

## diagram
flowchart TD
P[파라미터 객체] --> T{if 태그의 test 조건}
T -->|참| K[SQL 조각 넣기]
T -->|거짓| D[SQL 조각 빼기]
K --> W[where·set 태그가 앞 AND·끝 쉼표 정리]
D --> W
W --> B["#{} 자리에 값 바인딩 후 실행"]

## practice
- 검색·필터 화면에서 입력된 조건만 WHERE에 넣을 때 `<where>`와 `<if>`를 쓴다.
- 일부 필드만 바꾸는 UPDATE는 `<set>`과 `<if>`로 끝에 남는 쉼표를 정리한다.
- 조건이 모두 빠지면 전체 행이 대상이 되므로, UPDATE·DELETE의 필수 조건은 태그 밖에 고정한다.
- 어노테이션 매퍼에서 동적 태그를 쓰려면 SQL 전체를 `<script>`로 감싼다.
- LIKE 패턴처럼 값을 가공할 때는 `<bind>`로 변수를 만들어 `#{}`로 넘긴다.

## interview
- **Q. `<where>` 태그는 무슨 일을 하나요?**
  - 안쪽 내용이 있을 때만 WHERE를 붙이고 맨 앞의 AND·OR를 지워, 조건 조합마다 생기는 문법 오류를 막는다.
- **Q. `<where>`·`<set>`과 `<trim>`은 어떤 관계인가요?**
  - 둘 다 trim의 특수한 형태다. 기본 동작이 맞지 않으면 trim의 prefix·prefixOverrides·suffixOverrides로 규칙을 직접 정한다.
- **Q. 동적 SQL에서 가장 조심할 점은?**
  - 조건이 모두 거짓이면 WHERE가 만들어지지 않아 전체 행이 대상이 된다. 필수 조건은 태그 밖에 둔다.

## example

```xml
<select id="search" resultType="Concept">
  SELECT id, name, category, difficulty FROM concepts
  <where>
    status = 'PUBLISHED'
    <if test="keyword != null and keyword != ''">
      AND name LIKE CONCAT('%', #{keyword}, '%')
    </if>
    <if test="category != null">AND category = #{category}</if>
    <if test="ids != null and ids.size() > 0">
      AND id IN
      <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
    </if>
  </where>
</select>
```

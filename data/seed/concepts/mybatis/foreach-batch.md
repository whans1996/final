---
name: <foreach>로 IN 목록·여러 행 넣기
category: mybatis
difficulty: JUNIOR
reference: https://mybatis.org/mybatis-3/ko/dynamic-sql.html
prereq: 동적 SQL
---

## summary

`<foreach>`는 List·배열·Map 같은 컬렉션을 돌며 SQL 조각을 반복해 만드는 동적 SQL 태그다. `open`·`separator`·`close`로 `IN (1, 2, 3)` 같은 목록이나 여러 행 INSERT의 값 목록을 만든다.

## body

## 핵심
- `collection`에 반복할 컬렉션을, `item`에 요소를 받을 변수 이름을, `index`에 순번(Map이면 키) 변수 이름을 적는다.
- `open`·`close`는 반복 전체의 앞뒤 문자열, `separator`는 반복 사이에 넣을 구분자다.
- 안쪽에서는 `#{item}`처럼 `#{}`로 값을 바인딩한다.
- IN 조건이 대표적인 쓰임이고, `separator=","`로 `(…), (…)`를 이어 여러 행 INSERT의 VALUES 목록도 만든다.

## 주의
- 빈 목록이 들어올 수 있다면 매퍼를 부르기 전에 서비스에서 걸러 두기를 권한다 (비었으면 빈 결과를 바로 돌려준다). `<if>`로 IN 조건을 감싸기만 하면 목록이 비었을 때 조건이 통째로 빠져 전체 행이 대상이 된다.
- 목록 값을 `${}`로 이어 붙이는 대신 `#{item}`으로 바인딩한다.

## summary-beginner

장바구니에 담긴 물건 번호를 하나씩 꺼내 쉼표로 이어 `(1, 2, 3)` 같은 목록을 만들어 주는 태그예요. 목록이 길어져도 SQL을 손으로 늘려 쓰지 않아도 돼요.

## summary-junior

`<foreach collection item index open separator close>`가 컬렉션 요소마다 안쪽 SQL을 반복하고, 사이에 구분자를, 앞뒤에 여는·닫는 문자열을 붙인다. List·Set·배열은 index가 순번, Map은 index가 키, item이 값이다.

## summary-senior

반복 조립을 태그 속성으로 선언해 쉼표·괄호 실수를 없앤다. 대신 목록 크기에 따라 SQL 길이가 달라지므로, 빈 목록과 아주 긴 목록에서 어떤 SQL이 나가는지는 호출하는 쪽이 따로 챙겨야 한다.

## body-beginner

구슬 목걸이를 꿰는 장면을 떠올려 보세요. 구슬(목록의 값)을 하나씩 꺼내 꿰고, 구슬 사이에는 매듭(쉼표)을 짓고, 양 끝에는 고리(괄호)를 달아요. `<foreach>`가 이 일을 해요. `[3, 5, 8]`이라는 목록을 받으면 `(3, 5, 8)` 모양을 만들어 `WHERE id IN` 뒤에 붙여 줘요. 여러 사람을 한 번에 회원 가입시킬 때처럼, 여러 줄을 한 번에 INSERT하는 SQL을 만들 때도 같은 방식으로 써요.

## 용어
- **컬렉션**: List, Set, 배열, Map처럼 값을 여러 개 담은 묶음이에요.
- **item**: 반복할 때마다 꺼낸 값 하나를 부르는 이름이에요.
- **separator**: 값과 값 사이에 넣을 글자예요. 보통 쉼표예요.
- **open / close**: 맨 앞과 맨 뒤에 붙일 글자예요. 예: `(`와 `)`.
- **IN 조건**: "이 목록 안에 있는 것만"을 뜻하는 SQL 조건이에요.

## 언제 보게 되나
선택한 여러 항목을 한 번에 조회·삭제하거나, 여러 줄을 한 번에 저장하는 기능에서 AI가 쓴 매퍼 XML의 `<foreach>`를 보게 돼요.

## body-junior

## 핵심
- 컬렉션 파라미터로 List·Set 같은 반복 가능한 객체, 배열, Map을 넘길 수 있다. 반복 가능한 객체·배열에서 `index`는 현재 몇 번째 반복인지, `item`은 꺼낸 요소다. Map에서는 `index`가 키, `item`이 값이다.
- `collection` 속성에는 보통 매퍼 메서드 파라미터 이름을 적는다. 예제처럼 `@Param("ids")`를 붙였다면 `collection="ids"`다.
- 요소가 객체면 `#{item.username}`처럼 프로퍼티를 꺼내 쓴다.

## 순서
1. `collection`에서 컬렉션을 꺼낸다.
2. `open` 문자열을 붙인다.
3. 요소마다 `item`(과 `index`)에 값을 담고 안쪽 SQL을 만든다. 두 번째 요소부터는 앞에 `separator`를 넣는다.
4. `close` 문자열을 붙인다.

구분자를 반복 "사이"에만 넣기 때문에 마지막에 남는 쉼표를 손으로 지울 필요가 없다.

## 주의
- 문서 예제처럼 `open="ID in ("`까지 `<foreach>`에 넣고 `<where>`로 감싸면, 조건 키워드도 반복 결과에 따라 붙는다. 목록이 비었을 때 의도와 다른 SQL이 될 수 있으니 빈 목록 처리를 먼저 정한다.
- 목록이 아주 길면 SQL 한 문장도 그만큼 길어진다. 한 번에 넘길 개수를 나눠 호출하기를 권한다.

## body-senior

## 설계 의도
MyBatis 3는 동적 SQL 엘리먼트를 `if`·`choose`·`trim`·`foreach` 정도로 줄이고 조건은 OGNL 표현식에 맡겼다. `<foreach>`는 그중 반복을 맡아, 공백이나 쉼표를 빠뜨리기 쉬운 문자열 조립을 `open`·`separator`·`close` 선언으로 바꾼다. 문서가 말하듯 JDBC로 동적 SQL을 만들 때의 어려움을 덜어 주는 쪽을 택했다.

## 다른 선택지와 기준
- 어노테이션 매퍼에서도 SQL을 `<script>`로 감싸면 `<foreach>`를 쓸 수 있다. 짧은 IN 조회는 어노테이션, 여러 행 INSERT처럼 긴 구문은 XML이 읽기 쉽다.
- 값을 가공해 써야 하면 `<bind>`로 OGNL 변수를 만들어 `#{}`로 넘긴다.

## 위험
- 목록 크기가 SQL 모양을 바꾸므로, 빈 목록·한 개·여러 개 경우를 각각 테스트해 두는 편이 좋다. 특히 DELETE·UPDATE의 IN 조건이 빠지면 대상이 넓어질 수 있으니 필수 조건은 태그 밖에 고정해 둔다.
- 여러 행 INSERT를 한 문장으로 보내는 방식은 데이터베이스가 다중 레코드 입력을 지원해야 쓸 수 있다.

## diagram
flowchart LR
L["목록 3, 5, 8"] --> O["open 문자열 ("]
O --> I1[3]
I1 -->|separator| I2[5]
I2 -->|separator| I3[8]
I3 --> C["close 문자열 )"]
C --> R["IN (3, 5, 8)"]

## practice
- 선택한 여러 항목을 한 번에 조회·삭제하는 IN 조건과, 여러 행을 한 번에 넣는 INSERT의 VALUES 목록에 쓴다.
- 빈 목록은 매퍼를 부르기 전에 서비스에서 걸러 빈 결과를 바로 돌려준다. `<if>`로 감싸기만 하면 조건이 통째로 빠져 전체 행이 대상이 된다.
- 목록 값은 `${}`로 이어 붙이지 않고 `#{item}`으로 바인딩한다.
- 목록이 아주 길면 SQL 한 문장도 그만큼 길어지므로, 한 번에 넘길 개수를 나눠 호출한다.
- 여러 행을 한 문장으로 넣는 방식은 데이터베이스가 다중 레코드 입력을 지원해야 쓸 수 있다.

## interview
- **Q. foreach의 open·separator·close는 각각 무엇인가요?**
  - open·close는 반복 전체의 앞뒤 문자열, separator는 반복 사이에 넣는 구분자다. 구분자가 사이에만 들어가 마지막 쉼표를 지울 필요가 없다.
- **Q. 빈 목록이 들어오면 어떤 문제가 생기나요?**
  - `<where>` 안의 내용이 비면 WHERE가 붙지 않으므로, 목록 조건이 통째로 빠져 전체 행이 대상이 될 수 있다. 호출 전에 빈 목록을 처리한다.
- **Q. Map을 foreach로 돌리면 index와 item은 무엇인가요?**
  - index가 키, item이 값이다. List·배열에서는 index가 몇 번째 반복인지를 뜻한다.

## example

```xml
<mapper namespace="com.example.user.UserMapper">
  <!-- List<User> findByIds(@Param("ids") List<Long> ids)
       ids가 비었으면 서비스에서 매퍼를 부르지 않고 빈 목록을 돌려준다 -->
  <select id="findByIds" resultType="User">
    SELECT id, username, email FROM users
    WHERE deleted = 0
      AND id IN
      <foreach collection="ids" item="id" open="(" separator="," close=")">
        #{id}
      </foreach>
  </select>

  <!-- int insertAll(@Param("users") List<User> users): 여러 행을 한 문장으로 -->
  <insert id="insertAll">
    INSERT INTO users (username, email) VALUES
    <foreach collection="users" item="u" separator=",">
      (#{u.username}, #{u.email})
    </foreach>
  </insert>
</mapper>
```

---
name: 생성 키 받기 (useGeneratedKeys)
category: mybatis
difficulty: BEGINNER
reference: https://mybatis.org/mybatis-3/ko/sqlmap-xml.html
---

## summary

AUTO_INCREMENT로 만든 새 행의 id는 INSERT 후에야 정해진다. MyBatis의 useGeneratedKeys와 keyProperty를 쓰면 INSERT 직후 파라미터 객체에 그 id가 채워진다.

## body

## 핵심
- `<insert useGeneratedKeys="true" keyProperty="id">`: DB가 만든 키를 파라미터 객체의 `id` 필드에 넣는다.
- Mapper 메서드의 반환값(int)은 **영향받은 행 수**이지 id가 아니다. id는 파라미터 객체에서 꺼낸다.
- 키를 받을 객체에는 값을 넣을 수 있는 필드(setter나 가변 필드)가 필요하다.

## 주의
- record는 불변이라 keyProperty로 값을 채울 수 없다. INSERT용 파라미터는 가변 클래스로 두거나 `SELECT LAST_INSERT_ID()`를 따로 조회한다.
- 반환값을 id로 착각해 쓰는 실수가 AI 코드에서 흔하다(항상 1이 나온다).
- 여러 행 INSERT에서도 키를 받을 수 있지만 DB·드라이버에 따라 동작이 다르므로 확인한다.

## summary-beginner

번호표 기계에서 번호를 뽑아야 내 번호를 알 수 있듯, 새 글의 번호(id)는 DB에 저장한 뒤에야 정해져요. 그 번호를 저장 직후 내 객체에 바로 받아 오는 설정이에요.

## summary-junior

`<insert useGeneratedKeys="true" keyProperty="id">`는 JDBC `getGeneratedKeys`로 DB가 만든 키를 읽어 파라미터 객체의 `id` 프로퍼티에 넣는다. 자동 생성 키가 없는 DB는 `<selectKey>`를 쓴다.

## summary-senior

키 생성을 DB에 맡기고 드라이버의 `getGeneratedKeys`로 돌려받는 방식은 단순하지만, 결과가 반환값이 아니라 파라미터 객체 변경으로 전달되고 DB마다 지원 방식이 다르다는 대가가 있다.

## body-beginner

은행 번호표를 떠올려 보세요. 기계 버튼을 누르기 전에는 내가 몇 번인지 몰라요. 버튼을 누르는 순간(INSERT) 번호가 정해지고, 그 종이를 손에 쥐어야(객체에 채워져야) 다음 일을 할 수 있죠.

## 용어
- **자동 생성 키**: MySQL의 AUTO_INCREMENT처럼 DB가 새 행마다 알아서 매기는 번호예요.
- **useGeneratedKeys**: "DB가 만든 번호를 받아 와 줘"라는 스위치예요. 켜지 않으면 받아 오지 않아요.
- **keyProperty**: 받아 온 번호를 객체의 어느 칸(필드)에 넣을지 정하는 이름이에요.

글을 저장하고 곧바로 "방금 만든 글 상세 페이지로 이동"하거나, 저장한 글에 태그를 이어서 붙이는 코드를 짤 때 이 설정이 필요해요. AI가 만든 매퍼 XML의 `<insert>` 태그에 이 두 속성이 붙어 있는지 확인해 보세요.

## body-junior

## 핵심
- `useGeneratedKeys`는 insert·update에만 적용되며 기본값은 false다. 켜면 MyBatis가 JDBC `getGeneratedKeys` 메서드를 사용한다.
- `keyProperty`는 돌려받은 키를 넣을 프로퍼티 이름이다. 기본값은 설정하지 않음이고, 키 칼럼이 여러 개면 쉼표로 나열한다.
- `keyColumn`은 키 칼럼이 테이블의 첫 번째 칼럼이 아닌 DB(PostgreSQL 등)에서만 필요하다.
- `<foreach>`로 여러 행을 한 번에 넣는 INSERT에도 같은 속성을 붙이는 예가 문서에 있다.

## 순서
1. 파라미터 객체의 프로퍼티 값이 `#{}` 자리에 바인딩되어 INSERT가 실행된다.
2. DB가 AUTO_INCREMENT 등으로 키를 만든다.
3. MyBatis가 `getGeneratedKeys`로 키를 읽어 `keyProperty`에 지정한 프로퍼티에 넣는다.
4. 호출한 쪽은 파라미터 객체에서 키를 꺼낸다.

키는 INSERT가 끝나야 존재하므로 3단계는 반드시 실행 뒤에 온다. 그래서 키를 받을 곳은 메서드 반환값이 아니라 이미 넘긴 파라미터 객체다.

## 주의
- 자동 생성 키를 지원하지 않는 DB에서는 이 설정 대신 `<selectKey>`로 키를 만든다.
- 키를 받을 프로퍼티 이름이 틀리면 값이 채워지지 않으니 테스트로 확인한다.

## body-senior

## 설계 의도
MyBatis는 키 생성을 직접 하지 않고 JDBC 드라이버의 `getGeneratedKeys`에 위임한다. 덕분에 MySQL·SQL Server처럼 자동 생성 키를 지원하는 DB에서는 속성 두 개로 끝나지만, 결과를 파라미터 객체에 써 넣는 부수 효과로 전달한다는 점을 받아들여야 한다.

## 다른 선택지
- `<selectKey keyProperty order>`: 키를 구하는 별도 SQL을 둔다. `order="BEFORE"`면 키를 먼저 조회해 프로퍼티에 넣은 뒤 INSERT를 실행하고, `AFTER`면 INSERT 뒤에 selectKey를 실행한다. 자동 생성 키가 없는 DB에서 비슷한 효과를 낸다.
- 문서에는 `<select affectData="true" flushCache="true">` 안에 `insert ... returning`을 써서 삽입한 행을 결과로 바로 받는 예도 있다. RETURNING을 지원하는 DB에서 키 외의 칼럼까지 한 번에 받을 때 고를 수 있다.

## 위험
- `keyColumn`은 PostgreSQL처럼 키 칼럼이 첫 칼럼이 아닌 DB에서 필요하다. DB를 바꾸면 같은 매퍼가 엉뚱한 칼럼을 키로 받을 수 있다.
- 키 결과가 파라미터 객체에 쓰이므로, 키를 담을 수 없는 객체를 넘기면 키를 잃는다. 키를 받는 객체 설계를 매퍼와 함께 정해야 한다.

## example

```java
public class PostInsert {            // 키를 받으려면 가변 객체
    private Long id;
    private final long userId;
    private final String title;
    // 생성자, getter, setId 생략
}
```

```xml
<insert id="insert" useGeneratedKeys="true" keyProperty="id">
  INSERT INTO posts (user_id, title) VALUES (#{userId}, #{title})
</insert>
```

```java
PostInsert param = new PostInsert(userId, req.title());
int rows = postMapper.insert(param);   // rows = 1 (행 수)
long newId = param.getId();            // 생성된 id
```

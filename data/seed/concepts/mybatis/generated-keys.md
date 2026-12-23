---
name: 생성 키 받기 (useGeneratedKeys)
category: mybatis
difficulty: BEGINNER
reference: https://mybatis.org/mybatis-3/ko/sqlmap-xml.html
prereq: Mapper 인터페이스와 XML 매퍼, 기본 키와 외래 키
---

## summary

MySQL·SQL Server처럼 자동 생성 키를 지원하는 DB에서는 useGeneratedKeys와 keyProperty로, DB가 만든 키를 INSERT에 넘긴 파라미터 객체의 프로퍼티에 받을 수 있다. 내부적으로는 JDBC getGeneratedKeys 메서드를 쓴다.

## body

## 핵심
- `<insert useGeneratedKeys="true" keyProperty="id">`: DB가 만든 키를 파라미터 객체의 `id` 필드에 넣는다.
- `keyProperty`는 `getGeneratedKeys`나 `<selectKey>`가 돌려준 키를 넣을 프로퍼티이고, 키 칼럼이 여러 개면 쉼표로 나열한다. id는 파라미터 객체에서 꺼낸다.
- 두 속성은 insert·update 구문에만 적용되고, `useGeneratedKeys`의 기본값은 false다.

## 주의
- 자동 생성 키를 지원하지 않는 DB에서는 `<selectKey>`로 키를 INSERT 전(BEFORE)이나 후(AFTER)에 조회해 프로퍼티에 넣는다.
- 키 칼럼이 테이블의 첫 번째 칼럼이 아닌 DB(PostgreSQL 등)에서는 `keyColumn`으로 칼럼 이름을 지정해야 한다.

## summary-beginner

새 글을 저장하면 DB가 글 번호(id)를 알아서 매겨 줘요. `useGeneratedKeys`를 켜면 DB가 만든 그 번호를, 저장할 때 넘긴 객체에 바로 받아 올 수 있어요.

## summary-junior

`<insert useGeneratedKeys="true" keyProperty="id">`는 JDBC `getGeneratedKeys`로 DB가 만든 키를 읽어 파라미터 객체의 `id` 프로퍼티에 넣는다. 자동 생성 키가 없는 DB는 `<selectKey>`를 쓴다.

## summary-senior

키 생성을 DB에 맡기고 드라이버의 `getGeneratedKeys`로 돌려받는 방식은 단순하지만, 결과가 반환값이 아니라 파라미터 객체 변경으로 전달되고 DB마다 지원 방식이 다르다는 대가가 있다.

## body-beginner

비유하자면 은행 번호표와 같아요. 번호는 내가 정하지 않고 기계(DB)가 매겨 주며, 그 종이를 손에 쥐어야(객체에 채워져야) 다음 일을 할 수 있어요.

## 용어
- **자동 생성 키**: MySQL의 AUTO_INCREMENT처럼 DB가 새 행마다 알아서 매기는 번호예요.
- **useGeneratedKeys**: "DB가 만든 번호를 받아 와 줘"라는 스위치예요. 켜지 않으면 받아 오지 않아요.
- **keyProperty**: 받아 온 번호를 객체의 어느 칸(필드)에 넣을지 정하는 이름이에요.

MySQL이나 SQL Server처럼 자동 생성 키를 지원하는 DB라면 `<insert>`에 `useGeneratedKeys`와 `keyProperty` 두 속성만 붙이면 돼요. 자동 생성 키를 지원하지 않는 DB에서는 `<selectKey>`라는 다른 방법으로 비슷한 효과를 낼 수 있어요.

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

## body-senior

## 설계 의도
MyBatis는 키 생성을 직접 하지 않고 JDBC 드라이버의 `getGeneratedKeys`에 위임한다. 덕분에 MySQL·SQL Server처럼 자동 생성 키를 지원하는 DB에서는 속성 두 개로 끝나지만, 결과를 파라미터 객체에 써 넣는 부수 효과로 전달한다는 점을 받아들여야 한다.

## 다른 선택지
- `<selectKey keyProperty order>`: 키를 구하는 별도 SQL을 둔다. `order="BEFORE"`면 키를 먼저 조회해 프로퍼티에 넣은 뒤 INSERT를 실행하고, `AFTER`면 INSERT 뒤에 selectKey를 실행한다. 자동 생성 키가 없는 DB에서 비슷한 효과를 낸다.

## 위험
- 오라클 같은 DB는 insert 구문 안에서 일관된 호출 형태로 키를 처리하므로, 키를 얻는 방식이 DB마다 다르다는 점을 매퍼를 옮길 때 다시 확인해야 한다.

## diagram
sequenceDiagram
participant S as 서비스
participant M as MyBatis 매핑 처리
participant D as DB와 JDBC 드라이버
S->>M: insert 호출 (파라미터 객체 전달)
M->>D: #{} 값을 바인딩해 INSERT 실행
D-->>M: AUTO_INCREMENT 등으로 키 생성
M->>D: getGeneratedKeys로 키 읽기
D-->>M: 새 키
M-->>S: keyProperty 프로퍼티에 키를 채운 파라미터 객체

## practice
- 글을 저장한 직후 그 id로 연관 행을 이어서 넣어야 할 때 쓴다.
- 키는 메서드 반환값이 아니라, 넘긴 파라미터 객체의 keyProperty 프로퍼티에서 꺼낸다.
- PostgreSQL처럼 키 칼럼이 테이블의 첫 번째 칼럼이 아닌 DB는 `keyColumn`을 함께 적는다.
- 자동 생성 키를 지원하지 않는 DB는 `<selectKey>`의 BEFORE·AFTER로 키를 구한다.
- 어노테이션 매퍼에서는 `@Options(useGeneratedKeys = true, keyProperty = "id")`로 같은 설정을 한다.

## interview
- **Q. useGeneratedKeys는 어떻게 동작하나요?**
  - INSERT 뒤 JDBC `getGeneratedKeys`로 DB가 만든 키를 읽어, keyProperty로 지정한 파라미터 객체 프로퍼티에 넣는다.
- **Q. 생성된 키는 어디서 꺼내나요?**
  - 메서드 반환값이 아니라 INSERT에 넘긴 파라미터 객체에서 꺼낸다. 키는 INSERT가 끝나야 생기므로 MyBatis가 그 객체에 써 넣는다.
- **Q. 자동 생성 키가 없는 DB에서는 어떻게 하나요?**
  - `<selectKey>`로 키를 구하는 SQL을 두고, order 속성으로 INSERT 전(BEFORE)이나 후(AFTER)에 실행할지 정한다.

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

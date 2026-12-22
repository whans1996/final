---
name: 어노테이션 매퍼 (@Select·@Insert)
category: mybatis
difficulty: BEGINNER
reference: https://mybatis.org/mybatis-3/ko/java-api.html
prereq: Mapper 인터페이스와 XML 매퍼
---

## summary

MyBatis는 XML 대신 Mapper 인터페이스 메서드에 @Select·@Insert·@Update·@Delete로 SQL을 직접 적을 수도 있다. 어노테이션은 XML과 같은 설정 API 위에서 동작하며, 매핑 구문을 간단하게 구현하는 방법이다.

## body

## 핵심
- `@Select("SELECT ... WHERE id = #{id}")`처럼 쓴다. 파라미터 규칙(`#{}`)은 XML과 같다.
- `@Options(useGeneratedKeys = true, keyProperty = "id")`로 생성 키를 받는다.
- SQL을 문자열 배열로 주면 MyBatis가 각 조각 사이에 공백을 넣어 하나로 합친다.
- 같은 Mapper 안에서 어노테이션 메서드와 XML 메서드를 섞어 쓸 수 있다(같은 메서드를 양쪽에 정의하면 오류).

## 언제 XML을 쓰나
- 동적 SQL(`<if>`, `<foreach>`), 긴 조인, resultMap 중첩 매핑은 XML이 낫다. 문서도 복잡하고 유연해야 하는 매핑에는 자바 어노테이션이 제한적이라고 밝힌다.
- 조인 매핑은 어노테이션 API로 지원되지 않는다.

## 주의
`@Options`를 붙이면 적지 않은 속성까지 기본값이 적용되므로, 그 기본값이 기대와 다른 결과를 만들지 않는지 확인한다.

## summary-beginner

SQL을 별도 XML 파일에 따로 두지 않고, 자바 인터페이스 메서드 위에 붙은 메모처럼 바로 적어 두는 방법이에요. `@Select`·`@Insert` 같은 어노테이션 하나가 그 메서드가 실행할 SQL을 나타내요.

## summary-junior

Mapper 인터페이스 메서드에 `@Select`·`@Insert`·`@Update`·`@Delete`로 SQL을 적고, `@Param`으로 파라미터 이름을, `@Options`로 생성 키 같은 구문 옵션을 정한다.

## summary-senior

어노테이션은 짧은 매핑 구문을 파일 이동 없이 구현하게 해 주지만, 자바 어노테이션의 제약 때문에 조인 매핑처럼 가장 강력한 매핑은 표현하지 못한다는 대가가 있다.

## body-beginner

비유하자면 어노테이션 매퍼는 책 본문 옆 여백에 짧은 메모를 적어 두는 것과 같아요. MyBatis는 원래 SQL을 XML 파일에 적는 프레임워크였고, MyBatis 3부터는 자바 어노테이션으로도 매핑 구문을 적을 수 있게 되었어요.

## 용어
- **Mapper 인터페이스**: 매핑된 SQL 구문을 실행하는 메서드를 모아 둔 자바 인터페이스예요. 다른 인터페이스를 구현하거나 클래스를 상속할 필요가 없어요.
- **어노테이션**: `@Select`·`@Insert`처럼 메서드에 붙여, 그 메서드가 실행할 SQL을 적는 표시예요.
- **`#{param1}`·`@Param`**: 파라미터가 여러 개면 `#{param1}`, `#{param2}`처럼 순서대로 이름이 붙고, `@Param("name")`을 달면 원하는 이름으로 부를 수 있어요.

Mapper 메서드의 이름이 곧 실행할 구문의 ID라서, 메서드 위에 붙은 어노테이션을 보면 어떤 SQL이 실행되는지 알 수 있어요. 조인처럼 복잡한 매핑은 어노테이션으로 표현하기 어려우니, 그런 결과 매핑은 XML `<resultMap>`에 두고 `@ResultMap`으로 가져다 쓸 수 있어요.

## body-junior

## 핵심
- `@Select`·`@Insert`·`@Update`·`@Delete`는 실행할 SQL을 문자열 하나 또는 문자열 배열로 받는다. 배열을 주면 MyBatis가 공백을 넣어 하나로 합쳐 주므로 줄을 나눌 때 생기는 공백 누락을 줄여 준다.
- 파라미터가 여러 개면 기본 이름은 `#{param1}`, `#{param2}` 순서다. `@Param("person")`을 붙이면 `#{person}`으로 부를 수 있다.
- `@Options(useGeneratedKeys = true, keyProperty = "id")`처럼 구문 옵션을 한곳에서 정한다.
- XML에 정의한 `<resultMap>`은 `@ResultMap("id")`로 재사용할 수 있다.

## 순서
1. Mapper 메서드를 호출하면 그 호출이 대응하는 SqlSession 구문 실행 메서드에 연결된다.
2. MyBatis는 메서드 이름을 매핑된 구문의 ID로 보고 그 구문을 찾는다.
3. 파라미터를 `#{}` 자리에 채워 SQL을 실행하고, 결과를 반환 타입이나 `@Results`·`@ResultMap` 규칙대로 객체로 만든다.

메서드 이름이 곧 구문 ID이기 때문에, 같은 메서드 시그니처를 두 인터페이스에 두는 것은 허용되지 않는다.

## 주의
- `@Options`를 쓰면 적지 않은 속성도 모두 기본값으로 채워진다. 자바 어노테이션은 null을 줄 수 없기 때문이다. 예를 들어 `useCache`·`flushCache` 기본값이 의도와 맞는지 확인한다.
- `@SelectKey`를 함께 쓰면 `@Options`의 keyProperty 설정은 무시된다.

## body-senior

MyBatis는 처음부터 XML 기반 프레임워크였고, MyBatis 3에서 자바 설정 API가 생기면서 어노테이션 설정이 그 위에 얹혔다. 그래서 어노테이션은 XML과 같은 기반 위의 다른 표현이지, 별도 엔진이 아니다.

## 포기한 것
- 문서가 직접 밝히듯 복잡하고 유연해야 하는 매핑에서 자바 어노테이션은 제한적이다. 특히 조인 매핑은 어노테이션 API로 지원되지 않는데, 자바 어노테이션이 순환 참조를 허용하지 않기 때문이다. `@One`·`@Many`는 별도 select를 부르는 방식이 중심이 된다.
- `@Options`는 속성을 비워 둘 수 없어서, 하나만 바꾸려 해도 나머지 기본값이 함께 적용된다. 문서도 이 기본값이 기대하지 않은 결과를 만들지 않게 주의하라고 한다.

## 다른 선택지
- `@SelectProvider` 같은 Provider 어노테이션은 SQL을 돌려주는 클래스·메서드를 지정해, 실행할 때 SQL을 만든다. 동적 SQL을 문자열 안 `<script>`보다 읽기 쉽게 만드는 대안이다.
- 결과 매핑이 복잡하면 XML `<resultMap>`을 두고 `@ResultMap`으로 참조해 섞어 쓸 수 있다.

그래서 조인 매핑이 필요한 구문은 XML `<resultMap>`에 두고, 간단한 매핑 구문만 어노테이션으로 적는 식으로 나눠 쓸 수 있다.

## diagram
flowchart LR
C[Mapper 메서드 호출] --> W{SQL을 어디에 적었나}
W -->|메서드 위 어노테이션| A["@Select 같은 어노테이션의 SQL"]
W -->|XML 매퍼| X[같은 id의 XML 구문]
A --> R[파라미터 바인딩 후 실행]
X --> R
R --> O[반환 타입이나 결과 매핑대로 객체 생성]

## practice
- 한두 줄짜리 단순 조회·입력은 메서드 위에 SQL을 적어 두면 파일을 오가지 않고 읽을 수 있다.
- 동적 조건, 긴 조인, 중첩 매핑이 필요하면 XML로 옮긴다. 결과 매핑만 XML `<resultMap>`에 두고 `@ResultMap`으로 가져다 쓸 수도 있다.
- 긴 SQL은 문자열 배열로 나눠 적으면 조각 사이 공백을 MyBatis가 넣어 준다.
- `@Options`를 붙이면 적지 않은 속성(`useCache`·`flushCache` 등)도 기본값으로 채워지니 의도와 맞는지 확인한다.

## interview
- **Q. 어노테이션 매퍼와 XML 매퍼는 어떻게 나눠 쓰나요?**
  - 짧고 단순한 구문은 어노테이션, 동적 SQL이나 조인 매핑처럼 복잡한 매핑은 XML에 둔다. 한 Mapper 안에서 섞어 쓸 수 있다.
- **Q. 어노테이션으로 조인 매핑을 표현하지 못하는 이유는?**
  - 자바 어노테이션이 순환 참조를 허용하지 않기 때문이다. 대신 `@One`·`@Many`로 별도 select를 부르거나 XML resultMap을 참조한다.
- **Q. `@Options`를 쓸 때 주의할 점은?**
  - 어노테이션 속성에는 null을 줄 수 없어 적지 않은 속성도 기본값이 적용된다. 그 기본값이 기대와 다른 결과를 만들지 않는지 확인한다.

## example

```java
@Mapper
public interface FollowMapper {

    @Select("SELECT COUNT(*) FROM follows WHERE following_id = #{userId}")
    long countFollowers(long userId);

    @Insert("INSERT INTO follows (follower_id, following_id) VALUES (#{followerId}, #{followingId})")
    int insert(@Param("followerId") long followerId, @Param("followingId") long followingId);

    @Select("""
            SELECT u.id, u.nickname
            FROM follows f JOIN users u ON u.id = f.follower_id
            WHERE f.following_id = #{userId}
            ORDER BY f.created_at DESC
            """)
    List<FollowerRow> findFollowers(long userId);
}
```

---
name: 어노테이션 매퍼 (@Select·@Insert)
category: mybatis
difficulty: BEGINNER
reference: https://mybatis.org/mybatis-3/ko/java-api.html
---

## summary

MyBatis는 XML 대신 Mapper 인터페이스 메서드에 @Select·@Insert·@Update·@Delete로 SQL을 직접 적을 수도 있다. 짧은 쿼리는 파일 이동 없이 한눈에 보인다.

## body

## 핵심
- `@Select("SELECT ... WHERE id = #{id}")`처럼 쓴다. 파라미터 규칙(`#{}`)은 XML과 같다.
- `@Options(useGeneratedKeys = true, keyProperty = "id")`로 생성 키를 받는다.
- 텍스트 블록(`"""`)을 쓰면 여러 줄 SQL도 읽기 쉽다.
- 같은 Mapper 안에서 어노테이션 메서드와 XML 메서드를 섞어 쓸 수 있다(같은 메서드를 양쪽에 정의하면 오류).

## 언제 XML을 쓰나
- 동적 SQL(`<if>`, `<foreach>`), 긴 조인, resultMap 중첩 매핑은 XML이 낫다. 어노테이션 안의 `<script>` 동적 SQL은 읽기 어렵다.
- 팀 규칙을 정해 두는 것이 중요하다. 예: "한 줄 쿼리만 어노테이션, 나머지는 XML".

## 주의
문자열 안 SQL은 IDE 검사가 약해 오타가 실행 시점에 드러난다. 매퍼 테스트로 확인한다.

## summary-beginner

SQL을 별도 XML 파일에 따로 두지 않고, 자바 인터페이스 메서드 위에 붙은 메모처럼 바로 적어 두는 방법이에요. 짧은 쿼리는 코드와 SQL을 한 화면에서 볼 수 있어요.

## summary-junior

Mapper 인터페이스 메서드에 `@Select`·`@Insert`·`@Update`·`@Delete`로 SQL을 적고, `@Param`으로 파라미터 이름을, `@Options`로 생성 키 같은 구문 옵션을 정한다.

## summary-senior

어노테이션은 짧은 매핑 구문을 파일 이동 없이 구현하게 해 주지만, 자바 어노테이션의 제약 때문에 조인 매핑처럼 가장 강력한 매핑은 표현하지 못한다는 대가가 있다.

## body-beginner

어노테이션 매퍼는 책 본문 옆 여백에 짧은 메모를 적는 것과 비슷해요. 긴 설명은 따로 노트(XML 파일)에 쓰지만, 한 줄짜리 메모는 그 자리에 바로 적는 편이 찾기 쉽죠.

## 용어
- **Mapper 인터페이스**: SQL을 부르는 자바 메서드만 모아 둔 인터페이스예요. 구현 클래스를 직접 만들 필요가 없어요.
- **어노테이션**: `@`로 시작하는 표시예요. 여기서는 "이 메서드가 실행할 SQL은 이것"이라고 알려 줘요.
- **`#{id}`**: 메서드로 넘긴 값이 들어갈 자리예요.

AI가 만든 스프링 프로젝트에서 `@Mapper`가 붙은 인터페이스 안에 `@Select("SELECT ...")`가 보이면 바로 이 방식이에요. 처음에는 "SQL이 어디 있지?" 하고 XML을 찾게 되는데, 메서드 바로 위를 보면 돼요. 쿼리가 길어지거나 조건이 많아지면 XML로 옮기는 경우가 많다는 것도 기억해 두세요.

## body-junior

## 핵심
- `@Select`·`@Insert`·`@Update`·`@Delete`는 실행할 SQL을 문자열 하나 또는 문자열 배열로 받는다. 배열을 주면 MyBatis가 공백을 넣어 하나로 합쳐 주므로 줄을 나눌 때 생기는 공백 누락을 줄여 준다.
- 파라미터가 여러 개면 기본 이름은 `#{param1}`, `#{param2}` 순서다. `@Param("person")`을 붙이면 `#{person}`으로 부를 수 있다.
- `@Options(useGeneratedKeys = true, keyProperty = "id")`처럼 구문 옵션을 한곳에서 정한다.
- XML에 정의한 `<resultMap>`은 `@ResultMap("id")`로 재사용할 수 있다.

## 순서
1. 서비스가 Mapper 메서드를 호출한다.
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
- `@Options`는 속성을 비워 둘 수 없어서, 하나만 바꾸려 해도 나머지 기본값이 함께 적용된다. 전역 설정과 다른 기본값이 끼어들 위험이 있다.

## 다른 선택지
- `@SelectProvider` 같은 Provider 어노테이션은 SQL을 돌려주는 클래스·메서드를 지정해, 실행할 때 SQL을 만든다. 동적 SQL을 문자열 안 `<script>`보다 읽기 쉽게 만드는 대안이다.
- 결과 매핑이 복잡하면 XML `<resultMap>`을 두고 `@ResultMap`으로 참조해 섞어 쓸 수 있다.

고르는 기준은 "매핑이 단순한가"다. 짧은 단건 조회·삽입은 어노테이션, 중첩 결과 매핑이나 긴 동적 조건은 XML로 두는 팀 규칙이 흔하다.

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

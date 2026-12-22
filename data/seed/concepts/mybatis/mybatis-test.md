---
name: 매퍼 슬라이스 테스트 (@MybatisTest)
category: mybatis
difficulty: JUNIOR
reference: https://mybatis.org/spring-boot-starter/mybatis-spring-boot-test-autoconfigure/
ncs: 2001020205_23v6, 2001040315_21v5, 2001020227_23v6
prereq: Mapper 인터페이스와 XML 매퍼, JUnit 테스트 기본 (@Test·@BeforeEach·단언)
---

## summary

@MybatisTest는 Mapper 인터페이스와 SqlSession을 시험하는 데 필요한 부분만 띄우는 테스트 애너테이션이다. 앱 전체를 올리지 않아 매퍼 SQL을 빠르게 실제로 실행해 볼 수 있다.

## body

## 핵심
- 기본으로 `SqlSessionFactory`·`SqlSessionTemplate`과 매퍼 인터페이스를 구성하고, 내장 메모리 DB를 준비한다.
- 각 테스트는 트랜잭션 안에서 돌고 끝나면 롤백된다. 테스트끼리 데이터가 남지 않는다.
- 일반 `@Component` 빈(서비스 등)은 올라오지 않는다. 매퍼를 쓰는 DAO를 함께 시험하려면 `@Import(CityDao.class)`처럼 직접 가져온다.
- 실제 DB(예: 테스트용 MySQL)를 그대로 쓰려면 `@AutoConfigureTestDatabase(replace = Replace.NONE)`를 붙인다.
- `@WebMvcTest`처럼 다른 `@...Test`와 함께 써야 하면 `@MybatisTest` 대신 `@AutoConfigureMybatis`를 붙인다.

## 주의
- 기본 동작은 내장 메모리 DB로 바꾸는 것이다. MySQL 전용 문법을 쓰는 매퍼라면 `Replace.NONE`으로 실제 DB를 쓰는지 확인한다.
- `@MybatisTest`는 `@SpringBootApplication` 클래스를 찾아 쓴다. 그 클래스에 붙은 설정 때문에 예상하지 못한 오류가 나거나 필요 없는 빈이 올라올 수 있다.
- 매퍼 하나만 확인하는 테스트에 `@SpringBootTest`가 붙어 있으면 앱 전체를 띄우는지 확인한다. 매퍼만 볼 때는 `@MybatisTest` 슬라이스 테스트를 쓰는 편이 가볍다.

## summary-beginner

자동차 전체를 몰아 보지 않고 엔진만 따로 떼어 시험대에 올리는 것과 같아요. @MybatisTest는 DB와 SQL 부분만 켜서 매퍼가 제대로 동작하는지 빠르게 확인해요.

## summary-junior

@MybatisTest는 SqlSessionFactory·SqlSessionTemplate·매퍼 인터페이스와 내장 DB만 구성하고, 테스트마다 트랜잭션을 롤백한다. 실제 DB는 @AutoConfigureTestDatabase(replace = NONE)로 쓴다.

## summary-senior

@MybatisTest는 일반 @Component를 빼고 MyBatis 관련 구성만 올려 속도와 격리를 얻는다. 대신 서비스와 함께 동작하는 흐름은 검증하지 못하므로 필요한 빈은 @Import로 직접 고른다.

## body-beginner

매퍼에 적은 SQL은 문자열이라서, 실제로 DB에 보내 보기 전에는 맞는지 알기 어려워요. 그렇다고 테스트할 때마다 앱 전체를 켜면 느리고 상관없는 부분까지 함께 움직여요.

자동차 엔진을 시험대에 따로 올려 놓고 돌려 보는 것을 떠올려 보세요. 바퀴나 핸들은 없어도 엔진이 제대로 도는지는 확인할 수 있어요. `@MybatisTest`도 매퍼와 DB 연결에 필요한 부분만 켜요. 서비스나 컨트롤러 같은 다른 부품은 켜지 않아요.

## 용어
- **슬라이스 테스트**: 앱의 한 층(여기서는 DB 접근 층)만 잘라서 시험하는 테스트예요.
- **내장 메모리 DB**: 테스트하는 동안만 메모리에 만들어지는 임시 데이터베이스예요.
- **롤백**: 테스트에서 넣은 데이터를 끝날 때 되돌려 없애는 일이에요.

테스트가 끝나면 넣은 데이터가 되돌려지기 때문에, 다음 테스트는 깨끗한 상태에서 시작해요. AI가 만든 프로젝트에서 `XxxMapperTest` 같은 테스트 클래스를 열면 이 애너테이션을 보게 될 거예요.

## body-junior

## 핵심
`@MybatisTest`를 테스트 클래스에 붙이면 `SqlSessionFactory`, `SqlSessionTemplate`, 매퍼 인터페이스가 구성되고 기본으로 내장 메모리 DB가 준비된다. DataSource·트랜잭션·Flyway 같은 자동 구성도 함께 들어온다. 매퍼는 `@Autowired`로 바로 주입받는다.

## 순서
1. 테스트 컨텍스트가 `@SpringBootApplication` 클래스를 찾아 기준으로 삼는다.
2. MyBatis 관련 자동 구성과 DataSource를 올린다. `@AutoConfigureTestDatabase(replace = Replace.NONE)`가 있으면 내장 DB로 바꾸지 않고 설정된 DB를 쓴다.
3. 테스트 메서드마다 트랜잭션을 열고, 끝나면 롤백한다.

롤백이 기본인 이유는 테스트끼리 데이터를 공유하지 않게 하려는 것이다. 그래서 같은 테이블에 같은 값을 넣는 테스트가 여러 개여도 서로 영향을 주지 않는다.

## 주의
- 서비스 같은 일반 `@Component`는 컨텍스트에 없다. 주입하려 하면 빈을 찾지 못한다. 꼭 필요하면 `@Import`로 가져온다.
- 다른 `@...Test` 애너테이션과 동시에 붙일 수 없다. 컨트롤러 테스트에서 매퍼까지 쓰려면 `@WebMvcTest`와 `@AutoConfigureMybatis`를 함께 쓴다.
- `@SpringBootApplication` 클래스에 붙은 설정이 테스트에 끼어들 수 있다. 문제가 되면 테스트와 같은 패키지에 테스트 전용 `@SpringBootApplication` 클래스를 둔다.

## body-senior

`@MybatisTest`의 설계는 "MyBatis 층만 진짜로 실행하고 나머지는 올리지 않는다"이다. 일반 `@Component`를 빼서 컨텍스트가 작고 빠르며, 테스트가 매퍼 SQL과 매핑에만 집중한다. 포기하는 것은 서비스 로직·트랜잭션 경계와 함께 동작하는 흐름의 검증이다.

고를 수 있는 조합은 세 가지다. 매퍼만 볼 때는 `@MybatisTest`, 매퍼를 감싼 DAO까지 볼 때는 `@MybatisTest` + `@Import`, 컨트롤러와 매퍼를 함께 볼 때는 `@WebMvcTest` + `@AutoConfigureMybatis`다. 그 이상은 전체 컨텍스트 테스트의 몫이다.

위험은 두 가지다. 첫째, 기본 내장 DB는 운영 DB와 SQL 방언이 다를 수 있어 테스트는 통과해도 운영에서 깨질 수 있다. `Replace.NONE`으로 실제와 같은 DB를 쓰는 편이 안전하다. 둘째, `@SpringBootApplication` 자동 탐지 때문에 메인 클래스의 설정이 슬라이스에 섞여 예상 밖의 오류나 불필요한 빈이 생길 수 있다. 이때는 테스트 패키지에 전용 `@SpringBootApplication`을 두어 탐지 지점을 바꾼다.

## diagram
flowchart TD
T["@MybatisTest 테스트"] --> A["@SpringBootApplication 클래스 탐지"]
A --> M[MyBatis 자동 구성과 DataSource·매퍼 준비]
M --> Q{replace NONE 지정이 있나}
Q -->|없음| E[내장 메모리 DB]
Q -->|있음| R[설정된 실제 DB]
E --> X[테스트마다 트랜잭션을 열고 끝나면 롤백]
R --> X

## practice
- 매퍼 XML의 SQL과 결과 매핑이 실제로 도는지 확인할 때 `@MybatisTest`로 매퍼 층만 띄운다.
- MySQL 전용 문법을 쓰는 매퍼는 `@AutoConfigureTestDatabase(replace = Replace.NONE)`로 운영과 같은 종류의 DB에서 돌린다.
- 매퍼를 감싼 DAO까지 보려면 `@Import`로 그 빈만 가져오고, 컨트롤러와 함께 보려면 `@WebMvcTest`와 `@AutoConfigureMybatis`를 쓴다.
- 메인 클래스의 설정이 테스트에 섞여 오류가 나면 테스트 패키지에 전용 `@SpringBootApplication` 클래스를 둔다.

## interview
- **Q. `@MybatisTest`와 `@SpringBootTest`는 어떻게 다른가요?**
  - `@MybatisTest`는 MyBatis 관련 구성과 DB만 올리고 일반 `@Component`는 빼서 가볍다. `@SpringBootTest`는 앱 전체 컨텍스트를 올린다.
- **Q. 테스트끼리 데이터가 섞이지 않는 이유는?**
  - 테스트 메서드마다 트랜잭션을 열고 끝나면 롤백하기 때문이다.
- **Q. `@MybatisTest`가 기본으로 쓰는 DB는 무엇이고, 실제 DB로 바꾸려면?**
  - 기본은 내장 메모리 DB다. 실제 DB로 돌리려면 `@AutoConfigureTestDatabase(replace = Replace.NONE)`를 붙인다.

## example

```java
import static org.assertj.core.api.Assertions.assertThat;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

class Tag {
    private Long id;
    private String name;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}

@Mapper
interface TagMapper {
    @Insert("INSERT INTO tags (name) VALUES (#{name})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Tag tag);

    @Select("SELECT COUNT(*) FROM tags WHERE name = #{name}")
    long countByName(@Param("name") String name);
}

// 매퍼·SqlSession 관련 구성만 올린다. @Service 같은 일반 @Component는 없다
@MybatisTest
// 기본은 내장 메모리 DB로 바꾼다. 설정된 실제 DB(예: 테스트용 MySQL)를 쓰려면 NONE
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TagMapperTest {

    @Autowired
    TagMapper tagMapper;

    @Test
    void 저장하면_생성_키가_채워지고_조회된다() {
        Tag tag = new Tag();
        tag.setName("spring");

        tagMapper.insert(tag);

        assertThat(tag.getId()).isNotNull();
        assertThat(tagMapper.countByName("spring")).isEqualTo(1L);
        // 테스트가 끝나면 롤백되어 다음 테스트에는 남지 않는다
    }
}
```

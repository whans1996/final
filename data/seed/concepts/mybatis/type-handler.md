---
name: TypeHandler (JSON·커스텀 타입 매핑)
category: mybatis
difficulty: SENIOR
reference: https://mybatis.org/mybatis-3/ko/configuration.html#typeHandlers
---

## summary

TypeHandler는 자바 타입과 DB 컬럼 값을 서로 어떻게 바꿀지 정하는 MyBatis 확장 지점이다. JSON 컬럼을 객체로 읽거나, 값 객체를 문자열로 저장할 때 쓴다.

## body

## 핵심
- `BaseTypeHandler<T>`를 상속해 저장(`setNonNullParameter`)과 조회(`getNullableResult` 3종)를 구현한다.
- enum, java.time, 기본 타입은 MyBatis가 이미 처리한다. 직접 만들 일은 JSON·값 객체·암호화 컬럼 정도다.
- 사용 위치: resultMap의 `<result typeHandler="...">`, 파라미터 `#{field, typeHandler=...}`, 또는 패키지 등록(`mybatis.type-handlers-package`)으로 전역 적용.

## 주의
- 전역 등록하면 같은 자바 타입을 쓰는 모든 매핑에 적용된다. 범위가 넓으면 의도하지 않은 컬럼까지 바뀐다. 필요한 매핑에만 지정하는 편이 안전하다.
- 제네릭 타입(`List<FlowStep>`)은 실행 시점에 타입 정보가 지워지므로 배열 타입(`FlowStep[]`)이나 타입 정보를 넘기는 방식으로 처리한다.
- JSON 파싱 실패 처리를 빠뜨리면 조회 전체가 실패한다.

## summary-beginner

자바의 값과 DB의 값은 생김새가 달라서 중간에서 바꿔 주는 통역사가 필요해요. TypeHandler가 그 통역사이고, 기본 통역사가 모르는 타입이면 직접 만들어 붙일 수 있어요.

## summary-junior

TypeHandler는 MyBatis가 `PreparedStatement`에 파라미터를 넣고 `ResultSet`에서 값을 꺼낼 때마다 쓰인다. `BaseTypeHandler<T>`를 상속해 `setNonNullParameter`와 `getNullableResult`를 구현하고 자바 타입에 매핑한다.

## summary-senior

MyBatis는 DB 메타데이터로 타입을 추론하지 않고 등록된 핸들러를 자바 타입·JDBC 타입 조합으로 고른다. 예측 가능한 대신, 핸들러 선택이 틀어지면 조용히 잘못된 변환이 일어날 수 있다.

## body-beginner

해외 여행에서 환전소를 떠올려 보세요. 한국 돈(자바 값)을 내면 현지 돈(DB 값)으로 바꿔 주고, 돌아올 때는 반대로 바꿔 줘요. 문자열이나 숫자, 날짜처럼 흔한 돈은 기본 환전소가 이미 다 처리해 줘요. 그런데 우리 서비스만 쓰는 특별한 객체는 기본 환전소가 몰라서, 직접 환전 규칙을 만들어야 해요.

## 용어
- **TypeHandler**: 자바 값 ↔ DB 값 변환 규칙을 담은 클래스예요.
- **JDBC 타입**: VARCHAR, NUMERIC처럼 DB 쪽에서 쓰는 값의 종류예요.
- **enum**: 정해진 값 몇 개만 가질 수 있는 자바 타입이에요. MyBatis는 기본으로 이름을 저장해요.

객체를 JSON 문자열로 한 칸에 저장하거나, enum을 숫자 코드로 저장하라는 요구가 생길 때 이 개념을 만나게 돼요. AI가 만든 코드에서 `extends BaseTypeHandler`가 보이면 "이 타입은 기본 변환으로 안 되나 보다"라고 생각하면 돼요.

## body-junior

## 핵심
- 지원하지 않거나 비표준인 타입은 TypeHandler 인터페이스를 구현해 직접 만든다. 편하게 `BaseTypeHandler<T>`를 상속하면 저장용 `setNonNullParameter` 하나와 조회용 `getNullableResult` 세 가지(칼럼 이름·칼럼 번호·CallableStatement)를 구현하면 된다.
- MyBatis는 제네릭 타입 인자를 보고 핸들러가 다루는 자바 타입을 안다. `@MappedTypes`로 자바 타입 목록을, `@MappedJdbcTypes`로 JDBC 타입 목록을 직접 지정할 수 있다.
- 3.4.5부터 JSR-310(java.time)을 기본으로 지원한다.

## 순서
1. 파라미터를 바인딩할 때 MyBatis가 값의 자바 타입(필요하면 JDBC 타입)으로 핸들러를 고른다.
2. 핸들러의 `setNonNullParameter`가 `PreparedStatement`에 값을 넣는다.
3. 결과를 읽을 때 resultMap은 `javaType=해당 타입, jdbcType=null` 조합으로 핸들러를 고른다.
4. `getNullableResult`가 `ResultSet` 값을 자바 객체로 바꾼다.

3단계에서 jdbcType이 null로 들어가기 때문에, `@MappedJdbcTypes`를 붙인 핸들러는 결과 매핑에서 선택되지 않을 수 있다. 이때는 `includeNullJdbcType=true`를 준다. 그 자바 타입의 핸들러가 하나만 등록돼 있으면 설정하지 않아도 그 핸들러를 쓴다.

## 주의
- 기존 String·VARCHAR 핸들러를 덮어쓰면 그 타입을 쓰는 모든 매핑이 영향을 받는다.

## body-senior

## 설계 의도
MyBatis는 구문이 실행될 때까지 데이터 타입을 모르고, DB 메타데이터도 보지 않는다. 그래서 타입 판단을 런타임 추론이 아니라 등록된 핸들러 매핑에 맡긴다. 결과가 예측 가능하고 빠르지만, 정확한 핸들러를 파라미터와 결과에 연결할 책임은 설정하는 쪽에 있다.

## 범위 고르기
- 전역 등록: `<typeHandlers>`에 핸들러를 두면 그 자바 타입 전체에 적용된다. 예를 들어 `EnumOrdinalTypeHandler`를 `RoundingMode`에 등록하면 이름 대신 순서 값을 저장한다.
- 구문 단위 지정: 같은 enum을 어떤 곳은 숫자, 어떤 곳은 문자열로 저장해야 하면 `<result typeHandler>`나 `#{field, typeHandler=...}`로 그 자리에만 다른 핸들러를 쓴다.
- 제네릭 핸들러: 클래스를 받는 생성자를 두면 MyBatis가 핸들러를 만들 때 실제 클래스를 넘긴다. `EnumTypeHandler`가 이렇게 Enum을 확장한 모든 클래스를 다룬다.

## 위험
- `@MappedTypes`는 javaType 속성이 함께 지정되면, `@MappedJdbcTypes`는 jdbcType 속성이 함께 지정되면 무시된다. 어노테이션만 믿고 XML 속성을 함께 쓰면 의도와 다른 핸들러가 고를 수 있다.
- JDBC 타입 자동 검색은 어노테이션을 명시한 경우에만 된다. 전역 enum 기본 핸들러는 `defaultEnumTypeHandler` 설정(3.4.5부터)으로 바꿀 수 있으므로, 기존 데이터의 저장 형식과 맞는지 먼저 확인한다.

## example

```java
public class JsonTypeHandler<T> extends BaseTypeHandler<T> {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final Class<T> type;

    public JsonTypeHandler(Class<T> type) { this.type = type; }

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, T value, JdbcType jdbcType)
            throws SQLException {
        try {
            ps.setString(i, MAPPER.writeValueAsString(value));
        } catch (JsonProcessingException e) {
            throw new SQLException("JSON 변환 실패", e);
        }
    }

    @Override
    public T getNullableResult(ResultSet rs, String column) throws SQLException {
        return parse(rs.getString(column));
    }
    // getNullableResult(ResultSet, int), getNullableResult(CallableStatement, int), parse 생략
}
```

```xml
<result property="steps" column="steps" javaType="com.example.FlowStep[]"
        typeHandler="com.example.common.mybatis.JsonTypeHandler"/>
```

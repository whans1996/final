---
name: TypeHandler (JSON·커스텀 타입 매핑)
category: mybatis
difficulty: SENIOR
reference: https://mybatis.org/mybatis-3/ko/configuration.html#typeHandlers
prereq: resultMap과 연관 매핑, JSON 직렬화 (Jackson)
---

## summary

TypeHandler는 MyBatis가 PreparedStatement에 파라미터를 넣고 ResultSet에서 값을 꺼낼 때 알맞은 자바 타입의 값을 다루게 해 준다. 지원하지 않거나 비표준인 타입은 TypeHandler를 직접 구현해 자바 타입에 매핑한다.

## body

## 핵심
- 지원하지 않는 타입은 TypeHandler 인터페이스를 구현해 직접 만든다. 문서 예제처럼 `BaseTypeHandler<T>`를 상속하면 저장용 `setNonNullParameter`와 조회용 `getNullableResult`를 구현하게 된다.
- enum, java.time, 기본 타입은 MyBatis가 이미 처리한다.
- 전역 적용은 설정 파일의 `<typeHandlers>`에 핸들러와 `javaType`을 등록하고, 특정 자리에만 쓰려면 SQL 구문에 사용할 핸들러를 명시한다.

## 주의
- 기존 타입(예: String과 VARCHAR)에 핸들러를 등록하면 이미 있는 핸들러를 덮어쓴다. 그래서 전역 등록보다 필요한 매핑에만 지정하는 편이 안전하다.
- MyBatis는 DB 메타데이터로 타입을 판단하지 않으므로, 파라미터와 결과에 맞는 핸들러가 매핑되어 있는지 직접 확인해야 한다.
- `@MappedJdbcTypes`를 붙인 핸들러는 결과 매핑에서 선택되지 않을 수 있으니, 필요하면 `includeNullJdbcType=true`를 준다.

## summary-beginner

TypeHandler는 자바 값과 DB 값 사이의 통역사 같은 거예요. MyBatis가 지원하지 않는 타입이라면 통역 규칙을 직접 만들어 그 타입에 연결할 수 있어요.

## summary-junior

TypeHandler는 MyBatis가 `PreparedStatement`에 파라미터를 넣고 `ResultSet`에서 값을 꺼낼 때마다 쓰인다. 지원하지 않는 타입은 TypeHandler 인터페이스를 구현하거나 `BaseTypeHandler<T>`를 상속해 만들고, 그 핸들러를 자바 타입에 매핑한다.

## summary-senior

MyBatis는 DB 메타데이터로 타입을 추론하지 않고 등록된 핸들러를 자바 타입·JDBC 타입 조합으로 고른다. 예측 가능한 대신, 핸들러 선택이 틀어지면 조용히 잘못된 변환이 일어날 수 있다.

## body-beginner

TypeHandler는 해외 여행의 환전소에 비유할 수 있어요. 비유하면 한국 돈(자바 값)을 내면 현지 돈(DB 값)으로 바꿔 주고, 돌아올 때는 반대로 바꿔 주는 곳이에요. 문자열이나 숫자, 날짜처럼 흔한 돈은 기본 환전소가 이미 다 처리해 줘요. MyBatis가 지원하지 않는 특별한 타입은 환전 규칙을 직접 만들어 그 타입에 연결해야 해요.

## 용어
- **TypeHandler**: MyBatis가 SQL에 파라미터를 넣고 결과에서 값을 꺼낼 때, 값을 알맞은 자바 타입으로 다뤄 주는 클래스예요.
- **JDBC 타입**: `@MappedJdbcTypes(JdbcType.VARCHAR)`처럼 핸들러에 지정하는 DB 쪽 값의 종류예요.
- **enum**: MyBatis는 기본으로 `EnumTypeHandler`를 써서 enum 값을 이름으로 바꿔 저장해요.

enum을 이름 대신 숫자 코드로 저장해야 할 때 이 개념을 만나게 돼요. 이때 설정 파일에 `EnumOrdinalTypeHandler`를 등록하면 순서 값으로 저장돼요. AI가 만든 코드에서 `extends BaseTypeHandler`가 보이면, 처음에는 그 핸들러가 어떤 자바 타입을 바꾸는지부터 찾아보세요.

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

## diagram
sequenceDiagram
participant M as MyBatis 매핑 처리
participant H as 타입 핸들러
participant J as JDBC 객체
M->>H: 파라미터 자바 타입으로 핸들러 고르기
H->>J: setNonNullParameter로 PreparedStatement에 값 넣기
J-->>M: SQL 실행 후 ResultSet
M->>H: 결과 매핑의 javaType으로 핸들러 고르기
H->>J: getNullableResult로 칼럼 값 읽기
H-->>M: 자바 객체로 바꾼 값

## practice
- MyBatis가 지원하지 않거나 비표준인 타입(예: JSON 문자열로 저장하는 객체)은 `BaseTypeHandler<T>`를 상속해 핸들러를 만든다.
- enum을 이름 대신 순서 값으로 저장해야 하면 `EnumOrdinalTypeHandler`를 등록한다.
- String·VARCHAR처럼 기존 타입에 전역 등록하면 그 타입을 쓰는 모든 매핑이 바뀌므로, 필요한 자리에만 `typeHandler` 속성으로 지정한다.
- `@MappedJdbcTypes`를 붙인 핸들러가 결과 매핑에서 선택되지 않으면 `includeNullJdbcType=true`를 준다.
- 전역 enum 기본 핸들러를 바꾸기 전에 기존 데이터의 저장 형식과 맞는지 확인한다.

## interview
- **Q. TypeHandler는 언제 쓰이나요?**
  - PreparedStatement에 파라미터를 넣고 ResultSet에서 값을 꺼낼 때마다 자바 타입 변환을 맡는다. 지원하지 않는 타입은 직접 구현해 등록한다.
- **Q. 전역 등록과 구문 단위 지정은 어떻게 고르나요?**
  - 전역 등록은 그 자바 타입 전체에 적용되어 기존 핸들러를 덮어쓸 수 있다. 일부 자리만 다르게 저장해야 하면 result나 `#{}` 안에 typeHandler를 지정한다.
- **Q. MyBatis는 DB 메타데이터를 보고 타입 핸들러를 고르나요?**
  - 아니다. 구문이 실행될 때까지 데이터 타입을 모르므로, 파라미터와 결과에 알맞은 핸들러를 설정하는 쪽이 매핑해 주어야 한다.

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

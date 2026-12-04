---
name: Optional
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html
---

## summary

Optional은 값이 있을 수도 없을 수도 있음을 타입으로 드러내는 컨테이너다. null 확인을 잊어 생기는 NullPointerException을 줄인다.

## body

## 핵심
- 반환 타입으로 쓰는 것이 원래 목적이다. "없을 수 있는 조회 결과"에 어울린다.
- `orElse`, `orElseThrow`, `map`, `ifPresent`로 값을 꺼내거나 변환한다.

## 주의
- `get()`을 바로 부르면 null 확인을 안 한 것과 같다. `orElseThrow()`를 쓴다.
- 필드나 메서드 파라미터 타입으로는 권장되지 않는다.
- `orElse(무거운호출())`은 값이 있어도 호출된다. 지연이 필요하면 `orElseGet`을 쓴다.

## summary-beginner

Optional은 "안에 물건이 있을 수도, 비어 있을 수도 있는 상자"예요. 상자를 받은 쪽이 비어 있는 경우를 꼭 생각하게 만들어서 null 때문에 프로그램이 멈추는 일을 줄여 줘요.

## summary-junior

`Optional<T>`는 null이 아닌 값을 담거나 비어 있는 컨테이너다. `ofNullable`로 만들고 `map`·`filter`·`flatMap`으로 변환한 뒤 `orElse`·`orElseGet`·`orElseThrow`로 꺼낸다.

## summary-senior

Optional은 "결과 없음"을 반환 타입에 드러내려는 도구다. null 확인을 호출자에게 강제하는 대신, 객체 하나를 더 감싸고 Optional 변수 자체가 null이 되면 안 된다는 규칙을 지켜야 한다.

## body-beginner

택배를 받았는데 상자를 열기 전에는 안에 물건이 있는지 모른다고 생각해 보세요. Optional은 이 상자예요. 메서드가 값을 못 찾았을 때 null을 돌려주면 받는 쪽이 확인을 깜빡하기 쉽지만, Optional 상자를 돌려주면 "비어 있을 수도 있다"는 사실이 타입에 드러나요. 받는 쪽은 비어 있으면 기본값을 쓰거나 오류를 내는 식으로 처리 방법을 정해야 해요.

## 용어
- 비어 있음(empty): 상자에 값이 없는 상태예요. `isPresent()`가 false, `isEmpty()`가 true예요.
- null: 아무 객체도 가리키지 않는다는 표시예요. null인 변수의 메서드를 부르면 `NullPointerException`이 나요.
- 기본값: 상자가 비어 있을 때 대신 쓸 값이에요. `orElse("손님")`처럼 정해요.

## 언제 보게 되나
- AI가 만든 저장소·서비스 코드에서 `findById(...)` 같은 조회 메서드가 `Optional<User>`를 돌려주는 모습을 볼 수 있어요.
- 스트림의 `findFirst()`도 결과를 Optional로 돌려줘요.

## body-junior

## 핵심
- 만들기: `Optional.of(v)`는 v가 null이면 `NullPointerException`을 던진다. null일 수 있으면 `Optional.ofNullable(v)`, 빈 값은 `Optional.empty()`를 쓴다.
- 변환: `map`은 값이 있으면 함수 결과를 다시 Optional로 감싸고, 함수가 null을 돌려주면 빈 Optional이 된다. 함수가 이미 Optional을 돌려주면 `flatMap`을 써서 이중으로 감싸지 않는다.
- 거르기: `filter(조건)`은 값이 조건에 맞을 때만 그 값을 남긴다.
- 꺼내기: `orElse(기본값)`, `orElseGet(Supplier)`, `orElseThrow()`, `orElseThrow(예외 Supplier)`. 값 대신 Optional을 넘기려면 `or(Supplier)`를 쓴다.

## 순서
- `uris.stream().filter(...).findFirst().map(Paths::get)`처럼 Optional을 돌려받은 뒤 변환을 이어 붙이고, 마지막에 한 번 꺼낸다.
- 이렇게 하면 중간마다 값이 있는지 확인하는 코드를 쓰지 않아도 된다. 값이 없으면 빈 Optional이 끝까지 그대로 흘러간다.

## 주의
- `get()`보다 `orElseThrow()`가 권장된다. 이름에서 값이 없으면 예외가 난다는 점이 드러난다.
- 빈 Optional인지 `== Optional.empty()`로 비교하지 않는다. 싱글턴이라는 보장이 없으니 `isEmpty()`나 `isPresent()`를 쓴다.
- Optional 타입 변수에 null을 넣지 않는다. 항상 Optional 인스턴스를 가리켜야 한다.
- `toString()` 형식은 정해져 있지 않으니 화면 출력이나 비교에 쓰지 않는다.

## body-senior

Optional은 주로 메서드 반환 타입을 위해 만들어졌다. "결과 없음"을 분명히 표현해야 하고 null을 돌려주면 오류로 이어지기 쉬운 자리가 대상이다. 호출자가 빈 경우를 무시할 수 없게 만드는 대신, Optional 변수 자체는 절대 null이면 안 된다는 새 규칙을 모두가 지켜야 한다.

반환 타입 밖으로 넓히면 이점보다 비용이 커지기 쉽다. 필드나 매개변수에 쓰면 "null인 Optional"이라는 세 번째 상태가 생길 여지가 있으므로, 그런 자리는 null 허용 여부를 문서화하거나 오버로딩으로 나누는 편이 낫다.

객체 동일성에 기대지 않는 것도 중요하다. `Optional.empty()`가 싱글턴이라는 보장이 없어 `==` 비교는 우연히 맞다가 구현이나 버전이 바뀌면 틀릴 수 있다. `toString()` 형식도 구현과 버전에 따라 달라질 수 있다.

스트림과 섞을 때는 `Optional::stream`이 대안이다. `Stream<Optional<T>>`를 `flatMap(Optional::stream)`으로 펴면 값이 있는 원소만 남는다. 빈 경우의 처리를 고를 때는 예외가 맞는 상황이면 `orElseThrow(Supplier)`, 대체 조회가 필요하면 `or(Supplier)`, 기본값이 계산 비용이 크면 `orElseGet`을 쓰는 식으로 의도에 맞춘다.

## example

```java
public Optional<User> findByEmail(String email) {
    return Optional.ofNullable(userMapper.findByEmail(email));
}
```

```java
User user = findByEmail(email)
        .orElseThrow(() -> new NotFoundException("가입되지 않은 이메일"));
```

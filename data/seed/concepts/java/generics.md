---
name: 제네릭
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-4.html
---

## summary

제네릭은 클래스나 메서드가 다룰 타입을 파라미터로 받는 문법이다(List<String>). 잘못된 타입을 컴파일 시점에 막고 형변환을 없앤다.

## body

## 핵심
- `class Box<T>`, `<T> T first(List<T> list)`처럼 타입 파라미터를 선언한다.
- `List<String>`에는 String만 들어가므로 꺼낼 때 형변환이 필요 없다.
- 와일드카드: `List<? extends Number>`는 읽기 전용(생산자), `List<? super Integer>`는 쓰기용(소비자)으로 쓴다.
- 다이아몬드 `new ArrayList<>()`로 오른쪽 타입을 생략한다.

## AI 코드에서 보이는 모습
공통 응답 래퍼 `ApiResponse<T>`, 페이지 응답 `PageResponse<T>`, `ResponseEntity<T>`, MyBatis 결과 `List<T>`에서 자주 보인다.

## 주의
- 로 타입(`List list`)을 쓰면 타입 검사가 꺼져 실행 중 `ClassCastException`이 날 수 있다.
- 제네릭 타입 정보는 실행 시점에 지워진다(타입 소거). `new T()`나 `instanceof List<String>`은 할 수 없다.

## summary-beginner

제네릭은 상자에 "이 상자에는 문자열만 넣어요" 같은 이름표를 붙이는 문법이에요. 이름표와 다른 것을 넣으려 하면 실행하기 전에 컴파일러가 알려 줘요.

## summary-junior

제네릭 클래스·인터페이스 `C`에 타입 인자를 붙인 `C<T1,...,Tn>`이 매개변수화 타입이다. `<T extends C & I>`처럼 경계를 두고, `Collection<?>` 같은 와일드카드로 여러 매개변수화를 함께 받는다.

## summary-senior

제네릭 타입 검사는 컴파일 시점에 이뤄지고 타입 변수는 소거된다. 로 타입과 함께 쓰는 레거시 코드와 호환되는 대신, unchecked 경고를 무시하면 힙 오염이 생겨 실행 중에야 드러날 수 있다.

## body-beginner

이삿짐 상자에 "책", "그릇"이라고 적어 두면 상자를 열지 않아도 무엇이 들었는지 알 수 있죠. 제네릭도 `List<String>`처럼 리스트에 무엇이 들어갈지 꺾쇠 안에 적어 두는 방법이에요. 이렇게 적어 두면 문자열 리스트에 숫자를 넣으려 할 때 컴파일러가 미리 막아 주고, 꺼낼 때도 무엇이 나올지 알 수 있어요.

## 용어
- 타입 파라미터: `class Cell<E>`의 `E`처럼 나중에 실제 타입으로 채울 자리예요.
- 타입 인자: `Cell<String>`의 `String`처럼 그 자리에 실제로 넣은 타입이에요.
- 와일드카드(`?`): "어떤 타입이든 괜찮아요"를 뜻하는 물음표예요.
- 로 타입: `Cell`처럼 꺾쇠 없이 쓴 이름이에요. 이름표를 뗀 상자라서 검사가 약해져요.

## 언제 보게 되나
- AI가 만든 코드의 `List<User>`, `Map<String, Integer>`, 공통 응답 래퍼 `ApiResponse<T>`에서 거의 매일 보게 돼요.
- 컴파일러가 "unchecked" 경고를 띄운다면 이름표를 뗀 상자를 쓰고 있다는 신호예요.

## body-junior

## 핵심
- 매개변수화 타입은 `C<T1,...,Tn>` 꼴이다. `Pair<String,Integer>`처럼 타입 인자를 여러 개 받을 수 있다.
- 와일드카드 `Collection<?>`를 매개변수로 두면 `Collection<String>` 등 어떤 매개변수화든 받을 수 있다. 원소는 `Object`로 다룬다.
- 경계 `<T extends C & I>`를 두면 `t`에서 `C`와 `I`의 멤버를 호출할 수 있다. 다만 `C`의 private 메서드는 컴파일 오류다.
- 와일드카드는 `new` 뒤 클래스 인스턴스 생성식에 쓸 수 없다. `new ArrayList<?>()`가 아니라 `new ArrayList<Number>()`처럼 구체 타입을 준다.

## 순서
1. 경계에 여러 타입을 적을 때는 클래스 타입(또는 타입 변수)을 맨 앞에 두고 인터페이스를 뒤에 붙인다. 클래스 타입은 첫 자리에만 올 수 있다.
2. 그 순서가 의미를 갖는 이유는 타입 변수의 소거가 경계의 첫 타입으로 정해지기 때문이다.

## 주의
- 로 타입 `Cell x = new Cell<String>("abc");`에서 `x.get()`은 `Object`가 되고 `x.set("def")`는 unchecked 경고를 낸다.
- `List l = new ArrayList<Number>(); List<String> ls = l;`도 unchecked 경고로만 끝난다. 경고를 무시하면 잘못된 타입이 섞일 수 있다.
- 제네릭 가변 인자 `List<String>...`를 `Object[]`로 다루며 다른 리스트를 넣으면, 넣는 줄에는 경고가 없고 꺼내는 줄에서 `ClassCastException`이 난다.

## body-senior

제네릭은 타입 안전성을 컴파일러가 책임지게 하는 설계다. 타입 변수는 소거되어 경계의 첫 타입으로 남고, `getClass()`가 `Class<? extends |T|>`처럼 소거된 타입을 돌려주는 것도 그 결과다. 그래서 컴파일 시점 검사를 우회하는 길이 열리면 실행 중에는 막아 줄 장치가 약하다.

로 타입이 남아 있는 이유는 제네릭 이전 코드와의 호환이다. 레거시 소비자가 제네릭화된 라이브러리를 로 타입으로 쓰면 컴파일러는 막지 않고 unchecked 경고만 낸다. 이 경고는 힙 오염 가능성의 신호다. 힙 오염은 `List<String>` 자리에 `List<Integer>`가 들어가는 상황으로, 원인이 된 줄이 아니라 한참 뒤 값을 꺼내는 줄에서 `ClassCastException`으로 터진다.

특히 `Object[]` 같은 공통 상위 타입과 `List<String>[]` 같은 non-reifiable 타입이 만나면 오염을 검출할 방법이 없고, 오염이 일어나는 줄에도 unchecked 경고가 붙지 않는다. 제네릭 가변 인자 메서드 안에서 배열을 다른 곳에 넘기거나 원소를 바꾸지 않는 것이 안전한 기준이다.

선택지로는 로 타입 대신 `Collection<?>` 같은 와일드카드를 쓰는 방법이 있다. 원소 타입을 몰라도 된다는 의도를 드러내면서 컴파일러 검사는 유지한다. 새 코드에서 unchecked 경고는 무시하지 말고 원인을 고치는 편이 낫다.

## example

```java
public record PageResponse<T>(List<T> items, long total, int page, int size) {

    public <R> PageResponse<R> map(Function<T, R> mapper) {
        return new PageResponse<>(items.stream().map(mapper).toList(), total, page, size);
    }
}
```

```java
PageResponse<User> users = userService.findPage(page);
PageResponse<UserResponse> body = users.map(UserResponse::from);
```

---
name: 제네릭
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-4.html
---

## summary

제네릭 클래스·인터페이스는 타입 파라미터를 가지며, `List<String>`처럼 타입 인자를 붙이면 특정 매개변수화를 나타내는 매개변수화 타입이 된다. 타입 인자는 타입 파라미터의 경계에 적힌 타입의 하위 타입이어야 한다.

## body

## 핵심
- `class Cell<E>`처럼 제네릭 클래스는 타입 파라미터를 갖고, `Cell<String>`·`Pair<String,Integer>`처럼 타입 인자를 채우면 매개변수화 타입이 된다.
- `class MiscMath<T extends Number>`처럼 경계를 두면 타입 인자는 `Number`의 하위 타입이어야 한다.
- 와일드카드: `Collection<?>` 매개변수는 `Collection<String>`도 받고, 원소는 `for (Object o : c)`처럼 `Object`로 꺼낸다.
- 다이아몬드 `new ArrayList<>()`로 오른쪽 타입을 생략한다.

## 주의
- `List l = new ArrayList<Number>();`처럼 꺾쇠 없는 로 타입을 `List<String>`에 대입해도 오류가 아니라 unchecked 경고만 난다.
- 제네릭 가변 인자 배열에 다른 타입의 리스트가 들어가면(힙 오염) 넣은 줄이 아니라 값을 꺼내는 줄에서 `ClassCastException`이 난다.

## summary-beginner

제네릭은 상자에 "이 상자에는 문자열만 넣어요" 같은 이름표를 붙이는 문법이에요. 이름표와 다른 것을 넣으려 하면 실행하기 전에 컴파일러가 알려 줘요.

## summary-junior

제네릭 클래스·인터페이스 `C`에 타입 인자를 붙인 `C<T1,...,Tn>`이 매개변수화 타입이다. `<T extends C & I>`처럼 경계를 두고, `Collection<?>` 같은 와일드카드로 여러 매개변수화를 함께 받는다.

## summary-senior

제네릭 타입 검사는 컴파일 시점에 이뤄지고 타입 변수는 소거된다. 로 타입과 함께 쓰는 레거시 코드와 호환되는 대신, unchecked 경고를 무시하면 힙 오염이 생겨 실행 중에야 드러날 수 있다.

## body-beginner

이삿짐 상자에 "책", "그릇" 같은 이름표를 붙여 두는 것을 떠올려 보세요. 제네릭도 `Cell<String>`처럼 클래스 이름 뒤 꺾쇠 안에 실제 타입을 적어, 그 칸에 무엇이 들어갈지 정해 두는 방법이에요. 이렇게 적어 두면 문자열 리스트에 숫자를 넣으려 할 때 컴파일러가 미리 막아 주고, 꺼낼 때도 무엇이 나올지 알 수 있어요.

## 용어
- 타입 파라미터: `class Cell<E>`의 `E`처럼 나중에 실제 타입으로 채울 자리예요.
- 타입 인자: `Cell<String>`의 `String`처럼 그 자리에 실제로 넣은 타입이에요.
- 와일드카드(`?`): "어떤 타입이든 괜찮아요"를 뜻하는 물음표예요.
- 로 타입: `Cell`처럼 꺾쇠 없이 쓴 이름이에요. 이름표를 뗀 상자라서 검사가 약해져요.

## 언제 보게 되나
- `new ArrayList<Number>()`처럼 컬렉션 객체를 만드는 코드에서 꺾쇠 안의 타입으로 보게 돼요.
- 꺾쇠 없이 쓴 로 타입 변수에 값을 넣으면 컴파일러가 "unchecked" 경고를 띄워요.

## body-junior

## 핵심
- 매개변수화 타입은 `C<T1,...,Tn>` 꼴이다. `Pair<String,Integer>`처럼 타입 인자 목록에 여러 타입을 줄 수 있다.
- 와일드카드 `Collection<?>`를 매개변수로 두면 `Collection<String>` 등 어떤 매개변수화든 받을 수 있다. 원소는 `for (Object o : c)`처럼 `Object`로 꺼낸다.
- 경계 `<T extends C & I>`를 두면 `t`에서 `C`와 `I`의 멤버를 호출할 수 있다.
- 제네릭 클래스 인스턴스를 만들 때는 `new ArrayList<Number>()`처럼 타입 인자를 준다.

## 순서
1. `static void m(List<String>... stringLists)`는 부르는 곳마다 unchecked 경고가 붙는다. 호출이 원소 타입이 non-reifiable인 `List<String>` 배열을 만드는 것으로 취급되기 때문이다.
2. 메서드 안에서 그 배열을 `Object[]`로 받아 `List<Integer>`를 넣는 줄에서 힙 오염이 생기지만, 이 줄에는 경고가 없다.
3. 실행 중 `ClassCastException`은 나중에 `stringLists[0].get(0)`으로 꺼내는 줄에서 난다.

## 주의
- 로 타입 `Cell x = new Cell<String>("abc");`에서 `x.get()`은 `Object`가 되고 `x.set("def")`는 unchecked 경고를 낸다.
- `List l = new ArrayList<Number>(); List<String> ls = l;`도 unchecked 경고로만 끝난다.

## body-senior

타입 변수는 소거되어 경계의 첫 타입으로 남고, `getClass()`가 `Class<? extends |T|>`처럼 소거된 타입을 돌려주는 것도 그 결과다.

로 타입을 쓰면 멤버 타입도 소거되어 `rw.iterator()`를 `Iterator<String>`에 받는 줄에 unchecked 경고가 붙는다. 반면 소거해도 자기 자신인 비제네릭 부모에게서 물려받은 `myNumbers()`는 반환 타입이 소거되지 않아 경고 없이 `Collection<Number>`에 대입된다.

힙 오염은 `List<String>`을 가리켜야 할 배열 원소가 `List<Integer>`를 가리키게 되는 상황이고, 예외는 오염이 일어난 줄이 아니라 값을 꺼내는 줄에서 `ClassCastException`으로 난다. `Object[]` 같은 공통 상위 타입과 `List<String>[]` 같은 non-reifiable 타입이 함께 있으면 이 오염을 검출할 방법이 없다. 배열을 원소가 로 타입인 `Collection[]` 변수로 받아도 경고 없이 컴파일되면서 같은 오염이 생길 수 있다.

본문이 가변 인자에 대해 타입 안전하다면 `@SafeVarargs`로 호출부 경고를 끌 수 있지만, 오염을 일으키는 본문에 붙이는 것은 전혀 적절하지 않다. 원소 타입을 가리지 않는 메서드라면 로 타입 대신 `printCollection(Collection<?> c)`처럼 와일드카드 매개변수를 둔다. 새 코드에서는 unchecked 경고를 끄기보다 원인을 찾아 고치는 습관을 들이는 편이 낫다.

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

---
name: 제네릭
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-4.html
prereq: 인터페이스와 다형성
---

## summary

제네릭은 클래스·인터페이스·메서드가 다룰 타입을 매개변수(`T`)로 비워 두고, 쓰는 쪽이 `Shelf<Concept>`처럼 실제 타입을 채우게 하는 문법이다. 잘못된 타입을 넣는 실수를 컴파일 시점에 잡고 꺼낼 때 형변환을 없앤다.

## body

## 핵심
- `class Shelf<T>`의 `T`는 타입 매개변수, `Shelf<Concept>`의 `Concept`은 타입 인자다. 타입 인자를 채운 `Shelf<Concept>`을 매개변수화 타입이라 부른다.
- `<T extends Comparable<T>>`처럼 경계를 두면 그 조건을 만족하는 타입만 받고, 메서드 안에서 `compareTo`를 부를 수 있다.
- 와일드카드 `?`는 "어떤 타입이든"을 뜻한다. 읽기만 하는 매개변수는 `List<? extends CharSequence>`, 넣기만 하는 매개변수는 `List<? super String>`으로 받으면 더 많은 타입을 받아 준다.
- `new Shelf<>()`의 빈 꺾쇠(다이아몬드)는 왼쪽 선언에서 타입 인자를 추론한다.

## 주의
- 꺾쇠 없이 `List`라고만 쓴 로 타입은 타입 검사를 끈다. 다른 타입을 넣어도 경고만 나고, 오류는 나중에 값을 꺼내는 줄에서 `ClassCastException`으로 터진다.
- `List<String>`은 `List<Object>`의 하위 타입이 아니다. 둘을 함께 받고 싶다면 와일드카드를 쓴다.

## summary-beginner

제네릭은 보관 상자에 "이 상자에는 개념 카드만"처럼 담을 종류를 적어 두는 문법이에요. 다른 종류를 넣으려고 하면 실행하기 전에 자바가 알려 주고, 꺼낼 때도 무엇이 나올지 확실해요.

## summary-junior

`class Shelf<T>`로 선언하고 `Shelf<Concept>`처럼 타입 인자를 채운다. `<T extends Comparable<T>>` 경계로 쓸 수 있는 메서드를 보장하고, 읽기 전용 매개변수는 `? extends`, 쓰기 전용은 `? super`로 받는다. 로 타입은 쓰지 않는다.

## summary-senior

제네릭은 컴파일 시점에만 타입을 검사하고 실행 코드에서는 타입 인자를 지운다(소거). 덕분에 옛 코드와 호환되지만, 실행 중에는 `List<String>`과 `List<Integer>`를 구분할 수 없어 무시한 unchecked 경고가 나중에 엉뚱한 곳의 예외로 드러난다.

## body-beginner

이사할 때 상자마다 "책", "그릇"이라고 써 두면, 책 상자에 그릇을 넣으려는 순간 "어, 여기 아니네" 하고 알아챌 수 있어요. 꺼낼 때도 열기 전부터 책이 나올 걸 알아요.

예제의 `Shelf<T>`는 이름표를 붙일 수 있는 선반이에요. `T`는 "아직 정하지 않은 종류"라는 빈칸이에요. `Shelf<Concept>`이라고 쓰면 빈칸이 `Concept`(개념 카드)으로 채워져서, 이 선반에는 개념 카드만 올릴 수 있어요. 문자열을 올리려고 하면 실행하기도 전에 컴파일 오류가 나요. 그리고 `first()`로 꺼낸 값은 이미 `Concept`이라서 따로 바꿔 줄 필요가 없어요.

같은 `Shelf` 클래스로 `Shelf<String>`도 만들 수 있어요. 선반 만드는 코드는 한 번만 쓰고, 담을 종류만 바꿔 쓰는 거예요.

## 용어
- **타입 매개변수**: `Shelf<T>`의 `T`처럼 나중에 실제 타입으로 채울 빈칸이에요.
- **타입 인자**: `Shelf<Concept>`의 `Concept`처럼 빈칸에 넣은 실제 타입이에요.
- **형변환**: 값을 다른 타입으로 바꿔 보는 것이에요. 제네릭을 쓰면 꺼낼 때 하지 않아도 돼요.
- **컴파일 오류**: 실행 전에 자바가 코드를 검사하다 찾아낸 잘못이에요.
- **로 타입**: 꺾쇠 없이 `List`처럼 쓴 이름이에요. 이름표를 뗀 상자라 검사가 꺼져요.

## 언제 보게 되나
- `List<Member>`, `Map<String, Integer>`처럼 컬렉션을 만들 때마다 꺾쇠 안의 타입으로 만나요.
- 페이지 응답이나 API 응답을 감싸는 클래스를 `ApiResponse<T>`처럼 한 번만 만들어 여러 타입에 쓰는 코드에서도 볼 수 있어요.

## body-junior

## 예제로 보는 규칙
1. `Shelf<Concept> concepts = new Shelf<>()`에서 오른쪽 타입 인자는 왼쪽에서 추론된다.
2. `concepts.first()`는 `Concept`을 돌려준다. 컴파일러가 `T` 자리를 `Concept`으로 바꿔 검사하기 때문이다.
3. `map`은 클래스의 `T`와 별개로 자기 타입 매개변수 `<R>`을 가진 제네릭 메서드다. `concepts.map(Concept::name)`을 부르면 `R`이 `String`으로 추론되어 `Shelf<String>`이 나온다.
4. `worst`의 `<T extends Comparable<T>>` 경계 덕분에 `t.compareTo(max)`를 부를 수 있다. `Concept`이 `Comparable<Concept>`을 구현하므로 받을 수 있다.
5. `totalLength(List<? extends CharSequence>)`는 `List<String>`도 받는다. 원소를 `CharSequence`로 읽을 수는 있지만, 정확한 원소 타입을 모르니 새 값을 넣을 수는 없다.
6. `addDefaults(List<? super String>)`는 `List<Object>`도 받는다. `String`을 넣는 것은 안전하지만 꺼낸 값은 `Object`로만 볼 수 있다.

## 기억법
매개변수에서 값을 꺼내 쓰기만 하면 `? extends`, 값을 넣기만 하면 `? super`, 둘 다 하면 와일드카드 없이 정확한 타입을 쓴다.

## 주의
- 타입 매개변수로는 `new T()`나 `new T[10]`을 쓸 수 없다. 실행 중에 `T`가 무엇인지 남아 있지 않기 때문이다. 필요하면 `Supplier<T>`나 `Class<T>`를 인자로 받는다.
- 기본형은 타입 인자가 될 수 없다. `Shelf<int>` 대신 `Shelf<Integer>`를 쓴다.

## body-senior

## 소거라는 타협
자바 제네릭은 타입 인자를 컴파일 단계에서만 쓰고, 바이트코드에서는 타입 변수를 경계 타입(경계가 없으면 `Object`)으로 바꾼다. 제네릭 이전에 만든 라이브러리와 클래스 파일을 그대로 쓸 수 있게 하려는 선택이었다. 대가로 실행 중에는 `Shelf<Concept>`과 `Shelf<String>`이 같은 클래스이고, `instanceof`로 타입 인자를 확인하거나 `T` 배열을 만들 수 없다. 소거 후 시그니처가 같아지는 두 오버로드(`void f(List<String>)`와 `void f(List<Integer>)`)도 함께 선언할 수 없다.

## 힙 오염
예제 끝의 `List raw = names.items(); raw.add(42);`는 경고만 내고 컴파일된다. 이제 `List<String>`이라고 믿는 리스트 안에 정수가 들어 있다. 이 상태를 힙 오염이라 하고, 예외는 넣은 줄이 아니라 나중에 `String`으로 꺼내는 줄에서 `ClassCastException`으로 난다. 원인과 증상이 멀리 떨어져 추적이 어렵다. unchecked 경고는 끄기보다 원인을 없애기를 권하고, 꼭 억제해야 한다면 범위를 지역 변수 하나로 좁히고 안전한 이유를 주석으로 남기는 편이 좋다.

제네릭 가변 인자(`List<String>...`)도 내부적으로 배열을 만들어 같은 위험이 있다. 메서드 본문이 그 배열에 다른 타입을 넣지 않는다는 확신이 있을 때만 `@SafeVarargs`로 호출부 경고를 끈다.

## API 설계 기준
공개 메서드의 매개변수에 와일드카드를 쓰면 호출하는 쪽이 받을 수 있는 타입이 넓어진다. 반대로 반환 타입에 와일드카드를 쓰면 받는 쪽이 매번 와일드카드를 다뤄야 하므로 피하는 편이 좋다. 타입 매개변수가 하나의 메서드 안에서만 쓰인다면 클래스가 아니라 메서드에 두어 범위를 좁힌다.

## example

```java
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

record Concept(String name, int wrongCount) implements Comparable<Concept> {
    public int compareTo(Concept o) { return Integer.compare(wrongCount, o.wrongCount); }
}

// 무엇을 담을지는 쓰는 쪽이 T로 정한다
class Shelf<T> {
    private final List<T> items = new ArrayList<>();

    void put(T item) { items.add(item); }
    T first() { return items.get(0); }
    List<T> items() { return items; }

    <R> Shelf<R> map(Function<? super T, ? extends R> f) {   // 제네릭 메서드
        Shelf<R> out = new Shelf<>();
        for (T item : items) out.put(f.apply(item));
        return out;
    }
}

class GenericsDemo {
    static <T extends Comparable<T>> T worst(List<T> list) { // 경계: Comparable만
        T max = list.get(0);
        for (T t : list) if (t.compareTo(max) > 0) max = t;
        return max;
    }

    static int totalLength(List<? extends CharSequence> texts) { // 읽기만
        int sum = 0;
        for (CharSequence t : texts) sum += t.length();
        return sum;
    }

    static void addDefaults(List<? super String> target) { target.add("복습"); } // 넣기만

    public static void main(String[] args) {
        Shelf<Concept> concepts = new Shelf<>();             // 다이아몬드
        concepts.put(new Concept("트랜잭션", 3));
        concepts.put(new Concept("인덱스", 5));
        Concept c = concepts.first();                         // 형변환 없이 꺼낸다
        // concepts.put("조인");                              // 컴파일 오류: Concept 자리에 String

        Shelf<String> names = concepts.map(Concept::name);
        System.out.println(names.items());                    // [트랜잭션, 인덱스]
        System.out.println(worst(concepts.items()).name());   // 인덱스
        System.out.println(totalLength(names.items()));       // 7

        List<Object> anything = new ArrayList<>();
        addDefaults(anything);                                // List<Object>도 받는다
        System.out.println(anything + " " + c.name());        // [복습] 트랜잭션

        List raw = names.items();                             // 로 타입: 검사가 꺼진다 (경고)
        raw.add(42);                                          // 힙 오염: 컴파일은 된다
        // String third = names.items().get(2);              // 여기서 ClassCastException
    }
}
```

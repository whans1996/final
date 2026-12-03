---
name: 컬렉션 프레임워크 (List·Set·Map)
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/doc-files/coll-overview.html
---

## summary

컬렉션 프레임워크는 여러 객체를 묶어 다루는 List·Set·Map 같은 인터페이스와 그 구현 클래스의 모음이다. 자료구조를 직접 만들지 않고, 구현을 바꿔도 같은 방식으로 다룰 수 있게 한다.

## body

## 핵심
- 컬렉션은 여러 객체를 하나로 묶어 표현하는 객체다. `List`·`Set`·`Queue`·`Deque`는 `Collection` 인터페이스 아래에 있다.
- `Map`은 키와 값을 짝지어 담는다. `Collection`을 상속하지 않지만 키·값 묶음을 컬렉션처럼 보는 메서드가 있다.
- 범용 구현 클래스 이름은 `ArrayList`, `HashSet`, `HashMap`처럼 "구현 방식 + 인터페이스" 꼴이다.
- 같은 인터페이스의 구현은 서로 바꿔 끼울 수 있어서, 변수는 `List<String> names = new ArrayList<>()`처럼 인터페이스 타입으로 선언하는 편이 좋다.

## 주의
- 수정 불가(unmodifiable) 컬렉션에 `add`·`remove`·`clear`를 부르면 `UnsupportedOperationException`이 난다.
- 범용 구현은 동기화되어 있지 않다. 여러 스레드가 함께 쓰면 `ConcurrentHashMap` 같은 동시성 구현을 고른다.
- 반복문으로 돌면서 컬렉션을 직접 고치면 반복자가 이를 감지해 예외로 빠르게 실패할 수 있다.

## summary-beginner

컬렉션은 여러 값을 담는 상자 세트예요. 순서대로 줄 세우는 List, 같은 것을 한 번만 담는 Set, 이름표(키)로 값을 찾는 Map이 대표적이에요.

## summary-junior

`List`·`Set`·`Map` 인터페이스로 선언하고 `ArrayList`·`HashSet`·`HashMap` 같은 구현으로 생성한다. 수정 불가 컬렉션에 쓰기 연산을 부르면 `UnsupportedOperationException`이 난다.

## summary-senior

컬렉션 프레임워크는 핵심 인터페이스 수를 적게 유지하려고 가변·불변 구분을 타입으로 나누지 않고 선택적 연산과 런타임 예외로 처리한다. 타입이 단순해진 대신 수정 가능 여부는 구현 문서로 확인해야 한다.

## body-beginner

물건을 정리하는 수납함을 떠올려 보세요. 번호표 순서대로 꽂는 서류철(List), 같은 물건은 한 번만 넣는 바구니(Set), 이름표를 붙여 두고 이름으로 꺼내는 사물함(Map)이 있어요. 자바의 컬렉션도 이렇게 쓰임새가 다른 상자들을 미리 만들어 둔 것이라, 우리가 직접 자료구조를 짤 필요가 없어요.

상자 이름은 두 부분으로 되어 있어요. `List`는 "어떤 상자인지", `ArrayList`는 "그 상자를 어떻게 만들었는지"를 말해요. 그래서 변수는 `List`로 적고 실제 물건은 `ArrayList`로 만드는 모습을 보게 돼요.

## 용어
- 인터페이스: `List`처럼 "무엇을 할 수 있는지"만 정한 약속이에요.
- 구현 클래스: `ArrayList`처럼 그 약속을 실제로 지키는 클래스예요.
- 키(key): Map에서 값을 찾을 때 쓰는 이름표예요.
- 제네릭 `<String>`: 상자에 어떤 타입의 값을 담을지 적는 표시예요.

## 언제 보게 되나
- 조회 결과 목록을 `List<UserResponse>`로 돌려주거나, 이름별 개수를 `Map<String, Integer>`에 모으는 코드에서 보게 돼요.

## body-junior

## 핵심
- `Collection`의 하위 인터페이스: `List`(순서와 인덱스), `Set`(중복 없는 원소), `Queue`·`Deque`(앞뒤에서 넣고 빼기). `Map`은 별도 계열이다.
- 범용 구현: `List` → `ArrayList`(크기가 늘어나는 배열)·`LinkedList`, `Set` → `HashSet`·`TreeSet`·`LinkedHashSet`, `Map` → `HashMap`·`TreeMap`·`LinkedHashMap`.
- 범용 구현은 선택적 연산을 모두 지원하고 담을 원소에 제한이 없다.

## 순서
1. 변수와 매개변수 타입을 인터페이스(`List`, `Map`)로 정한다.
2. 생성할 때만 구현 클래스(`new ArrayList<>()`)를 적는다.
3. 이렇게 두면 구현을 `LinkedList`로 바꿀 때 생성 한 줄만 고치면 된다. 구현끼리 서로 바꿔 끼울 수 있게 설계되었기 때문이다.

## 주의
- 수정 불가 컬렉션은 쓰기 연산에서 `UnsupportedOperationException`을 던진다. 받은 목록을 고쳐야 하면 `new ArrayList<>(받은목록)`으로 복사한 뒤 고친다.
- 일부 구현은 null 원소를 받지 않는다. 제한을 어기면 `NullPointerException` 같은 런타임 예외가 난다.
- 범용 구현의 반복자는 fail-fast다. for-each로 돌면서 같은 컬렉션에 `remove`를 부르면 예외로 멈출 수 있으니 `removeIf`나 반복자의 `remove`를 쓴다.

## body-senior

이 프레임워크의 설계 목표는 API의 "개념적 무게"를 작게 하는 것이었다. 그래서 수정 가능·불변·크기 고정 같은 미묘한 차이마다 인터페이스를 따로 두지 않고, 쓰기 메서드를 선택적 연산으로 두어 지원하지 않는 구현이 `UnsupportedOperationException`을 던지게 했다. 타입 수는 줄었지만, `List`를 받는 쪽은 컴파일러가 아니라 구현 문서를 보고 수정 가능 여부를 알아야 한다.

수정 불가(unmodifiable)와 불변(immutable)도 구분한다. 수정 불가는 쓰기 연산을 지원하지 않는다는 뜻이고, 불변은 거기에 더해 컬렉션 객체의 어떤 변화도 보이지 않는다고 보장한다. 그래서 수정 불가이지만 불변은 아닌 컬렉션이라면, 받은 쪽이 고칠 수 없어도 내용이 바뀌어 보일 수 있다고 생각하고 다루는 편이 안전하다.

동시성은 선택지가 둘이다. `Collections`의 동기화 래퍼로 범용 구현을 감싸거나, `ConcurrentHashMap`·`CopyOnWriteArrayList` 같은 동시성 전용 구현을 쓴다. 후자는 동시성 프로그래밍에서 필요한 기능까지 제공하므로, 여러 스레드가 공유하는 맵이라면 전용 구현부터 검토하기를 권한다.

## example

```java
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

class CollectionDemo {
    public static void main(String[] args) {
        // 인터페이스 타입으로 선언하고, 생성할 때만 구현 클래스를 적는다
        List<String> tags = new ArrayList<>();
        tags.add("java");
        tags.add("spring");
        tags.add("java");                    // List는 중복을 허용한다
        System.out.println(tags);            // [java, spring, java]

        Set<String> unique = new HashSet<>(tags);
        System.out.println(unique.size());   // 2

        Map<String, Integer> counts = new HashMap<>();
        for (String tag : tags) {
            counts.merge(tag, 1, Integer::sum);
        }
        System.out.println(counts.get("java")); // 2

        // 수정 불가 목록: 쓰기 연산은 UnsupportedOperationException
        List<String> fixed = List.of("a", "b");
        try {
            fixed.add("c");
        } catch (UnsupportedOperationException e) {
            System.out.println("수정 불가 목록");
        }

        // 고쳐야 하면 복사본을 만든다
        List<String> copy = new ArrayList<>(fixed);
        copy.add("c");

        // 돌면서 지울 때는 removeIf
        copy.removeIf(s -> s.equals("a"));
        System.out.println(copy);            // [b, c]
    }
}
```

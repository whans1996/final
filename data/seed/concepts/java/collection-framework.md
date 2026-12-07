---
name: 컬렉션 프레임워크 (List·Set·Map)
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/doc-files/coll-overview.html
prereq: 제네릭
---

## summary

컬렉션 프레임워크는 객체 여러 개를 담고 꺼내는 방식을 인터페이스(`List`·`Set`·`Queue`·`Map` 등)로 정하고, 그 인터페이스마다 바꿔 끼울 수 있는 구현 클래스를 함께 제공하는 JDK 라이브러리다.

## body

## 핵심
- `List`는 순서와 위치(인덱스)가 있고 중복을 허용한다. `Set`은 같은 원소를 한 번만 담는다. `Queue`·`Deque`는 앞이나 뒤에서 넣고 빼는 데 맞춰져 있다. 이 넷은 `Collection` 인터페이스 아래에 있다.
- `Map`은 키 하나에 값 하나를 짝지어 담는다. `Collection`을 상속하지 않지만 `keySet()`·`values()`·`entrySet()`으로 키와 값을 컬렉션처럼 볼 수 있다.
- 구현 클래스 이름은 대체로 "저장 방식 + 인터페이스" 꼴이다. `ArrayList`는 배열로 만든 `List`, `TreeMap`은 트리로 만든 `Map`이다.
- `Collections`·`Arrays` 클래스에는 정렬, 뒤집기, 빈 컬렉션 만들기 같은 공용 도우미 메서드가 있다.

## 주의
- 변수와 매개변수는 `List<String>`처럼 인터페이스 타입으로 선언하는 편이 좋다. 구현을 바꿀 때 생성하는 한 줄만 고치면 된다.
- 기본 구현(`ArrayList`, `HashMap` 등)은 동기화되어 있지 않다. 여러 스레드가 함께 고친다면 `java.util.concurrent`의 동시성 컬렉션을 고른다.

## summary-beginner

컬렉션은 값을 여러 개 담는 정리함 세트예요. 순서대로 줄 세우는 List, 같은 것은 한 번만 넣는 Set, 이름표로 찾는 Map, 앞뒤로 넣고 빼는 Deque가 있어요.

## summary-junior

변수는 `List`·`Set`·`Map`·`Deque` 인터페이스로 선언하고, 생성할 때만 `ArrayList`·`LinkedHashSet`·`HashMap`·`ArrayDeque` 같은 구현을 고른다. 정렬된 키가 필요하면 같은 `Map` 자리에 `TreeMap`을 넣는다. 돌면서 지울 때는 `removeIf`를 쓴다.

## summary-senior

컬렉션 프레임워크는 "무엇을 하는가"(인터페이스)와 "어떻게 저장하는가"(구현)를 나눠 알고리즘을 한 번만 쓰게 했다. 대신 성능 특성과 원소 비교 규칙은 타입이 아니라 구현 선택에 달려 있으므로, 접근 패턴을 보고 구현을 고르는 일은 사용하는 쪽의 몫이다.

## body-beginner

책상 서랍 정리함을 떠올려 보세요. 번호 순서대로 꽂는 파일철, 같은 스티커는 한 장만 넣는 스티커 통, 이름표가 붙은 칸막이 상자, 위아래로 쌓았다 꺼내는 쟁반이 있어요. 자바의 컬렉션도 이렇게 쓰임새가 다른 담는 도구를 미리 만들어 둔 것이에요. 직접 자료구조를 짜지 않고 골라 쓰면 돼요.

예제는 오늘 푼 퀴즈 기록을 여러 컬렉션에 담아 봐요.
- `solved`(List): 푼 순서대로 개념 이름을 적어요. "트랜잭션"이 두 번 나와도 둘 다 남아요.
- `distinct`(Set): 같은 이름은 한 번만 남겨요.
- `wrong`(Map): "트랜잭션 → 2"처럼 개념 이름표로 틀린 횟수를 찾아요.
- `recent`(Deque): 최근 본 개념을 앞에 넣고, 세 개가 넘으면 가장 오래된 것을 뒤에서 빼요.

## 용어
- **인터페이스**: `List`처럼 "무엇을 할 수 있는지"만 정해 둔 약속이에요.
- **구현 클래스**: `ArrayList`처럼 그 약속을 실제 코드로 지키는 클래스예요.
- **인덱스**: List에서 몇 번째 칸인지 나타내는 번호예요. 0부터 세요.
- **키와 값**: Map에서 찾을 때 쓰는 이름표가 키, 그 이름표에 붙은 내용이 값이에요.
- **제네릭 `<String>`**: 컬렉션에 어떤 타입의 값을 담을지 꺾쇠 안에 적는 표시예요.

## 언제 보게 되나
- 조회 결과 목록을 `List`로 돌려주거나, 이름별 개수를 `Map`에 모으는 코드에서 만나요.
- 중복을 없애려고 `List`를 `Set`에 옮겨 담는 코드도 볼 수 있어요.

## body-junior

## 인터페이스와 구현 고르기
- `List`: 끝에 붙이고 인덱스로 읽는 일이 많으면 `ArrayList`를 고른다.
- `Set`: 순서가 상관없으면 `HashSet`, 넣은 순서를 지키려면 `LinkedHashSet`, 정렬 순서가 필요하면 `TreeSet`을 고른다. 예제의 `distinct`가 `[트랜잭션, 인덱스]`로 나오는 것은 `LinkedHashSet`이기 때문이다.
- `Map`: 같은 기준으로 `HashMap`·`LinkedHashMap`·`TreeMap` 중에서 고른다. 예제는 `new TreeMap<>(wrong)`으로 같은 내용을 키 정렬 순서로 다시 담는다.
- `Deque`: 스택과 큐 둘 다 필요하면 `ArrayDeque`를 쓴다. `addFirst`·`removeLast`처럼 양쪽 끝을 다룬다.

## 순서
1. 변수 타입을 인터페이스로 정한다 (`Map<String, Integer> wrong`).
2. 생성할 때만 구현 클래스를 적는다 (`new HashMap<>()`).
3. 다른 구현이 필요해지면 생성 부분만 바꾼다. 나머지 코드는 인터페이스 메서드만 부르므로 그대로 동작한다.

## 주의
- for-each로 도는 중에 같은 컬렉션의 `remove`를 부르면 반복자가 변경을 알아채고 `ConcurrentModificationException`을 던질 수 있다. 예제처럼 `removeIf`를 쓰거나 반복자의 `remove()`를 쓴다.
- `List.of(...)` 같은 수정 불가 컬렉션에 `add`를 부르면 `UnsupportedOperationException`이 난다. 고쳐야 하면 `new ArrayList<>(원본)`으로 복사한다 (java/immutable-collections 카드).
- 일부 구현은 `null`을 받지 않는다. `TreeMap`은 자연 순서로 비교할 때 `null` 키를 넣으면 예외를 던진다.

## body-senior

## 인터페이스로 나눈 이유
프레임워크의 핵심 결정은 알고리즘이 구현이 아니라 인터페이스에 의존하게 만든 것이다. `Collections.sort`나 `removeIf`는 어떤 `List`든 같은 방식으로 다룬다. 그래서 새 자료구조를 만들어도 인터페이스만 지키면 기존 알고리즘을 공짜로 얻는다. 대가로 인터페이스 수를 적게 유지하려고, 쓰기 연산 일부를 "지원하지 않으면 예외를 던져도 되는" 선택적 연산으로 두었다. 받은 `List`를 고칠 수 있는지는 타입이 아니라 만든 쪽의 문서로 알아야 한다.

## 구현 선택은 접근 패턴으로
같은 `Map`이라도 `HashMap`은 평균 상수 시간 조회를, `TreeMap`은 로그 시간 조회와 범위 탐색을, `LinkedHashMap`은 순서 보존을 준다. 무엇이 자주 일어나는지(끝에 추가, 중간 삽입, 키 범위 조회, 순회)를 먼저 따지고 고르기를 권한다. 예를 들어 중간 삽입이 빠르다는 이유만으로 `LinkedList`를 고르면, 인덱스로 읽는 비용이 원소 수에 비례해 오히려 느려질 수 있다.

## 원소 비교 규칙
`HashSet`·`HashMap`은 원소의 `equals()`·`hashCode()`로, `TreeSet`·`TreeMap`은 `compareTo()`나 `Comparator`로 같은 원소인지 판단한다. 비교 결과가 0인데 `equals()`는 다르다고 하는 타입을 `TreeSet`에 넣으면 한쪽이 중복으로 사라진다. 정렬 컬렉션에 넣을 타입은 비교 규칙을 `equals()`와 맞춰 두는 편이 안전하다.

## 동시성 선택지
`Collections.synchronizedList` 같은 래퍼는 메서드 하나하나를 잠글 뿐이라, 순회처럼 여러 호출에 걸친 작업은 따로 잠가야 한다. 여러 스레드가 공유하는 자료라면 `ConcurrentHashMap`처럼 동시 접근을 전제로 설계된 구현부터 검토하기를 권한다.

## example

```java
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

class StudyLog {
    public static void main(String[] args) {
        // List: 순서대로, 중복 허용 - 오늘 푼 퀴즈의 개념 이름
        List<String> solved = new ArrayList<>();
        solved.add("트랜잭션");
        solved.add("인덱스");
        solved.add("트랜잭션");
        System.out.println(solved.get(0) + ", 총 " + solved.size()); // 트랜잭션, 총 3

        // Set: 중복 없이 - 넣은 순서를 지키는 구현
        Set<String> distinct = new LinkedHashSet<>(solved);
        System.out.println(distinct);                    // [트랜잭션, 인덱스]

        // Map: 키로 값 찾기 - 개념별 틀린 횟수
        Map<String, Integer> wrong = new HashMap<>();
        for (String name : solved) {
            wrong.put(name, wrong.getOrDefault(name, 0) + 1);
        }
        System.out.println(wrong.get("트랜잭션"));       // 2

        // 같은 Map 자리에 구현만 바꿔 끼우기: 키 정렬 순서
        Map<String, Integer> sorted = new TreeMap<>(wrong);
        System.out.println(sorted);                      // {인덱스=1, 트랜잭션=2}

        // Deque: 최근 본 개념 3개만 유지
        Deque<String> recent = new ArrayDeque<>();
        for (String name : List.of("record", "enum", "Optional", "스트림")) {
            recent.addFirst(name);
            if (recent.size() > 3) {
                recent.removeLast();
            }
        }
        System.out.println(recent);                      // [스트림, Optional, enum]

        // 돌면서 지우기: for-each 안의 remove 대신 removeIf
        solved.removeIf(name -> name.equals("인덱스"));
        System.out.println(solved);                      // [트랜잭션, 트랜잭션]
    }
}
```

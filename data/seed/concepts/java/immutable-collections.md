---
name: 컬렉션과 불변 컬렉션 (List·Set·Map)
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/en/java/javase/17/core/creating-immutable-lists-sets-and-maps.html
---

## summary

List는 순서가 있는 목록, Set은 중복 없는 집합, Map은 키-값 쌍이다. Java 9부터 List.of·Set.of·Map.of로 수정할 수 없는 컬렉션을 간단히 만든다.

## body

## 핵심
- 구현체 선택: 대부분 `ArrayList`, `HashSet`, `HashMap`. 넣은 순서가 필요하면 `LinkedHashMap`, 정렬이 필요하면 `TreeMap`.
- 변수 타입은 인터페이스(`List`, `Map`)로 선언한다.
- `List.of(...)`, `Map.of(...)`, `List.copyOf(...)`: 불변 컬렉션. 수정하면 `UnsupportedOperationException`.
- `map.getOrDefault`, `computeIfAbsent`, `merge`로 "없으면 넣기"를 짧게 쓴다.

## 주의
- `List.of`·`Map.of`는 null을 넣을 수 없다.
- `Map.of`는 순서를 보장하지 않는다. 화면 출력 순서가 중요하면 `LinkedHashMap`을 쓴다.
- 반복문으로 순회하면서 같은 컬렉션에서 삭제하면 `ConcurrentModificationException`이 난다. `removeIf`를 쓴다.

## summary-beginner

불변 컬렉션은 한 번 채우면 더하거나 빼거나 바꿀 수 없는 목록이에요. 코팅한 메뉴판처럼, 만든 뒤로는 누가 손대도 내용이 그대로예요.

## summary-junior

`List.of`·`Set.of`·`Map.of`·`Map.ofEntries`는 수정할 수 없는 컬렉션을 만들고, `List.copyOf`·`Set.copyOf`·`Map.copyOf`는 기존 컬렉션의 수정 불가 스냅숏을 만든다. 수정하려 하면 `UnsupportedOperationException`이 난다.

## summary-senior

불변 컬렉션은 원본 변경과의 격리, 적은 힙 사용을 얻는 대신 원소 하나를 바꿀 때마다 전체를 복사해야 한다. 자주 바뀌는 데이터에는 수정 가능한 컬렉션이 맞다.

## body-beginner

코팅된 식당 메뉴판을 떠올려 보세요. 한 번 인쇄해서 코팅하면 펜으로 고칠 수 없으니, 누가 보든 같은 내용이에요. 불변 컬렉션도 이렇게 만든 뒤에는 원소를 넣거나 빼거나 바꿀 수 없어요. 프로그램 여러 곳이 같은 목록을 나눠 써도 누군가 몰래 바꿀 걱정이 없어요.

## 용어
- 컬렉션: 여러 값을 모아 담는 자료 구조예요. `List`는 순서가 있고 중복을 허용하는 목록, `Set`은 중복 없는 집합, `Map`은 키와 값의 짝이에요.
- 수정 불가(unmodifiable): 원소를 추가·삭제·교체할 수 없는 상태예요.
- 스냅숏: 어느 순간의 내용을 그대로 찍어 둔 복사본이에요.

## 언제 보게 되나
- 설정 파일에서 읽어 프로그램 시작 때 한 번 채우는 목록에 잘 맞아요.
- AI가 만든 코드에서 `List.of("a", "b")`처럼 짧은 고정 목록을 만들거나, 응답 객체에 목록을 담기 전에 `List.copyOf`로 복사하는 모습을 보게 돼요.

## body-junior

## 핵심
- `List.of(e1, e2, ...)`, `Set.of(...)`, `Map.of(k1, v1, ...)`로 만든다. 고정 인자 형태는 10개(맵은 10쌍)까지이고, 더 많으면 가변 인자 형태나 `Map.ofEntries(entry(k, v), ...)`를 쓴다.
- 이 컬렉션들은 null 원소를 허용하지 않는다. 맵은 키와 값 모두 null을 쓸 수 없다.
- `Set.of`에 중복 원소, `Map.of`에 중복 키를 넣으면 `IllegalArgumentException`이 난다.
- 스트림 결과를 불변으로 보장하려면 `Collectors.toUnmodifiableSet`·`toUnmodifiableMap` 같은 `toUnmodifiable-` 컬렉터를 쓴다. `toList`·`toSet`·`toMap`은 수정 가능 여부를 보장하지 않는다.

## 순서
1. 원소를 모으는 동안은 `ArrayList` 같은 수정 가능한 컬렉션에 `addAll`로 채운다.
2. 다 모았으면 `List.copyOf(list)`로 한 번에 스냅숏을 만든다.
- 이 순서가 맞는 이유는 수정은 제자리에서 하는 편이 싸고, 불변 컬렉션에 원소 하나를 더하려면 전체를 복사해야 하기 때문이다.

## 주의
- `Set.of`·`Map.of`의 순회 순서는 일부러 무작위이고 JVM을 실행할 때마다 다를 수 있다. 순서에 기대는 코드는 디버깅하기 어려운 문제를 만든다.
- `toUnmodifiableMap(keyMapper, valueMapper)`는 키가 겹치면 `IllegalStateException`을 던진다. 중복 키가 가능하면 `mergeFunction`을 받는 오버로드를 쓴다.
- `Set.copyOf`로 중복이 있는 `List`를 복사하면 예외 없이 중복 중 임의의 하나만 남는다.

## body-senior

불변 컬렉션의 핵심 가치는 격리다. `copyOf`로 만든 사본은 원본에 원소가 더해지거나 빠져도 영향을 받지 않는다. 원본이 이미 수정 불가라면 `copyOf`는 복사하지 않고 원본 참조를 그대로 돌려주는데, 바뀔 수 없는 것을 복사할 이유가 없기 때문이다.

자주 헷갈리는 대안이 `Collections.unmodifiableList`다. 이것은 뷰일 뿐이라 뷰를 통해 직접 고칠 수는 없지만, 원본 리스트를 고치면 아무 오류 없이 뷰에도 그대로 보인다. 그러니 진짜 불변이 아니다. 외부에 넘기는 값을 보호하려면 뷰가 아니라 `List.copyOf`가 맞다.

어느 쪽이든 원소 자체가 가변이면 격리는 얕다. `List.of(list1, list1)`처럼 가변 리스트를 담은 불변 리스트는 `add`를 막아도, `list1`을 고치면 내용이 바뀐 것처럼 보인다. 깊은 불변이 필요하면 원소도 불변 타입으로 만든다.

성능 면에서는 구현 클래스가 정적 팩토리 뒤에 숨은 private 클래스이고, 크기에 따라 필드 기반이나 배열 기반의 압축된 배치를 고른다. 그래서 `HashSet`을 `unmodifiableSet`으로 감쌀 때보다 고정 오버헤드와 원소당 힙 사용이 적다. 반대로 프로그램 내내 원소가 바뀌는 데이터라면 매번 전체 복사가 필요해 감당하기 어려운 비용이 되므로 수정 가능한 컬렉션을 쓴다.

## example

```java
List<String> levels = List.of("BEGINNER", "JUNIOR", "SENIOR");   // 불변
```

```java
Map<String, List<Concept>> byCategory = new HashMap<>();
for (Concept c : concepts) {
    byCategory.computeIfAbsent(c.category(), k -> new ArrayList<>()).add(c);
}
```

```java
Map<String, Integer> wrongCount = new HashMap<>();
wrongCount.merge(conceptName, 1, Integer::sum);   // 없으면 1, 있으면 +1
```

```java
concepts.removeIf(c -> c.status() == Status.HIDDEN);
```

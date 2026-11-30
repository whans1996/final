---
name: 스트림 API
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/package-summary.html
---

## summary

스트림은 컬렉션 데이터를 filter·map·collect 같은 연산의 연결로 처리하는 방법이다. 반복문 대신 "무엇을 할지"를 선언적으로 쓴다.

## body

## 핵심
- 생성(`list.stream()`) → 중간 연산(`filter`, `map`, `sorted`) → 최종 연산(`toList`, `collect`, `count`) 순서로 쓴다.
- 중간 연산은 최종 연산이 호출될 때 실행된다(지연 실행).
- 스트림은 한 번만 소비할 수 있다.

## 최신 문법
- Java 16부터 `.toList()`로 바로 리스트를 만든다. 결과는 **수정할 수 없는 리스트**다.
- 예전 코드의 `.collect(Collectors.toList())`는 수정 가능한 `ArrayList`를 돌려준다. 결과에 `add`하는 코드가 있으면 둘을 바꿔 쓸 때 `UnsupportedOperationException`이 난다.

## 주의
- 스트림 안에서 외부 리스트에 `add`하는 식의 부수 효과는 피한다. 결과는 `toList`·`collect`로 만든다.
- 단순한 반복은 for문이 더 읽기 쉬울 때도 있다.

## summary-beginner

스트림은 데이터를 컨베이어 벨트에 올려 "거르기, 바꾸기, 모으기" 작업대를 차례로 지나가게 하는 방법이에요. 반복문을 직접 쓰지 않고 무엇을 할지만 이어 적어요.

## summary-junior

스트림 파이프라인은 소스, 0개 이상의 중간 연산(`filter`·`map`·`sorted`), 하나의 최종 연산(`forEach`·`reduce`·`collect`·`toList`)으로 이뤄진다. 중간 연산은 항상 지연되어 최종 연산이 실행될 때 소스를 순회한다.

## summary-senior

스트림은 연산을 지연시키고 한 번의 순회로 합쳐 최적화와 병렬화를 쉽게 한다. 대신 실행 중 소스를 건드리지 않아야 하고, 동작 매개변수의 부수 효과는 실행 순서나 실행 여부가 보장되지 않는다.

## body-beginner

공장의 컨베이어 벨트를 떠올려 보세요. 상자가 벨트를 타고 "빨간 상자만 남기기", "무게 재기", "합계 내기" 작업대를 차례로 지나가요. 스트림도 리스트 같은 데이터를 벨트에 올리고 `filter`(거르기), `map`(바꾸기), `sum`이나 `toList`(모으기)를 이어 붙여 결과를 만들어요. 원래 리스트는 그대로 두고 새 결과만 만들어요. 그래서 "무엇을 할지"가 코드에 순서대로 드러나 읽기 쉬워요.

## 용어
- 소스: 벨트에 올릴 데이터가 나오는 곳이에요. 컬렉션, 배열 등이 있어요.
- 중간 연산: `filter`, `map`처럼 새 스트림을 돌려주는 작업대예요.
- 최종 연산: `sum`, `toList`, `forEach`처럼 결과를 내고 벨트를 멈추는 마지막 작업대예요.
- 지연(lazy): 최종 연산을 부르기 전까지는 실제로 아무 일도 하지 않는다는 뜻이에요.

## 언제 보게 되나
- AI가 만든 코드에서 DB 조회 결과 목록을 응답 DTO 목록으로 바꿀 때 `list.stream().map(...).toList()` 모양을 거의 항상 보게 돼요.
- 그룹별 합계를 낼 때 `Collectors.groupingBy`도 자주 나와요.

## body-junior

## 핵심
- 스트림 연산은 소스를 바꾸지 않는다. 컬렉션에서 얻은 스트림을 `filter`하면 원본에서 원소를 지우는 게 아니라 걸러진 새 스트림이 생긴다.
- 중간 연산은 상태 없는 연산(`filter`, `map`)과 상태 있는 연산(`distinct`, `sorted`)으로 나뉜다. 상태 있는 연산은 결과를 내기 전에 입력 전체를 봐야 할 수 있다.
- 리덕션은 `reduce`·`collect`의 일반형과 `sum`·`max`·`count` 같은 특화형이 있다. `Collectors.toList()`, `Collectors.groupingBy(...)`처럼 미리 정의된 Collector를 `collect`에 넘긴다.

## 순서
1. `filter`를 호출하면 실제로 거르지 않고, 순회될 때 조건에 맞는 원소만 내보낼 새 스트림만 만든다.
2. 최종 연산이 실행되어야 비로소 소스 순회가 시작된다.
3. 이때 `filter`·`map`·`sum`이 한 번의 순회로 합쳐져 중간 상태를 최소로 둔다.
- 이 순서 덕분에 "1000자 넘는 첫 문자열 찾기"처럼 필요한 만큼만 보고 멈출 수 있다.

## 주의
- 파이프라인 실행 중에는 소스를 수정하지 않는다. 동시 컬렉션처럼 동시 수정을 위해 설계된 소스만 예외다.
- `forEach(s -> results.add(s))`처럼 바깥 리스트에 담는 부수 효과 대신 `.toList()`로 결과를 만든다.
- 동작 매개변수의 부수 효과는 결과에 영향이 없으면 최적화로 생략될 수 있다. `forEach`·`forEachOrdered`만 예외다.

## body-senior

스트림 API의 설계는 "지연을 추구한다"는 데서 출발한다. 중간 연산을 미루면 여러 연산을 한 번의 순회로 합치고, 필요한 원소만 보고 멈출 수 있다. 입력이 무한한 스트림에서는 이 성질이 필수다. 대가는 실행 시점이 코드 위치와 다르다는 점이다. 스트림을 만든 뒤 최종 연산 전에 소스 리스트에 원소를 추가하면, JDK 컬렉션의 스트림은 그 원소까지 포함해 처리한다.

병렬 실행도 같은 설계에서 나온다. `ArrayList`처럼 스레드 안전하지 않은 소스도 실행 중 간섭만 없으면 병렬 집계를 할 수 있다. 다만 상태 있는 연산이 섞인 파이프라인은 병렬에서 여러 번 순회하거나 많은 데이터를 버퍼링해야 할 수 있고, `limit()`처럼 만남 순서에 묶인 연산은 병렬의 이점을 깎는다. 순서가 중요하지 않다면 `unordered()`로 제약을 풀거나, 순서와 무관한 `groupingByConcurrent` 같은 동시 리덕션을 고를 수 있다. 동시 리덕션은 결과가 쌓이는 순서가 비결정적이라는 단점이 있다.

가장 흔한 위험은 부수 효과다. 병렬 스트림에서 매퍼가 어느 순서로, 어느 스레드에서 실행될지는 보장되지 않는다. 결과가 소스의 순서를 지키더라도 마찬가지다. 공유 `Set`에 기록하며 판단하는 람다처럼 상태를 가진 동작 매개변수는 실행마다 결과가 달라질 수 있으니 피한다. 결과는 부수 효과가 아니라 `collect`나 `toList` 같은 리덕션으로 만든다.

## example

```java
List<String> names = concepts.stream()
        .filter(c -> c.status() == Status.PUBLISHED)
        .map(Concept::name)
        .toList();                                   // Java 16+, 불변 리스트
```

```java
Map<String, Long> countByCategory = concepts.stream()
        .collect(Collectors.groupingBy(Concept::category, Collectors.counting()));
```

---
name: 컬렉션과 불변 컬렉션 (List·Set·Map)
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/en/java/javase/17/core/creating-immutable-lists-sets-and-maps.html
prereq: 컬렉션 프레임워크 (List·Set·Map)
---

## summary

`List.of`·`Set.of`·`Map.of`(Java 9+)와 `copyOf`(Java 10+)는 만든 뒤 원소를 더하거나 빼거나 바꿀 수 없는 수정 불가 컬렉션을 돌려준다. 여러 곳에 넘겨도 누군가 몰래 내용을 바꿀 걱정이 없다.

## body

## 핵심
- 짧은 고정 목록은 `List.of("BEGINNER", "JUNIOR")`, 키·값 묶음은 `Map.of("JUNIOR", 70, ...)`처럼 한 줄로 만든다.
- 이미 있는 컬렉션의 그 순간 내용을 굳히려면 `List.copyOf(원본)`을 쓴다. 나중에 원본이 바뀌어도 사본은 그대로다.
- 이 컬렉션에 `add`·`remove`·`set`·`put` 같은 변경 메서드를 부르면 `UnsupportedOperationException`이 난다.
- `null` 원소(맵은 `null` 키와 값)를 받지 않는다. 넣으려 하면 `NullPointerException`이다.

## 주의
- `Set.of`에 같은 원소를, `Map.of`에 같은 키를 두 번 넣으면 `IllegalArgumentException`이 난다.
- `Set.of`·`Map.of`의 순회 순서는 정해져 있지 않다. 화면 순서가 중요하다면 `List`를 쓰거나 `LinkedHashMap`에 담는다.
- 막히는 것은 컬렉션의 구조뿐이다. 안에 든 원소 객체가 바뀔 수 있다면 그 변화는 그대로 보인다.

## summary-beginner

불변 컬렉션은 찍어 둔 사진 같은 목록이에요. 사진을 찍은 뒤에는 그 안의 내용을 고칠 수 없어서, 여러 사람에게 나눠 줘도 모두 같은 내용을 봐요.

## summary-junior

고정 목록은 `List.of`·`Set.of`·`Map.of`로, 모아 둔 가변 컬렉션은 `List.copyOf`로 수정 불가 사본을 만든다. 변경하면 `UnsupportedOperationException`, `null`은 `NullPointerException`, `Set.of`·`Map.of` 중복은 `IllegalArgumentException`이다. `Collections.unmodifiableList`는 원본을 비추는 뷰라 다르다.

## summary-senior

수정 불가 컬렉션은 공유와 방어적 복사를 싸고 안전하게 만들어 준다. 대신 원소 하나를 바꿀 때마다 새 사본이 필요하므로, 계속 바뀌는 데이터는 가변 컬렉션으로 다루고 경계를 넘길 때만 굳히는 편이 맞다.

## body-beginner

학교 게시판에 붙은 시간표를 떠올려 보세요. 휴대폰으로 사진을 찍어 두면, 나중에 누가 게시판 시간표를 고쳐도 내 사진 속 시간표는 그대로예요. 반대로 교실 창문 너머로 게시판을 보고 있다면, 누가 시간표를 고치는 순간 나도 바뀐 내용을 보게 되죠.

`List.copyOf`는 사진 찍기와 같아요. 예제의 `Quiz`는 보기 목록을 받을 때 `List.copyOf`로 사진을 찍어 보관해요. 그래서 원래 목록 `draft`에 "volatile"을 더해도 퀴즈 보기는 2개 그대로예요.

`Collections.unmodifiableList`는 창문 너머로 보기와 같아요. 창문으로는 게시판을 직접 고칠 수 없지만(수정 불가), 다른 사람이 게시판을 고치면 그 변화가 보여요. 예제의 `view`가 3개로 늘어난 이유예요.

사진처럼 만든 컬렉션에 `add`로 무언가를 더하려 하면 자바가 예외를 던져 "이건 고칠 수 없어요"라고 알려 줘요.

## 용어
- **컬렉션**: 값 여러 개를 담는 자료 구조예요. `List`는 순서 있는 목록, `Set`은 중복 없는 모음, `Map`은 키와 값의 짝이에요.
- **수정 불가**: 원소를 더하거나 빼거나 바꿀 수 없는 상태예요.
- **스냅숏**: 어느 순간의 내용을 그대로 복사해 둔 것이에요.
- **뷰**: 원본을 복사하지 않고 비춰 보여 주는 창이에요. 원본이 바뀌면 같이 바뀌어 보여요.
- **예외**: 프로그램이 "이건 할 수 없어요"라고 알리는 신호예요.

## 언제 보게 되나
- 카테고리 목록이나 수준별 합격 점수처럼 프로그램 안에서 바뀌지 않는 값을 `List.of`·`Map.of`로 정해 두는 코드에서 만나요.
- 응답 객체나 record 생성자에서 받은 목록을 `List.copyOf`로 감싸 보관하는 코드도 볼 수 있어요.

## body-junior

## 만드는 방법
- 원소가 정해져 있으면 `List.of(...)`, `Set.of(...)`, `Map.of(k1, v1, ...)`를 쓴다. `Map.of`는 10쌍까지라 그보다 많으면 `Map.ofEntries(Map.entry(k, v), ...)`를 쓴다.
- 이미 있는 컬렉션에서 만들 때는 `List.copyOf`·`Set.copyOf`·`Map.copyOf`를 쓴다. 넘긴 컬렉션이 이미 수정 불가 컬렉션이면 복사를 건너뛰고 그대로 돌려줄 수 있다.
- 스트림 결과는 `stream.toList()`(Java 16+)나 `Collectors.toUnmodifiableList()`·`toUnmodifiableSet()`·`toUnmodifiableMap()`으로 수정 불가 컬렉션을 얻는다.

## 예제에서 확인하는 동작
1. `categories.add("react")` → `UnsupportedOperationException`.
2. `List.of("정답", null)` → `NullPointerException`. 원소가 `null`일 수 있는 데이터라면 `ArrayList`에 담는다.
3. `Set.of("java", "java")` → `IllegalArgumentException`. 중복이 있을 수 있는 입력은 `Set.copyOf(list)`로 만들면 예외 없이 하나만 남는다.
4. `Quiz`의 compact 생성자가 `List.copyOf(choices)`로 스냅숏을 보관하므로 `draft`를 나중에 고쳐도 `quiz.choices()`는 바뀌지 않는다.

## 순서
1. 원소를 모으는 동안은 `ArrayList`처럼 수정 가능한 컬렉션을 쓴다.
2. 다 모았으면 한 번 `copyOf`로 굳혀 바깥에 넘긴다.
- 불변 컬렉션에 원소 하나를 더하려면 전체를 새로 복사해야 하므로, 고치는 동안에는 가변 컬렉션이 싸다.

## 주의
- `Map.of`에 키와 값을 번갈아 적다가 개수가 어긋나면 컴파일 오류가 나지만, 키와 값의 자리를 바꿔 적은 실수는 타입이 같으면 잡히지 않는다. 쌍이 많으면 `Map.entry`로 적는 편이 읽기 좋다.

## body-senior

## 왜 수정 불가를 기본으로 두나
값을 여러 계층과 스레드가 함께 볼 때 가장 큰 위험은 "누가 언제 고쳤는가"를 모르는 것이다. 수정 불가 컬렉션은 구조 변경 자체를 막아, 동기화 없이도 여러 스레드가 안전하게 읽을 수 있게 한다. 그래서 record나 응답 객체가 받은 목록을 `copyOf`로 굳혀 두면, 생성 뒤의 상태가 생성 시점과 같다는 보장을 그 객체 안에서 지킬 수 있다.

## 뷰와 사본의 선택
`Collections.unmodifiableList`는 복사 비용이 없지만 원본을 쥔 코드가 여전히 내용을 바꿀 수 있다. 내부 상태를 읽기 전용으로 노출하면서 최신 값을 보여 주고 싶을 때는 뷰가, 바깥에 넘긴 뒤 내용이 변하지 않아야 할 때는 사본이 맞다. 두 의도를 섞으면 "읽기 전용인 줄 알았는데 값이 바뀐다"는 버그가 생긴다.

## 비용과 한계
- 팩토리가 돌려주는 구현은 크기에 맞춘 내부 클래스라 `ArrayList`보다 메모리를 적게 쓰지만, 원소를 하나 바꿀 때마다 전체를 다시 만들어야 한다. 원소가 자주 바뀌는 큰 컬렉션이라면 가변 컬렉션을 감추고 메서드로만 고치게 하는 편이 낫다.
- 불변은 얕다. 원소가 가변 객체라면 원소 타입도 record처럼 바뀌지 않는 타입으로 설계해야 깊은 불변이 된다.
- 이 컬렉션들은 객체 동일성에 기대지 않도록 설계되었다. `==` 비교나 `synchronized` 잠금 대상으로 쓰지 않기를 권한다.

## example

```java
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

record Quiz(String question, List<String> choices) {
    Quiz {
        choices = List.copyOf(choices);                      // 받은 목록의 스냅숏을 보관
    }
}

class ImmutableDemo {
    public static void main(String[] args) {
        Set<String> categories = Set.of("java", "spring", "database");
        Map<String, Integer> passScore = Map.of("BEGINNER", 60, "JUNIOR", 70, "SENIOR", 80);
        System.out.println(categories.contains("java") + " " + passScore.get("JUNIOR")); // true 70

        try {
            categories.add("react");
        } catch (UnsupportedOperationException e) {
            System.out.println("수정 불가: add");
        }
        try {
            List.of("정답", null);
        } catch (NullPointerException e) {
            System.out.println("null 원소 금지");
        }
        try {
            Set.of("java", "java");
        } catch (IllegalArgumentException e) {
            System.out.println("Set.of 중복 금지");
        }

        // 모으는 동안은 가변 리스트, 넘길 때 copyOf로 굳힌다
        List<String> draft = new ArrayList<>(List.of("final", "static"));
        Quiz quiz = new Quiz("record 필드에 붙는 제어자는?", draft);
        List<String> view = Collections.unmodifiableList(draft); // 원본을 비추는 뷰

        draft.add("volatile");                                   // 원본을 고치면
        System.out.println(view.size());                         // 3: 뷰에는 보인다
        System.out.println(quiz.choices().size());               // 2: 스냅숏은 그대로
    }
}
```

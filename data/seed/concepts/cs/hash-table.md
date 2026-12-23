---
name: 해시 테이블과 equals·hashCode
category: cs
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/HashMap.html
prereq: 컬렉션 프레임워크 (List·Set·Map)
---

## summary

해시 테이블은 키에서 계산한 해시 값으로 저장 칸(버킷)을 곧바로 골라, 평균적으로 상수 시간에 넣고 찾는 자료구조다. 자바 `HashMap`에서는 키의 `hashCode()`가 칸을 고르고 `equals()`가 같은 키인지 가린다.

## body

## 핵심
- 찾기는 두 단계로 나뉜다. `hashCode()`로 후보 버킷을 하나로 좁히고, 그 안에서 `equals()`로 정말 같은 키를 고른다.
- 그래서 `equals()`가 같다고 보는 두 객체는 `hashCode()`도 같아야 한다. 둘 중 하나만 재정의한 클래스를 키로 쓰면 같은 내용의 키로 값을 다시 꺼내지 못한다.
- 항목 수가 "용량 × load factor"를 넘으면 버킷 배열을 키우고 항목을 다시 나눈다. 기본 생성자로 만들면 용량 16, load factor 0.75에서 시작한다.
- `HashMap`은 `null` 키 하나와 `null` 값을 받아 주고, 순회 순서는 약속하지 않는다.

## 주의
- 맵에 넣은 뒤 키 객체의 필드를 바꾸면, 그 필드가 `hashCode()` 계산에 쓰이는 한 그 항목을 다시 찾지 못한다. 키는 record처럼 값이 바뀌지 않는 타입으로 두는 편이 좋다.
- `HashMap`은 스스로 동기화하지 않는다. 여러 스레드가 항목을 넣고 빼는 맵이라면 `ConcurrentHashMap`이나 `Collections.synchronizedMap`을 검토하기를 권한다.

## summary-beginner

해시 테이블은 공연장 물품 보관소와 비슷해요. 맡긴 물건의 번호표 숫자로 걸어 둘 자리를 바로 정하니, 찾을 때도 모든 자리를 뒤지지 않고 그 자리만 보면 돼요.

## summary-junior

`HashMap`은 `hashCode()`로 버킷을 고르고 `equals()`로 키를 확정한다. 두 메서드는 같은 필드로 함께 재정의하고, 해시 계산에 쓰는 필드는 맵에 넣은 뒤 바꾸지 않는다. 항목이 용량 × load factor를 넘으면 버킷을 늘려 다시 나눈다.

## summary-senior

해시 테이블은 순서와 최악의 경우 성능을 내주고 평균 상수 시간 조회를 얻는다. 그 평균은 키의 해시가 고르게 퍼지고 키가 바뀌지 않는다는 가정 위에 서 있으므로, 키 타입 설계가 곧 성능 설계다.

## body-beginner

공연장 물품 보관소를 떠올려 보세요. 직원은 가방을 받으면 번호표 숫자를 보고 "37번 걸이"처럼 자리를 바로 정해요. 나중에 번호표를 내밀면 37번 걸이만 확인하면 되니 금방 찾아요. 해시 테이블도 키에서 숫자(해시 값)를 계산해 넣을 칸을 정하고, 꺼낼 때도 같은 계산으로 그 칸만 열어 봐요.

한 걸이에 가방이 여러 개 걸릴 때도 있어요. 그러면 그 걸이에 있는 가방의 이름표를 하나씩 대조해 주인 것을 골라요. 자바에서는 칸 번호를 계산하는 일을 `hashCode()`가, 이름표를 대조하는 일을 `equals()`가 맡아요.

예제의 `TagOnly`는 이 두 메서드를 만들지 않은 클래스예요. 그래서 글자가 똑같은 "트랜잭션" 키를 새로 만들어 찾으면, 자바는 다른 물건으로 보고 `null`을 돌려줘요. `ConceptKey` record는 두 메서드를 자동으로 만들어 주니 같은 내용이면 같은 키로 찾아져요.

## 용어
- **키와 값**: 맵에 넣는 짝이에요. 키로 값을 찾아요. 예제에서는 개념(`ConceptKey`)이 키, 틀린 횟수가 값이에요.
- **해시 값**: 키에서 계산한 정수예요. 어느 칸에 넣을지 정하는 데 써요.
- **버킷**: 해시 테이블 안의 저장 칸이에요.
- **충돌**: 서로 다른 키가 같은 칸으로 가는 일이에요. 이때 `equals()`로 하나씩 비교해요.
- **record**: 값을 담는 클래스를 짧게 만드는 자바 문법이에요. `equals()`와 `hashCode()`를 알아서 만들어 줘요.

## 언제 보게 되나
- 개념별 오답 수나 회원별 점수를 `Map`에 모으는 코드에서 만나요.
- 직접 만든 클래스를 `Map` 키나 `Set` 원소로 넣었는데 다시 찾으면 `null`이나 `false`가 나올 때 이 개념이 필요해요.

## body-junior

## 예제로 보는 규칙
1. `TagOnly`는 `Object`의 기본 `equals()`·`hashCode()`를 그대로 쓴다. 기본 구현은 객체의 동일성을 보므로, 내용이 같아도 새로 만든 키로는 값을 찾지 못한다.
2. `ConceptKey` record는 구성 요소(`category`, `name`)로 두 메서드를 만든다. `merge(key, 1, Integer::sum)`을 두 번 부르면 같은 항목의 값이 1, 2로 쌓인다.
3. `MutableTag`는 두 메서드를 바르게 재정의했지만 `name`이 바뀔 수 있다. `put` 뒤에 `name`을 고치면 `get`은 새 해시로 다른 자리를 찾아 `null`을 돌려주고, 옛 항목은 맵 안에 남아 `size()`에 그대로 잡힌다.
4. `memo.put("record", null)`처럼 값이 `null`인 항목은 `get`만으로 "키 없음"과 구분되지 않는다. `containsKey`로 확인하거나 `getOrDefault`로 기본값을 정한다.

## 용량과 재해싱
- 항목 수가 용량 × load factor를 넘을 때마다 버킷 배열을 대략 두 배로 늘리고 모든 항목을 다시 나눈다. 넣을 개수를 미리 안다면 `new HashMap<>(64)`처럼 처음 용량을 넉넉히 주어 이 작업을 줄일 수 있다.
- 다만 용량을 키우는 것이 공짜는 아니다. `keySet()`이나 `entrySet()`으로 맵을 돌 때는 비어 있는 버킷까지 훑으므로, 항목은 몇 개인데 용량만 수천인 맵은 순회가 쓸데없이 길어진다. 넣을 개수에 맞춰 용량을 정한다.

## 주의
- `equals()`를 재정의할 때는 같은 필드로 `hashCode()`도 만든다. `Objects.hash(...)`나 record를 쓰면 실수가 줄어든다.
- for-each로 키를 도는 중에 `map.remove(...)`를 부르면 `ConcurrentModificationException`이 날 수 있다. 조건 삭제는 `map.keySet().removeIf(...)`나 반복자의 `remove()`로 한다.

## body-senior

## 설계 판단
해시 테이블은 "키를 숫자로 바꿔 자리를 계산한다"는 한 가지 아이디어로 평균 상수 시간을 얻는다. 대신 그 숫자가 고르게 퍼진다는 가정에 성능을 통째로 건다. 예제의 `MutableTag`처럼 키가 바뀌거나, 모든 키가 몇 안 되는 해시 값으로 몰리면 같은 버킷의 비교가 길어져 상수 시간이라는 전제가 무너진다. `HashMap`은 충돌한 키가 `Comparable`이면 비교 순서를 이용해 피해를 줄일 수 있지만, 이것은 보험이지 해시 품질을 대신하지 않는다.

## 다른 선택지
- **순서가 필요할 때**: 넣은 순서를 지켜야 하면 `LinkedHashMap`, 키 정렬 순서가 필요하면 `TreeMap`을 고른다. `TreeMap`은 조회가 로그 시간으로 느려지는 대신 범위 조회를 얻는다.
- **동시성**: 공유 맵에서 "읽고 고치기"가 섞인다면 맵을 바깥에서 잠그는 것보다 `ConcurrentHashMap`의 `merge`·`compute` 같은 원자적 메서드를 쓰는 편이 경계가 분명하다.
- **load factor 조정**: 값을 낮추면 버킷이 늘어 충돌이 줄지만 메모리를 더 쓰고, 높이면 그 반대다. 측정 근거 없이 기본값 0.75를 바꾸지 않기를 권한다.

## 위험
- 외부 입력(요청 파라미터, 업로드된 파일 이름 등)을 그대로 키로 쓰면, 일부러 같은 해시를 내는 입력을 대량으로 보내 조회를 느리게 만드는 공격 여지가 생긴다. 입력 개수에 상한을 두는 편이 안전하다.
- 응답 JSON 순서나 테스트 기대값을 `HashMap` 순회 순서에 기대면, 용량이 바뀌거나 JDK가 바뀔 때 결과가 달라질 수 있다.

## example

```java
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class ConceptCounter {

    // 1) equals·hashCode를 재정의하지 않은 키: 같은 내용이라도 다른 키로 본다
    static final class TagOnly {
        final String name;
        TagOnly(String name) { this.name = name; }
    }

    // 2) 바뀔 수 있는 필드로 hashCode를 만든 키
    static final class MutableTag {
        String name;
        MutableTag(String name) { this.name = name; }

        @Override
        public boolean equals(Object o) {
            return o instanceof MutableTag t && Objects.equals(name, t.name);
        }

        @Override
        public int hashCode() { return Objects.hashCode(name); }
    }

    // 3) record는 구성 요소로 equals·hashCode를 만들고 필드가 final이다
    record ConceptKey(String category, String name) { }

    public static void main(String[] args) {
        Map<TagOnly, Integer> broken = new HashMap<>();
        broken.put(new TagOnly("트랜잭션"), 3);
        System.out.println(broken.get(new TagOnly("트랜잭션")));        // null

        Map<ConceptKey, Integer> wrong = new HashMap<>(64);             // 처음 용량을 넉넉히
        wrong.merge(new ConceptKey("spring", "트랜잭션"), 1, Integer::sum);
        wrong.merge(new ConceptKey("spring", "트랜잭션"), 1, Integer::sum);
        System.out.println(wrong.get(new ConceptKey("spring", "트랜잭션"))); // 2

        MutableTag tag = new MutableTag("인덱스");
        Map<MutableTag, String> notes = new HashMap<>();
        notes.put(tag, "복습 필요");
        tag.name = "조인";                                               // 넣은 뒤 키를 바꿈
        System.out.println(notes.get(tag));                             // null: 다른 해시로 찾는다
        System.out.println(notes.size());                               // 1: 항목은 남아 있다

        // 값이 null인 항목과 없는 키는 get만으로 구분되지 않는다
        Map<String, String> memo = new HashMap<>();
        memo.put("record", null);
        System.out.println(memo.get("record") + " " + memo.containsKey("record")); // null true
        System.out.println(memo.getOrDefault("enum", "메모 없음"));                 // 메모 없음
    }
}
```

---
name: 해시 테이블과 equals·hashCode
category: cs
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/HashMap.html
---

## summary

해시 테이블은 키의 해시 값으로 버킷을 골라 값을 저장해 평균적으로 상수 시간에 넣고 찾는 자료구조다. 자바 `HashMap`은 키의 `hashCode()`로 버킷을, `equals()`로 같은 키인지를 판단한다.

## body

## 핵심
- `HashMap`은 해시 함수가 원소를 버킷에 고르게 흩어 준다는 가정 아래 `get`·`put`을 상수 시간에 처리한다.
- 같은 키인지는 `equals()`로 비교한다. 그래서 키로 쓰는 클래스는 `equals()`와 `hashCode()`를 같은 필드 기준으로 함께 재정의해야 한다. `record`는 이 둘을 자동으로 만들어 준다.
- 기본 초기 용량은 16, 기본 load factor는 0.75다. 원소 수가 용량 × load factor를 넘으면 버킷 수를 약 두 배로 늘려 다시 해싱한다.
- `null` 키와 `null` 값을 허용하고, 순서를 보장하지 않는다. 순서가 필요하면 `LinkedHashMap`·`TreeMap`을 쓴다.

## 주의
- `equals()`만 재정의하고 `hashCode()`를 빼먹으면 같은 내용의 키로 `get`해도 `null`이 나온다. AI가 만든 DTO를 키로 쓸 때 자주 생긴다.
- `HashMap`은 동기화되지 않는다. `@Async` 작업이나 여러 요청 스레드가 같은 맵을 고치면 `Collections.synchronizedMap` 등으로 감싸야 한다.
- 순회 중에 맵 구조를 바꾸면 `ConcurrentModificationException`이 날 수 있다. 삭제는 반복자의 `remove`나 `removeIf`로 한다.

## summary-beginner

해시 테이블은 이름의 첫 글자로 서랍을 정해 두는 사물함 같아요. 어느 서랍인지 바로 계산되니 하나하나 뒤지지 않고 빨리 찾을 수 있어요.

## summary-junior

`HashMap`은 키의 `hashCode()`로 버킷을 정하고 `equals()`로 같은 키를 찾는다. 키 클래스는 두 메서드를 같은 필드로 재정의해야 하며, 기본 용량 16·load factor 0.75에서 넘치면 재해싱한다.

## summary-senior

`HashMap`은 순서 보장과 동기화를 포기하고 평균 상수 시간 조회를 얻었다. 성능은 해시가 얼마나 고르게 흩어지는가에 달려 있어, 같은 `hashCode()`를 내는 키가 많으면 급격히 느려진다.

## body-beginner

학교 사물함을 떠올려 보세요. 사물함이 100개 있는데 이름의 첫 글자로 칸을 정해 두면, "김민지" 물건은 'ㄱ' 칸만 열어 보면 돼요. 100칸을 다 열어 볼 필요가 없죠. 해시 테이블도 이렇게 키에서 숫자(해시 값)를 계산해 넣을 칸을 바로 정해요.

같은 칸에 여러 물건이 들어갈 수도 있어요. 그럴 때는 그 칸 안에서 "정말 이 사람 물건이 맞나?"를 하나씩 비교해요. 자바에서는 칸을 정하는 일을 `hashCode()`가, 같은 물건인지 비교하는 일을 `equals()`가 맡아요.

## 용어
- **키와 값**: 찾을 때 쓰는 이름표(키)와 저장할 내용(값)이에요. `Map<String, Integer>`라면 키는 문자열이에요.
- **해시 값**: 키를 넣으면 나오는 숫자예요. 같은 키는 늘 같은 숫자가 나와야 해요.
- **버킷**: 해시 값으로 정해지는 저장 칸이에요.
- **equals**: 두 객체의 내용이 같은지 비교하는 메서드예요.

`HashMap`·`HashSet`을 쓸 때, 직접 만든 클래스를 키로 넣었는데 다시 꺼낼 수 없을 때 이 개념을 만나게 돼요.

## body-junior

## 순서
`map.put(key, value)`와 `map.get(key)`는 이렇게 흘러간다.
1. `key.hashCode()`를 계산해 버킷을 고른다.
2. 그 버킷에 있는 항목들의 키를 `equals()`로 비교해 같은 키를 찾는다.
3. `put`이면 같은 키의 값을 바꾸거나 새 항목을 추가하고, 원소 수가 용량 × load factor를 넘으면 버킷을 약 두 배로 늘려 재해싱한다.
4. `get`이면 찾은 값을, 없으면 `null`을 돌려준다.

## 왜 이 순서인가
해시 값으로 후보를 한 버킷으로 좁힌 뒤에만 `equals()`를 부르므로 비교 횟수가 적다. 그래서 `equals()`가 같다고 보는 두 키는 반드시 같은 `hashCode()`를 내야 같은 버킷에서 만날 수 있다.

## 주의
- `get`이 `null`을 돌려도 "키가 없음"인지 "값이 `null`"인지 알 수 없다. 구분하려면 `containsKey`를 쓴다.
- 많은 항목을 넣을 것을 안다면 처음부터 충분한 용량으로 만들어 재해싱 횟수를 줄인다.
- 순회 시간은 원소 수뿐 아니라 용량(버킷 수)에도 비례한다. 순회가 잦다면 초기 용량을 너무 크게 잡지 않는다.
- 맵에 넣은 뒤 키 객체의 필드를 바꾸면 해시 값이 달라져 다시 찾지 못한다. 키는 불변 객체로 둔다.

## body-senior

## 설계 의도와 대가
`HashMap`은 버킷 배열과 해시 분산에 성능을 맡긴다. 해시가 고르게 퍼지면 `get`·`put`이 상수 시간이지만, 같은 `hashCode()`를 내는 키가 많으면 성능이 확실하게 떨어진다. 키가 `Comparable`이면 충돌한 키들 사이에서 비교 순서를 써 피해를 줄일 수 있다.

## 다른 선택지와 기준
- **load factor**: 0.75는 시간과 공간의 절충이다. 높이면 공간을 아끼지만 조회 비용이 늘고, 낮추면 그 반대다.
- **동시성**: `HashMap`은 동기화되지 않으므로, 여러 스레드가 구조를 바꾼다면 외부에서 동기화하거나 생성 시점에 `Collections.synchronizedMap(new HashMap<>(...))`으로 감싼다.
- **순서**: 순서를 보장하지 않고 시간이 지나며 순서가 바뀔 수도 있다. 응답 JSON의 키 순서나 테스트 기대값이 이 순서에 기대면 깨진다.

## 위험
- fail-fast 반복자는 동시 수정을 최선 노력으로만 감지한다. `ConcurrentModificationException`이 안 났다고 안전한 것이 아니며, 이 예외는 버그 탐지용으로만 쓴다.
- `hashCode()`를 상수나 소수의 값만 내도록 대충 구현하면 모든 키가 같은 버킷에 몰려 상수 시간이라는 전제가 무너진다.

## example

```java
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class HashKeyDemo {

    // equals·hashCode 재정의 없음: 내용이 같아도 다른 키
    static final class RawKey {
        final String email;
        RawKey(String email) { this.email = email; }
    }

    // 같은 필드로 equals·hashCode를 함께 재정의
    static final class EmailKey {
        final String email;
        EmailKey(String email) { this.email = email; }

        @Override
        public boolean equals(Object o) {
            return o instanceof EmailKey other && email.equals(other.email);
        }
        @Override
        public int hashCode() {
            return Objects.hash(email);
        }
    }

    record UserKey(String email) {} // record는 equals·hashCode를 자동 생성

    public static void main(String[] args) {
        Map<RawKey, Integer> raw = new HashMap<>();
        raw.put(new RawKey("a@x.com"), 1);
        System.out.println(raw.get(new RawKey("a@x.com")));     // null

        Map<EmailKey, Integer> ok = new HashMap<>();
        ok.put(new EmailKey("a@x.com"), 1);
        System.out.println(ok.get(new EmailKey("a@x.com")));    // 1

        Map<UserKey, Integer> rec = new HashMap<>();
        rec.put(new UserKey("a@x.com"), 1);
        System.out.println(rec.get(new UserKey("a@x.com")));    // 1

        // null 키·값 허용: get만으로는 "없음"과 "값이 null"을 구분 못 한다
        Map<String, String> m = new HashMap<>();
        m.put(null, null);
        System.out.println(m.get(null) + " / " + m.containsKey(null)); // null / true

        // 순회 중 구조 변경 → fail-fast 반복자가 예외
        Map<String, Integer> views = new HashMap<>(Map.of("a", 1, "b", 2));
        try {
            for (String k : views.keySet()) {
                views.remove(k);
            }
        } catch (ConcurrentModificationException e) {
            System.out.println("ConcurrentModificationException");
        }
        views.keySet().removeIf(k -> k.startsWith("b")); // 안전한 삭제
    }
}
```

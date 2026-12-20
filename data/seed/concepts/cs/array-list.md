---
name: 배열과 리스트 (ArrayList·LinkedList)
category: cs
difficulty: BEGINNER
reference: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/ArrayList.html
prereq: 컬렉션 프레임워크 (List·Set·Map)
---

## summary

배열은 같은 크기의 칸을 메모리에 이어 붙인 자료구조라서 번호(인덱스)로 곧바로 읽는다. 자바 `ArrayList`는 배열 위에 크기가 자라는 목록을 얹은 것이고, `LinkedList`는 노드를 서로 연결한 목록이다.

## body

## 핵심
- 배열은 인덱스로 읽고 쓰는 데 한 번의 계산이면 된다. 중간에 끼워 넣거나 지우면 뒤 원소를 모두 밀거나 당겨야 해서 원소 수에 비례해 시간이 든다.
- `ArrayList`는 내부 배열이 꽉 차면 더 큰 배열을 만들어 옮긴다. 그래서 끝에 추가하는 일은 평균적으로 빠르다.
- `LinkedList`는 노드마다 앞뒤 노드를 가리킨다. 이미 위치를 알면 끼워 넣기가 쉽지만, n번째 원소를 찾으려면 처음부터 따라가야 한다.
- 중간 삽입·삭제와 인덱스 조회를 둘 다 많이 하는 경우는 드물고, 대부분의 코드는 `ArrayList`로 충분하다.

## 주의
- `LinkedList`가 삽입에 강하다는 말만 믿고 고르면, 위치를 찾는 비용 때문에 오히려 느려질 수 있다.
- 순회하면서 같은 목록을 `remove`하면 `ConcurrentModificationException`이 난다. `removeIf`나 반복자를 쓴다.

## summary-beginner

배열은 번호가 붙은 사물함 줄 같아요. 번호만 알면 바로 열 수 있어요. 그 줄 한가운데에 사물함을 끼워 넣으려면 뒤를 전부 옆으로 밀어야 해요.

## summary-junior

`ArrayList`는 인덱스 조회가 빠르고 끝 추가가 평균적으로 빠르지만 중간 삽입·삭제는 뒤 원소를 민다. `LinkedList`는 노드 연결이라 위치를 찾는 데 시간이 든다. 대부분은 `ArrayList`를 고르고, 처음 용량을 알면 미리 준다.

## summary-senior

배열 기반 목록은 메모리가 연속이라 캐시 효율이 좋고, 연결 목록은 이론상 삽입이 싸도 포인터 추적 비용이 크다. 실제 선택은 접근 패턴과 측정으로 정하며, 큐·덱이 필요하면 `ArrayDeque`가 대개 낫다.

## body-beginner

사물함 줄을 떠올려 보세요. 사물함에 1번부터 번호가 붙어 있으면 7번을 열 때 앞쪽을 볼 필요가 없어요. 배열이 이런 구조라서 번호로 찾기가 아주 빨라요.

대신 3번과 4번 사이에 새 사물함을 끼우려면 4번부터 끝까지 한 칸씩 밀어야 해요. 줄이 길수록 일이 많아져요.

연결 목록은 보물찾기 쪽지와 비슷해요. 쪽지마다 "다음 쪽지는 저기"라고 적혀 있어서, 끼워 넣기는 쪽지 두 장만 고치면 돼요. 하지만 5번째 쪽지를 보려면 처음부터 차례로 따라가야 해요.

예제는 `ArrayList`와 `LinkedList`에서 같은 일을 하고 어떤 값이 나오는지 보여 줘요.

## 용어
- **배열**: 같은 종류의 값을 칸 순서대로 붙여 둔 묶음이에요.
- **인덱스**: 칸 번호예요. 0부터 시작해요.
- **노드**: 값과 다음 칸의 위치를 함께 가진 조각이에요.
- **용량**: `ArrayList`가 미리 잡아 둔 내부 칸 수예요.

## 언제 보게 되나
- 조회 결과 여러 개를 `List`에 담아 돌려줄 때 만나요.
- 코딩 테스트에서 입력을 배열이나 리스트에 담아 처리할 때 만나요.

## body-junior

## 예제로 보는 쓰임
1. `ArrayList.get(i)`는 내부 배열의 i번 칸을 바로 읽는다. 원소 수와 상관없이 비용이 거의 같다.
2. `add(0, x)`는 모든 원소를 한 칸씩 밀어야 한다. 원소 10만 개에 맨 앞 삽입을 반복하면 눈에 띄게 느려진다.
3. `LinkedList.get(i)`는 앞이나 뒤에서부터 노드를 따라가야 한다.
4. `new ArrayList<>(100000)`처럼 처음 용량을 주면 내부 배열을 다시 만드는 횟수가 줄어든다.

## 주의
- `List.of(...)`가 돌려주는 목록은 고칠 수 없다. 고쳐야 하면 `new ArrayList<>(List.of(...))`로 복사한다.
- `remove(int)`와 `remove(Object)`는 다른 메서드다. `List<Integer>`에서 값을 지우려면 `Integer.valueOf`로 감싼다.

## body-senior

## 설계 판단
이론상의 시간 복잡도만 보면 `LinkedList`가 삽입에 유리하지만, 실제로는 노드가 메모리에 흩어져 있어 순회할 때 캐시를 잘 못 쓰고 객체 하나당 머리말 비용이 든다. 그래서 중간 삽입이 잦아도 원소 수가 아주 크지 않다면 `ArrayList`가 더 빠른 경우가 많다. 판단은 접근 패턴을 먼저 적고 측정해서 한다.

## 다른 선택지
- **양 끝 추가·제거**: 큐나 스택이 필요하면 `ArrayDeque`가 양쪽 끝 연산에 적합하다.
- **고정 크기·기본형**: 값이 많은 숫자 배열은 `int[]`가 박싱 비용이 없어 메모리와 속도에서 유리하다.
- **동시 접근**: 여러 스레드가 읽는 일이 많으면 `CopyOnWriteArrayList`를 검토한다.

## 위험
- 반환 타입으로 내부 목록을 그대로 내보내면 호출자가 고칠 수 있다. 복사본이나 불변 목록으로 내보낸다.
- 용량 증가는 복사를 동반하므로, 크기를 아는데도 기본 용량으로 시작하면 대량 적재에서 낭비가 생긴다.

## diagram

flowchart LR
  A[인덱스로 읽기] --> B[배열: 바로 접근]
  A --> C[연결 목록: 따라가기]
  D[중간에 끼우기] --> E[배열: 뒤를 밀기]
  D --> F[연결 목록: 링크만 고침]

## practice

- 조회 결과처럼 읽기가 많은 목록은 `ArrayList`로 시작하고, 크기를 알면 처음 용량을 준다.
- 서비스가 내부 목록을 반환할 때는 `List.copyOf`나 `Collections.unmodifiableList`로 막는다.
- 코드 리뷰에서 맨 앞 삽입이나 반복 `remove(0)`이 보이면 `ArrayDeque`로 바꿀 수 있는지 묻는다.

## interview

- **Q. 배열과 연결 리스트의 차이를 설명해 보세요.**
  - 배열은 연속 메모리라 인덱스 접근이 빠르고 중간 삽입이 느리다. 연결 리스트는 위치 이동이 느리지만 링크만 고쳐 삽입한다.
- **Q. ArrayList는 꽉 차면 어떻게 되나요?**
  - 더 큰 배열을 새로 만들어 원소를 복사한다. 그래서 끝 추가는 평균적으로 상수 시간에 가깝다.
- **Q. LinkedList를 언제 쓰나요?**
  - 실무에서는 드물다. 양 끝 연산이 필요하면 `ArrayDeque`를 먼저 고려한다.

## example

```java
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class ListDemo {

    static long timeAddFront(List<Integer> list, int n) {
        long start = System.nanoTime();
        for (int i = 0; i < n; i++) {
            list.add(0, i);                 // 맨 앞 삽입
        }
        return (System.nanoTime() - start) / 1_000_000;
    }

    public static void main(String[] args) {
        List<Integer> array = new ArrayList<>();
        List<Integer> linked = new LinkedList<>();
        for (int i = 0; i < 5; i++) {
            array.add(i);
            linked.add(i);
        }
        System.out.println(array.get(3));               // 3: 인덱스로 바로 읽음
        System.out.println(linked.get(3));              // 3: 노드를 따라가서 읽음

        array.add(2, 99);                               // 중간 삽입: 뒤 원소를 민다
        System.out.println(array);                      // [0, 1, 99, 2, 3, 4]

        array.remove(Integer.valueOf(99));              // 값으로 지우기
        array.remove(0);                                // 0번 칸 지우기
        System.out.println(array);                      // [1, 2, 3, 4]

        List<Integer> fixed = List.of(1, 2, 3);
        try {
            fixed.add(4);                               // 고칠 수 없는 목록
        } catch (UnsupportedOperationException e) {
            System.out.println("고칠 수 없는 목록");
        }

        int n = 20000;
        System.out.println("앞 삽입(ms) ArrayList=" + timeAddFront(new ArrayList<>(), n)
                + " LinkedList=" + timeAddFront(new LinkedList<>(), n));
    }
}
```

---
name: 불변 객체와 방어적 복사
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/essential/concurrency/immutable.html
prereq: record, 컬렉션과 불변 컬렉션 (List·Set·Map)
---

## summary

불변 객체는 만든 뒤 상태가 바뀌지 않는 객체이고, 방어적 복사는 바뀔 수 있는 객체를 받거나 내줄 때 원본 대신 복사본을 써서 바깥 코드가 내부 상태를 고치지 못하게 하는 기법이다. 복사가 참조만 옮기는 얕은 복사인지, 안의 객체까지 새로 만드는 깊은 복사인지 구분해야 한다.

## body

## 핵심
- 불변 클래스의 규칙: 상태를 바꾸는 메서드(setter)를 두지 않는다. 필드는 모두 `private final`로 둔다. 하위 클래스가 메서드를 재정의하지 못하게 클래스를 `final`로 선언하거나, 생성자를 `private`으로 숨기고 정적 팩토리로 만든다.
- 필드가 `List`·배열·`Date`처럼 바뀔 수 있는 객체를 가리키면 `final`만으로는 부족하다. 생성자로 받은 것은 복사해서 보관하고, 꺼내 줄 때도 원본 대신 복사본(또는 수정할 수 없는 컬렉션)을 준다.
- 불변 객체는 여러 스레드가 동시에 읽어도 간섭으로 망가지거나 어중간한 상태로 보이지 않는다.
- `Object.clone()`은 얕은 복사다. 필드 값을 그대로 옮기므로 참조 필드는 원본과 같은 객체를 가리킨다.

## 주의
- record도 얕은 불변이다. 구성 요소가 `List`면 리스트 참조는 바꿀 수 없어도 리스트 내용은 바뀔 수 있다.
- `List.copyOf`는 리스트를 새로 만들 뿐 원소 객체를 복사하지 않는다. 원소가 바뀔 수 있는 객체라면 원소까지 복사해야 깊은 복사가 된다.

## summary-beginner

불변 객체는 발급된 뒤 내용을 고칠 수 없는 영수증 같아요. 방어적 복사는 남에게 원본 서류 대신 복사본을 건네는 거예요. 그래야 상대가 서류에 낙서를 해도 내 원본은 그대로 남아요.

## summary-junior

클래스를 `final`, 필드를 `private final`로 두고 setter 없이 만든다. 생성자에서 받은 가변 객체는 `List.copyOf`나 새 객체로 복사해 저장하고, 게터도 내부 가변 객체를 그대로 내주지 않는다. `clone()`과 `List.copyOf`는 얕은 복사라서 원소까지 지키려면 원소도 복사한다.

## summary-senior

불변성은 공유 상태 문제를 "공유해도 안전한 값"으로 바꾸는 설계 선택이다. 새 객체를 만드는 비용은 과대평가되기 쉽고, 보호 코드가 사라지고 GC 부담이 줄어드는 이득으로 상쇄되는 경우가 많다. 깊은 불변이 필요하면 복사보다 구성 요소 타입을 불변으로 고르는 편이 낫다.

## body-beginner

친구에게 내 시간표 원본을 빌려줬다고 생각해 보세요. 친구가 자기 일정에 맞춰 줄을 긋고 고치면 내 시간표도 망가져요. 복사본을 건넸다면 친구가 무엇을 고쳐도 내 원본은 안전해요.

자바에서 객체를 메서드에 넘기거나 게터로 내줄 때는 객체 자체가 아니라 "그 객체가 있는 위치(참조)"가 건너가요. 원본을 빌려주는 것과 같아요. 그래서 바뀌면 안 되는 객체는 처음부터 바꿀 수 없게(불변) 만들거나, 넘길 때 복사본을 만들어 줘요(방어적 복사).

## 용어
- **불변(immutable)**: 만든 뒤에는 내용이 바뀌지 않는 성질이에요. `String`이 대표적이에요.
- **가변(mutable)**: 만든 뒤에도 내용을 바꿀 수 있는 성질이에요. `ArrayList`가 그래요.
- **얕은 복사**: 바깥 상자만 새로 만들고 안에 든 물건은 원본과 같이 쓰는 복사예요.
- **깊은 복사**: 안에 든 물건까지 모두 새로 만드는 복사예요.

## 언제 보게 되나
- 생성자에서 `this.items = List.copyOf(items)`처럼 받은 값을 복사해 담는 코드를 볼 때
- 게터에서 내부 목록을 그대로 내주는 코드를 리뷰에서 지적받을 때

## body-junior

## 만드는 순서
1. 클래스를 `final`로 선언한다.
2. 모든 필드를 `private final`로 둔다.
3. 생성자에서 외부에서 받은 가변 객체의 참조를 그대로 저장하지 않고, 복사해서 그 복사본을 저장한다.
4. setter를 두지 않는다. 바뀐 값이 필요하면 새 객체를 만들어 돌려주는 메서드를 둔다.
5. 게터는 가변 필드를 그대로 내주지 않고 복사본이나 수정할 수 없는 컬렉션을 준다.

## 왜 final 필드만으로는 부족한가
`final`은 필드가 다른 객체를 가리키지 못하게 막을 뿐, 가리키는 객체의 내용 변경은 막지 않는다. 생성자로 받은 리스트를 그대로 저장하면 호출한 쪽이 그 리스트에 원소를 더할 때 우리 객체의 상태도 함께 바뀐다.

## 얕은 복사와 깊은 복사
- 얕은 복사: 컨테이너만 새로 만들고 안의 참조는 그대로 옮긴다. `clone()`, `List.copyOf`, `new ArrayList<>(list)`가 여기에 해당한다.
- 깊은 복사: 안에 든 가변 객체까지 새로 만든다. 원소 타입이 `String`처럼 불변이면 얕은 복사로 충분하다.
- 배열은 모두 `clone()`을 지원하지만 역시 얕은 복사다. 객체 배열을 복제하면 원소는 같은 객체를 가리킨다.

## body-senior

## 설계 의도
불변 객체는 상태 변화 자체를 없애므로 스레드 간섭과 일관성 문제가 생길 자리가 없다. 동기화나 방어 코드 없이 여러 곳에 공유하고 다시 쓸 수 있다. 바뀐 상태가 필요할 때마다 새 객체를 만드는 것이 대가다.

## 비용에 대한 판단
새 객체를 만드는 비용은 제자리에서 고치는 비용보다 크다고 여겨지기 쉽지만, 실제 영향은 과대평가되는 경우가 많다. 공식 튜토리얼은 이를 상쇄하는 요인으로 GC 부담이 줄어드는 점과 가변 객체를 지키는 코드가 필요 없어지는 점을 든다.

## 하위 클래스를 막는 두 방법
`final` 클래스가 가장 간단하다. 생성자를 `private`으로 두고 정적 팩토리로 만들면 객체를 만드는 방식을 클래스 안에 숨길 수 있다. 메서드 재정의를 막지 않으면 하위 클래스가 그 메서드를 재정의해 불변이라는 약속을 깰 수 있다.

## 얕은 불변을 드러내기
record와 `List.copyOf`는 한 단계만 지킨다. 구성 요소가 가변 타입이면 깊은 복사를 매번 하는 대신, 구성 요소를 record·불변 컬렉션·`java.time` 타입처럼 처음부터 불변인 타입으로 고르는 편이 복사 비용도 실수도 줄인다.

## diagram

flowchart LR
C[호출자 리스트] -->|생성자에 전달| K[복사해서 저장]
K --> O[불변 객체 내부]
O -->|게터| R[수정 불가 리스트]
C -.->|원본을 고쳐도| O2[내부는 그대로]

## practice

- 값 객체·DTO는 record나 `final` 필드로 만들고, 컬렉션 필드는 생성자에서 `List.copyOf`로 받는다.
- 게터가 내부 `List`·배열을 그대로 돌려주는지 코드 리뷰에서 확인한다.
- 날짜·시간은 가변인 `Date` 대신 불변인 `java.time` 타입을 쓴다.
- 깊은 복사가 필요해 보이면 먼저 원소 타입을 불변으로 바꿀 수 있는지 본다.

## interview

- **Q. 불변 클래스를 만드는 규칙을 말해 주세요.**
  - setter를 두지 않고, 필드를 `private final`로 두고, 클래스를 `final`로 해 재정의를 막는다. 가변 객체를 가리키는 필드는 받을 때와 내줄 때 복사한다.
- **Q. 필드가 모두 final이면 불변 객체인가요?**
  - 아니다. `final`은 참조를 고정할 뿐이라, 그 참조가 가리키는 리스트나 배열의 내용은 바뀔 수 있다.
- **Q. 얕은 복사와 깊은 복사의 차이는?**
  - 얕은 복사는 바깥 객체만 새로 만들고 안의 참조는 원본과 공유한다. 깊은 복사는 안에 든 가변 객체까지 새로 만들어 원본과 완전히 분리한다.

## example

```java
import java.util.ArrayList;
import java.util.List;

class Tag {                                      // 바뀔 수 있는 원소
    String label;
    Tag(String label) { this.label = label; }
}

final class Course {
    private final String title;
    private final List<String> topics;

    Course(String title, List<String> topics) {
        this.topics = List.copyOf(topics);       // 받은 리스트를 복사해 저장 (수정 불가)
        if (this.topics.isEmpty()) throw new IllegalArgumentException("주제가 없음"); // 복사본으로 검사
        this.title = title;
    }

    String title() { return title; }
    List<String> topics() { return topics; }     // 수정 불가 리스트라 그대로 내줘도 안전하다

    Course renamed(String newTitle) {            // 고치는 대신 새 객체를 만든다
        return new Course(newTitle, topics);
    }
}

class DefensiveCopyDemo {
    public static void main(String[] args) {
        List<String> draft = new ArrayList<>(List.of("GC", "JIT"));
        Course course = new Course("JVM", draft);
        draft.add("스레드");                                       // 원본을 고쳐도
        System.out.println(course.topics());                       // [GC, JIT]
        System.out.println(course.title() + " / " + course.renamed("JVM 심화").title()); // JVM / JVM 심화

        List<Tag> tags = new ArrayList<>(List.of(new Tag("자바")));
        List<Tag> shallow = List.copyOf(tags);                     // 얕은 복사: 같은 Tag 객체를 가리킨다
        List<Tag> deep = new ArrayList<>();
        for (Tag t : tags) deep.add(new Tag(t.label));             // 깊은 복사: 원소도 새로 만든다

        tags.get(0).label = "바뀜";
        System.out.println(shallow.get(0).label);                  // 바뀜
        System.out.println(deep.get(0).label);                     // 자바
    }
}
```

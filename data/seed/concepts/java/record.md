---
name: record
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/17/language/records.html
prereq: 접근 제어자 (public·protected·private)
---

## summary

record는 값 몇 개를 묶어 나르는 클래스를 헤더 한 줄로 선언하는 문법이다. 괄호 안에 적은 구성 요소마다 `private final` 필드와 같은 이름의 접근자가 생기고, 생성자와 `equals`·`hashCode`·`toString`도 컴파일러가 만든다.

## body

## 핵심
- `record ReviewPlan(long memberId, LocalDate dueDate, List<String> concepts) { }`라고 쓰면 필드 3개, 접근자 `memberId()`·`dueDate()`·`concepts()`, 세 값을 받는 생성자가 생긴다. 접근자 이름에는 `get`이 붙지 않는다.
- `equals`는 같은 record 타입이고 구성 요소 값이 모두 같으면 참이다. `toString`은 이름과 값을 모두 보여 준다.
- 필드가 final이라 만든 뒤 값을 바꿀 수 없다. 다른 값이 필요하면 새 객체를 만든다.
- 정적 필드·정적 메서드·일반 메서드를 둘 수 있고 인터페이스를 구현할 수 있다.

## 주의
- 불변은 얕다. 구성 요소가 `List`처럼 바뀌는 객체라면 바깥에서 그 목록을 고칠 수 있다. 생성자에서 `List.copyOf`로 복사해 두는 편이 안전하다.
- record는 다른 클래스를 상속할 수 없고, 다른 클래스가 record를 상속할 수도 없다.

## summary-beginner

record는 칸이 정해진 신청서 양식 같아요. 어떤 칸이 있는지만 적으면 양식을 채우는 법, 읽는 법, 두 장을 비교하는 법을 자바가 알아서 만들어 줘요.

## summary-junior

헤더에 구성 요소를 적으면 필드·접근자·생성자·`equals`·`hashCode`·`toString`이 생긴다. 값 검사와 방어적 복사는 compact 생성자(`ReviewPlan { ... }`)에 두고, 이름 있는 생성 방법은 정적 팩토리로 둔다. 메서드 안에서만 쓰는 묶음은 로컬 record로 선언한다.

## summary-senior

record는 "이 클래스의 상태는 헤더에 적힌 값이 전부"라고 선언하는 대가로 상용구 코드를 없앤다. 상태를 숨기거나 상속으로 확장할 수 없으므로, 구성 요소가 곧 공개 API가 된다는 점을 감안하고 써야 한다.

## body-beginner

학원 상담 신청서를 떠올려 보세요. 이름, 연락처, 희망 날짜 칸이 정해져 있고, 한 번 제출한 신청서는 고치지 않아요. 바꾸고 싶으면 새 신청서를 써요. record가 이런 양식이에요.

예제의 `ReviewPlan`(복습 계획)은 칸이 세 개예요. 누구의 계획인지(`memberId`), 언제 복습하는지(`dueDate`), 어떤 개념을 복습하는지(`concepts`). 이 세 칸만 적었는데, 자바가 이런 것들을 자동으로 만들어 줘요.
- 칸을 채워 계획을 만드는 생성자
- 칸 값을 읽는 메서드 `plan.dueDate()` (앞에 `get`이 붙지 않아요)
- 두 계획의 칸 값이 모두 같은지 비교하는 `equals`
- 계획 내용을 글자로 보여 주는 `toString`

양식을 받을 때 검사도 할 수 있어요. 예제에서는 개념이 하나도 없거나 5개를 넘으면 "개념은 1~5개" 오류를 내요.

## 용어
- **구성 요소**: record 이름 뒤 괄호 안에 적은 값 하나하나예요. 예제의 `memberId`, `dueDate`, `concepts`예요.
- **접근자**: 구성 요소 값을 읽는 메서드예요. 이름이 구성 요소와 같아요.
- **생성자**: 객체를 만들 때 값을 받아 칸에 넣는 부분이에요.
- **final**: 한 번 정한 값을 다시 바꿀 수 없다는 표시예요.
- **불변**: 만든 뒤 내용이 바뀌지 않는 성질이에요.

## 언제 보게 되나
- 요청·응답 객체(DTO)처럼 값을 담아 계층 사이로 나르는 클래스에서 만나요.
- 메서드 안에서 중간 계산 결과를 잠깐 묶어 둘 때도 볼 수 있어요.

## body-junior

## 예제로 보는 쓰임
1. `ReviewPlan { ... }`은 compact 생성자다. 매개변수 목록을 적지 않고, 본문이 끝나면 매개변수 값이 같은 이름의 필드에 자동으로 대입된다. 본문에서 `this.concepts = ...`처럼 직접 대입하지 않는다.
2. 본문에서 개수를 검사해 어긋나면 `IllegalArgumentException`을 던진다. 그다음 `concepts = List.copyOf(concepts);`로 매개변수 자체를 바꾸면, 바뀐 값(복사본)이 필드에 들어간다. 그래서 `picked`에 "조인"을 더해도 `plan.concepts()`는 그대로다.
3. `tomorrow(...)`는 정적 팩토리다. "내일 복습"처럼 생성 의도를 이름으로 드러낸다.
4. `isDue(today)`처럼 구성 요소로 계산하는 메서드를 record 안에 둘 수 있다.
5. `plan.equals(same)`은 참, `plan == same`은 거짓이다. 값이 같아도 다른 객체다.
6. `record Load(LocalDate day, int count)`는 `main` 안에 선언한 로컬 record다. 스트림 중간 결과를 이름 있는 타입으로 묶는다.

## 주의
- record 본문에 인스턴스 필드나 인스턴스 초기화 블록을 선언하면 컴파일 오류다. 상태는 헤더에만 둔다.
- 접근자를 직접 구현할 때는 `public`이어야 하고 반환 타입이 구성 요소와 같아야 한다.
- 배열 구성 요소는 `equals`가 배열 내용을 비교하지 않는다(배열의 동일성을 본다). 값 비교가 필요하면 `List`를 쓰는 편이 좋다.

## body-senior

## 투명한 데이터 운반자
record의 설계 의도는 "상태가 곧 헤더"인 클래스를 언어가 인정하는 것이다. 헤더가 상태 전체를 드러내므로 생성자·접근자·`equals`·`hashCode`·`toString`의 의미가 하나로 정해지고, 컴파일러가 그것을 대신 만들 수 있다. 그 대가로 클래스는 암묵적으로 final이고 `java.lang.Record`만 상속하며, 헤더 밖 인스턴스 상태를 가질 수 없다. 캐시 필드나 지연 계산한 값처럼 숨은 상태가 필요하다면 일반 클래스가 맞다.

## 불변식은 생성자에 모은다
record 객체는 반드시 캐노니컬 생성자를 거쳐 만들어진다. `Serializable`을 구현한 record는 역직렬화할 때도 이 생성자를 부르므로, compact 생성자에 둔 검사와 방어적 복사가 우회되지 않는다. 예제처럼 개수 제한과 `List.copyOf`를 생성자에 두면 "존재하는 모든 `ReviewPlan`은 개념이 1~5개이고 목록이 바뀌지 않는다"는 불변식을 타입이 보장한다.

## 구성 요소가 곧 API
구성 요소의 이름과 순서가 생성자 시그니처, 접근자, `toString` 형식, `equals` 의미를 모두 정한다. 공개 API에 record를 내놓은 뒤 구성 요소를 추가하거나 순서를 바꾸면 생성자를 부르는 모든 코드가 깨진다. 외부에 노출되는 타입이라면 정적 팩토리를 함께 제공해 생성 경로를 하나 더 두거나, 변경 가능성이 큰 묶음은 처음부터 일반 클래스로 두는 편이 낫다.

## 피할 것
- 접근자에 부수 효과를 넣거나 `equals`를 일부 구성 요소만 비교하도록 바꾸면 "값이 같으면 같다"는 기대가 깨진다.
- 구성 요소 수가 많아 생성자 인자 순서를 헷갈리기 쉬운 record는 같은 타입 인자끼리 자리가 바뀌어도 컴파일러가 잡지 못한다. 의미 있는 값 타입(예: `MemberId`)으로 감싸면 실수를 줄일 수 있다.

## example

```java
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

record ReviewPlan(long memberId, LocalDate dueDate, List<String> concepts) {
    static final int MAX_CONCEPTS = 5;                       // static 필드는 둘 수 있다

    ReviewPlan {                                             // compact 생성자: 검사·정리, 대입은 자동
        if (concepts.isEmpty() || concepts.size() > MAX_CONCEPTS) {
            throw new IllegalArgumentException("개념은 1~5개: " + concepts.size());
        }
        concepts = List.copyOf(concepts);                    // 바뀐 매개변수 값이 필드에 들어간다
    }

    static ReviewPlan tomorrow(long memberId, LocalDate today, List<String> concepts) {
        return new ReviewPlan(memberId, today.plusDays(1), concepts);   // 이름 있는 생성 방법
    }

    boolean isDue(LocalDate today) {                         // 구성 요소로 계산하는 메서드
        return !dueDate.isAfter(today);
    }
}

class RecordDemo {
    public static void main(String[] args) {
        LocalDate today = LocalDate.of(2026, 12, 6);
        List<String> picked = new ArrayList<>(List.of("트랜잭션", "인덱스"));
        ReviewPlan plan = ReviewPlan.tomorrow(7, today, picked);

        picked.add("조인");                                   // 원본을 고쳐도
        System.out.println(plan.concepts());                  // [트랜잭션, 인덱스]
        System.out.println(plan.dueDate() + " " + plan.isDue(today)); // 2026-12-07 false

        ReviewPlan same = new ReviewPlan(7, LocalDate.of(2026, 12, 7), List.of("트랜잭션", "인덱스"));
        System.out.println(plan.equals(same) + " " + (plan == same)); // true false
        System.out.println(plan); // ReviewPlan[memberId=7, dueDate=2026-12-07, concepts=[트랜잭션, 인덱스]]

        try {
            new ReviewPlan(7, today, List.of());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());               // 개념은 1~5개: 0
        }

        record Load(LocalDate day, int count) { }             // 메서드 안에서만 쓰는 로컬 record
        List<Load> loads = List.of(plan, same).stream()
                .map(p -> new Load(p.dueDate(), p.concepts().size()))
                .sorted(Comparator.comparingInt(Load::count).reversed())
                .toList();
        System.out.println(loads.get(0));                     // Load[day=2026-12-07, count=2]
    }
}
```

---
name: 람다와 함수형 인터페이스
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/java/javaOO/lambdaexpressions.html
prereq: 인터페이스와 다형성
---

## summary

람다식은 추상 메서드가 하나뿐인 인터페이스(함수형 인터페이스)를 클래스 선언 없이 그 자리에서 구현하는 짧은 문법이다. "무엇을 고를지", "어떻게 바꿀지" 같은 동작을 값처럼 메서드에 넘길 수 있게 해 준다.

## body

## 핵심
- 모양은 `(매개변수) -> 식` 또는 `(매개변수) -> { 문장들 }`이다. 매개변수가 하나면 괄호를, 타입이 추론되면 타입을 생략할 수 있다.
- 람다의 타입은 람다가 놓인 자리가 기대하는 함수형 인터페이스로 정해진다. 같은 람다라도 `Predicate` 자리에 놓이면 `Predicate`가 된다.
- 자주 쓰는 모양은 `java.util.function`에 준비되어 있다. 참·거짓 판단은 `Predicate<T>`, 변환은 `Function<T, R>`, 소비는 `Consumer<T>`, 공급은 `Supplier<T>`다.
- 이미 있는 메서드를 그대로 넘길 때는 `Concept::wrongCount`, `log::add`, `ArrayList::new` 같은 메서드 참조로 더 줄일 수 있다.

## 주의
- 람다 안에서 쓰는 바깥 지역 변수는 final이거나, 선언 뒤 다시 대입하지 않는 "사실상 final"이어야 한다.
- 본문이 여러 줄로 길어지면 이름 있는 메서드로 빼고 메서드 참조로 넘기는 편이 읽기 쉽다.

## summary-beginner

람다는 "이런 것만 골라 줘", "이렇게 바꿔 줘" 같은 짧은 지시 쪽지예요. 쪽지를 메서드에 건네면, 메서드는 자기 일을 하다가 필요한 순간에 쪽지대로 해 줘요.

## summary-junior

`Predicate<Concept> weak = c -> c.wrongCount() >= threshold;`처럼 함수형 인터페이스 변수에 람다를 담아 넘긴다. `and`·`negate`로 조건을 조합하고, 직접 만든 인터페이스에는 `@FunctionalInterface`를 붙인다. 바깥 지역 변수는 사실상 final일 때만 읽을 수 있다.

## summary-senior

람다는 동작을 매개변수화해 순회와 정책을 분리한다. 람다 자체에는 고정 타입이 없고 자리에 따라 정해지므로 표현은 간결하지만, 오버로딩이 겹치거나 checked 예외를 던져야 할 때는 대상 타입이 발목을 잡는다.

## body-beginner

도서관 사서에게 쪽지를 건넨다고 생각해 보세요. 사서는 책장을 처음부터 끝까지 훑는 일을 늘 같은 방식으로 해요. 우리는 쪽지에 "자바 책만", "제목만 적어 줘" 같은 조건만 적어 건네요. 조건이 바뀌어도 사서의 훑는 방식은 그대로고, 쪽지만 바꾸면 돼요.

예제의 `pickForReview` 메서드가 사서예요. 개념 목록을 처음부터 끝까지 훑어 이름을 모으는 일은 늘 같아요. 대신 "어떤 개념을 고를지"는 쪽지(`Predicate`)로 받아요.
- `weak.and(notJava)` 쪽지를 주면 2번 이상 틀렸고 자바가 아닌 개념만 골라요.
- `weak.negate()` 쪽지를 주면 틀린 횟수가 2번보다 적은 개념만 골라요.

`c -> c.wrongCount() >= threshold`가 쪽지 하나예요. 화살표 왼쪽 `c`는 받은 개념, 오른쪽은 고를지 말지 판단하는 식이에요.

## 용어
- **람다식**: 화살표(`->`)로 쓰는 짧은 함수예요. 왼쪽은 받는 값, 오른쪽은 할 일이에요.
- **인터페이스**: "이런 메서드가 있어야 해요"라고 정한 약속이에요.
- **함수형 인터페이스**: 채워야 할 메서드가 딱 하나인 인터페이스예요. 람다는 이 인터페이스의 구현이 돼요.
- **메서드 참조**: `Concept::name`처럼 이미 있는 메서드를 가리키는 짧은 표현이에요.
- **스트림**: 목록을 흘려 보내며 고르고 바꾸는 도구예요. 예제 끝의 `sorted`, `map`, `forEach`가 스트림이에요.

## 언제 보게 되나
- 스트림의 `filter`, `map`, `forEach` 괄호 안에서 만나요.
- 정렬 기준(`Comparator`)을 만들거나, 나중에 실행할 동작(콜백)을 넘기는 코드에서도 볼 수 있어요.

## body-junior

## 예제로 보는 쓰임
1. `weak`, `notJava`는 `Predicate<Concept>` 변수다. `weak.and(notJava)`는 두 조건을 모두 만족해야 참인 새 `Predicate`를, `weak.negate()`는 결과를 뒤집은 새 `Predicate`를 만든다.
2. `pickForReview(List<Concept>, Predicate<Concept>)`는 훑기와 이름 모으기만 구현하고 고르는 규칙은 인자로 받는다. 규칙을 바꿔 두 번 불러도 메서드는 하나다.
3. `ScoreRule`은 직접 만든 함수형 인터페이스다. 매개변수가 둘이라 `(correct, total) -> ...`처럼 괄호로 감싼다.
4. `label`은 개념을 "이름(틀린 횟수)" 글자로 바꾸는 `Function<Concept, String>`이고, `remember`는 `log::add`로 만든 `Consumer<String>`이다. `log.add`는 `boolean`을 돌려주지만 반환값이 없는 `Consumer` 자리에도 놓일 수 있고, 반환값은 버려진다.
5. `ArrayList::new`는 생성자 참조로, `Supplier<List<String>>`의 `get()`을 부를 때마다 새 리스트를 만든다.

## 메서드 참조 네 가지
- 정적 메서드: `Integer::parseInt`
- 특정 객체의 메서드: `log::add`
- 임의 객체의 메서드(첫 인자가 그 객체): `Concept::wrongCount`
- 생성자: `ArrayList::new`

## 주의
- 예제의 `threshold = 3;` 주석을 풀면, 람다가 쓰는 변수가 더는 사실상 final이 아니어서 컴파일 오류가 난다. 값을 바꿔 가며 모으고 싶다면 반환값으로 결과를 받는 구조로 바꾼다.
- `@FunctionalInterface`를 붙이면 추상 메서드가 둘 이상일 때 컴파일 오류로 알려 준다. `default`·`static` 메서드는 개수에 들어가지 않는다.
- 람다 안의 `this`는 람다를 둘러싼 객체를 가리킨다. 익명 클래스 안의 `this`가 익명 클래스 자신을 가리키는 것과 다르다.

## body-senior

## 동작의 매개변수화
람다의 설계 목적은 "어떻게 순회하는가"와 "무엇을 하는가"를 떼어 내는 것이다. 예제의 `pickForReview`처럼 순회 코드를 한 번만 쓰고 고르는 규칙은 인자로 받으면, 조건이 늘어도 메서드를 복제하지 않는다. 스트림 API 전체가 이 아이디어 위에 서 있다.

## 대상 타입 추론의 대가
람다는 놓인 자리에서 타입을 얻으므로, 대상 타입을 알 수 없는 곳(예: `Object` 변수, `var`)에는 그대로 쓸 수 없다. 같은 이름의 메서드가 `Function`과 `Consumer`를 각각 받도록 오버로딩되어 있으면 람다 모양에 따라 모호성 오류가 날 수 있다. 공개 API를 설계할 때는 함수형 인터페이스를 받는 오버로드를 겹치게 만들지 않는 편이 좋다.

## 표준 인터페이스와 직접 만든 인터페이스
`Predicate<Concept>`처럼 표준 타입은 `and`·`or`·`negate`·`andThen` 같은 조합 메서드를 공짜로 준다. 반면 `ScoreRule.score(correct, total)`처럼 도메인 이름이 드러나야 의미가 읽히는 동작이라면 직접 선언한 인터페이스가 낫다. 매개변수 순서가 헷갈리기 쉬운 `BiFunction<Integer, Integer, Integer>`보다 이름 붙은 메서드가 실수를 줄인다.

## 한계
- 표준 함수형 인터페이스의 메서드는 checked 예외를 선언하지 않는다. `IOException`을 던지는 메서드를 람다 안에서 부르려면 안에서 잡아 unchecked 예외로 바꾸거나, `throws`를 선언한 인터페이스를 직접 만들어야 한다.
- 람다는 이름이 없어 스택 트레이스에서 위치를 찾기 어렵다. 로직이 복잡해지면 이름 있는 메서드로 빼서 메서드 참조로 넘기기를 권한다.

## example

```java
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

record Concept(String name, String category, int wrongCount) { }

@FunctionalInterface                                     // 추상 메서드가 하나인지 컴파일러가 확인
interface ScoreRule {
    int score(int correct, int total);
}

class LambdaDemo {
    // 훑으며 이름을 모으는 일은 한 번만 쓰고, 고르는 규칙만 인자로 받는다
    static List<String> pickForReview(List<Concept> concepts, Predicate<Concept> rule) {
        List<String> names = new ArrayList<>();
        for (Concept c : concepts) {
            if (rule.test(c)) {
                names.add(c.name());
            }
        }
        return names;
    }

    public static void main(String[] args) {
        List<Concept> concepts = List.of(
                new Concept("트랜잭션", "spring", 4),
                new Concept("인덱스", "database", 1),
                new Concept("record", "java", 3));

        int threshold = 2;                               // 사실상 final: 다시 대입하지 않는다
        Predicate<Concept> weak = c -> c.wrongCount() >= threshold;
        Predicate<Concept> notJava = c -> !c.category().equals("java");

        System.out.println(pickForReview(concepts, weak.and(notJava))); // [트랜잭션]
        System.out.println(pickForReview(concepts, weak.negate()));     // [인덱스]
        // threshold = 3;                                // 이 줄을 넣으면 위 람다가 컴파일 오류

        ScoreRule percent = (correct, total) -> correct * 100 / total;
        System.out.println(percent.score(7, 10) + "점"); // 70점

        Supplier<List<String>> fresh = ArrayList::new;   // 생성자 참조
        List<String> log = fresh.get();
        Function<Concept, String> label = c -> c.name() + "(" + c.wrongCount() + ")";
        Consumer<String> remember = log::add;            // 특정 객체의 메서드 참조
        concepts.stream()
                .sorted(Comparator.comparingInt(Concept::wrongCount).reversed())
                .map(label)
                .forEach(remember);
        System.out.println(log);                         // [트랜잭션(4), record(3), 인덱스(1)]
    }
}
```

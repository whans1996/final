---
name: 람다와 함수형 인터페이스
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/java/javaOO/lambdaexpressions.html
---

## summary

람다는 추상 메서드 하나짜리 인터페이스(함수형 인터페이스)의 구현을 짧게 쓰는 문법이다. 동작 자체를 값처럼 넘길 수 있게 해 준다.

## body

## 핵심
- 추상 메서드가 하나인 인터페이스면 람다로 구현할 수 있다. `Function`, `Predicate`, `Supplier`, `Consumer`가 대표적이다.
- `(파라미터) -> 식` 형태이며, 메서드 참조(`String::toUpperCase`)로 더 줄일 수 있다.

## AI 코드에서 보이는 모습
스트림, `Optional`, 정렬 기준(`Comparator`), 콜백에서 만날 수 있다.

## 주의
람다 안에서 바깥 지역 변수는 읽기만 할 수 있다(사실상 final). 람다가 길어지면 이름 있는 메서드로 빼는 편이 읽기 쉽다.

## summary-beginner

람다는 "이 일을 이렇게 해 줘"라는 짧은 메모를 메서드에 건네는 방법이에요. 따로 클래스를 만들지 않고도 동작 하나를 값처럼 넘길 수 있어요.

## summary-junior

람다식은 추상 메서드가 하나뿐인 함수형 인터페이스를 구현한다. `Predicate<T>`의 `test`, `Consumer<T>`의 `accept`, `Function<T,R>`의 `apply`처럼 `java.util.function`의 표준 인터페이스에 담아 넘긴다.

## summary-senior

람다식의 타입은 그 자리의 대상 타입(target type)으로 정해진다. 같은 모양의 람다를 여러 인터페이스에 쓸 수 있는 대신, 컴파일러가 대상 타입을 알 수 없는 곳에는 쓸 수 없다.

## body-beginner

식당 주문서에 "양파 빼고, 덜 맵게"라고 적어 건네는 장면을 떠올려 보세요. 요리사는 요리 과정은 그대로 두고 주문서에 적힌 대로만 조금 다르게 만들어요. 람다도 마찬가지예요. 목록을 하나씩 도는 메서드는 그대로 두고, "어떤 사람만 고를지", "고른 사람에게 무엇을 할지"를 짧은 람다로 적어 건네요. 그래서 조건이 바뀔 때마다 메서드를 새로 만들 필요가 없어요.

## 용어
- 람다식: `p -> p.getAge() >= 18`처럼 화살표로 쓰는 짧은 함수예요. 왼쪽은 받는 값, 오른쪽은 할 일이에요.
- 함수형 인터페이스: 구현해야 할 메서드가 딱 하나인 인터페이스예요. 람다는 이 인터페이스의 구현이 돼요.
- 인터페이스: "이런 메서드를 꼭 만들어야 해요"라고 적어 둔 약속표예요.
- 스트림: 목록을 하나씩 흘려 보내며 고르고 바꾸는 도구예요. `filter`는 고르기, `map`은 바꾸기, `forEach`는 하나씩 처리하기예요.
- 콜백: 다른 메서드에 넘겨 두었다가 나중에 불리는 동작이에요.
- `Predicate`: 참·거짓을 판단하는 인터페이스예요. `Consumer`는 받아서 무언가를 하고, `Function`은 받아서 다른 값을 돌려줘요.

## 언제 보게 되나
- AI가 만든 코드의 스트림 `filter`, `map`, `forEach` 안에서 만나요.
- 정렬 기준이나 콜백을 넘길 때도 쓰여요.

## body-junior

## 핵심
- 함수형 인터페이스는 추상 메서드가 하나뿐인 인터페이스다. `interface IntegerMath { int operation(int a, int b); }`처럼 직접 만들 수도 있다.
- 간단한 모양은 JDK가 `java.util.function`에 준비해 두었다. 판단은 `Predicate<T>`(`boolean test(T t)`), 동작은 `Consumer<T>`(`void accept(T t)`), 변환은 `Function<T,R>`(`R apply(T t)`)이다.
- 스트림의 `filter`는 `Predicate`, `map`은 `Function`, `forEach`는 `Consumer`를 받는다.

## 순서
1. 람다를 어떤 인터페이스로 만들지 컴파일러가 먼저 정한다. 람다가 놓인 자리가 기대하는 타입, 즉 대상 타입을 본다.
2. 대상 타입의 추상 메서드 매개변수·반환 타입에 람다 모양이 맞는지 확인한다.
3. 실행 때 스트림이 그 인터페이스 메서드(`longName.test(name)`, `upper.apply(name)`)를 부르면 람다 본문이 실행된다.
- 그래서 예제의 `name -> name.length() > 3`은 `Predicate<String>` 자리에 놓였기 때문에 `Predicate<String>`이 된다. 같은 모양이라도 다른 함수형 인터페이스 자리에 놓이면 그 인터페이스가 된다.

## 주의
- 람다는 바깥 블록의 지역 변수·매개변수 중 final이거나 사실상 final인 것만 쓸 수 있다. 람다 안에서 `z = 99;`처럼 대입하면 "must be final or effectively final" 컴파일 오류가 난다.
- 대상 타입을 정할 수 없는 곳에는 람다를 쓸 수 없다. 메서드 매개변수나 변수 선언처럼 기대하는 함수형 인터페이스가 드러나는 자리에 둔다.

## body-senior

람다식은 동작 자체를 메서드 인자로 넘기는 문법이다. 핵심 설계는 대상 타입 추론이다. 람다 자체에는 고정된 타입이 없고, 놓인 자리의 함수형 인터페이스가 타입을 정한다. 그 덕분에 하나의 표현이 여러 인터페이스에 맞는다.

람다는 로컬·익명 클래스와 달리 새 스코프를 만들지 않아, 바깥 변수를 같은 이름으로 가리는(shadowing) 문제가 없다. 람다가 쓰는 바깥 지역 변수는 final이거나 사실상 final이어야 해서, 그 변수에 값을 다시 넣어 결과를 모으는 코드는 컴파일되지 않는다. 결과는 반환값으로 돌려받는 구조로 바꾸는 편이 낫다.

인터페이스 선택에도 기준이 있다. 매개변수 하나를 받아 boolean을 돌려주는 정도라면 전용 인터페이스를 따로 정의할 가치가 적고 `Predicate<T>`로 충분하다. 반대로 `IntegerMath.operation`처럼 도메인 의미가 이름에 드러나야 하는 동작이라면 직접 선언한 인터페이스가 읽기 쉽다. 제네릭 메서드 `processElements(Iterable<X>, Predicate<X>, Function<X,Y>, Consumer<Y>)`처럼 표준 인터페이스를 조합하면 순회 코드를 한 번만 쓰고 동작만 바꿔 끼울 수 있다.

## example

```java
List<String> names = List.of("kim", "lee", "park");
```

```java
// 길이가 3보다 큰 이름만, 대문자로
Predicate<String> longName = name -> name.length() > 3;
Function<String, String> upper = String::toUpperCase;
```

```java
List<String> result = names.stream()
        .filter(longName)
        .map(upper)
        .toList();   // [PARK]
```

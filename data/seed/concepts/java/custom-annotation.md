---
name: 애너테이션 만들기 (@Retention·@Target)
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-9.html
---

## summary

`@interface`로 나만의 애너테이션 타입을 선언하고, `@Target`으로 붙일 수 있는 위치를, `@Retention`으로 소스·클래스 파일·실행 중 어디까지 남길지를 정한다.

## body

## 핵심
- 애너테이션 타입은 `@interface`로 선언하는 특별한 인터페이스다. 몸체의 메서드 선언 하나가 요소(element) 하나가 된다.
- 요소 메서드는 매개변수·타입 매개변수·throws 절을 가질 수 없고, 반환 타입은 기본형, `String`, `Class`, enum, 애너테이션 타입, 또는 이것들의 1차원 배열만 된다.
- `default`로 요소의 기본값을 줄 수 있다. 기본값이 없는 요소는 애너테이션을 쓸 때 반드시 값을 적어야 한다.
- `@Target`이 없으면 모든 선언 위치에 붙일 수 있고 타입 사용 위치에는 붙일 수 없다. `@Retention`으로 `SOURCE`·`CLASS`·`RUNTIME` 중 하나를 고른다.

## 주의
- 실행 중에 리플렉션으로 읽으려면 `@Retention(RetentionPolicy.RUNTIME)`을 붙인다. `@Retention`이 없으면 `CLASS`로 취급되어 실행 중에 읽힌다는 보장이 없다.
- 요소 값으로 null을 쓸 수 없다. 값이 없음을 나타내려면 빈 문자열이나 빈 배열 `{}` 같은 기본값을 정해 둔다.
- 요소가 하나뿐이면 이름을 보통 `value`로 짓는다. 그래야 `@Audit("주문")`처럼 이름 없이 값만 적을 수 있다.

## summary-beginner

애너테이션은 코드에 붙이는 이름표예요. 직접 이름표를 만들 때는 어디에 붙일 수 있는지(@Target)와 언제까지 남겨 둘지(@Retention)를 함께 정해 줘야 해요.

## summary-junior

`@interface`로 선언하고 요소를 메서드 모양으로 적으며, `default`로 기본값을 준다. `@Target(ElementType.METHOD)`로 위치를, `@Retention(RetentionPolicy.RUNTIME)`으로 실행 중 리플렉션 노출 여부를 정한다.

## summary-senior

애너테이션은 코드에 메타데이터만 붙이고 동작은 읽는 쪽에 맡긴다. 선언과 처리 로직을 분리하는 대신, 보존 정책과 대상 위치를 잘못 정하면 컴파일은 되지만 아무 효과가 없는 표시가 된다.

## body-beginner

택배 상자에 붙이는 "취급 주의" 스티커를 떠올려 보세요. 스티커 자체는 아무 일도 하지 않지만, 배송 기사가 그것을 읽고 조심히 다뤄요. 애너테이션도 코드에 붙이는 스티커라서, 그것을 읽는 프로그램이 있어야 의미가 생겨요.

스티커를 직접 만들 때는 두 가지를 정해요. 하나는 어디에 붙일 수 있는지예요. 메서드에만 붙일지, 클래스에도 붙일지 정해요. 다른 하나는 언제까지 남겨 둘지예요. 컴파일할 때만 볼지, 프로그램이 실행되는 동안에도 읽을 수 있게 할지 정해요.

## 용어
- `@interface`: 새 애너테이션 타입을 만들 때 쓰는 키워드예요.
- 요소(element): 애너테이션에 적는 값 칸이에요. `value()`, `level()`처럼 메서드 모양으로 선언해요.
- 메타 애너테이션: `@Target`, `@Retention`처럼 애너테이션 선언 위에 붙이는 애너테이션이에요.
- 리플렉션: 실행 중인 프로그램이 클래스·메서드 정보를 들여다보는 기능이에요.

## 언제 보게 되나
- 입력값 검증용 애너테이션이나 로그를 남길 메서드를 표시하는 애너테이션을 직접 만드는 코드에서 보게 돼요.

## body-junior

## 핵심
- 요소 선언: `String value();`, `String level() default "INFO";`, `String[] tags() default {};`.
- 요소가 하나도 없으면 마커 애너테이션이라 `@Marker`처럼 괄호 없이 쓴다.
- `@Target`에는 `ElementType` 배열을 준다. 같은 값을 두 번 적으면 컴파일 오류다.

## 순서
1. `@Retention`과 `@Target`을 선언 위에 붙이고 `@interface`로 타입을 만든다.
2. 사용하는 쪽에서 기본값이 없는 요소에는 값을 적는다. 빠뜨리면 컴파일 오류가 나서, 필수 정보가 빠진 애너테이션이 생기지 않는다.
3. 처리하는 쪽은 `RUNTIME`으로 남긴 애너테이션만 리플렉션으로 읽을 수 있다. 그래서 실행 중에 읽을 애너테이션은 선언할 때부터 `RUNTIME`으로 둔다.

## 주의
- `@Retention`을 빼면 `CLASS` 정책이 적용된다. 클래스 파일에는 남지만 실행 중 리플렉션으로 보인다는 보장이 없어서, 읽는 코드가 아무것도 찾지 못할 수 있다.
- 지역 변수 선언에 붙인 애너테이션은 보존 정책과 상관없이 클래스 파일에 남지 않는다.
- 애너테이션 타입에는 `extends`나 타입 매개변수를 쓸 수 없다.

## body-senior

애너테이션 타입은 인터페이스의 한 종류지만 구현하라고 만든 것이 아니라 애너테이션의 리플렉션 표현이 구현하도록 의도된 타입이다. 그래서 요소 타입을 상수로 표현할 수 있는 것으로 제한하고, null을 허용하지 않으며, 상속과 제네릭도 막았다. 표현력을 포기한 대신 컴파일 시점에 값이 확정되는 단순한 메타데이터가 된다.

기본값 처리 방식은 호환성에 영향을 준다. 기본값은 각 애너테이션에 컴파일되어 박히지 않고 애너테이션을 읽는 시점에 적용된다. 그래서 기본값을 바꾸면 값을 명시하지 않은 기존 클래스는 다시 컴파일하지 않아도 새 기본값을 보게 된다. 여러 모듈이 쓰는 애너테이션의 기본값을 바꿀 때는 이 점을 감안하기를 권한다.

보존 정책은 처리 시점을 고르는 일이다. 컴파일러나 도구만 보면 되는 정보는 `SOURCE`, 실행 중 프레임워크가 읽어야 하는 정보는 `RUNTIME`이 맞다. 같은 애너테이션을 한 자리에 여러 번 붙여야 하면 `@Repeatable`과 담는 애너테이션 타입을 함께 선언하는 방법이 있다.

## example

```java
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;

@Retention(RetentionPolicy.RUNTIME)   // 실행 중 리플렉션으로 읽는다
@Target(ElementType.METHOD)           // 메서드에만 붙인다
@interface Audit {
    String value();                   // 기본값 없음 → 쓸 때 반드시 적는다
    String level() default "INFO";
    String[] tags() default {};       // null 대신 빈 배열을 기본값으로
}

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@interface Marker { }                 // 요소가 없는 마커 애너테이션

@Marker
class OrderService {
    @Audit("주문 생성")                // 요소 이름이 value라서 값만 적는다
    void create() { }

    @Audit(value = "주문 취소", level = "WARN", tags = {"order", "cancel"})
    void cancel() { }
}

class AuditReader {
    public static void main(String[] args) throws NoSuchMethodException {
        System.out.println(OrderService.class.isAnnotationPresent(Marker.class)); // true

        for (String name : new String[] {"create", "cancel"}) {
            Method method = OrderService.class.getDeclaredMethod(name);
            Audit audit = method.getAnnotation(Audit.class);
            System.out.println(audit.value() + " / " + audit.level() + " / " + audit.tags().length);
        }
        // 주문 생성 / INFO / 0
        // 주문 취소 / WARN / 2
    }
}
```

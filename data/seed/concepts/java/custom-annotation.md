---
name: 애너테이션 만들기 (@Retention·@Target)
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/specs/jls/se21/html/jls-9.html
prereq: enum 활용
---

## summary

직접 만드는 애너테이션은 `@interface`로 선언하고, 값을 담을 요소를 메서드 모양으로 적는다. 그 위에 `@Target`으로 붙일 수 있는 자리를, `@Retention`으로 소스·클래스 파일·실행 중 어디까지 정보를 남길지를 정한다.

## body

## 핵심
- `@interface Prompt { Level level(); int maxQuestions() default 3; }`처럼 선언하면 `level`, `maxQuestions`가 요소가 된다. `default`가 없는 요소는 붙일 때 반드시 값을 적어야 한다.
- 요소 타입은 기본형, `String`, `Class`, enum, 다른 애너테이션, 그리고 이것들의 1차원 배열로 제한된다. 요소 메서드에는 매개변수나 `throws`를 쓸 수 없다.
- 보존 정책은 `SOURCE`(컴파일 뒤 버림), `CLASS`(클래스 파일까지), `RUNTIME`(실행 중 리플렉션으로 읽기 가능) 셋이다. `@Retention`을 생략하면 `CLASS`로 다룬다.
- 애너테이션은 스스로 아무 일도 하지 않는다. 컴파일러, 도구, 프레임워크, 직접 쓴 리플렉션 코드처럼 읽는 쪽이 있어야 효과가 생긴다.

## 주의
- 실행 중에 읽을 애너테이션에 `@Retention(RetentionPolicy.RUNTIME)`을 빠뜨리면 컴파일은 되지만 읽는 코드가 아무것도 찾지 못한다.
- 요소 값에 `null`을 줄 수 없다. "값 없음"이 필요하면 빈 문자열이나 빈 배열 `{}`을 기본값으로 두는 편이 좋다.

## summary-beginner

애너테이션은 코드에 붙이는 메모 스티커예요. 직접 만들 때는 어디에 붙일 수 있는지(@Target)와 스티커를 언제까지 떼지 않고 둘지(@Retention)를 함께 정해요.

## summary-junior

`@Retention(RUNTIME)`과 `@Target(METHOD)`를 붙인 `@interface`를 선언하고, 요소는 `Level level();`, `int maxQuestions() default 3;`처럼 적는다. 한 자리에 여러 번 붙이려면 `@Repeatable`과 담는 애너테이션을 함께 만들고 `getAnnotationsByType`으로 읽는다.

## summary-senior

애너테이션은 선언(메타데이터)과 처리(동작)를 분리한다. 붙이는 쪽 코드는 깔끔해지지만, 효과가 읽는 쪽에 숨어 있어 보존 정책이나 대상 위치를 잘못 정하면 아무 일도 일어나지 않는 표시가 남는다.

## body-beginner

책에 붙이는 색깔 인덱스 스티커를 떠올려 보세요. 노란 스티커는 "시험에 나옴", 빨간 스티커는 "다시 보기"라고 정해 두면, 나중에 그 스티커만 찾아서 그 쪽을 펼쳐요. 스티커 자체는 책 내용을 바꾸지 않아요. 스티커를 찾아 읽는 사람이 있어야 쓸모가 생겨요.

애너테이션도 코드에 붙이는 스티커예요. 예제의 `@Prompt`는 퀴즈 생성 메서드에 "초급용으로 3문항", "고급용으로 5문항" 같은 정보를 붙여요. 그리고 `PromptReader`가 실행 중에 그 스티커를 찾아 읽어요.

스티커를 직접 만들 때는 두 가지를 정해요.
- 어디에 붙일 수 있나요? `@Target(ElementType.METHOD)`는 "메서드에만"이에요.
- 언제까지 남겨 둘까요? `@Retention(RetentionPolicy.RUNTIME)`은 "프로그램이 실행되는 동안에도 읽을 수 있게"예요. 예제의 `@Draft`는 `SOURCE`라서 컴파일이 끝나면 사라지고, 그래서 실행 중에 찾으면 `false`가 나와요.

## 용어
- **`@interface`**: 새 애너테이션 타입을 만드는 키워드예요.
- **요소**: 애너테이션에 적는 값 칸이에요. `level()`처럼 메서드 모양으로 선언해요.
- **기본값(`default`)**: 값을 적지 않았을 때 대신 쓰는 값이에요.
- **메타 애너테이션**: `@Target`, `@Retention`처럼 애너테이션 선언 위에 붙이는 애너테이션이에요.
- **리플렉션**: 실행 중인 프로그램이 클래스와 메서드의 정보를 들여다보는 기능이에요.
- **enum**: 정해진 값 몇 개만 고를 수 있게 만든 타입이에요. 예제의 `Level`이에요.

## 언제 보게 되나
- 입력값 검사, 권한 확인, 로그 남기기처럼 여러 메서드에 같은 규칙을 표시하는 코드에서 직접 만든 애너테이션을 만나요.
- 프레임워크 애너테이션이 왜 어떤 자리에는 붙지 않는지 궁금할 때 `@Target`을 보면 답이 나와요.

## body-junior

## 예제로 보는 선언 규칙
- `level()`은 기본값이 없어 `@Prompt(level = Level.BEGINNER)`처럼 꼭 적는다. 빠뜨리면 컴파일 오류다.
- `maxQuestions()`는 기본값 3, `tags()`는 빈 배열이 기본값이다. 배열 요소에 값이 하나뿐이면 중괄호 없이 `tags = "설계"`로 쓸 수 있다.
- `@Draft`처럼 요소가 없는 애너테이션은 마커라 부르고 괄호 없이 붙인다.
- 요소가 하나이고 이름이 `value`면 `@Prompts({...})`처럼 이름을 생략할 수 있다.

## 반복해서 붙이기
1. `@Prompt`에 `@Repeatable(Prompts.class)`를 붙인다.
2. 담는 애너테이션 `@Prompts`를 만들고 `Prompt[] value();` 요소를 둔다. 보존 기간은 `@Prompt`보다 짧지 않게, 붙일 수 있는 자리는 `@Prompt`보다 넓지 않게 둔다. 어긋나면 컴파일 오류다.
3. `@Prompt`를 한 메서드에 두 번 붙이면 컴파일러가 `@Prompts`로 감싸 저장한다.
4. 읽을 때는 `getAnnotationsByType(Prompt.class)`를 쓴다. `getAnnotation(Prompt.class)`는 감싸진 경우 `null`을 돌려준다.

## 주의
- `@Target`에 같은 `ElementType`을 두 번 적으면 컴파일 오류다.
- 지역 변수에 붙인 애너테이션은 보존 정책과 상관없이 클래스 파일에 남지 않는다.
- 애너테이션 타입에는 `extends`나 타입 매개변수를 쓸 수 없다. 공통 요소를 물려주는 방식으로 설계할 수 없다는 뜻이다.

## body-senior

## 왜 이렇게 제한했나
애너테이션 요소 타입을 상수로 표현할 수 있는 것으로 묶고 `null`·상속·제네릭을 막은 것은, 애너테이션을 "컴파일 시점에 값이 확정되는 단순한 데이터"로 유지하려는 선택이다. 그래서 클래스 파일에 그대로 기록하고 어떤 도구든 같은 방식으로 읽을 수 있다. 표현력은 낮지만, 복잡한 규칙을 애너테이션 하나에 몰아넣지 못하게 막는 효과도 있다.

## 기본값과 호환성
기본값은 애너테이션을 붙인 클래스에 새겨지지 않고 읽는 시점에 채워진다. 그래서 공용 라이브러리에서 `maxQuestions()`의 기본값을 3에서 4로 바꾸면, 값을 적지 않은 기존 클래스는 다시 컴파일하지 않아도 새 기본값을 보게 된다. 의도한 변경이면 편하지만, 동작이 조용히 바뀌는 셈이라 기본값 변경은 릴리스 노트에 남기기를 권한다.

## 보존 정책 고르기
- 컴파일러나 정적 분석 도구만 보면 되는 표시는 `SOURCE`로 두어 결과물에 흔적을 남기지 않는다.
- 바이트코드 도구가 읽을 표시는 `CLASS`가 맞다.
- 실행 중 프레임워크나 리플렉션 코드가 읽어야 하면 `RUNTIME`이다. 이때 읽는 코드가 어디 있는지 애너테이션 문서 주석에 적어 두면, 붙이는 사람이 효과를 추적하기 쉽다.

## 다른 선택지
설정이 메서드마다 조금씩 다르고 코드를 따라가며 읽혀야 한다면, 애너테이션 대신 설정 객체를 메서드 인자로 넘기는 편이 디버깅하기 쉽다. 같은 규칙을 여러 곳에 선언적으로 붙이는 일이 많을 때 애너테이션이 값을 한다.

## example

```java
import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;

enum Level { BEGINNER, JUNIOR, SENIOR }

@Retention(RetentionPolicy.RUNTIME)            // 실행 중 리플렉션으로 읽을 수 있게
@Target(ElementType.METHOD)                    // 메서드에만
@Repeatable(Prompts.class)                     // 한 메서드에 여러 번 붙일 수 있게
@interface Prompt {
    Level level();                             // 기본값 없음: 붙일 때 꼭 적는다
    int maxQuestions() default 3;
    String[] tags() default {};                // null 대신 빈 배열
}

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface Prompts {                           // 반복된 @Prompt를 담는 그릇
    Prompt[] value();
}

@Retention(RetentionPolicy.SOURCE)             // 컴파일이 끝나면 사라진다
@Target(ElementType.TYPE)
@interface Draft { }                           // 요소 없는 마커

@Draft
class QuizGenerator {
    @Prompt(level = Level.BEGINNER)
    @Prompt(level = Level.SENIOR, maxQuestions = 5, tags = {"설계", "대가"})
    void generate() { }

    void helper() { }                          // 애너테이션 없음
}

class PromptReader {
    public static void main(String[] args) {
        for (Method m : QuizGenerator.class.getDeclaredMethods()) {
            for (Prompt p : m.getAnnotationsByType(Prompt.class)) {
                System.out.println(m.getName() + " " + p.level()
                        + " 최대 " + p.maxQuestions() + "문항, 태그 " + p.tags().length + "개");
            }
        }
        // generate BEGINNER 최대 3문항, 태그 0개
        // generate SENIOR 최대 5문항, 태그 2개
        System.out.println(QuizGenerator.class.isAnnotationPresent(Draft.class)); // false
    }
}
```

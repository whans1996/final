---
name: sealed 클래스와 인터페이스
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/17/language/sealed-classes-and-interfaces.html
prereq: 인터페이스와 다형성
---

## summary

sealed(Java 17)는 클래스나 인터페이스에 "나를 상속·구현할 수 있는 타입은 이것들뿐"이라는 명단을 `permits`로 붙이는 문법이다. 명단 밖의 타입은 상속할 수 없으므로, 컴파일러와 읽는 사람 모두 가능한 하위 타입을 전부 알 수 있다.

## body

## 핵심
- `sealed abstract class StudyMaterial permits ConceptCard, QuizSet, Note`처럼 선언하면 세 클래스만 `StudyMaterial`을 직접 상속할 수 있다.
- 명단에 오른 하위 타입은 `final`(더 상속 불가), `sealed`(다시 명단 지정), `non-sealed`(제한 해제) 중 하나를 반드시 선언한다. record는 원래 final이라 따로 적지 않는다.
- 인터페이스도 같은 방식으로 봉인할 수 있다. 결과 종류, 이벤트 종류처럼 경우의 수가 정해진 모델을 record와 함께 표현하기 좋다.
- 실행 중에는 `Class.isSealed()`와 `getPermittedSubclasses()`로 명단을 확인할 수 있다.

## 주의
- 명단의 하위 타입은 같은 모듈 안에 있어야 하고, 모듈을 쓰지 않는 코드라면 같은 패키지에 있어야 한다.
- 바깥 팀이 하위 타입을 계속 추가해야 하는 확장 지점이라면 봉인하지 않는 편이 맞다.

## summary-beginner

sealed는 "우리 동아리 회원은 이 사람들뿐이에요"라고 명단을 붙여 두는 문법이에요. 명단에 없는 클래스가 상속하려고 하면 자바가 막아요.

## summary-junior

`sealed` 제어자와 `permits` 절로 직접 하위 타입을 정하고, 각 하위 타입은 `final`·`sealed`·`non-sealed` 중 하나를 고른다. 같은 파일에 하위 타입을 모두 두면 `permits`를 생략할 수 있고, 하위 타입은 같은 패키지(모듈을 쓰면 같은 모듈)에 둔다.

## summary-senior

sealed는 상속을 코드 재사용 수단이 아니라 "가능한 경우를 닫는" 모델링 수단으로 쓰게 한다. 닫힌 계층 덕분에 컴파일러가 완전성과 불가능한 형변환을 검사할 수 있지만, 하위 타입의 위치와 추가 방식이 묶인다.

## body-beginner

동아리 출입문에 회원 명단이 붙어 있다고 생각해 보세요. 명단에 이름이 있는 사람만 동아리 이름으로 활동할 수 있어요. 그리고 회원마다 "나는 신입을 받지 않아요", "나는 내 명단을 따로 관리해요", "나는 누구든 받아요" 중 하나를 정해요.

예제의 `StudyMaterial`(학습 자료)이 이런 동아리예요. 명단(`permits`)에는 `ConceptCard`(개념 카드), `QuizSet`(퀴즈 묶음), `Note`(노트) 셋만 있어요.
- `ConceptCard`는 `final`: 더 이상 아래로 상속을 받지 않아요.
- `QuizSet`은 `sealed`: 자기 명단을 따로 두고 `DailyQuiz`만 받아요.
- `Note`는 `non-sealed`: 누구든 상속할 수 있게 열어 줘요. 그래서 명단에 없는 `MemoNote`도 `Note` 아래로 들어올 수 있어요.

명단에 없는 `Hack` 클래스가 `StudyMaterial`을 바로 상속하려고 하면 컴파일 오류가 나요. 그래서 "학습 자료는 이 세 종류 중 하나"라는 사실이 코드로 보장돼요.

## 용어
- **상속**: 기존 클래스의 기능을 물려받아 새 클래스를 만드는 것이에요. `extends`로 써요.
- **`permits`**: 상속을 허락할 클래스 명단을 적는 자리예요.
- **`final`**: 더는 아무도 상속할 수 없다는 표시예요.
- **`non-sealed`**: 명단 제한을 풀어 누구나 다시 상속할 수 있게 하는 표시예요.
- **record**: 값을 담는 클래스를 짧게 만드는 문법이에요. 자동으로 `final`이에요.
- **컴파일 오류**: 실행 전에 자바가 코드를 검사하다 멈추는 오류예요.

## 언제 보게 되나
- 성공·실패 같은 결과 타입이나 이벤트 종류를 sealed 인터페이스와 record 여러 개로 나타낸 코드에서 만나요.
- 패턴 매칭 switch로 하위 타입마다 다르게 처리하는 코드와 함께 볼 수 있어요.

## body-junior

## 선언 순서
1. 부모에 `sealed`를 붙이고 `permits` 뒤에 직접 하위 타입을 적는다. 하위 타입이 모두 같은 소스 파일에 있으면 `permits`를 생략해도 컴파일러가 그 파일 안의 하위 타입으로 명단을 만든다.
2. 각 하위 타입은 부모를 직접 `extends`(인터페이스면 `implements`)한다. 명단에 있는데 상속하지 않으면 컴파일 오류다.
3. 각 하위 타입에 `final`·`sealed`·`non-sealed` 중 하나를 붙인다. 하나도 안 붙이면 컴파일 오류다.

## 예제에서 볼 것
- `ReviewEvent`는 봉인한 인터페이스이고 구현은 record `Scheduled`, `Completed` 둘이다. record는 자동으로 final이라 제어자를 적지 않았다.
- `label` 메서드는 `instanceof` 패턴으로 두 경우를 나눈다. if 연쇄는 컴파일러가 빠진 경우를 검사해 주지 않아 마지막에 예외를 던져 둔다. Java 21 이상이라면 같은 일을 `default` 없는 switch로 쓸 수 있다 (java/pattern-matching-switch 카드).
- `getPermittedSubclasses()`는 `[ConceptCard, QuizSet, Note]`를 돌려준다. `MemoNote`는 `Note`의 하위 타입일 뿐 명단에는 없다.

## 주의
- 하위 타입을 다른 패키지에 흩어 두면, 이름 있는 같은 모듈 안일 때만 컴파일된다.
- `non-sealed` 가지 아래로는 부모가 더 이상 하위 타입을 통제할 수 없다.

## body-senior

## 상속을 닫는 이유
상속은 보통 코드를 물려주려고 쓰지만, sealed는 "이 도메인에 가능한 종류는 이것뿐"이라는 사실을 표현하려고 쓴다. 학습 자료가 세 종류뿐이라는 규칙을 문서가 아니라 타입으로 강제하면, 라이브러리를 쓰는 쪽이 임의의 하위 타입을 만들어 넣는 일을 막을 수 있다. 한편 부모 타입 자체는 공개해 두고 쓸 수 있게 하므로, `final` 클래스처럼 아예 닫는 것과 패키지 접근으로 숨기는 것 사이의 선택지가 생겼다.

## 컴파일러가 얻는 정보
닫힌 계층에서는 컴파일러가 하위 타입 전부를 안다. 그래서 패턴 매칭 switch의 완전성을 검사할 수 있고, 형변환도 더 엄격히 본다. 예를 들어 `ReviewEvent`를 구현하지 않는 일반 클래스 `Plain`(final 아님)으로 `(Plain) event`처럼 형변환하면, 허용된 하위 타입 중 어느 것도 `Plain`이 될 수 없으므로 컴파일 오류가 된다. 봉인하지 않은 인터페이스였다면 `Plain`의 하위 클래스가 그 인터페이스를 구현할 가능성 때문에 허용됐을 형변환이다.

## 가지마다 내리는 선택
- `final`은 그 가지를 완전히 닫는다.
- `sealed`는 한 단계 아래에서 다시 명단을 관리한다. 예제의 `QuizSet`처럼 세부 종류가 정해진 경우에 맞다.
- `non-sealed`는 그 지점부터 확장을 연다. 사용자 정의 노트처럼 바깥 확장이 필요한 가지만 열고 나머지는 닫아 두는 혼합 설계가 가능하지만, 열린 가지 아래에서는 완전성 보장이 약해진다는 점을 감안해야 한다.

## 대가
하위 타입이 같은 모듈이나 패키지에 있어야 하고 부모를 컴파일할 때 모두 보여야 하므로, 플러그인처럼 외부 배포물이 하위 타입을 더하는 구조와는 맞지 않는다. 명단에 하위 타입을 추가하는 것도 그 타입을 다루는 모든 switch에 영향을 주는 변경이므로, 공개 라이브러리라면 호환성 변경으로 다루기를 권한다.

## example

```java
import java.util.Arrays;

// 학습 자료 종류를 닫아 둔다: 이 셋만 StudyMaterial을 직접 상속할 수 있다
sealed abstract class StudyMaterial permits ConceptCard, QuizSet, Note {
    abstract String title();
}

final class ConceptCard extends StudyMaterial {                // final: 여기서 끝
    String title() { return "개념 카드"; }
}

sealed class QuizSet extends StudyMaterial permits DailyQuiz { // sealed: 한 단계 더 명단 관리
    String title() { return "퀴즈 묶음"; }
}

final class DailyQuiz extends QuizSet {
    String title() { return "오늘의 퀴즈"; }
}

non-sealed class Note extends StudyMaterial {                  // non-sealed: 여기부터 열림
    String title() { return "노트"; }
}

class MemoNote extends Note {                                  // Note 아래라 명단 없이 허용
    String title() { return "메모"; }
}

// class Hack extends StudyMaterial { }                        // 컴파일 오류: 명단에 없음

sealed interface ReviewEvent permits Scheduled, Completed { }  // 인터페이스도 봉인한다
record Scheduled(long planId, String date) implements ReviewEvent { }  // record는 자동 final
record Completed(long planId, int score) implements ReviewEvent { }

class SealedDemo {
    static String label(ReviewEvent e) {
        if (e instanceof Scheduled s) return s.planId() + "번 계획: " + s.date() + " 예정";
        if (e instanceof Completed c) return c.planId() + "번 계획: " + c.score() + "점 완료";
        throw new IllegalStateException("알 수 없는 이벤트");   // if 연쇄는 완전성을 검사하지 않는다
    }

    public static void main(String[] args) {
        System.out.println(label(new Scheduled(3, "2026-12-09")));
        System.out.println(label(new Completed(3, 90)));

        System.out.println(StudyMaterial.class.isSealed());     // true
        Object[] names = Arrays.stream(StudyMaterial.class.getPermittedSubclasses())
                .map(Class::getSimpleName)
                .toArray();
        System.out.println(Arrays.toString(names));             // [ConceptCard, QuizSet, Note]
        System.out.println(new MemoNote().title());             // 메모
    }
}
```

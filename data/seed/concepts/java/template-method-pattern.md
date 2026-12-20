---
name: 템플릿 메서드 패턴
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/javase/tutorial/java/IandI/abstract.html
prereq: 객체지향 4대 특성 (캡슐화·상속·추상화·다형성)
---

## summary

템플릿 메서드 패턴은 부모 클래스가 작업의 전체 순서를 정하고, 그중 달라지는 단계만 자식이 채우게 하는 설계다. 흐름은 한 곳에 고정되고 세부 동작만 바뀌므로, 중복된 절차 코드를 없앨 수 있다.

## body

## 핵심
- 추상 클래스에 `final` 메서드로 절차(템플릿)를 쓰고, 달라지는 단계는 `abstract` 메서드로 비워 둔다.
- 자식은 비워진 단계만 구현한다. 절차 자체는 바꿀 수 없다.
- 기본 동작이 있지만 필요하면 바꿀 수 있는 단계는 일반 메서드(훅)로 둔다.
- 상속으로 구현하므로 "흐름은 부모, 세부는 자식"이라는 제어의 역전이 일어난다. 부모가 자식을 부른다.

## 주의
- 상속에 묶이므로 자식은 부모 하나만 고를 수 있다. 단계가 많아지면 클래스 수가 늘어난다.
- 부모가 정한 호출 순서를 자식이 알아야 해서, 부모를 고치면 자식이 영향받는다.
- 흐름을 바꿀 필요가 없고 동작만 바꾸려면 전략 패턴(합성)이 더 유연하다.

## summary-beginner

라면 끓이는 순서는 정해져 있어요. 물 끓이기, 면과 스프 넣기, 기다리기, 먹기. 그런데 어떤 라면을 넣는지만 달라요. 순서는 설명서에 고정해 두고, 달라지는 칸만 채우게 하는 방식이에요.

## summary-junior

부모 추상 클래스의 `final` 메서드가 절차를 고정하고, 달라지는 단계는 추상 메서드로 두어 자식이 구현한다. 공통 흐름(열기→처리→닫기)을 반복 작성하지 않아도 된다. 스프링의 `JdbcTemplate`은 같은 아이디어를 콜백으로 구현한 예다.

## summary-senior

템플릿 메서드는 불변하는 알고리즘 골격을 상속으로 고정한다. 순서를 강제하는 대신 자식과 부모의 결합이 커지므로, 확장 지점을 최소한의 추상 메서드로 줄이고 `final`로 골격을 보호한다. 변형이 많아지면 콜백이나 전략으로 바꾸는 편이 낫다.

## body-beginner

학교 시험 감독을 떠올려 보세요. 순서는 늘 같아요. 문제지를 나눠 주고, 시험을 보게 하고, 답안지를 걷어요. 그런데 "시험 과목"은 날마다 달라요.

이럴 때 "시험 진행 순서"는 규칙으로 고정해 두고, "과목별 문제"만 각 선생님이 채우면 돼요. 순서를 잊거나 뒤바꿀 일이 없어요.

코드에서는 순서를 적어 둔 부모 클래스가 있고, 달라지는 칸만 자식 클래스가 채워요. 순서를 바꿀 수 없게 막아 두면 실수도 줄어요.

## 용어
- **템플릿 메서드**: 작업 순서를 정해 둔 메서드예요.
- **추상 메서드**: 이름만 있고 내용은 자식이 채우는 메서드예요.
- **훅**: 바꿔도 되고 안 바꿔도 되는 선택 단계예요.
- **final**: 자식이 바꾸지 못하게 막는 표시예요.

## 언제 보게 되나
- 파일 읽기, DB 작업처럼 "열기→처리→닫기" 흐름이 반복되는 곳에서 만나요.
- 보고서나 내보내기 기능이 형식(CSV, JSON)만 다를 때 써요.

## body-junior

## 예제로 보는 쓰임
1. `Exporter.export`는 `final`이라 자식이 순서를 못 바꾼다. 순서는 헤더 → 각 행 → 마무리다.
2. `header()`와 `row()`는 추상 메서드다. 형식마다 자식이 다르게 구현한다.
3. `footer()`는 기본으로 빈 문자열을 돌려주는 훅이다. 필요한 자식(`JsonExporter`)만 재정의한다.
4. `CsvExporter`와 `JsonExporter`는 같은 `export`를 호출해도 다른 결과를 낸다. 절차 코드가 한 곳에만 있다.
5. 스프링의 `JdbcTemplate`, `RestClient`처럼 연결·정리는 라이브러리가 하고 내 코드는 콜백만 넘기는 방식도 같은 취지다.

## 주의
- 자식이 부모의 단계를 건너뛰거나 순서를 바꾸게 만들지 않는다. 템플릿 메서드는 `final`로 둔다.
- 생성자 안에서 템플릿을 호출하면 자식 필드가 아직 초기화되지 않았을 수 있다.
- 추상 메서드가 너무 많으면 자식 구현이 부담스러워진다. 5개 안쪽으로 유지한다.

## body-senior

## 제어의 역전
일반 상속에서는 자식이 부모를 부르지만 템플릿 메서드에서는 부모가 자식을 부른다. 프레임워크가 흐름을 소유하고 사용자 코드가 빈칸을 채우는 구조의 기본형이다. 흐름의 규칙(예외 처리, 자원 정리, 로깅)을 한 곳에 보장할 수 있어 누락 버그를 줄인다.

## 상속과 합성의 경계
골격이 정말로 고정돼 있으면 템플릿 메서드가 단순하다. 하지만 변형 축이 둘 이상이면 클래스 조합이 폭발한다. 이때는 변하는 단계를 객체(전략)나 람다(콜백)로 받아 합성하는 편이 낫다. 자바에서는 `JdbcTemplate`처럼 템플릿 클래스에 콜백을 넘기는 형태가 흔하다.

## 계약 설계
부모는 자식이 구현해야 할 단계의 계약(언제 불리는지, 예외를 던져도 되는지, 몇 번 불리는지)을 문서화해야 한다. 훅을 많이 열수록 부모 변경이 자식을 깨뜨릴 위험이 커지므로 열린 지점은 최소로 둔다.

## 피할 것
- 템플릿 메서드를 재정의 가능하게 열어 두는 일.
- 훅에서 부모의 내부 상태를 직접 바꾸게 하는 일.

## diagram

flowchart TD
t[export: final 절차] --> h[header: 자식 구현]
h --> r[row 반복: 자식 구현]
r --> f[footer: 훅]

## practice

- 여러 클래스에 같은 순서의 코드(준비→실행→정리)가 복사돼 있으면 부모 클래스로 올리고 달라지는 단계만 추상 메서드로 뺀다.
- 템플릿 메서드에는 `final`을 붙이고 주석으로 호출 순서를 남긴다.
- 변형이 늘어나면 상속 대신 콜백·전략으로 바꾸는 리팩터링을 검토한다.

## interview

- **Q. 템플릿 메서드 패턴이란 무엇인가요?**
  - 부모가 알고리즘의 순서를 정하고 달라지는 단계만 자식이 구현하게 해서, 흐름은 재사용하고 세부는 확장하는 패턴이다.
- **Q. 전략 패턴과의 차이는 무엇인가요?**
  - 템플릿 메서드는 상속으로 단계를 바꾸고 흐름이 고정된다. 전략은 합성으로 알고리즘 전체를 교체한다.
- **Q. 스프링에서 템플릿 메서드와 비슷한 예는요?**
  - `JdbcTemplate`이 연결과 정리를 맡고, 쿼리와 결과 매핑만 콜백으로 받는 방식이다.

## example

```java
import java.util.List;

abstract class Exporter {
    // 템플릿 메서드: 순서를 고정하고 자식이 바꾸지 못하게 final
    final String export(List<String> items) {
        StringBuilder sb = new StringBuilder(header());
        for (String item : items) {
            sb.append(row(item));
        }
        sb.append(footer());
        return sb.toString();
    }

    abstract String header();           // 자식이 채울 단계
    abstract String row(String item);

    String footer() { return ""; }      // 훅: 기본은 아무것도 안 함
}

class CsvExporter extends Exporter {
    String header() { return "name\n"; }
    String row(String item) { return item + "\n"; }
}

class JsonExporter extends Exporter {
    String header() { return "["; }
    String row(String item) { return "\"" + item + "\","; }
    @Override
    String footer() { return "]"; }
}

class TemplateMethodDemo {
    public static void main(String[] args) {
        List<String> names = List.of("record", "deadlock");
        System.out.print(new CsvExporter().export(names));
        // name
        // record
        // deadlock
        System.out.println(new JsonExporter().export(names));   // ["record","deadlock",]
    }
}
```

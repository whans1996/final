---
name: String과 StringBuilder
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/StringBuilder.html
---

## summary

String은 한 번 만들면 내용이 바뀌지 않는 문자열이고, StringBuilder는 같은 버퍼에 글자를 붙이고 끼우고 지울 수 있는 가변 문자열이다. 여러 조각을 반복해서 이어 붙일 때는 StringBuilder에 모은 뒤 `toString()`으로 String을 한 번 만든다.

## body

## 핵심
- String의 `concat`, `replace`, `toUpperCase` 같은 메서드는 원래 문자열을 고치지 않고 새 String을 돌려준다.
- StringBuilder는 `append`(끝에 붙이기), `insert`(위치에 끼우기), `delete`·`replace`(범위 지우기·바꾸기), `setLength`(길이 자르기)로 같은 객체의 내용을 바꾼다.
- `append`는 자기 자신을 돌려주므로 `sb.append(a).append(',').append(b)`처럼 이어 쓸 수 있다. 숫자·문자·객체 등 어떤 값이든 글자로 바꿔 붙인다.
- 내부 버퍼가 차면 자동으로 늘어난다. 결과 길이를 대략 안다면 `new StringBuilder(64)`처럼 처음 용량을 줄 수 있다.

## 주의
- 반복문 안에서 `result += 조각`을 쓰면 반복마다 새 String이 생긴다. 반복문 밖에 StringBuilder 하나를 두고 `append`하는 편이 좋다.
- StringBuilder는 `equals`를 재정의하지 않아 내용이 같아도 `false`다. 내용 비교는 `compareTo(...) == 0`이나 `"문자열".contentEquals(sb)`로 한다.

## summary-beginner

String은 인쇄해서 코팅한 이름표라 글자를 고칠 수 없고, StringBuilder는 화이트보드라 계속 덧쓰고 지울 수 있어요. 글자를 여러 번 이어 붙일 때는 화이트보드에 다 쓴 뒤 마지막에 한 번 인쇄해요.

## summary-junior

`new StringBuilder(용량)`을 반복문 밖에 만들고 `append`를 이어 부른 뒤 `toString()`으로 꺼낸다. 끝의 구분자는 `setLength(length() - 1)`로 지우고, 구분자가 있는 목록은 `StringJoiner`나 `String.join`이 더 간단하다. 내용 비교는 `equals`가 아니라 `compareTo`·`contentEquals`로 한다.

## summary-senior

String을 불변으로 두어 공유와 캐싱을 안전하게 만든 대가로, 조각을 이어 붙이는 작업은 가변 버퍼인 StringBuilder가 맡는다. StringBuilder는 동기화를 빼서 단일 스레드에서 빠른 대신 스레드 안전하지 않고 값 비교 의미도 갖지 않는다.

## body-beginner

회의실 문에 붙이는 코팅된 이름표를 떠올려 보세요. 글자 하나를 고치려면 새로 인쇄해서 다시 코팅해야 해요. String이 이 이름표와 같아요. `title.concat(" 목록")`을 해도 원래 `title`은 그대로이고, 새 이름표가 하나 더 생겨요.

화이트보드는 달라요. 끝에 글을 덧붙이거나, 중간에 끼워 넣거나, 일부를 지워도 같은 보드를 계속 써요. StringBuilder가 화이트보드예요.

예제의 `csv` 메서드는 틀린 개념 목록으로 표 형식 글을 만들어요. 줄마다 새 이름표를 인쇄하는 대신, 화이트보드(`sb`) 하나에 "트랜잭션,3", "인덱스,1"을 차례로 덧붙이고, 마지막에 남은 줄바꿈 하나를 지운 뒤 `toString()`으로 완성본을 한 번 인쇄해요.

## 용어
- **불변**: 만든 뒤 내용을 바꿀 수 없다는 뜻이에요. String이 그래요.
- **가변**: 만든 뒤에도 내용을 바꿀 수 있다는 뜻이에요. StringBuilder가 그래요.
- **버퍼**: 글자를 모아 두는 내부 저장 공간이에요.
- **용량**: 버퍼가 지금 담을 수 있는 글자 수예요. 넘치면 자동으로 늘어나요.
- **스레드**: 프로그램 안에서 동시에 일하는 작업 흐름이에요.
- **CSV**: 값을 쉼표로 나눠 적은 표 형식 글이에요.

## 언제 보게 되나
- 반복문으로 로그 메시지, CSV 내보내기, 프롬프트 문자열을 조립하는 코드에서 만나요.
- 문자열을 뒤집거나 특정 위치에 글자를 끼워 넣는 코드에서도 볼 수 있어요.

## body-junior

## 예제로 보는 메서드
1. `new StringBuilder(64)`: 처음 용량 64로 시작한다. 인자 없이 만들면 용량 16에서 시작해 필요할 때 늘어난다.
2. `append(w.concept()).append(',').append(w.count())`: 문자열, 문자, 정수를 차례로 붙인다. 정수는 `"3"`처럼 글자로 바뀌어 붙는다.
3. `sb.setLength(sb.length() - 1)`: 길이를 줄여 마지막 글자를 버린다. `deleteCharAt(sb.length() - 1)`도 같은 일을 한다.
4. `tag.insert(1, "learn-")`: 1번 위치 앞에 끼워 넣어 `#learn-java`가 된다. `tag.replace(0, 1, "@")`는 0번 글자를 바꿔 `@learn-java`를 만든다.
5. `a.equals(b)`는 `false`, `a.compareTo(b) == 0`은 `true`(Java 11+), `"record".contentEquals(a)`는 `true`다.
6. `append(nickname)`에서 `nickname`이 null이면 오류 없이 `"null"` 네 글자가 붙는다. 화면용 문자열이라면 null을 먼저 걸러 두는 편이 좋다.

## 순서
1. 반복문 밖에서 StringBuilder를 하나 만든다.
2. 반복문 안에서는 `append`만 한다.
3. 반복이 끝난 뒤 남은 구분자를 정리하고 `toString()`을 한 번 부른다.

## 주의
- 한 식 안에서 `"a" + b + "c"`처럼 연결하는 것은 컴파일러가 효율적으로 처리하므로 굳이 StringBuilder로 바꾸지 않아도 된다. 문제는 반복문에서 String 변수에 계속 `+=`하는 경우다.
- 같은 StringBuilder를 여러 스레드가 함께 고치면 내용이 깨질 수 있다. 이때는 동기화된 StringBuffer를 쓰거나, 스레드마다 따로 만든다.

## body-senior

## 불변 String과 가변 버퍼의 분업
String을 불변으로 만든 덕분에 같은 문자열을 여러 곳이 복사 없이 함께 쓰고, 해시 값을 한 번 계산해 재사용하며, 맵의 키로 넣은 뒤 내용이 바뀔 걱정이 없다. 그 대가로 String만으로 문자열을 조립하면 단계마다 새 객체와 복사가 생긴다. StringBuilder는 이 조립 비용을 맡는 짝이다. 조립하는 동안만 가변 버퍼를 쓰고, 다 만든 결과는 불변 String으로 넘기는 경계가 설계의 핵심이다.

## StringBuffer와의 관계
StringBuilder는 StringBuffer와 같은 API를 가지되 동기화를 뺀 클래스다. 문자열 조립은 대부분 메서드 하나 안에서 끝나 다른 스레드와 공유할 일이 없으므로, 잠금 비용이 없는 StringBuilder를 기본으로 고르기를 권한다. 여러 스레드가 한 버퍼를 함께 써야 하는 드문 구조라면 StringBuffer를 쓰기보다, 각 스레드가 자기 조각을 만든 뒤 마지막에 합치는 구조를 먼저 검토하는 편이 낫다.

## 비교와 키로 쓰기
예제의 `a`와 `b`는 글자가 같은데 `equals`는 `false`, `compareTo`는 0이었다. "같은 객체인가"와 "정렬하면 같은 자리인가"의 답이 갈린 것이다. 이 차이는 컬렉션에 넣을 때 드러난다. `HashSet`에 두 버퍼를 넣으면 둘로 세고, `TreeSet`에 넣으면 하나만 남는다. 넣은 뒤 `append`로 내용을 바꾸면 어느 쪽에서도 다시 찾기 어렵다. 키나 원소가 필요하면 `toString()`으로 만든 String을 쓴다.

## 용량 조정
결과 길이를 대략 알면 처음 용량을 주어 버퍼 재할당과 복사를 줄일 수 있다. 다만 효과는 아주 긴 문자열을 반복해서 만들 때나 측정으로 보일 정도이므로, 근거 없이 큰 값을 넣어 메모리를 낭비하지 않는 편이 좋다.

## example

```java
import java.util.List;
import java.util.StringJoiner;

class ReportBuilder {
    record Wrong(String concept, int count) { }

    static String csv(List<Wrong> rows) {
        StringBuilder sb = new StringBuilder(64);              // 대략 길이를 알면 처음 용량을 준다
        sb.append("개념,틀린 횟수\n");
        for (Wrong w : rows) {
            sb.append(w.concept()).append(',').append(w.count()).append('\n'); // 같은 버퍼에 덧붙인다
        }
        sb.setLength(sb.length() - 1);                          // 마지막 줄바꿈 하나 지우기
        return sb.toString();                                   // 다 만든 뒤 한 번 String으로
    }

    public static void main(String[] args) {
        String title = "오늘의 복습";
        String longer = title.concat(" 목록");                   // String은 그대로, 새 String이 생긴다
        System.out.println(title + " / " + longer);             // 오늘의 복습 / 오늘의 복습 목록

        System.out.println(csv(List.of(new Wrong("트랜잭션", 3), new Wrong("인덱스", 1))));

        StringBuilder tag = new StringBuilder("#java");
        tag.insert(1, "learn-");                                // #learn-java
        tag.replace(0, 1, "@");                                 // @learn-java
        System.out.println(tag);

        StringBuilder a = new StringBuilder("record");
        StringBuilder b = new StringBuilder("record");
        System.out.println(a.equals(b));                        // false: 객체를 비교
        System.out.println(a.compareTo(b) == 0);                // true
        System.out.println("record".contentEquals(a));          // true

        String nickname = null;
        System.out.println(new StringBuilder("작성자: ").append(nickname)); // 작성자: null

        StringJoiner joiner = new StringJoiner(", ", "[", "]"); // 구분자 있는 목록은 이쪽이 간단
        joiner.add("record").add("enum").add("sealed");
        System.out.println(joiner);                             // [record, enum, sealed]
    }
}
```

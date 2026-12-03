---
name: String과 StringBuilder
category: java
difficulty: BEGINNER
reference: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/StringBuilder.html
---

## summary

StringBuilder는 내용을 바꿀 수 있는 문자열 버퍼로, `append`·`insert`로 글자를 붙인 뒤 `toString()`으로 String을 얻는다. 반복문에서 문자열을 여러 번 이어 붙일 때 쓴다.

## body

## 핵심
- String은 만든 뒤 내용을 바꿀 수 없고, StringBuilder는 내용을 바꿀 수 있는 문자 시퀀스다.
- `append`는 항상 끝에 붙이고, `insert(위치, 값)`은 지정한 위치에 끼워 넣는다. 둘 다 숫자·문자·객체 등 어떤 타입이든 문자열로 바꿔 넣는다.
- 다 만든 뒤 `toString()`으로 String을 얻는다.
- StringBuffer와 API가 같지만 동기화를 보장하지 않는다. 한 스레드에서만 쓰면 StringBuilder를 쓰기를 권한다.

## 주의
- 반복문 안에서 `result += s`로 String을 계속 이어 붙이기보다, 반복문 밖에 StringBuilder를 하나 만들고 `append`하는 편이 좋다.
- StringBuilder는 equals를 재정의하지 않는다. 내용이 같은지 보려면 `compareTo`가 0인지 확인하거나 `toString()` 결과끼리 비교한다.
- `append((String) null)`은 오류 대신 `"null"` 네 글자를 붙인다.

## summary-beginner

String은 한 번 쓰면 고칠 수 없는 인쇄된 글자이고, StringBuilder는 글자를 계속 덧붙이고 고칠 수 있는 메모장이에요. 글자를 여러 번 이어 붙일 때는 메모장을 쓰고 마지막에 한 번 인쇄해요.

## summary-junior

`new StringBuilder()`를 만들어 `append`로 끝에 붙이고 `insert(offset, x)`로 중간에 넣은 뒤 `toString()`으로 String을 꺼낸다. 여러 스레드가 함께 쓰면 동기화되는 StringBuffer를 쓴다.

## summary-senior

StringBuilder는 동기화를 빼서 단일 스레드 문자열 조립을 빠르게 하려는 StringBuffer 대체재다. 대신 스레드 안전하지 않고, equals를 재정의하지 않아 자연 순서가 equals와 맞지 않는다.

## body-beginner

종이에 인쇄된 글을 생각해 보세요. 한 글자를 고치려면 새 종이에 처음부터 다시 인쇄해야 해요. String이 이 인쇄된 글과 비슷해요. 반대로 StringBuilder는 화이트보드 같아서, 끝에 글자를 덧붙이거나 중간에 끼워 넣어도 같은 판을 계속 쓸 수 있어요.

그래서 이름 목록을 쉼표로 이어 붙이는 것처럼 글자를 여러 번 붙여야 할 때는 StringBuilder에 모아 두고, 다 끝나면 `toString()`으로 완성된 String을 한 번 만들어요.

## 용어
- 불변(immutable): 만든 뒤에는 내용을 바꿀 수 없다는 뜻이에요. String이 그래요.
- 가변(mutable): 만든 뒤에도 내용을 바꿀 수 있다는 뜻이에요. StringBuilder가 그래요.
- `append`: 끝에 덧붙이는 메서드예요.
- `insert`: 원하는 위치에 끼워 넣는 메서드예요.
- 스레드: 프로그램 안에서 동시에 일하는 작업 흐름이에요.

## 언제 보게 되나
- 반복문으로 문자열을 조립해 로그 메시지, CSV 한 줄, SQL 조각을 만드는 코드에서 보게 돼요.

## body-junior

## 핵심
- 생성자: `new StringBuilder()`는 빈 상태로 용량 16에서 시작하고, `new StringBuilder("abc")`는 그 문자열로 시작한다. `new StringBuilder(용량)`으로 처음 용량을 정할 수도 있다.
- 내용이 용량을 넘으면 내부 버퍼가 자동으로 커진다.
- 내용이 `"start"`일 때 `append("le")`는 `"startle"`, `insert(4, "le")`는 `"starlet"`이 된다. `sb.append(x)`는 `sb.insert(sb.length(), x)`와 효과가 같다.
- 그 밖에 `replace(start, end, str)`, `indexOf(str)`, `reverse()` 같은 편집 메서드가 있다.

## 순서
1. 반복문 밖에서 StringBuilder를 하나 만든다.
2. 반복문 안에서는 `append`만 부른다. 같은 버퍼에 덧붙이므로 반복마다 새 String을 만들지 않는다.
3. 반복이 끝난 뒤 `toString()`을 한 번 불러 결과 String을 얻는다.

## 주의
- `append`는 StringBuilder를 반환하므로 `sb.append(a).append(", ")`처럼 이어 쓸 수 있다.
- `sb1.equals(sb2)`는 내용을 비교하지 않는다. `sb1.compareTo(sb2) == 0`이나 `sb1.toString().equals(sb2.toString())`을 쓴다.
- 여러 스레드가 같은 StringBuilder를 고치면 안전하지 않다. 그런 경우에는 StringBuffer를 쓴다.

## body-senior

StringBuilder는 StringBuffer와 호환되는 API를 가지되 동기화를 보장하지 않도록 만든 클래스다. 문자열 버퍼를 한 스레드에서만 쓰는 자리를 그대로 대체하려는 설계이고, 가능하면 StringBuffer보다 StringBuilder를 쓰기를 권장한다. 대부분의 구현에서 더 빠르기 때문이다. 포기한 것은 스레드 안전성이므로, 여러 스레드가 같은 버퍼를 고쳐야 할 때는 StringBuffer가 대안이다.

비교 규칙도 설계상의 대가다. StringBuilder는 Comparable을 구현해 사전 순으로 비교할 수 있지만 equals는 재정의하지 않았다. 그래서 자연 순서가 equals와 일치하지 않고, StringBuilder를 SortedMap의 키나 SortedSet의 원소로 쓰면 예상과 다르게 동작할 수 있다. 키로 써야 한다면 `toString()`으로 만든 String을 키로 쓰는 편이 안전하다.

용량은 성능 조정 지점이다. 길이가 용량을 넘지 않는 동안에는 새 내부 버퍼를 할당할 필요가 없으므로, 결과 길이를 대략 안다면 `new StringBuilder(용량)`으로 시작할 수 있다.

## example

```java
import java.util.List;

class StringBuilderDemo {
    static String joinNames(List<String> names) {
        StringBuilder sb = new StringBuilder();      // 반복문 밖에서 하나만 만든다
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(names.get(i));                  // 같은 버퍼에 덧붙인다
        }
        return sb.toString();                         // 마지막에 한 번 String으로
    }

    public static void main(String[] args) {
        System.out.println(joinNames(List.of("민지", "준호", "서연"))); // 민지, 준호, 서연

        StringBuilder z = new StringBuilder("start");
        z.append("le");
        System.out.println(z);                        // startle

        StringBuilder w = new StringBuilder("start");
        w.insert(4, "le");
        System.out.println(w);                        // starlet

        // 메서드 체이닝
        String line = new StringBuilder().append("id=").append(7).append(", ok=").append(true).toString();
        System.out.println(line);                     // id=7, ok=true

        // 내용 비교: equals 대신 compareTo 또는 toString
        StringBuilder a = new StringBuilder("abc");
        StringBuilder b = new StringBuilder("abc");
        System.out.println(a.equals(b));              // false
        System.out.println(a.compareTo(b) == 0);      // true
        System.out.println(a.toString().equals(b.toString())); // true
    }
}
```

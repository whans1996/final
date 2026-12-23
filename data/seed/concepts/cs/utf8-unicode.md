---
name: 문자 인코딩 (유니코드·UTF-8)
category: cs
difficulty: BEGINNER
reference: https://www.rfc-editor.org/rfc/rfc3629
ncs: 2001020232_23v5
---

## summary

유니코드는 세상의 글자마다 번호(코드 포인트)를 붙인 표이고, UTF-8은 그 번호를 1~4바이트로 바꿔 저장·전송하는 인코딩이다. 쓰는 쪽과 읽는 쪽의 인코딩이 다르면 글자가 깨진다.

## body

## 핵심
- UTF-8(RFC 3629)은 U+0000부터 U+10FFFF까지의 문자를 1~4옥텟으로 표현한다.
- US-ASCII 문자는 원래 값 그대로 1바이트이므로, ASCII만 담긴 문자열은 그대로 올바른 UTF-8이다.
- 첫 바이트의 비트 모양이 길이를 알려 준다: `0xxxxxxx`(1바이트), `110xxxxx`(2), `1110xxxx`(3), `11110xxx`(4). 이어지는 바이트는 모두 `10xxxxxx`다.
- 한글 음절은 3바이트다. RFC 3629의 예시에서 "한국어" 세 글자는 `ED 95 9C EA B5 AD EC 96 B4` 9바이트다.
- 자바에서는 `getBytes(StandardCharsets.UTF_8)`·`new String(bytes, StandardCharsets.UTF_8)`처럼 charset을 명시하기를 권한다.

## 주의
- MySQL의 `utf8`(utf8mb3)은 3바이트까지만 담아 이모지 같은 4바이트 문자를 저장하지 못한다. 테이블·연결 모두 `utf8mb4`로 맞추기를 권한다.
- 인코딩할 때와 다른 charset으로 디코딩하면 글자가 깨진다. 파일·DB·HTTP 응답(`Content-Type: ...; charset=UTF-8`)의 인코딩을 한 가지로 통일한다.
- 바이트 수와 글자 수는 다르다. DB 컬럼 길이나 입력 제한을 정할 때 어느 단위인지 확인한다.

## summary-beginner

컴퓨터는 글자를 숫자로만 저장해요. 유니코드는 모든 글자에 번호를 붙인 큰 표이고, UTF-8은 그 번호를 바이트로 바꾸는 약속이에요. 영어는 1바이트, 한글은 3바이트를 써요.

## summary-junior

UTF-8은 코드 포인트를 1~4바이트로 인코딩하며 ASCII와 호환된다. 자바에서는 `String.getBytes(StandardCharsets.UTF_8)`와 `new String(bytes, StandardCharsets.UTF_8)`로 charset을 명시해 변환한다.

## summary-senior

UTF-8은 글자마다 길이가 달라지는 대가로 ASCII 호환과 바이트 순서 문제가 없는 형식을 얻었다. 그래서 n번째 글자를 바로 찾을 수 없고, 디코더는 잘못된 바이트열을 반드시 걸러야 한다.

## body-beginner

컴퓨터는 글자를 그대로 저장하지 못하고 숫자로 바꿔 저장해요. 글자와 번호를 짝지은 표를 떠올려 보세요. 보내는 사람과 받는 사람이 같은 표를 써야 글을 제대로 읽을 수 있어요. 서로 다른 표를 쓰면 `ì•ˆë…•` 같은 알 수 없는 글자가 나오는데, 이걸 "글자가 깨졌다"고 해요.

유니코드는 세상의 거의 모든 글자에 번호를 붙인 표예요. UTF-8은 그 번호를 실제 바이트로 바꾸는 방법이에요. 영어 알파벳은 1바이트, 한글은 3바이트, 이모지는 대부분 4바이트처럼 글자마다 쓰는 바이트 수가 달라요.

## 용어
- **인코딩**: 글자를 바이트로 바꾸는 일이에요. 반대로 바이트를 글자로 되돌리는 건 디코딩이에요.
- **코드 포인트**: 유니코드 표에서 글자의 번호예요. `U+AC00`처럼 써요.
- **바이트**: 0~255 사이의 숫자 하나예요. 파일과 네트워크는 모두 바이트로 이뤄져요.
- **charset**: 어떤 인코딩을 쓰는지 가리키는 이름이에요. `UTF-8`이 대표적이에요.

한글이 `???`나 이상한 기호로 보일 때, 이모지를 DB에 저장하다 오류가 날 때 인코딩 문제를 만나게 돼요.

## body-junior

## 순서
1. 자바 `String`의 글자를 `getBytes(StandardCharsets.UTF_8)`로 UTF-8 바이트로 바꾼다.
2. 바이트가 파일·소켓·DB 연결을 지나간다.
3. 받는 쪽이 같은 charset으로 `new String(bytes, StandardCharsets.UTF_8)`처럼 디코딩한다.

## 왜 이 순서인가
바이트에는 "어떤 인코딩으로 만들었는지"가 들어 있지 않다. 그래서 인코딩 정보는 `Content-Type`의 `charset`, DB 컬럼의 문자 집합처럼 바깥에서 함께 전달해야 한다.

## 핵심
- 첫 바이트가 `0`으로 시작하면 1바이트, `110`이면 2바이트, `1110`이면 3바이트, `11110`이면 4바이트 문자다.
- `C0`, `C1`, `F5`~`FF` 값은 UTF-8에 절대 나오지 않는다.
- U+D800~U+DFFF는 UTF-16의 서로게이트 쌍에 예약된 범위라 UTF-8로 인코딩하지 않는다.
- U+FEFF(BOM)는 UTF-8에서 `EF BB BF`이며, 파일 맨 앞에 붙어 있으면 읽는 쪽이 첫 글자로 다뤄 처리에 영향을 줄 수 있다. RFC는 서명으로 쓰인 맨 앞 U+FEFF를 이유 없이 지우지 말고 무시하기를 권한다.

## 주의
- charset 없이 `getBytes()`·`new String(bytes)`를 쓰면 JVM의 기본 charset에 기대게 된다 (JDK 18부터 UTF-8이 기본이지만 설정으로 바뀔 수 있다).
- 한글 3바이트를 기준으로 바이트 단위 길이를 계산해 글자 중간을 자르면 깨진 바이트열이 된다.

## body-senior

UTF-8은 인코딩 단위가 1옥텟이라 바이트 순서(엔디언)를 따질 필요가 없어, BOM이 바이트 순서를 알려 주는 구실은 필요 없다. 이어지는 바이트가 항상 `10`으로 시작하므로 스트림 중간에서 읽기 시작해도 다음 글자의 시작을 찾을 수 있다. 대가는 가변 길이라는 점이다. 글자 수 세기나 n번째 글자 접근에는 앞에서부터 훑는 비용이 든다고 보고 설계한다.

## 위험
- RFC 3629는 디코더가 잘못된 바이트열을 거부해야 한다고 강조한다. `C0 80` 같은 과도하게 긴 표현을 U+0000으로 받아들이면, 문자열 검사(예: 경로 구분자·NUL 필터)를 통과한 뒤 다른 의미로 해석되는 보안 문제가 생긴다.
- 서로게이트 범위를 따로 인코딩한 바이트열도 올바른 UTF-8이 아니다.
- 파일 맨 앞의 BOM은 서명으로 쓰일 수 있지만, 문자열 중간의 U+FEFF는 폭 없는 공백 문자로 다뤄야 한다. 이유 없이 지우는 것도 RFC가 권하지 않는다.

## 고르는 기준
외부 입력은 대체 문자로 조용히 바꾸기보다 `CodingErrorAction.REPORT`로 오류를 내게 해 경계에서 막는 편이 안전하다. 저장소는 4바이트 문자까지 담을 수 있게 처음부터 맞추기를 권한다.

## example

```java
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

public class Utf8Demo {

    public static void main(String[] args) {
        String word = "한국어";
        byte[] utf8 = word.getBytes(StandardCharsets.UTF_8);
        System.out.println(word.length() + "글자, " + utf8.length + "바이트"); // 3글자, 9바이트
        System.out.println(hex(utf8)); // ED 95 9C EA B5 AD EC 96 B4

        System.out.println("A".getBytes(StandardCharsets.UTF_8).length); // 1 (ASCII는 1바이트)

        String emoji = new String(Character.toChars(0x1F600)); // U+1F600 이모지
        System.out.println(emoji.length());                             // 2 (String은 UTF-16 단위)
        System.out.println(emoji.codePointCount(0, emoji.length()));    // 1 (코드 포인트 1개)
        System.out.println(emoji.getBytes(StandardCharsets.UTF_8).length); // 4 → MySQL은 utf8mb4

        // 인코딩과 다른 charset으로 디코딩하면 글자가 깨진다
        String broken = new String(utf8, StandardCharsets.ISO_8859_1);
        System.out.println(broken.equals(word)); // false

        // 잘못된 바이트열(C0 80: 과도하게 긴 표현)은 거부한다
        CharsetDecoder strict = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            strict.decode(ByteBuffer.wrap(new byte[] {(byte) 0xC0, (byte) 0x80}));
        } catch (CharacterCodingException e) {
            System.out.println("거부됨: " + e.getClass().getSimpleName());
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(String.format("%02X", b & 0xFF));
        }
        return sb.toString();
    }
}
```

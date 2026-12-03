---
name: Base64 인코딩
category: cs
difficulty: BEGINNER
reference: https://www.rfc-editor.org/rfc/rfc4648
ncs: 2001020232_23v5
---

## summary

Base64는 바이너리 데이터를 영문자·숫자·`+`·`/` 64개 문자로 바꿔, US-ASCII 데이터만 다루는 환경에도 저장·전송할 수 있게(`store or transfer data`) 하는 인코딩이다. 누구나 되돌릴 수 있으므로 암호화가 아니다.

## body

## 핵심
- RFC 4648의 Base64는 입력을 24비트 묶음(`24-bit groups`, 8비트 3개)으로 만들고, 6비트 묶음(`6-bit groups`) 4개로 나눠 각각을 `A-Z a-z 0-9 + /` 알파벳(`base 64 alphabet`)의 한 문자로 바꾼다. 그래서 3바이트마다 문자 4개가 나오고 마지막까지 항상 4문자 단위를 채우므로(`full encoding quantum is always completed`) 결과가 원본보다 길어진다.
- 마지막 묶음이 3바이트가 안 되면 `=`로 채운다. 예: `"f"` → `Zg==`, `"foobar"` → `Zm9vYmFy`.
- URL·파일 이름에 쓰는 base64url은 `+` 대신 `-`, `/` 대신 `_`를 쓴다. 길이를 가정할 수 없는 일반적인 경우에는 올바른 디코딩에 패딩이 필요하지만(`padding is required to yield correct decoded data`), 데이터 길이를 따로 알 수 있으면 생략할 수 있다(`skipping the padding`).

## 주의
- Base64는 비밀번호 같은 정보를 눈으로 알아보기 어렵게 할 뿐 계산적 기밀성(`computational confidentiality`)은 전혀 주지 않는다. 평문에 엔트로피를 더하지도 않으므로(`adds no entropy`), 비밀은 HTTPS 같은 다른 수단으로 보호하기를 권한다.
- 일반 Base64와 base64url은 서로 다른 형식이다. base64url 데이터는 그에 맞는 URL용 디코더(자바는 `getUrlDecoder()`)로 읽기를 권한다.
- 알파벳 밖 문자는 기본적으로 거부해야 한다. 공백이나 줄바꿈이 섞인 입력을 그냥 받아 주면 검증을 우회하는 통로가 될 수 있다.

## summary-beginner

Base64는 그림·파일 같은 데이터를 글자 64종류만으로 다시 적어서, 글자만 받는 곳에도 보낼 수 있게 해 줘요. 자물쇠가 아니라 번역이라 누구나 원래대로 되돌릴 수 있어요.

## summary-junior

Base64는 3바이트를 4문자로 바꾸고 모자란 부분은 `=`로 채운다. 자바에서는 `Base64.getEncoder().encodeToString()`을, URL용은 `Base64.getUrlEncoder().withoutPadding()`을 쓰기를 권한다.

## summary-senior

Base64는 3바이트를 문자 4개로 늘리는 대가로 바이너리를 US-ASCII만 다루는 환경(`restricted to US-ASCII`)에도 싣는다. 알파벳·패딩·줄바꿈 규칙이 변형마다 달라서, 어느 형식인지를 양쪽이 명시적으로 맞춰야 한다.

## body-beginner

친구에게 사진을 문자 메시지로만 보내야 한다고 생각해 보세요. 사진은 글자가 아니라서 그대로는 못 보내요. 그래서 사진의 데이터를 정해진 64개 글자(대문자, 소문자, 숫자, `+`, `/`)만 써서 길게 받아 적고, 받는 쪽이 같은 규칙으로 다시 사진으로 되돌려요. 이게 Base64예요.

중요한 점은 Base64가 비밀번호 같은 정보를 눈으로 알아보기 어렵게만 할 뿐(`visually hides`), 누구나 되돌릴 수 있어 기밀성(`confidentiality`)은 주지 않는다는 거예요. 그래서 비밀번호(`password`)를 Base64로 바꿔 남에게 보여 주면 비밀번호가 드러난 것과 같아요.

## 용어
- **인코딩**: 정해진 규칙에 따라 데이터를 다른 모양으로 바꾸는 일이에요. 암호화와 달리 열쇠가 없어요.
- **바이너리**: 이미지·파일처럼 글자가 아닌 바이트의 나열이에요.
- **패딩**: 길이를 맞추려고 끝에 붙이는 `=` 문자예요.

`Authorization: Basic` 헤더처럼 뜻을 알 수 없는 글자열이 `=`로 끝나면 Base64인지 먼저 의심해 보기를 권해요.

## body-junior

## 순서
1. 입력을 왼쪽부터(`proceeding from left to right`) 8비트 묶음 3개씩 이어 24비트 입력 묶음(`24-bit input group`)을 만든다.
2. 24비트를 6비트 묶음(`6-bit groups`) 4개로 나누고, 각 값(0~63)에 해당하는 알파벳 표의 문자로 바꾼다.
3. 마지막에 1바이트가 남으면 문자 2개 + `==`, 2바이트가 남으면 문자 3개 + `=`를 붙인다.

## 왜 이 순서인가
인쇄 가능한 문자 하나에 6비트를 담으므로, 8비트 3개인 24비트가 6비트 묶음 4개로 정확히 나뉜다(`integral number of 6-bit groups`).

## 핵심
- `+`·`/`와 `=` 패딩을 쓰는 기본 형식에는 `Base64.getEncoder()`를 쓰기를 권한다.
- `Base64.getUrlEncoder().withoutPadding()`: `-`·`_`를 쓰고 패딩을 뺀다. JWT·URL 쿼리에 쓴다. 길이를 따로 알 수 있으면 패딩을 생략해도 된다는 것이 RFC 4648의 입장이다.
- 구현은 참조하는 명세가 명시적으로 지시하지 않는 한 인코딩 결과에 줄바꿈(`line feeds`)을 넣으면 안 된다(`MUST NOT`). MIME(`Content-Transfer-Encoding`)은 줄 길이(`line length`)를 76자, PEM은 64자로 제한하므로, 그런 명세를 따를 때만 줄바꿈이 들어간다.

## 주의
- 디코딩한 결과를 문자열로 만들 때도 `StandardCharsets.UTF_8`을 명시하는 편이 안전하다.
- "인코딩했으니 안전하다"는 착각은 Base64가 비밀번호를 보호하지 못한다는 사실을 몰라 비밀번호가 드러나는 보안 사고(`security incidents`)로 이어진 적이 있다. 비밀번호를 저장할 때는 Base64 대신 해시 함수를 쓰기를 권한다.

## body-senior

Base 인코딩은 오래된 이유로 US-ASCII 데이터만 허용하는 환경(`restricted to US-ASCII`)에서 데이터를 저장·전송하려고 쓴다. 그래서 US-ASCII 중 65자만 쓰고, 문자 하나에 6비트만 담는 크기 증가를 받아들였다. RFC 4648은 Base 인코딩이 계산적 기밀성(`computational confidentiality`)을 전혀 주지 않는다고 적는다.

## 다른 선택지
- **base64url**: URL·파일 이름에 안전한 문자로 바꾼 변형이다. RFC는 일반 Base64와 같은 것으로 취급하지 말라고 한다.
- **Base32**: 대문자와 숫자 2~7만 써서 대소문자를 구분하지 않는 환경에 맞지만 더 길어진다.
- **Base16(hex)**: 가장 단순하고 패딩이 필요 없지만 크기가 두 배가 된다.

## 위험
- 알파벳 밖 문자를 무시하는 디코더는 같은 데이터에 여러 표현을 허용하게 되고, RFC는 이것이 은닉 채널로 악용될 수 있다고 경고한다. 기본은 거부다.
- 패딩을 쓸 때 남는 의미 없는 비트(`non-significant bits`)는 정보를 흘리거나 문자열 동등 비교(`string equality comparisons`)를 우회하는 데 악용될 수 있다. 인코딩된 문자열을 비교·검증하는 곳에서는 양쪽이 같은 알파벳·패딩 규칙을 쓰는지, 알파벳 밖 문자(`non-alphabet characters`)를 은닉 채널(`covert channel`)이나 버퍼 오버플로 공격(`buffer overflow attacks`)에 쓰이지 않게 거부하는지 먼저 맞추기를 권한다.

## example

```java
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class Base64Demo {

    public static void main(String[] args) {
        Base64.Encoder std = Base64.getEncoder();
        System.out.println(std.encodeToString("f".getBytes(StandardCharsets.UTF_8)));      // Zg==
        System.out.println(std.encodeToString("foobar".getBytes(StandardCharsets.UTF_8))); // Zm9vYmFy

        // 같은 바이트라도 기본형과 base64url은 결과가 다르다
        byte[] raw = {(byte) 0xFB, (byte) 0xFF};
        System.out.println(std.encodeToString(raw));                                     // +/8=
        System.out.println(Base64.getUrlEncoder().withoutPadding().encodeToString(raw)); // -_8

        // Basic 인증 헤더: 누구나 되돌릴 수 있다 (암호화가 아님)
        String header = "Basic " + std.encodeToString("admin:secret".getBytes(StandardCharsets.UTF_8));
        System.out.println(header); // Basic YWRtaW46c2VjcmV0
        byte[] decoded = Base64.getDecoder().decode(header.substring("Basic ".length()));
        System.out.println(new String(decoded, StandardCharsets.UTF_8)); // admin:secret

        // JWT의 헤더 부분은 base64url(패딩 없음)이라 URL 디코더로 읽는다
        String jwtHeader = "eyJhbGciOiJIUzI1NiJ9";
        byte[] json = Base64.getUrlDecoder().decode(jwtHeader);
        System.out.println(new String(json, StandardCharsets.UTF_8)); // {"alg":"HS256"}

        // 알파벳 밖 문자는 거부된다
        try {
            Base64.getDecoder().decode("Zm9v*mFy");
        } catch (IllegalArgumentException e) {
            System.out.println("거부됨: " + e.getMessage());
        }
    }
}
```

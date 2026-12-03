---
name: Base64 인코딩
category: cs
difficulty: BEGINNER
reference: https://www.rfc-editor.org/rfc/rfc4648
ncs: 2001020232_23v5
---

## summary

Base64는 바이너리 데이터를 영문자·숫자·`+`·`/` 64개 문자로 바꿔 텍스트만 다루는 곳에 실어 보내는 인코딩이다. 누구나 되돌릴 수 있으므로 암호화가 아니다.

## body

## 핵심
- RFC 4648의 Base64는 입력을 24비트(3바이트)씩 묶고, 6비트씩 4개로 나눠 `A-Z a-z 0-9 + /` 중 한 문자로 바꾼다. 그래서 결과는 원본보다 약 4/3배 길다.
- 마지막 묶음이 3바이트가 안 되면 `=`로 채운다. 예: `"f"` → `Zg==`, `"foobar"` → `Zm9vYmFy`.
- URL·파일 이름에 쓰는 base64url은 `+` 대신 `-`, `/` 대신 `_`를 쓴다. JWT의 각 부분이 이 형식(패딩 없음)이다.
- 자바는 `java.util.Base64`의 `getEncoder()`·`getUrlEncoder()`·`getDecoder()`를 쓴다.

## 주의
- Base64는 기밀성을 전혀 주지 않는다. HTTP Basic 인증의 `Authorization: Basic ...` 값이나 JWT 페이로드는 누구나 디코딩해 읽을 수 있으므로, 비밀은 HTTPS로 보호하고 토큰에 민감한 정보를 넣지 않는다.
- 일반 Base64와 base64url은 서로 다른 형식이다. JWT를 `getDecoder()`로 읽으면 `-`·`_`에서 실패하니 `getUrlDecoder()`를 쓴다.
- 알파벳 밖 문자는 기본적으로 거부해야 한다. 공백이나 줄바꿈이 섞인 입력을 그냥 받아 주면 검증을 우회하는 통로가 될 수 있다.

## summary-beginner

Base64는 그림·파일 같은 데이터를 글자 64종류만으로 다시 적어서, 글자만 받는 곳에도 보낼 수 있게 해 줘요. 자물쇠가 아니라 번역이라 누구나 원래대로 되돌릴 수 있어요.

## summary-junior

Base64는 3바이트를 4문자로 바꾸고 모자란 부분은 `=`로 채운다. 자바에서는 `Base64.getEncoder().encodeToString()`, URL용은 `Base64.getUrlEncoder().withoutPadding()`을 쓴다.

## summary-senior

Base64는 크기가 약 33% 늘어나는 대가로 바이너리를 텍스트 전용 경로에 안전하게 싣는다. 알파벳·패딩·줄바꿈 규칙이 변형마다 달라서, 어느 형식인지를 양쪽이 명시적으로 맞춰야 한다.

## body-beginner

친구에게 사진을 문자 메시지로만 보내야 한다고 생각해 보세요. 사진은 글자가 아니라서 그대로는 못 보내요. 그래서 사진의 데이터를 정해진 64개 글자(대문자, 소문자, 숫자, `+`, `/`)만 써서 길게 받아 적고, 받는 쪽이 같은 규칙으로 다시 사진으로 되돌려요. 이게 Base64예요.

중요한 점은 이 규칙이 비밀이 아니라는 거예요. 규칙을 아는 사람은 누구나 원래 내용으로 되돌릴 수 있어요. 그래서 비밀번호를 Base64로 바꿔도 숨겨진 게 아니에요.

## 용어
- **인코딩**: 정해진 규칙에 따라 데이터를 다른 모양으로 바꾸는 일이에요. 암호화와 달리 열쇠가 없어요.
- **바이너리**: 이미지·파일처럼 글자로 읽을 수 없는 바이트 데이터예요.
- **패딩**: 길이를 맞추려고 끝에 붙이는 `=` 문자예요.
- **JWT**: 로그인 정보를 담은 토큰으로, 점으로 나뉜 세 부분이 Base64의 한 종류로 적혀 있어요.

로그인 토큰(JWT)을 들여다볼 때, 이미지를 JSON에 넣어 보낼 때, `Authorization: Basic` 헤더를 볼 때 만나게 돼요.

## body-junior

## 순서
1. 입력 바이트를 앞에서부터 3바이트(24비트)씩 묶는다.
2. 24비트를 6비트씩 4조각으로 나누고, 각 값(0~63)을 알파벳 표의 문자로 바꾼다.
3. 마지막에 1바이트가 남으면 문자 2개 + `==`, 2바이트가 남으면 문자 3개 + `=`를 붙인다.

## 왜 이 순서인가
6비트는 정확히 64가지 값을 가지므로 문자 하나에 대응시킬 수 있고, 8과 6의 최소공배수가 24라서 3바이트가 4문자로 딱 떨어진다.

## 핵심
- `Base64.getEncoder()`: `+`·`/`와 `=` 패딩을 쓰는 기본 형식.
- `Base64.getUrlEncoder().withoutPadding()`: `-`·`_`를 쓰고 패딩을 뺀다. JWT·URL 쿼리에 쓴다. 길이를 따로 알 수 있으면 패딩을 생략해도 된다는 것이 RFC 4648의 입장이다.
- RFC 4648은 참조하는 명세가 요구하지 않는 한 줄바꿈을 넣지 않는다고 정한다. MIME 형식처럼 줄 길이를 제한하는 명세는 예외다.

## 주의
- 디코딩한 결과를 문자열로 만들 때도 `StandardCharsets.UTF_8`을 명시하는 편이 안전하다.
- "인코딩했으니 안전하다"는 오해가 흔하다. AI가 만든 코드에서 비밀번호를 Base64로만 바꿔 저장하는 경우가 있는데, 비밀번호는 해시 함수로 저장한다.

## body-senior

Base64의 설계 목표는 데이터를 이해하지 못하는 경로에서도 손상 없이 운반하는 것이다. 그래서 크기 증가를 받아들이고, 안전하게 지나가는 문자만 골랐다. RFC 4648은 이 인코딩이 계산적 기밀성을 전혀 제공하지 않는다고 분명히 적는다.

## 다른 선택지
- **base64url**: URL·파일 이름에 안전한 문자로 바꾼 변형이다. RFC는 일반 Base64와 같은 것으로 취급하지 말라고 한다.
- **Base32**: 대문자와 숫자 2~7만 써서 대소문자를 구분하지 않는 환경에 맞지만 더 길어진다.
- **Base16(hex)**: 가장 단순하고 패딩이 필요 없지만 크기가 두 배가 된다.

## 위험
- 알파벳 밖 문자를 무시하는 디코더는 같은 데이터에 여러 표현을 허용하게 되고, RFC는 이것이 은닉 채널로 악용될 수 있다고 경고한다. 기본은 거부다.
- 패딩·줄바꿈 처리를 양쪽이 다르게 하면 서명 검증처럼 바이트가 정확히 같아야 하는 곳에서 실패한다. 서명은 디코딩한 바이트가 아니라 합의된 인코딩 문자열 기준인지 먼저 확인한다.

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

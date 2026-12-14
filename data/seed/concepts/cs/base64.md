---
name: Base64 인코딩
category: cs
difficulty: BEGINNER
reference: https://www.rfc-editor.org/rfc/rfc4648
ncs: 2001020232_23v5
prereq: 문자 인코딩 (유니코드·UTF-8)
---

## summary

Base64는 바이트 3개를 글자 4개로 옮겨 적어, JSON 문자열·HTTP 헤더·URL처럼 글자만 안전하게 오가는 자리에 이미지나 난수 같은 바이너리를 싣는 표기법이다. 열쇠 없이 누구나 원래 바이트로 되돌릴 수 있어서 보안 수단은 아니다.

## body

## 핵심
- 비트를 6개씩 끊으면 값이 0~63이라 글자 64개짜리 표 하나로 모두 적을 수 있다. 바이트 3개(24비트)가 글자 4개로 딱 떨어지므로, 결과는 원본보다 약 3분의 1 길어진다.
- 입력 길이가 3의 배수가 아니면 끝을 `=`로 채워 4글자 단위를 맞춘다. 바이트가 1개 남으면 `==`, 2개 남으면 `=` 하나가 붙는다. `"VN"`은 `Vk4=`가 된다.
- 표준 표의 `+`·`/`는 URL에서 따로 뜻이 있는 글자다. 그래서 주소·파일 이름에 넣는 변형(base64url)은 그 두 자리에 `-`·`_`를 쓰고, 길이를 따로 알 수 있으면 `=`도 뺀다. JWT의 점으로 나뉜 세 조각이 이 형식이다.

## 주의
- 되돌리는 데 비밀이 필요 없다. 왜이코드의 Access JWT 가운데 조각도 base64url로 풀기만 하면 회원 번호(`sub`)와 역할이 그대로 보인다. 비밀은 HTTPS와 서명·암호화로 지키고, 토큰에는 보여도 되는 값만 넣는다.
- 표준형으로 만든 문자열을 URL용 디코더로 읽거나 그 반대로 읽으면, 문자열에 `+`·`/` 또는 `-`·`_`가 섞여 있는 순간 실패한다. 그런 글자가 없는 값으로 시험하면 통과해서 늦게 발견된다. 주고받는 두 쪽이 같은 변형을 쓰는지 먼저 정한다.
- 엄격한 디코더는 표에 없는 글자(공백·줄바꿈 포함)를 만나면 거부한다. 그런 글자를 건너뛰는 너그러운 디코더를 쓰면 서로 다른 문자열이 같은 바이트로 풀릴 수 있다.

## summary-beginner

Base64는 사진 같은 데이터를 정해진 글자 64가지만으로 다시 받아 적는 방법이에요. 덕분에 글자만 받는 곳에도 실어 보낼 수 있지만, 규칙만 알면 누구나 원래대로 읽을 수 있어서 비밀을 지켜 주지는 않아요.

## summary-junior

바이트 3개를 6비트 4조각으로 나눠 글자 4개로 적고, 모자란 끝은 `=`로 채운다. 자바에서는 용도에 따라 `Base64.getEncoder()`(표준형), `getUrlEncoder()`(URL용), `getMimeEncoder()`(76자마다 줄바꿈)를 골라 쓴다.

## summary-senior

Base64는 크기를 약 33% 늘리는 대가로 텍스트 전용 통로에 바이너리를 통과시킨다. 글자 표·패딩·줄바꿈·잘못된 글자 처리가 변형마다 달라서, 경계마다 어떤 변형인지 정해 두지 않으면 디코딩 실패나 같은 값의 여러 표현이 생긴다.

## body-beginner

택배 회사가 "글자가 적힌 종이"만 받아 준다고 생각해 보세요. 사진을 보내고 싶으면 사진의 점 하나하나를 약속된 글자로 옮겨 적은 종이를 보내고, 받는 사람은 같은 약속표를 보고 사진을 다시 그려요. 이 약속표가 대문자 26개, 소문자 26개, 숫자 10개, `+`, `/`로 된 64칸짜리 표라서 Base64라고 불러요.

이 약속표는 누구나 알고 있어요. 그래서 Base64로 바꾼 글은 잠긴 상자가 아니라 다른 글씨체로 쓴 편지에 가까워요. 비밀번호를 Base64로 바꿔 보여 주면 비밀번호를 그대로 보여 준 것과 같아요.

왜이코드에 로그인하면 `eyJ`로 시작하는 긴 토큰을 받는데, 이것도 Base64 계열이에요. `{"`로 시작하는 JSON을 바꾸면 거의 언제나 `eyJ`로 시작하거든요.

## 용어
- **인코딩**: 정해진 규칙으로 데이터의 모양을 바꾸는 일이에요. 열쇠가 없어서 누구나 되돌릴 수 있어요.
- **바이너리**: 사진·파일처럼 사람이 읽는 글자가 아닌 바이트 묶음이에요.
- **패딩**: 글자 수를 4의 배수로 맞추려고 끝에 붙이는 `=`예요.

설정 파일이나 요청 헤더에서 영문·숫자가 뒤섞이고 `=`로 끝나는 긴 글자를 보면, 먼저 Base64로 풀어 보세요. 생각보다 많은 정보가 그대로 들어 있을 수 있어요.

## body-junior

## 순서
`"VN"`(바이트 `0x56 0x4E`)을 직접 바꿔 보면 규칙이 보인다.
1. 바이트를 비트로 펼친다: `01010110 01001110` (16비트).
2. 앞에서부터 6비트씩 자른다: `010101`, `100100`, `1110`. 마지막 조각이 6비트가 안 되면 뒤에 0을 채워 `111000`으로 만든다.
3. 값 21·36·56을 표에서 찾는다. 0~25는 `A-Z`, 26~51은 `a-z`, 52~61은 `0-9`, 62는 `+`, 63은 `/`라서 `V`·`k`·`4`가 된다.
4. 글자가 3개뿐이므로 `=`를 하나 붙여 `Vk4=`로 끝낸다.

## 자바에서 고르기
- `Base64.getEncoder()`·`getDecoder()`: 표준 표, 패딩 있음, 줄바꿈 없음. 디코더는 표 밖 글자가 있으면 `IllegalArgumentException`을 던진다.
- `Base64.getUrlEncoder().withoutPadding()`: `-`·`_`를 쓰고 `=`를 뺀다. JWT 조각이나 쿼리 파라미터에 넣는 값에 쓴다.
- `Base64.getMimeEncoder()`: 76자마다 `\r\n`을 넣는다. 짝인 `getMimeDecoder()`는 표 밖 글자를 무시한다.

## 주의
- 줄바꿈은 이메일 첨부(MIME, 76자)나 PEM 인증서 파일(64자)처럼 그 형식이 요구할 때만 넣는다. MIME 인코더 결과를 JSON 응답에 담으면 상대가 기본 디코더로 읽다가 실패한다.
- 문자열과 바이트를 오갈 때는 `StandardCharsets.UTF_8`을 명시한다. 한글 닉네임은 글자당 3바이트라 기본 문자셋이 다르면 깨진다.
- 비밀번호를 Base64로 바꿔 저장하지 않는다. 비밀번호는 BCrypt 같은 단방향 해시로 저장한다.

## body-senior

## 설계 관점
64라는 숫자는 6비트에서 나왔고, 표의 글자는 오래된 메일 서버나 터미널처럼 7비트 ASCII만 믿을 수 있는 시스템이 건드리지 않는 글자로 골랐다. 그 대가가 4/3배 크기다. 지금도 쓰이는 이유는 같다. JSON·헤더·URL은 여전히 글자만 안전하게 통과시킨다.

## 다른 선택지
- **Base16(hex)**: 바이트당 2글자라 2배로 커지지만 사람이 눈으로 비교하기 쉽다. 해시값을 로그에 남길 때 어울린다.
- **Base32**: 대소문자를 구분하지 않는 곳에 맞고, 5바이트가 8글자가 되어 1.6배로 커진다. OTP 앱에 입력하는 비밀 키가 이 형식이다.
- **Base64를 쓰지 않기**: 파일 업로드처럼 큰 바이너리는 JSON 안에 Base64로 넣기보다 `multipart/form-data`로 그대로 보내는 편이 크기와 메모리 면에서 낫다.

## 위험
- **같은 값의 여러 표현**: 마지막 글자의 남는 비트는 0이어야 정규형인데, 이것을 확인하지 않는 디코더에서는 `Vg==`와 `Vh==`가 같은 바이트로 풀린다. 자바의 `Base64.getDecoder()`도 둘 다 `V` 한 글자로 푼다. 표 밖 글자를 건너뛰는 디코더도 마찬가지다. 인코딩된 문자열끼리 비교하지 말고 디코딩한 바이트를 비교하거나, 처음부터 정규형만 받는다.
- **숨은 데이터**: 무시되는 글자나 비트에 정보를 끼워 넣으면 검사를 통과한 값에 다른 내용이 실릴 수 있다. 기본은 거부로 둔다.
- **크기**: 디코딩 결과는 입력의 약 4분의 3이다. 요청에서 받은 Base64는 디코딩 전에 길이 상한부터 확인한다.

## example

```java
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class Base64Tour {

    public static void main(String[] args) {
        // 1. 패딩: 2바이트가 남으면 '=' 하나
        String vn = Base64.getEncoder().encodeToString("VN".getBytes(StandardCharsets.UTF_8));
        System.out.println(vn); // Vk4=

        // 2. 같은 바이트, 다른 변형
        byte[] raw = {(byte) 0xFB, (byte) 0xEF, (byte) 0xBE};
        System.out.println(Base64.getEncoder().encodeToString(raw));    // ++++
        System.out.println(Base64.getUrlEncoder().encodeToString(raw)); // ----

        // 3. JWT 가운데 조각처럼: 열쇠 없이 그대로 읽힌다
        String payload = "{\"sub\":\"42\",\"role\":\"USER\"}";
        String part = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        System.out.println(part); // eyJzdWIiOiI0MiIsInJvbGUiOiJVU0VSIn0
        byte[] back = Base64.getUrlDecoder().decode(part);
        System.out.println(new String(back, StandardCharsets.UTF_8)); // {"sub":"42","role":"USER"}

        // 4. 한글은 UTF-8로 명시한다 ("퀴즈" = 6바이트 → 8글자)
        System.out.println(Base64.getEncoder().encodeToString("퀴즈".getBytes(StandardCharsets.UTF_8))); // 7YC07KaI

        // 5. 줄바꿈이 섞이면 기본 디코더는 거부, MIME 디코더는 무시
        String wrapped = "7YC0\r\n7KaI";
        try {
            Base64.getDecoder().decode(wrapped);
        } catch (IllegalArgumentException e) {
            System.out.println("기본 디코더: 거부");
        }
        byte[] lenient = Base64.getMimeDecoder().decode(wrapped);
        System.out.println(new String(lenient, StandardCharsets.UTF_8)); // 퀴즈
    }
}
```

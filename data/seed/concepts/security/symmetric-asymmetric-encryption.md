---
name: 대칭키와 비대칭키 암호화
category: security
difficulty: JUNIOR
reference: https://cheatsheetseries.owasp.org/cheatsheets/Cryptographic_Storage_Cheat_Sheet.html
prereq: 보안 목표와 위협 모델 (기밀성·무결성·가용성)
---

## summary

대칭키 암호화는 잠글 때와 풀 때 같은 비밀 키를 쓰고, 비대칭키 암호화는 공개 키로 잠근 것을 짝이 되는 개인 키로만 풀게 한다. 실제 시스템은 비대칭키로 키를 주고받거나 감싸고, 데이터 본문은 대칭키로 암호화하는 하이브리드 방식을 많이 쓴다.

## body

## 핵심
- 대칭키: 보내는 쪽과 받는 쪽이 같은 키를 나눠 가져야 한다. 저장 데이터 암호화에는 AES를 인증 암호화 모드(GCM 등)로 쓰는 것이 기본이다.
- 비대칭키: 키가 공개 키와 개인 키 한 쌍이다. 공개 키는 누구에게 줘도 되고, 개인 키를 가진 쪽만 복호화할 수 있다. 미리 비밀을 나누지 않아도 된다는 것이 장점이다.
- 하이브리드: 비대칭키로 대칭키를 정하거나 감싸 전달하고, 내용은 대칭키로 암호화한다. 비대칭키의 키 관리 장점과 대칭키의 성능을 함께 얻으려는 설계다.
- 암호화는 되돌릴 수 있다. 비밀번호는 되돌릴 필요가 없으므로 암호화하지 않고 비밀번호 전용 해시로 저장한다(비밀번호 해싱 카드).

## 주의
- 암호 알고리즘을 직접 만들지 않는다. 검증된 라이브러리의 권장 조합을 쓴다.
- 키·IV(초기화 값)는 `SecureRandom` 같은 암호학적으로 안전한 난수로 만든다. `java.util.Random`은 쓰지 않는다.
- 키를 소스 코드에 넣거나 저장소에 커밋하지 않고, 암호화한 데이터와 다른 곳에 둔다.

## summary-beginner

대칭키는 같은 열쇠로 잠그고 여는 자물쇠예요. 비대칭키는 누구나 잠글 수 있게 열린 자물쇠(공개 키)를 나눠 주고, 여는 열쇠(개인 키)는 나만 가지는 방식이에요.

## summary-junior

데이터는 AES-GCM 같은 인증 암호화 모드로 대칭 암호화하고, 키는 `SecureRandom`으로 만들어 데이터와 따로 보관한다. 상대에게 키를 보내야 하면 받는 쪽의 공개 키로 감싸 보내는 하이브리드 방식을 쓴다.

## summary-senior

암호화 설계에서 어려운 부분은 알고리즘 선택보다 키를 안전하게 보관하고 교체하는 일이다. 데이터 키를 키 암호화 키로 감싸는 봉투 암호화로 키 교체 비용을 줄이고, 어느 계층에서 암호화할지는 막으려는 위협에 맞춰 정한다.

## body-beginner

자물쇠 두 종류를 떠올려 볼게요. 첫째는 같은 열쇠로 잠그고 여는 자물쇠예요. 빠르고 간단하지만, 친구에게 상자를 보내려면 열쇠도 따로 안전하게 건네야 해요. 둘째는 친구가 "잠그기만 되는 자물쇠"를 여러 개 나눠 주고, 여는 열쇠는 자기만 가지는 방식이에요. 누구나 상자를 잠가 친구에게 보낼 수 있지만, 열 수 있는 사람은 친구뿐이에요.

실제로는 둘을 섞어 써요. 큰 상자는 빠른 첫째 자물쇠로 잠그고, 그 열쇠만 작은 상자에 넣어 둘째 자물쇠로 잠가 보내요.

## 용어
- **암호화·복호화**: 읽을 수 있는 글을 알아볼 수 없게 바꾸는 것과, 다시 원래대로 되돌리는 것이에요.
- **대칭키**: 암호화와 복호화에 같은 키를 쓰는 방식이에요.
- **공개 키·개인 키**: 비대칭키의 한 쌍이에요. 공개 키는 남에게 줘도 되고, 개인 키는 절대 남에게 주면 안 돼요.
- **하이브리드 암호화**: 키 전달은 비대칭키로, 데이터는 대칭키로 하는 방식이에요.

## 언제 보게 되나
회원 개인정보를 DB에 암호화해 저장하는 코드, `Cipher.getInstance("AES/GCM/NoPadding")` 같은 줄을 볼 때 이 두 방식이 쓰이고 있어요.

## body-junior

## 고르는 기준
- 저장 데이터를 우리 서비스만 풀면 된다: 대칭키(AES, 키 128비트 이상, 가능하면 256비트)를 GCM·CCM 같은 인증 암호화 모드로 쓴다. 인증 모드는 내용이 바뀌었는지도 함께 확인해 준다.
- 상대가 풀어야 하고 미리 나눈 비밀이 없다: 받는 쪽 공개 키로 대칭키를 감싸 보낸다. 이 조합을 표준화한 것이 HPKE(RFC 9180)다.
- RSA를 써야 한다면 2048비트 이상 키와 OAEP 패딩을 쓴다.

## 실행 순서 (AES-GCM)
1. `KeyGenerator`로 AES 키를 만든다(또는 키 저장소에서 꺼낸다).
2. 암호화할 때마다 `SecureRandom`으로 새 IV를 만든다. 같은 키로 IV를 다시 쓰면 GCM의 안전성이 깨진다.
3. `Cipher.init(ENCRYPT_MODE, key, new GCMParameterSpec(128, iv))` 후 `doFinal`로 암호문을 만든다.
4. 복호화할 때 필요하므로 IV를 암호문 앞에 붙여 저장한다. IV는 비밀이 아니다.

## 피할 것
- ECB 모드: 같은 평문 블록이 같은 암호문이 되어 패턴이 드러난다. 매우 특수한 경우가 아니면 쓰지 않는다.
- 암호화 키는 가능하면 키 관리 서비스·비밀 관리 도구에 두고, 설정 파일에 둘 수밖에 없으면 파일 접근 권한을 좁힌다.

## body-senior

## 설계 관점
- 봉투 암호화: 데이터는 데이터 키(DEK)로 암호화하고, DEK는 따로 보관한 키 암호화 키(KEK)로 감싼다. KEK는 키 관리 서비스나 HSM에 둔다. KEK를 바꿀 때 데이터 전체가 아니라 감싼 DEK만 다시 암호화하면 된다.
- 키 교체는 의심되는 유출, 정해 둔 사용 기간 만료, 모드의 사용량 한도(GCM의 IV 고유성 등) 도달, 알고리즘 안전성 변화 때 한다. 가능하면 새 키로 데이터를 다시 암호화한다.

## 다른 선택지와 기준
- 암호화 계층: 애플리케이션, DB(투명 암호화), 파일 시스템, 하드웨어 중 어디서 할지는 위협 모델로 정한다. 디스크 암호화는 장비 도난에는 효과가 있지만, 실행 중인 서버가 원격으로 뚫린 경우는 막지 못한다.
- 가장 좋은 보호는 민감 데이터를 저장하지 않는 것이다. 암호화보다 먼저 저장할 필요가 있는지 따진다.
- 오래 비밀로 지켜야 하는 데이터는 양자 내성 공개 키 방식을 섞는 하이브리드 구성이 권고되고 있다. RSA 기반 키 수립은 단계적 퇴출 일정이 나와 있으므로 새 설계에서는 이전 계획을 같이 세운다.

## 근거 있는 위험
암호화 실패는 OWASP Top 10 2025년 판 A04 범주다. 약한 모드 선택, 재사용한 IV, 코드에 박힌 키처럼 알고리즘이 아닌 사용 방식의 실수가 원인이 된다.

## diagram
sequenceDiagram
participant S as 보내는 쪽
participant R as 받는 쪽
R-->>S: 공개 키 전달
S->>S: 대칭키 생성, 데이터 AES-GCM 암호화
S->>S: 대칭키를 공개 키로 감싸기
S->>R: 감싼 대칭키 + 암호문
R->>R: 개인 키로 대칭키 풀기
R->>R: 대칭키로 데이터 복호화

## practice
- 개인정보 컬럼을 암호화할 때 키는 저장소와 DB 밖(키 관리 서비스·비밀 관리 도구)에 두고, 코드는 키 ID로 꺼내 쓴다.
- `Cipher.getInstance("AES")`처럼 모드를 생략하면 제공자 기본값이 쓰이므로 모드와 패딩을 항상 적는다.
- 토큰·세션 ID·IV는 `SecureRandom`으로 만든다.
- 비밀번호는 암호화하지 않고 비밀번호 해시로 저장한다.

## interview
- **Q. 대칭키와 비대칭키 암호화의 차이는?**
  - 대칭키는 같은 키로 암호화·복호화해서 빠르지만 키를 미리 안전하게 나눠야 한다. 비대칭키는 공개 키로 암호화하고 개인 키로만 풀어 키 전달 문제가 줄어든다. 실제로는 둘을 섞어 비대칭키로 대칭키를 전달하고, 데이터는 성능이 좋은 대칭키로 암호화한다.
- **Q. AES-GCM에서 IV는 어떻게 다루나요?**
  - 암호화마다 안전한 난수로 새로 만들고, 같은 키로 재사용하지 않는다. 비밀이 아니므로 암호문과 함께 저장한다.
- **Q. 비밀번호는 왜 암호화하지 않고 해시하나요?**
  - 서버가 원래 비밀번호를 다시 알아낼 필요가 없기 때문이다. 되돌릴 수 있는 암호화는 키가 새면 모든 비밀번호가 풀린다.

## example

```java
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class AesGcm {

    private static final SecureRandom RANDOM = new SecureRandom();

    public static SecretKey newKey() throws Exception {
        KeyGenerator gen = KeyGenerator.getInstance("AES");
        gen.init(256);
        return gen.generateKey();
    }

    // 결과 = IV(12바이트) + 암호문(인증 태그 포함)
    public static byte[] encrypt(SecretKey key, byte[] plain) throws Exception {
        byte[] iv = new byte[12];
        RANDOM.nextBytes(iv); // 암호화마다 새 IV
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
        byte[] body = cipher.doFinal(plain);
        return ByteBuffer.allocate(iv.length + body.length).put(iv).put(body).array();
    }

    public static byte[] decrypt(SecretKey key, byte[] data) throws Exception {
        ByteBuffer buf = ByteBuffer.wrap(data);
        byte[] iv = new byte[12];
        buf.get(iv);
        byte[] body = new byte[buf.remaining()];
        buf.get(body);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
        return cipher.doFinal(body); // 내용이 바뀌었으면 예외가 난다
    }
}
```

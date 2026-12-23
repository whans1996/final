---
name: 비밀 값 관리 (환경 변수로 키 받기)
category: security
difficulty: JUNIOR
reference: https://docs.spring.io/spring-boot/reference/features/external-config.html
ncs: 2001020611_25v6, 2001020613_25v6
prereq: @Value로 설정 값 주입, 프로파일 (@Profile)
---

## summary

JWT 서명 키나 DB 비밀번호 같은 비밀 값은 저장소에 커밋되는 설정 파일 대신 환경 변수나 저장소 밖 파일로 넘기기를 권한다. 스프링 부트의 외부 설정(externalized configuration)이 그 값을 `@Value`·`@ConfigurationProperties`에 채워 준다.

## body

## 핵심
- 스프링 부트는 여러 설정 소스를 정해진 순서로 읽고, 나중에 고려되는 소스가 앞 소스의 값을 덮어쓴다. 설정 파일(`application.properties`) 뒤에 OS 환경 변수, Java 시스템 속성, 명령줄 인자가 차례로 온다.
- 속성 이름을 환경 변수 이름으로 바꿀 때는 점(`.`)을 밑줄(`_`)로 바꾸고, 대시(`-`)를 지우고, 대문자로 바꾼다. `jwt.secret`은 `JWT_SECRET`이 된다.
- `spring.config.import`로 다른 위치의 설정 파일을 가져올 수 있다. `optional:` 접두어를 붙이면 그 파일이 없어도 애플리케이션이 시작된다.
- 비밀 값은 저장소에 커밋되는 파일에 적지 말고, 실행 환경에서 환경 변수나 `.gitignore`에 넣은 파일로 넘기기를 권한다.

## 주의
- `optional:` 없이 지정한 설정 위치에 파일이 없으면 `ConfigDataLocationNotFoundException`이 나고 애플리케이션이 시작되지 않는다.
- `@Value`에는 속성 이름을 정규형(소문자 kebab-case)으로 쓰는 편이 좋다. `@Value("${demo.itemPrice}")`로 쓰면 `application.properties`의 `demo.item-price` 형태는 찾지 못한다.
- 한 번 커밋한 키는 파일에서 지워도 커밋 기록에 남으므로, 그 키는 새 값으로 바꾸기를 권한다.

## summary-beginner

비밀번호 같은 비밀 값을 코드 파일에 적어 두지 않고, 프로그램을 켤 때 바깥에서 따로 건네주는 방법이에요. 스프링 부트는 환경 변수나 바깥 설정 파일에 적힌 값을 읽어 설정에 채워 넣어요.

## summary-junior

스프링 부트는 `application.properties`, OS 환경 변수, 명령줄 인자 같은 설정 소스를 정해진 순서로 읽고 뒤 소스가 앞 값을 덮어쓴다. `@Value("${jwt.secret}")`는 환경 변수 `JWT_SECRET`으로도 채워진다.

## summary-senior

설정을 코드 밖 여러 소스로 열고 우선순위로 덮어쓰게 해, 같은 애플리케이션 코드를 환경마다 다른 값으로 실행할 수 있게 했다. 대신 어느 소스의 값이 실제로 쓰였는지 따져 봐야 하고, 속성 값 암호화는 기본으로 제공하지 않는다.

## body-beginner

집 설계도에 현관 비밀번호를 적어 두면, 설계도를 본 사람은 누구나 문을 열 수 있어요. 그래서 비밀번호는 설계도와 따로, 입주하는 사람에게만 건네주죠. 코드 저장소가 설계도이고, JWT 서명 키나 DB 비밀번호가 현관 비밀번호예요. 스프링 부트는 프로그램을 켤 때 바깥에서 건네준 값을 읽어 설정에 채워 주는 기능을 갖고 있어요.

## 용어
- **비밀 값(secret)**: 서명 키, DB 비밀번호처럼 다른 사람이 알면 안 되는 설정 값이에요.
- **환경 변수**: 프로그램을 실행하는 운영체제 쪽에서 넘겨주는 `이름=값` 쌍이에요. `JWT_SECRET`처럼 대문자와 밑줄로 써요.
- **`application.properties`**: 스프링 부트가 시작할 때 자동으로 찾아 읽는 설정 파일이에요.
- **외부 설정**: 설정 값을 코드 밖(환경 변수, 바깥 파일, 명령줄)에서 넣는 방식이에요.
- **커밋**: 파일의 현재 상태를 저장소 기록에 남기는 일이에요.

## 언제 보게 되나
AI가 만든 코드에서 `@Value("${jwt.secret}")` 같은 줄을 보면, 그 값이 어디서 오는지 찾아보세요. `application.properties`에 실제 키가 그대로 적혀 있다면 환경 변수 `JWT_SECRET`으로 옮기는 편이 좋아요.

## body-junior

## 핵심
- 설정 소스 우선순위(뒤가 이김)에서 주요 소스만 추리면 기본 속성 → `@PropertySource` → 설정 파일 → OS 환경 변수 → Java 시스템 속성 순이고, 명령줄 인자는 그보다 뒤라 더 강하다.
- 설정 파일끼리는 jar 안의 `application.properties` → jar 안의 프로필별 `application-{profile}.properties` → jar 밖 파일 → jar 밖 프로필별 파일 순으로 고려되어 뒤 파일이 이긴다.
- `@Value("${jwt.secret}")`처럼 정규형 이름으로 쓰면 설정 파일의 `jwt.secret`과 시스템 환경의 `JWT_SECRET`을 모두 찾는다.

## 순서
1. jar에 들어 있는 `application.properties`가 먼저 읽혀 기본값을 깐다.
2. 실행 위치의 설정 파일과 `spring.config.import=optional:file:./secret.properties`로 가져온 파일이 그 위에 얹힌다.
3. 실행 환경의 `JWT_SECRET` 환경 변수가 파일 값을 덮어쓴다.

나중 소스가 덮어쓰는 구조라서, 배포 환경에서 넣는 값이 jar 안에 굳어 있는 값을 이긴다. 그래서 jar에는 비밀이 아닌 기본값만 두고 비밀 값은 마지막 단계에서 넣는 편이 좋다.

## 주의
- `spring.config.location`·`spring.config.additional-location`은 아주 이른 시점에 읽히므로 `application.properties` 안이 아니라 환경 변수, 시스템 속성, 명령줄 인자로 준다.
- 같은 위치에 `.properties`와 YAML 파일이 함께 있으면 `.properties`가 우선한다. 문서는 한 형식만 쓰기를 권한다.

## body-senior

## 설계 의도
외부 설정은 같은 애플리케이션 코드를 여러 환경에서 쓰도록 값을 코드 밖으로 빼고, 소스마다 우선순위를 두어 덮어쓰게 했다. 덕분에 빌드 결과물을 바꾸지 않고 실행 환경에서 키를 넣을 수 있지만, 값이 여러 곳에 흩어지는 대가가 있다.

## 다른 선택지
- 문서는 환경 변수에 값을 두는 방식이 특히 비밀 값에서 단점이 있다고 말한다. 대안으로 Kubernetes `Secrets`나 Docker secrets처럼 볼륨에 파일로 마운트된 값을 `configtree:` 접두어로 읽는 구성 트리(configuration tree)가 있고, 폴더·파일 이름이 속성 이름이 된다.
- 자격 증명을 안전하게 보관해야 하면 Spring Cloud Vault로 HashiCorp Vault에 외부 설정을 둘 수 있다.
- 속성이 여러 개이거나 계층 구조면 `@Value` 대신 `@ConfigurationProperties`로 타입 있는 객체에 묶는 편이 낫다. relaxed binding을 온전히 지원하고 검증도 붙일 수 있다.

## 위험
- 스프링 부트는 속성 값 암호화를 기본으로 지원하지 않는다. 암호화된 값이 필요하면 별도 수단을 골라야 한다.
- `spring.config.additional-location`으로 더한 위치의 속성은 기본 위치의 값을 덮어쓸 수 있다. 어느 파일이 최종 값을 줬는지 확인하기를 권한다.

## example

```properties
# application.properties (저장소에 커밋되는 파일): jwt.secret은 여기 적지 않는다
spring.application.name=demo
# 실행 위치에 secret.properties가 있으면 가져오고, 없어도 시작은 된다 (이 파일은 .gitignore에 넣는다)
spring.config.import=optional:file:./secret.properties
```

```java
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// jwt.secret 값은 secret.properties나 환경 변수 JWT_SECRET에서 온다
@Component
class JwtKeyHolder {
    private final byte[] key;

    JwtKeyHolder(@Value("${jwt.secret}") String secret) {
        if (secret.isBlank()) {
            throw new IllegalStateException("jwt.secret이 비어 있다");
        }
        this.key = secret.getBytes(StandardCharsets.UTF_8);
    }

    byte[] key() {
        return key.clone();
    }
}
```

```bash
# 실행 환경에서 환경 변수로 넘긴다 (jwt.secret ← JWT_SECRET, 파일 값보다 우선)
export JWT_SECRET='여기에-길고-임의로-만든-값'
java -jar demo.jar

# 저장소 밖 파일 위치를 더할 때는 명령줄 인자로 준다
java -jar demo.jar --spring.config.additional-location=optional:file:/etc/demo/secret.properties
```

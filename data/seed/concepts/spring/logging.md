---
name: 로깅 (SLF4J·Logback)
category: spring
difficulty: BEGINNER
reference: https://docs.spring.io/spring-boot/reference/features/logging.html
---

## summary

스프링 부트는 SLF4J 인터페이스와 Logback 구현으로 로그를 남긴다. 로그 레벨(ERROR·WARN·INFO·DEBUG·TRACE)과 패키지별 설정으로 필요한 만큼만 출력한다.

## body

## 핵심
- 보통 `LoggerFactory.getLogger(클래스)`로 로거를 만들고, Lombok을 쓰는 프로젝트는 `@Slf4j`로 대신하기도 한다.
- 문자열 더하기 대신 `{}` 자리 표시자를 쓰기를 권한다. 레벨이 꺼져 있을 때 문자열을 만드는 비용을 줄일 수 있다.
- 예외는 마지막 인자로 넘겨 스택 트레이스가 함께 찍히게 한다.
- `logging.level.패키지=debug`로 패키지별 레벨을 정한다.

## 최신 문법
- Boot 3.4부터 `logging.structured.format.console=ecs`(또는 logstash)로 JSON 구조화 로그를 설정 한 줄로 낸다. 로그 수집 도구에서 필드로 검색할 수 있다.

## 주의
- 로거를 쓰면 시간·레벨·스레드 정보가 붙고 레벨로 출력을 조절할 수 있으니, 서버 코드에서는 `System.out.println` 대신 로거를 쓰기를 권한다.
- 비밀번호, 토큰, API 키, 개인정보는 로그에 남기지 않도록 주의한다.
- 반복문 안 INFO 로그는 로그 양을 크게 늘리므로 피하는 편이 좋다.

## summary-beginner

로그는 프로그램이 쓰는 일기장이에요. 스프링 부트는 처음부터 Logback이라는 일기장을 준비해 두고, 얼마나 자세히 적을지를 레벨로 정하게 해 줘요.

## summary-junior

스타터를 쓰면 Logback이 기본이고, 기본 설정은 콘솔에 ERROR·WARN·INFO만 찍는다. `logging.level.<로거 이름>=<레벨>`로 로거별 레벨을, `logging.file.name`으로 파일 출력을 켠다.

## summary-senior

스프링 부트는 로깅 구현을 열어 두고 `logging.*` 속성을 구현과 독립적으로 만들었다. 덕분에 구현을 바꿔도 설정이 유지되지만, Logback 고유 설정 키 같은 것은 부트가 관리하지 않는다.

## body-beginner

로그는 프로그램이 스스로 쓰는 일기장이라고 생각하면 쉬워요. "몇 시에 누가 로그인했다", "여기서 오류가 났다" 같은 기록이 쌓이면 나중에 문제가 생겼을 때 일기를 거꾸로 읽어 원인을 찾을 수 있어요.

일기를 너무 자세히 쓰면 읽기 힘들고, 너무 대충 쓰면 쓸모가 없어요. 그래서 기록마다 중요도(레벨)를 붙이고, 지금은 어느 중요도 이상만 적을지 설정으로 골라요.

## 용어
- 로그 레벨: 기록의 중요도예요. 높은 순서로 ERROR, WARN, INFO, DEBUG, TRACE가 있어요.
- 로거(Logger): 기록을 남기는 도구예요. 보통 패키지나 클래스 이름으로 구분해요.
- Logback: 스프링 부트 스타터가 기본으로 쓰는 로깅 구현이에요.
- 콘솔: 프로그램을 실행한 터미널 화면이에요. 기본 설정에서는 로그가 여기에만 나와요.

## 언제 보게 되나요
서버를 켜면 터미널에 시간·레벨·메시지가 줄줄이 찍히는 것이 바로 로그예요. AI가 만든 코드에서 `log.info(...)`나 `application.yml`의 `logging.level` 설정을 보면 이 일기장을 쓰고 있는 거예요.

## body-junior

## 핵심
- 스프링 부트는 내부 로깅에 Commons Logging을 쓰고 실제 구현은 열어 둔다. 스타터를 쓰면 Logback이 쓰이고, JUL·Commons Logging·Log4J·SLF4J를 쓰는 라이브러리도 제대로 동작하도록 라우팅이 포함된다.
- 레벨은 `logging.level.<로거 이름>=<레벨>`로 정하고, 루트 로거는 `logging.level.root`로 정한다. 값은 TRACE·DEBUG·INFO·WARN·ERROR·FATAL·OFF 중 하나다.
- 기본으로는 콘솔에만 쓴다. 파일로도 남기려면 `logging.file.name` 또는 `logging.file.path`를 설정한다. 둘 다 있으면 `logging.file.name`만 쓰인다.

## 순서
1. 코드에서 `log.info(...)`처럼 레벨을 골라 로그를 남긴다.
2. 그 로거에 설정한 레벨(`logging.level.<이름>`)보다 낮은 메시지는 걸러진다. 기본 설정에서는 ERROR·WARN·INFO만 통과한다.
3. 통과한 메시지는 콘솔로 나가고, 파일 속성을 설정했다면 파일에도 쓰인다. 파일은 10MB에 도달하면 교체된다.

레벨로 먼저 거르므로 끈 레벨의 메시지는 콘솔에도 파일에도 남지 않는다.

## 주의
- `--debug`로 실행하는 디버그 모드는 내장 컨테이너·Hibernate·스프링 부트 같은 핵심 로거만 자세히 찍는다. 내 애플리케이션 전체가 DEBUG가 되는 것은 아니다.
- Logback에는 FATAL 레벨이 없고 ERROR로 매핑된다.
- 로깅 속성 안의 플레이스홀더는 스프링 부트 문법을 쓴다. Logback을 쓸 때 기본값 구분자는 `:-`가 아니라 `:`이다.

## body-senior

## 설계 의도
로깅 속성을 실제 로깅 인프라와 독립적으로 만든 덕분에 같은 `logging.*` 설정이 Logback·Log4j2·JUL에서 통한다. 그 대가로 `logback.configurationFile` 같은 구현 고유 키는 스프링 부트가 관리하지 않고, 롤링 정책 세부 설정도 Logback·Log4j2가 아니면 직접 구성해야 한다.

## 다른 선택지
- 구조화 로깅: `logging.structured.format.console`(또는 `.file`)을 `ecs`·`gelf`·`logstash`로 두면 JSON으로 찍는다. 이 형식들은 MDC의 키·값을 JSON에 넣고, SLF4J fluent API의 `addKeyValue`로도 값을 더할 수 있다. 필드는 `logging.structured.json.include`·`exclude`·`rename`·`add`로 조정한다.
- 사람이 읽는 텍스트 로그에 MDC 값을 넣으려면 `logging.pattern.level`만 덮어써도 된다.
- 직접 `StructuredLogFormatter`를 구현할 수도 있지만, 제네릭 타입이 `ILoggingEvent`(Logback)나 `LogEvent`(Log4j2)라서 특정 로깅 시스템에 묶인다.

## 위험
- 서블릿 컨테이너나 애플리케이션 서버에 배포하면 JUL로 남긴 로그는 애플리케이션 로그로 라우팅되지 않는다.
- 로그 정리용 셧다운 훅은 war로 배포할 때 자동 등록되지 않고, 컨텍스트 계층이 복잡하면 맞지 않을 수 있다.

## example

```java
@Service
public class LoginService {
    private static final Logger log = LoggerFactory.getLogger(LoginService.class);

    public void login(String email) {
        log.info("로그인 시도 email={}", maskEmail(email));
        try {
            ...
        } catch (Exception e) {
            log.error("로그인 처리 실패 email={}", maskEmail(email), e);  // 예외는 마지막 인자
            throw e;
        }
    }
}
```

```yaml
# application.yml
logging:
  level:
    root: info
    com.vibenote: debug
    org.springframework.security: warn
```

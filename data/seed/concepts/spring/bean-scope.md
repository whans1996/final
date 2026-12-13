---
name: 빈 스코프
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/core/beans/factory-scopes.html
prereq: IoC 컨테이너와 빈
---

## summary

빈 스코프는 빈 인스턴스가 얼마나 오래, 몇 개 존재하는지를 정한다. 기본은 싱글톤이고, 필요하면 prototype·request·session 스코프를 쓴다.

## body

## 핵심
- singleton: 컨테이너당 하나. 대부분의 서비스·매퍼가 여기에 해당한다.
- prototype: 요청할 때마다 새로 만든다. 컨테이너는 만든 뒤 소멸을 관리하지 않는다.
- request·session: 웹 요청·HTTP 세션마다 하나. 요청 추적 ID처럼 요청 단위 정보를 담을 때 쓴다.

## 실무에서
- 대부분은 싱글톤 + 상태 없는(stateless) 빈으로 충분하다. 다른 스코프가 필요해 보이면 먼저 "메서드 파라미터로 넘기면 되지 않나"를 생각한다.
- 싱글톤 빈이 더 짧은 스코프(request·prototype) 빈을 쓰려면 `ObjectProvider`로 꺼내거나 스코프 프록시(`proxyMode`)를 쓴다.

## 주의
- 싱글톤 빈이 prototype 빈을 생성자로 주입받으면 처음 한 번만 만들어진다.
- 싱글톤 빈에 변경 가능한 필드를 두면 요청끼리 값이 섞인다(동시성 문제).

## summary-beginner

빈 스코프는 물건을 모두가 같이 쓰는 공용품으로 둘지, 손님마다 새로 내주는 일회용품으로 둘지 정하는 규칙이에요. 기본은 하나를 모두가 같이 쓰는 싱글톤이에요.

## summary-junior

스코프는 빈 정의 하나로 인스턴스가 몇 개, 얼마 동안 만들어지는지 정한다. singleton은 컨테이너에 하나, prototype은 주입·`getBean()` 요청마다 새로, request·session은 HTTP 요청·세션마다 하나다.

## summary-senior

기본 싱글톤은 인스턴스를 캐시해 공유하므로 상태 없는 빈에 맞는다. 더 짧은 스코프 빈을 긴 스코프에 넣으려면 스코프 프록시라는 간접 계층을 받아들여야 한다.

## body-beginner

카페를 떠올려 보세요. 정수기는 하나를 모든 손님이 같이 써요. 반면 컵은 손님마다 새로 내주고, 손님이 떠나면 치워요. 스프링의 빈도 이렇게 "하나를 모두가 공유할지", "요청마다 새로 만들지"를 정할 수 있고, 이 규칙을 스코프라고 불러요.

## 용어
- 빈: 스프링 컨테이너가 만들어 관리하는 객체예요.
- singleton(싱글톤): 컨테이너 안에 딱 하나만 만들어 모두가 같이 쓰는 방식이에요. 따로 정하지 않으면 이게 기본이에요.
- prototype(프로토타입): 빈을 달라고 할 때마다 새로 만들어 주는 방식이에요.
- request·session: 웹 앱에서 HTTP 요청 하나, 또는 로그인 세션 하나마다 따로 만드는 방식이에요.

## 언제 보게 되나
대부분의 서비스 클래스는 기본값인 싱글톤이라 스코프 설정을 볼 일이 드물어요. 요청마다 다른 값을 담아야 하는 객체를 만들 때 request나 session 스코프를 만나게 돼요. 그때는 "이 객체가 누구와 공유되는가"를 먼저 떠올려 보세요.

## body-junior

## 핵심
- singleton: 컨테이너가 정확히 한 인스턴스를 만들어 싱글톤 캐시에 두고, 이후 모든 요청에 그 객체를 돌려준다.
- prototype: 다른 빈에 주입되거나 `getBean()`으로 요청될 때마다 새 인스턴스를 만든다. 상태가 있는 빈은 prototype, 상태 없는 빈은 singleton이 원칙이다.
- request·session: 요청(또는 세션)마다 인스턴스가 따로 생기고, 그 요청이 끝나거나 세션이 버려지면 함께 버려진다. 다른 요청은 그 상태 변화를 보지 못한다.
- request·session·application·websocket 스코프는 웹용 `ApplicationContext`에서만 쓸 수 있다. 일반 컨테이너에서 쓰면 알 수 없는 스코프라며 `IllegalStateException`이 난다.

## 순서
싱글톤 빈의 의존성은 그 싱글톤이 만들어질 때 한 번만 해석·주입된다.
1. 컨테이너가 싱글톤 빈을 만든다.
2. 그 순간 prototype 의존성을 새로 하나 만들어 넣는다.
3. 이후로는 그 하나만 계속 쓰인다.
그래서 싱글톤에 prototype을 주입해도 매번 새 객체를 받지 못한다. 실행 중에 여러 번 새 인스턴스가 필요하면 메서드 주입(Method Injection)을 쓴다.

## 주의
싱글톤 빈에 session 스코프 빈을 그냥 주입하면 처음 주입된 객체 하나만 계속 쓴다. 스코프 프록시(`<aop:scoped-proxy/>`)로 감싸야 세션마다 맞는 객체로 위임된다.

## body-senior

## 설계 의도
- 싱글톤을 기본으로 두고 캐시해 공유하는 구조는 상태 없는 빈을 전제한다. DAO가 보통 prototype이 아닌 것도 대화 상태를 들고 있지 않기 때문이다.
- 의존성을 생성 시점에 한 번만 주입하는 단순한 모델을 택했다. 그 대가로 짧은 스코프 빈을 긴 스코프에 넣을 때 별도 장치가 필요하다.

## 다른 선택지와 기준
- 스코프 프록시: 대상과 같은 공개 인터페이스를 가진 프록시를 주입하고, 호출 때마다 현재 스코프(요청·세션)에서 진짜 객체를 꺼내 위임한다. 쓰는 쪽은 프록시인 줄 모른다.
- 메서드 주입: 싱글톤이 실행 중 prototype 새 인스턴스를 여러 번 얻어야 할 때 쓴다.
- `HttpServletRequest`·`HttpSession` 같은 객체는 타입 기반 자동 주입으로 바로 받을 수 있다. 이때도 스프링은 보통 프록시를 넣으므로 싱글톤 빈에서도 동작한다.
- 스코프는 확장할 수 있어 `registerScope(..)`나 `CustomScopeConfigurer`로 직접 등록한다. 단, 기존 스코프를 재정의하는 것은 나쁜 관행이고 singleton·prototype은 덮어쓸 수 없다.

## 실제 위험
웹 스코프는 singleton·prototype과 달리 약간의 초기 설정이 필요하다. `DispatcherServlet`·`RequestContextListener`·`RequestContextFilter`가 HTTP 요청을 처리 스레드에 묶어 줘야 호출 체인 아래에서 request·session 빈을 쓸 수 있다. 웹 스코프 빈을 요청 처리 밖(예: 별도 스레드)에서 쓰려 한다면 이 바인딩이 있는지부터 확인한다.

## example

```java
@Component
@RequestScope                        // 요청마다 새 인스턴스, 싱글톤에는 프록시가 주입된다
public class RequestContext {
    private final String traceId = UUID.randomUUID().toString();
    public String traceId() { return traceId; }
}
```

```java
@Service
public class AnalysisService {
    private final RequestContext requestContext;

    public AnalysisService(RequestContext requestContext) {
        this.requestContext = requestContext;
    }

    public void request() {
        log.info("[{}] 분석 요청", requestContext.traceId());
    }
}
```

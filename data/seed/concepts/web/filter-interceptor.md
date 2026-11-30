---
name: 필터와 인터셉터
category: web
difficulty: SENIOR
reference: https://docs.spring.io/spring-framework/reference/web/webmvc/filters.html
---

## summary

서블릿 `Filter`는 나머지 필터 체인과 대상 서블릿 처리의 앞뒤에 공통 로직을 끼워 넣고, spring-web은 CORS·URL 처리 같은 필터를 기본 제공한다. 컨트롤러 단위로 끼어들 일은 인터셉터에 맡기는 편이 구분하기 쉽다.

## body

## 핵심
- 필터는 나머지 필터 체인과 대상 서블릿 처리의 앞과 뒤에서 실행된다.
- 필터: 인코딩, 보안(스프링 시큐리티 필터 체인), 요청 로깅처럼 스프링 MVC 바깥에서도 필요한 일.
- 스프링 부트에서는 `Filter`를 빈으로 선언하면 부트가 등록해 준다.

## 주의
- `FilterRegistrationBean`으로 등록할 때는 `ForwardedHeaderFilter`처럼 비동기·오류 처리에도 걸려야 하는 필터에 `DispatcherType.ASYNC`·`DispatcherType.ERROR`를 `REQUEST`와 함께 넣는다.
- 요청을 감싸 바꾸는 `ForwardedHeaderFilter`는 `RequestContextFilter` 같은 다른 필터보다 앞에 둬야 뒤쪽 처리기가 바뀐 요청을 본다.

## summary-beginner

필터와 인터셉터는 건물 정문 보안 검색대와 각 층 사무실 앞 안내원 같은 거예요. 둘 다 요청이 목적지에 닿기 전에 공통으로 확인할 일을 한곳에서 맡아요.

## summary-junior

스프링 MVC 문서는 CORS 처리용 `CorsFilter`, 경로 끝 슬래시를 다루는 `UrlHandlerFilter` 같은 서블릿 필터를 제공한다. 직접 만들 때는 스프링 빈 수명주기와 묶이는 `GenericFilterBean`이나 요청당 한 번만 도는 `OncePerRequestFilter`를 기반 클래스로 쓴다.

## summary-senior

공통 처리를 필터와 인터셉터 두 층에 나눠 둘 수 있게 해 각 일을 알맞은 단계에 놓게 했지만, 스프링 시큐리티 필터 체인과의 순서를 잘못 잡으면 CORS 같은 처리가 의도대로 돌지 않는다.

## body-beginner

큰 회사 건물을 떠올려 보세요. 정문 보안 검색대는 누가 어느 층에 가든 모든 방문객을 똑같이 확인해요. 반면 층마다 있는 안내원은 "이 사무실에 온 사람"만 보고 필요한 안내를 해 주죠. 필터가 정문 검색대, 인터셉터가 층별 안내원에 가까워요.

둘 다 요청이 컨트롤러에 닿기 전후로 끼어들어 공통 작업을 하게 해 줘요. 다른 출처에서 온 요청을 허용할지 정하는 일(CORS)이나 주소 끝의 `/`를 정리하는 일을 컨트롤러마다 따로 쓰지 않고 한곳에 맡길 수 있어요.

## 용어
- 필터(Filter): 모든 요청이 지나가는 입구에서 일하는 부품이에요.
- 인터셉터(Interceptor): 스프링 MVC 안에서 컨트롤러 호출 앞뒤에 끼어드는 부품이에요.
- 공통 관심사: 여러 기능이 똑같이 필요로 하는 일이에요.

## 언제 보게 되나
스프링 부트 프로젝트에서는 `Filter`를 빈으로 선언만 해도 부트가 등록해 줘요. 그래서 설정 클래스에 필터 빈이 보이면 이 이야기예요. AI 코드에서 공통 처리를 발견하면 필터인지 인터셉터인지부터 확인해 보세요.

## body-junior

## 핵심
- 스프링 MVC는 컨트롤러 애너테이션으로 세밀한 CORS 설정을 지원한다. 다만 스프링 시큐리티와 함께 쓸 때는 내장 `CorsFilter`에 기대고, 이 필터를 시큐리티 필터 체인보다 앞에 두는 것이 권장된다.
- 예전에는 스프링 MVC가 URL 끝 슬래시(`/users/`와 `/users`)를 같은 경로로 매칭했다. 이 기능은 보안상 이유로 6.0에서 deprecated, 7.0에서 제거되었고 `UrlHandlerFilter`가 더 안전한 대안이다.

## 나누는 기준
1. 인증 전에 끝나야 하는 일(CORS 사전 요청 응답 같은 것)은 필터에 두고, 시큐리티 체인보다 앞에 놓는다.
2. 요청 경로를 정리하는 일(끝 슬래시 처리)도 매칭 전에 일어나야 하므로 필터에서 한다.
3. 컨트롤러마다 다르게 다룰 일은 인터셉터 쪽에 두는 편이 찾기 쉽다.

끝 슬래시를 필터에서 먼저 지우는 이유는 URL 기반 인가 판단과 요청 매핑이 서로 다른 경로를 보지 않게 하려는 것이다. CORS를 인터셉터나 컨트롤러에만 두면, 시큐리티가 먼저 막은 요청에는 CORS 헤더가 붙지 않는다.

## 주의
- `UrlHandlerFilter`는 경로 패턴마다 308 리다이렉트(`redirect`)로 돌려보낼지, 요청을 감싸 슬래시 없는 경로로 보이게 할지(`wrapRequest`) 고른다.
- `ShallowEtagHeaderFilter`는 응답 내용의 해시가 `If-None-Match`와 같으면 304를 돌려주지만, 응답은 매번 끝까지 만들므로 대역폭만 아끼고 CPU는 아끼지 못한다.

## body-senior

필터는 나머지 필터 체인과 서블릿 전체를 앞뒤로 감싸므로, 문서는 CORS와 끝 슬래시 처리를 이 층의 필터(`CorsFilter`, `UrlHandlerFilter`)로 제공한다.

### CORS: 어노테이션 대 필터
컨트롤러 애너테이션 방식은 핸들러 단위로 세밀하지만, 스프링 시큐리티가 앞에 있으면 그 설정에 닿기 전에 요청이 처리될 수 있다. 그래서 시큐리티를 쓸 때는 `CorsFilter`를 시큐리티 필터 체인 앞에 두는 쪽이 권장된다.

### 끝 슬래시: 프레임워크 매칭 대 명시적 필터
끝 슬래시를 매칭 단계에서 너그럽게 받아 주던 기능은 보안상 이유로 deprecated를 거쳐 7.0에서 제거됐다. 경로를 하나로 정리하는 일을 `UrlHandlerFilter`라는 명시적 필터로 옮긴 것이다. 경로 패턴별로 리다이렉트할지 요청을 감쌀지 필터 설정에 적으므로, 어떤 경로를 어떻게 바꾸는지가 설정에 드러난다.

### 위험
- 필터 순서를 확인하지 않고 시큐리티와 CORS 설정을 따로 더하면, 사전 요청이 인증에 막히는 문제가 생기기 쉽다.
- 끝 슬래시 매칭에 기대던 앱은 7.0에서 그 기능이 빠지므로, `UrlHandlerFilter`를 둬야 `/home`과 `/home/`을 같은 메서드가 받는다.
- `ShallowEtagHeaderFilter`를 비동기 요청에 쓰면서 `DispatcherType.ASYNC` 매핑을 빼면 마지막 비동기 디스패치까지 ETag 생성을 미루지 못한다.

## example

```java
public class RequestTimeInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        req.setAttribute("start", System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res,
                                Object handler, Exception ex) {
        long ms = System.currentTimeMillis() - (long) req.getAttribute("start");
        log.info("{} {} {}ms", req.getMethod(), req.getRequestURI(), ms);
    }
}
```

```java
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new RequestTimeInterceptor()).addPathPatterns("/api/**");
    }
}
```

---
name: 필터와 인터셉터
category: web
difficulty: SENIOR
reference: https://docs.spring.io/spring-framework/reference/web/webmvc/filters.html
---

## summary

필터는 서블릿 컨테이너 단계에서, 인터셉터는 스프링 MVC 단계에서 요청 앞뒤에 공통 처리를 끼워 넣는다. 둘 다 여러 요청에 공통으로 필요한 일을 한곳에 모은다.

## body

## 핵심
- 요청 흐름: 필터 → DispatcherServlet → 인터셉터 → 컨트롤러.
- 필터: 인코딩, 보안(스프링 시큐리티 필터 체인), 요청 로깅처럼 스프링 MVC 바깥에서도 필요한 일.
- 인터셉터(`HandlerInterceptor`): 어떤 컨트롤러가 호출될지 알 수 있어 핸들러별 처리에 적합하다.

## 주의
- 필터에서 던진 예외는 `@RestControllerAdvice`가 잡지 못한다. 필터 안에서 직접 응답을 써야 한다.
- 인터셉터 `preHandle`이 false를 반환하면 컨트롤러가 실행되지 않는다.

## summary-beginner

필터와 인터셉터는 건물 정문 보안 검색대와 각 층 사무실 앞 안내원 같은 거예요. 둘 다 요청이 목적지에 닿기 전에 공통으로 확인할 일을 한곳에서 맡아요.

## summary-junior

스프링 MVC 문서는 CORS 처리용 `CorsFilter`, 경로 끝 슬래시를 다루는 `UrlHandlerFilter` 같은 서블릿 필터를 제공한다. 컨트롤러 선택 뒤에 할 일은 보통 `HandlerInterceptor`로 나눠 둔다.

## summary-senior

공통 처리를 필터와 인터셉터 두 층에 나눠 둘 수 있게 해 각 일을 알맞은 단계에 놓게 했지만, 스프링 시큐리티 필터 체인과의 순서를 잘못 잡으면 CORS 같은 처리가 의도대로 돌지 않는다.

## body-beginner

큰 회사 건물을 떠올려 보세요. 정문 보안 검색대는 누가 어느 층에 가든 모든 방문객을 똑같이 확인해요. 반면 층마다 있는 안내원은 "이 사무실에 온 사람"만 보고 필요한 안내를 해 주죠. 필터가 정문 검색대, 인터셉터가 층별 안내원에 가까워요.

둘 다 요청이 컨트롤러에 닿기 전후로 끼어들어 공통 작업을 하게 해 줘요. 로그 남기기, 로그인 확인, 다른 출처 요청 허용(CORS) 같은 일을 컨트롤러마다 반복해 쓰지 않고 한곳에 모을 수 있어요.

## 용어
- 필터(Filter): 모든 요청이 지나가는 입구에서 일하는 부품이에요.
- 인터셉터(Interceptor): 스프링 MVC 안에서 컨트롤러 호출 앞뒤에 끼어드는 부품이에요.
- 공통 관심사: 여러 기능이 똑같이 필요로 하는 일이에요. 로그, 인증, 인코딩 같은 것이요.

## 언제 보게 되나
AI가 만든 프로젝트에서 `WebConfig`에 `addInterceptors`가 있거나, 스프링 시큐리티 설정에 필터가 등록된 것을 볼 때 만나요. 어느 쪽에 두었는지 보면 그 처리가 모든 요청에 걸리는지 알 수 있어요.

## body-junior

## 핵심
- 스프링 MVC는 컨트롤러 애너테이션으로 세밀한 CORS 설정을 지원한다. 다만 스프링 시큐리티와 함께 쓸 때는 내장 `CorsFilter`에 기대고, 이 필터를 시큐리티 필터 체인보다 앞에 두는 것이 권장된다.
- 예전에는 스프링 MVC가 URL 끝 슬래시(`/users/`와 `/users`)를 같은 경로로 매칭했다. 이 기능은 보안상 이유로 6.0에서 deprecated, 7.0에서 제거되었고 `UrlHandlerFilter`가 더 안전한 대안이다.

## 나누는 기준
1. 인증 전에 끝나야 하는 일(CORS 사전 요청 응답 같은 것)은 필터에 두고, 시큐리티 체인보다 앞에 놓는다.
2. 요청 경로를 정리하는 일(끝 슬래시 처리)도 매칭 전에 일어나야 하므로 필터에서 한다.
3. 어떤 컨트롤러가 불릴지 알아야 하는 일(핸들러별 로그, 권한 표시 확인)은 인터셉터에 둔다.

순서가 중요한 이유는 앞 단계에서 거절된 요청은 뒤 단계에 도달하지 않기 때문이다. CORS를 인터셉터나 컨트롤러에만 두면, 시큐리티가 먼저 막은 요청에는 CORS 헤더가 붙지 않는다.

## 주의
- 7.0으로 올리면서 끝 슬래시 요청이 갑자기 404가 되면 `UrlHandlerFilter`로 처리한다.
- 필터 안에서 생긴 오류는 컨트롤러용 예외 처리기에 기대지 말고 필터에서 직접 응답을 정하는 편이 안전하다.

## body-senior

공통 처리를 두는 층이 둘이라는 것은 각 일을 "언제 일어나야 하는가"로 배치하라는 뜻이다. 문서가 보여 주는 두 사례가 모두 이 판단을 다룬다.

### CORS: 어노테이션 대 필터
컨트롤러 애너테이션 방식은 핸들러 단위로 세밀하지만, 스프링 시큐리티가 앞에 있으면 그 설정에 닿기 전에 요청이 처리될 수 있다. 그래서 시큐리티를 쓸 때는 `CorsFilter`를 시큐리티 필터 체인 앞에 두는 쪽이 권장된다. 대가는 CORS 정책이 컨트롤러 옆이 아니라 필터 설정에 있어 코드 위치가 멀어진다는 점이다.

### 끝 슬래시: 프레임워크 매칭 대 명시적 필터
끝 슬래시를 매칭 단계에서 너그럽게 받아 주던 기능은 보안상 이유로 deprecated를 거쳐 7.0에서 제거됐다. 경로를 하나로 정리하는 일을 `UrlHandlerFilter`라는 명시적 필터로 옮긴 것이다. 편의 대신 어떤 경로를 어떻게 바꾸는지 드러나게 한 선택이다.

### 위험
- 필터 순서를 확인하지 않고 시큐리티와 CORS 설정을 따로 더하면, 사전 요청이 인증에 막히는 문제가 생기기 쉽다.
- 업그레이드 때 끝 슬래시 의존 클라이언트가 있는지 먼저 찾는다. 프론트엔드와 외부 연동이 `/`로 끝나는 URL을 부르고 있으면 404로 드러난다.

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

---
name: 필터와 인터셉터
category: web
difficulty: SENIOR
reference: https://docs.spring.io/spring-framework/reference/web/webmvc/filters.html
prereq: DispatcherServlet 요청 처리 흐름
---

## summary

서블릿 `Filter`는 나머지 필터 체인과 대상 서블릿 처리의 앞뒤에 공통 로직을 끼워 넣고, spring-web은 CORS·URL 처리 같은 필터를 기본 제공한다. 컨트롤러 단위로 끼어들 일은 인터셉터에 맡기는 편이 구분하기 쉽다.

## body

## 핵심
- 필터(`jakarta.servlet.Filter`)는 서블릿 API의 부품으로, 나머지 필터 체인과 대상 서블릿 처리의 앞과 뒤에서 실행된다. 스프링 MVC에서 그 대상 서블릿은 `DispatcherServlet`이다.
- 인터셉터(`HandlerInterceptor`)는 `DispatcherServlet` 안에서 컨트롤러 호출 앞뒤에 끼어든다. 메서드는 `preHandle`·`postHandle`·`afterCompletion` 세 개다.
- 요청은 필터 → `DispatcherServlet` → `preHandle` → 컨트롤러 → `postHandle` → `afterCompletion` 순서로 지나간다.
- 스프링 부트에서는 `Filter`를 빈으로 선언하면 부트가 등록해 준다. 인터셉터는 보통 `WebMvcConfigurer.addInterceptors`에서 경로 패턴과 함께 등록한다.

## 주의
- 필터는 나머지 필터 체인과 대상 서블릿 처리의 앞뒤를 감싸므로, 요청을 막을 때가 아니면 `chain.doFilter(request, response)`를 부르는 편이 좋다.
- `preHandle`이 `false`를 돌려주면 컨트롤러가 불리지 않는다. 막을 때는 상태 코드 같은 응답을 직접 써 주는 편이 좋다.
- 스프링 시큐리티와 함께 CORS를 다룰 때는 인터셉터 대신 내장 `CorsFilter`를 시큐리티 필터 체인보다 앞에 둔다.

## summary-beginner

필터와 인터셉터는 건물 정문 보안 검색대와 각 층 사무실 앞 안내원 같은 거예요. 둘 다 요청이 목적지에 닿기 전에 공통으로 확인할 일을 한곳에서 맡아요.

## summary-junior

필터는 `OncePerRequestFilter`의 `doFilterInternal`에서 `chain.doFilter` 앞뒤로, 인터셉터는 `HandlerInterceptor`의 `preHandle`·`postHandle`·`afterCompletion`으로 끼어든다. 요청은 필터 → `DispatcherServlet` → 인터셉터 → 컨트롤러 순서로 들어간다.

## summary-senior

필터는 서블릿 전체를 감싸 `DispatcherServlet`보다 앞에서 요청을 다루지만 아직 어느 핸들러가 처리할지 모르고, 인터셉터는 핸들러가 정해진 뒤 `DispatcherServlet` 안에서 돈다. 그래서 일마다 층과 필터 순서를 함께 정해야 한다.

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
- 필터를 직접 만들 때는 스프링 빈 수명주기와 묶이는 `GenericFilterBean`이나, REQUEST 디스패치에서 한 번만 실행되고 FORWARD 디스패치는 건너뛰는 `OncePerRequestFilter`를 상속한다. `doFilterInternal` 안의 `chain.doFilter(req, res)` 줄이 '앞'과 '뒤'의 경계다.
- 인터셉터는 `HandlerInterceptor`를 구현하고 `addInterceptors`에서 `addPathPatterns("/api/**")`처럼 걸 경로를 고른다. 세 메서드에는 처리할 핸들러가 `handler` 인자로 들어온다.

## 순서
1. 필터들이 차례로 `chain.doFilter` 앞부분을 실행한다.
2. 마지막 필터 다음에 `DispatcherServlet`이 요청을 받아 처리할 컨트롤러 메서드를 찾는다.
3. 인터셉터의 `preHandle`이 실행된다. `true`면 계속하고 `false`면 여기서 멈춘다.
4. 컨트롤러 메서드가 실행된다.
5. 컨트롤러가 예외 없이 끝나면 `postHandle`이 실행된다.
6. 요청 처리가 모두 끝나면 `afterCompletion`이 실행된다. 단, 그 인터셉터의 `preHandle`이 `true`를 돌려준 경우에만 불린다. 예외가 났다면 `ex` 인자로 받는다.
7. 필터들이 `chain.doFilter` 다음 줄(뒷부분)을 안쪽 필터부터 차례로 실행한다.

## 왜 이 순서인가
필터는 서블릿 바깥에 있어서 아직 어느 컨트롤러가 처리할지 모른다. 인터셉터는 `DispatcherServlet`이 핸들러를 고른 뒤에 불리므로 경로 패턴별로 걸 수 있다. 그래서 요청·응답 내용을 다루는 일이나 모든 요청에 걸 일, 보안처럼 일찍 적용해야 하는 일은 필터에, 핸들러와 엮인 세밀한 전처리는 인터셉터에 두는 편이 좋다.

## 주의
- 걸린 시간처럼 앞뒤를 잇는 값은 예제처럼 `preHandle`에서 요청 속성에 넣고 `afterCompletion`에서 꺼내는 편이 안전하다. `postHandle`은 컨트롤러가 정상 종료했을 때만 불린다.
- 부트에서 `FilterRegistrationBean`으로 등록한 필터가 비동기·오류 처리에도 걸려야 하면 `DispatcherType.ASYNC`·`ERROR`를 `REQUEST`와 함께 넣는다.

## body-senior

## 설계 의도
서블릿 필터는 나머지 필터 체인과 서블릿 전체를 앞뒤로 감싸는 가장 바깥 층이라, 핸들러 정보 없이 모든 요청을 한곳에서 다룬다. 인터셉터는 핸들러가 정해진 뒤에 돌지만 `DispatcherServlet`을 거친 요청만 본다. 두 층을 나눈 덕분에 일마다 필요한 정보와 범위에 맞는 위치를 고를 수 있다.

## 다른 선택지
- **필터 대 인터셉터**: 필터는 뒤로 넘기는 요청·응답 객체를 바꿔 끼울 수 있어, 멀티파트·GZIP 압축처럼 요청·응답 내용 자체를 다루는 일에 맞는다.
- CORS: 스프링 MVC는 컨트롤러 애너테이션으로 세밀한 CORS 설정을 지원하지만, 스프링 시큐리티와 함께 쓸 때 문서는 시큐리티 필터 체인보다 앞에 둔 내장 `CorsFilter`에 기대라고 권한다.
- 끝 슬래시: 스프링 MVC의 끝 슬래시 매칭은 보안상 이유로 6.0에서 deprecated, 7.0에서 제거되었다. 대신 `UrlHandlerFilter`가 필터 층에서 끝 슬래시를 지워, URL 기반 인가 판단과 요청 매핑이 같은 경로를 보게 한다.
- 기반 클래스: `OncePerRequestFilter`는 ASYNC·ERROR 디스패치에 관여할지도 정할 수 있어, 한 요청에 여러 디스패치가 생기는 경우에 고르기 좋다.

## 위험
- 요청을 감싸 바꾸는 `ForwardedHeaderFilter`는 `RequestContextFilter` 같은 다른 필터보다 앞에 둬야 뒤쪽 처리기가 바뀐 요청을 본다. 순서가 어긋나면 뒤쪽이 프록시를 거치기 전 요청 정보를 보지 못한다.
- `ShallowEtagHeaderFilter`는 응답을 매번 끝까지 만들므로 대역폭만 아끼고 CPU는 아끼지 못한다.
- 인터셉터는 컨트롤러 경로 매칭과 어긋날 수 있어 보안 계층으로는 맞지 않다. 문서는 스프링 시큐리티나 서블릿 필터 체인으로 가능한 한 일찍 적용하라고 권한다.
- `@ResponseBody`·`ResponseEntity` 메서드는 `postHandle` 전에 응답이 이미 쓰여 커밋되므로 `postHandle`에서 헤더를 바꿀 수 없다.

## diagram
flowchart LR
A[요청] --> B[필터]
B --> C[DispatcherServlet]
C --> D[인터셉터 preHandle]
D --> E[컨트롤러]
E --> F[인터셉터 postHandle]
F --> G[응답]

## practice
- 인코딩, CORS, 인증 토큰 검사처럼 스프링 밖에서도 필요한 일은 필터에 둔다.
- 로그인 사용자 확인, 실행 시간 로깅처럼 컨트롤러 정보가 필요한 일은 인터셉터에 둔다.
- 필터에서 던진 예외는 `@RestControllerAdvice`가 못 받는다. 응답을 직접 써야 한다.
- 인터셉터는 `addPathPatterns`로 적용 경로를 좁혀 불필요한 호출을 줄인다.

## interview
- **Q. 필터와 인터셉터의 차이는?**
  - 필터는 서블릿 컨테이너 기능으로 DispatcherServlet 앞에서 동작하고, 인터셉터는 스프링 MVC 안에서 컨트롤러 전후에 동작한다.
- **Q. 어느 쪽이 먼저 실행되나요?**
  - 요청은 필터 → 인터셉터 → 컨트롤러, 응답은 반대 방향이다.
- **Q. 인증은 어디에 두나요?**
  - 스프링 시큐리티는 필터로 구현한다. 요청이 컨트롤러에 닿기 전에 막아야 하기 때문이다.

## example

```java
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// 필터: DispatcherServlet 바깥에서 모든 요청을 감싼다
class RequestIdFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        res.setHeader("X-Request-Id", UUID.randomUUID().toString()); // 앞부분
        chain.doFilter(req, res); // 나머지 필터 → DispatcherServlet → 인터셉터 → 컨트롤러
    }
}

// 인터셉터: DispatcherServlet 안에서 컨트롤러 앞뒤에 끼어든다
class RequestTimeInterceptor implements HandlerInterceptor {
    private static final Logger log = LoggerFactory.getLogger(RequestTimeInterceptor.class);

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        req.setAttribute("start", System.currentTimeMillis());
        return true; // false면 컨트롤러를 부르지 않는다
    }

    @Override
    public void postHandle(HttpServletRequest req, HttpServletResponse res, Object handler, ModelAndView mv) {
        log.debug("컨트롤러 정상 종료: {}", handler); // 예외가 나면 불리지 않는다
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object handler, Exception ex) {
        long ms = System.currentTimeMillis() - (long) req.getAttribute("start");
        log.info("{} {} {}ms error={}", req.getMethod(), req.getRequestURI(), ms, ex != null); // ex: 처리되지 않은 예외만 (@ExceptionHandler가 처리했으면 null)
    }
}

@Configuration
class WebConfig implements WebMvcConfigurer {
    @Bean
    RequestIdFilter requestIdFilter() { // 부트가 필터 빈을 찾아 등록한다
        return new RequestIdFilter();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new RequestTimeInterceptor()).addPathPatterns("/api/**");
    }
}
```

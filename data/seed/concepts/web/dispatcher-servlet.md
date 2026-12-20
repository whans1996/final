---
name: DispatcherServlet 요청 처리 흐름
category: web
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-servlet.html
prereq: @RestController와 요청 매핑
---

## summary

스프링 MVC는 프런트 컨트롤러 패턴을 따른다. 모든 요청을 서블릿 하나인 `DispatcherServlet`이 먼저 받고, 요청 매핑·뷰 결정·예외 처리 같은 실제 일은 스프링 설정에서 찾은 위임 컴포넌트에 맡긴다.

## body

## 핵심
- `DispatcherServlet`은 요청 처리의 공통 알고리즘을 제공하는 중앙 서블릿이고, 실제 작업은 설정으로 바꿀 수 있는 위임 컴포넌트가 한다.
- 다른 서블릿처럼 서블릿 명세에 따라 자바 설정이나 `web.xml`로 선언하고 URL에 매핑해야 한다.
- 등록된 뒤에는 스프링 설정에서 요청 매핑, 뷰 결정, 예외 처리 등에 필요한 위임 컴포넌트를 찾는다.
- 스프링 부트는 다른 순서로 시작한다. 스프링 설정으로 자신과 내장 서블릿 컨테이너를 띄우고, 설정에서 찾은 `Filter`·`Servlet` 선언을 컨테이너에 등록한다.

## 주의
- 스프링 부트 프로젝트에서는 `DispatcherServlet`을 직접 등록하는 코드를 보통 쓰지 않는다. 옛 예제의 `WebApplicationInitializer`·`web.xml`은 부트 없이 구성할 때의 방식이다.
- `@RestController` 메서드는 서블릿이 아니다. 요청은 먼저 `DispatcherServlet`으로 들어오고, 위임 컴포넌트를 거쳐 컨트롤러 메서드에 닿는다고 이해하면 흐름을 따라가기 쉽다.

## summary-beginner

`DispatcherServlet`은 큰 회사의 안내 데스크 같아요. 모든 방문객(요청)이 먼저 여기로 와서, 담당 부서(컨트롤러)로 안내받아요.

## summary-junior

`DispatcherServlet`은 서블릿 컨테이너에 등록된 중앙 서블릿으로, 스프링 설정에서 찾은 위임 컴포넌트를 이용해 요청을 처리할 핸들러를 고르고 뷰 결정과 예외 처리를 맡긴다.

## summary-senior

처리 순서는 서블릿 하나에 고정하고 각 단계는 교체 가능한 위임 컴포넌트로 뺀 설계다. 덕분에 설정만으로 흐름을 바꿀 수 있지만, 요청 하나가 어떤 컴포넌트를 거쳤는지는 코드만 봐서는 드러나지 않는다.

## body-beginner

큰 병원에 가면 먼저 접수 창구에 들러요. 접수 직원은 직접 진료하지 않아요. 증상을 듣고 어느 과로 갈지 정해 주고, 진료가 끝나면 결과를 받아 안내해 줘요. `DispatcherServlet`이 바로 이 접수 창구예요.

브라우저나 프론트엔드가 보낸 요청은 모두 이 서블릿 하나로 먼저 들어와요. 이 서블릿은 "이 주소는 어느 컨트롤러가 맡지?"를 찾아 일을 넘기고, 문제가 생기면 예외 처리 담당에게 넘겨요. 실제 일은 각 담당이 하고, 접수 창구는 정해진 순서대로 연결만 해요.

## 용어
- 서블릿(Servlet): 자바 웹 서버에서 HTTP 요청을 받아 응답을 만드는 객체예요.
- 서블릿 컨테이너: 톰캣처럼 서블릿을 실행하고 요청을 전해 주는 프로그램이에요.
- 프런트 컨트롤러: 모든 요청을 한 입구에서 먼저 받는 설계 방식이에요.
- 위임 컴포넌트: 입구가 일을 넘기는 담당 객체들이에요.
- 매핑: 요청 주소와 그 요청을 처리할 메서드를 짝지어 두는 일이에요.

## 언제 보게 되나요
오류 로그의 스택 트레이스 중간에 `DispatcherServlet`이 보여요. 내 컨트롤러 메서드가 어떤 경로로 불렸는지 따라갈 때 이 이름이 출발점이 돼요.

## body-junior

## 핵심
- `DispatcherServlet`은 공통 처리 알고리즘을 갖고, 요청 매핑·뷰 결정·예외 처리는 스프링 설정에서 찾은 위임 컴포넌트가 맡는다.
- 부트 없이 구성할 때는 `WebApplicationInitializer`를 구현해 `new DispatcherServlet(context)`를 `servletContext.addServlet(...)`으로 등록하고 `addMapping(...)`으로 URL에 매핑한다. 이 구현은 서블릿 컨테이너가 자동으로 찾는다.
- `ServletContext` API를 직접 쓰는 대신 `AbstractAnnotationConfigDispatcherServletInitializer`를 상속해 필요한 메서드만 재정의할 수도 있다.
- 위임 컴포넌트의 구체적인 종류는 같은 문서의 하위 절(Special Bean Types)에서 이어 다룬다. `HandlerMapping`·`HandlerAdapter`·`HandlerExceptionResolver`·`ViewResolver` 같은 이름이 거기서 나온다.

## 순서
1. 스프링 웹 설정을 담은 `ApplicationContext`를 만든다.
2. 그 컨텍스트로 `DispatcherServlet`을 만들어 서블릿 컨테이너에 등록하고 URL에 매핑한다.
3. `DispatcherServlet`이 컨텍스트에서 위임 컴포넌트를 찾는다.
4. 요청이 오면 요청 매핑으로 처리할 컨트롤러 메서드를 정하고, 예외가 나면 예외 처리 컴포넌트에, 화면이 필요하면 뷰 결정 컴포넌트에 맡긴다.

컨텍스트가 먼저 있어야 3단계에서 위임 컴포넌트를 찾을 수 있으므로, 예제도 컨텍스트를 만든 뒤 서블릿을 만든다.

## 주의
- 스프링 부트는 이 등록 과정을 스프링 설정으로 대신한다. 부트 프로젝트에 `WebApplicationInitializer`를 따로 추가하기보다 부트 설정을 쓰는 편이 좋다.

## body-senior

## 설계 의도
프런트 컨트롤러가 공통 알고리즘만 갖고 실제 일은 설정 가능한 위임 컴포넌트에 맡기는 구조라, 문서 표현대로 유연하고 다양한 작업 흐름을 지원한다. 위임 컴포넌트를 스프링 설정에서 찾으므로 빈을 바꾸면 처리 방식이 바뀐다. 대가는 흐름이 설정에 흩어져 있어 한 요청의 경로를 코드만으로 추적하기 어렵다는 점이다.

## 다른 선택지
- 부트 없이: `WebApplicationInitializer` 직접 구현, `AbstractAnnotationConfigDispatcherServletInitializer` 상속, 또는 `web.xml` 선언.
- 프로그래밍 방식이라면 `AnnotationConfigWebApplicationContext` 대신 `GenericWebApplicationContext`를 쓸 수 있다.
- 스프링 부트: 서블릿 컨테이너 생명주기에 끼어드는 대신 스프링 설정으로 내장 컨테이너를 띄우고 `Filter`·`Servlet` 빈을 등록한다.
- 리액티브 스택에는 같은 역할을 하는 별도 구성 요소가 있다.

## 위험
- 부트 프로젝트에 서블릿 컨테이너 방식의 초기화 코드를 섞으면, 시작 순서가 두 갈래가 되어 어느 쪽 설정이 적용되는지 헷갈리기 쉽다. 한 방식으로 맞추기를 권한다.

## diagram
sequenceDiagram
participant C as 클라이언트
participant D as 디스패처
participant H as 매핑 탐색
participant K as 컨트롤러
C->>D: HTTP 요청
D->>H: 처리할 핸들러 찾기
H-->>D: 컨트롤러 메서드
D->>K: 호출 (인자 바인딩)
K-->>D: 반환값
D-->>C: JSON 응답

## practice
- 요청이 컨트롤러에 안 닿으면 URL 매핑, 메서드, 필터에서 막혔는지 순서대로 확인한다.
- 컨트롤러는 DispatcherServlet이 호출해 주므로 직접 `new` 해서 쓰지 않는다.
- 400이 나면 인자 바인딩과 검증 단계, 404면 핸들러 매핑 단계를 의심한다.
- 디버깅할 때 컨트롤러 첫 줄에 중단점을 걸어 요청이 거기까지 오는지부터 본다.

## interview
- **Q. DispatcherServlet이 하는 일은?**
  - 모든 요청을 가장 먼저 받아 알맞은 핸들러를 찾아 호출하고 결과를 응답으로 만든다(프런트 컨트롤러).
- **Q. 요청 처리 순서를 말해 보세요.**
  - 핸들러 매핑 → 핸들러 어댑터가 호출 → 반환값을 메시지 컨버터로 JSON 변환 → 응답.
- **Q. 필터와 DispatcherServlet 중 무엇이 먼저인가요?**
  - 필터가 먼저다. 필터는 서블릿 앞, 인터셉터는 서블릿 안쪽에서 동작한다.

## example

```java
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRegistration;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.WebApplicationInitializer;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

// 스프링 부트 없이 구성할 때: 서블릿 컨테이너가 이 클래스를 찾아 시작할 때 부른다
// (스프링 부트는 이 등록을 스프링 설정으로 대신하므로 이 클래스가 필요 없다)
class StudyWebInitializer implements WebApplicationInitializer {

    @Override
    public void onStartup(ServletContext servletContext) {
        // 1. 위임 컴포넌트를 찾을 스프링 웹 설정
        AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();
        context.register(StudyWebConfig.class, HelloController.class);

        // 2. 중앙 서블릿 하나를 만들어 등록하고 모든 경로에 매핑
        DispatcherServlet dispatcher = new DispatcherServlet(context);
        ServletRegistration.Dynamic registration = servletContext.addServlet("dispatcher", dispatcher);
        registration.setLoadOnStartup(1);
        registration.addMapping("/");
    }
}

@Configuration
@EnableWebMvc
class StudyWebConfig { }

// 요청 매핑으로 찾아져 실제 일을 맡는 컨트롤러 (GET /hello)
@RestController
class HelloController {

    @GetMapping("/hello")
    String hello() { return "hi"; }
}
```

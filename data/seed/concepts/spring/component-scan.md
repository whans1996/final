---
name: 컴포넌트 스캔과 스테레오타입
category: spring
difficulty: BEGINNER
reference: https://docs.spring.io/spring-framework/reference/core/beans/classpath-scanning.html
prereq: IoC 컨테이너와 빈
---

## summary

컴포넌트 스캔은 지정한 패키지 아래에서 @Component 계열 어노테이션이 붙은 클래스를 찾아 자동으로 빈으로 등록하는 기능이다.

## body

## 핵심
- `@Component`와 그 특수화인 `@Service`, `@Repository`, `@Controller`(`@RestController`)를 스테레오타입 어노테이션이라 한다.
- 스프링 부트는 `@SpringBootApplication`이 붙은 클래스의 패키지와 하위 패키지를 스캔한다.
- 역할별 어노테이션은 의도를 드러내고, `@Repository`는 DB 예외 변환 같은 추가 기능도 받는다.

## 주의
메인 클래스보다 바깥 패키지에 둔 클래스는 스캔되지 않아 "빈을 찾을 수 없음" 오류가 난다.

## summary-beginner

컴포넌트 스캔은 출석부 없이 이름표를 단 학생만 골라 출석을 부르는 것과 같아요. `@Component` 같은 이름표가 붙은 클래스를 스프링이 찾아 알아서 빈으로 등록해요.

## summary-junior

`@ComponentScan`(XML은 `<context:component-scan>`)이 지정한 패키지의 클래스패스를 훑어 `@Component`·`@Service`·`@Repository`·`@Controller`·`@Configuration`이 붙은 클래스를 빈으로 등록한다.

## summary-senior

컴포넌트 스캔은 빈 등록을 XML 대신 클래스 위 애너테이션으로 옮겨 설정을 줄인다. 대신 무엇이 등록되는지가 패키지 구조와 필터 규칙에 흩어져 한눈에 보이지 않는다.

## body-beginner

교실에서 선생님이 출석부 없이 "이름표 단 사람 손 드세요"라고 하는 장면을 떠올려 보세요. 이름표를 단 학생만 출석으로 처리되죠. 컴포넌트 스캔도 정해 둔 패키지 안을 돌아다니며 `@Component` 같은 이름표가 붙은 클래스만 찾아 스프링이 관리하는 객체로 등록해요.

## 용어
- 빈: 스프링이 만들어 관리하는 객체예요.
- 스테레오타입 애너테이션: 클래스의 역할을 알려 주는 이름표예요. `@Component`가 기본이고, `@Service`(서비스), `@Repository`(DB 접근), `@Controller`(화면·요청 처리)가 역할별 이름표예요.
- 패키지: 클래스를 묶어 두는 폴더 같은 단위예요. 스캔은 정해진 패키지와 그 아래를 살펴봐요.

## 언제 보게 되나
서비스 클래스 위에 `@Service`, DB 접근 클래스 위에 `@Repository`가 붙어 있는 것을 거의 모든 스프링 프로젝트에서 보게 돼요. 덕분에 빈을 하나하나 직접 등록하지 않아도 돼요.

## body-junior

## 핵심
- 기본으로 감지되는 후보는 `@Component`·`@Repository`·`@Service`·`@Controller`·`@Configuration`, 그리고 `@Component`를 메타 애너테이션으로 단 사용자 애너테이션이 붙은 클래스뿐이다.
- `@Service`는 `@Component`로 메타 애너테이션되어 있어 `@Component`와 똑같이 처리된다. `@RestController`는 `@Controller`와 `@ResponseBody`를 합친 합성 애너테이션이다.
- 패키지는 `{"org.example.config", "org.example.service.**"}`처럼 여러 개나 패턴으로 줄 수 있다.
- 빈 이름은 `@Service("myMovieLister")`처럼 지정하지 않으면 클래스 이름 첫 글자를 소문자로 바꾼 값이 된다(`MovieFinderImpl` → `movieFinderImpl`).

## 순서
1. `@ComponentScan`(Boot에서는 `@SpringBootApplication`에 들어 있음)이 정한 기준 패키지 아래 클래스를 훑는다.
2. 기본 필터에 맞는 클래스(위 애너테이션이 붙은 것)만 후보로 고른다.
3. 후보를 빈으로 등록하고, 컨테이너가 인스턴스를 만들면서 생성자 등으로 의존성을 주입한다.

스캔이 후보를 빈으로 등록해야 컨테이너가 그 빈을 다른 빈에 주입할 수 있다.

## 범위 조정
- `includeFilters`·`excludeFilters`에 `type`과 `expression`(또는 패턴)을 주어 후보를 더하거나 뺀다.
- `useDefaultFilters = false`면 위의 기본 감지가 꺼지고 필터로 고른 것만 등록된다.

## 주의
- 서비스 계층에는 `@Component`보다 `@Service`가 낫다. 도구 처리나 Aspect 연결에 더 알맞고, 앞으로 추가 의미가 붙을 수도 있다.
- `@Repository`는 영속 계층의 자동 예외 변환 대상 표시로도 쓰이므로 DAO에 붙인다.

## body-senior

## 설계 의도
- 스테레오타입을 역할별로 나눈 것은 등록만이 아니라 도구 처리와 Aspect 연결을 위한 표지이기도 하다. 역할별 애너테이션은 포인트컷의 좋은 대상이 된다.
- 메타 애너테이션 구조 덕분에 내 애너테이션도 `@Component`로 메타 애너테이션하면 스캔 대상이 된다.

## 다른 선택지와 기준
- 스캔 외에 `@Component` 클래스 안의 `@Bean` 메서드로 빈 정의를 기여할 수도 있다. 이 메서드에는 `@Qualifier`·`@Scope`·`@Lazy`를 함께 단다.
- 이름 생성 규칙을 바꾸려면 `BeanNameGenerator`(XML `name-generator`), 스코프 해석은 `scope-resolver`, 비싱글톤 스코프용 프록시는 `scoped-proxy`(`no`·`interfaces`·`targetClass`)로 조정한다.
- 주입 지점의 `@Lazy`는 지연 해석 프록시를 넣지만 기능이 제한적이다. 선택적 의존성과 얽힌 복잡한 지연 처리는 `ObjectProvider`가 권장된다.

## 실제 위험
- Spring Framework 6.1부터 관례 기반 스테레오타입 이름 지원이 폐기 예정이다. 사용자 스테레오타입은 `@AliasFor(annotation = Component.class, attribute = "value")`로 명시적 별칭을 둬야 한다.
- 자바 모듈 시스템에서는 컴포넌트 클래스가 `module-info`에서 export되어야 하고, 비공개 멤버를 스프링이 호출해야 하면 `opens`로 열어야 한다.

## example

```java
package com.example.app;

@SpringBootApplication   // com.example.app 이하를 스캔
public class App { }
```

```java
package com.example.app.user;

@Service                 // 자동으로 빈 등록
public class UserService { }
```

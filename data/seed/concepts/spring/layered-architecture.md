---
name: 계층형 구조 (Controller·Service·Mapper)
category: spring
difficulty: BEGINNER
reference: https://docs.spring.io/spring-framework/reference/core/beans/classpath-scanning.html#beans-stereotype-annotations
ncs: 2001020211_23v6, 2001020221_23v6, 2001020106_19v4
prereq: 의존성 주입 (DI), @RestController와 요청 매핑
---

## summary

웹 애플리케이션을 요청 처리(Controller), 비즈니스 로직(Service), 데이터 접근(Mapper·Repository) 계층으로 나누는 구조다. 보통 각 계층은 아래 계층만 호출하도록 짠다.

## body

## 핵심
- Controller: 보통 요청을 받고 검증한 뒤 Service를 호출하고 응답을 돌려준다. 비즈니스 로직은 Service에 두기를 권한다.
- Service: 규칙과 트랜잭션을 담당한다.
- Mapper: SQL을 실행한다.

## AI 코드에서 보이는 모습
AI가 만든 코드에서 Controller가 바로 Mapper를 부르거나 Service에 HTTP 관련 코드가 섞여 있으면 조심해서 본다. 계층을 건너뛰면 트랜잭션과 테스트 경계가 흐려지기 쉽다.

## 주의
DB 행 객체를 그대로 응답으로 내보내면 비밀번호 같은 필드가 노출될 수 있으니 응답 DTO로 바꿔서 보내기를 권한다.

## summary-beginner

계층형 구조는 식당의 홀 직원·요리사·창고 담당처럼 일을 나눠 맡기는 방식이에요. 스프링에서는 `@Controller`, `@Service`, `@Repository` 이름표로 각 클래스가 어느 층인지 표시해요.

## summary-junior

`@Controller`(표현), `@Service`(서비스), `@Repository`(영속성)는 모두 `@Component`를 특수화한 스테레오타입 애너테이션이다. 컴포넌트 스캔이 이들을 찾아 빈으로 등록한다.

## summary-senior

같은 `@Component`라도 계층별 스테레오타입을 따로 둔 이유는 도구·애스펙트가 역할을 알아보게 하려는 것이다. `@Repository`의 예외 변환처럼 계층에 의미를 싣는 대신, 애너테이션 선택이 동작에 영향을 준다.

## body-beginner

식당을 떠올려 보세요. 홀 직원은 손님 주문을 받고, 요리사는 요리를 하고, 창고 담당은 재료를 꺼내 와요. 홀 직원이 창고에 직접 들어가지 않듯이, 코드도 역할을 나눠 두면 어디를 고쳐야 할지 찾기 쉬워요.

스프링에서는 클래스 위에 이름표를 붙여 역할을 알려 줘요. 이름표가 붙은 클래스는 스프링이 자동으로 찾아서 관리해요.

## 용어
- 스테레오타입 애너테이션: 클래스의 역할을 알려 주는 이름표예요. `@Controller`, `@Service`, `@Repository`, `@Component`가 있어요.
- `@Component`: "스프링이 관리하는 부품"이라는 가장 일반적인 이름표예요. 나머지 셋은 이것을 더 구체적으로 만든 것이에요.
- 컴포넌트 스캔: 스프링이 패키지를 훑으면서 이름표 붙은 클래스를 찾아 등록하는 과정이에요.
- DAO: 데이터베이스에 접근하는 일을 맡는 객체예요.

## 언제 보게 되나요
AI가 만든 백엔드 코드를 열면 거의 모든 클래스 맨 위에 이 이름표가 붙어 있어요. 이름표만 봐도 그 클래스가 요청을 받는 쪽인지, 규칙을 처리하는 쪽인지, 데이터를 다루는 쪽인지 알 수 있어요.

## body-junior

## 핵심
- `@Component`는 스프링이 관리하는 모든 컴포넌트에 쓰는 일반 스테레오타입이다. `@Repository`·`@Service`·`@Controller`는 각각 영속성·서비스·표현 계층용으로 특수화한 것이다.
- `@Service`는 `@Component`로 메타 애너테이션되어 있어 `@Component`와 똑같이 취급된다. `@RestController`는 `@Controller`와 `@ResponseBody`를 합친 합성 애너테이션이다.
- `@Repository`는 DAO 역할의 표시이며, 영속성 계층에서 예외를 자동으로 변환하는 대상이 된다.
- 빈 이름을 정하려면 `@Service("myMovieLister")`처럼 값을 준다.

## 순서
1. `@ComponentScan`(XML이면 `<context:component-scan>`)이 지정한 패키지를 훑는다.
2. 기본 필터는 `@Component`·`@Repository`·`@Service`·`@Controller`·`@Configuration`, 그리고 `@Component`로 메타 애너테이션된 사용자 애너테이션이 붙은 클래스만 후보로 고른다.
3. 후보를 빈으로 등록하고, `SimpleMovieLister(MovieFinder movieFinder)` 같은 생성자로 아래 계층 빈을 주입한다.

스캔이 후보 클래스(예: `@Repository`가 붙은 `JpaMovieFinder`)를 빈으로 등록해야 컨테이너가 그 빈을 위 계층에 주입할 수 있다.

## 주의
- 서비스 계층에 `@Component`를 쓸지 `@Service`를 쓸지 고민된다면 `@Service`가 더 낫다.
- 이름표가 없거나 스캔 패키지 밖에 있는 클래스는 빈으로 등록되지 않는다.

## body-senior

## 설계 의도
`@Component` 하나로도 등록은 되지만, 계층별 스테레오타입을 쓰면 도구가 처리하거나 애스펙트와 연결하기에 더 알맞다. 예를 들어 스테레오타입은 포인트컷 대상으로 쓰기 좋다. `@Repository`는 이미 예외 자동 변환의 표시로 쓰이고, 세 애너테이션은 앞으로의 스프링 버전에서 추가 의미를 가질 수도 있다. 즉 계층 구분을 이름에만 두지 않고 프레임워크가 읽을 수 있는 메타데이터로 만든 것이다.

## 다른 선택지
- `@ComponentScan`의 `includeFilters`·`excludeFilters`로 후보를 바꿀 수 있다. 예를 들어 `@Repository`를 모두 빼고 이름이 `.*Stub.*Repository`인 클래스만 넣는 구성이 가능하다.
- `useDefaultFilters=false`로 기본 감지를 끄면 스테레오타입 자동 감지가 모두 꺼진다.

## 위험
- 스프링 프레임워크 6.1부터 관례 기반 스테레오타입 이름 지원이 폐기 예정이다. 직접 만든 스테레오타입 애너테이션은 `@AliasFor`로 `@Component`의 `value`에 대한 별칭을 명시해야 한다.

## diagram
flowchart TD
A[클라이언트] --> B[Controller]
B --> C[Service]
C --> D[Mapper]
D --> E[(DB)]
E -.-> D
D -.-> C
C -.-> B
B -.-> A

## practice
- 컨트롤러는 요청 받기·검증·응답 변환만 하고, 규칙과 흐름은 서비스에 둔다.
- 트랜잭션은 서비스 메서드에 건다. 컨트롤러나 매퍼에 걸지 않는다.
- 컨트롤러가 매퍼를 직접 부르면 리뷰에서 서비스를 거치게 고치자고 한다.
- 엔티티를 그대로 응답하지 않고 DTO로 바꿔 화면에 필요한 값만 내보낸다.

## interview
- **Q. 계층을 왜 나누나요?**
  - 책임을 분리해 변경 범위를 줄이고, 계층별로 따로 테스트하기 위해서다.
- **Q. 서비스 계층이 하는 일은?**
  - 업무 규칙을 담고 여러 매퍼 호출을 묶어 하나의 트랜잭션 단위로 처리한다.
- **Q. 계층 사이 의존 방향은?**
  - 위에서 아래로만 의존한다. 아래 계층이 위 계층을 알면 안 된다.

## example

```java
@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable long id) {
        return userService.getUser(id);          // Controller -> Service
    }
}
```

```java
@Service
public class UserService {
    private final UserMapper userMapper;

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public UserResponse getUser(long id) {
        User user = userMapper.findById(id);     // Service -> Mapper
        return UserResponse.from(user);
    }
}
```

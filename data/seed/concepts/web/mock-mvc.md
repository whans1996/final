---
name: MockMvc로 컨트롤러 테스트 (@WebMvcTest)
category: web
difficulty: JUNIOR
reference: https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html
ncs: 2001020212_23v6, 2001040310_21v5, 2001020227_23v6
prereq: @RestController와 요청 매핑, 스프링 부트 테스트 (@SpringBootTest·@WebMvcTest)
---

## summary

`@WebMvcTest`는 스프링 MVC 인프라와 컨트롤러 쪽 빈만 올리는 웹 계층 슬라이스 테스트다. 자동 구성된 `MockMvc`로 서버를 띄우지 않고 요청을 보내 상태 코드와 JSON 본문을 확인한다.

## body

## 핵심
- `@WebMvcTest`는 `@Controller`·`@ControllerAdvice`·`Filter`·`HandlerInterceptor`·`WebMvcConfigurer`·`Converter` 같은 웹 계층 빈만 스캔한다.
- 일반 `@Component`와 `@ConfigurationProperties` 빈은 스캔되지 않는다. 컨트롤러가 쓰는 서비스는 `@MockitoBean`으로 넣는다.
- `@WebMvcTest`는 `MockMvc`를 자동 구성하고, AssertJ가 있으면 `MockMvcTester`도 구성한다.
- 전체 컨텍스트로 시험하려면 `@SpringBootTest`에 `@AutoConfigureMockMvc`를 붙여 같은 `MockMvc`를 받는다.

## 주의
- 목 처리는 스프링 MVC 계층에서 일어나므로, 더 아래 서블릿 컨테이너 동작에 기대는 코드는 MockMvc로 바로 시험할 수 없다.
- 스프링 시큐리티가 클래스패스에 있으면 `@WebMvcTest`도 보안 설정 빈을 스캔한다. 보안을 통째로 끄기보다 스프링 시큐리티의 테스트 지원을 쓰기를 권한다.
- `@ConfigurationProperties` 빈이 필요하면 `@EnableConfigurationProperties`로 포함한다.

## summary-beginner

MockMvc 테스트는 식당 주방에 손님 없이 주문서만 넣어 보고, 카운터 직원(컨트롤러)이 주문을 제대로 받아 응답하는지 확인하는 연습이에요. 진짜 서버를 켜지 않아서 빨라요.

## summary-junior

`@WebMvcTest(XxxController.class)`로 웹 계층만 올리고, 주입받은 `MockMvc`로 `perform(get(...))` 요청을 보낸 뒤 `andExpect(status().isOk())`, `jsonPath(...)`로 응답을 검증한다. 서비스 의존성은 `@MockitoBean`으로 채운다.

## summary-senior

`@WebMvcTest`는 스캔할 빈을 웹 계층으로 제한해 컨트롤러 검증을 빠르게 하는 대신, 서비스·저장소와 서블릿 컨테이너 수준 동작은 범위 밖에 둔다. 그 틈은 `@SpringBootTest` 테스트로 메운다.

## body-beginner

새 직원이 들어오면 실제 손님을 받기 전에 가짜 주문서로 연습시키죠. 주문서를 받아 주방에 전하고, 손님에게 무엇을 돌려주는지만 봐요. 주방 안(서비스·DB)은 이 연습에서 관심 밖이라, 정해진 음식이 나온다고 미리 약속해 둬요.

`@WebMvcTest`가 이 연습장이에요. 컨트롤러처럼 요청을 받는 쪽 부품만 준비하고, `MockMvc`라는 도구로 가짜 HTTP 요청을 보내요. 그리고 응답 상태가 200인지, JSON에 원하는 값이 들어 있는지 확인해요.

## 용어
- 컨트롤러: HTTP 요청을 받아 응답을 돌려주는 클래스예요.
- 슬라이스 테스트: 앱 전체가 아니라 웹 계층 같은 한 층만 잘라 띄우는 테스트예요.
- MockMvc: 진짜 서버 없이 컨트롤러에 요청을 보내 보는 도구예요.
- 상태 코드: 200(성공), 404(없음)처럼 응답 결과를 숫자로 알려 주는 값이에요.
- `@MockitoBean`: 진짜 서비스 대신 대답이 정해진 가짜를 끼워 넣는 표시예요.

## 언제 보게 되나요
컨트롤러를 만든 뒤 테스트를 부탁하면 `@WebMvcTest`와 `mockMvc.perform(...)`, `andExpect(...)`가 이어진 코드가 나와요. 어떤 부품이 가짜인지부터 확인하면 테스트가 무엇을 보장하는지 알 수 있어요.

## body-junior

## 핵심
- `@WebMvcTest(TagController.class)`처럼 컨트롤러 하나로 범위를 좁히고, 필요한 협력 빈은 `@MockitoBean`으로 채우는 것이 보통의 모양이다.
- `mockMvc.perform(get("/api/tags/1"))`로 요청을 보내고 `.andExpect(status().isOk())`, `.andExpect(jsonPath("$.name").value("spring"))`로 결과를 단언한다.
- `MockMvc`와 `MockMvcTester`는 내부에서 같은 `MockMvc` 인스턴스를 쓰므로 한쪽 설정이 둘 다에 적용된다.
- 서블릿 필터 적용 여부처럼 자동 구성 요소를 바꾸려면 `@AutoConfigureMockMvc`의 속성을 쓴다.

## 순서
1. `@WebMvcTest`가 MVC 인프라와 웹 계층 빈만으로 컨텍스트를 만든다.
2. `@MockitoBean` 필드가 서비스 자리에 가짜를 넣는다.
3. `given(...).willReturn(...)`으로 가짜의 대답을 정한다.
4. `perform`으로 요청을 보내고 `andExpect`로 상태·본문을 확인한다.

`@Service` 같은 일반 `@Component`는 스캔되지 않으므로, 2단계에서 가짜를 넣지 않으면 컨트롤러가 의존하는 빈을 찾지 못한다. 대답을 정하는 3단계가 요청보다 앞서야 컨트롤러가 그 값을 받는다.

## 주의
- 시큐리티가 클래스패스에 있으면 보안 설정이 함께 올라와 인증 없는 요청이 거부될 수 있다. `@WithMockUser` 같은 시큐리티 테스트 지원으로 사용자를 넣어 시험하기를 권한다.
- MockMvc는 서블릿 컨테이너를 띄우지 않으므로 컨테이너 수준 동작 확인은 실제 서버로 띄운 테스트에 맡긴다.

## body-senior

## 설계 의도
`@WebMvcTest`는 스캔 대상을 웹 계층 빈 목록으로 제한해, 컨트롤러 시험에 필요 없는 빈을 띄우지 않는다. 목 처리를 MVC 계층에서 하므로 서버를 띄우는 테스트보다 보통 빠르다. 대가는 서블릿 컨테이너 수준 동작을 직접 시험할 수 없다는 점이다.

## 다른 선택지
- 전체 `ApplicationContext`가 필요하면 `@SpringBootTest`(기본 `MOCK` 환경)에 `@AutoConfigureMockMvc`를 더한다. 같은 목 웹 환경에서 실제 서비스까지 함께 돈다.
- 단언 스타일은 Hamcrest 기반 `MockMvc`, AssertJ 기반 `MockMvcTester`, MockMvc를 서버로 끼운 `RestTestClient`·`WebTestClient` 중에서 고른다.
- `@AutoConfigureRestDocs`를 함께 붙이면 같은 테스트에서 API 문서 조각을 만든다.

## 위험
- 컨트롤러 테스트가 통과해도 가짜로 바꾼 서비스의 실제 동작은 검증되지 않는다. 핵심 흐름은 `@SpringBootTest` 테스트로 한 번 더 묶어 두기를 권한다.
- 보안 설정을 끄고 시험하면 운영의 접근 규칙이 테스트에서 빠진다. 스프링 시큐리티의 테스트 지원으로 보안을 켠 채 시험하는 편이 낫다.

## example

```java
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.stereotype.Service;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

record TagResponse(long id, String name) {}

@Service
class TagService {
    TagResponse find(long id) { throw new UnsupportedOperationException("실제로는 DB 조회"); }
}

@RestController
class TagController {
    private final TagService tagService;

    TagController(TagService tagService) { this.tagService = tagService; }

    @GetMapping("/api/tags/{id}")
    TagResponse get(@PathVariable long id) { return tagService.find(id); }
}

// TagController와 MVC 인프라만 올린다. @Service는 스캔되지 않으므로 가짜로 채운다
@WebMvcTest(TagController.class)
class TagControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean TagService tagService;

    @Test
    @WithMockUser // 시큐리티가 있으면 보안 설정도 올라오므로 로그인 사용자를 넣는다
    void 태그를_조회한다() throws Exception {
        given(tagService.find(1L)).willReturn(new TagResponse(1L, "spring"));

        mockMvc.perform(get("/api/tags/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("spring"));
    }
}
```

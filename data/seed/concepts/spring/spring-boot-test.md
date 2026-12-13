---
name: 스프링 부트 테스트 (@SpringBootTest·@WebMvcTest)
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html
ncs: 2001020211_23v6, 2001040315_21v5, 2001040316_21v5, 2001020226_23v6
prereq: JUnit 테스트 기본 (@Test·@BeforeEach·단언), 의존성 주입 (DI)
---

## summary

테스트 클래스에 `@SpringBootTest`나 `@WebMvcTest(대상 컨트롤러.class)`를 붙여 스프링 부트 애플리케이션을 시험한다. MockMvc로 실제 서버 없이 HTTP 요청을 보내 검증한다.

## body

## 핵심
- `@SpringBootTest` + `@AutoConfigureMockMvc`: 컨트롤러부터 DB까지 실제 빈으로 검증한다.
- `@WebMvcTest(XxxController.class)`: 대상 컨트롤러를 지정하고, 그 컨트롤러가 쓰는 서비스는 `@MockitoBean` 필드로 가짜를 넣는다.
- MockMvc: `perform(get(...))` → `andExpect(status().isOk())`, `jsonPath("$.field")`로 응답을 검사한다.

## 최신 문법
- Spring Framework 6.2·Boot 3.4부터 가짜 빈은 `@MockitoBean`으로 만든다.
- AssertJ 스타일의 `MockMvcTester`도 추가되었다.

## 주의
- `MockMvcTester`는 AssertJ가 클래스패스에 있을 때 쓸 수 있다.
- 실제 포트로 띄워 시험하려면 `@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)`로 바꾸고 `RestTestClient`로 요청한다.

## summary-beginner

스프링 부트 테스트는 가게 문을 열기 전에 하는 리허설 같아요. 진짜 손님 없이 가짜 주문(요청)을 넣어 보고, 직원(컨트롤러)이 제대로 응답하는지 확인해요.

## summary-junior

`@SpringBootTest`나 `@WebMvcTest(XxxController.class)`로 테스트 컨텍스트를 올리고, `MockMvc`·`MockMvcTester`로 HTTP 서버 없이 요청을 보내 응답을 검증한다. 컨트롤러가 쓰는 서비스는 `@MockitoBean`으로 바꾼다.

## summary-senior

`@WebMvcTest` 슬라이스는 대상 컨트롤러가 쓰는 서비스를 `@MockitoBean`으로 바꿔 검증 범위를 컨트롤러로 좁히는 대신, 가짜로 바꾼 서비스의 실제 동작은 검증 밖으로 뺀다. 그래서 무엇을 실제 빈으로 두고 무엇을 가짜로 둘지가 테스트 설계의 핵심이다.

## body-beginner

연극 공연 전 리허설을 떠올려 보세요. 진짜 관객은 없지만 배우가 대사를 맞게 하는지, 조명이 제때 켜지는지 미리 확인하죠. 스프링 부트 테스트도 진짜 사용자 없이 가짜 요청을 보내서 내 서버가 올바르게 대답하는지 확인하는 리허설이에요.

전체 무대를 다 세우고 하는 리허설(통합 테스트)도 있고, 한 장면만 따로 연습하는 리허설(슬라이스 테스트)도 있어요. 한 장면만 연습할 때는 다른 배우 대신 대역을 세워요.

## 용어
- 통합 테스트: 애플리케이션의 여러 부분을 함께 띄워서 확인하는 테스트예요.
- 슬라이스 테스트: 컨트롤러처럼 한 부분만 잘라서 띄우는 테스트예요.
- 목(Mock): 진짜 대신 세우는 대역 객체예요. 정해 둔 대답만 돌려줘요.
- MockMvc: 실제 서버 없이 컨트롤러에 가짜 HTTP 요청을 보내는 도구예요.

## 언제 보게 되나요
AI가 컨트롤러를 만들고 나서 테스트도 써 달라고 하면 `@WebMvcTest`, `@MockitoBean`, `mvc.perform(get(...))` 같은 코드가 함께 나와요.

## body-junior

## 핵심
- `@SpringBootTest`에 `@AutoConfigureMockMvc`를 더하면 `MockMvc`를 주입받아 `mvc.perform(get("/")).andExpect(status().isOk())`로 검증한다.
- `@WebMvcTest`도 `MockMvc`를 자동 구성한다. AssertJ가 있으면 `MockMvcTester`도 자동 구성되어 `assertThat(mvc.get().uri("/")).hasStatusOk()`처럼 쓸 수 있다.
- `@WebMvcTest`에서 컨트롤러가 의존하는 서비스는 `@MockitoBean`으로 가짜 빈을 만들고 BDDMockito의 `given(...).willReturn(...)`으로 대답을 정한다.
- `@WebMvcTest`에 `@AutoConfigureRestTestClient`를 더하면 같은 컨트롤러를 `RestTestClient`로도 시험할 수 있다.

## 순서
1. 테스트 클래스에 `@WebMvcTest`를 붙이고 `MockMvcTester` 같은 클라이언트를 `@Autowired`로 주입받는다.
2. `@MockitoBean` 필드가 컨텍스트 안의 해당 빈을 가짜로 바꾼다.
3. 테스트 메서드에서 `given(...)`으로 가짜의 대답을 먼저 정한다.
4. 요청을 보내고 상태·본문을 검증한다.

요청을 보내는 순간 컨트롤러가 가짜 서비스를 부르므로, 그 전에 대답을 정해 둬야 원하는 값으로 컨트롤러를 시험할 수 있다. 공식 예제도 `given(...).willReturn(...)`으로 대답을 정한 다음에 요청을 보내고 결과를 검사한다.

## 주의
- `MockMvcTester`는 AssertJ가 클래스패스에 있을 때만 자동 구성된다.
- `@WebMvcTest(UserVehicleController.class)`처럼 대상 컨트롤러를 지정해 범위를 좁힌다.

## body-senior

## 설계 의도
Mock MVC는 전체 HTTP 서버를 띄우지 않고 MVC 컨트롤러를 빠르게 시험하려고 만든 방식이다. `@WebMvcTest` 슬라이스 테스트는 그 위에서 컨트롤러가 의존하는 서비스를 `@MockitoBean`으로 대체해 검증 대상을 컨트롤러에 집중시킨다. 대가는 가짜로 바꾼 부분의 실제 동작이 검증 밖으로 빠진다는 점이다.

## 다른 선택지
- `MockMvc`: 기존 `perform(...).andExpect(...)` 스타일.
- `MockMvcTester`: AssertJ 스타일 단언.
- `RestTestClient`: `@AutoConfigureRestTestClient`로 주입받아 `exchange()` 뒤 `expectStatus()`로 검증한다. `RestTestClientResponse`로 AssertJ 단언도 쓸 수 있다.
- `WebTestClient`: 스프링 WebFlux가 클래스패스에 있을 때 쓴다.
- `@AutoConfigureRestDocs`를 붙이면 같은 테스트에서 API 문서 조각을 만든다.

AssertJ 단언을 원하면 `MockMvcTester`나 `RestTestClientResponse`를, WebFlux가 클래스패스에 있으면 `WebTestClient`를 고른다.

## 위험
- 가짜 빈은 `given(...).willReturn(...)`으로 정해 둔 값을 돌려줄 뿐이다. 서비스와 붙인 흐름은 `@SpringBootTest` 테스트로 한 번 더 확인해 두기를 권한다.

## example

```java
@WebMvcTest(ConceptController.class)
class ConceptControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean ConceptService conceptService;   // Boot 3.4+

    @Test
    void 카드_상세를_조회한다() throws Exception {
        given(conceptService.get(1L))
                .willReturn(new ConceptResponse(1L, "AOP", "spring"));

        mockMvc.perform(get("/api/concepts/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("AOP"));
    }
}
```

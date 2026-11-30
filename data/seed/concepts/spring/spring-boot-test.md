---
name: 스프링 부트 테스트 (@SpringBootTest·@WebMvcTest)
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html
---

## summary

@SpringBootTest는 애플리케이션 전체를 띄우는 통합 테스트이고, @WebMvcTest는 컨트롤러 계층만 띄우는 슬라이스 테스트다. MockMvc로 실제 서버 없이 HTTP 요청을 보내 검증한다.

## body

## 핵심
- `@SpringBootTest` + `@AutoConfigureMockMvc`: 컨트롤러부터 DB까지 실제 빈으로 검증한다. 느리지만 믿을 만하다.
- `@WebMvcTest(XxxController.class)`: MVC 관련 빈만 올리고 Service는 가짜로 바꾼다. 빠르다.
- MockMvc: `perform(get(...))` → `andExpect(status().isOk())`, `jsonPath("$.field")`로 응답을 검사한다.

## 최신 문법
- Spring Framework 6.2·Boot 3.4부터 가짜 빈은 `@MockitoBean`으로 만든다. 예전 `@MockBean`은 사용 중단(deprecated)되었다.
- AssertJ 스타일의 `MockMvcTester`도 추가되었다.

## 주의
- 테스트마다 다른 설정(`@MockitoBean` 조합, 프로퍼티)을 쓰면 스프링 컨텍스트를 재사용하지 못해 전체 테스트가 느려진다.
- 테스트끼리 DB 데이터가 섞이지 않게 `@Transactional` 롤백이나 정리 스크립트를 쓴다.

## summary-beginner

스프링 부트 테스트는 가게 문을 열기 전에 하는 리허설 같아요. 진짜 손님 없이 가짜 주문(요청)을 넣어 보고, 직원(컨트롤러)이 제대로 응답하는지 확인해요.

## summary-junior

`@SpringBootTest`나 `@WebMvcTest(XxxController.class)`로 테스트 컨텍스트를 올리고, `MockMvc`·`MockMvcTester`로 HTTP 서버 없이 요청을 보내 응답을 검증한다. 컨트롤러가 쓰는 서비스는 `@MockitoBean`으로 바꾼다.

## summary-senior

슬라이스 테스트와 Mock MVC는 실제 HTTP 서버를 띄우지 않아 빠른 대신, 가짜로 바꾼 빈과 서버 밖 동작은 검증하지 못한다. 그래서 무엇을 실제 빈으로 두고 무엇을 가짜로 둘지가 테스트 설계의 핵심이다.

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
- JSON 직렬화만 보려면 `@JsonTest`와 `JacksonTester`를 쓴다.

## 순서
1. 테스트 애너테이션이 필요한 범위의 컨텍스트를 올린다.
2. `@MockitoBean` 필드가 컨텍스트 안의 해당 빈을 가짜로 바꾼다.
3. 테스트 메서드에서 `given(...)`으로 가짜의 대답을 먼저 정한다.
4. 요청을 보내고 상태·본문을 검증한다.

대답을 먼저 정해 두지 않으면 컨트롤러가 가짜 서비스에서 기대한 값을 받지 못하므로 3이 4보다 앞선다.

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

고르는 기준은 팀이 쓰는 단언 스타일과 웹 스택이다. 한 프로젝트 안에서는 하나로 맞추는 편이 읽기 쉽다.

## 위험
- 슬라이스 테스트만 있으면 서비스·DB 계층과 붙였을 때의 문제를 놓친다. 핵심 흐름은 `@SpringBootTest`로 한 번 더 확인하는 편이 안전하다.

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

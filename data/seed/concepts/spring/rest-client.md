---
name: RestClient (외부 API 호출)
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/integration/rest-clients.html
prereq: REST API와 HTTP 메서드, JSON 직렬화 (Jackson)
ncs: 2001020211_23v6, 2001020206_23v6
---

## summary

RestClient는 Spring 6.1(Boot 3.2)에 추가된 동기 HTTP 클라이언트다. 메서드를 이어 붙이는 방식으로 외부 API를 호출하고 응답을 객체로 받는다. 인터페이스만 선언하는 HTTP 인터페이스(@HttpExchange)와 함께 쓸 수 있다.

## body

## 핵심
- `restClient.get().uri(...).retrieve().body(타입)` 순서로 쓴다.
- 4xx·5xx 응답은 기본적으로 예외(`RestClientResponseException`)가 된다. `onStatus`로 상태별 처리를 바꾼다.
- Boot는 `RestClient.Builder` 빈을 제공한다. 주입받아 `baseUrl`, 기본 헤더를 정한 뒤 `build()`한다.
- HTTP 인터페이스: `@GetExchange("/users/{id}")`처럼 메서드만 선언하면 구현이 자동으로 만들어진다.

## 최신 문법
- `RestTemplate`은 유지 보수 모드다. 새 코드는 RestClient를 쓴다. `WebClient`는 리액티브(WebFlux) 스택용이다.

## 주의
- **타임아웃을 꼭 설정한다.** 외부 서버가 응답하지 않으면 요청 스레드가 계속 묶인다.
- 외부 호출을 `@Transactional` 안에서 하면 응답을 기다리는 동안 DB 커넥션을 잡는다. 호출과 저장을 나눈다.
- API 키는 환경변수로 받고 로그에 찍지 않는다.

## summary-beginner

RestClient는 내 서버가 다른 회사 서버에 전화를 걸어 정보를 물어보는 전화기 같은 도구예요. 받은 대답(JSON)을 자바 객체로 바꿔 주는 일까지 대신 해 줘요.

## summary-junior

`RestClient`는 동기 HTTP 클라이언트다. `restClient.get().uri(...).retrieve().body(Pet.class)`처럼 메서드를 이어 요청을 만들고, 응답 본문을 Jackson 등으로 자바 객체로 변환해 받는다.

## summary-senior

RestClient는 HTTP 라이브러리 위에 fluent API를 얹은 추상화로, RestTemplate과 같은 인프라를 공유해 옮겨 가기 쉽다. 대신 동기 방식이라 비동기·스트리밍이 필요하면 WebClient를 따로 써야 한다.

## body-beginner

식당 주방에서 재료가 떨어지면 거래처에 전화를 걸어 주문하죠. 내 서버도 날씨, 결제, 지도처럼 직접 갖고 있지 않은 정보가 필요하면 다른 서버에 요청을 보내요. RestClient는 이 전화를 대신 걸어 주는 전화기예요. 번호(주소)를 누르고, 무엇을 원하는지 말하고, 돌아온 대답을 받아 적어 주죠.

대답은 보통 JSON이라는 글자 덩어리로 오는데, RestClient가 이걸 내가 만든 자바 클래스 객체로 바꿔 줘서 바로 꺼내 쓸 수 있어요.

## 용어
- HTTP 클라이언트: 다른 서버에 HTTP 요청을 보내는 쪽 프로그램이에요.
- 동기(synchronous): 대답이 올 때까지 기다렸다가 다음 줄로 넘어가는 방식이에요.
- URI 템플릿: `/pets/{id}`처럼 빈칸을 두고 나중에 값을 채우는 주소 모양이에요.
- 상태 코드: 서버가 돌려주는 결과 번호예요. 4xx는 요청 쪽 문제, 5xx는 서버 쪽 문제를 뜻해요.

## 언제 보게 되나요
AI에게 "외부 API 붙여 줘"라고 하면 `RestClient.builder()`나 `restClient.get()`으로 시작하는 코드가 나올 수 있어요. 예전 코드에서는 같은 일을 `RestTemplate`으로 하기도 해요.

## body-junior

## 핵심
- `RestClient.create()`로 기본 클라이언트를, `RestClient.builder()`로 `baseUrl`·`defaultHeader`·`requestInterceptor` 등을 정한 클라이언트를 만든다.
- 요청 헤더는 `header(String, String)`, `accept(MediaType…)` 등으로, 본문이 있는 POST·PUT·PATCH는 `contentType(...)`과 `body(...)`로 정한다.
- 응답은 `retrieve()` 뒤에 `body(Class)`, 리스트 같은 제네릭 타입은 `body(ParameterizedTypeReference)`, 상태·헤더까지 필요하면 `toEntity(...)`, 본문이 없으면 `toBodilessEntity()`로 받는다.

## 순서
1. `get()`·`post()` 등으로 HTTP 메서드를 고른다.
2. `uri("https://example.com/orders/{id}", id)`로 주소를 정한다. 빌더에 `baseUrl`을 줬다면 생략할 수 있다.
3. 헤더·본문을 붙인다.
4. `retrieve()`로 요청을 보낸다.
5. `body(...)` 등으로 응답을 원하는 타입으로 변환한다.

요청을 모두 조립한 뒤에야 `retrieve()`로 보내고, 응답을 받은 뒤에야 변환할 수 있으므로 이 순서가 고정된다.

## 주의
- 4xx·5xx 응답을 받으면 기본으로 `RestClientException`의 하위 예외가 난다. 상태별로 다르게 처리하려면 `retrieve()` 뒤에 `onStatus(HttpStatusCode::is4xxClientError, ...)`를 붙인다.
- `retrieve()` 대신 `exchange()`를 쓰면 응답 전체를 직접 다루는 대신 상태 핸들러가 적용되지 않는다. 에러 처리를 직접 해야 한다.

## body-senior

## 설계 의도
RestClient는 HTTP 라이브러리를 감싸는 추상화이고, 요청 팩토리(`requestFactory`)로 실제 라이브러리를 바꿀 수 있다. RestTemplate과 같은 인프라를 쓰므로 기존의 `ClientHttpRequestFactory`·`ClientHttpRequestInterceptor`를 그대로 재사용할 수 있다. 스프링 프레임워크 7.0부터 RestTemplate은 RestClient를 위해 폐기 예정이 되었고 이후 버전에서 제거될 예정이다.

## 다른 선택지
- WebClient: 비동기·스트리밍 시나리오라면 리액티브 WebClient를 고려한다.
- HTTP 인터페이스: `@HttpExchange` 메서드로 자바 인터페이스를 선언하고 `HttpServiceProxyFactory`로 프록시 클라이언트를 만든다. 어댑터(`RestClientAdapter`·`WebClientAdapter`·`RestTemplateAdapter`)만 바꾸면 밑의 클라이언트를 갈아 끼울 수 있고, 서버 쪽 `@Controller`가 같은 인터페이스를 구현할 수도 있다.
- 고르는 기준: 호출부를 직접 세밀하게 제어하려면 RestClient를, 외부 API가 많고 형태가 반복되면 HTTP 인터페이스를 쓰는 편이 읽기 쉽다.

## 위험
- HTTP 인터페이스에서는 에러 상태 처리를 클라이언트 쪽에서 정한다. RestClient라면 빌더의 `defaultStatusHandler`로 정하지 않으면 호출마다 처리가 흩어진다.

## example

```java
@Configuration
public class GithubClientConfig {

    @Bean
    public RestClient githubRestClient(RestClient.Builder builder) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(10));
        return builder
                .baseUrl("https://api.github.com")
                .defaultHeader("Accept", "application/vnd.github+json")
                .requestFactory(factory)
                .build();
    }
}
```

```java
Repo repo = githubRestClient.get()
        .uri("/repos/{owner}/{name}", owner, name)
        .retrieve()
        .onStatus(status -> status.value() == 404, (req, res) -> {
            throw new BusinessException(ErrorCode.REPO_NOT_FOUND);
        })
        .body(Repo.class);
```

```java
// HTTP 인터페이스
public interface GithubApi {
    @GetExchange("/repos/{owner}/{name}")
    Repo getRepo(@PathVariable String owner, @PathVariable String name);
}
```

```java
GithubApi api = HttpServiceProxyFactory
        .builderFor(RestClientAdapter.create(githubRestClient))
        .build()
        .createClient(GithubApi.class);
```

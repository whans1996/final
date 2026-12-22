---
name: 외부 호출 타임아웃 (연결·읽기)
category: web
difficulty: JUNIOR
reference: https://docs.spring.io/spring-boot/reference/io/rest-client.html
ncs: 2001020212_23v6
prereq: RestClient (외부 API 호출), 서블릿 컨테이너와 톰캣 요청 스레드
---

## summary

외부 API를 부를 때는 연결 타임아웃(상대 서버와 연결을 맺기까지 기다릴 시간)과 읽기 타임아웃(연결 뒤 데이터가 오기를 기다릴 시간)을 따로 정한다. 정하지 않으면 상대가 응답하지 않을 때 요청 스레드가 오래 묶여 우리 서버까지 멈출 수 있다.

## body

## 핵심
- **연결 타임아웃**: 상대 서버와 연결을 맺는 단계에 거는 한도다. 서버가 꺼졌거나 네트워크가 막혔을 때 빨리 실패하게 한다.
- **읽기 타임아웃**: 연결된 뒤 응답 데이터를 기다리는 한도다. 자바 `URLConnection` 문서 기준으로 이 값은 읽기 한 번에 데이터가 오지 않는 시간에 걸리며, 요청 전체 시간의 상한이 아니다.
- 스프링 부트는 자동 구성한 HTTP 클라이언트 전체에 `spring.http.clients.connect-timeout`, `spring.http.clients.read-timeout`을 적용한다. HTTP 서비스 그룹마다 `spring.http.serviceclient.<그룹>.read-timeout`처럼 따로 줄 수도 있다.
- 코드로 정할 때는 `HttpClientSettings`에 값을 담아 `ClientHttpRequestFactoryBuilder`로 요청 팩토리를 만들고 `RestClient.Builder`의 `requestFactory`에 넣는다.

## 주의
- `URLConnection`은 타임아웃 0을 무한 대기로 본다. 기본값을 확인하지 않고 두면 무한정 기다릴 수 있으니 값을 직접 정한다.
- 타임아웃이 나면 I/O 오류로 `ResourceAccessException`(`RestClientException`의 하위 타입)이 난다. 잡아서 사용자에게 보일 오류로 바꾼다.
- 읽기 타임아웃 뒤에는 상대가 요청을 이미 처리했을 수도 있다. 결제처럼 멱등이 아닌 요청은 그냥 다시 보내지 않는다.

## summary-beginner

친구에게 전화할 때 "신호가 30초 넘게 가면 끊기"(연결 타임아웃)와 "통화 중에 10초 넘게 말이 없으면 끊기"(읽기 타임아웃)를 정해 두는 것과 같아요. 안 정하면 답 없는 전화를 하루 종일 붙들고 있게 돼요.

## summary-junior

`spring.http.clients.connect-timeout`·`read-timeout`(또는 `HttpClientSettings.withReadTimeout`)으로 값을 정하면, 연결 단계와 응답 대기 단계가 각각 한도를 넘을 때 `ResourceAccessException`으로 실패한다. 읽기 타임아웃은 데이터 없이 기다리는 시간에 걸린다.

## summary-senior

타임아웃은 하류 서비스의 지연이 요청 스레드 고갈로 번지는 것을 끊는 경계다. 값은 상대의 정상 지연 분포와 우리 응답 목표에서 정하고, 읽기 타임아웃 뒤의 재시도는 멱등성과 함께 설계한다.

## body-beginner

친구에게 전화를 건다고 해 봐요. 신호가 가는데 안 받으면 어느 순간 끊어야 해요. 이게 **연결 타임아웃**이에요. 통화가 연결됐는데 친구가 한참 말이 없을 때도 언젠가는 끊어야 해요. 이게 **읽기 타임아웃**이에요.

우리 서버가 다른 회사 서버(외부 API)를 부를 때도 똑같아요. 상대가 답을 안 주면 우리 서버의 일꾼(스레드)이 그 전화를 붙들고 계속 기다려요. 이런 전화가 쌓이면 일꾼이 다 묶여서, 우리 서비스를 쓰는 다른 사용자까지 기다리게 돼요. 그래서 "몇 초까지만 기다린다"를 꼭 정해 둬요.

## 용어
- **타임아웃**: 기다리는 시간의 한도예요. 넘으면 포기하고 실패로 처리해요.
- **연결**: 우리 서버와 상대 서버 사이에 통로를 여는 단계예요.
- **외부 API**: 다른 서비스가 열어 둔 기능을 HTTP로 부르는 것이에요.
- **스레드**: 서버에서 요청 하나를 처리하는 일꾼이에요.

## 언제 보게 되나
설정 파일의 `connect-timeout`, `read-timeout` 항목이나, 로그의 `Read timed out`, `connect timed out` 같은 오류를 볼 때 만나요.

## body-junior

## 순서
1. 요청 스레드가 `restClient.get().uri(...).retrieve().body(...)`를 호출한다.
2. 하위 HTTP 클라이언트가 상대 서버와 TCP(필요하면 TLS) 연결을 맺는다. 이 단계가 연결 타임아웃을 넘으면 실패한다.
3. 요청을 보내고 응답을 읽는다. 데이터가 오지 않는 시간이 읽기 타임아웃을 넘으면 실패한다.
4. 실패하면 `ResourceAccessException`이 호출한 곳으로 올라온다. 서비스 계층에서 잡아 우리 API의 오류 응답(예: 502·504 계열)이나 대체 값으로 바꾼다.

## 왜 두 값을 나누나
연결 단계 실패(서버 다운·방화벽)는 보통 짧은 시간 안에 판단할 수 있지만, 응답 생성은 상대의 처리 시간만큼 걸린다. 한 값으로 묶으면 연결 실패를 늦게 알거나, 정상적으로 오래 걸리는 응답을 잘라 버린다.

## 설정 위치
- 전역: `spring.http.clients.connect-timeout`, `spring.http.clients.read-timeout`
- HTTP 서비스 그룹별: `spring.http.serviceclient.<그룹>.connect-timeout`, `.read-timeout`
- 코드: `HttpClientSettings`를 만들어 `ClientHttpRequestFactoryBuilder.detect().build(settings)`로 팩토리를 만든다. `detect()`는 클래스패스에 있는 클라이언트 라이브러리(아파치 HttpClient, Jetty, Reactor Netty, JDK 순)를 고른다.

## 주의
- 클라이언트마다 따로 만든 `RestClient`는 전역 속성이 적용되는지 확인한다. 직접 `SimpleClientHttpRequestFactory`를 만들면 그 객체에 값을 넣어야 한다.

## body-senior

## 설계 의도
타임아웃은 장애가 번지는 길을 끊는다. 톰캣 요청 스레드는 외부 응답을 기다리는 동안 다른 요청을 받지 못하므로, 하류 하나의 지연이 상류 전체의 가용성 문제가 된다. 한도를 두면 실패를 빨리 확정해 스레드를 돌려받는다.

## 값을 정하는 기준
- 읽기 타임아웃은 데이터 공백에 걸리므로, 조금씩 응답을 흘려보내는 상대에게는 전체 시간이 한도보다 길어질 수 있다. 전체 시간 상한이 필요하면 호출을 감싸는 별도 제한을 둔다.
- 우리 API의 응답 목표 시간보다 외부 호출 타임아웃 합이 크면 목표를 지킬 수 없다. 호출이 여러 번이면 남은 시간 안에서 나눠 쓴다.

## 다른 선택지
- **재시도**: 연결 타임아웃처럼 요청이 상대에게 닿지 않은 실패는 재시도해도 안전하다. 읽기 타임아웃은 상대가 처리했을 수 있어 멱등 요청이거나 멱등 키가 있을 때만 다시 보낸다.
- **비동기 처리**: 응답이 원래 오래 걸리는 작업(예: 생성형 AI 호출)은 요청 스레드에서 기다리지 말고 작업을 맡긴 뒤 상태를 조회하게 바꾼다.

## 위험
- 타임아웃 없는 외부 호출 하나가 느려지면, 요청 스레드 풀이 바닥나 그 호출과 무관한 API까지 응답하지 못한다.

## diagram
sequenceDiagram
participant T as 요청 스레드
participant H as HTTP 클라이언트
participant X as 외부 API
T->>H: 호출
H->>X: 연결 시도 (연결 타임아웃)
X-->>H: 연결됨
H->>X: 요청 전송
Note over H,X: 데이터 대기 (읽기 타임아웃)
X-->>H: 응답 또는 시간 초과
H-->>T: 결과 또는 ResourceAccessException

## practice
- 외부 API마다 연결·읽기 타임아웃을 설정 파일에 두고, 상대의 평소 응답 시간을 보고 값을 정한다.
- `ResourceAccessException`을 서비스 계층에서 잡아 "외부 서비스 응답 지연" 같은 우리 오류 코드로 바꾼다.
- 결제·주문처럼 멱등이 아닌 POST는 읽기 타임아웃 뒤 자동 재시도를 하지 않는다.
- 테스트에서 일부러 늦게 응답하는 가짜 서버로 타임아웃이 실제로 걸리는지 확인한다.

## interview
- **Q. 연결 타임아웃과 읽기 타임아웃은 무엇이 다른가요?**
  - 연결 타임아웃은 상대와 연결을 맺기까지, 읽기 타임아웃은 연결 뒤 응답 데이터를 기다리는 시간의 한도다.
- **Q. 외부 호출에 타임아웃이 없으면 어떤 일이 생기나요?**
  - 상대가 응답하지 않으면 요청 스레드가 계속 묶이고, 쌓이면 스레드 풀이 바닥나 다른 API까지 멈춘다.
- **Q. 읽기 타임아웃이 난 요청을 다시 보내도 되나요?**
  - 상대가 이미 처리했을 수 있어 멱등 요청이거나 멱등 키가 있을 때만 다시 보낸다.

## example

```yaml
# application.yml: 자동 구성한 HTTP 클라이언트 전체에 적용
spring:
  http:
    clients:
      connect-timeout: 2s
      read-timeout: 5s
```

```java
@Configuration
class NewsClientConfig {

    @Bean
    RestClient newsRestClient(RestClient.Builder builder) {
        // 이 클라이언트만 따로: 연결 2초, 데이터 대기 5초
        HttpClientSettings settings = HttpClientSettings.defaults()
                .withConnectTimeout(Duration.ofSeconds(2))
                .withReadTimeout(Duration.ofSeconds(5));
        ClientHttpRequestFactory factory = ClientHttpRequestFactoryBuilder.detect().build(settings);
        return builder.baseUrl("https://news.example.com").requestFactory(factory).build();
    }
}

@Service
class NewsService {
    private final RestClient newsRestClient;

    NewsService(RestClient newsRestClient) { this.newsRestClient = newsRestClient; }

    List<NewsItem> latest() {
        try {
            return newsRestClient.get().uri("/latest").retrieve()
                    .body(new ParameterizedTypeReference<>() {});
        } catch (ResourceAccessException e) {      // 연결·읽기 타임아웃 등 I/O 오류
            throw new BusinessException(ErrorCode.EXTERNAL_TIMEOUT);
        }
    }
}
```

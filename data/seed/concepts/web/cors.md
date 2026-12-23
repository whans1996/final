---
name: CORS
category: web
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/web/webmvc-cors.html
prereq: HTTP 메시지 구조 (요청 줄·헤더·본문), URI 구조 (스킴·호스트·경로·쿼리)
ncs: 2001020212_23v6, 2001020611_25v6
---

## summary

CORS는 브라우저가 다른 출처(도메인·포트)로 보내는 요청을 서버가 허용하는지 확인하는 규칙이다. 프론트(5173)와 백엔드(8080)를 따로 띄우면 바로 CORS 오류를 만난다.

## body

## 핵심
- 출처는 프로토콜 + 호스트 + 포트다. 포트만 달라도 다른 출처다.
- 브라우저는 응답의 `Access-Control-Allow-Origin` 등 헤더를 보고 허용 여부를 판단한다. 서버가 아니라 브라우저가 막는 것이다.
- JSON 요청이나 Authorization 헤더가 있으면 먼저 OPTIONS 사전 요청(preflight)을 보낸다.

## 주의
- 스프링 시큐리티를 쓰면 시큐리티 설정에서도 CORS를 켜야 preflight가 인증에 막히지 않는다.
- `allowedOrigins("*")`와 자격 증명 허용을 같이 쓸 수 없다. 허용할 출처를 명시한다.

더 읽기: MDN 교차 출처 리소스 공유 https://developer.mozilla.org/ko/docs/Web/HTTP/Guides/CORS

## summary-beginner

CORS는 브라우저가 "다른 곳(출처)에서 온 요청"을 서버가 허락했는지 확인하는 방문자 명단 같은 거예요. 서버가 명단에 적어 준 출처의 화면만 응답을 받을 수 있어요.

## summary-junior

스프링 MVC는 `@CrossOrigin`이나 `WebMvcConfigurer.addCorsMappings`로 허용할 출처·메서드·헤더를 선언하게 하고, `HandlerMapping`이 preflight 요청에는 직접 응답하고 실제 요청에는 CORS 응답 헤더를 붙인다.

## summary-senior

CORS는 IFRAME·JSONP 같은 우회 대신 서버가 허용 범위를 선언하게 한 규약이다. 자격 증명을 허용할수록 설정한 도메인을 깊이 신뢰하게 되어 공격 표면이 넓어진다.

## body-beginner

아파트 경비실을 떠올려 보세요. 방문객이 오면 경비원은 그 집이 미리 알려 준 방문자 명단을 보고 들여보낼지 정해요. 브라우저가 경비원이고, 서버의 CORS 설정이 방문자 명단이에요.

브라우저는 보안 때문에 지금 페이지와 다른 출처로 보내는 자바스크립트 요청을 기본으로 막아요. 한 탭에 은행 사이트, 다른 탭에 나쁜 사이트가 열려 있을 때, 나쁜 사이트의 스크립트가 내 로그인 정보로 은행 API를 부르면 안 되니까요. 서버가 "이 출처는 괜찮다"고 미리 선언해 두어야 브라우저가 응답을 화면에 넘겨줘요.

## 용어
- 출처(origin): 요청을 보낸 페이지가 어디인지를 나타내요. 요청의 `Origin` 헤더에 담겨 가요.
- preflight: 본 요청 전에 "이렇게 보내도 되나요?" 하고 먼저 묻는 예비 요청이에요.
- 자격 증명(credentials): 쿠키처럼 사용자를 알아보는 정보예요.

## 언제 보게 되나
프론트엔드 개발 서버와 백엔드 서버를 따로 띄우고 처음 API를 부를 때, 브라우저 콘솔에 CORS 오류가 빨갛게 뜨는 것으로 처음 만나요.

## body-junior

## 핵심
- 교차 출처 요청(`Origin` 헤더가 있고 요청 호스트와 다른 요청)을 받으려면 CORS 설정을 명시해야 한다. 맞는 설정이 없으면 CORS 헤더가 붙지 않고 브라우저가 응답을 거부한다.
- 메서드·클래스 단위는 `@CrossOrigin`, 전역은 `addCorsMappings`에서 `registry.addMapping("/api/**")`로 선언한다.
- `@CrossOrigin` 기본값은 모든 출처·모든 헤더·그 메서드에 매핑된 HTTP 메서드, `maxAge` 30분이다. 전역 설정의 기본 메서드는 GET·HEAD·POST다.

## 순서
1. `HandlerMapping`이 요청을 핸들러에 매핑한다.
2. 그 요청과 핸들러에 맞는 CORS 설정을 확인한다.
3. preflight 요청이면 바로 응답하고, 단순·실제 요청이면 가로채 검증한 뒤 필요한 CORS 응답 헤더를 붙인다.

핸들러를 먼저 찾는 이유는 전역 설정에 핸들러별 `@CrossOrigin` 설정까지 합쳐야 최종 허용 범위가 정해지기 때문이다.

## 주의
- 전역 설정에서 PUT·DELETE가 필요하면 `allowedMethods`에 직접 적는다. 기본은 GET·HEAD·POST뿐이다.
- `allowCredentials(true)`를 켜면 `allowedOrigins`에 `"*"`를 쓸 수 없다. 구체적인 도메인을 적거나 `allowedOriginPatterns`를 쓴다.
- 스프링 시큐리티는 자체 CORS 지원이 있으므로, `CorsFilter`를 따로 만들기 전에 시큐리티 쪽 설정을 먼저 확인한다.

## body-senior

CORS는 브라우저가 막고 서버가 허용 범위를 선언하는 구조다. IFRAME이나 JSONP처럼 덜 안전하고 기능도 약한 우회 대신, 표준 헤더로 허용 범위를 표현하게 한 것이 설계 의도다. 대가는 서버 설정이 곧 보안 정책이 된다는 점이다.

### 설정 위치 고르기
- `@CrossOrigin`: 핸들러 단위로 세밀하다. 대신 흩어지면 전체 정책을 한눈에 보기 어렵다.
- `addCorsMappings` 전역 설정: 하나의 전역 맵이 모든 `HandlerMapping`에 전달된다. 대부분 앱의 기본 선택이다.
- `CorsFilter` + `CorsConfigurationSource`: 필터 단계에서 처리한다. 스프링 시큐리티와 함께 쓸 때는 시큐리티의 내장 지원과 겹치지 않게 본다.

전역과 로컬 설정은 대체로 더해진다(출처 목록을 합친다). `allowCredentials`·`maxAge`처럼 값 하나만 받는 속성은 로컬 값이 전역 값을 덮는다.

### 위험
- `allowCredentials`는 설정한 도메인을 높게 신뢰하는 선택이다. 쿠키·CSRF 토큰 같은 사용자별 민감 정보가 노출될 표면이 넓어진다.
- 자격 증명을 켠 상태에서 `allowedHeaders`·`allowedMethods`의 `"*"`는 preflight 요청의 헤더·메서드를 그대로 복사해 돌려준다. `exposedHeaders`의 `"*"`는 자격 증명 여부와 상관없이 와일드카드 그대로 쓰인다. 편하지만 가능하면 유한한 값 목록을 둔다.

## diagram
sequenceDiagram
participant B as 브라우저
participant S as API 서버
B->>S: OPTIONS 사전 요청 (Origin)
S-->>B: Access-Control-Allow-Origin
alt 허용된 출처
B->>S: 실제 요청
S-->>B: 응답
else 허용 안 됨
Note over B: 브라우저가 응답을 막음
end

## practice
- 화면(5173)과 API(8080) 주소가 다르면 출처가 달라 CORS 오류가 난다. 개발에서는 프록시나 서버 설정으로 푼다.
- 허용 출처는 `*` 대신 실제 화면 주소만 적는다. 쿠키를 쓰면 `*`는 쓸 수 없다.
- 오류가 나면 서버 로그가 아니라 브라우저 콘솔과 응답 헤더를 먼저 본다.
- Spring Security를 쓰면 CORS 설정을 보안 필터 쪽에도 켜야 사전 요청이 막히지 않는다.

## interview
- **Q. CORS는 왜 있나요?**
  - 다른 출처의 스크립트가 사용자 로그인 상태로 내 API를 마음대로 읽는 것을 막으려는 브라우저 정책이다.
- **Q. 사전 요청(preflight)이란?**
  - 실제 요청 전에 브라우저가 OPTIONS로 허용 여부를 묻는 요청이다. 헤더나 메서드가 단순하지 않을 때 보낸다.
- **Q. CORS 오류는 서버가 막은 건가요?**
  - 서버는 응답을 보내고, 허용 헤더가 없으면 브라우저가 응답을 못 읽게 막는다.

## example

```java
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:5173")
                .allowedMethods("GET", "POST", "PATCH", "DELETE")
                .allowCredentials(true);
    }
}
```

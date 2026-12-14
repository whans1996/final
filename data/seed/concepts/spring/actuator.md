---
name: Actuator (헬스 체크·메트릭)
category: spring
difficulty: BEGINNER
reference: https://docs.spring.io/spring-boot/reference/actuator/endpoints.html
ncs: 2001020211_23v6, 2001020214_23v6
---

## summary

Spring Boot Actuator는 애플리케이션 상태 확인(health), 메트릭, 설정 정보 같은 운영용 엔드포인트를 /actuator 아래에 제공한다.

## body

## 핵심
- `spring-boot-starter-actuator` 의존성을 추가하면 `/actuator/health`가 열린다. DB 연결 같은 하위 상태도 함께 점검한다.
- 웹에는 기본적으로 health만 노출된다. 나머지는 `management.endpoints.web.exposure.include`로 고른다.
- 로드밸런서·컨테이너 오케스트레이터의 헬스 체크, 배포 후 확인에 쓴다.
- 메트릭은 Micrometer로 수집해 Prometheus 같은 모니터링 도구로 보낸다.

## 주의
- `env`, `heapdump`, `configprops`는 비밀 값이나 메모리 내용이 드러날 수 있다. 공개 포트에 열지 않는다.
- `include: "*"` 설정은 개발용으로만 쓴다.
- Spring Security를 쓰면 actuator 경로의 접근 규칙도 따로 정한다.

## summary-beginner

Actuator는 앱에 달린 계기판 같아요. `/actuator/health` 같은 주소로 앱이 지금 건강한지 코드를 열지 않고도 밖에서 확인할 수 있게 해 줘요.

## summary-junior

Actuator는 health 같은 내장 엔드포인트를 HTTP나 JMX로 노출한다. HTTP에서는 `/actuator` 뒤에 엔드포인트 ID가 붙고, 노출 범위는 `management.endpoints.web.exposure.include`로 정한다.

## summary-senior

Actuator는 접근 허용(access)과 노출(exposure)을 나누고 HTTP에는 기본으로 health만 연다. 운영 정보를 쉽게 얻는 대신, 무엇을 열고 어떻게 보호할지는 개발자가 직접 책임진다.

## body-beginner

자동차 계기판을 떠올려 보세요. 보닛을 열지 않아도 연료와 엔진 온도를 볼 수 있죠. Actuator는 실행 중인 스프링 부트 앱에 이런 계기판을 붙여 줘요. 가장 많이 쓰는 것은 health 엔드포인트로, 앱의 기본 건강 상태를 알려 줘요.

## 용어
- 엔드포인트: 앱 상태를 보거나 조작하는 창구예요. health처럼 이미 들어 있는 것도 있고 직접 만들 수도 있어요.
- 노출(exposure): 엔드포인트를 HTTP나 JMX로 밖에서 접근할 수 있게 여는 일이에요.
- `/actuator/health`: health 엔드포인트의 기본 주소예요. HTTP에서는 `/actuator` 뒤에 엔드포인트 이름이 붙어요.

## 언제 보게 되나
- 배포한 뒤 앱이 제대로 떴는지 확인할 때 이 주소를 호출해요.
- 쿠버네티스 같은 환경에서 앱이 살아 있는지, 요청을 받을 준비가 됐는지 묻는 주소로도 써요.

보안 때문에 처음에는 HTTP로 health만 열려 있어요. 다른 엔드포인트를 더 열 때는 민감한 정보가 담겨 있지 않은지 먼저 확인하는 습관을 들이세요.

## body-junior

## 핵심
- 엔드포인트는 접근이 허용되고(access) 노출되어야(exposure) 쓸 수 있다. 내장 엔드포인트는 이 조건을 만족할 때만 자동 구성된다.
- HTTP 노출은 `management.endpoints.web.exposure.include`·`exclude`로 정한다. 기본으로는 health만 HTTP에 노출된다.
- 접근 권한은 엔드포인트마다 `management.endpoint.<id>.access`로 정한다. 기본으로 shutdown과 heapdump를 뺀 엔드포인트는 접근이 제한되지 않는다.
- health 그룹(`management.endpoint.health.group.<이름>.include=db`)으로 원하는 지표만 묶을 수 있다. 쿠버네티스에서는 `/actuator/health/liveness`·`/actuator/health/readiness`가 따로 열린다.

## 순서
1. 열 엔드포인트에 민감한 정보가 담겼는지 확인한다.
2. 방화벽 뒤에 두거나 Spring Security로 보호한다.
3. 그다음 `exposure.include`를 넓힌다.
노출부터 넓히면 보호 규칙이 생기기 전까지 정보가 그대로 열리므로 이 순서를 지킨다.

## 주의
- Spring Security가 있으면 CSRF 보호가 기본으로 켜져 있어, POST가 필요한 shutdown·loggers나 PUT·DELETE 요청은 403을 받는다.
- 응답이 10초를 넘는 health 지표는 경고 로그를 남긴다. 기준은 `management.endpoint.health.logging.slow-indicator-threshold`로 바꾼다.

## body-senior

## 설계 의도
- 접근 허용과 노출을 분리해 "호출할 수 있는가"와 "원격에서 보이는가"를 따로 통제한다. HTTP 기본 노출을 health로 좁힌 것은 편의보다 안전을 고른 결과다.
- `/env`·`/configprops`·`/quartz`의 값은 기본으로 `******`로 가려진다. 값을 바로 읽는 편의를 포기하고 유출 위험을 줄였다.

## 다른 선택지와 기준
- Spring Security가 있고 다른 `SecurityFilterChain`이 없으면 Boot가 health를 뺀 actuator를 보호한다. 직접 `SecurityFilterChain`을 정의하면 자동 구성이 완전히 물러나므로, `EndpointRequest.toAnyEndpoint()`로 actuator 규칙을 만들고 나머지 경로용 체인도 따로 둔다.
- 관리 포트(`management.server.port`)를 분리하면 보안상 이점이 있지만, 관리 컨텍스트는 본 앱과 포트·커넥션 풀을 공유하지 않는다.

## 실제 위험
- 분리된 포트의 프로브는 본 앱이 새 연결을 받지 못해도 성공할 수 있다. liveness·readiness 그룹은 메인 포트에도 두는 편이 낫다.
- 모든 인스턴스가 공유하는 외부 시스템을 readiness에 넣으면, 그 시스템이 내려갈 때 인스턴스가 모두 서비스에서 빠진다. 빼면 호출하는 쪽에서 서킷 브레이커 등으로 실패를 다뤄야 한다.

## example

```yaml
# application.yml
management:
  endpoints:
    web:
      exposure:
        include: health, info, metrics
  endpoint:
    health:
      show-details: when-authorized
```

```bash
# 확인
GET /actuator/health   ->  {"status":"UP"}
```

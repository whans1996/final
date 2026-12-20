---
name: 컨테이너 헬스 체크 (HEALTHCHECK)
category: tooling
difficulty: JUNIOR
reference: https://docs.docker.com/reference/dockerfile/
prereq: Dockerfile과 멀티 스테이지 빌드, Actuator (헬스 체크·메트릭)
---

## summary

HEALTHCHECK는 컨테이너가 떠 있는 것을 넘어 실제로 일을 할 수 있는지 주기적으로 확인하는 명령이다. 앱의 헬스 엔드포인트를 호출해 성공이면 healthy, 계속 실패하면 unhealthy로 표시한다.

## body

## 핵심
- 프로세스가 살아 있어도 앱이 DB 연결 실패 등으로 요청을 못 받을 수 있다. 헬스 체크는 이런 상태를 잡아낸다.
- Dockerfile에 `HEALTHCHECK --interval=30s --timeout=3s CMD curl -f http://localhost:8080/actuator/health || exit 1`처럼 쓴다.
- 명령이 0으로 끝나면 성공, 1이면 실패다. 연속 실패가 `--retries` 횟수를 넘으면 unhealthy가 된다.
- `--start-period`는 앱이 시작하는 동안의 유예 시간이다. 이 동안의 실패는 세지 않는다.
- Compose에서는 `depends_on`의 `condition: service_healthy`로 DB가 준비된 뒤에 앱을 시작하게 할 수 있다.

## 주의
- 헬스 체크 이미지에 `curl`이 없으면 항상 실패한다. 이미지에 있는 도구로 체크한다.
- 너무 자주 호출하거나 무거운 검사를 하면 오히려 앱에 부담이 된다.

## summary-beginner

건강 검진처럼 컨테이너가 "숨만 쉬는지"가 아니라 "일을 할 수 있는지" 주기적으로 물어보는 거예요. 대답이 계속 없으면 아프다(unhealthy)고 표시해요.

## summary-junior

Dockerfile `HEALTHCHECK`로 헬스 엔드포인트를 주기 호출해 healthy·unhealthy를 표시한다. `interval`·`timeout`·`retries`·`start-period`를 조절하고, Compose의 `service_healthy` 조건으로 시작 순서를 맞춘다.

## summary-senior

헬스 체크는 유일한 진실이 아니라 신호다. 얕은 검사(살아 있음)와 깊은 검사(의존성 포함)를 구분하고, 의존성 장애 때 재시작 폭주가 일어나지 않도록 기준과 유예 시간을 설계한다.

## body-beginner

학교에서 출석을 부를 때, 자리에 앉아 있어도 대답을 못 하면 문제가 있는 거예요. 컨테이너도 켜져 있는 것과 일을 잘하는 것은 달라요.

그래서 30초마다 "괜찮니?"(헬스 주소 호출)라고 물어봐요. 대답이 오면 healthy, 여러 번 연속 못 하면 unhealthy예요. 처음 시작할 때는 준비 시간이 필요해서 잠시 봐줘요(start-period).

## 용어
- **healthy**: 검사에 성공한 상태예요.
- **unhealthy**: 연속으로 검사에 실패한 상태예요.
- **start-period**: 시작 직후 실패를 세지 않는 유예 시간이에요.

## 언제 보게 되나
- `docker ps`의 상태 칸에 healthy가 보일 때 만나요.
- Compose에서 DB가 준비되기 전에 앱이 먼저 떠서 실패할 때 만나요.

## body-junior

## 설정 방법
1. 스프링 앱은 Actuator의 `/actuator/health`를 헬스 주소로 쓴다.
2. Dockerfile에 `HEALTHCHECK`를 쓰거나 Compose의 `healthcheck:`로 정의한다.
3. 시작이 느린 앱은 `start-period`를 넉넉히 준다.
4. DB 컨테이너에도 헬스 체크(예: `mysqladmin ping`)를 두고 앱의 `depends_on`에 `service_healthy`로 건다.
5. 상태는 `docker ps`나 `docker inspect`로 확인한다.

## 주의
- 헬스 체크가 unhealthy라고 Docker가 컨테이너를 자동으로 재시작하지는 않는다. 재시작은 오케스트레이터가 하는 일이다.
- 의존 서비스까지 검사하면 DB 장애 때 앱 전체가 unhealthy로 보일 수 있다.

## body-senior

## 얕은 검사와 깊은 검사
얕은 검사는 프로세스가 요청을 받는지만 보고, 깊은 검사는 DB·외부 API까지 본다. 재시작 판단(살아 있나)과 트래픽 투입 판단(준비됐나)은 목적이 달라 나누어 두는 편이 안전하다.

## 재시작 폭주 방지
의존성 장애를 이유로 앱을 재시작하면 장애가 풀릴 때까지 재시작만 반복한다. 재시작용 검사는 앱 자체만 보고, 의존성은 준비 검사에서 본다.

## 값 정하기
`interval`은 감지 속도와 부하의 균형, `timeout`은 정상 응답 시간보다 약간 길게, `retries`는 일시적 지연을 흡수할 만큼 정한다.

## diagram

flowchart LR
  start[컨테이너 시작] --> sp[start-period 유예]
  sp --> chk{헬스 호출}
  chk -->|성공| h[healthy]
  chk -->|연속 실패| u[unhealthy]
  h --> chk

## practice
- 새 서비스를 만들면 헬스 엔드포인트와 Compose 헬스 체크를 함께 추가한다.
- DB가 준비된 뒤에 앱이 뜨도록 `service_healthy` 조건을 건다.
- 이미지에 헬스 체크용 도구(`curl` 등)가 있는지 확인한다.

## interview
- **Q. 컨테이너가 실행 중인 것과 healthy의 차이는?**
  - 실행 중은 프로세스가 살아 있다는 뜻이고, healthy는 검사를 통과해 요청을 처리할 수 있다는 뜻이다.
- **Q. start-period는 왜 필요한가?**
  - 시작에 시간이 걸리는 앱이 준비되기 전의 실패를 unhealthy로 세지 않기 위해서다.

## example

```dockerfile
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY app.jar app.jar
EXPOSE 8080

# 30초마다 헬스 주소를 호출, 시작 후 40초는 실패를 세지 않는다
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
```

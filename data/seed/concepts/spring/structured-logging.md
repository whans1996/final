---
name: 구조화 로그 (JSON 로그)
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-boot/reference/features/logging.html
prereq: 로깅 (SLF4J·Logback)
---

## summary

구조화 로그는 로그 한 줄을 사람이 읽는 문장 대신 키와 값이 있는 JSON으로 남기는 방식이다. 기계가 필드로 검색·집계할 수 있어, 여러 서버의 로그를 한곳에 모아 볼 때 유리하다.

## body

## 핵심
- 일반 로그는 한 줄 문자열이라 "특정 사용자의 오류만" 같은 검색이 정규식에 의존한다. 구조화 로그는 `level`, `userId` 같은 필드로 바로 거른다.
- 스프링 부트는 `logging.structured.format.console` 설정으로 콘솔 로그를 ECS·Logstash 같은 JSON 형식으로 바꿀 수 있다.
- 로그 수준(레벨)은 ERROR·WARN·INFO·DEBUG·TRACE 순으로 상세해진다. 운영은 보통 INFO 이상만 남긴다.
- 요청마다 요청 ID를 로그에 같이 남기면 한 요청의 흐름을 따라갈 수 있다(MDC).
- 로그는 파일보다 표준 출력으로 내보내고 수집기가 모으는 구성이 컨테이너에서 흔하다.

## 주의
- 비밀번호·토큰·개인정보를 로그에 남기지 않는다.
- DEBUG 로그를 운영에서 켜 두면 양이 폭증해 디스크와 비용이 늘어난다.

## summary-beginner

일기를 줄글로 쓰면 나중에 찾기 힘들지만, 표(날짜·기분·장소)로 쓰면 바로 찾아요. 구조화 로그가 표처럼 칸을 나눠 적은 로그예요.

## summary-junior

로그를 JSON으로 남겨 필드 단위로 검색한다. 부트의 `logging.structured.format.console`로 형식을 정하고, 요청 ID 같은 맥락 값을 MDC로 붙인다. 운영 레벨은 INFO 이상, 민감 정보는 제외한다.

## summary-senior

로그는 사람이 읽는 글이 아니라 기계가 질의하는 데이터로 설계한다. 필드 이름 규약, 상관 ID, 레벨 정책, 민감 정보 마스킹, 수집 비용을 함께 정해야 장애 때 로그가 쓸모 있다.

## body-beginner

택배 송장을 떠올려 보세요. "홍길동 씨 물건이 어제 도착했어요"라고 글로 쓰면 찾기 어렵지만, 이름·날짜·상태 칸이 있는 송장은 칸만 보면 돼요.

구조화 로그가 칸이 나뉜 송장 같아요. 예제는 로그 한 줄이 시간, 레벨, 메시지, 사용자 번호 칸으로 나뉜 JSON이에요. 컴퓨터가 "레벨이 ERROR인 줄만" 쉽게 골라낼 수 있어요.

## 용어
- **JSON 로그**: 로그 한 줄을 JSON 한 개로 남긴 거예요.
- **로그 레벨**: 로그의 중요도예요. ERROR가 가장 심각해요.
- **요청 ID**: 한 요청에서 나온 로그를 묶는 번호예요.

## 언제 보게 되나
- 서버가 여러 대가 되어 한곳에서 로그를 검색해야 할 때 만나요.
- 장애 원인을 찾을 때 만나요.

## body-junior

## 적용 방법
1. 부트 설정에 `logging.structured.format.console=ecs`처럼 형식을 지정한다.
2. 로그 호출은 평소처럼 SLF4J로 한다. 형식만 바뀐다.
3. 요청 필터에서 `MDC.put("requestId", id)`로 맥락을 넣고, 응답 후 `MDC.clear()`로 비운다.
4. 레벨은 패키지별로 `logging.level.com.example=DEBUG`처럼 조정한다.
5. 개발 환경은 읽기 쉬운 일반 형식, 운영은 JSON처럼 프로파일로 나눈다.

## 주의
- 예외 스택 트레이스는 길어서 한 줄 JSON 안에 들어간다. 수집기가 줄 길이 제한이 없는지 확인한다.
- 같은 정보를 필드와 메시지에 중복해 쓰면 양만 늘어난다.

## body-senior

## 필드 규약
팀이 필드 이름(`timestamp`, `level`, `traceId`, `userId`)을 정해야 서비스가 달라도 같은 질의로 검색된다. 표준 스키마(ECS 등)를 쓰면 도구와의 호환이 쉽다.

## 비용과 가치
로그는 저장·전송·색인 비용이 든다. 레벨 정책과 샘플링으로 양을 조절하고, 지표(metric)로 충분한 값은 로그로 남기지 않는다.

## 보안
민감 정보는 남기기 전에 마스킹한다. 로그 접근 권한도 운영 데이터와 같은 수준으로 관리한다. 요청 본문 전체를 기본으로 남기는 설정은 피한다.

## diagram

flowchart LR
  app[앱 JSON 로그] --> out[표준 출력]
  out --> agent[수집기]
  agent --> store[(로그 저장소)]
  store --> search[검색·알림]

## practice
- 모든 요청에 요청 ID를 붙이고 응답 헤더에도 돌려줘 문의 때 추적한다.
- 새 로그 코드 리뷰에서 개인정보가 들어가는지 먼저 본다.
- 운영 레벨을 바꿔야 할 때를 대비해 설정으로 조정 가능하게 둔다.

## interview
- **Q. 구조화 로그의 장점은?**
  - 필드로 검색·집계할 수 있어 여러 서버의 로그를 분석하기 쉽다.
- **Q. 운영에서 DEBUG를 켜 두면 안 되는 이유는?**
  - 양이 많아 성능·비용 문제가 생기고 민감 정보가 남을 위험이 커진다.

## example

```js
// 로그 한 줄을 JSON 한 개로 남기는 작은 예제
function log(level, message, fields = {}) {
  const line = {
    timestamp: new Date(0).toISOString(), // 예제를 고정하려고 0으로 둔다
    level,
    message,
    ...fields,
  };
  console.log(JSON.stringify(line));
}

log("INFO", "퀴즈 제출", { requestId: "r-1", userId: 7, correct: true });
log("ERROR", "점수 저장 실패", { requestId: "r-1", userId: 7 });

// 필드로 거르기: ERROR만 골라낸다
const lines = [
  '{"level":"INFO","userId":7}',
  '{"level":"ERROR","userId":7}',
];
const errors = lines.map(JSON.parse).filter((l) => l.level === "ERROR");
console.log(errors.length); // 1
```
